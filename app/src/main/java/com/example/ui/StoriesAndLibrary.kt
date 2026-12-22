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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SavedWord
import com.example.data.Story
import com.example.data.StoryFeedRepository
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
    val stories by vm.storiesFeed.collectAsStateWithLifecycle()
    val category by vm.storyCategory.collectAsStateWithLifecycle()
    val loading by vm.storiesLoading.collectAsStateWithLifecycle()
    val notice by vm.storiesNotice.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filtered = if (category == "All") stories else stories.filter {
        it.category.equals(category, ignoreCase = true)
    }.ifEmpty { stories }

    Sheet(
        header = {
            SxTopBar(
                onBack = back,
                trailing = {
                    Text(
                        "Library (${savedWords.size})",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Sx.BlueWash)
                            .clickable(onClick = openLibrary)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            ) {
                Text("Stories & Books", style = SxType.TopBar)
            }
        }
    ) {
        Gap(8)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text("Free online library", style = SxType.Section)
                Text(
                    "Project Gutenberg novels, Open Library & classics.",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
            }
            SxCard(
                color = if (loading) Sx.Well else Sx.Ink,
                borderColor = if (loading) Sx.Line else Sx.Ink,
                shape = RoundedCornerShape(8.dp),
                onClick = if (loading) null else vm::refreshStoriesFeed
            ) {
                Text(
                    if (loading) "Loading…" else "Refresh feed",
                    style = SxType.ButtonSmall,
                    color = if (loading) Sx.Muted else Sx.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (loading) {
            Gap(8)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        notice?.let {
            Gap(6)
            MonoLabel(it, color = Sx.BlueInk)
        }
        Gap(12)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            StoryFeedRepository.categories.forEach { cat ->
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
        NoteBox("Reading tip", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text(
                "Long-press any word inside a story to translate, hear pronunciation, read its definition, and save it to your Library.",
                style = SxType.BodySmall
            )
        }
        Gap(14)
        filtered.forEach { story ->
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = Sx.White,
                onClick = { openStory(story) }
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Chip(story.source, background = Sx.BlueWash, foreground = Sx.BlueInk)
                        Chip("${story.level} · ${story.minutesLabel}", background = Sx.WellSoft, foreground = Sx.Ink)
                        Spacer(Modifier.weight(1f))
                        if (story.sourceUrl.startsWith("https://")) {
                            Text(
                                "Web",
                                style = SxType.LabelMedium,
                                color = Sx.Muted,
                                modifier = Modifier
                                    .clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.sourceUrl)))
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Gap(8)
                    Text(
                        story.title,
                        style = SxType.Title.copy(fontSize = 20.sp, lineHeight = 24.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Gap(2)
                    Text(
                        "By ${story.author}",
                        style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                        color = Sx.Muted
                    )
                    Gap(6)
                    Text(
                        story.summary,
                        style = SxType.BodySmall,
                        color = Sx.InkSoft,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Gap(8)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Read & listen →",
                            style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                            color = Sx.BlueInk
                        )
                    }
                }
            }
            Gap(10)
        }
        Gap(12)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun InteractiveParagraph(
    text: String,
    highlighted: Boolean = false,
    onTapParagraph: (() -> Unit)? = null,
    onWordLongPress: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onTapParagraph != null) Modifier.clickable(onClick = onTapParagraph) else Modifier)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        tokens.forEach { token ->
            Text(
                text = token,
                style = SxType.Body.copy(lineHeight = 23.sp),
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
    val due = words.filter { com.example.data.ReviewSchedule.isDue(reviews[it.id] ?: com.example.data.WordReview(), System.currentTimeMillis()) }
    Sheet(header = { Top(back, "Saved Library") }) {
        Gap(8)
        MonoLabel("${words.size} saved words", color = Sx.BlueInk)
        Gap(4)
        Text("Your Wordbook", style = SxType.Display)
        Text(
            "Words you long-press and save while reading stories appear here.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )
        Gap(16)
        if (words.isEmpty()) {
            NoteBox("Library is empty", color = Sx.WellSoft) {
                Text(
                    "Open any story from the online library and long-press a word to translate, hear it, and save it here.",
                    style = SxType.Body
                )
            }
            Gap(14)
            PrimaryButton("Browse Stories", onClick = openStories)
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
