package com.example.voice

import com.example.data.checkFailure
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
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.CoachBackend
import com.example.data.LiveSessionMode
import com.example.data.SpeakXTutorService
import com.example.data.aiCauseText
import com.example.data.isAttestationError
import com.example.data.TutorVoiceBinding
import com.example.data.VoiceCoaches
import java.util.Locale
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "SpeakXVoice"
private const val PREFS_VOICE = "speakx_voice_config"
private const val KEY_SELECTED_VOICE = "selected_gemini_voice"
private const val KEY_CONNECTION_TOKEN = "speakx_connection_token"
private const val KEY_TOKEN_UID = "speakx_token_uid"
private val LIVE_MODELS = listOf("gemini-3.8-live")
private const val LIVE_CONNECT_TIMEOUT_MS = 12_000L
private const val PREWARM_MAX_AGE_MS = 90_000L
private const val PREWARM_ATTESTATION_BACKOFF_MS = 60_000L
private const val VAD_THRESHOLD = 0.010f
private const val VAD_HOLDOVER_MS = 450L
private val DEVANAGARI_REGEX = Regex("[\\u0900-\\u097F]")
private val TTS_MODELS = listOf("gemini-3.1-flash-tts-preview")
private const val AI_TURN_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val AI_TURN_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val AI_PRIMARY_TIMEOUT_MS = 25_000L
private const val AI_FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)
private const val DEFAULT_TTS_SAMPLE_RATE = 24_000
private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

sealed interface LiveConnectionState {
    data object Disconnected : LiveConnectionState
    data object Connecting : LiveConnectionState
    data object Connected : LiveConnectionState
    data class Error(
        val message: String,
        val tutorName: String = "",
        val tutorId: String = "",
        val canRetry: Boolean = true
    ) : LiveConnectionState
}

/**
 * Voice engine for SpeakX.
 *  - Live two-way voice calls (Speak tab, Job Interview Simulator, Live Translator) over the
 *    Gemini Live API via Firebase AI Logic, strictly locked to the selected TutorVoiceBinding.
 *  - Spoken clips (story narration, model pronunciation, previews) via dedicated Gemini TTS
 *    (`synthesizeSpeechFn`: `gemini-3.8-flash-tts` -> `gemini-3.8-flash-lite-tts`, 24 kHz PCM)
 *    with Firebase AI Logic fallback and free on-device Android TextToSpeech when offline or quota is reached.
 */
@OptIn(PublicPreviewAPI::class)
class VoiceController(
    private val context: Context,
    private val cloud: Boolean,
    private val aiAvailable: Boolean,
    private val tutorService: SpeakXTutorService,
    private val coachBackend: CoachBackend? = null
) {

    private val scopeExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Recovered voice coroutine error: ${throwable.javaClass.simpleName}")
    }
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + scopeExceptionHandler)

    private data class PrewarmKey(
        val binding: TutorVoiceBinding,
        val mode: LiveSessionMode,
        val systemPromptHash: Int
    )

    private data class PrewarmedLiveSession(
        val key: PrewarmKey,
        val modelName: String,
        val session: LiveSession,
        val createdAtMs: Long
    )

    // ---- Live session -----------------------------------------------------------------------
    private val sessionGeneration = AtomicLong(0L)
    private var liveSession: LiveSession? = null
    private var liveConnectJob: Job? = null
    private var prewarmJob: Job? = null
    @Volatile
    private var prewarmedSession: PrewarmedLiveSession? = null
    @Volatile
    private var prewarmTargetKey: PrewarmKey? = null
    @Volatile
    private var prewarmAttestationBackoffUntilMs: Long = 0L
    @Volatile
    private var lastWorkingLiveModel: String? = null
    private var aiSpeakingDecayJob: Job? = null
    private var userSpeakingDecayJob: Job? = null
    private var transcriptCallback: ((speaker: String, text: String) -> Unit)? = null
    private val audioManager by lazy { context.getSystemService(android.media.AudioManager::class.java) }
    private var audioFocusRequest: android.media.AudioFocusRequest? = null

    private val _liveState = MutableStateFlow<LiveConnectionState>(LiveConnectionState.Disconnected)
    val liveState: StateFlow<LiveConnectionState> = _liveState.asStateFlow()

    private val _isLiveMuted = MutableStateFlow(false)
    val isLiveMuted: StateFlow<Boolean> = _isLiveMuted.asStateFlow()

    private val _isAiSpeaking = MutableStateFlow(false)
    val isAiSpeaking: StateFlow<Boolean> = _isAiSpeaking.asStateFlow()

    private val _isUserSpeaking = MutableStateFlow(false)
    val isUserSpeaking: StateFlow<Boolean> = _isUserSpeaking.asStateFlow()

    private val _isMicActive = MutableStateFlow(false)
    val isMicActive: StateFlow<Boolean> = _isMicActive.asStateFlow()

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

    /** Active transport label shown subtly on Live screen ("Device voice", "Gemini REST", "Cloud voice", "Gemini Live"). */
    private val _liveTransport = MutableStateFlow("Ready")
    val liveTransport: StateFlow<String> = _liveTransport.asStateFlow()

    private val _livePaused = MutableStateFlow(false)
    val isLivePaused: StateFlow<Boolean> = _livePaused.asStateFlow()

    private val _lastLiveDiagnostic = MutableStateFlow("")
    val lastLiveDiagnostic: StateFlow<String> = _lastLiveDiagnostic.asStateFlow()

    // ---- Clips ------------------------------------------------------------------------------
    private var clipJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    private val audioTrackLock = Any()

    @Volatile
    private var deviceTts: TextToSpeech? = null
    @Volatile
    private var deviceTtsReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)

    init {
        // Purge any legacy client-stored Gemini API key from older versions.
        if (voicePrefs.contains("local_gemini_api_key")) {
            voicePrefs.edit().remove("local_gemini_api_key").apply()
        }
    }

    fun selectedVoiceId(): String {
        val raw = voicePrefs.getString(KEY_SELECTED_VOICE, null).orEmpty().ifBlank { "koda" }
        return VoiceCoaches.byId(raw).id
    }

    fun setSelectedVoiceId(voiceId: String) {
        val canonical = VoiceCoaches.byId(voiceId).id
        if (canonical != selectedVoiceId()) {
            invalidatePrewarmedSession()
        }
        voicePrefs.edit().putString(KEY_SELECTED_VOICE, canonical).apply()
    }

    /** Closes any cached pre-warmed WebSocket session (mandatory on voice switch or screen exit). */
    fun invalidatePrewarmedSession() {
        prewarmJob?.cancel()
        prewarmJob = null
        prewarmTargetKey = null
        val stale = prewarmedSession
        prewarmedSession = null
        if (stale != null) {
            engineScope.launch(Dispatchers.IO) {
                runCatching { stale.session.close() }
            }
        }
    }

    /**
     * Pre-opens the Gemini Live WebSocket in the background when the user enters the Live screen
     * so tapping Start connects instantaneously with the exact chosen voice and Hindi prompt.
     */
    private fun isSignedIn(): Boolean =
        cloud && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)

    fun prewarmLiveSession(
        binding: TutorVoiceBinding,
        mode: LiveSessionMode,
        systemPrompt: String
    ) {
        if (!aiAvailable || !isSignedIn() || _liveState.value != LiveConnectionState.Disconnected) return
        val key = PrewarmKey(binding = binding, mode = mode, systemPromptHash = systemPrompt.hashCode())
        val existing = prewarmedSession
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < prewarmAttestationBackoffUntilMs) return
        if (existing != null &&
            existing.key == key &&
            now - existing.createdAtMs < PREWARM_MAX_AGE_MS
        ) {
            return
        }
        if (prewarmJob?.isActive == true && prewarmTargetKey == key) return
        invalidatePrewarmedSession()
        prewarmTargetKey = key
        prewarmJob = engineScope.launch(Dispatchers.IO) {
            try {
                val (modelName, session) = connectFastestLiveSession(binding, systemPrompt) ?: return@launch
                val stateNow = _liveState.value
                if (prewarmTargetKey != key ||
                    (stateNow != LiveConnectionState.Disconnected && stateNow != LiveConnectionState.Connecting)
                ) {
                    runCatching { session.close() }
                    return@launch
                }
                prewarmAttestationBackoffUntilMs = 0L
                prewarmedSession = PrewarmedLiveSession(
                    key = key,
                    modelName = modelName,
                    session = session,
                    createdAtMs = android.os.SystemClock.elapsedRealtime()
                )
                Log.i(TAG, "Pre-warmed Gemini Live session ($modelName, tutor=${binding.tutorId}, voice=${binding.modelVoiceName})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val raw = e.aiCauseText()
                if (raw.isAttestationError() || "handshake" in raw || "401" in raw || "403" in raw || "unauthenticated" in raw) {
                    prewarmAttestationBackoffUntilMs = android.os.SystemClock.elapsedRealtime() + PREWARM_ATTESTATION_BACKOFF_MS
                }
                Log.w(TAG, "Pre-warm skipped [${SpeakXTutorService.safeErrorHint(e)}]")
            }
        }
    }

    private fun claimPrewarmedSession(
        binding: TutorVoiceBinding,
        mode: LiveSessionMode,
        systemPrompt: String
    ): LiveSession? {
        val candidate = prewarmedSession ?: return null
        prewarmedSession = null
        val requestedKey = PrewarmKey(binding = binding, mode = mode, systemPromptHash = systemPrompt.hashCode())
        val fresh = android.os.SystemClock.elapsedRealtime() - candidate.createdAtMs < PREWARM_MAX_AGE_MS
        if (candidate.key == requestedKey && fresh) {
            Log.i(TAG, "Instant connect using pre-warmed ${candidate.modelName} (tutor=${binding.tutorId}, voice=${binding.modelVoiceName})")
            return candidate.session
        }
        Log.i(TAG, "Discarding mismatched pre-warmed session (had=${candidate.key.binding.tutorId}/${candidate.key.mode}, want=${binding.tutorId}/$mode)")
        engineScope.launch(Dispatchers.IO) { runCatching { candidate.session.close() } }
        return null
    }

    private suspend fun connectFastestLiveSession(
        binding: TutorVoiceBinding,
        systemPrompt: String
    ): Pair<String, LiveSession>? {
        if (!aiAvailable || !isSignedIn()) return null
        val preferred = lastWorkingLiveModel
        val ordered = if (preferred != null && preferred in LIVE_MODELS) {
            listOf(preferred) + LIVE_MODELS.filterNot { it == preferred }
        } else {
            LIVE_MODELS
        }
        // Fast path: connect directly to the model already known to work.
        var lastFailure: Exception? = null
        if (preferred != null && preferred in ordered) {
            try {
                val session = tutorService.connectLiveSession(
                    modelName = preferred,
                    binding = binding,
                    systemPrompt = systemPrompt,
                    timeoutMs = LIVE_CONNECT_TIMEOUT_MS
                )
                return preferred to session
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                lastFailure = e
            } catch (e: Exception) {
                if (!shouldTryFallbackModel(e)) {
                    Log.e(TAG, "Live failed on $preferred [${SpeakXTutorService.safeErrorHint(e)}]")
                    throw e
                }
                lastFailure = e
                Log.w(TAG, "Preferred live model $preferred failed (${e.javaClass.simpleName}); racing fallbacks")
            }
        }
        // Cold start: race remaining candidate live models concurrently so the first responder wins immediately.
        val raceCandidates = if (preferred != null && preferred in ordered) {
            ordered.filterNot { it == preferred }
        } else {
            ordered
        }
        if (raceCandidates.isEmpty()) {
            lastFailure?.let { throw it }
            return null
        }
        return coroutineScope {
            val results = Channel<Result<Pair<String, LiveSession>>>(raceCandidates.size)
            val jobs = raceCandidates.map { candidate ->
                launch(Dispatchers.IO) {
                    val outcome: Result<Pair<String, LiveSession>> = try {
                        val session = tutorService.connectLiveSession(
                            modelName = candidate,
                            binding = binding,
                            systemPrompt = systemPrompt,
                            timeoutMs = LIVE_CONNECT_TIMEOUT_MS
                        )
                        Result.success(candidate to session)
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        Result.failure(e)
                    } catch (e: Exception) {
                        Log.w(TAG, "Live race candidate $candidate failed [${SpeakXTutorService.safeErrorHint(e)}]")
                        Result.failure(e)
                    }
                    val sent = results.trySend(outcome)
                    if (sent.isFailure) {
                        outcome.getOrNull()?.second?.let { runCatching { it.close() } }
                    }
                }
            }
            var winner: Pair<String, LiveSession>? = null
            var raceError: Exception? = null
            for (i in raceCandidates.indices) {
                val item = results.receive()
                val ok = item.getOrNull()
                if (ok != null) {
                    winner = ok
                    lastWorkingLiveModel = ok.first
                    jobs.forEach { it.cancel() }
                    break
                } else {
                    val ex = item.exceptionOrNull() as? Exception
                    if (ex != null && (raceError == null || !shouldTryFallbackModel(ex))) {
                        raceError = ex
                    }
                }
            }
            results.close()
            // Close any losing session that raced in right after winner was chosen.
            while (true) {
                val extra = results.tryReceive().getOrNull()?.getOrNull() ?: break
                if (extra !== winner) {
                    runCatching { extra.second.close() }
                }
            }
            if (winner == null) {
                (raceError ?: lastFailure)?.let { throw it }
            }
            winner
        }
    }

    fun connectionToken(): String = ""

    fun clearProvisionedToken() {
        voicePrefs.edit().remove(KEY_CONNECTION_TOKEN).remove(KEY_TOKEN_UID).apply()
    }

    /** Only Firebase AI Logic is allowed for cloud live voice sessions. */
    fun hasCloudVoiceBroker(): Boolean = isSignedIn() && aiAvailable

    /** Kept as a safe no-op because Firebase AI Logic authenticates directly via Auth + App Check. */
    @Suppress("UNUSED_PARAMETER")
    suspend fun provisionVoiceAccount(clientUid: String, isGuest: Boolean) {
        clearProvisionedToken()
    }

    fun clearLiveErrorState() {
        if (_liveState.value is LiveConnectionState.Error) {
            _liveState.value = LiveConnectionState.Disconnected
        }
        _voiceError.value = null
        _lastLiveDiagnostic.value = ""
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

    fun toggleLivePause() {
        if (_liveState.value != LiveConnectionState.Connected) return
        _livePaused.value = !_livePaused.value
        if (_livePaused.value) {
            _micLevel.value = 0f
            _isUserSpeaking.value = false
            _isMicActive.value = false
            stopSpeaking()
        } else {
            _isMicActive.value = !_isLiveMuted.value
        }
    }

    /**
     * Opens a Gemini Live session strictly locked to [binding] and [mode] via Firebase AI Logic.
     * Never delegates to external voice brokers or swaps to another voice on failure.
     */
    @SuppressLint("MissingPermission")
    fun startLiveCall(
        binding: TutorVoiceBinding,
        mode: LiveSessionMode,
        systemPrompt: String,
        openingDirective: String,
        onTranscriptChunk: (speaker: String, text: String) -> Unit
    ) {
        if (!isSignedIn()) {
            _liveState.value = LiveConnectionState.Error(
                message = "Please sign in with Google to talk live with ${binding.displayName}.",
                tutorName = binding.displayName,
                tutorId = binding.tutorId,
                canRetry = false
            )
            return
        }
        if (!hasMicPermission()) {
            _liveState.value = LiveConnectionState.Error(
                message = "Microphone permission is needed to talk live with ${binding.displayName}.",
                tutorName = binding.displayName,
                tutorId = binding.tutorId,
                canRetry = true
            )
            return
        }
        if (!aiAvailable) {
            _liveState.value = LiveConnectionState.Error(
                message = "Gemini Live is unavailable right now for ${binding.displayName}. Tap Retry to try again.",
                tutorName = binding.displayName,
                tutorId = binding.tutorId,
                canRetry = true
            )
            return
        }

        val targetKey = PrewarmKey(binding = binding, mode = mode, systemPromptHash = systemPrompt.hashCode())
        val instantSession = claimPrewarmedSession(binding, mode, systemPrompt)
        val inFlightPrewarm = if (instantSession == null &&
            prewarmJob?.isActive == true &&
            prewarmTargetKey == targetKey
        ) prewarmJob else null
        if (inFlightPrewarm == null) {
            invalidatePrewarmedSession()
        }

        stopSpeaking()
        disconnectLive()
        val generation = sessionGeneration.incrementAndGet()
        requestVoiceAudioFocus()
        _voiceError.value = null
        _liveOutputCaption.value = ""
        _liveUserCaption.value = ""
        _isLiveMuted.value = false
        _livePaused.value = false
        _isMicActive.value = false
        _liveTransport.value = "Gemini Live · ${binding.modelVoiceName}"
        _liveState.value = if (instantSession != null) LiveConnectionState.Connected else LiveConnectionState.Connecting
        transcriptCallback = { speaker, text ->
            if (sessionGeneration.get() == generation) {
                onTranscriptChunk(speaker, text)
            }
        }

        liveConnectJob = engineScope.launch {
            try {
                var session: LiveSession? = instantSession
                if (session == null && inFlightPrewarm != null) {
                    // An expired speculative connection must not consume the user's connection attempt.
                    val warmed = withTimeoutOrNull(LIVE_CONNECT_TIMEOUT_MS) {
                        inFlightPrewarm.join()
                        true
                    }
                    if (warmed == null) inFlightPrewarm.cancel()
                    if (sessionGeneration.get() != generation) return@launch
                    session = claimPrewarmedSession(binding, mode, systemPrompt)
                    if (prewarmJob === inFlightPrewarm) {
                        prewarmJob = null
                        prewarmTargetKey = null
                    }
                }
                if (session == null) {
                    session = connectFastestLiveSession(binding, systemPrompt)?.also { (m, _) ->
                        Log.i(TAG, "Live connected model=$m tutor=${binding.tutorId} voice=${binding.modelVoiceName} mode=$mode gen=$generation")
                    }?.second
                }
                if (sessionGeneration.get() != generation) {
                    session?.let { stale ->
                        engineScope.launch(Dispatchers.IO) { runCatching { stale.close() } }
                    }
                    return@launch
                }
                if (session == null) {
                    abandonVoiceAudioFocus()
                    val label = tutorLabel(binding)
                    _liveState.value = LiveConnectionState.Error(
                        message = "Could not connect to $label. Tap Retry to try again.",
                        tutorName = binding.displayName,
                        tutorId = binding.tutorId,
                        canRetry = true
                    )
                    return@launch
                }

                liveSession = session
                prewarmAttestationBackoffUntilMs = 0L
                _lastLiveDiagnostic.value = ""
                _liveTransport.value = "Gemini Live · ${binding.modelVoiceName}"
                _liveState.value = LiveConnectionState.Connected
                if (openingDirective.isNotBlank()) {
                    engineScope.launch(Dispatchers.IO) {
                        try {
                            if (sessionGeneration.get() == generation) {
                                session.send(openingDirective)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Opening line failed: ${e.javaClass.simpleName}")
                        }
                    }
                }
                var lastSpeechAt = 0L
                LiveAudio.run(
                    session = session,
                    muted = { sessionGeneration.get() != generation || _isLiveMuted.value || _livePaused.value },
                    onReady = {
                        if (sessionGeneration.get() == generation) {
                            _isMicActive.value = !_isLiveMuted.value && !_livePaused.value
                            _liveState.value = LiveConnectionState.Connected
                        }
                    },
                    onLevel = { level ->
                        if (sessionGeneration.get() != generation) return@run
                        val now = android.os.SystemClock.elapsedRealtime()
                        val active = !_isLiveMuted.value && !_livePaused.value
                        _isMicActive.value = active
                        if (level >= VAD_THRESHOLD && active) {
                            if (!_isUserSpeaking.value) _liveUserCaption.value = ""
                            lastSpeechAt = now
                        }
                        _micLevel.value = if (active) level else 0f
                        _isUserSpeaking.value = active && lastSpeechAt > 0 && now - lastSpeechAt < VAD_HOLDOVER_MS
                    },
                    onContent = { content ->
                        if (sessionGeneration.get() == generation) {
                            handleLiveContent(content)
                        }
                    },
                    onPlayback = { playing ->
                        if (sessionGeneration.get() == generation) {
                            _isAiSpeaking.value = playing
                            if (playing) _isUserSpeaking.value = false
                        }
                    }
                )
                if (sessionGeneration.get() == generation && _liveState.value == LiveConnectionState.Connected) {
                    cleanupLiveSessionOnly()
                    abandonVoiceAudioFocus()
                    _liveState.value = LiveConnectionState.Error(
                        message = "The call with ${binding.displayName} ended. Tap Retry to reconnect.",
                        tutorName = binding.displayName,
                        tutorId = binding.tutorId,
                        canRetry = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                if (sessionGeneration.get() != generation) return@launch
                cleanupLiveSessionOnly()
                abandonVoiceAudioFocus()
                _lastLiveDiagnostic.value = "reason=timeout"
                _liveState.value = LiveConnectionState.Error(
                    message = "Connection to ${binding.displayName} timed out. Tap Retry to try again.",
                    tutorName = binding.displayName,
                    tutorId = binding.tutorId,
                    canRetry = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (sessionGeneration.get() != generation) return@launch
                Log.w(TAG, "Live WebSocket error (${e.javaClass.simpleName}) for ${binding.tutorId}")
                cleanupLiveSessionOnly()
                abandonVoiceAudioFocus()
                _liveState.value = LiveConnectionState.Error(
                    message = formatVoiceError(e, binding),
                    tutorName = binding.displayName,
                    tutorId = binding.tutorId,
                    canRetry = true
                )
            }
        }
    }

    private fun requestVoiceAudioFocus() {
        engineScope.launch(Dispatchers.IO) {
            runCatching {
                val mgr = audioManager ?: return@launch
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                audioFocusRequest = req
                mgr.requestAudioFocus(req)
                routeToSpeakerUnlessHeadset(mgr)
            }
        }
    }

    private fun routeToSpeakerUnlessHeadset(mgr: android.media.AudioManager) {
        runCatching {
            mgr.mode = android.media.AudioManager.MODE_IN_COMMUNICATION
            val headsetConnected = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                mgr.availableCommunicationDevices.any { dev ->
                    when (dev.type) {
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                        android.media.AudioDeviceInfo.TYPE_BLE_HEADSET,
                        android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER,
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                        android.media.AudioDeviceInfo.TYPE_USB_HEADSET -> true
                        else -> false
                    }
                }
            } else {
                mgr.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).any { dev ->
                    when (dev.type) {
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                        android.media.AudioDeviceInfo.TYPE_USB_HEADSET -> true
                        else -> false
                    }
                }
            }
            if (!headsetConnected) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    val speaker = mgr.availableCommunicationDevices.firstOrNull {
                        it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                    if (speaker != null) {
                        mgr.setCommunicationDevice(speaker)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    mgr.isSpeakerphoneOn = true
                }
            }
        }
    }

    private fun abandonVoiceAudioFocus() {
        val req = audioFocusRequest
        audioFocusRequest = null
        engineScope.launch(Dispatchers.IO) {
            runCatching {
                val mgr = audioManager
                if (mgr != null) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        runCatching { mgr.clearCommunicationDevice() }
                    } else {
                        @Suppress("DEPRECATION")
                        runCatching { mgr.isSpeakerphoneOn = false }
                    }
                    runCatching { mgr.mode = android.media.AudioManager.MODE_NORMAL }
                    if (req != null) runCatching { mgr.abandonAudioFocusRequest(req) }
                }
            }
        }
    }

    private fun handleLiveContent(content: LiveServerContent) {
        val userText = content.inputTranscription?.text.orEmpty()
        val modelText = content.outputTranscription?.text.orEmpty()
        if (userText.isNotEmpty()) {
            _isUserSpeaking.value = true
            _liveUserCaption.value = (_liveUserCaption.value + userText).takeLast(220)
            engineScope.launch { transcriptCallback?.invoke("USER", userText) }
        }
        if (modelText.isNotEmpty()) {
            if (!_isAiSpeaking.value) _liveOutputCaption.value = ""
            // Mark tutor as speaking right away when response transcript starts streaming.
            _isAiSpeaking.value = true
            _isUserSpeaking.value = false
            _liveOutputCaption.value = (_liveOutputCaption.value + modelText).takeLast(220)
            engineScope.launch { transcriptCallback?.invoke("TUTOR", modelText) }
        }
    }

    fun muteAndSendCurrentTurn() = toggleLiveMute()

    fun toggleLiveMute() {
        if (_liveState.value != LiveConnectionState.Connected) return
        if (_isLiveMuted.value && !hasMicPermission()) return
        _isLiveMuted.value = !_isLiveMuted.value
        if (_isLiveMuted.value) {
            _isMicActive.value = false
            _micLevel.value = 0f
            _isUserSpeaking.value = false
        } else {
            _isMicActive.value = !_livePaused.value
        }
    }

    fun disconnectLive() {
        sessionGeneration.incrementAndGet()
        liveConnectJob?.cancel()
        liveConnectJob = null
        aiSpeakingDecayJob?.cancel()
        userSpeakingDecayJob?.cancel()
        _isAiSpeaking.value = false
        _isUserSpeaking.value = false
        _isMicActive.value = false
        _isLiveMuted.value = false
        _livePaused.value = false
        _micLevel.value = 0f
        _liveUserCaption.value = ""
        _liveOutputCaption.value = ""
        _liveTransport.value = "Ready"
        flushCurrentRecording = false
        _liveState.value = LiveConnectionState.Disconnected
        transcriptCallback = null
        stopSpeaking()
        abandonVoiceAudioFocus()
        cleanupLiveSessionOnly()
    }

    private fun cleanupLiveSessionOnly() {
        val session = liveSession ?: return
        liveSession = null
        engineScope.launch(Dispatchers.IO) {
            try {
                session.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun shouldTryFallbackModel(e: Exception): Boolean {
        val text = e.aiCauseText()
        val isAppCheck = text.contains("app check") || text.contains("appcheck") || text.contains("app_check")
        if (isAppCheck || text.contains("permission denied") || text.contains("permission_denied") ||
            text.contains("unauthenticated") || text.contains("401")
        ) {
            return false
        }
        if ("billing" in text) return true
        // Non-billing 403/forbidden errors are not fixed by another model name.
        return !(text.contains("forbidden") || text.contains("403"))
    }

    private fun tutorLabel(binding: TutorVoiceBinding): String =
        if (binding.displayName.equals(binding.modelVoiceName, ignoreCase = true)) {
            binding.displayName
        } else {
            "${binding.displayName} (${binding.modelVoiceName})"
        }

    private fun formatVoiceError(e: Exception, binding: TutorVoiceBinding): String {
        val label = tutorLabel(binding)
        val error = SpeakXTutorService.mapExceptionToTutorError(e)
        val hint = SpeakXTutorService.safeErrorHint(e)
        if (error == com.example.data.TutorError.AppCheckFailed) {
            _lastLiveDiagnostic.value = hint
            val failure = e.aiCauseText().checkFailure()
            return "${failure.advice} Report code ${failure.code}."
        }
        _lastLiveDiagnostic.value = tutorService.lastDiagnosticHint.ifBlank { hint }
        Log.w(TAG, "Live connection [$hint]")
        return if (error == com.example.data.TutorError.ModelError) {
            "Could not connect to $label. Tap Retry."
        } else error.userMessage
    }

    // =========================================================================================
    // Clips (story narration, model pronunciation)
    // =========================================================================================

    /** Fire-and-forget clip, e.g. the speaker button next to a word. */
    fun speak(text: String, voiceName: String, slow: Boolean, coachId: String = "") {
        stopSpeaking()
        val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId.ifBlank { voiceName }, voiceName)
        clipJob = engineScope.launch { speakAndAwait(text, lockedVoice, slow, coachId.ifBlank { lockedVoice }) }
    }

    /**
     * Speaks [text] using the exact selected Gemini prebuilt voice (all 8 SpeakX voices):
     *  1. Cloud Functions `synthesizeSpeechFn` (`gemini-3.8-flash-tts` -> `gemini-3.8-flash-lite-tts`),
     *  2. Firebase AI Logic Gemini TTS (`gemini-3.1-flash-tts-preview`),
     *  3. Free on-device Android [TextToSpeech] fallback when offline or daily quota is reached.
     */
    suspend fun speakAndAwait(text: String, voiceName: String, slow: Boolean, coachId: String = ""): Boolean {
        val clean = text.replace("*", "").replace("#", "").trim()
        if (clean.isBlank()) return false
        val binding = VoiceCoaches.strictBindingFor(coachId.ifBlank { voiceName }, voiceName)
        _voiceError.value = null
        return try {
            // Tier 1: Cloud Functions synthesizeSpeechFn (24 kHz 16-bit LE mono PCM)
            if (isSignedIn() && coachBackend != null) {
                val remote = coachBackend.synthesizeSpeech(
                    text = clean,
                    voiceName = binding.modelVoiceName,
                    slow = slow,
                    coachId = binding.coachId
                )
                if (remote != null && remote.audioBytes.isNotEmpty()) {
                    val sampleRate = SAMPLE_RATE_REGEX.find(remote.mimeType)
                        ?.groupValues?.getOrNull(1)?.toIntOrNull()
                        ?: DEFAULT_TTS_SAMPLE_RATE
                    _liveTransport.value = "${remote.model} · ${binding.modelVoiceName}"
                    _isSynthesizing.value = false
                    _isSpeaking.value = true
                    playPcmBytes(remote.audioBytes, sampleRate, slow = slow)
                    return true
                }
            }
            // Tier 2: Firebase AI Logic Gemini TTS
            if (aiAvailable && isSignedIn()) {
                val ok = speakWithGemini(clean, binding.modelVoiceName, slow)
                if (ok) {
                    _liveTransport.value = "Gemini voice · ${binding.modelVoiceName}"
                    return true
                }
            }
            // Tier 3: Free on-device Android TextToSpeech fallback (offline / quota / guest)
            val deviceOk = speakWithDeviceTts(clean, slow)
            if (deviceOk) {
                _voiceError.value = null
                _liveTransport.value = "Device voice (offline fallback)"
                true
            } else {
                if (_voiceError.value.isNullOrBlank()) {
                    _voiceError.value = "Could not play ${binding.displayName}'s voice right now. Please retry."
                }
                false
            }
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    private suspend fun ensureDeviceTts(): TextToSpeech? = withContext(Dispatchers.Main) {
        deviceTts?.takeIf { deviceTtsReady }?.let { return@withContext it }
        suspendCancellableCoroutine<TextToSpeech?> { cont ->
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                val ok = status == TextToSpeech.SUCCESS
                deviceTtsReady = ok
                if (ok) {
                    deviceTts = engine
                    if (cont.isActive) cont.resume(engine)
                } else {
                    runCatching { engine?.shutdown() }
                    if (cont.isActive) cont.resume(null)
                }
            }
            cont.invokeOnCancellation {
                if (!deviceTtsReady) runCatching { engine.shutdown() }
            }
        }
    }

    private suspend fun speakWithDeviceTts(text: String, slow: Boolean): Boolean {
        val tts = withTimeoutOrNull(4_000L) { ensureDeviceTts() } ?: return false
        return withContext(Dispatchers.Main) {
            val locale = if (DEVANAGARI_REGEX.containsMatchIn(text)) {
                Locale.forLanguageTag("hi-IN")
            } else {
                Locale.forLanguageTag("en-IN")
            }
            runCatching {
                val res = tts.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.language = Locale.US
                }
                tts.setSpeechRate(if (slow) 0.80f else 1.0f)
            }
            _isSynthesizing.value = false
            _isSpeaking.value = true
            val uttId = "sx-${System.nanoTime()}"
            suspendCancellableCoroutine { cont ->
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == uttId && cont.isActive) cont.resume(true)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == uttId && cont.isActive) cont.resume(false)
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == uttId && cont.isActive) cont.resume(false)
                    }
                })
                cont.invokeOnCancellation { runCatching { tts.stop() } }
                val queued = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, uttId)
                if (queued != TextToSpeech.SUCCESS && cont.isActive) cont.resume(false)
            }
        }
    }

    /**
     * Handles one push-to-talk spoken English/Hinglish turn strictly through Firebase AI Logic
     * locked to the selected tutor's [TutorVoiceBinding]. Never calls external voice brokers.
     */
    suspend fun runLiveVoiceTurn(
        @Suppress("UNUSED_PARAMETER") clientUid: String = "",
        coachId: String,
        voiceName: String,
        @Suppress("UNUSED_PARAMETER") nickname: String,
        systemPrompt: String,
        wavBytes: ByteArray,
        slow: Boolean
    ): Pair<String, String>? {
        _isSynthesizing.value = true
        _voiceError.value = null
        try {
            val binding = VoiceCoaches.strictBindingFor(coachId, voiceName)
            if (!aiAvailable || !isSignedIn()) {
                _voiceError.value = "Sign in to talk with ${binding.displayName} (${binding.modelVoiceName})."
                return null
            }
            return runFirebaseAiLiveTurn(
                systemPrompt = systemPrompt,
                wavBytes = wavBytes,
                voiceName = binding.modelVoiceName,
                slow = slow
            )
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    /** Executes a spoken English/Hinglish turn via SpeakXTutorService with split-timeout failover. */
    private suspend fun runFirebaseAiLiveTurn(
        systemPrompt: String,
        wavBytes: ByteArray,
        voiceName: String,
        slow: Boolean
    ): Pair<String, String>? {
        if (!aiAvailable || !isSignedIn()) return null
        val promptText = "Reply naturally in 1-2 short English sentences (brief Hindi/Hinglish hint only if the learner seems stuck), then ask one simple follow-up question."
        val replyText = try {
            tutorService.generateAudioTurn(
                modelName = AI_TURN_PRIMARY_MODEL,
                level = ThinkingLevel.LOW,
                systemPrompt = systemPrompt,
                wavBytes = wavBytes,
                promptText = promptText,
                timeoutMs = AI_PRIMARY_TIMEOUT_MS
            )
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$AI_TURN_PRIMARY_MODEL turn timed out; falling back")
            runCatching {
                tutorService.generateAudioTurn(
                    modelName = AI_TURN_FALLBACK_MODEL,
                    level = ThinkingLevel.MINIMAL,
                    systemPrompt = systemPrompt,
                    wavBytes = wavBytes,
                    promptText = promptText,
                    timeoutMs = AI_FALLBACK_TIMEOUT_MS
                )
            }
                .onFailure { if (it is CancellationException && it !is TimeoutCancellationException) throw it }
                .getOrDefault("")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                val mapped = SpeakXTutorService.mapExceptionToTutorError(e)
                Log.e(TAG, "AI turn failed: ${mapped.code} (${e.javaClass.simpleName})")
                _voiceError.value = mapped.userMessage
                return null
            }
            Log.w(TAG, "$AI_TURN_PRIMARY_MODEL turn transient error; falling back")
            runCatching {
                tutorService.generateAudioTurn(
                    modelName = AI_TURN_FALLBACK_MODEL,
                    level = ThinkingLevel.MINIMAL,
                    systemPrompt = systemPrompt,
                    wavBytes = wavBytes,
                    promptText = promptText,
                    timeoutMs = AI_FALLBACK_TIMEOUT_MS
                )
            }
                .onFailure { if (it is CancellationException && it !is TimeoutCancellationException) throw it }
                .getOrDefault("")
        }
        if (replyText.isBlank()) return null

        _liveOutputCaption.value = replyText
        _isSynthesizing.value = false
        _isSpeaking.value = true
        val binding = VoiceCoaches.bindingFor(voiceName)
        val spokeGemini = speakWithGemini(replyText, binding.modelVoiceName, slow)
        _liveTransport.value = if (spokeGemini) "Gemini voice · ${binding.modelVoiceName}" else "Unavailable"
        if (!spokeGemini) {
            if (_voiceError.value.isNullOrBlank()) {
                _voiceError.value = "Could not play ${binding.displayName}'s voice right now. Please retry."
            }
            return null
        }
        return "" to replyText
    }

    private suspend fun speakWithGemini(text: String, voiceName: String, slow: Boolean): Boolean {
        val binding = VoiceCoaches.strictBindingFor(voiceName, voiceName)
        if (!aiAvailable || !isSignedIn()) {
            _voiceError.value = "Sign in with Google to hear ${binding.displayName} (${binding.modelVoiceName})."
            return false
        }
        _isSynthesizing.value = true
        try {
            val clean = text.replace("*", "").replace("#", "").trim().trim('"')
            var response: GenerateContentResponse? = null
            var lastError: Exception? = null
            for (candidate in TTS_MODELS) {
                try {
                    response = tutorService.synthesizeSpeech(
                        modelName = candidate,
                        text = clean,
                        voiceName = binding.modelVoiceName,
                        slow = slow,
                        timeoutMs = 30_000L
                    )
                    lastError = null
                    break
                } catch (e: TimeoutCancellationException) {
                    _voiceError.value = "${binding.displayName}'s voice timed out. Tap Retry to try again."
                    return false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.e(TAG, "TTS failed on $candidate [${SpeakXTutorService.safeErrorHint(e)}]")
                    if (!shouldTryFallbackModel(e)) {
                        _voiceError.value = formatVoiceError(e, binding)
                        return false
                    }
                }
            }
            if (lastError != null && response == null) {
                _voiceError.value = formatVoiceError(lastError, binding)
                return false
            }
            val audioPart = response?.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
            if (audioPart == null || audioPart.inlineData.isEmpty()) {
                _voiceError.value = "${binding.displayName} did not return audio. Tap Retry."
                return false
            }

            val sampleRate = SAMPLE_RATE_REGEX.find(audioPart.mimeType)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_TTS_SAMPLE_RATE
            _isSynthesizing.value = false
            _isSpeaking.value = true
            playPcmBytes(audioPart.inlineData, sampleRate, slow = false)
            return true
        } finally {
            _isSynthesizing.value = false
        }
    }

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        synchronized(audioTrackLock) {
            if (activeAudioTrack === track) activeAudioTrack = null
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

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            releaseTrackSafely(track)
            _voiceError.value = "Audio output could not start on this device. Please retry."
            return@withContext
        }
        synchronized(audioTrackLock) { activeAudioTrack = track }
        try {
            if (slow) {
                runCatching { track.playbackParams = PlaybackParams().setSpeed(0.85f) }
            }
            track.play()
            var offset = 0
            while (offset < pcm.size && isActive) {
                val written = track.write(pcm, offset, minOf(4096, pcm.size - offset))
                if (written <= 0) break
                offset += written
            }
            // Drain the final queued frames before releasing the speaker and opening the mic.
            val deadline = android.os.SystemClock.elapsedRealtime() + 2_000L
            while (isActive && track.playbackHeadPosition < offset / 2 &&
                android.os.SystemClock.elapsedRealtime() < deadline) delay(15L)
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
        val tts = deviceTts
        if (track != null || tts != null) {
            engineScope.launch(Dispatchers.IO) {
                releaseTrackSafely(track)
                runCatching { tts?.stop() }
            }
        }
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
        invalidatePrewarmedSession()
        disconnectLive()
        clipJob?.cancel()
        clipJob = null
        val track = synchronized(audioTrackLock) {
            val current = activeAudioTrack
            activeAudioTrack = null
            current
        }
        val tts = deviceTts
        deviceTts = null
        deviceTtsReady = false
        if (track != null || tts != null) {
            Thread {
                releaseTrackSafely(track)
                runCatching { tts?.stop() }
                runCatching { tts?.shutdown() }
            }.apply {
                isDaemon = true
                start()
            }
        }
        _isSynthesizing.value = false
        _isSpeaking.value = false
        engineScope.cancel()
    }
}
