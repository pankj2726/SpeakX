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
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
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
private val LIVE_MODELS = listOf("gemini-4-live", "gemini-3.8-live")
private const val LIVE_CONNECT_TIMEOUT_MS = 6_000L
private const val PREWARM_MAX_AGE_MS = 90_000L
private val DEVANAGARI_REGEX = Regex("[\\u0900-\\u097F]")
private val TTS_MODELS = listOf("gemini-3.1-flash-tts-preview", "gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts")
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
class VoiceController(
    private val context: Context,
    private val cloud: Boolean,
    private val aiAvailable: Boolean = cloud
) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private data class PrewarmedLiveSession(
        val coachId: String,
        val voiceName: String,
        val systemPromptHash: Int,
        val modelName: String,
        val session: LiveSession,
        val createdAtMs: Long
    )

    // ---- Live session -----------------------------------------------------------------------
    private var liveSession: LiveSession? = null
    private var liveConnectJob: Job? = null
    private var prewarmJob: Job? = null
    @Volatile
    private var prewarmedSession: PrewarmedLiveSession? = null
    @Volatile
    private var prewarmTargetKey: Triple<String, String, Int>? = null
    @Volatile
    private var lastWorkingLiveModel: String? = null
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

    /** Active transport label shown subtly on Live screen ("Device voice", "Gemini REST", "Cloud voice", "Gemini Live"). */
    private val _liveTransport = MutableStateFlow("Ready")
    val liveTransport: StateFlow<String> = _liveTransport.asStateFlow()

    private val _livePaused = MutableStateFlow(false)
    val isLivePaused: StateFlow<Boolean> = _livePaused.asStateFlow()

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

    init {
        // Purge any legacy client-stored Gemini API key from older versions.
        if (voicePrefs.contains("local_gemini_api_key")) {
            voicePrefs.edit().remove("local_gemini_api_key").apply()
        }
    }

    @Volatile
    private var backendVoiceMissing = false

    fun selectedVoiceId(): String =
        voicePrefs.getString(KEY_SELECTED_VOICE, null).orEmpty().ifBlank { "kore" }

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
    fun prewarmLiveSession(coachId: String, voiceName: String, systemPrompt: String) {
        if (!aiAvailable || _liveState.value != LiveConnectionState.Disconnected) return
        val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId, voiceName)
        val safeCoachId = VoiceCoaches.byId(lockedVoice).id
        val key = Triple(safeCoachId, lockedVoice, systemPrompt.hashCode())
        val existing = prewarmedSession
        val now = android.os.SystemClock.elapsedRealtime()
        if (existing != null &&
            existing.coachId == key.first &&
            existing.voiceName == key.second &&
            existing.systemPromptHash == key.third &&
            now - existing.createdAtMs < PREWARM_MAX_AGE_MS
        ) {
            return
        }
        if (prewarmJob?.isActive == true && prewarmTargetKey == key) return
        invalidatePrewarmedSession()
        prewarmTargetKey = key
        prewarmJob = engineScope.launch(Dispatchers.IO) {
            try {
                val (modelName, session) = connectFastestLiveSession(lockedVoice, systemPrompt) ?: return@launch
                val stateNow = _liveState.value
                if (prewarmTargetKey != key ||
                    (stateNow != LiveConnectionState.Disconnected && stateNow != LiveConnectionState.Connecting)
                ) {
                    runCatching { session.close() }
                    return@launch
                }
                prewarmedSession = PrewarmedLiveSession(
                    coachId = key.first,
                    voiceName = key.second,
                    systemPromptHash = key.third,
                    modelName = modelName,
                    session = session,
                    createdAtMs = android.os.SystemClock.elapsedRealtime()
                )
                Log.i(TAG, "Pre-warmed Gemini Live session ($modelName, voice=$lockedVoice)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pre-warm skipped (${e.javaClass.simpleName})")
            }
        }
    }

    private fun claimPrewarmedSession(coachId: String, lockedVoice: String, systemPrompt: String): LiveSession? {
        val candidate = prewarmedSession ?: return null
        prewarmedSession = null
        val promptHash = systemPrompt.hashCode()
        val fresh = android.os.SystemClock.elapsedRealtime() - candidate.createdAtMs < PREWARM_MAX_AGE_MS
        val exactMatch = candidate.coachId == VoiceCoaches.byId(coachId).id &&
            candidate.voiceName == lockedVoice &&
            candidate.systemPromptHash == promptHash &&
            fresh
        if (exactMatch) {
            Log.i(TAG, "Instant connect using pre-warmed ${candidate.modelName} ($lockedVoice)")
            return candidate.session
        }
        engineScope.launch(Dispatchers.IO) { runCatching { candidate.session.close() } }
        return null
    }

    private suspend fun connectFastestLiveSession(
        lockedVoice: String,
        systemPrompt: String
    ): Pair<String, LiveSession>? {
        val config = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice(lockedVoice))
            inputAudioTranscription = AudioTranscriptionConfig()
            outputAudioTranscription = AudioTranscriptionConfig()
        }
        val preferred = lastWorkingLiveModel
        val ordered = if (preferred != null && preferred in LIVE_MODELS) {
            listOf(preferred) + LIVE_MODELS.filterNot { it == preferred }
        } else {
            LIVE_MODELS
        }
        // Fast path: connect directly to the model already known to work.
        if (preferred != null && preferred in ordered) {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                    modelName = preferred,
                    generationConfig = config,
                    systemInstruction = content { text(systemPrompt) }
                )
                val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) { model.connect() }
                return preferred to session
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (e: Exception) {
                if (!shouldTryFallbackModel(e)) {
                    Log.e(TAG, "Live failed on $preferred (App Check/auth): ${e.localizedMessage}", e)
                    return null
                }
                Log.w(TAG, "Preferred live model $preferred failed (${e.javaClass.simpleName}); racing fallbacks")
            }
        }
        // Cold start: race remaining candidate live models concurrently so the first responder wins immediately.
        val raceCandidates = if (preferred != null && preferred in ordered) {
            ordered.filterNot { it == preferred }
        } else {
            ordered
        }
        if (raceCandidates.isEmpty()) return null
        return coroutineScope {
            val results = Channel<Pair<String, LiveSession>?>(raceCandidates.size)
            val jobs = raceCandidates.map { candidate ->
                launch(Dispatchers.IO) {
                    val outcome = try {
                        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                            modelName = candidate,
                            generationConfig = config,
                            systemInstruction = content { text(systemPrompt) }
                        )
                        val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) { model.connect() }
                        candidate to session
                    } catch (e: CancellationException) {
                        if (e !is TimeoutCancellationException) throw e
                        null
                    } catch (e: Exception) {
                        Log.w(TAG, "Live race candidate $candidate failed: ${e.javaClass.simpleName}")
                        null
                    }
                    if (results.trySend(outcome).isFailure && outcome != null) {
                        runCatching { outcome.second.close() }
                    }
                }
            }
            var winner: Pair<String, LiveSession>? = null
            for (i in raceCandidates.indices) {
                val item = results.receive()
                if (item != null) {
                    winner = item
                    lastWorkingLiveModel = item.first
                    jobs.forEach { it.cancel() }
                    break
                }
            }
            results.close()
            // Close any losing session that raced in right after winner was chosen.
            while (true) {
                val extra = results.tryReceive().getOrNull() ?: break
                if (extra !== winner) {
                    runCatching { extra.second.close() }
                }
            }
            winner
        }
    }

    fun connectionToken(): String =
        voicePrefs.getString(KEY_CONNECTION_TOKEN, null).orEmpty().trim()

    fun clearProvisionedToken() {
        voicePrefs.edit().remove(KEY_CONNECTION_TOKEN).remove(KEY_TOKEN_UID).apply()
    }

    fun hasCloudVoiceBroker(): Boolean =
        aiAvailable || BuildConfig.APPWRITE_VOICE_URL.isNotBlank() || BuildConfig.SUPABASE_URL.isNotBlank()

    private suspend fun appCheckHeaderToken(): String = try {
        FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token.orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        ""
    }

    private suspend fun firebaseEdgeToken(): String? = try {
        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token?.takeIf { it.isNotBlank() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }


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
            val firebaseToken = firebaseEdgeToken() ?: return@runCatching Unit
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                setRequestProperty("Authorization", "Bearer $firebaseToken")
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
        _livePaused.value = false
        _coachMood.value = "smile"
        _coachGesture.value = "wave"
        _liveOutputCaption.value = ""
        _liveUserCaption.value = ""
        _micLevel.value = 0f
        flushCurrentRecording = false
        _liveTransport.value = when {
            aiAvailable -> "Gemini AI"
            BuildConfig.SUPABASE_URL.isNotBlank() -> "Connecting"
            else -> "Device voice"
        }
        _liveState.value = LiveConnectionState.Connected
        transcriptCallback = onTranscriptChunk

        val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId, voiceName)
        liveConnectJob = engineScope.launch {
            try {
                val sessionStart = if (!aiAvailable) {
                    runSupabaseStartSession(
                        clientUid = clientUid,
                        coachId = coachId,
                        voiceName = lockedVoice,
                        nickname = nickname,
                        systemPrompt = systemPrompt,
                        slow = slow
                    )
                } else null
                _isSynthesizing.value = false

                if (sessionStart != null) {
                    val (replyText, mood, gesture, audioB64, mime) = sessionStart
                    _liveTransport.value = if (audioB64.isNotEmpty()) "Gemini voice" else "Device voice"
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
                        speakAndAwait(replyText, lockedVoice, slow, coachId)
                    }
                    _isAiSpeaking.value = false
                } else if (openingLine.isNotBlank()) {
                    _liveTransport.value = if (aiAvailable) "Gemini voice" else "Device voice"
                    _liveOutputCaption.value = openingLine
                    onTranscriptChunk("TUTOR", openingLine)
                    _isAiSpeaking.value = true
                    val spokeGemini = aiAvailable && speakWithGemini(openingLine, lockedVoice, slow)
                    if (!spokeGemini) {
                        _liveTransport.value = "Device voice"
                        speakWithDeviceTts(openingLine, lockedVoice, slow)
                    }
                    _isAiSpeaking.value = false
                }

                while (isActive && _liveState.value == LiveConnectionState.Connected) {
                    if (_isLiveMuted.value || _livePaused.value) {
                        delay(180L)
                        continue
                    }
                    flushCurrentRecording = false
                    _isUserSpeaking.value = true
                    val recording = WordRecorder.record(
                        maxMs = 8_000,
                        silenceFramesToStop = 12,
                        shouldStopEarly = { flushCurrentRecording || _livePaused.value || _isLiveMuted.value }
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
                    if (_livePaused.value || (_isLiveMuted.value && !flushedByMute)) {
                        continue
                    }
                    if (recording == null || (!recording.hadSpeech && !flushedByMute)) {
                        delay(120L)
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
                        currentCoroutineContext().ensureActive()
                        _liveState.value = LiveConnectionState.Error("Tutor unavailable. Tap Start to retry.")
                        return@launch
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _isAiSpeaking.value = false
                _isSynthesizing.value = false
                _isUserSpeaking.value = false
                _liveState.value = LiveConnectionState.Error("Call interrupted. Tap Start to retry.")
                Log.w(TAG, "Direct live loop stopped: ${e.javaClass.simpleName}")
            }
        }
    }

    fun toggleLivePause() {
        if (_liveState.value != LiveConnectionState.Connected) return
        _livePaused.value = !_livePaused.value
        if (_livePaused.value) {
            _micLevel.value = 0f
            _isUserSpeaking.value = false
            stopSpeaking()
        }
    }

    @SuppressLint("MissingPermission")
    fun startLiveCall(
        voiceName: String,
        systemPrompt: String,
        openingDirective: String,
        onTranscriptChunk: (speaker: String, text: String) -> Unit,
        onFallbackToDirect: (() -> Unit)? = null,
        coachId: String = voiceName.lowercase(),
        nickname: String = "Learner"
    ) {
        if (!hasMicPermission()) {
            _liveState.value = LiveConnectionState.Error("Microphone permission is needed to talk live.")
            return
        }

        val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId, voiceName)
        val canonicalCoachId = VoiceCoaches.byId(lockedVoice).id
        val instantSession = claimPrewarmedSession(canonicalCoachId, lockedVoice, systemPrompt)
        val inFlightPrewarm = if (instantSession == null &&
            prewarmJob?.isActive == true &&
            prewarmTargetKey == Triple(canonicalCoachId, lockedVoice, systemPrompt.hashCode())
        ) prewarmJob else null
        if (inFlightPrewarm == null) {
            invalidatePrewarmedSession()
        }

        stopSpeaking()
        disconnectLive()
        _voiceError.value = null
        _liveOutputCaption.value = ""
        _isLiveMuted.value = false
        _livePaused.value = false
        _liveState.value = if (instantSession != null) LiveConnectionState.Connected else LiveConnectionState.Connecting
        transcriptCallback = onTranscriptChunk

        liveConnectJob = engineScope.launch {
            try {
                // 1. Primary: Firebase AI Logic liveModel WebSocket (instant when pre-warmed, otherwise raced concurrently).
                if (aiAvailable) {
                    var session: LiveSession? = instantSession
                    if (session == null && inFlightPrewarm != null) {
                        withTimeout(LIVE_CONNECT_TIMEOUT_MS) {
                            runCatching { inFlightPrewarm.join() }
                        }
                        session = claimPrewarmedSession(canonicalCoachId, lockedVoice, systemPrompt)
                        if (prewarmJob === inFlightPrewarm) {
                            prewarmJob = null
                            prewarmTargetKey = null
                        }
                    }
                    if (session == null) {
                        session = connectFastestLiveSession(lockedVoice, systemPrompt)?.also { (m, _) ->
                            Log.i(TAG, "Live connected using $m ($lockedVoice)")
                        }?.second
                    }
                    if (session != null) {
                        liveSession = session
                        _liveTransport.value = "Gemini Live · $lockedVoice"
                        _liveState.value = LiveConnectionState.Connected
                        if (openingDirective.isNotBlank()) {
                            engineScope.launch(Dispatchers.IO) {
                                try {
                                    session.send(openingDirective)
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
                            muted = { _isLiveMuted.value || _livePaused.value },
                            onReady = { _liveState.value = LiveConnectionState.Connected },
                            onLevel = { level ->
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (level >= 0.015f && !_isLiveMuted.value && !_livePaused.value) {
                                    if (!_isUserSpeaking.value) _liveUserCaption.value = ""
                                    lastSpeechAt = now
                                }
                                _micLevel.value = if (_isLiveMuted.value || _livePaused.value) 0f else level
                                _isUserSpeaking.value = !_isLiveMuted.value && !_livePaused.value && lastSpeechAt > 0 && now - lastSpeechAt < 300
                            },
                            onContent = ::handleLiveContent,
                            onPlayback = { _isAiSpeaking.value = it }
                        )
                        if (_liveState.value == LiveConnectionState.Connected) {
                            cleanupLiveSessionOnly()
                            handoffToFallback(onFallbackToDirect, "The live call ended. Tap Start to talk again.")
                        }
                        return@launch
                    } else {
                        Log.w(TAG, "Firebase AI Live unavailable for $lockedVoice; checking fallback brokers.")
                    }
                }

                // 2. Fallback: Ephemeral Gemini Live WebSocket via broker (Appwrite first, then Supabase).
                // Neither backend proxies the WebSocket or ships a long-lived Gemini API key in the APK.
                val firebaseToken = firebaseEdgeToken()
                if (!firebaseToken.isNullOrBlank()) {
                    val brokers = buildList {
                        val appwriteUrl = BuildConfig.APPWRITE_VOICE_URL.trim()
                        if (appwriteUrl.startsWith("https://")) {
                            add(Triple(appwriteUrl, "", "Gemini Live · Appwrite"))
                        }
                        val sbUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
                        if (sbUrl.startsWith("https://")) {
                            add(Triple("$sbUrl/functions/v1/speakx-voice", BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim(), "Gemini Live · Ephemeral"))
                        }
                    }
                    val appCheckToken = appCheckHeaderToken()
                    var lastSpeechAt = 0L
                    for ((brokerUrl, sbKey, transportLabel) in brokers) {
                        val outcome = GeminiLiveTokenClient.requestLiveSessionOutcome(
                            brokerUrl = brokerUrl,
                            firebaseIdToken = firebaseToken,
                            coachId = coachId,
                            nickname = nickname,
                            supabasePublishableKey = sbKey,
                            appCheckToken = appCheckToken
                        )
                        val ephemeral = when (outcome) {
                            is LiveTokenOutcome.Success -> outcome.session
                            is LiveTokenOutcome.QuotaExceeded -> {
                                _voiceError.value = outcome.message
                                _liveTransport.value = "Device voice"
                                handoffToFallback(onFallbackToDirect, outcome.message)
                                return@launch
                            }
                            is LiveTokenOutcome.SignInRequired -> {
                                _voiceError.value = outcome.message
                                _liveTransport.value = "Device voice"
                                handoffToFallback(onFallbackToDirect, outcome.message)
                                return@launch
                            }
                            LiveTokenOutcome.Unavailable -> continue
                        }
                        val ranLive = EphemeralGeminiLiveWs.run(
                            session = ephemeral,
                            openingDirective = openingDirective,
                            muted = { _isLiveMuted.value || _livePaused.value },
                            onReady = {
                                _liveTransport.value = transportLabel
                                _liveState.value = LiveConnectionState.Connected
                                Log.i(TAG, "Connected via $transportLabel (${ephemeral.voiceName})")
                            },
                            onLevel = { level ->
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (level >= 0.015f && !_isLiveMuted.value && !_livePaused.value) {
                                    if (!_isUserSpeaking.value) _liveUserCaption.value = ""
                                    lastSpeechAt = now
                                }
                                _micLevel.value = if (_isLiveMuted.value || _livePaused.value) 0f else level
                                _isUserSpeaking.value = !_isLiveMuted.value && !_livePaused.value &&
                                    lastSpeechAt > 0 && now - lastSpeechAt < 300
                            },
                            onTranscript = { speaker, text ->
                                if (speaker == "USER") {
                                    _liveUserCaption.value = (_liveUserCaption.value + text).takeLast(220)
                                } else {
                                    if (!_isAiSpeaking.value) _liveOutputCaption.value = ""
                                    _liveOutputCaption.value = (_liveOutputCaption.value + text).takeLast(220)
                                }
                                transcriptCallback?.invoke(speaker, text)
                            },
                            onPlayback = { _isAiSpeaking.value = it }
                        )
                        if (ranLive) {
                            if (_liveState.value == LiveConnectionState.Connected) {
                                handoffToFallback(onFallbackToDirect, "The live call ended. Tap Start to talk again.")
                            }
                            return@launch
                        }
                    }
                }

                // 3. No WebSocket path connected; switch to direct Gemini turn loop.
                handoffToFallback(onFallbackToDirect, "Using device voice — tap Start to speak.")
            } catch (e: TimeoutCancellationException) {
                cleanupLiveSessionOnly()
                handoffToFallback(onFallbackToDirect, "Using device voice — tap Start to speak.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live WebSocket unavailable (${e.javaClass.simpleName}); auto-switching to interactive live turn.")
                cleanupLiveSessionOnly()
                handoffToFallback(onFallbackToDirect, formatVoiceError(e))
            }
        }
    }

    private fun handoffToFallback(onFallbackToDirect: (() -> Unit)?, fallbackErrorMessage: String) {
        if (onFallbackToDirect != null) {
            // Detach the finishing WebSocket job before launching direct mode so disconnectLive() doesn't cancel itself.
            liveConnectJob = null
            engineScope.launch { onFallbackToDirect() }
        } else {
            _liveState.value = LiveConnectionState.Error(fallbackErrorMessage)
        }
    }

    private fun handleLiveContent(content: LiveServerContent) {
        val userText = content.inputTranscription?.text.orEmpty()
        val modelText = content.outputTranscription?.text.orEmpty()
        if (userText.isNotEmpty()) {
            _liveUserCaption.value = (_liveUserCaption.value + userText).takeLast(220)
            transcriptCallback?.invoke("USER", userText)
        }
        if (modelText.isNotEmpty()) {
            if (!_isAiSpeaking.value) _liveOutputCaption.value = ""
            _liveOutputCaption.value = (_liveOutputCaption.value + modelText).takeLast(220)
            transcriptCallback?.invoke("TUTOR", modelText)
        }
    }

    fun muteAndSendCurrentTurn() = toggleLiveMute()

    fun toggleLiveMute() {
        if (_liveState.value != LiveConnectionState.Connected) return
        if (_isLiveMuted.value && !hasMicPermission()) return
        _isLiveMuted.value = !_isLiveMuted.value
        if (_isLiveMuted.value) {
            _micLevel.value = 0f
            _isUserSpeaking.value = false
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
        _livePaused.value = false
        _micLevel.value = 0f
        _liveUserCaption.value = ""
        _liveOutputCaption.value = ""
        _liveTransport.value = "Ready"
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
            lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") ->
                "Voice quota is busy — switched to device voice."
            lower.contains("network") || lower.contains("unable to resolve host") || lower.contains("connection") ->
                "Offline mode — using device voice."
            else -> "Hands-free device voice ready — tap Start to practice."
        }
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
     * Speaks [text] using the exact selected Gemini prebuilt voice via Firebase AI Logic TTS,
     * falling back to backend endpoints or gender-matched Hindi/Indian English device TTS.
     */
    suspend fun speakAndAwait(text: String, voiceName: String, slow: Boolean, coachId: String = ""): Boolean {
        val clean = text.replace("*", "").replace("#", "").trim()
        if (clean.isBlank()) return false
        val lockedVoice = VoiceCoaches.strictVoiceForCoach(coachId.ifBlank { voiceName }, voiceName)
        _voiceError.value = null
        return try {
            when {
                aiAvailable && speakWithGemini(clean, lockedVoice, slow) -> true
                speakWithSupabaseEdge(clean, lockedVoice, slow) -> true
                cloud && speakWithBackendFunction(clean, lockedVoice, slow) -> true
                else -> speakWithDeviceTts(clean, lockedVoice, slow)
            }
        } finally {
            _isSynthesizing.value = false
            _isSpeaking.value = false
        }
    }

    /**
     * Handles one full spoken English/Hinglish turn with a Gemini coach via Firebase AI Logic
     * (`gemini-4-hydrogen` LOW -> `gemini-3.5-flash-lite` MINIMAL + `gemini-3.1-flash-tts-preview`),
     * falling back to local REST key, Supabase Edge, or Cloud Functions.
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
            if (aiAvailable) {
                val aiReply = runFirebaseAiLiveTurn(
                    systemPrompt = systemPrompt,
                    wavBytes = wavBytes,
                    voiceName = lockedVoice,
                    slow = slow
                )
                if (aiReply != null) {
                    return aiReply
                }
            }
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

    private fun createTurnModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                maxOutputTokens = 256
                temperature = 0.6f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private suspend fun streamAudioTurn(model: GenerativeModel, wavBytes: ByteArray): String {
        val request = content {
            inlineData(wavBytes, "audio/wav")
            text("हिंदी (Hindi) में गर्मजोशी से समझाते हुए और सही English sentence बोलकर 1-2 छोटे वाक्यों में जवाब दें और अंत में एक आसान follow-up सवाल पूछें।")
        }
        val buffer = StringBuilder()
        model.generateContentStream(request).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                _liveOutputCaption.value = buffer.toString().takeLast(220)
            }
        }
        return buffer.toString().trim()
    }

    /** Executes a spoken English/Hinglish turn via Firebase AI Logic with App Check & split-timeout failover. */
    private suspend fun runFirebaseAiLiveTurn(
        systemPrompt: String,
        wavBytes: ByteArray,
        voiceName: String,
        slow: Boolean
    ): Pair<String, String>? {
        val primary = createTurnModel(AI_TURN_PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createTurnModel(AI_TURN_FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        val replyText = try {
            withTimeout(AI_PRIMARY_TIMEOUT_MS) { streamAudioTurn(primary, wavBytes) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$AI_TURN_PRIMARY_MODEL turn timed out; falling back", e)
            runCatching { withTimeout(AI_FALLBACK_TIMEOUT_MS) { streamAudioTurn(fallback, wavBytes) } }
                .onFailure { if (it is CancellationException && it !is TimeoutCancellationException) throw it }
                .getOrDefault("")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Firebase AI turn failed (non-transient): ${e.localizedMessage}", e)
                _voiceError.value = e.localizedMessage
                return null
            }
            Log.w(TAG, "$AI_TURN_PRIMARY_MODEL turn transient error; falling back", e)
            runCatching { withTimeout(AI_FALLBACK_TIMEOUT_MS) { streamAudioTurn(fallback, wavBytes) } }
                .onFailure { if (it is CancellationException && it !is TimeoutCancellationException) throw it }
                .getOrDefault("")
        }
        if (replyText.isBlank()) return null

        _liveOutputCaption.value = replyText
        _isSynthesizing.value = false
        _isSpeaking.value = true
        val spokeGemini = speakWithGemini(replyText, voiceName, slow)
        _liveTransport.value = if (spokeGemini) "Gemini voice" else "Device voice"
        if (!spokeGemini) {
            speakWithDeviceTts(replyText, voiceName, slow)
        }
        return "" to replyText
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
            val firebaseToken = firebaseEdgeToken() ?: return@runCatching null
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                setRequestProperty("Authorization", "Bearer $firebaseToken")
                val ac = appCheckHeaderToken()
                if (ac.isNotBlank()) setRequestProperty("X-Firebase-AppCheck", ac)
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
            val firebaseToken = firebaseEdgeToken() ?: return@runCatching null
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 50_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                setRequestProperty("Authorization", "Bearer $firebaseToken")
                val ac = appCheckHeaderToken()
                if (ac.isNotBlank()) setRequestProperty("X-Firebase-AppCheck", ac)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode == 429) {
                    _voiceError.value = "Daily free Gemini voice limit reached. Using free on-device voice."
                    return@runCatching null
                }
                if (conn.responseCode !in 200..299) return@runCatching null
                JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
        _isSynthesizing.value = false
        if (res == null) return@withContext null

        currentCoroutineContext().ensureActive()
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
            val firebaseToken = firebaseEdgeToken() ?: return@runCatching null
            val conn = (URL("$baseUrl/functions/v1/speakx-voice").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 50_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", pubKey)
                setRequestProperty("Authorization", "Bearer $firebaseToken")
                val ac = appCheckHeaderToken()
                if (ac.isNotBlank()) setRequestProperty("X-Firebase-AppCheck", ac)
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode == 429) {
                    _voiceError.value = "Daily free Gemini voice limit reached. Using free on-device voice."
                    return@runCatching null
                }
                if (conn.responseCode !in 200..299) return@runCatching null
                JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext null

        currentCoroutineContext().ensureActive()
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
        _liveTransport.value = if (audioB64.isNotEmpty()) "Gemini voice" else "Device voice"
        if (audioB64.isNotEmpty()) {
            val sampleRate = SAMPLE_RATE_REGEX.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: DEFAULT_TTS_SAMPLE_RATE
            playPcmBytes(Base64.decode(audioB64, Base64.DEFAULT), sampleRate, slow)
        } else {
            speakWithDeviceTts(replyText, voiceName, slow)
        }
        transcript to replyText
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
        val lockedVoice = VoiceCoaches.strictVoiceForCoach(voiceName, voiceName)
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
                            speechConfig = SpeechConfig(voice = Voice(lockedVoice))
                        }
                    )
                    response = withTimeout(30_000L) { model.generateContent(clean) }
                    break
                } catch (e: TimeoutCancellationException) {
                    return false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!shouldTryFallbackModel(e)) {
                        Log.e(TAG, "TTS failed on $candidate (App Check/auth): ${e.localizedMessage}", e)
                        return false
                    }
                    Log.w(TAG, "TTS failed on $candidate: ${e.javaClass.simpleName}")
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
        val lockedVoice = VoiceCoaches.strictVoiceForCoach(voiceName, voiceName)
        val wantsFemale = VoiceCoaches.isFemaleVoice(lockedVoice)
        val hasDevanagari = DEVANAGARI_REGEX.containsMatchIn(text)
        runCatching {
            val candidates = tts.voices.orEmpty()
            val targetLocale = if (hasDevanagari) "hi" else "en"
            val localeMatches = candidates.filter {
                it.locale.language.equals(targetLocale, ignoreCase = true) && it.locale.country.equals("IN", ignoreCase = true)
            }.ifEmpty {
                candidates.filter { it.locale.language.equals(targetLocale, ignoreCase = true) }
            }.ifEmpty {
                candidates.filter { it.locale.language == "en" && it.locale.country == "IN" }
            }
            val genderMatch = localeMatches.firstOrNull { v ->
                val n = v.name.lowercase()
                if (wantsFemale) n.contains("female") || n.contains("-f") || n.contains("hie") || n.contains("hia")
                else n.contains("male") || n.contains("-m") || n.contains("hid") || n.contains("hib")
            }
            (genderMatch ?: localeMatches.firstOrNull())?.let { tts.voice = it }
        }
        tts.setPitch(if (wantsFemale) 1.04f else 0.90f)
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
        invalidatePrewarmedSession()
        disconnectLive()
        stopSpeaking()
        runCatching { deviceTts?.shutdown() }
        deviceTts = null
        engineScope.cancel()
    }
}
