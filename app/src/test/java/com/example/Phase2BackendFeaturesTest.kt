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

    @Test
    fun parseStoryQuizAndBilingualStoryAndDailyChallengeValidatePayloads() {
        val quizOk = SpeakXTutorService.parseStoryQuizJson(
            """{"question":"Why did Asha pause?","options":["To think clearly","To leave early","To laugh"],"answerIndex":0,"explanationHi":"सोचकर जवाब देने के लिए।"}"""
        )
        assertTrue(quizOk is TutorResult.Success)
        assertEquals(0, (quizOk as TutorResult.Success).value.answerIndex)
        assertTrue(SpeakXTutorService.parseStoryQuizJson("""{"question":"Q?","options":["A"],"answerIndex":0}""") is TutorResult.Failure)

        val storyOk = SpeakXTutorService.parseBilingualStoryJson(
            """{"title":"Tea at Dawn","category":"Daily Life","lines":[
                {"en":"We shared warm tea.","hi":"हमने गर्म चाय पी।","hinglish":"Humne warm tea pi.","vocabWord":"shared","meaningHi":"साझा किया","pronunciation":"shaird"},
                {"en":"The street was calm.","hi":"गली शांत थी।","hinglish":"Street calm thi.","vocabWord":"calm","meaningHi":"शांत","pronunciation":"kahm"},
                {"en":"Birds sang softly.","hi":"पक्षी धीरे से गा रहे थे।","hinglish":"Birds softly ga rahe the.","vocabWord":"softly","meaningHi":"धीरे से","pronunciation":"SAWFT-lee"}
            ],"quizQuestion":"What did they share?","quizOptions":["Warm tea","Cold juice","Bread"],"quizAnswerIndex":0}""",
            topicFallback = "Morning"
        )
        assertTrue(storyOk is TutorResult.Success)
        val story = (storyOk as TutorResult.Success).value
        assertEquals("Gemini AI", story.sourceLabel)
        assertEquals(3, story.lines.size)
        assertEquals(3, story.quizOptions.size)
        assertTrue(story.id.startsWith("ai-"))

        val chOk = SpeakXTutorService.parseDailyChallengeJson(
            """{"questions":[{"prompt":"He ___ to work every day.","options":["walk","walks","walking"],"answer":1,"noteEn":"Use walks with he.","noteHi":"he के साथ walks लगता है।"}]}""",
            level = "A2"
        )
        assertTrue(chOk is TutorResult.Success)
        val chList = (chOk as TutorResult.Success).value
        assertEquals(1, chList.size)
        assertEquals(1, chList.first().answer)
        assertTrue(SpeakXTutorService.parseDailyChallengeJson("""{"questions":[]}""", "A2") is TutorResult.Failure)

        val clipOk = SpeakXTutorService.parseListeningClipJson(
            """{"title":"At the Chai Stall","setting":"Mumbai street cafe","duration":"0:30","transcript":"Hello, could I get two cups of masala chai with less sugar please? Sure, that will be forty rupees.","questions":[{"prompt":"What did the customer order?","options":["Two cups of masala chai","One black coffee","Cold milk"],"answer":0,"explanation":"They asked for two cups of masala chai."}]}""",
            topicFallback = "Chai"
        )
        assertTrue(clipOk is TutorResult.Success)
        val clip = (clipOk as TutorResult.Success).value
        assertEquals("At the Chai Stall", clip.title)
        assertEquals(1, clip.questions.size)
        assertTrue(SpeakXTutorService.parseListeningClipJson("""{"title":"Short","transcript":"Hi","questions":[]}""", "Chai") is TutorResult.Failure)

        val spPrompt = SpeakXTutorService.parseSpeakingPromptJson("""{"prompt":"Describe your favorite morning ritual in thirty seconds."}""")
        assertTrue(spPrompt is TutorResult.Success)
        assertTrue(SpeakXTutorService.parseSpeakingPromptJson("""{"prompt":"No"}""") is TutorResult.Failure)

        val spFb = SpeakXTutorService.parseSpeakingFeedbackJson(
            """{"transcript":"I drink tea every morning.","score":82,"feedbackEn":"Clear sentence!","feedbackHi":"बिल्कुल स्पष्ट वाक्य!","improvedLine":"I usually start my morning with a cup of hot tea."}"""
        )
        assertTrue(spFb is TutorResult.Success)
        assertEquals(82, (spFb as TutorResult.Success).value.score)
        assertTrue(SpeakXTutorService.parseSpeakingFeedbackJson("""{"score":140}""") is TutorResult.Failure)

        val trOk = SpeakXTutorService.parseTranslateExerciseJson(
            """{"hindi":"क्या मैं थोड़ी देर में कॉल कर सकता हूँ?","romanized":"Kya main thodi der mein call kar sakta hoon?","primaryEnglish":"Can I call you back in a bit?","acceptedVariants":["Could I call you later?"],"hinglishNote":"Use 'call you back' for natural English."}"""
        )
        assertTrue(trOk is TutorResult.Success)
        assertEquals(2, (trOk as TutorResult.Success).value.acceptedVariants.size)
        assertTrue(SpeakXTutorService.parseTranslateExerciseJson("""{"hindi":""}""") is TutorResult.Failure)
    }
}
