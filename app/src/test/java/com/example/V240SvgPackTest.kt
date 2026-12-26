package com.example

import com.example.ui.components.SpeakXIllustrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V240SvgPackTest {

    @Test
    fun all127EditorialVectorIllustrationsAreRegisteredAndDistinct() {
        assertEquals(12, SpeakXIllustrations.chapterCovers.size)
        assertEquals(12, SpeakXIllustrations.chapterCovers.values.distinct().size)
        assertEquals(72, SpeakXIllustrations.lessons.size)
        assertEquals(72, SpeakXIllustrations.lessons.values.distinct().size)
        assertEquals(10, SpeakXIllustrations.games.distinct().size)
        assertEquals(9, SpeakXIllustrations.libraries.distinct().size)
        assertEquals(5, SpeakXIllustrations.tasks.distinct().size)
        assertEquals(14, SpeakXIllustrations.profile.distinct().size)
        assertEquals(5, SpeakXIllustrations.navigation.distinct().size)

        val total = SpeakXIllustrations.chapterCovers.values +
            SpeakXIllustrations.lessons.values +
            SpeakXIllustrations.games +
            SpeakXIllustrations.libraries +
            SpeakXIllustrations.tasks +
            SpeakXIllustrations.profile +
            SpeakXIllustrations.navigation
        assertEquals(127, total.distinct().size)
        assertTrue(total.all { it != 0 })
    }

    @Test
    fun semanticChapterAndPracticeMappingsResolveExpectedArtwork() {
        assertEquals(R.drawable.ill_ch_speaking_pronunciation, SpeakXIllustrations.chapterCoverRes("ch-1"))
        assertEquals(R.drawable.ill_ch_sentence_building_basics, SpeakXIllustrations.chapterCoverRes("ch-2"))
        assertEquals(R.drawable.ill_ch_present_tense_mastery, SpeakXIllustrations.chapterCoverRes("ch-3"))
        assertEquals(R.drawable.ill_ch_idioms_slangs_expressions, SpeakXIllustrations.chapterCoverRes("ch-11"))
        assertEquals(R.drawable.ill_c01_l1, SpeakXIllustrations.lessonArtRes("c1-l1", "ch-1"))
        assertEquals(R.drawable.ill_c03_l1, SpeakXIllustrations.lessonArtRes("c3-l1", "ch-3"))
        assertEquals(R.drawable.ill_game_9_type_quiz_lab, SpeakXIllustrations.practiceTileRes("9-Type Quiz Lab"))
        assertEquals(R.drawable.ill_lib_dictionary_library, SpeakXIllustrations.practiceTileRes("Dictionary & Library"))
        assertEquals(R.drawable.ill_game_grammar_challenge, SpeakXIllustrations.practiceTileRes("Grammar Challenge"))
        assertEquals(R.drawable.ill_game_idiom_clues, SpeakXIllustrations.practiceTileRes("Idiom Clues"))
        assertEquals(R.drawable.ill_task_read_save_2_words, SpeakXIllustrations.taskArtRes("Read & save 2 words"))
        assertEquals(R.drawable.ill_prof_drive_cloud_backup, SpeakXIllustrations.profileRowRes("Drive Cloud Backup"))
    }
}
