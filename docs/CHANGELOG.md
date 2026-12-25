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
