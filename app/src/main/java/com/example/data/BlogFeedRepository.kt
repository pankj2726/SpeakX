package com.example.data

import android.content.Context
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class BlogPost(
    val id: String,
    val title: String,
    val author: String,
    val platform: String,
    val topic: String,
    val excerpt: String,
    val body: String,
    val readMinutes: Int,
    val url: String = "",
    val publishedLabel: String = "Today"
)

data class BlogFeedState(
    val posts: List<BlogPost> = emptyList(),
    val likedIds: Set<String> = emptySet(),
    val savedIds: Set<String> = emptySet(),
    val interestScores: Map<String, Int> = emptyMap(),
    val selectedFilter: String = "For You",
    val loading: Boolean = false,
    val notice: String? = null
)

/**
 * Social-media-styled Blogs & Articles feed from ad-free public sources:
 *  - Medium public RSS tag feeds (`english-learning`, `communication-skills`, `public-speaking`)
 *  - Dev.to public JSON API (`communication`, `writing`)
 *  - Curated Notion-style editorial guides offline fallback
 *
 * Tracks Likes, Saves, and Topic Interest Scores so the feed adapts to each learner's tastes.
 */
object BlogFeedRepository {
    private const val PREFS_NAME = "speakx_blog_feed_v1"
    private const val KEY_CACHE = "cached_posts"
    private const val KEY_LIKED = "liked_ids"
    private const val KEY_SAVED = "saved_ids"
    private const val KEY_INTERESTS = "interest_scores"
    private const val TIMEOUT_MS = 9_000

    val filters: List<String> = listOf("For You", "Saved", "Speaking", "Career", "Vocabulary", "Confidence", "Writing")

    val curatedGuides: List<BlogPost> = listOf(
        BlogPost(
            id = "guide-think-english",
            title = "How to Stop Translating in Your Head and Think Directly in English",
            author = "SpeakX Editorial",
            platform = "Notion Guide",
            topic = "Confidence",
            excerpt = "Most learners pause mid-sentence because they translate word-for-word. Start with three 60-second habits that train direct English reflexes.",
            body = "Translating every thought slows down conversation and creates unnecessary anxiety. Instead of memorizing isolated word lists, attach English directly to everyday moments.\n\n1. Narrate tiny actions: While making tea, think 'The water is boiling' instead of translating from your first language.\n\n2. Learn chunks, not single words: Save phrases like 'Could you clarify that?' or 'That makes total sense.' Your brain retrieves chunks twice as fast.\n\n3. Use the 3-second rule: If you forget the exact word, describe it simply ('the thing that holds papers') instead of freezing.\n\nWithin two weeks of practicing these habits for five minutes a day, you will notice shorter pauses and much calmer conversations.",
            readMinutes = 3,
            publishedLabel = "Guide"
        ),
        BlogPost(
            id = "guide-interview-open",
            title = "The 3-Part Formula for Answering 'Tell Me About Yourself' Naturally",
            author = "SpeakX Career Notes",
            platform = "Medium",
            topic = "Career",
            excerpt = "Avoid reciting your entire resume aloud. Use Present → Past → Future to sound focused, confident, and memorable in under 60 seconds.",
            body = "Strong interview openings sound like a clear story, not a checklist.\n\nStart with the Present: State what you do now and one strength you bring.\n\nAdd the Past: Mention one project or experience that proves your skill.\n\nClose with the Future: Connect your motivation directly to this role.\n\nExample: 'I'm currently a final-year student focusing on Android apps. Last semester, I led a three-person team to ship a campus tool used by 400 peers. Now I'm excited to bring that hands-on product focus to a growing engineering team.'",
            readMinutes = 4,
            publishedLabel = "Career"
        ),
        BlogPost(
            id = "guide-small-talk",
            title = "7 Warm Conversation Starters That Work Beyond 'How Are You?'",
            author = "SpeakX Community",
            platform = "Notion Guide",
            topic = "Speaking",
            excerpt = "Better opening questions unlock longer, more relaxed conversations with classmates, teammates, and new friends.",
            body = "Generic greetings get generic answers. Swap robotic openers for curious, low-pressure prompts:\n\n• 'What's been the highlight of your week so far?'\n• 'Are you working on anything interesting lately?'\n• 'Have you watched or read anything worth recommending?'\n• 'How did you end up getting into this field?'\n\nFollow up by echoing one detail they shared and asking a brief 'how' or 'what' question. Listening well instantly makes your English sound fluent.",
            readMinutes = 3,
            publishedLabel = "Speaking"
        ),
        BlogPost(
            id = "guide-crisp-writing",
            title = "Write Emails People Actually Want to Read: Cut 30% of Your Filler Words",
            author = "SpeakX Desk",
            platform = "Medium",
            topic = "Writing",
            excerpt = "Short, direct sentences beat complicated vocabulary every single time in modern workplace communication.",
            body = "Many learners believe long, formal words sound smarter. In reality, global teams prize clarity and respect for time.\n\nReplace 'Please find attached herewith the requested file for your kind perusal' with 'I've attached the file you requested.'\n\nReplace 'At your earliest convenience, kindly revert back' with 'Could you share your feedback by Thursday?'\n\nBefore hitting send, check two things: Is your main ask visible in the first two lines? Can you remove three unnecessary words from every sentence?",
            readMinutes = 3,
            publishedLabel = "Writing"
        ),
        BlogPost(
            id = "guide-vocab-memory",
            title = "Why Using One New Word Five Times Beats Reading a Hundred Flashcards",
            author = "SpeakX Learning Lab",
            platform = "Notion Guide",
            topic = "Vocabulary",
            excerpt = "Passive recognition feels like progress, but active speaking turns a fragile word into permanent fluency.",
            body = "Psychologists distinguish between recognition (understanding a word when you see it) and recall (reaching for it while speaking).\n\nWhen you save a new word from a blog or story, put it to work right away:\n\n• Say one true sentence about your own life using the word.\n• Drop it naturally into a Live AI conversation with Ananya or Kavya.\n• Write a short two-line journal note comparing it with a simpler synonym.\n\nDepth beats volume. Three lived words stay with you far longer than fifty forgotten flashcards.",
            readMinutes = 2,
            publishedLabel = "Memory"
        ),
        BlogPost(
            id = "guide-calm-voice",
            title = "Slowing Down Makes You Sound More Fluent — Not Less",
            author = "SpeakX Voice Coach",
            platform = "Medium",
            topic = "Confidence",
            excerpt = "Rushing hides your clarity and increases filler sounds like 'umm'. Pausing strategically signals calm authority.",
            body = "Notice how confident speakers in talks and podcasts use silence. A half-second pause before an important idea gives your listener time to catch up — and gives your brain time to choose the right verb.\n\nPractice reading one paragraph aloud at 85% of your normal speed. Land clearly on the stressed syllable of key words and keep linking words light. You will hear an immediate jump in natural rhythm.",
            readMinutes = 2,
            publishedLabel = "Speaking"
        )
    )

    fun loadLikedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_LIKED, emptySet()).orEmpty().toSet()

    fun loadSavedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SAVED, emptySet()).orEmpty().toSet()

    fun loadInterestScores(context: Context): Map<String, Int> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_INTERESTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.optInt(it, 0) }
        }.getOrDefault(emptyMap())
    }

    fun persistEngagement(
        context: Context,
        likedIds: Set<String>,
        savedIds: Set<String>,
        interestScores: Map<String, Int>
    ) {
        val obj = JSONObject().apply { interestScores.forEach { (k, v) -> put(k, v) } }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_LIKED, likedIds)
            .putStringSet(KEY_SAVED, savedIds)
            .putString(KEY_INTERESTS, obj.toString())
            .apply()
    }

    fun loadCachedPosts(context: Context, goals: Set<Goal>): List<BlogPost> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHE, null)
        val cached = if (!raw.isNullOrBlank()) parseCachedPosts(raw) else emptyList()
        val interest = loadInterestScores(context)
        return rankPosts((cached + curatedGuides).distinctBy { it.id }, goals, interest)
    }

    private fun saveCachedPosts(context: Context, posts: List<BlogPost>) {
        val arr = JSONArray()
        posts.take(30).forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("author", p.author)
                    .put("platform", p.platform)
                    .put("topic", p.topic)
                    .put("excerpt", p.excerpt)
                    .put("body", p.body)
                    .put("readMinutes", p.readMinutes)
                    .put("url", p.url)
                    .put("publishedLabel", p.publishedLabel)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_CACHE, arr.toString()).apply()
    }

    private fun parseCachedPosts(raw: String): List<BlogPost> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            BlogPost(
                id = o.optString("id"),
                title = title,
                author = o.optString("author", "Contributor"),
                platform = o.optString("platform", "Medium"),
                topic = o.optString("topic", "Speaking"),
                excerpt = o.optString("excerpt"),
                body = o.optString("body"),
                readMinutes = o.optInt("readMinutes", 3).coerceAtLeast(1),
                url = o.optString("url"),
                publishedLabel = o.optString("publishedLabel", "Recent")
            )
        }
    }.getOrDefault(emptyList())

    fun goalTopics(goals: Set<Goal>): Set<String> = buildSet {
        if (Goal.JOB_CAREER in goals) add("Career")
        if (Goal.STUDY_ABROAD in goals) add("Writing")
        if (Goal.CONFIDENCE in goals) { add("Confidence"); add("Speaking") }
        if (Goal.TRAVEL in goals) add("Speaking")
        if (Goal.OTHERS in goals) add("Vocabulary")
    }

    /** Ranks feed articles using user likes/saves interest weights + onboarding goals. */
    fun rankPosts(
        posts: List<BlogPost>,
        goals: Set<Goal>,
        interestScores: Map<String, Int>
    ): List<BlogPost> {
        val preferred = goalTopics(goals)
        return posts.sortedByDescending { post ->
            (interestScores[post.topic] ?: 0) * 3 +
                if (post.topic in preferred) 5 else 0
        }
    }

    suspend fun fetchFreshFeed(
        context: Context,
        goals: Set<Goal>
    ): Result<List<BlogPost>> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<BlogPost>()
        val mediumTag = when {
            Goal.JOB_CAREER in goals -> "communication-skills"
            Goal.CONFIDENCE in goals -> "public-speaking"
            else -> "english-learning"
        }

        val mediumErr = runCatching {
            val xml = httpGet("https://medium.com/feed/tag/$mediumTag")
            collected.addAll(parseMediumRss(xml, defaultTopic = topicFromTag(mediumTag)))
        }.exceptionOrNull()

        val devErr = runCatching {
            val tag = if (Goal.JOB_CAREER in goals || Goal.STUDY_ABROAD in goals) "career" else "writing"
            val json = httpGet("https://dev.to/api/articles?tag=$tag&per_page=8")
            collected.addAll(parseDevToArticles(json, defaultTopic = topicFromTag(tag)))
        }.exceptionOrNull()

        val interest = loadInterestScores(context)
        if (collected.isEmpty()) {
            return@withContext Result.failure(
                mediumErr ?: devErr ?: IllegalStateException("Could not reach blog feeds.")
            )
        }

        saveCachedPosts(context, collected)
        val merged = rankPosts((collected + curatedGuides).distinctBy { it.id }, goals, interest)
        Result.success(merged)
    }

    private fun topicFromTag(tag: String): String = when (tag.lowercase()) {
        "career", "communication-skills" -> "Career"
        "public-speaking" -> "Confidence"
        "writing" -> "Writing"
        "vocabulary" -> "Vocabulary"
        else -> "Speaking"
    }

    /** Pure-Kotlin Medium RSS XML parser. */
    fun parseMediumRss(xml: String, defaultTopic: String = "Speaking"): List<BlogPost> {
        val posts = mutableListOf<BlogPost>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var insideItem = false
        var tag = ""
        var title = ""
        var author = ""
        var link = ""
        var description = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && posts.size < 8) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.orEmpty()
                    if (tag == "item") {
                        insideItem = true
                        title = ""; author = ""; link = ""; description = ""
                    }
                }
                XmlPullParser.TEXT -> if (insideItem) {
                    val t = parser.text.orEmpty()
                    when (tag) {
                        "title" -> title += t
                        "creator", "dc:creator" -> author += t
                        "link" -> link += t
                        "description", "encoded", "content:encoded" -> if (description.length < 1800) description += t
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endName = parser.name.orEmpty()
                    if (endName == "item" && insideItem) {
                        insideItem = false
                        val cleanTitle = stripHtml(title).trim()
                        val cleanBody = stripHtml(description).trim()
                        if (cleanTitle.isNotEmpty()) {
                            val excerpt = cleanBody.take(190).ifBlank { "Read this practical article on Medium." }
                            posts.add(
                                BlogPost(
                                    id = "med-${link.hashCode().toUInt()}",
                                    title = cleanTitle.take(110),
                                    author = stripHtml(author).trim().ifBlank { "Medium Author" },
                                    platform = "Medium",
                                    topic = defaultTopic,
                                    excerpt = if (cleanBody.length > 190) "$excerpt…" else excerpt,
                                    body = cleanBody.ifBlank { excerpt },
                                    readMinutes = (cleanBody.split(Regex("\\s+")).size / 180).coerceIn(2, 8),
                                    url = link.trim(),
                                    publishedLabel = "Medium"
                                )
                            )
                        }
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        return posts
    }

    /** Pure-Kotlin Dev.to JSON parser. */
    fun parseDevToArticles(rawJson: String, defaultTopic: String = "Writing"): List<BlogPost> {
        val arr = JSONArray(rawJson)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val desc = o.optString("description").trim().ifBlank { "Practical communication tips for learners." }
            val user = o.optJSONObject("user")?.optString("name")?.ifBlank { "Community Writer" } ?: "Community Writer"
            val mins = o.optInt("reading_time_minutes", 3).coerceIn(1, 15)
            BlogPost(
                id = "dev-${o.optInt("id", i)}",
                title = title.take(110),
                author = user,
                platform = "DEV Community",
                topic = defaultTopic,
                excerpt = desc.take(200),
                body = "$desc\n\nTap 'Open full article' below to read the complete ad-free post on DEV.",
                readMinutes = mins,
                url = o.optString("url"),
                publishedLabel = "${mins}m read"
            )
        }.take(6)
    }

    private fun stripHtml(input: String): String =
        input.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")

    private fun httpGet(urlString: String): String {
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
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
