package com.example

import com.example.voice.LiveAudio
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveAudioTest {
    @Test fun levelUsesOnlySamplesActuallyRead() {
        assertEquals(0f, LiveAudio.level(shortArrayOf(0, 0, 32767), 2), 0.0001f)
        assertEquals(0.5f, LiveAudio.level(shortArrayOf(16384, -16384), 2), 0.0001f)
        assertEquals(0f, LiveAudio.level(shortArrayOf(), 0), 0.0001f)
    }
}
