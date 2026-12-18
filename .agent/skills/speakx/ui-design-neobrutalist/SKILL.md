---
name: "ui-design-neobrutalist"
description: >-
  SpeakX Neo-Brutalist UI Design System specification. Enforces semantic theme tokens, strict offset
  shadow cards, high-contrast light/dark surfaces, bundled multilingual typography, 48dp touch targets,
  and adaptive compact/medium navigation.
---

# SpeakX Neo-Brutalist UI Design Skill

## 1. Visual Language & Tokens
- **Zero Hardcoded Colors Outside Theme**: All colors in `ui/components/` and `ui/screens/` must come from `MaterialTheme.neo` or `MaterialTheme.colorScheme` (enforced by `SourceAuditTest`).
- **Zero Hardcoded Corner Radii in Primitives**: Use `SpeakXShape.*` (`card`, `field`, `chip`, `pill`) or `Radius.*` tokens.
- **Honest Borders & Offset Shadows**:
  - Primary heroes use `NeoStroke.hero` + `NeoShadowOffset.hero`.
  - Standard tactile cards use `NeoStroke.standard` + `NeoShadowOffset.standard`.
  - Flat muted cards stay visually quieter so the eye lands immediately on the primary call to action.
- **Headline Case**: Never render multi-word labels in ALL CAPS; reserve uppercase for approved acronyms (`CEFR`, `AI`, `XP`, `HD`, `TTS`, `SRS`, `DPDPA`, `JSON`).

## 2. Typography & Multilingual Contrast
- **Latin + Devanagari Pairing**: Use bundled local fonts (`R.font.*`) paired with `.forText(text)` so Hindi (`हिन्दी`) and English render with matched weight and line height even at 200% font scaling.
- **WCAG AA Pairs**: When placing text inside bright Neo swatches (`NeoPurple`, `NeoMint`, `NeoYellow`, `NeoCoral`, `NeoSkyBlue`, `NeoPeach`), always pair with `NeoInk` (`#181818`) for guaranteed high contrast in both light and dark app themes.

## 3. Touch Targets, Motion & Adaptivity
- **48dp Minimum Touch Targets**: Never restrict clickable `IconButton` or icon `Surface` below `48.dp`; apply `Modifier.minimumInteractiveComponentSize()` before `.size()`/`.clickable()` on compact circular controls.
- **Edge-to-Edge & Safe Areas**: Custom bottom navigation bars must apply `WindowInsets.navigationBars`; top bars apply `WindowInsets.statusBars`.
- **Adaptive Breakpoint**: Switch from `NeoBottomNavigationBar` to `NavigationRail` at `WindowWidthSizeClassMediumDp = 600.dp`.
- **Reduced Motion**: Consult `prefersReducedMotion()` inside all reveal and stage transitions; use `Duration.PRESS` (no spring lag) on tap feedback.
