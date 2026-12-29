package com.example

import com.example.data.AnchorLanguage
import com.example.data.GeminiVoiceId
import com.example.data.LiveSessionMode
import com.example.data.TutorPromptConfig
import com.example.data.TutorVoiceBinding
import com.example.data.VoiceCoaches
import com.example.voice.LiveConnectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorIdentityLockTest {

    @Test
    fun allGeminiVoiceIdsHaveUniqueCoachTutorAndVoiceNames() {
        val entries = GeminiVoiceId.entries
        assertEquals(4, entries.size)
        assertEquals(listOf("Koda", "Polaris", "Eris", "Equinox"), entries.map { it.modelVoiceName })
        assertEquals(entries.size, entries.map { it.coachId }.toSet().size)
        assertEquals(entries.size, entries.map { it.tutorId }.toSet().size)
        assertEquals(entries.size, entries.map { it.modelVoiceName }.toSet().size)
        assertEquals(entries.size, VoiceCoaches.all.map { it.tutorId }.toSet().size)
    }

    @Test
    fun verifyLockedVoicePreventsWrongTutorMismatch() {
        assertTrue(VoiceCoaches.verifyLockedVoice("koda", "Koda"))
        assertTrue(VoiceCoaches.verifyLockedVoice("speakx-tutor-koda", "Koda"))
        assertFalse(VoiceCoaches.verifyLockedVoice("koda", "Polaris"))
        assertFalse(VoiceCoaches.verifyLockedVoice("eris", "Koda"))
        assertFalse(VoiceCoaches.verifyLockedVoice("equinox", "Eris"))
    }

    @Test
    fun strictResolversAndImmutableBindingLockVoiceAndTutorId() {
        assertEquals("Koda", VoiceCoaches.strictVoiceForCoach("koda", "Polaris"))
        assertEquals("speakx-tutor-koda", VoiceCoaches.strictTutorIdFor("koda"))
        assertEquals("speakx-tutor-koda", VoiceCoaches.strictTutorIdFor("Koda"))
        assertEquals("Eris", VoiceCoaches.strictVoiceForCoach("unknown", "Eris"))
        assertEquals("speakx-tutor-polaris", VoiceCoaches.strictTutorIdFor("polaris"))

        val binding = VoiceCoaches.strictBindingFor("koda", "Polaris")
        assertEquals(TutorVoiceBinding.from(GeminiVoiceId.KODA), binding)
        assertEquals("koda", binding.coachId)
        assertEquals("speakx-tutor-koda", binding.tutorId)
        assertEquals("Koda", binding.modelVoiceName)
        assertEquals("Koda", binding.displayName)
        assertNotEquals(VoiceCoaches.bindingFor("polaris"), binding)
    }

    @Test
    fun systemPromptIncludesLockedIdentityAndBilingualInstructionsAcrossAllModes() {
        val koda = VoiceCoaches.byId("koda")
        val binding = koda.toVoiceBinding()

        val tutorPrompt = VoiceCoaches.buildSystemPrompt(
            coach = koda,
            nickname = "Ravi",
            age = 24,
            anchor = AnchorLanguage.HINGLISH,
            goals = emptySet(),
            topic = "Daily standup",
            context = null,
            level = "beginner"
        )
        assertTrue(tutorPrompt.contains("LOCKED TUTOR IDENTITY"))
        assertTrue(tutorPrompt.contains("speakx-tutor-koda"))
        assertTrue(tutorPrompt.contains("Koda"))
        assertTrue(tutorPrompt.contains("Speak both English and Hindi fluently"))
        assertTrue(tutorPrompt.contains("Never claim a native Indian English accent"))
        assertEquals("v1.1.0", TutorPromptConfig.VERSION)

        val interviewPrompt = VoiceCoaches.buildIdentityLockedPrompt(
            binding = binding,
            basePrompt = "Conduct a friendly job interview.",
            mode = LiveSessionMode.INTERVIEW
        )
        assertTrue(interviewPrompt.contains("Live Job Interview Coach"))
        assertTrue(interviewPrompt.contains("speakx-tutor-koda"))
        assertTrue(interviewPrompt.contains("ONLY as Koda"))
        assertFalse(interviewPrompt.contains("Polaris"))

        val translatorPrompt = VoiceCoaches.buildIdentityLockedPrompt(
            binding = binding,
            basePrompt = "Translate between English and Hindi.",
            mode = LiveSessionMode.TRANSLATOR
        )
        assertTrue(translatorPrompt.contains("Live Spoken Translator"))
        assertTrue(translatorPrompt.contains("speakx-tutor-koda"))
        assertTrue(translatorPrompt.contains("ONLY as Koda"))
        assertFalse(translatorPrompt.contains("Polaris"))
    }

    @Test
    fun errorStateRetainsLockedTutorIdentityForRetry() {
        val error = LiveConnectionState.Error(
            message = "Could not connect to Koda (Koda). Tap Retry to try again.",
            tutorName = "Koda",
            tutorId = "speakx-tutor-koda",
            canRetry = true
        )
        assertEquals("Koda", error.tutorName)
        assertEquals("speakx-tutor-koda", error.tutorId)
        assertTrue(error.canRetry)
    }

    @Test
    fun previewLineIsBilingualAndNamesLockedTutor() {
        val preview = VoiceCoaches.previewLine(VoiceCoaches.byId("koda"))
        assertTrue(preview.contains("Koda"))
        assertTrue(preview.contains("English"))
        assertTrue(preview.contains("हिंदी"))
    }
}
