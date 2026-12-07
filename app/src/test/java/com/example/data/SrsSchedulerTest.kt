package com.example.data

import com.example.model.SrsQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the extracted [SrsScheduler].
 *
 * These are the guardrails that the inline arithmetic inside
 * `SpeakXRepository.reviewSrsCard` never had: before this refactor the scheduling matrix was
 * unreachable from a host-side test, so a regression in the interleaving rules would only be
 * discovered by a user noticing that "Good" suddenly scheduled a card for tomorrow.
 */
class SrsSchedulerTest {

    private val now = 1_700_000_000_000L
    private val fresh = SrsSchedule(intervalDays = 0, easeFactor = 2.5, repetitions = 0, dueEpochMs = 0L)

    // ---------------------------------------------------------------- AGAIN (lapse)

    @Test
    fun `again resets repetitions and schedules a ten minute relearn`() {
        val reviewed = SrsSchedule(intervalDays = 21, easeFactor = 2.5, repetitions = 6, dueEpochMs = 0L)

        val next = SrsScheduler.schedule(reviewed, SrsQuality.AGAIN, now)

        assertEquals("a lapse must reset the repetition streak", 0, next.repetitions)
        assertEquals("a lapse must fall back to a one day interval", 1, next.intervalDays)
        assertEquals(
            "a lapsed card should resurface in ten minutes, not tomorrow",
            now + SrsScheduler.RELEARN_DELAY_MS,
            next.dueEpochMs
        )
    }

    @Test
    fun `again lowers ease by 0_2 but never below the floor`() {
        val atFloor = SrsSchedule(intervalDays = 5, easeFactor = SrsScheduler.MIN_EASE, repetitions = 2, dueEpochMs = 0L)

        val next = SrsScheduler.schedule(atFloor, SrsQuality.AGAIN, now)

        assertEquals(SrsScheduler.MIN_EASE, next.easeFactor, 0.0001)
    }

    // ---------------------------------------------------------------- Interval ladder

    @Test
    fun `good follows the 1 3 7 day ladder for the first three reviews`() {
        var card = fresh
        val expected = listOf(1, 3, 7)

        expected.forEach { want ->
            card = SrsScheduler.schedule(card, SrsQuality.GOOD, now)
            assertEquals("good review #${card.repetitions} interval", want, card.intervalDays)
        }
    }

    @Test
    fun `good grows by the ease factor once the ladder is exhausted`() {
        // repetitions = 3 is the first review that multiplies by ease rather than using the ladder.
        val mature = SrsSchedule(intervalDays = 10, easeFactor = 2.5, repetitions = 3, dueEpochMs = 0L)

        val next = SrsScheduler.schedule(mature, SrsQuality.GOOD, now)

        // q = 4 -> ease delta = 0.1 - 1 * (0.08 + 1 * 0.02) = 0.0, so ease stays 2.5
        assertEquals(2.5, next.easeFactor, 0.0001)
        assertEquals(25, next.intervalDays)
        assertEquals(now + 25L * SrsScheduler.DAY_MS, next.dueEpochMs)
    }

    @Test
    fun `easy jumps ahead of good at every repetition count`() {
        listOf(0, 1, 2, 5).forEach { reps ->
            val card = SrsSchedule(intervalDays = 10, easeFactor = 2.5, repetitions = reps, dueEpochMs = 0L)
            val easy = SrsScheduler.schedule(card, SrsQuality.EASY, now).intervalDays
            val good = SrsScheduler.schedule(card, SrsQuality.GOOD, now).intervalDays
            assertTrue(
                "EASY ($easy) must schedule further out than GOOD ($good) at reps=$reps",
                easy > good
            )
        }
    }

    @Test
    fun `hard grows slower than good at every repetition count`() {
        listOf(1, 2, 5).forEach { reps ->
            val card = SrsSchedule(intervalDays = 10, easeFactor = 2.5, repetitions = reps, dueEpochMs = 0L)
            val hard = SrsScheduler.schedule(card, SrsQuality.HARD, now).intervalDays
            val good = SrsScheduler.schedule(card, SrsQuality.GOOD, now).intervalDays
            assertTrue("HARD ($hard) must not outrun GOOD ($good) at reps=$reps", hard <= good)
        }
    }

    // ---------------------------------------------------------------- Rule compliance

    @Test
    fun `ease factor always stays inside the firestore rules window`() {
        // Walk every quality repeatedly; the rules accept 1.3..4.0, the scheduler caps at 3.5.
        SrsQuality.entries.forEach { quality ->
            var card = fresh
            repeat(40) {
                card = SrsScheduler.schedule(card, quality, now)
                assertTrue(
                    "ease ${card.easeFactor} escaped the 1.3..3.5 band after $quality",
                    card.easeFactor in SrsScheduler.MIN_EASE..SrsScheduler.MAX_EASE
                )
            }
        }
    }

    @Test
    fun `interval and repetitions never exceed the firestore rule ceilings`() {
        var card = SrsSchedule(intervalDays = 3_600, easeFactor = 3.5, repetitions = 9_990, dueEpochMs = 0L)

        repeat(50) {
            card = SrsScheduler.schedule(card, SrsQuality.EASY, now)
        }

        assertTrue("intervalDays ${card.intervalDays} must stay <= 3650", card.intervalDays <= 3_650)
        assertTrue("repetitions ${card.repetitions} must stay <= 10000", card.repetitions <= 10_000)
    }

    @Test
    fun `interval is always at least one day for a passing grade`() {
        SrsQuality.entries.filter { it != SrsQuality.AGAIN }.forEach { quality ->
            val next = SrsScheduler.schedule(fresh, quality, now)
            assertTrue("$quality produced a zero-day interval", next.intervalDays >= 1)
        }
    }

    @Test
    fun `corrupt stored values are repaired instead of propagated`() {
        // A card written by an older build, or tampered with, could carry nonsense.
        val corrupt = SrsSchedule(intervalDays = -5, easeFactor = 99.0, repetitions = -3, dueEpochMs = 0L)

        val next = SrsScheduler.schedule(corrupt, SrsQuality.GOOD, now)

        assertTrue(next.easeFactor <= SrsScheduler.MAX_EASE)
        assertTrue(next.intervalDays >= 1)
        assertTrue(next.repetitions >= 1)
    }

    @Test
    fun `review dates advance monotonically for consecutive passing reviews`() {
        var card = fresh
        // Measure each interval against ITS OWN review instant: the first GOOD schedules
        // tomorrow, so the next review happens at now + 1 day, not at `now`.
        var reviewAt = now
        var previousInterval = 0
        repeat(12) {
            val next = SrsScheduler.schedule(card, SrsQuality.GOOD, reviewAt)
            val intervalDays = ((next.dueEpochMs - reviewAt) / SrsScheduler.DAY_MS).toInt()
            assertTrue(
                "interval shrank from $previousInterval to $intervalDays days",
                intervalDays >= previousInterval
            )
            assertTrue("next due date must be in the future", next.dueEpochMs > reviewAt)
            previousInterval = intervalDays
            reviewAt = next.dueEpochMs
            card = next
        }
    }

    @Test
    fun `hard never out-schedules good at the same state`() {
        // Regression guard for an interleaving bug found by this suite: at
        // intervalDays=10 / repetitions=1, HARD grew 1.2x to 12 days while GOOD only
        // offered its ladder rung of 3 days, so "Hard" saved a card for four times longer
        // than "Good".
        listOf(0, 1, 2, 3, 7, 15).forEach { reps ->
            listOf(0, 1, 5, 10, 30, 120).forEach { interval ->
                val card = SrsSchedule(
                    intervalDays = interval,
                    easeFactor = 2.5,
                    repetitions = reps,
                    dueEpochMs = 0L
                )
                val hard = SrsScheduler.schedule(card, SrsQuality.HARD, now)
                val good = SrsScheduler.schedule(card, SrsQuality.GOOD, now)
                assertTrue(
                    "HARD=${hard.intervalDays}d outran GOOD=${good.intervalDays}d " +
                        "at reps=$reps interval=$interval",
                    hard.intervalDays <= good.intervalDays
                )
            }
        }
    }

    // ---------------------------------------------------------------- Due predicate

    @Test
    fun `isDue is true at the exact due instant and after`() {
        assertTrue(SrsScheduler.isDue(SrsSchedule(dueEpochMs = now), now))
        assertTrue(SrsScheduler.isDue(SrsSchedule(dueEpochMs = now - 1), now))
    }

    @Test
    fun `isDue is false one millisecond before due`() {
        assertFalse(SrsScheduler.isDue(SrsSchedule(dueEpochMs = now + 1), now))
    }
}
