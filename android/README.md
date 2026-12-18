# Android Module Map (`android/`)

Per `DEC-001`, the active Gradle `:app` module remains at repository root `/app/` for AI Studio & CI build compatibility.

Target multi-module extraction roadmap (Section 11.2):
- `:core:ui` — Platform Board theme, typography (`Noto Sans` / `Noto Sans Devanagari`), and state-defined shared components
- `:core:data` — Repositories, Room offline cache, DataStore preferences
- `:core:network` — Firebase Auth/Firestore/Functions & Cloud Run WebSocket relay client
- `:core:audio` — Capture, Media3 playback, VAD, barge-in
- `:core:common` — Shared models, taxonomy logger, error types
- `:feature:*` — Independent feature modules (`onboarding`, `placement`, `home`, `lessons`, `conversation`, `games`, `history`, `settings`, `billing`)
