package com.example

import com.example.voice.EphemeralGeminiLiveWs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V330GeminiLiveWsTest {

    @Test
    fun setupAndOpeningFramesEncodeOfficialModelVoiceAndTranscriptions() {
        val setup = EphemeralGeminiLiveWs.buildSetupFrame("models/gemini-live-1", "Zephyr")
        assertTrue(setup.contains("models/gemini-live-1"))
        assertTrue(setup.contains("\"voiceName\":\"Zephyr\""))
        assertTrue(setup.contains("\"responseModalities\":[\"AUDIO\"]"))
        assertTrue(setup.contains("\"inputAudioTranscription\":{}"))
        assertTrue(setup.contains("\"outputAudioTranscription\":{}"))
        assertFalse(setup.contains("systemInstruction"))

        val opening = EphemeralGeminiLiveWs.buildOpeningTurnFrame("Hello learner")
        assertTrue(opening.contains("\"clientContent\""))
        assertTrue(opening.contains("\"turnComplete\":true"))
        assertTrue(opening.contains("Hello learner"))

        val audio = EphemeralGeminiLiveWs.buildRealtimeAudioFrame(byteArrayOf(0, 1, 2, 3))
        assertTrue(audio.contains("audio/pcm;rate=16000"))
        assertTrue(audio.contains("AAECAw=="))
    }

    @Test
    fun parseServerMessageHandlesSetupAudioTranscriptsAndInterruption() {
        assertTrue(EphemeralGeminiLiveWs.parseServerMessage("""{"setupComplete":{}}""").setupComplete)

        val msg = """{
          "serverContent": {
            "interrupted": true,
            "turnComplete": true,
            "inputTranscription": {"text": "Hello tutor"},
            "outputTranscription": {"text": "Hi there!"},
            "modelTurn": {
              "parts": [
                {"inlineData": {"mimeType": "audio/pcm;rate=24000", "data": "AAECAw=="}},
                {"inlineData": {"mimeType": "text/plain", "data": "skip"}}
              ]
            }
          }
        }"""
        val parsed = EphemeralGeminiLiveWs.parseServerMessage(msg)
        assertFalse(parsed.setupComplete)
        assertTrue(parsed.interrupted)
        assertTrue(parsed.turnComplete)
        assertEquals("Hello tutor", parsed.userTranscript)
        assertEquals("Hi there!", parsed.modelTranscript)
        assertEquals(1, parsed.audioChunks.size)
        assertEquals(24_000, parsed.audioChunks.first().first)
        assertEquals(4, parsed.audioChunks.first().second.size)
    }

    @Test
    fun parseServerMessageIgnoresMalformedJsonSafely() {
        val parsed = EphemeralGeminiLiveWs.parseServerMessage("not-json{{{")
        assertFalse(parsed.setupComplete)
        assertEquals("", parsed.modelTranscript)
        assertTrue(parsed.audioChunks.isEmpty())
    }
}
