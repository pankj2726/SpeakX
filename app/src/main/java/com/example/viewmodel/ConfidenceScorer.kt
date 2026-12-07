package com.example.viewmodel

import com.example.model.ChapterProgressRecord
import com.example.model.FeedbackReport
import com.example.model.TutorSession

/**
 * Pure derivation of the learner's headline "confidence" number (0–100).
 *
 * ## Why this was extracted
 * The score was computed inline inside a `combine { … }.stateIn(…)` chain in
 * `SpeakXViewModel`, which made it literally unreachable from a unit test — yet it is the single
 * number the Learn tab leads with, so a change in weighting is a product decision that shipped
 * with zero coverage.
 *
 * Extraction also removed a latent crash: `reports.take(3).map { it.fluencyScore }.average()`
 * throws nothing on an empty list, but the enclosing `if (reports.isNotEmpty())` guard was easy
 * to lose in a refactor. `averageOrNull()` here is explicit about the empty case.
 */
object ConfidenceScorer {

    const val BASELINE = 36
    const val MIN_SCORE = 25
    const val MAX_SCORE = 100

    private const val MAX_CHAPTER_POINTS = 34
    private const val MAX_SESSION_POINTS = 20
    private const val MAX_REPORT_POINTS = 18
    private const val POINTS_PER_CHAPTER_LESSON = 3
    private const val POINTS_PER_CONFIDENCE_SESSION = 5
    private const val RECENT_REPORT_COUNT = 3

    private val SCORED_SESSION_TYPES = setOf("CONVERSATION", "CONFIDENCE")

    /**
     * @param chapters per-chapter completion records (drives lesson + confidence gain)
     * @param sessions all logged sessions (only conversation/confidence sessions count)
     * @param reports coaching reports, newest first (only the most recent few count)
     */
    fun score(
        chapters: List<ChapterProgressRecord>,
        sessions: List<TutorSession>,
        reports: List<FeedbackReport>
    ): Int {
        val fromChapters = chapters
            .sumOf { it.completedLessonIds.size * POINTS_PER_CHAPTER_LESSON + (it.confidenceGain / 4) }
            .coerceAtMost(MAX_CHAPTER_POINTS)

        val fromSessions = (
            sessions.count { it.sessionType in SCORED_SESSION_TYPES } *
                POINTS_PER_CONFIDENCE_SESSION
            ).coerceAtMost(MAX_SESSION_POINTS)

        val fromReports = averageFluency(reports)?.let { avg ->
            ((avg - 60) / 2.5).toInt().coerceIn(0, MAX_REPORT_POINTS)
        } ?: 0

        return (BASELINE + fromChapters + fromSessions + fromReports)
            .coerceIn(MIN_SCORE, MAX_SCORE)
    }

    /** Mean fluency of the most recent [RECENT_REPORT_COUNT] reports, or null when there are none. */
    private fun averageFluency(reports: List<FeedbackReport>): Double? {
        if (reports.isEmpty()) return null
        return reports.take(RECENT_REPORT_COUNT).map { it.fluencyScore }.average()
    }
}

/**
 * Parsers for the delimited AI reply formats the tutor uses.
 *
 * The model is instructed to emit a spoken line plus an optional tagged section
 * (`TIP:` for coach tips in voice turns, `EXAMPLE:` for the doubt solver). Both parsers used to
 * be private methods on a 1,535-line ViewModel with no tests, even though a parsing mistake is
 * user-visible as leaked control tokens spoken aloud by TTS.
 */
object TutorReplyParser {

    private const val COACH_TIP_TAG = "TIP:"
    private const val EXAMPLE_TAG = "EXAMPLE:"

    /** Splits a voice turn into (spokenText, coachTip). No tag ⇒ (whole reply, ""). */
    fun splitCoachTip(raw: String): Pair<String, String> =
        splitOnTag(raw, COACH_TIP_TAG.trimEnd(':'))

    /** Splits a doubt answer into (answer, example). No tag ⇒ (whole reply, ""). */
    fun splitDoubtExample(raw: String): Pair<String, String> =
        splitOnTag(raw, EXAMPLE_TAG.trimEnd(':')).let { (main, example) ->
            main to example.trim('"', '\'', ' ')
        }

    private fun splitOnTag(raw: String, tag: String): Pair<String, String> {
        if (raw.isBlank()) return "" to ""
        val idx = raw.indexOf("$tag:", ignoreCase = true)
        if (idx < 0) return raw.trim() to ""
        val head = raw.substring(0, idx).trim()
        val tail = raw.substring(idx + tag.length + 1).trim()
        // A tag with nothing after it (model hallucination or a truncated stream) must not
        // produce an empty spoken line — fall back to the head, or to the whole reply.
        return when {
            tail.isEmpty() && head.isEmpty() -> raw.trim() to ""
            head.isEmpty() -> tail to ""
            else -> head to tail
        }
    }
}
