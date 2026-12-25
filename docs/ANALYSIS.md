# SpeakX — Phase 1 Full Project Analysis (`docs/ANALYSIS.md`)

*Date: 2026-12-25. Target repository: `https://github.com/pankj2726/SpeakX` (`main`, commit `12bd045`, `v1.0.27`). Local snapshot analyzed read-only at `C:\Users\LENOVO\.gemini\antigravity\scratch\SpeakX`. No code files were modified.*

> **Base project location note:** No `Antigravity AI` folder exists on the Desktop. `pankj2726/SpeakX` already contains the full Android Kotlin/Compose project (`188` tracked files, `14.55 MB` total; `37` main Kotlin files / `12,339` LOC, `6` unit test files, `backend/functions`, `backend/supabase`, `design-references`, and `docs`).

---

## 1. Identity and Licence

| Field | Value |
| --- | --- |
| App name | `SpeakX` (`app/src/main/res/values/strings.xml`, `metadata.json`) |
| Package / Namespace | `applicationId = "com.speakx.tutor"`, `namespace = "com.example"` (`app/build.gradle.kts`) |
| Version | `versionCode = 27`, `versionName = "1.0.27"` |
| Repository visibility | Public (`pankj2726/SpeakX`, default branch `main`; 5 `arena/*` branches exist) |
| Root `LICENSE` file | **MISSING** (no root LICENSE or NOTICE file) |
| Bundled asset licences | 4 SIL OFL font licences in `app/src/main/assets/licenses/` (`inter-OFL.txt`, `jetbrainsmono-OFL.txt`, `newsreader-OFL.txt`, `notosansdevanagari-OFL.txt`) |
| Attribution UI | **Missing** — no open-source licences / content attribution screen in `Profile.kt` |
| Brand / Trademark status | **BLOCKING (`DEC-002`)** — Active Play Store app *"SpeakX: AI Learn Spoken English"* (`SpeakX.ai` / Ivypods Technology Pvt Ltd, 10M+ downloads) exists. Decide whether to rename before public release. |

---

## 2. Build Setup

| Setting | Current Value | File | Notes |
| --- | --- | --- | --- |
| Gradle Wrapper | `9.3.1` | `gradle/wrapper/gradle-wrapper.properties` | Modern |
| Android Gradle Plugin | `9.1.1` | `gradle/libs.versions.toml` | Modern |
| Kotlin | `2.4.21` | `gradle/libs.versions.toml` | **Mismatch:** `googleDevtoolsKsp = "2.3.14"` (incompatible if Room/KSP is added; see `DEC-006`) |
| Compose BOM | `2024.09.00` | `gradle/libs.versions.toml` | Dated relative to AGP 9.1 / API 36 (review in Phase 2/6) |
| Java target | `JavaVersion.VERSION_11` | `app/build.gradle.kts` | CI runs Temurin **JDK 21** |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `36` / `release(36) { minorApiLevel = 1 }` | `app/build.gradle.kts` | Current |
| Build types | `debug`, `release`, `qaRelease` | `app/build.gradle.kts` | **`isMinifyEnabled = false` on `release`** (and `qaRelease`). `proguard-rules.pro` keeps `com.example.model.**` (package does not exist; models live in `com.example.data.*`). |
| Signing | `release` reads `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`; `qaRelease` auto-generates throwaway `test-release.jks` | `app/build.gradle.kts` | No real keystore in repo (good) |
| Assets wiring | `sourceSets["main"].assets.srcDir("../backend/functions/content")` | `app/build.gradle.kts` | Bundles `catalog-v1.json` directly |
| Unused catalog entries | `room`, `datastore`, `retrofit`, `moshi`, `okhttp`, `camera`, `location`, `accompanist`, `navigation-compose` | `gradle/libs.versions.toml` | Declared in version catalog but NOT imported in `app/build.gradle.kts` |
| Google Services | `googleServices.missing.passthrough=true` + `WARN` strategy | `gradle.properties`, `app/build.gradle.kts` | Builds without `app/google-services.json`; CI injects it from secret `GOOGLE_SERVICES_JSON` |
| Local Windows toolchain | `git`, `gh`, `java`, `gradle`, `adb`, `emulator`, `node` **not installed**; `winget v1.30.320` available | Host check | Install before Phase 2 local builds/emulator runs |

---

## 3. Architecture

- **Module layout:** Single Android app module (`:app`) + `backend/functions` (Firebase Cloud Functions v2, Node 22 / TypeScript) + `backend/rules-tests` (Firestore emulator tests) + `backend/supabase/functions/speakx-voice` (Deno Edge Function).
- **UI toolkit:** 100% **Jetpack Compose** + Material 3 (no XML View layouts).
- **Navigation:** Custom state-based backstack (`var path by rememberSaveable { mutableStateOf(listOf(...)) }`) over `enum class Page` (20 routes) in `app/src/main/java/com/example/ui/Journal.kt`. Bottom bar (`SxBottomBar`) has 5 tabs: `Home`, `Learn`, `Live`, `Practice`, `Profile`.
- **State management:** Single god ViewModel `SpeakXViewModel` (987 lines, `AndroidViewModel`) exposing `StateFlow`s.
- **Dependency injection:** Manual construction (`UserRepository(application)`, `VoiceController(application, cloud)`, `CoachBackend(cloud)`). No Hilt or Koin.
- **Dead/legacy code note:** `Home()` in `app/src/main/java/com/example/ui/Learn.kt` (the dashboard with Daily Target, Streak, Continue Learning, and Fresh Tasks) is **unused** — `Journal.kt` routes `Page.HOME` to `HomeBlogFeed` instead! `Courses()` in `Learn.kt` is also superseded by `ChapterCourses()` in `ChapterLearn.kt`.
- **Design token drift:** `Theme.kt` defines `Sx.*`, but hardcoded colors remain in `MainActivity.kt`, `Onboarding.kt`, `Speaking.kt`, `Profile.kt`, and `HomeFeed.kt`. `strings.xml` holds only `app_name` — all UI copy is hardcoded in Kotlin.

---

## 4. Data Layer

- **Remote DB:** Cloud Firestore named database `ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759` (`firebase.json`, `firebase_applet_config.xml`).
  - `users/{uid}/journals/v1` — profile, preferences, streak, daily map (14 days), skills, `completedLessons` (whitelists only `a1-01..c2-08`, NOT `c1-l1..c5-l2`).
  - `users/{uid}/preferences/v1` — `gender`, `nickname`, `age`, `phoneNumber`.
  - `users/{uid}/library/{wordId}` — saved words.
- **Local storage:** **No Room, SQLite, or DataStore.** Fragmented across **10+ `SharedPreferences` files**:
  - `journal_v1`, `journal_v1_meta`, `journal_v1_library` (`UserRepository.kt`, `MainActivity.kt`)
  - `word_reviews_v1` (`SpeakXViewModel.kt` — **local-only**, not synced)
  - `speakx_chapters_v1` (`ChapterCurriculum.kt` — **local-only**, not synced)
  - `speakx_blog_feed_v2` (`BlogFeedRepository.kt` — **local-only**)
  - `speakx_stories_feed` (`StoryFeedRepository.kt` — **local-only**)
  - `speakx_fresh_rotation` (`FreshContentEngine.kt`)
  - `speakx_voice_config` (`VoiceController.kt`)
  - `speakx_app_updates` (`AppUpdateChecker.kt`)
  - `speakx_reader_prefs` (`HomeFeed.kt`)
- **Network calls:** Raw `HttpURLConnection` (no Retrofit/OkHttp used in app):
  - `api.dictionaryapi.dev` & `api.mymemory.translated.net` (`WordLookupHelper.kt`, **uncached**)
  - `news.google.com/rss`, DEV Community API, Medium RSS, Wikipedia REST, Unsplash image URLs (`BlogFeedRepository.kt`)
  - `gutendex.com`, `openlibrary.org`, Project Gutenberg plain text (`StoryFeedRepository.kt`)
  - `api.github.com/repos/pankj2726/SpeakX/releases` (`AppUpdateChecker.kt`, called on cold start)
  - Supabase Edge Function `https://amtbsftmjctxyrwbcefx.supabase.co/functions/v1/speakx-voice` (`VoiceController.kt`)
  - Firebase Cloud Functions (`asia-south1`, `CoachBackend.kt`)
- **Deletion / privacy hygiene gaps:**
  - `UserRepository.erase(uid)` only deletes `users/{uid}/journals/v1` — leaves `preferences/v1` and `library/*` behind (backend `deleteMyAccountFn` exists with `recursiveDelete` but isn't called by `eraseJournal()`!).
  - `UserRepository.clearLocal()` doesn't wipe `nickname_`, `age_`, `phone_`, `word_reviews_v1`, `speakx_chapters_v1`, `speakx_blog_feed_v2`, `speakx_stories_feed`, or `speakx_fresh_rotation`.
  - `Profile.kt` Export Data copies a partial 6-field hand-built JSON string (unescaped `p.firstName` risk, omits lessons/words/streak/daily/skills).

---

## 5. Content Inventory

Current bundled content vs. Master Build Plan Phase 3 target (`500` words, `100` idioms, `30` lessons / `6` chapters, `~1,000` questions):

| Source File | Content | Count Today | Schema / Metadata Gaps |
| --- | --- | --- | --- |
| `backend/functions/content/catalog-v1.json` | Levels & lessons | 6 CEFR levels (`A1–C2`), 48 lessons | Titles + speaking prompts only; no objectives, Hindi/Hinglish explanations, source, licence, or `review_status` |
| `catalog-v1.json` | Pronunciation words | 6 words | No audio refs or source/licence |
| `catalog-v1.json` | Challenge MCQs | 33 MCQs (`A1:8`, `A2–C2:5` each) | 3-option MCQs only; no source/licence/review status |
| `catalog-v1.json` | Story & Roleplay | 1 story, 1 job interview | Minimal |
| `ChapterCurriculum.kt` | Chapters & lessons | 5 chapters, 14 lessons | Hardcoded Kotlin; no Hindi/Hinglish lesson explanations or vocab cards |
| `ChapterCurriculum.kt` | Fill-in-the-blank | 16 questions | Hardcoded Kotlin |
| `FreshContentEngine.kt` | Extra MCQs & daily tasks | 31 MCQs, 12 task templates | Hardcoded Kotlin; references legacy coach name "Ananya" |
| `WebAppContent.kt` | Grammar / Vocab / Translate / Listening / Games | 6 grammar topics, 12 vocab words (incl. WOD), 8 translate items, 3 listening clips, 44 total `GameMcq` (incl. 20 game MCQs across tense/idiom/match/weekly) | Hardcoded Kotlin; no `source`, `licence`, or `review_status`; **only ~12 vocab words & ~5 idioms** |
| `RealCourseResources.kt` | External free course links | 18 links (`A1–C2`) | Links only (British Council, BBC, Cambridge, VOA, YouGlish, Purdue OWL, Gutenberg, Oxford list) — no scraped text |

**Total static questions across all sources today:** `33 + 16 + 31 + 44 = 124` (vs. `~1,000` target).

---

## 6. Audio and Speech

- **Live voice (`VoiceController.kt` + `LiveAudio.kt`):**
  - 2-way Gemini Live API via Firebase AI Logic (`gemini-4-live`, `gemini-3.8-live`) with PCM 16 kHz in / 24 kHz out, AEC, NS, barge-in.
  - Supabase Edge Function (`speakx-voice`) turn-based Gemini (`gemini-2.5-flash` / `3.5-flash-lite` / `3.8-flash`) + Gemini TTS (`gemini-3.8-flash-tts` / `lite-tts`), verified via Firebase ID token (`firebaseAuth.mjs`).
  - Firebase Cloud Functions fallbacks (`liveVoiceTurnFn`, `synthesizeSpeechFn`).
  - **Voice persona naming drift:** `VoiceCoaches.kt` uses `Kore`, `Aoede`, `Charon`, `Puck`; `README.md` still says `Arpana, Lily, Paul, Aditya`; `FreshContentEngine.kt`/`BlogFeedRepository.kt` still say `Ananya`/`Kavya`.
- **Offline TTS:** Android `TextToSpeech` fallback (`Locale.forLanguageTag("en-IN")`), picks first `en-IN` voice automatically; does **not** let user choose among installed device voices or expose explicit `en-US`/`en-GB` fallback selector.
- **On-device STT:** `SpeechRecognizer` (`en-IN`) used as fallback in `recordAndReplyLiveTurn()`. Note: `SpeakingChallengeScreen` in `PracticeGames.kt` toggles a boolean & shows a toast — it does **not** actually record or recognize speech!
- **Pronunciation recorder:** `WordRecorder.kt` records 16 kHz mono WAV in memory only (good privacy posture). Guest mode gives unscored coaching tip (does not invent fake scores — good).
- **Cost guardrail note:** Paid/cloud Gemini Live & TTS calls are already wired in the base app; confirm free-tier quota/cost ceiling before enabling in production (Question 5).

---

## 7. Auth and Accounts

- **Google Sign-In:** Android Credential Manager (`androidx.credentials:1.5.0`, `googleid:1.1.1`) → `Firebase.auth.signInWithCredential(GoogleAuthProvider)` in `GoogleAuthHelper.kt`. Requires `default_web_client_id` from `google-services.json` and SHA-1/SHA-256 registered in Firebase Console.
- **Guest / Local-first mode:** Supported! `Continue as guest` stores everything in `SharedPreferences` under `uid = "local-only-guest"`, works completely offline.
- **Firebase project ref:** `backend/supabase/functions/speakx-voice/index.ts` defaults `FIREBASE_PROJECT_ID` to `handy-dreamer-m6vp2`; named Firestore DB ID is `ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759`.
- **App Check mismatch:** `backend/functions/src/index.ts` enforces `enforceAppCheck: true`, while `app/src/main/res/values/firebase_applet_config.xml` has an **empty `recaptcha_site_key`** for release builds.

---

## 8. Security and Privacy

| Check | Result | Location / Details |
| --- | --- | --- |
| Hardcoded API secrets | **None found** | Regex scan found 0 `AIza*`, `sk-*`, `sb_secret_*`, `ghp_*`, `PRIVATE KEY` values. `BuildConfig.SUPABASE_PUBLISHABLE_KEY` is a client publishable key (expected for Supabase Edge invocation). |
| Cleartext traffic | **Clean** | No `usesCleartextTraffic`, no `http://` endpoints (`StoryFeedRepository.kt` upgrades `http://` to `https://`). |
| Permissions | **Review flag** | `INTERNET`, `RECORD_AUDIO`, **`REQUEST_INSTALL_PACKAGES`** (`AndroidManifest.xml`). The last permission is restricted by Google Play Store policy (used only for GitHub Releases self-update). |
| Analytics / Ads / Tracking SDKs | **None** | Zero AdMob, Firebase Analytics, Crashlytics, Mixpanel, Sentry, or ad IDs. |
| Third-party data egress | **Listed** | Audio/transcripts → Firebase AI / Cloud Functions / Supabase Edge (`speakx-voice`) → Gemini API when signed in. Word/sentence lookups → `api.dictionaryapi.dev` & `api.mymemory.translated.net`. RSS/news/stories → Google News, DEV, Medium, Wikipedia, Unsplash, Gutendex, Open Library. Update check → GitHub Releases API on cold start. |
| Firestore rules validation | **Partial gap** | `journals/v1` is strictly validated, but `preferences/v1` lacks type/size checks on `nickname`, `age`, `phoneNumber`, and `library/{wordId}` lacks field length caps on `definition`/`translation`/`example`. |
| WebView / Scraping | **Residual import** | `HomeFeed.kt` imports unused `WebView`/`WebViewClient`. `BlogFeedRepository.fetchFullArticleParagraphs()` fetches/parses arbitrary external article HTML — copyright/ToS review needed in Phase 3. |

---

## 9. Quality

- **Unit tests:** 6 files in `app/src/test/java/com/example/`: `AppUpdateCheckerTest.kt`, `FeatureSuiteTest.kt`, `JournalTest.kt` (Robolectric UI flow), `LiveAudioTest.kt`, `ProgressTest.kt`, `WordReviewTest.kt`.
- **Instrumented tests (`androidTest`):** **None** (`app/src/androidTest/` does not exist).
- **Backend tests:** `backend/functions/test/functions.test.mjs` (**passing in CI**), `backend/supabase/tests/firebaseAuth.test.mjs`, `backend/rules-tests/journal.test.mjs` (**failing in CI**).
- **TODO / FIXME / HACK comments:** `0` found in `.kt`/`.ts`/`.mjs`.
- **Concrete bugs found during static audit:**
  1. **CI blocker (`backend/rules-tests/journal.test.mjs:56`):** Asserts `{avatarId: 13}` must fail, but `firestore.rules` now allows `1..16` — causes CI step 6 to fail and **skip all Android builds & tests**.
  2. **Double-counted XP toast (`PracticeGames.kt` `McqGameRunner`):** Increments `correct++` and then adds `(correct + if (chosen == q.answer) 1 else 0) * 5` again on the last question.
  3. **Mocked AI Chat (`ExploreLibraries.kt` `AiChatScreen`):** Returns 3 hardcoded template replies; does not call Gemini or backend.
  4. **Mocked Speaking Challenge (`PracticeGames.kt` `SpeakingChallengeScreen`):** Toggles a `listening` boolean and shows a toast without recording audio.
  5. **Broken ProGuard rule (`app/proguard-rules.pro`):** Keeps `com.example.model.**` instead of `com.example.data.*`.
  6. **Partial / unescaped JSON export (`Profile.kt`):** Exports only 6 fields via raw string interpolation.
  7. **Dead Home dashboard (`Learn.kt` `Home()`):** Superseded by `HomeBlogFeed`; users do not see Daily Target, Streak, Continue Lesson, or Chapter Progress on the active `Home` tab.
  8. **Hardcoded UI strings & colors:** Only `app_name` in `strings.xml`; raw hex colors in 5 UI files.

---

## 10. Baseline Run Status

- **Local execution:** **Not possible on this host yet** — `git`, JDK 21, Android SDK (`adb`, `emulator`), and Node 22 are not installed locally (`winget` is available). Exact local command once installed: `./gradlew :app:testDebugUnitTest :app:assembleQaRelease`.
- **GitHub Actions CI baseline (verified from live API for `12bd045`, Run `51329446998`, 2026-12-23):**
  - `Build and test the backend`: **PASS**
  - `Verify access in the Firestore emulator`: **FAIL** (`journal.test.mjs:58` — stale `{avatarId: 13}` assertion; 4/5 passed, 1/5 failed)
  - `Install Android SDK`, `Test and assemble Android`, `upload-artifact`: **SKIPPED** (blocked by step 6 failure; same failure on last 5 commits back to `689dde5`).
- **Releases:** Latest published release assets are drafts (`v1.0.15`–`v1.0.21`). No non-draft release for `v1.0.27`.

---

## 11. Gap Matrix (Against SpeakX Spec Section 1.1)

| SpeakX Feature | Status | Evidence (Files) | Effort | Notes |
| --- | --- | --- | --- | --- |
| Hindi & Hinglish explanations (words, idioms, phrases, grammar) | **Partial** | `catalog-v1.json`, `ChapterCurriculum.kt`, `WebAppContent.kt`, `WordLookupHelper.kt`, `Theme.kt` (`Devanagari`) | **L** | UI toggle (`AnchorLanguage`) works, but content depth is small (~12 words, 6 grammar topics) and many strings/items lack Hinglish mode differentiation or `source`/`licence` metadata. |
| Lessons grouped into chapters & levels | **Partial** | `ChapterCurriculum.kt` (5 ch / 14 lessons), `catalog-v1.json` (6 CEFR / 48 lessons) | **M** | Two separate parallel structures exist (`ChapterCurriculum` vs `catalog-v1.json`); `ChapterCurriculum` progress isn't synced to Firestore. |
| Vocabulary: words & idioms (meaning, Hindi, examples, pronunciation) | **Partial** | `ExploreLibraries.kt`, `WebAppContent.kt` (12 words), `StoriesAndLibrary.kt`, `WordLookupHelper.kt` | **L** | Good UI & lookup/save flow, but only 12 static words + ~5 idioms vs. 500 words + 100 idioms target; lookups uncached. |
| Questions & quizzes of several types | **Partial** | `Practice.kt`, `ChapterLearn.kt`, `PracticeGames.kt`, `ExploreLibraries.kt` | **M** | Has MCQ, fill-in-the-blank, translate text-entry, listening quiz, idiom/word-match MCQ. Missing: true drag/tap **match pairs**, **reorder words**, **listening (TTS) dictation**, **error correction** UI. |
| Daily tasks & streaks | **Partial / Conflicts** | `FreshContentEngine.kt`, `ProgressEngine.kt`, `Learn.kt` (`Home()` unused!), `HomeFeed.kt` | **M** | Engine & tests exist, **but active Home tab shows `HomeBlogFeed`, hiding streak, daily target, tasks, and continue-lesson card!** |
| Games | **Partial** | `PracticeGames.kt` | **M** | Has MCQ runners (`Tense`, `Idiom`, `Word Match`, `Weekly`). Missing true **word-match timer game**, **clue-based idiom guessing**, and real audio in `SpeakingChallengeScreen`. Fix XP toast bug. |
| Google sign-in, saved records & history | **Partial** | `GoogleAuthHelper.kt`, `UserRepository.kt`, `firestore.rules`, `Profile.kt` | **M** | Credential Manager + guest mode work; `ChapterCurriculum`, `WordReview`, and session transcript history are local-only or missing. Delete path misses subcollections. |
| Voice practice (pronunciation first, conversation later) | **Exists (ahead of tier)** | `VoiceController.kt`, `LiveAudio.kt`, `WordRecorder.kt`, `Speaking.kt`, `backend/supabase/...` | **S–M** | Full Gemini Live + Supabase Edge + device TTS already built. Needs cost-ceiling gate, real `SpeechRecognizer` feedback option, and working `SpeakingChallengeScreen`. |
| Indian English accent voices | **Partial** | `VoiceController.kt`, `VoiceCoaches.kt`, `Profile.kt` | **S** | Gemini voices (`Kore`, `Aoede`, `Charon`, `Puck`) configured; offline Android TTS picks first `en-IN` voice without user selector or explicit `en-US`/`en-GB` fallback picker. |

---

## 12. Risk Register

| # | Risk | Likelihood | Impact | Mitigation |
| --- | --- | --- | --- | --- |
| R1 | **Brand / trademark conflict (`SpeakX`)** (`DEC-002`) | High | High | Confirm rename (or legal clearance) before any Play Store listing or public marketing. |
| R2 | **CI broken on `main` (last 5 commits untested)** | High | High | First Phase 2 commit fixes stale `{avatarId: 13}` in `backend/rules-tests/journal.test.mjs:56` so Android build/tests run again. |
| R3 | **No root `LICENSE` & unattributed third-party sources** | High | High | Confirm repo licence; add visible attribution screen for Wiktionary/Tatoeba/WordNet/dictionaryapi.dev/MyMemory; stop scraping copyrighted news/blog full HTML in `BlogFeedRepository.kt`. |
| R4 | **Voice / Gemini cloud cost overrun** | Medium | High | Keep guest/default on device TTS/STT; gate Gemini Live/TTS behind approved monthly ceiling or free-tier quota (`DEC-018`). |
| R5 | **Play Store rejection (`REQUEST_INSTALL_PACKAGES`) & blank `recaptcha_site_key`** | High | Medium | Strip `REQUEST_INSTALL_PACKAGES` (or move self-updater to a non-Play APK flavor) and configure App Check / Play Integrity before release build. |
| R6 | **Release build unminified & stale ProGuard rules** | High | Medium | Fix `proguard-rules.pro` (`com.example.data.*`), enable R8 minification & run instrumented smoke test in Phase 10. |
| R7 | **Local toolchain missing on Windows PC** | High | Medium | Install Git, JDK 21, Node 22, and Android Studio/SDK via `winget` (free) before Phase 2, or rely on GitHub Actions CI for builds until installed. |
| R8 | **Fragmented `SharedPreferences` & missing cloud sync** | Medium | Medium | Consolidate/sync chapter progress, `WordReview`, and saved words cleanly under Firestore + keep offline-first. Avoid Room until KSP/Kotlin 2.4.21 alignment is verified. |
| R9 | **Hardcoded strings & colors block Hindi UI / WCAG / font scaling** | High | Medium | Extract strings to `strings.xml` and centralize remaining hex colors in `Theme.kt` during Phases 5–6. |
| R10 | **Partial account deletion / unvalidated Firestore fields** | Medium | Medium | Wire `eraseJournal()` to `deleteMyAccountFn` (`recursiveDelete`), wipe all `SharedPreferences` on local erase, harden `firestore.rules` for `preferences/v1` and `library/*`. |

---

## 13. Feature Analysis: SpeakX2 (Google AI Studio Prototype)

**Source:** `https://aistudio.google.com/apps/c68598d4-43b5-4b98-a7d1-005ef2afb4af`
**Inspection note:** The embedded live preview iframe (`ais-dev-*.run.app`) was blocked as a cross-origin frame in the browser sandbox, so the full SpeakX2 React 19 / TypeScript / Vite / Tailwind v4 source codebase was inspected read-only in the AI Studio **Code** tab.

### SpeakX2 Architecture & Stack
- Web prototype: React `19.0.0`, TypeScript `~5.7.2`, Vite `6.2.0`, Tailwind CSS `4.0.9`, `lucide-react` `0.475.0`.
- **Zero backend / zero Gemini SDK:** All AI chat, gentle corrections, and pronunciation scoring are deterministic local engines (`conversationEngine.ts`, `correctionEngine.ts` with 20 Indian-English regex rules + 6 vocab upgrades), `localStorage` persistence, and browser Web Speech API (`SpeechSynthesis` / `SpeechRecognition`).

### Side-by-Side Comparison: SpeakX2 Prototype vs. Android `pankj2726/SpeakX` (v1.0.27)

| Feature Area | SpeakX2 (AI Studio Web Prototype) | Android Base (`pankj2726/SpeakX` v1.0.27) | Action / Opportunity |
| --- | --- | --- | --- |
| **Visual System** | Warm editorial alabaster (`#FAF9F5`) + terracotta (`#D97757`) + sage (`#788C5D`) + slate (`#6A9BCC`), `Fraunces` + `Plus Jakarta Sans` + `JetBrains Mono`, Light/Dark/System themes, pastel tint tokens, `EditorialPlate` `Fig. 01–04` | Journal white/paper (`#FFFFFF`/`#F9F9F7`) + ink (`#0E0E0E`) + blue (`#268BE3`) + `Newsreader` + `Inter` + `JetBrains Mono` + `Noto Sans Devanagari`, Light-only (**Note:** `DEC-003` previously banned terracotta/cream!) | Reconcile in Phase 6 (`DEC-019`) — confirm whether to stay on current Journal Blue theme or adopt SpeakX2's Light/Dark/System editorial tokens. |
| **Onboarding** | 5-step: lang → goal → 6-Q placement test → daily time → tutor preview | 4-step: lang → basic info (name/age/gender) → goals → ready roadmap | **Adopt SpeakX2's 6-question placement test** (deterministic, zero LLM cost) & tutor preview. |
| **Home Tab** | Time-of-day greeting, `01 Continue learning`, `02 Daily challenge`, Weekly bars, Daily goal sheet, Recent sessions | `HomeBlogFeed` (news/articles RSS feed) — **`Home()` dashboard is dead code** | **Restore SpeakX2-style dashboard** as primary Home (per Master Plan Phase 4); move Discover feed to a sub-screen or Learn tab. |
| **Courses & Grammar** | `A1–B1` (12 lessons with `explain`/`example`/`tip`/`quiz` + Hindi notes); `B2–C2` placeholders; 8 grammar guides | `ChapterCurriculum` (5 ch / 14 lessons with Fill+MCQ gate) + `catalog-v1.json` (6 CEFR / 48 lessons) + 6 grammar guides | Merge/expand cleanly in Phase 3 content pack; add Hindi/Hinglish lesson cards. |
| **Vocabulary & Translate** | 12 words, Word of the Day, Notebook, 8 translate drills + 6-card phrasebook | 12 words, WOD, Saved Library (synced to Firestore!), 8 translate drills + phrasebook, **plus live long-press lookup** | Already ported in v1.0.27 (`WebAppContent.kt`) — expand via Phase 3 pipeline. |
| **Stories & Listening** | 3 graded stories with inline vocab defs + 3 TTS listening clips w/ transcript toggle | Same 3 listening clips + Gutendex/OpenLibrary dynamic stories feed + long-press lookup | Already ported in v1.0.27 — add copyright-safe offline pack. |
| **Speak / Voice Studio** | Dark-mode studio, 4 tutors (`Arjun`, `Ananya`, `David`, `Sophia` across `en-IN`/`en-US`/`en-GB`), live **"Gentle correction"** cards (`said → corrected + hintHi`), session report, text chat, history | Light-mode studio, 4 Gemini voices (`Kore`, `Aoede`, `Charon`, `Puck`), real Gemini Live + Supabase memory, **no live "Gentle correction" card**, mocked `AiChatScreen`, no session transcript history | **High-value port:** SpeakX2's **20 Indian-English regex `CorrectionEngine`**, **accent choice (`en-IN`/`en-US`/`en-GB`)**, **"Gentle correction" cards**, and **local session history**. |
| **Practice & Games** | 8 modes: Grammar, Tense Machine, Idioms, Word Match, Speaking Challenge (real ASR + correction), **3D flip Revision Deck**, Mistake Notebook, Weekly Test | Same 8 cards ported in v1.0.27, **but** Revision Deck just opens Library list (no flip cards), Speaking Challenge is mocked, Mistake Notebook just lists saved words, XP toast double-counts | Upgrade existing screens with SpeakX2's flip-card SM-2 deck, real Mistake Notebook collection, and real ASR in Speaking Challenge. |
| **Profile & Accessibility** | Theme (`System/Light/Dark`), **Text size slider (`0.85–1.35x`)**, Reduce motion, Speaking speed slider (`0.6–1.4x`), Badges (5), Full JSON export, Clear history, Delete all | Reduce motion toggle, Slow speech toggle (binary), Avatar picker (16), Partial JSON export, Journal erase | **High-value port:** text-size/speed sliders, badges, full safe JSON export, clear history, and complete account deletion. |

### Key Takeaways from SpeakX2
SpeakX2 is essentially a **high-polish offline-first UX blueprint** (and v1.0.25–v1.0.27 of the Android app already began porting parts of it!). The **highest-leverage, zero-cost features** from SpeakX2 worth adopting into the Android app are:
1. Active **Home learning dashboard** (replacing/demoting the RSS `HomeBlogFeed`).
2. **20-rule Indian-English `CorrectionEngine`** + live "Gentle correction" cards & real **Mistake Notebook**.
3. **3D-flip Revision Deck** wired to the existing `ReviewSchedule` (`WordReview.kt`).
4. **Speaking speed slider** + device TTS **accent selector (`en-IN` / `en-US` / `en-GB`)**.
5. **6-question offline placement test** during onboarding (optional/skippable).
6. **Clean full JSON export** + **badges** + **local session history**.
