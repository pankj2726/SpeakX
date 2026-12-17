package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.data.PracticeGradeResult
import com.example.model.EnglishRegister
import com.example.model.GameCategory
import com.example.model.GameType
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioIconBadge
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.theme.ButterSoft
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.Ink
import com.example.ui.theme.ClayFill
import com.example.ui.theme.SageFill
import com.example.ui.theme.SageSoft
import com.example.ui.theme.Hairline
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.Page
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.RoseFill
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.MistFill
import com.example.ui.theme.MistSoft
import com.example.ui.theme.Inset
import com.example.ui.theme.Panel
import com.example.ui.theme.ButterFill
import com.example.R
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GamesScreen(
    viewModel: SpeakXViewModel
) {
    var activeGame by rememberSaveable { mutableStateOf<GameType?>(null) }

    AnimatedContent(
        targetState = activeGame,
        transitionSpec = { fadeIn(tween(210)).togetherWith(fadeOut(tween(150))) },
        label = "gamesTransition"
    ) { current ->
        if (current == null) {
            GameArcadeHub(onSelectGame = { activeGame = it })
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
private fun GameArcadeHub(onSelectGame: (GameType) -> Unit) {
    var selectedCategory by rememberSaveable { mutableStateOf(GameCategory.ALL) }
    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == GameCategory.ALL) GameType.entries
        else GameType.entries.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Arcade hero — trophy art with the editorial serif headline.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_arcade_trophy),
                    contentDescription = "Editorial illustration of a golden trophy",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Page.copy(alpha = 0.92f),
                                    Page.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = "Fluency Arcade",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Ink
                    )
                    Text(
                        text = "(8 Games)",
                        style = MaterialTheme.typography.headlineMedium.copy(fontStyle = FontStyle.Italic),
                        color = LavenderInk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Master tenses, idioms, register & hesitation-free speaking through play",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        modifier = Modifier.widthIn(max = 240.dp)
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCategory.entries, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        selectedContainerColor = Ink,
                        testTagName = "game_cat_${cat.name.lowercase()}"
                    )
                }
            }
        }
        items(filteredGames, key = { it.name }, contentType = { "game" }) { game ->
            val (icon, bgTint, fgTint) = when (game) {
                GameType.TENSE_TIME_MACHINE -> Triple(Icons.Default.AccessTime, LavenderSoft, LavenderInk)
                GameType.IDIOM_SLANG_DECODER -> Triple(Icons.Default.Forum, ClaySoft, ClayFill)
                GameType.CONFIDENCE_SPEED_SPEAK -> Triple(Icons.Default.RecordVoiceOver, SageSoft, SageFill)
                GameType.REGISTER_SORTER -> Triple(Icons.Default.Style, MistSoft, MistFill)
                GameType.HINGLISH_RACE -> Triple(Icons.Default.Bolt, ButterSoft, ButterFill)
                GameType.SPOT_MISTAKE -> Triple(Icons.Default.FindInPage, RoseSoft, RoseFill)
                GameType.SENTENCE_SCRAMBLE -> Triple(Icons.Default.SortByAlpha, LavenderSoft, LavenderInk)
                GameType.OFFICE_QUEST -> Triple(Icons.Default.BusinessCenter, Inset, Ink)
            }
            StudioCard(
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioBadge(game.badge, backgroundColor = bgTint, contentColor = fgTint)
                            StudioBadge("+${game.xpReward} XP", backgroundColor = ButterSoft, contentColor = ButterInk)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(game.title, style = MaterialTheme.typography.titleMedium, color = Ink)
                        Spacer(Modifier.height(2.dp))
                        Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Play ${game.title}",
                        tint = LavenderInk
                    )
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Arcade", tint = Ink)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleLarge, color = Ink)
                Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            StudioBadge("+${game.xpReward} XP", backgroundColor = ButterSoft, contentColor = ButterInk)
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
        StudioProgressBar(progress = (idx + 1).toFloat() / items.size, fillColor = LavenderInk)
        StudioCard(containerColor = Page, borderColor = Page) {
            StudioBadge("ROUND ${idx + 1} / ${items.size}", backgroundColor = LavenderInk, contentColor = InkOnFill)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.headlineMedium, color = Ink)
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
                    containerColor = Panel,
                    contentColor = Ink,
                    borderColor = Hairline,
                    modifier = Modifier.weight(1f),
                    testTagName = "sorter_${cat.lowercase()}"
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = SageSoft, borderColor = SageFill.copy(alpha = 0.3f)) {
                Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = Ink)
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
                    containerColor = LavenderInk
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceScrambleGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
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
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = LavenderInk)
        StudioCard(containerColor = LavenderSoft, borderColor = LavenderInk.copy(alpha = 0.2f), elevation = 0.dp) {
            StudioBadge("ROUND ${idx + 1}/${rounds.size}", backgroundColor = Panel, contentColor = LavenderInk)
            Spacer(Modifier.height(8.dp))
            Text(current.promptContext, style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text("Hint: ${current.hinglishHint}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }

        StudioCard {
            Text(
                text = builtSentence.ifBlank { "Tap word tiles below in order..." },
                style = MaterialTheme.typography.titleMedium,
                color = if (builtSentence.isBlank()) InkMuted else Ink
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
                        selectedContainerColor = LavenderInk
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioButton(
                    text = "Reset",
                    onClick = { selectedIndices.clear(); feedback = null },
                    containerColor = Inset,
                    contentColor = Ink,
                    borderColor = Hairline,
                    icon = Icons.Default.Refresh,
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
                    containerColor = SageFill,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = SageSoft, borderColor = SageFill.copy(alpha = 0.3f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = Ink, modifier = Modifier.weight(1f))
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
                    containerColor = LavenderInk
                )
            }
        }
    }
}

@Composable
private fun SpotMistakeGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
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
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = RoseFill)
        StudioCard(containerColor = Page, borderColor = Page) {
            StudioBadge("TAP THE FLAWED PART · ${idx + 1}/${rounds.size}", backgroundColor = RoseFill, contentColor = InkOnFill)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.titleLarge, color = Ink)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            current.segments.forEachIndexed { segIdx, seg ->
                val bg = when {
                    picked == null -> Panel
                    segIdx == current.wrongIndex -> SageSoft
                    segIdx == picked -> RoseSoft
                    else -> Panel
                }
                val fg = when {
                    picked == null -> Ink
                    segIdx == current.wrongIndex -> SageFill
                    segIdx == picked -> RoseFill
                    else -> InkMuted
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
                    borderColor = Hairline
                )
            }
        }

        if (picked != null) {
            StudioCard(containerColor = SageSoft, borderColor = SageFill.copy(alpha = 0.3f)) {
                val ok = picked == current.wrongIndex
                Text(
                    if (ok) "Sharp eyes! Fix → \"${current.correctedSegment}\"" else "Slip: \"${current.segments[current.wrongIndex]}\" → \"${current.correctedSegment}\"",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                Text(current.hinglishWhy, style = MaterialTheme.typography.bodySmall, color = InkMuted)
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
                    containerColor = LavenderInk
                )
            }
        }
    }
}

@Composable
private fun HinglishRaceGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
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
            val avg = if (completedCount > 0) totalScore / completedCount else 60
            viewModel.recordGameCompletion(GameType.HINGLISH_RACE.title, EnglishRegister.INDIAN_TO_STANDARD, avg, GameType.HINGLISH_RACE.xpReward)
            done = true
        }
    }

    if (done) {
        val avg = if (completedCount > 0) totalScore / completedCount else 60
        GameSummaryCard(
            scorePercent = avg,
            summary = "You translated $completedCount Hinglish prompts with $avg% naturalness.",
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
                StudioBadge("PROMPT ${idx + 1}/${items.size} · ${current.targetRegister.shortLabel}", backgroundColor = LavenderSoft, contentColor = LavenderInk)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = "Time left", tint = RoseFill)
                    Spacer(Modifier.width(4.dp))
                    Text("${secondsLeft}s", style = MaterialTheme.typography.titleMedium, color = Ink)
                }
            }
        }
        item {
            StudioCard(containerColor = Page, borderColor = Page) {
                Text("Translate naturally into ${current.targetRegister.title}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Spacer(Modifier.height(8.dp))
                Text("\"${current.hinglishPrompt}\"", style = MaterialTheme.typography.headlineMedium, color = Ink)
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
                    containerColor = LavenderInk
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = gradeResult
        if (res != null) {
            item {
                StudioCard(containerColor = SageSoft, borderColor = SageFill.copy(alpha = 0.3f)) {
                    StudioBadge("SCORE ${res.score}/100", backgroundColor = SageFill, contentColor = InkOnFill)
                    Spacer(Modifier.height(8.dp))
                    Text("Polished version: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Spacer(Modifier.height(10.dp))
                    StudioButton(
                        text = if (idx < items.lastIndex) "Next Prompt" else "Finish & Claim +60 XP",
                        onClick = {
                            if (idx < items.lastIndex) {
                                idx++
                            } else {
                                val avg = if (completedCount > 0) totalScore / completedCount else 75
                                viewModel.recordGameCompletion(GameType.HINGLISH_RACE.title, current.targetRegister, avg, GameType.HINGLISH_RACE.xpReward)
                                done = true
                            }
                        },
                        containerColor = LavenderInk
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficeQuestGame(viewModel: SpeakXViewModel, onFinish: () -> Unit) {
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
                        selectedContainerColor = LavenderInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            StudioCard(containerColor = Page, borderColor = Page) {
                StudioBadge("ROLE-PLAY · ${selectedQuest.roleLabel.uppercase()}", backgroundColor = LavenderInk, contentColor = InkOnFill)
                Spacer(Modifier.height(10.dp))
                Text(selectedQuest.title, style = MaterialTheme.typography.titleLarge, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text("\"${selectedQuest.openingLine}\"", style = MaterialTheme.typography.bodyLarge, color = InkMuted)
                Spacer(Modifier.height(10.dp))
                StudioBadge("MISSION · ${selectedQuest.objective}", backgroundColor = InkOnFill.copy(alpha = 0.14f), contentColor = Ink)
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (loadingAudio) "Generating Gemini Voice..." else if (playingAudio) "Stop Audio" else "Hear ${selectedQuest.roleLabel}",
                    onClick = {
                        if (playingAudio || loadingAudio) viewModel.voiceController.stopSpeaking()
                        else viewModel.speakWithProfile(selectedQuest.openingLine, audioTag = tag)
                    },
                    loading = loadingAudio,
                    containerColor = Panel,
                    contentColor = Ink,
                    icon = if (playingAudio) Icons.Default.Stop else Icons.Default.PlayArrow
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
                    containerColor = SageFill,
                    icon = Icons.Default.CheckCircle
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = result
        if (res != null) {
            item {
                StudioCard(containerColor = SageSoft, borderColor = SageFill.copy(alpha = 0.3f)) {
                    StudioBadge("QUEST SCORE · ${res.score}/100", backgroundColor = SageFill, contentColor = InkOnFill)
                    Spacer(Modifier.height(8.dp))
                    Text("Executive upgrade", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Text(res.improvedSentence, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = Ink)
                    Spacer(Modifier.height(12.dp))
                    StudioButton(
                        text = "Back to Fluency Arcade",
                        onClick = onFinish,
                        containerColor = LavenderInk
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
    StudioCard(containerColor = Page, borderColor = Page) {
        StudioBadge("Game cleared", backgroundColor = SageFill.copy(alpha = 0.25f), contentColor = AuroraEmerald)
        Spacer(Modifier.height(10.dp))
        Text("$scorePercent% Accuracy", style = MaterialTheme.typography.displayLarge, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(summary, style = MaterialTheme.typography.bodyLarge, color = InkMuted)
        Spacer(Modifier.height(16.dp))
        StudioButton(
            text = "Back to Arcade",
            onClick = onDone,
            containerColor = LavenderInk
        )
    }
}
