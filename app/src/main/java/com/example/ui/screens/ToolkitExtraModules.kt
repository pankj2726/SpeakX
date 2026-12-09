package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.data.ToolkitCatalog
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EditorialPlum
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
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
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.viewmodel.SpeakXViewModel

@Composable
fun ToolkitPronunciationModule(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val context = LocalContext.current
    val state by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var manualAttempt by remember(state.currentDrill.id) { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                manualAttempt = heard
                viewModel.evaluatePronunciationAttempt(heard)
            }
        }
    }

    val tipText = when (profile.explanationLangEnum()) {
        ExplanationLanguage.ENGLISH -> state.currentDrill.intelligibilityTipEnglish
        ExplanationLanguage.HINDI -> state.currentDrill.intelligibilityTipHindi
        else -> state.currentDrill.intelligibilityTipHinglish
    }
    val drillTag = "tk_drill_${state.currentDrill.id}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Pronunciation Studio",
                subtitle = "Intelligibility-first clarity drills powered by ${activeVoice.name}"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CurriculumCatalog.pronunciationDrills, contentType = { "drill" }) { drill ->
                    StudioChip(
                        label = drill.focusArea,
                        selected = state.currentDrill.id == drill.id,
                        onClick = { viewModel.selectPronunciationDrill(drill) },
                        selectedContainerColor = RoyalIndigo
                    )
                }
            }
        }

        item {
            StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg, cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(
                        text = state.currentDrill.focusArea.uppercase(),
                        backgroundColor = RoyalIndigo,
                        contentColor = StudioWhite
                    )
                    AudioPlayPill(
                        label = "Hear ${activeVoice.name}",
                        isLoading = activeAudioTag == drillTag && isSynthesizing,
                        isPlaying = activeAudioTag == drillTag && isSpeaking,
                        onClick = {
                            if (activeAudioTag == drillTag && (isSpeaking || isSynthesizing)) {
                                viewModel.voiceController.stopSpeaking()
                            } else {
                                viewModel.speakWithProfile(state.currentDrill.targetPhrase, audioTag = drillTag)
                            }
                        },
                        containerColor = StudioWhite,
                        contentColor = CharcoalInk,
                        testTagName = "pronunciation_listen_model"
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.currentDrill.targetPhrase,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ObsidianInk
                )
                Spacer(Modifier.height(6.dp))
                Text(state.currentDrill.phoneticGuide, style = MaterialTheme.typography.labelMedium, color = ColorCyanHint)
                Spacer(Modifier.height(8.dp))
                Text(tipText, style = MaterialTheme.typography.bodySmall, color = ObsidianMuted)
            }
        }

        item {
            StudioCard {
                StudioButton(
                    text = if (isListening) "Listening... Tap to Stop" else "Speak Phrase Aloud",
                    onClick = {
                        if (isListening) {
                            viewModel.voiceController.stopListening()
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                viewModel.voiceController.startListening("en-IN") { heard ->
                                    manualAttempt = heard
                                    viewModel.evaluatePronunciationAttempt(heard)
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    containerColor = if (isListening) RoseSignal else RoyalIndigo,
                    icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    testTagName = "pronunciation_record_button"
                )
                Spacer(Modifier.height(10.dp))
                StudioTextField(
                    value = manualAttempt,
                    onValueChange = { manualAttempt = it },
                    placeholder = "Recognized speech (or type to test grading)",
                    singleLine = true,
                    modifier = Modifier.testTag("pronunciation_transcript_input")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (state.isGrading) "Scoring Clarity..." else "Score My Clarity (+30 XP)",
                    onClick = { viewModel.evaluatePronunciationAttempt(manualAttempt) },
                    loading = state.isGrading,
                    enabled = manualAttempt.isNotBlank() && !state.isGrading,
                    containerColor = EmeraldMastery,
                    icon = Icons.Default.CheckCircle,
                    testTagName = "pronunciation_score_button"
                )
            }
        }

        if (state.error != null) {
            item { StudioErrorBanner(message = state.error!!) }
        }

        val res = state.result
        if (res != null) {
            item {
                StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.35f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioBadge("CLARITY ${res.intelligibilityScore}/100", backgroundColor = EmeraldMastery, contentColor = StudioWhite)
                        StudioBadge("RHYTHM ${res.rhythmScore}/100", backgroundColor = RoyalIndigo, contentColor = StudioWhite)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(res.encouragement, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(4.dp))
                    Text(res.clarityNote, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                    Spacer(Modifier.height(4.dp))
                    Text(res.localLanguageTip, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
            }
        }
    }
}

private val ColorCyanHint = com.example.ui.theme.AuroraCyan

@Composable
fun ToolkitIdiomsModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val categories = listOf("All", "Workplace", "Confidence", "Everyday", "Storytelling")
    var selectedCat by rememberSaveable { mutableStateOf("All") }

    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ToolkitCatalog.idiomsBank
        else ToolkitCatalog.idiomsBank.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Idioms Library (${ToolkitCatalog.idiomsBank.size})",
                subtitle = "Sound naturally fluent—never guess literal word-by-word meanings"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        selectedContainerColor = EditorialPlum
                    )
                }
            }
        }

        items(filtered, key = { it.id }, contentType = { "idiom" }) { idiom ->
            val saved = idiom.phrase.lowercase() in savedTermsLower
            val audioTag = "idiom_${idiom.id}"
            val localNote = if (profile.explanationLangEnum() == ExplanationLanguage.HINDI) idiom.hindiNote else idiom.hinglishNote

            StudioCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(idiom.category.uppercase(), backgroundColor = PlumSoft, contentColor = EditorialPlum)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == audioTag && isSynthesizing,
                            isPlaying = activeAudioTag == audioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile("${idiom.phrase}. ${idiom.exampleSentence}", audioTag = audioTag)
                                }
                            }
                        )
                        BookmarkIconButton(
                            saved = saved,
                            onClick = {
                                viewModel.toggleSavedWord(
                                    wordId = idiom.id,
                                    term = idiom.phrase,
                                    category = "IDIOM",
                                    phonetic = idiom.category,
                                    meaning = idiom.realMeaning,
                                    example = idiom.exampleSentence
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = idiom.phrase,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = CharcoalInk
                )
                Spacer(Modifier.height(4.dp))
                Text("Real meaning: ${idiom.realMeaning}", style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                Spacer(Modifier.height(4.dp))
                Text("Literal trap: ${idiom.literalTrap}", style = MaterialTheme.typography.bodySmall, color = RoseSignal)
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = IndigoSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(localNote, style = MaterialTheme.typography.bodySmall, color = RoyalIndigo, modifier = Modifier.padding(10.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text("\"${idiom.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
            }
        }
    }
}

@Composable
fun ToolkitSlangsModule(
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val categories = listOf("All", "Global Workplace", "Casual & Friends", "Social Media")
    var selectedCat by rememberSaveable { mutableStateOf("All") }

    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ToolkitCatalog.slangsBank
        else ToolkitCatalog.slangsBank.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Modern Slangs Guide (${ToolkitCatalog.slangsBank.size})",
                subtitle = "Know what's Safe at Work vs. Friends Only—plus the crisp formal switch"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        selectedContainerColor = CharcoalInk
                    )
                }
            }
        }

        items(filtered, key = { it.id }, contentType = { "slang" }) { slang ->
            val saved = slang.term.lowercase() in savedTermsLower
            val audioTag = "slang_${slang.id}"

            StudioCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioBadge(
                            text = slang.safetyBadge.uppercase(),
                            backgroundColor = if (slang.workSafe) EmeraldSoft else RoseSoft,
                            contentColor = if (slang.workSafe) EmeraldMastery else RoseSignal
                        )
                        StudioBadge(
                            text = slang.category,
                            backgroundColor = SoftStoneSurface,
                            contentColor = MutedSlate
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == audioTag && isSynthesizing,
                            isPlaying = activeAudioTag == audioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile("${slang.term}. ${slang.exampleSentence}", audioTag = audioTag)
                                }
                            }
                        )
                        BookmarkIconButton(
                            saved = saved,
                            onClick = {
                                viewModel.toggleSavedWord(
                                    wordId = slang.id,
                                    term = slang.term,
                                    category = "SLANG",
                                    phonetic = slang.safetyBadge,
                                    meaning = slang.meaning,
                                    example = slang.exampleSentence
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = slang.term,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = CharcoalInk
                )
                Spacer(Modifier.height(4.dp))
                Text(slang.meaning, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                Spacer(Modifier.height(4.dp))
                Text(slang.hinglishNote, style = MaterialTheme.typography.bodySmall, color = RoyalIndigo)
                Spacer(Modifier.height(8.dp))
                Text("\"${slang.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftStoneSurface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Formal switch:", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Spacer(Modifier.width(4.dp))
                        Text(slang.formalAlternative, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                    }
                }
            }
        }
    }
}
