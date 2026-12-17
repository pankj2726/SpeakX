# Master Plan v2.0 — implementation record

Maps the **SPEAKX Master UI/UX Design Plan v2.0** (delivered with the design board) onto the
shipped Compose implementation. Verification: host-side QA **ALL RATCHETS PASS**
(tree-sitter parse of every `.kt`, dual-scheme contrast matrix, token-role orderings, source
ratchets, theme wiring, fonts, nav, contentType, balance).

## Plan → implementation map

| Plan § | Requirement | Where it lands |
|---|---|---|
| 1–2 | Humanist editorial identity, refined neo-brutalism, hand-drawn illustration | Full palette/typography/art restyle (this change); structure language in `DESIGN-SYSTEM.md` |
| 3.1 | Restrained palette; **both themes designed deliberately** | `Color.kt`: `LightSpeakXColors` (parchment/ivory/ink) + `DarkSpeakXColors` (atmospheric plum-charcoal) over role tokens; board values (Parchment `#F8F4E9`, Ink `#1F1E1B`, Lavender `#C9B8FF`, Ochre `#E8B86E`, Sage `#BFD4B0`) + plan tokens (Ivory, Clay, Mist, Muted ink) |
| 3.1 | Theme settings | `UserProfile.themeMode` ("system"/"light"/"dark", persisted) + Profile segment **System · Light · Dark** (real) → `SpeakXTheme` |
| 3.2 | Instrument Serif + Inter; size floors | `Type.kt` (fonts via google/fonts OFL TTFs in `res/font/`); labelSmall raised to 12sp Inter — no tiny uppercase captions |
| 4 | Consistent hand-drawn illustration language | 6 regenerated drawables (hero, tutor "Charon", stories, arcade, review, welcome): thin ink lines, pastel fills, motion lines, one character across screens |
| 5 | Anti-microcopy policy | Hero kicker removed; greeting headline + one supporting line; XP pills unified to butter; decorative **Pro pill removed**; subtitles kept only where the board shows them |
| 6 | Iconography standards | Material icons kept as ONE consistent reference set (plan allows Lucide/Phosphor-style references); custom SVG family specified as follow-up (`06-VECTORS-AND-ICONOGRAPHY`); no mixed packs |
| 7 | Buttons/cards/components | Existing component library re-verified on central tokens; one dominant CTA per screen (Retake Placement Test = lavender) |
| 8 | One navigation system | 5-tab bar **Home · Learn · Speak · Games · Profile** (Learn = Toolkit module chips per board 02); Profile also via Home avatar; no duplicate bars |
| 9 | Screens 01–08 | All present and restyled: Home (greeting hero, daily goal, recommended), Reading Studio, Live Voice/AI Chat (Charon), Fluency Arcade, Profile & Settings, Live Tutor Session, Conversation |
| 10 | Motion system | `Motion.kt` durations + `EditorialReveal`/pressScale/tab transitions; all respect `prefersReducedMotion()` (real, persisted) |
| 11 | Architecture | Tokens/components/screens already under `ui/theme`, `ui/components`, `ui/screens` — adapted, no parallel architecture |
| 12 | Functionality preserved | Gemini, AI tutor, live voice, chat, TTS, stories, dictionary, review deck, arcade, CEFR, XP, profile, accessibility untouched (behavioral wiring unchanged; visual layer only) |
| 14 | Prohibitions | Decorative badges/captions trimmed (Pro pill, hero kicker); no nested cards; no gradients spam; no emoji; no fake controls |
| 15–17 | Acceptance & QA | Host-side ratchet suite all green; screenshot QA needs a device (Module 11 follow-up) |

## Deviations (each deliberate)

1. **Offline Lesson Pack & Low-Data Audio Mode** (board 05): omitted — no real backing feature.
   Standing rule: mockup controls without real backing are never faked (plan §12 agrees).
2. **Custom SpeakX icon family** (plan §6): not drawn yet; Material icons remain a single
   consistent set. Custom SVGs are the top follow-up.
3. **Pro pill** retired (plan §14: decorative badges prohibited; the v2 boards drop it).
4. **Per-tab immersive dark mode** retired: theme switching (System/Light/Dark) supersedes
   screen-level dark overrides; the dark scheme carries the atmospheric voice-studio mood.
5. **Navigation**: the board shows five tabs (Home/Learn/Speak/Games/Profile); plan §8's
   "Toolkit" content lives inside **Learn** as module chips (board 02). Profile remains a tab per
   the boards.
6. **Fonts**: Instrument Serif chosen from the plan's two options (A). Board "Aa" samples are
   representative art. Licensing: Instrument Serif + Inter, both OFL (google/fonts).
7. **Boards vs plan token values** differ slightly (e.g. Lavender `#C9B8FF` vs `#C8AFF4`);
   board values chosen where the mockups render them (fills), plan values where the mockups
   don't show them (text/soft tones).

## Verification record (2026-12-17)

- `tree-sitter` parse: all `.kt` under `app/src` — **0 errors**.
- Contrast matrix (mirrors `ContrastAuditTest`): text AA on page/panel/inset, inkOnFill on all
  accent fills, accent inks on surfaces + soft wells, paperInk on paper, control ≥3:1, error
  pairs — **both schemes PASS**.
- Token orderings (mirrors `TokenRolesTest`): surface ladder inset<page<panel both schemes; text
  ladders per scheme; fill>inkOnFill; control/hairline direction per scheme — **PASS**.
- Source ratchets: no raw `Color(0x…)` outside `ui/theme`; zero stale v1 token names; every
  `items()` in `ui/screens` declares `contentType`; all referenced fonts exist — **PASS**.
- Theme wiring: `SpeakXTheme(themeMode=profile.themeMode)` → `ThemePalette`; Profile segment
  persists `themeMode` via `updateProfileFields` — **PASS**.

## Follow-ups (in priority order)

1. Screenshot QA on device/emulator vs the seven board mockups (plan §13; needs Android runtime).
2. Custom vector icon family (plan §6) on a 24dp grid, replacing stock icons at nav + key actions.
3. Story-row thumbnail illustrations (board 02 shows per-story art).
4. Onboarding/placement flows restyle pass under the same system (screens exist; art updated).
