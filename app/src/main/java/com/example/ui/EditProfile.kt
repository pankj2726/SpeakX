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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AnchorLanguage
import com.example.data.CefrLevels
import com.example.data.Goal
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.avatarRes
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
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SxCard(
                modifier = Modifier
                    .size(48.dp)
                    .semantics {
                        contentDescription = "Cancel editing profile"
                        role = Role.Button
                    },
                color = Sx.White,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(12.dp),
                onClick = ::handleBack
            ) {
                Icon(SxIcons.Close, null, Modifier.align(Alignment.Center).size(18.dp), tint = Sx.Ink)
            }
            Gutter(12)
            Text(
                "Edit Profile",
                style = SxType.TopBar.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                color = Sx.Ink,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { onSave(draft.copy(name = trimmedName)) },
                enabled = isDirty && isValid,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    "Save",
                    style = SxType.Button,
                    color = if (isDirty && isValid) Sx.BlueInk else Sx.Muted
                )
            }
        }
        Hairline(color = Sx.Divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // (a) Avatar preview + Change Avatar button
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = Sx.CardSoft,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(avatarRes(draft.avatarId)),
                        contentDescription = "Selected profile avatar",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, Sx.Ink, CircleShape)
                            .clickable(onClick = onOpenAvatarSelect)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            trimmedName.ifBlank { "Learner" },
                            style = SxType.CardTitle,
                            color = Sx.Ink
                        )
                        OutlinedButton(
                            onClick = onOpenAvatarSelect,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Change avatar, opens avatar picker"
                                    role = Role.Button
                                }
                        ) {
                            Text("Change Avatar", style = SxType.ButtonSmall, color = Sx.Ink)
                        }
                    }
                }
            }

            // (b) Read-only Email (when signed in)
            if (profile.email.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoLabel("Account Email", color = Sx.Muted)
                    OutlinedTextField(
                        value = profile.email,
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = { Icon(SxIcons.Lock, "Read-only email", Modifier.size(16.dp), tint = Sx.Muted) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // (c) Edit Name (1..40 chars — updates Italic header immediately on Save)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoLabel("Name", color = Sx.Muted)
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { onDraftChange(draft.copy(name = it.take(40))) },
                    placeholder = { Text("What should we call you?") },
                    singleLine = true,
                    isError = !nameValid,
                    supportingText = {
                        if (!nameValid) {
                            Text(
                                "Enter a name (1–40 characters).",
                                color = Sx.Red,
                                modifier = Modifier.semantics {
                                    liveRegion = LiveRegionMode.Assertive
                                    error("Name cannot be empty")
                                }
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // (d) Age (optional unset=0 or 5..120; unset/under-13 keeps slang filter all_ages)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoLabel("Age (optional)", color = Sx.Muted)
                OutlinedTextField(
                    value = draft.ageText,
                    onValueChange = { raw ->
                        onDraftChange(draft.copy(ageText = raw.filter(Char::isDigit).take(3)))
                    },
                    placeholder = { Text("Your age (5–120)") },
                    singleLine = true,
                    isError = !ageValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text(
                            if (!ageValid) "Enter a valid age between 5 and 120, or leave blank."
                            else "Used to keep vocabulary & slang age-appropriate.",
                            color = if (!ageValid) Sx.Red else Sx.Muted
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // (e) Gender
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel("Gender", color = Sx.Muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    UserGender.entries.forEach { g ->
                        val selected = draft.gender == g
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(gender = g)) },
                            label = { Text(g.title, style = SxType.BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sx.Ink,
                                selectedLabelColor = Sx.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // (f) CEFR Level
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel("Current Level (CEFR)", color = Sx.Muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CefrLevels.forEach { lvl ->
                        val selected = draft.cefrLevel == lvl
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(cefrLevel = lvl)) },
                            label = { Text(lvl, style = SxType.BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sx.BlueInk,
                                selectedLabelColor = Sx.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // (g) Anchor Language
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel("Explain In", color = Sx.Muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnchorLanguage.entries.forEach { lang ->
                        val selected = draft.anchorLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(anchorLanguage = lang)) },
                            label = { Text(lang.title, style = SxType.BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sx.Ink,
                                selectedLabelColor = Sx.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // (h) Daily Goal Minutes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel("Daily Practice Goal", color = Sx.Muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(5, 10, 15, 20, 30, 45, 60).forEach { mins ->
                        val selected = draft.dailyMinutes == mins
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(dailyMinutes = mins)) },
                            label = { Text("$mins min", style = SxType.BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sx.Ink,
                                selectedLabelColor = Sx.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // (i) Learning Goals (1..5 enforced directly matching firestore.rules)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MonoLabel("Learning Goals", color = Sx.Muted)
                    MonoLabel("${draft.goals.size} / 5", color = Sx.BlueInk)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Goal.entries.forEach { goal ->
                        val selected = goal in draft.goals
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = when {
                                    selected && draft.goals.size > 1 -> draft.goals - goal
                                    !selected && draft.goals.size < 5 -> draft.goals + goal
                                    else -> draft.goals
                                }
                                onDraftChange(draft.copy(goals = next))
                            },
                            label = { Text(goal.title, style = SxType.BodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Sx.GreenSoft,
                                selectedLabelColor = Sx.Ink
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (!goalsValid) {
                    Text("Pick at least 1 learning goal.", style = SxType.BodySmall, color = Sx.Red)
                }
            }

            Spacer(Modifier.heightIn(min = 8.dp))
            PrimaryButton(
                text = "Save Profile Changes",
                onClick = { onSave(draft.copy(name = trimmedName)) },
                enabled = isDirty && isValid
            )
            Spacer(Modifier.heightIn(min = 12.dp))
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
