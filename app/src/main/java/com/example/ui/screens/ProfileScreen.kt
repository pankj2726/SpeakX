package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AccentTarget
import com.example.model.CoachPersona
import com.example.model.CorrectionIntensity
import com.example.model.ExplanationLanguage
import com.example.model.HumorLevel
import com.example.model.SpeakXVoiceCatalog
import com.example.model.UserProfile
import com.example.ui.components.AnimatedAudioWaveBars
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.StudioInsetGroup
import com.example.ui.components.StudioStat
import com.example.ui.components.StudioSurface
import androidx.compose.ui.draw.clip
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SurfaceRole
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.VoiceAcousticAvatar
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.ButterFill
import com.example.ui.theme.LavenderFill
import com.example.ui.theme.Ink
import com.example.ui.theme.SageFill
import com.example.ui.theme.Hairline
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.Page
import com.example.ui.theme.RoseFill
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.Inset
import com.example.ui.theme.Panel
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
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val clipboard: ClipboardManager = LocalClipboardManager.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    var speedSlider by remember(profile.speakingSpeed) { mutableFloatStateOf(profile.speakingSpeed.toFloat()) }
    var warmthSlider by remember(profile.voiceWarmth) { mutableFloatStateOf(profile.voiceWarmth.toFloat()) }
    var formalitySlider by remember(profile.voiceFormality) { mutableFloatStateOf(profile.voiceFormality.toFloat()) }

    val savedWords = (savedWordsState as? DataState.Success)?.data.orEmpty()

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearExportedJson() },
            title = { Text("Your SpeakX Data Export (JSON)") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(exportedJson!!, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(exportedJson!!))
                    viewModel.clearExportedJson()
                }) { Text("Copy & Close") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearExportedJson() }) { Text("Close") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete All SpeakX Data?") },
            text = {
                Text("This permanently deletes your profile, chapter progress, saved wordbook, sessions, and feedback reports from Cloud Firestore, then signs you out.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteAllMyData(onDeleted = onSignOut)
                }) { Text("Delete Everything", color = RoseFill) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------------------------------------------------------------- Identity
        // Was one dense StudioCard whose only structure was a badge crammed with three
        // facts joined by middle dots ("CEFR B1 · 1240 XP · ARIA VOICE"). That string had no
        // hierarchy and no labels, so the eye could not land on any of the three. It is now a
        // name block plus a three-column stat row, which is the same information in a scannable
        // shape.
        item {
            StudioSurface(padding = 20.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LavenderFill,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile.displayName.firstOrNull()?.uppercase() ?: "P",
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkOnFill
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Ink
                        )
                        if (profile.email.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                StudioInsetGroup(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioStat(
                            label = "CEFR",
                            value = profile.cefrLevel,
                            modifier = Modifier.weight(1f),
                            accent = LavenderInk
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
                    containerColor = LavenderAction,
                    contentColor = InkOnFill,
                    icon = Icons.Default.School,
                    testTagName = "profile_retake_placement"
                )
            }
        }

        // Appearance & Accessibility (mockup profile section)
        item {
            StudioSectionHeader(
                title = "Appearance & Accessibility",
                subtitle = "Switch theme and tune the app to your preference"
            )
        }

        item {
            StudioCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall, color = Ink)
                    Spacer(Modifier.height(8.dp))
                    StudioSegmentedBar(
                        options = listOf("System", "Light", "Dark"),
                        selectedIndex = when (profile.themeMode) {
                            "light" -> 1
                            "dark" -> 2
                            else -> 0
                        },
                        onSelect = { idx ->
                            val mode = when (idx) {
                                1 -> "light"
                                2 -> "dark"
                                else -> "system"
                            }
                            viewModel.updateVoiceAndToneSetting(
                                mapOf("themeMode" to mode),
                                "Theme: ${listOf("System", "Light", "Dark")[idx]}"
                            )
                        },
                        testTagPrefix = "theme_mode"
                    )
                }
            }
        }

        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reduced Motion", style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text(
                            "Disable entrance effects",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = profile.reducedMotion,
                        onCheckedChange = {
                            viewModel.updateVoiceAndToneSetting(
                                mapOf("reducedMotion" to it),
                                if (it) "Reduced motion enabled" else "Reduced motion disabled"
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Panel, checkedTrackColor = SageFill)
                    )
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
            if (savedWords.isEmpty()) {
                EditorialEmptyStateCard(
                    badge = "Personal wordbook",
                    title = "No saved words yet",
                    subtitle = "Tap the bookmark icon on any Word of the Day, Dictionary lookup, Story word, Idiom, Slang, or Tense to build your personal revision deck."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedWords.take(15).forEach { item ->
                        val audioTag = "wb_${item.id}"
                        StudioSurface(padding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StudioBadge(item.category, backgroundColor = LavenderSoft, contentColor = LavenderInk)
                                        if (item.phonetic.isNotBlank()) {
                                            Text(item.phonetic, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.term, style = MaterialTheme.typography.titleMedium, color = Ink)
                                    Text(item.meaning, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AudioPlayPill(
                                        label = "",
                                        isLoading = activeAudioTag == audioTag && isSynthesizing,
                                        isPlaying = activeAudioTag == audioTag && isSpeaking,
                                        onClick = {
                                            if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                                viewModel.voiceController.stopSpeaking()
                                            } else {
                                                val clip = if (item.example.isNotBlank()) "${item.term}. ${item.example}" else item.term
                                                viewModel.speakWithProfile(clip, audioTag = audioTag)
                                            }
                                        }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            viewModel.toggleSavedWord(
                                                wordId = item.id,
                                                term = item.term,
                                                category = item.category,
                                                phonetic = item.phonetic,
                                                meaning = item.meaning,
                                                example = item.example
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove ${item.term}",
                                            tint = RoseFill
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Coach Persona & Tone
        item {
            StudioSectionHeader(
                title = "Coach Persona & Tone",
                subtitle = "Updates take effect immediately on your next Gemini Live call"
            )
        }

        item {
            StudioCard {
                Text("Coach persona", style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoachPersona.entries.forEach { persona ->
                        StudioChip(
                            label = persona.title,
                            selected = profile.personaEnum() == persona,
                            onClick = {
                                viewModel.updateVoiceAndToneSetting(
                                    mapOf("persona" to persona.name),
                                    "Persona updated to ${persona.title}"
                                )
                            },
                            selectedContainerColor = LavenderInk
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Correction intensity", style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(8.dp))
                StudioSegmentedBar(
                    options = CorrectionIntensity.entries.map { it.title },
                    selectedIndex = CorrectionIntensity.entries.indexOf(profile.correctionEnum()),
                    onSelect = { idx ->
                        val lvl = CorrectionIntensity.entries[idx]
                        viewModel.updateVoiceAndToneSetting(
                            mapOf("correctionIntensity" to lvl.name),
                            "Correction strictness: ${lvl.title}"
                        )
                    }
                )

                Spacer(Modifier.height(16.dp))
                Text("Humor and warmth", style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(8.dp))
                StudioSegmentedBar(
                    options = HumorLevel.entries.map { it.title },
                    selectedIndex = HumorLevel.entries.indexOf(profile.humorEnum()),
                    onSelect = { idx ->
                        val h = HumorLevel.entries[idx]
                        viewModel.updateVoiceAndToneSetting(
                            mapOf("humorLevel" to h.name),
                            "Humor level: ${h.title}"
                        )
                    }
                )

                Spacer(Modifier.height(16.dp))
                Text("Explanation language", style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExplanationLanguage.entries.forEach { lang ->
                        val chipLabel = if (lang.title == lang.nativeLabel) lang.title else "${lang.title} · ${lang.nativeLabel}"
                        StudioChip(
                            label = chipLabel,
                            selected = profile.explanationLangEnum() == lang,
                            onClick = {
                                viewModel.updateVoiceAndToneSetting(
                                    mapOf("explanationLanguage" to lang.name),
                                    "Explanations switched to ${lang.title} (${lang.nativeLabel})"
                                )
                            },
                            selectedContainerColor = LavenderInk,
                            testTagName = "profile_lang_${lang.name.lowercase()}"
                        )
                    }
                }
            }
        }

        // Verified Built-In Google Gemini HD Voice Catalog
        item {
            StudioSectionHeader(
                title = "Google Gemini Built-in Voices (8)",
                subtitle = "Verified card = spoken voice identity · Tap play to preview"
            )
        }

        item {
            StudioCard {
                Text("Model accent target", style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentTarget.entries.forEach { accent ->
                        StudioChip(
                            label = accent.title,
                            selected = profile.accentEnum() == accent,
                            onClick = {
                                viewModel.updateVoiceAndToneSetting(
                                    mapOf("accentTarget" to accent.name),
                                    "Accent target: ${accent.title}"
                                )
                            },
                            selectedContainerColor = Ink
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Hairline)
                Spacer(Modifier.height(14.dp))

                Text("Speaking Pace · ${"%.2f".format(speedSlider)}x", style = MaterialTheme.typography.labelMedium, color = Ink)
                Slider(
                    value = speedSlider,
                    onValueChange = { speedSlider = it },
                    onValueChangeFinished = {
                        viewModel.updateVoiceAndToneSetting(mapOf("speakingSpeed" to speedSlider.toDouble()))
                    },
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = LavenderInk, activeTrackColor = LavenderInk)
                )

                Text("Voice Warmth · ${(warmthSlider * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Ink)
                Slider(
                    value = warmthSlider,
                    onValueChange = { warmthSlider = it },
                    onValueChangeFinished = {
                        viewModel.updateVoiceAndToneSetting(mapOf("voiceWarmth" to warmthSlider.toDouble()))
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = SageFill, activeTrackColor = SageFill)
                )

                Text("Default Formality · ${(formalitySlider * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Ink)
                Slider(
                    value = formalitySlider,
                    onValueChange = { formalitySlider = it },
                    onValueChangeFinished = {
                        viewModel.updateVoiceAndToneSetting(mapOf("voiceFormality" to formalitySlider.toDouble()))
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink)
                )

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeakXVoiceCatalog.forEach { voice ->
                        val selected = activeVoice.id == voice.id
                        val tag = "preview_${voice.id}"
                        val loadingThis = activeAudioTag == tag && isSynthesizing
                        val playingThis = activeAudioTag == tag && isSpeaking

                        // A selectable row inside the voice-list card. It was a nested
                        // StudioCard with its own border and radius, which produced card-inside-
                        // card boxing. It is now an inset row that only changes fill when
                        // selected, so the selection is the one thing that reads.
                        StudioSurface(
                            role = SurfaceRole.INSET,
                            padding = 12.dp,
                            shape = SpeakXShape.chip,
                            fillOverride = if (selected) LavenderSoft else Panel,
                            modifier = Modifier
                                .fillMaxWidth()
                                // Clipped here as well as inside StudioSurface: the caller
                                // modifier is applied *before* the internal clip, so without this
                                // the selection ripple would paint outside the rounded row.
                                .clip(SpeakXShape.chip)
                                .clickable(
                                    role = Role.RadioButton,
                                    onClickLabel = "Use ${voice.name} as coach voice"
                                ) { viewModel.switchGeminiVoice(voice.id) }
                                .semantics {
                                    this.selected = selected
                                    stateDescription =
                                        if (selected) "Selected coach voice" else "Not selected"
                                }
                                .testTag("profile_voice_${voice.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VoiceAcousticAvatar(
                                    initial = voice.name,
                                    isActive = selected || playingThis,
                                    accentColor = LavenderInk,
                                    sizeDp = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${voice.name} · ${voice.roleSubtitle}", style = MaterialTheme.typography.titleSmall, color = Ink)
                                    Text("${voice.gender} · ${voice.toneTag} · ${voice.styleNote}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                                Surface(shape = CircleShape, color = if (playingThis) LavenderInk else Panel, modifier = Modifier.size(40.dp)) {
                                    IconButton(
                                        onClick = { viewModel.previewVoiceOption(voice.id) },
                                        modifier = Modifier.testTag("profile_preview_${voice.id}")
                                    ) {
                                        if (loadingThis) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LavenderInk)
                                        } else if (playingThis) {
                                            AnimatedAudioWaveBars(
                                                barColor = InkOnFill,
                                                widthDp = 16.dp,
                                                heightDp = 15.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Preview ${voice.name}",
                                                tint = LavenderInk,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy Center
        item {
            StudioSectionHeader(
                title = "Privacy & Data Rights (DPDPA 2023)",
                subtitle = "Voices are powered by Google Gemini AI. Export or erase data anytime."
            )
        }

        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Store Voice Session Transcripts", style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text("Optional · When OFF, transcripts stay in memory only", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Switch(
                        checked = profile.storeTranscripts,
                        onCheckedChange = {
                            viewModel.updateVoiceAndToneSetting(
                                mapOf("storeTranscripts" to it),
                                if (it) "Transcript history enabled" else "Transcript storage disabled"
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Panel, checkedTrackColor = SageFill)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Anonymous Usage Diagnostics", style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text("Optional · Pseudonymous events only, never raw audio", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Switch(
                        checked = profile.analyticsOptIn,
                        onCheckedChange = {
                            viewModel.updateVoiceAndToneSetting(
                                mapOf("analyticsOptIn" to it),
                                "Diagnostics preference saved"
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Panel, checkedTrackColor = SageFill)
                    )
                }

                Spacer(Modifier.height(16.dp))
                StudioButton(
                    text = "Export My Data (JSON)",
                    onClick = { viewModel.exportUserData() },
                    containerColor = Inset,
                    contentColor = Ink,
                    borderColor = Hairline,
                    icon = Icons.Default.Download,
                    testTagName = "privacy_export_button"
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = "Delete All My Data",
                    onClick = { showDeleteDialog = true },
                    containerColor = RoseSoft,
                    contentColor = RoseFill,
                    borderColor = RoseFill.copy(alpha = 0.25f),
                    icon = Icons.Default.DeleteForever,
                    testTagName = "privacy_delete_button"
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = "Sign Out of Google",
                    onClick = onSignOut,
                    containerColor = Panel,
                    contentColor = Ink,
                    borderColor = Hairline,
                    icon = Icons.AutoMirrored.Filled.Logout,
                    testTagName = "profile_sign_out_button"
                )
            }
        }
    }
}
