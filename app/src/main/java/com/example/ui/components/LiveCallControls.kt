package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.screens.CallPhase
import com.example.ui.screens.LiveCallUi
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianControlBorder
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber

/**
 * Main live-call status strip: connection pill, coach identity and elapsed clock.
 *
 * Accessibility contract:
 *  * The whole strip is a single semantic node (`clearAndSetSemantics`) so a screen reader
 *    announces "Connected to Kore. Call duration 01:42" instead of reading a decorative
 *    coloured dot, the label and the clock as three unrelated fragments.
 *  * It is a `POLITE` live region, so phase transitions (idle → connecting → live) are
 *    announced without stealing focus from whatever the learner is doing.
 */
@Composable
fun LiveCallStatusStrip(
    ui: LiveCallUi,
    modifier: Modifier = Modifier
) {
    val dotColor = when (ui.phase) {
        CallPhase.LIVE -> com.example.ui.theme.AuroraEmerald
        CallPhase.CONNECTING -> WarmAmber
        CallPhase.IDLE, CallPhase.ERROR -> ObsidianMuted
    }
    val pillText = when (ui.phase) {
        CallPhase.LIVE -> "LIVE · ${ui.clockText}"
        CallPhase.CONNECTING -> "CONNECTING"
        CallPhase.ERROR -> "DISCONNECTED"
        CallPhase.IDLE -> "READY"
    }
    val spoken = buildString {
        append(
            when (ui.phase) {
                CallPhase.LIVE -> "Live call with ${ui.coachName}. Duration ${ui.clockText}."
                CallPhase.CONNECTING -> "Connecting to ${ui.coachName}."
                CallPhase.ERROR -> "Call disconnected."
                CallPhase.IDLE -> "Ready to call ${ui.coachName}."
            }
        )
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
            shape = RoundedCornerShape(999.dp),
            color = when (ui.phase) {
                CallPhase.LIVE -> com.example.ui.theme.EmeraldMastery.copy(alpha = 0.22f)
                CallPhase.CONNECTING -> WarmAmber.copy(alpha = 0.22f)
                else -> ObsidianCard
            }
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
                    color = ObsidianInk
                )
            }
        }

        Text(
            text = ui.subline,
            style = MaterialTheme.typography.labelSmall,
            color = ObsidianMuted
        )
    }
}

/**
 * Round call control with a guaranteed 48dp (here 56dp) touch target and a real button role.
 *
 * The previous implementation drew a `Surface(...).clickable{}` with no `Role.Button`, no
 * `stateDescription` and a 28dp `IconButton` for "close picker". TalkBack announced the
 * dropdown as plain text, and users could not tell whether the mic was on or off. This
 * component exposes `role = Role.Button`, a merged description, an explicit
 * `stateDescription`, and disables itself semantically when the underlying transport is not
 * live — so a muted-mic tap can no longer silently do nothing.
 */
@Composable
fun LiveCallControlButton(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    enabled: Boolean = true,
    containerColor: androidx.compose.ui.graphics.Color = ObsidianCard,
    contentColor: androidx.compose.ui.graphics.Color = ObsidianInk,
    borderColor: androidx.compose.ui.graphics.Color = ObsidianControlBorder,
    size: Dp = 56.dp,
    stateText: String? = null,
    labelColor: androidx.compose.ui.graphics.Color = ObsidianMuted,
    testTagName: String? = null
) {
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
            color = if (enabled) containerColor else containerColor.copy(alpha = 0.55f),
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) labelColor else labelColor.copy(alpha = 0.6f)
        )
    }
}

/**
 * Full control dock: start / mute / end / type, driven entirely by [LiveCallUi].
 *
 * Keeping the layout in one component means the "idle" and "live" branches share hit-target
 * sizing and semantics, which previously diverged (the idle keyboard pill was 50dp while the
 * live one was 56dp, and only one of them exposed a description).
 */
@Composable
fun LiveCallDock(
    ui: LiveCallUi,
    onStart: () -> Unit,
    onToggleMute: () -> Unit,
    onEnd: () -> Unit,
    onToggleKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    keyboardOpen: Boolean = false
) {
    if (ui.phase == CallPhase.IDLE || ui.phase == CallPhase.ERROR) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioButton(
                text = "Call ${ui.coachName} Live",
                onClick = onStart,
                containerColor = com.example.ui.theme.RoyalIndigoFill,
                contentColor = StudioWhite,
                icon = Icons.Default.Call,
                modifier = Modifier.weight(1f),
                testTagName = "start_voice_session_button"
            )
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("toggle_live_keyboard")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Type instead of speaking",
                        onClick = onToggleKeyboard
                    ),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Type to the coach",
                        tint = ObsidianInk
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
            contentDescription = if (ui.isMuted) {
                "Unmute microphone"
            } else {
                "Mute microphone"
            },
            onClick = onToggleMute,
            enabled = ui.canMute,
            containerColor = if (ui.isMuted) WarmAmber else ObsidianCard,
            contentColor = if (ui.isMuted) ObsidianBg else ObsidianInk,
            borderColor = if (ui.isMuted) WarmAmber else ObsidianBorder,
            stateText = if (ui.isMuted) "Microphone muted" else "Microphone on",
            testTagName = "live_mute_button"
        ) {
            Icon(
                imageVector = if (ui.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = null, // merged into the parent's description
                tint = if (ui.isMuted) ObsidianBg else ObsidianInk,
                modifier = Modifier.size(24.dp)
            )
        }

        LiveCallControlButton(
            label = ui.endActionLabel,
            contentDescription = ui.endActionLabel,
            onClick = onEnd,
            enabled = ui.canEnd,
            containerColor = RoseSignal,
            contentColor = StudioWhite,
            borderColor = RoseSignal,
            size = 64.dp,
            labelColor = RoseSignal,
            testTagName = "end_live_call_button"
        ) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = null,
                tint = StudioWhite,
                modifier = Modifier.size(28.dp)
            )
        }

        LiveCallControlButton(
            label = "Type",
            contentDescription = "Type to the coach",
            onClick = onToggleKeyboard,
            containerColor = if (keyboardOpen) com.example.ui.theme.RoyalIndigoFill else ObsidianCard,
            contentColor = ObsidianInk,
            stateText = if (keyboardOpen) "Keyboard open" else "Keyboard closed",
            testTagName = "live_keyboard_button"
        ) {
            Icon(
                imageVector = Icons.Default.Keyboard,
                contentDescription = null,
                tint = ObsidianInk,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Inline spinner + text placeholder used while the coach is generating a reply.
 */
@Composable
fun LiveCallThinkingRow(modifier: Modifier = Modifier) {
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
            color = ObsidianMuted
        )
    }
}
