package com.example.data

/**
 * Lightweight offline word-difficulty tiering and AnkiDroid TSV export helper,
 * inspired by open-source language-learning tools (`Vuizur/awesome-language-learning`:
 * `wordfreq` frequency tiering + `tatoeba-to-anki` deck export).
 */
object WordDifficultyHelper {
    enum class Tier(val label: String, val tag: String) {
        COMMON("Common", "common"),
        INTERMEDIATE("Intermediate", "intermediate"),
        ADVANCED("Advanced", "advanced")
    }

    // High-frequency everyday English core words (A1–A2) to avoid tagging common words as difficult.
    private val coreWords = setOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with",
        "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what", "so", "up", "out", "if",
        "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "no", "just", "him",
        "know", "take", "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also", "back", "after", "use",
        "two", "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these",
        "give", "day", "most", "us", "very", "here", "help", "talk", "home", "read", "book", "write", "word",
        "speak", "listen", "learn", "today", "night", "morning", "water", "food", "tea", "friend", "family",
        "house", "room", "door", "school", "office", "happy", "easy", "hard", "small", "large", "big", "long",
        "short", "high", "low", "open", "close", "start", "stop", "walk", "run", "live", "love", "need", "feel"
    )

    private val advancedSuffixes = listOf(
        "tion", "sion", "ment", "ness", "ity", "ance", "ence", "able", "ible", "ous", "ious", "eous",
        "ical", "ization", "isation", "ology", "phobia", "graphy", "scopy"
    )

    fun tierOf(rawWord: String): Tier {
        val clean = rawWord.lowercase().replace(Regex("[^a-z]"), "")
        if (clean.isEmpty() || clean.length <= 4 || clean in coreWords) return Tier.COMMON
        if (clean.length >= 10 || (clean.length >= 8 && advancedSuffixes.any { clean.endsWith(it) })) {
            return Tier.ADVANCED
        }
        return Tier.INTERMEDIATE
    }

    fun shouldGloss(rawWord: String): Boolean = tierOf(rawWord) != Tier.COMMON

    /**
     * Generates an Anki / AnkiDroid-compatible TSV deck (`Front\tBack\tTags`).
     * Imports directly via Anki → Import file with tab separator.
     */
    fun buildAnkiTsv(words: List<SavedWord>): String {
        val header = "#separator:tab\n#html:false\n#tags column:3\n"
        val rows = words.mapNotNull { w ->
            val word = cleanField(w.word)
            if (word.isEmpty()) return@mapNotNull null
            val frontParts = buildList {
                add(word)
                if (w.ipa.isNotBlank()) add("[${cleanField(w.ipa)}]")
                if (w.partOfSpeech.isNotBlank()) add("(${cleanField(w.partOfSpeech)})")
            }
            val backParts = buildList {
                if (w.translation.isNotBlank()) add("${cleanField(w.targetLanguage)}: ${cleanField(w.translation)}")
                if (w.definition.isNotBlank()) add(cleanField(w.definition))
                if (w.example.isNotBlank()) add("Example: ${cleanField(w.example)}")
                if (w.sourceTitle.isNotBlank()) add("Source: ${cleanField(w.sourceTitle)}")
            }
            val tier = tierOf(word).tag
            val tags = listOf("speakx", tier).joinToString(" ")
            "${frontParts.joinToString(" ")}\t${backParts.joinToString(" | ")}\t$tags"
        }
        return header + rows.joinToString("\n")
    }

    private fun cleanField(raw: String): String =
        raw.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
}
