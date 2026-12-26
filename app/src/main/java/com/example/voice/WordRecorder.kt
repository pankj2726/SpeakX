package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** A short spoken-word recording: WAV bytes for analysis plus a loudness envelope for the UI. */
class WordRecording(val wav: ByteArray, val envelope: List<Float>, val hadSpeech: Boolean)

/**
 * Records one spoken word (16 kHz mono PCM) for pronunciation feedback. Recording stops by
 * itself after the learner goes quiet, or after [MAX_MS]. Audio stays in memory only.
 */
object WordRecorder {
    private const val SAMPLE_RATE = 16_000
    private const val MAX_MS = 4_000
    private const val FRAME_MS = 50
    private const val SPEECH_LEVEL = 0.06f
    private const val SILENCE_FRAMES_TO_STOP = 14 // 700 ms of quiet after speech

    /** The caller must hold RECORD_AUDIO. Returns null when the microphone cannot be opened. */
    @SuppressLint("MissingPermission")
    suspend fun record(
        maxMs: Int = MAX_MS,
        silenceFramesToStop: Int = SILENCE_FRAMES_TO_STOP,
        shouldStopEarly: () -> Boolean = { false },
        onLevel: (Float) -> Unit
    ): WordRecording? = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return@withContext null
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (_: Exception) {
            return@withContext null
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }

        val frame = ShortArray(SAMPLE_RATE * FRAME_MS / 1000)
        val bytes = ByteBuffer.allocate(frame.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        val pcm = ByteArrayOutputStream()
        val envelope = ArrayList<Float>()
        var heardSpeech = false
        var quietFrames = 0
        try {
            recorder.startRecording()
            val maxFrames = maxMs / FRAME_MS
            while (isActive && envelope.size < maxFrames && !shouldStopEarly()) {
                val read = recorder.read(frame, 0, frame.size)
                if (read <= 0) break
                var peak = 0
                bytes.clear()
                for (i in 0 until read) {
                    val sample = frame[i]
                    bytes.putShort(sample)
                    val magnitude = abs(sample.toInt())
                    if (magnitude > peak) peak = magnitude
                }
                pcm.write(bytes.array(), 0, read * 2)
                val level = (peak / 32768f).coerceIn(0f, 1f)
                envelope.add(level)
                onLevel(level)
                if (level >= SPEECH_LEVEL) {
                    heardSpeech = true
                    quietFrames = 0
                } else if (heardSpeech) {
                    quietFrames++
                    if (quietFrames >= silenceFramesToStop) break
                }
            }
        } catch (_: Exception) {
            return@withContext null
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
            onLevel(0f)
        }
        WordRecording(toWav(pcm.toByteArray()), envelope, heardSpeech)
    }

    /** Wraps raw 16-bit mono PCM in a 44-byte WAV header. */
    fun toWav(pcm: ByteArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + pcm.size)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(1) // mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcm.size)
        return header.array() + pcm
    }
}
