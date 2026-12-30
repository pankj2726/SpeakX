package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import com.google.firebase.ai.type.InlineData
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Owns the microphone and speaker for one live session. */
@OptIn(PublicPreviewAPI::class)
internal object LiveAudio {
    private const val INPUT_RATE = 16_000
    private const val FRAME_SAMPLES = INPUT_RATE / 50
    private const val OUTPUT_RATE = 24_000
    private val ratePattern = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

    fun level(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var power = 0.0
        for (i in 0 until count) {
            val sample = samples[i].toDouble() / 32768.0
            power += sample * sample
        }
        return sqrt(power / count).toFloat().coerceIn(0f, 1f)
    }

    private data class Packet(val generation: Int, val bytes: ByteArray, val rate: Int)

    @SuppressLint("MissingPermission")
    suspend fun run(
        session: LiveSession,
        muted: () -> Boolean,
        onReady: () -> Unit,
        onLevel: (Float) -> Unit,
        onContent: (LiveServerContent) -> Unit,
        onPlayback: (Boolean) -> Unit
    ) = withContext(Dispatchers.IO) { coroutineScope {
        val minBuffer = AudioRecord.getMinBufferSize(
            INPUT_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        check(minBuffer > 0) { "Microphone input format is unavailable." }
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION, INPUT_RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, FRAME_SAMPLES * 4)
        )
        check(recorder.state == AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            "Microphone could not be initialized."
        }
        val echo = runCatching {
            if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(recorder.audioSessionId) else null
        }.getOrNull()
        val noise = runCatching {
            if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(recorder.audioSessionId) else null
        }.getOrNull()
        runCatching { echo?.enabled = true }
        runCatching { noise?.enabled = true }

        val packets = Channel<Packet>(Channel.UNLIMITED)
        val generation = AtomicInteger()
        val playbackReported = java.util.concurrent.atomic.AtomicBoolean(false)
        fun reportPlayback(playing: Boolean) {
            if (playbackReported.compareAndSet(!playing, playing)) {
                onPlayback(playing)
            }
        }
        val playback = launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            var trackRate = 0
            var currentGeneration = 0
            fun buildTrack(rate: Int): AudioTrack {
                val buffer = AudioTrack.getMinBufferSize(
                    rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                check(buffer > 0) { "Speaker output format is unavailable." }
                val newTrack = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(maxOf(buffer, rate / 8))
                    .setTransferMode(AudioTrack.MODE_STREAM).build()
                check(newTrack.state == AudioTrack.STATE_INITIALIZED) { "Speaker could not be initialized." }
                newTrack.play()
                return newTrack
            }
            fun releaseTrack() {
                track?.let {
                    runCatching { it.pause() }
                    runCatching { it.flush() }
                    it.release()
                }
                track = null
            }
            try {
                // Pre-warm the 24kHz playback track immediately so the first tutor syllable plays with zero lag.
                runCatching {
                    track = buildTrack(OUTPUT_RATE)
                    trackRate = OUTPUT_RATE
                }
                for (packet in packets) {
                    if (packet.generation != generation.get()) continue
                    if (currentGeneration != packet.generation) {
                        releaseTrack()
                        currentGeneration = packet.generation
                        reportPlayback(false)
                    }
                    if (packet.bytes.isEmpty()) continue
                    if (track == null || trackRate != packet.rate) {
                        releaseTrack()
                        track = buildTrack(packet.rate)
                        trackRate = packet.rate
                    }
                    reportPlayback(true)
                    var offset = 0
                    while (offset < packet.bytes.size && isActive && generation.get() == packet.generation) {
                        val written = requireNotNull(track).write(packet.bytes, offset, minOf(960, packet.bytes.size - offset))
                        if (written <= 0) break
                        offset += written
                    }
                    if (packets.isEmpty) {
                        delay(80)
                        if (packets.isEmpty) reportPlayback(false)
                    }
                }
            } finally {
                releaseTrack()
                reportPlayback(false)
            }
        }
        val capture = launch(Dispatchers.IO) {
            val samples = ShortArray(FRAME_SAMPLES)
            val bytes = ByteBuffer.allocate(FRAME_SAMPLES * 2).order(ByteOrder.LITTLE_ENDIAN)
            var recording = false
            val ready = java.util.concurrent.atomic.AtomicBoolean(false)
            fun markReady() {
                if (ready.compareAndSet(false, true)) onReady()
            }
            var lastLevelSentAt = 0L
            var lastSentLevel = -1f
            try {
                while (isActive) {
                    if (muted()) {
                        markReady()
                        if (recording) {
                            recorder.stop()
                            recording = false
                            lastSentLevel = 0f
                            onLevel(0f)
                            // Let automatic activity detection finish the last turn cleanly.
                            repeat(5) {
                                if (muted()) {
                                    session.sendAudioRealtime(InlineData(ByteArray(3200), "audio/pcm;rate=$INPUT_RATE"))
                                    delay(80)
                                }
                            }
                        }
                        delay(35)
                        continue
                    }
                    if (!recording) {
                        recorder.startRecording()
                        check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            "Microphone could not start."
                        }
                        recording = true
                        markReady()
                    }
                    val count = recorder.read(samples, 0, samples.size)
                    if (count == 0) {
                        delay(10)
                        continue
                    }
                    if (count < 0) {
                        Log.w("SpeakXLiveAudio", "AudioRecord.read returned $count")
                        break
                    }
                    if (muted()) continue
                    val lvl = level(samples, count)
                    val nowMs = android.os.SystemClock.elapsedRealtime()
                    if (nowMs - lastLevelSentAt >= 55L || kotlin.math.abs(lvl - lastSentLevel) >= 0.08f) {
                        lastLevelSentAt = nowMs
                        lastSentLevel = lvl
                        onLevel(lvl)
                    }
                    bytes.clear()
                    for (i in 0 until count) bytes.putShort(samples[i])
                    session.sendAudioRealtime(InlineData(bytes.array().copyOf(count * 2), "audio/pcm;rate=$INPUT_RATE"))
                }
            } finally {
                if (recording) runCatching { recorder.stop() }
                onLevel(0f)
            }
        }
        try {
            session.receive().collect { message ->
                if (message is LiveServerContent) {
                    if (message.interrupted) {
                        val next = generation.incrementAndGet()
                        packets.trySend(Packet(next, ByteArray(0), OUTPUT_RATE))
                    }
                    onContent(message)
                    message.content?.parts?.filterIsInstance<InlineDataPart>()?.forEach { part ->
                        if (part.mimeType.startsWith("audio/pcm", ignoreCase = true)) {
                            // Signal Speaking ONCE on transition instead of every PCM chunk.
                            reportPlayback(true)
                            val rate = ratePattern.find(part.mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                ?: OUTPUT_RATE
                            packets.trySend(Packet(generation.get(), part.inlineData, rate))
                        }
                    }
                }
            }
        } finally {
            capture.cancel()
            playback.cancel()
            packets.close()
            // Unblock recorder.read() immediately and bound teardown so disconnect/retry never hangs.
            withContext(NonCancellable) {
                runCatching { recorder.stop() }
                withTimeoutOrNull(1_500L) {
                    capture.join()
                    playback.join()
                }
                runCatching { echo?.release() }
                runCatching { noise?.release() }
                runCatching { recorder.release() }
            }
        }
    } }
}
