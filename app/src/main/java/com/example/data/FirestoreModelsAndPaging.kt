package com.example.data

import com.example.model.FeedbackReport
import com.example.model.LiveChatTurn
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

object FirestoreLimits {
    const val WRITE_BATCH_LIMIT = 400
    const val EXPORT_DELETE_PAGE_SIZE = 500
    const val SAVED_WORDS_PAGE_SIZE = 15
    const val SESSIONS_PAGE_SIZE = 15
    const val FEEDBACK_PAGE_SIZE = 15
    const val SRS_DUE_LIMIT = 30
    const val SRS_DECK_PAGE_SIZE = 20
    const val PROGRESS_LIMIT = 100
    const val CHAPTER_PROGRESS_LIMIT = 30
    const val MAX_SAVED_TURNS_PER_SESSION = 40
}

/**
 * Cursor-based page returned by paginated Firestore queries.
 */
data class FirestorePage<T>(
    val items: List<T> = emptyList(),
    val lastSnapshot: DocumentSnapshot? = null,
    val hasMore: Boolean = false
)

data class SrsCardUpsertSpec(
    val cardId: String,
    val prompt: String,
    val answer: String,
    val explanation: String,
    val sourceType: String,
    val dueNow: Boolean = true
) {
    fun safeCardId(): String = cardId.lowercase()
        .replace(Regex("[^a-z0-9_\\-]"), "_")
        .trim('_')
        .ifBlank { "srs_${System.currentTimeMillis()}" }
        .take(100)
}

data class SkillUpdateSpec(
    val register: String,
    val skill: String,
    val score: Int
) {
    fun skillDocId(): String =
        "${register}_${skill}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
}

data class SessionWriteSpec(
    val sessionType: String,
    val title: String,
    val register: String,
    val durationSeconds: Int,
    val rollingSummary: String,
    val turns: List<LiveChatTurn> = emptyList(),
    val storeTranscripts: Boolean = false,
    val xpEarned: Int = 0,
    val feedback: FeedbackReport? = null,
    val isMinor: Boolean = false
)

internal object FirestorePayloadMapper {

    fun xpProgressFields(
        nextProfile: com.example.model.UserProfile,
        newWeakAreas: List<String>? = null,
        extraFields: Map<String, Any> = emptyMap()
    ): Map<String, Any> {
        val updates = mutableMapOf<String, Any>(
            "totalXp" to nextProfile.totalXp.coerceIn(0, 10_000_000),
            "streakDays" to nextProfile.streakDays.coerceIn(0, 10_000),
            "lastActiveDate" to nextProfile.lastActiveDate,
            "dailyXpDateKey" to nextProfile.dailyXpDateKey,
            "dailyXpEarned" to nextProfile.dailyXpEarned.coerceIn(0, 300),
            "streakFreezeWeekKey" to nextProfile.streakFreezeWeekKey,
            "sessionsAtCurrentLevel" to nextProfile.sessionsAtCurrentLevel.coerceIn(0, 10_000),
            "cefrLevel" to nextProfile.cefrLevel,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!newWeakAreas.isNullOrEmpty()) {
            updates["weakAreas"] = newWeakAreas.take(10)
        }
        updates.putAll(extraFields)
        return updates
    }

    fun consentLogPayload(
        uid: String,
        consentVersion: String,
        coreAccepted: Boolean,
        isMinor: Boolean,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        uiLanguage: String,
        action: String
    ): Map<String, Any> {
        val safeLang = if (uiLanguage.equals("hi", ignoreCase = true)) "hi" else "en"
        val safeAction = if (action in listOf("ONBOARDING", "PRIVACY_UPDATE")) action else "PRIVACY_UPDATE"
        return mapOf(
            "userId" to uid,
            "consentVersion" to consentVersion.trim().ifBlank { "v1.0" }.take(24),
            "coreAccepted" to coreAccepted,
            "isMinor" to isMinor,
            "storeTranscripts" to (storeTranscripts && !isMinor),
            "analyticsOptIn" to (analyticsOptIn && !isMinor),
            "ageConfirmed" to ageConfirmed,
            "uiLanguage" to safeLang,
            "action" to safeAction,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    fun sessionPayload(uid: String, spec: SessionWriteSpec): Map<String, Any> {
        val overallScore = spec.feedback?.let {
            ((it.fluencyScore + it.grammarScore + it.intelligibilityScore + it.registerScore) / 4).coerceIn(0, 100)
        } ?: 80
        return mapOf(
            "userId" to uid,
            "sessionType" to spec.sessionType,
            "title" to spec.title.ifBlank { "Practice Session" }.take(120),
            "register" to spec.register.take(50),
            "durationSeconds" to spec.durationSeconds.coerceIn(0, 86400),
            "rollingSummary" to spec.rollingSummary.take(4000),
            "turnCount" to spec.turns.size.coerceIn(0, 2000),
            "xpEarned" to spec.xpEarned.coerceIn(0, 10000),
            "overallScore" to overallScore,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun feedbackPayload(
        uid: String,
        sessionId: String,
        title: String,
        feedback: FeedbackReport
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "sessionId" to sessionId,
        "sessionTitle" to title.ifBlank { "Voice Session" }.take(120),
        "fluencyScore" to feedback.fluencyScore.coerceIn(0, 100),
        "grammarScore" to feedback.grammarScore.coerceIn(0, 100),
        "intelligibilityScore" to feedback.intelligibilityScore.coerceIn(0, 100),
        "registerScore" to feedback.registerScore.coerceIn(0, 100),
        "summary" to feedback.summary.ifBlank { "Solid session completed." }.take(2000),
        "priorityFixes" to feedback.priorityFixes.take(5),
        "strengths" to feedback.strengths.take(5),
        "createdAt" to FieldValue.serverTimestamp()
    )

    fun srsCreatePayload(uid: String, spec: SrsCardUpsertSpec, nowMs: Long): Map<String, Any> {
        val validSource = if (spec.sourceType in listOf("LESSON", "WORDBOOK", "MISTAKE", "STORY")) {
            spec.sourceType
        } else {
            "LESSON"
        }
        val dueMs = if (spec.dueNow) nowMs else nowMs + SrsScheduler.DAY_MS
        val safePrompt = spec.prompt.trim().ifBlank { "Practice expression" }.take(500)
        val safeAnswer = spec.answer.trim().ifBlank { safePrompt }.take(500)
        return mapOf(
            "userId" to uid,
            "prompt" to safePrompt,
            "answer" to safeAnswer,
            "explanation" to spec.explanation.trim().take(1000),
            "sourceType" to validSource,
            "intervalDays" to 1,
            "easeFactor" to SrsSchedule.DEFAULT_EASE,
            "repetitions" to 0,
            "dueEpochMs" to dueMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun srsUpdatePayload(spec: SrsCardUpsertSpec, nowMs: Long): Map<String, Any> {
        val dueMs = if (spec.dueNow) nowMs else nowMs + SrsScheduler.DAY_MS
        val safePrompt = spec.prompt.trim().ifBlank { "Practice expression" }.take(500)
        val safeAnswer = spec.answer.trim().ifBlank { safePrompt }.take(500)
        return mapOf(
            "prompt" to safePrompt,
            "answer" to safeAnswer,
            "explanation" to spec.explanation.trim().take(1000),
            "dueEpochMs" to dueMs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
