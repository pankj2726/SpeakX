package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalAccessibilityManager

/**
 * Material3 bridge for the LIGHT scheme (Master Plan v2.0 §3.1).
 *
 * `primary`/`onPrimary` is the action pair: lavender fill carrying the dark label.
 * `outline` is the token M3 uses for interactive boundaries (the 3:1 control token);
 * decorative dividers keep [Hairline].
 */
private val SpeakXLightColorScheme = lightColorScheme(
    primary = LightSpeakXColors.lavenderAction,
    onPrimary = LightSpeakXColors.inkOnFill,
    primaryContainer = LightSpeakXColors.lavenderSoft,
    onPrimaryContainer = LightSpeakXColors.lavenderInk,
    secondary = LightSpeakXColors.sageFill,
    onSecondary = LightSpeakXColors.inkOnFill,
    secondaryContainer = LightSpeakXColors.sageSoft,
    onSecondaryContainer = LightSpeakXColors.sageInk,
    tertiary = LightSpeakXColors.butterFill,
    onTertiary = LightSpeakXColors.inkOnFill,
    tertiaryContainer = LightSpeakXColors.butterSoft,
    onTertiaryContainer = LightSpeakXColors.butterInk,
    background = LightSpeakXColors.page,
    onBackground = LightSpeakXColors.ink,
    surface = LightSpeakXColors.panel,
    onSurface = LightSpeakXColors.ink,
    surfaceVariant = LightSpeakXColors.inset,
    onSurfaceVariant = LightSpeakXColors.inkMuted,
    outline = LightSpeakXColors.control,
    outlineVariant = LightSpeakXColors.hairline,
    error = LightSpeakXColors.roseFill,
    onError = LightSpeakXColors.inkOnFill,
    errorContainer = LightSpeakXColors.roseSoft,
    onErrorContainer = LightSpeakXColors.roseInk
)

/**
 * Material3 bridge for the DARK scheme — the atmospheric plum-charcoal "Night Studio"
 * surface (plan §3.1: dark "should be atmospheric rather than pure black").
 */
private val SpeakXDarkColorScheme = darkColorScheme(
    primary = DarkSpeakXColors.lavenderAction,
    onPrimary = DarkSpeakXColors.inkOnFill,
    primaryContainer = DarkSpeakXColors.lavenderSoft,
    onPrimaryContainer = DarkSpeakXColors.lavenderInk,
    secondary = DarkSpeakXColors.sageFill,
    onSecondary = DarkSpeakXColors.inkOnFill,
    secondaryContainer = DarkSpeakXColors.sageSoft,
    onSecondaryContainer = DarkSpeakXColors.ink,
    tertiary = DarkSpeakXColors.butterFill,
    onTertiary = DarkSpeakXColors.inkOnFill,
    tertiaryContainer = DarkSpeakXColors.butterSoft,
    onTertiaryContainer = DarkSpeakXColors.butterInk,
    background = DarkSpeakXColors.page,
    onBackground = DarkSpeakXColors.ink,
    surface = DarkSpeakXColors.panel,
    onSurface = DarkSpeakXColors.ink,
    surfaceVariant = DarkSpeakXColors.inset,
    onSurfaceVariant = DarkSpeakXColors.inkMuted,
    outline = DarkSpeakXColors.control,
    outlineVariant = DarkSpeakXColors.hairline,
    error = DarkSpeakXColors.roseFill,
    onError = DarkSpeakXColors.inkOnFill,
    errorContainer = DarkSpeakXColors.roseSoft,
    onErrorContainer = DarkSpeakXColors.ink
)

/**
 * The single shape scale.
 *
 * Delegates to [SpeakXShapeScale] in `Shapes.kt`, which documents the rule.
 */
val SpeakXShapes: Shapes = SpeakXShapeScale

/**
 * In-app reduced-motion override, set from Profile → Appearance & Accessibility.
 *
 * `false` defers to the OS setting; `true` forces reduced motion regardless of the OS.
 * [prefersReducedMotion] consults this first so an explicit user choice always wins.
 */
val LocalReducedMotionOverride = compositionLocalOf { false }

/**
 * True when motion should be reduced: the user forced it in-app, or the OS asked for it.
 *
 * Every animated reveal, ambient loop and transition in the app funnels through this.
 */
@Composable
fun prefersReducedMotion(): Boolean =
    LocalReducedMotionOverride.current ||
        (LocalAccessibilityManager.current?.isReduceMotionEnabled == true)

/**
 * The SpeakX theme — Master Plan v2.0: two hand-designed schemes over one role-token set.
 *
 * [themeMode] is the learner's persisted appearance preference (Profile → Appearance &
 * Accessibility): `"system"` follows the OS, `"light"` / `"dark"` force a scheme. [reducedMotion]
 * is the in-app reduced-motion preference; it is ORed with the OS setting via
 * [LocalReducedMotionOverride].
 */
@Composable
fun SpeakXTheme(
    themeMode: String = "system",
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkSpeakXColors else LightSpeakXColors
    ThemePalette.colors = colors
    CompositionLocalProvider(LocalReducedMotionOverride provides reducedMotion) {
        MaterialTheme(
            colorScheme = if (dark) SpeakXDarkColorScheme else SpeakXLightColorScheme,
            typography = Typography,
            shapes = SpeakXShapes,
            content = content
        )
    }
}
