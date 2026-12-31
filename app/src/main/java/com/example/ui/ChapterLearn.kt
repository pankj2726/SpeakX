package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Catalog
import com.example.data.ChallengeQuestion
import com.example.data.Chapter
import com.example.data.ChapterCurriculum
import com.example.data.ChapterLesson
import com.example.data.FillBlankQuestion
import com.example.data.UserProfile
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoChoiceCard
import com.example.ui.components.RadioDot
import com.example.ui.components.StatusBadge
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.SpeakXIllustrations
import com.example.ui.components.SxProgressBar
import com.example.ui.components.SxTopBar
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

@Composable
fun ChapterCourses(
    vm: SpeakXViewModel,
    p: UserProfile,
    catalog: Catalog,
    open: (Page) -> Unit = {},
    back: () -> Unit
) {
    val progress by vm.chapterProgress.collectAsStateWithLifecycle()
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val chapters = remember(p.goals, contentPack.chapters) {
        if (contentPack.chapters.isNotEmpty()) {
            contentPack.chapters.sortedByDescending { ch -> ch.goalTags.count { it in p.goals } }
                .mapIndexed { idx, ch ->
                    Chapter(
                        id = ch.id,
                        number = idx + 1,
                        title = ch.title,
                        subtitle = ch.description,
                        goalTags = ch.goalTags,
                        lessons = ch.lessons.mapIndexed { lIdx, l ->
                            ChapterLesson(
                                id = l.id,
                                chapterIndex = idx + 1,
                                lessonIndex = lIdx + 1,
                                title = l.title,
                                summary = l.summary,
                                topic = l.topic,
                                minutes = l.minutes,
                                goalTags = l.goalTags,
                                keyPoints = l.keyPoints,
                                examples = l.examples,
                                speakPrompt = l.speakPrompt
                            )
                        }
                    )
                }
        } else {
            ChapterCurriculum.chaptersForGoals(p.goals)
        }
    }
    val totalLessons = remember(chapters) { ChapterCurriculum.flatLessons(chapters).size }
    val doneCount = progress.completedLessonIds.size.coerceAtMost(totalLessons)
    var activeLesson by remember { mutableStateOf<ChapterLesson?>(null) }

    val selected = activeLesson
    if (selected != null) {
        val dsLesson = remember(selected.id, contentPack.chapters) {
            contentPack.chapters.flatMap { it.lessons }.firstOrNull { it.id == selected.id }
        }
        val dsQuestions = remember(selected.id, contentPack.questions, contentPack.chapters) {
            com.example.data.ContentDatastore.questionsForLesson(contentPack, selected.id)
        }
        ChapterLessonSession(
            vm = vm,
            p = p,
            lesson = selected,
            dsLesson = dsLesson,
            dsQuestions = dsQuestions,
            catalog = catalog,
            onCompleted = { activeLesson = null },
            onBack = { activeLesson = null }
        )
        return
    }

    val ink = Sx.Ink
    val protoTints = remember {
        listOf(Sx.ProtoYellow, Sx.BlueSoft, Sx.GreenSoft, Sx.ProtoPink, Sx.ProtoLav, Sx.ProtoTeal, Sx.Well)
    }
    var expandedChapterId by rememberSaveable { mutableStateOf<String?>(null) }
    var viewAllExpanded by rememberSaveable { mutableStateOf(false) }

    val activeCh = chapters.firstOrNull { it.id == expandedChapterId }
    if (activeCh != null) {
        val chTint = protoTints[chapters.indexOf(activeCh).coerceAtLeast(0) % protoTints.size]
        val chDone = activeCh.lessons.count { it.id in progress.completedLessonIds }
        Sheet(header = {
            SxTopBar({ expandedChapterId = null }) {
                Text("Chapter ${activeCh.number}", style = SxType.TopBar)
            }
        }) {
            Gap(6)
            Text(activeCh.title, style = SxType.Display, color = ink)
            Gap(5)
            Text(activeCh.subtitle, style = SxType.Body, color = Sx.Muted)
            Gap(13)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(chTint),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(
                    resId = SpeakXIllustrations.chapterCoverRes(activeCh.id, activeCh.title),
                    contentDescription = activeCh.title,
                    width = 210.dp
                )
            }
            Gap(13)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Your progress", style = SxType.BodySmall, color = Sx.Muted)
                Text("$chDone of ${activeCh.lessons.size}", style = SxType.BodySmall, color = Sx.Muted)
            }
            Gap(6)
            SxProgressBar(if (activeCh.lessons.isEmpty()) 0f else chDone.toFloat() / activeCh.lessons.size, height = 5.dp)
            Gap(18)
            Text("Lessons", style = SxType.Title.copy(fontSize = 23.sp), color = ink)
            Gap(11)
            activeCh.lessons.forEach { lesson ->
                val done = lesson.id in progress.completedLessonIds
                val unlocked = ChapterCurriculum.isLessonUnlocked(lesson.id, chapters, progress.completedLessonIds)
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.White,
                    borderColor = Sx.Line,
                    shape = RoundedCornerShape(13.dp),
                    onClick = if (unlocked) {
                        { activeLesson = lesson }
                    } else {
                        { vm.showToast("Complete the previous lesson and pass its tests to unlock this one.") }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        EditorialSvgArt(
                            resId = SpeakXIllustrations.lessonArtRes(lesson.id, activeCh.id),
                            contentDescription = lesson.title,
                            width = 79.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "L${lesson.lessonIndex}. ${lesson.title}",
                                style = SxType.CardTitle.copy(fontWeight = FontWeight.Medium),
                                color = if (unlocked) ink else Sx.Muted,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text("${lesson.minutes} min", style = SxType.BodySmall, color = Sx.Muted)
                        }
                        when {
                            done -> StatusBadge(true)
                            !unlocked -> Icon(SxIcons.Lock, contentDescription = "Locked", tint = Sx.Muted, modifier = Modifier.size(16.dp))
                            else -> Text("›", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
                        }
                    }
                }
                Gap(10)
            }
            Gap(12)
        }
        return
    }

    val continueLesson = chapters.firstOrNull()?.lessons?.firstOrNull { it.id !in progress.completedLessonIds }
        ?: chapters.firstOrNull()?.lessons?.firstOrNull()

    Sheet {
        Gap(12)
        // Exact SpeakX_Profile (2).html `learn()` header
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Learn", style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 34.sp), color = ink)
                Gap(4)
                Text("Your English learning path.", style = SxType.Body, color = Sx.Muted)
            }
            Chip(p.cefrLevel, background = Sx.Well, foreground = Sx.InkSoft)
        }
        Gap(16)
        // Exact `.big-cover` green hero card
        SxCard(
            Modifier.fillMaxWidth(),
            color = Sx.GreenSoft,
            borderColor = Sx.GreenSoft,
            borderWidth = 0.dp,
            shape = RoundedCornerShape(16.dp),
            onClick = { if (continueLesson != null) activeLesson = continueLesson }
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 160.dp).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Continue your chapter", style = SxType.BodySmall, color = Sx.Muted)
                    Text(
                        chapters.firstOrNull()?.title ?: "Speaking &\nPronunciation",
                        style = SxType.Title.copy(fontSize = 20.sp, lineHeight = 24.sp),
                        color = ink,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        "Start lesson →",
                        style = SxType.ButtonSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                        color = Sx.BlueInk
                    )
                }
                EditorialSvgArt(
                    resId = SpeakXIllustrations.chapterCoverRes(chapters.firstOrNull()?.id ?: "ch-1", ""),
                    contentDescription = "Continue chapter",
                    width = 122.dp
                )
            }
        }
        Gap(22)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Chapters", style = SxType.Title.copy(fontSize = 23.sp), color = ink)
            Text(
                if (viewAllExpanded) "Grid view" else "View all",
                style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Sx.BlueInk,
                modifier = Modifier.clickable { viewAllExpanded = !viewAllExpanded }.padding(vertical = 4.dp)
            )
        }
        Gap(11)
        if (!viewAllExpanded) {
            // Exact 2-column `.chapter-card` grid from SpeakX_Profile (2).html!
            chapters.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { colIdx, chapter ->
                        val chIdx = chapters.indexOf(chapter)
                        val chTint = protoTints[chIdx % protoTints.size]
                        val chDone = chapter.lessons.count { it.id in progress.completedLessonIds }
                        val chTotal = chapter.lessons.size.coerceAtLeast(1)
                        SxCard(
                            modifier = Modifier.weight(1f),
                            color = Sx.White,
                            borderColor = Sx.LineStrong,
                            shape = RoundedCornerShape(16.dp),
                            onClick = { expandedChapterId = chapter.id }
                        ) {
                            Column(
                                Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(102.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EditorialSvgArt(
                                        resId = SpeakXIllustrations.chapterCoverRes(chapter.id, chapter.title),
                                        contentDescription = chapter.title,
                                        width = 112.dp
                                    )
                                }
                                Text(
                                    chapter.title,
                                    style = SxType.Title.copy(fontSize = 18.sp, lineHeight = 21.sp),
                                    color = ink,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text("${chapter.lessons.size} lessons", style = SxType.BodySmall, color = Sx.Muted)
                                SxProgressBar(chDone.toFloat() / chTotal, height = 5.dp)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Gap(10)
            }
        } else {
            // Expanded all-lessons list (prototype `chapters()` route)
            chapters.forEachIndexed { chIdx, chapter ->
                val chTint = protoTints[chIdx % protoTints.size]
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = chTint,
                    borderColor = Sx.Line,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EditorialSvgArt(
                            resId = SpeakXIllustrations.chapterCoverRes(chapter.id, chapter.title),
                            contentDescription = chapter.title,
                            width = 96.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(chapter.title, style = SxType.Title.copy(fontSize = 19.sp, lineHeight = 22.sp), color = ink)
                            Text(chapter.subtitle, style = SxType.BodySmall, color = Sx.Muted, maxLines = 2)
                        }
                    }
                }
                Gap(10)
                chapter.lessons.forEach { lesson ->
                    val done = lesson.id in progress.completedLessonIds
                    val unlocked = ChapterCurriculum.isLessonUnlocked(lesson.id, chapters, progress.completedLessonIds)
                    SxCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = Sx.White,
                        borderColor = Sx.Line,
                        shape = RoundedCornerShape(13.dp),
                        onClick = if (unlocked) {
                            { activeLesson = lesson }
                        } else {
                            { vm.showToast("Complete the previous lesson and pass its tests to unlock this one.") }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            EditorialSvgArt(
                                resId = SpeakXIllustrations.lessonArtRes(lesson.id, chapter.id),
                                contentDescription = lesson.title,
                                width = 79.dp
                            )
                            Column(Modifier.weight(1f)) {
                                Text("L${lesson.lessonIndex}. ${lesson.title}", style = SxType.CardTitle, color = if (unlocked) ink else Sx.Muted, maxLines = 2)
                                Text("${lesson.minutes} min", style = SxType.BodySmall, color = Sx.Muted)
                            }
                            when {
                                done -> StatusBadge(true)
                                !unlocked -> Icon(SxIcons.Lock, null, Modifier.size(16.dp), tint = Sx.Muted)
                                else -> Text("›", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
                            }
                        }
                    }
                    Gap(9)
                }
                Gap(10)
            }
        }
        Gap(14)
        SxCard(
            modifier = Modifier.fillMaxWidth(),
            color = Sx.ProtoTeal,
            borderColor = Sx.Line,
            shape = RoundedCornerShape(16.dp),
            onClick = { open(Page.KNOWLEDGE_HUB) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Chip("OPEN-ACCESS HUB", background = Sx.White, foreground = Sx.BlueInk)
                    Text("Spoken English Knowledge Hub", style = SxType.Title.copy(fontSize = 18.sp), color = ink)
                    Text(
                        "Daily sentences, V1/V2/V3 verbs, roots, interview/email guides & curated free resources.",
                        style = SxType.BodySmall,
                        color = Sx.InkSoft
                    )
                }
                Text("›", style = SxType.Title.copy(fontSize = 24.sp), color = Sx.BlueInk)
            }
        }
        Gap(16)
    }
}

private enum class LessonStage { LEARN, FILL_BLANK, OPTIONS, PASSED }

@Composable
private fun ChapterLessonSession(
    vm: SpeakXViewModel,
    p: UserProfile,
    lesson: ChapterLesson,
    dsLesson: com.example.data.DsChapterLesson?,
    dsQuestions: List<com.example.data.DsQuestion>,
    catalog: Catalog,
    onCompleted: () -> Unit,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { com.example.data.SpeakXStore(context) }
    val quizId = "quiz-${lesson.id}"
    val progress by vm.chapterProgress.collectAsStateWithLifecycle()
    var stage by rememberSaveable(lesson.id) { mutableStateOf(LessonStage.LEARN) }
    var fillAttempt by remember(lesson.id) { mutableIntStateOf(0) }
    var mcqAttempt by remember(lesson.id) { mutableIntStateOf(0) }

    val bankFillQuestions = remember(lesson.id, dsQuestions, fillAttempt) {
        val fillPool = dsQuestions.filter {
            it.type in setOf("fill_in_the_blank", "error_correction") && it.options.size >= 3 && it.correctAnswer.isNotBlank()
        }
        if (fillPool.size >= 3) {
            val pick = com.example.data.QuizEngine.pickForQuiz(
                pool = fillPool,
                quizId = "$quizId-fill",
                size = 3,
                missedIds = store.missedQuestionIds(),
                seenIds = store.seenQuestionIds("$quizId-fill"),
                seed = System.nanoTime() + fillAttempt
            )
            pick.questions.map { q ->
                FillBlankQuestion(
                    id = q.id,
                    sentenceWithBlank = q.prompt,
                    answer = q.correctAnswer,
                    choices = q.options,
                    topic = lesson.topic,
                    goalTags = lesson.goalTags,
                    explanationEn = q.explanationEn,
                    explanationHi = q.explanationHi
                )
            }
        } else emptyList()
    }
    val bankMcqQuestions = remember(lesson.id, dsQuestions, mcqAttempt) {
        val mcqPool = dsQuestions.filter {
            it.type in setOf("multiple_choice", "hindi_to_english", "english_to_hindi", "listening_tts", "idiom_in_context") &&
                it.options.size >= 3 && it.correctAnswer.isNotBlank()
        }
        if (mcqPool.size >= 3) {
            val pick = com.example.data.QuizEngine.pickForQuiz(
                pool = mcqPool,
                quizId = "$quizId-mcq",
                size = 3,
                missedIds = store.missedQuestionIds(),
                seenIds = store.seenQuestionIds("$quizId-mcq"),
                seed = System.nanoTime() + mcqAttempt
            )
            pick.questions.map { q ->
                ChallengeQuestion(
                    id = q.id,
                    kind = "${com.example.data.QuizEngine.typeLabel(q.type)} · ${q.id}",
                    prompt = q.prompt,
                    options = q.options,
                    answer = q.options.indexOf(q.correctAnswer).coerceAtLeast(0),
                    whyEn = q.explanationEn,
                    whyHi = q.explanationHi
                )
            }
        } else emptyList()
    }

    var fillQuestions by remember(lesson.id, fillAttempt, bankFillQuestions) {
        mutableStateOf(
            if (bankFillQuestions.isNotEmpty()) bankFillQuestions
            else ChapterCurriculum.generateFillTest(lesson, p.goals, progress.seenQuestionIds, progress.weakTopics)
        )
    }
    var mcqQuestions by remember(lesson.id, mcqAttempt, bankMcqQuestions) {
        mutableStateOf(
            if (bankMcqQuestions.isNotEmpty()) bankMcqQuestions
            else ChapterCurriculum.generateMcqTest(catalog, lesson, p.goals, progress.seenQuestionIds)
        )
    }
    var qIndex by remember(stage) { mutableIntStateOf(0) }
    var chosenText by remember(stage, qIndex) { mutableStateOf<String?>(null) }
    var chosenIdx by remember(stage, qIndex) { mutableStateOf<Int?>(null) }
    var fillCorrect by remember(lesson.id) { mutableIntStateOf(0) }
    var mcqCorrect by remember(lesson.id) { mutableIntStateOf(0) }
    var retryNotice by remember(stage) { mutableStateOf<String?>(null) }

    val topLabel = when (stage) {
        LessonStage.LEARN -> "Lesson"
        LessonStage.FILL_BLANK -> "Fill in the Blank"
        LessonStage.OPTIONS -> "Options Test"
        LessonStage.PASSED -> "Unlocked!"
    }

    Sheet(header = { Top(onBack, topLabel, true) }) {
        Gap(10)
        when (stage) {
            LessonStage.LEARN -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Chip("Chapter ${lesson.chapterIndex.two()} · Lesson ${lesson.lessonIndex.two()}", background = Sx.BlueWash, foreground = Sx.BlueInk)
                }
                Gap(10)
                val lessonTints = listOf(Sx.ProtoYellow, Sx.BlueSoft, Sx.GreenSoft, Sx.ProtoPink, Sx.ProtoLav, Sx.ProtoTeal, Sx.Well)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(lessonTints[(lesson.chapterIndex - 1).coerceAtLeast(0) % lessonTints.size]),
                    contentAlignment = Alignment.Center
                ) {
                    EditorialSvgArt(
                        resId = SpeakXIllustrations.lessonArtRes(lesson.id, "ch-${lesson.chapterIndex}"),
                        contentDescription = lesson.title,
                        width = 230.dp
                    )
                }
                Gap(8)
                Text(lesson.title, style = SxType.Display)
                Gap(6)
                Text(lesson.summary, style = SxType.Body, color = Sx.Muted)
                Gap(16)
                NoteBox("Key ideas", color = Sx.WellSoft) {
                    lesson.keyPoints.forEachIndexed { idx, point ->
                        if (idx > 0) Gap(8)
                        Text("• $point", style = SxType.Body)
                    }
                }
                dsLesson?.studyNotes?.let { notes ->
                    if (notes.coreRule.isNotBlank() || notes.formula.isNotBlank() || notes.hinglishBreakdown.isNotBlank()) {
                        Gap(12)
                        NoteBox("Study rule · $quizId", labelColor = Sx.BlueInk, color = Sx.Well) {
                            if (notes.formula.isNotBlank()) {
                                Chip(notes.formula, background = Sx.ProtoYellow, foreground = Sx.Ink)
                                Gap(8)
                            }
                            if (notes.coreRule.isNotBlank()) {
                                Text(notes.coreRule, style = SxType.Body)
                            }
                            if (notes.hinglishBreakdown.isNotBlank()) {
                                Gap(6)
                                Text(notes.hinglishBreakdown, style = SxType.BodySmall, color = Sx.BlueInk)
                            }
                        }
                    }
                    if (notes.commonMistakes.isNotEmpty()) {
                        Gap(12)
                        NoteBox("Common Indian-English traps", labelColor = Sx.Red, color = Sx.DangerWash) {
                            notes.commonMistakes.take(4).forEachIndexed { idx, m ->
                                if (idx > 0) Gap(8)
                                Text("✗ ${m.wrong}", style = SxType.BodySmall, color = Sx.Red)
                                Text("✓ ${m.right}", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.Green)
                                if (m.whyHi.isNotBlank()) Text(m.whyHi, style = SxType.BodySmall, color = Sx.Muted)
                            }
                        }
                    }
                    if (notes.miniDialogue.isNotEmpty()) {
                        Gap(12)
                        NoteBox("Mini dialogue", labelColor = Sx.Green, color = Sx.GreenSoft) {
                            notes.miniDialogue.take(4).forEachIndexed { idx, line ->
                                if (idx > 0) Gap(6)
                                Text("${line.speaker}: ${line.en}", style = SxType.BodySmall.copy(fontWeight = FontWeight.Medium))
                                if (line.hi.isNotBlank()) Text(line.hi, style = SxType.BodySmall, color = Sx.Muted)
                            }
                        }
                    }
                }
                Gap(12)
                NoteBox("Natural examples", labelColor = Sx.BlueInk, color = Sx.BlueWash) {
                    lesson.examples.forEachIndexed { idx, ex ->
                        if (idx > 0) Gap(8)
                        Text("“$ex”", style = SxType.Body.copy(fontFamily = Serif, fontStyle = FontStyle.Italic))
                    }
                }
                Gap(12)
                OutlineButton("Hear an example", onClick = { vm.pronounceWord(lesson.examples.first()) }, icon = SxIcons.Volume)
                Gap(12)
                PrimaryButton("Start Fill-in-the-Blank Test", onClick = {
                    fillCorrect = 0
                    qIndex = 0
                    chosenText = null
                    stage = LessonStage.FILL_BLANK
                })
                Gap(14)
            }

            LessonStage.FILL_BLANK -> {
                val q: FillBlankQuestion = fillQuestions[qIndex]
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("Fill in the blank", color = Sx.Muted)
                    Spacer(Modifier.weight(1f))
                    Text("${qIndex + 1} / ${fillQuestions.size}", style = SxType.BodySmall, color = Sx.ProtoStepBlue)
                }
                Gap(4)
                MonoLabel("$quizId · ${q.id}", color = Sx.Muted)
                Gap(8)
                SxProgressBar((qIndex + 1).toFloat() / fillQuestions.size.coerceAtLeast(1), color = Sx.ProtoProgressInk, height = 5.dp)
                Gap(12)
                SxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text(q.sentenceWithBlank, style = SxType.Quote.copy(fontSize = 21.sp, lineHeight = 28.sp))
                    }
                }
                retryNotice?.let { Gap(8); Text(it, color = Sx.Red, style = SxType.BodySmall) }
                Gap(14)
                q.choices.forEach { choice ->
                    val picked = chosenText == choice
                    val isRight = chosenText != null && choice == q.answer
                    val isWrong = chosenText != null && picked && choice != q.answer
                    ProtoChoiceCard(
                        selected = picked && chosenText == null,
                        correct = isRight,
                        wrong = isWrong,
                        onClick = {
                            if (chosenText == null) {
                                chosenText = choice
                                if (choice == q.answer) fillCorrect++
                                else vm.markWeakTopic(q.topic)
                            }
                        }
                    ) {
                        if (isRight || isWrong) StatusBadge(isRight) else RadioDot(picked)
                        Text(choice, style = SxType.Option, modifier = Modifier.weight(1f))
                    }
                    Gap(9)
                }
                if (chosenText != null) {
                    NoteBox(
                        "Why?",
                        labelColor = if (chosenText == q.answer) Sx.Green else Sx.Red,
                        color = if (chosenText == q.answer) Sx.GreenSoft else Sx.ProtoPink
                    ) { Hint(q.explanationEn, q.explanationHi, p.anchorLanguage) }
                    Gap(12)
                    PrimaryButton(
                        text = if (qIndex < fillQuestions.lastIndex) "Next blank" else "Check Fill Test",
                        onClick = {
                        if (qIndex < fillQuestions.lastIndex) {
                            qIndex++
                            chosenText = null
                        } else if (fillCorrect >= 2) {
                            mcqCorrect = 0
                            qIndex = 0
                            chosenIdx = null
                            stage = LessonStage.OPTIONS
                        } else {
                            store.markQuestionsSeen("$quizId-fill", fillQuestions.map { it.id })
                            fillAttempt++
                            if (bankFillQuestions.isEmpty()) {
                                fillQuestions = ChapterCurriculum.generateFillTest(
                                    lesson, p.goals, progress.seenQuestionIds + fillQuestions.map { it.id }, progress.weakTopics
                                )
                            }
                            fillCorrect = 0
                            qIndex = 0
                            chosenText = null
                            retryNotice = "Score at least 2/3 to advance. Try this fresh set!"
                        }
                        }
                    )
                }
            }

            LessonStage.OPTIONS -> {
                val q: ChallengeQuestion = mcqQuestions[qIndex]
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("Options", color = Sx.Muted)
                    Text("${qIndex + 1} / ${mcqQuestions.size}", style = SxType.BodySmall, color = Sx.ProtoStepBlue)
                }
                Gap(4)
                MonoLabel("$quizId · ${q.id}", color = Sx.Muted)
                Gap(8)
                SxProgressBar((qIndex + 1).toFloat() / mcqQuestions.size.coerceAtLeast(1), color = Sx.ProtoProgressInk, height = 5.dp)
                Gap(12)
                SxCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        MonoLabel(q.kind)
                        Gap(6)
                        Text(q.prompt, style = SxType.Option.copy(fontSize = 17.sp))
                    }
                }
                retryNotice?.let { Gap(8); Text(it, color = Sx.Red, style = SxType.BodySmall) }
                Gap(14)
                q.options.forEachIndexed { idx, opt ->
                    val picked = chosenIdx == idx
                    val isRight = chosenIdx != null && idx == q.answer
                    val isWrong = chosenIdx != null && picked && idx != q.answer
                    ProtoChoiceCard(
                        selected = picked && chosenIdx == null,
                        correct = isRight,
                        wrong = isWrong,
                        onClick = {
                            if (chosenIdx == null) {
                                chosenIdx = idx
                                if (idx == q.answer) mcqCorrect++
                                else vm.markWeakTopic(lesson.topic)
                            }
                        }
                    ) {
                        if (isRight || isWrong) StatusBadge(isRight) else RadioDot(picked)
                        Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                    }
                    Gap(9)
                }
                if (chosenIdx != null) {
                    NoteBox(
                        "Why?",
                        labelColor = if (chosenIdx == q.answer) Sx.Green else Sx.Red,
                        color = if (chosenIdx == q.answer) Sx.GreenSoft else Sx.ProtoPink
                    ) { Hint(q.whyEn, q.whyHi, p.anchorLanguage) }
                    Gap(12)
                    PrimaryButton(
                        text = if (qIndex < mcqQuestions.lastIndex) "Next question" else "Finish & Unlock Next",
                        onClick = {
                        if (qIndex < mcqQuestions.lastIndex) {
                            qIndex++
                            chosenIdx = null
                        } else if (mcqCorrect >= 2) {
                            val seenNow = fillQuestions.map { it.id }.toSet() + mcqQuestions.map { it.id }.toSet()
                            store.markQuestionsSeen("$quizId-fill", fillQuestions.map { it.id })
                            store.markQuestionsSeen("$quizId-mcq", mcqQuestions.map { it.id })
                            store.recordQuizSession(
                                quizId = quizId,
                                sessionId = com.example.data.QuizEngine.generateLocalSessionId(quizId),
                                score = fillCorrect + mcqCorrect,
                                total = fillQuestions.size + mcqQuestions.size,
                                questionIds = seenNow.toList()
                            )
                            vm.completeChapterLesson(lesson, seenNow, (fillCorrect + mcqCorrect) * 100 / (fillQuestions.size + mcqQuestions.size))
                            stage = LessonStage.PASSED
                        } else {
                            store.markQuestionsSeen("$quizId-mcq", mcqQuestions.map { it.id })
                            mcqAttempt++
                            if (bankMcqQuestions.isEmpty()) {
                                mcqQuestions = ChapterCurriculum.generateMcqTest(
                                    catalog, lesson, p.goals, progress.seenQuestionIds + mcqQuestions.map { it.id }
                                )
                            }
                            mcqCorrect = 0
                            qIndex = 0
                            chosenIdx = null
                            retryNotice = "Score at least 2/3 to unlock the next lesson. Here's a fresh set!"
                        }
                        }
                    )
                }
            }

            LessonStage.PASSED -> {
                Gap(16)
                Chip("Lesson mastered", background = Sx.GreenSoft, foreground = Sx.Green)
                Gap(10)
                Text("Next lesson unlocked!", style = SxType.Display)
                Gap(6)
                Text(
                    "You passed both the Fill-in-the-Blank ($fillCorrect/${fillQuestions.size}) and Options ($mcqCorrect/${mcqQuestions.size}) tests.",
                    style = SxType.Body,
                    color = Sx.Muted
                )
                Gap(20)
                PrimaryButton("Back to Chapters", onClick = onCompleted)
            }
        }
        Gap(16)
    }
}
