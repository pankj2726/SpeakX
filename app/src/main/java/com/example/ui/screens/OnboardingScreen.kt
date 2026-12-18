package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentTarget
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.LearningGoal
import com.example.model.SpeakXAiModelCatalog
import com.example.model.SpeakXProfileAvatarCatalog
import com.example.model.SpeakXVoiceCatalog
import com.example.model.resolveGeminiAiModel
import com.example.model.resolveGeminiVoice
import com.example.model.resolveProfileAvatar
import com.example.ui.components.EditorialReveal
import com.example.ui.components.HomeHeadphoneLearnerArt
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    defaultNickname: String = "",
    defaultAvatarId: String = "owl",
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeChanged: (AppThemeMode) -> Unit = {},
    activeAudioTag: String?,
    isSynthesizingAudio: Boolean,
    isSpeakingAudio: Boolean,
    onPreviewVoice: (String) -> Unit,
    onFinishOnboarding: (
        nickname: String,
        avatarId: String,
        goal: LearningGoal,
        cefrLevel: CefrLevel,
        dailyMinutes: Int,
        explanationLanguage: ExplanationLanguage,
        voiceId: String,
        preferredAiModel: String,
        chosenTheme: AppThemeMode,
        accentTarget: AccentTarget,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        launchPlacement: Boolean
    ) -> Unit
) {
    val c = MaterialTheme.speakX
    var step by rememberSaveable { mutableIntStateOf(0) }
    var hindiUi by rememberSaveable { mutableStateOf(false) }

    var nickname by rememberSaveable { mutableStateOf(defaultNickname) }
    var selectedAvatarId by rememberSaveable { mutableStateOf(defaultAvatarId) }

    var coreAccepted by rememberSaveable { mutableStateOf(false) }
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var storeTranscripts by rememberSaveable { mutableStateOf(false) }
    var analyticsOptIn by rememberSaveable { mutableStateOf(false) }

    var selectedGoalName by rememberSaveable { mutableStateOf(LearningGoal.JOB.name) }
    var selectedCefrName by rememberSaveable { mutableStateOf(CefrLevel.B1.name) }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(15) }
    var selectedExplainLangName by rememberSaveable { mutableStateOf(ExplanationLanguage.HINGLISH.name) }
    var selectedVoiceId by rememberSaveable { mutableStateOf("Kore") }
    var selectedAiModelId by rememberSaveable { mutableStateOf(SpeakXAiModelCatalog.first().id) }
    var selectedAccentName by rememberSaveable { mutableStateOf(AccentTarget.INDIAN_ENGLISH.name) }
    var selectedThemeStorage by rememberSaveable { mutableStateOf(themeMode.storageKey) }

    val selectedGoal = LearningGoal.entries.firstOrNull { it.name == selectedGoalName } ?: LearningGoal.JOB
    val selectedCefr = CefrLevel.entries.firstOrNull { it.name == selectedCefrName } ?: CefrLevel.B1
    val selectedExplainLang =
        ExplanationLanguage.entries.firstOrNull { it.name == selectedExplainLangName } ?: ExplanationLanguage.HINGLISH
    val selectedAccent =
        AccentTarget.entries.firstOrNull { it.name == selectedAccentName } ?: AccentTarget.INDIAN_ENGLISH
    val selectedTheme = AppThemeMode.fromStorage(selectedThemeStorage)

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    val stepLabel = when (step) {
        0 -> if (hindiUi) "चरण 1 / 4 · परिचय और सुरक्षा" else "Step 1 of 4 · About You"
        1 -> "Step 2 of 4 · Goal & AI Tutor"
        2 -> "Step 3 of 4 · Theme & Rhythm"
        else -> "Step 4 of 4 · Ready"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (step > 0) {
                        IconButton(onClick = { step = (step - 1).coerceAtLeast(0) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                tint = c.ink
                            )
                        }
                    }
                    StudioBadge(
                        text = stepLabel,
                        backgroundColor = c.accentSoft,
                        contentColor = c.accentInk
                    )
                }
                if (step == 0) {
                    Box(modifier = Modifier.widthIn(min = 136.dp, max = 180.dp)) {
                        StudioSegmentedBar(
                            options = listOf("English", "हिन्दी"),
                            selectedIndex = if (hindiUi) 1 else 0,
                            onSelect = { hindiUi = it == 1 },
                            testTagPrefix = "consent_lang"
                        )
                    }
                }
            }

            StudioProgressBar(
                progress = (step + 1) / 4f,
                fillColor = c.accentFill,
                height = 6.dp,
                label = "Setup step ${step + 1} of 4"
            )

            when (step) {
                0 -> {
                    EditorialReveal {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hindiUi) "आइए शुरू करें" else "Let’s set up\nyour studio",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = c.ink
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (hindiUi) {
                                        "अपना नाम और अवतार चुनें"
                                    } else {
                                        "Pick a nickname, avatar, and privacy terms."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.inkMuted
                                )
                            }
                            HomeHeadphoneLearnerArt(sizeDp = 96.dp)
                        }
                    }

                    StudioCard {
                        Text(
                            text = if (hindiUi) "आपका नाम और अवतार" else "Nickname & Avatar",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.ink
                        )
                        Spacer(Modifier.height(10.dp))
                        StudioTextField(
                            value = nickname,
                            onValueChange = { nickname = it.take(40) },
                            placeholder = if (hindiUi) "आपका नाम लिखें (जैसे आरव)" else "What should your tutor call you?",
                            modifier = Modifier.testTag("onboarding_nickname_input")
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpeakXProfileAvatarCatalog.forEach { avatar ->
                                val chosen = selectedAvatarId == avatar.id
                                Surface(
                                    modifier = Modifier
                                        .clip(SpeakXShape.card)
                                        .clickable { selectedAvatarId = avatar.id },
                                    shape = SpeakXShape.card,
                                    color = if (chosen) c.accentSoft else c.inset,
                                    border = BorderStroke(
                                        width = if (chosen) 1.5.dp else 1.dp,
                                        color = if (chosen) c.accentInk else c.hairline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ProfileAvatarArt(
                                            avatarId = avatar.id,
                                            displayName = nickname.ifBlank { avatar.label },
                                            sizeDp = 34.dp
                                        )
                                        Text(
                                            text = avatar.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (chosen) c.accentInk else c.ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    StudioCard(containerColor = c.accentSoft, borderColor = c.accentInk.copy(alpha = 0.25f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = c.accentInk)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (hindiUi) "आपका डेटा, आपका नियंत्रण" else "Your Data, Your Control",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (hindiUi) {
                                "SpeakX भारत के DPDPA 2023 का सम्मान करता है। वैकल्पिक नियंत्रण डिफ़ॉल्ट बंद हैं।"
                            } else {
                                "SpeakX follows India's DPDPA 2023. Optional toggles start OFF, and you can export or erase all your data anytime."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                    }

                    StudioCard {
                        Text(
                            text = if (hindiUi) "आवश्यक सहमति" else "Required for core service",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        ConsentCheckRow(
                            checked = coreAccepted,
                            onCheckedChange = { coreAccepted = it },
                            title = if (hindiUi) "मुख्य लर्निंग सेवा और AI आवाज़ सूचना" else "Core Account & Gemini AI Notice",
                            subtitle = if (hindiUi) {
                                "प्रोफ़ाइल, CEFR स्तर और प्रोग्रेस सहेजें। SpeakX में Google Gemini AI आवाज़ें उपयोग होती हैं।"
                            } else {
                                "Save my profile, CEFR level, and progress to my private cloud space. I understand SpeakX uses Google Gemini AI."
                            },
                            testTagName = "consent_core_checkbox"
                        )
                        Spacer(Modifier.height(10.dp))
                        ConsentCheckRow(
                            checked = ageConfirmed,
                            onCheckedChange = { ageConfirmed = it },
                            title = if (hindiUi) "आयु पुष्टि (18+ या अभिभावक सहमति)" else "Age Confirmation (18+ or Guardian Consent)",
                            subtitle = if (hindiUi) {
                                "मैं पुष्टि करता/करती हूँ कि मेरी उम्र 18+ है, या मेरे पास अभिभावक की अनुमति है।"
                            } else {
                                "I confirm I am 18 or older, or using SpeakX with parent/guardian permission."
                            },
                            testTagName = "consent_age_checkbox"
                        )
                    }

                    StudioButton(
                        text = if (hindiUi) "आगे बढ़ें · गोल चुनें" else "Next · Choose Your Tutor",
                        onClick = { step = 1 },
                        enabled = nickname.trim().isNotBlank() && coreAccepted && ageConfirmed,
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        testTagName = "consent_continue_button"
                    )
                }

                1 -> {
                    StudioCard {
                        Text("What is your primary goal?", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LearningGoal.entries.forEach { goal ->
                                StudioChip(
                                    label = goal.title,
                                    selected = selectedGoal == goal,
                                    onClick = { selectedGoalName = goal.name }
                                )
                            }
                        }
                    }

                    StudioCard {
                        Text("Explanation Language", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            "Language used to explain grammar, doubts, and vocabulary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExplanationLanguage.entries.forEach { lang ->
                                val chipLabel = if (lang.title == lang.nativeLabel) lang.title else "${lang.title} · ${lang.nativeLabel}"
                                StudioChip(
                                    label = chipLabel,
                                    selected = selectedExplainLang == lang,
                                    onClick = { selectedExplainLangName = lang.name },
                                    testTagName = "onboarding_lang_${lang.name.lowercase()}"
                                )
                            }
                        }
                    }

                    StudioCard {
                        Text("Gemini AI Coach Model", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            "Choose your coaching model (you can switch anytime in Profile).",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeakXAiModelCatalog.forEach { model ->
                                val chosen = selectedAiModelId == model.id
                                StudioCard(
                                    containerColor = if (chosen) c.accentSoft else c.inset,
                                    borderColor = if (chosen) c.accentInk else c.hairline,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { selectedAiModelId = model.id }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(model.label, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                        StudioBadge(
                                            text = model.badge,
                                            backgroundColor = if (chosen) c.accentFill else c.card,
                                            contentColor = if (chosen) c.onAccent else c.inkMuted
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(model.description, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                }
                            }
                        }
                    }

                    StudioCard {
                        Text("Official Gemini HD Voice", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            "Tap play to preview any built-in Gemini Live voice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentTarget.entries.forEach { accent ->
                                StudioChip(
                                    label = accent.title,
                                    selected = selectedAccent == accent,
                                    onClick = { selectedAccentName = accent.name }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeakXVoiceCatalog.forEach { voice ->
                                val isSelected = selectedVoiceId == voice.id
                                val tag = "preview_${voice.id}"
                                val loadingThis = activeAudioTag == tag && isSynthesizingAudio
                                val playingThis = activeAudioTag == tag && isSpeakingAudio

                                StudioCard(
                                    containerColor = if (isSelected) c.accentSoft else c.inset,
                                    borderColor = if (isSelected) c.accentInk else c.hairline,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = {
                                        selectedVoiceId = voice.id
                                        selectedAccentName = voice.accent.name
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${voice.name} · ${voice.roleSubtitle}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                                            Text("${voice.gender} · ${voice.toneTag}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                        }
                                        IconButton(
                                            onClick = { onPreviewVoice(voice.id) },
                                            modifier = Modifier.testTag("preview_voice_${voice.id}")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = c.card,
                                                border = BorderStroke(1.dp, c.controlBorder),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (loadingThis) {
                                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accentInk)
                                                    } else {
                                                        Icon(
                                                            imageVector = if (playingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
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

                    StudioButton(
                        text = "Next · Theme & Rhythm",
                        onClick = { step = 2 },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        icon = Icons.AutoMirrored.Filled.ArrowForward
                    )
                }

                2 -> {
                    StudioCard {
                        Text("Choose Your Appearance", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            "System follows your device setting, or pin Light Parchment or Night Studio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        StudioSegmentedBar(
                            options = AppThemeMode.entries.map { it.label },
                            selectedIndex = AppThemeMode.entries.indexOf(selectedTheme).coerceAtLeast(0),
                            onSelect = { idx ->
                                val next = AppThemeMode.entries[idx]
                                selectedThemeStorage = next.storageKey
                                onThemeChanged(next)
                            },
                            testTagPrefix = "onboarding_theme"
                        )
                    }

                    StudioCard {
                        Text("Starting Level & Daily Goal", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CefrLevel.entries.forEach { lvl ->
                                StudioChip(
                                    label = "${lvl.code} · ${lvl.label}",
                                    selected = selectedCefr == lvl,
                                    onClick = { selectedCefrName = lvl.name }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 15, 25, 45).forEach { mins ->
                                StudioChip(
                                    label = "${mins}m",
                                    selected = selectedMinutes == mins,
                                    onClick = { selectedMinutes = mins },
                                    selectedContainerColor = c.emeraldFill,
                                    selectedContentColor = c.onEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    StudioCard {
                        Text("Optional Privacy Controls (Off by default)", style = MaterialTheme.typography.titleSmall, color = c.inkMuted)
                        Spacer(Modifier.height(12.dp))
                        ConsentSwitchRow(
                            checked = storeTranscripts,
                            onCheckedChange = { storeTranscripts = it },
                            title = "Save Voice Session Transcripts",
                            subtitle = "When on, Gemini Live transcripts stay in your private history.",
                            testTagName = "consent_transcripts_switch"
                        )
                        Spacer(Modifier.height(12.dp))
                        ConsentSwitchRow(
                            checked = analyticsOptIn,
                            onCheckedChange = { analyticsOptIn = it },
                            title = "Anonymous Usage Diagnostics",
                            subtitle = "Pseudonymous event metrics only—never audio or personal details.",
                            testTagName = "consent_analytics_switch"
                        )
                    }

                    StudioButton(
                        text = "Next · Review & Launch",
                        onClick = { step = 3 },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        icon = Icons.AutoMirrored.Filled.ArrowForward
                    )
                }

                else -> {
                    val chosenModel = resolveGeminiAiModel(selectedAiModelId)
                    val chosenVoice = resolveGeminiVoice(selectedVoiceId)
                    val chosenAvatar = resolveProfileAvatar(selectedAvatarId)
                    val cleanNick = nickname.trim().ifBlank { "Learner" }

                    StudioCard(containerColor = c.card, borderColor = c.hairline) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProfileAvatarArt(
                                avatarId = chosenAvatar.id,
                                displayName = cleanNick,
                                sizeDp = 56.dp
                            )
                            Column {
                                Text(cleanNick, style = MaterialTheme.typography.headlineSmall, color = c.ink)
                                Text(
                                    "${selectedGoal.title} · ${selectedCefr.code} · $selectedMinutes min/day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = c.hairline)
                        Spacer(Modifier.height(12.dp))
                        SummaryRow("Explanation Language", selectedExplainLang.title)
                        SummaryRow("AI Coach Model", chosenModel.label)
                        SummaryRow("Gemini Live Voice", "${chosenVoice.name} (${chosenVoice.toneTag})")
                        SummaryRow("Appearance", "${selectedTheme.label} theme")
                    }

                    StudioButton(
                        text = "Start Quick Placement Test",
                        onClick = {
                            onFinishOnboarding(
                                cleanNick, chosenAvatar.id, selectedGoal, selectedCefr, selectedMinutes,
                                selectedExplainLang, selectedVoiceId, chosenModel.id, selectedTheme,
                                selectedAccent, storeTranscripts, analyticsOptIn, ageConfirmed, true
                            )
                        },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        icon = Icons.Default.CheckCircle,
                        testTagName = "onboarding_start_placement_button"
                    )

                    StudioButton(
                        text = "Skip Placement & Open SpeakX",
                        onClick = {
                            onFinishOnboarding(
                                cleanNick, chosenAvatar.id, selectedGoal, selectedCefr, selectedMinutes,
                                selectedExplainLang, selectedVoiceId, chosenModel.id, selectedTheme,
                                selectedAccent, storeTranscripts, analyticsOptIn, ageConfirmed, false
                            )
                        },
                        containerColor = c.card,
                        contentColor = c.ink,
                        borderColor = c.controlBorder,
                        testTagName = "onboarding_skip_placement_button"
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val c = MaterialTheme.speakX
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, color = c.ink)
    }
}

@Composable
private fun ConsentCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    testTagName: String
) {
    val c = MaterialTheme.speakX
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
            colors = CheckboxDefaults.colors(
                checkedColor = c.accentFill,
                checkmarkColor = c.onAccent
            )
        )
        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
    }
}

@Composable
private fun ConsentSwitchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    testTagName: String
) {
    val c = MaterialTheme.speakX
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accentFill
            )
        )
    }
}
