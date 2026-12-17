# SpeakX Design System — Night Studio

What the UI reinvention changed, what it kept, and what still needs a device.

> **Status: complete re-skin + hero-screen rebuild.** The palette is the new
> **Warm Editorial Neo-Brutalism × Anthropic-Inspired Humanist** night system; all 61 Kotlin
> sources are migrated to the new token names; the Home, Library, Speak, Games and Profile
> surfaces are rebuilt to the reference mockups; every WCAG pair and structural ratchet passes
> the host-side audit suite.

---

## The design language

**Warm Editorial Neo-Brutalism (WEN) × Anthropic-Inspired Humanist Interface Design** — the
direction established from the eight reference boards and the design-intelligence research in
`anthropic-design-intelligence/`. Brutalism gives SpeakX its structure (strong hierarchy, defined
boundaries, deliberate radii), the Anthropic-inspired editorial school gives it personality
(serif display type, humanist illustration, warm restraint), and minimalism gives it clarity.

The three surface layers of the night system:

| Layer | Role | Tokens |
|---|---|---|
| **Night** | the canvas and dark cards the whole app lives on | `NightCanvas` `NightCard` `NightInset` `NightHairline` `NightControl` |
| **Ivory paper** | cream editorial blocks: hero CTAs, story art cards, print | `IvoryPaper` `IvoryPaperSoft` `PlumInk` |
| **Accents** | lavender (primary), gold, emerald, rose, sky, plum | `Lavender*` `Gold*` `Emerald*` `Rose*` `Sky*` `Plum*` |

Plus the **Obsidian** deep-live family (one step darker and cooler for the immersive voice
studio) and the **Aurora** orb hues (decorative status gradients).

Typography: **Newsreader** (serif display — `Learn English with *Confidence*.`) paired with
**Inter** (UI sans) and **JetBrains Mono** (metadata pills). Illustration: warm humanist
editorial characters and objects on deep plum with lavender blobs (`res/drawable/img_*.jpg`).

---

## The token layer

Four files under `ui/theme/`. Every token is documented at its definition; this is the map.

### `Color.kt` — the Night Studio palette

Roles are split by luminance band — **fills are midtone and carry the dark `NightCard` label;
text tones are light and read on dark night surfaces**. This is the failure mode
`TokenRolesTest` prevents: one token doing both jobs cannot clear AA for both.

| Token | Value | Role | Verified |
|---|---|---|---|
| `NightCanvas` | `#181322` | app canvas | IvoryInk on it: **15.46:1** |
| `NightCard` | `#251F30` | elevated card; dark label on bright fills | IvoryInk: 13.56:1; on LavenderAction: 5.44:1 |
| `NightInset` | `#130F1C` | inset well (darkest stop) | IvorySubtle: 6.38:1 |
| `NightHairline` | `#352C46` | decorative divider | — (decorative) |
| `NightControl` | `#7A6F96` | interactive boundary | 3.93:1 canvas / 3.45:1 card |
| `IvoryPaper` | `#F4EDDF` | cream editorial card / primary CTA | PlumInk on it: 14.23:1 |
| `PlumInk` | `#241B2B` | ink printed on ivory | 12.41:1 on IvoryPaperSoft |
| `IvoryInk` | `#F2ECE1` | primary text on night | AA on all night tiers |
| `IvoryMuted` | `#B5ADC6` | secondary text | 7.41:1 on card |
| `IvorySubtle` | `#9A92AF` | metadata | 5.39:1 on card (AA) |
| `LavenderAction` | `#9F86F2` | primary action fill | dark label 5.44:1 |
| `LavenderFill` | `#B49DF7` | bright fill / icon / selected chips | dark label 6.91:1 |
| `LavenderInk` | `#C9BAFA` | accent text on night | 10.29:1 on canvas |
| `LavenderSoft` | `#2B2242` | soft accent well | LavenderInk on it: 8.43:1 |
| `GoldFill` `GoldInk` `GoldSoft` | gold trio | streaks, refresh CTA | 8.32:1 / 9.85:1 |
| `EmeraldFill` `EmeraldInk` `EmeraldSoft` | green trio | XP pills, mastery | 6.62:1 / 8.72:1 |
| `RoseFill` `RoseInk` `RoseSoft` | red trio | danger, end-call | 5.26:1 / 7.73:1 |
| `Obsidian*` | deep-live ladder | immersive voice studio | ladder asserted by `TokenRolesTest` |
| `Aurora*` | orb hues | decorative status gradients | AA on live surface |

Contrast is machine-checked in `ContrastAuditTest` (text, fill-labels, control boundaries and
every Material3 `on*`/`*` pairing) and mirrored on-device by
`ThemeAccessibilityTest.repairedPalettePairs_meetWcagAaOnDevice`.

### `Elevation.kt` — hierarchy

`ElevationLevel` (FLAT · RAISED · FLOATING · OVERLAY) and `SurfaceRole` (CANVAS · CARD · INSET ·
OVERLAY) unchanged in structure. Distinctions that matter:

- **`hairline()` ≠ `controlBorder()`.** A decorative divider may sink into the surface; the
  boundary of a tappable control may not (WCAG 1.4.11, 3:1).
- **`isDarkTheme()`** derives dark mode from background luminance, so a component that forgets
  to pass a theme flag still resolves correctly.
- `OrbTokens` / `FeedbackTokens` keep every decorative colour a named, audited value.

### `Shapes.kt` — radius

`Radius` monotonic scale (`xs 4 · sm 8 · md 10 · lg 14 · xl 18 · overlay 24 · pill`).
`SpeakXShape` names six roles — `badge`, `chip`, `field`, `card`, `panel`, `overlay`.
`innerRadiusFor()` keeps nested corners concentric.

### `Motion.kt` — timing

`Duration` names timing by function (`PRESS 90 · SURFACE 160 · STANDARD 220 · ENTER 260 ·
EXIT 160 · ORCHESTRATED 420 · AMBIENCE 2400 · ORB_BREATH 4200`). `motionSpec()` collapses to
zero when `prefersReducedMotion()` is true — which now also consults the in-app
`LocalReducedMotionOverride` (Profile → Appearance & Accessibility), so a learner can force
reduced motion regardless of the OS setting.

---

## The ratchets (host-side test suite)

`SourceAuditTest`, `ContrastAuditTest`, `DesignSystemTest` and `TokenRolesTest` run on a plain
JVM and pin: no raw colour literals outside `ui/theme`, no hardcoded radii in shared components,
every lazy `items(...)` declares `contentType`, no all-caps content labels, reduced-motion
consulation in every reveal, balanced source trees, and the full contrast/ordering matrix above.

---

## Reference boards → implementation

See [`SPEAKX_UI_REDESIGN.md`](SPEAKX_UI_REDESIGN.md) for the screen-by-screen mapping of the
eight reference boards to the shipped Compose implementation.

## Not done / next

- The System/Light/Dark theme toggle from the mockups is intentionally **not** faked: the app
  ships the Night Studio identity as its single palette (all eight reference boards render
  dark). A true second theme needs theme-aware tokens; until then only controls with real
  behaviour are shipped (Reduced Motion is real and persisted).
- Screenshot-based visual regression on a device/emulator (Module 11 of the skill plan) still
  needs an Android runtime; everything above is host-verified.
