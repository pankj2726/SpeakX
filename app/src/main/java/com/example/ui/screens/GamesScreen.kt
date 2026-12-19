package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.data.PracticeGradeResult
import com.example.model.EnglishRegister
import com.example.model.GameCategory
import com.example.model.GameType
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialReveal
import com.example.ui.components.PracticeRunnerFlagArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioIconBadge
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GamesScreen(
    viewModel: SpeakXViewModel,
    onNavigateToToolkitModule: (Int) -> Unit = {},
    onOpenSrsReview: () -> Unit = {}
) {
    var activeGame by rememberSaveable { mutableStateOf<GameType?>(null) }

    AnimatedContent(
        targetState = activeGame,
        transitionSpec = { fadeIn(tween(240)).togetherWith(fadeOut(tween(160))) },
        label = "gamesTransition"
    ) { current ->
        if (current == null) {
            GameArcadeHub(
                onSelectGame = { activeGame = it },
                onNavigateToToolkitModule = onNavigateToToolkitModule,
                onOpenSrsReview = onOpenSrsReview
            )
        } else {
            BackHandler {
                viewModel.voiceController.stopSpeaking()
                viewModel.voiceController.stopListening()
                activeGame = null
            }
            ActiveGameShell(
                game = current,
                viewModel = viewModel,
                onExit = {
                    viewModel.voiceController.stopSpeaking()
                    viewModel.voiceController.stopListening()
                    activeGame = null
                }
            )
        }
    }
}

@Composable
private fun GameArcadeHub(
    onSelectGame: (GameType) -> Unit,
    onNavigateToToolkitModule: (Int) -> Unit,
    onOpenSrsReview: () -> Unit
) {
    val c = MaterialTheme.speakX
    var selectedCategory by rememberSaveable { mutableStateOf(GameCategory.ALL) }
    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == GameCategory.ALL) GameType.entries
        else GameType.entries.filter { it.category == selectedCategory }
    }
    val modePills = remember {
        listOf("Games", "Vocabulary", "Translate", "Pronounce", "Review")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen 15 Hero: Grammar Challenge + Runner Flag Illustration + Dark Pill Start Game CTA
        item {
            EditorialReveal(delayMillis = 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Grammar\nChallenge",
                        style = MaterialTheme.typography.displayLarge,
                        color = c.ink,
                        textAlign = TextAlign.Center
                    )
                    PracticeRunnerFlagArt()
                    StudioButton(
                        text = "Start Game",
                        onClick = { onSelectGame(GameType.TENSE_TIME_MACHINE) },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        modifier = Modifier.fillMaxWidth(0.76f),
                        testTagName = "practice_start_game"
                    )
                }
            }
        }

        // Full-pill quick mode switcher (every pill navigates to a real screen/game)
        item {
            EditorialReveal(delayMillis = 60) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(modePills, contentType = { "mode_pill" }) { mode ->
                        StudioChip(
                            label = mode,
                            selected = mode == "Games",
                            onClick = {
                                when (mode) {
                                    "Vocabulary" -> onNavigateToToolkitModule(2)
                                    "Translate" -> onSelectGame(GameType.HINGLISH_RACE)
                                    "Pronounce" -> onNavigateToToolkitModule(6)
                                    "Review" -> onOpenSrsReview()
                                    else -> selectedCategory = GameCategory.ALL
                                }
                            },
                            selectedContainerColor = c.primaryActionBg,
                            selectedContentColor = c.primaryActionFg,
                            testTagName = "practice_mode_${mode.lowercase()}"
                        )
                    }
                }
            }
        }

        item {
            EditorialReveal(delayMillis = 110) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Fluency Arcade",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.ink
                    )
                    Text(
                        text = "Practice, play and build real English skills.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted
                    )
                }
            }
        }

        item {
            EditorialReveal(delayMillis = 150) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCategory.entries, contentType = { "category" }) { cat ->
                        val chipLabel = when (cat) {
                            GameCategory.ALL -> "All"
                            GameCategory.GRAMMAR -> "Grammar"
                            GameCategory.VOCAB -> "Idioms"
                            GameCategory.CONFIDENCE -> "Speaking"
                        }
                        StudioChip(
                            label = chipLabel,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            selectedContainerColor = c.primaryActionBg,
                            selectedContentColor = c.primaryActionFg,
                            testTagName = "game_cat_${cat.name.lowercase()}"
                        )
                    }
                }
            }
        }

        itemsIndexed(filteredGames, key = { _, g -> g.name }, contentType = { _, _ -> "game" }) { idx, game ->
            val (icon, bgTint, fgTint) = when (game) {
                GameType.TENSE_TIME_MACHINE -> Triple(SpeakXIcons.Timer, c.accentSoft, c.accentInk)
                GameType.IDIOM_SLANG_DECODER -> Triple(SpeakXIcons.MenuBook, c.plumSoft, c.plumInk)
                GameType.CONFIDENCE_SPEED_SPEAK -> Triple(SpeakXIcons.RecordVoiceOver, c.emeraldSoft, c.emeraldInk)
                GameType.REGISTER_SORTER -> Triple(SpeakXIcons.Layers, c.skySoft, c.skyInk)
                GameType.HINGLISH_RACE -> Triple(SpeakXIcons.Sparkles, c.goldSoft, c.goldInk)
                GameType.SPOT_MISTAKE -> Triple(SpeakXIcons.Search, c.roseSoft, c.roseInk)
                GameType.SENTENCE_SCRAMBLE -> Triple(SpeakXIcons.Edit, c.accentSoft, c.accentInk)
                GameType.OFFICE_QUEST -> Triple(SpeakXIcons.School, c.inset, c.ink)
            }
            EditorialReveal(delayMillis = (idx * 55).coerceAtMost(330)) {
                StudioCard(
                    containerColor = c.card,
                    borderColor = c.hairline,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onSelectGame(game) },
                    modifier = Modifier.testTag("game_card_${game.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StudioIconBadge(icon = icon, backgroundColor = bgTint, iconTint = fgTint, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = game.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StudioBadge(
                            text = "+${game.xpReward} XP",
                            backgroundColor = c.goldSoft,
                            contentColor = c.goldInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveGameShell(
    game: GameType,
    viewModel: SpeakXViewModel,
    onExit: () -> Unit
) {
    val c = MaterialTheme.speakX
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit, modifier = Modifier.testTag("game_back_button")) {
                Icon(SpeakXIcons.ArrowBack, contentDescription = "Back to Arcade", tint = c.ink)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleLarge, color = c.ink)
                Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            StudioBadge("+${game.xpReward} XP", backgroundColor = c.goldSoft, contentColor = c.goldInk)
        }

        when (game) {
            GameType.TENSE_TIME_MACHINE -> TenseTimeMachineGame(
                viewModel = viewModel,
                onFinish = onExit,
                onShowSummary = { pct, msg, doneCb -> GameSummaryCard(pct, msg, doneCb) }
            )
            GameType.IDIOM_SLANG_DECODER -> IdiomSlangDecoderGame(
                viewModel = viewModel,
                onFinish = onExit,
                onShowSummary = { pct, msg, doneCb -> GameSummaryCard(pct, msg, doneCb) }
            )
            GameType.CONFIDENCE_SPEED_SPEAK -> ConfidenceSpeedSpeakGame(viewModel, onExit)
            GameType.REGISTER_SORTER -> RegisterSorterGame(viewModel, onExit)
            GameType.SENTENCE_SCRAMBLE -> SentenceScrambleGame(viewModel, onExit)
            GameType.SPOT_MISTAKE -> SpotMistakeGame(viewModel, onExit)
            GameType.HINGLISH_RACE -> HinglishRaceGame(viewModel, onExit)
            GameType.OFFICE_QUEST -> OfficeQuestGame(viewModel, onExit)
        }
    }
}

@Composable
private fun RegisterSorterGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
    val c = MaterialTheme.speakX
    val items = remember { CurriculumCatalog.registerSorterBank.shuffled().take(5) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var correct by rememberSaveable { mutableIntStateOf(0) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }

    if (done) {
        GameSummaryCard(
            scorePercent = (correct * 100) / items.size,
            summary = "You sorted $correct / ${items.size} sentences into the right English register.",
            onDone = onFinish
        )
        return
    }

    val current = items[idx]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioProgressBar(progress = (idx + 1).toFloat() / items.size, fillColor = c.accentFill)
        StudioCard(containerColor = c.inset, borderColor = c.hairline) {
            StudioBadge("Round ${idx + 1} / ${items.size}", backgroundColor = c.accentSoft, contentColor = c.accentInk)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.headlineMedium, color = c.ink)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Casual", "Formal", "Business").forEach { cat ->
                StudioButton(
                    text = cat,
                    onClick = {
                        if (feedback == null) {
                            val hit = cat.equals(current.correctCategory, ignoreCase = true)
                            if (hit) correct++
                            feedback = (if (hit) "Spot on! " else "Best match: ${current.correctCategory}. ") + current.hinglishWhy
                        }
                    },
                    containerColor = c.card,
                    contentColor = c.ink,
                    borderColor = c.controlBorder,
                    modifier = Modifier.weight(1f),
                    testTagName = "sorter_${cat.lowercase()}"
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (idx < items.lastIndex) "Next Sentence" else "Claim +45 XP",
                    onClick = {
                        if (idx < items.lastIndex) {
                            idx++
                            feedback = null
                        } else {
                            val pct = (correct * 100) / items.size
                            viewModel.recordGameCompletion(GameType.REGISTER_SORTER.title, EnglishRegister.BUSINESS, pct, GameType.REGISTER_SORTER.xpReward)
                            done = true
                        }
                    },
                    containerColor = c.accentAction,
                    contentColor = c.onAccent
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceScrambleGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
    val c = MaterialTheme.speakX
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val rounds = remember { CurriculumCatalog.sentenceScrambleBank.shuffled().take(4) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var solvedCount by rememberSaveable { mutableIntStateOf(0) }
    val selectedIndices = rememberSaveable(saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })) { mutableStateListOf<Int>() }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }

    if (done) {
        GameSummaryCard(
            scorePercent = (solvedCount * 100) / rounds.size,
            summary = "You assembled $solvedCount / ${rounds.size} crisp natural sentences.",
            onDone = onFinish
        )
        return
    }

    val current = rounds[idx]
    val builtSentence = selectedIndices.joinToString(" ") { current.words[it] }
    val audioTag = "scramble_$idx"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = c.accentFill)
        StudioCard(containerColor = c.accentSoft, borderColor = c.accentInk.copy(alpha = 0.2f), elevation = 0.dp) {
            StudioBadge("Round ${idx + 1}/${rounds.size}", backgroundColor = c.card, contentColor = c.accentInk)
            Spacer(Modifier.height(8.dp))
            Text(current.promptContext, style = MaterialTheme.typography.titleMedium, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text("Hint: ${current.hinglishHint}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }

        StudioCard {
            Text(
                text = builtSentence.ifBlank { "Tap word tiles below in order..." },
                style = MaterialTheme.typography.titleMedium,
                color = if (builtSentence.isBlank()) c.inkMuted else c.ink
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                current.words.forEachIndexed { wordIdx, word ->
                    val used = wordIdx in selectedIndices
                    StudioChip(
                        label = word,
                        selected = used,
                        onClick = {
                            if (feedback == null) {
                                if (used) selectedIndices.remove(wordIdx) else selectedIndices.add(wordIdx)
                            }
                        },
                        selectedContainerColor = c.accentFill,
                        selectedContentColor = c.onAccent
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioButton(
                    text = "Reset",
                    onClick = { selectedIndices.clear(); feedback = null },
                    containerColor = c.inset,
                    contentColor = c.ink,
                    borderColor = c.hairline,
                    icon = SpeakXIcons.Refresh,
                    modifier = Modifier.weight(1f)
                )
                StudioButton(
                    text = "Check Order",
                    onClick = {
                        val isMatch = builtSentence.equals(current.targetSentence, ignoreCase = true)
                        if (isMatch) solvedCount++
                        feedback = if (isMatch) "Spot on! \"${current.targetSentence}\"" else "Ideal order: \"${current.targetSentence}\""
                    },
                    enabled = selectedIndices.size == current.words.size && feedback == null,
                    containerColor = c.emeraldFill,
                    contentColor = c.onEmerald,
                    icon = SpeakXIcons.CheckCircle,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = c.ink, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    AudioPlayPill(
                        label = "Hear",
                        isLoading = activeAudioTag == audioTag && isSynthesizing,
                        isPlaying = activeAudioTag == audioTag && isSpeaking,
                        onClick = {
                            if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                viewModel.voiceController.stopSpeaking()
                            } else {
                                viewModel.speakWithProfile(current.targetSentence, audioTag = audioTag)
                            }
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (idx < rounds.lastIndex) "Next Scramble" else "Claim +45 XP",
                    onClick = {
                        if (idx < rounds.lastIndex) {
                            idx++
                            selectedIndices.clear()
                            feedback = null
                        } else {
                            viewModel.recordGameCompletion(GameType.SENTENCE_SCRAMBLE.title, EnglishRegister.INDIAN_TO_STANDARD, (solvedCount * 100) / rounds.size, GameType.SENTENCE_SCRAMBLE.xpReward)
                            done = true
                        }
                    },
                    containerColor = c.accentAction,
                    contentColor = c.onAccent
                )
            }
        }
    }
}

@Composable
private fun SpotMistakeGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
    val c = MaterialTheme.speakX
    val rounds = remember { CurriculumCatalog.spotMistakeBank.shuffled().take(4) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var hits by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }

    if (done) {
        GameSummaryCard(
            scorePercent = (hits * 100) / rounds.size,
            summary = "You spotted $hits / ${rounds.size} grammar & Indianism slips.",
            onDone = onFinish
        )
        return
    }

    val current = rounds[idx]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = c.roseFill)
        StudioCard(containerColor = c.inset, borderColor = c.hairline) {
            StudioBadge("Tap the flawed part · ${idx + 1}/${rounds.size}", backgroundColor = c.roseSoft, contentColor = c.roseInk)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.titleLarge, color = c.ink)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            current.segments.forEachIndexed { segIdx, seg ->
                val bg = when {
                    picked == null -> c.card
                    segIdx == current.wrongIndex -> c.emeraldSoft
                    segIdx == picked -> c.roseSoft
                    else -> c.card
                }
                val fg = when {
                    picked == null -> c.ink
                    segIdx == current.wrongIndex -> c.emeraldInk
                    segIdx == picked -> c.roseInk
                    else -> c.inkMuted
                }
                StudioButton(
                    text = seg,
                    onClick = {
                        if (picked == null) {
                            picked = segIdx
                            if (segIdx == current.wrongIndex) hits++
                        }
                    },
                    containerColor = bg,
                    contentColor = fg,
                    borderColor = c.controlBorder
                )
            }
        }

        if (picked != null) {
            StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                val ok = picked == current.wrongIndex
                Text(
                    if (ok) "Sharp eyes! Fix → \"${current.correctedSegment}\"" else "Slip: \"${current.segments[current.wrongIndex]}\" → \"${current.correctedSegment}\"",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(current.hinglishWhy, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (idx < rounds.lastIndex) "Next Sentence" else "Claim +50 XP",
                    onClick = {
                        if (idx < rounds.lastIndex) {
                            idx++
                            picked = null
                        } else {
                            viewModel.recordGameCompletion(GameType.SPOT_MISTAKE.title, EnglishRegister.INDIAN_TO_STANDARD, (hits * 100) / rounds.size, GameType.SPOT_MISTAKE.xpReward)
                            done = true
                        }
                    },
                    containerColor = c.accentAction,
                    contentColor = c.onAccent
                )
            }
        }
    }
}

@Composable
private fun HinglishRaceGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
    val c = MaterialTheme.speakX
    val scope = rememberCoroutineScope()
    val items = remember { CurriculumCatalog.hinglishRaceBank.shuffled().take(3) }
    var idx by rememberSaveable { mutableIntStateOf(0) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(60) }
    var answer by remember(idx) { mutableStateOf("") }
    var grading by rememberSaveable { mutableStateOf(false) }
    var gradeResult by remember(idx) { mutableStateOf<PracticeGradeResult?>(null) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var totalScore by rememberSaveable { mutableIntStateOf(0) }
    var completedCount by rememberSaveable { mutableIntStateOf(0) }
    var done by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(done) {
        while (!done && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (!done && secondsLeft == 0) {
            val avg = if (completedCount > 0) totalScore / completedCount else 0
            if (completedCount > 0) {
                viewModel.recordGameCompletion(GameType.HINGLISH_RACE.title, EnglishRegister.INDIAN_TO_STANDARD, avg, GameType.HINGLISH_RACE.xpReward)
            }
            done = true
        }
    }

    if (done) {
        val avg = if (completedCount > 0) totalScore / completedCount else 0
        GameSummaryCard(
            scorePercent = avg,
            summary = if (completedCount > 0) {
                "You translated $completedCount Hinglish prompts with $avg% naturalness."
            } else {
                "Time's up — no prompts answered yet. Try again to earn XP!"
            },
            onDone = onFinish
        )
        return
    }

    val current = items[idx]
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBadge("Prompt ${idx + 1}/${items.size} · ${current.targetRegister.shortLabel}", backgroundColor = c.accentSoft, contentColor = c.accentInk)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(SpeakXIcons.Timer, contentDescription = "Time left", tint = c.roseInk)
                    Spacer(Modifier.width(4.dp))
                    Text("${secondsLeft}s", style = MaterialTheme.typography.titleMedium, color = c.ink)
                }
            }
        }
        item {
            StudioCard(containerColor = c.inset, borderColor = c.hairline) {
                Text("Translate naturally into ${current.targetRegister.title}", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                Spacer(Modifier.height(8.dp))
                Text("\"${current.hinglishPrompt}\"", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            }
        }
        item {
            StudioCard {
                StudioTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    placeholder = "Your natural English translation...",
                    minLines = 2,
                    modifier = Modifier.testTag("hinglish_race_input")
                )
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (grading) "Gemini Scoring..." else "Submit Translation",
                    onClick = {
                        scope.launch {
                            grading = true
                            errorMsg = null
                            viewModel.evaluateGameTextResponse(
                                register = current.targetRegister,
                                promptText = "Translate this Hinglish naturally into ${current.targetRegister.title}: ${current.hinglishPrompt}",
                                learnerAnswer = answer
                            ).onSuccess { res ->
                                gradeResult = res
                                totalScore += res.score
                                completedCount++
                            }.onFailure { err ->
                                errorMsg = err.localizedMessage ?: "Grading failed."
                            }
                            grading = false
                        }
                    },
                    enabled = answer.isNotBlank() && !grading && gradeResult == null,
                    loading = grading,
                    containerColor = c.accentAction,
                    contentColor = c.onAccent
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = gradeResult
        if (res != null) {
            item {
                StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                    StudioBadge("Score ${res.score}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                    Spacer(Modifier.height(8.dp))
                    Text("Polished version: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    Spacer(Modifier.height(10.dp))
                    StudioButton(
                        text = if (idx < items.lastIndex) "Next Prompt" else "Finish & Claim +60 XP",
                        onClick = {
                            if (idx < items.lastIndex) {
                                idx++
                            } else {
                                val avg = if (completedCount > 0) totalScore / completedCount else 0
                                if (completedCount > 0) {
                                    viewModel.recordGameCompletion(GameType.HINGLISH_RACE.title, current.targetRegister, avg, GameType.HINGLISH_RACE.xpReward)
                                }
                                done = true
                            }
                        },
                        containerColor = c.accentAction,
                        contentColor = c.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficeQuestGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
    val c = MaterialTheme.speakX
    val scope = rememberCoroutineScope()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var selectedQuest by rememberSaveable { mutableStateOf(CurriculumCatalog.officeQuests.first()) }
    var responseText by remember(selectedQuest.id) { mutableStateOf("") }
    var grading by rememberSaveable { mutableStateOf(false) }
    var result by remember(selectedQuest.id) { mutableStateOf<PracticeGradeResult?>(null) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    val tag = "quest_${selectedQuest.id}"
    val loadingAudio = activeAudioTag == tag && isSynthesizing
    val playingAudio = activeAudioTag == tag && isSpeaking

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurriculumCatalog.officeQuests.forEach { quest ->
                    StudioChip(
                        label = quest.title.substringBefore(" "),
                        selected = selectedQuest.id == quest.id,
                        onClick = { selectedQuest = quest },
                        selectedContainerColor = c.accentFill,
                        selectedContentColor = c.onAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            StudioCard(containerColor = c.inset, borderColor = c.hairline) {
                StudioBadge("Role-play · ${selectedQuest.roleLabel}", backgroundColor = c.accentSoft, contentColor = c.accentInk)
                Spacer(Modifier.height(10.dp))
                Text(selectedQuest.title, style = MaterialTheme.typography.titleLarge, color = c.ink)
                Spacer(Modifier.height(6.dp))
                Text("\"${selectedQuest.openingLine}\"", style = MaterialTheme.typography.bodyLarge, color = c.inkMuted)
                Spacer(Modifier.height(10.dp))
                StudioBadge("Mission · ${selectedQuest.objective}", backgroundColor = c.card, contentColor = c.ink)
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (loadingAudio) "Generating Gemini Voice..." else if (playingAudio) "Stop Audio" else "Hear ${selectedQuest.roleLabel}",
                    onClick = {
                        if (playingAudio || loadingAudio) viewModel.voiceController.stopSpeaking()
                        else viewModel.speakWithProfile(selectedQuest.openingLine, audioTag = tag)
                    },
                    loading = loadingAudio,
                    containerColor = c.card,
                    contentColor = c.ink,
                    borderColor = c.controlBorder,
                    icon = if (playingAudio) SpeakXIcons.Stop else SpeakXIcons.Play
                )
            }
        }
        item {
            StudioCard {
                StudioTextField(
                    value = responseText,
                    onValueChange = { responseText = it },
                    placeholder = "Deliver your polished workplace reply...",
                    minLines = 3,
                    modifier = Modifier.testTag("office_quest_input")
                )
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (grading) "Evaluating Quest..." else "Deliver Response (+75 XP)",
                    onClick = {
                        scope.launch {
                            grading = true
                            errorMsg = null
                            viewModel.evaluateGameTextResponse(
                                register = selectedQuest.register,
                                promptText = "Office Role-play (${selectedQuest.title}): ${selectedQuest.roleLabel} says '${selectedQuest.openingLine}'. Objective: ${selectedQuest.objective}",
                                learnerAnswer = responseText
                            ).onSuccess { res ->
                                result = res
                                viewModel.recordGameCompletion("Office Quest: ${selectedQuest.title}", selectedQuest.register, res.score, GameType.OFFICE_QUEST.xpReward)
                            }.onFailure { err ->
                                errorMsg = err.localizedMessage ?: "Quest evaluation failed."
                            }
                            grading = false
                        }
                    },
                    enabled = responseText.isNotBlank() && !grading,
                    loading = grading,
                    containerColor = c.emeraldFill,
                    contentColor = c.onEmerald,
                    icon = SpeakXIcons.CheckCircle
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = result
        if (res != null) {
            item {
                StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                    StudioBadge("Quest score · ${res.score}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                    Spacer(Modifier.height(8.dp))
                    Text("Executive upgrade", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Text(res.improvedSentence, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = c.ink)
                    Spacer(Modifier.height(12.dp))
                    StudioButton(
                        text = "Back to Fluency Arcade",
                        onClick = onFinish,
                        containerColor = c.accentAction,
                        contentColor = c.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun GameSummaryCard(
    scorePercent: Int,
    summary: String,
    onDone: () -> Unit
) {
    val c = MaterialTheme.speakX
    StudioCard(containerColor = c.inset, borderColor = c.hairline) {
        StudioBadge("Game cleared", backgroundColor = c.emeraldSoft, contentColor = c.emeraldInk)
        Spacer(Modifier.height(10.dp))
        Text("$scorePercent% Accuracy", style = MaterialTheme.typography.displayLarge, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text(summary, style = MaterialTheme.typography.bodyLarge, color = c.inkMuted)
        Spacer(Modifier.height(16.dp))
        StudioButton(
            text = "Back to Arcade",
            onClick = onDone,
            containerColor = c.accentAction,
            contentColor = c.onAccent
        )
    }
}
