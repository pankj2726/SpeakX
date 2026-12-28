package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "VoiceSessionRepo"

/**
 * Completed Gemini Live voice session document stored at `/users/{uid}/voice_sessions/{sessionId}`.
 * Matches the strict Firestore security rules for owner-only reads and validated writes.
 */
data class VoiceSession(
    val userId: String = "",
    val tutorVoice: String = "",
    val accentLabel: String = "",
    val topic: String = "",
    val languageMode: String = "",
    val durationSeconds: Int = 0,
    val fluencyScore: Int = 0,
    val grammarScore: Int = 0,
    val pronunciationScore: Int = 0,
    val summaryFeedback: String = "",
    val transcriptLines: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class VoiceSessionScore(
    val fluencyScore: Int,
    val grammarScore: Int,
    val pronunciationScore: Int,
    val summaryFeedback: String
)

/**
 * Saves live voice transcripts and coaching scores under the signed-in user's
 * `/users/{uid}/voice_sessions` subcollection using the configured named Firestore database.
 */
class VoiceSessionRepository(context: Context) {

    private val primaryDbId: String by lazy {
        context.getString(R.string.firestore_database_id).trim()
    }
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(primaryDbId)
    }

    suspend fun saveSession(session: VoiceSession): Result<String> {
        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (currentUid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google to save voice sessions."))
        }
        val payload = toCreatePayload(session, currentUid)
        return try {
            val ref = db.collection("users")
                .document(currentUid)
                .collection("voice_sessions")
                .add(payload)
                .await()
            Log.i(TAG, "Saved voice session ${ref.id}")
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Voice session save failed: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    companion object {
        const val MAX_TRANSCRIPT_LINES = 100
        const val MAX_LINE_LENGTH = 500
        const val MAX_FEEDBACK_LENGTH = 1000

        /** Formats transcript turns into capped `"User: ..."` / `"Tutor: ..."` lines. */
        fun formatTranscriptLines(turns: List<TranscriptTurn>): List<String> =
            turns.mapNotNull { turn ->
                val text = turn.text.trim()
                if (text.isEmpty()) return@mapNotNull null
                val prefix = if (turn.speaker.equals("USER", true) || turn.speaker.equals("CANDIDATE", true)) {
                    "User"
                } else {
                    "Tutor"
                }
                "$prefix: $text".take(MAX_LINE_LENGTH)
            }.takeLast(MAX_TRANSCRIPT_LINES)

        /** Pure-Kotlin payload builder matching `firestore.rules` exactly. */
        fun toCreatePayload(session: VoiceSession, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "tutorVoice" to session.tutorVoice.trim().ifBlank { "Kore" }.take(80),
            "accentLabel" to session.accentLabel.trim().take(60),
            "topic" to session.topic.trim().take(120),
            "languageMode" to session.languageMode.trim().take(40),
            "durationSeconds" to session.durationSeconds.coerceIn(0, 86_400),
            "fluencyScore" to session.fluencyScore.coerceIn(0, 100),
            "grammarScore" to session.grammarScore.coerceIn(0, 100),
            "pronunciationScore" to session.pronunciationScore.coerceIn(0, 100),
            "summaryFeedback" to session.summaryFeedback.trim().take(MAX_FEEDBACK_LENGTH),
            "transcriptLines" to session.transcriptLines
                .map { it.trim().take(MAX_LINE_LENGTH) }
                .filter { it.isNotEmpty() }
                .takeLast(MAX_TRANSCRIPT_LINES),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
