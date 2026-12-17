package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// =============================================================================================
// Typography — Master Plan v2.0 §3.2
//
//   Display serif: Instrument Serif (OFL, google/fonts) — editorial headlines, regular + italic.
//   Interface sans: Inter — UI, body, buttons, metadata.
//
// Rules (plan §3.2): prefer regular weights, italic serif selectively, no tiny uppercase
// captions. Scale floors: hero 32–40sp · screen heading 27–34sp · section 20–24sp · body 15–17sp
// · buttons 15–16sp · essential metadata 13–14sp.
// =============================================================================================

val InstrumentSerifFontFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

// Legacy symbol names kept so screen call sites read cleanly; both resolve to the plan fonts.
val FrauncesFontFamily = InstrumentSerifFontFamily
val NewsreaderFontFamily = InstrumentSerifFontFamily
val JetBrainsMonoFontFamily = InterFontFamily

val Typography = Typography(
    // Hero heading (plan: 32–40sp)
    displayLarge = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    // Screen heading (plan: 27–34sp)
    headlineLarge = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 31.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.3).sp
    ),
    // Section heading (plan: 20–24sp)
    headlineMedium = TextStyle(
        fontFamily = InstrumentSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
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
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    // Body (plan: 15–17sp)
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
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    // Buttons (plan: 15–16sp)
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    // Essential metadata (plan: 13–14sp; the floor — no tiny uppercase captions)
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)
