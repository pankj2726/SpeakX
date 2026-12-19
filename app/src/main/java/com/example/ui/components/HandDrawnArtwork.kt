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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
 * Minimalist hand-drawn ink + flat pastel wash illustrations matching the 15-screen SpeakX showcase.
 * Strictly reads `MaterialTheme.speakX` semantic tokens so Light ("Warm Parchment") and Dark
 * ("Night Studio") both render with crisp ink contrast and zero raw hex literals.
 */

/** Screen 01: Overlapping lavender & ochre speech bubbles floating over a rolling sage hill & hiker. */
@Composable
fun SplashSpeechHillArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { contentDescription = "Illustration of speech bubbles rising over a sage hill with a traveler" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.dp.toPx()

        // Left lavender speech bubble
        drawRoundRect(
            color = c.accentFill.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.14f, h * 0.08f),
            size = Size(w * 0.34f, h * 0.30f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        val leftTail = Path().apply {
            moveTo(w * 0.24f, h * 0.37f)
            lineTo(w * 0.22f, h * 0.45f)
            lineTo(w * 0.31f, h * 0.37f)
            close()
        }
        drawPath(leftTail, color = c.accentFill.copy(alpha = 0.85f))

        // Right overlapping warm ochre speech bubble
        drawRoundRect(
            color = c.goldFill.copy(alpha = 0.80f),
            topLeft = Offset(w * 0.45f, h * 0.12f),
            size = Size(w * 0.38f, h * 0.31f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        val rightTail = Path().apply {
            moveTo(w * 0.67f, h * 0.42f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.74f, h * 0.42f)
            close()
        }
        drawPath(rightTail, color = c.goldFill.copy(alpha = 0.80f))

        // Soft background sage hill
        val backHill = Path().apply {
            moveTo(0f, h * 0.86f)
            quadraticTo(w * 0.32f, h * 0.60f, w * 0.64f, h * 0.74f)
            quadraticTo(w * 0.85f, h * 0.82f, w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backHill, color = c.emeraldFill.copy(alpha = 0.78f))
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.86f)
                quadraticTo(w * 0.32f, h * 0.60f, w * 0.64f, h * 0.74f)
                quadraticTo(w * 0.85f, h * 0.82f, w, h * 0.72f)
            },
            color = ink,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )

        // Foreground deep botanical shadow ridge
        val frontHill = Path().apply {
            moveTo(w * 0.40f, h)
            quadraticTo(w * 0.70f, h * 0.78f, w, h * 0.88f)
            lineTo(w, h)
            close()
        }
        drawPath(frontHill, color = c.plumSoft.copy(alpha = 0.75f))

        // Small botanical tufts along crest
        val tufts = listOf(w * 0.25f to h * 0.70f, w * 0.76f to h * 0.77f)
        tufts.forEach { (tx, ty) ->
            drawLine(ink, Offset(tx, ty), Offset(tx - 6.dp.toPx(), ty - 11.dp.toPx()), strokeWidth = stroke * 0.75f, cap = StrokeCap.Round)
            drawLine(ink, Offset(tx, ty), Offset(tx + 5.dp.toPx(), ty - 12.dp.toPx()), strokeWidth = stroke * 0.75f, cap = StrokeCap.Round)
        }

        // Tiny walking traveler figure at center crest
        val fx = w * 0.50f
        val fy = h * 0.58f
        drawCircle(ink, radius = 4.5.dp.toPx(), center = Offset(fx, fy - 18.dp.toPx()))
        drawLine(ink, Offset(fx, fy - 13.dp.toPx()), Offset(fx - 1.dp.toPx(), fy + 2.dp.toPx()), strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
        // Stride legs
        drawLine(ink, Offset(fx - 1.dp.toPx(), fy + 1.dp.toPx()), Offset(fx - 9.dp.toPx(), fy + 16.dp.toPx()), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ink, Offset(fx, fy + 1.dp.toPx()), Offset(fx + 8.dp.toPx(), fy + 15.dp.toPx()), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        // Gentle arm swing
        drawLine(ink, Offset(fx, fy - 10.dp.toPx()), Offset(fx + 9.dp.toPx(), fy - 2.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ink, Offset(fx, fy - 10.dp.toPx()), Offset(fx - 8.dp.toPx(), fy - 3.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

/** Screen 02: Woman reading a book beside botanical leaves and ochre sun wash. */
@Composable
fun OnboardingReaderBotanicalArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 200.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of a thoughtful learner reading a book" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.dp.toPx()

        // Warm ochre sun circle top-right & lavender aura behind hair
        drawCircle(c.goldFill.copy(alpha = 0.55f), radius = w * 0.14f, center = Offset(w * 0.78f, h * 0.24f))
        drawCircle(c.accentFill.copy(alpha = 0.42f), radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.44f))

        // Botanical leaf stem left
        drawLine(ink, Offset(w * 0.24f, h * 0.46f), Offset(w * 0.14f, h * 0.14f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawOval(c.emeraldFill, Offset(w * 0.08f, h * 0.12f), Size(w * 0.09f, h * 0.16f))
        drawOval(ink, Offset(w * 0.08f, h * 0.12f), Size(w * 0.09f, h * 0.16f), style = Stroke(stroke * 0.8f))
        drawOval(c.emeraldFill, Offset(w * 0.20f, h * 0.22f), Size(w * 0.10f, h * 0.14f))
        drawOval(ink, Offset(w * 0.20f, h * 0.22f), Size(w * 0.10f, h * 0.14f), style = Stroke(stroke * 0.8f))

        // Reader torso
        val torso = Path().apply {
            moveTo(w * 0.20f, h * 0.88f)
            quadraticTo(w * 0.24f, h * 0.56f, w * 0.44f, h * 0.56f)
            quadraticTo(w * 0.58f, h * 0.56f, w * 0.64f, h * 0.88f)
            close()
        }
        drawPath(torso, color = ink)

        // Head & bun
        drawCircle(ink, radius = w * 0.075f, center = Offset(w * 0.26f, h * 0.40f))
        drawCircle(c.card, radius = w * 0.105f, center = Offset(w * 0.42f, h * 0.40f))
        drawCircle(ink, radius = w * 0.105f, center = Offset(w * 0.42f, h * 0.40f), style = Stroke(stroke))
        drawArc(
            color = ink,
            startAngle = 155f,
            sweepAngle = 195f,
            useCenter = true,
            topLeft = Offset(w * 0.31f, h * 0.28f),
            size = Size(w * 0.21f, h * 0.17f)
        )
        // Profile eye & gentle smile
        drawCircle(ink, radius = 1.8.dp.toPx(), center = Offset(w * 0.47f, h * 0.39f))
        drawArc(ink, 10f, 110f, false, Offset(w * 0.45f, h * 0.43f), Size(w * 0.06f, h * 0.04f), style = Stroke(stroke * 0.8f))

        // Hands holding open book
        val book = Path().apply {
            moveTo(w * 0.56f, h * 0.34f)
            lineTo(w * 0.72f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.58f)
            lineTo(w * 0.54f, h * 0.64f)
            close()
        }
        drawPath(book, color = c.card)
        drawPath(book, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
        drawLine(ink, Offset(w * 0.70f, h * 0.29f), Offset(w * 0.68f, h * 0.58f), strokeWidth = stroke * 0.85f)
        drawLine(ink, Offset(w * 0.44f, h * 0.68f), Offset(w * 0.60f, h * 0.58f), strokeWidth = stroke * 1.4f, cap = StrokeCap.Round)
    }
}

/** Screen 03: Hand-drawn sketch of learner listening with soft ochre speech bubble wash. */
@Composable
fun LanguageThoughtSketchArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 110.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Minimal sketch of a learner choosing a language" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.9.dp.toPx()

        drawOval(c.goldFill.copy(alpha = 0.48f), Offset(w * 0.14f, h * 0.34f), Size(w * 0.30f, h * 0.24f))
        // Thought arc line
        val arcPath = Path().apply {
            moveTo(w * 0.12f, h * 0.72f)
            quadraticTo(w * 0.22f, h * 0.28f, w * 0.48f, h * 0.36f)
        }
        drawPath(arcPath, color = ink.copy(alpha = 0.7f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))

        // Shoulders & head
        val torso = Path().apply {
            moveTo(w * 0.34f, h * 0.88f)
            quadraticTo(w * 0.40f, h * 0.60f, w * 0.60f, h * 0.60f)
            quadraticTo(w * 0.78f, h * 0.60f, w * 0.84f, h * 0.88f)
            close()
        }
        drawPath(torso, color = c.card)
        drawPath(torso, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

        drawCircle(c.card, radius = w * 0.13f, center = Offset(w * 0.60f, h * 0.42f))
        drawCircle(ink, radius = w * 0.13f, center = Offset(w * 0.60f, h * 0.42f), style = Stroke(stroke))
        drawArc(ink, 195f, 175f, true, Offset(w * 0.46f, h * 0.27f), Size(w * 0.28f, h * 0.20f))
        drawCircle(ink, radius = 1.6.dp.toPx(), center = Offset(w * 0.56f, h * 0.43f))
        drawCircle(ink, radius = 1.6.dp.toPx(), center = Offset(w * 0.64f, h * 0.43f))
    }
}

/** Screen 04: Learner looking upward beside ochre spark and soft lavender shoulder wash. */
@Composable
fun GoalDreamSketchArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 112.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of learner reflecting on English goals" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.9.dp.toPx()

        drawCircle(c.goldFill.copy(alpha = 0.48f), radius = w * 0.16f, center = Offset(w * 0.34f, h * 0.42f))
        val sweater = Path().apply {
            moveTo(w * 0.44f, h * 0.90f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.68f, h * 0.62f)
            quadraticTo(w * 0.84f, h * 0.62f, w * 0.88f, h * 0.90f)
            close()
        }
        drawPath(sweater, color = c.accentFill.copy(alpha = 0.72f))
        drawPath(sweater, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

        drawCircle(c.card, radius = w * 0.13f, center = Offset(w * 0.66f, h * 0.44f))
        drawCircle(ink, radius = w * 0.13f, center = Offset(w * 0.66f, h * 0.44f), style = Stroke(stroke))
        drawCircle(ink, radius = w * 0.08f, center = Offset(w * 0.78f, h * 0.38f))
        drawArc(ink, 195f, 175f, true, Offset(w * 0.52f, h * 0.29f), Size(w * 0.28f, h * 0.20f))

        // Thought curl line toward ochre spark
        val spark = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            quadraticTo(w * 0.32f, h * 0.32f, w * 0.42f, h * 0.42f)
        }
        drawPath(spark, color = ink.copy(alpha = 0.6f), style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))
    }
}

/** Screen 05: Home Dashboard scenic botanical tree & ochre sun over layered sage hills. */
@Composable
fun HomeScenicLandscapeArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .semantics { contentDescription = "Editorial scenic hill landscape under warm morning sun" },
        shape = SpeakXShape.card,
        color = c.inset,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ink = c.ink
            val stroke = 1.8.dp.toPx()

            // Soft sky horizon wash & ochre sun
            drawCircle(c.goldFill.copy(alpha = 0.72f), radius = h * 0.36f, center = Offset(w * 0.72f, h * 0.48f))
            drawCircle(c.accentSoft.copy(alpha = 0.60f), radius = h * 0.22f, center = Offset(w * 0.20f, h * 0.26f))

            // Rolling hills
            val farHill = Path().apply {
                moveTo(0f, h * 0.74f)
                quadraticTo(w * 0.28f, h * 0.54f, w * 0.58f, h * 0.66f)
                quadraticTo(w * 0.82f, h * 0.76f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(farHill, color = c.emeraldFill.copy(alpha = 0.70f))
            drawPath(
                Path().apply {
                    moveTo(0f, h * 0.74f)
                    quadraticTo(w * 0.28f, h * 0.54f, w * 0.58f, h * 0.66f)
                    quadraticTo(w * 0.82f, h * 0.76f, w, h * 0.62f)
                },
                color = ink,
                style = Stroke(stroke * 0.9f, cap = StrokeCap.Round)
            )

            val nearHill = Path().apply {
                moveTo(0f, h * 0.88f)
                quadraticTo(w * 0.38f, h * 0.70f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(nearHill, color = c.emeraldSoft.copy(alpha = 0.85f))
            drawPath(
                Path().apply {
                    moveTo(0f, h * 0.88f)
                    quadraticTo(w * 0.38f, h * 0.70f, w, h * 0.84f)
                },
                color = ink,
                style = Stroke(stroke * 0.8f, cap = StrokeCap.Round)
            )

            // Signature hand-drawn olive tree on left ridge
            drawLine(ink, Offset(w * 0.26f, h * 0.74f), Offset(w * 0.26f, h * 0.42f), strokeWidth = stroke * 1.3f, cap = StrokeCap.Round)
            drawLine(ink, Offset(w * 0.26f, h * 0.52f), Offset(w * 0.21f, h * 0.44f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            drawLine(ink, Offset(w * 0.26f, h * 0.49f), Offset(w * 0.31f, h * 0.41f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            drawCircle(c.emeraldFill, radius = h * 0.22f, center = Offset(w * 0.26f, h * 0.30f))
            drawCircle(ink, radius = h * 0.22f, center = Offset(w * 0.26f, h * 0.30f), style = Stroke(stroke))
        }
    }
}

/** Screen 05 / Home recommendation thumbnail & Screen 06 Course square ochre thumbnail. */
@Composable
fun CourseThumbArt(
    variant: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 60.dp,
    useLavenderBg: Boolean = false
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = if (useLavenderBg) c.accentFill.copy(alpha = 0.55f) else c.goldFill.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            val ink = c.ink
            val stroke = 1.6.dp.toPx()

            when (variant % 3) {
                0 -> {
                    // Laptop learner silhouette
                    drawCircle(c.card, radius = w * 0.16f, center = Offset(w * 0.44f, h * 0.30f))
                    drawCircle(ink, radius = w * 0.16f, center = Offset(w * 0.44f, h * 0.30f), style = Stroke(stroke))
                    drawArc(ink, 195f, 175f, true, Offset(w * 0.27f, h * 0.13f), Size(w * 0.34f, h * 0.22f))
                    val torso = Path().apply {
                        moveTo(w * 0.18f, h * 0.88f)
                        quadraticTo(w * 0.26f, h * 0.56f, w * 0.46f, h * 0.56f)
                        quadraticTo(w * 0.62f, h * 0.56f, w * 0.66f, h * 0.88f)
                        close()
                    }
                    drawPath(torso, color = c.card)
                    drawPath(torso, color = ink, style = Stroke(stroke))
                    // Open laptop front-right
                    val laptop = Path().apply {
                        moveTo(w * 0.54f, h * 0.60f)
                        lineTo(w * 0.88f, h * 0.54f)
                        lineTo(w * 0.84f, h * 0.86f)
                        lineTo(w * 0.48f, h * 0.86f)
                        close()
                    }
                    drawPath(laptop, color = c.card)
                    drawPath(laptop, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))
                }
                1 -> {
                    // Woman with headphones portrait
                    drawCircle(c.card, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.34f))
                    drawCircle(ink, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.34f), style = Stroke(stroke))
                    drawArc(ink, 195f, 175f, true, Offset(w * 0.31f, h * 0.16f), Size(w * 0.38f, h * 0.26f))
                    val torso = Path().apply {
                        moveTo(w * 0.20f, h * 0.90f)
                        quadraticTo(w * 0.30f, h * 0.60f, w * 0.50f, h * 0.60f)
                        quadraticTo(w * 0.70f, h * 0.60f, w * 0.80f, h * 0.90f)
                        close()
                    }
                    drawPath(torso, color = c.emeraldFill.copy(alpha = 0.75f))
                    drawPath(torso, color = ink, style = Stroke(stroke))
                }
                else -> {
                    // Thoughtful reader with notebook
                    drawCircle(c.card, radius = w * 0.16f, center = Offset(w * 0.58f, h * 0.32f))
                    drawCircle(ink, radius = w * 0.16f, center = Offset(w * 0.58f, h * 0.32f), style = Stroke(stroke))
                    drawArc(ink, 195f, 175f, true, Offset(w * 0.41f, h * 0.15f), Size(w * 0.34f, h * 0.22f))
                    drawRoundRect(c.card, Offset(w * 0.16f, h * 0.54f), Size(w * 0.42f, h * 0.32f), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                    drawRoundRect(ink, Offset(w * 0.16f, h * 0.54f), Size(w * 0.42f, h * 0.32f), CornerRadius(3.dp.toPx(), 3.dp.toPx()), style = Stroke(stroke))
                }
            }
        }
    }
}

/** Screen 07: Arched lavender circle + woman wearing headphones for Lesson Overview. */
@Composable
fun LessonHeadphonePortraitArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 188.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of learner listening to lesson overview audio" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.dp.toPx()

        // Signature lavender backdrop circle
        drawCircle(c.accentFill.copy(alpha = 0.65f), radius = w * 0.42f, center = Offset(w * 0.50f, h * 0.50f))
        drawCircle(ink.copy(alpha = 0.16f), radius = w * 0.42f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(1.dp.toPx()))

        // Shoulders & sweater
        val shoulders = Path().apply {
            moveTo(w * 0.22f, h * 0.84f)
            quadraticTo(w * 0.30f, h * 0.64f, w * 0.50f, h * 0.64f)
            quadraticTo(w * 0.70f, h * 0.64f, w * 0.78f, h * 0.84f)
            close()
        }
        drawPath(shoulders, color = c.card)
        drawPath(shoulders, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

        // Long hair back
        val hair = Path().apply {
            moveTo(w * 0.30f, h * 0.66f)
            quadraticTo(w * 0.28f, h * 0.22f, w * 0.50f, h * 0.20f)
            quadraticTo(w * 0.72f, h * 0.22f, w * 0.70f, h * 0.66f)
            close()
        }
        drawPath(hair, color = ink)

        // Face
        drawCircle(c.card, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.44f))
        drawCircle(ink, radius = w * 0.135f, center = Offset(w * 0.50f, h * 0.44f), style = Stroke(stroke))
        drawCircle(ink, radius = 1.8.dp.toPx(), center = Offset(w * 0.45f, h * 0.43f))
        drawCircle(ink, radius = 1.8.dp.toPx(), center = Offset(w * 0.55f, h * 0.43f))
        drawArc(ink, 20f, 140f, false, Offset(w * 0.45f, h * 0.47f), Size(w * 0.10f, h * 0.05f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))

        // Headphone band & earcups
        drawArc(ink, 185f, 170f, false, Offset(w * 0.33f, h * 0.23f), Size(w * 0.34f, h * 0.34f), style = Stroke(stroke * 1.4f, cap = StrokeCap.Round))
        drawRoundRect(c.card, Offset(w * 0.31f, h * 0.39f), Size(w * 0.07f, h * 0.13f), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.31f, h * 0.39f), Size(w * 0.07f, h * 0.13f), CornerRadius(6.dp.toPx(), 6.dp.toPx()), style = Stroke(stroke))
        drawRoundRect(c.card, Offset(w * 0.62f, h * 0.39f), Size(w * 0.07f, h * 0.13f), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.62f, h * 0.39f), Size(w * 0.07f, h * 0.13f), CornerRadius(6.dp.toPx(), 6.dp.toPx()), style = Stroke(stroke))
    }
}

/** Screen 08: Framed hand-drawn tutor portrait for the 2x2 Gemini voice selection grid. */
@Composable
fun GeminiVoicePortraitCardArt(
    voiceId: String,
    isFemale: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 88.dp
) {
    val c = MaterialTheme.speakX
    val bgTint = when (voiceId) {
        "Kore", "Leda" -> c.goldSoft
        "Puck", "Fenrir" -> c.emeraldSoft
        "Aoede", "Zephyr" -> c.accentSoft
        else -> c.inset
    }

    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = bgTint,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = size.width
            val h = size.height
            val ink = c.ink
            val stroke = 1.7.dp.toPx()

            // Soft ochre halo behind portrait
            drawCircle(c.goldFill.copy(alpha = 0.45f), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.48f))

            // Hair silhouette behind head for female voices
            if (isFemale) {
                val longHair = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    quadraticTo(w * 0.26f, h * 0.20f, w * 0.50f, h * 0.18f)
                    quadraticTo(w * 0.74f, h * 0.20f, w * 0.72f, h * 0.72f)
                    close()
                }
                drawPath(longHair, color = ink)
            }

            // Shoulders
            val shoulders = Path().apply {
                moveTo(w * 0.20f, h * 0.96f)
                quadraticTo(w * 0.28f, h * 0.70f, w * 0.50f, h * 0.70f)
                quadraticTo(w * 0.72f, h * 0.70f, w * 0.80f, h * 0.96f)
                close()
            }
            drawPath(shoulders, color = c.card)
            drawPath(shoulders, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

            // Face
            drawCircle(c.card, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.46f))
            drawCircle(ink, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.46f), style = Stroke(stroke))

            // Top hair cap
            drawArc(
                color = ink,
                startAngle = 190f,
                sweepAngle = 165f,
                useCenter = true,
                topLeft = Offset(w * 0.32f, h * 0.25f),
                size = Size(w * 0.36f, h * 0.25f)
            )

            // Eyes & smile (distinct subtle glasses for Charon / Orus)
            drawCircle(ink, radius = 1.7.dp.toPx(), center = Offset(w * 0.43f, h * 0.46f))
            drawCircle(ink, radius = 1.7.dp.toPx(), center = Offset(w * 0.57f, h * 0.46f))
            if (voiceId == "Charon" || voiceId == "Orus") {
                drawCircle(ink, radius = w * 0.06f, center = Offset(w * 0.43f, h * 0.46f), style = Stroke(1.1.dp.toPx()))
                drawCircle(ink, radius = w * 0.06f, center = Offset(w * 0.57f, h * 0.46f), style = Stroke(1.1.dp.toPx()))
                drawLine(ink, Offset(w * 0.49f, h * 0.46f), Offset(w * 0.51f, h * 0.46f), strokeWidth = 1.1.dp.toPx())
            }
            drawArc(ink, 20f, 140f, false, Offset(w * 0.44f, h * 0.51f), Size(w * 0.12f, h * 0.06f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))
        }
    }
}

/** Screen 11: Bottom-right reader artwork for Grammar Made Simple. */
@Composable
fun GrammarBottomReaderArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp
) {
    ReadingStudioReaderArt(modifier = modifier, sizeDp = sizeDp)
}

/** Screen 14: Full-width architectural editorial story banner matching "A New Beginning". */
@Composable
fun ReadingEditorialBannerArt(
    category: String,
    index: Int,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { contentDescription = "Editorial illustration for reading story" },
        shape = SpeakXShape.card,
        color = c.skySoft,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ink = c.ink
            val stroke = 1.8.dp.toPx()

            // Soft sky wash + warm sun
            drawCircle(c.goldFill.copy(alpha = 0.52f), radius = h * 0.24f, center = Offset(w * 0.24f, h * 0.30f))
            drawCircle(c.accentSoft.copy(alpha = 0.72f), radius = h * 0.30f, center = Offset(w * 0.78f, h * 0.26f))

            when ((index + kotlin.math.abs(category.hashCode())) % 3) {
                0 -> {
                    // Classical clocktower & stone skyline (Screen 14 Big Ben motif)
                    drawRect(c.card, Offset(w * 0.12f, h * 0.52f), Size(w * 0.44f, h * 0.48f))
                    drawRect(ink, Offset(w * 0.12f, h * 0.52f), Size(w * 0.44f, h * 0.48f), style = Stroke(stroke))
                    // Gothic windows
                    listOf(0.18f, 0.28f, 0.38f, 0.48f).forEach { xf ->
                        drawRoundRect(c.inset, Offset(w * xf, h * 0.62f), Size(w * 0.045f, h * 0.14f), CornerRadius(6f, 6f))
                        drawRoundRect(ink, Offset(w * xf, h * 0.62f), Size(w * 0.045f, h * 0.14f), CornerRadius(6f, 6f), style = Stroke(stroke * 0.75f))
                    }
                    // Clocktower
                    drawRect(c.goldSoft, Offset(w * 0.56f, h * 0.24f), Size(w * 0.22f, h * 0.76f))
                    drawRect(ink, Offset(w * 0.56f, h * 0.24f), Size(w * 0.22f, h * 0.76f), style = Stroke(stroke))
                    val spire = Path().apply {
                        moveTo(w * 0.55f, h * 0.24f)
                        lineTo(w * 0.67f, h * 0.07f)
                        lineTo(w * 0.79f, h * 0.24f)
                        close()
                    }
                    drawPath(spire, color = c.ink.copy(alpha = 0.85f))
                    drawCircle(c.card, radius = h * 0.11f, center = Offset(w * 0.67f, h * 0.40f))
                    drawCircle(ink, radius = h * 0.11f, center = Offset(w * 0.67f, h * 0.40f), style = Stroke(stroke))
                    drawLine(ink, Offset(w * 0.67f, h * 0.40f), Offset(w * 0.67f, h * 0.33f), strokeWidth = stroke * 0.8f)
                    drawLine(ink, Offset(w * 0.67f, h * 0.40f), Offset(w * 0.71f, h * 0.42f), strokeWidth = stroke * 0.8f)
                }
                1 -> {
                    // Botanical arches & sage trees
                    drawRect(c.card, Offset(w * 0.16f, h * 0.40f), Size(w * 0.48f, h * 0.60f))
                    drawRect(ink, Offset(w * 0.16f, h * 0.40f), Size(w * 0.48f, h * 0.60f), style = Stroke(stroke))
                    drawCircle(c.emeraldFill, radius = h * 0.18f, center = Offset(w * 0.78f, h * 0.58f))
                    drawCircle(ink, radius = h * 0.18f, center = Offset(w * 0.78f, h * 0.58f), style = Stroke(stroke))
                    drawLine(ink, Offset(w * 0.78f, h * 0.76f), Offset(w * 0.78f, h * 0.98f), strokeWidth = stroke)
                }
                else -> {
                    // Evening horizon & train station
                    val hill = Path().apply {
                        moveTo(0f, h * 0.85f)
                        quadraticTo(w * 0.45f, h * 0.46f, w, h * 0.78f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(hill, color = c.emeraldFill.copy(alpha = 0.78f))
                    drawRect(c.card, Offset(w * 0.48f, h * 0.52f), Size(w * 0.34f, h * 0.36f))
                    drawRect(ink, Offset(w * 0.48f, h * 0.52f), Size(w * 0.34f, h * 0.36f), style = Stroke(stroke))
                }
            }
        }
    }
}

/** Screen 15: Runner carrying checkered flag over sage hill & warm ochre sky. */
@Composable
fun PracticeRunnerFlagArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { contentDescription = "Illustration of a runner waving a checkered finish flag" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 2.2.dp.toPx()

        // Warm ochre sun wash behind runner
        drawCircle(c.goldFill.copy(alpha = 0.72f), radius = h * 0.34f, center = Offset(w * 0.34f, h * 0.46f))

        // Flag pole + checkered banner
        val poleBase = Offset(w * 0.48f, h * 0.52f)
        val poleTop = Offset(w * 0.72f, h * 0.16f)
        drawLine(ink, poleBase, poleTop, strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
        val flag = Path().apply {
            moveTo(poleTop.x, poleTop.y)
            lineTo(w * 0.90f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.40f)
            lineTo(w * 0.62f, h * 0.32f)
            close()
        }
        drawPath(flag, color = c.card)
        drawPath(flag, color = ink, style = Stroke(stroke * 0.9f, join = StrokeJoin.Round))
        // Checkered accents inside flag
        drawRect(ink, Offset(w * 0.70f, h * 0.21f), Size(w * 0.06f, h * 0.06f))
        drawRect(ink, Offset(w * 0.78f, h * 0.26f), Size(w * 0.055f, h * 0.06f))
        drawRect(ink, Offset(w * 0.66f, h * 0.27f), Size(w * 0.055f, h * 0.06f))

        // Runner silhouette
        drawCircle(ink, radius = 9.dp.toPx(), center = Offset(w * 0.42f, h * 0.28f))
        val body = Path().apply {
            moveTo(w * 0.34f, h * 0.38f)
            lineTo(w * 0.47f, h * 0.38f)
            lineTo(w * 0.44f, h * 0.64f)
            lineTo(w * 0.33f, h * 0.64f)
            close()
        }
        drawPath(body, color = ink)
        // Extended legs & trailing arm
        drawLine(ink, Offset(w * 0.36f, h * 0.63f), Offset(w * 0.24f, h * 0.90f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ink, Offset(w * 0.42f, h * 0.63f), Offset(w * 0.56f, h * 0.86f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ink, Offset(w * 0.45f, h * 0.42f), poleBase, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(ink, Offset(w * 0.35f, h * 0.42f), Offset(w * 0.24f, h * 0.52f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)

        // Sage hill under feet
        val hill = Path().apply {
            moveTo(0f, h * 0.92f)
            quadraticTo(w * 0.48f, h * 0.78f, w, h * 0.86f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(hill, color = c.emeraldFill.copy(alpha = 0.82f))
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.92f)
                quadraticTo(w * 0.48f, h * 0.78f, w, h * 0.86f)
            },
            color = ink,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}

// =============================================================================================
// Shared Legacy / Auxiliary Editorial Illustrations (kept cleanly on SpeakX theme tokens)
// =============================================================================================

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

        drawCircle(c.goldFill.copy(alpha = 0.55f), radius = w * 0.36f, center = Offset(w * 0.62f, h * 0.56f))
        drawCircle(c.accentFill.copy(alpha = 0.38f), radius = w * 0.24f, center = Offset(w * 0.36f, h * 0.68f))

        val rays = listOf(
            Offset(w * 0.22f, h * 0.38f) to Offset(w * 0.12f, h * 0.34f),
            Offset(w * 0.26f, h * 0.27f) to Offset(w * 0.18f, h * 0.20f),
            Offset(w * 0.35f, h * 0.20f) to Offset(w * 0.31f, h * 0.11f),
            Offset(w * 0.22f, h * 0.50f) to Offset(w * 0.12f, h * 0.52f)
        )
        rays.forEach { (start, end) ->
            drawLine(ink.copy(alpha = 0.72f), start, end, strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        }

        val torso = Path().apply {
            moveTo(w * 0.26f, h * 0.94f)
            quadraticTo(w * 0.36f, h * 0.68f, w * 0.62f, h * 0.70f)
            quadraticTo(w * 0.82f, h * 0.72f, w * 0.88f, h * 0.94f)
            close()
        }
        drawPath(torso, color = c.goldFill.copy(alpha = 0.85f))
        drawPath(torso, color = ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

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

        val hair = Path().apply {
            moveTo(w * 0.43f, h * 0.30f)
            quadraticTo(w * 0.58f, h * 0.16f, w * 0.76f, h * 0.29f)
            quadraticTo(w * 0.83f, h * 0.42f, w * 0.76f, h * 0.56f)
            quadraticTo(w * 0.68f, h * 0.52f, w * 0.66f, h * 0.40f)
            quadraticTo(w * 0.55f, h * 0.33f, w * 0.43f, h * 0.30f)
            close()
        }
        drawPath(hair, color = ink)

        drawArc(ink, 15f, 150f, false, Offset(w * 0.43f, h * 0.37f), Size(w * 0.08f, h * 0.05f), style = Stroke(stroke * 0.85f, cap = StrokeCap.Round))
        drawArc(ink, 15f, 110f, false, Offset(w * 0.40f, h * 0.47f), Size(w * 0.09f, h * 0.05f), style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))

        drawArc(ink, 215f, 125f, false, Offset(w * 0.42f, h * 0.20f), Size(w * 0.36f, h * 0.36f), style = Stroke(stroke * 1.4f, cap = StrokeCap.Round))
        drawCircle(c.card, radius = w * 0.095f, center = Offset(w * 0.62f, h * 0.44f))
        drawCircle(ink, radius = w * 0.095f, center = Offset(w * 0.62f, h * 0.44f), style = Stroke(stroke))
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

        drawCircle(c.emeraldFill.copy(alpha = 0.45f), radius = w * 0.32f, center = Offset(w * 0.64f, h * 0.46f))
        drawCircle(c.goldFill.copy(alpha = 0.42f), radius = w * 0.16f, center = Offset(w * 0.30f, h * 0.34f))

        drawLine(ink, Offset(w * 0.24f, h * 0.84f), Offset(w * 0.28f, h * 0.46f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
        drawOval(c.emeraldFill, Offset(w * 0.12f, h * 0.44f), Size(w * 0.14f, h * 0.09f))
        drawOval(ink, Offset(w * 0.12f, h * 0.44f), Size(w * 0.14f, h * 0.09f), style = Stroke(stroke * 0.8f))
        drawOval(c.emeraldFill, Offset(w * 0.26f, h * 0.56f), Size(w * 0.14f, h * 0.09f))
        drawOval(ink, Offset(w * 0.26f, h * 0.56f), Size(w * 0.14f, h * 0.09f), style = Stroke(stroke * 0.8f))

        drawCircle(c.card, radius = w * 0.13f, center = Offset(w * 0.64f, h * 0.32f))
        drawCircle(ink, radius = w * 0.13f, center = Offset(w * 0.64f, h * 0.32f), style = Stroke(stroke))
        drawArc(ink, 190f, 180f, true, Offset(w * 0.50f, h * 0.17f), Size(w * 0.28f, h * 0.22f))
        val sweater = Path().apply {
            moveTo(w * 0.44f, h * 0.82f)
            quadraticTo(w * 0.52f, h * 0.50f, w * 0.64f, h * 0.50f)
            quadraticTo(w * 0.78f, h * 0.50f, w * 0.84f, h * 0.82f)
            close()
        }
        drawPath(sweater, color = c.goldFill)
        drawPath(sweater, color = ink, style = Stroke(stroke, join = StrokeJoin.Round))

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

        if (isSpeaking || isListening) {
            drawCircle(
                color = (if (isSpeaking) c.accentFill else c.emeraldFill).copy(alpha = 0.24f + 0.14f * pulse),
                radius = w * (0.44f + 0.05f * pulse),
                center = Offset(w * 0.5f, h * 0.52f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        drawCircle(c.accentFill.copy(alpha = 0.68f), radius = w * 0.39f, center = Offset(w * 0.50f, h * 0.52f))

        val shoulders = Path().apply {
            moveTo(w * 0.22f, h * 0.88f)
            quadraticTo(w * 0.28f, h * 0.68f, w * 0.50f, h * 0.68f)
            quadraticTo(w * 0.72f, h * 0.68f, w * 0.78f, h * 0.88f)
            close()
        }
        drawPath(shoulders, color = c.card)
        drawPath(shoulders, color = ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val hair = Path().apply {
            moveTo(w * 0.31f, h * 0.62f)
            quadraticTo(w * 0.28f, h * 0.24f, w * 0.50f, h * 0.22f)
            quadraticTo(w * 0.72f, h * 0.24f, w * 0.69f, h * 0.62f)
            close()
        }
        drawPath(hair, color = ink)

        drawRoundRect(c.card, Offset(w * 0.44f, h * 0.56f), Size(w * 0.12f, h * 0.14f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawCircle(c.card, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.45f))
        drawCircle(ink, radius = w * 0.145f, center = Offset(w * 0.50f, h * 0.45f), style = Stroke(stroke))

        val bangs = Path().apply {
            moveTo(w * 0.36f, h * 0.40f)
            quadraticTo(w * 0.50f, h * 0.27f, w * 0.64f, h * 0.40f)
            quadraticTo(w * 0.56f, h * 0.35f, w * 0.48f, h * 0.37f)
            quadraticTo(w * 0.41f, h * 0.37f, w * 0.36f, h * 0.40f)
            close()
        }
        drawPath(bangs, color = ink)

        drawCircle(ink, radius = 1.9.dp.toPx(), center = Offset(w * 0.445f, h * 0.445f))
        drawCircle(ink, radius = 1.9.dp.toPx(), center = Offset(w * 0.555f, h * 0.445f))
        drawArc(ink, 20f, 140f, false, Offset(w * 0.44f, h * 0.48f), Size(w * 0.12f, h * 0.065f), style = Stroke(stroke * 0.9f, cap = StrokeCap.Round))

        drawArc(ink, 185f, 170f, false, Offset(w * 0.32f, h * 0.24f), Size(w * 0.36f, h * 0.36f), style = Stroke(stroke * 1.3f, cap = StrokeCap.Round))
        drawRoundRect(c.card, Offset(w * 0.305f, h * 0.40f), Size(w * 0.065f, h * 0.12f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.305f, h * 0.40f), Size(w * 0.065f, h * 0.12f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke * 0.9f))
        drawRoundRect(c.card, Offset(w * 0.63f, h * 0.40f), Size(w * 0.065f, h * 0.12f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.63f, h * 0.40f), Size(w * 0.065f, h * 0.12f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke * 0.9f))
        drawLine(ink, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.46f, h * 0.56f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
        drawCircle(ink, radius = 2.6.dp.toPx(), center = Offset(w * 0.465f, h * 0.565f))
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
                    drawCircle(c.accentFill.copy(alpha = 0.55f), radius = w * 0.30f, center = Offset(w * 0.65f, h * 0.32f))
                    drawRect(c.card, topLeft = Offset(w * 0.14f, h * 0.38f), size = Size(w * 0.24f, h * 0.50f))
                    drawRect(ink, topLeft = Offset(w * 0.14f, h * 0.38f), size = Size(w * 0.24f, h * 0.50f), style = Stroke(stroke))
                    drawRect(c.goldSoft, topLeft = Offset(w * 0.42f, h * 0.24f), size = Size(w * 0.26f, h * 0.64f))
                    drawRect(ink, topLeft = Offset(w * 0.42f, h * 0.24f), size = Size(w * 0.26f, h * 0.64f), style = Stroke(stroke))
                    drawRect(c.emeraldSoft, topLeft = Offset(w * 0.72f, h * 0.46f), size = Size(w * 0.18f, h * 0.42f))
                    drawRect(ink, topLeft = Offset(w * 0.72f, h * 0.46f), size = Size(w * 0.18f, h * 0.42f), style = Stroke(stroke))
                }
                1 -> {
                    drawCircle(c.goldFill.copy(alpha = 0.5f), radius = w * 0.18f, center = Offset(w * 0.72f, h * 0.28f))
                    drawRect(c.card, topLeft = Offset(w * 0.14f, h * 0.36f), size = Size(w * 0.52f, h * 0.52f))
                    drawRect(ink, topLeft = Offset(w * 0.14f, h * 0.36f), size = Size(w * 0.52f, h * 0.52f), style = Stroke(stroke))
                    drawCircle(c.emeraldFill, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.56f))
                    drawCircle(ink, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.56f), style = Stroke(stroke))
                    drawLine(ink, Offset(w * 0.76f, h * 0.72f), Offset(w * 0.76f, h * 0.88f), strokeWidth = stroke)
                }
                else -> {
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

/** Stacked books + botanical leaf sprig for archival empty states. */
@Composable
fun BookLeafArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 96.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of stacked books with a botanical leaf" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.8.dp.toPx()

        drawCircle(c.accentSoft.copy(alpha = 0.72f), radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.52f))

        // Botanical sprig rising from top-right
        drawLine(ink, Offset(w * 0.58f, h * 0.56f), Offset(w * 0.72f, h * 0.16f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawOval(c.emeraldFill, Offset(w * 0.64f, h * 0.16f), Size(w * 0.12f, h * 0.18f))
        drawOval(ink, Offset(w * 0.64f, h * 0.16f), Size(w * 0.12f, h * 0.18f), style = Stroke(stroke * 0.75f))
        drawOval(c.emeraldFill, Offset(w * 0.48f, h * 0.26f), Size(w * 0.12f, h * 0.16f))
        drawOval(ink, Offset(w * 0.48f, h * 0.26f), Size(w * 0.12f, h * 0.16f), style = Stroke(stroke * 0.75f))

        // Stacked books
        drawRoundRect(c.goldSoft, Offset(w * 0.18f, h * 0.68f), Size(w * 0.62f, h * 0.15f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.18f, h * 0.68f), Size(w * 0.62f, h * 0.15f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke))
        drawRoundRect(c.card, Offset(w * 0.22f, h * 0.53f), Size(w * 0.54f, h * 0.14f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.22f, h * 0.53f), Size(w * 0.54f, h * 0.14f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke))
    }
}

