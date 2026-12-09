package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.EditorialReveal
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioTextField
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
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
    BackHandler {
        if (state.currentStep.stepNumber > 1 && state.currentStep != SuperFluencyStep.LOCK_IN_SRS) {
            val prev = SuperFluencyStep.entries[state.currentStep.ordinal - 1]
            viewModel.goToSuperFluencyStep(prev)
        } else {
            viewModel.closeChapterLesson()
        }
    }

    val context = LocalContext.current
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val effectiveLang = state.explanationOverride ?: profile.explanationLangEnum()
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

    val conceptText = when (effectiveLang) {
        ExplanationLanguage.ENGLISH -> lesson.conceptEnglish
        ExplanationLanguage.HINDI -> lesson.conceptHindi
        else -> lesson.conceptHinglish
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Chapters", tint = CharcoalInk)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge, color = CharcoalInk)
                    Text(
                        "${state.currentStep.badgeLabel} · ${lesson.register.shortLabel} · +${lesson.xpReward} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }
        }

        // 5-Step SuperFluency Hairline Progress Stepper
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SuperFluencyStep.entries.forEach { step ->
                        val activeOrDone = step.ordinal <= state.currentStep.ordinal
                        val current = step == state.currentStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        current -> RoyalIndigo
                                        activeOrDone -> EmeraldMastery
                                        else -> HairlineBorder
                                    }
                                )
                                .clickable { viewModel.goToSuperFluencyStep(step) }
                                .testTag("superfluency_step_${step.stepNumber}")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SuperFluencyStep.entries, contentType = { "step" }) { step ->
                        StudioChip(
                            label = "${step.stepNumber}. ${step.shortTitle}",
                            selected = state.currentStep == step,
                            onClick = { viewModel.goToSuperFluencyStep(step) },
                            selectedContainerColor = CharcoalInk,
                            selectedContentColor = StudioWhite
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
                        selectedContainerColor = RoyalIndigo,
                        testTagName = "lesson_lang_${lang.name.lowercase()}"
                    )
                }
            }
        }

        when (state.currentStep) {
            // STEP 1: Bite-Sized Grammar Pattern + Audio Comparisons
            SuperFluencyStep.PATTERN_RULE -> {
                item {
                    StudioCard(
                        containerColor = ObsidianBg,
                        borderColor = ObsidianBg,
                        cornerRadius = 18.dp
                    ) {
                        StudioBadge(
                            text = "SUPERFLUENCY STEP 1 · ${lesson.skill.title.uppercase()}",
                            backgroundColor = RoyalIndigo,
                            contentColor = StudioWhite
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(lesson.title, style = MaterialTheme.typography.headlineMedium, color = ObsidianInk)
                        Spacer(Modifier.height(8.dp))
                        Text(conceptText, style = MaterialTheme.typography.bodyLarge, color = ObsidianMuted)
                    }
                }

                itemsIndexed(lesson.comparisons) { idx, cmp ->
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
                        StudioCard(containerColor = IndigoSoft, borderColor = RoyalIndigo.copy(alpha = 0.3f)) {
                            StudioBadge("Fresh AI examples", backgroundColor = RoyalIndigo, contentColor = StudioWhite)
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

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioButton(
                            text = "Continue to Step 2 · Listen & Build",
                            onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.LISTEN_JUMBLE) },
                            containerColor = RoyalIndigo,
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            testTagName = "superfluency_next_step2"
                        )
                        StudioButton(
                            text = if (state.isGeneratingExtra) "Generating Examples..." else "More AI Examples",
                            onClick = { viewModel.generateAiBonusExamplesForLesson() },
                            loading = state.isGeneratingExtra,
                            containerColor = SoftStoneSurface,
                            contentColor = CharcoalInk,
                            borderColor = HairlineBorder,
                            icon = Icons.Default.AutoAwesome
                        )
                    }
                }
            }

            // STEP 2: Listen & Jumble Sentence Assembly
            SuperFluencyStep.LISTEN_JUMBLE -> {
                item {
                    val audioTag = "jumble_audio_${lesson.id}"
                    StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioBadge("Step 2 · listen & build", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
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
                            color = CharcoalInk
                        )

                        Spacer(Modifier.height(14.dp))
                        // Answer Tray
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SoftStoneSurface,
                            border = BorderStroke(
                                1.dp,
                                if (state.jumbleSolved) EmeraldMastery else HairlineBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (chosenTileIds.isEmpty()) {
                                Text(
                                    "Tap tiles below to assemble the sentence...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate,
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
                                            selectedContainerColor = if (state.jumbleSolved) EmeraldMastery else CharcoalInk
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        // Word Bank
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
                            Text(jumbleErrorMsg!!, style = MaterialTheme.typography.bodySmall, color = RoseSignal)
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioButton(
                                text = "Reset",
                                onClick = {
                                    chosenTileIds.clear()
                                    jumbleErrorMsg = null
                                },
                                containerColor = SoftStoneSurface,
                                contentColor = CharcoalInk,
                                borderColor = HairlineBorder,
                                icon = Icons.Default.Refresh,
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
                                containerColor = if (state.jumbleSolved) EmeraldMastery else RoyalIndigo,
                                icon = if (state.jumbleSolved) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.CheckCircle,
                                modifier = Modifier.weight(1.2f),
                                testTagName = "jumble_check_button"
                            )
                        }
                    }
                }
            }

            // STEP 3: Guided Bilingual Translation & Structural Upgrade
            SuperFluencyStep.GUIDED_TRANSLATION -> {
                item {
                    StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.35f)) {
                        StudioBadge(
                            text = "STEP 3 · GUIDED TRANSLATION (${effectiveLang.nativeLabel})",
                            backgroundColor = AmberSoft,
                            contentColor = WarmAmber
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = lesson.translationPromptCue(),
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.titleLarge,
                            color = CharcoalInk
                        )
                        Spacer(Modifier.height(12.dp))
                        StudioTextField(
                            value = translationAttempt,
                            onValueChange = { translationAttempt = it },
                            placeholder = "Type or dictate the natural English upgrade...",
                            minLines = 2,
                            modifier = Modifier.testTag("guided_translation_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioButton(
                                text = if (isListening) "Stop" else "Dictate",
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
                                containerColor = if (isListening) RoseSignal else SoftStoneSurface,
                                contentColor = if (isListening) StudioWhite else CharcoalInk,
                                borderColor = HairlineBorder,
                                icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                modifier = Modifier.weight(0.75f)
                            )
                            StudioButton(
                                text = if (state.isGradingTranslation) "Checking..." else "Check Translation",
                                onClick = { viewModel.submitGuidedTranslation(translationAttempt) },
                                loading = state.isGradingTranslation,
                                enabled = translationAttempt.isNotBlank() && !state.isGradingTranslation,
                                containerColor = RoyalIndigo,
                                modifier = Modifier.weight(1.25f),
                                testTagName = "guided_translation_submit"
                            )
                        }
                    }
                }

                val tRes = state.translationResult
                if (tRes != null) {
                    item {
                        StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.3f)) {
                            StudioBadge("STRUCTURE SCORE ${tRes.score}/100", backgroundColor = EmeraldMastery, contentColor = StudioWhite)
                            Spacer(Modifier.height(8.dp))
                            Text(tRes.naturalEnglish, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                            if (tRes.correctedDiffNote.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(tRes.correctedDiffNote, style = MaterialTheme.typography.bodySmall, color = RoyalIndigo)
                            }
                            if (tRes.explanationInNativeLang.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(tRes.explanationInNativeLang, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                            }
                            Spacer(Modifier.height(12.dp))
                            StudioButton(
                                text = "Continue to Step 4 · Free Speaking",
                                onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.FREE_SPEAKING) },
                                containerColor = CharcoalInk,
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                testTagName = "superfluency_next_step4"
                            )
                        }
                    }
                } else {
                    item {
                        StudioButton(
                            text = "Skip to Step 4 · Free Speaking",
                            onClick = { viewModel.goToSuperFluencyStep(SuperFluencyStep.FREE_SPEAKING) },
                            containerColor = SoftStoneSurface,
                            contentColor = MutedSlate,
                            borderColor = HairlineBorder
                        )
                    }
                }
            }

            // STEP 4: Unscripted Free-Speaking Output
            SuperFluencyStep.FREE_SPEAKING -> {
                item {
                    StudioCard(borderColor = RoyalIndigo.copy(alpha = 0.35f)) {
                        StudioBadge("Step 4 · free speaking output", backgroundColor = IndigoSoft, contentColor = RoyalIndigo)
                        Spacer(Modifier.height(8.dp))
                        Text(lesson.practicePrompt, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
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
                            containerColor = if (isListening) RoseSignal else EmeraldMastery,
                            icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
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
                            text = if (state.isGradingPractice) "Gemini Grading..." else "Grade & Enroll in Review Deck (+${lesson.xpReward} XP)",
                            onClick = { viewModel.submitChapterLessonPractice(practiceAnswer) },
                            loading = state.isGradingPractice,
                            enabled = practiceAnswer.isNotBlank() && !state.isGradingPractice,
                            containerColor = RoyalIndigo,
                            icon = Icons.Default.CheckCircle,
                            testTagName = "chapter_practice_submit"
                        )
                        Spacer(Modifier.height(8.dp))
                        StudioButton(
                            text = "Mark Studied & Add to Review Deck",
                            onClick = {
                                viewModel.markChapterLessonStudied(lesson)
                                viewModel.goToSuperFluencyStep(SuperFluencyStep.LOCK_IN_SRS)
                            },
                            containerColor = SoftStoneSurface,
                            contentColor = CharcoalInk,
                            borderColor = HairlineBorder,
                            testTagName = "chapter_mark_studied"
                        )
                    }
                }
            }

            // STEP 5: Spaced Repetition Memory Lock-In
            SuperFluencyStep.LOCK_IN_SRS -> {
                val graded = state.practiceResult
                item {
                    StudioCard(containerColor = EmeraldSoft, borderColor = EmeraldMastery.copy(alpha = 0.35f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioBadge(
                                text = if (graded != null) "SCORE ${graded.score}/100 · MASTERED" else "LESSON COMPLETE",
                                backgroundColor = EmeraldMastery,
                                contentColor = StudioWhite
                            )
                            StudioBadge(
                                text = "+${state.srsEnrolledCount.coerceAtLeast(1)} REVIEW CARDS",
                                backgroundColor = StudioWhite,
                                contentColor = RoyalIndigo
                            )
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
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CharcoalInk
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "SpeakX automatically enrolled this lesson's core pattern into your SM-2 spaced repetition deck so you never forget it next week.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )

                        if (graded != null) {
                            Spacer(Modifier.height(12.dp))
                            Text("Your polished upgrade", style = MaterialTheme.typography.labelSmall, color = EmeraldMastery)
                            Text(graded.improvedSentence, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                            Spacer(Modifier.height(6.dp))
                            Text(graded.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = StudioWhite, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Model answer", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                                Spacer(Modifier.height(2.dp))
                                Text(lesson.modelAnswer, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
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
                                containerColor = StudioWhite,
                                contentColor = CharcoalInk,
                                borderColor = HairlineBorder,
                                icon = Icons.Default.Layers,
                                modifier = Modifier.weight(1f)
                            )
                            StudioButton(
                                text = "Back to Roadmap",
                                onClick = { viewModel.closeChapterLesson() },
                                containerColor = RoyalIndigo,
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
    val note = when (effectiveLang) {
        ExplanationLanguage.ENGLISH -> comparison.englishNote
        ExplanationLanguage.HINDI -> comparison.hindiNote
        else -> comparison.hinglishNote
    }

    StudioCard(contentPadding = PaddingValues(16.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = RoseSoft,
            border = BorderStroke(1.dp, RoseSignal.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("Avoid / common phrasing", style = MaterialTheme.typography.labelSmall, color = RoseSignal)
                Spacer(Modifier.height(2.dp))
                Text(comparison.commonOrIndian, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
            }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = EmeraldSoft,
            border = BorderStroke(1.dp, EmeraldMastery.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Natural global English", style = MaterialTheme.typography.labelSmall, color = EmeraldMastery)
                    Spacer(Modifier.height(2.dp))
                    Text(comparison.naturalTarget, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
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
        Text(note, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
    }
}
