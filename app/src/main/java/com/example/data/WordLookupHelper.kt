package com.example.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class WordLookupResult(
    val word: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val definition: String = "",
    val example: String = "",
    val translation: String = "",
    val targetLanguage: String = "Hindi",
    val error: String? = null
)

/**
 * Looks up any long-pressed word using free, no-API-key services:
 *  - Dictionary API (`https://api.dictionaryapi.dev/api/v2/entries/en/{word}`) for IPA, part of speech, meaning & example.
 *  - MyMemory Translation API (`https://api.mymemory.translated.net/get?q={word}&langpair=en|hi`) for Hindi translation.
 * Safely degrades to graceful messages offline.
 */
object WordLookupHelper {
    private const val TIMEOUT_MS = 8_000

    fun cleanWord(raw: String): String =
        raw.trim().replace(Regex("^[^A-Za-z0-9']+|[^A-Za-z0-9']+$"), "").lowercase()

    suspend fun lookup(
        rawWord: String,
        anchorLanguage: AnchorLanguage
    ): WordLookupResult = withContext(Dispatchers.IO) {
        val word = cleanWord(rawWord)
        if (word.isEmpty()) {
            return@withContext WordLookupResult(rawWord, error = "Select a valid word.")
        }

        val dictParsed = runCatching {
            val encoded = URLEncoder.encode(word, "UTF-8")
            val json = httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
            parseDictionaryResponse(word, json)
        }.getOrNull()

        val translation = if (anchorLanguage == AnchorLanguage.ENGLISH) {
            dictParsed?.definition.orEmpty()
        } else {
            runCatching {
                val encoded = URLEncoder.encode(word, "UTF-8")
                val json = httpGet("https://api.mymemory.translated.net/get?q=$encoded&langpair=en|hi")
                parseTranslationResponse(json)
            }.getOrDefault("")
        }

        if (dictParsed == null && translation.isBlank()) {
            return@withContext WordLookupResult(
                word = word,
                targetLanguage = anchorLanguage.short,
                error = "Could not load online definition right now. You can still pronounce or save this word."
            )
        }

        WordLookupResult(
            word = dictParsed?.word?.ifBlank { word } ?: word,
            ipa = dictParsed?.ipa.orEmpty(),
            partOfSpeech = dictParsed?.partOfSpeech.orEmpty(),
            definition = dictParsed?.definition.orEmpty(),
            example = dictParsed?.example.orEmpty(),
            translation = translation,
            targetLanguage = anchorLanguage.short
        )
    }

    /** Pure-Kotlin parser for dictionaryapi.dev JSON (unit-testable). */
    fun parseDictionaryResponse(fallbackWord: String, rawJson: String): WordLookupResult? {
        val root = JSONArray(rawJson)
        val entry = root.optJSONObject(0) ?: return null
        val word = entry.optString("word").ifBlank { fallbackWord }
        val ipa = entry.optString("phonetic").ifBlank {
            entry.optJSONArray("phonetics")?.let { arr ->
                (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it)?.optString("text")?.takeIf(String::isNotBlank) }
                    .firstOrNull()
            }.orEmpty()
        }
        val meaning = entry.optJSONArray("meanings")?.optJSONObject(0)
        val partOfSpeech = meaning?.optString("partOfSpeech").orEmpty()
        val defObj = meaning?.optJSONArray("definitions")?.optJSONObject(0)
        val definition = defObj?.optString("definition").orEmpty()
        val example = defObj?.optString("example").orEmpty()
        return WordLookupResult(
            word = word,
            ipa = ipa,
            partOfSpeech = partOfSpeech,
            definition = definition,
            example = example
        )
    }

    /** Pure-Kotlin parser for MyMemory translate JSON (unit-testable). */
    fun parseTranslationResponse(rawJson: String): String {
        val responseData = JSONObject(rawJson).optJSONObject("responseData") ?: return ""
        return responseData.optString("translatedText").trim()
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "SpeakX-Android/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
