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
import com.example.ui.components.RadioDot
import com.example.ui.components.StatusBadge
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxProgressBar
import com.example.ui.components.SxTopBar
import com.example.ui.components.WordArtBadge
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
        ChapterLessonSession(
            vm = vm,
            p = p,
            lesson = selected,
            catalog = catalog,
            onCompleted = { activeLesson = null },
            onBack = { activeLesson = null }
        )
        return
    }

    // Neo-Brutalist color blocking tokens inspired by pin.it/1XogzCu5R (#11)
    val neoPalette = remember {
        listOf(
            androidx.compose.ui.graphics.Color(0xFFFFF3B0), // butter
            androidx.compose.ui.graphics.Color(0xFFECE4FF), // lavender
            androidx.compose.ui.graphics.Color(0xFFDDF3E4), // sage
            androidx.compose.ui.graphics.Color(0xFFDCEEFF), // powder
            androidx.compose.ui.graphics.Color(0xFFFFE2D9), // coral
            androidx.compose.ui.graphics.Color(0xFFEBF7C8)  // lime
        )
    }
    val ink = androidx.compose.ui.graphics.Color(0xFF141413)

    Sheet(header = {
        SxTopBar(back, trailing = {
            Chip("v${contentPack.packVersion}", background = neoPalette[0], foreground = ink, border = ink)
        }) { Text("Chapters", style = SxType.TopBar) }
    }) {
        Gap(8)
        // Neo-Brutalist header card with solid offset shadow (#11)
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.matchParentSize()
                    .padding(top = 4.dp, start = 4.dp)
                    .background(ink, RoundedCornerShape(16.dp))
            )
            SxCard(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                color = neoPalette[3],
                borderColor = ink,
                borderWidth = 2.dp,
                shape = RoundedCornerShape(16.dp),
                onClick = vm::syncContentPack
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel("GitHub Datastore · $doneCount / $totalLessons", color = ink)
                        Text("Sync ↻", style = SxType.ButtonSmall, color = ink)
                    }
                    Gap(5)
                    Text(
                        if (p.goals.isEmpty()) "Your structured English path"
                        else "Shaped for ${p.goals.joinToString(", ") { it.title }}",
                        style = SxType.Title.copy(fontSize = 19.sp),
                        color = ink
                    )
                    Gap(8)
                    SxProgressBar(if (totalLessons == 0) 0f else doneCount.toFloat() / totalLessons, color = ink, track = androidx.compose.ui.graphics.Color.White, height = 8.dp)
                    Gap(6)
                    Text(
                        "Pass fill-in-the-blank + MCQ test to unlock each next lesson.",
                        style = SxType.BodySmall.copy(fontSize = 11.5.sp),
                        color = ink
                    )
                }
            }
        }
        Gap(18)
        chapters.forEachIndexed { chIdx, chapter ->
            val cardTint = neoPalette[chIdx % neoPalette.size]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ink)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text("CH ${chapter.number.two()}", style = SxType.LabelMedium, color = cardTint)
                }
                Column(Modifier.weight(1f)) {
                    Text(chapter.title, style = SxType.Title.copy(fontSize = 20.sp, lineHeight = 24.sp), color = ink)
                    Text(chapter.subtitle, style = SxType.BodySmall, color = Sx.Muted, maxLines = 2)
                }
            }
            Gap(10)
            chapter.lessons.forEach { lesson ->
                val done = lesson.id in progress.completedLessonIds
                val unlocked = ChapterCurriculum.isLessonUnlocked(lesson.id, chapters, progress.completedLessonIds)
                Box(Modifier.fillMaxWidth()) {
                    if (unlocked) {
                        Box(
                            Modifier.matchParentSize()
                                .padding(top = 3.dp, start = 3.dp)
                                .background(ink, RoundedCornerShape(14.dp))
                        )
                    }
                    SxCard(
                        modifier = Modifier.fillMaxWidth().padding(end = if (unlocked) 3.dp else 0.dp, bottom = if (unlocked) 3.dp else 0.dp),
                        color = when {
                            done -> androidx.compose.ui.graphics.Color(0xFFDDF3E4)
                            unlocked -> cardTint
                            else -> Sx.CardSoft
                        },
                        borderColor = if (unlocked) ink else Sx.Line,
                        borderWidth = if (unlocked) 2.dp else 1.dp,
                        shape = RoundedCornerShape(14.dp),
                        onClick = if (unlocked) {
                            { activeLesson = lesson }
                        } else {
                            { vm.showToast("Complete the previous lesson and pass its tests to unlock this one.") }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WordArtBadge(
                                artKey = lesson.topic,
                                wordFallback = lesson.title,
                                size = 46.dp
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "L${lesson.lessonIndex} · ${lesson.title}",
                                    style = SxType.CardTitle.copy(fontSize = 14.5.sp),
                                    color = if (unlocked) ink else Sx.Muted,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    "${lesson.minutes} min · ${lesson.topic}",
                                    style = SxType.BodySmall.copy(fontSize = 11.5.sp),
                                    color = if (unlocked) ink.copy(alpha = 0.72f) else Sx.Muted
                                )
                            }
                            when {
                                done -> StatusBadge(true)
                                !unlocked -> Icon(SxIcons.Lock, contentDescription = "Locked", tint = Sx.Muted, modifier = Modifier.size(16.dp))
                                else -> Icon(SxIcons.ChevronRight, contentDescription = "Open lesson", tint = ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Gap(9)
            }
            Gap(10)
        }
        MonoLabel("02 Explore libraries", color = Sx.Muted)
        Gap(8)
        val libraries = listOf(
            Triple("Grammar", "${contentPack.grammarTopics.size} full guides", Page.GRAMMAR_GUIDE),
            Triple("Dictionary", "${contentPack.dictionary.size}+ words & idioms", Page.VOCABULARY),
            Triple("Translate", "Hindi to natural English", Page.TRANSLATE_STUDIO),
            Triple("Books", "Real free classics", Page.STORIES_FEED),
            Triple("Listening", "Real everyday clips", Page.LISTENING_STUDIO),
            Triple("Notebook", "Saved personal words", Page.LIBRARY)
        )
        libraries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { idx, (title, sub, target) ->
                    SxCard(
                        modifier = Modifier.weight(1f),
                        color = neoPalette[(idx + 2) % neoPalette.size].copy(alpha = 0.45f),
                        borderColor = ink,
                        borderWidth = 1.5.dp,
                        shape = RoundedCornerShape(14.dp),
                        onClick = { open(target) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, style = SxType.CardTitle, color = ink)
                            Text(sub, style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = ink.copy(alpha = 0.72f))
                        }
                    }
                }
            }
            Gap(8)
        }
        Gap(12)
    }
}

private enum class LessonStage { LEARN, FILL_BLANK, OPTIONS, PASSED }

@Composable
private fun ChapterLessonSession(
    vm: SpeakXViewModel,
    p: UserProfile,
    lesson: ChapterLesson,
    catalog: Catalog,
    onCompleted: () -> Unit,
    onBack: () -> Unit
) {
    val progress by vm.chapterProgress.collectAsStateWithLifecycle()
    var stage by rememberSaveable(lesson.id) { mutableStateOf(LessonStage.LEARN) }
    var fillQuestions by remember(lesson.id) {
        mutableStateOf(
            ChapterCurriculum.generateFillTest(lesson, p.goals, progress.seenQuestionIds, progress.weakTopics)
        )
    }
    var mcqQuestions by remember(lesson.id) {
        mutableStateOf(
            ChapterCurriculum.generateMcqTest(catalog, lesson, p.goals, progress.seenQuestionIds)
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
                Chip("Chapter ${lesson.chapterIndex.two()} · Lesson ${lesson.lessonIndex.two()}", background = Sx.BlueWash, foreground = Sx.BlueInk)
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
                MonoLabel("Question ${qIndex + 1} of ${fillQuestions.size}", color = Sx.BlueInk)
                Gap(8)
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
                    SxCard(
                        Modifier.fillMaxWidth().semantics { selected = picked },
                        borderColor = when {
                            isRight -> Sx.Green
                            picked -> Sx.Red
                            else -> Sx.Line
                        },
                        borderWidth = if (picked || isRight) 1.5.dp else 1.dp,
                        onClick = if (chosenText == null) {
                            {
                                chosenText = choice
                                if (choice == q.answer) fillCorrect++
                                else vm.markWeakTopic(q.topic)
                            }
                        } else null
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (picked || isRight) StatusBadge(isRight) else RadioDot(false)
                            Gutter(12)
                            Text(choice, style = SxType.Option)
                        }
                    }
                    Gap(9)
                }
                if (chosenText != null) {
                    NoteBox("Why?") { Hint(q.explanationEn, q.explanationHi, p.anchorLanguage) }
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
                            fillQuestions = ChapterCurriculum.generateFillTest(
                                lesson, p.goals, progress.seenQuestionIds + fillQuestions.map { it.id }, progress.weakTopics
                            )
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
                MonoLabel("Options ${qIndex + 1} of ${mcqQuestions.size}", color = Sx.BlueInk)
                Gap(8)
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
                    SxCard(
                        Modifier.fillMaxWidth().semantics { selected = picked },
                        borderColor = when {
                            isRight -> Sx.Green
                            picked -> Sx.Red
                            else -> Sx.Line
                        },
                        borderWidth = if (picked || isRight) 1.5.dp else 1.dp,
                        onClick = if (chosenIdx == null) {
                            {
                                chosenIdx = idx
                                if (idx == q.answer) mcqCorrect++
                                else vm.markWeakTopic(lesson.topic)
                            }
                        } else null
                    ) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (picked || isRight) StatusBadge(isRight) else RadioDot(false)
                            Gutter(12)
                            Text(opt, style = SxType.Option)
                        }
                    }
                    Gap(9)
                }
                if (chosenIdx != null) {
                    NoteBox("Why?") { Hint(q.whyEn, q.whyHi, p.anchorLanguage) }
                    Gap(12)
                    PrimaryButton(
                        text = if (qIndex < mcqQuestions.lastIndex) "Next question" else "Finish & Unlock Next",
                        onClick = {
                        if (qIndex < mcqQuestions.lastIndex) {
                            qIndex++
                            chosenIdx = null
                        } else if (mcqCorrect >= 2) {
                            val seenNow = fillQuestions.map { it.id }.toSet() + mcqQuestions.map { it.id }.toSet()
                            vm.completeChapterLesson(lesson, seenNow, (fillCorrect + mcqCorrect) * 100 / (fillQuestions.size + mcqQuestions.size))
                            stage = LessonStage.PASSED
                        } else {
                            mcqQuestions = ChapterCurriculum.generateMcqTest(
                                catalog, lesson, p.goals, progress.seenQuestionIds + mcqQuestions.map { it.id }
                            )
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
