package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// =============================================================================================
// SpeakX — "Warm Humanist Editorial" palette (Master UI/UX Design Plan v2.0)
//
// Two hand-designed schemes over one set of role tokens (plan §3.1: "Design both themes
// deliberately; do not mechanically invert one to create the other"):
//
//   · LIGHT  — warm parchment page (board #F8F4E9), ivory panels, ink #1F1E1B. The default.
//   · DARK   — the atmospheric "Night Studio" plum-charcoal carried over from the shipped
//              design (never pure black), mapped onto the plan's Midnight/Plum roles.
//
// Roles are theme-aware `@Composable` getters below, so screens read `Page`, `Panel`, `Ink`…
// and get the right value per theme. The two schemes live in [SpeakXColors]; nothing outside
// this file may declare a raw `Color(0x…)`.
//
// Accent families (hue-stable across themes, values tuned per scheme):
//   Lavender = brand/primary · Butter = XP, streaks, highlights · Sage = semantic progress
//   Clay = warm brand accent (audited, Are.na block 35167995) · Rose = danger · Mist = neutral
//
// Every pairing is verified in `ContrastAuditTest` (values mirror this file). Do not tweak a
// value without re-running those numbers.
// =============================================================================================

/** Role-token palette for one theme. Construct only [LightSpeakXColors] / [DarkSpeakXColors]. */
class SpeakXColors(
    // Surfaces & structure
    val page: Color,
    val panel: Color,
    val inset: Color,
    val hairline: Color,
    val control: Color,
    // Paper blocks (cream editorial surfaces, both themes)
    val paper: Color,
    val paperSoft: Color,
    val paperInk: Color,
    // Text
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    /** The dark label printed on bright accent fills (buttons, chips, badges). */
    val inkOnFill: Color,
    // Lavender (brand)
    val lavenderFill: Color,
    val lavenderAction: Color,
    val lavenderInk: Color,
    val lavenderDeep: Color,
    val lavenderSoft: Color,
    // Butter (XP, streaks, highlights)
    val butterFill: Color,
    val butterInk: Color,
    val butterSoft: Color,
    // Sage (semantic progress / mastery)
    val sageFill: Color,
    val sageInk: Color,
    val sageSoft: Color,
    // Clay (warm brand accent — audited from Are.na block 35167995)
    val clayFill: Color,
    val clayInk: Color,
    val claySoft: Color,
    // Rose (danger)
    val roseFill: Color,
    val roseInk: Color,
    val roseSoft: Color,
    // Mist (secondary neutral)
    val mistFill: Color,
    val mistInk: Color,
    val mistSoft: Color,
    // Error feedback pair (DesignSystemTest pins the dark values)
    val errorFill: Color,
    val errorText: Color,
    val isDark: Boolean
)

/**
 * LIGHT scheme — warm parchment (board strip: Parchment #F8F4E9, Ink #1F1E1B,
 * Lavender #C9B8FF, Ochre #E8B86E, Sage #BFD4B0; plan §3.1 adds Ivory #FFF4D5,
 * Clay #E9A88F, Mist #D9D2E4, Muted ink #77717F).
 */
val LightSpeakXColors = SpeakXColors(
    page = Color(0xFFF8F4E9),          // Parchment — the app's page (board)
    panel = Color(0xFFFFFDF6),         // Warm ivory card on parchment
    inset = Color(0xFFF0E8D6),         // Recessed well inside a panel
    hairline = Color(0xFFE4DCC9),      // Decorative divider (1dp)
    control = Color(0xFF92856B),       // Interactive boundary — 3:1 on panel & page
    paper = Color(0xFFFFF4D5),         // Ivory editorial block (plan §3.1)
    paperSoft = Color(0xFFF6EBCF),     // Secondary ivory (tags inside paper blocks)
    paperInk = Color(0xFF1F1E1B),      // Ink printed on paper (board Ink)
    ink = Color(0xFF1F1E1B),           // Primary text — 15.17:1 on page
    inkMuted = Color(0xFF6B6572),      // Secondary text — 5.12:1 on page
    inkSubtle = Color(0xFF726C7A),     // Metadata — 4.5:1+ on panel
    inkOnFill = Color(0xFF1F1E1B),     // Dark label on bright fills
    lavenderFill = Color(0xFFC9B8FF),  // Brand fill (board) — ink label 9.35:1
    lavenderAction = Color(0xFFB39CF7),// Primary action fill — ink label 7.16:1
    lavenderInk = Color(0xFF6B4FD1),   // Brand text on light — 5.21:1 on page
    lavenderDeep = Color(0xFF5B3FC4),  // Press / deep accent
    lavenderSoft = Color(0xFFEFEAFF),  // Selected chip well — lavenderInk 4.88:1
    butterFill = Color(0xFFE8B86E),    // XP / highlight fill (board Ochre) — 9.14:1
    butterInk = Color(0xFF8A5A12),     // Highlight text on light — 5.38:1 on page
    butterSoft = Color(0xFFF8EDD2),    // Highlight well — butterInk 5.08:1
    sageFill = Color(0xFFA9C5B0),      // Semantic progress fill (plan §3.1) — 8.97:1
    sageInk = Color(0xFF3F6B4E),       // Progress text on light — 5.58:1 on page
    sageSoft = Color(0xFFE8F0E4),      // Progress well — sageInk 5.26:1
    clayFill = Color(0xFFE9A88F),      // Warm accent fill (plan §3.1) — 8.30:1
    clayInk = Color(0xFF9C4F2B),       // Warm accent text on light — 4.97:1 on page
    claySoft = Color(0xFFF8E5DC),      // Warm well — clayInk 4.8:1
    roseFill = Color(0xFFE47362),      // Danger fill — ink label 5.50:1
    roseInk = Color(0xFFB23B2E),       // Danger text on light — 5.37:1 on page
    roseSoft = Color(0xFFFAE4DF),      // Danger well — roseInk 4.84:1
    mistFill = Color(0xFFD9D2E4),      // Neutral chip fill (plan §3.1) — 11.34:1
    mistInk = Color(0xFF5A5466),       // Neutral text on light — 6.60:1 on page
    mistSoft = Color(0xFFECE8F2),      // Neutral well — mistInk 5.5:1
    errorFill = Color(0xFFFAE4DF),
    errorText = Color(0xFFB23B2E),
    isDark = false
)

/**
 * DARK scheme — the shipped "Night Studio" plum-charcoal (plan §3.1 "atmospheric rather than
 * pure black"; maps to the plan's Midnight/Plum roles). Values unchanged from the merged
 * design, where every pairing is already measured in `ContrastAuditTest`.
 */
val DarkSpeakXColors = SpeakXColors(
    page = Color(0xFF181322),          // Deep plum-charcoal canvas (≈ plan Midnight/Plum)
    panel = Color(0xFF251F30),         // Elevated dark card; also the dark label on fills
    inset = Color(0xFF130F1C),         // Inset well inside a card (darkest stop)
    hairline = Color(0xFF352C46),      // Decorative dark hairline / divider (1dp)
    control = Color(0xFF7A6F96),       // Interactive boundary — 3.93:1 on page
    paper = Color(0xFFF4EDDF),         // Warm ivory editorial block
    paperSoft = Color(0xFFE8DEC9),
    paperInk = Color(0xFF241B2B),      // Deep plum ink printed on paper
    ink = Color(0xFFF2ECE1),           // Primary cream text — 15.46:1 on page
    inkMuted = Color(0xFFB5ADC6),      // Secondary text — 7.41:1 on panel
    inkSubtle = Color(0xFF9A92AF),     // Metadata pewter — 5.39:1 on panel
    inkOnFill = Color(0xFF251F30),     // Dark label on bright fills (= panel)
    lavenderFill = Color(0xFFB49DF7),  // Bright lavender fill — inkOnFill 6.91:1
    lavenderAction = Color(0xFF9F86F2),// Primary action fill — inkOnFill 5.44:1
    lavenderInk = Color(0xFFC9BAFA),   // Accent text on night — 10.29:1 on page
    lavenderDeep = Color(0xFF7C63D8),  // Press / deep accent
    lavenderSoft = Color(0xFF2B2242),  // Soft accent well — lavenderInk 8.43:1
    butterFill = Color(0xFFE8B25C),    // Warm gold fill — inkOnFill 8.32:1
    butterInk = Color(0xFFEFC77E),     // Highlight text on night — 9.85:1 on butterSoft
    butterSoft = Color(0xFF2C2113),
    sageFill = Color(0xFF4FBA8A),      // XP / mastery fill — inkOnFill 6.62:1
    sageInk = Color(0xFF7ED3A9),       // Progress text on night — 8.94:1 on panel
    sageSoft = Color(0xFF14281C),
    clayFill = Color(0xFFD4826A),      // Warm accent (audited) — inkOnFill 5.47:1
    clayInk = Color(0xFFE9A98D),       // Warm text on night — 7.99:1 on panel
    claySoft = Color(0xFF2E1D17),      // Warm well — clayInk 7.56:1
    roseFill = Color(0xFFE47362),      // Danger fill — inkOnFill 5.26:1
    roseInk = Color(0xFFF2968A),       // Danger text on night — 7.22:1 on panel
    roseSoft = Color(0xFF2C1611),
    mistFill = Color(0xFFD9D2E4),      // Neutral chip fill (plan §3.1) — inkOnFill 11.34:1
    mistInk = Color(0xFFB5ADC6),       // Neutral text on night — 7.4:1 on panel
    mistSoft = Color(0xFF2A2438),
    errorFill = Color(0xFF2A1917),
    errorText = Color(0xFFFAD4CF),
    isDark = true
)

/**
 * Active-scheme holder.
 *
 * A snapshot-state bridge so the top-level role tokens below are **plain getters**: they can be
 * read from composable code, from `DrawScope` lambdas, and from host-side tests alike.
 * [SpeakXTheme] installs the resolved scheme before drawing its content; every read is
 * snapshot-tracked, so theme changes repaint draw phases too.
 */
object ThemePalette {
    var colors: SpeakXColors by mutableStateOf(DarkSpeakXColors)
        internal set
}

// -- Orb / luminous states (decorative gradient stops and status hues — shared both themes) ---
val AuroraCyan = Color(0xFFB49DF7)      // Luminous Lavender — assistant speaking
val AuroraIndigo = Color(0xFFE8B088)    // Warm Apricot Sand
val AuroraViolet = Color(0xFF8A72E6)    // Deep Lavender
val AuroraEmerald = Color(0xFF6FBF95)   // Soft Botanical Sage — thinking
val AuroraRose = Color(0xFFE88570)      // Warm Coral Clay

// =============================================================================================
// Theme-aware role getters. Screens reference these names; the values follow the active scheme.
// (Semantics: `page` = the app's page, `panel` = elevated card, `inkOnFill` = dark label on
// bright accent fills, `paper` = cream editorial block.)
// =============================================================================================

val Page: Color get() = ThemePalette.colors.page
val Panel: Color get() = ThemePalette.colors.panel
val Inset: Color get() = ThemePalette.colors.inset
val Hairline: Color get() = ThemePalette.colors.hairline
val Control: Color get() = ThemePalette.colors.control

val Paper: Color get() = ThemePalette.colors.paper
val PaperSoft: Color get() = ThemePalette.colors.paperSoft
val PaperInk: Color get() = ThemePalette.colors.paperInk

val Ink: Color get() = ThemePalette.colors.ink
val InkMuted: Color get() = ThemePalette.colors.inkMuted
val InkSubtle: Color get() = ThemePalette.colors.inkSubtle
val InkOnFill: Color get() = ThemePalette.colors.inkOnFill

val LavenderFill: Color get() = ThemePalette.colors.lavenderFill
val LavenderAction: Color get() = ThemePalette.colors.lavenderAction
val LavenderInk: Color get() = ThemePalette.colors.lavenderInk
val LavenderDeep: Color get() = ThemePalette.colors.lavenderDeep
val LavenderSoft: Color get() = ThemePalette.colors.lavenderSoft

val ButterFill: Color get() = ThemePalette.colors.butterFill
val ButterInk: Color get() = ThemePalette.colors.butterInk
val ButterSoft: Color get() = ThemePalette.colors.butterSoft

val SageFill: Color get() = ThemePalette.colors.sageFill
val SageInk: Color get() = ThemePalette.colors.sageInk
val SageSoft: Color get() = ThemePalette.colors.sageSoft

val ClayFill: Color get() = ThemePalette.colors.clayFill
val ClayInk: Color get() = ThemePalette.colors.clayInk
val ClaySoft: Color get() = ThemePalette.colors.claySoft

val RoseFill: Color get() = ThemePalette.colors.roseFill
val RoseInk: Color get() = ThemePalette.colors.roseInk
val RoseSoft: Color get() = ThemePalette.colors.roseSoft

val MistFill: Color get() = ThemePalette.colors.mistFill
val MistInk: Color get() = ThemePalette.colors.mistInk
val MistSoft: Color get() = ThemePalette.colors.mistSoft

val ErrorFill: Color get() = ThemePalette.colors.errorFill
val ErrorText: Color get() = ThemePalette.colors.errorText
