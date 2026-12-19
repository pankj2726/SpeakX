package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.FeedbackReport
import com.example.model.UserProfile
import com.example.model.resolveGeminiAiModel
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.CharonTutorPortraitArt
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.SpeakXAcousticMark
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel

/**
 * Screen 07: Clean 1-on-1 AI Chat Conversation Hub backed by AiCoachState,
 * with a single-border Pill Composer (no double-bordered inputs).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiChatConversationPane(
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

    val sendCurrentMessage = {
        val clean = messageInput.trim()
        if (clean.isNotBlank() && !coachState.isDoubtStreaming) {
            messageInput = ""
            viewModel.askEnglishDoubt(clean)
        }
    }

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
                    CharonTutorPortraitArt(sizeDp = 42.dp, tutorVoiceId = activeVoice.id)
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
                            imageVector = SpeakXIcons.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = c.inkMuted
                        )
                    }
                }
            }
        }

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
                                        SpeakXAcousticMark(sizeDp = 16.dp, tint = c.accentInk, animate = true)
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
                                                text = msg.speakableExample,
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

        // Single-border Pill Composer (inline BasicTextField inside pill Surface — zero nested border chrome)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = if (isListening) SpeakXIcons.Stop else SpeakXIcons.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Speak message",
                        tint = if (isListening) c.roseInk else c.accentInk
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (messageInput.isEmpty()) {
                        Text(
                            text = "Ask ${activeVoice.name} anything...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkMuted
                        )
                    }
                    BasicTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                        cursorBrush = SolidColor(c.accentInk),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doubt_input_field")
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = messageInput.isNotBlank() && !coachState.isDoubtStreaming,
                            onClick = sendCurrentMessage
                        )
                        .testTag("doubt_send_button"),
                    shape = CircleShape,
                    color = if (messageInput.isNotBlank()) c.accentFill else c.inset
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SpeakXIcons.Send,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReportsHistoryPane(viewModel: SpeakXViewModel) {
    val c = MaterialTheme.speakX
    val feedbackState by viewModel.feedbackState.collectAsStateWithLifecycle()
    val hasMoreFeedback by viewModel.hasMoreFeedback.collectAsStateWithLifecycle()
    val isLoadingMoreFeedback by viewModel.isLoadingMoreFeedback.collectAsStateWithLifecycle()
    val sessionsState by viewModel.reportsSessionsState.collectAsStateWithLifecycle()
    val sessionsTypeFilter by viewModel.sessionsTypeFilter.collectAsStateWithLifecycle()
    val hasMoreSessions by viewModel.hasMoreSessions.collectAsStateWithLifecycle()
    val isLoadingMoreSessions by viewModel.isLoadingMoreSessions.collectAsStateWithLifecycle()

    val sessionFilterOptions = remember {
        listOf(
            null to "All",
            "CONVERSATION" to "Voice",
            "CONFIDENCE" to "Confidence",
            "READING" to "Reading",
            "GAME" to "Games",
            "REVIEW" to "Review",
            "LESSON" to "Lessons"
        )
    }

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
                    if (hasMoreFeedback) {
                        item(key = "feedback_load_more") {
                            StudioButton(
                                text = "Load Older Reports",
                                onClick = { viewModel.loadMoreFeedbackReports() },
                                loading = isLoadingMoreFeedback,
                                containerColor = c.inset,
                                contentColor = c.ink,
                                borderColor = c.hairline,
                                testTagName = "reports_load_more_button"
                            )
                        }
                    }
                }
            }
        }

        item {
            StudioSectionHeader(title = "Recent Activity")
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sessionFilterOptions.forEach { (typeKey, label) ->
                    StudioChip(
                        label = label,
                        selected = sessionsTypeFilter == typeKey,
                        onClick = { viewModel.setSessionsTypeFilter(typeKey) },
                        testTagName = "sessions_filter_${typeKey?.lowercase() ?: "all"}"
                    )
                }
            }
        }

        when (val sess = sessionsState) {
            is DataState.Success -> {
                if (sess.data.isEmpty()) {
                    item {
                        StudioCard {
                            Text(
                                text = if (sessionsTypeFilter != null) {
                                    "No ${sessionsTypeFilter?.lowercase()} sessions logged yet."
                                } else {
                                    "No sessions logged yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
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
                    if (hasMoreSessions) {
                        item(key = "sessions_load_more") {
                            StudioButton(
                                text = "Load Older Activity",
                                onClick = { viewModel.loadMoreSessions() },
                                loading = isLoadingMoreSessions,
                                containerColor = c.inset,
                                contentColor = c.ink,
                                borderColor = c.hairline,
                                testTagName = "sessions_load_more_button"
                            )
                        }
                    }
                }
            }
            is DataState.Error -> item { StudioErrorBanner(message = sess.message) }
            is DataState.Loading -> item {
                StudioCard {
                    WarmParchmentShimmer(lineFractions = listOf(0.45f, 0.85f))
                }
            }
        }
    }
}

@Composable
internal fun FeedbackReportCard(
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
                    Icon(SpeakXIcons.Close, contentDescription = "Close report", tint = c.inkMuted)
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
                    Icon(SpeakXIcons.Check, contentDescription = null, tint = c.emeraldInk, modifier = Modifier.size(14.dp))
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
