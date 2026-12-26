package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Pure progress rules behind Home, Progress and Profile. No Android or Firebase types, so the
 * whole file runs in plain JVM unit tests.
 */
object ProgressEngine {

    private const val MAX_DAILY_ENTRIES = 14
    private const val MAX_SESSION_SECONDS = 4 * 60 * 60

    data class DayBar(val label: String, val minutes: Int, val isToday: Boolean)

    data class Clock(val today: String, val yesterday: String, val weekKey: String)

    fun clock(nowMs: Long, zone: TimeZone = TimeZone.getDefault()): Clock {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }
        val cal = Calendar.getInstance(zone, Locale.US).apply { timeInMillis = nowMs }
        val today = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = fmt.format(cal.time)
        return Clock(today, yesterday, mondayOf(today, zone))
    }

    /** Date key of the Monday that starts the week containing [dateKey]. Safe against malformed inputs. */
    fun mondayOf(dateKey: String, zone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = zone
            isLenient = false
        }
        val parsed = runCatching { fmt.parse(dateKey) }.getOrNull() ?: return dateKey
        val cal = Calendar.getInstance(zone, Locale.US).apply { time = parsed }
        val shift = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday -> 0 ... Sunday -> 6
        cal.add(Calendar.DAY_OF_YEAR, -shift)
        return fmt.format(cal.time)
    }

    /** Mean of the skills the learner has actually practised; 0 before any practice. */
    fun overallScore(p: UserProfile): Int {
        val scores = listOf(p.speaking, p.grammar, p.vocabulary).filter { it > 0 }
        return if (scores.isEmpty()) 0 else scores.average().roundToInt()
    }

    fun weeklyDelta(p: UserProfile, clock: Clock): Int =
        if (p.weekKey == clock.weekKey) overallScore(p) - p.weekStartScore else 0

    /** First result sets the score; later results move it 30% of the way (steady, not jumpy). */
    fun blend(current: Int, sessionScore: Int): Int {
        val s = sessionScore.coerceIn(0, 100)
        return if (current <= 0) s else (current * 0.7 + s * 0.3).roundToInt().coerceIn(0, 100)
    }

    fun todayMinutes(p: UserProfile, clock: Clock): Int = (p.daily[clock.today] ?: 0) / 60

    fun remainingMinutes(p: UserProfile, clock: Clock): Int =
        (p.dailyMinutes - todayMinutes(p, clock)).coerceAtLeast(0)

    /** A streak only counts if the learner practised today, yesterday, or clock skewed slightly back. */
    fun currentStreak(p: UserProfile, clock: Clock): Int =
        if (
            p.lastActiveDate == clock.today ||
            p.lastActiveDate == clock.yesterday ||
            (isValidDateKey(p.lastActiveDate) && p.lastActiveDate > clock.today)
        ) p.streakDays else 0

    private fun isValidDateKey(key: String): Boolean =
        key.length == 10 && Regex("\\d{4}-\\d{2}-\\d{2}").matches(key)

    fun totalMinutes(p: UserProfile): Int = p.totalSeconds / 60

    /** Monday-to-Sunday bars for the week that contains today. Safe against malformed week keys. */
    fun weekBars(p: UserProfile, clock: Clock, zone: TimeZone = TimeZone.getDefault()): List<DayBar> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = zone
            isLenient = false
        }
        val parsed = runCatching { fmt.parse(clock.weekKey) }.getOrNull() ?: return emptyList()
        val cal = Calendar.getInstance(zone, Locale.US).apply { time = parsed }
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        return labels.map { label ->
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            DayBar(label, (p.daily[key] ?: 0) / 60, key == clock.today)
        }
    }

    fun levelProgressPercent(p: UserProfile, level: CourseLevel): Int {
        if (level.lessons.isEmpty()) return 0
        val done = level.lessons.count { it.id in p.completedLessons }
        return (done * 100f / level.lessons.size).roundToInt()
    }

    /** The next lesson to continue in [level]; wraps to the first lesson when all are done. */
    fun nextLesson(p: UserProfile, level: CourseLevel): Lesson =
        level.lessons.firstOrNull { it.id !in p.completedLessons } ?: level.lessons.first()

    /**
     * Applies one finished activity: practice time, streak, optional skill score and optional
     * completed lesson. Returns the profile unchanged for empty activities.
     */
    fun recordActivity(
        p: UserProfile,
        clock: Clock,
        seconds: Int,
        skill: Skill? = null,
        score: Int? = null,
        lessonId: String? = null
    ): UserProfile {
        val secs = seconds.coerceIn(0, MAX_SESSION_SECONDS)
        if (secs == 0 && score == null && lessonId == null) return p

        val streak = when {
            p.lastActiveDate == clock.today -> p.streakDays.coerceAtLeast(1)
            isValidDateKey(p.lastActiveDate) && p.lastActiveDate > clock.today -> p.streakDays.coerceAtLeast(1)
            p.lastActiveDate == clock.yesterday -> p.streakDays + 1
            else -> 1
        }
        val newWeek = p.weekKey != clock.weekKey
        val weekStart = if (newWeek) overallScore(p) else p.weekStartScore

        val daily = (p.daily + (clock.today to ((p.daily[clock.today] ?: 0) + secs).coerceAtMost(86400)))
            .toSortedMap()
            .entries
            .toList()
            .takeLast(MAX_DAILY_ENTRIES)
            .associate { it.key to it.value }

        val updated = p.copy(
            streakDays = streak,
            lastActiveDate = clock.today,
            totalSeconds = p.totalSeconds + secs,
            totalSessions = p.totalSessions + 1,
            daily = daily,
            weekKey = clock.weekKey,
            weekStartScore = weekStart,
            completedLessons = if (lessonId != null && lessonId !in p.completedLessons) {
                (p.completedLessons + lessonId).takeLast(200)
            } else {
                p.completedLessons
            }
        )
        if (skill == null || score == null) return updated
        return when (skill) {
            Skill.SPEAKING -> updated.copy(speaking = blend(p.speaking, score))
            Skill.GRAMMAR -> updated.copy(grammar = blend(p.grammar, score))
            Skill.VOCABULARY -> updated.copy(vocabulary = blend(p.vocabulary, score))
        }
    }

    /** Speaking estimate for a live call when no rubric is available: more speech, higher score. */
    fun liveCallScore(learnerWords: Int): Int =
        if (learnerWords <= 0) 0 else (55 + (learnerWords.coerceAtMost(120) * 35) / 120).coerceIn(0, 100)

    /** Same FNV-1a rotation as the backend (`seededChallenge`) so offline and online sets agree. */
    fun seededChallenge(pool: List<ChallengeQuestion>, level: String, dateKey: String, size: Int = 5): List<ChallengeQuestion> {
        if (pool.isEmpty()) return emptyList()
        var h = 2166136261L.toInt()
        for (ch in "$level:$dateKey") {
            h = h xor ch.code
            h *= 16777619
        }
        val start = ((h.toLong() and 0xFFFFFFFFL) % pool.size).toInt()
        return List(minOf(size, pool.size)) { pool[(start + it) % pool.size] }
    }

    fun formatClock(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
