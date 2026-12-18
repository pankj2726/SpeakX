package com.example.data

import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.PlacementResult

/**
 * Pure Kotlin 4-skill placement baseline evaluator.
 *
 * Used for:
 * 1. Pre-sign-in placement on AuthScreen (Section 8.1) without requiring network/backend calls or
 *    consuming unauthenticated paid model quota.
 * 2. Deterministic offline/timeout fallback when post-sign-in Gemini placement grading is unavailable.
 */
object PlacementEvaluator {

    fun evaluate(
        listeningAnswer: String,
        readingChoice: String,
        speakingAnswer: String,
        writingAnswer: String,
        explanationLanguage: ExplanationLanguage = ExplanationLanguage.HINGLISH
    ): PlacementResult {
        val listeningScore = scoreListening(listeningAnswer)
        val readingScore = scoreReading(readingChoice)
        val speakingScore = scoreSpeaking(speakingAnswer)
        val writingScore = scoreWriting(writingAnswer)

        val avg = (listeningScore + readingScore + speakingScore + writingScore) / 4
        val cefrLevel = when {
            avg >= 90 -> CefrLevel.C1
            avg >= 78 -> CefrLevel.B2
            avg >= 62 -> CefrLevel.B1
            avg >= 45 -> CefrLevel.A2
            else -> CefrLevel.A1
        }

        val rankedSkills = listOf(
            "Listening Comprehension" to listeningScore,
            "Formal Register" to readingScore,
            "Spoken Fluency" to speakingScore,
            "Workplace Writing" to writingScore
        ).sortedBy { it.second }

        val weakAreas = rankedSkills
            .take(3)
            .map { it.first }

        val summary = when (explanationLanguage) {
            ExplanationLanguage.HINDI ->
                "आपका प्रारंभिक स्तर ${cefrLevel.code} (${cefrLevel.label}) आंका गया है। मुख्य फोकस: ${weakAreas.firstOrNull() ?: "Spoken Fluency"}।"
            ExplanationLanguage.HINGLISH ->
                "Aapka starting level ${cefrLevel.code} (${cefrLevel.label}) set hua hai. Sabse pehle ${weakAreas.firstOrNull() ?: "Spoken Fluency"} par focus karenge."
            else ->
                "Your starting baseline is ${cefrLevel.code} (${cefrLevel.label}). Your study plan will prioritize ${weakAreas.firstOrNull() ?: "Spoken Fluency"}."
        }

        return PlacementResult(
            cefrLevel = cefrLevel,
            listeningScore = listeningScore,
            readingScore = readingScore,
            speakingScore = speakingScore,
            writingScore = writingScore,
            weakAreas = weakAreas,
            summary = summary
        )
    }

    private fun scoreListening(answer: String): Int {
        val norm = answer.trim().lowercase()
        if (norm.isBlank() || norm == "no response provided") return 25
        var score = 40
        if ("wednesday" in norm || "wed" in norm) score += 20
        if ("3 pm" in norm || "3pm" in norm || "3:00" in norm) score += 15
        if ("bengaluru" in norm || "bangalore" in norm || "london" in norm || "both" in norm || "team" in norm) score += 15
        if ("demo" in norm || "earlier" in norm || "moved" in norm || "reschedule" in norm) score += 10
        return score.coerceIn(25, 96)
    }

    private fun scoreReading(choice: String): Int = when (choice.trim().uppercase()) {
        "B" -> 92
        "A" -> 54
        "C" -> 36
        else -> 40
    }

    private fun scoreSpeaking(answer: String): Int {
        val clean = answer.trim()
        if (clean.isBlank() || clean.equals("no response provided", ignoreCase = true)) return 28
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lower = clean.lowercase()
        var score = when {
            words.size >= 24 -> 76
            words.size >= 14 -> 66
            words.size >= 6 -> 52
            else -> 38
        }
        if ("goal" in lower || "want" in lower || "learn" in lower || "improve" in lower || "work" in lower || "study" in lower) {
            score += 10
        }
        if (!lower.startsWith("myself ")) {
            score += 6
        }
        return score.coerceIn(28, 94)
    }

    private fun scoreWriting(answer: String): Int {
        val clean = answer.trim()
        if (clean.isBlank() || clean.equals("no response provided", ignoreCase = true)) return 28
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lower = clean.lowercase()
        var score = when {
            words.size >= 18 -> 70
            words.size >= 10 -> 58
            words.size >= 5 -> 45
            else -> 34
        }
        if ("please" in lower || "could" in lower || "would" in lower || "request" in lower || "kindly" in lower) {
            score += 14
        }
        if ("leave" in lower || "friday" in lower || "day off" in lower) {
            score += 8
        }
        return score.coerceIn(28, 94)
    }
}
