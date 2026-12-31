package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.Image
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.example.ui.theme.Sx

/**
 * Decodes a `drawable-nodpi` lossless WebP scaled cleanly to [targetWidthPx] (capped at 1080px)
 * so full-width onboarding scenes stay razor-sharp while cutting ARGB_8888 RAM by ~44%.
 */
@Composable
private fun rememberDownsampledStoryBitmap(resId: Int, targetWidthPx: Int): androidx.compose.ui.graphics.ImageBitmap? {
    val resources = LocalContext.current.resources
    val clampedW = targetWidthPx.coerceIn(360, 1080)
    return remember(resId, clampedW, resources) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId, bounds)
            val srcW = bounds.outWidth
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                if (srcW > clampedW) {
                    inScaled = true
                    inDensity = srcW
                    inTargetDensity = clampedW
                }
            }
            BitmapFactory.decodeResource(resources, resId, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

// Original SpeakX Colour drawings. Explicit bindings avoid the lesson-number aliases.
internal enum class SetupScene(val art: Int, val sky: Int) {
    WELCOME(R.drawable.sx_story_0, R.drawable.proto_sky_0),
    LANGUAGE(R.drawable.sx_story_1, R.drawable.proto_sky_1),
    ABOUT(R.drawable.sx_story_2, R.drawable.proto_sky_2),
    GOALS(R.drawable.sx_story_3, R.drawable.proto_sky_3),
    TUTOR(R.drawable.sx_story_4, R.drawable.proto_sky_4),
    READY(R.drawable.sx_story_5, R.drawable.proto_sky_5);

    val paper get() = Sx.Paper
}

internal val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
internal val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

@Composable
internal fun setupStill(): Boolean = LocalReducedMotion.current ||
    android.os.Build.FINGERPRINT.equals("robolectric", true) ||
    (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled())

@Composable
internal fun Modifier.arrive(delay: Int, offset: Int): Modifier {
    if (setupStill()) return this
    val entry = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f, tween(340, delay, easing = EaseOutStrong)) }
    return graphicsLayer {
        alpha = entry.value
        translationY = offset.dp.toPx() * (1f - entry.value)
        val s = 0.98f + 0.02f * entry.value
        scaleX = s
        scaleY = s
    }
}

@Composable
internal fun Modifier.choiceMotion(selected: Boolean, pressed: Boolean = false): Modifier {
    if (setupStill()) return this
    val selectScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.994f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "Selection"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.962f else 1f,
        animationSpec = tween(140, easing = EaseOutStrong),
        label = "Press"
    )
    return graphicsLayer {
        val s = selectScale * pressScale
        scaleX = s
        scaleY = s
    }
}

// Draw at the SVG viewBox ratio. Keep every edge inside the measured space.
@Composable
internal fun SetupArtwork(scene: SetupScene, modifier: Modifier) {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val moving = !setupStill() && state.isAtLeast(Lifecycle.State.STARTED)
    val phase = remember(scene) { Animatable(0f) }
    LaunchedEffect(moving, phase) {
        if (moving) phase.animateTo(1f, infiniteRepeatable(tween(6400, easing = LinearEasing)))
        else phase.snapTo(0f)
    }
    val ink = Sx.Ink
    val accent = Sx.BlueInk
    val night = Sx.isDark
    BoxWithConstraints(modifier, contentAlignment = Alignment.BottomCenter) {
        val targetWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        val storyBitmap = rememberDownsampledStoryBitmap(scene.art, targetWidthPx)
        Box(Modifier.fillMaxSize()) {
            if (night) Canvas(Modifier.fillMaxSize()) {
                val radius = maxOf(size.width, size.height) * .62f
                val light = androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color(0xFFFFF8E8).copy(alpha = .24f),
                        androidx.compose.ui.graphics.Color(0xFFE4E8F5).copy(alpha = .12f),
                        androidx.compose.ui.graphics.Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.58f),
                    radius = radius
                )
                drawRect(light)
                // Soft edge-lift wash along the lower scene keeps black ink outlines readable on #1E201F
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to androidx.compose.ui.graphics.Color.Transparent,
                        0.45f to androidx.compose.ui.graphics.Color(0xFFDDE3EF).copy(alpha = 0.08f),
                        1f to androidx.compose.ui.graphics.Color(0xFFE8E2D5).copy(alpha = 0.16f)
                    )
                )
                // Subtle night glimmer stars (Prototype-04 `#nature::before`)
                val t = phase.value * 6.283185f
                val stars = arrayOf(
                    0.14f to 0.22f, 0.28f to 0.14f, 0.72f to 0.18f,
                    0.85f to 0.30f, 0.20f to 0.48f, 0.80f to 0.56f
                )
                stars.forEachIndexed { idx, (fx, fy) ->
                    val tw = if (moving) (0.35f + 0.6f * (0.5f + 0.5f * sin(t * 2f + idx * 1.4f))) else 0.6f
                    val starColor = if (idx % 2 == 0) androidx.compose.ui.graphics.Color(0xFFFFF6B5) else androidx.compose.ui.graphics.Color.White
                    drawCircle(starColor.copy(alpha = tw), radius = if (idx % 3 == 0) 2.2.dp.toPx() else 1.4.dp.toPx(), center = Offset(size.width * fx, size.height * fy))
                }
            }
            val artModifier = Modifier.fillMaxSize().graphicsLayer {
                if (moving && scene == SetupScene.GOALS) {
                    val t = phase.value * 12.56637f
                    translationY = -size.height * .021f * sin(t)
                    rotationZ = 1.1f * sin(t)
                }
            }
            if (storyBitmap != null) {
                Image(
                    bitmap = storyBitmap,
                    contentDescription = null,
                    modifier = artModifier,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    alignment = Alignment.BottomCenter
                )
            } else {
                Image(
                    painter = painterResource(scene.art),
                    contentDescription = null,
                    modifier = artModifier,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    alignment = Alignment.BottomCenter
                )
            }
            if (moving) Canvas(Modifier.fillMaxSize()) {
                val t = phase.value * 6.283185f
                val k = size.width / 320f
                withTransform({ scale(k, k, Offset.Zero) }) {
                    if (scene == SetupScene.WELCOME) {
                        // Tiny glints in the open sky, clear of both faces.
                        for (i in 0..2) {
                            val p = Offset(122f + i * 41f, 54f + 9f * sin(t + i))
                            val halo = accent.copy(alpha = .35f + .25f * cos(t + i))
                            drawLine(halo, p - Offset(0f, 4f), p + Offset(0f, 4f), 1.4f)
                            drawLine(halo, p - Offset(3f, 0f), p + Offset(3f, 0f), 1.4f)
                        }
                    }
                    // Prototype-04 gentle drifting leaves & bird wing beat (excluded on Welcome & Goals)
                    if (scene != SetupScene.WELCOME && scene != SetupScene.GOALS) {
                        val leafFill = androidx.compose.ui.graphics.Color(0xFF8ABF56)
                        val leafStroke = androidx.compose.ui.graphics.Color(0xFF151610)
                        for (i in 0..1) {
                            val f = (phase.value + i * 0.48f) % 1f
                            val lx = (if (i == 0) 42f else 274f) + 18f * sin(f * 6.283185f)
                            val ly = 26f + f * 155f
                            val a = sin(f * 3.1415926f).coerceIn(0f, 0.85f)
                            withTransform({
                                translate(lx, ly)
                                rotate(f * 340f + i * 65f)
                            }) {
                                drawOval(
                                    color = leafFill.copy(alpha = a),
                                    topLeft = Offset(-7.5f, -4.5f),
                                    size = androidx.compose.ui.geometry.Size(15f, 9f)
                                )
                                drawOval(
                                    color = leafStroke.copy(alpha = a * 0.8f),
                                    topLeft = Offset(-7.5f, -4.5f),
                                    size = androidx.compose.ui.geometry.Size(15f, 9f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f)
                                )
                            }
                        }
                        val bx = -10f + phase.value * 340f
                        val by = 34f + 8f * sin(t * 2f)
                        val flap = 5f * sin(t * 14f)
                        drawLine(ink.copy(alpha = 0.72f), Offset(bx - 7f, by + flap), Offset(bx, by), 1.6f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(ink.copy(alpha = 0.72f), Offset(bx, by), Offset(bx + 7f, by + flap), 1.6f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
        }
    }
}
