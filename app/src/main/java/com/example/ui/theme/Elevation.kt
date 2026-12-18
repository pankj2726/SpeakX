package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow

enum class ElevationLevel(
    val key: String,
    val blur: Dp,
    val dy: Dp,
    val alpha: Float,
    val needsBorder: Boolean
) {
    FLAT("flat", 0.dp, 0.dp, 0f, needsBorder = false),
    RAISED("raised", 6.dp, 1.dp, 0.05f, needsBorder = true),
    FLOATING("floating", 16.dp, 4.dp, 0.09f, needsBorder = true),
    OVERLAY("overlay", 32.dp, 12.dp, 0.14f, needsBorder = true)
}

@Composable
fun isDarkTheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Relative luminance, WCAG definition. Also used by the contrast audit.
 */
fun Color.luminance(): Float {
    fun channel(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

enum class SurfaceRole(
    val key: String,
    /** Light-scheme Warm Parchment fill. */
    val light: Color,
    /** Dark-scheme Night Studio fill. */
    val dark: Color,
    /** Default elevation for this role. */
    val elevation: ElevationLevel
) {
    CANVAS("canvas", ParchmentCanvas, NightCanvas, ElevationLevel.FLAT),
    CARD("card", ParchmentCard, NightCard, ElevationLevel.RAISED),
    INSET("inset", ParchmentInset, NightInset, ElevationLevel.FLAT),
    OVERLAY("overlay", ParchmentCard, NightCard, ElevationLevel.OVERLAY);

    fun fill(darkTheme: Boolean): Color = if (darkTheme) dark else light

    fun hairline(darkTheme: Boolean): Color =
        if (darkTheme) NightHairline else ParchmentHairline

    fun controlBorder(darkTheme: Boolean): Color =
        if (darkTheme) NightControl else ParchmentControl
}

object OrbTokens {
    val muted = ObsidianMuted
    val idle = ObsidianBorder
    val userSpeaking = GoldFill
    val userSpeakingAccent = Color(0xFFE9C46A)
    val assistantSpeaking = AuroraCyan
    val thinking = AuroraEmerald
}

object FeedbackTokens {
    val errorFillDark = Color(0xFF2A1917)
    val errorTextDark = Color(0xFFFAD4CF)
    val errorTextLight = ClayTextLight

    fun errorFill(darkTheme: Boolean): Color = if (darkTheme) errorFillDark else ClaySoftLight

    fun errorText(darkTheme: Boolean): Color = if (darkTheme) errorTextDark else errorTextLight
}
