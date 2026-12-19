package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.SpeakXAiModelCatalog
import com.example.model.SpeakXProfileAvatarCatalog
import com.example.model.UserProfile
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioInsetGroup
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioStat
import com.example.ui.components.StudioSurface
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel,
    onOpenPlacementTest: () -> Unit,
    onSignOut: () -> Unit
) {
    val c = MaterialTheme.speakX
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val offlineLessonsReady by viewModel.offlineLessonsReady.collectAsStateWithLifecycle()
    val lowDataMode by viewModel.lowDataMode.collectAsStateWithLifecycle()
    val reducedMotionOverride by viewModel.reducedMotionOverride.collectAsStateWithLifecycle()

    val clipboard: ClipboardManager = LocalClipboardManager.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showEditIdentityDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var draftAvatarId by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }

    var speedSlider by remember(profile.speakingSpeed) { mutableFloatStateOf(profile.speakingSpeed.toFloat()) }
    var warmthSlider by remember(profile.voiceWarmth) { mutableFloatStateOf(profile.voiceWarmth.toFloat()) }
    var formalitySlider by remember(profile.voiceFormality) { mutableFloatStateOf(profile.voiceFormality.toFloat()) }

    val savedWords = (savedWordsState as? DataState.Success)?.data.orEmpty()
    val selectedModel = profile.selectedAiModel()

    if (showEditIdentityDialog) {
        AlertDialog(
            onDismissRequest = { showEditIdentityDialog = false },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.inkMuted,
            title = { Text("Edit Nickname & Avatar", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        placeholder = "Your nickname",
                        label = "Nickname",
                        singleLine = true,
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            viewModel.updateIdentity(draftName, draftAvatarId)
                            showEditIdentityDialog = false
                        },
                        modifier = Modifier.testTag("profile_edit_name_input")
                    )
                    Text("Choose your companion emblem", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeakXProfileAvatarCatalog.forEach { avatar ->
                            val isChosen = draftAvatarId == avatar.id
                            Surface(
                                shape = SpeakXShape.chip,
                                color = if (isChosen) c.accentSoft else c.inset,
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) c.accentInk else c.hairline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(SpeakXShape.chip)
                                    .clickable { draftAvatarId = avatar.id }
                                    .testTag("profile_avatar_${avatar.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProfileAvatarArt(
                                        avatarId = avatar.id,
                                        displayName = draftName,
                                        sizeDp = 32.dp
                                    )
                                    Text(
                                        text = avatar.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isChosen) c.accentInk else c.ink
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateIdentity(draftName, draftAvatarId)
                        showEditIdentityDialog = false
                    },
                    modifier = Modifier.testTag("profile_save_identity_button")
                ) { Text("Save", color = c.accentInk) }
            },
            dismissButton = {
                TextButton(onClick = { showEditIdentityDialog = false }) {
                    Text("Cancel", color = c.inkMuted)
                }
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearExportedJson() },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.inkMuted,
            title = { Text("Your SpeakX Data Export (JSON)") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(exportedJson!!, style = MaterialTheme.typography.bodySmall, color = c.ink)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(exportedJson!!))
                    viewModel.clearExportedJson()
                }) { Text("Copy & Close", color = c.accentInk) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearExportedJson() }) {
                    Text("Close", color = c.inkMuted)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.inkMuted,
            title = { Text("Delete All SpeakX Data?") },
            text = {
                Text("This permanently deletes your profile, chapter progress, saved wordbook, sessions, and feedback reports from Cloud Firestore, then signs you out.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteAllMyData(onDeleted = onSignOut)
                }) { Text("Delete Everything", color = c.roseInk) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = c.inkMuted)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.displayLarge,
                    color = c.ink
                )
                Text(
                    text = "Gemini voice, appearance, wordbook & privacy",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted
                )
            }
        }

        // Editorial Identity Block
        item {
            StudioSurface(padding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatarArt(
                        avatarId = profile.avatarId,
                        displayName = profile.displayName,
                        sizeDp = 56.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.ink
                        )
                        if (profile.email.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${profile.selectedAvatar().label} · ${selectedModel.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.accentInk
                        )
                    }
                    IconButton(
                        onClick = {
                            draftName = profile.displayName
                            draftAvatarId = profile.avatarId
                            showEditIdentityDialog = true
                        },
                        modifier = Modifier.testTag("profile_edit_identity_button")
                    ) {
                        Icon(
                            imageVector = SpeakXIcons.Edit,
                            contentDescription = "Edit nickname and avatar",
                            tint = c.inkMuted
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                StudioInsetGroup(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioStat(
                            label = "CEFR",
                            value = profile.cefrLevel,
                            modifier = Modifier.weight(1f),
                            accent = c.accentInk
                        )
                        StudioStat(
                            label = "Total XP",
                            value = "${profile.totalXp}",
                            modifier = Modifier.weight(1f)
                        )
                        StudioStat(
                            label = "Voice",
                            value = activeVoice.name,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                StudioButton(
                    text = "Retake Placement Test",
                    onClick = onOpenPlacementTest,
                    containerColor = c.primaryActionBg,
                    contentColor = c.primaryActionFg,
                    cornerRadius = 24.dp,
                    icon = SpeakXIcons.School,
                    testTagName = "profile_retake_placement"
                )
            }
        }

        // Appearance & Accessibility (Theme Switch + Reduced Motion + Offline & Low-Data)
        item {
            StudioSectionHeader(
                title = "Appearance & Accessibility",
                subtitle = "Switch theme and tune the app to your preference."
            )
        }

        item {
            StudioCard {
                StudioSegmentedBar(
                    options = AppThemeMode.entries.map { it.label },
                    selectedIndex = AppThemeMode.entries.indexOf(themeMode),
                    onSelect = { idx -> viewModel.setThemeMode(AppThemeMode.entries[idx]) },
                    testTagPrefix = "profile_theme"
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reduced Motion", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(
                            "Disable entrance effects",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                    }
                    Switch(
                        checked = profile.reducedMotion || reducedMotionOverride,
                        onCheckedChange = { enabled ->
                            viewModel.setReducedMotionOverride(enabled)
                            viewModel.updateVoiceAndToneSetting(
                                mapOf("reducedMotion" to enabled),
                                if (enabled) "Reduced motion enabled" else "Reduced motion disabled"
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = c.onAccent,
                            checkedTrackColor = c.accentFill
                        ),
                        modifier = Modifier.testTag("profile_reduced_motion_switch")
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offline Lesson Pack", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(
                            "Keep lessons ready offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                    }
                    Switch(
                        checked = offlineLessonsReady,
                        onCheckedChange = { viewModel.setOfflineLessonsReady(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = c.onAccent,
                            checkedTrackColor = c.accentFill
                        ),
                        modifier = Modifier.testTag("profile_offline_pack_switch")
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Low-Data Audio Mode", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(
                            "Use compact audio for slower networks",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                    }
                    Switch(
                        checked = lowDataMode,
                        onCheckedChange = { viewModel.setLowDataMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = c.onAccent,
                            checkedTrackColor = c.accentFill
                        ),
                        modifier = Modifier.testTag("profile_low_data_switch")
                    )
                }
            }
        }

        // Gemini AI Model Selector
        item {
            StudioSectionHeader(
                title = "Gemini AI Coach Model",
                subtitle = "Choose which Gemini model powers coaching, doubts & writing polish"
            )
        }

        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeakXAiModelCatalog.forEach { model ->
                        val isSelected = selectedModel.id == model.id
                        StudioSurface(
                            role = SurfaceRole.INSET,
                            padding = 12.dp,
                            shape = SpeakXShape.chip,
                            fillOverride = if (isSelected) c.accentSoft else c.inset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SpeakXShape.chip)
                                .clickable(
                                    role = Role.RadioButton,
                                    onClickLabel = "Use ${model.label}"
                                ) { viewModel.switchAiModel(model.id) }
                                .semantics {
                                    selected = isSelected
                                    stateDescription = if (isSelected) "Selected AI model" else "Not selected"
                                }
                                .testTag("profile_model_${model.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(model.label, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                        StudioBadge(
                                            text = model.badge,
                                            backgroundColor = if (isSelected) c.accentFill else c.card,
                                            contentColor = if (isSelected) c.onAccent else c.inkMuted
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(model.description, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = SpeakXIcons.Check,
                                        contentDescription = "Selected model",
                                        tint = c.accentInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Saved Wordbook (Synced to Cloud Firestore)
        item {
            StudioSectionHeader(
                title = "My Saved Wordbook (${savedWords.size})",
                subtitle = "Words, idioms, slangs & tenses bookmarked across SpeakX"
            )
        }

        item {
            ProfileSavedWordbookSection(
                savedWords = savedWords,
                activeAudioTag = activeAudioTag,
                isSynthesizing = isSynthesizing,
                isSpeaking = isSpeaking,
                viewModel = viewModel
            )
        }

        // Coach Persona & Tone
        item {
            StudioSectionHeader(
                title = "Coach Persona & Tone",
                subtitle = "Updates take effect immediately on your next Gemini Live call"
            )
        }

        item {
            ProfileCoachPersonaCard(
                profile = profile,
                viewModel = viewModel
            )
        }

        // Official Gemini HD Voice Catalog
        item {
            StudioSectionHeader(
                title = "Google Gemini Built-in Voices (8)",
                subtitle = "Verified card = spoken voice identity · Tap play to preview"
            )
        }

        item {
            ProfileVoiceCatalogCard(
                profile = profile,
                activeVoice = activeVoice,
                speedSlider = speedSlider,
                onSpeedChange = { speedSlider = it },
                warmthSlider = warmthSlider,
                onWarmthChange = { warmthSlider = it },
                formalitySlider = formalitySlider,
                onFormalityChange = { formalitySlider = it },
                activeAudioTag = activeAudioTag,
                isSynthesizing = isSynthesizing,
                isSpeaking = isSpeaking,
                viewModel = viewModel
            )
        }

        // Privacy Center
        item {
            StudioSectionHeader(
                title = "Privacy & Data Rights (DPDPA 2023)",
                subtitle = "Voices are powered by Google Gemini AI. Export or erase data anytime."
            )
        }

        item {
            ProfilePrivacyCenterCard(
                profile = profile,
                viewModel = viewModel,
                onRequestDelete = { showDeleteDialog = true },
                onSignOut = onSignOut
            )
        }
    }
}
