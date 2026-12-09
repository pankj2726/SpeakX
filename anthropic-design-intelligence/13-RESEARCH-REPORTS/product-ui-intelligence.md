# Claude product UI — observed anatomy

**Scope and honesty:** this document records what is visible on **public marketing surfaces**
(`claude.com`, `anthropic.com`). The authenticated application at `claude.ai` — sidebar, composer,
artifact panel, message bubbles — was **not accessible** and is therefore **not described**. Every
section below states which surface it came from.

Evidence base: `SRC-003` (`claude.com/`) and `SRC-004` (`claude.com/product/overview`), both
accessed 2026-12-08.

---

## 1. What the marketing surfaces actually render

These pages are not screenshots of the app. They are **staged reproductions of the app's UI**, which
makes them useful for reading component anatomy but *not* proof of production behaviour. Classified
OBSERVED (as marketing artefacts), not OBSERVED (as software).

### 1.1 The "job ticket" chip wall — `SRC-004`

The product overview opens with a dense, irregular wall of task-name chips that scroll past:
"Campaign readout", "Call prep", "Audience intelligence", "QBR deck", "Earnings comps",
"CRM hygiene", "Month-end close", "JD check", "Budget reforecast", "Survey readout",
"Legal research drafting", "Merit analysis", "Deposition prep", "Action tracking",
"Contract redline", "Metrics dashboard", "Asset creation", "Feedback digest".

Anatomy observed:

- Two-across and three-across rows interleaved with small square images, producing a masonry-like
  irregularity rather than a uniform grid.
- Each chip is a short noun phrase in sentence case, no punctuation, no icons.
- Roughly half the tiles carry a photograph; the rest are pure text on tinted surface.

This is the visual argument for "Claude does work, not just chat" — and it is made almost entirely
with **text density and irregularity**, not with colour or illustration. *INFERRED.*

### 1.2 The conversation/result split — `SRC-004`

A toggle labelled **"1. The conversation"** / **"2. The result"** switches the same demo between a
prompt and its output.

- The two-state control is the only navigation device in that section.
- The state labels are *numbered*, and the content genuinely is a sequence (prompt → result), so
  the numbering is informative rather than decorative. *OBSERVED.*

### 1.3 The prompt block

Observed structure inside the demo conversation:

```
"After each of my meetings this week, read the transcript and pull out
 action items and owners. Post a running list to my team channel and
 remind owners two days before the next meeting if their item's still open."
```

- The user's prompt is set as a **quotation card** with an opening and closing quote glyph rendered
  above and below the text (`> "` ... `> ""` in the text extraction), not as a left rule.
- Directly beneath it sits a compact metadata row: **model name + effort level**, e.g. `Opus High`.
  This is a badge pair, not prose.
- Then a single line describing the model's *approach*, in present-participle form: "Splitting
  decisions from action items first". It is subordinate to the badge row and set quieter.

**The `Opus High` pattern is a notable design decision**: reasoning effort is surfaced at the point
of use as a two-word badge rather than buried in settings. *OBSERVED.*

### 1.4 Tool-use rows

Each tool call renders as one line with a leading integration mark (16–20px SVG), then a verb
phrase:

```
[Google Calendar mark] Check the week's meetings, next team sync Thursday
[Slack mark]           Post the running list to #product-team
```

Below the group: **"Now standing: after every meeting this week"** — a recurrence summary rendered
as a plain sentence, not a badge. *OBSERVED.*

Footer links pair the mark with a source label: `[Calendar] From Calendar`, `[Slack] From Slack`.
The pattern is `mark → "From X"`. *OBSERVED.*

### 1.5 Connector mark assets

The connector logos are served as individual SVGs from a stable path pattern:

```
https://claude.com/static/product-overview/marks/{google-calendar,slack,gmail,word,
  google-drive,excel,powerpoint,amplitude,bigquery}.svg
```

This is the closest thing to an **official icon inventory** that is publicly enumerable. It is a
set of *third-party* marks (Google, Microsoft, Slack, Amplitude) rendered by Anthropic — not
Anthropic's own iconography. Attribution and trademark obligations belong to those vendors.
*OBSERVED, `SRC-004`.*

### 1.6 The three-step explainer — `SRC-004`

```
01  Take tasks off your desk
02  Turn ideas into something real
03  Extend what you can do
```

- Two-digit zero-padded ordinals, small, above the heading.
- Heading in sentence case, serif display weight.
- Body: 1–2 sentences, second person, concrete verbs ("mine data, pull information together").
- Three steps only. No fourth "learn more" card. *OBSERVED.*

### 1.7 The role timeline — `SRC-004`

A horizontal time axis labelled `8AM / 12PM / 4PM` with per-role task cards ("For everyone",
"Marketing", "Sales", "Finance", "Human resources", "Legal", "Product"). Each card carries a
timestamp overline ("8:00 AM", "Product"), a heading, and a paragraph.

The axis is a **real sequence** (a working day), which is again why the linear device is justified.
*OBSERVED.*

---

## 2. Component inventory derived from these surfaces

| # | Component | Anatomy observed | States observed | Confidence |
|---|---|---|---|---|
| C1 | Task chip | text-only, sentence case, tinted surface, radius ~8–12px | default | OBSERVED |
| C2 | Media chip | square image + adjacent text | default | OBSERVED |
| C3 | Prompt quote card | paired quote glyphs, body text, no left rule | default | OBSERVED |
| C4 | Model+effort badge pair | two-word label, e.g. `Opus High` | default | OBSERVED |
| C5 | Reasoning aside | one line, present participle, quieter than body | default | OBSERVED |
| C6 | Tool row | 16–20px mark + verb phrase | default | OBSERVED |
| C7 | Recurrence summary | plain sentence, "Now standing: …" | default | OBSERVED |
| C8 | Source footer link | mark + "From X" | default | OBSERVED |
| C9 | Numbered step | zero-padded ordinal + heading + body | default | OBSERVED |
| C10 | Two-state content toggle | two numbered labels, e.g. `1. … / 2. …` | one active | OBSERVED |
| C11 | Pricing card | plan name, price, cadence, CTA, bulleted inclusions | default | OBSERVED |
| C12 | FAQ accordion | question, expanding answer | collapsed / expanded | OBSERVED |
| C13 | Sign-in group | primary OAuth button, "or" divider, secondary actions | default | OBSERVED |
| C14 | Announcement row | date, `New` badge, heading, summary, "View more" | default | OBSERVED |
| C15 | Benchmark table | row-group label + metric name + per-model cells with footnotes | default | OBSERVED |

**Not derivable:** hover, focus, active, disabled, loading and error states. Static page text
carries no state information, and none of these were interactively exercised. Any state matrix for
C1–C15 would be invention. *This is the largest single gap in the component work.*

---

## 3. The sign-in group (`SRC-003`) — the one place ordering is explicit

```
Continue with Google
─── or ───
Continue with email
Continue with SSO
```

- **Google is primary** and sits above the divider.
- Email and SSO are secondary, below it.
- Legal consent sits directly under, in smaller type, with inline policy links: "By continuing, you
  acknowledge Anthropic's Privacy Policy and agree to get occasional promotional emails and
  notifications."
- "Download desktop app" is a separate, unadorned text action.

The **single-OAuth-first** pattern is a deliberate reduction of the choice surface: one dominant
path, everything else demoted behind "or". *OBSERVED; the rationale is INFERRED.*

---

## 4. What cannot be said about the production app

Explicitly **not** documented here, because it was not observable:

- Sidebar structure, collapse behaviour, conversation history grouping.
- Composer anatomy: attachment button, model selector placement, send affordance, streaming
  indicator.
- Message bubbles: user vs assistant alignment, bubble radius, max-width, background treatment.
- Markdown rendering: heading scale, code block chrome, table borders, citation chips.
- Artifact panel: split ratio, resize handle, preview/code toggle.
- Projects: knowledge base UI, instructions field.
- Any motion at all — durations, easings, transitions.

A future pass with a logged-in session and browser DevTools would close all of these. Without CSS
access, **no pixel measurement in this repository is from the production app**.
