package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.unit.dp

/**
 * Light "parchment" scheme.
 *
 * `primary` / `onPrimary` were `ClayTerracotta` / `StudioWhite` — 3.12:1, below the 4.5:1 that
 * any component using them for a filled button must meet. They now point at the AA-verified
 * action tone (4.75:1). `outline` pointed at `HairlineBorder` (1.30:1 on white); Material uses
 * `outline` for focused/interactive boundaries, so it now uses the 3.36:1 control token.
 * Decorative dividers keep using `HairlineBorder` directly.
 */
private val SpeakXLightColorScheme = lightColorScheme(
    primary = ClayAction,
    onPrimary = StudioWhite,
    primaryContainer = ClaySoft,
    onPrimaryContainer = ClayInk,
    secondary = EmeraldMastery,
    onSecondary = StudioWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = CharcoalInk,
    tertiary = WarmAmber,
    onTertiary = StudioWhite,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = WarmAmberInk,
    background = AlabasterCanvas,
    onBackground = CharcoalInk,
    surface = StudioWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = MutedSlate,
    // `outline` is the token Material3 uses for interactive/focused boundaries, so it must
    // clear WCAG 1.4.11 (3:1). `HairlineBorder` (1.30:1) stays for decorative dividers only.
    outline = ControlBorder,
    outlineVariant = HairlineBorder,
    error = RoseSignal,
    onError = StudioWhite,
    errorContainer = RoseSoft,
    onErrorContainer = CharcoalInk
)

/**
 * Dark "obsidian" scheme for the immersive Live-call surface.
 *
 * The app currently swaps dark tokens by hand per-tab (`isDarkVoiceTab` in `MainActivity`),
 * which means `MaterialTheme.colorScheme` lies about the theme while the Live tab is open. This
 * scheme is the source of truth for screens that adopt it; it is additive and does not change
 * any existing screen, so the hand-swapped path keeps working until each screen migrates.
 */
private val SpeakXDarkColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = ObsidianInk,
    secondary = AuroraEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = ObsidianInk,
    tertiary = WarmAmberInk,
    onTertiary = StudioWhite,
    tertiaryContainer = ObsidianCard,
    onTertiaryContainer = ObsidianInk,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianControlBorder,
    outlineVariant = ObsidianBorder,
    error = Color(0xFFE07A5F),
    onError = ObsidianBg,
    errorContainer = Color(0xFF2A1917),
    onErrorContainer = Color(0xFFFAD4CF)
)

val SpeakXShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** True when the user has asked the OS for reduced motion + translucency is off. */
@Composable
fun prefersReducedMotion(): Boolean =
    LocalAccessibilityManager.current?.isReduceMotionEnabled == true

@Composable
fun SpeakXTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) SpeakXDarkColorScheme else SpeakXLightColorScheme,
        typography = Typography,
        shapes = SpeakXShapes,
        content = content
    )
}
