package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.model.AccentTarget
import com.example.model.CoachPersona
import com.example.model.CorrectionIntensity
import com.example.model.ExplanationLanguage
import com.example.model.HumorLevel
import com.example.model.SavedWordItem
import com.example.model.SpeakXVoiceCatalog
import com.example.model.UserProfile
import com.example.model.VoiceOption
import com.example.ui.components.AnimatedAudioWaveBars
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioSurface
import com.example.ui.components.VoiceAcousticAvatar
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.forText
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileSavedWordbookSection(
    savedWords: List<SavedWordItem>,
    categoryFilter: String?,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val filterOptions = listOf(
        null to "All",
        "WORD" to "Word",
        "IDIOM" to "Idiom",
        "SLANG" to "Slang",
        "TENSE" to "Tense"
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterOptions.forEach { (filterKey, label) ->
                StudioChip(
                    label = label,
                    selected = categoryFilter == filterKey,
                    onClick = { viewModel.setSavedWordsCategoryFilter(filterKey) },
                    testTagName = "wordbook_filter_${filterKey?.lowercase() ?: "all"}"
                )
            }
        }

        if (savedWords.isEmpty()) {
            EditorialEmptyStateCard(
                badge = "Personal wordbook",
                title = if (categoryFilter != null) {
                    "No saved ${categoryFilter.lowercase()} items yet"
                } else {
                    "No saved words yet"
                },
                subtitle = if (categoryFilter != null) {
                    "Switch the filter back to All or bookmark ${categoryFilter.lowercase()} items as you study."
                } else {
                    "Tap the bookmark icon on any Word of the Day, Dictionary lookup, Story word, Idiom, Slang, or Tense to build your personal revision deck."
                }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedWords.forEach { item ->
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
                                    StudioBadge(item.category, backgroundColor = c.accentSoft, contentColor = c.accentInk)
                                    if (item.phonetic.isNotBlank()) {
                                        Text(item.phonetic, style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(item.term, style = MaterialTheme.typography.titleMedium.forText(item.term), color = c.ink)
                                Text(item.meaning, style = MaterialTheme.typography.bodySmall.forText(item.meaning), color = c.inkMuted)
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
                                        imageVector = SpeakXIcons.DeleteOutline,
                                        contentDescription = "Remove ${item.term}",
                                        tint = c.roseInk
                                    )
                                }
                            }
                        }
                    }
                }
                if (hasMore) {
                    StudioButton(
                        text = "Load More Saved Words",
                        onClick = { viewModel.loadMoreSavedWords() },
                        loading = isLoadingMore,
                        containerColor = c.inset,
                        contentColor = c.ink,
                        borderColor = c.hairline,
                        testTagName = "wordbook_load_more_button"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileCoachPersonaCard(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    StudioCard {
        Text("Coach persona", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
                    selectedContainerColor = c.accentFill,
                    selectedContentColor = c.onAccent
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Correction intensity", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
        Text("Humor and warmth", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
        Text("Explanation language", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
                    selectedContainerColor = c.accentFill,
                    selectedContentColor = c.onAccent,
                    testTagName = "profile_lang_${lang.name.lowercase()}"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileVoiceCatalogCard(
    profile: UserProfile,
    activeVoice: VoiceOption,
    speedSlider: Float,
    onSpeedChange: (Float) -> Unit,
    warmthSlider: Float,
    onWarmthChange: (Float) -> Unit,
    formalitySlider: Float,
    onFormalityChange: (Float) -> Unit,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    StudioCard {
        Text("Model accent target", style = MaterialTheme.typography.titleSmall, color = c.ink)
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
                    selectedContainerColor = c.primaryActionBg,
                    selectedContentColor = c.primaryActionFg
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = c.hairline)
        Spacer(Modifier.height(14.dp))

        Text("Speaking Pace · ${"%.2f".format(speedSlider)}x", style = MaterialTheme.typography.labelMedium, color = c.ink)
        Slider(
            value = speedSlider,
            onValueChange = onSpeedChange,
            onValueChangeFinished = {
                viewModel.updateVoiceAndToneSetting(mapOf("speakingSpeed" to speedSlider.toDouble()))
            },
            valueRange = 0.7f..1.4f,
            colors = SliderDefaults.colors(thumbColor = c.accentInk, activeTrackColor = c.accentFill)
        )

        Text("Voice Warmth · ${(warmthSlider * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = c.ink)
        Slider(
            value = warmthSlider,
            onValueChange = onWarmthChange,
            onValueChangeFinished = {
                viewModel.updateVoiceAndToneSetting(mapOf("voiceWarmth" to warmthSlider.toDouble()))
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = c.emeraldInk, activeTrackColor = c.emeraldFill)
        )

        Text("Default Formality · ${(formalitySlider * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = c.ink)
        Slider(
            value = formalitySlider,
            onValueChange = onFormalityChange,
            onValueChangeFinished = {
                viewModel.updateVoiceAndToneSetting(mapOf("voiceFormality" to formalitySlider.toDouble()))
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = c.ink, activeTrackColor = c.ink)
        )

        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeakXVoiceCatalog.forEach { voice ->
                val isVoiceSelected = activeVoice.id == voice.id
                val tag = "preview_${voice.id}"
                val loadingThis = activeAudioTag == tag && isSynthesizing
                val playingThis = activeAudioTag == tag && isSpeaking

                StudioSurface(
                    role = SurfaceRole.INSET,
                    padding = 12.dp,
                    shape = SpeakXShape.chip,
                    fillOverride = if (isVoiceSelected) c.accentSoft else c.inset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SpeakXShape.chip)
                        .clickable(
                            role = Role.RadioButton,
                            onClickLabel = "Use ${voice.name} as coach voice"
                        ) { viewModel.switchGeminiVoice(voice.id) }
                        .semantics {
                            this.selected = isVoiceSelected
                            stateDescription =
                                if (isVoiceSelected) "Selected coach voice" else "Not selected"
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
                            isActive = isVoiceSelected || playingThis,
                            accentColor = c.accentFill,
                            sizeDp = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${voice.name} · ${voice.roleSubtitle}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text("${voice.gender} · ${voice.toneTag} · ${voice.styleNote}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                        }
                        IconButton(
                            onClick = { viewModel.previewVoiceOption(voice.id) },
                            modifier = Modifier.testTag("profile_preview_${voice.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (playingThis) c.accentFill else c.card,
                                border = BorderStroke(1.dp, c.hairline),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (loadingThis) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = c.accentInk
                                        )
                                    } else if (playingThis) {
                                        AnimatedAudioWaveBars(
                                            barColor = c.onAccent,
                                            widthDp = 16.dp,
                                            heightDp = 15.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = SpeakXIcons.Play,
                                            contentDescription = "Preview ${voice.name}",
                                            tint = c.accentInk,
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
}

@Composable
internal fun ProfilePrivacyCenterCard(
    profile: UserProfile,
    viewModel: SpeakXViewModel,
    onRequestDelete: () -> Unit,
    onSignOut: () -> Unit
) {
    val c = MaterialTheme.speakX
    StudioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Store Voice Session Transcripts", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text("Optional · When OFF, transcripts stay in memory only", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            Switch(
                checked = profile.storeTranscripts,
                onCheckedChange = {
                    viewModel.updateVoiceAndToneSetting(
                        mapOf("storeTranscripts" to it),
                        if (it) "Transcript history enabled" else "Transcript storage disabled"
                    )
                },
                colors = SwitchDefaults.colors(checkedThumbColor = c.onAccent, checkedTrackColor = c.accentFill)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Anonymous Usage Diagnostics", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text("Optional · Pseudonymous events only, never raw audio", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            Switch(
                checked = profile.analyticsOptIn,
                onCheckedChange = {
                    viewModel.updateVoiceAndToneSetting(
                        mapOf("analyticsOptIn" to it),
                        "Diagnostics preference saved"
                    )
                },
                colors = SwitchDefaults.colors(checkedThumbColor = c.onAccent, checkedTrackColor = c.accentFill)
            )
        }

        Spacer(Modifier.height(16.dp))
        StudioButton(
            text = "Export My Data (JSON)",
            onClick = { viewModel.exportUserData() },
            containerColor = c.inset,
            contentColor = c.ink,
            borderColor = c.hairline,
            icon = SpeakXIcons.Download,
            testTagName = "privacy_export_button"
        )
        Spacer(Modifier.height(10.dp))
        StudioButton(
            text = "Delete All My Data",
            onClick = onRequestDelete,
            containerColor = c.roseSoft,
            contentColor = c.roseInk,
            borderColor = c.roseInk.copy(alpha = 0.25f),
            icon = SpeakXIcons.DeleteForever,
            testTagName = "privacy_delete_button"
        )
        Spacer(Modifier.height(10.dp))
        StudioButton(
            text = "Sign Out",
            onClick = onSignOut,
            containerColor = c.card,
            contentColor = c.ink,
            borderColor = c.controlBorder,
            cornerRadius = 999.dp,
            icon = SpeakXIcons.Logout,
            testTagName = "profile_sign_out_button"
        )
    }
}
