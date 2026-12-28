package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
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

private val pen = Color(0xFF211E20)
private val sunny = Color(0xFFFFCF37)
private val coral = Color(0xFFFF7459)
private val chalk = Color(0xFFFFFBF0)
private val blue = Color(0xFF429FFA)

// The drawing and the original animated learners share the same 360 x 270 coordinate system.
private fun DrawScope.scenery(scene: SetupScene, dark: Boolean, foreground: Boolean) {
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
        withTransform({ translate(x,y); scale(k,k, Offset.Zero) }) {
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
    fun spark(x: Float, y: Float, r: Float, color: Color) {
        shape(Path().apply {
            moveTo(x,y-r)
            quadraticTo(x+1,y-1,x+r*.74f,y)
            quadraticTo(x+1,y+1,x,y+r)
            quadraticTo(x-1,y+1,x-r*.74f,y)
            quadraticTo(x-1,y-1,x,y-r)
        }, color)
    }
    fun bubble(x: Float, y: Float, k: Float, color: Color) {
        withTransform({ translate(x,y); scale(k,1f,Offset.Zero) }) {
            shape(Path().apply {
                moveTo(17f,38f)
                cubicTo(-14f,31f, -2f,-2f, 35f,0f)
                cubicTo(77f,-2f, 84f,42f, 31f,40f)
                lineTo(15f,51f);close()
            },color)
            for(i in 0..2) drawCircle(pen, 3f, Offset(23f+i*12,20f))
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
            sun(175f,110f,107f)
            cloud(-30f,84f,.95f); cloud(305f,109f,.82f)
            spark(57f,34f,13f,chalk); spark(307f,40f,9f,coral)
        }
        SetupScene.ABOUT -> if (!foreground) {
            sun(297f,75f,60f); cloud(254f,75f,1.3f)
            cloud(-45f,143f,1.1f)
            spark(195f,39f,13f,chalk)
        } else {
            drawLine(ink, Offset(0f, 278f), Offset(360f, 278f), 1.4f)
        }
        SetupScene.GOALS -> if (!foreground) {
            sun(289f,96f,81f)
            cloud(-44f,83f,1.25f); cloud(279f,106f,1.15f)
            cloud(213f,237f,.85f)
            for(i in 0..2) drawLine(ink,Offset(-3f,194f+i*13),Offset(56f-i*12,179f+i*13),1.2f)
        }
        SetupScene.TUTOR -> if (!foreground) {
            for(i in 0..28) {
                val h = listOf(10,24,41,17,7,29,53,34,19)[i%9].toFloat()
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
        }
    }
}

@Composable
internal fun SetupArtwork(scene: SetupScene, modifier: Modifier) {
    val dark = Sx.isDark
    Box(modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
        @Composable fun Plane(front: Boolean) {
            Canvas(Modifier.fillMaxSize()) {
                val k = minOf(size.width / 360f, size.height / 270f)
                withTransform({
                    translate((size.width - k*360f)/2, (size.height - k*270f)/2)
                    scale(k,k,Offset.Zero)
                }) { scenery(scene, dark, front) }
            }
        }
        Plane(false)
        if (scene == SetupScene.WELCOME && !dark) {
            WelcomeExchangeArtwork(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.19f; scaleY = 1.19f })
        } else {
            val zoom = when (scene) {
                SetupScene.ABOUT -> 1.13f
                SetupScene.GOALS -> 1.24f
                SetupScene.READY -> 1.32f
                SetupScene.TUTOR -> 1.19f
                SetupScene.WELCOME -> 1.16f
                else -> 1.14f
            }
            MotionArtwork(scene.art, null, Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom; scaleY = zoom
            })
        }
        Plane(true)
    }
}
