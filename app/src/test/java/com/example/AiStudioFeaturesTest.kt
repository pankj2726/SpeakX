package com.example

import com.example.data.DocumentTextExtractor
import com.example.data.SemanticSearchItem
import com.example.data.SpeakXTutorService
import com.example.data.TutorResult
import com.example.data.TutorSuggestedActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AiStudioFeaturesTest {

    @Test
    fun parseTutorReply_extractsAndStripsSuggestedActivity() {
        val raw = "Good effort! Try one short check now.\n[SUGGEST_ACTIVITY:quiz]"
        val parsed = SpeakXTutorService.parseTutorReply(raw, "gemini-helium")
        assertEquals("Good effort! Try one short check now.", parsed.text)
        assertEquals(TutorSuggestedActivity.QUIZ, parsed.suggestedActivity)
        assertEquals("gemini-helium", parsed.modelUsed)

        val plain = SpeakXTutorService.parseTutorReply("Tell me about your morning routine.")
        assertEquals("Tell me about your morning routine.", plain.text)
        assertNull(plain.suggestedActivity)
    }

    @Test
    fun parseDocumentAnalysisJson_parsesSummaryPointsAndAnswer() {
        val json = """
            {
              "summary": "A short workplace policy.",
              "keyPoints": ["Submit timesheets by Friday", "Ask HR for leave"],
              "answer": "Timesheets are due every Friday."
            }
        """.trimIndent()
        val res = SpeakXTutorService.parseDocumentAnalysisJson(json, "policy.pdf", "gemini-helium")
        assertTrue(res is TutorResult.Success)
        val doc = (res as TutorResult.Success).value
        assertEquals("policy.pdf", doc.fileName)
        assertEquals(2, doc.keyPoints.size)
        assertEquals("Timesheets are due every Friday.", doc.answer)
    }

    @Test
    fun parseDecisionJson_validatesScoreRange() {
        val okJson = """
            {
              "verdict": "Ready to send",
              "score": 88,
              "category": "Tone",
              "rationale": "Polite, clear, and concise.",
              "nextSteps": ["Add a closing line"]
            }
        """.trimIndent()
        val ok = SpeakXTutorService.parseDecisionJson(okJson)
        assertTrue(ok is TutorResult.Success)
        assertEquals(88, (ok as TutorResult.Success).value.score)

        val badJson = """{"verdict":"x","score":150,"category":"Tone","rationale":"oops"}"""
        assertTrue(SpeakXTutorService.parseDecisionJson(badJson) is TutorResult.Failure)
    }

    @Test
    fun parseSemanticSearchJson_filtersUnknownAndSortsDescending() {
        val candidates = listOf(
            SemanticSearchItem("1", "could you", "Polite request", "Saved word"),
            SemanticSearchItem("2", "because", "Giving a reason", "Grammar")
        )
        val json = """
            [
              {"id":"2","relevanceScore":60,"reason":"Explains reasons"},
              {"id":"missing","relevanceScore":99,"reason":"Should be dropped"},
              {"id":"1","relevanceScore":92,"reason":"Polite phrasing"}
            ]
        """.trimIndent()
        val res = SpeakXTutorService.parseSemanticSearchJson(json, candidates)
        assertTrue(res is TutorResult.Success)
        val list = (res as TutorResult.Success).value
        assertEquals(2, list.size)
        assertEquals("1", list[0].item.id)
        assertEquals(92, list[0].relevanceScore)
    }

    @Test
    fun documentTextExtractor_classifiesSupportedFormats() {
        assertEquals(DocumentTextExtractor.DocKind.PDF, DocumentTextExtractor.classify("notes.pdf", ""))
        assertEquals(DocumentTextExtractor.DocKind.OFFICE_TEXT, DocumentTextExtractor.classify("deck.pptx", ""))
        assertEquals(DocumentTextExtractor.DocKind.OFFICE_TEXT, DocumentTextExtractor.classify("sheet.xlsx", ""))
        assertEquals(DocumentTextExtractor.DocKind.OFFICE_TEXT, DocumentTextExtractor.classify("doc.docx", ""))
        assertEquals(DocumentTextExtractor.DocKind.PLAIN_TEXT, DocumentTextExtractor.classify("readme.txt", "text/plain"))
        assertEquals(DocumentTextExtractor.DocKind.UNSUPPORTED, DocumentTextExtractor.classify("app.exe", "application/octet-stream"))
    }
}
