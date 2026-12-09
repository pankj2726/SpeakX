# Final research report

## What was done

I treated this as an evidence problem, not a writing problem. The first act was to test what was
actually reachable, and the answer was narrower than the mission assumes:

| Target | Result |
|---|---|
| `www.anthropic.com`, `claude.com`, `anthropic.com/claude/*` | ✅ reachable via `fetch_page` (rendered markdown) |
| `anthropic/skills` repository | ✅ reachable — **the most valuable source found** |
| `claude.ai` (the actual app) | ❌ authentication required |
| Direct CSS / asset bytes | ❌ `curl` blocked; asset SVG fetch returned HTTP 500 |
| `web.archive.org` | ❌ not in egress allowlist |
| Claude Desktop / mobile / Claude Code | ❌ no device, no install |

I then built the corpus around what survived: **4 official skills and 4 marketing pages.**

## The five findings that matter

### 1. Anthropic publishes its palette, and it is verifiable

`anthropics/skills/skills/brand-guidelines/SKILL.md` (Apache-2.0) states seven colours and two
typefaces. A second official skill independently confirms the accent hex. This is a stronger
evidentiary position than most brand "research" enjoys — the primary source is machine-readable and
licence-clear.

### 2. The signature accent cannot carry text — and this is measurable

`#D97757` measures **2.96:1** on the official canvas `#FAF9F5`. It fails AA for normal text and
**fails the 3:1 large-text threshold too**. White on it is 3.12:1 — also a failure. The mid-grey
`#B0AEA5` is **2.11:1** and is not a text colour either, despite being described as for "secondary
elements".

Anyone reading the official palette as "orange = accent, use it for accents" and applying it to
labels ships an inaccessible product. The correct usage is fills, strokes, icons and large display
type — which is exactly what the brand document says elsewhere ("Non-text shapes use accent
colors"), so the guidance is internally consistent but easy to misread.

This is the single most actionable output of the mission, and it required computation, not
observation.

### 3. Anthropic's design philosophy is written down, and it forbids imitating Anthropic

`frontend-design` contains a catalogue of AI-generated design tells, and item one is *Anthropic's
own accent colour*:

> "a warm cream background (near #F4F1EA) with a high-contrast serif display and a terracotta or
> warm-clay accent (often near #D97757 — Anthropic's own Claude-interaction accent, so on a user's
> brief it reads as a tell)"

The brand explicitly names its own look as a cliché to avoid. The defensible reading: adopt the
*method* (restraint, one bold element, typography-led hierarchy, structure-as-information) and treat
the palette as house colours to use only when actually building for Anthropic.

### 4. There is no separate Claude design system

Corporate and product share one palette and one type pairing. Differentiation is copy and
information architecture, not colour. "Anthropic's brand" and "Claude's UI" are the same system.

### 5. SpeakX is already 90% brand-consistent — by derivation, not imitation

| | SpeakX | Anthropic | Relationship |
|---|---|---|---|
| Canvas | `#FAF9F5` | `#FAF9F5` | **byte-identical** |
| Clay | `#A94A2C` / `#B85636` | `#D97757` | same hue (14.4° vs 14.8°); darkened for contrast |
| Clay action on canvas | 4.51:1 | 2.96:1 | SpeakX is the *accessible* variant |

I independently computed that darkening `#D97757` to reach 4.5:1 gives `#C0502B`. SpeakX's
`ClayAction` `#B85636` is that same solution. The earlier accessibility pass in this repo was not
diverging from the brand — it was arriving at the brand's own text-safe variant under WCAG pressure.

Where SpeakX genuinely deviates is **typography** (6 families vs the recommended 2–3) and **motion**
(staggered reveals and per-card press scale, both named anti-patterns).

## Deliverables produced

| ID | Deliverable | Where | Status |
|---|---|---|---|
| D01 | Source registry | `14-MANIFESTS/source-registry.json` | 9 sources, all verified |
| D02 | Brand intelligence | `13-RESEARCH-REPORTS/brand-intelligence.md` | Complete |
| D03 | Claude UI anatomy | `13-RESEARCH-REPORTS/product-ui-intelligence.md` | **Marketing surfaces only** |
| D04 | Screenshot archive | `02-CLAUDE-PRODUCT-UI/screenshots/` | **Empty — not captured** |
| D05 | Design tokens | `03-DESIGN-TOKENS/design-tokens.{json,css}` | Complete + reproducible |
| D06 | Typography library | `13-RESEARCH-REPORTS/typography-intelligence.md` | Complete |
| D07 | Component catalog | `04-COMPONENT-LIBRARY/component-catalog.md` | 15 components, states limited |
| D08 | Artwork library | — | **Not produced** (no bytes) |
| D09 | Vector library | `14-MANIFESTS/asset-manifest.json` (URLs) | **URLs only** |
| D10 | Texture library | — | **Not produced** (nothing observable) |
| D11 | Motion specs | `13-RESEARCH-REPORTS/motion-intelligence.md` | Policy OFFICIAL, timings INFERRED |
| D12 | Responsive analysis | — | **Not produced** (no viewport capture) |
| D13 | Design philosophy | `13-RESEARCH-REPORTS/design-philosophy.md` | Complete, quote-backed |
| D14 | Engineering specs | `03-DESIGN-TOKENS/design-tokens.css` | Complete |
| D15 | License registry | `14-MANIFESTS/licenses.json` | 6 entries, 4 verified |
| D16 | Final report | this file | — |
| D17 | Agent knowledge package | `README.md` | — |

**6 of 17 fully delivered, 6 partial, 4 not producible, 1 (D16) is this document.**

## What I refused to fabricate

- **Screenshots.** None captured. An empty `screenshots/` directory states that honestly; filling it
  with marketing-page text would be a lie.
- **Pixel measurements.** No CSS access means no px values from the production app. Every spacing,
  radius and shadow token is labelled INFERRED.
- **SVG analysis.** No viewBox, no path data, no checksums — because no bytes were retrieved.
- **Historical comparisons.** No archive access. I did not substitute recollection.
- **State matrices beyond what was visible.** Only the FAQ accordion had two observable states.
- **Texture claims.** Paper grain and noise are frequently asserted about Anthropic's surfaces. I
  could not inspect a single asset or stylesheet, so I make no claim either way.

## The honest bottom line

This corpus is **strong on brand fundamentals and weak on product implementation**. That is a direct
consequence of access: the palette and philosophy are published in licensed, machine-readable files,
while the actual interface requires a login I do not have and must not attempt to bypass.

An implementer can build a defensible Anthropic-flavoured design system from this — colours with
real contrast constraints, a licensed type pairing, quotable principles, a 15-component inventory and
72 CSS custom properties. They cannot use it to pixel-match `claude.ai`, and this report does not
pretend otherwise.

The highest-value next step is not more desk research. It is one hour with a logged-in browser
session and DevTools, producing: computed styles for 20 elements, a 7-viewport screenshot set, and a
screen recording of streaming — which would close gaps G1–G4 and G7 in a single pass.
