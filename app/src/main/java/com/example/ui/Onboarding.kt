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
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val h = maxHeight
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = h),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height((h * .07f).coerceAtMost(55.dp)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtImage(R.drawable.img_logo_mark, Modifier.size(36.dp, 41.dp), false)
                        Gutter(8)
                        Text("SpeakX", style = SxType.DisplayXl.copy(fontSize = 44.sp, lineHeight = 50.sp))
                    }
                    Gap(6)
                    Text(markup("One journal, *every* English skill"), style = SxType.BodySmall, color = Sx.Muted)
                    Gap(23)
                    Text(markup("Learn. *Speak.*\nConfidently."),
                        style = SxType.Display.copy(fontSize = 34.sp, lineHeight = 39.sp),
                        textAlign = TextAlign.Center)
                    Spring()
                    Gap(14)
                    ArtImage(R.drawable.img_welcome, Modifier.fillMaxWidth().height((h * .54f).coerceIn(200.dp, 395.dp)), false)
                }
            }
            Gap(12)
            PrimaryButton("Get Started", start, tag = "start")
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
        MonoLabel("Choose your Tutor Voice")
        Gap(8)
        VoiceCoaches.all.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { voiceOpt ->
                    val chosen = selectedVoiceId.equals(voiceOpt.id, ignoreCase = true)
                    SxCard(
                        modifier = Modifier.weight(1f),
                        color = if (chosen) Sx.BlueWash else Sx.White,
                        borderColor = if (chosen) Sx.Blue else Sx.Line,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { onSelectVoice(voiceOpt) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(voiceOpt.geminiVoice, style = SxType.CardTitle, color = Sx.Ink)
                            Text(
                                if (voiceOpt.gender == UserGender.FEMALE) "Female · Indian English" else "Male · Indian English",
                                style = SxType.BodySmall,
                                color = Sx.Muted
                            )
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
fun Ready(p: UserProfile, next: () -> Unit) {
    Sheet(footer = { Actions { PrimaryButton("Start Learning", next) } }) {
        Gap(12)
        Chip("Page 01 ready", Modifier.align(Alignment.CenterHorizontally))
        Gap(26)
        Text(markup("You're *all set!*"), style = SxType.DisplayXl, modifier = Modifier.align(Alignment.CenterHorizontally))
        Gap(10)
        Text("Let's start your English journey with\ncalm, daily practice.", color = Sx.Muted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spring()
        ArtImage(R.drawable.img_all_set, Modifier.fillMaxWidth().height(264.dp))
        Spring()
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
            Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                val anchor = if (p.anchorLanguage == AnchorLanguage.HINDI) "हिन्दी" else p.anchorLanguage.short
                listOf("${p.dailyMinutes} min" to "Daily goal", anchor to "Anchor", p.cefrLevel to "Start level")
                    .forEachIndexed { index, (value, name) ->
                        if (index > 0) VerticalHairline(Modifier.height(40.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(value, style = SxType.Section.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                            Gap(5)
                            MonoLabel(name)
                        }
                    }
            }
        }
    }
}
