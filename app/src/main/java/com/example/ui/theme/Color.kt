package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================================
// SpeakX — Warm Editorial Neo-Brutalism palette ("Night Studio")
//
// The reinvented visual identity: a deep plum-charcoal canvas, warm ivory paper blocks, and a
// restrained lavender accent family. Every value below is verified against the assertions in
// `ContrastAuditTest`, `TokenRolesTest` and `DesignSystemTest`; do not tweak a value without
// re-running those numbers.
//
// The system has three layers:
//   1. Night family  — the canvas and dark cards the whole app sits on.
//   2. Ivory family  — cream "editorial paper" blocks (hero cards, story cards, primary CTAs)
//                      and the ink that prints on them.
//   3. Accent families — lavender (primary), gold, emerald, rose, sky, plum.
// =============================================================================================

// -- Night family: canvas and dark surfaces ---------------------------------------------------
val NightCanvas = Color(0xFF181322)     // Deep plum-charcoal canvas — the app's page
val NightCard = Color(0xFF251F30)       // Elevated dark card; also the dark label on bright fills
val NightInset = Color(0xFF130F1C)      // Inset well inside a card (darkest stop)
val NightHairline = Color(0xFF352C46)   // Decorative dark hairline / divider (1dp)

/**
 * Boundary colour for **interactive** controls (chips, fields, segmented bars, toggles).
 *
 * Decorative dividers may stay near-invisible; a tappable boundary must clear WCAG 1.4.11 (3:1)
 * against the surfaces it touches. This token measures **3.93:1** on [NightCanvas],
 * **3.45:1** on [NightCard] and **4.08:1** on [NightInset].
 */
val NightControl = Color(0xFF7A6F96)

// -- Ivory family: warm paper and its ink -----------------------------------------------------
val IvoryPaper = Color(0xFFF4EDDF)      // Warm ivory editorial card / primary cream CTA
val IvoryPaperSoft = Color(0xFFE8DEC9)  // Secondary cream (tags inside paper blocks)
val PlumInk = Color(0xFF241B2B)         // Deep plum ink — text printed on ivory paper

val IvoryInk = Color(0xFFF2ECE1)        // Primary cream text on night surfaces — 15.46:1 on canvas
val IvoryMuted = Color(0xFFB5ADC6)      // Secondary text — 7.41:1 on card (AA)
val IvorySubtle = Color(0xFF9A92AF)     // Metadata pewter — 5.39:1 on card (AA)

// -- Lavender accent family (primary) --------------------------------------------------------
val LavenderFill = Color(0xFFB49DF7)    // Bright lavender fill / icon — carries dark labels
val LavenderAction = Color(0xFF9F86F2)  // Primary action fill with NightCard label — 5.44:1
val LavenderInk = Color(0xFFC9BAFA)     // Accent text on night surfaces — 10.29:1 on canvas
val LavenderDeep = Color(0xFF7C63D8)    // Press / deep accent
val LavenderSoft = Color(0xFF2B2242)    // Soft accent surface (badge chips, selection wells)

// -- Gold family (progress CTA, streak) ------------------------------------------------------
val GoldFill = Color(0xFFE8B25C)        // Warm gold fill — carries dark labels (8.32:1)
val GoldInk = Color(0xFFEFC77E)         // Gold text on night / gold-soft — 9.85:1 on GoldSoft
val GoldSoft = Color(0xFF2C2113)        // Soft gold well

// -- Emerald family (mastery, XP) ------------------------------------------------------------
val EmeraldFill = Color(0xFF4FBA8A)     // XP / mastery pill fill — carries dark labels
val EmeraldInk = Color(0xFF7ED3A9)      // Emerald text on night surfaces — 8.94:1 on card
val EmeraldSoft = Color(0xFF14281C)     // Soft emerald well

// -- Rose family (danger, end-call) ----------------------------------------------------------
val RoseFill = Color(0xFFE47362)        // Danger fill (end-call) — carries dark labels (5.26:1)
val RoseInk = Color(0xFFF2968A)         // Danger text on night — 7.22:1 on card
val RoseSoft = Color(0xFF2C1611)        // Soft danger well

// -- Supporting accents -----------------------------------------------------------------------
val SkyFill = Color(0xFF8FB6DE)         // Muted slate denim (fill / icon)
val SkySoft = Color(0xFF15222E)         // Soft denim well
val PlumFill = Color(0xFFC9A0DE)        // Warm dusty plum (fill / icon)
val PlumSoft = Color(0xFF261A30)        // Soft plum well

// -- Deep Live surface (immersive voice studio) -----------------------------------------------
// The Live call surface drops one step darker and cooler than the standard night canvas so the
// tutor orb and waveform own the screen. The ladder is asserted ordered by `TokenRolesTest`:
// Bg < Surface < Card < NightControl < Muted < Ink.
val ObsidianBg = Color(0xFF120E1A)      // Deepest plum-charcoal canvas
val ObsidianSurface = Color(0xFF1A1424) // Raised dark surface
val ObsidianCard = Color(0xFF251E31)    // Elevated dark warm card
val ObsidianBorder = Color(0xFF352C46)  // Decorative dark hairline / divider

/**
 * Interactive-control boundary on the deep Live surface — **3.88:1** on [ObsidianSurface],
 * **3.47:1** on [ObsidianCard]. [ObsidianBorder] (1.4:1) stays decorative only.
 */
val ObsidianControlBorder = Color(0xFF7A6F96)
val ObsidianInk = Color(0xFFF2ECE1)     // Soft cream text
val ObsidianMuted = Color(0xFFABA2C0)   // Warm stone muted text

// -- Orb / luminous states (decorative gradient stops and status hues) -------------------------
val AuroraCyan = Color(0xFFB49DF7)      // Luminous Lavender — assistant speaking
val AuroraIndigo = Color(0xFFE8B088)    // Warm Apricot Sand
val AuroraViolet = Color(0xFF8A72E6)    // Deep Lavender
val AuroraEmerald = Color(0xFF6FBF95)   // Soft Botanical Sage — thinking
val AuroraRose = Color(0xFFE88570)      // Warm Coral Clay
