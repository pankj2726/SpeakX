package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.SpeakXAcousticMark
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel

/** Screen 12: Vocabulary Builder ("New Word") + Gemini Smart Dictionary. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmartDictionaryModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val state by viewModel.dictionaryState.collectAsStateWithLifecycle()
    val wordOfDayState by viewModel.wordOfDayState.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var queryInput by rememberSaveable { mutableStateOf(state.query) }

    val activeEntry = state.entry
    val wotd = wordOfDayState.word
    val displayWord = activeEntry?.word ?: wotd.word
    val displayIpa = activeEntry?.ipa ?: wotd.ipa
    val displayMeaning = activeEntry?.englishDefinition ?: wotd.meaningEnglish
    val displayNativeNote = when {
        activeEntry != null -> when (profile.explanationLangEnum()) {
            ExplanationLanguage.ENGLISH -> activeEntry.usageTip.ifBlank { activeEntry.synonyms.take(3).joinToString(", ") }
            ExplanationLanguage.HINGLISH -> activeEntry.hinglishMeaning
            else -> activeEntry.hindiMeaning
        }
        profile.explanationLangEnum() == ExplanationLanguage.HINDI -> wotd.meaningHindi
        profile.explanationLangEnum() == ExplanationLanguage.ENGLISH -> wotd.synonymTip
        else -> wotd.meaningHinglish
    }
    val displayExample = activeEntry?.formalExample ?: wotd.exampleSentence
    val isSaved = displayWord.lowercase() in savedTermsLower
    val wordTag = "dict_${displayWord.lowercase()}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen 12: Centered "New Word" headline
        item {
            Text(
                text = "New Word",
                style = MaterialTheme.typography.headlineLarge,
                color = c.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Screen 12: Elevated Vocabulary Card (Headword + IPA + Speaker + Refresh + Divider + Meaning)
        item {
            val reducedMotion = prefersReducedMotion()
            AnimatedContent(
                targetState = Triple(displayWord, displayIpa, displayMeaning),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                    } else {
                        (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.94f) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 16 })
                            .togetherWith(
                                fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                    scaleOut(tween(170, easing = FastOutSlowInEasing), targetScale = 0.96f)
                            )
                    }
                },
                label = "vocabCardCrossfade"
            ) { (wordText, ipaText, meaningText) ->
                StudioCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wordText,
                                fontFamily = InstrumentSerifFontFamily,
                                style = MaterialTheme.typography.displayLarge,
                                color = c.ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = ipaText,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.inkMuted
                                )
                                IconButton(
                                    onClick = {
                                        if (activeAudioTag == wordTag && (isSpeaking || isSynthesizing)) {
                                            viewModel.voiceController.stopSpeaking()
                                        } else {
                                            viewModel.speakWithProfile("$wordText. $displayExample", audioTag = wordTag)
                                        }
                                    },
                                    modifier = Modifier.testTag("dict_play_word")
                                ) {
                                    Icon(
                                        imageVector = if (activeAudioTag == wordTag && isSpeaking) SpeakXIcons.Stop else SpeakXIcons.VolumeUp,
                                        contentDescription = "Hear pronunciation of $wordText",
                                        tint = c.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { viewModel.stepWordOfTheDay(1) },
                            modifier = Modifier.testTag("dict_refresh_word")
                        ) {
                            Icon(
                                imageVector = SpeakXIcons.Refresh,
                                contentDescription = "Next vocabulary word",
                                tint = c.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = c.hairline)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Meaning: $meaningText",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.ink
                    )
                    if (displayNativeNote.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = displayNativeNote,
                            style = MaterialTheme.typography.bodySmall.forText(displayNativeNote),
                            color = c.inkMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            StudioButton(
                text = if (isSaved) "Saved to Notebook" else "Add to Notebook",
                onClick = {
                    viewModel.toggleSavedWord(
                        wordId = "dict_${displayWord.lowercase()}",
                        term = displayWord,
                        category = "WORD",
                        phonetic = displayIpa,
                        meaning = displayMeaning,
                        example = displayExample
                    )
                },
                containerColor = if (isSaved) c.emeraldSoft else c.inset,
                contentColor = if (isSaved) c.emeraldInk else c.ink,
                borderColor = if (isSaved) c.emeraldInk.copy(alpha = 0.4f) else c.hairline,
                cornerRadius = 999.dp,
                icon = if (isSaved) SpeakXIcons.BookmarkFilled else SpeakXIcons.BookmarkAdd,
                testTagName = "dict_save_word"
            )
        }

        // Smart Gemini Search Box
        item {
            StudioCard(contentPadding = PaddingValues(16.dp)) {
                Text("Look up any word or Hinglish phrase", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                Spacer(Modifier.height(8.dp))
                StudioTextField(
                    value = queryInput,
                    onValueChange = { queryInput = it },
                    placeholder = "Search (e.g. opportunity, prepone, articulate)...",
                    singleLine = true,
                    imeAction = ImeAction.Search,
                    onImeAction = {
                        if (queryInput.isNotBlank() && !state.isLoading) {
                            viewModel.lookupDictionary(queryInput)
                        }
                    },
                    modifier = Modifier.testTag("dictionary_search_input")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (state.isLoading) "Looking up..." else "Search Meaning & Audio",
                    onClick = { viewModel.lookupDictionary(queryInput) },
                    loading = state.isLoading,
                    enabled = queryInput.isNotBlank() && !state.isLoading,
                    containerColor = c.primaryActionBg,
                    contentColor = c.primaryActionFg,
                    icon = SpeakXIcons.Search,
                    testTagName = "dictionary_search_button"
                )
                Spacer(Modifier.height(12.dp))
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
                            }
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
                StudioCard(borderColor = c.accentInk.copy(alpha = 0.25f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeakXAcousticMark(sizeDp = 18.dp, tint = c.accentInk, animate = true)
                        Text(
                            text = "Consulting Gemini Dictionary...",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.ink
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    WarmParchmentShimmer(lineFractions = listOf(0.45f, 0.92f, 0.80f))
                }
            }
        }

        if (activeEntry != null) {
            val casualTag = "dict_casual_${activeEntry.word.lowercase()}"
            val formalTag = "dict_formal_${activeEntry.word.lowercase()}"
            item {
                StudioCard {
                    Text("Real-life examples", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    ExampleAudioRow(
                        badge = "Casual",
                        sentence = activeEntry.casualExample,
                        audioTag = casualTag,
                        activeAudioTag = activeAudioTag,
                        isSynthesizing = isSynthesizing,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel
                    )
                    Spacer(Modifier.height(8.dp))
                    ExampleAudioRow(
                        badge = "Formal",
                        sentence = activeEntry.formalExample,
                        audioTag = formalTag,
                        activeAudioTag = activeAudioTag,
                        isSynthesizing = isSynthesizing,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel
                    )

                    if (activeEntry.synonyms.isNotEmpty() || activeEntry.antonyms.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        if (activeEntry.synonyms.isNotEmpty()) {
                            Text("Synonyms", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                            Spacer(Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activeEntry.synonyms.forEach { syn ->
                                    StudioBadge(syn, backgroundColor = c.emeraldSoft, contentColor = c.emeraldInk)
                                }
                            }
                        }
                        if (activeEntry.antonyms.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Antonyms", style = MaterialTheme.typography.labelSmall, color = c.roseInk)
                            Spacer(Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activeEntry.antonyms.forEach { ant ->
                                    StudioBadge(ant, backgroundColor = c.roseSoft, contentColor = c.roseInk)
                                }
                            }
                        }
                    }

                    if (activeEntry.usageTip.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = SpeakXShape.chip,
                            color = c.goldSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Coach Tip: ${activeEntry.usageTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.ink,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExampleAudioRow(
    badge: String,
    sentence: String,
    audioTag: String,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    Surface(
        shape = SpeakXShape.chip,
        color = c.inset,
        border = BorderStroke(1.dp, c.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                Spacer(Modifier.height(2.dp))
                Text(sentence, style = MaterialTheme.typography.bodyMedium, color = c.ink)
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
