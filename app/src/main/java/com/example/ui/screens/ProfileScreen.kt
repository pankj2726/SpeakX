package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.model.SpeakXAiModelCatalog
import com.example.updates.AppUpdateCheckResult
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo
import com.example.ui.components.AppUpdateDialog
import kotlinx.coroutines.launch
import com.example.model.UserGender
import com.example.model.UserProfile
import com.example.model.avatarsForGender
import com.example.model.defaultAvatarIdForGender
import com.example.ui.components.EditorialReveal
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioInsetGroup
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioStat
import com.example.ui.components.StudioSurface
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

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
    val savedWordsCategoryFilter by viewModel.savedWordsCategoryFilter.collectAsStateWithLifecycle()
    val hasMoreSavedWords by viewModel.hasMoreSavedWords.collectAsStateWithLifecycle()
    val isLoadingMoreSavedWords by viewModel.isLoadingMoreSavedWords.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val offlineLessonsReady by viewModel.offlineLessonsReady.collectAsStateWithLifecycle()
    val lowDataMode by viewModel.lowDataMode.collectAsStateWithLifecycle()
    val reducedMotionOverride by viewModel.reducedMotionOverride.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val reminderPrefs by viewModel.reminderPreferences.collectAsStateWithLifecycle()
    val reducedMotion = prefersReducedMotion()
    val clipboard: ClipboardManager = LocalClipboardManager.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateReminderSettings(
                context = context,
                enabled = true,
                hour = reminderPrefs.hour,
                minute = reminderPrefs.minute
            )
        } else {
            Toast.makeText(
                context,
                "Allow notifications in system settings to get daily reminders.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showEditIdentityDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var draftAvatarId by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }
    var draftGenderKey by remember(profile.gender) { mutableStateOf(profile.gender) }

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
                            viewModel.updateIdentity(draftName, draftAvatarId, draftGenderKey)
                            showEditIdentityDialog = false
                        },
                        modifier = Modifier.testTag("profile_edit_name_input")
                    )
                    Text("Profile preference", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                    val draftGender = UserGender.fromStorage(draftGenderKey)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserGender.entries.forEach { gender ->
                            StudioChip(
                                label = gender.label,
                                selected = draftGender == gender,
                                onClick = {
                                    draftGenderKey = gender.storageKey
                                    val matching = avatarsForGender(gender)
                                    val currentMatches = matching.firstOrNull { it.id == draftAvatarId }?.gender == gender
                                    if (!currentMatches && gender != UserGender.PREFER_NOT_TO_SAY) {
                                        draftAvatarId = defaultAvatarIdForGender(gender)
                                    }
                                },
                                testTagName = "profile_gender_${gender.storageKey}"
                            )
                        }
                    }
                    Text("Choose your avatar", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                    val avatarList = avatarsForGender(draftGender)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatarList.chunked(3).forEach { rowAvatars ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowAvatars.forEach { avatar ->
                                    val isChosen = draftAvatarId == avatar.id
                                    val avBg by animateColorAsState(
                                        targetValue = if (isChosen) c.accentSoft else c.inset,
                                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                        label = "profileAvBg"
                                    )
                                    val avBorder by animateColorAsState(
                                        targetValue = if (isChosen) c.accentInk else c.hairline,
                                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                        label = "profileAvBorder"
                                    )
                                    val avScale by animateFloatAsState(
                                        targetValue = if (isChosen) 1f else 0.96f,
                                        animationSpec = if (reducedMotion) snap() else spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "profileAvScale"
                                    )
                                    Surface(
                                        shape = SpeakXShape.card,
                                        color = avBg,
                                        border = BorderStroke(
                                            width = if (isChosen) 1.5.dp else 1.dp,
                                            color = avBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = avScale
                                                scaleY = avScale
                                            }
                                            .minimumInteractiveComponentSize()
                                            .clip(SpeakXShape.card)
                                            .clickable { draftAvatarId = avatar.id }
                                            .testTag("profile_avatar_${avatar.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ProfileAvatarArt(
                                                avatarId = avatar.id,
                                                displayName = draftName,
                                                sizeDp = 44.dp
                                            )
                                            Text(
                                                text = avatar.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (isChosen) c.accentInk else c.ink,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowAvatars.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateIdentity(draftName, draftAvatarId, draftGenderKey)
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
            EditorialReveal(delayMillis = 0) {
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
        }

        // Centered Editorial Identity Hero
        item {
            EditorialReveal(delayMillis = 70) {
                StudioSurface(padding = 20.dp) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = {
                                draftName = profile.displayName
                                draftAvatarId = profile.avatarId
                                draftGenderKey = profile.gender
                                showEditIdentityDialog = true
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("profile_edit_identity_button")
                        ) {
                            Icon(
                                imageVector = SpeakXIcons.Edit,
                                contentDescription = "Edit nickname and avatar",
                                tint = c.inkMuted
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileAvatarArt(
                                avatarId = profile.avatarId,
                                displayName = profile.displayName,
                                sizeDp = 74.dp
                            )
                            Text(
                                text = profile.selectedAvatar().label,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accentInk
                            )
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.ink,
                                textAlign = TextAlign.Center
                            )
                            val contactLabel = profile.email.ifBlank {
                                Firebase.auth.currentUser?.phoneNumber.orEmpty()
                            }
                            if (contactLabel.isNotBlank()) {
                                Text(
                                    text = contactLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioBadge(
                                    text = profile.cefrLevel,
                                    backgroundColor = c.goldSoft,
                                    contentColor = c.goldInk
                                )
                                StudioBadge(
                                    text = selectedModel.shortLabel,
                                    backgroundColor = c.accentSoft,
                                    contentColor = c.accentInk
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    StudioInsetGroup(padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            StudioStat(
                                label = "Streak",
                                value = "${profile.streakDays}d",
                                modifier = Modifier.weight(1f),
                                accent = c.emeraldInk
                            )
                            StudioStat(
                                label = "Daily",
                                value = "${profile.dailyMinutes}m",
                                modifier = Modifier.weight(1f)
                            )
                            StudioStat(
                                label = "Voice",
                                value = activeVoice.name,
                                modifier = Modifier.weight(1f),
                                accent = c.accentInk
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    StudioButton(
                        text = "Retake Placement Test",
                        onClick = onOpenPlacementTest,
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        icon = SpeakXIcons.School,
                        testTagName = "profile_retake_placement"
                    )
                }
            }
        }

        // Appearance & Accessibility (Theme Switch + Reminders + Reduced Motion + Offline & Low-Data)
        item {
            EditorialReveal(delayMillis = 140) {
                StudioSectionHeader(
                    title = "Appearance & Accessibility",
                    subtitle = "Switch theme and tune the app to your preference."
                )
            }
        }

        item {
            EditorialReveal(delayMillis = 180) {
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
                            Text("Daily Study Reminders", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text(
                                "Gentle nudge to protect your ${profile.streakDays}-day streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Switch(
                            checked = reminderPrefs.enabled,
                            onCheckedChange = { enableNext ->
                                if (enableNext && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.updateReminderSettings(
                                            context = context,
                                            enabled = true,
                                            hour = reminderPrefs.hour,
                                            minute = reminderPrefs.minute
                                        )
                                    } else {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    viewModel.updateReminderSettings(
                                        context = context,
                                        enabled = enableNext,
                                        hour = reminderPrefs.hour,
                                        minute = reminderPrefs.minute
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = c.onAccent,
                                checkedTrackColor = c.accentFill
                            ),
                            modifier = Modifier.testTag("profile_reminders_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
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
                title = "My Saved Wordbook (${savedWords.size}${if (hasMoreSavedWords) "+" else ""})",
                subtitle = "Words, idioms, slangs & tenses bookmarked across SpeakX"
            )
        }

        item {
            ProfileSavedWordbookSection(
                savedWords = savedWords,
                categoryFilter = savedWordsCategoryFilter,
                hasMore = hasMoreSavedWords,
                isLoadingMore = isLoadingMoreSavedWords,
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

        // Official Gemini Live Voice Catalog
        item {
            EditorialReveal(delayMillis = 220) {
                StudioSectionHeader(
                    title = "Gemini Live Voices (4)",
                    subtitle = "Official Gemini Live voice model names · Tap play to preview"
                )
            }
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

        // App Updates
        item {
            val updateScope = rememberCoroutineScope()
            var isCheckingUpdate by remember { mutableStateOf(false) }
            var updateStatusText by remember { mutableStateOf<String?>(null) }
            var manualUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

            StudioCard {
                StudioSectionHeader(
                    title = "App Updates",
                    subtitle = "Installed version v${BuildConfig.VERSION_NAME}"
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (isCheckingUpdate) "Checking…" else "Check for updates",
                    onClick = {
                        if (!isCheckingUpdate) {
                            isCheckingUpdate = true
                            updateStatusText = null
                            updateScope.launch {
                                when (val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)) {
                                    is AppUpdateCheckResult.UpdateAvailable -> {
                                        AppUpdateChecker.clearSkippedVersion(context)
                                        manualUpdate = result.info
                                        updateStatusText = "${result.info.tagName} is available."
                                    }
                                    is AppUpdateCheckResult.UpToDate -> {
                                        updateStatusText = "You're on the latest version (v${result.currentVersion})."
                                    }
                                    is AppUpdateCheckResult.Failed -> {
                                        updateStatusText = result.message
                                    }
                                }
                                isCheckingUpdate = false
                            }
                        }
                    },
                    loading = isCheckingUpdate,
                    containerColor = c.inset,
                    contentColor = c.ink,
                    borderColor = c.controlBorder,
                    testTagName = "profile_check_updates_button"
                )
                if (!updateStatusText.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = updateStatusText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted
                    )
                }
            }

            manualUpdate?.let { info ->
                AppUpdateDialog(
                    update = info,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onUpdateNow = { AppUpdateChecker.openUpdateLink(context, info) },
                    onLater = { manualUpdate = null },
                    onSkipVersion = {
                        AppUpdateChecker.skipVersion(context, info.tagName)
                        manualUpdate = null
                    }
                )
            }
        }
    }
}
