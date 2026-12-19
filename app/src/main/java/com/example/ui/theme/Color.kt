package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================================
// SpeakX — Warm Editorial Design System Dual Palette
//
// Light Theme ("Warm Cream Paper"): warm cream canvas (#FAF5EC), crisp paper cards (#FFFDF9),
// inset cream wells (#F4EDE1), deep plum primary actions (#33293F), dark ink (#1E1B24),
// soft lavender (#CBB9DC / #DDD2EA), butter yellow (#F5DF97 / #F8E8B3), muted sage green
// (#A4B596), and soft peach (#EBC4A0).
//
// Dark Theme ("Night Studio") & Immersive Live Voice ("Deep Plum" #2A1F33 / #33293F).
//
// Every pair is AA-verified in `ContrastAuditTest`, `TokenRolesTest`, and `DesignSystemTest`.
// =============================================================================================

// -- Light Theme: Warm Cream Editorial Palette ------------------------------------------------
val DeepPlumPrimary = Color(0xFF26202E)     // Signature dark charcoal-plum CTA / active pill (15.2:1 w/ #FFFDF9)

val ParchmentCanvas = Color(0xFFFAF5EC)     // Warm cream paper canvas
val ParchmentCard = Color(0xFFFFFDF9)       // Crisp warm paper card surface
val ParchmentInset = Color(0xFFF4EDE1)      // Inset warm cream well inside cards
val ParchmentHairline = Color(0xFFE5DDD0)   // Decorative 1dp warm border hairline
val ParchmentControl = Color(0xFF736875)    // Interactive boundary (4.88:1 on canvas, 5.21:1 on card)

val InkPrimary = Color(0xFF1E1B24)          // Primary dark ink (15.63:1 on ParchmentCanvas)
val InkMuted = Color(0xFF564E59)            // Secondary warm plum-grey ink (6.86:1 on ParchmentInset)
val InkSubtle = Color(0xFF645B66)           // Metadata stone-plum ink (5.59:1 on ParchmentInset)

val LavenderBoardFill = Color(0xFFCBB9DC)   // Soft lavender fill — carries InkPrimary (9.30:1)
val LavenderSoftLight = Color(0xFFDDD2EA)   // Selected card / hero wash soft lavender
val LavenderTextLight = Color(0xFF4C376B)   // Deep plum-violet ink for text/icons on light (7.01:1)

val OchreBoardFill = Color(0xFFF5DF97)      // Butter yellow fill — carries InkPrimary (12.84:1)
val OchreSoftLight = Color(0xFFF8E8B3)      // Soft butter yellow card tint
val OchreTextLight = Color(0xFF6B460B)      // Deep amber ink on light/butter-soft (6.86:1)

val SageBoardFill = Color(0xFFA4B596)       // Muted sage green fill — carries InkPrimary (7.78:1)
val SageSoftLight = Color(0xFFE8EFE2)       // Soft sage surface well
val SageTextLight = Color(0xFF2E5233)       // Deep sage green ink / checkmark badge (7.54:1)

val ClayBoardFill = Color(0xFFEBC4A0)       // Soft peach fill — carries InkPrimary (10.45:1)
val ClaySoftLight = Color(0xFFF7E8DA)       // Soft peach alert/accent well
val ClayTextLight = Color(0xFF7C3D19)       // Deep terracotta-peach ink on light (6.90:1)

val SkyBoardFill = Color(0xFFBBD3EA)        // Soft denim fill for artwork/illustrations
val SkySoftLight = Color(0xFFEBF2F9)        // Soft denim well
val SkyTextLight = Color(0xFF284F73)        // Deep denim ink on light (7.2:1)

val PlumSoftLight = Color(0xFFF0E8F5)       // Soft plum well
val PlumTextLight = Color(0xFF5A3770)       // Deep plum ink on light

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
val IvoryPaper = Color(0xFFFAF5EC)          // Warm cream editorial card / primary cream CTA
val IvoryPaperSoft = Color(0xFFF4EDE1)      // Secondary cream (tags inside paper blocks)
val PlumInk = Color(0xFF1E1B24)             // Deep ink — text printed on cream paper

val IvoryInk = Color(0xFFF2ECE1)            // Primary cream text on night surfaces — 15.46:1 on canvas
val IvoryMuted = Color(0xFFB5ADC6)          // Secondary text — 7.41:1 on card (AA)
val IvorySubtle = Color(0xFF9A92AF)         // Metadata pewter — 5.39:1 on card (AA)

// -- Lavender accent family (dark theme primary) ----------------------------------------------
val LavenderFill = Color(0xFFCBB9DC)        // Signature soft lavender fill — carries dark labels
val LavenderAction = Color(0xFFB8A0CF)      // Primary action fill with NightCard label
val LavenderInk = Color(0xFFDDD2EA)         // Accent text on night surfaces
val LavenderDeep = Color(0xFF7C63D8)        // Press / deep accent
val LavenderSoft = Color(0xFF2B2242)        // Soft accent surface (badge chips, selection wells)

// -- Gold family (dark theme progress CTA, streak) --------------------------------------------
val GoldFill = Color(0xFFF5DF97)            // Warm butter gold fill — carries dark labels
val GoldInk = Color(0xFFF8E8B3)             // Butter gold text on night / gold-soft
val GoldSoft = Color(0xFF2C2113)            // Soft gold well

// -- Emerald family (dark theme mastery, XP) --------------------------------------------------
val EmeraldFill = Color(0xFF66B38B)         // Sage-emerald pill fill — carries dark labels
val EmeraldInk = Color(0xFFA4B596)          // Muted sage text on night surfaces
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

// -- Deep Live surface (immersive deep plum voice studio — Screen 9) --------------------------
val ObsidianBg = Color(0xFF2A1F33)          // Deep plum live voice background
val ObsidianSurface = Color(0xFF33293F)     // Raised deep plum surface
val ObsidianCard = Color(0xFF3D314B)        // Elevated deep plum card
val ObsidianBorder = Color(0xFF4E415F)      // Decorative plum hairline / divider
val ObsidianControlBorder = Color(0xFF9183AA) // 3.94:1 on ObsidianSurface, 3.47:1 on ObsidianCard
val ObsidianInk = Color(0xFFFAF5EC)         // Warm cream text (14.41:1 on ObsidianBg)
val ObsidianMuted = Color(0xFFC2B7CF)       // Soft lavender-grey muted text (6.31:1 on ObsidianCard)

// -- Orb / luminous states (decorative gradient stops and status hues) ------------------------
val AuroraCyan = Color(0xFFCBB9DC)          // Soft Lavender — assistant speaking (7.53:1 on ObsidianSurface)
val AuroraIndigo = Color(0xFFEBC4A0)        // Soft Peach — warm aura accent
val AuroraViolet = Color(0xFF9A7EC0)        // Deep Lavender
val AuroraEmerald = Color(0xFFA4B596)       // Muted Sage Green — thinking (6.29:1 on ObsidianSurface)
val AuroraRose = Color(0xFFE88570)          // Warm Coral Clay
