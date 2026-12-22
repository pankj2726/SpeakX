package com.example.data

/** Local review scheduling. Intervals are intentionally simple and can be calibrated later. */
data class WordReview(val dueAt: Long = 0, val streak: Int = 0)

object ReviewSchedule {
    private const val DAY = 86_400_000L
    fun rate(previous: WordReview, remembered: Boolean, now: Long): WordReview {
        val streak = if (remembered) (previous.streak + 1).coerceAtMost(5) else 0
        val delay = if (remembered) listOf(0L, 1L, 3L, 7L, 14L, 30L)[streak] * DAY else 600_000L
        return WordReview(now + delay, streak)
    }
    fun isDue(review: WordReview, now: Long) = review.dueAt <= now
}
