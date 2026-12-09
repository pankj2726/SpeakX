# SpeakX Design System

What the UI redesign actually changed, what it did not, and what still needs a device.

> **Status: foundation + one screen.** The token layer and the surface primitives are complete and
> unit-tested. `ProfileScreen` is migrated onto them as the reference implementation. The other
> screens are **not** migrated — see [Not done](#not-done).

---

## Why the old UI needed this

The app was **flat**. Every card used the same surface token (`StudioWhite`), the same 1dp
`HairlineBorder`, and passed `elevation = 0.dp` explicitly. That is not just a stylistic gap: with
no elevation channel, the *only* remaining way to signal that one block matters more than another
is colour. So screens reached for accent fills and accent text, which is exactly how an interface
ends up looking loud while communicating little.

Three concrete defects followed from it:

| Symptom | Where it came from |
|---|---|
| Card-inside-card boxing | A selectable row inside a card was itself a `StudioCard` with its own border and radius |
| One radius for everything | `SpeakXShapes` was defined but barely referenced; most call sites hardcoded `8.dp`/`14.dp`/`18.dp` inline |
| Magic-number motion | `260` appeared four times, alongside `780`, `1050`, `1400`, `24000`, with no shared meaning |

Two more were found while migrating:

- `ProfileScreen`'s identity header packed three unrelated facts into one badge:
  `"CEFR B1 · 1240 XP · ARIA VOICE"`. No labels, no hierarchy, nothing the eye could land on.
- Seven raw `Color(0x…)` literals bypassed the palette entirely, so they were invisible to the
  contrast audit. All seven were in `NeoComponents.kt`.

---

## The token layer

Four files under `ui/theme/`. Every token is documented at its definition; this is the map.

### `Elevation.kt` — hierarchy

`ElevationLevel` gives the app a z-axis it did not have:

| Level | Blur | Offset | Alpha | Border | Used for |
|---|---|---|---|---|---|
| `FLAT` | 0 | 0 | 0 | no | content blocks, canvas, insets |
| `RAISED` | 6dp | 1dp | 0.05 | yes | a card resting on the canvas |
| `FLOATING` | 16dp | 4dp | 0.09 | yes | dock, sticky action bar, orb |
| `OVERLAY` | 32dp | 12dp | 0.14 | yes | dialog, sheet, menu |

`SurfaceRole` is the other half: it maps a *meaning* (`CANVAS` / `CARD` / `INSET` / `OVERLAY`) to a
fill, an elevation, a hairline and a control border. Components ask for the role, not the colour.

Two distinctions that matter:

- **`hairline()` ≠ `controlBorder()`.** A decorative divider may be near-invisible; the boundary of
  a tappable control may not (WCAG 1.4.11, 3:1 against adjacent colour). Conflating them is a
  silent accessibility regression across every chip and field in the app.
- **`isDarkTheme()`** derives dark mode from background luminance rather than threading a boolean
  through every screen, so a screen that forgets to pass it still renders correctly instead of
  falling back to light fills on an obsidian canvas.

`OrbTokens` and `FeedbackTokens` replace the colour literals. `OrbTokens.userSpeakingAccent` exists
because the orb's warm-gold gradient stop was a raw literal; it is a gradient stop only and carries
no contrast requirement.

### `Shapes.kt` — radius

`Radius` is a monotonic scale (`xs 4 · sm 8 · md 10 · lg 14 · xl 18 · overlay 24 · pill`).
`SpeakXShape` names six roles — `badge`, `chip`, `field`, `card`, `panel`, `overlay` — so "what
radius is this" has an answer that isn't a number. `innerRadiusFor()` keeps nested corners
concentric and clamps at zero (a negative radius is a runtime failure in Compose).

`Theme.kt`'s `SpeakXShapes` now delegates here; the symbol is kept so nothing breaks.

### `Motion.kt` — timing

`Duration` names the timing by function — `PRESS 90`, `SURFACE 160`, `STANDARD 220`, `ENTER 260`,
`EXIT 160`, `ORCHESTRATED 420`, `AMBIENCE 2400`, `ORB_BREATH 4200`. `motionSpec()` collapses every
duration to zero when `prefersReducedMotion()` is true.

Note: the previous code used `object Easing`, which collides with
`androidx.compose.animation.core.Easing` in the same file. It is `object Ease` — this was caught by
compiling, not by reading.

### `SurfaceComponents.kt` — primitives

`StudioSurface` (role-driven container), `StudioInsetGroup`, `StudioStat`, `StudioStatRow`,
`StudioEmptyState`. Elevation is applied with `Modifier.shadow`.

> The first implementation hand-rolled the shadow with `Paint.setShadowLayer` inside `drawBehind`,
> to tint it with ink instead of black. It was **wrong**: a shadow layer only paints when something
> is drawn, and the outline was drawn in `Color.Transparent`, so it would have cast nothing — and
> no unit test would have caught it. `Modifier.shadow` is used instead. If a warm-tinted shadow is
> ever genuinely needed, the answer is a nine-patch, not a runtime `Paint` trick.

---

## Reference implementation: `ProfileScreen`

| Before | After |
|---|---|
| One card, badge `"CEFR B1 · 1240 XP · ARIA VOICE"` | Name block + three-column `StudioStat` row in an `StudioInsetGroup` |
| `StudioCard(elevation = 0.dp)` everywhere | `StudioSurface` with a real role; nested rows are `INSET` |
| Voice row = nested `StudioCard` with its own border | `INSET` row that changes fill on selection, `Role.RadioButton` + `stateDescription` |
| Five `labelSmall` all-caps eyebrows (`"COACH PERSONA"`) | `titleSmall` sentence-case headings (`"Coach persona"`) |
| `"Retake 4-Skill Placement Test"` | `"Retake placement test"` |

The eyebrows were removed on purpose. Anthropic's published brand guidance forbids *"unnecessary
typographic labels above content"* and all-caps labels; "COACH PERSONA" above a row of persona
chips is precisely that.

---

## What was verified, and how

There is **no Android build in this environment** — no AGP, no SDK, no emulator. So the work was
verified in layers, and the layers that could not run are named rather than glossed.

| Verification | Result |
|---|---|
| Brace/paren balance, all 8 touched files | balanced |
| Kotlin parse of all touched files (2.5.0 compiler) | 0 syntax errors |
| `DesignSystemTest` compiled and executed on host | **21 tests, 21 passed** |
| Mutation testing of those 21 tests | **6/6 injected regressions caught** |
| Contrast audit (pre-existing suite) | unchanged |

Mutation testing matters here, because a green test that cannot fail is decoration. Injecting real
regressions and confirming the suite goes red:

| Injected regression | Caught by |
|---|---|
| Collapse `badge` radius to the card radius | `shapesAreNotAllTheSameRadius` |
| `INSET` fill = `CARD` fill | `surfaceRolesHaveVisiblyDifferentFills` |
| Control border = decorative hairline | `controlBorderIsDistinctFromDecorativeHairline` |
| `RAISED` collapses to flat | `elevationScaleIsStrictlyIncreasing`, `…NeedsABorder…` |
| `FLOATING` = `RAISED` | `elevationScaleIsStrictlyIncreasing` |
| `PRESS` 90ms → 400ms | `durationScaleIsOrderedByFunction`, `pressFeedbackStaysInstant` |

The tests are **host-side**: they pin the token *decisions*, not the rendering. They cannot tell
you a shadow looks right.

---

## Not done

Stated plainly, because "the entire UI was redesigned" would be false.

- **18 of 19 screen files are un-migrated** (~11,700 lines). They still call `StudioCard` with
  hand-picked borders. They will keep working — the old API is untouched — but they do not gain the
  new hierarchy until migrated.
- **No instrumented test run, no screenshot, no device.** Rendering of `StudioSurface`, the
  `Role.RadioButton` semantics on the voice rows, and dark-mode fills are all unverified on
  hardware.
- **No visual regression baseline.** Regressions in appearance are currently undetectable.
- Unrelated but still outstanding in the repo: `contentType`/autofill on `StudioTextField`
  (17 call sites), Baseline Profiles, Compose stability report, edge-to-edge device verification.

## Migration order, if continuing

1. **`NeoComponents.kt`** — migrate `StudioCard` itself to delegate to `StudioSurface`. One edit
   upgrades all 18 remaining screens at once. Start here; everything else is detail.
2. Screens by traffic: Learn → Live → Toolkit → Games.
3. Delete the legacy `containerColor`/`borderColor`/`elevation` parameters once no call site passes
   them.

## Confidence

The token layer is a **defensible design decision**, not an Anthropic specification. It is labelled
`INFERRED` in the source headers and stays that way. The two things that *are* sourced — the ban on
eyebrow labels and all-caps labels — come from Anthropic's published brand guidance and are cited
as such in `anthropic-design-intelligence/`.
