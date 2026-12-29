package com.example

import com.example.data.VoiceCoaches
import com.example.ui.components.OrbVoicePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V260VoiceAndRibbonTest {

    @Test
    fun allEightOfficialGeminiVoicesAndTutorIdsAreRegistered() {
        val expectedVoices = listOf("Kore", "Aoede", "Charon", "Puck", "Zephyr", "Leda", "Fenrir", "Orus")
        assertEquals(expectedVoices, VoiceCoaches.all.map { it.geminiVoice })
        assertEquals(8, VoiceCoaches.all.map { it.tutorId }.distinct().size)
        assertTrue(VoiceCoaches.all.all { it.tutorId.startsWith("speakx-tutor-") })
        assertTrue(VoiceCoaches.all.all { it.accentLocale == "en-IN" })
        // Lookup by tutorId works cleanly
        assertEquals("Orus", VoiceCoaches.byId("speakx-tutor-orus").geminiVoice)
        assertEquals("Zephyr", VoiceCoaches.byId("zephyr").geminiVoice)
    }

    @Test
    fun liveVoiceModeIsUnpausedAndEachTutorHasDistinctPalette() {
        assertTrue("ENABLE_PAID_LIVE_VOICE must be true for unpaused live voice releases", BuildConfig.ENABLE_PAID_LIVE_VOICE)
        val palettes = VoiceCoaches.all.map { OrbVoicePalettes.forVoice(it.id) }
        assertEquals(8, palettes.map { it.label }.distinct().size)
        assertEquals(8, palettes.map { it.mid }.distinct().size)
    }
}
