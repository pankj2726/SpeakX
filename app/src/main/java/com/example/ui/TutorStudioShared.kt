package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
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
    onSelectChat: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(if (isChatActive) Sx.Paper else Color.Transparent)) {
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

        // Exact `.modes` segmented pill (`Voice` | `Chat`)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(35.dp))
                .background(if (isChatActive || !Sx.isDark) Sx.ProtoTabWell else Color(0xFF191D29))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TutorModePill(
                label = "Voice",
                icon = SxIcons.Wave,
                selected = !isChatActive, darkStage = !isChatActive && Sx.isDark,
                onClick = onSelectVoice,
                modifier = Modifier.weight(1f)
            )
            TutorModePill(
                label = "Chat",
                icon = SxIcons.Chat,
                selected = isChatActive, darkStage = !isChatActive && Sx.isDark,
                onClick = onSelectChat,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TutorModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    darkStage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(if (selected && darkStage) Color(0xFF313646) else if (selected) Sx.VoiceModeActive else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (darkStage) Color.White else if (selected) Sx.VoiceModeActiveInk else Sx.ProtoTabMuted,
            modifier = Modifier.size(18.dp)
        )
        Text(
            label,
            style = SxType.Button.copy(fontSize = 14.sp),
            color = if (darkStage) Color.White else if (selected) Sx.VoiceModeActiveInk else Sx.ProtoTabMuted
        )
    }
}

/** Shared `Choose an activity` modal sheet for both Voice & Chat modes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorActivitiesMenuSheet(
    onPickQuiz: () -> Unit,
    onPickShuffle: () -> Unit,
    onPickWriting: () -> Unit,
    onPickReading: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Sx.Paper,
        scrimColor = Sx.ProtoSheetBackdrop,
        shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text("Choose an activity", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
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
        shape = RoundedCornerShape(13.dp),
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndSessionConfirmSheet(
    onConfirmEnd: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Sx.Paper,
        scrimColor = Sx.ProtoSheetBackdrop,
        shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("End this session?", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
            Text("This clears your current chat and activity progress.", style = SxType.Body, color = Sx.Muted)
            PrimaryButton("End session", { onDismiss(); onConfirmEnd() })
            OutlineButton("Keep practising", onDismiss, borderColor = Sx.ProtoBtnOutline)
            Spacer(Modifier.height(6.dp))
        }
    }
}
