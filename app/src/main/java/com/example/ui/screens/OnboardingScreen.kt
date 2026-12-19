package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentTarget
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.LearningGoal
import com.example.model.SpeakXAiModelCatalog
import com.example.model.TutorRoster
import com.example.model.UserGender
import com.example.model.avatarsForGender
import com.example.model.defaultAvatarIdForGender
import com.example.ui.components.EditorialReveal
import com.example.ui.components.GeminiVoicePortraitCardArt
import com.example.ui.components.GoalDreamSketchArt
import com.example.ui.components.LanguageThoughtSketchArt
import com.example.ui.components.OnboardingReaderBotanicalArt
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX

/**
 * 4-Step Editorial Onboarding Flow matching Showcase Screens 02, 03, 04, and Tutor/Theme Finish.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    defaultNickname: String = "",
    defaultAvatarId: String = "avatar_neutral_1",
    defaultGender: String = UserGender.PREFER_NOT_TO_SAY.storageKey,
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    onThemeChanged: (AppThemeMode) -> Unit = {},
    activeAudioTag: String?,
    isSynthesizingAudio: Boolean,
    isSpeakingAudio: Boolean,
    onPreviewVoice: (String) -> Unit,
    onSignOut: () -> Unit = {},
    onFinishOnboarding: (
        nickname: String,
        avatarId: String,
        gender: String,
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
    var selectedGenderKey by rememberSaveable { mutableStateOf(defaultGender) }

    var coreAccepted by rememberSaveable { mutableStateOf(true) }
    var ageConfirmed by rememberSaveable { mutableStateOf(true) }
    var storeTranscripts by rememberSaveable { mutableStateOf(false) }
    var analyticsOptIn by rememberSaveable { mutableStateOf(false) }

    var selectedGoalName by rememberSaveable { mutableStateOf(LearningGoal.JOB.name) }
    var selectedCefrName by rememberSaveable { mutableStateOf(CefrLevel.B1.name) }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(15) }
    var selectedExplainLangName by rememberSaveable { mutableStateOf(ExplanationLanguage.HINGLISH.name) }
    var selectedVoiceId by rememberSaveable { mutableStateOf("kore") }
    var selectedAiModelId by rememberSaveable { mutableStateOf(SpeakXAiModelCatalog.first().id) }
    var selectedThemeStorage by rememberSaveable { mutableStateOf(themeMode.storageKey) }
    var showMoreLanguages by rememberSaveable { mutableStateOf(false) }

    val selectedGoal = LearningGoal.safeValueOf(selectedGoalName)
    val selectedCefr = CefrLevel.safeValueOf(selectedCefrName)
    val selectedExplainLang = ExplanationLanguage.safeValueOf(selectedExplainLangName)
    val selectedTheme = AppThemeMode.fromStorage(selectedThemeStorage)

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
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
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Minimal Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(onClick = { step = (step - 1).coerceAtLeast(0) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous step",
                            tint = c.ink
                        )
                    }
                } else {
                    Icon(
                        imageVector = SpeakXIcons.Sparkles,
                        contentDescription = null,
                        tint = c.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("onboarding_sign_out_button")
                    ) {
                        Text(
                            text = if (hindiUi) "साइन आउट" else "Sign out",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.inkMuted
                        )
                    }
                    StudioChip(
                        label = if (hindiUi) "English UI" else "हिन्दी सहायता",
                        selected = hindiUi,
                        onClick = { hindiUi = !hindiUi },
                        testTagName = "onboarding_hindi_toggle"
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            val reducedMotion = prefersReducedMotion()
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                    } else {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * (it / 16) })
                            .togetherWith(
                                fadeOut(tween(180)) +
                                    slideOutHorizontally(tween(180)) { -dir * (it / 20) }
                            )
                    }
                },
                label = "onboardingStepTransition"
            ) { currentStep ->
            Column(modifier = Modifier.fillMaxWidth()) {
            when (currentStep) {
                // SCREEN 02: Welcome + Botanical Reader Art + Name & Safety Confirmation
                0 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            OnboardingReaderBotanicalArt(sizeDp = 248.dp)
                        }

                        EditorialReveal {
                            Text(
                                text = buildAnnotatedString {
                                    append("Your\n")
                                    withStyle(
                                        SpanStyle(
                                            fontFamily = NewsreaderFontFamily,
                                            fontStyle = FontStyle.Italic
                                        )
                                    ) {
                                        append(if (hindiUi) "लर्निंग साथी।" else "learning partner.")
                                    }
                                },
                                fontFamily = InstrumentSerifFontFamily,
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                color = c.ink
                            )
                        }

                        StudioTextField(
                            value = nickname,
                            onValueChange = { nickname = it.take(40) },
                            placeholder = if (hindiUi) "आपका नाम (जैसे आरव)" else "Your nickname (optional)",
                            singleLine = true,
                            modifier = Modifier.testTag("onboarding_nickname_input")
                        )

                        // Gender preference + bespoke editorial avatar picker
                        val chosenGender = UserGender.fromStorage(selectedGenderKey)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (hindiUi) "अपना अवतार चुनें" else "Choose your avatar",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.inkMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UserGender.entries.forEach { gender ->
                                    StudioChip(
                                        label = gender.label,
                                        selected = chosenGender == gender,
                                        onClick = {
                                            selectedGenderKey = gender.storageKey
                                            val matching = avatarsForGender(gender)
                                            val currentMatches = matching.firstOrNull { it.id == selectedAvatarId }?.gender == gender
                                            if (!currentMatches && gender != UserGender.PREFER_NOT_TO_SAY) {
                                                selectedAvatarId = defaultAvatarIdForGender(gender)
                                            }
                                        },
                                        testTagName = "onboarding_gender_${gender.storageKey}"
                                    )
                                }
                            }
                            val avatarList = avatarsForGender(chosenGender)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                avatarList.chunked(3).forEach { rowAvatars ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowAvatars.forEach { avatar ->
                                            val isChosen = selectedAvatarId == avatar.id
                                            val avBg by animateColorAsState(
                                                targetValue = if (isChosen) c.accentSoft else c.card,
                                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                                label = "avBg"
                                            )
                                            val avBorder by animateColorAsState(
                                                targetValue = if (isChosen) c.accentInk else c.hairline,
                                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                                label = "avBorder"
                                            )
                                            val avScale by animateFloatAsState(
                                                targetValue = if (isChosen) 1f else 0.96f,
                                                animationSpec = if (reducedMotion) snap() else spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "avScale"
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
                                                    .clickable { selectedAvatarId = avatar.id }
                                                    .testTag("onboarding_avatar_${avatar.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    ProfileAvatarArt(
                                                        avatarId = avatar.id,
                                                        displayName = nickname,
                                                        sizeDp = 52.dp
                                                    )
                                                    Text(
                                                        text = avatar.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(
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

                        StudioCard(
                            containerColor = c.card,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { coreAccepted = !coreAccepted },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = coreAccepted,
                                    onCheckedChange = { coreAccepted = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = c.primaryActionBg,
                                        checkmarkColor = c.primaryActionFg
                                    ),
                                    modifier = Modifier.testTag("onboarding_consent_checkbox")
                                )
                                Text(
                                    text = if (hindiUi) {
                                        "मैं SpeakX की सुरक्षा व प्राइवेसी शर्तों से सहमत हूँ।"
                                    } else {
                                        "I consent to SpeakX storing my learning progress privately."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.ink
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { ageConfirmed = !ageConfirmed },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = ageConfirmed,
                                    onCheckedChange = { ageConfirmed = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = c.primaryActionBg,
                                        checkmarkColor = c.primaryActionFg
                                    ),
                                    modifier = Modifier.testTag("onboarding_age_checkbox")
                                )
                                Text(
                                    text = if (hindiUi) {
                                        "मैं 13+ वर्ष का हूँ (या अभिभावक की अनुमति है)।"
                                    } else {
                                        "I am 13+ years old (or using with parent supervision)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Bottom 3-dot indicator + dark circular Arrow Forward CTA (Screen 02)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OnboardingDots(activeIndex = 0)
                        Surface(
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("onboarding_next_step_0")
                                .clip(CircleShape)
                                .clickable(
                                    enabled = coreAccepted && ageConfirmed,
                                    role = Role.Button,
                                    onClickLabel = "Next step",
                                    onClick = { step = 1 }
                                ),
                            shape = CircleShape,
                            color = if (coreAccepted && ageConfirmed) c.primaryActionBg else c.inset
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next step",
                                    tint = if (coreAccepted && ageConfirmed) c.primaryActionFg else c.inkMuted
                                )
                            }
                        }
                    }
                }

                // SCREEN 03: Language Selection ("Choose your language")
                1 -> {
                    val primaryLanguages = listOf(
                        ExplanationLanguage.HINDI,
                        ExplanationLanguage.HINGLISH,
                        ExplanationLanguage.ENGLISH
                    )
                    val extraLanguages = ExplanationLanguage.entries.filterNot { it in primaryLanguages }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        EditorialReveal(delayMillis = 0) {
                            Text(
                                text = if (hindiUi) "अपनी भाषा चुनें" else "Choose your\nlanguage",
                                style = MaterialTheme.typography.headlineLarge.forText(
                                    if (hindiUi) "अपनी भाषा चुनें" else "Choose your language"
                                ),
                                color = c.ink,
                                textAlign = TextAlign.Center
                            )
                        }

                        EditorialReveal(delayMillis = 70) {
                            LanguageThoughtSketchArt(sizeDp = 152.dp)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            primaryLanguages.forEach { lang ->
                                val isSelected = selectedExplainLang == lang
                                val langBg by animateColorAsState(if (isSelected) c.accentSoft else c.card, label = "langBg")
                                val langBorder by animateColorAsState(if (isSelected) c.accentInk else c.hairline, label = "langBorder")
                                val langScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0.99f,
                                    animationSpec = if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "langScale"
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { scaleX = langScale; scaleY = langScale }
                                        .clip(SpeakXShape.card)
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = isSelected
                                        }
                                        .clickable(role = Role.RadioButton) {
                                            selectedExplainLangName = lang.name
                                        }
                                        .testTag("onboarding_lang_${lang.name.lowercase()}"),
                                    shape = SpeakXShape.card,
                                    color = langBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = langBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 15.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(20.dp),
                                            shape = CircleShape,
                                            color = if (isSelected) c.ink else c.card,
                                            border = BorderStroke(1.5.dp, if (isSelected) c.ink else c.controlBorder)
                                        ) {
                                            if (isSelected) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Surface(
                                                        modifier = Modifier.size(7.dp),
                                                        shape = CircleShape,
                                                        color = c.card
                                                    ) {}
                                                }
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = lang.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.ink
                                            )
                                            if (lang.nativeLabel != lang.title) {
                                                Text(
                                                    text = lang.nativeLabel,
                                                    style = MaterialTheme.typography.bodySmall.forText(lang.nativeLabel),
                                                    color = c.inkMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(SpeakXShape.chip)
                                    .clickable { showMoreLanguages = !showMoreLanguages }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "More Indian languages",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.inkMuted
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (showMoreLanguages) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle more languages",
                                    tint = c.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (showMoreLanguages) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    extraLanguages.forEach { lang ->
                                        val isSelected = selectedExplainLang == lang
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(SpeakXShape.chip)
                                                .clickable { selectedExplainLangName = lang.name },
                                            shape = SpeakXShape.chip,
                                            color = if (isSelected) c.accentSoft else c.card,
                                            border = BorderStroke(1.dp, if (isSelected) c.accentInk else c.hairline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(lang.title, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                                                Text(lang.nativeLabel, style = MaterialTheme.typography.bodySmall.forText(lang.nativeLabel), color = c.inkMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    StudioButton(
                        text = "Continue",
                        onClick = { step = 2 },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        testTagName = "onboarding_next_step_1"
                    )
                }

                // SCREEN 04: Learning Goals ("What's your goal?")
                2 -> {
                    val boardGoals = listOf(
                        Triple(LearningGoal.JOB, "Job & Career", Icons.Default.WorkOutline),
                        Triple(LearningGoal.TRAVEL, "Travel", Icons.Default.Flight),
                        Triple(LearningGoal.SCHOOL, "Study Abroad", Icons.Default.School),
                        Triple(LearningGoal.DAILY_LIFE, "Confidence", Icons.Default.Person),
                        Triple(LearningGoal.INTERVIEW, "Others", Icons.Default.SelfImprovement)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EditorialReveal(delayMillis = 0) {
                            Text(
                                text = if (hindiUi) "आपका लक्ष्य क्या है?" else "What's your\ngoal?",
                                style = MaterialTheme.typography.headlineLarge.forText(
                                    if (hindiUi) "आपका लक्ष्य क्या है?" else "What's your goal?"
                                ),
                                color = c.ink,
                                textAlign = TextAlign.Center
                            )
                        }

                        EditorialReveal(delayMillis = 70) {
                            GoalDreamSketchArt(sizeDp = 148.dp)
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            boardGoals.forEach { (goal, label, icon) ->
                                val chosen = selectedGoal == goal
                                val goalBg by animateColorAsState(if (chosen) c.accentSoft else c.card, label = "goalBg")
                                val goalBorder by animateColorAsState(if (chosen) c.accentInk else c.hairline, label = "goalBorder")
                                val goalScale by animateFloatAsState(
                                    targetValue = if (chosen) 1f else 0.99f,
                                    animationSpec = if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "goalScale"
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { scaleX = goalScale; scaleY = goalScale }
                                        .clip(SpeakXShape.card)
                                        .minimumInteractiveComponentSize()
                                        .clickable { selectedGoalName = goal.name }
                                        .testTag("onboarding_goal_${goal.name.lowercase()}"),
                                    shape = SpeakXShape.card,
                                    color = goalBg,
                                    border = BorderStroke(
                                        width = if (chosen) 1.5.dp else 1.dp,
                                        color = goalBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (chosen) c.accentInk else c.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                                            color = c.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    StudioButton(
                        text = "Continue",
                        onClick = { step = 3 },
                        containerColor = c.primaryActionBg,
                        contentColor = c.primaryActionFg,
                        cornerRadius = 999.dp,
                        testTagName = "onboarding_next_step_2"
                    )
                }

                // Step 3: SpeakX AI Tutor Grid (Screen 08) + Theme & Rhythm Launch
                else -> {
                    val featuredVoices = TutorRoster.tutors

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        EditorialReveal(delayMillis = 0) {
                            Text(
                                text = "Choose your\nAI Tutor",
                                style = MaterialTheme.typography.headlineLarge,
                                color = c.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 2x2 Gemini Voice Portrait Grid
                        EditorialReveal(delayMillis = 70) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                featuredVoices.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { voice ->
                                            val isSelected = selectedVoiceId == voice.id
                                            val previewTag = "preview_${voice.id}"
                                            val isPlaying = activeAudioTag == previewTag && isSpeakingAudio
                                            val isLoading = activeAudioTag == previewTag && isSynthesizingAudio

                                            val tutorBg by animateColorAsState(
                                                targetValue = if (isSelected) c.accentSoft else c.card,
                                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                                label = "tutorBg"
                                            )
                                            val tutorBorder by animateColorAsState(
                                                targetValue = if (isSelected) c.accentInk else c.hairline,
                                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                                label = "tutorBorder"
                                            )
                                            val tutorScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1f else 0.975f,
                                                animationSpec = if (reducedMotion) snap() else spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "tutorScale"
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .graphicsLayer {
                                                        scaleX = tutorScale
                                                        scaleY = tutorScale
                                                    }
                                                    .clip(SpeakXShape.card)
                                                    .clickable { selectedVoiceId = voice.id }
                                                    .testTag("onboarding_voice_${voice.id}"),
                                                shape = SpeakXShape.card,
                                                color = tutorBg,
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = tutorBorder
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.BottomEnd) {
                                                        GeminiVoicePortraitCardArt(
                                                            voiceId = voice.id,
                                                            isFemale = voice.gender.equals("Female", ignoreCase = true),
                                                            sizeDp = 78.dp
                                                        )
                                                        Surface(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .size(30.dp)
                                                                .clip(CircleShape)
                                                                .clickable { onPreviewVoice(voice.id) },
                                                            shape = CircleShape,
                                                            color = c.card,
                                                            border = BorderStroke(1.dp, c.controlBorder)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                if (isLoading) {
                                                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = c.accentInk)
                                                                } else {
                                                                    Icon(
                                                                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                                        contentDescription = "Preview ${voice.name}",
                                                                        tint = c.accentInk,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Text(voice.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                                    Text("${voice.gender} · ${voice.toneTag}", style = MaterialTheme.typography.labelSmall, color = if (isSelected) c.accentInk else c.inkMuted)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Theme Preference (System by default)
                        Text("Theme Preference", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        StudioSegmentedBar(
                            options = AppThemeMode.entries.map { it.label },
                            selectedIndex = AppThemeMode.entries.indexOf(selectedTheme).coerceAtLeast(0),
                            onSelect = { idx ->
                                val mode = AppThemeMode.entries[idx]
                                selectedThemeStorage = mode.storageKey
                                onThemeChanged(mode)
                            },
                            testTagPrefix = "onboarding_theme"
                        )

                        // Daily Rhythm
                        Text("Daily Goal", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 25).forEach { mins ->
                                StudioChip(
                                    label = "$mins min",
                                    selected = selectedMinutes == mins,
                                    onClick = { selectedMinutes = mins },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val finalNick = nickname.trim().ifBlank { "Learner" }
                        StudioButton(
                            text = "Start Learning",
                            onClick = {
                                onFinishOnboarding(
                                    finalNick,
                                    selectedAvatarId,
                                    selectedGenderKey,
                                    selectedGoal,
                                    selectedCefr,
                                    selectedMinutes,
                                    selectedExplainLang,
                                    selectedVoiceId,
                                    selectedAiModelId,
                                    selectedTheme,
                                    AccentTarget.INDIAN_ENGLISH,
                                    storeTranscripts,
                                    analyticsOptIn,
                                    ageConfirmed,
                                    false
                                )
                            },
                            containerColor = c.primaryActionBg,
                            contentColor = c.primaryActionFg,
                            cornerRadius = 999.dp,
                            testTagName = "onboarding_finish_button"
                        )
                        StudioButton(
                            text = "Take 2-min Placement Test",
                            onClick = {
                                onFinishOnboarding(
                                    finalNick,
                                    selectedAvatarId,
                                    selectedGenderKey,
                                    selectedGoal,
                                    selectedCefr,
                                    selectedMinutes,
                                    selectedExplainLang,
                                    selectedVoiceId,
                                    selectedAiModelId,
                                    selectedTheme,
                                    AccentTarget.INDIAN_ENGLISH,
                                    storeTranscripts,
                                    analyticsOptIn,
                                    ageConfirmed,
                                    true
                                )
                            },
                            containerColor = c.card,
                            contentColor = c.ink,
                            borderColor = c.controlBorder,
                            cornerRadius = 999.dp,
                            testTagName = "onboarding_placement_button"
                        )
                    }
                }
            }
            }
            }
        }
    }
}

@Composable
private fun OnboardingDots(activeIndex: Int) {
    val c = MaterialTheme.speakX
    val reduced = prefersReducedMotion()
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 3) {
            val active = i == activeIndex
            val dotWidth by animateDpAsState(
                targetValue = if (active) 24.dp else 6.dp,
                animationSpec = if (reduced) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "onboardingDotW_$i"
            )
            val dotColor by animateColorAsState(
                targetValue = if (active) c.primaryActionBg else c.controlBorder.copy(alpha = 0.45f),
                animationSpec = tween(durationMillis = if (reduced) 0 else 220),
                label = "onboardingDotC_$i"
            )
            Surface(
                modifier = Modifier
                    .height(6.dp)
                    .width(dotWidth),
                shape = CircleShape,
                color = dotColor
            ) {}
        }
    }
}
