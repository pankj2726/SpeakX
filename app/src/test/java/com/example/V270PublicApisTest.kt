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
}
