package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChapterCatalog
import com.example.model.ChapterProgressRecord
import com.example.model.UserProfile
import com.example.ui.components.CourseThumbArt
import com.example.ui.components.EditorialReveal
import com.example.ui.components.HomeScenicLandscapeArt
import com.example.ui.components.ProfileAvatarArt
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import java.util.Calendar

@Composable
fun ChapterLearnScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel,
    onOpenPlacementTest: () -> Unit,
    onNavigateToLiveTab: () -> Unit,
    onNavigateToToolkitModule: (Int) -> Unit = {},
    onNavigateToProfile: () -> Unit = {}
) {
    val lessonState by viewModel.chapterLessonState.collectAsStateWithLifecycle()
    val srsSessionState by viewModel.srsSessionState.collectAsStateWithLifecycle()

    if (srsSessionState.isOpen) {
        SrsReviewOverlayScreen(viewModel = viewModel)
        return
    }

    if (lessonState.activeLesson != null) {
        ChapterLessonStudioView(
            profile = profile,
            lesson = lessonState.activeLesson!!,
            state = lessonState,
            viewModel = viewModel
        )
        return
    }

    val c = MaterialTheme.speakX
    val chapterProgressState by viewModel.chapterProgressState.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val dailyTasksState by viewModel.dailyTasksState.collectAsStateWithLifecycle()
    val adaptivePlanState by viewModel.adaptivePlanState.collectAsStateWithLifecycle()
    val srsCardsState by viewModel.srsCardsState.collectAsStateWithLifecycle()
    val wordOfDayState by viewModel.wordOfDayState.collectAsStateWithLifecycle()
    val confidenceState by viewModel.confidenceState.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()

    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val nowMs = System.currentTimeMillis()
    val dueSrsCount = (srsCardsState as? DataState.Success)?.data
        ?.count { it.dueEpochMs <= nowMs }
        ?: 0
    val todayPlanSet = (dailyTasksState as? DataState.Success)?.data
    val todayTasks = todayPlanSet?.parsedTasks().orEmpty()
    val completedTaskIds = todayPlanSet?.completedIds.orEmpty().toSet()

    val chapterMap: Map<String, ChapterProgressRecord> =
        (chapterProgressState as? DataState.Success)?.data?.associateBy { it.chapterId }.orEmpty()
    val savedWordIds: Set<String> =
        (savedWordsState as? DataState.Success)?.data?.map { it.id }?.toSet().orEmpty()
    val savedTermsLower: Set<String> =
        (savedWordsState as? DataState.Success)?.data?.map { it.term.lowercase() }?.toSet().orEmpty()

    val totalLessons = ChapterCatalog.chapters.sumOf { it.lessons.size }
    val completedLessons = chapterMap.values.sumOf { it.completedLessonIds.size }.coerceAtMost(totalLessons)

    val firstName = profile.displayName.substringBefore(" ").ifBlank { "Learner" }
    val avatarLabel = profile.selectedAvatar().label
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning!"
            hour < 17 -> "Good afternoon!"
            else -> "Good evening!"
        }
    }

    val nextLesson = ChapterCatalog.chapters.asSequence()
        .flatMap { ch -> ch.lessons.asSequence().map { lesson -> ch to lesson } }
        .firstOrNull { (ch, lesson) ->
            lesson.id !in (chapterMap[ch.id]?.completedLessonIds.orEmpty())
        }?.second ?: ChapterCatalog.chapters.first().lessons.first()

    val todayTaskIds = remember(todayTasks) { todayTasks.map { it.taskId }.toSet() }
    val todayCompletedCount = completedTaskIds.intersect(todayTaskIds).size
    val dailyProgressPct = if (todayTasks.isNotEmpty()) {
        ((todayCompletedCount * 100) / todayTasks.size.coerceAtLeast(1)).coerceIn(0, 100)
    } else {
        ((completedLessons * 100) / totalLessons.coerceAtLeast(1)).coerceIn(0, 100)
    }
    val dailyProgressLabel = if (todayTasks.isNotEmpty()) {
        "${dailyProgressPct}% today"
    } else {
        "${dailyProgressPct}% course"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Screen 05: Greeting header + clickable circular avatar
        item {
            EditorialReveal(delayMillis = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.displayLarge,
                                color = c.ink
                            )
                            if (firstName != "Learner") {
                                Text(
                                    text = "Ready when you are, $firstName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Open profile",
                                    onClick = onNavigateToProfile
                                )
                                .testTag("home_profile_avatar")
                                .semantics { contentDescription = "Open profile, $avatarLabel avatar" },
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarArt(
                                avatarId = profile.avatarId,
                                displayName = profile.displayName,
                                sizeDp = 42.dp
                            )
                        }
                    }

                    // Scenic Morning Landscape Illustration
                    HomeScenicLandscapeArt()
                }
            }
        }

        // Screen 05: Your daily goal card (tapping opens next lesson)
        item {
            EditorialReveal(delayMillis = 70) {
                StudioCard(
                    containerColor = c.goldSoft,
                    borderColor = c.goldFill.copy(alpha = 0.85f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    onClick = { viewModel.openChapterLesson(nextLesson) },
                    modifier = Modifier.testTag("learn_start_learning_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Your daily goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.inkMuted
                            )
                            Text(
                                text = "${profile.dailyMinutes} min",
                                style = MaterialTheme.typography.headlineLarge,
                                color = c.ink
                            )
                            StudioProgressBar(
                                progress = dailyProgressPct / 100f,
                                fillColor = c.emeraldFill,
                                trackColor = c.card.copy(alpha = 0.72f),
                                height = 6.dp,
                                label = "Daily goal progress"
                            )
                            Text(
                                text = "$dailyProgressLabel · ${profile.streakDays}d streak · Next: ${nextLesson.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = SpeakXIcons.ChevronRight,
                            contentDescription = "Resume next lesson",
                            tint = c.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Screen 05: Continue learning -> Everyday Conversations card (lavender wash)
        item {
            EditorialReveal(delayMillis = 140) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Continue learning",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.ink
                    )
                    StudioCard(
                        containerColor = c.accentSoft,
                        borderColor = c.accentFill.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(14.dp),
                        onClick = onNavigateToLiveTab,
                        modifier = Modifier.testTag("home_continue_speaking_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CourseThumbArt(
                                variant = 0,
                                sizeDp = 64.dp,
                                useLavenderBg = true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Everyday Conversations",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.ink
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Speak with ${activeVoice.name} · ${profile.cefrEnum().code}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted
                                )
                            }
                            Icon(
                                imageVector = SpeakXIcons.ChevronRight,
                                contentDescription = "Open Everyday Conversations",
                                tint = c.ink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Optional placement check banner if not yet completed
        if (!profile.placementCompleted) {
            item {
                EditorialReveal(delayMillis = 200) {
                    StudioCard(
                        containerColor = c.goldSoft,
                        borderColor = c.goldInk.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(16.dp),
                        onClick = onOpenPlacementTest
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Check your CEFR level",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.ink
                                )
                                Text(
                                    text = "Take a 2-minute placement test for +100 XP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted
                                )
                            }
                            Icon(
                                imageVector = SpeakXIcons.ChevronRight,
                                contentDescription = "Open placement test",
                                tint = c.ink
                            )
                        }
                    }
                }
            }
        }

        // Below the fold: Daily Studio (Adaptive Plan, Smart Review, Word of the Day, Confidence Builder)
        item {
            EditorialReveal(delayMillis = 220) {
                StudioSectionHeader(
                    title = "Daily Studio",
                    subtitle = "$completedLessons of $totalLessons lessons completed",
                    trailing = {
                        StudioBadge(
                            text = "Browse Courses",
                            backgroundColor = c.inset,
                            contentColor = c.ink,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(SpeakXShape.pill)
                                .clickable(role = Role.Button) { onNavigateToToolkitModule(0) }
                        )
                    }
                )
            }
        }

        item {
            EditorialReveal(delayMillis = 280) {
                AdaptiveDailyPlanCard(
                    tasks = todayTasks,
                    completedIds = completedTaskIds,
                    isGenerating = adaptivePlanState.isGenerating,
                    error = adaptivePlanState.error,
                    onRefresh = { viewModel.refreshAdaptiveDailyPlan() },
                    onMarkDone = { task -> viewModel.markDailyPlanTaskDone(task) },
                    onLaunchTask = { task ->
                        when (task.taskType.uppercase()) {
                            "LESSON" -> viewModel.openChapterLessonById(task.targetId)
                            "REVIEW" -> viewModel.openSrsReviewOverlay()
                            "STORY" -> {
                                viewModel.openStoryById(task.targetId)
                                onNavigateToToolkitModule(1)
                            }
                            "POLISH" -> {
                                viewModel.setAiCoachSubMode(1)
                                onNavigateToToolkitModule(5)
                            }
                            else -> onNavigateToLiveTab()
                        }
                    }
                )
            }
        }

        item {
            EditorialReveal(delayMillis = 320) {
                StudioCard(
                    borderColor = if (dueSrsCount > 0) c.accentInk.copy(alpha = 0.45f) else c.hairline,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { viewModel.openSrsReviewOverlay() },
                    modifier = Modifier.testTag("learn_srs_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioBadge(
                                    text = "Smart review",
                                    backgroundColor = c.accentSoft,
                                    contentColor = c.accentInk
                                )
                                StudioBadge(
                                    text = if (dueSrsCount > 0) "$dueSrsCount Due now" else "All caught up",
                                    backgroundColor = if (dueSrsCount > 0) c.goldSoft else c.emeraldSoft,
                                    contentColor = if (dueSrsCount > 0) c.goldInk else c.emeraldInk
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (dueSrsCount > 0) {
                                    "Lock in $dueSrsCount due patterns before they fade"
                                } else {
                                    "Due reviews caught up · Tap to practice ahead or build your deck"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.ink
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Icon(SpeakXIcons.Layers, contentDescription = "Open Smart Review", tint = c.accentInk)
                    }
                }
            }
        }

        item {
            EditorialReveal(delayMillis = 360) {
                WordOfTheDayCard(
                    profile = profile,
                    state = wordOfDayState,
                    isSaved = wordOfDayState.word.id in savedWordIds || wordOfDayState.word.word.lowercase() in savedTermsLower,
                    activeAudioTag = activeAudioTag,
                    isSynthesizing = isSynthesizing,
                    isSpeaking = isSpeaking,
                    viewModel = viewModel
                )
            }
        }

        item {
            EditorialReveal(delayMillis = 380) {
                DailyConfidenceBuilderCard(
                    state = confidenceState,
                    isListening = isListening,
                    viewModel = viewModel
                )
            }
        }
    }
}
