package com.example.data

import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SpeakXCoach"
private const val FUNCTIONS_REGION = "asia-south1"
private const val CALL_TIMEOUT_MS = 30_000L
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * AI coaching with three tiers, tried in order, so every screen always gets an answer:
 *  1. the SpeakX Cloud Functions backend (`backend/functions`, signed-in users),
 *  2. Gemini through Firebase AI Logic with App Check (`gemini-4-hydrogen` -> `gemini-3.5-flash-lite`),
 *  3. seeded content from the bundled catalog.
 */
class CoachBackend(
    private val cloud: Boolean,
    private val aiAvailable: Boolean = cloud
) {

    private val functions: FirebaseFunctions by lazy { FirebaseFunctions.getInstance(FUNCTIONS_REGION) }

    private fun createJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        createJsonModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createJsonModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    /** Set once a call shows the backend is not deployed, so later calls skip straight to tier 2. */
    @Volatile
    private var backendMissing = false

    // ---- Tier 1: Cloud Functions ------------------------------------------------------------

    private suspend fun callBackend(name: String, data: Map<String, Any?>): JSONObject? {
        if (!cloud || backendMissing) return null
        return try {
            val isCatalogRead = name == "getContentFn" || (name == "getDailyChallengeFn" && data["fresh"] != true)
            val result = withTimeout(if (isCatalogRead) 4500L else CALL_TIMEOUT_MS) {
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

    // ---- Tier 2: Gemini via Firebase AI Logic ------------------------------------------------

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJson(model: GenerativeModel, prompt: String, audioWav: ByteArray?): String {
        val request = content {
            text(prompt)
            if (audioWav != null) inlineData(audioWav, "audio/wav")
        }
        val buffer = StringBuilder()
        model.generateContentStream(request).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        return buffer.toString()
    }

    private suspend fun askGemini(prompt: String, audioWav: ByteArray? = null): JSONObject? {
        if (!aiAvailable) return null
        val text = try {
            withTimeout(PRIMARY_TIMEOUT_MS) { streamJson(primaryModel, prompt, audioWav) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$PRIMARY_MODEL_NAME timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            runFallbackJson(prompt, audioWav)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Gemini $PRIMARY_MODEL_NAME failed (non-transient): ${e.localizedMessage}", e)
                return null
            }
            Log.w(TAG, "Gemini $PRIMARY_MODEL_NAME transient error; falling back", e)
            runFallbackJson(prompt, audioWav)
        } ?: return null
        return extractJson(text)
    }

    private suspend fun runFallbackJson(prompt: String, audioWav: ByteArray?): String? = try {
        withTimeout(FALLBACK_TIMEOUT_MS) { streamJson(fallbackModel, prompt, audioWav) }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Fallback model $FALLBACK_MODEL_NAME timed out", e)
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Gemini $FALLBACK_MODEL_NAME failed: ${e.localizedMessage}", e)
        null
    }

    // ---- Features ---------------------------------------------------------------------------

    suspend fun remoteCatalog(): JSONObject? = callBackend("getContentFn", emptyMap())

    suspend fun dailyChallenge(catalog: Catalog, level: String, dateKey: String, fresh: Boolean): List<ChallengeQuestion> {
        val seeded = ProgressEngine.seededChallenge(catalog.challenges[level] ?: catalog.challenges["A1"].orEmpty(), level, dateKey)

        callBackend("getDailyChallengeFn", mapOf("level" to level, "fresh" to fresh))
            ?.let { CatalogParser.parseQuestions(it.optJSONArray("questions")) }
            ?.takeIf { it.size >= 5 }
            ?.let { return it.take(5) }

        if (fresh) {
            val prompt = fill(
                catalog.prompts["dailyChallenge"].orEmpty(),
                "count" to "5",
                "level" to level,
                "avoid" to seeded.joinToString(" | ") { it.options[it.answer] }
            )
            if (prompt.isNotBlank()) {
                askGemini(prompt)
                    ?.let { CatalogParser.parseQuestions(it.optJSONArray("questions")) }
                    ?.filter { it.options.toSet().size == 3 }
                    ?.takeIf { it.size >= 5 }
                    ?.let { return it.take(5) }
            }
        }
        return seeded
    }

    suspend fun analyzePronunciation(catalog: Catalog, word: PracticeWord, wav: ByteArray): PronunciationResult {
        val seeded = PronunciationResult(word.word, 0, "", word.noteEn, word.noteHi, "seed")

        callBackend(
            "analyzePronunciationFn",
            mapOf(
                "word" to word.word,
                "mimeType" to "audio/wav",
                "audioBase64" to Base64.encodeToString(wav, Base64.NO_WRAP)
            )
        )?.takeIf { it.optString("source") == "gemini" }?.let { return parsePronunciation(it, word) }

        val prompt = fill(catalog.prompts["pronunciation"].orEmpty(), "word" to word.word, "ipa" to word.ipa)
        if (prompt.isNotBlank()) {
            askGemini(prompt, wav)?.takeIf { it.opt("matchPercent") is Number }?.let { return parsePronunciation(it, word) }
        }
        return seeded
    }

    suspend fun roleplayFeedback(catalog: Catalog, turns: List<TranscriptTurn>): RoleplayFeedback {
        val seeded = seededRoleplayFeedback(turns)
        if (turns.none { it.speaker == "CANDIDATE" }) return seeded

        callBackend(
            "roleplayFeedbackFn",
            mapOf("transcript" to turns.map { mapOf("speaker" to it.speaker, "text" to it.text) })
        )?.takeIf { it.optString("source") == "gemini" }?.let { return parseFeedback(it, seeded) }

        val transcript = turns.joinToString("\n") { "${it.speaker}: ${it.text}" }.take(12_000)
        val prompt = fill(catalog.prompts["roleplayFeedback"].orEmpty(), "transcript" to transcript)
        if (prompt.isNotBlank()) {
            askGemini(prompt)?.let { return parseFeedback(it, seeded) }
        }
        return seeded
    }

    /** Asks the backend to delete the Firestore document and the auth user. */
    suspend fun deleteAccount(): Boolean =
        callBackend("deleteMyAccountFn", emptyMap())?.optBoolean("deleted") == true

    // ---- Parsing & seeds --------------------------------------------------------------------

    private fun parsePronunciation(o: JSONObject, word: PracticeWord) = PronunciationResult(
        word = word.word,
        matchPercent = o.optInt("matchPercent", 0).coerceIn(0, 100),
        heardAs = o.optString("heardAs").ifBlank { word.word }.take(60),
        noteEn = o.optString("noteEn").ifBlank { word.noteEn }.take(300),
        noteHi = o.optString("noteHi").ifBlank { word.noteHi }.take(300),
        source = "gemini"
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
