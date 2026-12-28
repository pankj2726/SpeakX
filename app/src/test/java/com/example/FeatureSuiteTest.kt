package com.example

import com.example.data.BlogFeedRepository
import com.example.data.ChapterCurriculum
import com.example.data.FreshContentEngine
import com.example.data.Goal
import com.example.data.RealCourseResources
import com.example.data.StoryFeedRepository
import com.example.data.UserGender
import com.example.data.VoiceCoaches
import com.example.data.WordLookupHelper
import com.example.data.avatarsForGender
import com.example.data.defaultAvatarForGender
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeatureSuiteTest {

    @Test
    fun avatarCategoriesAndGenderDefaultsWork() {
        val all = avatarsForGender(UserGender.PREFER_NOT_TO_SAY)
        val people = all.filter { !it.isAnimal }
        val animals = all.filter { it.isAnimal }
        assertEquals(64, all.size)
        assertEquals(32, people.size)
        assertEquals(32, animals.size)
        assertTrue(defaultAvatarForGender(UserGender.FEMALE) in all.map { it.id })
        assertTrue(defaultAvatarForGender(UserGender.MALE) in all.map { it.id })
    }

    @Test
    fun voicesShareOneTutorAndInjectNickname() {
        assertEquals(8, VoiceCoaches.all.size)
        assertEquals(
            setOf("Kore", "Aoede", "Charon", "Puck", "Zephyr", "Leda", "Fenrir", "Orus"),
            VoiceCoaches.all.map { it.geminiVoice }.toSet()
        )

        fun promptFor(age: Int) = VoiceCoaches.buildSystemPrompt(
            coach = VoiceCoaches.all.first(),
            nickname = "Adi",
            age = age,
            anchor = com.example.data.AnchorLanguage.HINGLISH,
            goals = setOf(Goal.JOB_CAREER),
            topic = "Morning routine"
        )
        val prompt = promptFor(22)
        assertTrue(prompt.contains("Adi"))
        assertEquals("Exact age should stay out of the tutor prompt", promptFor(36), prompt)
        assertFalse(prompt.contains("22"))
        assertTrue(prompt.contains("Job & Career"))
    }

    @Test
    fun chapterLockingAndGoalOrderingWork() {
        val chapters = ChapterCurriculum.chaptersForGoals(setOf(Goal.JOB_CAREER))
        assertEquals("Workplace & Career", chapters.first().title)
        val flat = ChapterCurriculum.flatLessons(chapters)
        assertTrue(ChapterCurriculum.isLessonUnlocked(flat[0].id, chapters, emptySet()))
        assertFalse(ChapterCurriculum.isLessonUnlocked(flat[1].id, chapters, emptySet()))
        assertTrue(ChapterCurriculum.isLessonUnlocked(flat[1].id, chapters, setOf(flat[0].id)))

        val fill = ChapterCurriculum.generateFillTest(flat[0], setOf(Goal.JOB_CAREER), emptySet(), emptyMap(), 3, Random(7))
        assertEquals(3, fill.size)
        assertTrue(fill.all { it.choices.contains(it.answer) })
    }

    @Test
    fun blogFeedRanksByInterestsAndParsesDevTo() {
        val devJson = """
            [{"id":101,"title":"Clear Speaking Tips","description":"Speak calmly.","reading_time_minutes":4,"url":"https://dev.to/a/b","user":{"name":"Asha"}}]
        """.trimIndent()
        val parsed = BlogFeedRepository.parseDevToArticles(devJson, "Speaking")
        assertEquals(1, parsed.size)
        assertEquals("DEV Community", parsed.first().platform)

        val ranked = BlogFeedRepository.rankPosts(
            BlogFeedRepository.curatedGuides,
            emptySet(),
            mapOf("Writing" to 10)
        )
        assertEquals("Writing", ranked.first().topic)

        val gnewsXml = """
            <rss><channel><item>
              <title>Five simple ways to speak English clearly - BBC News</title>
              <link>https://news.google.com/articles/abc</link>
              <source>BBC News</source>
              <description>Helpful tips for confident everyday conversation.</description>
            </item></channel></rss>
        """.trimIndent()
        val gnews = BlogFeedRepository.parseGoogleNewsRss(gnewsXml, "Google News")
        assertEquals(1, gnews.size)
        assertEquals("Five simple ways to speak English clearly", gnews.first().title)
        assertEquals("BBC News", gnews.first().author)
        assertTrue(gnews.first().bannerUrl.startsWith("https://"))

        val wikiJson = """
            {"pageid":99,"title":"Oratory","extract":"Oratory is the art of formal public speaking delivered with clarity, conviction, and rhythmic cadence across history.",
             "thumbnail":{"source":"https://upload.wikimedia.org/demo.jpg"}}
        """.trimIndent()
        val wiki = BlogFeedRepository.parseWikipediaSummary(wikiJson)
        assertNotNull(wiki)
        assertEquals("https://upload.wikimedia.org/demo.jpg", wiki?.bannerUrl)
    }

    @Test
    fun realCourseResourcesAndRotationAndParsersWork() {
        assertTrue(RealCourseResources.forLevel("A1").all { it.url.startsWith("https://") })
        val (t1, seen) = FreshContentEngine.pickFreshTasks(seenIds = emptySet(), count = 3, random = Random(1))
        val (t2, _) = FreshContentEngine.pickFreshTasks(seenIds = seen, count = 3, random = Random(2))
        assertTrue(t1.map { it.id }.intersect(t2.map { it.id }.toSet()).isEmpty())

        val dictJson = """
            [{"word":"horizon","phonetic":"/həˈraɪzən/","meanings":[{"partOfSpeech":"noun",
            "definitions":[{"definition":"Line where sky meets earth.","example":"Far horizon."}]}]}]
        """.trimIndent()
        assertNotNull(WordLookupHelper.parseDictionaryResponse("horizon", dictJson))
        assertEquals("क्षितिज", WordLookupHelper.parseTranslationResponse("""{"responseData":{"translatedText":"क्षितिज"}}"""))
        assertEquals(1, StoryFeedRepository.parseOpenLibrary("""{"works":[{"key":"/w/1","title":"Demo"}]}""", "Classics", 1).size)
    }
}
