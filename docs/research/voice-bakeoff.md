# Voice & TTS Provider Bake-Off Protocol (`docs/research/voice-bakeoff.md`)

> **Status:** Template ready for **Phase 3** (requires Owner Checkpoint 2 sign-off after evaluation).

## 1. Candidate Providers (Section 4.2)
1. **Google Cloud Text-to-Speech** (`en-IN` WaveNet / Neural2 / Chirp voices)
2. **Azure Neural Text-to-Speech** (`en-IN` voices + Azure Pronunciation Assessment alignment)
3. **ElevenLabs** (premium expressiveness option; check cost/latency guardrail)
4. **Sarvam AI** (Indian languages & Hinglish code-mixed speech specialization)

## 2. Fixed 20-Sentence Evaluation Suite
Construct and version the 20 test sentences in `content/testdata/voice-bakeoff-20.json` covering:
- Formal email readback (business register)
- Casual conversation with contractions
- Hinglish code-mixed explanation
- Interview answer (structured 3-sentence reply)
- Indian numbers, currency (`₹`, lakhs/crores), and dates (`DD/MM/YYYY`)
- Questions with rising intonation
- Indian person and city names (e.g., Panipat, Bengaluru, Thiruvananthapuram, Priya, Rajeshwari)
- Long 45-second paragraph for fatigue & pacing evaluation

## 3. Scoring Matrix

| Metric | Target / Evaluation Method | Google TTS | Azure Neural | ElevenLabs | Sarvam AI |
| --- | --- | --- | --- | --- | --- |
| Blind naturalness (MOS, n >= 10 consenting raters) | 1–5 scale | TBD | TBD | TBD | TBD |
| `en-IN` authenticity & Hinglish code-mixing | Pass / Partial / Fail | TBD | TBD | TBD | TBD |
| Numbers, dates & Indian proper nouns accuracy | % correct out of suite | TBD | TBD | TBD | TBD |
| Time-to-first-audio (TTFA, p50 / p95 ms) | Supports <1.2s Wi-Fi / <2.0s 4G turn budget | TBD | TBD | TBD | TBD |
| Streaming & rate/SSML controls | Slow playback toggle support | TBD | TBD | TBD | TBD |
| Cost per 1,000 chars (INR) | Fits < INR 5,000/mo threshold or owner sign-off | TBD | TBD | TBD | TBD |
| Commercial mobile license & data residency | Counsel check | TBD | TBD | TBD | TBD |
