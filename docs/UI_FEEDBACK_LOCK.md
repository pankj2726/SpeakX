# SpeakX — Locked UI & Design Feedback (`docs/UI_FEEDBACK_LOCK.md`)

*Locked on 2026-12-25 from Pankaj's direct annotations on baseline screenshots (`docs/screenshots/baseline/`). Do NOT drop, alter, or soften any requirement below without explicit approval from Pankaj.*

---

## `01_WELCOME.png` (`Onboarding.kt` → `Welcome()`, `MainActivity.kt`)
1. **Logo centering:** Center the logo mark and wordmark (`img_logo_mark` + `"SpeakX"`). Remove the visible white square background behind `img_logo_mark` so it blends cleanly.
2. **Headline centering:** Center `"Learn. Speak. Confidently."` directly below the logo title.
3. **Google Sign-In placement:** Place the **"Continue with Google"** button directly on the Welcome screen (replacing the extra `"Get Started"` → modal step; keep guest option available without cluttering).
4. **Welcome illustration:** Replace `img_welcome` with the artwork/style from **`https://pin.it/6lNMvqSzr`** rendered on a **pure white (`#FFFFFF`) background**.
5. **More pronounced italics:** Make `"Speak."` noticeably more italic/slanted (check font italic metrics or synthetic skew only if Newsreader italic feels too subtle — prefer real cursive/strong italic glyph).

## `02_LANGUAGE.png` (`Onboarding.kt` → `Language()`)
6. **Seamless theme blend:** Blend `img_language_camp` seamlessly into the screen background (`#FFFFFF`) with no visible off-white box/tint edge.

## `03_GENDER.png` (`Onboarding.kt` → `AboutYouSetup()`)
7. **Add editorial illustration:** Add a tasteful, theme-blended illustration/artifact on the Basic Information screen (currently blank space above/around the form).

## `04_GOALS.png` (`Onboarding.kt` → `Goals()`)
8. **Goals illustration:** Replace `img_language_camp` with the artwork/style from **`https://pin.it/6lNMvqSzr`** rendered on a **pure white (`#FFFFFF`) background**.

## `06_HOME.png` (`HomeFeed.kt` → `HomeBlogFeed()`, `BlogFeedRepository.kt`)
9. **Real article artwork & logos:** Replace blank gray thumbnail boxes (and generic letter circles) with the **actual website artwork/Open Graph image or site logo/favicon** for every article card.
10. **Real search engine + pull-to-refresh + backend:**
    - Search bar (`Search articles & topics...` + `Search` button) must act as a **real blog/article search engine** querying live backend/API sources (not just filtering the already-loaded local list).
    - **Swipe down and release (Pull-to-Refresh)** must refresh the feed.
    - Full backend integration (replacing ad-hoc partial RSS/client-only fallback behavior).
    - *(Supersedes `DEC-020`: Pankaj explicitly wants the real articles/blog search engine on `Home`.)*

## `07_LEARN.png` (`ChapterLearn.kt` → `ChapterCourses()`)
11. **Redesigned lesson cards & illustrations:** Redesign the Chapter/Lesson cards using proper editorial artifacts/illustrations from **`https://pin.it/1XogzCu5R`**. Also resolve baseline layout defects (truncated `"…TEST TO U…"` subtitle, repeated cap icon on `L2`/`L3`, and orphan half-width card on 3-lesson chapters).

## `08_LIVE.png` (`Speaking.kt` → `Live()`, `AnimatedCoachAvatar.kt`, `VoiceController.kt`)
12. **Remove top badge (`"• TUTOR · INDIAN ENGLISH"`):** Marked `"waste"` — remove completely.
13. **Remove voice name label (`"KORE"`):** Marked `"waste"` — remove completely.
14. **Remove bottom collapsible bar (`"01 CONVERSATION TOPICS & PRACTICE TOOLS / Explore ↓"`):** Marked `"waste"` — remove completely.
15. **Disappearing live captions:** Show live captions that **appear as the tutor or learner speaks and smoothly disappear/fade out** after speech pauses.
16. **Siri / ChatGPT-style fluid motion orb:** Replace the static blue concentric rings around the tutor portrait with a **Siri / ChatGPT-like animated liquid/wave motion element** while speaking in live mode.
17. **Mute button contract:** The **Mute button must NEVER stop, pause, or end the conversation.** Its sole job is muting/unmuting the user's microphone.

## `16_PROFILE.png` (`Profile.kt` → `Profile()`)
18. **Remove inline `"CHOOSE AVATAR"` 16-circle grid:** Marked `"dumbest thing is this"` — remove from the Profile card. Avatar & profile editing must be accessed through an **Edit Profile gear or pencil icon placed directly on the profile avatar circle**.
19. **Header title = Learner Name in Italic:** Replace `"Profile"` header text with the **learner's name rendered in Italic**.
20. **Remove `"Edit"` outline button top-right:** Marked `"makes no sense"` — remove it (edit affordance moves to the avatar circle icon).
21. **Reorganize stats row + `"LEARNING"` list:** Marked `"makes no sense, not organized"` — redesign and cleanly group stats (`Streak`, `Score`, `This week`) and the `Learning` / `Account & support` rows.

## Missing Dedicated Screens (Required)
22. **Dedicated Tutor Selection screen:** Add a dedicated screen to browse, preview, and select the AI tutor/voice (currently hidden inside a Profile dialog).
23. **Dedicated Avatar Selection screen:** Add a dedicated screen to browse and pick the learner's avatar (opened from the Profile avatar gear/pencil edit icon and/or onboarding).

---

## Subscreen Review Directives (Locked 2026-12-25 from `subscreens_gallery.md`)
24. **Pronunciation practice (`sub_01_WORD.png`):** Must display **word-matching art or illustration**. Build or integrate a broad open-licence illustration/icon library mapped to practice words (with clean fallback art).
25. **Stories & Books feed (`sub_02_STORIES_FEED.png`):** Remove stub/placeholder entries and **properly integrate real-world free readable books & stories** (only show items with verified readable public-domain text, e.g. Project Gutenberg / Gutendex / Standard Ebooks) — OR remove the section if real text cannot be reliably fetched. *(Default: real-world verified readable books only, zero placeholders.)*
26. **Chapters & Lessons backend (`sub_22_LEARN_BOTTOM_LIBRARIES.png`):** Expand chapters/lessons significantly AND serve them from a **GitHub-hosted versioned JSON datastore** (`content/v1/` with manifest, schema validation, and offline cache) so content grows independently of app releases.
27. **Grammar Made Simple (`sub_08_GRAMMAR_LIST.png`):** Needs **substantial real study material, proper structured lessons, and interactive practices** (far beyond the 6 short 3-slide summaries), served via the GitHub-hosted content datastore.
28. **Vocabulary Builder (`sub_11_VOCABULARY.png`):** **Convert into a full Dictionary** — live + offline-cached search (English/Hindi/Hinglish), IPA, part of speech, English & Hindi meanings, Hinglish usage, synonyms/antonyms, examples, audio playback, and save to Notebook.
29. **Profile bottom options (`sub_25_PROFILE_BOTTOM.png`):** **Remove** `"Progress Journal"`, `"Accessibility"`, and `"Subscription"` rows completely (redundant/unwanted). Keep Profile focused and cleanly organized (`Saved Library`, `Learning Preferences`, `Voice & Tutor`, `Privacy & Security`, `Check for Updates`, `About SpeakX`, `Sign Out`).

---

## Visual Reference Links (Pinterest — Verified 2026-12-25)
- **Welcome & Goals (`01_WELCOME`, `04_GOALS`):** `https://pin.it/6lNMvqSzr` (`https://www.pinterest.com/pin/743516219752706945/`) — Cozy minimalist hand-drawn study desk (open laptop, floating shelf with leaning books, string-pinned notes, vase with daisies, notebook/stylus, desk lamp, mug, highlighters) in clean thin black ink outlines with soft flat pastel fills, rendered on a **pure `#FFFFFF` background**. *(Generate original SpeakX illustration inspired by this style; do not copy verbatim.)*
- **Language Selection (`02_LANGUAGE`, Locked `#30`):** `https://pin.it/7xS55khBS` (`https://www.pinterest.com/pin/595178907053153102/`) — Tactile flat-vector 3D keyboard keycaps spelling `"HELLO"` + ISO Enter (`↵`) in terracotta coral, dusty slate-blue, sage green, and mustard yellow with crisp black outlines & shaded beveled skirts, adapted to a **pure `#FFFFFF` background**.
- **Basic Information (`03_GENDER`, Locked `#31`):** `https://pin.it/5B0G2GaRS` (`https://www.pinterest.com/pin/4593953201430179392/`) — Clean flat-vector isometric open hardcover book/journal tilted diagonally with sage-green cover, pale cool-gray fanned pages, slate-blue swallowtail ribbon bookmark, bold black outlines, and crisp solid black isometric shadow, adapted to a **pure `#FFFFFF` background**.
- **Learn / Chapters (`07_LEARN`):** `https://pin.it/1XogzCu5R` (`https://www.pinterest.com/pankjthakur0306/neobrutalism/`, 103-pin board) — **Neo-Brutalist** card layouts: chunky black ink outlines, crisp rounded card borders, solid offset blocks/shadows, playful flat spot illustrations, and saturated color blocking (mustard yellow, lavender, sage/lime, sky blue, coral). *(Partial board inspected due to Pinterest login wall; 14 initial thumbnails verified.)*
