package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-allocation pre-computed polar particle buffer for the Cosmic Dust Vortex
 * inspired by https://pin.it/7Ba5ymUIq ("Dust Logo"):
 *  - Pure pitch-black central void (inner hole radius >= 0.44 * R)
 *  - Dense glowing annular dust band (~0.56..0.76 * R)
 *  - Organic scattered outer stardust falloff (0.76..0.99 * R)
 *  - Bucketed by (colorBucket, sizeBucket) so nativeCanvas.drawPoints emits zero GC garbage!
 */
internal class DustParticleField(
    val count: Int,
    seed: Int
) {
    val angles = FloatArray(count)
    val baseRadii = FloatArray(count)
    val angularSpeeds = FloatArray(count)
    val twinkleOffsets = FloatArray(count)
    val colorBucket = IntArray(count) // 0=deep, 1=core violet, 2=bright magenta, 3=lilac sparkle
    val sizeBucket = IntArray(count)  // 0=micro, 1=fine, 2=glint

    // Pre-allocated XY scratch arrays per bucket (4 colors x 3 sizes = 12 buckets)
    val xyBuckets = Array(12) { FloatArray(count * 2) }
    val bucketCounts = IntArray(12)

    init {
        val rng = Random(seed)
        for (i in 0 until count) {
            angles[i] = (rng.nextFloat() * 2f * PI).toFloat()
            // Gaussian-like annular distribution around 0.65 * maxR with crisp hollow void center!
            val bandRoll = rng.nextFloat()
            val r = when {
                bandRoll < 0.08f -> 0.41f + rng.nextFloat() * 0.13f // sparse inner rim dust
                bandRoll < 0.64f -> {
                    // Dense luminous ring band
                    val g = (rng.nextFloat() + rng.nextFloat()) * 0.5f
                    0.52f + g * 0.24f
                }
                bandRoll < 0.90f -> 0.72f + rng.nextFloat() * 0.18f // soft outer scatter
                else -> 0.86f + rng.nextFloat() * 0.14f             // stray cosmic specks
            }
            baseRadii[i] = r
            angularSpeeds[i] = (0.18f + rng.nextFloat() * 0.48f) * (if (r < 0.68f) 1f else 0.55f)
            twinkleOffsets[i] = (rng.nextFloat() * 2f * PI).toFloat()

            // Assign radial color grading: outer/inner deeper indigo, mid-ring neon violet/lilac glint
            val distFromPeak = abs(r - 0.64f)
            colorBucket[i] = when {
                distFromPeak > 0.17f -> 0
                rng.nextFloat() < 0.11f -> 3
                distFromPeak < 0.085f && rng.nextFloat() < 0.55f -> 2
                else -> 1
            }
            sizeBucket[i] = when {
                colorBucket[i] == 3 && rng.nextFloat() < 0.45f -> 2
                rng.nextFloat() < 0.36f -> 1
                else -> 0
            }
        }
    }
}

internal fun DrawScope.drawCosmicDustVortex(
    field: DustParticleField,
    palette: List<Color>, // exactly 4 colors: deep, core, bright, sparkle
    paint: Paint,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean
) {
    val c = center
    val maxR = size.minDimension * 0.49f

    // 1. Subtle radial bloom behind ONLY the annular dust band (keeps center pitch-black!)
    val bloomAlpha = if (isMuted) 0.10f else (0.20f + 0.24f * energy).coerceIn(0.18f, 0.46f)
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to Sx.DustVoid,
            0.34f to Sx.DustVoid,
            0.52f to palette[0].copy(alpha = bloomAlpha * 0.72f),
            0.65f to palette[1].copy(alpha = bloomAlpha),
            0.78f to palette[0].copy(alpha = bloomAlpha * 0.38f),
            1.00f to Color.Transparent,
            center = c,
            radius = maxR
        ),
        radius = maxR,
        center = c
    )

    // 2. Populate bucketed float arrays with zero heap allocations
    field.bucketCounts.fill(0)
    val motionEnergy = if (reducedMotion) 0f else energy
    val pulseExpand = 1f + sin(phase * 1.5f) * 0.03f * motionEnergy

    for (i in 0 until field.count) {
        val baseAngle = field.angles[i]
        val theta = if (reducedMotion) baseAngle else baseAngle + phase * field.angularSpeeds[i] * 0.35f
        val baseR = field.baseRadii[i]
        // Organic azimuthal hotspots & acoustic sound-wave ripple when speaking
        val hotspot = if (reducedMotion) 0f else sin(baseAngle * 3f - phase * 2.2f) * 0.035f * motionEnergy
        val waveRipple = if (reducedMotion) 0f else sin(baseAngle * 6f + phase * 3.1f + field.twinkleOffsets[i]) * 0.025f * motionEnergy
        val rNorm = (baseR * pulseExpand + hotspot + waveRipple).coerceIn(0.39f, 0.99f)
        val r = rNorm * maxR
        val x = c.x + cos(theta) * r
        val y = c.y + sin(theta) * r

        val bucket = field.colorBucket[i] * 3 + field.sizeBucket[i]
        val idx = field.bucketCounts[bucket]
        val arr = field.xyBuckets[bucket]
        arr[idx] = x
        arr[idx + 1] = y
        field.bucketCounts[bucket] = idx + 2
    }

    // 3. Single native batch draw per (color, size) bucket — crisp pinpoint stardust texture!
    val density = this.density
    val baseSizesPx = floatArrayOf(1.15f * density, 1.95f * density, 2.85f * density)
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        paint.strokeCap = Paint.Cap.ROUND
        paint.isAntiAlias = true
        for (colorIdx in 0..3) {
            val baseColor = palette[colorIdx]
            val argb = baseColor.toArgb()
            val alphaMul = when {
                isMuted -> 0.42f + colorIdx * 0.08f
                colorIdx == 0 -> 0.58f
                colorIdx == 1 -> 0.80f + 0.16f * energy
                colorIdx == 2 -> 0.88f + 0.12f * energy
                else -> 0.95f
            }.coerceIn(0.15f, 1.0f)
            val aInt = (alphaMul * 255f).toInt().coerceIn(0, 255)
            paint.color = (argb and 0x00FFFFFF) or (aInt shl 24)
            for (sizeIdx in 0..2) {
                val bucket = colorIdx * 3 + sizeIdx
                val floatCount = field.bucketCounts[bucket]
                if (floatCount <= 0) continue
                paint.strokeWidth = baseSizesPx[sizeIdx] * (if (sizeIdx == 2 && !reducedMotion) 1f + 0.25f * energy else 1f)
                nc.drawPoints(field.xyBuckets[bucket], 0, floatCount, paint)
            }
        }
    }

    // 4. Clean deep-black inner void anchor (ensures the hollow center stays unmistakably pure!)
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to Sx.DustVoid,
            0.78f to Sx.DustVoid,
            1.00f to Color.Transparent,
            center = c,
            radius = maxR * 0.42f
        ),
        radius = maxR * 0.42f,
        center = c
    )
}

/**
 * Upgraded Tutor Acoustic Element — Cosmic Dust Particle Vortex inspired by
 * https://pin.it/7Ba5ymUIq ("Dust Logo"): pure #000000 central void surrounded
 * by ~1,200 shimmering electric violet, purple, lavender-magenta & white-lilac stardust motes.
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
    aiLevelProvider: () -> Float = { 0f }
) {
    val field = remember { DustParticleField(count = 1200, seed = 202631) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val transition = rememberInfiniteTransition(label = "cosmic_tutor_vortex")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 4800 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vortex_phase"
    )

    val palette = when {
        isAiSpeaking -> listOf(Sx.DustIndigo, Sx.DustViolet, Sx.DustMagenta, Sx.DustSpark)
        isThinking -> listOf(Sx.DustIndigo, Sx.DustCoolBlue, Sx.DustPurple, Sx.DustLilac)
        isUserSpeaking -> listOf(Sx.DustIndigo, Sx.DustCoolBlue, Sx.DustMagenta, Sx.DustLilac)
        else -> listOf(Sx.DustIndigo, Sx.DustViolet, Sx.DustPurple, Sx.DustLilac)
    }

    Canvas(modifier = modifier.size(260.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isAiSpeaking -> (0.78f + aiAmp * 0.25f).coerceIn(0.78f, 1.0f)
            isThinking -> 0.52f
            isUserSpeaking -> (0.35f + micLevel * 0.55f).coerceIn(0.35f, 0.72f)
            else -> 0.26f
        }
        drawCosmicDustVortex(
            field = field,
            palette = palette,
            paint = paint,
            phase = if (reducedMotion) 0f else phase,
            energy = energy,
            isMuted = false,
            reducedMotion = reducedMotion
        )
    }
}
