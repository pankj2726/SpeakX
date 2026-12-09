# Component catalog

**Evidence class for every row: OBSERVED on public marketing surfaces** (`SRC-003`, `SRC-004`).
These are components Anthropic *renders on its site*, including staged reproductions of the app.
They are **not** verified production app components — the authenticated UI was not accessible.

**State coverage is the honest limitation:** only `default` and, for the accordion, `collapsed /
expanded` were observable. Hover, focus, active, disabled, loading, error and success states were
**not** observable on static pages. Any state matrix beyond that would be fabricated, so the
`States` column records only what was seen. Interaction specifications for unobserved states are
marked INFERRED and collected at the bottom.

---

## C1 · Task chip

| Property | Value |
|---|---|
| Anatomy | single-line noun phrase, sentence case, no icon, no punctuation |
| Surface | tinted, low-contrast background |
| Radius | visually ~8–12px [INFERRED — not measurable] |
| Density | many per viewport; irregular row arrangement |
| Examples | "Call prep", "QBR deck", "Month-end close", "Contract redline" |
| States observed | default |

**Design note:** the chip wall derives its effect from *quantity and irregularity*, not styling. It
is the page's single bold element — consistent with "spend your boldness in one place".

## C2 · Media chip
Square image + adjacent text label in the same tile family as C1. Roughly half the tiles carry
photography, creating a rhythm that avoids a uniform grid. States: default.

## C3 · Prompt quote card
| Property | Value |
|---|---|
| Anatomy | paired quote glyph above and below the text block; no left rule; no bubble background |
| Typography | body serif, measure well under 80ch |
| States | default |

Quotation marks as *framing glyphs* rather than a bubble is a distinctive choice — it reads as a
pulled quote from an essay, not as a chat message.

## C4 · Model + effort badge pair
| Property | Value |
|---|---|
| Anatomy | two adjacent words: model family + effort level, e.g. `Opus` `High` |
| Placement | directly beneath the prompt card, above the tool rows |
| Typography | small, label scale |
| States | default |

**This is the most interesting component in the corpus.** Reasoning effort is surfaced at the point
of use as a two-word badge instead of hiding in a settings panel. It makes an otherwise invisible
compute decision legible in one glance.

## C5 · Reasoning aside
One line, present-participle, quieter weight than body: *"Splitting decisions from action items
first"*. It describes the model's plan before the work. States: default.

## C6 · Tool-use row
| Property | Value |
|---|---|
| Anatomy | 16–20px integration mark + verb phrase |
| Mark source | `claude.com/static/product-overview/marks/*.svg` |
| Examples | `[Slack] Post the running list to #product-team` |
| Grouping | consecutive rows share a vertical rhythm; no card wrapper |
| States | default |

No borders, no card, no background — the rows are separated by whitespace alone. Structurally the
opposite of the "SaaS-card kit" the design skill warns against.

## C7 · Recurrence summary
Plain sentence beneath a tool group: *"Now standing: after every meeting this week"*. Rendered as
prose, not a badge or pill. States: default.

## C8 · Source footer link
`[mark] From X` — a 16px integration mark plus "From " + service name. Paired links appear inline
for multi-service tasks. States: default (link).

## C9 · Numbered step
| Property | Value |
|---|---|
| Anatomy | zero-padded two-digit ordinal, heading, 1–2 sentence body |
| Numbering | `01`, `02`, `03` |
| Justified? | **Yes** — three sequential stages |
| States | default |

## C10 · Two-state content toggle
Two labelled states, numbered: `1. The conversation` / `2. The result`. One active. This is the
only navigation device in its section. States observed: one-active.

## C11 · Pricing card
Plan name · price · cadence note · CTA · bulleted inclusions. Four tiers (Free/Pro/Max/Ultra) plus
Team/Enterprise behind a segmented switch. Footnote markers (`*`, `‡`) tie prices to qualifying
prose. States: default.

## C12 · FAQ accordion
| Property | Value |
|---|---|
| Anatomy | question row, expanding answer |
| States observed | **collapsed, expanded** |
| Content | every answer ends with a link to deeper documentation |

The only component in the corpus with more than one observable state.

## C13 · Sign-in group
```
[ Continue with Google ]     ← primary, filled
─────────── or ───────────
  Continue with email        ← secondary
  Continue with SSO          ← secondary
```
Legal consent in smaller type beneath, with inline policy links. States: default.

## C14 · Announcement row
Date · optional `New` badge · heading · summary · "View more". Badge is a single short word, not an
all-caps eyebrow. States: default.

## C15 · Benchmark table
Row-group label + metric name in the first column, then one cell per model. Cells carry both a
percentage and a qualifier (`Xhigh effort`, `without safeguards`). Footnotes below. States: default.

---

## Interaction specifications — INFERRED

For states that were not observable, here is what the *published philosophy* implies rather than
what was seen. Treat as guidance, not evidence.

| Component | Hover | Focus | Active | Disabled | Loading |
|---|---|---|---|---|---|
| C1/C2 chip | subtle surface shift only — **no lift, no scale** (skill forbids per-card animation) | 2px visible ring, offset | no scale | reduced-contrast text, no surface change | n/a |
| C3 quote card | none | ring | none | n/a | n/a |
| C10 toggle | state label underline/weight shift | ring | none | — | — |
| C11 pricing CTA | surface darken ≤6% | ring | 1px inset | 40% opacity | spinner in-place, label retained |
| C12 accordion | chevron rotate 180° over `--motion-base` | ring; `aria-expanded` | — | — | — |
| C13 sign-in | surface darken | ring | press feedback ≤120ms | — | button keeps width, swaps to spinner |

**Rule applied throughout:** motion only where it answers an action (C12 expand, C13 press). No
hover transitions on C1/C2/C11 cards beyond a colour shift, per the quoted policy.

## Components deliberately absent

Buttons (generic), inputs, textareas, search, file pickers, toasts, tooltips, dropdowns, tabs,
modals, drawers, progress bars, skeletons, empty states — none appear in a form where their anatomy
could be read from the retrieved text. Listed as gaps rather than invented.
