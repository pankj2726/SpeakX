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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AuroraEmerald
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
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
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
            StudioSectionHeader(
                title = "Fluency Arcade (8 Games)",
                subtitle = "Master tenses, idioms, register & hesitation-free speaking through play"
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCategory.entries, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        selectedContainerColor = CharcoalInk,
                        testTagName = "game_cat_${cat.name.lowercase()}"
                    )
                }
            }
        }
        items(filteredGames, key = { it.name }, contentType = { "game" }) { game ->
            val (icon, bgTint, fgTint) = when (game) {
                GameType.TENSE_TIME_MACHINE -> Triple(Icons.Default.AccessTime, IndigoSoft, RoyalIndigo)
                GameType.IDIOM_SLANG_DECODER -> Triple(Icons.Default.Forum, PlumSoft, EditorialPlum)
                GameType.CONFIDENCE_SPEED_SPEAK -> Triple(Icons.Default.RecordVoiceOver, EmeraldSoft, EmeraldMastery)
                GameType.REGISTER_SORTER -> Triple(Icons.Default.Style, SkySoft, SkyAccent)
                GameType.HINGLISH_RACE -> Triple(Icons.Default.Bolt, AmberSoft, WarmAmber)
                GameType.SPOT_MISTAKE -> Triple(Icons.Default.FindInPage, RoseSoft, RoseSignal)
                GameType.SENTENCE_SCRAMBLE -> Triple(Icons.Default.SortByAlpha, IndigoSoft, RoyalIndigo)
                GameType.OFFICE_QUEST -> Triple(Icons.Default.BusinessCenter, SoftStoneSurface, CharcoalInk)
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
                            StudioBadge("+${game.xpReward} XP", backgroundColor = EmeraldSoft, contentColor = EmeraldMastery)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(game.title, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                        Spacer(Modifier.height(2.dp))
                        Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Arcade", tint = CharcoalInk)
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleLarge, color = CharcoalInk)
                Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            }
            StudioBadge("+${game.xpReward} XP", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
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
        StudioProgressBar(progress = (idx + 1).toFloat() / items.size, fillColor = RoyalIndigo)
        StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
            StudioBadge("ROUND ${idx + 1} / ${items.size}", backgroundColor = RoyalIndigo, contentColor = StudioWhite)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.headlineMedium, color = ObsidianInk)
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
                    containerColor = StudioWhite,
                    contentColor = CharcoalInk,
                    borderColor = HairlineBorder,
                    modifier = Modifier.weight(1f),
                    testTagName = "sorter_${cat.lowercase()}"
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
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
                    containerColor = RoyalIndigo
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
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = RoyalIndigo)
        StudioCard(containerColor = IndigoSoft, borderColor = RoyalIndigo.copy(alpha = 0.2f), elevation = 0.dp) {
            StudioBadge("ROUND ${idx + 1}/${rounds.size}", backgroundColor = StudioWhite, contentColor = RoyalIndigo)
            Spacer(Modifier.height(8.dp))
            Text(current.promptContext, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
            Spacer(Modifier.height(4.dp))
            Text("Hint: ${current.hinglishHint}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }

        StudioCard {
            Text(
                text = builtSentence.ifBlank { "Tap word tiles below in order..." },
                style = MaterialTheme.typography.titleMedium,
                color = if (builtSentence.isBlank()) MutedSlate else CharcoalInk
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
                        selectedContainerColor = RoyalIndigo
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioButton(
                    text = "Reset",
                    onClick = { selectedIndices.clear(); feedback = null },
                    containerColor = SoftStoneSurface,
                    contentColor = CharcoalInk,
                    borderColor = HairlineBorder,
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
                    containerColor = EmeraldMastery,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }

        if (feedback != null) {
            StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(feedback!!, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk, modifier = Modifier.weight(1f))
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
                    containerColor = RoyalIndigo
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
        StudioProgressBar(progress = (idx + 1).toFloat() / rounds.size, fillColor = RoseSignal)
        StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
            StudioBadge("TAP THE FLAWED PART · ${idx + 1}/${rounds.size}", backgroundColor = RoseSignal, contentColor = StudioWhite)
            Spacer(Modifier.height(10.dp))
            Text("\"${current.sentence}\"", style = MaterialTheme.typography.titleLarge, color = ObsidianInk)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            current.segments.forEachIndexed { segIdx, seg ->
                val bg = when {
                    picked == null -> StudioWhite
                    segIdx == current.wrongIndex -> EmeraldSoft
                    segIdx == picked -> RoseSoft
                    else -> StudioWhite
                }
                val fg = when {
                    picked == null -> CharcoalInk
                    segIdx == current.wrongIndex -> EmeraldMastery
                    segIdx == picked -> RoseSignal
                    else -> MutedSlate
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
                    borderColor = HairlineBorder
                )
            }
        }

        if (picked != null) {
            StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                val ok = picked == current.wrongIndex
                Text(
                    if (ok) "Sharp eyes! Fix → \"${current.correctedSegment}\"" else "Slip: \"${current.segments[current.wrongIndex]}\" → \"${current.correctedSegment}\"",
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalInk
                )
                Spacer(Modifier.height(4.dp))
                Text(current.hinglishWhy, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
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
                    containerColor = RoyalIndigo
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
                StudioBadge("PROMPT ${idx + 1}/${items.size} · ${current.targetRegister.shortLabel}", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = "Time left", tint = RoseSignal)
                    Spacer(Modifier.width(4.dp))
                    Text("${secondsLeft}s", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                }
            }
        }
        item {
            StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
                Text("Translate naturally into ${current.targetRegister.title}", style = MaterialTheme.typography.labelSmall, color = ObsidianMuted)
                Spacer(Modifier.height(8.dp))
                Text("\"${current.hinglishPrompt}\"", style = MaterialTheme.typography.headlineMedium, color = ObsidianInk)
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
                    containerColor = RoyalIndigo
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = gradeResult
        if (res != null) {
            item {
                StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                    StudioBadge("SCORE ${res.score}/100", backgroundColor = EmeraldMastery, contentColor = StudioWhite)
                    Spacer(Modifier.height(8.dp))
                    Text("Polished version: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(4.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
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
                        containerColor = RoyalIndigo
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
                        selectedContainerColor = RoyalIndigo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
                StudioBadge("ROLE-PLAY · ${selectedQuest.roleLabel.uppercase()}", backgroundColor = RoyalIndigo, contentColor = StudioWhite)
                Spacer(Modifier.height(10.dp))
                Text(selectedQuest.title, style = MaterialTheme.typography.titleLarge, color = ObsidianInk)
                Spacer(Modifier.height(6.dp))
                Text("\"${selectedQuest.openingLine}\"", style = MaterialTheme.typography.bodyLarge, color = ObsidianMuted)
                Spacer(Modifier.height(10.dp))
                StudioBadge("MISSION · ${selectedQuest.objective}", backgroundColor = StudioWhite.copy(alpha = 0.14f), contentColor = ObsidianInk)
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (loadingAudio) "Generating Gemini Voice..." else if (playingAudio) "Stop Audio" else "Hear ${selectedQuest.roleLabel}",
                    onClick = {
                        if (playingAudio || loadingAudio) viewModel.voiceController.stopSpeaking()
                        else viewModel.speakWithProfile(selectedQuest.openingLine, audioTag = tag)
                    },
                    loading = loadingAudio,
                    containerColor = StudioWhite,
                    contentColor = CharcoalInk,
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
                    containerColor = EmeraldMastery,
                    icon = Icons.Default.CheckCircle
                )
            }
        }
        if (errorMsg != null) item { StudioErrorBanner(message = errorMsg!!) }
        val res = result
        if (res != null) {
            item {
                StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                    StudioBadge("QUEST SCORE · ${res.score}/100", backgroundColor = EmeraldMastery, contentColor = StudioWhite)
                    Spacer(Modifier.height(8.dp))
                    Text("Executive upgrade", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Text(res.improvedSentence, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(6.dp))
                    Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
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

@Composable
private fun GameSummaryCard(
    scorePercent: Int,
    summary: String,
    onDone: () -> Unit
) {
    StudioCard(containerColor = ObsidianBg, borderColor = ObsidianBg) {
        StudioBadge("Game cleared", backgroundColor = EmeraldMastery.copy(alpha = 0.25f), contentColor = AuroraEmerald)
        Spacer(Modifier.height(10.dp))
        Text("$scorePercent% Accuracy", style = MaterialTheme.typography.displayLarge, color = ObsidianInk)
        Spacer(Modifier.height(6.dp))
        Text(summary, style = MaterialTheme.typography.bodyLarge, color = ObsidianMuted)
        Spacer(Modifier.height(16.dp))
        StudioButton(
            text = "Back to Arcade",
            onClick = onDone,
            containerColor = RoyalIndigo
        )
    }
}
