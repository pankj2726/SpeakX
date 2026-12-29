package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import android.util.Log
import com.example.data.LiveTokenResult
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

private const val WS_TAG = "SpeakXLiveWs"
private const val INPUT_SAMPLE_RATE = 16_000
private const val OUTPUT_SAMPLE_RATE = 24_000

/**
 * Lightweight OkHttp WebSocket client for Gemini Live `v1beta` `BidiGenerateContentConstrained`
 * using single-use ephemeral tokens minted by `createLiveTokenFn` (no API key on device).
 * Supports 16 kHz PCM mic uplink, 24 kHz 16-bit LE mono PCM playback, input/output transcriptions,
 * and `sessionResumption` handle tracking.
 */
object LiveTranslatorWsClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
    }

    sealed interface WsEvent {
        data object Open : WsEvent
        data class InputText(val text: String) : WsEvent
        data class OutputText(val text: String) : WsEvent
        data class AudioChunk(val pcm: ByteArray) : WsEvent
        data class ResumeHandle(val handle: String) : WsEvent
        data object Interrupted : WsEvent
        data class Closed(val error: String?) : WsEvent
    }

    @SuppressLint("MissingPermission")
    suspend fun run(
        token: LiveTokenResult,
        onReady: () -> Unit,
        onInputTranscript: (String) -> Unit,
        onOutputTranscript: (String) -> Unit,
        onInterrupted: () -> Unit,
        onResumeHandle: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val url = "${token.wsUrl}?access_token=${java.net.URLEncoder.encode(token.token, "UTF-8")}"
        val events = Channel<WsEvent>(Channel.BUFFERED)
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                events.trySend(WsEvent.Open)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseServerJson(text, events)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = response?.code?.let { "HTTP $it" } ?: (t.javaClass.simpleName)
                Log.w(WS_TAG, "Live WS failure: $msg")
                events.trySend(WsEvent.Closed(msg))
                events.close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                events.trySend(WsEvent.Closed(null))
                events.close()
            }
        }

        val ws = httpClient.newWebSocket(Request.Builder().url(url).build(), listener)
        val track = createOutputTrack()
        val recorder = createInputRecorder()
        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                throw SecurityException("Microphone unavailable.")
            }
            coroutineScope {
                val sender = launch(Dispatchers.IO) {
                    val buf = ByteArray(INPUT_SAMPLE_RATE / 10 * 2) // 100 ms PCM16
                    recorder.startRecording()
                    while (isActive) {
                        val read = recorder.read(buf, 0, buf.size)
                        if (read <= 0) continue
                        val b64 = Base64.encodeToString(buf, 0, read, Base64.NO_WRAP)
                        val frame = JSONObject().put(
                            "realtimeInput",
                            JSONObject().put(
                                "mediaChunks",
                                org.json.JSONArray().put(
                                    JSONObject()
                                        .put("mimeType", "audio/pcm;rate=$INPUT_SAMPLE_RATE")
                                        .put("data", b64)
                                )
                            )
                        )
                        if (!ws.send(frame.toString())) break
                    }
                }
                try {
                    track?.play()
                    var opened = false
                    for (ev in events) {
                        when (ev) {
                            WsEvent.Open -> {
                                if (!opened) {
                                    opened = true
                                    onReady()
                                }
                            }
                            is WsEvent.InputText -> onInputTranscript(ev.text)
                            is WsEvent.OutputText -> onOutputTranscript(ev.text)
                            is WsEvent.AudioChunk -> {
                                track?.write(ev.pcm, 0, ev.pcm.size)
                            }
                            is WsEvent.ResumeHandle -> onResumeHandle(ev.handle)
                            WsEvent.Interrupted -> {
                                runCatching { track?.flush() }
                                onInterrupted()
                            }
                            is WsEvent.Closed -> {
                                if (ev.error != null) {
                                    throw IllegalStateException("Live translator closed (${ev.error}).")
                                }
                                break
                            }
                        }
                    }
                } finally {
                    sender.cancel()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            runCatching { ws.close(1000, "done") }
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
            runCatching { track?.pause(); track?.flush(); track?.stop(); track?.release() }
        }
    }

    private fun parseServerJson(raw: String, out: Channel<WsEvent>) {
        runCatching {
            val root = JSONObject(raw)
            root.optJSONObject("sessionResumptionUpdate")
                ?.optString("newHandle")
                ?.takeIf { it.isNotBlank() }
                ?.let { out.trySend(WsEvent.ResumeHandle(it)) }

            val content = root.optJSONObject("serverContent") ?: return
            if (content.optBoolean("interrupted", false)) {
                out.trySend(WsEvent.Interrupted)
            }
            content.optJSONObject("inputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotEmpty() }
                ?.let { out.trySend(WsEvent.InputText(it)) }
            content.optJSONObject("outputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotEmpty() }
                ?.let { out.trySend(WsEvent.OutputText(it)) }
            val parts = content.optJSONObject("modelTurn")?.optJSONArray("parts") ?: return
            for (i in 0 until parts.length()) {
                val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                val mime = inline.optString("mimeType").lowercase(Locale.ROOT)
                val b64 = inline.optString("data")
                if (mime.startsWith("audio/") && b64.isNotBlank()) {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    if (bytes.isNotEmpty()) out.trySend(WsEvent.AudioChunk(bytes))
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createInputRecorder(): AudioRecord {
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2
        )
    }

    private fun createOutputTrack(): AudioTrack? = runCatching {
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(OUTPUT_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
            .takeIf { it.state == AudioTrack.STATE_INITIALIZED }
    }.getOrNull()
}
