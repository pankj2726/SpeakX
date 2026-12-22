package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.VoiceCoaches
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
import com.google.firebase.functions.FirebaseFunctions
import java.net.HttpURLConnection
import java.net.URL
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
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SpeakXVoice"
private const val PREFS_VOICE = "speakx_voice_config"
private const val KEY_SELECTED_VOICE = "selected_gemini_voice"
private const val KEY_CONNECTION_TOKEN = "speakx_connection_token"
private const val KEY_TOKEN_UID = "speakx_token_uid"
private const val GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
private val CHAT_MODELS = listOf("gemini-2.5-flash", "gemini-3.5-flash-lite", "gemini-3.8-flash")
private val LIVE_MODELS = listOf("gemini-3.8-live", "gemini-4-live", "gemini-2.5-flash-native-audio-latest")
private val TTS_MODELS = listOf("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-3.1-flash-tts-preview", "gemini-2.5-flash-preview-tts")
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

    private val _liveUserCaption = MutableStateFlow("")
    val liveUserCaption: StateFlow<String> = _liveUserCaption.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    @Volatile
    private var flushCurrentRecording = false

    private val _coachMood = MutableStateFlow("smile")
    val coachMood: StateFlow<String> = _coachMood.asStateFlow()

    private val _coachGesture = MutableStateFlow("wave")
    val coachGesture: StateFlow<String> = _coachGesture.asStateFlow()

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

    private val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
    private val functions by lazy { FirebaseFunctions.getInstance("asia-south1") }

    @Volatile
    private var backendVoiceMissing = false

    fun selectedVoiceId(): String =
        voicePrefs.getString(KEY_SELECTED_VOICE, null).orEmpty().ifBlank { "kore" }

    fun setSelectedVoiceId(voiceId: String) {
        voicePrefs.edit().putString(KEY_SELECTED_VOICE, voiceId.lowercase()).apply()
    }

    fun connectionToken(): String =
        voicePrefs.getString(KEY_CONNECTION_TOKEN, null).orEmpty().trim()

    fun clearProvisionedToken() {
        voicePrefs.edit().remove(KEY_CONNECTION_TOKEN).remove(KEY_TOKEN_UID).apply()
    }

    fun hasDirectGeminiKey(): Boolean = BuildConfig.SUPABASE_URL.isNotBlank()

    /**
     * Automatically provisions or refreshes the user's built-in backend voice API connection
     * on signup, login, or re-login after logout (for both Google and Guest accounts).
     */
    suspend fun provisionVoiceAccount(clientUid: String, isGuest: Boolean) = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim()
        val pubKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        val safeUid = clientUid.trim().ifBlank { "guest" }
        if (baseUrl.isEmpty() || pubKey.isEmpty()) return@withContext
        val existingUid = voicePrefs.getString(KEY_TOKEN_UID, null).orEmpty()
        if (existingUid == safeUid && connectionToken().isNotBlank()) return@withContext

        val payload = JSONObject().apply {
            put("action", "provision_account")
            put("clientUid", safeUid)
            put("isGuest", isGuest)
            put("preferredVoice", selectedVoiceId())
        }.toString()
        runCatching {
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@runCatching
                val body = JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                val token = body.optString("connectionToken").trim()
                if (token.isNotEmpty()) {
                    voicePrefs.edit()
                        .putString(KEY_CONNECTION_TOKEN, token)
                        .putString(KEY_TOKEN_UID, safeUid)
                        .apply()
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    fun clearLiveErrorState() {
        if (_liveState.value is LiveConnectionState.Error) {
            _liveState.value = LiveConnectionState.Disconnected
        }
        _voiceError.value = null
    }

    /** Captures a quick spoken utterance via Android SpeechRecognizer (English/India) for offline/fallback turns. */
    suspend fun recognizeOnce(): String? = withContext(Dispatchers.Main) {
        if (!hasMicPermission() || !SpeechRecognizer.isRecognitionAvailable(context)) return@withContext null
        suspendCancellableCoroutine { cont ->
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    runCatching { recognizer.destroy() }
                    if (cont.isActive) cont.resume(null)
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    runCatching { recognizer.destroy() }
                    if (cont.isActive) cont.resume(matches?.firstOrNull()?.trim())
                }
            })
            cont.invokeOnCancellation {
                runCatching { recognizer.cancel(); recognizer.destroy() }
            }
            runCatching { recognizer.startListening(intent) }.onFailure {
                runCatching { recognizer.destroy() }
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun hasMicPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    // =========================================================================================
    // Live calls
    // =========================================================================================

    @SuppressLint("MissingPermission")
    fun startDirectLiveSession(
        clientUid: String,
        coachId: String,
        voiceName: String,
        nickname: String,
        systemPrompt: String,
        openingLine: String,
        slow: Boolean,
        onTranscriptChunk: (speaker: String, text: String) -> Unit
    ) {
        if (!hasMicPermission()) {
            _liveState.value = LiveConnectionState.Error("Microphone permission is needed to talk live.")
            return
        }
        stopSpeaking()
        disconnectLive()
        _voiceError.value = null
        _isLiveMuted.value = false
        _coachMood.value = "smile"
        _coachGesture.value = "wave"
        _liveOutputCaption.value = ""
        _liveUserCaption.value = ""
        _micLevel.value = 0f
        flushCurrentRecording = false
        _liveState.value = LiveConnectionState.Connected
        transcriptCallback = onTranscriptChunk

        liveConnectJob = engineScope.launch {
            try {
                val sessionStart = runSupabaseStartSession(
                    clientUid = clientUid,
                    coachId = coachId,
                    voiceName = voiceName,
                    nickname = nickname,
                    systemPrompt = systemPrompt,
                    slow = slow
                )
                _isSynthesizing.value = false

                if (sessionStart != null) {
                    val (replyText, mood, gesture, audioB64, mime) = sessionStart
                    _coachMood.value = mood
                    _coachGesture.value = gesture
                    _liveOutputCaption.value = replyText
                    onTranscriptChunk("TUTOR", replyText)
                    _isAiSpeaking.value = true
                    if (audioB64.isNotEmpty()) {
                        val sampleRate = SAMPLE_RATE_REGEX.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                            ?: DEFAULT_TTS_SAMPLE_RATE
                        playPcmBytes(Base64.decode(audioB64, Base64.DEFAULT), sampleRate, slow)
                    } else {
                        speakAndAwait(replyText, voiceName, slow)
                    }
                    _isAiSpeaking.value = false
                } else if (openingLine.isNotBlank()) {
                    _liveOutputCaption.value = openingLine
                    onTranscriptChunk("TUTOR", openingLine)
                    _isAiSpeaking.value = true
                    speakAndAwait(openingLine, voiceName, slow)
                    _isAiSpeaking.value = false
                }

                while (isActive && _liveState.value == LiveConnectionState.Connected) {
                    if (_isLiveMuted.value) {
                        delay(180L)
                        continue
                    }
                    flushCurrentRecording = false
                    _isUserSpeaking.value = true
                    val recording = WordRecorder.record(
                        maxMs = 8_000,
                        silenceFramesToStop = 12,
                        shouldStopEarly = { flushCurrentRecording }
                    ) { level ->
                        _micLevel.value = level
                    }
                    _micLevel.value = 0f
                    _isUserSpeaking.value = false
                    val flushedByMute = flushCurrentRecording
                    flushCurrentRecording = false
                    if (!isActive || _liveState.value != LiveConnectionState.Connected) {
                        continue
                    }
                    if (_isLiveMuted.value && !flushedByMute) {
                        continue
                    }
                    if (recording == null || (!recording.hadSpeech && !flushedByMute)) {
                        delay(80L)
                        continue
                    }
                    val result = runLiveVoiceTurn(
                        clientUid = clientUid,
                        coachId = coachId,
                        voiceName = VoiceCoaches.strictVoiceForCoach(coachId, voiceName),
                        nickname = nickname,
                        systemPrompt = systemPrompt,
                        wavBytes = recording.wav,
                        slow = slow
                    )
                    if (result != null) {
                        if (result.first.isNotBlank()) onTranscriptChunk("USER", result.first)
                        if (result.second.isNotBlank()) onTranscriptChunk("TUTOR", result.second)
                    } else {
                        delay(200L)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Direct live loop stopped: ${e.javaClass.simpleName}")
            }
        }
    }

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

    /**
     * Mutes the mic and immediately flushes + sends whatever the learner just spoke to the tutor.
     * Tapping again unmutes and resumes listening.
     */
    fun muteAndSendCurrentTurn() {
        val session = liveSession
        if (_liveState.value != LiveConnectionState.Connected) return
        if (session == null) {
            val shouldMute = !_isLiveMuted.value
            _isLiveMuted.value = shouldMute
            if (shouldMute) {
                // Signal WordRecorder to stop immediately and flush captured audio to the tutor
                flushCurrentRecording = true
            } else {
                flushCurrentRecording = false
            }
            return
        }
        toggleLiveMute()
    }

    @SuppressLint("MissingPermission")
    fun toggleLiveMute() {
        val session = liveSession
        if (_liveState.value != LiveConnectionState.Connected) return
        if (session == null) {
            val shouldMute = !_isLiveMuted.value
            _isLiveMuted.value = shouldMute
            if (shouldMute) {
                _isUserSpeaking.value = false
                stopSpeaking()
            }
            return
        }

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
        _micLevel.value = 0f
        _liveUserCaption.value = ""
        flushCurrentRecording = false
        _liveState.value = LiveConnectionState.Disconnected
        transcriptCallback = null
        stopSpeaking()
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
            lower.contains("app check") || lower.contains("appcheck") ->
                "App Check rejected this build. Use Talk Turn or add a Gemini key."
            lower.contains("403") || lower.contains("permission_denied") || lower.contains("not enabled") || lower.contains("disabled") ->
                "Firebase AI Logic API is disabled on this project. Using interactive Talk Turn — or tap 'Gemini Key' above."
            lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") ->
                "Live voice is busy right now. Try Talk Turn below."
            lower.contains("network") || lower.contains("unable to resolve host") || lower.contains("connection") ->
                "No connection. Check your internet and try again."
            else -> "Live WebSocket unavailable on this Firebase tier — tap Talk Turn or add your Gemini Key above."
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
     * Speaks [text] using a 3-tier Gemini TTS pipeline (for ALL users, signed-in and guest):
     *  1. Direct Gemini REST TTS (`gemini-3.8-flash-lite-tts`) when a local API key is configured.
     *  2. SpeakX Cloud Functions backend (`synthesizeSpeechFn`) for signed-in users.
     *  3. Firebase AI Logic (`Firebase.ai`) for signed-in users.
     *  4. Device Text-to-Speech (last-resort offline fallback, matching male/female pitch/voice).
     */
    suspend fun speakAndAwait(text: String, voiceName: String, slow: Boolean): Boolean {
        val clean = text.replace("*", "").replace("#", "").trim()
        if (clean.isBlank()) return false
        _voiceError.value = null
        return try {
            when {
                cloud && speakWithGemini(clean, voiceName, slow) -> true
                speakWithSupabaseEdge(clean, voiceName, slow) -> true
                cloud && speakWithBackendFunction(clean, voiceName, slow) -> true
                else -> speakWithDeviceTts(clean, voiceName, slow)
            }
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    /**
     * Handles one full spoken English/Hinglish turn with a Gemini coach (works for ALL users via
     * direct REST key or Cloud Functions backend `liveVoiceTurnFn`).
     */
    suspend fun runLiveVoiceTurn(
        clientUid: String = "",
        coachId: String,
        voiceName: String,
        nickname: String,
        systemPrompt: String,
        wavBytes: ByteArray,
        slow: Boolean
    ): Pair<String, String>? {
        _isSynthesizing.value = true
        _voiceError.value = null
        try {
            val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId, voiceName)
            val wavB64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
            val edgeReply = runSupabaseLiveTurn(
                clientUid = clientUid,
                coachId = coachId,
                voiceName = lockedVoice,
                nickname = nickname,
                systemPrompt = systemPrompt,
                wavBase64 = wavB64,
                slow = slow
            )
            if (edgeReply != null) return edgeReply
            if (cloud && !backendVoiceMissing) {
                val res = runCatching {
                    withTimeout(30_000L) {
                        functions.getHttpsCallable("liveVoiceTurnFn")
                            .call(
                                mapOf(
                                    "coachId" to coachId,
                                    "voiceName" to voiceName,
                                    "nickname" to nickname,
                                    "mimeType" to "audio/wav",
                                    "audioBase64" to wavB64,
                                    "slow" to slow
                                )
                            ).await()
                    }
                }.onFailure { err ->
                    if (err.message?.contains("NOT_FOUND", true) == true) backendVoiceMissing = true
                    Log.w(TAG, "liveVoiceTurnFn failed: ${err.javaClass.simpleName}")
                }.getOrNull()
                val map = res?.data as? Map<*, *>
                val replyText = (map?.get("replyText") as? String)?.trim().orEmpty()
                if (replyText.isNotEmpty()) {
                    val transcript = (map?.get("userTranscript") as? String).orEmpty()
                    val audioB64 = (map?.get("audioBase64") as? String).orEmpty()
                    _liveOutputCaption.value = replyText
                    _isSynthesizing.value = false
                    _isSpeaking.value = true
                    if (audioB64.isNotEmpty()) {
                        val bytes = Base64.decode(audioB64, Base64.DEFAULT)
                        playPcmBytes(bytes, DEFAULT_TTS_SAMPLE_RATE, slow)
                    } else {
                        speakWithDeviceTts(replyText, voiceName, slow)
                    }
                    return transcript to replyText
                }
            }
            return null
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    private suspend fun speakWithSupabaseEdge(
        text: String,
        voiceName: String,
        slow: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim()
        val pubKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        if (baseUrl.isEmpty() || pubKey.isEmpty()) return@withContext false
        _isSynthesizing.value = true
        val payload = JSONObject().apply {
            put("action", "tts")
            put("text", text)
            put("voiceName", voiceName)
            put("slow", slow)
        }.toString()
        val audio = runCatching {
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                val tok = connectionToken()
                if (tok.isNotBlank()) setRequestProperty("x-speakx-token", tok)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
                val b64 = body.optString("audioBase64")
                val mime = body.optString("mimeType").ifBlank { "audio/wav" }
                if (b64.isEmpty()) null else mime to Base64.decode(b64, Base64.DEFAULT)
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext false

        val sampleRate = SAMPLE_RATE_REGEX.find(audio.first)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: DEFAULT_TTS_SAMPLE_RATE
        _isSynthesizing.value = false
        _isSpeaking.value = true
        playPcmBytes(audio.second, sampleRate, slow)
        true
    }

    private data class StartSessionResult(
        val replyText: String,
        val mood: String,
        val gesture: String,
        val audioBase64: String,
        val mimeType: String
    )

    private suspend fun runSupabaseStartSession(
        clientUid: String,
        coachId: String,
        voiceName: String,
        nickname: String,
        systemPrompt: String,
        slow: Boolean
    ): StartSessionResult? = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim()
        val pubKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        if (baseUrl.isEmpty() || pubKey.isEmpty()) return@withContext null
        _isSynthesizing.value = true
        val payload = JSONObject().apply {
            put("action", "start_session")
            put("clientUid", clientUid)
            put("coachId", coachId)
            put("voiceName", voiceName)
            put("nickname", nickname)
            put("systemPrompt", systemPrompt)
            put("slow", slow)
        }.toString()
        val res = runCatching {
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                val tok = connectionToken()
                if (tok.isNotBlank()) setRequestProperty("x-speakx-token", tok)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@runCatching null
                JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
        _isSynthesizing.value = false
        if (res == null) return@withContext null

        val replyText = res.optString("replyText").trim()
        if (replyText.isEmpty()) return@withContext null
        StartSessionResult(
            replyText = replyText,
            mood = res.optString("mood", "smile"),
            gesture = res.optString("gesture", "wave"),
            audioBase64 = res.optString("audioBase64"),
            mimeType = res.optString("mimeType").ifBlank { "audio/wav" }
        )
    }

    private suspend fun runSupabaseLiveTurn(
        clientUid: String,
        coachId: String,
        voiceName: String,
        nickname: String,
        systemPrompt: String,
        wavBase64: String,
        slow: Boolean
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim()
        val pubKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        if (baseUrl.isEmpty() || pubKey.isEmpty()) return@withContext null
        val payload = JSONObject().apply {
            put("action", "live_turn")
            put("clientUid", clientUid)
            put("coachId", coachId)
            put("voiceName", voiceName)
            put("nickname", nickname)
            put("systemPrompt", systemPrompt)
            put("mimeType", "audio/wav")
            put("audioBase64", wavBase64)
            put("slow", slow)
        }.toString()
        val res = runCatching {
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 24_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                val tok = connectionToken()
                if (tok.isNotBlank()) setRequestProperty("x-speakx-token", tok)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@runCatching null
                JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext null

        val replyText = res.optString("replyText").trim()
        if (replyText.isEmpty()) return@withContext null
        val transcript = res.optString("userTranscript").trim()
        if (transcript.isNotEmpty()) _liveUserCaption.value = transcript
        _coachMood.value = res.optString("mood", "smile")
        _coachGesture.value = res.optString("gesture", "nod")
        val audioB64 = res.optString("audioBase64")
        val mime = res.optString("mimeType").ifBlank { "audio/wav" }
        _liveOutputCaption.value = replyText
        _isSynthesizing.value = false
        _isSpeaking.value = true
        if (audioB64.isNotEmpty()) {
            val sampleRate = SAMPLE_RATE_REGEX.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_TTS_SAMPLE_RATE
            playPcmBytes(Base64.decode(audioB64, Base64.DEFAULT), sampleRate, slow)
        } else {
            speakWithDeviceTts(replyText, voiceName, slow)
        }
        transcript to replyText
    }

    private suspend fun runDirectGeminiChatTurn(
        systemPrompt: String,
        wavBase64: String,
        nickname: String,
        apiKey: String
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        val instruction = "$systemPrompt\nListen to the learner audio (English, Hindi, or Hinglish) and reply ONLY as strict JSON: {\"userTranscript\":\"short transcript\",\"replyText\":\"1-2 short natural spoken sentences + one follow-up question\"}"
        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user").put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", instruction))
                            .put(
                                JSONObject().put(
                                    "inlineData",
                                    JSONObject().put("mimeType", "audio/wav").put("data", wavBase64)
                                )
                            )
                    )
                )
            )
            put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0.5))
        }.toString()

        for (model in CHAT_MODELS) {
            val result = runCatching {
                val conn = (URL("$GEMINI_ENDPOINT/$model:generateContent").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                try {
                    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val text = JSONObject(body).optJSONArray("candidates")
                        ?.optJSONObject(0)?.optJSONObject("content")
                        ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text").orEmpty()
                    val start = text.indexOf('{')
                    val end = text.lastIndexOf('}')
                    if (start < 0 || end <= start) return@runCatching null
                    val parsed = JSONObject(text.substring(start, end + 1))
                    val replyText = parsed.optString("replyText").trim().ifBlank { "Nice try, $nickname! Tell me more." }
                    parsed.optString("userTranscript").trim() to replyText
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (result != null) return@withContext result
        }
        null
    }

    private suspend fun speakWithDirectGeminiRest(
        text: String,
        voiceName: String,
        slow: Boolean,
        apiKey: String
    ): Boolean = withContext(Dispatchers.IO) {
        _isSynthesizing.value = true
        val clean = text.replace("*", "").replace("#", "").trim().trim('"')
        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", clean)))))
            put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voiceName))
                        )
                    )
            )
        }.toString()

        for (candidate in TTS_MODELS) {
            val audio = runCatching {
                val conn = (URL("$GEMINI_ENDPOINT/$candidate:generateContent").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                try {
                    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val parts = JSONObject(body).optJSONArray("candidates")
                        ?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                        ?: return@runCatching null
                    var found: Pair<String, ByteArray>? = null
                    for (i in 0 until parts.length()) {
                        val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                        val mime = inline.optString("mimeType")
                        val b64 = inline.optString("data")
                        if (mime.startsWith("audio/", true) && b64.isNotEmpty()) {
                            found = mime to Base64.decode(b64, Base64.DEFAULT)
                            break
                        }
                    }
                    found
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (audio != null) {
                val sampleRate = SAMPLE_RATE_REGEX.find(audio.first)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: DEFAULT_TTS_SAMPLE_RATE
                _isSynthesizing.value = false
                _isSpeaking.value = true
                playPcmBytes(audio.second, sampleRate, slow)
                return@withContext true
            }
        }
        false
    }

    private suspend fun speakWithBackendFunction(text: String, voiceName: String, slow: Boolean): Boolean {
        if (backendVoiceMissing) return false
        return runCatching {
            val res = withTimeout(18_000L) {
                functions.getHttpsCallable("synthesizeSpeechFn")
                    .call(mapOf("text" to text, "voiceName" to voiceName, "slow" to slow))
                    .await()
            }
            val map = res.data as? Map<*, *> ?: return false
            val b64 = (map["audioBase64"] as? String).orEmpty()
            val mime = (map["mimeType"] as? String).orEmpty()
            if (b64.isEmpty()) return false
            val sampleRate = SAMPLE_RATE_REGEX.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_TTS_SAMPLE_RATE
            _isSynthesizing.value = false
            _isSpeaking.value = true
            playPcmBytes(Base64.decode(b64, Base64.DEFAULT), sampleRate, slow)
            true
        }.onFailure { err ->
            if (err.message?.contains("NOT_FOUND", true) == true) backendVoiceMissing = true
            Log.w(TAG, "synthesizeSpeechFn failed: ${err.javaClass.simpleName}")
        }.getOrDefault(false)
    }

    private suspend fun speakWithGemini(text: String, voiceName: String, slow: Boolean): Boolean {
        _isSynthesizing.value = true
        try {
            val clean = text.replace("*", "").replace("#", "").trim().trim('"')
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
                    response = withTimeout(30_000L) { model.generateContent(clean) }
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

    private suspend fun speakWithDeviceTts(text: String, voiceName: String, slow: Boolean): Boolean {
        val tts = withContext(Dispatchers.Main) { ensureDeviceTts() } ?: run {
            _voiceError.value = "Audio is unavailable on this device right now."
            return false
        }
        val male = VoiceCoaches.isMaleVoice(voiceName)
        runCatching {
            val candidates = tts.voices?.filter { it.locale.language == "en" }.orEmpty()
            val matched = candidates.firstOrNull { v ->
                val n = v.name.lowercase()
                if (male) n.contains("male") || n.contains("en-in-x-end") || n.contains("en-us-x-iol")
                else n.contains("female") || n.contains("en-in-x-ene") || n.contains("en-us-x-sfg")
            }
            if (matched != null) tts.voice = matched
        }
        tts.setPitch(if (male) 0.9f else 1.05f)
        tts.setSpeechRate(if (slow) 0.78f else 0.96f)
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

    fun setLiveCaption(text: String) {
        _liveOutputCaption.value = text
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
