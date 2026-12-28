package com.example.ui.components

import android.animation.ValueAnimator
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.view.View
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.R
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Native WebP playback. Never allocate an animated decoder for previews or reduced motion. */
@Composable
internal fun MotionArtwork(
    @DrawableRes res: Int,
    description: String?,
    modifier: Modifier,
    reduced: Boolean = false,
    bottom: Boolean = false,
    @androidx.annotation.RawRes motion: Int = motionResource(res)
) {
    if (Build.VERSION.SDK_INT >= 28 && motion != 0 && !LocalInspectionMode.current &&
        !Build.FINGERPRINT.equals("robolectric", ignoreCase = true) &&
        !reduced && !LocalReducedMotion.current && ValueAnimator.areAnimatorsEnabled()
    ) {
        key(res) { AnimatedArt(res, motion, description, modifier, bottom) }
    } else {
        Image(painterResource(res), description, modifier,
            alignment = if (bottom) Alignment.BottomCenter else Alignment.Center,
            contentScale = ContentScale.Fit)
    }
}

@RequiresApi(28)
@Composable
private fun AnimatedArt(still: Int, motion: Int, description: String?, modifier: Modifier, bottom: Boolean) {
    val resources = LocalContext.current.resources
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animation by produceState<AnimatedImageDrawable?>(null, motion) {
        value = withContext(Dispatchers.IO) {
            try {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, motion)) as? AnimatedImageDrawable
            } catch (_: java.io.IOException) { null }
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            ImageView(context).apply {
                scaleType = if (bottom) ImageView.ScaleType.FIT_END else ImageView.ScaleType.FIT_CENTER
                // High-resolution GPU bilinear filtering when scaling WebP artwork up to high-DPI displays.
                if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
                    setLayerType(
                        View.LAYER_TYPE_HARDWARE,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
                    )
                }
                setImageResource(still)
            }
        },
        update = { view ->
            view.contentDescription = description
            animation?.let { movie ->
                if (view.drawable !== movie) view.setImageDrawable(movie)
                if (state.isAtLeast(Lifecycle.State.STARTED)) movie.start() else movie.stop()
            }
        }
    )
    DisposableEffect(animation) {
        val movie = animation
        onDispose { movie?.stop() }
    }
}

internal fun motionResource(@DrawableRes id: Int): Int = when (id) {
    R.drawable.ill_ch_speaking_pronunciation -> R.raw.motion_ill_ch_speaking_pronunciation
    R.drawable.ill_c01_l1 -> R.raw.motion_ill_c01_l1
    R.drawable.ill_c01_l2 -> R.raw.motion_ill_c01_l2
    R.drawable.ill_c01_l3 -> R.raw.motion_ill_c01_l3
    R.drawable.ill_c01_l4 -> R.raw.motion_ill_c01_l4
    R.drawable.ill_c01_l5 -> R.raw.motion_ill_c01_l5
    R.drawable.ill_c01_l6 -> R.raw.motion_ill_c01_l6
    R.drawable.ill_ch_present_tense_mastery -> R.raw.motion_ill_ch_present_tense_mastery
    R.drawable.ill_c02_l1 -> R.raw.motion_ill_c02_l1
    R.drawable.ill_c02_l2 -> R.raw.motion_ill_c02_l2
    R.drawable.ill_c02_l3 -> R.raw.motion_ill_c02_l3
    R.drawable.ill_c02_l4 -> R.raw.motion_ill_c02_l4
    R.drawable.ill_c02_l5 -> R.raw.motion_ill_c02_l5
    R.drawable.ill_c02_l6 -> R.raw.motion_ill_c02_l6
    R.drawable.ill_ch_past_tense_mastery -> R.raw.motion_ill_ch_past_tense_mastery
    R.drawable.ill_c03_l1 -> R.raw.motion_ill_c03_l1
    R.drawable.ill_c03_l2 -> R.raw.motion_ill_c03_l2
    R.drawable.ill_c03_l3 -> R.raw.motion_ill_c03_l3
    R.drawable.ill_c03_l4 -> R.raw.motion_ill_c03_l4
    R.drawable.ill_c03_l5 -> R.raw.motion_ill_c03_l5
    R.drawable.ill_c03_l6 -> R.raw.motion_ill_c03_l6
    R.drawable.ill_ch_future_tense_mastery -> R.raw.motion_ill_ch_future_tense_mastery
    R.drawable.ill_c04_l1 -> R.raw.motion_ill_c04_l1
    R.drawable.ill_c04_l2 -> R.raw.motion_ill_c04_l2
    R.drawable.ill_c04_l3 -> R.raw.motion_ill_c04_l3
    R.drawable.ill_c04_l4 -> R.raw.motion_ill_c04_l4
    R.drawable.ill_c04_l5 -> R.raw.motion_ill_c04_l5
    R.drawable.ill_c04_l6 -> R.raw.motion_ill_c04_l6
    R.drawable.ill_ch_modals_politeness -> R.raw.motion_ill_ch_modals_politeness
    R.drawable.ill_c05_l1 -> R.raw.motion_ill_c05_l1
    R.drawable.ill_c05_l2 -> R.raw.motion_ill_c05_l2
    R.drawable.ill_c05_l3 -> R.raw.motion_ill_c05_l3
    R.drawable.ill_c05_l4 -> R.raw.motion_ill_c05_l4
    R.drawable.ill_c05_l5 -> R.raw.motion_ill_c05_l5
    R.drawable.ill_c05_l6 -> R.raw.motion_ill_c05_l6
    R.drawable.ill_ch_direct_indirect_speech -> R.raw.motion_ill_ch_direct_indirect_speech
    R.drawable.ill_c06_l1 -> R.raw.motion_ill_c06_l1
    R.drawable.ill_c06_l2 -> R.raw.motion_ill_c06_l2
    R.drawable.ill_c06_l3 -> R.raw.motion_ill_c06_l3
    R.drawable.ill_c06_l4 -> R.raw.motion_ill_c06_l4
    R.drawable.ill_c06_l5 -> R.raw.motion_ill_c06_l5
    R.drawable.ill_c06_l6 -> R.raw.motion_ill_c06_l6
    R.drawable.ill_ch_connectors_phrasal_verbs -> R.raw.motion_ill_ch_connectors_phrasal_verbs
    R.drawable.ill_c07_l1 -> R.raw.motion_ill_c07_l1
    R.drawable.ill_c07_l2 -> R.raw.motion_ill_c07_l2
    R.drawable.ill_c07_l3 -> R.raw.motion_ill_c07_l3
    R.drawable.ill_c07_l4 -> R.raw.motion_ill_c07_l4
    R.drawable.ill_c07_l5 -> R.raw.motion_ill_c07_l5
    R.drawable.ill_c07_l6 -> R.raw.motion_ill_c07_l6
    R.drawable.ill_ch_idioms_slangs_expressions -> R.raw.motion_ill_ch_idioms_slangs_expressions
    R.drawable.ill_c08_l1 -> R.raw.motion_ill_c08_l1
    R.drawable.ill_c08_l2 -> R.raw.motion_ill_c08_l2
    R.drawable.ill_c08_l3 -> R.raw.motion_ill_c08_l3
    R.drawable.ill_c08_l4 -> R.raw.motion_ill_c08_l4
    R.drawable.ill_c08_l5 -> R.raw.motion_ill_c08_l5
    R.drawable.ill_c08_l6 -> R.raw.motion_ill_c08_l6
    R.drawable.ill_ch_sentence_building_basics -> R.raw.motion_ill_ch_sentence_building_basics
    R.drawable.ill_c09_l1 -> R.raw.motion_ill_c09_l1
    R.drawable.ill_c09_l2 -> R.raw.motion_ill_c09_l2
    R.drawable.ill_c09_l3 -> R.raw.motion_ill_c09_l3
    R.drawable.ill_c09_l4 -> R.raw.motion_ill_c09_l4
    R.drawable.ill_c09_l5 -> R.raw.motion_ill_c09_l5
    R.drawable.ill_c09_l6 -> R.raw.motion_ill_c09_l6
    R.drawable.ill_ch_active_passive_voice -> R.raw.motion_ill_ch_active_passive_voice
    R.drawable.ill_c10_l1 -> R.raw.motion_ill_c10_l1
    R.drawable.ill_c10_l2 -> R.raw.motion_ill_c10_l2
    R.drawable.ill_c10_l3 -> R.raw.motion_ill_c10_l3
    R.drawable.ill_c10_l4 -> R.raw.motion_ill_c10_l4
    R.drawable.ill_c10_l5 -> R.raw.motion_ill_c10_l5
    R.drawable.ill_c10_l6 -> R.raw.motion_ill_c10_l6
    R.drawable.ill_ch_daily_situations_india_global -> R.raw.motion_ill_ch_daily_situations_india_global
    R.drawable.ill_c11_l1 -> R.raw.motion_ill_c11_l1
    R.drawable.ill_c11_l2 -> R.raw.motion_ill_c11_l2
    R.drawable.ill_c11_l3 -> R.raw.motion_ill_c11_l3
    R.drawable.ill_c11_l4 -> R.raw.motion_ill_c11_l4
    R.drawable.ill_c11_l5 -> R.raw.motion_ill_c11_l5
    R.drawable.ill_c11_l6 -> R.raw.motion_ill_c11_l6
    R.drawable.ill_ch_workplace_interviews_fluency -> R.raw.motion_ill_ch_workplace_interviews_fluency
    R.drawable.ill_c12_l1 -> R.raw.motion_ill_c12_l1
    R.drawable.ill_c12_l2 -> R.raw.motion_ill_c12_l2
    R.drawable.ill_c12_l3 -> R.raw.motion_ill_c12_l3
    R.drawable.ill_c12_l4 -> R.raw.motion_ill_c12_l4
    R.drawable.ill_c12_l5 -> R.raw.motion_ill_c12_l5
    R.drawable.ill_c12_l6 -> R.raw.motion_ill_c12_l6
    R.drawable.ill_game_games_labs -> R.raw.motion_ill_game_games_labs
    R.drawable.ill_game_9_type_quiz_lab -> R.raw.motion_ill_game_9_type_quiz_lab
    R.drawable.ill_game_word_match_timer -> R.raw.motion_ill_game_word_match_timer
    R.drawable.ill_game_idiom_clues -> R.raw.motion_ill_game_idiom_clues
    R.drawable.ill_game_idioms -> R.raw.motion_ill_game_idioms
    R.drawable.ill_game_grammar_challenge -> R.raw.motion_ill_game_grammar_challenge
    R.drawable.ill_game_tense_machine -> R.raw.motion_ill_game_tense_machine
    R.drawable.ill_game_speaking_challenge -> R.raw.motion_ill_game_speaking_challenge
    R.drawable.ill_game_weekly_test -> R.raw.motion_ill_game_weekly_test
    R.drawable.ill_game_mistake_notebook -> R.raw.motion_ill_game_mistake_notebook
    R.drawable.ill_lib_study_libraries_studios -> R.raw.motion_ill_lib_study_libraries_studios
    R.drawable.ill_lib_grammar -> R.raw.motion_ill_lib_grammar
    R.drawable.ill_lib_dictionary_library -> R.raw.motion_ill_lib_dictionary_library
    R.drawable.ill_lib_dictionary -> R.raw.motion_ill_lib_dictionary
    R.drawable.ill_lib_library -> R.raw.motion_ill_lib_library
    R.drawable.ill_lib_translate -> R.raw.motion_ill_lib_translate
    R.drawable.ill_lib_books -> R.raw.motion_ill_lib_books
    R.drawable.ill_lib_listening -> R.raw.motion_ill_lib_listening
    R.drawable.ill_lib_notebook -> R.raw.motion_ill_lib_notebook
    R.drawable.ill_task_today_s_tasks -> R.raw.motion_ill_task_today_s_tasks
    R.drawable.ill_task_read_save_2_words -> R.raw.motion_ill_task_read_save_2_words
    R.drawable.ill_task_give_a_60_sec_opinion -> R.raw.motion_ill_task_give_a_60_sec_opinion
    R.drawable.ill_task_read_a_classic_excerpt -> R.raw.motion_ill_task_read_a_classic_excerpt
    R.drawable.ill_task_describe_yesterday -> R.raw.motion_ill_task_describe_yesterday
    R.drawable.ill_prof_learning -> R.raw.motion_ill_prof_learning
    R.drawable.ill_prof_account -> R.raw.motion_ill_prof_account
    R.drawable.ill_prof_level_a1 -> R.raw.motion_ill_prof_level_a1
    R.drawable.ill_prof_streak -> R.raw.motion_ill_prof_streak
    R.drawable.ill_prof_words -> R.raw.motion_ill_prof_words
    R.drawable.ill_prof_score -> R.raw.motion_ill_prof_score
    R.drawable.ill_prof_this_week -> R.raw.motion_ill_prof_this_week
    R.drawable.ill_prof_saved_library -> R.raw.motion_ill_prof_saved_library
    R.drawable.ill_prof_learning_preferences -> R.raw.motion_ill_prof_learning_preferences
    R.drawable.ill_prof_voice_tutor -> R.raw.motion_ill_prof_voice_tutor
    R.drawable.ill_prof_privacy_security -> R.raw.motion_ill_prof_privacy_security
    R.drawable.ill_prof_check_for_updates -> R.raw.motion_ill_prof_check_for_updates
    R.drawable.ill_prof_drive_cloud_backup -> R.raw.motion_ill_prof_drive_cloud_backup
    R.drawable.ill_prof_sign_out -> R.raw.motion_ill_prof_sign_out
    R.drawable.ill_nav_home -> R.raw.motion_ill_nav_home
    R.drawable.ill_nav_learn -> R.raw.motion_ill_nav_learn
    R.drawable.ill_nav_live -> R.raw.motion_ill_nav_live
    R.drawable.ill_nav_practice -> R.raw.motion_ill_nav_practice
    R.drawable.ill_nav_profile -> R.raw.motion_ill_nav_profile
    R.drawable.tutor_aoede_curious -> R.raw.motion_tutor_aoede_curious
    R.drawable.tutor_aoede_delighted -> R.raw.motion_tutor_aoede_delighted
    R.drawable.tutor_aoede_encouraging -> R.raw.motion_tutor_aoede_encouraging
    R.drawable.tutor_aoede_focused -> R.raw.motion_tutor_aoede_focused
    R.drawable.tutor_aoede_listening -> R.raw.motion_tutor_aoede_listening
    R.drawable.tutor_aoede_ready -> R.raw.motion_tutor_aoede_ready
    R.drawable.tutor_aoede_speaking -> R.raw.motion_tutor_aoede_speaking
    R.drawable.tutor_aoede_thinking -> R.raw.motion_tutor_aoede_thinking
    R.drawable.tutor_charon_curious -> R.raw.motion_tutor_charon_curious
    R.drawable.tutor_charon_delighted -> R.raw.motion_tutor_charon_delighted
    R.drawable.tutor_charon_encouraging -> R.raw.motion_tutor_charon_encouraging
    R.drawable.tutor_charon_focused -> R.raw.motion_tutor_charon_focused
    R.drawable.tutor_charon_listening -> R.raw.motion_tutor_charon_listening
    R.drawable.tutor_charon_ready -> R.raw.motion_tutor_charon_ready
    R.drawable.tutor_charon_speaking -> R.raw.motion_tutor_charon_speaking
    R.drawable.tutor_charon_thinking -> R.raw.motion_tutor_charon_thinking
    R.drawable.tutor_kore_curious -> R.raw.motion_tutor_kore_curious
    R.drawable.tutor_kore_delighted -> R.raw.motion_tutor_kore_delighted
    R.drawable.tutor_kore_encouraging -> R.raw.motion_tutor_kore_encouraging
    R.drawable.tutor_kore_focused -> R.raw.motion_tutor_kore_focused
    R.drawable.tutor_kore_listening -> R.raw.motion_tutor_kore_listening
    R.drawable.tutor_kore_ready -> R.raw.motion_tutor_kore_ready
    R.drawable.tutor_kore_speaking -> R.raw.motion_tutor_kore_speaking
    R.drawable.tutor_kore_thinking -> R.raw.motion_tutor_kore_thinking
    R.drawable.tutor_puck_curious -> R.raw.motion_tutor_puck_curious
    R.drawable.tutor_puck_delighted -> R.raw.motion_tutor_puck_delighted
    R.drawable.tutor_puck_encouraging -> R.raw.motion_tutor_puck_encouraging
    R.drawable.tutor_puck_focused -> R.raw.motion_tutor_puck_focused
    R.drawable.tutor_puck_listening -> R.raw.motion_tutor_puck_listening
    R.drawable.tutor_puck_ready -> R.raw.motion_tutor_puck_ready
    R.drawable.tutor_puck_speaking -> R.raw.motion_tutor_puck_speaking
    R.drawable.tutor_puck_thinking -> R.raw.motion_tutor_puck_thinking
    else -> 0
}
