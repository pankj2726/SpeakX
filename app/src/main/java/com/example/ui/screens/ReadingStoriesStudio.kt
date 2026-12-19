package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ReadingCatalog
import com.example.model.ReadingStory
import com.example.model.UserProfile
import com.example.viewmodel.DataState
import com.example.ui.components.SpeakXAcousticMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialCelebrationBurst
import com.example.ui.components.EditorialReveal
import com.example.ui.components.ReadingEditorialBannerArt
import com.example.ui.components.ReadingStudioReaderArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StorySceneArt
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.speakX
import com.example.viewmodel.ReadingStudioUiState
import com.example.viewmodel.SpeakXViewModel

private val StoryCategories = listOf("All", "Everyday", "Workplace", "Travel", "Leadership")

@Composable
fun ToolkitReadingStoriesModule(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val readingState by viewModel.readingState.collectAsStateWithLifecycle()
    val activeStory = readingState.activeStory

    if (activeStory != null) {
        InteractiveStoryReaderView(
            profile = profile,
            story = activeStory,
            state = readingState,
            viewModel = viewModel
        )
    } else {
        StoryLibraryListView(viewModel = viewModel)
    }
}

@Composable
private fun StoryLibraryListView(
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val stories = remember(selectedCategory) {
        if (selectedCategory == "All") ReadingCatalog.stories
        else ReadingCatalog.stories.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EditorialReveal {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reading Studio",
                            style = MaterialTheme.typography.headlineLarge,
                            color = c.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Read, listen and learn English naturally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkMuted
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ReadingStudioReaderArt(sizeDp = 104.dp)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StoryCategories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg,
                        testTagName = "story_filter_${cat.lowercase()}"
                    )
                }
            }
        }

        itemsIndexed(stories, key = { _, item -> item.id }, contentType = { _, _ -> "story" }) { index, story ->
            StudioCard(
                contentPadding = PaddingValues(14.dp),
                onClick = { viewModel.openStory(story) },
                modifier = Modifier.testTag("story_card_${story.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StorySceneArt(
                        category = story.category,
                        index = index,
                        sizeDp = 72.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${story.cefrLevel.code} · ${story.readMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accentInk
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = story.title,
                            fontFamily = InstrumentSerifFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = c.ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = story.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                    }
                    Icon(
                        imageVector = SpeakXIcons.ChevronRight,
                        contentDescription = "Open story ${story.title}",
                        tint = c.inkMuted
                    )
                }
            }
        }
    }
}

/** Screen 14: Reading Story View with architectural hero banner, serif headline, and Read Aloud pill. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveStoryReaderView(
    profile: UserProfile,
    story: ReadingStory,
    state: ReadingStudioUiState,
    viewModel: SpeakXViewModel
) {
    BackHandler {
        viewModel.voiceController.stopSpeaking()
        viewModel.voiceController.stopListening()
        viewModel.closeStory()
    }

    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val savedTermsLower = remember(savedWordsState) {
        (savedWordsState as? DataState.Success)?.data?.map { it.term.lowercase() }?.toSet().orEmpty()
    }

    val quizSelections = remember(story.id) { mutableStateMapOf<Int, Int>() }
    var quizXpAwarded by remember(story.id) { mutableStateOf(false) }
    var retellInput by remember(story.id) { mutableStateOf("") }
    var lastContextSentence by remember(story.id) { mutableStateOf(story.paragraphs.firstOrNull().orEmpty()) }

    val keyWordSet = remember(story.id) { story.keyWords.map { it.lowercase() }.toSet() }
    val fullAudioTag = "story_full_${story.id}"
    var readSpeed by remember(story.id) { mutableStateOf(1.0f) }
    var isSequenceReading by remember(story.id) { mutableStateOf(false) }
    var activeParaHighlight by remember(story.id) { mutableStateOf<Int?>(null) }
    var activeSentenceHighlight by remember(story.id) { mutableStateOf<Int?>(null) }
    val allSentencesByPara = remember(story.id) {
        story.paragraphs.map { p ->
            p.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
        }
    }
    val storyIndex = remember(story.id) {
        ReadingCatalog.stories.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
    }

    // Advance sentence highlight roughly in sync while Read Aloud plays
    androidx.compose.runtime.LaunchedEffect(isSequenceReading, isSpeaking, isSynthesizing, readSpeed) {
        if (!isSequenceReading) {
            activeParaHighlight = null
            activeSentenceHighlight = null
            return@LaunchedEffect
        }
        if (isSynthesizing) {
            activeParaHighlight = 0
            activeSentenceHighlight = 0
            return@LaunchedEffect
        }
        if (isSpeaking) {
            val flat = allSentencesByPara.flatMapIndexed { pIdx, sents ->
                sents.mapIndexed { sIdx, text -> Triple(pIdx, sIdx, text) }
            }
            for ((pIdx, sIdx, text) in flat) {
                if (!isSequenceReading) break
                activeParaHighlight = pIdx
                activeSentenceHighlight = sIdx
                val wordCount = text.split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(3)
                val msPerWord = (360f / readSpeed).toLong()
                kotlinx.coroutines.delay(wordCount * msPerWord)
            }
        } else if (activeAudioTag != fullAudioTag) {
            isSequenceReading = false
            activeParaHighlight = null
            activeSentenceHighlight = null
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                retellInput = if (retellInput.isBlank()) heard else "$retellInput $heard"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen 14 Top Back Row + Editorial Illustration Banner + Title + Read Aloud CTA
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { viewModel.closeStory() },
                        modifier = Modifier.testTag("story_back_button")
                    ) {
                        Icon(
                            imageVector = SpeakXIcons.ArrowBack,
                            contentDescription = "Back to stories",
                            tint = c.ink
                        )
                    }
                    Text(
                        text = "${story.cefrLevel.code} · ${story.readMinutes} min read",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.inkMuted
                    )
                }

                ReadingEditorialBannerArt(
                    category = story.category,
                    index = storyIndex
                )

                Text(
                    text = story.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = c.ink
                )

                Text(
                    text = story.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.inkMuted
                )

                StudioButton(
                    text = when {
                        activeAudioTag == fullAudioTag && isSynthesizing -> "Preparing Audio..."
                        activeAudioTag == fullAudioTag && isSpeaking -> "Stop Reading"
                        else -> "Read Aloud"
                    },
                    onClick = {
                        if (activeAudioTag == fullAudioTag && (isSpeaking || isSynthesizing)) {
                            isSequenceReading = false
                            activeParaHighlight = null
                            activeSentenceHighlight = null
                            viewModel.voiceController.stopSpeaking()
                        } else {
                            isSequenceReading = true
                            viewModel.speakWithProfile(
                                story.paragraphs.joinToString(" "),
                                audioTag = fullAudioTag,
                                speedOverride = readSpeed
                            )
                        }
                    },
                    containerColor = c.primaryActionBg,
                    contentColor = c.primaryActionFg,
                    cornerRadius = 999.dp,
                    testTagName = "story_read_along_button"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pace",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.inkMuted
                    )
                    listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.15f to "1.15×").forEach { (speedVal, label) ->
                        StudioChip(
                            label = label,
                            selected = readSpeed == speedVal,
                            onClick = { readSpeed = speedVal },
                            selectedContainerColor = c.primaryActionBg,
                            selectedContentColor = c.primaryActionFg,
                            testTagName = "story_speed_${label.replace(".", "_")}"
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = SpeakXShape.chip,
                color = c.accentSoft,
                border = BorderStroke(1.dp, c.accentInk.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = SpeakXIcons.MenuBook,
                        contentDescription = null,
                        tint = c.accentInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tap any word below for ${profile.explanationLangEnum().nativeLabel} meaning and 1-tap Review Deck save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.ink
                    )
                }
            }
        }

        if (state.tappedWord != null) {
            item {
                val explain = state.wordExplain
                val wordTag = "story_word_${state.tappedWord.lowercase()}"
                StudioCard(borderColor = c.accentInk.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Instant word explainer",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.accentInk
                            )
                            Text(
                                text = explain?.word ?: state.tappedWord,
                                fontFamily = InstrumentSerifFontFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                color = c.ink
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissStoryWordExplain() },
                            modifier = Modifier.testTag("story_word_close_button")
                        ) {
                            Icon(SpeakXIcons.Close, contentDescription = "Close word explanation", tint = c.inkMuted)
                        }
                    }

                    if (state.isLookingUpWord) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpeakXAcousticMark(sizeDp = 18.dp, tint = c.accentInk, animate = true)
                            Text(
                                text = "Explaining '${state.tappedWord}' in ${profile.explanationLangEnum().nativeLabel}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        WarmParchmentShimmer(lineFractions = listOf(0.42f, 0.92f, 0.74f))
                    } else if (state.wordError != null) {
                        Spacer(Modifier.height(8.dp))
                        StudioErrorBanner(
                            message = state.wordError,
                            onRetry = { viewModel.lookupStoryWord(state.tappedWord, lastContextSentence) }
                        )
                    } else if (explain != null) {
                        Text(
                            text = "${explain.ipa}  ·  ${explain.partOfSpeech}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accentInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = explain.simpleEnglishMeaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = SpeakXShape.chip,
                            color = c.inset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${profile.explanationLangEnum().nativeLabel}: ${explain.nativeLanguageMeaning}",
                                style = MaterialTheme.typography.bodySmall.forText(explain.nativeLanguageMeaning),
                                color = c.ink,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        if (explain.exampleSentence.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "\"${explain.exampleSentence}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AudioPlayPill(
                                label = "Pronounce",
                                isLoading = activeAudioTag == wordTag && isSynthesizing,
                                isPlaying = activeAudioTag == wordTag && isSpeaking,
                                onClick = {
                                    if (activeAudioTag == wordTag && (isSpeaking || isSynthesizing)) {
                                        viewModel.voiceController.stopSpeaking()
                                    } else {
                                        viewModel.speakWithProfile(
                                            "${explain.word}. ${explain.exampleSentence}",
                                            audioTag = wordTag
                                        )
                                    }
                                },
                                testTagName = "story_word_audio_button"
                            )
                            val isWordSaved = explain.word.lowercase() in savedTermsLower
                            StudioButton(
                                text = if (isWordSaved) "Saved to Deck" else "Save to Review Deck",
                                onClick = { viewModel.saveStoryWordToWordbookAndSrs(explain) },
                                enabled = !isWordSaved,
                                icon = if (isWordSaved) SpeakXIcons.Check else SpeakXIcons.BookmarkAdd,
                                containerColor = c.emeraldFill,
                                contentColor = c.onEmerald,
                                modifier = Modifier.weight(1f),
                                testTagName = "story_word_save_button"
                            )
                        }
                    }
                }
            }
        }

        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    story.paragraphs.forEachIndexed { pIndex, paragraph ->
                        val paraAudioTag = "story_${story.id}_p$pIndex"
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Paragraph ${pIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.inkMuted
                                )
                                AudioPlayPill(
                                    label = "Listen",
                                    isLoading = activeAudioTag == paraAudioTag && isSynthesizing,
                                    isPlaying = activeAudioTag == paraAudioTag && isSpeaking,
                                    onClick = {
                                        if (activeAudioTag == paraAudioTag && (isSpeaking || isSynthesizing)) {
                                            viewModel.voiceController.stopSpeaking()
                                        } else {
                                            viewModel.speakWithProfile(paragraph, audioTag = paraAudioTag)
                                        }
                                    }
                                )
                            }

                            val sentences = allSentencesByPara.getOrNull(pIndex).orEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sentences.forEachIndexed { sIdx, sentence ->
                                    val isSentHighlighted = activeParaHighlight == pIndex && activeSentenceHighlight == sIdx
                                    val sentHighlightBg by animateColorAsState(
                                        targetValue = if (isSentHighlighted) c.accentSoft.copy(alpha = 0.85f) else c.card,
                                        animationSpec = tween(durationMillis = 240),
                                        label = "storySentBg_${pIndex}_$sIdx"
                                    )
                                    val sentHighlightBorder by animateColorAsState(
                                        targetValue = if (isSentHighlighted) c.accentInk.copy(alpha = 0.45f) else c.card,
                                        animationSpec = tween(durationMillis = 240),
                                        label = "storySentBorder_${pIndex}_$sIdx"
                                    )
                                    val sentTokens = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }
                                    Surface(
                                        shape = SpeakXShape.badge,
                                        color = sentHighlightBg,
                                        border = BorderStroke(1.dp, sentHighlightBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        FlowRow(
                                            modifier = Modifier.padding(horizontal = if (isSentHighlighted) 6.dp else 0.dp, vertical = if (isSentHighlighted) 4.dp else 0.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            sentTokens.forEach { rawToken ->
                                                val normalized = rawToken.trim { !it.isLetterOrDigit() && it != '\'' && it != '-' }.lowercase()
                                                val isKeyWord = normalized in keyWordSet
                                                val isTapped = state.tappedWord?.lowercase() == normalized && normalized.isNotBlank()

                                                Box(
                                                    modifier = Modifier
                                                        .clip(SpeakXShape.badge)
                                                        .background(
                                                            when {
                                                                isTapped -> c.accentFill.copy(alpha = 0.25f)
                                                                isKeyWord -> c.accentSoft
                                                                else -> androidx.compose.ui.graphics.Color.Transparent
                                                            }
                                                        )
                                                        .clickable {
                                                            lastContextSentence = sentence
                                                            viewModel.lookupStoryWord(rawToken, sentence)
                                                        }
                                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = rawToken,
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = LoraFontFamily),
                                                        color = if (isKeyWord || isTapped) c.accentInk else c.ink,
                                                        fontWeight = if (isKeyWord || isTapped) FontWeight.SemiBold else FontWeight.Normal,
                                                        textDecoration = if (isKeyWord) TextDecoration.Underline else TextDecoration.None
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (pIndex < story.paragraphs.lastIndex) {
                            HorizontalDivider(color = c.hairline)
                        }
                    }
                }
            }
        }

        item {
            StudioCard {
                StudioBadge(
                    text = "Comprehension check · +20 XP",
                    backgroundColor = c.goldSoft,
                    contentColor = c.goldInk
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    story.quiz.forEachIndexed { qIdx, q ->
                        val picked = quizSelections[qIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${qIdx + 1}. ${q.question}",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.ink
                            )
                            q.options.forEachIndexed { optIdx, optText ->
                                val isCorrect = optIdx == q.correctIndex
                                val bg = when {
                                    picked == null -> c.card
                                    isCorrect -> c.emeraldSoft
                                    picked == optIdx -> c.roseSoft
                                    else -> c.card
                                }
                                val fg = when {
                                    picked == null -> c.ink
                                    isCorrect -> c.emeraldInk
                                    picked == optIdx -> c.roseInk
                                    else -> c.inkMuted
                                }
                                StudioButton(
                                    text = optText,
                                    onClick = {
                                        if (picked == null) {
                                            quizSelections[qIdx] = optIdx
                                            val allAnswered = quizSelections.size == story.quiz.size
                                            val allCorrect = story.quiz.indices.all { i ->
                                                quizSelections[i] == story.quiz[i].correctIndex
                                            }
                                            if (allAnswered && allCorrect && !quizXpAwarded) {
                                                quizXpAwarded = true
                                                viewModel.recordToolkitQuizWin(story.title, xp = 20)
                                            }
                                        }
                                    },
                                    containerColor = bg,
                                    contentColor = fg,
                                    borderColor = c.controlBorder,
                                    testTagName = "story_quiz_${qIdx}_opt_$optIdx"
                                )
                            }
                            if (picked != null) {
                                Surface(
                                    shape = SpeakXShape.chip,
                                    color = if (picked == q.correctIndex) c.emeraldSoft else c.goldSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q.explanation,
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

        item {
            StudioCard(borderColor = c.emeraldInk.copy(alpha = 0.35f)) {
                StudioBadge(
                    text = "Active retell · +${story.xpReward} XP",
                    backgroundColor = c.emeraldSoft,
                    contentColor = c.emeraldInk
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Retell in Your Own Words",
                    fontFamily = InstrumentSerifFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = story.retellPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMuted
                )
                Spacer(Modifier.height(12.dp))

                StudioTextField(
                    value = retellInput,
                    onValueChange = { retellInput = it },
                    placeholder = "Speak or type a 2-3 sentence summary in your own words...",
                    minLines = 3,
                    modifier = Modifier.testTag("story_retell_input")
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioButton(
                        text = if (isListening) "Stop Mic" else "Speak",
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
                                        retellInput = if (retellInput.isBlank()) heard else "$retellInput $heard"
                                    }
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        containerColor = if (isListening) c.roseFill else c.inset,
                        contentColor = if (isListening) c.onRose else c.ink,
                        borderColor = if (isListening) null else c.controlBorder,
                        icon = if (isListening) SpeakXIcons.Stop else SpeakXIcons.Mic,
                        modifier = Modifier.weight(0.42f),
                        testTagName = "story_retell_mic_button"
                    )

                    StudioButton(
                        text = if (state.isGradingRetell) "Grading..." else "Grade Retell",
                        onClick = { viewModel.submitStoryRetell(retellInput) },
                        loading = state.isGradingRetell,
                        enabled = retellInput.isNotBlank() && !state.isGradingRetell,
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        icon = SpeakXIcons.Sparkles,
                        modifier = Modifier.weight(0.58f),
                        testTagName = "story_retell_submit_button"
                    )
                }

                if (state.retellError != null) {
                    Spacer(Modifier.height(10.dp))
                    StudioErrorBanner(
                        message = state.retellError,
                        onRetry = { viewModel.submitStoryRetell(retellInput) }
                    )
                }

                val retellResult = state.retellResult
                if (retellResult != null) {
                    val retellAudioTag = "story_retell_model_${story.id}"
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = SpeakXShape.field,
                        color = c.inset,
                        border = BorderStroke(1.dp, c.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudioBadge(
                                        text = "Comprehension ${retellResult.comprehensionScore}/100",
                                        backgroundColor = c.emeraldSoft,
                                        contentColor = c.emeraldInk
                                    )
                                    StudioBadge(
                                        text = "Fluency ${retellResult.fluencyScore}/100",
                                        backgroundColor = c.accentSoft,
                                        contentColor = c.accentInk
                                    )
                                }
                                EditorialCelebrationBurst(sizeDp = 42.dp)
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Polished retell",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.emeraldInk
                                    )
                                    AudioPlayPill(
                                        label = "Hear",
                                        isLoading = activeAudioTag == retellAudioTag && isSynthesizing,
                                        isPlaying = activeAudioTag == retellAudioTag && isSpeaking,
                                        onClick = {
                                            if (activeAudioTag == retellAudioTag && (isSpeaking || isSynthesizing)) {
                                                viewModel.voiceController.stopSpeaking()
                                            } else {
                                                viewModel.speakWithProfile(
                                                    retellResult.improvedRetell,
                                                    audioTag = retellAudioTag
                                                )
                                            }
                                        }
                                    )
                                }
                                Text(
                                    text = retellResult.improvedRetell,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.ink
                                )
                            }

                            Text(
                                text = retellResult.feedbackInNativeLang,
                                style = MaterialTheme.typography.bodySmall.forText(retellResult.feedbackInNativeLang),
                                color = c.inkMuted
                            )

                            if (retellResult.keyTakeaway.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = SpeakXIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = c.emeraldInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Added to Review Deck: ${retellResult.keyTakeaway}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.emeraldInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
