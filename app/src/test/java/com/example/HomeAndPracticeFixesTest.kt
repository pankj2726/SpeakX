package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArticleBlock
import com.example.data.ArticleContent
import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.DailyWarmupStore
import com.example.data.JournalStories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeAndPracticeFixesTest {

    @Test
    fun blogFeedDeduplicatesByIdUrlAndNormalizedTitle() {
        val a = BlogPost("1", "How to Speak Clearly - Example News", "Pub", "Pub", "Speaking", "ex", "body", 3, url = "https://www.example.com/article/1/?utm_source=rss")
        val b = BlogPost("2", "Copy headline", "Pub", "Pub", "Speaking", "ex", "body", 3, url = "https://example.com/article/1")
        val c = BlogPost("3", "How to speak clearly! - Other", "Other", "Other", "Speaking", "ex", "body", 3, url = "https://other.org/x")
        val d = BlogPost("4", "Fresh unrelated engineering article today", "DEV", "DEV", "Career", "ex", "body", 3, url = "https://dev.to/fresh")
        val deduped = BlogFeedRepository.deduplicatePosts(listOf(a, b, c, d))
        assertEquals(listOf("1", "4"), deduped.map { it.id })
    }

    @Test
    fun articleMediaExtractionResolvesRelativeSrcsetPictureAndOgImage() {
        val html = """
            <html>
              <head>
                <meta content="/assets/hero-og.jpg" property="og:image" />
              </head>
              <body>
                <article>
                  <p>This is the opening paragraph of a real technology news article with enough text.</p>
                  <picture>
                    <source srcset="/img/chart-400.webp 400w, /img/chart-1200.webp 1200w" />
                    <img data-original="/img/chart-fallback.jpg" alt="Latency chart" />
                  </picture>
                  <p>Here is the second paragraph explaining how the pipeline recovered quickly.</p>
                  <img data-src="//cdn.example.com/photo-inline.png" alt="Team standup" />
                  <img src="https://tracker.example.com/pixel/1x1.gif" alt="" />
                  <p>The final paragraph concludes with practical lessons for developers and learners.</p>
                </article>
              </body>
            </html>
        """.trimIndent()

        val og = BlogFeedRepository.extractOgImage(html, "https://news.example.com/posts/release")
        assertEquals("https://news.example.com/assets/hero-og.jpg", og)

        val blocks = BlogFeedRepository.extractBlocksFromHtml(html, "https://news.example.com/posts/release")
        val images = blocks.filter { it.imageUrl.isNotBlank() }
        assertEquals(2, images.size)
        assertEquals("https://news.example.com/img/chart-1200.webp", images[0].imageUrl)
        assertEquals("https://cdn.example.com/photo-inline.png", images[1].imageUrl)
        assertFalse(images.any { it.imageUrl.contains("1x1") })

        val post = BlogPost("p1", "Release Notes", "News", "News", "Tech", "ex", "body", 3, url = "https://news.example.com/posts/release")
        val story = JournalStories.fromBlogPost(post, ArticleContent(heroImageUrl = og, blocks = blocks))
        assertEquals(og, story.imageUrl)
        assertTrue(story.lines.any { it.inlineImageUrl == "https://news.example.com/img/chart-1200.webp" })
        assertTrue(story.lines.any { it.inlineImageUrl == "https://cdn.example.com/photo-inline.png" })
    }

    @Test
    fun builtInStoriesAreRichNarrativesAndRotateFreshly() {
        assertTrue(JournalStories.all.size >= 8)
        JournalStories.all.forEach { story ->
            assertTrue("Story ${story.id} too short (${story.lines.size})", story.lines.size >= 8)
            assertTrue("Story ${story.id} missing Hindi", story.lines.all { it.hi.isNotBlank() })
            assertTrue("Story ${story.id} missing quiz", story.quizOptions.size >= 2)
        }
        assertTrue(JournalStories.all.any { it.id == "story-first-interview" })
        assertTrue(JournalStories.all.any { it.id == "story-devops-incident" })

        val seen = setOf("story-first-interview", "story-devops-incident")
        val rotated = JournalStories.rotateStories(JournalStories.all, seen)
        assertFalse(rotated.first().id in seen)
    }

    @Test
    fun wordOfTheDayAndQuotePersistPerCalendarDate() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val w1 = DailyWarmupStore.getOrCreateDailyWord(app, "2026-12-31")
        val w2 = DailyWarmupStore.getOrCreateDailyWord(app, "2026-12-31")
        assertEquals(w1, w2)
        assertTrue(w1.ipa.isNotBlank())
        assertTrue(w1.partOfSpeech.isNotBlank())
        assertTrue(w1.meaningEn.isNotBlank())
        assertTrue(w1.meaningHi.isNotBlank())
        assertTrue(w1.definition.isNotBlank())
        assertTrue(w1.synonyms.isNotEmpty())
        assertTrue(w1.antonyms.isNotEmpty())
        assertTrue(w1.examples.size >= 3 && w1.examples.all { it.en.isNotBlank() && it.hi.isNotBlank() })

        val wNextDay = DailyWarmupStore.getOrCreateDailyWord(app, "2027-01-01")
        assertNotEquals(w1.word, wNextDay.word)

        val q1 = DailyWarmupStore.getOrCreateDailyQuote(app, "2026-12-31")
        val q2 = DailyWarmupStore.getOrCreateDailyQuote(app, "2026-12-31")
        assertEquals(q1, q2)
        assertTrue(q1.author.isNotBlank())
        assertTrue(q1.translationHi.isNotBlank())
        assertTrue(q1.meaningEn.isNotBlank())

        val qNextDay = DailyWarmupStore.getOrCreateDailyQuote(app, "2027-01-01")
        assertNotEquals(q1.text, qNextDay.text)
    }
}
