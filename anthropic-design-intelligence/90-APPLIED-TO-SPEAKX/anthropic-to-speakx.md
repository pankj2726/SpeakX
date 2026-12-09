# Applied: what this intelligence means for SpeakX

This is the part that matters for this repository. Everything here is measured against SpeakX's
actual tokens in `app/src/main/java/com/example/ui/theme/Color.kt`.

---

## 1. SpeakX already landed on Anthropic's canvas — exactly

| | Value |
|---|---|
| Anthropic official light | `#FAF9F5` |
| SpeakX `AlabasterCanvas` | `#FAF9F5` |

**Byte-identical.** This is not a coincidence of taste; the app's warm-parchment canvas is
Anthropic's own published light background. Verified by comparison, not by eyeball.

## 2. The clay accents are Anthropic's orange, darkened onto the accessible path

| Token | Hex | Hue | Sat | Light | Contrast on canvas |
|---|---|---|---|---|---|
| Anthropic accent | `#D97757` | **14.8°** | 63.1% | 59.6% | **2.96** ✗ |
| SpeakX `ClayInk` | `#A94A2C` | **14.4°** | 58.7% | 41.8% | **5.38** ✓ |
| SpeakX `ClayAction` | `#B85636` | **14.8°** | 54.6% | 46.7% | **4.51** ✓ |

The hue is the same to within 0.4°. SpeakX's clay is Anthropic's orange with lightness reduced.

And in §1 of `brand-intelligence.md` I independently computed that the hue-preserving darkening of
`#D97757` required to reach 4.5:1 lands at **`#C0502B`** (L=46.1%). `ClayAction` at `#B85636`
(L=46.7%) is essentially that same solution, found by hand, months earlier, for the same reason.

**The conclusion:** the earlier accessibility pass in this repo was not diverging from the brand —
it was *deriving the brand's own text-safe variant* under WCAG pressure. That is worth knowing,
because it means the palette does not need to be replaced to be authentic. It is already the
correct answer to a constraint Anthropic's published colours don't themselves satisfy.

## 3. What is still wrong relative to Anthropic's own guidance

### 3.1 `Studio...` surfaces use cool/neutral greys in places the brand says warm

Anthropic's neutrals all sit at hue 48–60°. Before adding any new grey to the SpeakX palette,
check its hue: a token at hue 200–220 (blue-grey) or a pure neutral (saturation 0) contradicts the
brand's warmth. `MutedSlate` and `SoftStoneSurface` should be audited for this. *INFERRED from
MEASURED palette data.*

### 3.2 Accent-coloured text on light — audit, don't assume

Rule from measured contrast (see `13-RESEARCH-REPORTS/brand-intelligence.md` §2):

> Accents are for **fills, strokes, icons and large display type**. They are never body copy or
> small labels on a light surface.

SpeakX is already compliant on its two clay tokens (5.38 and 4.51), but `EmeraldMastery`,
`RoseSignal` and `AmberSoft`-family tokens should be re-checked against the same rule. The prior
contrast suite covered 26 pairs; the methodology here (ratio ≥ 4.5 for text, ≥ 3.0 for large/icons)
is the standard to apply.

### 3.3 Motion: SpeakX currently contradicts Anthropic's published motion policy

From `frontend-design`:

> "fade-and-slide-up entrances on each section and hover transitions on every card are the generic
> default and read as AI-generated"

`EditorialMotionAndArt.kt` implements `EditorialReveal` — a staggered fade-plus-slide-up entrance,
used across the onboarding, learn and studio screens. That is precisely the pattern Anthropic's own
guidance names as a tell.

This is a genuine tension, not a bug I should silently "fix": staggered reveal is pleasant and
SpeakX's use is restrained (one reveal per section, honouring reduced motion). But if brand
alignment is the goal, the guidance says **collapse the per-section reveals into one orchestrated
moment per screen** — a single load sequence rather than a queue of independently delayed
animations.

Recommended, in priority order:

1. Keep the reveal on the **first** screenful only; drop `delayMillis` staggering on scrolled-in
   content (it animates things the user hasn't looked at yet).
2. Remove hover/press scale from cards that are not primary actions. `pressScale` on every card is
   the "hover transition on every card" pattern.
3. Keep motion that answers actions — the SRS card flip, expand/collapse, the live-call orb. These
   pass the test: they show what changed.

### 3.4 Numbered markers: check each use is a real sequence

Anthropic's rule: numbered markers only "if the content actually is a sequence". SpeakX uses
`SuperFluencyStep` (a real 5-step progression — compliant) and step indices in onboarding (real —
compliant). No action needed; recorded so a future reviewer doesn't add decorative `01/02/03`.

## 4. Typography: the one change with the largest brand payoff

Anthropic's official pairing is **Poppins (headings) + Lora (body)**. SpeakX ships six families:

```
fraunces, inter, jetbrains_mono, newsreader, plus_jakarta_sans, space_grotesk
```

That is four more than Anthropic's own guidance suggests ("use one family or two, and if two, make
them clearly distinct"), and it dilutes typographic identity — the exact opposite of
"typography carries the personality of the page".

**Recommendation, smallest viable change:**

| Role | Current | Proposal | Why |
|---|---|---|---|
| Display / editorial | Fraunces + Newsreader | Keep **Newsreader** only | Two serifs competing for the same job |
| UI / body | Inter + Plus Jakarta Sans + Space Grotesk | Keep **Inter** | Three sans families doing one job |
| Mono | JetBrains Mono | Keep | Legitimate third role; code/data needs it |

That is 6 → 3 with no loss of capability, and it moves toward the brand's two-family discipline.
*This is a recommendation, not a change — altering the type system touches every screen and belongs
in its own reviewed pass.*

Note the licensing difference: Poppins and Lora are **SIL OFL** (free to bundle and redistribute).
Adopting them literally is legally simple. See `07-TYPOGRAPHY/`.

## 5. Where SpeakX is already more rigorous than the source material

Worth stating plainly, since the mission is intelligence rather than flattery:

- Anthropic publishes no component state matrix, no focus-visible spec, no dark-mode token set.
  SpeakX has a **26-pair contrast test** and a **documented reduced-motion path**
  (`prefersReducedMotion()`), which is more accessibility evidence than Anthropic's public brand
  material provides.
- Anthropic's `brand-guidelines` admits its own limitation: "Fonts should be pre-installed in your
  environment for best results" — it does not ship a font pipeline. SpeakX bundles real TTFs.

The honest summary: SpeakX's palette is essentially correct and already brand-consistent; its
typography is over-diversified; its motion contradicts the source guidance in one specific,
fixable way.
