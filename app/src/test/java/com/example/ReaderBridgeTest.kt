package com.example

import com.example.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderBridgeTest {
    @Test fun pagesPreserveParagraphOrder() {
        val text = List(220) { "Sentence $it." }
        val pages = BookOfflineStore.paginateBlocks(text.map { BookBlock.Paragraph(it) })
        assertTrue(pages.size > 1)
        assertEquals(text, pages.flatten().map { (it as BookBlock.Paragraph).text })
    }

    @Test fun longPassagesKeepEveryWordWithinTheRequestLimit() {
        val text = List(120) { "It’s time to practise नमस्ते $it." }.joinToString(" ")
        val chunks = JournalTranslator.chunks(text)
        assertEquals(text, chunks.joinToString(" "))
        assertTrue(chunks.all { it.toByteArray().size <= 450 })
    }

    @Test fun savedPagesReopenWithoutNetworkOrMutableFeed() {
        val store = JournalReaderStore(RuntimeEnvironment.getApplication())
        val page = JournalStories.all.first().copy(id = "book-example-p2", category = "Page 3")
        store.keep(page)
        val restored = JournalReaderStore(RuntimeEnvironment.getApplication()).resolve(page.id)
        assertNotNull(restored)
        assertEquals(page.lines.map { it.en }, restored!!.lines.map { it.en })
        assertFalse(restored.isWebArticle)
        assertEquals(page.title, restored.title)
    }
}
