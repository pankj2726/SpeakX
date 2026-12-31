# SpeakX Prototype-04 Design System

Authoritative source: `SpeakX-Prototype-04 (1).html` (SHA-256 `3106c96fb4a4751d3712883d8accf4d15cd94edaae45b0498bcda2f4885c8234`, byte-identical to `SpeakX-Prototype-04.html`).

## Visual Identity
- Warm editorial journal surfaces (`#FDFBF8` light paper, `#1E201F` dark paper).
- Serif display & expressive headings in **Lora** (`400`, normal & italic, tight `-0.045em` tracking, `1.12` line height).
- Clean sans-serif UI/body/controls in **DM Sans** (`400` regular, `500` medium, `700` bold).
- Devanagari fallback in **Noto Sans Devanagari**; monospace metadata in **JetBrains Mono**.
- Restrained warm accent (`#FFCC59` tone / `#FFF1C9` wash) paired with 4 locked tutor palettes (**Koda**, **Polaris**, **Eris**, **Equinox**).
- Crisp `1.dp` hairline borders (`#DBD8CF` light / `#55564F` dark), pill primary CTAs (`52.dp` min height), circular `42.dp` icon buttons (`48.dp` touch target), and `27.dp` top-radius bottom sheets.

## Light vs Dark Polarity
| Token | CSS Variable | Light | Dark (`body.night`) |
| --- | --- | --- | --- |
| Paper | `--paper` | `#FDFBF8` | `#1E201F` |
| Ink | `--ink` | `#191815` | `#FFF9EF` |
| Secondary Text | `--dim` | `#64615C` | `#C9C7BF` |
| Divider / Line | `--line` | `#DBD8CF` | `#55564F` |
| Sheet / Card | `--sheet` | `#FFFFFF` | `#282B2A` |
| Soft Surface | `--soft` | `#F1EDE6` | `#353835` |
| Primary Tone | `--tone` | `#FFCC59` | `#FFCC59` |
| Accent Wash | `--wash` | `#FFF1C9` | `#FFF1C9` |
| Background | `--back` | `#ECEAE3` | `#111312` |
| Active Nav Tab | `footer .here` | `#BF3D19` | `#FF9875` |
| Live Stage Bg | `#app` | `#FFFFFF` | `#191B1C` |

## Spacing & Geometry
- Screen horizontal padding: `21.dp` (`~5.5%` on 380–412dp phones).
- Primary CTA: pill (`CircleShape`), `52.dp` min height, `Sx.Ink` fill, `Sx.Paper` text, `FontWeight.Bold`.
- Outline button: pill (`CircleShape`), `52.dp` min height, `Sx.White` (`--sheet`) fill, `1.dp` `Sx.Line` border.
- Circular control: `42.dp` visual circle inside `48.dp` accessible touch target.
- Standard cards: `18–20.dp` radius, `1.dp` `Sx.Line` border, `Sx.White` (`--sheet`) surface.
- Bottom sheet: `27.dp` top corner radius, `#62181510` scrim.
- Bottom navigation: 5 tabs (`Home`, `Learn`, `Live`, `Practice`, `Profile`), `1.dp` top hairline, `#BF3D19` / `#FF9875` active state.

## Preserved Product Locks
- Strictly **4 locked voices** (`Koda`, `Polaris`, `Eris`, `Equinox`) — `TutorIdentityLockTest.kt`.
- Real **Firebase Auth / Firestore / App Check / AI Logic / LiveAudio IO isolation** — zero mock data.
- **PR #68 Home & Practice functional fixes** fully preserved.
- Native `setup_*.xml` vector scenes & 159 animated WebPs retained per `tools/verify-motion.mjs`.
