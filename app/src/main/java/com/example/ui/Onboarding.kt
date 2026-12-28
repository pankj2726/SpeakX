package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.view.View
import android.widget.ImageView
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.semantics.selected
import com.example.ui.components.BackButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxIcons
import com.example.ui.components.markup
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType

/**
 * Animated Welcome exchange illustration extracted straight from SpeakX_Profile (2).html.
 * Uses Android's built-in ImageDecoder + AnimatedImageDrawable on API 28+ (zero new deps),
 * and cleanly falls back to the static still PNG on older devices, reduced motion, or Robolectric.
 */
@Composable
internal fun WelcomeExchangeArtwork(modifier: Modifier = Modifier) {
    val reduced = setupStill()
    val canAnimate = remember(reduced) {
        !reduced && Build.VERSION.SDK_INT >= 28 && !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }
    if (!canAnimate) {
        Image(
            painter = painterResource(R.drawable.img_welcome_exchange_still),
            contentDescription = "Two learners speak and listen across an open book using a string telephone.",
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = "Two learners speak and listen across an open book using a string telephone."
                    // Smooth GPU bilinear filtering + dithering when scaling the animated exchange GIF on high-DPI phones.
                    setLayerType(
                        View.LAYER_TYPE_HARDWARE,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
                    )
                    runCatching {
                        val source = ImageDecoder.createSource(ctx.resources, R.raw.img_welcome_exchange)
                        val drawable = ImageDecoder.decodeDrawable(source)
                        setImageDrawable(drawable)
                        (drawable as? AnimatedImageDrawable)?.start()
                    }.onFailure {
                        setImageResource(R.drawable.img_welcome_exchange_still)
                    }
                }
            }
        )
    }
}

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
private fun Poster(
    scene: SetupScene,
    headline: String,
    back: (() -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit = {}
) {
    val welcome = scene == SetupScene.WELCOME
    val titleSize = if (welcome || scene == SetupScene.READY) 39 else 33
    Box(Modifier.fillMaxSize().background(scene.paper)
        .then(if (welcome) Modifier.safeDrawingPadding() else Modifier.imePadding()),
        contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 6.dp).heightIn(min = 46.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (back != null) BackButton(back)
                else {
                    WelcomeMark()
                    Gutter(7)
                    Text("SpeakX", style = SxType.Title, color = Sx.Ink)
                }
                Spacer(Modifier.weight(1f))
                if (back != null) Row(
                    Modifier.semantics { contentDescription = "Step ${scene.ordinal} of 4" },
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    val still = setupStill()
                    for (n in 1..4) {
                        val active = n == scene.ordinal
                        val pillW by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = if (still) tween(0) else spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "StepWidth$n"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = Sx.Ink.copy(alpha = if (n <= scene.ordinal) 1f else .22f),
                            animationSpec = if (still) tween(0) else tween(220, easing = EaseOutStrong),
                            label = "StepColor$n"
                        )
                        Box(Modifier.width(pillW).height(7.dp).background(pillBg, CircleShape))
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val available = maxHeight
                val stageHeight = when(scene) {
                    SetupScene.WELCOME -> maxWidth * 1.14f
                    SetupScene.READY -> maxWidth * 1.08f
                    else -> maxWidth * .82f
                }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available),
                    verticalArrangement = Arrangement.SpaceBetween) {
                    Text(markup(headline), style = SxType.DisplayXl.copy(fontSize = titleSize.sp,
                        lineHeight = (titleSize + 3).sp), color = Sx.Ink,
                        modifier = Modifier.arrive(0, 10).padding(start = 22.dp, end = 19.dp, top = 8.dp, bottom = 4.dp))
                    SetupArtwork(scene, Modifier.height(stageHeight).arrive(50, 23))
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
    Poster(SetupScene.WELCOME, "Learn. *Speak.*\nConfidently.", footer = {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (showGoogleButton) {
            Button(onClick = onGoogleSignIn, enabled = !busy, shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Sx.Ink, contentColor = Sx.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("google_sign_in")) {
                Image(SxIcons.GoogleG, null, Modifier.size(22.dp))
                Gutter(10)
                Text("Continue with Google", style = SxType.Button, color = Sx.White)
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
    Poster(SetupScene.LANGUAGE, "Which language\nfor *explanations?*", back,
        footer = { PrimaryButton("Continue", next) }) {
        val still = setupStill()
        AnchorLanguage.entries.forEach { lang ->
            val chosen = lang == value
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val bg by animateColorAsState(
                targetValue = if (chosen) Sx.Ink else Sx.White.copy(alpha = .60f),
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangBg"
            )
            val fg by animateColorAsState(
                targetValue = if (chosen) Sx.White else Sx.Ink,
                animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                label = "LangFg"
            )
            Row(Modifier.fillMaxWidth().choiceMotion(chosen, pressed).clip(RoundedCornerShape(16.dp))
                .background(bg)
                .selectable(chosen, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = { set(lang) })
                .heightIn(min = 52.dp).padding(horizontal = 17.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(lang.title, style = SxType.Option, color = fg, modifier = Modifier.weight(1f))
                if (chosen) Icon(SxIcons.Check, null, tint = fg, modifier = Modifier.size(19.dp))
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
    selectedVoiceId: String = "kore",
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
    Poster(SetupScene.ABOUT, "What should we\n*call you?*", back,
        footer = { PrimaryButton("Continue", next, enabled = name.isNotBlank() && ageOk) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.8f)) {
                Text("Name or nickname", style = SxType.BodySmall, color = Sx.Ink)
                Gap(6)
                ProtoTextField(name, { name = it.take(40); onNicknameChange(name) }, "Your name",
                    modifier = Modifier.testTag("setup_name"))
            }
            Column(Modifier.weight(1f)) {
                Text("Age (optional)", style = SxType.BodySmall, color = Sx.Ink)
                Gap(6)
                ProtoTextField(years, { raw ->
                    years = raw.filter(Char::isDigit).take(3)
                    if (years.isBlank() || (years.toIntOrNull() ?: 0) in 5..120) onAgeChange(years.toIntOrNull() ?: 0)
                }, "Age", modifier = Modifier.testTag("setup_age"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        if (!ageOk) Text("Enter an age from 5 to 120 or leave it blank.", color = Sx.Ink, style = SxType.BodySmall)
        Text("Gender (optional)", style = SxType.BodySmall, color = Sx.Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            UserGender.entries.filterNot { it == UserGender.PREFER_NOT_TO_SAY }.forEach { option ->
                ProtoPill(option.title, gender == option, {
                    onGenderChange(if (gender == option) UserGender.PREFER_NOT_TO_SAY else option)
                }, Modifier.weight(if (option == UserGender.NON_BINARY) 1.4f else 1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Goals(values: Set<Goal>, set: (Set<Goal>) -> Unit, back: () -> Unit, next: () -> Unit) {
    Poster(SetupScene.GOALS, "Where will English\n*take you?*", back,
        footer = { PrimaryButton("Continue", next, enabled = values.isNotEmpty()) }) {
        val still = setupStill()
        Text("Choose as many goals as you like.", style = SxType.Body, color = Sx.Ink)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Goal.entries.forEach { goal ->
                val chosen = goal in values
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val bg by animateColorAsState(
                    targetValue = if (chosen) Sx.Ink else Sx.White.copy(alpha = .67f),
                    animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                    label = "GoalBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (chosen) Sx.White else Sx.Ink,
                    animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                    label = "GoalFg"
                )
                Row(Modifier.choiceMotion(chosen, pressed).clip(CircleShape).background(bg)
                    .toggleable(chosen, interactionSource = interaction, indication = null, role = Role.Checkbox, onValueChange = {
                        set(if (it) values + goal else values - goal)
                    }).heightIn(min = 48.dp).padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (chosen) Icon(SxIcons.Check, null, Modifier.size(15.dp), tint = fg)
                    else Text("+", style = SxType.Option, color = fg)
                    Gutter(5)
                    Text(goal.title, style = SxType.Body, color = fg)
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
    Poster(SetupScene.TUTOR, "Choose your\n*tutor’s voice.*", back,
        footer = { PrimaryButton("Continue with ${current.name}", next) }) {
        VoiceCoaches.all.chunked(4).forEach { group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                group.forEach { coach ->
                    val chosen = coach.id == current.id
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val bg by animateColorAsState(
                        targetValue = if (chosen) Sx.Ink else Sx.White.copy(alpha = .5f),
                        animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                        label = "TutorCardBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (chosen) Sx.White else Sx.Ink,
                        animationSpec = if (still) tween(0) else tween(180, easing = EaseOutStrong),
                        label = "TutorCardFg"
                    )
                    Column(Modifier.weight(1f).choiceMotion(chosen, pressed).clip(RoundedCornerShape(17.dp))
                        .background(bg)
                        .selectable(chosen, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = { stop(); select(coach) })
                        .padding(bottom = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        TutorOrb(
                            Modifier.size(44.dp).graphicsLayer {
                                if (chosen) { scaleX = pulseScale; scaleY = pulseScale }
                            },
                            coach.name,
                            voiceId = coach.id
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
    }
}

@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    Poster(SetupScene.READY, "Your plan\nis *ready.*",
        footer = { PrimaryButton("Start Learning", next) }) {
        Text("${p.cefrLevel}  ·  ${p.dailyMinutes} min a day", style = SxType.Title, color = Sx.Ink)
        Text("${selectedCoach.name} will guide you in ${p.anchorLanguage.title}.",
            style = SxType.Body, color = Sx.Ink)
        if (p.goals.isNotEmpty()) Text(Goal.entries.filter { it in p.goals }.joinToString(" · ") { it.title },
            style = SxType.Body, color = Sx.InkSoft)
    }
}
