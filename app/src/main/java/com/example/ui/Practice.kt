package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
            BankMcqGameRunner(
                quizId = "quiz-idiom-practice",
                title = "Idiom practice",
                subtitle = "Everyday idioms, decoded.",
                typesFilter = setOf("idiom_in_context"),
                fallback = com.example.data.WebAppContent.idiomQuestions,
                vm = vm,
                anchorLanguage = p.anchorLanguage
            ) { activeGame = null }
            return
        }
        "word_match" -> {
            BankMcqGameRunner(
                quizId = "quiz-word-match",
                title = "Word match",
                subtitle = "Match words to their meanings.",
                typesFilter = setOf("hindi_to_english", "english_to_hindi", "multiple_choice"),
                fallback = com.example.data.WebAppContent.wordMatchQuestions,
                vm = vm,
                anchorLanguage = p.anchorLanguage
            ) { activeGame = null }
            return
        }
        "weekly" -> {
            BankMcqGameRunner(
                quizId = "quiz-weekly-test",
                title = "Weekly test",
                subtitle = "Fresh mixed checkpoint across chapters.",
                typesFilter = emptySet(),
                roundSize = 10,
                fallback = com.example.data.WebAppContent.weeklyTestQuestions,
                vm = vm,
                anchorLanguage = p.anchorLanguage
            ) { activeGame = null }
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
        PracticeTileSpec("9-Type Quiz Lab", "9 question types · ${contentPack.questions.size} items", "9×", SxIcons.Pen, Sx.ProtoYellow) { activeGame = "quiz_lab" },
        PracticeTileSpec("Word-Match Timer", "60-second HI–EN sprint", "60s", SxIcons.Play, Sx.ProtoPink) { activeGame = "word_timer" }
    )
    val gameTiles = listOf(
        PracticeTileSpec("Idiom Clues", "Guess from hints", "GAME", SxIcons.Book, Sx.ProtoLav) { activeGame = "idiom_clues" },
        PracticeTileSpec("Grammar Challenge", "Natural English fixes", "DRILL", SxIcons.Pen, Sx.BlueSoft) { activeGame = "grammar_challenge" },
        PracticeTileSpec("Tense Machine", "Time markers & verbs", "VERB", SxIcons.Sliders, Sx.GreenSoft) { activeGame = "tense" },
        PracticeTileSpec("Speaking Challenge", "Timed short replies", "VOICE", SxIcons.Mic, Sx.ProtoYellow) { activeGame = "speaking" },
        PracticeTileSpec("Weekly Test", "Mixed checkpoint", "TEST", SxIcons.Book, Sx.Well) { activeGame = "weekly" },
        PracticeTileSpec("Mistake Notebook", "Saved corrections", "FIX", SxIcons.Bookmark, Sx.ProtoPink) { activeGame = "mistakes" }
    )
    val triviaBar = PracticeTileSpec("Quick-Fire Trivia", "Daily challenge · EN + HI · anti-repeat", "QUIZ", SxIcons.Book, Sx.ProtoTeal) { activeGame = "trivia" }
    val libraryTiles = listOf(
        PracticeTileSpec("Grammar", "${contentPack.grammarTopics.size} full guides", "RULES", SxIcons.Pen, Sx.ProtoYellow) { open(Page.GRAMMAR_GUIDE) },
        PracticeTileSpec("Dictionary & Library", "Words · Idioms · Slangs · Terms · Phrases", "SEAMLESS", SxIcons.Book, Sx.BlueSoft) { open(Page.VOCABULARY) },
        PracticeTileSpec("Translate", "Hindi to natural English", "HI→EN", SxIcons.Chat, Sx.ProtoTeal) { open(Page.TRANSLATE_STUDIO) },
        PracticeTileSpec("Books", "9 live free book sources", "PD FREE", SxIcons.Book, Sx.ProtoLav) { open(Page.STORIES_FEED) },
        PracticeTileSpec("Listening", "Real everyday clips", "AUDIO", SxIcons.Volume, Sx.ProtoPink) { open(Page.LISTENING_STUDIO) },
        PracticeTileSpec("Notebook", "${savedWords.size} saved · SM-2 deck", "SAVED", SxIcons.BookmarkFilled, Sx.GreenSoft) { open(Page.LIBRARY) },
        PracticeTileSpec("AI Studio", "Docs · Score · Search · Live Translate", "GEMINI", SxIcons.Tiles, Sx.BlueSoft) { open(Page.AI_TOOLS) },
        PracticeTileSpec("Knowledge Hub", "Phrases · Verbs · Roots · Free Guides", "HUB", SxIcons.Book, Sx.ProtoTeal) { open(Page.KNOWLEDGE_HUB) }
    )

    Sheet {
        Gap(12)
        Text("Practice", style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 34.sp), modifier = Modifier.semantics { heading() })
        Gap(4)
        Text(
            "Games, quizzes and your study library.",
            style = SxType.Body,
            color = Sx.Muted
        )

        Gap(16)
        DailyWarmupCard(vm)

        // SECTION 01: Games & labs (exact prototype wide top bars + 2-col tinted `.tile` grid)
        Gap(22)
        Text("Games & labs", style = SxType.Title.copy(fontSize = 23.sp), modifier = Modifier.semantics { heading() }, color = Sx.Ink)
        Gap(11)
        topBars.forEach { bar ->
            PracticeBarCard(bar)
            Gap(10)
        }
        gameTiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    PracticeGridTile(tile, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Gap(10)
        }
        PracticeBarCard(triviaBar)
        Gap(10)

        // SECTION 02: Study libraries & studios (exact prototype 2-col `.tile` grid)
        Gap(14)
        Text("Study libraries & studios", style = SxType.Title.copy(fontSize = 23.sp), modifier = Modifier.semantics { heading() }, color = Sx.Ink)
        Gap(11)
        libraryTiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    PracticeGridTile(tile, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Gap(10)
        }

        // SECTION 03: Adaptive 3–5 daily tasks with local persistent completion
        val context = LocalContext.current
        val store = remember { SpeakXStore(context) }
        val todayKey = remember { ProgressEngine.clock(System.currentTimeMillis()).today }
        val dailyTasks = remember(todayKey, p.dailyMinutes, p.goals) {
            FreshContentEngine.adaptiveDailyTasks(todayKey, p.dailyMinutes, p.goals)
        }
        var doneTasks by remember(todayKey) { mutableStateOf(store.completedTaskIds(todayKey)) }

        Gap(14)
        Row(
            Modifier.fillMaxWidth().semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Today’s tasks", style = SxType.Title.copy(fontSize = 23.sp), color = Sx.Ink)
            Text(
                "${doneTasks.count { t -> dailyTasks.any { it.id == t } }}/${dailyTasks.size}",
                style = SxType.BodySmall,
                color = Sx.Muted
            )
        }
        Gap(11)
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
                borderColor = if (checked) Sx.ProtoCorrectLine else Sx.Line,
                shape = RoundedCornerShape(13.dp),
                onClick = { doneTasks = store.toggleTaskCompleted(todayKey, task.id) }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (checked) Sx.Ink else Color.Transparent)
                            .border(1.dp, if (checked) Sx.Ink else Sx.ProtoCheckIdle, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checked) Icon(SxIcons.Check, null, tint = Sx.White, modifier = Modifier.size(13.dp))
                    }
                    EditorialSvgArt(
                        resId = SpeakXIllustrations.taskArtRes(task.title),
                        contentDescription = null,
                        width = 53.dp
                    )
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = SxType.CardTitle.copy(fontSize = 14.sp), color = Sx.Ink)
                        Text("${task.subtitle} · ${task.minutes}m", style = SxType.BodySmall, color = Sx.Muted)
                    }
                }
            }
            Gap(9)
        }
        Gap(14)
    }
}

@Composable
private fun PracticeBarCard(spec: PracticeTileSpec) {
    com.example.ui.components.ProtoTile(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${spec.title}: ${spec.subtitle}"
                role = Role.Button
            },
        color = spec.tint,
        onClick = spec.onClick
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 90.dp).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            EditorialSvgArt(
                resId = SpeakXIllustrations.practiceTileRes(spec.title),
                contentDescription = spec.title,
                width = 86.dp,
                containerColor = Color.Transparent,
                borderColor = Color.Transparent
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    spec.title,
                    style = SxType.CardTitle.copy(fontSize = 15.sp),
                    color = Sx.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    spec.subtitle,
                    style = SxType.BodySmall.copy(fontSize = 12.sp),
                    color = Sx.InkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("›", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
        }
    }
}

@Composable
private fun PracticeGridTile(spec: PracticeTileSpec, modifier: Modifier = Modifier) {
    com.example.ui.components.ProtoTile(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "${spec.title}: ${spec.subtitle}"
                role = Role.Button
            },
        color = spec.tint,
        onClick = spec.onClick
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 126.dp).padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                EditorialSvgArt(
                    resId = SpeakXIllustrations.practiceTileRes(spec.title),
                    contentDescription = spec.title,
                    width = 100.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent
                )
            }
            Text(
                spec.title,
                style = SxType.CardTitle.copy(fontSize = 14.sp),
                color = Sx.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                spec.subtitle,
                style = SxType.BodySmall.copy(fontSize = 12.sp),
                color = Sx.InkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
            val slip = result.commonSlip.ifBlank { word.slip }
            val shownIpa = result.ipa.ifBlank { word.ipa }
            if (result.source == "gemini") {
                SxCard(Modifier.fillMaxWidth()) {
                    Column {
                        listOf("You said" to result.heardAs, "Target" to word.word, "IPA" to shownIpa).forEachIndexed { index, (caption, spoken) ->
                            if (index > 0) Hairline()
                            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(caption, color = Sx.Muted)
                                Text(spoken, Modifier.weight(1f), style = SxType.Option, textAlign = TextAlign.End)
                                if (index < 2) {
                                    Gutter()
                                    StatusBadge(index == 1 || result.heardAs.equals(word.word, ignoreCase = true))
                                }
                            }
                        }
                    }
                }
                Gap(12)
            } else {
                Text(
                    state.message ?: "Offline coaching mode — showing built-in pronunciation tip.",
                    color = Sx.Muted
                )
                Gap(10)
            }
            if (slip.isNotBlank()) {
                NoteBox("Common slip (Indian English)", color = Sx.WellSoft) {
                    Text(slip, style = SxType.BodySmall, color = Sx.Ink)
                }
                Gap(12)
            }
            NoteBox("Coaching note") { Hint(result.noteEn, result.noteHi, p.anchorLanguage) }
        } else if (!busy) {
            Text(
                if (vm.cloud) "Tap the speaker to hear the word. Your recording is sent to the AI tutor for pronunciation feedback."
                else "Sign in with Google for AI pronunciation scoring. You can still listen to the word and view lesson tips offline.",
                style = SxType.Body,
                color = Sx.Muted
            )
        }
        state.message?.let { Gap(); Text(it, color = Sx.Red) }
    }
}
