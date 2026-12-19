---
name: "ui-ux-pro-max"
source: "https://github.com/nextlevelbuilder/ui-ux-pro-max-skill"
description: >-
  Designated knowledge base for SpeakX's upcoming UI Design Update (per owner directive, DEC-010).
  Provides design-system-first workflow (MASTER.md), Priority 1-10 UX/accessibility rules,
  EdTech/learning domain anti-patterns, Jetpack Compose stack practices, and Pre-Delivery Checklist.
---

# UI/UX Pro Max — SpeakX Upcoming Design Update Knowledge Base

> **Source:** `https://github.com/nextlevelbuilder/ui-ux-pro-max-skill` (synthesized reference for the SpeakX Android / Jetpack Compose codebase, since the cloud build sandbox does not install host `~/.agents/skills/` via `uipro`).

## 1. Core Workflow (Design System Before Code)
1. **Do not jump straight into screen edits.** First define or update a concrete Master Design System document (`design-system/speakx/MASTER.md` or updated `DESIGN-SYSTEM.md`) covering:
   - Pattern & navigation IA
   - Color palette with semantic roles and WCAG contrast pairs (both Light and Dark)
   - Typography pairing & readable scale (compatible with English + Devanagari Hindi scaling up to 200%)
   - Spacing rhythm (`4.dp` / `8.dp` grid), shape scale, and elevation/border discipline
   - Domain anti-patterns to avoid
2. **Enforce strict adherence** across all screens and components once `MASTER.md` is agreed upon.
3. **Run the Pre-Delivery Checklist** and SpeakX's host audit suite (`SourceAuditTest`, `ContrastAuditTest`, `TokenRolesTest`, `DesignSystemTest`) before finishing any UI change.

## 2. Priority Rule Hierarchy (`Priority 1 -> 10`)
Apply rules in strict priority order during design updates and UI reviews:
1. **Accessibility (CRITICAL):**
   - Minimum `4.5:1` contrast for normal body text and `3.0:1` for large text, icons, and interactive boundaries (WCAG AA).
   - Non-null `contentDescription` on meaningful icons/artwork; proper semantics for TalkBack and keyboard/focus navigation.
   - Respect `prefersReducedMotion()` (both OS setting and SpeakX's in-app `LocalReducedMotionOverride`).
   - Support dynamic font scaling up to `200%` without clipping or horizontal overflow (including Devanagari upper/lower matras).
2. **Touch & Interaction (CRITICAL):**
   - Minimum interactive target size **`48.dp x 48.dp`** on Android/Compose (`Modifier.minimumInteractiveComponentSize()` before `.size()`/`.clickable()` on compact visual controls) and adequate spacing (`>= 8.dp`) between adjacent targets.
   - Immediate visual feedback (Material ripple, press/active/loading states); never depend on hover-only affordances for mobile actions.
3. **Layout, Safe Areas & Responsiveness:**
   - Respect `WindowInsets.statusBars`, `WindowInsets.navigationBars`, and IME/keyboard insets cleanly with `enableEdgeToEdge()`.
   - Adapt across compact (`< 600.dp`, bottom bar) and medium/expanded (`>= 600.dp`, `NavigationRail` + bounded reading widths) viewports without hardcoded screen pixel dimensions.
4. **Typography & Hierarchy:**
   - Cohesive serif/sans (or editorial/technical) pairing with clear scale separation, comfortable line heights, and sentence-case UI labels (avoid arbitrary ALL CAPS or micro-text clutter).
5. **Color Harmony & Anti-Slop Taste:**
   - Restrained palette with explicit luminance/role separation (background canvas, elevated card, inset well, hairline vs interactive control border, primary action fill + guaranteed-contrast `on*` content).
   - Avoid rainbow multi-accent card grids, cliché purple-to-pink/blue "AI gradients," low-contrast dark-on-dark surfaces, and emoji substitutions for icons.
6. **UX Guidelines (Forms, States, Resilience):**
   - Inline validation that clears immediately as the user fixes input; explicit loading, empty, and recoverable error states.
   - Resilient text wrapping/truncation (`maxLines`, `TextOverflow.Ellipsis`, `Modifier.weight(1f)`) for long localized strings.
   - No dead-end toggles or non-functional UI controls; destructive or async actions remain cancellable.

## 3. Jetpack Compose Stack Rules (`data/stacks/jetpack-compose.csv`)
- **Stateless by default & State Hoisting:** UI composables receive immutable state and emit lambdas; keep business logic, network/AI calls, and persistence in `ViewModel` / repositories.
- **Single Source of Truth:** Drive screens from observable unidirectional state (`StateFlow` + `collectAsStateWithLifecycle`).
- **Modifier Ordering & Purity:** Pass `modifier: Modifier = Modifier` at the root of reusable components; apply layout/sizing/minimum-touch-target modifiers cleanly; avoid side effects during composition.
- **Performance & Recomposition Hygiene:** Defer animated/scroll state reads into Layout/Draw phases (`drawBehind`, `graphicsLayer { }`, lambda offsets), supply `key` and `contentType` in `LazyColumn`/`LazyRow` `items(...)`, and use `remember`/`derivedStateOf` intentionally.
- **Theme Token Discipline:** Read colors, shapes, and typography exclusively from `MaterialTheme` / `MaterialTheme.speakX` (`ui/theme/`)—zero raw hex literals in screens or components.

## 4. Pre-Delivery Verification Checklist
- [ ] Consistent custom vector iconography (zero emojis used as UI icons).
- [ ] Zero raw color literals outside `ui/theme/` and zero hardcoded radii in shared primitives.
- [ ] All contrast pairs verified (`>= 4.5:1` text, `>= 3.0:1` controls) in Light, Dark, and immersive Live Voice themes.
- [ ] All interactive controls enforce `>= 48.dp` touch targets and have `testTag` / accessibility semantics.
- [ ] Edge-to-edge safe areas, reduced motion, 200% font scaling, and `Lazy*` `contentType` declarations verified.
- [ ] `./gradlew :app:testDebugUnitTest` (filtered UI/theme audits) and `compile_applet` pass cleanly.
