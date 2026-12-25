# SpeakX `v1.0.28` — Production Readiness Checklist

*Updated: 2026-12-25. Status of every production gate.*

## Verified & Ready (Shipped in `v1.0.28` on `main`)
- [x] **CI green end-to-end:** `validate-content.mjs`, `backend/functions` build/tests, Firestore rules emulator (`journal.test.mjs`), all 8 Android unit/Robolectric test suites, and `:app:assembleQaRelease`.
- [x] **GitHub-hosted `content/v1/` datastore:** `manifest.json`, `chapters.json` (6 chapters / 30 lessons), `grammar.json` (12 deep guides), `dictionary.json` (60 words), `idioms.json` (40 idioms), `pronunciation.json` (30 words with `artKey`), `questions.json` (24 multi-type questions) served from `https://raw.githubusercontent.com/pankj2726/SpeakX/main/content/v1` with offline-first cache.
- [x] **All 31 locked UI & feature directives (`docs/UI_FEEDBACK_LOCK.md`)** implemented, including dedicated `TutorSelectionScreen`, `AvatarSelectionScreen`, pure-white illustrations, Neo-Brutalist `Chapters`, Siri motion orb `Live` screen, real `Home` search + pull-to-refresh + favicons, full offline+online `Dictionary`, verified readable Project Gutenberg books only, and cleaned `Profile`.
- [x] **Zero hardcoded secrets / zero ads / zero analytics SDKs / zero cleartext HTTP.**
- [x] **ProGuard rules corrected** (`com.example.data.**`).
- [x] **Hinglish default** (`DEC-015`).

## Owner-Only Secrets & Console Steps (Required Before Play Store / Real Auth Launch)
These items require credentials or console access that are **NOT** in this repository (`0` GitHub Actions secrets configured as of 2026-12-25):

1. **Real Firebase Google Sign-In (`GOOGLE_SERVICES_JSON`):**
   - Download `google-services.json` from Firebase Console (for package `com.speakx.tutor`, with SHA-1/SHA-256 registered for both your QA/debug key and Play upload key).
   - Enable **Google** (and optionally Anonymous) under Firebase Authentication → Sign-in method.
   - Add `GOOGLE_SERVICES_JSON` (base64-encoded) to **GitHub Actions Secrets** so CI builds include real Google Sign-In (`"Continue with Google"` button on Welcome automatically lights up when `google-services.json` is present).
2. **Firebase App Check (`recaptcha_site_key`):**
   - `backend/functions/src/index.ts` enforces `enforceAppCheck: true`, while `app/src/main/res/values/firebase_applet_config.xml` has a blank `recaptcha_site_key`. Set the real site key for release builds (or switch to Play Integrity).
3. **Production Signed Release APK/AAB (Play Upload Keystore):**
   - Keep `my-upload-key.jks` outside Git (in Cloudflare R2 per workspace rules).
   - Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` in your secure release environment, fix `isMinifyEnabled = true` after testing R8 rules on a physical device, and run `:app:bundleRelease`.
4. **Play Store Policy & Brand Clearance:**
   - Resolve `DEC-002` brand/trademark conflict with existing *"SpeakX: AI Learn Spoken English"* on Google Play before public store listing.
   - Remove `REQUEST_INSTALL_PACKAGES` from `AndroidManifest.xml` for the Google Play track (keep only in sideload/GitHub APK flavor).
   - Add a root `LICENSE` file and an in-app open-source / content attribution notice (OFL fonts + CC BY-SA / Gutenberg sources).
   - Confirm active billing tier/monthly ceiling for Firebase Functions & Supabase `speakx-voice` (`DEC-018`).
