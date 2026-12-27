package com.example

import com.example.data.*
import com.example.ui.readerPages
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReaderBridgeTest {
    private val sample = FreeBooksRepository.verifiedPublicDomainStarters.first()
    @Test fun pagesPreserveOrderAndPreferTheDownloadedBook() {
        val text = List(220) { "Sentence $it." }
        val pages = readerPages(sample.copy(blocks = text.map { BookBlock.Paragraph(it) }))
        assertTrue(pages.size > 1)
        assertEquals(text, pages.flatten())
        assertEquals(listOf("Good morning.", "How are you?"), readerPages(
            sample.copy(blocks = emptyList(), paragraphs = listOf("Good morning. How are you?"))
        ).flatten())
    }

    @Test fun savedPagesReopenWithoutNetworkOrMutableFeed() {
        val store = JournalReaderStore(RuntimeEnvironment.getApplication())
        val page = JournalStories.all.first().copy(id = "book:example:2:100", category = "Page 3")
        store.keep(page)
        val restored = JournalReaderStore(RuntimeEnvironment.getApplication()).resolve(page.id)
        assertNotNull(restored)
        assertEquals(page.lines.map { it.en }, restored!!.lines.map { it.en })
        assertFalse(restored.isWebArticle)
        assertEquals(page.title, restored.title)
    }
}
