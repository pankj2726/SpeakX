# SpeakX Appwrite Voice Tutor Function

Serverless **Node.js 20+** Appwrite Function that eliminates WebSocket proxy boundaries by minting short-lived **Gemini Live API ephemeral tokens** (`auth_tokens`) for all **8 official Gemini voices** (`Kore`, `Aoede`, `Charon`, `Puck`, `Zephyr`, `Leda`, `Fenrir`, `Orus`).

Android connects **directly** to Google's `BidiGenerateContentConstrained` WebSocket using the ephemeral token — keeping Firebase Auth + locked signing certificates (`SHA-1: 1eaa77...`) 100% intact.

## Project Details (Free Tier — Verified)
- **Organization / Project:** `Personal Projects / SpeakX` (`Free` plan)
- **Project ID:** `6b30a41800071c1ee989`
- **Region / Public API Endpoint:** `sfo` / `https://sfo.cloud.appwrite.io/v1`
- **Android Platform:** Registered via Appwrite Console (`Apps` → `Android`, package `com.speakx.tutor`)

## Setup (Appwrite Cloud Free Tier)
1. Create a Node.js Function (`speakx-voice-tutor`) in your SpeakX project (within the Free tier's 2 functions/project cap).
2. Add environment variables inside Appwrite Console (**never** commit secrets):
   - `GEMINI_API_KEY`: your Google AI Studio key
   - `FIREBASE_PROJECT_ID`: `gen-lang-client-0427104600`
   - `GEMINI_LIVE_MODEL` *(optional)*: defaults to `models/gemini-live-1`
3. Deploy `src/main.js` + `package.json`.
4. Note: Appwrite Free projects pause after 7 days of zero activity; keep Supabase `speakx-voice` configured as the primary fallback or wake from Appwrite Console.
