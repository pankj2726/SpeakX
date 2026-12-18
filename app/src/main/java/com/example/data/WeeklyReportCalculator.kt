package com.example.data

import com.example.model.FeedbackReport
import com.example.model.TutorSession
import com.example.model.WeeklyReportSummary

/**
 * Computes honest 7-day summaries strictly from recorded TutorSession and FeedbackReport history.
 * Never fabricates activity numbers or trends when sessions are empty.
 */
object WeeklyReportCalculator {
    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

    fun compute(
        sessions: List<TutorSession>,
        feedback: List<FeedbackReport>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): WeeklyReportSummary {
        val windowStart = nowEpochMs - SEVEN_DAYS_MS
        val recentSessions = sessions.filter { session ->
            val createdMs = session.createdAt?.toDate()?.time
            createdMs == null || createdMs >= windowStart
        }

        if (recentSessions.isEmpty()) {
            return WeeklyReportSummary(
                windowDays = 7,
                totalMinutes = 0,
                sessionsCompleted = 0,
                avgIntelligibility = null,
                intelligibilityTrendDelta = null,
                strengths = emptyList(),
                focusAreas = emptyList(),
                nextStep = "Complete one 5-minute speaking session to start your weekly summary."
            )
        }

        val totalSeconds = recentSessions.sumOf { it.durationSeconds.coerceAtLeast(0) }
        val totalMinutes = (totalSeconds / 60).coerceAtLeast(if (totalSeconds > 0) 1 else 0)

        val recentIds = recentSessions.map { it.id }.toSet()
        val recentFeedback = feedback.filter { it.sessionId in recentIds && it.intelligibilityScore > 0 }
        val avgIntelligibility = if (recentFeedback.isNotEmpty()) {
            recentFeedback.map { it.intelligibilityScore }.average().toInt().coerceIn(0, 100)
        } else {
            null
        }

        val trendDelta = if (recentFeedback.size >= 2) {
            // Feedback list is typically newest-first or chronological; sort defensively when timestamps exist
            val ordered = recentFeedback.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            ordered.last().intelligibilityScore - ordered.first().intelligibilityScore
        } else {
            null
        }

        val strengths = recentFeedback.flatMap { it.strengths }
            .filter { it.isNotBlank() }
            .distinct()
            .take(2)
            .ifEmpty {
                listOf("Completed ${recentSessions.size} speaking session(s) this week.")
            }

        val focusAreas = recentFeedback.flatMap { it.priorityFixes }
            .filter { it.isNotBlank() }
            .distinct()
            .take(2)
            .ifEmpty {
                listOf("Keep spoken answers concise and match the active register.")
            }

        val topFocus = focusAreas.first()
        return WeeklyReportSummary(
            windowDays = 7,
            totalMinutes = totalMinutes,
            sessionsCompleted = recentSessions.size,
            avgIntelligibility = avgIntelligibility,
            intelligibilityTrendDelta = trendDelta,
            strengths = strengths,
            focusAreas = focusAreas,
            nextStep = "Practice a 5-minute drill focused on: $topFocus"
        )
    }
}
