package com.example.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Refreshable stories feed backed by free, no-API-key online book libraries:
 *  - Gutendex (Project Gutenberg public-domain novels & short stories with full readable text)
 *  - Open Library (subject search for classic literature & essays)
 *  - Rich curated offline stories so reading always works without a network connection.
 */
object StoryFeedRepository {
    private const val PREFS_NAME = "speakx_stories_feed"
    private const val KEY_CACHE = "cached_stories"
    private const val KEY_PAGE_PREFIX = "page_"
    private const val TIMEOUT_MS = 10_000

    val categories: List<String> = listOf("All", "Short Stories", "Classics", "Adventure", "Travel", "Essays")

    private fun topicForCategory(category: String): String = when (category) {
        "Short Stories" -> "short stories"
        "Classics" -> "fiction"
        "Adventure" -> "adventure"
        "Travel" -> "travel"
        "Essays" -> "essays"
        else -> "short stories"
    }

    private fun openLibrarySubject(category: String): String = when (category) {
        "Short Stories" -> "short_stories"
        "Adventure" -> "adventure"
        "Travel" -> "travel"
        "Essays" -> "essays"
        else -> "classic_literature"
    }

    val offlineStories: List<Story> = listOf(
        Story(
            id = "offline-lantern",
            issue = 5,
            level = "A2",
            minutesLabel = "3 MIN",
            durationSeconds = 180,
            title = "The Bookshop on Park Lane",
            summary = "An evening visitor discovers an old dictionary whose margins hold handwritten travel notes.",
            author = "SpeakX Original",
            source = "Curated",
            category = "Short Stories",
            paragraphs = listOf(
                "Rain tapped softly against the tall wooden windows of the little bookshop on Park Lane. Inside, warm light glowed over shelves stacked to the ceiling.",
                "Rohan paused beside a faded blue dictionary with a loose brass clasp. When he opened the cover, neat ink handwriting filled every margin.",
                "Next to the word 'horizon', someone had written: 'Seen from the ferry near Kochi after a summer storm.' Beside 'courage', another note read: 'Asking a question even when your voice trembles.'",
                "The shopkeeper smiled from behind the counter. 'Keep it,' she said gently. 'Every learner adds a page before passing it on.'",
                "Walking back into the quiet street, Rohan carried more than a heavy book. He carried a simple promise: to notice the words around him and make them his own."
            )
        ),
        Story(
            id = "offline-lighthouse",
            issue = 6,
            level = "B1",
            minutesLabel = "3.5 MIN",
            durationSeconds = 210,
            title = "Letters from the Lighthouse",
            summary = "Two siblings separated by a monsoon learn to describe the sea, silence, and patience clearly.",
            author = "SpeakX Original",
            source = "Curated",
            category = "Travel",
            paragraphs = listOf(
                "Every Friday evening, Meera climbed the narrow spiral stairs carrying a thermos of ginger tea and a stack of envelopes.",
                "Her brother lived far inland where the air smelled of red dust and mangoes. In his letters, he asked what the ocean sounded like at midnight.",
                "At first, she wrote only simple lines: 'The water is loud today.' Over months, she searched for sharper verbs. Waves did not merely move; they gathered, hesitated, and shattered against the dark stone.",
                "Learning a language felt much like keeping a lamp lit during fog. You do not need to illuminate the whole ocean at once—only the next safe distance.",
                "By autumn, her letters had turned into small essays, and her brother wrote back that he could finally hear the tide from a thousand miles away."
            )
        ),
        Story(
            id = "offline-clockmaker",
            issue = 7,
            level = "B2",
            minutesLabel = "4 MIN",
            durationSeconds = 240,
            title = "The Clockmaker's Apprentice",
            summary = "A classic fable about rhythm, listening closely, and trusting steady daily progress.",
            author = "SpeakX Classic",
            source = "Curated",
            category = "Classics",
            paragraphs = listOf(
                "Old Master Sen repaired pocket watches with hands that never hurried. His workshop ticked like a quiet forest alive with invisible birds.",
                "His apprentice grew impatient whenever a tiny spring slipped free. 'Why not force it into place?' he sighed one afternoon.",
                "Sen lifted a magnifying lens and answered calmly: 'A hurried turn bends the gear. Precision is not speed; it is attention repeated faithfully until it feels effortless.'",
                "From that morning onward, the apprentice stopped racing the clock. Instead, he listened to the tiny heartbeat of every escapement he assembled.",
                "Years later, travellers came from distant towns not merely to mend broken watches, but to remember that mastery grows quietly, one honest minute at a time."
            )
        )
    )

    fun loadCachedStories(context: Context, fallbackStory: Story): List<Story> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHE, null)
        val cached = if (!raw.isNullOrBlank()) parseCachedJson(raw) else emptyList()
        return (listOf(fallbackStory) + cached + offlineStories).distinctBy { it.id }
    }

    private fun saveCachedStories(context: Context, stories: List<Story>) {
        val arr = JSONArray()
        stories.take(24).forEach { s ->
            val pArr = JSONArray().apply { s.paragraphs.forEach { put(it) } }
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("issue", s.issue)
                    .put("level", s.level)
                    .put("minutesLabel", s.minutesLabel)
                    .put("durationSeconds", s.durationSeconds)
                    .put("title", s.title)
                    .put("summary", s.summary)
                    .put("author", s.author)
                    .put("source", s.source)
                    .put("category", s.category)
                    .put("sourceUrl", s.sourceUrl)
                    .put("paragraphs", pArr)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_CACHE, arr.toString()).apply()
    }

    private fun parseCachedJson(raw: String): List<Story> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val pArr = o.optJSONArray("paragraphs") ?: return@mapNotNull null
            val paras = (0 until pArr.length()).map { pArr.optString(it) }.filter { it.isNotBlank() }
            if (paras.isEmpty()) return@mapNotNull null
            Story(
                id = o.optString("id"),
                issue = o.optInt("issue", i + 1),
                level = o.optString("level", "B1"),
                minutesLabel = o.optString("minutesLabel", "4 MIN"),
                durationSeconds = o.optInt("durationSeconds", 240).coerceAtLeast(60),
                title = o.optString("title"),
                summary = o.optString("summary"),
                paragraphs = paras,
                author = o.optString("author", "Public Domain"),
                source = o.optString("source", "Library"),
                category = o.optString("category", "Classics"),
                sourceUrl = o.optString("sourceUrl")
            )
        }
    }.getOrDefault(emptyList())

    /**
     * Fetches a fresh page of stories from Gutendex (Project Gutenberg) and Open Library.
     * Increments the stored page offset on every refresh so users continuously see new titles.
     */
    suspend fun fetchFreshStories(
        context: Context,
        category: String,
        fallbackStory: Story
    ): Result<List<Story>> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pageKey = "$KEY_PAGE_PREFIX${category.lowercase().replace(' ', '_')}"
        val nextPage = (prefs.getInt(pageKey, 0) % 8) + 1
        prefs.edit().putInt(pageKey, nextPage).apply()

        val fetched = mutableListOf<Story>()
        val gutenError = runCatching {
            val encodedTopic = URLEncoder.encode(topicForCategory(category), "UTF-8")
            val json = httpGet("https://gutendex.com/books?languages=en&topic=$encodedTopic&page=$nextPage")
            fetched.addAll(parseGutendex(json, category, nextPage))
        }.exceptionOrNull()

        val openLibError = runCatching {
            val subject = openLibrarySubject(category)
            val offset = (nextPage - 1) * 6
            val json = httpGet("https://openlibrary.org/subjects/$subject.json?limit=6&offset=$offset")
            fetched.addAll(parseOpenLibrary(json, category, nextPage))
        }.exceptionOrNull()

        if (fetched.isEmpty()) {
            val cached = loadCachedStories(context, fallbackStory)
            return@withContext Result.failure(
                gutenError ?: openLibError ?: IllegalStateException("Could not reach online book libraries.")
            )
        }

        // Enrich the top Gutendex story with a real plain-text excerpt when available.
        val enriched = fetched.mapIndexed { idx, story ->
            if (idx < 2 && story.source == "Project Gutenberg" && story.sourceUrl.isNotBlank()) {
                val excerpt = runCatching { fetchGutenbergExcerpt(story.sourceUrl) }.getOrNull()
                if (!excerpt.isNullOrEmpty()) {
                    val wordCount = excerpt.sumOf { it.split(Regex("\\s+")).size }
                    val estSeconds = ((wordCount / 2.2f).toInt()).coerceIn(90, 420)
                    story.copy(
                        paragraphs = excerpt,
                        durationSeconds = estSeconds,
                        minutesLabel = "${ceil(estSeconds / 60.0).toInt()} MIN"
                    )
                } else story
            } else story
        }

        saveCachedStories(context, enriched)
        Result.success((enriched + fallbackStory + offlineStories).distinctBy { it.id })
    }

    /** Loads full excerpt paragraphs on demand if a user opens a Project Gutenberg book. */
    suspend fun loadFullExcerpt(story: Story): List<String> = withContext(Dispatchers.IO) {
        if (story.source != "Project Gutenberg" || story.sourceUrl.isBlank()) return@withContext story.paragraphs
        runCatching { fetchGutenbergExcerpt(story.sourceUrl, maxParagraphs = 12) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: story.paragraphs
    }

    private fun fetchGutenbergExcerpt(url: String, maxParagraphs: Int = 7): List<String> {
        val raw = httpGet(url, maxBytes = 64_000)
        return extractReadableParagraphs(raw, maxParagraphs)
    }

    /** Pure-Kotlin Gutenberg header stripper & paragraph splitter (unit-testable). */
    fun extractReadableParagraphs(rawText: String, maxParagraphs: Int = 7): List<String> {
        val startMarker = Regex("\\*\\*\\*\\s*START OF (?:THE|THIS) PROJECT GUTENBERG EBOOK.*?\\*\\*\\*", RegexOption.IGNORE_CASE)
        val body = startMarker.find(rawText)?.let { rawText.substring(it.range.last + 1) } ?: rawText
        val endIndex = body.indexOf("*** END OF", ignoreCase = true)
        val trimmedBody = if (endIndex > 0) body.substring(0, endIndex) else body
        return trimmedBody
            .replace("\r\n", "\n")
            .split(Regex("\n\\s*\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { p ->
                p.length in 70..650 &&
                    !p.startsWith("Produced by", ignoreCase = true) &&
                    !p.startsWith("Transcriber", ignoreCase = true) &&
                    !p.startsWith("Illustration", ignoreCase = true) &&
                    !p.startsWith("CHAPTER ", ignoreCase = true) &&
                    !p.contains("http://", ignoreCase = true) &&
                    !p.contains("https://", ignoreCase = true)
            }
            .take(maxParagraphs)
    }

    /** Pure-Kotlin Gutendex JSON parser (unit-testable). */
    fun parseGutendex(rawJson: String, category: String, page: Int): List<Story> {
        val results = JSONObject(rawJson).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).mapNotNull { i ->
            val book = results.optJSONObject(i) ?: return@mapNotNull null
            val title = book.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val id = "guten-${book.optInt("id", i + page * 100)}"
            val author = book.optJSONArray("authors")
                ?.optJSONObject(0)
                ?.optString("name")
                ?.ifBlank { "Classic Author" }
                ?: "Classic Author"
            val summary = book.optJSONArray("summaries")
                ?.optString(0)
                ?.takeIf { it.isNotBlank() }
                ?: book.optJSONArray("subjects")?.let { subj ->
                    (0 until minOf(3, subj.length())).mapNotNull { subj.optString(it).takeIf(String::isNotBlank) }
                        .joinToString(" · ")
                        .takeIf { it.isNotBlank() }
                        ?.let { "Public-domain English work exploring $it." }
                }
                ?: "A public-domain English classic from Project Gutenberg."
            val formats = book.optJSONObject("formats")
            val textUrl = formats?.let { f ->
                f.optString("text/plain; charset=utf-8").ifBlank {
                    f.optString("text/plain; charset=us-ascii").ifBlank {
                        f.optString("text/plain")
                    }
                }
            }.orEmpty().takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty()
                .replace("http://", "https://")
            Story(
                id = id,
                issue = 10 + page * 10 + i,
                level = if (category == "Short Stories") "B1" else "B2",
                minutesLabel = "4 MIN",
                durationSeconds = 240,
                title = title.take(70),
                summary = summary.take(220),
                paragraphs = listOf(
                    summary.take(360),
                    "Written by $author, this public-domain work is fetched live from Project Gutenberg. Tap 'Load chapter excerpt' or long-press any word to translate, hear its pronunciation, inspect its definition, and save it to your Library."
                ),
                author = author,
                source = "Project Gutenberg",
                category = category.takeIf { it != "All" } ?: "Classics",
                sourceUrl = textUrl
            )
        }.take(6)
    }

    /** Pure-Kotlin Open Library JSON parser (unit-testable). */
    fun parseOpenLibrary(rawJson: String, category: String, page: Int): List<Story> {
        val works = JSONObject(rawJson).optJSONArray("works") ?: return emptyList()
        return (0 until works.length()).mapNotNull { i ->
            val work = works.optJSONObject(i) ?: return@mapNotNull null
            val title = work.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val key = work.optString("key").ifBlank { "ol-$page-$i" }
            val author = work.optJSONArray("authors")
                ?.optJSONObject(0)
                ?.optString("name")
                ?.ifBlank { "Open Library Author" }
                ?: "Open Library Author"
            val year = work.optInt("first_publish_year", 0)
            val subjects = work.optJSONArray("subject")?.let { arr ->
                (0 until minOf(3, arr.length())).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                    .joinToString(", ")
            }.orEmpty()
            val yearLabel = if (year > 0) "First published in $year." else ""
            val summary = buildString {
                append("Discovered via Open Library. ")
                if (yearLabel.isNotEmpty()) append("$yearLabel ")
                if (subjects.isNotEmpty()) append("Themes include $subjects.")
            }.trim()
            Story(
                id = "ol-${key.replace("/", "_")}",
                issue = 30 + page * 10 + i,
                level = "B2",
                minutesLabel = "3 MIN",
                durationSeconds = 180,
                title = title.take(70),
                summary = summary.take(220),
                paragraphs = listOf(
                    summary,
                    "Authored by $author. Reading summaries from classic literature helps you encounter formal vocabulary, historical context, and rich English phrasing.",
                    "Long-press any word on this page to see its meaning, Hindi/Hinglish translation, IPA pronunciation, and save it to your personal Word Library."
                ),
                author = author,
                source = "Open Library",
                category = category.takeIf { it != "All" } ?: "Classics",
                sourceUrl = "https://openlibrary.org$key"
            )
        }.take(4)
    }

    private fun httpGet(urlString: String, maxBytes: Int = 256_000): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SpeakX-Android/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.use { input ->
                val buf = ByteArray(4096)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toString("UTF-8")
            }
        } finally {
            conn.disconnect()
        }
    }
}
