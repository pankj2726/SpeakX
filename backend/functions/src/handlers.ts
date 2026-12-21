// SpeakX backend handlers.
//
// Everything here is a pure function of (deps, uid, input) so it can be unit-tested with
// `node --test` without Firebase. `index.ts` wires these to callable Cloud Functions.
//
// The backend serves exactly what the 13 app screens need:
//   getContent            -> Courses, Home, Story, Roleplay, Pronunciation word list
//   getDailyChallenge     -> Practice ("Today's Challenge")
//   analyzePronunciation  -> Pronunciation feedback
//   roleplayFeedback      -> Job Interview Simulator post-session feedback
//   deleteMyAccount       -> Profile > Privacy & Security
//
// Profile and progress live in a single Firestore document (users/{uid}/journals/v1) that the app reads
// and writes directly under firestore.rules, so the app keeps working offline.

export type Json = Record<string, unknown>;

export interface Catalog {
  version: number;
  levels: Array<{ code: string; lessons: Array<Json> } & Json>;
  story: Json;
  roleplay: Json;
  tutor: Json;
  pronunciation: Array<{ word: string; ipa: string; slip: string; noteEn: string; noteHi: string } & Json>;
  challenges: Record<string, ChallengeQuestion[]>;
  prompts: Record<string, string>;
}

export interface ChallengeQuestion {
  id: string;
  kind: string;
  prompt: string;
  options: string[];
  answer: number;
  whyEn: string;
  whyHi: string;
}

export interface LlmClient {
  /** Returns parsed JSON from the model, or throws. `audio` is optional inline audio. */
  generateJson(prompt: string, audio?: { mimeType: string; base64: string }): Promise<unknown>;
  /** Synthesizes spoken audio via Gemini TTS in the requested voice. */
  synthesizeSpeech?(
    text: string,
    voiceName: string,
    slow?: boolean,
  ): Promise<{ mimeType: string; audioBase64: string; model: string }>;
}

/** 4 SpeakX Gemini Live voice coaches: strict gender-matched Gemini voices + English/Hinglish support. */
export const VOICE_COACH_MAP: Record<string, { name: string; gender: "FEMALE" | "MALE"; voice: string; style: string }> = {
  ananya: { name: "Ananya", gender: "FEMALE", voice: "Kore", style: "Casual English & Hinglish" },
  kavya: { name: "Kavya", gender: "FEMALE", voice: "Aoede", style: "English with Fun & Hinglish" },
  arjun: { name: "Arjun", gender: "MALE", voice: "Charon", style: "Formal English & Hinglish" },
  rohan: { name: "Rohan", gender: "MALE", voice: "Puck", style: "Fast & Confident English & Hinglish" },
};

export function resolveCoachVoice(coachId?: unknown, requestedVoice?: unknown): { coachId: string; voice: string; name: string; style: string } {
  const id = typeof coachId === "string" ? coachId.toLowerCase() : "";
  if (id in VOICE_COACH_MAP) {
    const c = VOICE_COACH_MAP[id];
    return { coachId: id, voice: c.voice, name: c.name, style: c.style };
  }
  const v = typeof requestedVoice === "string" ? requestedVoice : "";
  const match = Object.entries(VOICE_COACH_MAP).find(([, c]) => c.voice.toLowerCase() === v.toLowerCase());
  if (match) {
    return { coachId: match[0], voice: match[1].voice, name: match[1].name, style: match[1].style };
  }
  return { coachId: "ananya", voice: "Kore", name: "Ananya", style: VOICE_COACH_MAP.ananya.style };
}

export interface BackendDeps {
  catalog: Catalog;
  /** null when no Gemini key is configured: every AI handler then answers from seeded content. */
  llm: LlmClient | null;
  store: {
    deleteDoc(path: string): Promise<void>;
  };
  auth: {
    deleteUser(uid: string): Promise<void>;
  };
  nowMs: () => number;
}

export class InputError extends Error {}

export const CEFR_LEVELS = ["A1", "A2", "B1", "B2", "C1", "C2"] as const;
export const CHALLENGE_SIZE = 5;
const MAX_AUDIO_BASE64_CHARS = 1_400_000; // ~1 MB of audio: far more than one spoken word.
const MAX_TRANSCRIPT_CHARS = 12_000;

// ---------------------------------------------------------------------------------------------
// Small validation helpers
// ---------------------------------------------------------------------------------------------

function asObject(input: unknown): Json {
  if (input === null || typeof input !== "object" || Array.isArray(input)) {
    throw new InputError("Request body must be an object.");
  }
  return input as Json;
}

function asLevel(value: unknown): string {
  const level = typeof value === "string" ? value.toUpperCase() : "A1";
  return (CEFR_LEVELS as readonly string[]).includes(level) ? level : "A1";
}

function asString(value: unknown, field: string, maxLength: number): string {
  if (typeof value !== "string" || value.trim().length === 0) {
    throw new InputError(`${field} is required.`);
  }
  if (value.length > maxLength) {
    throw new InputError(`${field} is too long.`);
  }
  return value.trim();
}

export function clampScore(value: unknown, fallback: number): number {
  const n = typeof value === "number" && Number.isFinite(value) ? value : fallback;
  return Math.max(0, Math.min(100, Math.round(n)));
}

export function fillPrompt(template: string, values: Record<string, string>): string {
  return template.replace(/\{(\w+)\}/g, (whole, key: string) => (key in values ? values[key] : whole));
}

/** Local calendar day for India (UTC+05:30), used to rotate the daily challenge. */
export function indiaDateKey(nowMs: number): string {
  return new Date(nowMs + 330 * 60_000).toISOString().slice(0, 10);
}

function hashString(text: string): number {
  let h = 2166136261;
  for (let i = 0; i < text.length; i++) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

// ---------------------------------------------------------------------------------------------
// getContent
// ---------------------------------------------------------------------------------------------

/** The catalog the app renders. Prompts stay server-side; answers stay with the questions. */
export function getContent(deps: BackendDeps): Json {
  const { catalog } = deps;
  return {
    version: catalog.version,
    tutor: catalog.tutor,
    levels: catalog.levels,
    story: catalog.story,
    roleplay: catalog.roleplay,
    pronunciation: catalog.pronunciation,
  };
}

// ---------------------------------------------------------------------------------------------
// getDailyChallenge
// ---------------------------------------------------------------------------------------------

export function isValidQuestion(q: unknown): q is Omit<ChallengeQuestion, "id" | "kind"> {
  if (q === null || typeof q !== "object") return false;
  const c = q as Json;
  return (
    typeof c.prompt === "string" && c.prompt.length > 0 && c.prompt.length <= 200 &&
    Array.isArray(c.options) && c.options.length === 3 &&
    c.options.every((o) => typeof o === "string" && o.length > 0 && o.length <= 160) &&
    new Set(c.options as string[]).size === 3 &&
    Number.isInteger(c.answer) && (c.answer as number) >= 0 && (c.answer as number) <= 2 &&
    typeof c.whyEn === "string" && c.whyEn.length > 0 && c.whyEn.length <= 400 &&
    typeof c.whyHi === "string" && c.whyHi.length <= 400
  );
}

/** Deterministic daily pick from the seeded pool: same learner level + same day = same set. */
export function seededChallenge(catalog: Catalog, level: string, dateKey: string): ChallengeQuestion[] {
  const pool = catalog.challenges[level] ?? catalog.challenges.A1;
  const start = hashString(`${level}:${dateKey}`) % pool.length;
  const picked: ChallengeQuestion[] = [];
  for (let i = 0; i < Math.min(CHALLENGE_SIZE, pool.length); i++) {
    picked.push(pool[(start + i) % pool.length]);
  }
  return picked;
}

export async function getDailyChallenge(deps: BackendDeps, _uid: string, input: unknown): Promise<Json> {
  const body = asObject(input ?? {});
  const level = asLevel(body.level);
  const dateKey = indiaDateKey(deps.nowMs());
  const seeded = seededChallenge(deps.catalog, level, dateKey);

  if (deps.llm && body.fresh === true) {
    try {
      const prompt = fillPrompt(deps.catalog.prompts.dailyChallenge, {
        count: String(CHALLENGE_SIZE),
        level,
        avoid: seeded.map((q) => q.options[q.answer]).join(" | "),
      });
      const raw = asObject(await deps.llm.generateJson(prompt));
      const generated = Array.isArray(raw.questions) ? raw.questions.filter(isValidQuestion) : [];
      if (generated.length >= CHALLENGE_SIZE) {
        return {
          level,
          dateKey,
          source: "gemini",
          questions: generated.slice(0, CHALLENGE_SIZE).map((q, i) => ({
            id: `${level.toLowerCase()}-${dateKey}-${i + 1}`,
            kind: "GRAMMAR CHECK",
            prompt: q.prompt,
            options: q.options,
            answer: q.answer,
            whyEn: q.whyEn,
            whyHi: q.whyHi,
          })),
        };
      }
    } catch {
      // Fall through to the seeded set: practice must never be blocked by the model.
    }
  }
  return { level, dateKey, source: "seed", questions: seeded };
}

// ---------------------------------------------------------------------------------------------
// analyzePronunciation
// ---------------------------------------------------------------------------------------------

export function seededPronunciation(catalog: Catalog, word: string): Json {
  const entry = catalog.pronunciation.find((p) => p.word === word) ?? catalog.pronunciation[0];
  return {
    word: entry.word,
    ipa: entry.ipa,
    matchPercent: null,
    heardAs: null,
    commonSlip: entry.slip,
    noteEn: entry.noteEn,
    noteHi: entry.noteHi,
    source: "seed",
  };
}

export async function analyzePronunciation(deps: BackendDeps, _uid: string, input: unknown): Promise<Json> {
  const body = asObject(input);
  const word = asString(body.word, "word", 40).toLowerCase();
  const entry = deps.catalog.pronunciation.find((p) => p.word === word);
  if (!entry) {
    throw new InputError("Unknown practice word.");
  }
  const audio = typeof body.audioBase64 === "string" ? body.audioBase64 : "";
  if (audio.length > MAX_AUDIO_BASE64_CHARS) {
    throw new InputError("Recording is too long.");
  }
  if (audio && ((body.mimeType != null && body.mimeType !== "audio/wav") ||
      audio.length % 4 !== 0 || !/^[A-Za-z0-9+/]+={0,2}$/.test(audio))) {
    throw new InputError("Expected base64 WAV audio.");
  }
  const seeded = seededPronunciation(deps.catalog, word);
  if (!deps.llm || audio.length === 0) {
    return seeded;
  }
  try {
    const prompt = fillPrompt(deps.catalog.prompts.pronunciation, { word: entry.word, ipa: entry.ipa });
    const raw = asObject(
      await deps.llm.generateJson(prompt, {
        mimeType: typeof body.mimeType === "string" ? body.mimeType : "audio/wav",
        base64: audio,
      }),
    );
    if (typeof raw.matchPercent !== "number" || !Number.isFinite(raw.matchPercent)) return seeded;
    const heardAs = typeof raw.heardAs === "string" && raw.heardAs.length > 0 && raw.heardAs.length <= 60
      ? raw.heardAs
      : entry.word;
    return {
      word: entry.word,
      ipa: entry.ipa,
      matchPercent: clampScore(raw.matchPercent, 0),
      heardAs,
      noteEn: typeof raw.noteEn === "string" && raw.noteEn.length > 0 ? raw.noteEn.slice(0, 300) : entry.noteEn,
      noteHi: typeof raw.noteHi === "string" && raw.noteHi.length > 0 ? raw.noteHi.slice(0, 300) : entry.noteHi,
      source: "gemini",
    };
  } catch {
    return seeded;
  }
}

// ---------------------------------------------------------------------------------------------
// roleplayFeedback
// ---------------------------------------------------------------------------------------------

export interface TranscriptTurn {
  speaker: "CANDIDATE" | "INTERVIEWER";
  text: string;
}

function parseTranscript(value: unknown): TranscriptTurn[] {
  if (!Array.isArray(value)) {
    throw new InputError("transcript must be a list.");
  }
  const turns: TranscriptTurn[] = [];
  let total = 0;
  for (const item of value.slice(0, 200)) {
    if (item === null || typeof item !== "object") continue;
    const t = item as Json;
    const text = typeof t.text === "string" ? t.text.trim() : "";
    if (text.length === 0) continue;
    total += text.length;
    if (total > MAX_TRANSCRIPT_CHARS) break;
    turns.push({ speaker: t.speaker === "CANDIDATE" ? "CANDIDATE" : "INTERVIEWER", text });
  }
  return turns;
}

/** Heuristic feedback used when Gemini is unavailable: longer, fuller answers score higher. */
export function seededRoleplayFeedback(turns: TranscriptTurn[]): Json {
  const answers = turns.filter((t) => t.speaker === "CANDIDATE");
  const words = answers.reduce((n, t) => n + t.text.split(/\s+/).filter(Boolean).length, 0);
  const perAnswer = answers.length === 0 ? 0 : words / answers.length;
  const polite = answers.some((t) => /\b(thank|please|glad|happy to|pleasure)\b/i.test(t.text));
  const clarity = answers.length === 0 ? 0 : clampScore(45 + Math.min(perAnswer, 30) * 1.3, 0);
  const tone = answers.length === 0 ? 0 : clampScore(55 + Math.min(answers.length, 6) * 4 + (polite ? 10 : 0), 0);
  return {
    clarity,
    tone,
    summary: answers.length === 0
      ? "We could not hear any answers this time. Try again and speak a little closer to the phone."
      : "Try extending each answer with a specific example. These estimates use answer length and courtesy words.",
    tips: [
      "Start each answer with one clear sentence, then add an example.",
      "Use the past tense when you describe your experience.",
      "End with a short, confident closing line such as “That is why I am a good fit.”",
    ],
    source: "seed",
  };
}

export async function roleplayFeedback(deps: BackendDeps, _uid: string, input: unknown): Promise<Json> {
  const body = asObject(input);
  const turns = parseTranscript(body.transcript);
  const seeded = seededRoleplayFeedback(turns);
  if (!deps.llm || turns.filter((t) => t.speaker === "CANDIDATE").length === 0) {
    return seeded;
  }
  try {
    const transcript = turns.map((t) => `${t.speaker}: ${t.text}`).join("\n");
    const raw = asObject(
      await deps.llm.generateJson(fillPrompt(deps.catalog.prompts.roleplayFeedback, { transcript })),
    );
    const tips = Array.isArray(raw.tips)
      ? raw.tips.filter((t): t is string => typeof t === "string" && t.length > 0).slice(0, 3).map((t) => t.slice(0, 200))
      : [];
    return {
      clarity: clampScore(raw.clarity, seeded.clarity as number),
      tone: clampScore(raw.tone, seeded.tone as number),
      summary: typeof raw.summary === "string" && raw.summary.length > 0
        ? raw.summary.slice(0, 500)
        : seeded.summary,
      tips: tips.length > 0 ? tips : seeded.tips,
      source: "gemini",
    };
  } catch {
    return seeded;
  }
}

// ---------------------------------------------------------------------------------------------
// deleteMyAccount
// ---------------------------------------------------------------------------------------------

export async function synthesizeSpeech(deps: BackendDeps, _uid: string, input: unknown): Promise<Json> {
  const body = asObject(input);
  const text = asString(body.text, "text", 1200);
  const slow = body.slow === true;
  const coach = resolveCoachVoice(body.coachId, body.voiceName);
  if (!deps.llm?.synthesizeSpeech) {
    return { source: "unavailable", voiceName: coach.voice, audioBase64: "", mimeType: "" };
  }
  try {
    const result = await deps.llm.synthesizeSpeech(text, coach.voice, slow);
    return {
      source: "gemini",
      coachId: coach.coachId,
      voiceName: coach.voice,
      model: result.model,
      mimeType: result.mimeType,
      audioBase64: result.audioBase64,
    };
  } catch {
    return { source: "unavailable", voiceName: coach.voice, audioBase64: "", mimeType: "" };
  }
}

export async function liveVoiceTurn(deps: BackendDeps, _uid: string, input: unknown): Promise<Json> {
  const body = asObject(input);
  const coach = resolveCoachVoice(body.coachId, body.voiceName);
  const nickname = typeof body.nickname === "string" && body.nickname.trim() ? body.nickname.trim().slice(0, 40) : "friend";
  const userText = typeof body.text === "string" ? body.text.trim().slice(0, 1000) : "";
  const audio = typeof body.audioBase64 === "string" ? body.audioBase64 : "";
  if (!userText && !audio) {
    throw new InputError("Either audio or text is required.");
  }
  if (!deps.llm) {
    return { source: "seed", coachId: coach.coachId, voiceName: coach.voice, replyText: `Hey ${nickname}, I'm listening! Try telling me more in English or Hinglish.`, audioBase64: "", mimeType: "" };
  }
  const prompt = [
    `You are ${coach.name}, a SpeakX AI English coach (${coach.style}).`,
    `Address the learner naturally as "${nickname}".`,
    `You have built-in English and Hinglish fluency: understand Hindi, Hinglish, and English seamlessly.`,
    `Reply warmly in clear natural English with light helpful Hinglish support when the learner mixes Hindi or hesitates.`,
    `Keep your reply to 1-2 short spoken sentences followed by one simple follow-up question.`,
    userText ? `Learner said: "${userText}"` : "Listen to the attached learner audio carefully and transcribe briefly.",
    `Respond with strict JSON only: {"userTranscript": "short transcript", "replyText": "your spoken reply"}`,
  ].join("\n");

  const raw = asObject(
    await deps.llm.generateJson(
      prompt,
      audio ? { mimeType: typeof body.mimeType === "string" ? body.mimeType : "audio/wav", base64: audio } : undefined,
    ),
  );
  const replyText = typeof raw.replyText === "string" && raw.replyText.trim()
    ? raw.replyText.trim().slice(0, 500)
    : `Nice try, ${nickname}! Tell me one more detail about that.`;
  const userTranscript = typeof raw.userTranscript === "string" ? raw.userTranscript.trim().slice(0, 300) : userText;

  let audioBase64 = "";
  let mimeType = "";
  if (deps.llm.synthesizeSpeech) {
    try {
      const tts = await deps.llm.synthesizeSpeech(replyText, coach.voice, body.slow === true);
      audioBase64 = tts.audioBase64;
      mimeType = tts.mimeType;
    } catch {
      // Return text reply even if audio synthesis briefly fails
    }
  }
  return {
    source: "gemini",
    coachId: coach.coachId,
    voiceName: coach.voice,
    userTranscript,
    replyText,
    mimeType,
    audioBase64,
  };
}

export async function deleteMyAccount(deps: BackendDeps, uid: string): Promise<Json> {
  await deps.store.deleteDoc(`users/${uid}`);
  await deps.auth.deleteUser(uid);
  return { deleted: true };
}
