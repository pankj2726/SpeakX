# Release Checklist (`docs/RELEASE.md`)

Tracks Section 11.5 (CI & promotion) and Section 19 (Definition of Done). Root `RELEASE.md` documents the `qaRelease` throwaway signing workflow; this document governs full product release readiness.

## Release Stages
1. **Pull Request & Branch Gate:** Content validator (`content/validate-content.test.mjs`), Cloud Functions & Voice Relay backend tests (`backend/functions/test/functions.test.mjs`, `backend/voice-relay/test/relay.test.mjs`), Firestore Emulator rules tests (`firestore.test.js`), JVM unit/audit tests (`:app:testDebugUnitTest`), and APK build pass.
2. **Develop / Internal (`speakx-dev`):** Deploys backend (`backend/functions`, `backend/voice-relay`) to `speakx-dev` and distributes internal test build (never ships to public users).
3. **Production (`speakx-prod`):** Triggered only on release tag after owner sign-off; promoted strictly through **Internal Testing -> Closed Testing -> Production** in Google Play Console.

## Automated Engineering Gates (Verified in Repo / CI)
- [x] Phase 0–8 client Kotlin/Compose code, pure-Kotlin local cache, inexact daily reminders, progress rules engine (300/day XP cap, 1/week Streak Freeze, 3-session CEFR gate), pronunciation diagnostics, parallel turn analysis, weekly summary calculator, Play Billing entitlement guard, and Play-compliant manifests implemented.
- [x] Versioned content catalog (`content/curriculum/launch-catalog-v1.json`, `content/voices/voices-v1.json`, `content/prompts/*`, `content/testdata/*`) validated by automated tests.
- [x] Server Cloud Functions v2 (`backend/functions`) and Cloud Run streaming Voice Relay (`backend/voice-relay`) implemented with App Check enforcement hooks, redaction, telemetry allowlist, and automated tests.
- [x] Zero prohibited APIs (`signInAnonymously`, `signInWithEmailAndPassword`, `SCHEDULE_EXACT_ALARM`, `READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`, Anthropic branding) in client or backend source.
- [x] Static audits (`SourceAuditTest`, `ContrastAuditTest`, `TokenRolesTest`, `WindowClassBreakpointTest`, `DesignSystemTest`) and Firestore Emulator rules tests pass.

## Owner, Console & Legal Sign-Off Gates (Required Before Store Release)
- [ ] **DEC-002 Naming Decision:** Finalize original brand name, update `applicationId` from `com.speakx.tutor` / `app.placeholder.speakx.dev`, and update Firebase app registrations & store listing.
- [ ] **Live Cloud Deployment & Secrets:** Provision `speakx-dev` and `speakx-prod` Firebase projects, Cloud Run `voice-relay`, Cloud Scheduler triggers (`scrubDevAnalytics`, `purgeExpiredMedia`), Play Developer API credentials, and GitHub secrets (`GOOGLE_SERVICES_JSON`).
- [ ] **Physical Device E2E Verification:** Run TalkBack, Accessibility Scanner, 200% scaling (Latin & Devanagari), reduced-motion, and live 30-minute voice latency telemetry (`median <1.2s Wi-Fi / <2.0s 4G`) on 3–4 GB RAM physical devices.
- [ ] **Closed Beta & Billing Purchase Test:** Complete closed beta with 10–20 learners (crash-free >=99.5%), verify live Google Play test purchases/grace periods/cancellations, and confirm voice bake-off sign-off (`docs/research/voice-bakeoff.md`).
- [ ] **Play Store Data Safety & Legal Review:** Complete Google Play Data Safety declaration matching `docs/PRIVACY.md` Section 4 and obtain legal counsel sign-off for Privacy Notice, consent text, Terms of Service, under-18 policy, and Grievance Officer contact details.
- [ ] **Owner Release Approval:** Final explicit sign-off by project owner (Pankaj).
