package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Sx

/**
 * Central registry for all 127 native VectorDrawable editorial illustrations
 * imported from SpeakX_Complete_SVG_Pack.zip (320 x 240, 4:3 transparent).
 */
object SpeakXIllustrations {

    /** 12 Chapter Cover illustrations mapped semantically to chapters.json IDs & titles. */
    val chapterCovers: Map<String, Int> = mapOf(
        "ch-1" to R.drawable.ill_ch_speaking_pronunciation,
        "ch-2" to R.drawable.ill_ch_sentence_building_basics,
        "ch-3" to R.drawable.ill_ch_present_tense_mastery,
        "ch-4" to R.drawable.ill_ch_past_tense_mastery,
        "ch-5" to R.drawable.ill_ch_future_tense_mastery,
        "ch-6" to R.drawable.ill_ch_modals_politeness,
        "ch-7" to R.drawable.ill_ch_active_passive_voice,
        "ch-8" to R.drawable.ill_ch_direct_indirect_speech,
        "ch-9" to R.drawable.ill_ch_connectors_phrasal_verbs,
        "ch-10" to R.drawable.ill_ch_daily_situations_india_global,
        "ch-11" to R.drawable.ill_ch_idioms_slangs_expressions,
        "ch-12" to R.drawable.ill_ch_workplace_interviews_fluency
    )

    /** 72 Lesson illustrations mapped 1:1 to chapters.json lesson IDs (`c1-l1`..`c12-l6`).
     *  All 127 full-colour illustrations come from the approved SpeakX Colour Prototype pack. */
    val lessons: Map<String, Int> = mapOf(
        "c1-l1" to R.drawable.ill_c01_l1, "c1-l2" to R.drawable.ill_c01_l2, "c1-l3" to R.drawable.ill_c01_l3,
        "c1-l4" to R.drawable.ill_c01_l4, "c1-l5" to R.drawable.ill_c01_l5, "c1-l6" to R.drawable.ill_c01_l6,
        "c2-l1" to R.drawable.ill_c02_l1, "c2-l2" to R.drawable.ill_c02_l2, "c2-l3" to R.drawable.ill_c02_l3,
        "c2-l4" to R.drawable.ill_c02_l4, "c2-l5" to R.drawable.ill_c02_l5, "c2-l6" to R.drawable.ill_c02_l6,
        "c3-l1" to R.drawable.ill_c03_l1, "c3-l2" to R.drawable.ill_c03_l2, "c3-l3" to R.drawable.ill_c03_l3,
        "c3-l4" to R.drawable.ill_c03_l4, "c3-l5" to R.drawable.ill_c03_l5, "c3-l6" to R.drawable.ill_c03_l6,
        "c4-l1" to R.drawable.ill_c04_l1, "c4-l2" to R.drawable.ill_c04_l2, "c4-l3" to R.drawable.ill_c04_l3,
        "c4-l4" to R.drawable.ill_c04_l4, "c4-l5" to R.drawable.ill_c04_l5, "c4-l6" to R.drawable.ill_c04_l6,
        "c5-l1" to R.drawable.ill_c05_l1, "c5-l2" to R.drawable.ill_c05_l2, "c5-l3" to R.drawable.ill_c05_l3,
        "c5-l4" to R.drawable.ill_c05_l4, "c5-l5" to R.drawable.ill_c05_l5, "c5-l6" to R.drawable.ill_c05_l6,
        "c6-l1" to R.drawable.ill_c06_l1, "c6-l2" to R.drawable.ill_c06_l2, "c6-l3" to R.drawable.ill_c06_l3,
        "c6-l4" to R.drawable.ill_c06_l4, "c6-l5" to R.drawable.ill_c06_l5, "c6-l6" to R.drawable.ill_c06_l6,
        "c7-l1" to R.drawable.ill_c07_l1, "c7-l2" to R.drawable.ill_c07_l2, "c7-l3" to R.drawable.ill_c07_l3,
        "c7-l4" to R.drawable.ill_c07_l4, "c7-l5" to R.drawable.ill_c07_l5, "c7-l6" to R.drawable.ill_c07_l6,
        "c8-l1" to R.drawable.ill_c08_l1, "c8-l2" to R.drawable.ill_c08_l2, "c8-l3" to R.drawable.ill_c08_l3,
        "c8-l4" to R.drawable.ill_c08_l4, "c8-l5" to R.drawable.ill_c08_l5, "c8-l6" to R.drawable.ill_c08_l6,
        "c9-l1" to R.drawable.ill_c09_l1, "c9-l2" to R.drawable.ill_c09_l2, "c9-l3" to R.drawable.ill_c09_l3,
        "c9-l4" to R.drawable.ill_c09_l4, "c9-l5" to R.drawable.ill_c09_l5, "c9-l6" to R.drawable.ill_c09_l6,
        "c10-l1" to R.drawable.ill_c10_l1, "c10-l2" to R.drawable.ill_c10_l2, "c10-l3" to R.drawable.ill_c10_l3,
        "c10-l4" to R.drawable.ill_c10_l4, "c10-l5" to R.drawable.ill_c10_l5, "c10-l6" to R.drawable.ill_c10_l6,
        "c11-l1" to R.drawable.ill_c11_l1, "c11-l2" to R.drawable.ill_c11_l2, "c11-l3" to R.drawable.ill_c11_l3,
        "c11-l4" to R.drawable.ill_c11_l4, "c11-l5" to R.drawable.ill_c11_l5, "c11-l6" to R.drawable.ill_c11_l6,
        "c12-l1" to R.drawable.ill_c12_l1, "c12-l2" to R.drawable.ill_c12_l2, "c12-l3" to R.drawable.ill_c12_l3,
        "c12-l4" to R.drawable.ill_c12_l4, "c12-l5" to R.drawable.ill_c12_l5, "c12-l6" to R.drawable.ill_c12_l6
    )

    /** 10 Games & Labs illustrations. */
    val games: List<Int> = listOf(
        R.drawable.ill_game_9_type_quiz_lab,
        R.drawable.ill_game_games_labs,
        R.drawable.ill_game_grammar_challenge,
        R.drawable.ill_game_idiom_clues,
        R.drawable.ill_game_idioms,
        R.drawable.ill_game_mistake_notebook,
        R.drawable.ill_game_speaking_challenge,
        R.drawable.ill_game_tense_machine,
        R.drawable.ill_game_weekly_test,
        R.drawable.ill_game_word_match_timer
    )

    /** 9 Study Libraries & Studios illustrations. */
    val libraries: List<Int> = listOf(
        R.drawable.ill_lib_books,
        R.drawable.ill_lib_dictionary,
        R.drawable.ill_lib_dictionary_library,
        R.drawable.ill_lib_grammar,
        R.drawable.ill_lib_library,
        R.drawable.ill_lib_listening,
        R.drawable.ill_lib_notebook,
        R.drawable.ill_lib_study_libraries_studios,
        R.drawable.ill_lib_translate
    )

    /** 5 Today's Tasks illustrations. */
    val tasks: List<Int> = listOf(
        R.drawable.ill_task_describe_yesterday,
        R.drawable.ill_task_give_a_60_sec_opinion,
        R.drawable.ill_task_read_a_classic_excerpt,
        R.drawable.ill_task_read_save_2_words,
        R.drawable.ill_task_today_s_tasks
    )

    /** 14 Profile & Account illustrations. */
    val profile: List<Int> = listOf(
        R.drawable.ill_prof_account,
        R.drawable.ill_prof_check_for_updates,
        R.drawable.ill_prof_drive_cloud_backup,
        R.drawable.ill_prof_learning,
        R.drawable.ill_prof_learning_preferences,
        R.drawable.ill_prof_level_a1,
        R.drawable.ill_prof_privacy_security,
        R.drawable.ill_prof_saved_library,
        R.drawable.ill_prof_score,
        R.drawable.ill_prof_sign_out,
        R.drawable.ill_prof_streak,
        R.drawable.ill_prof_this_week,
        R.drawable.ill_prof_voice_tutor,
        R.drawable.ill_prof_words
    )

    /** 5 Navigation editorial spot illustrations. */
    val navigation: List<Int> = listOf(
        R.drawable.ill_nav_home,
        R.drawable.ill_nav_learn,
        R.drawable.ill_nav_live,
        R.drawable.ill_nav_practice,
        R.drawable.ill_nav_profile
    )

    @DrawableRes
    fun chapterCoverRes(chapterId: String, title: String = ""): Int {
        chapterCovers[chapterId]?.let { return it }
        val t = title.lowercase()
        return when {
            "pronunciation" in t || "sound" in t -> R.drawable.ill_ch_speaking_pronunciation
            "sentence" in t -> R.drawable.ill_ch_sentence_building_basics
            "present" in t -> R.drawable.ill_ch_present_tense_mastery
            "past" in t -> R.drawable.ill_ch_past_tense_mastery
            "future" in t -> R.drawable.ill_ch_future_tense_mastery
            "modal" in t || "polite" in t -> R.drawable.ill_ch_modals_politeness
            "passive" in t || "active" in t -> R.drawable.ill_ch_active_passive_voice
            "indirect" in t || "direct" in t || "speech" in t -> R.drawable.ill_ch_direct_indirect_speech
            "connector" in t || "phrasal" in t -> R.drawable.ill_ch_connectors_phrasal_verbs
            "daily" in t || "situation" in t -> R.drawable.ill_ch_daily_situations_india_global
            "idiom" in t || "slang" in t -> R.drawable.ill_ch_idioms_slangs_expressions
            "workplace" in t || "interview" in t -> R.drawable.ill_ch_workplace_interviews_fluency
            else -> R.drawable.ill_nav_learn
        }
    }

    @DrawableRes
    fun lessonArtRes(lessonId: String, chapterId: String = ""): Int =
        lessons[lessonId] ?: chapterCoverRes(chapterId)

    @DrawableRes
    fun practiceTileRes(title: String): Int = when (title.trim().lowercase()) {
        "9-type quiz lab" -> R.drawable.ill_game_9_type_quiz_lab
        "word-match timer" -> R.drawable.ill_game_word_match_timer
        "idiom clues" -> R.drawable.ill_game_idiom_clues
        "idiom practice", "idioms" -> R.drawable.ill_game_idioms
        "grammar challenge" -> R.drawable.ill_game_grammar_challenge
        "tense machine" -> R.drawable.ill_game_tense_machine
        "speaking challenge" -> R.drawable.ill_game_speaking_challenge
        "weekly test" -> R.drawable.ill_game_weekly_test
        "trivia sprint" -> R.drawable.ill_game_games_labs
        "mistake notebook" -> R.drawable.ill_game_mistake_notebook
        "grammar" -> R.drawable.ill_lib_grammar
        "dictionary & library" -> R.drawable.ill_lib_dictionary_library
        "dictionary" -> R.drawable.ill_lib_dictionary
        "library" -> R.drawable.ill_lib_library
        "translate" -> R.drawable.ill_lib_translate
        "books" -> R.drawable.ill_lib_books
        "listening" -> R.drawable.ill_lib_listening
        "notebook" -> R.drawable.ill_lib_notebook
        else -> R.drawable.ill_game_games_labs
    }

    @DrawableRes
    fun taskArtRes(title: String): Int {
        val t = title.lowercase()
        return when {
            "save 2" in t || "read & save" in t -> R.drawable.ill_task_read_save_2_words
            "60-sec" in t || "opinion" in t -> R.drawable.ill_task_give_a_60_sec_opinion
            "classic" in t || "excerpt" in t || "gutenberg" in t -> R.drawable.ill_task_read_a_classic_excerpt
            "yesterday" in t -> R.drawable.ill_task_describe_yesterday
            "pronunciation" in t || "shadow" in t -> R.drawable.ill_ch_speaking_pronunciation
            "interview" in t -> R.drawable.ill_ch_workplace_interviews_fluency
            "library" in t || "saved words" in t -> R.drawable.ill_prof_saved_library
            "course" in t -> R.drawable.ill_nav_learn
            "grammar" in t || "repeat" in t -> R.drawable.ill_game_grammar_challenge
            "warm-up" in t || "chat" in t -> R.drawable.ill_nav_live
            else -> R.drawable.ill_task_today_s_tasks
        }
    }

    @DrawableRes
    fun profileRowRes(title: String): Int = when {
        title.equals("Saved Library", ignoreCase = true) -> R.drawable.ill_prof_saved_library
        title.equals("Learning Preferences", ignoreCase = true) -> R.drawable.ill_prof_learning_preferences
        title.equals("Voice & Tutor", ignoreCase = true) -> R.drawable.ill_prof_voice_tutor
        title.equals("Privacy & Security", ignoreCase = true) -> R.drawable.ill_prof_privacy_security
        title.contains("Update", ignoreCase = true) -> R.drawable.ill_prof_check_for_updates
        title.contains("Drive", ignoreCase = true) || title.contains("Backup", ignoreCase = true) || title.contains("Supabase", ignoreCase = true) -> R.drawable.ill_prof_drive_cloud_backup
        title.contains("About", ignoreCase = true) -> R.drawable.ill_prof_account
        else -> R.drawable.ill_prof_learning
    }
}

/**
 * Renders a SpeakX 4:3 editorial illustration seamlessly blended onto any surface
 * (transparent outer background + zero sticker box border on #FFFFFF or pastel cards).
 */
@Composable
fun EditorialSvgArt(
    @DrawableRes resId: Int,
    contentDescription: String?,
    width: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    cornerRadius: Dp = 12.dp,
    padding: Dp = 0.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBg = when {
        containerColor != Color.Transparent -> containerColor
        Sx.isDark -> Color.Transparent
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .width(width)
            .aspectRatio(4f / 3f)
            .clip(shape)
            .then(if (effectiveBg != Color.Transparent) Modifier.background(effectiveBg) else Modifier)
            .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .then(if (Sx.isDark) Modifier.drawBehind {
                drawRect(Brush.radialGradient(listOf(Color(0x709BABC3), Color(0x409BABC3),
                    Color.Transparent), center = center, radius = size.minDimension * .61f))
            } else Modifier)
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        MotionArtwork(resId, contentDescription, Modifier.fillMaxSize())
    }
}
