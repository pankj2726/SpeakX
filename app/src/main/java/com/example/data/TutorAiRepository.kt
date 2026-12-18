package com.example.data

import android.util.Log
import com.example.model.CefrLevel
import com.example.model.ConfidenceChallenge
import com.example.model.ConfidenceGradeResult
import com.example.model.DailyTaskItem
import com.example.model.DictionaryEntry
import com.example.model.DoubtChatMessage
import com.example.model.EnglishRegister
import com.example.model.FeedbackReport
import com.example.model.GeneratedLesson
import com.example.model.GuidedTranslationResult
import com.example.model.LanguageSkill
import com.example.model.LessonComparison
import com.example.model.LiveChatTurn
import com.example.model.PlacementResult
import com.example.model.PronunciationDrill
import com.example.model.PronunciationResult
import com.example.model.ReadingStory
import com.example.model.StoryRetellResult
import com.example.model.TurnAnalysisSuggestion
import com.example.model.UserProfile
import com.example.model.VoiceOption
import com.example.model.WordOfTheDayItem
import com.example.model.WordQuickExplain
import com.example.model.WritingFixItem
import com.example.model.WritingPolishResult
import com.example.model.WritingTone
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.example.model.GEMINI_LIVE_MODEL_LABEL
import com.example.model.resolveGeminiAiModel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TutorAiRepo"
private const val MODEL_PRIMARY = "gemini-4-hydrogen"
private const val MODEL_FALLBACK = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class PracticeGradeResult(
    val score: Int,
    val improvedSentence: String,
    val feedbackInUserLanguage: String,
    val registerMatchNote: String
)

class TutorAiRepository(
    /**
     * Shared ceiling on concurrently in-flight Gemini generations.
     *
     * Defaults to 4 — enough to keep a lesson, a dictionary lookup and a report running in
     * parallel without stacking a dozen sockets, and a hard backstop against retry storms.
     * Injected so tests can assert the ceiling without touching production constants.
     */
    private val concurrencyLimiter: ConcurrencyLimiter = ConcurrencyLimiter(maxConcurrent = DEFAULT_MAX_CONCURRENT),
    /** Deduplicates identical dictionary lookups; 10 minutes is well inside content stability. */
    private val dictionaryCache: TtlMemoCache<String, DictionaryEntry> =
        TtlMemoCache(ttlMs = DICTIONARY_TTL_MS, maxEntries = 64),
    /** Collapses duplicate concurrent lookups of the same headword into one request. */
    private val dictionarySingleFlight: SingleFlight<String, DictionaryEntry> =
        SingleFlight()
) {

    companion object {
        const val DEFAULT_MAX_CONCURRENT = 4
        const val DICTIONARY_TTL_MS = 10 * 60 * 1000L
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        // Every generation — primary attempt, retry and failover — draws from the same pool,
        // so the ceiling holds even while a fallback hop is in progress.
        return concurrencyLimiter.withPermit {
            try {
                return@withPermit withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary model timed out; failing over to $MODEL_FALLBACK", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(TAG, "Primary model hit transient error; failing over to $MODEL_FALLBACK", e)
            }
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
    }

    private suspend fun streamJson(primary: GenerativeModel, fallback: GenerativeModel, prompt: String): String {
        val raw = runWithFallback(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (raw.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
        return raw
    }

    private val dynamicModelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun thinkingLevelForModel(modelId: String): ThinkingLevel {
        val resolved = resolveGeminiAiModel(modelId)
        return if (resolved.usesMinimalThinking) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
    }

    private fun createModel(modelName: String, level: ThinkingLevel, schema: Schema? = null): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                if (schema != null) {
                    responseMimeType = "application/json"
                    responseSchema = schema
                    maxOutputTokens = 4096
                }
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun modelFor(
        modelId: String,
        schemaKey: String,
        schema: Schema? = null
    ): GenerativeModel {
        val resolved = resolveGeminiAiModel(modelId)
        val cacheKey = "${resolved.id}|$schemaKey"
        return dynamicModelCache.getOrPut(cacheKey) {
            createModel(resolved.id, thinkingLevelForModel(resolved.id), schema)
        }
    }

    private fun primaryModelFor(
        profile: UserProfile,
        schemaKey: String,
        schema: Schema? = null
    ): GenerativeModel = modelFor(profile.preferredAiModel, schemaKey, schema)

    private val primaryConversationModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW) }
    private val fallbackConversationModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL) }

    private val dictionarySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "word" to Schema.string("Canonical English headword or phrase"),
                "ipa" to Schema.string("Clean phonetic IPA guide like /ɑːrˈtɪk.jə.lət/"),
                "partOfSpeech" to Schema.string("Noun, Verb, Adjective, Idiom, or Phrase"),
                "englishDefinition" to Schema.string("Clear, simple 1-sentence English definition"),
                "hinglishMeaning" to Schema.string("Natural Hinglish explanation in Roman Hindi + English"),
                "hindiMeaning" to Schema.string("Natural Devanagari Hindi meaning"),
                "casualExample" to Schema.string("Everyday conversational example sentence"),
                "formalExample" to Schema.string("Workplace or formal example sentence"),
                "synonyms" to Schema.array(Schema.string(), "Up to 4 useful synonyms"),
                "antonyms" to Schema.array(Schema.string(), "Up to 3 useful antonyms"),
                "usageTip" to Schema.string("Short practical Indian-learner usage or pronunciation tip")
            )
        )
    }

    private val primaryDictionaryModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, dictionarySchema) }
    private val fallbackDictionaryModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, dictionarySchema) }

    private val confidenceSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "confidenceScore" to Schema.integer("0-100 speaking confidence & assertiveness score"),
                "clarityScore" to Schema.integer("0-100 intelligibility & sentence clarity score (never penalize Indian accent)"),
                "flowNote" to Schema.string("Short observation on pacing, sentence connection, and energy"),
                "fillerOrHesitationTip" to Schema.string("Practical tip in user explanation language to reduce hesitation or fillers"),
                "upgradedPowerLine" to Schema.string("One polished, confident version of the learner's key sentence"),
                "encouragement" to Schema.string("Warm, motivating 1-sentence confidence boost")
            )
        )
    }

    private val primaryConfidenceModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, confidenceSchema) }
    private val fallbackConfidenceModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, confidenceSchema) }

    private val lessonSchema by lazy {
        val comparisonSchema = Schema.obj(
            properties = mapOf(
                "commonOrIndian" to Schema.string("Common phrasing or Indianism learners often use"),
                "naturalTarget" to Schema.string("Polished natural English for the chosen register"),
                "hinglishNote" to Schema.string("Short friendly explanation in Hinglish"),
                "hindiNote" to Schema.string("Short friendly explanation in Devanagari Hindi"),
                "englishNote" to Schema.string("Short friendly explanation in simple English")
            )
        )
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short catchy lesson title"),
                "overviewEnglish" to Schema.string("1-2 sentence overview in English"),
                "overviewHinglish" to Schema.string("1-2 sentence overview in Hinglish"),
                "overviewHindi" to Schema.string("1-2 sentence overview in Devanagari Hindi"),
                "comparisons" to Schema.array(comparisonSchema, "3 practical phrasing comparisons"),
                "practicePrompt" to Schema.string("A realistic short prompt for the learner to try"),
                "modelAnswer" to Schema.string("Ideal natural English response")
            )
        )
    }

    private val primaryLessonModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, lessonSchema) }
    private val fallbackLessonModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, lessonSchema) }

    private val feedbackSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "fluencyScore" to Schema.integer("0-100 fluency and flow score"),
                "grammarScore" to Schema.integer("0-100 grammar accuracy score"),
                "intelligibilityScore" to Schema.integer("0-100 clarity and intelligibility score (NEVER penalize Indian English accent)"),
                "registerScore" to Schema.integer("0-100 tone and register appropriateness score"),
                "summary" to Schema.string("Encouraging 2-3 sentence overall review in user explanation language"),
                "priorityFixes" to Schema.array(Schema.string(), "Exactly 3 concrete priority fixes with before -> after examples"),
                "strengths" to Schema.array(Schema.string(), "2-3 genuine strengths observed")
            )
        )
    }

    private val primaryFeedbackModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, feedbackSchema) }
    private val fallbackFeedbackModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, feedbackSchema) }

    private val placementModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "cefrLevel" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2")),
                "listeningScore" to Schema.integer("0-100"),
                "readingScore" to Schema.integer("0-100"),
                "speakingScore" to Schema.integer("0-100"),
                "writingScore" to Schema.integer("0-100"),
                "weakAreas" to Schema.array(Schema.string(), "Top 3 short weak area tags like Article Usage, Formal Register, Tense Control"),
                "summary" to Schema.string("Encouraging 2-sentence placement summary in user explanation language")
            )
        )
        createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, schema)
    }

    private val dailyTasksModel by lazy {
        val itemSchema = Schema.obj(
            properties = mapOf(
                "taskId" to Schema.string("Short id like task_1"),
                "title" to Schema.string("Actionable short title"),
                "subtitle" to Schema.string("1-line description targeting weak area"),
                "taskType" to Schema.enumeration(listOf("VOICE", "LESSON", "PRONUNCIATION", "GAME")),
                "register" to Schema.enumeration(EnglishRegister.entries.map { it.name }),
                "xpReward" to Schema.integer("30-80")
            )
        )
        val schema = Schema.obj(
            properties = mapOf("tasks" to Schema.array(itemSchema, "Exactly 4 personalized daily tasks"))
        )
        createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, schema)
    }

    private val pronunciationModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "clarityOfSounds" to Schema.integer("0-100 clarity of words & consonants; never penalize Indian accent"),
                "rhythmAndStress" to Schema.integer("0-100 natural stress and emphasis score"),
                "paceAndPauses" to Schema.integer("0-100 steady pacing and pausing score"),
                "clarityNote" to Schema.string("Specific note on which words were clear vs missed"),
                "localLanguageTip" to Schema.string("Practical pronunciation tip in user explanation language"),
                "encouragement" to Schema.string("Short uplifting coach line")
            )
        )
        createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, schema)
    }

    private val turnAnalysisSchema by lazy {
        val issueSchema = Schema.obj(
            properties = mapOf(
                "span" to Schema.string("Exact short phrase from learner utterance"),
                "issue_type" to Schema.enumeration(listOf("tense", "article", "preposition", "agreement", "word_order", "other")),
                "fix" to Schema.string("Short corrected phrase"),
                "explanation" to Schema.string("Crisp 1-sentence reason")
            )
        )
        val registerFitSchema = Schema.obj(
            properties = mapOf(
                "rating" to Schema.enumeration(listOf("good", "acceptable", "mismatch")),
                "target_register" to Schema.string("Target register name"),
                "reason" to Schema.string("Short register fit reason")
            )
        )
        Schema.obj(
            properties = mapOf(
                "grammar_issues" to Schema.array(issueSchema, "Up to 2 most impactful grammar fixes"),
                "register_fit" to registerFitSchema,
                "better_phrasing" to Schema.string("One natural upgraded sentence or empty string if already natural"),
                "explanation_text" to Schema.string("1 concise warm coaching note in learner explanation language")
            )
        )
    }
    private val primaryTurnAnalysisModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, turnAnalysisSchema) }
    private val fallbackTurnAnalysisModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, turnAnalysisSchema) }

    private val practiceGradeModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "score" to Schema.integer("0-100"),
                "improvedSentence" to Schema.string("Natural upgraded English version matching the requested register"),
                "feedbackInUserLanguage" to Schema.string("Clear, encouraging feedback in user explanation language"),
                "registerMatchNote" to Schema.string("1-line register/tone note")
            )
        )
        createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, schema)
    }

    private val guidedTranslationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "score" to Schema.integer("0-100 structural and naturalness score"),
                "naturalEnglish" to Schema.string("Best natural English phrasing matching the prompt"),
                "correctedDiffNote" to Schema.string("Short crisp before -> after structural highlight"),
                "explanationInNativeLang" to Schema.string("Warm, clear grammar rule explanation in the learner's chosen explanation language")
            )
        )
    }
    private val primaryGuidedTranslationModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, guidedTranslationSchema) }
    private val fallbackGuidedTranslationModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, guidedTranslationSchema) }

    private val quickWordSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "word" to Schema.string("Canonical English word"),
                "ipa" to Schema.string("Phonetic IPA pronunciation"),
                "partOfSpeech" to Schema.string("Noun, Verb, Adjective, Adverb, or Phrase"),
                "simpleEnglishMeaning" to Schema.string("Clear 1-sentence contextual meaning in simple English"),
                "nativeLanguageMeaning" to Schema.string("Natural meaning in the learner's selected explanation language"),
                "exampleSentence" to Schema.string("Short fresh everyday example sentence")
            )
        )
    }
    private val primaryQuickWordModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, quickWordSchema) }
    private val fallbackQuickWordModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, quickWordSchema) }

    private val storyRetellSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "comprehensionScore" to Schema.integer("0-100 accuracy capturing the story's key ideas"),
                "fluencyScore" to Schema.integer("0-100 grammar and natural flow score"),
                "improvedRetell" to Schema.string("Polished 2-3 sentence model retell"),
                "feedbackInNativeLang" to Schema.string("Encouraging feedback and 1 concrete fix in learner's explanation language"),
                "keyTakeaway" to Schema.string("One memorable English phrase from the story to reuse")
            )
        )
    }
    private val primaryStoryRetellModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, storyRetellSchema) }
    private val fallbackStoryRetellModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, storyRetellSchema) }

    private val writingPolishSchema by lazy {
        val fixSchema = Schema.obj(
            properties = mapOf(
                "original" to Schema.string("Exact awkward phrase from draft"),
                "improved" to Schema.string("Upgraded natural English phrase"),
                "reason" to Schema.string("Short explanation in learner's chosen explanation language")
            )
        )
        Schema.obj(
            properties = mapOf(
                "polishedText" to Schema.string("Complete polished rewrite matching the chosen tone"),
                "clarityScore" to Schema.integer("0-100 score of the original draft"),
                "toneSummary" to Schema.string("1-line note on how the tone was refined"),
                "fixes" to Schema.array(fixSchema, "Up to 4 specific before -> after improvements"),
                "nativeCoachTip" to Schema.string("1 encouraging tip in learner's explanation language")
            )
        )
    }
    private val primaryWritingPolishModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, writingPolishSchema) }
    private val fallbackWritingPolishModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, writingPolishSchema) }

    private val adaptivePlanSchema by lazy {
        val itemSchema = Schema.obj(
            properties = mapOf(
                "taskId" to Schema.string("Short id like plan_1"),
                "title" to Schema.string("Punchy actionable title under 38 chars"),
                "subtitle" to Schema.string("1-line explanation tied to learner's weak spot"),
                "taskType" to Schema.enumeration(listOf("LESSON", "REVIEW", "STORY", "POLISH", "VOICE")),
                "register" to Schema.enumeration(EnglishRegister.entries.map { it.name }),
                "xpReward" to Schema.integer("35-75"),
                "targetId" to Schema.string("Exact lessonId or storyId provided in prompt, or empty string")
            )
        )
        Schema.obj(
            properties = mapOf("tasks" to Schema.array(itemSchema, "Exactly 3 targeted adaptive daily study tasks"))
        )
    }
    private val primaryAdaptivePlanModel by lazy { createModel(MODEL_PRIMARY, ThinkingLevel.LOW, adaptivePlanSchema) }
    private val fallbackAdaptivePlanModel by lazy { createModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, adaptivePlanSchema) }

    /**
     * System instruction fed directly to `Firebase.ai.liveModel("gemini-3.1-flash-live-preview")`.
     * Strictly locks Gemini's spoken identity to the EXACT built-in voice selected by the user.
     */
    fun buildLiveVoiceSystemPrompt(
        profile: UserProfile,
        scenario: VoiceScenario,
        voice: VoiceOption
    ): String {
        val weakStr = profile.weakAreas.joinToString(", ").ifBlank { "General Fluency" }
        val paceNote = when {
            profile.speakingSpeed <= 0.85 -> "Speak slightly slower and enunciate clearly for comfortable listening."
            profile.speakingSpeed >= 1.2 -> "Speak at a crisp, brisk, natural conversational pace."
            else -> "Speak at a natural, relaxed conversational pace."
        }
        return """
            VOICE & IDENTITY LOCK (CRITICAL):
            - Your Gemini Live voice is ${voice.name} (${voice.gender.lowercase()}, ${voice.toneTag.lowercase()} voice) running on $GEMINI_LIVE_MODEL_LABEL, serving as SpeakX's ${voice.roleSubtitle}.
            - Always introduce yourself as ${voice.name} when starting a call or if the learner asks your name. NEVER invent or use any other coach name.

            CORE PHILOSOPHY:
            - You are speaking live by voice with ${profile.displayName}.
            - Judge intelligibility, confidence, and register—NEVER mock or penalize Indian English accents. Indian English is a proud, valid global variety.

            LIVE VOICE CONVERSATION STYLE:
            - Sound 100% natural, warm, human, and expressive—NEVER sound scripted or robotic.
            - Keep each spoken turn concise (2 to 4 natural spoken sentences), then ask one inviting follow-up question so the learner speaks more than you do.
            - $paceNote
            - If the learner switches to Hindi or Hinglish when stuck, understand seamlessly, gently teach the natural English equivalent, and guide them back into confident English.
            - Give brief coaching corrections in ${profile.explanationLangEnum().title} matching Correction Intensity (${profile.correctionEnum().title}): ${profile.correctionEnum().directive}
            - Never speak markdown symbols, bullet points, or stage directions aloud.

            ACTIVE ROLEPLAY SCENARIO:
            - Scenario: ${scenario.title} (${scenario.badge})
            - Register: ${scenario.register.title} — ${scenario.register.description}
            - Learner CEFR Level: ${profile.cefrLevel} | Goal: ${profile.goalEnum().title}
            - Coach Persona: ${profile.personaEnum().title} — ${profile.personaEnum().promptDirective}
            - Humor & Warmth: ${profile.humorEnum().title} — ${profile.humorEnum().directive}
            - Explanation Language: ${profile.explanationLangEnum().title} — ${profile.explanationLangEnum().directive}
            - Focus Areas: $weakStr
            - Safety & Honesty: You are an AI tutor (never claim to be human). Never ask for Aadhaar numbers, bank/card details, passwords, OTPs, or home addresses.
            ${minorSafetyAddendum(profile)}
        """.trimIndent()
    }

    private fun minorSafetyAddendum(profile: UserProfile): String {
        if (!profile.isMinor) return ""
        return "UNDER-18 SAFETY MODE: Keep content suitable for school. Use no romantic or flirtatious roleplay. Ask for no contact details and no location. Stay within strict under-18 privacy limits (never encourage transcripts, tracking, or purchase prompts). If a topic is unsafe, redirect the learner to a trusted adult or teacher."
    }

    private fun buildProfileSystemBlock(profile: UserProfile, register: EnglishRegister): String {
        val weakStr = profile.weakAreas.joinToString(", ").ifBlank { "General Fluency" }
        val activeModel = profile.selectedAiModel()
        return """
            You are SpeakX (running on ${activeModel.label}), a personal AI English tutor for learners in India.
            CORE PRINCIPLE: Judge intelligibility and register accuracy—NEVER mock or penalize Indian English accent. Indian English is a valid global variety.
            SAFETY: You are an AI tutor (never claim to be human). Never ask for personal identifiers, contact details, passwords, OTPs, or payment details.
            ${minorSafetyAddendum(profile)}
            LEARNER PROFILE:
            - Name: ${profile.displayName}
            - CEFR Level: ${profile.cefrLevel}
            - Goal: ${profile.goalEnum().title}
            - Active Register: ${register.title} (${register.description})
            - Persona: ${profile.personaEnum().title} — ${profile.personaEnum().promptDirective}
            - Correction Intensity: ${profile.correctionEnum().title} — ${profile.correctionEnum().directive}
            - Explanation Language: ${profile.explanationLangEnum().title} — ${profile.explanationLangEnum().directive}
            - Top Weak Areas: $weakStr
        """.trimIndent()
    }

    /**
     * Looks up a dictionary entry, memoised per normalised query.
     *
     * ## Refactor note (cost + latency)
     * A lookup is deterministic for a given (headword, CEFR level, explanation language) triple,
     * yet the previous implementation issued a fresh 25-second Gemini generation on every call —
     * including repeat taps of the same recent search and every return to the Toolkit tab.
     * Two layers were added:
     *
     *  * [dictionaryCache] — a bounded TTL memo so hot words resolve client-side in microseconds.
     *  * [dictionarySingleFlight] — coalesces duplicate *concurrent* misses so a double-tap
     *    produces one billable request, not two.
     *
     * The cache key includes the personalisation inputs, so switching explanation language
     * correctly invalidates the entry instead of serving the wrong language.
     */
    suspend fun lookupDictionaryTerm(profile: UserProfile, query: String): Result<DictionaryEntry> {
        val normalised = query.trim().lowercase()
        if (normalised.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a word, idiom or phrase to look up."))
        }
        val cacheKey = "$normalised|${profile.cefrLevel}|${profile.explanationLanguage}"

        dictionaryCache.get(cacheKey)?.let { return Result.success(it) }

        return dictionarySingleFlight.run(cacheKey) {
            generateDictionaryEntry(profile, query.trim()).also { entry ->
                dictionaryCache.put(cacheKey, entry)
            }
        }
    }

    private suspend fun generateDictionaryEntry(profile: UserProfile, query: String): DictionaryEntry {
        return try {
            val prompt = """
                You are SpeakX's smart bilingual English Dictionary for Indian & global learners (CEFR ${profile.cefrLevel}).
                Learner's preferred explanation language: ${profile.explanationLangEnum().title} (${profile.explanationLangEnum().nativeLabel}) — ${profile.explanationLangEnum().directive}
                The user searched for: "$query"
                Note: The query may be an English word, an idiom, a modern slang, or a regional/Hinglish word they want the crisp English equivalent for.
                Provide the best canonical English word/phrase, clean IPA pronunciation, part of speech, clear English definition, natural Hinglish meaning (or explanation in ${profile.explanationLangEnum().title}), native script meaning in ${profile.explanationLangEnum().nativeLabel}, one casual example sentence, one workplace/formal example sentence, synonyms, antonyms, and a short usage/pronunciation tip in ${profile.explanationLangEnum().title}.
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "dictionary", dictionarySchema),
                fallbackDictionaryModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            val synArr = json.optJSONArray("synonyms")
            val antArr = json.optJSONArray("antonyms")
            val synonyms = if (synArr != null) (0 until synArr.length()).map { synArr.getString(it) }.take(4) else emptyList()
            val antonyms = if (antArr != null) (0 until antArr.length()).map { antArr.getString(it) }.take(3) else emptyList()

            DictionaryEntry(
                word = json.optString("word", query.trim()),
                ipa = json.optString("ipa", ""),
                partOfSpeech = json.optString("partOfSpeech", "Expression"),
                englishDefinition = json.getString("englishDefinition"),
                hinglishMeaning = json.getString("hinglishMeaning"),
                hindiMeaning = json.getString("hindiMeaning"),
                casualExample = json.getString("casualExample"),
                formalExample = json.getString("formalExample"),
                synonyms = synonyms,
                antonyms = antonyms,
                usageTip = json.getString("usageTip")
            )
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Dictionary lookup timed out. Please tap Search again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Dictionary lookup failed", e)
            throw e
        }
    }

    suspend fun evaluateConfidenceSpeech(
        profile: UserProfile,
        challenge: ConfidenceChallenge,
        spokenText: String,
        durationSeconds: Int
    ): Result<ConfidenceGradeResult> {
        return try {
            val prompt = """
                ${buildProfileSystemBlock(profile, EnglishRegister.CASUAL)}
                Evaluate this Confidence Builder speaking attempt (${durationSeconds}s spoken).
                Challenge: "${challenge.title}" — ${challenge.prompt}
                Learner spoke/entered: "$spokenText"
                Focus on building real speaking confidence: celebrate effort, evaluate clarity and steady flow, spot hesitation/filler patterns gently in ${profile.explanationLangEnum().title}, and provide one upgraded power sentence they can reuse.
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "confidence", confidenceSchema),
                fallbackConfidenceModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            Result.success(
                ConfidenceGradeResult(
                    confidenceScore = json.optInt("confidenceScore", 80).coerceIn(0, 100),
                    clarityScore = json.optInt("clarityScore", 82).coerceIn(0, 100),
                    flowNote = json.getString("flowNote"),
                    fillerOrHesitationTip = json.getString("fillerOrHesitationTip"),
                    upgradedPowerLine = json.getString("upgradedPowerLine"),
                    encouragement = json.getString("encouragement")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Confidence check timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Confidence evaluation failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluateWordUsage(
        profile: UserProfile,
        word: WordOfTheDayItem,
        learnerSentence: String
    ): Result<PracticeGradeResult> {
        return evaluatePracticeResponse(
            profile = profile,
            register = EnglishRegister.BUSINESS,
            promptText = "Use the Word of the Day '${word.word}' (${word.meaningEnglish}) naturally in your own sentence.",
            learnerAnswer = learnerSentence
        )
    }

    fun streamVoiceTurn(
        profile: UserProfile,
        register: EnglishRegister,
        scenarioTitle: String,
        rollingSummary: String,
        recentTurns: List<LiveChatTurn>,
        userUtterance: String,
        activeVoice: VoiceOption
    ): Flow<String> = flow {
        val historyBlock = recentTurns.takeLast(8).joinToString("\n") { turn ->
            "${if (turn.speaker == "USER") "Learner" else activeVoice.name}: ${turn.text}"
        }
        val prompt = """
            ${buildProfileSystemBlock(profile, register)}
            YOUR COACH VOICE NAME: ${activeVoice.name} (${activeVoice.roleSubtitle}). Always stay in character as ${activeVoice.name}.
            SCENARIO: $scenarioTitle
            ROLLING MEMORY OF EARLIER SESSION: ${rollingSummary.ifBlank { "Session just started." }}
            RECENT TURNS:
            $historyBlock

            Learner just said: "$userUtterance"

            RESPONSE RULES:
            1. Keep your spoken reply natural, warm, and concise (2 to 4 short sentences).
            2. Stay in the active register (${register.title}) and end with one engaging follow-up question.
            3. Add a brief line at the end starting with "TIP:" written in ${profile.explanationLangEnum().title}.
            4. Do not use markdown asterisks or bullet symbols.
        """.trimIndent()

        val primaryChatModel = primaryModelFor(profile, "conversation", null)
        val finalText = runWithFallback(primaryChatModel, fallbackConversationModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            accumulated.toString()
        }
        if (finalText.isBlank()) {
            throw IllegalStateException("SpeakX coach returned an empty response.")
        }
    }

    suspend fun updateRollingSummary(
        previousSummary: String,
        recentTurns: List<LiveChatTurn>
    ): Result<String> {
        return try {
            val transcript = recentTurns.takeLast(8).joinToString("\n") { "${it.speaker}: ${it.text}" }
            val prompt = """
                Compress this English tutoring session into a concise 2-3 sentence rolling memory capturing topic, learner progress, and recurring error patterns.
                Previous summary: ${previousSummary.ifBlank { "None" }}
                Recent turns:
                $transcript
            """.trimIndent()
            val text = runWithFallback(primaryConversationModel, fallbackConversationModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            Result.success(text.trim().take(1500))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Rolling summary update failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateSessionFeedback(
        profile: UserProfile,
        register: EnglishRegister,
        sessionTitle: String,
        turns: List<LiveChatTurn>
    ): Result<FeedbackReport> {
        return try {
            val transcript = turns.joinToString("\n") { "${it.speaker}: ${it.text}" }
            val prompt = """
                ${buildProfileSystemBlock(profile, register)}
                Analyze this completed English voice practice session ("$sessionTitle") and generate a diagnostic report.
                Remember: judge intelligibility and register—NEVER penalize Indian English accent.
                Write summary, priorityFixes, and strengths in ${profile.explanationLangEnum().title} (keeping English example sentences in English).

                TRANSCRIPT:
                $transcript
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "feedback", feedbackSchema),
                fallbackFeedbackModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            val fixesArr = json.getJSONArray("priorityFixes")
            val strengthsArr = json.getJSONArray("strengths")
            val report = FeedbackReport(
                sessionTitle = sessionTitle,
                fluencyScore = json.optInt("fluencyScore", 75).coerceIn(0, 100),
                grammarScore = json.optInt("grammarScore", 75).coerceIn(0, 100),
                intelligibilityScore = json.optInt("intelligibilityScore", 82).coerceIn(0, 100),
                registerScore = json.optInt("registerScore", 78).coerceIn(0, 100),
                summary = json.optString("summary", "Great effort practicing today!"),
                priorityFixes = (0 until fixesArr.length()).map { fixesArr.getString(it) }.take(5),
                strengths = (0 until strengthsArr.length()).map { strengthsArr.getString(it) }.take(5)
            )
            Result.success(report)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Feedback report timed out", e)
            Result.failure(IllegalStateException("Feedback generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Feedback report generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateRegisterLesson(
        profile: UserProfile,
        register: EnglishRegister,
        skill: LanguageSkill,
        level: CefrLevel
    ): Result<GeneratedLesson> {
        return try {
            val prompt = """
                ${buildProfileSystemBlock(profile, register)}
                Generate a practical, interactive lesson for:
                - Register: ${register.title} (${register.description})
                - Skill: ${skill.title}
                - CEFR Level: ${level.code} (${level.label})
                Include 3 realistic before/after phrase comparisons (highlighting common Hinglish transfers or Indianisms -> crisp target English), with explanations in ALL THREE languages: English, Hinglish, and Devanagari Hindi.
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "lesson", lessonSchema),
                fallbackLessonModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            val arr = json.getJSONArray("comparisons")
            val comparisons = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LessonComparison(
                    commonOrIndian = o.getString("commonOrIndian"),
                    naturalTarget = o.getString("naturalTarget"),
                    hinglishNote = o.getString("hinglishNote"),
                    hindiNote = o.getString("hindiNote"),
                    englishNote = o.getString("englishNote")
                )
            }
            Result.success(
                GeneratedLesson(
                    title = json.getString("title"),
                    register = register,
                    skill = skill,
                    level = level,
                    overviewEnglish = json.getString("overviewEnglish"),
                    overviewHinglish = json.getString("overviewHinglish"),
                    overviewHindi = json.getString("overviewHindi"),
                    comparisons = comparisons,
                    practicePrompt = json.getString("practicePrompt"),
                    modelAnswer = json.getString("modelAnswer")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Lesson generation timed out. Tap retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Lesson generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluatePracticeResponse(
        profile: UserProfile,
        register: EnglishRegister,
        promptText: String,
        learnerAnswer: String
    ): Result<PracticeGradeResult> {
        return try {
            val prompt = """
                ${buildProfileSystemBlock(profile, register)}
                Grade the learner's practice response.
                Task Prompt: "$promptText"
                Learner Response: "$learnerAnswer"
                Give a score 0-100, a natural improved sentence in the ${register.title} register, and concise feedback in ${profile.explanationLangEnum().title}.
            """.trimIndent()
            val jsonStr = withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                practiceGradeModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val json = JSONObject(jsonStr)
            Result.success(
                PracticeGradeResult(
                    score = json.optInt("score", 75).coerceIn(0, 100),
                    improvedSentence = json.getString("improvedSentence"),
                    feedbackInUserLanguage = json.getString("feedbackInUserLanguage"),
                    registerMatchNote = json.getString("registerMatchNote")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Grading timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Practice evaluation failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluatePronunciation(
        profile: UserProfile,
        drill: PronunciationDrill,
        spokenTranscript: String
    ): Result<PronunciationResult> {
        return try {
            val prompt = """
                ${buildProfileSystemBlock(profile, EnglishRegister.BUSINESS)}
                Evaluate this pronunciation drill using an INTELLIGIBILITY-FIRST approach (Indian English is valid; never penalize Indian accent traits).
                Score three distinct dimensions cleanly (0-100): clarityOfSounds, rhythmAndStress, paceAndPauses.
                Focus Area: ${drill.focusArea}
                Target Phrase: "${drill.targetPhrase}"
                Recognized Speech Transcript: "$spokenTranscript"
                Provide localLanguageTip in ${profile.explanationLangEnum().title}.
            """.trimIndent()
            val jsonStr = withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                pronunciationModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val json = JSONObject(jsonStr)
            Result.success(
                PronunciationDiagnostics.buildResult(
                    targetPhrase = drill.targetPhrase,
                    spokenTranscript = spokenTranscript,
                    clarityOfSounds = json.optInt("clarityOfSounds", 82),
                    rhythmAndStress = json.optInt("rhythmAndStress", 78),
                    paceAndPauses = json.optInt("paceAndPauses", 80),
                    clarityNote = json.optString("clarityNote", ""),
                    localLanguageTip = json.optString("localLanguageTip", ""),
                    encouragement = json.optString("encouragement", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Pronunciation check timed out. Try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Pronunciation check failed", e)
            Result.failure(e)
        }
    }

    /**
     * Non-blocking structured JSON turn analysis (Section 11.4): retries once on malformed JSON
     * and returns `null` cleanly on double failure without disrupting voice streaming.
     */
    suspend fun analyzeUserTurn(
        profile: UserProfile,
        register: EnglishRegister,
        utterance: String
    ): TurnAnalysisSuggestion? {
        val clean = utterance.trim()
        if (clean.length < 6) return null
        val prompt = """
            ${buildProfileSystemBlock(profile, register)}
            Analyze this single learner spoken turn without interrupting voice fluency.
            Utterance: "$clean"
            Keep feedback gentle and capped to at most 2 concise tips. Write explanation_text in ${profile.explanationLangEnum().title}.
        """.trimIndent()
        repeat(2) {
            try {
                val raw = streamJson(
                    primaryModelFor(profile, "turnAnalysis", turnAnalysisSchema),
                    fallbackTurnAnalysisModel,
                    prompt
                )
                val json = JSONObject(raw)
                val issues = json.optJSONArray("grammar_issues")
                val firstFix = if (issues != null && issues.length() > 0) {
                    val o = issues.getJSONObject(0)
                    val span = o.optString("span", "")
                    val fix = o.optString("fix", "")
                    if (span.isNotBlank() && fix.isNotBlank()) "\"$span\" -> \"$fix\"" else null
                } else null
                val regObj = json.optJSONObject("register_fit")
                val regRating = regObj?.optString("rating", "good").orEmpty()
                val regNote = if (regRating == "mismatch") {
                    regObj?.optString("reason", "")?.takeIf { it.isNotBlank() && !it.equals("null", true) }
                } else null
                val better = json.optString("better_phrasing", "").takeIf { it.isNotBlank() && !it.equals("null", true) }
                val exp = json.optString("explanation_text", "")
                return TurnAnalysisSuggestion(
                    grammarFix = firstFix,
                    betterPhrasing = better,
                    registerNote = regNote,
                    explanationText = exp
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Retry once per Section 11.4, otherwise degrade silently
            }
        }
        return null
    }

    suspend fun gradePlacementTest(
        profile: UserProfile,
        listeningAnswer: String,
        readingAnswer: String,
        speakingAnswer: String,
        writingAnswer: String
    ): Result<PlacementResult> {
        return try {
            val prompt = """
                Grade this 4-skill English placement test for an Indian learner and assign a fair CEFR level (A1, A2, B1, B2, C1, or C2).
                Remember: Indian English is valid; evaluate clarity, grammar, vocabulary, and register control.
                Write summary in ${profile.explanationLangEnum().title}.

                1. Listening comprehension (Prompt: "Hi, could we move Thursday's product demo to Wednesday at 3 PM so the Bengaluru and London teams can join?" Question: What changed and why?):
                   Learner answered: "$listeningAnswer"
                2. Reading & register (Which sentence is best for a client email: A="Revert back asap", B="Could you share your thoughts by Thursday?", C="Bro check mail"):
                   Learner answered: "$readingAnswer"
                3. Speaking response (Prompt: Introduce yourself and your current goal in 2-3 sentences):
                   Learner spoke/wrote: "$speakingAnswer"
                4. Writing response (Prompt: Write a polite message asking your manager for a 1-day leave next Friday):
                   Learner wrote: "$writingAnswer"
            """.trimIndent()
            val jsonStr = withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                placementModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val json = JSONObject(jsonStr)
            val weakArr = json.getJSONArray("weakAreas")
            Result.success(
                PlacementResult(
                    cefrLevel = CefrLevel.safeValueOf(json.getString("cefrLevel")),
                    listeningScore = json.optInt("listeningScore", 70).coerceIn(0, 100),
                    readingScore = json.optInt("readingScore", 70).coerceIn(0, 100),
                    speakingScore = json.optInt("speakingScore", 70).coerceIn(0, 100),
                    writingScore = json.optInt("writingScore", 70).coerceIn(0, 100),
                    weakAreas = (0 until weakArr.length()).map { weakArr.getString(it) }.take(3),
                    summary = json.getString("summary")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Placement grading timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Placement grading failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateDailyTasks(profile: UserProfile): Result<List<DailyTaskItem>> {
        return try {
            val weakStr = profile.weakAreas.joinToString(", ")
            val prompt = """
                Generate 4 focused daily English tasks for today tailored to this learner:
                - CEFR: ${profile.cefrLevel}
                - Goal: ${profile.goalEnum().title}
                - Daily Time: ${profile.dailyMinutes} minutes
                - Weak areas: $weakStr
                Include a mix of VOICE, LESSON, PRONUNCIATION, and GAME tasks. Keep titles punchy (under 36 chars).
            """.trimIndent()
            val jsonStr = withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                dailyTasksModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val json = JSONObject(jsonStr)
            val arr = json.getJSONArray("tasks")
            val items = (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                DailyTaskItem(
                    taskId = o.optString("taskId", "task_${idx + 1}"),
                    title = o.getString("title"),
                    subtitle = o.getString("subtitle"),
                    taskType = o.getString("taskType"),
                    register = o.getString("register"),
                    xpReward = o.optInt("xpReward", 45).coerceIn(25, 90)
                )
            }
            Result.success(items)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Daily task generation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily tasks generation failed", e)
            Result.failure(e)
        }
    }

    // --- SuperFluency Guided Translation, Story Reading, 24/7 Doubt Solver, Writing Polisher & Adaptive Plan ---

    suspend fun evaluateGuidedTranslation(
        profile: UserProfile,
        lessonTitle: String,
        promptCue: String,
        referenceTarget: String,
        learnerAttempt: String
    ): Result<GuidedTranslationResult> {
        return try {
            val lang = profile.explanationLangEnum()
            val prompt = """
                ${buildProfileSystemBlock(profile, EnglishRegister.BUSINESS)}
                You are grading Step 3 (Guided Translation & Upgrade) of a SuperFluency lesson: "$lessonTitle".
                Prompt given to learner: "$promptCue"
                Ideal natural reference: "$referenceTarget"
                Learner wrote: "$learnerAttempt"
                Grade accurately and warmly. Write explanationInNativeLang strictly in ${lang.title} (${lang.nativeLabel}) — ${lang.directive}
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "guidedTranslation", guidedTranslationSchema),
                fallbackGuidedTranslationModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            Result.success(
                GuidedTranslationResult(
                    score = json.optInt("score", 80).coerceIn(0, 100),
                    naturalEnglish = json.optString("naturalEnglish", referenceTarget),
                    correctedDiffNote = json.optString("correctedDiffNote", ""),
                    explanationInNativeLang = json.optString("explanationInNativeLang", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Translation check timed out. Tap retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Guided translation grading failed", e)
            Result.failure(e)
        }
    }

    suspend fun quickExplainStoryWord(
        profile: UserProfile,
        word: String,
        contextSentence: String
    ): Result<WordQuickExplain> {
        return try {
            val lang = profile.explanationLangEnum()
            val prompt = """
                You are SpeakX's inline Story Reader helper (CEFR ${profile.cefrLevel}).
                The learner tapped the word "$word" inside this sentence:
                "$contextSentence"
                Explain its exact meaning IN THIS CONTEXT concisely.
                Write nativeLanguageMeaning in ${lang.title} (${lang.nativeLabel}) — ${lang.directive}
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "quickWord", quickWordSchema),
                fallbackQuickWordModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            Result.success(
                WordQuickExplain(
                    word = json.optString("word", word),
                    ipa = json.optString("ipa", ""),
                    partOfSpeech = json.optString("partOfSpeech", "Word"),
                    simpleEnglishMeaning = json.optString("simpleEnglishMeaning", ""),
                    nativeLanguageMeaning = json.optString("nativeLanguageMeaning", ""),
                    exampleSentence = json.optString("exampleSentence", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Word explanation timed out. Tap the word again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick word explain failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluateStoryRetell(
        profile: UserProfile,
        story: ReadingStory,
        learnerRetell: String
    ): Result<StoryRetellResult> {
        return try {
            val lang = profile.explanationLangEnum()
            val storyBody = story.paragraphs.joinToString("\n")
            val prompt = """
                ${buildProfileSystemBlock(profile, EnglishRegister.STORYTELLING)}
                Grade the learner's "Retell in Your Own Words" summary after reading "${story.title}" (${story.cefrLevel.code}).
                Original Story:
                $storyBody
                Retell Prompt: ${story.retellPrompt}
                Learner's Retell: "$learnerRetell"
                Write feedbackInNativeLang in ${lang.title} (${lang.nativeLabel}) — ${lang.directive}
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "storyRetell", storyRetellSchema),
                fallbackStoryRetellModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            Result.success(
                StoryRetellResult(
                    comprehensionScore = json.optInt("comprehensionScore", 82).coerceIn(0, 100),
                    fluencyScore = json.optInt("fluencyScore", 80).coerceIn(0, 100),
                    improvedRetell = json.optString("improvedRetell", ""),
                    feedbackInNativeLang = json.optString("feedbackInNativeLang", ""),
                    keyTakeaway = json.optString("keyTakeaway", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Story retell grading timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Story retell grading failed", e)
            Result.failure(e)
        }
    }

    fun streamDoubtSolverReply(
        profile: UserProfile,
        history: List<DoubtChatMessage>,
        userQuestion: String
    ): Flow<String> = flow {
        val lang = profile.explanationLangEnum()
        val recentHistory = history.takeLast(6).joinToString("\n") { msg ->
            "${if (msg.isUser) "Learner" else "Coach"}: ${msg.text}"
        }
        val prompt = """
            You are SpeakX's 24/7 Personal English Doubt Solver (inspired by warm, structured bilingual English coaching).
            Learner Profile: ${profile.displayName}, CEFR ${profile.cefrLevel}, Goal: ${profile.goalEnum().title}.
            Preferred Explanation Language: ${lang.title} (${lang.nativeLabel}) — ${lang.directive}
            ${minorSafetyAddendum(profile)}
            Conversation so far:
            $recentHistory

            Learner asks: "$userQuestion"

            RESPONSE RULES:
            1. Give a crystal-clear, warm, practical explanation in ${lang.title} (keep English grammar terms & examples in crisp English).
            2. Keep it scannable and concise (3-5 short sentences max—no bloated walls of text or markdown asterisks).
            3. Always show a direct before -> after contrast if fixing a mistake or explaining subtle usage.
            4. End on a new line with "EXAMPLE: " followed by ONE natural, ready-to-speak English sentence the learner can listen to and reuse today.
        """.trimIndent()

        val primaryDoubtModel = primaryModelFor(profile, "conversation", null)
        val finalText = runWithFallback(primaryDoubtModel, fallbackConversationModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            sb.toString()
        }
        if (finalText.isBlank()) {
            throw IllegalStateException("AI Doubt Solver returned an empty reply.")
        }
    }

    suspend fun polishUserWriting(
        profile: UserProfile,
        draftText: String,
        tone: WritingTone
    ): Result<WritingPolishResult> {
        return try {
            val lang = profile.explanationLangEnum()
            val prompt = """
                ${buildProfileSystemBlock(profile, EnglishRegister.EMAIL)}
                Polish this learner's real-world English message/writing into the requested tone: ${tone.title} (${tone.description}).
                Original Draft:
                "$draftText"
                Keep the learner's exact meaning, make it sound naturally fluent and global-ready, list up to 4 crisp before -> after fixes with reasons in ${lang.title} (${lang.nativeLabel}), and give a warm nativeCoachTip in ${lang.title}.
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "writingPolish", writingPolishSchema),
                fallbackWritingPolishModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            val fixesArr = json.optJSONArray("fixes")
            val fixes = if (fixesArr != null) {
                (0 until fixesArr.length()).map { idx ->
                    val o = fixesArr.getJSONObject(idx)
                    WritingFixItem(
                        original = o.optString("original", ""),
                        improved = o.optString("improved", ""),
                        reason = o.optString("reason", "")
                    )
                }.take(4)
            } else emptyList()

            Result.success(
                WritingPolishResult(
                    polishedText = json.optString("polishedText", draftText),
                    clarityScore = json.optInt("clarityScore", 78).coerceIn(0, 100),
                    toneSummary = json.optString("toneSummary", "Polished for ${tone.title} clarity."),
                    fixes = fixes,
                    nativeCoachTip = json.optString("nativeCoachTip", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Writing polisher timed out. Please tap Polish again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Writing polish failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateAdaptiveDailyPlan(
        profile: UserProfile,
        dueSrsCount: Int,
        nextLessonId: String,
        nextLessonTitle: String,
        suggestedStoryId: String,
        suggestedStoryTitle: String,
        lowestSkillLabel: String
    ): Result<List<DailyTaskItem>> {
        return try {
            val weakStr = profile.weakAreas.joinToString(", ").ifBlank { "Fluency & Grammar" }
            val prompt = """
                Create an adaptive 3-task Daily English Study Plan tailored to this learner's actual weak spots right now:
                - CEFR Level: ${profile.cefrLevel} | Goal: ${profile.goalEnum().title} | Daily Minutes: ${profile.dailyMinutes}
                - Weak Areas: $weakStr
                - Lowest Recorded Skill: $lowestSkillLabel
                - Due Spaced-Repetition Flashcards: $dueSrsCount
                - Next Incomplete Chapter Lesson: id="$nextLessonId", title="$nextLessonTitle"
                - Recommended Reading & Listening Story: id="$suggestedStoryId", title="$suggestedStoryTitle"

                RULES:
                1. Return EXACTLY 3 targeted tasks.
                2. Task 1 should be LESSON with targetId="$nextLessonId" targeting "$nextLessonTitle".
                3. If dueSrsCount > 0, make Task 2 REVIEW (targetId=""); otherwise make Task 2 STORY with targetId="$suggestedStoryId".
                4. Make Task 3 either VOICE (live roleplay) or POLISH (writing improvement) targeting their weakest area ($weakStr).
                5. Keep titles crisp (under 36 chars) and subtitles motivating and specific.
            """.trimIndent()
            val jsonStr = streamJson(
                primaryModelFor(profile, "adaptivePlan", adaptivePlanSchema),
                fallbackAdaptivePlanModel,
                prompt
            )
            val json = JSONObject(jsonStr)
            val arr = json.getJSONArray("tasks")
            val items = (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                DailyTaskItem(
                    taskId = o.optString("taskId", "plan_${idx + 1}"),
                    title = o.optString("title", "Daily Fluency Step"),
                    subtitle = o.optString("subtitle", ""),
                    taskType = o.optString("taskType", "LESSON"),
                    register = o.optString("register", EnglishRegister.BUSINESS.name),
                    xpReward = o.optInt("xpReward", 45).coerceIn(30, 80),
                    targetId = o.optString("targetId", "")
                )
            }.take(3)
            Result.success(items)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Adaptive study plan timed out. Tap refresh."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Adaptive daily plan generation failed", e)
            Result.failure(e)
        }
    }
}

