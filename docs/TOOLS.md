# SpeakX — Tool & MCP Log (`docs/TOOLS.md`)

Tracks local toolchain status, connected services, and free-tier MCP candidates evaluated through `v3.2.0` (2026-12-27). No paid tools or credit-card-required services are authorized.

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

## 2. Connected Services & APIs

| Service / Tool | Purpose | Free-Tier Limits / Notes | Read / Write Access | Date |
| --- | --- | --- | --- | --- |
| GitHub REST API (`pankj2726/SpeakX`) | Repo commits, PRs, releases, CI verification | Free account; 5,000 req/hr authenticated. Token read in memory only from `GITHUB_ACCESS_TOKEN.txt` (never echoed, logged, or stored in `.git/config`). | Push & PR via REST API | 2026-12-25 |
| GitHub Actions CI (`test-release.yml`) | Backend tests, Firestore rules emulator, Android unit tests, QA APK build & cert check | Public repo: unlimited free runner minutes | Triggered on push/PR/dispatch | Existing |
| Firebase (`gen-lang-client-0427104600`) | Auth, Firestore (`ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759`), Cloud Functions, AI Logic | Spark plan active; Auth/Firestore kept intact alongside locked SHA-1/SHA-256 certs | Active | Existing |
| Supabase (`amtbsftmjctxyrwbcefx.supabase.co`) | `speakx-voice` Edge Function (`v12` live; `v3.4.0` adds `voiceGuard.mjs`, Google-only gate, atomic `user_voice_quotas` RPC, 10-min ephemeral TTL, optional `ENFORCE_APP_CHECK`), `speakx-feed`, `speakx-library` | Free tier: 500 MB Postgres (`pgvector`), 500K Edge Function invocations/mo, 1 GB storage, 50K MAU; pauses after 7 days inactivity | Apply migration `20261227000000_hardening_and_voice_quotas.sql` before deploying updated `speakx-voice` (`v13`) | 2026-12-27 |
| Appwrite Cloud (`SpeakX`, Project ID `6b30a41800071c1ee989`) | `speakx-voice-tutor` **Node.js 22** Function (`live_token`, `tts`, `tutor_turn` for all 8 Gemini voices with Firebase JWKS verification). Deployment `6b30b5943f2f31ed963c` **Active** at `https://speakx-voice-tutor.sfo.appwrite.run` (Executions API: `https://sfo.cloud.appwrite.io/v1/functions/speakx-voice-tutor/executions`). Permissions: `Any`. | Free tier: 2 projects, 2 functions/project, 750K execs/mo, 2 GB storage (1 bucket), 1,000 msgs/mo, 1M embedding tokens/mo; pauses after 7 days inactivity | Deployed & verified (`GET` 405, `POST` 503 pending `GEMINI_API_KEY`). `FIREBASE_PROJECT_ID=gen-lang-client-0427104600` set; `GEMINI_API_KEY` awaits owner entry in Appwrite Console | 2026-12-27 |
| Convex (`convex.dev`) | Evaluated for reactive actions & vector search | Free Starter: 1M calls/mo, 0.5 GB DB, 1 GB storage, 0.5 GB text+vector search, 20 GB-h actions, 1 GB egress | **Skipped** — requires user sign-in at `https://auth.convex.dev` | 2026-12-27 |
| PocketBase on GCP `e2-micro` | Evaluated as self-hosted backend | **Skipped** — external IPv4 billing trap (~$3.65/mo) and VM ops overhead violate zero-cost rule | Not provisioned | 2026-12-27 |
| `api.dictionaryapi.dev` | Live English dictionary & human MP3 audio fallback (`PublicApisClient.fetchHumanAudioUrl`) | Free, no API key; rate limits apply | Read-only (runtime app) | 2026-12-27 |
| `api.mymemory.translated.net` | Live EN→HI translation fallback (`WordLookupHelper.kt`) | Free anonymous quota (~5,000 chars/day) — fallback only with caching | Read-only (runtime app) | Existing |
| `api.languagetool.org` | Grammar checking (`checkGrammar`) | Free public endpoint, no key; input capped at 600 chars | Read-only (runtime app) | 2026-12-27 |
| `api.opendictionary.dev` | Wiktionary v3 etymology & definitions (`fetchWordEtymology`) | Free, no key, CC BY-SA 4.0 attribution | Read-only (runtime app) | 2026-12-27 |
| `positivequotation.com` | Verified public-domain English proverbs (`fetchEnglishProverb`) | Free, no key | Read-only (runtime app) | 2026-12-27 |
| `game.dientuductho.com` | DEEPER Questions conversation prompts (`fetchConversationPrompt`, wired into `SpeakingChallengeScreen` with offline fallback) | Free, no key | Read-only (runtime app) | 2026-12-27 |
| `wordsohard.com` | Word validity & Scrabble score (`checkWordGameScore`) | Free, no key | Read-only (runtime app) | 2026-12-27 |
| `randomlexicon.com` | Random Word-of-the-Day (`fetchRandomWord`) | Free, no key | Read-only (runtime app) | 2026-12-27 |
| `sagius.app` / `zenquotes.io` | Daily quote with fallback (`fetchQuoteOfTheDay`) | Free, no key | Read-only (runtime app) | 2026-12-27 |
| Spaceflight News v4 / Inshorts / PoetryDB / OpenTDB / Wiktionary REST v1 / Datamuse | Home feed, classic poems, trivia, lexical relations (`PublicApisClient.kt`) | Free, no key; strict HTTPS allowlist | Read-only (runtime app) | Existing |

## 3. Excluded Public APIs (Verified 2026-12-27)
- `Noozra` (HTTP 401), `Chronicling America` (HTTP 308 redirect loop / instability), `BookRank` (DNS failure).

## 4. MCP Tool Candidates Evaluated (Phase 1 — Not Yet Connected)

| Candidate MCP | Category | Free Tier? | Data Access Risk | Recommendation |
| --- | --- | --- | --- | --- |
| Figma MCP | Design | Free Starter plan has limited Dev Mode/API rate limits | Reads design frames/components | Evaluate if Pankaj has Figma frames; otherwise use `design-references/` + SpeakX2 preview |
| Context7 MCP | Library docs | Free tier available | Reads public docs only (Compose, Kotlin, Room, AGP) | **Recommended** (marketplace plugin available) |
| GitHub MCP | Code hosting | Free with GitHub account | Read-only first; write per-scope approval | Optional alongside `git`/`gh` CLI |
| Google Drive MCP | Workspace | Free Google account | Read-only workspace inspection; ask before writes | Connect only if tools/assets are in Drive |
| Cloudflare R2 API | Storage/cache | Free tier: 10 GB/mo total (workspace rule caps combined buckets at **8 GB**) | Secrets/cache recall only; strict secret hygiene | Use only when recalling approved secrets or archiving lean release artifacts |
| `mobile-mcp` (Android) | Device testing | Open-source (free) | Local emulator control & screenshots | Defer to Phase 2 after Android SDK/emulator setup |
| Brave Search MCP | Phase 3 research | Free tier limited (~2,000 queries/mo) — check if card required before connecting | Public web search only | Evaluate in Phase 3; built-in web search can cover discovery without extra key |

## 5. Secret Handling Verification
- `GITHUB_ACCESS_TOKEN.txt` is read in memory only; zero token bytes written to code, logs, docs, or scratch files.
- No `google-services.json`, keystores, `.env`, Appwrite API keys, or `GEMINI_API_KEY` values committed in `pankj2726/SpeakX`.
- `app/build.gradle.kts` contains only client-side `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` (not a service-role secret).
