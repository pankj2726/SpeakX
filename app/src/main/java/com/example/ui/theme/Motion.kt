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
 * Motion tokens aligned with Neo-Brutalist tactile physics and Live Mode state animations.
 */
object Duration {
    /** Press / release travel toward the hard shadow backing (95ms). */
    const val PRESS = 95

    /** Colour and surface changes. */
    const val SURFACE = 160

    /** Expand/collapse, cross-fade, chip & tab transitions. */
    const val STANDARD = 220

    /** Larger arrivals: dialogs, sheets, panels. */
    const val ENTER = 260

    /** Exits are faster than enters. */
    const val EXIT = 160

    /** Message arrival transition. */
    const val MESSAGE = 210

    /** Single orchestrated page-load moment. */
    const val ORCHESTRATED = 420

    /** Thinking beat rhythm. */
    const val BEAT = 540

    /** Conversational turn settle cadence. */
    const val TURN = 860

    /** Looping ambience (orb breathing, audio waves). Frozen under reduced motion. */
    const val AMBIENCE = 2400

    /** Orb breathing cycle. */
    const val ORB_BREATH = 4200
}

object Ease {
    val standard: Easing = FastOutSlowInEasing
    val exit: Easing = FastOutLinearInEasing
    val linear: Easing = LinearEasing
    val settle: Easing = LinearOutSlowInEasing
    val overshoot: Easing = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)
}

data class MotionSpec(
    val durationMillis: Int,
    val easing: Easing
) {
    val isInstant: Boolean get() = durationMillis == 0
}

@Composable
fun motionSpec(
    duration: Int = Duration.STANDARD,
    easing: Easing = Ease.standard
): MotionSpec = if (prefersReducedMotion()) {
    MotionSpec(0, Ease.linear)
} else {
    MotionSpec(duration, easing)
}

@Composable
fun shouldAnimateAmbience(): Boolean = !prefersReducedMotion()

fun MotionSpec.toTween() = tween<Float>(durationMillis = durationMillis, easing = easing)

object SpringTokens {
    val press = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val reveal = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    val progress = spring<Float>(stiffness = 260f)

    val orb = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )
}

val EnterOffset: (Int) -> IntOffset = { IntOffset(0, it) }
