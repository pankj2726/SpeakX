package com.example.data

import com.example.model.CefrLevel
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRulesEngineTest {

    @Test
    fun dailyXpCap_limitsEarnedXpAt300PerDay() {
        val today = ProgressRulesEngine.SimpleDate.of(2026, 6, 15)
        val profile = UserProfile(
            userId = "u1",
            totalXp = 500,
            dailyXpDateKey = today.toString(),
            dailyXpEarned = 270
        )

        val res = ProgressRulesEngine.applySessionCompletion(
            profile = profile,
            rawXp = 80,
            today = today
        )

        assertEquals(30, res.xpAwarded)
        assertTrue(res.cappedByDailyLimit)
        assertEquals(530, res.updatedProfile.totalXp)
        assertEquals(300, res.updatedProfile.dailyXpEarned)
    }

    @Test
    fun weeklyStreakFreeze_savesStreakOncePerIsoWeekWhenOneDayMissed() {
        val monday = ProgressRulesEngine.SimpleDate.of(2026, 6, 15)
        val wednesday = monday.plusDays(2)
        val profile = UserProfile(
            userId = "u1",
            streakDays = 5,
            lastActiveDate = monday.toString(),
            streakFreezeWeekKey = ""
        )

        val saved = ProgressRulesEngine.applySessionCompletion(profile, rawXp = 40, today = wednesday)
        assertTrue(saved.streakFreezeConsumed)
        assertEquals(6, saved.updatedProfile.streakDays)
        assertFalse(ProgressRulesEngine.hasWeeklyFreezeAvailable(saved.updatedProfile, wednesday))

        // Missing another day in the same ISO week resets streak because freeze was already used
        val saturday = wednesday.plusDays(3)
        val mondayTwo = wednesday
        val afterSecondMiss = ProgressRulesEngine.applySessionCompletion(
            saved.updatedProfile.copy(lastActiveDate = mondayTwo.toString()),
            rawXp = 40,
            today = saturday
        )
        assertFalse(afterSecondMiss.streakFreezeConsumed)
        assertEquals(1, afterSecondMiss.updatedProfile.streakDays)
    }

    @Test
    fun cefrAdvancement_requiresXpAndThreeCompletedSessions() {
        val today = ProgressRulesEngine.SimpleDate.of(2026, 6, 15)
        val highXpNewUser = UserProfile(
            userId = "u1",
            cefrLevel = CefrLevel.A1.name,
            totalXp = 400, // already above A2 threshold 300
            sessionsAtCurrentLevel = 1
        )

        val secondSession = ProgressRulesEngine.applySessionCompletion(highXpNewUser, rawXp = 40, today = today)
        assertNull(secondSession.promotedToCefr)
        assertEquals(CefrLevel.A1.name, secondSession.updatedProfile.cefrLevel)
        assertEquals(2, secondSession.updatedProfile.sessionsAtCurrentLevel)

        val thirdSession = ProgressRulesEngine.applySessionCompletion(secondSession.updatedProfile, rawXp = 40, today = today)
        assertEquals(CefrLevel.A2, thirdSession.promotedToCefr)
        assertEquals(CefrLevel.A2.name, thirdSession.updatedProfile.cefrLevel)
        assertEquals(0, thirdSession.updatedProfile.sessionsAtCurrentLevel)
    }
}
