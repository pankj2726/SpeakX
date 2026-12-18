package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden tests for [LiveCallPresenter].
 *
 * Every branch below used to be an untestable `when` block inside
 * `GeminiLiveCallStudioPane`. These tests pin the visible contract — orb mode, headline,
 * button enablement and the screen-reader announcement — so a future styling change cannot
 * silently restore the "microphone looks tappable but is disabled" defect.
 */
class LiveCallPresenterTest {

    private fun present(
        isConnected: Boolean = false,
        isConnecting: Boolean = false,
        isMuted: Boolean = false,
        isAiSpeaking: Boolean = false,
        isUserSpeaking: Boolean = false,
        hasTurns: Boolean = false,
        isGeneratingReport: Boolean = false,
        elapsedSeconds: Int = 0,
        transportError: String? = null,
        actionError: String? = null
    ) = LiveCallPresenter.present(
        coachName = "Kore",
        scenarioTitle = "Job Interview",
        explanationLanguage = "Hinglish",
        elapsedSeconds = elapsedSeconds,
        isConnected = isConnected,
        isConnecting = isConnecting,
        isMuted = isMuted,
        isAiSpeaking = isAiSpeaking,
        isUserSpeaking = isUserSpeaking,
        hasTurns = hasTurns,
        isGeneratingReport = isGeneratingReport,
        transportError = transportError,
        actionError = actionError
    )

    // ---------------------------------------------------------------- Phases

    @Test
    fun `idle state offers a start action and a ready orb`() {
        val ui = present()

        assertEquals(CallPhase.IDLE, ui.phase)
        assertEquals(CallOrbMode.IDLE, ui.orbMode)
        assertTrue("start must be available when idle", ui.canStart)
        assertFalse("nothing to end when idle", ui.canEnd)
        assertFalse("cannot mute a socket that is not open", ui.canMute)
        assertFalse("clock only makes sense during a live call", ui.showClock)
        assertEquals("Direct voice call with Kore", ui.headline)
    }

    @Test
    fun `connecting disables start but keeps end reachable`() {
        val ui = present(isConnecting = true)

        assertEquals(CallPhase.CONNECTING, ui.phase)
        assertEquals(CallOrbMode.CONNECTING, ui.orbMode)
        assertFalse(ui.canStart)
        assertTrue("a stuck handshake must be cancellable", ui.canEnd)
        assertFalse(ui.canMute)
        assertEquals("Connecting to Kore on Gemini 3.1 Flash Live…", ui.headline)
    }

    @Test
    fun `live state exposes clock and every control`() {
        val ui = present(isConnected = true, elapsedSeconds = 142)

        assertEquals(CallPhase.LIVE, ui.phase)
        assertTrue(ui.showClock)
        assertEquals("02:22", ui.clockText)
        assertTrue(ui.canMute)
        assertTrue(ui.canEnd)
    }

    @Test
    fun `transport error surfaces the message and allows a reconnect`() {
        val ui = present(transportError = "Session expired")

        assertEquals(CallPhase.ERROR, ui.phase)
        assertEquals("Session expired", ui.errorMessage)
        assertTrue("the user must be able to retry", ui.canStart)
        assertEquals("Connection lost", ui.headline)
        assertEquals("Connection lost. Session expired", ui.announcement)
    }

    @Test
    fun `action error is surfaced without faking a transport failure`() {
        val ui = present(isConnected = true, actionError = "Grading failed")

        assertEquals("a grading failure must not kill the live phase", CallPhase.LIVE, ui.phase)
        assertEquals("Grading failed", ui.errorMessage)
    }

    // ---------------------------------------------------------------- Orb precedence

    @Test
    fun `muting wins over speaking indicators`() {
        // A muted mic cannot legitimately be "listening to you".
        val ui = present(isConnected = true, isMuted = true, isUserSpeaking = true, isAiSpeaking = true)

        assertEquals(CallOrbMode.MUTED, ui.orbMode)
        assertEquals("Microphone muted", ui.headline)
    }

    @Test
    fun `ai speaking outranks user speaking so barge-in reads correctly`() {
        val ui = present(isConnected = true, isAiSpeaking = true, isUserSpeaking = true)

        assertEquals(CallOrbMode.AI_SPEAKING, ui.orbMode)
        assertTrue(ui.headline.contains("is speaking"))
    }

    @Test
    fun `user speaking is reported when the coach is quiet`() {
        val ui = present(isConnected = true, isUserSpeaking = true)

        assertEquals(CallOrbMode.USER_SPEAKING, ui.orbMode)
        assertEquals("Listening to you…", ui.headline)
    }

    @Test
    fun `quiet live call falls through to listening`() {
        val ui = present(isConnected = true)

        assertEquals(CallOrbMode.LISTENING, ui.orbMode)
        assertEquals("Live with Kore · speak naturally", ui.headline)
    }

    @Test
    fun `speaking flags are ignored before the socket is live`() {
        val ui = present(isConnected = false, isAiSpeaking = true)

        assertEquals(CallOrbMode.IDLE, ui.orbMode)
    }

    // ---------------------------------------------------------------- Labels

    @Test
    fun `end button promises scoring once there is something to score`() {
        assertEquals("End call", present(isConnected = true).endActionLabel)
        assertEquals("End & score", present(isConnected = true, hasTurns = true).endActionLabel)
    }

    @Test
    fun `end button reports progress while the report is generating`() {
        val ui = present(isConnected = true, hasTurns = true, isGeneratingReport = true)
        assertEquals("Scoring your session…", ui.endActionLabel)
    }

    @Test
    fun `mute label flips with state`() {
        assertEquals("Mute", present(isConnected = true).muteActionLabel)
        assertEquals("Unmute", present(isConnected = true, isMuted = true).muteActionLabel)
    }

    // ---------------------------------------------------------------- Accessibility

    @Test
    fun `every phase with meaning produces an announcement`() {
        assertNull("idle is silent by design", present().announcement)
        listOf(
            present(isConnecting = true),
            present(isConnected = true),
            present(isConnected = true, isMuted = true),
            present(isConnected = true, isAiSpeaking = true),
            present(isConnected = true, isUserSpeaking = true),
            present(transportError = "boom")
        ).forEach { ui ->
            assertNotNull("phase ${ui.phase} must announce itself", ui.announcement)
            assertTrue(ui.announcement!!.isNotBlank())
        }
    }

    @Test
    fun `announcements never expose raw enum names to TalkBack`() {
        val ui = present(isConnected = true)
        assertFalse("TalkBack must not read ALL_CAPS enum identifiers", ui.announcement!!.contains("_"))
        assertFalse(ui.headline.contains("LiveConnectionState"))
    }

    // ---------------------------------------------------------------- Clock

    @Test
    fun `clock is zero padded and handles long calls`() {
        assertEquals("00:00", LiveCallPresenter.formatClock(0))
        assertEquals("00:09", LiveCallPresenter.formatClock(9))
        assertEquals("01:00", LiveCallPresenter.formatClock(60))
        assertEquals("59:59", LiveCallPresenter.formatClock(3_599))
        assertEquals("99:59", LiveCallPresenter.formatClock(5_999))
    }

    @Test
    fun `negative elapsed time cannot render a broken clock`() {
        assertEquals("00:00", LiveCallPresenter.formatClock(-42))
    }

    // ---------------------------------------------------------------- Purity

    @Test
    fun `presenter is a pure function of its inputs`() {
        val a = present(isConnected = true, elapsedSeconds = 77, isAiSpeaking = true)
        val b = present(isConnected = true, elapsedSeconds = 77, isAiSpeaking = true)

        assertEquals("identical inputs must yield identical UI state", a, b)
    }
}
