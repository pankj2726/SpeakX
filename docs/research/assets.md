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

## DEC-012 journal build

The 13 user-supplied PNGs and their illustration regions are project inputs for this rebuild. The additional avatar files come from the existing SpeakX design work. Distribution outside the project requires confirmation of the artwork rights. Newsreader, JetBrains Mono, Inter and Noto Sans Devanagari are bundled from the local SpeakX type assets. All use the SIL Open Font License. The Android Firebase Functions SDK is pinned by the Firebase BoM in Gradle.

| Dependency | Locked version | Package license | Scope |
|---|---|---|---|
| firebase-admin | 13.10.0 | Apache-2.0 | backend/functions |
| firebase-functions | 6.6.0 | MIT | backend/functions |
| @types/node | 22.20.8 | MIT | backend/functions |
| typescript | 5.9.3 | Apache-2.0 | backend/functions |
| @firebase/rules-unit-testing | 5.0.2 | Apache-2.0 | backend/rules-tests |
| firebase | 12.19.0 | Apache-2.0 | backend/rules-tests |
| firebase-tools | 15.40.0 | MIT | backend/rules-tests |
