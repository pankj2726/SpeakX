# SpeakX Open-Licence Content Pipeline (`content/scripts/`)

This directory documents the repeatable, open-licence workflow for expanding `content/v1/` without copying copyrighted dictionaries (Oxford, Cambridge, Collins, Merriam-Webster, Longman are strictly forbidden).

## Approved Open Sources
1. **Wiktionary (`CC BY-SA 4.0`)**: candidate lemmas, IPA, parts of speech, Hindi glosses. Attribution required in `NOTICE.md` and in-app `Profile → About SpeakX`.
2. **Tatoeba (`CC BY 2.0 FR`)**: example sentences & Hindi translations. Verify and store licence per record.
3. **Open English WordNet (`CC BY 4.0`)**: word senses, synonyms, antonyms.
4. **SpeakX Original (`CC BY-SA 4.0`)**: original learner-friendly definitions, Hinglish explanations, Indian-English pronunciation coaching, and question templates.

## Batch Workflow (Master Plan Section 3.4)
1. **Research / Collect**: save raw candidates with `source` & `licence`.
2. **Normalize & Dedupe**: lowercase keys, trim whitespace, verify unique IDs.
3. **Level**: assign CEFR `A1`/`A2`/`B1`/`B2`/`C1`.
4. **Enrich**: add Hindi meaning, Hinglish explanation, original example + Hindi translation, and `reviewStatus: "draft"` + `batchId`.
5. **Generate Questions**: emit balanced drills across all 9 types (`multiple_choice`, `fill_in_the_blank`, `match_pairs`, `reorder_words`, `hindi_to_english`, `english_to_hindi`, `listening_tts`, `idiom_in_context`, `error_correction`).
6. **Validate**: run `node content/validate-content.mjs` (runs automatically in CI).
7. **Review**: approve in batches (`reviewStatus: "approved"`, `reviewerNote` or `batchId`).
8. **Publish**: bump `content/v1/manifest.json` `packVersion` and merge to `main`.
