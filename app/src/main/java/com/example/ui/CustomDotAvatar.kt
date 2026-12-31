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
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val DotInk = Color(0xFF201D26)
private val BlushPink = Color(0xFFFF8A76)

private data class DotPalette(val tone: Color, val wash: Color, val shade: Color)

private fun dotPaletteFor(look: TutorLook, voiceId: String): DotPalette = when (look) {
    TutorLook.HEART -> DotPalette(Color(0xFFFF7C91), Color(0xFFFFE3E9), Color(0xFFDF465E))
    TutorLook.GENTLEMAN -> DotPalette(Color(0xFFBAA3FF), Color(0xFFEEE6FF), Color(0xFF8661D3))
    TutorLook.FROG -> DotPalette(Color(0xFF88DA83), Color(0xFFDEF7C8), Color(0xFF46B081))
    TutorLook.MUSIC_LOVER -> DotPalette(Color(0xFF60BAFF), Color(0xFFD8F1FF), Color(0xFF4577E5))
    else -> Sx.tutorAccent(voiceId).let { DotPalette(it.tone, it.wash, it.shade) }
}

/**
 * Unified tutor avatar renderer: delegates to the existing [TutorOrb] when [look] is
 * [TutorLook.CLASSIC_ORB], or draws the crisp Prototype-04 animated vector dot looks
 * (`Heart`, `Gentleman`, `Frog`, `Music lover`, `Classic Dot`) with optional 9-bar wave meter.
 */
@Composable
internal fun TutorAvatarView(
    modifier: Modifier,
    label: String,
    voiceId: String,
    look: TutorLook = TutorLook.CLASSIC_ORB,
    speaking: Boolean = false,
    listening: Boolean = false,
    thinking: Boolean = false,
    connecting: Boolean = false,
    paused: Boolean = false,
    energy: Float = 0f,
    showWaveMeter: Boolean = false,
    reduced: Boolean = LocalReducedMotion.current
) {
    if (look == TutorLook.CLASSIC_ORB) {
        TutorOrb(
            modifier = modifier,
            label = label,
            speaking = speaking,
            listening = listening,
            thinking = thinking,
            connecting = connecting,
            paused = paused,
            voiceId = voiceId,
            energy = energy,
            reduced = reduced
        )
        return
    }

    val palette = dotPaletteFor(look, voiceId)
    val animate = !paused && !reduced
    val clock = if (animate) {
        rememberInfiniteTransition(label = "CustomDot").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (speaking) 1900 else 4600, easing = LinearEasing)),
            label = "DotPhase"
        )
    } else null
    val smoothEnergy by animateFloatAsState(
        targetValue = if (listening && animate) energy.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "DotMicEnergy"
    )

    Canvas(modifier.semantics { contentDescription = "$label, ${look.label}" }) {
        val phase = clock?.value ?: 0f
        val theta = phase * 2f * PI.toFloat()
        val viewW = if (showWaveMeter) 208f else 168f
        val viewH = if (showWaveMeter) 212f else 168f
        val scale = minOf(size.width / viewW, size.height / viewH)
        val offsetX = (size.width - 160f * scale) / 2f
        val offsetY = (size.height - (if (showWaveMeter) 192f else 160f) * scale) / 2f

        val floatY = if (animate) sin(theta) * 3.5f else 0f
        val talkScaleX = if (animate && speaking) 1f + 0.035f * sin(theta * 4f) else 1f
        val talkScaleY = if (animate && speaking) 1f - 0.04f * sin(theta * 4f) else 1f
        val tiltDeg = when {
            !animate -> 0f
            look == TutorLook.MUSIC_LOVER -> sin(theta * 2f) * 4f
            speaking -> 0f
            else -> sin(theta) * 2f
        }
        val hopY = if (animate && look == TutorLook.FROG) {
            val k = (phase * 1.4f) % 1f
            if (k in 0.72f..0.88f) -6f * sin(((k - 0.72f) / 0.16f) * PI.toFloat()) else 0f
        } else 0f

        val blink = if (paused) 0.12f else {
            val b = phase % 1f
            if (animate && b in 0.46f..0.50f) 0.12f else 1f
        }

        val bodyBrush = Brush.radialGradient(
            0f to palette.wash,
            0.55f to palette.tone,
            1f to palette.shade,
            center = Offset(53f, 34f),
            radius = 140f
        )

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, Offset.Zero)
        }) {
            withTransform({
                translate(0f, floatY + hopY)
                scale(talkScaleX, talkScaleY, Offset(80f, 80f))
                rotate(tiltDeg, Offset(80f, 80f))
            }) {
                when (look) {
                    TutorLook.HEART -> drawHeartCharacter(bodyBrush, blink, animate, phase)
                    TutorLook.GENTLEMAN -> drawGentlemanCharacter(bodyBrush, blink, animate, phase)
                    TutorLook.FROG -> drawFrogCharacter(bodyBrush, blink)
                    TutorLook.MUSIC_LOVER -> drawMusicLoverCharacter(bodyBrush, blink, animate, phase)
                    else -> drawClassicDotCharacter(bodyBrush, voiceId, blink)
                }
            }

            if (showWaveMeter) {
                val baseBars = floatArrayOf(4f, 8f, 16f, 11f, 20f, 8f, 13f, 6f, 4f)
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
                        color = palette.shade,
                        topLeft = Offset(46f + 8f * idx, 178f - h / 2f),
                        size = Size(4f, h),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCharacterEyes(cxLeft: Float, cy: Float, r: Float, blink: Float) {
    val ry = r * 1.5f * blink
    for (x in floatArrayOf(cxLeft, 160f - cxLeft)) {
        drawOval(
            color = DotInk,
            topLeft = Offset(x - r, cy - ry),
            size = Size(r * 2f, maxOf(1.5f, ry * 2f))
        )
        if (blink > 0.4f) {
            drawCircle(Color.White, radius = r * 0.3f, center = Offset(x + r * 0.25f, cy - r * 0.55f))
        }
    }
}

private fun DrawScope.drawCheeks(xLeft: Float, y: Float) {
    for (x in floatArrayOf(xLeft, 160f - xLeft)) {
        drawOval(
            color = BlushPink.copy(alpha = 0.82f),
            topLeft = Offset(x - 8f, y - 4f),
            size = Size(16f, 8f)
        )
    }
}

private fun DrawScope.drawHeartCharacter(brush: Brush, blink: Float, animate: Boolean, phase: Float) {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val heart = Path().apply {
        moveTo(80f, 146f)
        cubicTo(70f, 146f, 8f, 99f, 8f, 56f)
        cubicTo(8f, 19f, 51f, 3f, 80f, 37f)
        cubicTo(109f, 3f, 152f, 19f, 152f, 56f)
        cubicTo(152f, 99f, 90f, 146f, 80f, 146f)
        close()
    }
    drawPath(heart, brush)
    drawPath(heart, DotInk, style = stroke)

    // Soft highlight arc
    val hi = Path().apply { moveTo(23f, 53f); quadraticTo(26f, 34f, 45f, 32f) }
    drawPath(hi, Color(0xFFFFDBD8), style = Stroke(5.5f, cap = StrokeCap.Round))

    // Glasses frames
    val glassBg = Color(0xB0FFEDE1)
    for (lx in floatArrayOf(25f, 88f)) {
        drawRoundRect(glassBg, Offset(lx, 50f), Size(47f, 42f), CornerRadius(17f, 17f))
        drawRoundRect(DotInk, Offset(lx, 50f), Size(47f, 42f), CornerRadius(17f, 17f), style = Stroke(4.2f))
    }
    val bridge = Path().apply { moveTo(72f, 68f); quadraticTo(80f, 61f, 88f, 68f) }
    drawPath(bridge, DotInk, style = Stroke(4.2f, cap = StrokeCap.Round))
    drawLine(DotInk, Offset(14f, 61f), Offset(25f, 65f), 4.2f, cap = StrokeCap.Round)
    drawLine(DotInk, Offset(135f, 65f), Offset(146f, 61f), 4.2f, cap = StrokeCap.Round)

    drawCharacterEyes(53f, 71f, 5f, blink)

    // Glint shine on glasses
    val shineAlpha = if (animate) (0.4f + 0.6f * abs(sin(phase * PI.toFloat() * 2f))) else 0.7f
    val shineShift = if (animate && shineAlpha > 0.85f) 3f else 0f
    drawLine(Color.White.copy(alpha = shineAlpha), Offset(33f + shineShift, 68f), Offset(43f + shineShift, 58f), 3.6f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = shineAlpha), Offset(96f + shineShift, 67f), Offset(104f + shineShift, 59f), 3.6f, cap = StrokeCap.Round)

    val smile = Path().apply { moveTo(73f, 99f); quadraticTo(80f, 107f, 87f, 99f) }
    drawPath(smile, DotInk, style = stroke)
}

private fun DrawScope.drawGentlemanCharacter(brush: Brush, blink: Float, animate: Boolean, phase: Float) {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tri = Path().apply {
        moveTo(67f, 30f)
        quadraticTo(80f, 9f, 94f, 31f)
        lineTo(149f, 121f)
        quadraticTo(157f, 142f, 136f, 143f)
        lineTo(24f, 143f)
        quadraticTo(3f, 142f, 12f, 120f)
        close()
    }
    drawPath(tri, brush)
    drawPath(tri, DotInk, style = stroke)

    // Tipping top hat
    val hatTip = if (animate && (phase % 1f) in 0.67f..0.85f) {
        sin((((phase % 1f) - 0.67f) / 0.18f) * PI.toFloat())
    } else 0f
    withTransform({
        translate(0f, -6f * hatTip)
        rotate(-9f - 9f * hatTip, Offset(80f, 35f))
    }) {
        val crown = Path().apply {
            moveTo(53f, 39f); lineTo(49f, 12f)
            quadraticTo(80f, 4f, 109f, 12f); lineTo(105f, 39f); close()
        }
        drawPath(crown, Color(0xFF272336))
        drawPath(crown, DotInk, style = stroke)
        val band = Path().apply {
            moveTo(52f, 27f); quadraticTo(79f, 23f, 107f, 27f)
            lineTo(105f, 37f); lineTo(53f, 37f); close()
        }
        drawPath(band, Color(0xFFFFC851))
        val brim = Path().apply {
            moveTo(41f, 37f); quadraticTo(78f, 29f, 119f, 37f)
            quadraticTo(125f, 47f, 80f, 46f)
            quadraticTo(35f, 47f, 41f, 37f); close()
        }
        drawPath(brim, Color(0xFF353142))
        drawPath(brim, DotInk, style = stroke)
    }

    drawCharacterEyes(62f, 77f, 5f, blink)
    // Monocle + chain
    drawCircle(DotInk, radius = 14f, center = Offset(99f, 77f), style = Stroke(2.4f))
    val chain = Path().apply { moveTo(113f, 77f); quadraticTo(117f, 103f, 132f, 111f) }
    drawPath(chain, DotInk, style = Stroke(1.8f, cap = StrokeCap.Round))

    // Handlebar mustache
    val mustache = Path().apply {
        moveTo(80f, 98f)
        cubicTo(65f, 86f, 60f, 109f, 48f, 98f)
        quadraticTo(58f, 116f, 80f, 104f)
        quadraticTo(102f, 116f, 112f, 98f)
        cubicTo(100f, 109f, 95f, 86f, 80f, 98f)
        close()
    }
    drawPath(mustache, DotInk)

    // Bow tie
    val bow = Path().apply {
        moveTo(80f, 127f); quadraticTo(50f, 108f, 57f, 140f)
        lineTo(80f, 132f); lineTo(103f, 140f)
        quadraticTo(110f, 108f, 80f, 127f); close()
    }
    drawPath(bow, Color(0xFFFF735C))
    drawPath(bow, DotInk, style = stroke)
    drawCircle(Color(0xFFFFBD53), radius = 6f, center = Offset(80f, 129f))
    drawCircle(DotInk, radius = 6f, center = Offset(80f, 129f), style = Stroke(2.4f))
}

private fun DrawScope.drawFrogCharacter(brush: Brush, blink: Float) {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val body = Path().apply {
        moveTo(20f, 69f)
        cubicTo(5f, 18f, 62f, 6f, 74f, 40f)
        quadraticTo(80f, 38f, 86f, 40f)
        cubicTo(98f, 6f, 155f, 18f, 140f, 69f)
        cubicTo(170f, 109f, 136f, 142f, 80f, 142f)
        cubicTo(24f, 142f, -10f, 109f, 20f, 69f)
        close()
    }
    drawPath(body, brush)
    drawPath(body, DotInk, style = stroke)
    drawOval(Color(0xFFE3F8AA), Offset(33f, 92f), Size(94f, 46f))
    for (cx in floatArrayOf(46f, 114f)) {
        drawCircle(Color(0xFFFFFEF2), 19f, Offset(cx, 52f))
        drawCircle(DotInk, 19f, Offset(cx, 52f), style = stroke)
    }
    drawCharacterEyes(49f, 53f, 6.5f, blink)
    drawCheeks(32f, 87f)
    drawCircle(DotInk, 2f, Offset(75f, 76f))
    drawCircle(DotInk, 2f, Offset(85f, 76f))
    val smile = Path().apply { moveTo(51f, 85f); quadraticTo(80f, 110f, 109f, 85f) }
    drawPath(smile, DotInk, style = Stroke(3.4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawMusicLoverCharacter(brush: Brush, blink: Float, animate: Boolean, phase: Float) {
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val band = Path().apply { moveTo(17f, 85f); cubicTo(9f, -11f, 151f, -11f, 143f, 85f) }
    drawPath(band, DotInk, style = Stroke(12f, cap = StrokeCap.Round))
    drawPath(band, Color(0xFFFFDB76), style = Stroke(5f, cap = StrokeCap.Round))

    val cloud = Path().apply {
        moveTo(23f, 63f)
        cubicTo(23f, 32f, 58f, 19f, 78f, 32f)
        cubicTo(104f, 19f, 137f, 38f, 136f, 63f)
        cubicTo(160f, 85f, 140f, 119f, 125f, 120f)
        cubicTo(115f, 146f, 88f, 147f, 77f, 138f)
        cubicTo(58f, 151f, 30f, 139f, 30f, 120f)
        cubicTo(6f, 108f, 6f, 77f, 23f, 63f)
        close()
    }
    drawPath(cloud, brush)
    drawPath(cloud, DotInk, style = stroke)

    drawCharacterEyes(63f, 83f, 5.4f, blink)
    drawCheeks(48f, 98f)
    val smile = Path().apply { moveTo(74f, 101f); quadraticTo(80f, 105f, 86f, 101f) }
    drawPath(smile, DotInk, style = stroke)

    // Left & right ear cups
    for (side in intArrayOf(0, 1)) {
        withTransform({
            if (side == 1) {
                translate(156f, 0f)
                scale(-1f, 1f, Offset.Zero)
            } else {
                translate(4f, 0f)
            }
        }) {
            drawRoundRect(Color(0xFFFFCB45), Offset(1f, 72f), Size(20f, 38f), CornerRadius(10f, 10f))
            drawRoundRect(DotInk, Offset(1f, 72f), Size(20f, 38f), CornerRadius(10f, 10f), style = stroke)
            drawRoundRect(Color(0xFF312942), Offset(12f, 65f), Size(16f, 53f), CornerRadius(8f, 8f))
            drawRoundRect(DotInk, Offset(12f, 65f), Size(16f, 53f), CornerRadius(8f, 8f), style = stroke)
            drawLine(Color(0xFFFFFEFA), Offset(18f, 76f), Offset(18f, 94f), 2f, cap = StrokeCap.Round)
        }
    }

    // Rising music note
    val noteFrac = if (animate) (phase * 2.3f) % 1f else 0.5f
    val noteAlpha = if (animate) sin(noteFrac * PI.toFloat()).coerceIn(0f, 1f) else 1f
    val noteY = -noteFrac * 10f
    withTransform({ translate(0f, noteY) }) {
        val noteColor = DotInk.copy(alpha = noteAlpha)
        drawLine(noteColor, Offset(134f, 27f), Offset(134f, 8f), 2.8f, cap = StrokeCap.Round)
        drawLine(noteColor, Offset(134f, 8f), Offset(150f, 4f), 3.0f, cap = StrokeCap.Round)
        drawLine(noteColor, Offset(150f, 4f), Offset(150f, 22f), 2.8f, cap = StrokeCap.Round)
        drawOval(noteColor, Offset(125f, 24f), Size(10f, 6f))
        drawOval(noteColor, Offset(141f, 19f), Size(10f, 6f))
    }
}

private fun DrawScope.drawClassicDotCharacter(brush: Brush, voiceId: String, blink: Float) {
    val idx = when (voiceId.substringAfterLast('-').lowercase()) {
        "polaris" -> 1
        "eris" -> 2
        "equinox" -> 3
        else -> 0
    }
    val n = intArrayOf(6, 7, 5, 8)[idx]
    val r = floatArrayOf(44f, 46f, 42f, 47f)[idx]
    val phaseOff = floatArrayOf(0.25f, 0.43f, 0.34f, 0.03f)[idx]
    val lobeBase = floatArrayOf(32f, 30f, 35f, 28f)[idx]

    // Ink outline pass
    drawCircle(DotInk, 59f, Offset(80f, 80f))
    for (j in 0 until n) {
        val a = j * 2f * PI.toFloat() / n + phaseOff
        val lobeR = lobeBase + sin(2f * a) * 2f + 2.5f
        drawCircle(DotInk, lobeR, Offset(80f + cos(a) * r, 80f + sin(a) * r))
    }
    // Gradient fill pass
    drawCircle(brush, 56f, Offset(80f, 80f))
    for (j in 0 until n) {
        val a = j * 2f * PI.toFloat() / n + phaseOff
        val lobeR = lobeBase + sin(2f * a) * 2f
        drawCircle(brush, lobeR, Offset(80f + cos(a) * r, 80f + sin(a) * r))
    }
    // Soft oval eyes
    val ry = 10.6f * blink
    for (cx in floatArrayOf(66f, 94f)) {
        drawOval(Color(0xFF171519), Offset(cx - 6.2f, 71f - ry), Size(12.4f, maxOf(1.6f, ry * 2f)))
    }
}
