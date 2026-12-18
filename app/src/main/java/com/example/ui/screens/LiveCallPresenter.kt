package com.example.ui.screens

/**
 * Coarse call phase. Derived once from `LiveConnectionState` so the Compose tree and the
 * accessibility layer never have to reason about raw transport types.
 */
enum class CallPhase { IDLE, CONNECTING, LIVE, ERROR }

/** Orb animation mode, mirrored into `OrbVisualMode` at the Compose boundary. */
enum class CallOrbMode { IDLE, CONNECTING, AI_SPEAKING, USER_SPEAKING, LISTENING, MUTED }

/**
 * Fully-resolved, presentation-only snapshot of the live call.
 *
 * ## Why a presenter object
 * The original `GeminiLiveCallStudioPane` computed ~10 derived values (orb mode, headline,
 * clock, button enablement, label text) inline in the composable body. Three problems followed:
 *
 *  1. **Untestable state logic.** Every branch of the call matrix (idle → connecting → live →
 *     muted → speaking → error) lived inside a 900-line composable file, so no unit test could
 *     reach it; regressions only surfaced as visual bugs.
 *  2. **Inconsistent a11y strings.** Spoken labels were rebuilt ad-hoc from the same conditionals,
 *     so the screen-reader description drifted from what sighted users saw.
 *  3. **Recomposition churn.** The conditionals re-ran on every streaming caption update.
 *
 * [LiveCallPresenter.present] is a pure function: same inputs ⇒ same output, no Compose, no
 * Android, no clock. It is the single source of truth for *what the user sees, what the
 * screen reader says, and what is tappable*, which makes the whole matrix golden-testable.
 */
data class LiveCallUi(
    val phase: CallPhase,
    val orbMode: CallOrbMode,
    val coachName: String,
    val headline: String,
    /** Secondary line: voice role / scenario / explanation language. */
    val subline: String,
    val clockText: String,
    val showClock: Boolean,
    val canStart: Boolean,
    val canMute: Boolean,
    val canEnd: Boolean,
    val canType: Boolean,
    val isMuted: Boolean,
    val endActionLabel: String,
    val muteActionLabel: String,
    /** Politeness-ready announcement for assistive tech; null when nothing changed meaningfully. */
    val announcement: String?,
    val errorMessage: String?
)

object LiveCallPresenter {

    fun formatClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%02d:%02d".format(mins, secs)
    }

    /**
     * @param isConnected transport reports an active session
     * @param isConnecting transport reports an in-progress handshake
     * @param transportError message from the transport layer, if the session died
     * @param actionError message from the ViewModel (grading/send failures)
     */
    fun present(
        coachName: String,
        scenarioTitle: String,
        explanationLanguage: String,
        elapsedSeconds: Int,
        isConnected: Boolean,
        isConnecting: Boolean,
        isMuted: Boolean,
        isAiSpeaking: Boolean,
        isUserSpeaking: Boolean,
        hasTurns: Boolean,
        isGeneratingReport: Boolean,
        transportError: String? = null,
        actionError: String? = null,
        aiModelLabel: String = "Gemini 3.1 Flash Live"
    ): LiveCallUi {
        val phase = when {
            transportError != null -> CallPhase.ERROR
            isConnecting -> CallPhase.CONNECTING
            isConnected -> CallPhase.LIVE
            else -> CallPhase.IDLE
        }

        // Precedence is deliberate and must match the orb's visual language:
        // muted wins over speaking (a muted mic cannot be "listening to you"),
        // and the AI takes precedence over the user so barge-in reads correctly.
        val orbMode = when {
            phase == CallPhase.CONNECTING -> CallOrbMode.CONNECTING
            phase != CallPhase.LIVE -> CallOrbMode.IDLE
            isMuted -> CallOrbMode.MUTED
            isAiSpeaking -> CallOrbMode.AI_SPEAKING
            isUserSpeaking -> CallOrbMode.USER_SPEAKING
            else -> CallOrbMode.LISTENING
        }

        val headline = when {
            phase == CallPhase.ERROR -> "Connection lost"
            phase == CallPhase.CONNECTING -> "Connecting to $coachName on $aiModelLabel…"
            phase == CallPhase.LIVE && isMuted -> "Microphone muted"
            phase == CallPhase.LIVE && isAiSpeaking -> "$coachName is speaking · interrupt anytime"
            phase == CallPhase.LIVE && isUserSpeaking -> "Listening to you…"
            phase == CallPhase.LIVE -> "Live with $coachName · speak naturally"
            else -> "Direct voice call with $coachName"
        }

        val announcement = when {
            phase == CallPhase.ERROR -> transportError?.let { "Connection lost. $it" }
            phase == CallPhase.CONNECTING -> "Connecting to $coachName"
            phase == CallPhase.LIVE && isMuted -> "Microphone muted"
            phase == CallPhase.LIVE && isAiSpeaking -> "$coachName is speaking"
            phase == CallPhase.LIVE && isUserSpeaking -> "Listening to you"
            phase == CallPhase.LIVE -> "Connected to $coachName"
            else -> null
        }

        val isLive = phase == CallPhase.LIVE
        val endLabel = when {
            isGeneratingReport -> "Scoring your session…"
            hasTurns -> "End & score"
            else -> "End call"
        }

        return LiveCallUi(
            phase = phase,
            orbMode = orbMode,
            coachName = coachName,
            headline = headline,
            subline = "$aiModelLabel · $scenarioTitle · $explanationLanguage",
            clockText = formatClock(elapsedSeconds),
            showClock = isLive,
            canStart = phase == CallPhase.IDLE || phase == CallPhase.ERROR,
            // Mute is only meaningful on a live socket; previously it looked tappable while
            // disabled, so taps silently did nothing (WCAG 3.2.4 / NN "dead control").
            canMute = isLive,
            canEnd = isLive || phase == CallPhase.CONNECTING,
            canType = true,
            isMuted = isMuted,
            endActionLabel = endLabel,
            muteActionLabel = if (isMuted) "Unmute" else "Mute",
            announcement = announcement,
            errorMessage = transportError ?: actionError
        )
    }
}
