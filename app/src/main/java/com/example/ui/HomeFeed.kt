package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.JournalReaderStore
import com.example.data.JournalStories
import com.example.data.JournalStory
import com.example.data.UserProfile
import com.example.ui.components.DynamicSurroundCoverImage
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.OutlineButton
import com.example.ui.components.SxIcons
import com.example.ui.components.ThemeToggleSwitch
import com.example.ui.components.markup
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive

/**
 * Pixel-exact `journalHome()` from `SpeakX-Line-Art (1).html`:
 * - Header: `Hello, *Name*` (`35.sp` Newsreader italic name) + right `skySwitch()` (`92×44` illustrated toggle)
 * - `.xsearch` single rounded bar (search icon, input, trailing bookmark icon -> Saved library)
 * - `.xtabs` underline tab bar: `From the web` | `Stories` | `Saved` | `Finished`
 * - `.leadX` pastel hero card (`21.dp` radius) + `More to read` + `.newsX` compact horizontal rows
 * - Preserves live Google News / DEV.to / Wikipedia feed + zero dummy web articles offline!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeBlogFeed(
    vm: SpeakXViewModel,
    p: UserProfile,
    openProfile: () -> Unit,
    openLearn: () -> Unit = {},
    openSavedLibrary: () -> Unit = {},
    openStoryReader: ((JournalStory) -> Unit)? = null
) {
    val context = LocalContext.current
    val store = remember { JournalReaderStore(context) }
    val state by vm.blogFeed.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    // 0 = From the web, 1 = Stories, 2 = Saved, 3 = Finished
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var bookmarks by remember { mutableStateOf(store.bookmarkedStoryIds()) }
    var finishedIds by remember { mutableStateOf(store.finishedStoryIds()) }
    var aiStories by remember { mutableStateOf(store.aiStories()) }
    var storyPrompt by rememberSaveable { mutableStateOf("") }
    var generatingStory by remember { mutableStateOf(false) }
    var storyError by remember { mutableStateOf<String?>(null) }
    var localReaderStory by remember { mutableStateOf<JournalStory?>(null) }

    // Refresh bookmarks & AI stories whenever returning to Home
    LaunchedEffect(Unit) {
        bookmarks = store.bookmarkedStoryIds()
        finishedIds = store.finishedStoryIds()
        aiStories = store.aiStories()
        if (state.page == 1 && state.posts.isEmpty()) {
            vm.refreshBlogFeed()
        }
    }

    // Inline fallback reader if caller didn't navigate via Page route
    localReaderStory?.let { activeStory ->
        ReadingModeScreen(
            vm = vm,
            p = p,
            story = activeStory,
            onBack = {
                bookmarks = store.bookmarkedStoryIds()
                finishedIds = store.finishedStoryIds()
                localReaderStory = null
            },
            onOpenNextStory = { next -> localReaderStory = next },
            onOpenCoach = {
                localReaderStory = null
                openLearn()
            },
            onBookmarkChanged = { bookmarks = store.bookmarkedStoryIds() }
        )
        return
    }

    fun launchStory(s: JournalStory) {
        if (openStoryReader != null) openStoryReader(s) else localReaderStory = s
    }

    var articleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun launchWebPost(post: BlogPost) {
        articleJob?.cancel()
        vm.showToast("Opening article…")
        val sourceTab = activeTab
        articleJob = scope.launch {
            val paragraphs = kotlinx.coroutines.withTimeoutOrNull(8500L) {
                try { BlogFeedRepository.fetchFullArticleParagraphs(post) }
                catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                catch (_: Exception) { emptyList<String>() }
            }
            coroutineContext.ensureActive()
            if (activeTab == sourceTab) {
                vm.recordBlogRead(post)
                launchStory(JournalStories.fromBlogPost(post, paragraphs?.takeIf { it.isNotEmpty() }))
            }
        }
    }

    // Endless scrolling for live web tab
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, activeTab) {
        if (activeTab == 0 && shouldLoadMore && !state.loading && !state.loadingMore && state.posts.isNotEmpty()) {
            vm.loadMoreBlogFeed()
        }
    }

    val q = searchQuery.trim()
    val filteredWeb = remember(state.posts, q) {
        if (q.isBlank()) state.posts
        else state.posts.filter {
            it.title.contains(q, true) || it.platform.contains(q, true) ||
                it.topic.contains(q, true) || it.excerpt.contains(q, true)
        }
    }
    val filteredStories = remember(aiStories, q) {
        val combined = aiStories + JournalStories.all
        if (q.isBlank()) combined
        else combined.filter {
            it.title.contains(q, true) || it.category.contains(q, true) ||
                it.lines.any { l -> l.en.contains(q, true) }
        }
    }
    val savedStories = remember(bookmarks, q) {
        bookmarks.mapNotNull(store::resolve).filter { (q.isBlank() || it.title.contains(q, true)) }
    }
    val savedWebPosts = remember(state.posts, state.savedIds, q) {
        state.posts.filter { it.id in state.savedIds && (q.isBlank() || it.title.contains(q, true)) }
    }
    val finishedStories = remember(finishedIds, q) {
        finishedIds.mapNotNull(store::resolve).filter { (q.isBlank() || it.title.contains(q, true)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
    ) {
        // Exact `.xhead`: `Hello, *learner*` (35.sp) + `skySwitch()` (92×44)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 21.dp, end = 21.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                markup("Hello, *${p.firstName}*"),
                style = SxType.DisplayXl.copy(fontSize = 34.sp, lineHeight = 40.sp),
                color = Sx.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            ThemeToggleSwitch(
                isDark = Sx.isDark,
                onToggle = { Sx.setDarkMode(context, !Sx.isDark) }
            )
        }

        // Exact `.xsearch`: single rounded 14.dp white box with leading search + trailing bookmark
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 21.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Sx.White)
                .border(1.dp, Sx.Line, RoundedCornerShape(14.dp))
                .padding(start = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                SxIcons.Search,
                contentDescription = null,
                tint = Sx.Muted,
                modifier = Modifier.size(19.dp)
            )
            Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        "Search articles and topics",
                        style = SxType.Body.copy(fontSize = 13.sp),
                        color = Sx.Control,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = SxType.Body.copy(fontSize = 13.sp, color = Sx.Ink),
                    cursorBrush = SolidColor(Sx.Ink),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(role = Role.Button) {
                        if (q.isNotBlank() && activeTab == 0) vm.searchBlogFeed(q)
                        else openSavedLibrary()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    SxIcons.Bookmark,
                    contentDescription = "Saved library",
                    tint = Sx.Muted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Exact `.xtabs` underline tab bar (`From the web` | `Stories` | `Saved` | `Finished`)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 21.dp, end = 21.dp, top = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("From the web", "Stories", "Saved", "Finished").forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clickable(role = Role.Tab) { articleJob?.cancel(); activeTab = idx }
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        label,
                        style = SxType.Body.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) Sx.Ink else Sx.Muted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (selected) Sx.Ink else Color.Transparent)
                    )
                }
            }
        }
        Hairline(color = Sx.Line, modifier = Modifier.padding(horizontal = 21.dp))

        PullToRefreshBox(
            isRefreshing = state.loading && state.posts.isNotEmpty(),
            onRefresh = {
                articleJob?.cancel()
                searchQuery = ""
                vm.refreshBlogFeed()
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 21.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    // TAB 0: From the web (live real feeds, zero dummy articles!)
                    0 -> {
                        item(key = "web_head") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    when {
                                        state.loading -> "Looking for fresh reads…"
                                        !state.notice.isNullOrBlank() -> state.notice.orEmpty()
                                        filteredWeb.isEmpty() -> "Offline · Tap refresh to sync"
                                        else -> "Pull down to refresh"
                                    },
                                    style = SxType.BodySmall,
                                    color = Sx.Muted,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Sx.White)
                                        .border(1.dp, Sx.Line, RoundedCornerShape(13.dp))
                                        .clickable(role = Role.Button) { vm.refreshBlogFeed() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(SxIcons.Refresh, "Refresh web feed", tint = Sx.Ink, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (filteredWeb.isEmpty()) {
                            item(key = "web_empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    EditorialSvgArt(
                                        resId = R.drawable.ill_prof_saved_library,
                                        contentDescription = null,
                                        width = 160.dp
                                    )
                                    Text(
                                        if (state.loading) "Loading live articles…" else "No live articles loaded",
                                        style = SxType.Title.copy(fontFamily = Serif),
                                        color = Sx.Ink,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        if (state.loading) "Fetching real reads from Google News, Wikipedia, DEV.to & Hacker News."
                                        else "Check your connection and retry, or switch to Stories to generate a bilingual story with Gemini.",
                                        style = SxType.BodySmall,
                                        color = Sx.Muted,
                                        textAlign = TextAlign.Center
                                    )
                                    if (!state.loading) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlineButton("Retry feed", { vm.refreshBlogFeed() }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                            OutlineButton("Open Stories", { activeTab = 1 }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(filteredWeb, key = { _, post -> "w_${post.id}" }) { idx, post ->
                                val saved = post.id in state.savedIds
                                val tint = Sx.LeadPastels[idx % Sx.LeadPastels.size]
                                if (idx == 0) {
                                    LeadArticleCard(
                                        kicker = post.platform.ifBlank { post.topic },
                                        title = post.title,
                                        cta = "Read here",
                                        pastel = tint,
                                        artRes = R.drawable.ill_ch_workplace_interviews_fluency,
                                        imageUrl = post.bannerUrl,
                                        saved = saved,
                                        onSave = { vm.toggleSaveBlog(post) },
                                        onOpen = { launchWebPost(post) }
                                    )
                                    if (filteredWeb.size > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            "More to read",
                                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 24.sp),
                                            color = Sx.Ink
                                        )
                                    }
                                } else {
                                    CompactArticleRow(
                                        kicker = "${post.platform.ifBlank { post.topic }} · ${post.readMinutes} min",
                                        title = post.title,
                                        pastel = tint,
                                        artRes = when (idx % 5) {
                                            0 -> R.drawable.ill_lib_books
                                            1 -> R.drawable.ill_lib_listening
                                            2 -> R.drawable.ill_lib_dictionary
                                            3 -> R.drawable.ill_prof_learning_preferences
                                            else -> R.drawable.ill_game_speaking_challenge
                                        },
                                        imageUrl = post.bannerUrl,
                                        saved = saved,
                                        onSave = { vm.toggleSaveBlog(post) },
                                        onOpen = { launchWebPost(post) }
                                    )
                                }
                            }
                            item(key = "web_more") {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (state.loadingMore) {
                                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Sx.BlueInk)
                                    } else {
                                        OutlineButton("Load more", { vm.loadMoreBlogFeed() }, borderColor = Sx.ProtoBtnOutline)
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: Live Gemini bilingual stories + starter library
                    1 -> {
                        item(key = "story_creator") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Sx.Well)
                                    .border(1.dp, Sx.Line, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Create a bilingual story",
                                    style = SxType.CardTitle,
                                    color = Sx.Ink
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Sx.White)
                                            .border(1.dp, Sx.Line, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        if (storyPrompt.isEmpty()) {
                                            Text(
                                                "Topic e.g. Monsoon train to Goa",
                                                style = SxType.BodySmall,
                                                color = Sx.Control,
                                                maxLines = 1
                                            )
                                        }
                                        BasicTextField(
                                            value = storyPrompt,
                                            onValueChange = { storyPrompt = it.take(140); storyError = null },
                                            singleLine = true,
                                            textStyle = SxType.BodySmall.copy(color = Sx.Ink),
                                            cursorBrush = SolidColor(Sx.Ink),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (generatingStory) Sx.Control else Sx.Ink)
                                            .clickable(enabled = !generatingStory) {
                                                generatingStory = true
                                                storyError = null
                                                scope.launch {
                                                    when (val res = vm.tutorService.generateBilingualStory(
                                                        topic = storyPrompt.trim(),
                                                        level = com.example.data.UserRepository.cefrToProfileLevel(p.cefrLevel),
                                                        anchor = p.anchorLanguage
                                                    )) {
                                                        is com.example.data.TutorResult.Success -> {
                                                            store.keep(res.value)
                                                            aiStories = store.aiStories()
                                                            storyPrompt = ""
                                                            launchStory(res.value)
                                                        }
                                                        is com.example.data.TutorResult.Failure -> {
                                                            storyError = res.error.userMessage
                                                        }
                                                    }
                                                    generatingStory = false
                                                }
                                            }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (generatingStory) "Writing…" else "Write",
                                            style = SxType.ButtonSmall,
                                            color = Sx.White
                                        )
                                    }
                                }
                                storyError?.let { err ->
                                    Text(err, style = SxType.BodySmall, color = Sx.Red)
                                }
                            }
                        }
                        if (filteredStories.isEmpty()) {
                            item(key = "stories_empty") {
                                EmptyJournalState("Nothing here yet", "Try a different search or write a story above.")
                            }
                        } else {
                            itemsIndexed(filteredStories, key = { _, s -> s.id }) { idx, s ->
                                val saved = s.id in bookmarks
                                val isDone = s.id in finishedIds
                                val labelPrefix = if (s.sourceLabel.isNotBlank()) "${s.sourceLabel} · " else ""
                                if (idx == 0) {
                                    LeadArticleCard(
                                        kicker = "$labelPrefix${s.category} · ${s.readMinutes} min",
                                        title = s.title,
                                        cta = if (isDone) "Read again" else "Read story",
                                        pastel = s.pastelColor,
                                        artRes = s.artRes,
                                        imageUrl = "",
                                        saved = saved,
                                        onSave = { store.keep(s); bookmarks = store.toggleBookmark(s.id) },
                                        onOpen = { launchStory(s) }
                                    )
                                    if (filteredStories.size > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            "More to read",
                                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 24.sp),
                                            color = Sx.Ink
                                        )
                                    }
                                } else {
                                    CompactArticleRow(
                                        kicker = "$labelPrefix${s.category} · ${s.readMinutes} min",
                                        title = s.title,
                                        pastel = s.pastelColor,
                                        artRes = s.artRes,
                                        imageUrl = "",
                                        saved = saved,
                                        onSave = { store.keep(s); bookmarks = store.toggleBookmark(s.id) },
                                        onOpen = { launchStory(s) }
                                    )
                                }
                            }
                        }
                    }

                    // TAB 2: Saved (bookmarked stories + saved web articles)
                    2 -> {
                        if (savedStories.isEmpty() && savedWebPosts.isEmpty()) {
                            item(key = "saved_empty") {
                                EmptyJournalState("Nothing here yet", "Tap a bookmark to save an article.")
                            }
                        } else {
                            itemsIndexed(savedStories, key = { _, s -> "sv_${s.id}" }) { _, s ->
                                CompactArticleRow(
                                    kicker = "${s.category} · ${s.readMinutes} min",
                                    title = s.title,
                                    pastel = s.pastelColor,
                                    artRes = s.artRes,
                                    imageUrl = "",
                                    saved = true,
                                    onSave = { bookmarks = store.toggleBookmark(s.id) },
                                    onOpen = { launchStory(s) }
                                )
                            }
                            itemsIndexed(savedWebPosts, key = { _, post -> "sw_${post.id}" }) { idx, post ->
                                CompactArticleRow(
                                    kicker = post.platform.ifBlank { post.topic },
                                    title = post.title,
                                    pastel = Sx.LeadPastels[idx % Sx.LeadPastels.size],
                                    artRes = R.drawable.ill_lib_books,
                                    imageUrl = post.bannerUrl,
                                    saved = true,
                                    onSave = { vm.toggleSaveBlog(post) },
                                    onOpen = { launchWebPost(post) }
                                )
                            }
                        }
                    }

                    // TAB 3: Finished stories
                    3 -> {
                        if (finishedStories.isEmpty()) {
                            item(key = "done_empty") {
                                EmptyJournalState("Nothing here yet", "Finish a reading to see it here.")
                            }
                        } else {
                            itemsIndexed(finishedStories, key = { _, s -> "fn_${s.id}" }) { _, s ->
                                CompactArticleRow(
                                    kicker = "${s.category} · Finished",
                                    title = s.title,
                                    pastel = s.pastelColor,
                                    artRes = s.artRes,
                                    imageUrl = "",
                                    saved = s.id in bookmarks,
                                    onSave = { bookmarks = store.toggleBookmark(s.id) },
                                    onOpen = { launchStory(s) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Exact `.leadX` hero reading card (`21.dp` radius, pastel fill, top-right bookmark, `29.sp` serif). */
@Composable
private fun LeadArticleCard(
    kicker: String,
    title: String,
    cta: String,
    pastel: Color,
    artRes: Int,
    imageUrl: String,
    saved: Boolean,
    onSave: () -> Unit,
    onOpen: () -> Unit
) {
    val cardBg = Sx.LeadCardBg
    val cardInk = Sx.LeadCardInk
    val cardMuted = Sx.LeadCardMuted
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(21.dp))
            .background(cardBg)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 19.dp, end = 19.dp, top = 12.dp, bottom = 17.dp)
        ) {
            DynamicSurroundCoverImage(
                imageUrl = imageUrl,
                contentDescription = title,
                fallbackSurround = pastel,
                cornerRadius = 14.dp,
                innerPadding = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                EditorialSvgArt(
                    resId = artRes,
                    contentDescription = title,
                    width = 188.dp,
                    containerColor = Color.Transparent
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(kicker, style = SxType.BodySmall, color = cardMuted)
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                style = SxType.Display.copy(fontFamily = Serif, fontSize = 28.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp),
                color = cardInk,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(cta, style = SxType.ButtonSmall.copy(fontSize = 13.sp), color = cardInk)
                Icon(SxIcons.ArrowRight, null, tint = cardInk, modifier = Modifier.size(16.dp))
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClick = onSave),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(cardBg.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (saved) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                    contentDescription = if (saved) "Unsave article" else "Save article",
                    tint = cardInk,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/** Exact `.newsX` horizontal reading row: `93×85.dp` rounded thumbnail left, title center, bookmark right. */
@Composable
private fun CompactArticleRow(
    kicker: String,
    title: String,
    pastel: Color,
    artRes: Int,
    imageUrl: String,
    saved: Boolean,
    onSave: () -> Unit,
    onOpen: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            DynamicSurroundCoverImage(
                imageUrl = imageUrl,
                contentDescription = title,
                fallbackSurround = pastel,
                cornerRadius = 13.dp,
                innerPadding = 2.dp,
                modifier = Modifier.size(width = 96.dp, height = 84.dp)
            ) {
                EditorialSvgArt(
                    resId = artRes,
                    contentDescription = title,
                    width = 84.dp,
                    containerColor = Color.Transparent
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(kicker, style = SxType.BodySmall, color = Sx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    title,
                    style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp, lineHeight = 22.sp, letterSpacing = (-0.3).sp),
                    color = Sx.Ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(role = Role.Button, onClick = onSave),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (saved) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                    contentDescription = if (saved) "Unsave article" else "Save article",
                    tint = if (saved) Sx.Ink else Sx.Muted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Hairline(color = Sx.Line)
    }
}

@Composable
private fun EmptyJournalState(title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EditorialSvgArt(resId = R.drawable.ill_prof_saved_library, contentDescription = null, width = 160.dp)
        Text(title, style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink, textAlign = TextAlign.Center)
        Text(subtitle, style = SxType.Body, color = Sx.Muted, textAlign = TextAlign.Center)
    }
}
