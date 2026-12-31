package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TutorLook
import com.example.data.VoiceCoach
import com.example.ui.TutorAvatarView
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType

/**
 * Prototype-04 `wardrobe()` bottom sheet allowing learners to pick an animated avatar look
 * for the active locked tutor (`Koda`, `Polaris`, `Eris`, or `Equinox`) without altering voice ID.
 */
@Composable
fun TutorWardrobeSheet(
    coach: VoiceCoach,
    currentLook: TutorLook,
    onSelect: (TutorLook) -> Unit,
    onDismiss: () -> Unit
) {
    SxBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 21.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SxSheetHeader("${coach.name}’s avatar", onClose = onDismiss)
            TutorLook.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { look ->
                        val accent = com.example.ui.tutorLookAccent(look, coach.id)
                        val chosen = look == currentLook
                        val shape = RoundedCornerShape(20.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(if (chosen) accent.wash else Sx.White)
                                .border(
                                    width = if (chosen) 2.dp else 1.dp,
                                    color = if (chosen) Sx.Ink else Sx.Line,
                                    shape = shape
                                )
                                .clickable(role = Role.RadioButton) {
                                    onSelect(look)
                                    onDismiss()
                                }
                                .semantics { selected = chosen }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TutorAvatarView(
                                modifier = Modifier.size(82.dp),
                                label = coach.name,
                                voiceId = coach.id,
                                look = look
                            )
                            Text(
                                look.label,
                                style = SxType.Body.copy(fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (chosen && Sx.isDark) Sx.Paper else Sx.Ink
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
