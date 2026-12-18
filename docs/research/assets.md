# Asset & Dependency License Register (`docs/research/assets.md`)

Per **Section 16.2** and **Section 17.4**, every font, icon set, illustration, audio asset, and third-party dependency must record its source, license, and commercial redistribution status here.

## 1. Typography (Target Platform Board Tokens)
| Asset | Source | License | Commercial Mobile App Permitted | Notes |
| --- | --- | --- | --- | --- |
| **Noto Sans** (Latin) | Google Fonts (`fonts.google.com/noto/specimen/Noto+Sans`) | SIL Open Font License 1.1 (OFL-1.1) | Yes | Pending Phase 0/1 token migration |
| **Noto Sans Devanagari** (Hindi) | Google Fonts (`fonts.google.com/noto/specimen/Noto+Sans+Devanagari`) | SIL Open Font License 1.1 (OFL-1.1) | Yes | Pending Phase 0/1 token migration + low-end device rendering test |

## 2. Icons & UI Framework
| Asset | Source | License | Commercial Mobile App Permitted | Notes |
| --- | --- | --- | --- | --- |
| Material Symbols / Material Icons (`material-icons-*`) | AndroidX / Google Material Design | Apache License 2.0 | Yes | Vector icons only; no emoji used as UI icons |
| Jetpack Compose / AndroidX / Credential Manager / Firebase SDKs | Maven Central / Google Maven (`gradle/libs.versions.toml`) | Apache License 2.0 | Yes | Pinned versions in `gradle/libs.versions.toml` |

## 3. Prototype Assets Flagged for Removal / Replacement (DEC-003)
| Existing Asset / Directory | Current Location | Action Required After Phase 0 Sign-Off |
| --- | --- | --- |
| `AnthropicSparkMark` & `anthropic-design-intelligence/` docs | `app/src/...`, `anthropic-design-intelligence/` | **Remove** per Section 0 & Section 16.2 (no third-party / Anthropic brand marks or palettes) |
| Legacy warm-parchment generated JPG banners (`img_*.jpg`) & terracotta launcher icons | `app/src/main/res/drawable*`, `mipmap*` | Replace with neutral/placeholder non-branded UI until the approved brand name & original visual mark are finalized |
