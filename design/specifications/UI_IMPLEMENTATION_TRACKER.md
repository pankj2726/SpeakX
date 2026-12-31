# UI Implementation Tracker — Prototype-04 Migration

| Area | Status | Notes |
| --- | --- | --- |
| Design system tokens (`Theme.kt`) | IMPLEMENTED | Light/Dark Prototype-04 palettes (`#FDFBF8`/`#1E201F`) + Lora/DM Sans + SxType |
| Bundled static TTF fonts | VERIFIED (header) | `lora_{regular,italic}.ttf`, `dm_sans_{regular,medium,bold}.ttf` all `00010000` |
| Shared components (`Components.kt`, `SxOverlays.kt`) | IMPLEMENTED | Pill 52dp buttons, circular 42dp icon buttons, `SxBottomBar` `#BF3D19`/`#FF9875`, 27dp sheets |
| Onboarding & Setup (`Onboarding.kt`, `SetupScene.kt`) | IMPLEMENTED | `proto_sky_0..5.webp` atmospheric wash, Prototype-04 contrast, native vector scenes + leaves/bird |
| Live Tutor & Session Recap (`Speaking.kt`, `TutorStudioShared.kt`, `LineArtTutorChatScreen.kt`) | IMPLEMENTED | `#FFFFFF`/`#191B1C` stage, `#FF786D` active tile, warm user bubble, real `SessionRecapSheet` |
| Core & nested screens (Home, Learn, Practice, Profile, Explore, Stories, Reader, AI Tools) | IMPLEMENTED | Inherit tokens + zero hardcoded legacy slate in core tabs + updated font credits |
| CI build + unit tests + `verify-motion.mjs` | PENDING | Triggered by PR push to GitHub Actions `test-release.yml` |
| Visual screenshot inspection (light & dark) | PENDING | Inspect captured PNGs via `read_file` after CI finishes |
