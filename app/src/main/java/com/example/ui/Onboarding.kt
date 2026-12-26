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
            .background(Sx.White)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val h = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = h),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height((h * .08f).coerceAtMost(56.dp)))
                    // #1 Centered logo mark + title on pure white (no white square box artifact)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(R.drawable.img_speakx_mark),
                            contentDescription = "SpeakX logo",
                            modifier = Modifier.size(64.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                        Gap(8)
                        Text(
                            "SpeakX",
                            style = SxType.Display.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                            color = Sx.Ink,
                            textAlign = TextAlign.Center
                        )
                    }
                    Gap(16)
                    // #2 Centered directly below logo title, #5 extra-pronounced italic "Speak."
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "Learn. ",
                                style = SxType.DisplayXl.copy(fontSize = 34.sp, lineHeight = 40.sp, color = Sx.Ink)
                            )
                            Text(
                                "Speak.",
                                style = SxType.DisplayXl.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Medium,
                                    color = Sx.Terracotta,
                                    textGeometricTransform = androidx.compose.ui.text.style.TextGeometricTransform(skewX = -0.22f)
                                )
                            )
                        }
                        Text(
                            "Confidently.",
                            style = SxType.DisplayXl.copy(fontSize = 34.sp, lineHeight = 40.sp, color = Sx.Ink),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spring()
                    // #4 Pure #FFFFFF cozy desk editorial illustration inspired by pin.it/6lNMvqSzr
                    Image(
                        painter = painterResource(R.drawable.img_welcome_desk),
                        contentDescription = "Study desk illustration",
                        modifier = Modifier.fillMaxWidth().height((h * .38f).coerceIn(180.dp, 280.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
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
            // #3 Continue with Google directly on Welcome screen
            if (showGoogleButton) {
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !busy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Sx.NeoInk,
                        contentColor = Sx.White
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_sign_in")
                ) {
                    Image(
                        imageVector = SxIcons.GoogleG,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Continue with Google", style = SxType.Button.copy(fontWeight = FontWeight.SemiBold), color = Sx.White)
                }
                Gap(10)
            }
            OutlineButton(
                text = "Continue as guest",
                onClick = onContinueGuest,
                enabled = !busy,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(16.dp),
                tag = "guest"
            )
            Gap(16)
        }
    }
}

@Composable
private fun Step(step: Int, back: () -> Unit) {
    SxTopBar(back, trailing = { Chip("Step $step / 4") }) {}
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
    val formComplete = nickname.trim().isNotEmpty() && (ageText.toIntOrNull() ?: 0) > 0
    Sheet({ Step(2, back) }, { Actions { PrimaryButton("Continue", next, enabled = formComplete) } }) {
        Gap(10)
        // #7 Editorial illustration on Basic Information screen
        Image(
            painter = painterResource(R.drawable.img_basic_info_spot),
            contentDescription = "Study journal illustration",
            modifier = Modifier.fillMaxWidth().height(132.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
        Gap(8)
        Text(markup("Basic *information*"), style = SxType.DisplayXl)
        Gap(8)
        Text("Tell us a little about yourself to personalize your learning.", color = Sx.Muted)
        Gap(22)
        MonoLabel("Full name or nickname")
        Gap(6)
        OutlinedTextField(
            value = nickname,
            onValueChange = { onNicknameChange(it.take(40)) },
            label = { Text("What should we call you?") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(16)
        MonoLabel("Age")
        Gap(6)
        OutlinedTextField(
            value = ageText,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(3)
                ageText = digits
                onAgeChange(digits.toIntOrNull() ?: 0)
            },
            label = { Text("What's your age?") },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(18)
        MonoLabel("Gender")
        Gap(8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                UserGender.MALE to "Male",
                UserGender.FEMALE to "Female",
                UserGender.NON_BINARY to "Other"
            ).forEach { (g, label) ->
                val chosen = gender == g
                SxCard(
                    modifier = Modifier.weight(1f).semantics { selected = chosen },
                    color = if (chosen) Sx.White else Sx.CardSoft,
                    borderColor = if (chosen) Sx.Blue else Sx.Line,
                    borderWidth = if (chosen) 1.5.dp else 1.dp,
                    shape = RoundedCornerShape(12.dp),
                    onClick = { onGenderChange(g) }
                ) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = SxType.CardTitle,
                            color = if (chosen) Sx.BlueInk else Sx.Ink
                        )
                    }
                }
            }
        }
        Gap(18)
        NoteBox("Note", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text("You can choose your avatar and AI tutor voice anytime in Profile.", style = SxType.BodySmall)
        }
        Gap(12)
    }
}

@Composable
fun Language(value: AnchorLanguage, set: (AnchorLanguage) -> Unit, back: () -> Unit, next: () -> Unit) {
    Sheet({ Step(1, back) }, { Actions { PrimaryButton("Continue", next) } }) {
        Gap(10)
        Text(markup("Which *language*\ndo you prefer?"), style = SxType.DisplayXl)
        Gap(8)
        Text("We'll explain tricky grammar and phrases in the language you think in.", color = Sx.Muted)
        Gap(14)
        // #30 Tactile flat-vector 3D "HELLO" keycaps on pure #FFFFFF (pin.it/7xS55khBS)
        Image(
            painter = painterResource(R.drawable.img_language_hello),
            contentDescription = "Hello keycaps illustration",
            modifier = Modifier.fillMaxWidth().height(155.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
        Gap(16)
        AnchorLanguage.entries.forEach { lang ->
            val checked = value == lang
            SxCard(Modifier.fillMaxWidth().semantics { selected = checked }, if (checked) Sx.White else Sx.CardSoft,
                if (checked) Sx.Blue else Sx.Line, if (checked) 1.5.dp else 1.dp, onClick = { set(lang) }) {
                Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioDot(checked)
                    Gutter(14)
                    Column(Modifier.weight(1f)) {
                        Text(lang.title, style = SxType.Option)
                        if (lang.subtitle.isNotBlank()) {
                            Text(lang.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                        }
                    }
                    if (lang == AnchorLanguage.HINGLISH) Chip("Default")
                }
            }
            Gap(10)
        }
        Gap(12)
        NoteBox("Note", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text("Change your anchor language anytime in", style = SxType.BodySmall)
            Text("Profile → Learning Preferences.", style = SxType.Body.copy(fontFamily = Serif,
                fontStyle = FontStyle.Italic), color = Sx.BlueInk)
        }
    }
}

@Composable
fun Goals(values: Set<Goal>, set: (Set<Goal>) -> Unit, back: () -> Unit, next: () -> Unit) {
    val icons = listOf(R.drawable.img_goal_job, R.drawable.img_goal_travel, R.drawable.img_goal_study,
        R.drawable.img_goal_confidence, R.drawable.img_goal_others)
    Sheet({ Step(3, back) }, { Actions {
        MonoLabel(if (values.size == 1) "1 goal selected" else "${values.size} goals selected")
        Gap(10)
        PrimaryButton("Continue", next, enabled = values.isNotEmpty())
    } }) {
        Gap(10)
        Text(markup("What's your\n*main* goal?"), style = SxType.DisplayXl)
        Gap(8)
        Text("Choose one or more to shape your journal.", color = Sx.Muted)
        Gap(12)
        // #8 Pure #FFFFFF cozy desk editorial illustration inspired by pin.it/6lNMvqSzr
        Image(
            painter = painterResource(R.drawable.img_welcome_desk),
            contentDescription = "Goals study desk illustration",
            modifier = Modifier.fillMaxWidth().height(145.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
        Gap(14)
        Goal.entries.forEachIndexed { i, goal ->
            val checked = goal in values
            SxCard(Modifier.fillMaxWidth().semantics { selected = checked },
                if (checked) Sx.White else Sx.CardSoft, if (checked) Sx.Blue else Sx.Line,
                if (checked) 1.5.dp else 1.dp,
                onClick = { set(if (checked) values - goal else values + goal) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    ArtImage(icons[i], Modifier.size(44.dp))
                    Gutter()
                    Column(Modifier.weight(1f)) {
                        Text(goal.title, style = SxType.CardTitle)
                        Text(goal.subtitle, style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = Sx.Muted)
                    }
                    Gutter(4)
                    Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp))
                        .background(if (checked) Sx.Blue else Sx.White)
                        .border(1.dp, if (checked) Sx.Blue else Sx.Line, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center) {
                        if (checked) Icon(SxIcons.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Gap(9)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    Sheet(footer = { Actions { PrimaryButton("Start Learning", next) } }) {
        Gap(16)
        Chip("Your roadmap is ready", Modifier.align(Alignment.CenterHorizontally), background = Sx.TerracottaWash, foreground = Sx.Terracotta)
        Gap(18)
        Text(
            markup("Your *roadmap*\nis ready."),
            style = SxType.DisplayXl,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(8)
        Text(
            "Every lesson, conversation, and game adapts to this plan. You can adjust any of it later in Profile.",
            color = Sx.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(16)
        ArtImage(R.drawable.img_all_set, Modifier.fillMaxWidth().height(180.dp))
        Gap(16)
        SxCard(
            Modifier.fillMaxWidth(),
            color = Sx.CreamCard,
            borderColor = Sx.CreamBorder,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val activeGoals = if (p.goals.isEmpty()) listOf(Goal.CONFIDENCE) else Goal.entries.filter { it in p.goals }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("Level", color = Sx.CharcoalMuted)
                    Text(p.cefrLevel, style = SxType.CardTitle, color = Sx.NeoInk)
                }
                Hairline(color = Sx.CreamBorder)
                // Clean wrapping FlowRow so selecting ALL 5 goals never overflows or crowds!
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoLabel(if (activeGoals.size == 1) "Goal" else "Goals (${activeGoals.size})", color = Sx.CharcoalMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeGoals.forEach { goal ->
                            Chip(goal.title, background = Sx.White, foreground = Sx.NeoInk, border = Sx.CreamBorder)
                        }
                    }
                }
                val rows = listOf(
                    "Daily time" to "${p.dailyMinutes} min",
                    "Tutor" to "${selectedCoach.geminiVoice} (Indian English)",
                    "Explanations in" to p.anchorLanguage.title
                )
                rows.forEach { (label, value) ->
                    Hairline(color = Sx.CreamBorder)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel(label, color = Sx.CharcoalMuted)
                        Text(value, style = SxType.CardTitle, color = Sx.NeoInk, textAlign = TextAlign.End, modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp))
                    }
                }
            }
        }
        Gap(12)
    }
}
