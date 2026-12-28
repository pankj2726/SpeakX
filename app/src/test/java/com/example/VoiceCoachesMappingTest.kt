package com.example

import com.example.data.AnchorLanguage
import com.example.data.GeminiVoiceId
import com.example.data.Goal
import com.example.data.VoiceCoaches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCoachesMappingTest {

    @Test
    fun allEightGeminiVoiceIdsMatchCoachesOneToOne() {
        assertEquals(8, GeminiVoiceId.entries.size)
        assertEquals(8, VoiceCoaches.all.size)

        for (entry in GeminiVoiceId.entries) {
            val coach = VoiceCoaches.byId(entry.coachId)
            assertEquals(entry, coach.voiceId)
            assertEquals(entry.coachId, coach.id)
            assertEquals(entry.modelVoiceName, coach.name)
            assertEquals(entry.modelVoiceName, coach.geminiVoice)
            assertEquals(entry.tutorId, coach.tutorId)
            assertEquals(if (entry.isFemale) "Female" else "Male", coach.genderLabel)
            assertEquals(entry.toneDescriptor, coach.toneDescriptor)
            assertEquals("en-IN", coach.accentLocale)
        }
    }

    @Test
    fun genderFlagsMatchOfficialGeminiVoices() {
        assertTrue(VoiceCoaches.isFemaleVoice("Kore"))
        assertTrue(VoiceCoaches.isFemaleVoice("Aoede"))
        assertTrue(VoiceCoaches.isFemaleVoice("Zephyr"))
        assertTrue(VoiceCoaches.isFemaleVoice("Leda"))

        assertFalse(VoiceCoaches.isFemaleVoice("Charon"))
        assertFalse(VoiceCoaches.isFemaleVoice("Puck"))
        assertFalse(VoiceCoaches.isFemaleVoice("Fenrir"))
        assertFalse(VoiceCoaches.isFemaleVoice("Orus"))
    }

    @Test
    fun strictVoiceForCoachPreventsCrossVoicePlayback() {
        assertEquals("Aoede", VoiceCoaches.strictVoiceForCoach("aoede", "Kore"))
        assertNotEquals("Kore", VoiceCoaches.strictVoiceForCoach("aoede", "Kore"))

        assertEquals("Puck", VoiceCoaches.strictVoiceForCoach("puck", "Charon"))
        assertNotEquals("Charon", VoiceCoaches.strictVoiceForCoach("puck", "Charon"))

        assertEquals("Kore", VoiceCoaches.strictVoiceForCoach("kore", "Aoede"))
        assertEquals("Charon", VoiceCoaches.strictVoiceForCoach("charon", "Puck"))
        assertEquals("Zephyr", VoiceCoaches.strictVoiceForCoach("speakx-tutor-zephyr", "Kore"))
        assertEquals("Leda", VoiceCoaches.strictVoiceForCoach("LEDA", "Orus"))
        assertEquals("Fenrir", VoiceCoaches.strictVoiceForCoach("fenrir", "Kore"))
        assertEquals("Orus", VoiceCoaches.strictVoiceForCoach("orus", "Fenrir"))

        // Unknown coach falls back only to a valid Gemini voice or Kore
        assertEquals("Puck", VoiceCoaches.strictVoiceForCoach("unknown", "puck"))
        assertEquals("Kore", VoiceCoaches.strictVoiceForCoach("unknown", "invalid-voice"))
    }

    @Test
    fun promptsPreviewsAndFallbacksSpeakHindiAndLockVoiceName() {
        val devanagari = Regex("[\\u0900-\\u097F]")
        for (coach in VoiceCoaches.all) {
            val preview = VoiceCoaches.previewLine(coach)
            assertTrue("Preview missing Hindi for ${coach.name}", devanagari.containsMatchIn(preview))
            assertTrue("Preview missing voice name for ${coach.name}", preview.contains(coach.geminiVoice))

            val opening = VoiceCoaches.buildOpeningDirective(coach, "Aarav", "Daily conversation")
            assertTrue(opening.contains("short simple English") && opening.contains("AI English tutor"))
            assertTrue("Opening missing Hindi for ${coach.name}", opening.contains("Hindi"))
            assertTrue("Opening missing voice name for ${coach.name}", opening.contains(coach.geminiVoice))

            for (anchor in AnchorLanguage.entries) {
                val prompt = VoiceCoaches.buildSystemPrompt(
                    coach = coach,
                    nickname = "Aarav",
                    age = 24,
                    anchor = anchor,
                    goals = setOf(Goal.CONFIDENCE),
                    topic = "Coffee shop"
                )
                assertTrue("System prompt missing identity lock for ${coach.name}", prompt.contains("LOCKED TUTOR IDENTITY: Your name is ${coach.geminiVoice} (ID: ${coach.tutorId})"))
                assertTrue("System prompt missing exact voice ${coach.geminiVoice}", prompt.contains("Always introduce yourself as ${coach.geminiVoice},"))
                assertTrue("System prompt missing Hindi instruction for ${coach.name} / $anchor", prompt.contains("Hindi"))
            }

            val fallback = VoiceCoaches.localCoachReply(coach, "Aarav", "hello", 0)
            assertTrue("Fallback missing Hindi for ${coach.name}", devanagari.containsMatchIn(fallback))
            assertTrue("Fallback missing voice name for ${coach.name}", fallback.contains(coach.geminiVoice))
        }
    }
}
