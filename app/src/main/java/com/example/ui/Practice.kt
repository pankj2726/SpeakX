package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FreshContentEngine
import com.example.data.ProgressEngine
import com.example.data.SpeakXStore
import com.example.data.UserProfile
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.MonoLabel
import com.example.ui.components.NeoSvgBadge
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.RadioDot
import com.example.ui.components.SpeakXIllustrations
import com.example.ui.components.StatusBadge
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxTopBar
import com.example.ui.components.WordArtBadge
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.PronouncePhase
import com.example.viewmodel.SpeakXViewModel

private data class PracticeTileSpec(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun Challenge(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit) {
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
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
        "grammar_challenge" -> {
            GrammarChallengeScreen(vm, p.anchorLanguage) { activeGame = null }
            return
        }
        "tense" -> {
            TenseMachineScreen(vm) { activeGame = null }
            return
        }
        "idiom" -> {
            McqGameRunner("Idiom practice", "Everyday idioms, decoded.", com.example.data.WebAppContent.idiomQuestions, vm) { activeGame = null }
            return
        }
        "word_match" -> {
            McqGameRunner("Word match", "Match words to their meanings.", com.example.data.WebAppContent.wordMatchQuestions, vm) { activeGame = null }
            return
        }
        "weekly" -> {
            McqGameRunner("Weekly test", "Eight questions across grammar and vocabulary.", com.example.data.WebAppContent.weeklyTestQuestions, vm) { activeGame = null }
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
        "trivia" -> {
            TriviaSprintScreen(vm) { activeGame = null }
            return
        }
    }

    val topBars = listOf(
        PracticeTileSpec("9-Type Quiz Lab", "${contentPack.questions.size} unique items", "9×", SxIcons.Pen, Sx.White) { activeGame = "quiz_lab" },
        PracticeTileSpec("Word-Match Timer", "60s HI–EN speed sprint", "60s", SxIcons.Play, Sx.White) { activeGame = "word_timer" },
        PracticeTileSpec("Trivia Sprint", "Live Open Trivia DB quiz", "LIVE", SxIcons.Book, Sx.White) { activeGame = "trivia" }
    )
    val gameTiles = listOf(
        PracticeTileSpec("Idiom Clues", "Guess from hints", "GAME", SxIcons.Book, Sx.White) { activeGame = "idiom_clues" },
        PracticeTileSpec("Grammar Challenge", "Hindi-speaker fixes", "DRILL", SxIcons.Pen, Sx.White) { activeGame = "grammar_challenge" },
        PracticeTileSpec("Tense Machine", "Time markers & verbs", "VERB", SxIcons.Sliders, Sx.White) { activeGame = "tense" },
        PracticeTileSpec("Speaking Challenge", "Timed short replies", "VOICE", SxIcons.Mic, Sx.White) { activeGame = "speaking" },
        PracticeTileSpec("Weekly Test", "Mixed checkpoint", "TEST", SxIcons.Book, Sx.White) { activeGame = "weekly" },
        PracticeTileSpec("Mistake Notebook", "Saved corrections", "FIX", SxIcons.Bookmark, Sx.White) { activeGame = "mistakes" }
    )
    val libraryTiles = listOf(
        PracticeTileSpec("Grammar", "${contentPack.grammarTopics.size} full guides", "RULES", SxIcons.Pen, Sx.White) { open(Page.GRAMMAR_GUIDE) },
        PracticeTileSpec("Dictionary & Library", "Words · Idioms · Slangs · Terms · Phrases", "SEAMLESS", SxIcons.Book, Sx.White) { open(Page.VOCABULARY) },
        PracticeTileSpec("Translate", "Hindi to natural English", "HI→EN", SxIcons.Chat, Sx.White) { open(Page.TRANSLATE_STUDIO) },
        PracticeTileSpec("Books", "5 live free book sources", "PD FREE", SxIcons.Book, Sx.White) { open(Page.STORIES_FEED) },
        PracticeTileSpec("Listening", "Real everyday clips", "AUDIO", SxIcons.Volume, Sx.White) { open(Page.LISTENING_STUDIO) },
        PracticeTileSpec("Notebook", "${savedWords.size} saved · SM-2 deck", "SAVED", SxIcons.BookmarkFilled, Sx.White) { open(Page.LIBRARY) }
    )

    Sheet {
        Gap(14)
        Row(
            Modifier.fillMaxWidth().semantics { heading() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Practice", Modifier.weight(1f), style = SxType.Display)
            Chip("Hub", background = Sx.White, foreground = Sx.NeoInk, border = Sx.NeoInk)
        }
        Text(
            "Games, quizzes, and your full seamless study library — all in one place.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )

        // SECTION 01: Top Games & Labs Bars/Tiles (replaces removed inline GRAMMAR CHECK card!)
        Gap(18)
        MonoLabel("01 Games & Labs", Modifier.semantics { heading() }, color = Sx.NeoInk)
        Gap(10)
        topBars.forEach { bar ->
            PracticeBarCard(bar)
            Gap(9)
        }
        gameTiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    PracticeGridTile(tile, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Gap(9)
        }

        // SECTION 02: Explore Libraries & Studios (moved FROM Learn Tab TO Practice Tab!)
        Gap(14)
        MonoLabel("02 Study Libraries & Studios", Modifier.semantics { heading() }, color = Sx.NeoInk)
        Gap(10)
        libraryTiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    PracticeGridTile(tile, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Gap(9)
        }

        // SECTION 03: Adaptive 3–5 daily tasks with local persistent completion
        val context = LocalContext.current
        val store = remember { SpeakXStore(context) }
        val todayKey = remember { ProgressEngine.clock(System.currentTimeMillis()).today }
        val dailyTasks = remember(todayKey, p.dailyMinutes, p.goals) {
            FreshContentEngine.adaptiveDailyTasks(todayKey, p.dailyMinutes, p.goals)
        }
        var doneTasks by remember(todayKey) { mutableStateOf(store.completedTaskIds(todayKey)) }

        Gap(16)
        Row(
            Modifier.fillMaxWidth().semantics { heading() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("03 Today's Tasks", color = Sx.NeoInk)
            Spacer(Modifier.weight(1f))
            Chip(
                "${doneTasks.count { t -> dailyTasks.any { it.id == t } }} / ${dailyTasks.size}",
                background = Sx.GreenSoft,
                foreground = Sx.Ink
            )
        }
        Gap(8)
        dailyTasks.forEach { task ->
            val checked = task.id in doneTasks
            SxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .semantics {
                        contentDescription = "${task.title}, ${if (checked) "completed" else "pending"}"
                        role = Role.Checkbox
                    },
                color = if (checked) Sx.GreenSoft else Sx.White,
                borderColor = if (checked) Sx.Green else Sx.Line,
                onClick = { doneTasks = store.toggleTaskCompleted(todayKey, task.id) }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioDot(checked)
                    Gutter(8)
                    EditorialSvgArt(
                        resId = SpeakXIllustrations.taskArtRes(task.title),
                        contentDescription = null,
                        width = 56.dp,
                        containerColor = Color.Transparent,
                        borderColor = Color.Transparent
                    )
                    Gutter(10)
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = SxType.CardTitle.copy(fontSize = 13.5.sp), color = Sx.Ink)
                        Text("${task.subtitle} · ${task.minutes}m", style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = Sx.Muted)
                    }
                }
            }
            Gap(8)
        }
        Gap(14)
    }
}

@Composable
private fun PracticeBarCard(spec: PracticeTileSpec) {
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 3.dp, start = 3.dp)
                .background(Sx.NeoInk, RoundedCornerShape(14.dp))
        )
        SxCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 3.dp, bottom = 3.dp)
                .heightIn(min = 66.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "${spec.title}: ${spec.subtitle}"
                    role = Role.Button
                },
            color = Sx.White,
            borderColor = Sx.NeoInk,
            borderWidth = 2.dp,
            shape = RoundedCornerShape(14.dp),
            onClick = spec.onClick
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorialSvgArt(
                    resId = SpeakXIllustrations.practiceTileRes(spec.title),
                    contentDescription = spec.title,
                    width = 60.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        spec.title,
                        style = SxType.CardTitle.copy(fontSize = 15.sp),
                        color = Sx.NeoInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        spec.subtitle,
                        style = SxType.BodySmall.copy(fontSize = 11.5.sp),
                        color = Sx.NeoInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Chip(spec.badge, background = Sx.White, foreground = Sx.NeoInk, border = Sx.NeoInk)
                Icon(SxIcons.ChevronRight, null, Modifier.size(18.dp), tint = Sx.NeoInk)
            }
        }
    }
}

@Composable
private fun PracticeGridTile(spec: PracticeTileSpec, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 3.dp, start = 3.dp)
                .background(Sx.NeoInk, RoundedCornerShape(14.dp))
        )
        SxCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 3.dp, bottom = 3.dp)
                .heightIn(min = 96.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "${spec.title}: ${spec.subtitle}"
                    role = Role.Button
                },
            color = Sx.White,
            borderColor = Sx.NeoInk,
            borderWidth = 2.dp,
            shape = RoundedCornerShape(14.dp),
            onClick = spec.onClick
        ) {
            Column(
                Modifier.fillMaxWidth().padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    EditorialSvgArt(
                        resId = SpeakXIllustrations.practiceTileRes(spec.title),
                        contentDescription = spec.title,
                        width = 66.dp,
                        containerColor = Color.Transparent,
                        borderColor = Color.Transparent
                    )
                    Spacer(Modifier.weight(1f))
                    MonoLabel(spec.badge, color = Sx.NeoInk)
                }
                Text(
                    spec.title,
                    style = SxType.CardTitle.copy(fontSize = 13.5.sp),
                    color = Sx.NeoInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    spec.subtitle,
                    style = SxType.BodySmall.copy(fontSize = 11.sp),
                    color = Sx.InkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
            Chip(if (result == null) "Pronunciation" else "Reviewed", background = Sx.WellSoft, foreground = Sx.Ink)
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
                WordArtBadge(
                    artKey = dsMatch?.artKey.orEmpty(),
                    wordFallback = word.word,
                    size = 82.dp,
                    monochrome = true
                )
                Gap(12)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text(word.word, style = SxType.DisplayXl, modifier = Modifier.weight(1f, fill = false))
                    Gutter(8)
                    SxCard(Modifier.size(48.dp), Sx.Well, Sx.Ink, shape = CircleShape,
                        onClick = if (busy) null else vm::playWord) {
                        Icon(SxIcons.Volume, "Hear the word", Modifier.align(Alignment.Center).size(19.dp))
                    }
                }
                Gap(7)
                Text(word.ipa, style = SxType.MonoRow, color = Sx.Muted)
                if (dsMatch?.hinglishTip?.isNotBlank() == true) {
                    Gap(8)
                    Text(dsMatch.hinglishTip, style = SxType.BodySmall, color = Sx.Muted, textAlign = TextAlign.Center)
                }
                Gap(10)
                Canvas(Modifier.fillMaxWidth().height(70.dp)) {
                    val values = state.envelope
                    if (values.isEmpty() || state.phase == PronouncePhase.RECORDING) {
                        val wave = Path()
                        for (i in 0..120) {
                            val x = i / 120f
                            val y = .5f + (.15f + state.level * .24f) * kotlin.math.cos(x * 21) * (1f + .5f * kotlin.math.sin(7 * x))
                            if (i == 0) wave.moveTo(0f, y * size.height) else wave.lineTo(x * size.width, y * size.height)
                        }
                        drawPath(wave, Sx.Ink, style = androidx.compose.ui.graphics.drawscope.Stroke(1.7.dp.toPx()))
                    } else values.forEachIndexed { i, v ->
                        val x = (i + .5f) * size.width / values.size
                        val a = (v * 1.4f).coerceIn(.04f, 1f) * center.y
                        drawLine(Sx.Ink, Offset(x, center.y - a), Offset(x, center.y + a), 2.dp.toPx(), StrokeCap.Round)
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
            Text(
                if (vm.cloud) "Tap the speaker to hear the word. Your recording is sent for pronunciation feedback."
                else "Say the word after the example. In guest mode, your recording stays on this device and you get a lesson tip.",
                style = SxType.Body,
                color = Sx.Muted
            )
        }
        state.message?.let { Gap(); Text(it, color = Sx.Red) }
    }
}
