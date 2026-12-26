package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.NeoSvgBadge
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.avatarRes
import com.example.ui.theme.Mono
import com.example.ui.theme.Sans
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType

/**
 * Immutable form draft hoisted in [Journal] so navigating EDIT_PROFILE <-> AVATAR_SELECT
 * preserves every unsaved edit cleanly without premature Firestore writes.
 */
data class EditProfileDraft(
    val name: String,
    val ageText: String,
    val gender: UserGender,
    val cefrLevel: String,
    val anchorLanguage: AnchorLanguage,
    val dailyMinutes: Int,
    val goals: Set<Goal>,
    val avatarId: Int
) {
    companion object {
        fun fromProfile(p: UserProfile) = EditProfileDraft(
            name = p.firstName,
            ageText = if (p.age > 0) p.age.toString() else "",
            gender = p.gender,
            cefrLevel = p.cefrLevel,
            anchorLanguage = p.anchorLanguage,
            dailyMinutes = p.dailyMinutes,
            goals = p.goals,
            avatarId = p.avatarId
        )
    }
}

private val cefrMeta = listOf(
    "A1" to "Starter",
    "A2" to "Basics",
    "B1" to "Everyday",
    "B2" to "Fluent",
    "C1" to "Advanced",
    "C2" to "Mastery"
)

/**
 * Complete Editorial + Neo-Brutalist redesign of `18_EDIT_PROFILE`:
 * Newsreader Italic display titles + JetBrains Mono numbered indices + Inter body inputs,
 * chunky NeoInk offset-shadow cards, equal-width segments, 3x2 CEFR grid, and 01-05 goal tiles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    profile: UserProfile,
    draft: EditProfileDraft,
    onDraftChange: (EditProfileDraft) -> Unit,
    onOpenAvatarSelect: () -> Unit,
    onSave: (EditProfileDraft) -> Unit,
    onCancel: () -> Unit
) {
    val initial = remember(profile.userId) { EditProfileDraft.fromProfile(profile) }
    val trimmedName = draft.name.trim()
    val parsedAge = if (draft.ageText.isBlank()) 0 else draft.ageText.toIntOrNull()
    val nameValid = trimmedName.length in 1..40
    val ageValid = parsedAge != null && (parsedAge == 0 || parsedAge in 5..120)
    val goalsValid = !profile.onboardingCompleted || draft.goals.isNotEmpty()
    val isValid = nameValid && ageValid && goalsValid
    val isDirty = draft.copy(name = trimmedName) != initial.copy(name = initial.name.trim())

    var showDiscardDialog by remember { mutableStateOf(false) }

    fun handleBack() {
        if (isDirty) showDiscardDialog = true else onCancel()
    }

    BackHandler(enabled = true) { handleBack() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Sx.Paper)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.example.ui.components.SxCard(
                color = Sx.White,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .size(48.dp)
                    .semantics {
                        contentDescription = "Cancel editing profile"
                        role = Role.Button
                    },
                onClick = ::handleBack
            ) {
                Icon(SxIcons.Close, null, Modifier.align(Alignment.Center).size(18.dp), tint = Sx.Ink)
            }
            Gutter(14)
            Column(Modifier.weight(1f)) {
                Text(
                    "PROFILE EDITOR",
                    style = SxType.LabelMedium.copy(fontFamily = Mono, letterSpacing = 1.6.sp),
                    color = Sx.Muted
                )
                Text(
                    "Edit your profile",
                    style = SxType.Title.copy(
                        fontFamily = Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 24.sp,
                        lineHeight = 27.sp
                    ),
                    color = Sx.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Hairline(color = Sx.Divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // HERO AVATAR & LIVE PREVIEW CARD (Prototype tint-yellow `.tile`)
            NeoOutlineBox(
                color = Sx.ProtoYellow,
                shadowDp = 2,
                radiusDp = 16,
                borderColor = Sx.ProtoTileInk,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Sx.White)
                            .border(2.dp, Sx.Blue, CircleShape)
                            .clickable(onClick = onOpenAvatarSelect),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(avatarRes(draft.avatarId)),
                            contentDescription = "Selected profile avatar",
                            modifier = Modifier.size(70.dp).clip(CircleShape)
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            trimmedName.ifBlank { "Learner" },
                            style = SxType.Display.copy(
                                fontFamily = Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 26.sp,
                                lineHeight = 29.sp
                            ),
                            color = Sx.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${draft.cefrLevel} · ${draft.anchorLanguage.short.uppercase()} · ${draft.dailyMinutes}M/DAY",
                            style = SxType.LabelMedium.copy(fontFamily = Mono),
                            color = Sx.Muted
                        )
                        Spacer(Modifier.height(2.dp))
                        NeoOutlineBox(
                            color = Sx.White,
                            shadowDp = 0,
                            radiusDp = 10,
                            borderColor = Sx.Line,
                            fillWidth = false,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .semantics {
                                    contentDescription = "Change avatar, opens avatar picker"
                                    role = Role.Button
                                }
                                .clickable(onClick = onOpenAvatarSelect)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(SxIcons.Pen, null, Modifier.size(13.dp), tint = Sx.Ink)
                                Text(
                                    "Change Avatar",
                                    style = SxType.ButtonSmall.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold),
                                    color = Sx.Ink
                                )
                            }
                        }
                    }
                }
            }

            // 01 IDENTITY
            EditSectionHeader("01", "IDENTITY")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (profile.email.isNotBlank()) {
                    NeoOutlineBox(color = Sx.WellSoft, shadowDp = 0, radiusDp = 14, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(SxIcons.Lock, "Read-only email", Modifier.size(16.dp), tint = Sx.Muted)
                            Column(Modifier.weight(1f)) {
                                MonoLabel("Verified Account", color = Sx.Muted)
                                Text(profile.email, style = SxType.Body.copy(fontFamily = Sans), color = Sx.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Custom Neo-Brutalist Name Input
                NeoTextInputField(
                    label = "DISPLAY NAME",
                    value = draft.name,
                    placeholder = "What should we call you?",
                    isError = !nameValid,
                    helperText = if (!nameValid) "Enter 1–40 characters." else "Appears in italics on your Profile header.",
                    onValueChange = { onDraftChange(draft.copy(name = it.take(40))) }
                )

                // Custom Neo-Brutalist Age Input
                NeoTextInputField(
                    label = "AGE (OPTIONAL)",
                    value = draft.ageText,
                    placeholder = "5 – 120",
                    isError = !ageValid,
                    keyboardType = KeyboardType.Number,
                    helperText = if (!ageValid) "Enter 5–120 or leave blank." else "Keeps slang & reading age-appropriate.",
                    onValueChange = { raw ->
                        onDraftChange(draft.copy(ageText = raw.filter(Char::isDigit).take(3)))
                    }
                )

                // Gender 2x2 equal-width Journal segments
                MonoLabel("GENDER", color = Sx.Muted)
                UserGender.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { g ->
                            val isSelected = draft.gender == g
                            NeoOutlineBox(
                                color = if (isSelected) Sx.Ink else Sx.White,
                                borderColor = if (isSelected) Sx.Ink else Sx.Line,
                                shadowDp = 0,
                                radiusDp = 12,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        selected = isSelected
                                        role = Role.RadioButton
                                    }
                                    .clickable { onDraftChange(draft.copy(gender = g)) }
                            ) {
                                Text(
                                    g.title,
                                    style = SxType.Button.copy(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
                                    color = if (isSelected) Sx.White else Sx.Ink,
                                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 02 LEARNING PROFILE
            EditSectionHeader("02", "LEARNING PROFILE")
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                MonoLabel("CURRENT LEVEL (CEFR)", color = Sx.Muted)
                cefrMeta.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (code, sub) ->
                            val isSelected = draft.cefrLevel == code
                            NeoOutlineBox(
                                color = if (isSelected) Sx.BlueSoft else Sx.White,
                                borderColor = if (isSelected) Sx.ProtoTileInk else Sx.Line,
                                shadowDp = if (isSelected) 2 else 0,
                                radiusDp = 12,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .semantics {
                                        selected = isSelected
                                        role = Role.RadioButton
                                    }
                                    .clickable { onDraftChange(draft.copy(cefrLevel = code)) }
                            ) {
                                Column(
                                    Modifier.align(Alignment.Center).padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        code,
                                        style = SxType.Stat.copy(fontFamily = Serif, fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal, fontSize = 21.sp),
                                        color = if (isSelected) Sx.BlueInk else Sx.Ink
                                    )
                                    Text(
                                        sub.uppercase(),
                                        style = SxType.Label.copy(fontFamily = Mono, fontSize = 8.5.sp),
                                        color = if (isSelected) Sx.BlueInk else Sx.Muted
                                    )
                                }
                            }
                        }
                    }
                }

                MonoLabel("EXPLAIN IN", color = Sx.Muted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnchorLanguage.entries.forEach { lang ->
                        val isSelected = draft.anchorLanguage == lang
                        NeoOutlineBox(
                            color = if (isSelected) Sx.BlueSoft else Sx.White,
                            borderColor = if (isSelected) Sx.ProtoTileInk else Sx.Line,
                            shadowDp = if (isSelected) 2 else 0,
                            radiusDp = 12,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .semantics {
                                    selected = isSelected
                                    role = Role.RadioButton
                                }
                                .clickable { onDraftChange(draft.copy(anchorLanguage = lang)) }
                        ) {
                            Text(
                                lang.title,
                                style = SxType.Button.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (isSelected) Sx.BlueInk else Sx.Ink,
                                modifier = Modifier.align(Alignment.Center).padding(horizontal = 4.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            // 03 DAILY TARGET & GOALS
            EditSectionHeader("03", "DAILY TARGET & GOALS")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MonoLabel("DAILY PRACTICE TARGET", color = Sx.Muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 20, 30, 45, 60).forEach { mins ->
                        val isSelected = draft.dailyMinutes == mins
                        NeoOutlineBox(
                            color = if (isSelected) Sx.Well else Sx.White,
                            borderColor = if (isSelected) Sx.Ink else Sx.Line,
                            shadowDp = 0,
                            radiusDp = 11,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    selected = isSelected
                                    role = Role.RadioButton
                                }
                                .clickable { onDraftChange(draft.copy(dailyMinutes = mins)) }
                        ) {
                            Text(
                                "${mins}m",
                                style = SxType.MonoRow.copy(fontFamily = Mono, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal),
                                color = Sx.Ink,
                                modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("LEARNING GOALS", color = Sx.Muted)
                    Text(
                        "${draft.goals.size} / 5 SELECTED",
                        style = SxType.LabelMedium.copy(fontFamily = Mono),
                        color = Sx.BlueInk
                    )
                }
                Goal.entries.forEachIndexed { idx, goal ->
                    val isSelected = goal in draft.goals
                    NeoOutlineBox(
                        color = if (isSelected) Sx.GreenSoft else Sx.White,
                        borderColor = if (isSelected) Sx.Green else Sx.Line,
                        shadowDp = 0,
                        radiusDp = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .semantics {
                                selected = isSelected
                                role = Role.Checkbox
                            }
                            .clickable {
                                val next = when {
                                    isSelected && draft.goals.size > 1 -> draft.goals - goal
                                    !isSelected && draft.goals.size < 5 -> draft.goals + goal
                                    else -> draft.goals
                                }
                                onDraftChange(draft.copy(goals = next))
                            }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeoSvgBadge(artKey = goal.name, size = 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(goal.title, style = SxType.CardTitle.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                                Text(goal.subtitle, style = SxType.BodySmall.copy(fontFamily = Sans, fontSize = 11.5.sp), color = Sx.Muted)
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Sx.Green else Sx.WellSoft)
                                    .border(1.dp, if (isSelected) Sx.Green else Sx.Line, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(SxIcons.Check, null, Modifier.size(14.dp), tint = Sx.White)
                                } else {
                                    Text(
                                        (idx + 1).toString().padStart(2, '0'),
                                        style = SxType.Label.copy(fontFamily = Mono, fontSize = 9.sp),
                                        color = Sx.Muted
                                    )
                                }
                            }
                        }
                    }
                }
                if (!goalsValid) {
                    Text("Pick at least 1 learning goal.", style = SxType.BodySmall, color = Sx.Red)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Sticky Bottom Save Bar
        Hairline(color = Sx.Divider)
        Box(
            Modifier
                .fillMaxWidth()
                .background(Sx.Paper)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val saveEnabled = isDirty && isValid
            NeoOutlineBox(
                color = if (saveEnabled) Sx.Ink else Sx.Well,
                borderColor = if (saveEnabled) Sx.Ink else Sx.Line,
                shadowDp = 0,
                radiusDp = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(enabled = saveEnabled) { onSave(draft.copy(name = trimmedName)) }
            ) {
                Text(
                    if (saveEnabled) "Save Profile Changes" else if (!isValid) "Fix highlighted fields" else "All Changes Saved",
                    style = SxType.Button.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                    color = if (saveEnabled) Sx.White else Sx.Muted,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = Sx.White,
            title = { Text("Discard unsaved changes?", style = SxType.Title) },
            text = { Text("You have edits that haven't been saved yet.", style = SxType.BodySmall, color = Sx.Muted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onCancel()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Discard", color = Sx.Red) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Keep Editing", color = Sx.Ink) }
            }
        )
    }
}

@Composable
private fun EditSectionHeader(number: String, title: String) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Sx.Ink)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(number, style = SxType.LabelMedium.copy(fontFamily = Mono), color = Sx.White)
        }
        Text(
            title,
            style = SxType.LabelMedium.copy(fontFamily = Mono, letterSpacing = 1.6.sp),
            color = Sx.Muted
        )
        Box(Modifier.weight(1f).height(1.dp).background(Sx.Divider))
    }
}

@Composable
private fun NeoTextInputField(
    label: String,
    value: String,
    placeholder: String,
    isError: Boolean,
    helperText: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MonoLabel(label, color = if (isError) Sx.Red else Sx.Muted)
        NeoOutlineBox(
            color = Sx.White,
            borderColor = if (isError) Sx.Red else Sx.Line,
            shadowDp = 0,
            radiusDp = 12,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = SxType.Body.copy(fontFamily = Sans), color = Sx.Muted)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = SxType.Option.copy(fontFamily = Sans, fontWeight = FontWeight.Medium, color = Sx.Ink),
                    cursorBrush = SolidColor(Sx.Ink),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Text(
            helperText,
            style = SxType.BodySmall.copy(fontFamily = Sans, fontSize = 11.5.sp),
            color = if (isError) Sx.Red else Sx.Muted,
            modifier = Modifier.then(
                if (isError) Modifier.semantics {
                    liveRegion = LiveRegionMode.Assertive
                    error(helperText)
                } else Modifier
            )
        )
    }
}

@Composable
internal fun NeoOutlineBox(
    color: Color,
    shadowDp: Int,
    radiusDp: Int,
    modifier: Modifier = Modifier,
    borderColor: Color = Sx.Line,
    fillWidth: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(radiusDp.dp)
    Box(modifier = modifier) {
        if (shadowDp > 0) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = shadowDp.dp)
                    .background(Sx.ProtoTileInk, shape)
            )
        }
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.wrapContentSize())
                .defaultMinSize(minHeight = 42.dp)
                .padding(bottom = shadowDp.dp)
                .clip(shape)
                .background(color)
                .border(1.dp, borderColor, shape),
            content = content
        )
    }
}
