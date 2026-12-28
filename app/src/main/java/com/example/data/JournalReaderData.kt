package com.example.data

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ReaderLine(
    val en: String,
    val hi: String,
    val hinglish: String,
    val vocabWord: String,
    val meaningHi: String,
    val pronunciation: String
)

data class StoryQuizContent(
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanationHi: String = ""
)

data class JournalStory(
    val id: String,
    val title: String,
    val category: String,
    @DrawableRes val artRes: Int,
    val pastelHex: Long,
    val lines: List<ReaderLine>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizAnswerIndex: Int,
    val sourceUrl: String = "",
    val sourceLabel: String = "",
    val isWebArticle: Boolean = false,
    val imageUrl: String = ""
) {
    val pastelColor: Color get() = Color(pastelHex)
    val readMinutes: Int
        get() = maxOf(1, (lines.sumOf { it.en.split(Regex("\\s+")).size } + 179) / 180)
}

data class ReaderHighlight(
    val key: String,
    val storyId: String,
    val lineIndex: Int,
    val colorIndex: Int,
    val note: String,
    val sentence: String,
    val storyTitle: String,
    val translationHi: String = ""
)

/**
 * Free zero-key HTTPS EN -> HI sentence translator powered by MyMemory
 * (exact endpoint used in `SpeakX-Line-Art (1).html`), with in-memory caching.
 */
object JournalTranslator {
    private val cache = ConcurrentHashMap<String, String>()

    fun cacheHindi(text: String, hindi: String) { cache[text.trim()] = hindi }

    fun cached(text: String): String? = cache[text.trim()]

    // Keep each public translation request below the provider's byte limit.
    internal fun chunks(text: String): List<String> {
        val result = mutableListOf<String>()
        val part = StringBuilder()
        var bytes = 0
        for (word in text.trim().split(Regex("\\s+"))) {
            val size = word.toByteArray().size
            require(size <= 450)
            if (bytes + 1 + size > 450 && part.isNotEmpty()) {
                result.add(part.toString())
                part.clear()
                bytes = 0
            }
            if (part.isNotEmpty()) { part.append(' '); bytes++ }
            part.append(word)
            bytes += size
        }
        if (part.isNotEmpty()) result.add(part.toString())
        return result
    }

    suspend fun translateEnToHi(text: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Empty text"))
        cache[clean]?.let { return@withContext Result.success(it) }
        runCatching {
            val translated = chunks(clean).map {
                coroutineContext.ensureActive()
                requestChunk(it)
            }.joinToString(" ")
            cacheHindi(clean, translated)
            translated
        }
    }

    private fun requestChunk(clean: String): String {
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = URL("https://api.mymemory.translated.net/get?langpair=en%7Chi&q=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try {
            val code = conn.responseCode
            check(code in 200..299) { "HTTP $code" }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val status = json.optInt("responseStatus", 0)
            val translated = json.optJSONObject("responseData")?.optString("translatedText").orEmpty().trim()
            check(status == 200 && translated.isNotBlank()) { "Translation unavailable" }
            return translated
        } finally {
            conn.disconnect()
        }
    }
}

data class ReaderPreferences(
    val themeMode: String = "Paper",   // "Paper" | "Sepia" | "Night"
    val nightOverride: String? = null,
    val textSizeSp: Int = 21,          // 18 | 21 | 24 | 27
    val voiceSpeed: Float = 1.0f,      // 0.75 | 1.0 | 1.25
    val showTranslations: Boolean = false,
    val accent: String = "India",      // "India" | "UK" | "US"
    val tutorHelpAfterArticle: Boolean = true
)

/**
 * Built-in 6 original bilingual stories from `SpeakX-Line-Art (1).html` (`storiesX`).
 * Zero placeholder filler: full Hindi + Hinglish translations, key vocabulary, phonetic guides, and quick checks.
 */
object JournalStories {
    val all: List<JournalStory> = listOf(
        JournalStory(
            id = "story-small-pause",
            title = "A small pause can change a conversation",
            category = "Everyday English",
            artRes = R.drawable.ill_ch_speaking_pronunciation,
            pastelHex = 0xFFFAE1D6,
            lines = listOf(
                ReaderLine("On my first day at work, I tried to answer every question immediately.", "काम के पहले दिन मैंने हर सवाल का जवाब तुरंत देने की कोशिश की।", "Job के पहले दिन मैंने हर question का answer तुरंत देने की कोशिश की।", "immediately", "तुरंत", "ih-MEE-dee-uht-lee"),
                ReaderLine("I was afraid that a pause would make me sound unsure.", "मुझे डर था कि रुकने से लगेगा कि मुझे खुद पर भरोसा नहीं है।", "मुझे डर था कि pause लेने से मैं unsure लगूँगा।", "pause", "थोड़ी देर रुकना", "pawz"),
                ReaderLine("Then I noticed how my manager handled a difficult question.", "फिर मैंने देखा कि मेरी मैनेजर ने एक मुश्किल सवाल कैसे संभाला।", "फिर मैंने notice किया कि मेरी manager ने एक tough question कैसे handle किया।", "noticed", "ध्यान दिया", "NOH-tist"),
                ReaderLine("She took a breath and said, “Let me think about that.”", "उन्होंने साँस ली और कहा, “मुझे इस पर सोचने दीजिए।”", "उन्होंने एक breath ली और कहा, “मुझे इस पर सोचने दीजिए।”", "breath", "साँस", "breth"),
                ReaderLine("Nobody rushed her.", "किसी ने उनसे जल्दी करने को नहीं कहा।", "किसी ने उन्हें rush नहीं किया।", "rushed", "जल्दी करने को कहा", "rusht"),
                ReaderLine("The next day, I tried the same phrase.", "अगले दिन मैंने भी वही वाक्य इस्तेमाल किया।", "Next day मैंने भी वही phrase try किया।", "phrase", "वाक्यांश", "frayz"),
                ReaderLine("Those few seconds gave me time to choose the right words.", "उन कुछ पलों में मुझे सही शब्द चुनने का समय मिला।", "उन कुछ seconds में मुझे सही words चुनने का time मिला।", "choose", "चुनना", "chooz")
            ),
            quizQuestion = "Why did the speaker pause?",
            quizOptions = listOf("To choose the right words", "To avoid the question"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-ask-help",
            title = "A better way to ask for help",
            category = "At work",
            artRes = R.drawable.ill_ch_workplace_interviews_fluency,
            pastelHex = 0xFFD8E9F8,
            lines = listOf(
                ReaderLine("Asha was stuck on the last page of a report.", "आशा एक रिपोर्ट के आखिरी पन्ने पर अटक गई थी।", "आशा report के last page पर अटक गई थी।", "stuck", "अटका हुआ", "stuk"),
                ReaderLine("She almost wrote, “Can you help me?”", "वह लिखने ही वाली थी, “क्या आप मेरी मदद कर सकते हैं?”", "वह almost लिख चुकी थी, “क्या आप help कर सकते हैं?”", "almost", "लगभग", "AWL-mohst"),
                ReaderLine("Instead, she made a specific request.", "इसके बजाय उसने साफ़ बताया कि उसे क्या चाहिए।", "उसने एक specific request की।", "specific", "स्पष्ट और सटीक", "spuh-SIF-ik"),
                ReaderLine("“Could you check the figures on page six before lunch?”", "“क्या आप दोपहर के खाने से पहले छठे पन्ने के आँकड़े जाँच सकते हैं?”", "“Lunch से पहले page six के figures check कर सकते हैं?”", "figures", "आँकड़े", "FIG-yuhz"),
                ReaderLine("Her colleague knew exactly what to do.", "उनके सहकर्मी को ठीक से समझ आ गया कि क्या करना है।", "उनके colleague को exactly समझ आ गया कि क्या करना है।", "colleague", "सहकर्मी", "KOL-eeg")
            ),
            quizQuestion = "Which detail made the request clearer?",
            quizOptions = listOf("The colour of the cover", "The page number"),
            quizAnswerIndex = 1
        ),
        JournalStory(
            id = "story-book-train",
            title = "The book that travelled by train",
            category = "Short stories",
            artRes = R.drawable.ill_lib_books,
            pastelHex = 0xFFFFEFBB,
            lines = listOf(
                ReaderLine("I found a thin book on the seat beside me.", "मेरे पास वाली सीट पर मुझे एक पतली किताब मिली।", "मेरी बगल वाली seat पर एक thin book मिली।", "beside", "बगल में", "bih-SYDE"),
                ReaderLine("There was a note inside the cover.", "किताब के आवरण के अंदर एक पर्ची थी।", "Cover के अंदर एक note था।", "inside", "अंदर", "in-SYDE"),
                ReaderLine("“Read one chapter and leave me on the next train.”", "“एक अध्याय पढ़ो और मुझे अगली ट्रेन में छोड़ दो।”", "“एक chapter पढ़ो और मुझे next train में छोड़ दो।”", "chapter", "अध्याय", "CHAP-tuh"),
                ReaderLine("At Jaipur, I added the date beneath six other names.", "जयपुर में मैंने छह और नामों के नीचे तारीख लिख दी।", "Jaipur में मैंने छह names के नीचे date लिखी।", "beneath", "नीचे", "bih-NEETH"),
                ReaderLine("I still wonder where that book is today.", "मैं आज भी सोचता हूँ कि वह किताब कहाँ होगी।", "मैं अभी भी सोचता हूँ कि वो book आज कहाँ होगी।", "wonder", "सोचना या जानना चाहना", "WUN-duh")
            ),
            quizQuestion = "Where was the note?",
            quizOptions = listOf("Inside the cover", "Under the seat"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-break-ice",
            title = "When “break the ice” has nothing to do with winter",
            category = "Expressions",
            artRes = R.drawable.ill_ch_idioms_slangs_expressions,
            pastelHex = 0xFFE8DEF7,
            lines = listOf(
                ReaderLine("At our first meeting, nobody spoke.", "हमारी पहली बैठक में कोई नहीं बोला।", "हमारी first meeting में कोई नहीं बोला।", "meeting", "बैठक", "MEE-ting"),
                ReaderLine("Then Ravi asked everyone about their favourite snack.", "फिर रवि ने सबसे उनके पसंदीदा नाश्ते के बारे में पूछा।", "फिर रवि ने सबका favourite snack पूछा।", "favourite", "पसंदीदा", "FAY-vrit"),
                ReaderLine("A lively debate about samosas began.", "समोसों पर ज़ोरदार बहस शुरू हो गई।", "समोसों पर एक lively debate शुरू हो गई।", "debate", "बहस", "dih-BAYT"),
                ReaderLine("That simple question helped break the ice.", "उस आसान सवाल से सबकी झिझक दूर हो गई।", "उस simple question ने सबकी झिझक दूर कर दी।", "break the ice", "बातचीत की झिझक दूर करना", "brayk thee ice"),
                ReaderLine("Try it with someone new this week.", "इस हफ़्ते किसी नए व्यक्ति से यह आज़माएँ।", "इस week किसी नए व्यक्ति के साथ try करें।", "try", "आज़माना", "try")
            ),
            quizQuestion = "What changed after Ravi spoke?",
            quizOptions = listOf("The room got cold", "People started talking"),
            quizAnswerIndex = 1
        ),
        JournalStory(
            id = "story-word-stress",
            title = "Listen for the word that carries the meaning",
            category = "Pronunciation",
            artRes = R.drawable.ill_lib_listening,
            pastelHex = 0xFFD8EEE8,
            lines = listOf(
                ReaderLine("Say this sentence aloud.", "यह वाक्य ज़ोर से बोलिए।", "यह sentence ज़ोर से बोलिए।", "aloud", "ज़ोर से", "uh-LOUD"),
                ReaderLine("“I wanted the green bag.”", "“मुझे हरा बैग चाहिए था।”", "“मुझे green bag चाहिए था।”", "wanted", "चाहिए था", "WON-tid"),
                ReaderLine("Stress the word green to correct the colour.", "रंग सुधारने के लिए ग्रीन शब्द पर ज़ोर दें।", "Colour correct करने के लिए green पर stress दें।", "stress", "ज़ोर देना", "stress"),
                ReaderLine("Now emphasise bag instead.", "अब उसकी जगह बैग पर ज़ोर दें।", "अब bag पर emphasis दें।", "emphasise", "ज़ोर देना", "EM-fuh-size"),
                ReaderLine("The words stay the same, but the message changes.", "शब्द वही रहते हैं, पर संदेश बदल जाता है।", "Words वही हैं लेकिन message बदल जाता है।", "message", "संदेश", "MES-ij")
            ),
            quizQuestion = "Which word corrects the colour?",
            quizOptions = listOf("Green", "Bag"),
            quizAnswerIndex = 0
        ),
        JournalStory(
            id = "story-plan-promise",
            title = "The difference between a plan and a promise",
            category = "Everyday English",
            artRes = R.drawable.ill_ch_future_tense_mastery,
            pastelHex = 0xFFF6DFE9,
            lines = listOf(
                ReaderLine("On Friday, I made a plan to call my sister.", "शुक्रवार को मैंने अपनी बहन को फ़ोन करने की योजना बनाई।", "Friday को मैंने अपनी बहन को call करने का plan बनाया।", "plan", "योजना", "plan"),
                ReaderLine("“I am going to call her on Sunday,” I told my friend.", "मैंने अपने दोस्त से कहा, “मैं रविवार को उसे फ़ोन करूँगा।”", "मैंने अपने friend से कहा, “Sunday को उसे call करूँगा।”", "Sunday", "रविवार", "SUN-day"),
                ReaderLine("That evening my sister sent a worried message.", "उस शाम मेरी बहन ने चिंता भरा संदेश भेजा।", "उस evening मेरी बहन ने worried message भेजा।", "worried", "चिंतित", "WUH-reed"),
                ReaderLine("“I will call you tonight,” I replied.", "मैंने जवाब दिया, “मैं तुम्हें आज रात फ़ोन करूँगा।”", "मैंने reply किया, “आज रात call करूँगा।”", "tonight", "आज रात", "tuh-NYTE"),
                ReaderLine("This time I was making a promise.", "इस बार मैं वादा कर रहा था।", "इस बार मैं promise कर रहा था।", "promise", "वादा", "PROM-is")
            ),
            quizQuestion = "When did the speaker promise to call?",
            quizOptions = listOf("On Sunday", "That night"),
            quizAnswerIndex = 1
        )
    )

    fun byId(id: String): JournalStory? = all.firstOrNull { it.id == id }

    /** Converts a live `BlogPost` from `BlogFeedRepository` into a `JournalStory` for full Reading Mode. */
    fun fromBlogPost(post: BlogPost, paragraphs: List<String>? = null): JournalStory {
        val rawParas = (paragraphs?.takeIf { it.isNotEmpty() }
            ?: post.body.split("\n\n").filter { it.isNotBlank() }
            .ifEmpty { listOf(post.excerpt.ifBlank { post.title }) })
        val lines = rawParas.map { text ->
            val word = Regex("[A-Za-z]{5,}").find(text)?.value
                ?: text.split(Regex("\\s+")).firstOrNull().orEmpty().trim(',', '.', '!', '?')
            ReaderLine(
                en = text.trim(),
                hi = "",
                hinglish = "",
                vocabWord = word,
                meaningHi = "",
                pronunciation = ""
            )
        }
        val artFallback = when ((post.topic.hashCode() and 0x7FFFFFFF) % 6) {
            0 -> R.drawable.ill_ch_workplace_interviews_fluency
            1 -> R.drawable.ill_lib_books
            2 -> R.drawable.ill_lib_listening
            3 -> R.drawable.ill_lib_dictionary
            4 -> R.drawable.ill_prof_learning_preferences
            else -> R.drawable.ill_game_speaking_challenge
        }
        return JournalStory(
            id = "web-${post.id}",
            title = post.title,
            category = post.platform.ifBlank { post.topic },
            artRes = artFallback,
            pastelHex = listOf(0xFFFFE6A8, 0xFFDCEDFC, 0xFFFBDACE, 0xFFD8F0E3, 0xFFEAE2FD)[(post.id.hashCode() and 0x7FFFFFFF) % 5],
            lines = lines,
            quizQuestion = "",
            quizOptions = emptyList(),
            quizAnswerIndex = 0,
            sourceUrl = post.url,
            sourceLabel = post.platform.ifBlank { post.author },
            isWebArticle = true,
            imageUrl = post.bannerUrl
        )
    }
}

/** Persistent SharedPreferences store for the Reading Studio & Journal preferences. */
class JournalReaderStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Save a reading snapshot for web articles, books, and Gemini-generated stories.
    fun keep(story: JournalStory) {
        if (!story.isWebArticle && !story.id.startsWith("book-") && !story.id.startsWith("ai-")) return
        val richLines = JSONArray().apply {
            story.lines.forEach { l ->
                put(
                    JSONObject()
                        .put("en", l.en)
                        .put("hi", l.hi)
                        .put("hinglish", l.hinglish)
                        .put("vocabWord", l.vocabWord)
                        .put("meaningHi", l.meaningHi)
                        .put("pronunciation", l.pronunciation)
                )
            }
        }
        val data = JSONObject()
            .put("title", story.title)
            .put("category", story.category)
            .put("url", story.sourceUrl)
            .put("sourceLabel", story.sourceLabel)
            .put("quizQuestion", story.quizQuestion)
            .put("quizOptions", JSONArray(story.quizOptions))
            .put("quizAnswerIndex", story.quizAnswerIndex)
            .put("lines", JSONArray(story.lines.map { it.en }))
            .put("richLines", richLines)
        prefs.edit().putString("snapshot:${story.id}", data.toString()).apply()
        if (story.id.startsWith("ai-")) {
            val ids = (prefs.getStringSet(KEY_AI_STORIES, emptySet()).orEmpty() + story.id).toSet()
            prefs.edit().putStringSet(KEY_AI_STORIES, ids).apply()
        }
    }

    fun aiStories(): List<JournalStory> =
        prefs.getStringSet(KEY_AI_STORIES, emptySet()).orEmpty()
            .mapNotNull(::resolve)
            .reversed()

    fun resolve(id: String): JournalStory? {
        JournalStories.byId(id)?.let { return it }
        val encoded = prefs.getString("snapshot:$id", null) ?: return null
        return runCatching {
            val data = JSONObject(encoded)
            val rich = data.optJSONArray("richLines")
            val lines = if (rich != null && rich.length() > 0) {
                (0 until rich.length()).mapNotNull { i ->
                    val o = rich.optJSONObject(i) ?: return@mapNotNull null
                    val en = o.optString("en").trim()
                    if (en.isBlank()) null else ReaderLine(
                        en = en,
                        hi = o.optString("hi"),
                        hinglish = o.optString("hinglish"),
                        vocabWord = o.optString("vocabWord"),
                        meaningHi = o.optString("meaningHi"),
                        pronunciation = o.optString("pronunciation")
                    )
                }
            } else {
                val values = data.getJSONArray("lines")
                List(values.length()) { idx ->
                    val text = values.getString(idx)
                    ReaderLine(text, "", "", Regex("[A-Za-z]{5,}").find(text)?.value.orEmpty(), "", "")
                }
            }
            if (lines.isEmpty()) return@runCatching null
            val qOptsArr = data.optJSONArray("quizOptions")
            val qOpts = if (qOptsArr != null) (0 until qOptsArr.length()).map { qOptsArr.optString(it) }.filter { it.isNotBlank() } else emptyList()
            val cat = data.getString("category")
            JournalStory(
                id = id,
                title = data.getString("title"),
                category = cat,
                artRes = if (id.startsWith("book-") || id.startsWith("ai-")) R.drawable.ill_lib_books else R.drawable.ill_ch_workplace_interviews_fluency,
                pastelHex = listOf(0xFFFAE1D6, 0xFFD8E9F8, 0xFFFFEFBB, 0xFFE8DEF7, 0xFFD8EEE8)[(id.hashCode() and 0x7FFFFFFF) % 5],
                lines = lines,
                quizQuestion = data.optString("quizQuestion"),
                quizOptions = qOpts,
                quizAnswerIndex = data.optInt("quizAnswerIndex", 0).coerceIn(0, (qOpts.size - 1).coerceAtLeast(0)),
                sourceUrl = data.optString("url"),
                sourceLabel = data.optString("sourceLabel", cat),
                isWebArticle = !id.startsWith("book-") && !id.startsWith("ai-")
            )
        }.getOrNull()
    }

    fun bookmarkedStoryIds(): Set<String> =
        prefs.getStringSet(KEY_BOOKMARKS, emptySet()).orEmpty().toSet()

    fun toggleBookmark(storyId: String): Set<String> {
        val next = bookmarkedStoryIds().toMutableSet()
        if (!next.add(storyId)) next.remove(storyId)
        prefs.edit().putStringSet(KEY_BOOKMARKS, next).apply()
        return next
    }

    fun finishedStoryIds(): Set<String> =
        prefs.getStringSet(KEY_FINISHED, emptySet()).orEmpty().toSet()

    fun markFinished(storyId: String): Set<String> {
        val next = finishedStoryIds() + storyId
        prefs.edit().putStringSet(KEY_FINISHED, next).apply()
        return next
    }

    fun highlights(): Map<String, ReaderHighlight> {
        val raw = prefs.getString(KEY_HIGHLIGHTS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, ReaderHighlight>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("key")
                if (key.isBlank()) continue
                map[key] = ReaderHighlight(
                    key = key,
                    storyId = o.optString("storyId"),
                    lineIndex = o.optInt("lineIndex", 0),
                    colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 3),
                    note = o.optString("note"),
                    sentence = o.optString("sentence"),
                    storyTitle = o.optString("storyTitle"),
                    translationHi = o.optString("translationHi")
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveHighlight(h: ReaderHighlight): Map<String, ReaderHighlight> {
        val next = highlights().toMutableMap()
        next[h.key] = h
        writeHighlights(next)
        return next
    }

    fun removeHighlight(key: String): Map<String, ReaderHighlight> {
        val next = highlights().toMutableMap()
        next.remove(key)
        writeHighlights(next)
        return next
    }

    private fun writeHighlights(map: Map<String, ReaderHighlight>) {
        val arr = JSONArray()
        map.values.toList().takeLast(200).forEach { h ->
            arr.put(
                JSONObject()
                    .put("key", h.key)
                    .put("storyId", h.storyId)
                    .put("lineIndex", h.lineIndex)
                    .put("colorIndex", h.colorIndex)
                    .put("note", h.note)
                    .put("sentence", h.sentence)
                    .put("storyTitle", h.storyTitle)
                    .put("translationHi", h.translationHi)
            )
        }
        prefs.edit().putString(KEY_HIGHLIGHTS, arr.toString()).apply()
    }

    fun preferences(): ReaderPreferences = ReaderPreferences(
        themeMode = prefs.getString(KEY_THEME, "Paper") ?: "Paper",
        nightOverride = prefs.getString(KEY_NIGHT_OVERRIDE, null),
        textSizeSp = prefs.getInt(KEY_SIZE, 21).coerceIn(18, 27),
        voiceSpeed = prefs.getFloat(KEY_SPEED, 1.0f).coerceIn(0.75f, 1.25f),
        showTranslations = prefs.getBoolean(KEY_BI, false),
        accent = prefs.getString(KEY_ACCENT, "India") ?: "India",
        tutorHelpAfterArticle = prefs.getBoolean(KEY_TUTOR_HELP, true)
    )

    fun savePreferences(p: ReaderPreferences) {
        prefs.edit()
            .putString(KEY_THEME, p.themeMode)
            .putString(KEY_NIGHT_OVERRIDE, p.nightOverride)
            .putInt(KEY_SIZE, p.textSizeSp)
            .putFloat(KEY_SPEED, p.voiceSpeed)
            .putBoolean(KEY_BI, p.showTranslations)
            .putString(KEY_ACCENT, p.accent)
            .putBoolean(KEY_TUTOR_HELP, p.tutorHelpAfterArticle)
            .apply()
    }

    fun scrollPosition(storyId: String): Int =
        prefs.getInt("$KEY_SCROLL_PREFIX$storyId", 0)

    fun saveScrollPosition(storyId: String, scrollPx: Int) {
        prefs.edit().putInt("$KEY_SCROLL_PREFIX$storyId", scrollPx.coerceAtLeast(0)).apply()
    }

    fun bookPageIndex(bookId: String): Int =
        prefs.getInt("$KEY_BOOK_PAGE_PREFIX$bookId", 0).coerceAtLeast(0)

    fun saveBookPageIndex(bookId: String, pageIndex: Int) {
        prefs.edit().putInt("$KEY_BOOK_PAGE_PREFIX$bookId", pageIndex.coerceAtLeast(0)).apply()
    }

    companion object {
        private const val PREFS = "sx_reading_journal_v1"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_FINISHED = "finished"
        private const val KEY_HIGHLIGHTS = "highlights_json"
        private const val KEY_THEME = "reader_theme"
        private const val KEY_NIGHT_OVERRIDE = "reader_night_override"
        private const val KEY_SIZE = "reader_size_sp"
        private const val KEY_SPEED = "reader_speed"
        private const val KEY_BI = "reader_show_bi"
        private const val KEY_ACCENT = "reader_accent"
        private const val KEY_TUTOR_HELP = "reader_tutor_help"
        private const val KEY_SCROLL_PREFIX = "scroll_"
        private const val KEY_BOOK_PAGE_PREFIX = "book_page_"
        private const val KEY_AI_STORIES = "ai_story_ids"
    }
}
