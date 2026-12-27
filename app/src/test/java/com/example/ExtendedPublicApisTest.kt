package com.example

import com.example.data.ExtendedPublicApis
import com.example.data.FreeBooksRepository
import com.example.data.PublicDomainGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExtendedPublicApisTest {

    @Test
    fun allowlistAcceptsApprovedHttpsHostsAndBlocksInsecureOrUnknown() {
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://en.wikipedia.org/api/rest_v1/feed/onthisday/events/01/15"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://gql.hashnode.com/"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://hacker-news.firebaseio.com/v0/topstories.json"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://archive.org/advancedsearch.php?q=test&output=json"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://en.wikisource.org/w/api.php?action=query"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://en.wikibooks.org/w/api.php?action=query"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://api.tatoeba.org/v1/sentences?from=eng&to=hin"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://uselessfacts.jsph.pl/api/v2/facts/today"))
        assertTrue(ExtendedPublicApis.isAllowedUrl("https://api.adviceslip.com/advice"))

        assertFalse(ExtendedPublicApis.isAllowedUrl("http://en.wikipedia.org/api/rest_v1/feed/onthisday/events/01/15"))
        assertFalse(ExtendedPublicApis.isAllowedUrl("https://api.urbandictionary.com/v0/define?term=x"))
        assertFalse(ExtendedPublicApis.isAllowedUrl("https://evil.example.com/payload"))

        assertTrue(PublicDomainGuard.sanitizeHttpsUrl("https://en.wikisource.org/wiki/Gitanjali").isNotEmpty())
        assertTrue(PublicDomainGuard.sanitizeHttpsUrl("https://en.wikibooks.org/wiki/English_Grammar").isNotEmpty())
    }

    @Test
    fun bookstoreSourcesIncludeNewOpenLibraries() {
        assertTrue(FreeBooksRepository.sources.contains("Internet Archive"))
        assertTrue(FreeBooksRepository.sources.contains("Wikisource"))
        assertTrue(FreeBooksRepository.sources.contains("Wikibooks"))
    }

    @Test
    fun wikimediaOnThisDayAndFeaturedParseCorrectly() {
        val otd = """
            {"events":[{"year":1947,"text":"Historic event described clearly in English for learners.","pages":[{"normalizedtitle":"India Independence","extract":"A landmark moment in world history.","thumbnail":{"source":"https://upload.wikimedia.org/thumb.jpg"},"content_urls":{"mobile":{"page":"https://en.m.wikipedia.org/wiki/India"}}}]}]}
        """.trimIndent()
        val parsedOtd = ExtendedPublicApis.parseWikimediaOnThisDay(otd)
        assertEquals(1, parsedOtd.size)
        assertTrue(parsedOtd.first().title.contains("1947"))
        assertEquals("On This Day", parsedOtd.first().platform)
        assertEquals("https://upload.wikimedia.org/thumb.jpg", parsedOtd.first().bannerUrl)

        val feat = """
            {"tfa":{"normalizedtitle":"Solar Eclipse","extract":"A solar eclipse occurs when the Moon passes between Earth and the Sun, obscuring the view.","thumbnail":{"source":"https://upload.wikimedia.org/eclipse.jpg"},"content_urls":{"mobile":{"page":"https://en.m.wikipedia.org/wiki/Solar_eclipse"}}}}
        """.trimIndent()
        val parsedFeat = ExtendedPublicApis.parseWikimediaFeatured(feat)
        assertNotNull(parsedFeat)
        assertEquals("Solar Eclipse", parsedFeat?.title)
        assertEquals("Featured", parsedFeat?.publishedLabel)
    }

    @Test
    fun hashnodeAndHackerNewsParseAndSkipPromosOrNonStories() {
        val hnJson = """
            {"id":101,"type":"story","by":"alice","score":210,"title":"How to write clearer technical documentation","url":"https://example.org/docs"}
        """.trimIndent()
        val hnPost = ExtendedPublicApis.parseHackerNewsItem(hnJson)
        assertNotNull(hnPost)
        assertEquals("Career", hnPost?.topic)
        assertEquals("B2/C1", hnPost?.publishedLabel)

        val hnJob = """{"id":102,"type":"job","title":"Hiring now","url":"https://example.org/job"}"""
        assertNull(ExtendedPublicApis.parseHackerNewsItem(hnJob))

        val hashnode = """
            {"data":{"feed":{"edges":[{"node":{"id":"abc","title":"Practical Career Writing Tips","brief":"Clear sentences help global engineering teams collaborate faster.","readTimeInMinutes":4,"url":"https://blog.example.com/writing","coverImage":{"url":"https://cdn.example.com/img.png"},"author":{"name":"Priya"}}}]}}}
        """.trimIndent()
        val posts = ExtendedPublicApis.parseHashnodeFeed(hashnode, defaultTopic = "Writing")
        assertEquals(1, posts.size)
        assertEquals("Hashnode", posts.first().platform)
        assertEquals("Priya", posts.first().author)
    }

    @Test
    fun internetArchiveEnforcesPublicDomainGuard() {
        val raw = """
            {"response":{"docs":[
              {"identifier":"gitanjali_1912","title":"Gitanjali","creator":"Rabindranath Tagore","year":1912,"description":"Classic poems."},
              {"identifier":"modern_book_2022","title":"Copyrighted Novel","creator":"Modern Author","year":2022,"description":"Not PD."}
            ]}}
        """.trimIndent()
        val books = ExtendedPublicApis.parseInternetArchive(raw)
        assertEquals(1, books.size)
        assertEquals("Gitanjali", books.first().title)
        assertEquals("Internet Archive", books.first().source)
        assertTrue(books.first().isPublicDomainVerified)
    }

    @Test
    fun wikisourceAndWikibooksParseWithProperLicences() {
        val ws = """{"query":{"search":[{"pageid":11,"title":"Swami Vivekananda Speech","snippet":"<span>Sisters</span> and brothers of America, it fills my heart with joy."}]}}"""
        val wsBooks = ExtendedPublicApis.parseWikisourceSearch(ws)
        assertEquals(1, wsBooks.size)
        assertEquals("Wikisource", wsBooks.first().source)
        assertTrue(wsBooks.first().licenceLabel.contains("PD"))

        val wb = """{"query":{"search":[{"pageid":22,"title":"English Grammar Basics","snippet":"A practical guide to tenses, punctuation, and sentence clarity."}]}}"""
        val wbBooks = ExtendedPublicApis.parseWikibooksSearch(wb)
        assertEquals(1, wbBooks.size)
        assertEquals("Wikibooks", wbBooks.first().source)
        assertEquals("CC BY-SA 4.0", wbBooks.first().licenceLabel)
    }

    @Test
    fun tatoebaDatamuseFactAndAdviceParsersWorkCleanly() {
        val tatoeba = """
            {"data":[{"id":"9","text":"Good morning!","translations":[[{"lang":"hin","text":"सुप्रभात!"}]]}]}
        """.trimIndent()
        val pairs = ExtendedPublicApis.parseTatoebaPairs(tatoeba)
        assertEquals(1, pairs.size)
        assertEquals("Good morning!", pairs.first().english)
        assertEquals("सुप्रभात!", pairs.first().hindi)
        assertTrue(ExtendedPublicApis.offlineTatoebaFallback.isNotEmpty())

        val dm = """[{"word":"course","numSyllables":1,"tags":["ipa_pron:kɔːrs"]}]"""
        val (ipa, syllables) = ExtendedPublicApis.parseDatamuseMeta(dm)
        assertEquals("kɔːrs", ipa)
        assertEquals(1, syllables)

        val fact = ExtendedPublicApis.parseUselessFact("""{"text":"Honey never spoils and stays edible for thousands of years.","source":"djtech.net"}""")
        assertNotNull(fact)
        assertEquals("Daily Fact", fact?.kind)

        val advice = ExtendedPublicApis.parseAdviceSlip("""{"slip":{"id":5,"advice":"Always listen more than you speak."}}""")
        assertNotNull(advice)
        assertEquals("Speaking Advice", advice?.kind)
    }
}
