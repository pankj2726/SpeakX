package com.example.data

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BilingualSentencePair(
    val id: String,
    val english: String,
    val hindi: String,
    val source: String = "Tatoeba (CC BY 2.0 FR)"
)

data class DatamuseEnrichment(
    val ipa: String = "",
    val syllables: Int = 0,
    val antonyms: List<String> = emptyList(),
    val homophones: List<String> = emptyList()
)

data class DailyWarmupPrompt(
    val kind: String,
    val text: String,
    val attribution: String
)

/**
 * Extended zero-key, HTTPS-only public API adapters (v3.7):
 * - Wikimedia On This Day & Featured Summary (daily reading/speaking)
 * - Hashnode Public GraphQL & Hacker News Firebase API (Career & Writing blogs)
 * - Internet Archive Texts, Wikisource & Wikibooks (Bookstore & Free Library expansion)
 * - Tatoeba EN <-> HI bilingual sentence pairs (with curated offline fallback)
 * - Expanded Datamuse (antonyms, homophones, syllables, IPA, reverse lookup)
 * - Useless Facts & Advice Slip (daily speaking warmups)
 */
object ExtendedPublicApis {
    private const val TIMEOUT_MS = 5_500
    const val USER_AGENT = "SpeakX-Android/3.7 (https://github.com/pankj2726/SpeakX; educational-app)"

    val allowedHosts = setOf(
        "en.wikipedia.org",
        "gql.hashnode.com",
        "hacker-news.firebaseio.com",
        "archive.org",
        "en.wikisource.org",
        "en.wikibooks.org",
        "api.tatoeba.org",
        "api.datamuse.com",
        "uselessfacts.jsph.pl",
        "api.adviceslip.com"
    )

    val offlineTatoebaFallback: List<BilingualSentencePair> = listOf(
        BilingualSentencePair("fb-1", "Could you please repeat that a little more slowly?", "क्या आप कृपया वह थोड़ा धीरे दोहरा सकते हैं?", "Curated Hindi-English"),
        BilingualSentencePair("fb-2", "I am practicing speaking English every morning.", "मैं हर सुबह English बोलने का अभ्यास कर रहा हूँ।", "Curated Hindi-English"),
        BilingualSentencePair("fb-3", "That sounds like a very practical idea.", "यह बहुत व्यावहारिक विचार लगता है।", "Curated Hindi-English"),
        BilingualSentencePair("fb-4", "Let me think for a moment before I answer.", "जवाब देने से पहले मुझे एक पल सोचने दीजिए।", "Curated Hindi-English"),
        BilingualSentencePair("fb-5", "Thank you for being so patient with me.", "मेरे साथ इतना धैर्य रखने के लिए धन्यवाद।", "Curated Hindi-English"),
        BilingualSentencePair("fb-6", "What is the best way to pronounce this word?", "इस शब्द का उच्चारण करने का सबसे सही तरीका क्या है?", "Curated Hindi-English")
    )

    fun isAllowedUrl(urlString: String): Boolean {
        if (!urlString.startsWith("https://", ignoreCase = true)) return false
        val host = runCatching { URI(urlString).host?.lowercase().orEmpty() }.getOrDefault("")
        return host in allowedHosts
    }

    // ---- 1. Wikimedia On This Day & Featured Summary -----------------------------------------

    suspend fun fetchWikimediaOnThisDay(month: Int, day: Int, maxItems: Int = 3): List<BlogPost> =
        withContext(Dispatchers.IO) {
            val mm = month.coerceIn(1, 12).toString().padStart(2, '0')
            val dd = day.coerceIn(1, 31).toString().padStart(2, '0')
            runCatching {
                parseWikimediaOnThisDay(
                    httpGet("https://en.wikipedia.org/api/rest_v1/feed/onthisday/events/$mm/$dd"),
                    maxItems = maxItems
                )
            }.getOrDefault(emptyList())
        }

    fun parseWikimediaOnThisDay(rawJson: String, maxItems: Int = 3): List<BlogPost> {
        val events = JSONObject(rawJson).optJSONArray("events") ?: return emptyList()
        return (0 until events.length()).mapNotNull { i ->
            val ev = events.optJSONObject(i) ?: return@mapNotNull null
            val year = ev.optInt("year", 0)
            val text = ev.optString("text").trim()
            if (text.length < 24) return@mapNotNull null
            val page = ev.optJSONArray("pages")?.optJSONObject(0)
            val title = page?.optString("normalizedtitle")?.ifBlank { page.optString("title") }
                ?.trim().orEmpty().ifBlank { "On This Day in $year" }
            val extract = page?.optString("extract")?.trim().orEmpty()
            val thumb = page?.optJSONObject("thumbnail")?.optString("source")?.trim()
                ?.takeIf { it.startsWith("https://") }.orEmpty()
            val url = page?.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
                ?.takeIf { it.startsWith("https://") }.orEmpty()
            val body = buildString {
                if (year > 0) append("In $year: ")
                append(text)
                if (extract.isNotBlank()) {
                    append("\n\n")
                    append(extract)
                }
            }
            BlogPost(
                id = "wiki-otd-$year-${title.hashCode().toUInt()}",
                title = if (year > 0) "$year · $title" else title,
                author = "Wikipedia · CC BY-SA 4.0",
                platform = "On This Day",
                topic = "Culture",
                excerpt = text.take(200),
                body = body,
                readMinutes = ((body.split(Regex("\\s+")).size) / 150).coerceAtLeast(1),
                url = url,
                publishedLabel = "History",
                bannerUrl = thumb,
                sourceUrl = url
            )
        }.filterNot { BlogFeedRepository.isBlockedPost(it) }.take(maxItems)
    }

    suspend fun fetchWikimediaFeatured(year: Int, month: Int, day: Int): BlogPost? =
        withContext(Dispatchers.IO) {
            val mm = month.coerceIn(1, 12).toString().padStart(2, '0')
            val dd = day.coerceIn(1, 31).toString().padStart(2, '0')
            runCatching {
                parseWikimediaFeatured(
                    httpGet("https://en.wikipedia.org/api/rest_v1/feed/featured/$year/$mm/$dd")
                )
            }.getOrNull()
        }

    fun parseWikimediaFeatured(rawJson: String): BlogPost? {
        val tfa = JSONObject(rawJson).optJSONObject("tfa") ?: return null
        val title = tfa.optString("normalizedtitle").ifBlank { tfa.optString("title") }.trim()
        val extract = tfa.optString("extract").trim()
        if (title.isEmpty() || extract.length < 40) return null
        val thumb = tfa.optJSONObject("thumbnail")?.optString("source")?.trim()
            ?.takeIf { it.startsWith("https://") }.orEmpty()
        val url = tfa.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
            ?.takeIf { it.startsWith("https://") }.orEmpty()
        val words = extract.split(Regex("\\s+")).size
        return BlogPost(
            id = "wiki-tfa-${title.hashCode().toUInt()}",
            title = title,
            author = "Wikipedia Featured",
            platform = "Wikipedia · CC BY-SA 4.0",
            topic = "Culture",
            excerpt = extract.take(210),
            body = extract,
            readMinutes = (words / 150).coerceAtLeast(2),
            url = url,
            publishedLabel = "Featured",
            bannerUrl = thumb,
            sourceUrl = url
        ).takeUnless { BlogFeedRepository.isBlockedPost(it) }
    }

    // ---- 2. Hashnode Public GraphQL (Career & Writing Essays, Zero Key) ----------------------

    suspend fun fetchHashnodeArticles(tag: String = "career", first: Int = 5): List<BlogPost> =
        withContext(Dispatchers.IO) {
            val safeTag = tag.lowercase().replace(Regex("[^a-z0-9-]"), "").ifBlank { "career" }
            val safeFirst = first.coerceIn(1, 8)
            val query = """{"query":"query { feed(first: $safeFirst, filter: { type: RECENT, tags: [] }) { edges { node { id title brief readTimeInMinutes url coverImage { url } author { name } } } } }"}"""
            runCatching {
                parseHashnodeFeed(httpPostJson("https://gql.hashnode.com/", query), defaultTopic = if (safeTag == "writing") "Writing" else "Career")
            }.getOrDefault(emptyList())
        }

    fun parseHashnodeFeed(rawJson: String, defaultTopic: String = "Career"): List<BlogPost> {
        val edges = JSONObject(rawJson)
            .optJSONObject("data")
            ?.optJSONObject("feed")
            ?.optJSONArray("edges") ?: return emptyList()
        return (0 until edges.length()).mapNotNull { i ->
            val node = edges.optJSONObject(i)?.optJSONObject("node") ?: return@mapNotNull null
            val title = node.optString("title").trim()
            val brief = node.optString("brief").trim()
            val url = node.optString("url").trim().takeIf { it.startsWith("https://") }.orEmpty()
            if (title.isEmpty() || brief.length < 20) return@mapNotNull null
            val author = node.optJSONObject("author")?.optString("name")?.trim().orEmpty().ifBlank { "Hashnode Author" }
            val cover = node.optJSONObject("coverImage")?.optString("url")?.trim()
                ?.takeIf { it.startsWith("https://") }.orEmpty()
            BlogPost(
                id = "hashnode-${node.optString("id", title.hashCode().toString())}",
                title = title,
                author = author,
                platform = "Hashnode",
                topic = defaultTopic,
                excerpt = brief.take(210),
                body = "$brief\n\nOpen the original essay on Hashnode to read the full article and practice workplace vocabulary.",
                readMinutes = node.optInt("readTimeInMinutes", 3).coerceIn(1, 20),
                url = url,
                publishedLabel = "Essay",
                bannerUrl = cover,
                sourceUrl = url
            )
        }.filterNot { BlogFeedRepository.isBlockedPost(it) }
    }

    // ---- 3. Hacker News Firebase API (Advanced B2/C1 Tech & Career Reads) --------------------

    suspend fun fetchHackerNewsArticles(maxItems: Int = 4): List<BlogPost> =
        withContext(Dispatchers.IO) {
            runCatching {
                val idsJson = httpGet("https://hacker-news.firebaseio.com/v0/topstories.json")
                val ids = JSONArray(idsJson)
                val scanIds = (0 until minOf(ids.length(), maxItems * 2))
                    .mapNotNull { ids.optInt(it, -1).takeIf { id -> id > 0 } }
                coroutineScope {
                    scanIds.map { id ->
                        async {
                            runCatching {
                                parseHackerNewsItem(httpGet("https://hacker-news.firebaseio.com/v0/item/$id.json"))
                            }.getOrNull()?.takeUnless { BlogFeedRepository.isBlockedPost(it) }
                        }
                    }.awaitAll().filterNotNull().take(maxItems)
                }
            }.getOrDefault(emptyList())
        }

    fun parseHackerNewsItem(rawJson: String): BlogPost? {
        val o = JSONObject(rawJson)
        if (o.optString("type") != "story") return null
        val title = o.optString("title").trim()
        val url = o.optString("url").trim().takeIf { it.startsWith("https://") }.orEmpty()
        if (title.length < 10 || url.isEmpty()) return null
        val id = o.optInt("id", 0)
        val author = o.optString("by").trim().ifBlank { "HN Contributor" }
        val host = runCatching { URI(url).host?.removePrefix("www.").orEmpty() }.getOrDefault("web")
        val score = o.optInt("score", 0)
        val text = "Trending tech & career discussion on Hacker News ($score points) from $host. Summarize the headline in two English sentences to practice B2/C1 speaking."
        return BlogPost(
            id = "hn-$id",
            title = title,
            author = author,
            platform = "Hacker News · $host",
            topic = "Career",
            excerpt = text,
            body = "$title\n\n$text",
            readMinutes = 2,
            url = url,
            publishedLabel = "B2/C1",
            sourceUrl = url,
            publisherLogoUrl = "https://www.google.com/s2/favicons?sz=128&domain=$host"
        )
    }

    // ---- 4. Internet Archive Texts (Bookstore & Free Library Expansion) ----------------------

    suspend fun fetchInternetArchiveBooks(query: String, rows: Int = 6): List<Story> =
        withContext(Dispatchers.IO) {
            val safeQ = query.trim().ifBlank { "classic literature" }
            val expr = "mediatype:texts AND language:eng AND ($safeQ)"
            val enc = URLEncoder.encode(expr, "UTF-8")
            val url = "https://archive.org/advancedsearch.php?q=$enc&fl[]=identifier,title,creator,year,description&rows=${rows.coerceIn(1, 10)}&output=json"
            runCatching { parseInternetArchive(httpGet(url)) }.getOrDefault(emptyList())
        }

    fun parseInternetArchive(rawJson: String): List<Story> {
        val docs = JSONObject(rawJson).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        return (0 until docs.length()).mapNotNull { i ->
            val d = docs.optJSONObject(i) ?: return@mapNotNull null
            val id = d.optString("identifier").trim()
            val title = d.optString("title").trim()
            if (id.isEmpty() || title.isEmpty()) return@mapNotNull null
            val year = d.optInt("year", PublicDomainGuard.parseYear(d.optString("year")))
            // Strict public-domain guard: only keep US <= 1930 works.
            if (!PublicDomainGuard.isVerifiedPublicDomain(publishYear = year, authorDeathYear = 0, explicitPublicDomainFlag = false)) {
                return@mapNotNull null
            }
            val author = when (val c = d.opt("creator")) {
                is JSONArray -> c.optString(0).trim()
                is String -> c.trim()
                else -> ""
            }.ifBlank { "Archive Author" }
            val desc = when (val ds = d.opt("description")) {
                is JSONArray -> ds.optString(0)
                is String -> ds
                else -> ""
            }.replace(Regex("<[^>]+>"), " ").trim()
                .ifBlank { "Verified public-domain book from the Internet Archive ($year)." }
            val itemUrl = PublicDomainGuard.sanitizeHttpsUrl("https://archive.org/details/$id")
            val coverUrl = PublicDomainGuard.sanitizeHttpsUrl("https://archive.org/services/img/$id")
            Story(
                id = "ia-$id",
                issue = 600 + i,
                level = "B2",
                minutesLabel = "6 MIN",
                durationSeconds = 360,
                title = title.take(80),
                summary = desc.take(240),
                paragraphs = listOf(desc.take(600), "Archived publicly by Internet Archive. Open the full edition to read or borrow."),
                author = author,
                source = "Internet Archive",
                category = "Novels",
                sourceUrl = itemUrl,
                coverUrl = coverUrl,
                readerUrl = itemUrl,
                publishYear = year,
                isPublicDomainVerified = true,
                licenceLabel = PublicDomainGuard.badgeLabel(year, 0)
            )
        }
    }

    // ---- 5. Wikisource (Classic Speeches, Essays & Indian English Texts) ---------------------

    suspend fun fetchWikisourceTexts(query: String, limit: Int = 5): List<Story> =
        withContext(Dispatchers.IO) {
            val safeQ = query.trim().ifBlank { "Tagore Vivekananda speech essay" }
            val enc = URLEncoder.encode(safeQ, "UTF-8")
            val url = "https://en.wikisource.org/w/api.php?action=query&list=search&srsearch=$enc&srlimit=${limit.coerceIn(1, 8)}&format=json"
            runCatching { parseWikisourceSearch(httpGet(url)) }.getOrDefault(emptyList())
        }

    fun parseWikisourceSearch(rawJson: String): List<Story> {
        val list = JSONObject(rawJson).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val o = list.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            val snippet = PublicApisClient.decodeHtmlEntities(
                o.optString("snippet").replace(Regex("<[^>]+>"), " ")
            ).replace(Regex("\\s+"), " ").trim()
            if (title.isEmpty() || snippet.length < 20) return@mapNotNull null
            val slug = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            val pageUrl = "https://en.wikisource.org/wiki/$slug"
            Story(
                id = "ws-${o.optInt("pageid", title.hashCode())}",
                issue = 700 + i,
                level = "B2",
                minutesLabel = "4 MIN",
                durationSeconds = 240,
                title = title.take(80),
                summary = snippet,
                paragraphs = listOf(snippet, "Hosted on Wikisource — free public-domain speeches, essays, and literary texts."),
                author = "Wikisource Classic",
                source = "Wikisource",
                category = "India Classics",
                sourceUrl = pageUrl,
                readerUrl = pageUrl,
                isPublicDomainVerified = true,
                licenceLabel = "PD / CC BY-SA 4.0"
            )
        }
    }

    // ---- 6. Wikibooks (Open Grammar & Writing Guides) ----------------------------------------

    suspend fun fetchWikibooksGuides(query: String = "English grammar writing", limit: Int = 5): List<Story> =
        withContext(Dispatchers.IO) {
            val enc = URLEncoder.encode(query.trim().ifBlank { "English grammar" }, "UTF-8")
            val url = "https://en.wikibooks.org/w/api.php?action=query&list=search&srsearch=$enc&srlimit=${limit.coerceIn(1, 8)}&format=json"
            runCatching { parseWikibooksSearch(httpGet(url)) }.getOrDefault(emptyList())
        }

    fun parseWikibooksSearch(rawJson: String): List<Story> {
        val list = JSONObject(rawJson).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val o = list.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            val snippet = PublicApisClient.decodeHtmlEntities(
                o.optString("snippet").replace(Regex("<[^>]+>"), " ")
            ).replace(Regex("\\s+"), " ").trim()
            if (title.isEmpty() || snippet.length < 20) return@mapNotNull null
            val slug = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            val pageUrl = "https://en.wikibooks.org/wiki/$slug"
            Story(
                id = "wb-${o.optInt("pageid", title.hashCode())}",
                issue = 800 + i,
                level = "B1",
                minutesLabel = "4 MIN",
                durationSeconds = 240,
                title = title.take(80),
                summary = snippet,
                paragraphs = listOf(snippet, "Open-licensed textbook chapter from Wikibooks (CC BY-SA 4.0)."),
                author = "Wikibooks Contributors",
                source = "Wikibooks",
                category = "Short Stories",
                sourceUrl = pageUrl,
                readerUrl = pageUrl,
                isPublicDomainVerified = true,
                licenceLabel = "CC BY-SA 4.0"
            )
        }
    }

    // ---- 7. Tatoeba EN <-> HI Bilingual Sentence Pairs ---------------------------------------

    suspend fun fetchTatoebaPairs(query: String = "good", limit: Int = 5): List<BilingualSentencePair> =
        withContext(Dispatchers.IO) {
            val enc = URLEncoder.encode(query.trim().ifBlank { "good" }, "UTF-8")
            val url = "https://api.tatoeba.org/v1/sentences?from=eng&to=hin&query=$enc&limit=${limit.coerceIn(1, 10)}"
            runCatching { parseTatoebaPairs(httpGet(url)) }.getOrDefault(emptyList())
        }

    fun parseTatoebaPairs(rawJson: String): List<BilingualSentencePair> {
        val data = JSONObject(rawJson).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val en = o.optString("text").trim()
            if (en.isEmpty()) return@mapNotNull null
            val transOuter = o.optJSONArray("translations") ?: return@mapNotNull null
            var hi = ""
            for (j in 0 until transOuter.length()) {
                val inner = transOuter.optJSONArray(j)
                if (inner != null) {
                    for (k in 0 until inner.length()) {
                        val t = inner.optJSONObject(k)
                        if (t?.optString("lang") == "hin") {
                            hi = t.optString("text").trim()
                            break
                        }
                    }
                } else {
                    val t = transOuter.optJSONObject(j)
                    if (t?.optString("lang") == "hin") {
                        hi = t.optString("text").trim()
                    }
                }
                if (hi.isNotEmpty()) break
            }
            if (hi.isEmpty()) return@mapNotNull null
            BilingualSentencePair(
                id = "tatoeba-${o.optString("id", en.hashCode().toString())}",
                english = en,
                hindi = hi
            )
        }
    }

    // ---- 8. Expanded Datamuse (IPA, syllables, antonyms, homophones, reverse dictionary) -----

    suspend fun fetchDatamuseEnrichment(word: String): DatamuseEnrichment =
        withContext(Dispatchers.IO) {
            val clean = WordLookupHelper.cleanWord(word)
            if (clean.isEmpty() || clean.contains(' ')) return@withContext DatamuseEnrichment()
            val enc = URLEncoder.encode(clean, "UTF-8")
            val meta = runCatching {
                parseDatamuseMeta(httpGet("https://api.datamuse.com/words?sp=$enc&md=sr&ipa=1&max=1"))
            }.getOrDefault("" to 0)
            val ants = runCatching {
                PublicApisClient.parseDatamuseWordList(httpGet("https://api.datamuse.com/words?rel_ant=$enc&max=4"))
            }.getOrDefault(emptyList())
            val homs = runCatching {
                PublicApisClient.parseDatamuseWordList(httpGet("https://api.datamuse.com/words?rel_hom=$enc&max=3"))
            }.getOrDefault(emptyList())
            DatamuseEnrichment(
                ipa = meta.first,
                syllables = meta.second,
                antonyms = ants,
                homophones = homs
            )
        }

    fun parseDatamuseMeta(rawJson: String): Pair<String, Int> {
        val first = JSONArray(rawJson).optJSONObject(0) ?: return "" to 0
        val syllables = first.optInt("numSyllables", 0)
        val tags = first.optJSONArray("tags")
        var ipa = ""
        if (tags != null) {
            for (i in 0 until tags.length()) {
                val tag = tags.optString(i)
                if (tag.startsWith("ipa_pron:")) {
                    ipa = tag.removePrefix("ipa_pron:").trim()
                    break
                }
            }
        }
        return ipa to syllables
    }

    suspend fun reverseDictionaryLookup(meaning: String, maxResults: Int = 5): List<String> =
        withContext(Dispatchers.IO) {
            val clean = meaning.trim().take(100)
            if (clean.length < 3) return@withContext emptyList()
            val enc = URLEncoder.encode(clean, "UTF-8")
            runCatching {
                PublicApisClient.parseDatamuseWordList(
                    httpGet("https://api.datamuse.com/words?ml=$enc&max=${maxResults.coerceIn(1, 8)}")
                )
            }.getOrDefault(emptyList())
        }

    // ---- 9. Daily Warmups (Useless Facts + Advice Slip) --------------------------------------

    suspend fun fetchDailyFact(): DailyWarmupPrompt? = withContext(Dispatchers.IO) {
        runCatching {
            parseUselessFact(httpGet("https://uselessfacts.jsph.pl/api/v2/facts/today?language=en"))
        }.getOrNull()
    }

    fun parseUselessFact(rawJson: String): DailyWarmupPrompt? {
        val o = JSONObject(rawJson)
        val text = o.optString("text").trim()
        if (text.length < 10) return null
        return DailyWarmupPrompt(
            kind = "Daily Fact",
            text = text,
            attribution = o.optString("source").ifBlank { "Useless Facts" }
        )
    }

    suspend fun fetchDailyAdvice(): DailyWarmupPrompt? = withContext(Dispatchers.IO) {
        runCatching {
            parseAdviceSlip(httpGet("https://api.adviceslip.com/advice"))
        }.getOrNull()
    }

    fun parseAdviceSlip(rawJson: String): DailyWarmupPrompt? {
        val slip = JSONObject(rawJson).optJSONObject("slip") ?: return null
        val text = slip.optString("advice").trim()
        if (text.length < 6) return null
        return DailyWarmupPrompt(
            kind = "Speaking Advice",
            text = text,
            attribution = "Advice Slip"
        )
    }

    // ---- HTTP Helpers (Strict HTTPS Allowlist) -----------------------------------------------

    private fun httpGet(urlString: String): String {
        if (!isAllowedUrl(urlString)) throw IllegalArgumentException("Blocked host: $urlString")
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(urlString: String, jsonBody: String): String {
        if (!isAllowedUrl(urlString)) throw IllegalArgumentException("Blocked host: $urlString")
        val bytes = jsonBody.toByteArray(Charsets.UTF_8)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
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
