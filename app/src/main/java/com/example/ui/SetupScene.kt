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
import androidx.compose.ui.res.painterResource
import com.example.ui.theme.Sx

// Original SpeakX Colour drawings. Explicit bindings avoid the lesson-number aliases.
internal enum class SetupScene(val art: Int, val sky: Int) {
    WELCOME(R.drawable.setup_exchange, R.drawable.proto_sky_0),
    LANGUAGE(R.drawable.setup_language, R.drawable.proto_sky_1),
    ABOUT(R.drawable.setup_about, R.drawable.proto_sky_2),
    GOALS(R.drawable.setup_goals, R.drawable.proto_sky_3),
    TUTOR(R.drawable.setup_tutor, R.drawable.proto_sky_4),
    READY(R.drawable.setup_ready, R.drawable.proto_sky_5);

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
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val span = minOf(maxWidth - 28.dp, maxHeight * (4f / 3f))
        Box(Modifier.size(span, span * .75f)) {
            if (night) Canvas(Modifier.fillMaxSize()) {
                val radius = size.width * .50f
                val light = androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(ink.copy(alpha = .16f), ink.copy(alpha = .10f), ink.copy(alpha = 0f)),
                    center = center, radius = radius)
                withTransform({ scale(1f, .75f) }) {
                    drawCircle(light, radius)
                }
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
            Image(painterResource(scene.art), null, Modifier.fillMaxSize().graphicsLayer {
                if (moving && scene == SetupScene.GOALS) {
                    val t = phase.value * 12.56637f
                    translationY = -size.height * .021f * sin(t)
                    rotationZ = 1.1f * sin(t)
                }
            })
            if (moving) Canvas(Modifier.fillMaxSize()) {
                val t = phase.value * 6.283185f
                val k = size.width / 320f
                withTransform({ scale(k, k, Offset.Zero) }) {
                    fun ray(x: Float, y: Float, degrees: Float, length: Float, beat: Float) {
                        val angle = degrees * .017453293f
                        val v = Offset(cos(angle), sin(angle))
                        val start = Offset(x, y) + v * (4f + 4f * beat)
                        drawLine(ink, start, start + v * length, 1.55f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round, alpha = beat)
                    }
                    when (scene) {
                        SetupScene.WELCOME, SetupScene.LANGUAGE -> {
                            val y = if (scene == SetupScene.WELCOME) 32f else 30f
                            for (i in 0..2) {
                                val beat = .5f + .5f * sin(t*4 - i*1.2f)
                                drawCircle(ink, 1.9f + beat, Offset(148f+i*12f, y-5f*beat))
                            }
                        }
                        SetupScene.ABOUT -> for (i in -1..1)
                            ray(218f, 28f, -90f+i*43f, 8f, .5f+.5f*sin(t*3+i))
                        SetupScene.GOALS -> for (i in 0..2)
                            ray(46f-i*5f, 97f+i*9f, 170f, 21f, .5f+.5f*sin(t*4+i))
                        SetupScene.TUTOR -> for (i in 0..1) {
                            val f = (phase.value * 3f + i*.5f) % 1f
                            val point = Offset(112f + 25f*f, 48f - 30f*f)
                            val alpha = sin(f*3.1415926f)
                            drawCircle(accent, 3.4f, point, alpha)
                            val top = point + Offset(2.5f, -13f)
                            drawLine(accent, point + Offset(2.5f,0f), top, 2f, alpha=alpha)
                            drawLine(accent, top, top+Offset(6f,3f), 2f, alpha=alpha)
                        }
                        SetupScene.READY -> for (i in 0..11) {
                            val f = (phase.value * 2f + i*.327f) % 1f
                            val x = (if (i%2==0) 54f else 266f) + 32f * sin(t*2+i*4f)
                            val y = 16f + 165f*f
                            drawLine(if (i%3==0) ink else accent, Offset(x,y),
                                Offset(x+5f*cos(t*4+i),y+7f*sin(t*4+i)),3f,alpha=sin(f*3.1415926f))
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
                        val bx = 24f + ((phase.value * 1.15f) % 1f) * 272f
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
