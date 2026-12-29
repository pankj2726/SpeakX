package com.example

import com.example.data.VoiceCoaches
import com.example.ui.components.OrbVoicePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V260VoiceAndRibbonTest {

    @Test
    fun allFourOfficialGeminiVoicesAndTutorIdsAreRegistered() {
        val expectedVoices = listOf("Koda", "Polaris", "Eris", "Equinox")
        assertEquals(expectedVoices, VoiceCoaches.all.map { it.geminiVoice })
        assertEquals(4, VoiceCoaches.all.map { it.tutorId }.distinct().size)
        assertTrue(VoiceCoaches.all.all { it.tutorId.startsWith("speakx-tutor-") })
        assertTrue(VoiceCoaches.all.all { it.accentLocale == "en-GB" })
        assertEquals("Polaris", VoiceCoaches.byId("speakx-tutor-polaris").geminiVoice)
        assertEquals("Eris", VoiceCoaches.byId("eris").geminiVoice)
        // Legacy saved IDs migrate cleanly
        assertEquals("Koda", VoiceCoaches.byId("charon").geminiVoice)
        assertEquals("Eris", VoiceCoaches.byId("kore").geminiVoice)
    }

    @Test
    fun liveVoiceModeIsUnpausedAndEachTutorHasDistinctPalette() {
        assertTrue("ENABLE_PAID_LIVE_VOICE must be true for unpaused live voice releases", BuildConfig.ENABLE_PAID_LIVE_VOICE)
        val palettes = VoiceCoaches.all.map { OrbVoicePalettes.forVoice(it.id) }
        assertEquals(4, palettes.map { it.label }.distinct().size)
        assertEquals(4, palettes.map { it.mid }.distinct().size)
    }
}
