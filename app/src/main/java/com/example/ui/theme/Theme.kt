package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SpeakXColorScheme = lightColorScheme(
    primary = ClayTerracotta,
    onPrimary = StudioWhite,
    primaryContainer = ClaySoft,
    onPrimaryContainer = ClayDeep,
    secondary = EmeraldMastery,
    onSecondary = StudioWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = CharcoalInk,
    tertiary = WarmAmber,
    onTertiary = StudioWhite,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = CharcoalInk,
    background = AlabasterCanvas,
    onBackground = CharcoalInk,
    surface = StudioWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = MutedSlate,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = RoseSignal,
    onError = StudioWhite,
    errorContainer = RoseSoft,
    onErrorContainer = CharcoalInk
)

val SpeakXShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SpeakXTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SpeakXColorScheme,
        typography = Typography,
        shapes = SpeakXShapes,
        content = content
    )
}
