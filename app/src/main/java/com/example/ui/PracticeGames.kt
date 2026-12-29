package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        Gap(4)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(subtitle, style = SxType.BodySmall, color = Sx.Muted)
            Text("${index + 1} / ${questions.size}", style = SxType.BodySmall, color = Sx.ProtoStepBlue)
        }
        Gap(9)
        SxProgressBar((index + 1).toFloat() / questions.size.coerceAtLeast(1), color = Sx.ProtoProgressInk, height = 5.dp)
        Gap(13)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Sx.Well),
            contentAlignment = Alignment.Center
        ) {
            EditorialSvgArt(
                resId = com.example.R.drawable.ill_game_weekly_test,
                contentDescription = title,
                width = 185.dp
            )
        }
        Gap(15)
        Text(q.prompt, style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 27.sp, fontFamily = Serif), color = Sx.Ink)
        Gap(13)
        q.options.forEachIndexed { idx, opt ->
            val picked = chosen == idx
            val isRight = idx == q.answer
            val reveal = chosen != null
            ProtoChoiceCard(
                selected = picked && !reveal,
                correct = reveal && isRight,
                wrong = reveal && picked && !isRight,
                onClick = if (!reveal) { { chosen = idx } } else { {} }
            ) {
                RadioDot(if (reveal) isRight else picked)
                Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
            }
            Gap(9)
        }
        if (chosen != null) {
            Gap(6)
            NoteBox(
                if (chosen == q.answer) "Correct!" else "Try again",
                labelColor = if (chosen == q.answer) Sx.Green else Sx.Red,
                color = if (chosen == q.answer) Sx.GreenSoft else Sx.ProtoPink
            ) {
                Text(q.explanation, style = SxType.BodySmall)
            }
        }
    }
}

@Composable
fun SpeakingChallengeScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val learnerLevel = (profileState as? com.example.viewmodel.ProfileState.Ready)?.profile?.cefrLevel ?: UserRepository.DEFAULT_LEVEL
    val scope = rememberCoroutineScope()
    var prompts by remember { mutableStateOf(WebAppContent.speakingPrompts) }
    var index by remember { mutableIntStateOf(0) }
    var recording by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var clip by remember { mutableStateOf<ByteArray?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var level by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf("") }
    var promptLoading by remember { mutableStateOf(false) }
    var feedbackLoading by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<SpeakingChallengeFeedback?>(null) }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    val stop = remember { java.util.concurrent.atomic.AtomicBoolean() }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                stop.set(true)
                playing = false
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { stop.set(true); owner.lifecycle.removeObserver(observer) }
    }
    val mic = microphone(vm) {
        vm.voice.stopSpeaking()
        stop.set(false)
        error = ""
        feedback = null
        feedbackError = null
        seconds = 0
        recording = true
    }
    LaunchedEffect(recording) {
        if (!recording) return@LaunchedEffect
        var frames = 0
        val result = try {
            com.example.voice.WordRecorder.record(
                maxMs = 30000, silenceFramesToStop = Int.MAX_VALUE, shouldStopEarly = stop::get
            ) { amplitude ->
                level = amplitude
                seconds = (++frames / 20).coerceAtMost(30)
            }
        } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
          catch (_: Exception) { null }
        recording = false
        when {
            result == null -> error = "Microphone unavailable. Close other recording apps and try again."
            !result.hadSpeech || result.envelope.size < 10 -> error = "No clear speech detected. Try again closer to the mic."
            else -> clip = result.wav
        }
    }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val audio = clip ?: return@LaunchedEffect
        var track: android.media.AudioTrack? = null
        try {
            val bytes = audio.size - 44
            val player = android.media.AudioTrack.Builder()
                .setAudioFormat(android.media.AudioFormat.Builder()
                    .setSampleRate(16000).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes).build()
            track = player
            check(player.write(audio, 44, bytes) == bytes)
            player.play()
            delay(bytes / 32L + 120)
        } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
          catch (_: Exception) { error = "Playback unavailable. Check your audio output." }
        finally { track?.release() }
        playing = false
    }
    Sheet(header = { Top(onDone, "Speaking Challenge") }) {
        Gap(12)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Sx.ProtoYellow)
            .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(com.example.R.drawable.ill_game_speaking_challenge, null, 184.dp)
        }
        Gap(18)
        Text(if (recording) "Recording · ${30 - seconds}s left" else "Your turn · 30 seconds",
            style = SxType.BodySmall, color = Sx.Muted)
        Gap(8)
        Text(prompts[index], style = SxType.Display.copy(fontSize = 27.sp, lineHeight = 32.sp), color = Sx.Ink)
        Gap(18)
        if (recording) {
            SxProgressBar((level * 3f).coerceIn(0f,1f), color = Sx.Green, height = 6.dp)
            Gap(12)
        }
        if (error.isNotBlank()) { Text(error, style = SxType.BodySmall, color = Sx.Red); Gap(10) }
        if (clip != null && !recording) {
            PrimaryButton(
                text = if (feedbackLoading) "Analyzing with Gemini…" else "Get Gemini coaching feedback",
                enabled = !feedbackLoading && !playing,
                onClick = {
                    val wav = clip ?: return@PrimaryButton
                    feedbackLoading = true
                    feedbackError = null
                    scope.launch {
                        when (val res = vm.tutorService.evaluateSpeakingAudio(prompts[index], wav, learnerLevel)) {
                            is TutorResult.Success -> feedback = res.value
                            is TutorResult.Failure -> feedbackError = res.error.userMessage
                        }
                        feedbackLoading = false
                    }
                }
            )
            Gap(8)
            OutlineButton(if (playing) "Stop playback" else "Listen to my answer", { playing = !playing }, borderColor = Sx.ProtoBtnOutline)
            Gap(8)
        }
        feedbackError?.let {
            NoteBox("Feedback unavailable", labelColor = Sx.Red, color = Sx.ProtoPink) {
                Text(it, style = SxType.BodySmall, color = Sx.Ink)
            }
            Gap(8)
        }
        feedback?.let { fb ->
            SxCard(Modifier.fillMaxWidth(), Sx.GreenSoft, Sx.Line, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MonoLabel("Gemini Coaching", color = Sx.Green)
                        Chip("${fb.score}/100", background = Sx.White, foreground = Sx.Green)
                    }
                    if (fb.transcript.isNotBlank()) {
                        Text("You said: \"${fb.transcript}\"", style = SxType.BodySmall, color = Sx.Muted)
                    }
                    if (fb.feedbackEn.isNotBlank()) Text(fb.feedbackEn, style = SxType.BodySmall, color = Sx.Ink)
                    if (fb.feedbackHi.isNotBlank()) Text(fb.feedbackHi, style = SxType.BodySmall, color = Sx.InkSoft)
                    if (fb.improvedLine.isNotBlank()) {
                        Text("Try: \"${fb.improvedLine}\"", style = SxType.CardTitle.copy(fontSize = 14.sp), color = Sx.Ink)
                    }
                }
            }
            Gap(10)
        }
        if (!playing) {
            val title = if (recording) "Finish recording" else if (clip == null) "Start speaking" else "Record again"
            if (clip == null || recording) PrimaryButton(title, { if (recording) stop.set(true) else mic() })
            else OutlineButton(title, mic)
            Gap(8)
            if (!recording) {
                OutlineButton(
                    if (promptLoading) "Generating prompt…" else "New Gemini prompt",
                    enabled = !promptLoading,
                    onClick = {
                        promptLoading = true
                        error = ""
                        feedback = null
                        feedbackError = null
                        scope.launch {
                            when (val res = vm.tutorService.generateSpeakingPrompt(learnerLevel, prompts.take(8))) {
                                is TutorResult.Success -> {
                                    prompts = listOf(res.value) + prompts
                                    index = 0
                                    clip = null
                                }
                                is TutorResult.Failure -> error = res.error.userMessage
                            }
                            promptLoading = false
                        }
                    },
                    borderColor = Sx.ProtoBtnOutline
                )
                Gap(8)
                OutlineButton("Next starter prompt", {
                    clip = null
                    error = ""
                    feedback = null
                    feedbackError = null
                    index = (index + 1) % prompts.size
                })
            }
        }
        Gap(14)
        Text("Audio stays on your device unless you tap Gemini coaching feedback. It clears when you leave or change prompts.",
            style = SxType.BodySmall, color = Sx.Muted)
        Gap(20)
    }
}

@Composable
fun MistakeNotebookScreen(vm: SpeakXViewModel, onBrowseWords: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    Sheet(header = { SxTopBar(onDone) { Text("Mistake Notebook", style = SxType.TopBar) } }) {
        Gap(6)
        Text("No mistakes saved", style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 34.sp), color = Sx.Ink)
        Gap(5)
        Text(
            "When an exercise surfaces a correction, it appears here with a Hinglish explanation.",
            style = SxType.Body,
            color = Sx.Muted
        )
        Gap(18)
        if (savedWords.isEmpty()) {
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialSvgArt(
                        resId = com.example.R.drawable.ill_game_mistake_notebook,
                        contentDescription = "Mistake Notebook",
                        width = 165.dp
                    )
                    Text("Every mistake is a step forward.", style = SxType.Title.copy(fontSize = 21.sp), color = Sx.Ink)
                    Text(
                        "Explore the library and save useful entries as you learn.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                    Gap(4)
                    PrimaryButton("Browse words", onBrowseWords)
                }
            }
        } else {
            savedWords.forEach { w ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(13.dp), onClick = { vm.pronounceWord(w.word) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.word, style = SxType.CardTitle)
                        Text(w.definition, style = SxType.BodySmall, color = Sx.Muted)
                        if (w.translation.isNotBlank()) {
                            Text("Hinglish: ${w.translation}", style = SxType.BodySmall, color = Sx.BlueInk)
                        }
                    }
                }
                Gap(9)
            }
        }
        Gap(16)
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
    val quizId = "quiz-lab-9type"
    var roundNo by remember { mutableIntStateOf(0) }
    val localPick = remember(pack.questions, roundNo) {
        QuizEngine.pickForQuiz(
            pool = pack.questions,
            quizId = quizId,
            size = 9,
            missedIds = store.missedQuestionIds(),
            seenIds = store.seenQuestionIds(quizId),
            seed = System.nanoTime() + roundNo
        )
    }
    var index by remember(roundNo) { mutableIntStateOf(0) }
    var finished by remember(roundNo) { mutableStateOf(false) }
    val results = remember(roundNo) { mutableStateMapOf<String, Boolean>() }
    val round = localPick.questions
    val activeSessionId = localPick.sessionId

    if (round.isEmpty()) {
        Sheet(header = { Top(onDone, "9-Type Quiz Lab") }) {
            Gap(20)
            NoteBox("No questions loaded") {
                Text("Sync content/v1/ or retry offline pack loading.")
            }
        }
        return
    }

    if (finished) {
        val summary = QuizEngine.summarize(round, results)
        val best = remember(roundNo, summary.correct) {
            store.recordQuizSession(
                quizId = quizId,
                sessionId = activeSessionId,
                score = summary.correct,
                total = summary.total,
                questionIds = round.map { it.id }
            )
            store.recordGameScore("quiz_lab_9type", summary.correct)
        }
        Sheet(header = { Top(onDone, "9-Type Quiz Lab") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(summary.percent >= 60)
                    Gap(8)
                    MonoLabel("SESSION: $activeSessionId", color = Sx.BlueInk)
                    Gap(10)
                    Text("${summary.percent}%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("${summary.correct} of ${summary.total} correct · +${summary.xp} XP · Best $best", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Fresh Round", { roundNo++ }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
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
                            store.markQuestionsSeen(quizId, listOf(q.id))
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
        Gap(4)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Chip(QuizEngine.typeLabel(q.type), background = Sx.BlueWash, foreground = Sx.BlueInk)
            Spacer(Modifier.weight(1f))
            Text("${index + 1} / ${round.size}", style = SxType.BodySmall, color = Sx.ProtoStepBlue)
        }
        Gap(4)
        MonoLabel("$activeSessionId · QID: ${q.id}", color = Sx.Muted)
        Gap(9)
        SxProgressBar((index + 1).toFloat() / round.size.coerceAtLeast(1), color = Sx.ProtoProgressInk, height = 5.dp)
        Gap(14)
        Text(q.prompt, style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 27.sp, fontFamily = Serif), color = Sx.Ink)
        if (q.type == "listening_tts" && q.spokenText.isNotBlank()) {
            Gap(10)
            OutlineButton("Listen to audio", { vm.pronounceWord(q.spokenText) }, icon = SxIcons.Play, borderColor = Sx.ProtoBtnOutline, height = 48.dp)
        }
        Gap(14)

        when {
            QuizEngine.isChoiceType(q.type) -> {
                q.options.forEach { opt ->
                    val picked = selectedOpt == opt
                    val right = opt == q.correctAnswer
                    ProtoChoiceCard(
                        selected = picked && !submitted,
                        correct = submitted && right,
                        wrong = submitted && picked && !right,
                        onClick = { if (!submitted) selectedOpt = opt }
                    ) {
                        RadioDot(if (submitted) right else picked)
                        Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                    }
                    Gap(9)
                }
            }
            q.type == "reorder_words" -> {
                NoteBox("Your sentence", color = Sx.CardSoft) {
                    Text(
                        if (orderedTokens.isEmpty()) "Tap words below in order…" else orderedTokens.joinToString(" "),
                        style = SxType.Option,
                        color = if (orderedTokens.isEmpty()) Sx.Muted else Sx.Ink
                    )
                }
                Gap(12)
                val remaining = q.tokens.mapIndexed { idx, tok -> idx to tok }
                    .filterNot { (idx, _) -> idx in orderedIndices }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    remaining.forEach { (tokIdx, token) ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !submitted) { orderedIndices = orderedIndices + tokIdx },
                            shape = RoundedCornerShape(12.dp),
                            color = Sx.White,
                            border = BorderStroke(1.dp, Sx.ProtoChoiceLine)
                        ) {
                            Text(
                                text = token,
                                style = SxType.Option.copy(fontSize = 15.sp),
                                color = Sx.Ink,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
                if (!submitted && orderedIndices.isNotEmpty()) {
                    Gap(12)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { orderedIndices = orderedIndices.dropLast(1) },
                            shape = RoundedCornerShape(10.dp),
                            color = Sx.CardSoft,
                            border = BorderStroke(1.dp, Sx.Line)
                        ) {
                            Text(
                                text = "Undo last",
                                style = SxType.BodySmall,
                                color = Sx.Ink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { orderedIndices = emptyList() },
                            shape = RoundedCornerShape(10.dp),
                            color = Sx.CardSoft,
                            border = BorderStroke(1.dp, Sx.Line)
                        ) {
                            Text(
                                text = "Reset order",
                                style = SxType.BodySmall,
                                color = Sx.Muted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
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
                            Modifier.weight(1f).heightIn(min = 50.dp),
                            color = if (selectedLeft == left) Sx.BlueSoft else if (matchedRight != null) Sx.GreenSoft else Sx.White,
                            borderColor = if (selectedLeft == left) Sx.ProtoTileInk else if (matchedRight != null) Sx.ProtoCorrectLine else Sx.ProtoChoiceLine,
                            shape = RoundedCornerShape(10.dp),
                            onClick = if (!submitted) { { selectedLeft = left } } else null
                        ) {
                            Text(left, Modifier.padding(12.dp), style = SxType.BodySmall, color = Sx.Ink)
                        }
                        SxCard(
                            Modifier.weight(1f).heightIn(min = 50.dp),
                            color = if (matchedMap.values.contains(right)) Sx.GreenSoft else Sx.White,
                            borderColor = if (matchedMap.values.contains(right)) Sx.ProtoCorrectLine else Sx.ProtoChoiceLine,
                            shape = RoundedCornerShape(10.dp),
                            onClick = if (!submitted && selectedLeft != null) {
                                {
                                    matchedMap = matchedMap + (selectedLeft!! to right)
                                    selectedLeft = null
                                }
                            } else null
                        ) {
                            Text(right, Modifier.padding(12.dp), style = SxType.BodySmall, color = Sx.Ink)
                        }
                    }
                    Gap(8)
                }
                if (!submitted && matchedMap.isNotEmpty()) {
                    OutlineButton("Clear pairs", { matchedMap = emptyMap(); selectedLeft = null }, borderColor = Sx.ProtoBtnOutline, height = 48.dp)
                }
            }
        }

        if (submitted) {
            Gap(10)
            NoteBox(
                if (isCorrect) "Correct!" else "Answer: ${q.correctAnswer}",
                labelColor = if (isCorrect) Sx.Green else Sx.Red,
                color = if (isCorrect) Sx.GreenSoft else Sx.ProtoPink
            ) {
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
    val quizId = "quiz-word-timer"
    var roundNo by remember { mutableIntStateOf(0) }
    val roundData = remember(pack.dictionary, roundNo) {
        val seen = store.seenQuestionIds(quizId)
        val unseen = pack.dictionary.filter { it.id !in seen }
        val base = if (unseen.size >= 8) unseen else pack.dictionary
        val rng = kotlin.random.Random(System.nanoTime() + roundNo)
        val shuffled = base.shuffled(rng)
        val sid = QuizEngine.generateLocalSessionId(quizId, System.nanoTime() + roundNo)
        Triple(shuffled, sid, if (unseen.size >= 8) unseen.size else pack.dictionary.size)
    }
    val pool = roundData.first
    val sessionId = roundData.second
    val freshCount = roundData.third
    var batchStart by remember(roundNo) { mutableIntStateOf(0) }
    val activePairs = remember(roundNo, batchStart, pool) {
        if (pool.size < 4) emptyList() else (0 until 4).map { pool[(batchStart + it) % pool.size] }
    }
    val shuffledHindi = remember(roundNo, batchStart, activePairs) {
        activePairs.map { it.hindiMeaning }.shuffled(kotlin.random.Random(batchStart.toLong() + roundNo + 31L))
    }
    var timeLeft by remember(roundNo) { mutableIntStateOf(60) }
    var score by remember(roundNo) { mutableIntStateOf(0) }
    var matchedTotal by remember(roundNo) { mutableIntStateOf(0) }
    var selectedEng by remember(roundNo) { mutableStateOf<String?>(null) }
    var matchedIds by remember(roundNo) { mutableStateOf<Set<String>>(emptySet()) }
    var seenThisRound by remember(roundNo) { mutableStateOf<Set<String>>(emptySet()) }
    var gameOver by remember(roundNo) { mutableStateOf(false) }

    LaunchedEffect(roundNo, gameOver) {
        while (!gameOver && timeLeft > 0) {
            delay(1000L)
            timeLeft--
            if (timeLeft <= 0) gameOver = true
        }
    }

    if (gameOver || activePairs.isEmpty()) {
        val best = remember(roundNo, score, gameOver) {
            if (seenThisRound.isNotEmpty()) {
                store.recordQuizSession(
                    quizId = quizId,
                    sessionId = sessionId,
                    score = matchedTotal,
                    total = maxOf(matchedTotal, 4),
                    questionIds = seenThisRound.toList()
                )
            }
            store.recordGameScore("word_match_timer", score)
        }
        Sheet(header = { Top(onDone, "Word-Match Timer") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MonoLabel("SESSION: $sessionId", color = Sx.BlueInk)
                    Gap(8)
                    Text("$score pts", style = SxType.DisplayXl)
                    Gap(6)
                    Text("Best score: $best pts · $matchedTotal words matched", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Play fresh set", { roundNo++ }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    Sheet(
        header = { SxTopBar(onDone) { Text("Word-Match Timer", style = SxType.TopBar) } },
        footer = {
            Column {
                Hairline()
                Actions {
                    OutlineButton("Fresh round", { roundNo++ }, borderColor = Sx.ProtoBtnOutline, height = 48.dp)
                }
            }
        }
    ) {
        Gap(4)
        MonoLabel("$sessionId · $freshCount fresh words", color = Sx.Muted)
        Gap(6)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SxCard(Modifier.weight(1f), color = Sx.BlueSoft, borderColor = Sx.BlueSoft, borderWidth = 0.dp, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Time left", style = SxType.BodySmall, color = Sx.Muted)
                    Text("${timeLeft}s", style = SxType.Title.copy(fontSize = 23.sp), color = if (timeLeft <= 10) Sx.Red else Sx.Ink)
                }
            }
            SxCard(Modifier.weight(1f), color = Sx.GreenSoft, borderColor = Sx.GreenSoft, borderWidth = 0.dp, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Score / Matched", style = SxType.BodySmall, color = Sx.Muted)
                    Text("$score · ${matchedIds.size}/4", style = SxType.Title.copy(fontSize = 23.sp), color = Sx.Ink)
                }
            }
        }
        Gap(10)
        Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(
                resId = com.example.R.drawable.ill_game_word_match_timer,
                contentDescription = "Word-Match Timer",
                width = 185.dp
            )
        }
        Gap(10)
        Text("Match the words.", style = SxType.Title.copy(fontSize = 24.sp), color = Sx.Ink)
        Gap(3)
        Text("Tap an English word, then its Hindi match.", style = SxType.BodySmall, color = Sx.Muted)
        Gap(14)
        activePairs.forEachIndexed { idx, entry ->
            val hindiOpt = shuffledHindi.getOrElse(idx) { "" }
            val engMatched = entry.id in matchedIds
            val hindiOwner = activePairs.firstOrNull { it.hindiMeaning == hindiOpt }
            val hindiMatched = hindiOwner != null && hindiOwner.id in matchedIds
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SxCard(
                    Modifier.weight(1f).heightIn(min = 50.dp),
                    color = when {
                        engMatched -> Sx.GreenSoft
                        selectedEng == entry.english -> Sx.BlueSoft
                        else -> Sx.White
                    },
                    borderColor = when {
                        engMatched -> Sx.ProtoCorrectLine
                        selectedEng == entry.english -> Sx.ProtoTileInk
                        else -> Sx.ProtoChoiceLine
                    },
                    shape = RoundedCornerShape(12.dp),
                    onClick = if (!engMatched) { { selectedEng = entry.english } } else null
                ) {
                    Text(entry.english, Modifier.padding(14.dp), style = SxType.Option, color = Sx.Ink)
                }
                SxCard(
                    Modifier.weight(1f).heightIn(min = 50.dp),
                    color = if (hindiMatched) Sx.GreenSoft else Sx.White,
                    borderColor = if (hindiMatched) Sx.ProtoCorrectLine else Sx.ProtoChoiceLine,
                    shape = RoundedCornerShape(12.dp),
                    onClick = if (!hindiMatched && selectedEng != null) {
                        {
                            val target = activePairs.firstOrNull { it.english == selectedEng }
                            if (target != null && target.hindiMeaning == hindiOpt) {
                                score += 10
                                matchedTotal++
                                seenThisRound = seenThisRound + target.id
                                store.markQuestionsSeen(quizId, listOf(target.id))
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
                    Text(hindiOpt, Modifier.padding(14.dp), style = SxType.BodySmall, color = Sx.Ink)
                }
            }
            Gap(9)
        }
        Gap(12)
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
    val quizId = "quiz-idiom-clues"
    var roundNo by remember { mutableIntStateOf(0) }
    val roundData = remember(pack.idioms, roundNo) {
        val seen = store.seenQuestionIds(quizId)
        val unseen = pack.idioms.filter { it.id !in seen }
        val base = if (unseen.size >= 10) unseen else pack.idioms
        val seed = System.nanoTime() + roundNo
        val picked = base.shuffled(kotlin.random.Random(seed)).take(10)
        val sid = QuizEngine.generateLocalSessionId(quizId, seed)
        Triple(picked, sid, if (unseen.size >= 10) unseen.size else pack.idioms.size)
    }
    val idioms = roundData.first
    val sessionId = roundData.second

    if (idioms.isEmpty()) {
        Sheet(header = { Top(onDone, "Idiom Clues") }) {
            Gap(16)
            Text("No idioms loaded yet.")
        }
        return
    }
    var index by remember(roundNo) { mutableIntStateOf(0) }
    var score by remember(roundNo) { mutableIntStateOf(0) }
    var showHint by remember(roundNo, index) { mutableStateOf(false) }
    var picked by remember(roundNo, index) { mutableStateOf<String?>(null) }
    var finished by remember(roundNo) { mutableStateOf(false) }

    if (finished) {
        val best = remember(roundNo, score) {
            store.recordQuizSession(
                quizId = quizId,
                sessionId = sessionId,
                score = score,
                total = idioms.size,
                questionIds = idioms.map { it.id }
            )
            store.recordGameScore("idiom_clues", score)
        }
        Sheet(header = { Top(onDone, "Idiom Clues") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(score >= 6)
                    Gap(8)
                    Text("Idiom Clues", style = SxType.Title, color = Sx.Ink)
                    Gap(10)
                    Text("$score / ${idioms.size}", style = SxType.DisplayXl)
                    Gap(4)
                    Text("Best: $best · +${score * 5} XP", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Fresh round", { roundNo++ }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    val current = idioms.getOrNull(index) ?: idioms.first()
    val choices = remember(roundNo, index, pack.idioms) {
        val pool = if (pack.idioms.size >= 3) pack.idioms else idioms
        val rng = kotlin.random.Random(current.id.hashCode().toLong() + roundNo * 17L)
        val distractors = pool.map { it.english }.distinct().filterNot { it == current.english }.shuffled(rng).take(2)
        (listOf(current.english) + distractors).shuffled(rng)
    }
    Sheet(
        header = { Top(onDone, "Idiom Clues") },
        footer = {
            Actions {
                PrimaryButton(
                    if (index == idioms.lastIndex) "See result" else "Next idiom",
                    onClick = {
                        store.markQuestionsSeen(quizId, listOf(current.id))
                        if (picked == current.english) score++
                        if (index == idioms.lastIndex) finished = true else index++
                    },
                    enabled = picked != null
                )
            }
        }
    ) {
        Gap(4)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Idiom clue", style = SxType.BodySmall, color = Sx.Muted)
            Text("${index + 1} / ${idioms.size}", style = SxType.BodySmall, color = Sx.ProtoStepBlue)
        }
        Gap(4)

        Gap(9)
        SxProgressBar((index + 1).toFloat() / idioms.size.coerceAtLeast(1), color = Sx.ProtoProgressInk, height = 5.dp)
        Gap(13)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Sx.ProtoLav),
            contentAlignment = Alignment.Center
        ) {
            EditorialSvgArt(
                resId = com.example.R.drawable.ill_game_idiom_clues,
                contentDescription = "Idiom Clues",
                width = 185.dp
            )
        }
        Gap(14)
        Text(current.meaningEn, style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 27.sp, fontFamily = Serif), color = Sx.Ink)
        Gap(10)
        if (!showHint && picked == null) {
            OutlineButton("Show Hinglish hint", { showHint = true }, borderColor = Sx.ProtoBtnOutline, height = 48.dp)
            Gap(10)
        } else if (showHint) {
            NoteBox("", color = Sx.Well) {
                Text(current.hinglishExplanation, style = SxType.BodySmall, color = Sx.InkSoft)
            }
            Gap(10)
        }
        choices.forEach { opt ->
            val right = opt == current.english
            val chosen = picked == opt
            ProtoChoiceCard(
                selected = chosen,
                correct = picked != null && right,
                wrong = picked != null && chosen && !right,
                onClick = if (picked == null) { { picked = opt } } else { {} }
            ) {
                RadioDot(if (picked != null) right else chosen)
                Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
            }
            Gap(9)
        }
        if (picked != null) {
            Gap(4)
            NoteBox(
                if (picked == current.english) "Correct!" else "The correct idiom",
                labelColor = if (picked == current.english) Sx.Green else Sx.Red,
                color = if (picked == current.english) Sx.GreenSoft else Sx.ProtoPink
            ) {
                Text("“${current.english}” — ${current.example}", style = SxType.BodySmall)
            }
        }
    }
}

/**
 * Quick-Fire Trivia & Daily Challenge round:
 *  - Uses `getDailyChallengeFn` (via [CoachBackend]) when online,
 *  - Uses the anti-repeat bundled 6,500+ QuestionBank (`QuizEngine.pickForQuiz` + `SpeakXStore.seenQuestionIds`)
 *    so users never repeat old questions until the pool is exhausted,
 *  - Falls back to Open Trivia DB or bundled catalog seed when offline,
 *  - Shows instant EN + HI explanations, streak counter, score feedback, and Question ID (`QID`).
 */
@Composable
fun TriviaSprintScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? com.example.viewmodel.ProfileState.Ready)?.profile
    val learnerLevel = profile?.cefrLevel ?: UserRepository.DEFAULT_LEVEL
    val anchor = profile?.anchorLanguage ?: AnchorLanguage.HINGLISH
    val quizId = "trivia_quick_fire"

    var roundNo by remember { mutableIntStateOf(0) }
    var loading by remember(roundNo) { mutableStateOf(true) }
    var items by remember(roundNo) { mutableStateOf<List<ChallengeQuestion>>(emptyList()) }
    var sourceLabel by remember(roundNo) { mutableStateOf("QuestionBank") }
    var cycleReset by remember(roundNo) { mutableStateOf(false) }

    LaunchedEffect(roundNo, learnerLevel, pack.questions.size) {
        loading = true
        val eligible = pack.questions.filter {
            QuizEngine.isChoiceType(it.type) && it.options.size >= 3 && it.correctAnswer.isNotBlank()
        }
        val mapped = if (eligible.isNotEmpty() && roundNo % 2 == 0) {
            val pick = QuizEngine.pickForQuiz(
                pool = eligible,
                quizId = quizId,
                size = 6,
                missedIds = store.missedQuestionIds(),
                seenIds = store.seenQuestionIds(quizId),
                seed = System.nanoTime() + roundNo
            )
            if (pick.cycleReset) store.resetSeenQuestions(quizId)
            cycleReset = pick.cycleReset
            sourceLabel = "QuestionBank · ${eligible.size} pool"
            pick.questions.mapNotNull { q ->
                val ansIdx = q.options.indexOfFirst { it.trim() == q.correctAnswer.trim() }
                if (ansIdx < 0) null else ChallengeQuestion(
                    id = q.id,
                    kind = QuizEngine.typeLabel(q.type),
                    prompt = q.prompt,
                    options = q.options,
                    answer = ansIdx,
                    whyEn = q.explanationEn,
                    whyHi = q.explanationHi
                )
            }
        } else emptyList()

        if (mapped.size >= 4) {
            items = mapped
            loading = false
            return@LaunchedEffect
        }

        // Pull from getDailyChallengeFn (Cloud Function -> Gemini -> catalog seed)
        val today = ProgressEngine.clock(System.currentTimeMillis()).today
        val remote = vm.coachBackend.dailyChallenge(catalog, learnerLevel, today, fresh = roundNo > 0)
        if (remote.isNotEmpty()) {
            items = remote
            sourceLabel = if (vm.cloud) "Daily Challenge · Cloud/AI" else "Offline Challenge Seed"
            loading = false
            return@LaunchedEffect
        }

        // Final fallback: Open Trivia DB
        val liveTrivia = PublicApisClient.fetchEnglishTrivia(amount = 6)
        items = liveTrivia.mapIndexed { idx, q ->
            ChallengeQuestion(
                id = "otdb-${roundNo}-$idx",
                kind = "TRIVIA SPRINT",
                prompt = q.prompt,
                options = q.options,
                answer = q.answer,
                whyEn = q.explanation,
                whyHi = ""
            )
        }
        sourceLabel = "Open Trivia DB"
        loading = false
    }

    if (loading) {
        Sheet(header = { Top(onDone, "Quick-Fire Trivia") }) {
            Gap(28)
            Text("Preparing fresh EN + HI questions…", style = SxType.Body, color = Sx.Muted)
        }
        return
    }
    if (items.isEmpty()) {
        Sheet(header = { Top(onDone, "Quick-Fire Trivia") }) {
            Gap(28)
            NoteBox("Trivia unavailable", labelColor = Sx.Red, color = Sx.ProtoPink) {
                Text("No offline or live questions could be loaded. Try again.", style = SxType.BodySmall, color = Sx.Ink)
            }
            Gap(14)
            PrimaryButton("Retry", { roundNo++ })
        }
        return
    }

    var idx by remember(roundNo) { mutableIntStateOf(0) }
    var picked by remember(roundNo, idx) { mutableIntStateOf(-1) }
    var score by remember(roundNo) { mutableIntStateOf(0) }
    var streak by remember(roundNo) { mutableIntStateOf(0) }
    var bestStreak by remember(roundNo) { mutableIntStateOf(0) }
    var finished by remember(roundNo) { mutableStateOf(false) }

    if (finished) {
        val pct = (score * 100) / items.size.coerceAtLeast(1)
        val best = remember(roundNo, score) {
            store.markQuestionsSeen(quizId, items.map { it.id })
            store.recordGameScore(quizId, score)
        }
        Sheet(header = { Top(onDone, "Quick-Fire Trivia") }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(pct >= 60)
                    Gap(8)
                    MonoLabel("$sourceLabel · BEST STREAK $bestStreak", color = Sx.BlueInk)
                    Gap(10)
                    Text("$pct%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("$score of ${items.size} correct · +${score * 5} XP · Best $best", color = Sx.Muted)
                    if (cycleReset) {
                        Gap(6)
                        Text("Pool completed! Starting a fresh cycle.", style = SxType.BodySmall, color = Sx.Green)
                    }
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Next fresh round", { roundNo++ }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    val current = items[idx]
    val answered = picked >= 0
    val isRight = answered && picked == current.answer

    Sheet(
        header = { Top(onDone, "Quick-Fire Trivia") },
        footer = {
            Actions {
                if (answered) {
                    PrimaryButton(
                        text = if (idx < items.lastIndex) "Next question" else "See score",
                        onClick = {
                            if (idx < items.lastIndex) idx++ else finished = true
                        }
                    )
                }
            }
        }
    ) {
        Gap(6)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("${idx + 1}/${items.size} · ${current.kind}", color = Sx.BlueInk)
            MonoLabel("STREAK $streak · SCORE $score", color = if (streak > 0) Sx.Green else Sx.Muted)
        }
        Gap(4)
        MonoLabel("QID: ${current.id} · $sourceLabel", color = Sx.Muted)
        Gap(14)
        Text(current.prompt, style = SxType.Title)
        Gap(16)
        current.options.forEachIndexed { optIdx, optText ->
            val chosen = picked == optIdx
            val right = optIdx == current.answer
            ProtoChoiceCard(
                selected = chosen,
                correct = answered && right,
                wrong = answered && chosen && !right,
                onClick = if (!answered) {
                    {
                        picked = optIdx
                        if (optIdx == current.answer) {
                            score++
                            streak++
                            if (streak > bestStreak) bestStreak = streak
                            store.clearMissedQuestion(current.id)
                        } else {
                            streak = 0
                            store.markQuestionMissed(current.id)
                        }
                    }
                } else { {} }
            ) {
                RadioDot(if (answered) right else chosen)
                Text(optText, style = SxType.Option, modifier = Modifier.weight(1f))
            }
            Gap(9)
        }
        if (answered) {
            Gap(6)
            NoteBox(
                label = if (isRight) "Correct! Streak $streak" else "Explanation",
                labelColor = if (isRight) Sx.Green else Sx.Red,
                color = if (isRight) Sx.GreenSoft else Sx.ProtoPink
            ) {
                Hint(current.whyEn, current.whyHi, anchor)
            }
        }
    }
}

/**
 * Reusable QuestionBank-backed MCQ runner replacing tiny hardcoded question lists.
 * Uses [QuizEngine.pickForQuiz] with persistent `seenQuestionIds` exclusion so every round
 * serves fresh questions and displays its Quiz Session ID and Question ID (`QID`).
 */
@Composable
fun BankMcqGameRunner(
    quizId: String,
    title: String,
    subtitle: String,
    typesFilter: Set<String>,
    roundSize: Int = 8,
    fallback: List<GameMcq>,
    vm: SpeakXViewModel,
    anchorLanguage: AnchorLanguage = AnchorLanguage.HINGLISH,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    var roundNo by remember(quizId) { mutableIntStateOf(0) }

    val pickResult = remember(pack.questions, quizId, roundNo, typesFilter, roundSize) {
        val eligible = pack.questions.filter { q ->
            QuizEngine.isChoiceType(q.type) && q.options.size >= 3 && q.correctAnswer.isNotBlank() &&
                (typesFilter.isEmpty() || q.type in typesFilter)
        }
        if (eligible.isNotEmpty()) {
            QuizEngine.pickForQuiz(
                pool = eligible,
                quizId = quizId,
                size = roundSize,
                missedIds = store.missedQuestionIds(),
                seenIds = store.seenQuestionIds(quizId),
                seed = System.nanoTime() + roundNo
            )
        } else null
    }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val learnerLevel = (profileState as? com.example.viewmodel.ProfileState.Ready)?.profile?.cefrLevel ?: UserRepository.DEFAULT_LEVEL
    var aiQuestions by remember(quizId) { mutableStateOf<List<GameMcq>>(emptyList()) }
    var aiLoading by remember(quizId) { mutableStateOf(false) }
    var aiError by remember(quizId) { mutableStateOf<String?>(null) }
    var useStarter by remember(quizId) { mutableStateOf(false) }
    var aiAttempt by remember(quizId) { mutableIntStateOf(0) }

    val questions = pickResult?.questions.orEmpty()
    if (questions.isEmpty()) {
        if (aiQuestions.isNotEmpty()) {
            McqGameRunner(title = title, subtitle = "$subtitle · Gemini AI", questions = aiQuestions, vm = vm, onDone = onDone)
            return
        }
        if (useStarter) {
            McqGameRunner(title = title, subtitle = "$subtitle · Starter pack", questions = fallback, vm = vm, onDone = onDone)
            return
        }
        LaunchedEffect(quizId, aiAttempt) {
            aiLoading = true
            aiError = null
            when (val res = vm.tutorService.generateDailyChallenge(level = learnerLevel, count = 5)) {
                is TutorResult.Success -> aiQuestions = res.value.map { GameMcq(it.prompt, it.options, it.answer, it.whyEn) }
                is TutorResult.Failure -> aiError = res.error.userMessage
            }
            aiLoading = false
        }
        Sheet(header = { Top(onDone, title) }) {
            Gap(24)
            if (aiLoading) {
                Text("Generating fresh questions with Gemini…", style = SxType.Body, color = Sx.Muted)
            } else {
                NoteBox("Live quiz unavailable", labelColor = Sx.Red, color = Sx.ProtoPink) {
                    Text(aiError ?: "Couldn't generate questions right now.", style = SxType.BodySmall, color = Sx.Ink)
                }
                Gap(12)
                PrimaryButton("Retry with Gemini", { aiAttempt++ })
                if (fallback.isNotEmpty()) {
                    Gap(8)
                    OutlineButton("Practice offline starter set", { useStarter = true }, borderColor = Sx.ProtoBtnOutline)
                }
            }
        }
        return
    }

    var index by remember(quizId, roundNo) { mutableIntStateOf(0) }
    var chosenOpt by remember(quizId, roundNo, index) { mutableStateOf<String?>(null) }
    var submitted by remember(quizId, roundNo, index) { mutableStateOf(false) }
    var correct by remember(quizId, roundNo) { mutableIntStateOf(0) }
    var finished by remember(quizId, roundNo) { mutableStateOf(false) }
    val resultsMap = remember(quizId, roundNo) { mutableStateMapOf<String, Boolean>() }

    val sessionId = pickResult?.sessionId ?: ""
    val unseenAvail = pickResult?.unseenAvailable ?: questions.size

    if (finished) {
        val pct = (correct * 100) / questions.size.coerceAtLeast(1)
        val best = remember(roundNo, correct) {
            store.recordQuizSession(
                quizId = quizId,
                sessionId = sessionId,
                score = correct,
                total = questions.size,
                questionIds = questions.map { it.id }
            )
            store.recordGameScore(quizId, correct)
        }
        Sheet(header = { Top(onDone, title) }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(pct >= 60)
                    Gap(8)
                    MonoLabel("SESSION: $sessionId", color = Sx.BlueInk)
                    Gap(10)
                    Text("$pct%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("$correct of ${questions.size} correct · +${correct * 5} XP · Best $best", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Next fresh set", { roundNo++ }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    val q = questions[index]
    val isRight = submitted && QuizEngine.checkChoiceAnswer(q, chosenOpt.orEmpty())

    Sheet(
        header = { Top(onDone, title) },
        footer = {
            Actions {
                if (!submitted) {
                    PrimaryButton(
                        "Check Answer",
                        onClick = {
                            submitted = true
                            val ok = QuizEngine.checkChoiceAnswer(q, chosenOpt.orEmpty())
                            resultsMap[q.id] = ok
                            if (ok) { correct++; store.clearMissedQuestion(q.id) }
                            else store.markQuestionMissed(q.id)
                            store.markQuestionsSeen(quizId, listOf(q.id))
                        },
                        enabled = chosenOpt != null
                    )
                } else {
                    PrimaryButton(
                        if (index == questions.lastIndex) "See summary" else "Next question",
                        onClick = { if (index == questions.lastIndex) finished = true else index++ }
                    )
                }
            }
        }
    ) {
        Gap(8)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Chip(QuizEngine.typeLabel(q.type), background = Sx.BlueWash, foreground = Sx.BlueInk)
            Spacer(Modifier.weight(1f))
            MonoLabel("${index + 1} / ${questions.size}")
        }
        Gap(4)
        MonoLabel("$sessionId · QID: ${q.id} · $unseenAvail fresh", color = Sx.Muted)
        Gap(10)
        Text(q.prompt, style = SxType.Title)
        if (q.type == "listening_tts" && q.spokenText.isNotBlank()) {
            Gap(10)
            OutlineButton("Listen to audio", { vm.pronounceWord(q.spokenText) }, icon = SxIcons.Play)
        }
        Gap(14)
        q.options.forEach { opt ->
            val picked = chosenOpt == opt
            val right = opt == q.correctAnswer
            ProtoChoiceCard(
                selected = picked && !submitted,
                correct = submitted && right,
                wrong = submitted && picked && !right,
                onClick = if (!submitted) { { chosenOpt = opt } } else { {} }
            ) {
                RadioDot(if (submitted) right else picked)
                Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                if (submitted && (right || picked)) StatusBadge(right)
            }
            Gap(9)
        }
        if (submitted) {
            Gap(6)
            NoteBox(
                if (isRight) "Correct!" else "Answer: ${q.correctAnswer}",
                labelColor = if (isRight) Sx.Green else Sx.Red,
                color = if (isRight) Sx.GreenSoft else Sx.ProtoPink
            ) {
                Hint(q.explanationEn, q.explanationHi, anchorLanguage)
            }
        }
    }
}
