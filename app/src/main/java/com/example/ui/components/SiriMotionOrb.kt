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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Siri / ChatGPT-style fluid animated motion orb (#16 in UI_FEEDBACK_LOCK.md).
 * Morphs softly when idle, expands & flows vividly when tutor speaks or learner speaks.
 */
@Composable
fun SiriMotionOrb(
    isAiSpeaking: Boolean,
    isUserSpeaking: Boolean,
    isThinking: Boolean,
    isMuted: Boolean,
    micLevel: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "siri_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking || isUserSpeaking) 2200 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 900 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val activePhase = if (reducedMotion) 0f else phase
    val activePulse = if (reducedMotion) 1f else pulse
    val energy = when {
        isMuted -> 0.12f
        isUserSpeaking -> (0.45f + micLevel * 2.4f).coerceIn(0.45f, 1.0f)
        isAiSpeaking -> 0.92f
        isThinking -> 0.55f
        else -> 0.25f
    }

    val coreColors = when {
        isMuted -> listOf(Color(0xFF9E9B95), Color(0xFFCFCCC6), Color(0xFF7B7873))
        isUserSpeaking -> listOf(Color(0xFF268BE3), Color(0xFF56CCF2), Color(0xFF7F7FD5))
        isAiSpeaking -> listOf(Color(0xFF268BE3), Color(0xFF8E54E9), Color(0xFFFF7E5F), Color(0xFF56CCF2))
        isThinking -> listOf(Color(0xFF6A9BCC), Color(0xFF9B82F3), Color(0xFF268BE3))
        else -> listOf(Color(0xFF3E8FE0), Color(0xFF7BAFEA), Color(0xFF5E60CE))
    }

    Canvas(modifier = modifier.size(240.dp)) {
        val c = center
        val baseR = size.minDimension * 0.30f * activePulse

        // Ambient soft halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coreColors.first().copy(alpha = 0.22f * energy + 0.08f), Color.Transparent),
                center = c,
                radius = size.minDimension * 0.50f
            ),
            radius = size.minDimension * 0.50f,
            center = c
        )

        // Layered morphing liquid ribbons (Siri/ChatGPT fluid orb aesthetic)
        val layers = 3
        for (layer in 0 until layers) {
            val path = Path()
            val steps = 72
            val freq = 3 + layer
            val amp = baseR * (0.06f + 0.11f * energy) * (1f - layer * 0.18f)
            val layerPhase = activePhase * (if (layer % 2 == 0) 1f else -1.35f) + layer * 1.4f
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                val wobble = sin(theta * freq + layerPhase) * amp + cos(theta * (freq - 1) - layerPhase * 0.7f) * (amp * 0.55f)
                val r = baseR + wobble
                val x = c.x + cos(theta) * r
                val y = c.y + sin(theta) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                brush = Brush.sweepGradient(
                    colors = coreColors + coreColors.first(),
                    center = c
                ),
                alpha = if (layer == 0) 0.85f else 0.38f - layer * 0.08f
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.35f - layer * 0.08f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // Inner luminous core highlight
        val swirlOffset = Offset(
            c.x + cos(activePhase) * baseR * 0.18f,
            c.y + sin(activePhase * 0.8f) * baseR * 0.18f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.0f)),
                center = swirlOffset,
                radius = baseR * 0.75f
            ),
            radius = baseR * 0.75f,
            center = c
        )
    }
}
