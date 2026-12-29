package com.example.data

import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SpeakXCoach"
private const val FUNCTIONS_REGION = "asia-south1"
private const val CALL_TIMEOUT_MS = 30_000L
private const val MAX_AUDIO_BASE64_CHARS = 1_400_000
private const val MAX_WORD_CHARS = 40

data class LiveTokenResult(
    val token: String,
    val model: String,
    val apiVersion: String,
    val voiceName: String,
    val wsUrl: String,
    val expiresAt: String,
    val newSessionExpiresAt: String
)

data class TtsAudioResult(
    val audioBytes: ByteArray,
    val mimeType: String,
    val voiceName: String,
    val model: String
)

/**
 * AI coaching backend routing through SpeakX's canonical Firebase backend (`asia-south1`):
 *  1. SpeakX Cloud Functions (`backend/functions`, signed-in users + App Check),
 *  2. Gemini via [SpeakXTutorService] (Firebase AI Logic + App Check),
 *  3. seeded content from the bundled catalog (₹0 offline fallback).
 */
class CoachBackend(
    private val cloud: Boolean,
    private val aiAvailable: Boolean,
    private val tutorService: SpeakXTutorService
) {

    private val functions: FirebaseFunctions by lazy { FirebaseFunctions.getInstance(FUNCTIONS_REGION) }

    /** Set once a call shows the backend is not deployed, so later calls skip straight to tier 2. */
    @Volatile
    private var backendMissing = false

    // ---- Tier 1: Cloud Functions ------------------------------------------------------------

    private fun isSignedIn(): Boolean =
        runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)

    private suspend fun callBackend(name: String, data: Map<String, Any?>): JSONObject? {
        if (!cloud || !isSignedIn() || backendMissing) return null
        return try {
            val isCatalogRead = name == "getContentFn" || (name == "getDailyChallengeFn" && data["fresh"] != true)
            val timeoutMs = if (isCatalogRead) 4500L else CALL_TIMEOUT_MS
            val result = withTimeout(timeoutMs) {
                functions.getHttpsCallable(name).call(data).await()
            }
            (result.data as? Map<*, *>)?.let { JSONObject(it) }
        } catch (_: TimeoutCancellationException) {
            return null
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFunctionsException) {
            if (e.code == FirebaseFunctionsException.Code.NOT_FOUND ||
                e.code == FirebaseFunctionsException.Code.UNIMPLEMENTED
            ) {
                backendMissing = true
            }
            Log.w(TAG, "$name failed with ${e.code}")
            null
        } catch (e: Exception) {
            Log.w(TAG, "$name failed: ${e.javaClass.simpleName}")
            null
        }
    }

    // ---- Tier 2: Gemini via SpeakXTutorService ----------------------------------------------

    private suspend fun askGemini(prompt: String, audioWav: ByteArray? = null): JSONObject? {
        if (!cloud || !aiAvailable || !isSignedIn()) return null
        return when (val result = tutorService.generateJson(prompt, audioWav)) {
            is TutorResult.Success -> extractJson(result.value)
            is TutorResult.Failure -> {
                Log.w(TAG, "Tutor JSON request failed: ${result.error.code}")
                null
            }
        }
    }

    // ---- Features ---------------------------------------------------------------------------

    /** Returns the remote catalog when Cloud Functions backend is deployed and reachable. */
    suspend fun remoteCatalog(): JSONObject? = callBackend("getContentFn", emptyMap())

    /**
     * Mints a single-use `v1beta` ephemeral Gemini Live token via `createLiveTokenFn`
     * (`uses: 1`, `newSessionExpireTime: +2m`, `expireTime: +15m`, `sessionResumption`,
     * model fallback `models/gemini-4-live` -> `models/gemini-3.8-live` -> `models/gemini-live-1`).
     */
    suspend fun createLiveToken(
        voiceName: String,
        coachId: String = "",
        nickname: String = "",
        mode: LiveSessionMode = LiveSessionMode.TUTOR,
        sourceLang: String = "English",
        targetLang: String = "Hindi",
        resumeHandle: String = ""
    ): LiveTokenResult? {
        val canonicalVoice = VoiceCoaches.strictVoiceForCoach(coachId.ifBlank { voiceName }, voiceName)
        val payload = hashMapOf<String, Any?>(
            "coachId" to coachId.ifBlank { canonicalVoice.lowercase() },
            "voiceName" to canonicalVoice,
            "mode" to mode.name,
            "nickname" to nickname.trim().take(40),
            "sourceLang" to sourceLang.trim().take(40),
            "targetLang" to targetLang.trim().take(40)
        )
        if (resumeHandle.isNotBlank()) {
            payload["resumeHandle"] = resumeHandle.trim().take(512)
        }
        val res = callBackend("createLiveTokenFn", payload) ?: return null
        if (res.optString("source") != "gemini") return null
        val token = res.optString("token").trim()
        if (token.isBlank()) return null
        val wsUrl = res.optString("wsUrl").trim()
            .ifBlank { "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContentConstrained" }
        return LiveTokenResult(
            token = token,
            model = res.optString("model").ifBlank { "models/gemini-4-live" },
            apiVersion = res.optString("apiVersion").ifBlank { "v1beta" },
            voiceName = res.optString("voiceName").ifBlank { canonicalVoice },
            wsUrl = wsUrl,
            expiresAt = res.optString("expiresAt"),
            newSessionExpiresAt = res.optString("newSessionExpiresAt")
        )
    }

    /** Synthesizes spoken audio via `synthesizeSpeechFn` (`gemini-3.8-flash-tts` -> `gemini-3.8-flash-lite-tts`). */
    suspend fun synthesizeSpeech(
        text: String,
        voiceName: String,
        slow: Boolean = false,
        coachId: String = ""
    ): TtsAudioResult? {
        val clean = text.trim().take(1200)
        if (clean.isBlank()) return null
        val canonicalVoice = VoiceCoaches.strictVoiceForCoach(coachId.ifBlank { voiceName }, voiceName)
        val res = callBackend(
            "synthesizeSpeechFn",
            mapOf(
                "text" to clean,
                "voiceName" to canonicalVoice,
                "coachId" to coachId.ifBlank { canonicalVoice.lowercase() },
                "slow" to slow
            )
        ) ?: return null
        if (res.optString("source") != "gemini") return null
        val b64 = res.optString("audioBase64")
        if (b64.isBlank()) return null
        val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull() ?: return null
        if (bytes.isEmpty()) return null
        return TtsAudioResult(
            audioBytes = bytes,
            mimeType = res.optString("mimeType").ifBlank { "audio/pcm;rate=24000" },
            voiceName = res.optString("voiceName").ifBlank { canonicalVoice },
            model = res.optString("model").ifBlank { "gemini-3.8-flash-tts" }
        )
    }

    suspend fun dailyChallengeResult(level: String, avoidWords: List<String> = emptyList()): TutorResult<List<ChallengeQuestion>> {
        val remote = callBackend("getDailyChallengeFn", mapOf("level" to level, "fresh" to true))
        val parsed = parseChallengeQuestions(remote)
        if (parsed.isNotEmpty()) return TutorResult.Success(parsed)
        return tutorService.generateDailyChallenge(level = level, avoidWords = avoidWords, count = 5)
    }

    suspend fun dailyChallenge(catalog: Catalog, level: String, dateKey: String, fresh: Boolean): List<ChallengeQuestion> {
        val seeded = ProgressEngine.seededChallenge(catalog.challenges[level] ?: catalog.challenges["A1"].orEmpty(), level, dateKey)
        if (cloud && isSignedIn()) {
            val remote = callBackend("getDailyChallengeFn", mapOf("level" to level, "fresh" to fresh))
            val parsed = parseChallengeQuestions(remote)
            if (parsed.isNotEmpty()) return parsed
        }
        if (fresh && cloud && aiAvailable && isSignedIn()) {
            when (val res = tutorService.generateDailyChallenge(level = level, avoidWords = seeded.map { it.options[it.answer] }, count = 5)) {
                is TutorResult.Success -> if (res.value.isNotEmpty()) return res.value
                is TutorResult.Failure -> Log.w(TAG, "Gemini daily challenge failed: ${res.error.code}")
            }
        }
        return seeded
    }

    suspend fun analyzePronunciation(
        word: PracticeWord,
        wav: ByteArray,
        level: String = UserRepository.DEFAULT_LEVEL
    ): TutorResult<PronunciationResult> {
        val cleanWord = word.word.trim().take(MAX_WORD_CHARS)
        val audioBase64 = if (wav.isNotEmpty()) Base64.encodeToString(wav, Base64.NO_WRAP) else ""
        if (cleanWord.isNotEmpty() && audioBase64.length <= MAX_AUDIO_BASE64_CHARS) {
            val remote = callBackend(
                "analyzePronunciationFn",
                mapOf(
                    "word" to cleanWord,
                    "audioBase64" to audioBase64,
                    "mimeType" to "audio/wav"
                )
            )
            if (remote != null) {
                return if (remote.optString("source") == "gemini" && remote.has("matchPercent") && !remote.isNull("matchPercent")) {
                    TutorResult.Success(parsePronunciation(remote, word))
                } else {
                    TutorResult.Success(seededPronunciation(word))
                }
            }
        }
        if (cloud && aiAvailable && isSignedIn()) {
            when (val res = tutorService.analyzePronunciation(
                word = word.word,
                ipa = word.ipa,
                audioWav = wav,
                level = level
            )) {
                is TutorResult.Success -> return TutorResult.Success(
                    res.value.copy(
                        ipa = res.value.ipa.ifBlank { word.ipa },
                        commonSlip = res.value.commonSlip.ifBlank { word.slip }
                    )
                )
                is TutorResult.Failure -> Log.w(TAG, "Pronunciation fallback to seed: ${res.error.code}")
            }
        }
        return TutorResult.Success(seededPronunciation(word))
    }

    suspend fun roleplayFeedbackResult(
        turns: List<TranscriptTurn>,
        level: String = UserRepository.DEFAULT_LEVEL
    ): TutorResult<RoleplayFeedback> {
        if (turns.none { it.speaker == "CANDIDATE" }) {
            return TutorResult.Failure(TutorError.ModelError)
        }
        if (!cloud || !aiAvailable || !isSignedIn()) {
            return TutorResult.Failure(TutorError.SignedOut)
        }
        return tutorService.evaluateRoleplay(turns, level)
    }

    suspend fun roleplayFeedback(
        catalog: Catalog,
        turns: List<TranscriptTurn>,
        level: String = UserRepository.DEFAULT_LEVEL
    ): RoleplayFeedback {
        return when (val res = roleplayFeedbackResult(turns, level)) {
            is TutorResult.Success -> res.value
            is TutorResult.Failure -> {
                Log.w(TAG, "Roleplay feedback error: ${res.error.code}")
                seededRoleplayFeedback(turns)
            }
        }
    }

    /** Asks the backend to delete the Firestore document and the auth user. */
    suspend fun deleteAccount(): Boolean =
        callBackend("deleteMyAccountFn", emptyMap())?.optBoolean("deleted") == true

    // ---- Parsing & seeds --------------------------------------------------------------------

    private fun parseChallengeQuestions(o: JSONObject?): List<ChallengeQuestion> {
        val arr = o?.optJSONArray("questions") ?: return emptyList()
        val out = mutableListOf<ChallengeQuestion>()
        for (i in 0 until arr.length()) {
            val q = arr.optJSONObject(i) ?: continue
            val opts = q.optJSONArray("options").toStringList()
            val answer = q.optInt("answer", -1)
            val prompt = q.optString("prompt").trim()
            if (prompt.isBlank() || opts.size < 3 || answer !in opts.indices) continue
            out.add(
                ChallengeQuestion(
                    id = q.optString("id").ifBlank { "remote-${i + 1}" },
                    kind = q.optString("kind").ifBlank { "DAILY CHALLENGE" },
                    prompt = prompt,
                    options = opts,
                    answer = answer,
                    whyEn = q.optString("whyEn").trim(),
                    whyHi = q.optString("whyHi").trim()
                )
            )
        }
        return out
    }

    private fun seededPronunciation(word: PracticeWord) = PronunciationResult(
        word = word.word,
        matchPercent = 0,
        heardAs = word.word,
        noteEn = word.noteEn,
        noteHi = word.noteHi,
        source = "seed",
        ipa = word.ipa,
        commonSlip = word.slip
    )

    private fun parsePronunciation(o: JSONObject, word: PracticeWord) = PronunciationResult(
        word = word.word,
        matchPercent = o.optInt("matchPercent", 0).coerceIn(0, 100),
        heardAs = o.optString("heardAs").ifBlank { word.word }.take(60),
        noteEn = o.optString("noteEn").ifBlank { word.noteEn }.take(300),
        noteHi = o.optString("noteHi").ifBlank { word.noteHi }.take(300),
        source = "gemini",
        ipa = o.optString("ipa").ifBlank { word.ipa },
        commonSlip = o.optString("commonSlip").ifBlank { word.slip }.take(240)
    )

    private fun parseFeedback(o: JSONObject, seeded: RoleplayFeedback): RoleplayFeedback {
        val tips = o.optJSONArray("tips").toStringList().take(3)
        return RoleplayFeedback(
            clarity = o.optInt("clarity", seeded.clarity).coerceIn(0, 100),
            tone = o.optInt("tone", seeded.tone).coerceIn(0, 100),
            summary = o.optString("summary").ifBlank { seeded.summary }.take(500),
            tips = tips.ifEmpty { seeded.tips },
            source = "gemini"
        )
    }

    companion object {
        /** Same heuristic as the backend: fuller, politer answers score higher. */
        fun seededRoleplayFeedback(turns: List<TranscriptTurn>): RoleplayFeedback {
            val answers = turns.filter { it.speaker == "CANDIDATE" }
            val words = answers.sumOf { a -> a.text.split(Regex("\\s+")).count { it.isNotBlank() } }
            val perAnswer = if (answers.isEmpty()) 0.0 else words.toDouble() / answers.size
            val polite = answers.any { Regex("\\b(thank|please|glad|happy to|pleasure)\\b", RegexOption.IGNORE_CASE).containsMatchIn(it.text) }
            return RoleplayFeedback(
                clarity = if (answers.isEmpty()) 0 else Math.round(45 + minOf(perAnswer, 30.0) * 1.3).toInt().coerceIn(0, 100),
                tone = if (answers.isEmpty()) 0 else (55 + minOf(answers.size, 6) * 4 + if (polite) 10 else 0).coerceIn(0, 100),
                summary = if (answers.isEmpty()) {
                    "We could not hear any answers this time. Try again and speak a little closer to the phone."
                } else {
                    "Try extending each answer with a specific example. These estimates use answer length and courtesy words."
                },
                tips = listOf(
                    "Start each answer with one clear sentence, then add an example.",
                    "Use the past tense when you describe your experience.",
                    "End with a short, confident closing line such as “That is why I am a good fit.”"
                ),
                source = "seed"
            )
        }

        /** Replaces `{name}` placeholders; JSON braces in prompts are left untouched. */
        fun fill(template: String, vararg values: Pair<String, String>): String {
            var out = template
            for ((key, value) in values) out = out.replace("{$key}", value)
            return out
        }

        fun extractJson(text: String): JSONObject? {
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            if (start < 0 || end <= start) return null
            return try {
                JSONObject(text.substring(start, end + 1))
            } catch (_: Exception) {
                null
            }
        }

        private fun JSONArray?.toStringList(): List<String> =
            if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }
    }
}
