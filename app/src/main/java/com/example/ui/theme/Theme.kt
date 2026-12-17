package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalAccessibilityManager

/**
 * Standard "Night Studio" scheme — the app's default surface.
 *
 * A deep plum-charcoal canvas with warm ivory ink and restrained lavender accents. Every
 * `on*` / `*` pairing is AA-verified in `ContrastAuditTest` (values mirror this file).
 *
 * `primary` / `onPrimary` is the action pair: a midtone lavender fill carrying the dark
 * `NightCard` label (5.44:1). `outline` is the token Material3 uses for interactive/focused
 * boundaries, so it uses the 3:1 control token; decorative dividers keep `NightHairline`.
 */
private val SpeakXNightColorScheme = darkColorScheme(
    primary = LavenderAction,
    onPrimary = NightCard,
    primaryContainer = LavenderSoft,
    onPrimaryContainer = LavenderInk,
    secondary = EmeraldFill,
    onSecondary = NightCard,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = IvoryInk,
    tertiary = GoldFill,
    onTertiary = NightCard,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = GoldInk,
    background = NightCanvas,
    onBackground = IvoryInk,
    surface = NightCard,
    onSurface = IvoryInk,
    surfaceVariant = NightInset,
    onSurfaceVariant = IvoryMuted,
    outline = NightControl,
    outlineVariant = NightHairline,
    error = RoseFill,
    onError = NightCard,
    errorContainer = RoseSoft,
    onErrorContainer = IvoryInk
)

/**
 * Deep "Live Studio" scheme for the immersive voice-call surface.
 *
 * The Live tab drops one step darker and cooler so the tutor orb and waveform own the screen.
 * The shell swaps to it via [SpeakXTheme]'s `immersive` flag (`isDarkVoiceTab` in `MainActivity`),
 * which also makes `MaterialTheme.colorScheme` truthful for the hand-placed tokens on that tab.
 */
private val SpeakXLiveColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = ObsidianInk,
    secondary = AuroraEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = ObsidianInk,
    tertiary = GoldInk,
    onTertiary = NightCard,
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
    error = RoseFill,
    onError = ObsidianBg,
    errorContainer = RoseSoft,
    onErrorContainer = ObsidianInk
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
 * The SpeakX theme. The whole app lives on the night canvas; [immersive] deepens the scheme for
 * the live-call surface (where the shell hand-swaps tokens today). [reducedMotion] is the learner's
 * in-app reduced-motion preference (Profile → Appearance & Accessibility); it is ORed with the
 * OS setting via [LocalReducedMotionOverride].
 */
@Composable
fun SpeakXTheme(
    immersive: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalReducedMotionOverride provides reducedMotion) {
        MaterialTheme(
            colorScheme = if (immersive) SpeakXLiveColorScheme else SpeakXNightColorScheme,
            typography = Typography,
            shapes = SpeakXShapes,
            content = content
        )
    }
}
