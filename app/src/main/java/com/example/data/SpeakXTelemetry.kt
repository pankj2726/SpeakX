package com.example.data

import com.example.model.UserProfile

/**
 * Privacy-gated telemetry logger implementing Section 10.4 (Event Taxonomy) and
 * Section 10.7 (Under-18 analytics prohibition).
 *
 * Rules enforced in code:
 * 1. Zero events are emitted when `analyticsOptIn == false` OR `isMinor == true`.
 * 2. Only events and categorical/bucketed parameter keys defined in Section 10.4 are accepted.
 * 3. Names, emails, raw scores, transcripts, free text, and PII are never accepted or emitted.
 */
class SpeakXTelemetry(
    private val sink: (eventName: String, params: Map<String, String>) -> Unit = { _, _ -> }
) {

    data class ConsentSnapshot(
        val analyticsOptIn: Boolean,
        val isMinor: Boolean
    ) {
        fun allowsAnalytics(): Boolean = analyticsOptIn && !isMinor
    }

    fun logSessionStarted(
        profile: UserProfile,
        sessionType: String,
        plannedMinutes: Int
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "session_started",
        params = mapOf(
            "session_type" to sanitizeToken(sessionType, "CONVERSATION"),
            "length_bucket" to minuteBucket(plannedMinutes),
            "tone_persona" to sanitizeToken(profile.persona, "FRIENDLY_COACH"),
            "accent_target" to sanitizeToken(profile.accentTarget, "INDIAN_ENGLISH")
        )
    )

    fun logSessionCompleted(
        profile: UserProfile,
        sessionType: String,
        durationSeconds: Int,
        intelligibilityScore: Int
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "session_completed",
        params = mapOf(
            "session_type" to sanitizeToken(sessionType, "CONVERSATION"),
            "duration_bucket" to durationBucket(durationSeconds),
            "intelligibility_band" to scoreBand(intelligibilityScore)
        )
    )

    fun logSessionAbandoned(
        profile: UserProfile,
        sessionType: String,
        stage: String,
        reasonCode: String
    ): Boolean {
        val safeStage = stage.lowercase().let {
            if (it in ALLOWED_ABANDON_STAGES) it else "core"
        }
        return emitIfAllowed(
            consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
            eventName = "session_abandoned",
            params = mapOf(
                "session_type" to sanitizeToken(sessionType, "CONVERSATION"),
                "stage" to safeStage,
                "reason_code" to sanitizeToken(reasonCode, "USER_EXIT")
            )
        )
    }

    fun logLessonCompleted(
        profile: UserProfile,
        register: String,
        level: String,
        lessonVersion: String = "v1"
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "lesson_completed",
        params = mapOf(
            "register" to sanitizeToken(register, "BUSINESS"),
            "level" to sanitizeToken(level, "B1"),
            "lesson_version" to sanitizeToken(lessonVersion, "v1")
        )
    )

    fun logGameCompleted(
        profile: UserProfile,
        gameId: String,
        rounds: Int,
        accuracyPercent: Int
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "game_completed",
        params = mapOf(
            "game_id" to sanitizeToken(gameId, "UNKNOWN"),
            "rounds" to rounds.coerceIn(1, 50).toString(),
            "accuracy_band" to scoreBand(accuracyPercent)
        )
    )

    fun logDailyPlanCompleted(
        profile: UserProfile,
        tasksDone: Int,
        tasksTotal: Int
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "daily_plan_completed",
        params = mapOf(
            "tasks_done" to tasksDone.coerceIn(0, 10).toString(),
            "tasks_total" to tasksTotal.coerceIn(1, 10).toString()
        )
    )

    fun logPaywallViewed(
        profile: UserProfile,
        placement: String,
        planShown: String
    ): Boolean = emitIfAllowed(
        consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
        eventName = "paywall_viewed",
        params = mapOf(
            "placement" to sanitizeToken(placement, "POST_REPORT"),
            "plan_shown" to sanitizeToken(planShown, "FREE")
        )
    )

    fun logVoiceLatencySampled(
        profile: UserProfile,
        stage: String,
        latencyMs: Long
    ): Boolean {
        val bucket = when {
            latencyMs < 1000L -> "<1000"
            latencyMs < 2000L -> "1000_2000"
            latencyMs <= 2500L -> "2000_2500"
            else -> "gt_2500"
        }
        return emitIfAllowed(
            consent = ConsentSnapshot(profile.analyticsOptIn, profile.isMinor),
            eventName = "voice_latency_sampled",
            params = mapOf(
                "stage" to sanitizeToken(stage, "tts").lowercase(),
                "p50_ms_bucket" to bucket
            )
        )
    }

    fun emitRaw(
        consent: ConsentSnapshot,
        eventName: String,
        params: Map<String, String>
    ): Boolean = emitIfAllowed(consent, eventName, params)

    private fun emitIfAllowed(
        consent: ConsentSnapshot,
        eventName: String,
        params: Map<String, String>
    ): Boolean {
        if (!consent.allowsAnalytics()) return false
        val allowedKeys = TAXONOMY[eventName] ?: return false
        if (!params.keys.all { it in allowedKeys }) return false
        sink(eventName, params)
        return true
    }

    companion object {
        private val ALLOWED_ABANDON_STAGES = setOf("setup", "warm-up", "core", "wrap-up")

        val TAXONOMY: Map<String, Set<String>> = mapOf(
            "session_started" to setOf("session_type", "length_bucket", "tone_persona", "accent_target"),
            "session_completed" to setOf("session_type", "duration_bucket", "intelligibility_band"),
            "session_abandoned" to setOf("session_type", "stage", "reason_code"),
            "lesson_completed" to setOf("register", "level", "lesson_version"),
            "game_completed" to setOf("game_id", "rounds", "accuracy_band"),
            "daily_plan_completed" to setOf("tasks_done", "tasks_total"),
            "voice_latency_sampled" to setOf("stage", "p50_ms_bucket"),
            "paywall_viewed" to setOf("placement", "plan_shown"),
            "purchase_completed" to setOf("plan_id", "price_band")
        )

        fun scoreBand(score: Int): String = when {
            score >= 80 -> "high"
            score >= 55 -> "mid"
            else -> "low"
        }

        fun durationBucket(seconds: Int): String = when {
            seconds < 60 -> "lt_1m"
            seconds < 300 -> "1_to_5m"
            seconds < 900 -> "5_to_15m"
            else -> "15m_plus"
        }

        fun minuteBucket(minutes: Int): String = when {
            minutes <= 5 -> "5m"
            minutes <= 10 -> "10m"
            minutes <= 20 -> "20m"
            minutes <= 30 -> "30m"
            else -> "60m"
        }

        private fun sanitizeToken(raw: String, fallback: String): String {
            val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(40)
            return cleaned.ifBlank { fallback }
        }
    }
}
