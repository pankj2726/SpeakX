package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ToolkitCatalog
import com.example.model.ExplanationLanguage
import com.example.model.TenseAspect
import com.example.model.TenseTimeFrame
import com.example.model.UserProfile
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.TenseTimelineVisual
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel

@Composable
internal fun TensesInteractiveLabModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var selectedTimeName by rememberSaveable { mutableStateOf(TenseTimeFrame.PRESENT.name) }
    var selectedAspectName by rememberSaveable { mutableStateOf(TenseAspect.SIMPLE.name) }
    val selectedTime = TenseTimeFrame.entries.firstOrNull { it.name == selectedTimeName } ?: TenseTimeFrame.PRESENT
    val selectedAspect = TenseAspect.entries.firstOrNull { it.name == selectedAspectName } ?: TenseAspect.SIMPLE

    val tense = remember(selectedTime, selectedAspect) {
        ToolkitCatalog.all12Tenses.first { it.timeFrame == selectedTime && it.aspect == selectedAspect }
    }

    var quizChoice by remember(tense.id) { mutableStateOf<Int?>(null) }
    val saved = tense.name.lowercase() in savedTermsLower

    val cueText = when (profile.explanationLangEnum()) {
        ExplanationLanguage.HINDI -> tense.hindiCue
        else -> tense.hinglishCue
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "12 Tenses Interactive Lab",
                subtitle = "Select Time × Aspect to visualize the timeline, formula & Indian-English traps"
            )
        }

        item {
            StudioCard(contentPadding = PaddingValues(14.dp)) {
                StudioSegmentedBar(
                    options = TenseTimeFrame.entries.map { it.label },
                    selectedIndex = TenseTimeFrame.entries.indexOf(selectedTime),
                    onSelect = { selectedTimeName = TenseTimeFrame.entries[it].name },
                    testTagPrefix = "tense_time"
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TenseAspect.entries, contentType = { "aspect" }) { asp ->
                        StudioChip(
                            label = asp.label,
                            selected = selectedAspect == asp,
                            onClick = { selectedAspectName = asp.name },
                            testTagName = "tense_aspect_${asp.name.lowercase()}"
                        )
                    }
                }
            }
        }

        item {
            StudioCard(borderColor = c.accentInk.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StudioBadge(
                            text = "${tense.timeFrame.label} · ${tense.aspect.label}",
                            backgroundColor = c.accentSoft,
                            contentColor = c.accentInk
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tense.name,
                            fontFamily = InstrumentSerifFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.ink
                        )
                    }
                    BookmarkIconButton(
                        saved = saved,
                        onClick = {
                            viewModel.toggleSavedWord(
                                wordId = tense.id,
                                term = tense.name,
                                category = "TENSE",
                                phonetic = tense.formula,
                                meaning = tense.whenToUse,
                                example = tense.examples.first()
                            )
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                TenseTimelineVisual(timeFrame = tense.timeFrame, aspect = tense.aspect)
                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = SpeakXShape.chip,
                    color = c.inset,
                    border = BorderStroke(1.dp, c.controlBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Formula", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                        Spacer(Modifier.height(3.dp))
                        Text(tense.formula, style = MaterialTheme.typography.titleMedium, color = c.ink)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(tense.whenToUse, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                Spacer(Modifier.height(6.dp))
                Surface(shape = SpeakXShape.chip, color = c.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = cueText,
                        style = MaterialTheme.typography.bodySmall.forText(cueText),
                        color = c.accentInk,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            StudioCard {
                Text("Hear it in action", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tense.examples.forEachIndexed { idx, ex ->
                        ExampleAudioRow(
                            badge = "Example ${idx + 1}",
                            sentence = ex,
                            audioTag = "tense_${tense.id}_$idx",
                            activeAudioTag = activeAudioTag,
                            isSynthesizing = isSynthesizing,
                            isSpeaking = isSpeaking,
                            viewModel = viewModel
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = SpeakXShape.chip,
                    color = c.roseSoft,
                    border = BorderStroke(1.dp, c.roseInk.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Common trap", style = MaterialTheme.typography.labelSmall, color = c.roseInk)
                        Text(tense.commonMistake, style = MaterialTheme.typography.bodySmall, color = c.ink)
                        Spacer(Modifier.height(6.dp))
                        Text("Crisp fix", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                        Text(tense.correctedForm, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    }
                }
            }
        }

        item {
            StudioCard(borderColor = c.goldInk.copy(alpha = 0.35f)) {
                StudioBadge("Quick check · +25 XP", backgroundColor = c.goldSoft, contentColor = c.goldInk)
                Spacer(Modifier.height(8.dp))
                Text(tense.miniQuizPrompt, style = MaterialTheme.typography.titleSmall, color = c.ink)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tense.miniQuizOptions.forEachIndexed { idx, option ->
                        val isCorrect = idx == tense.correctOptionIndex
                        val bg = when {
                            quizChoice == null -> c.card
                            isCorrect -> c.emeraldSoft
                            quizChoice == idx -> c.roseSoft
                            else -> c.card
                        }
                        val fg = when {
                            quizChoice == null -> c.ink
                            isCorrect -> c.emeraldInk
                            quizChoice == idx -> c.roseInk
                            else -> c.inkMuted
                        }
                        StudioButton(
                            text = option,
                            onClick = {
                                if (quizChoice == null) {
                                    quizChoice = idx
                                    if (isCorrect) {
                                        viewModel.recordToolkitQuizWin(tense.name, xp = 25)
                                    }
                                }
                            },
                            containerColor = bg,
                            contentColor = fg,
                            borderColor = c.controlBorder,
                            testTagName = "tense_quiz_opt_$idx"
                        )
                    }
                }
            }
        }
    }
}
