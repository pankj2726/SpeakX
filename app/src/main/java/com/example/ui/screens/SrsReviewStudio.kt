package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.SrsQuality
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.EditorialEmptyStateCard
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel

@Composable
fun SrsReviewOverlayScreen(
    viewModel: SpeakXViewModel
) {
    BackHandler { viewModel.closeSrsReviewOverlay() }

    val c = MaterialTheme.speakX
    val cardsState by viewModel.srsCardsState.collectAsStateWithLifecycle()
    val sessionState by viewModel.srsSessionState.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    val allCards = (cardsState as? DataState.Success)?.data.orEmpty()
    val nowMs = System.currentTimeMillis()
    var practiceAhead by rememberSaveable { mutableStateOf(false) }

    val activeQueue = remember(allCards, practiceAhead, sessionState.reviewedCount) {
        val due = allCards.filter { it.dueEpochMs <= nowMs }
        if (due.isNotEmpty() && !practiceAhead) due else if (practiceAhead) allCards else emptyList()
    }
    val currentCard = activeQueue.firstOrNull()
    var revealed by remember(currentCard?.id) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.closeSrsReviewOverlay() },
                    modifier = Modifier.testTag("srs_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Smart Review", tint = c.ink)
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Review Deck", style = MaterialTheme.typography.titleLarge, color = c.ink)
                    Text(
                        "SM-2 Spaced Repetition · ${activeQueue.size} ready · ${sessionState.reviewedCount} done today",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted
                    )
                }
            }
        }

        if (sessionState.completedBanner != null) {
            item {
                Surface(
                    shape = SpeakXShape.chip,
                    color = c.emeraldSoft,
                    border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sessionState.completedBanner!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.emeraldInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (currentCard == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorialEmptyStateCard(
                        badge = if (allCards.isEmpty()) "Empty deck" else "All caught up",
                        title = if (allCards.isEmpty()) {
                            "Your Smart Review Deck grows automatically"
                        } else {
                            "Every due pattern is locked in for today"
                        },
                        subtitle = if (allCards.isEmpty()) {
                            "Complete a SuperFluency chapter lesson, bookmark a word, or tap a word inside a Reading Story to add your first spaced-repetition cards."
                        } else {
                            "You have ${allCards.size} cards scheduled across future intervals. Come back tomorrow—or run an extra practice round right now."
                        },
                        actionLabel = if (allCards.isNotEmpty() && !practiceAhead) {
                            "Practice All ${allCards.size} Cards Early"
                        } else null,
                        actionIcon = Icons.Default.PlayArrow,
                        onAction = if (allCards.isNotEmpty() && !practiceAhead) {
                            { practiceAhead = true }
                        } else null,
                        testTagName = "srs_practice_early_button"
                    )
                    StudioButton(
                        text = "Finish & Save Session",
                        onClick = { viewModel.closeSrsReviewOverlay() },
                        containerColor = c.inset,
                        contentColor = c.ink,
                        borderColor = c.hairline,
                        icon = Icons.Default.CheckCircle,
                        testTagName = "srs_finish_button"
                    )
                }
            }
        } else {
            // Active Flashcard Progress
            item {
                val totalTarget = (activeQueue.size + sessionState.reviewedCount).coerceAtLeast(1)
                StudioProgressBar(
                    progress = sessionState.reviewedCount.toFloat() / totalTarget,
                    fillColor = c.accentFill,
                    height = 5.dp
                )
            }

            // Physical 3D Flipping Flashcard Surface
            item {
                AnimatedContent(
                    targetState = currentCard,
                    transitionSpec = {
                        fadeIn(tween(220)).togetherWith(fadeOut(tween(160)))
                    },
                    label = "srsCardTransition"
                ) { card ->
                    val cardAudioTag = "srs_audio_${card.id}"
                    val density = LocalDensity.current.density
                    val flipRotation = animateFloatAsState(
                        targetValue = if (revealed) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "srsCardFlip"
                    )
                    val showingBack by remember {
                        derivedStateOf { flipRotation.value > 90f }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = flipRotation.value
                                cameraDistance = 14f * density
                            }
                    ) {
                        if (!showingBack) {
                            // FRONT FACE — Recall Prompt
                            StudioCard(
                                containerColor = c.card,
                                borderColor = c.hairline,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(20.dp),
                                onClick = { revealed = true }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StudioBadge(
                                            text = card.sourceType.lowercase().replaceFirstChar { it.uppercase() },
                                            backgroundColor = c.accentSoft,
                                            contentColor = c.accentInk
                                        )
                                        StudioBadge(
                                            text = "Interval ${card.intervalDays}d",
                                            backgroundColor = c.inset,
                                            contentColor = c.inkMuted
                                        )
                                    }
                                    Text(
                                        text = "Rep #${card.repetitions}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.inkMuted
                                    )
                                }

                                Spacer(Modifier.height(18.dp))
                                Text("Recall prompt", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = card.prompt,
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = c.ink
                                )
                                Spacer(Modifier.height(22.dp))
                                StudioButton(
                                    text = "Flip Card · Reveal Natural English",
                                    onClick = { revealed = true },
                                    containerColor = c.primaryActionBg,
                                    contentColor = c.primaryActionFg,
                                    icon = Icons.Default.Visibility,
                                    testTagName = "srs_reveal_button"
                                )
                            }
                        } else {
                            // BACK FACE — Counter-rotated 180° so text reads naturally
                            StudioCard(
                                modifier = Modifier.graphicsLayer { rotationY = 180f },
                                containerColor = c.card,
                                borderColor = c.accentInk.copy(alpha = 0.35f),
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioBadge(
                                            text = "Answer · ${card.sourceType.lowercase().replaceFirstChar { it.uppercase() }}",
                                            backgroundColor = c.emeraldSoft,
                                            contentColor = c.emeraldInk
                                        )
                                        Surface(
                                            shape = SpeakXShape.badge,
                                            color = c.inset,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(SpeakXShape.badge)
                                                .clickable { revealed = false }
                                        ) {
                                            Text(
                                                text = "Flip Front",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.inkMuted,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = card.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.inkMuted
                                    )

                                    Surface(
                                        shape = SpeakXShape.field,
                                        color = c.emeraldSoft,
                                        border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Natural English", style = MaterialTheme.typography.labelSmall, color = c.emeraldInk)
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = card.answer,
                                                    fontFamily = FrauncesFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = c.ink
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            AudioPlayPill(
                                                label = "Hear",
                                                isLoading = activeAudioTag == cardAudioTag && isSynthesizing,
                                                isPlaying = activeAudioTag == cardAudioTag && isSpeaking,
                                                onClick = {
                                                    if (activeAudioTag == cardAudioTag && (isSpeaking || isSynthesizing)) {
                                                        viewModel.voiceController.stopSpeaking()
                                                    } else {
                                                        viewModel.speakWithProfile(card.answer, audioTag = cardAudioTag)
                                                    }
                                                },
                                                testTagName = "srs_play_answer"
                                            )
                                        }
                                    }

                                    if (card.explanation.isNotBlank()) {
                                        Surface(
                                            shape = SpeakXShape.chip,
                                            color = c.inset,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = card.explanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.ink,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "How easily did you recall this?",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.inkMuted
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SrsQuality.entries.forEach { quality ->
                                            val (bg, fg) = when (quality) {
                                                SrsQuality.AGAIN -> c.roseSoft to c.roseInk
                                                SrsQuality.HARD -> c.goldSoft to c.goldInk
                                                SrsQuality.GOOD -> c.emeraldSoft to c.emeraldInk
                                                SrsQuality.EASY -> c.accentSoft to c.accentInk
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(SpeakXShape.chip)
                                                    .clickable {
                                                        revealed = false
                                                        viewModel.submitSrsReview(card, quality)
                                                    }
                                                    .testTag("srs_rate_${quality.name.lowercase()}"),
                                                shape = SpeakXShape.chip,
                                                color = bg,
                                                border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(quality.label, style = MaterialTheme.typography.labelMedium, color = fg)
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(quality.hintDays, style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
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
        }
    }
}

@Composable
fun ToolkitSrsDeckModule(
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val cardsState by viewModel.srsCardsState.collectAsStateWithLifecycle()
    val srsSessionState by viewModel.srsSessionState.collectAsStateWithLifecycle()
    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    if (srsSessionState.isOpen) {
        SrsReviewOverlayScreen(viewModel = viewModel)
        return
    }

    val allCards = (cardsState as? DataState.Success)?.data.orEmpty()
    val nowMs = System.currentTimeMillis()
    val dueCards = allCards.filter { it.dueEpochMs <= nowMs }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Smart Review Deck (${allCards.size})",
                subtitle = "Spaced repetition memory system synced across devices"
            )
        }

        item {
            StudioCard(borderColor = c.accentInk.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StudioBadge(
                            text = "${dueCards.size} due today",
                            backgroundColor = if (dueCards.isNotEmpty()) c.goldSoft else c.emeraldSoft,
                            contentColor = if (dueCards.isNotEmpty()) c.goldInk else c.emeraldInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (dueCards.isNotEmpty()) "Ready for a 2-minute memory boost" else "Your memory schedule is up to date",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.ink
                        )
                    }
                    Icon(Icons.Default.Layers, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(12.dp))
                StudioButton(
                    text = if (dueCards.isNotEmpty()) "Start Smart Review (${dueCards.size})" else "Open Review Deck",
                    onClick = { viewModel.openSrsReviewOverlay() },
                    containerColor = c.accentAction,
                    contentColor = c.onAccent,
                    icon = Icons.Default.PlayArrow,
                    testTagName = "toolkit_srs_launch"
                )
            }
        }

        if (allCards.isEmpty()) {
            item {
                EditorialEmptyStateCard(
                    badge = "Auto-building deck",
                    title = "Your memory cards will appear here",
                    subtitle = "Cards are enrolled automatically whenever you finish a SuperFluency lesson, polish a draft, bookmark a word, or tap a word in Stories."
                )
            }
        } else {
            items(allCards, key = { it.id }, contentType = { "card" }) { card ->
                val isDue = card.dueEpochMs <= nowMs
                val tag = "deck_card_${card.id}"
                StudioCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioBadge(
                                text = card.sourceType.lowercase().replaceFirstChar { it.uppercase() },
                                backgroundColor = c.accentSoft,
                                contentColor = c.accentInk
                            )
                            StudioBadge(
                                text = if (isDue) "Due now" else "In ${card.intervalDays}d",
                                backgroundColor = if (isDue) c.goldSoft else c.emeraldSoft,
                                contentColor = if (isDue) c.goldInk else c.emeraldInk
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AudioPlayPill(
                                label = "",
                                isLoading = activeAudioTag == tag && isSynthesizing,
                                isPlaying = activeAudioTag == tag && isSpeaking,
                                onClick = {
                                    if (activeAudioTag == tag && (isSpeaking || isSynthesizing)) {
                                        viewModel.voiceController.stopSpeaking()
                                    } else {
                                        viewModel.speakWithProfile(card.answer, audioTag = tag)
                                    }
                                }
                            )
                            IconButton(onClick = { viewModel.deleteSrsCard(card.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete review card", tint = c.roseInk)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(card.prompt, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(card.answer, style = MaterialTheme.typography.titleSmall, color = c.ink)
                }
            }
        }
    }
}
