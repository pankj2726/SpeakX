---
name: "agent-conversation-ui"
description: >-
  Conversational voice and text UI design rules for AI agents and language coaches in Jetpack Compose.
  Covers live call waveforms, synchronized thinking/listening/speaking/reconnecting states, caption panels,
  starter prompt chips, asymmetrical message bubbles, and inline bilingual correction pills.
---

# Agent Conversation UI (SpeakX)

## 1. Live Voice & Animated Tutor States
1. **Unmistakable State Hierarchy**: Represent every live session phase distinctly via color + icon + text + motion (never color alone):
   - `IDLE / READY`: Clear model & voice badge (`Gemini 3.1 Flash Live · <VoiceID>`), scenario pill, and single high-contrast primary call CTA.
   - `CONNECTING`: Calm progress pill with cancel/timeout recovery path.
   - `LISTENING`: Mint accent + live microphone state + restrained audio pulse reactive to real input activity.
   - `THINKING`: Steady, low-distraction progress row (`<VoiceID> on Gemini is thinking…`) without fake countdown timers.
   - `AI SPEAKING`: Yellow/Purple accent + synchronized waveform/geometric tutor orb + safe barge-in interruption on user voice.
   - `MUTED / PAUSED`: High-visibility muted warning badge so the learner never wonders why audio isn't captured.
   - `ERROR / RECONNECTING`: Actionable recovery banner preserving existing transcript context.

2. **Dual-Mode Shared Engine**: Both `Voice Call` and `Animated Tutor` consume the identical `VoiceController` and `VoiceSessionUiState` without tearing down the active WebSocket/Live session when toggling views.

3. **AI Transparency**: Always disclose real underlying AI models (`Gemini 3.1 Flash Live`, `Gemini 3.1 Flash TTS`, `Gemini 4 Hydrogen`, `Gemini 3.5 Flash-Lite`, `Gemini 3.8 Flash`, `Gemini 4 Argon`) and official voice identifiers (`Kore`, `Puck`, `Aoede`, `Charon`, `Zephyr`, `Orus`, `Leda`, `Fenrir`)—never invent fictional human personas or human-impersonation labels.

## 2. Guided AI Chat & Hybrid Bubbles
- **Starter Prompt Chips**: Never drop learners onto an intimidating blank composer; pin quick-start speaking/grammar/register prompt chips at the top of `AI Chat`.
- **Asymmetrical Brutalist Bubbles**: Visually separate learner utterances (signature accent fill `#D5C3FA` on light / `#181818` border) from AI responses (neutral high-contrast surface fill) with clear speaker + real model badges (`You`, `<VoiceID> · Gemini 4 Hydrogen`).
- **Hybrid Learning Actions on AI Turns**:
  - One-tap `Hear Audio` pill triggering `gemini-3.1-flash-tts-preview` in the user's selected voice.
  - Inline constructive `Coach Tip` / `Upgrade Phrasing` chip rendered below AI feedback when actionable, using warm/mint accents rather than punitive red alerts.
- **Lazy List Hygiene**: Use `LazyColumn` with stable turn `key` and explicit `contentType` on every `items(...)` block so streaming chunks do not recreate unrelated bubbles.
