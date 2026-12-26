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
 * Symmetric Learner-side 3D Fibonacci Particle Orb (1,200 particles) matching [SiriMotionOrb]
 * and crossfading smoothly with the active tutor voice's color signature!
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
    val field = remember { FibonacciSphereField(count = 1200, seed = 202622) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = isMuted)
    val transition = rememberInfiniteTransition(label = "fibonacci_learner_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isUserSpeaking) 4400 else 9600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "learner_fib_phase"
    )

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
                    isUserSpeaking -> (0.64f + mic * 1.1f).coerceIn(0.64f, 1.0f)
                    isThinking -> 0.48f
                    isConnected -> (0.38f + mic * 0.8f).coerceIn(0.38f, 0.86f)
                    else -> 0.30f
                }
                drawHighResParticleOrb(
                    field = field,
                    palette = palette,
                    paint = paint,
                    phase = if (reducedMotion) 0.45f else phase,
                    energy = energy,
                    isMuted = isMuted,
                    reducedMotion = reducedMotion,
                    showFloorShadow = false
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
                modifier = Modifier.size(22.dp)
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
