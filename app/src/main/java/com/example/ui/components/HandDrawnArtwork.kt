package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import com.example.model.TutorRoster
import com.example.model.resolveProfileAvatar

/**
 * Editorial SpeakX illustrations backed by bespoke hand-drawn ink & flat pastel wash drawables
 * matching the 15-screen design board. In Light mode they blend seamlessly onto the Warm Cream
 * paper canvas (#FAF5EC); in Dark mode character vignettes rest inside crisp ivory paper frames.
 */

/** Delegates tutor display naming to the single authoritative [TutorRoster]. */
fun tutorBoardName(voiceId: String, fallback: String): String =
    TutorRoster.resolve(voiceId).name.ifBlank { fallback }

private fun tutorPortraitDrawable(portraitKey: String): Int = when (portraitKey.lowercase()) {
    "charon", "arjun" -> R.drawable.img_tutor_arjun
    "kore", "ananya" -> R.drawable.img_tutor_ananya
    "puck", "david" -> R.drawable.img_tutor_david
    "aoede", "sophia" -> R.drawable.img_tutor_sophia
    else -> R.drawable.img_tutor_ananya
}

/** Screen 01: Overlapping lavender & butter-yellow speech bubbles over rolling sage hills & traveler. */
@Composable
fun SplashSpeechHillArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    val art = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_splash),
            contentDescription = "Illustration of lavender and butter yellow speech bubbles rising above a traveler walking across sage hills",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(228.dp),
            shape = SpeakXShape.panel,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(8.dp)) { art() }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(272.dp)
        ) {
            art()
        }
    }
}

/** Screen 02: Graceful woman reading a book in profile with bun, botanical stem, sun & lavender accent. */
@Composable
fun OnboardingReaderBotanicalArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 240.dp
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_onboarding),
            contentDescription = "Illustration of a woman reading a book beside a leafy stem and warm sun",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier.size(sizeDp),
            shape = SpeakXShape.panel,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(8.dp)) { img() }
        }
    } else {
        Box(modifier = modifier.size(sizeDp)) {
            img()
        }
    }
}

/** Screen 03: Friendly learner waving over a soft pastel lavender wave. */
@Composable
fun LanguageThoughtSketchArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 154.dp
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_lang_wave),
            contentDescription = "Illustration of a friendly learner waving over a soft lavender wave",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier.size(sizeDp),
            shape = SpeakXShape.card,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(6.dp)) { img() }
        }
    } else {
        Box(modifier = modifier.size(sizeDp)) {
            img()
        }
    }
}

/** Screen 04: Thoughtful person holding a glowing butter-yellow idea lightbulb with lavender wash. */
@Composable
fun GoalDreamSketchArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 148.dp
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_goals_idea),
            contentDescription = "Illustration of a learner cupping a glowing lightbulb idea",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier.size(sizeDp),
            shape = SpeakXShape.card,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(6.dp)) { img() }
        }
    } else {
        Box(modifier = modifier.size(sizeDp)) {
            img()
        }
    }
}

/** Screen 05: Home Dashboard scenic olive tree, butter-yellow sun & layered sage hills hero card. */
@Composable
fun HomeScenicLandscapeArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp),
        shape = SpeakXShape.panel,
        color = c.inset,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_board_home_hero),
            contentDescription = "Scenic editorial landscape with olive tree, sage green rolling hills, and warm morning sun",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Screen 05 & Screen 06: Framed editorial thumbnails reusing bespoke cohesive artwork. */
@Composable
fun CourseThumbArt(
    variant: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 64.dp,
    useLavenderBg: Boolean = false
) {
    val c = MaterialTheme.speakX
    val resId = when {
        useLavenderBg -> R.drawable.img_board_onboarding
        variant % 3 == 0 -> R.drawable.img_board_grammar_writer
        variant % 3 == 1 -> R.drawable.img_board_lesson_headphones
        else -> R.drawable.img_board_goals_idea
    }
    val frameBg = if (useLavenderBg) c.accentSoft else c.goldSoft
    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = if (c.isDark) IvoryPaper else frameBg,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "Course illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Screen 07: Woman wearing studio headphones over a soft lavender circular wash. */
@Composable
fun LessonHeadphonePortraitArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 204.dp
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_lesson_headphones),
            contentDescription = "Illustration of a woman wearing headphones listening to a lesson",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier.size(sizeDp),
            shape = CircleShape,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(4.dp)) { img() }
        }
    } else {
        Box(modifier = modifier.size(sizeDp)) {
            img()
        }
    }
}

/** Screen 08: Distinct bespoke editorial portraits for Gemini Live voices Charon, Kore, Puck, and Aoede. */
@Composable
fun GeminiVoicePortraitCardArt(
    voiceId: String,
    isFemale: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 104.dp
) {
    val c = MaterialTheme.speakX
    val tutor = TutorRoster.resolve(voiceId)
    val resId = tutorPortraitDrawable(tutor.portraitKey)
    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = if (c.isDark) IvoryPaper else ParchmentCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "Portrait of Gemini voice ${tutor.name}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Screen 09: Selected Gemini Live voice portrait with breathing concentric lavender/butter aura on deep plum canvas. */
@Composable
fun CharonTutorPortraitArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 204.dp,
    isSpeaking: Boolean = false,
    isListening: Boolean = false,
    tutorVoiceId: String = "kore"
) {
    val c = MaterialTheme.speakX
    val tutor = TutorRoster.resolve(tutorVoiceId)
    val portraitRes = tutorPortraitDrawable(tutor.portraitKey)
    val reduced = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "tutorPortraitAura")
    val pulse by if (reduced) {
        remember { mutableFloatStateOf(0.4f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isSpeaking -> 920
                        isListening -> 1650
                        else -> 2600
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tutorPulse"
        )
    }

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val cx = w * 0.5f
            val cy = size.height * 0.5f
            val baseRadius = w * 0.42f
            val active = isSpeaking || isListening

            // Soft butter-yellow outer halo (always gently breathing)
            drawCircle(
                color = c.goldFill.copy(alpha = if (active) 0.14f + 0.12f * pulse else 0.08f + 0.08f * pulse),
                radius = baseRadius + (if (active) (13.dp.toPx() + 9.dp.toPx() * pulse) else (8.dp.toPx() + 6.dp.toPx() * pulse)),
                center = Offset(cx, cy)
            )
            // Soft lavender inner aura ring
            drawCircle(
                color = c.accentFill.copy(alpha = if (isSpeaking) 0.28f + 0.16f * pulse else 0.16f + 0.10f * pulse),
                radius = baseRadius + (if (active) (5.dp.toPx() + 5.dp.toPx() * pulse) else (3.dp.toPx() + 4.dp.toPx() * pulse)),
                center = Offset(cx, cy)
            )
            // Concentric breathing stroke rings
            drawCircle(
                color = (if (isSpeaking) c.accentFill else c.goldFill).copy(alpha = if (active) 0.44f + 0.22f * pulse else 0.22f + 0.14f * pulse),
                radius = w * (0.45f + (if (active) 0.048f else 0.025f) * pulse),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = (if (isSpeaking) c.goldFill else c.accentFill).copy(alpha = if (active) 0.24f + 0.18f * (1f - pulse) else 0.14f + 0.10f * (1f - pulse)),
                radius = w * (0.48f + (if (active) 0.036f else 0.020f) * (1f - pulse)),
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
        Image(
            painter = painterResource(id = portraitRes),
            contentDescription = "${tutor.name}, Gemini Live voice",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isSpeaking || isListening) 8.dp else 6.dp)
                .clip(CircleShape)
                .background(IvoryPaper)
        )
    }
}

/** Screen 11: Woman writing in a notebook over a soft butter-yellow watercolor wash. */
@Composable
fun GrammarBottomReaderArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 152.dp
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_grammar_writer),
            contentDescription = "Illustration of a woman smiling while writing notes in a notebook",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier.size(sizeDp),
            shape = SpeakXShape.card,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(4.dp)) { img() }
        }
    } else {
        Box(modifier = modifier.size(sizeDp)) {
            img()
        }
    }
}

/** Screen 14: Full-width warm sepia & slate-blue London Big Ben watercolor skyline banner. */
@Composable
fun ReadingEditorialBannerArt(
    category: String,
    index: Int,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp),
        shape = SpeakXShape.panel,
        color = c.skySoft,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_board_reading),
            contentDescription = "Warm watercolor illustration of London Big Ben and historic skyline for $category story",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Screen 15: Joyful climber ascending a sage green hill holding a waving checkered finish flag. */
@Composable
fun PracticeRunnerFlagArt(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    val img = @Composable {
        Image(
            painter = painterResource(id = R.drawable.img_board_practice_flag),
            contentDescription = "Illustration of a joyful climber waving a checkered finish flag on a sage green hill",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (c.isDark) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(216.dp),
            shape = SpeakXShape.panel,
            color = IvoryPaper,
            border = BorderStroke(1.dp, c.hairline)
        ) {
            Box(modifier = Modifier.padding(6.dp)) { img() }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            img()
        }
    }
}

// =============================================================================================
// Auxiliary Editorial Vignettes & Avatars (reusing cohesive bespoke artwork)
// =============================================================================================

@Composable
fun HomeHeadphoneLearnerArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp
) {
    LessonHeadphonePortraitArt(modifier = modifier, sizeDp = sizeDp)
}

@Composable
fun ReadingStudioReaderArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 112.dp
) {
    OnboardingReaderBotanicalArt(modifier = modifier, sizeDp = sizeDp)
}

@Composable
fun StorySceneArt(
    category: String,
    index: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 74.dp
) {
    val c = MaterialTheme.speakX
    val resId = when ((index + kotlin.math.abs(category.hashCode())) % 3) {
        0 -> R.drawable.img_board_reading
        1 -> R.drawable.img_board_home_hero
        else -> R.drawable.img_board_onboarding
    }
    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.field,
        color = if (c.isDark) IvoryPaper else c.inset,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "Story scene illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun ProfileAvatarArt(
    avatarId: String,
    displayName: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 48.dp
) {
    val c = MaterialTheme.speakX
    val resolved = resolveProfileAvatar(avatarId)
    val avatarRes = when (resolved.id) {
        "avatar_female_1" -> R.drawable.img_avatar_female_1
        "avatar_female_2" -> R.drawable.img_avatar_female_2
        "avatar_male_1" -> R.drawable.img_avatar_male_1
        "avatar_male_2" -> R.drawable.img_avatar_male_2
        "avatar_neutral_1" -> R.drawable.img_avatar_neutral_1
        "avatar_neutral_2" -> R.drawable.img_avatar_neutral_2
        else -> R.drawable.img_avatar_neutral_1
    }

    Surface(
        modifier = modifier.size(sizeDp),
        shape = CircleShape,
        color = IvoryPaper,
        border = BorderStroke(1.2.dp, c.ink.copy(alpha = 0.28f))
    ) {
        Image(
            painter = painterResource(id = avatarRes),
            contentDescription = "${resolved.label} avatar for ${displayName.ifBlank { "learner" }}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(IvoryPaper)
        )
    }
}

/** Stacked books + botanical leaf sprig for archival empty states. */
@Composable
fun BookLeafArt(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 96.dp
) {
    val c = MaterialTheme.speakX
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .semantics { contentDescription = "Illustration of stacked books with a botanical leaf" }
    ) {
        val w = size.width
        val h = size.height
        val ink = c.ink
        val stroke = 1.8.dp.toPx()

        drawCircle(c.accentSoft.copy(alpha = 0.72f), radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.52f))

        drawLine(ink, Offset(w * 0.58f, h * 0.56f), Offset(w * 0.72f, h * 0.16f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawOval(c.emeraldFill, Offset(w * 0.64f, h * 0.16f), Size(w * 0.12f, h * 0.18f))
        drawOval(ink, Offset(w * 0.64f, h * 0.16f), Size(w * 0.12f, h * 0.18f), style = Stroke(stroke * 0.75f))
        drawOval(c.emeraldFill, Offset(w * 0.48f, h * 0.26f), Size(w * 0.12f, h * 0.16f))
        drawOval(ink, Offset(w * 0.48f, h * 0.26f), Size(w * 0.12f, h * 0.16f), style = Stroke(stroke * 0.75f))

        drawRoundRect(c.goldSoft, Offset(w * 0.18f, h * 0.68f), Size(w * 0.62f, h * 0.15f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.18f, h * 0.68f), Size(w * 0.62f, h * 0.15f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke))
        drawRoundRect(c.card, Offset(w * 0.22f, h * 0.53f), Size(w * 0.54f, h * 0.14f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(ink, Offset(w * 0.22f, h * 0.53f), Size(w * 0.54f, h * 0.14f), CornerRadius(4.dp.toPx(), 4.dp.toPx()), style = Stroke(stroke))
    }
}
