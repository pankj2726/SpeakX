package com.example

import com.example.data.FreeBooksRepository
import com.example.data.PublicDomainGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FreeBooksTest {

    @Test
    fun publicDomainGuardEnforcesUsAndIndiaThresholds() {
        assertTrue(PublicDomainGuard.isVerifiedPublicDomain(publishYear = 1912, authorDeathYear = 1941))
        assertTrue(PublicDomainGuard.isVerifiedPublicDomain(publishYear = 1813, authorDeathYear = 1817))
        // India Copyright Act (life + 60): author died 1970 -> NOT PD in India even if published 1928!
        assertFalse(PublicDomainGuard.isVerifiedPublicDomain(publishYear = 1928, authorDeathYear = 1970))
        // Published after 1930 with no death year -> NOT PD
        assertFalse(PublicDomainGuard.isVerifiedPublicDomain(publishYear = 1955, authorDeathYear = 0))

        assertTrue(PublicDomainGuard.isGoogleBookAllowed(publicDomain = true, viewability = "ALL_PAGES", publishYear = 1892))
        assertFalse(PublicDomainGuard.isGoogleBookAllowed(publicDomain = true, viewability = "PARTIAL", publishYear = 1892))
        assertFalse(PublicDomainGuard.isGoogleBookAllowed(publicDomain = false, viewability = "ALL_PAGES", publishYear = 1892))
        assertFalse(PublicDomainGuard.isGoogleBookAllowed(publicDomain = true, viewability = "ALL_PAGES", publishYear = 2010))
    }

    @Test
    fun urlSanitizerUpgradesHttpAndBlocksUnknownHosts() {
        assertEquals(
            "https://books.google.com/books?id=123",
            PublicDomainGuard.sanitizeHttpsUrl("http://books.google.com/books?id=123")
        )
        assertEquals("", PublicDomainGuard.sanitizeHttpsUrl("https://evil.example.com/book.txt"))
        assertEquals("", PublicDomainGuard.sanitizeHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun starterClassicsPassPublicDomainChecks() {
        val starters = FreeBooksRepository.verifiedPublicDomainStarters
        assertTrue(starters.size >= 6)
        assertTrue(starters.all { it.isPublicDomainVerified })
        assertTrue(starters.all { PublicDomainGuard.isVerifiedPublicDomain(it.publishYear, it.authorDeathYear) })
        assertTrue(starters.all { it.coverUrl.startsWith("https://") })
        assertTrue(starters.all { it.paragraphs.size >= 4 })
    }

    @Test
    fun parsesAllFiveFreeBookProvidersSafely() {
        val gBooks = FreeBooksRepository.parseGoogleBooks(
            """{"items":[
              {"id":"ok1","volumeInfo":{"title":"Old Tale","authors":["A. Writer"],"publishedDate":"1899","imageLinks":{"thumbnail":"http://books.google.com/t.jpg"}},"accessInfo":{"publicDomain":true,"viewability":"ALL_PAGES","webReaderLink":"https://books.google.com/r"}},
              {"id":"bad1","volumeInfo":{"title":"Modern Book","authors":["B. Writer"],"publishedDate":"2020"},"accessInfo":{"publicDomain":false,"viewability":"PARTIAL"}}
            ]}""",
            "Novels"
        )
        assertEquals(1, gBooks.size)
        assertEquals("Google Books", gBooks.single().source)
        assertEquals("https://books.google.com/t.jpg", gBooks.single().coverUrl)

        val guten = FreeBooksRepository.parseGutendexBooks(
            """{"results":[
              {"id":1342,"title":"Pride and Prejudice","copyright":false,"download_count":99000,"authors":[{"name":"Austen, Jane","death_year":1817}],"formats":{"text/plain; charset=utf-8":"https://www.gutenberg.org/cache/epub/1342/pg1342.txt","image/jpeg":"https://www.gutenberg.org/cache/epub/1342/pg1342.cover.medium.jpg"}},
              {"id":9999,"title":"Copyrighted","copyright":true,"authors":[{"name":"Recent","death_year":1999}],"formats":{}}
            ]}""",
            "Novels", 1
        )
        assertEquals(1, guten.size)
        assertEquals("Gutenberg", guten.single().source)
        assertTrue(guten.single().coverUrl.startsWith("https://"))

        val opds = FreeBooksRepository.parseStandardEbooksOpds(
            """<feed><entry><id>https://standardebooks.org/ebooks/jane-austen/emma</id><title>Emma</title><author><name>Jane Austen</name></author><summary>A classic novel.</summary><link rel="http://opds-spec.org/image" href="/images/emma.jpg"/><link type="application/epub+zip" href="/ebooks/emma.epub"/></entry></feed>"""
        )
        assertEquals(1, opds.size)
        assertEquals("Standard Ebooks", opds.single().source)
        assertEquals("https://standardebooks.org/images/emma.jpg", opds.single().coverUrl)

        val ol = FreeBooksRepository.parseOpenLibraryBooks(
            """{"works":[
              {"key":"/works/OL1","title":"Treasure Island","first_publish_year":1883,"cover_id":12345,"authors":[{"name":"R. L. Stevenson"}]},
              {"key":"/works/OL2","title":"Modern Essay","first_publish_year":2005,"authors":[{"name":"New"}]}
            ]}""",
            "Adventure", 1
        )
        assertEquals(1, ol.size)
        assertEquals("https://covers.openlibrary.org/b/id/12345-M.jpg", ol.single().coverUrl)

        val lv = FreeBooksRepository.parseLibriVox(
            """{"books":[{"id":"42","title":"The Jungle Book","totaltime":"04:12:00","url_librivox":"https://librivox.org/the-jungle-book/","description":"<p>Classic tales.</p>","authors":[{"first_name":"Rudyard","last_name":"Kipling","dod":"1936"}]}]}"""
        )
        assertEquals(1, lv.size)
        assertEquals("LibriVox", lv.single().source)
        assertTrue(lv.single().audioUrl.startsWith("https://"))
    }
}
