package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "SpeakXVoice"
private val LIVE_MODELS = listOf("gemini-3.8-live", "gemini-4-live", "gemini-2.5-flash-native-audio-latest")
private val TTS_MODELS = listOf("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-3.1-flash-tts-preview")
private const val DEFAULT_TTS_SAMPLE_RATE = 24_000
private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

sealed interface LiveConnectionState {
    data object Disconnected : LiveConnectionState
    data object Connecting : LiveConnectionState
    data object Connected : LiveConnectionState
    data class Error(val message: String) : LiveConnectionState
}

/**
 * Voice engine for SpeakX.
 *  - Live two-way voice calls (Speak tab, Job Interview Simulator) over the Gemini Live API via
 *    Firebase AI Logic, with barge-in and transcripts.
 *  - Spoken clips (story narration, model pronunciation) via Gemini TTS streamed to an
 *    [AudioTrack], falling back to the device text-to-speech engine when Gemini is unavailable.
 */
@OptIn(PublicPreviewAPI::class)
class VoiceController(private val context: Context, private val cloud: Boolean) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // ---- Live session -----------------------------------------------------------------------
    private var liveSession: LiveSession? = null
    private var liveConnectJob: Job? = null
    private var aiSpeakingDecayJob: Job? = null
    private var userSpeakingDecayJob: Job? = null
    private var transcriptCallback: ((speaker: String, text: String) -> Unit)? = null

    private val _liveState = MutableStateFlow<LiveConnectionState>(LiveConnectionState.Disconnected)
    val liveState: StateFlow<LiveConnectionState> = _liveState.asStateFlow()

    private val _isLiveMuted = MutableStateFlow(false)
    val isLiveMuted: StateFlow<Boolean> = _isLiveMuted.asStateFlow()

    private val _isAiSpeaking = MutableStateFlow(false)
    val isAiSpeaking: StateFlow<Boolean> = _isAiSpeaking.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private val _liveOutputCaption = MutableStateFlow("")
    val liveOutputCaption: StateFlow<String> = _liveOutputCaption.asStateFlow()

    // ---- Clips ------------------------------------------------------------------------------
    private var clipJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    private val audioTrackLock = Any()
    private var deviceTts: TextToSpeech? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    fun hasMicPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    // =========================================================================================
    // Live calls
    // =========================================================================================

    @SuppressLint("MissingPermission")
    fun startLiveCall(
        voiceName: String,
        systemPrompt: String,
        openingDirective: String,
        onTranscriptChunk: (speaker: String, text: String) -> Unit
    ) {
        if (!hasMicPermission()) {
            _liveState.value = LiveConnectionState.Error("Microphone permission is needed to talk live.")
            return
        }

        stopSpeaking()
        disconnectLive()
        _voiceError.value = null
        _liveOutputCaption.value = ""
        _isLiveMuted.value = false
        _liveState.value = LiveConnectionState.Connecting
        transcriptCallback = onTranscriptChunk

        liveConnectJob = engineScope.launch {
            try {
                val config = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(voice = Voice(voiceName))
                    inputAudioTranscription = AudioTranscriptionConfig()
                    outputAudioTranscription = AudioTranscriptionConfig()
                }

                var session: LiveSession? = null
                var lastError: Exception? = null
                for (candidate in LIVE_MODELS) {
                    try {
                        val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                            modelName = candidate,
                            generationConfig = config,
                            systemInstruction = content { text(systemPrompt) }
                        )
                        session = withTimeout(25_000L) { liveModel.connect() }
                        Log.i(TAG, "Live connected using $candidate")
                        break
                    } catch (e: TimeoutCancellationException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        Log.w(TAG, "Live failed on $candidate: ${e.javaClass.simpleName}")
                        if (!shouldTryFallbackModel(e)) throw e
                    }
                }
                if (session == null) {
                    throw lastError ?: IllegalStateException("No live voice model is available.")
                }
                liveSession = session
                session.startAudioConversation(buildAudioConfig())
                _liveState.value = LiveConnectionState.Connected

                if (openingDirective.isNotBlank()) {
                    try {
                        session.send(openingDirective)
                    } catch (e: Exception) {
                        Log.w(TAG, "Opening line failed: ${e.javaClass.simpleName}")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _liveState.value = LiveConnectionState.Error("The call timed out. Check your internet and try again.")
                cleanupLiveSessionOnly()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live session failed: ${e.javaClass.simpleName}")
                _liveState.value = LiveConnectionState.Error(formatVoiceError(e))
                cleanupLiveSessionOnly()
            }
        }
    }

    private fun buildAudioConfig() = liveAudioConversationConfig {
        enableInterruptions = true
        transcriptHandler = { inputTranscription, outputTranscription ->
            val userText = inputTranscription?.text.orEmpty()
            val modelText = outputTranscription?.text.orEmpty()
            if (userText.isNotEmpty()) {
                engineScope.launch {
                    _isUserSpeaking.value = true
                    _isAiSpeaking.value = false
                    transcriptCallback?.invoke("USER", userText)
                    userSpeakingDecayJob?.cancel()
                    userSpeakingDecayJob = launch {
                        delay(1_200L)
                        _isUserSpeaking.value = false
                    }
                }
            }
            if (modelText.isNotEmpty()) {
                engineScope.launch {
                    if (!_isAiSpeaking.value) _liveOutputCaption.value = ""
                    _isAiSpeaking.value = true
                    _isUserSpeaking.value = false
                    _liveOutputCaption.value = (_liveOutputCaption.value + modelText).takeLast(220)
                    transcriptCallback?.invoke("TUTOR", modelText)
                    aiSpeakingDecayJob?.cancel()
                    aiSpeakingDecayJob = launch {
                        delay(1_800L)
                        _isAiSpeaking.value = false
                    }
                }
            }
        }
        goAwayHandler = {
            engineScope.launch {
                _voiceError.value = "This call reached its time limit. End it and start a new one to continue."
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun toggleLiveMute() {
        val session = liveSession ?: return
        if (_liveState.value != LiveConnectionState.Connected) return

        val shouldMute = !_isLiveMuted.value
        _isLiveMuted.value = shouldMute
        if (shouldMute) {
            try {
                session.stopAudioConversation()
                _isUserSpeaking.value = false
                _isAiSpeaking.value = false
            } catch (e: Exception) {
                _isLiveMuted.value = false
                _voiceError.value = "Could not mute the microphone. The call has ended."
                disconnectLive()
            }
        } else {
            if (!hasMicPermission()) {
                _isLiveMuted.value = true
                return
            }
            engineScope.launch {
                try {
                    session.startAudioConversation(buildAudioConfig())
                } catch (e: Exception) {
                    Log.e(TAG, "Unmute failed: ${e.javaClass.simpleName}")
                    _isLiveMuted.value = true
                }
            }
        }
    }

    fun disconnectLive() {
        liveConnectJob?.cancel()
        liveConnectJob = null
        aiSpeakingDecayJob?.cancel()
        userSpeakingDecayJob?.cancel()
        _isAiSpeaking.value = false
        _isUserSpeaking.value = false
        _isLiveMuted.value = false
        _liveState.value = LiveConnectionState.Disconnected
        transcriptCallback = null
        cleanupLiveSessionOnly()
    }

    private fun cleanupLiveSessionOnly() {
        val session = liveSession ?: return
        liveSession = null
        engineScope.launch(Dispatchers.IO) {
            try {
                session.stopAudioConversation()
            } catch (_: Exception) {
            }
            try {
                session.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun shouldTryFallbackModel(e: Exception): Boolean {
        val text = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        // App Check and auth problems are not fixed by another model name.
        return !(text.contains("app check") || text.contains("appcheck") ||
            text.contains("unauthenticated") || text.contains("permission_denied"))
    }

    private fun formatVoiceError(e: Exception): String {
        val lower = (e.localizedMessage ?: e.message ?: "").lowercase()
        return when {
            lower.contains("app check") || lower.contains("appcheck") || lower.contains("403") ->
                "This build is not allowed to use live voice yet. Please update the app."
            lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") ->
                "Live voice is busy right now. Please try again in a moment."
            lower.contains("network") || lower.contains("unable to resolve host") || lower.contains("connection") ->
                "No connection. Check your internet and try again."
            else -> "Live voice is unavailable right now. Please try again later."
        }
    }

    // =========================================================================================
    // Clips (story narration, model pronunciation)
    // =========================================================================================

    /** Fire-and-forget clip, e.g. the speaker button next to a word. */
    fun speak(text: String, voiceName: String, slow: Boolean) {
        stopSpeaking()
        clipJob = engineScope.launch { speakAndAwait(text, voiceName, slow) }
    }

    /**
     * Speaks [text] and suspends until playback ends. Returns false if nothing could be played.
     * Cancelling the caller stops the audio.
     */
    suspend fun speakAndAwait(text: String, voiceName: String, slow: Boolean): Boolean {
        val clean = text.replace("*", "").replace("#", "").trim()
        if (clean.isBlank()) return false
        _voiceError.value = null
        return try {
            if (cloud && speakWithGemini(clean, voiceName, slow)) true else speakWithDeviceTts(clean, slow)
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    private suspend fun speakWithGemini(text: String, voiceName: String, slow: Boolean): Boolean {
        _isSynthesizing.value = true
        try {
            val pace = if (slow) "slowly and clearly, at a learner's pace" else "clearly and naturally"
            val prompt = "Say the exact text inside the quotes verbatim ($pace). Do not add any words:\n\"$text\""
            var response: GenerateContentResponse? = null
            for (candidate in TTS_MODELS) {
                try {
                    val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                        modelName = candidate,
                        generationConfig = generationConfig {
                            responseModalities = listOf(ResponseModality.AUDIO)
                            speechConfig = SpeechConfig(voice = Voice(voiceName))
                        }
                    )
                    response = withTimeout(30_000L) { model.generateContent(prompt) }
                    break
                } catch (e: TimeoutCancellationException) {
                    return false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "TTS failed on $candidate: ${e.javaClass.simpleName}")
                    if (!shouldTryFallbackModel(e)) return false
                }
            }
            val audioPart = response?.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
            if (audioPart == null || audioPart.inlineData.isEmpty()) return false

            val sampleRate = SAMPLE_RATE_REGEX.find(audioPart.mimeType)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_TTS_SAMPLE_RATE
            _isSynthesizing.value = false
            _isSpeaking.value = true
            playPcmBytes(audioPart.inlineData, sampleRate, slow)
            return true
        } finally {
            _isSynthesizing.value = false
        }
    }

    private suspend fun ensureDeviceTts(): TextToSpeech? {
        deviceTts?.let { return it }
        return suspendCancellableCoroutine { cont ->
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                val ready = engine
                if (status == TextToSpeech.SUCCESS && ready != null) {
                    ready.language = Locale.forLanguageTag("en-IN")
                    deviceTts = ready
                    if (cont.isActive) cont.resume(ready)
                } else {
                    ready?.shutdown()
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private suspend fun speakWithDeviceTts(text: String, slow: Boolean): Boolean {
        val tts = withContext(Dispatchers.Main) { ensureDeviceTts() } ?: run {
            _voiceError.value = "Audio is unavailable on this device right now."
            return false
        }
        tts.setSpeechRate(if (slow) 0.75f else 0.95f)
        _isSpeaking.value = true
        return suspendCancellableCoroutine { cont ->
            val id = "speakx-${System.nanoTime()}"
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id && cont.isActive) cont.resume(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id && cont.isActive) cont.resume(false)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    if (utteranceId == id && cont.isActive) cont.resume(false)
                }
            })
            cont.invokeOnCancellation { tts.stop() }
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id) != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    }

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        synchronized(audioTrackLock) {
            if (activeAudioTrack === track) activeAudioTrack = null
            try {
                track.pause()
                track.flush()
            } catch (_: Exception) {
            }
            try {
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun playPcmBytes(raw: ByteArray, sampleRateHint: Int, slow: Boolean) = withContext(Dispatchers.IO) {
        val isWav = raw.size > 44 &&
            raw[0] == 'R'.code.toByte() && raw[1] == 'I'.code.toByte() &&
            raw[2] == 'F'.code.toByte() && raw[3] == 'F'.code.toByte()
        val sampleRate = if (isWav) {
            val rate = (raw[24].toInt() and 0xFF) or ((raw[25].toInt() and 0xFF) shl 8) or
                ((raw[26].toInt() and 0xFF) shl 16) or ((raw[27].toInt() and 0xFF) shl 24)
            if (rate in 8_000..96_000) rate else sampleRateHint
        } else {
            sampleRateHint
        }
        val pcm = if (isWav) raw.copyOfRange(44, raw.size) else raw

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = track
        try {
            if (slow) {
                runCatching { track.playbackParams = PlaybackParams().setSpeed(0.85f) }
            }
            track.play()
            var offset = 0
            while (offset < pcm.size && isActive) {
                val written = track.write(pcm, offset, minOf(4096, pcm.size - offset))
                if (written < 0) break
                offset += written
            }
            if (isActive) delay(220L)
        } finally {
            releaseTrackSafely(track)
        }
    }

    fun stopSpeaking() {
        clipJob?.cancel()
        clipJob = null
        val track = synchronized(audioTrackLock) {
            val current = activeAudioTrack
            activeAudioTrack = null
            current
        }
        releaseTrackSafely(track)
        runCatching { deviceTts?.stop() }
        _isSynthesizing.value = false
        _isSpeaking.value = false
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        disconnectLive()
        stopSpeaking()
        runCatching { deviceTts?.shutdown() }
        deviceTts = null
        engineScope.cancel()
    }
}
