package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnchorLanguage
import com.example.data.JournalReaderStore
import com.example.data.JournalStories
import com.example.data.JournalStory
import com.example.data.ReaderHighlight
import com.example.data.ReaderLine
import com.example.data.ReaderPreferences
import com.example.data.UserProfile
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.liveStageColor
import com.example.ui.components.tutorExpressionRes
import com.example.ui.theme.Devanagari
import com.example.ui.theme.Sans
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.ensureActive

/**
 * Full-screen pixel-exact Reading Mode (`readView()` in `SpeakX-Line-Art (1).html`):
 * - `.xbar` top bar (Back, `Aa`, Bookmark)
 * - 2.dp coral reading progress bar (`#meterX`)
 * - Paper / Sepia / Night independent palettes
 * - Sentence-level Newsreader typography with dotted terracotta underline & 4-color highlights
 * - Inline bilingual Hindi/Hinglish translations toggle
 * - Word-by-word tappable sheet with notes, highlight swatches, and save word/passage
 * - `.xfoot` action bar (`Listen` | `Translate` | `Practice`)
 * - Purple `#E5E0F8` `Read with {Tutor}` card opening Tutor Reading Activities
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingModeScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    story: JournalStory,
    onBack: () -> Unit,
    onOpenNextStory: ((JournalStory) -> Unit)? = null,
    onOpenCoach: (JournalStory) -> Unit,
    onBookmarkChanged: (() -> Unit)? = null,
    previousPage: (() -> Unit)? = null,
    nextPage: (() -> Unit)? = null,
    fullEdition: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember { JournalReaderStore(context) }
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()

    var prefs by remember { mutableStateOf(store.preferences()) }
    var bookmarks by remember { mutableStateOf(store.bookmarkedStoryIds()) }
    var finished by remember { mutableStateOf(store.finishedStoryIds()) }
    var highlights by remember { mutableStateOf(store.highlights()) }

    var showAaSheet by remember { mutableStateOf(false) }
    var selectedLineIndex by remember { mutableStateOf<Int?>(null) }
    var speakingIndex by remember { mutableIntStateOf(-1) }
    var showStoryComplete by remember { mutableStateOf(false) }
    var focusWord by remember { mutableStateOf("") }
    var noteDraft by remember { mutableStateOf("") }

    val scrollState = rememberScrollState(initial = store.scrollPosition(story.id))
    val readFraction by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) 1f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
    }

    DisposableEffect(story.id) {
        onDispose {
            vm.voice.stopSpeaking()
            store.saveScrollPosition(story.id, scrollState.value)
        }
    }

    // Active palette (`Paper`, `Sepia`, `Night`) mirroring `readPalette()`
    val activeMode = if (Sx.isDark && prefs.nightOverride == null) "Night" else (if (Sx.isDark) prefs.nightOverride!! else prefs.themeMode)
    val bgColor = when (activeMode) {
        "Sepia" -> Sx.ReaderSepiaBg
        "Night" -> Sx.ReaderNightBg
        else -> Sx.ReaderPaperBg
    }
    val surfaceColor = when (activeMode) {
        "Sepia" -> Sx.ReaderSepiaSurface
        "Night" -> Sx.ReaderNightSurface
        else -> Sx.ReaderPaperSurface
    }
    val inkColor = if (activeMode == "Night") Sx.ReaderNightInk else Sx.ReaderPaperInk
    val mutedColor = if (activeMode == "Night") Sx.ReaderNightMuted else Sx.ReaderPaperMuted
    val lineColor = if (activeMode == "Night") Sx.ReaderNightLine else Sx.ReaderPaperLine
    val blueInk = if (activeMode == "Night") Sx.ReaderNightBlueInk else Sx.ReaderPaperBlueInk

    // Auto-narration driver
    LaunchedEffect(speakingIndex) {
        if (speakingIndex in story.lines.indices) {
            val line = story.lines[speakingIndex]
            val played = vm.voice.speakAndAwait(line.en, coach.geminiVoice, prefs.voiceSpeed < 0.9f, coach.id)
            coroutineContext.ensureActive()
            if (!played) {
                speakingIndex = -1
                vm.showToast("Could not play narration. Check your connection or device voice.")
                return@LaunchedEffect
            }
            if (speakingIndex == story.lines.lastIndex) {
                speakingIndex = -1
            } else {
                speakingIndex++
            }
        }
    }

    val isBook = story.id.startsWith("book:")
    val isRemote = story.isWebArticle || isBook
    var translations by remember(story.id) { mutableStateOf<List<String>?>(null) }
    var translating by remember(story.id) { mutableStateOf(false) }
    var translationFailed by remember(story.id) { mutableStateOf(false) }
    LaunchedEffect(translating, story.id) {
        if (translating) {
            val result = mutableListOf<String>()
            for (batch in story.lines.map { it.en }.chunked(8)) {
                val part = vm.tutorGateway.translate(batch) ?: break
                result.addAll(part)
            }
            translationFailed = result.size != story.lines.size
            translations = if (translationFailed) null else result
            translating = false
        }
    }
    val bilingual = if (isRemote) translations != null else prefs.showTranslations
    val isBookmarked = story.id in bookmarks
    val isDone = story.id in finished

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Exact `.xbar` header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProtoIconButton(
                icon = SxIcons.ChevronLeft,
                contentDescription = "Back",
                onClick = onBack,
                tint = inkColor,
                background = surfaceColor,
                borderColor = lineColor
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { showAaSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Aa",
                    style = SxType.Title.copy(fontFamily = Serif, fontSize = 23.sp),
                    color = inkColor
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) {
                        if (!isBookmarked) store.keep(story)
                        bookmarks = store.toggleBookmark(story.id)
                        onBookmarkChanged?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isBookmarked) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                    contentDescription = if (isBookmarked) "Unsave article" else "Save article",
                    tint = inkColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Exact `.trackX` + `#meterX` coral scroll bar (2.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(lineColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readFraction.coerceAtLeast(0.03f))
                    .height(2.dp)
                    .background(Sx.Terracotta)
            )
        }

        // Exact `.paperX` scrolling editorial body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 21.dp, vertical = 19.dp)
        ) {
            Text(
                "${story.category} · ${story.readMinutes} min",
                style = SxType.BodySmall,
                color = mutedColor
            )
            Spacer(Modifier.height(8.dp))
            Text(
                story.title,
                style = SxType.DisplayXl.copy(
                    fontFamily = Serif,
                    fontSize = 33.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-0.7).sp
                ),
                color = inkColor
            )
            if (fullEdition != null) {
                Text("Illustrations, downloads & audio →", style = SxType.BodySmall,
                    color = blueInk, modifier = Modifier.clickable(onClick = fullEdition).padding(vertical = 12.dp))
            }
            if (translating || translationFailed) Text(if (translating) "Translating…" else
                "Translation unavailable. Check sign-in and connection, then tap Translate to retry.",
                style = SxType.BodySmall, color = mutedColor)
            if (story.isWebArticle && story.sourceUrl.startsWith("https://")) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Open source ↗",
                    style = SxType.BodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    ),
                    color = blueInk,
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.sourceUrl)))
                        }
                    }
                )
            }

            // `.xhero` pastel illustration container (155.dp height, 17.dp radius)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 15.dp)
                    .height(155.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(story.pastelColor),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(
                    resId = story.artRes,
                    contentDescription = story.title,
                    width = 215.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent
                )
            }

            // Sentence-by-sentence bilingual Newsreader text (`#textX`)
            story.lines.forEachIndexed { idx, line ->
                val hl = highlights["${story.id}-$idx"]
                val isSelected = selectedLineIndex == idx
                val isSpoken = speakingIndex == idx
                val markBg = when {
                    isSelected || isSpoken -> Sx.SpokenYellow
                    hl != null -> Sx.HighlightPalette.getOrElse(hl.colorIndex) { Sx.HighlightYellow }
                    else -> Color.Transparent
                }
                val textTint = if (markBg != Color.Transparent) Color(0xFF171714) else inkColor

                val annotated = remember(line.en, line.vocabWord, markBg, textTint) {
                    buildAnnotatedString {
                        val a = if (line.vocabWord.isNotBlank()) line.en.indexOf(line.vocabWord, ignoreCase = true) else -1
                        if (a >= 0) {
                            val b = a + line.vocabWord.length
                            withStyle(SpanStyle(color = textTint, background = markBg)) {
                                append(line.en.substring(0, a))
                            }
                            withStyle(
                                SpanStyle(
                                    color = textTint,
                                    background = markBg,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append(line.en.substring(a, b))
                            }
                            withStyle(SpanStyle(color = textTint, background = markBg)) {
                                append(line.en.substring(b))
                            }
                        } else {
                            withStyle(SpanStyle(color = textTint, background = markBg)) {
                                append(line.en)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (bilingual) 14.dp else 12.dp)
                        .clickable {
                            vm.voice.stopSpeaking()
                            speakingIndex = -1
                            selectedLineIndex = idx
                            focusWord = line.vocabWord
                            noteDraft = hl?.note.orEmpty()
                        }
                ) {
                    Text(
                        text = annotated,
                        style = SxType.Body.copy(
                            fontFamily = Serif,
                            fontSize = prefs.textSizeSp.sp,
                            lineHeight = (prefs.textSizeSp * 1.53f).sp,
                            letterSpacing = 0.sp
                        )
                    )
                    if (bilingual) {
                        val transText = translations?.getOrNull(idx) ?: if (p.anchorLanguage == AnchorLanguage.HINGLISH && line.hinglish.isNotBlank()) {
                            line.hinglish
                        } else line.hi
                        if (transText.isNotBlank()) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = transText,
                                style = SxType.Hindi.copy(
                                    fontFamily = Devanagari,
                                    fontSize = 15.5.sp,
                                    lineHeight = 25.sp
                                ),
                                color = mutedColor
                            )
                        }
                    }
                }
            }

            // `.coachCard`: lavender `#E5E0F8` `Read with {Tutor}` card
            if (prefs.tutorHelpAfterArticle) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Sx.CoachCardBg)
                        .clickable(role = Role.Button) { onOpenCoach(story) }
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(61.dp)
                            .clip(CircleShape)
                            .background(Color(0x99FFFFFF)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Image(
                            painter = painterResource(tutorExpressionRes(coach.id, "encouraging")),
                            contentDescription = coach.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Read with ${coach.name}",
                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 21.sp),
                            color = Sx.CoachCardInk
                        )
                        Text(
                            "Practice this story aloud.",
                            style = SxType.BodySmall.copy(fontSize = 13.sp),
                            color = Sx.CoachCardMuted
                        )
                    }
                    Icon(SxIcons.ChevronRight, null, tint = Sx.CoachCardInk, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            if (previousPage != null) {
                OutlineButton("← Previous page", onClick = previousPage)
                Spacer(Modifier.height(8.dp))
            }
            val btnLabel = when {
                nextPage != null -> "Next page →"
                isBook && isDone -> "Back"
                isBook -> "Finish page"
                isDone && !story.isWebArticle -> "Read next story →"
                isDone -> "Back to feed"
                else -> "Finish reading"
            }
            PrimaryButton(
                text = btnLabel,
                onClick = {
                    if (nextPage != null) {
                        nextPage()
                    } else if (isDone) {
                        if (!isRemote && onOpenNextStory != null) {
                            val idx = JournalStories.all.indexOfFirst { it.id == story.id }
                            val next = JournalStories.all[(idx + 1).coerceAtLeast(0) % JournalStories.all.size]
                            onOpenNextStory(next)
                        } else onBack()
                    } else {
                        store.keep(story)
                        finished = store.markFinished(story.id)
                        showStoryComplete = true
                    }
                }
            )
            Spacer(Modifier.height(20.dp))
        }

        // Exact `.xfoot` action bar (`Listen` | `Translate` | `Practice`)
        Column(modifier = Modifier.fillMaxWidth().background(bgColor)) {
            Hairline(color = lineColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ReaderFooterBtn(
                    icon = if (speakingIndex >= 0) SxIcons.Pause else SxIcons.Volume,
                    label = if (speakingIndex >= 0) "Stop" else "Listen",
                    tint = if (speakingIndex >= 0) blueInk else inkColor,
                    activeBg = if (speakingIndex >= 0) surfaceColor else Color.Transparent,
                    onClick = {
                        if (speakingIndex >= 0) {
                            vm.voice.stopSpeaking()
                            speakingIndex = -1
                        } else {
                            speakingIndex = 0
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ReaderFooterBtn(
                    icon = SxIcons.Book,
                    label = "Translate",
                    tint = if (bilingual) blueInk else inkColor,
                    activeBg = if (bilingual) surfaceColor else Color.Transparent,
                    onClick = {
                        if (isRemote) {
                            if (translations != null) translations = null
                            else if (!translating) translating = true
                        } else {
                            prefs = prefs.copy(showTranslations = !prefs.showTranslations)
                            store.savePreferences(prefs)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ReaderFooterBtn(
                    icon = SxIcons.Wave,
                    label = "Practice",
                    tint = inkColor,
                    activeBg = Color.Transparent,
                    onClick = { onOpenCoach(story) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Sentence Highlight & Word Pronunciation Bottom Sheet (`chooseX`)
    val activeIdx = selectedLineIndex
    if (activeIdx != null && activeIdx in story.lines.indices) {
        val line: ReaderLine = story.lines[activeIdx]
        val key = "${story.id}-$activeIdx"
        val existingHl = highlights[key]
        val wordToAct = focusWord.ifBlank { line.vocabWord }
        val isWordSaved = savedWords.any { it.word.equals(wordToAct, ignoreCase = true) }

        ModalBottomSheet(
            onDismissRequest = { selectedLineIndex = null; vm.voice.stopSpeaking() },
            containerColor = bgColor,
            scrimColor = Sx.ProtoSheetBackdrop,
            shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 21.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        line.vocabWord.ifBlank { "Passage" },
                        style = SxType.Display.copy(fontFamily = Serif, fontSize = 29.sp),
                        color = inkColor,
                        modifier = Modifier.weight(1f)
                    )
                    ProtoIconButton(
                        icon = SxIcons.Volume,
                        contentDescription = "Pronounce word",
                        onClick = { vm.voice.speak(wordToAct, coach.geminiVoice, false, coach.id) },
                        tint = inkColor,
                        background = surfaceColor,
                        borderColor = lineColor
                    )
                }
                Text(
                    "${line.pronunciation} · ${line.meaningHi}",
                    style = SxType.BodySmall,
                    color = mutedColor
                )

                // Word-by-word tappable sentence
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    line.en.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { token ->
                        val cleaned = token.replace(Regex("[^a-zA-Z'’\\-]"), "")
                        val active = cleaned.equals(focusWord, ignoreCase = true) && cleaned.isNotBlank()
                        Text(
                            text = token,
                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp, lineHeight = 26.sp),
                            color = if (active) Color(0xFF1D1712) else inkColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) Sx.HighlightYellow else Color.Transparent)
                                .clickable {
                                    if (cleaned.isNotBlank()) {
                                        focusWord = cleaned
                                        vm.voice.speak(cleaned, coach.geminiVoice, false, coach.id)
                                    }
                                }
                                .padding(horizontal = 2.dp)
                        )
                    }
                }

                var useHinglish by remember(activeIdx) { mutableStateOf(p.anchorLanguage == AnchorLanguage.HINGLISH) }
                val transShown = translations?.getOrNull(activeIdx) ?: if (useHinglish && line.hinglish.isNotBlank()) line.hinglish else line.hi
                if (transShown.isNotBlank()) {
                    Text(
                        transShown,
                        style = SxType.Hindi.copy(fontSize = 16.sp, lineHeight = 25.sp),
                        color = inkColor
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (line.hi.isNotBlank()) {
                            Text(
                                "हिन्दी",
                                style = SxType.ButtonSmall,
                                color = blueInk,
                                modifier = Modifier.clickable { useHinglish = false }.padding(vertical = 4.dp)
                            )
                        }
                        if (line.hinglish.isNotBlank()) {
                            Text(
                                "Hinglish",
                                style = SxType.ButtonSmall,
                                color = blueInk,
                                modifier = Modifier.clickable { useHinglish = true }.padding(vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "Listen slowly",
                        style = SxType.ButtonSmall,
                        color = blueInk,
                        modifier = Modifier
                            .clickable { vm.voice.speak(line.en, coach.geminiVoice, true, coach.id) }
                            .padding(vertical = 4.dp)
                    )
                }

                Hairline(color = lineColor)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Highlight", style = SxType.CardTitle, color = inkColor, modifier = Modifier.weight(1f))
                    Sx.HighlightPalette.forEachIndexed { cIdx, swatch ->
                        val chosen = existingHl?.colorIndex == cIdx
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (chosen) Modifier.border(2.dp, inkColor, CircleShape)
                                    else Modifier.border(1.dp, Color(0x22000000), CircleShape)
                                )
                                .clickable {
                                    store.keep(story)
                                    highlights = store.saveHighlight(
                                        ReaderHighlight(
                                            key = key,
                                            storyId = story.id,
                                            lineIndex = activeIdx,
                                            colorIndex = cIdx,
                                            note = noteDraft.trim(),
                                            sentence = line.en,
                                            storyTitle = story.title
                                        )
                                    )
                                    vm.showToast("Saved to your library")
                                    selectedLineIndex = null
                                }
                        )
                    }
                    if (existingHl != null) {
                        Text(
                            "Remove",
                            style = SxType.ButtonSmall,
                            color = Sx.Red,
                            modifier = Modifier
                                .clickable {
                                    highlights = store.removeHighlight(key)
                                    selectedLineIndex = null
                                    vm.showToast("Highlight removed")
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }

                ProtoTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(250) },
                    placeholder = "Add a note…"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlineButton(
                        text = if (isWordSaved) "Saved ✓" else "Save $wordToAct".take(16),
                        onClick = {
                            vm.lookupWord(wordToAct)
                            vm.showToast("Looking up “$wordToAct” to save")
                        },
                        modifier = Modifier.weight(1f),
                        borderColor = lineColor,
                        height = 48.dp
                    )
                    PrimaryButton(
                        text = "Save passage",
                        onClick = {
                            store.keep(story)
                                    highlights = store.saveHighlight(
                                ReaderHighlight(
                                    key = key,
                                    storyId = story.id,
                                    lineIndex = activeIdx,
                                    colorIndex = existingHl?.colorIndex ?: 0,
                                    note = noteDraft.trim(),
                                    sentence = line.en,
                                    storyTitle = story.title
                                )
                            )
                            vm.showToast("Saved to your library")
                            selectedLineIndex = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // `Aa` Reading settings sheet
    if (showAaSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAaSheet = false },
            containerColor = bgColor,
            scrimColor = Sx.ProtoSheetBackdrop,
            shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 21.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Reading settings", style = SxType.Title.copy(fontFamily = Serif), color = inkColor)
                ReaderOptionTiles(
                    label = "Page colour",
                    options = listOf("Paper", "Sepia", "Night"),
                    selected = activeMode,
                    inkColor = inkColor,
                    lineColor = lineColor,
                    onSelect = { m ->
                        val next = if (Sx.isDark) prefs.copy(nightOverride = m) else prefs.copy(themeMode = m)
                        prefs = next
                        store.savePreferences(next)
                    }
                )
                ReaderOptionTiles(
                    label = "Text size",
                    options = listOf("18", "21", "24", "27"),
                    selected = prefs.textSizeSp.toString(),
                    inkColor = inkColor,
                    lineColor = lineColor,
                    onSelect = { v ->
                        val next = prefs.copy(textSizeSp = v.toInt())
                        prefs = next
                        store.savePreferences(next)
                    }
                )
                ReaderOptionTiles(
                    label = "Voice speed",
                    options = listOf("0.75×", "1×", "1.25×"),
                    selected = when {
                        prefs.voiceSpeed < 0.9f -> "0.75×"
                        prefs.voiceSpeed > 1.1f -> "1.25×"
                        else -> "1×"
                    },
                    inkColor = inkColor,
                    lineColor = lineColor,
                    onSelect = { v ->
                        val spd = when (v) { "0.75×" -> 0.75f; "1.25×" -> 1.25f; else -> 1.0f }
                        val next = prefs.copy(voiceSpeed = spd)
                        prefs = next
                        store.savePreferences(next)
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show translations", style = SxType.Option, color = inkColor)
                    Switch(
                        checked = bilingual,
                        onCheckedChange = {
                            if (isRemote) {
                                if (it) translating = true else translations = null
                            } else {
                                prefs = prefs.copy(showTranslations = it)
                                store.savePreferences(prefs)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Sx.ProtoSwitchOn)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Story Complete modal sheet
    if (showStoryComplete) {
        ModalBottomSheet(
            onDismissRequest = { showStoryComplete = false },
            containerColor = Sx.Paper,
            scrimColor = Sx.ProtoSheetBackdrop,
            shape = RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 21.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (isBook) "Page complete" else "Story complete", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
                val doneBuiltIn = finished.count { id -> JournalStories.all.any { it.id == id } }
                Text(
                    if (isRemote) story.title else "You’ve finished $doneBuiltIn of ${JournalStories.all.size} stories.",
                    style = SxType.Body,
                    color = Sx.Muted
                )
                PrimaryButton("Practice with ${coach.name}", onClick = {
                    showStoryComplete = false
                    onOpenCoach(story)
                })
                OutlineButton(if (isBook) "Back" else "Back to feed", onClick = {
                    showStoryComplete = false
                    onBack()
                }, borderColor = Sx.ProtoBtnOutline)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ReaderFooterBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(activeBg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = SxType.Nav.copy(fontSize = 12.sp), color = tint)
    }
}

@Composable
private fun ReaderOptionTiles(
    label: String,
    options: List<String>,
    selected: String,
    inkColor: Color,
    lineColor: Color,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = SxType.CardTitle, color = inkColor)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val isSelected = opt == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFDCEEE0) else Color.Transparent)
                        .border(1.dp, if (isSelected) Color(0xFF246441) else lineColor, RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { onSelect(opt) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        opt,
                        style = SxType.Body.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (isSelected) Color(0xFF1E3929) else inkColor
                    )
                }
            }
        }
    }
}

/**
 * Exact `coachView()` Reading Practice screen from `SpeakX-Line-Art (1).html`:
 * Read aloud, Quick check, and Retell the story with the learner's chosen Tutor!
 */
@Composable
fun TutorCoachActivitiesScreen(
    vm: SpeakXViewModel,
    story: JournalStory,
    onOpenTutorPicker: () -> Unit,
    onBackToStory: () -> Unit,
    onBack: () -> Unit
) {
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    var exercise by remember { mutableIntStateOf(0) } // 0=menu, 1=read aloud, 2=quick check, 3=retell
    var turnIdx by remember { mutableIntStateOf(0) }
    var quizPicked by remember { mutableStateOf<Int?>(null) }

    val modeLabel = when (exercise) {
        1 -> "Read aloud"
        2 -> "Quick check"
        3 -> "Retell the story"
        else -> "Reading practice"
    }
    val poseExpr = when {
        exercise == 2 && quizPicked == story.quizAnswerIndex -> "delighted"
        exercise == 2 && quizPicked != null -> "encouraging"
        exercise == 2 -> "curious"
        exercise > 0 -> "listening"
        else -> "ready"
    }

    BackHandler {
        if (exercise != 0) exercise = 0 else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ProtoIconButton(
                icon = SxIcons.ChevronLeft,
                contentDescription = "Back",
                onClick = { if (exercise != 0) exercise = 0 else onBack() }
            )
            Text(
                "Tutor ↗",
                style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Sx.BlueInk,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpenTutorPicker)
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 21.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                coach.name,
                style = SxType.Display.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                color = Sx.Ink
            )
            Text(modeLabel, style = SxType.Body, color = Sx.Muted)

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(225.dp)
                    .clip(RoundedCornerShape(topStart = CornerSize(48), topEnd = CornerSize(48), bottomStart = CornerSize(16.dp), bottomEnd = CornerSize(16.dp)))
                    .background(liveStageColor(coach.id)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    painter = painterResource(tutorExpressionRes(coach.id, poseExpr)),
                    contentDescription = coach.name,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxSize(0.95f)
                )
            }

            when (exercise) {
                0 -> {
                    Text(
                        story.title,
                        style = SxType.Title.copy(fontFamily = Serif),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    CoachActivityRow("Read aloud", "Listen and repeat", com.example.R.drawable.ill_lib_listening) {
                        turnIdx = 0; exercise = 1
                    }
                    CoachActivityRow("Quick check", "One question about the story", com.example.R.drawable.ill_lib_grammar) {
                        quizPicked = null; exercise = 2
                    }
                    CoachActivityRow("Retell the story", "Speak in your own words", com.example.R.drawable.ill_task_give_a_60_sec_opinion) {
                        exercise = 3
                    }
                }
                1 -> {
                    val line = story.lines[turnIdx.coerceIn(0, story.lines.lastIndex)]
                    Text("Sentence ${turnIdx + 1} of ${story.lines.size}", style = SxType.BodySmall, color = Sx.Muted)
                    Text(
                        line.en,
                        style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp, lineHeight = 29.sp),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Hear ${coach.name} read it",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk,
                        modifier = Modifier.clickable { vm.voice.speak(line.en, coach.geminiVoice, false, coach.id) }.padding(8.dp)
                    )
                    PrimaryButton("Record my voice", onClick = {
                        vm.showToast("Read it aloud clearly! Tap Next sentence when ready.")
                    })
                    OutlineButton(
                        if (turnIdx < story.lines.lastIndex) "Next sentence" else "Finish",
                        onClick = {
                            if (turnIdx < story.lines.lastIndex) turnIdx++ else {
                                vm.showToast("Reading complete!")
                                exercise = 0
                            }
                        },
                        borderColor = Sx.ProtoBtnOutline
                    )
                }
                2 -> {
                    Text(
                        story.quizQuestion,
                        style = SxType.Title.copy(fontFamily = Serif),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    story.quizOptions.forEachIndexed { idx, opt ->
                        val isRight = idx == story.quizAnswerIndex
                        val selected = quizPicked == idx
                        SxCard(
                            modifier = Modifier.fillMaxWidth(),
                            color = when {
                                selected && isRight -> Sx.GreenSoft
                                selected && !isRight -> Sx.ProtoPink
                                else -> Sx.White
                            },
                            borderColor = when {
                                selected && isRight -> Sx.ProtoCorrectLine
                                selected && !isRight -> Sx.ProtoWrongLine
                                else -> Sx.Line
                            },
                            shape = RoundedCornerShape(14.dp),
                            onClick = { quizPicked = idx }
                        ) {
                            Text(
                                opt,
                                style = SxType.Option,
                                color = Sx.Ink,
                                modifier = Modifier.fillMaxWidth().padding(15.dp)
                            )
                        }
                    }
                    if (quizPicked != null) {
                        val right = quizPicked == story.quizAnswerIndex
                        Text(
                            if (right) "Exactly! ${story.quizOptions[story.quizAnswerIndex]}." else "Try again. Look for the main idea.",
                            style = SxType.Body,
                            color = if (right) Sx.Green else Sx.Red,
                            textAlign = TextAlign.Center
                        )
                        if (right) PrimaryButton("More practice", { exercise = 0 })
                    }
                }
                3 -> {
                    Text("In your own words", style = SxType.BodySmall, color = Sx.Muted)
                    Text(
                        "What happened in this story?",
                        style = SxType.Title.copy(fontFamily = Serif),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    PrimaryButton("Start speaking", onClick = {
                        vm.showToast("Take a breath and tell the story in 3 short sentences.")
                    })
                    OutlineButton("View story", onBackToStory, borderColor = Sx.ProtoBtnOutline)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CoachActivityRow(
    title: String,
    subtitle: String,
    artRes: Int,
    onClick: () -> Unit
) {
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(13.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EditorialSvgArt(resId = artRes, contentDescription = null, width = 56.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = SxType.CardTitle, color = Sx.Ink)
                Text(subtitle, style = SxType.BodySmall, color = Sx.Muted)
            }
            Text("›", style = SxType.Title, color = Sx.Muted)
        }
    }
}
