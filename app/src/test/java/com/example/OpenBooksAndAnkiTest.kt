package com.example

import com.example.data.FreeBooksRepository
import com.example.data.PublicDomainGuard
import com.example.data.SavedWord
import com.example.data.WordDifficultyHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class OpenBooksAndAnkiTest {

    @Test
    fun parseDBooks_labelsAsOpenEbookNotPublicDomain() {
        val json = """
            {
              "status": "ok",
              "total": 1,
              "books": [
                {
                  "id": "1503212300",
                  "title": "Invent With Python",
                  "subtitle": "A beginner guide",
                  "authors": "Al Sweigart",
                  "image": "https://www.dbooks.org/img/books/1503212300s.jpg",
                  "url": "https://www.dbooks.org/invent-1503212300/"
                }
              ]
            }
        """.trimIndent()
        val parsed = FreeBooksRepository.parseDBooks(json, "Career & Tech")
        assertEquals(1, parsed.size)
        val book = parsed.first()
        assertEquals("dBooks", book.source)
        assertFalse(book.isPublicDomainVerified)
        assertEquals("Open eBook", book.licenceLabel)
        assertTrue(book.sourceUrl.startsWith("https://www.dbooks.org/"))
    }

    @Test
    fun parseOpenLibraryBooks_usesArchiveReaderLinkAndPages() {
        val json = """
            {
              "docs": [
                {
                  "key": "/works/OL123W",
                  "title": "Gitanjali",
                  "author_name": ["Rabindranath Tagore"],
                  "first_publish_year": 1912,
                  "cover_i": 42,
                  "number_of_pages_median": 120,
                  "ia": ["gitanjali1912tago"]
                }
              ]
            }
        """.trimIndent()
        val parsed = FreeBooksRepository.parseOpenLibraryBooks(json, "India Classics", 1)
        assertEquals(1, parsed.size)
        val book = parsed.first()
        assertEquals("https://archive.org/details/gitanjali1912tago", book.readerUrl)
        assertTrue(book.summary.contains("120 pages"))
        assertTrue(book.isPublicDomainVerified)
    }

    @Test
    fun publicDomainGuard_allowsDBooksHttpsOnly() {
        assertEquals(
            "https://www.dbooks.org/api/recent",
            PublicDomainGuard.sanitizeHttpsUrl("http://www.dbooks.org/api/recent")
        )
        assertEquals(
            "Open eBook · 2024",
            PublicDomainGuard.openEbookBadgeLabel(2024)
        )
    }

    @Test
    fun wordDifficultyAndAnkiTsv_classifyAndExportCleanly() {
        assertEquals(WordDifficultyHelper.Tier.COMMON, WordDifficultyHelper.tierOf("morning"))
        assertEquals(WordDifficultyHelper.Tier.INTERMEDIATE, WordDifficultyHelper.tierOf("curious"))
        assertEquals(WordDifficultyHelper.Tier.ADVANCED, WordDifficultyHelper.tierOf("comprehension"))

        val tsv = WordDifficultyHelper.buildAnkiTsv(
            listOf(
                SavedWord(
                    id = "1",
                    word = "curious",
                    ipa = "/ˈkjʊə.ri.əs/",
                    partOfSpeech = "adjective",
                    definition = "Eager to learn",
                    translation = "जिज्ञासु",
                    targetLanguage = "Hindi",
                    example = "She is curious\tabout science.",
                    sourceTitle = "Gitanjali"
                )
            )
        )
        assertTrue(tsv.startsWith("#separator:tab"))
        assertTrue(tsv.contains("curious [/ˈkjʊə.ri.əs/] (adjective)\t"))
        assertTrue(tsv.contains("Hindi: जिज्ञासु | Eager to learn | Example: She is curious about science."))
        assertTrue(tsv.endsWith("\tspeakx intermediate"))
    }
}
