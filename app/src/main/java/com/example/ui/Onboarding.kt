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
                    Text(markup("Learn English in the\n*language* you think in."),
                        style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 35.sp),
                        textAlign = TextAlign.Center)
                    Gap(12)
                    Text("Practice daily with calm AI guidance\nrooted in Hindi, Hinglish, and English.",
                        style = SxType.BodySmall, textAlign = TextAlign.Center, color = Sx.Muted)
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
fun GenderAvatarSetup(
    gender: UserGender,
    avatarId: Int,
    onSelectGender: (UserGender) -> Unit,
    onSelectAvatar: (Int) -> Unit,
    back: () -> Unit,
    next: () -> Unit
) {
    val visibleAvatars = remember(gender) { avatarsForGender(gender) }
    Sheet({ Step(2, back) }, { Actions { PrimaryButton("Continue", next) } }) {
        Gap(14)
        Text(markup("Tell us *about*\nyourself"), style = SxType.DisplayXl)
        Gap()
        Text("Pick your gender to see matching avatars for your learning journal.", color = Sx.Muted)
        Gap(18)
        MonoLabel("Gender")
        Gap(8)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            UserGender.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { option ->
                        val checked = gender == option
                        SxCard(
                            modifier = Modifier.weight(1f).semantics { selected = checked },
                            color = if (checked) Sx.BlueWash else Sx.CardSoft,
                            borderColor = if (checked) Sx.Blue else Sx.Line,
                            borderWidth = if (checked) 1.5.dp else 1.dp,
                            onClick = { onSelectGender(option) }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioDot(checked)
                                Gutter(8)
                                Text(
                                    option.title,
                                    style = SxType.CardTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Gap(22)
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonoLabel("Choose your avatar", Modifier.weight(1f))
            Chip("${visibleAvatars.size} shown", background = Sx.WellSoft, foreground = Sx.Ink)
        }
        Gap(10)
        visibleAvatars.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { avatar ->
                    val chosen = avatarId == avatar.id
                    SxCard(
                        modifier = Modifier.weight(1f).semantics { selected = chosen },
                        color = if (chosen) Sx.BlueWash else Sx.CardSoft,
                        borderColor = if (chosen) Sx.Blue else Sx.Line,
                        borderWidth = if (chosen) 1.5.dp else 1.dp,
                        onClick = { onSelectAvatar(avatar.id) }
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(avatarRes(avatar.id)),
                                contentDescription = avatar.name,
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                                    .border(if (chosen) 2.dp else 1.dp, if (chosen) Sx.Blue else Sx.Line, CircleShape)
                            )
                            Gap(6)
                            Text(
                                avatar.name,
                                style = SxType.BodySmall.copy(
                                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (chosen) Sx.BlueInk else Sx.Ink,
                                maxLines = 1
                            )
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Gap(10)
        }
        Gap(8)
        NoteBox("Privacy note", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text(
                "Only avatars matching your selection are shown. You can change this anytime in Profile.",
                style = SxType.BodySmall
            )
        }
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
                        Text(lang.subtitle, style = if (lang == AnchorLanguage.HINDI) SxType.Hindi else SxType.BodySmall,
                            color = Sx.Muted)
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
