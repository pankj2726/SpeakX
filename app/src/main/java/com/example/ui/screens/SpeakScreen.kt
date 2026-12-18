package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.model.FeedbackReport
import com.example.model.SpeakXAiModelCatalog
import com.example.model.SpeakXVoiceCatalog
import com.example.model.UserProfile
import com.example.model.resolveGeminiAiModel
import com.example.ui.components.AnimatedAudioWaveBars
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.CharonTutorPortraitArt
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.GeminiLiveOrb
import com.example.ui.components.LiveCallDock
import com.example.ui.components.LiveCallStatusStrip
import com.example.ui.components.LiveCallThinkingRow
import com.example.ui.components.OrbVisualMode
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Screen 03 Editorial Tutor Identity Block + Voice & Model Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeVoice.name,
                        style = MaterialTheme.typography.displayMedium,
                        color = c.ink
                    )
                    Text(
                        text = "AI English Tutor",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.inkMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(SpeakXShape.pill)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Tutor voice ${activeVoice.name} and model ${activeModel.shortLabel}. Tap to customize."
                            }
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Change tutor voice or AI model"
                            ) { showVoicePicker = !showVoicePicker }
                            .testTag("live_voice_picker_button"),
                        shape = SpeakXShape.pill,
                        color = c.card,
                        border = BorderStroke(1.dp, c.controlBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = c.accentInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${activeVoice.name} · ${activeModel.shortLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                CharonTutorPortraitArt(sizeDp = 126.dp)
            }
        }

        // Expandable Voice + Gemini AI Model Picker
        item {
            AnimatedVisibility(visible = showVoicePicker) {
                StudioCard(borderColor = c.accentInk.copy(alpha = 0.35f), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Gemini Voices & AI Model",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.ink
                        )
                        IconButton(
                            onClick = { showVoicePicker = false },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_voice_picker")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Voice Picker", tint = c.inkMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    Text("AI Coach Model", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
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

                    Spacer(Modifier.height(12.dp))
                    Text("Official Gemini Voices", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SpeakXVoiceCatalog, key = { it.id }, contentType = { "voice" }) { voice ->
                            val isSelected = activeVoice.id == voice.id
                            val previewTag = "preview_${voice.id}"
                            val isLoadingThis = activeAudioTag == previewTag && isSynthesizing
                            val isPlayingThis = activeAudioTag == previewTag && isSpeakingClip
                            Surface(
                                modifier = Modifier
                                    .width(172.dp)
                                    .clip(SpeakXShape.card)
                                    .semantics {
                                        role = Role.RadioButton
                                        this.selected = isSelected
                                        stateDescription = if (isSelected) "Selected coach voice" else "Not selected"
                                    }
                                    .clickable(
                                        role = Role.RadioButton,
                                        onClickLabel = "Use ${voice.name} as coach voice"
                                    ) {
                                        viewModel.switchGeminiVoice(voice.id)
                                        showVoicePicker = false
                                    }
                                    .testTag("live_voice_option_${voice.id}"),
                                shape = SpeakXShape.card,
                                color = if (isSelected) c.accentSoft else c.inset,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) c.accentInk else c.hairline
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                voice.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = c.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${voice.gender} · ${voice.toneTag}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.accentInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable(
                                                    onClickLabel = "Preview ${voice.name} voice"
                                                ) { viewModel.previewVoiceOption(voice.id) },
                                            shape = CircleShape,
                                            color = c.card,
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
                                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = "Preview ${voice.name}",
                                                        tint = c.accentInk,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        voice.roleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.inkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Screen 03: Choose a mode (Voice Call vs Animated Tutor)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose a mode", style = MaterialTheme.typography.titleMedium, color = c.ink)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isCallMode = livePresentationMode != "tutor"
                    StudioCard(
                        modifier = Modifier.weight(1f),
                        containerColor = if (isCallMode) c.accentSoft else c.card,
                        borderColor = if (isCallMode) c.accentInk else c.hairline,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { viewModel.setLivePresentationMode("call") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = if (isCallMode) c.accentInk else c.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Voice Call", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("Real-time practice", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    }

                    StudioCard(
                        modifier = Modifier.weight(1f),
                        containerColor = if (!isCallMode) c.accentSoft else c.card,
                        borderColor = if (!isCallMode) c.accentInk else c.hairline,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { viewModel.setLivePresentationMode("tutor") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = if (!isCallMode) c.accentInk else c.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Animated Tutor", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("With reactive orb", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    }
                }
            }
        }

        // Scenario Picker + Session Duration Pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
        }

        // Screen 03 Acoustic Waveform & Circular Mic Start Console
        item {
            StudioCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AnimatedAudioWaveBars(barColor = c.accentInk.copy(alpha = 0.65f), widthDp = 44.dp, heightDp = 24.dp)

                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .testTag("start_voice_session_button")
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Tap to start speaking",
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
                                    }
                                ),
                            shape = CircleShape,
                            color = c.accentFill,
                            border = BorderStroke(1.dp, c.controlBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Tap to start speaking",
                                    tint = c.onAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        AnimatedAudioWaveBars(barColor = c.accentInk.copy(alpha = 0.65f), widthDp = 44.dp, heightDp = 24.dp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tap to start speaking",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.ink
                        )
                        IconButton(
                            onClick = { showKeyboardBar = !showKeyboardBar },
                            modifier = Modifier.testTag("toggle_live_keyboard")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Type message instead",
                                tint = c.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                                placeholder = "Type to chat with ${activeVoice.name}...",
                                singleLine = true,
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
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = if (typedInput.isNotBlank()) c.primaryActionFg else c.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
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
                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.VolumeUp,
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

/**
 * Screen 06: Distraction-Free Active Live Tutor Session.
 */
@Composable
private fun ActiveLiveTutorSessionScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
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
        connectedVoiceName!!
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

    BackHandler(onBack = endSessionAction)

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        val portraitSize = if (maxHeight < 620.dp) 136.dp else 176.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = endSessionAction) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "End and return",
                            tint = c.ink
                        )
                    }
                    Text(
                        text = "SpeakX",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.ink
                    )
                    IconButton(onClick = { showKeyboardBar = !showKeyboardBar }) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Toggle text input",
                            tint = if (showKeyboardBar) c.accentInk else c.inkMuted
                        )
                    }
                }
                LiveCallStatusStrip(ui = callUi)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (livePresentationMode == "tutor") {
                    GeminiLiveOrb(mode = orbMode, sizeDp = portraitSize)
                } else {
                    CharonTutorPortraitArt(
                        sizeDp = portraitSize,
                        isSpeaking = isAiSpeaking,
                        isListening = isLiveConnected && !isLiveMuted
                    )
                }

                Text(
                    text = "Live with $displayedCoachName",
                    style = MaterialTheme.typography.displaySmall,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${voiceState.activeScenario.title} · ${profile.explanationLangEnum().nativeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )

                if (showCaptions) {
                    Surface(
                        shape = SpeakXShape.card,
                        color = c.card,
                        border = BorderStroke(1.dp, c.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedAudioWaveBars(
                                barColor = c.accentInk,
                                widthDp = 24.dp,
                                heightDp = 18.dp
                            )
                            Text(
                                text = activeSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.ink,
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
                            color = if (typedInput.isNotBlank()) c.accentFill else c.inset
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = if (typedInput.isNotBlank()) c.onAccent else c.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            LiveCallDock(
                ui = callUi,
                onStart = { viewModel.startGeminiLiveSession(voiceState.activeScenario) },
                onToggleMute = { viewModel.voiceController.toggleLiveMute() },
                onEnd = endSessionAction,
                onToggleKeyboard = { showKeyboardBar = !showKeyboardBar },
                onToggleCaptions = { showCaptions = !showCaptions },
                captionsVisible = showCaptions,
                keyboardOpen = showKeyboardBar
            )
        }
    }
}

/**
 * Screen 07: Clean 1-on-1 AI Chat Conversation Hub backed by AiCoachState.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatConversationPane(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val coachState by viewModel.aiCoachState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    var messageInput by rememberSaveable { mutableStateOf("") }
    val activeModel = resolveGeminiAiModel(profile.preferredAiModel)
    val firstName = profile.displayName.substringBefore(" ").ifBlank { "Learner" }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                messageInput = if (messageInput.isBlank()) heard else "$messageInput $heard"
            }
        }
    }

    val starterPrompts = remember {
        listOf(
            "Difference between 'since' and 'for'?",
            "Polite way to say no to my manager?",
            "Improve: I didn't knew about this meeting"
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tutor header strip
        StudioCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CharonTutorPortraitArt(sizeDp = 42.dp)
                    Column {
                        Text(activeVoice.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("${activeModel.shortLabel} · Online", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                    }
                }
                if (coachState.doubtMessages.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.clearDoubtChat() },
                        modifier = Modifier.testTag("doubt_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = c.inkMuted
                        )
                    }
                }
            }
        }

        // Scrollable 1-on-1 message stream
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            if (coachState.doubtMessages.isEmpty()) {
                item {
                    Surface(
                        shape = SpeakXShape.card,
                        color = c.accentSoft,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(
                            text = "Hello $firstName! I'm ${activeVoice.name}. Ask any grammar doubt, phrasing question, or type a sentence to polish.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        starterPrompts.forEachIndexed { idx, prompt ->
                            StudioChip(
                                label = prompt,
                                selected = false,
                                onClick = {
                                    if (!coachState.isDoubtStreaming) viewModel.askEnglishDoubt(prompt)
                                },
                                testTagName = "doubt_starter_$idx"
                            )
                        }
                    }
                }
            } else {
                items(coachState.doubtMessages, key = { it.id }, contentType = { "chat" }) { msg ->
                    val exTag = "chat_audio_${msg.id}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(0.88f),
                            shape = SpeakXShape.card,
                            color = if (msg.isUser) c.card else c.accentSoft,
                            border = BorderStroke(1.dp, if (msg.isUser) c.controlBorder else c.accentInk.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (msg.isStreaming && msg.text.isBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnthropicSparkMark(sizeDp = 16.dp, tint = c.accentInk, animate = true)
                                        Text("Thinking...", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.ink
                                    )
                                }
                                if (!msg.isUser && msg.speakableExample.isNotBlank() && !msg.isStreaming) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = SpeakXShape.chip,
                                        color = c.card,
                                        border = BorderStroke(1.dp, c.hairline)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "\"${msg.speakableExample}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            AudioPlayPill(
                                                label = "",
                                                isLoading = activeAudioTag == exTag && isSynthesizing,
                                                isPlaying = activeAudioTag == exTag && isSpeaking,
                                                onClick = {
                                                    if (activeAudioTag == exTag && (isSpeaking || isSynthesizing)) {
                                                        viewModel.voiceController.stopSpeaking()
                                                    } else {
                                                        viewModel.speakWithProfile(msg.speakableExample, audioTag = exTag)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (coachState.doubtError != null) {
                item {
                    StudioErrorBanner(
                        message = coachState.doubtError!!,
                        onRetry = {
                            val last = coachState.doubtMessages.lastOrNull { it.isUser }?.text
                            if (!last.isNullOrBlank()) viewModel.askEnglishDoubt(last)
                        }
                    )
                }
            }
        }

        // Screen 07 Pill Composer
        Surface(
            shape = SpeakXShape.pill,
            color = c.card,
            border = BorderStroke(1.dp, c.controlBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isListening) {
                            viewModel.voiceController.stopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.voiceController.startListening("en-IN") { heard ->
                                    messageInput = if (messageInput.isBlank()) heard else "$messageInput $heard"
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Speak message",
                        tint = if (isListening) c.roseInk else c.accentInk
                    )
                }

                StudioTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    placeholder = "Ask ${activeVoice.name} anything...",
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("doubt_input_field")
                )

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = messageInput.isNotBlank() && !coachState.isDoubtStreaming) {
                            val clean = messageInput.trim()
                            if (clean.isNotBlank()) {
                                messageInput = ""
                                viewModel.askEnglishDoubt(clean)
                            }
                        }
                        .testTag("doubt_send_button"),
                    shape = CircleShape,
                    color = if (messageInput.isNotBlank()) c.accentFill else c.inset
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send question",
                            tint = if (messageInput.isNotBlank()) c.onAccent else c.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsHistoryPane(viewModel: SpeakXViewModel) {
    val c = MaterialTheme.speakX
    val feedbackState by viewModel.feedbackState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Coaching Reports",
                subtitle = "Fluency, Grammar, Intelligibility & Top 3 Priority Fixes"
            )
        }

        when (val fb = feedbackState) {
            is DataState.Error -> item { StudioErrorBanner(message = fb.message) }
            is DataState.Loading -> item {
                StudioCard {
                    WarmParchmentShimmer(lineFractions = listOf(0.5f, 0.92f, 0.76f))
                }
            }
            is DataState.Success -> {
                if (fb.data.isEmpty()) {
                    item {
                        EditorialEmptyStateCard(
                            badge = "Voice insights",
                            title = "No coaching reports yet",
                            subtitle = "Complete a Gemini Live call and tap End to see your Fluency, Grammar, Intelligibility, and Priority Fixes here."
                        )
                    }
                } else {
                    items(fb.data, key = { it.id }, contentType = { "report" }) { report ->
                        FeedbackReportCard(report = report, onDismiss = null)
                    }
                }
            }
        }

        item {
            StudioSectionHeader(title = "Recent Activity")
        }

        when (val sess = sessionsState) {
            is DataState.Success -> {
                if (sess.data.isEmpty()) {
                    item {
                        StudioCard {
                            Text("No sessions logged yet.", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                        }
                    }
                } else {
                    items(sess.data, key = { it.id }, contentType = { "session" }) { s ->
                        StudioCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StudioBadge(
                                    text = s.sessionType.lowercase().replaceFirstChar { it.uppercase() },
                                    backgroundColor = c.inset,
                                    contentColor = c.accentInk
                                )
                                StudioBadge(
                                    text = "+${s.xpEarned} XP",
                                    backgroundColor = c.emeraldSoft,
                                    contentColor = c.emeraldInk
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(s.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                            if (s.rollingSummary.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(s.rollingSummary, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            }
                        }
                    }
                }
            }
            is DataState.Error -> item { StudioErrorBanner(message = sess.message) }
            is DataState.Loading -> Unit
        }
    }
}

@Composable
private fun FeedbackReportCard(
    report: FeedbackReport,
    onDismiss: (() -> Unit)?
) {
    val c = MaterialTheme.speakX
    StudioCard(borderColor = c.emeraldInk.copy(alpha = 0.4f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioBadge("Session report", backgroundColor = c.emeraldSoft, contentColor = c.emeraldInk)
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close report", tint = c.inkMuted)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(report.sessionTitle, style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text(report.summary, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
        Spacer(Modifier.height(14.dp))

        ReportScoreLine("Fluency", report.fluencyScore)
        Spacer(Modifier.height(8.dp))
        ReportScoreLine("Grammar", report.grammarScore)
        Spacer(Modifier.height(8.dp))
        ReportScoreLine("Intelligibility", report.intelligibilityScore)
        Spacer(Modifier.height(8.dp))
        ReportScoreLine("Register Accuracy", report.registerScore)

        if (report.priorityFixes.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("Top priority fixes", style = MaterialTheme.typography.labelSmall, color = c.goldInk)
            Spacer(Modifier.height(6.dp))
            report.priorityFixes.forEachIndexed { idx, fix ->
                Text("${idx + 1}. $fix", style = MaterialTheme.typography.bodySmall, color = c.ink)
                Spacer(Modifier.height(3.dp))
            }
        }
        if (report.strengths.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Strengths", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
            Spacer(Modifier.height(6.dp))
            report.strengths.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = c.emeraldInk, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s, style = MaterialTheme.typography.bodySmall, color = c.ink)
                }
            }
        }
    }
}

@Composable
private fun ReportScoreLine(label: String, score: Int) {
    val c = MaterialTheme.speakX
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
            Text("$score / 100", style = MaterialTheme.typography.labelSmall, color = c.ink)
        }
        StudioProgressBar(
            progress = score / 100f,
            fillColor = if (score >= 75) c.emeraldFill else c.goldFill,
            trackColor = c.inset,
            height = 7.dp
        )
    }
}
