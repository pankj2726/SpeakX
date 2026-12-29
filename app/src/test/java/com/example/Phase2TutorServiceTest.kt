package com.example

import com.example.data.AnchorLanguage
import com.example.data.SpeakXTutorService
import com.example.data.TutorError
import com.example.data.TutorPromptConfig
import com.example.data.VoiceCoaches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class Phase2TutorServiceTest {

    @Test
    fun promptConfigRendersPlaceholdersAndDisclosesAi() {
        val rendered = TutorPromptConfig.render(
            template = TutorPromptConfig.loadTemplate(null),
            level = "intermediate",
            lessonTopic = "Job interview introduction",
            anchor = AnchorLanguage.HINGLISH,
            previousSummary = "Practiced past tense verbs.",
            voiceName = "Koda"
        )
        assertTrue(rendered.contains("intermediate"))
        assertTrue(rendered.contains("Job interview introduction"))
        assertTrue(rendered.contains("Practiced past tense verbs."))
        assertTrue(rendered.contains("AI English tutor"))
        assertTrue(rendered.contains("Koda"))
        assertFalse(rendered.contains("{{LEVEL}}"))
        assertFalse(rendered.contains("{{LESSON_TOPIC}}"))
        assertFalse(rendered.contains("{{ANCHOR_PREFERENCE}}"))
        assertFalse(rendered.contains("{{PREVIOUS_SUMMARY}}"))
        assertFalse(rendered.contains("dignified Indian English accent", ignoreCase = true))
    }

    @Test
    fun voiceCoachesPromptDelegatesToVersionedConfig() {
        val prompt = VoiceCoaches.buildSystemPrompt(
            coach = VoiceCoaches.byId("equinox"),
            nickname = "Asha",
            age = 22,
            anchor = AnchorLanguage.ENGLISH,
            goals = emptySet(),
            topic = "Ordering food",
            context = null,
            level = "beginner"
        )
        assertTrue(prompt.contains("AI English tutor"))
        assertTrue(prompt.contains("beginner"))
        assertTrue(prompt.contains("Ordering food"))
        assertTrue(prompt.contains("Equinox"))
        assertTrue(prompt.contains("never claim a native Indian English accent", ignoreCase = true))
    }

    @Test
    fun errorMapperProducesDistinctTypedErrors() {
        assertEquals(TutorError.Offline, SpeakXTutorService.mapExceptionToTutorError(IOException("no route")))
        assertEquals(TutorError.AppCheckFailed, SpeakXTutorService.mapExceptionToTutorError(RuntimeException("Invalid App Check token")))
        assertEquals(TutorError.QuotaExceeded, SpeakXTutorService.mapExceptionToTutorError(RuntimeException("HTTP 429 RESOURCE_EXHAUSTED")))
        assertEquals(TutorError.Timeout, SpeakXTutorService.mapExceptionToTutorError(RuntimeException("deadline exceeded")))
        assertEquals(TutorError.ModelError, SpeakXTutorService.mapExceptionToTutorError(RuntimeException("unexpected failure")))
        assertTrue(TutorError.Offline.retryable)
        assertFalse(TutorError.AppCheckFailed.retryable)
        assertFalse(TutorError.SignedOut.retryable)
    }
}
