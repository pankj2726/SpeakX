package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp

/**
 * Centralized motion specs aligned with SpeakX Prototype-04.
 * Always gate animated transitions behind `LocalReducedMotion.current` or `setupStill()`.
 */
object SxMotion {
    const val SheetEnterMs = 290
    const val PageEnterMs = 350
    const val ChatArriveMs = 330
    const val FlipSunMs = 480
    const val ToastDurationMs = 2600L

    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** Spring replicating CSS `cubic-bezier(.22, 1.28, .36, 1)` overshoot for the Voice/Chat slider. */
    val ModeSliderSpring = spring<Dp>(dampingRatio = 0.68f, stiffness = 360f)

    /** Playful pop spring for mode icons and selection badges. */
    val IconPopSpring = spring<Float>(dampingRatio = 0.56f, stiffness = 420f)
}
