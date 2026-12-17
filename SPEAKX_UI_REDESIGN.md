# SpeakX UI Reinvention — Reference → Implementation

> **Superseded by Master Plan v2.0** — see [`SPEAKX_UI_V2_IMPLEMENTATION.md`](SPEAKX_UI_V2_IMPLEMENTATION.md)
> and the living spec [`DESIGN-SYSTEM.md`](DESIGN-SYSTEM.md). This file records the v1
> board→implementation mapping and verification.

How the eight attached design boards map to the shipped Compose UI. The boards agree on one
visual language — **Warm Editorial Neo-Brutalism × Anthropic-Inspired Humanist** (deep
plum-charcoal canvas, warm ivory paper blocks, lavender accents, serif display + Inter UI,
humanist editorial illustration) — and disagree only in IA details (tab labels, mock feature
clusters). Where they disagreed, the app's real IA and product integrity won.

## Global re-skin (all screens)

- **Palette flip**: the parchment/clay light system became the Night Studio palette
  (`ui/theme/Color.kt`) — 61 files migrated to honest role names (`NightCanvas`, `IvoryInk`,
  `LavenderAction`, …), every pair WCAG-verified (`ContrastAuditTest`).
- **Type**: Newsreader serif display (italic accents like the boards' *Confidence.*) + Inter.
- **Shell** (`MainActivity`): brand bar `✳ SpeakX · Pro · avatar` (avatar taps to Profile), and
  the bottom nav relabeled to the boards' vocabulary — **Home · Library · Speak · Games ·
  Profile** — with night-surface bar and lavender active states.
- **Illustration set** (new, `res/drawable/`): home hero (learner with headphones + lavender
  blob), reading-studio book art, flashcard review art, auth speech-bubbles, arcade trophy,
  tutor portrait. All in one editorial style, deep-plum ground, cream/lavender palette.
- **Reduced Motion** is now a real, persisted in-app switch (Profile → Appearance &
  Accessibility) honored by every reveal, transition and ambient loop via
  `LocalReducedMotionOverride` ORed with the OS setting.

## Screen map

| Board screen | Shipped in | What was built |
|---|---|---|
| **Home** — *Learn English with Confidence* | `ChapterLearnScreen` | Editorial hero: serif headline with italic lavender *Confidence.*, `Practice. Improve. Speak.`, cream **Start Learning** CTA wired to the next unfinished lesson, hero illustration. **Your Learning Journey** card: daily-goal ring (real %), practice-minutes target, streak flame, XP/CEFR/lessons badges, **See All** → Profile. **Explore Courses** chips (All/Conversation/Grammar/Vocabulary) filter the mastery path; **Everyday Conversations** shortcut card → Speak. Daily tools (adaptive plan, SM-2 review, word of the day, confidence builder) preserved below under **Daily Studio**. |
| **Library / Stories & Reading** | `ToolkitScreen` + `ReadingStoriesStudio` | Module switcher chips (Stories, AI Coach, Review Deck, Dictionary, 12 Tenses, Pronounce, Idioms, Slangs — the boards' tab row). **Interactive Reading Studio** hero card with the book art + "Read along · Tap words". Graded story cards with CEFR badges, XP pills, serif titles, category chips. |
| **Live Mode** | `SpeakScreen` | Sub-tabs **Live Mode | Session Reports**. Tutor hero card: editorial portrait, `Gemini Live`/`On call` pills, `<Coach> Voice` serif headline, friendly-tutor tagline. Scenario chips (the boards' "Career: HR & Job Interview" picker) feed the real Gemini Live session. Orb studio, live captions, call dock and transcript are the deep-live Obsidian surface. |
| **Fluency Arcade (8 Games)** | `GamesScreen` | Trophy hero card: `Fluency Arcade` / *(8 Games)* italic serif + tagline. Category chips (real filtering), game rows with tinted icon tiles, badge + `+XP` pills and play affordance — the four board games (Tense Time Machine, Idiom & Slang Decoder, Confidence Speed-Speak, Register Sorter) plus four more, all real. |
| **Profile** | `ProfileScreen` | Avatar tile + name/email identity block, CEFR · Total XP · Voice stat trio, gold **Refresh placement test** CTA, **Appearance & Accessibility** with the real Reduced Motion switch (emerald toggle style), then wordbook, coach persona, voice catalog and privacy center (restyled). |
| **Live Tutor Session** | `LiveCallPresenter` + `LiveCallControls` | The active-call state of the Speak tab: live pill + timer, tutor orb/portrait, caption bubble ("Great! Let's practice…"), waveform and the Mute / Captions / End / More dock — red End per the boards. |
| **Conversation** | transcript feed in `SpeakScreen`, chat in `AiCoachStudio` | Turn cards with user/coach avatars & badges, coach tips, replay-to-Gemini-HD-audio, keyboard + mic input ("Tap to Speak" affordances) — all real Gemini Live plumbing. |

## Deliberate deviations (functional integrity > mockup literalism)

1. **No fake controls.** The boards' "Offline Lesson Pack", "Low-Data Audio Mode", "Animated
   Tutor" and duration chips have no backing feature in the app; shipping them as decorative
   toggles would violate the product-integrity rule. Only Reduced Motion (real, persisted)
   appears in Appearance & Accessibility.
2. **No fake theme toggle.** System/Light/Dark would need a second full palette behind
   theme-aware tokens; the boards themselves render dark-only, so the app ships the Night
   Studio identity as its single palette and the segment is omitted until it can be real.
3. **IA stays honest**: the app's 8 toolkit modules and chapter/lesson engine are richer than
   any single board; the boards' nav labels were adopted where they map 1:1 (Home, Library,
   Speak, Games, Profile) but no screen was deleted to imitate a mockup.
4. **XP/CEFR moved from the header into the Journey card and Profile** where the boards show
   them, keeping the top bar to `✳ SpeakX · Pro · avatar`.

## Verification

Host-side QA (no JVM in the authoring sandbox, so the test math was mirrored in
`tools`-style scripts and re-verified against the final values): all 61 Kotlin files parse
(tree-sitter Kotlin), theme imports resolve tree-wide, and every ratchet in `SourceAuditTest`,
`ContrastAuditTest`, `TokenRolesTest` and `DesignSystemTest` passes — including the four latent
compile bugs found and fixed along the way (missing `SurfaceRole`/`SpeakXShape`/`IvoryInk`
imports in committed sources and a duplicate `modifier` argument in `SpeakScreen`).
