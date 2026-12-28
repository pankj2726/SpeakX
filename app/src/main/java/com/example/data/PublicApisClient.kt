package com.example.data

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class WordRelations(
    val synonyms: List<String> = emptyList(),
    val rhymes: List<String> = emptyList()
)

data class GrammarIssue(
    val message: String,
    val offset: Int,
    val length: Int,
    val replacements: List<String>
)

data class EtymologyInfo(
    val word: String,
    val etymology: String,
    val partOfSpeech: String = "",
    val definition: String = ""
)

data class DailyQuote(
    val text: String,
    val author: String,
    val source: String
)

data class ConversationPrompt(
    val question: String,
    val category: String,
    val levelName: String
)

data class WordGameCheck(
    val word: String,
    val valid: Boolean,
    val score: Int
)

/**
 * Curated zero-key, HTTPS-only public API adapters researched from
 * `github.com/public-apis/public-apis` and `free-apis.github.io/#/browse` (v2.7.0 + v3.2.0).
 * Every host is strictly allowlisted and every parser is pure Kotlin for Robolectric unit tests.
 */
object PublicApisClient {
    private const val TIMEOUT_MS = 5_500
    private val allowedHosts = setOf(
        "api.spaceflightnewsapi.net",
        "inshortsapi.vercel.app",
        "poetrydb.org",
        "opentdb.com",
        "en.wiktionary.org",
        "api.datamuse.com",
        // v3.2.0 live-verified zero-key HTTPS additions:
        "api.languagetool.org",
        "api.opendictionary.dev",
        "api.dictionaryapi.dev",
        "positivequotation.com",
        "game.dientuductho.com",
        "wordsohard.com",
        "randomlexicon.com",
        "sagius.app",
        "zenquotes.io"
    )

    fun isAllowedUrl(urlString: String): Boolean {
        if (!urlString.startsWith("https://", ignoreCase = true)) return false
        val host = runCatching { URI(urlString).host?.lowercase().orEmpty() }.getOrDefault("")
        return host in allowedHosts
    }

    // 1. Spaceflight News API v4 — zero-ad real-photo Science & Tech English articles
    suspend fun fetchSpaceflightArticles(limit: Int = 5, offset: Int = 0): List<BlogPost> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.spaceflightnewsapi.net/v4/articles/?limit=$limit&offset=$offset"
                parseSpaceflightNews(httpGet(url))
            }.getOrDefault(emptyList())
        }

    fun parseSpaceflightNews(rawJson: String): List<BlogPost> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            val summary = o.optString("summary").trim()
            val url = o.optString("url").trim().takeIf { it.startsWith("https://") }.orEmpty()
            if (title.isEmpty() || summary.isEmpty()) return@mapNotNull null
            val author = o.optJSONArray("authors")?.optJSONObject(0)?.optString("name").orEmpty()
                .ifBlank { o.optString("news_site", "Spaceflight News") }
            val imageUrl = o.optString("image_url").trim().takeIf { it.startsWith("https://") }.orEmpty()
            val site = o.optString("news_site", "Spaceflight News")
            val words = (title + " " + summary).split(Regex("\\s+")).size
            BlogPost(
                id = "sfna-${o.optInt("id", title.hashCode())}",
                title = title,
                author = author,
                platform = site,
                topic = "Science",
                excerpt = summary.take(220),
                body = "$summary\n\nRead the full article on $site to practice real-world science and technology vocabulary.",
                readMinutes = (words / 160).coerceAtLeast(2),
                url = url,
                publishedLabel = "Science",
                bannerUrl = imageUrl,
                sourceUrl = url,
                publisherLogoUrl = if (url.startsWith("https://")) "https://www.google.com/s2/favicons?sz=128&domain=${runCatching { URI(url).host }.getOrNull().orEmpty()}" else ""
            )
        }.filterNot { BlogFeedRepository.isBlockedPost(it) }
    }

    // 2. Inshorts News API — crisp 60-word Indian-context English news bites
    suspend fun fetchInshortsArticles(category: String = "science", maxItems: Int = 5): List<BlogPost> =
        withContext(Dispatchers.IO) {
            runCatching {
                val enc = URLEncoder.encode(category.lowercase(), "UTF-8")
                parseInshorts(httpGet("https://inshortsapi.vercel.app/news?category=$enc"), category, maxItems)
            }.getOrDefault(emptyList())
        }

    fun parseInshorts(rawJson: String, category: String = "Science", maxItems: Int = 5): List<BlogPost> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("data") ?: return emptyList()
        val label = category.replaceFirstChar { it.uppercase() }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val content = o.optString("content").trim()
            val title = o.optString("title").trim().ifBlank { content.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.take(88).orEmpty() }
            if (title.isEmpty() || content.length < 30) return@mapNotNull null
            val img = o.optString("imageUrl").trim().takeIf { it.startsWith("https://") }.orEmpty()
            val readMore = o.optString("readMoreUrl").trim().takeIf { it.startsWith("https://") }.orEmpty()
            val author = o.optString("author").trim().ifBlank { "Inshorts Desk" }
            val date = o.optString("date").trim().ifBlank { "Today" }
            BlogPost(
                id = "inshorts-${(title + date).hashCode().toUInt()}",
                title = title,
                author = author,
                platform = "Inshorts · 60-Word",
                topic = if (label.equals("Technology", true)) "Career" else "Science",
                excerpt = content.take(190),
                body = content,
                readMinutes = 1,
                url = readMore,
                publishedLabel = "60-Word Read",
                bannerUrl = img,
                sourceUrl = readMore
            )
        }.filterNot { BlogFeedRepository.isBlockedPost(it) }.take(maxItems)
    }

    // 3. PoetryDB — public-domain classic English poems for reading rhythm & pronunciation
    suspend fun fetchClassicPoems(count: Int = 4): List<Story> = withContext(Dispatchers.IO) {
        runCatching {
            parsePoetryDb(httpGet("https://poetrydb.org/random/$count"))
        }.getOrDefault(emptyList())
    }

    fun parsePoetryDb(rawJson: String): List<Story> {
        val arr = JSONArray(rawJson)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            val author = o.optString("author").trim().ifBlank { "Classic Poet" }
            val linesArr = o.optJSONArray("lines") ?: return@mapNotNull null
            val lines = (0 until linesArr.length()).map { linesArr.optString(it).trimEnd() }
                .take(120)
            if (title.isEmpty() || lines.size < 4) return@mapNotNull null
            // Group poem into readable stanzas for BookReaderScreen
            val stanzas = mutableListOf<String>()
            val buf = StringBuilder()
            for (line in lines) {
                if (line.isBlank()) {
                    if (buf.isNotEmpty()) { stanzas.add(buf.toString().trim()); buf.clear() }
                } else {
                    if (buf.isNotEmpty()) buf.append('\n')
                    buf.append(line.trim())
                }
            }
            if (buf.isNotEmpty()) stanzas.add(buf.toString().trim())
            if (stanzas.isEmpty()) return@mapNotNull null
            Story(
                id = "poetrydb-${(title + author).lowercase().replace(Regex("[^a-z0-9]"), "_").take(36)}",
                issue = 0,
                level = "B1",
                minutesLabel = "2 min poem",
                durationSeconds = (lines.size * 3).coerceIn(45, 240),
                title = title,
                summary = "Classic public-domain English poem by $author — ideal for reading aloud, stress, and rhythm practice.",
                paragraphs = stanzas,
                author = author,
                source = "PoetryDB",
                category = "Short Stories",
                sourceUrl = "https://poetrydb.org",
                isPublicDomainVerified = true,
                licenceLabel = "Public Domain (PoetryDB)",
                blocks = buildList {
                    add(BookBlock.Paragraph(title, isHeading = true))
                    stanzas.forEach { add(BookBlock.Paragraph(it)) }
                }
            )
        }
    }

    // 4. Open Trivia DB — endless English comprehension MCQ trivia drills
    suspend fun fetchEnglishTrivia(amount: Int = 6): List<GameMcq> = withContext(Dispatchers.IO) {
        runCatching {
            parseOpenTdb(httpGet("https://opentdb.com/api.php?amount=$amount&category=9&type=multiple"))
        }.getOrDefault(emptyList())
    }

    fun parseOpenTdb(rawJson: String): List<GameMcq> {
        val root = JSONObject(rawJson)
        if (root.optInt("response_code", -1) != 0) return emptyList()
        val arr = root.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = decodeHtmlEntities(o.optString("question"))
            val correct = decodeHtmlEntities(o.optString("correct_answer"))
            val incArr = o.optJSONArray("incorrect_answers") ?: return@mapNotNull null
            val incorrect = (0 until incArr.length()).map { decodeHtmlEntities(incArr.optString(it)) }
            if (q.isBlank() || correct.isBlank() || incorrect.size < 2) return@mapNotNull null
            val options = (incorrect + correct).distinct()
            if (options.size < 3) return@mapNotNull null
            // Deterministic shuffle so tests stay stable & answer isn't always last
            val rot = kotlin.math.abs(q.hashCode()) % options.size
            val rotated = options.indices.map { idx -> options[(idx + rot) % options.size] }
            GameMcq(
                prompt = q,
                options = rotated,
                answer = rotated.indexOf(correct),
                explanation = "Answer: $correct · Live comprehension trivia from Open Trivia DB."
            )
        }
    }

    // 5. Wiktionary REST v1 — reliable fallback definition when Free Dictionary misses a word
    suspend fun fetchWiktionaryDefinition(word: String): WordLookupResult? = withContext(Dispatchers.IO) {
        val clean = WordLookupHelper.cleanWord(word)
        if (clean.isEmpty() || clean.contains(' ')) return@withContext null
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            parseWiktionaryRest(clean, httpGet("https://en.wiktionary.org/api/rest_v1/page/definition/$enc"))
        }.getOrNull()
    }

    fun parseWiktionaryRest(fallbackWord: String, rawJson: String): WordLookupResult? {
        val root = JSONObject(rawJson)
        val enArr = root.optJSONArray("en") ?: return null
        val first = enArr.optJSONObject(0) ?: return null
        val pos = first.optString("partOfSpeech").lowercase()
        val defRaw = first.optJSONArray("definitions")?.optJSONObject(0)?.optString("definition").orEmpty()
        val cleanDef = decodeHtmlEntities(defRaw.replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()
        if (cleanDef.isBlank()) return null
        return WordLookupResult(
            word = fallbackWord,
            partOfSpeech = pos,
            definition = cleanDef,
            sourceLabel = "Wiktionary (CC BY-SA 4.0)"
        )
    }

    // 6. Datamuse lexical relations — live synonyms & rhyming words for pronunciation drills
    suspend fun fetchWordRelations(word: String): WordRelations = withContext(Dispatchers.IO) {
        val clean = WordLookupHelper.cleanWord(word)
        if (clean.isEmpty() || clean.contains(' ')) return@withContext WordRelations()
        val enc = URLEncoder.encode(clean, "UTF-8")
        val syns = runCatching { parseDatamuseWordList(httpGet("https://api.datamuse.com/words?rel_syn=$enc&max=5")) }.getOrDefault(emptyList())
        val rhys = runCatching { parseDatamuseWordList(httpGet("https://api.datamuse.com/words?rel_rhy=$enc&max=5")) }.getOrDefault(emptyList())
        WordRelations(synonyms = syns, rhymes = rhys)
    }

    fun parseDatamuseWordList(rawJson: String): List<String> {
        val arr = JSONArray(rawJson)
        return (0 until arr.length())
            .mapNotNull { arr.optJSONObject(it)?.optString("word")?.trim()?.takeIf { w -> w.length >= 2 } }
            .distinct()
    }

    // 7. LanguageTool — zero-key real-time English grammar checker (Grammar Fixes & Speaking transcripts)
    suspend fun checkGrammar(text: String, language: String = "en-US"): List<GrammarIssue> =
        withContext(Dispatchers.IO) {
            val clean = text.trim().take(600)
            if (clean.length < 3) return@withContext emptyList()
            runCatching {
                val form = "text=" + URLEncoder.encode(clean, "UTF-8") +
                    "&language=" + URLEncoder.encode(language, "UTF-8")
                parseLanguageTool(httpPostForm("https://api.languagetool.org/v2/check", form))
            }.getOrDefault(emptyList())
        }

    fun parseLanguageTool(rawJson: String): List<GrammarIssue> {
        val arr = JSONObject(rawJson).optJSONArray("matches") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val msg = o.optString("message").trim()
            if (msg.isEmpty()) return@mapNotNull null
            val reps = o.optJSONArray("replacements")?.let { ra ->
                (0 until minOf(3, ra.length())).mapNotNull { r ->
                    ra.optJSONObject(r)?.optString("value")?.trim()?.takeIf { it.isNotEmpty() }
                }
            }.orEmpty()
            GrammarIssue(
                message = msg,
                offset = o.optInt("offset", 0),
                length = o.optInt("length", 0),
                replacements = reps
            )
        }
    }

    // 8. Open Dictionary v3 — etymology, part of speech & rich Wiktionary definitions
    suspend fun fetchWordEtymology(word: String): EtymologyInfo? = withContext(Dispatchers.IO) {
        val clean = WordLookupHelper.cleanWord(word)
        if (clean.isEmpty() || clean.contains(' ')) return@withContext null
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            parseOpenDictionaryV3(clean, httpGet("https://api.opendictionary.dev/api/v3/entries/en/$enc"))
        }.getOrNull()
    }

    fun parseOpenDictionaryV3(fallbackWord: String, rawJson: String): EtymologyInfo? {
        val entries = JSONObject(rawJson).optJSONArray("entries") ?: return null
        val first = entries.optJSONObject(0) ?: return null
        val ety = first.optString("etymology").trim()
        val firstSense = first.optJSONArray("senses")?.optJSONObject(0)
        val pos = first.optString("partOfSpeech").ifBlank { firstSense?.optString("partOfSpeech").orEmpty() }.lowercase()
        val def = firstSense?.optString("definition")?.trim().orEmpty()
        if (ety.isEmpty() && def.isEmpty()) return null
        return EtymologyInfo(
            word = first.optString("word", fallbackWord),
            etymology = ety,
            partOfSpeech = pos,
            definition = def
        )
    }

    // 9. Free Dictionary API — real human pronunciation MP3 audio fallback
    suspend fun fetchHumanAudioUrl(word: String): String? = withContext(Dispatchers.IO) {
        val clean = WordLookupHelper.cleanWord(word)
        if (clean.isEmpty() || clean.contains(' ')) return@withContext null
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            parseFreeDictionaryAudio(httpGet("https://api.dictionaryapi.dev/api/v2/entries/en/$enc"))
        }.getOrNull()
    }

    fun parseFreeDictionaryAudio(rawJson: String): String? {
        val arr = JSONArray(rawJson)
        val first = arr.optJSONObject(0) ?: return null
        val phonetics = first.optJSONArray("phonetics") ?: return null
        return (0 until phonetics.length()).mapNotNull { i ->
            phonetics.optJSONObject(i)?.optString("audio")?.trim()
                ?.takeIf { it.startsWith("https://") && it.endsWith(".mp3") }
        }.firstOrNull()
    }

    // 10. PositiveQuotation — verified public-domain English proverbs with provenance
    suspend fun fetchEnglishProverb(): DailyQuote? = withContext(Dispatchers.IO) {
        runCatching {
            parsePositiveQuotation(httpGet("https://positivequotation.com/api/v1/quotes/random"))
        }.getOrNull()
    }

    fun parsePositiveQuotation(rawJson: String): DailyQuote? {
        val data = JSONObject(rawJson).optJSONObject("data") ?: return null
        val quote = data.optString("quote").trim()
        if (quote.isEmpty()) return null
        val attr = data.optString("attribution").trim().ifBlank { "English Proverb" }
        val srcTitle = data.optJSONObject("source")?.optString("title")?.trim()?.ifBlank { "PositiveQuotation" } ?: "PositiveQuotation"
        return DailyQuote(text = quote, author = attr, source = srcTitle)
    }

    // 11. DEEPER Questions — 250 topic & level-filtered English conversation prompts
    suspend fun fetchConversationPrompt(): ConversationPrompt? = withContext(Dispatchers.IO) {
        runCatching {
            parseDeeperQuestion(httpGet("https://game.dientuductho.com/api/question"))
        }.getOrNull()
    }

    fun parseDeeperQuestion(rawJson: String): ConversationPrompt? {
        val o = JSONObject(rawJson)
        val q = o.optString("question").trim()
        if (q.isEmpty()) return null
        return ConversationPrompt(
            question = q,
            category = o.optString("category", "general").replaceFirstChar { it.uppercase() },
            levelName = o.optString("level_name", "Everyday")
        )
    }

    // 12. WordSoHard — word game validity & Scrabble tile score
    suspend fun checkWordGameScore(word: String): WordGameCheck? = withContext(Dispatchers.IO) {
        val clean = WordLookupHelper.cleanWord(word)
        if (clean.isEmpty() || clean.contains(' ')) return@withContext null
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            parseWordSoHard(clean, httpGet("https://wordsohard.com/api/v1/check/$enc"))
        }.getOrNull()
    }

    fun parseWordSoHard(fallbackWord: String, rawJson: String): WordGameCheck? {
        val first = JSONObject(rawJson).optJSONArray("results")?.optJSONObject(0) ?: return null
        return WordGameCheck(
            word = first.optString("word", fallbackWord),
            valid = first.optBoolean("valid", false),
            score = first.optInt("score", 0)
        )
    }

    // 13. Random Lexicon — endless Word-of-the-Day discovery
    suspend fun fetchRandomWord(): String? = withContext(Dispatchers.IO) {
        runCatching {
            parseRandomLexicon(httpGet("https://randomlexicon.com/api/random-word"))
        }.getOrNull()
    }

    fun parseRandomLexicon(rawJson: String): String? =
        JSONObject(rawJson).optString("word").trim().takeIf { it.length >= 2 }

    // 14. Sagius QOTD (primary) + Zen Quotes (fallback) — misattribution-filtered daily quote
    suspend fun fetchQuoteOfTheDay(): DailyQuote? = withContext(Dispatchers.IO) {
        runCatching {
            parseSagiusQotd(httpGet("https://sagius.app/api/v1/quote-of-the-day"))
        }.getOrNull() ?: runCatching {
            parseZenQuote(httpGet("https://zenquotes.io/api/today"))
        }.getOrNull()
    }

    fun parseSagiusQotd(rawJson: String): DailyQuote? {
        val q = JSONObject(rawJson).optJSONObject("quote") ?: return null
        val text = q.optString("text").trim()
        if (text.isEmpty()) return null
        val author = q.optString("author").trim().ifBlank { "Classic Thinker" }
        return DailyQuote(text = text, author = author, source = "Sagius")
    }

    fun parseZenQuote(rawJson: String): DailyQuote? {
        val first = JSONArray(rawJson).optJSONObject(0) ?: return null
        val text = first.optString("q").trim()
        if (text.isEmpty()) return null
        return DailyQuote(text = text, author = first.optString("a").trim().ifBlank { "Unknown" }, source = "ZenQuotes")
    }

    fun decodeHtmlEntities(raw: String): String =
        raw.replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
            .replace("&rsquo;", "’")
            .replace("&lsquo;", "‘")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .trim()

    private fun httpGet(urlString: String): String {
        if (!isAllowedUrl(urlString)) throw IllegalArgumentException("Blocked host: $urlString")
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "SpeakX-Android/3.2")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostForm(urlString: String, formBody: String): String {
        if (!isAllowedUrl(urlString)) throw IllegalArgumentException("Blocked host: $urlString")
        val bytes = formBody.toByteArray(Charsets.UTF_8)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
            setRequestProperty("User-Agent", "SpeakX-Android/3.2")
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
