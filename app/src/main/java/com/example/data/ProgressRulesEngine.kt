package com.example.data

import com.example.model.CefrLevel
import com.example.model.UserProfile
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Pure Kotlin habit, XP, Streak Freeze, and CEFR advancement rules engine (Section 4.3).
 * Uses Calendar/GregorianCalendar for full API 24+ compatibility without core library desugaring.
 * - Daily XP cap: 300 XP/day (practice remains unrestricted beyond the cap)
 * - Weekly Streak Freeze: 1 free freeze per ISO week if exactly 1 day was missed
 * - CEFR level-up gate: requires both XP threshold AND >= 3 completed sessions at current level
 */
object ProgressRulesEngine {
    const val DAILY_XP_CAP = 300
    const val MIN_SESSIONS_FOR_CEFR_PROMOTION = 3

    data class SimpleDate(val year: Int, val month: Int, val day: Int) {
        fun plusDays(days: Int): SimpleDate {
            val cal = GregorianCalendar(year, month - 1, day).apply {
                add(Calendar.DAY_OF_MONTH, days)
            }
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun minusDays(days: Int): SimpleDate = plusDays(-days)

        override fun toString(): String =
            "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

        companion object {
            fun of(year: Int, month: Int, day: Int): SimpleDate = SimpleDate(year, month, day)

            fun today(): SimpleDate {
                val cal = Calendar.getInstance()
                return SimpleDate(
                    year = cal.get(Calendar.YEAR),
                    month = cal.get(Calendar.MONTH) + 1,
                    day = cal.get(Calendar.DAY_OF_MONTH)
                )
            }
        }
    }

    data class ProgressUpdateResult(
        val updatedProfile: UserProfile,
        val xpAwarded: Int,
        val cappedByDailyLimit: Boolean,
        val streakFreezeConsumed: Boolean,
        val promotedToCefr: CefrLevel?
    )

    fun todayDateKey(): String = SimpleDate.today().toString()

    fun isoWeekKey(date: SimpleDate): String {
        val cal = GregorianCalendar(date.year, date.month - 1, date.day).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val weekYear = when {
            week == 1 && date.month == 12 -> date.year + 1
            week >= 52 && date.month == 1 -> date.year - 1
            else -> date.year
        }
        return "$weekYear-W${week.toString().padStart(2, '0')}"
    }

    fun applySessionCompletion(
        profile: UserProfile,
        rawXp: Int,
        today: SimpleDate = SimpleDate.today(),
        completedSpeakingSession: Boolean = true
    ): ProgressUpdateResult {
        val todayKey = today.toString()
        val weekKey = isoWeekKey(today)

        val currentDailyXp = if (profile.dailyXpDateKey == todayKey) profile.dailyXpEarned else 0
        val remainingDailyAllowance = (DAILY_XP_CAP - currentDailyXp).coerceAtLeast(0)
        val grantedXp = rawXp.coerceAtLeast(0).coerceAtMost(remainingDailyAllowance)
        val cappedByDailyLimit = rawXp > grantedXp

        val yesterday = today.minusDays(1).toString()
        val twoDaysAgo = today.minusDays(2).toString()
        var freezeConsumed = false
        val nextStreakFreezeWeek = when {
            profile.lastActiveDate == todayKey -> profile.streakFreezeWeekKey
            profile.lastActiveDate == yesterday -> profile.streakFreezeWeekKey
            profile.lastActiveDate == twoDaysAgo &&
                profile.streakDays > 0 &&
                profile.streakFreezeWeekKey != weekKey -> {
                freezeConsumed = true
                weekKey
            }
            else -> profile.streakFreezeWeekKey
        }

        val nextStreak = when {
            profile.lastActiveDate == todayKey -> profile.streakDays.coerceAtLeast(1)
            profile.lastActiveDate == yesterday -> profile.streakDays + 1
            freezeConsumed -> profile.streakDays + 1
            else -> 1
        }

        val nextTotalXp = profile.totalXp + grantedXp
        val nextSessionsAtLevel = if (completedSpeakingSession) {
            profile.sessionsAtCurrentLevel + 1
        } else {
            profile.sessionsAtCurrentLevel
        }

        val currentCefr = profile.cefrEnum()
        val candidateCefr = CefrLevel.fromXp(nextTotalXp, currentCefr)
        val canPromote = candidateCefr.ordinal > currentCefr.ordinal &&
            nextSessionsAtLevel >= MIN_SESSIONS_FOR_CEFR_PROMOTION

        val nextCefr = if (canPromote) {
            // Advance one band cleanly on gate completion
            CefrLevel.entries[(currentCefr.ordinal + 1).coerceAtMost(CefrLevel.entries.lastIndex)]
        } else {
            currentCefr
        }
        val finalSessionsAtLevel = if (canPromote) 0 else nextSessionsAtLevel

        val updated = profile.copy(
            totalXp = nextTotalXp,
            streakDays = nextStreak,
            lastActiveDate = todayKey,
            dailyXpDateKey = todayKey,
            dailyXpEarned = currentDailyXp + grantedXp,
            streakFreezeWeekKey = nextStreakFreezeWeek,
            sessionsAtCurrentLevel = finalSessionsAtLevel,
            cefrLevel = nextCefr.name
        )

        return ProgressUpdateResult(
            updatedProfile = updated,
            xpAwarded = grantedXp,
            cappedByDailyLimit = cappedByDailyLimit,
            streakFreezeConsumed = freezeConsumed,
            promotedToCefr = if (canPromote) nextCefr else null
        )
    }

    fun hasWeeklyFreezeAvailable(profile: UserProfile, today: SimpleDate = SimpleDate.today()): Boolean =
        profile.streakFreezeWeekKey != isoWeekKey(today)
}
