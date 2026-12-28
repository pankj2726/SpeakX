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
        assertEquals(8, entries.size)
        assertEquals(entries.size, entries.map { it.coachId }.toSet().size)
        assertEquals(entries.size, entries.map { it.tutorId }.toSet().size)
        assertEquals(entries.size, entries.map { it.modelVoiceName }.toSet().size)
        assertEquals(entries.size, VoiceCoaches.all.map { it.tutorId }.toSet().size)
    }

    @Test
    fun verifyLockedVoicePreventsWrongTutorMismatch() {
        assertTrue(VoiceCoaches.verifyLockedVoice("puck", "Puck"))
        assertTrue(VoiceCoaches.verifyLockedVoice("speakx-tutor-puck", "Puck"))
        assertFalse(VoiceCoaches.verifyLockedVoice("puck", "Charon"))
        assertFalse(VoiceCoaches.verifyLockedVoice("kore", "Puck"))
        assertFalse(VoiceCoaches.verifyLockedVoice("aoede", "Zephyr"))
    }

    @Test
    fun strictResolversAndImmutableBindingLockVoiceAndTutorId() {
        assertEquals("Puck", VoiceCoaches.strictVoiceForCoach("puck", "Charon"))
        assertEquals("speakx-tutor-puck", VoiceCoaches.strictTutorIdFor("puck"))
        assertEquals("speakx-tutor-puck", VoiceCoaches.strictTutorIdFor("Puck"))
        assertEquals("Kore", VoiceCoaches.strictVoiceForCoach("unknown", "Kore"))
        assertEquals("speakx-tutor-charon", VoiceCoaches.strictTutorIdFor("charon"))

        val binding = VoiceCoaches.strictBindingFor("puck", "Charon")
        assertEquals(TutorVoiceBinding.from(GeminiVoiceId.PUCK), binding)
        assertEquals("puck", binding.coachId)
        assertEquals("speakx-tutor-puck", binding.tutorId)
        assertEquals("Puck", binding.modelVoiceName)
        assertEquals("Puck", binding.displayName)
        assertNotEquals(VoiceCoaches.bindingFor("charon"), binding)
    }

    @Test
    fun systemPromptIncludesLockedIdentityAndBilingualInstructionsAcrossAllModes() {
        val puck = VoiceCoaches.byId("puck")
        val binding = puck.toVoiceBinding()

        val tutorPrompt = VoiceCoaches.buildSystemPrompt(
            coach = puck,
            nickname = "Ravi",
            age = 24,
            anchor = AnchorLanguage.HINGLISH,
            goals = emptySet(),
            topic = "Daily standup",
            context = null,
            level = "beginner"
        )
        assertTrue(tutorPrompt.contains("LOCKED TUTOR IDENTITY"))
        assertTrue(tutorPrompt.contains("speakx-tutor-puck"))
        assertTrue(tutorPrompt.contains("Puck"))
        assertTrue(tutorPrompt.contains("Speak both English and Hindi fluently"))
        assertTrue(tutorPrompt.contains("Never claim a native Indian English accent"))
        assertEquals("v1.1.0", TutorPromptConfig.VERSION)

        val interviewPrompt = VoiceCoaches.buildIdentityLockedPrompt(
            binding = binding,
            basePrompt = "Conduct a friendly job interview.",
            mode = LiveSessionMode.INTERVIEW
        )
        assertTrue(interviewPrompt.contains("Live Job Interview Coach"))
        assertTrue(interviewPrompt.contains("speakx-tutor-puck"))
        assertTrue(interviewPrompt.contains("ONLY as Puck"))
        assertFalse(interviewPrompt.contains("Zephyr"))

        val translatorPrompt = VoiceCoaches.buildIdentityLockedPrompt(
            binding = binding,
            basePrompt = "Translate between English and Hindi.",
            mode = LiveSessionMode.TRANSLATOR
        )
        assertTrue(translatorPrompt.contains("Live Spoken Translator"))
        assertTrue(translatorPrompt.contains("speakx-tutor-puck"))
        assertTrue(translatorPrompt.contains("ONLY as Puck"))
        assertFalse(translatorPrompt.contains("Zephyr"))
    }

    @Test
    fun errorStateRetainsLockedTutorIdentityForRetry() {
        val error = LiveConnectionState.Error(
            message = "Could not connect to Puck (Puck). Tap Retry to try again.",
            tutorName = "Puck",
            tutorId = "speakx-tutor-puck",
            canRetry = true
        )
        assertEquals("Puck", error.tutorName)
        assertEquals("speakx-tutor-puck", error.tutorId)
        assertTrue(error.canRetry)
    }

    @Test
    fun previewLineIsBilingualAndNamesLockedTutor() {
        val preview = VoiceCoaches.previewLine(VoiceCoaches.byId("puck"))
        assertTrue(preview.contains("Puck"))
        assertTrue(preview.contains("English"))
        assertTrue(preview.contains("हिंदी"))
    }
}
