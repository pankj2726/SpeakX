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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.MotionArtwork
import com.example.ui.components.motionResource
import com.example.ui.theme.Sx

internal enum class SetupScene(val day: Color, val night: Color, val art: Int) {
    WELCOME(Color(0xFFFDFAF5), Color(0xFF262139), R.drawable.ill_c01_l1),
    LANGUAGE(Color(0xFFFFC1D6), Color(0xFF462533), R.drawable.ill_lib_translate),
    ABOUT(Color(0xFFBBE3FF), Color(0xFF18344A), R.drawable.ill_prof_account),
    GOALS(Color(0xFFAFDFCA), Color(0xFF173A33), R.drawable.ill_ch_future_tense_mastery),
    TUTOR(Color(0xFFD8CCFF), Color(0xFF31274A), R.drawable.ill_lib_listening),
    READY(Color(0xFFFFD459), Color(0xFF42341E), R.drawable.ill_c05_l4);

    val paper get() = if (Sx.isDark) night else day
}

private val bars = intArrayOf(10,24,41,17,7,29,53,34,19)
private val pen = Color(0xFF211E20)
private val sunny = Color(0xFFFFCF37)
private val coral = Color(0xFFFF7459)
private val chalk = Color(0xFFFFFBF0)
private val blue = Color(0xFF429FFA)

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
        targetValue = if (selected) 1f else 0.978f,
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

// The drawing and the original animated learners share the same 360 x 270 coordinate system.
private fun DrawScope.scenery(scene: SetupScene, dark: Boolean, foreground: Boolean, phase: Float, moving: Boolean) {
    val t = phase * 6.2831855f
    fun wave(angle: Float) = if (moving) sin(angle) else 0f
    val ink = if (dark) chalk else pen
    fun shape(path: Path, color: Color) {
        drawPath(path, color)
        drawPath(path, pen, style = Stroke(1.3f))
    }
    fun sun(x: Float, y: Float, r: Float) {
        drawCircle(sunny, r, Offset(x,y))
        drawCircle(pen, r, Offset(x,y), style = Stroke(1.3f))
    }
    fun cloud(x: Float, y: Float, k: Float) {
        withTransform({ translate(x + 14f * wave(t + y*.04f), y + 3f * wave(t*2 + x)); scale(k,k, Offset.Zero) }) {
            shape(Path().apply {
                moveTo(0f,0f)
                cubicTo(-4f,-12f, 7f,-23f, 22f,-18f)
                cubicTo(22f,-47f, 64f,-48f, 66f,-19f)
                cubicTo(82f,-27f, 94f,-15f, 92f,-7f)
                cubicTo(109f,-11f, 116f,-3f, 114f,0f)
                close()
            },chalk)
        }
    }
    fun spark(x: Float, y: Float, radius: Float, color: Color) {
        val r = radius * (1f + .31f * wave(t*3 + x))
        shape(Path().apply {
            moveTo(x,y-r)
            quadraticTo(x+1,y-1,x+r*.74f,y)
            quadraticTo(x+1,y+1,x,y+r)
            quadraticTo(x-1,y+1,x-r*.74f,y)
            quadraticTo(x-1,y-1,x,y-r)
        }, color)
    }
    fun bubble(x: Float, y: Float, k: Float, color: Color) {
        withTransform({ translate(x,y + 3f * wave(t*2)*k); scale(k,1f,Offset.Zero) }) {
            shape(Path().apply {
                moveTo(17f,38f)
                cubicTo(-14f,31f, -2f,-2f, 35f,0f)
                cubicTo(77f,-2f, 84f,42f, 31f,40f)
                lineTo(15f,51f);close()
            },color)
            for(i in 0..2) {
                val beat = (k * wave(t*2)).coerceAtLeast(0f) * wave(t*8-i*1.2f).coerceAtLeast(0f)
                drawCircle(pen, 3f + beat, Offset(23f+i*12,20f-6*beat))
            }
        }
    }
    when (scene) {
        SetupScene.WELCOME -> if (foreground) {
            bubble(56f,-35f,1f,sunny)
            bubble(304f,-24f,-1f,Color(0xFFFFA6C5))
            spark(181f,8f,13f,blue)
            spark(200f,-10f,6f,coral)
        }
        SetupScene.LANGUAGE -> if (!foreground) {
            sun(175f,110f + 7*wave(t),107f)
            cloud(-30f,84f,.95f); cloud(305f,109f,.82f)
            spark(57f,34f,13f,chalk); spark(307f,40f,9f,coral)
        }
        SetupScene.ABOUT -> if (!foreground) {
            sun(297f + 9*wave(t),75f,60f); cloud(254f,75f,1.3f)
            cloud(-45f,143f,1.1f)
            spark(195f,39f,13f,chalk)
        } else {
            drawLine(ink, Offset(0f, 278f), Offset(360f, 278f), 1.4f)
        }
        SetupScene.GOALS -> if (!foreground) {
            sun(289f,96f,81f)
            cloud(-44f,83f,1.25f); cloud(279f,106f,1.15f)
            cloud(213f,237f,.85f)
            for(i in 0..2) {
                val dx = 16f * wave(t*4+i)
                drawLine(ink,Offset(-3f+dx,194f+i*13-dx/4),Offset(56f-i*12+dx,179f+i*13-dx/4),1.2f)
            }
        }
        SetupScene.TUTOR -> if (!foreground) {
            for(i in 0..28) {
                val h = bars[i%9] * (1f + .47f*wave(t*6-i*.58f) + .22f*wave(t*9+i))
                val x = i * 13f
                drawLine(if(dark) Color(0xFF876ACA) else Color(0xFFAA8CED), Offset(x,105-h), Offset(x,105+h),6f, androidx.compose.ui.graphics.StrokeCap.Round)
            }
            spark(145f,40f,16f,sunny); spark(172f,51f,8f,chalk)
            spark(312f,55f,11f,coral)
        }
        SetupScene.READY -> if (!foreground) {
            sun(180f,132f,151f)
            cloud(-34f,154f,1.05f); cloud(275f,90f,1.22f)
            spark(54f,50f,17f,chalk); spark(310f,189f,17f,blue)
            spark(329f,158f,9f,coral)
        } else if (moving) {
            for(i in 0..15) {
                val f = (phase*2 + i*.327f) % 1f
                val x = (if (i%2 == 0) 44f else 316f) + 31f*sin(i*4f+t*2)
                val y = -20f + 280f*f
                val color = when(i%3) { 0 -> coral; 1 -> blue; else -> chalk }
                drawLine(color, Offset(x,y), Offset(x+6*cos(t*5+i),y+9*sin(t*5+i)),4f,
                    alpha = (4f*minOf(f,1f-f)).coerceAtMost(1f))
            }
        }
    }
}

@Composable
internal fun SetupArtwork(scene: SetupScene, modifier: Modifier) {
    val dark = Sx.isDark
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val still = setupStill()
    val moving = !still && lifecycle.isAtLeast(Lifecycle.State.STARTED)
    val clock = remember(scene) { Animatable(0f) }
    val enter = remember(scene, still) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(enter, still) {
        if (still) enter.snapTo(1f)
        else enter.animateTo(1f, tween(380, delayMillis = 30, easing = EaseOutStrong))
    }
    LaunchedEffect(clock, moving) {
        if (moving) clock.animateTo(1f, infiniteRepeatable(tween(7200, easing = LinearEasing)))
        else clock.snapTo(0f)
    }
    Box(modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
        @Composable fun Plane(front: Boolean) {
            Canvas(Modifier.fillMaxSize()) {
                val k = minOf(size.width / 360f, size.height / 270f)
                withTransform({
                    translate((size.width - k*360f)/2, (size.height - k*270f)/2)
                    scale(k,k,Offset.Zero)
                }) { scenery(scene, dark, front, clock.value, moving) }
            }
        }
        if (scene != SetupScene.WELCOME) Plane(false)
        if (scene == SetupScene.WELCOME && !dark) {
            WelcomeExchangeArtwork(Modifier.fillMaxSize().graphicsLayer {
                val s = 1.19f * (0.95f + 0.05f * enter.value)
                scaleX = s; scaleY = s
                alpha = enter.value
            })
        } else {
            val zoom = when (scene) {
                SetupScene.ABOUT -> 1.13f
                SetupScene.GOALS -> 1.24f
                SetupScene.READY -> 1.32f
                SetupScene.TUTOR -> 1.19f
                SetupScene.WELCOME -> 1.16f
                else -> 1.14f
            }
            // The runner still is c05_l4, but its animated export is indexed one chapter earlier.
            MotionArtwork(scene.art, null, Modifier.fillMaxSize().graphicsLayer {
                val s = zoom * (0.96f + 0.04f * enter.value)
                scaleX = s; scaleY = s
                alpha = enter.value
                if (scene == SetupScene.GOALS) {
                    val angle = clock.value * 12.566371f
                    translationY = -size.width * .023f * sin(angle)
                    rotationZ = 1.6f * sin(angle + .4f) * if (moving) 1f else 0f
                }
            }, motion = if (scene == SetupScene.READY) R.raw.motion_ill_c04_l4 else motionResource(scene.art))
        }
        if (scene == SetupScene.WELCOME || scene == SetupScene.READY || scene == SetupScene.ABOUT) Plane(true)
    }
}
