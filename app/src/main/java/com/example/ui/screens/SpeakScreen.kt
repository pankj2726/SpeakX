package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.model.FeedbackReport
import com.example.model.SpeakXVoiceCatalog
import com.example.model.UserProfile
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.GeminiLiveOrb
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
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveConnectionState

@Composable
fun SpeakScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Gemini Live, 1 = Reports

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioSegmentedBar(
            options = listOf("Gemini Live Call", "Session Reports"),
            selectedIndex = selectedSubTab,
            onSelect = { selectedSubTab = it },
            darkTheme = true,
            testTagPrefix = "speak_tab"
        )

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(140))) },
            label = "speakSubTabTransition"
        ) { subTab ->
            when (subTab) {
                0 -> GeminiLiveCallStudioPane(profile = profile, viewModel = viewModel)
                else -> ReportsHistoryDarkPane(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun GeminiLiveCallStudioPane(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val context = LocalContext.current
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val liveState by viewModel.voiceController.liveState.collectAsStateWithLifecycle()
    val connectedVoiceName by viewModel.voiceController.connectedVoiceName.collectAsStateWithLifecycle()
    val isLiveMuted by viewModel.voiceController.isLiveMuted.collectAsStateWithLifecycle()
    val isAiSpeaking by viewModel.voiceController.isAiSpeaking.collectAsStateWithLifecycle()
    val isUserSpeaking by viewModel.voiceController.isUserSpeaking.collectAsStateWithLifecycle()
    val liveInputCaption by viewModel.voiceController.liveInputCaption.collectAsStateWithLifecycle()
    val liveOutputCaption by viewModel.voiceController.liveOutputCaption.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceController.voiceError.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeakingClip by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var showVoicePicker by remember { mutableStateOf(false) }
    var showKeyboardBar by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startGeminiLiveSession(voiceState.activeScenario)
        }
    }

    val isLiveConnected = liveState is LiveConnectionState.Connected
    val isConnecting = liveState is LiveConnectionState.Connecting
    val displayedCoachName = if (isLiveConnected && !connectedVoiceName.isNullOrBlank()) {
        connectedVoiceName!!
    } else {
        activeVoice.name
    }

    val orbMode = when {
        isConnecting -> OrbVisualMode.CONNECTING
        !isLiveConnected -> OrbVisualMode.IDLE
        isLiveMuted -> OrbVisualMode.MUTED
        isAiSpeaking -> OrbVisualMode.AI_SPEAKING
        isUserSpeaking -> OrbVisualMode.USER_SPEAKING
        else -> OrbVisualMode.LISTENING
    }

    val statusHeadline = when {
        isConnecting -> "Connecting to $displayedCoachName on Gemini Live..."
        isLiveConnected && isLiveMuted -> "Microphone Muted"
        isLiveConnected && isAiSpeaking -> "$displayedCoachName is speaking • Interrupt anytime"
        isLiveConnected && isUserSpeaking -> "Listening to you..."
        isLiveConnected -> "Live with $displayedCoachName • Speak naturally"
        else -> "Direct Voice Call with $displayedCoachName"
    }

    val mins = voiceState.elapsedSeconds / 60
    val secs = voiceState.elapsedSeconds % 60
    val formattedClock = "%02d:%02d".format(mins, secs)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        // Scenario Picker Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CurriculumCatalog.voiceScenarios) { scenario ->
                    val selected = voiceState.activeScenario.id == scenario.id
                    StudioChip(
                        label = "${scenario.badge} · ${scenario.title}",
                        selected = selected,
                        onClick = { viewModel.selectVoiceScenario(scenario) },
                        selectedContainerColor = RoyalIndigo,
                        selectedContentColor = StudioWhite,
                        unselectedContainerColor = ObsidianSurface,
                        unselectedContentColor = ObsidianMuted,
                        borderColor = ObsidianBorder,
                        testTagName = "scenario_${scenario.id}"
                    )
                }
            }
        }

        // Main Immersive Gemini Live Studio Card
        item {
            StudioCard(
                containerColor = ObsidianSurface,
                borderColor = if (isLiveConnected) AuroraCyan.copy(alpha = 0.35f) else ObsidianBorder,
                cornerRadius = 26.dp,
                elevation = 0.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                // Top Telemetry Row: Live pill + Verified Voice Picker Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isLiveConnected -> EmeraldMastery.copy(alpha = 0.22f)
                            isConnecting -> WarmAmber.copy(alpha = 0.22f)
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
                                    .background(
                                        when {
                                            isLiveConnected -> AuroraEmerald
                                            isConnecting -> WarmAmber
                                            else -> ObsidianMuted
                                        }
                                    )
                            )
                            Text(
                                text = when {
                                    isLiveConnected -> "LIVE · $formattedClock"
                                    isConnecting -> "CONNECTING"
                                    else -> "GEMINI LIVE READY"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianInk
                            )
                        }
                    }

                    // Active Gemini Built-In Voice Selector Pill (100% synced with activeVoice)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showVoicePicker = !showVoicePicker }
                            .testTag("live_voice_picker_button"),
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = "Switch Gemini Voice",
                                tint = AuroraCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${activeVoice.name} · ${activeVoice.gender}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianInk
                            )
                        }
                    }
                }

                // Expandable Built-in Gemini HD Voice Catalog Drawer
                AnimatedVisibility(visible = showVoicePicker) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Verified Google Gemini Voices (Card = Voice)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ObsidianInk
                            )
                            IconButton(
                                onClick = { showVoicePicker = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Voice Picker", tint = ObsidianMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SpeakXVoiceCatalog, key = { it.id }) { voice ->
                                val isSelected = activeVoice.id == voice.id
                                val previewTag = "preview_${voice.id}"
                                val isLoadingThis = activeAudioTag == previewTag && isSynthesizing
                                val isPlayingThis = activeAudioTag == previewTag && isSpeakingClip
                                Surface(
                                    modifier = Modifier
                                        .width(172.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            viewModel.switchGeminiVoice(voice.id)
                                            showVoicePicker = false
                                        }
                                        .testTag("live_voice_option_${voice.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) RoyalIndigo.copy(alpha = 0.28f) else ObsidianCard,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) AuroraCyan else ObsidianBorder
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
                                                    color = ObsidianInk
                                                )
                                                Text(
                                                    "${voice.gender} · ${voice.toneTag}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AuroraCyan,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .clickable { viewModel.previewVoiceOption(voice.id) },
                                                shape = CircleShape,
                                                color = ObsidianSurface
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isLoadingThis) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(14.dp),
                                                            strokeWidth = 2.dp,
                                                            color = AuroraCyan
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                            contentDescription = "Preview ${voice.name}",
                                                            tint = AuroraCyan,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            voice.roleSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ObsidianMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Centerpiece Animated Gemini Live Aurora Orb
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GeminiLiveOrb(
                        mode = orbMode,
                        sizeDp = 188.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.titleMedium,
                        color = ObsidianInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${activeVoice.roleSubtitle} · ${voiceState.activeScenario.title} · ${profile.explanationLangEnum().nativeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianMuted,
                        textAlign = TextAlign.Center
                    )

                    // Real-time Live Subtitles under the Orb
                    val activeSubtitle = when {
                        isAiSpeaking && liveOutputCaption.isNotBlank() -> liveOutputCaption
                        isUserSpeaking && liveInputCaption.isNotBlank() -> "\"$liveInputCaption\""
                        liveOutputCaption.isNotBlank() && isLiveConnected -> liveOutputCaption
                        else -> ""
                    }
                    if (activeSubtitle.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ObsidianInk,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Studio Call Control Dock
                if (!isLiveConnected && !isConnecting) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioButton(
                            text = "Call ${activeVoice.name} Live",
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
                            containerColor = RoyalIndigo,
                            contentColor = StudioWhite,
                            icon = Icons.Default.Call,
                            modifier = Modifier.weight(1f),
                            testTagName = "start_voice_session_button"
                        )
                        Surface(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showKeyboardBar = !showKeyboardBar }
                                .testTag("toggle_live_keyboard"),
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Keyboard,
                                    contentDescription = "Type to Gemini",
                                    tint = ObsidianInk
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = isLiveConnected) { viewModel.voiceController.toggleLiveMute() }
                                    .testTag("live_mute_button"),
                                shape = CircleShape,
                                color = if (isLiveMuted) WarmAmber else ObsidianCard,
                                border = BorderStroke(1.dp, if (isLiveMuted) WarmAmber else ObsidianBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isLiveMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = if (isLiveMuted) "Unmute" else "Mute",
                                        tint = if (isLiveMuted) ObsidianBg else ObsidianInk,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (isLiveMuted) "Unmute" else "Mute",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianMuted
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (voiceState.turns.isNotEmpty()) {
                                            viewModel.finishVoiceSessionAndGenerateReport()
                                        } else {
                                            viewModel.endLiveCallOnly()
                                        }
                                    }
                                    .testTag("end_live_call_button"),
                                shape = CircleShape,
                                color = RoseSignal
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CallEnd,
                                        contentDescription = "End Live Call",
                                        tint = StudioWhite,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (voiceState.turns.isNotEmpty()) "End & Score" else "End Call",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseSignal
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable { showKeyboardBar = !showKeyboardBar }
                                    .testTag("live_keyboard_button"),
                                shape = CircleShape,
                                color = if (showKeyboardBar) RoyalIndigo else ObsidianCard,
                                border = BorderStroke(1.dp, ObsidianBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Keyboard,
                                        contentDescription = "Type to Gemini",
                                        tint = ObsidianInk,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Type", style = MaterialTheme.typography.labelSmall, color = ObsidianMuted)
                        }
                    }
                }

                // Collapsible Type-to-Gemini Input Bar
                AnimatedVisibility(visible = showKeyboardBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioTextField(
                            value = typedInput,
                            onValueChange = { typedInput = it },
                            placeholder = if (isLiveConnected) "Send text into live call with $displayedCoachName..." else "Type to chat with ${activeVoice.name}...",
                            singleLine = true,
                            darkTheme = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_text_fallback_input")
                        )
                        Surface(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = typedInput.isNotBlank() && !voiceState.isThinking) {
                                    viewModel.sendVoiceUtterance(typedInput)
                                    typedInput = ""
                                }
                                .testTag("voice_text_send_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (typedInput.isNotBlank()) RoyalIndigo else ObsidianCard
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send",
                                    tint = StudioWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error Alerts
        if (liveState is LiveConnectionState.Error) {
            item {
                StudioErrorBanner(
                    message = (liveState as LiveConnectionState.Error).message,
                    darkSurface = true,
                    onRetry = { viewModel.startGeminiLiveSession(voiceState.activeScenario) }
                )
            }
        }
        if (voiceState.error != null) {
            item { StudioErrorBanner(message = voiceState.error!!, darkSurface = true) }
        }
        if (voiceError != null && liveState !is LiveConnectionState.Error) {
            item {
                StudioErrorBanner(
                    message = voiceError!!,
                    darkSurface = true,
                    onRetry = { viewModel.voiceController.clearError() }
                )
            }
        }

        // Post-Session Feedback Report
        val report = voiceState.latestReport
        if (report != null) {
            item {
                DarkFeedbackReportCard(
                    report = report,
                    onDismiss = { viewModel.dismissLatestReport() }
                )
            }
        }

        if (!isLiveConnected && voiceState.turns.isNotEmpty() && voiceState.latestReport == null) {
            item {
                StudioButton(
                    text = if (voiceState.isGeneratingReport) "Analyzing your session..." else "Generate Detailed Feedback Report",
                    onClick = { viewModel.finishVoiceSessionAndGenerateReport() },
                    loading = voiceState.isGeneratingReport,
                    containerColor = EmeraldMastery,
                    contentColor = StudioWhite,
                    icon = Icons.Default.Assessment,
                    testTagName = "end_session_report_button"
                )
            }
        }

        // Live Conversation Transcript Feed
        if (voiceState.turns.isNotEmpty()) {
            item {
                StudioSectionHeader(
                    title = "Live Transcript",
                    subtitle = "Real-time speech capture with $displayedCoachName",
                    titleColor = ObsidianInk,
                    subtitleColor = ObsidianMuted
                )
            }
            items(voiceState.turns, key = { it.id }) { turn ->
                val isUser = turn.speaker == "USER"
                val isPlayingThis = activeAudioTag == turn.id && (isSynthesizing || isSpeakingClip)
                StudioCard(
                    containerColor = if (isUser) RoyalIndigo.copy(alpha = 0.22f) else ObsidianSurface,
                    borderColor = if (isUser) RoyalIndigo.copy(alpha = 0.45f) else ObsidianBorder,
                    cornerRadius = 16.dp,
                    elevation = 0.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = if (isUser) "YOU" else "${displayedCoachName.uppercase()} · GEMINI",
                            backgroundColor = if (isUser) RoyalIndigo else ObsidianCard,
                            contentColor = if (isUser) StudioWhite else AuroraCyan
                        )
                        if (!isUser && turn.text.isNotBlank() && !isLiveConnected) {
                            IconButton(
                                onClick = { viewModel.speakWithProfile(turn.text, audioTag = turn.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                if (isPlayingThis && isSynthesizing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AuroraCyan)
                                } else {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.VolumeUp,
                                        contentDescription = "Play in Gemini HD Voice",
                                        tint = AuroraCyan,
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
                        color = ObsidianInk
                    )
                    if (turn.coachTip.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldMastery.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldMastery.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "Coach Tip: ${turn.coachTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AuroraEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsHistoryDarkPane(viewModel: SpeakXViewModel) {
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
                subtitle = "Fluency, Grammar, Intelligibility & Top 3 Priority Fixes",
                titleColor = ObsidianInk,
                subtitleColor = ObsidianMuted
            )
        }

        when (val fb = feedbackState) {
            is DataState.Error -> item { StudioErrorBanner(message = fb.message, darkSurface = true) }
            is DataState.Loading -> item {
                StudioCard(containerColor = ObsidianSurface, borderColor = ObsidianBorder, elevation = 0.dp) {
                    WarmParchmentShimmer(lineFractions = listOf(0.5f, 0.92f, 0.76f), darkSurface = true)
                }
            }
            is DataState.Success -> {
                if (fb.data.isEmpty()) {
                    item {
                        EditorialEmptyStateCard(
                            badge = "VOICE INSIGHTS",
                            title = "No coaching reports yet",
                            subtitle = "Complete a Gemini Live call and tap 'End & Score' to see your Fluency, Grammar, Intelligibility, and Priority Fixes here.",
                            darkSurface = true
                        )
                    }
                } else {
                    items(fb.data, key = { it.id }) { report ->
                        DarkFeedbackReportCard(report = report, onDismiss = null)
                    }
                }
            }
        }

        item {
            StudioSectionHeader(
                title = "Recent Activity",
                titleColor = ObsidianInk,
                subtitleColor = ObsidianMuted
            )
        }

        when (val sess = sessionsState) {
            is DataState.Success -> {
                if (sess.data.isEmpty()) {
                    item {
                        StudioCard(containerColor = ObsidianSurface, borderColor = ObsidianBorder, elevation = 0.dp) {
                            Text("No sessions logged yet.", style = MaterialTheme.typography.bodySmall, color = ObsidianMuted)
                        }
                    }
                } else {
                    items(sess.data, key = { it.id }) { s ->
                        StudioCard(
                            containerColor = ObsidianSurface,
                            borderColor = ObsidianBorder,
                            elevation = 0.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StudioBadge(s.sessionType, backgroundColor = ObsidianCard, contentColor = AuroraCyan)
                                StudioBadge("+${s.xpEarned} XP", backgroundColor = EmeraldMastery.copy(alpha = 0.25f), contentColor = AuroraEmerald)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(s.title, style = MaterialTheme.typography.titleSmall, color = ObsidianInk)
                            if (s.rollingSummary.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(s.rollingSummary, style = MaterialTheme.typography.bodySmall, color = ObsidianMuted)
                            }
                        }
                    }
                }
            }
            is DataState.Error -> item { StudioErrorBanner(message = sess.message, darkSurface = true) }
            is DataState.Loading -> Unit
        }
    }
}

@Composable
private fun DarkFeedbackReportCard(
    report: FeedbackReport,
    onDismiss: (() -> Unit)?
) {
    StudioCard(
        containerColor = ObsidianSurface,
        borderColor = EmeraldMastery.copy(alpha = 0.45f),
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioBadge("SESSION REPORT", backgroundColor = EmeraldMastery.copy(alpha = 0.25f), contentColor = AuroraEmerald)
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close report", tint = ObsidianMuted)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(report.sessionTitle, style = MaterialTheme.typography.titleLarge, color = ObsidianInk)
        Spacer(Modifier.height(6.dp))
        Text(report.summary, style = MaterialTheme.typography.bodyMedium, color = ObsidianMuted)
        Spacer(Modifier.height(14.dp))

        DarkScoreLine("Fluency", report.fluencyScore)
        Spacer(Modifier.height(8.dp))
        DarkScoreLine("Grammar", report.grammarScore)
        Spacer(Modifier.height(8.dp))
        DarkScoreLine("Intelligibility", report.intelligibilityScore)
        Spacer(Modifier.height(8.dp))
        DarkScoreLine("Register Accuracy", report.registerScore)

        if (report.priorityFixes.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("TOP PRIORITY FIXES", style = MaterialTheme.typography.labelSmall, color = WarmAmber)
            Spacer(Modifier.height(6.dp))
            report.priorityFixes.forEachIndexed { idx, fix ->
                Text("${idx + 1}. $fix", style = MaterialTheme.typography.bodySmall, color = ObsidianInk)
                Spacer(Modifier.height(3.dp))
            }
        }
        if (report.strengths.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("STRENGTHS", style = MaterialTheme.typography.labelSmall, color = AuroraEmerald)
            Spacer(Modifier.height(6.dp))
            report.strengths.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s, style = MaterialTheme.typography.bodySmall, color = ObsidianInk)
                }
            }
        }
    }
}

@Composable
private fun DarkScoreLine(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ObsidianMuted)
            Text("$score / 100", style = MaterialTheme.typography.labelSmall, color = ObsidianInk)
        }
        StudioProgressBar(
            progress = score / 100f,
            fillColor = if (score >= 75) AuroraEmerald else WarmAmber,
            trackColor = ObsidianCard,
            height = 7.dp
        )
    }
}
