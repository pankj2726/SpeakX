package com.example.data

import com.example.BuildConfig
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SupabaseServiceStatus(
    val service: String,
    val reachable: Boolean,
    val version: String = "",
    val latencyMs: Long = 0L,
    val statusCode: Int = 0,
    val error: String = ""
)

data class SupabaseHealthSummary(
    val configured: Boolean,
    val projectHost: String,
    val questionBank: SupabaseServiceStatus,
    val voiceBroker: SupabaseServiceStatus,
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    val allReachable: Boolean get() = configured && questionBank.reachable && voiceBroker.reachable
    val anyReachable: Boolean get() = configured && (questionBank.reachable || voiceBroker.reachable)
}

data class SupabaseStudyCurriculum(
    val chapters: List<DsChapter>,
    val source: String = "supabase"
)

/**
 * Centralized HTTPS client for SpeakX's Supabase project (Edge Functions + RLS-protected PostgREST).
 *
 * Security boundaries:
 *  - Uses only the public `SUPABASE_PUBLISHABLE_KEY` (`apikey` header); never embeds or accepts
 *    `service_role` / `sb_secret_` keys on-device.
 *  - Enforces HTTPS-only connections to the configured project host.
 *  - Never logs credentials or bearer tokens.
 *  - Always offline-first / graceful: callers fall back to bundled `ContentPack` when unreachable.
 */
object SupabaseClient {
    const val DEFAULT_TIMEOUT_MS = 8_000
    private val SAFE_IDENTIFIER = Regex("^[A-Za-z0-9_/-]{1,80}$")

    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val publishableKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()

    val isConfigured: Boolean
        get() = isValidConfig(baseUrl, publishableKey)

    val projectHost: String
        get() = runCatching { URI(baseUrl).host.orEmpty() }.getOrDefault("")

    fun isValidConfig(url: String, key: String): Boolean {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = key.trim()
        if (cleanUrl.isEmpty() || cleanKey.isEmpty()) return false
        if (cleanKey.startsWith("sb_secret_") || cleanKey.contains("service_role", ignoreCase = true)) {
            return false
        }
        return runCatching {
            val uri = URI(cleanUrl)
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null
        }.getOrDefault(false)
    }

    fun edgeUrl(functionName: String, pathAndQuery: String = "", base: String = baseUrl): String {
        val cleanBase = base.trim().trimEnd('/')
        val cleanFn = functionName.trim().trim('/')
        require(cleanFn.matches(SAFE_IDENTIFIER) && !cleanFn.contains("..")) {
            "Invalid Supabase function name"
        }
        val suffix = when {
            pathAndQuery.isBlank() -> ""
            pathAndQuery.startsWith("/") || pathAndQuery.startsWith("?") -> pathAndQuery
            else -> "/$pathAndQuery"
        }
        val result = "$cleanBase/functions/v1/$cleanFn$suffix"
        requireHttpsSameHost(result, cleanBase)
        return result
    }

    fun restUrl(tableOrRpc: String, query: String = "", base: String = baseUrl): String {
        val cleanBase = base.trim().trimEnd('/')
        val cleanPath = tableOrRpc.trim().trim('/')
        require(cleanPath.matches(SAFE_IDENTIFIER) && !cleanPath.contains("..")) {
            "Invalid Supabase REST path"
        }
        val qs = query.trim().removePrefix("?")
        val result = if (qs.isEmpty()) "$cleanBase/rest/v1/$cleanPath" else "$cleanBase/rest/v1/$cleanPath?$qs"
        requireHttpsSameHost(result, cleanBase)
        return result
    }

    private fun requireHttpsSameHost(targetUrl: String, expectedBase: String) {
        val target = URI(targetUrl)
        val expected = URI(expectedBase)
        require(target.scheme.equals("https", ignoreCase = true)) { "Supabase URL must use HTTPS" }
        require(target.userInfo == null) { "URL userinfo not allowed" }
        require(!target.host.isNullOrBlank() && target.host.equals(expected.host, ignoreCase = true)) {
            "Unexpected Supabase host"
        }
    }

    suspend fun getRaw(
        urlString: String,
        bearerToken: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        timeoutMs: Int = DEFAULT_TIMEOUT_MS
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        check(isConfigured) { "Supabase is not configured" }
        requireHttpsSameHost(urlString, baseUrl)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("User-Agent", "SpeakX-Android/${BuildConfig.VERSION_NAME}")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }

    suspend fun postJson(
        urlString: String,
        body: String,
        bearerToken: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        timeoutMs: Int = DEFAULT_TIMEOUT_MS
    ): String = withContext(Dispatchers.IO) {
        check(isConfigured) { "Supabase is not configured" }
        requireHttpsSameHost(urlString, baseUrl)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("User-Agent", "SpeakX-Android/${BuildConfig.VERSION_NAME}")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "HTTP $code from Supabase" }
            text
        } finally {
            conn.disconnect()
        }
    }

    suspend fun checkServiceHealth(functionName: String): SupabaseServiceStatus {
        if (!isConfigured) {
            return SupabaseServiceStatus(
                service = functionName,
                reachable = false,
                error = "Not configured"
            )
        }
        val start = System.currentTimeMillis()
        return runCatching {
            val (code, body) = getRaw(edgeUrl(functionName, "/health"), timeoutMs = 6_000)
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            parseHealthResponse(functionName, code, body, latency)
        }.getOrElse { err ->
            SupabaseServiceStatus(
                service = functionName,
                reachable = false,
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                error = err.javaClass.simpleName
            )
        }
    }

    suspend fun checkAllServices(): SupabaseHealthSummary = coroutineScope {
        if (!isConfigured) {
            return@coroutineScope SupabaseHealthSummary(
                configured = false,
                projectHost = "",
                questionBank = SupabaseServiceStatus("speakx-questionbank", reachable = false, error = "Not configured"),
                voiceBroker = SupabaseServiceStatus("speakx-voice", reachable = false, error = "Not configured")
            )
        }
        val qbDeferred = async { checkServiceHealth("speakx-questionbank") }
        val voiceDeferred = async { checkServiceHealth("speakx-voice") }
        SupabaseHealthSummary(
            configured = true,
            projectHost = projectHost,
            questionBank = qbDeferred.await(),
            voiceBroker = voiceDeferred.await()
        )
    }

    /**
     * Reads approved, published rows directly from RLS-protected `public.library_entries`.
     * Safe for ALL categories including `slangs` because RLS + explicit filters return only
     * `is_published = true` and `review_status = 'approved'` records.
     */
    suspend fun fetchLibraryEntries(
        category: LibraryCategory,
        limit: Int = 40,
        offset: Int = 0,
        cefr: String = "All",
        age: Int = 0
    ): Result<List<LibraryEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            check(isConfigured) { "Supabase is not configured" }
            val allowedTiers = SeamlessLibraryRepository.allowedSafetyTiers(age)
            val params = mutableListOf(
                "select=stable_id,category,headword,phonetic_ipa,part_of_speech,cefr_level,register,short_gloss,hi_translation,hinglish_explanation,example_en,example_hi,tags,attributions,safety_tier,review_status",
                "is_published=eq.true",
                "review_status=eq.approved",
                "safety_tier=in.(${allowedTiers.joinToString(",")})",
                "order=popularity_score.desc,stable_id.asc",
                "limit=${limit.coerceIn(1, 100)}",
                "offset=${offset.coerceAtLeast(0)}"
            )
            if (category != LibraryCategory.ALL) {
                params.add("category=eq.${URLEncoder.encode(category.wire, "UTF-8")}")
            }
            if (!cefr.equals("All", ignoreCase = true) && cefr.matches(Regex("^[A-C][1-2]$"))) {
                params.add("cefr_level=eq.${URLEncoder.encode(cefr.uppercase(), "UTF-8")}")
            }
            val (code, body) = getRaw(restUrl("library_entries", params.joinToString("&")))
            check(code in 200..299) { "HTTP $code from Supabase library" }
            parseLibraryRows(body, allowedTiers)
        }
    }

    /**
     * Fetches curriculum chapters & lessons from `speakx-questionbank/study`,
     * falling back to direct RLS-protected PostgREST reads on `curriculum_chapters` / `curriculum_lessons`.
     */
    suspend fun fetchStudyCurriculum(
        chapterId: String? = null,
        lessonId: String? = null
    ): Result<SupabaseStudyCurriculum> = withContext(Dispatchers.IO) {
        runCatching {
            check(isConfigured) { "Supabase is not configured" }
            val qsParts = mutableListOf<String>()
            if (!chapterId.isNullOrBlank()) qsParts.add("chapterId=${URLEncoder.encode(chapterId.trim(), "UTF-8")}")
            if (!lessonId.isNullOrBlank()) qsParts.add("lessonId=${URLEncoder.encode(lessonId.trim(), "UTF-8")}")
            val suffix = if (qsParts.isEmpty()) "/study" else "/study?${qsParts.joinToString("&")}"
            val (edgeCode, edgeBody) = getRaw(edgeUrl("speakx-questionbank", suffix))
            if (edgeCode in 200..299) {
                val parsed = parseStudyCurriculumResponse(edgeBody)
                if (parsed.isNotEmpty()) {
                    return@runCatching SupabaseStudyCurriculum(parsed, source = "speakx-questionbank")
                }
            }
            // Fallback to direct public PostgREST reads (RLS allows SELECT to anon)
            val chQuery = if (!chapterId.isNullOrBlank()) {
                "id=eq.${URLEncoder.encode(chapterId.trim(), "UTF-8")}&order=sort_order.asc"
            } else {
                "order=sort_order.asc"
            }
            val lParts = mutableListOf("order=sort_order.asc")
            if (!chapterId.isNullOrBlank()) lParts.add("chapter_id=eq.${URLEncoder.encode(chapterId.trim(), "UTF-8")}")
            if (!lessonId.isNullOrBlank()) lParts.add("id=eq.${URLEncoder.encode(lessonId.trim(), "UTF-8")}")
            val (chCode, chBody) = getRaw(restUrl("curriculum_chapters", chQuery))
            val (lCode, lBody) = getRaw(restUrl("curriculum_lessons", lParts.joinToString("&")))
            check(chCode in 200..299 && lCode in 200..299) { "HTTP $chCode/$lCode loading curriculum" }
            val combined = JSONObject()
                .put("chapters", JSONArray(chBody))
                .put("lessons", JSONArray(lBody))
                .toString()
            SupabaseStudyCurriculum(parseStudyCurriculumResponse(combined), source = "supabase-rest")
        }
    }

    /** Pure-Kotlin parser for Edge Function `/health` responses (unit-testable). */
    fun parseHealthResponse(
        fallbackService: String,
        statusCode: Int,
        rawBody: String,
        latencyMs: Long = 0L
    ): SupabaseServiceStatus {
        if (statusCode !in 200..299) {
            return SupabaseServiceStatus(
                service = fallbackService,
                reachable = false,
                latencyMs = latencyMs,
                statusCode = statusCode,
                error = "HTTP $statusCode"
            )
        }
        val o = runCatching { JSONObject(rawBody) }.getOrNull()
        val ok = o?.optBoolean("ok", true) ?: true
        val service = o?.optString("service").takeUnless { it.isNullOrBlank() } ?: fallbackService
        val version = o?.optString("version").orEmpty()
        return SupabaseServiceStatus(
            service = service,
            reachable = ok,
            version = version,
            latencyMs = latencyMs,
            statusCode = statusCode
        )
    }

    /** Pure-Kotlin parser for PostgREST `library_entries` rows (unit-testable). */
    fun parseLibraryRows(
        rawJsonArray: String,
        allowedTiers: Set<String> = setOf("all_ages")
    ): List<LibraryEntry> {
        val arr = JSONArray(rawJsonArray)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val review = o.optString("review_status", "draft")
            val tier = o.optString("safety_tier", "all_ages")
            val term = o.optString("headword").trim()
            val gloss = o.optString("short_gloss").trim()
            if (review != "approved" || tier !in allowedTiers || term.isEmpty() || gloss.isEmpty()) {
                return@mapNotNull null
            }
            if (!SeamlessLibraryRepository.isSafe(term) || !SeamlessLibraryRepository.isSafe(gloss)) {
                return@mapNotNull null
            }
            val category = LibraryCategory.fromWire(o.optString("category", "words"))
            val tags = o.optJSONArray("tags").toStrings()
            val attrsArr = o.optJSONArray("attributions")
            val attrs = if (attrsArr != null && attrsArr.length() > 0) {
                (0 until attrsArr.length()).mapNotNull { j ->
                    val ao = attrsArr.optJSONObject(j) ?: return@mapNotNull null
                    LibraryAttribution(
                        provider = ao.optString("provider", "SpeakX"),
                        licenseSpdx = ao.optString("licenseSpdx", "CC-BY-SA-4.0"),
                        licenseUrl = ao.optString("licenseUrl", "https://creativecommons.org/licenses/by-sa/4.0/"),
                        sourceUrl = ao.optString("sourceUrl"),
                        modifications = ao.optString("modifications")
                    )
                }
            } else {
                listOf(
                    LibraryAttribution(
                        provider = "SpeakX Cloud Library",
                        licenseSpdx = "CC-BY-SA-4.0",
                        licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
                        sourceUrl = "https://github.com/pankj2726/SpeakX"
                    )
                )
            }
            LibraryEntry(
                id = o.optString("stable_id").ifBlank { SeamlessLibraryRepository.stableId(category, term) },
                category = category,
                term = term,
                ipa = o.optString("phonetic_ipa"),
                pos = o.optString("part_of_speech", category.label),
                cefr = o.optString("cefr_level", "B1"),
                register = o.optString("register", "neutral"),
                meaningEn = gloss,
                hindiMeaning = o.optString("hi_translation"),
                hinglishExplanation = o.optString("hinglish_explanation"),
                example = o.optString("example_en"),
                exampleHi = o.optString("example_hi"),
                tags = tags,
                safetyTier = tier,
                reviewStatus = review,
                attributions = attrs
            )
        }
    }

    /** Pure-Kotlin parser for `{ chapters: [...], lessons: [...] }` from `speakx-questionbank/study`. */
    fun parseStudyCurriculumResponse(rawJson: String): List<DsChapter> {
        val root = JSONObject(rawJson)
        val chaptersArr = root.optJSONArray("chapters") ?: return emptyList()
        val lessonsArr = root.optJSONArray("lessons") ?: JSONArray()
        val lessonsByChapter = mutableMapOf<String, MutableList<DsChapterLesson>>()

        for (i in 0 until lessonsArr.length()) {
            val l = lessonsArr.optJSONObject(i) ?: continue
            val chId = l.optString("chapter_id").trim()
            val id = l.optString("id").trim()
            if (chId.isEmpty() || id.isEmpty()) continue
            val studyObj = l.optJSONObject("study_notes")
            val studyNotes = studyObj?.let { s ->
                val mistakesArr = s.optJSONArray("commonMistakes") ?: JSONArray()
                val mistakes = (0 until mistakesArr.length()).mapNotNull { m ->
                    val mo = mistakesArr.optJSONObject(m) ?: return@mapNotNull null
                    DsCommonMistake(
                        wrong = mo.optString("wrong"),
                        right = mo.optString("right"),
                        whyEn = mo.optString("whyEn"),
                        whyHi = mo.optString("whyHi")
                    )
                }
                val dialArr = s.optJSONArray("miniDialogue") ?: JSONArray()
                val dialogue = (0 until dialArr.length()).mapNotNull { d ->
                    val dObj = dialArr.optJSONObject(d) ?: return@mapNotNull null
                    DsDialogueLine(
                        speaker = dObj.optString("speaker"),
                        en = dObj.optString("en"),
                        hi = dObj.optString("hi")
                    )
                }
                DsStudyNotes(
                    coreRule = s.optString("coreRule"),
                    formula = s.optString("formula"),
                    hinglishBreakdown = s.optString("hinglishBreakdown"),
                    commonMistakes = mistakes,
                    miniDialogue = dialogue,
                    researchNotes = s.optString("researchNotes")
                )
            }
            val sortOrder = l.optInt("sort_order", i + 1)
            val chOrder = chId.removePrefix("ch-").toIntOrNull() ?: sortOrder
            lessonsByChapter.getOrPut(chId) { mutableListOf() }.add(
                DsChapterLesson(
                    id = id,
                    chapterOrder = chOrder,
                    title = l.optString("title"),
                    minutes = l.optInt("minutes", 5),
                    summary = l.optString("summary"),
                    topic = l.optString("topic"),
                    goalTags = emptySet(),
                    objectives = l.optJSONArray("objectives").toStrings(),
                    keyPoints = l.optJSONArray("key_points").toStrings(),
                    examples = l.optJSONArray("examples").toStrings(),
                    hindiTip = l.optString("hindi_tip"),
                    speakPrompt = l.optString("speak_prompt"),
                    studyNotes = studyNotes
                )
            )
        }

        return (0 until chaptersArr.length()).mapNotNull { i ->
            val c = chaptersArr.optJSONObject(i) ?: return@mapNotNull null
            val id = c.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            val tags = c.optJSONArray("goal_tags").toStrings().mapNotNull { tag ->
                runCatching { Goal.valueOf(tag.uppercase()) }.getOrNull()
            }.toSet()
            DsChapter(
                id = id,
                order = c.optInt("sort_order", i + 1),
                level = c.optString("cefr_level", "A1"),
                title = c.optString("title"),
                description = c.optString("description"),
                goalTags = tags,
                colorToken = c.optString("color_token", "butter"),
                lessons = lessonsByChapter[id].orEmpty()
            )
        }.sortedBy { it.order }
    }

    private fun JSONArray?.toStrings(): List<String> =
        if (this == null) emptyList()
        else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}
