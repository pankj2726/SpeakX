package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RemoteQuizBatch(
    val quizSessionId: String?,
    val quizId: String,
    val freshCount: Int,
    val signedIn: Boolean,
    val questions: List<DsQuestion>
)

/**
 * HTTPS client for the live Supabase `speakx-questionbank` Edge Function.
 * Always optional / graceful offline-first: callers fall back to `QuizEngine` + `ContentPack`
 * when unreachable or when the returned question list is empty.
 */
object QuestionBankClient {
    private fun endpoint(path: String): String =
        SupabaseClient.edgeUrl("speakx-questionbank", path)

    suspend fun checkHealth(): SupabaseServiceStatus =
        SupabaseClient.checkServiceHealth("speakx-questionbank")

    suspend fun fetchStudyCurriculum(
        chapterId: String? = null,
        lessonId: String? = null
    ): Result<SupabaseStudyCurriculum> =
        SupabaseClient.fetchStudyCurriculum(chapterId = chapterId, lessonId = lessonId)

    suspend fun currentFirebaseTokenOrNull(): String? = try {
        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token?.takeIf { it.isNotBlank() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun fetchFreshQuestions(
        quizId: String,
        limit: Int = 9,
        chapterId: String? = null,
        lessonId: String? = null,
        types: Set<String> = emptySet(),
        excludeIds: Set<String> = emptySet(),
        firebaseIdToken: String? = null
    ): Result<RemoteQuizBatch> = withContext(Dispatchers.IO) {
        runCatching {
            val token = firebaseIdToken ?: currentFirebaseTokenOrNull()
            val payload = JSONObject().apply {
                put("action", "quiz_next")
                put("quizId", quizId)
                put("limit", limit.coerceIn(1, 50))
                if (!chapterId.isNullOrBlank()) put("chapterId", chapterId)
                if (!lessonId.isNullOrBlank()) put("lessonId", lessonId)
                if (types.isNotEmpty()) put("types", JSONArray(types.toList()))
                if (excludeIds.isNotEmpty()) put("excludeIds", JSONArray(excludeIds.take(200)))
            }
            val raw = postJson(endpoint("/quiz/next"), payload.toString(), token)
            parseQuizNextResponse(raw)
        }
    }

    suspend fun submitQuizResults(
        quizSessionId: String?,
        quizId: String,
        results: Map<String, Boolean>,
        firebaseIdToken: String? = null,
        chapterId: String? = null,
        lessonId: String? = null
    ): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val token = firebaseIdToken ?: currentFirebaseTokenOrNull()
            require(!token.isNullOrBlank()) { "Auth token required" }
            val arr = JSONArray()
            results.entries.take(50).forEach { (qid, ok) ->
                arr.put(JSONObject().put("questionId", qid).put("correct", ok))
            }
            val payload = JSONObject().apply {
                put("action", "quiz_submit")
                put("quizId", quizId)
                if (!quizSessionId.isNullOrBlank()) put("quizSessionId", quizSessionId)
                if (!chapterId.isNullOrBlank()) put("chapterId", chapterId)
                if (!lessonId.isNullOrBlank()) put("lessonId", lessonId)
                put("results", arr)
            }
            val raw = postJson(endpoint("/quiz/submit"), payload.toString(), token)
            val o = JSONObject(raw)
            o.optString("quizSessionId").takeIf { it.isNotBlank() && it != "null" }
        }
    }

    /** Pure-Kotlin parser (unit-testable). */
    fun parseQuizNextResponse(raw: String): RemoteQuizBatch {
        val o = JSONObject(raw)
        val sessionId = o.optString("quizSessionId").takeIf { it.isNotBlank() && it != "null" }
        val quizId = o.optString("quizId", "quiz-lab-9type")
        val freshCount = o.optInt("freshCount", 0)
        val signedIn = o.optBoolean("signedIn", false)
        val arr = o.optJSONArray("questions") ?: JSONArray()
        val questions = (0 until arr.length()).mapNotNull { i ->
            val q = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = q.optString("id").trim()
            val type = q.optString("type").trim()
            if (id.isEmpty() || type.isEmpty()) return@mapNotNull null
            val pairsArr = q.optJSONArray("pairs")
            val pairs = if (pairsArr != null) {
                (0 until pairsArr.length()).mapNotNull { p ->
                    val pair = pairsArr.optJSONArray(p) ?: return@mapNotNull null
                    if (pair.length() < 2) null else pair.optString(0) to pair.optString(1)
                }
            } else emptyList()
            DsQuestion(
                id = id,
                lessonId = q.optString("lessonId"),
                type = type,
                prompt = q.optString("prompt"),
                options = q.optJSONArray("options").toStringList(),
                correctAnswer = q.optString("correctAnswer"),
                tokens = q.optJSONArray("tokens").toStringList(),
                pairs = pairs,
                spokenText = q.optString("spokenText"),
                explanationEn = q.optString("explanationEn"),
                explanationHi = q.optString("explanationHi"),
                difficulty = q.optString("difficulty", "A1"),
                reviewStatus = "approved",
                batchId = q.optString("batchId"),
                chapterId = q.optString("chapterId"),
                quizId = q.optString("quizId")
            )
        }
        return RemoteQuizBatch(
            quizSessionId = sessionId,
            quizId = quizId,
            freshCount = freshCount,
            signedIn = signedIn,
            questions = questions
        )
    }

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

    private suspend fun postJson(urlString: String, body: String, firebaseIdToken: String?): String =
        SupabaseClient.postJson(urlString = urlString, body = body, bearerToken = firebaseIdToken)
}
