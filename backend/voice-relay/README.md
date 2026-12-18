# Streaming Voice Relay (`backend/voice-relay/`)

Planned Cloud Run WebSocket relay service (Section 11.3):
- Verifies Firebase ID token + App Check on handshake.
- Enforces per-user daily voice-minute limits and 60s silence timeout.
- Streams audio -> STT (`en-IN` / code-mixed `hi-IN`) -> LLM stream -> chunked TTS -> audio playback with barge-in.
- Saves session records internally via `saveSession`; never logs raw audio or transcripts.
