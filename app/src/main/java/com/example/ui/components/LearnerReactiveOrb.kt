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
import androidx.compose.ui.graphics.Path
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
 * Compatibility wrapper matching the calm ChatGPT Voice Mode Liquid Circle style (v2.3.0).
 * Live screen footer now uses the classic minimal obsidian Speak button per user feedback.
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
    voiceId: String = "kore",
    size: Dp = 112.dp
) {
    val clip = remember { Path() }
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = isMuted)
    val transition = rememberInfiniteTransition(label = "learner_liquid_circle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 4800 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_liquid_phase"
    )
    val stateDesc = when {
        isMuted -> "Microphone muted"
        isUserSpeaking -> "Listening to you"
        isThinking -> "Processing your turn"
        isConnected -> "Microphone live"
        else -> "Tap to speak"
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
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
                val energy = if (isMuted) 0.08f else (0.34f + mic * 0.6f).coerceIn(0.34f, 0.9f)
                drawChatGptVoiceCircle(clip, palette, if (reducedMotion) 0.5f else phase, energy, isMuted, reducedMotion)
            }
            Icon(
                imageVector = if (isMuted) SxIcons.MicOff else SxIcons.Mic,
                contentDescription = null,
                tint = if (isMuted) Sx.LiveMuted else Sx.LiveInk,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, color = if (isMuted) Sx.LiveMuted else Sx.LiveInk, style = SxType.Nav)
    }
}
