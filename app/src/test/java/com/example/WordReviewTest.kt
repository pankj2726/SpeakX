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
}
