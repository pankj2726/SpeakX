package com.example

import com.example.data.DetectedScript
import com.example.data.SpeakXTutorService
import com.example.data.TutorError
import com.example.data.TutorResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class Phase2BackendFeaturesTest {

    @Test
    fun parsePronunciationJsonHandlesValidAndInvalidPayloads() {
        val ok = SpeakXTutorService.parsePronunciationJson(
            raw = """{"matchPercent":86,"heardAs":"receipt","noteEn":"Keep the p silent.","noteHi":"यहाँ 'p' को silent रखें।"}""",
            word = "receipt"
        )
        assertTrue(ok is TutorResult.Success)
        val value = (ok as TutorResult.Success).value
        assertEquals(86, value.matchPercent)
        assertEquals("receipt", value.heardAs)
        assertEquals("gemini", value.source)

        val bad = SpeakXTutorService.parsePronunciationJson("""{"matchPercent":150}""", "receipt")
        assertTrue(bad is TutorResult.Failure)
        assertEquals(TutorError.ModelError, (bad as TutorResult.Failure).error)
    }

    @Test
    fun parseRoleplayJsonHandlesValidAndInvalidPayloads() {
        val ok = SpeakXTutorService.parseRoleplayJson(
            raw = """{"clarity":82,"tone":90,"summary":"Clear, polite answers.","tips":["Add an example","Use past tense"]}"""
        )
        assertTrue(ok is TutorResult.Success)
        val value = (ok as TutorResult.Success).value
        assertEquals(82, value.clarity)
        assertEquals(90, value.tone)
        assertEquals(2, value.tips.size)
        assertEquals("gemini", value.source)

        val bad = SpeakXTutorService.parseRoleplayJson("""{"clarity":80,"tone":70,"summary":""}""")
        assertTrue(bad is TutorResult.Failure)
    }

    @Test
    fun parseLookupJsonHandlesValidAndInvalidPayloads() {
        val ok = SpeakXTutorService.parseLookupJson(
            raw = """{"translation":"रसीद","ipa":"/rɪˈsiːt/","partOfSpeech":"noun","definition":"Written proof of payment","example":"Please keep the receipt.","literalNote":"The p is silent."}""",
            query = "receipt",
            targetLabel = "Hindi",
            detectedScript = DetectedScript.ENGLISH
        )
        assertTrue(ok is TutorResult.Success)
        val value = (ok as TutorResult.Success).value
        assertEquals("रसीद", value.translation)
        assertEquals("SpeakX AI Backend", value.sourceLabel)
        assertEquals("Hindi", value.targetLanguage)

        val bad = SpeakXTutorService.parseLookupJson("""{"translation":"","definition":""}""", "x", "Hindi", DetectedScript.ENGLISH)
        assertTrue(bad is TutorResult.Failure)
    }
}
