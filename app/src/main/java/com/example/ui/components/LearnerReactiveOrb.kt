package com.example.ui.components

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
 * Symmetric Learner-side Iridescent Breathing Glass Bubble matching [SiriMotionOrb]
 * (https://pin.it/wnCarNH5N) on pure #FFFFFF Light Theme.
 * Swirls with aqua-violet-rose plasma while live/listening; softens to frosted slate when muted.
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
    val paths = remember { BreathingOrbPaths(segments = 60) }
    val transition = rememberInfiniteTransition(label = "iridescent_learner_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 3800 else 7800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_orb_phase"
    )

    val palette = when {
        isMuted -> listOf(Sx.IrisMutedRim, Sx.IrisMutedLobe, Sx.IrisMutedRim, Sx.IrisMutedLobe, Sx.IrisMutedRim, Sx.IrisMutedLobe)
        isUserSpeaking -> listOf(Sx.IrisCyan, Sx.IrisSky, Sx.IrisIndigo, Sx.IrisMagenta, Sx.IrisPink, Sx.IrisRose)
        isThinking -> listOf(Sx.IrisCyan, Sx.IrisBlue, Sx.IrisViolet, Sx.IrisOrchid, Sx.IrisSky, Sx.IrisRose)
        isConnected -> listOf(Sx.IrisAqua, Sx.IrisBlue, Sx.IrisViolet, Sx.IrisMagenta, Sx.IrisPink, Sx.IrisRose)
        else -> listOf(Sx.IrisCyan, Sx.IrisSky, Sx.IrisViolet, Sx.IrisOrchid, Sx.IrisPink, Sx.IrisRose)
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
                    isMuted -> 0.08f
                    isUserSpeaking -> (0.58f + mic * 1.2f).coerceIn(0.58f, 1.0f)
                    isThinking -> 0.46f
                    isConnected -> (0.34f + mic * 0.8f).coerceIn(0.34f, 0.85f)
                    else -> 0.24f
                }
                drawIridescentBreathingOrb(
                    paths = paths,
                    phase = if (reducedMotion) 0f else phase,
                    energy = energy,
                    isMuted = isMuted,
                    reducedMotion = reducedMotion,
                    showFloorShadow = false,
                    coreColorSet = palette
                )
            }
            Icon(
                imageVector = when {
                    isMuted -> SxIcons.MicOff
                    isUserSpeaking || (isConnected && !isMuted) -> SxIcons.MicWave
                    else -> SxIcons.Mic
                },
                contentDescription = null,
                tint = if (isMuted) Sx.LiveMuted else Sx.LiveInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = if (isMuted) Sx.LiveMuted else Sx.LiveInk,
            style = SxType.Nav
        )
    }
}
