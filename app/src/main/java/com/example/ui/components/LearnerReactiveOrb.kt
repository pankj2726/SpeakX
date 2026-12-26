package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import kotlin.math.PI

/**
 * Symmetric Learner-side Cosmic Dust Vortex matching [SiriMotionOrb]'s exact
 * hollow stardust particle ring visual language (https://pin.it/7Ba5ymUIq).
 * Shimmers in cool indigo/lilac dust when speaking; dims to ash-silver when muted.
 */
@Composable
fun LearnerReactiveOrb(
    label: String,
    isUserSpeaking: Boolean,
    isConnected: Boolean,
    isThinking: Boolean,
    isMuted: Boolean,
    enabled: Boolean,
    reducedMotion: Boolean,
    micLevelProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val field = remember { DustParticleField(count = 600, seed = 202632) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val transition = rememberInfiniteTransition(label = "cosmic_learner_vortex")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 4200 else 9500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_vortex_phase"
    )

    val palette = when {
        isMuted -> listOf(Sx.DustMutedDim, Sx.DustMutedMid, Sx.DustMutedBright, Sx.DustCaptionSub)
        isUserSpeaking -> listOf(Sx.DustIndigo, Sx.DustCoolBlue, Sx.DustMagenta, Sx.DustSpark)
        isThinking -> listOf(Sx.DustIndigo, Sx.DustCoolBlue, Sx.DustPurple, Sx.DustLilac)
        isConnected -> listOf(Sx.DustIndigo, Sx.DustViolet, Sx.DustPurple, Sx.DustLilac)
        else -> listOf(Sx.DustIndigo, Sx.DustCoolBlue, Sx.DustViolet, Sx.DustLilac)
    }

    val stateDesc = when {
        isMuted -> "Microphone muted"
        isUserSpeaking -> "Listening to you"
        isThinking -> "Processing your turn"
        isConnected -> "Microphone live"
        else -> "Tap to speak"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .semantics {
                    contentDescription = label
                    stateDescription = stateDesc
                }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val mic = if (isMuted) 0f else micLevelProvider().coerceIn(0f, 1f)
                val energy = when {
                    isMuted -> 0.14f
                    isUserSpeaking -> (0.60f + mic * 1.3f).coerceIn(0.60f, 1.0f)
                    isThinking -> 0.48f
                    isConnected -> (0.34f + mic * 0.9f).coerceIn(0.34f, 0.85f)
                    else -> 0.28f
                }
                drawCosmicDustVortex(
                    field = field,
                    palette = palette,
                    paint = paint,
                    phase = if (reducedMotion) 0f else phase,
                    energy = energy,
                    isMuted = isMuted,
                    reducedMotion = reducedMotion
                )
            }
            Icon(
                imageVector = when {
                    isMuted -> SxIcons.MicOff
                    isUserSpeaking || (isConnected && !isMuted) -> SxIcons.MicWave
                    else -> SxIcons.Mic
                },
                contentDescription = null,
                tint = if (isMuted) Sx.DustMutedBright else Sx.DustCaptionInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = if (isMuted) Sx.DustMutedBright else Sx.DustCaptionInk,
            style = SxType.Nav
        )
    }
}
