package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoAvatar
import com.example.ui.components.ProtoChoiceCard
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoSectionTitle
import com.example.ui.components.ProtoTextField
import com.example.ui.components.ProtoTile
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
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
            name = p.displayName.trim().ifBlank { p.firstName },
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

private val goalArtRes = listOf(
    R.drawable.ill_ch_workplace_interviews_fluency,
    R.drawable.ill_c11_l3,
    R.drawable.ill_lib_books,
    R.drawable.ill_game_speaking_challenge,
    R.drawable.ill_lib_library
)

/**
 * Edit Profile aligned faithfully with `Prototype_9766d5cb.html` (`profileEditor`, lines 225-231):
 * - Centered italic serif `.top` header with `.iconbtn` close button
 * - Yellow `.tile` avatar preview card with inline `Change avatar` link
 * - Clean `.section-title` serif headings (Identity, Learning profile, Daily target & goals)
 * - `.field` labels + `.input` fields (white, #D9D4CA idle / #76A9CA focus)
 * - `.grid2` Gender pills, `.grid3` CEFR `.choice` cards, `.grid3` Explain-in pills
 * - `.grid3` Daily target pills & `.choice` goalRows with EditorialSvgArt + rounded-5 checkbox
 * - Full-pill `Save changes` button in paper `.footer`
 */
@Composable
fun EditProfileScreen(
    profile: UserProfile,
    draft: EditProfileDraft,
    avatarTintIndex: Int = com.example.data.avatarOption(draft.avatarId).defaultColorIndex,
    onDraftChange: (EditProfileDraft) -> Unit,
    onOpenAvatarSelect: () -> Unit,
    onSave: (EditProfileDraft) -> Unit,
    onCancel: () -> Unit,
    tintChanged: Boolean = false
) {
    val initial = remember(profile.userId) { EditProfileDraft.fromProfile(profile) }
    val trimmedName = draft.name.trim()
    val parsedAge = if (draft.ageText.isBlank()) 0 else draft.ageText.toIntOrNull()
    val nameValid = trimmedName.length in 1..40 || (trimmedName.isNotEmpty() && trimmedName == initial.name)
    val ageValid = parsedAge != null && (draft.ageText.isBlank() || parsedAge in 5..120)
    val goalsValid = !profile.onboardingCompleted || draft.goals.isNotEmpty()
    val isValid = nameValid && ageValid && goalsValid
    val isDirty = tintChanged || draft.copy(name = trimmedName) != initial.copy(name = initial.name.trim())

    var showDiscardDialog by remember { mutableStateOf(false) }

    fun handleBack() {
        if (isDirty) showDiscardDialog = true else onCancel()
    }

    BackHandler(enabled = true) { handleBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
            .imePadding()
    ) {
        // Prototype `.top`: close iconbtn on left, centered italic serif title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            ProtoIconButton(
                icon = SxIcons.Close,
                contentDescription = "Close",
                onClick = ::handleBack,
                modifier = Modifier.align(Alignment.CenterStart).testTag("edit_profile_close")
            )
            Text(
                text = "Edit your profile",
                style = SxType.TopBar.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                color = Sx.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 21.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            // Prototype `.card.tint-yellow.row` with `#282620` border & 2.dp bottom shadow
            ProtoTile(
                color = Sx.BlueWash,
                borderColor = Sx.Line,
                shadowColor = Sx.ProtoTileInk,
                shadowDp = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProtoAvatar(
                        avatarId = draft.avatarId,
                        tintIndex = avatarTintIndex,
                        size = 72.dp,
                        borderColor = Sx.ProtoAvatarBorder,
                        borderWidth = 1.dp,
                        contentDescription = "Selected profile avatar",
                        modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAvatarSelect)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = trimmedName.ifBlank { "Your name" },
                            style = SxType.Title.copy(
                                fontFamily = Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 20.sp,
                                lineHeight = 24.sp
                            ),
                            color = Sx.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${draft.cefrLevel} · ${draft.anchorLanguage.title} · ${draft.dailyMinutes}m/day",
                            style = SxType.BodySmall,
                            color = Sx.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clickable(role = Role.Button, onClick = onOpenAvatarSelect)
                                .padding(top = 4.dp, end = 8.dp, bottom = 4.dp)
                                .testTag("change_avatar_link"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Change avatar",
                                style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = Sx.BlueInk
                            )
                        }
                    }
                }
            }

            // Section: Identity
            ProtoSectionTitle("Personal details")

            // Display name field
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Display name", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (nameValid) Sx.InkSoft else Sx.Red)
                ProtoTextField(
                    value = draft.name,
                    onValueChange = { onDraftChange(draft.copy(name = it.take(40))) },
                    placeholder = "Your name",
                    modifier = Modifier.testTag("edit_name_input")
                )
                if (!nameValid) {
                    Text(
                        "Enter 1–40 characters.",
                        style = SxType.BodySmall,
                        color = Sx.Red,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Assertive
                            error("Enter 1–40 characters.")
                        }
                    )
                }
            }

            // Age field
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Age (optional)", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = if (ageValid) Sx.InkSoft else Sx.Red)
                ProtoTextField(
                    value = draft.ageText,
                    onValueChange = { raw ->
                        onDraftChange(draft.copy(ageText = raw.filter(Char::isDigit).take(3)))
                    },
                    placeholder = "Age",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("edit_age_input")
                )
                if (!ageValid) {
                    Text(
                        "Enter 5–120 or leave blank.",
                        style = SxType.BodySmall,
                        color = Sx.Red,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Assertive
                            error("Enter 5–120 or leave blank.")
                        }
                    )
                }
            }

            if (profile.email.isNotBlank()) {
                SxCard(
                    color = Sx.Well,
                    borderColor = Sx.ProtoNoteLine,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(SxIcons.Lock, contentDescription = "Verified account", modifier = Modifier.size(16.dp), tint = Sx.Muted)
                        Column(Modifier.weight(1f)) {
                            Text("Account email", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                            Text(profile.email, style = SxType.Body, color = Sx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Gender `.grid2` pills
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Gender", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                UserGender.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { g ->
                            ProtoPill(
                                text = g.title,
                                selected = draft.gender == g,
                                onClick = { onDraftChange(draft.copy(gender = g)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Section: Learning profile
            ProtoSectionTitle("Learning profile")

            // CEFR `.grid3` choice tiles (exact prototype lines 228)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Current level (CEFR)", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                cefrMeta.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (code, sub) ->
                            val isSelected = draft.cefrLevel == code
                            ProtoChoiceTile(
                                selected = isSelected,
                                onClick = { onDraftChange(draft.copy(cefrLevel = code)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = code,
                                    style = SxType.Title.copy(
                                        fontFamily = Serif,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 20.sp,
                                        lineHeight = 24.sp
                                    ),
                                    color = Sx.Ink
                                )
                                Text(
                                    text = sub,
                                    style = SxType.BodySmall,
                                    color = Sx.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Explain in `.grid3` pills
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Explain in", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnchorLanguage.entries.forEach { lang ->
                        ProtoPill(
                            text = lang.title,
                            selected = draft.anchorLanguage == lang,
                            onClick = { onDraftChange(draft.copy(anchorLanguage = lang)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Section: Daily target & goals
            ProtoSectionTitle("Practice plan")

            // Daily practice target `.grid3` pills (5m..60m)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Daily practice target", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                listOf(5, 10, 15, 20, 30, 45, 60).chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { mins ->
                            ProtoPill(
                                text = "${mins}m",
                                selected = draft.dailyMinutes == mins,
                                onClick = { onDraftChange(draft.copy(dailyMinutes = mins)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // Learning goals matching prototype `goalRows()`
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Learning goals · ${draft.goals.size} of 5", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.InkSoft)
                Goal.entries.forEachIndexed { idx, goal ->
                    val isSelected = goal in draft.goals
                    ProtoChoiceCard(
                        selected = isSelected,
                        onClick = {
                            val next = when {
                                isSelected && draft.goals.size > 1 -> draft.goals - goal
                                !isSelected && draft.goals.size < 5 -> draft.goals + goal
                                else -> draft.goals
                            }
                            onDraftChange(draft.copy(goals = next))
                        },
                        role = Role.Checkbox
                    ) {
                        EditorialSvgArt(
                            resId = goalArtRes[idx % goalArtRes.size],
                            contentDescription = null,
                            width = 53.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(goal.title, style = SxType.CardTitle, color = Sx.Ink)
                            Text(goal.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isSelected) Sx.Ink else Color.Transparent)
                                .border(1.dp, if (isSelected) Sx.Ink else Sx.ProtoCheckIdle, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(SxIcons.Check, null, tint = Sx.White, modifier = Modifier.size(13.dp))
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

        // Prototype `.footer`: hairline + full-pill `Save changes` button
        Hairline(color = Sx.Line)
        Box(
            Modifier
                .fillMaxWidth()
                .background(Sx.Paper)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val saveEnabled = isDirty && isValid
            PrimaryButton(
                text = when {
                    saveEnabled -> "Save changes"
                    !isValid -> "Fix highlighted fields"
                    else -> "Save changes"
                },
                onClick = { onSave(draft.copy(name = trimmedName)) },
                enabled = saveEnabled,
                tag = "save_profile_button"
            )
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

/** Compact centered `.choice` tile matching the prototype's 3-column CEFR picker. */
@Composable
private fun ProtoChoiceTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val shadowDp = if (selected) 2.dp else 0.dp
    Box(modifier = modifier) {
        if (shadowDp > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = shadowDp)
                    .background(Sx.ProtoTileInk, shape)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(bottom = shadowDp)
                .clip(shape)
                .background(if (selected) Sx.BlueSoft else Sx.White)
                .border(1.dp, if (selected) Sx.ProtoTileInk else Sx.ProtoChoiceLine, shape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics {
                    this.selected = selected
                    this.role = Role.RadioButton
                }
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content
        )
    }
}
