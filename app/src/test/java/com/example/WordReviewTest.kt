package com.example

import com.example.data.ReviewSchedule
import com.example.data.WordReview
import org.junit.Assert.*
import org.junit.Test

class WordReviewTest {
    @Test fun intervalsGrowAndCap() {
        var review = WordReview()
        val day = 86_400_000L
        for (days in listOf(1, 3, 7, 14, 30, 30)) {
            review = ReviewSchedule.rate(review, true, 1000L)
            assertEquals(1000L + days * day, review.dueAt)
        }
    }
    @Test fun missedWordReturnsSoon() {
        val review = ReviewSchedule.rate(WordReview(123, 4), false, 1000)
        assertEquals(0, review.streak)
        assertFalse(ReviewSchedule.isDue(review, 600999))
        assertTrue(ReviewSchedule.isDue(review, 601000))
    }
    @Test fun sm2GrowsIntervalsAndTracksLapsesAndEaseFloor() {
        val day = ReviewSchedule.DAY_MS
        val r1 = ReviewSchedule.rateSm2(WordReview(), quality = 5, now = 0L)
        assertEquals(1, r1.repetitions)
        assertEquals(1, r1.intervalDays)
        assertEquals(day, r1.dueAt)
        val r2 = ReviewSchedule.rateSm2(r1, quality = 4, now = r1.dueAt)
        assertEquals(2, r2.repetitions)
        assertEquals(6, r2.intervalDays)
        val r3 = ReviewSchedule.rateSm2(r2, quality = 5, now = r2.dueAt)
        assertTrue(r3.intervalDays > 12)
        val failed = ReviewSchedule.rateSm2(r3, quality = 1, now = r3.dueAt)
        assertEquals(0, failed.repetitions)
        assertEquals(1, failed.lapses)
        var floored = failed
        repeat(10) { floored = ReviewSchedule.rateSm2(floored, quality = 0, now = 0L) }
        assertTrue(floored.easeFactor >= 1.3)
        val due = ReviewSchedule.dueKeys(
            mapOf("a" to WordReview(dueAt = 500), "b" to WordReview(dueAt = 100), "c" to WordReview(dueAt = 9000)),
            now = 1000
        )
        assertEquals(listOf("b", "a"), due)
    }
}
