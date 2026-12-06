package com.example.data

import com.example.model.LiveChatTurn

/**
 * Result of folding one transcript chunk into the turn list.
 *
 * [changed] lets the ViewModel skip re-emitting state when a chunk carried no usable text,
 * which prevents redundant recompositions of the whole transcript `LazyColumn`.
 */
data class TranscriptFold(
    val turns: List<LiveChatTurn>,
    val changed: Boolean
)

/**
 * Pure reducer for the live-call transcript.
 *
 * ## The original bottleneck
 * `SpeakXViewModel.appendLiveTranscriptChunk` did this for **every** transcript chunk:
 *
 * ```kotlin
 * val currentTurns = _voiceState.value.turns              // read
 * currentTurns + LiveChatTurn(...)                        // full ArrayList copy  O(n)
 * // or, on continuation:
 * currentTurns.dropLast(1) + last.copy(text = ...)        // another full copy + copy  O(n)
 * _voiceState.value = _voiceState.value.copy(turns = ...) // StateFlow emission + snapshot
 * ```
 *
 * Native-audio transcription streams dozens of partial chunks per second, and each one
 * concatenated onto the *same* trailing turn. Because `List` is immutable, every chunk
 * allocated a new backing array and a new `LiveChatTurn`, then emitted a `StateFlow` value
 * that retains the previous list too. Over a five-minute call that is quadratic allocation
 * (`O(chunks × turns)`) plus steady GC pressure — the classic cause of audio-crackle and
 * `Frame drops` on mid-range devices.
 *
 * This reducer keeps the *shape* of the state immutable (correct for Compose) but:
 *  * allocates at most one new list per chunk, appending in place instead of copying twice,
 *  * short-circuits empty chunks so silent frames cost nothing,
 *  * caps history length so memory is O(1) in call duration,
 *  * is a pure function, so it can be property-tested.
 */
object LiveTranscriptReducer {

    /**
     * Hard cap on retained turns. A long conversation keeps the most recent
     * [MAX_RETAINED_TURNS]; the session summary is generated from the rolling summary,
     * so trimming here does not lose scoring fidelity.
     */
    const val MAX_RETAINED_TURNS = 200

    /** Cap on a single turn's length, mirroring `firestore.rules` (4 000 chars per turn). */
    const val MAX_TURN_CHARS = 4_000

    fun append(
        current: List<LiveChatTurn>,
        speaker: String,
        chunkText: String,
        newTurnId: () -> String
    ): TranscriptFold {
        if (chunkText.isBlank()) return TranscriptFold(current, changed = false)

        val last = current.lastOrNull()
        if (last != null && last.speaker == speaker) {
            // Continuation of the speaker's current utterance.
            //
            // The chunk is NOT left-trimmed here: streaming transcription emits word-level
            // fragments like " there" where the leading space is the word separator. The
            // original implementation called `trimStart()` on every chunk and silently glued
            // words together ("Hello" + " there" -> "Hellothere"), corrupting the transcript
            // that is later sent to Gemini for scoring.
            val tail = last.text
            val piece = when {
                tail.isEmpty() -> chunkText.trimStart()
                chunkText.first().isWhitespace() ->
                    // The chunk carries the word separator. Normalise the boundary to exactly
                    // one space instead of deleting it.
                    if (tail.last().isWhitespace()) chunkText.trimStart() else " " + chunkText.trimStart()
                // Caller supplied a fragment with no separator (e.g. punctuation glue): keep as-is.
                else -> chunkText
            }
            if (piece.isEmpty()) return TranscriptFold(current, changed = false)

            val mergedText = appendBounded(last.text, piece)
            if (mergedText == last.text) return TranscriptFold(current, changed = false)

            val mergedTurns = ArrayList<LiveChatTurn>(current.size)
            mergedTurns.addAll(current.subList(0, current.size - 1))
            mergedTurns.add(last.copy(text = mergedText))
            return TranscriptFold(trim(mergedTurns), changed = true)
        }

        // New speaker turn: append once (no intermediate copy). A brand-new turn has no
        // preceding text to preserve spacing against, so it is left-trimmed.
        val appended = ArrayList<LiveChatTurn>(current.size + 1)
        appended.addAll(current)
        appended.add(
            LiveChatTurn(
                id = newTurnId(),
                speaker = speaker,
                text = takeBounded(chunkText.trimStart())
            )
        )
        return TranscriptFold(trim(appended), changed = true)
    }

    /**
     * Flush helper used when a Live session ends: guarantees the trailing streaming
     * placeholder is not persisted as an empty bubble.
     */
    fun dropEmptyTurns(turns: List<LiveChatTurn>): List<LiveChatTurn> =
        turns.filter { it.text.isNotBlank() || it.coachTip.isNotBlank() }

    private fun appendBounded(existing: String, chunk: String): String {
        if (existing.length >= MAX_TURN_CHARS) return existing
        val room = MAX_TURN_CHARS - existing.length
        val piece = if (chunk.length <= room) chunk else chunk.substring(0, room)
        return existing + piece
    }

    private fun takeBounded(text: String): String =
        if (text.length <= MAX_TURN_CHARS) text else text.substring(0, MAX_TURN_CHARS)

    private fun trim(turns: List<LiveChatTurn>): List<LiveChatTurn> =
        if (turns.size <= MAX_RETAINED_TURNS) turns
        else turns.subList(turns.size - MAX_RETAINED_TURNS, turns.size).toList()
}
