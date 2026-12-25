package com.example

import com.example.data.*
import com.example.voice.WordRecorder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class ProgressTest {
    private val monday = ProgressEngine.Clock("2026-12-21","2026-12-20","2026-12-21")
    @Test fun streakAndWeekRollover() {
        val previous = UserProfile(lastActiveDate = monday.yesterday, streakDays = 3, grammar = 50)
        val today = ProgressEngine.recordActivity(previous, monday, 120, Skill.GRAMMAR, 100, "a1-03")
        val twice = ProgressEngine.recordActivity(today, monday, 40, lessonId = "a1-03")
        assertEquals(4, twice.streakDays)
        assertEquals(2, twice.totalSessions)
        assertEquals(2, ProgressEngine.todayMinutes(twice, monday))
        assertEquals(1, twice.completedLessons.size)
        assertEquals(15, ProgressEngine.weeklyDelta(twice, monday))
        assertEquals(2, ProgressEngine.weekBars(twice, monday, TimeZone.getTimeZone("UTC")).first().minutes)
        assertEquals(0, ProgressEngine.currentStreak(previous.copy(lastActiveDate = "2026-12-18"), monday))
    }
    @Test fun noInventedPronunciationScore() {
        val p = ProgressEngine.recordActivity(UserProfile(), monday, 7, Skill.SPEAKING, null)
        assertEquals(0, p.speaking)
        assertEquals(7, p.totalSeconds)
    }
    @Test fun emptyAndLongSessions() {
        assertEquals(UserProfile(), ProgressEngine.recordActivity(UserProfile(), monday, -1))
        assertEquals(14400, ProgressEngine.recordActivity(UserProfile(), monday, 90000).totalSeconds)
    }
    @Test fun wavHasMonoPcmHeader() {
        val bytes = WordRecorder.toWav(ByteArray(48))
        assertEquals(92, bytes.size)
        val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(16000, data.getInt(24))
        assertEquals(48, data.getInt(40))
    }
    @Test fun clockSkewAndMalformedDatesStaySafe() {
        val futureUser = UserProfile(lastActiveDate = "2026-12-25", streakDays = 9)
        assertEquals(9, ProgressEngine.currentStreak(futureUser, monday))
        assertEquals(9, ProgressEngine.recordActivity(futureUser, monday, 60).streakDays)
        assertEquals("not-a-date", ProgressEngine.mondayOf("not-a-date"))
        assertTrue(ProgressEngine.weekBars(UserProfile(), ProgressEngine.Clock("bad", "bad", "bad")).isEmpty())
    }
}
