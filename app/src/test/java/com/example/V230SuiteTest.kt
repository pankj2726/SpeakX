package com.example

import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.BookBlock
import com.example.data.BookOfflineStore
import com.example.data.Goal
import com.example.ui.components.OrbVoicePalettes
import com.example.ui.components.SxIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V230SuiteTest {

    @Test
    fun blogFeedBlocksPwEarnersAndSponsoredAdsWithoutFalsePositives() {
        val blockedSamples = listOf(
            BlogPost("ad-1", "PW Earners Guide: Make Money Fast", "PW", "Google News", "Career", "", "", 2, "https://pw.live/earners"),
            BlogPost("ad-2", "Sponsored: Best Spoken English Course", "Blog", "Google News", "Speaking", "", "", 3, "https://example.com/p?utm_medium=paid"),
            BlogPost("ad-3", "BYJU'S Scholarship Test — Enroll Now", "News", "Google News", "Study", "", "", 2, "https://byjus.com/test"),
            BlogPost("ad-4", "Unacademy Coupon Code 50% OFF Today", "Promo", "Google News", "Career", "", "", 2, "https://example.com/deal"),
            BlogPost("ad-5", "Paid Partnership: Learn Fast with Physics Wallah", "Partner", "Google News", "Study", "", "", 2, "https://example.com/pw")
        )
        for (p in blockedSamples) {
            assertTrue("Expected blocked: ${p.title} (${p.url})", BlogFeedRepository.isBlockedPost(p))
        }

        val legitSamples = listOf(
            BlogPost("ok-1", "How to Speak Clearly in Job Interviews", "BBC Learning English", "Google News", "Career", "", "", 4, "https://www.bbc.co.uk/learningenglish"),
            BlogPost("ok-2", "Active Listening Tips for Everyday Conversations", "UNSW Newsroom", "Google News", "Speaking", "", "", 5, "https://www.unsw.edu.au/news"),
            BlogPost("ok-3", "Why Reading Classic Fiction Expands Vocabulary", "The Guardian", "Google News", "Reading", "", "", 4, "https://www.theguardian.com/books")
        )
        for (p in legitSamples) {
            assertFalse("Unexpectedly blocked: ${p.title}", BlogFeedRepository.isBlockedPost(p))
        }
    }

    @Test
    fun gutenbergHtmlParserExtractsHeadingsParagraphsAndIllustrationsAndPaginates() {
        val sampleHtml = """
            <html><head><style>body{color:red}</style><script>alert(1)</script></head><body>
            *** START OF THE PROJECT GUTENBERG EBOOK SAMPLE ***
            <h2>Chapter I. The Journey Begins</h2>
            <img src="images/plate01.jpg" alt="River at dawn">
            <p>In the quiet hours before sunrise, travelers gathered along the stone steps beside the wide river, carrying linen satchels filled with letters and notebooks.</p>
            <p>An old ferryman listened patiently while each passenger practiced greeting strangers in calm, unhurried English sentences that echoed softly across the water.</p>
            <p>By the time sunlight touched the arches of the bridge, everyone had discovered that clear words require courage far more than perfection.</p>
            <img src="https://evil.example.com/tracker.png" alt="Blocked">
            *** END OF THE PROJECT GUTENBERG EBOOK SAMPLE ***
            </body></html>
        """.trimIndent()
        val blocks = BookOfflineStore.parseGutenbergHtmlBlocks(sampleHtml, "https://www.gutenberg.org/cache/epub/1342/")
        assertTrue(blocks.any { it is BookBlock.Paragraph && it.isHeading && it.text.contains("Chapter I") })
        assertEquals(3, blocks.count { it is BookBlock.Paragraph && !it.isHeading })
        val images = blocks.filterIsInstance<BookBlock.Illustration>()
        assertEquals(1, images.size)
        assertEquals("https://www.gutenberg.org/cache/epub/1342/images/plate01.jpg", images.first().imageUrl)
        assertEquals("River at dawn", images.first().caption)

        val pages = BookOfflineStore.paginateBlocks(blocks, targetWordsPerPage = 45)
        assertTrue("Expected multi-page pagination, got ${pages.size}", pages.size >= 2)
    }

    @Test
    fun calmEditorialVoicePalettesAndOfficialGoogleLogoExist() {
        val labels = listOf("kore", "aoede", "charon", "puck").map { OrbVoicePalettes.forVoice(it).label }
        assertEquals(listOf("Sky", "Sage", "Ink", "Terracotta"), labels)
        assertEquals(24f, SxIcons.GoogleG.defaultWidth.value, 0.01f)
        assertEquals(5, Goal.entries.size)
    }

    @Test
    fun safeBookDirNameSanitizesPathTraversalCharacters() {
        assertEquals("gutenberg_1342", BookOfflineStore.safeBookDirName("gutenberg:1342"))
        assertFalse(BookOfflineStore.safeBookDirName("../../etc/passwd").contains(".."))
    }
}
