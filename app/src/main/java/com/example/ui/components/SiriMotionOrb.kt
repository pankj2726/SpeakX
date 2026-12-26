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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Voice identity palettes powering all 8 official Gemini Live voices.
 * Preserves the signature glowing multi-color "hello" glass ribbon spectrum (pin.it/17trAORyW)
 * while subtly shifting dominant warmth/coolness per selected Tutor ID.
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
        deep = Sx.KoreDeep, mid = Sx.KoreMid, bright = Sx.KoreBright,
        accent = Sx.KoreAccent, spark = Sx.KoreSpark, halo = Sx.KoreHalo,
        spinSpeed = 0.85f, waveFreq = 2.0f, turbulence = 0.04f
    )
    val aoede = OrbVoicePalette(
        id = "aoede", label = "Sage",
        deep = Sx.AoedeDeep, mid = Sx.AoedeMid, bright = Sx.AoedeBright,
        accent = Sx.AoedeAccent, spark = Sx.AoedeSpark, halo = Sx.AoedeHalo,
        spinSpeed = 0.72f, waveFreq = 1.8f, turbulence = 0.035f
    )
    val charon = OrbVoicePalette(
        id = "charon", label = "Ink",
        deep = Sx.CharonDeep, mid = Sx.CharonMid, bright = Sx.CharonBright,
        accent = Sx.CharonAccent, spark = Sx.CharonSpark, halo = Sx.CharonHalo,
        spinSpeed = 0.65f, waveFreq = 2.2f, turbulence = 0.032f
    )
    val puck = OrbVoicePalette(
        id = "puck", label = "Terracotta",
        deep = Sx.PuckDeep, mid = Sx.PuckMid, bright = Sx.PuckBright,
        accent = Sx.PuckAccent, spark = Sx.PuckSpark, halo = Sx.PuckHalo,
        spinSpeed = 1.05f, waveFreq = 2.5f, turbulence = 0.045f
    )
    val zephyr = OrbVoicePalette(
        id = "zephyr", label = "Bright",
        deep = Sx.HelloBlue, mid = Sx.HelloCyan, bright = Sx.IrisSky,
        accent = Sx.IrisHaloBlue, spark = Sx.White, halo = Sx.KoreHalo,
        spinSpeed = 0.92f, waveFreq = 2.1f, turbulence = 0.038f
    )
    val leda = OrbVoicePalette(
        id = "leda", label = "Soft",
        deep = Sx.HelloViolet, mid = Sx.HelloMagenta, bright = Sx.IrisRose,
        accent = Sx.IrisHaloPink, spark = Sx.IrisBlush, halo = Sx.IrisHaloPink,
        spinSpeed = 0.80f, waveFreq = 1.9f, turbulence = 0.036f
    )
    val fenrir = OrbVoicePalette(
        id = "fenrir", label = "Dynamic",
        deep = Sx.HelloCoral, mid = Sx.HelloOrange, bright = Sx.HelloAmber,
        accent = Sx.TerracottaWash, spark = Sx.PuckSpark, halo = Sx.PuckHalo,
        spinSpeed = 1.15f, waveFreq = 2.6f, turbulence = 0.048f
    )
    val orus = OrbVoicePalette(
        id = "orus", label = "Executive",
        deep = Sx.NavyBanner, mid = Sx.HelloBlue, bright = Sx.HelloViolet,
        accent = Sx.CharonAccent, spark = Sx.CharonSpark, halo = Sx.CharonHalo,
        spinSpeed = 0.70f, waveFreq = 2.0f, turbulence = 0.03f
    )
    val muted = OrbVoicePalette(
        id = "muted", label = "Muted",
        deep = Sx.OrbSlateDark, mid = Sx.OrbSlateMid, bright = Sx.IrisMutedRim,
        accent = Sx.OrbSlateLight, spark = Sx.LiveSurface, halo = Sx.LiveSurface,
        spinSpeed = 0.25f, waveFreq = 1.4f, turbulence = 0.01f
    )

    fun forVoice(voiceId: String): OrbVoicePalette = when (voiceId.lowercase()) {
        "aoede", "kavya" -> aoede
        "charon", "arjun" -> charon
        "puck", "rohan" -> puck
        "zephyr" -> zephyr
        "leda" -> leda
        "fenrir" -> fenrir
        "orus" -> orus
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
 * Builds the iconic continuous single-stroke cursive "hello" neon ribbon matching the user's
 * Apple "hello" reference (cyan -> violet -> orange -> coral -> cobalt -> amber -> magenta -> cyan).
 */
private fun buildHelloRibbonPath(
    out: Path,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    waveOffset: Float,
    waveAmp: Float
) {
    fun px(nx: Float): Float = left + nx * width
    fun py(ny: Float): Float {
        val ripple = sin(nxWave(ny) + waveOffset) * waveAmp * height
        return top + ny * height + ripple
    }
    fun p(nx: Float, ny: Float, yShift: Float = 0f): Pair<Float, Float> {
        val ripple = sin(nx * 9.0f + waveOffset) * waveAmp * height
        return px(nx) to (top + ny * height + yShift + ripple)
    }
    out.reset()
    // Entry tail sweeping up into 'h'
    val s = p(0.05f, 0.72f)
    out.moveTo(s.first, s.second)
    // 'h' tall ascender loop
    val h1 = p(0.11f, 0.68f); val h2 = p(0.19f, 0.14f); val h3 = p(0.145f, 0.16f)
    out.cubicTo(h1.first, h1.second, h2.first, h2.second, h3.first, h3.second)
    val h4 = p(0.115f, 0.34f); val h5 = p(0.12f, 0.70f); val h6 = p(0.135f, 0.79f)
    out.cubicTo(h4.first, h4.second, h5.first, h5.second, h6.first, h6.second)
    // 'h' shoulder arch down to baseline
    val ha1 = p(0.16f, 0.44f); val ha2 = p(0.245f, 0.43f); val ha3 = p(0.245f, 0.68f)
    out.cubicTo(ha1.first, ha1.second, ha2.first, ha2.second, ha3.first, ha3.second)
    val ha4 = p(0.245f, 0.80f); val ha5 = p(0.295f, 0.80f); val ha6 = p(0.325f, 0.68f)
    out.cubicTo(ha4.first, ha4.second, ha5.first, ha5.second, ha6.first, ha6.second)
    // 'e' loop
    val e1 = p(0.385f, 0.60f); val e2 = p(0.415f, 0.41f); val e3 = p(0.355f, 0.41f)
    out.cubicTo(e1.first, e1.second, e2.first, e2.second, e3.first, e3.second)
    val e4 = p(0.305f, 0.42f); val e5 = p(0.305f, 0.79f); val e6 = p(0.385f, 0.79f)
    out.cubicTo(e4.first, e4.second, e5.first, e5.second, e6.first, e6.second)
    // Connect to first 'l' tall loop
    val l1a = p(0.46f, 0.79f); val l1b = p(0.555f, 0.16f); val l1c = p(0.50f, 0.14f)
    out.cubicTo(l1a.first, l1a.second, l1b.first, l1b.second, l1c.first, l1c.second)
    val l1d = p(0.455f, 0.15f); val l1e = p(0.455f, 0.79f); val l1f = p(0.545f, 0.79f)
    out.cubicTo(l1d.first, l1d.second, l1e.first, l1e.second, l1f.first, l1f.second)
    // Second 'l' tall loop
    val l2a = p(0.625f, 0.79f); val l2b = p(0.715f, 0.16f); val l2c = p(0.66f, 0.14f)
    out.cubicTo(l2a.first, l2a.second, l2b.first, l2b.second, l2c.first, l2c.second)
    val l2d = p(0.615f, 0.15f); val l2e = p(0.615f, 0.79f); val l2f = p(0.705f, 0.79f)
    out.cubicTo(l2d.first, l2d.second, l2e.first, l2e.second, l2f.first, l2f.second)
    // 'o' oval loop + crisp upward-right flick tail
    val o1 = p(0.76f, 0.79f); val o2 = p(0.745f, 0.44f); val o3 = p(0.835f, 0.44f)
    out.cubicTo(o1.first, o1.second, o2.first, o2.second, o3.first, o3.second)
    val o4 = p(0.915f, 0.44f); val o5 = p(0.905f, 0.79f); val o6 = p(0.815f, 0.79f)
    out.cubicTo(o4.first, o4.second, o5.first, o5.second, o6.first, o6.second)
    val o7 = p(0.745f, 0.79f); val o8 = p(0.765f, 0.46f); val o9 = p(0.845f, 0.46f)
    out.cubicTo(o7.first, o7.second, o8.first, o8.second, o9.first, o9.second)
    val t1 = p(0.895f, 0.46f); val t2 = p(0.925f, 0.42f); val t3 = p(0.965f, 0.38f)
    out.cubicTo(t1.first, t1.second, t2.first, t2.second, t3.first, t3.second)
}

private fun nxWave(v: Float): Float = v * 3.0f

internal fun DrawScope.drawHelloNeonRibbon(
    path: Path,
    highlightPath: Path,
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val effEnergy = if (reducedMotion) 0f else energy.coerceIn(0f, 1f)
    val drawW = w * 0.96f
    val drawH = minOf(h * 0.86f, drawW * 0.56f)
    val left = (w - drawW) / 2f
    val top = (h - drawH) / 2f
    val waveAmp = if (reducedMotion) 0f else 0.012f + 0.042f * effEnergy
    val waveOff = if (reducedMotion) 0f else phase * palette.spinSpeed * 1.4f

    buildHelloRibbonPath(path, left, top, drawW, drawH, waveOff, waveAmp)
    buildHelloRibbonPath(highlightPath, left, top - drawH * 0.018f, drawW, drawH, waveOff, waveAmp)

    // Smoothly traveling multi-color Apple "hello" glass gradient across ribbon
    val shift = if (reducedMotion) 0f else sin(phase * 0.85f) * drawW * 0.14f
    val colors = if (isMuted) {
        listOf(Sx.OrbSlateLight, Sx.OrbSlateMid, Sx.OrbSlateDark, Sx.OrbSlateMid, Sx.OrbSlateLight)
    } else {
        listOf(
            Sx.HelloCyan,
            Sx.HelloViolet,
            Sx.HelloOrange,
            Sx.HelloCoral,
            Sx.HelloBlue,
            Sx.HelloAmber,
            Sx.HelloCoral,
            Sx.HelloMagenta,
            Sx.HelloCyan
        )
    }
    val brush = Brush.linearGradient(
        colors = colors,
        start = Offset(left + shift, top + drawH * 0.2f),
        end = Offset(left + drawW + shift, top + drawH * 0.8f)
    )
    val baseStroke = (drawW * 0.056f).coerceIn(8f, 26f)

    // Pass 1: Soft ambient radiant bloom behind ribbon
    drawPath(
        path = path,
        brush = brush,
        alpha = if (isMuted) 0.10f else 0.18f + 0.12f * effEnergy,
        style = Stroke(width = baseStroke * 2.35f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Pass 2: Translucent outer neon glass tube
    drawPath(
        path = path,
        brush = brush,
        alpha = if (isMuted) 0.25f else 0.36f + 0.10f * effEnergy,
        style = Stroke(width = baseStroke * 1.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Pass 3: Core saturated glowing ribbon stroke
    drawPath(
        path = path,
        brush = brush,
        alpha = if (isMuted) 0.65f else 0.94f,
        style = Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Pass 4: Specular glossy glass inner core highlight
    drawPath(
        path = highlightPath,
        color = Sx.White,
        alpha = if (isMuted) 0.30f else 0.56f + 0.22f * effEnergy,
        style = Stroke(width = (baseStroke * 0.22f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Compatibility helper retained for `LearnerReactiveOrb` & `TutorSelectionScreen` previews:
 * renders a luminous neon cursive ribbon loop tinted in the tutor's official Gemini voice palette.
 */
internal fun DrawScope.drawChatGptVoiceCircle(
    clipPath: Path,
    palette: OrbVoicePalette,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    val cx = center.x
    val cy = center.y
    val r = size.minDimension * 0.42f
    val drift = if (reducedMotion) 0.4f else phase * palette.spinSpeed
    val amp = if (reducedMotion) 0f else (0.04f + 0.08f * energy)

    // Soft circular studio glow halo
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to palette.halo.copy(alpha = if (isMuted) 0.18f else 0.52f),
            0.7f to palette.accent.copy(alpha = if (isMuted) 0.04f else 0.18f),
            1.0f to Color.Transparent,
            center = center,
            radius = r * 1.25f
        ),
        radius = r * 1.25f,
        center = center
    )

    clipPath.reset()
    val w = r * 1.72f
    val x0 = cx - w / 2f
    clipPath.moveTo(x0, cy + sin(drift) * r * amp)
    clipPath.cubicTo(
        x0 + w * 0.22f, cy - r * 0.68f,
        x0 + w * 0.42f, cy + r * 0.68f,
        cx, cy + cos(drift) * r * amp
    )
    clipPath.cubicTo(
        x0 + w * 0.60f, cy - r * 0.68f,
        x0 + w * 0.80f, cy + r * 0.55f,
        x0 + w, cy - r * 0.10f + sin(drift + 1.2f) * r * amp
    )

    val ribbonBrush = Brush.linearGradient(
        colors = if (isMuted) listOf(Sx.OrbSlateLight, Sx.OrbSlateMid, Sx.OrbSlateDark)
        else listOf(palette.deep, palette.mid, palette.bright, Sx.HelloCoral),
        start = Offset(x0, cy - r * 0.4f),
        end = Offset(x0 + w, cy + r * 0.4f)
    )
    val sw = (r * 0.28f).coerceAtLeast(4f)
    drawPath(clipPath, ribbonBrush, alpha = 0.25f, style = Stroke(sw * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(clipPath, ribbonBrush, alpha = 0.94f, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(clipPath, Sx.White, alpha = 0.55f, style = Stroke((sw * 0.24f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Mini glowing voice ribbon preview for `TutorSelectionScreen` (all 8 Gemini Tutor IDs). */
@Composable
fun VoicePaletteOrbBadge(
    voiceId: String,
    size: Dp = 62.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = OrbVoicePalettes.forVoice(voiceId)
    val path = remember { Path() }
    val transition = rememberInfiniteTransition(label = "tutor_ribbon_$voiceId")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (animated) 6400 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tutor_phase_$voiceId"
    )
    Canvas(modifier = modifier.size(size)) {
        drawChatGptVoiceCircle(
            clipPath = path,
            palette = palette,
            phase = if (animated) phase else 0.7f,
            energy = 0.45f,
            isMuted = false,
            reducedMotion = !animated
        )
    }
}

/**
 * Hero SpeakX Tutor Element — luminous Apple cursive "hello" neon glass ribbon
 * (from user snapshot / pin.it/17trAORyW) with speech-reactive ripple & multi-color shimmer.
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
    val path = remember { Path() }
    val highlight = remember { Path() }
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = isMuted)
    val transition = rememberInfiniteTransition(label = "hello_neon_ribbon")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 3800 else 7600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ribbon_phase"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(210.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isMuted -> 0.05f
            isAiSpeaking -> (0.78f + aiAmp * 0.22f).coerceIn(0.78f, 1.0f)
            isThinking -> 0.55f
            isUserSpeaking -> (0.48f + micLevel * 0.42f).coerceIn(0.48f, 0.90f)
            else -> 0.26f
        }
        drawHelloNeonRibbon(
            path = path,
            highlightPath = highlight,
            palette = palette,
            phase = if (reducedMotion) 0.45f else phase,
            energy = energy,
            isMuted = isMuted,
            reducedMotion = reducedMotion
        )
    }
}
