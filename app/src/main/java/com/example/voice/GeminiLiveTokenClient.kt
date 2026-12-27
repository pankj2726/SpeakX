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

sealed interface LiveTokenOutcome {
    data class Success(val session: EphemeralLiveSession) : LiveTokenOutcome
    data class QuotaExceeded(val message: String) : LiveTokenOutcome
    data class SignInRequired(val message: String) : LiveTokenOutcome
    data object Unavailable : LiveTokenOutcome
}

/**
 * Broker client for direct, zero-boundary Gemini Live API WebSockets.
 *
 * Works interchangeably with:
 *  - **Supabase Edge Function** (`${BuildConfig.SUPABASE_URL}/functions/v1/speakx-voice`)
 *  - **Appwrite Node.js Function** (`speakx-voice-tutor` execution URL)
 *
 * Neither backend proxies the WebSocket itself — they verify the learner's Firebase ID token
 * (plus optional `X-Firebase-AppCheck`), enforce per-UID daily quotas, mint a single-use
 * `auth_tokens/...` credential locked to one of the 8 official Gemini voices, and return a direct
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
        supabasePublishableKey: String = "",
        appCheckToken: String = ""
    ): EphemeralLiveSession? =
        (requestLiveSessionOutcome(brokerUrl, firebaseIdToken, coachId, nickname, supabasePublishableKey, appCheckToken)
            as? LiveTokenOutcome.Success)?.session

    suspend fun requestLiveSessionOutcome(
        brokerUrl: String,
        firebaseIdToken: String,
        coachId: String,
        nickname: String,
        supabasePublishableKey: String = "",
        appCheckToken: String = ""
    ): LiveTokenOutcome = withContext(Dispatchers.IO) {
        val cleanUrl = brokerUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) || firebaseIdToken.isBlank()) {
            return@withContext LiveTokenOutcome.Unavailable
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
                if (appCheckToken.isNotBlank()) {
                    setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                }
            }
            try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errText = runCatching { conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } }.getOrNull().orEmpty()
                    return@runCatching classifyHttpFailure(code, errText)
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val parsed = parseTokenResponse(raw)
                if (parsed != null) LiveTokenOutcome.Success(parsed) else LiveTokenOutcome.Unavailable
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(LiveTokenOutcome.Unavailable)
    }

    fun classifyHttpFailure(statusCode: Int, errorBody: String): LiveTokenOutcome {
        val json = runCatching { JSONObject(errorBody) }.getOrNull()
        val msg = json?.optString("error")?.trim().orEmpty()
        val code = json?.optString("code")?.trim().orEmpty()
        return when {
            statusCode == 429 || code == "QUOTA_EXCEEDED" -> LiveTokenOutcome.QuotaExceeded(
                msg.ifBlank { "Daily free Gemini Live limit reached. Using free on-device voice." }
            )
            statusCode == 403 && code == "SIGN_IN_REQUIRED" -> LiveTokenOutcome.SignInRequired(
                msg.ifBlank { "Sign in with Google to use cloud Gemini Live voice." }
            )
            else -> LiveTokenOutcome.Unavailable
        }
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
