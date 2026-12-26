package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx
import kotlin.math.cos
import kotlin.math.sin

/**
 * Semantic categories for [NeoSvgBadge] — completely replaces all legacy Unicode emojis
 * and all hardcoded hex literals previously in WordArtBadge.kt.
 */
enum class NeoBadgeCategory {
    SPARK,
    TARGET,
    RECEIPT,
    ISLAND,
    WEATHER,
    BOOK,
    CLOCK,
    CALENDAR,
    SPROUT,
    MIC,
    COFFEE,
    COMPASS,
    WRENCH,
    GLOBE,
    CHAT,
    HEART,
    MUSIC,
    CAMERA,
    BRIEFCASE,
    BOLT,
    STAR,
    LAYERS,
    KEY,
    FLAME,
    SHIELD,
    PEN,
    SCISSORS,
    UMBRELLA,
    HEADPHONES,
    BICYCLE,
    LUGGAGE,
    ENVELOPE;

    companion object {
        fun fromKey(rawKey: String, wordFallback: String = ""): NeoBadgeCategory {
            val k = rawKey.lowercase().trim().ifBlank { wordFallback.lowercase().trim() }
            return when {
                k.containsAny("sparkle", "introduce", "opportunity", "enthusiastic", "wow", "slay", "vibe") -> SPARK
                k.containsAny("target", "confident", "priority", "essential", "accurate", "particularly", "focus", "goal") -> TARGET
                k.containsAny("receipt", "compare", "bill", "price", "shop", "finance", "money", "upi") -> RECEIPT
                k.containsAny("island", "sea", "beach", "ocean", "vacation", "nature") -> ISLAND
                k.containsAny("weather", "sun_cloud", "rain", "petrichor", "monsoon", "anxious", "cloud") -> WEATHER
                k.containsAny("book", "library", "read", "story", "tsundoku", "summarize", "borrow", "recommend", "chapter") -> BOOK
                k.containsAny("bolt", "clutch", "fast", "flex", "energy", "sprint", "timer", "power", "no cap") -> BOLT
                k.containsAny("clock", "time", "wednesday", "routine", "consistent", "brief", "tense", "past", "future") -> CLOCK
                k.containsAny("calendar", "schedule", "appointment", "deadline", "reschedule", "postpone", "prepone") -> CALENDAR
                k.containsAny("sprout", "habit", "progress", "patience", "development", "grow", "mindset") -> SPROUT
                k.containsAny("mic", "voice", "fluent", "articulate", "hesitate", "pronounc", "speak", "feedback", "sound") -> MIC
                k.containsAny("coffee", "chai", "tea", "cafe", "breakfast", "dining", "restaurant", "sandwich", "chocolate", "food") -> COFFEE
                k.containsAny("compass", "travel", "wander", "reliable", "curious", "approach", "diplomatic", "negotiate") -> COMPASS
                k.containsAny("wrench", "plumber", "solution", "jugaad", "fix", "tool", "build", "error") -> WRENCH
                k.containsAny("globe", "world", "culture", "country", "global", "airport", "language") -> GLOBE
                k.containsAny("flower", "polite", "peaceful", "grateful", "empathy", "saudade", "heart", "kind", "friend", "family") -> HEART
                k.containsAny("guitar", "music", "melody", "mellifluous", "rhythm", "song") -> MUSIC
                k.containsAny("camera", "photo", "image", "eye", "vision", "clarify", "honest", "sonder") -> CAMERA
                k.containsAny("work", "office", "career", "interview", "meeting", "formal", "email", "loop", "page") -> BRIEFCASE
                k.containsAny("star", "shine", "serendipity", "ineffable", "eloquent", "hero", "main character") -> STAR
                k.containsAny("layer", "palimpsest", "grammar", "modal", "passive", "indirect", "rule", "structure") -> LAYERS
                k.containsAny("key", "secret", "unlock", "idiom", "low-key", "high-key", "clue", "ephemeral") -> KEY
                k.containsAny("flame", "streak", "hot", "trend", "fire", "passion") -> FLAME
                k.containsAny("shield", "safe", "trust", "sus", "equanimity", "resilient", "calm", "privacy") -> SHIELD
                k.containsAny("pen", "write", "note", "draft", "journal", "essay", "quiz") -> PEN
                k.containsAny("scissor", "concise", "cut", "edit", "short") -> SCISSORS
                k.containsAny("umbrella", "protect", "rain", "cover") -> UMBRELLA
                k.containsAny("headphone", "listen", "audio", "podcast", "clip") -> HEADPHONES
                k.containsAny("bicycle", "journey", "flexible", "commute", "metro") -> BICYCLE
                k.containsAny("suitcase", "luggage", "pack", "trip", "flight") -> LUGGAGE
                k.containsAny("envelope", "lend", "letter", "message", "ghost", "posted") -> ENVELOPE
                else -> CHAT
            }
        }

        private fun String.containsAny(vararg needles: String): Boolean =
            needles.any { this.contains(it) }
    }
}

/**
 * Pure Neo-Brutalist Compose Vector/SVG badge — ZERO Unicode emojis, ZERO hardcoded hex.
 * Single `drawBehind` pass renders hard offset shadow, crisp pastel fill, and 2.dp NeoInk border.
 */
@Composable
fun NeoSvgBadge(
    artKey: String,
    wordFallback: String = "",
    size: Dp = 48.dp,
    monochrome: Boolean = false,
    modifier: Modifier = Modifier
) {
    val category = remember(artKey, wordFallback) { NeoBadgeCategory.fromKey(artKey, wordFallback) }
    val bg = if (monochrome) Sx.WellSoft else when (category) {
        NeoBadgeCategory.SPARK, NeoBadgeCategory.STAR, NeoBadgeCategory.FLAME -> Sx.NeoButter
        NeoBadgeCategory.TARGET, NeoBadgeCategory.KEY, NeoBadgeCategory.BOLT -> Sx.NeoCoral
        NeoBadgeCategory.RECEIPT, NeoBadgeCategory.BRIEFCASE -> Sx.NeoStone
        NeoBadgeCategory.ISLAND, NeoBadgeCategory.WEATHER, NeoBadgeCategory.GLOBE, NeoBadgeCategory.UMBRELLA -> Sx.NeoSky
        NeoBadgeCategory.BOOK, NeoBadgeCategory.HEADPHONES, NeoBadgeCategory.MUSIC, NeoBadgeCategory.LAYERS -> Sx.NeoLavender
        NeoBadgeCategory.CLOCK, NeoBadgeCategory.CALENDAR, NeoBadgeCategory.MIC, NeoBadgeCategory.COMPASS -> Sx.NeoPowder
        NeoBadgeCategory.SPROUT, NeoBadgeCategory.BICYCLE, NeoBadgeCategory.SHIELD -> Sx.NeoSage
        NeoBadgeCategory.HEART, NeoBadgeCategory.SCISSORS -> Sx.NeoBlush
        NeoBadgeCategory.COFFEE, NeoBadgeCategory.LUGGAGE, NeoBadgeCategory.ENVELOPE -> Sx.NeoPeach
        NeoBadgeCategory.WRENCH, NeoBadgeCategory.CAMERA, NeoBadgeCategory.PEN, NeoBadgeCategory.CHAT -> Sx.NeoMint
    }
    val accent = if (monochrome) Sx.Muted else when (category) {
        NeoBadgeCategory.TARGET, NeoBadgeCategory.HEART, NeoBadgeCategory.FLAME -> Sx.Red
        NeoBadgeCategory.SPARK, NeoBadgeCategory.STAR, NeoBadgeCategory.BOLT -> Sx.NeoOchre
        NeoBadgeCategory.MIC, NeoBadgeCategory.CLOCK, NeoBadgeCategory.COMPASS, NeoBadgeCategory.GLOBE -> Sx.BlueInk
        NeoBadgeCategory.SPROUT, NeoBadgeCategory.SHIELD, NeoBadgeCategory.BICYCLE -> Sx.Green
        NeoBadgeCategory.BOOK, NeoBadgeCategory.LAYERS, NeoBadgeCategory.KEY -> Sx.OrbViolet
        else -> Sx.Terracotta
    }
    val ink = Sx.NeoInk
    val path = remember { Path() }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val shadowPx = 2.5.dp.toPx()
                val corner = CornerRadius(12.dp.toPx())
                val w = this.size.width - shadowPx
                val h = this.size.height - shadowPx
                if (!monochrome) {
                    // Solid hard offset Neo-Brutalist shadow
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(shadowPx, shadowPx),
                        size = Size(w, h),
                        cornerRadius = corner
                    )
                }
                // Fill
                drawRoundRect(
                    color = bg,
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = corner
                )
                // Crisp border
                drawRoundRect(
                    color = if (monochrome) Sx.Line else ink,
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = corner,
                    style = Stroke(width = if (monochrome) 1.dp.toPx() else 1.8.dp.toPx())
                )
            }
            .padding(end = 2.5.dp, bottom = 2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
            drawNeoGlyph(category, ink, accent, path)
        }
    }
}

private fun DrawScope.drawNeoGlyph(
    category: NeoBadgeCategory,
    ink: Color,
    accent: Color,
    path: Path
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val strokeW = (w * 0.085f).coerceIn(1.6.dp.toPx(), 3.2.dp.toPx())
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    path.reset()

    when (category) {
        NeoBadgeCategory.SPARK, NeoBadgeCategory.STAR -> {
            // Sharp 4-point editorial sparkle star
            path.moveTo(cx, h * 0.06f)
            path.quadraticTo(cx, cy, w * 0.94f, cy)
            path.quadraticTo(cx, cy, cx, h * 0.94f)
            path.quadraticTo(cx, cy, w * 0.06f, cy)
            path.quadraticTo(cx, cy, cx, h * 0.06f)
            path.close()
            drawPath(path, accent)
            drawPath(path, ink, style = stroke)
            drawCircle(ink, radius = w * 0.07f, center = Offset(w * 0.80f, h * 0.20f))
        }
        NeoBadgeCategory.TARGET -> {
            drawCircle(Sx.White, radius = w * 0.42f, center = Offset(cx, cy))
            drawCircle(ink, radius = w * 0.42f, center = Offset(cx, cy), style = stroke)
            drawCircle(accent, radius = w * 0.24f, center = Offset(cx, cy))
            drawCircle(ink, radius = w * 0.24f, center = Offset(cx, cy), style = stroke)
            drawCircle(ink, radius = w * 0.09f, center = Offset(cx, cy))
        }
        NeoBadgeCategory.BOOK -> {
            path.moveTo(w * 0.14f, h * 0.20f)
            path.lineTo(cx, h * 0.30f)
            path.lineTo(w * 0.86f, h * 0.20f)
            path.lineTo(w * 0.86f, h * 0.82f)
            path.lineTo(cx, h * 0.90f)
            path.lineTo(w * 0.14f, h * 0.82f)
            path.close()
            drawPath(path, Sx.White)
            drawPath(path, ink, style = stroke)
            drawLine(ink, Offset(cx, h * 0.30f), Offset(cx, h * 0.90f), strokeW)
            drawLine(accent, Offset(w * 0.24f, h * 0.46f), Offset(w * 0.42f, h * 0.50f), strokeW)
            drawLine(accent, Offset(w * 0.58f, h * 0.50f), Offset(w * 0.76f, h * 0.46f), strokeW)
        }
        NeoBadgeCategory.RECEIPT, NeoBadgeCategory.PEN -> {
            drawRoundRect(Sx.White, Offset(w * 0.20f, h * 0.10f), Size(w * 0.60f, h * 0.80f), CornerRadius(w * 0.08f))
            drawRoundRect(ink, Offset(w * 0.20f, h * 0.10f), Size(w * 0.60f, h * 0.80f), CornerRadius(w * 0.08f), style = stroke)
            drawLine(accent, Offset(w * 0.32f, h * 0.32f), Offset(w * 0.68f, h * 0.32f), strokeW, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeW, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.32f, h * 0.68f), Offset(w * 0.56f, h * 0.68f), strokeW, StrokeCap.Round)
        }
        NeoBadgeCategory.CLOCK -> {
            drawCircle(Sx.White, radius = w * 0.40f, center = Offset(cx, cy))
            drawCircle(ink, radius = w * 0.40f, center = Offset(cx, cy), style = stroke)
            drawLine(ink, Offset(cx, cy), Offset(cx, h * 0.24f), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(cx, cy), Offset(w * 0.70f, cy), strokeW, StrokeCap.Round)
            drawCircle(ink, radius = w * 0.06f, center = Offset(cx, cy))
        }
        NeoBadgeCategory.CALENDAR -> {
            drawRoundRect(Sx.White, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.66f), CornerRadius(w * 0.10f))
            drawRoundRect(accent, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.22f), CornerRadius(w * 0.10f))
            drawRoundRect(ink, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.66f), CornerRadius(w * 0.10f), style = stroke)
            drawLine(ink, Offset(w * 0.32f, h * 0.10f), Offset(w * 0.32f, h * 0.30f), strokeW, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.68f, h * 0.10f), Offset(w * 0.68f, h * 0.30f), strokeW, StrokeCap.Round)
            drawRect(ink, Offset(w * 0.28f, h * 0.56f), Size(w * 0.16f, h * 0.16f))
        }
        NeoBadgeCategory.MIC, NeoBadgeCategory.HEADPHONES -> {
            drawRoundRect(accent, Offset(w * 0.34f, h * 0.10f), Size(w * 0.32f, h * 0.46f), CornerRadius(w * 0.16f))
            drawRoundRect(ink, Offset(w * 0.34f, h * 0.10f), Size(w * 0.32f, h * 0.46f), CornerRadius(w * 0.16f), style = stroke)
            path.moveTo(w * 0.20f, h * 0.46f)
            path.quadraticTo(cx, h * 0.78f, w * 0.80f, h * 0.46f)
            drawPath(path, ink, style = stroke)
            drawLine(ink, Offset(cx, h * 0.68f), Offset(cx, h * 0.90f), strokeW, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.30f, h * 0.90f), Offset(w * 0.70f, h * 0.90f), strokeW, StrokeCap.Round)
        }
        NeoBadgeCategory.GLOBE, NeoBadgeCategory.COMPASS -> {
            drawCircle(Sx.White, radius = w * 0.40f, center = Offset(cx, cy))
            drawCircle(ink, radius = w * 0.40f, center = Offset(cx, cy), style = stroke)
            drawLine(ink, Offset(w * 0.10f, cy), Offset(w * 0.90f, cy), strokeW)
            drawOval(ink, Offset(w * 0.30f, h * 0.10f), Size(w * 0.40f, h * 0.80f), style = stroke)
            drawCircle(accent, radius = w * 0.08f, center = Offset(cx, cy))
        }
        NeoBadgeCategory.WEATHER, NeoBadgeCategory.ISLAND, NeoBadgeCategory.UMBRELLA -> {
            drawCircle(Sx.NeoOchre, radius = w * 0.22f, center = Offset(w * 0.66f, h * 0.32f))
            drawCircle(ink, radius = w * 0.22f, center = Offset(w * 0.66f, h * 0.32f), style = stroke)
            drawRoundRect(Sx.White, Offset(w * 0.10f, h * 0.44f), Size(w * 0.70f, h * 0.34f), CornerRadius(w * 0.18f))
            drawRoundRect(ink, Offset(w * 0.10f, h * 0.44f), Size(w * 0.70f, h * 0.34f), CornerRadius(w * 0.18f), style = stroke)
        }
        NeoBadgeCategory.SPROUT -> {
            drawLine(ink, Offset(cx, h * 0.90f), Offset(cx, h * 0.38f), strokeW, StrokeCap.Round)
            path.moveTo(cx, h * 0.56f)
            path.quadraticTo(w * 0.14f, h * 0.52f, w * 0.16f, h * 0.26f)
            path.quadraticTo(w * 0.46f, h * 0.28f, cx, h * 0.56f)
            path.close()
            drawPath(path, accent)
            drawPath(path, ink, style = stroke)
            val rightLeaf = Path().apply {
                moveTo(cx, h * 0.48f)
                quadraticTo(w * 0.84f, h * 0.46f, w * 0.84f, h * 0.20f)
                quadraticTo(w * 0.56f, h * 0.22f, cx, h * 0.48f)
                close()
            }
            drawPath(rightLeaf, accent)
            drawPath(rightLeaf, ink, style = stroke)
        }
        NeoBadgeCategory.BOLT, NeoBadgeCategory.FLAME -> {
            path.moveTo(w * 0.56f, h * 0.08f)
            path.lineTo(w * 0.22f, h * 0.54f)
            path.lineTo(w * 0.48f, h * 0.54f)
            path.lineTo(w * 0.42f, h * 0.92f)
            path.lineTo(w * 0.78f, h * 0.44f)
            path.lineTo(w * 0.52f, h * 0.44f)
            path.close()
            drawPath(path, accent)
            drawPath(path, ink, style = stroke)
        }
        NeoBadgeCategory.HEART -> {
            path.moveTo(cx, h * 0.84f)
            path.cubicTo(w * 0.06f, h * 0.54f, w * 0.10f, h * 0.14f, cx, h * 0.34f)
            path.cubicTo(w * 0.90f, h * 0.14f, w * 0.94f, h * 0.54f, cx, h * 0.84f)
            path.close()
            drawPath(path, accent)
            drawPath(path, ink, style = stroke)
        }
        NeoBadgeCategory.SHIELD -> {
            path.moveTo(cx, h * 0.08f)
            path.lineTo(w * 0.84f, h * 0.22f)
            path.lineTo(w * 0.76f, h * 0.64f)
            path.lineTo(cx, h * 0.90f)
            path.lineTo(w * 0.24f, h * 0.64f)
            path.lineTo(w * 0.16f, h * 0.22f)
            path.close()
            drawPath(path, Sx.White)
            drawPath(path, ink, style = stroke)
            drawLine(accent, Offset(w * 0.36f, h * 0.50f), Offset(w * 0.47f, h * 0.62f), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(w * 0.47f, h * 0.62f), Offset(w * 0.68f, h * 0.38f), strokeW, StrokeCap.Round)
        }
        NeoBadgeCategory.LAYERS -> {
            for (i in 0..2) {
                val top = h * (0.16f + i * 0.22f)
                path.reset()
                path.moveTo(cx, top)
                path.lineTo(w * 0.88f, top + h * 0.14f)
                path.lineTo(cx, top + h * 0.28f)
                path.lineTo(w * 0.12f, top + h * 0.14f)
                path.close()
                drawPath(path, if (i == 0) accent else Sx.White)
                drawPath(path, ink, style = stroke)
            }
        }
        NeoBadgeCategory.KEY -> {
            drawCircle(Sx.White, radius = w * 0.22f, center = Offset(w * 0.32f, cy))
            drawCircle(ink, radius = w * 0.22f, center = Offset(w * 0.32f, cy), style = stroke)
            drawLine(ink, Offset(w * 0.54f, cy), Offset(w * 0.90f, cy), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(w * 0.72f, cy), Offset(w * 0.72f, h * 0.68f), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(w * 0.86f, cy), Offset(w * 0.86f, h * 0.66f), strokeW, StrokeCap.Round)
        }
        NeoBadgeCategory.COFFEE, NeoBadgeCategory.BRIEFCASE, NeoBadgeCategory.LUGGAGE -> {
            drawRoundRect(Sx.White, Offset(w * 0.16f, h * 0.34f), Size(w * 0.60f, h * 0.48f), CornerRadius(w * 0.10f))
            drawRoundRect(ink, Offset(w * 0.16f, h * 0.34f), Size(w * 0.60f, h * 0.48f), CornerRadius(w * 0.10f), style = stroke)
            drawArc(ink, -90f, 180f, false, Offset(w * 0.64f, h * 0.42f), Size(w * 0.24f, h * 0.26f), style = stroke)
            drawLine(accent, Offset(w * 0.32f, h * 0.14f), Offset(w * 0.32f, h * 0.24f), strokeW, StrokeCap.Round)
            drawLine(accent, Offset(w * 0.54f, h * 0.14f), Offset(w * 0.54f, h * 0.24f), strokeW, StrokeCap.Round)
        }
        NeoBadgeCategory.ENVELOPE -> {
            drawRoundRect(Sx.White, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.56f), CornerRadius(w * 0.08f))
            drawRoundRect(ink, Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.56f), CornerRadius(w * 0.08f), style = stroke)
            path.moveTo(w * 0.12f, h * 0.24f)
            path.lineTo(cx, h * 0.56f)
            path.lineTo(w * 0.88f, h * 0.24f)
            drawPath(path, ink, style = stroke)
        }
        NeoBadgeCategory.CAMERA -> {
            drawRoundRect(Sx.White, Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f))
            drawRoundRect(ink, Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.54f), CornerRadius(w * 0.10f), style = stroke)
            drawCircle(accent, radius = w * 0.16f, center = Offset(cx, h * 0.55f))
            drawCircle(ink, radius = w * 0.16f, center = Offset(cx, h * 0.55f), style = stroke)
        }
        else -> {
            // Crisp geometric speech/vector badge fallback (CHAT, MUSIC, WRENCH, SCISSORS, BICYCLE)
            drawRoundRect(Sx.White, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.54f), CornerRadius(w * 0.14f))
            drawRoundRect(ink, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.54f), CornerRadius(w * 0.14f), style = stroke)
            val r = w * 0.065f
            drawCircle(ink, radius = r, center = Offset(w * 0.34f, h * 0.45f))
            drawCircle(accent, radius = r, center = Offset(cx, h * 0.45f))
            drawCircle(ink, radius = r, center = Offset(w * 0.66f, h * 0.45f))
            // Subtle tail triangle
            path.moveTo(w * 0.28f, h * 0.72f)
            path.lineTo(w * 0.22f, h * 0.88f)
            path.lineTo(w * 0.44f, h * 0.72f)
            drawPath(path, ink, style = stroke)
        }
    }
}
