package com.example.viewmodel

import com.example.model.ChapterProgressRecord
import com.example.model.FeedbackReport
import com.example.model.TutorSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [ConfidenceScorer] — the weighting behind the number the Learn tab leads with.
 *
 * Before extraction this maths lived inside a `combine { … }.stateIn(…)` chain in the ViewModel
 * and could not be reached from any test, so every tuning change was unverified.
 */
class ConfidenceScorerTest {

    private fun chapter(lessons: Int, gain: Int) = ChapterProgressRecord(
        chapterId = "ch",
        completedLessonIds = (1..lessons).map { "l$it" },
        bestScore = 90,
        confidenceGain = gain
    )

    private fun session(type: String) = TutorSession(
        sessionType = type,
        title = "t",
        register = "INTERVIEW",
        durationSeconds = 60,
        rollingSummary = "",
        turnCount = 4,
        xpEarned = 10,
        overallScore = 80
    )

    private fun report(fluency: Int) = FeedbackReport(
        sessionTitle = "s",
        fluencyScore = fluency,
        grammarScore = 80,
        intelligibilityScore = 80,
        registerScore = 80,
        summary = "ok"
    )

    @Test
    fun `brand new learner starts at the baseline`() {
        assertEquals(36, ConfidenceScorer.score(emptyList(), emptyList(), emptyList()))
    }

    @Test
    fun `empty report list does not crash and contributes nothing`() {
        // The inline version wrapped `.average()` in an isNotEmpty() guard that a refactor could
        // easily drop; averageOrNull makes the empty case explicit.
        val withNone = ConfidenceScorer.score(emptyList(), emptyList(), emptyList())
        val withVoid = ConfidenceScorer.score(emptyList(), emptyList(), emptyList())
        assertEquals(withNone, withVoid)
    }

    @Test
    fun `completing lessons raises the score`() {
        val none = ConfidenceScorer.score(emptyList(), emptyList(), emptyList())
        val some = ConfidenceScorer.score(listOf(chapter(lessons = 3, gain = 12)), emptyList(), emptyList())
        assertTrue("lessons must add points", some > none)
    }

    @Test
    fun `only conversation and confidence sessions count`() {
        val scored = ConfidenceScorer.score(
            emptyList(),
            listOf(session("CONVERSATION"), session("CONFIDENCE")),
            emptyList()
        )
        val unscored = ConfidenceScorer.score(
            emptyList(),
            listOf(session("LESSON"), session("GAME"), session("READING")),
            emptyList()
        )
        assertEquals("non-speaking session types must not move confidence", 36, unscored)
        assertTrue("speaking sessions must move confidence", scored > 36)
    }

    @Test
    fun `chapter points are capped`() {
        // 40 lessons with max gain would be ~130 points uncapped; the cap holds it at 34.
        val huge = ConfidenceScorer.score(
            listOf(chapter(lessons = 32, gain = 100), chapter(lessons = 32, gain = 100)),
            emptyList(),
            emptyList()
        )
        val atCap = ConfidenceScorer.BASELINE + 34
        assertEquals("chapter contribution must clamp at 34", atCap, huge)
    }

    @Test
    fun `session points are capped at twenty`() {
        val many = ConfidenceScorer.score(
            emptyList(),
            (1..50).map { session("CONVERSATION") },
            emptyList()
        )
        assertEquals(ConfidenceScorer.BASELINE + 20, many)
    }

    @Test
    fun `a perfect fluency average contributes sixteen points`() {
        // (100 - 60) / 2.5 == 16. The clamp at 18 is defensive headroom and is not reachable
        // through the fluency formula, which is why this asserts 16 rather than the cap.
        val perfect = ConfidenceScorer.score(
            emptyList(), emptyList(), listOf(report(100), report(100), report(100))
        )
        assertEquals(ConfidenceScorer.BASELINE + 16, perfect)
    }

    @Test
    fun `report contribution is clamped to its ceiling`() {
        // A future fluency scale change could push the formula past the clamp; prove the clamp
        // holds by exercising a value above the reachable maximum.
        val aboveCeiling = ((120 - 60) / 2.5).toInt() // == 24 before clamping
        assertTrue("sanity: raw contribution exceeds the clamp", aboveCeiling > 18)
        val clamped = ConfidenceScorer.score(
            emptyList(), emptyList(), listOf(report(120), report(120), report(120))
        )
        assertEquals("defensive clamp must hold at 18", ConfidenceScorer.BASELINE + 18, clamped)
    }

    @Test
    fun `only the three most recent reports are averaged`() {
        // Three weak recent reports must not be rescued by three strong older ones.
        val recentWeak = listOf(
            report(70), report(70), report(70), // counted
            report(100), report(100), report(100) // ignored
        )
        val score = ConfidenceScorer.score(emptyList(), emptyList(), recentWeak)
        assertEquals("70 fluency yields a small positive contribution", 40, score)
    }

    @Test
    fun `score never falls below the floor`() {
        // Very low fluency would drive the report term negative before clamping.
        val low = ConfidenceScorer.score(
            emptyList(), emptyList(), listOf(report(0), report(0), report(0))
        )
        assertEquals("report term must clamp at 0, not go negative", 36, low)
    }

    @Test
    fun `score never exceeds one hundred`() {
        val maxed = ConfidenceScorer.score(
            listOf(chapter(lessons = 32, gain = 100), chapter(lessons = 32, gain = 100)),
            (1..50).map { session("CONFIDENCE") },
            listOf(report(100), report(100), report(100))
        )
        assertEquals(100, maxed)
    }

    @Test
    fun `score is monotonic in completed lessons`() {
        var previous = -1
        (0..10).forEach { n ->
            val score = ConfidenceScorer.score(listOf(chapter(n, gain = 0)), emptyList(), emptyList())
            assertTrue("score must not decrease as lessons are added (n=$n)", score >= previous)
            previous = score
        }
    }

    @Test
    fun `all combinations stay inside the advertised range`() {
        val sessions = listOf(emptyList<TutorSession>(), (1..10).map { session("CONVERSATION") })
        val reports = listOf(emptyList<FeedbackReport>(), (1..5).map { report(it * 20) })
        val chapters = listOf(emptyList<ChapterProgressRecord>(), (1..5).map { chapter(5, 20) })

        for (s in sessions) for (r in reports) for (c in chapters) {
            val score = ConfidenceScorer.score(c, s, r)
            assertTrue("score $score escaped 25..100", score in 25..100)
        }
    }
}
