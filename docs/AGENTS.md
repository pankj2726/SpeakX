# SpeakX — Engineering Agent Rules (`docs/AGENTS.md`)

*Derived from Sections 0 and 17 of the Master Build Prompt (v1.0).*

## 1. Source of Truth & Precedence
1. Follow `public/assets/aistudio/SpeakX_Master_Build_Prompt_da772967.md` for product scope, privacy, architecture, and design direction.
2. If a later instruction from the owner conflicts with the Master Build Prompt, the owner's later instruction wins — record the override in `docs/DECISIONS.md`.
3. Where the specification is silent, pick the simplest option serving Section 1 and record the choice in `docs/DECISIONS.md`.

## 2. Mandatory Pre-Work Order
1. Maintain `docs/PROJECT_PLAN.md` and `docs/AGENTS.md`.
2. Respect the repository layout (`android/`, `backend/`, `content/`, `docs/` alongside root `:app` per `DEC-001`).
3. Do not create final brand assets, logos, Play listings, domains, or switch brand colors until the owner resolves the **Section 16 naming & Phase 0 token checkpoints**.

## 3. Stop-and-Ask Triggers
Stop implementation and ask the owner before proceeding whenever:
- A decision adds more than **INR 5,000/month** in recurring cost.
- A new paid vendor or model provider is introduced.
- Data collection or sharing expands beyond **Section 10.4** (or reaches under-18 learners in a new way).
- The **brand name, logo, domain, or Play Store listing** is touched.
- A test fails in a way that cannot be resolved cleanly within the current phase.

## 4. Reporting Format After Every Task (Section 17.2)
Every task summary must cover:
1. **What changed:** files and features modified or added.
2. **Tests run:** exact commands executed and their real results.
3. **Decisions recorded:** references to `docs/DECISIONS.md`.
4. **Privacy impact:** `None`, or a list of new personal/telemetry fields touched and justification.
5. **Cost impact:** `None`, or estimated monthly cost change.
6. **Open questions for the owner.**

## 5. Never
- Never claim tests passed without actually running them.
- Never invent statistics, prices, user counts, Play ratings, or unverified competitor claims.
- Never commit API keys, `.jks` keystores, `google-services.json` secrets, or service-account JSON files.
- Never log raw learner audio, transcripts, or typed free text.
- Never add analytics events outside Section 10.4 (`event taxonomy`).
- Never add a third-party dependency without a pinned version and license entry in `docs/research/assets.md`.
- Never copy third-party screens, brand assets, voice samples, or Anthropic/Claude proprietary assets/palettes.
- Never use design anti-patterns banned in Section 13.3 (warm cream + terracotta, near-black + single neon, uniform shadowed card grids, gradient washes, tracked-out ALL-CAPS eyebrows, middle-dot metadata joins, `WORD - fragment` labels, arbitrary `01/02/03` numbering, colored/italicized headline words, trailing arrows on every button, emoji icons, purple-to-blue gradients).

## 6. Always
- Make small, reviewable changes that include tests and update the corresponding doc.
- Keep Firestore/Storage rules and their emulator tests synchronized with data-model changes.
- Keep all learner-facing UI strings in Android string resources (English + Hindi), never hardcoded in composables.
- Keep `:feature:*` modules independent of one another (only depend on `:core:*`).
- Verify WCAG contrast (4.5:1 body, 3:1 large text/controls), >=48dp touch targets, 200% font scaling (including Devanagari), TalkBack semantics, and reduced-motion behavior on every screen.
