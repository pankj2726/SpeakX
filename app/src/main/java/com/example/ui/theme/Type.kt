package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * SpeakX Humanist Editorial Typography.
 *
 * Uses Instrument Serif (and Newsreader for italic/medium serif emphasis) for display headlines
 * and editorial brand marks, paired with Inter sans-serif for crisp UI controls, Noto Sans
 * Devanagari for Hindi, and JetBrains Mono for metrics.
 */
val InstrumentSerifFontFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.newsreader, FontWeight.Medium, FontStyle.Italic)
)

val FigtreeFontFamily = FontFamily(
    Font(R.font.figtree, FontWeight.Normal),
    Font(R.font.figtree, FontWeight.Medium),
    Font(R.font.figtree, FontWeight.SemiBold),
    Font(R.font.figtree, FontWeight.Bold),
    Font(R.font.figtree, FontWeight.ExtraBold),
    Font(R.font.figtree, FontWeight.Black)
)

val NewsreaderFontFamily = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.newsreader, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.newsreader, FontWeight.Medium, FontStyle.Italic),
    Font(R.font.newsreader, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.newsreader, FontWeight.Bold, FontStyle.Italic)
)

val FrauncesFontFamily = InstrumentSerifFontFamily

val NotoSansFontFamily = FigtreeFontFamily

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

private val DevanagariRegex = Regex("[\u0900-\u097F]")

fun containsDevanagari(text: String): Boolean = DevanagariRegex.containsMatchIn(text)

/**
 * Returns a Devanagari-safe variant of [base] when Hindi characters are present,
 * switching to [NotoSansDevanagariFontFamily] with generous 1.54x line height and zero negative tracking.
 */
fun TextStyle.forText(text: String, forceHindi: Boolean = false): TextStyle {
    val isDeva = forceHindi || containsDevanagari(text)
    if (!isDeva) return this
    val targetLineHeight = (fontSize.value * 1.54f).sp
    return copy(
        fontFamily = NotoSansDevanagariFontFamily,
        fontStyle = FontStyle.Normal,
        lineHeight = if (lineHeight.value > targetLineHeight.value) lineHeight else targetLineHeight,
        letterSpacing = 0.sp
    )
}

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 35.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 29.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)
