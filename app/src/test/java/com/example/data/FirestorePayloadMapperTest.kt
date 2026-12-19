package com.example.data

import com.example.model.FeedbackReport
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestorePayloadMapperTest {

    @Test
    fun `batch and page limits stay safely under Firestore write and read caps`() {
        assertTrue(FirestoreLimits.WRITE_BATCH_LIMIT in 1..500)
        assertTrue(FirestoreLimits.EXPORT_DELETE_PAGE_SIZE in 1..500)
        assertTrue(FirestoreLimits.SAVED_WORDS_PAGE_SIZE <= 50)
        assertTrue(FirestoreLimits.SESSIONS_PAGE_SIZE <= 50)
        assertTrue(FirestoreLimits.FEEDBACK_PAGE_SIZE <= 50)
        assertTrue(FirestoreLimits.SRS_DUE_LIMIT <= 50)
    }

    @Test
    fun `srs and skill doc ids sanitize special characters and enforce length limits`() {
        val card = SrsCardUpsertSpec(
            cardId = "Lesson/Foo Bar!! ${"x".repeat(140)}",
            prompt = "Prompt",
            answer = "Answer",
            explanation = "Tip",
            sourceType = "LESSON"
        )
        val safeCard = card.safeCardId()
        assertTrue(safeCard.length <= 100)
        assertTrue(safeCard.matches(Regex("[a-z0-9_\\-]+")))

        val skill = SkillUpdateSpec(
            register = "INTERVIEW/FORMAL ${"a".repeat(80)}",
            skill = "SPEAKING ${"b".repeat(80)}",
            score = 88
        )
        val safeSkill = skill.skillDocId()
        assertTrue(safeSkill.length <= 120)
        assertTrue(safeSkill.matches(Regex("[a-zA-Z0-9_\\-]+")))
    }

    @Test
    fun `minor safety forced off in consentLogPayload and weakAreas capped to 10`() {
        val consent = FirestorePayloadMapper.consentLogPayload(
            uid = "u1",
            consentVersion = "  ",
            coreAccepted = true,
            isMinor = true,
            storeTranscripts = true,
            analyticsOptIn = true,
            ageConfirmed = true,
            uiLanguage = "HI",
            action = "UNKNOWN"
        )
        assertEquals("v1.0", consent["consentVersion"])
        assertEquals("hi", consent["uiLanguage"])
        assertEquals("PRIVACY_UPDATE", consent["action"])
        assertFalse(consent["storeTranscripts"] as Boolean)
        assertFalse(consent["analyticsOptIn"] as Boolean)

        val xpFields = FirestorePayloadMapper.xpProgressFields(
            nextProfile = UserProfile(totalXp = 99_999_999, streakDays = 20_000, dailyXpEarned = 999),
            newWeakAreas = (1..15).map { "Area $it" }
        )
        assertEquals(10_000_000, xpFields["totalXp"])
        assertEquals(10_000, xpFields["streakDays"])
        assertEquals(300, xpFields["dailyXpEarned"])
        assertEquals(10, (xpFields["weakAreas"] as List<*>).size)
    }

    @Test
    fun `srs and feedback payloads normalize invalid sourceTypes and cap score bounds`() {
        val srs = FirestorePayloadMapper.srsCreatePayload(
            uid = "u1",
            spec = SrsCardUpsertSpec(
                cardId = "c1",
                prompt = "   ",
                answer = "   ",
                explanation = "Helpful explanation",
                sourceType = "INVALID_SOURCE",
                dueNow = false
            ),
            nowMs = 1_000_000L
        )
        assertEquals("LESSON", srs["sourceType"])
        assertEquals("Practice expression", srs["prompt"])
        assertEquals("Practice expression", srs["answer"])
        assertEquals(1_000_000L + SrsScheduler.DAY_MS, srs["dueEpochMs"])

        val fb = FirestorePayloadMapper.feedbackPayload(
            uid = "u1",
            sessionId = "s1",
            title = "",
            feedback = FeedbackReport(
                fluencyScore = 150,
                grammarScore = -10,
                intelligibilityScore = 82,
                registerScore = 91,
                priorityFixes = (1..8).map { "Fix $it" },
                strengths = (1..8).map { "Strength $it" }
            )
        )
        assertEquals("Voice Session", fb["sessionTitle"])
        assertEquals(100, fb["fluencyScore"])
        assertEquals(0, fb["grammarScore"])
        assertEquals(5, (fb["priorityFixes"] as List<*>).size)
        assertEquals(5, (fb["strengths"] as List<*>).size)
    }

    @Test
    fun `friendlyProfileErrorMessage maps permission and network errors without leaking raw codes`() {
        val permMsg = com.example.viewmodel.friendlyProfileErrorMessage(
            "PERMISSION_DENIED: Missing or insufficient permissions."
        )
        assertFalse(permMsg.contains("PERMISSION_DENIED"))
        assertTrue(permMsg.contains("permissions", ignoreCase = true))

        val netMsg = com.example.viewmodel.friendlyProfileErrorMessage("UNAVAILABLE: Unable to resolve host")
        assertFalse(netMsg.contains("UNAVAILABLE"))
        assertTrue(netMsg.contains("internet connection", ignoreCase = true))

        val fallbackMsg = com.example.viewmodel.friendlyProfileErrorMessage("Unexpected failure")
        assertTrue(fallbackMsg.contains("Retry", ignoreCase = true))
    }
}

