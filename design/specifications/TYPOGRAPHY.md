# Typography Specification — SpeakX Prototype-04

## Font Families
| Role | Prototype WOFF | Android Static TTF (`app/src/main/res/font/`) | Licence |
| --- | --- | --- | --- |
| Serif Display / Headings | `lora_400_normal.woff` | `lora_regular.ttf` (48,972 B, valid `00010000`) | SIL OFL 1.1 |
| Serif Expressive Italic | `lora_400_italic.woff` | `lora_italic.ttf` (47,304 B, valid `00010000`) | SIL OFL 1.1 |
| Sans Body / UI | `dm_sans_400_normal.woff` | `dm_sans_regular.ttf` (78,256 B, valid `00010000`) | SIL OFL 1.1 |
| Sans Medium Labels | — | `dm_sans_medium.ttf` (78,124 B, valid `00010000`) | SIL OFL 1.1 |
| Sans Bold Buttons | `dm_sans_700_normal.woff` | `dm_sans_bold.ttf` (78,356 B, valid `00010000`) | SIL OFL 1.1 |
| Devanagari Fallback | — | `noto_sans_devanagari.ttf` | SIL OFL 1.1 |
| Monospace Meta | — | `jetbrains_mono_regular.ttf` | SIL OFL 1.1 |

## Scale Mapping (`SxType` in `Theme.kt`)
| Token | Font | Size | Line Height | Tracking | Weight |
| --- | --- | --- | --- | --- | --- |
| `DisplayXl` | Lora | `35.sp` | `39.sp` | `-1.5.sp` (`~-0.045em`) | Normal |
| `Display` | Lora | `33.sp` | `37.sp` | `-1.48.sp` (`-0.045em`) | Normal |
| `Title` | Lora | `26.sp` | `29.sp` | `-1.17.sp` (`-0.045em`) | Normal |
| `TopBar` | Lora | `24.sp` | `27.sp` | `-0.95.sp` | Normal |
| `Section` | Lora | `21.sp` | `24.sp` | `-0.85.sp` | Normal |
| `Quote` | Lora | `21.sp` | `27.sp` | `-0.5.sp` | Normal |
| `Stat` | Lora | `26.sp` | `29.sp` | `-0.8.sp` | Normal |
| `Body` | DM Sans | `16.sp` | `22.4.sp` (`1.4x`) | `0.sp` | Normal |
| `Option` | DM Sans | `15.sp` | `20.sp` | `0.sp` | Normal |
| `CardTitle` | DM Sans | `15.sp` | `20.sp` | `-0.1.sp` | Bold |
| `BodySmall` | DM Sans | `13.sp` | `18.sp` | `0.sp` | Normal |
| `Button` | DM Sans | `16.sp` | `20.sp` | `0.sp` | Bold |
| `ButtonSmall` | DM Sans | `13.sp` | `16.sp` | `0.sp` | Bold |
| `Nav` | DM Sans | `12.sp` | `14.sp` | `0.sp` | Medium |
| `Label` / `LabelMedium` | DM Sans | `11.sp` | `14.sp` | `0.6.sp` | Bold |
| `Hindi` | Noto Sans Devanagari | `14.sp` | `22.sp` | `0.sp` | Normal |
