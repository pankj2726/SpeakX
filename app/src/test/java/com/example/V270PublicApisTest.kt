package com.example

import com.example.data.PublicApisClient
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
class V270PublicApisTest {

    @Test
    fun ssrfAllowlistBlocksUnapprovedAndInsecureHosts() {
        assertTrue(PublicApisClient.isAllowedUrl("https://api.spaceflightnewsapi.net/v4/articles/"))
        assertTrue(PublicApisClient.isAllowedUrl("https://poetrydb.org/random/3"))
        assertTrue(PublicApisClient.isAllowedUrl("https://opentdb.com/api.php?amount=5"))
        assertTrue(PublicApisClient.isAllowedUrl("https://api.languagetool.org/v2/check"))
        assertTrue(PublicApisClient.isAllowedUrl("https://api.opendictionary.dev/api/v3/entries/en/hello"))
        assertTrue(PublicApisClient.isAllowedUrl("https://positivequotation.com/api/v1/quotes/random"))
        assertTrue(PublicApisClient.isAllowedUrl("https://game.dientuductho.com/api/question"))
        assertFalse(PublicApisClient.isAllowedUrl("http://api.languagetool.org/v2/check"))
        assertFalse(PublicApisClient.isAllowedUrl("http://poetrydb.org/random/3"))
        assertFalse(PublicApisClient.isAllowedUrl("https://evil.example.com/steal"))
        assertFalse(PublicApisClient.isAllowedUrl("http://169.254.169.254/latest/meta-data"))
    }

    @Test
    fun spaceflightAndInshortsParsersExtractRealArticlesAndBlockAds() {
        val sf = """{"results":[{"id":99,"title":"ISRO Readies Next Mission","summary":"Scientists prepared a new weather satellite for launch this week.","url":"https://spaceflightnow.com/isro","image_url":"https://images.example.com/rocket.jpg","news_site":"Spaceflight Now","authors":[{"name":"Rao"}]}]}"""
        val sfPosts = PublicApisClient.parseSpaceflightNews(sf)
        assertEquals(1, sfPosts.size)
        assertEquals("Spaceflight Now", sfPosts.first().platform)
        assertEquals("https://images.example.com/rocket.jpg", sfPosts.first().bannerUrl)

        val ins = """{"category":"science","data":[
          {"author":"Desk","title":"New Battery Breakthrough","content":"Researchers built a fast-charging battery using safe salt electrolytes that lasts longer.","imageUrl":"https://static.inshorts.com/pic.jpg","readMoreUrl":"https://inshorts.com/a","date":"26 Dec"},
          {"author":"Ad","title":"PW Earners Discount 50% OFF","content":"Enroll now for cheap coaching courses today only.","imageUrl":"","readMoreUrl":"https://pw.live/earners","date":"26 Dec"}
        ]}"""
        val insPosts = PublicApisClient.parseInshorts(ins, "science")
        assertEquals(1, insPosts.size)
        assertEquals("Inshorts · 60-Word", insPosts.first().platform)
    }

    @Test
    fun poetryDbOpenTdbWiktionaryAndDatamuseParsersWorkCleanly() {
        val poem = """[{"title":"Daffodils","author":"William Wordsworth","lines":["I wandered lonely as a cloud","That floats on high o'er vales and hills","","When all at once I saw a crowd","A host, of golden daffodils."]}]"""
        val stories = PublicApisClient.parsePoetryDb(poem)
        assertEquals(1, stories.size)
        assertEquals("PoetryDB", stories.first().source)
        assertEquals(2, stories.first().paragraphs.size)

        val tdb = """{"response_code":0,"results":[{"question":"Which word means &quot;brief&quot;?","correct_answer":"Concise","incorrect_answers":["Lengthy","Noisy","Cloudy"]}]}"""
        val trivia = PublicApisClient.parseOpenTdb(tdb)
        assertEquals(1, trivia.size)
        assertTrue(trivia.first().prompt.contains("\"brief\""))
        assertEquals("Concise", trivia.first().options[trivia.first().answer])

        val wiki = """{"en":[{"partOfSpeech":"noun","definitions":[{"definition":"<a href=\"/wiki/clear\">Clearness</a> or lucidity of expression."}]}]}"""
        val def = PublicApisClient.parseWiktionaryRest("clarity", wiki)
        assertNotNull(def)
        assertEquals("noun", def!!.partOfSpeech)
        assertEquals("Clearness or lucidity of expression.", def.definition)

        val dm = """[{"word":"clear"},{"word":"lucid"},{"word":"x"}]"""
        assertEquals(listOf("clear", "lucid"), PublicApisClient.parseDatamuseWordList(dm))
    }

    @Test
    fun v320PublicApiAndEphemeralLiveTokenParsersWorkCleanly() {
        val lt = """{"matches":[{"message":"Verb agreement error","offset":4,"length":2,"replacements":[{"value":"goes"},{"value":"went"}]}]}"""
        val issues = PublicApisClient.parseLanguageTool(lt)
        assertEquals(1, issues.size)
        assertEquals(listOf("goes", "went"), issues.first().replacements)

        val od = """{"entries":[{"word":"serendipity","partOfSpeech":"noun","etymology":"Coined from Serendip.","senses":[{"definition":"Happy chance discovery."}]}]}"""
        val ety = PublicApisClient.parseOpenDictionaryV3("serendipity", od)
        assertNotNull(ety)
        assertEquals("Coined from Serendip.", ety!!.etymology)

        val fd = """[{"phonetics":[{"audio":""},{"audio":"https://api.dictionaryapi.dev/media/pronunciations/en/hello-au.mp3"}]}]"""
        assertEquals("https://api.dictionaryapi.dev/media/pronunciations/en/hello-au.mp3", PublicApisClient.parseFreeDictionaryAudio(fd))

        val pq = """{"data":{"quote":"Better late than never.","attribution":"English Proverb","source":{"title":"English Proverbs"}}}"""
        assertEquals("Better late than never.", PublicApisClient.parsePositiveQuotation(pq)?.text)

        val dq = """{"question":"What motivates you?","category":"career","level_name":"Deep"}"""
        assertEquals("Career", PublicApisClient.parseDeeperQuestion(dq)?.category)

        val wsh = """{"results":[{"word":"quiz","valid":true,"score":22}]}"""
        assertEquals(22, PublicApisClient.parseWordSoHard("quiz", wsh)?.score)

        assertEquals("clarity", PublicApisClient.parseRandomLexicon("""{"ok":true,"word":"clarity"}"""))
        assertEquals("Sagius", PublicApisClient.parseSagiusQotd("""{"quote":{"text":"Speak clearly.","author":"Seneca"}}""")?.source)
        assertEquals("ZenQuotes", PublicApisClient.parseZenQuote("""[{"q":"Keep learning.","a":"Rumi"}]""")?.source)

        // Ephemeral Gemini Live API WebSocket token parser validation (strict host + voice + prefix)
        val validTok = """{"token":"auth_tokens/abc123","wsUrl":"wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContentConstrained?access_token=auth_tokens%2Fabc123","model":"models/gemini-live-1","voiceName":"Zephyr","expireTime":"2026-12-27T12:00:00Z","transport":"appwrite_gemini_live_ephemeral_ws"}"""
        val parsed = com.example.voice.GeminiLiveTokenClient.parseTokenResponse(validTok)
        assertNotNull(parsed)
        assertEquals("Zephyr", parsed!!.voiceName)

        // Reject spoofed host, non-auth_tokens prefix, and unknown voices
        assertEquals(null, com.example.voice.GeminiLiveTokenClient.parseTokenResponse(validTok.replace("generativelanguage.googleapis.com", "evil.example.com")))
        assertEquals(null, com.example.voice.GeminiLiveTokenClient.parseTokenResponse(validTok.replace("auth_tokens/abc123", "raw_api_key")))
        assertEquals(null, com.example.voice.GeminiLiveTokenClient.parseTokenResponse(validTok.replace("Zephyr", "BadVoice")))
    }
}
