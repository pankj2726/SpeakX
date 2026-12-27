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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.BookBlock
import com.example.data.BookOfflineStore
import com.example.data.FreeBooksRepository
import com.example.data.ProgressEngine
import com.example.data.PublicDomainGuard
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
import java.io.File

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
    val loadingMore by vm.booksLoadingMore.collectAsStateWithLifecycle()
    val notice by vm.storiesNotice.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedBookIds.collectAsStateWithLifecycle()
    val downloadProgress by vm.bookDownloadProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pendingDeleteBook by remember { mutableStateOf<Story?>(null) }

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

    // Endless BookStore infinite scroll trigger (loads next page across all 5 open providers!)
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total >= 6 && last >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, loading, loadingMore, selectedSource, category) {
        if (shouldLoadMore && !loading && !loadingMore && filtered.size >= 4) {
            vm.loadMoreFreeBooks()
        }
    }

    Column(Modifier.fillMaxSize().background(Sx.Paper)) {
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

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item(key = "header_banner") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.ui.components.ProtoTile(
                        Modifier.fillMaxWidth(),
                        color = Sx.ProtoYellow,
                        onClick = if (loading) null else vm::refreshStoriesFeed
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.example.ui.components.EditorialSvgArt(
                                resId = com.example.R.drawable.ill_lib_books,
                                contentDescription = "Free Books",
                                width = 62.dp
                            )
                            Column(Modifier.weight(1f)) {
                                MonoLabel("${books.size} FREE BOOKS", color = Sx.InkSoft)
                                Gap(3)
                                Text(
                                    "Real Free Books & Classics",
                                    style = SxType.Title.copy(fontSize = 18.sp, lineHeight = 22.sp),
                                    color = Sx.Ink
                                )
                                Gap(2)
                                Text(
                                    "5 open library sources",
                                    style = SxType.BodySmall.copy(fontSize = 11.5.sp),
                                    color = Sx.InkSoft
                                )
                            }
                            SxCard(
                                color = Sx.Ink,
                                borderColor = Sx.Ink,
                                shape = RoundedCornerShape(8.dp),
                                onClick = if (loading) null else vm::refreshStoriesFeed
                            ) {
                                Text(
                                    if (loading) "…" else "Sync",
                                    style = SxType.ButtonSmall,
                                    color = Sx.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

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
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    notice?.let {
                        MonoLabel(it, color = Sx.BlueInk)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoLabel("SOURCE", color = Sx.Muted)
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
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoLabel("SHELF", color = Sx.Muted)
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
                    }
                    Gap(2)
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NoteBox("No books matched this filter", color = Sx.WellSoft) {
                            Text(
                                "Tap Search to query Google Books, Project Gutenberg, Open Library & LibriVox live, or switch Source back to All.",
                                style = SxType.BodySmall
                            )
                        }
                        OutlineButton("Show All Sources", onClick = { vm.selectBookSource("All"); vm.updateBookSearchQuery("") })
                    }
                }
            } else {
                items(items = filtered, key = { it.id }) { book ->
                    val safeKey = BookOfflineStore.safeBookDirName(book.id)
                    val isOffline = safeKey in downloadedIds
                    val dlProgress = downloadProgress[book.id]
                    FreeBookCard(
                        book = book,
                        isOffline = isOffline,
                        downloadProgress = dlProgress,
                        onOpen = { openStory(book) },
                        onDownload = {
                            if (isOffline) pendingDeleteBook = book
                            else vm.downloadBookOffline(book)
                        },
                        onOpenExternal = {
                            val target = book.readerUrl.ifBlank { book.sourceUrl }
                            if (target.startsWith("https://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                }
                            }
                        }
                    )
                }
            }

            item(key = "pagination_footer") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (loadingMore) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Sx.Ink)
                            MonoLabel("LOADING MORE FREE BOOKS…", color = Sx.Muted)
                        }
                    } else {
                        OutlineButton(
                            text = "Explore More Classics",
                            onClick = vm::loadMoreFreeBooks,
                            borderColor = Sx.LineStrong
                        )
                    }
                    Gap(8)
                }
            }
        }
    }

    pendingDeleteBook?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = null },
            containerColor = Sx.White,
            title = { Text("Remove offline copy?", style = SxType.Title.copy(fontSize = 20.sp)) },
            text = { Text("Delete “${target.title}” and its cached illustrations from your device storage?", style = SxType.BodySmall) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteOfflineBook(target)
                    pendingDeleteBook = null
                }) {
                    Text("Delete", style = SxType.ButtonSmall, color = Sx.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = null }) {
                    Text("Keep", style = SxType.ButtonSmall, color = Sx.Ink)
                }
            }
        )
    }
}

@Composable
private fun FreeBookCard(
    book: Story,
    isOffline: Boolean,
    downloadProgress: Float?,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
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
                    val shortSource = if (book.source == "Standard Ebooks") "Standard" else book.source
                    Chip(shortSource, background = Sx.BlueWash, foreground = Sx.BlueInk)
                    if (book.isPublicDomainVerified) {
                        Chip("PD", background = Sx.GreenSoft, foreground = Sx.Green)
                    }
                    Spacer(Modifier.weight(1f))
                    val badgeBg = when {
                        isOffline -> Sx.GreenSoft
                        downloadProgress != null -> Sx.BlueWash
                        else -> Sx.WellSoft
                    }
                    val badgeFg = when {
                        isOffline -> Sx.Green
                        downloadProgress != null -> Sx.BlueInk
                        else -> Sx.Ink
                    }
                    Text(
                        text = when {
                            isOffline -> "Offline ✓"
                            downloadProgress != null -> "${(downloadProgress * 100).toInt()}%"
                            else -> "Save"
                        },
                        style = SxType.LabelMedium,
                        color = badgeFg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .border(1.dp, if (isOffline) Sx.Green.copy(alpha = 0.25f) else Sx.Line, RoundedCornerShape(6.dp))
                            .clickable(enabled = downloadProgress == null, onClick = onDownload)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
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
        "Google Books" -> Sx.ProtoCoverCream
        "Standard Ebooks" -> Sx.ProtoCoverGreen
        "Open Library" -> Sx.ProtoCoverCoral
        "LibriVox" -> Sx.ProtoCoverCream
        else -> Sx.ProtoCoverCream
    }
    val fallbackBorder = when (source) {
        "Standard Ebooks" -> Sx.ProtoCoverGreenBorder
        "Open Library" -> Sx.ProtoCoverCoralBorder
        else -> Sx.ProtoCoverCreamBorder
    }
    val fallbackInk = if (source == "Standard Ebooks" || source == "Open Library") Sx.White else Sx.ProtoCoverCreamInk
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(fallbackBg)
            .border(1.dp, fallbackBorder, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (coverUrl.startsWith("https://")) {
            SubcomposeAsyncImage(
                model = coverUrl,
                contentDescription = "Cover of $title",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { BookCoverFallback(title, source, fallbackBg, fallbackInk) },
                error = { BookCoverFallback(title, source, fallbackBg, fallbackInk) }
            )
        } else {
            BookCoverFallback(title, source, fallbackBg, fallbackInk)
        }
    }
}

@Composable
private fun BookCoverFallback(title: String, source: String, bg: Color, ink: Color) {
    Column(
        modifier = Modifier.fillMaxSize().background(bg).padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(SxIcons.Book, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(
            title.take(26),
            style = SxType.LabelMedium.copy(fontSize = 8.sp, lineHeight = 10.sp),
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            source.split(" ").first().uppercase(),
            style = SxType.Label.copy(fontSize = 7.sp),
            color = ink.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

private enum class ReaderSurface(val label: String) {
    PAPER("Paper"), WHITE("White"), SEPIA("Sepia"), NIGHT("Night")
}

private enum class ReaderSelectMode(val label: String) {
    WORD("Word"), LINE("Line"), PARAGRAPH("Paragraph")
}

/**
 * Page-by-Page Editorial Full-Book Reader (v2.3.0):
 *  - Paginates entire books (~165 words/page) with `Newsreader` typography
 *  - Renders ALL inline embedded book illustrations (`https://` allowlisted OR offline `file://`)
 *  - Paper / White / Sepia / Night themes (zero hardcoded colors)
 *  - Word -> Line -> Paragraph selection toggle: tap to Translate, Pronounce & Save
 *  - Offline Download button in header + Prev / Page X of Y / Next + Read-Aloud TTS bar
 */
@Composable
fun BookReaderScreen(vm: SpeakXViewModel, book: Story, back: () -> Unit) {
    val state by vm.story.collectAsStateWithLifecycle()
    val liveSelected by vm.selectedStory.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedBookIds.collectAsStateWithLifecycle()
    val downloadProgress by vm.bookDownloadProgress.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val activeBook = if (liveSelected.id == book.id && liveSelected.blocks.size >= book.blocks.size) liveSelected else book
    val isOffline = BookOfflineStore.safeBookDirName(activeBook.id) in downloadedIds
    val dlProgress = downloadProgress[activeBook.id]

    var fontSizeSp by rememberSaveable { mutableIntStateOf(17) }
    var readerTheme by rememberSaveable { mutableStateOf(ReaderSurface.PAPER) }
    var selectMode by rememberSaveable { mutableStateOf(ReaderSelectMode.WORD) }
    var pageIndex by rememberSaveable(activeBook.id) { mutableIntStateOf(0) }

    val bgColor = when (readerTheme) {
        ReaderSurface.PAPER -> Sx.Paper
        ReaderSurface.WHITE -> Sx.White
        ReaderSurface.SEPIA -> Sx.CreamCard
        ReaderSurface.NIGHT -> Sx.ReaderNightBg
    }
    val cardColor = if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightSurface else Sx.White
    val inkColor = if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightInk else Sx.Ink
    val mutedColor = if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightMuted else Sx.Muted
    val lineColor = if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightLine else Sx.Line

    val allBlocks = remember(activeBook.id, activeBook.blocks, activeBook.paragraphs, activeBook.coverUrl) {
        if (activeBook.blocks.isNotEmpty()) {
            activeBook.blocks
        } else {
            buildList {
                if (activeBook.coverUrl.isNotBlank()) {
                    add(BookBlock.Illustration(activeBook.coverUrl, activeBook.title, "Cover of ${activeBook.title}"))
                }
                activeBook.paragraphs.forEach { add(BookBlock.Paragraph(it)) }
            }
        }
    }
    val pages = remember(allBlocks) { BookOfflineStore.paginateBlocks(allBlocks, targetWordsPerPage = 165) }
    val pageCount = pages.size.coerceAtLeast(1)
    val safePage = pageIndex.coerceIn(0, pageCount - 1)
    val currentPageBlocks = pages.getOrElse(safePage) { emptyList() }
    LaunchedEffect(pageCount) {
        if (pageIndex >= pageCount) pageIndex = (pageCount - 1).coerceAtLeast(0)
    }

    Box(Modifier.fillMaxSize().background(bgColor)) {
        Sheet(
            header = {
                SxTopBar(
                    onBack = back,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = when {
                                    isOffline -> "Offline ✓"
                                    dlProgress != null -> "${(dlProgress * 100).toInt()}%"
                                    else -> "Save"
                                },
                                style = SxType.LabelMedium,
                                color = if (isOffline) Sx.Green else Sx.BlueInk,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isOffline) Sx.GreenSoft else Sx.BlueWash)
                                    .clickable(enabled = dlProgress == null) {
                                        if (isOffline) vm.deleteOfflineBook(activeBook)
                                        else vm.downloadBookOffline(activeBook)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                            Text(
                                "A−",
                                style = SxType.ButtonSmall,
                                color = inkColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightSurface else Sx.Well)
                                    .clickable { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(14) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                            Text(
                                "A+",
                                style = SxType.ButtonSmall,
                                color = inkColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightSurface else Sx.Well)
                                    .clickable { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                        }
                    }
                ) {
                    val topChip = if (activeBook.publishYear > 0) "PD · ${activeBook.publishYear}" else "PD"
                    Chip(topChip, background = Sx.GreenSoft, foreground = Sx.Green)
                }
            },
            footer = {
                Actions {
                    SxCard(Modifier.fillMaxWidth(), color = cardColor, borderColor = lineColor) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                            SxProgressBar((safePage + 1f) / pageCount.toFloat())
                            Gap(8)
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "← Prev",
                                    style = SxType.ButtonSmall,
                                    color = if (safePage > 0) inkColor else mutedColor.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightBg else Sx.WellSoft)
                                        .clickable(enabled = safePage > 0) { pageIndex = (safePage - 1).coerceAtLeast(0) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        Modifier.size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (readerTheme == ReaderSurface.NIGHT) Sx.White else Sx.Ink)
                                            .clickable(onClick = vm::toggleStory),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (state.playing) SxIcons.Pause else SxIcons.Play,
                                            if (state.playing) "Pause read aloud" else "Play read aloud",
                                            Modifier.size(17.dp),
                                            tint = if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightBg else Sx.White
                                        )
                                    }
                                    MonoLabel("PAGE ${safePage + 1} / $pageCount", color = mutedColor)
                                }
                                Text(
                                    "Next →",
                                    style = SxType.ButtonSmall,
                                    color = if (safePage < pageCount - 1) inkColor else mutedColor.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightBg else Sx.WellSoft)
                                        .clickable(enabled = safePage < pageCount - 1) { pageIndex = (safePage + 1).coerceAtMost(pageCount - 1) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) {
            Gap(8)
            // Compact editorial book header on page 1; running title header on pages 2+
            if (safePage == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    BookCoverThumb(
                        title = activeBook.title,
                        coverUrl = activeBook.coverUrl,
                        source = activeBook.source,
                        modifier = Modifier.width(68.dp).aspectRatio(0.68f)
                    )
                    Column(Modifier.weight(1f)) {
                        MonoLabel("${activeBook.level} · $pageCount PAGES · ${activeBook.minutesLabel}", color = Sx.BlueInk)
                        Gap(3)
                        Text(activeBook.title, style = SxType.Title.copy(fontSize = 22.sp, lineHeight = 26.sp), color = inkColor)
                        Text(
                            "By ${activeBook.author}",
                            style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                            color = mutedColor
                        )
                    }
                }
                Gap(10)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        activeBook.title,
                        style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    MonoLabel("PAGE ${safePage + 1}", color = mutedColor)
                }
                Gap(6)
            }

            // Surface theme selector + Tap selection mode (two clean non-clipping rows)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoLabel("THEME", color = mutedColor)
                    ReaderSurface.entries.forEach { mode ->
                        val active = readerTheme == mode
                        Text(
                            mode.label,
                            style = SxType.LabelMedium,
                            maxLines = 1,
                            softWrap = false,
                            color = if (active) (if (readerTheme == ReaderSurface.NIGHT) Sx.ReaderNightBg else Sx.White) else inkColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) inkColor else cardColor)
                                .border(1.dp, lineColor, RoundedCornerShape(6.dp))
                                .clickable { readerTheme = mode }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoLabel("TAP", color = mutedColor)
                    ReaderSelectMode.entries.forEach { sm ->
                        val active = selectMode == sm
                        Text(
                            sm.label,
                            style = SxType.LabelMedium,
                            maxLines = 1,
                            softWrap = false,
                            color = if (active) Sx.BlueInk else mutedColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Sx.BlueWash else Color.Transparent)
                                .border(1.dp, if (active) Sx.BlueSoft else lineColor, RoundedCornerShape(6.dp))
                                .clickable { selectMode = sm }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Gap(10)
            Hairline(color = lineColor)
            Gap(10)

            // Current Page Blocks: editorial headings, paragraphs, AND ALL inline book illustrations!
            currentPageBlocks.forEachIndexed { idx, block ->
                when (block) {
                    is BookBlock.Illustration -> {
                        BookIllustrationPlate(
                            illustration = block,
                            lineColor = lineColor,
                            captionColor = mutedColor,
                            cardColor = cardColor,
                            offlineRootDir = File(context.noBackupFilesDir, "offline_books")
                        )
                        Gap(12)
                    }
                    is BookBlock.Paragraph -> {
                        if (block.isHeading) {
                            Text(
                                block.text,
                                style = SxType.Title.copy(fontSize = (fontSizeSp + 4).sp, lineHeight = (fontSizeSp + 9).sp),
                                color = inkColor,
                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                            )
                        } else {
                            when (selectMode) {
                                ReaderSelectMode.WORD -> InteractiveParagraph(
                                    text = block.text,
                                    highlighted = idx == state.paragraph && safePage == 0,
                                    fontSizeSp = fontSizeSp,
                                    textColor = inkColor,
                                    onTapParagraph = { vm.seekStory(idx) },
                                    onWordLongPress = vm::lookupWord
                                )
                                ReaderSelectMode.LINE -> {
                                    val sentences = remember(block.text) {
                                        block.text.split(Regex("(?<=[.!?।])\\s+")).filter { it.isNotBlank() }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        sentences.forEach { line ->
                                            Text(
                                                text = line,
                                                style = SxType.Body.copy(
                                                    fontFamily = Serif,
                                                    fontSize = fontSizeSp.sp,
                                                    lineHeight = (fontSizeSp + 10).sp
                                                ),
                                                color = inkColor,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { vm.lookupWord(line) }
                                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                ReaderSelectMode.PARAGRAPH -> {
                                    Text(
                                        text = block.text,
                                        style = SxType.Body.copy(
                                            fontFamily = Serif,
                                            fontSize = fontSizeSp.sp,
                                            lineHeight = (fontSizeSp + 10).sp
                                        ),
                                        color = inkColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, lineColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                            .clickable { vm.lookupWord(block.text) }
                                            .padding(10.dp)
                                    )
                                }
                            }
                            Gap(8)
                        }
                    }
                }
            }

            if (safePage == pageCount - 1) {
                val externalTarget = activeBook.audioUrl.ifBlank { activeBook.readerUrl }.ifBlank { activeBook.sourceUrl }
                if (externalTarget.startsWith("https://")) {
                    Gap(10)
                    OutlineButton(
                        text = if (activeBook.audioUrl.isNotBlank()) "Listen Full Audiobook on LibriVox" else "Open Full Edition (${activeBook.source})",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalTarget)))
                            }
                        },
                        icon = SxIcons.Book
                    )
                }
                Gap(10)
                MonoLabel("Rights: ${activeBook.licenceLabel} · US ≤1930 / IN death ≤1965", color = mutedColor)
            }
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
            onPronounce = { vm.pronounceWordWithAudio(result.word, result.audioUrl) },
            onToggleSave = { vm.toggleSaveWord(result, activeBook.title) },
            onDismiss = vm::clearLookup
        )
    }
}

@Composable
private fun BookIllustrationPlate(
    illustration: BookBlock.Illustration,
    lineColor: Color,
    captionColor: Color,
    cardColor: Color,
    offlineRootDir: File
) {
    val rawUrl = illustration.imageUrl.trim()
    val safeModel: Any? = remember(rawUrl, offlineRootDir) {
        when {
            rawUrl.startsWith("file://") -> {
                val candidate = File(rawUrl.removePrefix("file://"))
                runCatching {
                    val rootCanonical = offlineRootDir.canonicalPath
                    val targetCanonical = candidate.canonicalPath
                    if (candidate.exists() && targetCanonical.startsWith(rootCanonical)) candidate else null
                }.getOrNull()
            }
            rawUrl.startsWith("https://") -> PublicDomainGuard.sanitizeHttpsUrl(rawUrl).ifEmpty { null }
            else -> null
        }
    }
    if (safeModel == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardColor)
            .border(1.dp, lineColor, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubcomposeAsyncImage(
            model = safeModel,
            contentDescription = illustration.caption.ifBlank { illustration.altText },
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(8.dp)),
            loading = {
                Box(Modifier.fillMaxSize().background(Sx.WellSoft), contentAlignment = Alignment.Center) {
                    MonoLabel("LOADING PLATE…", color = Sx.Muted)
                }
            },
            error = {
                Box(Modifier.fillMaxWidth().height(64.dp).background(Sx.WellSoft), contentAlignment = Alignment.Center) {
                    MonoLabel(illustration.caption.ifBlank { "Illustration unavailable offline" }, color = Sx.Muted)
                }
            }
        )
        if (illustration.caption.isNotBlank()) {
            Gap(6)
            Text(
                illustration.caption,
                style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                color = captionColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun InteractiveParagraph(
    text: String,
    highlighted: Boolean = false,
    fontSizeSp: Int = 15,
    textColor: Color = Sx.Ink,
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
                color = if (highlighted) Sx.BlueInk else textColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .combinedClickable(
                        onClick = {
                            val clean = WordLookupHelper.cleanWord(token)
                            if (clean.isNotEmpty()) onWordLongPress(clean)
                        },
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
                    val phoneticMeta = buildString {
                        if (result.ipa.isNotBlank()) append(result.ipa)
                        if (result.syllables > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${result.syllables} ${if (result.syllables == 1) "syllable" else "syllables"}")
                        }
                    }
                    if (phoneticMeta.isNotBlank()) {
                        Text(phoneticMeta, style = SxType.MonoRow, color = Sx.Muted)
                    }
                    if (result.audioUrl.isNotBlank()) {
                        Gap(4)
                        Chip("Native audio ready", background = Sx.GreenSoft, foreground = Sx.Green)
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
                if (result.etymology.isNotBlank()) {
                    NoteBox("Word Origin", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
                        Text(result.etymology.take(280), style = SxType.BodySmall, color = Sx.InkSoft)
                    }
                }
                if (result.homophones.isNotEmpty()) {
                    NoteBox("Sounds Like (Watch Out!)", labelColor = Sx.Red, color = Sx.WellSoft) {
                        Text(
                            "Pronounced like: ${result.homophones.joinToString(", ")}",
                            style = SxType.BodySmall,
                            color = Sx.InkSoft
                        )
                    }
                }
                if (result.literalNote.isNotBlank()) {
                    NoteBox("Word Relations", color = Sx.WellSoft) {
                        Text(result.literalNote, style = SxType.BodySmall, color = Sx.InkSoft)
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
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.components.EditorialSvgArt(
                        resId = com.example.R.drawable.ill_prof_saved_library,
                        contentDescription = "Saved library",
                        width = 165.dp
                    )
                    Text("Your collection is empty.", style = SxType.Title.copy(fontSize = 21.sp), color = Sx.Ink)
                    Text(
                        "Explore the library and save useful entries as you learn.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                    Gap(4)
                    PrimaryButton("Browse Free Books", onClick = openStories)
                }
            }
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
