package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.DailyTaskItem
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.SpeakXAcousticMark
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.speakX
import com.example.viewmodel.ConfidenceUiState
import com.example.viewmodel.SpeakXViewModel
import com.example.viewmodel.WordOfDayUiState
import kotlinx.coroutines.delay

@Composable
internal fun WordOfTheDayCard(
    profile: UserProfile,
    state: WordOfDayUiState,
    isSaved: Boolean,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val word = state.word
    var showTryBox by remember(word.id) { mutableStateOf(false) }
    var userSentence by remember(word.id) { mutableStateOf("") }

    val wordTag = "wotd_word_${word.id}"
    val exTag = "wotd_ex_${word.id}"

    val localMeaning = when (profile.explanationLangEnum()) {
        ExplanationLanguage.ENGLISH -> word.meaningEnglish
        ExplanationLanguage.HINDI -> word.meaningHindi
        else -> word.meaningHinglish
    }

    StudioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioBadge(
                    text = "Word of the day",
                    backgroundColor = c.goldSoft,
                    contentColor = c.goldInk
                )
                StudioBadge(
                    text = word.registerTag,
                    backgroundColor = c.accentSoft,
                    contentColor = c.accentInk
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(-1) },
                    modifier = Modifier.testTag("wotd_prev_button")
                ) {
                    Icon(SpeakXIcons.ArrowBack, contentDescription = "Previous word", tint = c.inkMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(1) },
                    modifier = Modifier.testTag("wotd_next_button")
                ) {
                    Icon(SpeakXIcons.ArrowForward, contentDescription = "Next word", tint = c.inkMuted, modifier = Modifier.size(18.dp))
                }
                BookmarkIconButton(
                    saved = isSaved,
                    onClick = {
                        viewModel.toggleSavedWord(
                            wordId = word.id,
                            term = word.word,
                            category = "WORD",
                            phonetic = word.ipa,
                            meaning = word.meaningEnglish,
                            example = word.exampleSentence
                        )
                    },
                    testTagName = "wotd_bookmark_button"
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = word.word,
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.ink
                )
                Text(
                    text = "${word.ipa}  ·  ${word.partOfSpeech}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.inkMuted
                )
            }
            AudioPlayPill(
                label = "Hear",
                isLoading = activeAudioTag == wordTag && isSynthesizing,
                isPlaying = activeAudioTag == wordTag && isSpeaking,
                onClick = {
                    if (activeAudioTag == wordTag && (isSpeaking || isSynthesizing)) {
                        viewModel.voiceController.stopSpeaking()
                    } else {
                        viewModel.speakWithProfile("${word.word}. ${word.exampleSentence}", audioTag = wordTag)
                    }
                },
                testTagName = "wotd_play_audio"
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = word.meaningEnglish,
            style = MaterialTheme.typography.bodyLarge,
            color = c.ink
        )
        if (profile.explanationLangEnum() != ExplanationLanguage.ENGLISH) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = localMeaning,
                style = MaterialTheme.typography.bodySmall.forText(localMeaning),
                color = c.accentInk
            )
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = SpeakXShape.field,
            color = c.inset,
            border = BorderStroke(1.dp, c.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("In context", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(3.dp))
                    Text("\"${word.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(word.synonymTip, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                }
                Spacer(Modifier.width(8.dp))
                AudioPlayPill(
                    label = "",
                    isLoading = activeAudioTag == exTag && isSynthesizing,
                    isPlaying = activeAudioTag == exTag && isSpeaking,
                    onClick = {
                        if (activeAudioTag == exTag && (isSpeaking || isSynthesizing)) {
                            viewModel.voiceController.stopSpeaking()
                        } else {
                            viewModel.speakWithProfile(word.exampleSentence, audioTag = exTag)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        StudioButton(
            text = if (showTryBox) "Hide Sentence Practice" else "Use '${word.word}' in a Sentence (+30 XP)",
            onClick = { showTryBox = !showTryBox },
            containerColor = if (showTryBox) c.inset else c.accentSoft,
            contentColor = if (showTryBox) c.ink else c.accentInk,
            borderColor = if (showTryBox) c.hairline else c.accentInk.copy(alpha = 0.25f),
            icon = SpeakXIcons.Sparkles,
            testTagName = "wotd_try_sentence_toggle"
        )

        AnimatedVisibility(visible = showTryBox) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioTextField(
                    value = userSentence,
                    onValueChange = { userSentence = it },
                    placeholder = "Write your own sentence using '${word.word}'...",
                    minLines = 2,
                    imeAction = ImeAction.Send,
                    onImeAction = {
                        if (userSentence.isNotBlank() && !state.isGradingUsage) {
                            viewModel.testWordOfTheDaySentence(userSentence)
                        }
                    },
                    modifier = Modifier.testTag("wotd_sentence_input")
                )
                StudioButton(
                    text = if (state.isGradingUsage) "Checking..." else "Check My Sentence",
                    onClick = { viewModel.testWordOfTheDaySentence(userSentence) },
                    loading = state.isGradingUsage,
                    enabled = userSentence.isNotBlank() && !state.isGradingUsage,
                    containerColor = c.accentFill,
                    contentColor = c.onAccent,
                    testTagName = "wotd_sentence_submit"
                )
                if (state.error != null) {
                    StudioErrorBanner(message = state.error)
                }
                val res = state.usageResult
                if (res != null) {
                    Surface(
                        shape = SpeakXShape.field,
                        color = c.emeraldSoft,
                        border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            StudioBadge("Usage score · ${res.score}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                            Spacer(Modifier.height(6.dp))
                            Text("Natural upgrade: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = res.feedbackInUserLanguage,
                                style = MaterialTheme.typography.bodySmall.forText(res.feedbackInUserLanguage),
                                color = c.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DailyConfidenceBuilderCard(
    state: ConfidenceUiState,
    isListening: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val challenge = state.challenge

    var attemptText by remember(challenge.id) { mutableStateOf("") }
    var elapsedSec by remember(challenge.id) { mutableIntStateOf(0) }
    var timerRunning by remember(challenge.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, challenge.id) {
        while (timerRunning && elapsedSec < challenge.targetSeconds) {
            delay(1000L)
            elapsedSec++
        }
        if (elapsedSec >= challenge.targetSeconds) {
            timerRunning = false
            if (isListening) viewModel.voiceController.stopListening()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            timerRunning = true
            viewModel.voiceController.startListening("en-IN") { heard ->
                attemptText = if (attemptText.isBlank()) heard else "$attemptText $heard"
                timerRunning = false
            }
        }
    }

    StudioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioBadge(
                    text = "60s Confidence Builder",
                    backgroundColor = c.emeraldSoft,
                    contentColor = c.emeraldInk
                )
                StudioBadge(
                    text = "+${challenge.xpReward} XP",
                    backgroundColor = c.goldSoft,
                    contentColor = c.goldInk
                )
            }
            IconButton(
                onClick = { viewModel.nextConfidenceChallenge() },
                modifier = Modifier.testTag("confidence_next_prompt")
            ) {
                Icon(SpeakXIcons.Refresh, contentDescription = "Next confidence challenge", tint = c.inkMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(text = challenge.title, style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(text = challenge.prompt, style = MaterialTheme.typography.bodyMedium, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = SpeakXShape.chip,
            color = c.accentSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = challenge.starterHint,
                style = MaterialTheme.typography.bodySmall,
                color = c.accentInk,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioButton(
                text = if (isListening) "Listening (${challenge.targetSeconds - elapsedSec}s) · Stop" else "Speak Without Pausing",
                onClick = {
                    if (isListening) {
                        viewModel.voiceController.stopListening()
                        timerRunning = false
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            if (elapsedSec >= challenge.targetSeconds) elapsedSec = 0
                            timerRunning = true
                            viewModel.voiceController.startListening("en-IN") { heard ->
                                attemptText = if (attemptText.isBlank()) heard else "$attemptText $heard"
                                timerRunning = false
                            }
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                containerColor = if (isListening) c.roseFill else c.emeraldFill,
                contentColor = if (isListening) c.onRose else c.onEmerald,
                icon = if (isListening) SpeakXIcons.Stop else SpeakXIcons.Mic,
                modifier = Modifier.weight(1f),
                testTagName = "confidence_mic_button"
            )
            Surface(
                shape = SpeakXShape.chip,
                color = c.inset,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(SpeakXIcons.Timer, contentDescription = null, tint = c.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${elapsedSec}s", style = MaterialTheme.typography.labelMedium, color = c.ink)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        StudioTextField(
            value = attemptText,
            onValueChange = { attemptText = it },
            placeholder = "Your spoken speech appears here (or type 2-3 sentences)...",
            minLines = 2,
            modifier = Modifier.testTag("confidence_text_input")
        )
        Spacer(Modifier.height(10.dp))
        StudioButton(
            text = if (state.isGrading) "Scoring Confidence & Flow..." else "Get Confidence Score",
            onClick = {
                timerRunning = false
                viewModel.submitConfidenceAttempt(attemptText, elapsedSec.coerceAtLeast(15))
            },
            loading = state.isGrading,
            enabled = attemptText.isNotBlank() && !state.isGrading,
            containerColor = c.primaryActionBg,
            contentColor = c.primaryActionFg,
            testTagName = "confidence_submit_button"
        )

        if (state.error != null) {
            Spacer(Modifier.height(8.dp))
            StudioErrorBanner(message = state.error)
        }

        val res = state.result
        if (res != null) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = SpeakXShape.card,
                color = c.emeraldSoft,
                border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioBadge("Confidence ${res.confidenceScore}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                        StudioBadge("Clarity ${res.clarityScore}/100", backgroundColor = c.accentFill, contentColor = c.onAccent)
                    }
                    Text(res.encouragement, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Text(res.flowNote, style = MaterialTheme.typography.bodySmall, color = c.ink)
                    Text("Hesitation tip: ${res.fillerOrHesitationTip}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    Surface(shape = SpeakXShape.chip, color = c.card) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Power line upgrade", style = MaterialTheme.typography.labelSmall, color = c.accentInk)
                            Text("\"${res.upgradedPowerLine}\"", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdaptiveDailyPlanCard(
    tasks: List<DailyTaskItem>,
    completedIds: Set<String>,
    isGenerating: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onMarkDone: (DailyTaskItem) -> Unit,
    onLaunchTask: (DailyTaskItem) -> Unit
) {
    val c = MaterialTheme.speakX
    val doneCount = tasks.count { it.taskId in completedIds }

    StudioCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioBadge(
                        text = "Adaptive daily plan",
                        backgroundColor = c.accentSoft,
                        contentColor = c.accentInk
                    )
                    if (tasks.isNotEmpty()) {
                        StudioBadge(
                            text = "$doneCount/${tasks.size} Done",
                            backgroundColor = c.emeraldSoft,
                            contentColor = c.emeraldInk
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Today's Weak-Spot Workout",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isGenerating,
                modifier = Modifier.testTag("adaptive_plan_refresh")
            ) {
                if (isGenerating) {
                    SpeakXAcousticMark(sizeDp = 22.dp, tint = c.accentInk, animate = true)
                } else {
                    Icon(SpeakXIcons.Refresh, contentDescription = "Refresh adaptive study plan", tint = c.accentInk)
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            StudioErrorBanner(message = error, onRetry = onRefresh)
        }

        if (isGenerating) {
            Spacer(Modifier.height(12.dp))
            WarmParchmentShimmer(lineFractions = listOf(0.45f, 0.94f, 0.78f))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Analyzing your chapters, due cards, and weak spots...",
                style = MaterialTheme.typography.labelSmall,
                color = c.inkMuted
            )
        } else if (tasks.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Generate a personalized 3-step workout combining your next lesson, due review cards, stories, and weak spots.",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted
            )
            Spacer(Modifier.height(12.dp))
            StudioButton(
                text = "Generate Today's Adaptive Plan",
                onClick = onRefresh,
                loading = false,
                containerColor = c.primaryActionBg,
                contentColor = c.primaryActionFg,
                icon = SpeakXIcons.Sparkles,
                testTagName = "adaptive_plan_generate_button"
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.forEach { task ->
                    val done = task.taskId in completedIds
                    val taskTypeLabel = task.taskType.lowercase().replaceFirstChar { it.uppercase() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpeakXShape.field)
                            .clickable { onLaunchTask(task) }
                            .testTag("adaptive_task_${task.taskId}"),
                        shape = SpeakXShape.field,
                        color = if (done) c.emeraldSoft else c.inset,
                        border = BorderStroke(1.dp, if (done) c.emeraldInk.copy(alpha = 0.3f) else c.hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(onClick = { onMarkDone(task) }) {
                                Icon(
                                    imageVector = if (done) SpeakXIcons.CheckCircle else SpeakXIcons.Play,
                                    contentDescription = if (done) "Completed" else "Mark ${task.title} done",
                                    tint = if (done) c.emeraldInk else c.accentInk
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioBadge(
                                        text = taskTypeLabel,
                                        backgroundColor = c.card,
                                        contentColor = c.accentInk
                                    )
                                    Text("+${task.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(task.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                if (task.subtitle.isNotBlank()) {
                                    Text(task.subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                }
                            }
                            Icon(SpeakXIcons.ChevronRight, contentDescription = "Launch task", tint = c.inkMuted)
                        }
                    }
                }
            }
        }
    }
}
