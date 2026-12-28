package com.example.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Canonical wire enum for the seamless unbounded 5-category SpeakX Library. */
enum class LibraryCategory(val wire: String, val label: String, val cat3: String) {
    ALL("all", "All", "all"),
    WORDS("words", "Words", "wrd"),
    IDIOMS("idioms", "Idioms", "idm"),
    SLANGS("slangs", "Slangs", "slg"),
    UNIQUE_TERMS("unique_terms", "Unique Terms", "unq"),
    PHRASES("phrases", "Phrases", "phr");

    companion object {
        fun fromWire(value: String): LibraryCategory =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: WORDS
    }
}

data class LibraryAttribution(
    val provider: String,
    val licenseSpdx: String,
    val licenseUrl: String,
    val sourceUrl: String,
    val modifications: String = ""
)

data class LibraryEntry(
    val id: String,
    val category: LibraryCategory,
    val term: String,
    val ipa: String = "",
    val pos: String = "",
    val cefr: String = "B1",
    val register: String = "neutral",
    val meaningEn: String = "",
    val hindiMeaning: String = "",
    val hinglishExplanation: String = "",
    val example: String = "",
    val exampleHi: String = "",
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val artKey: String = "sparkle",
    val safetyTier: String = "all_ages",
    val reviewStatus: String = "approved",
    val attributions: List<LibraryAttribution> = emptyList()
)

/**
 * Unbounded, offline-first, safety-gated repository for ALL 5 library categories:
 * Words, Idioms, Slangs, Unique Terms, and Phrases.
 * - Combines bundled/synced `content/v1` (500 words + 100 idioms) with `content/v2` shards
 *   (slangs, unique_terms, phrases) immediately with 0 network wait.
 * - Seamlessly expands beyond fixed local caps via `speakx-library` Edge Function when online.
 * - Strict Judge J4/D5 safety rule: `slangs` NEVER serves uncurated external API results.
 */
object SeamlessLibraryRepository {
    private const val TIMEOUT_MS = 7_500
    private val blockedTerms = setOf("fuck", "shit", "bitch", "cunt", "nigger", "faggot", "slut", "whore", "rape")

    fun stableId(category: LibraryCategory, term: String): String {
        val slug = term.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(24).ifBlank { "term" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${category.wire}|${term.lowercase()}".toByteArray(Charsets.UTF_8))
        val hex8 = digest.take(4).joinToString("") { "%02x".format(it) }
        return "${category.cat3}:$slug:$hex8"
    }

    /** Client-side parity safety filter (mirrors TypeScript `isSafeTerm`). */
    fun isSafe(text: String): Boolean {
        val norm = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFKC)
        return blockedTerms.none { bad -> Regex("\\b$bad\\b", RegexOption.IGNORE_CASE).containsMatchIn(norm) }
    }

    fun allowedSafetyTiers(age: Int): Set<String> =
        if (age >= 13) setOf("all_ages", "teen_13_plus") else setOf("all_ages")

    /** Builds the initial unified offline catalog across all 5 categories with zero caps. */
    fun loadOfflineCatalog(context: Context, pack: ContentPack, age: Int): List<LibraryEntry> {
        val allowedTiers = allowedSafetyTiers(age)
        val hiddenIds = SpeakXStore(context).hiddenLibraryIds()
        val items = mutableListOf<LibraryEntry>()

        // 1. All Words from ContentPack (v1)
        pack.dictionary.forEach { w ->
            items.add(
                LibraryEntry(
                    id = stableId(LibraryCategory.WORDS, w.english),
                    category = LibraryCategory.WORDS,
                    term = w.english,
                    ipa = w.ipa,
                    pos = w.partOfSpeech,
                    cefr = w.level.ifBlank { "B1" },
                    register = "neutral",
                    meaningEn = w.meaningEn,
                    hindiMeaning = w.hindiMeaning,
                    hinglishExplanation = w.hinglishExplanation,
                    example = w.example,
                    exampleHi = w.exampleHi,
                    synonyms = w.synonyms,
                    antonyms = w.antonyms,
                    tags = w.tags,
                    artKey = w.artKey,
                    safetyTier = "all_ages",
                    reviewStatus = "approved",
                    attributions = listOf(
                        LibraryAttribution(
                            provider = "SpeakX & Wiktionary",
                            licenseSpdx = "CC-BY-SA-4.0",
                            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                            sourceUrl = "https://en.wiktionary.org/wiki/${URLEncoder.encode(w.english, "UTF-8")}",
                            modifications = "Normalized with Hindi & Hinglish explanations"
                        )
                    )
                )
            )
        }

        // 2. All Idioms from ContentPack (v1)
        pack.idioms.forEach { idm ->
            items.add(
                LibraryEntry(
                    id = stableId(LibraryCategory.IDIOMS, idm.english),
                    category = LibraryCategory.IDIOMS,
                    term = idm.english,
                    pos = "idiom",
                    cefr = idm.level.ifBlank { "B1" },
                    register = idm.register.ifBlank { "casual" },
                    meaningEn = idm.meaningEn,
                    hindiMeaning = idm.hindiMeaning,
                    hinglishExplanation = idm.hinglishExplanation,
                    example = idm.example,
                    exampleHi = idm.exampleHi,
                    artKey = idm.artKey,
                    safetyTier = "all_ages",
                    reviewStatus = "approved",
                    attributions = listOf(
                        LibraryAttribution(
                            provider = "SpeakX Original",
                            licenseSpdx = "CC-BY-SA-4.0",
                            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                            sourceUrl = "https://github.com/pankj2726/SpeakX"
                        )
                    )
                )
            )
        }

        // 3. v2 Seed Shards: Slangs, Unique Terms, Phrases
        listOf(
            "slangs.json" to LibraryCategory.SLANGS,
            "unique_terms.json" to LibraryCategory.UNIQUE_TERMS,
            "phrases.json" to LibraryCategory.PHRASES
        ).forEach { (fileName, cat) ->
            runCatching {
                val raw = context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
                items.addAll(parseShardJson(raw, cat))
            }
        }

        return items.filter { entry ->
            entry.id !in hiddenIds &&
                entry.reviewStatus == "approved" &&
                entry.safetyTier in allowedTiers &&
                isSafe(entry.term) &&
                isSafe(entry.meaningEn)
        }
    }

    fun parseShardJson(raw: String, category: LibraryCategory): List<LibraryEntry> {
        val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val term = o.optString("term").trim()
            if (term.isEmpty()) return@mapNotNull null
            val tags = o.optJSONArray("tags").let { t ->
                if (t == null) emptyList() else (0 until t.length()).mapNotNull { t.optString(it).takeIf(String::isNotBlank) }
            }
            val attrs = o.optJSONArray("attributions").let { a ->
                if (a == null || a.length() == 0) {
                    listOf(
                        LibraryAttribution(
                            provider = "SpeakX Original",
                            licenseSpdx = "CC-BY-SA-4.0",
                            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                            sourceUrl = "https://github.com/pankj2726/SpeakX"
                        )
                    )
                } else {
                    (0 until a.length()).mapNotNull { j ->
                        val ao = a.optJSONObject(j) ?: return@mapNotNull null
                        LibraryAttribution(
                            provider = ao.optString("provider", "Open Source"),
                            licenseSpdx = ao.optString("licenseSpdx", "CC-BY-SA-4.0"),
                            licenseUrl = ao.optString("licenseUrl", "https://creativecommons.org/licenses/by-sa/4.0/"),
                            sourceUrl = ao.optString("sourceUrl"),
                            modifications = ao.optString("modifications")
                        )
                    }
                }
            }
            LibraryEntry(
                id = o.optString("id").ifBlank { stableId(category, term) },
                category = category,
                term = term,
                ipa = o.optString("ipa"),
                pos = o.optString("pos", category.label),
                cefr = o.optString("cefr", "B1"),
                register = o.optString("register", "casual"),
                meaningEn = o.optString("meaningEn"),
                hindiMeaning = o.optString("hindiMeaning"),
                hinglishExplanation = o.optString("hinglishExplanation"),
                example = o.optString("example"),
                exampleHi = o.optString("exampleHi"),
                tags = tags,
                safetyTier = o.optString("safety_tier", o.optString("safetyTier", "all_ages")),
                reviewStatus = o.optString("review_status", o.optString("reviewStatus", "approved")),
                attributions = attrs
            )
        }
    }

    /**
     * Queries the live unbounded `speakx-library` Edge Function (never called for `slangs` per J4/D5).
     */
    suspend fun searchRemote(
        query: String,
        category: LibraryCategory,
        age: Int
    ): List<LibraryEntry> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2 || category == LibraryCategory.SLANGS || !isSafe(q)) return@withContext emptyList()
        if (!SupabaseClient.isConfigured) return@withContext emptyList()
        val allowedTiers = allowedSafetyTiers(age)
        runCatching {
            val urlStr = SupabaseClient.edgeUrl(
                "speakx-library",
                "?action=search" +
                    "&category=${URLEncoder.encode(category.wire, "UTF-8")}" +
                    "&q=${URLEncoder.encode(q, "UTF-8")}" +
                    "&age=${age.coerceIn(0, 120)}"
            )
            val (code, body) = SupabaseClient.getRaw(urlStr, timeoutMs = TIMEOUT_MS)
            if (code !in 200..299) return@runCatching emptyList()
            val data = JSONObject(body).optJSONObject("data") ?: return@runCatching emptyList()
            val arr = data.optJSONArray("items") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val term = o.optString("term").trim()
                val meaning = o.optString("meaningEn").trim()
                val tier = o.optString("safetyTier", "all_ages")
                if (term.isEmpty() || meaning.isEmpty() || tier !in allowedTiers || !isSafe(term) || !isSafe(meaning)) {
                    null
                } else {
                    val cat = LibraryCategory.fromWire(o.optString("category", "words"))
                    if (cat == LibraryCategory.SLANGS) return@mapNotNull null
                    LibraryEntry(
                        id = o.optString("id").ifBlank { stableId(cat, term) },
                        category = cat,
                        term = term,
                        ipa = o.optString("ipa"),
                        pos = o.optString("pos"),
                        cefr = o.optString("cefr", "B1"),
                        register = o.optString("register", "neutral"),
                        meaningEn = meaning,
                        hindiMeaning = o.optString("hindiMeaning"),
                        hinglishExplanation = o.optString("hinglishExplanation"),
                        example = o.optString("example"),
                        exampleHi = o.optString("exampleHi"),
                        safetyTier = tier,
                        reviewStatus = o.optString("reviewStatus", "auto_filtered"),
                        attributions = listOf(
                            LibraryAttribution(
                                provider = "Open Dictionary / WordNet",
                                licenseSpdx = "CC-BY-SA-4.0",
                                licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                                sourceUrl = "https://en.wiktionary.org/wiki/${URLEncoder.encode(term, "UTF-8")}"
                            )
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Fetches approved, published entries directly from Supabase Postgres via RLS-protected PostgREST.
     * Safe for ALL 5 categories (including `slangs`) because uncurated rows are blocked by RLS & filter.
     */
    suspend fun fetchApprovedCloudPage(
        category: LibraryCategory,
        limit: Int = 40,
        offset: Int = 0,
        cefr: String = "All",
        age: Int = 0
    ): List<LibraryEntry> =
        SupabaseClient.fetchLibraryEntries(
            category = category,
            limit = limit,
            offset = offset,
            cefr = cefr,
            age = age
        ).getOrDefault(emptyList())

    /**
     * Endless A–Z Dictionary expansion powered by the free, zero-key Datamuse Words API
     * (`https://api.datamuse.com/words?sp=a*&md=dp&max=40`). Safely filters out unsafe terms.
     */
    suspend fun fetchEndlessLetterBatch(
        letter: Char,
        max: Int = 45
    ): List<LibraryEntry> = withContext(Dispatchers.IO) {
        val ch = letter.lowercaseChar()
        if (ch !in 'a'..'z') return@withContext emptyList()
        runCatching {
            val url = "https://api.datamuse.com/words?sp=$ch*&md=dp&max=${max.coerceIn(10, 100)}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", "SpeakX-Android/2.2")
            }
            val raw = try {
                if (conn.responseCode !in 200..299) return@runCatching emptyList()
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
            parseDatamuseWords(raw)
        }.getOrDefault(emptyList())
    }

    /** Pure-Kotlin Datamuse JSON parser (unit-testable). */
    fun parseDatamuseWords(rawJson: String): List<LibraryEntry> {
        val arr = JSONArray(rawJson)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val word = o.optString("word").trim()
            if (word.length < 2 || word.contains(' ') || !isSafe(word)) return@mapNotNull null
            val defs = o.optJSONArray("defs") ?: return@mapNotNull null
            val firstDef = defs.optString(0).trim()
            if (firstDef.isEmpty()) return@mapNotNull null
            val posCode = firstDef.substringBefore('\t', "")
            val pos = when (posCode) {
                "n" -> "noun"
                "v" -> "verb"
                "adj" -> "adjective"
                "adv" -> "adverb"
                else -> "word"
            }
            val meaning = firstDef.substringAfter('\t', firstDef).trim()
            if (meaning.isEmpty() || !isSafe(meaning)) return@mapNotNull null
            LibraryEntry(
                id = stableId(LibraryCategory.WORDS, word),
                category = LibraryCategory.WORDS,
                term = word,
                pos = pos,
                cefr = if (word.length <= 5) "A2" else if (word.length <= 8) "B1" else "B2",
                register = "neutral",
                meaningEn = meaning,
                hindiMeaning = "",
                hinglishExplanation = "Tap for live Hindi translation & pronunciation.",
                artKey = word.take(1).lowercase(),
                safetyTier = "all_ages",
                reviewStatus = "auto_filtered",
                attributions = listOf(
                    LibraryAttribution(
                        provider = "Datamuse / WordNet",
                        licenseSpdx = "CC-BY-4.0",
                        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
                        sourceUrl = "https://en.wiktionary.org/wiki/${URLEncoder.encode(word, "UTF-8")}"
                    )
                )
            )
        }
    }
}
