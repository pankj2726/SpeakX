package com.example

import com.example.voice.EphemeralGeminiLiveWs
import org.json.JSONObject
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
        val setupJson = JSONObject(EphemeralGeminiLiveWs.buildSetupFrame("models/gemini-live-1", "Zephyr")).getJSONObject("setup")
        assertEquals("models/gemini-live-1", setupJson.getString("model"))
        val genCfg = setupJson.getJSONObject("generationConfig")
        assertEquals("AUDIO", genCfg.getJSONArray("responseModalities").getString(0))
        assertEquals(
            "Zephyr",
            genCfg.getJSONObject("speechConfig").getJSONObject("voiceConfig")
                .getJSONObject("prebuiltVoiceConfig").getString("voiceName")
        )
        assertTrue(setupJson.has("inputAudioTranscription"))
        assertTrue(setupJson.has("outputAudioTranscription"))
        assertFalse(setupJson.has("systemInstruction"))

        val openingJson = JSONObject(EphemeralGeminiLiveWs.buildOpeningTurnFrame("Hello learner")).getJSONObject("clientContent")
        assertTrue(openingJson.getBoolean("turnComplete"))
        assertEquals("Hello learner", openingJson.getJSONArray("turns").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text"))

        val chunk = JSONObject(EphemeralGeminiLiveWs.buildRealtimeAudioFrame(byteArrayOf(0, 1, 2, 3)))
            .getJSONObject("realtimeInput").getJSONArray("mediaChunks").getJSONObject(0)
        assertEquals("audio/pcm;rate=16000", chunk.getString("mimeType"))
        assertEquals("AAECAw==", chunk.getString("data"))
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
        assertEquals("", parsed.errorMessage)
    }

    @Test
    fun parseServerMessageExtractsErrorFrames() {
        val parsedObj = EphemeralGeminiLiveWs.parseServerMessage("""{"error":{"code":401,"message":"Token expired"}}""")
        assertEquals("Token expired", parsedObj.errorMessage)
        assertFalse(parsedObj.setupComplete)

        val parsedStr = EphemeralGeminiLiveWs.parseServerMessage("""{"error":"Unauthorized"}""")
        assertEquals("Unauthorized", parsedStr.errorMessage)
    }

    @Test
    fun tokenOutcomeClassifiesQuotaAndGuestResponses() {
        val q = com.example.voice.GeminiLiveTokenClient.classifyHttpFailure(
            429,
            """{"error":"Daily limit hit","code":"QUOTA_EXCEEDED"}"""
        )
        assertTrue(q is com.example.voice.LiveTokenOutcome.QuotaExceeded)
        assertEquals("Daily limit hit", (q as com.example.voice.LiveTokenOutcome.QuotaExceeded).message)

        val g = com.example.voice.GeminiLiveTokenClient.classifyHttpFailure(
            403,
            """{"error":"Sign in with Google","code":"SIGN_IN_REQUIRED"}"""
        )
        assertTrue(g is com.example.voice.LiveTokenOutcome.SignInRequired)

        val other = com.example.voice.GeminiLiveTokenClient.classifyHttpFailure(502, "{}")
        assertEquals(com.example.voice.LiveTokenOutcome.Unavailable, other)
    }
}
