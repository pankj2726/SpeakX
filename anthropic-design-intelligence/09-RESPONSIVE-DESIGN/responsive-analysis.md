# Responsive design

## Status: no viewport captures were possible

No screenshots at any viewport, so no breakpoint was observed, no reflow behaviour documented, and no
mobile/desktop comparison made from evidence. Gap **G1/G2**.

## What can be said

**Claude's own breakpoints are unknown** — they live in stylesheets that were not retrievable. Any
specific px value attributed to `claude.ai` would be fabricated.

## Recommended breakpoints for an Anthropic-flavoured system — INFERRED

These are the **Material 3 window size classes**, chosen because the consuming app (SpeakX) is
Android/Compose where they are the platform convention, not because they are Anthropic's:

| Class | Width | Navigation | Content |
|---|---|---|---|
| Compact | `< 600` | bottom bar | single column, full-bleed |
| Medium | `600–839` | navigation rail | content capped ~600–680 |
| Expanded | `840–1199` | rail | optional two-pane |
| Large | `≥ 1200` | rail | two-pane + max-width clamp |

Material 3 guidance on reading width, quoted from `material3-guidelines`:
*"cap line length (~600–840dp content width) on wide windows instead of stretching"* — consistent
with Anthropic's own measure rule (< 80ch).

## Measured constraint that survives every viewport

Regardless of width, the accent-contrast rule holds: `#D97757` is 2.96:1 on canvas at every screen
size. Responsive layout cannot rescue an inaccessible colour. See
`13-RESEARCH-REPORTS/brand-intelligence.md` §2.
