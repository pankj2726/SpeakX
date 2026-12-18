package com.example.data

import com.example.model.PronunciationResult

/**
 * Normalizes pronunciation feedback into 3 meaningful intelligibility diagnostics:
 * 1) Clarity of sounds
 * 2) Rhythm & stress
 * 3) Pace & pauses
 * along with explicit "What you said" vs "What tutor heard" comparison.
 * Accent traits are never penalized when meaning is clear (Section 4.1).
 */
object PronunciationDiagnostics {

    fun buildResult(
        targetPhrase: String,
        spokenTranscript: String,
        clarityOfSounds: Int,
        rhythmAndStress: Int,
        paceAndPauses: Int,
        clarityNote: String,
        localLanguageTip: String,
        encouragement: String
    ): PronunciationResult {
        val cleanTarget = targetPhrase.trim()
        val cleanSpoken = spokenTranscript.trim()
        val clampedClarity = clarityOfSounds.coerceIn(0, 100)
        val clampedRhythm = rhythmAndStress.coerceIn(0, 100)
        val clampedPace = paceAndPauses.coerceIn(0, 100)

        val intelligibility = ((clampedClarity * 0.45) + (clampedRhythm * 0.30) + (clampedPace * 0.25))
            .toInt()
            .coerceIn(0, 100)

        return PronunciationResult(
            intelligibilityScore = intelligibility,
            rhythmScore = ((clampedRhythm + clampedPace) / 2).coerceIn(0, 100),
            clarityNote = clarityNote.ifBlank {
                "Focus on clear word endings and steady phrasing rather than changing your natural accent."
            },
            localLanguageTip = localLanguageTip.ifBlank {
                "Pause briefly after the key verb so listeners follow every point."
            },
            encouragement = encouragement.ifBlank {
                "Your Indian English voice is valid—keep prioritizing clarity and confidence."
            },
            clarityOfSounds = clampedClarity,
            rhythmAndStress = clampedRhythm,
            paceAndPauses = clampedPace,
            whatYouSaid = cleanSpoken.ifBlank { cleanTarget },
            whatTutorHeard = inferTutorHeardPhrase(cleanTarget, cleanSpoken, clampedClarity)
        )
    }

    internal fun inferTutorHeardPhrase(
        targetPhrase: String,
        spokenTranscript: String,
        clarityScore: Int
    ): String {
        val cleanSpoken = spokenTranscript.trim()
        if (cleanSpoken.isBlank()) return targetPhrase.trim()
        if (clarityScore >= 80 && cleanSpoken.equals(targetPhrase.trim(), ignoreCase = true)) {
            return cleanSpoken
        }
        return cleanSpoken
    }
}
