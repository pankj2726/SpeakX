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
fun Live(vm: SpeakXViewModel, c: Catalog, open: (Page) -> Unit = {}, back: () -> Unit) {
    val mode by vm.liveMode.collectAsStateWithLifecycle()
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val activeProfile = (profileState as? ProfileState.Ready)?.profile
    val nickname = activeProfile?.firstName.orEmpty().ifBlank { "friend" }
    val connection by vm.voice.liveState.collectAsStateWithLifecycle()
    val muted by vm.voice.isLiveMuted.collectAsStateWithLifecycle()
    val talking by vm.voice.isAiSpeaking.collectAsStateWithLifecycle()
    val speaking by vm.voice.isUserSpeaking.collectAsStateWithLifecycle()
    val turnRecording by vm.liveTurnRecording.collectAsStateWithLifecycle()
    val turnBusy by vm.liveTurnBusy.collectAsStateWithLifecycle()
    val caption by vm.voice.liveOutputCaption.collectAsStateWithLifecycle()
    val userCaption by vm.voice.liveUserCaption.collectAsStateWithLifecycle()
    val micLevel by vm.voice.micLevel.collectAsStateWithLifecycle()
    val coachMood by vm.voice.coachMood.collectAsStateWithLifecycle()
    val coachGesture by vm.voice.coachGesture.collectAsStateWithLifecycle()
    val voiceError by vm.voice.voiceError.collectAsStateWithLifecycle()
    val connected = connection == LiveConnectionState.Connected
    val waiting = connection == LiveConnectionState.Connecting || turnBusy
    val start = microphone(vm, vm::startLive)
    val startTurn = microphone(vm, vm::recordAndReplyLiveTurn)
    val interview = mode is LiveMode.Interview
    var question by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        if (vm.voice.hasMicPermission() && connection == LiveConnectionState.Disconnected) {
            vm.startLive()
        }
    }
    val status = when {
        turnBusy -> "Thinking…"
        waiting -> "Connecting…"
        connected && muted -> "Microphone muted"
        talking -> "Tutor is speaking…"
        connection is LiveConnectionState.Error -> (connection as LiveConnectionState.Error).message
        else -> ""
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
                    "● ${if (connected) "LIVE" else "TUTOR"} · INDIAN ENGLISH",
                    background = Sx.BlueSoft,
                    foreground = Sx.BlueInk,
                    border = Sx.Line
                )
            }
            Spacer(Modifier.size(36.dp))
        }
    }, footer = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
        ) {
            VoiceButton(
                label = if (muted) "Unmute" else "Mute",
                icon = if (muted) SxIcons.Mic else SxIcons.MicOff,
                bg = if (muted) Sx.BlueSoft else Sx.White,
                fg = if (connected) Sx.Ink else Sx.Muted,
                enabled = connected,
                click = vm.voice::muteAndSendCurrentTurn
            )
            val label = when {
                turnRecording -> "Listening"
                turnBusy -> "Thinking"
                waiting -> "Calling"
                connected -> if (muted) "Resume" else "Pause"
                connection is LiveConnectionState.Error -> "Talk Turn"
                else -> "Speak"
            }
            VoiceButton(
                label = label,
                icon = if (connected && !muted) SxIcons.Pause else SxIcons.MicWave,
                bg = if (connected && !muted) Sx.Blue else Sx.BlueInk,
                fg = Sx.White,
                enabled = !waiting && !turnRecording,
                click = {
                    when {
                        connected -> vm.voice.toggleLiveMute()
                        connection is LiveConnectionState.Error -> startTurn()
                        else -> start()
                    }
                },
                big = true
            )
            VoiceButton(
                label = "End",
                icon = SxIcons.Close,
                bg = Color(0xFFFCEEEE),
                fg = Sx.NightEnd,
                enabled = true,
                click = back
            )
        }
    }) {
        Gap(12)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (interview) "Job Interview" else "SpeakX Tutor",
                Modifier.fillMaxWidth(),
                color = Sx.Ink,
                style = SxType.DisplayXl.copy(fontStyle = FontStyle.Italic, fontSize = 38.sp, lineHeight = 42.sp),
                textAlign = TextAlign.Center
            )
            Gap(4)
            MonoLabel(coach.geminiVoice, color = Sx.BlueInk)
            Gap(20)
            AnimatedCoachAvatar(
                coach = coach,
                portraitRes = coach.portraitRes,
                isSpeaking = talking,
                isListening = speaking || turnRecording,
                isThinking = waiting,
                mood = coachMood,
                gesture = coachGesture,
                reducedMotion = LocalReducedMotion.current
            )
        }
        if (status.isNotBlank()) {
            Gap(10)
            Text(voiceError ?: status, Modifier.fillMaxWidth(), color = Sx.Muted, style = SxType.BodySmall, textAlign = TextAlign.Center)
        } else if (voiceError != null) {
            Gap(10)
            Text(voiceError!!, Modifier.fillMaxWidth(), color = Sx.Muted, style = SxType.BodySmall, textAlign = TextAlign.Center)
        }
        Spring()
        val showUserCaption = (speaking || turnRecording) && !talking && userCaption.isNotEmpty()
        if (showUserCaption) {
            Gap(8)
            Text(
                "You: $userCaption",
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                color = Sx.BlueInk,
                style = SxType.BodySmall,
                textAlign = TextAlign.Center
            )
        }
        val showLiveCaption = talking && caption.isNotEmpty()
        if (showLiveCaption) {
            Gap(10)
            Text(
                "“$caption”",
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = Sx.Ink,
                style = SxType.Quote.copy(fontStyle = FontStyle.Italic),
                textAlign = TextAlign.Center
            )
        }
        val userActiveOnMic = (speaking || turnRecording) && !muted && !talking
        if (userActiveOnMic) {
            Gap(14)
            MonoLabel("Listening…",
                Modifier.align(Alignment.CenterHorizontally), color = Sx.BlueInk)
            Gap(8)
            val reduced = LocalReducedMotion.current
            var tick by remember { mutableIntStateOf(0) }
            LaunchedEffect(userActiveOnMic, reduced) {
                if (!reduced) while (true) { delay(70); tick++ }
            }
            val normalizedMic = (micLevel * 4.5f).coerceIn(0.08f, 1f)
            Canvas(Modifier.size(196.dp, 46.dp).align(Alignment.CenterHorizontally)) {
                repeat(17) { i ->
                    val x = (i + .5f) * size.width / 17
                    val shapeWeight = 1f - kotlin.math.abs(i - 8) / 14f
                    val shimmer = 0.45f + 0.55f * kotlin.math.abs(kotlin.math.sin((i * 5 + tick) * .45f))
                    val half = (0.14f + 0.86f * normalizedMic * shimmer) * shapeWeight * center.y
                    drawLine(
                        if (normalizedMic > 0.22f && i in 3..13) Sx.Blue else Sx.Line,
                        Offset(x, center.y - half),
                        Offset(x, center.y + half),
                        3.dp.toPx(),
                        StrokeCap.Round
                    )
                }
            }
        }
        Spring()
        var showTopics by remember { mutableStateOf(false) }
        SxCard(
            modifier = Modifier.fillMaxWidth(),
            color = Sx.CardSoft,
            borderColor = Sx.Line,
            onClick = { showTopics = !showTopics }
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MonoLabel("01 Conversation topics & practice tools", color = Sx.BlueInk)
                Text(if (showTopics) "Hide ↑" else "Explore ↓", style = SxType.ButtonSmall, color = Sx.BlueInk)
            }
        }
        if (showTopics) {
            Gap(8)
            val scenarios = listOf(
                "01 Your day" to "Everyday life warm-up",
                "02 Job interview" to "Introduce yourself at work",
                "03 Shopping" to "Ask, compare and decide",
                "04 At a restaurant" to "Order food & handle requests",
                "05 Travel & directions" to "Ask for & give directions",
                "06 With friends" to "Casual plans & small talk"
            )
            scenarios.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (title, sub) ->
                        SxCard(
                            modifier = Modifier.weight(1f),
                            color = Sx.White,
                            borderColor = Sx.Line,
                            onClick = {
                                vm.prepareLive(LiveMode.Tutor(title))
                                showTopics = false
                                start()
                            }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(title, style = SxType.CardTitle.copy(fontSize = 12.5.sp), color = Sx.Ink)
                                Text(sub, style = SxType.BodySmall.copy(fontSize = 10.5.sp), color = Sx.Muted)
                            }
                        }
                    }
                }
                Gap(6)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SxCard(Modifier.weight(1f), Sx.WellSoft, onClick = { open(Page.WORD) }) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Pronunciation", style = SxType.CardTitle.copy(fontSize = 12.5.sp))
                        Text("Words & clarity", style = SxType.BodySmall.copy(fontSize = 10.5.sp), color = Sx.Muted)
                    }
                }
                SxCard(Modifier.weight(1f), Sx.WellSoft, onClick = { open(Page.AI_CHAT) }) {
                    Column(Modifier.padding(10.dp)) {
                        Text("AI chat", style = SxType.CardTitle.copy(fontSize = 12.5.sp))
                        Text("Text & Hinglish", style = SxType.BodySmall.copy(fontSize = 10.5.sp), color = Sx.Muted)
                    }
                }
                SxCard(Modifier.weight(1f), Sx.WellSoft, onClick = { open(Page.PROGRESS) }) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Session history", style = SxType.CardTitle.copy(fontSize = 12.5.sp))
                        Text("${activeProfile?.totalSessions ?: 0} sessions saved", style = SxType.BodySmall.copy(fontSize = 10.5.sp), color = Sx.Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceButton(label: String, icon: ImageVector, bg: Color, fg: Color, enabled: Boolean,
                        click: () -> Unit, big: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(if (big) 64.dp else 52.dp).clip(RoundedCornerShape(if (big) 22.dp else 18.dp)).background(bg)
                .border(1.dp, if (fg == Sx.NightEnd) Sx.NightEnd.copy(alpha = 0.25f) else Sx.Line, RoundedCornerShape(if (big) 22.dp else 18.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = click),
            contentAlignment = Alignment.Center
        ) {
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
