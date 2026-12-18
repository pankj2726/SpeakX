---
name: "android-app-development"
description: >-
  SpeakX Android engineering standards covering MVVM StateFlow, Firebase AI Logic model failover
  and ThinkingLevel constraints, Firestore rules parity, Google Sign-In Credential Manager,
  and production release readiness.
---

# SpeakX Android App Development Skill

## 1. Architecture & State Management
- **Single Source of Truth**: Keep persistent identity (`displayName`, `avatarId`, `preferredAiModel`, `themeMode`, `voiceId`, `cefrLevel`) synchronized across `UserProfile` (Firestore) and `SpeakXLocalCache` (instant cold-start theme/cache without flash).
- **Lifecycle Collection**: Collect `StateFlow` in Compose exclusively via `collectAsStateWithLifecycle()`.
- **Navigation & Back Handling**: Use `@Composable` sub-state handlers paired with `BackHandler(enabled = ...)` so hardware back returns smoothly from secondary sheets/wizards before leaving the app.

## 2. Firebase AI Logic & Model Constraints
- Always initialize `configureAppCheck(this, intent)` in `MainActivity.onCreate()` before `setContent`.
- Match `ThinkingLevel` strictly to model family:
  - `gemini-4-hydrogen`, `gemini-3.8-flash`, `gemini-4-argon` -> `ThinkingLevel.LOW` (or `MEDIUM`; **never** `MINIMAL`, which causes HTTP 400).
  - `gemini-3.5-flash-lite` -> `ThinkingLevel.MINIMAL`.
  - Voice calls -> `gemini-3.1-flash-live-preview`; HD clips -> `gemini-3.1-flash-tts-preview`.
- Pair primary generations (`25_000L` timeout) with automatic failover to `gemini-3.5-flash-lite` (`35_000L` timeout) under a shared `ConcurrencyLimiter`.

## 3. Firestore Rules & Release Parity
- Any new field written to `users/{userId}` MUST be added simultaneously to:
  1. `UserProfile` data class (`@Keep`, `@IgnoreExtraProperties`)
  2. `firebase-blueprint.json`
  3. `firestore.rules` (`isValidUserProfile` + `create`/`update` `affectedKeys()` allowlist)
  4. `firestore.test.js`
  5. Deployed rules via `DeployRules`.
- Keep `minSdk 24` compatibility (`Build.VERSION_CODES.O` guards + `SimpleDate`) and preserve release/qaRelease signing configs in `app/build.gradle.kts`.
