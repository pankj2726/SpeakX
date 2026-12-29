package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class Glow(val edge: Color, val core: Color, val cycle: Int)
private val glows = mapOf(
    "kore" to Glow(Color(0xFF865BFF), Color(0xFF42CBFF), 5600),
    "aoede" to Glow(Color(0xFF0BAD99), Color(0xFF81F1CB), 6400),
    "charon" to Glow(Color(0xFF2360E8), Color(0xFF66EEF2), 6000),
    "puck" to Glow(Color(0xFFF56D39), Color(0xFFFFCE54), 4200),
    "zephyr" to Glow(Color(0xFF38AE5A), Color(0xFFD0ED65), 5200),
    "leda" to Glow(Color(0xFFE34093), Color(0xFFFFAD92), 4900),
    "fenrir" to Glow(Color(0xFFFF424B), Color(0xFFFF9356), 3900),
    "orus" to Glow(Color(0xFFA646ED), Color(0xFFF595FF), 6800)
)

/**
 * Native 260-unit expressive tutor orb with low-allocation Canvas drawing and distinct
 * animations for Connecting, Listening (mic-reactive halos), Speaking (voice-wave rings),
 * Thinking (orbiting dots), and Paused. Mic energy stays strictly on device.
 */
@Composable
internal fun TutorOrb(
    modifier: Modifier,
    label: String,
    speaking: Boolean = false,
    listening: Boolean = false,
    thinking: Boolean = false,
    connecting: Boolean = false,
    paused: Boolean = false,
    voiceId: String = label,
    energy: Float = 0f,
    reduced: Boolean = LocalReducedMotion.current
) {
    val glow = glows[voiceId.substringAfterLast('-').lowercase()] ?: glows.getValue("kore")
    val a = glow.edge
    val b = glow.core
    val animate = !paused && !reduced
    val clock = if (animate) {
        rememberInfiniteTransition(label = "Tutor").animateFloat(
            initialValue = 0f,
            targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(glow.cycle, easing = LinearEasing)),
            label = "Breathing"
        )
    } else null
    val waveClock = if (animate && (speaking || listening || connecting || thinking)) {
        rememberInfiniteTransition(label = "TutorWave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (speaking) 1400 else 1800, easing = LinearEasing)),
            label = "Wave"
        )
    } else null
    val smoothEnergy by animateFloatAsState(
        targetValue = if (listening && animate) energy.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "MicEnergy"
    )

    Canvas(modifier.semantics { contentDescription = label }) {
        val t = clock?.value ?: 0f
        val wp = waveClock?.value ?: 0f
        val s = size.minDimension / 260f
        val c = center + Offset(0f, if (animate) -4f * sin(t) * s else 0f)
        val baseRadius = 86f * s
        val radius = baseRadius + when {
            speaking && animate -> s * (3.5f * sin(6f * t) + 2f * sin(10f * t))
            listening && animate -> s * (9f * smoothEnergy)
            else -> 0f
        }

        // State-driven outer acoustic rings (zero Brush allocations)
        if (animate && speaking) {
            for (ring in 0..1) {
                val p = (wp + ring * 0.5f) % 1f
                val r = radius + p * 34f * s
                val ringAlpha = (1f - p) * 0.42f
                drawCircle(
                    color = lerp(a, b, p).copy(alpha = ringAlpha),
                    radius = r,
                    center = c,
                    style = Stroke(width = (2.4f - p * 1.2f) * s)
                )
            }
        } else if (animate && listening) {
            val micBoost = 0.25f + smoothEnergy * 0.75f
            for (ring in 0..1) {
                val p = (wp + ring * 0.5f) % 1f
                val r = radius + p * (20f + 18f * smoothEnergy) * s
                drawCircle(
                    color = b.copy(alpha = (1f - p) * 0.34f * micBoost),
                    radius = r,
                    center = c,
                    style = Stroke(width = (2.0f + smoothEnergy * 1.4f) * s)
                )
            }
        }

        fun halo(pos: Offset, r: Float, color: Color) {
            drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), pos, r), r, pos)
        }
        val ambientAlpha = when {
            paused -> 0.22f
            speaking -> 0.52f
            listening -> 0.38f + smoothEnergy * 0.22f
            else -> 0.40f
        }
        halo(c, 124f * s, a.copy(alpha = ambientAlpha))

        // Core dark orb sphere
        drawCircle(
            Brush.radialGradient(
                0f to Color(0xFF000619),
                0.62f to Color(0xFF04081A),
                0.85f to Color(0xFF101632),
                1f to lerp(Color(0xFF101632), a, if (speaking) 0.62f else 0.48f),
                center = c + Offset(0f, 7f * s),
                radius = radius * 1.08f
            ),
            radius,
            c
        )

        // Rim stroke
        drawCircle(
            Brush.linearGradient(
                listOf(a, b.copy(alpha = if (speaking) 0.45f else 0.18f), b),
                c - Offset(radius, radius),
                c + Offset(radius, radius)
            ),
            radius,
            c,
            style = Stroke(width = (if (speaking) 2.2f else 1.7f) * s)
        )

        // Connecting orbital progress arc
        if (connecting && animate) {
            val arcR = radius + 8f * s
            drawArc(
                color = b.copy(alpha = 0.85f),
                startAngle = wp * 360f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = c - Offset(arcR, arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 3.0f * s, cap = StrokeCap.Round)
            )
            drawArc(
                color = a.copy(alpha = 0.45f),
                startAngle = (wp * 360f + 180f) % 360f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = c - Offset(arcR, arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.2f * s, cap = StrokeCap.Round)
            )
        } else if (thinking && animate && !speaking) {
            val orbitR = radius + 9f * s
            for (i in 0..2) {
                val angle = (wp * 2f * PI + i * (2f * PI / 3f)).toFloat()
                val dotCenter = c + Offset(cos(angle) * orbitR, sin(angle) * orbitR)
                drawCircle(
                    color = lerp(a, b, i / 2f).copy(alpha = 0.82f),
                    radius = (3.4f - i * 0.4f) * s,
                    center = dotCenter
                )
            }
        }

        // Expressive glowing pill face (reduced from 10 layered gradients to 4 crisp layers)
        val face = if (thinking && animate) c + Offset(7f * s * sin(3f * t), -6f * s) else c
        val breath = when {
            speaking && animate -> 0.14f * abs(sin(7f * t)) + 0.05f * sin(11f * t)
            listening && animate -> 0.04f + smoothEnergy * 0.16f
            else -> 0.035f * sin(t)
        }
        val h = 29f * s * (1f + breath)
        val alpha = if (paused) 0.50f else 1f
        halo(face - Offset(20f * s, 0f), 64f * s, a.copy(alpha = 0.72f * alpha))
        halo(face + Offset(20f * s, 0f), 62f * s, b.copy(alpha = 0.72f * alpha))
        val fill = Brush.linearGradient(
            listOf(a, lerp(a, Color.White, 0.24f), lerp(a, b, 0.65f), b),
            face - Offset(48f * s, 12f * s),
            face + Offset(48f * s, 12f * s)
        )
        for (k in listOf(8, 4, 0)) {
            val w = (45f + k) * s
            val y = h + (k - 3f) * s
            drawRoundRect(
                fill,
                face - Offset(w, y),
                Size(w * 2f, y * 2f),
                CornerRadius(22f * s + k * s),
                alpha = alpha * if (k == 0) 0.86f else 0.16f
            )
        }
        // Expressive eyes
        val blink = if (paused) 0.14f else (abs(t - 3.2f) * 9f).coerceIn(0.12f, 1f)
        for (side in listOf(-1, 1)) {
            val eye = face + Offset(side * 20f * s, 0f)
            halo(eye, 16f * s, Color(0x99FFFFFF))
            val dy = Offset(0f, 11f * s * blink)
            drawLine(Color.White, eye - dy, eye + dy, 6f * s, StrokeCap.Round)
        }
    }
}
