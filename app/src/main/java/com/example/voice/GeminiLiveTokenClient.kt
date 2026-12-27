package com.example.voice

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class EphemeralLiveSession(
    val token: String,
    val wsUrl: String,
    val model: String,
    val voiceName: String,
    val expireTime: String,
    val transport: String
)

/**
 * Broker client for direct, zero-boundary Gemini Live API WebSockets.
 *
 * Works interchangeably with:
 *  - **Supabase Edge Function** (`${BuildConfig.SUPABASE_URL}/functions/v1/speakx-voice`)
 *  - **Appwrite Node.js Function** (`speakx-voice-tutor` execution URL)
 *
 * Neither backend proxies the WebSocket itself — they verify the learner's Firebase ID token,
 * mint a single-use `auth_tokens/...` credential locked to one of the 8 official Gemini voices
 * (`Kore`, `Aoede`, `Charon`, `Puck`, `Zephyr`, `Leda`, `Fenrir`, `Orus`), and return a direct
 * `wss://generativelanguage.googleapis.com/.../BidiGenerateContentConstrained` URI.
 */
object GeminiLiveTokenClient {
    private const val TIMEOUT_MS = 10_000
    private const val LIVE_WS_HOST = "generativelanguage.googleapis.com"
    val SUPPORTED_VOICES = setOf("Kore", "Aoede", "Charon", "Puck", "Zephyr", "Leda", "Fenrir", "Orus")

    suspend fun requestLiveSession(
        brokerUrl: String,
        firebaseIdToken: String,
        coachId: String,
        nickname: String,
        supabasePublishableKey: String = ""
    ): EphemeralLiveSession? = withContext(Dispatchers.IO) {
        val cleanUrl = brokerUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) || firebaseIdToken.isBlank()) {
            return@withContext null
        }
        runCatching {
            val body = JSONObject()
                .put("action", "live_token")
                .put("coachId", coachId.lowercase())
                .put("nickname", nickname.take(40))
                .toString()
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $firebaseIdToken")
                if (supabasePublishableKey.isNotBlank()) {
                    setRequestProperty("apikey", supabasePublishableKey)
                }
            }
            val raw = try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@runCatching null
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
            parseTokenResponse(raw)
        }.getOrNull()
    }

    fun parseTokenResponse(rawJson: String): EphemeralLiveSession? {
        val o = JSONObject(rawJson)
        val token = o.optString("token").trim()
        val wsUrl = o.optString("wsUrl").trim()
        val voice = o.optString("voiceName").trim()
        if (!token.startsWith("auth_tokens/")) return null
        if (!wsUrl.startsWith("wss://$LIVE_WS_HOST/")) return null
        if (voice !in SUPPORTED_VOICES) return null
        return EphemeralLiveSession(
            token = token,
            wsUrl = wsUrl,
            model = o.optString("model").trim(),
            voiceName = voice,
            expireTime = o.optString("expireTime").trim(),
            transport = o.optString("transport", "gemini_live_ephemeral_ws").trim()
        )
    }
}
