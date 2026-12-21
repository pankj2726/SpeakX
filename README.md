# SpeakX

SpeakX is an AI-powered English & Hinglish speaking companion built with **Jetpack Compose**, **Firebase Auth & Firestore**, **Supabase Edge Functions & Postgres**, and **Gemini**.

## Key Features

- **Home Feed**: Ad-free English learning articles and Google Feed discovery posts with banners, endless scrolling, Like/Save personalization, and **long-press word lookup** (pronounce, translate, define, save to library).
- **Learn**: Chapter-by-chapter structured lessons unlocked progressively by passing each lesson's interactive Fill-in-the-Blank & MCQ check, dynamically tailored to your goals.
- **Live Voice Coaches**: Swipe between 4 distinct Gemini coaches with real Gemini voices, strict persona guardrails, English + Hinglish support, expressive animated avatars, and persistent cross-session conversation memory:
  - **Arpana** (`Kore`) — Casual English
  - **Lily** (`Aoede`) — English with Fun
  - **Paul** (`Charon`) — Formal English
  - **Aditya** (`Puck`) — Fast & Confident
- **Practice & Stories**: Daily challenges, grammar drills, pronunciation feedback, and refreshable reading stories with Read Aloud and interactive word saving.
- **In-App Updater**: Built-in GitHub Releases update checker with in-app APK download progress, cached APK detection, and direct Android installer launch.

## Architecture

- **`app/`**: Native Android Jetpack Compose client (`com.speakx.tutor`).
- **`backend/supabase/functions/speakx-voice/`**: Modular Supabase Edge Function powering Gemini Live turns & TTS with dedicated skill modules:
  - `skills/guardrailSkill.ts` — Persona boundaries & output sanitization
  - `skills/bilingualSkill.ts` — Hardcoded English + Hinglish code-switching & gentle recasting
  - `skills/pronunciationSkill.ts` — Phonetic clarity nudges
  - `skills/roleplaySkill.ts` — Coach-specific activities (debates, riddles, STAR interviews, coffee chat)
  - `skills/memorySkill.ts` — Persistent Supabase Postgres conversation memory (`coach_memories`, `coach_turns`)
- **`backend/functions/`**: Firebase Cloud Functions & shared learning catalog (`content/catalog-v1.json`).

## Local Build & Test

Use JDK 21 and Android SDK 36 (set `ANDROID_HOME` or `local.properties`). Keep `app/google-services.json`, `secrets.env`, and signing keystores out of Git.

```sh
./gradlew :app:testDebugUnitTest :app:assembleQaRelease
```

The signed QA APK is generated at `app/build/outputs/apk/qaRelease/app-qaRelease.apk`.
