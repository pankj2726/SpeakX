package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay

@Composable
fun McqGameRunner(
    title: String,
    subtitle: String,
    questions: List<GameMcq>,
    vm: SpeakXViewModel,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    var index by remember(title) { mutableIntStateOf(0) }
    var chosen by remember(title, index) { mutableStateOf<Int?>(null) }
    var correct by remember(title) { mutableIntStateOf(0) }
    var finished by remember(title) { mutableStateOf(false) }

    if (finished) {
        val pct = if (questions.isEmpty()) 0 else (correct * 100) / questions.size
        Sheet(header = { Top(onDone, title) }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(pct >= 60)
                    Gap(12)
                    Text("$pct%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("$correct of ${questions.size} correct · +${correct * 5} XP", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Try again", {
                            index = 0; correct = 0; chosen = null; finished = false
                        }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    val q = questions[index]
    Sheet(
        header = { Top(onDone, title) },
        footer = {
            Actions {
                PrimaryButton(
                    if (index == questions.lastIndex) "See result" else "Next",
                    onClick = {
                        if (chosen == q.answer) correct++
                        if (index == questions.lastIndex) {
                            vm.showToast("$title complete · +${correct * 5} XP")
                            finished = true
                        } else {
                            index++
                        }
                    },
                    enabled = chosen != null
                )
            }
        }
    ) {
        Gap(6)
        Text(subtitle, style = SxType.BodySmall, color = Sx.Muted)
        Gap(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(questions.size) { idx ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (idx <= index) Sx.Ink else Sx.Track)
                )
            }
        }
        Gap(16)
        Text(q.prompt, style = SxType.Title)
        Gap(14)
        q.options.forEachIndexed { idx, opt ->
            val picked = chosen == idx
            val isRight = idx == q.answer
            val reveal = chosen != null
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = when {
                    reveal && isRight -> Sx.GreenSoft
                    reveal && picked && !isRight -> Sx.Red.copy(alpha = 0.12f)
                    picked -> Sx.White
                    else -> Sx.CardSoft
                },
                borderColor = when {
                    reveal && isRight -> Sx.Green
                    reveal && picked && !isRight -> Sx.Red
                    else -> Sx.Line
                },
                onClick = if (chosen == null) { { chosen = idx } } else null
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioDot(picked)
                    Gutter(10)
                    Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                }
            }
            Gap(8)
        }
        if (chosen != null) {
            Gap(6)
            NoteBox("Why?") { Text(q.explanation, style = SxType.BodySmall) }
        }
    }
}

@Composable
fun SpeakingChallengeScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val prompts = WebAppContent.speakingPrompts
    var idx by remember { mutableIntStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    val mic = microphone(vm) {
        listening = !listening
        if (!listening) vm.showToast("Speaking turn saved · +10 XP")
    }

    Sheet(header = { Top(onDone, "Speaking Challenge") }) {
        Gap(8)
        MonoLabel("Today's prompt", color = Sx.BlueInk)
        Gap(8)
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
            Text(prompts[idx], style = SxType.Title, modifier = Modifier.padding(18.dp))
        }
        Gap(16)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton("Another prompt", {
                listening = false
                idx = (idx + 1) % prompts.size
            }, Modifier.weight(1f))
            PrimaryButton(
                if (listening) "Listening — tap to stop" else "Start speaking",
                mic,
                Modifier.weight(1f)
            )
        }
        Gap(14)
        NoteBox("Tip", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text("Aim for 3 calm sentences. Pause between ideas rather than rushing.", style = SxType.BodySmall)
        }
    }
}

@Composable
fun MistakeNotebookScreen(vm: SpeakXViewModel, onBrowseWords: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    Sheet(header = { Top(onDone, "Mistake Notebook") }) {
        Gap(10)
        if (savedWords.isEmpty()) {
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No mistakes saved", style = SxType.Title)
                    Text(
                        "When a conversation or exercise surfaces a correction, or you save tricky words, it lands here with a Hinglish explanation.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                    Gap(4)
                    PrimaryButton("Browse words", onBrowseWords)
                }
            }
        } else {
            savedWords.forEach { w ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, onClick = { vm.pronounceWord(w.word) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.word, style = SxType.CardTitle)
                        Text(w.definition, style = SxType.BodySmall, color = Sx.Muted)
                        if (w.translation.isNotBlank()) {
                            Text("Hinglish: ${w.translation}", style = SxType.BodySmall, color = Sx.BlueInk)
                        }
                    }
                }
                Gap(8)
            }
        }
    }
}

/**
 * Sprint 3 (`C1-T2`): Unified 9-type Quiz Lab running against `content/v1/questions.json`.
 * Supports choice types, listening TTS, tap-to-order words, and tap-to-match pairs with
 * instant EN/HI feedback and missed-question persistence in SpeakXStore.
 */
@Composable
fun DatastoreQuizScreen(
    vm: SpeakXViewModel,
    anchorLanguage: AnchorLanguage,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val round = remember(pack.questions) {
        QuizEngine.pickBalancedRound(pack.questions, size = 9, missedIds = store.missedQuestionIds())
    }
    if (round.isEmpty()) {
        Sheet(header = { Top(onDone, "9-Type Quiz Lab") }) {
            Gap(20)
            NoteBox("No questions loaded") {
                Text("Sync content/v1/ or retry offline pack loading.")
            }
        }
        return
    }

    var index by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    val results = remember { mutableStateMapOf<String, Boolean>() }

    if (finished) {
        val summary = QuizEngine.summarize(round, results)
        val best = remember(summary.correct) { store.recordGameScore("quiz_lab_9type", summary.correct) }
        Sheet(header = { Top(onDone, "9-Type Quiz Lab") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(summary.percent >= 60)
                    Gap(12)
                    Text("${summary.percent}%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("${summary.correct} of ${summary.total} correct · +${summary.xp} XP · Best $best", color = Sx.Muted)
                    Gap(18)
                    PrimaryButton("Done", onDone)
                }
            }
        }
        return
    }

    val q = round[index]
    var selectedOpt by remember(q.id) { mutableStateOf<String?>(null) }
    // Track token indices (never raw strings) so duplicate words like "the", "a", "to" work cleanly!
    var orderedIndices by remember(q.id) { mutableStateOf<List<Int>>(emptyList()) }
    val orderedTokens = remember(orderedIndices, q.tokens) { orderedIndices.mapNotNull { q.tokens.getOrNull(it) } }
    var selectedLeft by remember(q.id) { mutableStateOf<String?>(null) }
    var matchedMap by remember(q.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var submitted by remember(q.id) { mutableStateOf(false) }
    var isCorrect by remember(q.id) { mutableStateOf(false) }

    val canCheck = when {
        QuizEngine.isChoiceType(q.type) -> selectedOpt != null
        q.type == "reorder_words" -> orderedIndices.size == q.tokens.size
        q.type == "match_pairs" -> matchedMap.size == q.pairs.size
        else -> selectedOpt != null
    }

    Sheet(
        header = { Top(onDone, "9-Type Quiz Lab") },
        footer = {
            Actions {
                if (!submitted) {
                    PrimaryButton(
                        "Check Answer",
                        onClick = {
                            val ok = when {
                                QuizEngine.isChoiceType(q.type) -> QuizEngine.checkChoiceAnswer(q, selectedOpt.orEmpty())
                                q.type == "reorder_words" -> QuizEngine.checkReorderAnswer(q, orderedTokens)
                                q.type == "match_pairs" -> QuizEngine.checkMatchPairsAnswer(q, matchedMap)
                                else -> false
                            }
                            isCorrect = ok
                            submitted = true
                            results[q.id] = ok
                            if (ok) store.clearMissedQuestion(q.id) else store.markQuestionMissed(q.id)
                        },
                        enabled = canCheck
                    )
                } else {
                    PrimaryButton(
                        if (index == round.lastIndex) "See summary" else "Next question",
                        onClick = {
                            if (index == round.lastIndex) finished = true else index++
                        }
                    )
                }
            }
        }
    ) {
        Gap(8)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Chip(QuizEngine.typeLabel(q.type), background = Sx.BlueWash, foreground = Sx.BlueInk)
            Spacer(Modifier.weight(1f))
            MonoLabel("${index + 1} / ${round.size}")
        }
        Gap(12)
        Text(q.prompt, style = SxType.Title)
        if (q.type == "listening_tts" && q.spokenText.isNotBlank()) {
            Gap(10)
            OutlineButton("Listen to audio", { vm.pronounceWord(q.spokenText) }, icon = SxIcons.Play)
        }
        Gap(14)

        when {
            QuizEngine.isChoiceType(q.type) -> {
                q.options.forEach { opt ->
                    val picked = selectedOpt == opt
                    val right = opt == q.correctAnswer
                    SxCard(
                        Modifier.fillMaxWidth(),
                        color = when {
                            submitted && right -> Sx.GreenSoft
                            submitted && picked && !right -> Sx.Red.copy(alpha = 0.12f)
                            picked -> Sx.White
                            else -> Sx.CardSoft
                        },
                        borderColor = when {
                            submitted && right -> Sx.Green
                            submitted && picked && !right -> Sx.Red
                            picked -> Sx.Ink
                            else -> Sx.Line
                        },
                        onClick = if (!submitted) { { selectedOpt = opt } } else null
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioDot(picked)
                            Gutter(10)
                            Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                        }
                    }
                    Gap(8)
                }
            }
            q.type == "reorder_words" -> {
                NoteBox("Your sentence") {
                    Text(
                        if (orderedTokens.isEmpty()) "Tap words below in order..." else orderedTokens.joinToString(" "),
                        style = SxType.Option
                    )
                }
                Gap(10)
                val remaining = q.tokens.mapIndexed { idx, tok -> idx to tok }
                    .filterNot { (idx, _) -> idx in orderedIndices }
                remaining.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (tokIdx, token) ->
                            OutlineButton(
                                token,
                                onClick = { if (!submitted) orderedIndices = orderedIndices + tokIdx },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Gap(8)
                }
                if (!submitted && orderedIndices.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlineButton("Undo last", { orderedIndices = orderedIndices.dropLast(1) }, modifier = Modifier.weight(1f))
                        OutlineButton("Reset order", { orderedIndices = emptyList() }, modifier = Modifier.weight(1f))
                    }
                }
            }
            q.type == "match_pairs" -> {
                val rights = remember(q.id) { q.pairs.map { it.second }.reversed() }
                q.pairs.forEachIndexed { rowIdx, (left, _) ->
                    val right = rights.getOrElse(rowIdx) { "" }
                    val matchedRight = matchedMap[left]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SxCard(
                            Modifier.weight(1f),
                            color = if (selectedLeft == left) Sx.BlueWash else if (matchedRight != null) Sx.GreenSoft else Sx.White,
                            borderColor = if (selectedLeft == left) Sx.Blue else Sx.Line,
                            onClick = if (!submitted) { { selectedLeft = left } } else null
                        ) {
                            Text(left, Modifier.padding(12.dp), style = SxType.BodySmall)
                        }
                        SxCard(
                            Modifier.weight(1f),
                            color = if (matchedMap.values.contains(right)) Sx.GreenSoft else Sx.CardSoft,
                            borderColor = Sx.Line,
                            onClick = if (!submitted && selectedLeft != null) {
                                {
                                    matchedMap = matchedMap + (selectedLeft!! to right)
                                    selectedLeft = null
                                }
                            } else null
                        ) {
                            Text(right, Modifier.padding(12.dp), style = SxType.BodySmall)
                        }
                    }
                    Gap(8)
                }
                if (!submitted && matchedMap.isNotEmpty()) {
                    OutlineButton("Clear pairs", { matchedMap = emptyMap(); selectedLeft = null })
                }
            }
        }

        if (submitted) {
            Gap(10)
            NoteBox(if (isCorrect) "Correct!" else "Answer: ${q.correctAnswer}") {
                Hint(q.explanationEn, q.explanationHi, anchorLanguage)
            }
        }
    }
}

/**
 * Sprint 3 (`C2-T2`): 60-second Word-Match Timer game reusing `content/v1/dictionary.json`.
 */
@Composable
fun WordMatchTimerScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val pool = remember(pack.dictionary) { pack.dictionary.take(40) }
    var batchStart by remember { mutableIntStateOf(0) }
    val activePairs = remember(batchStart, pool) {
        if (pool.size < 4) emptyList() else (0 until 4).map { pool[(batchStart + it) % pool.size] }
    }
    val shuffledHindi = remember(batchStart, activePairs) {
        activePairs.map { it.hindiMeaning }.reversed()
    }
    var timeLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var selectedEng by remember { mutableStateOf<String?>(null) }
    var matchedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(gameOver) {
        while (!gameOver && timeLeft > 0) {
            delay(1000L)
            timeLeft--
            if (timeLeft <= 0) gameOver = true
        }
    }

    if (gameOver || activePairs.isEmpty()) {
        val best = remember(score, gameOver) { store.recordGameScore("word_match_timer", score) }
        Sheet(header = { Top(onDone, "Word-Match Timer") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$score pts", style = SxType.DisplayXl)
                    Gap(6)
                    Text("Best score: $best pts", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Play again", {
                            score = 0; timeLeft = 60; matchedIds = emptySet(); selectedEng = null
                            batchStart = (batchStart + 4) % maxOf(1, pool.size); gameOver = false
                        }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    Sheet(header = { Top(onDone, "Word-Match Timer") }) {
        Gap(8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Chip("Time: ${timeLeft}s", background = if (timeLeft <= 10) Sx.Red.copy(alpha = 0.14f) else Sx.BlueWash, foreground = if (timeLeft <= 10) Sx.Red else Sx.BlueInk)
            Chip("Score: $score", background = Sx.GreenSoft, foreground = Sx.Ink)
        }
        Gap(14)
        Text("Tap an English word, then its Hindi match.", style = SxType.BodySmall, color = Sx.Muted)
        Gap(12)
        activePairs.forEachIndexed { idx, entry ->
            val hindiOpt = shuffledHindi.getOrElse(idx) { "" }
            val engMatched = entry.id in matchedIds
            val hindiOwner = activePairs.firstOrNull { it.hindiMeaning == hindiOpt }
            val hindiMatched = hindiOwner != null && hindiOwner.id in matchedIds
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SxCard(
                    Modifier.weight(1f),
                    color = when {
                        engMatched -> Sx.GreenSoft
                        selectedEng == entry.english -> Sx.BlueWash
                        else -> Sx.White
                    },
                    borderColor = if (selectedEng == entry.english) Sx.Blue else Sx.Line,
                    onClick = if (!engMatched) { { selectedEng = entry.english } } else null
                ) {
                    Text(entry.english, Modifier.padding(14.dp), style = SxType.Option)
                }
                SxCard(
                    Modifier.weight(1f),
                    color = if (hindiMatched) Sx.GreenSoft else Sx.CardSoft,
                    borderColor = Sx.Line,
                    onClick = if (!hindiMatched && selectedEng != null) {
                        {
                            val target = activePairs.firstOrNull { it.english == selectedEng }
                            if (target != null && target.hindiMeaning == hindiOpt) {
                                score += 10
                                val updated = matchedIds + target.id
                                if (updated.size == activePairs.size) {
                                    matchedIds = emptySet()
                                    batchStart = (batchStart + 4) % pool.size
                                } else {
                                    matchedIds = updated
                                }
                            } else {
                                score = (score - 2).coerceAtLeast(0)
                            }
                            selectedEng = null
                        }
                    } else null
                ) {
                    Text(hindiOpt, Modifier.padding(14.dp), style = SxType.BodySmall)
                }
            }
            Gap(8)
        }
    }
}

/**
 * Sprint 3 (`C2-T2`): Idiom-Guessing from Clues game reusing `content/v1/idioms.json`.
 */
@Composable
fun IdiomGuessGameScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val idioms = remember(pack.idioms) { pack.idioms.take(10) }
    if (idioms.isEmpty()) {
        Sheet(header = { Top(onDone, "Idiom Clues") }) {
            Gap(16)
            Text("No idioms loaded yet.")
        }
        return
    }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var showHint by remember(index) { mutableStateOf(false) }
    var picked by remember(index) { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        val best = remember(score) { store.recordGameScore("idiom_clues", score) }
        Sheet(header = { Top(onDone, "Idiom Clues") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(score >= 6)
                    Gap(12)
                    Text("$score / ${idioms.size}", style = SxType.DisplayXl)
                    Gap(4)
                    Text("Best: $best · +${score * 5} XP", color = Sx.Muted)
                    Gap(18)
                    PrimaryButton("Done", onDone)
                }
            }
        }
        return
    }

    val current = idioms[index]
    val choices = remember(index, idioms) {
        val distractors = idioms.filter { it.id != current.id }.take(2).map { it.english }
        (listOf(current.english) + distractors).sorted()
    }
    Sheet(
        header = { Top(onDone, "Idiom Clues") },
        footer = {
            Actions {
                PrimaryButton(
                    if (index == idioms.lastIndex) "See result" else "Next idiom",
                    onClick = {
                        if (picked == current.english) score++
                        if (index == idioms.lastIndex) finished = true else index++
                    },
                    enabled = picked != null
                )
            }
        }
    ) {
        Gap(8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Chip(current.register.uppercase(), background = Sx.BlueWash, foreground = Sx.BlueInk)
            MonoLabel("${index + 1} / ${idioms.size}")
        }
        Gap(12)
        NoteBox("Clue") {
            Text(current.meaningEn, style = SxType.Title)
            if (showHint) {
                Gap(6)
                Text("Hinglish: ${current.hinglishExplanation}", style = SxType.BodySmall, color = Sx.BlueInk)
            }
        }
        Gap(8)
        if (!showHint && picked == null) {
            OutlineButton("Show Hinglish hint", { showHint = true })
        }
        Gap(12)
        choices.forEach { opt ->
            val right = opt == current.english
            val chosen = picked == opt
            SxCard(
                Modifier.fillMaxWidth(),
                color = when {
                    picked != null && right -> Sx.GreenSoft
                    picked != null && chosen && !right -> Sx.Red.copy(alpha = 0.12f)
                    else -> Sx.CardSoft
                },
                borderColor = when {
                    picked != null && right -> Sx.Green
                    picked != null && chosen && !right -> Sx.Red
                    else -> Sx.Line
                },
                onClick = if (picked == null) { { picked = opt } } else null
            ) {
                Text(opt, Modifier.padding(14.dp), style = SxType.Option)
            }
            Gap(8)
        }
        if (picked != null) {
            Gap(6)
            NoteBox("Example") { Text(current.example, style = SxType.BodySmall) }
        }
    }
}

/** Live English comprehension Trivia Sprint powered by Open Trivia DB (public-apis, zero-key, HTTPS). */
@Composable
fun TriviaSprintScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    var loading by remember { mutableStateOf(true) }
    var questions by remember { mutableStateOf<List<GameMcq>>(emptyList()) }
    LaunchedEffect(Unit) {
        val fetched = PublicApisClient.fetchEnglishTrivia(amount = 6)
        questions = fetched.ifEmpty { WebAppContent.weeklyTestQuestions }
        loading = false
    }
    if (loading) {
        Sheet(header = { Top(onDone, "Trivia Sprint") }) {
            Gap(28)
            Text("Fetching live comprehension questions from Open Trivia DB…", style = SxType.Body, color = Sx.Muted)
        }
        return
    }
    McqGameRunner(
        title = "Trivia Sprint",
        subtitle = "Live English reading & general-knowledge comprehension (Open Trivia DB).",
        questions = questions,
        vm = vm,
        onDone = onDone
    )
}
