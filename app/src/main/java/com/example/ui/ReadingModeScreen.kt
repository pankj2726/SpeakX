package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.DeviceTranslator
import com.example.data.JournalTranslator
import com.example.data.ReaderHighlight
import com.example.data.ReaderLine
import com.example.data.UserProfile
import com.example.ui.components.ArticleBodySkeleton
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.OriginalArticleImage
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxBottomSheet
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.liveStageColor
import com.example.ui.components.tutorExpressionRes
import com.example.ui.theme.Devanagari
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Unified pixel-exact Reading Mode used across **Stories**, **Web Articles**, AND **Free Books**:
 * - `.xbar` top bar (Back, optional book `Save/Offline` chip, `Aa`, Bookmark)
 * - `2.dp` coral reading progress bar (`#meterX`)
 * - Paper / Sepia / Night independent palettes
 * - Sentence-level Newsreader typography with dotted underline & 4-color highlights
 * - Integrated **Pronounce** + **Translate** (built-in bilingual + on-device Hindi) + **Highlight**
 * - Inline bilingual toggle in `.xfoot` (`Listen` | `Translate` | `Practice`)
 * - Purple `#E5E0F8` `Read with {Tutor}` card opening Tutor Reading Activities
 * - Primary CTA uses **`Continue reading`** everywhere (next page for books, next story for stories!)
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReadingModeScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    story: JournalStory,
    onBack: () -> Unit,
    onOpenNextStory: ((JournalStory) -> Unit)? = null,
    onOpenCoach: (JournalStory) -> Unit,
    onBookmarkChanged: (() -> Unit)? = null,
    // Optional book-mode extensions so BookReaderScreen shares 100% of this exact reading experience:
    progressFractionOverride: Float? = null,
    pageMetaOverride: String? = null,
    primaryButtonLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onPrevPage: (() -> Unit)? = null,
    topRightExtra: (@Composable (inkColor: Color, surfaceColor: Color, lineColor: Color) -> Unit)? = null,
    inlineHeaderBanner: (@Composable (inkColor: Color, mutedColor: Color, lineColor: Color, surfaceColor: Color) -> Unit)? = null,
    inlineIllustrations: Map<Int, @Composable (lineColor: Color, mutedColor: Color, cardColor: Color) -> Unit> = emptyMap(),
    extraFooterContent: (@Composable (inkColor: Color, mutedColor: Color) -> Unit)? = null,
    hideDefaultHero: Boolean = false
) {
    androidx.compose.runtime.key(story.id) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember { JournalReaderStore(context) }
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()

    var prefs by remember { mutableStateOf(store.preferences()) }
    var bookmarks by remember { mutableStateOf(store.bookmarkedStoryIds()) }
    var finished by remember { mutableStateOf(store.finishedStoryIds()) }
    var highlights by remember { mutableStateOf(store.highlights()) }
    var activeStory by remember(story.id) { mutableStateOf(story) }
    var loadingArticle by remember(story.id) {
        mutableStateOf(story.isWebArticle && story.sourceUrl.startsWith("http") && story.lines.size <= 2)
    }
    val liveTranslations = remember(story.id, activeStory.lines) { mutableStateMapOf<Int, String>() }

    LaunchedEffect(story.id) {
        if (story.isWebArticle && story.sourceUrl.startsWith("http") && story.lines.size <= 2) {
            loadingArticle = true
            val stubPost = BlogPost(
                id = story.id.removePrefix("web-"),
                title = story.title,
                author = story.sourceLabel,
                platform = story.category,
                topic = story.category,
                excerpt = story.lines.firstOrNull()?.en.orEmpty(),
                body = story.lines.joinToString("\n\n") { it.en },
                readMinutes = story.readMinutes,
                url = story.sourceUrl,
                bannerUrl = story.imageUrl
            )
            val content = kotlinx.coroutines.withTimeoutOrNull(9500L) {
                runCatching { BlogFeedRepository.fetchFullArticleContent(stubPost) }.getOrNull()
            }
            if (content != null && (content.blocks.isNotEmpty() || content.heroImageUrl.isNotBlank())) {
                activeStory = JournalStories.fromBlogPost(stubPost, content).copy(id = story.id)
            }
            loadingArticle = false
        }
    }

    var showAaSheet by remember { mutableStateOf(false) }
    var selectedLineIndex by remember { mutableStateOf<Int?>(null) }
    var speakingIndex by remember { mutableIntStateOf(-1) }
    var showStoryComplete by remember { mutableStateOf(false) }
    var focusWord by remember { mutableStateOf("") }
    var noteDraft by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    val scrollState = rememberScrollState(initial = store.scrollPosition(story.id))
    val scrollFraction by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) 1f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
    }
    val readFraction = (progressFractionOverride ?: scrollFraction).coerceIn(0.03f, 1f)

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

    var translatingStory by remember(story.id) { mutableStateOf(false) }
    val translationHelp = "Hindi translation paused. The first download needs internet and free storage. Tap Translate again to retry."
    LaunchedEffect(story.id, activeStory.lines, prefs.showTranslations) {
        if (!prefs.showTranslations) return@LaunchedEffect
        val pending = activeStory.lines.indices.filter { idx ->
            val line = activeStory.lines[idx]
            JournalTranslator.cached(line.en)?.let { liveTranslations[idx] = it }
            line.en.isNotBlank() && line.hi.isBlank() && line.hinglish.isBlank() && liveTranslations[idx].isNullOrBlank()
        }
        if (pending.isEmpty()) return@LaunchedEffect
        translatingStory = true
        try {
            val complete = DeviceTranslator.translatePassages(pending, { activeStory.lines[it].en }) { idx, hi ->
                JournalTranslator.cacheHindi(activeStory.lines[idx].en, hi)
                liveTranslations[idx] = hi
            }
            if (!complete) vm.showToast(translationHelp)
        } finally {
            translatingStory = false
        }
    }

    // Auto-narration driver (Live Gemini TTS only)
    LaunchedEffect(speakingIndex) {
        if (speakingIndex in activeStory.lines.indices) {
            val line = activeStory.lines[speakingIndex]
            val played = vm.voice.speakAndAwait(line.en, coach.geminiVoice, prefs.voiceSpeed < 0.9f, coach.id)
            coroutineContext.ensureActive()
            if (!played) {
                speakingIndex = -1
                vm.showToast(vm.voice.voiceError.value ?: "Could not play ${coach.name}'s voice. Check your connection and retry.")
                return@LaunchedEffect
            }
            if (speakingIndex == activeStory.lines.lastIndex) {
                speakingIndex = -1
            } else {
                speakingIndex++
            }
        }
    }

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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            topRightExtra?.invoke(inkColor, surfaceColor, lineColor)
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
                        if (!isBookmarked) store.keep(activeStory)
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

        // Exact `.trackX` + `#meterX` coral scroll/page bar (2.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(lineColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(readFraction)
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
            if (inlineHeaderBanner != null) {
                inlineHeaderBanner(inkColor, mutedColor, lineColor, surfaceColor)
            } else {
                Text(
                    pageMetaOverride ?: "${story.category} · ${story.readMinutes} min",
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
                            if (story.sourceUrl.startsWith("https://", ignoreCase = true)) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.sourceUrl)))
                                }
                            }
                        }
                    )
                }
            }

            // Original source featured image (preserves aspect ratio); falls back to app SVG ONLY when unavailable
            if (!hideDefaultHero) {
                val heroUrl = activeStory.imageUrl
                if (heroUrl.startsWith("https://") || heroUrl.startsWith("http://")) {
                    OriginalArticleImage(
                        imageUrl = heroUrl,
                        contentDescription = activeStory.title,
                        cornerRadius = 17.dp,
                        modifier = Modifier.padding(vertical = 15.dp),
                        fallbackContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 15.dp)
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(activeStory.pastelColor),
                                contentAlignment = Alignment.Center
                            ) {
                                EditorialSvgArt(
                                    resId = activeStory.artRes,
                                    contentDescription = activeStory.title,
                                    width = 215.dp,
                                    containerColor = Color.Transparent,
                                    borderColor = Color.Transparent
                                )
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp)
                            .height(155.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(activeStory.pastelColor),
                        contentAlignment = Alignment.Center
                    ) {
                        EditorialSvgArt(
                            resId = activeStory.artRes,
                            contentDescription = activeStory.title,
                            width = 215.dp,
                            containerColor = Color.Transparent,
                            borderColor = Color.Transparent
                        )
                    }
                }
            }

            if (loadingArticle) {
                ArticleBodySkeleton()
            }

            // Optional book illustration at slot -1 (top of page)
            inlineIllustrations[-1]?.let { plate ->
                Spacer(Modifier.height(8.dp))
                plate(lineColor, mutedColor, surfaceColor)
                Spacer(Modifier.height(12.dp))
            }

            // Sentence-by-sentence bilingual Newsreader text (`#textX`)
            activeStory.lines.forEachIndexed { idx, line ->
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
                        .padding(bottom = if (prefs.showTranslations) 14.dp else 12.dp)
                        .combinedClickable(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.voice.stopSpeaking()
                                speakingIndex = -1
                                selectedLineIndex = idx
                                focusWord = line.vocabWord
                                noteDraft = hl?.note.orEmpty()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                vm.voice.stopSpeaking()
                                speakingIndex = -1
                                selectedLineIndex = idx
                                focusWord = line.vocabWord
                                noteDraft = hl?.note.orEmpty()
                            }
                        )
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
                    if (prefs.showTranslations) {
                        val transText = when {
                            p.anchorLanguage == AnchorLanguage.HINGLISH && line.hinglish.isNotBlank() -> line.hinglish
                            line.hi.isNotBlank() -> line.hi
                            !hl?.translationHi.isNullOrBlank() -> hl!!.translationHi
                            else -> liveTranslations[idx].orEmpty()
                        }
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

                if (line.inlineImageUrl.startsWith("https://") || line.inlineImageUrl.startsWith("http://")) {
                    OriginalArticleImage(
                        imageUrl = line.inlineImageUrl,
                        contentDescription = line.inlineImageAlt.ifBlank { activeStory.title },
                        cornerRadius = 14.dp,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                inlineIllustrations[idx]?.let { plate ->
                    plate(lineColor, mutedColor, surfaceColor)
                    Spacer(Modifier.height(12.dp))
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

            extraFooterContent?.let { extra ->
                Spacer(Modifier.height(12.dp))
                extra(inkColor, mutedColor)
            }

            Spacer(Modifier.height(16.dp))
            // Unified "Continue reading" CTA (replaces "Finish reading" everywhere!)
            val btnLabel = primaryButtonLabel ?: when {
                isDone && !story.isWebArticle -> "Continue reading →"
                isDone -> "Back to feed"
                else -> "Continue reading"
            }
            if (onPrevPage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlineButton(
                        text = "← Previous",
                        onClick = onPrevPage,
                        modifier = Modifier.weight(0.85f),
                        borderColor = lineColor,
                        height = 48.dp
                    )
                    PrimaryButton(
                        text = btnLabel,
                        onClick = {
                            if (onPrimaryAction != null) {
                                onPrimaryAction()
                            } else {
                                store.keep(activeStory)
                                finished = store.markFinished(story.id)
                                showStoryComplete = true
                            }
                        },
                        modifier = Modifier.weight(1.15f)
                    )
                }
            } else {
                PrimaryButton(
                    text = btnLabel,
                    onClick = {
                        if (onPrimaryAction != null) {
                            onPrimaryAction()
                        } else if (isDone) {
                            if (!story.isWebArticle && onOpenNextStory != null) {
                                val pool = (store.aiStories() + JournalStories.all).distinctBy { it.id }
                                val idx = pool.indexOfFirst { it.id == story.id }
                                val next = pool[(idx + 1).coerceAtLeast(0) % pool.size]
                                onOpenNextStory(next)
                            } else onBack()
                        } else {
                            store.keep(activeStory)
                            finished = store.markFinished(story.id)
                            if (!story.isWebArticle && onOpenNextStory != null) {
                                showStoryComplete = true
                            } else {
                                onBack()
                                vm.showToast("Saved to Finished")
                            }
                        }
                    }
                )
            }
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
                    label = if (translatingStory) "Translating…" else "Translate",
                    tint = if (prefs.showTranslations) blueInk else inkColor,
                    activeBg = if (prefs.showTranslations) surfaceColor else Color.Transparent,
                    onClick = {
                        val next = prefs.copy(showTranslations = !prefs.showTranslations)
                        prefs = next
                        store.savePreferences(next)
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

    // Integrated **Pronounce + Translate + Highlight** bottom sheet (`chooseX`)
    val activeIdx = selectedLineIndex
    if (activeIdx != null && activeIdx in activeStory.lines.indices) {
        val line: ReaderLine = activeStory.lines[activeIdx]
        val key = "${story.id}-$activeIdx"
        val existingHl = highlights[key]
        val wordToAct = focusWord.ifBlank { line.vocabWord }
        val isWordSaved = savedWords.any { it.word.equals(wordToAct, ignoreCase = true) }

        val liveTranslated = existingHl?.translationHi?.takeIf { it.isNotBlank() }
            ?: liveTranslations[activeIdx] ?: JournalTranslator.cached(line.en).orEmpty()
        var translating by remember(activeIdx, story.id) { mutableStateOf(false) }
        var transError by remember(activeIdx, story.id) { mutableStateOf<String?>(null) }
        var useHinglish by remember(activeIdx) { mutableStateOf(p.anchorLanguage == AnchorLanguage.HINGLISH) }

        fun runLiveTranslate() {
            if (translating) return
            if (line.hi.isNotBlank() || line.hinglish.isNotBlank()) {
                useHinglish = !useHinglish
                return
            }
            if (liveTranslated.isNotBlank()) return
            translating = true
            transError = null
        }

        LaunchedEffect(story.id, activeIdx, line.en, translating) {
            if (translating) {
                val hi = DeviceTranslator.translate(line.en, "en", "hi")
                if (hi == null) transError = translationHelp
                else {
                    JournalTranslator.cacheHindi(line.en, hi)
                    liveTranslations[activeIdx] = hi
                }
                translating = false
            }
        }

        val displayTranslation = when {
            useHinglish && line.hinglish.isNotBlank() -> line.hinglish
            line.hi.isNotBlank() -> line.hi
            line.hinglish.isNotBlank() -> line.hinglish
            else -> liveTranslated
        }

        SxBottomSheet(
            onDismissRequest = { selectedLineIndex = null; vm.voice.stopSpeaking() },
            containerColor = bgColor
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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        focusWord = cleaned
                                        vm.voice.speak(cleaned, coach.geminiVoice, false, coach.id)
                                    }
                                }
                                .padding(horizontal = 2.dp)
                        )
                    }
                }

                // Translation output box (built-in Hindi/Hinglish OR on-device Hindi)
                when {
                    translating -> Text("Translating to Hindi…", style = SxType.BodySmall, color = blueInk)
                    displayTranslation.isNotBlank() -> Text(
                        displayTranslation,
                        style = SxType.Hindi.copy(fontSize = 16.sp, lineHeight = 25.sp),
                        color = inkColor
                    )
                    transError != null -> Text(transError!!, style = SxType.BodySmall, color = Sx.Red)
                }

                // Integrated action bar right inside Highlight sheet: Pronounce | Slowly | Translate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightActionPill(
                        label = "Pronounce",
                        icon = SxIcons.Volume,
                        bg = surfaceColor,
                        fg = inkColor,
                        border = lineColor,
                        onClick = { vm.voice.speak(line.en, coach.geminiVoice, false, coach.id) },
                        modifier = Modifier.weight(1f)
                    )
                    HighlightActionPill(
                        label = "Slowly",
                        icon = SxIcons.Play,
                        bg = surfaceColor,
                        fg = inkColor,
                        border = lineColor,
                        onClick = { vm.voice.speak(line.en, coach.geminiVoice, true, coach.id) },
                        modifier = Modifier.weight(0.85f)
                    )
                    HighlightActionPill(
                        label = when {
                            translating -> "…"
                            line.hi.isNotBlank() && useHinglish -> "हिन्दी"
                            line.hi.isNotBlank() -> "Hinglish"
                            else -> "Translate"
                        },
                        icon = SxIcons.Book,
                        bg = if (displayTranslation.isNotBlank()) Sx.BlueSoft else surfaceColor,
                        fg = if (displayTranslation.isNotBlank()) Sx.BlueInk else inkColor,
                        border = if (displayTranslation.isNotBlank()) Sx.BlueInk else lineColor,
                        onClick = { runLiveTranslate() },
                        modifier = Modifier.weight(1f)
                    )
                }

                Hairline(color = lineColor)
                // 4-color highlight swatches — preserves `translationHi` inside saved highlight!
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
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    store.keep(activeStory)
                                    highlights = store.saveHighlight(
                                        ReaderHighlight(
                                            key = key,
                                            storyId = story.id,
                                            lineIndex = activeIdx,
                                            colorIndex = cIdx,
                                            note = noteDraft.trim(),
                                            sentence = line.en,
                                            storyTitle = story.title,
                                            translationHi = displayTranslation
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
                            store.keep(activeStory)
                            highlights = store.saveHighlight(
                                ReaderHighlight(
                                    key = key,
                                    storyId = story.id,
                                    lineIndex = activeIdx,
                                    colorIndex = existingHl?.colorIndex ?: 0,
                                    note = noteDraft.trim(),
                                    sentence = line.en,
                                    storyTitle = story.title,
                                    translationHi = displayTranslation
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
        SxBottomSheet(
            onDismissRequest = { showAaSheet = false },
            containerColor = bgColor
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
                        checked = prefs.showTranslations,
                        onCheckedChange = {
                            val next = prefs.copy(showTranslations = it)
                            prefs = next
                            store.savePreferences(next)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Sx.ProtoSwitchOn)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Story Complete modal sheet (with Continue reading straight to next story!)
    if (showStoryComplete) {
        SxBottomSheet(
            onDismissRequest = { showStoryComplete = false },
            containerColor = Sx.Paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 21.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Story complete", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
                val pool = (store.aiStories() + JournalStories.all).distinctBy { it.id }
                val doneBuiltIn = finished.count { id -> pool.any { it.id == id } }
                Text(
                    "You’ve finished $doneBuiltIn of ${pool.size} stories.",
                    style = SxType.Body,
                    color = Sx.Muted
                )
                if (onOpenNextStory != null) {
                    PrimaryButton("Continue reading next story →", onClick = {
                        showStoryComplete = false
                        val idx = pool.indexOfFirst { it.id == story.id }
                        val next = pool[(idx + 1).coerceAtLeast(0) % pool.size]
                        onOpenNextStory(next)
                    })
                }
                OutlineButton("Practice with ${coach.name}", onClick = {
                    showStoryComplete = false
                    onOpenCoach(story)
                }, borderColor = Sx.ProtoBtnOutline)
                OutlineButton("Back to feed", onClick = {
                    showStoryComplete = false
                    onBack()
                }, borderColor = Sx.ProtoBtnOutline)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    }
}

@Composable
private fun HighlightActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Text(label, style = SxType.ButtonSmall.copy(fontSize = 12.sp), color = fg, maxLines = 1)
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
    val scope = rememberCoroutineScope()
    var exercise by remember { mutableIntStateOf(0) }
    var turnIdx by remember { mutableIntStateOf(0) }
    var quizPicked by remember { mutableStateOf<Int?>(null) }
    var aiQuiz by remember(story.id) { mutableStateOf<com.example.data.StoryQuizContent?>(null) }
    var quizLoading by remember(story.id) { mutableStateOf(false) }
    var quizError by remember(story.id) { mutableStateOf<String?>(null) }
    var retellDraft by remember(story.id) { mutableStateOf("") }
    var retellReply by remember(story.id) { mutableStateOf<String?>(null) }
    var retellError by remember(story.id) { mutableStateOf<String?>(null) }
    var retellLoading by remember(story.id) { mutableStateOf(false) }

    val activeQuizQuestion = aiQuiz?.question ?: story.quizQuestion
    val activeQuizOptions = aiQuiz?.options?.takeIf { it.isNotEmpty() } ?: story.quizOptions
    val activeQuizAnswerIndex = aiQuiz?.answerIndex ?: story.quizAnswerIndex

    fun loadGeminiQuiz() {
        if (quizLoading) return
        quizLoading = true
        quizError = null
        quizPicked = null
        scope.launch {
            when (val res = vm.tutorService.generateStoryQuiz(story.title, story.lines.map { it.en })) {
                is com.example.data.TutorResult.Success -> aiQuiz = res.value
                is com.example.data.TutorResult.Failure -> quizError = res.error.userMessage
            }
            quizLoading = false
        }
    }

    LaunchedEffect(exercise, story.id) {
        if (exercise == 2 && activeQuizOptions.isEmpty() && !quizLoading && quizError == null) {
            loadGeminiQuiz()
        }
    }

    val modeLabel = when (exercise) {
        1 -> "Read aloud"
        2 -> "Quick check"
        3 -> "Retell the story"
        else -> "Reading practice"
    }
    val poseExpr = when {
        exercise == 2 && quizPicked == activeQuizAnswerIndex && activeQuizOptions.isNotEmpty() -> "delighted"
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
                    when {
                        quizLoading -> {
                            Text("Creating a comprehension question with Gemini…", style = SxType.Body, color = Sx.Muted, textAlign = TextAlign.Center)
                        }
                        quizError != null && activeQuizOptions.isEmpty() -> {
                            Text(quizError!!, style = SxType.Body, color = Sx.Red, textAlign = TextAlign.Center)
                            PrimaryButton("Retry with Gemini", onClick = { loadGeminiQuiz() })
                        }
                        activeQuizOptions.isEmpty() -> {
                            Text("Generate a real comprehension check for this story.", style = SxType.Body, color = Sx.Muted, textAlign = TextAlign.Center)
                            PrimaryButton("Generate quiz", onClick = { loadGeminiQuiz() })
                        }
                        else -> {
                            Text(
                                activeQuizQuestion,
                                style = SxType.Title.copy(fontFamily = Serif),
                                color = Sx.Ink,
                                textAlign = TextAlign.Center
                            )
                            activeQuizOptions.forEachIndexed { idx, opt ->
                                val isRight = idx == activeQuizAnswerIndex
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
                                val right = quizPicked == activeQuizAnswerIndex
                                Text(
                                    if (right) "Exactly! ${activeQuizOptions[activeQuizAnswerIndex]}." else "Try again. Look for the main idea.",
                                    style = SxType.Body,
                                    color = if (right) Sx.Green else Sx.Red,
                                    textAlign = TextAlign.Center
                                )
                                aiQuiz?.explanationHi?.takeIf { right && it.isNotBlank() }?.let { note ->
                                    Text(note, style = SxType.Hindi.copy(fontSize = 14.sp), color = Sx.Muted, textAlign = TextAlign.Center)
                                }
                                if (right) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlineButton("New question", { loadGeminiQuiz() }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                        PrimaryButton("More practice", { exercise = 0 }, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    Text("In your own words", style = SxType.BodySmall, color = Sx.Muted)
                    Text(
                        "What happened in “${story.title}”?",
                        style = SxType.Title.copy(fontFamily = Serif),
                        color = Sx.Ink,
                        textAlign = TextAlign.Center
                    )
                    ProtoTextField(
                        value = retellDraft,
                        onValueChange = { retellDraft = it.take(500); retellError = null },
                        placeholder = "Summarize the story in 2–3 English sentences…",
                        singleLine = false,
                        minHeight = 96.dp
                    )
                    PrimaryButton(
                        if (retellLoading) "Getting feedback…" else "Get ${coach.name}'s feedback",
                        onClick = {
                            val clean = retellDraft.trim()
                            if (clean.isBlank() || retellLoading) return@PrimaryButton
                            retellLoading = true
                            retellError = null
                            scope.launch {
                                val passage = story.lines.take(8).joinToString(" ") { it.en }.take(1800)
                                val res = vm.tutorService.replyWithActivity(
                                    turns = listOf(true to "I read \"${story.title}\" ($passage). My retelling: $clean. Please give gentle feedback in 2 short sentences plus one Hindi tip."),
                                    lessonTopic = "Retelling: ${story.title}"
                                )
                                when (res) {
                                    is com.example.data.TutorResult.Success -> {
                                        retellReply = res.value.text
                                        vm.voice.speak(res.value.text, coach.geminiVoice, false, coach.id)
                                    }
                                    is com.example.data.TutorResult.Failure -> {
                                        retellError = res.error.userMessage
                                    }
                                }
                                retellLoading = false
                            }
                        },
                        enabled = retellDraft.isNotBlank() && !retellLoading
                    )
                    retellReply?.let { reply ->
                        SxCard(Modifier.fillMaxWidth(), Sx.GreenSoft, Sx.ProtoCorrectLine, shape = RoundedCornerShape(14.dp)) {
                            Text(reply, style = SxType.Body, color = Sx.Ink, modifier = Modifier.padding(14.dp))
                        }
                    }
                    retellError?.let { err ->
                        Text(err, style = SxType.BodySmall, color = Sx.Red, textAlign = TextAlign.Center)
                    }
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
