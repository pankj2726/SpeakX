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
| Kotlin parse of every touched file (2.5.0 compiler, one at a time) | **0 syntax errors** |
| `DesignSystemTest` — token decisions | **21 tests, 21 passed** |
| `SourceAuditTest` — whole-tree ratchets | **10 tests, 10 passed** |
| Mutation testing of the token suite | **6/6 injected regressions caught** |
| Mutation testing of the audit suite | **3/3 injected regressions caught** |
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

## What the second pass changed

The first pass built the token layer and migrated one screen. The second pass applied it to the
rest of the tree — and, more usefully, built **ratchets**: ten static audits (`SourceAuditTest`)
that fail if any of the fixed defects comes back. All ten were mutation-tested by reintroducing the
defect and confirming the suite goes red.

| Defect | Was | Now |
|---|---|---|
| Raw colour literals outside the theme | 7, all in `NeoComponents.kt` | **0** |
| Hardcoded radii in the shared component layer | 10 | **0** — all use `SpeakXShape` |
| `LazyColumn` lists without `contentType` | 21 of 21 | **0** — each named by what it renders |
| Staggered reveal delays | 0/70/130/190ms on auth | **0** |
| All-caps content labels | 50 across 13 files | **0** |
| `EditorialReveal` ignoring reduced motion | always animated | short-circuits |
| Confidence ring spoken label | none ("62%, C O N F") | "Confidence 62 percent" |

Notable specifics:

- **`contentType` is named, not generic.** A single `"row"` value only helps between lists that
  share one `LazyColumn`. Each list now declares `chapter`, `story`, `turn`, `report`, `game`,
  `idiom`, and so on.
- **The caps pass is token-aware.** It rewrites only literals bound to a UI text parameter, and
  refuses any line containing control flow. My first attempt was a blanket regex; it rewrote
  `when` branches and `==` comparisons (`"LESSON" ->`, `== "USER"`), which would have silently
  broken navigation. It was reverted before committing and redone against the parameter list.
- **Model category keys stay uppercase.** `CAREER`, `CASUAL`, `OFFICE` in `CurriculumCatalog` are
  stored identifiers, not labels. Rewriting them would change persisted values.

## A false positive worth recording

The balance audit initially flagged `viewmodel/ConfidenceScorer.kt` as structurally unbalanced. The
file compiles. The audit's regex string-stripper was swallowing the char literals in
`trim('"', '\'', ' ')` — the opening quote of `'"'` looked like the start of a string, the rest of
the file got eaten, and the counts came out wrong.

It was replaced with a real scanner that walks raw strings, escaped strings, char literals and both
comment forms. **A ratchet that fails on correct code is worse than no ratchet**, because the
reflexive fix is to delete the test.

## Known issue, deliberately not changed

`ObsidianBorder` measures **1.24:1 on `ObsidianCard`** and **1.53:1 on `ObsidianBg`**. WCAG 1.4.11
asks for 3:1 on the boundary of a UI component, so a 1dp card border on the dark Live surface is
below the bar. Every `BorderStroke` in the app is 1dp, so there is no 2dp/1dp shadow trick available
either.

Raising it needs a grey around `#5A564E` to `#6B6660`, which is close to the existing
`ObsidianControlBorder` (`#7C786D`, already 3.39:1 on card). Doing so would put a distinctly
visible outline on **every** card on that screen — a large visual change on the one surface I
cannot screenshot. `Color.kt` already documents `ObsidianBorder` as decorative-only, so this is a
standing decision rather than an oversight.

If you want it fixed: promote `SurfaceRole.CARD.hairline(dark)` to `ObsidianControlBorder` and
raise `ElevationLevel.RAISED` on the dark surface to compensate, so the hierarchy is carried by
shadow rather than by the line. Then look at it on a device.

## Not done

Stated plainly, because "the entire UI was redesigned" would be false.

- **No instrumented test run, no screenshot, no device.** Rendering, the `Role.RadioButton`
  semantics added to the voice rows, dark-mode fills and every shadow are unverified on hardware.
  The 31 passing tests are unit tests and static audits; they cannot see pixels.
- **No visual-regression baseline**, so appearance regressions remain undetectable.
- **`StudioTextField` gets no autofill hints and no autocorrect override.** All 16 call sites
  capture free-form learner English to be graded, or a dictionary/idiom search term. No field
  collects a name, email, phone or address, so an autofill `ContentType` would be invented
  semantics. Separately: **autocorrect should be off on these fields** — it rewrites the learner's
  mistake before the grader sees it, so a learner who cannot spell "received" gets a tick, and the
  keyboard quietly does the homework. The clean fix is `KeyboardOptions(autoCorrectEnabled = false)`
  (Compose 1.7+), but this repo pins BOM `2024.09.00` and I had no network access to the artifact to
  confirm that exact parameter name exists in 1.7.3. A wrong symbol breaks the whole PR, so it is
  recorded here instead of guessed at.
- Unrelated and still outstanding: Baseline Profiles, Compose stability report, edge-to-edge device
  verification.

## Migration order, if continuing

The shared layer is done. What remains is per-screen layout work, which is judgement and cannot be
verified without a device.

1. **`ProfileScreen` and `ChapterLearnScreen`** are the reference implementations — use them as the
   pattern.
2. **The 29 explicit light fills.** Cards that hardcode `containerColor = StudioWhite` render
   correctly in light mode but will not follow the role in dark mode. Removing the explicit fill is
   rendering-identical in light mode and fixes dark mode at the same time; this was done for 3 of
   them where the border and elevation were also being overridden with the old defaults.
3. **Spacing.** This is the one scale with no spec. Measured distribution of padding/gap values:
   `8` (142 uses), `10` (94), `12` (76), `6` (60), `4`/`14` (36), `16` (24). There is no 4pt grid
   in evidence. The defensible move is a **near-linear ramp** — 4, 6, 8, 10, 12, 14, 16, 20, 24 —
   which absorbs every value actually in use and adds no arbitrary steps. Do not invent an 8pt
   grid, and do not claim one: the data does not support it.

## Confidence

The token layer is a **defensible design decision**, not an Anthropic specification. It is labelled
`INFERRED` in the source headers and stays that way. The sourced items are narrower and are cited in
`anthropic-design-intelligence/`:

- the ban on unnecessary labels above content and on all-caps labels (published brand guidance);
- the naming of staggered fade-and-slide entrances as a generic "AI-generated" tell.

Everything about specific dp values, shadow alphas and duration numbers is inference, and the
mutation tests only prove internal consistency — not that the numbers look right.
