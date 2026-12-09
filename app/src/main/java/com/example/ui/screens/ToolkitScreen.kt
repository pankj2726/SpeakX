package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ToolkitCatalog
import com.example.model.ExplanationLanguage
import com.example.model.TenseAspect
import com.example.model.TenseTimeFrame
import com.example.model.UserProfile
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.components.TenseTimelineVisual
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel

private val ToolkitModules = listOf(
    "Stories",
    "AI Coach",
    "Review Deck",
    "Dictionary",
    "12 Tenses",
    "Pronounce",
    "Idioms",
    "Slangs"
)

@Composable
fun ToolkitScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val selectedModule by viewModel.toolkitModuleSelection.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val savedTermsLower = remember(savedWordsState) {
        (savedWordsState as? DataState.Success)?.data?.map { it.term.lowercase() }?.toSet().orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal 8-Module Studio Switcher
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ToolkitModules.indices.toList(), contentType = { "module" }) { idx ->
                StudioChip(
                    label = ToolkitModules[idx],
                    selected = selectedModule == idx,
                    onClick = { viewModel.selectToolkitModule(idx) },
                    selectedContainerColor = CharcoalInk,
                    selectedContentColor = StudioWhite,
                    testTagName = "toolkit_tab_$idx"
                )
            }
        }

        AnimatedContent(
            targetState = selectedModule,
            transitionSpec = {
                fadeIn(tween(190, easing = FastOutSlowInEasing)).togetherWith(fadeOut(tween(130)))
            },
            label = "toolkitModuleTransition"
        ) { modIdx ->
            when (modIdx) {
                0 -> ToolkitReadingStoriesModule(profile = profile, viewModel = viewModel)
                1 -> ToolkitAiCoachModule(profile = profile, viewModel = viewModel)
                2 -> ToolkitSrsDeckModule(viewModel = viewModel)
                3 -> SmartDictionaryModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                4 -> TensesInteractiveLabModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                5 -> ToolkitPronunciationModule(profile = profile, viewModel = viewModel)
                6 -> ToolkitIdiomsModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                else -> ToolkitSlangsModule(savedTermsLower = savedTermsLower, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartDictionaryModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val state by viewModel.dictionaryState.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var queryInput by rememberSaveable { mutableStateOf(state.query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Smart AI Dictionary",
                subtitle = "Search any English or ${profile.explanationLangEnum().nativeLabel} word for IPA, usage & Gemini HD audio"
            )
        }

        item {
            StudioCard {
                StudioTextField(
                    value = queryInput,
                    onValueChange = { queryInput = it },
                    placeholder = "Type a word, idiom, or Hinglish term (e.g. Prepone, Jugad, Articulate)...",
                    singleLine = true,
                    modifier = Modifier.testTag("dictionary_search_input")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (state.isLoading) "Looking up with Gemini..." else "Look Up Meaning & Audio",
                    onClick = { viewModel.lookupDictionary(queryInput) },
                    loading = state.isLoading,
                    enabled = queryInput.isNotBlank() && !state.isLoading,
                    containerColor = RoyalIndigo,
                    icon = Icons.Default.Search,
                    testTagName = "dictionary_search_button"
                )
                Spacer(Modifier.height(12.dp))
                Text("Quick lookups", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.recentSearches.forEach { term ->
                        StudioChip(
                            label = term,
                            selected = state.entry?.word.equals(term, ignoreCase = true),
                            onClick = {
                                queryInput = term
                                viewModel.lookupDictionary(term)
                            },
                            selectedContainerColor = RoyalIndigo
                        )
                    }
                }
            }
        }

        if (state.error != null) {
            item {
                StudioErrorBanner(
                    message = state.error!!,
                    onRetry = { if (queryInput.isNotBlank()) viewModel.lookupDictionary(queryInput) }
                )
            }
        }

        if (state.isLoading) {
            item {
                StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.25f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnthropicSparkMark(sizeDp = 18.dp, tint = RoyalIndigo, animate = true)
                        Text(
                            text = "Consulting Gemini Dictionary...",
                            style = MaterialTheme.typography.labelMedium,
                            color = CharcoalInk
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    WarmParchmentShimmer(lineFractions = listOf(0.45f, 0.92f, 0.80f, 0.65f))
                }
            }
        }

        val entry = state.entry
        if (entry != null) {
            val saved = entry.word.lowercase() in savedTermsLower
            val wordTag = "dict_${entry.word.lowercase()}"
            val casualTag = "dict_casual_${entry.word.lowercase()}"
            val formalTag = "dict_formal_${entry.word.lowercase()}"

            item {
                StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.3f), elevation = 2.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.word,
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineLarge,
                                color = CharcoalInk
                            )
                            Text(
                                text = "${entry.ipa}  ·  ${entry.partOfSpeech}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalIndigo
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioPlayPill(
                                label = "Hear",
                                isLoading = activeAudioTag == wordTag && isSynthesizing,
                                isPlaying = activeAudioTag == wordTag && isSpeaking,
                                onClick = {
                                    if (activeAudioTag == wordTag && (isSpeaking || isSynthesizing)) {
                                        viewModel.voiceController.stopSpeaking()
                                    } else {
                                        viewModel.speakWithProfile("${entry.word}. ${entry.formalExample}", audioTag = wordTag)
                                    }
                                },
                                testTagName = "dict_play_word"
                            )
                            BookmarkIconButton(
                                saved = saved,
                                onClick = {
                                    viewModel.toggleSavedWord(
                                        wordId = "dict_${entry.word}",
                                        term = entry.word,
                                        category = "WORD",
                                        phonetic = entry.ipa,
                                        meaning = entry.englishDefinition,
                                        example = entry.formalExample
                                    )
                                },
                                testTagName = "dict_save_word"
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(entry.englishDefinition, style = MaterialTheme.typography.bodyLarge, color = CharcoalInk)
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = IndigoSoft, modifier = Modifier.fillMaxWidth()) {
                        val nativeLabel = when (val lang = profile.explanationLangEnum()) {
                            ExplanationLanguage.ENGLISH, ExplanationLanguage.HINGLISH -> "हिन्दी"
                            else -> lang.nativeLabel
                        }
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Hinglish: ${entry.hinglishMeaning}", style = MaterialTheme.typography.bodySmall, color = RoyalIndigo)
                            Text("$nativeLabel: ${entry.hindiMeaning}", style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    ExampleAudioRow(
                        badge = "Casual",
                        sentence = entry.casualExample,
                        audioTag = casualTag,
                        activeAudioTag = activeAudioTag,
                        isSynthesizing = isSynthesizing,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel
                    )
                    Spacer(Modifier.height(8.dp))
                    ExampleAudioRow(
                        badge = "Formal",
                        sentence = entry.formalExample,
                        audioTag = formalTag,
                        activeAudioTag = activeAudioTag,
                        isSynthesizing = isSynthesizing,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel
                    )

                    if (entry.synonyms.isNotEmpty() || entry.antonyms.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        if (entry.synonyms.isNotEmpty()) {
                            Text("Synonyms", style = MaterialTheme.typography.labelSmall, color = EmeraldMastery)
                            Spacer(Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                entry.synonyms.forEach { syn ->
                                    StudioBadge(syn, backgroundColor = EmeraldSoft, contentColor = EmeraldMastery)
                                }
                            }
                        }
                        if (entry.antonyms.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Antonyms", style = MaterialTheme.typography.labelSmall, color = RoseSignal)
                            Spacer(Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                entry.antonyms.forEach { ant ->
                                    StudioBadge(ant, backgroundColor = RoseSoft, contentColor = RoseSignal)
                                }
                            }
                        }
                    }

                    if (entry.usageTip.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberSoft.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Coach Tip: ${entry.usageTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalInk,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        } else if (!state.isLoading) {
            item {
                StudioCard(containerColor = SoftStoneSurface.copy(alpha = 0.6f), elevation = 0.dp) {
                    Text(
                        "Tap any quick lookup chip above or enter any English or Hinglish word to see instant bilingual meanings, casual vs. formal sentences, and Gemini HD pronunciation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun ExampleAudioRow(
    badge: String,
    sentence: String,
    audioTag: String,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftStoneSurface.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Spacer(Modifier.height(2.dp))
                Text(sentence, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
            }
            Spacer(Modifier.width(8.dp))
            AudioPlayPill(
                label = "",
                isLoading = activeAudioTag == audioTag && isSynthesizing,
                isPlaying = activeAudioTag == audioTag && isSpeaking,
                onClick = {
                    if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                        viewModel.voiceController.stopSpeaking()
                    } else {
                        viewModel.speakWithProfile(sentence, audioTag = audioTag)
                    }
                }
            )
        }
    }
}

@Composable
private fun TensesInteractiveLabModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    // Enum persisted by name so the selection survives rotation; restored defensively so a
    // stale saved bundle from an older build cannot crash the screen.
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
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "12 Tenses Interactive Lab",
                subtitle = "Select Time × Aspect to visualize the timeline, formula & Indian-English traps"
            )
        }

        // 3 Time Frames x 4 Aspects Matrix Selector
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
                            selectedContainerColor = RoyalIndigo,
                            testTagName = "tense_aspect_${asp.name.lowercase()}"
                        )
                    }
                }
            }
        }

        // Active Tense Hero + Visual Timeline
        item {
            StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.35f), elevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StudioBadge(
                            text = "${tense.timeFrame.label.uppercase()} · ${tense.aspect.label.uppercase()}",
                            backgroundColor = IndigoSoft,
                            contentColor = RoyalIndigo
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tense.name,
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CharcoalInk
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
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Formula", style = MaterialTheme.typography.labelSmall, color = ObsidianMuted)
                        Spacer(Modifier.height(3.dp))
                        Text(tense.formula, style = MaterialTheme.typography.titleMedium, color = ObsidianInk)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(tense.whenToUse, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = IndigoSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = cueText,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalIndigo,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Audio Examples
        item {
            StudioCard {
                Text("Hear it in action", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tense.examples.forEachIndexed { idx, ex ->
                        ExampleAudioRow(
                            badge = "EXAMPLE ${idx + 1}",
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
                    shape = RoundedCornerShape(12.dp),
                    color = RoseSoft,
                    border = BorderStroke(1.dp, RoseSignal.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Common trap", style = MaterialTheme.typography.labelSmall, color = RoseSignal)
                        Text(tense.commonMistake, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                        Spacer(Modifier.height(6.dp))
                        Text("Crisp fix", style = MaterialTheme.typography.labelSmall, color = EmeraldMastery)
                        Text(tense.correctedForm, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    }
                }
            }
        }

        // Interactive 1-Tap Mini Quiz
        item {
            StudioCard(borderColor = WarmAmber.copy(alpha = 0.35f)) {
                StudioBadge("Quick check · +25 XP", backgroundColor = AmberSoft, contentColor = WarmAmber)
                Spacer(Modifier.height(8.dp))
                Text(tense.miniQuizPrompt, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tense.miniQuizOptions.forEachIndexed { idx, option ->
                        val isCorrect = idx == tense.correctOptionIndex
                        val bg = when {
                            quizChoice == null -> StudioWhite
                            isCorrect -> EmeraldSoft
                            quizChoice == idx -> RoseSoft
                            else -> StudioWhite
                        }
                        val fg = when {
                            quizChoice == null -> CharcoalInk
                            isCorrect -> EmeraldMastery
                            quizChoice == idx -> RoseSignal
                            else -> MutedSlate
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
                            borderColor = HairlineBorder,
                            testTagName = "tense_quiz_opt_$idx"
                        )
                    }
                }
            }
        }
    }
}
