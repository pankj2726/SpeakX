package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable zero-allocation scratch buffer for organic harmonic glass membranes
 * inspired by https://pin.it/wnCarNH5N ("Breathing Orb Animation") on pure #FFFFFF.
 */
internal class BreathingOrbPaths(val segments: Int = 72) {
    val outer = Path()
    val secondary = Path()
    val innerRim = Path()
    val cosTable = FloatArray(segments)
    val sinTable = FloatArray(segments)
    val angles = FloatArray(segments)

    init {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a = i * step
            angles[i] = a
            cosTable[i] = cos(a)
            sinTable[i] = sin(a)
        }
    }

    fun buildMembrane(
        target: Path,
        cx: Float,
        cy: Float,
        baseRadius: Float,
        phase: Float,
        wobbleAmp: Float,
        freqA: Float,
        freqB: Float,
        phaseShift: Float
    ) {
        target.reset()
        var firstX = 0f
        var firstY = 0f
        for (i in 0 until segments) {
            val a = angles[i]
            val wave = sin(a * freqA + phase + phaseShift) * 0.62f +
                cos(a * freqB - phase * 1.3f + phaseShift * 0.7f) * 0.38f
            val r = baseRadius * (1f + wave * wobbleAmp)
            val x = cx + cosTable[i] * r
            val y = cy + sinTable[i] * r
            if (i == 0) {
                firstX = x
                firstY = y
                target.moveTo(x, y)
            } else {
                target.lineTo(x, y)
            }
        }
        target.close()
        // Prevent unused warning on older lint checks while keeping closed contour crisp
        if (firstX.isNaN() || firstY.isNaN()) return
    }
}

internal fun DrawScope.drawIridescentBreathingOrb(
    paths: BreathingOrbPaths,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean,
    showFloorShadow: Boolean,
    coreColorSet: List<Color> // [cyan, sky/blue, violet, magenta, pink, rose]
) {
    val minDim = size.minDimension
    val cx = center.x
    // Lift sphere slightly when floor shadow is drawn so the studio shadow sits beneath it
    val cy = if (showFloorShadow) size.height * 0.46f else center.y
    val effEnergy = if (reducedMotion) 0f else energy.coerceIn(0f, 1f)
    val breathe = if (reducedMotion) 1f else 1f + sin(phase * 1.0f) * (0.028f + 0.030f * effEnergy)
    val baseR = minDim * (if (showFloorShadow) 0.365f else 0.415f) * breathe
    val wobble = if (reducedMotion) 0.012f else 0.018f + 0.032f * effEnergy

    // 1. Delicate studio floor shadow anchored on pure #FFFFFF (pin.it/wnCarNH5N)
    if (showFloorShadow) {
        val shadowScale = 1f - (breathe - 1f) * 1.8f
        val shadowW = minDim * 0.46f * shadowScale
        val shadowH = minDim * 0.068f * shadowScale
        val shadowY = cy + baseR * 1.24f
        drawOval(
            brush = Brush.radialGradient(
                0.0f to Sx.IrisShadow.copy(alpha = if (isMuted) 0.16f else 0.34f),
                0.55f to Sx.IrisShadow.copy(alpha = if (isMuted) 0.08f else 0.16f),
                1.0f to Color.Transparent,
                center = Offset(cx, shadowY),
                radius = shadowW * 0.52f
            ),
            topLeft = Offset(cx - shadowW * 0.5f, shadowY - shadowH * 0.5f),
            size = Size(shadowW, shadowH)
        )
    }

    // 2. Ultra-faint outer halo so white canvas stays pure #FFFFFF (never grayed out)
    if (!isMuted) {
        drawCircle(
            brush = Brush.radialGradient(
                0.45f to Sx.IrisHaloBlue.copy(alpha = 0.24f + 0.10f * effEnergy),
                0.76f to Sx.IrisHaloPink.copy(alpha = 0.16f + 0.08f * effEnergy),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = baseR * 1.36f
            ),
            radius = baseR * 1.36f,
            center = Offset(cx, cy)
        )
    }

    // 3. Build concentric organic undulating glass membranes
    paths.buildMembrane(paths.outer, cx, cy, baseR, phase, wobble, 3f, 5f, 0f)
    paths.buildMembrane(paths.secondary, cx, cy, baseR * 1.032f, -phase * 0.8f, wobble * 1.25f, 4f, 2f, 1.15f)
    paths.buildMembrane(paths.innerRim, cx, cy, baseR * 0.84f, phase * 1.15f, wobble * 0.72f, 3f, 4f, 2.3f)

    // 4. Translucent outer refracted caustic membrane behind the main sphere
    drawPath(
        path = paths.secondary,
        brush = Brush.sweepGradient(
            0.00f to coreColorSet[0].copy(alpha = if (isMuted) 0.18f else 0.30f),
            0.22f to coreColorSet[2].copy(alpha = if (isMuted) 0.16f else 0.28f),
            0.48f to coreColorSet[4].copy(alpha = if (isMuted) 0.16f else 0.26f),
            0.75f to coreColorSet[1].copy(alpha = if (isMuted) 0.14f else 0.28f),
            1.00f to coreColorSet[0].copy(alpha = if (isMuted) 0.18f else 0.30f),
            center = Offset(cx, cy)
        )
    )

    // 5. Main translucent soap-bubble volume clipped to undulating outer membrane
    clipPath(paths.outer) {
        // Frosted translucent base shell gradient
        drawCircle(
            brush = Brush.linearGradient(
                colors = if (isMuted) {
                    listOf(Sx.LiveSurface, Sx.IrisMutedLobe.copy(alpha = 0.78f), Sx.IrisMutedRim.copy(alpha = 0.55f))
                } else {
                    listOf(
                        Sx.IrisBlush.copy(alpha = 0.92f),
                        coreColorSet[2].copy(alpha = 0.62f),
                        coreColorSet[1].copy(alpha = 0.68f)
                    )
                },
                start = Offset(cx - baseR * 0.85f, cy - baseR * 0.85f),
                end = Offset(cx + baseR * 0.85f, cy + baseR * 0.85f)
            ),
            radius = baseR * 1.15f,
            center = Offset(cx, cy)
        )

        // Drifting volumetric plasma gradient lobes inside the glass sphere
        val lobeAlpha = if (isMuted) 0.22f else (0.58f + 0.26f * effEnergy).coerceIn(0.54f, 0.84f)
        val drift = if (reducedMotion) 0f else phase

        // Lobe A — Warm Magenta / Orchid swirling across upper-right
        val ax = cx + cos(drift * 0.9f + 0.6f) * baseR * 0.34f
        val ay = cy + sin(drift * 1.1f + 0.2f) * baseR * 0.30f
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to coreColorSet[3].copy(alpha = lobeAlpha),
                0.55f to coreColorSet[4].copy(alpha = lobeAlpha * 0.62f),
                1.0f to Color.Transparent,
                center = Offset(ax, ay),
                radius = baseR * 0.88f
            ),
            radius = baseR * 0.88f,
            center = Offset(ax, ay)
        )

        // Lobe B — Ice Cyan / Aqua sweep across lower-left
        val bx = cx - cos(drift * 0.75f + 1.4f) * baseR * 0.38f
        val by = cy + sin(drift * 0.95f + 2.2f) * baseR * 0.34f
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to coreColorSet[0].copy(alpha = lobeAlpha * 0.96f),
                0.58f to coreColorSet[1].copy(alpha = lobeAlpha * 0.56f),
                1.0f to Color.Transparent,
                center = Offset(bx, by),
                radius = baseR * 0.90f
            ),
            radius = baseR * 0.90f,
            center = Offset(bx, by)
        )

        // Lobe C — Deep Violet / Indigo volumetric anchor lower-right
        val dx = cx + cos(drift * 0.65f + 3.4f) * baseR * 0.30f
        val dy = cy - sin(drift * 0.85f + 1.1f) * baseR * 0.34f
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to coreColorSet[2].copy(alpha = lobeAlpha * 0.90f),
                0.60f to coreColorSet[1].copy(alpha = lobeAlpha * 0.42f),
                1.0f to Color.Transparent,
                center = Offset(dx, dy),
                radius = baseR * 0.80f
            ),
            radius = baseR * 0.80f,
            center = Offset(dx, dy)
        )

        // Inner caustic frosted glass dome ring
        drawPath(
            path = paths.innerRim,
            color = Sx.White.copy(alpha = if (isMuted) 0.34f else 0.42f),
            style = Stroke(width = (baseR * 0.025f).coerceAtLeast(1.2f))
        )

        // Soft milky off-center specular core (upper-left studio key light)
        val specCenter = Offset(cx - baseR * 0.24f, cy - baseR * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Sx.White.copy(alpha = if (isMuted) 0.68f else 0.82f),
                0.38f to Sx.IrisBlush.copy(alpha = if (isMuted) 0.30f else 0.46f),
                0.78f to Sx.White.copy(alpha = 0.06f),
                1.00f to Color.Transparent,
                center = specCenter,
                radius = baseR * 0.68f
            ),
            radius = baseR * 0.68f,
            center = specCenter
        )

        // Delicate top-left crescent specular highlight reflection
        rotate(degrees = -34f, pivot = Offset(cx, cy)) {
            drawArc(
                color = Sx.White.copy(alpha = if (isMuted) 0.50f else 0.78f),
                startAngle = 212f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(cx - baseR * 0.84f, cy - baseR * 0.84f),
                size = Size(baseR * 1.68f, baseR * 1.68f),
                style = Stroke(width = (baseR * 0.055f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
            )
        }

        // Bottom-right subtle blush rim bounce light
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to coreColorSet[5].copy(alpha = if (isMuted) 0.16f else 0.42f),
                1.0f to Color.Transparent,
                center = Offset(cx + baseR * 0.36f, cy + baseR * 0.42f),
                radius = baseR * 0.54f
            ),
            radius = baseR * 0.54f,
            center = Offset(cx + baseR * 0.36f, cy + baseR * 0.42f)
        )
    }

    // 6. Crisp outer chromatic Fresnel glass rim so the translucent bubble stands out on pure #FFFFFF
    val rimAlpha = if (isMuted) 0.58f else (0.60f + 0.24f * effEnergy).coerceIn(0.58f, 0.84f)
    val rimWidth = (baseR * 0.036f).coerceIn(1.6f, 3.8f)
    drawPath(
        path = paths.outer,
        brush = Brush.sweepGradient(
            0.00f to coreColorSet[0].copy(alpha = rimAlpha),
            0.20f to coreColorSet[1].copy(alpha = rimAlpha),
            0.42f to coreColorSet[2].copy(alpha = rimAlpha),
            0.65f to coreColorSet[3].copy(alpha = rimAlpha),
            0.84f to coreColorSet[4].copy(alpha = rimAlpha),
            1.00f to coreColorSet[0].copy(alpha = rimAlpha),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = rimWidth)
    )

    // 7. Delicate crisp outer filament ribbon echoing the translucent glass ripple
    drawPath(
        path = paths.secondary,
        brush = Brush.sweepGradient(
            0.00f to coreColorSet[4].copy(alpha = if (isMuted) 0.20f else 0.34f),
            0.33f to coreColorSet[0].copy(alpha = if (isMuted) 0.18f else 0.36f),
            0.66f to coreColorSet[2].copy(alpha = if (isMuted) 0.18f else 0.34f),
            1.00f to coreColorSet[4].copy(alpha = if (isMuted) 0.20f else 0.34f),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = (baseR * 0.015f).coerceIn(0.9f, 1.8f))
    )
}

/**
 * Upgraded Tutor Acoustic Element — Translucent Iridescent Breathing Glass Orb
 * inspired by https://pin.it/wnCarNH5N ("Breathing Orb Animation") on pure #FFFFFF.
 */
@Composable
fun SiriMotionOrb(
    isAiSpeaking: Boolean,
    isUserSpeaking: Boolean,
    isThinking: Boolean,
    isMuted: Boolean,
    micLevel: Float = 0f,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    aiLevelProvider: () -> Float = { 0f }
) {
    val paths = remember { BreathingOrbPaths(segments = 72) }
    val transition = rememberInfiniteTransition(label = "iridescent_tutor_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 4400 else 8600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_breath_phase"
    )

    val palette = when {
        isAiSpeaking -> listOf(Sx.IrisCyan, Sx.IrisBlue, Sx.IrisViolet, Sx.IrisMagenta, Sx.IrisPink, Sx.IrisRose)
        isThinking -> listOf(Sx.IrisCyan, Sx.IrisIndigo, Sx.IrisOrchid, Sx.IrisViolet, Sx.IrisSky, Sx.IrisRose)
        isUserSpeaking -> listOf(Sx.IrisAqua, Sx.IrisSky, Sx.IrisIndigo, Sx.IrisOrchid, Sx.IrisPink, Sx.IrisRose)
        else -> listOf(Sx.IrisCyan, Sx.IrisSky, Sx.IrisViolet, Sx.IrisMagenta, Sx.IrisPink, Sx.IrisRose)
    }

    Canvas(modifier = modifier.size(260.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isAiSpeaking -> (0.76f + aiAmp * 0.24f).coerceIn(0.76f, 1.0f)
            isThinking -> 0.50f
            isUserSpeaking -> (0.34f + micLevel * 0.52f).coerceIn(0.34f, 0.72f)
            else -> 0.28f
        }
        drawIridescentBreathingOrb(
            paths = paths,
            phase = if (reducedMotion) 0f else phase,
            energy = energy,
            isMuted = false,
            reducedMotion = reducedMotion,
            showFloorShadow = true,
            coreColorSet = palette
        )
    }
}
