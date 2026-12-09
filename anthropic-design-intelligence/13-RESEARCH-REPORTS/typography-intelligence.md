# Typography intelligence

## 1. Official type specification

| Role | Family | Fallback | Trigger | Confidence |
|---|---|---|---|---|
| Headings | **Poppins** | Arial | 24pt and larger | OFFICIAL |
| Body | **Lora** | Georgia | all body text | OFFICIAL |
| Monospace | — | — | — | **UNVERIFIED** (none specified) |

Source: `anthropics/skills/skills/brand-guidelines/SKILL.md`, Apache-2.0 (`SRC-005`).

The skill states the 24pt threshold twice, in two different sections — it is a real rule, not a
passing remark: *"Applies Poppins font to headings (24pt and larger)"* and *"Headings (24pt+):
Poppins font; Body text: Lora"*. *OFFICIAL.*

### Why this pairing works, on the evidence

Poppins is a **geometric sans** (near-circular bowls, single-storey `a`); Lora is a **humanist
serif** with brushed contrast. They are unmistakably distinct, which is the official requirement:
*"if two, make them clearly distinct"* (`frontend-design`). A geometric-sans + humanist-serif pair
also avoids the more common and more templated "grotesque + transitional serif" combination.

There is a practical benefit worth noting: Lora ships with a matching italic and a bold-italic, and
Poppins has a wide weight range. Both are variable-capable on modern web. *INFERRED.*

## 2. Licensing — verified, not assumed

I retrieved and read the licence headers:

| Asset | Licence | Evidence |
|---|---|---|
| `Lora-OFL.txt` | SIL Open Font License 1.1 — *"Copyright 2011 The Lora Project Authors (https://github.com/cyrealtype/Lora-Cyrillic), with Reserved Font Name 'Lora'"* | Fetched from `anthropics/skills` |
| Brand skill itself | Apache License 2.0 | `brand-guidelines/LICENSE.txt` |

**Practical consequence:** Poppins and Lora are OFL, so bundling them in an app is permitted
(including commercially), provided the OFL text ships and the Reserved Font Name is not reused for a
modified version. Poppins is likewise OFL via Google Fonts. *Verification: licence text read; the
Poppins OFL file was not independently fetched — see gap below.*

## 3. The 54 bundled fonts — and what they do *not* mean

`anthropics/skills/skills/canvas-design/canvas-fonts/` contains **54 TTF files across 29 families**,
each with an OFL text file. Enumerated:

ArsenalSC · BigShoulders (Bold, Regular) · Boldonse · BricolageGrotesque (Bold, Regular) ·
CrimsonPro (Bold, Italic, Regular) · DMMono · EricaOne · GeistMono (Bold, Regular) · Gloock ·
IBMPlexMono (Bold, Regular) · IBMPlexSerif (4 styles) · InstrumentSans (4) · InstrumentSerif (2) ·
Italiana · JetBrainsMono (Bold, Regular) · Jura (Light, Medium) · LibreBaskerville · Lora (4) ·
NationalPark (Bold, Regular) · NothingYouCouldDo · Outfit (Bold, Regular) · PixelifySans ·
PoiretOne · RedHatMono (Bold, Regular) · Silkscreen · SmoochSans · Tektur (Medium, Regular) ·
WorkSans (4) · YoungSerif

**Critical distinction:** these are the fonts Anthropic makes available to *generated artifacts* —
posters, PDFs, slides. Their presence is OFFICIAL; their use as **Claude's interface typefaces is
NOT implied and was not measured.** Reading this list as "Claude's font library" would be a
significant error.

Notably, Poppins is **not** in this bundled set even though the brand skill names it as the heading
face. That is a real inconsistency in Anthropic's own material: `brand-guidelines` says *"Fonts
should be pre-installed in your environment for best results"* while `canvas-design` ships 29
families that do not include the official heading font.

## 4. Type scale — INFERRED

No official scale is published. What is published is the 24pt heading threshold plus the editorial
rules below, so the scale is derived from those constraints rather than invented freely.

| Step | Size (pt) | Line height | Measure | Rationale |
|---|---|---|---|---|
| Display | 48 | 1.05 | ≤ 66ch | Above the 24pt heading rule; tight leading for display |
| H1 | 36 | 1.2 | ≤ 66ch | |
| H2 | 30 | 1.2 | ≤ 66ch | |
| H3 | 24 | 1.25 | — | **The official threshold** — smallest Poppins size |
| Body (serif) | 16 | **1.65** | ≤ 72ch | Official: serif gets more line-height *and* longer lines |
| Body (sans) | 16 | 1.5 | ≤ 66ch | |
| Small | 14 | 1.45 | — | |
| Caption | 12 | 1.4 | — | |

Two values come directly from quoted guidance rather than taste:

- **Serif body line-height > sans body line-height** — *"give serif body text slightly more
  line-height than a sans-serif."*
- **Serif measure > sans measure, both under 80ch** — *"Default to line lengths of less than 80
  characters. Serif typefaces can have slightly longer line lengths."*

The 1.65 vs 1.5 split and the 72ch vs 66ch split are concrete implementations of those two
sentences. *INFERRED but constrained by OFFICIAL text.*

## 5. Forbidden typographic treatments

Anthropic's design skill names three treatments as tells. These are prohibitions, not preferences:

1. Accenting a single word in a headline (italic, bold, or colour).
2. All-caps labels.
3. Unnecessary typographic labels above content (decorative eyebrows).

All three are common in generated UI. A brand-faithful implementation avoids them. *OFFICIAL.*

## 6. Gaps in this section

- **Poppins OFL text not independently fetched** (only Lora's was). Licence status is well-known but
  not verified in this session. Marked accordingly.
- **Production font stack unmeasured** (gap G7). Whether `claude.ai` actually renders Poppins/Lora is
  unknown; only *artifact generation* is specified.
- **No variable-font axis data** — the TTFs are static instances, so weight/width axes cannot be
  enumerated without parsing the binaries, which was out of scope.
- **No font-metrics specimen rendered** — no rendering environment, so no optical-size or
  baseline-alignment measurements.
