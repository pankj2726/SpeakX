package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumCatalog
import com.example.data.ToolkitCatalog
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.forText
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.SpeakXViewModel

@Composable
fun ToolkitPronunciationModule(
    profile: UserProfile,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val state by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var manualAttempt by remember(state.currentDrill.id) { mutableStateOf("") }
    var dismissedResultId by remember(state.currentDrill.id) { mutableStateOf<Int?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceController.startListening("en-IN") { heard ->
                manualAttempt = heard
                dismissedResultId = null
                viewModel.evaluatePronunciationAttempt(heard)
            }
        }
    }

    val tipText = when (profile.explanationLangEnum()) {
        ExplanationLanguage.ENGLISH -> state.currentDrill.intelligibilityTipEnglish
        ExplanationLanguage.HINDI -> state.currentDrill.intelligibilityTipHindi
        else -> state.currentDrill.intelligibilityTipHinglish
    }
    val drillTag = "tk_drill_${state.currentDrill.id}"
    val activeResult = state.result?.takeIf { System.identityHashCode(it) != dismissedResultId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Pronunciation Studio",
                subtitle = "Clarity drills voiced by ${activeVoice.name}"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CurriculumCatalog.pronunciationDrills, contentType = { "drill" }) { drill ->
                    StudioChip(
                        label = drill.focusArea,
                        selected = state.currentDrill.id == drill.id,
                        onClick = { viewModel.selectPronunciationDrill(drill) },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg
                    )
                }
            }
        }

        // Screen 10: Celebratory Pronunciation Feedback card when graded
        if (activeResult != null) {
            item {
                StudioCard(
                    containerColor = c.card,
                    borderColor = c.hairline,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Sage circle checkmark emblem matching Screen 10 (AA-safe in both themes)
                        val reducedMotion = prefersReducedMotion()
                        var badgeShown by remember(activeResult) { mutableStateOf(reducedMotion) }
                        LaunchedEffect(activeResult) { badgeShown = true }
                        val badgeScale by animateFloatAsState(
                            targetValue = if (badgeShown) 1f else 0.4f,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            },
                            label = "pronunciationBadgeScale"
                        )
                        val isGoodScore = activeResult.intelligibilityScore >= 70
                        val badgeBg = when {
                            isGoodScore && c.isDark -> c.emeraldFill
                            isGoodScore -> c.emeraldInk
                            else -> c.goldFill
                        }
                        val badgeFg = when {
                            isGoodScore && c.isDark -> c.onEmerald
                            isGoodScore -> c.card
                            else -> c.ink
                        }
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                },
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isGoodScore) SpeakXIcons.Check else SpeakXIcons.Refresh,
                                    contentDescription = if (isGoodScore) "Great pronunciation" else "Keep practicing",
                                    tint = badgeFg,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Text(
                            text = if (activeResult.intelligibilityScore >= 70) "Well done!" else "Keep practicing",
                            style = MaterialTheme.typography.displayMedium,
                            color = c.ink,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = activeResult.encouragement.ifBlank { "Your pronunciation sounds natural." },
                            style = MaterialTheme.typography.bodyLarge.forText(activeResult.encouragement),
                            color = c.inkMuted,
                            textAlign = TextAlign.Center
                        )

                        // Symmetrical acoustic waveform visualization matching Screen 10
                        val barHeights = remember(activeResult.intelligibilityScore) {
                            listOf(
                                0.22f, 0.34f, 0.56f, 0.30f, 0.72f, 0.44f, 0.88f, 0.52f,
                                0.98f, 0.66f, 0.94f, 0.48f, 0.78f, 0.36f, 0.62f, 0.28f,
                                0.48f, 0.22f, 0.34f
                            )
                        }
                        val wavePhase = if (reducedMotion) {
                            0f
                        } else {
                            val infinite = rememberInfiniteTransition(label = "pronunciationWave")
                            infinite.animateFloat(
                                initialValue = 0f,
                                targetValue = (2f * kotlin.math.PI).toFloat(),
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 1900, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "pronunciationWavePhase"
                            ).value
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(horizontal = 8.dp)
                        ) {
                            val count = barHeights.size
                            val slotW = size.width / count
                            val barW = (slotW * 0.46f).coerceAtLeast(3.dp.toPx())
                            barHeights.forEachIndexed { i, frac ->
                                val breath = if (reducedMotion) {
                                    1f
                                } else {
                                    0.72f + 0.28f * (0.5f + 0.5f * kotlin.math.sin(wavePhase + i * 0.55f))
                                }
                                val h = (size.height * frac * breath).coerceAtLeast(8.dp.toPx())
                                val x = i * slotW + (slotW - barW) / 2f
                                val topY = (size.height - h) / 2f
                                drawRoundRect(
                                    color = if (i in 6..12) c.ink else c.inkMuted.copy(alpha = 0.72f),
                                    topLeft = Offset(x, topY),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioBadge(
                                text = "Clarity ${activeResult.intelligibilityScore}/100",
                                backgroundColor = c.emeraldSoft,
                                contentColor = c.emeraldInk
                            )
                            StudioBadge(
                                text = "Rhythm ${activeResult.rhythmScore}/100",
                                backgroundColor = c.accentSoft,
                                contentColor = c.accentInk
                            )
                        }

                        Text(
                            text = activeResult.clarityNote,
                            style = MaterialTheme.typography.bodySmall.forText(activeResult.clarityNote),
                            color = c.ink,
                            textAlign = TextAlign.Center
                        )
                        if (activeResult.localLanguageTip.isNotBlank()) {
                            Text(
                                text = activeResult.localLanguageTip,
                                style = MaterialTheme.typography.bodySmall.forText(activeResult.localLanguageTip),
                                color = c.inkMuted,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        // Outlined pill "Try Again" button matching Screen 10
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(48.dp)
                                .clip(SpeakXShape.pill)
                                .clickable(role = Role.Button) {
                                    dismissedResultId = System.identityHashCode(activeResult)
                                    manualAttempt = ""
                                }
                                .testTag("pronunciation_try_again"),
                            shape = SpeakXShape.pill,
                            color = c.card,
                            border = BorderStroke(1.dp, c.controlBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Try Again",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.ink
                                )
                            }
                        }
                    }
                }
            }
        }

        // Target phrase & audio playback card
        item {
            StudioCard(containerColor = c.inset, borderColor = c.hairline, cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(
                        text = state.currentDrill.focusArea,
                        backgroundColor = c.accentSoft,
                        contentColor = c.accentInk
                    )
                    AudioPlayPill(
                        label = "Hear ${activeVoice.name}",
                        isLoading = activeAudioTag == drillTag && isSynthesizing,
                        isPlaying = activeAudioTag == drillTag && isSpeaking,
                        onClick = {
                            if (activeAudioTag == drillTag && (isSpeaking || isSynthesizing)) {
                                viewModel.voiceController.stopSpeaking()
                            } else {
                                viewModel.speakWithProfile(state.currentDrill.targetPhrase, audioTag = drillTag)
                            }
                        },
                        containerColor = c.card,
                        contentColor = c.ink,
                        testTagName = "pronunciation_listen_model"
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.currentDrill.targetPhrase,
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.ink
                )
                Spacer(Modifier.height(6.dp))
                Text(state.currentDrill.phoneticGuide, style = MaterialTheme.typography.labelMedium, color = c.accentInk)
                Spacer(Modifier.height(8.dp))
                Text(tipText, style = MaterialTheme.typography.bodySmall.forText(tipText), color = c.inkMuted)
            }
        }

        // Record & Grade card
        item {
            StudioCard {
                StudioButton(
                    text = if (isListening) "Listening... Tap to Stop" else "Speak Phrase Aloud",
                    onClick = {
                        if (isListening) {
                            viewModel.voiceController.stopListening()
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                viewModel.voiceController.startListening("en-IN") { heard ->
                                    manualAttempt = heard
                                    dismissedResultId = null
                                    viewModel.evaluatePronunciationAttempt(heard)
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    containerColor = if (isListening) c.roseFill else c.primaryActionBg,
                    contentColor = if (isListening) c.onRose else c.primaryActionFg,
                    cornerRadius = 999.dp,
                    icon = if (isListening) SpeakXIcons.Stop else SpeakXIcons.Mic,
                    testTagName = "pronunciation_record_button"
                )
                Spacer(Modifier.height(10.dp))
                StudioTextField(
                    value = manualAttempt,
                    onValueChange = { manualAttempt = it },
                    placeholder = "Recognized speech (or type to test grading)",
                    singleLine = true,
                    modifier = Modifier.testTag("pronunciation_transcript_input")
                )
                Spacer(Modifier.height(10.dp))
                StudioButton(
                    text = if (state.isGrading) "Scoring Clarity..." else "Score My Clarity (+30 XP)",
                    onClick = {
                        dismissedResultId = null
                        viewModel.evaluatePronunciationAttempt(manualAttempt)
                    },
                    loading = state.isGrading,
                    enabled = manualAttempt.isNotBlank() && !state.isGrading,
                    containerColor = c.emeraldFill,
                    contentColor = c.onEmerald,
                    cornerRadius = 999.dp,
                    icon = SpeakXIcons.CheckCircle,
                    testTagName = "pronunciation_score_button"
                )
            }
        }

        if (state.error != null) {
            item { StudioErrorBanner(message = state.error!!) }
        }
    }
}

@Composable
fun ToolkitIdiomsModule(
    profile: UserProfile,
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val categories = listOf("All", "Workplace", "Confidence", "Everyday", "Storytelling")
    var selectedCat by rememberSaveable { mutableStateOf("All") }

    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ToolkitCatalog.idiomsBank
        else ToolkitCatalog.idiomsBank.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Idioms Library (${ToolkitCatalog.idiomsBank.size})",
                subtitle = "Sound naturally fluent—never guess literal word-by-word meanings"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg
                    )
                }
            }
        }

        items(filtered, key = { it.id }, contentType = { "idiom" }) { idiom ->
            val saved = idiom.phrase.lowercase() in savedTermsLower
            val audioTag = "idiom_${idiom.id}"
            val localNote = if (profile.explanationLangEnum() == ExplanationLanguage.HINDI) idiom.hindiNote else idiom.hinglishNote

            StudioCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(idiom.category, backgroundColor = c.plumSoft, contentColor = c.plumInk)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == audioTag && isSynthesizing,
                            isPlaying = activeAudioTag == audioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile("${idiom.phrase}. ${idiom.exampleSentence}", audioTag = audioTag)
                                }
                            }
                        )
                        BookmarkIconButton(
                            saved = saved,
                            onClick = {
                                viewModel.toggleSavedWord(
                                    wordId = idiom.id,
                                    term = idiom.phrase,
                                    category = "IDIOM",
                                    phonetic = idiom.category,
                                    meaning = idiom.realMeaning,
                                    example = idiom.exampleSentence
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = idiom.phrase,
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
                Spacer(Modifier.height(4.dp))
                Text("Real meaning: ${idiom.realMeaning}", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text("Literal trap: ${idiom.literalTrap}", style = MaterialTheme.typography.bodySmall, color = c.roseInk)
                Spacer(Modifier.height(6.dp))
                Surface(shape = SpeakXShape.badge, color = c.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(localNote, style = MaterialTheme.typography.bodySmall.forText(localNote), color = c.accentInk, modifier = Modifier.padding(10.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text("\"${idiom.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
            }
        }
    }
}

@Composable
fun ToolkitSlangsModule(
    savedTermsLower: Set<String>,
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val categories = listOf("All", "Global Workplace", "Casual & Friends", "Social Media")
    var selectedCat by rememberSaveable { mutableStateOf("All") }

    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ToolkitCatalog.slangsBank
        else ToolkitCatalog.slangsBank.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Modern Slangs Guide (${ToolkitCatalog.slangsBank.size})",
                subtitle = "Know what's Safe at Work vs. Friends Only—plus the crisp formal switch"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, contentType = { "category" }) { cat ->
                    StudioChip(
                        label = cat,
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg
                    )
                }
            }
        }

        items(filtered, key = { it.id }, contentType = { "slang" }) { slang ->
            val saved = slang.term.lowercase() in savedTermsLower
            val audioTag = "slang_${slang.id}"

            StudioCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioBadge(
                            text = slang.safetyBadge,
                            backgroundColor = if (slang.workSafe) c.emeraldSoft else c.roseSoft,
                            contentColor = if (slang.workSafe) c.emeraldInk else c.roseInk
                        )
                        StudioBadge(
                            text = slang.category,
                            backgroundColor = c.inset,
                            contentColor = c.inkMuted
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioPlayPill(
                            label = "Hear",
                            isLoading = activeAudioTag == audioTag && isSynthesizing,
                            isPlaying = activeAudioTag == audioTag && isSpeaking,
                            onClick = {
                                if (activeAudioTag == audioTag && (isSpeaking || isSynthesizing)) {
                                    viewModel.voiceController.stopSpeaking()
                                } else {
                                    viewModel.speakWithProfile("${slang.term}. ${slang.exampleSentence}", audioTag = audioTag)
                                }
                            }
                        )
                        BookmarkIconButton(
                            saved = saved,
                            onClick = {
                                viewModel.toggleSavedWord(
                                    wordId = slang.id,
                                    term = slang.term,
                                    category = "SLANG",
                                    phonetic = slang.safetyBadge,
                                    meaning = slang.meaning,
                                    example = slang.exampleSentence
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = slang.term,
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(slang.meaning, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(slang.hinglishNote, style = MaterialTheme.typography.bodySmall, color = c.accentInk)
                Spacer(Modifier.height(8.dp))
                Text("\"${slang.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = SpeakXShape.badge,
                    color = c.inset,
                    border = BorderStroke(1.dp, c.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Formal switch:", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                        Spacer(Modifier.width(4.dp))
                        Text(slang.formalAlternative, style = MaterialTheme.typography.bodySmall, color = c.ink)
                    }
                }
            }
        }
    }
}
