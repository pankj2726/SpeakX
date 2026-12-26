# Public APIs Research & SpeakX Integration Log (`v2.7.0`)

Sources evaluated live on 26 Dec 2026:
- `https://github.com/public-apis/public-apis` (`README.md`, 3,448 lines)
- `https://free-apis.github.io/#/browse` (curated no-auth directory)

Every integrated API meets SpeakX free-tier & security guardrails: **Auth: No**, **HTTPS: Yes**, strict host allowlist in `PublicApisClient.kt`, live **HTTP 200 OK** verified, and graceful offline fallback.

## Integrated (Live HTTP 200 Verified)
| API | Category | Endpoint | Live Status | Licence / Attribution | SpeakX Integration |
| --- | --- | --- | --- | --- | --- |
| **Spaceflight News API v4** | News / Science | `api.spaceflightnewsapi.net/v4/articles/` | HTTP 200 | Free public JSON | Zero-ad real-photo Science articles inside Home Feed (`BlogFeedRepository`) |
| **Inshorts News API** | News (India) | `inshortsapi.vercel.app/news?category=...` | HTTP 200 | Public RSS-derived summary | Crisp 60-word Indian-context English bites inside Home Feed |
| **PoetryDB** | Books / Reading | `poetrydb.org/random/4` | HTTP 200 | Public Domain | Classic poems inside Free Books & Page-by-Page Read-Aloud Reader |
| **Open Trivia DB** | Games / Comprehension | `opentdb.com/api.php?amount=6&category=9&type=multiple` | HTTP 200 | CC BY-SA 4.0 | Live endless English Comprehension **Trivia Sprint** inside Practice Hub |
| **Wiktionary REST v1** | Dictionaries | `en.wiktionary.org/api/rest_v1/page/definition/{word}` | HTTP 200 | CC BY-SA 4.0 | Fallback English dictionary definition when Free Dictionary misses a term |
| **Datamuse API** | Dictionaries / Phonetics | `api.datamuse.com/words?rel_syn=...&rel_rhy=...` | HTTP 200 | Free / no key | Already powers endless Dictionary; now adds live synonyms & rhyming words |
| **Free Dictionary API** | Dictionaries | `api.dictionaryapi.dev/api/v2/entries/en/{word}` | HTTP 200 | CC BY-SA (already wired) | Definitions, IPA, examples |
| **Gutendex / Open Library / Standard Ebooks / LibriVox** | Books | Already wired | HTTP 200 | Public Domain | Endless Free Books + Offline Page Reader |

## Evaluated & Skipped (Verified Why)
- **Open Dictionary / WordSoHard / Random Lexicon / PositiveQuotation / Quotable Sagius / Deeper Questions:** Returned HTTP **404** on probe.
- **Inspiration (`inspiration.goprogram.ai`):** DNS unresolved (dead domain).
- **ZenQuotes:** Timed out during live probe (unstable latency; skipped to avoid slow UX).
- **OpenAlex:** Shared IP free daily budget ($0.10/day across network) — skipped for predictable mobile reliability.
- **CrossRef:** Academic metadata only (no learner-friendly prose body).
- **LibreTranslate public instances:** Rate-limited / key-gated on main host; Google `gtx` + strict MyMemory fallback already outperforms it for EN/HI/Hinglish.
