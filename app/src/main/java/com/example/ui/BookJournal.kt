package com.example.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.data.*
import com.example.viewmodel.SpeakXViewModel

internal fun readerPages(book: Story): List<List<String>> {
    val paragraphs = book.blocks.filterIsInstance<BookBlock.Paragraph>().map { it.text }
        .ifEmpty { book.paragraphs }
    val lines = paragraphs.flatMap { paragraph ->
        paragraph.trim().split(Regex("(?<=[.!?])\\s+(?=[A-Z“])")).filter(String::isNotBlank)
            .flatMap { sentence ->
                if (sentence.length <= 480) listOf(sentence)
                else sentence.split(Regex("\\s+")).chunked(44).map { it.joinToString(" ") }
            }
    }
    return BookOfflineStore.paginateBlocks(lines.map { BookBlock.Paragraph(it) })
        .map { page -> page.filterIsInstance<BookBlock.Paragraph>().map { it.text } }
        .filter { it.isNotEmpty() }
}

@Composable
internal fun BookJournal(vm: SpeakXViewModel, profile: UserProfile, book: Story, back: () -> Unit, coach: (JournalStory) -> Unit) {
    val context = LocalContext.current
    val position = remember { context.getSharedPreferences("book-reader-v1", 0) }
    val pages = remember(book.id, book.blocks, book.paragraphs) { readerPages(book) }
    var edition by rememberSaveable(book.id) { mutableStateOf(false) }
    if (edition || pages.isEmpty()) {
        BookReaderScreen(vm, book) { if (pages.isEmpty()) back() else edition = false }
        return
    }
    var page by rememberSaveable(book.id) { mutableIntStateOf(position.getInt(book.id, 0)) }
    val index = page.coerceIn(pages.indices)
    val story = remember(book.id, pages, index) {
        val part = pages[index]
        val post = BlogPost(book.id, book.title, book.author, book.author, book.category,
            part.first(), part.joinToString("\n\n"), 1, url = book.sourceUrl)
        JournalStories.fromBlogPost(post, part).copy(
            id = "book:${book.id}:$index:${part.hashCode()}",
            artRes = R.drawable.ill_lib_books,
            category = "${book.author} · Page ${index+1} of ${pages.size}",
            isWebArticle = false
        )
    }
    LaunchedEffect(index, pages.size) {
        if (pages.size > 1) position.edit().putInt(book.id, index).apply()
    }
    key(story.id) {
        ReadingModeScreen(vm, profile, story, back, onOpenCoach = coach,
            previousPage = if (index > 0) ({ page = index - 1 }) else null,
            nextPage = if (index < pages.lastIndex) ({ page = index + 1 }) else null,
            fullEdition = { edition = true })
    }
}
