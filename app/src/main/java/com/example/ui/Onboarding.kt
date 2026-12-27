package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.Chip
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoChoiceCard
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoTextField
import com.example.ui.components.RadioDot
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxTopBar
import com.example.ui.components.markup
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType

/**
 * Animated Welcome exchange illustration extracted straight from SpeakX_Profile (2).html.
 * Uses Android's built-in ImageDecoder + AnimatedImageDrawable on API 28+ (zero new deps),
 * and cleanly falls back to the static still PNG on older devices, reduced motion, or Robolectric.
 */
@Composable
private fun WelcomeExchangeArtwork(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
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
    val still = LocalReducedMotion.current || Build.FINGERPRINT.equals("robolectric", true)
    val entrance = remember(still) { Animatable(if (still) 1f else 0f) }
    val spark = remember(still) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(entrance) { if (!still) entrance.animateTo(1f, tween(900)) }
    LaunchedEffect(spark) { if (!still) spark.animateTo(1f, tween(450, delayMillis = 600)) }
    Box(Modifier.size(56.dp).semantics { contentDescription = "SpeakX logo" }) {
        for (side in listOf(-1, 1)) {
            Image(painterResource(if (side < 0) R.drawable.mark_a else R.drawable.mark_b),
                null, Modifier.fillMaxSize().graphicsLayer {
                    alpha = entrance.value
                    val distance = side * (1f - entrance.value)
                    translationX = distance * 7.dp.toPx()
                    translationY = -distance * 4.dp.toPx()
                    rotationZ = distance * 9f
                })
        }
        Image(painterResource(R.drawable.mark_spark), null, Modifier.fillMaxSize().graphicsLayer {
            alpha = spark.value
            scaleX = 0.7f + spark.value * 0.3f
            scaleY = scaleX
        })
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
    Box(
        Modifier
            .fillMaxSize()
            .background(Sx.ProtoWelcomeBg)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 21.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val h = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = h),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height((h * .05f).coerceAtMost(32.dp)))
                    WelcomeMark()
                    Gap(4)
                    Text(
                        "SpeakX",
                        style = SxType.Display.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    Gap(16)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "Learn. ",
                                style = SxType.DisplayXl.copy(fontSize = 37.sp, lineHeight = 40.sp, color = Sx.Ink)
                            )
                            Text(
                                "Speak.",
                                style = SxType.DisplayXl.copy(
                                    fontSize = 37.sp,
                                    lineHeight = 40.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = Sx.Terracotta,
                                    textGeometricTransform = androidx.compose.ui.text.style.TextGeometricTransform(skewX = -0.22f)
                                )
                            )
                        }
                        Text(
                            "Confidently.",
                            style = SxType.DisplayXl.copy(fontSize = 37.sp, lineHeight = 40.sp, color = Sx.Ink),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spring()
                    WelcomeExchangeArtwork(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((h * .44f).coerceIn(205.dp, 310.dp))
                    )
                    Gap(12)
                }
            }
            if (error.isNotEmpty()) {
                Text(error, color = Sx.Red, style = SxType.BodySmall, textAlign = TextAlign.Center)
                Gap(8)
            }
            if (busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Gap(8)
            }
            if (showGoogleButton) {
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !busy,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sx.Ink,
                        contentColor = Sx.White
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("google_sign_in")
                ) {
                    Image(
                        imageVector = SxIcons.GoogleG,
                        contentDescription = null,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text("Continue with Google", style = SxType.Button.copy(fontWeight = FontWeight.SemiBold), color = Sx.White)
                }
                Gap(10)
            }
            if (!showGoogleButton || com.example.BuildConfig.DEBUG) OutlineButton(
                text = "Continue as guest",
                onClick = onContinueGuest,
                enabled = !busy,
                borderColor = Sx.ProtoBtnOutline,
                height = 48.dp,
                shape = CircleShape,
                tag = "guest"
            )
            Gap(16)
        }
    }
}

@Composable
private fun Step(step: Int, back: () -> Unit) {
    SxTopBar(
        onBack = back,
        trailing = {
            Text(
                "Step $step of 4",
                style = SxType.BodySmall,
                color = Sx.ProtoStepBlue,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    ) {}
}

@Composable
fun Language(value: AnchorLanguage, set: (AnchorLanguage) -> Unit, back: () -> Unit, next: () -> Unit) {
    Sheet(
        header = { Step(1, back) },
        footer = {
            Column {
                Hairline()
                Actions { PrimaryButton("Continue", next) }
            }
        }
    ) {
        Gap(6)
        Text(markup("Which *language*\ndo you prefer?"), style = SxType.DisplayXl.copy(fontSize = 31.sp, lineHeight = 34.sp))
        Gap(7)
        Text("We’ll explain tricky grammar and phrases in the language you think in.", style = SxType.Body, color = Sx.Muted)
        Gap(13)
        Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(
                resId = R.drawable.ill_lib_translate,
                contentDescription = "Language preference illustration",
                width = 175.dp
            )
        }
        Gap(14)
        AnchorLanguage.entries.forEach { lang ->
            val checked = value == lang
            ProtoChoiceCard(selected = checked, onClick = { set(lang) }) {
                RadioDot(checked)
                Column(Modifier.weight(1f)) {
                    Text(lang.title, style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                    if (lang.subtitle.isNotBlank()) {
                        Text(lang.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                    }
                }
            }
            Gap(11)
        }
        Gap(5)
        NoteBox(label = "", color = Sx.Well) {
            Text("You can change this anytime in Learning Preferences.", style = SxType.BodySmall, color = Sx.InkSoft)
        }
        Gap(12)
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
    var ageText by rememberSaveable { mutableStateOf(if (age > 0) age.toString() else "") }
    val formComplete = nickname.trim().isNotEmpty()
    Sheet(
        header = { Step(2, back) },
        footer = {
            Column {
                Hairline()
                Actions { PrimaryButton("Continue", next, enabled = formComplete) }
            }
        }
    ) {
        Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(
                resId = R.drawable.ill_lib_notebook,
                contentDescription = "Notebook illustration",
                width = 175.dp
            )
        }
        Gap(6)
        Text(markup("Basic *information*"), style = SxType.DisplayXl.copy(fontSize = 31.sp, lineHeight = 34.sp))
        Gap(7)
        Text("Tell us a little about yourself to personalize your learning.", style = SxType.Body, color = Sx.Muted)
        Gap(15)
        Text("Full name or nickname", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
        Gap(7)
        ProtoTextField(
            value = nickname,
            onValueChange = { onNicknameChange(it.take(40)) },
            placeholder = "What should we call you?",
            modifier = Modifier.imePadding()
        )
        Gap(15)
        Text("Age (optional)", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
        Gap(7)
        ProtoTextField(
            value = ageText,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(3)
                ageText = digits
                onAgeChange(digits.toIntOrNull() ?: 0)
            },
            placeholder = "What’s your age?",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.imePadding()
        )
        Gap(15)
        Text("Gender (optional)", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
        Gap(7)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                UserGender.MALE to "Male",
                UserGender.FEMALE to "Female",
                UserGender.NON_BINARY to "Other"
            ).forEach { (g, label) ->
                ProtoPill(
                    text = label,
                    selected = gender == g,
                    onClick = { onGenderChange(g) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Gap(16)
        NoteBox(label = "", color = Sx.Well) {
            Text("Choose your avatar and AI tutor voice later in Profile.", style = SxType.BodySmall, color = Sx.InkSoft)
        }
        Gap(12)
    }
}

@Composable
fun Goals(values: Set<Goal>, set: (Set<Goal>) -> Unit, back: () -> Unit, next: () -> Unit) {
    val goalArts = listOf(
        R.drawable.ill_ch_workplace_interviews_fluency,
        R.drawable.ill_c11_l3,
        R.drawable.ill_lib_books,
        R.drawable.ill_game_speaking_challenge,
        R.drawable.ill_lib_library
    )
    Sheet(
        header = { Step(3, back) },
        footer = {
            Column {
                Hairline()
                Actions { PrimaryButton("Continue", next, enabled = values.isNotEmpty()) }
            }
        }
    ) {
        Gap(4)
        Text(markup("What’s your\n*main goal?*"), style = SxType.DisplayXl.copy(fontSize = 31.sp, lineHeight = 34.sp))
        Gap(7)
        Text("Choose one or more to shape your journal.", style = SxType.Body, color = Sx.Muted)
        Gap(13)
        Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(
                resId = R.drawable.ill_ch_workplace_interviews_fluency,
                contentDescription = "Goals illustration",
                width = 180.dp
            )
        }
        Gap(14)
        Goal.entries.forEachIndexed { i, goal ->
            val checked = goal in values
            ProtoChoiceCard(
                selected = checked,
                onClick = { set(if (checked) values - goal else values + goal) },
                role = Role.Checkbox
            ) {
                EditorialSvgArt(resId = goalArts[i], contentDescription = null, width = 53.dp)
                Column(Modifier.weight(1f)) {
                    Text(goal.title, style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                    Text(goal.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                }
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
            }
            Gap(11)
        }
        Gap(8)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    Sheet(
        footer = {
            Column {
                Hairline()
                Actions { PrimaryButton("Start Learning", next) }
            }
        }
    ) {
        Gap(16)
        Text(
            "Step 4 of 4",
            style = SxType.BodySmall,
            color = Sx.ProtoStepBlue,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(14)
        Text(
            markup("Your *roadmap*\nis ready."),
            style = SxType.DisplayXl.copy(fontSize = 31.sp, lineHeight = 34.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(7)
        Text(
            "Every lesson, conversation, and game adapts to this plan. You can adjust it later in Profile.",
            style = SxType.Body,
            color = Sx.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(14)
        Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
            EditorialSvgArt(
                resId = R.drawable.ill_lib_books,
                contentDescription = "Books illustration",
                width = 250.dp
            )
        }
        Gap(12)
        SxCard(
            Modifier.fillMaxWidth(),
            color = Sx.ProtoYellow,
            borderColor = Sx.Line,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                val activeGoals = if (p.goals.isEmpty()) listOf(Goal.CONFIDENCE) else Goal.entries.filter { it in p.goals }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Level", style = SxType.BodySmall, color = Sx.Muted)
                    Text(p.cefrLevel, style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                }
                if (activeGoals.size <= 2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Goal", style = SxType.BodySmall, color = Sx.Muted)
                        Text(activeGoals.joinToString(", ") { it.title }, style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink, textAlign = TextAlign.End)
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Goals (${activeGoals.size})", style = SxType.BodySmall, color = Sx.Muted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeGoals.forEach { goal ->
                                Chip(goal.title, background = Sx.White, foreground = Sx.Ink, border = Sx.Line)
                            }
                        }
                    }
                }
                listOf(
                    "Daily time" to "${p.dailyMinutes}m",
                    "Tutor" to selectedCoach.name,
                    "Explanation language" to p.anchorLanguage.title
                ).forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = SxType.BodySmall, color = Sx.Muted)
                        Text(value, style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                    }
                }
            }
        }
        Gap(16)
    }
}
