package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimalist hand-drawn ink + flat pastel wash artwork matching the SpeakX v2.0 design language.
 * Uses only theme tokens (`MaterialTheme.speakX`) so both Light Parchment and Dark Night Studio render crisply.
 */

@Composable
fun HomeHeadphoneLearnerArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of a learner listening with studio headphones" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.dp.toPx()

        // Warm ochre & lavender flat pastel wash behind the learner
        drawCircle(
            color = c.goldFill.copy(alpha = 0.55f),
            radius = w * 0.36f,
            center = Offset(w * 0.62f, h * 0.56f)
        )
        drawCircle(
            color = c.accentFill.copy(alpha = 0.38f),
            radius = w * 0.24f,
            center = Offset(w * 0.36f, h * 0.68f)
        )

        // Delicate radiating expression ticks
        val rays = listOf(
            Offset(w * 0.22f, h * 0.38f) to Offset(w * 0.12f, h * 0.34f),
            Offset(w * 0.26f, h * 0.27f) to Offset(w * 0.18f, h * 0.20f),
            Offset(w * 0.35f, h * 0.20f) to Offset(w * 0.31f, h * 0.11f),
            Offset(w * 0.22f, h * 0.50f) to Offset(w * 0.12f, h * 0.52f)
        )
        rays.forEach { (start, end) ->
            drawLine(ink.copy(alpha = 0.72f), start, end, strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        }

        // Shoulder / sweater silhouette
        val torso = Path().apply {
            moveTo(w * 0.26f, h * 0.94f)
            quadraticTo(w * 0.36f, h * 0.68f, w * 0.62f, h * 0.70f)
            quadraticTo(w * 0.82f, h * 0.72f, w * 0.88f, h * 0.94f)
            close()
        }
        drawPath(torso, color = c.goldFill.copy(alpha = 0.85f))
        drawPath(torso, color = ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Neck & uplifted face profile
        val profile = Path().apply {
            moveTo(w * 0.52f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.58f)
            quadraticTo(w * 0.38f, h * 0.55f, w * 0.38f, h * 0.44f)
            lineTo(w * 0.34f, h * 0.40f)
            lineTo(w * 0.40f, h * 0.35f)
            quadraticTo(w * 0.42f, h * 0.23f, w * 0.58f, h * 0.23f)
            quadraticTo(w * 0.74f, h * 0.24f, w * 0.75f, h * 0.42f)
            quadraticTo(w * 0.75f, h * 0.56f, w * 0.65f, h * 0.60f)
            lineTo(w * 0.65f, h * 0.70f)
        }
        drawPath(profile, color = c.card)
        drawPath(profile, color = ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Hair cap & flowing back bun
        val hair = Path().apply {
            moveTo(w * 0.43f, h * 0.30f)
            quadraticTo(w * 0.58f, h * 0.16f, w * 0.76f, h * 0.29f)
            quadraticTo(w * 0.83f, h * 0.42f, w * 0.76f, h * 0.56f)
            quadraticTo(w * 0.68f, h * 0.52f, w * 0.66f, h * 0.40f)
            quadraticTo(w * 0.55f, h * 0.33f, w * 0.43f, h * 0.30f)
            close()
        }
        drawPath(hair, color = ink)

        // Quiet closed eye & gentle smile
        drawArc(
            color = ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.43f, h * 0.37f),
            size = Size(w * 0.08f, h * 0.05f),
            style = Stroke(stroke * 0.85f, cap = StrokeCap.Round)
        )
        drawArc(
            color = ink,
            startAngle = 15f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.47f),
            size = Size(w * 0.09f, h * 0.05f),
            style = Stroke(stroke * 0.8f, cap = StrokeCap.Round)
        )

        // Studio headphones band + earcup
        drawArc(
            color = ink,
            startAngle = 215f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(w * 0.42f, h * 0.20f),
            size = Size(w * 0.36f, h * 0.36f),
            style = Stroke(stroke * 1.4f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = c.card,
            radius = w * 0.095f,
            center = Offset(w * 0.62f, h * 0.44f)
        )
        drawCircle(
            color = ink,
            radius = w * 0.095f,
            center = Offset(w * 0.62f, h * 0.44f),
            style = Stroke(stroke)
        )
    }
}

@Composable
fun ReadingStudioReaderArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 118.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of a person reading a book by a leaf sprig" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.9.dp.toPx()

        // Soft sage & ochre organic washes
        drawCircle(
            color = c.emeraldFill.copy(alpha = 0.45f),
            radius = w * 0.32f,
            center = Offset(w * 0.64f, h * 0.46f)
        )
        drawCircle(
            color = c.goldFill.copy(alpha = 0.42f),
            radius = w * 0.16f,
            center = Offset(w * 0.30f, h * 0.34f)
        )

        // Botanical leaf sprig on the left
        drawLine(
            color = ink,
            start = Offset(w * 0.24f, h * 0.84f),
            end = Offset(w * 0.28f, h * 0.46f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawOval(
            color = c.emeraldFill,
            topLeft = Offset(w * 0.12f, h * 0.44f),
            size = Size(w * 0.14f, h * 0.09f)
        )
        drawOval(
            color = ink,
            topLeft = Offset(w * 0.12f, h * 0.44f),
            size = Size(w * 0.14f, h * 0.09f),
            style = Stroke(stroke * 0.8f)
        )
        drawOval(
            color = c.emeraldFill,
            topLeft = Offset(w * 0.26f, h * 0.56f),
            size = Size(w * 0.14f, h * 0.09f)
        )
        drawOval(
            color = ink,
            topLeft = Offset(w * 0.26f, h * 0.56f),
            size = Size(w * 0.14f, h * 0.09f),
            style = Stroke(stroke * 0.8f)
        )

        // Reader head & shoulders
        drawCircle(color = c.card, radius = w * 0.13f, center = Offset(w * 0.64f, h * 0.32f))
        drawCircle(color = ink, radius = w * 0.13f, center = Offset(w * 0.64f, h * 0.32f), style = Stroke(stroke))
        drawArc(
            color = ink,
            startAngle = 190f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.50f, h * 0.17f),
            size = Size(w * 0.28f, h * 0.22f)
        )
        val sweater = Path().apply {
            moveTo(w * 0.44f, h * 0.82f)
            quadraticTo(w * 0.52f, h * 0.50f, w * 0.64f, h * 0.50f)
            quadraticTo(w * 0.78f, h * 0.50f, w * 0.84f, h * 0.82f)
            close()
        }
        drawPath(sweater, color = c.goldFill)
        drawPath(sweater, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

        // Open book foreground
        val book = Path().apply {
            moveTo(w * 0.32f, h * 0.68f)
            lineTo(w * 0.54f, h * 0.62f)
            lineTo(w * 0.72f, h * 0.68f)
            lineTo(w * 0.72f, h * 0.88f)
            lineTo(w * 0.54f, h * 0.84f)
            lineTo(w * 0.32f, h * 0.88f)
            close()
        }
        drawPath(book, color = c.card)
        drawPath(book, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
        drawLine(ink, Offset(w * 0.54f, h * 0.62f), Offset(w * 0.54f, h * 0.84f), strokeWidth = stroke * 0.9f)
    }
}

@Composable
fun CharonTutorPortraitArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp,
    isSpeaking: Boolean = false,
    isListening: Boolean = false
) {
    val c = MaterialTheme.speakX
    val reduced = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "tutorPortraitAura")
    val pulse by if (reduced || (!isSpeaking && !isListening)) {
        remember { mutableFloatStateOf(0f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isSpeaking) 950 else 1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tutorPulse"
        )
    }

    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of AI English tutor wearing a studio headset" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.dp.toPx()

        // Outer reactive halo when live
        if (isSpeaking || isListening) {
            drawCircle(
                color = (if (isSpeaking) c.accentFill else c.emeraldFill).copy(alpha = 0.24f + 0.14f * pulse),
                radius = w * (0.44f + 0.05f * pulse),
                center = Offset(w * 0.5f, h * 0.52f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Signature soft lavender backdrop circle matching Screen 03 & Screen 06
        drawCircle(
            color = c.accentFill.copy(alpha = 0.78f),
            radius = w * 0.39f,
            center = Offset(w * 0.50f, h * 0.52f)
        )

        // Subtle radiating ink ticks
        val ticks = listOf(
            Offset(w * 0.76f, h * 0.22f) to Offset(w * 0.84f, h * 0.15f),
            Offset(w * 0.83f, h * 0.30f) to Offset(w * 0.92f, h * 0.27f),
            Offset(w * 0.84f, h * 0.40f) to Offset(w * 0.94f, h * 0.40f)
        )
        ticks.forEach { (a, b) ->
            drawLine(ink.copy(alpha = 0.7f), a, b, strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        }

        // Shoulders & tailored jacket
        val shoulders = Path().apply {
            moveTo(w * 0.22f, h * 0.88f)
            quadraticTo(w * 0.28f, h * 0.68f, w * 0.50f, h * 0.68f)
            quadraticTo(w * 0.72f, h * 0.68f, w * 0.78f, h * 0.88f)
            close()
        }
        drawPath(shoulders, color = c.card)
        drawPath(shoulders, color = ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Hair back contour
        val hair = Path().apply {
            moveTo(w * 0.31f, h * 0.62f)
            quadraticTo(w * 0.28f, h * 0.24f, w * 0.50f, h * 0.22f)
            quadraticTo(w * 0.72f, h * 0.24f, w * 0.69f, h * 0.62f)
            close()
        }
        drawPath(hair, color = ink)

        // Neck + face
        drawRoundRect(
            color = c.card,
            topLeft = Offset(w * 0.44f, h * 0.56f),
            size = Size(w * 0.12f, h * 0.14f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawCircle(color = c.card, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.45f))
        drawCircle(color = ink, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.45f), style = Stroke(stroke))

        // Bangs framing brow
        val bangs = Path().apply {
            moveTo(w * 0.36f, h * 0.40f)
            quadraticTo(w * 0.50f, h * 0.27f, w * 0.64f, h * 0.40f)
            quadraticTo(w * 0.56f, h * 0.35f, w * 0.48f, h * 0.37f)
            quadraticTo(w * 0.41f, h * 0.37f, w * 0.36f, h * 0.40f)
            close()
        }
        drawPath(bangs, color = ink)

        // Friendly eyes & smile
        drawCircle(ink, radius = 1.9.dp.toPx(), center = Offset(w * 0.445f, h * 0.445f))
        drawCircle(ink, radius = 1.9.dp.toPx(), center = Offset(w * 0.555f, h * 0.445f))
        drawArc(
            color = ink,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.44f, h * 0.48f),
            size = Size(w * 0.12f, h * 0.065f),
            style = Stroke(stroke * 0.9f, cap = StrokeCap.Round)
        )

        // Headset arc + earpad + boom mic
        drawArc(
            color = ink,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(w * 0.32f, h * 0.24f),
            size = Size(w * 0.36f, h * 0.36f),
            style = Stroke(stroke * 1.3f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = c.card,
            topLeft = Offset(w * 0.305f, h * 0.40f),
            size = Size(w * 0.065f, h * 0.12f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.305f, h * 0.40f),
            size = Size(w * 0.065f, h * 0.12f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(stroke * 0.9f)
        )
        drawRoundRect(
            color = c.card,
            topLeft = Offset(w * 0.63f, h * 0.40f),
            size = Size(w * 0.065f, h * 0.12f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.63f, h * 0.40f),
            size = Size(w * 0.065f, h * 0.12f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(stroke * 0.9f)
        )
        drawLine(
            color = ink,
            start = Offset(w * 0.34f, h * 0.50f),
            end = Offset(w * 0.46f, h * 0.56f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawCircle(ink, radius = 2.6.dp.toPx(), center = Offset(w * 0.465f, h * 0.565f))
    }
}

@Composable
fun ArcadePaperPlaneArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 112.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of a paper plane soaring toward a learner" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.9.dp.toPx()

        // Ochre wash behind learner
        drawCircle(
            color = c.goldFill.copy(alpha = 0.65f),
            radius = w * 0.25f,
            center = Offset(w * 0.74f, h * 0.66f)
        )

        // Dashed flight arc
        val trail = Path().apply {
            moveTo(w * 0.08f, h * 0.72f)
            quadraticTo(w * 0.25f, h * 0.64f, w * 0.34f, h * 0.48f)
        }
        drawPath(
            trail,
            color = ink.copy(alpha = 0.55f),
            style = Stroke(
                width = stroke * 0.85f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                cap = StrokeCap.Round
            )
        )

        // Paper plane
        val plane = Path().apply {
            moveTo(w * 0.24f, h * 0.36f)
            lineTo(w * 0.54f, h * 0.22f)
            lineTo(w * 0.42f, h * 0.50f)
            close()
        }
        drawPath(plane, color = c.accentFill.copy(alpha = 0.65f))
        drawPath(plane, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
        drawLine(ink, Offset(w * 0.54f, h * 0.22f), Offset(w * 0.33f, h * 0.43f), strokeWidth = stroke * 0.85f)

        // Learner figure
        val torso = Path().apply {
            moveTo(w * 0.58f, h * 0.90f)
            quadraticTo(w * 0.64f, h * 0.62f, w * 0.78f, h * 0.62f)
            quadraticTo(w * 0.88f, h * 0.62f, w * 0.92f, h * 0.90f)
            close()
        }
        drawPath(torso, color = c.card)
        drawPath(torso, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
        drawCircle(color = c.card, radius = w * 0.11f, center = Offset(w * 0.76f, h * 0.46f))
        drawCircle(color = ink, radius = w * 0.11f, center = Offset(w * 0.76f, h * 0.46f), style = Stroke(stroke))
        drawArc(
            color = ink,
            startAngle = 195f,
            sweepAngle = 175f,
            useCenter = true,
            topLeft = Offset(w * 0.64f, h * 0.32f),
            size = Size(w * 0.24f, h * 0.18f)
        )
    }
}

@Composable
fun ConversationCoffeeArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 56.dp
) {
    val c = MaterialTheme.speakX
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.7.dp.toPx()

        drawCircle(color = c.goldFill.copy(alpha = 0.45f), radius = w * 0.36f, center = Offset(w * 0.56f, h * 0.56f))

        // Steam curves
        listOf(0.40f, 0.50f, 0.60f).forEach { xf ->
            val p = Path().apply {
                moveTo(w * xf, h * 0.40f)
                quadraticTo(w * (xf - 0.05f), h * 0.30f, w * (xf + 0.03f), h * 0.20f)
            }
            drawPath(p, color = ink.copy(alpha = 0.75f), style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))
        }

        // Cup body
        val cup = Path().apply {
            moveTo(w * 0.28f, h * 0.48f)
            lineTo(w * 0.68f, h * 0.48f)
            lineTo(w * 0.63f, h * 0.74f)
            quadraticTo(w * 0.48f, h * 0.78f, w * 0.33f, h * 0.74f)
            close()
        }
        drawPath(cup, color = c.card)
        drawPath(cup, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

        // Handle & saucer
        drawArc(
            color = ink,
            startAngle = -80f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.52f),
            size = Size(w * 0.14f, h * 0.16f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        drawLine(ink, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.74f, h * 0.80f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun BookLeafArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 96.dp
) {
    val c = MaterialTheme.speakX
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.8.dp.toPx()

        drawCircle(color = c.emeraldSoft, radius = w * 0.38f, center = Offset(w * 0.52f, h * 0.50f))

        // Botanical sprig rising from stack
        drawLine(ink, Offset(w * 0.58f, h * 0.54f), Offset(w * 0.64f, h * 0.18f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawOval(color = c.emeraldFill, topLeft = Offset(w * 0.46f, h * 0.24f), size = Size(w * 0.16f, h * 0.10f))
        drawOval(color = ink, topLeft = Offset(w * 0.46f, h * 0.24f), size = Size(w * 0.16f, h * 0.10f), style = Stroke(stroke * 0.8f))
        drawOval(color = c.emeraldFill, topLeft = Offset(w * 0.64f, h * 0.34f), size = Size(w * 0.16f, h * 0.10f))
        drawOval(color = ink, topLeft = Offset(w * 0.64f, h * 0.34f), size = Size(w * 0.16f, h * 0.10f), style = Stroke(stroke * 0.8f))

        // Two stacked books
        drawRoundRect(
            color = c.card,
            topLeft = Offset(w * 0.24f, h * 0.56f),
            size = Size(w * 0.52f, h * 0.13f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.24f, h * 0.56f),
            size = Size(w * 0.52f, h * 0.13f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(stroke)
        )
        drawRoundRect(
            color = c.goldSoft,
            topLeft = Offset(w * 0.20f, h * 0.71f),
            size = Size(w * 0.56f, h * 0.14f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.20f, h * 0.71f),
            size = Size(w * 0.56f, h * 0.14f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(stroke)
        )
    }
}

@Composable
fun StorySceneArt(
    category: String,
    index: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 74.dp
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = c.inset,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            val ink = c.ink
            val stroke = 1.6.dp.toPx()
            val variant = (index + category.hashCode().let { kotlin.math.abs(it) }) % 3

            when (variant) {
                0 -> {
                    // Cityscape skyline + lavender sky wash
                    drawCircle(c.accentFill.copy(alpha = 0.55f), radius = w * 0.30f, center = Offset(w * 0.65f, h * 0.32f))
                    drawRect(c.card, topLeft = Offset(w * 0.14f, h * 0.38f), size = Size(w * 0.24f, h * 0.50f))
                    drawRect(ink, topLeft = Offset(w * 0.14f, h * 0.38f), size = Size(w * 0.24f, h * 0.50f), style = Stroke(stroke))
                    drawRect(c.goldSoft, topLeft = Offset(w * 0.42f, h * 0.24f), size = Size(w * 0.26f, h * 0.64f))
                    drawRect(ink, topLeft = Offset(w * 0.42f, h * 0.24f), size = Size(w * 0.26f, h * 0.64f), style = Stroke(stroke))
                    drawRect(c.emeraldSoft, topLeft = Offset(w * 0.72f, h * 0.46f), size = Size(w * 0.18f, h * 0.42f))
                    drawRect(ink, topLeft = Offset(w * 0.72f, h * 0.46f), size = Size(w * 0.18f, h * 0.42f), style = Stroke(stroke))
                }
                1 -> {
                    // Architectural arches + sage tree
                    drawCircle(c.goldFill.copy(alpha = 0.5f), radius = w * 0.18f, center = Offset(w * 0.72f, h * 0.28f))
                    drawRect(c.card, topLeft = Offset(w * 0.14f, h * 0.36f), size = Size(w * 0.52f, h * 0.52f))
                    drawRect(ink, topLeft = Offset(w * 0.14f, h * 0.36f), size = Size(w * 0.52f, h * 0.52f), style = Stroke(stroke))
                    drawCircle(c.emeraldFill, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.56f))
                    drawCircle(ink, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.56f), style = Stroke(stroke))
                    drawLine(ink, Offset(w * 0.76f, h * 0.72f), Offset(w * 0.76f, h * 0.88f), strokeWidth = stroke)
                }
                else -> {
                    // Mountain horizon + rising ochre sun + cabin
                    drawCircle(c.goldFill, radius = w * 0.16f, center = Offset(w * 0.70f, h * 0.28f))
                    val mtn = Path().apply {
                        moveTo(w * 0.08f, h * 0.86f)
                        lineTo(w * 0.42f, h * 0.34f)
                        lineTo(w * 0.74f, h * 0.86f)
                        close()
                    }
                    drawPath(mtn, color = c.emeraldFill.copy(alpha = 0.72f))
                    drawPath(mtn, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
                    drawRect(c.card, topLeft = Offset(w * 0.56f, h * 0.58f), size = Size(w * 0.30f, h * 0.28f))
                    drawRect(ink, topLeft = Offset(w * 0.56f, h * 0.58f), size = Size(w * 0.30f, h * 0.28f), style = Stroke(stroke))
                }
            }
        }
    }
}

/**
 * Minimalist hand-drawn learner avatar emblem backed by SpeakXProfileAvatarCatalog IDs.
 */
@Composable
fun ProfileAvatarArt(
    avatarId: String,
    displayName: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 48.dp
) {
    val c = MaterialTheme.speakX
    val wash = when (avatarId) {
        "owl" -> c.accentFill
        "spark" -> c.goldFill
        "coffee" -> c.roseFill
        "compass" -> c.emeraldFill
        "book" -> c.skyFill
        "lion" -> c.goldFill
        "wave" -> c.accentFill
        else -> c.emeraldFill
    }

    Surface(
        modifier = modifier.size(sizeDp),
        shape = CircleShape,
        color = wash.copy(alpha = 0.42f),
        border = BorderStroke(1.2.dp, c.ink.copy(alpha = 0.75f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(sizeDp * 0.16f)) {
                val w = size.width
                val h = size.height
                val ink = c.ink
                val stroke = 1.6.dp.toPx()

                when (avatarId) {
                    "spark", "star" -> {
                        val center = Offset(w / 2f, h / 2f)
                        for (i in 0 until 8) {
                            val angle = (i * (PI / 4.0)).toFloat()
                            val r = if (i % 2 == 0) w * 0.42f else w * 0.28f
                            drawLine(
                                color = ink,
                                start = Offset(center.x + cos(angle) * w * 0.10f, center.y + sin(angle) * h * 0.10f),
                                end = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    "coffee" -> {
                        drawRoundRect(c.card, Offset(w * 0.22f, h * 0.36f), Size(w * 0.50f, h * 0.42f), CornerRadius(6f, 6f))
                        drawRoundRect(ink, Offset(w * 0.22f, h * 0.36f), Size(w * 0.50f, h * 0.42f), CornerRadius(6f, 6f), style = Stroke(stroke))
                        drawLine(ink, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                    "compass" -> {
                        drawCircle(ink, radius = w * 0.40f, center = Offset(w / 2f, h / 2f), style = Stroke(stroke))
                        drawLine(ink, Offset(w * 0.32f, h * 0.68f), Offset(w * 0.68f, h * 0.32f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                        drawCircle(ink, radius = 2.dp.toPx(), center = Offset(w / 2f, h / 2f))
                    }
                    "book" -> {
                        drawRoundRect(c.card, Offset(w * 0.18f, h * 0.26f), Size(w * 0.64f, h * 0.50f), CornerRadius(5f, 5f))
                        drawRoundRect(ink, Offset(w * 0.18f, h * 0.26f), Size(w * 0.64f, h * 0.50f), CornerRadius(5f, 5f), style = Stroke(stroke))
                        drawLine(ink, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.76f), strokeWidth = stroke)
                    }
                    "wave" -> {
                        listOf(0.22f, 0.40f, 0.58f, 0.76f).forEachIndexed { idx, x ->
                            val bh = if (idx == 1 || idx == 2) h * 0.56f else h * 0.30f
                            drawLine(ink, Offset(w * x, h * 0.5f - bh / 2f), Offset(w * x, h * 0.5f + bh / 2f), strokeWidth = stroke * 1.3f, cap = StrokeCap.Round)
                        }
                    }
                    else -> {
                        // Friendly owl / learner portrait silhouette
                        drawCircle(c.card, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.38f))
                        drawCircle(ink, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.38f), style = Stroke(stroke))
                        drawArc(
                            color = ink,
                            startAngle = 190f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(w * 0.18f, h * 0.62f),
                            size = Size(w * 0.64f, h * 0.48f),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}
