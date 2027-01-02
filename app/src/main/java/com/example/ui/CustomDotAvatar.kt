package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.TutorLook
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val MatteBlack = Color(0xFF1A191D)
private val MatteCharcoal = Color(0xFF2D2B33)

private data class FeltSpeck(val x: Float, val y: Float, val r: Float, val light: Boolean, val alpha: Float)

// Deterministic fine flocked-felt velvety micro-grain (zero runtime allocations per frame)
private val FeltTextureSpecks: List<FeltSpeck> = List(340) { i ->
    val s1 = ((i * 1103515245 + 12345) ushr 16) and 0x7FFF
    val s2 = (((i + 37) * 1664525 + 1013904223) ushr 16) and 0x7FFF
    val s3 = (((i + 91) * 22695477 + 1) ushr 16) and 0x7FFF
    FeltSpeck(
        x = 8f + (s1 % 1000) / 1000f * 144f,
        y = 10f + (s2 % 1000) / 1000f * 144f,
        r = 0.28f + (s3 % 100) / 100f * 0.36f,
        light = (i % 3) != 0,
        alpha = if ((i % 3) != 0) 0.048f else 0.036f
    )
}

/**
 * Tactile 3D Dot character avatars for the 4 locked SpeakX tutors:
 * - Koda (`HEART`): Vibrant orchid flocked-felt 3D heart with opaque matte-black round sunglasses.
 * - Polaris (`GENTLEMAN`): Royal violet rounded triangle with tall oval wire-rim glasses & bow tie.
 * - Eris (`CLASSIC_DOT`): Warm amber 6-lobed scalloped cloud-blob with glossy oval eyes.
 * - Equinox (`MUSIC_LOVER`): Sky-cobalt rounded head with small ears & matte-black over-ear headphones.
 *
 * Real interactive actions:
 * - Spherical 3D head-tilt & inner feature parallax tracking touch/drag (spring-returns on release)
 * - Tactile press compression & springy bounce-back wobble on tap
 * - Organic idle float, micro-tilt sway, and natural single/double blink rhythm
 * - Reactive AI states: speaking (bounce + squash-stretch + waveform), listening (forward lean + mic energy),
 *   thinking (upward gaze drift + tilted sway), connecting (calm pulse), paused (sleepy closed lids)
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
    reduced: Boolean = LocalReducedMotion.current,
    interactive: Boolean = true,
    enableDragGaze: Boolean = true
) {
    val fixedLook = fixedLookForCoach(voiceId)
    val palette = tutorLookAccent(fixedLook, voiceId)
    val animate = !paused && !reduced

    // Interactive touch state for real gaze tracking + press squash-stretch
    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }

    val targetGazeX by animateFloatAsState(
        targetValue = if (dragging) dragX else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "DotGazeX"
    )
    val targetGazeY by animateFloatAsState(
        targetValue = if (dragging) dragY else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "DotGazeY"
    )
    val pressScaleX by animateFloatAsState(
        targetValue = if (pressed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "DotPressX"
    )
    val pressScaleY by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "DotPressY"
    )
    val pressDropY by animateFloatAsState(
        targetValue = if (pressed) 6f else 0f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "DotPressDrop"
    )

    val clock = if (animate) {
        rememberInfiniteTransition(label = "TutorDot3D").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(
                    durationMillis = when {
                        speaking -> 1600
                        connecting -> 2000
                        else -> 5200
                    },
                    easing = LinearEasing
                )
            ),
            label = "DotPhase"
        )
    } else null

    val smoothEnergy by animateFloatAsState(
        targetValue = if (listening && animate) energy.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 85),
        label = "DotMicEnergy"
    )

    val interactionMod = if (!interactive) Modifier else {
        val tapMod = Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
        if (enableDragGaze) {
            tapMod.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        pressed = true
                        val w = size.width.coerceAtLeast(1)
                        val h = size.height.coerceAtLeast(1)
                        dragX = ((offset.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                        dragY = ((offset.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = size.width.coerceAtLeast(1)
                        val h = size.height.coerceAtLeast(1)
                        dragX = ((change.position.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                        dragY = ((change.position.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        pressed = false
                    },
                    onDragCancel = {
                        dragging = false
                        pressed = false
                    }
                )
            }
        } else {
            tapMod
        }
    }

    val phase = clock?.value ?: 0f
    val theta = phase * 2f * PI.toFloat()

    // Blend user drag gaze with subtle autonomous living gaze
    val autoGazeX = when {
        !animate -> 0f
        thinking -> 0.42f * sin(theta * 0.85f + 0.4f)
        speaking -> 0.16f * sin(theta * 1.5f)
        else -> 0.18f * sin(theta)
    }
    val autoGazeY = when {
        !animate -> 0f
        thinking -> -0.34f + 0.10f * cos(theta)
        listening -> -0.06f
        else -> 0.10f * sin(theta * 2f)
    }
    val gazeX = (if (dragging) targetGazeX else targetGazeX + autoGazeX).coerceIn(-1f, 1f)
    val gazeY = (if (dragging) targetGazeY else targetGazeY + autoGazeY).coerceIn(-1f, 1f)

    val listeningBoost = if (listening && animate) 1.035f + smoothEnergy * 0.04f else 1f
    val connectingPulse = if (connecting && animate) 0.96f + 0.04f * sin(theta) else 1f
    val speakSquashX = if (speaking && animate) 1f + 0.045f * sin(theta * 4f) else 1f
    val speakSquashY = if (speaking && animate) 1f - 0.048f * sin(theta * 4f) else 1f

    Canvas(
        modifier
            .then(interactionMod)
            .graphicsLayer {
                rotationY = gazeX * 15f
                rotationX = -gazeY * 13f
                cameraDistance = 12f * density
                scaleX = pressScaleX * speakSquashX * listeningBoost * connectingPulse
                scaleY = pressScaleY * speakSquashY * listeningBoost * connectingPulse
            }
            .semantics { contentDescription = "$label tutor avatar" }
    ) {
        val viewW = if (showWaveMeter) 196f else 168f
        val viewH = if (showWaveMeter) 208f else 174f
        val scale = minOf(size.width / viewW, size.height / viewH)
        val offsetX = (size.width - 160f * scale) / 2f
        val offsetY = (size.height - (if (showWaveMeter) 194f else 164f) * scale) / 2f

        val floatY = (if (animate) sin(theta) * (if (thinking) 4.4f else 2.8f) else 0f) + pressDropY
        val tiltDeg = when {
            !animate -> 0f
            dragging -> gazeX * 6f
            fixedLook == TutorLook.MUSIC_LOVER && speaking -> sin(theta * 2f) * 4.5f
            thinking -> 4.2f * sin(theta * 0.85f)
            speaking -> sin(theta * 2f) * 2.0f
            else -> sin(theta) * 1.9f
        }

        // Realistic natural single + occasional double blink
        val blink = when {
            paused -> 0.14f
            !animate -> 1f
            (phase in 0.42f..0.45f) || (phase in 0.84f..0.868f) || (phase in 0.895f..0.92f) -> 0.10f
            else -> 1f
        }

        // Tactile plush 3D radial shading (light moves subtly with gaze!)
        val lightCenter = Offset(58f - gazeX * 10f, 38f - gazeY * 8f)
        val deepTone = Color(
            red = (palette.shade.red * 0.72f).coerceIn(0f, 1f),
            green = (palette.shade.green * 0.72f).coerceIn(0f, 1f),
            blue = (palette.shade.blue * 0.78f).coerceIn(0f, 1f)
        )
        val bodyBrush = Brush.radialGradient(
            0f to palette.wash,
            0.28f to Color(
                red = (palette.tone.red * 0.65f + palette.wash.red * 0.35f).coerceIn(0f, 1f),
                green = (palette.tone.green * 0.65f + palette.wash.green * 0.35f).coerceIn(0f, 1f),
                blue = (palette.tone.blue * 0.65f + palette.wash.blue * 0.35f).coerceIn(0f, 1f)
            ),
            0.66f to palette.tone,
            0.94f to palette.shade,
            1f to deepTone,
            center = lightCenter,
            radius = 122f
        )
        val bottomBounce = Brush.radialGradient(
            0f to Color.Transparent,
            0.68f to Color.Transparent,
            1f to palette.wash.copy(alpha = 0.28f),
            center = Offset(104f, 118f),
            radius = 104f
        )
        val topHighlight = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.42f),
            1f to Color.Transparent,
            center = lightCenter,
            radius = 44f
        )

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, Offset.Zero)
        }) {
            // Whisper-soft floating ambient shadow right under the sculpture (no hard silhouette offset!)
            val shadowScale = (1f - floatY * 0.016f).coerceIn(0.84f, 1.12f)
            val shadowW = 76f * shadowScale
            drawOval(
                brush = Brush.radialGradient(
                    0f to palette.shade.copy(alpha = 0.24f),
                    0.60f to palette.shade.copy(alpha = 0.08f),
                    1f to Color.Transparent,
                    center = Offset(80f, 154f),
                    radius = shadowW * 0.55f
                ),
                topLeft = Offset(80f - shadowW / 2f, 147f),
                size = Size(shadowW, 13f)
            )

            withTransform({
                translate(0f, floatY)
                rotate(tiltDeg, Offset(80f, 80f))
            }) {
                when (fixedLook) {
                    TutorLook.HEART -> drawDotHeart(bodyBrush, bottomBounce, topHighlight, deepTone, gazeX, gazeY)
                    TutorLook.GENTLEMAN -> drawDotTriangle(bodyBrush, bottomBounce, topHighlight, deepTone, blink, gazeX, gazeY)
                    TutorLook.MUSIC_LOVER -> drawDotHeadphones(bodyBrush, bottomBounce, topHighlight, deepTone, blink, gazeX, gazeY)
                    else -> drawDotBlossie(bodyBrush, bottomBounce, topHighlight, deepTone, blink, gazeX, gazeY)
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
                        else -> 0.4f + 0.42f * abs(sin(theta * 1.4f + idx * 0.55f))
                    }
                    val h = (baseH * wave).coerceIn(4f, 26f)
                    drawRoundRect(
                        color = palette.shade.copy(alpha = 0.84f),
                        topLeft = Offset(46f + 8f * idx, 181f - h / 2f),
                        size = Size(4.5f, h),
                        cornerRadius = CornerRadius(2.25f, 2.25f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.applyFeltGrain(bodyPath: Path) {
    clipPath(bodyPath) {
        FeltTextureSpecks.forEach { sp ->
            drawCircle(
                color = if (sp.light) Color.White.copy(alpha = sp.alpha) else Color.Black.copy(alpha = sp.alpha),
                radius = sp.r,
                center = Offset(sp.x, sp.y)
            )
        }
    }
}

private fun DrawScope.drawCleanOvalEyes(
    cxLeft: Float,
    cy: Float,
    rx: Float,
    ryBase: Float,
    blink: Float,
    gx: Float,
    gy: Float
) {
    val px = gx * 9.5f
    val py = gy * 7.5f
    val ry = maxOf(1.8f, ryBase * blink)
    for (baseX in floatArrayOf(cxLeft, 160f - cxLeft)) {
        val x = baseX + px
        val y = cy + py
        drawOval(
            brush = Brush.verticalGradient(
                0f to MatteCharcoal,
                1f to MatteBlack,
                startY = y - ry,
                endY = y + ry
            ),
            topLeft = Offset(x - rx, y - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        if (blink > 0.40f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = rx * 0.28f,
                center = Offset(x - rx * 0.25f, y - ry * 0.34f)
            )
        }
    }
}

/**
 * Eris — Warm Amber 6-lobed scalloped cloud-blob (minimal Blossie archetype).
 * Continuous smooth scallop Bezier silhouette + subtle tactile felt grain + clean oval eyes.
 */
private fun DrawScope.drawDotBlossie(
    bodyBrush: Brush,
    bottomBounce: Brush,
    topHighlight: Brush,
    deepTone: Color,
    blink: Float,
    gx: Float,
    gy: Float
) {
    val lobes = 6
    val steps = 120
    val baseR = 52.5f
    val amp = 7.4f
    val path = Path()
    for (i in 0..steps) {
        val a = (i.toFloat() / steps) * 2f * PI.toFloat() - 0.5f * PI.toFloat()
        val raw = (0.5f + 0.5f * cos(lobes * a)).coerceIn(0f, 1f)
        // Broad rounded lobes with soft pinched valleys (pillowy Blossie cloud, not spiky star)
        val plump = raw * 0.35f + sqrt(raw) * 0.65f
        val r = baseR + amp * plump
        val x = 80f - gx * 2f + cos(a) * r
        val y = 80f - gy * 1.5f + sin(a) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()

    drawPath(path, bodyBrush)
    drawPath(path, bottomBounce)
    drawPath(path, topHighlight)
    applyFeltGrain(path)
    drawPath(path, deepTone.copy(alpha = 0.14f), style = Stroke(1.4f, join = StrokeJoin.Round))

    drawCleanOvalEyes(cxLeft = 65f, cy = 79f, rx = 5.6f, ryBase = 9.0f, blink = blink, gx = gx, gy = gy)
}

/**
 * Polaris — Royal Violet sculpted rounded triangle (Alfred archetype)
 * wearing tall oval dark wire-rim glasses & a sleek matte-black 3D bow tie.
 */
private fun DrawScope.drawDotTriangle(
    bodyBrush: Brush,
    bottomBounce: Brush,
    topHighlight: Brush,
    deepTone: Color,
    blink: Float,
    gx: Float,
    gy: Float
) {
    val ox = -gx * 2.2f
    val oy = -gy * 1.8f
    val tri = Path().apply {
        moveTo(80f + ox, 22f + oy)
        cubicTo(97f + ox, 22f + oy, 146f + ox, 108f + oy, 140f + ox, 128f + oy)
        cubicTo(135f + ox, 143f + oy, 102f + ox, 144f + oy, 80f + ox, 144f + oy)
        cubicTo(58f + ox, 144f + oy, 25f + ox, 143f + oy, 20f + ox, 128f + oy)
        cubicTo(14f + ox, 108f + oy, 63f + ox, 22f + oy, 80f + ox, 22f + oy)
        close()
    }
    drawPath(tri, bodyBrush)
    drawPath(tri, bottomBounce)
    drawPath(tri, topHighlight)
    applyFeltGrain(tri)
    drawPath(tri, deepTone.copy(alpha = 0.15f), style = Stroke(1.4f, join = StrokeJoin.Round))

    // Eyes behind tall oval wire-rim glasses (stronger 3D parallax!)
    drawCleanOvalEyes(cxLeft = 62f, cy = 83f, rx = 4.6f, ryBase = 7.4f, blink = blink, gx = gx, gy = gy)

    val px = gx * 11f
    val py = gy * 8.5f
    val frameColor = Color(0xFF23202A)
    for (cx in floatArrayOf(62f, 98f)) {
        drawOval(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(cx + px - 13f, 83f + py - 16f),
            size = Size(26f, 32f)
        )
        drawOval(
            color = frameColor,
            topLeft = Offset(cx + px - 13f, 83f + py - 16f),
            size = Size(26f, 32f),
            style = Stroke(2.4f)
        )
    }
    drawLine(frameColor, Offset(75f + px, 82f + py), Offset(85f + px, 82f + py), strokeWidth = 2.4f, cap = StrokeCap.Round)

    // Sleek matte-black 3D bow tie at lower front (crisp recognizable wings even at 62.dp)
    val bx = 80f + gx * 8f
    val by = 125f + gy * 6f
    val bowBrush = Brush.verticalGradient(listOf(MatteCharcoal, MatteBlack), startY = by - 11f, endY = by + 11f)
    val bow = Path().apply {
        moveTo(bx, by)
        lineTo(bx - 19f, by - 10.5f)
        quadraticTo(bx - 24f, by, bx - 19f, by + 10.5f)
        lineTo(bx, by + 1.5f)
        lineTo(bx + 19f, by + 10.5f)
        quadraticTo(bx + 24f, by, bx + 19f, by - 10.5f)
        close()
    }
    drawPath(bow, bowBrush)
    drawCircle(Color(0xFF454150), radius = 4.9f, center = Offset(bx, by + 0.5f))
}

/**
 * Koda — Vibrant Orchid flocked-felt 3D Heart matching the selected Dot reference
 * wearing opaque matte-black round sunglasses with curved arch bridge & outer temple stubs.
 */
private fun DrawScope.drawDotHeart(
    bodyBrush: Brush,
    bottomBounce: Brush,
    topHighlight: Brush,
    deepTone: Color,
    gx: Float,
    gy: Float
) {
    val ox = -gx * 2.2f
    val oy = -gy * 1.8f
    // Plump rounded bottom tip and generous upper lobes matching the Dot heart silhouette
    val heart = Path().apply {
        moveTo(80f + ox, 145f + oy)
        cubicTo(62f + ox, 145f + oy, 14f + ox, 94f + oy, 14f + ox, 54f + oy)
        cubicTo(14f + ox, 20f + oy, 54f + ox, 10f + oy, 80f + ox, 40f + oy)
        cubicTo(106f + ox, 10f + oy, 146f + ox, 20f + oy, 146f + ox, 54f + oy)
        cubicTo(146f + ox, 94f + oy, 98f + ox, 145f + oy, 80f + ox, 145f + oy)
        close()
    }
    drawPath(heart, bodyBrush)
    drawPath(heart, bottomBounce)
    drawPath(heart, topHighlight)
    applyFeltGrain(heart)
    drawPath(heart, deepTone.copy(alpha = 0.14f), style = Stroke(1.3f, join = StrokeJoin.Round))

    // Iconic opaque matte-black round sunglasses (shifts with 3D gaze parallax!)
    val px = gx * 11.5f
    val py = gy * 9f
    val cy = 72f + py
    val leftCx = 55f + px
    val rightCx = 105f + px
    val rLens = 21.5f

    // Crisp arched thin bridge between lenses
    val bridge = Path().apply {
        moveTo(leftCx + rLens - 2f, cy - 1f)
        quadraticTo(80f + px, cy - 10f, rightCx - rLens + 2f, cy - 1f)
    }
    drawPath(bridge, MatteBlack, style = Stroke(4.4f, cap = StrokeCap.Round))

    // Short horizontal outer hinge/temple stubs peeking past the round lenses
    drawLine(MatteBlack, Offset(leftCx - rLens - 5f, cy - 2f), Offset(leftCx - rLens + 2f, cy - 2f), strokeWidth = 3.8f, cap = StrokeCap.Round)
    drawLine(MatteBlack, Offset(rightCx + rLens - 2f, cy - 2f), Offset(rightCx + rLens + 5f, cy - 2f), strokeWidth = 3.8f, cap = StrokeCap.Round)

    // Soft cast shadow under sunglasses on the felt heart surface
    for (cx in floatArrayOf(leftCx, rightCx)) {
        drawCircle(deepTone.copy(alpha = 0.24f), rLens + 1.5f, Offset(cx, cy + 4.5f))
    }

    // Matte-black sculpted round lenses with subtle upper-left velvet sheen
    val lensBrush = Brush.radialGradient(
        0f to Color(0xFF3E3B46),
        0.55f to MatteBlack,
        1f to Color(0xFF0C0B0F),
        center = Offset(leftCx - 6f, cy - 8f),
        radius = rLens * 1.48f
    )
    val lensBrushR = Brush.radialGradient(
        0f to Color(0xFF3E3B46),
        0.55f to MatteBlack,
        1f to Color(0xFF0C0B0F),
        center = Offset(rightCx - 6f, cy - 8f),
        radius = rLens * 1.48f
    )
    drawCircle(lensBrush, rLens, Offset(leftCx, cy))
    drawCircle(lensBrushR, rLens, Offset(rightCx, cy))
    for (cx in floatArrayOf(leftCx, rightCx)) {
        val glint = Path().apply {
            moveTo(cx - 11.5f, cy - 7.5f)
            quadraticTo(cx - 5f, cy - 14.5f, cx + 4.5f, cy - 12.5f)
        }
        drawPath(glint, Color.White.copy(alpha = 0.22f), style = Stroke(2.2f, cap = StrokeCap.Round))
    }
}

/**
 * Equinox — Sky-Cobalt rounded head with two small ears (Iggy archetype)
 * wearing sleek matte-black 3D over-ear headphones.
 */
private fun DrawScope.drawDotHeadphones(
    bodyBrush: Brush,
    bottomBounce: Brush,
    topHighlight: Brush,
    deepTone: Color,
    blink: Float,
    gx: Float,
    gy: Float
) {
    val ox = -gx * 2.4f
    val oy = -gy * 1.8f

    // Back-layer headphone arch
    val band = Path().apply {
        moveTo(23f + ox, 86f + oy)
        cubicTo(15f + ox, 12f + oy, 145f + ox, 12f + oy, 137f + ox, 86f + oy)
    }
    drawPath(band, MatteBlack, style = Stroke(10.5f, cap = StrokeCap.Round))
    drawPath(band, Color.White.copy(alpha = 0.16f), style = Stroke(2.6f, cap = StrokeCap.Round))

    // Cute rounded head + two small sculpted top ears
    val head = Path().apply {
        moveTo(46f + ox, 45f + oy)
        cubicTo(30f + ox, 24f + oy, 56f + ox, 18f + oy, 63f + ox, 38f + oy)
        quadraticTo(80f + ox, 33f + oy, 97f + ox, 38f + oy)
        cubicTo(104f + ox, 18f + oy, 130f + ox, 24f + oy, 114f + ox, 45f + oy)
        cubicTo(136f + ox, 62f + oy, 138f + ox, 108f + oy, 118f + ox, 129f + oy)
        cubicTo(101f + ox, 145f + oy, 59f + ox, 145f + oy, 42f + ox, 129f + oy)
        cubicTo(22f + ox, 108f + oy, 24f + ox, 62f + oy, 46f + ox, 45f + oy)
        close()
    }
    drawPath(head, bodyBrush)
    drawPath(head, bottomBounce)
    drawPath(head, topHighlight)
    applyFeltGrain(head)
    drawPath(head, deepTone.copy(alpha = 0.14f), style = Stroke(1.4f, join = StrokeJoin.Round))

    // Clean expressive oval eyes with full gaze parallax
    drawCleanOvalEyes(cxLeft = 63f, cy = 88f, rx = 5.2f, ryBase = 8.4f, blink = blink, gx = gx, gy = gy)

    // Sleek matte-black 3D over-ear cups (subtle reverse parallax for spherical depth!)
    val cupBrush = Brush.verticalGradient(listOf(Color(0xFF423E4D), MatteBlack))
    for (side in intArrayOf(-1, 1)) {
        val cupX = if (side < 0) 14f + ox * 1.15f else 124f + ox * 1.15f
        val cupY = 66f + oy * 0.9f
        drawRoundRect(
            color = deepTone.copy(alpha = 0.20f),
            topLeft = Offset(cupX, cupY + 3f),
            size = Size(22f, 46f),
            cornerRadius = CornerRadius(11f, 11f)
        )
        drawRoundRect(
            brush = cupBrush,
            topLeft = Offset(cupX, cupY),
            size = Size(22f, 46f),
            cornerRadius = CornerRadius(11f, 11f)
        )
        val hiX = if (side < 0) cupX + 6f else cupX + 15f
        drawLine(Color.White.copy(alpha = 0.30f), Offset(hiX, cupY + 10f), Offset(hiX, cupY + 26f), 2.2f, cap = StrokeCap.Round)
    }
}
