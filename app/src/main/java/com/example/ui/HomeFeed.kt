package com.example.ui

import android.content.Context
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.UserProfile
import com.example.data.WordLookupHelper
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.avatarRes
import com.example.ui.components.markup
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeBlogFeed(
    vm: SpeakXViewModel,
    p: UserProfile,
    openProfile: () -> Unit,
    openLearn: () -> Unit = {}
) {
    val state by vm.blogFeed.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val avatarTint by vm.avatarTintIndex.collectAsStateWithLifecycle()
    var activePost by remember { mutableStateOf<BlogPost?>(null) }
    var fullParagraphs by remember { mutableStateOf<List<String>?>(null) }
    var loadingFullArticle by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val readerPrefs = remember { context.getSharedPreferences("speakx_reader_prefs", Context.MODE_PRIVATE) }
    var showFirstTimeGuide by remember { mutableStateOf(false) }

    val displayed = remember(state.posts, submittedQuery) {
        if (submittedQuery.isBlank()) state.posts
        else state.posts.filter {
            it.title.contains(submittedQuery, ignoreCase = true) ||
                it.excerpt.contains(submittedQuery, ignoreCase = true) ||
                it.topic.contains(submittedQuery, ignoreCase = true) ||
                it.author.contains(submittedQuery, ignoreCase = true) ||
                it.platform.contains(submittedQuery, ignoreCase = true) ||
                it.topic.equals("Search", ignoreCase = true)
        }
    }

    // Automatically load live Google News / Discover feed on first launch (zero dummy posts)
    LaunchedEffect(Unit) {
        if (state.page == 1 && state.posts.isEmpty()) {
            vm.refreshBlogFeed()
        }
    }

    // Endless scrolling: fetch next page when within 3 items of the bottom
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.selectedFilter) {
        if (shouldLoadMore && state.selectedFilter != "Saved" && !state.loading && !state.loadingMore) {
            vm.loadMoreBlogFeed()
        }
    }

    // #10 Swipe-down Pull-to-Refresh wrapper placed cleanly below the greeting header
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    markup("Hello, *${p.firstName}*"),
                    style = SxType.Display,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MonoLabel("Read and Learn", color = Sx.Muted)
            }
            com.example.ui.components.ProtoAvatar(
                avatarId = p.avatarId,
                tintIndex = avatarTint,
                size = 46.dp,
                borderColor = Sx.ProtoAvatarBorder,
                borderWidth = 1.dp,
                contentDescription = "Profile",
                modifier = Modifier.clickable(onClick = openProfile)
            )
        }
        PullToRefreshBox(
            isRefreshing = state.loading && state.posts.isNotEmpty(),
            onRefresh = {
                submittedQuery = ""
                searchQuery = ""
                vm.refreshBlogFeed()
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.ProtoTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) submittedQuery = ""
                        },
                        placeholder = "Search articles & topics…",
                        modifier = Modifier.weight(1f)
                    )
                    SxCard(
                        color = Sx.Ink,
                        borderColor = Sx.Ink,
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            submittedQuery = searchQuery.trim()
                            // #10 Real multi-source article search engine via backend/API
                            vm.searchBlogFeed(submittedQuery)
                        }
                    ) {
                        Text(
                            "Search",
                            style = SxType.ButtonSmall,
                            color = Sx.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                // Official SpeakX Colour Prototype `.big-cover` green hero card
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.GreenSoft,
                    borderColor = Sx.GreenSoft,
                    borderWidth = 0.dp,
                    shape = RoundedCornerShape(16.dp),
                    onClick = openLearn
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                markup("Make English\n*your own.*"),
                                style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 27.sp),
                                color = Sx.Ink
                            )
                            Text(
                                "Continue learning →",
                                style = SxType.ButtonSmall.copy(fontSize = 12.5.sp),
                                color = Sx.ProtoGreenInk
                            )
                        }
                        com.example.ui.components.EditorialSvgArt(
                            resId = com.example.R.drawable.ill_ch_speaking_pronunciation,
                            contentDescription = "Continue learning English",
                            width = 128.dp
                        )
                    }
                }

                if (state.loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                state.notice?.let {
                    MonoLabel(it, color = Sx.BlueInk)
                }
            }
        }

        if (displayed.isEmpty()) {
            item(key = "empty") {
                SxCard(Modifier.fillMaxWidth(), Sx.WellSoft) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            when {
                                state.selectedFilter == "Saved" -> "No saved articles yet"
                                state.loading -> "Loading live articles…"
                                else -> "No live articles loaded"
                            },
                            style = SxType.CardTitle
                        )
                        Text(
                            when {
                                state.selectedFilter == "Saved" -> "Tap the bookmark icon on any article to save it here."
                                state.loading -> "Fetching real stories from Google News, Wikimedia, DEV.to, Hashnode & Hacker News."
                                else -> "SpeakX never shows dummy placeholder guides. Check your connection and retry to load real articles."
                            },
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                        if (state.selectedFilter != "Saved" && !state.loading) {
                            OutlineButton("Retry Live Feed", onClick = vm::refreshBlogFeed)
                        }
                    }
                }
            }
        } else {
            items(displayed, key = { it.id }) { post ->
                val liked = post.id in state.likedIds
                val saved = post.id in state.savedIds
                BlogCard(
                    post = post,
                    liked = liked,
                    saved = saved,
                    onLike = { vm.toggleLikeBlog(post) },
                    onSave = { vm.toggleSaveBlog(post) },
                    onReadMore = {
                        vm.recordBlogRead(post)
                        fullParagraphs = null
                        loadingFullArticle = false
                        activePost = post
                        if (!readerPrefs.getBoolean("seen_reader_guide", false)) {
                            readerPrefs.edit().putBoolean("seen_reader_guide", true).apply()
                            showFirstTimeGuide = true
                        }
                    },
                    onLookupText = vm::lookupWord
                )
            }
        }

        if (state.selectedFilter != "Saved") {
            item(key = "footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.loadingMore) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Sx.Blue)
                            MonoLabel("Loading more stories…", color = Sx.Muted)
                        }
                    } else {
                        Text(
                            "Load more stories ↓",
                            style = SxType.ButtonSmall,
                            color = Sx.BlueInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Sx.BlueWash)
                                .clickable(onClick = vm::loadMoreBlogFeed)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
    } // end PullToRefreshBox
    } // end Column

    activePost?.let { post ->
        val saved = post.id in state.savedIds
        val displayedParagraphs = fullParagraphs ?: post.body.split("\n\n").filter { it.isNotBlank() }
        BlogReaderSheet(
            post = post,
            paragraphs = displayedParagraphs,
            expanded = fullParagraphs != null,
            loadingFull = loadingFullArticle,
            saved = saved,
            onSave = { vm.toggleSaveBlog(post) },
            onListen = { vm.pronounceWord("${post.title}. ${displayedParagraphs.joinToString(" ").take(420)}") },
            onLookupText = vm::lookupWord,
            onContinueReading = {
                if (!loadingFullArticle) {
                    loadingFullArticle = true
                    scope.launch {
                        fullParagraphs = BlogFeedRepository.fetchFullArticleParagraphs(post)
                        loadingFullArticle = false
                    }
                }
            },
            onDismiss = {
                vm.voice.stopSpeaking()
                activePost = null
                fullParagraphs = null
                loadingFullArticle = false
            }
        )
    }

    if (showFirstTimeGuide) {
        AlertDialog(
            onDismissRequest = { showFirstTimeGuide = false },
            containerColor = Sx.White,
            title = { Text("Quick Reading Tip", style = SxType.Title) },
            text = {
                Text(
                    "Long-press any word inside an article to hear its pronunciation, translate it into your anchor language, see its definition, or save it to your library.",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { showFirstTimeGuide = false }) { Text("Got it") }
            }
        )
    }

    lookupResult?.let { result ->
        val cleanId = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase().take(48) }
        val isSaved = savedWords.any { it.id.equals(cleanId, ignoreCase = true) }
        WordActionSheet(
            result = result,
            loading = lookupLoading,
            isSaved = isSaved,
            onPronounce = { vm.pronounceWordWithAudio(result.word, result.audioUrl) },
            onToggleSave = { vm.toggleSaveWord(result, activePost?.title ?: "Discover Feed") },
            onDismiss = vm::clearLookup
        )
    }
}

@Composable
private fun BlogCard(
    post: BlogPost,
    liked: Boolean,
    saved: Boolean,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onReadMore: () -> Unit,
    onLookupText: (String) -> Unit
) {
    val banner = post.bannerUrl.ifBlank { BlogFeedRepository.fallbackBannerForTopic(post.topic, post.id) }
    val avatarOrLogo = remember(post.authorAvatarUrl, post.publisherLogoUrl, post.sourceUrl, post.url) {
        post.authorAvatarUrl.ifBlank {
            post.publisherLogoUrl.ifBlank {
                BlogFeedRepository.faviconUrl(post.sourceUrl.ifBlank { post.url })
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReadMore)
            .padding(vertical = 8.dp)
    ) {
        // Real author avatar or real publisher logo (never Google News wrapper icon)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Sx.WellSoft)
                    .border(1.dp, Sx.Line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    post.author.firstOrNull()?.uppercase() ?: "S",
                    style = SxType.BodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = Sx.Ink
                )
                if (avatarOrLogo.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = avatarOrLogo,
                        contentDescription = post.author,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
            }
            val byline = if (post.platform.isBlank() || post.author.equals(post.platform, ignoreCase = true)) {
                post.author
            } else {
                "${post.author} · ${post.platform}"
            }
            Text(
                byline,
                style = SxType.BodySmall.copy(fontSize = 12.sp),
                color = Sx.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Gap(10)
        // Editorial 2-column layout with crisp 16:11 cover media thumbnail
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    post.title,
                    style = SxType.Title.copy(
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Sx.Ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(5)
                Text(
                    post.excerpt,
                    style = SxType.BodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                    color = Sx.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SubcomposeAsyncImage(
                model = banner,
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(Modifier.fillMaxSize().background(Sx.WellSoft))
                },
                error = {
                    Box(Modifier.fillMaxSize().background(Sx.BlueWash), contentAlignment = Alignment.Center) {
                        Text(post.topic.take(1).uppercase(), style = SxType.CardTitle, color = Sx.BlueInk)
                    }
                },
                modifier = Modifier
                    .size(width = 104.dp, height = 74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Sx.Line, RoundedCornerShape(10.dp))
                    .background(Sx.WellSoft)
            )
        }
        Gap(12)
        // Medium-style clean meta & actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${post.topic} · ${post.readMinutes} min read",
                style = SxType.BodySmall.copy(fontSize = 12.sp),
                color = Sx.Muted,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onLookupText(post.title) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(SxIcons.Volume, null, Modifier.size(14.dp), tint = Sx.Muted)
                Spacer(Modifier.width(4.dp))
                Text("Define", style = SxType.BodySmall.copy(fontSize = 12.sp), color = Sx.Muted)
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                if (saved) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                contentDescription = "Save",
                tint = if (saved) Sx.Ink else Sx.Muted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onSave)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Read More →",
                style = SxType.BodySmall.copy(
                    fontFamily = Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium
                ),
                color = Sx.BlueInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onReadMore)
                    .padding(vertical = 2.dp)
            )
        }
        Gap(12)
        Hairline(color = Sx.Divider)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlogReaderSheet(
    post: BlogPost,
    paragraphs: List<String>,
    expanded: Boolean,
    loadingFull: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
    onListen: () -> Unit,
    onLookupText: (String) -> Unit,
    onContinueReading: () -> Unit,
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
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Medium.com-inspired top bar: Close on left; Listen, Save, Continue Reading sideways on upper right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SxCard(
                    modifier = Modifier.size(34.dp),
                    color = Sx.WellSoft,
                    borderColor = Sx.Line,
                    shape = CircleShape,
                    onClick = onDismiss
                ) {
                    Icon(SxIcons.Close, "Close", Modifier.align(Alignment.Center).size(15.dp), tint = Sx.Ink)
                }
                Spacer(Modifier.weight(1f))
                val context = androidx.compose.ui.platform.LocalContext.current
                if (post.url.startsWith("https://")) {
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(post.url)))
                        }
                    }) { Text("Browser") }
                }
                SxCard(
                    color = Sx.WellSoft,
                    borderColor = Sx.Line,
                    shape = RoundedCornerShape(18.dp),
                    onClick = onListen
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(SxIcons.Volume, "Listen", Modifier.size(15.dp), tint = Sx.Ink)
                        Text("Listen", style = SxType.ButtonSmall, color = Sx.Ink)
                    }
                }
                SxCard(
                    color = if (saved) Sx.BlueWash else Sx.WellSoft,
                    borderColor = if (saved) Sx.BlueSoft else Sx.Line,
                    shape = RoundedCornerShape(18.dp),
                    onClick = onSave
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (saved) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                            "Save",
                            Modifier.size(15.dp),
                            tint = if (saved) Sx.BlueInk else Sx.Ink
                        )
                        Text(
                            if (saved) "Saved" else "Save",
                            style = SxType.ButtonSmall,
                            color = if (saved) Sx.BlueInk else Sx.Ink
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Sx.WellSoft)
            ) {
                SubcomposeAsyncImage(
                    model = post.bannerUrl.ifBlank { BlogFeedRepository.fallbackBannerForTopic(post.topic, post.id) },
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(post.platform, background = Sx.BlueWash, foreground = Sx.BlueInk)
                Chip("${post.topic} · ${post.readMinutes} min", background = Sx.WellSoft, foreground = Sx.Ink)
            }
            Text(post.title, style = SxType.Title)
            Text(
                "By ${post.author}",
                style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                color = Sx.Muted
            )
            Hairline(color = Sx.Divider)
            paragraphs.forEach { paragraph ->
                InteractiveParagraph(
                    text = paragraph,
                    onWordLongPress = onLookupText
                )
            }
            if (loadingFull) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Sx.Blue)
                    Spacer(Modifier.width(8.dp))
                    MonoLabel("Loading full article…", color = Sx.Muted)
                }
            } else if (!expanded && post.url.startsWith("https://")) {
                PrimaryButton("Continue Reading", onClick = onContinueReading)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
