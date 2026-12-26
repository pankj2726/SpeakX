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
    val micLevelState = vm.voice.micLevel.collectAsStateWithLifecycle()
    val coachMood by vm.voice.coachMood.collectAsStateWithLifecycle()
    val coachGesture by vm.voice.coachGesture.collectAsStateWithLifecycle()
    val voiceError by vm.voice.voiceError.collectAsStateWithLifecycle()
    val connected = connection == LiveConnectionState.Connected
    val waiting = connection == LiveConnectionState.Connecting || turnBusy
    val start = microphone(vm, vm::startLive)
    val startTurn = microphone(vm, vm::recordAndReplyLiveTurn)
    val interview = mode is LiveMode.Interview
    val paidLiveEnabled = com.example.BuildConfig.ENABLE_PAID_LIVE_VOICE
    var question by rememberSaveable { mutableIntStateOf(0) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val baseReduced = LocalReducedMotion.current
    val osReduced = remember { mutableStateOf(baseReduced) }
    DisposableEffect(ctx, baseReduced) {
        val resolver = ctx.contentResolver
        val uri = android.provider.Settings.Global.getUriFor(android.provider.Settings.Global.ANIMATOR_DURATION_SCALE)
        fun readScale(): Boolean = baseReduced || !android.animation.ValueAnimator.areAnimatorsEnabled() ||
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
    val captionHideMs = if (talkBackActive) 6000L else 2800L
    LaunchedEffect(paidLiveEnabled) {
        if (paidLiveEnabled && vm.voice.hasMicPermission() && connection == LiveConnectionState.Disconnected) {
            vm.startLive()
        }
    }
    val status = when {
        turnBusy -> "Thinking…"
        waiting -> "Connecting to Gemini Live (${coach.geminiVoice})…"
        connected && muted -> "Microphone muted"
        talking -> "Tutor is speaking…"
        connection is LiveConnectionState.Error -> (connection as LiveConnectionState.Error).message
        !paidLiveEnabled -> "Tap Speak to practice with ${coach.geminiVoice}"
        else -> "Ready · Gemini Voice ${coach.geminiVoice} (${coach.toneDescriptor})"
    }
    Box(Modifier.fillMaxSize().background(Sx.LiveBg)) {
    Sheet(header = {
        // #12 Removed "• TUTOR · INDIAN ENGLISH" top chip; pure white studio stage (pin.it/wnCarNH5N)
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SxCard(
                Modifier.size(48.dp),
                Sx.LiveSurface,
                Sx.LiveBorder,
                shape = RoundedCornerShape(14.dp),
                onClick = back
            ) {
                Icon(SxIcons.Close, "Close live voice", Modifier.align(Alignment.Center).size(18.dp), tint = Sx.LiveInk)
            }
            Spacer(Modifier.weight(1f))
        }
    }, footer = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)
        ) {
            // #17 Mute button strictly mutes/unmutes microphone — never stops or ends the conversation
            VoiceButton(
                label = if (muted) "Unmute" else "Mute",
                icon = if (muted) SxIcons.MicOff else SxIcons.Mic,
                bg = if (muted) Sx.LiveMutedActiveBg else Sx.LiveSurface,
                fg = if (muted) Sx.LiveMutedActiveInk else Sx.LiveInk,
                border = if (muted) Sx.LiveMutedActiveBorder else Sx.LiveBorder,
                enabled = true,
                click = {
                    if (connected) vm.voice.toggleLiveMute()
                }
            )
            val centerLabel = when {
                turnRecording -> "Listening"
                turnBusy -> "Thinking"
                waiting -> "Calling"
                connected -> if (muted) "Mic muted" else "Live"
                connection is LiveConnectionState.Error -> "Talk Turn"
                else -> "Speak"
            }
            // Classic minimal obsidian Speak mic button (no particle/orb clutter inside button!)
            VoiceButton(
                label = centerLabel,
                icon = when {
                    muted -> SxIcons.MicOff
                    speaking || turnRecording || connected -> SxIcons.MicWave
                    else -> SxIcons.Mic
                },
                bg = if (muted) Sx.LiveMutedActiveBg else Sx.Ink,
                fg = if (muted) Sx.LiveMutedActiveInk else Sx.White,
                border = if (muted) Sx.LiveMutedActiveBorder else Sx.Ink,
                big = true,
                enabled = !waiting && !turnRecording && !connected,
                click = {
                    when {
                        !paidLiveEnabled -> startTurn()
                        connection is LiveConnectionState.Error -> startTurn()
                        !connected -> start()
                    }
                }
            )
            VoiceButton(
                label = "End",
                icon = SxIcons.Close,
                bg = Sx.LiveDangerBg,
                fg = Sx.LiveDangerInk,
                border = Sx.LiveDangerBorder,
                enabled = true,
                click = back
            )
        }
    }) {
        Gap(16)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val ribbonWidth = minOf(maxWidth * 0.96f, 340.dp)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // #13 Removed "KORE" label below title
                Text(
                    if (interview) "Job Interview" else "SpeakX Tutor",
                    Modifier.fillMaxWidth(),
                    color = Sx.LiveInk,
                    style = SxType.DisplayXl.copy(fontStyle = FontStyle.Italic, fontSize = 36.sp, lineHeight = 40.sp),
                    textAlign = TextAlign.Center
                )
                Gap(26)
                // Luminous Apple cursive "hello" neon ribbon element (pin.it/17trAORyW)
                Box(
                    Modifier.semantics {
                        contentDescription = if (talking) "Tutor is speaking"
                            else if (speaking || turnRecording) "Listening to you"
                            else if (waiting) "Connecting"
                            else "SpeakX Tutor neon voice ribbon"
                    }
                ) {
                    SiriMotionOrb(
                        isAiSpeaking = talking,
                        isUserSpeaking = speaking || turnRecording,
                        isThinking = waiting,
                        isMuted = muted,
                        micLevel = micLevelState.value,
                        reducedMotion = effectiveReduced,
                        voiceId = coach.id,
                        modifier = Modifier.width(ribbonWidth).height(210.dp)
                    )
                }
            }
        }
        if (status.isNotBlank()) {
            Gap(10)
            Text(voiceError ?: status, Modifier.fillMaxWidth(), color = Sx.LiveMuted, style = SxType.BodySmall, textAlign = TextAlign.Center)
        } else if (voiceError != null) {
            Gap(10)
            Text(voiceError!!, Modifier.fillMaxWidth(), color = Sx.LiveMuted, style = SxType.BodySmall, textAlign = TextAlign.Center)
        }
        // #15 Disappearing live captions as tutor or learner speaks (TalkBack-safe timeout)
        var captionVisible by remember { mutableStateOf(false) }
        val activeText = when {
            talking && caption.isNotBlank() -> caption
            (speaking || turnRecording) && userCaption.isNotBlank() -> userCaption
            else -> ""
        }
        val activeIsUser = !talking && (speaking || turnRecording) && userCaption.isNotBlank()
        LaunchedEffect(activeText, talking, speaking, turnRecording, captionHideMs) {
            if (activeText.isNotBlank()) {
                captionVisible = true
                delay(captionHideMs)
                if (!talking && !speaking && !turnRecording) captionVisible = false
            } else {
                captionVisible = false
            }
        }
        Gap(12)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 76.dp).semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = captionVisible && activeText.isNotBlank(),
                enter = if (effectiveReduced) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.fadeIn(),
                exit = if (effectiveReduced) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeOut()
            ) {
                Text(
                    if (activeIsUser) "You: $activeText" else "“$activeText”",
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    color = if (activeIsUser) Sx.LiveMuted else Sx.LiveCaption,
                    style = if (activeIsUser) SxType.BodySmall else SxType.Quote.copy(fontStyle = FontStyle.Italic),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // #14 Removed bottom "01 CONVERSATION TOPICS & PRACTICE TOOLS / Explore ↓" bar
        Spring()
    }
    }
}

@Composable
private fun VoiceButton(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    click: () -> Unit,
    big: Boolean = false,
    border: Color = Sx.LiveBorder
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(if (big) 64.dp else 54.dp).clip(RoundedCornerShape(if (big) 22.dp else 18.dp)).background(bg)
                .border(1.dp, border, RoundedCornerShape(if (big) 22.dp else 18.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = click),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, Modifier.size(if (big) 26.dp else 20.dp), tint = fg)
        }
        Gap(7)
        Text(label, color = if (big) Sx.LiveInk else fg, style = SxType.Nav)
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
