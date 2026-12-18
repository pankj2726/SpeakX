import { hashPseudonymousId, redactTranscriptText } from "./redaction.ts";
import { cutoffEpochMs, isExpired, RETENTION_DAYS } from "./retention.ts";
import { type AnalyticsEventInput, validateTelemetryEvent } from "./taxonomy.ts";

export interface StoredDoc {
  id: string;
  data: Record<string, unknown>;
}

export interface StorageObjectMeta {
  path: string;
  createdAtEpochMs: number;
  kind: "learner_audio" | "dev_media" | "production_transcript" | "export";
}

export interface BackendStore {
  getDoc(path: string): Promise<Record<string, unknown> | null>;
  setDoc(path: string, data: Record<string, unknown>): Promise<void>;
  deleteDoc(path: string): Promise<void>;
  listCollection(path: string): Promise<StoredDoc[]>;
  listExpiredAnalyticsRows?(cutoffMs: number): Promise<StoredDoc[]>;
  listAllAnalyticsRows?(): Promise<StoredDoc[]>;
  deleteAnalyticsRow?(id: string): Promise<void>;
}

export interface StorageAdapter {
  putObject(path: string, content: string, contentType: string): Promise<void>;
  listObjects(prefix: string): Promise<StorageObjectMeta[]>;
  deleteObject(path: string): Promise<void>;
  deletePrefix(prefix: string): Promise<number>;
}

export interface AuthAdminAdapter {
  deleteUser(uid: string): Promise<void>;
}

export type PlaySubscriptionState =
  | "ACTIVE"
  | "GRACE_PERIOD"
  | "ON_HOLD"
  | "PAUSED"
  | "CANCELED"
  | "REVOKED"
  | "EXPIRED"
  | "PENDING";

export interface PlayVerificationResult {
  state: PlaySubscriptionState;
  productId: string;
  expiryTimeEpochMs: number;
  autoRenewing: boolean;
}

export interface PlayBillingVerifier {
  verifySubscription(input: {
    uid: string;
    packageName: string;
    productId: string;
    purchaseToken: string;
  }): Promise<PlayVerificationResult>;
}

export interface LlmJsonClient {
  generateJson(promptName: string, payload: Record<string, unknown>): Promise<string>;
}

export interface SignedUrlProvider {
  createSignedUrl(storagePath: string, expiresInSeconds: number): Promise<string>;
}

export interface BackendDeps {
  store: BackendStore;
  storage: StorageAdapter;
  auth: AuthAdminAdapter;
  playBilling: PlayBillingVerifier;
  llm: LlmJsonClient;
  signedUrls: SignedUrlProvider;
  nowMs: () => number;
  newId: () => string;
  telemetrySalt: string;
  onFailureMetric?: (metricName: string, code: string) => void;
}

export interface LessonBriefSummary {
  id: string;
  register: string;
  level: string;
  title: string;
  scenario: string;
  version?: string;
}

export interface DailyPlanInput {
  dailyMinutes: 5 | 10 | 20;
  register: string;
  level: string;
  catalog: LessonBriefSummary[];
  recommendedGameId?: string;
}

export interface DailyPlanTask {
  id: string;
  slotType: "speak" | "listen" | "play";
  title: string;
  contentId: string;
  durationMinutes: number;
  completed: boolean;
}

export interface DailyPlanOutput {
  planId: string;
  dailyMinutes: number;
  tasks: DailyPlanTask[];
}

function allocateDurations(dailyMinutes: 5 | 10 | 20): [number, number, number] {
  if (dailyMinutes === 5) return [2, 2, 1];
  if (dailyMinutes === 10) return [4, 3, 3];
  return [8, 6, 6];
}

export async function generateDailyPlan(
  deps: BackendDeps,
  uid: string,
  input: DailyPlanInput,
): Promise<DailyPlanOutput> {
  if (!uid) throw new Error("unauthenticated");
  const validCatalog = input.catalog.filter(
    (item) => item.id && item.register === input.register && item.level === input.level,
  );
  const fallbackPool = validCatalog.length > 0 ? validCatalog : input.catalog;
  if (fallbackPool.length === 0) {
    throw new Error("empty_curriculum_catalog");
  }

  const speakBrief = fallbackPool[0];
  const listenBrief = fallbackPool[Math.min(1, fallbackPool.length - 1)];
  const gameId = input.recommendedGameId && input.recommendedGameId.trim().length > 0
    ? input.recommendedGameId
    : "word_builder";

  const [dSpeak, dListen, dPlay] = allocateDurations(input.dailyMinutes);
  const planId = `plan_${deps.nowMs()}`;
  const tasks: DailyPlanTask[] = [
    {
      id: `${planId}_speak`,
      slotType: "speak",
      title: speakBrief.title,
      contentId: speakBrief.id,
      durationMinutes: dSpeak,
      completed: false,
    },
    {
      id: `${planId}_listen`,
      slotType: "listen",
      title: `Shadow & Listen: ${listenBrief.title}`,
      contentId: listenBrief.id,
      durationMinutes: dListen,
      completed: false,
    },
    {
      id: `${planId}_play`,
      slotType: "play",
      title: `Practice Drill (${input.register})`,
      contentId: gameId,
      durationMinutes: dPlay,
      completed: false,
    },
  ];

  await deps.store.setDoc(`users/${uid}/dailyTasks/${planId}`, {
    planId,
    dailyMinutes: input.dailyMinutes,
    tasks,
    createdAtEpochMs: deps.nowMs(),
  });

  return { planId, dailyMinutes: input.dailyMinutes, tasks };
}

export interface GradeLessonOutput {
  score: number;
  criteria: Array<{ name: string; met: boolean; evidence: string }>;
  feedback_text: string;
  next_step: string;
}

function isValidGradeOutput(val: unknown): val is GradeLessonOutput {
  if (!val || typeof val !== "object") return false;
  const obj = val as Record<string, unknown>;
  if (typeof obj.score !== "number" || !Number.isInteger(obj.score) || obj.score < 0 || obj.score > 100) {
    return false;
  }
  if (!Array.isArray(obj.criteria) || obj.criteria.length === 0) return false;
  for (const c of obj.criteria) {
    if (!c || typeof c !== "object") return false;
    const item = c as Record<string, unknown>;
    if (typeof item.name !== "string" || typeof item.met !== "boolean" || typeof item.evidence !== "string") {
      return false;
    }
  }
  return typeof obj.feedback_text === "string" && typeof obj.next_step === "string";
}

export async function gradeLesson(
  deps: BackendDeps,
  uid: string,
  input: {
    lessonId: string;
    register: string;
    level: string;
    learnerResponse: string;
    criteriaList: string[];
  },
): Promise<GradeLessonOutput> {
  if (!uid) throw new Error("unauthenticated");
  for (let attempt = 0; attempt < 2; attempt++) {
    const raw = await deps.llm.generateJson("lesson-grader-v1", input);
    try {
      const parsed: unknown = JSON.parse(raw);
      if (isValidGradeOutput(parsed)) {
        return parsed;
      }
    } catch {
      // retry once per Section 11.4
    }
  }
  deps.onFailureMetric?.("llm_schema_failure", "lesson_grader");
  throw new Error("lesson_grader_invalid_json");
}

export interface TurnAnalysisOutput {
  grammar_issues: Array<{
    span: string;
    issue_type: "tense" | "article" | "preposition" | "agreement" | "word_order" | "other";
    fix: string;
    explanation: string;
  }>;
  register_fit: {
    rating: "good" | "acceptable" | "mismatch";
    target_register: string;
    reason: string;
  };
  better_phrasing: string | null;
  vocabulary_upgrade: { word: string; suggestion: string; example: string } | null;
  explanation_text: string;
}

const VALID_ISSUE_TYPES = new Set([
  "tense",
  "article",
  "preposition",
  "agreement",
  "word_order",
  "other",
]);
const VALID_REGISTER_RATINGS = new Set(["good", "acceptable", "mismatch"]);

function isValidTurnAnalysis(val: unknown): val is TurnAnalysisOutput {
  if (!val || typeof val !== "object") return false;
  const obj = val as Record<string, unknown>;
  if (!Array.isArray(obj.grammar_issues) || obj.grammar_issues.length > 3) return false;
  for (const issue of obj.grammar_issues) {
    if (!issue || typeof issue !== "object") return false;
    const item = issue as Record<string, unknown>;
    if (
      typeof item.span !== "string" ||
      typeof item.issue_type !== "string" ||
      !VALID_ISSUE_TYPES.has(item.issue_type) ||
      typeof item.fix !== "string" ||
      typeof item.explanation !== "string"
    ) {
      return false;
    }
  }
  if (!obj.register_fit || typeof obj.register_fit !== "object") return false;
  const rf = obj.register_fit as Record<string, unknown>;
  if (
    typeof rf.rating !== "string" ||
    !VALID_REGISTER_RATINGS.has(rf.rating) ||
    typeof rf.target_register !== "string" ||
    typeof rf.reason !== "string"
  ) {
    return false;
  }
  if (obj.better_phrasing !== null && typeof obj.better_phrasing !== "string") return false;
  if (obj.vocabulary_upgrade !== null) {
    if (typeof obj.vocabulary_upgrade !== "object") return false;
    const vu = obj.vocabulary_upgrade as Record<string, unknown>;
    if (
      typeof vu.word !== "string" ||
      typeof vu.suggestion !== "string" ||
      typeof vu.example !== "string"
    ) {
      return false;
    }
  }
  return typeof obj.explanation_text === "string";
}

export async function analyzeTurn(
  deps: BackendDeps,
  uid: string,
  input: { utterance: string; register: string; level: string },
): Promise<{ analysis: TurnAnalysisOutput | null; parseFailed: boolean }> {
  if (!uid) throw new Error("unauthenticated");
  for (let attempt = 0; attempt < 2; attempt++) {
    const raw = await deps.llm.generateJson("turn-analysis-v1", input);
    try {
      const parsed: unknown = JSON.parse(raw);
      if (isValidTurnAnalysis(parsed)) {
        return { analysis: parsed, parseFailed: false };
      }
    } catch {
      // Retry once, then fall back cleanly with zero learner text logged
    }
  }
  deps.onFailureMetric?.("llm_schema_failure", "turn_analysis");
  return { analysis: null, parseFailed: true };
}

export interface SessionTurnInput {
  speaker: "user" | "tutor";
  text: string;
  timestampEpochMs: number;
}

export interface SaveSessionInput {
  clientRequestId: string;
  sessionType: string;
  register: string;
  durationSeconds: number;
  turns: SessionTurnInput[];
  storeDevSample?: boolean;
}

export async function saveSession(
  deps: BackendDeps,
  uid: string,
  input: SaveSessionInput,
): Promise<{ sessionId: string; deduplicated: boolean; transcriptsStored: boolean }> {
  if (!uid) throw new Error("unauthenticated");
  if (!input.clientRequestId) throw new Error("missing_client_request_id");

  const sessionPath = `users/${uid}/sessions/${input.clientRequestId}`;
  const existing = await deps.store.getDoc(sessionPath);
  if (existing) {
    return {
      sessionId: input.clientRequestId,
      deduplicated: true,
      transcriptsStored: Boolean(existing.transcriptsStored),
    };
  }

  const profile = await deps.store.getDoc(`users/${uid}`);
  const isMinor = Boolean(profile?.isMinor);
  const storeTranscriptsConsent = Boolean(profile?.storeTranscripts);
  const analyticsOptIn = Boolean(profile?.analyticsOptIn);
  const allowTranscripts = !isMinor && storeTranscriptsConsent;

  const sessionDoc: Record<string, unknown> = {
    id: input.clientRequestId,
    sessionType: input.sessionType,
    register: input.register,
    durationSeconds: Math.max(0, Math.round(input.durationSeconds)),
    turnCount: input.turns.length,
    transcriptsStored: allowTranscripts,
    createdAtEpochMs: deps.nowMs(),
  };

  await deps.store.setDoc(sessionPath, sessionDoc);

  if (allowTranscripts) {
    for (let i = 0; i < input.turns.length; i++) {
      const turn = input.turns[i];
      await deps.store.setDoc(`${sessionPath}/turns/turn_${i}`, {
        index: i,
        speaker: turn.speaker,
        text: turn.text,
        timestampEpochMs: turn.timestampEpochMs,
      });
    }
    if (input.storeDevSample && analyticsOptIn) {
      const redacted = input.turns.map((t) => ({
        speaker: t.speaker,
        text: redactTranscriptText(t.text),
      }));
      const pseudoId = hashPseudonymousId(uid, deps.telemetrySalt);
      await deps.storage.putObject(
        `dev-transcripts/${pseudoId}/${input.clientRequestId}.json`,
        JSON.stringify({ pseudoId, register: input.register, turns: redacted }),
        "application/json",
      );
    }
  }

  return {
    sessionId: input.clientRequestId,
    deduplicated: false,
    transcriptsStored: allowTranscripts,
  };
}

export interface SessionReportOutput {
  summary: string;
  highlights: string[];
  focusAreas: string[];
  nextStep: string;
  registerNote: string;
}

export async function buildSessionReport(
  deps: BackendDeps,
  uid: string,
  input: {
    register: string;
    durationSeconds: number;
    turns: SessionTurnInput[];
  },
): Promise<SessionReportOutput> {
  if (!uid) throw new Error("unauthenticated");
  const userTurns = input.turns.filter((t) => t.speaker === "user");
  const avgWords = userTurns.length === 0
    ? 0
    : Math.round(
        userTurns.reduce((sum, t) => sum + t.text.trim().split(/\s+/).filter(Boolean).length, 0) /
          userTurns.length,
      );

  const minutes = Math.max(1, Math.round(input.durationSeconds / 60));
  const summary =
    userTurns.length === 0
      ? `Completed a ${minutes}-minute ${input.register} check-in. Speak at least two short turns next session so SpeakX can track turn length and phrasing.`
      : `Completed ${userTurns.length} speaking turns across ${minutes} minute(s) in ${input.register} mode, averaging ${avgWords} words per turn.`;

  const trimmedSummary = summary.split(/\s+/).slice(0, 80).join(" ");
  const highlights = [
    `Spoke ${userTurns.length} turn(s) in ${input.register} register.`,
    `Average turn length: ${avgWords} word(s).`,
    `Session duration: ${minutes} minute(s).`,
  ];
  const focusAreas = [
    avgWords < 8
      ? "Extend answers by adding one reason or example per turn."
      : "Keep turns concise and pause cleanly between clauses.",
    `Match vocabulary and greeting tone to ${input.register} situations.`,
  ];

  await deps.store.setDoc(`users/${uid}/feedback/${deps.newId()}`, {
    summary: trimmedSummary,
    highlights,
    focusAreas,
    nextStep: `Practice one 5-minute ${input.register} follow-up prompt tomorrow.`,
    registerNote: `Active register target: ${input.register}.`,
    createdAtEpochMs: deps.nowMs(),
  });

  return {
    summary: trimmedSummary,
    highlights,
    focusAreas,
    nextStep: `Practice one 5-minute ${input.register} follow-up prompt tomorrow.`,
    registerNote: `Active register target: ${input.register}.`,
  };
}

function fnv1aChecksum(text: string): string {
  let h = 2166136261;
  for (let i = 0; i < text.length; i++) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0).toString(16).padStart(8, "0");
}

export async function getCurriculum(
  _deps: BackendDeps,
  input: {
    catalog: LessonBriefSummary[];
    version: string;
    register?: string;
    level?: string;
  },
): Promise<{
  version: string;
  checksum: string;
  lessons: LessonBriefSummary[];
}> {
  const lessons = input.catalog.filter((item) => {
    if (input.register && item.register !== input.register) return false;
    if (input.level && item.level !== input.level) return false;
    return true;
  });
  const checksum = fnv1aChecksum(JSON.stringify({ version: input.version, lessons }));
  return { version: input.version, checksum, lessons };
}

export interface RecordConsentInput {
  isMinor: boolean;
  privacyAccepted: boolean;
  termsAccepted: boolean;
  storeTranscripts: boolean;
  analyticsOptIn: boolean;
  policyVersion: string;
}

export async function recordConsent(
  deps: BackendDeps,
  uid: string,
  input: RecordConsentInput,
): Promise<{
  consentId: string;
  isMinor: boolean;
  storeTranscripts: boolean;
  analyticsOptIn: boolean;
}> {
  if (!uid) throw new Error("unauthenticated");
  if (!input.privacyAccepted || !input.termsAccepted) {
    throw new Error("privacy_and_terms_required");
  }

  // Minor protection lock (Section 9.1): cannot opt in to transcripts or analytics
  const enforcedStoreTranscripts = input.isMinor ? false : input.storeTranscripts;
  const enforcedAnalyticsOptIn = input.isMinor ? false : input.analyticsOptIn;
  const consentId = `consent_${deps.nowMs()}_${deps.newId()}`;

  await deps.store.setDoc(`users/${uid}/consents/${consentId}`, {
    consentId,
    isMinor: input.isMinor,
    privacyAccepted: true,
    termsAccepted: true,
    storeTranscripts: enforcedStoreTranscripts,
    analyticsOptIn: enforcedAnalyticsOptIn,
    policyVersion: input.policyVersion,
    recordedAtEpochMs: deps.nowMs(),
  });

  const existingProfile = (await deps.store.getDoc(`users/${uid}`)) ?? {};
  await deps.store.setDoc(`users/${uid}`, {
    ...existingProfile,
    isMinor: input.isMinor,
    storeTranscripts: enforcedStoreTranscripts,
    analyticsOptIn: enforcedAnalyticsOptIn,
    updatedAtEpochMs: deps.nowMs(),
  });

  return {
    consentId,
    isMinor: input.isMinor,
    storeTranscripts: enforcedStoreTranscripts,
    analyticsOptIn: enforcedAnalyticsOptIn,
  };
}

export interface VerifyPurchaseInput {
  packageName: string;
  productId: string;
  purchaseToken: string;
}

export interface UserEntitlementDoc {
  tier: "free" | "plus";
  status: PlaySubscriptionState | "FREE";
  dailyVoiceMinutesCap: number;
  productId: string;
  expiryTimeEpochMs: number;
  autoRenewing: boolean;
  updatedAtEpochMs: number;
}

export async function verifyPurchase(
  deps: BackendDeps,
  uid: string,
  input: VerifyPurchaseInput,
): Promise<UserEntitlementDoc> {
  if (!uid) throw new Error("unauthenticated");
  const profile = await deps.store.getDoc(`users/${uid}`);
  if (Boolean(profile?.isMinor)) {
    throw new Error("minor_purchase_blocked");
  }

  const verification = await deps.playBilling.verifySubscription({
    uid,
    packageName: input.packageName,
    productId: input.productId,
    purchaseToken: input.purchaseToken,
  });

  const isEntitled =
    verification.state === "ACTIVE" || verification.state === "GRACE_PERIOD";

  const entitlement: UserEntitlementDoc = {
    tier: isEntitled ? "plus" : "free",
    status: verification.state,
    dailyVoiceMinutesCap: isEntitled ? 90 : 15,
    productId: verification.productId,
    expiryTimeEpochMs: verification.expiryTimeEpochMs,
    autoRenewing: verification.autoRenewing,
    updatedAtEpochMs: deps.nowMs(),
  };

  await deps.store.setDoc(`users/${uid}/entitlements/current`, { ...entitlement });
  return entitlement;
}

const EXPORT_SUBCOLLECTIONS = [
  "consents",
  "progress",
  "chapterProgress",
  "savedWords",
  "dailyTasks",
  "sessions",
  "feedback",
  "srsCards",
  "entitlements",
] as const;

export async function exportMyData(
  deps: BackendDeps,
  uid: string,
): Promise<{
  jsonPayload: string;
  pdfDocument: string;
  jsonSignedUrl: string;
  pdfSignedUrl: string;
}> {
  if (!uid) throw new Error("unauthenticated");

  const profile = await deps.store.getDoc(`users/${uid}`);
  const collections: Record<string, StoredDoc[]> = {};
  for (const sub of EXPORT_SUBCOLLECTIONS) {
    collections[sub] = await deps.store.listCollection(`users/${uid}/${sub}`);
  }

  const sessionTurns: Record<string, StoredDoc[]> = {};
  for (const session of collections.sessions ?? []) {
    sessionTurns[session.id] = await deps.store.listCollection(
      `users/${uid}/sessions/${session.id}/turns`,
    );
  }

  const bundle = {
    exportedAtEpochMs: deps.nowMs(),
    uid,
    profile,
    collections,
    sessionTurns,
  };
  const jsonPayload = JSON.stringify(bundle, null, 2);

  const lines: string[] = [
    "SpeakX Personal Data Export",
    `Exported At (UTC ms): ${bundle.exportedAtEpochMs}`,
    `User ID: ${uid}`,
    `CEFR Level: ${String(profile?.cefrLevel ?? "Unknown")}`,
    `Minor Lock Active: ${Boolean(profile?.isMinor)}`,
    `Consents Recorded: ${(collections.consents ?? []).length}`,
    `Sessions Recorded: ${(collections.sessions ?? []).length}`,
    `Saved Words: ${(collections.savedWords ?? []).length}`,
    `SRS Cards: ${(collections.srsCards ?? []).length}`,
  ];
  const pdfDocument = lines.join("\n");

  const exportId = deps.newId();
  const jsonPath = `users/${uid}/exports/${exportId}.json`;
  const pdfPath = `users/${uid}/exports/${exportId}.txt`;
  await deps.storage.putObject(jsonPath, jsonPayload, "application/json");
  await deps.storage.putObject(pdfPath, pdfDocument, "text/plain");

  const [jsonSignedUrl, pdfSignedUrl] = await Promise.all([
    deps.signedUrls.createSignedUrl(jsonPath, 900),
    deps.signedUrls.createSignedUrl(pdfPath, 900),
  ]);

  return { jsonPayload, pdfDocument, jsonSignedUrl, pdfSignedUrl };
}

export async function deleteMyAccount(
  deps: BackendDeps,
  uid: string,
): Promise<{ deletedDocs: number; deletedObjects: number; authDeleted: boolean }> {
  if (!uid) throw new Error("unauthenticated");
  let deletedDocs = 0;

  const sessions = await deps.store.listCollection(`users/${uid}/sessions`);
  for (const session of sessions) {
    const turns = await deps.store.listCollection(`users/${uid}/sessions/${session.id}/turns`);
    for (const turn of turns) {
      await deps.store.deleteDoc(`users/${uid}/sessions/${session.id}/turns/${turn.id}`);
      deletedDocs++;
    }
  }

  for (const sub of EXPORT_SUBCOLLECTIONS) {
    const docs = await deps.store.listCollection(`users/${uid}/${sub}`);
    for (const doc of docs) {
      await deps.store.deleteDoc(`users/${uid}/${sub}/${doc.id}`);
      deletedDocs++;
    }
  }

  const rootDoc = await deps.store.getDoc(`users/${uid}`);
  if (rootDoc) {
    await deps.store.deleteDoc(`users/${uid}`);
    deletedDocs++;
  }

  const deletedObjects = await deps.storage.deletePrefix(`users/${uid}/`);
  await deps.auth.deleteUser(uid);

  return { deletedDocs, deletedObjects, authDeleted: true };
}

export async function scrubDevAnalytics(
  deps: BackendDeps,
): Promise<{ kept: number; rejected: number; expired: number }> {
  const now = deps.nowMs();
  const cutoff = cutoffEpochMs(now, RETENTION_DAYS.devBigQueryAnalytics);
  const rows = (await deps.store.listAllAnalyticsRows?.()) ?? [];

  let kept = 0;
  let rejected = 0;
  let expired = 0;

  for (const row of rows) {
    const createdAt = Number(row.data.createdAtEpochMs ?? now);
    if (isExpired(createdAt, now, RETENTION_DAYS.devBigQueryAnalytics) || createdAt <= cutoff) {
      await deps.store.deleteAnalyticsRow?.(row.id);
      expired++;
      continue;
    }

    const candidate: AnalyticsEventInput = {
      name: String(row.data.name ?? ""),
      params: (row.data.params as Record<string, string | number | boolean>) ?? {},
      analyticsOptIn: Boolean(row.data.analyticsOptIn ?? false),
      isMinor: Boolean(row.data.isMinor ?? false),
    };
    const check = validateTelemetryEvent(candidate);
    if (!check.allowed) {
      await deps.store.deleteAnalyticsRow?.(row.id);
      rejected++;
    } else {
      kept++;
    }
  }

  return { kept, rejected, expired };
}

export async function purgeExpiredMedia(
  deps: BackendDeps,
): Promise<{ deletedCount: number }> {
  const now = deps.nowMs();
  const objects = await deps.storage.listObjects("");
  let deletedCount = 0;

  for (const obj of objects) {
    const limitDays =
      obj.kind === "production_transcript"
        ? RETENTION_DAYS.productionTranscripts
        : obj.kind === "learner_audio"
          ? RETENTION_DAYS.learnerAudio
          : obj.kind === "dev_media"
            ? RETENTION_DAYS.devTranscriptsAndAudio
            : 1; // temporary exports expire after 1 day

    if (isExpired(obj.createdAtEpochMs, now, limitDays)) {
      await deps.storage.deleteObject(obj.path);
      deletedCount++;
    }
  }

  return { deletedCount };
}
