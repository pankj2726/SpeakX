# Implementation guidelines

## 1. Use the tokens, not the hexes

`03-DESIGN-TOKENS/design-tokens.css` carries 72 custom properties. Consume the semantic layer
(`--text-primary`, `--surface-canvas`, `--accent-primary`), never the raw brand values, so the
contrast fixes apply everywhere at once.

## 2. The accent rule, as code review criteria

| Rule | Test |
|---|---|
| Accent text on light canvas | **Reject.** 2.78–3.49:1; only the green passes at large sizes |
| Accent as fill, stroke, icon or ≥24pt display | **Accept.** |
| Accent text on ink | **Accept.** 5.01–6.30:1 |
| `--anthropic-gray-mid` as text on light | **Reject.** 2.11:1 — borders and disabled only |
| White text on an accent fill | **Reject.** 2.93–3.68:1 |
| Ink text on an accent fill | **Accept.** 5.01–6.30:1 |

Add this as a unit test. It is cheaper than a design review and cannot be forgotten.

```python
# CI check — fails the build on an inaccessible brand-token pair
from itertools import product
FORBIDDEN = [("#d97757", "#faf9f5"), ("#6a9bcc", "#faf9f5"),
             ("#b0aea5", "#faf9f5"), ("#ffffff", "#d97757")]
```

## 3. Typography

```css
body  { font-family: var(--font-body); line-height: var(--leading-body-serif);
        max-width: var(--measure-serif); }
h1,h2,h3,h4 { font-family: var(--font-heading);
        line-height: var(--leading-heading); }
```

Serif body gets **1.65** leading and **72ch** measure; sans body gets **1.5** and **66ch**. That
asymmetry is not arbitrary — it is a direct implementation of quoted guidance.

Poppins is only applied at 24pt+ in the brand spec's terms; below that the body face carries text.

## 4. Motion

```css
@media (prefers-reduced-motion: reduce) { /* already in tokens */ }
```

Rules from the source doctrine, as lint criteria:

- No `hover` transition on non-interactive cards.
- No per-section staggered entrance animation.
- One orchestrated reveal per view; action-responsive motion is welcome.

## 5. Copy is a design surface

From `frontend-design`, directly applicable to UI strings:

- Sentence case; never all-caps for labels.
- Active voice; a CTA states its outcome ("Save changes", not "Submit").
- An action keeps its name through the flow — a "Publish" button produces a "Published" toast.
- **Errors do not apologise and are never vague.** Say what failed and how to fix it.
- An empty screen is an invitation to act.

## 6. Accessibility floor

Visible keyboard focus, reduced motion respected, contrast ≥ 4.5:1 for text / 3:1 for large text and
UI components. The source doctrine states this as a quality floor, not a feature: *"Build to a
quality floor without announcing it"*.
