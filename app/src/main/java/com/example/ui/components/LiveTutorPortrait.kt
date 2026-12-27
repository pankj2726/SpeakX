package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Sx
import kotlinx.coroutines.delay

/**
 * 8 distinct pastel portrait stage backgrounds — one unique stage per Gemini Voice Tutor.
 */
fun liveStageColor(voiceId: String): Color = when (liveTutorFamily(voiceId)) {
    "aoede" -> Sx.LiveStageAoede
    "charon" -> Sx.LiveStageCharon
    "puck" -> Sx.LiveStagePuck
    "zephyr" -> Sx.LiveStageZephyr
    "leda" -> Sx.LiveStageLeda
    "fenrir" -> Sx.LiveStageFenrir
    "orus" -> Sx.LiveStageOrus
    else -> Sx.LiveStageKore
}

fun liveTutorFamily(voiceId: String): String = when (voiceId.lowercase()) {
    "aoede", "kavya" -> "aoede"
    "charon", "arjun" -> "charon"
    "puck", "rohan" -> "puck"
    "zephyr" -> "zephyr"
    "leda" -> "leda"
    "fenrir" -> "fenrir"
    "orus" -> "orus"
    else -> "kore"
}

/** Resolves any of the 64 crisp 704x600 tutor portraits (8 unique Gemini tutors x 8 expressions). */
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
        "zephyr" -> when (expr) {
            "listening" -> R.drawable.tutor_zephyr_listening
            "thinking" -> R.drawable.tutor_zephyr_thinking
            "speaking" -> R.drawable.tutor_zephyr_speaking
            "curious" -> R.drawable.tutor_zephyr_curious
            "focused" -> R.drawable.tutor_zephyr_focused
            "encouraging" -> R.drawable.tutor_zephyr_encouraging
            "delighted" -> R.drawable.tutor_zephyr_delighted
            else -> R.drawable.tutor_zephyr_ready
        }
        "leda" -> when (expr) {
            "listening" -> R.drawable.tutor_leda_listening
            "thinking" -> R.drawable.tutor_leda_thinking
            "speaking" -> R.drawable.tutor_leda_speaking
            "curious" -> R.drawable.tutor_leda_curious
            "focused" -> R.drawable.tutor_leda_focused
            "encouraging" -> R.drawable.tutor_leda_encouraging
            "delighted" -> R.drawable.tutor_leda_delighted
            else -> R.drawable.tutor_leda_ready
        }
        "fenrir" -> when (expr) {
            "listening" -> R.drawable.tutor_fenrir_listening
            "thinking" -> R.drawable.tutor_fenrir_thinking
            "speaking" -> R.drawable.tutor_fenrir_speaking
            "curious" -> R.drawable.tutor_fenrir_curious
            "focused" -> R.drawable.tutor_fenrir_focused
            "encouraging" -> R.drawable.tutor_fenrir_encouraging
            "delighted" -> R.drawable.tutor_fenrir_delighted
            else -> R.drawable.tutor_fenrir_ready
        }
        "orus" -> when (expr) {
            "listening" -> R.drawable.tutor_orus_listening
            "thinking" -> R.drawable.tutor_orus_thinking
            "speaking" -> R.drawable.tutor_orus_speaking
            "curious" -> R.drawable.tutor_orus_curious
            "focused" -> R.drawable.tutor_orus_focused
            "encouraging" -> R.drawable.tutor_orus_encouraging
            "delighted" -> R.drawable.tutor_orus_delighted
            else -> R.drawable.tutor_orus_ready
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
 * Approved SpeakX Live Tutor arch portrait stage (`45% 45% 18dp 18dp`) featuring
 * 8 unique Gemini voice tutors and **true multi-frame SMIL-sampled keyframe animations**
 * (`ready`, `listening`, `thinking`, `speaking`) respecting `reducedMotion`.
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
    val ctx = LocalContext.current
    val fam = liveTutorFamily(voiceId)
    val expr = expression.lowercase()
    val stageBg = liveStageColor(fam)
    val archShape = RoundedCornerShape(
        topStart = CornerSize(45),
        topEnd = CornerSize(45),
        bottomEnd = CornerSize(18.dp),
        bottomStart = CornerSize(18.dp)
    )

    val animFrames = remember(fam, expr) {
        val base = tutorExpressionRes(fam, expr)
        if (expr in setOf("ready", "listening", "thinking", "speaking")) {
            val extras = (1..3).mapNotNull { fi ->
                val id = ctx.resources.getIdentifier("tutor_${fam}_${expr}_f$fi", "drawable", ctx.packageName)
                if (id != 0) id else null
            }
            if (extras.isNotEmpty()) listOf(base) + extras else listOf(base)
        } else {
            listOf(base)
        }
    }

    var frameIdx by remember(fam, expr, reducedMotion, isPaused) { mutableIntStateOf(0) }
    val frameDelayMs = when {
        isSpeaking -> 340L
        isThinking -> 540L
        isListening -> 480L
        else -> 680L
    }

    LaunchedEffect(fam, expr, animFrames.size, reducedMotion, isPaused, frameDelayMs) {
        frameIdx = 0
        if (!reducedMotion && !isPaused && animFrames.size > 1) {
            while (true) {
                delay(frameDelayMs)
                frameIdx = (frameIdx + 1) % animFrames.size
            }
        }
    }

    val activeShiftY = if (reducedMotion || isPaused) 0f else when {
        isSpeaking -> if (frameIdx % 2 == 1) -2.5f else 0f
        isListening -> -micLevel.coerceIn(0f, 1f) * 4f
        else -> 0f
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
            targetState = animFrames.getOrElse(frameIdx) { animFrames.first() },
            animationSpec = tween(if (reducedMotion) 0 else 110),
            label = "live_tutor_anim_frame"
        ) { resId ->
            Image(
                painter = painterResource(resId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize(0.96f)
                    .graphicsLayer {
                        translationY = activeShiftY
                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                    }
            )
        }
    }
}
