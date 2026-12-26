package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeamlessLibraryTest {

    @Test
    fun stableIdFormatIsDeterministic() {
        val a = SeamlessLibraryRepository.stableId(LibraryCategory.UNIQUE_TERMS, "Petrichor")
        val b = SeamlessLibraryRepository.stableId(LibraryCategory.UNIQUE_TERMS, "petrichor")
        assertEquals(a, b)
        assertTrue(a.startsWith("unq:petrichor:"))
        assertEquals(3, a.split(":").size)
        assertEquals(8, a.split(":")[2].length)
    }

    @Test
    fun safetyFilterBlocksProfanityAndAllowsBenignWords() {
        assertTrue(SeamlessLibraryRepository.isSafe("serendipity"))
        assertTrue(SeamlessLibraryRepository.isSafe("assessment"))
        assertTrue(SeamlessLibraryRepository.isSafe("class"))
        assertFalse(SeamlessLibraryRepository.isSafe("what the fuck"))
        assertFalse(SeamlessLibraryRepository.isSafe("bull shit"))
    }

    @Test
    fun ageTiersRestrictUnsetAndUnder13ToAllAges() {
        assertEquals(setOf("all_ages"), SeamlessLibraryRepository.allowedSafetyTiers(0))
        assertEquals(setOf("all_ages"), SeamlessLibraryRepository.allowedSafetyTiers(12))
        assertEquals(setOf("all_ages", "teen_13_plus"), SeamlessLibraryRepository.allowedSafetyTiers(13))
        assertEquals(setOf("all_ages", "teen_13_plus"), SeamlessLibraryRepository.allowedSafetyTiers(22))
    }

    @Test
    fun parseShardJsonLoadsCategoriesAndAttributions() {
        val raw = """
            {"items":[{"id":"slg:no-cap:7d12e8a1","term":"no cap","cefr":"B1","register":"slang","meaningEn":"For real","hindiMeaning":"सच में","review_status":"approved","safety_tier":"all_ages"}]}
        """.trimIndent()
        val parsed = SeamlessLibraryRepository.parseShardJson(raw, LibraryCategory.SLANGS)
        assertEquals(1, parsed.size)
        assertEquals("no cap", parsed[0].term)
        assertEquals(LibraryCategory.SLANGS, parsed[0].category)
        assertTrue(parsed[0].attributions.isNotEmpty())
    }
}
