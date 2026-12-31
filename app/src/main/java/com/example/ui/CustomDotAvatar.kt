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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.TutorLook
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val DotEyeDark = Color(0xFF17131E)
private val BlushSoft = Color(0xFFFF8890)

/**
 * Renders each locked tutor's permanent, signature 3D ChatGPT-Dots-style character avatar:
 * - Koda: Warm Golden 3D Classic Dot
 * - Polaris: Royal Lavender 3D Gentleman
 * - Eris: Rose-Coral 3D Heart
 * - Equinox: Sky-Cyan 3D Music Lover
 *
 * Layered volumetric radial shading, soft contact shadows, glossy top-left specular arcs,
 * rim bounce light, and dual-catchlight 3D eyes deliver plush 3D depth on every screen.
 */
@Composable
internal fun TutorAvatarView(
    modifier: Modifier,
    label: String,
    voiceId: String,
    look: TutorLook = fixedLookForCoach(voiceId),
    speaking: Boolean = false,
    listening: Boolean = false,
    thinking: Boolean = false,
    connecting: Boolean = false,
    paused: Boolean = false,
    energy: Float = 0f,
    showWaveMeter: Boolean = false,
    reduced: Boolean = LocalReducedMotion.current
) {
    // Always bind to the locked tutor's own permanent 3D character avatar
    val fixedLook = fixedLookForCoach(voiceId)
    val palette = tutorLookAccent(fixedLook, voiceId)
    val animate = !paused && !reduced
    val clock = if (animate) {
        rememberInfiniteTransition(label = "Tutor3DDot").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (speaking) 1700 else 4400, easing = LinearEasing)),
            label = "DotPhase"
        )
    } else null
    val smoothEnergy by animateFloatAsState(
        targetValue = if (listening && animate) energy.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "DotMicEnergy"
    )

    Canvas(modifier.semantics { contentDescription = "$label tutor avatar" }) {
        val phase = clock?.value ?: 0f
        val theta = phase * 2f * PI.toFloat()
        val viewW = if (showWaveMeter) 196f else 168f
        val viewH = if (showWaveMeter) 208f else 176f
        val scale = minOf(size.width / viewW, size.height / viewH)
        val offsetX = (size.width - 160f * scale) / 2f
        val offsetY = (size.height - (if (showWaveMeter) 194f else 168f) * scale) / 2f

        val floatY = if (animate) sin(theta) * (if (thinking) 4.8f else 3.2f) else 0f
        val talkScaleX = if (animate && speaking) 1f + 0.042f * sin(theta * 4f) else 1f
        val talkScaleY = if (animate && speaking) 1f - 0.045f * sin(theta * 4f) else 1f
        val tiltDeg = when {
            !animate -> 0f
            fixedLook == TutorLook.MUSIC_LOVER -> sin(theta * 2f) * 3.8f
            thinking -> sin(theta) * 4.2f
            speaking -> sin(theta * 2f) * 1.4f
            else -> sin(theta) * 2.1f
        }
        val blink = if (paused) 0.14f else {
            val b = phase % 1f
            if (animate && b in 0.46f..0.495f) 0.12f else 1f
        }

        // Rich 3D volumetric sphere shading (off-center highlight -> saturated mid -> deep core -> bounce rim)
        val bodyBrush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.88f),
            0.22f to palette.wash,
            0.58f to palette.tone,
            0.88f to palette.shade,
            1f to Color(
                red = (palette.shade.red * 0.72f).coerceIn(0f, 1f),
                green = (palette.shade.green * 0.72f).coerceIn(0f, 1f),
                blue = (palette.shade.blue * 0.78f).coerceIn(0f, 1f)
            ),
            center = Offset(52f, 38f),
            radius = 128f
        )
        val rimGlow = Brush.radialGradient(
            0f to Color.Transparent,
            0.70f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.45f),
            center = Offset(108f, 118f),
            radius = 112f
        )
        val edgeColor = Color(
            red = (palette.shade.red * 0.56f).coerceIn(0f, 1f),
            green = (palette.shade.green * 0.56f).coerceIn(0f, 1f),
            blue = (palette.shade.blue * 0.62f).coerceIn(0f, 1f),
            alpha = 0.42f
        )

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, Offset.Zero)
        }) {
            // Soft floating 3D ground contact shadow (shrinks subtly as tutor floats higher)
            val shadowScale = (1f - floatY * 0.018f).coerceIn(0.85f, 1.12f)
            val shadowW = 92f * shadowScale
            drawOval(
                brush = Brush.radialGradient(
                    0f to palette.shade.copy(alpha = 0.30f),
                    0.65f to palette.shade.copy(alpha = 0.12f),
                    1f to Color.Transparent,
                    center = Offset(80f, 158f),
                    radius = shadowW * 0.55f
                ),
                topLeft = Offset(80f - shadowW / 2f, 149f),
                size = Size(shadowW, 18f)
            )

            withTransform({
                translate(0f, floatY)
                scale(talkScaleX, talkScaleY, Offset(80f, 80f))
                rotate(tiltDeg, Offset(80f, 80f))
            }) {
                when (fixedLook) {
                    TutorLook.HEART -> draw3DHeartCharacter(bodyBrush, rimGlow, edgeColor, blink, animate, phase)
                    TutorLook.GENTLEMAN -> draw3DGentlemanCharacter(bodyBrush, rimGlow, edgeColor, blink, animate, phase)
                    TutorLook.MUSIC_LOVER -> draw3DMusicLoverCharacter(bodyBrush, rimGlow, edgeColor, blink, animate, phase)
                    else -> draw3DClassicDotCharacter(bodyBrush, rimGlow, edgeColor, blink)
                }
            }

            if (showWaveMeter) {
                val baseBars = floatArrayOf(5f, 9f, 16f, 12f, 21f, 10f, 14f, 8f, 5f)
                val barSpeed = if (speaking) 8f else 2f
                baseBars.forEachIndexed { idx, baseH ->
                    val wave = when {
                        !animate -> 0.5f
                        speaking -> 0.45f + 0.85f * abs(sin(theta * barSpeed + idx * 0.7f))
                        listening -> 0.35f + (0.65f + smoothEnergy * 0.8f) * abs(sin(theta * 3f + idx * 0.6f))
                        else -> 0.4f + 0.45f * abs(sin(theta * 1.4f + idx * 0.55f))
                    }
                    val h = (baseH * wave).coerceIn(4f, 28f)
                    drawRoundRect(
                        color = palette.shade.copy(alpha = 0.82f),
                        topLeft = Offset(46f + 8f * idx, 181f - h / 2f),
                        size = Size(4.5f, h),
                        cornerRadius = CornerRadius(2.25f, 2.25f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGlossyEyes(cxLeft: Float, cy: Float, r: Float, blink: Float) {
    val ry = r * 1.42f * blink
    for (x in floatArrayOf(cxLeft, 160f - cxLeft)) {
        // Subtle recessed socket shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(x - r - 1f, cy - ry + 1.2f),
            size = Size((r + 1f) * 2f, maxOf(2f, ry * 2f + 1f))
        )
        // Glossy 3D pupil
        drawOval(
            brush = Brush.verticalGradient(
                0f to Color(0xFF2D273A),
                1f to DotEyeDark,
                startY = cy - ry,
                endY = cy + ry
            ),
            topLeft = Offset(x - r, cy - ry),
            size = Size(r * 2f, maxOf(1.8f, ry * 2f))
        )
        // Dual specular catchlights for lifelike depth
        if (blink > 0.38f) {
            drawCircle(Color.White.copy(alpha = 0.92f), radius = r * 0.34f, center = Offset(x + r * 0.24f, cy - ry * 0.36f))
            drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.16f, center = Offset(x - r * 0.22f, cy + ry * 0.28f))
        }
    }
}

private fun DrawScope.drawSoftCheeks(xLeft: Float, y: Float) {
    for (x in floatArrayOf(xLeft, 160f - xLeft)) {
        drawOval(
            brush = Brush.radialGradient(
                0f to BlushSoft.copy(alpha = 0.45f),
                1f to Color.Transparent,
                center = Offset(x, y),
                radius = 12f
            ),
            topLeft = Offset(x - 12f, y - 8f),
            size = Size(24f, 16f)
        )
    }
}

/** Koda — Plush golden-amber 3D multi-lobed dot sphere. */
private fun DrawScope.draw3DClassicDotCharacter(
    brush: Brush,
    rimGlow: Brush,
    edgeColor: Color,
    blink: Float
) {
    val lobes = 6
    val ringR = 39f
    val lobeR = 34f
    val phaseOff = 0.28f

    // Deep soft under-body shadow pass
    drawCircle(edgeColor.copy(alpha = 0.24f), 60f, Offset(80f, 84f))
    for (j in 0 until lobes) {
        val a = j * 2f * PI.toFloat() / lobes + phaseOff
        drawCircle(edgeColor.copy(alpha = 0.24f), lobeR + 1.5f, Offset(80f + cos(a) * ringR, 84f + sin(a) * ringR))
    }
    // Volumetric 3D fill pass
    drawCircle(brush, 58f, Offset(80f, 79f))
    for (j in 0 until lobes) {
        val a = j * 2f * PI.toFloat() / lobes + phaseOff
        val r = lobeR + sin(2f * a) * 2.2f
        drawCircle(brush, r, Offset(80f + cos(a) * ringR, 79f + sin(a) * ringR))
    }
    // Subtle lower bounce rim glow
    drawCircle(rimGlow, 56f, Offset(80f, 79f))
    // Curved glossy specular highlight (ChatGPT Dots sheen)
    drawOval(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.72f),
            1f to Color.Transparent,
            center = Offset(55f, 41f),
            radius = 28f
        ),
        topLeft = Offset(34f, 25f),
        size = Size(44f, 28f)
    )
    drawSoftCheeks(46f, 94f)
    drawGlossyEyes(64f, 78f, 6.2f, blink)
    val smile = Path().apply { moveTo(73f, 97f); quadraticTo(80f, 104f, 87f, 97f) }
    drawPath(smile, DotEyeDark.copy(alpha = 0.78f), style = Stroke(2.8f, cap = StrokeCap.Round))
}

/** Polaris — Royal lavender 3D Gentleman dot with sculpted top hat, monocle & bow tie. */
private fun DrawScope.draw3DGentlemanCharacter(
    brush: Brush,
    rimGlow: Brush,
    edgeColor: Color,
    blink: Float,
    animate: Boolean,
    phase: Float
) {
    val body = Path().apply {
        moveTo(66f, 31f)
        cubicTo(74f, 14f, 88f, 14f, 96f, 32f)
        lineTo(146f, 118f)
        cubicTo(156f, 138f, 144f, 145f, 126f, 145f)
        lineTo(34f, 145f)
        cubicTo(16f, 145f, 4f, 138f, 14f, 118f)
        close()
    }
    drawPath(body, edgeColor.copy(alpha = 0.30f), style = Stroke(4f, join = StrokeJoin.Round))
    drawPath(body, brush)
    drawPath(body, rimGlow)
    // Glossy left slope sheen
    val sheen = Path().apply { moveTo(58f, 46f); lineTo(29f, 112f) }
    drawPath(sheen, Color.White.copy(alpha = 0.42f), style = Stroke(8f, cap = StrokeCap.Round))

    // Subtle 3D top hat
    val hatTip = if (animate && (phase % 1f) in 0.67f..0.85f) {
        sin((((phase % 1f) - 0.67f) / 0.18f) * PI.toFloat())
    } else 0f
    withTransform({
        translate(0f, -5.5f * hatTip)
        rotate(-8f - 8f * hatTip, Offset(80f, 35f))
    }) {
        val crownBrush = Brush.linearGradient(
            0f to Color(0xFF4B4263),
            0.5f to Color(0xFF282238),
            1f to Color(0xFF171324),
            start = Offset(49f, 12f),
            end = Offset(109f, 39f)
        )
        val crown = Path().apply {
            moveTo(54f, 39f); lineTo(50f, 13f)
            quadraticTo(80f, 5f, 108f, 13f); lineTo(104f, 39f); close()
        }
        drawPath(crown, crownBrush)
        val band = Path().apply {
            moveTo(53f, 28f); quadraticTo(79f, 24f, 106f, 28f)
            lineTo(104f, 36f); lineTo(54f, 36f); close()
        }
        drawPath(band, Color(0xFFFFCF5C))
        val brim = Path().apply {
            moveTo(41f, 37f); quadraticTo(78f, 29f, 119f, 37f)
            quadraticTo(125f, 46f, 80f, 46f)
            quadraticTo(35f, 46f, 41f, 37f); close()
        }
        drawPath(brim, Color(0xFF2E2840))
    }

    drawGlossyEyes(62f, 79f, 5.4f, blink)
    // Glossy monocle
    drawCircle(Color.White.copy(alpha = 0.25f), radius = 14f, center = Offset(99f, 79f))
    drawCircle(Color(0xFFFFD873), radius = 14f, center = Offset(99f, 79f), style = Stroke(2.2f))
    val chain = Path().apply { moveTo(113f, 79f); quadraticTo(118f, 102f, 131f, 110f) }
    drawPath(chain, Color(0xFFFFD873).copy(alpha = 0.85f), style = Stroke(1.8f, cap = StrokeCap.Round))

    // Sculpted mustache
    val mustache = Path().apply {
        moveTo(80f, 99f)
        cubicTo(66f, 88f, 60f, 110f, 48f, 99f)
        quadraticTo(58f, 116f, 80f, 105f)
        quadraticTo(102f, 116f, 112f, 99f)
        cubicTo(100f, 110f, 94f, 88f, 80f, 99f)
        close()
    }
    drawPath(mustache, DotEyeDark)

    // Plush 3D bow tie
    val bowBrush = Brush.linearGradient(
        listOf(Color(0xFFFF9684), Color(0xFFDF5242)),
        start = Offset(55f, 116f),
        end = Offset(105f, 140f)
    )
    val bow = Path().apply {
        moveTo(80f, 127f); quadraticTo(51f, 110f, 57f, 139f)
        lineTo(80f, 132f); lineTo(103f, 139f)
        quadraticTo(109f, 110f, 80f, 127f); close()
    }
    drawPath(bow, bowBrush)
    drawCircle(Color(0xFFFFD066), radius = 6.2f, center = Offset(80f, 129f))
}

/** Eris — Rose-coral plush 3D Heart with glossy rimless glasses. */
private fun DrawScope.draw3DHeartCharacter(
    brush: Brush,
    rimGlow: Brush,
    edgeColor: Color,
    blink: Float,
    animate: Boolean,
    phase: Float
) {
    val heart = Path().apply {
        moveTo(80f, 145f)
        cubicTo(69f, 145f, 10f, 100f, 10f, 57f)
        cubicTo(10f, 20f, 52f, 6f, 80f, 38f)
        cubicTo(108f, 6f, 150f, 20f, 150f, 57f)
        cubicTo(150f, 100f, 91f, 145f, 80f, 145f)
        close()
    }
    drawPath(heart, edgeColor.copy(alpha = 0.28f), style = Stroke(4f, join = StrokeJoin.Round))
    drawPath(heart, brush)
    drawPath(heart, rimGlow)

    // Plush specular pillow arcs on both upper lobes
    val hi = Path().apply { moveTo(24f, 52f); quadraticTo(28f, 31f, 49f, 29f) }
    drawPath(hi, Color.White.copy(alpha = 0.68f), style = Stroke(7f, cap = StrokeCap.Round))
    drawCircle(Color.White.copy(alpha = 0.45f), 6f, Offset(115f, 34f))

    // Translucent 3D glasses frames
    for (lx in floatArrayOf(27f, 87f)) {
        drawRoundRect(Color.White.copy(alpha = 0.26f), Offset(lx, 51f), Size(46f, 40f), CornerRadius(17f, 17f))
        drawRoundRect(Color(0xFF42202B).copy(alpha = 0.72f), Offset(lx, 51f), Size(46f, 40f), CornerRadius(17f, 17f), style = Stroke(3.6f))
    }
    val bridge = Path().apply { moveTo(73f, 68f); quadraticTo(80f, 62f, 87f, 68f) }
    drawPath(bridge, Color(0xFF42202B).copy(alpha = 0.72f), style = Stroke(3.4f, cap = StrokeCap.Round))

    drawSoftCheeks(46f, 97f)
    drawGlossyEyes(50f, 71f, 5.4f, blink)

    val shineAlpha = if (animate) (0.38f + 0.55f * abs(sin(phase * PI.toFloat() * 2f))) else 0.7f
    drawLine(Color.White.copy(alpha = shineAlpha), Offset(35f, 68f), Offset(44f, 59f), 3.4f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = shineAlpha), Offset(95f, 68f), Offset(104f, 59f), 3.4f, cap = StrokeCap.Round)

    val smile = Path().apply { moveTo(73f, 99f); quadraticTo(80f, 106f, 87f, 99f) }
    drawPath(smile, Color(0xFF42202B).copy(alpha = 0.80f), style = Stroke(2.8f, cap = StrokeCap.Round))
}

/** Equinox — Sky-cyan plush 3D Cloud Dot with sculpted headphones and floating note. */
private fun DrawScope.draw3DMusicLoverCharacter(
    brush: Brush,
    rimGlow: Brush,
    edgeColor: Color,
    blink: Float,
    animate: Boolean,
    phase: Float
) {
    val band = Path().apply { moveTo(18f, 85f); cubicTo(10f, -9f, 150f, -9f, 142f, 85f) }
    drawPath(band, Color(0xFF1D2944), style = Stroke(11.5f, cap = StrokeCap.Round))
    drawPath(band, Color(0xFFFFD873), style = Stroke(4.2f, cap = StrokeCap.Round))

    val cloud = Path().apply {
        moveTo(24f, 64f)
        cubicTo(24f, 33f, 58f, 20f, 78f, 33f)
        cubicTo(104f, 20f, 136f, 39f, 135f, 64f)
        cubicTo(158f, 85f, 139f, 119f, 124f, 120f)
        cubicTo(114f, 145f, 88f, 147f, 77f, 138f)
        cubicTo(58f, 150f, 31f, 138f, 31f, 120f)
        cubicTo(8f, 108f, 8f, 77f, 24f, 64f)
        close()
    }
    drawPath(cloud, edgeColor.copy(alpha = 0.28f), style = Stroke(4f, join = StrokeJoin.Round))
    drawPath(cloud, brush)
    drawPath(cloud, rimGlow)
    drawOval(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.72f),
            1f to Color.Transparent,
            center = Offset(58f, 44f),
            radius = 28f
        ),
        topLeft = Offset(38f, 28f),
        size = Size(42f, 26f)
    )

    drawSoftCheeks(48f, 97f)
    drawGlossyEyes(63f, 82f, 5.8f, blink)
    val smile = Path().apply { moveTo(74f, 100f); quadraticTo(80f, 106f, 86f, 100f) }
    drawPath(smile, DotEyeDark.copy(alpha = 0.80f), style = Stroke(2.8f, cap = StrokeCap.Round))

    // Sculpted 3D ear cups
    for (side in intArrayOf(0, 1)) {
        withTransform({
            if (side == 1) {
                translate(156f, 0f)
                scale(-1f, 1f, Offset.Zero)
            } else {
                translate(4f, 0f)
            }
        }) {
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFFFDE7A), Color(0xFFF0A92A))),
                Offset(1f, 72f), Size(20f, 38f), CornerRadius(10f, 10f)
            )
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF3E3656), Color(0xFF1F1A2D))),
                Offset(12f, 65f), Size(16f, 53f), CornerRadius(8f, 8f)
            )
            drawLine(Color.White.copy(alpha = 0.55f), Offset(17f, 74f), Offset(17f, 93f), 2.2f, cap = StrokeCap.Round)
        }
    }

    // Floating musical note
    val noteFrac = if (animate) (phase * 2.2f) % 1f else 0.5f
    val noteAlpha = if (animate) sin(noteFrac * PI.toFloat()).coerceIn(0f, 1f) else 0.9f
    withTransform({ translate(0f, -noteFrac * 10f) }) {
        val noteColor = Color(0xFF2A69DC).copy(alpha = noteAlpha)
        drawLine(noteColor, Offset(134f, 27f), Offset(134f, 8f), 2.8f, cap = StrokeCap.Round)
        drawLine(noteColor, Offset(134f, 8f), Offset(150f, 4f), 3.0f, cap = StrokeCap.Round)
        drawLine(noteColor, Offset(150f, 4f), Offset(150f, 22f), 2.8f, cap = StrokeCap.Round)
        drawOval(noteColor, Offset(125f, 24f), Size(10f, 6f))
        drawOval(noteColor, Offset(141f, 19f), Size(10f, 6f))
    }
}
