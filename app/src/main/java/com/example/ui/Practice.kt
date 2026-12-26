package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.*

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

@Composable
fun Challenge(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit) {
    var activeGame by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = activeGame != null) { activeGame = null }
    when (activeGame) {
        "quiz_lab" -> {
            DatastoreQuizScreen(vm, p.anchorLanguage) { activeGame = null }
            return
        }
        "word_timer" -> {
            WordMatchTimerScreen(vm) { activeGame = null }
            return
        }
        "idiom_clues" -> {
            IdiomGuessGameScreen(vm) { activeGame = null }
            return
        }
        "tense" -> {
            McqGameRunner("Tense Machine", "Shift sentences between tenses.", WebAppContent.tenseMachineQuestions, vm) { activeGame = null }
            return
        }
        "idiom" -> {
            McqGameRunner("Idiom practice", "Everyday idioms, decoded.", WebAppContent.idiomQuestions, vm) { activeGame = null }
            return
        }
        "word_match" -> {
            McqGameRunner("Word match", "Match words to their meanings.", WebAppContent.wordMatchQuestions, vm) { activeGame = null }
            return
        }
        "weekly" -> {
            McqGameRunner("Weekly test", "Eight questions across grammar and vocabulary.", WebAppContent.weeklyTestQuestions, vm) { activeGame = null }
            return
        }
        "speaking" -> {
            SpeakingChallengeScreen(vm) { activeGame = null }
            return
        }
        "mistakes" -> {
            MistakeNotebookScreen(vm, { activeGame = null; open(Page.VOCABULARY) }) { activeGame = null }
            return
        }
    }
    val state by vm.challenge.collectAsStateWithLifecycle()
    val q = state.current
    LaunchedEffect(Unit) { if (state.questions.isEmpty()) vm.loadChallenge(lessonId = state.lessonId) }
    Sheet(footer = { Actions {
        if (state.finished) {
            PrimaryButton("Practice again", { vm.loadChallenge(fresh = true) })
        } else if (!state.loading) {
            PrimaryButton(if (state.index == state.questions.lastIndex) "Finish" else "Next",
                vm::nextChallenge, enabled = state.selected != null)
        }
    } }) {
        Gap(16)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Today's Challenge", Modifier.weight(1f), style = SxType.TopBar)
            if (!state.loading) {
                Text(
                    "New set",
                    style = SxType.ButtonSmall,
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Sx.BlueWash)
                        .semantics { contentDescription = "Load a new challenge question set" }
                        .clickable { vm.loadChallenge(fresh = true) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
                Chip("${state.index+1} / ${state.questions.size}", background = Sx.Well, foreground = Sx.Ink)
            }
        }
        Gap(16)
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.finished -> {
                NoteBox("Challenge complete") {
                    Text("${state.correctCount} of ${state.questions.size} correct", style = SxType.Title)
                    Gap(8)
                    Text("This round is saved in your journal.")
                }
                Gap()
                OutlineButton("See progress", { open(Page.PROGRESS) })
                Gap()
                OutlineButton("Practice pronunciation", { open(Page.WORD) }, icon = SxIcons.Mic)
            }
            q != null -> {
                SxCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            MonoLabel(q.kind)
                            Gap(5)
                            Text(q.prompt, style = SxType.Option.copy(fontSize = 16.sp))
                        }
                        ArtImage(R.drawable.img_practice_wave, Modifier.size(104.dp, 78.dp))
                    }
                }
                Gap(14)
                q.options.forEachIndexed { i, choice ->
                    val tapped = state.selected == i
                    val correct = state.selected != null && q.answer == i
                    SxCard(Modifier.fillMaxWidth().semantics { selected = tapped },
                        borderColor = if (tapped) Sx.Ink else Sx.Line,
                        borderWidth = if (tapped) 1.5.dp else 1.dp,
                        onClick = if (state.selected == null) ({ vm.answerChallenge(i) }) else null) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (correct || tapped) StatusBadge(correct) else RadioDot(false, idle = Sx.Control)
                            Gutter(12)
                            Text(choice, Modifier.weight(1f), style = SxType.Option)
                            if (correct) Chip("Correct", background = Sx.GreenSoft, foreground = Sx.Ink)
                        }
                    }
                    Gap(10)
                }
                if (state.selected != null) {
                    Gap(4)
                    NoteBox("Why?") { Hint(q.whyEn, q.whyHi, p.anchorLanguage) }
                }
            }
            else -> Text("No questions available.")
        }
        Gap(18)
        MonoLabel("01 Games & revision", color = Sx.Muted)
        Gap(8)
        val games = listOf(
            Triple("9-Type Quiz Lab", "All 1,002 pack items", { activeGame = "quiz_lab" }),
            Triple("Word-Match Timer", "60s HI–EN sprint", { activeGame = "word_timer" }),
            Triple("Idiom Clues", "Guess from hints", { activeGame = "idiom_clues" }),
            Triple("Grammar Challenge", "Common Hindi-speaker fixes", { vm.loadChallenge(fresh = true) }),
            Triple("Tense Machine", "Time markers & verbs", { activeGame = "tense" }),
            Triple("Idiom practice", "Natural everyday idioms", { activeGame = "idiom" }),
            Triple("Word match", "Meanings & usage", { activeGame = "word_match" }),
            Triple("Speaking challenge", "Timed short replies", { activeGame = "speaking" }),
            Triple("Revision deck", "Spaced repetition cards", { open(Page.LIBRARY) }),
            Triple("Mistake notebook", "Your saved corrections", { activeGame = "mistakes" }),
            Triple("Weekly test", "Mixed checkpoint", { activeGame = "weekly" })
        )
        games.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (title, sub, action) ->
                    SxCard(
                        modifier = Modifier.weight(1f).heightIn(min = 64.dp).semantics { contentDescription = "$title: $sub" },
                        color = Sx.White,
                        borderColor = Sx.Line,
                        onClick = action
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = SxType.CardTitle.copy(fontSize = 13.sp), color = Sx.Ink)
                            Text(sub, style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.Muted)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Gap(8)
        }
        // Sprint 3 (`C1-T3`): Adaptive 3–5 daily tasks with local persistent completion
        val context = androidx.compose.ui.platform.LocalContext.current
        val store = remember { SpeakXStore(context) }
        val todayKey = remember { ProgressEngine.clock(System.currentTimeMillis()).today }
        val dailyTasks = remember(todayKey, p.dailyMinutes, p.goals) {
            FreshContentEngine.adaptiveDailyTasks(todayKey, p.dailyMinutes, p.goals)
        }
        var doneTasks by remember(todayKey) { mutableStateOf(store.completedTaskIds(todayKey)) }
        Gap(14)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("02 Today's Tasks", color = Sx.Muted)
            Spacer(Modifier.weight(1f))
            Chip("${doneTasks.count { t -> dailyTasks.any { it.id == t } }} / ${dailyTasks.size}", background = Sx.GreenSoft, foreground = Sx.Ink)
        }
        Gap(8)
        dailyTasks.forEach { task ->
            val checked = task.id in doneTasks
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = if (checked) Sx.GreenSoft else Sx.White,
                borderColor = if (checked) Sx.Green else Sx.Line,
                onClick = { doneTasks = store.toggleTaskCompleted(todayKey, task.id) }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioDot(checked)
                    Gutter(10)
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = SxType.CardTitle.copy(fontSize = 13.sp), color = Sx.Ink)
                        Text("${task.subtitle} · ${task.minutes}m", style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.Muted)
                    }
                }
            }
            Gap(8)
        }
        Gap(12)
    }
}

@Composable
fun microphone(vm: SpeakXViewModel, action: () -> Unit): () -> Unit {
    val current by rememberUpdatedState(action)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) current() else vm.showToast("Allow microphone access in Settings to record your voice.")
    }
    return { if (vm.voice.hasMicPermission()) current() else permission.launch(Manifest.permission.RECORD_AUDIO) }
}

@Composable
fun Pronounce(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    val state by vm.pronunciation.collectAsStateWithLifecycle()
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val word = state.word
    val dsMatch = remember(word.word, contentPack.pronunciation) {
        contentPack.pronunciation.firstOrNull { it.word.equals(word.word, ignoreCase = true) }
    }
    val result = state.result
    val busy = state.phase == PronouncePhase.RECORDING || state.phase == PronouncePhase.ANALYZING
    val record = microphone(vm, vm::recordWord)
    val title = when (state.phase) {
        PronouncePhase.RECORDING -> "Listening…"
        PronouncePhase.ANALYZING -> "Analyzing…"
        PronouncePhase.RESULT -> "Try Again"
        PronouncePhase.IDLE -> "Record the word"
    }
    Sheet({
        SxTopBar(back, trailing = { if (!busy) DetailLink("Next →", vm::nextWord) }) {
            Chip(if (result == null) "Pronunciation" else "Great attempt!", background = Sx.GreenSoft, foreground = Sx.Ink)
        }
    }, { Actions { OutlineButton(title, record, enabled = !busy, icon = if (result == null) SxIcons.Mic else null) } }) {
        Gap(10)
        SxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val label = when {
                    busy -> title
                    result?.source == "gemini" -> "Word analysis · ${result.matchPercent}% match"
                    result != null -> "Practice guide · unscored"
                    else -> "Listen and repeat"
                }
                MonoLabel(label)
                Gap(12)
                // #24 Word-matching illustration library badge
                WordArtBadge(
                    artKey = dsMatch?.artKey.orEmpty(),
                    wordFallback = word.word,
                    size = 92.dp
                )
                Gap(12)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text(word.word, style = SxType.DisplayXl, modifier = Modifier.weight(1f, fill = false))
                    Gutter(8)
                    SxCard(Modifier.size(42.dp), Sx.Well, Sx.Ink, shape = CircleShape,
                        onClick = if (busy) null else vm::playWord) {
                        Icon(SxIcons.Volume, "Hear the word", Modifier.align(Alignment.Center).size(19.dp))
                    }
                }
                Gap(7)
                Text(word.ipa, style = SxType.MonoRow, color = Sx.Muted)
                if (dsMatch?.hinglishTip?.isNotBlank() == true) {
                    Gap(8)
                    Text(dsMatch.hinglishTip, style = SxType.BodySmall, color = Sx.BlueInk, textAlign = TextAlign.Center)
                }
                Gap(10)
                Canvas(Modifier.fillMaxWidth().height(70.dp)) {
                    val values = state.envelope
                    if (values.isEmpty() || state.phase == PronouncePhase.RECORDING) {
                        val wave = Path()
                        for (i in 0..120) {
                            val x = i / 120f
                            val y = .5f + (.15f + state.level * .24f) * kotlin.math.cos(x * 21) * (1f + .5f * kotlin.math.sin(7*x))
                            if (i == 0) wave.moveTo(0f, y*size.height) else wave.lineTo(x*size.width, y*size.height)
                        }
                        drawPath(wave, Sx.Ink, style = androidx.compose.ui.graphics.drawscope.Stroke(1.7.dp.toPx()))
                    } else values.forEachIndexed { i, v ->
                        val x = (i + .5f) * size.width / values.size
                        val a = (v * 1.4f).coerceIn(.04f, 1f) * center.y
                        drawLine(Sx.Ink, Offset(x,center.y-a), Offset(x,center.y+a), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
        Gap(15)
        if (result != null && !busy) {
            if (result.source == "gemini") {
                SxCard(Modifier.fillMaxWidth()) {
                    Column {
                        listOf("You said" to result.heardAs, "Target" to word.word).forEachIndexed { index, (caption, spoken) ->
                            if (index == 1) Hairline()
                            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(caption, color = Sx.Muted)
                                Text(spoken, Modifier.weight(1f), style = SxType.Option, textAlign = TextAlign.End)
                                Gutter()
                                StatusBadge(index == 1 || result.heardAs.equals(word.word, ignoreCase = true))
                            }
                        }
                    }
                }
                Gap(15)
            } else {
                Text("Audio analysis is unavailable. This tip comes from the lesson.", color = Sx.Muted)
                Gap(10)
            }
            NoteBox("Coaching note") { Hint(result.noteEn, result.noteHi, p.anchorLanguage) }
        } else if (!busy) {
            Text(if (vm.cloud) "Tap the speaker to hear the word. Your recording is sent for pronunciation feedback."
                else "Say the word after the example. In guest mode, your recording stays on this device and you get a lesson tip.",
                style = SxType.Body, color = Sx.Muted)
        }
        state.message?.let { Gap(); Text(it, color = Sx.Red) }
    }
}
