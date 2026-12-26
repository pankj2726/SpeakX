package com.example.data

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin spaced-repetition review state (Sprint 3 SM-2 upgrade).
 * Default arguments preserve backward compatibility with v1 serialized records and `WordReviewTest`.
 */
data class WordReview(
    val dueAt: Long = 0,
    val streak: Int = 0,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val itemType: String = "WORD"
)

object ReviewSchedule {
    const val DAY_MS = 86_400_000L
    const val RETRY_SOON_MS = 600_000L
    private const val MIN_EASE = 1.3

    /** Simple binary rating preserved for existing callers & v1 interval expectations. */
    fun rate(previous: WordReview, remembered: Boolean, now: Long): WordReview {
        val streak = if (remembered) (previous.streak + 1).coerceAtMost(5) else 0
        val days = if (remembered) listOf(0, 1, 3, 7, 14, 30)[streak] else 0
        val delay = if (remembered) days * DAY_MS else RETRY_SOON_MS
        return previous.copy(
            dueAt = now + delay,
            streak = streak,
            intervalDays = days,
            repetitions = if (remembered) previous.repetitions + 1 else 0,
            lapses = if (remembered) previous.lapses else previous.lapses + 1
        )
    }

    /**
     * Full SM-2 algorithm (`quality`: 0 = blackout, 3 = hard pass, 4 = good, 5 = effortless).
     * Pure function suitable for saved words and missed quiz questions alike.
     */
    fun rateSm2(previous: WordReview, quality: Int, now: Long): WordReview {
        val q = quality.coerceIn(0, 5)
        if (q < 3) {
            return previous.copy(
                dueAt = now + RETRY_SOON_MS,
                streak = 0,
                repetitions = 0,
                intervalDays = 0,
                lapses = previous.lapses + 1,
                easeFactor = max(MIN_EASE, previous.easeFactor - 0.2)
            )
        }
        val reps = previous.repetitions + 1
        val nextInterval = when (reps) {
            1 -> 1
            2 -> 6
            else -> max(1, (previous.intervalDays * previous.easeFactor).roundToInt())
        }
        val delta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val nextEase = max(MIN_EASE, previous.easeFactor + delta)
        return previous.copy(
            dueAt = now + nextInterval * DAY_MS,
            streak = (previous.streak + 1).coerceAtMost(50),
            easeFactor = ((nextEase * 100.0).roundToInt()) / 100.0,
            intervalDays = nextInterval,
            repetitions = reps
        )
    }

    fun isDue(review: WordReview, now: Long): Boolean = review.dueAt <= now

    fun dueKeys(reviews: Map<String, WordReview>, now: Long): List<String> =
        reviews.filterValues { isDue(it, now) }
            .entries
            .sortedBy { it.value.dueAt }
            .map { it.key }
}
