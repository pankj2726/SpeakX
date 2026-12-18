package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakXCatalogTest {

    @Test
    fun `ai model catalog exposes real Gemini models and minimal thinking only on flash lite`() {
        val ids = SpeakXAiModelCatalog.map { it.id }
        assertEquals(
            listOf(
                "gemini-4-hydrogen",
                "gemini-3.5-flash-lite",
                "gemini-3.8-flash",
                "gemini-4-argon"
            ),
            ids
        )
        assertTrue(resolveGeminiAiModel("gemini-3.5-flash-lite").usesMinimalThinking)
        assertFalse(resolveGeminiAiModel("gemini-4-hydrogen").usesMinimalThinking)
        assertFalse(resolveGeminiAiModel("gemini-3.8-flash").usesMinimalThinking)
        assertFalse(resolveGeminiAiModel("gemini-4-argon").usesMinimalThinking)
        assertEquals("gemini-4-hydrogen", resolveGeminiAiModel("unknown").id)
    }

    @Test
    fun `voice catalog exposes all 8 official Gemini voices without fictional persona names`() {
        val ids = SpeakXVoiceCatalog.map { it.id }
        assertEquals(
            listOf("Kore", "Puck", "Aoede", "Charon", "Zephyr", "Orus", "Leda", "Fenrir"),
            ids
        )
        SpeakXVoiceCatalog.forEach { voice ->
            assertEquals(voice.id, voice.name)
            assertEquals(voice.id, voice.geminiVoiceName)
            assertFalse(voice.previewSample.contains("Mira", ignoreCase = true))
            assertTrue(voice.modelLabel.contains("Gemini 3.1"))
        }
        assertEquals("Kore", resolveGeminiVoice("in_priya").id)
        assertEquals("Charon", resolveGeminiVoice("in_arjun").id)
    }

    @Test
    fun `profile avatar catalog and UserProfile helpers resolve cleanly`() {
        assertEquals(8, SpeakXProfileAvatarCatalog.size)
        val profile = UserProfile(
            displayName = "Aarav",
            avatarId = "lion",
            preferredAiModel = "gemini-3.8-flash",
            voiceId = "Zephyr"
        )
        assertEquals("Lion", profile.selectedAvatar().label)
        assertEquals("Gemini 3.8 Flash", profile.selectedAiModel().label)
        assertEquals("Zephyr", profile.selectedVoice().name)
    }
}
