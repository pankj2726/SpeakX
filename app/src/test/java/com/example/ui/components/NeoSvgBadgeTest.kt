package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeoSvgBadgeTest {

    @Test
    fun allExpectedSemanticKeysMapToNonDefaultCategories() {
        val sampleKeys = mapOf(
            "sparkle" to NeoBadgeCategory.SPARK,
            "confident" to NeoBadgeCategory.TARGET,
            "receipt" to NeoBadgeCategory.RECEIPT,
            "island" to NeoBadgeCategory.ISLAND,
            "weather" to NeoBadgeCategory.WEATHER,
            "library" to NeoBadgeCategory.BOOK,
            "Tense Machine" to NeoBadgeCategory.CLOCK,
            "schedule" to NeoBadgeCategory.CALENDAR,
            "habit" to NeoBadgeCategory.SPROUT,
            "Speaking Challenge" to NeoBadgeCategory.MIC,
            "coffee" to NeoBadgeCategory.COFFEE,
            "travel" to NeoBadgeCategory.COMPASS,
            "jugaad" to NeoBadgeCategory.WRENCH,
            "Grammar Challenge" to NeoBadgeCategory.LAYERS,
            "Idiom Clues" to NeoBadgeCategory.KEY,
            "9-Type Quiz Lab" to NeoBadgeCategory.PEN,
            "Word-Match Timer" to NeoBadgeCategory.BOLT
        )
        sampleKeys.forEach { (key, expected) ->
            assertEquals("Key '$key' mapped wrong", expected, NeoBadgeCategory.fromKey(key))
        }
        assertTrue(NeoBadgeCategory.entries.size >= 25)
    }
}
