package com.example

import com.example.data.ContentDatastore
import com.example.data.DsQuestion
import com.example.data.QuestionBankClient
import com.example.data.QuizEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V370QuestionBankTest {

    private fun samplePool(count: Int, chapterId: String = "ch-3", lessonId: String = "c3-l1"): List<DsQuestion> {
        val types = listOf(
            "multiple_choice", "fill_in_the_blank", "error_correction",
            "hindi_to_english", "english_to_hindi", "listening_tts",
            "reorder_words", "match_pairs", "idiom_in_context"
        )
        return (1..count).map { i ->
            DsQuestion(
                id = "q-v37-$i",
                lessonId = lessonId,
                chapterId = chapterId,
                quizId = "quiz-$lessonId",
                type = types[(i - 1) % types.size],
                prompt = "Prompt $i",
                options = listOf("A", "B", "C", "D"),
                correctAnswer = "A",
                explanationEn = "Because $i",
                explanationHi = "क्योंकि $i",
                difficulty = "A2",
                reviewStatus = "approved",
                batchId = "batch-v370-agent-test"
            )
        }
    }

    @Test
    fun pickBalancedRoundDoesNotRepeatSeenIdsUntilExhausted() {
        val pool = samplePool(20)
        val round1 = QuizEngine.pickBalancedRound(pool, size = 9, seenIds = emptySet(), seed = 101L)
        assertEquals(9, round1.size)

        val seenAfterR1 = round1.map { it.id }.toSet()
        val round2 = QuizEngine.pickBalancedRound(pool, size = 9, seenIds = seenAfterR1, seed = 202L)
        assertEquals(9, round2.size)
        val overlap = round2.map { it.id }.toSet().intersect(seenAfterR1)
        assertTrue("Expected zero overlap between round 1 and round 2, got $overlap", overlap.isEmpty())
    }

    @Test
    fun pickForQuizCyclesCleanlyWhenPoolExhaustedAndAssignsSessionId() {
        val pool = samplePool(5, chapterId = "ch-8", lessonId = "c8-l2")
        val allIds = pool.map { it.id }.toSet()
        val result = QuizEngine.pickForQuiz(
            pool = pool,
            quizId = "quiz-c8-l2",
            size = 5,
            seenIds = allIds,
            seed = 777L,
            chapterId = "ch-8",
            lessonId = "c8-l2"
        )
        assertTrue(result.cycleReset)
        assertEquals(5, result.questions.size)
        assertEquals("quiz-c8-l2", result.quizId)
        assertTrue(result.sessionId.startsWith("quiz-c8-l2-"))
    }

    @Test
    fun pickForQuizFiltersByTypeAndChapter() {
        val p1 = samplePool(9, chapterId = "ch-1", lessonId = "c1-l6")
        val p2 = samplePool(9, chapterId = "ch-11", lessonId = "c11-l6").map {
            it.copy(id = "ch11-${it.id}", type = "idiom_in_context")
        }
        val res = QuizEngine.pickForQuiz(
            pool = p1 + p2,
            quizId = "quiz-idiom-practice",
            size = 5,
            seed = 42L,
            typesFilter = setOf("idiom_in_context"),
            chapterId = "ch-11"
        )
        assertEquals(5, res.questions.size)
        assertTrue(res.questions.all { it.type == "idiom_in_context" && it.chapterId == "ch-11" })
        assertFalse(res.cycleReset)
    }

    @Test
    fun parsesEnrichedStudyNotesAndQuestionIdsFromDatastore() {
        val rawChapters = """
            {"chapters":[{"id":"ch-3","order":3,"level":"A2","title":"Present Tense","description":"Desc","goalTags":["confidence"],"colorToken":"butter",
              "lessons":[{"id":"c3-l1","title":"Simple Present","minutes":6,"summary":"S","topic":"T","goalTags":["confidence"],
                "objectives":["o1","o2"],"keyPoints":["k1","k2"],"examples":["e1"],"hindiTip":"Tip","speakPrompt":"Speak",
                "questionIds":["q-v37-c03-l01-01"],
                "studyNotes":{
                  "coreRule":"Use base verb with I/you/we/they.",
                  "formula":"Subject + V1(s/es)",
                  "hinglishBreakdown":"He/She ke saath -s lagta hai.",
                  "commonMistakes":[{"wrong":"She go","right":"She goes","whyEn":"3rd person","whyHi":"तीसरे पुरुष के साथ -s"}],
                  "miniDialogue":[{"speaker":"A","en":"She works here.","hi":"वह यहाँ काम करती है।"}],
                  "researchNotes":"Original"
                }}]}]}
        """.trimIndent()
        val parsed = ContentDatastore.parseChapters(rawChapters)
        assertEquals(1, parsed.size)
        val notes = parsed[0].lessons[0].studyNotes
        assertNotNull(notes)
        assertEquals("Subject + V1(s/es)", notes?.formula)
        assertEquals(1, notes?.commonMistakes?.size)
        assertEquals("She goes", notes?.commonMistakes?.get(0)?.right)
        assertEquals(1, notes?.miniDialogue?.size)
    }

    @Test
    fun parsesRemoteQuestionBankNextResponse() {
        val raw = """
            {
              "quizSessionId":"11111111-2222-3333-4444-555555555555",
              "quizId":"quiz-lab-9type",
              "freshCount":1,
              "signedIn":true,
              "questions":[{
                "id":"q-v37-c03-l01-01",
                "chapterId":"ch-3",
                "lessonId":"c3-l1",
                "quizId":"quiz-c3-l1",
                "type":"multiple_choice",
                "prompt":"Pick correct",
                "options":["A","B","C"],
                "correctAnswer":"A",
                "explanationEn":"Rule",
                "explanationHi":"नियम",
                "difficulty":"A2",
                "batchId":"batch-v370-agent-03"
              }]
            }
        """.trimIndent()
        val batch = QuestionBankClient.parseQuizNextResponse(raw)
        assertEquals("11111111-2222-3333-4444-555555555555", batch.quizSessionId)
        assertEquals(1, batch.freshCount)
        assertTrue(batch.signedIn)
        assertEquals("q-v37-c03-l01-01", batch.questions[0].id)
        assertEquals("ch-3", batch.questions[0].chapterId)
    }
}
