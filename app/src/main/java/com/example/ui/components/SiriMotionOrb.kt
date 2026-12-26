package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm editorial ChatGPT Voice Mode Liquid Circle palettes (v2.3.0).
 * Replaces the noisy particle confetti sphere with serene, warm sky-and-cloud fluid motion
 * matching SpeakX's Paper / White / Ink typography and palette.
 */
@Immutable
data class OrbVoicePalette(
    val id: String,
    val label: String,
    val deep: Color,
    val mid: Color,
    val bright: Color,
    val accent: Color,
    val spark: Color,
    val halo: Color,
    val spinSpeed: Float,
    val waveFreq: Float,
    val turbulence: Float
)

object OrbVoicePalettes {
    val kore = OrbVoicePalette(
        id = "kore",
        label = "Sky",
        deep = Sx.KoreDeep,
        mid = Sx.KoreMid,
        bright = Sx.KoreBright,
        accent = Sx.KoreAccent,
        spark = Sx.KoreSpark,
        halo = Sx.KoreHalo,
        spinSpeed = 0.85f,
        waveFreq = 2.0f,
        turbulence = 0.04f
    )
    val aoede = OrbVoicePalette(
        id = "aoede",
        label = "Sage",
        deep = Sx.AoedeDeep,
        mid = Sx.AoedeMid,
        bright = Sx.AoedeBright,
        accent = Sx.AoedeAccent,
        spark = Sx.AoedeSpark,
        halo = Sx.AoedeHalo,
        spinSpeed = 0.72f,
        waveFreq = 1.8f,
        turbulence = 0.035f
    )
    val charon = OrbVoicePalette(
        id = "charon",
        label = "Ink",
        deep = Sx.CharonDeep,
        mid = Sx.CharonMid,
        bright = Sx.CharonBright,
        accent = Sx.CharonAccent,
        spark = Sx.CharonSpark,
        halo = Sx.CharonHalo,
        spinSpeed = 0.65f,
        waveFreq = 2.2f,
        turbulence = 0.032f
    )
    val puck = OrbVoicePalette(
        id = "puck",
        label = "Terracotta",
        deep = Sx.PuckDeep,
        mid = Sx.PuckMid,
        bright = Sx.PuckBright,
        accent = Sx.PuckAccent,
        spark = Sx.PuckSpark,
        halo = Sx.PuckHalo,
        spinSpeed = 1.05f,
        waveFreq = 2.5f,
        turbulence = 0.045f
    )
    val muted = OrbVoicePalette(
        id = "muted",
        label = "Muted",
        deep = Sx.OrbSlateDark,
        mid = Sx.OrbSlateMid,
        bright = Sx.IrisMutedRim,
        accent = Sx.OrbSlateLight,
        spark = Sx.LiveSurface,
        halo = Sx.LiveSurface,
        spinSpeed = 0.25f,
        waveFreq = 1.4f,
        turbulence = 0.01f
    )

    fun forVoice(voiceId: String): OrbVoicePalette = when (voiceId.lowercase()) {
        "aoede", "kavya" -> aoede
        "charon", "arjun" -> charon
        "puck", "rohan" -> puck
        else -> kore
    }
}

@Composable
internal fun rememberAnimatedOrbPalette(voiceId: String, isMuted: Boolean): OrbVoicePalette {
    val target = if (isMuted) OrbVoicePalettes.muted else OrbVoicePalettes.forVoice(voiceId)
    val spec = tween<Color>(durationMillis = 450)
    val deep by animateColorAsState(target.deep, spec, label = "orb_deep")
    val mid by animateColorAsState(target.mid, spec, label = "orb_mid")
    val bright by animateColorAsState(target.bright, spec, label = "orb_bright")
    val accent by animateColorAsState(target.accent, spec, label = "orb_accent")
    val spark by animateColorAsState(target.spark, spec, label = "orb_spark")
    val halo by animateColorAsState(target.halo, spec, label = "orb_halo")
    return remember(target.id, deep, mid, bright, accent, spark, halo) {
        target.copy(deep = deep, mid = mid, bright = bright, accent = accent, spark = spark, halo = halo)
    }
}

/**
 * Draws a serene ChatGPT Voice Mode-style smooth liquid sky & cloud circle:
 *  - Soft atmospheric outer halo on pure #FFFFFF
 *  - Clean circular fluid shell clipped seamlessly (zero dots, zero harsh lines!)
 *  - 5 drifting feathered cloud lobes evoking sunlit mist over calm water/sky
 *  - Subtle upper-left specular dome highlight + delicate hairline edge
 */
internal fun DrawScope.drawChatGptVoiceCircle(
    clipPath: Path,
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    val minDim = size.minDimension
    val cx = center.x
    val cy = center.y
    val effEnergy = if (reducedMotion) 0f else energy.coerceIn(0f, 1f)
    val breathe = if (reducedMotion) 1f else 1f + sin(phase * palette.spinSpeed) * (0.018f + 0.032f * effEnergy)
    val r = minDim * 0.44f * breathe
    val drift = if (reducedMotion) 0.65f else phase * palette.spinSpeed

    // 1. Barely-there atmospheric glow grounding the circle cleanly on pure white
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to palette.halo.copy(alpha = if (isMuted) 0.20f else 0.62f),
            0.68f to palette.accent.copy(alpha = if (isMuted) 0.04f else 0.16f + 0.08f * effEnergy),
            1.00f to Color.Transparent,
            center = Offset(cx, cy),
            radius = r * 1.24f
        ),
        radius = r * 1.24f,
        center = Offset(cx, cy)
    )

    clipPath.reset()
    clipPath.addOval(
        androidx.compose.ui.geometry.Rect(
            left = cx - r,
            top = cy - r,
            right = cx + r,
            bottom = cy + r
        )
    )

    // 2. Smooth liquid sky-and-cloud volume inside the crisp circle
    clipPath(clipPath) {
        // Base vertical sky gradient (deep top-horizon mood -> bright soft base)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(palette.bright, palette.mid, palette.deep),
                start = Offset(cx - r * 0.45f, cy - r * 0.95f),
                end = Offset(cx + r * 0.55f, cy + r * 0.95f)
            ),
            radius = r * 1.1f,
            center = Offset(cx, cy)
        )

        // Cloud Lobe 1 — sweeping sunlit cream/mist dome drifting across top-left
        val c1 = Offset(
            cx - r * 0.24f + cos(drift * 0.9f) * r * 0.26f,
            cy - r * 0.34f + sin(drift * 0.7f) * r * 0.18f
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to palette.spark.copy(alpha = if (isMuted) 0.72f else 0.94f),
                0.48f to palette.accent.copy(alpha = if (isMuted) 0.38f else 0.70f),
                1.00f to Color.Transparent,
                center = c1,
                radius = r * 0.92f
            ),
            radius = r * 0.92f,
            center = c1
        )

        // Cloud Lobe 2 — deeper horizon wave rolling along lower hemisphere
        val c2 = Offset(
            cx + cos(drift * 0.6f + 2.1f) * r * 0.30f,
            cy + r * 0.42f + sin(drift * 0.8f + 1.0f) * r * 0.20f
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to palette.deep.copy(alpha = if (isMuted) 0.42f else 0.78f),
                0.55f to palette.mid.copy(alpha = if (isMuted) 0.20f else 0.48f),
                1.00f to Color.Transparent,
                center = c2,
                radius = r * 0.96f
            ),
            radius = r * 0.96f,
            center = c2
        )

        // Cloud Lobe 3 — silky luminous mid-swirl (gives signature ChatGPT Voice Mode fluid depth)
        val c3 = Offset(
            cx + sin(drift * 1.1f + 0.8f) * r * 0.32f,
            cy + cos(drift * 0.9f + 0.4f) * r * 0.22f
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Sx.White.copy(alpha = if (isMuted) 0.42f else 0.72f + 0.14f * effEnergy),
                0.42f to palette.accent.copy(alpha = if (isMuted) 0.22f else 0.44f),
                1.00f to Color.Transparent,
                center = c3,
                radius = r * 0.68f
            ),
            radius = r * 0.68f,
            center = c3
        )

        // Cloud Lobe 4 — subtle warm/cool counter-current along bottom-right edge
        val c4 = Offset(
            cx + r * 0.30f - sin(drift * 0.75f) * r * 0.22f,
            cy + r * 0.22f + cos(drift * 1.0f) * r * 0.20f
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to palette.bright.copy(alpha = if (isMuted) 0.30f else 0.66f),
                0.60f to palette.spark.copy(alpha = if (isMuted) 0.10f else 0.26f),
                1.00f to Color.Transparent,
                center = c4,
                radius = r * 0.72f
            ),
            radius = r * 0.72f,
            center = c4
        )

        // Soft top-center white atmospheric rim sheen (seamless editorial polish)
        drawCircle(
            brush = Brush.radialGradient(
                0.68f to Color.Transparent,
                0.94f to Sx.White.copy(alpha = if (isMuted) 0.30f else 0.45f),
                1.00f to Sx.White.copy(alpha = 0.60f),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    // 3. Whisper-thin editorial edge hairline so the circle sits sharply on pure #FFFFFF
    drawCircle(
        color = palette.deep.copy(alpha = if (isMuted) 0.14f else 0.16f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = (minDim * 0.006f).coerceIn(0.8f, 1.5f))
    )
}

/**
 * Live ChatGPT Voice Mode circle preview replacing cartoon tutor profile pictures
 * on `TutorSelectionScreen` and badge slots.
 */
@Composable
fun VoicePaletteOrbBadge(
    voiceId: String,
    size: Dp = 62.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = OrbVoicePalettes.forVoice(voiceId)
    val clip = remember { Path() }
    val transition = rememberInfiniteTransition(label = "tutor_liquid_$voiceId")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (animated) 9500 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tutor_phase_$voiceId"
    )
    Canvas(modifier = modifier.size(size)) {
        drawChatGptVoiceCircle(
            clipPath = clip,
            palette = palette,
            phase = if (animated) phase else 0.7f,
            energy = 0.38f,
            isMuted = false,
            reducedMotion = !animated
        )
    }
}

/**
 * Hero Live Voice Element — serene ChatGPT Voice Mode-style smooth liquid circle
 * matching SpeakX's warm editorial UI, with 4 distinct muted voice palettes (450ms crossfade).
 */
@Composable
fun SiriMotionOrb(
    isAiSpeaking: Boolean,
    isUserSpeaking: Boolean,
    isThinking: Boolean,
    isMuted: Boolean,
    micLevel: Float = 0f,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    voiceId: String = "kore",
    aiLevelProvider: () -> Float = { 0f }
) {
    val clip = remember { Path() }
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = isMuted)
    val transition = rememberInfiniteTransition(label = "chatgpt_voice_circle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 5400 else 10800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquid_phase"
    )

    Canvas(modifier = modifier.size(256.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isMuted -> 0.08f
            isAiSpeaking -> (0.76f + aiAmp * 0.24f).coerceIn(0.76f, 1.0f)
            isThinking -> 0.50f
            isUserSpeaking -> (0.44f + micLevel * 0.45f).coerceIn(0.44f, 0.85f)
            else -> 0.28f
        }
        drawChatGptVoiceCircle(
            clipPath = clip,
            palette = palette,
            phase = if (reducedMotion) 0.75f else phase,
            energy = energy,
            isMuted = isMuted,
            reducedMotion = reducedMotion
        )
    }
}
