package com.example.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DsManifest(
    val schemaVersion: Int,
    val packVersion: String,
    val baseRawUrl: String
)

data class DsDictionaryEntry(
    val id: String,
    val english: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaningEn: String,
    val hindiMeaning: String,
    val hinglishExplanation: String,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val example: String,
    val exampleHi: String,
    val level: String,
    val tags: List<String>,
    val artKey: String
)

data class DsIdiomEntry(
    val id: String,
    val english: String,
    val meaningEn: String,
    val hindiMeaning: String,
    val hinglishExplanation: String,
    val example: String,
    val exampleHi: String,
    val register: String,
    val level: String,
    val artKey: String
)

data class DsPronunciationEntry(
    val id: String,
    val word: String,
    val ipa: String,
    val focus: String,
    val slip: String,
    val artKey: String,
    val category: String,
    val noteEn: String,
    val noteHi: String,
    val hinglishTip: String,
    val example: String
)

data class DsGrammarRule(
    val title: String,
    val formula: String,
    val example: String,
    val explanationEn: String,
    val hindiHint: String
)

data class DsGrammarMistake(
    val wrong: String,
    val right: String,
    val why: String
)

data class DsGrammarPractice(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanationEn: String,
    val explanationHi: String
)

data class DsGrammarTopic(
    val id: String,
    val number: String,
    val level: String,
    val title: String,
    val subtitle: String,
    val summary: String,
    val rules: List<DsGrammarRule>,
    val mistakes: List<DsGrammarMistake>,
    val practice: List<DsGrammarPractice>
)

data class DsCommonMistake(
    val wrong: String,
    val right: String,
    val whyEn: String,
    val whyHi: String
)

data class DsDialogueLine(
    val speaker: String,
    val en: String,
    val hi: String
)

data class DsStudyNotes(
    val coreRule: String = "",
    val formula: String = "",
    val hinglishBreakdown: String = "",
    val commonMistakes: List<DsCommonMistake> = emptyList(),
    val miniDialogue: List<DsDialogueLine> = emptyList(),
    val researchNotes: String = ""
)

data class DsQuestion(
    val id: String,
    val lessonId: String,
    val type: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val tokens: List<String> = emptyList(),
    val pairs: List<Pair<String, String>> = emptyList(),
    val spokenText: String = "",
    val explanationEn: String = "",
    val explanationHi: String = "",
    val difficulty: String = "A1",
    val reviewStatus: String = "draft",
    val batchId: String = "",
    val chapterId: String = "",
    val quizId: String = "",
    val tags: List<String> = emptyList()
)

data class DsChapterLesson(
    val id: String,
    val chapterOrder: Int,
    val title: String,
    val minutes: Int,
    val summary: String,
    val topic: String,
    val goalTags: Set<Goal>,
    val objectives: List<String>,
    val keyPoints: List<String>,
    val examples: List<String>,
    val hindiTip: String,
    val speakPrompt: String,
    val itemIds: List<String> = emptyList(),
    val questionIds: List<String> = emptyList(),
    val studyNotes: DsStudyNotes? = null
)

data class DsChapter(
    val id: String,
    val order: Int,
    val level: String,
    val title: String,
    val description: String,
    val goalTags: Set<Goal>,
    val colorToken: String,
    val lessons: List<DsChapterLesson>
)

data class ContentPack(
    val packVersion: String,
    val chapters: List<DsChapter>,
    val grammarTopics: List<DsGrammarTopic>,
    val dictionary: List<DsDictionaryEntry>,
    val idioms: List<DsIdiomEntry>,
    val pronunciation: List<DsPronunciationEntry>,
    val questions: List<DsQuestion> = emptyList(),
    val source: String = "bundled"
)

/**
 * GitHub-hosted versioned content datastore (`content/v1/`) with 100% offline-first fallback.
 * Reads bundled JSON from `assets/` immediately, then optionally syncs newer validated packs
 * from `https://raw.githubusercontent.com/pankj2726/SpeakX/dev/content/v1/`.
 */
object ContentDatastore {
    private const val PREFS = "speakx_content_datastore_v1"
    private const val KEY_VERSION = "cached_pack_version"
    private const val KEY_PREFIX = "pack_"
    private const val DEFAULT_RAW_BASE = "https://raw.githubusercontent.com/pankj2726/SpeakX/main/content/v1"
    private const val TIMEOUT_MS = 8_000

    /** Compares dotted numeric pack versions (e.g. "2.2.0" > "2.0.0"). */
    fun compareVersions(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").removePrefix("V").split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").removePrefix("V").split('.').map { it.toIntOrNull() ?: 0 }
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun readAsset(context: Context, name: String): String =
        context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun loadLocal(context: Context): ContentPack {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val bundledManifest = runCatching { parseManifest(readAsset(context, "manifest.json")) }.getOrNull()
        val bundledVersion = bundledManifest?.packVersion ?: "1.0.0"
        val cachedManifestRaw = prefs.getString("${KEY_PREFIX}manifest.json", null)
        val cachedVersion = cachedManifestRaw
            ?.let { runCatching { parseManifest(it).packVersion }.getOrNull() }
            ?: prefs.getString(KEY_VERSION, "").orEmpty()
        val useCache = cachedVersion.isNotBlank() && compareVersions(cachedVersion, bundledVersion) >= 0 &&
            prefs.getString("${KEY_PREFIX}chapters.json", null) != null

        fun readJson(name: String): String {
            if (useCache) {
                val cached = prefs.getString("$KEY_PREFIX$name", null)
                if (!cached.isNullOrBlank()) return cached
            }
            return readAsset(context, name)
        }
        val version = if (useCache) cachedVersion else bundledVersion
        val source = if (useCache) "github-cache" else "bundled"
        return ContentPack(
            packVersion = version,
            chapters = runCatching { parseChapters(readJson("chapters.json")) }.getOrDefault(emptyList()),
            grammarTopics = runCatching { parseGrammar(readJson("grammar.json")) }.getOrDefault(emptyList()),
            dictionary = runCatching { parseDictionary(readJson("dictionary.json")) }.getOrDefault(emptyList()),
            idioms = runCatching { parseIdioms(readJson("idioms.json")) }.getOrDefault(emptyList()),
            pronunciation = runCatching { parsePronunciation(readJson("pronunciation.json")) }.getOrDefault(emptyList()),
            questions = runCatching { parseQuestions(readJson("questions.json")) }.getOrDefault(emptyList()),
            source = source
        )
    }

    /** Syncs newer pack JSON files from GitHub raw datastore when online. Never throws or downgrades. */
    suspend fun syncFromGitHub(context: Context, baseUrl: String = DEFAULT_RAW_BASE): Result<ContentPack> =
        withContext(Dispatchers.IO) {
            runCatching {
                val manifestRaw = httpGet("$baseUrl/manifest.json")
                val remoteManifest = parseManifest(manifestRaw)
                val localPack = loadLocal(context)
                if (compareVersions(remoteManifest.packVersion, localPack.packVersion) <= 0) {
                    return@runCatching localPack
                }
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val fileNames = listOf("chapters.json", "grammar.json", "dictionary.json", "idioms.json", "pronunciation.json", "questions.json")
                val downloaded = mutableMapOf<String, String>()
                fileNames.forEach { name -> downloaded[name] = httpGet("$baseUrl/$name") }

                // Validate parsed structures before committing to local cache.
                val chapters = parseChapters(downloaded.getValue("chapters.json"))
                val grammar = parseGrammar(downloaded.getValue("grammar.json"))
                val dict = parseDictionary(downloaded.getValue("dictionary.json"))
                val idioms = parseIdioms(downloaded.getValue("idioms.json"))
                val pron = parsePronunciation(downloaded.getValue("pronunciation.json"))
                val questions = parseQuestions(downloaded.getValue("questions.json"))
                check(chapters.isNotEmpty() && grammar.isNotEmpty() && dict.isNotEmpty() && questions.isNotEmpty()) {
                    "Downloaded pack failed validation."
                }
                val editor = prefs.edit()
                    .putString(KEY_VERSION, remoteManifest.packVersion)
                    .putString("${KEY_PREFIX}manifest.json", manifestRaw)
                downloaded.forEach { (k, v) -> editor.putString("$KEY_PREFIX$k", v) }
                editor.apply()

                ContentPack(remoteManifest.packVersion, chapters, grammar, dict, idioms, pron, questions, source = "github-live")
            }
        }

    fun questionsForLesson(pack: ContentPack, lessonId: String): List<DsQuestion> {
        val explicitIds = pack.chapters
            .flatMap { it.lessons }
            .firstOrNull { it.id == lessonId }
            ?.questionIds
            .orEmpty()
        if (explicitIds.isNotEmpty()) {
            val byId = pack.questions.associateBy { it.id }
            val matched = explicitIds.mapNotNull { byId[it] }
            if (matched.isNotEmpty()) return matched
        }
        return pack.questions.filter { it.lessonId == lessonId }
    }

    fun searchDictionary(entries: List<DsDictionaryEntry>, query: String): List<DsDictionaryEntry> {
        val q = query.trim()
        if (q.isEmpty()) return entries
        return entries.filter { e ->
            e.english.contains(q, ignoreCase = true) ||
                e.hindiMeaning.contains(q, ignoreCase = true) ||
                e.hinglishExplanation.contains(q, ignoreCase = true) ||
                e.meaningEn.contains(q, ignoreCase = true) ||
                e.synonyms.any { it.contains(q, ignoreCase = true) }
        }
    }

    /** Pure-Kotlin parsers (unit-testable). */
    fun parseManifest(raw: String): DsManifest {
        val o = JSONObject(raw)
        return DsManifest(
            schemaVersion = o.optInt("schemaVersion", 1),
            packVersion = o.optString("packVersion", "1.0.0"),
            baseRawUrl = o.optString("baseRawUrl", DEFAULT_RAW_BASE)
        )
    }

    fun parseChapters(raw: String): List<DsChapter> {
        val arr = JSONObject(raw).optJSONArray("chapters") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val order = o.optInt("order", i + 1)
            val lArr = o.optJSONArray("lessons") ?: JSONArray()
            val lessons = (0 until lArr.length()).mapNotNull { j ->
                val l = lArr.optJSONObject(j) ?: return@mapNotNull null
                DsChapterLesson(
                    id = l.optString("id"),
                    chapterOrder = order,
                    title = l.optString("title"),
                    minutes = l.optInt("minutes", 5),
                    summary = l.optString("summary"),
                    topic = l.optString("topic"),
                    goalTags = l.optJSONArray("goalTags").toGoals(),
                    objectives = l.optJSONArray("objectives").toStrings(),
                    keyPoints = l.optJSONArray("keyPoints").toStrings(),
                    examples = l.optJSONArray("examples").toStrings(),
                    hindiTip = l.optString("hindiTip"),
                    speakPrompt = l.optString("speakPrompt"),
                    itemIds = l.optJSONArray("itemIds").toStrings(),
                    questionIds = l.optJSONArray("questionIds").toStrings(),
                    studyNotes = l.optJSONObject("studyNotes")?.toStudyNotes()
                )
            }
            DsChapter(
                id = o.optString("id"),
                order = order,
                level = o.optString("level", "A1"),
                title = o.optString("title"),
                description = o.optString("description"),
                goalTags = o.optJSONArray("goalTags").toGoals(),
                colorToken = o.optString("colorToken", "butter"),
                lessons = lessons
            )
        }
    }

    fun parseGrammar(raw: String): List<DsGrammarTopic> {
        val arr = JSONObject(raw).optJSONArray("topics") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val rulesArr = o.optJSONArray("rules") ?: JSONArray()
            val rules = (0 until rulesArr.length()).mapNotNull { j ->
                val r = rulesArr.optJSONObject(j) ?: return@mapNotNull null
                DsGrammarRule(
                    title = r.optString("title"),
                    formula = r.optString("formula"),
                    example = r.optString("example"),
                    explanationEn = r.optString("explanationEn"),
                    hindiHint = r.optString("hindiHint")
                )
            }
            val mistArr = o.optJSONArray("mistakes") ?: JSONArray()
            val mistakes = (0 until mistArr.length()).mapNotNull { j ->
                val m = mistArr.optJSONObject(j) ?: return@mapNotNull null
                DsGrammarMistake(m.optString("wrong"), m.optString("right"), m.optString("why"))
            }
            val pracArr = o.optJSONArray("practice") ?: JSONArray()
            val practice = (0 until pracArr.length()).mapNotNull { j ->
                val p = pracArr.optJSONObject(j) ?: return@mapNotNull null
                DsGrammarPractice(
                    prompt = p.optString("prompt"),
                    options = p.optJSONArray("options").toStrings(),
                    answerIndex = p.optInt("answerIndex", 0),
                    explanationEn = p.optString("explanationEn"),
                    explanationHi = p.optString("explanationHi")
                )
            }
            DsGrammarTopic(
                id = o.optString("id"),
                number = o.optString("number"),
                level = o.optString("level", "A1"),
                title = o.optString("title"),
                subtitle = o.optString("subtitle"),
                summary = o.optString("summary"),
                rules = rules,
                mistakes = mistakes,
                practice = practice
            )
        }
    }

    fun parseDictionary(raw: String): List<DsDictionaryEntry> {
        val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val word = o.optString("english").trim()
            if (word.isEmpty()) return@mapNotNull null
            DsDictionaryEntry(
                id = o.optString("id"),
                english = word,
                ipa = o.optString("ipa"),
                partOfSpeech = o.optString("partOfSpeech"),
                meaningEn = o.optString("meaningEn"),
                hindiMeaning = o.optString("hindiMeaning"),
                hinglishExplanation = o.optString("hinglishExplanation"),
                synonyms = o.optJSONArray("synonyms").toStrings(),
                antonyms = o.optJSONArray("antonyms").toStrings(),
                example = o.optString("example"),
                exampleHi = o.optString("exampleHi"),
                level = o.optString("level", "A1"),
                tags = o.optJSONArray("tags").toStrings(),
                artKey = o.optString("artKey", "sparkle")
            )
        }
    }

    fun parseIdioms(raw: String): List<DsIdiomEntry> {
        val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            DsIdiomEntry(
                id = o.optString("id"),
                english = o.optString("english"),
                meaningEn = o.optString("meaningEn"),
                hindiMeaning = o.optString("hindiMeaning"),
                hinglishExplanation = o.optString("hinglishExplanation"),
                example = o.optString("example"),
                exampleHi = o.optString("exampleHi"),
                register = o.optString("register", "casual"),
                level = o.optString("level", "B1"),
                artKey = o.optString("artKey", "sparkle")
            )
        }
    }

    fun parsePronunciation(raw: String): List<DsPronunciationEntry> {
        val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            DsPronunciationEntry(
                id = o.optString("id"),
                word = o.optString("word"),
                ipa = o.optString("ipa"),
                focus = o.optString("focus"),
                slip = o.optString("slip"),
                artKey = o.optString("artKey", "sparkle"),
                category = o.optString("category", "Everyday"),
                noteEn = o.optString("noteEn"),
                noteHi = o.optString("noteHi"),
                hinglishTip = o.optString("hinglishTip"),
                example = o.optString("example")
            )
        }
    }

    fun parseQuestions(raw: String): List<DsQuestion> {
        val arr = JSONObject(raw).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").trim()
            val type = o.optString("type").trim()
            if (id.isEmpty() || type.isEmpty()) return@mapNotNull null
            val pairsArr = o.optJSONArray("pairs")
            val pairs = if (pairsArr != null) {
                (0 until pairsArr.length()).mapNotNull { p ->
                    val pair = pairsArr.optJSONArray(p) ?: return@mapNotNull null
                    if (pair.length() < 2) null else pair.optString(0) to pair.optString(1)
                }
            } else {
                emptyList()
            }
            DsQuestion(
                id = id,
                lessonId = o.optString("lessonId"),
                type = type,
                prompt = o.optString("prompt"),
                options = o.optJSONArray("options").toStrings(),
                correctAnswer = o.optString("correctAnswer"),
                tokens = o.optJSONArray("tokens").toStrings(),
                pairs = pairs,
                spokenText = o.optString("spokenText"),
                explanationEn = o.optString("explanationEn"),
                explanationHi = o.optString("explanationHi"),
                difficulty = o.optString("difficulty", "A1"),
                reviewStatus = o.optString("reviewStatus", "draft"),
                batchId = o.optString("batchId"),
                chapterId = o.optString("chapterId"),
                quizId = o.optString("quizId"),
                tags = o.optJSONArray("tags").toStrings()
            )
        }
    }

    private fun JSONObject.toStudyNotes(): DsStudyNotes {
        val mArr = optJSONArray("commonMistakes") ?: JSONArray()
        val mistakes = (0 until mArr.length()).mapNotNull { i ->
            val m = mArr.optJSONObject(i) ?: return@mapNotNull null
            val wrong = m.optString("wrong").trim()
            val right = m.optString("right").trim()
            if (wrong.isEmpty() && right.isEmpty()) null
            else DsCommonMistake(
                wrong = wrong,
                right = right,
                whyEn = m.optString("whyEn").ifBlank { m.optString("why") },
                whyHi = m.optString("whyHi")
            )
        }
        val dArr = optJSONArray("miniDialogue") ?: JSONArray()
        val dialogue = (0 until dArr.length()).mapNotNull { i ->
            val d = dArr.optJSONObject(i) ?: return@mapNotNull null
            val en = d.optString("en").trim()
            if (en.isEmpty()) null
            else DsDialogueLine(
                speaker = d.optString("speaker", "Speaker"),
                en = en,
                hi = d.optString("hi")
            )
        }
        return DsStudyNotes(
            coreRule = optString("coreRule"),
            formula = optString("formula"),
            hinglishBreakdown = optString("hinglishBreakdown"),
            commonMistakes = mistakes,
            miniDialogue = dialogue,
            researchNotes = optString("researchNotes")
        )
    }

    private fun JSONArray?.toStrings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

    private fun JSONArray?.toGoals(): Set<Goal> =
        toStrings().mapNotNull { Goal.parse(it) }.toSet()

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "SpeakX-Android/Datastore-v1")
        }
        return try {
            val code = conn.responseCode
            check(code in 200..299) { "HTTP $code fetching $urlString" }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
