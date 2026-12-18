# Design Tokens Draft — "Platform Board" (`docs/design/tokens.md`)

> **STATUS: PHASE 0 DRAFT — AWAITING OWNER APPROVAL CHECKPOINT (Section 15.1)**
>
> **Important Reconciliation (`DEC-003`):** The currently compiled prototype in `app/` still uses the earlier Warm Editorial (`AlabasterCanvas` / `ClayTerracotta`) theme and Anthropic-inspired branding. Once you approve this Platform Board token draft and the placeholder brand direction, we will migrate `ui/theme/` and screens onto these tokens cleanly.

---

## 1. Pass 1 — Base Plan (Section 13.4)

### Design Concept
Inspired by Indian railway and transit information boards: bilingual, high-contrast, scannable at a glance in noisy environments, zero decorative clutter. One memorable anchor on the Voice screen (the large microphone control); everything around it stays quiet.

### Six Named Base Tokens
| Token Name | Hex | Role in Light Mode | Role in Dark Mode |
| --- | --- | --- | --- |
| **Night Ink** | `#111C2E` | Primary text, primary borders, dark surface cards | Elevated/dark container surface |
| **Dark Night** | `#0B1320` | — | Deep night background canvas |
| **Paper** | `#F4F6F8` | Light background canvas | Primary text (`text.primary`) |
| **Platform Amber** | `#F5B335` | Primary CTA fill, active task highlight, listening orb | Primary CTA fill, active task highlight |
| **Peacock** | `#0E7C7B` | Success, completion, mastered progress | Success / completion accent (see Pass 2 dark contrast fix) |
| **Rust** | `#B4432B` | Error, missed item, permission/mic alert | Error state (see Pass 2 dark contrast fix) |
| **Slate** | `#5B6B7F` | Secondary metadata & supporting labels | Secondary metadata (see Pass 2 dark contrast fix) |

*(Note: `#0B1320` is named `Dark Night` as the Section 13.4 dark-mode deep canvas alongside the six base tokens.)*

### Typography & Scale
- **Font Families:** `Noto Sans` (Latin) + `Noto Sans Devanagari` (Hindi) — matching x-height and stroke weights, to be tested together on real bilingual strings on low-end Android hardware in Phase 0/2.
- **Scale:** `14, 16, 18, 22, 28, 36 sp`
- **Line Height:** Minimum `1.5x` font size for Devanagari (e.g., `14sp -> 22sp`, `16sp -> 24sp`, `18sp -> 28sp`) so upper/lower matras and conjuncts never clip. Must scale cleanly to `200%` system font scale.

---

## 2. Pass 2 — Engineering & Accessibility Audit (WCAG 2.1 + Section 13.3)

### Verified Contrast Matrix (Computed via WCAG 2.1 Relative Luminance)

| Foreground -> Background | Computed Ratio | WCAG Result | Rule / Action |
| --- | --- | --- | --- |
| `Night Ink (#111C2E)` on `Paper (#F4F6F8)` | **15.77 : 1** | Pass AAA (text & UI) | Default light body text & headings |
| `Slate (#5B6B7F)` on `Paper (#F4F6F8)` | **5.03 : 1** | Pass AA (>= 4.5:1) | Safe for secondary body text on Paper |
| `Peacock (#0E7C7B)` on `Paper (#F4F6F8)` | **4.63 : 1** | Pass AA (>= 4.5:1) | Safe for success status text & icons on Paper |
| `Rust (#B4432B)` on `Paper (#F4F6F8)` | **5.13 : 1** | Pass AA (>= 4.5:1) | Safe for error text & icons on Paper |
| `Night Ink (#111C2E)` on `Platform Amber (#F5B335)` | **9.26 : 1** | Pass AAA (>= 7:1) | Primary CTA (`Start speaking`) & active pills |
| `Platform Amber (#F5B335)` on `Paper (#F4F6F8)` | **1.70 : 1** | **FAILS WCAG** | **NEVER** use Amber as text/icon directly on Paper. On Paper, use Amber only as a *filled container* with `Night Ink` content and a `Night Ink` (or high-contrast) 1dp border when boundary contrast is needed. |
| `Paper (#F4F6F8)` on `Dark Night (#0B1320)` | **17.18 : 1** | Pass AAA | Default dark-mode body text |
| `Platform Amber (#F5B335)` on `Dark Night (#0B1320)` | **10.09 : 1** | Pass AAA | Safe for dark-mode active accents & CTA fills |
| `White (#FFFFFF)` on `Peacock (#0E7C7B)` | **5.01 : 1** | Pass AA | Safe as filled success pill in both themes |
| `White (#FFFFFF)` on `Rust (#B4432B)` | **5.56 : 1** | Pass AA | Safe as filled error pill in both themes |
| `Peacock (#0E7C7B)` on `Dark Night (#0B1320)` | **3.71 : 1** | Large text/UI only (<4.5:1) | **Pass 2 Adjustment:** For dark-mode body text, add lightened semantic token `state.success.darkText` (e.g., `#36B5B4`, ~7.9:1 on `#0B1320`) or render as white-on-Peacock badge |
| `Rust (#B4432B)` on `Dark Night (#0B1320)` | **3.35 : 1** | Large text/UI only (<4.5:1) | **Pass 2 Adjustment:** For dark-mode body text, add lightened semantic token `state.error.darkText` (e.g., `#EB7A63`, ~6.1:1 on `#0B1320`) or render as white-on-Rust badge |
| `Slate (#5B6B7F)` on `Dark Night (#0B1320)` | **3.42 : 1** | **FAILS small body AA** | **Pass 2 Adjustment:** Dark-mode `text.secondary` must use a lightened cool-slate token (e.g., `#A4B2C4`, ~8.2:1 on `#0B1320`) rather than `#5B6B7F` |

### Semantic Token Map (Composable-Facing — Zero Raw Hex in UI)
- `surface.default` -> Light: `Paper #F4F6F8` / Dark: `Dark Night #0B1320`
- `surface.elevated` -> Light: `#FFFFFF` (with hairline divider) / Dark: `Night Ink #111C2E`
- `text.primary` -> Light: `Night Ink #111C2E` / Dark: `Paper #F4F6F8`
- `text.secondary` -> Light: `Slate #5B6B7F` / Dark: `#A4B2C4` *(proposed Pass 2 adjustment)*
- `action.primary.container` -> `Platform Amber #F5B335`
- `action.primary.content` -> `Night Ink #111C2E`
- `state.success` -> Light: `Peacock #0E7C7B` / Dark text: `#36B5B4` *(proposed Pass 2 adjustment)*
- `state.error` -> Light: `Rust #B4432B` / Dark text: `#EB7A63` *(proposed Pass 2 adjustment)*

### Section 13.3 Anti-Pattern Audit Checklist
- [x] Eliminates warm cream + terracotta palette (replaces current prototype theme once approved)
- [x] Eliminates Anthropic-inspired spark mark & typography references (`DEC-003`)
- [x] Replaces card grids with flat single-column board rows separated by 1dp dividers (not cards inside cards)
- [x] Removes tracked-out ALL-CAPS eyebrows, middle-dot concatenation, arbitrary `01/02/03` step numbers, trailing arrows on every CTA, and emoji icons
- [x] Sentence-case labels (`Start speaking`, `Save session`, `Try again`)
- [x] Color always paired with text or icon state (never color-only)
