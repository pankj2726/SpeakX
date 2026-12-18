package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.components.ConversationCoffeeArt
import com.example.ui.components.EditorialReveal
import com.example.ui.components.HomeHeadphoneLearnerArt
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioTextField
import com.example.ui.components.WarmParchmentShimmer
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.viewmodel.DataState
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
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

    val defaultOpenChapter = remember(chapterMap) {
        ChapterCatalog.chapters.firstOrNull { ch ->
            val done = chapterMap[ch.id]?.completedLessonIds?.size ?: 0
            done < ch.lessons.size
        }?.id ?: ChapterCatalog.chapters.first().id
    }
    var expandedChapterId by remember(defaultOpenChapter) { mutableStateOf(defaultOpenChapter) }

    val firstName = profile.displayName.substringBefore(" ").ifBlank { "Learner" }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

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

    var courseFilter by remember { mutableStateOf<String?>(null) }
    val courseChapters = if (courseFilter == null) {
        ChapterCatalog.chapters
    } else {
        ChapterCatalog.chapters.filter { it.category == courseFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Editorial Greeting + Hand-Drawn Learner Art (Screen 01)
        item {
            EditorialReveal {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$greeting,\n$firstName!",
                                style = MaterialTheme.typography.displayLarge,
                                color = c.ink
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Keep your English flow with a short session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.inkMuted
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        HomeHeadphoneLearnerArt(sizeDp = 128.dp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioButton(
                            text = "Start Learning",
                            onClick = { nextLesson?.let { viewModel.openChapterLesson(it) } },
                            containerColor = c.primaryActionBg,
                            contentColor = c.primaryActionFg,
                            icon = Icons.Default.PlayArrow,
                            modifier = Modifier.weight(1f),
                            testTagName = "learn_start_learning_button"
                        )
                        if (!profile.placementCompleted) {
                            StudioChip(
                                label = "Placement",
                                selected = false,
                                onClick = onOpenPlacementTest
                            )
                        }
                    }
                }
            }
        }

        // 2. Clean Daily Goal Card (Ring + Minutes + Streak)
        item {
            StudioCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConfidenceRingBadge(
                        percent = dailyProgressPct,
                        sizeDp = 70.dp,
                        ringColor = c.accentFill,
                        trackColor = c.inset,
                        textColor = c.ink
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Goal", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            "Practice for ${profile.dailyMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        StudioProgressBar(
                            progress = dailyProgressPct / 100f,
                            fillColor = c.accentFill,
                            trackColor = c.inset,
                            height = 6.dp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(SpeakXShape.chip)
                            .clickable { onNavigateToProfile() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = "Current streak",
                            tint = c.goldFill,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            "${profile.streakDays}",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.ink
                        )
                        Text("streak", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    }
                }
            }
        }

        // 3. Recommended for you -> Everyday Conversations card (Screen 01)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Recommended for you",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
                StudioCard(
                    contentPadding = PaddingValues(14.dp),
                    onClick = onNavigateToLiveTab
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ConversationCoffeeArt(sizeDp = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Everyday Conversations",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            Text(
                                text = "A real-life speaking practice",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = c.accentFill,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Start everyday conversation",
                                    onClick = onNavigateToLiveTab
                                )
                                .semantics { contentDescription = "Start everyday conversation" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = c.onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Explore Courses
        item {
            StudioSectionHeader(
                title = "Explore Courses",
                subtitle = "$completedLessons of $totalLessons lessons complete",
                trailing = {
                    StudioBadge(
                        text = "${((completedLessons * 100) / totalLessons.coerceAtLeast(1))}%",
                        backgroundColor = c.emeraldSoft,
                        contentColor = c.emeraldInk
                    )
                }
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

        // 5. Daily Studio — adaptive plan, smart review, word of the day, confidence builder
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
                            onNavigateToToolkitModule(0)
                        }
                        "POLISH" -> {
                            viewModel.setAiCoachSubMode(1)
                            onNavigateToToolkitModule(1)
                        }
                        else -> onNavigateToLiveTab()
                    }
                }
            )
        }

        item {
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
                                text = "Smart review · SM-2",
                                backgroundColor = c.accentSoft,
                                contentColor = c.accentInk
                            )
                            StudioBadge(
                                text = if (dueSrsCount > 0) "$dueSrsCount Due now" else "${allSrsCards.size} Saved",
                                backgroundColor = if (dueSrsCount > 0) c.goldSoft else c.emeraldSoft,
                                contentColor = if (dueSrsCount > 0) c.goldInk else c.emeraldInk
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (dueSrsCount > 0) {
                                "Lock in $dueSrsCount due patterns before they fade"
                            } else if (allSrsCards.isEmpty()) {
                                "Spaced-repetition deck builds from lessons and stories"
                            } else {
                                "All caught up · Tap to practice ${allSrsCards.size} saved cards"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.ink
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.Layers, contentDescription = "Open Smart Review", tint = c.accentInk)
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
    val c = MaterialTheme.speakX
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

    StudioCard {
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
                    backgroundColor = c.goldSoft,
                    contentColor = c.goldInk
                )
                StudioBadge(
                    text = word.registerTag,
                    backgroundColor = c.accentSoft,
                    contentColor = c.accentInk
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(-1) },
                    modifier = Modifier.testTag("wotd_prev_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous word", tint = c.inkMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { viewModel.stepWordOfTheDay(1) },
                    modifier = Modifier.testTag("wotd_next_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next word", tint = c.inkMuted, modifier = Modifier.size(18.dp))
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
                    color = c.ink
                )
                Text(
                    text = "${word.ipa}  ·  ${word.partOfSpeech}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.inkMuted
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
            color = c.ink
        )
        if (profile.explanationLangEnum() != ExplanationLanguage.ENGLISH) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = localMeaning,
                style = MaterialTheme.typography.bodySmall,
                color = c.accentInk
            )
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = SpeakXShape.field,
            color = c.inset,
            border = BorderStroke(1.dp, c.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("In context", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                    Spacer(Modifier.height(3.dp))
                    Text("\"${word.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(word.synonymTip, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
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
            containerColor = if (showTryBox) c.inset else c.accentSoft,
            contentColor = if (showTryBox) c.ink else c.accentInk,
            borderColor = if (showTryBox) c.hairline else c.accentInk.copy(alpha = 0.25f),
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
                    containerColor = c.accentFill,
                    contentColor = c.onAccent,
                    testTagName = "wotd_sentence_submit"
                )
                if (state.error != null) {
                    StudioErrorBanner(message = state.error)
                }
                val res = state.usageResult
                if (res != null) {
                    Surface(
                        shape = SpeakXShape.field,
                        color = c.emeraldSoft,
                        border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            StudioBadge("Usage score · ${res.score}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                            Spacer(Modifier.height(6.dp))
                            Text("Natural upgrade: ${res.improvedSentence}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Spacer(Modifier.height(3.dp))
                            Text(res.feedbackInUserLanguage, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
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
    val c = MaterialTheme.speakX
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

    StudioCard {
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
                    text = "60s Confidence Builder",
                    backgroundColor = c.emeraldSoft,
                    contentColor = c.emeraldInk
                )
                StudioBadge(
                    text = "+${challenge.xpReward} XP",
                    backgroundColor = c.goldSoft,
                    contentColor = c.goldInk
                )
            }
            IconButton(
                onClick = { viewModel.nextConfidenceChallenge() },
                modifier = Modifier.testTag("confidence_next_prompt")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Next confidence challenge", tint = c.inkMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = challenge.title,
            style = MaterialTheme.typography.titleLarge,
            color = c.ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = challenge.prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = c.ink
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = SpeakXShape.chip,
            color = c.accentSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = challenge.starterHint,
                style = MaterialTheme.typography.bodySmall,
                color = c.accentInk,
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
                containerColor = if (isListening) c.roseFill else c.emeraldFill,
                contentColor = if (isListening) c.onRose else c.onEmerald,
                icon = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                modifier = Modifier.weight(1f),
                testTagName = "confidence_mic_button"
            )
            Surface(
                shape = SpeakXShape.chip,
                color = c.inset,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = c.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${elapsedSec}s", style = MaterialTheme.typography.labelMedium, color = c.ink)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        StudioTextField(
            value = attemptText,
            onValueChange = { attemptText = it },
            placeholder = "Your spoken speech appears here (or type 2-3 sentences)...",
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
            containerColor = c.primaryActionBg,
            contentColor = c.primaryActionFg,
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
                shape = SpeakXShape.card,
                color = c.emeraldSoft,
                border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioBadge("Confidence ${res.confidenceScore}/100", backgroundColor = c.emeraldFill, contentColor = c.onEmerald)
                        StudioBadge("Clarity ${res.clarityScore}/100", backgroundColor = c.accentFill, contentColor = c.onAccent)
                    }
                    Text(res.encouragement, style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Text(res.flowNote, style = MaterialTheme.typography.bodySmall, color = c.ink)
                    Text("Hesitation tip: ${res.fillerOrHesitationTip}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                    Surface(shape = SpeakXShape.chip, color = c.card) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Power line upgrade", style = MaterialTheme.typography.labelSmall, color = c.accentInk)
                            Text("\"${res.upgradedPowerLine}\"", style = MaterialTheme.typography.bodyMedium, color = c.ink)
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
    val c = MaterialTheme.speakX
    val doneCount = chapter.lessons.count { it.id in completedLessonIds }
    val allDone = doneCount == chapter.lessons.size
    val progress = doneCount.toFloat() / chapter.lessons.size.coerceAtLeast(1)

    val (accentBg, accentFg) = when (chapter.number) {
        1 -> c.emeraldSoft to c.emeraldInk
        2 -> c.accentSoft to c.accentInk
        3 -> c.goldSoft to c.goldInk
        4 -> c.plumSoft to c.plumInk
        5 -> c.skySoft to c.skyInk
        else -> c.emeraldSoft to c.emeraldInk
    }

    StudioCard(
        containerColor = c.card,
        borderColor = if (expanded) c.accentInk.copy(alpha = 0.45f) else c.hairline,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("chapter_card_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SpeakXShape.chip)
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (allDone) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(SpeakXShape.chip)
                        .background(c.emeraldFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Chapter completed", tint = c.onEmerald)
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
                    StudioBadge(chapter.methodTag, backgroundColor = c.inset, contentColor = c.inkMuted)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse chapter" else "Expand chapter",
                tint = c.inkMuted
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
                fillColor = if (allDone) c.emeraldFill else c.accentFill,
                height = 6.dp,
                label = "${chapter.title} progress",
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$doneCount/${chapter.lessons.size} done",
                style = MaterialTheme.typography.labelSmall,
                color = if (allDone) c.emeraldInk else c.inkMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = c.hairline)
                Spacer(Modifier.height(4.dp))
                chapter.lessons.forEach { lesson ->
                    val done = lesson.id in completedLessonIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpeakXShape.field)
                            .clickable { onOpenLesson(lesson) }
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
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = c.onEmerald, modifier = Modifier.size(18.dp))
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
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open lesson", tint = c.inkMuted)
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
    val c = MaterialTheme.speakX
    val doneCount = tasks.count { it.taskId in completedIds }

    StudioCard(contentPadding = PaddingValues(18.dp)) {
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
                        backgroundColor = c.accentSoft,
                        contentColor = c.accentInk
                    )
                    if (tasks.isNotEmpty()) {
                        StudioBadge(
                            text = "$doneCount/${tasks.size} Done",
                            backgroundColor = c.emeraldSoft,
                            contentColor = c.emeraldInk
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Today's Weak-Spot Workout",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.ink
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isGenerating,
                modifier = Modifier.testTag("adaptive_plan_refresh")
            ) {
                if (isGenerating) {
                    AnthropicSparkMark(sizeDp = 22.dp, tint = c.accentInk, animate = true)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh adaptive study plan", tint = c.accentInk)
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
                color = c.inkMuted
            )
        } else if (tasks.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Generate a personalized 3-step workout combining your next lesson, due review cards, stories, and weak spots.",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted
            )
            Spacer(Modifier.height(12.dp))
            StudioButton(
                text = "Generate Today's Adaptive Plan",
                onClick = onRefresh,
                loading = false,
                containerColor = c.primaryActionBg,
                contentColor = c.primaryActionFg,
                icon = Icons.Default.AutoAwesome,
                testTagName = "adaptive_plan_generate_button"
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.forEach { task ->
                    val done = task.taskId in completedIds
                    val taskTypeLabel = task.taskType.lowercase().replaceFirstChar { it.uppercase() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpeakXShape.field)
                            .clickable { onLaunchTask(task) }
                            .testTag("adaptive_task_${task.taskId}"),
                        shape = SpeakXShape.field,
                        color = if (done) c.emeraldSoft else c.inset,
                        border = BorderStroke(1.dp, if (done) c.emeraldInk.copy(alpha = 0.3f) else c.hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(onClick = { onMarkDone(task) }) {
                                Icon(
                                    imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                    contentDescription = if (done) "Completed" else "Mark ${task.title} done",
                                    tint = if (done) c.emeraldInk else c.accentInk
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioBadge(
                                        text = taskTypeLabel,
                                        backgroundColor = c.card,
                                        contentColor = c.accentInk
                                    )
                                    Text("+${task.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(task.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                if (task.subtitle.isNotBlank()) {
                                    Text(task.subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                }
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = "Launch task", tint = c.inkMuted)
                        }
                    }
                }
            }
        }
    }
}
