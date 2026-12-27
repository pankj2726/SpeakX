package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Catalog
import com.example.data.ProgressEngine
import com.example.data.Story
import com.example.data.WordLookupHelper
import com.example.data.Roleplay
import com.example.ui.components.Hairline
import com.example.ui.components.LiveTutorPortraitStage
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.RadioDot
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxProgressBar
import com.example.ui.components.VerticalHairline
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.LiveMode
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveConnectionState
import kotlinx.coroutines.delay

/**
 * Exact `SpeakX_Profile (2).html` & `SpeakX_Live_Expressions (1).html` `.studio` Live Tutor screen:
 *  - Left `.iconbtn` back + top-right `"${coach.name} ↗"` shortcut to Choose Tutor
 *  - Italic serif `SpeakX Tutor` + subtle timer subtitle
 *  - `#liveArt` pastel arch portrait stage (`45% 45% 18px 18px`) with 32 expressive poses
 *  - Disappearing live captions (TalkBack-safe timeout, zero Firebase tier error text)
 *  - `.live-actions`: Mute (mic-only, never stops session), classic obsidian circular mic, `#FCE6E2` End
 */
@Composable
fun Live(vm: SpeakXViewModel, c: Catalog, open: (Page) -> Unit = {}, back: () -> Unit) {
    val mode by vm.liveMode.collectAsStateWithLifecycle()
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val connection by vm.voice.liveState.collectAsStateWithLifecycle()
    val muted by vm.voice.isLiveMuted.collectAsStateWithLifecycle()
    val paused by vm.voice.isLivePaused.collectAsStateWithLifecycle()
    val streaming by vm.voice.isAiSpeaking.collectAsStateWithLifecycle()
    val playback by vm.voice.isSpeaking.collectAsStateWithLifecycle()
    val generating by vm.voice.isSynthesizing.collectAsStateWithLifecycle()
    val talking = streaming || playback
    val speaking by vm.voice.isUserSpeaking.collectAsStateWithLifecycle()
    val turnRecording by vm.liveTurnRecording.collectAsStateWithLifecycle()
    val turnBusy by vm.liveTurnBusy.collectAsStateWithLifecycle()
    val caption by vm.voice.liveOutputCaption.collectAsStateWithLifecycle()
    val userCaption by vm.voice.liveUserCaption.collectAsStateWithLifecycle()
    val micLevel by vm.voice.micLevel.collectAsStateWithLifecycle()
    val coachMood by vm.voice.coachMood.collectAsStateWithLifecycle()
    val transport by vm.voice.liveTransport.collectAsStateWithLifecycle()

    val connected = connection == LiveConnectionState.Connected
    val waiting = connection == LiveConnectionState.Connecting || turnBusy || (connected && generating && !talking)
    val listening = (speaking || turnRecording) && !muted && !paused
    val startLive = microphone(vm, vm::startLive)
    val interview = mode is LiveMode.Interview

    LaunchedEffect(coach.id, mode, connected) {
        if (!connected && connection !is LiveConnectionState.Connecting) {
            vm.prewarmLive()
        }
    }
    DisposableEffect(Unit) {
        onDispose { vm.voice.invalidatePrewarmedSession() }
    }

    val ctx = LocalContext.current
    val baseReduced = LocalReducedMotion.current
    val osReduced = remember { mutableStateOf(baseReduced) }
    DisposableEffect(ctx, baseReduced) {
        val resolver = ctx.contentResolver
        val uri = android.provider.Settings.Global.getUriFor(android.provider.Settings.Global.ANIMATOR_DURATION_SCALE)
        fun readScale(): Boolean = baseReduced || (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) ||
            runCatching {
                android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) < 0.05f
            }.getOrDefault(false)
        osReduced.value = readScale()
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { osReduced.value = readScale() }
        }
        runCatching { resolver.registerContentObserver(uri, false, observer) }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }
    val effectiveReduced = osReduced.value
    val talkBackActive = remember(ctx) {
        runCatching {
            val am = ctx.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as? android.view.accessibility.AccessibilityManager
            am?.isTouchExplorationEnabled == true
        }.getOrDefault(false)
    }
    val captionHideMs = if (talkBackActive) 12000L else 6000L

    // Live session timer (only runs while connected and not paused)
    var elapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(connected, paused) {
        if (!connected) {
            elapsedSec = 0
        } else {
            while (connected && !paused) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    // Expressive pose mapping matching SpeakX_Live_Expressions (1).html (32 poses across 4 tutor families)
    val expression = when {
        paused -> "listening"
        talking -> if (coachMood.equals("encouraging", true)) "encouraging" else "speaking"
        waiting -> when (elapsedSec % 3) {
            1 -> "focused"
            2 -> "thinking"
            else -> "thinking"
        }
        listening -> if (micLevel > 0.35f) "curious" else "listening"
        connected && muted -> "listening"
        connected -> if (coachMood.equals("happy", true) || coachMood.equals("delighted", true)) "delighted" else "listening"
        else -> "ready"
    }

    val statusTitle = (connection as? LiveConnectionState.Error)?.message ?: when {
        paused -> "Practice paused"
        waiting -> "One moment…"
        talking -> "${coach.name} is speaking"
        listening -> "Your turn"
        connected && muted -> "Microphone muted"
        connected -> "Your turn"
        else -> "Ready when you are"
    }

    val activeCaptionText = when {
        talking && caption.isNotBlank() -> caption
        listening && userCaption.isNotBlank() -> userCaption
        paused -> "Resume when you’re ready."
        connection is LiveConnectionState.Error -> ""
        !connected -> "Start a short conversation with ${coach.name}."
        else -> caption
    }
    val isUserCap = !talking && listening && userCaption.isNotBlank()
    var captionVisible by remember { mutableStateOf(true) }
    LaunchedEffect(activeCaptionText, talking, listening, connected, paused, captionHideMs) {
        if (!connected || paused) {
            captionVisible = true
        } else if (activeCaptionText.isNotBlank()) {
            captionVisible = true
            delay(captionHideMs)
            if (!talking && !isUserCap) captionVisible = false
        } else {
            captionVisible = false
        }
    }

    var showActivities by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
    ) {
        // Exact `.tbar` + `.modes` shared header (`Voice` | `Chat`)
        TutorSharedHeader(
            tutorName = coach.name,
            isChatActive = false,
            onBack = back,
            onPickTutor = { open(Page.TUTOR_SELECT) },
            onEndSession = {
                if (connected || paused) showEndConfirm = true else back()
            },
            onSelectVoice = { },
            onSelectChat = { open(Page.AI_CHAT) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 21.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (interview) "Job Interview" else "SpeakX Tutor",
                    style = SxType.DisplayXl.copy(
                        fontFamily = Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 31.sp,
                        lineHeight = 35.sp
                    ),
                    color = Sx.Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                val timerText = if (connected || paused) {
                    "${coach.name} · ${elapsedSec / 60}:${(elapsedSec % 60).toString().padStart(2, '0')}"
                } else {
                    coach.name
                }
                Text(timerText, style = SxType.BodySmall, color = Sx.Muted, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(6.dp))

            // Official `#liveArt` pastel arch portrait stage with 32 expressive poses!
            LiveTutorPortraitStage(
                voiceId = coach.id,
                expression = expression,
                isSpeaking = talking,
                isListening = listening,
                isThinking = waiting,
                isPaused = paused,
                micLevel = micLevel,
                reducedMotion = effectiveReduced,
                contentDescription = "${coach.name} is $expression"
            )

            // `.sayBox`: status headline + disappearing caption (TalkBack polite region)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .padding(top = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    statusTitle,
                    style = SxType.Title.copy(fontSize = 24.sp, lineHeight = 28.sp),
                    color = Sx.Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(5.dp))
                AnimatedVisibility(
                    visible = captionVisible && activeCaptionText.isNotBlank(),
                    enter = if (effectiveReduced) EnterTransition.None else fadeIn(),
                    exit = if (effectiveReduced) ExitTransition.None else fadeOut()
                ) {
                    Text(
                        if (isUserCap) "You: $activeCaptionText" else activeCaptionText,
                        style = SxType.Body,
                        color = Sx.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            // Exact `#callKeys` 3 chunky rounded colorful tiles (Mute #E4EDF9 | Start #203C34 | Activities #FFE6AB)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallKeyTile(
                    label = if (muted) "Unmute" else "Mute",
                    icon = if (muted) SxIcons.MicOff else SxIcons.Volume,
                    bg = Sx.VoiceMuteTile,
                    fg = Color(0xFF201F24),
                    onClick = { if (connected) vm.voice.toggleLiveMute() },
                    modifier = Modifier.weight(1f)
                )
                val centerLabel = when {
                    paused -> "Resume"
                    connected -> "Pause"
                    else -> "Start"
                }
                CallKeyTile(
                    label = centerLabel,
                    icon = if (connected && !paused) SxIcons.Pause else SxIcons.Mic,
                    bg = Sx.VoiceForest,
                    fg = Sx.VoiceForestInk,
                    onClick = {
                        if (connected) vm.voice.toggleLivePause() else startLive()
                    },
                    modifier = Modifier.weight(1.34f)
                )
                CallKeyTile(
                    label = "Activities",
                    icon = SxIcons.Tiles,
                    bg = Sx.VoiceActivitiesTile,
                    fg = Color(0xFF201F24),
                    onClick = { showActivities = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Exact `.toText` outlined pill (`Switch to chat →`)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Transparent)
                    .border(1.dp, Sx.ProtoComposeLine, RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) { open(Page.AI_CHAT) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(SxIcons.Chat, null, tint = Sx.Ink, modifier = Modifier.size(19.dp))
                Text("Switch to chat", style = SxType.Button.copy(fontSize = 15.sp), color = Sx.Ink)
                Icon(SxIcons.ArrowRight, null, tint = Sx.Ink, modifier = Modifier.size(19.dp))
            }

            val footNote = when {
                connected && transport.isNotBlank() && transport != "Ready" -> "Active · $transport · en-IN"
                vm.aiAvailable -> "Gemini Live voice ready · Hands-free"
                else -> "Hands-free conversation"
            }
            Text(
                footNote,
                style = SxType.BodySmall,
                color = Sx.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
            )
        }
    }

    if (showActivities) {
        TutorActivitiesMenuSheet(
            onPickQuiz = { open(Page.AI_CHAT) },
            onPickShuffle = { open(Page.AI_CHAT) },
            onPickWriting = { open(Page.AI_CHAT) },
            onPickReading = { open(Page.HOME) },
            onDismiss = { showActivities = false }
        )
    }
    if (showEndConfirm) {
        EndSessionConfirmSheet(
            onConfirmEnd = back,
            onDismiss = { showEndConfirm = false }
        )
    }
}

@Composable
private fun CallKeyTile(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 75.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
        Text(
            label,
            style = SxType.ButtonSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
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
                            MonoLabel(ProgressEngine.formatClock((state.progress * story.durationSeconds).toInt()))
                            MonoLabel(ProgressEngine.formatClock(story.durationSeconds))
                        }
                    }
                }
            }
        }
    }) {
        Gap(6)
        Cover(R.drawable.img_story_station, 960f / 713)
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
            onPronounce = { vm.pronounceWordWithAudio(result.word, result.audioUrl) },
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
        Cover(R.drawable.img_roleplay_desk, 954f / 696)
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
            AlertDialog(
                onDismissRequest = vm::dismissRoleplayFeedback,
                title = { Text("Interview feedback", style = SxType.Title) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        MonoLabel(if (feedback.source == "seed") "Practice estimate" else "Coach review")
                        Gap()
                        Text("Clarity ${feedback.clarity}% · Tone ${feedback.tone}%")
                        Gap()
                        Text(feedback.summary)
                        feedback.tips.forEach { Gap(); Text("• $it") }
                    }
                },
                confirmButton = { TextButton(vm::dismissRoleplayFeedback) { Text("Done") } }
            )
        }
    }
}
