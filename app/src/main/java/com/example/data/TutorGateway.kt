package com.example.data

/**
 * Compatibility facade delegating to the single [SpeakXTutorService] so callers like
 * [com.example.ui.ReadingModeScreen] do not touch Firebase AI Logic directly.
 */
class TutorGateway(private val service: SpeakXTutorService) {

    suspend fun reply(
        turns: List<Pair<Boolean, String>>,
        level: String = UserRepository.DEFAULT_LEVEL,
        lessonTopic: String = "",
        anchor: AnchorLanguage = AnchorLanguage.HINGLISH,
        previousSummary: String = ""
    ): String? = when (val result = service.reply(turns, level, lessonTopic, anchor, previousSummary)) {
        is TutorResult.Success -> result.value
        is TutorResult.Failure -> null
    }

    suspend fun translate(lines: List<String>): List<String>? = when (val result = service.translate(lines)) {
        is TutorResult.Success -> result.value
        is TutorResult.Failure -> null
    }
}
