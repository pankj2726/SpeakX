package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.SxBottomSheet
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxSheetHeader
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxMotion
import com.example.ui.theme.SxType

/**
 * Shared `.tbar` + `.modes` segmented control from `SpeakX-Line-Art (1).html`
 * used pixel-for-pixel across both Live Voice (`Speaking.kt`) and Tutor Chat (`AiChatScreen`).
 */
@Composable
fun TutorSharedHeader(
    tutorName: String,
    isChatActive: Boolean,
    onBack: () -> Unit,
    onPickTutor: () -> Unit,
    onEndSession: () -> Unit,
    onSelectVoice: () -> Unit,
    chatWash: Color = Color(0xFFFFF1C9),
    tutorTone: Color = Sx.Gold,
    onSelectChat: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(Color.Transparent)) {
        // Exact `.tbar`: back .iconbtn | centered serif "{Name} ⌄" | coral `.leave` pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ProtoIconButton(
                icon = SxIcons.ChevronLeft,
                contentDescription = "Back",
                onClick = onBack
            )
            Row(
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onPickTutor)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    tutorName,
                    style = SxType.Title.copy(fontFamily = Serif, fontSize = 25.sp),
                    color = Sx.Ink
                )
                Text("⌄", style = SxType.Body.copy(fontSize = 16.sp), color = Sx.Muted)
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Sx.VoiceLeaveBg)
                    .clickable(role = Role.Button, onClick = onEndSession)
                    .semantics { contentDescription = "End" }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(SxIcons.HangUp, contentDescription = null, tint = Sx.VoiceLeaveInk, modifier = Modifier.size(18.dp))
                Text(
                    "End",
                    style = SxType.ButtonSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = Sx.VoiceLeaveInk
                )
            }
        }

        // Transparent Glassmorphism Voice/Chat pill tinted by the selected tutor avatar
        val reduced = LocalReducedMotion.current
        val darkStage = !isChatActive && Sx.isDark
        val glassContainerColor = if (Sx.isDark) tutorTone.copy(alpha = 0.16f) else tutorTone.copy(alpha = 0.22f)
        val glassBorder = Brush.verticalGradient(
            listOf(
                if (Sx.isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.90f),
                tutorTone.copy(alpha = if (Sx.isDark) 0.24f else 0.42f)
            )
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(35.dp))
                    .background(glassContainerColor)
                    .background(if (Sx.isDark) Color(0x661C1F20) else Color(0x99FFFFFF))
                    .border(1.dp, glassBorder, RoundedCornerShape(35.dp))
                    .padding(5.dp)
            ) {
                val pillWidth = maxWidth / 2
                val slideOffset by animateDpAsState(
                    targetValue = if (isChatActive) pillWidth else 0.dp,
                    animationSpec = if (reduced) tween(0) else SxMotion.ModeSliderSpring,
                    label = "ModeSliderOffset"
                )
                val sliderColor by animateColorAsState(
                    targetValue = when {
                        isChatActive -> chatWash.copy(alpha = 0.95f)
                        else -> if (Sx.isDark) tutorTone.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
                    },
                    animationSpec = if (reduced) tween(0) else tween(260),
                    label = "ModeSliderColor"
                )
                Box(
                    modifier = Modifier
                        .offset(x = slideOffset)
                        .width(pillWidth)
                        .height(42.dp)
                        .shadow(if (darkStage) 0.dp else 3.dp, RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .background(sliderColor)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TutorModePill(
                        label = "Voice",
                        icon = SxIcons.Wave,
                        selected = !isChatActive,
                        darkStage = darkStage,
                        reduced = reduced,
                        onClick = onSelectVoice,
                        modifier = Modifier.weight(1f)
                    )
                    TutorModePill(
                        label = "Chat",
                        icon = SxIcons.Chat,
                        selected = isChatActive,
                        darkStage = darkStage,
                        reduced = reduced,
                        onClick = onSelectChat,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    darkStage: Boolean,
    reduced: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 0.9f,
        animationSpec = if (reduced) tween(0) else SxMotion.IconPopSpring,
        label = "ModeIconScale"
    )
    val iconRot by animateFloatAsState(
        targetValue = if (selected) 0f else -10f,
        animationSpec = if (reduced) tween(0) else SxMotion.IconPopSpring,
        label = "ModeIconRot"
    )
    val activeTint = Color(0xFF171717)
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(30.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) activeTint else Sx.ProtoTabMuted,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    rotationZ = iconRot
                }
        )
        Text(
            label,
            style = SxType.Button.copy(fontSize = 14.sp),
            color = if (selected) activeTint else Sx.ProtoTabMuted
        )
    }
}

/** Shared `Choose an activity` modal sheet for both Voice & Chat modes. */
@Composable
fun TutorActivitiesMenuSheet(
    onPickQuiz: () -> Unit,
    onPickShuffle: () -> Unit,
    onPickWriting: () -> Unit,
    onPickReading: () -> Unit,
    onDismiss: () -> Unit
) {
    SxBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            SxSheetHeader("Choose an activity", onClose = onDismiss)
            ActivitySheetRow("Quick quiz", "Three multiple-choice questions", R.drawable.ill_game_weekly_test) {
                onDismiss(); onPickQuiz()
            }
            ActivitySheetRow("Word shuffle", "Build a sentence", R.drawable.ill_lib_grammar) {
                onDismiss(); onPickShuffle()
            }
            ActivitySheetRow("Writing task", "Reply to your tutor", R.drawable.ill_lib_notebook) {
                onDismiss(); onPickWriting()
            }
            ActivitySheetRow("Reading practice", "Read and retell", R.drawable.ill_lib_books) {
                onDismiss(); onPickReading()
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ActivitySheetRow(
    title: String,
    subtitle: String,
    artRes: Int,
    onClick: () -> Unit
) {
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            EditorialSvgArt(resId = artRes, contentDescription = null, width = 54.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = SxType.CardTitle, color = Sx.Ink)
                Text(subtitle, style = SxType.BodySmall, color = Sx.Muted)
            }
            Text("›", style = SxType.Title, color = Sx.Muted)
        }
    }
}

/** Shared `End this session?` confirmation sheet. */
@Composable
fun EndSessionConfirmSheet(
    onConfirmEnd: () -> Unit,
    onDismiss: () -> Unit
) {
    SxBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SxSheetHeader("End this session?", onClose = onDismiss)
            Text("This clears your current chat and activity progress.", style = SxType.Body, color = Sx.Muted)
            PrimaryButton("End session", { onDismiss(); onConfirmEnd() })
            OutlineButton("Keep practising", onDismiss, borderColor = Sx.Line)
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Prototype-04 Session Recap sheet using real measured session counters. */
@Composable
fun SessionRecapSheet(
    tutorName: String,
    durationSec: Int,
    turnCount: Int,
    exercisesDone: Int = 0,
    onPracticeAgain: () -> Unit,
    onReviewChat: (() -> Unit)? = null,
    onDone: () -> Unit
) {
    val timeLabel = "${durationSec / 60}:${(durationSec % 60).toString().padStart(2, '0')}"
    SxBottomSheet(onDismissRequest = onDone) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SxSheetHeader("Nice work!", onClose = onDone)
            Text(
                "Here’s a quick summary of your session with $tutorName.",
                style = SxType.Body,
                color = Sx.Muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RecapStatTile("Time", timeLabel, Modifier.weight(1f))
                RecapStatTile("Turns", turnCount.toString(), Modifier.weight(1f))
                if (exercisesDone > 0) {
                    RecapStatTile("Drills", exercisesDone.toString(), Modifier.weight(1f))
                }
            }
            PrimaryButton("Practise again", onPracticeAgain)
            if (onReviewChat != null) {
                OutlineButton("Review chat", onReviewChat, borderColor = Sx.Line)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun RecapStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    SxCard(
        modifier = modifier,
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = SxType.Stat, color = Sx.Ink)
            Text(label, style = SxType.BodySmall, color = Sx.Muted)
        }
    }
}
