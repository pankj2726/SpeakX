# SpeakX illustrated journal

The current release implements the thirteen numbered designs in native Android. See [DEC-012](DECISIONS.md) and the [build and verification guide](../README.md). Remaining release checks include device audio, Google sign-in, live AI access and the optional Cloud Functions deployment.

## Current development

See [the project audit](PROJECT_AUDIT_2026-12-21.md) and [the new development plan](DEVELOPMENT_PLAN_2026-12-21.md). The first implementation secures voice-edge identity.

## Historical plan

# SpeakX — Project Plan (Placeholder Working Name)

*Status: Phases 0–8 Engineering Deliverables Complete · Owner Console, Legal & Live Calibration Checkpoints Open · Master Specification: `public/assets/aistudio/SpeakX_Master_Build_Prompt_da772967.md` v1.0 · December 2026*

> **Working Name Notice:** "SpeakX" (`com.speakx.tutor`) is retained strictly as an internal placeholder until the Section 16.1 naming decision (`DEC-002`) is resolved by the owner.

## 1. Mission & Product Definition

SpeakX helps Indian learners speak and write English with confidence in real-life situations: job interviews, office emails and meetings, customer calls, college presentations, neighborhood and family conversations, and everyday errands. It acts as a patient, always-available AI English coach that listens, corrects gently, explains in English, Hinglish, or Hindi, and builds a sustainable daily habit.

### Target Personas
- **Campus student (18–22, Tier 1–3):** Interviews, presentations, speaking confidence; budget-constrained; Hindi/regional-first background.
- **Early-career job seeker (20–28):** HR calls, interviews, formal emails; price-sensitive; intermittent mobile data.
- **Working professional (25–40):** Office emails, meetings, client calls; time-poor; prefers concise 5–10 minute sessions.
- **Homemaker / small-business owner (25–50):** Everyday conversation, customers, school meetings; values warmth and Hinglish explanations.
- **Teen learner (13–17):** School English and speaking; requires strict under-18 safeguards and verifiable parental consent before optional data flows.

### Core Differentiators
1. **Daily speaking volume at low cost:** Real turn-based voice partner, not only drills.
2. **Intelligibility-first feedback:** Clarity of sounds, rhythm/stress, and pace/pauses (0–100), never penalizing Indian accents.
3. **Bilingual scaffolding:** Switchable English, Hinglish, and Hindi explanations on any screen.
4. **Register mastery:** Casual, family, formal, business, interview, and specialized workplace registers taught with context and Indian English contrast notes.
5. **India-first economics:** Generous free tier (at least one full session/day), Google Play rupee pricing, low-data mode, and smooth performance on 3–4 GB RAM Android devices.

### Version 1 Out of Scope
- Live human tutors
- Full IELTS or TOEIC exam simulation
- Public leaderboards or social feeds involving minors
- Target languages other than English

---

## 2. Repository Layout & Workspace Mapping (Section 12)

Target layout from the Master Build Prompt and how it maps to this AI Studio Android workspace:

```text
.
├── app/                     # Existing Android application module (kept at root for AI Studio / Gradle CI compatibility; see DEC-001)
├── android/
│   ├── app/                 # Target architecture notes & migration map to root :app
│   ├── core/                # Planned :core:{ui,data,network,audio,common} module extraction
│   └── feature/             # Planned :feature:{onboarding,placement,home,lessons,conversation,games,history,settings,billing}
├── backend/
│   ├── functions/           # Cloud Functions (2nd gen TypeScript) stubs
│   ├── voice-relay/         # Cloud Run streaming WebSocket voice relay stubs
│   └── rules-tests/         # Firestore & Storage rules verification (links to root firestore.rules & firestore.test.js)
├── content/
│   ├── curriculum/          # Versioned lesson briefs & reviewed lessons (A1–B2, 3 launch registers)
│   ├── prompts/             # Versioned AI system & analysis prompt templates
│   ├── schemas/             # JSON Schemas for turn analysis, lesson grading, lesson briefs
│   ├── voices/              # Invented AI voice catalog metadata (pending Phase 3 bake-off)
│   ├── testdata/            # Golden sets (code-mixed, intelligibility, register)
│   └── pronunciation-focus.json
├── docs/
│   ├── PROJECT_PLAN.md      # This file
│   ├── AGENTS.md            # Engineering agent rules and reporting format
│   ├── DECISIONS.md         # Architecture, naming, and conflict resolution log
│   ├── RELEASE.md           # Release gates and launch checklist
│   ├── PRIVACY.md           # Draft DPDPA 2023 notice, consent tiers, and telemetry rules
│   ├── research/
│   │   ├── competitors.md   # Verified competitor ledger (Section 2)
│   │   ├── voice-bakeoff.md # Phase 3 TTS/STT provider evaluation template
│   │   └── assets.md        # Third-party asset & license register (Section 16.2)
│   └── design/
│       └── tokens.md        # Platform Board two-pass design token draft (Section 13)
└── .github/workflows/       # CI & release workflows
```

---

## 3. Phased Execution Plan (Section 15)

| Phase | Scope | Key Deliverables | Definition of Done |
| --- | --- | --- | --- |
| **0. Foundation** | Docs, repo layout, naming decision, Firebase env plan, design tokens, privacy draft, competitor evidence | `docs/*`, `content/*`, `backend/*`, Platform Board Compose migration, zero Anthropic-derived code/assets | Build & audits pass; **Owner approves final brand name (`DEC-002`)** |
| **1. Auth & Profile** | Credential Manager Google Sign-In, `users/{uid}`, consent v1, placement before sign-in, account deletion, Privacy Center, Under-18 mode | Sign-in + pre-sign-in placement + immutable `consents` + Under-18 locks + rules tests + delete/export flow | App & Firestore emulator tests pass; **Owner reviews live Google Sign-In & deletion E2E** |
| **2. Curriculum & Daily Plan** | Content pipeline, 120 A1–B2 lessons (3 registers), 5-part loop, daily board, WorkManager reminders | Versioned lessons, Room cache, daily 3-task plan, reminder limits | Lessons publish as versions; daily plan caches offline; max 1 respectful reminder/day |
| **3. Voice & Accent** | Provider bake-off, 6–8 invented AI voices, tone controls, intelligibility scorer, audio cache | `voice-bakeoff.md` signed off, voice catalog, intelligibility diagnostics | **Owner approves voice choices**; scorer aligns with teacher-labeled set |
| **4. Conversation Engine** | Cloud Run voice relay, barge-in, parallel turn analysis JSON, summaries/reports, local transcript search | Streaming pipeline (<1.2s Wi-Fi / <2.0s 4G median), 6 session types | 30-minute session completes reliably; median latency meets target |
| **5. Games** | 5 v1 games (Register Sorter, Say It Right, Sentence Rebuild, Spot the Slip, Hinglish Bridge) | Offline cached drills + reduced-motion variants | All 5 games meet Section 6.4 acceptance criteria |
| **6. Telemetry & Dev Data** | Consent-gated analytics taxonomy, `speakx-dev` BigQuery export, redaction/scrubbing & retention jobs | Strict event taxonomy enforcement, 30/90-day lifecycle rules | **Owner signs off privacy checklist**; zero untaxonomized or PII events |
| **7. Monetization** | Google Play Billing (Free + Plus), backend purchase verification, Restore purchases, cost guardrails | Verified `entitlements`, non-dark-pattern paywall after 1 full session | **Owner approves pricing**; test purchases, grace periods, cancellations verify end-to-end |
| **8. Beta & Launch** | Closed beta (10–20 learners), bug bash, Play Data Safety form, Accessibility Scanner & TalkBack pass | Verified store listing (approved brand name), release gate audit | Crash-free >=99.5%, latency & accessibility pass, **Owner approves release** |

### Mandatory Owner Checkpoints
1. **After Phase 0 (Current Blocking Gate):** Brand naming decision (Section 16.1) + Platform Board design tokens & prototype migration sign-off (Section 13).
2. **After Phase 3:** Voice catalog and TTS/STT provider selection (`docs/research/voice-bakeoff.md`).
3. **After Phase 6:** Privacy & DPDPA compliance checklist sign-off (`docs/PRIVACY.md`).
4. **Before Phase 7:** Rupee pricing, free caps, and student plan approval.
5. **Before Phase 8:** Store listing, verified claims, and legal review completion.
