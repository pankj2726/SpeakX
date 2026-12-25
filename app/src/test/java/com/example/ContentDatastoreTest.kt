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
            """{"chapters":[{"id":"ch-1","order":1,"level":"A1","title":"Sounds","description":"Basics","goalTags":["CONFIDENCE"],"colorToken":"butter","lessons":[{"id":"c1-l1","title":"Intro","minutes":5,"summary":"Hi","topic":"Intro","goalTags":["CONFIDENCE"],"objectives":["o1","o2"],"keyPoints":["k1","k2"],"examples":["e1"],"hindiTip":"tip","speakPrompt":"say hi"}]}]}"""
        )
        assertEquals(1, chapters.size)
        assertEquals("butter", chapters.first().colorToken)
        assertEquals(1, chapters.first().lessons.size)

        val pron = ContentDatastore.parsePronunciation(
            """{"items":[{"id":"p1","word":"umbrella","ipa":"/ʌmˈbrel.ə/","focus":"stress","slip":"UM-brella","artKey":"umbrella","category":"Nature","noteEn":"Stress BREL.","noteHi":"ब्रेल पर ज़ोर।","hinglishTip":"um-BREL-uh","example":"Bring an umbrella."}]}"""
        )
        assertEquals("umbrella", pron.single().artKey)
    }
}
