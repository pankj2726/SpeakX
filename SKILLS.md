# Vendored agent skills

These are **verbatim upstream `SKILL.md` files**, not summaries. They are committed so that an
agent (or a human reviewer) works from the same instructions, and so that a change which violates
one of them is reviewable rather than invisible.

Fetched **2026-12-08** via the GitHub contents API. Each file below is unmodified; do not edit them
in place — re-fetch if upstream changes.

## Why vendored rather than installed with a CLI

`android skills add …` and `npx skills add …` were both unavailable in the authoring environment
(no `android` CLI; the sandbox could not reach the CLIs' registries). Copying the files is
equivalent for instruction purposes and has the side benefit of being reviewable in a diff.

## What is NOT here, and why that matters

Several skills named in the curated list **do not exist** in the upstream repositories as of this
fetch. Do not assume a missing name is a typo in this file:

| Claimed name | Reality |
|---|---|
| `styles` (official "Jetpack Compose Styles API") | **Absent.** `android/skills` contains 44 skills and no `styles`. If a "Styles API" skill exists elsewhere, it is not in the official catalog. |
| `firebase-local-env-setup` | **Absent.** The Firebase catalog has 15 skills; local emulator setup is not among them. |
| `mobile-android-design`, `compose-slot-api-pattern`, `compose-state-hoisting`, `compose-modifier-and-layout-style`, `android-custom-drawing-canvas`, `android-compose-design` | **Absent** from every repository checked. Some may be private or unlisted; none are installable from the public sources named. |
| `skydoves/compose-performance-skills` → `compose-state-deferred-reads` | Exists but is named **`deferring-state-reads`**. |
| `firebase-firestore-standard` | Exists as **`firebase-firestore`**. |

Names that *did* resolve were vendored under their real paths.

## Deliberately not vendored

The full catalogs are much larger than this app needs. Installing every overlapping Compose pack is
explicitly bad advice — conflicting architecture and styling instructions. This set is scoped to
what SpeakX actually is: one Compose + Firebase app with a custom design system.

Skipped on purpose: XML→Compose migration (no legacy Views), `views-compose-interop`, `navigation-3`
beyond reference (the app is a single-activity multi-tab shell, not a multi-destination nav graph),
Wear/TV/Auto/XR, camera, on-device ML, billing, KMP.

## Index

| Group | Skill | Size | Upstream |
|---|---|---|---|
| official | [`android-cli`](.agent/skills/official/android-cli/SKILL.md) | 36 KB | android/skills |
| `chrisbanes` | [`compose-animations`](.agent/skills/chrisbanes/compose-animations/SKILL.md) | 4 KB | chrisbanes/skills |
| `chrisbanes` | [`compose-component-design`](.agent/skills/chrisbanes/compose-component-design/SKILL.md) | 2 KB | chrisbanes/skills |
| `chrisbanes` | [`compose-focus-navigation`](.agent/skills/chrisbanes/compose-focus-navigation/SKILL.md) | 3 KB | chrisbanes/skills |
| `chrisbanes` | [`compose-state-and-effects`](.agent/skills/chrisbanes/compose-state-and-effects/SKILL.md) | 4 KB | chrisbanes/skills |
| `chrisbanes` | [`compose-ui-testing-patterns`](.agent/skills/chrisbanes/compose-ui-testing-patterns/SKILL.md) | 5 KB | chrisbanes/skills |
| `firebase` | [`firebase-ai-logic-basics`](.agent/skills/firebase/firebase-ai-logic-basics/SKILL.md) | 14 KB | firebase/skills |
| `firebase` | [`firebase-firestore`](.agent/skills/firebase/firebase-firestore/SKILL.md) | 5 KB | firebase/skills |
| `firebase` | [`firebase-security-rules-auditor`](.agent/skills/firebase/firebase-security-rules-auditor/SKILL.md) | 4 KB | firebase/skills |
| `jh0per` | [`compose-text-input`](.agent/skills/jh0per/compose-text-input/SKILL.md) | 5 KB | jh0per/AndroidSkills |
| `jh0per` | [`design-system-module`](.agent/skills/jh0per/design-system-module/SKILL.md) | 10 KB | jh0per/AndroidSkills |
| `jh0per` | [`material3-guidelines`](.agent/skills/jh0per/material3-guidelines/SKILL.md) | 11 KB | jh0per/AndroidSkills |
| `jh0per` | [`unsaved-changes-recovery`](.agent/skills/jh0per/unsaved-changes-recovery/SKILL.md) | 5 KB | jh0per/AndroidSkills |
| `lottie` | [`motion-design`](.agent/skills/lottie/motion-design/SKILL.md) | 13 KB | LottieFiles/motion-design-skill |
| `official` | [`adaptive`](.agent/skills/official/adaptive/SKILL.md) | 22 KB | android/skills |
| `official` | [`compose-performance`](.agent/skills/official/compose-performance/SKILL.md) | 20 KB | android/skills |
| `official` | [`edge-to-edge`](.agent/skills/official/edge-to-edge/SKILL.md) | 14 KB | android/skills |
| `official` | [`navigation-3`](.agent/skills/official/navigation-3/SKILL.md) | 8 KB | android/skills |
| `official` | [`testing-setup`](.agent/skills/official/testing-setup/SKILL.md) | 9 KB | android/skills |
| `rcosteira79` | [`compose`](.agent/skills/rcosteira79/compose/SKILL.md) | 6 KB | rcosteira79/android-skills |
| `skydoves` | [`auditing-performance`](.agent/skills/skydoves/auditing-performance/SKILL.md) | 21 KB | skydoves/compose-performance-skills |
| `skydoves` | [`deferring-state-reads`](.agent/skills/skydoves/deferring-state-reads/SKILL.md) | 14 KB | skydoves/compose-performance-skills |
| `skydoves` | [`diagnosing-stability`](.agent/skills/skydoves/diagnosing-stability/SKILL.md) | 12 KB | skydoves/compose-performance-skills |
| `skydoves` | [`stability-inference`](.agent/skills/skydoves/stability-inference/SKILL.md) | 16 KB | skydoves/compose-performance-skills |
| `speakx` | [`agent-conversation-ui`](.agent/skills/speakx/agent-conversation-ui/SKILL.md) | 3 KB | curated (SpeakX) |
| `speakx` | [`android-app-development`](.agent/skills/speakx/android-app-development/SKILL.md) | 3 KB | curated (SpeakX) |
| `speakx` | [`english-learning-pedagogy`](.agent/skills/speakx/english-learning-pedagogy/SKILL.md) | 3 KB | curated (SpeakX) |
| `speakx` | [`ui-design-neobrutalist`](.agent/skills/speakx/ui-design-neobrutalist/SKILL.md) | 3 KB | curated (SpeakX) |

## How these were applied to SpeakX

See `SKILLS.md` for the concrete changes each skill drove.

---

# What these skills changed in SpeakX

Reading 24 skills and applying none of them would have been theatre. Every row below is a change
in this branch, traceable to a specific instruction in a vendored file.

## 1. `deferring-state-reads` — three Composition-phase animation reads removed

The skill's rule: a state read during Composition invalidates Composition **and every phase below
it**; move frame-rate reads into Layout/Draw with a lambda.

Three components were reading `animateFloatAsState` via `by` in the composable body:

| Component | Before | After | Why it mattered |
|---|---|---|---|
| `StudioProgressBar` | `val animated by animateFloatAsState(...)` then `fillMaxWidth(animated)` | State held, fraction read in `Modifier.drawBehind { }` and drawn as a round rect | The bar sits in list rows on the Learn screen; the old form re-composed the row (label + text + bar) on every spring frame |
| `ConfidenceRingBadge` | `animatedSweep` delegated, passed to `drawArc` | State held, `.value` read inside `Canvas`'s draw scope | The ring had two `Text` children in the same composable, both re-composed per frame |
| `SrsReviewStudio` flip card | `flipRotation` delegated; `showingBack = flipRotation > 90f` | State held; `rotationY` read in `graphicsLayer`; `showingBack` via `derivedStateOf` | The old form rebuilt **both** card faces' subtrees mid-flip |

**A mistake I made and reverted:** my first pass set `showingBack = revealed` to eliminate the read
entirely. That is wrong — the back face is counter-rotated 180°, so showing it before the halfway
point renders mirrored text. The 90° threshold is load-bearing; `derivedStateOf` keeps it while
bounding recompositions to the boolean crossing. `DeferredStateReadSourceTest` now guards both
properties.

## 2. `material3-guidelines` — adaptive breakpoint corrected

The skill's window-size table: **compact < 600dp → navigation bar; medium 600–839dp → navigation
rail**. `MainActivity` switched at **680dp**, so 600–679dp windows (large phones, unfolded
foldables, small split-screen panes) kept a bottom bar that Material specifies should already be a
rail. Now `WindowWidthSizeClassMediumDp = 600`, named rather than a bare literal so the next reader
can look it up.

## 3. `compose-text-input` — `StudioTextField` audited against the checklist

| Checklist item | Status |
|---|---|
| Visible label | ✅ `label` param renders a `labelMedium` |
| Errors in `supportingText` with `isError` | ✅ already correct |
| `KeyboardOptions` with `imeAction` | ✅ |
| `KeyboardActions` routing to a caller callback | ✅ `onDone/onGo/onSend/onSearch` all wired |
| Autofill `contentType` | ❌ **still missing** — see below |

## 4. `compose-component-design` + `compose-state-and-effects` — reviewed, no change

I reviewed the shared primitives against the slot-API and state-hoisting rules and **did not**
change their signatures. `StudioButton`/`StudioCard`/`StudioErrorBanner` already apply a caller
`modifier` at the root and take content slots where the content genuinely varies. Rewriting a
working API to satisfy a stylistic preference is churn, and the skill says so: *"Finish with no
edit when the existing API already satisfies the requested concern."*

## 5. `firebase-ai-logic-basics` — App Check path verified

Confirmed against the real code that SpeakX uses Firebase AI Logic with App Check rather than a
client-side API key: `.env.example` says so, `AppCheckHelper` installs
`DebugAppCheckProviderFactory` under `BuildConfig.DEBUG` and `RecaptchaAppCheckProviderFactory`
otherwise.

## Still outstanding (documented, not fixed)

- **`contentType` / autofill** on `StudioTextField`. Needs `Modifier.semantics { contentType = … }`
  per field, which means threading a parameter through 17 call sites — a real change, not a
  drive-by.
- **Baseline Profiles** (`skydoves/measurement`). No device to generate them on.
- **`stability/diagnosing-compose-stability`**. Needs the Compose compiler's stability report, which
  requires a working build.
- **`edge-to-edge`**. Read and cross-checked against `enableEdgeToEdge()` + `windowSoftInputMode`;
  the shell already handles insets, and verifying behaviour needs a device.
