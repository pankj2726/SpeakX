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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.UserProfile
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
    var activePost by remember { mutableStateOf<BlogPost?>(null) }
    val context = LocalContext.current

    val displayed = remember(state.posts, state.selectedFilter, state.savedIds) {
        when (state.selectedFilter) {
            "For You" -> state.posts
            "Saved" -> state.posts.filter { it.id in state.savedIds }
            else -> state.posts.filter { it.topic.equals(state.selectedFilter, ignoreCase = true) }
        }
    }

    Sheet {
        Gap(10)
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
                MonoLabel("Ad-free English blogs & guides", color = Sx.Muted)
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
        Gap(14)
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
            Gap(8)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        state.notice?.let {
            Gap(6)
            MonoLabel(it, color = Sx.BlueInk)
        }
        Gap(14)
        if (displayed.isEmpty()) {
            SxCard(Modifier.fillMaxWidth(), Sx.WellSoft) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (state.selectedFilter == "Saved") "No saved articles yet" else "No articles for this topic yet",
                        style = SxType.CardTitle
                    )
                    Text(
                        if (state.selectedFilter == "Saved") "Tap the bookmark icon on any blog post to save it here."
                        else "Tap Refresh to fetch fresh ad-free English reads.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                }
            }
        } else {
            displayed.forEach { post ->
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
                    }
                )
                Gap(12)
            }
        }
        Gap(12)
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
}

@Composable
private fun BlogCard(
    post: BlogPost,
    liked: Boolean,
    saved: Boolean,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onReadMore: () -> Unit
) {
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        onClick = onReadMore
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Chip(post.platform, background = Sx.BlueWash, foreground = Sx.BlueInk)
                Chip(post.topic, background = Sx.WellSoft, foreground = Sx.Ink)
                Spacer(Modifier.weight(1f))
                MonoLabel("${post.readMinutes} min", color = Sx.Muted)
            }
            Gap(10)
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
            Text(
                post.excerpt,
                style = SxType.BodySmall,
                color = Sx.InkSoft,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Gap(12)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlogReaderSheet(
    post: BlogPost,
    liked: Boolean,
    saved: Boolean,
    onLike: () -> Unit,
    onSave: () -> Unit,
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
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
            Text(
                post.body,
                style = SxType.Body.copy(lineHeight = 23.sp),
                color = Sx.Ink
            )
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
