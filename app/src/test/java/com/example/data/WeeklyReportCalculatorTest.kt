package com.example.data

import com.example.model.FeedbackReport
import com.example.model.TutorSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyReportCalculatorTest {

    @Test
    fun emptySessions_returnsZeroMinutesAndNoFabricatedScores() {
        val summary = WeeklyReportCalculator.compute(emptyList(), emptyList(), nowEpochMs = 1_750_000_000_000L)
        assertEquals(0, summary.totalMinutes)
        assertEquals(0, summary.sessionsCompleted)
        assertNull(summary.avgIntelligibility)
        assertNull(summary.intelligibilityTrendDelta)
        assertTrue(summary.strengths.isEmpty())
    }

    @Test
    fun populatedSessions_computesMinutesAvgIntelligibilityAndRealDelta() {
        val s1 = TutorSession(id = "s1", durationSeconds = 300, register = "CASUAL")
        val s2 = TutorSession(id = "s2", durationSeconds = 600, register = "BUSINESS")
        val f1 = FeedbackReport(
            id = "f1",
            sessionId = "s1",
            intelligibilityScore = 72,
            strengths = listOf("Warm opening tone"),
            priorityFixes = listOf("Keep past tense verbs consistent")
        )
        val f2 = FeedbackReport(
            id = "f2",
            sessionId = "s2",
            intelligibilityScore = 84,
            strengths = listOf("Crisp stakeholder phrasing"),
            priorityFixes = listOf("Pause briefly before transitions")
        )

        val summary = WeeklyReportCalculator.compute(listOf(s1, s2), listOf(f1, f2))
        assertEquals(15, summary.totalMinutes)
        assertEquals(2, summary.sessionsCompleted)
        assertEquals(78, summary.avgIntelligibility)
        assertEquals(12, summary.intelligibilityTrendDelta)
        assertEquals(2, summary.strengths.size)
        assertEquals(2, summary.focusAreas.size)
    }
}
