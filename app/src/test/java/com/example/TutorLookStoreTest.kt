package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.GeminiVoiceId
import com.example.data.TutorLook
import com.example.data.TutorLookStore
import com.example.data.VoiceCoaches
import com.example.ui.theme.Sx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TutorLookStoreTest {

    @Before
    fun setUp() {
        TutorLookStore.resetForTest()
    }

    @Test
    fun allLooksAreUniqueAndUseCleanLabels() {
        val entries = TutorLook.entries
        assertEquals(6, entries.size)
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertEquals(TutorLook.CLASSIC_ORB, TutorLook.fromId(null))
        assertEquals(TutorLook.CLASSIC_ORB, TutorLook.fromId("unknown_look"))
        assertTrue(entries.any { it.label == "Gentleman" })
        assertTrue(entries.none { it.label.contains("Gentraingle", ignoreCase = true) })
    }

    @Test
    fun lookPersistenceDoesNotAlterLockedFourVoiceRoster() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        TutorLookStore.ensureLoaded(app)
        assertEquals(TutorLook.CLASSIC_ORB, TutorLookStore.get("koda"))

        TutorLookStore.set(app, "koda", TutorLook.HEART)
        TutorLookStore.set(app, "polaris", TutorLook.GENTLEMAN)
        TutorLookStore.set(app, "eris", TutorLook.FROG)
        TutorLookStore.set(app, "equinox", TutorLook.MUSIC_LOVER)

        // Reset cache to verify SharedPreferences durability
        TutorLookStore.resetForTest()
        TutorLookStore.ensureLoaded(app)

        assertEquals(TutorLook.HEART, TutorLookStore.get("koda"))
        assertEquals(TutorLook.GENTLEMAN, TutorLookStore.get("polaris"))
        assertEquals(TutorLook.FROG, TutorLookStore.get("eris"))
        assertEquals(TutorLook.MUSIC_LOVER, TutorLookStore.get("equinox"))

        // Locked 4-voice roster remains untouched
        assertEquals(listOf("Koda", "Polaris", "Eris", "Equinox"), GeminiVoiceId.entries.map { it.modelVoiceName })
        assertEquals(4, VoiceCoaches.all.size)
    }

    @Test
    fun allFourTutorsHaveDistinctAccentTones() {
        val tones = GeminiVoiceId.entries.map { Sx.tutorAccent(it.coachId).tone }.toSet()
        assertEquals(4, tones.size)
        assertNotEquals(Sx.tutorAccent("koda").wash, Sx.tutorAccent("polaris").wash)
    }
}
