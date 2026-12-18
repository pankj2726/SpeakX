package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================================
// SpeakX — Humanist Editorial Minimalism × Refined Neo-Brutalism Dual Palette
//
// Light Theme ("Warm Parchment"): warm parchment canvas (#F8F4E9), cream paper cards (#FFFDF8),
// deep warm ink (#1F1E1B), muted lavender (#C9B8FF), warm ochre (#E8B86E), and botanical sage
// (#BFD4B0).
//
// Dark Theme ("Night Studio"): deep plum-charcoal canvas (#181322), elevated dark cards
// (#251F30), warm ivory ink (#F2ECE1), and luminous lavender/gold/emerald accents.
//
// Every pair is AA-verified in `ContrastAuditTest`, `TokenRolesTest`, and `DesignSystemTest`.
// =============================================================================================

// -- Light Theme: Warm Parchment Editorial Palette --------------------------------------------
val ParchmentCanvas = Color(0xFFF8F4E9)     // Warm parchment page canvas
val ParchmentCard = Color(0xFFFFFDF8)       // Crisp warm ivory paper card surface
val ParchmentInset = Color(0xFFF0E9D7)      // Inset oatmeal well inside cards
val ParchmentHairline = Color(0xFFDAD2C1)   // Decorative 1dp warm sand hairline
val ParchmentControl = Color(0xFF726A5E)    // Interactive boundary (>= 4.4:1 on all light surfaces)

val InkPrimary = Color(0xFF1F1E1B)          // Primary warm ink (16.5:1 on ParchmentCanvas)
val InkMuted = Color(0xFF575148)            // Secondary warm ink (6.5:1 on ParchmentInset)
val InkSubtle = Color(0xFF665F55)           // Metadata warm stone ink (5.2:1 on ParchmentInset)

val LavenderBoardFill = Color(0xFFC9B8FF)   // Signature lavender fill — carries InkPrimary (9.3:1)
val LavenderSoftLight = Color(0xFFEDE6FF)   // Soft pastel lavender well
val LavenderTextLight = Color(0xFF533CA6)   // Deep violet ink for text/icons on light (6.7:1)

val OchreBoardFill = Color(0xFFE8B86E)      // Signature warm ochre fill — carries InkPrimary (9.1:1)
val OchreSoftLight = Color(0xFFFAEFD9)      // Soft ochre pill well
val OchreTextLight = Color(0xFF754A09)      // Deep amber ink on light/ochre-soft (6.6:1)

val SageBoardFill = Color(0xFFBFD4B0)       // Signature botanical sage fill — carries InkPrimary (10.4:1)
val SageSoftLight = Color(0xFFE7F0DF)       // Soft sage surface well
val SageTextLight = Color(0xFF2B5B3B)       // Deep botanical green ink on light/sage-soft (6.6:1)

val ClayBoardFill = Color(0xFFE9A88F)       // Warm clay/coral fill (End Call, destructive CTA)
val ClaySoftLight = Color(0xFFFBEAE4)       // Soft terracotta alert well
val ClayTextLight = Color(0xFF933325)       // Deep terracotta ink on light/clay-soft (6.5:1)

val SkyBoardFill = Color(0xFFBBD3EA)        // Soft denim fill for artwork/illustrations
val SkySoftLight = Color(0xFFEBF2F9)        // Soft denim well
val SkyTextLight = Color(0xFF284F73)        // Deep denim ink on light (7.2:1)

val PlumSoftLight = Color(0xFFF3EBF8)       // Soft plum well
val PlumTextLight = Color(0xFF643B7D)       // Deep plum ink on light (7.1:1)

// -- Night family: canvas and dark surfaces ---------------------------------------------------
val NightCanvas = Color(0xFF181322)         // Deep plum-charcoal canvas — the dark page
val NightCard = Color(0xFF251F30)           // Elevated dark card; also dark label on bright fills
val NightInset = Color(0xFF130F1C)          // Inset well inside a card (darkest stop)
val NightHairline = Color(0xFF352C46)       // Decorative dark hairline / divider (1dp)

/**
 * Boundary colour for **interactive** controls on dark surfaces (3.93:1 on [NightCanvas],
 * 3.45:1 on [NightCard], 4.08:1 on [NightInset]).
 */
val NightControl = Color(0xFF7A6F96)

// -- Ivory family: warm paper and its ink -----------------------------------------------------
val IvoryPaper = Color(0xFFF4EDDF)          // Warm ivory editorial card / primary cream CTA
val IvoryPaperSoft = Color(0xFFE8DEC9)      // Secondary cream (tags inside paper blocks)
val PlumInk = Color(0xFF241B2B)             // Deep plum ink — text printed on ivory paper

val IvoryInk = Color(0xFFF2ECE1)            // Primary cream text on night surfaces — 15.46:1 on canvas
val IvoryMuted = Color(0xFFB5ADC6)          // Secondary text — 7.41:1 on card (AA)
val IvorySubtle = Color(0xFF9A92AF)         // Metadata pewter — 5.39:1 on card (AA)

// -- Lavender accent family (dark theme primary) ----------------------------------------------
val LavenderFill = Color(0xFFB49DF7)        // Bright lavender fill / icon — carries dark labels
val LavenderAction = Color(0xFF9F86F2)      // Primary action fill with NightCard label — 5.44:1
val LavenderInk = Color(0xFFC9BAFA)         // Accent text on night surfaces — 10.29:1 on canvas
val LavenderDeep = Color(0xFF7C63D8)        // Press / deep accent
val LavenderSoft = Color(0xFF2B2242)        // Soft accent surface (badge chips, selection wells)

// -- Gold family (dark theme progress CTA, streak) --------------------------------------------
val GoldFill = Color(0xFFE8B25C)            // Warm gold fill — carries dark labels (8.32:1)
val GoldInk = Color(0xFFEFC77E)             // Gold text on night / gold-soft — 9.85:1 on GoldSoft
val GoldSoft = Color(0xFF2C2113)            // Soft gold well

// -- Emerald family (dark theme mastery, XP) --------------------------------------------------
val EmeraldFill = Color(0xFF4FBA8A)         // XP / mastery pill fill — carries dark labels
val EmeraldInk = Color(0xFF7ED3A9)          // Emerald text on night surfaces — 8.94:1 on card
val EmeraldSoft = Color(0xFF14281C)         // Soft emerald well

// -- Rose family (dark theme danger, end-call) ------------------------------------------------
val RoseFill = Color(0xFFE47362)            // Danger fill (end-call) — carries dark labels (5.26:1)
val RoseInk = Color(0xFFF2968A)             // Danger text on night — 7.22:1 on card
val RoseSoft = Color(0xFF2C1611)            // Soft danger well

// -- Supporting dark accents ------------------------------------------------------------------
val SkyFill = Color(0xFF8FB6DE)             // Muted slate denim (fill / icon)
val SkySoft = Color(0xFF15222E)             // Soft denim well
val PlumFill = Color(0xFFC9A0DE)            // Warm dusty plum (fill / icon)
val PlumSoft = Color(0xFF261A30)            // Soft plum well

// -- Deep Live surface (immersive dark voice studio) ------------------------------------------
val ObsidianBg = Color(0xFF120E1A)          // Deepest plum-charcoal canvas
val ObsidianSurface = Color(0xFF1A1424)     // Raised dark surface
val ObsidianCard = Color(0xFF251E31)        // Elevated dark warm card
val ObsidianBorder = Color(0xFF352C46)      // Decorative dark hairline / divider
val ObsidianControlBorder = Color(0xFF7A6F96)
val ObsidianInk = Color(0xFFF2ECE1)         // Soft cream text
val ObsidianMuted = Color(0xFFABA2C0)       // Warm stone muted text

// -- Orb / luminous states (decorative gradient stops and status hues) ------------------------
val AuroraCyan = Color(0xFFB49DF7)          // Luminous Lavender — assistant speaking
val AuroraIndigo = Color(0xFFE8B088)        // Warm Apricot Sand
val AuroraViolet = Color(0xFF8A72E6)        // Deep Lavender
val AuroraEmerald = Color(0xFF6FBF95)       // Soft Botanical Sage — thinking
val AuroraRose = Color(0xFFE88570)          // Warm Coral Clay
