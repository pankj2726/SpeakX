package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UserProfile
import com.example.ui.components.AnimatedAudioWaveBars
import com.example.ui.components.CharonTutorPortraitArt
import com.example.ui.components.EditorialLiveCallBar
import com.example.ui.components.GeminiLiveOrb
import com.example.ui.components.LiveCallStatusStrip
import com.example.ui.components.LiveCallThinkingRow
import com.example.ui.components.OrbVisualMode
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioTextField
import com.example.ui.components.tutorBoardName
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalReducedMotionOverride
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SpeakXTheme
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveConnectionState

/**
 * Screen 09: Distraction-Free Active Live Tutor Session in immersive Obsidian Studio palette.
 */
@Composable
internal fun ActiveLiveTutorSessionScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val livePresentationMode by viewModel.livePresentationMode.collectAsStateWithLifecycle()
    val liveState by viewModel.voiceController.liveState.collectAsStateWithLifecycle()
    val connectedVoiceName by viewModel.voiceController.connectedVoiceName.collectAsStateWithLifecycle()
    val isLiveMuted by viewModel.voiceController.isLiveMuted.collectAsStateWithLifecycle()
    val isAiSpeaking by viewModel.voiceController.isAiSpeaking.collectAsStateWithLifecycle()
    val isUserSpeaking by viewModel.voiceController.isUserSpeaking.collectAsStateWithLifecycle()
    val liveInputCaption by viewModel.voiceController.liveInputCaption.collectAsStateWithLifecycle()
    val liveOutputCaption by viewModel.voiceController.liveOutputCaption.collectAsStateWithLifecycle()

    var showCaptions by rememberSaveable { mutableStateOf(true) }
    var showKeyboardBar by rememberSaveable { mutableStateOf(false) }
    var typedInput by rememberSaveable { mutableStateOf("") }

    val isLiveConnected = liveState is LiveConnectionState.Connected
    val isConnecting = liveState is LiveConnectionState.Connecting
    val displayedCoachName = if (isLiveConnected && !connectedVoiceName.isNullOrBlank()) {
        tutorBoardName(activeVoice.id, connectedVoiceName!!)
    } else {
        activeVoice.name
    }

    val endSessionAction = {
        if (voiceState.turns.isNotEmpty()) {
            viewModel.finishVoiceSessionAndGenerateReport()
        } else {
            viewModel.endLiveCallOnly()
        }
    }

    BackHandler {
        if (showKeyboardBar) {
            showKeyboardBar = false
        } else {
            endSessionAction()
        }
    }

    val callUi = LiveCallPresenter.present(
        coachName = displayedCoachName,
        scenarioTitle = voiceState.activeScenario.title,
        explanationLanguage = profile.explanationLangEnum().nativeLabel,
        elapsedSeconds = voiceState.elapsedSeconds,
        isConnected = isLiveConnected,
        isConnecting = isConnecting,
        isMuted = isLiveMuted,
        isAiSpeaking = isAiSpeaking,
        isUserSpeaking = isUserSpeaking,
        hasTurns = voiceState.turns.isNotEmpty(),
        isGeneratingReport = voiceState.isGeneratingReport,
        transportError = (liveState as? LiveConnectionState.Error)?.message,
        actionError = voiceState.error
    )

    val orbMode = when (callUi.orbMode) {
        CallOrbMode.CONNECTING -> OrbVisualMode.CONNECTING
        CallOrbMode.MUTED -> OrbVisualMode.MUTED
        CallOrbMode.AI_SPEAKING -> OrbVisualMode.AI_SPEAKING
        CallOrbMode.USER_SPEAKING -> OrbVisualMode.USER_SPEAKING
        CallOrbMode.LISTENING -> OrbVisualMode.LISTENING
        CallOrbMode.IDLE -> OrbVisualMode.IDLE
    }

    val firstName = profile.displayName.substringBefore(" ").ifBlank { "there" }
    val activeSubtitle = when {
        isAiSpeaking && liveOutputCaption.isNotBlank() -> liveOutputCaption
        isUserSpeaking && liveInputCaption.isNotBlank() -> "\"$liveInputCaption\""
        liveOutputCaption.isNotBlank() -> liveOutputCaption
        isConnecting -> "Connecting with $displayedCoachName..."
        else -> "I'm ready, $firstName. Shall we start with a quick introduction?"
    }

    val parentReducedMotion = LocalReducedMotionOverride.current || profile.reducedMotion

    // Immersive Obsidian Plum dark focus wrap preserving user's reduced-motion preference
    SpeakXTheme(
        themeMode = AppThemeMode.DARK,
        immersive = true,
        reducedMotion = parentReducedMotion
    ) {
        val dc = MaterialTheme.speakX
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(dc.canvas)
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp)
        ) {
            val portraitSize = if (maxHeight < 640.dp) 154.dp else 196.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        LiveCallStatusStrip(ui = callUi)
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = endSessionAction,
                        modifier = Modifier.testTag("end_live_call_button")
                    ) {
                        Icon(
                            imageVector = SpeakXIcons.Close,
                            contentDescription = callUi.endActionLabel,
                            tint = dc.ink
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (livePresentationMode == "tutor") {
                        GeminiLiveOrb(mode = orbMode, sizeDp = portraitSize)
                    } else {
                        CharonTutorPortraitArt(
                            sizeDp = portraitSize,
                            isSpeaking = isAiSpeaking,
                            isListening = isLiveConnected && !isLiveMuted,
                            tutorVoiceId = activeVoice.id
                        )
                    }

                    Text(
                        text = "Let's practice\nreal conversations.",
                        style = MaterialTheme.typography.displayMedium,
                        color = dc.ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Live with $displayedCoachName · Gemini Live · ${voiceState.activeScenario.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = dc.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )

                    if (showCaptions) {
                        Surface(
                            shape = SpeakXShape.card,
                            color = dc.card,
                            border = BorderStroke(1.dp, dc.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AnimatedAudioWaveBars(
                                    barColor = dc.accentInk,
                                    widthDp = 24.dp,
                                    heightDp = 18.dp,
                                    active = isAiSpeaking || (isUserSpeaking && !isLiveMuted)
                                )
                                Text(
                                    text = activeSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = dc.ink,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                        }
                    }

                    if (voiceState.isThinking) {
                        LiveCallThinkingRow()
                    }

                    AnimatedVisibility(visible = showKeyboardBar) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioTextField(
                                value = typedInput,
                                onValueChange = { typedInput = it },
                                placeholder = "Send text into live call with $displayedCoachName...",
                                singleLine = true,
                                imeAction = ImeAction.Send,
                                onImeAction = {
                                    if (typedInput.isNotBlank()) {
                                        viewModel.sendVoiceUtterance(typedInput)
                                        typedInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_text_fallback_input")
                            )
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(SpeakXShape.chip)
                                    .clickable(enabled = typedInput.isNotBlank()) {
                                        viewModel.sendVoiceUtterance(typedInput)
                                        typedInput = ""
                                    }
                                    .testTag("voice_text_send_button"),
                                shape = SpeakXShape.chip,
                                color = if (typedInput.isNotBlank()) dc.accentFill else dc.inset
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = SpeakXIcons.Send,
                                        contentDescription = "Send",
                                        tint = if (typedInput.isNotBlank()) dc.onAccent else dc.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                EditorialLiveCallBar(
                    ui = callUi,
                    captionsVisible = showCaptions,
                    onEndCall = endSessionAction,
                    onPrimaryMicTap = { viewModel.voiceController.toggleLiveMute() },
                    onToggleCaptionsOrKeyboard = {
                        showCaptions = !showCaptions
                    }
                )
            }
        }
    }
}
