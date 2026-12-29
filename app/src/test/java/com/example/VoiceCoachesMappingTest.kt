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
    fun allFourGeminiVoiceIdsMatchCoachesOneToOne() {
        assertEquals(4, GeminiVoiceId.entries.size)
        assertEquals(4, VoiceCoaches.all.size)

        for (entry in GeminiVoiceId.entries) {
            val coach = VoiceCoaches.byId(entry.coachId)
            assertEquals(entry, coach.voiceId)
            assertEquals(entry.coachId, coach.id)
            assertEquals(entry.modelVoiceName, coach.name)
            assertEquals(entry.modelVoiceName, coach.geminiVoice)
            assertEquals(entry.tutorId, coach.tutorId)
            assertEquals(if (entry.isFemale) "Female" else "Male", coach.genderLabel)
            assertEquals(entry.toneDescriptor, coach.toneDescriptor)
            assertEquals("en-GB", coach.accentLocale)
        }
    }

    @Test
    fun genderFlagsAndLegacyMappingsMatchOfficialFourVoices() {
        assertFalse(VoiceCoaches.isFemaleVoice("Koda"))
        assertFalse(VoiceCoaches.isFemaleVoice("Polaris"))
        assertTrue(VoiceCoaches.isFemaleVoice("Eris"))
        assertTrue(VoiceCoaches.isFemaleVoice("Equinox"))

        assertEquals("Koda", VoiceCoaches.byId("charon").geminiVoice)
        assertEquals("Eris", VoiceCoaches.byId("kore").geminiVoice)
        assertEquals("Equinox", VoiceCoaches.byId("aoede").geminiVoice)
        assertEquals("Polaris", VoiceCoaches.byId("orus").geminiVoice)
    }

    @Test
    fun strictVoiceForCoachPreventsCrossVoicePlayback() {
        assertEquals("Equinox", VoiceCoaches.strictVoiceForCoach("equinox", "Eris"))
        assertNotEquals("Eris", VoiceCoaches.strictVoiceForCoach("equinox", "Eris"))

        assertEquals("Koda", VoiceCoaches.strictVoiceForCoach("koda", "Polaris"))
        assertNotEquals("Polaris", VoiceCoaches.strictVoiceForCoach("koda", "Polaris"))

        assertEquals("Eris", VoiceCoaches.strictVoiceForCoach("speakx-tutor-eris", "Koda"))
        assertEquals("Polaris", VoiceCoaches.strictVoiceForCoach("POLARIS", "Koda"))

        assertEquals("Eris", VoiceCoaches.strictVoiceForCoach("unknown", "eris"))
        assertEquals("Koda", VoiceCoaches.strictVoiceForCoach("unknown", "invalid-voice"))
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
