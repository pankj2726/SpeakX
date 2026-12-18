package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationDiagnosticsTest {

    @Test
    fun buildResult_computesWeightedIntelligibilityAndSubScores() {
        val result = PronunciationDiagnostics.buildResult(
            targetPhrase = "Could we move the review meeting earlier?",
            spokenTranscript = "Could we move review meeting earlier",
            clarityOfSounds = 88,
            rhythmAndStress = 80,
            paceAndPauses = 76,
            clarityNote = "Clear articulation of key verbs.",
            localLanguageTip = "Add 'the' before 'review meeting'.",
            encouragement = "Great clarity and steady pace."
        )

        assertEquals(88, result.clarityOfSounds)
        assertEquals(80, result.rhythmAndStress)
        assertEquals(76, result.paceAndPauses)
        assertEquals(82, result.intelligibilityScore)
        assertEquals("Could we move review meeting earlier", result.whatYouSaid)
        assertTrue(result.whatTutorHeard.contains("Could we move"))
    }
}
