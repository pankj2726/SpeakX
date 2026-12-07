package com.example.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [TutorReplyParser].
 *
 * These two parsers decide what gets *spoken aloud* by TTS. A parsing slip shows up as the
 * learner hearing "TIP colon" or the literal word "EXAMPLE" read out, which is both embarrassing
 * and disruptive during a speaking drill — yet neither parser had a single test.
 */
class TutorReplyParserTest {

    // ---------------------------------------------------------------- coach tips

    @Test
    fun `reply without a tag is spoken whole`() {
        val (spoken, tip) = TutorReplyParser.splitCoachTip("That was a strong answer, well done.")
        assertEquals("That was a strong answer, well done.", spoken)
        assertEquals("", tip)
    }

    @Test
    fun `tip tag is split off the spoken line`() {
        val (spoken, tip) = TutorReplyParser.splitCoachTip(
            "Great use of the past perfect. TIP: Try 'had been working' next time."
        )
        assertEquals("Great use of the past perfect.", spoken)
        assertEquals("Try 'had been working' next time.", tip)
    }

    @Test
    fun `tag matching is case insensitive`() {
        val (spoken, tip) = TutorReplyParser.splitCoachTip("Nice. tip: soften your tone")
        assertEquals("Nice.", spoken)
        assertEquals("soften your tone", tip)
    }

    @Test
    fun `text before the tag is never spoken with the tip attached`() {
        val (spoken, _) = TutorReplyParser.splitCoachTip("Sentence one. TIP: hidden guidance")
        assertTrue("the control token must not leak into the spoken line", !spoken.contains("TIP"))
    }

    @Test
    fun `a trailing tag with no content does not empty the spoken line`() {
        // Streamed responses can be truncated right after the token.
        val (spoken, tip) = TutorReplyParser.splitCoachTip("You handled that well. TIP:")
        assertEquals("You handled that well.", spoken)
        assertEquals("", tip)
    }

    @Test
    fun `blank input yields no speech`() {
        val (spoken, tip) = TutorReplyParser.splitCoachTip("   ")
        assertEquals("", spoken)
        assertEquals("", tip)
    }

    @Test
    fun `tip may contain colons without truncating`() {
        val (_, tip) = TutorReplyParser.splitCoachTip("Fine. TIP: say it like this: I'd rather not.")
        assertEquals("say it like this: I'd rather not.", tip)
    }

    @Test
    fun `only the first tag splits the reply`() {
        val (spoken, tip) = TutorReplyParser.splitCoachTip("A. TIP: one TIP: two")
        assertEquals("A.", spoken)
        assertEquals("one TIP: two", tip)
    }

    // ---------------------------------------------------------------- doubt examples

    @Test
    fun `doubt answer without an example tag keeps everything`() {
        val (answer, example) = TutorReplyParser.splitDoubtExample("'Prepone' isn't standard English.")
        assertEquals("'Prepone' isn't standard English.", answer)
        assertEquals("", example)
    }

    @Test
    fun `example tag is split off and unquoted`() {
        val (answer, example) = TutorReplyParser.splitDoubtExample(
            "Use 'bring forward' instead. EXAMPLE: \"Let's bring the meeting forward.\""
        )
        assertEquals("Use 'bring forward' instead.", answer)
        assertEquals("Let's bring the meeting forward.", example)
    }

    @Test
    fun `straight and single quotes are both stripped from the example`() {
        val (_, example1) = TutorReplyParser.splitDoubtExample("x EXAMPLE: \"quoted\"")
        val (_, example2) = TutorReplyParser.splitDoubtExample("x EXAMPLE: 'single'")
        assertEquals("quoted", example1)
        assertEquals("single", example2)
    }

    @Test
    fun `example tag is case insensitive`() {
        val (answer, example) = TutorReplyParser.splitDoubtExample("Because. example: I did it.")
        assertEquals("Because.", answer)
        assertEquals("I did it.", example)
    }

    @Test
    fun `answer text never leaks the example token`() {
        val (answer, _) = TutorReplyParser.splitDoubtExample("Explanation here. EXAMPLE: sample")
        assertTrue(!answer.contains("EXAMPLE", ignoreCase = true))
    }

    @Test
    fun `empty example tag yields an empty example not an empty answer`() {
        val (answer, example) = TutorReplyParser.splitDoubtExample("Real explanation. EXAMPLE:")
        assertEquals("Real explanation.", answer)
        assertEquals("", example)
    }
}
