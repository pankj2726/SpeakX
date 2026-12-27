package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Sx

/**
 * Exact pastel portrait stage backgrounds from SpeakX_Live_Expressions (1).html
 * and SpeakX_Profile (2).html (`['#ffe0d2','#ffecb6','#daeee7','#e9dfff']`).
 */
fun liveStageColor(voiceId: String): Color = when (voiceId.lowercase()) {
    "aoede", "zephyr", "kavya" -> Sx.LiveStageAoede
    "charon", "orus", "arjun" -> Sx.LiveStageCharon
    "puck", "fenrir", "rohan" -> Sx.LiveStagePuck
    else -> Sx.LiveStageKore
}

fun liveTutorFamily(voiceId: String): String = when (voiceId.lowercase()) {
    "aoede", "zephyr", "kavya" -> "aoede"
    "charon", "orus", "arjun" -> "charon"
    "puck", "fenrir", "rohan" -> "puck"
    else -> "kore"
}

/** Resolves any of the 32 official expressive tutor poses (4 tutors x 8 expressions). */
@DrawableRes
fun tutorExpressionRes(voiceId: String, expression: String): Int {
    val fam = liveTutorFamily(voiceId)
    val expr = expression.lowercase()
    return when (fam) {
        "aoede" -> when (expr) {
            "listening" -> R.drawable.tutor_aoede_listening
            "thinking" -> R.drawable.tutor_aoede_thinking
            "speaking" -> R.drawable.tutor_aoede_speaking
            "curious" -> R.drawable.tutor_aoede_curious
            "focused" -> R.drawable.tutor_aoede_focused
            "encouraging" -> R.drawable.tutor_aoede_encouraging
            "delighted" -> R.drawable.tutor_aoede_delighted
            else -> R.drawable.tutor_aoede_ready
        }
        "charon" -> when (expr) {
            "listening" -> R.drawable.tutor_charon_listening
            "thinking" -> R.drawable.tutor_charon_thinking
            "speaking" -> R.drawable.tutor_charon_speaking
            "curious" -> R.drawable.tutor_charon_curious
            "focused" -> R.drawable.tutor_charon_focused
            "encouraging" -> R.drawable.tutor_charon_encouraging
            "delighted" -> R.drawable.tutor_charon_delighted
            else -> R.drawable.tutor_charon_ready
        }
        "puck" -> when (expr) {
            "listening" -> R.drawable.tutor_puck_listening
            "thinking" -> R.drawable.tutor_puck_thinking
            "speaking" -> R.drawable.tutor_puck_speaking
            "curious" -> R.drawable.tutor_puck_curious
            "focused" -> R.drawable.tutor_puck_focused
            "encouraging" -> R.drawable.tutor_puck_encouraging
            "delighted" -> R.drawable.tutor_puck_delighted
            else -> R.drawable.tutor_puck_ready
        }
        else -> when (expr) {
            "listening" -> R.drawable.tutor_kore_listening
            "thinking" -> R.drawable.tutor_kore_thinking
            "speaking" -> R.drawable.tutor_kore_speaking
            "curious" -> R.drawable.tutor_kore_curious
            "focused" -> R.drawable.tutor_kore_focused
            "encouraging" -> R.drawable.tutor_kore_encouraging
            "delighted" -> R.drawable.tutor_kore_delighted
            else -> R.drawable.tutor_kore_ready
        }
    }
}

/** Circular illustrated tutor portrait used on Choose Tutor rows (`.tutor-avatar`). */
@Composable
fun ProtoTutorAvatar(
    voiceId: String,
    size: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(liveStageColor(voiceId))
            .border(1.dp, Sx.Line, CircleShape),
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(tutorExpressionRes(voiceId, "ready")),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.15f
                    scaleY = 1.15f
                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                }
        )
    }
}

/**
 * Approved SpeakX_Profile (2).html `#liveArt` expressive arch portrait stage
 * (`border-radius: 45% 45% 18px 18px`), driven by real live voice state & expression poses.
 */
@Composable
fun LiveTutorPortraitStage(
    voiceId: String,
    expression: String,
    isSpeaking: Boolean,
    isListening: Boolean,
    isThinking: Boolean,
    isPaused: Boolean,
    micLevel: Float = 0f,
    reducedMotion: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val stageBg = liveStageColor(voiceId)
    val archShape = RoundedCornerShape(
        topStart = CornerSize(45),
        topEnd = CornerSize(45),
        bottomEnd = CornerSize(18.dp),
        bottomStart = CornerSize(18.dp)
    )
    val motion = rememberInfiniteTransition(label = "live_tutor_pose")
    val bob by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 480 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_tutor_bob"
    )
    val activeTilt = if (reducedMotion || isPaused) 0f else when {
        isSpeaking -> bob * 0.9f
        isListening -> bob * (0.4f + micLevel.coerceIn(0f, 1f) * 1.4f)
        isThinking -> bob * 0.6f
        else -> bob * 0.25f
    }
    val activeShiftY = if (reducedMotion || isPaused) 0f else when {
        isSpeaking -> bob * 4.5f
        isListening -> bob * (2.0f + micLevel.coerceIn(0f, 1f) * 3.0f)
        else -> bob * 2.0f
    }
    val activeScale = if (reducedMotion || isPaused) 1f else when {
        isSpeaking -> 1.015f + (bob * 0.012f)
        isListening -> 1.0f + (micLevel.coerceIn(0f, 1f) * 0.02f)
        else -> 1f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .heightIn(min = 210.dp, max = 280.dp)
            .clip(archShape)
            .background(stageBg),
        contentAlignment = Alignment.BottomCenter
    ) {
        Crossfade(
            targetState = expression.lowercase(),
            animationSpec = tween(if (reducedMotion) 0 else 220),
            label = "live_tutor_expr_crossfade"
        ) { targetExpr ->
            Image(
                painter = painterResource(tutorExpressionRes(voiceId, targetExpr)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize(0.95f)
                    .graphicsLayer {
                        translationY = activeShiftY
                        rotationZ = activeTilt
                        scaleX = activeScale
                        scaleY = activeScale
                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                    }
            )
        }
    }
}
