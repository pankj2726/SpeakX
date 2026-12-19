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
    fun `voice catalog exposes the 4 authoritative SpeakX Gemini Live voices`() {
        val ids = SpeakXVoiceCatalog.map { it.id }
        assertEquals(listOf("charon", "kore", "puck", "aoede"), ids)
        assertEquals(listOf("Charon", "Kore", "Puck", "Aoede"), SpeakXVoiceCatalog.map { it.name })
        SpeakXVoiceCatalog.forEach { voice ->
            assertEquals(voice.geminiVoiceName, voice.name)
            assertFalse(voice.previewSample.contains("Mira", ignoreCase = true))
        }
        assertEquals("kore", resolveGeminiVoice("in_priya").id)
        assertEquals("charon", resolveGeminiVoice("in_arjun").id)
        assertEquals("kore", resolveGeminiVoice("Kore").id)
        assertEquals("charon", resolveGeminiVoice("Charon").id)
    }

    @Test
    fun `profile avatar catalog and UserProfile helpers resolve cleanly`() {
        assertEquals(6, SpeakXProfileAvatarCatalog.size)
        val profile = UserProfile(
            displayName = "Aarav",
            avatarId = "lion",
            preferredAiModel = "gemini-3.8-flash",
            voiceId = "Zephyr"
        )
        assertEquals("avatar_male_2", profile.selectedAvatar().id)
        assertEquals("Gemini 3.8 Flash", profile.selectedAiModel().label)
        assertEquals("Aoede", profile.selectedVoice().name)
    }
}
