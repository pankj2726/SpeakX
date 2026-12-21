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

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import com.example.voice.LiveConnectionState
import kotlinx.coroutines.delay

@Composable
fun Live(vm: SpeakXViewModel, c: Catalog, back: () -> Unit) {
    val mode by vm.liveMode.collectAsStateWithLifecycle()
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val nickname = (profileState as? ProfileState.Ready)?.profile?.firstName.orEmpty().ifBlank { "friend" }
    val connection by vm.voice.liveState.collectAsStateWithLifecycle()
    val muted by vm.voice.isLiveMuted.collectAsStateWithLifecycle()
    val talking by vm.voice.isAiSpeaking.collectAsStateWithLifecycle()
    val speaking by vm.voice.isUserSpeaking.collectAsStateWithLifecycle()
    val turnRecording by vm.liveTurnRecording.collectAsStateWithLifecycle()
    val turnBusy by vm.liveTurnBusy.collectAsStateWithLifecycle()
    val caption by vm.voice.liveOutputCaption.collectAsStateWithLifecycle()
    val coachMood by vm.voice.coachMood.collectAsStateWithLifecycle()
    val coachGesture by vm.voice.coachGesture.collectAsStateWithLifecycle()
    val voiceError by vm.voice.voiceError.collectAsStateWithLifecycle()
    val connected = connection == LiveConnectionState.Connected
    val waiting = connection == LiveConnectionState.Connecting || turnBusy
    val start = microphone(vm, vm::startLive)
    val startTurn = microphone(vm, vm::recordAndReplyLiveTurn)
    val interview = mode is LiveMode.Interview
    var question by rememberSaveable { mutableIntStateOf(0) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var keyDraft by rememberSaveable { mutableStateOf(vm.voice.userOverrideApiKey()) }
    val coaches = VoiceCoaches.all
    val pagerState = rememberPagerState(
        initialPage = coaches.indexOfFirst { it.id == coach.id }.coerceAtLeast(0),
        pageCount = { coaches.size }
    )
    LaunchedEffect(pagerState.currentPage) {
        val chosen = coaches[pagerState.currentPage]
        if (chosen.id != coach.id) vm.selectVoiceCoach(chosen)
    }
    LaunchedEffect(Unit) {
        if (vm.voice.hasMicPermission() && connection == LiveConnectionState.Disconnected) {
            vm.startLive()
        }
    }
    val prompt = if (interview) c.roleplay.questions[question % c.roleplay.questions.size]
        else (mode as? LiveMode.Tutor)?.topic?.takeIf { it.isNotBlank() } ?: coach.defaultTopic
    val status = when {
        turnRecording -> "Listening to you (English / Hinglish)…"
        turnBusy -> "${coach.name} is thinking…"
        waiting -> "Connecting to ${coach.name}…"
        connected && muted -> "Microphone muted"
        connected && speaking -> "Listening to you (English / Hinglish)…"
        talking -> "${coach.name} is speaking…"
        connected -> "${coach.styleLabel} · English & Hinglish"
        connection is LiveConnectionState.Error -> (connection as LiveConnectionState.Error).message
        else -> "English & Hinglish · Tap Speak to talk with ${coach.name}"
    }
    Sheet(header = {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SxCard(
                Modifier.size(36.dp),
                Sx.White,
                Sx.Line,
                shape = RoundedCornerShape(9.dp),
                onClick = back
            ) {
                Icon(SxIcons.Close, "Close", Modifier.align(Alignment.Center).size(16.dp), tint = Sx.Ink)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Chip(
                    "● ${if (connected) "LIVE" else coach.styleLabel.uppercase()} · ${coach.accentLabel}",
                    background = Sx.BlueSoft,
                    foreground = Sx.BlueInk,
                    border = Sx.Line
                )
            }
            SxCard(
                color = if (vm.voice.hasDirectGeminiKey()) Sx.BlueSoft else Sx.White,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(8.dp),
                onClick = { showKeyDialog = true }
            ) {
                Text(
                    if (vm.voice.hasDirectGeminiKey()) "Gemini ✓" else "Gemini Key",
                    style = SxType.LabelMedium,
                    color = Sx.BlueInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }, footer = {
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)) {
            VoiceButton(if (muted) "Unmute" else "Mute", if (muted) SxIcons.Mic else SxIcons.MicOff,
                Sx.White, if (connected) Sx.Ink else Sx.Muted, connected, vm.voice::toggleLiveMute)
            val label = when {
                turnRecording -> "Listening"
                turnBusy -> "Thinking"
                waiting -> "Calling"
                connected -> if (muted) "Resume" else "Pause"
                connection is LiveConnectionState.Error -> "Talk Turn"
                else -> "Speak"
            }
            VoiceButton(label, SxIcons.MicWave, Sx.Ink, Sx.White, !waiting && !turnRecording, {
                when {
                    connected -> vm.voice.toggleLiveMute()
                    connection is LiveConnectionState.Error -> startTurn()
                    else -> start()
                }
            }, true)
            VoiceButton("End", SxIcons.Close, Color(0xFFFDECEC), Sx.NightEnd, true, back)
        }
    }) {
        Gap(10)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            userScrollEnabled = !connected && !waiting
        ) { pageIdx ->
            val item = coaches[pageIdx]
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (interview) "Job Interview" else item.name,
                    Modifier.fillMaxWidth(),
                    color = Sx.Ink,
                    style = SxType.DisplayXl.copy(fontStyle = FontStyle.Italic, fontSize = 40.sp, lineHeight = 44.sp),
                    textAlign = TextAlign.Center
                )
                Gap(4)
                MonoLabel("${item.styleLabel} · ${item.geminiVoice}", color = Sx.BlueInk)
                Gap(6)
                Text(
                    item.tagline,
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    color = Sx.Muted,
                    style = SxType.BodySmall,
                    textAlign = TextAlign.Center
                )
                Gap(16)
                val portraitRes = when (item.id) {
                    "arpana" -> R.drawable.img_avatar_01
                    "lily" -> R.drawable.img_avatar_04
                    "paul" -> R.drawable.img_avatar_09
                    else -> R.drawable.img_avatar_13
                }
                val activeHere = item.id == coach.id
                AnimatedCoachAvatar(
                    coach = item,
                    portraitRes = portraitRes,
                    isSpeaking = activeHere && talking,
                    isListening = activeHere && (speaking || turnRecording),
                    isThinking = activeHere && waiting,
                    mood = if (activeHere) coachMood else "smile",
                    gesture = if (activeHere) coachGesture else "wave",
                    reducedMotion = LocalReducedMotion.current
                )
            }
        }
        Gap(12)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            coaches.forEachIndexed { idx, _ ->
                val active = pagerState.currentPage == idx
                Box(
                    Modifier.size(width = if (active) 20.dp else 7.dp, height = 7.dp)
                        .clip(CircleShape)
                        .background(if (active) Sx.Blue else Sx.Line)
                )
            }
        }
        Gap(10)
        Text(voiceError ?: status, Modifier.fillMaxWidth(), color = Sx.Muted, style = SxType.BodySmall, textAlign = TextAlign.Center)
        Spring()
        Gap(14)
        Text(
            "“${if (caption.isNotEmpty()) caption else prompt}”",
            Modifier.fillMaxWidth().padding(horizontal = 20.dp), color = Sx.Ink,
            style = SxType.Quote.copy(fontStyle = FontStyle.Italic), textAlign = TextAlign.Center
        )
        Gap(16)
        val reduced = LocalReducedMotion.current
        var tick by remember { mutableIntStateOf(0) }
        LaunchedEffect(talking, speaking, reduced) {
            if (!reduced && (talking || speaking)) while (true) { delay(110); tick++ }
        }
        Canvas(Modifier.size(196.dp, 46.dp).align(Alignment.CenterHorizontally)) {
            repeat(17) { i ->
                val x = (i+.5f)*size.width/17
                val half = (.18f + .8f * kotlin.math.abs(kotlin.math.sin((i*7+tick)*.57f))) *
                    (1 - kotlin.math.abs(i-8)/14f)*center.y
                drawLine(if (i in listOf(4,6,9,12)) Sx.Blue else Sx.Line, Offset(x,center.y-half),
                    Offset(x,center.y+half), 3.dp.toPx(), StrokeCap.Round)
            }
        }
        Spring()
    }
    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = Sx.White,
            title = { Text("Gemini Live & 3.8 TTS", style = SxType.Title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste your Gemini API key once to unlock studio Gemini 3.8 Live & TTS voices (Kore, Aoede, Charon, Puck) for English & Hinglish directly on this device.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it.trim() },
                        placeholder = { Text("AIza…") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.voice.setCustomApiKey(keyDraft)
                    vm.voice.clearLiveErrorState()
                    showKeyDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun VoiceButton(label: String, icon: ImageVector, bg: Color, fg: Color, enabled: Boolean,
                        click: () -> Unit, big: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (big) 68.dp else 54.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .border(1.dp, if (fg == Sx.NightEnd) Sx.NightEnd.copy(alpha = 0.25f) else Sx.Line, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = click),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(if (big) 26.dp else 20.dp), tint = fg)
        }
        Gap(7)
        Text(label, color = if (big) Sx.Ink else fg, style = SxType.Nav)
    }
}

@Composable
fun Listening(vm: SpeakXViewModel, story: Story, back: () -> Unit) {
    val state by vm.story.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    var showText by rememberSaveable { mutableStateOf(false) }
    Sheet({ Top(back, "${story.source} · ${story.level}", true) }, {
        Actions {
            SxCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(49.dp).clip(CircleShape).background(Sx.Ink).clickable(onClick = vm::toggleStory),
                        contentAlignment = Alignment.Center) {
                        Icon(if (state.playing) SxIcons.Pause else SxIcons.Play, if (state.playing) "Pause" else "Play",
                            Modifier.size(20.dp), tint = Sx.White)
                    }
                    Gutter(14)
                    Column(Modifier.weight(1f)) {
                        SxProgressBar(state.progress)
                        Gap(9)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MonoLabel(ProgressEngine.formatClock((state.progress*story.durationSeconds).toInt()))
                            MonoLabel(ProgressEngine.formatClock(story.durationSeconds))
                        }
                    }
                }
            }
        }
    }) {
        Gap(6)
        Cover(R.drawable.img_story_station, 960f/713)
        Gap(16)
        MonoLabel("${story.author} · ${story.level} · ${story.minutesLabel}")
        Gap(4)
        Text(story.title, style = SxType.Display)
        Gap(8)
        Text(story.summary, color = Sx.Muted)
        Gap(6)
        MonoLabel("Long-press any word to translate, hear, define & save", color = Sx.BlueInk)
        Gap(12)
        SxCard(Modifier.fillMaxWidth(), Sx.Well) {
            Box(Modifier.padding(16.dp)) {
                InteractiveParagraph(
                    text = story.paragraphs.getOrNull(state.paragraph).orEmpty(),
                    highlighted = false,
                    onTapParagraph = { showText = !showText },
                    onWordLongPress = vm::lookupWord
                )
            }
        }
        if (state.finished && story.id == "story-04") {
            var selected by rememberSaveable { mutableIntStateOf(-1) }
            Gap(12)
            NoteBox("Vocabulary") {
                Text("In this story, what does platform mean?")
                listOf("A type of ticket", "The area beside a train track", "A notebook page").forEachIndexed { i, option ->
                    Row(Modifier.fillMaxWidth().clickable(enabled = selected < 0) {
                        selected = i
                        vm.checkVocabulary(i == 1)
                    }.padding(vertical = 10.dp)) {
                        RadioDot(selected == i)
                        Gutter()
                        Text(option)
                    }
                }
                if (selected >= 0) Text("A platform is where passengers wait to board a train.", color = Sx.Green)
            }
        }
        DetailLink(if (showText) "Hide transcript ↑" else "Read full story →") { showText = !showText }
        if (showText) story.paragraphs.forEachIndexed { i, paragraph ->
            InteractiveParagraph(
                text = paragraph,
                highlighted = i == state.paragraph,
                onTapParagraph = { vm.seekStory(i) },
                onWordLongPress = vm::lookupWord
            )
        }
    }
    lookupResult?.let { result ->
        val cleanId = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase() }
        val isSaved = savedWords.any { it.id.equals(cleanId, ignoreCase = true) }
        WordActionSheet(
            result = result,
            loading = lookupLoading,
            isSaved = isSaved,
            onPronounce = { vm.pronounceWord(result.word) },
            onToggleSave = { vm.toggleSaveWord(result, story.title) },
            onDismiss = vm::clearLookup
        )
    }
}

@Composable
fun Interview(vm: SpeakXViewModel, role: Roleplay, back: () -> Unit, start: () -> Unit) {
    val state by vm.roleplay.collectAsStateWithLifecycle()
    Sheet({ Top(back, "Roleplay", true) }, { Actions { PrimaryButton("Start Practice", start, enabled = !state.analyzing) } }) {
        Gap(6)
        Cover(R.drawable.img_roleplay_desk, 954f/696)
        Gap(16)
        Text(role.title.replace(" Simulator", "\nSimulator"), style = SxType.Display)
        Gap(8)
        Text(role.summary, color = Sx.Muted)
        Gap(15)
        SxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                MonoLabel("Opening question")
                Gap(5)
                Text("“${role.openingQuestion}”", style = SxType.Quote)
                Gap(15)
                Hairline()
                Gap(11)
                Row {
                    Column(Modifier.weight(1f)) { MonoLabel("Duration"); Text(role.duration) }
                    VerticalHairline(Modifier.height(33.dp))
                    Gutter(14)
                    Column(Modifier.weight(1f)) { MonoLabel("Rubric"); Text(role.rubric.joinToString(" · ")) }
                }
            }
        }
        if (state.analyzing) { Gap(); Text("Reviewing your answers…") }
        state.feedback?.let { feedback ->
            AlertDialog(onDismissRequest = vm::dismissRoleplayFeedback, title = { Text("Interview feedback", style = SxType.Title) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        MonoLabel(if (feedback.source == "seed") "Practice estimate" else "Coach review")
                        Gap()
                        Text("Clarity ${feedback.clarity}% · Tone ${feedback.tone}%")
                        Gap()
                        Text(feedback.summary)
                        feedback.tips.forEach { Gap(); Text("• $it") }
                    }
                }, confirmButton = { TextButton(vm::dismissRoleplayFeedback) { Text("Done") } })
        }
    }
}
