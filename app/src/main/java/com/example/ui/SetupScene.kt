package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.R
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Sx
import kotlin.math.cos
import kotlin.math.sin

// Full scenes with native vector fallbacks for low-memory devices.
internal enum class SetupScene(val fallback: Int, val art: Int, val sky: Int) {
    WELCOME(R.drawable.setup_exchange, R.drawable.sx_story_0, R.drawable.proto_sky_0),
    LANGUAGE(R.drawable.setup_language, R.drawable.sx_story_1, R.drawable.proto_sky_1),
    ABOUT(R.drawable.setup_about, R.drawable.sx_story_2, R.drawable.proto_sky_2),
    GOALS(R.drawable.setup_goals, R.drawable.sx_story_3, R.drawable.proto_sky_3),
    TUTOR(R.drawable.setup_tutor, R.drawable.sx_story_4, R.drawable.proto_sky_4),
    READY(R.drawable.setup_ready, R.drawable.sx_story_5, R.drawable.proto_sky_5);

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

// Draw original vector artwork at its 4:3 viewBox ratio with gentle ambient animation.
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
    val context = LocalContext.current
    val lowRam = remember(context) {
        context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
    }
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.fillMaxSize()) {
            if (night) Canvas(Modifier.fillMaxSize()) {
                val radius = size.width * .50f
                val light = androidx.compose.ui.graphics.Brush.radialGradient(
                    0f to Color(0xFFFFF8E8).copy(alpha = .20f),
                    0.55f to Color(0xFFDDE3EF).copy(alpha = .10f),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius
                )
                drawCircle(light, radius = radius, center = center)
                val t = phase.value * 6.283185f
                val stars = arrayOf(
                    0.14f to 0.22f, 0.28f to 0.14f, 0.72f to 0.18f,
                    0.85f to 0.30f, 0.20f to 0.48f, 0.80f to 0.56f
                )
                stars.forEachIndexed { idx, (fx, fy) ->
                    val tw = if (moving) (0.35f + 0.6f * (0.5f + 0.5f * sin(t * 2f + idx * 1.4f))) else 0.6f
                    val starColor = if (idx % 2 == 0) Color(0xFFFFF6B5) else Color.White
                    drawCircle(starColor.copy(alpha = tw), radius = if (idx % 3 == 0) 2.2.dp.toPx() else 1.4.dp.toPx(), center = Offset(size.width * fx, size.height * fy))
                }
            }
            Image(
                painterResource(if (lowRam) scene.fallback else scene.art),
                alignment = Alignment.BottomCenter,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    if (moving && scene == SetupScene.GOALS) {
                        val t = phase.value * 12.56637f
                        translationY = -size.height * .021f * sin(t)
                        rotationZ = 1.1f * sin(t)
                    }
                }
            )
            if (moving && scene != SetupScene.TUTOR) Canvas(Modifier.fillMaxSize()) {
                val t = phase.value * 6.283185f
                val k = size.width / 320f
                withTransform({ scale(k, k, Offset.Zero) }) {
                    if (scene == SetupScene.WELCOME) {
                        for (i in 0..2) {
                            val p = Offset(122f + i * 41f, 54f + 9f * sin(t + i))
                            val halo = accent.copy(alpha = .35f + .25f * cos(t + i))
                            drawLine(halo, p - Offset(0f, 4f), p + Offset(0f, 4f), 1.4f)
                            drawLine(halo, p - Offset(3f, 0f), p + Offset(3f, 0f), 1.4f)
                        }
                    }
                    if (scene != SetupScene.WELCOME && scene != SetupScene.GOALS) {
                        val leafFill = Color(0xFF8ABF56)
                        val leafStroke = Color(0xFF151610)
                        for (i in 0..1) {
                            val f = (phase.value + i * 0.48f) % 1f
                            val lx = (if (i == 0) 42f else 274f) + 18f * sin(f * 6.283185f)
                            val ly = 26f + f * 155f
                            val a = sin(f * 3.1415926f).coerceIn(0f, 0.85f)
                            withTransform({
                                translate(lx, ly)
                                rotate(f * 340f + i * 65f)
                            }) {
                                drawOval(leafFill.copy(alpha = a), Offset(-7.5f, -4.5f), androidx.compose.ui.geometry.Size(15f, 9f))
                                drawOval(leafStroke.copy(alpha = a * 0.8f), Offset(-7.5f, -4.5f), androidx.compose.ui.geometry.Size(15f, 9f), style = Stroke(1.2f))
                            }
                        }
                    }
                }
            }
        }
    }
}
