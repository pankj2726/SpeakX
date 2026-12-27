package com.example

import com.example.data.AvatarCount
import com.example.data.AvatarShadeLabels
import com.example.data.SpeakXAvatars
import com.example.data.VoiceCoaches
import com.example.data.avatarOption
import com.example.ui.components.avatarBgColor
import com.example.ui.components.avatarRes
import com.example.ui.components.liveStageColor
import com.example.ui.components.liveTutorFamily
import com.example.ui.components.tutorExpressionRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V300AvatarsAndLiveTest {

    @Test
    fun all48AvatarsAnd8PastelSwatchesAreRegisteredAndDistinct() {
        assertEquals(48, AvatarCount)
        assertEquals(48, SpeakXAvatars.size)
        assertEquals(32, SpeakXAvatars.count { !it.isAnimal })
        assertEquals(16, SpeakXAvatars.count { it.isAnimal })
        assertEquals(48, SpeakXAvatars.map { avatarRes(it.id) }.distinct().size)
        assertTrue(SpeakXAvatars.all { avatarRes(it.id) != 0 })
        assertEquals(8, AvatarShadeLabels.size)
        assertEquals(8, (0..7).map { avatarBgColor(it) }.distinct().size)
        assertEquals("Tiger", avatarOption(33).label)
        assertEquals("Blue hoodie", avatarOption(1).label)
    }

    @Test
    fun all64LiveTutorExpressionsAcross8UniqueVoicesResolveDistinctly() {
        val families = listOf("kore", "aoede", "charon", "puck", "zephyr", "leda", "fenrir", "orus")
        val expressions = listOf(
            "ready", "listening", "thinking", "speaking",
            "curious", "focused", "encouraging", "delighted"
        )
        val allRes = families.flatMap { fam ->
            expressions.map { expr -> tutorExpressionRes(fam, expr) }
        }
        assertEquals(64, allRes.distinct().size)
        assertTrue(allRes.all { it != 0 })
        assertEquals(8, families.map { liveStageColor(it) }.distinct().size)

        // All 8 Gemini voices map cleanly to their own distinct tutor family
        assertEquals(8, VoiceCoaches.all.map { liveTutorFamily(it.id) }.distinct().size)
    }
}
