# Anthropic & Claude — Visual Design Intelligence

A source-verified research corpus on Anthropic's visual identity and Claude's public interfaces,
built for **implementation**, not inspiration.

> **This is an independent reconstruction.** It is not Anthropic's design system, is not endorsed by
> Anthropic, and must not be presented as official. The names "Anthropic" and "Claude" are
> trademarks of Anthropic PBC and are not licensed by the Apache-2.0 grant that covers the source
> material quoted here. See `14-MANIFESTS/licenses.json`.

---

## Read this first

Six documents carry almost all the value. The rest is structured scaffolding for future passes.

| # | Document | Why |
|---|---|---|
| 1 | [`13-RESEARCH-REPORTS/brand-intelligence.md`](13-RESEARCH-REPORTS/brand-intelligence.md) | The official palette, plus the **measured** finding that the accent cannot carry text |
| 2 | [`13-RESEARCH-REPORTS/design-philosophy.md`](13-RESEARCH-REPORTS/design-philosophy.md) | Anthropic's own design doctrine, quoted — including why imitating it is discouraged |
| 3 | [`13-RESEARCH-REPORTS/product-ui-intelligence.md`](13-RESEARCH-REPORTS/product-ui-intelligence.md) | 15 observed components from the marketing surfaces |
| 4 | [`03-DESIGN-TOKENS/design-tokens.css`](03-DESIGN-TOKENS/design-tokens.css) | 72 implementable custom properties, evidence-classed per group |
| 5 | [`00-MISSION/research-gaps.md`](00-MISSION/research-gaps.md) | **What this corpus cannot tell you** — read before trusting any number |
| 6 | [`90-APPLIED-TO-SPEAKX/anthropic-to-speakx.md`](90-APPLIED-TO-SPEAKX/anthropic-to-speakx.md) | What it means for this repository specifically |

---

## The three-sentence summary

Anthropic publishes seven colours (`#141413` ink, `#FAF9F5` canvas, three warm greys, and orange
`#D97757` / blue `#6A9BCC` / green `#788C5D`) and a Poppins + Lora type pairing, under a permissive
licence. Its signature orange measures **2.96:1** on its own canvas, so the accents are shape
colours — never text on light. Its design doctrine is documented and explicitly warns that imitating
Anthropic's own look reads as AI-generated, which means the *method* is the transferable asset.

## Evidence discipline

Every claim is classed:

- **OFFICIAL** — published by Anthropic, quoted verbatim (`SRC-005`–`SRC-008`, Apache-2.0)
- **OBSERVED** — visible on an accessible public page, cited with URL + date
- **MEASURED** — computed by a reproducible method (`03-DESIGN-TOKENS/compute_contrast.py`)
- **INFERRED** — a defensible choice, *not* an Anthropic specification
- **UNVERIFIED** — a lead needing more work

No INFERRED value is ever presented as a specification. `design-tokens.json` carries a
`_confidence` field on every group.

## Reproduce the numbers

```bash
cd 03-DESIGN-TOKENS && python3 compute_contrast.py
```

Prints the full palette in HEX/RGB/HSL and a 13-pair WCAG contrast matrix. The `2.96:1` result is
the whole argument in one line of output.

## Directory map

```
00-MISSION/              methodology, research gaps (READ THE GAPS)
01-OFFICIAL-BRAND/       palette, typography, wordmark notes
02-CLAUDE-PRODUCT-UI/    observed surfaces; screenshots/ is EMPTY on purpose
03-DESIGN-TOKENS/        design-tokens.json + .css + the contrast script
04-COMPONENT-LIBRARY/    15-component catalog
05-ARTWORK-AND-ILLUSTRATIONS/   observed subjects only — no assets acquired
06-VECTORS-AND-ICONOGRAPHY/     enumerable mark paths only
07-TYPOGRAPHY/           font families + licensing
08-MOTION-AND-INTERACTIONS/     policy OFFICIAL, timings INFERRED
09-RESPONSIVE-DESIGN/    breakpoint guidance
10-THIRD-PARTY-RESOURCES/        supplementary libraries (not Anthropic)
11-ENGINEERING/          CSS token implementation
12-HISTORICAL-RESEARCH/  EMPTY — archive unreachable, recall is not evidence
13-RESEARCH-REPORTS/     the reports
14-MANIFESTS/            source registry, asset URLs, licences, access limits
90-APPLIED-TO-SPEAKX/    the part that changes this repo
```

## Status

**6 deliverables complete, 6 partial, 4 not producible in this environment, 1 is the report itself.**

The partials are all downstream of one constraint: `claude.ai` requires authentication, and direct
CSS/asset retrieval was blocked. No pixel measurement in this corpus comes from the production app,
and none is claimed to.
