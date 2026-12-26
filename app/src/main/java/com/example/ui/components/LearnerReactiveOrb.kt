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
 * Symmetric Learner-side reactive acoustic element matching [SiriMotionOrb]'s
 * exact glassmorphic liquid-orb visual language, replacing the plain black square Speak button.
 * Reads [micLevelProvider] strictly inside Canvas DrawScope for 60fps zero-recomposition motion.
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
    size: Dp = 108.dp
) {
    val paths = remember { List(3) { Path() } }
    val transition = rememberInfiniteTransition(label = "siri_learner_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 1900 else 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 720 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "learner_pulse"
    )
    val waveProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_wave"
    )

    val colors = when {
        isMuted -> listOf(Sx.OrbSlateMid, Sx.OrbSlateLight, Sx.OrbSlateDark)
        isUserSpeaking -> listOf(Sx.OrbTeal, Sx.OrbCyan, Sx.Blue)
        isThinking -> listOf(Sx.OrbPeriwinkle, Sx.OrbViolet, Sx.OrbCyan)
        isConnected -> listOf(Sx.Blue, Sx.OrbTeal, Sx.OrbCyan)
        else -> listOf(Sx.OrbDepth, Sx.BlueInk, Sx.OrbIndigo)
    }
    val rimColor = when {
        isMuted -> Sx.OrbSlateDark
        isUserSpeaking -> Sx.OrbTeal
        else -> Sx.OrbDepth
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
                    isMuted -> 0.12f
                    isUserSpeaking -> (0.58f + mic * 1.4f).coerceIn(0.58f, 1.0f)
                    isThinking -> 0.50f
                    isConnected -> (0.28f + mic * 1.0f).coerceIn(0.28f, 0.85f)
                    else -> 0.24f
                }
                drawGlassAcousticOrb(
                    paths = paths,
                    colors = colors,
                    rimColor = rimColor,
                    phase = if (reducedMotion) 0f else phase,
                    pulse = if (reducedMotion) 1f else pulse,
                    energy = energy,
                    waveProgress = if (reducedMotion) 0.4f else waveProgress,
                    waveCount = if (!isMuted && (isUserSpeaking || isThinking)) 2 else 0,
                    sparkCount = if (!isMuted && isUserSpeaking) 4 else 0,
                    reducedMotion = reducedMotion,
                    radiusFraction = 0.30f
                )
            }
            // Crisp center microphone indicator inside the matching glass orb
            Icon(
                imageVector = when {
                    isMuted -> SxIcons.MicOff
                    isUserSpeaking || (isConnected && !isMuted) -> SxIcons.MicWave
                    else -> SxIcons.Mic
                },
                contentDescription = null,
                tint = Sx.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = if (isMuted) Sx.Muted else Sx.Ink,
            style = SxType.Nav
        )
    }
}
