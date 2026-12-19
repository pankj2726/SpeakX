# SpeakX Design System — Warm Parchment & Night Studio

> **Status: Dual-Theme Humanist Editorial System Active (`docs/design/MASTER.md` is the canonical blueprint).**
> SpeakX supports **Warm Parchment** (Light), **Night Studio** (Dark), and **Obsidian Studio** (Immersive Live Voice Call) via `AppThemeMode` (`System`, `Light`, `Dark`), uniting **UI/UX Pro Max** and **Appllama App Design** principles (`DEC-010`, `DEC-011`).

---

## 1. Visual Language
**Humanist Editorial Minimalism × Refined Neo-Brutalism** — calm archival parchment (`#F8F4E9`) in daylight, deep plum-charcoal (`#181322`) at night, crisp `1.dp–1.4.dp` boundaries, original hand-drawn ink + pastel wash artwork, and bespoke `SpeakXAcousticMark` emblems (zero legacy third-party brand marks).

See [`docs/design/MASTER.md`](docs/design/MASTER.md) for the complete token matrix, typography & Devanagari scaling rules (`forText`), Priority 1–10 UX/accessibility hierarchy, flow/overlay isolation rules, and Pre-Delivery Checklist.

## 2. Token Layer (`ui/theme/`)
- **`Color.kt` & `Theme.kt`**: `SpeakXColors` exposed via `MaterialTheme.speakX` splits midtone fills (carrying dark labels) from high-contrast `*Ink` text tones on light and dark canvases.
- **`Type.kt`**: `InstrumentSerifFontFamily` + `NewsreaderFontFamily` (display serif), `InterFontFamily` (UI sans), `JetBrainsMonoFontFamily` (metrics), and `NotoSansDevanagariFontFamily` (via `TextStyle.forText(...)`).
- **`Shapes.kt`**: `SpeakXShape` (`badge`, `chip`, `field`, `card`, `panel`, `overlay`, `pill`) + `innerRadiusFor(outer, padding)` concentric rounding.
- **`Elevation.kt` & `Motion.kt`**: `ElevationLevel`, `SurfaceRole`, `Duration` (`PRESS`, `SURFACE`, `STANDARD`, `ENTER`, `EXIT`, `ORCHESTRATED`, `AMBIENCE`), and `prefersReducedMotion()`.

## 3. Host-Side Verification Ratchets
`SourceAuditTest`, `ContrastAuditTest`, `TokenRolesTest`, `DesignSystemTest`, `WindowClassBreakpointTest`, and `DeferredStateReadSourceTest` enforce token purity, WCAG AA luminance pairs, `contentType` list declarations, deferred draw-phase animations, and zero legacy third-party marks on every build.
