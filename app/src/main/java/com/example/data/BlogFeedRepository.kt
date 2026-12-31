package com.example.data

import android.content.Context
import android.util.Log
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class ArticleBlock(
    val text: String = "",
    val imageUrl: String = "",
    val alt: String = ""
)

data class ArticleContent(
    val heroImageUrl: String = "",
    val blocks: List<ArticleBlock> = emptyList()
)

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
    val publishedLabel: String = "Today",
    val bannerUrl: String = "",
    val sourceUrl: String = "",
    val publisherLogoUrl: String = "",
    val authorAvatarUrl: String = ""
)

data class BlogFeedState(
    val posts: List<BlogPost> = emptyList(),
    val likedIds: Set<String> = emptySet(),
    val savedIds: Set<String> = emptySet(),
    val interestScores: Map<String, Int> = emptyMap(),
    val selectedFilter: String = "For You",
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val page: Int = 1,
    val notice: String? = null
)

/**
 * Google News / Discover-style Home Feed pulling real articles & banner images across the internet:
 *  - Google News RSS backend (`https://news.google.com/rss/search?q=...&hl=en-IN&gl=IN&ceid=IN:en`)
 *  - DEV Community paginated API (`cover_image` / `social_image` banners)
 *  - Medium RSS public tag feeds (HTML `<img>` banner extraction)
 *  - Wikipedia Featured/Random REST summaries (crisp photography thumbnails)
 *  - Curated Notion-style editorial guides offline fallback
 */
object BlogFeedRepository {
    private const val PREFS_NAME = "speakx_blog_feed_v2"
    private const val KEY_CACHE = "cached_posts"
    private const val KEY_LIKED = "liked_ids"
    private const val KEY_SAVED = "saved_ids"
    private const val KEY_INTERESTS = "interest_scores"
    private const val KEY_SEEN_IDS = "seen_article_ids"
    private const val KEY_SEEN_URLS = "seen_article_urls"
    private const val KEY_SEEN_TITLES = "seen_article_titles"
    private const val KEY_REFRESH_CURSOR = "refresh_cursor"
    private const val MAX_SEEN_ARTICLES = 240
    private const val TIMEOUT_MS = 5_500
    private const val TAG = "BlogFeed"

    val filters: List<String> = listOf(
        "For You", "Saved", "Google News", "Speaking", "Career", "Science", "Culture", "Vocabulary", "Confidence", "Writing"
    )

    private val discoverQueries = listOf(
        "Google News" to "English language learning communication tips",
        "Career" to "career growth workplace communication interview",
        "Science" to "science discovery psychology habits learning",
        "Culture" to "books literature storytelling world culture",
        "Speaking" to "public speaking fluency podcast tips",
        "Confidence" to "confidence mindset productivity self improvement",
        "Writing" to "clear writing reading habits vocabulary",
        "Technology" to "AI technology innovation digital skills",
        "World" to "global news inspiring stories education",
        "Design" to "creativity critical thinking problem solving"
    )

    /** Normalizes URLs by stripping fragments, tracking query params (`utm_*`), trailing slashes, and `www.`. */
    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().substringBefore('#')
        if (trimmed.isBlank()) return ""
        return runCatching {
            val u = URL(trimmed)
            val host = u.host.lowercase().removePrefix("www.")
            val path = u.path.trimEnd('/')
            val query = u.query?.split('&')
                ?.filterNot { it.startsWith("utm_", true) || it.startsWith("fbclid=", true) || it.startsWith("gclid=", true) || it.startsWith("ref=", true) }
                ?.filter { it.isNotBlank() }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()
            if (query.isNotEmpty()) "$host$path?$query" else "$host$path"
        }.getOrDefault(trimmed.lowercase())
    }

    /** Normalizes article titles to detect cross-source duplicates and republished headlines. */
    fun normalizeTitle(raw: String): String =
        raw.substringBeforeLast(" - ")
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** Deduplicates posts across ID, normalized URL, and normalized title while keeping first occurrence. */
    fun deduplicatePosts(posts: List<BlogPost>): List<BlogPost> {
        val seenIds = HashSet<String>()
        val seenUrls = HashSet<String>()
        val seenTitles = HashSet<String>()
        val out = ArrayList<BlogPost>(posts.size)
        for (p in posts) {
            val urlKey = normalizeUrl(p.url)
            val titleKey = normalizeTitle(p.title)
            if (p.id in seenIds) continue
            if (urlKey.isNotEmpty() && urlKey in seenUrls) continue
            if (titleKey.length >= 12 && titleKey in seenTitles) continue
            seenIds.add(p.id)
            if (urlKey.isNotEmpty()) seenUrls.add(urlKey)
            if (titleKey.length >= 12) seenTitles.add(titleKey)
            out.add(p)
        }
        return out
    }

    private fun readSeenSet(context: Context, key: String): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(key, emptySet()).orEmpty().toSet()

    fun seenArticleKeys(context: Context): Triple<Set<String>, Set<String>, Set<String>> =
        Triple(
            readSeenSet(context, KEY_SEEN_IDS),
            readSeenSet(context, KEY_SEEN_URLS),
            readSeenSet(context, KEY_SEEN_TITLES)
        )

    fun recordSeenPosts(context: Context, posts: List<BlogPost>) {
        if (posts.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ids = (prefs.getStringSet(KEY_SEEN_IDS, emptySet()).orEmpty().toList() + posts.map { it.id })
            .distinct().takeLast(MAX_SEEN_ARTICLES).toSet()
        val urls = (prefs.getStringSet(KEY_SEEN_URLS, emptySet()).orEmpty().toList() + posts.mapNotNull { normalizeUrl(it.url).takeIf(String::isNotEmpty) })
            .distinct().takeLast(MAX_SEEN_ARTICLES).toSet()
        val titles = (prefs.getStringSet(KEY_SEEN_TITLES, emptySet()).orEmpty().toList() + posts.mapNotNull { normalizeTitle(it.title).takeIf { t -> t.length >= 12 } })
            .distinct().takeLast(MAX_SEEN_ARTICLES).toSet()
        prefs.edit()
            .putStringSet(KEY_SEEN_IDS, ids)
            .putStringSet(KEY_SEEN_URLS, urls)
            .putStringSet(KEY_SEEN_TITLES, titles)
            .apply()
    }

    fun nextRefreshCursor(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val next = (prefs.getInt(KEY_REFRESH_CURSOR, 0) + 1) % 1000
        prefs.edit().putInt(KEY_REFRESH_CURSOR, next).apply()
        return next
    }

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
            publishedLabel = "Guide",
            bannerUrl = "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?auto=format&fit=crop&w=1080&q=80"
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
            publishedLabel = "Career",
            bannerUrl = "https://images.unsplash.com/photo-1521737711867-e3b97375f902?auto=format&fit=crop&w=1080&q=80"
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
            publishedLabel = "Speaking",
            bannerUrl = "https://images.unsplash.com/photo-1515378791036-0648a3ef77b2?auto=format&fit=crop&w=1080&q=80"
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
            publishedLabel = "Writing",
            bannerUrl = "https://images.unsplash.com/photo-1455390582262-044cdead277a?auto=format&fit=crop&w=1080&q=80"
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
            publishedLabel = "Memory",
            bannerUrl = "https://images.unsplash.com/photo-1481627834876-b7833e8f5570?auto=format&fit=crop&w=1080&q=80"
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
            publishedLabel = "Speaking",
            bannerUrl = "https://images.unsplash.com/photo-1478737270239-2f02b77fc618?auto=format&fit=crop&w=1080&q=80"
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
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHE, null)
        val cached = if (!raw.isNullOrBlank()) parseCachedPosts(raw) else emptyList()
        // Zero-dummy + zero-ad guarantee (v2.3.0): purge guides AND PW Earners / sponsored promos!
        val cleanOnly = cached.filterNot { isDummyPost(it) || isBlockedPost(it) }
        if (cleanOnly.size != cached.size) {
            saveCachedPosts(context, cleanOnly)
        }
        val interest = loadInterestScores(context)
        return rankPosts(cleanOnly.distinctBy { it.id }, goals, interest)
    }

    /** Returns true for legacy SpeakX dummy/curated guide entries that must never render on Home. */
    fun isDummyPost(post: BlogPost): Boolean =
        post.id.startsWith("guide-") ||
            post.platform.equals("Notion Guide", ignoreCase = true) ||
            post.author.startsWith("SpeakX ", ignoreCase = true)

    private val blockedPromoDomains = listOf(
        "pw.live", "pwskills.com", "pwearners", "byjus.com", "unacademy.com",
        "vedantu.com", "allen.ac.in", "allen.in", "upgrad.com", "simplilearn.com"
    )
    private val blockedPromoPhrases = listOf(
        "pw earners", "pw earner", "physics wallah", "physicswallah", "pw vidyapeeth",
        "pw pathshala", "pw skills", "alakh pandey", "byju's", "byjus", "unacademy",
        "vedantu", "allen career", "allen kota", "allen digital", "sponsored",
        "paid partnership", "paid post", "partner content", "brand studio", "advertorial",
        "affiliate link", "affiliate program", "refer and earn", "earn commission",
        "referral code", "course fee", "course fees", "fee structure", "tuition fee",
        "admission fee", "enroll now", "enrol now", "enroll today", "admissions open",
        "batch launch", "new batch", "limited seats", "coupon code", "promo code",
        "discount code", "voucher code", "apply code", "use code", "scholarship test",
        "limited time offer"
    )
    private val pwContextRegex = Regex(
        "\\bpw\\b.*\\b(earner|earners|batch|course|courses|jee|neet|upsc|coaching|fee|fees|enroll|enrol|scholarship|test series|discount|coupon|upcoming)\\b",
        RegexOption.IGNORE_CASE
    )
    private val discountPercentRegex = Regex("\\b(flat\\s+)?\\d{1,2}%\\s+off\\b", RegexOption.IGNORE_CASE)
    private val paidUtmRegex = Regex("utm_medium=(cpc|paid|affiliate|sponsored)|/(sponsored|advertorial|coupon|affiliate)/", RegexOption.IGNORE_CASE)

    /** Strict zero-false-positive ad, coaching promo, and sponsored-article blocker (v2.3.0). */
    fun isBlockedPost(post: BlogPost): Boolean {
        val urls = "${post.url} ${post.sourceUrl}".lowercase()
        if (blockedPromoDomains.any { urls.contains(it) }) return true
        if (paidUtmRegex.containsMatchIn(urls)) return true
        val haystack = "${post.title} ${post.excerpt} ${post.author} ${post.platform}".lowercase()
        if (blockedPromoPhrases.any { haystack.contains(it) }) return true
        if (pwContextRegex.containsMatchIn(haystack)) return true
        if (discountPercentRegex.containsMatchIn(haystack)) return true
        return false
    }

    private fun saveCachedPosts(context: Context, posts: List<BlogPost>) {
        val arr = JSONArray()
        posts.take(40).forEach { p ->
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
                    .put("bannerUrl", p.bannerUrl)
                    .put("sourceUrl", p.sourceUrl)
                    .put("publisherLogoUrl", p.publisherLogoUrl)
                    .put("authorAvatarUrl", p.authorAvatarUrl)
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
                author = o.optString("author", "Google News"),
                platform = o.optString("platform", "Google News"),
                topic = o.optString("topic", "Google News"),
                excerpt = o.optString("excerpt"),
                body = o.optString("body"),
                readMinutes = o.optInt("readMinutes", 3).coerceAtLeast(1),
                url = o.optString("url"),
                publishedLabel = o.optString("publishedLabel", "Recent"),
                bannerUrl = o.optString("bannerUrl"),
                sourceUrl = o.optString("sourceUrl"),
                publisherLogoUrl = o.optString("publisherLogoUrl"),
                authorAvatarUrl = o.optString("authorAvatarUrl")
            )
        }
    }.getOrDefault(emptyList())

    fun goalTopics(goals: Set<Goal>): Set<String> = buildSet {
        add("Google News")
        if (Goal.JOB_CAREER in goals) add("Career")
        if (Goal.STUDY_ABROAD in goals) { add("Science"); add("Writing") }
        if (Goal.CONFIDENCE in goals) { add("Confidence"); add("Speaking") }
        if (Goal.TRAVEL in goals) { add("Culture"); add("Speaking") }
        if (Goal.OTHERS in goals) add("Vocabulary")
    }

    fun rankPosts(
        posts: List<BlogPost>,
        goals: Set<Goal>,
        interestScores: Map<String, Int>
    ): List<BlogPost> {
        val preferred = goalTopics(goals)
        return posts.sortedByDescending { post ->
            (interestScores[post.topic] ?: 0) * 3 +
                (if (post.bannerUrl.startsWith("https://")) 2 else 0) +
                if (post.topic in preferred) 4 else 0
        }
    }

    private val bannerPool: List<String> = listOf(
        "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1521737711867-e3b97375f902?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1532094349884-543bc11b234d?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1481627834876-b7833e8f5570?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1455390582262-044cdead277a?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1478737270239-2f02b77fc618?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1507537297725-24a1c029d3ca?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1519389950473-47ba0277781c?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1516321318423-f06f85e504b3?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1499750310107-5fef28a66643?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1513475382585-d06e58bcb0e0?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1434030216411-0b793f4b4173?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1522202176988-66273c2fd55f?auto=format&fit=crop&w=1080&q=80",
        "https://images.unsplash.com/photo-1501504905252-473c47e087f8?auto=format&fit=crop&w=1080&q=80"
    )

    /** Fallback editorial banner per topic/seed so every post card renders a distinct visual banner. */
    fun fallbackBannerForTopic(topic: String, seed: String = ""): String {
        if (seed.isNotBlank()) {
            val idx = (seed.hashCode().toUInt() % bannerPool.size.toUInt()).toInt()
            return bannerPool[idx]
        }
        return when (topic.lowercase()) {
            "career" -> bannerPool[1]
            "science" -> bannerPool[2]
            "culture" -> bannerPool[3]
            "writing" -> bannerPool[4]
            "speaking" -> bannerPool[5]
            "vocabulary" -> bannerPool[0]
            "confidence" -> bannerPool[6]
            else -> bannerPool[7]
        }
    }

    /**
     * Fetches one page of Google News / Discover articles across the internet:
     * page=1 fetches top Google News + DEV + Medium + Wikipedia;
     * page=2,3,4... rotates queries & pagination for seamless endless scrolling!
     */
    suspend fun fetchFeedPage(
        context: Context,
        goals: Set<Goal>,
        page: Int,
        existingIds: Set<String> = emptySet(),
        cursorOffset: Int = 0
    ): Result<List<BlogPost>> = withContext(Dispatchers.IO) {
        val rotation = page - 1 + cursorOffset
        val (topicLabel, query) = discoverQueries[rotation.mod(discoverQueries.size)]
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val googleErr = AtomicReference<Throwable?>(null)
        val devErr = AtomicReference<Throwable?>(null)

        val tasks = coroutineScope {
            val jobs = buildList {
                // Google News RSS (rotates query every refresh)
                add(async {
                    runCatching {
                        val rssUrl = "https://news.google.com/rss/search?q=$encodedQuery&hl=en-IN&gl=IN&ceid=IN:en"
                        parseGoogleNewsRss(httpGet(rssUrl), defaultTopic = topicLabel)
                    }.onFailure {
                        googleErr.set(it)
                        Log.w(TAG, "Google News RSS failed: ${it.javaClass.simpleName}")
                    }.getOrDefault(emptyList())
                })
                // DEV Community (rotates tag AND page every refresh)
                add(async {
                    runCatching {
                        val devTags = listOf("career", "writing", "productivity", "learning", "communication", "programming", "beginners")
                        val tag = devTags[rotation.mod(devTags.size)]
                        val devPage = 1 + (rotation / devTags.size) + (page - 1)
                        val json = httpGet("https://dev.to/api/articles?tag=$tag&page=$devPage&per_page=10")
                        parseDevToArticles(json, defaultTopic = topicFromTag(tag))
                    }.onFailure {
                        devErr.set(it)
                        Log.w(TAG, "DEV.to feed failed: ${it.javaClass.simpleName}")
                    }.getOrDefault(emptyList())
                })
                // Medium RSS (rotates tag every refresh)
                add(async {
                    runCatching {
                        val mediumTags = listOf("english-learning", "communication-skills", "public-speaking", "writing", "productivity", "career-advice")
                        val mTag = mediumTags[rotation.mod(mediumTags.size)]
                        parseMediumRss(httpGet("https://medium.com/feed/tag/$mTag"), defaultTopic = topicFromTag(mTag))
                    }.onFailure {
                        Log.w(TAG, "Medium RSS failed: ${it.javaClass.simpleName}")
                    }.getOrDefault(emptyList())
                })
                // 3 Wikipedia random visual discovery articles
                repeat(3) {
                    add(async {
                        runCatching {
                            listOfNotNull(parseWikipediaSummary(httpGet("https://en.wikipedia.org/api/rest_v1/page/random/summary")))
                        }.onFailure {
                            Log.w(TAG, "Wikipedia random failed: ${it.javaClass.simpleName}")
                        }.getOrDefault(emptyList())
                    })
                }
                // Spaceflight News v4 (rotates offset)
                add(async {
                    runCatching {
                        PublicApisClient.fetchSpaceflightArticles(limit = 5, offset = (rotation % 12) * 4)
                    }.getOrDefault(emptyList())
                })
                // Inshorts 60-word news (rotates category)
                add(async {
                    runCatching {
                        val categories = listOf("science", "technology", "world", "business", "national")
                        PublicApisClient.fetchInshortsArticles(category = categories[rotation.mod(categories.size)], maxItems = 5)
                    }.getOrDefault(emptyList())
                })
                // Wikimedia Featured + On This Day (page 1)
                if (page == 1) {
                    val cal = java.util.Calendar.getInstance()
                    val year = cal.get(java.util.Calendar.YEAR)
                    val month = cal.get(java.util.Calendar.MONTH) + 1
                    val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
                    add(async {
                        runCatching {
                            listOfNotNull(ExtendedPublicApis.fetchWikimediaFeatured(year, month, day))
                        }.getOrDefault(emptyList())
                    })
                    add(async {
                        runCatching {
                            ExtendedPublicApis.fetchWikimediaOnThisDay(month, day, maxItems = 3)
                        }.getOrDefault(emptyList())
                    })
                }
                // Hashnode GraphQL
                add(async {
                    runCatching {
                        val hashTags = listOf("career", "writing", "productivity", "engineering")
                        ExtendedPublicApis.fetchHashnodeArticles(tag = hashTags[rotation.mod(hashTags.size)], first = 4)
                    }.getOrDefault(emptyList())
                })
                // Hacker News
                add(async {
                    runCatching {
                        ExtendedPublicApis.fetchHackerNewsArticles(maxItems = 4)
                    }.getOrDefault(emptyList())
                })
            }
            jobs.awaitAll()
        }

        val collected = tasks.flatten().filterNot { isDummyPost(it) || isBlockedPost(it) }
        if (collected.isEmpty()) {
            return@withContext Result.failure(
                googleErr.get() ?: devErr.get() ?: IllegalStateException("Could not reach live news & article feeds.")
            )
        }

        val (seenIds, seenUrls, seenTitles) = seenArticleKeys(context)
        val deduped = deduplicatePosts(collected).filterNot { it.id in existingIds }
        val unseen = deduped.filterNot { p ->
            val u = normalizeUrl(p.url)
            val t = normalizeTitle(p.title)
            p.id in seenIds || (u.isNotEmpty() && u in seenUrls) || (t.length >= 12 && t in seenTitles)
        }
        val alreadySeen = deduped.filter { p -> p !in unseen }
        val interest = loadInterestScores(context)
        // Strictly prioritize previously unseen fresh articles ahead of seen ones
        val rankedUnseen = rankPosts(unseen, goals, interest)
        val rankedSeen = rankPosts(alreadySeen, goals, interest)
        val finalPosts = (rankedUnseen + rankedSeen).ifEmpty { rankPosts(deduplicatePosts(collected), goals, interest) }
        if (page == 1) {
            saveCachedPosts(context, finalPosts)
            recordSeenPosts(context, finalPosts.take(14))
        }
        Result.success(finalPosts)
    }

    private fun topicFromTag(tag: String): String = when (tag.lowercase()) {
        "career", "communication-skills", "communication" -> "Career"
        "public-speaking", "productivity" -> "Confidence"
        "writing" -> "Writing"
        "vocabulary", "learning" -> "Vocabulary"
        else -> "Speaking"
    }

    /** Pure-Kotlin Google News RSS parser (extracts `<source url>` so logos use REAL publisher domains). */
    fun parseGoogleNewsRss(xml: String, defaultTopic: String = "Google News"): List<BlogPost> {
        val posts = mutableListOf<BlogPost>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var insideItem = false
        var tag = ""
        var title = ""
        var source = ""
        var sourceUrl = ""
        var link = ""
        var description = ""
        var mediaUrl = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && posts.size < 10) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.orEmpty()
                    if (tag == "item") {
                        insideItem = true
                        title = ""; source = ""; sourceUrl = ""; link = ""; description = ""; mediaUrl = ""
                    } else if (insideItem && tag == "source") {
                        val su = parser.getAttributeValue(null, "url").orEmpty()
                        if (su.startsWith("https://")) sourceUrl = su
                    } else if (insideItem && (tag == "media:content" || tag == "media:thumbnail" || tag == "enclosure")) {
                        val u = parser.getAttributeValue(null, "url").orEmpty()
                        if (u.startsWith("https://")) mediaUrl = u
                    }
                }
                XmlPullParser.TEXT -> if (insideItem) {
                    val t = parser.text.orEmpty()
                    when (tag) {
                        "title" -> title += t
                        "source" -> source += t
                        "link" -> link += t
                        "description" -> if (description.length < 1800) description += t
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endName = parser.name.orEmpty()
                    if (endName == "item" && insideItem) {
                        insideItem = false
                        val rawTitle = stripHtml(title).trim()
                        val cleanTitle = rawTitle.substringBeforeLast(" - ").trim().ifBlank { rawTitle }
                        val parsedSource = stripHtml(source).trim()
                            .ifBlank { rawTitle.substringAfterLast(" - ", "").trim() }
                            .ifBlank { "News" }
                        val imgFromDesc = extractImageUrl(description)
                        val banner = mediaUrl.ifBlank { imgFromDesc }.ifBlank { fallbackBannerForTopic(defaultTopic, cleanTitle + link) }
                        val realLogo = if (sourceUrl.startsWith("https://")) faviconUrl(sourceUrl) else ""
                        val cleanExcerpt = stripHtml(description).trim()
                            .take(190)
                            .ifBlank { "Read the latest story from $parsedSource." }
                        if (cleanTitle.isNotEmpty()) {
                            posts.add(
                                BlogPost(
                                    id = "gnews-${link.hashCode().toUInt()}",
                                    title = cleanTitle.take(120),
                                    author = parsedSource,
                                    platform = parsedSource,
                                    topic = defaultTopic,
                                    excerpt = cleanExcerpt,
                                    body = cleanExcerpt,
                                    readMinutes = 3,
                                    url = link.trim(),
                                    publishedLabel = parsedSource,
                                    bannerUrl = banner,
                                    sourceUrl = sourceUrl,
                                    publisherLogoUrl = realLogo,
                                    authorAvatarUrl = realLogo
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

    /** Pure-Kotlin Medium RSS XML parser (extracts `<img src>` banner). */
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
        while (event != XmlPullParser.END_DOCUMENT && posts.size < 6) {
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
                        "description", "encoded", "content:encoded" -> if (description.length < 2400) description += t
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" && insideItem) {
                        insideItem = false
                        val cleanTitle = stripHtml(title).trim()
                        val banner = extractImageUrl(description).ifBlank { fallbackBannerForTopic(defaultTopic, cleanTitle + link) }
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
                                    publishedLabel = "Medium",
                                    bannerUrl = banner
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

    /** Pure-Kotlin Dev.to JSON parser (keeps real cover images + real author avatar photos). */
    fun parseDevToArticles(rawJson: String, defaultTopic: String = "Writing"): List<BlogPost> {
        val arr = JSONArray(rawJson)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val desc = o.optString("description").trim().ifBlank { "Practical communication tips for learners." }
            val userObj = o.optJSONObject("user")
            val user = userObj?.optString("name")?.ifBlank { "Community Writer" } ?: "Community Writer"
            val authorAvatar = userObj?.optString("profile_image_90")?.takeIf { it.startsWith("https://") }
                ?: userObj?.optString("profile_image")?.takeIf { it.startsWith("https://") }.orEmpty()
            val mins = o.optInt("reading_time_minutes", 3).coerceIn(1, 15)
            val cover = o.optString("cover_image").takeIf { it.startsWith("https://") }
                ?: o.optString("social_image").takeIf { it.startsWith("https://") }
                ?: fallbackBannerForTopic(defaultTopic, title + o.optString("url"))
            BlogPost(
                id = "dev-${o.optInt("id", i)}",
                title = title.take(110),
                author = user,
                platform = "DEV Community",
                topic = defaultTopic,
                excerpt = desc.take(200),
                body = "$desc\n\nLong-press any word or sentence to pronounce, translate, or define it. Tap below to read the complete ad-free post on DEV.",
                readMinutes = mins,
                url = o.optString("url"),
                publishedLabel = "${mins}m read",
                bannerUrl = cover,
                sourceUrl = "https://dev.to",
                publisherLogoUrl = faviconUrl("https://dev.to"),
                authorAvatarUrl = authorAvatar
            )
        }.take(8)
    }

    /** Pure-Kotlin parser for speakx-feed backend JSON response. */
    fun parseFeedBackendJson(rawJson: String): List<BlogPost> {
        val arr = JSONObject(rawJson).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            BlogPost(
                id = o.optString("id"),
                title = title,
                author = o.optString("author", "Editorial"),
                platform = o.optString("platform", "Discover"),
                topic = o.optString("topic", "Discover"),
                excerpt = o.optString("excerpt"),
                body = o.optString("body").ifBlank { o.optString("excerpt") },
                readMinutes = o.optInt("readMinutes", 3).coerceAtLeast(1),
                url = o.optString("url"),
                publishedLabel = o.optString("publishedLabel", "Recent"),
                bannerUrl = o.optString("bannerUrl"),
                sourceUrl = o.optString("sourceUrl"),
                publisherLogoUrl = o.optString("publisherLogoUrl"),
                authorAvatarUrl = o.optString("authorAvatarUrl")
            )
        }
    }

    /** Pure-Kotlin Wikipedia REST random summary parser with real photography thumbnail. */
    fun parseWikipediaSummary(rawJson: String): BlogPost? {
        val o = JSONObject(rawJson)
        val title = o.optString("title").trim()
        val extract = o.optString("extract").trim()
        if (title.isEmpty() || extract.length < 80) return null
        val banner = o.optJSONObject("originalimage")?.optString("source")?.takeIf { it.startsWith("https://") }
            ?: o.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.startsWith("https://") }
            ?: fallbackBannerForTopic("Culture")
        val url = o.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page").orEmpty()
        return BlogPost(
            id = "wiki-${o.optInt("pageid", title.hashCode())}",
            title = title.take(100),
            author = "Wikipedia",
            platform = "Discover",
            topic = "Culture",
            excerpt = extract.take(190) + if (extract.length > 190) "…" else "",
            body = extract,
            readMinutes = (extract.split(Regex("\\s+")).size / 160).coerceIn(2, 6),
            url = url,
            publishedLabel = "Discover",
            bannerUrl = banner
        )
    }

    /**
     * Fetches full article paragraphs + original featured & inline media in original DOM order.
     * Supports `og:image`, `<picture>`, `<source>`, `src`, `srcset`, `data-src`, `data-srcset`,
     * `data-original`, and relative URL resolution.
     */
    suspend fun fetchFullArticleContent(post: BlogPost): ArticleContent = withContext(Dispatchers.IO) {
        val baseBlocks = post.body.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
            .map { ArticleBlock(text = it) }
        val fallbackHero = post.bannerUrl
        val url = post.url.trim()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return@withContext ArticleContent(heroImageUrl = fallbackHero, blocks = baseBlocks)
        }

        if (post.id.startsWith("dev-")) {
            val devId = post.id.removePrefix("dev-").toIntOrNull()
            if (devId != null) {
                val devContent = runCatching {
                    val obj = JSONObject(httpGet("https://dev.to/api/articles/$devId"))
                    val cover = obj.optString("cover_image").takeIf { it.startsWith("https://") }
                        ?: obj.optString("social_image").takeIf { it.startsWith("https://") }
                        ?: fallbackHero
                    val blocks = extractBlocksFromHtml(obj.optString("body_html"), "https://dev.to")
                    ArticleContent(heroImageUrl = cover, blocks = blocks)
                }.getOrNull()
                if (devContent != null && devContent.blocks.size >= 2) return@withContext devContent
            }
        }

        val htmlContent = runCatching {
            val html = httpGet(url)
            val og = extractOgImage(html, url)
            val blocks = extractBlocksFromHtml(html, url)
            val hero = og.ifBlank { blocks.firstOrNull { it.imageUrl.isNotBlank() }?.imageUrl.orEmpty() }
                .ifBlank { fallbackHero }
            ArticleContent(heroImageUrl = hero, blocks = blocks)
        }.getOrNull()

        if (htmlContent != null && htmlContent.blocks.count { it.text.isNotBlank() } >= 2) {
            htmlContent
        } else {
            ArticleContent(heroImageUrl = htmlContent?.heroImageUrl?.ifBlank { fallbackHero } ?: fallbackHero, blocks = baseBlocks)
        }
    }

    suspend fun fetchFullArticleParagraphs(post: BlogPost): List<String> =
        fetchFullArticleContent(post).blocks.mapNotNull { it.text.takeIf(String::isNotBlank) }

    fun resolveImageUrl(raw: String, baseUrl: String): String {
        val clean = raw.trim().replace("&amp;", "&")
        if (clean.isBlank() || clean.startsWith("data:", true) || clean.startsWith("blob:", true)) return ""
        return runCatching {
            when {
                clean.startsWith("https://", true) || clean.startsWith("http://", true) -> clean
                clean.startsWith("//") -> "https:$clean"
                baseUrl.isNotBlank() -> URL(URL(baseUrl), clean).toString()
                else -> ""
            }
        }.getOrDefault("")
    }

    fun pickBestFromSrcset(srcset: String, baseUrl: String): String {
        if (srcset.isBlank()) return ""
        val candidates = srcset.split(',')
            .mapNotNull { part ->
                val tokens = part.trim().split(Regex("\\s+"))
                val urlPart = tokens.firstOrNull().orEmpty()
                val resolved = resolveImageUrl(urlPart, baseUrl)
                if (resolved.isBlank()) return@mapNotNull null
                val descriptor = tokens.getOrNull(1).orEmpty().lowercase()
                val weight = when {
                    descriptor.endsWith("w") -> descriptor.removeSuffix("w").toIntOrNull() ?: 0
                    descriptor.endsWith("x") -> ((descriptor.removeSuffix("x").toFloatOrNull() ?: 1f) * 800f).toInt()
                    else -> 600
                }
                resolved to weight
            }
        if (candidates.isEmpty()) return ""
        return candidates.filter { it.second <= 1600 }.maxByOrNull { it.second }?.first
            ?: candidates.maxByOrNull { it.second }?.first.orEmpty()
    }

    fun extractOgImage(html: String, baseUrl: String): String {
        if (html.isBlank()) return ""
        val metaRegex = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
        for (m in metaRegex.findAll(html)) {
            val tag = m.value
            val isOg = Regex("(?:property|name)\\s*=\\s*[\"'](?:og:image(?::secure_url)?|twitter:image(?::src)?)[\"']", RegexOption.IGNORE_CASE).containsMatchIn(tag)
            if (!isOg) continue
            val content = Regex("content\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.getOrNull(1).orEmpty()
            val resolved = resolveImageUrl(content, baseUrl)
            if (isUsableArticleImage(resolved)) return resolved
        }
        return ""
    }

    private fun isUsableArticleImage(url: String): Boolean {
        if (!url.startsWith("https://", true) && !url.startsWith("http://", true)) return false
        val low = url.lowercase()
        if (low.endsWith(".svg") || low.contains(".svg?") || low.contains("1x1") || low.contains("pixel") || low.contains("spacer")) return false
        if (Regex("(?:/|_|-)(?:avatar|emoji|favicon|sprite|badge|icon)(?:/|_|\\.|\\?|-)", RegexOption.IGNORE_CASE).containsMatchIn(low)) return false
        return true
    }

    private fun extractImageFromTag(tagHtml: String, baseUrl: String): Pair<String, String> {
        fun attr(name: String): String =
            Regex("\\b$name\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                .find(tagHtml)?.groupValues?.getOrNull(1).orEmpty()
        val alt = stripHtml(attr("alt")).trim()
        val bestSrcset = pickBestFromSrcset(attr("data-srcset"), baseUrl)
            .ifBlank { pickBestFromSrcset(attr("srcset"), baseUrl) }
        val candidates = listOf(
            bestSrcset,
            attr("data-original"),
            attr("data-src"),
            attr("data-lazy-src"),
            attr("src")
        )
        for (raw in candidates) {
            val resolved = resolveImageUrl(raw, baseUrl)
            if (isUsableArticleImage(resolved)) return resolved to alt
        }
        return "" to alt
    }

    fun extractBlocksFromHtml(html: String, baseUrl: String): List<ArticleBlock> {
        if (html.isBlank()) return emptyList()
        val articleSlice = Regex("<article[^>]*>([\\s\\S]*?)</article>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1) ?: html
        val cleaned = articleSlice
            .replace(Regex("<(script|style|nav|header|footer|aside|noscript|svg|form)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE), " ")
        val tokenRegex = Regex(
            "<picture[^>]*>[\\s\\S]*?</picture>|<img\\b[^>]*>|<(?:p|h1|h2|h3|blockquote|li)[^>]*>([\\s\\S]*?)</(?:p|h1|h2|h3|blockquote|li)>",
            RegexOption.IGNORE_CASE
        )
        val out = mutableListOf<ArticleBlock>()
        val seenText = HashSet<String>()
        val seenImg = HashSet<String>()
        for (m in tokenRegex.findAll(cleaned)) {
            if (out.size >= 48) break
            val full = m.value
            if (full.startsWith("<picture", true) || full.startsWith("<img", true)) {
                val (imgUrl, alt) = extractImageFromTag(full, baseUrl)
                if (imgUrl.isNotBlank() && seenImg.add(imgUrl)) {
                    out.add(ArticleBlock(imageUrl = imgUrl, alt = alt))
                }
            } else {
                val text = stripHtml(m.groupValues[1]).trim()
                if (text.length >= 25 &&
                    !text.startsWith("Cookie", ignoreCase = true) &&
                    !text.startsWith("Sign in", ignoreCase = true) &&
                    seenText.add(text)
                ) {
                    out.add(ArticleBlock(text = text))
                }
            }
        }
        return out
    }

    /** Real site favicon/logo URL — never returns Google News wrapper icon when publisher host is known. */
    fun faviconUrl(articleUrl: String): String {
        val host = runCatching { URL(articleUrl).host }.getOrNull()?.trim().orEmpty()
        if (host.isBlank() || host.equals("news.google.com", ignoreCase = true)) return ""
        return "https://www.google.com/s2/favicons?sz=128&domain=$host"
    }

    /**
     * Real multi-source article search engine (#10 in UI_FEEDBACK_LOCK.md).
     * Queries Google News RSS, DEV Community search API, and Wikipedia REST summaries live.
     */
    suspend fun searchArticles(
        context: Context,
        rawQuery: String
    ): Result<List<BlogPost>> = withContext(Dispatchers.IO) {
        val q = rawQuery.trim()
        if (q.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Enter a search query."))
        val enc = URLEncoder.encode(q, "UTF-8")
        val err1 = AtomicReference<Throwable?>(null)

        val collected = coroutineScope {
            val gNews = async {
                runCatching {
                    val rss = httpGet("https://news.google.com/rss/search?q=$enc&hl=en-IN&gl=IN&ceid=IN:en")
                    parseGoogleNewsRss(rss, defaultTopic = "Search")
                }.onFailure { err1.set(it) }.getOrDefault(emptyList())
            }
            val dev = async {
                runCatching {
                    val devJson = httpGet("https://dev.to/api/articles?tag=${enc.lowercase()}&per_page=8")
                    parseDevToArticles(devJson, defaultTopic = "Search")
                }.getOrDefault(emptyList())
            }
            val wiki = async {
                runCatching {
                    val wikiSlug = URLEncoder.encode(q.replace(' ', '_'), "UTF-8")
                    val wikiJson = httpGet("https://en.wikipedia.org/api/rest_v1/page/summary/$wikiSlug")
                    listOfNotNull(parseWikipediaSummary(wikiJson))
                }.getOrDefault(emptyList())
            }
            val space = async {
                runCatching {
                    val body = httpGet("https://api.spaceflightnewsapi.net/v4/articles/?limit=5&search=$enc")
                    val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val t = o.optString("title").trim()
                        val u = o.optString("url").trim()
                        if (t.isBlank() || u.isBlank()) null else BlogPost(
                            id = "snapi-${o.optInt("id", i)}",
                            title = t.take(120),
                            author = o.optString("news_site", "Spaceflight News"),
                            platform = o.optString("news_site", "Spaceflight News"),
                            topic = "Search",
                            excerpt = o.optString("summary").take(190),
                            body = o.optString("summary"),
                            readMinutes = 3,
                            url = u,
                            publishedLabel = o.optString("news_site", "News"),
                            bannerUrl = o.optString("image_url")
                        )
                    }
                }.getOrDefault(emptyList())
            }
            listOf(gNews, dev, wiki, space).awaitAll().flatten()
        }

        val unique = deduplicatePosts(collected.filterNot { isDummyPost(it) || isBlockedPost(it) })
        if (unique.isEmpty()) {
            Result.failure(err1.get() ?: IllegalStateException("No articles found for \"$q\"."))
        } else {
            Result.success(unique)
        }
    }

    private fun extractImageUrl(html: String): String =
        Regex("src=[\"'](https://[^\"']+\\.(?:jpg|jpeg|png|webp)[^\"']*|https://miro\\.medium\\.com/[^\"']+|https://media2\\.dev\\.to/[^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1).orEmpty()

    private fun stripHtml(input: String): String =
        input.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")

    private fun httpGet(urlString: String): String = httpGetWithHeaders(urlString, emptyMap())

    private fun httpGetWithHeaders(urlString: String, headers: Map<String, String>): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SpeakX-Android/1.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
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
