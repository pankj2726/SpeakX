package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ReadingCatalog
import com.example.model.ReadingStory
import com.example.model.UserProfile
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialCelebrationBurst
import com.example.ui.components.EditorialHeroArtwork
import com.example.ui.components.EditorialReveal
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.EmeraldFill
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.NightHairline
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.RoseFill
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.NightInset
import com.example.ui.theme.NightCard
import com.example.ui.theme.GoldFill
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
        StoryLibraryListView(
            profile = profile,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryLibraryListView(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val stories = remember(selectedCategory) {
        if (selectedCategory == "All") ReadingCatalog.stories
        else ReadingCatalog.stories.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EditorialReveal() {
                StudioCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StudioBadge(
                                text = "Read along \u00b7 Tap words",
                                backgroundColor = LavenderSoft,
                                contentColor = LavenderInk
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Interactive Reading Studio",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap any word for instant English meaning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryMuted
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.img_stories_banner),
                            contentDescription = "Editorial illustration of an open storybook with sparkles",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }
        }

        item {
            StudioSectionHeader(
                title = "Reading & Listening Stories",
                subtitle = "Graded A2–C1 stories · Tap any word for instant ${profile.explanationLangEnum().nativeLabel} help + Gemini HD read-along"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StoryCategories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        selectedContainerColor = IvoryInk,
                        selectedContentColor = NightCard,
                        testTagName = "story_filter_${cat.lowercase()}"
                    )
                }
            }
        }

        items(stories, key = { it.id }, contentType = { "story" }) { story ->
            StudioCard(
                onClick = { viewModel.openStory(story) },
                modifier = Modifier.testTag("story_card_${story.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioBadge(
                            text = story.cefrLevel.code,
                            backgroundColor = LavenderSoft,
                            contentColor = LavenderInk
                        )
                        StudioBadge(
                            text = story.category.uppercase(),
                            backgroundColor = NightInset,
                            contentColor = IvoryMuted
                        )
                        StudioBadge(
                            text = "${story.readMinutes} MIN",
                            backgroundColor = NightInset,
                            contentColor = IvoryInk
                        )
                    }
                    StudioBadge(
                        text = "+${story.xpReward} XP",
                        backgroundColor = EmeraldSoft,
                        contentColor = EmeraldFill
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = story.title,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.headlineSmall,
                    color = IvoryInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = story.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryMuted
                )

                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    story.keyWords.forEach { kw ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NightInset,
                            border = BorderStroke(1.dp, NightHairline)
                        ) {
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun InteractiveStoryReaderView(
    profile: UserProfile,
    story: ReadingStory,
    state: ReadingStudioUiState,
    viewModel: SpeakXViewModel
) {
    BackHandler { viewModel.closeStory() }

    val context = LocalContext.current
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val quizSelections = remember(story.id) { mutableStateMapOf<Int, Int>() }
    var quizXpAwarded by remember(story.id) { mutableStateOf(false) }
    var retellInput by remember(story.id) { mutableStateOf("") }
    var lastContextSentence by remember(story.id) { mutableStateOf(story.paragraphs.firstOrNull().orEmpty()) }

    val keyWordSet = remember(story.id) { story.keyWords.map { it.lowercase() }.toSet() }
    val fullAudioTag = "story_full_${story.id}"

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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = { viewModel.closeStory() },
                        modifier = Modifier.testTag("story_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Story Library",
                            tint = IvoryInk
                        )
                    }
                    Column {
                        Text(
                            text = "${story.cefrLevel.code} · ${story.category} · ${story.readMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = LavenderInk
                        )
                        Text(
                            text = story.title,
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryInk
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                AudioPlayPill(
                    label = "Read Along",
                    isLoading = activeAudioTag == fullAudioTag && isSynthesizing,
                    isPlaying = activeAudioTag == fullAudioTag && isSpeaking,
                    onClick = {
                        if (activeAudioTag == fullAudioTag && (isSpeaking || isSynthesizing)) {
                            viewModel.voiceController.stopSpeaking()
                        } else {
                            viewModel.speakWithProfile(
                                story.paragraphs.joinToString(" "),
                                audioTag = fullAudioTag
                            )
                        }
                    },
                    testTagName = "story_read_along_button"
                )
            }
        }

        // Interactive Hint Banner
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LavenderSoft,
                border = BorderStroke(1.dp, LavenderInk.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = LavenderInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tap any word below for instant ${profile.explanationLangEnum().nativeLabel} meaning, IPA, and 1-tap Review Deck save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryInk
                    )
                }
            }
        }

        // Inline Contextual Word Explanation Panel
        if (state.tappedWord != null) {
            item {
                val explain = state.wordExplain
                val wordTag = "story_word_${state.tappedWord.lowercase()}"
                StudioCard(
                    containerColor = NightCard,
                    borderColor = LavenderInk.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Instant word explainer",
                                style = MaterialTheme.typography.labelSmall,
                                color = LavenderInk
                            )
                            Text(
                                text = explain?.word ?: state.tappedWord,
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                                color = IvoryInk
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissStoryWordExplain() },
                            modifier = Modifier.testTag("story_word_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close word explanation", tint = IvoryMuted)
                        }
                    }

                    if (state.isLookingUpWord) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnthropicSparkMark(sizeDp = 18.dp, tint = LavenderInk, animate = true)
                            Text(
                                text = "Explaining '${state.tappedWord}' in ${profile.explanationLangEnum().nativeLabel}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryMuted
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
                            color = LavenderInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = explain.simpleEnglishMeaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryInk
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NightInset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${profile.explanationLangEnum().nativeLabel}: ${explain.nativeLanguageMeaning}",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryInk,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        if (explain.exampleSentence.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "\"${explain.exampleSentence}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryMuted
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
                            StudioButton(
                                text = "Save to Review Deck",
                                onClick = { viewModel.saveStoryWordToWordbookAndSrs(explain) },
                                icon = Icons.Default.BookmarkAdd,
                                containerColor = EmeraldFill,
                                modifier = Modifier.weight(1f),
                                testTagName = "story_word_save_button"
                            )
                        }
                    }
                }
            }
        }

        // Story Paragraphs with Tap-Any-Word Tokens
        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    story.paragraphs.forEachIndexed { pIndex, paragraph ->
                        val paraAudioTag = "story_${story.id}_p$pIndex"
                        val tokens = remember(paragraph) {
                            paragraph.split(Regex("\\s+")).filter { it.isNotBlank() }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PARAGRAPH ${pIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryMuted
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

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tokens.forEach { rawToken ->
                                    val normalized = rawToken.trim { !it.isLetterOrDigit() && it != '\'' && it != '-' }.lowercase()
                                    val isKeyWord = normalized in keyWordSet
                                    val isTapped = state.tappedWord?.lowercase() == normalized && normalized.isNotBlank()

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isTapped -> LavenderInk.copy(alpha = 0.18f)
                                                    isKeyWord -> LavenderSoft
                                                    else -> NightCard
                                                }
                                            )
                                            .clickable {
                                                lastContextSentence = paragraph
                                                viewModel.lookupStoryWord(rawToken, paragraph)
                                            }
                                            .padding(horizontal = 3.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = rawToken,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (isKeyWord || isTapped) LavenderInk else IvoryInk,
                                            fontWeight = if (isKeyWord || isTapped) FontWeight.SemiBold else FontWeight.Normal,
                                            textDecoration = if (isKeyWord) TextDecoration.Underline else TextDecoration.None
                                        )
                                    }
                                }
                            }
                        }

                        if (pIndex < story.paragraphs.lastIndex) {
                            HorizontalDivider(color = NightHairline)
                        }
                    }
                }
            }
        }

        // Comprehension Check Quiz
        item {
            StudioCard {
                StudioBadge(
                    text = "Comprehension check · +20 XP",
                    backgroundColor = GoldSoft,
                    contentColor = GoldFill
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    story.quiz.forEachIndexed { qIdx, q ->
                        val picked = quizSelections[qIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${qIdx + 1}. ${q.question}",
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryInk
                            )
                            q.options.forEachIndexed { optIdx, optText ->
                                val isCorrect = optIdx == q.correctIndex
                                val bg = when {
                                    picked == null -> NightCard
                                    isCorrect -> EmeraldSoft
                                    picked == optIdx -> RoseSoft
                                    else -> NightCard
                                }
                                val fg = when {
                                    picked == null -> IvoryInk
                                    isCorrect -> EmeraldFill
                                    picked == optIdx -> RoseFill
                                    else -> IvoryMuted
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
                                    borderColor = NightHairline,
                                    testTagName = "story_quiz_${qIdx}_opt_$optIdx"
                                )
                            }
                            if (picked != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (picked == q.correctIndex) EmeraldSoft else GoldSoft.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryInk,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Retell in Your Own Words (Active Production)
        item {
            StudioCard(borderColor = EmeraldFill.copy(alpha = 0.35f)) {
                StudioBadge(
                    text = "ACTIVE RETELL · +${story.xpReward} XP",
                    backgroundColor = EmeraldSoft,
                    contentColor = EmeraldFill
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Retell in Your Own Words",
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryInk
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = story.retellPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryMuted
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
                        containerColor = if (isListening) RoseFill else NightInset,
                        contentColor = if (isListening) NightCard else IvoryInk,
                        borderColor = if (isListening) null else NightHairline,
                        icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        modifier = Modifier.weight(0.42f),
                        testTagName = "story_retell_mic_button"
                    )

                    StudioButton(
                        text = if (state.isGradingRetell) "Grading..." else "Grade Retell",
                        onClick = { viewModel.submitStoryRetell(retellInput) },
                        loading = state.isGradingRetell,
                        enabled = retellInput.isNotBlank() && !state.isGradingRetell,
                        containerColor = LavenderInk,
                        icon = Icons.Default.AutoAwesome,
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
                        shape = RoundedCornerShape(14.dp),
                        color = NightInset,
                        border = BorderStroke(1.dp, NightHairline),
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
                                        text = "COMPREHENSION ${retellResult.comprehensionScore}/100",
                                        backgroundColor = EmeraldSoft,
                                        contentColor = EmeraldFill
                                    )
                                    StudioBadge(
                                        text = "FLUENCY ${retellResult.fluencyScore}/100",
                                        backgroundColor = LavenderSoft,
                                        contentColor = LavenderInk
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
                                        color = EmeraldFill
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
                                    color = IvoryInk
                                )
                            }

                            Text(
                                text = retellResult.feedbackInNativeLang,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryMuted
                            )

                            if (retellResult.keyTakeaway.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldFill,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Added to Review Deck: ${retellResult.keyTakeaway}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldFill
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
