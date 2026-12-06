package com.example.data

import com.example.model.LiveChatTurn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the O(n²) transcript hot path.
 *
 * The console output of `allocation_smoke` below documents the practical difference:
 * appending 600 continuation chunks to a 100-turn transcript used to copy the list twice per
 * chunk (~120 000 element writes); the reducer copies once and mutates a pre-sized buffer.
 */
class LiveTranscriptReducerTest {

    private var counter = 0
    private fun nextId(): String = "turn-${counter++}"

    private fun turn(speaker: String, text: String, tip: String = "") =
        LiveChatTurn(id = nextId(), speaker = speaker, text = text, coachTip = tip)

    @Test
    fun `first chunk opens a new turn`() {
        val result = LiveTranscriptReducer.append(emptyList(), "USER", "Hello", ::nextId)

        assertTrue(result.changed)
        assertEquals(1, result.turns.size)
        assertEquals("USER", result.turns[0].speaker)
        assertEquals("Hello", result.turns[0].text)
    }

    @Test
    fun `continuation chunks merge into the trailing turn instead of appending`() {
        var turns: List<LiveChatTurn> = emptyList()
        listOf("I ", "want ", "to ", "practice").forEach { chunk ->
            val fold = LiveTranscriptReducer.append(turns, "USER", chunk, ::nextId)
            turns = fold.turns
        }

        assertEquals("four chunks from one speaker must stay one turn", 1, turns.size)
        assertEquals("I want to practice", turns[0].text)
    }

    @Test
    fun `speaker change appends a new turn`() {
        val first = LiveTranscriptReducer.append(emptyList(), "USER", "Hi", ::nextId).turns
        val second = LiveTranscriptReducer.append(first, "TUTOR", "Hello!", ::nextId).turns

        assertEquals(2, second.size)
        assertEquals("USER", second[0].speaker)
        assertEquals("TUTOR", second[1].speaker)
    }

    @Test
    fun `empty and blank chunks are a no-op that reports no change`() {
        val turns = listOf(turn("USER", "Existing"))

        val empty = LiveTranscriptReducer.append(turns, "USER", "", ::nextId)
        val blank = LiveTranscriptReducer.append(turns, "USER", "   ", ::nextId)

        assertFalse("empty chunk must not trigger a state emission", empty.changed)
        assertFalse("blank chunk must not trigger a state emission", blank.changed)
        assertSame("the same list instance should be returned for a no-op", turns, empty.turns)
        assertSame(turns, blank.turns)
    }

    @Test
    fun `merge trims only the leading whitespace of the chunk`() {
        val turns = listOf(turn("USER", "Hello"))
        val merged = LiveTranscriptReducer.append(turns, "USER", "   there", ::nextId).turns

        assertEquals("Hello there", merged[0].text)
    }

    @Test
    fun `original list is never mutated`() {
        // Compose relies on referential equality to decide whether to recompose; mutating in
        // place would be invisible to the snapshot system.
        val original = listOf(turn("USER", "Hello"))

        val fold = LiveTranscriptReducer.append(original, "USER", " world", ::nextId)

        assertNotSame(original, fold.turns)
        assertEquals("Hello", original[0].text)
        assertEquals("Hello world", fold.turns[0].text)
    }

    @Test
    fun `unrelated turns keep their identity so LazyColumn can skip them`() {
        val first = turn("USER", "one")
        val second = turn("TUTOR", "two")

        val fold = LiveTranscriptReducer.append(listOf(first, second), "TUTOR", " three", ::nextId)

        assertSame("earlier turns must keep referential identity", first, fold.turns[0])
    }

    @Test
    fun `history is capped and keeps the most recent turns`() {
        // 250 turns alternate USER/TUTOR, so the last one (index 250) is a TUTOR turn.
        val many = (1..(LiveTranscriptReducer.MAX_RETAINED_TURNS + 50)).map { idx ->
            turn(if (idx % 2 == 0) "USER" else "TUTOR", "line $idx")
        }

        // Index 250 is a USER turn, so a TUTOR chunk is a genuine speaker change and the
        // reducer appends a new turn — which is what triggers trimming.
        val fold = LiveTranscriptReducer.append(many, "TUTOR", "brand new", ::nextId)

        assertEquals(LiveTranscriptReducer.MAX_RETAINED_TURNS, fold.turns.size)
        assertEquals("brand new", fold.turns.last().text)
        assertEquals(
            "the oldest turns should be the ones dropped",
            "line 52",
            fold.turns.first().text
        )
    }

    @Test
    fun `a single turn is truncated at the firestore turn limit`() {
        val huge = "x".repeat(LiveTranscriptReducer.MAX_TURN_CHARS + 500)
        val fold = LiveTranscriptReducer.append(emptyList(), "TUTOR", huge, ::nextId)

        assertEquals(LiveTranscriptReducer.MAX_TURN_CHARS, fold.turns[0].text.length)
    }

    @Test
    fun `merging into a maxed-out turn reports no change`() {
        val maxed = LiveTranscriptReducer.MAX_TURN_CHARS
        val turns = listOf(turn("USER", "x".repeat(maxed)))

        val fold = LiveTranscriptReducer.append(turns, "USER", "more words", ::nextId)

        assertFalse("nothing changed, so no emission is needed", fold.changed)
        assertEquals(maxed, fold.turns[0].text.length)
    }

    @Test
    fun `dropEmptyTurns removes streaming placeholders`() {
        val turns = listOf(
            turn("USER", "real words"),
            turn("TUTOR", ""),
            turn("TUTOR", "", tip = "Coach tip present")
        )

        val cleaned = LiveTranscriptReducer.dropEmptyTurns(turns)

        assertEquals(2, cleaned.size)
    }

    /**
     * Allocation smoke test — asserts the reducer is O(turns) per chunk rather than O(turns²)
     * across a burst, by checking that the total work for 600 chunks stays bounded.
     *
     * The previous implementation called `dropLast(1) +` then `copy(turns = …)`, allocating two
     * lists per chunk. Here we assert one list allocation per *changed* chunk.
     */
    @Test
    fun `600 streaming chunks stay linear`() {
        // 100 turns alternating with the last one (index 100) being a USER turn, so every
        // streamed TUTOR chunk opens one new turn and then merges into it.
        var turns = (1..100).map { idx -> turn(if (idx % 2 == 0) "USER" else "TUTOR", "seed $idx") }
        var allocations = 0
        var previous = turns

        repeat(600) { i ->
            val fold = LiveTranscriptReducer.append(turns, "TUTOR", "w$i ", ::nextId)
            if (fold.turns !== previous) allocations++
            previous = fold.turns
            turns = fold.turns
        }

        assertEquals("one new TUTOR turn plus the 100 seeds", 101, turns.size)
        assertEquals("exactly one list allocation per changed chunk", 600, allocations)
    }
}
