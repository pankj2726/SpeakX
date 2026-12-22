# SpeakX project audit

## Scope and evidence

Baseline commit `a1257258184271d6ce3bba4b99a58cc5f1c625fa`, Android source, Firebase Functions and rules, Supabase edge source, content and build configuration. This is a source audit. No production database, deployed functions, usage metrics or physical microphone session was verified. A configured integration may be unavailable in a particular installation. Local features can work without a backend.

Status meanings: **Integrated** calls a real service in source; **Local** runs on device; **Fallback** substitutes canned or heuristic results; **Gap** is missing or incomplete. Integration status does not establish live deployment.

## Feature and tool inventory

| Area | Implementation and status | Gap / verification needed |
|---|---|---|
| Welcome and onboarding | Local Compose screens in `Onboarding.kt` | Verify restoration and accessibility on devices |
| Language, goal, gender | Local preferences and profile synchronization in `UserRepository.kt` | Validate hydration on a second device and account switching |
| Google sign-in | Integrated Firebase Auth | Requires correct OAuth client and signing fingerprints on device |
| Guest sign-in | Integrated Firebase anonymous Auth with local/offline paths | Offline guest has no verified cloud identity; verify account linking and recovery |
| Phone authentication | Gap in current onboarding source | No complete phone verification flow found |
| Home dashboard | Local progress and recommendations in `Learn.kt`, `FreshContentEngine.kt` | Estimates and recommendations are rule based |
| Course catalog | Bundled structured catalog and `CatalogParser.kt`; Firebase content function also exists | Verify content versioning and actual remote refresh |
| Level selection A1–C2 | Local catalog navigation | Level selection is self reported, not a validated placement test |
| Chapters and lessons | Local `ChapterCurriculum.kt`, `ChapterLearn.kt` with questions and unlocks | Small built-in curriculum; chapter progress is device scoped |
| Lesson completion | Local chapter flags and journal activity | Cross-device mastery reconciliation missing; duration can be estimated |
| Daily challenge | `CoachBackend.kt` tries callable and AI generation, then deterministic seed | Seed is usable but not personalized; expose source and retry behavior |
| Grammar exercises | Local choices and fixed answer checking | Limited coverage; add item quality review and explanations |
| Pronunciation capture | Device recorder and cloud analysis path | Requires real microphone and deployed service verification |
| Pronunciation feedback | Integrated AI analysis with fallback | Model judgments are uncalibrated; distinguish unavailable scores from measured feedback |
| Live speaking | `VoiceController.kt` and `LiveAudio.kt` use Firebase AI live sessions and PCM audio | Verify permissions, input levels, interruptions, latency and physical audio |
| Turn-based voice fallback | Supabase edge `live_turn` processes audio and returns text and TTS | Requires deployed edge and secrets; identity verification added in this work |
| Voice initialization | Supabase provisioning and Firebase identity | Old edge deployment may still trust caller-supplied identity until updated |
| Voice playback | Firebase AI TTS, edge/callable and device TTS fallback | Device voice quality and model availability vary |
| Coach personas and voices | Local `VoiceCoaches.kt` and preferences | Verify voice selection across devices |
| Coach memory | Supabase `coach_memories` and `coach_turns` | Previously caller UID could select another user's memory; source fix needs deployment. Retention and deletion need work |
| Bilingual coaching | Prompt instructions and language preferences | Evaluate Hindi/Hinglish correctness with native reviewers |
| Roleplay / interview | Voice session and feedback callable with heuristic fallback | No calibrated rubric or verified scoring |
| Stories and listening | `StoryFeedRepository.kt` network feeds and local fallback; TTS playback | Feed availability, rights and offline cache need verification |
| Blog and news | `BlogFeedRepository.kt` external feeds and curated fallback | No owned publishing backend; external links and feed failures need testing |
| Saved library and likes | Local state; library writes to Firestore | Remote saved-word hydration incomplete; likes are local |
| Word lookup | `WordLookupHelper.kt` network lookup/translation and local fallback | External service reliability and language coverage vary |
| Course resources | `RealCourseResources.kt` links to external learning material | Link quality depends on third parties |
| Progress dashboard | `ProgressEngine.kt` computes streaks and scores from journal | Heuristics are not CEFR assessments; inferred activity duration can distort totals |
| Journal | Firestore owner-scoped journal and local persistence | Async failures and conflict handling need stronger observability |
| Profile and settings | Local preferences with Firestore writes | Some metadata hydrates locally only; clear/reset coverage incomplete |
| Account deletion | Firebase callable deletes auth user and parent document | Firestore subcollections and Supabase memory can remain; high-priority privacy gap |
| Firebase callable backend | `backend/functions/src/index.ts` provides content, challenge, pronunciation, roleplay, speech and live-turn operations | Auth/App Check configured in source; deployed versions and secret availability unverified |
| Firebase rules | `firestore.rules` restricts user paths and validates journal | Review preference/library field bounds and deletion tests |
| Supabase edge and database | Real service calls, server Gemini key and memory tables | Verify deployed permissions, RLS, service-role configuration, quotas and retention |
| Updates | `AppUpdateChecker.kt` checks GitHub releases and downloads APKs | Verify install and signing on device; release availability is external |
| Navigation and UI | Compose tabs, dialogs, avatars, theme and illustrations | Local UI needs no backend; verify accessibility and layout on real screens |
| Build and tests | Gradle unit tests, Functions tests, Firestore rules tests and release workflows | Emulator and end-to-end deployment tests remain essential |
| Analytics and billing | No complete product analytics or billing flow established in audited code | Do not infer subscriptions or metrics from labels |

## Research comparison

| Evidence | Current gap | Development response |
|---|---|---|
| [CEFR companion volume](https://rm.coe.int/cefr-companion-volume-with-new-descriptors-2020/16809ea0d4) describes interaction and phonological control | Local scores lack validated descriptors | Build task rubrics around intelligibility and interaction; calibrate with human ratings |
| [Pronunciation instruction meta-analysis](https://academic.oup.com/applij/article-abstract/36/3/345/2422438) examines instructional effects | Feedback quality and long-term change are unmeasured | Add repeated targeted practice and pre/post transfer tasks |
| [Computer-assisted pronunciation training review](https://www.cambridge.org/core/journals/recall/article/computerassisted-pronunciation-training-a-systematic-review/71E786F7DFC99727837909FDED7A2320) | General AI feedback is not a validated pronunciation measure | Separate audio quality, word recognition and prosody; test against raters |
| [Oral corrective feedback meta-analysis](https://kazuyasaito.net/SSLA2010.pdf) | Feedback varies by model and fallback | Give actionable corrections, a retry and delayed checks |
| [Adult L2 vocabulary training review](https://www.cambridge.org/core/journals/studies-in-second-language-acquisition/article/review-of-laboratory-studies-of-adult-second-language-vocabulary-training/18F0A5D1FFC829CE05931B2EEE83124A) | Saved words do not provide spaced retrieval | Schedule recall and review based on outcomes |
| [Firebase token verification](https://firebase.google.com/docs/auth/admin/verify-id-tokens) and [Supabase function authentication](https://supabase.com/docs/guides/functions/auth) | Edge formerly trusted a caller UID | Verify signed Firebase tokens and derive identity server-side |
| [Firestore deletion behavior](https://firebase.google.com/docs/firestore/manage-data/delete-data) | Parent deletion leaves subcollections | Implement explicit recursive and cross-service deletion with tests |

These studies inform design choices. They do not establish that SpeakX improves proficiency. Measure outcomes in a consented pilot before making efficacy claims.

## Priorities

**P0** Verify identity at the voice edge, secure database access, and implement complete account deletion. The identity change is implemented in source in this work. Deployment is pending.

**P1** Verify real-device voice and fallback behavior; create a human-rated evaluation set; make scores and fallback provenance explicit; sync progress and saved words per account.

**P2** Expand level-aligned content, add spaced retrieval, improve accessibility and establish opt-in evaluation and operating budgets.

## Change and verification

The Android edge client now sends a Firebase ID token. The Supabase edge verifies signature, issuer, audience, expiry and identity before processing requests. Caller-supplied UIDs no longer select memory. The function requires `FIREBASE_PROJECT_ID` and must run with Supabase gateway JWT verification disabled because Firebase tokens are verified in the handler. Existing clients require a coordinated rollout.

`node --test backend/supabase/tests/firebaseAuth.test.mjs` passed four tests using generated RSA keys. These are local tests and do not verify Google key retrieval, a deployed edge, or a real Firebase session. Android verification results are recorded in the development plan.

Privacy impact: the voice edge receives a Firebase ID token for authentication, and derives UID and anonymous status from it. No new learner content is collected. Cost impact: no new vendor or paid service introduced. Production costs depend on existing usage.

Open owner decisions include production rollout timing, retention policy and the human evaluation pilot budget.

## Additional operational findings

The checked-in repository does not establish deployed Supabase table policies or migrations for the voice tables. Verify them directly in the target environment. Anonymous accounts can still generate cost, so signed identity alone does not prevent abuse. Add server-side request limits and spending alerts. The verifier does not check token revocation; use a revocation strategy if immediate account disablement is required.

Firebase Functions tests cover deterministic content, model fallbacks, input validation and basic deletion. Android tests cover feature logic, journal, progress, audio helpers and update checks. Neither proves actual microphone capture, external service availability or learning outcomes. Firestore emulator tests and deployed integration tests remain separate release gates.

The app also contains App Check installation variants, Google authentication helpers, audio recording and playback utilities, custom icons, motion and theme components. These are infrastructure and presentation tools. They do not by themselves supply speech assessment or remote storage.

## Research use

The CEFR descriptors are a framework for designing observable tasks. The pronunciation and corrective feedback reviews support practice and feedback design, with results dependent on study design and measurement. Vocabulary research motivates spaced retrieval. None provides a ready-made accuracy estimate for the current model or Indian English learners. The proposed pilot should compare outcomes with an appropriate baseline and assess transfer over time.

## Follow-up development

Saved words now support a local, self-rated spaced review session. Page entry has a reduced-motion-aware animation. Scheduling has unit tests. Device visual validation, cross-device review sync and review-history deletion remain open.
