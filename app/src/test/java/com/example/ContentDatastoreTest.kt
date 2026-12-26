package com.example

import com.example.data.ContentDatastore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentDatastoreTest {

    @Test
    fun parsesManifestAndSearchesDictionaryMultilingual() {
        val manifest = ContentDatastore.parseManifest(
            """{"schemaVersion":1,"packVersion":"1.0.0","baseRawUrl":"https://example.com/v1"}"""
        )
        assertEquals("1.0.0", manifest.packVersion)

        val dict = ContentDatastore.parseDictionary(
            """{"version":1,"items":[
              {"id":"d1","english":"receipt","ipa":"/rɪˈsiːt/","partOfSpeech":"noun","meaningEn":"Proof of payment.","hindiMeaning":"रसीद","hinglishExplanation":"Payment parchi","synonyms":["slip"],"antonyms":[],"example":"Keep the receipt.","exampleHi":"रसीद रखें।","level":"A2","tags":["shop"],"artKey":"receipt"},
              {"id":"d2","english":"reliable","ipa":"/rɪˈlaɪ.ə.bəl/","partOfSpeech":"adjective","meaningEn":"Dependable.","hindiMeaning":"भरोसेमंद","hinglishExplanation":"Trustworthy person","synonyms":["steady"],"antonyms":["unreliable"],"example":"She is reliable.","exampleHi":"वह भरोसेमंद है।","level":"B1","tags":["work"],"artKey":"compass"}
            ]}"""
        )
        assertEquals(2, dict.size)
        assertEquals("receipt", ContentDatastore.searchDictionary(dict, "रसीद").single().english)
        assertEquals("reliable", ContentDatastore.searchDictionary(dict, "trustworthy").single().english)
        assertEquals("receipt", ContentDatastore.searchDictionary(dict, "slip").single().english)
        assertTrue(ContentDatastore.searchDictionary(dict, "zzzzzz").isEmpty())
    }

    @Test
    fun parsesChaptersGrammarIdiomsAndPronunciation() {
        val chapters = ContentDatastore.parseChapters(
            """{"chapters":[{"id":"ch-1","order":1,"level":"A1","title":"Sounds","description":"Basics","goalTags":["CONFIDENCE"],"colorToken":"butter","lessons":[{"id":"c1-l1","title":"Intro","minutes":5,"summary":"Hi","topic":"Intro","goalTags":["CONFIDENCE"],"objectives":["o1","o2"],"keyPoints":["k1","k2"],"examples":["e1"],"hindiTip":"tip","speakPrompt":"say hi","itemIds":["d1"],"questionIds":["q1","q2","q3"]}]}]}"""
        )
        assertEquals(1, chapters.size)
        assertEquals("butter", chapters.first().colorToken)
        assertEquals(1, chapters.first().lessons.size)
        assertEquals(listOf("d1"), chapters.first().lessons.first().itemIds)
        assertEquals(listOf("q1", "q2", "q3"), chapters.first().lessons.first().questionIds)

        val questions = ContentDatastore.parseQuestions(
            """{"version":1,"items":[
              {"id":"q1","lessonId":"c1-l1","type":"multiple_choice","prompt":"Pick","options":["A","B","C"],"correctAnswer":"B","explanationEn":"e","explanationHi":"h","difficulty":"A1","reviewStatus":"approved","batchId":"v1"},
              {"id":"q2","lessonId":"c1-l1","type":"reorder_words","prompt":"Order","tokens":["home","going","am","I"],"correctAnswer":"I am going home","explanationEn":"e","explanationHi":"h","difficulty":"A1","reviewStatus":"draft","batchId":"v2"},
              {"id":"q3","lessonId":"c1-l1","type":"match_pairs","prompt":"Match","pairs":[["a","1"],["b","2"],["c","3"]],"explanationEn":"e","explanationHi":"h","difficulty":"A2","reviewStatus":"draft","batchId":"v2"},
              {"id":"q4","lessonId":"c1-l2","type":"listening_tts","prompt":"Listen","spokenText":"Wednesday","options":["Wednesday","Window","Wonder"],"correctAnswer":"Wednesday","explanationEn":"e","explanationHi":"h","difficulty":"A1","reviewStatus":"approved","batchId":"v1"}
            ]}"""
        )
        assertEquals(4, questions.size)
        assertEquals(listOf("home", "going", "am", "I"), questions[1].tokens)
        assertEquals(3, questions[2].pairs.size)
        assertEquals("Wednesday", questions[3].spokenText)

        val pack = com.example.data.ContentPack("2.0.0", chapters, emptyList(), emptyList(), emptyList(), emptyList(), questions)
        assertEquals(listOf("q1", "q2", "q3"), ContentDatastore.questionsForLesson(pack, "c1-l1").map { it.id })

        val pron = ContentDatastore.parsePronunciation(
            """{"items":[{"id":"p1","word":"umbrella","ipa":"/ʌmˈbrel.ə/","focus":"stress","slip":"UM-brella","artKey":"umbrella","category":"Nature","noteEn":"Stress BREL.","noteHi":"ब्रेल पर ज़ोर।","hinglishTip":"um-BREL-uh","example":"Bring an umbrella."}]}"""
        )
        assertEquals("umbrella", pron.single().artKey)
    }

    @Test
    fun comparesPackVersionsToPreventDowngrade() {
        assertTrue(ContentDatastore.compareVersions("2.2.0", "2.0.0") > 0)
        assertTrue(ContentDatastore.compareVersions("2.0.0", "2.2.0") < 0)
        assertTrue(ContentDatastore.compareVersions("2.10.0", "2.2.0") > 0)
        assertEquals(0, ContentDatastore.compareVersions("v2.2.0", "2.2.0"))
    }
}
