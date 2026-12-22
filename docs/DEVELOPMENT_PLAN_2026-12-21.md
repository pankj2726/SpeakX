# SpeakX development plan

See the [project audit](PROJECT_AUDIT_2026-12-21.md) for evidence and research. Milestones are proposed and depend on verification.

## 1. Secure the existing voice service

- [x] Verify Firebase ID tokens at the Supabase edge and send them from Android.
- [x] Test valid, invalid, expired and forged tokens locally.
- [ ] Review Supabase table policies, restrict direct access and establish per-user rate and spending limits.
- [ ] Implement complete account deletion across Firestore subcollections and Supabase, with retryable cleanup and tests.
- [ ] Configure the Firebase project ID on the edge and coordinate a tested rollout with the updated app. Confirm deployed behavior with two test accounts.

## 2. Make voice reliable

- [ ] Test real Android microphones on supported OS versions with permission denial, Bluetooth, interruptions, backgrounding and poor connectivity.
- [ ] Track session start success, latency and fallback reason with consent and without raw audio or transcripts.
- [ ] Show clear states for live, turn-based, offline and unavailable coaching.
- [ ] Define a repeatable scripted audio test set and device acceptance criteria.

## 3. Make feedback trustworthy

- [ ] Define CEFR-aligned interaction and intelligibility rubrics with qualified reviewers.
- [ ] Collect consented evaluation samples across Indian English accents and levels.
- [ ] Compare automated feedback with blinded human ratings and report disagreement.
- [ ] Separate unscored tips from validated measures and add targeted retries.
- [ ] Pilot pre/post speaking tasks and delayed transfer checks before claiming improvement.

## 4. Build durable learning

- [ ] Sync chapter progress, saved words and preferences per account with conflict handling.
- [ ] Add spaced retrieval for saved vocabulary and track recall over time.
- [ ] Expand reviewed lessons and scenarios across levels, with explanations and examples.
- [ ] Verify Hindi and Hinglish explanations with bilingual reviewers.

## 5. Release responsibly

- [ ] Run emulator security tests, integration tests and accessibility checks.
- [ ] Review data retention, consent, age protections and operational budgets.
- [ ] Conduct a limited pilot with explicit success criteria and rollback procedures.
- [ ] Release only after deployment and device checks pass.

## Acceptance gates

- Security: two independent test accounts cannot read or modify each other's voice memory. Missing, expired and forged tokens fail before model or database calls. Verify direct database access is denied to unprivileged clients.
- Voice: on a device matrix, record session start success, time to first audio, interrupted turns and recovery under network loss. Set release thresholds after measuring a baseline.
- Feedback: compare blinded reviewer ratings with system results by proficiency and accent. Publish disagreement and uncertainty, then decide whether numeric scores are justified.
- Learning: measure delayed vocabulary recall and transfer to an unfamiliar speaking task. Establish pilot size and success thresholds before enrollment.
- Operations: rehearse rollback, account deletion and data retention. Set cost ceilings and alerts before a public rollout.

## Verification and decisions

Run `node --test backend/supabase/tests/firebaseAuth.test.mjs` for the edge verifier and `./gradlew :app:testDebugUnitTest --console=plain` for Android. See the audit for limitations. The first milestone is implemented in source and remains pending deployment verification.

Decision record: [DEC-013](DECISIONS.md). No new paid provider is introduced. Live audio and model evaluation costs require a usage budget.

## Deployment checklist

The edge function is not deployed by this change. Configure `FIREBASE_PROJECT_ID` with the actual Firebase project ID and verify the existing server-side Gemini and Supabase credentials. Deploy `speakx-voice` from the Supabase project under `backend` with gateway JWT verification disabled for that function. The handler must remain the authentication boundary. Test Google and anonymous sign-in, the voice actions, and cross-account isolation in a staging project. Coordinate the client release and edge update because old clients do not send Firebase tokens. Review direct table policies before production rollout. Do not put service credentials in the app or repository.

## Verification results

- `node --experimental-strip-types --test backend/functions/test/functions.test.mjs backend/supabase/tests/firebaseAuth.test.mjs` passed 29 tests.
- `./gradlew.bat :app:testDebugUnitTest --console=plain` succeeded after correcting a Kotlin return type. Existing experimental coroutine opt-in warnings remain in LiveAudio.
- `git diff --check` passed.
- Firestore emulator, deployed service tests and physical microphone tests have not been run for this change.

## Second development increment

Added a saved-word review session with recall before reveal and self-rated scheduling. Successful reviews return after 1, 3, 7, 14 and 30 days. A missed word returns after ten minutes. Review history is stored locally per account. Cross-device synchronization and deletion of this new local history remain follow-up work.

Added a short page-entry animation that respects the in-app reduced-motion setting. Navigation keeps only the current screen composed to avoid retaining microphone screens during transitions.

Verification: `./gradlew.bat :app:testDebugUnitTest --console=plain` passed, including new scheduling tests. Visual and accessibility checks on physical devices remain pending.
