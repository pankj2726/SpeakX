package com.example.data

/**
 * Pure-Kotlin scoring & retry engine for all 9 SpeakX content/v1 question types:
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

    fun pickBalancedRound(
        pool: List<DsQuestion>,
        size: Int = 9,
        missedIds: Set<String> = emptySet()
    ): List<DsQuestion> {
        if (pool.isEmpty()) return emptyList()
        val missedFirst = pool.filter { it.id in missedIds }
        val byType = pool.groupBy { it.type }
        val round = mutableListOf<DsQuestion>()
        val used = mutableSetOf<String>()
        for (q in missedFirst.take(2)) {
            if (used.add(q.id)) round.add(q)
        }
        // Guarantee diversity: pick up to one question of each available type first.
        for ((_, items) in byType) {
            if (round.size >= size) break
            val candidate = items.firstOrNull { it.id !in used }
            if (candidate != null && used.add(candidate.id)) {
                round.add(candidate)
            }
        }
        for (q in pool) {
            if (round.size >= size) break
            if (used.add(q.id)) round.add(q)
        }
        return round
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
