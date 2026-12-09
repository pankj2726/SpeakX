# Design philosophy — what Anthropic's own guidance reveals

Unlike most brand-philosophy reconstructions, this one rests on **published text**, not inference.
Anthropic ships two design skills (`frontend-design`, `canvas-design`) that state its aesthetic
position directly. They are Apache-2.0 and quotable.

---

## 1. The core position: restraint as the quality signal

From `frontend-design` (OFFICIAL, `SRC-006`):

> "**Spend your boldness in one place.** Let one element be the memorable thing, keep everything
> around it quiet and disciplined, and cut any decoration that does not serve the brief."

> "Consider Chanel's advice: before leaving the house, take a look in the mirror and remove one
> accessory."

This is the organizing principle, and it explains the observed surfaces. The `claude.com` product
page runs ~15 components deep with exactly one loud element per section — the chip wall, then a
toggle, then a timeline. Nothing competes. *OBSERVED + OFFICIAL.*

## 2. Motion: answer actions, do not perform

> "Use **non-user-triggered motion sparingly and deliberately**, only to draw attention. A single
> orchestrated moment — one page-load sequence or one reveal — lands better than scattered effects;
> **fade-and-slide-up entrances on each section and hover transitions on every card are the generic
> default and read as AI-generated**. Motion that answers a person's action (opening, expanding,
> confirming) is welcome when it shows what changed."

This is a rare, unambiguous statement of motion policy, and it is *negative* — it forbids a
specific, extremely common pattern (staggered fade-slide-up per section; universal card hover lift).
Any implementation claiming to be "Anthropic-like" while animating every card on hover is
contradicting published Anthropic guidance. *OFFICIAL.*

## 3. Typography as the personality carrier

> "**Typography carries the personality of the page.** You don't need a different typeface for
> display or headline text and body content: use one family or two, and if two, make them clearly
> distinct."

> "Default to line lengths of less than 80 characters. **Serif typefaces can have slightly longer
> line lengths; give serif body text slightly more line-height than a sans-serif.**"

The brand pairing (Poppins + Lora) is exactly this: two families, clearly distinct (geometric sans
vs humanist serif), not four. The line-length and line-height rules are directly actionable and are
encoded as values in `03-DESIGN-TOKENS/design-tokens.json`. *OFFICIAL.*

### Three typographic "tells" Anthropic explicitly forbids

> - "Accenting just a single word or phrase in a headline, like putting one word in italic/bold or a
>   different color."
> - "Using all caps for labels."
> - "Adding unnecessary typographic labels above content."

Note the third: it forbids the *decorative eyebrow*. Anthropic's own site **does** use overlines
("8:00 AM", "Product") — but only where they carry real information (a time, a role). The rule is
against labels that label nothing. *OFFICIAL rule; OBSERVED compliance.*

## 4. Structure must encode information

> "Visual structure is information. Structural devices like outlines, borders, numbering, eyebrows,
> dividers, labels, etc., **encode useful information about the content rather than decorate it**.
> Many generic designs use numbered markers (01 / 02 / 03), but that's only appropriate if the
> content actually is a sequence."

And the site follows it: `01/02/03` appears on a genuine three-step explainer, `1./2.` on a genuine
prompt→result sequence, `8AM/12PM/4PM` on a genuine workday timeline, and the home page's `01 / 04`
indexes a real four-card carousel. *OFFICIAL + OBSERVED.*

## 5. Colour philosophy: warm neutrals over grey

The palette makes the argument numerically. Neutrals at hue 48–60° with 2–33% saturation:

| Token | HSL | Effect |
|---|---|---|
| `#FAF9F5` | 48°, 33%, 97% | cream, not white |
| `#E8E6DC` | 50°, 21%, 89% | warm stone |
| `#B0AEA5` | 49°, 7%, 67% | warm grey |
| `#141413` | 60°, 3%, 8% | warm near-black |

Zero true blacks, zero true whites, zero cool greys. Combined with Ink-on-Canvas at 17.5:1, the
result is high legibility *without* the clinical feel of #000 on #FFF. *MEASURED; the perceptual
reading is INFERRED.*

## 6. Copy is design material

> "Words appear in a design for one reason: to make it easier to understand and use. They are design
> content, not decoration."

> "Use active voice as default. A CTA says exactly what happens when it is used: 'Save changes,' not
> 'Submit.'"

> "**Errors don't apologize, and they are never vague about what happened.** An empty screen is an
> invitation to act."

> "Keep the tone conversational: plain verbs, sentence case, no filler."

This last group is unusually specific and directly testable. "Errors don't apologize" rules out
"Sorry, something went wrong!" — a phrase most products ship by default.

## 7. What Anthropic's skill says about AI-generated design (and about itself)

The `frontend-design` skill contains a self-aware catalogue of AI design tells. Quoting it in full
matters, because it is the closest thing to an Anthropic-authored anti-pattern list:

> 1. "a warm cream background (near #F4F1EA) with a high-contrast serif display and a terracotta or
>    warm-clay accent (often near #D97757 — **Anthropic's own Claude-interaction accent, so on a
>    user's brief it reads as a tell**)"
> 2. "a near-black background with a single bright acid-green or vermilion accent"
> 3. "a broadsheet-style layout with hairline rules, zero border-radius, dense newspaper-like columns"
> 4. "the SaaS-card kit: content chopped into identical rounded cards, one border-radius on
>    everything regardless of hierarchy, the same soft grey shadow (rgba(0,0,0,.1)) under each"
> 5. "template chrome that appears whatever the subject: a tracked-out ALL-CAPS eyebrow label above
>    every heading; meta strings joined with middle dots ('A · B · C'); labels built as
>    'WORD — fragment' with a spaced em dash; tinted near-black (#0B0B0B, #111) standing in for
>    black; a monospace face for small data labels; a '→' appended to link and button text"

**Anthropic naming its own accent as a design tell** is the most interesting line in the corpus. It
means brand imitation is explicitly discouraged *by the brand*, and it is a strong signal that the
correct way to "use Anthropic's look" is to adopt the *discipline* (restraint, one bold element,
typography-led hierarchy) rather than the *palette*.

Read together with principle 1, the guidance is: take the method, not the surface.

## 8. Principles, distilled

| # | Principle | Evidence |
|---|---|---|
| P1 | One bold element per view; everything else quiet | OFFICIAL, `frontend-design` |
| P2 | Remove one accessory (Chanel test) | OFFICIAL |
| P3 | Motion answers actions; decoration does not animate | OFFICIAL |
| P4 | One or two typefaces, clearly distinct; typography carries personality | OFFICIAL |
| P5 | Structure must encode information; no decorative numbering or eyebrows | OFFICIAL |
| P6 | Warm neutrals; no true black, white or cool grey | MEASURED from OFFICIAL palette |
| P7 | Ink-on-canvas carries text; accent is for shapes, not copy | MEASURED (2.96:1 finding) |
| P8 | Sentence case; active voice; concrete verbs; no apology in errors | OFFICIAL |
| P9 | High contrast, but warm — legibility without clinical feel | MEASURED (17.5:1) |
| P10 | Brand imitation is itself a listed tell; adopt the method | OFFICIAL (self-referential) |
