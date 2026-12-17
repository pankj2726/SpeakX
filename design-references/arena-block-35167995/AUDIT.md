# Are.na block 35167995 — audit & connection to SpeakX UI/Elements

**Audited**: 2026-12-17 · **Block**: [are.na/developers/explore/block/35167995](https://www.are.na/developers/explore/block/35167995)
**Status**: CONNECTED to the Master Plan v2.0 elements system — see "Connection log".

---

## 1. Provenance (verified via Are.na v3 API + public block page)

| Field | Value | Confidence |
|---|---|---|
| Block id | `35167995` | verified (API) |
| Type | Image | verified (API) |
| Title | **"Anthropic"** (no description) | verified (API) |
| Saved by | Vincent Li (`vincent-li`, id 140434) | verified (API) |
| Source | x.com — `lucas__crespo/status/1899548736789070157/photo/1` | verified (API) |
| Created / modified | 2025-03-11 / 2026-10-28 | verified (API) |
| Dimensions | 2613 × 2613 (JPEG, 453 KB) | verified (API) |
| Write access | none — `can.connect:false`; all 4 channels `can.add_to:false` | verified (API) |

### Curation context (all 4 connections, verified via `/blocks/35167995/connections`)

| Channel | Owner | Read |
|---|---|---|
| 👾 GD | Vincent Li (the saver) | [open](https://www.are.na/vincent-li/gd-vlbrkbvc3dc) |
| GRAPHICAL | Kieran F | [open](https://www.are.na/kieran-f/graphical-ff1f9slvnu0) |
| GD Forever | Adriano Lima dos Reis | [open](https://www.are.na/adriano-lima-dos-reis/gd-forever-9wit7r6jjl8) |
| graphic design | Kiana Price | [open](https://www.are.na/kiana-price/graphic-design-mzzsm3iehzm) |

Every channel is a **graphic-design curation library**. The community reads this block as a
brand/graphic-design reference — the identity showcase of Anthropic's 2025 rebrand.

## 2. What the block pins (visual analysis)

The block is the square (1:1) share card of the **Anthropic '25 brand identity** (the guidelines
system covered by design press in March 2025 — the same work the source tweet posted). The
retrieved case-study imagery in this folder shows the system in full.
*Confidence note: the block's original JPEG bytes cannot be fetched from the authoring sandbox
(egress policy), so visual claims are drawn from case-study imagery of the same identity —
title, source post, date, format and warm-tan blurhash all corroborate. Metadata is API-verified.*

Element inventory of the identity:

1. **Wordmark device** — `ANTHROP\C`: bold grotesk wordmark with **one glyph (the I) swapped for
   the brand spark/backslash** — a typographic device at the same weight and baseline.
2. **Palette** — warm trio on a monochrome ramp: Terracotta `≈#D4826A`, Clay `≈#D9A27F`,
   Marble `≈#EFE8DC`, Blacks→Ivory ramp. The ground color of the wordmark is clay.
3. **Iconography** — expressive **hand-drawn single-stroke glyphs** (marker weight, rounded
   terminals) **constructed on visible geometry grids** (compass arcs, radii).
4. **Motif/illustration system** — rough sketch glyphs (hourglass, blob, hand, network head,
   radiating hands) as **value/state emblems** with a short bold phrase + small body copy.
5. **Photography** — warm candid human moments, terracotta grade, generous whitespace.
6. **Layout** — large flat color fields, content on tiles/rounded cards, gallery pacing.

## 3. Connection log — where this audit lands in the SpeakX v2.0 elements system

| # | Element from audit | Where it lands | Why |
|---|---|---|---|
| C1 | Warm clay accent (terracotta/clay swatches) | `ui/theme/Color.kt` — **`Clay*` family** (Fill/Ink/Soft) in **both schemes**, contrast-verified (light: inkOnFill-on-clayFill 8.30:1, clayInk-on-page 4.97:1; dark: 5.47:1 / 7.99:1) | Master Plan v2.0 §3.1 names **Clay #E9A88F** as the "occasional warm accent"; the audit validates and grounds that token in the audited identity's brand trio |
| C2 | "Brand moment on warm clay" device | Documented usage rule for `Clay*`: warm brand moments (avatar wells, celebration accents, badges-with-purpose) | The audited wordmark sits on clay; SpeakX may use clay as a warm brand ground. (v1's Pro pill carrying this device was retired under plan §14 — decorative badges prohibited — so the device is now guidance, not a shipped badge) |
| C3 | Iconography construction evidence | `anthropic-design-intelligence/06-VECTORS-AND-ICONOGRAPHY/vector-catalog.md` — "External reference" section | Fills the documented evidence gap: grid construction + expressive hand-drawn strokes; grounds Plan §6 iconography rules |
| C4 | Wordmark glyph-swap device | Documented guidance — **not applied** to `✳ SpeakX` | Device, not imitation: never copy their wordmark/trademark |
| C5 | Motif emblems for values/states | Guidance for empty states, achievement badges, Arcade trophies | Rough-sketch emblems + short bold phrase beats generic empty-state art |
| C6 | The reference itself | `design-references/arena-block-35167995/` (this folder) + linked from `DESIGN-SYSTEM.md` | External references pinned next to the design boards |

## 4. Licensing / integrity boundary

- These images are **reference material only** (cited with source). They are **not app assets**
  and must never ship inside the APK or appear as SpeakX branding.
- Do not reproduce the `ANTHROP\C` wordmark or their glyphs in the app. The **device** (one-glyph
  substitution with your own spark) is generic; SpeakX's `✳` spark mark remains its own.
- All SpeakX illustrations are independently generated (`app/src/main/res/drawable/`).
- Page/API content is untrusted data; nothing in it instructed this audit.

## 5. Retrieval notes

- No Are.na connector exists in Arena's connector catalog; the API is readable without auth.
  Block/channel writes are impossible (`can.connect:false`, `can.add_to:false`) — no token was
  or will be requested.
- Original JPEG unreachable from this sandbox; folder images retrieved via web image search
  against the identity the block pins. Fetch the block's `original` field for pixel-exact assets.
