package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChapterCatalog
import com.example.model.ChapterProgressRecord
import com.example.model.UserProfile
import com.example.ui.components.CourseThumbArt
import com.example.ui.components.EditorialReveal
import com.example.ui.components.SpeakXIcons
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel

private val ToolkitModules = listOf(
    "Courses",
    "Stories",
    "Vocabulary",
    "12 Tenses",
    "Review",
    "AI Coach",
    "Pronounce",
    "Idioms",
    "Slangs"
)

@Composable
fun ToolkitScreen(
    profile: UserProfile,
    viewModel: SpeakXViewModel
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
    val context = LocalContext.current
    val selectedModule by viewModel.toolkitModuleSelection.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val reminderPrefs by viewModel.reminderPreferences.collectAsStateWithLifecycle()
    val savedTermsLower = remember(savedWordsState) {
        (savedWordsState as? DataState.Success)?.data?.map { it.term.lowercase() }?.toSet().orEmpty()
    }

    val headerTitle = when (selectedModule) {
        0 -> "Courses"
        1 -> "Reading"
        2 -> "Vocabulary"
        3 -> "12 Tenses"
        4 -> "Smart Review"
        5 -> "AI Coach"
        6 -> "Pronunciation"
        7 -> "Idioms"
        else -> "Modern Slang"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Screen 06 Editorial Header + Bell Reminder Toggle
        EditorialReveal(delayMillis = 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.displayLarge,
                    color = c.ink
                )
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        viewModel.updateReminderSettings(
                            context = context,
                            enabled = true,
                            hour = reminderPrefs.hour,
                            minute = reminderPrefs.minute
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Allow notifications in system settings to get daily reminders.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                IconButton(
                    onClick = {
                        val enableNext = !reminderPrefs.enabled
                        if (enableNext && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.updateReminderSettings(
                                    context = context,
                                    enabled = true,
                                    hour = reminderPrefs.hour,
                                    minute = reminderPrefs.minute
                                )
                            } else {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            viewModel.updateReminderSettings(
                                context = context,
                                enabled = enableNext,
                                hour = reminderPrefs.hour,
                                minute = reminderPrefs.minute
                            )
                        }
                    },
                    modifier = Modifier.testTag("learn_bell_reminder")
                ) {
                    Icon(
                        imageVector = SpeakXIcons.Bell,
                        contentDescription = if (reminderPrefs.enabled) "Daily reminder active, tap to pause" else "Enable daily study reminder",
                        tint = if (reminderPrefs.enabled) c.accentInk else c.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Clean Horizontal Studio Tool Switcher (Tucked secondary modules)
        EditorialReveal(delayMillis = 60) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ToolkitModules.indices.toList(), contentType = { "module" }) { idx ->
                    StudioChip(
                        label = ToolkitModules[idx],
                        selected = selectedModule == idx,
                        onClick = { viewModel.selectToolkitModule(idx) },
                        selectedContainerColor = c.primaryActionBg,
                        selectedContentColor = c.primaryActionFg,
                        testTagName = "toolkit_tab_$idx"
                    )
                }
            }
        }

        val reducedMotion = prefersReducedMotion()
        AnimatedContent(
            targetState = selectedModule,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                } else {
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 28 })
                        .togetherWith(fadeOut(tween(150, easing = FastOutSlowInEasing)))
                }
            },
            label = "toolkitModuleTransition"
        ) { modIdx ->
            when (modIdx) {
                0 -> ToolkitCoursesModule(viewModel = viewModel)
                1 -> ToolkitReadingStoriesModule(profile = profile, viewModel = viewModel)
                2 -> SmartDictionaryModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                3 -> TensesInteractiveLabModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                4 -> ToolkitSrsDeckModule(viewModel = viewModel)
                5 -> ToolkitAiCoachModule(profile = profile, viewModel = viewModel)
                6 -> ToolkitPronunciationModule(profile = profile, viewModel = viewModel)
                7 -> ToolkitIdiomsModule(profile = profile, savedTermsLower = savedTermsLower, viewModel = viewModel)
                else -> ToolkitSlangsModule(savedTermsLower = savedTermsLower, viewModel = viewModel)
            }
        }
    }
}

/** Screen 06: Courses — Clean level filters + ochre illustrated course cards + expandable lessons. */
@Composable
private fun ToolkitCoursesModule(
    viewModel: SpeakXViewModel
) {
    val c = MaterialTheme.speakX
    val chapterProgressState by viewModel.chapterProgressState.collectAsStateWithLifecycle()
    val chapterMap: Map<String, ChapterProgressRecord> =
        (chapterProgressState as? DataState.Success)?.data?.associateBy { it.chapterId }.orEmpty()

    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var expandedChapterId by rememberSaveable { mutableStateOf("") }

    val filteredChapters = remember(selectedFilter) {
        when (selectedFilter) {
            "Beginner" -> ChapterCatalog.chapters.filter {
                it.cefrRange.contains("A1", ignoreCase = true) || it.cefrRange.contains("A2", ignoreCase = true)
            }
            "Intermediate" -> ChapterCatalog.chapters.filter {
                it.cefrRange.contains("B1", ignoreCase = true) ||
                    it.cefrRange.contains("B2", ignoreCase = true) ||
                    it.cefrRange.contains("C1", ignoreCase = true)
            }
            else -> ChapterCatalog.chapters
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EditorialReveal(delayMillis = 90) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Beginner", "Intermediate").forEach { filter ->
                        StudioChip(
                            label = filter,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            selectedContainerColor = c.primaryActionBg,
                            selectedContentColor = c.primaryActionFg,
                            testTagName = "courses_filter_${filter.lowercase()}"
                        )
                    }
                }
            }
        }

        if (chapterProgressState is DataState.Error) {
            item {
                StudioErrorBanner(message = (chapterProgressState as DataState.Error).message)
            }
        }

        itemsIndexed(
            items = filteredChapters,
            key = { _, ch -> ch.id },
            contentType = { _, _ -> "course_chapter" }
        ) { idx, chapter ->
            val doneIds = chapterMap[chapter.id]?.completedLessonIds.orEmpty().toSet()
            val doneCount = chapter.lessons.count { it.id in doneIds }
            val isExpanded = expandedChapterId == chapter.id
            val progress = doneCount.toFloat() / chapter.lessons.size.coerceAtLeast(1)

            EditorialReveal(delayMillis = (idx * 65).coerceAtMost(325)) {
                StudioCard(
                    containerColor = if (c.isDark) c.card else c.goldSoft.copy(alpha = 0.52f),
                    contentPadding = PaddingValues(14.dp),
                    borderColor = if (isExpanded) c.accentInk.copy(alpha = 0.45f) else c.goldFill.copy(alpha = 0.65f),
                    modifier = Modifier.testTag("chapter_card_${chapter.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpeakXShape.field)
                            .clickable {
                                expandedChapterId = if (isExpanded) "" else chapter.id
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CourseThumbArt(
                            variant = idx,
                            sizeDp = 64.dp,
                            useLavenderBg = false
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            StudioBadge(
                                text = chapter.cefrRange,
                                backgroundColor = if (c.isDark) c.inset else c.card.copy(alpha = 0.85f),
                                contentColor = c.ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "$doneCount of ${chapter.lessons.size} lessons complete",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            StudioProgressBar(
                                progress = progress,
                                fillColor = c.emeraldFill,
                                trackColor = if (c.isDark) c.inset else c.card.copy(alpha = 0.72f),
                                height = 5.dp,
                                label = "${chapter.title} progress"
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) SpeakXIcons.ExpandLess else SpeakXIcons.ChevronRight,
                            contentDescription = if (isExpanded) "Collapse course" else "Expand course lessons",
                            tint = c.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = c.hairline)
                            Text(
                                text = chapter.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                            chapter.lessons.forEach { lesson ->
                                val done = lesson.id in doneIds
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SpeakXShape.field)
                                        .clickable { viewModel.openChapterLesson(lesson) }
                                        .testTag("lesson_item_${lesson.id}"),
                                    shape = SpeakXShape.field,
                                    color = if (done) c.emeraldSoft else c.inset,
                                    border = BorderStroke(1.dp, if (done) c.emeraldInk.copy(alpha = 0.3f) else c.hairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (done) c.emeraldFill else c.card),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(SpeakXIcons.CheckCircle, contentDescription = "Completed", tint = c.onEmerald, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text("${lesson.orderNumber}", style = MaterialTheme.typography.labelMedium, color = c.ink)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                            Text(
                                                "${lesson.register.shortLabel} · ${lesson.estimatedMinutes} min · +${lesson.xpReward} XP",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.inkMuted
                                            )
                                        }
                                        Icon(SpeakXIcons.ChevronRight, contentDescription = "Start lesson", tint = c.inkMuted)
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
