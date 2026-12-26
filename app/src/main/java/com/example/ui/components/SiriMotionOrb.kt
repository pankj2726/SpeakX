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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared glassmorphic multi-harmonic fluid orb painter used by BOTH the Tutor
 * [SiriMotionOrb] and the symmetric Learner [LearnerReactiveOrb] so both sides
 * share one sharp, unmistakable SpeakX acoustic visual language.
 * Zero per-frame Path allocations and zero hardcoded hex colors.
 */
internal fun DrawScope.drawGlassAcousticOrb(
    paths: List<Path>,
    colors: List<Color>,
    rimColor: Color,
    phase: Float,
    pulse: Float,
    energy: Float,
    waveProgress: Float,
    waveCount: Int,
    sparkCount: Int,
    reducedMotion: Boolean,
    radiusFraction: Float = 0.27f
) {
    val c = center
    val minDim = size.minDimension
    val baseR = minDim * radiusFraction * pulse

    // 1. Expanding outer acoustic sound-wave ripples (vividly visible when speaking)
    if (energy > 0.30f && waveCount > 0) {
        val maxRingR = minDim * 0.49f
        for (i in 0 until waveCount) {
            val t = if (reducedMotion) {
                (i + 1f) / (waveCount + 1f)
            } else {
                (waveProgress + i.toFloat() / waveCount) % 1f
            }
            val ringR = baseR * 1.04f + (maxRingR - baseR * 1.04f) * t
            val fade = (1f - t) * (1f - t)
            val strokeAlpha = (0.16f + 0.42f * energy) * fade
            drawCircle(
                color = colors.first().copy(alpha = strokeAlpha.coerceIn(0f, 0.55f)),
                radius = ringR,
                center = c,
                style = Stroke(width = (2.2.dp.toPx() * (1f - t * 0.55f)).coerceAtLeast(0.8.dp.toPx()))
            )
            // Subtle inner secondary echo arc for crispness
            if (i == 0 && !reducedMotion && energy > 0.55f) {
                drawCircle(
                    color = Sx.OrbSpark.copy(alpha = (0.28f * fade).coerceIn(0f, 0.35f)),
                    radius = (ringR * 0.96f).coerceAtLeast(baseR),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }

    // 2. Ambient luminous halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                colors.first().copy(alpha = (0.18f + 0.24f * energy).coerceIn(0f, 0.45f)),
                colors.last().copy(alpha = (0.06f + 0.08f * energy).coerceIn(0f, 0.16f)),
                Color.Transparent
            ),
            center = c,
            radius = minDim * 0.48f
        ),
        radius = minDim * 0.48f,
        center = c
    )

    // 3. Sharp dark-depth outer anchor ring so orb reads crisply on warm paper (#F9F9F7)
    drawCircle(
        color = rimColor.copy(alpha = (0.18f + 0.22f * energy).coerceIn(0f, 0.42f)),
        radius = baseR * 1.07f,
        center = c,
        style = Stroke(width = 1.25.dp.toPx())
    )

    // 4. Layered morphing multi-harmonic liquid ribbons
    val steps = 84
    val twoPi = (2.0 * PI).toFloat()
    val sweepColors = colors + colors.first()
    for (layer in paths.indices) {
        val path = paths[layer]
        path.reset()
        val freq = 3 + layer
        val layerScale = 1f - layer * 0.045f
        val amp = baseR * (0.035f + 0.095f * energy) * (1f - layer * 0.14f)
        val layerPhase = phase * (if (layer % 2 == 0) 1f else -1.25f) + layer * 1.2f
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * twoPi
            val harmonic = if (reducedMotion) {
                0f
            } else {
                sin(theta * freq + layerPhase) * amp +
                    cos(theta * (freq + 1) - layerPhase * 0.8f) * (amp * 0.42f) +
                    sin(theta * 2f + phase * 1.6f) * (amp * 0.22f)
            }
            val r = baseR * layerScale + harmonic
            val x = c.x + cos(theta) * r
            val y = c.y + sin(theta) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val fillAlpha = when (layer) {
            0 -> 0.92f
            1 -> 0.42f
            2 -> 0.28f
            else -> 0.18f
        }
        drawPath(
            path = path,
            brush = Brush.sweepGradient(colors = sweepColors, center = c),
            alpha = fillAlpha
        )
        // Sharp specular contour line on each ribbon for crisp glass definition
        drawPath(
            path = path,
            color = if (layer == 0) Sx.White.copy(alpha = 0.72f) else rimColor.copy(alpha = 0.32f - layer * 0.05f),
            style = Stroke(width = (if (layer == 0) 1.75.dp else 1.0.dp).toPx())
        )
    }

    // 5. Inner deep-glass bevel & luminous swirling core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Sx.OrbDepth.copy(alpha = 0.26f)),
            center = c,
            radius = baseR * 0.98f
        ),
        radius = baseR * 0.98f,
        center = c
    )
    val swirlOffset = Offset(
        c.x + cos(phase * 0.9f) * baseR * 0.20f,
        c.y + sin(phase * 0.7f) * baseR * 0.20f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Sx.White.copy(alpha = 0.80f),
                Sx.OrbIce.copy(alpha = 0.28f),
                Color.Transparent
            ),
            center = swirlOffset,
            radius = baseR * 0.68f
        ),
        radius = baseR * 0.68f,
        center = c
    )

    // 6. Sharp acoustic equalizer arc segments inside orb core when speaking
    if (energy > 0.38f && !reducedMotion) {
        val barCount = 12
        val span = baseR * 0.92f
        val startX = c.x - span / 2f
        val stepX = span / (barCount - 1)
        for (i in 0 until barCount) {
            val env = sin((i.toFloat() / (barCount - 1)) * PI.toFloat())
            val wave = 0.35f + 0.65f * kotlin.math.abs(sin(phase * 2.4f + i * 0.62f))
            val halfH = (baseR * 0.28f * env * wave * energy).coerceAtLeast(1.5.dp.toPx())
            val x = startX + i * stepX
            drawLine(
                color = Sx.White.copy(alpha = (0.45f + 0.45f * env).coerceIn(0f, 0.92f)),
                start = Offset(x, c.y - halfH),
                end = Offset(x, c.y + halfH),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // 7. Subtle orbiting micro-sparks around the orb perimeter during speech
    if (sparkCount > 0 && energy > 0.40f && !reducedMotion) {
        for (i in 0 until sparkCount) {
            val angle = phase * (if (i % 2 == 0) 0.75f else -0.55f) + i * (twoPi / sparkCount)
            val orbitR = baseR * (1.16f + 0.08f * sin(phase * 1.8f + i * 1.3f))
            val sparkPos = Offset(c.x + cos(angle) * orbitR, c.y + sin(angle) * orbitR)
            val dotR = (1.6f + 1.4f * energy).dp.toPx() * (if (i % 2 == 0) 1f else 0.7f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = 0.75f * energy.coerceAtMost(1f)),
                radius = dotR,
                center = sparkPos
            )
        }
    }

    // 8. Top-left crisp glass specular crescent dot
    drawCircle(
        color = Sx.White.copy(alpha = 0.55f),
        radius = baseR * 0.11f,
        center = Offset(c.x - baseR * 0.34f, c.y - baseR * 0.34f)
    )
}

/**
 * Upgraded sharp, detailed Siri / ChatGPT-style fluid acoustic motion orb for the Tutor (#16).
 * Displays vivid expanding wave rings, multi-harmonic ribbons, internal acoustic equalizer bars,
 * and orbiting micro-sparks whenever the Tutor speaks.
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
    val paths = remember { List(4) { Path() } }
    val activeSpeech = isAiSpeaking || isUserSpeaking
    val transition = rememberInfiniteTransition(label = "siri_tutor_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (activeSpeech) 2100 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tutor_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 780 else 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tutor_pulse"
    )
    val waveProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 1400 else 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tutor_wave"
    )

    val coreColors = when {
        isAiSpeaking -> listOf(Sx.OrbRim, Sx.OrbViolet, Sx.OrbCoral, Sx.OrbCyan)
        isThinking -> listOf(Sx.OrbPeriwinkle, Sx.OrbViolet, Sx.OrbCyan)
        isUserSpeaking -> listOf(Sx.Blue, Sx.OrbTeal, Sx.OrbPeriwinkle)
        else -> listOf(Sx.Blue, Sx.OrbCyan, Sx.OrbIndigo)
    }
    val rimColor = when {
        isAiSpeaking -> Sx.OrbViolet
        isThinking -> Sx.OrbIndigo
        else -> Sx.OrbRim
    }

    Canvas(modifier = modifier.size(236.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isAiSpeaking -> (0.82f + aiAmp * 0.25f).coerceIn(0.82f, 1.0f)
            isThinking -> 0.56f
            isUserSpeaking -> (0.36f + micLevel * 0.6f).coerceIn(0.36f, 0.70f)
            else -> 0.22f
        }
        drawGlassAcousticOrb(
            paths = paths,
            colors = coreColors,
            rimColor = rimColor,
            phase = if (reducedMotion) 0f else phase,
            pulse = if (reducedMotion) 1f else pulse,
            energy = energy,
            waveProgress = if (reducedMotion) 0.35f else waveProgress,
            waveCount = if (isAiSpeaking) 3 else if (isThinking) 2 else 0,
            sparkCount = if (isAiSpeaking) 6 else if (isThinking) 4 else 0,
            reducedMotion = reducedMotion,
            radiusFraction = 0.265f
        )
    }
}
