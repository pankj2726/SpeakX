package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChapterLesson
import com.example.model.ExplanationLanguage
import com.example.model.LessonComparison
import com.example.model.SuperFluencyStep
import com.example.model.UserProfile
import com.example.model.jumbleSentence
import com.example.model.translationPromptCue
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialCelebrationBurst
import com.example.ui.components.GrammarBottomReaderArt
import com.example.ui.components.LessonHeadphonePortraitArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioTextField
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.ChapterLessonUiState
import com.example.viewmodel.SpeakXViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChapterLessonStudioView(
    profile: UserProfile,
    lesson: ChapterLesson,
    state: ChapterLessonUiState,
    viewModel: SpeakXViewModel
) {
    var showOverview by rememberSaveable(lesson.id) { mutableStateOf(true) }

    BackHandler {
        viewModel.voiceController.stopSpeaking()
        viewModel.voiceController.stopListening()
        when {
            showOverview -> viewModel.closeChapterLesson()
            state.currentStep.stepNumber > 1 && state.currentStep != SuperFluencyStep.LOCK_IN_SRS -> {
                val prev = SuperFluencyStep.entries[state.currentStep.ordinal - 1]
                viewModel.goToSuperFluencyStep(prev)
            }
            else -> showOverview = true
        }
    }

    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val effectiveLang = state.explanationOverride ?: profile.explanationLangEnum()
    val conceptText = when (effectiveLang) {
        ExplanationLanguage.ENGLISH -> lesson.conceptEnglish
        ExplanationLanguage.HINDI -> lesson.conceptHindi
        else -> lesson.conceptHinglish
    }

    val reducedMotion = prefersReducedMotion()

    AnimatedContent(
        targetState = showOverview,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
            } else {
                val forward = !targetState
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                        if (forward) w / 10 else -w / 10
                    }).togetherWith(
                    fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                        slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { w ->
                            if (forward) -w / 12 else w / 12
                        }
                )
            }
        },
        label = "lessonOverviewTransition"
    ) { isOverview ->
    // Screen 07: Lesson Overview ("Start Lesson" + Headphone Portrait + Play Overview Audio)
    if (isOverview) {
        val overviewAudioTag = "lesson_overview_${lesson.id}"
        val isOverviewPlaying = activeAudioTag == overviewAudioTag && (isSpeaking || isSynthesizing)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.canvas)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.closeChapterLesson() },
                    modifier = Modifier.testTag("lesson_back_button")
                ) {
                    Icon(SpeakXIcons.ArrowBack, contentDescription = "Back to courses", tint = c.ink)
                }
                Text(
                    text = "${lesson.register.shortLabel} · ${lesson.estimatedMinutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.inkMuted
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LessonHeadphonePortraitArt(sizeDp = 196.dp)

                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = conceptText,
                    style = MaterialTheme.typography.bodyMedium.forText(conceptText),
                    color = c.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(Modifier.height(4.dp))

                // Centered circular Play button matching Screen 07
                Surface(
                    shape = CircleShape,
                    color = c.primaryActionBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (isOverviewPlaying) "Stop lesson audio" else "Play lesson overview audio"
                        ) {
                            if (isOverviewPlaying) {
                                viewModel.voiceController.stopSpeaking()
                            } else {
                                viewModel.speakWithProfile("${lesson.title}. $conceptText", audioTag = overviewAudioTag)
                            }
                        }
                        .testTag("lesson_overview_play")
                        .semantics { contentDescription = if (isOverviewPlaying) "Stop audio" else "Play lesson overview" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isOverviewPlaying) SpeakXIcons.Stop else SpeakXIcons.Play,
                            contentDescription = null,
                            tint = c.primaryActionFg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Minimal audio scrub line matching Screen 07
                StudioProgressBar(
                    progress = if (isOverviewPlaying) 0.52f else 0.12f,
                    fillColor = c.ink,
                    trackColor = c.hairline,
                    height = 3.dp,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            StudioButton(
                text = "Start Lesson",
                onClick = {
                    viewModel.voiceController.stopSpeaking()
                    showOverview = false
                },
                containerColor = c.primaryActionBg,
                contentColor = c.primaryActionFg,
                cornerRadius = 999.dp,
                testTagName = "lesson_start_cta"
            )
        }
    } else {

    var translationAttempt by remember(lesson.id) { mutableStateOf("") }
    var practiceAnswer by remember(lesson.id) { mutableStateOf("") }

    // Jumble word tiles derived cleanly from lesson's primary natural English target
    val targetJumbleSentence = remember(lesson.id) { lesson.jumbleSentence() }
    val targetTokens = remember(lesson.id) {
        targetJumbleSentence.split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val shuffledBank = remember(lesson.id) {
        val indexed = targetTokens.mapIndexed { idx, w -> idx to w }
        if (indexed.size <= 2) indexed.reversed() else indexed.shuffled(kotlin.random.Random(lesson.id.hashCode()))
    }
    val chosenTileIds = remember(lesson.id) { mutableStateListOf<Int>() }
    var jumbleErrorMsg by remember(lesson.id) { mutableStateOf<String?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                if (state.currentStep == SuperFluencyStep.GUIDED_TRANSLATION) {
                    translationAttempt = if (translationAttempt.isBlank()) heard else "$translationAttempt $heard"
                } else {
                    practiceAnswer = if (practiceAnswer.isBlank()) heard else "$practiceAnswer $heard"
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Lesson Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.closeChapterLesson() },
                    modifier = Modifier.testTag("lesson_back_button")
                ) {
                    Icon(SpeakXIcons.ArrowBack, contentDescription = "Back to Chapters", tint = c.ink)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text(
                        "Step ${state.currentStep.stepNumber} · ${state.currentStep.shortTitle} · +${lesson.xpReward} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted
                    )
                }
            }
        }

        // 5-Step SuperFluency Hairline Progress Stepper (48dp touch area wrapping the thin indicator)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SuperFluencyStep.entries.forEach { step ->
                        val activeOrDone = step.ordinal <= state.currentStep.ordinal
                        val current = step == state.currentStep
                        val segmentColor by animateColorAsState(
                            targetValue = when {
                                current -> c.ink
                                activeOrDone -> c.emeraldFill
                                else -> c.hairline
                            },
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            label = "lessonStepBarColor"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(SpeakXShape.chip)
                                .clickable { viewModel.goToSuperFluencyStep(step) }
                                .testTag("superfluency_step_${step.stepNumber}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(SpeakXShape.badge)
                                    .background(segmentColor)
                            )
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SuperFluencyStep.entries, contentType = { "step" }) { step ->
                        StudioChip(
                            label = "${step.stepNumber}. ${step.shortTitle}",
                            selected = state.currentStep == step,
                            onClick = { viewModel.goToSuperFluencyStep(step) },
                            selectedContainerColor = c.primaryActionBg,
                            selectedContentColor = c.primaryActionFg
                        )
                    }
                }
            }
        }

        // 9-Language Vernacular Switcher
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ExplanationLanguage.entries, contentType = { "language" }) { lang ->
                    StudioChip(
                        label = lang.nativeLabel,
                        selected = effectiveLang == lang,
                        onClick = { viewModel.setChapterExplanationOverride(lang) },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg,
                        testTagName = "lesson_lang_${lang.name.lowercase()}"
                    )
                }
            }
        }

        when (state.currentStep) {
            // STEP 1: Screen 11 ("Grammar Made Simple") + Comparison Cards
            SuperFluencyStep.PATTERN_RULE -> {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Grammar\nMade Simple",
                            style = MaterialTheme.typography.displayLarge,
                            color = c.ink
                        )
                        if (lesson.cefrBadge.isNotBlank() || lesson.objective.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (lesson.cefrBadge.isNotBlank()) {
                                    StudioBadge(
                                        text = "${lesson.cefrBadge} · ${lesson.estimatedMinutes} min",
                                        backgroundColor = c.accentSoft,
                                        contentColor = c.accentInk
                                    )
                                }
                                if (lesson.objective.isNotBlank()) {
                                    Text(
                                        text = lesson.objective,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.inkMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        StudioCard(
                            containerColor = c.card,
                            borderColor = c.hairline,
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = lesson.comparisons.firstOrNull()?.naturalTarget ?: lesson.title,
                                fontFamily = InstrumentSerifFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.ink
                            )
                        }
                        StudioCard(
                            containerColor = c.inset,
                            borderColor = c.hairline,
                            cornerRadius = 18.dp
                        ) {
                            Text(
                                text = conceptText,
                                style = MaterialTheme.typography.bodyMedium.forText(conceptText),
                                color = c.ink
                            )
                        }
                    }
                }

                itemsIndexed(lesson.comparisons, contentType = { _, _ -> "comparison" }) { idx, cmp ->
                    ComparisonAudioCard(
                        comparison = cmp,
                        effectiveLang = effectiveLang,
                        audioTag = "cmp_${lesson.id}_$idx",
                        activeAudioTag = activeAudioTag,
                        isSynthesizing = isSynthesizing,
                        isSpeaking = isSpeaking,
                        viewModel = viewModel
                    )
                }

                val extra = state.aiExtraLesson
                if (extra != null) {
                    item {
                        StudioCard(containerColor = c.accentSoft, borderColor = c.accentInk.copy(alpha = 0.25f)) {
                            StudioBadge("Fresh AI examples", backgroundColor = c.accentFill, contentColor = c.onAccent)
                            Spacer(Modifier.height(8.dp))
                            extra.comparisons.forEachIndexed { idx, cmp ->
                                ComparisonAudioCard(
                                    comparison = cmp,
                                    effectiveLang = effectiveLang,
                                    audioTag = "extra_${lesson.id}_$idx",
                                    activeAudioTag = activeAudioTag,
                                    isSynthesizing = isSynthesizing,
                                    isSpeaking = isSpeaking,
                                    viewModel = viewModel
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                if (lesson.exercises.isNotEmpty()) {
                    item {
                        LessonQuickCheckCard(lesson = lesson)
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Screen 11 bottom notebook writer illustration + full-pill Next button
                        Box(modifier = Modifier.fillMaxWidth()) {
                            GrammarBottomReaderArt(
                                sizeDp = 156.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .align(Alignment.BottomStart)
                                    .padding(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioButton(
                                    text = "Next",
                                    onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.LISTEN_JUMBLE) },
                                    containerColor = c.primaryActionBg,
                                    contentColor = c.primaryActionFg,
                                    cornerRadius = 999.dp,
                                    testTagName = "superfluency_next_step2"
                                )
                            }
                        }
                        StudioButton(
                            text = if (state.isGeneratingExtra) "Generating Examples..." else "More Examples",
                            onClick = { viewModel.generateAiBonusExamplesForLesson() },
                            loading = state.isGeneratingExtra,
                            containerColor = c.card,
                            contentColor = c.ink,
                            borderColor = c.hairline,
                            icon = SpeakXIcons.Sparkles
                        )
                    }
                }
            }

            // STEP 2: Listen & Jumble Sentence Assembly
            SuperFluencyStep.LISTEN_JUMBLE -> {
                item {
                    val audioTag = "jumble_audio_${lesson.id}"
                    StudioCard(borderColor = c.accentInk.copy(alpha = 0.25f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioBadge("Step 2 · Listen & build", backgroundColor = c.accentSoft, contentColor = c.accentInk)
                            AudioPlayPill(
                                label = "Hear Sentence",
                                isLoading = activeAudioTag == audioTag && isSynthesizing,
                                isPlaying = activeAudioTag == audioTag && isSpeaking,
                                onClick = {
                                    if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                        viewModel.voiceController.stopSpeaking()
                                    } else {
                                        viewModel.speakWithProfile(targetJumbleSentence, audioTag = audioTag)
                                    }
                                },
                                testTagName = "jumble_play_audio"
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Listen closely and tap the word tiles in the exact natural English order.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink
                        )

                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = SpeakXShape.chip,
                            color = c.inset,
                            border = BorderStroke(
                                1.dp,
                                if (state.jumbleSolved) c.emeraldInk else c.hairline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (chosenTileIds.isEmpty()) {
                                Text(
                                    "Tap tiles below to assemble the sentence...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                FlowRow(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    chosenTileIds.forEach { id ->
                                        val word = targetTokens.getOrNull(id).orEmpty()
                                        StudioChip(
                                            label = word,
                                            selected = true,
                                            onClick = {
                                                if (!state.jumbleSolved) {
                                                    chosenTileIds.remove(id)
                                                    jumbleErrorMsg = null
                                                }
                                            },
                                            selectedContainerColor = if (state.jumbleSolved) c.emeraldFill else c.primaryActionBg,
                                            selectedContentColor = if (state.jumbleSolved) c.onEmerald else c.primaryActionFg
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            shuffledBank.forEach { (id, word) ->
                                val used = id in chosenTileIds
                                if (!used) {
                                    StudioChip(
                                        label = word,
                                        selected = false,
                                        onClick = {
                                            chosenTileIds.add(id)
                                            jumbleErrorMsg = null
                                        },
                                        testTagName = "jumble_tile_$id"
                                    )
                                }
                            }
                        }

                        if (jumbleErrorMsg != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(jumbleErrorMsg!!, style = MaterialTheme.typography.bodySmall, color = c.roseInk)
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioButton(
                                text = "Reset",
                                onClick = {
                                    chosenTileIds.clear()
                                    jumbleErrorMsg = null
                                },
                                containerColor = c.inset,
                                contentColor = c.ink,
                                borderColor = c.hairline,
                                icon = SpeakXIcons.Refresh,
                                modifier = Modifier.weight(0.6f)
                            )
                            StudioButton(
                                text = if (state.jumbleSolved) "Next: Translate" else "Check Order",
                                onClick = {
                                    if (state.jumbleSolved) {
                                        viewModel.goToSuperFluencyStep(SuperFluencyStep.GUIDED_TRANSLATION)
                                    } else {
                                        val built = chosenTileIds.mapNotNull { targetTokens.getOrNull(it) }.joinToString(" ")
                                        if (built.equals(targetJumbleSentence, ignoreCase = true)) {
                                            viewModel.markJumbleSolved()
                                            jumbleErrorMsg = null
                                        } else {
                                            jumbleErrorMsg = "Almost there! Tap Hear Sentence above and check the word order."
                                        }
                                    }
                                },
                                enabled = state.jumbleSolved || chosenTileIds.size == targetTokens.size,
                                containerColor = if (state.jumbleSolved) c.emeraldFill else c.primaryActionBg,
                                contentColor = if (state.jumbleSolved) c.onEmerald else c.primaryActionFg,
                                icon = if (state.jumbleSolved) SpeakXIcons.ArrowForward else SpeakXIcons.CheckCircle,
                                modifier = Modifier.weight(1.2f),
                                testTagName = "jumble_check_button"
                            )
                        }
                    }
                }
            }

            // STEP 3: Screen 13 ("Translate This" — Source Hindi/Hinglish Cue -> Down Arrow -> Target Card)
            SuperFluencyStep.GUIDED_TRANSLATION -> {
                item {
                    val cue = lesson.translationPromptCue()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Translate This",
                            style = MaterialTheme.typography.displayLarge,
                            color = c.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Source Card
                        StudioCard(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
                        ) {
                            Text(
                                text = cue,
                                style = MaterialTheme.typography.headlineSmall.forText(cue),
                                color = c.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Icon(
                            imageVector = SpeakXIcons.ArrowDown,
                            contentDescription = "Translate to English",
                            tint = c.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )

                        // Target Input Card
                        StudioCard(contentPadding = PaddingValues(16.dp)) {
                            StudioTextField(
                                value = translationAttempt,
                                onValueChange = { translationAttempt = it },
                                placeholder = "Type or dictate natural English...",
                                minLines = 2,
                                modifier = Modifier.testTag("guided_translation_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                StudioChip(
                                    label = if (isListening) "Listening..." else "Speak",
                                    selected = isListening,
                                    onClick = {
                                        if (isListening) {
                                            viewModel.voiceController.stopListening()
                                        } else {
                                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (ok) {
                                                viewModel.voiceController.startListening("en-IN") { heard ->
                                                    translationAttempt = if (translationAttempt.isBlank()) heard else "$translationAttempt $heard"
                                                }
                                            } else {
                                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    selectedContainerColor = c.roseFill,
                                    selectedContentColor = c.onRose
                                )
                            }
                        }

                        StudioButton(
                            text = if (state.isGradingTranslation) "Checking..." else "Check",
                            onClick = { viewModel.submitGuidedTranslation(translationAttempt) },
                            loading = state.isGradingTranslation,
                            enabled = translationAttempt.isNotBlank() && !state.isGradingTranslation,
                            containerColor = c.primaryActionBg,
                            contentColor = c.primaryActionFg,
                            cornerRadius = 999.dp,
                            testTagName = "guided_translation_submit"
                        )
                    }
                }

                val tRes = state.translationResult
                if (tRes != null) {
                    item {
                        StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                            StudioBadge("Structure score ${tRes.score}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                            Spacer(Modifier.height(8.dp))
                            Text(tRes.naturalEnglish, style = MaterialTheme.typography.titleMedium, color = c.ink)
                            if (tRes.correctedDiffNote.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(tRes.correctedDiffNote, style = MaterialTheme.typography.bodySmall, color = c.accentInk)
                            }
                            if (tRes.explanationInNativeLang.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tRes.explanationInNativeLang,
                                    style = MaterialTheme.typography.bodySmall.forText(tRes.explanationInNativeLang),
                                    color = c.ink
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            StudioButton(
                                text = "Continue to Step 4 · Free Speaking",
                                onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.FREE_SPEAKING) },
                                containerColor = c.primaryActionBg,
                                contentColor = c.primaryActionFg,
                                icon = SpeakXIcons.ArrowForward,
                                testTagName = "superfluency_next_step4"
                            )
                        }
                    }
                } else {
                    item {
                        StudioButton(
                            text = "Skip to Step 4 · Free Speaking",
                            onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.FREE_SPEAKING) },
                            containerColor = c.inset,
                            contentColor = c.inkMuted,
                            borderColor = c.hairline
                        )
                    }
                }
            }

            // STEP 4: Unscripted Free-Speaking Output
            SuperFluencyStep.FREE_SPEAKING -> {
                item {
                    StudioCard(borderColor = c.accentInk.copy(alpha = 0.25f)) {
                        StudioBadge("Step 4 · Free speaking output", backgroundColor = c.accentSoft, contentColor = c.accentInk)
                        Spacer(Modifier.height(8.dp))
                        Text(lesson.practicePrompt, style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        StudioButton(
                            text = if (isListening) "Listening... Tap to Stop" else "Speak Your Answer Aloud",
                            onClick = {
                                if (isListening) {
                                    viewModel.voiceController.stopListening()
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        viewModel.voiceController.startListening("en-IN") { heard ->
                                            practiceAnswer = if (practiceAnswer.isBlank()) heard else "$practiceAnswer $heard"
                                        }
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            containerColor = if (isListening) c.roseFill else c.emeraldFill,
                            contentColor = if (isListening) c.onRose else c.onEmerald,
                            icon = if (isListening) SpeakXIcons.Stop else SpeakXIcons.Mic,
                            testTagName = "chapter_speak_mic"
                        )
                        Spacer(Modifier.height(10.dp))
                        StudioTextField(
                            value = practiceAnswer,
                            onValueChange = { practiceAnswer = it },
                            placeholder = "Your spoken answer appears here (or type your response)...",
                            minLines = 3,
                            modifier = Modifier.testTag("chapter_practice_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        StudioButton(
                            text = if (state.isGradingPractice) "Grading..." else "Grade & Enroll in Review Deck (+${lesson.xpReward} XP)",
                            onClick = { viewModel.submitChapterLessonPractice(practiceAnswer) },
                            loading = state.isGradingPractice,
                            enabled = practiceAnswer.isNotBlank() && !state.isGradingPractice,
                            containerColor = c.primaryActionBg,
                            contentColor = c.primaryActionFg,
                            icon = SpeakXIcons.CheckCircle,
                            testTagName = "chapter_practice_submit"
                        )
                        Spacer(Modifier.height(8.dp))
                        StudioButton(
                            text = "Mark Studied & Add to Review Deck",
                            onClick = {
                                viewModel.markChapterLessonStudied(lesson)
                                viewModel.goToSuperFluencyStep(SuperFluencyStep.LOCK_IN_SRS)
                            },
                            containerColor = c.inset,
                            contentColor = c.ink,
                            borderColor = c.hairline,
                            testTagName = "chapter_mark_studied"
                        )
                    }
                }
            }

            // STEP 5: Spaced Repetition Memory Lock-In
            SuperFluencyStep.LOCK_IN_SRS -> {
                val graded = state.practiceResult
                item {
                    StudioCard(containerColor = c.emeraldSoft, borderColor = c.emeraldInk.copy(alpha = 0.25f)) {
                        val isEnrolled = state.srsEnrolledCount > 0 || graded != null
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioBadge(
                                text = when {
                                    graded != null -> "Score ${graded.score}/100 · Mastered"
                                    isEnrolled -> "Lesson complete"
                                    else -> "Summary preview"
                                },
                                backgroundColor = if (isEnrolled) c.emeraldFill else c.accentSoft,
                                contentColor = if (isEnrolled) c.onEmerald else c.accentInk
                            )
                            if (state.srsEnrolledCount > 0) {
                                StudioBadge(
                                    text = "+${state.srsEnrolledCount} review ${if (state.srsEnrolledCount == 1) "card" else "cards"}",
                                    backgroundColor = c.card,
                                    contentColor = c.accentInk
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            EditorialCelebrationBurst(sizeDp = 82.dp)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Locked into your Smart Review Deck",
                            fontFamily = InstrumentSerifFontFamily,
                            fontWeight = FontWeight.Normal,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.ink
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "SpeakX enrolled this lesson's core pattern into your spaced repetition deck so you never forget it next week.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )

                        if (graded != null) {
                            Spacer(Modifier.height(12.dp))
                            Text("Your polished upgrade", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                            Text(graded.improvedSentence, style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = graded.feedbackInUserLanguage,
                                style = MaterialTheme.typography.bodySmall.forText(graded.feedbackInUserLanguage),
                                color = c.ink
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(shape = SpeakXShape.chip, color = c.card, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Model answer", style = MaterialTheme.typography.labelSmall, color = c.accentInk)
                                Spacer(Modifier.height(2.dp))
                                Text(lesson.modelAnswer, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioButton(
                                text = "Open Review Deck",
                                onClick = {
                                    viewModel.closeChapterLesson()
                                    viewModel.openSrsReviewOverlay()
                                },
                                containerColor = c.card,
                                contentColor = c.ink,
                                borderColor = c.hairline,
                                icon = SpeakXIcons.Layers,
                                modifier = Modifier.weight(1f)
                            )
                            StudioButton(
                                text = "Done",
                                onClick = { viewModel.closeChapterLesson() },
                                containerColor = c.primaryActionBg,
                                contentColor = c.primaryActionFg,
                                modifier = Modifier.weight(1f),
                                testTagName = "lesson_finish_roadmap"
                            )
                        }
                    }
                }
            }
        }

        if (state.error != null) {
            item { StudioErrorBanner(message = state.error) }
        }
    }
    }
    }
}

@Composable
private fun ComparisonAudioCard(
    comparison: LessonComparison,
    effectiveLang: ExplanationLanguage,
    audioTag: String,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val note = when (effectiveLang) {
        ExplanationLanguage.ENGLISH -> comparison.englishNote
        ExplanationLanguage.HINDI -> comparison.hindiNote
        else -> comparison.hinglishNote
    }

    StudioCard(contentPadding = PaddingValues(16.dp)) {
        Surface(
            shape = SpeakXShape.badge,
            color = c.roseSoft,
            border = BorderStroke(1.dp, c.roseInk.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("Common phrasing", style = MaterialTheme.typography.labelSmall, color = c.roseInk)
                Spacer(Modifier.height(2.dp))
                Text(comparison.commonOrIndian, style = MaterialTheme.typography.bodyMedium, color = c.ink)
            }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = SpeakXShape.badge,
            color = c.emeraldSoft,
            border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Natural English", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                    Spacer(Modifier.height(2.dp))
                    Text(comparison.naturalTarget, style = MaterialTheme.typography.titleSmall, color = c.ink)
                }
                Spacer(Modifier.width(8.dp))
                AudioPlayPill(
                    label = "Hear",
                    isLoading = activeAudioTag == audioTag && isSynthesizing,
                    isPlaying = activeAudioTag == audioTag && isSpeaking,
                    onClick = {
                        if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                            viewModel.voiceController.stopSpeaking()
                        } else {
                            viewModel.speakWithProfile(comparison.naturalTarget, audioTag = audioTag)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall.forText(note),
            color = c.inkMuted
        )
    }
}

@Composable
private fun LessonQuickCheckCard(lesson: ChapterLesson) {
    val c = MaterialTheme.speakX
    val selectedByExercise = remember(lesson.id) { androidx.compose.runtime.mutableStateMapOf<String, Int>() }

    StudioCard(
        containerColor = c.card,
        borderColor = c.accentInk.copy(alpha = 0.25f)
    ) {
        StudioBadge("Quick Check · ${lesson.exercises.size} drills", backgroundColor = c.accentSoft, contentColor = c.accentInk)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Spot the natural choice",
            style = MaterialTheme.typography.titleMedium,
            color = c.ink
        )
        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            lesson.exercises.forEachIndexed { exIndex, ex ->
                val picked = selectedByExercise[ex.id]
                val isAnswered = picked != null
                val isCorrect = picked == ex.correctIndex

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${exIndex + 1}. ${ex.prompt}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = c.ink
                    )
                    ex.options.forEachIndexed { optIdx, option ->
                        val chosenThis = picked == optIdx
                        val rightOption = optIdx == ex.correctIndex
                        val bg = when {
                            isAnswered && rightOption -> c.emeraldSoft
                            chosenThis && !rightOption -> c.roseSoft
                            else -> c.inset
                        }
                        val border = when {
                            isAnswered && rightOption -> c.emeraldInk
                            chosenThis && !rightOption -> c.roseInk
                            else -> c.hairline
                        }
                        Surface(
                            shape = SpeakXShape.chip,
                            color = bg,
                            border = BorderStroke(if (chosenThis || (isAnswered && rightOption)) 1.5.dp else 1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(SpeakXShape.chip)
                                .clickable(role = Role.RadioButton) {
                                    selectedByExercise[ex.id] = optIdx
                                }
                                .testTag("exercise_${ex.id}_opt_$optIdx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAnswered && rightOption) {
                                    Icon(
                                        imageVector = SpeakXIcons.CheckCircle,
                                        contentDescription = "Correct answer",
                                        tint = c.emeraldInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (isAnswered) {
                        Text(
                            text = if (isCorrect) "Why it works: ${ex.explanation}" else "Tip: ${ex.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) c.emeraldInk else c.roseInk
                        )
                    }
                }
            }
        }
    }
}

