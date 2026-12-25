package com.example

import com.example.data.DsQuestion
import com.example.data.FreshContentEngine
import com.example.data.Goal
import com.example.data.QuizEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizEngineTest {

    @Test
    fun scoresChoiceReorderAndMatchPairsCorrectly() {
        val mc = DsQuestion(
            id = "q1", lessonId = "c1-l1", type = "multiple_choice",
            prompt = "Pick", options = listOf("A", "B", "C"), correctAnswer = "B"
        )
        assertTrue(QuizEngine.checkChoiceAnswer(mc, "B"))
        assertFalse(QuizEngine.checkChoiceAnswer(mc, "A"))

        val reorder = DsQuestion(
            id = "q2", lessonId = "c2-l4", type = "reorder_words",
            prompt = "Order", tokens = listOf("home", "going", "am", "I"),
            correctAnswer = "I am going home"
        )
        assertTrue(QuizEngine.checkReorderAnswer(reorder, listOf("I", "am", "going", "home")))
        assertFalse(QuizEngine.checkReorderAnswer(reorder, listOf("home", "I", "am", "going")))

        val match = DsQuestion(
            id = "q3", lessonId = "c5-l5", type = "match_pairs",
            prompt = "Match",
            pairs = listOf("a" to "1", "b" to "2", "c" to "3")
        )
        assertTrue(QuizEngine.checkMatchPairsAnswer(match, mapOf("a" to "1", "b" to "2", "c" to "3")))
        assertFalse(QuizEngine.checkMatchPairsAnswer(match, mapOf("a" to "2", "b" to "1", "c" to "3")))

        val summary = QuizEngine.summarize(
            listOf(mc, reorder, match),
            mapOf("q1" to true, "q2" to false, "q3" to true)
        )
        assertEquals(2, summary.correct)
        assertEquals(10, summary.xp)
        assertEquals(listOf("q2"), summary.missedIds)
    }

    @Test
    fun pickBalancedRoundPrioritizesMissedAndCoversAllTypes() {
        val types = listOf(
            "multiple_choice", "fill_in_the_blank", "match_pairs",
            "reorder_words", "hindi_to_english", "english_to_hindi",
            "listening_tts", "idiom_in_context", "error_correction"
        )
        val pool = types.mapIndexed { idx, t ->
            DsQuestion(id = "q-$idx", lessonId = "c1-l1", type = t, prompt = t)
        }
        val round = QuizEngine.pickBalancedRound(pool, size = 9, missedIds = setOf("q-8"))
        assertEquals(9, round.size)
        assertEquals("q-8", round.first().id)
        assertEquals(9, round.map { it.type }.toSet().size)
    }

    @Test
    fun adaptiveDailyTasksScalesCountFromThreeToFive() {
        val low = FreshContentEngine.adaptiveDailyTasks("2026-12-25", dailyMinutes = 10, goals = setOf(Goal.CONFIDENCE))
        val mid = FreshContentEngine.adaptiveDailyTasks("2026-12-25", dailyMinutes = 15, goals = setOf(Goal.JOB_CAREER))
        val high = FreshContentEngine.adaptiveDailyTasks("2026-12-25", dailyMinutes = 30, goals = setOf(Goal.STUDY_ABROAD))
        assertEquals(3, low.size)
        assertEquals(4, mid.size)
        assertEquals(5, high.size)
        assertEquals(high.size, high.map { it.id }.toSet().size)
    }
}
