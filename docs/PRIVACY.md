# Current journal data model

The new app saves preferences, avatar, optional Google name and email, account identifier, completed lessons, practice totals, streaks, skill scores and up to 14 activity dates. These support the journal, profile and learning history. Device guest data stays in private app storage until erased. Signed-in data syncs to the named Firestore database. The app sends audio and interview text for requested cloud coaching. The journal does not store recordings or transcripts. Guest narration uses the device TTS engine. No new analytics or ad SDK is enabled.

## Historical design notes

# Privacy, Consent & Data Governance Specification (`docs/PRIVACY.md`)

> **STATUS: ENGINEERING SPEC COMPLETE — REQUIRES LEGAL COUNSEL REVIEW BEFORE BETA (Section 8.3 & Section 16.5)**

## 1. Governing Principles
- Built for compliance with India's **Digital Personal Data Protection Act, 2023 (DPDPA)** and Google Play User Data / Data Safety / AI-generated content policies.
- Voice audio and learner text are treated as personal data. Never logged to device logs, Crashlytics, or analytics.
- Consent prompts are presented in plain English and Hindi with un-preselected, granular toggles and an accessible Privacy Center in Settings.
- Zero third-party advertising SDKs (`AdMob`, ad IDs, cross-app tracking) in v1.

## 2. Consent Tiers (Section 10.1)

| Tier | Purpose | Production Default | Tester Default | Withdrawal Path |
| --- | --- | --- | --- | --- |
| **Core Service** | Account auth, lessons, sessions, progress | Required | Required | Delete account |
| **Voice Storage** | Retain learner voice clips for playback | Off | Off | Settings -> Privacy Center |
| **Product Analytics** | Pseudonymous (salted-hash UID) usage & crash patterns | Off (opt-in) | Opt-in testers only | Settings -> Privacy Center |
| **Development Transcripts** | Share redacted transcripts with `speakx-dev` to improve tutor | Off | Off unless opted in | Settings -> Privacy Center |
| **Marketing Messages** | Not used in v1 | Off | Off | N/A |

Every consent update writes an immutable audit record under `users/{uid}/consents/{id}` with `choice`, `consentVersion`, and server `timestamp`.

## 3. Data Retention & Automatic Purge Jobs (Pending Counsel Confirmation)

| Record | Retention Window | Learner Control |
| --- | --- | --- |
| Profile & tone settings | Until account deletion | Edit anytime |
| Lesson progress | Until account deletion | Reset per register |
| Session summaries & reports | Until account deletion | Delete single session or all |
| Turn transcripts | 12 months (if enabled), then auto-purged | Toggle off / delete single or all |
| Learner voice audio | 30 days (only if voice storage opt-in is on), then purged by scheduled `purgeExpiredMedia` | Toggle off / delete per clip |
| Tutor TTS audio | Not stored on server; cached locally only for offline lessons | Clear device cache |
| Dev BigQuery / Dev Storage | 90 days (BigQuery), 30 days (dev redacted audio bucket) | Withdrawing consent stops export; deletion removes records |

## 4. Google Play Data Safety Matrix (Section 10.9)

| Data Type | Collected | Purpose | Shared with 3rd Parties | Optional | Ephemeral / Encrypted in Transit | User Deletion Supported |
| --- | --- | --- | --- | --- | --- | --- |
| Account info (Name, Email, Firebase UID) | Yes | App functionality, Account management | Firebase Auth & Cloud Firestore (processor only) | No (Core) | Encrypted in transit (TLS) & at rest | Yes (`deleteMyAccount` + in-app Delete All) |
| Audio recordings (microphone voice turns) | When using voice coach | App functionality (streaming STT/tutor response) | Gemini / Cloud Run Voice Relay (transient processing unless Voice Storage opt-in) | Yes (text coach fallback available) | Encrypted in transit; ephemeral unless opted in | Yes (per-session delete & full account deletion) |
| User-generated learning text (transcripts, drafts, answers) | When practicing | App functionality, personalization | Gemini AI processor only (no ad sharing) | Transcript storage optional (locked off <18) | Encrypted in transit & at rest | Yes (`deleteSessionAndTurns` & full deletion) |
| Purchase tokens & entitlement status | When subscribing (adults 18+ only) | Subscription entitlement verification | Google Play Billing verification | Yes (Free Core needs no purchase) | Encrypted in transit; server-only write rules | Yes (account deletion removes entitlement link; Play manages billing history) |
| App interactions & latency buckets (`session_started`, `voice_latency_sampled`, etc.) | Opt-in only (adults 18+) | Analytics & latency monitoring | None beyond first-party telemetry pipeline | Yes (unselected by default, locked off <18) | Encrypted in transit; salted/categorical only | Yes |
| Contacts, precise location, SMS/call logs, ad IDs, health data | **No** | Not collected | Never | N/A | N/A | N/A |

## 5. Approved Analytics Event Taxonomy (Section 10.4)
Only these events and bounded/categorical parameters are permitted:
- `session_started`: `session_type`, `length_bucket`, `tone_persona`, `accent_target`
- `session_completed`: `session_type`, `duration_bucket`, `intelligibility_band` (`low` | `mid` | `high`)
- `session_abandoned`: `session_type`, `stage` (`setup` | `warm-up` | `core` | `wrap-up`), `reason_code`
- `lesson_completed`: `register`, `level`, `lesson_version`
- `game_completed`: `game_id`, `rounds`, `accuracy_band`
- `daily_plan_completed`: `tasks_done`, `tasks_total`
- `voice_latency_sampled`: `stage`, `p50_ms_bucket`
- `paywall_viewed`: `placement`, `plan_shown`
- `purchase_completed`: `plan_id`, `price_band` (never raw price)

**Strictly Prohibited in Telemetry/Logs:** names, emails, phone numbers, Aadhaar/ID numbers, passwords, OTPs, bank/card numbers, home addresses, precise location, contacts, raw audio, transcripts, free text, or accent-identifying scores.

## 6. Under-18 Protections (Section 10.7)
- Age is requested during sign-up (never inferred from conversation).
- Learners under 18 are locked in code and Firestore security rules to **Core Service only**: zero voice storage, zero development transcript sharing, zero optional analytics, zero purchase prompts/paywalls, and school-appropriate tutor prompt constraints (`content/prompts/minor-mode-addendum-v1.txt`).

## 7. Learner Rights & Deletion / Export
- **Export:** In-app JSON export (`exportUserDataJson`) plus server callable `exportMyData`.
- **In-App Account Deletion:** Deletes local device cache (`clearPersonalDataOnSignOut`), clears pending pre-sign-in state, and deletes all `users/{uid}` subcollections & Cloud Storage media (`deleteMyAccount` + client cleanup).
- **Grievance Officer:** *[Placeholder — owner to confirm grievance officer name and contact email with legal counsel before closed beta].*
