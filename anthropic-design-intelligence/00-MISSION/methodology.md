# Methodology

## Research sequence

DISCOVER → VERIFY → INSPECT → ACQUIRE → CLASSIFY → MEASURE → ANALYZE → DOCUMENT → RECONSTRUCT → VALIDATE

Every finding carries an evidence class and a confidence level. Where the two conflict (e.g. a
plausible but unverifiable value), the finding is either dropped or explicitly marked as a gap.

## Evidence classes

| Class | Definition | How it appears here |
|---|---|---|
| **OFFICIAL** | Published by Anthropic, retrievable, quoted verbatim | `SRC-005`–`SRC-008`: brand skill, design skills |
| **OBSERVED** | Visible on an accessible public surface, cited with URL + date | `SRC-001`–`SRC-004`: marketing pages |
| **MEASURED** | Computed from OFFICIAL values or documented spec by a reproducible method | Every contrast ratio; every HSL conversion. Script in `03-DESIGN-TOKENS/compute_contrast.py` |
| **INFERRED** | Interpretation of patterns, not stated by the source | Spacing scale, radii, shadow values, the accent triad observation |
| **THIRD-PARTY** | Independent parties' work | Not used for any brand claim |
| **HISTORICAL** | Older versions of a product | **Absent** — archive unreachable |
| **UNVERIFIED** | Lead requiring more work | Recorded in `research-gaps.md` |

## Confidence

- **High** — documented or reproducible from documented inputs.
- **Medium** — clear visual evidence, not documented.
- **Low** — indirect or incomplete evidence.

## Rules this report follows

1. **Never present an inference as a specification.** Every INFERRED token is labelled in
   `design-tokens.json` with a `_confidence` field on its group.
2. **Never invent precision.** No px measurement is reported for the production app because none
   was measurable. Where a value is a choice rather than an observation, it says so.
3. **Reproducibility over assertion.** Contrast and colour conversions are delivered as a script,
   not as a table of numbers you must trust.
4. **Gaps are first-class output.** `14-MANIFESTS/access-limitations.json` enumerates what could not
   be reached and why. An empty gap list from this environment would be evidence of dishonesty.
5. **Legal boundary.** Only Apache-2.0 (skills, LICENSE verified) and SIL OFL (fonts, LICENSE
   verified) material was copied. Anthropic's imagery on `assets.claude.com` is copyrighted and is
   recorded as **URL references only** — no bytes were stored, and none should be.
