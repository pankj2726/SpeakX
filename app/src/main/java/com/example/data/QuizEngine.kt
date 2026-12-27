package com.example.data

import java.util.Random

/**
 * Pure-Kotlin scoring, anti-repeat selection & retry engine for all 9 SpeakX QuestionBank types:
 * multiple_choice, fill_in_the_blank, match_pairs, reorder_words,
 * hindi_to_english, english_to_hindi, listening_tts, idiom_in_context, error_correction.
 */
object QuizEngine {

    data class ResultSummary(
        val total: Int,
        val correct: Int,
        val missedIds: List<String>
    ) {
        val percent: Int get() = if (total <= 0) 0 else ((correct * 100.0) / total).toInt()
        val xp: Int get() = correct * 5
    }

    data class PickResult(
        val quizId: String,
        val sessionId: String,
        val questions: List<DsQuestion>,
        val cycleReset: Boolean,
        val unseenAvailable: Int
    )

    fun isChoiceType(type: String): Boolean = type in setOf(
        "multiple_choice",
        "fill_in_the_blank",
        "hindi_to_english",
        "english_to_hindi",
        "listening_tts",
        "idiom_in_context",
        "error_correction"
    )

    fun checkChoiceAnswer(question: DsQuestion, picked: String): Boolean =
        picked.trim().equals(question.correctAnswer.trim(), ignoreCase = false)

    fun checkReorderAnswer(question: DsQuestion, assembledTokens: List<String>): Boolean =
        assembledTokens.joinToString(" ").trim()
            .replace(Regex("\\s+"), " ")
            .equals(question.correctAnswer.trim().replace(Regex("\\s+"), " "), ignoreCase = true)

    fun checkMatchPairsAnswer(question: DsQuestion, matchedPairs: Map<String, String>): Boolean {
        if (question.pairs.isEmpty()) return false
        return question.pairs.all { (left, right) -> matchedPairs[left] == right }
    }

    /**
     * Picks a balanced round across available question types while EXCLUDING [seenIds] first
     * so back-to-back rounds never repeat the same questions until the unseen pool is exhausted.
     * Up to 2 missed review items are prioritized first (outside [seenIds] when possible, or first
     * for deterministic spaced retry when explicitly missed).
     */
    fun pickBalancedRound(
        pool: List<DsQuestion>,
        size: Int = 9,
        missedIds: Set<String> = emptySet(),
        seenIds: Set<String> = emptySet(),
        seed: Long = 0L
    ): List<DsQuestion> {
        if (pool.isEmpty() || size <= 0) return emptyList()
        val rng = if (seed == 0L) null else Random(seed)
        fun List<DsQuestion>.maybeShuffle(): List<DsQuestion> =
            if (rng == null) this else this.shuffled(rng)

        val unseenPool = pool.filter { it.id !in seenIds }
        val activePool = if (unseenPool.isNotEmpty()) unseenPool else pool
        val activeOrdered = activePool.maybeShuffle()
        val missedFirst = pool.filter { it.id in missedIds && (it.id !in seenIds || unseenPool.size < size) }
            .ifEmpty { if (unseenPool.isEmpty()) pool.filter { it.id in missedIds } else emptyList() }
            .maybeShuffle()

        val byType = activeOrdered.groupBy { it.type }
        val typeOrder = if (rng == null) byType.keys.toList() else byType.keys.toList().shuffled(rng)

        val round = mutableListOf<DsQuestion>()
        val used = mutableSetOf<String>()

        for (q in missedFirst.take(2)) {
            if (round.size >= size) break
            if (used.add(q.id)) round.add(q)
        }
        // Guarantee type diversity: pick up to one fresh question per type first.
        for (type in typeOrder) {
            if (round.size >= size) break
            val candidate = byType[type]?.firstOrNull { it.id !in used }
            if (candidate != null && used.add(candidate.id)) {
                round.add(candidate)
            }
        }
        // Fill remaining slots with fresh unseen items first.
        for (q in activeOrdered) {
            if (round.size >= size) break
            if (used.add(q.id)) round.add(q)
        }
        // If unseen pool had fewer than `size`, top up from full shuffled pool so round stays complete.
        if (round.size < size && activePool.size < pool.size) {
            for (q in pool.maybeShuffle()) {
                if (round.size >= size) break
                if (used.add(q.id)) round.add(q)
            }
        }
        return round
    }

    /**
     * Scoped fresh question picker used by EVERY quiz, game, and lesson screen across SpeakX.
     * Supports filtering by chapterId, lessonId, and question types, and generates a readable session ID.
     */
    fun pickForQuiz(
        pool: List<DsQuestion>,
        quizId: String,
        size: Int = 9,
        missedIds: Set<String> = emptySet(),
        seenIds: Set<String> = emptySet(),
        seed: Long = System.nanoTime(),
        typesFilter: Set<String> = emptySet(),
        chapterId: String? = null,
        lessonId: String? = null
    ): PickResult {
        val scoped = pool.filter { q ->
            (typesFilter.isEmpty() || q.type in typesFilter) &&
                (chapterId.isNullOrBlank() || q.chapterId == chapterId || q.lessonId.startsWith(chapterId.replace("ch-", "c") + "-")) &&
                (lessonId.isNullOrBlank() || q.lessonId == lessonId)
        }
        val effectivePool = if (scoped.isNotEmpty()) scoped else pool
        val unseenCount = effectivePool.count { it.id !in seenIds }
        val cycleReset = effectivePool.isNotEmpty() && unseenCount == 0
        val effectiveSeen = if (cycleReset) emptySet() else seenIds
        val picked = pickBalancedRound(
            pool = effectivePool,
            size = size,
            missedIds = missedIds,
            seenIds = effectiveSeen,
            seed = seed
        )
        return PickResult(
            quizId = quizId,
            sessionId = generateLocalSessionId(quizId, seed),
            questions = picked,
            cycleReset = cycleReset,
            unseenAvailable = if (cycleReset) effectivePool.size else unseenCount
        )
    }

    fun generateLocalSessionId(quizId: String, seed: Long = System.nanoTime()): String {
        val suffix = java.lang.Long.toUnsignedString(seed xor 0x5A3C9E17L, 36).takeLast(6).padStart(6, '0')
        return "${quizId.take(28)}-$suffix"
    }

    fun summarize(questions: List<DsQuestion>, answersCorrect: Map<String, Boolean>): ResultSummary {
        val correct = questions.count { answersCorrect[it.id] == true }
        val missed = questions.filter { answersCorrect[it.id] == false }.map { it.id }
        return ResultSummary(total = questions.size, correct = correct, missedIds = missed)
    }

    fun typeLabel(type: String): String = when (type) {
        "multiple_choice" -> "MULTIPLE CHOICE"
        "fill_in_the_blank" -> "FILL IN BLANK"
        "match_pairs" -> "MATCH PAIRS"
        "reorder_words" -> "REORDER WORDS"
        "hindi_to_english" -> "HINDI -> ENGLISH"
        "english_to_hindi" -> "ENGLISH -> HINDI"
        "listening_tts" -> "LISTENING"
        "idiom_in_context" -> "IDIOM IN CONTEXT"
        "error_correction" -> "ERROR FIX"
        else -> type.replace('_', ' ').uppercase()
    }
}
