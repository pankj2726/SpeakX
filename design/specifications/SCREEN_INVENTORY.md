# SpeakX Complete Screen Inventory (Zero-Skip Policy)

Covers all 29 production `Page` routes plus `Welcome`, dialogs, and bottom sheets mapped against `SpeakX-Prototype-04 (1).html`.

| # | Android Route / Surface | File | Proto-04 Ref | Strategy |
| --- | --- | --- | --- | --- |
| 01 | `Welcome` (pre-auth) | `Onboarding.kt` | 01 Welcome | Proto-04 tokens + Lora/DM Sans + sky wash + real Google Sign-In & offline guest |
| 02 | `Page.LANGUAGE` | `Onboarding.kt` | 02 Language | Proto-04 tokens + sky wash + native vector scene + radio cards |
| 03 | `Page.GENDER` | `Onboarding.kt` | 03 About You | Proto-04 tokens + sky wash + name/age/gender fields |
| 04 | `Page.GOALS` | `Onboarding.kt` | 04 Learning Goals | Proto-04 tokens + sky wash + multi-select checkboxes + illustrations |
| 05 | `Page.TUTOR_SELECT` | `Onboarding.kt` / `SelectionScreens.kt` | 05 Tutor Voice / 09 Choose Tutor | Locked 4-voice roster (`Koda`, `Polaris`, `Eris`, `Equinox`) + Wardrobe sheet |
| 06 | `Page.READY` | `Onboarding.kt` | 06 Your Plan | Proto-04 tokens + sky wash + confetti/plan summary |
| 07 | `Page.HOME` | `HomeFeed.kt` | 11 Home | PR #68 fixes preserved + Proto-04 Lora/DM Sans/colors/cards |
| 08 | `Page.LEARN` | `Learn.kt` / `ChapterLearn.kt` | 12 Learn | Proto-04 tokens + 2-col chapter grid + editorial cards |
| 09 | `Page.PRACTICE` | `Practice.kt` / `PracticeWarmupCard.kt` | 13 Practice | PR #68 persisted Word of the Day + Quote + games hub |
| 10 | `Page.LIVE` | `Speaking.kt` | 07 Live Tutor | Proto-04 `#app` stage, breathing halo, circular controls, status dot, Session Recap |
| 11 | `Page.AI_CHAT` | `LineArtTutorChatScreen.kt` | 08 Chat | Proto-04 bubbles, typing dots, 60dp composer pill, Session Recap |
| 12 | `Page.PROFILE` | `Profile.kt` | 14 Profile | Proto-04 tokens + Drive sync + settings + dark mode switch |
| 13 | `Page.EDIT_PROFILE` | `EditProfile.kt` | 15 Edit Profile | Proto-04 tokens + form fields + avatar launch |
| 14 | `Page.AVATAR_SELECT` | `SelectionScreens.kt` | 16 Choose Avatar | Proto-04 tokens + 4-col avatar grid + 8 swatches |
| 15 | `Page.WORD` | `PracticeSubScreens.kt` | 17 Pronunciation | Proto-04 tokens + recorder & feedback |
| 16 | `Page.GRAMMAR_GUIDE` | `ExploreLibraries.kt` | 18–20 Grammar / Tense Machine / Fixes | Proto-04 tokens + interactive drills |
| 17 | `Page.VOCABULARY` | `ExploreLibraries.kt` | 21–23 Dictionary / Idioms / Slang | Proto-04 tokens + lookup & saved toggle |
| 18 | `Page.STORIES_FEED` | `StoriesAndLibrary.kt` | 24 Books | Proto-04 tokens + online library & book covers |
| 19 | `Page.STORY` | `Speaking.kt` | 26 Listening | Proto-04 tokens + audio bar & word tap lookup |
| 20 | `Page.READING_MODE` | `ReadingModeScreen.kt` | 25 Reader | Paper/Sepia/Night + PR #68 original media + 4-color highlights |
| 21 | `Page.TRANSLATE_STUDIO` | `AiToolsStudioScreen.kt` | 27 Translate | Proto-04 tokens + ML Kit / live interpreter |
| 22 | `Page.LISTENING_STUDIO` | `ExploreLibraries.kt` | 26 Listening | Proto-04 tokens + comprehension exercises |
| 23 | `Page.LIBRARY` | `StoriesAndLibrary.kt` | 31 Saved Library | Proto-04 tokens + saved words & stories |
| 24 | `Page.SAVED_COLLECTION` | `JournalProfileExtras.kt` | 31 Saved Library | Proto-04 tokens + saved bookmarks & phrases |
| 25 | `Page.INTERVIEW` | `Speaking.kt` | 34 Speaking Practice | Proto-04 tokens + roleplay rubric |
| 26 | `Page.PROGRESS` | `JournalProfileExtras.kt` | 14 Profile / Stats | Proto-04 tokens + progress stats |
| 27 | `Page.TUTOR_COACH` | `LineArtTutorChatScreen.kt` | 08 Chat | Proto-04 tokens + live tutor coach view |
| 28 | `Page.LEARNING_PREFS` | `JournalProfileExtras.kt` | 33 Learning Preferences | Proto-04 tokens + CEFR, anchor, speed |
| 29 | `Page.ABOUT_SPEAKX` | `JournalProfileExtras.kt` | App Info | Updated font credits (Lora, DM Sans, Noto Sans Devanagari) |
| 30 | `Page.AI_TOOLS` | `AiToolsStudioScreen.kt` | Extended App Feature | Proto-04 tokens across doc analysis, writing scorer, live translate |
| — | Overlays & Dialogs | `SxOverlays.kt`, `TutorWardrobeSheet.kt`, `TutorStudioShared.kt`, `AppUpdateDialog.kt` | Sheets & Toasts | `27.dp` sheets, `SessionRecapSheet`, `SxPillToast`, circular close button |

**Note:** Prototype destination 32 (`Screen Archive`) is a browser-only presentation index and is intentionally excluded from production navigation.
