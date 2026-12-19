package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.VoiceOption
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import com.example.model.GEMINI_LIVE_MODEL_ID
import com.example.model.GEMINI_TTS_MODEL_ID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "SpeakXGeminiVoice"
private const val GEMINI_LIVE_MODEL = GEMINI_LIVE_MODEL_ID
private const val GEMINI_TTS_MODEL = GEMINI_TTS_MODEL_ID
private const val DEFAULT_TTS_SAMPLE_RATE = 24_000
private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

sealed interface LiveConnectionState {
    data object Disconnected : LiveConnectionState
    data object Connecting : LiveConnectionState
    data object Connected : LiveConnectionState
    data class Error(val message: String) : LiveConnectionState
}

/**
 * Pure Google Gemini Native Audio & Live Conversation Engine.
 * - Real-time bidirectional voice calls via `Firebase.ai.liveModel("gemini-3.1-flash-live-preview")`
 *   strictly bound to the selected built-in Gemini HD voice (`Charon`, `Kore`, `Puck`, `Aoede`)
 *   with native barge-in interruptions and transcriptions.
 * - On-demand natural speech synthesis (voice previews, Word of the Day, Dictionary headwords,
 *   Tenses, Idioms, Slangs, lessons, and pronunciation models) via `gemini-3.1-flash-tts-preview`
 *   streamed over Android `AudioTrack`.
 * - Zero robotic Android `TextToSpeech`.
 */
@OptIn(PublicPreviewAPI::class)
class VoiceController(private val context: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // --- Gemini Live Bidirectional Session State ---
    private var liveSession: LiveSession? = null
    private var liveConnectJob: Job? = null
    private var aiSpeakingDecayJob: Job? = null
    private var userSpeakingDecayJob: Job? = null
    private var lastTranscriptCallback: ((speaker: String, chunkText: String) -> Unit)? = null

    private val _liveState = MutableStateFlow<LiveConnectionState>(LiveConnectionState.Disconnected)
    val liveState: StateFlow<LiveConnectionState> = _liveState.asStateFlow()

    private val _connectedVoiceName = MutableStateFlow<String?>(null)
    val connectedVoiceName: StateFlow<String?> = _connectedVoiceName.asStateFlow()

    private val _isLiveMuted = MutableStateFlow(false)
    val isLiveMuted: StateFlow<Boolean> = _isLiveMuted.asStateFlow()

    private val _isAiSpeaking = MutableStateFlow(false)
    val isAiSpeaking: StateFlow<Boolean> = _isAiSpeaking.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private val _liveInputCaption = MutableStateFlow("")
    val liveInputCaption: StateFlow<String> = _liveInputCaption.asStateFlow()

    private val _liveOutputCaption = MutableStateFlow("")
    val liveOutputCaption: StateFlow<String> = _liveOutputCaption.asStateFlow()

    // --- Gemini Native HD TTS Clip State (Voice Previews, Toolkit, Lessons, Drills) ---
    private var ttsJob: Job? = null
    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _activeAudioTag = MutableStateFlow<String?>(null)
    val activeAudioTag: StateFlow<String?> = _activeAudioTag.asStateFlow()

    // --- Dictation Helper for Pronunciation, Confidence 60s, & Placement Drills ---
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceAmplitude = MutableStateFlow(0f)
    val voiceAmplitude: StateFlow<Float> = _voiceAmplitude.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _slowPlaybackEnabled = MutableStateFlow(false)
    val slowPlaybackEnabled: StateFlow<Boolean> = _slowPlaybackEnabled.asStateFlow()

    @Volatile
    var onLatencyMeasured: ((stage: String, latencyMs: Long) -> Unit)? = null

    fun setSlowPlayback(enabled: Boolean) {
        _slowPlaybackEnabled.value = enabled
        val track = activeAudioTrack ?: return
        runCatching {
            track.playbackParams = PlaybackParams().setSpeed(if (enabled) 0.75f else 1.0f)
        }
    }

    fun toggleSlowPlayback() {
        setSlowPlayback(!_slowPlaybackEnabled.value)
    }

    @SuppressLint("MissingPermission")
    fun startGeminiLiveCall(
        voiceOption: VoiceOption,
        systemPrompt: String,
        openingDirective: String,
        onTranscriptChunk: (speaker: String, text: String) -> Unit
    ) {
        val hasMicPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            _liveState.value = LiveConnectionState.Error("Microphone permission is required for Gemini Live voice.")
            _voiceError.value = "Please grant microphone permission to talk live with Gemini."
            return
        }

        stopSpeaking()
        disconnectGeminiLive()
        _voiceError.value = null
        _liveInputCaption.value = ""
        _liveOutputCaption.value = ""
        _isLiveMuted.value = false
        _connectedVoiceName.value = voiceOption.name
        _liveState.value = LiveConnectionState.Connecting
        lastTranscriptCallback = onTranscriptChunk

        liveConnectJob = engineScope.launch {
            try {
                val config = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(voice = Voice(voiceOption.geminiVoiceName))
                    inputAudioTranscription = AudioTranscriptionConfig()
                    outputAudioTranscription = AudioTranscriptionConfig()
                }

                val liveModel = Firebase.ai.liveModel(
                    modelName = GEMINI_LIVE_MODEL,
                    generationConfig = config,
                    systemInstruction = content { text(systemPrompt) }
                )

                val session = withTimeout(25_000L) {
                    liveModel.connect()
                }
                liveSession = session

                val audioConfig = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTranscription, outputTranscription ->
                        val userText = inputTranscription?.text.orEmpty()
                        val modelText = outputTranscription?.text.orEmpty()

                        if (userText.isNotEmpty()) {
                            engineScope.launch {
                                _isUserSpeaking.value = true
                                _isAiSpeaking.value = false
                                _liveInputCaption.value = (_liveInputCaption.value + userText).takeLast(240)
                                onTranscriptChunk("USER", userText)
                                scheduleUserSpeakingDecay()
                            }
                        }
                        if (modelText.isNotEmpty()) {
                            engineScope.launch {
                                _isAiSpeaking.value = true
                                _isUserSpeaking.value = false
                                _liveOutputCaption.value = (_liveOutputCaption.value + modelText).takeLast(320)
                                onTranscriptChunk("TUTOR", modelText)
                                scheduleAiSpeakingDecay()
                            }
                        }
                    }
                    goAwayHandler = {
                        engineScope.launch {
                            Log.w(TAG, "Gemini Live session received GoAway notice")
                            _voiceError.value = "Gemini Live session reached its time limit. Tap Reconnect to continue seamlessly."
                        }
                    }
                }

                session.startAudioConversation(audioConfig)
                _connectedVoiceName.value = voiceOption.name
                _liveState.value = LiveConnectionState.Connected

                if (openingDirective.isNotBlank()) {
                    try {
                        session.send(openingDirective)
                    } catch (e: Exception) {
                        Log.w(TAG, "Initial Live greeting trigger failed", e)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Live connection timed out", e)
                _liveState.value = LiveConnectionState.Error("Gemini Live connection timed out. Check your internet and tap Retry.")
                _voiceError.value = "Gemini Live connection timed out. Please retry."
                cleanupLiveSessionOnly()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live session failed", e)
                val msg = e.localizedMessage ?: "Unable to connect to Gemini Live voice."
                _liveState.value = LiveConnectionState.Error(msg)
                _voiceError.value = msg
                cleanupLiveSessionOnly()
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
                Log.w(TAG, "Error muting live audio", e)
            }
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                _isLiveMuted.value = true
                _voiceError.value = "Microphone permission is required to unmute."
                return
            }
            val callback = lastTranscriptCallback
            engineScope.launch {
                try {
                    val audioConfig = liveAudioConversationConfig {
                        enableInterruptions = true
                        goAwayHandler = {
                            engineScope.launch {
                                Log.w(TAG, "Gemini Live session received GoAway notice")
                                _voiceError.value = "Gemini Live session reached its time limit. Tap Reconnect to continue seamlessly."
                            }
                        }
                        transcriptHandler = { inputT, outputT ->
                            val u = inputT?.text.orEmpty()
                            val m = outputT?.text.orEmpty()
                            if (u.isNotEmpty()) {
                                engineScope.launch {
                                    _isUserSpeaking.value = true
                                    _isAiSpeaking.value = false
                                    _liveInputCaption.value = (_liveInputCaption.value + u).takeLast(240)
                                    callback?.invoke("USER", u)
                                    scheduleUserSpeakingDecay()
                                }
                            }
                            if (m.isNotEmpty()) {
                                engineScope.launch {
                                    _isAiSpeaking.value = true
                                    _isUserSpeaking.value = false
                                    _liveOutputCaption.value = (_liveOutputCaption.value + m).takeLast(320)
                                    callback?.invoke("TUTOR", m)
                                    scheduleAiSpeakingDecay()
                                }
                            }
                        }
                    }
                    session.startAudioConversation(audioConfig)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to resume audio after unmute", e)
                    _voiceError.value = e.localizedMessage ?: "Failed to unmute microphone."
                    _isLiveMuted.value = true
                }
            }
        }
    }

    fun sendTextToLiveSession(text: String): Boolean {
        val session = liveSession ?: return false
        if (_liveState.value != LiveConnectionState.Connected || session.isClosed()) return false
        engineScope.launch {
            try {
                _liveInputCaption.value = text
                session.send(text)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send text to LiveSession", e)
                _voiceError.value = e.localizedMessage ?: "Could not send message to Gemini Live."
            }
        }
        return true
    }

    fun disconnectGeminiLive() {
        liveConnectJob?.cancel()
        liveConnectJob = null
        aiSpeakingDecayJob?.cancel()
        userSpeakingDecayJob?.cancel()
        _isAiSpeaking.value = false
        _isUserSpeaking.value = false
        _isLiveMuted.value = false
        _connectedVoiceName.value = null
        _liveState.value = LiveConnectionState.Disconnected
        val sessionToClose = liveSession
        liveSession = null
        if (sessionToClose != null) {
            engineScope.launch(Dispatchers.IO) {
                try {
                    if (sessionToClose.isAudioConversationActive()) {
                        sessionToClose.stopAudioConversation()
                    }
                } catch (_: Exception) {
                }
                try {
                    sessionToClose.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun cleanupLiveSessionOnly() {
        _connectedVoiceName.value = null
        val s = liveSession
        liveSession = null
        if (s != null) {
            engineScope.launch(Dispatchers.IO) {
                try {
                    s.stopAudioConversation()
                } catch (_: Exception) {
                }
                try {
                    s.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun scheduleAiSpeakingDecay() {
        aiSpeakingDecayJob?.cancel()
        aiSpeakingDecayJob = engineScope.launch {
            delay(1_800L)
            _isAiSpeaking.value = false
        }
    }

    private fun scheduleUserSpeakingDecay() {
        userSpeakingDecayJob?.cancel()
        userSpeakingDecayJob = engineScope.launch {
            delay(1_200L)
            _isUserSpeaking.value = false
        }
    }

    /**
     * Synthesizes crisp natural audio using Google Gemini's built-in HD voice model
     * (`gemini-3.1-flash-tts-preview`) strictly matching `voiceOption.geminiVoiceName`
     * and streams raw PCM to Android `AudioTrack`.
     */
    fun speakWithGeminiVoice(
        text: String,
        voiceOption: VoiceOption,
        styleDirection: String = "Speak clearly and naturally.",
        audioTag: String? = null
    ) {
        val cleanText = text.replace("*", "").replace("#", "").trim()
        if (cleanText.isBlank()) return

        stopSpeaking()
        _voiceError.value = null
        _isSynthesizing.value = true
        _activeAudioTag.value = audioTag

        ttsJob = engineScope.launch {
            try {
                val ttsModel = Firebase.ai.generativeModel(
                    modelName = GEMINI_TTS_MODEL,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.AUDIO)
                        speechConfig = SpeechConfig(voice = Voice(voiceOption.geminiVoiceName))
                    }
                )

                // Exact verbatim read directive so the voice never alters its name or improvises
                val speedHint = if (_slowPlaybackEnabled.value) "slowly at 0.75x crisp learning pace" else styleDirection
                val prompt = "Say the exact text inside the quotes verbatim ($speedHint). Do not change any names or add extra words:\n\"$cleanText\""
                val synthStart = System.currentTimeMillis()
                val response = withTimeout(30_000L) {
                    ttsModel.generateContent(prompt)
                }
                onLatencyMeasured?.invoke("tts", System.currentTimeMillis() - synthStart)

                val audioPart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }

                if (audioPart == null || audioPart.inlineData.isEmpty()) {
                    _isSynthesizing.value = false
                    _activeAudioTag.value = null
                    _voiceError.value = "Gemini returned no audio data. Please try again."
                    return@launch
                }

                val sampleRate = SAMPLE_RATE_REGEX.find(audioPart.mimeType)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                    ?: DEFAULT_TTS_SAMPLE_RATE

                _isSynthesizing.value = false
                _isSpeaking.value = true

                playPcmBytes(audioPart.inlineData, sampleRate)

                _isSpeaking.value = false
                _activeAudioTag.value = null
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini HD TTS timed out", e)
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _activeAudioTag.value = null
                _voiceError.value = "Gemini voice synthesis timed out. Please try again."
            } catch (e: CancellationException) {
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _activeAudioTag.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini HD TTS failed", e)
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _activeAudioTag.value = null
                _voiceError.value = e.localizedMessage ?: "Could not play Gemini voice right now."
            }
        }
    }

    private val audioTrackLock = Any()

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        synchronized(audioTrackLock) {
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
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

    private suspend fun playPcmBytes(rawPcm: ByteArray, sampleRate: Int) = withContext(Dispatchers.IO) {
        val pcmData = if (rawPcm.size > 44 &&
            rawPcm[0] == 'R'.code.toByte() &&
            rawPcm[1] == 'I'.code.toByte() &&
            rawPcm[2] == 'F'.code.toByte() &&
            rawPcm[3] == 'F'.code.toByte()
        ) {
            rawPcm.copyOfRange(44, rawPcm.size)
        } else {
            rawPcm
        }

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
            if (_slowPlaybackEnabled.value) {
                runCatching {
                    track.playbackParams = PlaybackParams().setSpeed(0.75f)
                }
            }
            track.play()
            var offset = 0
            val chunkSize = 4096
            while (offset < pcmData.size && isActive) {
                val toWrite = minOf(chunkSize, pcmData.size - offset)
                val written = track.write(pcmData, offset, toWrite)
                if (written < 0) break
                offset += written
            }
            if (isActive) {
                delay(220L)
            }
        } finally {
            releaseTrackSafely(track)
        }
    }

    fun stopSpeaking() {
        ttsJob?.cancel()
        ttsJob = null
        val track = synchronized(audioTrackLock) {
            val current = activeAudioTrack
            activeAudioTrack = null
            current
        }
        releaseTrackSafely(track)
        _isSynthesizing.value = false
        _isSpeaking.value = false
        _activeAudioTag.value = null
    }

    // --- Dictation Helper for Pronunciation, Confidence 60s, & Placement ---
    fun startListening(
        localeTag: String = "en-IN",
        onFinalResult: (String) -> Unit
    ) {
        stopSpeaking()
        _voiceError.value = null
        _partialTranscript.value = ""

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceError.value = "Speech dictation is unavailable on this device—use the text field below."
            _isListening.value = false
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    _voiceAmplitude.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _voiceAmplitude.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _voiceAmplitude.value = 0f
                    _voiceError.value = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Try again or type below."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed to speak."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that clearly—tap mic to speak again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap mic when ready."
                        else -> "Dictation paused—tap mic or type below."
                    }
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _voiceAmplitude.value = 0f
                    val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty().trim()
                    _partialTranscript.value = ""
                    if (best.isNotBlank()) {
                        onFinalResult(best)
                    } else {
                        _voiceError.value = "Didn't catch any words—please try again."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _isListening.value = true
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _isListening.value = false
            _voiceError.value = "Voice capture unavailable right now—use text input below."
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _voiceAmplitude.value = 0f
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        disconnectGeminiLive()
        stopSpeaking()
        stopListening()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        engineScope.cancel()
    }
}
