package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.platform.testTag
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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithCache
import com.example.data.TutorLook
import com.example.data.TutorLookStore
import com.example.ui.components.TutorWardrobeSheet
import com.example.data.Catalog
import com.example.data.ProgressEngine
import com.example.data.Story
import com.example.data.WordLookupHelper
import com.example.data.Roleplay
import com.example.ui.components.Hairline
import androidx.compose.ui.graphics.Brush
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
fun Live(vm: SpeakXViewModel, c: Catalog, open: (Page) -> Unit = {}, activity: (String) -> Unit = { open(Page.AI_CHAT) }, back: () -> Unit) {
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
    val micActive by vm.voice.isMicActive.collectAsStateWithLifecycle()
    val turnRecording by vm.liveTurnRecording.collectAsStateWithLifecycle()
    val turnBusy by vm.liveTurnBusy.collectAsStateWithLifecycle()
    val caption by vm.voice.liveOutputCaption.collectAsStateWithLifecycle()
    val userCaption by vm.voice.liveUserCaption.collectAsStateWithLifecycle()
    val micLevel by vm.voice.micLevel.collectAsStateWithLifecycle()
    val coachMood by vm.voice.coachMood.collectAsStateWithLifecycle()
    val transport by vm.voice.liveTransport.collectAsStateWithLifecycle()

    val ctx = LocalContext.current
    LaunchedEffect(ctx) { TutorLookStore.ensureLoaded(ctx) }
    val tutorLooks by TutorLookStore.looks.collectAsStateWithLifecycle()
    val activeLook = TutorLookStore.get(coach.id, tutorLooks)
    val tutorAccent = tutorLookAccent(activeLook, coach.id)
    var showWardrobe by remember { mutableStateOf(false) }
    val connected = connection == LiveConnectionState.Connected
    val waiting = connection == LiveConnectionState.Connecting || turnBusy || (connected && generating && !talking)
    val listening = (speaking || micActive || turnRecording) && !muted && !paused
    val interview = mode is LiveMode.Interview

    var showMicRationale by remember { mutableStateOf(false) }
    var showMicSettings by remember { mutableStateOf(false) }
    val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.startLive()
        } else {
            val activityRef = ctx as? android.app.Activity
            val canAskAgain = activityRef?.let {
                androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                    it, android.Manifest.permission.RECORD_AUDIO
                )
            } ?: true
            if (canAskAgain) {
                vm.showToast("Microphone permission is needed to speak with ${coach.name}.")
            } else {
                showMicSettings = true
            }
        }
    }
    val startLive: () -> Unit = {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            ctx, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.startLive()
        } else {
            showMicRationale = true
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                vm.voice.disconnectLive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(coach.id, mode, connection) {
        if (connection == LiveConnectionState.Disconnected) {
            vm.prewarmLive()
        }
    }
    DisposableEffect(Unit) {
        onDispose { vm.voice.invalidatePrewarmedSession() }
    }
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

    // Live session timer (runs during connecting and connected non-paused states)
    var elapsedSec by remember { mutableIntStateOf(0) }
    var connectSec by remember { mutableIntStateOf(0) }
    val isConnecting = connection == LiveConnectionState.Connecting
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
    LaunchedEffect(isConnecting) {
        if (!isConnecting) {
            connectSec = 0
        } else {
            while (isConnecting) {
                delay(1000L)
                connectSec++
            }
        }
    }
    var captionsEnabled by rememberSaveable { mutableStateOf(true) }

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
        isConnecting -> when {
            connectSec < 2 -> "Opening secure link…"
            connectSec < 5 -> "Waking ${coach.name}…"
            else -> "Almost ready…"
        }
        paused -> "Practice paused"
        talking -> "${coach.name} is speaking"
        speaking && !muted -> "You're speaking"
        waiting -> "${coach.name} is thinking…"
        connected && muted -> "Microphone muted"
        listening -> "Listening…"
        connected -> "Listening…"
        else -> "Ready when you are"
    }

    val statePillLabel = when {
        connection is LiveConnectionState.Error -> "Offline"
        isConnecting -> "CONNECTING"
        paused -> "PAUSED"
        talking -> "SPEAKING"
        connected && muted -> "MUTED"
        listening -> "LISTENING"
        waiting -> "THINKING"
        connected -> "LIVE"
        else -> "READY"
    }
    val statePillColor = when {
        connection is LiveConnectionState.Error -> Sx.Red
        isConnecting -> Sx.BlueInk
        talking -> Sx.VoiceModeActive
        listening && !muted -> Sx.Green
        paused || (connected && muted) -> Sx.Muted
        else -> Sx.Ink
    }

    val activeCaptionText = when {
        talking && caption.isNotBlank() -> caption
        listening && userCaption.isNotBlank() -> userCaption
        paused -> "Resume when you’re ready."
        connection is LiveConnectionState.Error -> ""
        isConnecting -> "Connecting to ${coach.name} with locked voice (${coach.geminiVoice})…"
        !connected -> "Tap Start to speak naturally in English or Hindi."
        caption.isNotBlank() -> caption
        else -> "Go ahead — ${coach.name} is listening."
    }
    val isUserCap = !talking && listening && userCaption.isNotBlank()
    val captionSpeaker = when {
        isUserCap -> "YOU"
        talking || caption.isNotBlank() -> coach.name.uppercase()
        else -> ""
    }

    var showEndConfirm by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var recapSeconds by remember { mutableIntStateOf(0) }
    var recapTurns by remember { mutableIntStateOf(0) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.LiveBg)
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
            chatWash = tutorAccent.wash,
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

            // Compact status & live waveform pill (zero layout jump)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (Sx.isDark) Sx.White else Sx.LiveSurface)
                    .border(1.dp, Sx.Line, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveWaveformBars(
                    active = (talking || (listening && !muted)) && !paused && !effectiveReduced,
                    speaking = talking,
                    energy = micLevel,
                    color = statePillColor
                )
                MonoLabel(statePillLabel, color = statePillColor)
                if (connected || paused) {
                    Text(
                        "${elapsedSec / 60}:${(elapsedSec % 60).toString().padStart(2, '0')}",
                        style = SxType.MonoBody.copy(fontSize = 11.sp),
                        color = Sx.Muted
                    )
                }
            }

            val haloScale = if (!effectiveReduced && !paused) {
                rememberInfiniteTransition(label = "StageHalo").animateFloat(
                    initialValue = 1f,
                    targetValue = 0.88f,
                    animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing), RepeatMode.Reverse),
                    label = "HaloBreathe"
                ).value
            } else 1f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(242.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { showWardrobe = true }
                    )
                    .semantics { contentDescription = "Change ${coach.name}’s avatar" }
                    .drawWithCache {
                        val haloAlpha = if (Sx.isDark) 0.25f else 0.42f
                        val r = minOf(size.width, size.height) * 0.56f
                        val haloCenter = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                        val brush = Brush.radialGradient(
                            colors = listOf(tutorAccent.tone.copy(alpha = haloAlpha), Color.Transparent),
                            center = haloCenter,
                            radius = r
                        )
                        onDrawBehind {
                            drawCircle(brush = brush, radius = r * haloScale, center = haloCenter)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                TutorAvatarView(
                    modifier = Modifier.fillMaxWidth().height(238.dp),
                    label = "${coach.name} is $expression",
                    speaking = talking,
                    listening = listening && !muted,
                    thinking = waiting && !isConnecting,
                    connecting = isConnecting,
                    paused = paused,
                    voiceId = coach.id,
                    look = activeLook,
                    energy = micLevel,
                    showWaveMeter = activeLook != TutorLook.CLASSIC_ORB,
                    reduced = effectiveReduced
                )
            }

            // Reserved-height live captions card (prevents layout shift while streaming)
            if (captionsEnabled && activeCaptionText.isNotBlank()) {
                val capScroll = rememberScrollState()
                LaunchedEffect(activeCaptionText) {
                    capScroll.animateScrollTo(capScroll.maxValue)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (Sx.isDark) Sx.LiveSurface else Sx.Paper)
                        .border(1.dp, Sx.Line, RoundedCornerShape(18.dp))
                        .verticalScroll(capScroll)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (captionSpeaker.isNotBlank()) {
                        MonoLabel(
                            captionSpeaker,
                            color = if (isUserCap) Sx.Green else Sx.BlueInk
                        )
                    }
                    Text(
                        activeCaptionText,
                        style = SxType.Body.copy(
                            fontFamily = if (isUserCap) SxType.Body.fontFamily else Serif,
                            fontSize = if (isUserCap) 14.sp else 16.sp,
                            lineHeight = 22.sp
                        ),
                        color = if (isUserCap) Sx.Muted else Sx.Ink
                    )
                }
            } else {
                Spacer(Modifier.height(64.dp))
            }

            if (isConnecting) {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(3.dp)
                        .clip(CircleShape),
                    color = Sx.BlueInk,
                    trackColor = Sx.Line
                )
            }

            val errorState = connection as? LiveConnectionState.Error
            Text(
                statusTitle,
                style = SxType.Title.copy(fontSize = 22.sp, lineHeight = 26.sp),
                color = if (errorState != null) Sx.Red else Sx.Ink,
                textAlign = TextAlign.Center
            )
            if (errorState != null) {
                val liveDiag by vm.voice.lastLiveDiagnostic.collectAsStateWithLifecycle()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "Locked to ${coach.geminiVoice} · ${coach.tutorId}",
                        style = SxType.BodySmall,
                        color = Sx.Muted,
                        textAlign = TextAlign.Center
                    )
                    if (liveDiag.isNotBlank()) {
                        Text(
                            liveDiag,
                            style = SxType.MonoBody.copy(fontSize = 11.sp),
                            color = Sx.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                                .testTag("live_error_diagnostic")
                        )
                    }
                    TextButton(
                        onClick = { open(Page.TUTOR_SELECT) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Switch tutor", maxLines = 1, softWrap = false)
                    }
                }
            }
            // Quick 1-tap Gemini voice selector (Koda, Polaris, Eris, Equinox) when idle
            if (!connected && !isConnecting && !paused) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.data.VoiceCoaches.all.forEach { v ->
                        val active = v.id == coach.id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> Sx.VoiceModeActive
                                        Sx.isDark -> Sx.LiveSurface
                                        else -> Sx.White
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (active) Color.Transparent else Sx.Line,
                                    CircleShape
                                )
                                .clickable(role = Role.RadioButton) {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    vm.selectVoiceCoach(v)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                v.name,
                                style = SxType.ButtonSmall.copy(fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                                color = if (active) Sx.VoiceModeActiveInk else Sx.Ink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            // Activities are now suggested by the tutor during conversation rather than picked from a learner modal.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallKeyTile(
                    label = if (muted) "Unmute" else "Mute",
                    icon = if (muted) SxIcons.MicOff else SxIcons.Volume,
                    bg = Sx.White,
                    fg = Sx.Ink,
                    onClick = {
                        if (connected) {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            vm.voice.toggleLiveMute()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                val centerLabel = when {
                    paused -> "Resume"
                    connected -> "Pause"
                    errorState != null && errorState.canRetry -> "Retry"
                    connection == LiveConnectionState.Connecting -> "Connecting…"
                    else -> "Start"
                }
                CallKeyTile(
                    label = centerLabel,
                    icon = if (connected && !paused) SxIcons.Pause else SxIcons.Mic,
                    bg = if (connected && !paused && !muted) Color(0xFFFF786D) else Sx.VoiceModeActive,
                    fg = Sx.VoiceModeActiveInk,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        when {
                            connected -> vm.voice.toggleLivePause()
                            connection == LiveConnectionState.Connecting -> Unit
                            else -> startLive()
                        }
                    },
                    modifier = Modifier.weight(1.75f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val footNote = when {
                    connected && transport.isNotBlank() && transport != "Ready" -> "$transport · EN/HI"
                    vm.aiAvailable -> "Locked: ${coach.geminiVoice} · EN/HI"
                    else -> "Sign in for Gemini Live voice"
                }
                Text(
                    footNote,
                    style = SxType.BodySmall,
                    color = Sx.Muted,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { captionsEnabled = !captionsEnabled },
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    MonoLabel(
                        if (captionsEnabled) "CC ON" else "CC OFF",
                        color = if (captionsEnabled) Sx.BlueInk else Sx.Muted
                    )
                }
            }
        }
    }

    if (showWardrobe) {
        TutorWardrobeSheet(
            coach = coach,
            currentLook = activeLook,
            onSelect = { look -> TutorLookStore.set(ctx, coach.id, look) },
            onDismiss = { showWardrobe = false }
        )
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            title = { Text("Microphone access needed") },
            text = {
                Text(
                    "SpeakX needs your microphone so you can speak live with ${coach.name} in English and Hindi. Audio is only used during your active call."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showMicRationale = false
                    micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }) {
                    Text("Allow microphone")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationale = false }) {
                    Text("Not now")
                }
            }
        )
    }
    if (showMicSettings) {
        AlertDialog(
            onDismissRequest = { showMicSettings = false },
            title = { Text("Enable microphone in Settings") },
            text = {
                Text(
                    "Microphone permission was turned off. Open app settings to allow microphone access and practice speaking live."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showMicSettings = false
                    runCatching {
                        ctx.startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.fromParts("package", ctx.packageName, null)
                            )
                        )
                    }
                }) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicSettings = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    if (showEndConfirm) {
        EndSessionConfirmSheet(
            onConfirmEnd = {
                recapSeconds = elapsedSec
                recapTurns = vm.recentVoiceTurns().size
                vm.endLive()
                showRecap = true
            },
            onDismiss = { showEndConfirm = false }
        )
    }
    if (showRecap) {
        SessionRecapSheet(
            tutorName = coach.name,
            durationSec = recapSeconds,
            turnCount = recapTurns,
            onPracticeAgain = {
                showRecap = false
                startLive()
            },
            onReviewChat = {
                showRecap = false
                open(Page.AI_CHAT)
            },
            onDone = {
                showRecap = false
                back()
            }
        )
    }
}

@Composable
private fun LiveWaveformBars(
    active: Boolean,
    speaking: Boolean,
    energy: Float,
    color: Color
) {
    val heights = if (active) {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "WaveBars")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(if (speaking) 900 else 1100, easing = androidx.compose.animation.core.LinearEasing)
            ),
            label = "WavePhase"
        )
        List(5) { idx ->
            val wave = (kotlin.math.sin(phase + idx * 0.9f) + 1f) * 0.5f
            val boost = if (speaking) 0.85f else (0.35f + energy.coerceIn(0f, 1f) * 0.9f)
            (4f + 10f * wave * boost).coerceIn(4f, 14f)
        }
    } else {
        listOf(4f, 6f, 4f, 6f, 4f)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp)
    ) {
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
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
        state.error?.let { errMsg ->
            AlertDialog(
                onDismissRequest = vm::dismissRoleplayFeedback,
                title = { Text("Feedback unavailable", style = SxType.Title) },
                text = { Text(errMsg, style = SxType.Body, color = Sx.Muted) },
                confirmButton = { TextButton(vm::dismissRoleplayFeedback) { Text("OK") } }
            )
        }
    }
}
