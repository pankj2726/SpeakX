package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.model.SpeakXAiModelCatalog
import com.example.model.TutorRoster
import com.example.model.UserProfile
import com.example.model.resolveGeminiAiModel
import com.example.ui.components.EditorialReveal
import com.example.ui.components.GeminiVoicePortraitCardArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveConnectionState

@Composable
fun SpeakScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val liveState by viewModel.voiceController.liveState.collectAsStateWithLifecycle()
    val isLiveSessionActive =
        liveState is LiveConnectionState.Connected || liveState is LiveConnectionState.Connecting

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Live Mode, 1 = AI Chat, 2 = Reports

    if (isLiveSessionActive) {
        ActiveLiveTutorSessionScreen(
            profile = profile,
            viewModel = viewModel
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioSegmentedBar(
            options = listOf("Live Mode", "AI Chat", "Reports"),
            selectedIndex = selectedSubTab,
            onSelect = { selectedSubTab = it },
            testTagPrefix = "speak_tab"
        )

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(140))) },
            label = "speakSubTabTransition"
        ) { subTab ->
            when (subTab) {
                0 -> LiveModeLobbyPane(profile = profile, viewModel = viewModel)
                1 -> AiChatConversationPane(profile = profile, viewModel = viewModel)
                else -> ReportsHistoryPane(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveModeLobbyPane(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val livePresentationMode by viewModel.livePresentationMode.collectAsStateWithLifecycle()
    val liveState by viewModel.voiceController.liveState.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceController.voiceError.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeakingClip by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var showVoicePicker by rememberSaveable { mutableStateOf(false) }
    var showKeyboardBar by rememberSaveable { mutableStateOf(false) }
    var typedInput by rememberSaveable { mutableStateOf("") }

    val activeModel = resolveGeminiAiModel(profile.preferredAiModel)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startGeminiLiveSession(voiceState.activeScenario)
        }
    }

    val flagshipVoices = TutorRoster.tutors
    val reducedMotion = prefersReducedMotion()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            EditorialReveal(delayMillis = 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Choose your\nAI Tutor",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${activeVoice.name} selected · ${activeVoice.gender} · ${activeVoice.toneTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            EditorialReveal(delayMillis = 70) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    flagshipVoices.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { voice ->
                                val isSelected = activeVoice.id == voice.id
                                val previewTag = "preview_${voice.id}"
                                val isLoadingThis = activeAudioTag == previewTag && isSynthesizing
                                val isPlayingThis = activeAudioTag == previewTag && isSpeakingClip

                                val cardBg by animateColorAsState(
                                    targetValue = if (isSelected) c.accentSoft else c.card,
                                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                    label = "tutorCardBg"
                                )
                                val cardBorder by animateColorAsState(
                                    targetValue = if (isSelected) c.accentInk else c.hairline,
                                    animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                    label = "tutorCardBorder"
                                )
                                val cardScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0.975f,
                                    animationSpec = if (reducedMotion) snap() else spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "tutorCardScale"
                                )

                                StudioCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = cardScale
                                            scaleY = cardScale
                                        }
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = isSelected
                                            stateDescription = if (isSelected) "Selected tutor voice" else "Not selected"
                                        }
                                        .testTag("live_voice_option_${voice.id}"),
                                    containerColor = cardBg,
                                    borderColor = cardBorder,
                                    borderWidth = if (isSelected) 1.5.dp else 1.dp,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { viewModel.switchGeminiVoice(voice.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.BottomEnd) {
                                            GeminiVoicePortraitCardArt(
                                                voiceId = voice.id,
                                                isFemale = voice.gender.equals("Female", ignoreCase = true),
                                                sizeDp = 104.dp
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        role = Role.Button,
                                                        onClickLabel = "Preview ${voice.name} voice"
                                                    ) {
                                                        if (isPlayingThis || isLoadingThis) {
                                                            viewModel.voiceController.stopSpeaking()
                                                        } else {
                                                            viewModel.previewVoiceOption(voice.id)
                                                        }
                                                    }
                                                    .testTag("preview_voice_${voice.id}"),
                                                shape = CircleShape,
                                                color = if (isPlayingThis) c.accentFill else c.card,
                                                border = BorderStroke(1.dp, c.controlBorder)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isLoadingThis) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(14.dp),
                                                            strokeWidth = 2.dp,
                                                            color = c.accentInk
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = if (isPlayingThis) SpeakXIcons.Stop else SpeakXIcons.Play,
                                                            contentDescription = "Preview ${voice.name}",
                                                            tint = if (isPlayingThis) c.onAccent else c.ink,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = voice.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = c.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${voice.gender} · ${voice.toneTag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) c.accentInk else c.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            EditorialReveal(delayMillis = 150) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioButton(
                        text = "Start Talking with ${activeVoice.name}",
                        onClick = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                viewModel.startGeminiLiveSession(voiceState.activeScenario)
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "start_voice_session_button"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(SpeakXShape.pill)
                            .clickable(role = Role.Button) { showVoicePicker = !showVoicePicker }
                            .testTag("live_voice_picker_button"),
                        shape = SpeakXShape.pill,
                        color = c.card,
                        border = BorderStroke(1.dp, c.controlBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = SpeakXIcons.Sliders,
                                    contentDescription = null,
                                    tint = c.accentInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${voiceState.activeScenario.title} · ${voiceState.plannedMinutes}m · Options",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (showVoicePicker) SpeakXIcons.ExpandLess else SpeakXIcons.ExpandMore,
                                contentDescription = "Toggle voice and scenario settings",
                                tint = c.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showKeyboardBar = !showKeyboardBar },
                        modifier = Modifier.testTag("toggle_live_keyboard")
                    ) {
                        Icon(
                            imageVector = SpeakXIcons.Keyboard,
                            contentDescription = "Type message instead",
                            tint = if (showKeyboardBar) c.accentInk else c.inkMuted
                        )
                    }
                }
            }
            }
        }

        item {
            AnimatedVisibility(visible = showVoicePicker) {
                StudioCard(borderColor = c.accentInk.copy(alpha = 0.3f), contentPadding = PaddingValues(14.dp)) {
                    Text("Conversation Scenario", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurriculumCatalog.voiceScenarios, contentType = { "scenario" }) { scenario ->
                            val selected = voiceState.activeScenario.id == scenario.id
                            StudioChip(
                                label = "${scenario.badge} · ${scenario.title}",
                                selected = selected,
                                onClick = { viewModel.selectVoiceScenario(scenario) },
                                testTagName = "scenario_${scenario.id}"
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Session Length & Display", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 20, 30).forEach { mins ->
                            StudioChip(
                                label = "${mins}m",
                                selected = voiceState.plannedMinutes == mins,
                                onClick = { viewModel.setVoiceSessionPlannedMinutes(mins) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isCallMode = livePresentationMode != "tutor"
                        StudioChip(
                            label = "Portrait Call",
                            selected = isCallMode,
                            onClick = { viewModel.setLivePresentationMode("call") },
                            modifier = Modifier.weight(1f)
                        )
                        StudioChip(
                            label = "Reactive Orb",
                            selected = !isCallMode,
                            onClick = { viewModel.setLivePresentationMode("tutor") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Gemini Text Coach Model", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeakXAiModelCatalog.forEach { model ->
                            StudioChip(
                                label = model.shortLabel,
                                selected = activeModel.id == model.id,
                                onClick = { viewModel.switchAiModel(model.id) }
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = showKeyboardBar) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = "Type to chat with ${activeVoice.name}...",
                        singleLine = true,
                        imeAction = ImeAction.Send,
                        onImeAction = {
                            if (typedInput.isNotBlank() && !voiceState.isThinking) {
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
                            .clickable(enabled = typedInput.isNotBlank() && !voiceState.isThinking) {
                                viewModel.sendVoiceUtterance(typedInput)
                                typedInput = ""
                            }
                            .testTag("voice_text_send_button"),
                        shape = SpeakXShape.chip,
                        color = if (typedInput.isNotBlank()) c.primaryActionBg else c.inset
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = SpeakXIcons.Send,
                                contentDescription = "Send",
                                tint = if (typedInput.isNotBlank()) c.primaryActionFg else c.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (liveState is LiveConnectionState.Error) {
            item {
                StudioErrorBanner(
                    message = (liveState as LiveConnectionState.Error).message,
                    onRetry = { viewModel.startGeminiLiveSession(voiceState.activeScenario) }
                )
            }
        }
        if (voiceState.error != null) {
            item { StudioErrorBanner(message = voiceState.error!!) }
        }
        if (voiceError != null && liveState !is LiveConnectionState.Error) {
            item {
                StudioErrorBanner(
                    message = voiceError!!,
                    onRetry = { viewModel.voiceController.clearError() }
                )
            }
        }

        val report = voiceState.latestReport
        if (report != null) {
            item {
                FeedbackReportCard(
                    report = report,
                    onDismiss = { viewModel.dismissLatestReport() }
                )
            }
        }

        if (voiceState.turns.isNotEmpty()) {
            item {
                if (voiceState.latestReport == null) {
                    StudioButton(
                        text = if (voiceState.isGeneratingReport) "Analyzing your session..." else "Generate Detailed Feedback Report",
                        onClick = { viewModel.finishVoiceSessionAndGenerateReport() },
                        loading = voiceState.isGeneratingReport,
                        containerColor = c.emeraldFill,
                        contentColor = c.onEmerald,
                        testTagName = "end_session_report_button"
                    )
                }
            }

            items(voiceState.turns, key = { it.id }, contentType = { "turn" }) { turn ->
                val isUser = turn.speaker == "USER"
                val isPlayingThis = activeAudioTag == turn.id && (isSynthesizing || isSpeakingClip)
                StudioCard(
                    containerColor = if (isUser) c.accentSoft else c.card,
                    borderColor = if (isUser) c.accentInk.copy(alpha = 0.35f) else c.hairline,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = if (isUser) "You" else "${activeVoice.name} · Gemini",
                            backgroundColor = if (isUser) c.accentFill else c.inset,
                            contentColor = if (isUser) c.onAccent else c.accentInk
                        )
                        if (!isUser && turn.text.isNotBlank()) {
                            IconButton(onClick = { viewModel.speakWithProfile(turn.text, audioTag = turn.id) }) {
                                if (isPlayingThis && isSynthesizing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accentInk)
                                } else {
                                    Icon(
                                        imageVector = if (isPlayingThis) SpeakXIcons.Stop else SpeakXIcons.VolumeUp,
                                        contentDescription = "Play in Gemini HD Voice",
                                        tint = c.accentInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (turn.text.isBlank() && turn.isStreaming) "Thinking..." else turn.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.ink
                    )
                    if (turn.coachTip.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = SpeakXShape.chip,
                            color = c.emeraldSoft,
                            border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "Coach Tip: ${turn.coachTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.emeraldInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
