# Component Library & Motion Specifications

## Shared Compose Primitives (`com.example.ui.components`)
- `PrimaryButton`: pill (`CircleShape`), `52.dp` min height, `Sx.Ink` bg / `Sx.Paper` ink, `DM Sans Bold 16.sp`.
- `OutlineButton`: pill (`CircleShape`), `52.dp` min height, `Sx.White` (`--sheet`) bg, `1.dp` `Sx.Line` border, `Sx.Ink` text.
- `ProtoIconButton` / `BackButton`: `42.dp` circular control (`CircleShape`), `1.dp` `Sx.Line` border, `Sx.White` bg, inside `48.dp` touch target.
- `SxBottomBar`: 5-tab journal bar (`Home`, `Learn`, `Live`, `Practice`, `Profile`), `Sx.Paper` bg, `1.dp` top `Sx.Line`, `#BF3D19` (light) / `#FF9875` (dark) active tint.
- `SxBottomSheet` / `SxSheetHeader`: `27.dp` top corners, `Sx.Paper` bg, `#62181510` scrim.
- `SxPillToast`: `24.dp` pill toast, `Sx.Ink` bg / `Sx.Paper` ink, `2600ms` duration.
- `ProtoChoiceCard`: `15.dp` radius, `1.dp` `Sx.Line` border, `#E0F2FF` / `#335274` selected fill.
- `ProtoTextField`: `13.dp` radius, `Sx.White` bg, `1.dp` `Sx.Line` idle / `#3182BD` focus border.
- `SxCard`: `18.dp` radius (`Sx.CardRadius`), `1.dp` `Sx.Line` border, `Sx.White` bg.
- `TutorSharedHeader`: back circular button + centered `Lora` tutor picker + coral `End` pill + sliding `Voice` | `Chat` pill (`SxMotion.ModeSliderSpring`).
- `SessionRecapSheet` (new): warm Prototype-04 recap sheet shown on ending Live or Chat sessions with real session duration, turns, saved phrases, `Practise again`, `Review chat`, and `Done`.

## Motion Tokens (`SxMotion.kt` + `SetupScene.kt`)
All loops and transitions respect `LocalReducedMotion.current` and `setupStill()` (including Robolectric & OS animator scale 0).
- `SheetEnterMs = 290`, `PageEnterMs = 350`, `ChatArriveMs = 330`, `FlipSunMs = 480`, `ToastDurationMs = 2600L`.
- `EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`.
- `ModeSliderSpring = spring(dampingRatio = 0.68f, stiffness = 360f)`.
- `IconPopSpring = spring(dampingRatio = 0.56f, stiffness = 420f)`.
- Onboarding ambient: sky backdrop wash (`proto_sky_0..5.webp`), night glimmer stars, animated native vector highlights (dots, rays, music notes, confetti), leaf drift & bird arc when motion enabled.
- Live stage: breathing radial tutor halo (`5000ms` cycle), live waveform bars, `CustomDotAvatar` blink/bob/talk/wave-meter animations, `#FF786D` active mic pulse ring.
- Chat: `TypingDotsIndicator` (`hop`), bubble `arrive` (`330ms`).
