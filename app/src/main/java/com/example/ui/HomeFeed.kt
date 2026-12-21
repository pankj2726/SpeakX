package com.example.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import coil.compose.AsyncImage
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

@Composable
fun HomeBlogFeed(
    vm: SpeakXViewModel,
    p: UserProfile,
    openProfile: () -> Unit
) {
    val state by vm.blogFeed.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    var activePost by remember { mutableStateOf<BlogPost?>(null) }
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val displayed = remember(state.posts, state.selectedFilter, state.savedIds) {
        when (state.selectedFilter) {
            "For You" -> state.posts
            "Saved" -> state.posts.filter { it.id in state.savedIds }
            else -> state.posts.filter {
                it.topic.equals(state.selectedFilter, ignoreCase = true) ||
                    it.platform.equals(state.selectedFilter, ignoreCase = true)
            }
        }
    }

    // Automatically load live Google News / Discover feed on first launch
    LaunchedEffect(Unit) {
        if (state.page == 1 && state.posts.size <= BlogFeedRepository.curatedGuides.size) {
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

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            markup("Hello, *${p.firstName}*"),
                            style = SxType.Display,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MonoLabel("Discover · Google News & Blogs", color = Sx.Muted)
                    }
                    Image(
                        painter = painterResource(avatarRes(p.avatarId)),
                        contentDescription = "Profile",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Sx.Ink, CircleShape)
                            .clickable(onClick = openProfile)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BlogFeedRepository.filters.forEach { filter ->
                        val selected = state.selectedFilter == filter
                        SxCard(
                            color = if (selected) Sx.Ink else Sx.CardSoft,
                            borderColor = if (selected) Sx.Ink else Sx.Line,
                            shape = RoundedCornerShape(20.dp),
                            onClick = { vm.selectBlogFilter(filter) }
                        ) {
                            Text(
                                if (filter == "Saved" && state.savedIds.isNotEmpty()) "Saved (${state.savedIds.size})" else filter,
                                style = SxType.ButtonSmall,
                                color = if (selected) Sx.White else Sx.Ink,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                    SxCard(
                        color = Sx.BlueWash,
                        borderColor = Sx.BlueSoft,
                        shape = RoundedCornerShape(20.dp),
                        onClick = if (state.loading) null else vm::refreshBlogFeed
                    ) {
                        Text(
                            if (state.loading) "Refreshing…" else "↻ Refresh",
                            style = SxType.ButtonSmall,
                            color = Sx.BlueInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (state.selectedFilter == "Saved") "No saved articles yet" else "No articles for this topic yet",
                            style = SxType.CardTitle
                        )
                        Text(
                            if (state.selectedFilter == "Saved") "Tap the bookmark icon on any post to save it here."
                            else "Scroll or tap Refresh to load fresh Discover articles.",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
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
                        activePost = post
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

    activePost?.let { post ->
        val liked = post.id in state.likedIds
        val saved = post.id in state.savedIds
        BlogReaderSheet(
            post = post,
            liked = liked,
            saved = saved,
            onLike = { vm.toggleLikeBlog(post) },
            onSave = { vm.toggleSaveBlog(post) },
            onLookupText = vm::lookupWord,
            onOpenExternal = {
                if (post.url.startsWith("https://")) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(post.url)))
                    }
                }
            },
            onDismiss = { activePost = null }
        )
    }

    lookupResult?.let { result ->
        val cleanId = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase().take(48) }
        val isSaved = savedWords.any { it.id.equals(cleanId, ignoreCase = true) }
        WordActionSheet(
            result = result,
            loading = lookupLoading,
            isSaved = isSaved,
            onPronounce = { vm.pronounceWord(result.word) },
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
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        onClick = onReadMore
    ) {
        Column {
            // 16:9 Editorial Discover Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1A283A), Color(0xFF2B4C6F))
                        )
                    )
            ) {
                val banner = post.bannerUrl.ifBlank { BlogFeedRepository.fallbackBannerForTopic(post.topic) }
                AsyncImage(
                    model = banner,
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.08f),
                                0.55f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.55f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Chip(post.platform, background = Color.White.copy(alpha = 0.92f), foreground = Sx.Ink)
                    Chip(post.topic, background = Sx.Ink.copy(alpha = 0.72f), foreground = Sx.White)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Chip(
                        "${post.readMinutes} min read",
                        background = Color.Black.copy(alpha = 0.65f),
                        foreground = Color.White
                    )
                }
            }

            Column(Modifier.padding(16.dp)) {
                Text(
                    post.title,
                    style = SxType.Title.copy(fontSize = 20.sp, lineHeight = 25.sp),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(4)
                Text(
                    post.author,
                    style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                    color = Sx.Muted
                )
                Gap(8)
                InteractiveParagraph(
                    text = post.excerpt,
                    onTapParagraph = onReadMore,
                    onWordLongPress = onLookupText
                )
                Gap(4)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Sx.WellSoft)
                        .clickable { onLookupText(post.title) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(SxIcons.Volume, null, Modifier.size(13.dp), tint = Sx.BlueInk)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Translate / Pronounce / Define",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk
                    )
                }
                Gap(10)
                Hairline(color = Sx.Divider)
                Gap(8)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLike)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (liked) SxIcons.HeartFilled else SxIcons.Heart,
                            contentDescription = "Like",
                            tint = if (liked) Sx.Red else Sx.Muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (liked) "Liked" else "Like",
                            style = SxType.ButtonSmall,
                            color = if (liked) Sx.Red else Sx.Muted
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSave)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (saved) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                            contentDescription = "Save",
                            tint = if (saved) Sx.BlueInk else Sx.Muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (saved) "Saved" else "Save",
                            style = SxType.ButtonSmall,
                            color = if (saved) Sx.BlueInk else Sx.Muted
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Read More →",
                        style = SxType.BodySmall.copy(
                            fontFamily = Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Sx.BlueInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onReadMore)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlogReaderSheet(
    post: BlogPost,
    liked: Boolean,
    saved: Boolean,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onLookupText: (String) -> Unit,
    onOpenExternal: () -> Unit,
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
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A283A))
            ) {
                AsyncImage(
                    model = post.bannerUrl.ifBlank { BlogFeedRepository.fallbackBannerForTopic(post.topic) },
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
            MonoLabel("Long-press any word · or tap sentence button below", color = Sx.BlueInk)
            Hairline(color = Sx.Divider)
            post.body.split("\n\n").filter { it.isNotBlank() }.forEach { paragraph ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InteractiveParagraph(
                        text = paragraph,
                        onWordLongPress = onLookupText
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Sx.BlueWash)
                            .clickable { onLookupText(paragraph) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(SxIcons.Volume, null, Modifier.size(13.dp), tint = Sx.BlueInk)
                        Spacer(Modifier.width(5.dp))
                        Text("Sentence: Pronounce · Translate · Define", style = SxType.ButtonSmall, color = Sx.BlueInk)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    OutlineButton(
                        if (liked) "Liked ♥" else "Like",
                        onClick = onLike,
                        borderColor = if (liked) Sx.Red else Sx.Line
                    )
                }
                Box(Modifier.weight(1f)) {
                    OutlineButton(
                        if (saved) "Saved ✓" else "Save",
                        onClick = onSave,
                        borderColor = if (saved) Sx.Blue else Sx.Line
                    )
                }
            }
            if (post.url.startsWith("https://")) {
                PrimaryButton("Open full article on ${post.platform}", onClick = onOpenExternal)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
