# SpeakX — Decisions Log (`docs/DECISIONS.md`)

All architecture choices, naming/legal checkpoints, and spec reconciliations are recorded here chronologically.

---

## DEC-001 — AI Studio Workspace Layout vs. Section 12 Monorepo Tree
- **Date:** 2026-12-09
- **Status:** Accepted (Implementation Adaptation)
- **Context:** Section 12 specifies `android/{app, core, feature}`, `backend/`, `content/`, and `docs/`. However, this AI Studio Android workspace requires the Gradle `:app` module to remain at root `/app/` (`settings.gradle.kts`, `.github/workflows/test-release.yml`, and build-system rules forbid relocating `:app` or breaking `build.gradle.kts`).
- **Decision:** Keep the existing compiling `:app` module at `/app/` so all AI Studio builds and GitHub release workflows stay intact. Create `android/core/`, `android/feature/`, `backend/`, `content/`, and `docs/` at the repository root to establish the Section 12 layout and guide incremental extraction from `:app` once Phase 0–1 checkpoints are approved.

## DEC-002 — Section 16.1 Naming Check (Blocking Owner Decision)
- **Date:** 2026-12-09
- **Status:** **BLOCKED — Awaiting Owner Choice**
- **Evidence Verified (2026-12-09):**
  - **Google Play Store:** An active, scaled app named **"SpeakX: AI Learn Spoken English"** (`SpeakX.ai` / **Ivypods Technology Private Limited**, Gurugram) is already published with multi-million (10M+) downloads and ~4.3–4.4 rating.
  - **Indian Trademark Register (IP India):** Corporate filings and educational/software marks for *SpeakX* are associated with Ivypods Technology Private Limited (Nice Classes 9, 41, 42 — direct verification on `ipindia.gov.in` public search recommended if pursuing legal clearance).
  - **Domains & Handles:** `speakx.ai`, `speakx.com`, `speakx.in`, `spkx.in`, and `@speakx` social handles are registered and actively operated by the existing company.
- **Impact on Existing Prototype:**
  - `app/build.gradle.kts` currently sets `applicationId = "com.speakx.tutor"`.
  - `app/src/main/res/values/strings.xml` and `metadata.json` currently use `SpeakX`.
- **Required Owner Decision:**
  1. Confirm picking a **new original brand name** (and provide shortlist candidates to check), **or** confirm proceeding with legal counsel before any use of `SpeakX`.
  2. Authorize changing `applicationId` in `app/build.gradle.kts` to the Section 16.1 placeholder `app.placeholder.speakx.dev` (note: this also affects Firebase Android package registration in `google-services.json` and `metadata.json`/`strings.xml` sync).

## DEC-003 — Design System Transition: Existing Prototype vs. Section 13 Platform Board
- **Date:** 2026-12-09
- **Status:** **Implemented (Phase 0 -> Platform Board Migration Complete)**
- **Context:** Earlier prototype iterations built a warm parchment/terracotta UI containing Anthropic-inspired artwork and identifiers (`AnthropicSparkMark`, `ClayTerracotta`, `AlabasterCanvas`, `anthropic-design-intelligence/`). The Master Build Prompt (Sections 0, 13.2–13.4, and 16.2) explicitly forbids reproducing any Anthropic/Claude visual system, logos, illustrations, or warm cream + terracotta palettes, and establishes the **Platform Board** system (`#111C2E`, `#0B1320`, `#F4F6F8`, `#F5B335`, `#0E7C7B`, `#B4432B`, `#5B6B7F`, `Noto Sans` + `Noto Sans Devanagari`).
- **Decision:** Migrated Compose theme tokens (`Color.kt`, `Theme.kt`, `Type.kt`), replaced all Anthropic/starburst identifiers with Platform Board acoustic-ring artwork (`PlatformBoardMark`), fixed light-surface amber contrast via `WarmAmberInk`, enforced Section 13.3 source/contrast audits via JVM tests, and removed `/anthropic-design-intelligence/`. Pending only Owner Checkpoint 1 confirmation of brand naming (`DEC-002`).

## DEC-004 — Dual-Environment Firebase & Backend Migration
- **Date:** 2026-12-09
- **Status:** Proposed (Phase 0 / Phase 1)
- **Context:** The current prototype calls Firebase AI (`Firebase.ai`) and Firestore directly from `:app` using a single Firebase project setup. Sections 0, 10.3, 11.1–11.4 require two isolated projects (`speakx-dev` for `debug`/`qaRelease` builds, `speakx-prod` for `release`), moving all paid AI/STT/TTS/pronunciation calls behind Cloud Functions & Cloud Run `voice-relay`, and adopting Google Play Billing backend verification.
- **Decision:** Keep the existing Firebase AI/Firestore wiring untouched until Phase 3/4 backend deployment begins, and provision two-environment build config + TypeScript `backend/functions` & `backend/voice-relay` services incrementally with `firestore.rules` emulator tests gated per PR.

## DEC-005 — Phase 1 Client & Rules Foundations (Pre-Sign-In Placement, Minor Safety, Telemetry Gate)
- **Date:** 2026-12-09
- **Status:** Accepted (Phase 1 Implemented)
- **Context:** Sections 8.1 and 10 require (a) a pre-sign-in 4-skill placement baseline that syncs on Google Sign-In without consuming unauthenticated paid model quota, (b) immutable DPDPA consent audit records, (c) strict Under-18 (`isMinor`) server-enforced and client-enforced locks, and (d) Section 10.4 categorical telemetry gated strictly on `analyticsOptIn && !isMinor`.
- **Decision:**
  - Implemented deterministic `PlacementEvaluator` + local-only `PendingPlacementStore` (cleared immediately upon Firestore sync, sign-out, or account deletion) so pre-sign-in placement incurs zero LLM/voice cost.
  - Added explicit `isMinor` field (unselected age gate at onboarding) enforced across UI switches, AI prompts (`TutorAiRepository`), `SpeakXRepository`, and `firestore.rules` (blocking `storeTranscripts`/`analyticsOptIn` and preventing post-onboarding `isMinor` downgrade).
  - Added immutable `users/{uid}/consents/{consentId}` subcollection included in `exportUserDataJson()` and `deleteAllUserData()`.
  - Added `SpeakXTelemetry` injectable gateway enforcing Section 10.4 event keys & categorical bands with zero PII, keeping Gradle free of unauthorized analytics SDK dependencies until Phase 6 telemetry wiring.

## DEC-006 — Pure-Kotlin `SpeakXLocalCache` & On-Device Transcript Search (Phase 2 & Phase 4)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 5.1, 6.2, and 8.2 require offline caching of daily tasks/sessions, low-data/offline switches, in-app reduced-motion override, full wipe of personal cache on sign-out, and local-only full-text transcript search without sending queries off-device. Adding a new Room + KSP dependency is blocked by the project's pre-pinned `kotlin = "2.4.21"` vs `googleDevtoolsKsp = "2.3.14"` toolchain.
- **Decision:** Implemented `SpeakXLocalCache` backed by `SharedPreferences` and a pure-Kotlin `LocalCacheJson` codec (zero `org.json` dependency so pure JVM tests execute cleanly on host), storing the latest 20 session summaries, capped transcript entries for offline substring search (`searchLocalTranscripts`), pending sync queue, offline/low-data/reduced-motion flags, and daily voice usage quota counters, with deterministic `clearPersonalDataOnSignOut()`.

## DEC-007 — Inexact Daily Habit Reminders via `AlarmManager.setInexactRepeating` (Phase 2)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Section 6.3 requires opt-in daily reminders capped at <=1/day with easy 7/14-day pause, zero guilt copy, and Android 13+ runtime permission handling without Google Play policy-restricted exact alarm permissions.
- **Decision:** Implemented `DailyReminderScheduler` and `DailyReminderReceiver` using `AlarmManager.setInexactRepeating`, `POST_NOTIFICATIONS` requested only when toggled on in Profile, and strict `shouldDeliverToday()` day-deduplication + `MAX_PAUSE_DAYS = 14`. Zero `SCHEDULE_EXACT_ALARM` permission declared.

## DEC-008 — Server-Only Entitlement Writes & Under-18 Commerce Lock (Phase 7)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 8.5 and 10.7 require server-verified Play Billing entitlements (`users/{uid}/entitlements/{entitlementId}`), 15 min/day Free vs 90 min/day Plus voice caps, `Price shown in Google Play` (never invented rupee strings), and strict exclusion of minors from all paywalls and purchases.
- **Decision:** Added Firestore `UserEntitlement` rules disallowing client `create, update, delete` (`if false`), server callable `verifyPurchase` in `backend/functions`, `BillingEntitlements.canShowPaywall()` gating (`!profile.isMinor && !entitlement.isPlusActive && completedSessionsCount >= 1`), and free-tier voice quota enforcement in `SpeakXViewModel`.

## DEC-009 — Dual Backend Runtime: Firebase Functions v2 & Cloud Run `voice-relay` (Phases 2, 3, 4, 6)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 5, 8.2, 10.2–10.5, and 11 require moving AI orchestration, consent logging, purchase verification, DPDPA export/deletion, scheduled PII scrubbing/media purge, and streaming WebSocket voice guardrails off untrusted clients.
- **Decision:** Implemented 12 TypeScript Cloud Functions v2 callables/schedules in `backend/functions/` (`generateDailyPlan`, `gradeLesson`, `analyzeTurn`, `saveSession`, `buildSessionReport`, `getCurriculum`, `recordConsent`, `verifyPurchase`, `exportMyData`, `deleteMyAccount`, `scrubDevAnalytics`, `purgeExpiredMedia`) with PII redaction (`redact.ts`), plus the containerized Cloud Run WebSocket session/quota/silence/barge-in relay in `backend/voice-relay/`, verified by automated `node --test` suites.


## DEC-006 — Pure-Kotlin `SpeakXLocalCache` & On-Device Transcript Search (Phase 2 & Phase 4)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 5.1, 6.2, and 8.2 require offline caching of daily tasks/sessions, low-data/offline switches, in-app reduced-motion override, full wipe of personal cache on sign-out, and local-only full-text transcript search without sending queries off-device. Adding a new Room + KSP dependency is blocked by the project's pre-pinned `kotlin = "2.4.21"` vs `googleDevtoolsKsp = "2.3.14"` toolchain.
- **Decision:** Implemented `SpeakXLocalCache` backed by `SharedPreferences` and a pure-Kotlin `LocalCacheJson` codec (zero `org.json` dependency so pure JVM tests execute cleanly on host), storing the latest 20 session summaries, capped transcript entries for offline substring search (`searchLocalTranscripts`), pending sync queue, offline/low-data/reduced-motion flags, and daily voice usage quota counters, with deterministic `clearPersonalDataOnSignOut()`.

## DEC-007 — Inexact Daily Habit Reminders via `AlarmManager.setInexactRepeating` (Phase 2)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Section 6.3 requires opt-in daily reminders capped at <=1/day with easy 7/14-day pause, zero guilt copy, and Android 13+ runtime permission handling without Google Play policy-restricted exact alarm permissions.
- **Decision:** Implemented `DailyReminderScheduler` and `DailyReminderReceiver` using `AlarmManager.setInexactRepeating`, `POST_NOTIFICATIONS` requested only when toggled on in Profile, and strict `shouldDeliverToday()` day-deduplication + `MAX_PAUSE_DAYS = 14`. Zero `SCHEDULE_EXACT_ALARM` permission declared.

## DEC-008 — Server-Only Entitlement Writes & Under-18 Commerce Lock (Phase 7)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 8.5 and 10.7 require server-verified Play Billing entitlements (`users/{uid}/entitlements/{entitlementId}`), 15 min/day Free vs 90 min/day Plus voice caps, `Price shown in Google Play` (never invented rupee strings), and strict exclusion of minors from all paywalls and purchases.
- **Decision:** Added Firestore `UserEntitlement` rules disallowing client `create, update, delete` (`if false`), server callable `verifyPurchase` in `backend/functions`, `BillingEntitlements.canShowPaywall()` gating (`!profile.isMinor && !entitlement.isPlusActive && completedSessionsCount >= 1`), and free-tier voice quota enforcement in `SpeakXViewModel`.

## DEC-009 — Dual Backend Runtime: Firebase Functions v2 & Cloud Run `voice-relay` (Phases 2, 3, 4, 6)
- **Date:** 2026-12-09
- **Status:** Accepted & Implemented
- **Context:** Sections 5, 8.2, 10.2–10.5, and 11 require moving AI orchestration, consent logging, purchase verification, DPDPA export/deletion, scheduled PII scrubbing/media purge, and streaming WebSocket voice guardrails off untrusted clients.
- **Decision:** Implemented 12 TypeScript Cloud Functions v2 callables/schedules in `backend/functions/` (`generateDailyPlan`, `gradeLesson`, `analyzeTurn`, `saveSession`, `buildSessionReport`, `getCurriculum`, `recordConsent`, `verifyPurchase`, `exportMyData`, `deleteMyAccount`, `scrubDevAnalytics`, `purgeExpiredMedia`) with PII redaction (`redact.ts`), plus the containerized Cloud Run WebSocket session/quota/silence/barge-in relay in `backend/voice-relay/`, verified by automated `node --test` suites.

## DEC-010 — UI/UX Pro Max Skill Adopted for Upcoming UI Design Update
- **Date:** 2026-12-18
- **Status:** Accepted (Active Knowledge Base for Next UI Update)
- **Context:** The owner directed using `https://github.com/nextlevelbuilder/ui-ux-pro-max-skill` as the UI/UX design knowledge base for SpeakX's next/upcoming UI design update.
- **Decision:** Stored a structured Android/Jetpack Compose reference at `.agent/skills/ui-ux-pro-max/SKILL.md` (covering the `MASTER.md`-first design-system workflow, Priority 1–10 accessibility/touch/layout/color hierarchy, Jetpack Compose stack practices, and Pre-Delivery Checklist) so all upcoming UI design update work follows it alongside SpeakX's existing theme/WCAG audit suite.

## DEC-011 — Appllama Mobile App Design Skills Adopted for Upcoming UI Design Update
- **Date:** 2026-12-18
- **Status:** Accepted (Active Knowledge Base for Next UI Update)
- **Context:** The owner also directed incorporating `https://github.com/Appllama/appllama-skills` (`appllama-usage` and `appllama-app-design-skill`) alongside `ui-ux-pro-max-skill` to govern the upcoming SpeakX UI design update.
- **Decision:** Stored an Android/Material 3/Jetpack Compose adaptation at `.agent/skills/appllama-app-design/SKILL.md` (covering top-app pattern benchmarking, native Android fidelity, strict flow/overlay navigation isolation, concentric corner geometry, 60fps UI-thread motion, component consolidation, and original SpeakX brand identity). Together with `.agent/skills/ui-ux-pro-max/SKILL.md`, it forms the dual design foundation for the Master UI Development Plan.

## DEC-012 - Illustrated journal rebuild

The owner selected the 13 numbered screens under `design-references` as the current scope. These supersede previous feature lists, visual directions and navigation plans. The app retains its package and project identity. Earlier documents and source artwork remain as history.

The app uses one versioned journal, Google or anonymous sign-in, and independent device-only guest practice. The previous optional voice relay was removed. Live speech uses Firebase AI Logic. The app renders unscored coaching tips separately from analyzed audio. No placeholder pronunciation score is credited. The previous account and progress paths are not imported or erased. The new rules intentionally deny old client paths.

The owner requested a direct main update and verified Firebase deployment. No change of billing plan was authorized. The project can release rules independently of the optional callable functions.

## DEC-013 - Authenticate the voice edge

The voice edge now derives the learner identity from a verified Firebase ID token. Android sends the token with edge requests. The gateway JWT check must be disabled for this function because the handler verifies Firebase tokens against Google public keys. Set FIREBASE_PROJECT_ID to the intended Firebase project before deployment. Coordinate the app and edge rollout because older clients lack this header. No production deployment was performed in this change.

---

## DEC-014 — Base Project Confirmation (Phase 1, Q1)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** No `Antigravity AI` folder exists on the Desktop. `https://github.com/pankj2726/SpeakX` (`main`, commit `12bd045`, `v1.0.27`) is a complete Jetpack Compose Android app matching the SpeakX scope.
- **Recommended Default:** Use `pankj2726/SpeakX` (`main`) as the base codebase, fixing its broken CI rules test (`journal.test.mjs:56`) first in Phase 2.

## DEC-015 — Default Launch Language Mode (Phase 1, Q2)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** Base app currently sets `AnchorLanguage.HINDI` as the default in `Models.kt` and `Onboarding.kt`, whereas Master Build Plan proposes `HINGLISH`.
- **Recommended Default:** Switch default launch mode to **Hinglish** (with instant switching among English-first, Hinglish, and Hindi help).

## DEC-016 — First Content Pack Size & Pipeline (Phase 1, Q3)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** Current app has ~12 vocab words, ~5 idioms, 14 chapter lessons (+48 catalog titles), and 124 total questions across 4 files, with no `source`/`licence`/`review_status` metadata.
- **Recommended Default:** Target **500 core words, 100 idioms, 30 lessons across 6 chapters, and ~1,000 validated questions** in `content/v1/`, sourced strictly from open licences (Wiktionary CC BY-SA, Tatoeba CC BY 2.0 FR, Open English WordNet CC BY 4.0) with `review_status: draft` until approved.

## DEC-017 — Google Sign-In Requirement at Launch (Phase 1, Q4)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** Base app already supports both Google Sign-In (Credential Manager + Firebase Auth) and local-only guest mode.
- **Recommended Default:** **Optional Google Sign-In**, local-first storage so all MVP learning features work completely offline while signed out.

## DEC-018 — Voice Conversation Provider & Cost Ceiling (Phase 1, Q5)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** Base app already integrates Gemini Live & Supabase `speakx-voice`, while Master Build Plan specifies free-only / gated voice conversation until approved.
- **Recommended Default:** **Free tier / on-device TTS & STT by default** (`en-IN` with `en-US`/`en-GB` selector); keep paid cloud voice conversation **off or behind a feature flag** until Pankaj approves a monthly cost ceiling.

## DEC-019 — Distribution Channel & Play Store Conflict (`REQUEST_INSTALL_PACKAGES`)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** `AndroidManifest.xml` declares `REQUEST_INSTALL_PACKAGES` for GitHub Releases self-updating, which Google Play Store restricts. Also `DEC-002` flags the active Play Store trademark conflict with *"SpeakX"*.
- **Recommended Default:** Distribute as **APK for testing first**, then **Google Play internal track** after removing `REQUEST_INSTALL_PACKAGES` (or gating updater to a sideload flavor) and resolving brand name (`DEC-002`).

## DEC-020 — Home Screen & RSS Blog Feed Placement
- **Date:** 2026-12-25
- **Status:** **SUPERSEDED by `DEC-023` (2026-12-25)**
- **Context:** Pankaj annotated `06_HOME.png` directly requesting the Home blog/articles feed stay on `Home`, upgraded to a **real articles search engine with pull-to-refresh, real website logos/artwork, and full backend integration**.

## DEC-023 — Locked Screenshot Review Feedback & Missing Screens
- **Date:** 2026-12-25
- **Status:** **LOCKED (Owner Directive — 2026-12-25)**
- **Context:** Pankaj left 21 region comments across `01_WELCOME`, `02_LANGUAGE`, `03_GENDER`, `04_GOALS`, `06_HOME`, `07_LEARN`, `08_LIVE`, and `16_PROFILE`, plus required dedicated **Tutor Selection** and **Avatar Selection** screens.
- **Decision:** All 23 requirements are locked verbatim in `docs/UI_FEEDBACK_LOCK.md`. Reference artwork links: `https://pin.it/6lNMvqSzr` (Welcome & Goals on pure `#FFFFFF`) and `https://pin.it/1XogzCu5R` (Learn chapters/cards). Subscreens & remaining dialogs must be rendered and delivered for visual review before Phase 6 redesign edits begin.

## DEC-024 — Subscreen Review Lock: GitHub Datastore, Dictionary, Real Books, Pronunciation Art & Profile Cleanup
- **Date:** 2026-12-25
- **Status:** **LOCKED (Owner Directive — 2026-12-25)**
- **Context:** Pankaj annotated `subscreens_gallery.md` with 6 architectural & content requirements (`#24`–`#29` in `docs/UI_FEEDBACK_LOCK.md`).
- **Decision:**
  - Create a **GitHub-hosted versioned JSON datastore** (`content/v1/manifest.json` + `chapters.json`, `grammar.json`, `dictionary.json`, `idioms.json`, `pronunciation.json`, `questions.json`) validated before merge and cached offline on device.
  - Convert **Vocabulary Builder → full Dictionary** (offline core + cached live lookup).
  - Add **word-matching open-licence illustrations** for Pronunciation practice (`#24`).
  - **Stories & Books:** list **only verified readable real-world public-domain books** (Project Gutenberg plain text), no placeholders (`#25`).
  - **Grammar:** expand into full study guides + structured lessons + multi-type practice drills (`#27`).
  - **Profile:** remove `Progress Journal`, `Accessibility`, and `Subscription` rows (`#29`). *(Note: reduce-motion preference respects the OS system setting automatically per Master Plan Phase 6.)*

## DEC-021 — Local Storage Strategy (Avoid Room/KSP Mismatch)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** `gradle/libs.versions.toml` pins `kotlin = "2.4.21"` and `googleDevtoolsKsp = "2.3.14"`, blocking Room KSP without upgrading KSP or downgrading Kotlin (`DEC-006`).
- **Recommended Default:** Keep minimal footprint for MVP — consolidate fragmented `SharedPreferences` behind clean repository interfaces (with JSON schema versioning + Firestore sync for chapter progress & `WordReview`) and re-evaluate Room/DataStore only when KSP matches Kotlin.

## DEC-022 — Visual Theme Reconciliation (`DEC-003` vs. SpeakX2 Editorial)
- **Date:** 2026-12-25
- **Status:** Accepted (Approved 2026-12-25)
- **Context:** `DEC-003` (2026-12-09) explicitly noted moving away from warm cream + terracotta palettes, whereas the newer SpeakX2 AI Studio prototype uses warm alabaster (`#FAF9F5`) + terracotta (`#D97757`), and the current Android app uses Journal white/paper + blue (`#268BE3`).
- **Recommended Default:** Keep the current Android **Journal (`Sx.*`) design tokens** for MVP Phase 4 to minimize footprint, consolidate the remaining hardcoded hex colors into `Theme.kt`, and confirm final Light/Dark palette direction before Phase 6 UI polish.

## DEC-025 — Explicit OkHttp Dependency & Direct Ephemeral Gemini Live WebSocket Wiring (`v3.3.0`)
- **Date:** 2026-12-27
- **Status:** Accepted (`v3.3.0`)
- **Context:** `VoiceController.startLiveCall` needed a direct bidirectional WebSocket transport for `BidiGenerateContentConstrained` using short-lived `auth_tokens/...` minted by Appwrite (`https://speakx-voice-tutor.sfo.appwrite.run`) or Supabase (`speakx-voice`), avoiding WebSocket proxy boundaries and keeping `GEMINI_API_KEY` off the APK.
- **Decision:** Declare `implementation(libs.okhttp)` explicitly in `app/build.gradle.kts` (Apache-2.0, already declared in `gradle/libs.versions.toml` and pulled transitively by Coil — zero new binary cost or paid service). Wire `VoiceController.startLiveCall` to try `GeminiLiveTokenClient` (Appwrite first, then Supabase) → `EphemeralGeminiLiveWs` → Firebase AI Logic → direct turn loop fallback. Only non-secret public endpoints (`APPWRITE_PROJECT_ID`, `APPWRITE_VOICE_URL`) are placed in `BuildConfig`.

## DEC-026 — Zero-Manual-Key Voice Hardening, Play Integrity App Check & Daily Quotas (`v3.4.0`)
- **Date:** 2026-12-27
- **Status:** Accepted (Approved `zero_manual_key_voice_plan.md`)
- **Context:** Research confirmed end-user personal Gemini OAuth (`peruserquota` / AI Ultra pilot / silent GCP project creation) is blocked for third-party consumer voice apps. Audit uncovered blank `recaptcha_site_key` disabling App Check in release builds, zero per-user daily quotas, anonymous guests accepted on `live_token`, and 4 untracked Supabase tables.
- **Decision:** Add `firebase-appcheck-playintegrity` (Firebase BoM `35.1.0`, Apache-2.0, zero cost) alongside reCAPTCHA in `AppCheckInstaller.kt` (`play` flavor uses Play Integrity directly; `sideload` falls back when `recaptcha_site_key` is blank). Track `app_secrets`, `user_voice_accounts`, `coach_memories`, `coach_turns`, and `user_voice_quotas` with strict RLS (service-role only) and atomic `SECURITY INVOKER` RPC `consume_voice_quota`. Require non-guest Google sign-in for cloud Gemini actions, cap daily free limits (`live_token=2`, `tts=30`, `start_session=5`, `live_turn=20`), tighten ephemeral TTL to `10 min`, propagate `X-Firebase-AppCheck`, drop unused `x-speakx-token`, remove `"Gemini API Key (Optional)"` from `TutorSelectionScreen`, and fix stale `DEC-018` / `gemini-2.5-flash-preview-tts` references.

## DEC-027 — Reconcile Google AI Studio Gemini Voice Push (`304bdff2`) with Locked Signing & `v3.4.0` Hardening (`v3.5.0`)
- **Date:** 2026-12-27
- **Status:** Accepted (`v3.5.0`)
- **Context:** Commit `304bdff2` from Google AI Studio pushed valuable Gemini voice & auth upgrades (Firebase AI Logic `liveModel` primary, `gemini-4-hydrogen` / `gemini-3.5-flash-lite` streaming failover, `gemini-3.1-flash-tts-preview`, real `recaptcha_site_key`, silent `GetGoogleIdOption` auto sign-in, `AuthStateListener` + `key(sessionKey)`, `isActiveSignedInUser`, WebSocket error-frame parsing, ProGuard keep rules, backup exclusions, `JSONObject` export), but branched before `v3.4.0` and removed `play`/`sideload` flavors, locked `TEST_*` CI signing workflows, `firebase-appcheck-playintegrity`, `LiveTokenOutcome`, broker quota hardening, and changed `firestore_database_id` to `ai-studio-android-speakx-d0194792-c1bc-4b9c-85d8-d4101925569b`.
- **Decision:** Keep all valid AI Studio voice/auth/security improvements while restoring the locked `signingConfigs`/`buildTypes`/`productFlavors`/`production.yml`/`test-release.yml` (exact SHA-256 `2a0fe977...`), `firebase-appcheck-playintegrity`, `LiveTokenOutcome` + `X-Firebase-AppCheck`, broker hardening (`voiceGuard.mjs`, `main.js`, `memorySkill.ts`), and keeping existing `firestore_database_id` (`ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759`) until the owner explicitly confirms any database switch. Adopt AI Studio's `recaptcha_site_key` (`6LeG_z0uAAAAAL6FXROTw1SPmt4pNMWKOTMbOlxE`).

## DEC-028 — Bind Both Firestore Databases Together (`v3.6.0`)
- **Date:** 2026-12-27
- **Status:** Accepted (Owner directive: "bind both together")
- **Context:** SpeakX has both the existing primary Firestore database (`ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759`) and the newer AI Studio Android SpeakX database (`ai-studio-android-speakx-d0194792-c1bc-4b9c-85d8-d4101925569b`).
- **Decision:** Register both databases in `firebase.json` sharing `firestore.rules`; add `firestore_database_id_secondary` in `firebase_applet_config.xml`; mirror writes/deletes best-effort in `UserRepository` (`saveMeta`, `saveWordToLibrary`, `removeWordFromLibrary`, `create`, `save`, `erase`); backfill secondary → primary in `create`/`observe` only when primary is absent or secondary has strictly more progress (`shouldPreferSecondary`, loop-free); and recursively delete user data from both databases in `backend/functions/src/index.ts` (`Promise.allSettled`).

