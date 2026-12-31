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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BlogPost
import com.example.data.JournalReaderStore
import com.example.data.JournalStories
import com.example.data.JournalStory
import com.example.data.UserProfile
import com.example.ui.components.CompactArticleSkeleton
import com.example.ui.components.DynamicSurroundCoverImage
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.LeadArticleSkeleton
import com.example.ui.components.OutlineButton
import com.example.ui.components.SxIcons
import com.example.ui.components.ThemeToggleSwitch
import com.example.ui.components.markup
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Updated Home feed layout:
 * 1. Greeting (`Hello, *Name*`) + illustrated `ThemeToggleSwitch`
 * 2. 3 evenly spaced tabs: `From the web` | `Stories` | `Saved` (Finished tab removed)
 * 3. `Search articles and topics` inside `From the web` tab exclusively (no refresh button or status text)
 * 4. Featured article + `More to read` with pull-to-refresh, lazy loading & shimmer skeletons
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
    // 0 = From the web, 1 = Stories, 2 = Saved
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var bookmarks by remember { mutableStateOf(store.bookmarkedStoryIds()) }
    var aiStories by remember { mutableStateOf(store.aiStories()) }
    var seenStoryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var orderedBuiltInStories by remember { mutableStateOf(JournalStories.rotateStories(JournalStories.all, emptySet())) }
    var refreshingStories by remember { mutableStateOf(false) }
    var isPullRefreshing by remember { mutableStateOf(false) }
    var storyPrompt by rememberSaveable { mutableStateOf("") }
    var generatingStory by remember { mutableStateOf(false) }
    var storyError by remember { mutableStateOf<String?>(null) }
    var localReaderStory by remember { mutableStateOf<JournalStory?>(null) }
    var hadSearch by remember { mutableStateOf(false) }

    // Refresh feed & local collections every time the learner visits/revisits Home
    LaunchedEffect(Unit) {
        bookmarks = store.bookmarkedStoryIds()
        aiStories = store.aiStories()
        if (searchQuery.isBlank()) {
            vm.refreshBlogFeed(forceRotate = true)
        }
    }
    LaunchedEffect(state.loading) {
        if (!state.loading) isPullRefreshing = false
    }

    // Debounced real web search (300ms) inside From the web tab; restores regular feed on clear
    LaunchedEffect(searchQuery, activeTab) {
        if (activeTab != 0) return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            if (hadSearch) {
                hadSearch = false
                vm.clearBlogSearch()
            }
            return@LaunchedEffect
        }
        hadSearch = true
        delay(300L)
        vm.searchBlogFeed(q)
    }

    localReaderStory?.let { activeStory ->
        ReadingModeScreen(
            vm = vm,
            p = p,
            story = activeStory,
            onBack = {
                bookmarks = store.bookmarkedStoryIds()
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
        seenStoryIds = seenStoryIds + s.id
        if (openStoryReader != null) openStoryReader(s) else localReaderStory = s
    }

    // Launch reader immediately so learners see hero + shimmer skeleton while full article/media load
    fun launchWebPost(post: BlogPost) {
        vm.recordBlogRead(post)
        val initial = JournalStories.fromBlogPost(post)
        launchStory(initial)
    }

    // Endless scrolling for live web feed (disabled during active search)
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, activeTab, searchQuery) {
        if (activeTab == 0 && searchQuery.isBlank() && shouldLoadMore && !state.loading && !state.loadingMore && state.posts.isNotEmpty()) {
            vm.loadMoreBlogFeed()
        }
    }

    val q = searchQuery.trim()
    val webPosts = state.posts
    val storiesList = remember(aiStories, orderedBuiltInStories) { aiStories + orderedBuiltInStories }
    val savedStories = remember(bookmarks) { bookmarks.mapNotNull(store::resolve) }
    val savedWebPosts = remember(state.posts, state.savedIds) {
        state.posts.filter { it.id in state.savedIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
    ) {
        // 1. Greeting + theme toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 21.dp, end = 21.dp, top = 16.dp, bottom = 10.dp),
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

        // 2. Three evenly aligned tabs: From the web | Stories | Saved
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 21.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("From the web", "Stories", "Saved").forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Tab) { activeTab = idx }
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            label,
                            style = SxType.Body.copy(
                                fontSize = 13.5.sp,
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
        }
        Hairline(color = Sx.Line, modifier = Modifier.padding(horizontal = 21.dp))

        PullToRefreshBox(
            isRefreshing = (activeTab == 0 && isPullRefreshing && state.loading) || (activeTab == 1 && refreshingStories),
            onRefresh = {
                if (activeTab == 0) {
                    isPullRefreshing = true
                    hadSearch = false
                    searchQuery = ""
                    vm.refreshBlogFeed(forceRotate = true)
                } else if (activeTab == 1) {
                    refreshingStories = true
                    val nextSeen = if (seenStoryIds.size >= JournalStories.all.size) emptySet() else seenStoryIds
                    orderedBuiltInStories = JournalStories.rotateStories(JournalStories.all, nextSeen)
                    aiStories = store.aiStories()
                    scope.launch {
                        delay(260L)
                        refreshingStories = false
                    }
                }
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
                    // TAB 0: From the web (Search bar exclusively here — no status text or refresh button)
                    0 -> {
                        item(key = "web_search") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Sx.White)
                                    .border(1.dp, Sx.Line, RoundedCornerShape(14.dp))
                                    .padding(start = 13.dp, end = 4.dp),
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
                                        onValueChange = { searchQuery = it.take(120) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = {
                                            if (searchQuery.isNotBlank()) vm.searchBlogFeed(searchQuery.trim())
                                        }),
                                        textStyle = SxType.Body.copy(fontSize = 13.sp, color = Sx.Ink),
                                        cursorBrush = SolidColor(Sx.Ink),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable(role = Role.Button) {
                                                searchQuery = ""
                                                hadSearch = false
                                                vm.clearBlogSearch()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(SxIcons.Close, "Clear search", tint = Sx.Muted, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }

                        if (state.loading && webPosts.isEmpty()) {
                            item(key = "sk_lead") { LeadArticleSkeleton() }
                            items(4, key = { "sk_row_$it" }) { CompactArticleSkeleton() }
                        } else if (webPosts.isEmpty()) {
                            item(key = "web_empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    EditorialSvgArt(
                                        resId = R.drawable.ill_prof_saved_library,
                                        contentDescription = null,
                                        width = 160.dp
                                    )
                                    Text(
                                        if (q.isNotBlank()) "No results for “$q”" else "No live articles loaded",
                                        style = SxType.Title.copy(fontFamily = Serif),
                                        color = Sx.Ink,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        state.notice ?: if (q.isNotBlank()) "Try another keyword or clear your search to return to the feed."
                                        else "Check your connection and pull down to retry, or switch to Stories.",
                                        style = SxType.BodySmall,
                                        color = Sx.Muted,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (q.isNotBlank()) {
                                            OutlineButton("Clear search", {
                                                searchQuery = ""
                                                hadSearch = false
                                                vm.clearBlogSearch()
                                            }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                        } else {
                                            OutlineButton("Retry feed", { vm.refreshBlogFeed(forceRotate = true) }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                        }
                                        OutlineButton("Open Stories", { activeTab = 1 }, Modifier.weight(1f), borderColor = Sx.ProtoBtnOutline)
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(webPosts, key = { _, post -> "w_${post.id}" }) { idx, post ->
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
                                    if (webPosts.size > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            if (q.isNotBlank()) "More results" else "More to read",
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
                            if (q.isBlank()) {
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
                    }

                    // TAB 1: Rich bilingual stories + context-aware Gemini generator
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
                                Text("Create a bilingual story", style = SxType.CardTitle, color = Sx.Ink)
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
                                                "Topic e.g. My first interview, DevOps stand-up",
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

                        if (refreshingStories || generatingStory) {
                            item(key = "st_sk_lead") { LeadArticleSkeleton() }
                            items(2, key = { "st_sk_$it" }) { CompactArticleSkeleton() }
                        } else if (storiesList.isEmpty()) {
                            item(key = "stories_empty") {
                                EmptyJournalState("Nothing here yet", "Write a bilingual story above to start reading.")
                            }
                        } else {
                            itemsIndexed(storiesList, key = { _, s -> s.id }) { idx, s ->
                                val saved = s.id in bookmarks
                                val labelPrefix = if (s.sourceLabel.isNotBlank()) "${s.sourceLabel} · " else ""
                                if (idx == 0) {
                                    LeadArticleCard(
                                        kicker = "$labelPrefix${s.category} · ${s.readMinutes} min",
                                        title = s.title,
                                        cta = "Read story",
                                        pastel = s.pastelColor,
                                        artRes = s.artRes,
                                        imageUrl = "",
                                        saved = saved,
                                        onSave = { store.keep(s); bookmarks = store.toggleBookmark(s.id) },
                                        onOpen = { launchStory(s) }
                                    )
                                    if (storiesList.size > 1) {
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

                    // TAB 2: Saved (bookmarked stories + saved web articles preserved unchanged)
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
                                    imageUrl = s.imageUrl,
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
                }
            }
        }
    }
}

/** Hero reading card (`21.dp` radius, shimmer placeholder while remote cover loads). */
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
                showShimmerWhileLoading = imageUrl.startsWith("https://"),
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

/** Compact reading row with shimmer placeholder while remote thumbnail loads. */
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
                showShimmerWhileLoading = imageUrl.startsWith("https://"),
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
