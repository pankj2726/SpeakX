package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VoiceCoach
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Expressive animated coach avatar for the Live Voice screen.
 * Reacts to conversation state (`isSpeaking`, `isListening`, `isThinking`) and AI `mood`/`gesture`
 * (`laugh`, `smile`, `encourage`, `celebrate`, `think`, `wave`, `nod`, `thumbs_up`, `sparkle`, `clap`)
 * with breathing motion, orbital activity badges, laugh bounces, and acoustic halo ripples.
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
    val transition = rememberInfiniteTransition(label = "coach_avatar_${coach.id}")
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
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
    val bouncePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (mood == "laugh") 320 else 580, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    val isLaughing = mood.equals("laugh", ignoreCase = true)
    val isCelebrating = mood.equals("celebrate", ignoreCase = true) || gesture.equals("clap", ignoreCase = true)
    val isSmiling = mood.equals("smile", ignoreCase = true) || mood.equals("encourage", ignoreCase = true)

    val targetScale = when {
        reducedMotion -> 1f
        isLaughing && isSpeaking -> 1.05f + 0.04f * bouncePhase
        isCelebrating -> 1.06f
        isListening -> 1.04f + 0.02f * breathe
        isSpeaking -> 1.02f + 0.025f * bouncePhase
        else -> 1f + 0.015f * breathe
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "avatar_scale"
    )

    val targetTilt = when {
        reducedMotion -> 0f
        isLaughing -> (bouncePhase - 0.5f) * 7f
        isThinking -> (breathe - 0.5f) * 5f
        gesture == "nod" && isSpeaking -> (bouncePhase - 0.5f) * 4f
        else -> (breathe - 0.5f) * 1.6f
    }
    val tilt by animateFloatAsState(targetValue = targetTilt, label = "avatar_tilt")

    val verticalOffsetPx = when {
        reducedMotion -> 0f
        isLaughing -> -10f * bouncePhase
        isSpeaking -> -4f * bouncePhase
        else -> -3f * breathe
    }

    val ringColor = when {
        isLaughing || isCelebrating -> Color(0xFFD99126) // Warm amber joy
        isListening -> Sx.Blue
        isThinking -> Color(0xFF7B61FF)
        isSpeaking -> Sx.Green
        else -> Sx.BlueSoft
    }

    val activityEmoji = when (coach.id) {
        "arpana" -> "☕"
        "lily" -> "✨"
        "paul" -> "💼"
        else -> "⚡"
    }

    val reactionBadge: Pair<String, String> = when {
        isThinking -> "💭" to "Thinking"
        isListening -> "🎙️" to "Listening"
        isLaughing -> "😄" to "Laughing"
        isCelebrating -> "🎉" to "Awesome!"
        gesture == "wave" -> "👋" to "Hey there!"
        gesture == "thumbs_up" -> "👍" to "Great!"
        gesture == "sparkle" || mood == "curious" -> "✨" to coach.activityLabel
        isSpeaking || isSmiling -> "😊" to coach.activityLabel
        else -> activityEmoji to coach.activityLabel
    }

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        // Multi-ring animated acoustic & emotion aura
        Canvas(Modifier.size(236.dp)) {
            val c = center
            val baseR = size.minDimension * 0.36f
            val pulse = if (reducedMotion) 0f else if (isSpeaking || isListening) bouncePhase else breathe

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColor.copy(alpha = 0.22f), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = c
            )

            // Expanding ripple ring
            drawCircle(
                color = ringColor.copy(alpha = if (isSpeaking || isListening) 0.45f - pulse * 0.25f else 0.18f),
                radius = baseR + 18.dp.toPx() + pulse * 14.dp.toPx(),
                center = c,
                style = Stroke(width = 2.dp.toPx())
            )

            // Rotating segmented arc ring
            val arcRadius = baseR + 10.dp.toPx()
            val startAngle = if (reducedMotion) 0f else orbitAngle
            drawArc(
                color = ringColor.copy(alpha = 0.65f),
                startAngle = startAngle,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(c.x - arcRadius, c.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2)
            )
            drawArc(
                color = Sx.Blue.copy(alpha = 0.35f),
                startAngle = startAngle + 180f,
                sweepAngle = 80f,
                useCenter = false,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(c.x - arcRadius, c.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2)
            )

            // Orbiting activity dot
            val rad = (startAngle * PI / 180.0)
            val dotX = c.x + (arcRadius * cos(rad)).toFloat()
            val dotY = c.y + (arcRadius * sin(rad)).toFloat()
            drawCircle(color = ringColor, radius = 4.5.dp.toPx(), center = Offset(dotX, dotY))
        }

        // Main circular portrait with breathing, bounce, and head tilt
        Box(
            modifier = Modifier
                .size(162.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = tilt
                    translationY = verticalOffsetPx
                }
                .shadow(10.dp, CircleShape, ambientColor = ringColor.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(Sx.White)
                .border(3.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(portraitRes),
                contentDescription = coach.name,
                modifier = Modifier
                    .size(154.dp)
                    .clip(CircleShape)
            )
        }

        // Orbiting coach activity icon pill (top-right)
        val badgeFloat = if (reducedMotion) 0 else (-5f * breathe).roundToInt()
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(-14, 18 + badgeFloat) }
                .shadow(4.dp, CircleShape)
                .size(38.dp)
                .clip(CircleShape)
                .background(Sx.White)
                .border(1.dp, Sx.Line, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(activityEmoji, fontSize = 18.sp)
        }

        // Dynamic expression / gesture pill (bottom)
        AnimatedContent(
            targetState = reactionBadge,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.88f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.9f)) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-6).dp),
            label = "reaction_pill"
        ) { (emoji, label) ->
            Row(
                modifier = Modifier
                    .shadow(4.dp, RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .background(Sx.White)
                    .border(1.dp, ringColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 14.sp)
                Text(
                    "  $label",
                    style = SxType.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.Ink
                )
            }
        }
    }
}
