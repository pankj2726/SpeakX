package com.example

import com.example.data.LibraryCategory
import com.example.data.SupabaseClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupabaseClientTest {

    @Test
    fun validatesHttpsConfigAndRejectsSecretKeys() {
        assertTrue(SupabaseClient.isValidConfig("https://example.supabase.co", "sb_publishable_abc123"))
        assertFalse(SupabaseClient.isValidConfig("http://example.supabase.co", "sb_publishable_abc123"))
        assertFalse(SupabaseClient.isValidConfig("https://example.supabase.co", "sb_secret_not_allowed"))
        assertFalse(SupabaseClient.isValidConfig("https://example.supabase.co", "service_role_jwt"))
        assertFalse(SupabaseClient.isValidConfig("", "sb_publishable_abc123"))
        assertFalse(SupabaseClient.isValidConfig("https://user:pass@example.supabase.co", "sb_publishable_abc123"))
    }

    @Test
    fun buildsSameHostEdgeAndRestUrls() {
        val edge = SupabaseClient.edgeUrl("speakx-questionbank", "/health", base = "https://demo.supabase.co/")
        assertEquals("https://demo.supabase.co/functions/v1/speakx-questionbank/health", edge)

        val rest = SupabaseClient.restUrl("library_entries", "is_published=eq.true", base = "https://demo.supabase.co")
        assertEquals("https://demo.supabase.co/rest/v1/library_entries?is_published=eq.true", rest)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTraversalInFunctionName() {
        SupabaseClient.edgeUrl("../admin", base = "https://demo.supabase.co")
    }

    @Test
    fun parsesHealthResponse() {
        val ok = SupabaseClient.parseHealthResponse(
            fallbackService = "speakx-questionbank",
            statusCode = 200,
            rawBody = """{"ok":true,"service":"speakx-questionbank","version":"3.9.6"}""",
            latencyMs = 42L
        )
        assertTrue(ok.reachable)
        assertEquals("speakx-questionbank", ok.service)
        assertEquals("3.9.6", ok.version)
        assertEquals(42L, ok.latencyMs)

        val fail = SupabaseClient.parseHealthResponse("speakx-voice", 503, "", 12L)
        assertFalse(fail.reachable)
        assertEquals("HTTP 503", fail.error)
    }

    @Test
    fun parsesLibraryRowsAndFiltersUnapprovedOrRestrictedEntries() {
        val raw = """
            [
              {
                "stable_id": "wrd:resilient:12345678",
                "category": "words",
                "headword": "resilient",
                "phonetic_ipa": "/rɪˈzɪljənt/",
                "part_of_speech": "adjective",
                "cefr_level": "B2",
                "register": "neutral",
                "short_gloss": "Able to recover quickly from difficulties",
                "hi_translation": "लचीला",
                "safety_tier": "all_ages",
                "review_status": "approved"
              },
              {
                "stable_id": "slg:draft:00000000",
                "category": "slangs",
                "headword": "unreviewed",
                "short_gloss": "Should be dropped",
                "safety_tier": "all_ages",
                "review_status": "draft"
              },
              {
                "stable_id": "slg:teen:11111111",
                "category": "slangs",
                "headword": "lowkey",
                "short_gloss": "Subtly or quietly",
                "safety_tier": "teen_13_plus",
                "review_status": "approved"
              }
            ]
        """.trimIndent()
        val allAges = SupabaseClient.parseLibraryRows(raw, allowedTiers = setOf("all_ages"))
        assertEquals(1, allAges.size)
        assertEquals(LibraryCategory.WORDS, allAges[0].category)
        assertEquals("resilient", allAges[0].term)

        val teen = SupabaseClient.parseLibraryRows(raw, allowedTiers = setOf("all_ages", "teen_13_plus"))
        assertEquals(2, teen.size)
        assertEquals(LibraryCategory.SLANGS, teen[1].category)
    }

    @Test
    fun parsesStudyCurriculumResponse() {
        val raw = """
            {
              "chapters": [
                {"id": "ch-2", "sort_order": 2, "cefr_level": "A2", "title": "Past Tense", "description": "Talk about yesterday", "goal_tags": ["confidence"], "color_token": "mint"},
                {"id": "ch-1", "sort_order": 1, "cefr_level": "A1", "title": "Basics", "description": "Start speaking", "goal_tags": [], "color_token": "butter"}
              ],
              "lessons": [
                {
                  "id": "c1-l1",
                  "chapter_id": "ch-1",
                  "sort_order": 1,
                  "title": "Introductions",
                  "minutes": 5,
                  "summary": "Introduce yourself",
                  "topic": "Greetings",
                  "objectives": ["Say your name"],
                  "key_points": ["Hi, I am..."],
                  "examples": ["Hi, I am Asha."],
                  "hindi_tip": "छोटे वाक्य बोलें",
                  "speak_prompt": "Introduce yourself in 2 sentences."
                }
              ]
            }
        """.trimIndent()
        val chapters = SupabaseClient.parseStudyCurriculumResponse(raw)
        assertEquals(2, chapters.size)
        assertEquals("ch-1", chapters[0].id)
        assertEquals(1, chapters[0].lessons.size)
        assertEquals("Introductions", chapters[0].lessons[0].title)
        assertEquals("ch-2", chapters[1].id)
    }
}
