# Brand intelligence — Anthropic & Claude

**Status:** evidence-backed where cited; gaps declared, not filled with recall.
**Evidence classes used:** OFFICIAL · OBSERVED · MEASURED · INFERRED · UNVERIFIED (see `00-MISSION/methodology.md`).

---

## 1. The highest-confidence evidence in this corpus

Anthropic publishes a brand skill in its own repository, under Apache-2.0. It is the only place
the company states its palette and typefaces in machine-readable form:

| Token | Value | Role (Anthropic's own words) |
|---|---|---|
| Ink / Dark | `#141413` | "Primary text and dark backgrounds" |
| Light | `#FAF9F5` | "Light backgrounds and text on dark" |
| Mid Gray | `#B0AEA5` | "Secondary elements" |
| Light Gray | `#E8E6DC` | "Subtle backgrounds" |
| Orange | `#D97757` | "Primary accent" |
| Blue | `#6A9BCC` | "Secondary accent" |
| Green | `#788C5D` | "Tertiary accent" |

Typography, also official: **Poppins** for headings (with Arial fallback, applied at 24pt+),
**Lora** for body (with Georgia fallback). *Classification: OFFICIAL — `SRC-005`.*

A second official skill independently confirms the accent. `frontend-design` lists "a warm cream
background (near #F4F1EA) with a high-contrast serif display and a terracotta or warm-clay accent
(often near `#D97757` — Anthropic's own Claude-interaction accent)". Two independent official
documents agreeing on one hex is the strongest cross-check available here. *OFFICIAL — `SRC-006`.*

### What the palette actually says

The neutrals are not grey. Every one carries a **warm yellow cast**: hue 48–60°, saturation 2–33%.
`#FAF9F5` is 33% saturated at 97% lightness — a cream, not an off-white. The mid grey `#B0AEA5` sits
at hue 49. Even the near-black `#141413` is hue 60 with a whisper of warmth.

The accents occupy three well-separated hue zones — 15° (orange), 210° (blue), 85° (green) — roughly
120° apart. That is a deliberate triad, not an arbitrary set, and it explains the official
instruction to "cycle through orange, blue, and green accents" for non-text shapes. *MEASURED from
the published hex values; the triad observation is INFERRED.*

---

## 2. The finding that changes how the palette must be used

I computed the WCAG 2.x contrast ratio for every plausible pair. The headline result:

> **`#D97757` measures 2.96:1 on the `#FAF9F5` canvas.** It fails AA for normal text (4.5:1) and
> fails even the large-text threshold (3:1). White on `#D97757` is 3.12:1 — also a failure.

This is the single most consequential fact in the audit. The signature accent **cannot legally carry
text on the brand's own background**, and cannot host white text either. Anyone who reads "primary
accent" and assumes "use it for headings and button labels" ships an inaccessible product.

| Pair | Ratio | AA text | AA large | AAA |
|---|---|---|---|---|
| Ink on Canvas | **17.50** | PASS | PASS | PASS |
| Ink on Light Gray | **14.73** | PASS | PASS | PASS |
| Ink on Mid Gray | **8.29** | PASS | PASS | PASS |
| Mid Gray on Canvas | 2.11 | **FAIL** | FAIL | FAIL |
| Orange on Canvas | 2.96 | **FAIL** | **FAIL** | FAIL |
| White on Orange | 3.12 | **FAIL** | PASS | FAIL |
| Blue on Canvas | 2.78 | **FAIL** | FAIL | FAIL |
| Green on Canvas | 3.49 | **FAIL** | PASS | FAIL |
| Orange on Ink | 5.90 | PASS | PASS | FAIL |
| Blue on Ink | 6.30 | PASS | PASS | FAIL |
| Green on Ink | 5.01 | PASS | PASS | FAIL |

*Classification: MEASURED. The formula and script are in `03-DESIGN-TOKENS/compute_contrast.py`;
re-run it and you get these numbers.*

### The usage rule that follows

1. **Ink on Canvas is the workhorse.** 17.5:1 is an unusually high ratio and is why the brand reads
   as calm and editorial rather than grey and corporate.
2. **Accents are for fills, strokes, icons and large display type — never body copy or labels on
   light.** They are shape colours, exactly as the brand skill says: *"Non-text shapes use accent
   colors."*
3. **Mid Gray `#B0AEA5` is not a text colour on light.** At 2.11:1 it is a hairline/border/disabled
   token. Using it for "secondary text" — a very natural reading of "secondary elements" — is an
   accessibility bug. This is the trap the official wording invites.
4. **The accents work as text on Ink** (5.0–6.3:1). So the dark surface is where accent-coloured
   type is legitimate.

### Text-safe derivatives (MEASURED)

If a design genuinely needs orange/blue/green *text on the light canvas*, hue-preserving darkening
is required. These are computed by holding hue and saturation fixed and lowering lightness until
4.5:1 is reached:

| Official | Text-safe on Canvas | Ratio |
|---|---|---|
| `#D97757` | `#C0502B` | 4.51 |
| `#6A9BCC` | `#3C76B0` | 4.52 |
| `#788C5D` | `#677850` | 4.55 |

These are **derived, not official**. Present them as a compliance layer, never as Anthropic colours.

---

## 3. Brand architecture: Anthropic vs Claude

| Dimension | Anthropic (corporate) | Claude (product) | Evidence |
|---|---|---|---|
| Wordmark | "Anthropic" | "Claude" | OBSERVED on both sites |
| Palette | Same 7 tokens | Same 7 tokens | OFFICIAL (one skill serves both) |
| Type roles | Poppins / Lora | Same | OFFICIAL |
| Tone | Institutional, research-led ("AI research and products that put safety at the frontier") | Second person, task-oriented ("Question what's next", "Give Claude more", "Hand Claude a task, not just a question") | OBSERVED, `SRC-001/003/004` |

**There is no separate Claude palette.** The product does not get its own colour system; it
inherits the corporate one. The differentiation is copy and information architecture, not colour.
*INFERRED from the above, high confidence.*

### Editorial voice, observed

The marketing copy follows rules that are also written down in `frontend-design`:

- Sentence case, no title case. "Give Claude more." / "Hand Claude a task, not just a question."
- Active voice, concrete verbs. "Try Claude", "Get API access", "Download desktop app".
- Numbers as structure, not decoration — and only where content is genuinely a sequence: the
  product overview numbers "01 / 02 / 03" a three-step explainer and "1. The conversation /
  2. The result" a two-state toggle. The home page indexes its card grid "01 / 04". *OBSERVED.*

That last point matters because the same skill explicitly warns that numbered markers are only
appropriate "if the content actually is a sequence". Anthropic's own site follows its own rule.

---

## 4. Where the evidence stops

- **No logo geometry.** I could not retrieve a single SVG (fetch returned HTTP 500). No viewBox, no
  path data, no clear-space ratio, no construction grid. Any claim about the mark's geometry would
  be fabricated.
- **No official brand guideline PDF.** The only official specification is the SKILL.md above.
- **No historical record.** The archive is unreachable, so brand evolution is unaddressed rather
  than guessed at.
- **Fonts used in the actual Claude UI are unknown.** Poppins/Lora are specified for generated
  artifacts. The production web app's font stack is unmeasured — see `07-TYPOGRAPHY/`.

*Full access limitation list: `14-MANIFESTS/access-limitations.json`.*
