package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.data.FreeBooksRepository
import com.example.data.ProgressEngine
import com.example.data.SavedWord
import com.example.data.Story
import com.example.data.WordLookupHelper
import com.example.data.WordLookupResult
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxProgressBar
import com.example.ui.components.SxTopBar
import com.example.ui.theme.Devanagari
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

@Composable
fun StoriesFeed(
    vm: SpeakXViewModel,
    back: () -> Unit,
    openStory: (Story) -> Unit,
    openLibrary: () -> Unit
) {
    val books by vm.storiesFeed.collectAsStateWithLifecycle()
    val category by vm.storyCategory.collectAsStateWithLifecycle()
    val selectedSource by vm.bookSource.collectAsStateWithLifecycle()
    val searchQuery by vm.bookSearchQuery.collectAsStateWithLifecycle()
    val loading by vm.storiesLoading.collectAsStateWithLifecycle()
    val notice by vm.storiesNotice.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filtered = remember(books, category, selectedSource, searchQuery) {
        books.filter { b ->
            val okSource = selectedSource == "All" || b.source.equals(selectedSource, ignoreCase = true)
            val okCat = category == "All" || b.category.equals(category, ignoreCase = true)
            val q = searchQuery.trim()
            val okQuery = q.isEmpty() ||
                b.title.contains(q, ignoreCase = true) ||
                b.author.contains(q, ignoreCase = true) ||
                b.summary.contains(q, ignoreCase = true)
            okSource && okCat && okQuery
        }
    }

    Sheet(
        header = {
            SxTopBar(
                onBack = back,
                trailing = {
                    Text(
                        "Saved (${savedWords.size})",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Sx.BlueWash)
                            .border(1.dp, Sx.BlueSoft, RoundedCornerShape(8.dp))
                            .clickable(onClick = openLibrary)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            ) {
                Text("Free Books", style = SxType.TopBar)
            }
        }
    ) {
        Gap(8)
        // Neo-Brutalist header card announcing the 5 verified public-domain sources
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.matchParentSize()
                    .padding(top = 4.dp, start = 4.dp)
                    .background(Sx.NeoInk, RoundedCornerShape(16.dp))
            )
            SxCard(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                color = Sx.NeoButter,
                borderColor = Sx.NeoInk,
                borderWidth = 2.dp,
                shape = RoundedCornerShape(16.dp),
                onClick = if (loading) null else vm::refreshStoriesFeed
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        MonoLabel("5 OPEN LIBRARIES · PD SAFE", color = Sx.NeoInk)
                        Gap(3)
                        Text(
                            "Real Free Books & Classics",
                            style = SxType.Title.copy(fontSize = 19.sp, lineHeight = 23.sp),
                            color = Sx.NeoInk
                        )
                        Gap(2)
                        Text(
                            "Google Books · Gutenberg · Standard Ebooks · Open Library · LibriVox",
                            style = SxType.BodySmall.copy(fontSize = 11.5.sp),
                            color = Sx.NeoInk.copy(alpha = 0.80f)
                        )
                    }
                    SxCard(
                        color = Sx.NeoInk,
                        borderColor = Sx.NeoInk,
                        shape = RoundedCornerShape(8.dp),
                        onClick = if (loading) null else vm::refreshStoriesFeed
                    ) {
                        Text(
                            if (loading) "…" else "Sync ↻",
                            style = SxType.ButtonSmall,
                            color = Sx.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        Gap(12)

        // Live Search bar across all 5 providers
        OutlinedTextField(
            value = searchQuery,
            onValueChange = vm::updateBookSearchQuery,
            placeholder = { Text("Search Tagore, Austen, Sherlock…", style = SxType.BodySmall, color = Sx.Muted) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Sx.White,
                unfocusedContainerColor = Sx.White,
                focusedBorderColor = Sx.Ink,
                unfocusedBorderColor = Sx.Line
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.searchFreeBooks() }),
            trailingIcon = {
                Text(
                    "Search",
                    style = SxType.ButtonSmall,
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { vm.searchFreeBooks() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (loading) {
            Gap(8)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        notice?.let {
            Gap(6)
            MonoLabel(it, color = Sx.BlueInk)
        }
        Gap(12)

        // Source provider filter chips
        MonoLabel("SOURCE", color = Sx.Muted)
        Gap(6)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FreeBooksRepository.sources.forEach { src ->
                val active = src == selectedSource
                SxCard(
                    color = if (active) Sx.BlueInk else Sx.White,
                    borderColor = if (active) Sx.BlueInk else Sx.Line,
                    shape = RoundedCornerShape(8.dp),
                    onClick = { vm.selectBookSource(src) }
                ) {
                    Text(
                        src,
                        style = SxType.ButtonSmall,
                        color = if (active) Sx.White else Sx.Ink,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Gap(10)

        // Category filter chips
        MonoLabel("SHELF", color = Sx.Muted)
        Gap(6)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FreeBooksRepository.categories.forEach { cat ->
                val active = cat == category
                SxCard(
                    color = if (active) Sx.Ink else Sx.CardSoft,
                    borderColor = if (active) Sx.Ink else Sx.Line,
                    shape = RoundedCornerShape(8.dp),
                    onClick = { vm.selectStoryCategory(cat) }
                ) {
                    Text(
                        cat,
                        style = SxType.ButtonSmall,
                        color = if (active) Sx.White else Sx.Ink,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Gap(14)

        if (filtered.isEmpty()) {
            NoteBox("No books matched this filter", color = Sx.WellSoft) {
                Text(
                    "Tap Search to query Google Books, Project Gutenberg, Open Library & LibriVox live, or switch Source back to All.",
                    style = SxType.BodySmall
                )
            }
            Gap(10)
            OutlineButton("Show All Sources", onClick = { vm.selectBookSource("All"); vm.updateBookSearchQuery("") })
        } else {
            filtered.forEach { book ->
                FreeBookCard(
                    book = book,
                    onOpen = { openStory(book) },
                    onOpenExternal = {
                        val target = book.readerUrl.ifBlank { book.sourceUrl }
                        if (target.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                            }
                        }
                    }
                )
                Gap(11)
            }
        }
        Gap(12)
    }
}

@Composable
private fun FreeBookCard(
    book: Story,
    onOpen: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val isAudio = book.source.equals("LibriVox", ignoreCase = true) || book.audioUrl.isNotBlank()
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(14.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            BookCoverThumb(
                title = book.title,
                coverUrl = book.coverUrl,
                source = book.source,
                modifier = Modifier.width(74.dp).aspectRatio(0.68f)
            )
            Column(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Chip(book.source, background = Sx.BlueWash, foreground = Sx.BlueInk)
                    if (book.isPublicDomainVerified) {
                        Chip("PD", background = Sx.GreenSoft, foreground = Sx.Green)
                    }
                }
                Gap(6)
                Text(
                    book.title,
                    style = SxType.Title.copy(fontSize = 18.sp, lineHeight = 22.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(2)
                val meta = buildString {
                    append(book.author)
                    if (book.publishYear > 0) append(" · ${book.publishYear}")
                }
                Text(
                    meta,
                    style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                    color = Sx.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(5)
                Text(
                    book.summary,
                    style = SxType.BodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = Sx.InkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(8)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (isAudio) "Read & Listen →" else "Read Book →",
                        style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium),
                        color = Sx.BlueInk
                    )
                    val extUrl = book.readerUrl.ifBlank { book.sourceUrl }
                    if (extUrl.startsWith("https://")) {
                        Text(
                            "${book.level} · Web ↗",
                            style = SxType.LabelMedium,
                            color = Sx.Muted,
                            modifier = Modifier.clickable(onClick = onOpenExternal).padding(2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookCoverThumb(
    title: String,
    coverUrl: String,
    source: String,
    modifier: Modifier = Modifier
) {
    val fallbackBg = when (source) {
        "Google Books" -> Sx.NeoPowder
        "Standard Ebooks" -> Sx.NeoLavender
        "Open Library" -> Sx.NeoSage
        "LibriVox" -> Sx.NeoCoral
        else -> Sx.NeoButter
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fallbackBg)
            .border(1.5.dp, Sx.NeoInk, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (coverUrl.startsWith("https://")) {
            SubcomposeAsyncImage(
                model = coverUrl,
                contentDescription = "Cover of $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { BookCoverFallback(title, source, fallbackBg) },
                error = { BookCoverFallback(title, source, fallbackBg) }
            )
        } else {
            BookCoverFallback(title, source, fallbackBg)
        }
    }
}

@Composable
private fun BookCoverFallback(title: String, source: String, bg: Color) {
    Column(
        modifier = Modifier.fillMaxSize().background(bg).padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(SxIcons.Book, contentDescription = null, tint = Sx.NeoInk, modifier = Modifier.size(18.dp))
        Text(
            title.take(26),
            style = SxType.LabelMedium.copy(fontSize = 8.sp, lineHeight = 10.sp),
            color = Sx.NeoInk,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            source.split(" ").first().uppercase(),
            style = SxType.Label.copy(fontSize = 7.sp),
            color = Sx.NeoInk.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}

private enum class ReaderSurface(val label: String) { PAPER("Paper"), WHITE("White"), SEPIA("Sepia") }

/**
 * Full public-domain Book Reader (Phase 3 — v1.0.33):
 *  - Adjustable font size (A- / A+) & Paper/White/Sepia themes
 *  - Long-press ANY word for live IPA + Hindi/Hinglish meaning + Pronounce + Save
 *  - Sticky bottom Read-Aloud TTS bar with progress indicator & paragraph counter
 *  - Direct external link to full Google Books / Gutenberg / Standard Ebooks / LibriVox edition
 */
@Composable
fun BookReaderScreen(vm: SpeakXViewModel, book: Story, back: () -> Unit) {
    val state by vm.story.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var fontSizeSp by rememberSaveable { mutableIntStateOf(16) }
    var readerTheme by rememberSaveable { mutableStateOf(ReaderSurface.PAPER) }
    val bgColor = when (readerTheme) {
        ReaderSurface.PAPER -> Sx.Paper
        ReaderSurface.WHITE -> Sx.White
        ReaderSurface.SEPIA -> Sx.CreamCard
    }

    Box(Modifier.fillMaxSize().background(bgColor)) {
        Sheet(
            header = {
                SxTopBar(
                    onBack = back,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "A−",
                                style = SxType.ButtonSmall,
                                color = Sx.Ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Sx.Well)
                                    .clickable { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                            Text(
                                "A+",
                                style = SxType.ButtonSmall,
                                color = Sx.Ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Sx.Well)
                                    .clickable { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                ) {
                    val topChip = if (book.publishYear > 0) "${book.source} · ${book.publishYear}" else "${book.source} · PD"
                    Chip(topChip, background = Sx.GreenSoft, foreground = Sx.Green)
                }
            },
            footer = {
                Actions {
                    SxCard(Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(48.dp)
                                    .clip(CircleShape)
                                    .background(Sx.Ink)
                                    .clickable(onClick = vm::toggleStory),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (state.playing) SxIcons.Pause else SxIcons.Play,
                                    if (state.playing) "Pause read aloud" else "Play read aloud",
                                    Modifier.size(20.dp),
                                    tint = Sx.White
                                )
                            }
                            Gutter(12)
                            Column(Modifier.weight(1f)) {
                                SxProgressBar(state.progress)
                                Gap(6)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MonoLabel("Para ${(state.paragraph + 1).coerceAtMost(book.paragraphs.size)} / ${book.paragraphs.size}")
                                    MonoLabel(ProgressEngine.formatClock((state.progress * book.durationSeconds).toInt()))
                                }
                            }
                        }
                    }
                }
            }
        ) {
            Gap(8)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                BookCoverThumb(
                    title = book.title,
                    coverUrl = book.coverUrl,
                    source = book.source,
                    modifier = Modifier.width(86.dp).aspectRatio(0.68f)
                )
                Column(Modifier.weight(1f)) {
                    MonoLabel("${book.level} · ${book.minutesLabel}", color = Sx.BlueInk)
                    Gap(4)
                    Text(book.title, style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 27.sp))
                    Gap(3)
                    Text(
                        "By ${book.author}",
                        style = SxType.Body.copy(fontStyle = FontStyle.Italic),
                        color = Sx.Muted
                    )
                    Gap(8)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReaderSurface.entries.forEach { mode ->
                            val active = readerTheme == mode
                            Text(
                                mode.label,
                                style = SxType.LabelMedium,
                                color = if (active) Sx.White else Sx.Ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Sx.Ink else Sx.Well)
                                    .clickable { readerTheme = mode }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Gap(12)
            Text(book.summary, style = SxType.BodySmall, color = Sx.Muted)
            Gap(8)
            NoteBox("Interactive Reader", labelColor = Sx.BlueInk, color = Sx.BlueWash) {
                Text(
                    "Long-press any word to hear its pronunciation, see Hindi/Hinglish meaning, and save it to your Notebook.",
                    style = SxType.BodySmall
                )
            }
            Gap(14)
            Hairline()
            Gap(10)
            book.paragraphs.forEachIndexed { idx, para ->
                InteractiveParagraph(
                    text = para,
                    highlighted = idx == state.paragraph,
                    fontSizeSp = fontSizeSp,
                    onTapParagraph = { vm.seekStory(idx) },
                    onWordLongPress = vm::lookupWord
                )
                Gap(6)
            }
            val externalTarget = book.audioUrl.ifBlank { book.readerUrl }.ifBlank { book.sourceUrl }
            if (externalTarget.startsWith("https://")) {
                Gap(12)
                OutlineButton(
                    text = if (book.audioUrl.isNotBlank()) "Listen Full Audiobook on LibriVox" else "Open Full Edition (${book.source})",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalTarget)))
                        }
                    },
                    icon = SxIcons.Book
                )
            }
            Gap(14)
            MonoLabel("Rights: ${book.licenceLabel} · US ≤1930 / IN death ≤1965", color = Sx.Muted)
            Gap(16)
        }
    }

    lookupResult?.let { result ->
        val cleanId = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase() }
        val isSaved = savedWords.any { it.id.equals(cleanId, ignoreCase = true) }
        WordActionSheet(
            result = result,
            loading = lookupLoading,
            isSaved = isSaved,
            onPronounce = { vm.pronounceWord(result.word) },
            onToggleSave = { vm.toggleSaveWord(result, book.title) },
            onDismiss = vm::clearLookup
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun InteractiveParagraph(
    text: String,
    highlighted: Boolean = false,
    fontSizeSp: Int = 15,
    onTapParagraph: (() -> Unit)? = null,
    onWordLongPress: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onTapParagraph != null) Modifier.clickable(onClick = onTapParagraph) else Modifier)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        tokens.forEach { token ->
            Text(
                text = token,
                style = SxType.Body.copy(
                    fontFamily = Serif,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp + 9).sp
                ),
                color = if (highlighted) Sx.BlueInk else Sx.Ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .combinedClickable(
                        onClick = { onTapParagraph?.invoke() },
                        onLongClick = {
                            val clean = WordLookupHelper.cleanWord(token)
                            if (clean.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onWordLongPress(clean)
                            }
                        }
                    )
                    .padding(horizontal = 1.dp, vertical = 1.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordActionSheet(
    result: WordLookupResult,
    loading: Boolean,
    isSaved: Boolean,
    onPronounce: () -> Unit,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Sx.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    MonoLabel(
                        result.partOfSpeech.ifBlank { "Selected word" },
                        color = Sx.BlueInk
                    )
                    Text(result.word, style = SxType.Display)
                    if (result.ipa.isNotBlank()) {
                        Text(result.ipa, style = SxType.MonoRow, color = Sx.Muted)
                    }
                }
                SxCard(
                    modifier = Modifier.size(46.dp),
                    color = Sx.Well,
                    borderColor = Sx.Ink,
                    shape = CircleShape,
                    onClick = onPronounce
                ) {
                    Icon(
                        SxIcons.Volume,
                        contentDescription = "Pronounce ${result.word}",
                        modifier = Modifier.align(Alignment.Center).size(20.dp),
                        tint = Sx.Ink
                    )
                }
            }
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Fetching definition and translation…", style = SxType.BodySmall, color = Sx.Muted)
            } else {
                if (result.translation.isNotBlank()) {
                    NoteBox("Translation · ${result.targetLanguage}", labelColor = Sx.BlueInk, color = Sx.BlueWash) {
                        Text(
                            result.translation,
                            style = if (result.targetLanguage.equals("English", true)) {
                                SxType.Body
                            } else {
                                SxType.Hindi.copy(fontFamily = Devanagari, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            },
                            color = Sx.Ink
                        )
                    }
                }
                if (result.definition.isNotBlank()) {
                    NoteBox("Definition", color = Sx.WellSoft) {
                        Text(result.definition, style = SxType.Body)
                        if (result.example.isNotBlank()) {
                            Gap(6)
                            Text(
                                "“${result.example}”",
                                style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                                color = Sx.Muted
                            )
                        }
                    }
                }
                result.error?.let {
                    Text(it, style = SxType.BodySmall, color = Sx.Muted)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    OutlineButton("Pronounce", onClick = onPronounce, icon = SxIcons.Volume, borderColor = Sx.Ink)
                }
                Box(Modifier.weight(1f)) {
                    PrimaryButton(
                        text = if (isSaved) "Saved ✓" else "Save Word",
                        onClick = onToggleSave
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun SavedLibrary(
    vm: SpeakXViewModel,
    back: () -> Unit,
    openStories: () -> Unit
) {
    val words by vm.savedWords.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    var queue by remember { mutableStateOf<List<SavedWord>?>(null) }
    val currentQueue = queue
    if (currentQueue != null) {
        WordReviewSession(currentQueue, onExit = { queue = null }, onRate = { id, remembered ->
            vm.rateWord(id, remembered)
            queue = currentQueue.drop(1)
        })
        return
    }
    Sheet(header = { Top(back, "Saved Library") }) {
        Gap(8)
        MonoLabel("${words.size} saved words", color = Sx.BlueInk)
        Gap(4)
        Text("Your Wordbook", style = SxType.Display)
        Text(
            "Words you long-press and save while reading free books appear here.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )
        Gap(16)
        if (words.isEmpty()) {
            NoteBox("Library is empty", color = Sx.WellSoft) {
                Text(
                    "Open any classic from Free Books and long-press a word to translate, hear it, and save it here.",
                    style = SxType.Body
                )
            }
            Gap(14)
            PrimaryButton("Browse Free Books", onClick = openStories)
        } else {
            words.forEach { entry ->
                SavedWordCard(
                    entry = entry,
                    onPronounce = { vm.pronounceWord(entry.word) },
                    onRemove = { vm.removeSavedWord(entry.id) }
                )
                Gap(10)
            }
        }
        Gap(16)
    }
}

@Composable
private fun SavedWordCard(
    entry: SavedWord,
    onPronounce: () -> Unit,
    onRemove: () -> Unit
) {
    SxCard(Modifier.fillMaxWidth(), color = Sx.White) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.word,
                        style = SxType.Title.copy(fontSize = 21.sp, lineHeight = 25.sp)
                    )
                    if (entry.ipa.isNotBlank() || entry.partOfSpeech.isNotBlank()) {
                        Text(
                            listOf(entry.partOfSpeech, entry.ipa).filter { it.isNotBlank() }.joinToString(" · "),
                            style = SxType.MonoBody,
                            color = Sx.Muted
                        )
                    }
                }
                SxCard(
                    Modifier.size(38.dp),
                    color = Sx.Well,
                    borderColor = Sx.Line,
                    shape = CircleShape,
                    onClick = onPronounce
                ) {
                    Icon(SxIcons.Volume, "Pronounce ${entry.word}", Modifier.align(Alignment.Center).size(17.dp))
                }
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = onRemove) {
                    Text("Remove", style = SxType.ButtonSmall, color = Sx.Red)
                }
            }
            if (entry.translation.isNotBlank()) {
                Gap(6)
                Text(
                    "${entry.targetLanguage}: ${entry.translation}",
                    style = SxType.Hindi.copy(fontWeight = FontWeight.Medium),
                    color = Sx.BlueInk
                )
            }
            if (entry.definition.isNotBlank()) {
                Gap(4)
                Text(entry.definition, style = SxType.BodySmall, color = Sx.InkSoft)
            }
            if (entry.sourceTitle.isNotBlank()) {
                Gap(8)
                Hairline(color = Sx.Divider)
                Gap(6)
                MonoLabel("From · ${entry.sourceTitle}", color = Sx.Muted)
            }
        }
    }
}

@Composable
private fun WordReviewSession(words: List<SavedWord>, onExit: () -> Unit, onRate: (String, Boolean) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onExit)
    val word = words.firstOrNull()
    var revealed by remember(word?.id) { mutableStateOf(false) }
    Sheet(header = { Top(onExit, "Word review") }) {
        Gap(16)
        if (word == null) {
            Text("Review complete", style = SxType.Display)
            Text("Come back later for your next review.", style = SxType.Body)
            Gap(16)
            PrimaryButton("Done", onClick = onExit)
        } else {
            MonoLabel("Remaining: " + words.size, color = Sx.BlueInk)
            Gap(8)
            Text(word.word, style = SxType.Display)
            Text("Recall the meaning before revealing the answer.", style = SxType.Body)
            Gap(16)
            if (revealed) {
                Text(word.definition.ifBlank { word.translation.ifBlank { "No definition saved." } }, style = SxType.Body)
                if (word.translation.isNotBlank()) Text(word.translation, style = SxType.Hindi)
                Gap(12)
                PrimaryButton("Remembered", onClick = { onRate(word.id, true) })
                TextButton(onClick = { onRate(word.id, false) }) { Text("Practice again") }
            } else {
                PrimaryButton("Reveal meaning", onClick = { revealed = true })
            }
        }
    }
}
