# SpeakX — Master Design System (`docs/design/MASTER.md`)

> Authoritative design system specification governing SpeakX's upcoming UI updates (`DEC-010`, `DEC-011`). Synthesizes **UI/UX Pro Max** (Priority 1–10 UX/accessibility hierarchy, Jetpack Compose rules, Pre-Delivery Checklist) and **Appllama App Design** (benchmark mobile flow craft, native Android Material 3 fidelity, flow/overlay isolation, concentric corners, and anti-slop discipline).

---

## 1. Visual Direction & Original Brand Identity
- **Aesthetic**: *Humanist Editorial Minimalism × Refined Neo-Brutalism* — calm paper and atmospheric night surfaces, crisp `1.dp–1.4.dp` boundaries, restrained offset/raised surface separation, serif editorial display headlines, and hand-drawn ink + pastel wash illustrations.
- **Original SpeakX Identity**:
  - Primary emblem: **`SpeakXAcousticMark`** (concentric acoustic waves + editorial speech anchor) — zero third-party/Anthropic spark motifs or leftover brand identifiers (`DEC-003`).
  - Zero emoji UI icons; all iconography uses `SpeakXIcons` (`1.8f` outline vector family) or `Icons.AutoMirrored.*` where directional symmetry applies.

---

## 2. Dual-Theme Color Architecture & Role Separation

SpeakX natively supports `AppThemeMode` (`SYSTEM`, `LIGHT`, `DARK`) across all screens, plus the dark **Obsidian Studio** wrap during active Gemini Live voice calls.

| Role | Warm Parchment (Light) | Night Studio (Dark) | Obsidian Live Call | Contrast Rule |
|---|---|---|---|---|
| **Canvas** | `#F8F4E9` | `#181322` | `#120E1A` | Page background only |
| **Card** | `#FFFDF8` | `#251F30` | `#251E31` | Elevated surface; dark fill label |
| **Inset Well** | `#F0E9D7` | `#130F1C` | `#1A1424` | Distinct from Card & Canvas |
| **Decorative Hairline** | `#DAD2C1` | `#352C46` | `#352C46` | Non-interactive dividers only |
| **Control Border** | `#726A5E` | `#7A6F96` | `#7A6F96` | Interactive boundaries (`>= 3.0:1`) |
| **Primary Ink** | `#1F1E1B` | `#F2ECE1` | `#F2ECE1` | Headings & primary body (`>= 13:1`) |
| **Muted / Subtle Ink** | `#575148` / `#665F55` | `#B5ADC6` / `#9A92AF` | `#ABA2C0` | Metadata & secondary copy (`>= 4.5:1`) |
| **Primary Accent Fill** | `#C9B8FF` (`onAccent #1F1E1B`) | `#9F86F2` / `#B49DF7` (`onAccent #251F30`) | `#B49DF7` | Fills carry dark labels; never use midtone fill as small text |
| **Accent Ink & Soft Well** | `#533CA6` / `#EDE6FF` | `#C9BAFA` / `#2B2242` | `#C9BAFA` / `#2B2242` | Small text & soft containers (`>= 4.5:1`) |
| **Semantic Accents** | Ochre `#E8B86E`/`#754A09`, Sage `#BFD4B0`/`#2B5B3B`, Clay `#E9A88F`/`#933325` | Gold `#E8B25C`/`#EFC77E`, Emerald `#4FBA8A`/`#7ED3A9`, Rose `#E47362`/`#F2968A` | Aurora stops (`Cyan`, `Indigo`, `Violet`, `Emerald`, `Rose`) | Paired strictly by role via `MaterialTheme.speakX` |

**Hard Rule**: Zero `Color(0x...)` literals outside `ui/theme/` (`SourceAuditTest`).

---

## 3. Typography & Bilingual Scaling
- **Display Serif**: `InstrumentSerifFontFamily` + `NewsreaderFontFamily` (normal/medium weights; italic accent selectively).
- **UI & Body Sans**: `InterFontFamily` (`14.sp–17.sp` readable hierarchy).
- **Metrics & Phonetics**: `JetBrainsMonoFontFamily` (XP, CEFR badges, timers).
- **Hindi (`Devanagari`) Protection**: Apply `TextStyle.forText(text)` on every Hindi or bilingual label/explanation to switch to `NotoSansDevanagariFontFamily` at `1.54x` line height and `0.sp` letter spacing. Verified up to `200%` system font scale without clipping.
- **Case Hygiene**: Use sentence case on buttons, chips, and badges; reserve ALL CAPS only for allowlisted acronyms (`CEFR`, `AI`, `XP`, `JSON`, `SRS`, `DPDPA`, etc.).

---

## 4. Layout, Geometry, Motion & Native Android Fidelity
- **Adaptive Breakpoints**:
  - `Compact (< 600.dp)`: Edge-to-edge `Scaffold` with bottom `NavigationBar` (`WindowInsets.navigationBars`).
  - `Medium / Expanded (>= 600.dp)`: `NavigationRail` (`WindowInsets.statusBars`) + bounded content width (`680.dp` max).
- **Flow & Overlay Semantics**:
  - *One-way gates*: Sign-In and 4-Step Onboarding do not expose top-bar back exits; step navigation stays internal with `BackHandler` when `step > 0`.
  - *5-Tab Chrome*: Strictly `Home`, `Learn`, `Speak`, `Practice`, `Profile`.
  - *Focused Full-Screen Overlays*: Placement Test, Chapter Lesson Studio, Reading Story Reader, SRS Flashcard Review, Practice Game Rounds, and Active Live Voice Call (`Obsidian Studio`) hide bottom/rail chrome and wire explicit `BackHandler` dismissal.
- **Shape & Spacing Rhythm**:
  - `4.dp / 8.dp` spacing grid (`8 / 12 / 16 / 20 / 24.dp`).
  - `SpeakXShape` tokens (`badge 8.dp`, `chip 12.dp`, `field 13.dp`, `card 18.dp`, `panel 21.dp`, `overlay 24.dp`, `pill 999.dp`) + `innerRadiusFor(outer, padding)` for nested containers. Avoid double-bordered nested cards/inputs.
- **Touch Targets & Semantics**:
  - Every interactive element reserves `>= 48.dp x 48.dp` (`minimumInteractiveComponentSize()` placed before `.size()` and `.clickable()`), non-null `contentDescription`, semantic `Role`, and `testTag` on primary actions.
- **60fps Motion & Reduced Motion**:
  - Tap detent uses `Duration.PRESS` (`<= 120ms`, no spring lag). Frame-driven animations (`StudioProgressBar`, `ConfidenceRingBadge`, `SrsReviewStudio` flip card, `GeminiLiveOrb`) read animation `State` inside `drawBehind` / `Canvas` / `graphicsLayer` only—never in Composition.
  - All reveals and ambient animations consult `prefersReducedMotion()` (OS + persisted `LocalReducedMotionOverride`).

---

## 5. Pre-Delivery Verification Gate
1. `SourceAuditTest` (zero raw hex, zero hardcoded radii in components, reduced-motion checks, `contentType` on every `items(...)`, zero ALL-CAPS prose, zero legacy third-party brand marks).
2. `ContrastAuditTest` + `TokenRolesTest` + `DesignSystemTest` + `WindowClassBreakpointTest` + `DeferredStateReadSourceTest`.
3. `compile_applet`, `./gradlew :app:lintVitalRelease :app:assembleQaRelease`, and filtered unit/Robolectric suites pass cleanly.
