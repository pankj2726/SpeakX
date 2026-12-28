package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Base64
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject

internal data class ParsedLiveFrame(
    val setupComplete: Boolean = false,
    val interrupted: Boolean = false,
    val turnComplete: Boolean = false,
    val userTranscript: String = "",
    val modelTranscript: String = "",
    val audioChunks: List<Pair<Int, ByteArray>> = emptyList(),
    val errorMessage: String = ""
)

/**
 * Direct bidirectional WebSocket runner for Google's `BidiGenerateContentConstrained` endpoint
 * using short-lived `auth_tokens/...` minted by Appwrite (`speakx-voice-tutor`) or Supabase
 * (`speakx-voice`). Never receives or logs a permanent Gemini API key or access token.
 */
internal object EphemeralGeminiLiveWs {
    private const val INPUT_RATE = 16_000
    private const val FRAME_SAMPLES = INPUT_RATE / 25 // 40 ms chunks (640 samples / 1280 bytes)
    private const val OUTPUT_RATE = 24_000
    private val ratePattern = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

    private val wsClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }

    fun buildSetupFrame(model: String, voiceName: String): String =
        JSONObject().put(
            "setup",
            JSONObject()
                .put("model", model.ifBlank { "models/gemini-live-1" })
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("responseModalities", JSONArray().put("AUDIO"))
                        .put(
                            "speechConfig",
                            JSONObject().put(
                                "voiceConfig",
                                JSONObject().put(
                                    "prebuiltVoiceConfig",
                                    JSONObject().put("voiceName", voiceName)
                                )
                            )
                        )
                )
                .put("inputAudioTranscription", JSONObject())
                .put("outputAudioTranscription", JSONObject())
        ).toString()

    fun buildOpeningTurnFrame(text: String): String =
        JSONObject().put(
            "clientContent",
            JSONObject()
                .put(
                    "turns",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", text)))
                    )
                )
                .put("turnComplete", true)
        ).toString()

    fun buildRealtimeAudioFrame(pcm16Bytes: ByteArray): String =
        JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "mediaChunks",
                JSONArray().put(
                    JSONObject()
                        .put("mimeType", "audio/pcm;rate=$INPUT_RATE")
                        .put("data", Base64.encodeToString(pcm16Bytes, Base64.NO_WRAP))
                )
            )
        ).toString()

    fun parseServerMessage(rawJson: String): ParsedLiveFrame {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return ParsedLiveFrame()
        if (root.has("error")) {
            val err = root.optJSONObject("error")
            val msg = err?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("error").takeIf { it.isNotBlank() }
                ?: "WebSocket server error"
            return ParsedLiveFrame(errorMessage = msg)
        }
        if (root.has("setupComplete")) return ParsedLiveFrame(setupComplete = true)
        val sc = root.optJSONObject("serverContent") ?: return ParsedLiveFrame()
        val interrupted = sc.optBoolean("interrupted", false)
        val turnComplete = sc.optBoolean("turnComplete", false)
        val userText = sc.optJSONObject("inputTranscription")?.optString("text").orEmpty()
        val modelText = sc.optJSONObject("outputTranscription")?.optString("text").orEmpty()
        val audio = mutableListOf<Pair<Int, ByteArray>>()
        val parts = sc.optJSONObject("modelTurn")?.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                val mime = inline.optString("mimeType")
                if (!mime.startsWith("audio/pcm", ignoreCase = true)) continue
                val b64 = inline.optString("data")
                if (b64.isEmpty()) continue
                val rate = ratePattern.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: OUTPUT_RATE
                runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { audio.add(rate to it) }
            }
        }
        return ParsedLiveFrame(
            interrupted = interrupted,
            turnComplete = turnComplete,
            userTranscript = userText,
            modelTranscript = modelText,
            audioChunks = audio
        )
    }

    private data class Packet(val generation: Int, val bytes: ByteArray, val rate: Int)

    /**
     * Runs one constrained Gemini Live WebSocket session.
     * Returns `true` if the session completed setup and ran live (even if later closed),
     * or `false` if connection/setup failed before becoming ready so the caller can fall back.
     */
    @SuppressLint("MissingPermission")
    suspend fun run(
        session: EphemeralLiveSession,
        openingDirective: String,
        muted: () -> Boolean,
        onReady: () -> Unit,
        onLevel: (Float) -> Unit,
        onTranscript: (speaker: String, text: String) -> Unit,
        onPlayback: (Boolean) -> Unit
    ): Boolean = coroutineScope {
        val wsUri = runCatching { java.net.URI(session.wsUrl) }.getOrNull()
        val wsValid = wsUri != null &&
            wsUri.scheme.equals("wss", ignoreCase = true) &&
            wsUri.userInfo == null &&
            wsUri.host.equals("generativelanguage.googleapis.com", ignoreCase = true)
        if (!wsValid) {
            return@coroutineScope false
        }

        val setupDone = CompletableDeferred<Boolean>()
        val incoming = Channel<String>(Channel.UNLIMITED)
        val req = Request.Builder().url(session.wsUrl).build()

        val ws: WebSocket = wsClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val sent = webSocket.send(buildSetupFrame(session.model, session.voiceName))
                if (!sent && !setupDone.isCompleted) {
                    setupDone.complete(false)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                incoming.trySend(text)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                incoming.trySend(bytes.utf8())
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!setupDone.isCompleted) setupDone.complete(false)
                incoming.close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w("SpeakXLiveWs", "WebSocket failure: ${t.javaClass.simpleName} (code=${response?.code})")
                if (!setupDone.isCompleted) setupDone.complete(false)
                incoming.close()
            }
        })

        var ready = false
        val reader = launch(Dispatchers.IO) {
            for (raw in incoming) {
                val frame = parseServerMessage(raw)
                if (frame.errorMessage.isNotEmpty() && !setupDone.isCompleted) {
                    Log.w("SpeakXLiveWs", "Server rejected live setup: ${frame.errorMessage.take(160)}")
                    setupDone.complete(false)
                    break
                }
                if (frame.setupComplete && !setupDone.isCompleted) {
                    setupDone.complete(true)
                    break
                }
            }
        }

        try {
            val setupOk = withTimeoutOrNull(8_000L) { setupDone.await() } == true
            reader.cancel()
            if (!setupOk) return@coroutineScope false

            val minBuffer = AudioRecord.getMinBufferSize(
                INPUT_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) return@coroutineScope false
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION, INPUT_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, FRAME_SAMPLES * 4)
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return@coroutineScope false
            }
            val echo = runCatching {
                if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(recorder.audioSessionId) else null
            }.getOrNull()
            val noise = runCatching {
                if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(recorder.audioSessionId) else null
            }.getOrNull()
            runCatching { echo?.enabled = true }
            runCatching { noise?.enabled = true }

            if (openingDirective.isNotBlank()) {
                ws.send(buildOpeningTurnFrame(openingDirective))
            }
            ready = true
            onReady()

            val packets = Channel<Packet>(Channel.UNLIMITED)
            val generation = AtomicInteger()

            val playback = launch(Dispatchers.IO) {
                var track: AudioTrack? = null
                var trackRate = 0
                var currentGeneration = 0
                fun releaseTrack() {
                    track?.let {
                        runCatching { it.pause() }
                        runCatching { it.flush() }
                        it.release()
                    }
                    track = null
                }
                try {
                    for (packet in packets) {
                        if (packet.generation != generation.get()) continue
                        if (currentGeneration != packet.generation) {
                            releaseTrack()
                            currentGeneration = packet.generation
                            onPlayback(false)
                        }
                        if (packet.bytes.isEmpty()) continue
                        if (track == null || trackRate != packet.rate) {
                            releaseTrack()
                            val buffer = AudioTrack.getMinBufferSize(
                                packet.rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                            )
                            if (buffer <= 0) continue
                            val newTrack = AudioTrack.Builder()
                                .setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                                )
                                .setAudioFormat(
                                    AudioFormat.Builder().setSampleRate(packet.rate)
                                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                                )
                                .setBufferSizeInBytes(maxOf(buffer, packet.rate / 5))
                                .setTransferMode(AudioTrack.MODE_STREAM).build()
                            if (newTrack.state != AudioTrack.STATE_INITIALIZED) {
                                newTrack.release()
                                continue
                            }
                            track = newTrack
                            trackRate = packet.rate
                            newTrack.play()
                        }
                        onPlayback(true)
                        var offset = 0
                        while (offset < packet.bytes.size && isActive && generation.get() == packet.generation) {
                            val written = requireNotNull(track).write(
                                packet.bytes, offset, minOf(960, packet.bytes.size - offset)
                            )
                            if (written <= 0) break
                            offset += written
                        }
                        if (packets.isEmpty) {
                            delay(100)
                            if (packets.isEmpty) onPlayback(false)
                        }
                    }
                } finally {
                    releaseTrack()
                    onPlayback(false)
                }
            }

            val capture = launch(Dispatchers.IO) {
                val samples = ShortArray(FRAME_SAMPLES)
                val bytes = ByteBuffer.allocate(FRAME_SAMPLES * 2).order(ByteOrder.LITTLE_ENDIAN)
                var recording = false
                try {
                    while (isActive) {
                        if (muted()) {
                            if (recording) {
                                runCatching { recorder.stop() }
                                recording = false
                                onLevel(0f)
                                repeat(4) {
                                    if (muted()) {
                                        ws.send(buildRealtimeAudioFrame(ByteArray(1280)))
                                        delay(100)
                                    }
                                }
                            }
                            delay(50)
                            continue
                        }
                        if (!recording) {
                            recorder.startRecording()
                            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) break
                            recording = true
                        }
                        val count = recorder.read(samples, 0, samples.size)
                        if (count <= 0) break
                        if (muted()) continue
                        onLevel(LiveAudio.level(samples, count))
                        bytes.clear()
                        for (i in 0 until count) bytes.putShort(samples[i])
                        ws.send(buildRealtimeAudioFrame(bytes.array().copyOf(count * 2)))
                    }
                } finally {
                    if (recording) runCatching { recorder.stop() }
                    onLevel(0f)
                }
            }

            try {
                for (raw in incoming) {
                    val frame = parseServerMessage(raw)
                    if (frame.errorMessage.isNotEmpty()) {
                        Log.w("SpeakXLiveWs", "Live stream error: ${frame.errorMessage.take(160)}")
                        break
                    }
                    if (frame.interrupted) {
                        val next = generation.incrementAndGet()
                        packets.trySend(Packet(next, ByteArray(0), OUTPUT_RATE))
                    }
                    if (frame.userTranscript.isNotEmpty()) {
                        onTranscript("USER", frame.userTranscript)
                    }
                    if (frame.modelTranscript.isNotEmpty()) {
                        onTranscript("TUTOR", frame.modelTranscript)
                    }
                    frame.audioChunks.forEach { (rate, chunk) ->
                        packets.trySend(Packet(generation.get(), chunk, rate))
                    }
                }
            } finally {
                capture.cancel()
                playback.cancel()
                packets.close()
                withContext(NonCancellable) {
                    capture.join()
                    playback.join()
                    runCatching { echo?.release() }
                    runCatching { noise?.release() }
                    recorder.release()
                }
            }
            return@coroutineScope ready
        } finally {
            reader.cancel()
            incoming.close()
            runCatching { ws.close(1000, "Session ended") }
        }
    }
}
