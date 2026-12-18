package com.example.data

import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementEvaluatorTest {

    @Test
    fun `evaluate assigns higher CEFR level to strong answers and ranks weak areas`() {
        val result = PlacementEvaluator.evaluate(
            listeningAnswer = "Moved earlier to Wednesday 3 PM for both Bengaluru and London demo teams",
            readingChoice = "B",
            speakingAnswer = "My name is Ananya. My goal is to improve spoken fluency so I can present quarterly updates with confidence in global product meetings.",
            writingAnswer = "Hi manager, could I please request leave for this Friday as I have a family appointment? I will hand over my tasks before Thursday evening.",
            explanationLanguage = ExplanationLanguage.ENGLISH
        )

        assertTrue(result.cefrLevel.ordinal >= CefrLevel.B2.ordinal)
        assertTrue(result.listeningScore >= 80)
        assertEquals(92, result.readingScore)
        assertTrue(result.speakingScore >= 80)
        assertTrue(result.writingScore >= 75)
        assertEquals(3, result.weakAreas.size)
        assertTrue(result.summary.contains(result.cefrLevel.code))
    }

    @Test
    fun `evaluate assigns beginner level when responses are sparse or empty`() {
        val result = PlacementEvaluator.evaluate(
            listeningAnswer = "",
            readingChoice = "C",
            speakingAnswer = "myself rahul",
            writingAnswer = "leave friday",
            explanationLanguage = ExplanationLanguage.HINGLISH
        )

        assertEquals(CefrLevel.A1, result.cefrLevel)
        assertTrue(result.summary.contains("starting level"))
    }

    @Test
    fun `evaluate generates localized Hindi summary when requested`() {
        val result = PlacementEvaluator.evaluate(
            listeningAnswer = "Wednesday 3 PM",
            readingChoice = "A",
            speakingAnswer = "I want to learn English for college presentations",
            writingAnswer = "Please give me leave on Friday",
            explanationLanguage = ExplanationLanguage.HINDI
        )

        assertTrue(result.summary.contains(result.cefrLevel.code))
        assertTrue(result.summary.contains("प्रारंभिक स्तर"))
    }

    @Test
    fun `PendingPlacementCodec round trips and rejects malformed json`() {
        val original = PlacementEvaluator.evaluate(
            listeningAnswer = "Wednesday 3 PM Bengaluru",
            readingChoice = "B",
            speakingAnswer = "I want to practice spoken English daily for interviews.",
            writingAnswer = "Could you please approve my leave on Friday?"
        )

        val encoded = PendingPlacementCodec.encode(original, completedAtEpochMs = 123456789L)
        val decoded = PendingPlacementCodec.decode(encoded)

        assertNotNull(decoded)
        assertEquals(original.cefrLevel, decoded!!.cefrLevel)
        assertEquals(original.listeningScore, decoded.listeningScore)
        assertEquals(original.readingScore, decoded.readingScore)
        assertEquals(original.speakingScore, decoded.speakingScore)
        assertEquals(original.writingScore, decoded.writingScore)
        assertEquals(original.weakAreas, decoded.weakAreas)
        assertEquals(original.summary, decoded.summary)

        assertNull(PendingPlacementCodec.decode(null))
        assertNull(PendingPlacementCodec.decode(""))
        assertNull(PendingPlacementCodec.decode("{not-valid-json"))
    }
}
