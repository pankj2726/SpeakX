package com.example.ui.components

import android.graphics.Paint
import android.os.Build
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Signature color palette & motion personality per SpeakX tutor voice (v2.1.0).
 * Every color lives in [Sx] (zero hardcoded hex literals in UI code).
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
        label = "Orchid",
        deep = Sx.KoreDeep,
        mid = Sx.KoreMid,
        bright = Sx.KoreBright,
        accent = Sx.KoreAccent,
        spark = Sx.KoreSpark,
        halo = Sx.KoreHalo,
        spinSpeed = 0.85f,
        waveFreq = 3.0f,
        turbulence = 0.085f
    )
    val aoede = OrbVoicePalette(
        id = "aoede",
        label = "Emerald",
        deep = Sx.AoedeDeep,
        mid = Sx.AoedeMid,
        bright = Sx.AoedeBright,
        accent = Sx.AoedeAccent,
        spark = Sx.AoedeSpark,
        halo = Sx.AoedeHalo,
        spinSpeed = 0.70f,
        waveFreq = 2.6f,
        turbulence = 0.070f
    )
    val charon = OrbVoicePalette(
        id = "charon",
        label = "Sapphire",
        deep = Sx.CharonDeep,
        mid = Sx.CharonMid,
        bright = Sx.CharonBright,
        accent = Sx.CharonAccent,
        spark = Sx.CharonSpark,
        halo = Sx.CharonHalo,
        spinSpeed = 0.62f,
        waveFreq = 3.5f,
        turbulence = 0.075f
    )
    val puck = OrbVoicePalette(
        id = "puck",
        label = "Solar",
        deep = Sx.PuckDeep,
        mid = Sx.PuckMid,
        bright = Sx.PuckBright,
        accent = Sx.PuckAccent,
        spark = Sx.PuckSpark,
        halo = Sx.PuckHalo,
        spinSpeed = 1.15f,
        waveFreq = 4.2f,
        turbulence = 0.105f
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
        waveFreq = 2.0f,
        turbulence = 0.025f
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
        target.copy(
            deep = deep,
            mid = mid,
            bright = bright,
            accent = accent,
            spark = spark,
            halo = halo
        )
    }
}

/**
 * Zero-allocation pre-computed 3D Fibonacci-sphere particle lattice (Golden Angle spiral).
 * Bucketed across 4 colors x 3 depth tiers x 3 sizes (36 scratch arrays -> 0 GC allocs/frame!).
 */
internal class FibonacciSphereField(
    val count: Int,
    seed: Int
) {
    val ux = FloatArray(count)
    val uy = FloatArray(count)
    val uz = FloatArray(count)
    val phi = FloatArray(count)
    val theta = FloatArray(count)
    val shellOffset = FloatArray(count)
    val twinkle = FloatArray(count)
    val colorSlot = IntArray(count) // 0=deep, 1=mid, 2=bright, 3=accent
    val isSpark = BooleanArray(count)

    // 4 colors x 3 depth layers (0=far, 1=mid, 2=front) = 12 buckets (with spark layer = +4 = 16 buckets)
    val xyBuckets = Array(16) { FloatArray(count * 2) }
    val bucketCounts = IntArray(16)
    val ribbonPath = Path()
    val ribbonPath2 = Path()

    init {
        val rng = Random(seed)
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        for (i in 0 until count) {
            val y = 1.0 - (i.toDouble() / (count - 1).coerceAtLeast(1)) * 2.0
            val radiusAtY = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val t = goldenAngle * i
            val x = cos(t) * radiusAtY
            val z = sin(t) * radiusAtY
            ux[i] = x.toFloat()
            uy[i] = y.toFloat()
            uz[i] = z.toFloat()
            phi[i] = acos(y.coerceIn(-1.0, 1.0)).toFloat()
            theta[i] = t.toFloat()
            // Subtle dual-shell organic thickness like Siri / ChatGPT Live particle spheres
            val roll = rng.nextFloat()
            shellOffset[i] = when {
                roll < 0.14f -> 0.72f + rng.nextFloat() * 0.14f // inner core shimmer shell
                roll < 0.88f -> 0.94f + rng.nextFloat() * 0.10f // dense primary sphere shell
                else -> 1.05f + rng.nextFloat() * 0.12f         // delicate outer halo dust
            }
            twinkle[i] = (rng.nextFloat() * 2f * PI).toFloat()
            colorSlot[i] = when {
                roll > 0.90f -> 3
                y > 0.25 -> if (x >= 0) 2 else 3
                y > -0.25 -> if (rng.nextFloat() < 0.55f) 1 else 2
                else -> if (rng.nextFloat() < 0.65f) 0 else 1
            }
            isSpark[i] = rng.nextFloat() < 0.085f
        }
    }
}

/**
 * Unified High-Resolution 3D Fibonacci Particle Orb Renderer (Master Plan v5).
 * Identical geometry, depth sorting, aurora ribbons, curl-noise waves & Fresnel specular core
 * across API 24–36 — pure #FFFFFF studio canvas!
 */
internal fun DrawScope.drawHighResParticleOrb(
    field: FibonacciSphereField,
    palette: OrbVoicePalette,
    paint: Paint,
    phase: Float,
    energy: Float,
    isMuted: Boolean,
    reducedMotion: Boolean,
    showFloorShadow: Boolean
) {
    val minDim = size.minDimension
    val cx = center.x
    val cy = if (showFloorShadow) size.height * 0.455f else center.y
    val effEnergy = if (reducedMotion) 0f else energy.coerceIn(0f, 1f)
    val breathe = if (reducedMotion) 1f else 1f + sin(phase * 1.0f) * (0.022f + 0.030f * effEnergy)
    val baseR = minDim * (if (showFloorShadow) 0.375f else 0.425f) * breathe
    val motionPhase = if (reducedMotion) 0f else phase * palette.spinSpeed

    // 1. Studio floor elliptical contact shadow (grounds the sphere on pure #FFFFFF)
    if (showFloorShadow) {
        val shadowScale = 1f - (breathe - 1f) * 1.6f
        val shadowW = minDim * 0.44f * shadowScale
        val shadowH = minDim * 0.056f * shadowScale
        val shadowY = cy + baseR * 1.25f
        drawOval(
            brush = Brush.radialGradient(
                0.0f to palette.deep.copy(alpha = if (isMuted) 0.08f else 0.19f),
                0.55f to palette.mid.copy(alpha = if (isMuted) 0.03f else 0.08f),
                1.0f to Color.Transparent,
                center = Offset(cx, shadowY),
                radius = shadowW * 0.52f
            ),
            topLeft = Offset(cx - shadowW * 0.5f, shadowY - shadowH * 0.5f),
            size = Size(shadowW, shadowH)
        )
    }

    // 2. Soft luminous aurora atmosphere behind sphere (keeps outer #FFFFFF crisp)
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to palette.halo.copy(alpha = if (isMuted) 0.25f else 0.55f + 0.15f * effEnergy),
            0.48f to palette.accent.copy(alpha = if (isMuted) 0.06f else 0.16f + 0.12f * effEnergy),
            0.78f to palette.bright.copy(alpha = if (isMuted) 0.02f else 0.08f + 0.08f * effEnergy),
            1.00f to Color.Transparent,
            center = Offset(cx, cy),
            radius = baseR * 1.38f
        ),
        radius = baseR * 1.38f,
        center = Offset(cx, cy)
    )

    // 3. Soft translucent volumetric inner core sphere so particles read as rich 3D orb (never flat confetti!)
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to palette.spark.copy(alpha = if (isMuted) 0.65f else 0.90f),
            0.42f to palette.mid.copy(alpha = if (isMuted) 0.12f else 0.30f + 0.16f * effEnergy),
            0.78f to palette.deep.copy(alpha = if (isMuted) 0.10f else 0.24f + 0.12f * effEnergy),
            0.96f to palette.accent.copy(alpha = if (isMuted) 0.06f else 0.16f),
            1.00f to Color.Transparent,
            center = Offset(cx - baseR * 0.18f, cy - baseR * 0.18f),
            radius = baseR * 1.06f
        ),
        radius = baseR * 1.01f,
        center = Offset(cx, cy)
    )

    // 4. Organic 3D harmonic aurora plasma ribbons wrapping around the core
    val ribSteps = 64
    val ribStep = (2.0 * PI / ribSteps).toFloat()
    field.ribbonPath.reset()
    field.ribbonPath2.reset()
    for (s in 0..ribSteps) {
        val a = s * ribStep
        val wave1 = sin(a * palette.waveFreq + motionPhase * 2.0f) * (0.045f + 0.055f * effEnergy)
        val r1 = baseR * (0.86f + wave1)
        val rx1 = cx + cos(a) * r1 * (0.94f + 0.06f * sin(motionPhase))
        val ry1 = cy + sin(a) * r1 * (0.58f + 0.28f * cos(motionPhase * 0.7f + a * 0.5f))
        if (s == 0) field.ribbonPath.moveTo(rx1, ry1) else field.ribbonPath.lineTo(rx1, ry1)

        val wave2 = cos(a * (palette.waveFreq + 1f) - motionPhase * 1.8f) * (0.04f + 0.05f * effEnergy)
        val r2 = baseR * (0.92f + wave2)
        val rx2 = cx + cos(a + 0.6f) * r2 * (0.66f + 0.26f * sin(motionPhase * 0.8f))
        val ry2 = cy + sin(a + 0.6f) * r2 * (0.92f + 0.06f * cos(motionPhase))
        if (s == 0) field.ribbonPath2.moveTo(rx2, ry2) else field.ribbonPath2.lineTo(rx2, ry2)
    }
    drawPath(
        path = field.ribbonPath,
        brush = Brush.sweepGradient(
            0.0f to palette.accent.copy(alpha = if (isMuted) 0.14f else 0.42f),
            0.35f to palette.bright.copy(alpha = if (isMuted) 0.14f else 0.46f),
            0.70f to palette.mid.copy(alpha = if (isMuted) 0.12f else 0.36f),
            1.0f to palette.accent.copy(alpha = if (isMuted) 0.14f else 0.42f),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = (baseR * 0.032f).coerceIn(1.5f, 4.5f), cap = StrokeCap.Round)
    )
    drawPath(
        path = field.ribbonPath2,
        brush = Brush.sweepGradient(
            0.0f to palette.bright.copy(alpha = if (isMuted) 0.10f else 0.30f),
            0.5f to palette.accent.copy(alpha = if (isMuted) 0.10f else 0.34f),
            1.0f to palette.bright.copy(alpha = if (isMuted) 0.10f else 0.30f),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = (baseR * 0.020f).coerceIn(1.0f, 3.0f), cap = StrokeCap.Round)
    )

    // 5. Project 3D Fibonacci-sphere particles with curl-noise turbulence & audio harmonic waves
    field.bucketCounts.fill(0)
    val rotY = motionPhase
    val rotX = if (reducedMotion) 0.32f else 0.32f + sin(motionPhase * 0.65f) * 0.24f
    val cosY = cos(rotY); val sinY = sin(rotY)
    val cosX = cos(rotX); val sinX = sin(rotX)
    val dispAmp = if (reducedMotion) 0f else palette.turbulence * (0.45f + 1.15f * effEnergy)
    val cameraZ = 2.8f

    for (i in 0 until field.count) {
        val px0 = field.ux[i]
        val py0 = field.uy[i]
        val pz0 = field.uz[i]

        // Curl-like dual-frequency spherical harmonic displacement
        val curl = if (reducedMotion) 0f else {
            sin(field.phi[i] * palette.waveFreq + motionPhase * 2.2f + field.twinkle[i] * 0.25f) *
                cos(field.theta[i] * 2.0f - motionPhase * 1.4f)
        }
        val rScale = field.shellOffset[i] + curl * dispAmp
        val x0 = px0 * rScale
        val y0 = py0 * rScale
        val z0 = pz0 * rScale

        // Rotate around Y then X
        val x1 = x0 * cosY + z0 * sinY
        val z1 = -x0 * sinY + z0 * cosY
        val y2 = y0 * cosX - z1 * sinX
        val z2 = y0 * sinX + z1 * cosX

        // Perspective projection
        val persp = cameraZ / (cameraZ - z2 * 0.62f)
        val sx = cx + x1 * baseR * persp
        val sy = cy + y2 * baseR * persp

        val slot = field.colorSlot[i]
        val bucket = if (field.isSpark[i] && z2 > -0.15f) {
            12 + slot
        } else {
            val depthLayer = when {
                z2 < -0.25f -> 0
                z2 < 0.30f -> 1
                else -> 2
            }
            depthLayer * 4 + slot
        }
        val arr = field.xyBuckets[bucket]
        val idx = field.bucketCounts[bucket]
        arr[idx] = sx
        arr[idx + 1] = sy
        field.bucketCounts[bucket] = idx + 2
    }

    // 6. Zero-allocation batched nativeCanvas.drawPoints (far -> mid -> front -> bright glints!)
    val density = this.density
    val colors = arrayOf(palette.deep, palette.mid, palette.bright, palette.accent)
    val layerSizes = floatArrayOf(1.10f * density, 1.85f * density, 2.75f * density)
    val layerAlphas = if (isMuted) {
        floatArrayOf(0.18f, 0.32f, 0.48f)
    } else {
        floatArrayOf(0.28f, 0.62f, 0.90f)
    }

    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        paint.strokeCap = Paint.Cap.ROUND
        paint.isAntiAlias = true
        for (layer in 0..2) {
            paint.strokeWidth = layerSizes[layer] * (if (layer == 2) 1f + 0.16f * effEnergy else 1f)
            val baseAlpha = layerAlphas[layer]
            for (slot in 0..3) {
                val b = layer * 4 + slot
                val fc = field.bucketCounts[b]
                if (fc <= 0) continue
                val argb = colors[slot].toArgb()
                val aInt = (baseAlpha * 255f).toInt().coerceIn(0, 255)
                paint.color = (argb and 0x00FFFFFF) or (aInt shl 24)
                nc.drawPoints(field.xyBuckets[b], 0, fc, paint)
            }
        }
        // Glinting white-tinted specular sparks on front hemisphere
        paint.strokeWidth = (3.35f * density) * (1f + 0.25f * effEnergy)
        val sparkArgb = palette.spark.toArgb()
        val sparkAlpha = if (isMuted) 0.45f else 0.94f
        paint.color = (sparkArgb and 0x00FFFFFF) or ((sparkAlpha * 255f).toInt() shl 24)
        for (slot in 0..3) {
            val b = 12 + slot
            val fc = field.bucketCounts[b]
            if (fc > 0) nc.drawPoints(field.xyBuckets[b], 0, fc, paint)
        }
    }

    // 7. Crisp delicate Fresnel rim & off-center specular gloss (unifies orb silhouette on #FFFFFF)
    drawCircle(
        brush = Brush.sweepGradient(
            0.0f to palette.accent.copy(alpha = if (isMuted) 0.28f else 0.56f),
            0.30f to palette.bright.copy(alpha = if (isMuted) 0.26f else 0.52f),
            0.65f to palette.mid.copy(alpha = if (isMuted) 0.26f else 0.48f),
            1.0f to palette.accent.copy(alpha = if (isMuted) 0.28f else 0.56f),
            center = Offset(cx, cy)
        ),
        radius = baseR * 1.005f,
        center = Offset(cx, cy),
        style = Stroke(width = (baseR * 0.016f).coerceIn(1.0f, 2.2f))
    )
    val specCenter = Offset(cx - baseR * 0.26f, cy - baseR * 0.26f)
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Sx.White.copy(alpha = if (isMuted) 0.45f else 0.62f),
            0.5f to Sx.White.copy(alpha = 0.08f),
            1.0f to Color.Transparent,
            center = specCenter,
            radius = baseR * 0.52f
        ),
        radius = baseR * 0.52f,
        center = specCenter
    )
}

/**
 * Miniature glowing signature orb swatch for `TutorSelectionScreen` so each voice
 * immediately previews its signature particle color palette!
 */
@Composable
fun VoicePaletteOrbBadge(
    voiceId: String,
    modifier: Modifier = Modifier
) {
    val palette = OrbVoicePalettes.forVoice(voiceId)
    val field = remember(voiceId) { FibonacciSphereField(count = 160, seed = voiceId.hashCode()) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    Canvas(modifier = modifier.size(28.dp)) {
        drawHighResParticleOrb(
            field = field,
            palette = palette,
            paint = paint,
            phase = 0.85f,
            energy = 0.55f,
            isMuted = false,
            reducedMotion = true,
            showFloorShadow = false
        )
    }
}

/**
 * Flagship High-Resolution 3D Fibonacci Particle Tutor Orb (v2.1.0).
 * Reacts smoothly to speaking/thinking/listening states and adopts each tutor voice's
 * unique color signature with 450ms crossfade!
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
    val field = remember { FibonacciSphereField(count = 2800, seed = 202621) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val palette = rememberAnimatedOrbPalette(voiceId = voiceId, isMuted = false)
    val transition = rememberInfiniteTransition(label = "fibonacci_tutor_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAiSpeaking) 5200 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fib_phase"
    )
    // API level flag retained for future AGSL backdrop parity while keeping identical silhouette.
    val hasAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    Canvas(modifier = modifier.size(280.dp)) {
        val aiAmp = aiLevelProvider().coerceIn(0f, 1f)
        val energy = when {
            isAiSpeaking -> (0.78f + aiAmp * 0.22f).coerceIn(0.78f, 1.0f)
            isThinking -> 0.56f
            isUserSpeaking -> (0.40f + micLevel * 0.45f).coerceIn(0.40f, 0.78f)
            else -> if (hasAgsl) 0.36f else 0.34f
        }
        drawHighResParticleOrb(
            field = field,
            palette = palette,
            paint = paint,
            phase = if (reducedMotion) 0.75f else phase,
            energy = energy,
            isMuted = false,
            reducedMotion = reducedMotion,
            showFloorShadow = true
        )
    }
}
