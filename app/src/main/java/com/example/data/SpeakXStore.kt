package com.example.data

import android.content.Context

/**
 * Centralized SharedPreferences facade for Sprint 3 learning state (DEC-021: no Room/KSP).
 * Isolates daily task completion, game high scores, and missed question IDs so sign-out
 * can wipe personal learning state without touching read-only content/v1/ caches.
 */
class SpeakXStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun completedTaskIds(dateKey: String): Set<String> =
        prefs.getStringSet("$KEY_TASKS_PREFIX$dateKey", emptySet()).orEmpty().toSet()

    fun toggleTaskCompleted(dateKey: String, taskId: String): Set<String> {
        val current = completedTaskIds(dateKey).toMutableSet()
        if (!current.add(taskId)) current.remove(taskId)
        prefs.edit().putStringSet("$KEY_TASKS_PREFIX$dateKey", current).apply()
        return current
    }

    fun gameHighScore(gameId: String): Int =
        prefs.getInt("$KEY_HIGH_SCORE_PREFIX$gameId", 0)

    fun recordGameScore(gameId: String, score: Int): Int {
        val best = maxOf(gameHighScore(gameId), score)
        prefs.edit().putInt("$KEY_HIGH_SCORE_PREFIX$gameId", best).apply()
        return best
    }

    fun missedQuestionIds(): Set<String> =
        prefs.getStringSet(KEY_MISSED_QUESTIONS, emptySet()).orEmpty().toSet()

    fun markQuestionMissed(questionId: String) {
        val next = (missedQuestionIds() + questionId).toList().takeLast(MAX_MISSED_MEMORY).toSet()
        prefs.edit().putStringSet(KEY_MISSED_QUESTIONS, next).apply()
    }

    fun clearMissedQuestion(questionId: String) {
        val next = missedQuestionIds() - questionId
        prefs.edit().putStringSet(KEY_MISSED_QUESTIONS, next).apply()
    }

    fun hiddenLibraryIds(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN_LIBRARY, emptySet()).orEmpty().toSet()

    fun hideLibraryId(id: String): Set<String> {
        val next = hiddenLibraryIds() + id
        prefs.edit().putStringSet(KEY_HIDDEN_LIBRARY, next).apply()
        return next
    }

    /** Full 64-portrait Avatar Studio selection (1..64) stored locally so Firestore 1..16 rules always pass. */
    fun studioAvatarId(uid: String): Int? {
        val key = "$KEY_AVATAR_ID_PREFIX$uid"
        return if (prefs.contains(key)) prefs.getInt(key, 1).coerceIn(1, AvatarCount) else null
    }

    fun studioAvatarTint(uid: String): Int? {
        val key = "$KEY_AVATAR_TINT_PREFIX$uid"
        return if (prefs.contains(key)) prefs.getInt(key, 0).coerceIn(0, 7) else null
    }

    fun saveStudioAvatar(uid: String, avatarId: Int, tintIndex: Int) {
        prefs.edit()
            .putInt("$KEY_AVATAR_ID_PREFIX$uid", avatarId.coerceIn(1, AvatarCount))
            .putInt("$KEY_AVATAR_TINT_PREFIX$uid", tintIndex.coerceIn(0, 7))
            .apply()
    }

    /** Clears all personal learning state while leaving content/v1/ pack caches intact. */
    fun clearPersonalData() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "speakx_learning_store_v1"
        private const val KEY_TASKS_PREFIX = "tasks_done_"
        private const val KEY_HIGH_SCORE_PREFIX = "best_score_"
        private const val KEY_MISSED_QUESTIONS = "missed_question_ids"
        private const val KEY_HIDDEN_LIBRARY = "hidden_library_ids"
        private const val KEY_AVATAR_ID_PREFIX = "studio_avatar_id_"
        private const val KEY_AVATAR_TINT_PREFIX = "studio_avatar_tint_"
        private const val MAX_MISSED_MEMORY = 100
    }
}
