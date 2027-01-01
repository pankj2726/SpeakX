package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.ui.components.BackButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoTextField
import com.example.ui.components.RadioDot
import com.example.ui.components.SxIcons
import com.example.ui.components.markup
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxMotion
import com.example.ui.theme.SxType
import kotlinx.coroutines.launch

@Composable
private fun WelcomeMark() {
    val still = setupStill()
    val entrance = remember(still) { Animatable(if (still) 1f else 0f) }
    val spark = remember(still) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(entrance) { if (!still) entrance.animateTo(1f, tween(900)) }
    LaunchedEffect(spark) { if (!still) spark.animateTo(1f, tween(450, delayMillis = 600)) }
    Box(Modifier.size(38.dp).semantics { contentDescription = "SpeakX logo" }) {
        for (side in listOf(-1, 1)) {
            Image(
                painterResource(if (side < 0) R.drawable.mark_a else R.drawable.mark_b),
                null,
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = entrance.value
                    val distance = side * (1f - entrance.value)
                    translationX = distance * 7.dp.toPx()
                    translationY = -distance * 4.dp.toPx()
                    rotationZ = distance * 9f
                },
                colorFilter = if (Sx.isDark) ColorFilter.tint(Sx.Ink) else null
            )
        }
        Image(
            painterResource(R.drawable.mark_spark),
            null,
            Modifier.fillMaxSize().graphicsLayer {
                alpha = spark.value
                scaleX = 0.7f + spark.value * 0.3f
                scaleY = scaleX
            }
        )
    }
}

/** iOS-style frosted glass overlay card with 28.dp rounded corners and specular hairline border. */
@Composable
private fun IosGlassOverlay(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val baseFill = when {
        tint != null && Sx.isDark -> tint.copy(alpha = 0.16f)
        tint != null -> Color.White.copy(alpha = 0.68f)
        Sx.isDark -> Color(0xFF232726).copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val sheenTop = if (Sx.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.88f)
    val sheenBottom = if (Sx.isDark) Color.White.copy(alpha = 0.03f) else (tint ?: Color.White).copy(alpha = 0.42f)
    val borderBrush = Brush.verticalGradient(
        0f to if (Sx.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.96f),
        1f to if (Sx.isDark) Color.White.copy(alpha = 0.08f) else Sx.Line.copy(alpha = 0.75f)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (Sx.isDark) 10.dp else 14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.10f))
            .clip(shape)
            .background(baseFill)
            .background(Brush.verticalGradient(listOf(sheenTop, sheenBottom)))
            .border(1.dp, borderBrush, shape)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun JournalPage(
    scene: SetupScene,
    headline: String,
    back: (() -> Unit)? = null,
    atmosphereTint: Color? = null,
    footer: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit = {}
) {
    val welcome = scene == SetupScene.WELCOME
    val ready = scene == SetupScene.READY
    val tutor = scene == SetupScene.TUTOR
    val showArtwork = !tutor
    val centered = welcome || tutor
    val ctx = LocalContext.current
    val still = setupStill()
    val atmosphereTop = when {
        atmosphereTint != null && Sx.isDark -> atmosphereTint.copy(alpha = 0.30f)
        atmosphereTint != null -> atmosphereTint.copy(alpha = 0.42f)
        Sx.isDark -> Color(0xFF141B32)
        else -> Color(0xFFFFF4E4)
    }
    Box(
        Modifier.fillMaxSize()
            .background(scene.paper)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Atmospheric sky backdrop
        Image(
            painter = painterResource(scene.sky),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (Sx.isDark) 0.24f else 0.46f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to atmosphereTop.copy(alpha = if (Sx.isDark) 0.80f else 0.56f),
                    0.50f to scene.paper.copy(alpha = if (Sx.isDark) 0.68f else 0.48f),
                    1f to scene.paper.copy(alpha = if (Sx.isDark) 0.88f else 0.72f)
                )
            )
        )
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxSize()
                .then(if (welcome) Modifier.safeDrawingPadding() else Modifier)
        ) {
            // Top bar
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 6.dp).heightIn(min = 46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (welcome || ready) {
                    Spacer(Modifier.width(48.dp))
                    Spacer(Modifier.weight(1f))
                    WelcomeMark()
                    Gutter(7)
                    Text("SpeakX", style = SxType.Title, color = Sx.Ink)
                } else if (back != null) {
                    BackButton(back)
                }
                Spacer(Modifier.weight(1f))
                if (back != null && !ready) Row(
                    Modifier.semantics { contentDescription = "Step ${scene.ordinal} of 4" },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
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

            if (tutor) {
                // Dedicated clean tutor selection layout: headline top, single swipe tutor center, CTA pinned bottom
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        markup(headline),
                        style = SxType.DisplayXl,
                        color = Sx.Ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        content = controls
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = footer
                    )
                }
            } else {
                // Unified iOS glass setup layout across Welcome, Language, About You, Goals, and Ready
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val available = maxHeight
                    val stageHeight = when (scene) {
                        SetupScene.WELCOME -> minOf(maxWidth * .78f, available * .46f)
                        SetupScene.READY -> minOf(maxWidth * .72f, available * .38f)
                        SetupScene.GOALS -> minOf(maxWidth * .56f, available * .28f)
                        else -> minOf(maxWidth * .72f, available * .38f)
                    }.coerceAtLeast(116.dp)
                    Column(
                        Modifier.fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = available)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (showArtwork) {
                            SetupArtwork(
                                scene,
                                Modifier.height(stageHeight).arrive(0, 10).padding(vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        IosGlassOverlay(modifier = Modifier.arrive(60, 14)) {
                            Text(
                                markup(headline),
                                style = SxType.DisplayXl,
                                color = Sx.Ink,
                                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                content = controls
                            )
                            Spacer(Modifier.height(2.dp))
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                content = footer
                            )
                        }
                    }
                }
            }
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
            Button(
                onClick = onGoogleSignIn,
                enabled = !busy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Sx.Ink, contentColor = Sx.Paper),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_sign_in")
            ) {
                Image(SxIcons.GoogleG, null, Modifier.size(22.dp))
                Gutter(10)
                Text("Continue with Google", style = SxType.Button, color = Sx.Paper)
            }
        }
        Text(
            "Practice offline (no AI tutor)",
            style = SxType.Body,
            color = Sx.Ink,
            modifier = Modifier
                .testTag("guest")
                .clickable(enabled = !busy, role = Role.Button, onClick = onContinueGuest)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )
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
                targetValue = if (chosen) Sx.BlueSoft.copy(alpha = 0.92f) else Sx.White.copy(alpha = if (Sx.isDark) 0.72f else 0.85f),
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangBg"
            )
            val fg by animateColorAsState(
                targetValue = if (chosen) Sx.BlueInk else Sx.Ink,
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangFg"
            )
            Row(
                Modifier.fillMaxWidth().choiceMotion(chosen, pressed).clip(RoundedCornerShape(16.dp))
                    .background(bg).border(1.dp, if (chosen) Sx.BlueInk else Sx.LineStrong, RoundedCornerShape(16.dp))
                    .selectable(chosen, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = { set(lang) })
                    .heightIn(min = 52.dp).padding(horizontal = 17.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioDot(chosen, color = Sx.BlueInk, idle = Sx.Control)
                Gutter(14)
                Column(Modifier.weight(1f)) {
                    Text(lang.title, style = SxType.Option, color = fg)
                    Text(
                        when (lang) {
                            AnchorLanguage.HINDI -> "हिंदी में समझें"
                            AnchorLanguage.HINGLISH -> "A mix of Hindi and English"
                            AnchorLanguage.ENGLISH -> "English only"
                        },
                        style = if (lang == AnchorLanguage.HINDI) SxType.Hindi else SxType.BodySmall,
                        color = Sx.InkSoft
                    )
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
    JournalPage(
        SetupScene.ABOUT,
        "What should we\n*call you?*",
        back,
        footer = { PrimaryButton("Continue", next, enabled = name.isNotBlank() && gender != UserGender.PREFER_NOT_TO_SAY) }
    ) {
        val largeText = LocalDensity.current.fontScale > 1.3f
        Column(Modifier.fillMaxWidth()) {
            Text("Name or nickname", style = SxType.BodySmall, color = Sx.Ink)
            Gap(6)
            ProtoTextField(
                name,
                { name = it.take(40); onNicknameChange(name) },
                "Your name",
                modifier = Modifier.testTag("setup_name")
            )
        }
        Text("Gender (required)", style = SxType.BodySmall, color = Sx.Ink)
        val choices = UserGender.entries.filterNot { it == UserGender.PREFER_NOT_TO_SAY }
        @Composable fun GenderChoice(option: UserGender, modifier: Modifier) {
            ProtoPill(option.title, gender == option, { onGenderChange(option) }, modifier)
        }
        if (largeText) {
            choices.forEach { GenderChoice(it, Modifier.fillMaxWidth()) }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            choices.forEach { GenderChoice(it, Modifier.weight(if (it == UserGender.NON_BINARY) 1.4f else 1f)) }
        }
        if (name.isNotBlank() && gender == UserGender.PREFER_NOT_TO_SAY) {
            Text(
                "Please select an option above to continue.",
                style = SxType.BodySmall,
                color = Sx.Muted
            )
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
            val shape = RoundedCornerShape(14.dp)
            val illustration = when (goal) {
                Goal.JOB_CAREER -> R.drawable.ill_ch_workplace_interviews_fluency
                Goal.TRAVEL -> R.drawable.ill_c11_l3
                Goal.STUDY_ABROAD -> R.drawable.ill_lib_books
                Goal.CONFIDENCE -> R.drawable.ill_task_give_a_60_sec_opinion
                Goal.OTHERS -> R.drawable.ill_lib_notebook
            }
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(if (chosen) Sx.BlueSoft.copy(alpha = 0.92f) else Sx.White.copy(alpha = if (Sx.isDark) 0.72f else 0.85f))
                    .border(1.dp, if (chosen) Sx.BlueInk else Sx.LineStrong, shape)
                    .toggleable(chosen, role = Role.Checkbox, onValueChange = {
                        set(if (it) values + goal else values - goal)
                    }).heightIn(min = 50.dp).padding(horizontal = 13.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(painterResource(illustration), null, Modifier.size(46.dp, 36.dp))
                Gutter(12)
                Text(goal.title, style = SxType.Option, color = Sx.Ink, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(20.dp)
                        .background(if (chosen) Sx.BlueInk else Sx.White, RoundedCornerShape(5.dp))
                        .border(1.dp, if (chosen) Sx.BlueInk else Sx.Control, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (chosen) Icon(SxIcons.Check, null, Modifier.size(15.dp), tint = Sx.White)
                }
            }
        }
    }
}

/**
 * Single-tutor swipeable selector featuring each locked tutor's own permanent 3D ChatGPT-Dots
 * character avatar. No artwork, no avatar-changing feature, and bottom-anchored primary CTA.
 */
@Composable
internal fun SetupTutor(
    current: VoiceCoach,
    select: (VoiceCoach) -> Unit,
    preview: () -> Unit,
    stop: () -> Unit,
    back: () -> Unit,
    next: () -> Unit
) {
    DisposableEffect(Unit) { onDispose { stop() } }
    val coaches = VoiceCoaches.all
    val initialIdx = coaches.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIdx) { coaches.size }
    val scope = rememberCoroutineScope()
    val still = setupStill()

    LaunchedEffect(pagerState.currentPage) {
        val target = coaches[pagerState.currentPage]
        if (target.id != current.id) {
            stop()
            select(target)
        }
    }

    val activeCoach = coaches[pagerState.currentPage]
    val activeAccent = tutorAccentForCoach(activeCoach.id)

    val haloPulse = if (still) 1f else {
        rememberInfiniteTransition(label = "TutorStageHalo").animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
            label = "HaloScale"
        ).value
    }

    JournalPage(
        SetupScene.TUTOR,
        "Choose your\n*tutor.*",
        back,
        atmosphereTint = activeAccent.tone,
        footer = { PrimaryButton("Continue with ${activeCoach.name}", next) }
    ) {
        // Single-tutor swipe pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically
        ) { page ->
            val coach = coaches[page]
            val accent = tutorAccentForCoach(coach.id)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .graphicsLayer {
                                scaleX = haloPulse
                                scaleY = haloPulse
                            }
                            .background(
                                Brush.radialGradient(
                                    0f to accent.tone.copy(alpha = if (Sx.isDark) 0.36f else 0.48f),
                                    0.6f to accent.wash.copy(alpha = if (Sx.isDark) 0.16f else 0.34f),
                                    1f to Color.Transparent
                                ),
                                CircleShape
                            )
                    )
                    TutorAvatarView(
                        modifier = Modifier.size(196.dp),
                        label = coach.name,
                        voiceId = coach.id,
                        showWaveMeter = false,
                        enableDragGaze = false
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    coach.name,
                    style = SxType.DisplayXl.copy(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 36.sp),
                    color = Sx.Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    coach.toneDescriptor,
                    style = SxType.BodySmall,
                    color = Sx.Muted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (Sx.isDark) Color(0xFF282C2B).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f))
                        .border(1.dp, accent.tone.copy(alpha = 0.48f), CircleShape)
                        .clickable(role = Role.Button) {
                            stop()
                            select(coach)
                            preview()
                        }
                        .heightIn(min = 46.dp)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(SxIcons.Volume, null, Modifier.size(18.dp), tint = Sx.Ink)
                    Text("Preview ${coach.name}", style = SxType.ButtonSmall, color = Sx.Ink)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Accessible swipe dot indicator + optional chevron tap controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProtoIconButton(
                icon = SxIcons.ChevronLeft,
                contentDescription = "Previous tutor",
                onClick = {
                    if (pagerState.currentPage > 0) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                },
                tint = if (pagerState.currentPage > 0) Sx.Ink else Sx.Control,
                background = Sx.White.copy(alpha = 0.72f),
                borderColor = Sx.Line
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                coaches.forEachIndexed { idx, c ->
                    val selected = idx == pagerState.currentPage
                    val dotW by animateDpAsState(
                        targetValue = if (selected) 24.dp else 8.dp,
                        animationSpec = if (still) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
                        label = "TutorDot$idx"
                    )
                    val dotColor = if (selected) tutorAccentForCoach(c.id).tone else Sx.LineStrong
                    Box(
                        Modifier.height(8.dp).width(dotW)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }
            }
            ProtoIconButton(
                icon = SxIcons.ChevronRight,
                contentDescription = "Next tutor",
                onClick = {
                    if (pagerState.currentPage < coaches.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                tint = if (pagerState.currentPage < coaches.lastIndex) Sx.Ink else Sx.Control,
                background = Sx.White.copy(alpha = 0.72f),
                borderColor = Sx.Line
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Swipe to switch tutors",
            style = SxType.BodySmall,
            color = Sx.Muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    JournalPage(
        SetupScene.READY,
        "Your plan is *ready.*",
        atmosphereTint = tutorAccentForCoach(selectedCoach.id).tone,
        footer = { PrimaryButton("Start Learning", next) }
    ) {
        val shape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Sx.White.copy(alpha = if (Sx.isDark) 0.65f else 0.80f))
                .border(1.dp, Sx.Line, shape)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TutorAvatarView(
                modifier = Modifier.size(58.dp),
                label = selectedCoach.name,
                voiceId = selectedCoach.id,
                interactive = false
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${p.cefrLevel} · ${p.dailyMinutes} min a day", style = SxType.Title.copy(fontSize = 21.sp), color = Sx.Ink)
                Text("${selectedCoach.name} will guide you in ${p.anchorLanguage.title}.", style = SxType.BodySmall, color = Sx.InkSoft)
                if (p.goals.isNotEmpty()) {
                    Text(
                        Goal.entries.filter { it in p.goals }.joinToString(" · ") { it.title },
                        style = SxType.BodySmall,
                        color = Sx.BlueInk
                    )
                }
            }
        }
    }
}
