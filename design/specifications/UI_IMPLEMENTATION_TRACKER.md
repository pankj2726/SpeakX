# UI Implementation Tracker — Prototype-04 Migration

| Area | Status | Notes |
| --- | --- | --- |
| Design system tokens (`Theme.kt`) | VERIFIED | Light/Dark Prototype-04 palettes (`#FDFBF8`/`#1E201F`) + Lora/DM Sans + SxType |
| Bundled static TTF fonts | VERIFIED | `lora_{regular,italic}.ttf`, `dm_sans_{regular,medium,bold}.ttf` all `00010000`, rendered in CI |
| Shared components (`Components.kt`, `SxOverlays.kt`) | VERIFIED | Pill 52dp buttons, circular 42dp icon buttons, `SxBottomBar` `#BF3D19`/`#FF9875`, 27dp sheets |
| Onboarding & Setup (`Onboarding.kt`, `SetupScene.kt`) | VERIFIED | `proto_sky_0..5.webp` atmospheric wash, night stars, native vector scenes + leaves/bird |
| Live Tutor & Session Recap (`Speaking.kt`, `TutorStudioShared.kt`, `LineArtTutorChatScreen.kt`) | VERIFIED (polish pushed) | `#FFFFFF`/`#191B1C` stage, `#FFF1C9` Chat pill, disabled send contrast, `16.dp` bottom chat pad, real `SessionRecapSheet` |
| Core & nested screens (Home, Learn, Practice, Profile, Explore, Stories, Reader, AI Tools) | VERIFIED (polish pushed) | Inherit tokens + `Grammar Fixes` `STREAK` pill ellipsis fix + updated font credits |
| CI build + unit tests + `verify-motion.mjs` | VERIFIED (52911404355) | Re-running on polish commit |
| Physical device animations & live audio | DEFERRED_TO_DEVICE | Requires Android phone/emulator (no local `adb`/emulator on host) |
