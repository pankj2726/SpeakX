package com.example

import com.example.data.AnchorLanguage
import com.example.data.DriveAppDataSync
import com.example.data.DriveBackupSnapshot
import com.example.data.SavedWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DriveAppDataSyncTest {

    @Test
    fun roundTripsBackupPayloadAndKeepsPointerUnderOneKilobyte() {
        val snap = DriveBackupSnapshot(
            exportedAtMs = 1_766_700_000_000L,
            revision = 3L,
            userId = "uid-alice",
            displayName = "Pankaj",
            anchorLanguage = AnchorLanguage.HINGLISH,
            cefrLevel = "B1",
            dailyMinutes = 15,
            streakDays = 12,
            totalSeconds = 5400,
            totalSessions = 18,
            completedLessons = setOf("c1-l1", "c3-l1", "c12-l6"),
            savedWords = listOf(
                SavedWord(id = "receipt", word = "receipt", ipa = "/rɪˈsiːt/", translation = "रसीद", savedAtMs = 100L)
            ),
            weakTopics = mapOf("Present Perfect" to 2)
        )
        val payload = DriveAppDataSync.buildBackupPayload(snap)
        val parsed = DriveAppDataSync.parseBackupPayload(payload)
        assertEquals(snap.userId, parsed.userId)
        assertEquals(snap.completedLessons, parsed.completedLessons)
        assertEquals("रसीद", parsed.savedWords.single().translation)
        assertEquals(2, parsed.weakTopics["Present Perfect"])

        val pointer = DriveAppDataSync.buildSyncPointer(snap.userId, "drive-file-abc123", snap.revision, payload)
        assertTrue(pointer.fitsPointerBudget())
        assertEquals(64, pointer.sha256.length)
        assertTrue(pointer.sizeBytes > 0)
    }

    @Test
    fun mergeConflictFreeUnionsProgressAndTakesMaxStreak() {
        val local = DriveBackupSnapshot(
            exportedAtMs = 1000L,
            revision = 2L,
            userId = "u1",
            displayName = "Old Name",
            anchorLanguage = AnchorLanguage.HINDI,
            cefrLevel = "A2",
            dailyMinutes = 10,
            streakDays = 7,
            totalSeconds = 2000,
            totalSessions = 5,
            completedLessons = setOf("c1-l1", "c1-l2"),
            savedWords = listOf(SavedWord(id = "a", word = "calm", savedAtMs = 10L)),
            weakTopics = mapOf("Articles" to 3)
        )
        val remote = DriveBackupSnapshot(
            exportedAtMs = 2000L,
            revision = 4L,
            userId = "u1",
            displayName = "Pankaj",
            anchorLanguage = AnchorLanguage.HINGLISH,
            cefrLevel = "B1",
            dailyMinutes = 20,
            streakDays = 4,
            totalSeconds = 3500,
            totalSessions = 9,
            completedLessons = setOf("c1-l2", "c3-l1"),
            savedWords = listOf(SavedWord(id = "b", word = "clarity", savedAtMs = 20L)),
            weakTopics = mapOf("Articles" to 1, "Tenses" to 2)
        )
        val merged = DriveAppDataSync.mergeConflictFree(local, remote)
        assertEquals("Pankaj", merged.displayName)
        assertEquals(AnchorLanguage.HINGLISH, merged.anchorLanguage)
        assertEquals(7, merged.streakDays)
        assertEquals(3500, merged.totalSeconds)
        assertEquals(setOf("c1-l1", "c1-l2", "c3-l1"), merged.completedLessons)
        assertEquals(2, merged.savedWords.size)
        assertEquals(3, merged.weakTopics["Articles"])
        assertEquals(2, merged.weakTopics["Tenses"])
        assertEquals(5L, merged.revision)
    }
}
