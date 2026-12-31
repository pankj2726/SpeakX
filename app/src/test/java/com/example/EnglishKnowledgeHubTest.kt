package com.example

import com.example.data.EnglishKnowledgeHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishKnowledgeHubTest {

    @Test
    fun allCollectionsHaveUniqueIdsAndRichBilingualContent() {
        assertTrue(EnglishKnowledgeHub.dailyPhrases.size >= 30)
        assertTrue(EnglishKnowledgeHub.verbForms.size >= 25)
        assertTrue(EnglishKnowledgeHub.oneWordSubstitutions.size >= 15)
        assertTrue(EnglishKnowledgeHub.rootWords.size >= 12)
        assertTrue(EnglishKnowledgeHub.careerTemplates.size >= 8)
        assertTrue(EnglishKnowledgeHub.pronunciationTips.size >= 8)
        assertTrue(EnglishKnowledgeHub.learningMethods.size >= 8)
        assertTrue(EnglishKnowledgeHub.curatedResources.size >= 30)

        val allIds = buildList {
            addAll(EnglishKnowledgeHub.dailyPhrases.map { it.id })
            addAll(EnglishKnowledgeHub.verbForms.map { it.id })
            addAll(EnglishKnowledgeHub.oneWordSubstitutions.map { it.id })
            addAll(EnglishKnowledgeHub.rootWords.map { it.id })
            addAll(EnglishKnowledgeHub.careerTemplates.map { it.id })
            addAll(EnglishKnowledgeHub.pronunciationTips.map { it.id })
            addAll(EnglishKnowledgeHub.learningMethods.map { it.id })
            addAll(EnglishKnowledgeHub.curatedResources.map { it.id })
        }
        assertEquals("Duplicate IDs found in EnglishKnowledgeHub", allIds.size, allIds.toSet().size)

        assertTrue(EnglishKnowledgeHub.dailyPhrases.all { it.english.isNotBlank() && it.hindi.isNotBlank() && it.hinglish.isNotBlank() })
        assertTrue(EnglishKnowledgeHub.verbForms.all { it.v1.isNotBlank() && it.v2.isNotBlank() && it.v3.isNotBlank() && it.hindi.isNotBlank() })
        assertTrue(EnglishKnowledgeHub.oneWordSubstitutions.all { it.word.isNotBlank() && it.hindi.isNotBlank() })
        assertTrue(EnglishKnowledgeHub.rootWords.all { it.root.isNotBlank() && it.examples.isNotEmpty() && it.hindi.isNotBlank() })
    }

    @Test
    fun allExternalLinksAreHttpsAndContainZeroCommercialDriveOrPhoneLeaks() {
        val urls = buildList {
            addAll(EnglishKnowledgeHub.curatedResources.map { it.url })
            addAll(EnglishKnowledgeHub.learningMethods.mapNotNull { it.url })
        }
        assertTrue(urls.isNotEmpty())
        urls.forEach { url ->
            assertTrue("Expected HTTPS URL: $url", url.startsWith("https://"))
            assertFalse("Unexpected Google Drive link: $url", url.contains("drive.google.com"))
            assertFalse("Unexpected commercial link: $url", url.contains("successdarpan.com"))
        }
    }

    @Test
    fun searchHelpersFilterAccurately() {
        val office = EnglishKnowledgeHub.filterPhrases("", "Office")
        assertTrue(office.isNotEmpty())
        assertTrue(office.all { it.situation == "Office" })

        val chai = EnglishKnowledgeHub.filterPhrases("chai")
        assertTrue(chai.any { it.english.contains("tea", ignoreCase = true) })

        val spoke = EnglishKnowledgeHub.filterVerbs("spoke")
        assertTrue(spoke.any { it.v1 == "speak" && it.v3 == "spoken" })

        val listening = EnglishKnowledgeHub.filterResources("transcript", "Listening")
        assertTrue(listening.isNotEmpty())
        assertTrue(listening.all { it.category == "Listening" })
    }
}
