package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.RadioDot
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.semantics.selected
import com.example.ui.components.BackButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.TutorLookStore
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxIcons
import com.example.ui.components.TutorWardrobeSheet
import com.example.ui.components.markup
import com.example.ui.theme.Sx
import com.example.ui.theme.SxMotion
import com.example.ui.theme.SxType

@Composable
private fun WelcomeMark() {
    val still = setupStill()
    val entrance = remember(still) { Animatable(if (still) 1f else 0f) }
    val spark = remember(still) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(entrance) { if (!still) entrance.animateTo(1f, tween(900)) }
    LaunchedEffect(spark) { if (!still) spark.animateTo(1f, tween(450, delayMillis = 600)) }
    Box(Modifier.size(38.dp).semantics { contentDescription = "SpeakX logo" }) {
        for (side in listOf(-1, 1)) {
            Image(painterResource(if (side < 0) R.drawable.mark_a else R.drawable.mark_b),
                null, Modifier.fillMaxSize().graphicsLayer {
                    alpha = entrance.value
                    val distance = side * (1f - entrance.value)
                    translationX = distance * 7.dp.toPx()
                    translationY = -distance * 4.dp.toPx()
                    rotationZ = distance * 9f
                }, colorFilter = if (Sx.isDark) androidx.compose.ui.graphics.ColorFilter.tint(Sx.Ink) else null)
        }
        Image(painterResource(R.drawable.mark_spark), null, Modifier.fillMaxSize().graphicsLayer {
            alpha = spark.value
            scaleX = 0.7f + spark.value * 0.3f
            scaleY = scaleX
        })
    }
}

@Composable
private fun JournalPage(
    scene: SetupScene,
    headline: String,
    back: (() -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit = {}
) {
    val welcome = scene == SetupScene.WELCOME
    val centered = welcome || scene == SetupScene.READY
    val ctx = LocalContext.current
    val still = setupStill()
    val atmosphereTop = when {
        Sx.isDark -> androidx.compose.ui.graphics.Color(0xFF141B32)
        scene == SetupScene.TUTOR -> Sx.tutorAccent("koda").wash.copy(alpha = 0.45f)
        else -> androidx.compose.ui.graphics.Color(0xFFFFF4E4)
    }
    Box(
        Modifier.fillMaxSize()
            .background(scene.paper)
            .then(if (welcome) Modifier.safeDrawingPadding() else Modifier.imePadding()),
        contentAlignment = Alignment.TopCenter
    ) {
        // Prototype-04 atmospheric sky wash (`#setup::before` + `#setup::after`)
        Image(
            painter = painterResource(scene.sky),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            alpha = if (Sx.isDark) 0.16f else 0.34f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to atmosphereTop.copy(alpha = if (Sx.isDark) 0.88f else 0.65f),
                    0.46f to scene.paper.copy(alpha = if (Sx.isDark) 0.86f else 0.82f),
                    1f to scene.paper.copy(alpha = 0.96f)
                )
            )
        )
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 6.dp).heightIn(min = 46.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (centered) Spacer(Modifier.width(50.dp))
                if (back != null) BackButton(back)
                else {
                    Spacer(Modifier.weight(1f))
                    WelcomeMark()
                    Gutter(7)
                    Text("SpeakX", style = SxType.Title, color = Sx.Ink)
                }
                Spacer(Modifier.weight(1f))
                if (back != null) Row(
                    Modifier.semantics { contentDescription = "Step ${scene.ordinal} of 4" },
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    for (n in 1..4) {
                        val active = n == scene.ordinal
                        val pillW by animateDpAsState(
                            targetValue = if (active) 26.dp else 12.dp,
                            animationSpec = if (still) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "StepWidth$n"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (n <= scene.ordinal) Sx.BlueInk else Sx.Track,
                            animationSpec = if (still) tween(0) else tween(220, easing = EaseOutStrong),
                            label = "StepColor$n"
                        )
                        Box(Modifier.width(pillW).height(4.dp).background(pillBg, CircleShape))
                    }
                }
                Gutter(8)
                AnimatedContent(
                    targetState = Sx.isDark,
                    transitionSpec = {
                        if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        else fadeIn(tween(SxMotion.FlipSunMs / 2)) togetherWith fadeOut(tween(SxMotion.FlipSunMs / 3))
                    },
                    label = "FlipSunTheme"
                ) { dark ->
                    ProtoIconButton(
                        icon = if (dark) SxIcons.Sun else SxIcons.Moon,
                        contentDescription = if (dark) "Switch to light mode" else "Switch to dark mode",
                        onClick = { Sx.setDarkMode(ctx, !dark) },
                        background = Sx.White.copy(alpha = 0.85f),
                        borderColor = Sx.Line
                    )
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val available = maxHeight
                val stageHeight = when(scene) {
                    SetupScene.WELCOME -> minOf(maxWidth * .78f, available * .54f)
                    SetupScene.READY -> minOf(maxWidth * .69f, available * .43f)
                    SetupScene.GOALS -> minOf(maxWidth * .50f, available * .29f)
                    SetupScene.TUTOR -> minOf(maxWidth * .65f, available * .38f)
                    else -> minOf(maxWidth * .70f, available * .42f)
                }.coerceAtLeast(116.dp)
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (centered) Arrangement.SpaceEvenly else Arrangement.SpaceBetween) {
                    if (centered) SetupArtwork(scene, Modifier.height(stageHeight).arrive(0, 12))
                    Column(Modifier.fillMaxWidth().arrive(if (centered) 60 else 0, 10)
                        .padding(horizontal = 22.dp, vertical = 8.dp)) {
                        Text(markup(headline), style = SxType.DisplayXl, color = Sx.Ink,
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth())
                        if (welcome) {
                            Gap(12)
                            Text("Practise everyday conversations with an AI tutor who speaks English and Hindi.",
                                style = SxType.Body, color = Sx.InkSoft, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                        }
                    }
                    if (!centered) SetupArtwork(scene, Modifier.height(stageHeight).arrive(50, 12))
                    Column(Modifier.fillMaxWidth().arrive(110, 14).padding(horizontal = 21.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp), content = controls)
                }
            }
            Column(Modifier.fillMaxWidth().arrive(155, 10).padding(horizontal = 21.dp, vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp), content = footer)
        }
    }
}

@Composable
fun Welcome(
    showGoogleButton: Boolean = true,
    busy: Boolean = false,
    error: String = "",
    onGoogleSignIn: () -> Unit = {},
    onContinueGuest: () -> Unit
) {
    JournalPage(SetupScene.WELCOME, "Speak English with\n*confidence.*", footer = {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (showGoogleButton) {
            Button(onClick = onGoogleSignIn, enabled = !busy, shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Sx.Ink, contentColor = Sx.Paper),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_sign_in")) {
                Image(SxIcons.GoogleG, null, Modifier.size(22.dp))
                Gutter(10)
                Text("Continue with Google", style = SxType.Button, color = Sx.Paper)
            }
        }
        Text("Practice offline (no AI tutor)", style = SxType.Body, color = Sx.Ink,
            modifier = Modifier.testTag("guest").clickable(enabled = !busy, role = Role.Button, onClick = onContinueGuest)
                .padding(horizontal = 12.dp, vertical = 14.dp))
    }) {
        if (error.isNotBlank()) Text(error, style = SxType.BodySmall, color = Sx.Red)
    }
}

@Composable
fun Language(value: AnchorLanguage, set: (AnchorLanguage) -> Unit, back: () -> Unit, next: () -> Unit) {
    JournalPage(SetupScene.LANGUAGE, "How should we\n*explain things?*", back,
        footer = { PrimaryButton("Continue", next) }) {
        val still = setupStill()
        AnchorLanguage.entries.forEach { lang ->
            val chosen = lang == value
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val bg by animateColorAsState(
                targetValue = if (chosen) Sx.BlueSoft else Sx.White.copy(alpha = if (Sx.isDark) 0.80f else 0.90f),
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangBg"
            )
            val fg by animateColorAsState(
                targetValue = if (chosen) Sx.BlueInk else Sx.Ink,
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangFg"
            )
            Row(Modifier.fillMaxWidth().choiceMotion(chosen, pressed).clip(RoundedCornerShape(16.dp))
                .background(bg).border(1.dp, if (chosen) Sx.BlueInk else Sx.LineStrong, RoundedCornerShape(16.dp))
                .selectable(chosen, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = { set(lang) })
                .heightIn(min = 52.dp).padding(horizontal = 17.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioDot(chosen, color = Sx.BlueInk, idle = Sx.Control)
                Gutter(14)
                Column(Modifier.weight(1f)) {
                    Text(lang.title, style = SxType.Option, color = fg)
                    Text(when (lang) {
                        AnchorLanguage.HINDI -> "हिंदी में समझें"
                        AnchorLanguage.HINGLISH -> "A mix of Hindi and English"
                        AnchorLanguage.ENGLISH -> "English only"
                    }, style = if (lang == AnchorLanguage.HINDI) SxType.Hindi else SxType.BodySmall,
                        color = Sx.InkSoft)
                }
            }
        }
    }
}

@Composable
fun AboutYouSetup(
    nickname: String,
    age: Int,
    gender: UserGender,
    avatarId: Int,
    selectedVoiceId: String = "koda",
    onNicknameChange: (String) -> Unit,
    onAgeChange: (Int) -> Unit,
    onGenderChange: (UserGender) -> Unit = {},
    onSelectAvatar: (Int) -> Unit,
    onSelectVoice: (VoiceCoach) -> Unit = {},
    onPreviewVoice: (VoiceCoach) -> Unit = {},
    back: () -> Unit,
    next: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(nickname) }
    var years by rememberSaveable { mutableStateOf(if (age > 0) age.toString() else "") }
    val ageOk = years.isBlank() || (years.toIntOrNull() ?: 0) in 5..120
    JournalPage(SetupScene.ABOUT, "What should we\n*call you?*", back,
        footer = { PrimaryButton("Continue", next, enabled = name.isNotBlank() && ageOk) }) {
        val largeText = LocalDensity.current.fontScale > 1.3f
        @Composable fun NameField(modifier: Modifier) {
            Column(modifier) {
                Text("Name or nickname", style = SxType.BodySmall, color = Sx.Ink)
                Gap(6)
                ProtoTextField(name, { name = it.take(40); onNicknameChange(name) }, "Your name",
                    modifier = Modifier.testTag("setup_name"))
            }
        }
        @Composable fun AgeField(modifier: Modifier) {
            Column(modifier) {
                Text("Age (optional)", style = SxType.BodySmall, color = Sx.Ink)
                Gap(6)
                ProtoTextField(years, { raw ->
                    years = raw.filter(Char::isDigit).take(3)
                    if (years.isBlank() || (years.toIntOrNull() ?: 0) in 5..120) onAgeChange(years.toIntOrNull() ?: 0)
                }, "Age", modifier = Modifier.testTag("setup_age"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        if (largeText) {
            NameField(Modifier.fillMaxWidth())
            AgeField(Modifier.fillMaxWidth())
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NameField(Modifier.weight(1.8f))
            AgeField(Modifier.weight(1f))
        }
        if (!ageOk) Text("Enter an age from 5 to 120 or leave it blank.", color = Sx.Ink, style = SxType.BodySmall)
        Text("Gender (optional)", style = SxType.BodySmall, color = Sx.Ink)
        val choices = UserGender.entries.filterNot { it == UserGender.PREFER_NOT_TO_SAY }
        @Composable fun GenderChoice(option: UserGender, modifier: Modifier) {
            ProtoPill(option.title, gender == option, {
                onGenderChange(if (gender == option) UserGender.PREFER_NOT_TO_SAY else option)
            }, modifier)
        }
        if (largeText) {
            choices.forEach { GenderChoice(it, Modifier.fillMaxWidth()) }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            choices.forEach { GenderChoice(it, Modifier.weight(if (it == UserGender.NON_BINARY) 1.4f else 1f)) }
        }
    }
}

@Composable
fun Goals(values: Set<Goal>, set: (Set<Goal>) -> Unit, back: () -> Unit, next: () -> Unit) {
    JournalPage(SetupScene.GOALS, "What are your\n*learning goals?*", back,
        footer = { PrimaryButton("Continue", next, enabled = values.isNotEmpty()) }) {
        Text("Choose all that apply.", style = SxType.Body, color = Sx.InkSoft)
        Goal.entries.forEach { goal ->
            val chosen = goal in values
            val shape = RoundedCornerShape(12.dp)
            val illustration = when (goal) {
                Goal.JOB_CAREER -> R.drawable.ill_ch_workplace_interviews_fluency
                Goal.TRAVEL -> R.drawable.ill_c11_l3
                Goal.STUDY_ABROAD -> R.drawable.ill_lib_books
                Goal.CONFIDENCE -> R.drawable.ill_task_give_a_60_sec_opinion
                Goal.OTHERS -> R.drawable.ill_lib_notebook
            }
            Row(Modifier.fillMaxWidth().clip(shape)
                .background(if (chosen) Sx.BlueSoft else Sx.White.copy(alpha = if (Sx.isDark) 0.80f else 0.90f))
                .border(1.dp, if (chosen) Sx.BlueInk else Sx.LineStrong, shape)
                .toggleable(chosen, role = Role.Checkbox, onValueChange = {
                    set(if (it) values + goal else values - goal)
                }).heightIn(min = 50.dp).padding(horizontal = 13.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(illustration), null, Modifier.size(46.dp, 36.dp))
                Gutter(12)
                Text(goal.title, style = SxType.Option, color = Sx.Ink, modifier = Modifier.weight(1f))
                Box(Modifier.size(20.dp).background(if (chosen) Sx.BlueInk else Sx.White, RoundedCornerShape(5.dp))
                    .border(1.dp, if (chosen) Sx.BlueInk else Sx.Control, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center) {
                    if (chosen) Icon(SxIcons.Check, null, Modifier.size(15.dp), tint = Sx.White)
                }
            }
        }
    }
}

@Composable
internal fun SetupTutor(
    current: VoiceCoach, select: (VoiceCoach) -> Unit, preview: () -> Unit,
    stop: () -> Unit, back: () -> Unit, next: () -> Unit
) {
    DisposableEffect(Unit) { onDispose { stop() } }
    val ctx = LocalContext.current
    LaunchedEffect(ctx) { TutorLookStore.ensureLoaded(ctx) }
    val tutorLooks by TutorLookStore.looks.collectAsStateWithLifecycle()
    var showWardrobe by remember { mutableStateOf(false) }
    val still = setupStill()
    val pulseScale = if (still) 1f else {
        val inf = rememberInfiniteTransition(label = "TutorOrbPulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "Pulse"
        ).value
    }
    JournalPage(SetupScene.TUTOR, "Choose your\n*tutor’s voice.*", back,
        footer = { PrimaryButton("Continue with ${current.name}", next) }) {
        val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
        VoiceCoaches.all.chunked(columns).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                group.forEach { coach ->
                    val chosen = coach.id == current.id
                    val accent = Sx.tutorAccent(coach.id)
                    val look = TutorLookStore.get(coach.id, tutorLooks)
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val bg by animateColorAsState(
                        targetValue = if (chosen) accent.wash else Sx.White.copy(alpha = if (Sx.isDark) 0.80f else 0.90f),
                        animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                        label = "TutorCardBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (chosen) androidx.compose.ui.graphics.Color(0xFF191815) else Sx.Ink,
                        animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                        label = "TutorCardFg"
                    )
                    Column(Modifier.weight(1f).choiceMotion(chosen, pressed).clip(RoundedCornerShape(17.dp))
                        .background(bg).border(if (chosen) 1.6.dp else 1.dp, if (chosen) Sx.Ink else Sx.LineStrong, RoundedCornerShape(17.dp))
                        .selectable(chosen, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = { stop(); select(coach) })
                        .padding(top = 6.dp, bottom = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        TutorAvatarView(
                            modifier = Modifier.size(48.dp).graphicsLayer {
                                if (chosen) { scaleX = pulseScale; scaleY = pulseScale }
                            },
                            label = coach.name,
                            voiceId = coach.id,
                            look = look
                        )
                        Text(coach.name, style = SxType.BodySmall, color = fg)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(CircleShape).clickable(role = Role.Button, onClick = preview)
            .heightIn(min = 48.dp), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Icon(SxIcons.Volume, null, Modifier.size(18.dp), tint = Sx.Ink)
            Gutter(8)
            AnimatedContent(
                targetState = "Listen to ${current.name} · ${current.toneDescriptor}",
                transitionSpec = {
                    if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else fadeIn(tween(160, easing = EaseOutStrong)) togetherWith fadeOut(tween(120, easing = EaseOutStrong))
                },
                label = "TutorListenLabel"
            ) { label ->
                Text(label, style = SxType.ButtonSmall, color = Sx.Ink)
            }
        }
        Text(
            "Change avatar",
            style = SxType.BodySmall.copy(textDecoration = TextDecoration.Underline),
            color = Sx.Ink,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .clickable(role = Role.Button) { showWardrobe = true }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }

    if (showWardrobe) {
        TutorWardrobeSheet(
            coach = current,
            currentLook = TutorLookStore.get(current.id, tutorLooks),
            onSelect = { look -> TutorLookStore.set(ctx, current.id, look) },
            onDismiss = { showWardrobe = false }
        )
    }
}

@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    JournalPage(SetupScene.READY, "Your plan is *ready.*",
        footer = { PrimaryButton("Start Learning", next) }) {
        val shape = RoundedCornerShape(20.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(Sx.White).border(1.dp, Sx.Line, shape)
            .padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${p.cefrLevel}  ·  ${p.dailyMinutes} min a day", style = SxType.Title, color = Sx.Ink,
                textAlign = TextAlign.Center)
            Text("${selectedCoach.name} will guide you in ${p.anchorLanguage.title}.",
                style = SxType.Body, color = Sx.InkSoft, textAlign = TextAlign.Center)
            if (p.goals.isNotEmpty()) Text(Goal.entries.filter { it in p.goals }.joinToString(" · ") { it.title },
                style = SxType.Body, color = Sx.BlueInk, textAlign = TextAlign.Center)
        }
    }
}
