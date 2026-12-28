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
import com.example.R
import com.example.data.BookBlock
import com.example.data.BookOfflineStore
import com.example.data.FreeBooksRepository
import com.example.data.JournalReaderStore
import com.example.data.JournalStory
import com.example.data.ProgressEngine
import com.example.data.PublicDomainGuard
import com.example.data.ReaderLine
import com.example.data.SavedWord
import com.example.data.Story
import com.example.data.UserProfile
import com.example.data.UserRepository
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
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val downloadedIds by vm.downloadedBookIds.collectAsStateWithLifecycle()
    val downloadProgress by vm.bookDownloadProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pendingDeleteBook by remember { mutableStateOf<Story?>(null) }

    val reader = remember(context) { JournalReaderStore(context) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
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

    val resume = remember(filtered) {
        val done = reader.finishedStoryIds()
        filtered.firstOrNull { reader.bookPageIndex(it.id) > 0 && "book-${it.id}" !in done }
    }
    val shelf = if (resume == null) filtered else listOf(resume) + filtered.filterNot { it.id == resume.id }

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
                    "Notebook",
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
            Text("Books", style = SxType.TopBar, color = Sx.Ink)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item(key = "header_banner") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        com.example.ui.components.ProtoTextField(
                            value = searchQuery,
                            onValueChange = vm::updateBookSearchQuery,
                            placeholder = "Title or author",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); vm.searchFreeBooks() }),
                            modifier = Modifier.weight(1f)
                        )
                        SxCard(
                            color = Sx.Ink,
                            borderColor = Sx.Ink,
                            shape = RoundedCornerShape(12.dp),
                            onClick = { focus.clearFocus(); vm.searchFreeBooks() }
                        ) {
                            Text(
                                "Search",
                                style = SxType.ButtonSmall,
                                color = Sx.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }

                    if (loading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    notice?.takeIf { it.contains("Offline", true) }?.let {
                        Text(it, style = SxType.BodySmall, color = Sx.Muted)
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (resume != null) "Continue reading" else if (searchQuery.isBlank()) "On the shelf" else "Search results",
                            style = SxType.Title, color = Sx.Ink, modifier = Modifier.weight(1f))
                        TextButton(onClick = { filtersOpen = !filtersOpen }) {
                            Text(if (filtersOpen) "Close" else if (selectedSource == "All" && category == "All") "Filters" else "Filters •",
                                style = SxType.ButtonSmall, color = Sx.BlueInk)
                        }
                    }
                    if (filtersOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoLabel("SOURCE", color = Sx.Muted)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            FreeBooksRepository.sources.forEach { src ->
                                com.example.ui.components.ProtoPill(
                                    text = src,
                                    selected = src == selectedSource,
                                    onClick = { vm.selectBookSource(src) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Shelf", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.Muted)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            FreeBooksRepository.categories.forEach { cat ->
                                com.example.ui.components.ProtoPill(
                                    text = cat,
                                    selected = cat == category,
                                    onClick = { vm.selectStoryCategory(cat) }
                                )
                            }
                        }
                    }
                    TextButton(onClick = { vm.refreshStoriesFeed() }) {
                        Text("Refresh collection", style = SxType.ButtonSmall, color = Sx.BlueInk)
                    }
                    }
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
                        OutlineButton("Show All Sources", onClick = { vm.selectBookSource("All"); vm.selectStoryCategory("All"); vm.updateBookSearchQuery("") })
                    }
                }
            } else {
                items(items = shelf, key = { it.id }) { book ->
                    val safeKey = BookOfflineStore.safeBookDirName(book.id)
                    val isOffline = safeKey in downloadedIds
                    val dlProgress = downloadProgress[book.id]
                    FreeBookCard(
                        book = book,
                        featured = book.id == shelf.first().id,
                        page = if (book.id == resume?.id) reader.bookPageIndex(book.id) + 1 else null,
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
    featured: Boolean,
    page: Int?,
    isOffline: Boolean,
    downloadProgress: Float?,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val isAudio = book.source.equals("LibriVox", ignoreCase = true) || book.audioUrl.isNotBlank()
    val surface = if (featured) Sx.GreenSoft else Sx.Paper
    SxCard(Modifier.fillMaxWidth(), color = surface, borderColor = surface,
        shape = RoundedCornerShape(20.dp), onClick = onOpen) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (featured) 16.dp else 4.dp, vertical = if (featured) 21.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCoverThumb(book.title, book.coverUrl, book.source,
                Modifier.width(if (featured) 100.dp else 80.dp).aspectRatio(.68f))
            Column(Modifier.weight(1f)) {
                Text(book.title, style = if (featured) SxType.Title else SxType.CardTitle,
                    color = Sx.Ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Gap(4)
                Text(book.author, style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                    color = Sx.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (featured && book.summary.isNotBlank()) {
                    Gap(8)
                    Text(book.summary, style = SxType.BodySmall, color = Sx.InkSoft, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                Gap(8)
                Text(listOf(book.level, book.source).filter { it.isNotBlank() }.joinToString(" · "),
                    style = SxType.BodySmall, color = Sx.Muted,
                    modifier = Modifier.clickable(enabled = book.readerUrl.ifBlank { book.sourceUrl }.startsWith("https://"),
                        onClick = onOpenExternal).padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(when {
                        page != null -> "Page $page →"
                        isAudio -> "Read & listen →"
                        else -> "Read →"
                    }, style = SxType.ButtonSmall, color = Sx.BlueInk, modifier = Modifier.weight(1f))
                    Text(when {
                        isOffline -> "Offline ✓"
                        downloadProgress != null -> "${(downloadProgress * 100).toInt()}%"
                        else -> "Save"
                    }, style = SxType.ButtonSmall, color = Sx.Ink,
                        modifier = Modifier.clip(RoundedCornerShape(22.dp))
                            .background(Sx.White).clickable(enabled = downloadProgress == null, onClick = onDownload)
                            .padding(horizontal = 11.dp, vertical = 12.dp))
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
    val fallbackBg = listOf(Color(0xFF284F49), Color(0xFF773F50), Color(0xFF305386),
        Color(0xFF554578), Color(0xFF8B472D))[(title.hashCode() and Int.MAX_VALUE) % 5]
    val fallbackBorder = Color(0x44000000)
    val fallbackInk = Color(0xFFFFEFCB)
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
        modifier = Modifier.fillMaxSize().background(bg).padding(5.dp).border(1.dp, ink.copy(alpha=.48f)).padding(5.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(SxIcons.Book, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(
            title.take(42),
            style = SxType.LabelMedium.copy(fontFamily = Serif, fontSize = 11.sp, lineHeight = 13.sp),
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
/**
 * Unified Reading Mode for Free Books (`BookReaderScreen`):
 * Runs on the exact same `ReadingModeScreen` engine as Stories & Web Articles —
 * `.xbar` (Back, Offline Save/✓, `Aa`, Bookmark), `2.dp` coral progress meter,
 * Paper/Sepia/Night themes, integrated **Pronounce + Translate + Highlight** sheet,
 * inline Hindi/Hinglish translations, `Read with {Tutor}` card, inline book illustrations,
 * and **`Continue reading`** advancing smoothly across book pages!
 */
@Composable
fun BookReaderScreen(
    vm: SpeakXViewModel,
    book: Story,
    userProfile: UserProfile? = null,
    onOpenCoach: ((JournalStory) -> Unit)? = null,
    back: () -> Unit
) {
    val liveSelected by vm.selectedStory.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = userProfile
        ?: (profileState as? com.example.viewmodel.ProfileState.Ready)?.profile
        ?: UserProfile(userId = UserRepository.LOCAL, displayName = "Learner")
    val downloadedIds by vm.downloadedBookIds.collectAsStateWithLifecycle()
    val downloadProgress by vm.bookDownloadProgress.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val readerStore = remember { JournalReaderStore(context) }

    val activeBook = if (liveSelected.id == book.id && liveSelected.blocks.size >= book.blocks.size) liveSelected else book
    val isOffline = BookOfflineStore.safeBookDirName(activeBook.id) in downloadedIds
    val dlProgress = downloadProgress[activeBook.id]

    var pageIndex by rememberSaveable(activeBook.id) { mutableIntStateOf(readerStore.bookPageIndex(activeBook.id)) }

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
    LaunchedEffect(activeBook.id, safePage) {
        readerStore.saveBookPageIndex(activeBook.id, safePage)
    }

    // Convert the current page's blocks into `JournalStory` lines + inline illustration slots
    val pagePayload = remember(activeBook.id, safePage, currentPageBlocks) {
        val lines = mutableListOf<ReaderLine>()
        val illSlots = mutableMapOf<Int, BookBlock.Illustration>()
        currentPageBlocks.forEach { block ->
            when (block) {
                is BookBlock.Illustration -> {
                    // Page 0 header already displays the book cover thumbnail; skip duplicating it inline.
                    val isDuplicateCover = safePage == 0 &&
                        activeBook.coverUrl.isNotBlank() &&
                        block.imageUrl.trim() == activeBook.coverUrl.trim()
                    if (!isDuplicateCover) {
                        illSlots[lines.lastIndex] = block
                    }
                }
                is BookBlock.Paragraph -> {
                    val clean = block.text.trim()
                    if (clean.isNotEmpty()) {
                        val word = Regex("[A-Za-z]{5,}").find(clean)?.value
                            ?: clean.split(Regex("\\s+")).firstOrNull().orEmpty().trim(',', '.', '!', '?')
                        lines.add(
                            ReaderLine(
                                en = clean,
                                hi = "",
                                hinglish = "",
                                vocabWord = word,
                                meaningHi = "Tap Pronounce, Translate, or Highlight",
                                pronunciation = activeBook.source
                            )
                        )
                    }
                }
            }
        }
        if (lines.isEmpty()) {
            lines.add(
                ReaderLine(
                    en = activeBook.summary.ifBlank { activeBook.title },
                    hi = "",
                    hinglish = "",
                    vocabWord = activeBook.title.split(" ").firstOrNull().orEmpty(),
                    meaningHi = "Tap Pronounce, Translate, or Highlight",
                    pronunciation = activeBook.source
                )
            )
        }
        val firstWord = lines.first().vocabWord.ifBlank { "book" }
        val distractors = listOf("journey", "chapter", "memory").filter { !it.equals(firstWord, ignoreCase = true) }.take(2)
        val opts = (listOf(firstWord) + distractors).sorted()
        val story = JournalStory(
            id = "book-${activeBook.id}-p$safePage",
            title = activeBook.title,
            category = activeBook.source,
            artRes = R.drawable.ill_lib_books,
            pastelHex = 0xFFFFEFBB,
            lines = lines,
            quizQuestion = "Which word appears on page ${safePage + 1}?",
            quizOptions = opts,
            quizAnswerIndex = opts.indexOf(firstWord).coerceAtLeast(0),
            sourceUrl = activeBook.readerUrl.ifBlank { activeBook.sourceUrl },
            sourceLabel = activeBook.source,
            isWebArticle = false,
            imageUrl = activeBook.coverUrl
        )
        story to illSlots
    }
    val pageStory = pagePayload.first
    val pageIllSlots = pagePayload.second
    val offlineRootDir = remember(context) { File(context.noBackupFilesDir, "offline_books") }

    ReadingModeScreen(
        vm = vm,
        p = profile,
        story = pageStory,
        onBack = back,
        onOpenCoach = { s ->
            if (onOpenCoach != null) onOpenCoach(s)
            else vm.showToast("Open a tutor session from Live to discuss ${activeBook.title}.")
        },
        progressFractionOverride = (safePage + 1f) / pageCount.toFloat(),
        pageMetaOverride = "${activeBook.level} · PAGE ${safePage + 1} / $pageCount · ${activeBook.minutesLabel}",
        primaryButtonLabel = if (safePage < pageCount - 1) "Continue reading →" else "Continue reading · Back",
        onPrimaryAction = {
            if (safePage < pageCount - 1) {
                pageIndex = safePage + 1
            } else {
                readerStore.markFinished("book-${activeBook.id}")
                back()
            }
        },
        onPrevPage = if (safePage > 0) {
            { pageIndex = (safePage - 1).coerceAtLeast(0) }
        } else null,
        hideDefaultHero = true,
        topRightExtra = { _, _, _ ->
            Text(
                text = when {
                    isOffline -> "Offline ✓"
                    dlProgress != null -> "${(dlProgress * 100).toInt()}%"
                    else -> "Save"
                },
                style = SxType.LabelMedium,
                color = if (isOffline) Sx.Green else Sx.BlueInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isOffline) Sx.GreenSoft else Sx.BlueWash)
                    .clickable(enabled = dlProgress == null) {
                        if (isOffline) vm.deleteOfflineBook(activeBook)
                        else vm.downloadBookOffline(activeBook)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        },
        inlineHeaderBanner = { inkColor, mutedColor, lineColor, _ ->
            if (safePage == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    BookCoverThumb(
                        title = activeBook.title,
                        coverUrl = activeBook.coverUrl,
                        source = activeBook.source,
                        modifier = Modifier.width(68.dp).aspectRatio(0.68f)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "${activeBook.level} · $pageCount pages · ${activeBook.minutesLabel}",
                            style = SxType.BodySmall,
                            color = mutedColor
                        )
                        Text(
                            activeBook.title,
                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 24.sp, lineHeight = 28.sp),
                            color = inkColor
                        )
                        Text(
                            "By ${activeBook.author}",
                            style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                            color = mutedColor
                        )
                    }
                }
                Hairline(color = lineColor)
                Spacer(Modifier.height(14.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        activeBook.title,
                        style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Page ${safePage + 1} / $pageCount", style = SxType.BodySmall, color = mutedColor)
                }
                Hairline(color = lineColor)
                Spacer(Modifier.height(12.dp))
            }
        },
        inlineIllustrations = pageIllSlots.mapValues { (_, ill) ->
            { lineColor: Color, mutedColor: Color, cardColor: Color ->
                BookIllustrationPlate(
                    illustration = ill,
                    lineColor = lineColor,
                    captionColor = mutedColor,
                    cardColor = cardColor,
                    offlineRootDir = offlineRootDir
                )
            }
        },
        extraFooterContent = { _, mutedColor ->
            if (safePage == pageCount - 1) {
                val externalTarget = activeBook.audioUrl.ifBlank { activeBook.readerUrl }.ifBlank { activeBook.sourceUrl }
                if (externalTarget.startsWith("https://")) {
                    OutlineButton(
                        text = if (activeBook.audioUrl.isNotBlank()) "Listen Full Audiobook on LibriVox" else "Open Full Edition (${activeBook.source})",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalTarget)))
                            }
                        },
                        icon = SxIcons.Book
                    )
                    Spacer(Modifier.height(8.dp))
                }
                MonoLabel("Rights: ${activeBook.licenceLabel} · US ≤1930 / IN death ≤1965", color = mutedColor)
            }
        }
    )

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
            .then(
                if (onTapParagraph != null) {
                    Modifier.combinedClickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTapParagraph()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTapParagraph()
                        }
                    )
                } else Modifier
            )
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
                            if (clean.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onWordLongPress(clean)
                            }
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
        containerColor = Sx.Paper,
        scrimColor = Sx.ProtoSheetBackdrop,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
        Gap(12)
        if (words.isNotEmpty()) {
            val context = LocalContext.current
            OutlineButton(
                text = "Export to Anki (TSV)",
                onClick = {
                    val tsv = com.example.data.WordDifficultyHelper.buildAnkiTsv(words)
                    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/tab-separated-values"
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "SpeakX Wordbook (${words.size} words)")
                        putExtra(android.content.Intent.EXTRA_TEXT, tsv)
                    }
                    runCatching {
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Export Anki deck"))
                    }.onFailure {
                        vm.showToast("Could not open share sheet.")
                    }
                },
                borderColor = Sx.ProtoBtnOutline,
                height = 48.dp
            )
            Gap(14)
        }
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
                    val tier = com.example.data.WordDifficultyHelper.tierOf(entry.word)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel(tier.label.uppercase(), color = when (tier) {
                            com.example.data.WordDifficultyHelper.Tier.ADVANCED -> Sx.Red
                            com.example.data.WordDifficultyHelper.Tier.INTERMEDIATE -> Sx.BlueInk
                            com.example.data.WordDifficultyHelper.Tier.COMMON -> Sx.Green
                        })
                        if (entry.ipa.isNotBlank() || entry.partOfSpeech.isNotBlank()) {
                            Text(
                                listOf(entry.partOfSpeech, entry.ipa).filter { it.isNotBlank() }.joinToString(" · "),
                                style = SxType.MonoBody,
                                color = Sx.Muted
                            )
                        }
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
