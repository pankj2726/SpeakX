package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads the SpeakX content catalog. The app bundles `catalog-v1.json` (the same file the
 * backend serves, wired in as an asset directory in `app/build.gradle.kts`), so every screen
 * has content with no network. `getContentFn` can replace the lesson content at runtime.
 */
object CatalogParser {
    private const val ASSET_NAME = "catalog-v1.json"

    fun loadBundled(context: Context): Catalog {
        val text = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parse(JSONObject(text))
    }

    /** Overlays remote content on the bundled catalog; prompts and challenges stay bundled. */
    fun merge(bundled: Catalog, remote: JSONObject): Catalog = try {
        val parsed = parse(remote, fallback = bundled)
        if (parsed.levels.map { it.code } == CefrLevels &&
            parsed.levels.all { it.lessons.isNotEmpty() } && parsed.story.paragraphs.isNotEmpty() &&
            parsed.roleplay.questions.isNotEmpty() && parsed.words.all { it.word.isNotBlank() }) parsed else bundled
    } catch (_: Exception) {
        bundled
    }

    fun parse(root: JSONObject, fallback: Catalog? = null): Catalog {
        val tutor = root.optJSONObject("tutor")
        val story = root.optJSONObject("story")
        val roleplay = root.optJSONObject("roleplay")
        val challenges = root.optJSONObject("challenges")
        val prompts = root.optJSONObject("prompts")
        return Catalog(
            tutor = if (tutor != null) {
                Tutor(
                    name = tutor.optString("name", "Ananya"),
                    accentLabel = tutor.optString("accentLabel", "INDIAN ENGLISH"),
                    voice = tutor.optString("voice", "Kore"),
                    tagline = tutor.optString("tagline"),
                    defaultPrompt = tutor.optString("defaultPrompt")
                )
            } else {
                requireNotNull(fallback).tutor
            },
            levels = root.optJSONArray("levels")?.objects()?.map(::parseLevel) ?: requireNotNull(fallback).levels,
            story = if (story != null) {
                Story(
                    id = story.optString("id"),
                    issue = story.optInt("issue", 1),
                    level = story.optString("level", "A2"),
                    minutesLabel = story.optString("minutesLabel"),
                    durationSeconds = story.optInt("durationSeconds", 150).coerceAtLeast(30),
                    title = story.optString("title"),
                    summary = story.optString("summary"),
                    paragraphs = story.optJSONArray("paragraphs").strings()
                )
            } else {
                requireNotNull(fallback).story
            },
            roleplay = if (roleplay != null) {
                Roleplay(
                    id = roleplay.optString("id"),
                    title = roleplay.optString("title"),
                    summary = roleplay.optString("summary"),
                    openingQuestion = roleplay.optString("openingQuestion"),
                    duration = roleplay.optString("duration"),
                    rubric = roleplay.optJSONArray("rubric").strings(),
                    questions = roleplay.optJSONArray("questions").strings()
                )
            } else {
                requireNotNull(fallback).roleplay
            },
            words = root.optJSONArray("pronunciation")?.objects()?.map {
                PracticeWord(
                    word = it.optString("word"),
                    ipa = it.optString("ipa"),
                    slip = it.optString("slip"),
                    noteEn = it.optString("noteEn"),
                    noteHi = it.optString("noteHi")
                )
            }?.takeIf { it.isNotEmpty() } ?: requireNotNull(fallback).words,
            challenges = if (challenges != null) {
                challenges.keys().asSequence().associateWith { level ->
                    parseQuestions(challenges.optJSONArray(level))
                }
            } else {
                fallback?.challenges ?: emptyMap()
            },
            prompts = if (prompts != null) {
                prompts.keys().asSequence().associateWith { prompts.optString(it) }
            } else {
                fallback?.prompts ?: emptyMap()
            }
        )
    }

    private fun parseLevel(o: JSONObject) = CourseLevel(
        code = o.optString("code"),
        index = o.optInt("index", 1),
        name = o.optString("name"),
        unitTitle = o.optString("unitTitle"),
        tagline = o.optString("tagline"),
        units = o.optInt("units", 0),
        lessons = o.optJSONArray("lessons")?.objects()?.map {
            Lesson(
                id = it.optString("id"),
                title = it.optString("title"),
                minutes = it.optInt("minutes", 5),
                mode = LessonMode.parse(it.optString("mode")),
                icon = it.optString("icon", "handshake"),
                prompt = it.optString("prompt"),
                word = it.optString("word")
            )
        } ?: emptyList()
    )

    /** Parses and validates challenge questions; malformed items are dropped. */
    fun parseQuestions(array: JSONArray?): List<ChallengeQuestion> =
        array?.objects()?.mapIndexedNotNull { index, q ->
            val options = q.optJSONArray("options").strings()
            val answer = q.optInt("answer", -1)
            if (options.toSet().size != 3 || options.size != 3 || answer !in 0..2 || q.optString("whyEn").isBlank()) {
                null
            } else {
                ChallengeQuestion(
                    id = q.optString("id", "q$index"),
                    kind = q.optString("kind", "GRAMMAR CHECK"),
                    prompt = q.optString("prompt", "Choose the correct sentence."),
                    options = options,
                    answer = answer,
                    whyEn = q.optString("whyEn"),
                    whyHi = q.optString("whyHi")
                )
            }
        } ?: emptyList()

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }
}
