package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Voice identity palettes powering all 8 official Gemini Live voices.
 * Anchored in the approved SpeakX_Colour_Prototype.html warm sun/coral editorial orb aesthetic.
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
        id = "kore", label = "Sky",
        deep = Sx.ProtoOrbDot4, mid = Sx.ProtoOrbCoral, bright = Sx.ProtoOrbAmber,
        accent = Sx.ProtoOrbCore, spark = Sx.ProtoOrbPeach, halo = Sx.ProtoYellow,
        spinSpeed = 0.85f, waveFreq = 2.0f, turbulence = 0.04f
    )
    val aoede = OrbVoicePalette(
        id = "aoede", label = "Sage",
        deep = Sx.ProtoGreenInk, mid = Sx.Green, bright = Sx.ProtoTeal,
        accent = Sx.GreenSoft, spark = Sx.ProtoOrbCore, halo = Sx.ProtoTeal,
        spinSpeed = 0.72f, waveFreq = 1.8f, turbulence = 0.035f
    )
    val charon = OrbVoicePalette(
        id = "charon", label = "Ink",
        deep = Sx.Ink, mid = Sx.BlueInk, bright = Sx.ProtoOrbPeach,
        accent = Sx.BlueSoft, spark = Sx.ProtoOrbCore, halo = Sx.BlueSoft,
        spinSpeed = 0.65f, waveFreq = 2.2f, turbulence = 0.032f
    )
    val puck = OrbVoicePalette(
        id = "puck", label = "Terracotta",
        deep = Sx.ProtoOrbDot1, mid = Sx.ProtoOrbAmber, bright = Sx.ProtoOrbCore,
        accent = Sx.ProtoPink, spark = Sx.ProtoOrbPeach, halo = Sx.ProtoYellow,
        spinSpeed = 1.05f, waveFreq = 2.5f, turbulence = 0.045f
    )
    val zephyr = OrbVoicePalette(
        id = "zephyr", label = "Bright",
        deep = Sx.BlueInk, mid = Sx.ProtoCoverGreen, bright = Sx.ProtoOrbCore,
        accent = Sx.ProtoTeal, spark = Sx.BlueSoft, halo = Sx.ProtoTeal,
        spinSpeed = 0.92f, waveFreq = 2.1f, turbulence = 0.038f
    )
    val leda = OrbVoicePalette(
        id = "leda", label = "Soft",
        deep = Sx.Red, mid = Sx.Terracotta, bright = Sx.ProtoOrbCore,
        accent = Sx.ProtoPink, spark = Sx.ProtoOrbPeach, halo = Sx.ProtoLav,
        spinSpeed = 0.80f, waveFreq = 1.9f, turbulence = 0.036f
    )
    val fenrir = OrbVoicePalette(
        id = "fenrir", label = "Dynamic",
        deep = Sx.Ink, mid = Sx.ProtoOrbDot2, bright = Sx.ProtoOrbDot3,
        accent = Sx.ProtoPink, spark = Sx.ProtoOrbCore, halo = Sx.ProtoYellow,
        spinSpeed = 1.15f, waveFreq = 2.6f, turbulence = 0.048f
    )
    val orus = OrbVoicePalette(
        id = "orus", label = "Executive",
        deep = Sx.Ink, mid = Sx.InkSoft, bright = Sx.ProtoOrbAmber,
        accent = Sx.Well, spark = Sx.ProtoOrbCore, halo = Sx.Well,
        spinSpeed = 0.70f, waveFreq = 2.0f, turbulence = 0.03f
    )
    val muted = OrbVoicePalette(
        id = "muted", label = "Muted",
        deep = Sx.Muted, mid = Sx.Control, bright = Sx.LineStrong,
        accent = Sx.Line, spark = Sx.Paper, halo = Sx.Well,
        spinSpeed = 0.25f, waveFreq = 1.4f, turbulence = 0.01f
    )

    fun forVoice(voiceId: String): OrbVoicePalette = when (voiceId.lowercase().removePrefix("speakx-tutor-")) {
        "koda", "charon", "arjun" -> charon
        "polaris", "orus" -> orus
        "eris", "kore", "ananya" -> kore
        "equinox", "aoede", "kavya" -> aoede
        "puck", "rohan" -> puck
        "zephyr" -> zephyr
        "leda" -> leda
        "fenrir" -> fenrir
        else -> charon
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

private fun DrawScope.drawPrototypeWarmOrb(
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean,
    dotCount: Int
) {
    val cx = center.x
    val cy = center.y
    val effEnergy = if (reducedMotion) 0f else energy.coerceIn(0f, 1f)
    val breathe = if (reducedMotion) 1f else 1f + sin(phase * 1.5f) * (0.025f + 0.045f * effEnergy)
    val baseR = size.minDimension * 0.42f * breathe
    val outerR = baseR * 1.16f

    // 1. Soft warm ambient halo matching CSS box-shadow: 0 0 38px 12px #e9a46b25
    if (!isMuted) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to palette.spark.copy(alpha = 0.24f),
                    0.68f to palette.bright.copy(alpha = 0.14f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = outerR * 1.24f
            ),
            radius = outerR * 1.24f,
            center = Offset(cx, cy)
        )
    }

    // 2. Delicate rotating dashed orbital ring (.smallring)
    if (dotCount >= 100) {
        val dashLen = (baseR * 0.07f).coerceAtLeast(3.5f)
        rotate(degrees = if (reducedMotion) 12f else (phase * 180f / PI.toFloat()) * 0.55f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = if (isMuted) Sx.Line else Sx.ProtoOrbRing.copy(alpha = 0.65f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, dashLen * 0.85f)))
            )
        }
    }

    // 3. Signature radial orb fill (#FFE8BB -> #F9B54A -> #EF6D49 -> #F1AD79 -> #FDFCF9)
    val gradCenter = Offset(cx - baseR * 0.16f, cy - baseR * 0.20f)
    val coreStops = if (isMuted) {
        arrayOf(
            0.0f to Sx.Paper,
            0.40f to Sx.Line,
            0.85f to Sx.LineStrong,
            1.0f to Sx.Paper
        )
    } else {
        arrayOf(
            0.0f to Sx.ProtoOrbCore,
            0.26f to palette.bright,
            0.56f to palette.mid,
            0.82f to Sx.ProtoOrbPeach,
            1.0f to Sx.Paper
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = coreStops,
            center = gradCenter,
            radius = baseR * 1.05f
        ),
        radius = baseR,
        center = Offset(cx, cy)
    )

    // 4. Twin 35° / -35° tilted delicate orbital rings (.orb:before / .orb:after)
    val ringColor = if (isMuted) Sx.Muted.copy(alpha = 0.25f) else palette.deep.copy(alpha = 0.34f)
    val ovalSize = Size(baseR * 1.50f, baseR * 2.0f)
    val ovalTopLeft = Offset(cx - ovalSize.width / 2f, cy - ovalSize.height / 2f)
    val tiltDrift = if (reducedMotion) 0f else sin(phase * 0.8f) * 6f
    rotate(degrees = 35f + tiltDrift, pivot = Offset(cx, cy)) {
        drawOval(color = ringColor, topLeft = ovalTopLeft, size = ovalSize, style = Stroke(1.dp.toPx()))
    }
    rotate(degrees = -35f - tiltDrift, pivot = Offset(cx, cy)) {
        drawOval(color = ringColor, topLeft = ovalTopLeft, size = ovalSize, style = Stroke(1.dp.toPx()))
    }

    // 5. Orbiting editorial particle constellation (exact orbSVG() 310-dot formula)
    val spinDeg = if (reducedMotion) 0f else (phase * 180f / PI.toFloat()) * palette.spinSpeed * 0.45f
    val dotPalette = if (isMuted) {
        arrayOf(Sx.Control, Sx.Muted, Sx.LineStrong, Sx.Control)
    } else {
        arrayOf(palette.mid, palette.bright, Sx.ProtoOrbDot3, palette.deep)
    }
    val scaleFactor = baseR / 105f
    rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
        for (i in 0 until dotCount) {
            val t = i.toFloat() / dotCount.toFloat() * (2f * PI.toFloat())
            val r = (48f + (i % 17) * 2.45f) * scaleFactor * (1f + effEnergy * 0.04f)
            val angle = t * 5.09f + (i % 13) * 0.39f
            val x = cx + cos(angle) * r
            val y = cy + sin(angle) * r
            val dotR = (0.85f + (i % 4) * 0.32f) * scaleFactor
            drawCircle(
                color = dotPalette[i and 3],
                radius = dotR,
                center = Offset(x, y),
                alpha = if (isMuted) 0.30f else 0.56f
            )
        }
    }
}

internal fun DrawScope.drawHelloNeonRibbon(
    path: Path,
    highlightPath: Path,
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    drawPrototypeWarmOrb(palette, phase, energy, isMuted, reducedMotion, dotCount = 310)
}

internal fun DrawScope.drawChatGptVoiceCircle(
    clipPath: Path,
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    drawPrototypeWarmOrb(palette, phase, energy, isMuted, reducedMotion, dotCount = 36)
}

/** Mini warm sun/coral orb badge for `TutorSelectionScreen` (all 8 Gemini Tutor IDs). */
@Composable
fun VoicePaletteOrbBadge(
    voiceId: String,
    size: Dp = 62.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = OrbVoicePalettes.forVoice(voiceId)
    val transition = rememberInfiniteTransition(label = "tutor_orb_$voiceId")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (animated) 9000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tutor_orb_phase_$voiceId"
    )
    Canvas(modifier = modifier.size(size)) {
        drawPrototypeWarmOrb(
            palette = palette,
            phase = if (animated) phase else 0.5f,
            energy = 0.35f,
            isMuted = false,
            reducedMotion = !animated,
            dotCount = 36
        )
    }
}

/**
 * Hero SpeakX Tutor Element — official approved SpeakX_Colour_Prototype.html
 * warm sun/coral radial glowing orb with tilted rings & 310 orbiting particle dots.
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
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = isMuted)
    val transition = rememberInfiniteTransition(label = "speakx_proto_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 7500 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "proto_orb_phase"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(250.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isMuted -> 0.04f
            isAiSpeaking -> (0.76f + aiAmp * 0.24f).coerceIn(0.76f, 1.0f)
            isThinking -> 0.52f
            isUserSpeaking -> (0.45f + micLevel * 0.45f).coerceIn(0.45f, 0.90f)
            else -> 0.24f
        }
        drawPrototypeWarmOrb(
            palette = palette,
            phase = if (reducedMotion) 0.45f else phase,
            energy = energy,
            isMuted = isMuted,
            reducedMotion = reducedMotion,
            dotCount = 310
        )
    }
}
