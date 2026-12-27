package com.example

import com.example.data.UserProfile
import com.example.data.UserRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V360DualFirestoreTest {

    @Test
    fun distinctSecondaryIdRejectsBlankAndDuplicates() {
        val primary = "ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759"
        val secondary = "ai-studio-android-speakx-d0194792-c1bc-4b9c-85d8-d4101925569b"
        assertEquals(secondary, UserRepository.distinctSecondaryId(primary, secondary))
        assertNull(UserRepository.distinctSecondaryId(primary, primary))
        assertNull(UserRepository.distinctSecondaryId(primary, "   "))
    }

    @Test
    fun shouldPreferSecondaryOnlyWhenMissingOrStrictlyAhead() {
        val base = UserProfile(
            userId = "u1",
            totalSessions = 3,
            totalSeconds = 600,
            completedLessons = listOf("l1", "l2")
        )
        assertTrue(UserRepository.shouldPreferSecondary(null, base))
        assertFalse(UserRepository.shouldPreferSecondary(base, base))
        assertFalse(UserRepository.shouldPreferSecondary(base, base.copy(totalSessions = 2, completedLessons = listOf("l1"), totalSeconds = 300)))
        assertTrue(UserRepository.shouldPreferSecondary(base, base.copy(totalSessions = 4)))
        assertTrue(UserRepository.shouldPreferSecondary(base, base.copy(completedLessons = listOf("l1", "l2", "l3"))))
        assertTrue(UserRepository.shouldPreferSecondary(base, base.copy(totalSeconds = 900)))
    }
}
