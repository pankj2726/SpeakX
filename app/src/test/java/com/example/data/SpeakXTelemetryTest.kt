package com.example.data

import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakXTelemetryTest {

    @Test
    fun `telemetry blocks all events when analyticsOptIn is false or user is minor`() {
        val captured = mutableListOf<Pair<String, Map<String, String>>>()
        val telemetry = SpeakXTelemetry { event, params -> captured.add(event to params) }

        val optedOutAdult = UserProfile(analyticsOptIn = false, isMinor = false)
        assertFalse(telemetry.logSessionStarted(optedOutAdult, "CONVERSATION", 10))
        assertFalse(telemetry.logLessonCompleted(optedOutAdult, "BUSINESS", "B1"))
        assertFalse(telemetry.logDailyPlanCompleted(optedOutAdult, 3, 3))

        // Even if analyticsOptIn is somehow toggled true on a minor model, minor guard blocks emission.
        val minorWithFlag = UserProfile(analyticsOptIn = true, isMinor = true)
        assertFalse(telemetry.logSessionStarted(minorWithFlag, "CONVERSATION", 10))
        assertFalse(telemetry.logSessionCompleted(minorWithFlag, "CONVERSATION", 180, 88))
        assertFalse(telemetry.logGameCompleted(minorWithFlag, "REGISTER_SORTER", 5, 85))
        assertFalse(telemetry.logPaywallViewed(minorWithFlag, "POST_REPORT", "FREE"))

        assertTrue(captured.isEmpty())
    }

    @Test
    fun `telemetry emits categorical taxonomy events only for opted-in adults`() {
        val captured = mutableListOf<Pair<String, Map<String, String>>>()
        val telemetry = SpeakXTelemetry { event, params -> captured.add(event to params) }
        val optedInAdult = UserProfile(
            displayName = "Aarav Secret Name",
            email = "aarav@example.com",
            analyticsOptIn = true,
            isMinor = false,
            persona = "INTERVIEW_COACH",
            accentTarget = "INDIAN_ENGLISH"
        )

        assertTrue(telemetry.logSessionStarted(optedInAdult, "CONVERSATION", 15))
        assertTrue(telemetry.logSessionCompleted(optedInAdult, "CONVERSATION", 220, 84))
        assertTrue(telemetry.logSessionAbandoned(optedInAdult, "CONVERSATION", "invalid_stage", "MIC_DENIED"))
        assertTrue(telemetry.logLessonCompleted(optedInAdult, "BUSINESS", "B1", "v1"))
        assertTrue(telemetry.logGameCompleted(optedInAdult, "REGISTER_SORTER", 6, 90))
        assertTrue(telemetry.logDailyPlanCompleted(optedInAdult, 3, 3))
        assertTrue(telemetry.logPaywallViewed(optedInAdult, "SETTINGS", "PLUS"))

        assertEquals(7, captured.size)
        val started = captured[0]
        assertEquals("session_started", started.first)
        assertEquals("20m", started.second["length_bucket"])
        assertEquals("INTERVIEW_COACH", started.second["tone_persona"])

        val completed = captured[1]
        assertEquals("session_completed", completed.first)
        assertEquals("1_to_5m", completed.second["duration_bucket"])
        assertEquals("high", completed.second["intelligibility_band"])

        val abandoned = captured[2]
        assertEquals("core", abandoned.second["stage"])

        // Ensure zero PII leaked into emitted parameters
        val flattened = captured.flatMap { it.second.values }.joinToString(" ")
        assertFalse(flattened.contains("Aarav"))
        assertFalse(flattened.contains("aarav@example.com"))
    }

    @Test
    fun `emitRaw rejects unknown events and untaxonomized parameters`() {
        val captured = mutableListOf<Pair<String, Map<String, String>>>()
        val telemetry = SpeakXTelemetry { event, params -> captured.add(event to params) }
        val allowed = SpeakXTelemetry.ConsentSnapshot(analyticsOptIn = true, isMinor = false)

        assertFalse(telemetry.emitRaw(allowed, "custom_rogue_event", mapOf("foo" to "bar")))
        assertFalse(
            telemetry.emitRaw(
                allowed,
                "session_started",
                mapOf("session_type" to "CONVERSATION", "raw_transcript" to "hello")
            )
        )
        assertTrue(
            telemetry.emitRaw(
                allowed,
                "voice_latency_sampled",
                mapOf("stage" to "stt", "p50_ms_bucket" to "lt_1000")
            )
        )
        assertEquals(1, captured.size)
    }
}
