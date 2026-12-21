package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.VoiceCoach
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean, dignified animated tutor avatar for the Live screen.
 * Shows smooth expanding acoustic wave rings around the portrait when the tutor speaks,
 * and a calm breathing ring when idle or listening.
 */
@Composable
fun AnimatedCoachAvatar(
    coach: VoiceCoach,
    @DrawableRes portraitRes: Int,
    isSpeaking: Boolean,
    isListening: Boolean,
    isThinking: Boolean,
    mood: String,
    gesture: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "tutor_avatar_${coach.id}")
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val targetScale = when {
        reducedMotion -> 1f
        isSpeaking -> 1.025f + 0.02f * breathe
        isListening -> 1.015f
        else -> 1f + 0.01f * breathe
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f),
        label = "avatar_scale"
    )

    val ringColor = when {
        isSpeaking -> Sx.Blue
        isListening -> Sx.Green
        isThinking -> Color(0xFF7B61FF)
        else -> Sx.BlueSoft
    }

    Box(
        modifier = modifier.size(236.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(232.dp)) {
            val c = center
            val baseR = size.minDimension * 0.36f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColor.copy(alpha = if (isSpeaking) 0.22f else 0.12f), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = c
            )

            if (isSpeaking && !reducedMotion) {
                // Expanding concentric acoustic waves around the tutor avatar when speaking
                repeat(3) { idx ->
                    val p = (wavePhase + idx / 3f) % 1f
                    drawCircle(
                        color = Sx.Blue.copy(alpha = (1f - p) * 0.50f),
                        radius = baseR + 10.dp.toPx() + p * 32.dp.toPx(),
                        center = c,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            } else {
                drawCircle(
                    color = ringColor.copy(alpha = 0.28f),
                    radius = baseR + 14.dp.toPx() + (if (reducedMotion) 0f else breathe * 6.dp.toPx()),
                    center = c,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            if (isThinking && !reducedMotion) {
                val arcRadius = baseR + 12.dp.toPx()
                drawArc(
                    color = ringColor.copy(alpha = 0.7f),
                    startAngle = orbitAngle,
                    sweepAngle = 110f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(c.x - arcRadius, c.y - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2)
                )
                val rad = orbitAngle * PI / 180.0
                drawCircle(
                    color = ringColor,
                    radius = 4.dp.toPx(),
                    center = Offset(c.x + (arcRadius * cos(rad)).toFloat(), c.y + (arcRadius * sin(rad)).toFloat())
                )
            }
        }

        Box(
            modifier = Modifier
                .size(164.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(8.dp, CircleShape, ambientColor = ringColor.copy(alpha = 0.20f))
                .clip(CircleShape)
                .background(Sx.White)
                .border(3.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(portraitRes),
                contentDescription = coach.name,
                modifier = Modifier
                    .size(156.dp)
                    .clip(CircleShape)
            )
        }
    }
}
