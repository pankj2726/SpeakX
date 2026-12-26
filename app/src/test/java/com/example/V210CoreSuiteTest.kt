package com.example

import com.example.data.BlogFeedRepository
import com.example.data.BlogPost
import com.example.data.DetectedScript
import com.example.data.WordLookupHelper
import com.example.ui.components.OrbVoicePalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V210CoreSuiteTest {

    @Test
    fun cleanWordPreservesDevanagariAndEnglishContractions() {
        assertEquals("रसीद", WordLookupHelper.cleanWord("“रसीद।”"))
        assertEquals("किताब", WordLookupHelper.cleanWord("किताब!"))
        assertEquals("don't", WordLookupHelper.cleanWord("(Don't!)"))
        assertEquals("horizon", WordLookupHelper.cleanWord("horizon,"))
    }

    @Test
    fun detectScriptSeparatesEnglishHindiAndHinglish() {
        val cases = listOf(
            "Good morning, how are you?" to DetectedScript.ENGLISH,
            "Please share the updated schedule" to DetectedScript.ENGLISH,
            "मुझे अंग्रेजी सीखनी है" to DetectedScript.HINDI,
            "क्या आप मेरी मदद कर सकते हैं?" to DetectedScript.HINDI,
            "रसीद" to DetectedScript.HINDI,
            "mera naam Rahul hai" to DetectedScript.HINGLISH,
            "kya aap kal aa sakte hain" to DetectedScript.HINGLISH,
            "bahut accha kaam kiya" to DetectedScript.HINGLISH,
            "mujhe paani chahiye" to DetectedScript.HINGLISH,
            "aaj bahut thand hai" to DetectedScript.HINGLISH
        )
        for ((text, expected) in cases) {
            assertEquals("Script mismatch for '$text'", expected, WordLookupHelper.detectScript(text))
        }
    }

    @Test
    fun googleGtxAndMyMemoryParsersRejectGarbageAndWarnings() {
        val gtx = """[[["मुझे पानी चाहिए।","I need water.",null,null,10],[" अभी।"," Now.",null,null,10]],null,"en"]"""
        assertEquals("मुझे पानी चाहिए। अभी।", WordLookupHelper.parseGoogleGtxResponse(gtx))

        val goodMm = """{"responseStatus":200,"responseData":{"translatedText":"क्षितिज"}}"""
        assertEquals("क्षितिज", WordLookupHelper.parseTranslationResponse(goodMm))

        val quotaMm = """{"responseStatus":429,"responseData":{"translatedText":"MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS"}}"""
        assertEquals("", WordLookupHelper.parseTranslationResponse(quotaMm))

        val warnMm = """{"responseStatus":200,"responseData":{"translatedText":"MYMEMORY WARNING: LIMIT"}}"""
        assertEquals("", WordLookupHelper.parseTranslationResponse(warnMm))

        assertFalse(WordLookupHelper.isValidTranslation("hello world", "hello world", DetectedScript.ENGLISH, "hi"))
        assertFalse(WordLookupHelper.isValidTranslation("MYMEMORY WARNING", "hello", DetectedScript.ENGLISH, "hi"))
        assertTrue(WordLookupHelper.isValidTranslation("नमस्ते दुनिया", "hello world", DetectedScript.ENGLISH, "hi"))
    }

    @Test
    fun normalizeForComparisonHandlesCurlyQuotesAndDevanagari() {
        assertEquals(
            WordLookupHelper.normalizeForComparison("I’m going home."),
            WordLookupHelper.normalizeForComparison("i'm going home!")
        )
        assertEquals(
            WordLookupHelper.normalizeForComparison("मैं घर जा रहा हूँ।"),
            WordLookupHelper.normalizeForComparison("मैं   घर जा रहा हूँ")
        )
    }

    @Test
    fun blogFeedFlagsDummyGuidesAndAllowsRealNews() {
        val dummy = BlogPost("guide-think-english", "Tip", "SpeakX Editorial", "Notion Guide", "Confidence", "ex", "body", 2)
        val real = BlogPost("gnews-123", "How to communicate clearly", "BBC News", "Google News", "Speaking", "ex", "body", 3, "https://bbc.com/a")
        assertTrue(BlogFeedRepository.isDummyPost(dummy))
        assertFalse(BlogFeedRepository.isDummyPost(real))
    }

    @Test
    fun allFourTutorVoicesHaveDistinctSignaturePalettes() {
        val palettes = listOf("kore", "aoede", "charon", "puck").map { OrbVoicePalettes.forVoice(it) }
        assertEquals(4, palettes.map { it.mid }.distinct().size)
        assertEquals(4, palettes.map { it.bright }.distinct().size)
        assertEquals(4, palettes.map { it.label }.distinct().size)
    }

    @Test
    fun datamuseEndlessParserFiltersUnsafeEntriesAndMapsPos() {
        val raw = """[
          {"word":"clarity","defs":["n\tthe quality of being clear and easy to understand"]},
          {"word":"eloquent","defs":["adj\tfluent or persuasive in speaking or writing"]},
          {"word":"fuck","defs":["v\tunsafe term that must be dropped"]},
          {"word":"a","defs":["n\ttoo short"]}
        ]"""
        val parsed = com.example.data.SeamlessLibraryRepository.parseDatamuseWords(raw)
        assertEquals(2, parsed.size)
        assertEquals("clarity", parsed[0].term)
        assertEquals("noun", parsed[0].pos)
        assertEquals("eloquent", parsed[1].term)
        assertEquals("adjective", parsed[1].pos)
    }
}
