package com.example

import com.example.data.TranscriptTurn
import com.example.data.VoiceSession
import com.example.data.VoiceSessionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSessionRepositoryTest {

    @Test
    fun formatTranscriptLinesCapsCountAndPrefixesSpeakers() {
        val turns = (1..120).map { i ->
            TranscriptTurn(
                speaker = if (i % 2 == 1) "USER" else "TUTOR",
                text = "Turn $i " + "a".repeat(600)
            )
        }
        val lines = VoiceSessionRepository.formatTranscriptLines(turns)
        assertEquals(VoiceSessionRepository.MAX_TRANSCRIPT_LINES, lines.size)
        assertTrue(lines.first().startsWith("User: Turn 21"))
        assertTrue(lines.last().startsWith("Tutor: Turn 120"))
        assertTrue(lines.all { it.length <= VoiceSessionRepository.MAX_LINE_LENGTH })
    }

    @Test
    fun toCreatePayloadMatchesStrictFirestoreSchemaAndBounds() {
        val session = VoiceSession(
            userId = "ignored-uid",
            tutorVoice = "Aoede",
            accentLabel = "EN & Hindi",
            topic = "Job Interview Practice",
            languageMode = "HINGLISH",
            durationSeconds = 999_999,
            fluencyScore = 150,
            grammarScore = -10,
            pronunciationScore = 88,
            summaryFeedback = "f".repeat(1500),
            transcriptLines = (1..105).map { "User: line $it" }
        )
        val payload = VoiceSessionRepository.toCreatePayload(session, "alice")
        assertEquals(
            setOf(
                "userId", "tutorVoice", "accentLabel", "topic", "languageMode",
                "durationSeconds", "fluencyScore", "grammarScore", "pronunciationScore",
                "summaryFeedback", "transcriptLines", "createdAt", "updatedAt"
            ),
            payload.keys
        )
        assertEquals("alice", payload["userId"])
        assertEquals(86_400, payload["durationSeconds"])
        assertEquals(100, payload["fluencyScore"])
        assertEquals(0, payload["grammarScore"])
        assertEquals(88, payload["pronunciationScore"])
        assertEquals(VoiceSessionRepository.MAX_FEEDBACK_LENGTH, (payload["summaryFeedback"] as String).length)
        @Suppress("UNCHECKED_CAST")
        assertEquals(VoiceSessionRepository.MAX_TRANSCRIPT_LINES, (payload["transcriptLines"] as List<String>).size)
    }
}
