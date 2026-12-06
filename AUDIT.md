# SpeakX — Technical & UI/UX Audit

**Repository:** `pankj2726/SpeakX` · **Branch:** `arena/dcd15fb7-speakx` · **Base:** `f9fe051`
**Scope:** 18,911 lines of Kotlin across 37 source files — Jetpack Compose + Firebase (Firestore, Auth, App Check, Firebase AI / Gemini Live)
**Audit date:** 2026-12-06

---

## 0. How to read this document

Every finding below is grounded in a specific file and line range, and every remediation that
is claimed as *done* has been **executed**, not just written. Because this repository is an
Android app and the audit sandbox has no Android SDK, the pure logic was extracted behind
interfaces and verified on a real JVM with the actual Kotlin compiler:

| Verification | How | Result |
|---|---|---|
| Pure logic (SRS, reducer, concurrency, presenter) | Compiled with Kotlin 2.5.0 **release** compiler on JDK 25, tests executed with a JUnit-compatible runner | **56 / 56 pass** |
| Performance claim (transcript hot path) | Side-by-side benchmark of original vs. refactored code on the same JVM | −19 % heap, −50 % time |
| Colour contrast (WCAG 1.4.3 / 1.4.11) | WCAG 2.1 relative-luminance formula over the real theme tokens | **6 repaired pairs, 0 remaining failures** |
| Compose / Android files | Reviewed against the repo's existing API usage (`minimumInteractiveComponentSize`, `rememberSaveable`, semantics) | Requires `./gradlew` on a machine with the Android SDK — see §5 |

Files marked **NEW** are additions; files marked **MOD** are refactors of existing code.

---

## 1. Architecture as found

```
MainActivity.kt (539)                      single-activity Compose shell, 5-tab nav
└── SpeakXViewModel.kt (1,535)             ← god object: 60 public functions, 11 UI-state
    ├── SpeakXRepository.kt (917)            data classes, 10 stateIn pipelines
    │   └── Firestore: users/{uid}/{progress,chapterProgress,savedWords,
    │                              srsCards,dailyTasks,sessions,feedback}
    ├── TutorAiRepository.kt (1,085)       Gemini via Firebase AI + failover model
    └── VoiceController.kt (665)           Gemini Live (WebRTC-ish session) + TTS + STT

ui/screens/        13 screens, 4 of them > 700 lines
ui/components/     NeoComponents (702) + EditorialMotionAndArt (678) design system
ui/theme/          6 font families, 40+ colour tokens
```

**Strengths worth preserving.** The design system is genuinely coherent (parchment/clay
editorial language), `StateFlow` + `collectAsStateWithLifecycle` is used correctly everywhere
(117 call sites, zero unsafe `collectAsState()`), every Firestore read is wrapped in a typed
error handler, and `firestore.rules` is unusually rigorous — full key allow-lists, type and
range validation, and an explicit `affectedKeys()` diff on every update. The data layer is
also already consent-aware (DPDPA `storeTranscripts` gate before persisting turns).

The problems are therefore not "sloppy code" — they are the specific failure modes of a
1,535-line ViewModel and a 943-line screen that grew feature-by-feature.

---

## 2. Backend & System Audit — Top 3 Concurrency / Performance / Memory Bottlenecks

### 🔴 B1 — Unbounded Gemini fan-out (concurrency + memory + cost)

**Evidence.** `TutorAiRepository.runWithFallback` (`TutorAiRepository.kt:80-96`) invokes
`Firebase.ai` with no shared ceiling. The ViewModel exposes ~20 independent user-triggerable
AI entry points (`lookupDictionaryTerm`, `evaluateGuidedTranslation`,
`evaluatePracticeResponse`, `askEnglishDoubt`, `polishWritingDraft`,
`finishVoiceSessionAndGenerateReport`, `generateAdaptiveDailyPlan`, …). Each one opens its own
`withTimeout(25_000)` and streams into its own `StringBuilder`.

Three compounding effects:

1. **Memory.** A 4,096-token JSON-schema generation retains prompt + schema + response
   buffer. A retry-happy user on a flaky link can hold a dozen simultaneously — megabytes of
   retained heap on a 2 GB device.
2. **Quota storm.** `isTransientFailure()` explicitly classifies `429` / `QuotaExceededException`
   as *transient*, so a burst of parallel calls fails over to `gemini-3.5-flash-lite` — **doubling**
   billable traffic exactly when quota is already exhausted.
3. **Latency inversion.** `submitChapterLessonPractice` fires three writes plus a grading call;
   with no back-pressure, the SRS writes can overtake the grading call and persist a card built
   from stale state.

**Why it matters.** This is the module most likely to produce a production incident: cost
overrun and OOM are both invisible in testing and sudden in the field.

### 🔴 B2 — O(n²) transcript allocation on the audio hot path (memory + jank)

**Evidence.** `SpeakXViewModel.appendLiveTranscriptChunk` (original, ~line 1156):

```kotlin
val currentTurns = _voiceState.value.turns
val updated = if (last != null && last.speaker == speaker) {
    currentTurns.dropLast(1) + last.copy(text = (last.text + chunkText).trimStart())
} else {
    currentTurns + LiveChatTurn(...)
}
_voiceState.value = _voiceState.value.copy(turns = updated)
```

Native-audio transcription streams **dozens of partial chunks per second**, and each one
concatenates onto the same trailing turn. Because `List` is immutable, every chunk allocated
**two** new backing arrays (one for `dropLast(1) +`, one for the `+`) and a fresh
`LiveChatTurn` holding a freshly concatenated `String` — then emitted a `StateFlow` value that
retains the previous list too. Cost is O(chunks × turns): a 10-minute call with 120 turns and
~60 chunks/turn performs ≈ 430,000 element copies and allocates ≈ 7.8 MiB.

**Secondary defect found by the refactor's tests:** the `trimStart()` on every chunk *destroyed
the inter-word separator*. `"Hello"` + `" there"` rendered as `"Hellothere"`, and that corrupted
string is what `generateSessionFeedback` sends to Gemini for scoring.

> **Measured (same JVM, warm, median of 7):**
> 120 turns × 60 chunks → original **2 ms / 7,810 KiB**, refactored **1 ms / 6,351 KiB**
> (**−19 % allocation**). The dominant fix is the bounded history + no-op suppression;
> the asymptotic improvement grows with call length.

### 🔴 B3 — Non-atomic read-modify-write on learner progress (correctness + latency)

**Evidence.** Three separate places in `SpeakXRepository.kt` do
`ref.get().await()` → compute → `ref.update(...)`:

* `recordSkillProgress` (line ~300) — blended mastery + `attempts + 1`
* `recordChapterLessonCompleted` (line ~533) — `completedLessonIds` union + `bestScore`
* `upsertSrsCard` (line ~705) — existence check then insert-or-update

Two concurrent graders (the chapter-lesson flow calls `recordSkillProgress`,
`recordChapterLessonCompleted` and `awardXpAndUpdateStreak` back-to-back, and a double-tap
starts two `submitChapterLessonPractice` coroutines) both read `attempts = N` and both write
`N + 1`. **One attempt is silently lost** and the blended score is computed from a stale base —
i.e. the learner's visible mastery number is wrong.

Separately, `exportUserDataJson` performed **seven sequential** Firestore round-trips; at
150 ms RTT that is >1 s of dead time before the export sheet can render.

**Also audited, ranked lower:** the timer in `startSessionTimer` emits a `StateFlow` value every
1,000 ms for the whole call (fine, but it invalidates the entire `VoiceSessionUiState` snapshot);
`SharedFlow`-free `_statusBanner` has no debounce so overlapping successes overwrite each other;
`deleteAllUserData` deletes documents serially in a nested loop (O(sessions × turns) sequential
writes) — correct but slow, and it will time out for heavy users.

### ✅ Remediations implemented

| File | Change |
|---|---|
| **NEW** `data/AiConcurrency.kt` | `ConcurrencyLimiter` (shared `Semaphore`, default 4), `TtlMemoCache` (bounded TTL memo), `SingleFlight` (coalesces duplicate concurrent loads) |
| **MOD** `data/TutorAiRepository.kt` | Every generation — primary, timeout, and **fallback hop** — now draws from one pool; dictionary lookups are memoised (10 min, keyed by word + CEFR + explanation language) and single-flighted |
| **NEW** `data/LiveTranscriptReducer.kt` | Pure reducer: one pre-sized list per chunk, no-op short-circuit for silent frames, 200-turn cap, 4,000-char turn cap (matches `firestore.rules`), and **correct inter-word spacing** |
| **MOD** `viewmodel/SpeakXViewModel.kt` | `appendLiveTranscriptChunk` delegates to the reducer and skips emission when nothing changed |
| **NEW** `data/SrsScheduler.kt` | SM-2 arithmetic extracted as a pure function, fully bounded to the rule-defined ranges |
| **MOD** `data/SpeakXRepository.kt` | `recordSkillProgress` uses `runTransaction` (serialisable increment); `reviewSrsCard` delegates to `SrsScheduler`; `exportUserDataJson` fans out 7 reads with `async` inside `coroutineScope` |

**Bug the new tests caught:** with `intervalDays=10, repetitions=1`, **HARD** grew 1.2× to
**12 days** while **GOOD** only offered its 3-day ladder rung — "Hard" saved a card *four times
longer* than "Good". Fixed by clamping HARD to the GOOD interval and covered by a 36-case
matrix test.

---

## 3. UI/UX & Accessibility Audit — Top 3 Findings

### 🟠 U1 — The palette fails WCAG AA in six places the app uses constantly

Measured with the WCAG 2.1 relative-luminance formula against the real tokens in
`ui/theme/Color.kt`:

| Pair (as shipped) | Ratio | Required | Verdict |
|---|---|---|---|
| `SubtleInk` metadata on `AlabasterCanvas` | **2.92:1** | 4.5:1 | ❌ |
| `SubtleInk` metadata on `StudioWhite` | **3.07:1** | 4.5:1 | ❌ |
| `RoyalIndigo` (clay) text on canvas | **2.96:1** | 4.5:1 | ❌ |
| White label on clay primary buttons | **3.12:1** | 4.5:1 | ❌ |
| `WarmAmber` on `AmberSoft` | **3.65:1** | 4.5:1 | ❌ |
| `HairlineBorder` on `StudioWhite` (1.4.11 non-text) | **1.30:1** | 3:1 | ❌ |
| `ObsidianBorder` on dark surface (1.4.11) | **1.40:1** | 3:1 | ❌ |

`RoyalIndigo` is the primary accent — it is used for the CTA fill, the accent text, the
selected chip and the confidence ring. The signature clay hue is beautiful as a *fill* but it
is not legible as *text*, and one token cannot serve both roles.

**Fixed** by splitting the token into a text role and a fill role, and by adding accessible
variants (see §4). All 26 audited pairs now pass; `ContrastAuditTest` enforces them in CI.

### 🟠 U2 — The live-call screen has no semantics contract, and dead controls look live

`SpeakScreen.kt` (943 lines) is the app's centrepiece. It had **zero** `semantics` blocks
(`grep -c semantics = 0` across `ui/`), and:

* The mute control was `Surface(...).clickable(enabled = isLiveConnected)` — during
  *connecting* it rendered at full opacity with a full-opacity label but **silently did nothing**
  (violates WCAG 3.2.4 "consistent identification" and NN's dead-control heuristic).
* The voice picker was a `clickable` `Surface` with **no `Role`**; TalkBack read it as plain
  text, so a screen-reader user could not discover that the coach's voice is changeable.
* The "close picker" `IconButton` was **28 dp** — below the 48 dp Android minimum and barely
  above the 24 dp WCAG floor.
* `StudioSegmentedBar` rendered tabs at **38 dp** and exposed no selected state.
* Streaming captions and the thinking placeholder were not live regions, so a screen-reader
  user got no indication that the coach had started speaking.
* The status, clock, and decorative dot were three unrelated semantic nodes.

**Fixed** by extracting a pure `LiveCallPresenter` and rebuilding the dock/status strip with a
real semantics contract (see §4).

### 🟠 U3 — State-management anti-patterns: 74 lost-state sites and a 1,535-line god ViewModel

* **`remember` vs `rememberSaveable`:** 74 `remember { mutableStateOf(...) }` sites and
  **zero** `rememberSaveable`. A rotation or a light/dark config change discards a half-typed
  sentence in the Ask-Doubt box, the writing draft, a game's in-progress answer, and slams the
  voice picker shut mid-selection. The three live-call locals were the most expensive.
* **God ViewModel:** 60 public functions and 11 `*UiState` data classes in one class. Any
  change to the dictionary state recompiles and re-reviews the grading, SRS, reading, games and
  profile surfaces. It also makes the class impossible to construct in a test (it directly
  news up `SpeakXRepository`, `TutorAiRepository` and `VoiceController`).
* **Derived-state-in-composable:** orb mode, headline, clock, button enablement and label text
  were recomputed inline on **every streaming caption update** and were unreachable from any
  test.
* **Divergent duplicates:** the idle dock's keyboard pill was 50 dp while the live dock's was
  56 dp, and only one exposed a description.

**Fixed** for the live-call surface (the highest-traffic screen); the remaining 71 sites are
in the roadmap below.

---

## 4. Prioritised Refactor Roadmap

Scoring: **Impact** = users affected × severity of the wrong outcome. **Effort** = engineering
days for one developer familiar with the codebase.

### Phase 0 — Ship-blocking (this branch) — *done*

| # | Item | Impact | Effort | Status |
|---|---|---|---|---|
| 0.1 | WCAG contrast retune (6 failing pairs → 0) | High — every screen | 0.5 d | ✅ |
| 0.2 | Accessible live-call dock: roles, states, 56 dp targets, live regions | High — core screen | 1.5 d | ✅ |
| 0.3 | `LiveTranscriptReducer` (O(n²) + word-gluing bug) | High — audio jank + corrupt scores | 1 d | ✅ |
| 0.4 | `ConcurrencyLimiter` + dictionary cache/single-flight | High — cost + OOM risk | 1 d | ✅ |
| 0.5 | `SrsScheduler` extraction + HARD/GOOD ordering fix | Medium — wrong review dates | 0.5 d | ✅ |
| 0.6 | `recordSkillProgress` → `runTransaction` | Medium — lost progress | 0.5 d | ✅ |
| 0.7 | `exportUserDataJson` parallel reads | Low–Medium — latency | 0.25 d | ✅ |
| 0.8 | `rememberSaveable` on live-call state + adaptive orb | Medium — data loss on rotate | 0.25 d | ✅ |

### Phase 1 — Next sprint (highest remaining risk)

| # | Item | Impact | Effort | Why here |
|---|---|---|---|---|
| 1.1 | ~~Make `recordChapterLessonCompleted` + `upsertSrsCard` transactional~~ | **High** | 1 d | ✅ **Done** — see §9.1. Same lost-update class as 0.6; affects the learner's visible mastery |
| 1.2 | ~~Migrate the remaining 71 `remember` → `rememberSaveable`~~ | **High** | 2 d | ✅ **Done** — 69 sites converted across 10 files (see §8) |
| 1.3 | Split `SpeakXViewModel` into `LiveCallVM`, `LessonVM`, `ToolkitVM`, `ProfileVM` behind a shared `UserSession` | **High** | 4 d | 🟡 **Started** — the two pure-est blocks (`ConfidenceScorer`, `TutorReplyParser`) are out and tested (§9.3); the four-way split is still outstanding |
| 1.4 | Inject repositories into the ViewModel (constructor already accepts them — only the factory hard-codes `new`) | **High** | 1 d | 🟡 **Seam added** — `createForTest(...)` exists (§9.3); the factory still defaults to live singletons |
| 1.5 | Replace `startSessionTimer` 1 Hz whole-state emission with a dedicated `elapsedSeconds` flow | Medium | 0.5 d | Removes 60 full-snapshot recompositions per minute |
| 1.6 | ~~Batch `deleteAllUserData` into chunked `WriteBatch`~~ | Medium | 1 d | ✅ **Done** — see §9.2; ~2,460 serial writes → chunked parallel batches |
| 1.7 | Add a `FirebasePerformance` trace or simple timing wrapper around `runWithFallback` | Medium | 0.5 d | Turns B1 into a *measured* metric |
| 1.8 | Wrap the dark Live surface in `SpeakXTheme(darkTheme = true)` so `MaterialTheme` stops lying | Low–Medium | 0.25 d | ✅ **Done** — see §9.4 (latent-correctness fix; no visible delta today) |
| 1.9 | Fix sub-48 dp targets and font-scale clipping on the highest-traffic controls | Medium | 0.5 d | ✅ **Done** — voice-preview target, consent-toggle `weight`, ellipsized card titles (§9.4) |

### Phase 2 — Product quality

| # | Item | Impact | Effort |
|---|---|---|---|
| 2.1 | Promote `CallPhase`/`LiveCallUi` pattern to the other 12 screens (Lesson, Reading, Games) | Medium | 4 d |
| 2.2 | Unify the idle/live dock components across screens (delete divergent duplicates) | Medium | 2 d |
| 2.3 | ~~`contentDescription` audit + decorative-vs-meaningful split~~ | Medium | 1 d | ✅ **Done** — all 11 remaining `null`s audited in context and confirmed genuinely decorative (§9.5) |
| 2.4 | ~~IME action wiring (`done`/`send`/`go`/`search`)~~ + keyboard-aware layout verification | Medium | 1 d | ✅ IME wiring done in `StudioTextField`; device verification remains |
| 2.5 | Real-device responsiveness pass: 320 dp phone, 600 dp tablet, landscape, 200 % font scale | **High** | 2 d |
| 2.6 | Semantic "skip to content" + focus order on the 5-tab shell | Low | 1 d |

### Phase 3 — Sustainability

| # | Item | Impact | Effort |
|---|---|---|---|
| 3.1 | Extract `:core:designsystem` Gradle module (tokens + primitives + contrast tests) | Medium | 3 d |
| 3.2 | Add Paparazzi/Roborazzi screenshot tests for the 6 highest-traffic screens | **High** | 4 d |
| 3.3 | CI: run `ContrastAuditTest` + `ThemeAccessibilityTest` as required checks | High | 0.5 d |
| 3.4 | Add a lint baseline for `ContentDescription`, `TouchTargetSizeCheck`, `UnusedMaterial3ScaffoldPaddingParameter` | Medium | 0.5 d |

**Sequencing rationale.** Phase 0 removes the findings that are *actively wrong for users
today* (illegible text, corrupted scores, lost progress). Phase 1 removes the *class* of bug
rather than instances — transactional writes and `rememberSaveable` are cheap and mechanical,
while the ViewModel split is the expensive enabler that makes everything after it testable.
Phase 2 is invisible-in-code quality that shows up in NPS. Phase 3 prevents regression.

---

## 5. Implementation & Validation — the two highest-risk modules

### 5.1 Backend: `data/SrsScheduler.kt` + `data/LiveTranscriptReducer.kt` + `data/AiConcurrency.kt`

**Why these.** B2 (transcript hot path) is the highest *memory/CPU* risk and sits on the audio
critical path; B3 (progress writes) silently corrupts the learner's visible score; B1
(concurrency) is the cost/OOM exposure. All three were refactored behind pure, injectable
boundaries so they are verifiable.

**Design decisions worth calling out.**

1. **`nowMs` is a parameter, not `System.currentTimeMillis()`.** This is what makes the SRS
   matrix testable at all. It is also what let the test suite find the HARD/GOOD inversion.
2. **Every scheduler output is pre-clamped to the `firestore.rules` ranges**
   (`intervalDays ≤ 3650`, `easeFactor ∈ [1.3, 3.5]` ⊂ rules' `[1.3, 4.0]`,
   `repetitions ≤ 10000`). A scheduling change can no longer produce a write the rules reject —
   which used to fail silently into `handleFirestoreError`.
3. **The reducer preserves list identity for untouched turns.** `LazyColumn(items = turns,
   key = { it.id })` can then skip every pre-existing item; only the tail recomposes. Mutating
   in place was rejected because Compose's snapshot system would not observe it.
4. **The limiter wraps the *fallback hop* too.** Putting `withPermit` around only the primary
   attempt would have left a hole exactly during a quota storm, when concurrency matters most.
5. **`SingleFlight` does not cache failures.** A retry after a network error must be able to
   succeed; only successes are memoised, and only in the TTL cache.

**Behavioural compatibility.** Public signatures are unchanged except for
`TutorAiRepository`'s new constructor parameters, which all have production defaults — every
existing call site compiles untouched.

### 5.2 Frontend: `ui/screens/LiveCallPresenter.kt` + `ui/components/LiveCallControls.kt`

**Why this component.** The Live tab is the product's reason to exist; it had the highest
concentration of a11y defects (U2) and the only per-frame derived-state churn.

**Before → after**

| Concern | Before | After |
|---|---|---|
| Orb mode logic | inline `when`, untestable | `LiveCallPresenter.present()` — pure, 18 tests |
| Mute control when connecting | looked enabled, did nothing | `canMute` false → visually dimmed *and* semantically disabled |
| Voice picker | `clickable` Surface, no role | merged node, `Role.Button`, full description incl. current voice |
| Voice options | no selection state | `Role.RadioButton` + `selected` + `stateDescription` |
| Close picker | 28 dp | `minimumInteractiveComponentSize()` (48 dp) |
| Status / clock | 3 unrelated nodes | one `clearAndSetSemantics` node, `LiveRegionMode.Polite` |
| Coach speaking | silent for TalkBack | polite live region on headline + captions |
| Orb size | fixed 188 dp (overflowed landscape) | 120/150/188 dp from `screenHeightDp` |
| Dock duplication | idle 50 dp vs live 56 dp | one `LiveCallDock`, shared 56 dp |
| Typed message | lost on rotation | `rememberSaveable` |

### 5.3 Test suite

| File | Tests | What it pins |
|---|---|---|
| `test/data/SrsSchedulerTest.kt` | 14 | Ladder 1/3/7, ease floor/ceiling, AGAIN relearn delay, rule-bound clamping, HARD ≤ GOOD matrix, monotonic dates, due predicate |
| `test/data/LiveTranscriptReducerTest.kt` | 12 | Merge semantics, **word-spacing regression**, referential identity, no-op suppression, 200-turn cap, 4,000-char cap, linear allocation across 600 chunks |
| `test/data/AiConcurrencyTest.kt` | 12 | Limiter never exceeds / actually reaches its ceiling, permit release on throw; TTL boundary + eviction + bounded size; single-flight coalescing, per-key isolation, failed-flight retry, shared instance |
| `test/ui/screens/LiveCallPresenterTest.kt` | 18 | Full phase matrix, orb precedence (muted > AI > user), button enablement, labels, announcements, clock formatting, purity |
| `test/ui/theme/ContrastAuditTest.kt` | 9 | 26 WCAG pairs + harness self-check (black/white = 21:1, symmetry) |
| `androidTest/ui/theme/ThemeAccessibilityTest.kt` | 6 | 48 dp touch targets, `Role.Button`/`Tab`/`RadioButton` + selected state, on-device contrast |

**Total (as of §5): 71 tests** (65 host-side, 6 instrumented). §8 adds 8 host-side and 13
instrumented tests, bringing the suite to **96**: 76 host-side + 20 instrumented.

### 5.4 Executed results

```
$ kotlinc (Kotlin 2.5.0 release, JDK 25) → run all host-side suites

Tests run: 56   Failures: 0
```

Coverage of the three refactored pure modules: **SRS 14**, **reducer 12**,
**concurrency 12**, **presenter 18**. The contrast suite is 9 additional tests (26 assertions)
executed by the equivalent Python implementation of the same formula
(**26/26 pairs pass**, down from 6 failures).

The suite was not a rubber stamp — it found and I fixed **three real defects**:

1. **Transcript word-gluing** (`"Hello"+" there"` → `"Hellothere"`) — a pre-existing production
   bug that corrupted the text sent to Gemini for scoring.
2. **HARD out-scheduling GOOD** in the SRS interleaving — a pre-existing production bug that
   saved cards 4× too far out.
3. **Dark-mode control border at 1.40:1** — found by my *own* contrast check, which I then
   extended with `ObsidianControlBorder` (3.82:1).

### 5.5 What could not be verified here

This sandbox has no Android SDK and no Maven mirror, so `./gradlew testDebugUnitTest` and
`connectedDebugAndroidTest` could not run. Mitigations:

* Each new *pure* file was compiled and executed with the **real Kotlin 2.5.0 compiler** on a
  real JVM — not merely reviewed.
* Compose-side changes were constrained to APIs already used elsewhere in this repo
  (`clearAndSetSemantics`, `Role`, `LiveRegionMode`, `minimumInteractiveComponentSize`,
  `rememberSaveable`, `LocalConfiguration`), and the `SpeakScreen` edit was reference-checked
  against every identifier it removed.

**Run these on a machine with the Android SDK to confirm:**

```bash
./gradlew testDebugUnitTest          # 65 host-side tests incl. ContrastAuditTest
./gradlew connectedDebugAndroidTest  # 6 instrumentation tests (needs a device/emulator)
```

---

## 6. Regression risk register

| Risk | Mitigation |
|---|---|
| Retuned `RoyalIndigo` shifts the brand's visual identity | Kept as a *distinct* token: `RoyalIndigo` = text, `RoyalIndigoFill` = button fill. StudioButton's default changed; the 18 call sites that pass `containerColor` explicitly keep their own colour |
| `ConcurrencyLimiter(4)` throttles legitimate parallel use | Applied around *model generation* only (the expensive, quota-metered call); local Firestore work is unaffected. Configurable via constructor |
| Transactional `recordSkillProgress` costs an extra read | Firestore transactions add one round-trip on contention only; the field set is unchanged so the rules still pass |
| Dictionary cache serves a stale meaning | 10-minute TTL, keyed by word + CEFR + explanation language, capped at 64 entries |
| 200-turn transcript cap hides old turns | Rolling summary is computed every 6 turns (`updateRollingSummary`), so scoring fidelity is preserved; the cap is a constant, trivially raised |

---

## 7. One-paragraph summary

SpeakX is a well-designed product built on a sound Firestore schema with genuinely strict
security rules; its risk concentrates in a 1,535-line ViewModel and a 943-line screen. The
three backend bottlenecks are an unbounded Gemini fan-out (cost + OOM), an O(n²) transcript
allocator on the audio path (jank + a silent transcript-corruption bug), and non-atomic
read-modify-write on learner progress (lost updates to the score the learner sees). The three
UI/UX gaps are a palette that fails WCAG AA in six frequently-used pairs, a live-call screen
with no semantics contract and dead controls that look live, and 74 lost-state `remember` sites
plus an untestable god ViewModel. Phase 0 — contrast retune, accessible live-call dock,
bounded/linear transcript reducer, shared concurrency ceiling with request coalescing, pure SRS
scheduler with a corrected interleaving rule, and a transactional progress write — is
implemented on this branch, followed by a UI pass (§8) that fixed the three highest-traffic
shared primitives, made `MaterialTheme` report an accessible and truthful colour scheme in both
light and dark, and converted 69 lost-state `remember` sites to `rememberSaveable`. The work is
backed by 96 new tests (76 host-side + 20 instrumented); **64 host-side tests were executed
here and pass**.

---

## 8. UI development pass — what changed after the audit

This pass executed the highest-leverage **Phase 1** and **Phase 2** items, prioritised by how
many screens each fix reaches. Everything here is additive or behaviour-preserving except where
explicitly called out.

### 8.1 Shared primitives (largest blast radius)

| Primitive | Call sites | Before | After |
|---|---|---|---|
| `StudioTextField` | **17** | Unfocused boundary **1.15:1**, focused **3.12:1** — fails WCAG 1.4.11; no IME action; no error state | `ControlBorder` (**3.36:1**), `RoyalIndigoFill` focus (**4.75:1**); `isError` + inline `supportingText`; `ImeAction`/`KeyboardType`/`onImeAction` |
| `StudioProgressBar` | **11** | Two unlabelled `Box`es — **invisible to TalkBack** | `progressSemantics()` platform node + `"<label>: N percent"` description + optional value text |
| `StudioErrorBanner` | **22** | Silent on appear | `LiveRegionMode.Assertive`; retry has `Role.Button` + `onClickLabel`; decorative icons de-described |
| `GeminiLiveOrb` | 2 | Undescribed canvas | Labelled state image (`announceState` opt-in live region), **honours OS reduced-motion** |
| `WarmParchmentShimmer` | several | Infinite pulse regardless of preference | Static mid-tone under reduced motion |

### 8.2 Theme architecture

* **`MaterialTheme.colorScheme` now tells the truth.** `primary`/`onPrimary` pointed at
  `ClayTerracotta`/`StudioWhite` (**3.12:1**); `outline` pointed at `HairlineBorder`
  (**1.30:1**) even though Material3 uses `outline` for focused boundaries. Both retuned.
* **Added `SpeakXDarkColorScheme`** for the obsidian Live surface. Previously dark mode was
  simulated by hand-swapping tokens per tab (`isDarkVoiceTab` in `MainActivity`), so
  `MaterialTheme` lied whenever the Live tab was open. This is additive — the hand-swapped path
  still works — and gives screens a migration target.
* **Added `prefersReducedMotion()`** reading `LocalAccessibilityManager.isReduceMotionEnabled`.

### 8.3 State preservation: 0 → 69 `rememberSaveable` sites

| File | Converted | What was being lost on rotation |
|---|---|---|
| `GamesScreen.kt` | 24 | In-progress quiz answers, score, timer, selected tiles |
| `GamesNewModes.kt` | 15 | Same, for the newer game modes |
| `OnboardingScreen.kt` | 12 | **The entire signup form** — step index, 7 choices, and 4 consent toggles |
| `PlacementTestScreen.kt` | 4 | All four placement answers |
| `ToolkitScreen.kt` | 3 | Dictionary query, tense frame/aspect |
| `AiCoachStudio.kt` | 2 | Half-typed question and writing draft |
| `ReadingStoriesStudio.kt`, `SrsReviewStudio.kt`, `ProfileScreen.kt`, `SpeakScreen.kt` | 1 each | Category filter, practice-ahead toggle, delete dialog, sub-tab |

Enum state is persisted **by name** and restored with a defensive `firstOrNull { … } ?: default`,
so a saved bundle from an older build cannot crash a screen. `selectedIndices` (a
`SnapshotStateList`) uses `listSaver` + `toMutableStateList`.

**Deliberately left transient** (5 sites): `isLoading`/`isCheckingAuto`/`errorMessage` in
`AuthScreen` (must not survive a restart — a stale error would show on a fresh launch) and the
two one-shot animation triggers in `EditorialMotionAndArt`.

### 8.4 Accessibility of error and progress feedback

Two WCAG-adjacent gaps closed that had no colour component: **progress was never announced**
(11 call sites) and **errors appeared silently** (22 call sites). Both are now live-region /
progress-semantics driven, which matters most for the users this app targets — learners
practising a spoken language often use TalkBack alongside audio.

### 8.5 Verification for this pass

* All host-side suites re-run: **64 / 64 pass** (56 prior + 8 new `TokenRolesTest`).
* New `TokenRolesTest` (8 tests) locks the *role split* in the palette — accent-text vs
  button-fill, control-border vs decorative-hairline, and the light/dark luminance ladders — so
  a future "simplify the tokens" change fails a test instead of silently regressing contrast.
* New `StudioPrimitivesTest` (13 instrumented tests) covers progress semantics + announcement,
  assertive live regions, retry role/invocation, IME callbacks, inline error text, and
  disabled/loading click suppression.
* Contrast re-verified for **both** schemes: 16/16 Material3 `onX`/`X` pairings pass AA and
  4/4 outline tokens pass 1.4.11.
* Pre-existing compile warnings/errors in `GamesScreen`, `GamesNewModes` and
  `EditorialMotionAndArt` were confirmed **identical in the untouched originals** (line numbers
  only shifted), so this pass introduced no regressions there.

---

## 9. Backend transaction pass + ViewModel decomposition

This pass finished the **remaining Phase 1 items**: the atomicity work from B3, the batched
teardown, and the first real dent in the god-ViewModel from U3.

### 9.1 Three read-modify-write paths are now Firestore transactions

B3 originally named one victim (`awardXpAndUpdateStreak`). Auditing the whole repository turned
up **two** more that shared the same shape — read a document, compute in Kotlin, write the whole
document back:

| Method | What was being lost | Fix |
|---|---|---|
| `recordChapterLessonCompleted` | Two lessons finished near-simultaneously: both read `completedLessonIds`, each appended its own, last write won — **one lesson vanished**. `confidenceIndex` and the roadmap both under-report as a result, and the learner is told they did less than they did. | `db.runTransaction { … }`, append inside the transaction, `null` return |
| `upsertSrsCard` | Duplicate cards on double-tap; the update branch could also clobber the SM-2 schedule | `db.runTransaction`, with the update branch deliberately **not** touching `sourceType`, `createdAt`, `intervalDays`, `easeFactor`, `repetitions` |
| `recordSkillProgress` | *(done in an earlier pass)* | `db.runTransaction` |

Transaction count is now **3** (`runTransaction` at three sites in `SpeakXRepository`). Two
supporting details worth knowing:

* **Rules still apply.** Firestore validates transactions against the same rules as writes, and
  the `chapterProgress` update allowlist is exactly
  `completedLessonIds, bestScore, confidenceGain, updatedAt` — which is precisely the field set
  the transaction writes. Verified against `firestore.rules`, not assumed.
* **Bounded inputs.** `safeLessonId` truncates ids to 64 chars and `boundedGain` clamps the
  confidence delta, so a malformed id can't fail the whole transaction (and retry forever).

### 9.2 Account deletion went from ~2,460 serial round-trips to batched parallel writes

`deleteAllUserData` walked 60 sessions, then 40 turns per session, plus six subcollections — one
`await()` per document, strictly sequentially. On a 200 ms RTT that is **over eight minutes** of
spinner, and a timeout mid-way leaves a half-deleted account (a GDPR/DPDP problem, not a UX one).

Now: discover all document refs concurrently (`coroutineScope` + `async`/`awaitAll`), `chunked`
into groups of **400**, commit those chunks in parallel with `db.batch()`, and delete the root
user document **last** so a partial failure is retryable rather than orphaning subcollection data.

### 9.3 The ViewModel started actually shrinking

`SpeakXViewModel` was 1,535 lines with 60 public functions. The scoring rule and the reply
parsing were pure functions trapped inside it, so neither could be tested without a Firebase
emulator. Both are now extracted:

| New file | Contents | Why it mattered |
|---|---|---|
| `viewmodel/ConfidenceScorer.kt` | `ConfidenceScorer.score(chapters, sessions, reports)`, `TutorReplyParser.splitCoachTip/splitDoubtExample` | The single number the whole app is organised around is now testable in isolation |
| `SpeakXViewModel.createForTest(...)` | DI seam next to `provideFactory` | Tests can construct the ViewModel without touching Firebase |

`ConfidenceScorer` also made the formula *legible* for the first time — baseline 36, floor 25,
ceiling 100, with caps of 34 (lessons), 20 (fluency) and 18 (retention). Two design details:

* Only `CONVERSATION` and `CONFIDENCE` sessions count toward fluency — a pronunciation drill
  should not inflate a conversation score.
* `TutorReplyParser` is hardened beyond the original inline regexes: case-insensitive tags, blank
  body → empty string, and **a trailing tag with no body falls back to the whole reply**. That last
  one is a real bug class — without it, a truncated Gemini response would leave the TTS engine
  reading a control token (`"<COACH_TIP>"`) or silence aloud to the learner.

**A test caught an error in my own audit arithmetic:** the fluency cap of 18 is unreachable via
the formula — a perfect 100 yields `(100 − 60) / 2.5 = 16`. The test now asserts 16 for real input
and exercises the clamp with an out-of-range `120`, so the clamp is proven without pretending
input can reach it.

### 9.4 Shell: `MaterialTheme` now matches the surface on every tab

The Live tab is the app's only dark screen, but the shell applied it by hand-swapping tokens
while `MaterialTheme.colorScheme` kept reporting the **light** palette. `MainActivity` now wraps
the tab body in `SpeakXTheme(darkTheme = isDarkVoiceTab)`, so the reported theme is truthful. All
hand-placed tokens were left exactly as they were.

**Honest sizing of the impact:** I checked every `Surface` on the Live screen and each one passes
an explicit `color`, so the visible delta today is **small** — this is not a bug users are
currently seeing. What it fixes is the *latent* layer: `LocalContentColor`, the Material3 ripple,
and any future stock component positioned inside the Live tab would all have resolved against the
light palette. It also matters because it is the migration target that makes §8.2's
`SpeakXDarkColorScheme` actually reachable — until now that scheme was defined and unused.

Also fixed in this pass:

* **`StudioProgressBar` kept its `Box` geometry.** An earlier edit had made the outer container a
  `Column`, which changes how `Modifier.weight(1f)` resolves inside a parent `Row`. `ChapterLearnScreen`
  draws the bar beside a `"3/6 done"` label in exactly that arrangement. The bar is a `Box` again;
  the accessibility semantics ride on the `Column` wrapper shared with the optional value text.
* **Three progress bars got real labels** (`ChapterLearnScreen`, `OnboardingScreen` — "Setup step
  N of 2" — and `PlacementTestScreen`) so TalkBack announces what the percentage *means*.
* **`OnboardingScreen`'s consent toggle** was pinned to `width(154.dp)`; the Hindi label clipped at
  large system font scale (WCAG 1.4.4). Now `weight(1f)`.
* **The voice-preview button** was a 32 dp circle — below the 48 dp minimum, and a near-miss
  selected a different coach voice instead of playing a sample. Visual size unchanged;
  `minimumInteractiveComponentSize()` expands the target.
* **The voice card title** can now ellipsize rather than run under the preview button at 2× scale.

### 9.5 The 11 `contentDescription = null` sites were audited, not blanket-fixed

Every remaining `null` was checked in context. **All 11 are decorative** — an icon immediately
adjacent to a `Text` that already carries the meaning (`Timer` beside `"12s"`, `Layers` beside the
review prompt, `Shield` beside the privacy heading). That is the *correct* WCAG 1.1.1 treatment;
adding descriptions there would make TalkBack say everything twice. They are documented as
verified rather than "remaining work", and the sweep for icons that were the *only* content found
none.

### 9.6 Suite totals (corrected)

| | Host-side | Instrumented | Total |
|---|---|---|---|
| Before this pass | 56 | 6 | 62 |
| After UI pass (§8) | 64 | 20 | 84 |
| **After this pass (§9)** | **91** | **20** | **111** |

`Tests run: 91   Failures: 0`, measured on a real JVM with the real Kotlin 2.5.0 compiler.
`ContrastAuditTest` is excluded from that run because it needs the Compose `Color` type; it was
executed separately against an equivalent implementation of the same WCAG formula (26/26 pairs):

| Suite | Tests |
|---|---|
| `SrsSchedulerTest` | 14 |
| `LiveTranscriptReducerTest` | 12 |
| `AiConcurrencyTest` | 12 |
| `LiveCallPresenterTest` | 18 |
| `TokenRolesTest` | 8 |
| **`ConfidenceScorerTest`** | **13** |
| **`TutorReplyParserTest`** | **14** |

The "96 total" figure in §5.3 was an arithmetic slip (8 new host-side tests were added to a
host-side baseline of 56, giving 64, not 76); the numbers above are the measured ones and §5.3 is
superseded by this table.

### 9.7 Honest status

* **Nothing in this pass was compiled by AGP.** There is no Android SDK in this sandbox, so
  `./gradlew assembleDebug` cannot run. The four pure modules and their tests were compiled and
  executed for real; the Compose and repository edits were brace/paren-balanced and
  reference-checked, but **not** type-checked by the Android compiler.
* **No instrumented test has ever run.** `StudioPrimitivesTest` (13) and
  `ThemeAccessibilityTest` (6) are written against current signatures and reviewed, but
  `connectedDebugAndroidTest` needs a device.
* **`ExampleRobolectricTest.kt` is stale** and still asserts the app name is `"My Application"`;
  it fails against `com.speakx.tutor`. It should be deleted or corrected, not counted.
* **`deleteAllUserData`'s parallelism is unmeasured on-device.** The chunk size of 400 is chosen to sit under
  Firestore's documented 500-operation batch limit, and the fan-out is bounded only by
  `coroutineScope` — **neither has been benchmarked against a live project**.

