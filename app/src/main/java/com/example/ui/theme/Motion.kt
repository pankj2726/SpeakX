package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset

/**
 * Motion tokens.
 *
 * ## Why a layer instead of inline literals
 *
 * Before this, durations were scattered magic numbers (`260`, `1400`, `780`, `1050`, `24000`) with
 * no shared meaning, and two different screens used `260` for unrelated transitions. That makes
 * the motion system impossible to reason about, impossible to test, and impossible to slow down
 * for reduced-motion users without hunting every call site.
 *
 * ## What the published guidance constrains
 *
 * Anthropic's design skill is unusually specific: motion should **answer a person's action**, not
 * perform at them — *"fade-and-slide-up entrances on each section and hover transitions on every
 * card are the generic default and read as AI-generated"*, while *"motion that answers a person's
 * action (opening, expanding, confirming) is welcome when it shows what changed."*
 *
 * So the durations below are grouped by **function**, not by widget, and the two groups that
 * exist purely to be noticed [Emphasis] are deliberately scarce.
 *
 * ## Reduced motion
 *
 * [MotionSpec] resolves to a **zero-duration** spec when the OS asks for reduced motion. Call
 * sites should always go through [motionSpec] rather than using these constants directly, so a
 * single preference flip disables animation everywhere. Zero duration (not "no animation block")
 * keeps state changes instantaneous but correct.
 */
object Duration {
    /** Press / release feedback. Must feel instantaneous or it reads as lag. */
    const val PRESS = 90

    /** Colour and surface changes. */
    const val SURFACE = 160

    /** The workhorse: expand/collapse, cross-fade, chip state. */
    const val STANDARD = 220

    /** Larger arrivals: dialogs, sheets, panels. */
    const val ENTER = 260

    /** Exits are always faster than enters — leaving should feel immediate. */
    const val EXIT = 160

    /** A single orchestrated page-load moment. Do not chain these. */
    const val ORCHESTRATED = 420

    /**
     * Looping ambience (orb breathing, shimmer sweep).
     *
     * These are the only long durations in the system and they exist to signal *liveness*, not to
     * decorate. They are frozen entirely under reduced motion by [shouldAnimateAmbience].
     */
    const val AMBIENCE = 2400

    /** Orb breathing cycle — slower and calmer than a shimmer. */
    const val ORB_BREATH = 4200
}

/**
 * Easing curves.
 *
 * [standard] matches the Material 3 emphasized decelerate shape; [exit] accelerates out so
 * dismissals feel decisive. [Ease.overshoot] is a gentle spring-like curve used only for the
 * one element allowed to be expressive on a screen.
 */
object Ease {
    /** Entrances and state changes. Decelerates into place. */
    val standard: Easing = FastOutSlowInEasing

    /** Dismissals and removals. */
    val exit: Easing = FastOutLinearInEasing

    /** Small, precise changes (colour, opacity) where any curve would be felt as wobble. */
    val linear: Easing = LinearEasing

    /** Settling after a release — e.g. a card returning to rest. */
    val settle: Easing = LinearOutSlowInEasing

    /** Slight overshoot. Use at most once per screen. */
    val overshoot: Easing = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)
}

/**
 * A resolved animation specification.
 *
 * Exists so reduced motion can be applied uniformly. Rather than branching at every call site,
 * resolve once with [motionSpec] and pass the resulting duration into `tween(...)`.
 */
data class MotionSpec(
    val durationMillis: Int,
    val easing: Easing
) {
    /** True when this spec represents an instant state change. */
    val isInstant: Boolean get() = durationMillis == 0
}

/**
 * Resolve a [MotionSpec] for the current accessibility settings.
 *
 * @param duration token from [Duration]
 * @param easing token from [Ease]
 */
@Composable
fun motionSpec(
    duration: Int = Duration.STANDARD,
    easing: Easing = Ease.standard
): MotionSpec = if (prefersReducedMotion()) {
    MotionSpec(0, Ease.linear)
} else {
    MotionSpec(duration, easing)
}

/**
 * Whether **looping** ambience should run at all.
 *
 * Separate from [motionSpec] because ambience is not a transition: a zero-duration tween would
 * simply snap between two states forever instead of stopping. Callers should skip the animation
 * entirely when this returns false and render a representative static frame.
 */
@Composable
fun shouldAnimateAmbience(): Boolean = !prefersReducedMotion()

/** Convenience: a tween built from a resolved [MotionSpec]. */
fun MotionSpec.toTween() = tween<Float>(durationMillis = durationMillis, easing = easing)

/**
 * Tokenised spring configurations.
 *
 * Springs are used where an interaction is physical and interruptible (drag, flip, orb). They
 * are **not** disabled under reduced motion — a spring is how the element tracks the finger, and
 * removing it would make dragging feel broken. Only the decorative bounce is flattened.
 */
object SpringTokens {
    /** Press detent. No bounce: a control should feel solid, not rubbery. */
    val press = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    /** Card flip / reveal. A little life, still controlled. */
    val reveal = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Progress fill. Slightly stiff so it tracks perceived work without lagging. */
    val progress = spring<Float>(stiffness = 260f)

    /** Orb scale response to voice level. */
    val orb = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )
}

/** Animated vertical entrance offset, expressed as a token. */
val EnterOffset: (Int) -> IntOffset = { IntOffset(0, it) }
