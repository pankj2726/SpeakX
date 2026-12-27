package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.*

/** Native drawing in a 260 unit square. Mic energy stays on device. */
@Composable
internal fun TutorOrb(
    modifier: Modifier, label: String, speaking: Boolean = false,
    listening: Boolean = false, thinking: Boolean = false, paused: Boolean = false,
    energy: Float = 0f, reduced: Boolean = LocalReducedMotion.current
) {
    val clock = if (!paused && !reduced) {
        rememberInfiniteTransition(label = "Tutor").animateFloat(
            initialValue = 0f, targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(5600, easing = LinearEasing)), label = "Breathing"
        )
    } else null
    Canvas(modifier.semantics { contentDescription = label }) {
        val t = clock?.value ?: 0f
        val s = size.minDimension / 260f
        val c = center + Offset(0f, -4f * sin(t) * s)
        val radius = s * (90f + if (listening && !reduced && !paused) 6f * energy.coerceIn(0f,1f) else 0f)
        fun halo(pos: Offset, r: Float, color: Color) {
            drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), pos, r), r, pos)
        }
        halo(c,125*s,Color(0x88575BFB))
        drawCircle(Brush.radialGradient(
            0f to Color(0xFF000619), .62f to Color(0xFF04081A),
            .85f to Color(0xFF101632), 1f to Color(0xFF2F3977),
            center=c + Offset(0f,7*s), radius=radius*1.07f
        ),radius,c)
        drawCircle(Brush.linearGradient(listOf(Color(0x998194FF),Color(0x223E409A),Color(0x886B99EB)),
            c-Offset(radius,radius),c+Offset(radius,radius)),radius,c,style=androidx.compose.ui.graphics.drawscope.Stroke(1.7f*s))
        val face = if (thinking) c + Offset(8*s*sin(3*t),-7*s) else c
        val breath = if (speaking) .09f*sin(7*t)+.05f*sin(11*t) else .035f*sin(t)
        val h = 30*s*(1f+breath)
        val alpha = if (paused) .55f else 1f
        halo(face-Offset(22*s,0f),68*s,Color(0xCC7144FF).copy(alpha=.78f*alpha))
        halo(face+Offset(22*s,0f),66*s,Color(0xCC27BEFF).copy(alpha=.78f*alpha))
        val fill = Brush.linearGradient(listOf(Color(0xFF7759ED),Color(0xFF998AFF),Color(0xFF5499FF),Color(0xFF69E3FF)),
            face-Offset(50*s,12*s),face+Offset(50*s,12*s))
        for (k in 9 downTo 0) {
            val w = (45+k)*s
            val y = h + (k-5)*s
            drawRoundRect(fill,face-Offset(w,y),Size(w*2,y*2),CornerRadius(21*s+k*s),alpha=alpha*(if(k==0) .84f else .12f))
        }
        val blink = if(paused) .12f else (abs(t-3.2f)*9f).coerceIn(.1f,1f)
        for (side in listOf(-1,1)) {
            val eye=face+Offset(side*20*s,0f)
            halo(eye,18*s,Color(0xAAFFFFFF))
            val dy=Offset(0f,11*s*blink)
            drawLine(Color.White,eye-dy,eye+dy,6*s,StrokeCap.Round)
        }
    }
}
