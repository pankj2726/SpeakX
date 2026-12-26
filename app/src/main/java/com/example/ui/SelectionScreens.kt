package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UserProfile
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.data.avatarsForGender
import com.example.ui.components.*
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

/**
 * Dedicated Tutor Selection screen (#22 in UI_FEEDBACK_LOCK.md).
 * Lets learners browse all 4 tutors, preview each voice, and choose their active tutor.
 */
@Composable
fun TutorSelectionScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit,
    onDone: () -> Unit = onBack
) {
    val activeCoach = vm.selectedCoach.collectAsStateWithLifecycle().value
    val descriptions = remember {
        mapOf(
            "kore" to ("Warm & Clear" to "Calm, encouraging Indian English coach for daily fluency."),
            "aoede" to ("Friendly & Bright" to "Upbeat conversational coach for everyday confidence & stories."),
            "charon" to ("Formal & Crisp" to "Polished workplace & interview coach with structured pacing."),
            "puck" to ("Energetic & Sharp" to "Fast-paced practice partner for quick thinking & speaking.")
        )
    }
    Sheet(
        header = { SxTopBar(onBack) { Text("Choose Tutor", style = SxType.TopBar) } },
        footer = { Actions { PrimaryButton("Continue with ${activeCoach.name}", onDone) } }
    ) {
        Gap(8)
        Text(
            markup("Pick your *speaking* coach"),
            style = SxType.DisplayXl,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(6)
        Text(
            "All tutors speak clear Indian English, Hindi, and Hinglish.",
            style = SxType.BodySmall,
            color = Sx.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(18)
        VoiceCoaches.all.forEach { coach: VoiceCoach ->
            val isSelected = coach.id == activeCoach.id
            val (roleTag, desc) = descriptions[coach.id] ?: ("Tutor" to "English & Hinglish tutor.")
            val genderLabel = if (coach.id == "kore" || coach.id == "aoede") "Female" else "Male"
            SxCard(
                modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
                color = if (isSelected) Sx.BlueWash.copy(alpha = 0.55f) else Sx.White,
                borderColor = if (isSelected) Sx.Ink else Sx.Line,
                borderWidth = if (isSelected) 2.dp else 1.dp,
                shape = RoundedCornerShape(16.dp),
                onClick = { vm.selectVoiceCoach(coach) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Sx.WellSoft)
                            .border(2.dp, if (isSelected) Sx.Blue else Sx.Line, CircleShape)
                    ) {
                        Image(
                            painter = painterResource(coach.portraitRes),
                            contentDescription = coach.name,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                coach.name,
                                style = SxType.Title.copy(fontSize = 21.sp, fontStyle = FontStyle.Italic),
                                color = Sx.Ink
                            )
                            VoicePaletteOrbBadge(voiceId = coach.id)
                            Chip(genderLabel, background = Sx.WellSoft, foreground = Sx.Muted)
                        }
                        Text(roleTag, style = SxType.CardTitle.copy(fontSize = 12.5.sp), color = Sx.BlueInk)
                        Text(desc, style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = Sx.Muted)
                        Gap(4)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SxCard(
                                color = Sx.White,
                                borderColor = Sx.Ink,
                                shape = RoundedCornerShape(10.dp),
                                onClick = {
                                    vm.voice.speak(
                                        "Hello ${p.firstName}, I am ${coach.geminiVoice}, your SpeakX tutor.",
                                        coach.geminiVoice,
                                        p.slowSpeech
                                    )
                                }
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(SxIcons.Volume, contentDescription = "Preview ${coach.name}", modifier = Modifier.size(14.dp), tint = Sx.Ink)
                                    Text("Preview", style = SxType.ButtonSmall, color = Sx.Ink)
                                }
                            }
                            if (isSelected) {
                                Chip("Selected", background = Sx.GreenSoft, foreground = Sx.Green)
                            }
                        }
                    }
                }
            }
            Gap(12)
        }
        Gap(10)
    }
}

/**
 * Dedicated Avatar Selection screen (#23 in UI_FEEDBACK_LOCK.md).
 * Reached from the Edit pencil/gear icon directly on the Profile avatar circle.
 */
@Composable
fun AvatarSelectionScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit,
    selectedAvatarId: Int = p.avatarId,
    onSelectAvatar: ((Int) -> Unit)? = null
) {
    val allAvatars = remember(p.gender) { avatarsForGender(p.gender) }
    Sheet(
        header = { SxTopBar(onBack) { Text("Choose Avatar", style = SxType.TopBar) } },
        footer = { Actions { PrimaryButton("Save Avatar", onBack) } }
    ) {
        Gap(10)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .border(3.dp, Sx.Blue, CircleShape)
                    .padding(4.dp)
            ) {
                Image(
                    painter = painterResource(avatarRes(selectedAvatarId)),
                    contentDescription = "Selected avatar",
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            Gap(10)
            Text(
                p.firstName,
                style = SxType.Title.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                color = Sx.Ink
            )
            Text("Tap any portrait below to update your profile.", style = SxType.BodySmall, color = Sx.Muted)
        }
        Gap(22)
        allAvatars.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { avatar ->
                    val chosen = selectedAvatarId == avatar.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (chosen) Sx.BlueWash else Color.Transparent)
                            .border(
                                width = if (chosen) 3.dp else 1.dp,
                                color = if (chosen) Sx.Blue else Sx.Line,
                                shape = CircleShape
                            )
                            .clickable {
                                if (onSelectAvatar != null) onSelectAvatar(avatar.id)
                                else vm.setAvatar(avatar.id)
                            }
                            .semantics { selected = chosen }
                            .padding(4.dp)
                    ) {
                        Image(
                            painter = painterResource(avatarRes(avatar.id)),
                            contentDescription = "Avatar ${avatar.id}",
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Gap(12)
        }
        Gap(16)
    }
}
