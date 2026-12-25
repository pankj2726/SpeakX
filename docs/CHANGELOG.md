# SpeakX — Changelog (`docs/CHANGELOG.md`)

All changes under the Master Build Plan are logged here with date, phase, files touched, and reason.

## 2026-12-25 — Phase 0 & Phase 1 (Analysis Only, No Code Changes)
- Connected to `https://github.com/pankj2726/SpeakX` (read-only REST API, commit `12bd045`, `v1.0.27`).
- Confirmed no `Antigravity AI` folder exists on Desktop; used `pankj2726/SpeakX` snapshot in `C:\Users\LENOVO\.gemini\antigravity\scratch\SpeakX` for full read-only audit (118 text/source/config/doc/backend files downloaded; 70 binary assets cataloged by size).
- Added `.env.example` (placeholders only) — local snapshot.
- Added `docs/TOOLS.md` documenting local toolchain gaps, connected services, and free MCP candidates.
- Added `docs/ANALYSIS.md` with full 12-section Phase 1 analysis, gap matrix, risk register, CI failure root cause, and SpeakX2 Google AI Studio feature comparison.
- Updated `docs/DECISIONS.md` preserving `DEC-001`–`DEC-013` and adding Phase 1 open decisions (`DEC-014`+) with recommended defaults.
- **No feature code, build config, or GitHub remote branch was modified.**

## 2026-12-25 — Phase 2 (Baseline CI Unblock)
- Marked `DEC-014`–`DEC-022` as Accepted in `docs/DECISIONS.md` following Pankaj's approval.
- Created `dev` branch and feature branch `fix/baseline-ci-and-docs` from `main` (`12bd045`).
- `backend/rules-tests/journal.test.mjs:56`: updated stale invalid-avatar assertion `{avatarId: 13}` → `{avatarId: 17}` to match `firestore.rules` (`bounded(p.avatarId, 1, 16)`). This unblocks GitHub Actions CI so Android unit tests and `assembleQaRelease` execute.
- `.github/workflows/test-release.yml`: set `SPEAKX_PREVIEWS=1` during `:app:testDebugUnitTest` and upload `baseline-screenshots` (`app/build/previews/*.png`) to capture baseline screenshots of all screens.
- Added `docs/UI_FEEDBACK_LOCK.md` locking all 21 screenshot review comments + 2 missing screens (Tutor Selection, Avatar Selection) + Pinterest references (`https://pin.it/6lNMvqSzr`, `https://pin.it/1XogzCu5R`).
- Added `DEC-023` in `docs/DECISIONS.md` (superseding `DEC-020` per Pankaj's Home feed comment).
- Added `app/src/test/java/com/example/SubscreenPreviewsTest.kt` (test-only, zero app behaviour changed) to render all remaining subscreens, games, lessons, dialogs, and legacy screens.
- Locked 6 subscreen directives (`#24`–`#29`) in `docs/UI_FEEDBACK_LOCK.md` & `DEC-024`: GitHub-hosted `content/v1/` datastore, Vocabulary → full Dictionary, word-matching pronunciation art, real readable public-domain books only, expanded Grammar material & practices, remove `Progress Journal`/`Accessibility`/`Subscription` from Profile.
- No app behaviour changed.

## 2026-12-25 — Branch `feat/locked-ui-and-content-v1` (Phases 3, 4, 6 & All 29 Locked Directives)
- **GitHub-hosted Content Datastore (`content/v1/`):** added `manifest.json`, `chapters.json` (6 chapters / 30 lessons), `grammar.json` (12 deep guides with formulas, rules, common mistakes, and drills), `dictionary.json` (60 multilingual entries), `idioms.json` (40 idioms), `pronunciation.json` (30 words with `artKey`), `questions.json` (24 multi-type questions), `content/validate-content.mjs` (wired in CI), `ContentDatastore.kt` (offline-first + GitHub raw sync), and `ContentDatastoreTest.kt`.
- **Original pure-white artwork:** generated & added `img_welcome_desk.png`, `img_basic_info_spot.png`, `img_speakx_mark.png`.
- **Onboarding & Auth (`#1`–`#8`):** centered logo/headline, stronger italic `"Speak."`, pure-white cozy desk art on Welcome & Goals, direct **Continue with Google** on Welcome, seamless `multiply` blend on Language, new spot illustration on Basic Info, Hinglish launch default (`DEC-015`).
- **Missing screens (`#22`–`#23`):** added dedicated `TutorSelectionScreen` and `AvatarSelectionScreen` (`SelectionScreens.kt`).
- **Profile (`#18`–`#21`, `#29`):** header = italic Learner Name, removed top-right `Edit` and inline 16-avatar grid, added pencil badge on avatar circle → `AvatarSelectionScreen`, unified clean stats card, removed `Progress Journal`, `Accessibility`, and `Subscription`.
- **Home (`#9`–`#10`):** removed unused `WebView` imports, added `PullToRefreshBox`, live multi-source `searchBlogFeed`, and real site favicons/logos.
- **Learn (`#11`, `#26`):** Neo-Brutalist color-blocked card redesign (`pin.it/1XogzCu5R`) wired to GitHub `content/v1/` datastore with manual Sync chip.
- **Live (`#12`–`#17`):** removed top chip, `KORE` label, and bottom `Explore ↓` bar; added `SiriMotionOrb`, disappearing live captions, and strict Mute-only button contract.
- **Tools (`#24`, `#25`, `#27`, `#28`):** word-matching `WordArtBadge` on Pronunciation/Dictionary/Idioms; real Project Gutenberg readable books only (removed Open Library placeholder stubs); expanded 12-topic Grammar guides; converted Vocabulary Builder → full offline+online Dictionary with Idioms tab.
- **Fixes:** fixed double-counted XP toast in `PracticeGames.kt`, fixed `proguard-rules.pro` (`com.example.data.**`).

## 2026-12-25 — Production Release `v1.0.28` (`release/v1.0.28` → `dev` → `main`)
- Merged PR #8 (`045d669`, CI Run `51761554155` green) into `dev` (`31a3323`).
- Locked directives `#30` (`https://pin.it/7xS55khBS` keycaps `"HELLO"` art on Language screen) and `#31` (`https://pin.it/5B0G2GaRS` isometric open book art on Basic Information screen) with pure `#FFFFFF` original illustrations.
- Pointed GitHub content datastore (`manifest.json` + `ContentDatastore.kt`) to `main`.
- Bumped `versionCode = 28`, `versionName = "1.0.28"`.
- Added `docs/PRODUCTION_CHECKLIST.md` detailing verified production gates and remaining owner-only secrets/console items (`GOOGLE_SERVICES_JSON`, upload keystore in R2, `recaptcha_site_key`, Play Store brand check `DEC-002`, `REQUEST_INSTALL_PACKAGES`).
