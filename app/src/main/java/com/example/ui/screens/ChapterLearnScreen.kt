package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChapterCatalog
import com.example.model.ChapterProgressRecord
import com.example.model.CourseChapter
import com.example.model.DailyTaskItem
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.ui.components.AnimatedChapterEmblem
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.AudioPlayPill
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.ConfidenceRingBadge
import com.example.ui.components.EditorialHeroArtwork
import com.example.ui.components.EditorialReveal
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.PlumFill
import com.example.ui.theme.EmeraldFill
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.NightHairline
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.LavenderDeep
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.PlumSoft
import com.example.ui.theme.RoseFill
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LavenderFill
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.NightInset
import com.example.ui.theme.NightCard
import com.example.ui.theme.GoldFill
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay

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

    val chapterProgressState by viewModel.chapterProgressState.collectAsStateWithLifecycle()
    val savedWordsState by viewModel.savedWordsState.collectAsStateWithLifecycle()
    val dailyTasksState by viewModel.dailyTasksState.collectAsStateWithLifecycle()
    val adaptivePlanState by viewModel.adaptivePlanState.collectAsStateWithLifecycle()
    val srsCardsState by viewModel.srsCardsState.collectAsStateWithLifecycle()
    val wordOfDayState by viewModel.wordOfDayState.collectAsStateWithLifecycle()
    val confidenceState by viewModel.confidenceState.collectAsStateWithLifecycle()
    val confidenceIndex by viewModel.confidenceIndex.collectAsStateWithLifecycle()
    val activeVoice by viewModel.activeVoice.collectAsStateWithLifecycle()

    val activeAudioTag by viewModel.voiceController.activeAudioTag.collectAsStateWithLifecycle()
    val isSynthesizing by viewModel.voiceController.isSynthesizing.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()

    val allSrsCards = (srsCardsState as? DataState.Success)?.data.orEmpty()
    val nowMs = System.currentTimeMillis()
    val dueSrsCount = allSrsCards.count { it.dueEpochMs <= nowMs }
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

    // Auto-expand the first incomplete chapter so learners start right where they left off
    val defaultOpenChapter = remember(chapterMap) {
        ChapterCatalog.chapters.firstOrNull { ch ->
            val done = chapterMap[ch.id]?.completedLessonIds?.size ?: 0
            done < ch.lessons.size
        }?.id ?: ChapterCatalog.chapters.first().id
    }
    var expandedChapterId by remember(defaultOpenChapter) { mutableStateOf(defaultOpenChapter) }

    val firstName = profile.displayName.substringBefore(" ").ifBlank { "Learner" }

    // Hero CTA target: the first lesson the learner has not completed yet.
    val nextLesson = ChapterCatalog.chapters.asSequence()
        .flatMap { ch -> ch.lessons.asSequence().map { lesson -> ch to lesson } }
        .firstOrNull { (ch, lesson) ->
            lesson.id !in (chapterMap[ch.id]?.completedLessonIds.orEmpty())
        }?.second

    val dailyProgressPct = if (todayTasks.isNotEmpty()) {
        (completedTaskIds.size * 100) / todayTasks.size.coerceAtLeast(1)
    } else {
        (completedLessons * 100) / totalLessons.coerceAtLeast(1)
    }

    // Explore Courses filter for the mastery path below (the mockup's course chips).
    var courseFilter by remember { mutableStateOf<String?>(null) }
    val courseChapters = if (courseFilter == null) {
        ChapterCatalog.chapters
    } else {
        ChapterCatalog.chapters.filter { it.category == courseFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Editorial hero — "Learn English with Confidence."
        item {
            EditorialReveal {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_learn_banner),
                        contentDescription = "Editorial illustration of a learner listening calmly with headphones",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(322.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(322.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        NightCanvas.copy(alpha = 0.94f),
                                        NightCanvas.copy(alpha = 0.62f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 24.dp)
                    ) {
                        Text(
                            text = "Good to see you, $firstName",
                            style = MaterialTheme.typography.labelMedium,
                            color = LavenderInk
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Learn English with",
                            style = MaterialTheme.typography.displayLarge,
                            color = IvoryInk
                        )
                        Text(
                            text = "Confidence.",
                            style = MaterialTheme.typography.displayLarge.copy(fontStyle = FontStyle.Italic),
                            color = LavenderInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Practice. Improve. Speak.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = IvoryMuted
                        )
                        Spacer(Modifier.height(18.dp))
                        StudioButton(
                            text = "Start Learning",
                            onClick = { nextLesson?.let { viewModel.openChapterLesson(it) } },
                            containerColor = IvoryPaper,
                            contentColor = NightCard,
                            icon = Icons.Default.PlayArrow,
                            modifier = Modifier.widthIn(max = 212.dp),
                            testTagName = "learn_start_learning_button"
                        )
                    }
                }
            }
        }

        // 2. Your Learning Journey — daily ring, streak and XP
        item {
            StudioCard(
                role = SurfaceRole.CARD,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your Learning Journey",
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryInk
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateToProfile() }
                            .padding(4.dp)
                    ) {
                        Text("See All", style = MaterialTheme.typography.labelMedium, color = LavenderInk)
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open your full stats in Profile",
                            tint = LavenderInk,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConfidenceRingBadge(
                        percent = dailyProgressPct,
                        sizeDp = 74.dp,
                        ringColor = LavenderFill,
                        trackColor = NightInset,
                        textColor = IvoryInk
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Goal", style = MaterialTheme.typography.titleMedium, color = IvoryInk)
                        Text(
                            "Practice for ${profile.dailyMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        StudioProgressBar(
                            progress = dailyProgressPct / 100f,
                            fillColor = LavenderFill,
                            trackColor = NightInset,
                            height = 5.dp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = "Current streak",
                            tint = GoldFill,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            "${profile.streakDays}",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryInk
                        )
                        Text("day streak", style = MaterialTheme.typography.labelSmall, color = IvoryMuted)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = NightHairline)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioBadge("${profile.totalXp} XP", backgroundColor = EmeraldSoft, contentColor = EmeraldFill)
                    StudioBadge("CEFR ${profile.cefrLevel}", backgroundColor = LavenderSoft, contentColor = LavenderInk)
                    StudioBadge(
                        "$completedLessons of $totalLessons lessons",
                        backgroundColor = NightInset,
                        contentColor = IvoryMuted
                    )
                }
            }
        }

        // 3. Explore Courses — filter chips for the mastery path
        item {
            StudioSectionHeader(
                title = "Explore Courses",
                subtitle = "Filter your mastery path by skill"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioChip(label = "All", selected = courseFilter == null, onClick = { courseFilter = null })
                listOf("Conversation", "Grammar", "Vocabulary").forEach { cat ->
                    StudioChip(
                        label = cat,
                        selected = courseFilter == cat,
                        onClick = { courseFilter = if (courseFilter == cat) null else cat }
                    )
                }
            }
        }

        // 3B. Signature shortcut card — Everyday Conversations
        item {
            StudioCard(
                role = SurfaceRole.CARD,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = onNavigateToLiveTab
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LavenderSoft,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = null,
                                tint = LavenderFill,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Everyday Conversations",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryInk
                        )
                        Text(
                            "Speak naturally in real-life situations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryMuted
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Start an everyday conversation",
                        tint = IvoryMuted
                    )
                }
            }
        }

        // 4. Mastery path — the chapter courses (filtered by the Explore chips)
        item {
            StudioSectionHeader(
                title = "Your Mastery Path",
                subtitle = "6 structured chapters built on proven adult fluency methods",
                trailing = {
                    StudioBadge(
                        text = "${((completedLessons * 100) / totalLessons.coerceAtLeast(1))}%",
                        backgroundColor = EmeraldSoft,
                        contentColor = EmeraldFill
                    )
                }
            )
        }

        if (chapterProgressState is DataState.Error) {
            item {
                StudioErrorBanner(message = (chapterProgressState as DataState.Error).message)
            }
        }

        items(courseChapters, key = { it.id }, contentType = { "chapter" }) { chapter ->
            val record = chapterMap[chapter.id]
            val doneIds = record?.completedLessonIds.orEmpty().toSet()
            val isExpanded = expandedChapterId == chapter.id

            ChapterRoadmapCard(
                chapter = chapter,
                completedLessonIds = doneIds,
                expanded = isExpanded,
                onToggleExpand = {
                    expandedChapterId = if (isExpanded) "" else chapter.id
                },
                onOpenLesson = { lesson ->
                    viewModel.openChapterLesson(lesson)
                }
            )
        }

        // 5. Daily Studio — adaptive plan, smart review, today's spotlight
        item {
            StudioSectionHeader(
                title = "Daily Studio",
                subtitle = "Your adaptive plan, smart review and today's practice"
            )
        }

        item {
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
                            onNavigateToToolkitModule(0) // Stories studio
                        }
                        "POLISH" -> {
                            viewModel.setAiCoachSubMode(1)
                            onNavigateToToolkitModule(1) // AI Coach -> Polish Writing
                        }
                        else -> onNavigateToLiveTab()
                    }
                }
            )
        }

        item {
            StudioCard(
                containerColor = NightCard,
                borderColor = if (dueSrsCount > 0) LavenderInk.copy(alpha = 0.45f) else NightHairline,
                cornerRadius = 18.dp,
                elevation = 0.dp,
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
                                text = "Smart review \u00b7 SM-2",
                                backgroundColor = LavenderSoft,
                                contentColor = LavenderInk
                            )
                            StudioBadge(
                                text = if (dueSrsCount > 0) "$dueSrsCount DUE NOW" else "${allSrsCards.size} SAVED",
                                backgroundColor = if (dueSrsCount > 0) GoldSoft else EmeraldSoft,
                                contentColor = if (dueSrsCount > 0) GoldFill else EmeraldFill
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (dueSrsCount > 0) {
                                "Lock in $dueSrsCount due patterns before they fade"
                            } else if (allSrsCards.isEmpty()) {
                                "Spaced-repetition deck auto-builds from lessons & stories"
                            } else {
                                "All caught up \u00b7 Tap to practice ${allSrsCards.size} saved cards"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryInk
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.Layers, contentDescription = "Open Smart Review", tint = LavenderInk)
                }
            }
        }

        item {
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

        item {
            DailyConfidenceBuilderCard(
                state = confidenceState,
                isListening = isListening,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun WordOfTheDayCard(
    profile: UserProfile,
    state: com.example.viewmodel.WordOfDayUiState,
    isSaved: Boolean,
    activeAudioTag: String?,
    isSynthesizing: Boolean,
    isSpeaking: Boolean,
    viewModel: SpeakXViewModel
) {
    val word = state.word
    var showTryBox by remember(word.id) { mutableStateOf(false) }
    var userSentence by remember(word.id) { mutableStateOf("") }

    val wordTag = "wotd_word_${word.id}"
    val exTag = "wotd_ex_${word.id}"

    val localMeaning = when (profile.explanationLangEnum()) {
        ExplanationLanguage.ENGLISH -> word.meaningEnglish
        ExplanationLanguage.HINDI -> word.meaningHindi
        else -> word.meaningHinglish
    }

    StudioCard(
        cornerRadius = 18.dp,) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioBadge(
                    text = "Word of the day",
                    backgroundColor = GoldSoft,
                    contentColor = GoldFill
                )
                StudioBadge(
                    text = word.registerTag,
                    backgroundColor = LavenderSoft,
                    contentColor = LavenderInk
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(-1) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("wotd_prev_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous word", tint = IvoryMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(1) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("wotd_next_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next word", tint = IvoryMuted, modifier = Modifier.size(18.dp))
                }
                BookmarkIconButton(
                    saved = isSaved,
                    onClick = {
                        viewModel.toggleSavedWord(
                            wordId = word.id,
                            term = word.word,
                            category = "WORD",
                            phonetic = word.ipa,
                            meaning = word.meaningEnglish,
                            example = word.exampleSentence
                        )
                    },
                    testTagName = "wotd_bookmark_button"
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = word.word,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryInk
                )
                Text(
                    text = "${word.ipa}  ·  ${word.partOfSpeech}",
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryMuted
                )
            }
            AudioPlayPill(
                label = "Hear",
                isLoading = activeAudioTag == wordTag && isSynthesizing,
                isPlaying = activeAudioTag == wordTag && isSpeaking,
                onClick = {
                    if (activeAudioTag == wordTag && (isSpeaking || isSynthesizing)) {
                        viewModel.voiceController.stopSpeaking()
                    } else {
                        viewModel.speakWithProfile("${word.word}. ${word.exampleSentence}", audioTag = wordTag)
                    }
                },
                testTagName = "wotd_play_audio"
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = word.meaningEnglish,
            style = MaterialTheme.typography.bodyLarge,
            color = IvoryInk
        )
        if (profile.explanationLangEnum() != ExplanationLanguage.ENGLISH) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = localMeaning,
                style = MaterialTheme.typography.bodySmall,
                color = LavenderInk
            )
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NightInset.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, NightHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("In context", style = MaterialTheme.typography.labelSmall, color = IvoryMuted)
                    Spacer(Modifier.height(3.dp))
                    Text("\"${word.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = IvoryInk)
                    Spacer(Modifier.height(4.dp))
                    Text(word.synonymTip, style = MaterialTheme.typography.bodySmall, color = IvoryMuted)
                }
                Spacer(Modifier.width(8.dp))
                AudioPlayPill(
                    label = "",
                    isLoading = activeAudioTag == exTag && isSynthesizing,
                    isPlaying = activeAudioTag == exTag && isSpeaking,
                    onClick = {
                        if (activeAudioTag == exTag && (isSpeaking || isSynthesizing)) {
                            viewModel.voiceController.stopSpeaking()
                        } else {
                            viewModel.speakWithProfile(word.exampleSentence, audioTag = exTag)
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        StudioButton(
            text = if (showTryBox) "Hide Sentence Practice" else "Use '${word.word}' in a Sentence (+30 XP)",
            onClick = { showTryBox = !showTryBox },
            containerColor = if (showTryBox) NightInset else LavenderSoft,
            contentColor = if (showTryBox) IvoryInk else LavenderInk,
            borderColor = if (showTryBox) NightHairline else LavenderInk.copy(alpha = 0.22f),
            icon = Icons.Default.AutoAwesome,
            testTagName = "wotd_try_sentence_toggle"
        )

        AnimatedVisibility(visible = showTryBox) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioTextField(
                    value = userSentence,
                    onValueChange = { userSentence = it },
                    placeholder = "Write your own sentence using '${word.word}'...",
                    minLines = 2,
                    modifier = Modifier.testTag("wotd_sentence_input")
                )
                StudioButton(
                    text = if (state.isGradingUsage) "Gemini Checking..." else "Check My Sentence",
                    onClick = { viewModel.testWordOfTheDaySentence(userSentence) },
                    loading = state.isGradingUsage,
                    enabled = userSentence.isNotBlank() && !state.isGradingUsage,
                    containerColor = LavenderInk,
                    testTagName = "wotd_sentence_submit"
                )
                if (state.error != null) {
                    StudioErrorBanner(message = state.error)
                }
                val res = state.usageResult
                if (res != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldFill.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            StudioBadge("USAGE SCORE · ${res.score}/100", backgroundColor = EmeraldFill, contentColor = NightCard)
                            Spacer(Modifier.height(6.dp))
                            Text("Natural upgrade: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                            Spacer(Modifier.height(3.dp))
                            Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = IvoryMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyConfidenceBuilderCard(
    state: com.example.viewmodel.ConfidenceUiState,
    isListening: Boolean,
    viewModel: SpeakXViewModel
) {
    val context = LocalContext.current
    val challenge = state.challenge

    var attemptText by remember(challenge.id) { mutableStateOf("") }
    var elapsedSec by remember(challenge.id) { mutableIntStateOf(0) }
    var timerRunning by remember(challenge.id) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, challenge.id) {
        while (timerRunning && elapsedSec < challenge.targetSeconds) {
            delay(1000L)
            elapsedSec++
        }
        if (elapsedSec >= challenge.targetSeconds) {
            timerRunning = false
            if (isListening) viewModel.voiceController.stopListening()
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            timerRunning = true
            viewModel.voiceController.startListening("en-IN") { heard ->
                attemptText = if (attemptText.isBlank()) heard else "$attemptText $heard"
                timerRunning = false
            }
        }
    }

    StudioCard(
        cornerRadius = 18.dp,) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioBadge(
                    text = "60s CONFIDENCE BUILDER",
                    backgroundColor = EmeraldSoft,
                    contentColor = EmeraldFill
                )
                StudioBadge(
                    text = "+${challenge.xpReward} XP",
                    backgroundColor = NightInset,
                    contentColor = IvoryInk
                )
            }
            IconButton(
                onClick = { viewModel.nextConfidenceChallenge() },
                modifier = Modifier
                    .size(36.dp)
                    .testTag("confidence_next_prompt")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Next confidence challenge", tint = IvoryMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = challenge.title,
            style = MaterialTheme.typography.titleLarge,
            color = IvoryInk
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = challenge.prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = IvoryInk
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = LavenderSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = challenge.starterHint,
                style = MaterialTheme.typography.bodySmall,
                color = LavenderInk,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioButton(
                text = if (isListening) "Listening (${challenge.targetSeconds - elapsedSec}s) · Stop" else "Speak Without Pausing",
                onClick = {
                    if (isListening) {
                        viewModel.voiceController.stopListening()
                        timerRunning = false
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            timerRunning = true
                            viewModel.voiceController.startListening("en-IN") { heard ->
                                attemptText = if (attemptText.isBlank()) heard else "$attemptText $heard"
                                timerRunning = false
                            }
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                containerColor = if (isListening) RoseFill else EmeraldFill,
                icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                modifier = Modifier.weight(1f),
                testTagName = "confidence_mic_button"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightInset,
                border = BorderStroke(1.dp, NightHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = IvoryInk, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${elapsedSec}s", style = MaterialTheme.typography.labelMedium, color = IvoryInk)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        StudioTextField(
            value = attemptText,
            onValueChange = { attemptText = it },
            placeholder = "Your spoken speech appears here (or type 2–3 confident sentences)...",
            minLines = 2,
            modifier = Modifier.testTag("confidence_text_input")
        )
        Spacer(Modifier.height(10.dp))
        StudioButton(
            text = if (state.isGrading) "Scoring Confidence & Flow..." else "Get Confidence Score",
            onClick = {
                timerRunning = false
                viewModel.submitConfidenceAttempt(attemptText, elapsedSec.coerceAtLeast(15))
            },
            loading = state.isGrading,
            enabled = attemptText.isNotBlank() && !state.isGrading,
            containerColor = IvoryInk,
            testTagName = "confidence_submit_button"
        )

        if (state.error != null) {
            Spacer(Modifier.height(8.dp))
            StudioErrorBanner(message = state.error)
        }

        val res = state.result
        if (res != null) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldSoft,
                border = BorderStroke(1.dp, EmeraldFill.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioBadge("CONFIDENCE ${res.confidenceScore}/100", backgroundColor = EmeraldFill, contentColor = NightCard)
                        StudioBadge("CLARITY ${res.clarityScore}/100", backgroundColor = LavenderInk, contentColor = NightCard)
                    }
                    Text(res.encouragement, style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                    Text(res.flowNote, style = MaterialTheme.typography.bodySmall, color = IvoryInk)
                    Text("Hesitation tip: ${res.fillerOrHesitationTip}", style = MaterialTheme.typography.bodySmall, color = IvoryMuted)
                    Surface(shape = RoundedCornerShape(10.dp), color = NightCard) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Power line upgrade", style = MaterialTheme.typography.labelSmall, color = LavenderInk)
                            Text("\"${res.upgradedPowerLine}\"", style = MaterialTheme.typography.bodyMedium, color = IvoryInk)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterRoadmapCard(
    chapter: CourseChapter,
    completedLessonIds: Set<String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenLesson: (com.example.model.ChapterLesson) -> Unit
) {
    val doneCount = chapter.lessons.count { it.id in completedLessonIds }
    val allDone = doneCount == chapter.lessons.size
    val progress = doneCount.toFloat() / chapter.lessons.size.coerceAtLeast(1)

    val (accentBg, accentFg) = when (chapter.number) {
        1 -> EmeraldSoft to EmeraldFill
        2 -> LavenderSoft to LavenderInk
        3 -> GoldSoft to GoldFill
        4 -> PlumSoft to PlumFill
        5 -> LavenderSoft to LavenderDeep
        else -> EmeraldSoft to IvoryInk
    }

    StudioCard(
        containerColor = NightCard,
        borderColor = if (expanded) LavenderInk.copy(alpha = 0.45f) else NightHairline,
        cornerRadius = 18.dp,
        elevation = if (expanded) 2.dp else 1.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("chapter_card_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (allDone) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(EmeraldFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Chapter completed", tint = NightCard)
                }
            } else {
                AnimatedChapterEmblem(
                    chapterNumber = chapter.number,
                    active = expanded,
                    sizeDp = 46.dp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioBadge(chapter.cefrRange, backgroundColor = accentBg, contentColor = accentFg)
                    StudioBadge(chapter.methodTag, backgroundColor = NightInset, contentColor = IvoryMuted)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryInk
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryMuted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse chapter" else "Expand chapter",
                tint = IvoryMuted
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioProgressBar(
                progress = progress,
                fillColor = if (allDone) EmeraldFill else LavenderInk,
                height = 6.dp,
                label = "${chapter.title} progress",
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$doneCount/${chapter.lessons.size} done",
                style = MaterialTheme.typography.labelSmall,
                color = if (allDone) EmeraldFill else IvoryMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = NightHairline)
                Spacer(Modifier.height(4.dp))
                chapter.lessons.forEach { lesson ->
                    val done = lesson.id in completedLessonIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenLesson(lesson) }
                            .testTag("lesson_item_${lesson.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) EmeraldSoft.copy(alpha = 0.65f) else NightInset.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (done) EmeraldFill.copy(alpha = 0.3f) else NightHairline)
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
                                    .background(if (done) EmeraldFill else NightCard),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = NightCard, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("${lesson.orderNumber}", style = MaterialTheme.typography.labelMedium, color = IvoryInk)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                                Text(
                                    "${lesson.register.shortLabel} · ${lesson.estimatedMinutes} min · +${lesson.xpReward} XP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryMuted
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open lesson", tint = IvoryMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveDailyPlanCard(
    tasks: List<DailyTaskItem>,
    completedIds: Set<String>,
    isGenerating: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onMarkDone: (DailyTaskItem) -> Unit,
    onLaunchTask: (DailyTaskItem) -> Unit
) {
    val doneCount = tasks.count { it.taskId in completedIds }

    StudioCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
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
                    StudioBadge(
                        text = "Adaptive daily plan",
                        backgroundColor = LavenderSoft,
                        contentColor = LavenderInk
                    )
                    if (tasks.isNotEmpty()) {
                        StudioBadge(
                            text = "$doneCount/${tasks.size} DONE",
                            backgroundColor = EmeraldSoft,
                            contentColor = EmeraldFill
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Today's Weak-Spot Workout",
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryInk
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isGenerating,
                modifier = Modifier.testTag("adaptive_plan_refresh")
            ) {
                if (isGenerating) {
                    AnthropicSparkMark(sizeDp = 22.dp, tint = LavenderInk, animate = true)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh adaptive study plan", tint = LavenderInk)
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            StudioErrorBanner(message = error, onRetry = onRefresh)
        }

        if (isGenerating) {
            Spacer(Modifier.height(12.dp))
            WarmParchmentShimmer(lineFractions = listOf(0.45f, 0.94f, 0.78f))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Analyzing your chapters, due cards, and weak spots...",
                style = MaterialTheme.typography.labelSmall,
                color = IvoryMuted
            )
        } else if (tasks.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Generate a personalized 3-step workout combining your next SuperFluency lesson, due review cards, stories, and weak spots.",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryMuted
            )
            Spacer(Modifier.height(12.dp))
            StudioButton(
                text = "Generate Today's Adaptive Plan",
                onClick = onRefresh,
                loading = false,
                containerColor = IvoryInk,
                contentColor = NightCard,
                icon = Icons.Default.AutoAwesome,
                testTagName = "adaptive_plan_generate_button"
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.forEach { task ->
                    val done = task.taskId in completedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onLaunchTask(task) }
                            .testTag("adaptive_task_${task.taskId}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) EmeraldSoft.copy(alpha = 0.6f) else NightInset.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (done) EmeraldFill.copy(alpha = 0.3f) else NightHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = { onMarkDone(task) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                    contentDescription = if (done) "Completed" else "Start ${task.title}",
                                    tint = if (done) EmeraldFill else LavenderInk
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioBadge(
                                        text = task.taskType,
                                        backgroundColor = NightCard,
                                        contentColor = LavenderInk
                                    )
                                    Text("+${task.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = IvoryMuted)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(task.title, style = MaterialTheme.typography.titleSmall, color = IvoryInk)
                                if (task.subtitle.isNotBlank()) {
                                    Text(task.subtitle, style = MaterialTheme.typography.bodySmall, color = IvoryMuted)
                                }
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = "Launch task", tint = IvoryMuted)
                        }
                    }
                }
            }
        }
    }
}

