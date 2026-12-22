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
