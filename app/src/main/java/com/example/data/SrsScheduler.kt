package com.example.data

import com.example.model.SrsQuality

/**
 * Immutable scheduling snapshot for a single spaced-repetition card.
 *
 * Deliberately free of Firestore/Android types so the arithmetic can be unit-tested
 * on the JVM and reused by both the repository (persistence) and the ViewModel (previews).
 */
data class SrsSchedule(
    val intervalDays: Int = 0,
    val easeFactor: Double = DEFAULT_EASE,
    val repetitions: Int = 0,
    val dueEpochMs: Long = 0L
) {
    companion object {
        const val DEFAULT_EASE = 2.5
    }
}

/**
 * Pure SM-2 style scheduler.
 *
 * Extracted from `SpeakXRepository.reviewSrsCard`, which previously mixed persistence,
 * clock access and scheduling arithmetic in one 90-line suspend function. The extraction
 * gives us three properties the original lacked:
 *
 *  1. **Determinism** — `nowMs` is injected instead of read from `System.currentTimeMillis()`.
 *  2. **Bound safety** — every output field is clamped to the ranges enforced by
 *     `firestore.rules` (`isValidSrsCard`), so a schedule can never produce a write
 *     that the security rules reject.
 *  3. **Testability** — no instrumentation required.
 */
object SrsScheduler {

    const val MIN_EASE = 1.3
    const val MAX_EASE = 3.5 // rules allow up to 4.0; we stay conservative
    const val MIN_INTERVAL_DAYS = 1
    const val MAX_INTERVAL_DAYS = 3_650 // matches firestore.rules
    const val MAX_REPETITIONS = 10_000 // matches firestore.rules
    const val DAY_MS = 86_400_000L
    const val RELEARN_DELAY_MS = 600_000L // 10 minutes

    /**
     * Applies [quality] to [current] and returns the next schedule.
     *
     * `AGAIN` resets repetitions and schedules a short same-day re-drill; every other
     * grade advances the interval using the classic ease adjustment
     * `ease + (0.1 - (5-q) * (0.08 + (5-q) * 0.02))`.
     */
    fun schedule(
        current: SrsSchedule,
        quality: SrsQuality,
        nowMs: Long
    ): SrsSchedule {
        val safeEase = current.easeFactor.coerceIn(MIN_EASE, MAX_EASE)
        val safeReps = current.repetitions.coerceIn(0, MAX_REPETITIONS)
        val safeInterval = current.intervalDays.coerceIn(0, MAX_INTERVAL_DAYS)
        val q = quality.qualityValue.coerceIn(1, 5)

        if (quality == SrsQuality.AGAIN) {
            return SrsSchedule(
                intervalDays = MIN_INTERVAL_DAYS,
                easeFactor = (safeEase - 0.2).coerceAtLeast(MIN_EASE),
                repetitions = 0,
                dueEpochMs = nowMs + RELEARN_DELAY_MS
            )
        }

        val nextEase = (safeEase + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
            .coerceIn(MIN_EASE, MAX_EASE)

        // `GOOD` is the reference cadence; `HARD` must never out-schedule it.
        val goodInterval = when (safeReps) {
            0 -> 1
            1 -> 3
            2 -> 7
            else -> (safeInterval * nextEase).toInt().coerceAtLeast(safeInterval + 1)
        }.coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)

        val nextInterval = when (quality) {
            SrsQuality.HARD -> {
                // Fixed 1.2x growth could exceed GOOD's ladder step (e.g. 10 -> 12 days while
                // GOOD only offered 3). Clamping to GOOD's interval restores the intended
                // Again < Hard <= Good < Easy ordering of the scheduling matrix.
                val hardRaw =
                    if (safeReps == 0) 1 else (safeInterval * 1.2).toInt().coerceAtLeast(1)
                hardRaw.coerceAtMost(goodInterval)
            }

            SrsQuality.GOOD -> goodInterval

            SrsQuality.EASY -> when (safeReps) {
                0 -> 4
                1 -> 7
                else -> (safeInterval * nextEase * 1.3).toInt().coerceAtLeast(goodInterval + 2)
            }

            // Handled by the early return above; kept exhaustive for the compiler.
            SrsQuality.AGAIN -> MIN_INTERVAL_DAYS
        }.coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)

        return SrsSchedule(
            intervalDays = nextInterval,
            easeFactor = nextEase,
            repetitions = (safeReps + 1).coerceAtMost(MAX_REPETITIONS),
            dueEpochMs = nowMs + nextInterval.toLong() * DAY_MS
        )
    }

    /** A card is reviewable when its due timestamp has passed or is exactly now. */
    fun isDue(card: SrsSchedule, nowMs: Long): Boolean = card.dueEpochMs <= nowMs
}
