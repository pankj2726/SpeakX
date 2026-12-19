package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.screens.CallPhase
import com.example.ui.screens.LiveCallUi
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX

@Composable
fun LiveCallStatusStrip(
    ui: LiveCallUi,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    val dotColor = when (ui.phase) {
        CallPhase.LIVE -> c.emeraldInk
        CallPhase.CONNECTING -> c.goldInk
        CallPhase.IDLE, CallPhase.ERROR -> c.inkMuted
    }
    val pillText = when (ui.phase) {
        CallPhase.LIVE -> "Live · ${ui.clockText}"
        CallPhase.CONNECTING -> "Connecting"
        CallPhase.ERROR -> "Disconnected"
        CallPhase.IDLE -> "Ready"
    }
    val spoken = when (ui.phase) {
        CallPhase.LIVE -> "Live call with ${ui.coachName}. Duration ${ui.clockText}."
        CallPhase.CONNECTING -> "Connecting to ${ui.coachName}."
        CallPhase.ERROR -> "Call disconnected."
        CallPhase.IDLE -> "Ready to call ${ui.coachName}."
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = SpeakXShape.pill,
            color = when (ui.phase) {
                CallPhase.LIVE -> c.emeraldSoft
                CallPhase.CONNECTING -> c.goldSoft
                else -> c.inset
            },
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.ink
                )
            }
        }

        Text(
            text = ui.subline,
            style = MaterialTheme.typography.labelSmall,
            color = c.inkMuted
        )
    }
}

@Composable
fun LiveCallControlButton(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    size: Dp = 56.dp,
    stateText: String? = null,
    labelColor: Color = Color.Unspecified,
    testTagName: String? = null,
    icon: @Composable () -> Unit
) {
    val c = MaterialTheme.speakX
    val resolvedBg = if (containerColor != Color.Unspecified) containerColor else c.card
    val resolvedFg = if (contentColor != Color.Unspecified) contentColor else c.ink
    val resolvedBorder = if (borderColor != Color.Unspecified) borderColor else c.controlBorder
    val resolvedLabelColor = if (labelColor != Color.Unspecified) labelColor else c.inkMuted

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
                .semantics(mergeDescendants = true) {
                    this.contentDescription = contentDescription
                    if (stateText != null) stateDescription = stateText
                }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = onClick
                ),
            shape = CircleShape,
            color = if (enabled) resolvedBg else resolvedBg.copy(alpha = 0.55f),
            contentColor = resolvedFg,
            border = if (resolvedBorder == Color.Transparent) null else BorderStroke(1.dp, resolvedBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) resolvedLabelColor else resolvedLabelColor.copy(alpha = 0.6f)
        )
    }
}

/**
 * Full Screen 06 dock: Mute | Clay-Coral End Pill | Captions (+ optional keyboard toggle).
 */
@Composable
fun LiveCallDock(
    ui: LiveCallUi,
    onStart: () -> Unit,
    onToggleMute: () -> Unit,
    onEnd: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleCaptions: (() -> Unit)? = null,
    captionsVisible: Boolean = true,
    modifier: Modifier = Modifier,
    keyboardOpen: Boolean = false
) {
    val c = MaterialTheme.speakX
    if (ui.phase == CallPhase.IDLE || ui.phase == CallPhase.ERROR) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioButton(
                text = "Call ${ui.coachName} Live",
                onClick = onStart,
                containerColor = c.accentFill,
                contentColor = c.onAccent,
                icon = SpeakXIcons.Phone,
                modifier = Modifier.weight(1f),
                testTagName = "start_voice_session_button"
            )
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .clip(SpeakXShape.card)
                    .testTag("toggle_live_keyboard")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Type instead of speaking",
                        onClick = onToggleKeyboard
                    ),
                shape = SpeakXShape.card,
                color = c.card,
                border = BorderStroke(1.dp, c.controlBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = SpeakXIcons.Keyboard,
                        contentDescription = "Type to the coach",
                        tint = c.ink
                    )
                }
            }
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiveCallControlButton(
            label = ui.muteActionLabel,
            contentDescription = if (ui.isMuted) "Unmute microphone" else "Mute microphone",
            onClick = onToggleMute,
            enabled = ui.canMute,
            containerColor = if (ui.isMuted) c.goldFill else c.card,
            contentColor = if (ui.isMuted) c.onGold else c.ink,
            borderColor = if (ui.isMuted) c.goldFill else c.hairline,
            size = 54.dp,
            stateText = if (ui.isMuted) "Microphone muted" else "Microphone on",
            testTagName = "live_mute_button"
        ) {
            Icon(
                imageVector = if (ui.isMuted) SpeakXIcons.MicOff else SpeakXIcons.Mic,
                contentDescription = null,
                tint = if (ui.isMuted) c.onGold else c.ink,
                modifier = Modifier.size(23.dp)
            )
        }

        // Signature warm clay/coral wide pill End Call button matching Screen 06
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier
                    .size(width = 76.dp, height = 52.dp)
                    .clip(SpeakXShape.pill)
                    .testTag("end_live_call_button")
                    .semantics(mergeDescendants = true) {
                        contentDescription = ui.endActionLabel
                    }
                    .clickable(
                        enabled = ui.canEnd,
                        role = Role.Button,
                        onClickLabel = ui.endActionLabel,
                        onClick = onEnd
                    ),
                shape = SpeakXShape.pill,
                color = c.roseFill
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = SpeakXIcons.PhoneOff,
                        contentDescription = null,
                        tint = c.onRose,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = ui.endActionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = c.roseInk
            )
        }

        if (onToggleCaptions != null) {
            LiveCallControlButton(
                label = "Captions",
                contentDescription = if (captionsVisible) "Hide captions" else "Show captions",
                onClick = onToggleCaptions,
                containerColor = if (captionsVisible) c.card else c.inset,
                contentColor = if (captionsVisible) c.ink else c.inkMuted,
                borderColor = if (captionsVisible) c.controlBorder else c.hairline,
                size = 54.dp,
                stateText = if (captionsVisible) "Captions shown" else "Captions hidden",
                testTagName = "live_captions_button"
            ) {
                Icon(
                    imageVector = SpeakXIcons.Captions,
                    contentDescription = null,
                    tint = if (captionsVisible) c.ink else c.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            LiveCallControlButton(
                label = "Type",
                contentDescription = "Type to the coach",
                onClick = onToggleKeyboard,
                containerColor = if (keyboardOpen) c.accentFill else c.card,
                contentColor = if (keyboardOpen) c.onAccent else c.ink,
                borderColor = c.hairline,
                size = 54.dp,
                stateText = if (keyboardOpen) "Keyboard open" else "Keyboard closed",
                testTagName = "live_keyboard_button"
            ) {
                Icon(
                    imageVector = SpeakXIcons.Keyboard,
                    contentDescription = null,
                    tint = if (keyboardOpen) c.onAccent else c.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun EditorialLiveCallBar(
    ui: LiveCallUi,
    captionsVisible: Boolean,
    onToggleMute: () -> Unit,
    onPrimaryMicTap: () -> Unit,
    onToggleCaptionsOrKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Mute toggle circle
        LiveCallControlButton(
            label = if (ui.isMuted) "Unmute" else "Mute",
            contentDescription = if (ui.isMuted) "Unmute microphone" else "Mute microphone",
            onClick = onToggleMute,
            enabled = ui.canMute,
            containerColor = if (ui.isMuted) c.goldFill else c.card,
            contentColor = if (ui.isMuted) c.onGold else c.ink,
            borderColor = if (ui.isMuted) c.goldFill else c.hairline,
            size = 52.dp,
            stateText = if (ui.isMuted) "Microphone muted" else "Microphone on",
            testTagName = "live_mute_button"
        ) {
            Icon(
                imageVector = if (ui.isMuted) SpeakXIcons.MicOff else SpeakXIcons.Mic,
                contentDescription = null,
                tint = if (ui.isMuted) c.onGold else c.ink,
                modifier = Modifier.size(22.dp)
            )
        }

        // Center: 68dp Lavender active Mic circle matching Screen 09 with breathing pulse ring
        val reduced = prefersReducedMotion()
        val isLiveMic = ui.canMute && !ui.isMuted
        val infinite = rememberInfiniteTransition(label = "liveMicPulse")
        val micPulse by if (reduced || !isLiveMic) {
            remember { mutableFloatStateOf(0f) } as State<Float>
        } else {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "micPulseValue"
            )
        }
        Box(
            modifier = Modifier.size(88.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLiveMic) {
                Canvas(modifier = Modifier.size(88.dp)) {
                    drawCircle(
                        color = c.accentFill.copy(alpha = 0.28f * (1f - micPulse * 0.5f)),
                        radius = size.minDimension * (0.39f + 0.09f * micPulse),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .testTag("live_primary_mic_button")
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (ui.isMuted) "Microphone muted, tap to unmute" else "Microphone active, tap to toggle"
                        stateDescription = if (ui.isMuted) "Muted" else "Listening"
                    }
                    .clickable(
                        enabled = ui.canMute,
                        role = Role.Button,
                        onClickLabel = "Toggle microphone",
                        onClick = onPrimaryMicTap
                    ),
                shape = CircleShape,
                color = if (ui.isMuted) c.inset else c.accentFill,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (ui.isMuted) c.controlBorder else c.accentFill
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (ui.isMuted) SpeakXIcons.MicOff else SpeakXIcons.Mic,
                        contentDescription = null,
                        tint = if (ui.isMuted) c.inkMuted else c.onAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Right: Captions / Type toggle circle
        LiveCallControlButton(
            label = if (captionsVisible) "Captions" else "Keyboard",
            contentDescription = "Toggle captions and typing bar",
            onClick = onToggleCaptionsOrKeyboard,
            containerColor = if (captionsVisible) c.card else c.inset,
            contentColor = if (captionsVisible) c.ink else c.inkMuted,
            borderColor = if (captionsVisible) c.controlBorder else c.hairline,
            size = 52.dp,
            stateText = if (captionsVisible) "Captions shown" else "Captions hidden",
            testTagName = "live_captions_button"
        ) {
            Icon(
                imageVector = SpeakXIcons.Captions,
                contentDescription = null,
                tint = if (captionsVisible) c.ink else c.inkMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun LiveCallThinkingRow(modifier: Modifier = Modifier) {
    val c = MaterialTheme.speakX
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Coach is thinking…",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkMuted
        )
    }
}
