# SpeakX — Tool & MCP Log (`docs/TOOLS.md`)

Tracks local toolchain status, connected services, and free-tier MCP candidates evaluated in Phase 1 (2026-12-25). No paid tools or credit-card-required services are authorized.

## 1. Local Toolchain Status (Windows Host)

| Tool | Status | Notes |
| --- | --- | --- |
| `git` | Missing | Install Git for Windows (free, GPL-2.0) before Phase 2 local branch/commit work |
| `gh` (GitHub CLI) | Missing | Optional; GitHub REST API verified via token without printing secret |
| `java` / `javac` (JDK 21) | Missing | Required for Gradle 9.3.1 / AGP 9.1.1 local builds & unit tests (CI uses Temurin 21) |
| `gradle` / `./gradlew` | Wrapper present (`9.3.1`) | Requires JDK 21 to execute |
| Android SDK (`adb`, `emulator`, API 36/36.1) | Missing | Required for Phase 2 baseline emulator run & screenshot capture |
| `node` (v22) | Missing | Required locally to run `backend/functions` & `backend/rules-tests` |
| `python` | WindowsApps stub | Install Python if needed for Phase 3 content pipeline scripts |
| `winget` | Installed (`v1.30.320`) | Can install Git, JDK 21, Node 22, Android Studio after approval |

## 2. Connected Services & APIs (Read/Verified During Phase 1)

| Service / Tool | Purpose | Free-Tier Limits / Notes | Read / Write Access | Date |
| --- | --- | --- | --- | --- |
| GitHub REST API (`pankj2726/SpeakX`) | Repo inspection, tree/commit/CI audit, release inspection | Free account; 5,000 req/hr authenticated. Token read in memory only from `GITHUB_ACCESS_TOKEN.txt` (never echoed, logged, or stored in `.git/config`). | **Read-only used so far** (token has push/admin, write deferred pending Phase 1 approval) | 2026-12-25 |
| GitHub Actions CI (`test-release.yml`) | Runs backend build/test, Firestore rules emulator, Android unit test & QA APK assembly | Public repo: unlimited free GitHub-hosted runner minutes | Triggered on push/PR/dispatch | Existing |
| Firebase Auth, Firestore, Functions, AI Logic | Existing backend in repo (`handy-dreamer-m6vp2` referenced in `speakx-voice`) | Spark (free) vs Blaze required for Cloud Functions/secrets — **verify billing tier before Phase 7/9** | Not modified in Phase 1 | Existing |
| Supabase (`amtbsftmjctxyrwbcefx.supabase.co`) | Existing `speakx-voice` Edge Function & Postgres memory | Free tier: 500 MB DB, 500k Edge Function invocations/mo (confirm active plan) | Not modified in Phase 1 | Existing |
| `api.dictionaryapi.dev` | Live English dictionary lookup (`WordLookupHelper.kt`) | Free, no API key; rate limits apply — add caching in Phase 3/5 | Read-only (runtime app) | Existing |
| `api.mymemory.translated.net` | Live EN→HI translation fallback (`WordLookupHelper.kt`) | Free anonymous quota (~5,000 chars/day) — **must stay fallback only, with caching** | Read-only (runtime app) | Existing |
| Gutendex / Open Library / Google News RSS / DEV API / Medium RSS / Wikipedia REST | Stories & Home Feed | Public APIs/RSS — verify per-source attribution & Terms in Phase 3 | Read-only (runtime app) | Existing |

## 3. MCP Tool Candidates Evaluated (Phase 1 — Not Yet Connected)

| Candidate MCP | Category | Free Tier? | Data Access Risk | Recommendation |
| --- | --- | --- | --- | --- |
| Figma MCP | Design | Free Starter plan has limited Dev Mode/API rate limits | Reads design frames/components | Evaluate if Pankaj has Figma frames; otherwise use `design-references/` + SpeakX2 preview |
| Context7 MCP | Library docs | Free tier available | Reads public docs only (Compose, Kotlin, Room, AGP) | **Recommended** (marketplace plugin available) |
| GitHub MCP | Code hosting | Free with GitHub account | Read-only first; write per-scope approval | Optional alongside `git`/`gh` CLI |
| Google Drive MCP | Workspace | Free Google account | Read-only workspace inspection; ask before writes | Connect only if tools/assets are in Drive |
| Cloudflare R2 API | Storage/cache | Free tier: 10 GB/mo total (workspace rule caps combined buckets at **8 GB**) | Secrets/cache recall only; strict secret hygiene | Use only when recalling approved secrets or archiving lean release artifacts |
| `mobile-mcp` (Android) | Device testing | Open-source (free) | Local emulator control & screenshots | Defer to Phase 2 after Android SDK/emulator setup |
| Brave Search MCP | Phase 3 research | Free tier limited (~2,000 queries/mo) — check if card required before connecting | Public web search only | Evaluate in Phase 3; built-in web search can cover discovery without extra key |

## 4. Secret Handling Verification
- `GITHUB_ACCESS_TOKEN.txt` was read in memory only; zero token bytes written to code, logs, docs, or scratch files.
- No `google-services.json`, keystores, `.env`, or API keys found committed in `pankj2726/SpeakX` `main`.
- `app/build.gradle.kts` contains `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` (client publishable key, not a service-role secret).
