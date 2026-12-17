# SpeakX Design System — "Warm Humanist Editorial" (Master Plan v2.0)

> Supersedes the v1 "Night Studio" document. The v1 record lives in
> [`SPEAKX_UI_REDESIGN.md`](SPEAKX_UI_REDESIGN.md); this file is the living spec.

**Design direction** (Master UI/UX Design Plan v2.0 §2):
Anthropic-inspired Humanist Editorial Minimalism × Refined Neo-Brutalism × Minimal Hand-Drawn
Illustration. Artwork communicates emotion, typography communicates hierarchy, the interface
communicates functionality.

## The design language

| Layer | Rule |
|---|---|
| **Surfaces** | Light: warm parchment page (`#F8F4E9`), ivory panels. Dark: atmospheric plum-charcoal (never pure black). Both schemes are **hand-designed** — no mechanical inversion (plan §3.1) |
| **Typography** | Instrument Serif (display, regular + selective italic) · Inter (UI/body/metadata). Regular weights preferred |
| **Accents** | lavender (primary brand), butter (XP/streaks/highlights), sage (semantic progress), clay (warm brand accent), rose (danger), mist (neutral) |
| **Illustration** | Minimal hand-drawn ink line + soft pastel fills (lavender/ochre/sage), parchment ground, motion lines, minimal facial detail |
| **Iconography** | One consistent family; consistent grid & stroke weight; Material icons act as the technical reference set until custom vectors land (plan §6) |
| **Cards** | Only when content needs grouping; no card-in-card; hierarchy via the surface ladder + hairlines, not shadows |

## The token layer

### Architecture (`ui/theme/Color.kt`)

Two hand-built `SpeakXColors` schemes — `LightSpeakXColors` and `DarkSpeakXColors` — over one set
of **role tokens**. `SpeakXTheme(themeMode, reducedMotion)` installs the active scheme into
`ThemePalette` (a snapshot-state bridge), so every token below is a **plain getter** that works in
composables, `DrawScope` lambdas and host-side tests alike. Nothing outside `ui/theme` may declare
a raw `Color(0x…)`.

| Role | Meaning | Light | Dark |
|---|---|---|---|
| `Page` | the app's page | `#F8F4E9` Parchment | `#181322` plum-charcoal |
| `Panel` | elevated card | `#FFFDF6` ivory | `#251F30` |
| `Inset` | recessed well | `#F0E8D6` | `#130F1C` |
| `Hairline` / `Control` | decorative / interactive boundary (3:1) | `#E4DCC9` / `#92856B` | `#352C46` / `#7A6F96` |
| `Paper` `PaperSoft` `PaperInk` | cream editorial blocks + their ink | `#FFF4D5` `#F6EBCF` `#1F1E1B` | same paper both themes, ink `#241B2B` |
| `Ink` `InkMuted` `InkSubtle` | text ladder | `#1F1E1B` `#6B6572` `#726C7A` | `#F2ECE1` `#B5ADC6` `#9A92AF` |
| `InkOnFill` | dark label on bright accent fills | `#1F1E1B` | `#251F30` |

### Accent families (fill carries `InkOnFill`; `*Ink` is the text tone for the scheme)

| Family | Light (Fill / Ink / Soft) | Dark (Fill / Ink / Soft) | Use |
|---|---|---|---|
| `Lavender*` | `#C9B8FF` / `#6B4FD1` / `#EFEAFF` | `#B49DF7` / `#C9BAFA` / `#2B2242` | brand, primary actions, selection |
| `Butter*` | `#E8B86E` / `#8A5A12` / `#F8EDD2` | `#E8B25C` / `#EFC77E` / `#2C2113` | XP pills, streaks, highlights |
| `Sage*` | `#A9C5B0` / `#3F6B4E` / `#E8F0E4` | `#4FBA8A` / `#7ED3A9` / `#14281C` | semantic progress, scores, mastery |
| `Clay*` | `#E9A88F` / `#9C4F2B` / `#F8E5DC` | `#D4826A` / `#E9A98D` / `#2E1D17` | occasional warm accent (audited, Are.na 35167995) |
| `Rose*` | `#E47362` / `#B23B2E` / `#FAE4DF` | `#E47362` / `#F2968A` / `#2C1611` | danger, end-call |
| `Mist*` | `#D9D2E4` / `#5A5466` / `#ECE8F2` | `#D9D2E4` / `#B5ADC6` / `#2A2438` | neutral chips, tracks |

Highlights per plan §3.1: Parchment `#F8F4E9` · Ivory `#FFF4D5` · Lavender `#C8AFF4` (board
`#C9B8FF` chosen for fills) · Butter `#F1D77D` (board Ochre `#E8B86E` chosen for fills) ·
Sage `#A9C5B0` · Clay `#E9A88F` · Mist `#D9D2E4` · Ink `#1F1E1B` · Muted ink `#77717F`
(tuned `#6B6572` to clear AA). Dark maps to the plan's Midnight `#100D19` / Plum `#21182B` roles
via the shipped plum-charcoal ladder.

**All pairings are machine-checked** in `ContrastAuditTest` (both schemes) and mirrored in the
host-side QA suite. Don't tweak a value without re-running those numbers.

### `Elevation.kt` — hierarchy

`ElevationLevel` (FLAT < RAISED < FLOATING < OVERLAY) + `SurfaceRole` (CANVAS/CARD/INSET/OVERLAY
→ role getters over the active scheme) + `OrbTokens` (live-status hues) + `FeedbackTokens`
(error pairs per theme, pinned by `DesignSystemTest`).

### `Shapes.kt` / `Motion.kt`

One shape scale (`SpeakXShapeScale`), radii 10–24dp by role; motion durations by function with
`prefersReducedMotion()` consulted by every reveal/loop/transition (in-app override ORed with the
OS setting, persisted on `UserProfile.reducedMotion`).

### `Type.kt` — the scale

Instrument Serif: `displayLarge` 38sp (hero) · `headlineLarge` 31sp (screen) · `headlineMedium`
24sp / `titleLarge` 21sp (section). Inter: `titleMedium/Small` 16/15sp · `body` 16/15/13.5sp ·
`labelLarge` 15sp (buttons) · `labelMedium/Small` 13/12sp (metadata floor — no tiny uppercase
captions). Italic serif is a selective accent (e.g. the learner's name in the Home greeting).

## Themes

`SpeakXTheme(themeMode, reducedMotion)` — `"system"` follows the OS, `"light"`/`"dark"` force a
scheme. The learner controls this in **Profile → Appearance & Accessibility** (real, persisted via
`UserProfile.themeMode`). Reduced Motion sits beside it. Mockup toggles without real backing
(Offline Lesson Pack, Low-Data Audio Mode) are **not shipped** — never fake a control.

## Navigation

One five-tab bar: **Home · Learn · Speak · Games · Profile** (plan §8 grouped destinations; the
Learn tab carries the module chips — Reading Studio, AI Coach, Review Deck, Dictionary). No
duplicate bars; Profile also opens from the Home avatar.

## The ratchets (host-side test suite)

`app/src/test/java/com/example/ui/theme/`: `ContrastAuditTest` (dual-scheme matrix), 
`TokenRolesTest` (per-scheme role orderings), `DesignSystemTest` (elevation/shapes/motion/error
pins), `SourceAuditTest` (no raw colors outside `ui/theme`), `WindowClassBreakpointTest` (600dp).
They are mirrored in a host-side script when no JVM test runner is available — every number in
this document is reproducible.

## Reference boards & external references

The design boards (`design-references/*.jpg`) and the audited Are.na block
[35167995](https://www.are.na/developers/explore/block/35167995) (Anthropic '25 identity —
[`design-references/arena-block-35167995/AUDIT.md`](design-references/arena-block-35167995/AUDIT.md))
are pinned in `design-references/`. The audit grounds the `Clay*` family, the iconography
construction rules
([`06-VECTORS-AND-ICONOGRAPHY/vector-catalog.md`](anthropic-design-intelligence/06-VECTORS-AND-ICONOGRAPHY/vector-catalog.md))
and the wordmark-device guidance (adapt, never copy).

## Deviations from the mockups (policy: honesty over mimicry)

1. **Offline Lesson Pack / Low-Data Audio Mode** toggles are omitted — no real backing feature
   (plan §12: every visible control must perform its advertised action).
2. **Custom vector icon family** (plan §6) is specified but not yet drawn; Material icons remain
   as one consistent set until the custom SVGs land. No mixed packs.
3. The v1 **Pro pill** and per-tab immersive dark mode were retired (plan §14 decorative badges;
   theme switching replaces screen-level dark overrides).
4. Display face is **Instrument Serif** (plan option A); board sample art is representative of
   the licensed face, not a pixel sample.
