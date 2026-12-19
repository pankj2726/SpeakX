---
name: "appllama-app-design"
source: "https://github.com/Appllama/appllama-skills"
description: >-
  Companion knowledge base for SpeakX's upcoming UI Design Update (DEC-011), adapting
  appllama-usage and appllama-app-design-skill ("Native Fidelity") to native Android,
  Material 3, and Jetpack Compose alongside ui-ux-pro-max.
---

# Appllama Mobile App Design — Android / Jetpack Compose Adaptation

> **Source:** `https://github.com/Appllama/appllama-skills` (`appllama-usage` + `appllama-app-design-skill`), adapted from its React Native / Expo / Apple HIG origin into native **Android Material Design 3 + Jetpack Compose** standards for SpeakX.

## 1. Research-First Pattern Study (`appllama-usage` Principle)
- **Study Real Top-Tier Mobile Flows Before Redesigning:** Before altering a flow (Auth, Onboarding, Home Dashboard, Lesson/Story Studio, Live Voice Call, Arcade, Profile/Paywall), benchmark proven mobile language-learning and voice-companion patterns:
  - *Onboarding:* Progressive micro-commitments (name/level/goal/voice) with clear step progress, instant voice auditioning, and zero early dead-ends.
  - *Home / Daily Hub:* One unmistakable above-the-fold primary CTA paired with a compact 2–3 metric progress summary rather than competing card grids.
  - *Focused Session & Voice Overlays:* Full-focus modal spaces that remove bottom navigation distraction, show live listening/speaking state cleanly, and give an obvious, safe exit control.
  - *Profile & Upgrade Surfaces:* Honest placement of preferences, saved vocabulary, privacy controls (DPDPA), and Play-verified Plus status (never shown to under-18 learners).

## 2. Native Fidelity & Navigation Laws (`appllama-app-design-skill` Principle)
- **Authentic Android Platform Fidelity:** Embrace Material Design 3 semantics, `enableEdgeToEdge()`, system Predictive Back / `BackHandler` behavior on overlays and secondary panes, `WindowInsets` (`statusBars`, `navigationBars`, `ime`), and adaptive breakpoints (`Compact < 600.dp` bottom bar vs `Medium/Expanded >= 600.dp` `NavigationRail`). Never imitate iOS-only chrome or custom fake gesture handles where Android conventions belong.
- **Strict Navigation & Flow Isolation:**
  - *One-way doors:* Auth and Onboarding must not expose misleading top-bar back actions to exit into broken states; within multi-step onboarding, back moves strictly step-by-step.
  - *Top-level tabs vs focused overlays:* Reserve bottom bar / rail strictly for the 5 primary tabs (`Home`, `Learn`, `Speak`, `Practice`, `Profile`). Immersive Live Voice calls, Lessons, SRS Review, and Placement Tests run as dedicated full-screen overlays with clean dismissal/back handling.
- **Concentric Geometry & Honest Surfaces:** Nest radii consistently (`innerRadiusFor(outer, padding)`), avoid nested bordered cards inside bordered cards, and preserve clear separation between canvas, raised cards, inset wells, decorative hairlines, and high-contrast interactive borders (`>= 3.0:1`).

## 3. Physics-Driven Motion & Anti-Slop Discipline
- **Responsive, 60fps UI-Thread Motion:** Use tuned `spring()` / `FastOutSlowInEasing` transitions (`<= 260ms` for enters, `<= 160ms` for exits, `Duration.PRESS` for tap feedback), defer animated reads to `graphicsLayer` / `drawBehind`, and collapse motion to instant state changes whenever `prefersReducedMotion()` is active.
- **Ruthless De-Cluttering & Original Brand Identity:**
  - Eliminate overlapping/duplicate UI primitive layers so every screen uses one cohesive design-system component family.
  - Remove non-original or legacy third-party-derived brand emblems (such as `AnthropicSparkMark`), generic AI gradients, filler badges, and redundant decorative chrome.
  - Ensure every visible toggle, chip, and button maps to real persisted state or real backend/AI behavior.

## 4. Verification Loop
- Verify every visual and structural change against:
  1. Static/JVM design & WCAG contrast audits (`SourceAuditTest`, `ContrastAuditTest`, `TokenRolesTest`, `DesignSystemTest`).
  2. Robolectric Compose UI semantics, touch-target (`>= 48.dp`), `testTag`, and 200% font-scale checks.
  3. Full `:app` compilation (`compile_applet`) and release verification build (`lintVitalRelease` / `assembleQaRelease`).
