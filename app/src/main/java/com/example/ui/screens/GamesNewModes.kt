package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChapterCatalog
import com.example.data.ToolkitCatalog
import com.example.model.ConfidenceGradeResult
import com.example.model.EnglishRegister
import com.example.model.GameType
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EditorialPlum
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.PlumSoft
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TenseTimeMachineGame(
    viewModel: SpeakXViewModel,
    onFinish: () -> Unit,
    onShowSummary: @Composable (Int, String, () -> Unit) -> Unit
) {
    val rounds = remember { ToolkitCatalog.tenseTimeMachineBank.shuffled().take(5) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var hits by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }

    if (done) {
        onShowSummary((hits * 100) / rounds.size, "You locked $hits / ${rounds.size} verb tenses accurately across the timeline.", onFinish)
        return
    }

    val current = rounds[idx]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioBadge("ROUND ${idx + 1}/${rounds.size}", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
            if (streak >= 2) {
                StudioBadge("${streak}x COMBO", backgroundColor = AmberSoft, contentColor = WarmAmber)
            }
        }
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = RoyalIndigo)

        StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg, cornerRadius = 22.dp) {
            StudioBadge(current.timeLabel, backgroundColor = RoyalIndigo, contentColor = StudioWhite)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.prompt}\"", style = MaterialTheme.typography.headlineMedium, color = ObsidianInk)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            current.options.forEachIndexed { optIdx, opt ->
                val bg = when {
                    picked == null -> StudioWhite
                    optIdx == current.correctIndex -> EmeraldSoft
                    optIdx == picked -> RoseSoft
                    else -> StudioWhite
                }
                val fg = when {
                    picked == null -> CharcoalInk
                    optIdx == current.correctIndex -> EmeraldMastery
                    optIdx == picked -> RoseSignal
                    else -> MutedSlate
                }
                StudioButton(
                    text = opt,
                    onClick = {
                        if (picked == null) {
                            picked = optIdx
                            if (optIdx == current.correctIndex) {
                                hits++
                                streak++
                            } else {
                                streak = 0
                            }
                        }
                    },
                    containerColor = bg,
                    contentColor = fg,
                    borderColor = HairlineBorder,
                    testTagName = "tense_game_opt_$optIdx"
                )
            }
        }

        if (picked != null) {
            StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.35f)) {
                val ok = picked == current.correctIndex
                Text(
                    if (ok) "Locked in! Answer: ${current.options[current.correctIndex]}" else "Best tense: ${current.options[current.correctIndex]}",
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalInk
                )
                Spacer(Modifier.height(4.dp))
                Text(current.hinglishRule, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (idx < rounds.lastIndex) "Next Timeline" else "Claim +55 XP",
                    onClick = {
                        if (idx < rounds.lastIndex) {
                            idx++
                            picked = null
                        } else {
                            viewModel.recordGameCompletion(
                                GameType.TENSE_TIME_MACHINE.title,
                                EnglishRegister.BUSINESS,
                                (hits * 100) / rounds.size,
                                GameType.TENSE_TIME_MACHINE.xpReward
                            )
                            done = true
                        }
                    },
                    containerColor = RoyalIndigo
                )
            }
        }
    }
}

@Composable
fun IdiomSlangDecoderGame(
    viewModel: SpeakXViewModel,
    onFinish: () -> Unit,
    onShowSummary: @Composable (Int, String, () -> Unit) -> Unit
) {
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val rounds = remember { ToolkitCatalog.idiomSlangDecoderBank.shuffled().take(5) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var hits by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }

    if (done) {
        onShowSummary((hits * 100) / rounds.size, "You decoded $hits / ${rounds.size} natural idioms & modern expressions.", onFinish)
        return
    }

    val current = rounds[idx]
    val audioTag = "idiom_game_$idx"

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = EditorialPlum) }
        item {
            StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg, cornerRadius = 22.dp) {
                StudioBadge("${current.tag.uppercase()} · ${idx + 1}/${rounds.size}", backgroundColor = EditorialPlum, contentColor = StudioWhite)
                Spacer(Modifier.height(10.dp))
                Text(current.scenario, style = MaterialTheme.typography.titleLarge, color = ObsidianInk)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                current.options.forEachIndexed { optIdx, opt ->
                    val bg = when {
                        picked == null -> StudioWhite
                        optIdx == current.correctIndex -> EmeraldSoft
                        optIdx == picked -> RoseSoft
                        else -> StudioWhite
                    }
                    val fg = when {
                        picked == null -> CharcoalInk
                        optIdx == current.correctIndex -> EmeraldMastery
                        optIdx == picked -> RoseSignal
                        else -> MutedSlate
                    }
                    StudioButton(
                        text = opt,
                        onClick = {
                            if (picked == null) {
                                picked = optIdx
                                if (optIdx == current.correctIndex) hits++
                            }
                        },
                        containerColor = bg,
                        contentColor = fg,
                        borderColor = HairlineBorder,
                        testTagName = "idiom_game_opt_$optIdx"
                    )
                }
            }
        }
        if (picked != null) {
            item {
                StudioCard(containerColor = PlumSoft, borderColor = EditorialPlum.copy(alpha = 0.3f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (picked == current.correctIndex) "Native instinct!" else "Best match: ${current.options[current.correctIndex]}",
                            style = MaterialTheme.typography.titleSmall,
                            color = CharcoalInk
                        )
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == audioTag && isSynthesizing,
                            isPlaying = activeAudioTag == audioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile(current.spokenExample, audioTag = audioTag)
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(current.hinglishWhy, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    Spacer(Modifier.height(6.dp))
                    Text("\"${current.spokenExample}\"", style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                    Spacer(Modifier.height(10.dp))
                    StudioButton(
                        text = if (idx < rounds.lastIndex) "Next Scenario" else "Claim +55 XP",
                        onClick = {
                            if (idx < rounds.lastIndex) {
                                idx++
                                picked = null
                            } else {
                                viewModel.recordGameCompletion(
                                    GameType.IDIOM_SLANG_DECODER.title,
                                    EnglishRegister.CASUAL,
                                    (hits * 100) / rounds.size,
                                    GameType.IDIOM_SLANG_DECODER.xpReward
                                )
                                done = true
                            }
                        },
                        containerColor = EditorialPlum
                    )
                }
            }
        }
    }
}

@Composable
fun ConfidenceSpeedSpeakGame(
    viewModel: SpeakXViewModel,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val challenge = remember { ChapterCatalog.confidenceChallenges.random() }
    var secondsLeft by rememberSaveable { mutableIntStateOf(60) }
    var running by rememberSaveable { mutableStateOf(false) }
    var spokenText by rememberSaveable { mutableStateOf("") }
    var grading by rememberSaveable { mutableStateOf(false) }
    var result by rememberSaveable { mutableStateOf<ConfidenceGradeResult?>(null) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (secondsLeft == 0) {
            running = false
            if (isListening) viewModel.voiceController.stopListening()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            running = true
            viewModel.voiceController.startListening("en-IN") { heard ->
                spokenText = if (spokenText.isBlank()) heard else "$spokenText $heard"
                running = false
            }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBadge("60s UNSTOPPABLE SPEAK", backgroundColor = EmeraldSoft, contentColor = EmeraldMastery)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = "Time left", tint = RoseSignal)
                    Spacer(Modifier.width(4.dp))
                    Text("${secondsLeft}s", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                }
            }
        }
        item {
            StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg, cornerRadius = 22.dp) {
                Text(challenge.title, style = MaterialTheme.typography.labelSmall, color = ObsidianMuted)
                Spacer(Modifier.height(6.dp))
                Text(challenge.prompt, style = MaterialTheme.typography.titleLarge, color = ObsidianInk)
                Spacer(Modifier.height(8.dp))
                Text(challenge.starterHint, style = MaterialTheme.typography.bodySmall, color = ObsidianMuted)
            }
        }
        item {
            StudioCard {
                StudioButton(
                    text = if (isListening) "Listening (${secondsLeft}s) · Stop" else "Start 60s Confidence Mic",
                    onClick = {
                        if (isListening) {
                            viewModel.voiceController.stopListening()
                            running = false
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                running = true
                                viewModel.voiceController.startListening("en-IN") { heard ->
                                    spokenText = if (spokenText.isBlank()) heard else "$spokenText $heard"
                                    running = false
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    containerColor = if (isListening) RoseSignal else EmeraldMastery,
                    icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    testTagName = "speed_speak_mic_button"
                )
                Spacer(Modifier.height(10.dp))
                StudioTextField(
                    value = spokenText,
                    onValueChange = { spokenText = it },
                    placeholder = "Your continuous speech appears here (or type your 60s response)...",
                    minLines = 3,
                    modifier = Modifier.testTag("speed_speak_input")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (grading) "Scoring Confidence..." else "Score My Confidence (+70 XP)",
                    onClick = {
                        running = false
                        scope.launch {
                            grading = true
                            errorMsg = null
                            viewModel.evaluateGameConfidenceSpeech(
                                challenge = challenge,
                                spokenText = spokenText,
                                durationSeconds = (60 - secondsLeft).coerceAtLeast(15)
                            ).onSuccess { res ->
                                result = res
                                viewModel.recordGameCompletion(
                                    GameType.CONFIDENCE_SPEED_SPEAK.title,
                                    EnglishRegister.CASUAL,
                                    res.confidenceScore,
                                    GameType.CONFIDENCE_SPEED_SPEAK.xpReward
                                )
                            }.onFailure { err ->
                                errorMsg = err.localizedMessage ?: "Confidence grading failed."
                            }
                            grading = false
                        }
                    },
                    loading = grading,
                    enabled = spokenText.isNotBlank() && !grading && result == null,
                    containerColor = RoyalIndigo
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = result
        if (res != null) {
            item {
                StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.35f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioBadge("CONFIDENCE ${res.confidenceScore}/100", backgroundColor = EmeraldMastery, contentColor = StudioWhite)
                        StudioBadge("CLARITY ${res.clarityScore}/100", backgroundColor = RoyalIndigo, contentColor = StudioWhite)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(res.encouragement, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(4.dp))
                    Text(res.flowNote, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = StudioWhite) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("EXECUTIVE UPGRADE", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                            Text("\"${res.upgradedPowerLine}\"", style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    StudioButton(
                        text = "Back to Fluency Arcade",
                        onClick = onFinish,
                        containerColor = RoyalIndigo
                    )
                }
            }
        }
    }
}
