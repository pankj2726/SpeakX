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
fun Welcome(start: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF9F5))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val h = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = h),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height((h * .05f).coerceAtMost(42.dp)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtImage(R.drawable.img_logo_mark, Modifier.size(28.dp, 32.dp), false)
                        Gutter(8)
                        Text(
                            "SpeakX Language Studio · On-device",
                            style = SxType.BodySmall,
                            color = Color(0xFF5E5D59)
                        )
                    }
                    Gap(14)
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            append("Learn. ")
                            pushStyle(
                                androidx.compose.ui.text.SpanStyle(
                                    color = Color(0xFFD97757),
                                    fontStyle = FontStyle.Italic
                                )
                            )
                            append("Speak.")
                            pop()
                            append("\nConfidently.")
                        },
                        style = SxType.DisplayXl.copy(
                            fontSize = 38.sp,
                            lineHeight = 42.sp,
                            color = Color(0xFF141413)
                        ),
                        textAlign = TextAlign.Center
                    )
                    Gap(6)
                    Canvas(Modifier.size(110.dp, 10.dp)) {
                        drawLine(
                            color = Color(0xFFD97757),
                            start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.6f),
                            end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.35f),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    Gap(10)
                    Text(
                        "Learn in the language you think in — Hindi, Hinglish, or English. Guided lessons and patient live voice practice.",
                        style = SxType.BodySmall,
                        color = Color(0xFF5E5D59),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spring()
                    Gap(14)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF0EEE6))
                            .border(1.dp, Color(0xFFE2DFD5), RoundedCornerShape(16.dp))
                            .padding(8.dp)
                    ) {
                        ArtImage(
                            R.drawable.img_welcome,
                            Modifier.fillMaxWidth().height((h * .40f).coerceIn(170.dp, 280.dp)),
                            false
                        )
                    }
                    Gap(6)
                    Text(
                        "Fig. 01 — Thoughtful conversation without pressure, explained in Hindi or Hinglish.",
                        style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                        color = Color(0xFF5E5D59),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Gap(12)
            Button(
                onClick = start,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF141413),
                    contentColor = Color(0xFFFAF9F5)
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("start")
            ) {
                Text("Get Started", style = SxType.Button.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFFAF9F5))
            }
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
    onSelectAvatar: (Int) -> Unit,
    onSelectVoice: (VoiceCoach) -> Unit = {},
    onPreviewVoice: (VoiceCoach) -> Unit = {},
    back: () -> Unit,
    next: () -> Unit
) {
    val visibleAvatars = remember(gender) { avatarsForGender(gender) }
    var ageText by rememberSaveable { mutableStateOf(if (age > 0) age.toString() else "") }
    Sheet({ Step(2, back) }, { Actions { PrimaryButton("Continue", next) } }) {
        Gap(14)
        Text(markup("Tell us *about*\nyourself"), style = SxType.DisplayXl)
        Gap(18)
        OutlinedTextField(
            value = nickname,
            onValueChange = { onNicknameChange(it.take(40)) },
            label = { Text("What should we call you?") },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(12)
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
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(20)
        MonoLabel("Choose your avatar")
        Gap(10)
        visibleAvatars.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { avatar ->
                    val chosen = avatarId == avatar.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .border(
                                if (chosen) 2.5.dp else 1.dp,
                                if (chosen) Sx.Blue else Sx.Line,
                                CircleShape
                            )
                            .clickable { onSelectAvatar(avatar.id) }
                            .semantics {
                                selected = chosen
                                contentDescription = "Avatar ${avatar.id}"
                            }
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(avatarRes(avatar.id)),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Gap(10)
        }
        Gap(12)
        MonoLabel("Choose your AI Tutor")
        Gap(4)
        Text("Tap a tutor to select, or preview their voice before starting.", style = SxType.BodySmall, color = Sx.Muted)
        Gap(8)
        VoiceCoaches.all.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { voiceOpt ->
                    val chosen = selectedVoiceId.equals(voiceOpt.id, ignoreCase = true)
                    SxCard(
                        modifier = Modifier.weight(1f),
                        color = if (chosen) Color(0xFFF6E3DB) else Sx.White,
                        borderColor = if (chosen) Color(0xFF141413) else Sx.Line,
                        borderWidth = if (chosen) 1.5.dp else 1.dp,
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onSelectVoice(voiceOpt) }
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Image(
                                    painter = painterResource(voiceOpt.portraitRes),
                                    contentDescription = voiceOpt.geminiVoice,
                                    modifier = Modifier.size(34.dp).clip(CircleShape).border(1.dp, Sx.Line, CircleShape)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(voiceOpt.geminiVoice, style = SxType.CardTitle, color = Sx.Ink)
                                    Text(
                                        if (voiceOpt.id == "kore" || voiceOpt.id == "aoede") "Female · Indian English" else "Male · Indian English",
                                        style = SxType.BodySmall.copy(fontSize = 10.5.sp),
                                        color = Sx.Muted
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MonoLabel(
                                    if (chosen) "Selected" else "Tap to choose",
                                    color = if (chosen) Color(0xFFD97757) else Sx.Muted
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Sx.WellSoft)
                                        .clickable { onPreviewVoice(voiceOpt) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(SxIcons.Volume, "Preview", Modifier.size(12.dp), tint = Sx.Ink)
                                    Text("Preview", style = SxType.ButtonSmall, color = Sx.Ink)
                                }
                            }
                        }
                    }
                }
            }
            Gap(8)
        }
        Gap(12)
    }
}

@Composable
fun Language(value: AnchorLanguage, set: (AnchorLanguage) -> Unit, back: () -> Unit, next: () -> Unit) {
    Sheet({ Step(1, back) }, { Actions { PrimaryButton("Continue", next) } }) {
        Gap(14)
        Text(markup("Which *language*\ndo you prefer?"), style = SxType.DisplayXl)
        Gap()
        Text("We'll explain tricky grammar and phrases in the language you think in.", color = Sx.Muted)
        Gap(26)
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
                    if (lang == AnchorLanguage.HINDI) Chip("Default")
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
        Gap(12)
        Text(markup("What's your\n*main* goal?"), style = SxType.DisplayXl)
        Gap(10)
        Text("Choose one or more to shape your journal.", color = Sx.Muted)
        Gap(22)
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

@Composable
fun Ready(p: UserProfile, selectedCoach: VoiceCoach = VoiceCoaches.all.first(), next: () -> Unit) {
    Sheet(footer = { Actions { PrimaryButton("Start Learning", next) } }) {
        Gap(16)
        Chip("Your roadmap is ready", Modifier.align(Alignment.CenterHorizontally), background = Color(0xFFF6E3DB), foreground = Color(0xFFD97757))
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
            color = Color(0xFFF4ECD5),
            borderColor = Color(0xFFE6DBC0),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val goalLabel = if (p.goals.isEmpty()) "Confidence" else p.goals.joinToString(", ") { it.title }
                val rows = listOf(
                    "Level" to p.cefrLevel,
                    "Goal" to goalLabel,
                    "Daily time" to "${p.dailyMinutes} min",
                    "Tutor" to "${selectedCoach.geminiVoice} (Indian English)",
                    "Explanations in" to p.anchorLanguage.title
                )
                rows.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) Hairline(color = Color(0xFFE6DBC0))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel(label, color = Color(0xFF5E5D59))
                        Text(value, style = SxType.CardTitle, color = Color(0xFF141413))
                    }
                }
            }
        }
        Gap(12)
    }
}
