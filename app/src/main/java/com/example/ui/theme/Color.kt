package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Anthropic-Inspired Warm Parchment & Clay Design System
val AlabasterCanvas = Color(0xFFFAF9F5)     // Warm Pampas Parchment canvas
val StudioWhite = Color(0xFFFFFFFF)         // Crisp archival paper card
val SoftStoneSurface = Color(0xFFF3F1EA)    // Warm oatmeal well / pill surface
val HairlineBorder = Color(0xFFE5E2D9)      // Architectural sand 1dp hairline (decorative dividers only)

/**
 * Boundary colour for **interactive** controls (chips, outlined fields, toggle pills).
 *
 * [HairlineBorder] measures **1.30:1** against `StudioWhite`, far under the 3:1 that WCAG
 * 1.4.11 requires for non-text UI boundaries that communicate state or hit area. Decorative
 * section dividers may stay hairline-light; anything tappable must use this token
 * (**3.36:1** on white, **3.19:1** on canvas).
 */
val ControlBorder = Color(0xFF8F8C84)

val CharcoalInk = Color(0xFF191917)         // Deep warm matte charcoal ink
val MutedSlate = Color(0xFF66645E)          // Warm stone secondary text — 5.62:1 on canvas (AA)

/**
 * Muted pewter metadata.
 *
 * Was `0xFF96938A`, which measured **2.92:1** on [AlabasterCanvas] and **3.07:1** on
 * [StudioWhite] — below the 4.5:1 WCAG 1.4.3 minimum for normal-size text. Darkened to
 * `0xFF6F6C62` (**4.99:1** on canvas, **5.29:1** on white) while staying visually subordinate
 * to [MutedSlate]. See `ContrastAuditTest` for the enforced thresholds.
 */
val SubtleInk = Color(0xFF6F6C62)           // Accessible pewter metadata — 4.99:1

// Signature Terracotta / Burnt Sienna Clay Accent (Primary)
val ClayTerracotta = Color(0xFFD97757)
val ClayDeep = Color(0xFFB85636)
val ClaySoft = Color(0xFFFAF0EB)

/**
 * Accessible clay **text** tone for light surfaces.
 *
 * [ClayTerracotta] is a beautiful *fill* hue but fails as text: **3.12:1** on white and
 * **2.96:1** on the parchment canvas. This deeper tone measures **5.67:1** on white,
 * **5.38:1** on canvas and **5.06:1** on [ClaySoft], so it clears AA everywhere it is used
 * for small labels, links and icons-with-text.
 */
val ClayInk = Color(0xFFA94A2C)

/**
 * Accessible clay **fill** tone for buttons that carry white labels.
 *
 * White on [ClayTerracotta] is only **3.12:1**. On [ClayDeep] it is **4.75:1**, which clears
 * the 4.5:1 bar for normal text on a primary CTA without losing the warm signature colour.
 */
val ClayAction = Color(0xFFB85636)

// Semantic Aliases (unified across all SpeakX screens)
// `RoyalIndigo` is the *text/accent* token and is now contrast-safe on light surfaces;
// `RoyalIndigoFill` is the button-fill token. Keeping the two distinct stops one
// token from silently regressing an entire screen's legibility.
val RoyalIndigo = ClayInk
val RoyalIndigoFill = ClayAction
val IndigoDeep = Color(0xFF9E4429)
val IndigoSoft = ClaySoft

// Botanical & Earth Supporting Accents
val WarmAmber = Color(0xFFB56E18)           // Warm ochre (fill / icon only)
val WarmAmberInk = Color(0xFF8A5410)        // Warm ochre text — 5.67:1 on AmberSoft (AA)
val AmberSoft = Color(0xFFFBF3E2)

val EmeraldMastery = Color(0xFF2D6A4F)      // Botanical forest sage
val EmeraldSoft = Color(0xFFECF4EE)

val RoseSignal = Color(0xFFB9382C)          // Muted brick crimson
val RoseSoft = Color(0xFFFBEDEB)

val SkyAccent = Color(0xFF3E5C76)           // Muted slate denim
val SkySoft = Color(0xFFEDF2F7)

val EditorialPlum = Color(0xFF6F4E7C)       // Warm dusty plum
val PlumSoft = Color(0xFFF4EFF6)

// Anthropic Warm Charcoal Dark Mode (Dedicated Live Voice Studio)
val ObsidianBg = Color(0xFF141413)          // Warm matte charcoal canvas
val ObsidianSurface = Color(0xFF1E1D1B)     // Warm dark surface
val ObsidianCard = Color(0xFF282724)        // Elevated dark warm card
val ObsidianBorder = Color(0xFF383631)      // Decorative dark hairline / divider

/**
 * Boundary colour for **interactive** controls on the dark live-call surface.
 *
 * [ObsidianBorder] measures **1.40:1** against [ObsidianSurface], so a control outlined with it
 * is effectively unbounded for low-vision users (WCAG 1.4.11 requires 3:1). Decorative dividers
 * keep the hairline; tappable pills use this token (**3.82:1** on surface, **3.39:1** on card).
 */
val ObsidianControlBorder = Color(0xFF7C786D)
val ObsidianInk = Color(0xFFF5F4EE)         // Soft cream text
val ObsidianMuted = Color(0xFFA39F95)       // Warm stone muted text

// Warm Organic Luminous Orb Hues (Terracotta / Apricot / Sage / Cream)
val AuroraCyan = Color(0xFFD97757)          // Luminous Terracotta
val AuroraIndigo = Color(0xFFE8B088)        // Warm Apricot Sand
val AuroraViolet = Color(0xFFC15F3C)        // Deep Clay Ember
val AuroraEmerald = Color(0xFF74A57F)       // Soft Botanical Sage
val AuroraRose = Color(0xFFE07A5F)          // Warm Coral Clay
