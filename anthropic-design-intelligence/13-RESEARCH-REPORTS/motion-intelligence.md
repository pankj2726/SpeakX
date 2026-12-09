# Motion intelligence

**Honest scope:** no motion was observed. Static page text carries no timing, no easing, no
transition data. This document therefore contains (a) Anthropic's *published* motion policy, which is
quotable and specific, and (b) clearly-labelled inferences for implementation. **No duration or
easing below is measured from Claude.**

## 1. Published motion policy — OFFICIAL

From `frontend-design` (`SRC-006`), the only direct statement of motion intent:

> "Use **non-user-triggered motion sparingly and deliberately**, only to draw attention. A single
> orchestrated moment — one page-load sequence or one reveal — lands better than scattered effects;
> **fade-and-slide-up entrances on each section and hover transitions on every card are the generic
> default and read as AI-generated**. Motion that answers a person's action (opening, expanding,
> confirming) is welcome when it shows what changed."

Three operative rules:

1. **One orchestrated moment per view.** Not a queue of independently staggered reveals.
2. **No universal hover/press animation.** Animating every card is a named anti-pattern.
3. **Action-responsive motion is welcome.** Opening, expanding, confirming — anything that shows
   what changed.

Also from the same skill: *"responsive down to mobile, visible keyboard focus, reduced motion
respected, visually accessible"* — reduced-motion support is stated as a quality floor, not a
feature. *OFFICIAL.*

## 2. Classification of motion by function

| Motion | Function | Anthropic policy | SpeakX status |
|---|---|---|---|
| Section fade-slide-up on scroll | decorative, non-user-triggered | **discouraged** (named tell) | present (`EditorialReveal`) |
| Card hover/press scale | decorative | **discouraged** ("every card") | present (`pressScale`) |
| Expand / collapse | answers action | welcome | present |
| Card flip (SRS reveal) | answers action, shows what changed | welcome | present |
| Streaming text | answers action, progressive feedback | welcome | present |
| Modal / sheet entrance | answers action | welcome | present |
| Loading shimmer | state indication | neutral | present |
| Page-load reveal (once) | orchestrated moment | **welcome** — explicitly named | partially |

**Read this table as the practical output of the motion research.** It converts a policy statement
into a per-pattern verdict, which is what an implementer needs.

## 3. Implementation guidance — INFERRED, not measured

Since no real durations were observable, these are defensible defaults constrained by the policy
above, not observations:

| Transition | Duration | Easing | Note |
|---|---|---|---|
| Expand / collapse | 200–260 ms | `FastOutSlowIn` | Matches existing SpeakX usage |
| Modal entrance | 220–300 ms | `tween` + slight overshoot | |
| Content cross-fade | 200 ms | linear | |
| Press feedback | 90–120 ms | `LinearEasing` | Must feel instant |
| Page-load sequence | 400–600 ms total, **single** orchestration | ease-out | Keep under 600 ms |

Spring over tween where the interaction is physical and interruptible (drag, flip, orb). SpeakX
already uses `spring(stiffness = 260f)` for the progress bar and
`spring(dampingRatio = 0.82f, stiffness = StiffnessMediumLow)` for the SRS flip — both are
appropriate and need no change. *INFERRED.*

## 4. Reduced motion

Official position: respect it, as a floor. SpeakX already implements `prefersReducedMotion()` reading
`LocalAccessibilityManager.isReduceMotionEnabled`, and freezes the orb and shimmer under it. This
satisfies the published requirement and exceeds what the public Anthropic material demonstrates.

## 5. Gaps

- **Zero measured timings.** No recording, no DevTools session. Every number in §3 is a choice.
- **Streaming cadence unknown** — token-by-token vs chunked, and any cursor treatment.
- **No easing curves captured.** CSS cubic-béziers on `claude.com` were not retrievable.
- **Cross-platform motion differences unmeasured** (gap G5).
