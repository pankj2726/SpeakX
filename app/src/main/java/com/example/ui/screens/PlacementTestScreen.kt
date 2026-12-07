package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AlabasterCanvas
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.SpeakXViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacementTestScreen(
    viewModel: SpeakXViewModel,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val placementState by viewModel.placementState.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceController.voiceError.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var listeningAnswer by rememberSaveable { mutableStateOf("") }
    var readingChoice by rememberSaveable { mutableStateOf("B") }
    var speakingAnswer by rememberSaveable { mutableStateOf("") }
    var writingAnswer by rememberSaveable { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                speakingAnswer = if (speakingAnswer.isBlank()) heard else "$speakingAnswer $heard"
            }
        }
    }

    val listeningPrompt = "Hi everyone, could we move Thursday's product demo earlier to Wednesday at 3 PM so both the Bengaluru and London teams can join?"
    val audioTag = "placement_listening"
    val loadingAudio = activeAudioTag == audioTag && isSynthesizing
    val playingAudio = activeAudioTag == audioTag && isSpeaking

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlabasterCanvas)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("placement_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CharcoalInk)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("4-Skill CEFR Placement", style = MaterialTheme.typography.headlineMedium, color = CharcoalInk)
                    Text("Listening · Reading · Speaking · Writing", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
            }

            if (placementState.result != null) {
                val res = placementState.result!!
                StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
                    StudioBadge("CALIBRATED CEFR LEVEL", backgroundColor = EmeraldMastery.copy(alpha = 0.25f), contentColor = AuroraEmerald)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${res.cefrLevel.code} — ${res.cefrLevel.label}",
                        style = MaterialTheme.typography.displayLarge,
                        color = ObsidianInk
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(res.summary, style = MaterialTheme.typography.bodyLarge, color = ObsidianMuted)
                }

                StudioCard {
                    Text("Skill Breakdown", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Spacer(Modifier.height(12.dp))
                    ScoreBarRow("Listening", res.listeningScore)
                    Spacer(Modifier.height(8.dp))
                    ScoreBarRow("Reading & Register", res.readingScore)
                    Spacer(Modifier.height(8.dp))
                    ScoreBarRow("Speaking", res.speakingScore)
                    Spacer(Modifier.height(8.dp))
                    ScoreBarRow("Writing", res.writingScore)
                    Spacer(Modifier.height(14.dp))
                    Text("Priority Focus Areas", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        res.weakAreas.forEach { area ->
                            StudioBadge(area, backgroundColor = SoftStoneSurface, contentColor = CharcoalInk)
                        }
                    }
                }

                StudioButton(
                    text = "Go to My Daily Hub",
                    onClick = {
                        viewModel.resetPlacementUi()
                        onClose()
                    },
                    containerColor = RoyalIndigo,
                    icon = Icons.Default.CheckCircle,
                    testTagName = "placement_done_button"
                )
            } else {
                // 1. Listening
                StudioCard {
                    StudioBadge("1 / 4 · LISTENING", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
                    Spacer(Modifier.height(8.dp))
                    Text("Listen to the Gemini voice clip and summarize what changed and why.", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(12.dp))
                    StudioButton(
                        text = when {
                            loadingAudio -> "Generating Gemini HD Audio..."
                            playingAudio -> "Playing · Tap to Stop"
                            else -> "Play Gemini Audio Prompt"
                        },
                        onClick = {
                            if (playingAudio || loadingAudio) {
                                viewModel.voiceController.stopSpeaking()
                            } else {
                                viewModel.speakWithProfile(listeningPrompt, audioTag = audioTag)
                            }
                        },
                        loading = loadingAudio,
                        containerColor = SoftStoneSurface,
                        contentColor = CharcoalInk,
                        borderColor = HairlineBorder,
                        icon = if (playingAudio) Icons.Default.Stop else Icons.Default.VolumeUp,
                        testTagName = "placement_play_audio"
                    )
                    Spacer(Modifier.height(10.dp))
                    StudioTextField(
                        value = listeningAnswer,
                        onValueChange = { listeningAnswer = it },
                        placeholder = "e.g., Demo moved to Wednesday 3 PM so Bengaluru & London can join",
                        minLines = 2,
                        modifier = Modifier.testTag("placement_listening_input")
                    )
                }

                // 2. Reading & Register
                StudioCard {
                    StudioBadge("2 / 4 · READING & REGISTER", backgroundColor = EmeraldSoft, contentColor = EmeraldMastery)
                    Spacer(Modifier.height(8.dp))
                    Text("Which line is most appropriate for a global client email?", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "A" to "A. Please do the needful and revert back asap.",
                            "B" to "B. Could you share your feedback by Thursday afternoon?",
                            "C" to "C. Bro check the doc and tell me fast."
                        ).forEach { (code, text) ->
                            StudioChip(
                                label = text,
                                selected = readingChoice == code,
                                onClick = { readingChoice = code },
                                selectedContainerColor = RoyalIndigo,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3. Speaking
                StudioCard {
                    StudioBadge("3 / 4 · SPEAKING", backgroundColor = AmberSoft, contentColor = WarmAmber)
                    Spacer(Modifier.height(8.dp))
                    Text("Introduce yourself and your current career or study goal in 2-3 sentences.", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(10.dp))
                    StudioButton(
                        text = if (isListening) "Listening... Tap to Stop" else "Tap to Speak (en-IN)",
                        onClick = {
                            if (isListening) {
                                viewModel.voiceController.stopListening()
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    viewModel.voiceController.startListening("en-IN") { heard ->
                                        speakingAnswer = if (speakingAnswer.isBlank()) heard else "$speakingAnswer $heard"
                                    }
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        containerColor = if (isListening) RoseSignal else CharcoalInk,
                        contentColor = StudioWhite,
                        icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        testTagName = "placement_speak_button"
                    )
                    if (voiceError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(voiceError!!, style = MaterialTheme.typography.bodySmall, color = RoseSignal)
                    }
                    Spacer(Modifier.height(10.dp))
                    StudioTextField(
                        value = speakingAnswer,
                        onValueChange = { speakingAnswer = it },
                        placeholder = "Spoken transcript (or type if in a quiet space)",
                        minLines = 2,
                        modifier = Modifier.testTag("placement_speaking_input")
                    )
                }

                // 4. Writing
                StudioCard {
                    StudioBadge("4 / 4 · WRITING", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
                    Spacer(Modifier.height(8.dp))
                    Text("Write a short, polite message asking your manager for a 1-day leave next Friday.", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(10.dp))
                    StudioTextField(
                        value = writingAnswer,
                        onValueChange = { writingAnswer = it },
                        placeholder = "Hi, I would like to request leave next Friday...",
                        minLines = 3,
                        modifier = Modifier.testTag("placement_writing_input")
                    )
                }

                if (placementState.error != null) {
                    StudioErrorBanner(
                        message = placementState.error!!,
                        onRetry = {
                            viewModel.submitPlacementTest(listeningAnswer, readingChoice, speakingAnswer, writingAnswer)
                        }
                    )
                }

                StudioButton(
                    text = if (placementState.isGrading) "Gemini is grading all 4 skills..." else "Submit & Calculate CEFR Level",
                    onClick = {
                        viewModel.submitPlacementTest(
                            listeningAnswer = listeningAnswer.ifBlank { "No response provided" },
                            readingAnswer = readingChoice,
                            speakingAnswer = speakingAnswer.ifBlank { "No response provided" },
                            writingAnswer = writingAnswer.ifBlank { "No response provided" }
                        )
                    },
                    enabled = !placementState.isGrading && (listeningAnswer.isNotBlank() || speakingAnswer.isNotBlank() || writingAnswer.isNotBlank()),
                    loading = placementState.isGrading,
                    containerColor = RoyalIndigo,
                    icon = Icons.Default.CheckCircle,
                    testTagName = "placement_submit_button"
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ScoreBarRow(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = CharcoalInk)
            Text("$score / 100", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
        }
        StudioProgressBar(
            progress = score / 100f,
            fillColor = if (score >= 75) EmeraldMastery else WarmAmber,
            height = 7.dp,
            label = "Placement score"
        )
    }
}
