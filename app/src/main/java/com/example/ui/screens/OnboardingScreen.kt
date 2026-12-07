package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccentTarget
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.LearningGoal
import com.example.model.SpeakXVoiceCatalog
import com.example.ui.components.EditorialHeroArtwork
import com.example.ui.components.EditorialReveal
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.theme.AlabasterCanvas
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    activeAudioTag: String?,
    isSynthesizingAudio: Boolean,
    isSpeakingAudio: Boolean,
    onPreviewVoice: (String) -> Unit,
    onFinishOnboarding: (
        goal: LearningGoal,
        cefrLevel: CefrLevel,
        dailyMinutes: Int,
        explanationLanguage: ExplanationLanguage,
        voiceId: String,
        accentTarget: AccentTarget,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        launchPlacement: Boolean
    ) -> Unit
) {
    // Onboarding is a multi-step form that can take several minutes. Every answer here used to
    // live in plain `remember`, so a rotation, a font-size change, or a dark-mode switch reset
    // the learner to step 0 with all seven choices wiped — the worst possible place to lose
    // state. `rememberSaveable` persists through both config changes and process death.
    // Enum choices are stored by name because the saveable bundle accepts primitives only.
    var step by rememberSaveable { mutableIntStateOf(0) }
    var hindiUi by rememberSaveable { mutableStateOf(false) }

    // Consent flags must also survive, otherwise a rotation could silently revert a toggle the
    // learner just made (a compliance problem, not just a UX one).
    var coreAccepted by rememberSaveable { mutableStateOf(false) }
    var ageConfirmed by rememberSaveable { mutableStateOf(false) }
    var storeTranscripts by rememberSaveable { mutableStateOf(false) }
    var analyticsOptIn by rememberSaveable { mutableStateOf(false) }

    var selectedGoalName by rememberSaveable { mutableStateOf(LearningGoal.JOB.name) }
    var selectedCefrName by rememberSaveable { mutableStateOf(CefrLevel.B1.name) }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(15) }
    var selectedExplainLangName by rememberSaveable { mutableStateOf(ExplanationLanguage.HINGLISH.name) }
    var selectedVoiceId by rememberSaveable { mutableStateOf("Kore") }
    var selectedAccentName by rememberSaveable { mutableStateOf(AccentTarget.INDIAN_ENGLISH.name) }

    // Restore enums defensively: an unknown name (e.g. an enum removed in a later build while
    // the saved bundle survives) falls back to the default rather than crashing.
    val selectedGoal = LearningGoal.entries.firstOrNull { it.name == selectedGoalName } ?: LearningGoal.JOB
    val selectedCefr = CefrLevel.entries.firstOrNull { it.name == selectedCefrName } ?: CefrLevel.B1
    val selectedExplainLang =
        ExplanationLanguage.entries.firstOrNull { it.name == selectedExplainLangName } ?: ExplanationLanguage.HINGLISH
    val selectedAccent =
        AccentTarget.entries.firstOrNull { it.name == selectedAccentName } ?: AccentTarget.INDIAN_ENGLISH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlabasterCanvas)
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
                StudioBadge(
                    text = if (step == 0) "STEP 1 OF 2 · PRIVACY" else "STEP 2 OF 2 · PERSONALIZE",
                    backgroundColor = IndigoSoft,
                    contentColor = RoyalIndigo
                )
                // A frozen 154.dp box clipped the Hindi label once the user raised the system
                // font scale (WCAG 1.4.4 / Android "Large text"). Weighting it lets the segment
                // borrow whatever width the badge leaves instead of overflowing it.
                Box(modifier = Modifier.weight(1f)) {
                    StudioSegmentedBar(
                        options = listOf("English", "हिन्दी"),
                        selectedIndex = if (hindiUi) 1 else 0,
                        onSelect = { hindiUi = it == 1 },
                        testTagPrefix = "consent_lang"
                    )
                }
            }

            StudioProgressBar(
                progress = if (step == 0) 0.5f else 1f,
                fillColor = RoyalIndigo,
                height = 6.dp,
                label = "Setup step ${step + 1} of 2"
            )

            EditorialReveal(delayMillis = 40) {
                EditorialHeroArtwork(
                    drawableRes = if (step == 0) R.drawable.img_auth_hero else R.drawable.img_learn_banner,
                    contentDescription = null,
                    aspectRatio = 2.15f,
                    cornerRadius = 16.dp
                )
            }

            if (step == 0) {
                StudioCard(containerColor = IndigoSoft, borderColor = RoyalIndigo.copy(alpha = 0.2f), elevation = 0.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = RoyalIndigo)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (hindiUi) "आपका डेटा, आपका नियंत्रण" else "Your Data, Your Control",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CharcoalInk
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (hindiUi) {
                            "SpeakX भारत के DPDPA 2023 का सम्मान करता है। वैकल्पिक अनुमतियाँ डिफ़ॉल्ट रूप से बंद हैं और आप कभी भी अपना डेटा एक्सपोर्ट या डिलीट कर सकते हैं।"
                        } else {
                            "SpeakX respects India's DPDPA 2023. Optional toggles start OFF by default, voices are powered by Google Gemini AI, and you can export or erase all your data anytime."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalInk
                    )
                }

                StudioCard {
                    Text(
                        text = if (hindiUi) "आवश्यक सहमति" else "REQUIRED FOR CORE SERVICE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Spacer(Modifier.height(10.dp))
                    ConsentCheckRow(
                        checked = coreAccepted,
                        onCheckedChange = { coreAccepted = it },
                        title = if (hindiUi) "मुख्य लर्निंग सेवा और AI आवाज़ सूचना" else "Core Account, Lessons & Gemini Voice Notice",
                        subtitle = if (hindiUi) {
                            "मेरे Google अकाउंट से प्रोफ़ाइल, CEFR स्तर और प्रोग्रेस सहेजें। मुझे पता है कि SpeakX में Google Gemini AI आवाज़ें उपयोग होती हैं।"
                        } else {
                            "Save my profile, CEFR level, and progress to my private cloud space. I understand SpeakX uses Google Gemini AI voices."
                        },
                        testTagName = "consent_core_checkbox"
                    )
                    Spacer(Modifier.height(10.dp))
                    ConsentCheckRow(
                        checked = ageConfirmed,
                        onCheckedChange = { ageConfirmed = it },
                        title = if (hindiUi) "आयु पुष्टि (18+ या अभिभावक सहमति)" else "Age Confirmation (18+ or Parental Consent)",
                        subtitle = if (hindiUi) {
                            "मैं पुष्टि करता/करती हूँ कि मेरी उम्र 18 वर्ष या अधिक है, या मेरे पास अभिभावक की अनुमति है।"
                        } else {
                            "I confirm I am 18 or older, or using SpeakX with verifiable parent/guardian consent."
                        },
                        testTagName = "consent_age_checkbox"
                    )
                }

                StudioCard {
                    Text(
                        text = if (hindiUi) "वैकल्पिक नियंत्रण (डिफ़ॉल्ट बंद)" else "OPTIONAL CONTROLS (OFF BY DEFAULT)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Spacer(Modifier.height(12.dp))
                    ConsentSwitchRow(
                        checked = storeTranscripts,
                        onCheckedChange = { storeTranscripts = it },
                        title = if (hindiUi) "बातचीत के ट्रांसक्रिप्ट सहेजें" else "Save Voice Session Transcripts",
                        subtitle = if (hindiUi) {
                            "चालू करने पर आप पुराने वॉइस सेशन की लिखित बातचीत बाद में रिव्यू कर सकते हैं।"
                        } else {
                            "When ON, your Gemini Live transcripts are stored in your private history."
                        },
                        testTagName = "consent_transcripts_switch"
                    )
                    Spacer(Modifier.height(12.dp))
                    ConsentSwitchRow(
                        checked = analyticsOptIn,
                        onCheckedChange = { analyticsOptIn = it },
                        title = if (hindiUi) "प्रोडक्ट सुधार के लिए अनाम उपयोग डेटा" else "Anonymous Usage Diagnostics",
                        subtitle = if (hindiUi) {
                            "केवल अनाम इवेंट्स (कोई नाम, ईमेल या ऑडियो नहीं) बेहतर कोचिंग के लिए।"
                        } else {
                            "Pseudonymous event metrics only—never raw audio or personal identifiers."
                        },
                        testTagName = "consent_analytics_switch"
                    )
                }

                StudioButton(
                    text = if (hindiUi) "आगे बढ़ें · पर्सनलाइज़ करें" else "Accept & Personalize Coach",
                    onClick = { step = 1 },
                    enabled = coreAccepted && ageConfirmed,
                    containerColor = RoyalIndigo,
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    testTagName = "consent_continue_button"
                )
            } else {
                StudioCard {
                    Text("What is your primary goal?", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LearningGoal.entries.forEach { goal ->
                            StudioChip(
                                label = goal.title,
                                selected = selectedGoal == goal,
                                onClick = { selectedGoalName = goal.name },
                                selectedContainerColor = RoyalIndigo
                            )
                        }
                    }
                }

                StudioCard {
                    Text("Explanation Language", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Text(
                        "Choose the language SpeakX uses to explain grammar, doubts, and word meanings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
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
                                selectedContainerColor = RoyalIndigo,
                                testTagName = "onboarding_lang_${lang.name.lowercase()}"
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Estimated Level & Daily Goal", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CefrLevel.entries.forEach { lvl ->
                            StudioChip(
                                label = "${lvl.code} · ${lvl.label}",
                                selected = selectedCefr == lvl,
                                onClick = { selectedCefrName = lvl.name },
                                selectedContainerColor = CharcoalInk
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 25, 45).forEach { mins ->
                            StudioChip(
                                label = "${mins}m",
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                selectedContainerColor = EmeraldMastery,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                StudioCard {
                    Text("Choose Your Built-in Gemini HD Voice", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Text(
                        "Authentic Google Gemini Live voices—tap play to hear a real preview.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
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
                                onClick = { selectedAccentName = accent.name },
                                selectedContainerColor = RoyalIndigo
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
                                containerColor = if (isSelected) IndigoSoft else SoftStoneSurface.copy(alpha = 0.55f),
                                borderColor = if (isSelected) RoyalIndigo else HairlineBorder,
                                cornerRadius = 14.dp,
                                elevation = 0.dp,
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
                                        Text("${voice.name} · ${voice.roleSubtitle}", style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                                        Text("${voice.gender} · ${voice.toneTag} · ${voice.styleNote}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                    Surface(shape = CircleShape, color = StudioWhite, modifier = Modifier.size(40.dp)) {
                                        IconButton(
                                            onClick = { onPreviewVoice(voice.id) },
                                            modifier = Modifier.testTag("preview_voice_${voice.id}")
                                        ) {
                                            if (loadingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RoyalIndigo)
                                            } else {
                                                Icon(
                                                    imageVector = if (playingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = "Preview ${voice.name}",
                                                    tint = RoyalIndigo,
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

                StudioButton(
                    text = "Start Quick Placement Test (Recommended)",
                    onClick = {
                        onFinishOnboarding(
                            selectedGoal, selectedCefr, selectedMinutes, selectedExplainLang,
                            selectedVoiceId, selectedAccent, storeTranscripts, analyticsOptIn, ageConfirmed, true
                        )
                    },
                    containerColor = RoyalIndigo,
                    icon = Icons.Default.CheckCircle,
                    testTagName = "onboarding_start_placement_button"
                )

                StudioButton(
                    text = "Skip Placement & Open Daily Hub",
                    onClick = {
                        onFinishOnboarding(
                            selectedGoal, selectedCefr, selectedMinutes, selectedExplainLang,
                            selectedVoiceId, selectedAccent, storeTranscripts, analyticsOptIn, ageConfirmed, false
                        )
                    },
                    containerColor = StudioWhite,
                    contentColor = CharcoalInk,
                    borderColor = HairlineBorder,
                    testTagName = "onboarding_skip_placement_button"
                )
            }
            Spacer(Modifier.height(16.dp))
        }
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
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
            colors = CheckboxDefaults.colors(checkedColor = RoyalIndigo, checkmarkColor = StudioWhite)
        )
        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
            colors = SwitchDefaults.colors(checkedThumbColor = StudioWhite, checkedTrackColor = RoyalIndigo)
        )
    }
}
