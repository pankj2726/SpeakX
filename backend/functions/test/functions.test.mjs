import assert from "node:assert/strict";
import test from "node:test";
import {
  analyzeTurn,
  buildSessionReport,
  deleteMyAccount,
  exportMyData,
  generateDailyPlan,
  getCurriculum,
  gradeLesson,
  purgeExpiredMedia,
  recordConsent,
  saveSession,
  scrubDevAnalytics,
  verifyPurchase,
} from "../src/handlers.ts";
import { redactTranscriptText } from "../src/redaction.ts";
import { validateTelemetryEvent } from "../src/taxonomy.ts";

function createFakeDeps(overrides = {}) {
  const docs = new Map();
  const objects = new Map();
  const analyticsRows = new Map();
  const deletedUsers = [];
  const metrics = [];
  let now = 1_750_000_000_000;
  let seq = 0;

  const deps = {
    store: {
      async getDoc(path) {
        return docs.get(path) ?? null;
      },
      async setDoc(path, data) {
        docs.set(path, structuredClone(data));
      },
      async deleteDoc(path) {
        docs.delete(path);
      },
      async listCollection(path) {
        const prefix = `${path}/`;
        const out = [];
        for (const [k, v] of docs.entries()) {
          if (k.startsWith(prefix) && !k.slice(prefix.length).includes("/")) {
            out.push({ id: k.slice(prefix.length), data: structuredClone(v) });
          }
        }
        return out;
      },
      async listAllAnalyticsRows() {
        return Array.from(analyticsRows.entries()).map(([id, data]) => ({
          id,
          data: structuredClone(data),
        }));
      },
      async deleteAnalyticsRow(id) {
        analyticsRows.delete(id);
      },
    },
    storage: {
      async putObject(path, content) {
        objects.set(path, {
          content,
          meta: {
            path,
            createdAtEpochMs: now,
            kind: path.startsWith("dev-transcripts/") ? "dev_media" : "export",
          },
        });
      },
      async listObjects(prefix) {
        return Array.from(objects.values())
          .map((o) => o.meta)
          .filter((m) => m.path.startsWith(prefix));
      },
      async deleteObject(path) {
        objects.delete(path);
      },
      async deletePrefix(prefix) {
        let count = 0;
        for (const key of Array.from(objects.keys())) {
          if (key.startsWith(prefix)) {
            objects.delete(key);
            count++;
          }
        }
        return count;
      },
    },
    auth: {
      async deleteUser(uid) {
        deletedUsers.push(uid);
      },
    },
    playBilling: {
      async verifySubscription({ productId }) {
        return {
          state: "ACTIVE",
          productId,
          expiryTimeEpochMs: now + 30 * 86400_000,
          autoRenewing: true,
        };
      },
    },
    llm: {
      async generateJson() {
        return "{}";
      },
    },
    signedUrls: {
      async createSignedUrl(storagePath) {
        return `https://signed.example/${storagePath}?exp=900`;
      },
    },
    nowMs: () => now,
    newId: () => `id_${++seq}`,
    telemetrySalt: "unit-test-salt",
    onFailureMetric: (metricName, code) => metrics.push({ metricName, code }),
    ...overrides,
  };

  return {
    deps,
    docs,
    objects,
    analyticsRows,
    deletedUsers,
    metrics,
    advanceTime: (ms) => {
      now += ms;
    },
  };
}

test("recordConsent enforces Under-18 minor lock against transcripts and analytics", async () => {
  const { deps, docs } = createFakeDeps();
  const res = await recordConsent(deps, "u_minor", {
    isMinor: true,
    privacyAccepted: true,
    termsAccepted: true,
    storeTranscripts: true,
    analyticsOptIn: true,
    policyVersion: "v1.0",
  });

  assert.equal(res.isMinor, true);
  assert.equal(res.storeTranscripts, false);
  assert.equal(res.analyticsOptIn, false);
  assert.equal(docs.get("users/u_minor")?.storeTranscripts, false);
});

test("saveSession is idempotent and suppresses turn storage for minors", async () => {
  const { deps, docs, objects } = createFakeDeps();
  docs.set("users/u_minor", { isMinor: true, storeTranscripts: false, analyticsOptIn: false });

  const first = await saveSession(deps, "u_minor", {
    clientRequestId: "req_1",
    sessionType: "tutor",
    register: "casual_and_friends",
    durationSeconds: 300,
    turns: [{ speaker: "user", text: "Call me 9876543210", timestampEpochMs: 1000 }],
    storeDevSample: true,
  });
  const dup = await saveSession(deps, "u_minor", {
    clientRequestId: "req_1",
    sessionType: "tutor",
    register: "casual_and_friends",
    durationSeconds: 300,
    turns: [{ speaker: "user", text: "Call me 9876543210", timestampEpochMs: 1000 }],
  });

  assert.equal(first.deduplicated, false);
  assert.equal(first.transcriptsStored, false);
  assert.equal(dup.deduplicated, true);
  assert.equal(docs.has("users/u_minor/sessions/req_1/turns/turn_0"), false);
  assert.equal(objects.size, 0);
});

test("saveSession redacts PII before dev-transcript bucket write for opted-in adults", async () => {
  const { deps, docs, objects } = createFakeDeps();
  docs.set("users/u_adult", { isMinor: false, storeTranscripts: true, analyticsOptIn: true });

  const saved = await saveSession(deps, "u_adult", {
    clientRequestId: "req_2",
    sessionType: "tutor",
    register: "business_and_office",
    durationSeconds: 420,
    turns: [
      {
        speaker: "user",
        text: "Email me at pankaj@example.com or 9876543210 Aadhaar 1234 5678 9012",
        timestampEpochMs: 2000,
      },
    ],
    storeDevSample: true,
  });

  assert.equal(saved.transcriptsStored, true);
  const devFile = Array.from(objects.values())[0];
  assert.ok(devFile);
  assert.equal(devFile.content.includes("pankaj@example.com"), false);
  assert.equal(devFile.content.includes("9876543210"), false);
  assert.equal(devFile.content.includes("1234 5678 9012"), false);
  assert.ok(devFile.content.includes("[REDACTED_EMAIL]"));
});

test("analyzeTurn retries once on malformed JSON and returns null on double failure", async () => {
  let calls = 0;
  const { deps, metrics } = createFakeDeps({
    llm: {
      async generateJson() {
        calls++;
        return calls === 1
          ? "{broken"
          : JSON.stringify({
              grammar_issues: [
                {
                  span: "I did went",
                  issue_type: "tense",
                  fix: "I went",
                  explanation: "Use simple past without 'did'.",
                },
              ],
              register_fit: {
                rating: "good",
                target_register: "casual_and_friends",
                reason: "Friendly tone.",
              },
              better_phrasing: "I went to the market yesterday.",
              vocabulary_upgrade: null,
              explanation_text: "Good clarity; watch past tense.",
            });
      },
    },
  });

  const ok = await analyzeTurn(deps, "u1", {
    utterance: "I did went market",
    register: "casual_and_friends",
    level: "A2",
  });
  assert.equal(ok.parseFailed, false);
  assert.equal(ok.analysis?.grammar_issues.length, 1);

  const failing = createFakeDeps({
    llm: {
      async generateJson() {
        return "not json";
      },
    },
  });
  const failRes = await analyzeTurn(failing.deps, "u1", {
    utterance: "hello",
    register: "casual_and_friends",
    level: "A1",
  });
  assert.equal(failRes.parseFailed, true);
  assert.equal(failRes.analysis, null);
  assert.equal(failing.metrics[0]?.metricName, "llm_schema_failure");
  assert.equal(metrics.length, 0);
});

test("verifyPurchase blocks minors and writes free/plus entitlements cleanly", async () => {
  const { deps, docs } = createFakeDeps();
  docs.set("users/u_minor", { isMinor: true });
  await assert.rejects(
    verifyPurchase(deps, "u_minor", {
      packageName: "com.example.speakx",
      productId: "speakx_plus_monthly",
      purchaseToken: "tok",
    }),
    /minor_purchase_blocked/,
  );

  docs.set("users/u_adult", { isMinor: false });
  const plus = await verifyPurchase(deps, "u_adult", {
    packageName: "com.example.speakx",
    productId: "speakx_plus_monthly",
    purchaseToken: "tok",
  });
  assert.equal(plus.tier, "plus");
  assert.equal(plus.dailyVoiceMinutesCap, 90);
});

test("generateDailyPlan, gradeLesson, buildSessionReport, getCurriculum produce valid contracts", async () => {
  const { deps } = createFakeDeps({
    llm: {
      async generateJson() {
        return JSON.stringify({
          score: 82,
          criteria: [{ name: "Clear greeting", met: true, evidence: "Used polite greeting" }],
          feedback_text: "Clear opening.",
          next_step: "Add one follow-up question.",
        });
      },
    },
  });
  const catalog = [
    { id: "c1", register: "casual_and_friends", level: "A1", title: "Coffee order", scenario: "Cafe" },
    { id: "c2", register: "casual_and_friends", level: "A1", title: "Weekend chat", scenario: "Park" },
  ];
  const curriculum = await getCurriculum(deps, {
    catalog,
    version: "1.0.0",
    register: "casual_and_friends",
    level: "A1",
  });
  assert.equal(curriculum.lessons.length, 2);

  const plan = await generateDailyPlan(deps, "u1", {
    dailyMinutes: 10,
    register: "casual_and_friends",
    level: "A1",
    catalog: curriculum.lessons,
  });
  assert.equal(plan.tasks.length, 3);
  assert.equal(plan.tasks.reduce((s, t) => s + t.durationMinutes, 0), 10);

  const graded = await gradeLesson(deps, "u1", {
    lessonId: "c1",
    register: "casual_and_friends",
    level: "A1",
    learnerResponse: "Hi, could I get a filter coffee please?",
    criteriaList: ["Clear greeting"],
  });
  assert.equal(graded.score, 82);

  const report = await buildSessionReport(deps, "u1", {
    register: "casual_and_friends",
    durationSeconds: 300,
    turns: [{ speaker: "user", text: "Hi, could I get a coffee please?", timestampEpochMs: 1 }],
  });
  assert.equal(report.highlights.length, 3);
  assert.equal(report.focusAreas.length, 2);
});

test("exportMyData and deleteMyAccount execute complete export and full deletion", async () => {
  const { deps, docs, deletedUsers } = createFakeDeps();
  docs.set("users/u1", { isMinor: false, storeTranscripts: true, cefrLevel: "A2" });
  await saveSession(deps, "u1", {
    clientRequestId: "s1",
    sessionType: "tutor",
    register: "interview",
    durationSeconds: 240,
    turns: [{ speaker: "user", text: "Hello team", timestampEpochMs: 1 }],
  });

  const exported = await exportMyData(deps, "u1");
  assert.ok(exported.jsonPayload.includes("interview"));
  assert.ok(exported.pdfDocument.includes("SpeakX Personal Data Export"));
  assert.ok(exported.jsonSignedUrl.startsWith("https://signed.example/"));

  const deleted = await deleteMyAccount(deps, "u1");
  assert.equal(deleted.authDeleted, true);
  assert.ok(deleted.deletedDocs >= 3);
  assert.equal(docs.has("users/u1"), false);
  assert.deepEqual(deletedUsers, ["u1"]);
});

test("scrubDevAnalytics and purgeExpiredMedia enforce 30d/90d/365d retention rules", async () => {
  const { deps, analyticsRows, objects, advanceTime } = createFakeDeps();
  const now = deps.nowMs();
  analyticsRows.set("good_row", {
    name: "session_started",
    params: { session_type: "tutor", length_bucket: "5m" },
    analyticsOptIn: true,
    isMinor: false,
    createdAtEpochMs: now - 5 * 86400_000,
  });
  analyticsRows.set("bad_pii_row", {
    name: "session_started",
    params: { session_type: "pankaj@example.com" },
    analyticsOptIn: true,
    isMinor: false,
    createdAtEpochMs: now - 1000,
  });
  analyticsRows.set("expired_row", {
    name: "session_started",
    params: { session_type: "tutor" },
    analyticsOptIn: true,
    isMinor: false,
    createdAtEpochMs: now - 95 * 86400_000,
  });

  const scrub = await scrubDevAnalytics(deps);
  assert.equal(scrub.kept, 1);
  assert.equal(scrub.rejected, 1);
  assert.equal(scrub.expired, 1);

  await deps.storage.putObject("dev-transcripts/sx_1/a.json", "{}", "application/json");
  advanceTime(31 * 86400_000);
  const purged = await purgeExpiredMedia(deps);
  assert.equal(purged.deletedCount, 1);
  assert.equal(objects.size, 0);

  // Taxonomy & redaction unit sanity
  assert.equal(redactTranscriptText("My PAN is ABCDE1234F").includes("[REDACTED_ID]"), true);
  const minorCheck = validateTelemetryEvent({
    name: "session_started",
    params: { session_type: "tutor" },
    analyticsOptIn: true,
    isMinor: true,
  });
  assert.equal(minorCheck.allowed, false);
});

test("createPlayBillingVerifier and createVertexGeminiJsonClient map Google APIs accurately", async () => {
  const {
    createPlayBillingVerifier,
    createVertexGeminiJsonClient,
    resolveBackendGeminiModel,
  } = await import("../src/adapters.ts");

  assert.equal(resolveBackendGeminiModel("gemini-3.5-flash-lite"), "gemini-3.5-flash-lite");
  assert.equal(resolveBackendGeminiModel("unknown-model"), "gemini-4-hydrogen");

  const verifier = createPlayBillingVerifier({
    getAccessToken: async () => "play-tok",
    fetchFn: async (url) => {
      assert.ok(url.includes("androidpublisher.googleapis.com"));
      return {
        ok: true,
        status: 200,
        text: async () => "",
        json: async () => ({
          subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
          lineItems: [
            {
              productId: "speakx_plus_monthly",
              expiryTime: "2027-01-01T00:00:00Z",
              autoRenewingPlan: { autoRenewEnabled: true },
            },
          ],
        }),
      };
    },
  });

  const sub = await verifier.verifySubscription({
    uid: "u1",
    packageName: "com.example.speakx",
    productId: "speakx_plus_monthly",
    purchaseToken: "tok_123",
  });
  assert.equal(sub.state, "ACTIVE");
  assert.equal(sub.autoRenewing, true);

  const llm = createVertexGeminiJsonClient({
    projectId: "speakx-prod",
    getAccessToken: async () => "vertex-tok",
    fetchFn: async (url, init) => {
      assert.ok(url.includes("gemini-4-argon:generateContent"));
      assert.equal(init?.method, "POST");
      return {
        ok: true,
        status: 200,
        text: async () => "",
        json: async () => ({
          candidates: [{ content: { parts: [{ text: "{\"score\":95}" }] } }],
        }),
      };
    },
  });

  const jsonOut = await llm.generateJson("lesson-grader-v1", {
    preferredAiModel: "gemini-4-argon",
  });
  assert.equal(jsonOut, "{\"score\":95}");
});
