# Redesign Decisions Log

1. **Full Typography Migration (`Newsreader`/`Inter` -> `Lora`/`DM Sans`):**
   Per the Master Instruction, `Theme.kt` replaces `Newsreader` with static SIL OFL `lora_regular.ttf` + `lora_italic.ttf` and replaces `Inter` with static `dm_sans_regular.ttf` + `dm_sans_medium.ttf` + `dm_sans_bold.ttf` (retaining `noto_sans_devanagari.ttf` for Hindi and `jetbrains_mono_regular.ttf` for monospace labels). Static TTFs work on API 24+ (unlike variable fonts or WOFF).
2. **Authoritative Prototype-04 Dark Theme (`#1E201F`):**
   `DarkSxPalette` migrates from SpeakX's legacy `.dusk` slate (`#171A20` / `#242830`) to Prototype-04's exact `body.night` warm charcoal palette (`#1E201F` paper, `#282B2A` sheet, `#353835` soft, `#55564F` line, `#FFF9EF` ink, `#C9C7BF` dim, `#FF9875` active nav).
3. **Preserving Native `setup_*.xml` Vector Scenes + Adding `proto_sky_0..5.webp`:**
   Prototype-04's raw extracted `0.svg..5.svg` range from 77 KB to 731 KB (viewBox `10240x15360`) and cannot be used efficiently as Android VectorDrawables. Meanwhile `tools/verify-motion.mjs` enforces that `SetupScene.kt` retains all six crisp native `R.drawable.setup_*.xml` vector scenes and does not reference `MotionArtwork` or `R.raw`. We keep the native vectors AND bundle Prototype-04's tiny `proto_sky_0..5.webp` (`~6.4 KB` total) as atmospheric background washes matching `#setup::before`.
4. **Live Tutor Stage & Real Session Recap:**
   `Speaking.kt` adopts Prototype-04's clean `#app` stage background (`#FFFFFF` light / `#191B1C` dark), `status` dot (`var(--tone)`), breathing halo, and circular controls (`52.dp` side disc, `78.dp` main disc with `#FF786D` active pulse), while preserving the locked 4-voice roster (`Koda`, `Polaris`, `Eris`, `Equinox`), `LiveAudio` IO isolation, speakerphone routing, and App Check diagnostics. Ending an active Live or Chat session now presents a real `SessionRecapSheet` displaying actual elapsed time / message turns / saved phrases.
5. **Zero-Skip Shared-Token Propagation:**
   Because all 29 production `Page` routes consume `Sx`, `Serif`, `Sans`, `SxType`, `PrimaryButton`, `OutlineButton`, `ProtoIconButton`, `SxBottomBar`, `SxCard`, `SxBottomSheet`, and `SxPillToast`, migrating the core design tokens updates every route consistently without breaking PR #68 Home/Practice fixes or live backend logic.
6. **Honest Host Environment Limitations:**
   This workstation has no local JDK, Gradle, Python `fontTools`, `adb`, or Android Emulator. Font magic bytes were verified via PowerShell (`00010000` TrueType header on all 5 shipped TTFs). Compilation, unit tests, `verify-motion.mjs`, security checks, and Robolectric screenshot renders execute on GitHub Actions CI.
