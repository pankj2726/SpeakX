package com.example

import com.example.auth.isValidEmailFormat
import com.example.auth.validateEmailAuthInput
import com.example.auth.validateOtpCode
import com.example.auth.validatePhoneNumber
import com.example.data.FreshContentEngine
import com.example.data.RealCourseResources
import com.example.data.StoryFeedRepository
import com.example.data.UserGender
import com.example.data.WordLookupHelper
import com.example.data.avatarsForGender
import com.example.data.defaultAvatarForGender
import kotlin.random.Random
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
class FeatureSuiteTest {

    @Test
    fun genderAvatarFilteringShowsMatchingOnly() {
        val female = avatarsForGender(UserGender.FEMALE)
        val male = avatarsForGender(UserGender.MALE)
        val neutral = avatarsForGender(UserGender.NON_BINARY)

        assertTrue(female.isNotEmpty() && female.all { it.gender == UserGender.FEMALE })
        assertTrue(male.isNotEmpty() && male.all { it.gender == UserGender.MALE })
        assertTrue(neutral.isNotEmpty() && neutral.all { it.gender == UserGender.NON_BINARY })
        assertTrue(defaultAvatarForGender(UserGender.FEMALE) in female.map { it.id })
        assertTrue(defaultAvatarForGender(UserGender.MALE) in male.map { it.id })
    }

    @Test
    fun realCourseResourcesCoverAllCefrLevelsWithHttpsUrls() {
        listOf("A1", "A2", "B1", "B2", "C1", "C2").forEach { level ->
            val items = RealCourseResources.forLevel(level)
            assertTrue("Expected resources for $level", items.isNotEmpty())
            assertTrue(items.all { it.url.startsWith("https://") && it.isFree })
        }
    }

    @Test
    fun freshRotationAvoidsRepeatingPreviousTasksAndQuestions() {
        val (firstTasks, seenAfterFirst) = FreshContentEngine.pickFreshTasks(
            seenIds = emptySet(),
            count = 3,
            random = Random(42)
        )
        val (secondTasks, _) = FreshContentEngine.pickFreshTasks(
            seenIds = seenAfterFirst,
            count = 3,
            random = Random(99)
        )
        assertEquals(3, firstTasks.size)
        assertEquals(3, secondTasks.size)
        assertTrue(firstTasks.map { it.id }.intersect(secondTasks.map { it.id }.toSet()).isEmpty())

        val pool = FreshContentEngine.extraQuestionBank.getValue("A1")
        val (q1, seenQ) = FreshContentEngine.pickFreshQuestions(pool, emptySet(), 3, Random(1))
        val (q2, _) = FreshContentEngine.pickFreshQuestions(pool, seenQ, 3, Random(2))
        assertTrue(q1.map { it.id }.intersect(q2.map { it.id }.toSet()).isEmpty())
    }

    @Test
    fun gutendexAndOpenLibraryParsersWorkAndStripHeader() {
        val gutenJson = """
            {"results":[{"id":1342,"title":"Pride and Prejudice","authors":[{"name":"Austen, Jane"}],
            "subjects":["England -- Fiction"],"formats":{"text/plain; charset=utf-8":"http://www.gutenberg.org/files/1342/1342-0.txt"}}]}
        """.trimIndent()
        val parsedG = StoryFeedRepository.parseGutendex(gutenJson, "Classics", 1)
        assertEquals(1, parsedG.size)
        assertEquals("Pride and Prejudice", parsedG.first().title)
        assertTrue(parsedG.first().sourceUrl.startsWith("https://"))

        val olJson = """
            {"works":[{"key":"/works/OL1W","title":"The Time Machine","first_publish_year":1895,
            "authors":[{"name":"H. G. Wells"}],"subject":["science fiction","travel"]}]}
        """.trimIndent()
        val parsedOl = StoryFeedRepository.parseOpenLibrary(olJson, "Adventure", 1)
        assertEquals(1, parsedOl.size)
        assertEquals("The Time Machine", parsedOl.first().title)

        val rawText = """
            Header line
            *** START OF THE PROJECT GUTENBERG EBOOK DEMO ***

            Produced by Volunteers

            It is a truth universally acknowledged, that a single learner in possession of curiosity, must be in want of a good story.

            Every evening she opened her notebook beside the warm window lamp and copied three new words she wished to remember clearly.

            *** END OF THE PROJECT GUTENBERG EBOOK DEMO ***
            Footer text
        """.trimIndent()
        val paras = StoryFeedRepository.extractReadableParagraphs(rawText)
        assertEquals(2, paras.size)
        assertTrue(paras.first().startsWith("It is a truth"))
    }

    @Test
    fun wordLookupCleanAndParsersWork() {
        assertEquals("beautiful", WordLookupHelper.cleanWord("“Beautiful,”"))
        val dictJson = """
            [{"word":"horizon","phonetic":"/həˈraɪzən/","meanings":[{"partOfSpeech":"noun",
            "definitions":[{"definition":"The line where the earth appears to meet the sky.","example":"Ships vanished over the horizon."}]}]}]
        """.trimIndent()
        val dict = WordLookupHelper.parseDictionaryResponse("horizon", dictJson)
        assertNotNull(dict)
        assertEquals("noun", dict?.partOfSpeech)
        assertEquals("/həˈraɪzən/", dict?.ipa)

        val translateJson = """{"responseData":{"translatedText":"क्षितिज"}}"""
        assertEquals("क्षितिज", WordLookupHelper.parseTranslationResponse(translateJson))
    }

    @Test
    fun emailAndPhoneAuthValidationWork() {
        assertTrue(isValidEmailFormat("learner@speakx.in"))
        assertFalse(isValidEmailFormat("invalid-email"))
        assertNull(validateEmailAuthInput("a@b.co", "secret1", isSignUp = true))
        assertNotNull(validateEmailAuthInput("a@b.co", "123", isSignUp = true))

        val (e164, err) = validatePhoneNumber("98765 43210")
        assertNull(err)
        assertEquals("+919876543210", e164)
        assertNull(validateOtpCode("123456"))
        assertNotNull(validateOtpCode("12ab"))
    }
}
