package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DoubtChatMessage
import com.example.model.UserProfile
import com.example.model.WritingTone
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.AiCoachUiState
import com.example.viewmodel.SpeakXViewModel

private val DoubtQuickPrompts = listOf(
    "Difference between 'since' and 'for'?",
    "Polite way to say no to my manager?",
    "Why is 'revert back' wrong?",
    "Improve: I didn't knew about this meeting"
)

private val WritingSampleDrafts = listOf(
    "Leave Email" to "Respected sir, I am not feeling well today so I am taking leave. Please do the needful and approve my leave.",
    "Slack Follow-Up" to "Hi team, kindly revert back on the design file which I have sent yesterday morning, it is urgent.",
    "Interview Intro" to "Myself Rohan, I am having 4 years experience in Android and I am wanting to join your company for growth."
)

@Composable
fun ToolkitAiCoachModule(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val state by viewModel.aiCoachState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxedSegmentedHeader(
            activeSubMode = state.activeSubMode,
            onSelect = { viewModel.setAiCoachSubMode(it) }
        )

        if (state.activeSubMode == 0) {
            DoubtSolverPanel(profile = profile, state = state, viewModel = viewModel)
        } else {
            WritingPolisherPanel(profile = profile, state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun BoxedSegmentedHeader(
    activeSubMode: Int,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 18.dp)) {
        StudioSegmentedBar(
            options = listOf("Ask Doubt (24/7)", "Polish Writing"),
            selectedIndex = activeSubMode,
            onSelect = onSelect,
            testTagPrefix = "ai_coach_mode"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoubtSolverPanel(
    profile: UserProfile,
    state: AiCoachUiState,
    viewModel: SpeakXViewModel
) {
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var questionInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "24/7 AI Doubt Solver",
                subtitle = "Ask any grammar, phrasing, or tone question — explained in ${profile.explanationLangEnum().nativeLabel} + English",
                trailing = if (state.doubtMessages.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { viewModel.clearDoubtChat() },
                            modifier = Modifier.testTag("doubt_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear doubt history",
                                tint = MutedSlate
                            )
                        }
                    }
                } else null
            )
        }

        // Quick-ask prompt chips
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DoubtQuickPrompts.forEachIndexed { idx, prompt ->
                    StudioChip(
                        label = prompt,
                        selected = false,
                        onClick = {
                            if (!state.isDoubtStreaming) {
                                viewModel.askEnglishDoubt(prompt)
                            }
                        },
                        testTagName = "doubt_starter_$idx"
                    )
                }
            }
        }

        // Input Composer Card
        item {
            StudioCard {
                StudioTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    placeholder = "Ask anything in English or ${profile.explanationLangEnum().nativeLabel}...",
                    minLines = 2,
                    modifier = Modifier.testTag("doubt_input_field")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (state.isDoubtStreaming) "AI Coach is explaining..." else "Ask AI Coach",
                    onClick = {
                        val clean = questionInput.trim()
                        if (clean.isNotBlank()) {
                            questionInput = ""
                            viewModel.askEnglishDoubt(clean)
                        }
                    },
                    loading = state.isDoubtStreaming,
                    enabled = questionInput.isNotBlank() && !state.isDoubtStreaming,
                    containerColor = RoyalIndigo,
                    icon = Icons.AutoMirrored.Filled.Send,
                    testTagName = "doubt_send_button"
                )
            }
        }

        if (state.doubtError != null) {
            item {
                StudioErrorBanner(
                    message = state.doubtError,
                    onRetry = {
                        val lastUser = state.doubtMessages.lastOrNull { it.isUser }?.text
                        if (!lastUser.isNullOrBlank()) viewModel.askEnglishDoubt(lastUser)
                    }
                )
            }
        }

        if (state.doubtMessages.isEmpty()) {
            item {
                EditorialEmptyStateCard(
                    badge = "24/7 personal tutor",
                    title = "Ask any English doubt",
                    subtitle = "Tap a starter question above or type any sentence, email line, or grammar confusion to get an instant ${profile.explanationLangEnum().nativeLabel} + English breakdown."
                )
            }
        } else {
            items(state.doubtMessages, key = { it.id }, contentType = { "chat" }) { msg ->
                DoubtMessageCard(
                    message = msg,
                    activeAudioTag = activeAudioTag,
                    isSynthesizing = isSynthesizing,
                    isSpeaking = isSpeaking,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun DoubtMessageCard(
    message: DoubtChatMessage,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    if (message.isUser) {
        StudioCard(
            containerColor = SoftStoneSurface,
            borderColor = HairlineBorder,
            contentPadding = PaddingValues(14.dp)
        ) {
            Text("You asked", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            Spacer(Modifier.height(4.dp))
            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
        }
    } else {
        val exTag = "doubt_ex_${message.id}"
        StudioCard(
            containerColor = StudioWhite,
            borderColor = RoyalIndigo.copy(alpha = 0.3f),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioBadge(
                    text = "AI coach",
                    backgroundColor = IndigoSoft,
                    contentColor = RoyalIndigo
                )
                if (message.isStreaming) {
                    AnthropicSparkMark(
                        sizeDp = 18.dp,
                        tint = RoyalIndigo,
                        animate = true
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = message.text.ifBlank { "Thinking..." },
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalInk
            )

            if (message.speakableExample.isNotBlank() && !message.isStreaming) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldMastery.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Natural English example",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMastery
                        )
                        Text(
                            text = "\"${message.speakableExample}\"",
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.titleMedium,
                            color = CharcoalInk
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AudioPlayPill(
                                label = "Hear HD",
                                isLoading = activeAudioTag == exTag && isSynthesizing,
                                isPlaying = activeAudioTag == exTag && isSpeaking,
                                onClick = {
                                    if (activeAudioTag == exTag && (isSpeaking || isSynthesizing)) {
                                        viewModel.voiceController.stopSpeaking()
                                    } else {
                                        viewModel.speakWithProfile(message.speakableExample, audioTag = exTag)
                                    }
                                }
                            )
                            StudioChip(
                                label = "+ Review Deck",
                                selected = false,
                                onClick = {
                                    viewModel.addQuickSrsCard(
                                        prompt = "Natural phrasing from AI Coach",
                                        answer = message.speakableExample,
                                        explanation = message.text.take(220),
                                        sourceType = "MISTAKE"
                                    )
                                },
                                unselectedContainerColor = StudioWhite,
                                unselectedContentColor = EmeraldMastery,
                                borderColor = EmeraldMastery.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WritingPolisherPanel(
    profile: UserProfile,
    state: AiCoachUiState,
    viewModel: SpeakXViewModel
) {
    val clipboardManager = LocalClipboardManager.current
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var draftText by rememberSaveable { mutableStateOf("") }
    var copiedNotice by remember(state.polishResult?.polishedText) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Paste & Polish Writing Studio",
                subtitle = "Upgrade emails, WhatsApp messages, or interview replies with line-by-line ${profile.explanationLangEnum().nativeLabel} explanations"
            )
        }

        // Draft Editor + Sample Fillers + Tone Picker
        item {
            StudioCard {
                Text("Quick sample drafts", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WritingSampleDrafts.forEach { (label, sample) ->
                        StudioChip(
                            label = label,
                            selected = draftText == sample,
                            onClick = { draftText = sample },
                            selectedContainerColor = CharcoalInk
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                StudioTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = "Paste your email, message, or paragraph here...",
                    minLines = 4,
                    modifier = Modifier.testTag("writing_draft_input")
                )

                Spacer(Modifier.height(14.dp))
                Text("Target tone", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WritingTone.entries.forEach { tone ->
                        StudioChip(
                            label = tone.title,
                            selected = state.writingTone == tone,
                            onClick = { viewModel.setWritingTone(tone) },
                            selectedContainerColor = RoyalIndigo,
                            testTagName = "writing_tone_${tone.name.lowercase()}"
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.writingTone.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                Spacer(Modifier.height(14.dp))
                StudioButton(
                    text = if (state.isPolishingWriting) "Polishing with Gemini..." else "Polish Writing (+25 XP)",
                    onClick = { viewModel.polishWritingDraft(draftText) },
                    loading = state.isPolishingWriting,
                    enabled = draftText.isNotBlank() && !state.isPolishingWriting,
                    containerColor = RoyalIndigo,
                    icon = Icons.Default.AutoAwesome,
                    testTagName = "writing_polish_button"
                )
            }
        }

        if (state.polishError != null) {
            item {
                StudioErrorBanner(
                    message = state.polishError,
                    onRetry = { if (draftText.isNotBlank()) viewModel.polishWritingDraft(draftText) }
                )
            }
        }

        if (state.isPolishingWriting) {
            item {
                StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.3f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnthropicSparkMark(sizeDp = 18.dp, tint = RoyalIndigo, animate = true)
                        Text(
                            text = "Refining clarity & ${state.writingTone.title.lowercase()} tone...",
                            style = MaterialTheme.typography.labelMedium,
                            color = CharcoalInk
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    WarmParchmentShimmer(lineFractions = listOf(0.95f, 0.88f, 0.72f))
                }
            }
        }

        val result = state.polishResult
        if (result != null) {
            val polishAudioTag = "writing_polish_audio"
            item {
                StudioCard(borderColor = EmeraldMastery.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = "CLARITY ${result.clarityScore}/100 · ${state.writingTone.title.uppercase()}",
                            backgroundColor = EmeraldSoft,
                            contentColor = EmeraldMastery
                        )
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == polishAudioTag && isSynthesizing,
                            isPlaying = activeAudioTag == polishAudioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == polishAudioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile(result.polishedText, audioTag = polishAudioTag)
                                }
                            },
                            testTagName = "writing_polish_audio_button"
                        )
                    }

                    if (result.toneSummary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = result.toneSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftStoneSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.polishedText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CharcoalInk,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    StudioButton(
                        text = if (copiedNotice) "Copied to Clipboard" else "Copy Polished Text",
                        onClick = {
                            clipboardManager.setText(AnnotatedString(result.polishedText))
                            copiedNotice = true
                        },
                        containerColor = if (copiedNotice) EmeraldMastery else CharcoalInk,
                        icon = Icons.Default.ContentCopy,
                        testTagName = "writing_copy_button"
                    )

                    if (result.fixes.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = HairlineBorder)
                        Spacer(Modifier.height(12.dp))
                        Text("Key upgrades & explanations", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Spacer(Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            result.fixes.forEach { fix ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioWhite,
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = RoseSoft,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Before: ${fix.original}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = RoseSignal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldSoft,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "After: ${fix.improved}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldMastery,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        Text(
                                            text = fix.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CharcoalInk
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            StudioChip(
                                                label = "+ Add to Review Deck",
                                                selected = false,
                                                onClick = { viewModel.enrollWritingFixInSrs(fix) },
                                                unselectedContainerColor = IndigoSoft,
                                                unselectedContentColor = RoyalIndigo,
                                                borderColor = RoyalIndigo.copy(alpha = 0.25f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (result.nativeCoachTip.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberSoft.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Coach Tip (${profile.explanationLangEnum().nativeLabel}): ${result.nativeCoachTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalInk,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
