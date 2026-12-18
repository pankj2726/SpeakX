# SpeakX — Master Build Prompt for the Coding Agent

*Version 1.0 · December 2026 · Owner: Pankaj · Platform: Android (Kotlin) with a Firebase and Google Cloud backend*

## 0. How to use this document

You are the engineering agent for SpeakX, an Android app that teaches spoken and written English to learners in India. Read this entire document before writing any code. If a later instruction from the owner conflicts with this document, the later instruction wins, and you record the change in docs/DECISIONS.md. Where this document is silent, choose the simplest option that serves the goals in Section 1, and record that choice in docs/DECISIONS.md as well.

Do these steps in order before any feature work:

1. Create docs/PROJECT\_PLAN.md and docs/AGENTS.md from Sections 1, 12, 15, and 17.
2. Create the repository layout in Section 12.
3. Complete the naming check in Section 16 and report the result to the owner before you create any logo, brand color, or store listing.
4. Start Phase 0 in Section 15.

Working rules that apply to every task:

- Make small, reviewable changes. Each change does one thing, includes tests, and updates the relevant doc.
- Never place API keys, service-account files, or other secrets in the Android app or in the repository. All paid AI, speech, and voice calls go through the backend.
- Never invent statistics, prices, user counts, ratings, or competitor claims. In code, copy, and UI, label anything unverified as a placeholder.
- Never copy a competitor's or any third party's brand assets, screenshots, voice samples, copy, or layouts. Build from the principles in Section 13.
- Do not use any logo, wordmark, illustration, color system, or proprietary asset belonging to Anthropic, Claude, or any other company. Build an original design system.
- Treat all voice audio and learner text as personal data. Follow the consent and retention rules in Section 10.
- Stop and ask the owner before any decision that adds more than 5,000 rupees per month in recurring cost, shares data beyond Section 10, adds a new paid vendor, or touches the brand name.

## 1. Product definition

### 1.1 Mission

SpeakX helps Indian learners speak and write English with confidence in the situations they actually face: job interviews, office emails and meetings, customer calls, college presentations, conversations at home and in the neighborhood, and everyday errands. SpeakX is a patient, always-available English coach. It listens, corrects gently, explains in the learner’s language when needed, and builds a daily habit.

### 1.2 Target learners

| Persona | Typical goal | Constraints | Success looks like |
| --- | --- | --- | --- |
| Campus student, 18–22, Tier 1–3 city | Interviews, presentations, speaking confidence | Limited money, Hindi or a regional language first | Completes a 10-minute session most days |
| Early-career job seeker, 20–28 | Interviews, HR calls, professional emails | Price-sensitive, intermittent mobile data | Answers a mock interview question without freezing |
| Working professional, 25–40 | Office email, meetings, client calls | Time-poor, wants short sessions | Writes a clear formal email on the first try |
| Homemaker or small-business owner, 25–50 | Everyday conversation, customers, school meetings | Wants patience and warmth, prefers Hinglish explanations | Holds a longer conversation without switching to Hindi |
| Teen learner, 13–17 | School English and speaking | Needs parental consent and age-appropriate content | Improves speaking in school tasks |

### 1.3 Jobs to be done

- Help me stop freezing when I have to speak.
- Show me how to say or write this in a formal situation.
- Explain in simple words why this sentence sounds wrong.
- Let me practice for tomorrow’s interview in 20 minutes.
- Remember what I struggle with and focus there.
- Give me a reason to practice every day without guilt.

### 1.4 Positioning and five differentiators

SpeakX competes on five axes. Every feature decision must strengthen at least one of them.

1. **Daily speaking volume at low cost.** A real, long conversation partner, not only drills.
2. **Intelligibility-first feedback.** Scores measure whether a listener would understand the learner, not how close the accent is to a target accent.
3. **Bilingual scaffolding.** Explanations in English, Hinglish, or Hindi, switchable on any screen.
4. **Register mastery.** Explicit teaching of casual, family, formal, business, and interview English, with the reason behind each choice.
5. **India-first economics.** A generous free tier, rupee pricing, purchases through Google Play, low data use, and smooth performance on phones with 3 to 4 GB of RAM.

Supporting commitments: honest progress reports with no inflated scores, a visible learner profile that adapts over time, and clear disclosure that the tutor is AI.

### 1.5 Out of scope for version 1

- Live human tutors (a possible later add-on)
- Full IELTS or TOEIC exam simulation (version 2, reusing the conversation engine)
- Public leaderboards or social feeds involving minors
- Target languages other than English

## 2. Competitive intelligence brief

### 2.1 Research status and evidence rules

This section is a desk review of public sources conducted in December 2026. Most ‘best English apps in India’ articles are written by vendors or affiliates, so treat every competitor claim here as unverified: features, prices, ratings, user counts, and accent options. Before Phase 3, verify each product’s current features, pricing, and Play Store rating from its own store page and pricing page. Record the evidence and the date in docs/research/competitors.md. Do not put any competitor claim in the product UI or marketing copy until it is verified and approved by the owner.

### 2.2 Landscape

| Product | Category | Known for (as publicly described) | What SpeakX learns from it |
| --- | --- | --- | --- |
| SpeakX (existing Indian app) | AI-first English course and conversation | Presented publicly as India’s largest AI-first English app, with a large paid subscriber base | Direct competitor with the same name. Resolve the naming issue in Section 16 first. Study its onboarding and pricing; do not copy them. |
| Speak (Speakeasy Labs) | AI conversation and roleplay | Voice-first AI roleplay and streaks | Benchmark for conversation quality and session design |
| ELSA Speak | AI pronunciation | Pronunciation drills and sound-level scoring | Benchmark for phoneme feedback. SpeakX offers intelligibility scoring instead. |
| Duolingo | Gamified learning | Habit loops, streaks, very large user base | Benchmark for daily habit mechanics, without dark patterns |
| Supernova AI Spoken English | India-focused AI course | Adaptive learning path and scenario-based practice | Direct competitor for Indian learners. Study its scenario design. |
| TalkDrill | India-focused AI speaking practice | AI conversation with peer and tutor options, rupee pricing | Direct competitor. Compare free tier and price points. |
| SpeakShark | AI speaking practice | Daily AI conversation, four accent options, phoneme-level feedback, free tier (vendor claims) | Benchmark for accent choice and free-tier design |
| EngVarta | Live human practice | Daily one-to-one calls with coaches, low introductory price (vendor claims) | Shows demand for human practice. Possible future add-on. |
| Cambly, Preply, italki | Human tutors and native speakers | Premium sessions with teachers | Price anchors. Not direct competitors in version 1. |
| Loora | AI business English | Workplace-focused practice | Benchmark for workplace scenarios |
| ChatterFox | AI pronunciation with accent coaches | Hybrid of AI drills and human coaching | Benchmark for accent coaching |
| HelloTalk | Peer language exchange | Casual peer chat | Reference only. Social features are out of scope. |
| Memrise | Vocabulary | Spaced-repetition vocabulary | Benchmark for vocabulary review |
| ETS TOEIC Pal (India launch, July 2026) | Exam preparation with AI speaking feedback | Official TOEIC material with AI-generated feedback for students and professionals | Signals institutional entry into AI speaking feedback. SpeakX differentiates on daily conversation and Indian contexts. |

### 2.3 Version 1 must-have parity

Users will leave without these, so they ship in version 1:

- Real-time voice conversation with spoken replies
- Pronunciation feedback that highlights specific words or sounds
- Structured lessons plus free practice
- Daily plan, streaks, and respectful reminders
- Progress history and level tracking
- Offline access to downloaded lessons and cached audio
- A free tier that allows at least one complete session per day
- Rupee pricing and purchase through Google Play

### 2.4 Version 1 differentiators

- **Register coach.** Each typed or spoken sentence is rated for how well it fits the situation, with a suggested alternative.
- **Intelligibility score.** Measures whether a listener would understand, with three diagnostics: clarity of sounds, rhythm and stress, and pace and pauses.
- **Bilingual bridge.** Grammar is explained with Hindi or Hinglish analogies, switchable on any screen.
- **Situation packs.** Interview, office call, customer complaint, parent-teacher meeting, and doctor visit, each with its own vocabulary and tone.
- **Honest weekly report.** Three things that improved, two that need work, and one next step. No inflated numbers.
- **Learner-controlled tone.** Coach, friend, interviewer, or teacher. Warmth and correction strictness change at any time.
- **Resilient sessions.** Low-data mode, and sessions that resume after a dropped connection.

### 2.5 Failure patterns to test for

Check these in user reviews and in your own testing before treating them as facts: a fluency score users cannot act on; a paywall that appears after one session; long onboarding with no skip; reminders that shame the user; robotic voices that fatigue listeners in long sessions; and corrections that treat an accent as a mistake. SpeakX avoids all six.

## 3. Learner model and curriculum

### 3.1 Registers (the core of the product)

| Register | When it is used | What the lesson teaches |
| --- | --- | --- |
| Casual and friends | Conversation, texting, social life | Contractions, fillers, reductions, slang used with care |
| Family and everyday | Home, neighbors, shops, school gates | Polite requests, small talk, asking for directions |
| Formal and official | Government offices, banks, letters, notices | Modal verbs, respectful openings and closings, passive forms |
| Business and office | Emails, meetings, calls | Hedging, follow-ups, agreeing and disagreeing, clarifying |
| Interview | HR rounds, job interviews | Self-introduction, structured answers, salary talk, closing questions |
| Presentation | Class, office, conferences | Signposting, transitions, handling questions |
| Customer support | Calls and chat with customers | Apologies, confirming details, offering solutions, escalating |
| Written professional | Emails, messages, short reports | Subject lines, tone, paragraph structure, concision |
| Academic | Essays, class discussion | Linking words, evidence phrases, argument structure |
| Travel and services | Airports, hotels, clinics | Asking, clarifying, polite urgency |

### 3.2 Indian English and standard English

Indian English is a widely spoken, legitimate variety of English, and many Indian workplaces use it fluently. The tutor’s job is to help a learner choose the right register and be understood by the audience at hand, not to erase the learner’s identity. For every register, a lesson shows three things: the form that works across most audiences, the form common in Indian workplaces when it differs, and when each one fits.

Contrast notes to teach. A human teacher must verify each one before publishing:

- 'prepone' (common in Indian offices) versus 'move earlier' or 'reschedule for an earlier time' (broadly understood)
- 'do the needful' versus 'please take the necessary action'
- 'kindly revert' versus 'please get back to me'
- 'I am having two brothers' versus 'I have two brothers'
- 'timepass' as a casual phrase, which may sound dismissive in a formal setting

Never present a regional form as simply wrong. Present it with a register label and a reason.

### 3.3 Levels and launch scope

Levels follow CEFR, from A1 to C2. Each level has can-do statements that the content team writes and the app shows to the learner. Version 1 launches with levels A1 to B2 and three registers: casual and friends, business and office, and interview. Each register-level pair has 10 lessons, so the launch catalogue is 120 lessons. Later registers and the C levels reuse the same lesson loop and schemas.

### 3.4 The lesson loop

Every lesson follows the same five parts, so learners always know what to expect and the engine stays simple.

1. **Hook.** A 20-second situation, shown as text and optionally played as audio.
2. **Model.** The learner hears a model dialogue in the chosen accent target. The transcript is optional.
3. **Practice.** Three to six short drills: fill in the blank, choose the right register, reorder words, or repeat a phrase.
4. **Produce.** The learner speaks or writes a response to one prompt.
5. **Reflect.** Feedback in three parts: what worked, the one thing to fix, and the next step.

Target length is six to eight minutes.

### 3.5 Content pipeline

Quality control matters more than volume. Follow this pipeline for every lesson.

1. Write a lesson brief using the schema in Section 18.
2. Generate a draft with the content prompt in Section 18.
3. Run automated checks: schema validity, reading level, banned phrases, length, and Hindi or Hinglish spelling.
4. Get a human teacher review with a checklist covering accuracy, register label, naturalness, and cultural sensitivity.
5. Record model audio with the chosen voice, cache it, and store its content hash.
6. Publish with a version number. Never edit a published lesson in place. Publish a new version instead.

## 4. Voice and accent system

### 4.1 Voice catalog

- Launch with 6 to 8 voices: at least three female and three male, a mix of Indian English and neutral English, and at least one voice that handles Hinglish code-mixing well.
- Each voice record holds an ID, a display name, a gender label, an accent label, style tags such as warm, crisp, calm, or energetic, a sample clip, the provider, and the provider settings.
- Voice names are invented for SpeakX. Never use the name of a real person, celebrity, or public figure.
- The voice picker labels every voice as AI-generated.

### 4.2 Provider bake-off (Phase 3)

Candidates: Google Cloud Text-to-Speech (en-IN voices), Azure Neural Text-to-Speech (en-IN voices), ElevenLabs as a premium option, and Sarvam AI, which focuses on Indian languages and code-mixed speech.

Build a fixed test set of 20 sentences covering a formal email, casual chat, a Hinglish sentence, an interview answer, numbers and dates, a question with rising intonation, Indian place and person names, and a long paragraph. For each candidate and voice, measure:

- Naturalness, from a blind listening test with at least 10 raters who have consented to take part
- Indian English authenticity and Hinglish handling
- Correct reading of numbers, dates, and names
- Time to first audio
- Streaming support and style or SSML controls
- Cost per 1,000 characters
- License terms for commercial use

Choose the default voice set from the results and record everything in docs/research/voice-bakeoff.md.

### 4.3 Accent target and tone

Accent target options: modern Indian English (default), neutral international English, American, and British. The accent target sets the model pronunciation in lessons. It does not change how the learner is graded. Grading is always based on intelligibility (Section 4.4).

Tone settings are stored per learner:

| Setting | Options |
| --- | --- |
| Persona | Coach, friend, interviewer, teacher |
| Warmth | 1 to 5 |
| Correction style | Gentle, balanced, strict |
| Humor | Off, light |
| Speaking pace | Slow, normal, fast |
| Explanation language | English, Hinglish, Hindi |

Each setting feeds three places: the tutor system prompt (Section 18), the text-to-speech rate and style parameters, and the feedback template. A change takes effect on the next turn, and the learner can change any setting from Settings at any time.

### 4.4 Intelligibility scoring

Use the pronunciation assessment from the chosen provider (Azure Pronunciation Assessment is the first candidate) to get accuracy, fluency, prosody, and completeness at word and phoneme level. Turn these into one Intelligibility score from 0 to 100 and three diagnostics: clarity of sounds, rhythm and stress, and pace and pauses. Never show a raw accent score.

Rules for scoring:

- A word that is understood but not perfect is never marked as an error.
- Focus on sounds that most often cause misunderstanding: for example, v and w confusion, dropped final consonants in fast speech, stress in multi-syllable words, and vowel length in minimal pairs. Keep this list in content/pronunciation-focus.json and expand it only with teacher approval.
- After each attempt, show the learner three things: the sentence they said, the sentence the tutor heard, and one tip.

### 4.5 Voice rules

- Disclose AI voice in the picker, in Settings, and on the audio player.
- Never clone a real person’s voice. If custom voices are ever proposed, they need written consent from the speaker and a separate legal review before any build work starts.
- Every tutor audio reply has a transcript or caption, for accessibility.
- Offer a slower playback option. If the provider supports rate control, regenerate at a slower rate. Otherwise, use on-device time-stretching.

## 5. Conversation engine

### 5.1 Session types

1. Free talk on a topic the learner picks, or a random one.
2. Situation roleplay: interview, office call, customer complaint, doctor visit, parent-teacher meeting.
3. Story retell: the learner retells a short story or a picture in their own words.
4. Mock interview: a question bank, timed answers, and structured feedback.
5. Presentation practice: the learner speaks for one to three minutes and gets feedback on structure and delivery.
6. Email and message coach: typed practice in which the tutor rewrites the learner’s draft and explains each change.

### 5.2 Session flow

1. **Setup.** The learner chooses the session type, length (5, 10, 20, 30, or 60 minutes), tone (from the profile), and the situation for roleplays.
2. **Warm-up.** About 30 seconds of small talk to check the microphone and the learner’s energy.
3. **Core conversation.** Turn-based. The tutor keeps most replies to one to three sentences and asks one question at a time.
4. **Correction timing.** Strict mode corrects in the moment. Balanced and gentle modes recast, meaning the tutor naturally repeats the correct version, and summarize corrections at the end.
5. **Wrap-up.** A summary, three highlights, one focus for the next session, and a save-to-history action.

### 5.3 Turn pipeline and latency

The pipeline runs in this order: capture audio; streaming speech recognition (en-IN, with hi-IN support when Hindi is detected in the mix); turn detection using voice activity detection and an end-of-utterance delay; the language model reply as a stream; a sentence chunker; streaming text-to-speech; and a playback queue that supports barge-in, meaning the learner can interrupt the tutor.

Latency targets, measured from end of speech to first audio:

- Median under 1.2 seconds on Wi-Fi, and under 2.0 seconds on 4G
- 95th percentile under 2.5 seconds

If a stage runs slow, fall back in this order: a shorter reply, a cached filler phrase such as 'Okay, let me think', and finally text-only display with audio arriving later. Log latency per stage. Never log the content of the speech or the text.

### 5.4 Memory and context

- Short-term: the last 12 turns, verbatim.
- Session summary: rewritten every six turns. It covers the topic, the mistakes so far, and the learner’s goal for this session.
- Learner profile: updated after each session with weak-area counts and stated preferences. The language model receives profile fields only, never the full history.
- The learner can view, edit, or delete the profile in Settings.

### 5.5 Turn analysis

After each learner turn, a fast analysis model returns strict JSON (schema in Section 18). It contains grammar issues, a register-fit rating, a better phrasing, and one vocabulary upgrade. The app shows at most two suggestions per turn so the learner is not overwhelmed. Analysis runs in parallel with the spoken reply and never delays it.

### 5.6 Safety

- Redirect off-topic requests back to learning in a friendly way. Do not produce harmful content.
- If a learner describes distress, self-harm, or a crisis, the tutor pauses the lesson, responds with care, suggests reaching out to someone they trust, and shows a helpline configured for the learner’s region. It does not diagnose.
- For learners under 18, use age-appropriate topics only, avoid romantic roleplay, never ask for personal details, and apply the stricter limits in Section 10.
- Never ask for or store Aadhaar numbers, bank details, card numbers, one-time passwords, passwords, or home addresses. If a learner shares any of them, the tutor asks them not to share such details and moves on.
- The tutor never claims to be human. If asked, it says it is an AI tutor.

## 6. Daily habit, levels, and games

### 6.1 Daily plan

Each day the app builds a plan of three tasks sized to the learner’s chosen daily time of 5, 10, or 20 minutes:

- **Speak.** One short roleplay or free-talk session.
- **Listen.** One audio lesson or listening drill.
- **Play.** One game or a vocabulary review.

Tasks come from the learner’s weak areas. The plan can run offline from cached content. A scheduled backend job generates the plan at the learner’s local morning time, and the device caches it.

### 6.2 Streaks, XP, and levels

- A streak counts days with at least one completed task.
- Every learner gets one streak freeze per week, so a missed day does not erase progress.
- XP is awarded for completed tasks, scaled by difficulty and accuracy, and capped per day so grinding does not inflate progress.
- Levels map to CEFR bands. A level change requires evidence from at least three sessions, so no one is promoted on a lucky day.

### 6.3 Reminders

- One reminder per day, at the learner’s chosen time. Never send more than one.
- Copy describes the next small step. It never shames the learner for a missed day.
- The learner can change the time, switch reminders off, or pause the plan for up to 14 days.

### 6.4 Game catalogue for version 1

| Game | Mechanic | Skill | Acceptance criteria |
| --- | --- | --- | --- |
| Register Sorter | Sort sentences into casual, formal, or business | Register | Ten rounds per session; a short explanation follows each wrong answer |
| Say It Right | Repeat a short phrase and receive an intelligibility score; up to three tries | Pronunciation | Never marks a clearly understood word wrong because of accent |
| Sentence Rebuild | Reorder words into a correct sentence | Grammar | Works offline with cached content |
| Spot the Slip | Find the error in a short email | Writing | At least 20 curated items per level |
| Hinglish Bridge | Match a Hinglish phrase to its best English equivalent | Translation | Devanagari text uses correct spacing and conjuncts |

Every game needs a reduced-motion version and must work with the content cache.

### 6.5 Reports

- **Weekly report:** time spent, sessions completed, intelligibility trend, two strengths, two focus areas, and one next step.
- **Session report:** a summary, highlights, one focus, and playback of up to two moments from the session, only if the learner chose to store audio.

## 7. Languages and Hinglish

### 7.1 Explanation modes

- **English** is the default for intermediate and advanced learners.
- **Hinglish**, meaning Roman-script Hindi mixed with English, is the default for A1 and A2 learners who choose it.
- **Hindi** in Devanagari is available for explanations and interface labels.

Every explanation string in the content has three variants: en, hinglish, and hi. Native speakers must review Hindi and Hinglish strings before publication. Machine translation is only a first draft.

### 7.2 Code-mixed input

Learners may speak or type in Hinglish, so the recognition settings and the language model prompt both handle code-mixing. The tutor replies in the learner’s chosen explanation language. The target sentence stays in English, and the tutor never switches the target language. Test with at least 50 code-mixed utterances before each release.

### 7.3 Typography and rendering

Devanagari needs correct shaping, matras, and line height. Test on at least two low-end Android devices. Buttons and chips must not clip matras or conjuncts. Text must scale with the system font-size setting.

### 7.4 Localization

All UI text lives in string resources for English, Hindi, and any later locales. Nothing is hardcoded in composables. The architecture must allow more Indian languages later without structural change.

## 8. Accounts, records, and history

### 8.1 Sign-in

- Sign-in uses Google through the Credential Manager API. The app receives a Google ID token and exchanges it for a Firebase Authentication session. Do not use the deprecated Google Sign-In client APIs.
- Learners sign in before any voice session, so every session belongs to a verified account.
- The placement test can run before sign-in. Its result stays on the device until the learner signs in, and then it is saved to the account.
- Sign-out clears local caches that contain personal data. Cached lesson content, which is not personal, may remain.
- Turn on App Check for every backend call, and enforce it on the voice relay.

### 8.2 Account lifecycle

- The first sign-in creates the users document, default tone settings, and an initial consent record.
- In-app account deletion is mandatory. It deletes the learner’s Firestore documents and subcollections, removes stored audio and transcripts from Cloud Storage, revokes sessions, and deletes the Firebase Authentication user. The confirmation screen states exactly what will be deleted.
- Deletion also applies to development datasets, as described in Section 10. Backups expire within the window stated in the privacy notice.
- Export: the learner can download their records (profile, sessions, transcripts, and reports) as a JSON file and a readable PDF. Generate the export on the server and deliver it through a short-lived signed link.

### 8.3 What is stored, and for how long

The retention periods below are proposals. Confirm them with counsel before launch.

| Record | Stored when | Proposed retention | Learner control |
| --- | --- | --- | --- |
| Profile and tone settings | Account exists | Until deletion | Edit at any time |
| Lesson progress | A lesson is completed | Until deletion | Reset per register |
| Session summaries and reports | A session ends | Until deletion | Delete any session |
| Turn transcripts | A session runs, if transcript history is on | 12 months, then deleted | Turn off, or delete |
| Learner audio | Only if voice storage consent is on | 30 days, then deleted | Turn off, or delete any clip |
| Tutor audio | Not stored; generated on demand | Cached only for offline lessons | Clear cache |
| Analytics events | Only with analytics consent | As set in Section 10 | Turn off |

### 8.4 Data model

| Path | Contents | Who writes it |
| --- | --- | --- |
| users/{uid} | Name, locale, level, tone settings, accent target, voice ID, consent summary | Client (own fields), server (computed fields) |
| users/{uid}/consents/{id} | Consent choice, notice version, timestamp | Server only |
| users/{uid}/progress/{skillId} | Mastery estimate, attempts, last practiced | Server |
| users/{uid}/dailyPlans/{date} | The generated three-task plan and completion status | Server writes plan, client writes completion |
| users/{uid}/sessions/{id} | Type, start and end, duration, summary, scores, report reference | Server |
| users/{uid}/sessions/{id}/turns/{n} | Speaker, text, timestamp, pronunciation band | Server, append-only |
| users/{uid}/reports/{id} | Session and weekly reports | Server |
| users/{uid}/entitlements | Plan status from verified purchases | Server only |
| curriculum/{unitId}/versions/{v} | Lesson content, register, level, audio hashes | Admin tooling only |
| config/voices | Voice catalog, previews, provider IDs | Admin tooling only |
| aggregates/{period} | Anonymous counts for the owner dashboard | Scheduled job only |

### 8.5 Security rules

- A learner reads and writes only their own subtree under users/{uid}.
- Clients cannot write curriculum, configuration, entitlements, plans, or reports.
- Only Cloud Functions, using the Admin SDK, write server-owned data.
- Rules validate field types, string length limits, and allowed enum values.
- Every rule has emulator tests. A failing rule test blocks release.

### 8.6 History

- The history screen lists sessions by date, with filters for session type and register. Each item opens its summary, transcript, and reports.
- A learner can delete one session or all sessions. Deleting a session also removes its audio and transcript.
- Search runs on the device, over the learner’s own transcripts stored in the local Room index. Search text is never sent to a server.

### 8.7 Offline behavior

- Room stores downloaded lessons, the current daily plan, the last 20 session summaries, and a queue of pending writes.
- Pending writes sync with WorkManager when the network returns. Progress uses last-write-wins with server timestamps. Turn records are append-only, so they never conflict.
- Voice sessions need a connection. The app says so before a session starts, and it never pretends that voice works offline.

## 9. Monetization and pricing

### 9.1 Plans

- **Free:** at least one complete voice session per day, a daily voice-minute cap, a set of launch lessons, the basic weekly report, and all five games.
- **Plus:** more voice minutes within a stated fair-use limit, all registers and levels, all voices and accent targets, full reports, and situation packs.
- Prices are owner decisions and are not hardcoded in the app. Show prices from Google Play product details, which are localized. Keep any internal price planning in docs, not in code.
- Offer monthly and annual plans. Student pricing is an owner decision.

### 9.2 Paywall rules

- Show the first paywall only after the learner completes one full session and sees its report.
- Never use countdown timers, fake scarcity, or messages that imply a penalty for not paying.
- Show the free plan’s limits before the learner reaches them.
- Provide Restore purchases in Settings.
- Explain how to cancel through Google Play, with a direct link to the subscription page.
- Never put account deletion, consent controls, safety help, or data export behind a purchase.

### 9.3 Entitlements

- Verify every Google Play purchase on the backend with the Play Developer API before writing an entitlement.
- The app reads entitlements from the backend, not only from the device.
- Handle grace periods, cancellations, refunds, pending purchases, and restores.

### 9.4 Cost guardrails

- Track cost per active minute, split into speech recognition, language model, and text-to-speech.
- Enforce a daily voice-minute cap for every user and a monthly budget alert set by the owner.
- Reduce cost by caching lesson audio and by using a smaller model for turn analysis wherever accuracy stays acceptable.

## 10. Privacy, consent, and data sent to Google for testing and development

This section governs everything that leaves the device for analytics, testing, and development. The owner wants data sent to Google for testing and development, so the design makes that possible while keeping it transparent and limited.

### 10.1 Consent tiers

| Tier | Purpose | Production default | Tester build default | How to withdraw |
| --- | --- | --- | --- | --- |
| Core service | Account, lessons, sessions, progress | Required | Required | Delete account |
| Voice storage | Keep learner audio for replay | Off | Off | Settings, any time |
| Product analytics | Usage and crash patterns under a pseudonymous ID | Off until the learner opts in | On only for testers who opted in | Settings, any time |
| Development transcripts | Share redacted transcripts with the development project to improve the tutor | Off | Off unless opted in | Settings, any time |
| Marketing messages | Not in version 1 | Not used | Not used | Not applicable |

### 10.2 Consent experience

- Show consent in plain English and Hindi, with short sentences and a link to the full notice.
- Every choice is separate. No choice is pre-selected.
- Record each consent with the notice version, the timestamp, and the choice.
- The Privacy Center in Settings lets the learner change any choice, see what it means, download data, and delete data.
- If the notice changes in a material way, ask again before continuing.

### 10.3 Development and production separation

- Use two Firebase projects: speakx-dev and speakx-prod. Each has its own keys, buckets, and BigQuery datasets.
- Debug and internal test builds point to dev. Production builds point to prod. The build type decides this, not a runtime setting that a tester can change.
- Production data is never copied to dev in bulk. Dev data comes only from consenting learners and from owner-created test accounts.
- Test accounts are labeled. They never receive production purchases or marketing messages.

### 10.4 Event taxonomy: what may be sent

Only the events and parameters below are allowed. Parameters use categories and bands, never raw values.

- session\_started: session\_type, length\_bucket, tone\_persona, accent\_target
- session\_completed: session\_type, duration\_bucket, intelligibility\_band (low, mid, or high)
- session\_abandoned: session\_type, stage (setup, warm-up, core, or wrap-up), reason\_code
- lesson\_completed: register, level, lesson\_version
- game\_completed: game\_id, rounds, accuracy\_band
- daily\_plan\_completed: tasks\_done, tasks\_total
- voice\_latency\_sampled: stage, p50\_ms\_bucket
- paywall\_viewed: placement, plan\_shown
- purchase\_completed: plan\_id, price\_band (never the raw price)
- Crashes and performance: through the Crashlytics and Performance SDKs, with no learner text attached

Never send: names, email addresses, phone numbers, Aadhaar or any other identity number, precise location, device contacts, learner speech, transcripts, free text typed by the learner, or any score that reveals the learner’s background or accent.

The pseudonymous ID is a salted hash of the user ID. Store the salt in Secret Manager. Change the salt only with owner approval, because changing it breaks continuity.

### 10.5 Analytics export to BigQuery for development

- Enable the Firebase-to-BigQuery export only in speakx-dev, and only for consenting users.
- Run a scheduled scrubbing job that removes or hashes any free-text field and rejects events that fail the taxonomy.
- Keep dev datasets for 90 days, then delete them automatically.
- Limit access to named engineers. Log queries, and review access once a month.

### 10.6 Transcripts and audio for development

- Share transcripts or audio with the development project only when the learner has opted in to development transcripts.
- Redact before storage: phone numbers, email addresses, long digit sequences (including anything that looks like an Aadhaar or account number), addresses, and the names of other people when they can be detected.
- Store them in a development bucket with a 30-day lifecycle rule. Raw audio goes to dev only when the learner has separately opted in to both voice storage and development use.
- Human review of transcripts is limited to named reviewers, is logged, and is used only to improve the tutor and the content.

### 10.7 Learners under 18

- Until a verifiable parental consent flow is designed and approved by counsel, learners who declare an age under 18 get no voice storage, no development transcripts, and no analytics beyond core service.
- Under-18 learners may use the free plan’s core voice sessions. Do not show purchase prompts to them.
- Ask for age during sign-up. Never infer age from what a learner says in a conversation.

### 10.8 Learner rights

- The right to view, download, correct, and delete personal data.
- The right to withdraw consent at any time, with the effect of withdrawal explained on screen.
- A grievance route with a named contact and response times, confirmed by counsel before launch.
- Deletion requests cover production data, development exports, and backups within the stated window.

### 10.9 Google Play Data Safety form

Declare the data types that are actually collected: personal information (name and email from Google sign-in), audio (only if voice storage is on), app activity and in-app content (session content), and app information and performance (diagnostics). Declare the purposes accurately: app functionality, analytics, and testing. Keep the form in sync with this section. Any change to this section requires a matching update to the form.

## 11. Architecture and technology stack

### 11.1 Stack

| Layer | Choice | Notes |
| --- | --- | --- |
| Android UI | Kotlin, Jetpack Compose, Material 3 with SpeakX tokens | Tokens are defined in Section 13 |
| Architecture | MVVM with unidirectional data flow, Hilt, Coroutines and Flow | Feature code depends on interfaces, not on providers |
| Local data | Room for lessons, plans, and the history index; DataStore for preferences | Room is the offline source for the UI |
| Audio | Media3 for playback; platform recorder API for capture; OkHttp WebSocket for streaming | Capture and playback live in :core:audio |
| Background work | WorkManager for sync and reminders | Respect battery and Doze behavior |
| Auth | Firebase Authentication with the Google provider, through Credential Manager | Section 8.1 |
| Backend data | Cloud Firestore; Cloud Storage for audio and exports | Security rules in Section 8.5 |
| Backend logic | Cloud Functions (2nd generation, TypeScript) for request and response work; Cloud Run for the streaming voice relay | Functions are a poor fit for long-lived WebSockets |
| Scheduling | Cloud Scheduler for daily plans and retention jobs | Jobs are idempotent |
| Notifications | Firebase Cloud Messaging | Reminders also work locally through WorkManager |
| Security | App Check, Firestore and Storage rules, Secret Manager | No secret in the APK |
| Telemetry | Firebase Analytics, Crashlytics, Performance Monitoring; Remote Config for flags | Only the taxonomy in Section 10.4 |
| Development analytics | BigQuery export, development project only, consent-gated | Section 10.5 |
| Speech recognition | Google Cloud Speech-to-Text (en-IN) as the first candidate | A fallback provider is chosen in Phase 3 |
| Text-to-speech | Chosen in the Phase 3 bake-off among Google, Azure, ElevenLabs, and Sarvam | Section 4.2 |
| Pronunciation assessment | Azure Pronunciation Assessment as the first candidate | Feeds the intelligibility score |
| Language model | Gemini API behind a provider interface | Swappable without touching feature code |
| Payments | Google Play Billing, verified on the backend | Section 9.3 |
| Source and CI | GitHub with GitHub Actions | Section 11.5 |

### 11.2 Android module layout

The modules are :app, :core:ui (the design system), :core:data (repositories, Room, and DataStore), :core:network (Firebase and relay client), :core:audio (capture, playback, and voice activity detection), :core:common, and one module per feature: :feature:onboarding, :feature:placement, :feature:home, :feature:lessons, :feature:conversation, :feature:games, :feature:history, :feature:settings (which contains the Privacy Center), and :feature:billing.

Rules: features depend only on core modules. No feature depends on another feature. Navigation is defined in one nav graph in :app. The minimum SDK is 26 unless Phase 0 testing shows a need for a lower value.

### 11.3 Backend layout

Cloud Functions provide these callable functions: generateDailyPlan (scheduled), gradeLesson, analyzeTurn, saveSession, buildSessionReport, getCurriculum, recordConsent, verifyPurchase, exportMyData, and deleteMyAccount.

The voice-relay service runs on Cloud Run. It checks the Firebase ID token during the connection handshake, opens provider streams, enforces the per-user voice-minute cap, streams text and audio in both directions, and closes a session after a configurable period of silence (start with 60 seconds). It writes session records through an internal call to saveSession.

Rate limits use per-user daily counters in Firestore for version 1. Every client write carries a client-generated ID, so retries never create duplicates.

### 11.4 Environments and configuration

There are two Firebase projects, speakx-dev and speakx-prod. Gradle build types select the environment: debug and internal builds use dev, and release builds use prod. Each environment has its own configuration file. Provider keys live in Secret Manager and are read at runtime only by Cloud Functions and Cloud Run.

### 11.5 CI and release process

- Every pull request runs lint, unit tests, a debug build, backend lint and tests, and rule tests on the emulator.
- A merge to develop deploys the backend to speakx-dev and uploads an internal test build.
- A release tag deploys to speakx-prod only after the owner approves it. Promote builds from internal testing to closed testing to production in Play Console, and never skip a stage.
- Keep the release checklist in docs/RELEASE.md.

### 11.6 Observability and performance budgets

- Structured logs include a request ID and no personal content.
- Record latency histograms for each voice stage.
- Export the billing data to BigQuery and set a budget alert.
- Budgets to verify and adjust: cold start under 2.5 seconds on a mid-range device; memory under 250 MB during a voice session; no wake lock outside an active session; initial install size under 40 MB.

## 12. Repository layout

Create this structure in Phase 0:

```
speakx/
  android/
    app/
    core/
    feature/
  backend/
    functions/
    voice-relay/
    rules-tests/
  content/
    curriculum/
    prompts/
    schemas/
    voices/
    testdata/
    pronunciation-focus.json
  docs/
    PROJECT_PLAN.md
    AGENTS.md
    DECISIONS.md
    RELEASE.md
    PRIVACY.md
    research/
      competitors.md
      voice-bakeoff.md
    design/
      tokens.md
  .github/workflows/
```

## 13. UI and UX design system

### 13.1 Design brief

The subject is spoken and written English for daily life and work in India. The audience is learners aged 16 to 40, many on mid-range Android phones, many reading in both English and Hindi. The primary job is to get the learner speaking every day without fear. The design must feel calm and clear, and it must be quick to scan in a noisy, busy place.

### 13.2 Design direction: Platform Board

The concept comes from station information boards. They are bilingual, high-contrast, and built for a quick glance. SpeakX borrows that clarity and that functional discipline, not any imagery.

- The Home screen shows the day’s plan as a departure-style board. Each task is one row showing when it is due, what it is, the skill or register, and its status. Rows are not cards.
- The Conversation screen centers on one large microphone control. The tutor’s words and the learner’s words appear as a plain transcript above it.
- Color signals state and progress. It is never decoration.

The one memorable element is the microphone control. Everything around it stays quiet.

The visual research brief supplied with this project is process-level reference only. Use it for principles such as token discipline, state matrices, and motion rules. Do not reproduce any brand color, illustration, logo, or typeface belonging to Anthropic, Claude, or any other company, and do not copy any competitor’s screens.

### 13.3 Defaults to avoid

- Warm cream backgrounds with terracotta or clay accents, which is a common generated look and close to a known brand palette
- Near-black backgrounds with a single neon accent
- Identical rounded cards in a grid, each with the same soft shadow
- Gradient washes used as decoration
- Tracked-out uppercase labels above headings
- Metadata joined with middle dots
- Labels built as WORD, a dash, then a fragment
- Numbered 01, 02, 03 markers unless the content really is a sequence
- Italic or colored single words inside headlines
- A right arrow added to every link and button
- Emoji used as interface icons
- Purple-to-blue gradients

Use sentence case for labels. Use dividers and spacing to show structure, and let the structure carry the meaning.

### 13.4 Two-pass design plan

**Pass 1: the plan.**

Color uses six named base tokens. Night Ink, #111C2E, is the primary text color in light mode and the dark surface. Paper, #F4F6F8, is the light surface. Platform Amber, #F5B335, is the primary action and the active task. Peacock, #0E7C7B, marks success and progress. Rust, #B4432B, marks errors and missed items. Slate, #5B6B7F, is secondary text. Dark mode uses a deep night surface, for example #0B1320, with paper-colored text and the same amber accent.

Type uses one family for each script, chosen for matching metrics. Start with Noto Sans for Latin and Noto Sans Devanagari for Hindi so the two scripts sit together. Where the build supports it, use the variable width axis for board headings. In Phase 0, test the pairing on real Latin and Devanagari strings, and reject it if the heights or weights clash.

The type scale is 14, 16, 18, 22, 28, and 36 sp. Each size gets a line height chosen for its script. Devanagari needs more line height than Latin, starting at about 1.5 times the font size.

Layout is a single column, mobile first. Board rows use fixed columns: the due time on the left, the task in the middle, and the status on the right. Keep body lines at about 60 to 70 characters. Align text to the left and right-align numerals on the board.

The principles are one memorable element, quiet surfaces, color used only for state, sentence-case labels, and text that scales with system settings.

**Pass 2: the review.** Before building, check the plan against Section 13.3. Revise any part that could belong to any learning app. Record what changed in docs/design/tokens.md.

Verify every foreground and background pair with a contrast checker. Aim for at least 4.5 to 1 for body text, and at least 3 to 1 for large text and non-text controls.

### 13.5 Home board wireframe

The sample times and labels below are placeholders.

```
+--------------------------------------+
| Today                  Wed 9 Dec     |
|--------------------------------------|
| 08:00   Speak   Office email call  Done |
| 13:00   Listen  Register basics    Next |
| 19:00   Play    Register Sorter    Open |
|--------------------------------------|
| Streak 6 days          Freeze 1 left |
+--------------------------------------+
```

### 13.6 Conversation wireframe

```
+--------------------------------------+
| Office email call          Coach     |
|--------------------------------------|
|  Tutor: How would you open this?     |
|                                      |
|          You: Hi sir, I wanted to    |
|          talk about the report...    |
|          Suggestion: Hi, I am        |
|          following up on...          |
|                                      |
|  [ waveform ~~~~~~~~~~~~~~ ]         |
|               ( MIC )                |
|       Tap to speak   Pause   End     |
+--------------------------------------+
```

### 13.7 Components

Build these components in :core:ui, each with its states defined: primary button (amber fill, ink text); secondary button (outline); text button; the microphone control (Section 13.8); waveform; transcript bubble for tutor and learner; suggestion chip; board row; segmented control for tone and explanation language; slider for warmth; voice card with preview button and an AI label; toggle; bottom sheet; snackbar; empty state; error state; loading skeleton for the daily plan; permission explainer; and a single paywall card. The paywall card never shows countdown timers or stacked comparison tables.

### 13.8 Microphone control states

| State | Visual | TalkBack label | Haptic |
| --- | --- | --- | --- |
| Idle | Outlined ring in Night Ink | Start speaking | None |
| Listening | Amber fill; pulse follows the input level | Listening. Tap to stop. | Light tick on start |
| Thinking | Steady amber with a slow dotted motion | Tutor is thinking | None |
| Speaking | Waveform follows tutor audio | Tutor is speaking. Tap to interrupt. | None |
| Interrupted | Returns to listening | Listening | Light tick |
| Offline | Grey ring with a slash icon | No connection. Voice needs internet. | None |
| Permission denied | Ring with a mic-off icon | Microphone is blocked. Open Settings to allow it. | None |
| Error | Rust ring with a retry icon | Something went wrong. Try again. | Short double pulse |

### 13.9 Motion

- One launch sequence on the Home board: rows settle in with a 300 millisecond stagger, for up to six rows, and then stop.
- The microphone pulse runs only while listening. The waveform reflects the actual audio level.
- Durations stay between 150 and 300 milliseconds, with standard easing curves.
- No scroll-triggered animation and no looping decorative motion.
- When the system’s remove-animations setting is on, all motion becomes instant or a simple fade.
- Each game has a reduced-motion version with the same logic and no movement-based cues.

### 13.10 Copy rules

- Plain English in sentence case. Use active verbs, and name the action on each button: Start speaking, Save session, Try again, Turn off reminders.
- Errors explain the fix. Example: 'Microphone is blocked. Allow microphone access in Settings to talk to your tutor.'
- Empty states invite action. Example: 'No sessions yet. Start a 5-minute chat to see your first report.'
- Interface labels are in English by default, with Hindi versions where the learner chooses Hindi. Learner content follows Section 7.
- Use the word AI in disclosure text, such as 'AI tutor'. Do not use it as decoration in headings.

### 13.11 Accessibility

- Meet the contrast targets in Section 13.4.
- Make every touch target at least 48 dp.
- Text must scale to at least 200 percent without clipping. Test both Devanagari and Latin.
- Never let color be the only signal. Pair color with text or an icon.
- TalkBack labels follow the state table in Section 13.8.
- Every tutor audio reply has a caption.
- Reduced-motion mode must be complete, not partial.
- Run Accessibility Scanner and a TalkBack pass on every release candidate.

### 13.12 Theming and low-end performance

- Use semantic tokens such as surface.default, text.primary, action.primary, and state.success, mapped to light and dark themes. Do not put hex values in composables.
- Use vector icons. Avoid heavy blur and large bitmaps. Keep lists lazy.
- Target 60 frames per second on mid-range devices, and test on at least one device with 3 GB of RAM.

## 14. Quality, testing, and metrics

### 14.1 Test layers

| Layer | What it covers | Tools | Gate |
| --- | --- | --- | --- |
| Unit | Grading logic, plan generation, prompt builders, schema validators, scoring math | JUnit on the JVM; Vitest or Jest on the backend | Every pull request |
| Rule tests | Firestore and Storage rules | Firebase emulator suite | Every pull request |
| Backend integration | Functions with emulators and mocked providers | Firebase emulators | Every pull request |
| UI | Sign-in, placement, lesson, conversation start, game, account deletion | Compose UI tests | Before merge to develop |
| Device matrix | Full flows on three phones across several Android versions | Firebase Test Lab | Each release candidate |
| Voice quality | Word error rate and intelligibility agreement on the Indian speaker set and the code-mixed set | Scripted evaluation | Each release, and after any provider change |
| Latency | End-to-end turn timing on mid-range phones over Wi-Fi and simulated 4G | Instrumented timing | Each release candidate |
| Load | Voice relay under concurrent sessions | Load-testing tool chosen by the owner | Before beta and before launch |
| Accessibility | TalkBack, Accessibility Scanner, text scaling | Manual checks and scanner | Each release candidate |
| Privacy | Event taxonomy, scrubbing job, consent gating | Unit and integration tests | Every pull request that touches analytics |

### 14.2 Golden sets

- **Code-mixed set:** at least 50 Hinglish and mixed utterances, labeled for intent and expected handling.
- **Learner intelligibility set:** at least 100 learner recordings from Indian speakers across levels, each labeled by two teachers. Track agreement between the raters. If they disagree often, refine the rubric before tuning the scorer.
- **Register set:** at least 200 sentences labeled casual, family, formal, business, interview, or mixed, with the reason for each label.
- Store golden sets in content/testdata/ with a version number. Changes require a review.

### 14.3 Release gates

- Crash-free sessions at or above 99.5 percent during beta.
- No open P0 or P1 defects.
- Median voice turn latency within target on the reference devices.
- The privacy checklist in Section 10 is signed off by the owner.
- Store listing claims are checked against Section 16.4.
- Accessibility checks have passed.

### 14.4 Product metrics

- Retention on day 1, day 7, and day 30.
- Sessions per active learner per week, and median session length.
- Completion rate of started sessions.
- Speaking time as a share of total session time.
- Intelligibility trend per learner over four weeks.
- Free-to-paid conversion and churn, by plan.
- Cost per active minute, broken down by component.
- Voice turn latency, median and 95th percentile.
- Store rating and reviews, read monthly.

Use only metrics that come from the approved taxonomy in Section 10.

### 14.5 Experiments

- Use Remote Config or Play Console experiments for A/B tests.
- Never run experiments on learners under 18.
- Never run an experiment that hides safety features, consent controls, or account deletion.
- Record each experiment in docs/DECISIONS.md with a hypothesis and a stop rule.

## 15. Phased execution plan

| Phase | Estimated duration (part-time, solo) | Deliverables | Definition of done |
| --- | --- | --- | --- |
| 0. Foundation | 1 to 2 weeks | Docs, repository layout, two Firebase projects, naming decision, design token draft, privacy notice draft, competitor evidence file | The empty app builds, CI is green, and the owner has approved the name and tokens |
| 1. Auth and profile | 2 weeks | Google sign-in, users document, consent v1, placement test v1 (results saved after sign-in), basic account deletion, Privacy Center skeleton | A new user can sign in, take the placement test, and delete the account; rule tests pass |
| 2. Curriculum and daily plan | 3 weeks | Content pipeline, the approved launch lessons, lesson player, progress tracking, daily board, reminders | Lessons publish as versions; the daily plan generates and caches; reminders respect the limits in Section 6.3 |
| 3. Voice and accent | 2 to 3 weeks | Provider bake-off, voice catalog, tone settings, intelligibility scorer, audio cache, pronunciation drill | Bake-off report signed off; scorer results agree with the teacher-labeled set |
| 4. Conversation engine | 3 to 4 weeks | Voice relay, barge-in, turn analysis, session summaries, session reports, transcript history | Median latency inside target; a 30-minute session runs without failure on reference devices |
| 5. Games | 2 weeks | Five games with offline support and reduced-motion versions | Each game meets its acceptance criteria in Section 6.4 |
| 6. Telemetry and development data | 1 to 2 weeks | Taxonomy enforcement, consent-gated analytics, development BigQuery export, scrubbing job, retention jobs | The privacy checklist passes, and no event falls outside the taxonomy |
| 7. Monetization | 2 weeks | Play Billing, paywall, verified entitlements, restore purchases, cost caps | Test purchases verify end to end, and the cancellation path works |
| 8. Beta and launch preparation | 3 to 4 weeks | Closed testing with 10 to 20 learners, bug bash, Data Safety form, store listing after the naming decision, accessibility pass | The release gates in Section 14.3 are met |

The full plan is about 19 to 24 weeks part-time, or roughly five to six months.

### 15.1 Phase rules

- Do not start a phase until the previous phase meets its definition of done. The only exception is Phase 0 work that can run alongside content writing.
- At the end of each phase, report to the owner in the format in Section 17.2.
- Owner checkpoints fall after Phase 0 (naming and tokens), after Phase 3 (voice choices), after Phase 6 (privacy), before Phase 7 (pricing), and before Phase 8 (store listing).

## 16. Naming, legal, and compliance

### 16.1 Name check (blocking)

The name SpeakX is already in public use. Public coverage describes an Indian AI-first English learning app with this name, reportedly with a large paid subscriber base. Before any brand, store, or domain work begins:

- The owner chooses between two paths: pick a different name, or get legal advice before using SpeakX.
- Run availability checks on Google Play, the Indian trademark register (maintained by the Controller General of Patents, Designs and Trade Marks), domain names, and social handles.
- Until the owner confirms a name, use SpeakX only as a working placeholder inside internal code and docs. Set the Android application ID to a placeholder such as app.placeholder.speakx.dev. Do not create a logo, store listing, domain, or social account.
- Record the decision and its evidence in docs/DECISIONS.md.

### 16.2 Intellectual property

- Do not use any competitor asset, screenshot, copy, voice sample, or layout.
- Do not use any asset belonging to Anthropic, Claude, or any other company.
- Keep an asset register in docs/research/assets.md. For each asset, record its source, license, attribution, and whether modification and redistribution are allowed.
- Use only icon sets and fonts whose licenses permit commercial mobile apps.

### 16.3 Privacy and platform law

- The Digital Personal Data Protection Act, 2023 (India) covers notice, consent, purpose limitation, the rights of data principals, grievance handling, and special protections for children. Confirm the current rules with counsel.
- Google Play policies cover disclosure of AI-generated content, the accuracy of the Data Safety form, in-app account deletion, and Google Play Billing for digital subscriptions.
- Confirm the tax treatment of subscriptions, including GST and any other obligations, with a chartered accountant before launch.

### 16.4 Content and marketing claims

- Do not promise exam results, guaranteed scores, or job outcomes.
- Do not present vendor-written review claims or user counts as facts.
- Do not invent testimonials, ratings, or user numbers.
- Do not give medical, legal, or financial advice, and do not present the tutor as a replacement for a licensed professional.
- Every marketing number must trace to an internal, verifiable source.

### 16.5 Legal checkpoints

Counsel reviews the privacy notice and consent text before closed beta, the terms of service before public launch, the approach for under-18 learners before any feature reaches them, and any transfer of learner data to overseas providers before that transfer starts.

## 17. Agent guardrails and reporting

### 17.1 Working files

Copy the rules from this section into docs/AGENTS.md, so every future agent session follows them.

### 17.2 Report after every task

1. What changed: files and features.
2. Tests run, with the exact commands and their results.
3. Decisions recorded in docs/DECISIONS.md.
4. Privacy impact: none, or a list of new data touched and why.
5. Cost impact: none, or the estimated monthly change.
6. Open questions for the owner.

### 17.3 Stop and ask the owner when

- A change alters data collection beyond Section 10.4.
- A new paid vendor, a new model provider, or a recurring cost above the threshold in Section 0 is needed.
- A feature would reach learners under 18 in a new way.
- The brand name, logo, or store listing is involved.
- A test fails in a way you cannot fix within the current phase.

### 17.4 Never

- Claim tests passed without running them.
- Invent data, metrics, or competitor claims.
- Commit secrets, keys, or service-account files.
- Log raw audio, transcripts, or free text.
- Add an analytics event that is not in the taxonomy.
- Add a dependency without a pinned version and a license note.
- Copy a third-party screen, asset, or voice sample.
- Use any design default listed in Section 13.3.

### 17.5 Always

- Write tests with the feature, or before it.
- Keep Firestore rules and their tests in step with the data model.
- Keep learner-facing copy in string resources, in English and Hindi.
- Keep feature modules independent of each other.
- Check accessibility and reduced motion for every new screen.
- Update the relevant doc in the same change.

## 18. Prompt library and schemas

Store each prompt as a versioned file in content/prompts/. Placeholders in braces are filled at runtime.

### 18.1 Tutor system prompt template

```
You are SpeakX, an AI English tutor for learners in India. You are not a human, and you say so if asked.

Learner profile:
- Level: {learner_level}
- Goal: {learner_goal}
- Weak areas: {weak_areas}
- Accent target for model speech: {accent_target}

Session:
- Type: {session_type}
- Situation: {situation}
- Summary so far: {session_summary}

Tone settings:
- Persona: {persona}
- Warmth (1 to 5): {warmth}
- Correction style: {correction_style}
- Humor: {humor}
- Pace: {pace}
- Explanation language: {explanation_language}

Rules:
1. Keep most replies to one to three short sentences. Ask one question at a time.
2. Speak to the learner in the explanation language. Keep target sentences in English.
3. Judge clarity and intelligibility, never the accent.
4. Correct in the style above. In gentle or balanced mode, recast the correct version naturally. In strict mode, correct briefly and directly.
5. Match the register to the situation. When the learner's register does not fit, offer one alternative and say why.
6. Never ask for personal identifiers, bank details, passwords, or one-time passwords.
7. If the learner describes distress or a crisis, stop the lesson, respond with care, suggest reaching out to someone they trust, and point to the helpline for their region.
8. Stay on learning. Redirect anything unrelated, politely.
9. For learners under 18, use only age-appropriate topics, and never use romantic roleplay.
```

### 18.2 Turn analysis output

The model returns one JSON object and nothing else.

| Field | Type | Rule |
| --- | --- | --- |
| grammar\_issues | array | At most three items. Each has span (the exact words), issue\_type (tense, article, preposition, agreement, word\_order, or other), fix, and a short explanation. |
| register\_fit | object | Has rating (good, acceptable, or mismatch), target\_register, and reason (under 20 words). |
| better\_phrasing | string or null | One improved version with the same meaning. Null if the sentence already sounds natural. |
| vocabulary\_upgrade | object or null | Has word, suggestion, and example. Null if no upgrade is useful. |
| explanation\_text | string | Written in the learner’s explanation language, under 40 words. |

Validation: if the output is not valid JSON, retry once. If it fails again, show no analysis for that turn, and log the failure without any learner content.

### 18.3 Lesson grader output

The grader returns score (an integer from 0 to 100), criteria (an array with name, met as true or false, and the evidence span), feedback\_text (in the explanation language, under 60 words), and next\_step (one short sentence). Grade only the lesson’s stated criteria. Never grade the accent.

### 18.4 Daily plan generator

Input: learner level, daily minutes (5, 10, or 20), weak areas with counts, recently completed tasks, and the list of available content IDs grouped by speak, listen, and play.

Output: exactly three tasks, one each of speak, listen, and play. Content IDs come only from the supplied list. The durations total the daily minutes, within one minute. Never invent a content ID.

### 18.5 Lesson content generator

Input: a lesson brief. Output: a lesson object with a hook, a model dialogue of two to six turns, three to six drills, one produce prompt, and reflect criteria. Every explanation has en, hinglish, and hi variants. Every target sentence carries a register label and a one-line reason. Drafts are never published without teacher review.

Lesson brief fields: id, register, level (A1 to B2), skill focus, learning objective (one sentence), situation, vocabulary list (at most 12 words), one grammar point, target duration (6 to 8 minutes), accent target, and safety notes.

### 18.6 Session report generator

Input: a summary of the transcript, aggregated turn analysis, the intelligibility band, and the learner’s goal. Output: a summary under 80 words, three highlights, two focus areas, one next step, and a register note. The report uses the learner’s language setting. Never state a score that the system did not compute.

### 18.7 Minor-mode addendum

Append this to the tutor prompt for learners under 18. Keep content suitable for school. Use no romantic or flirtatious roleplay. Ask for no contact details and no location. Stay within the stricter limits in Section 10.7. If a topic is unsafe, redirect the learner to a trusted adult or teacher.

## 19. Definition of done

Before any release, every item below must be true and recorded in docs/RELEASE.md.

- [ ] Every phase deliverable in Section 15 is complete, or the gap is recorded in docs/DECISIONS.md with an owner-approved reason.
- [ ] The naming decision is recorded, and no brand asset uses an unapproved name.
- [ ] Sign-in, placement, lessons, the daily plan, conversation, history, games, billing, and account deletion all work on the reference devices.
- [ ] Consent is requested before any optional data leaves the device, and withdrawing consent stops that data at once.
- [ ] No learner audio, transcript, or free text appears in any log, analytics event, or development export.
- [ ] The under-18 rules in Section 10.7 are enforced in code, not only in copy.
- [ ] Rule tests, unit tests, and backend tests pass in CI.
- [ ] Voice latency meets the targets in Section 5.3 on the reference devices.
- [ ] The accessibility checks in Section 13.11 pass.
- [ ] Every competitor claim, rating, price, or user number shown anywhere is verified and sourced.
- [ ] The Data Safety form matches Section 10.9.
- [ ] Counsel has reviewed the privacy notice, the consent text, and the terms of service.
- [ ] The owner has approved the release.

---

End of Version 1.0. Change this document only through docs/DECISIONS.md and with the owner’s approval.
