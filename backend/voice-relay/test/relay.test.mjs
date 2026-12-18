import assert from "node:assert/strict";
import test from "node:test";
import {
  authorizeRelayHandshake,
  checkSessionLimits,
  FREE_DAILY_VOICE_SECONDS,
  handleBargeIn,
  PLUS_DAILY_VOICE_SECONDS,
  recordStageLatency,
  SILENCE_TIMEOUT_MS,
} from "../src/sessionGuard.ts";
import {
  createFirebaseRelayAuthVerifier,
  createRelayServer,
} from "../src/server.ts";

function createTestDeps(initialUsedSeconds = 0, tier = "free") {
  let now = 1_750_000_000_000;
  const used = new Map([["u1:2025-06-15", initialUsedSeconds]]);
  const metrics = [];

  const deps = {
    auth: {
      async verifyAuthAndAppCheck({ idToken, appCheckToken }) {
        if (idToken === "good-id" && appCheckToken === "good-app") {
          return { uid: "u1", isMinor: false, tier };
        }
        return null;
      },
    },
    quota: {
      async getUsedSecondsToday(uid, dateKey) {
        return used.get(`${uid}:${dateKey}`) ?? 0;
      },
      async addUsedSecondsToday(uid, dateKey, delta) {
        const next = (used.get(`${uid}:${dateKey}`) ?? 0) + delta;
        used.set(`${uid}:${dateKey}`, next);
        return next;
      },
    },
    nowMs: () => now,
    emitMetric: (e) => metrics.push(e),
  };

  return {
    deps,
    metrics,
    advanceMs: (ms) => {
      now += ms;
    },
  };
}

test("authorizeRelayHandshake rejects missing or invalid App Check and Auth tokens", async () => {
  const { deps } = createTestDeps();
  const missing = await authorizeRelayHandshake(deps, {
    authorization: "Bearer good-id",
    dateKey: "2025-06-15",
    sessionId: "s1",
  });
  assert.equal(missing.ok, false);
  if (!missing.ok) assert.equal(missing.status, 401);

  const bad = await authorizeRelayHandshake(deps, {
    authorization: "Bearer bad",
    appCheck: "bad",
    dateKey: "2025-06-15",
    sessionId: "s1",
  });
  assert.equal(bad.ok, false);
  if (!bad.ok) assert.equal(bad.status, 403);
});

test("authorizeRelayHandshake enforces free 15m and Plus 90m daily caps", async () => {
  const exhaustedFree = createTestDeps(FREE_DAILY_VOICE_SECONDS, "free");
  const blocked = await authorizeRelayHandshake(exhaustedFree.deps, {
    authorization: "Bearer good-id",
    appCheck: "good-app",
    dateKey: "2025-06-15",
    sessionId: "s2",
  });
  assert.equal(blocked.ok, false);
  if (!blocked.ok) assert.equal(blocked.status, 429);

  const plusWithRoom = createTestDeps(FREE_DAILY_VOICE_SECONDS, "plus");
  const allowed = await authorizeRelayHandshake(plusWithRoom.deps, {
    authorization: "Bearer good-id",
    appCheck: "good-app",
    dateKey: "2025-06-15",
    sessionId: "s3",
  });
  assert.equal(allowed.ok, true);
  if (allowed.ok) assert.equal(allowed.session.dailyCapSeconds, PLUS_DAILY_VOICE_SECONDS);
});

test("60-second silence watchdog terminates idle sessions and handleBargeIn interrupts TTS", async () => {
  const { deps, advanceMs } = createTestDeps(0, "free");
  const res = await authorizeRelayHandshake(deps, {
    authorization: "Bearer good-id",
    appCheck: "good-app",
    dateKey: "2025-06-15",
    sessionId: "s4",
  });
  assert.equal(res.ok, true);
  if (!res.ok) return;

  res.session.ttsStreaming = true;
  const barge = handleBargeIn(deps, res.session);
  assert.equal(barge.interrupted, true);
  assert.equal(res.session.ttsStreaming, false);

  advanceMs(SILENCE_TIMEOUT_MS);
  const status = checkSessionLimits(deps, res.session);
  assert.equal(status.active, false);
  assert.equal(status.closeReason, "silence_timeout");
});

test("recordStageLatency emits PII-free stage buckets only", () => {
  const { deps, metrics } = createTestDeps();
  recordStageLatency(deps, { asrMs: 420, llmMs: 1200, ttsMs: 650 });
  assert.equal(metrics.length, 4);
  assert.deepEqual(metrics[0], {
    name: "voice_latency_sampled",
    params: { stage: "asr", p50_ms_bucket: "<1000" },
  });
  assert.deepEqual(metrics[3], {
    name: "voice_latency_sampled",
    params: { stage: "total", p50_ms_bucket: "2000_2500" },
  });
});

test("HTTP relay server exposes /healthz, enforces auth, and processes session events", async () => {
  const { deps, advanceMs } = createTestDeps();
  const server = createRelayServer({ deps });
  await new Promise((resolve) => server.listen(0, resolve));
  const address = server.address();
  assert.ok(address && typeof address === "object");
  const baseUrl = `http://127.0.0.1:${address.port}`;

  try {
    const health = await fetch(`${baseUrl}/healthz`);
    assert.equal(health.status, 200);

    const startUnauth = await fetch(`${baseUrl}/session/start`, { method: "POST" });
    assert.equal(startUnauth.status, 401);

    const startOk = await fetch(`${baseUrl}/session/start`, {
      method: "POST",
      headers: {
        authorization: "Bearer good-id",
        "x-firebase-appcheck": "good-app",
      },
    });
    assert.equal(startOk.status, 200);
    const started = await startOk.json();
    assert.ok(started.sessionId);

    advanceMs(5_000);
    const closeRes = await fetch(`${baseUrl}/session/event/${started.sessionId}`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ type: "close" }),
    });
    assert.equal(closeRes.status, 200);
    const closed = await closeRes.json();
    assert.equal(closed.active, false);
    assert.equal(closed.closeReason, "client_closed");
  } finally {
    await new Promise((resolve) => server.close(() => resolve()));
  }
});

test("createFirebaseRelayAuthVerifier enforces Auth + App Check and minor tier lock", async () => {
  const verifier = createFirebaseRelayAuthVerifier({
    verifyIdToken: async (tok) => {
      if (tok !== "valid-id") throw new Error("bad_id");
      return { uid: "u_minor" };
    },
    verifyAppCheckToken: async (tok) => {
      if (tok !== "valid-app") throw new Error("bad_app");
      return {};
    },
    loadUserEntitlement: async () => ({ isMinor: true, tier: "plus" }),
  });

  const minorResult = await verifier.verifyAuthAndAppCheck({
    idToken: "valid-id",
    appCheckToken: "valid-app",
  });
  assert.deepEqual(minorResult, { uid: "u_minor", isMinor: true, tier: "free" });

  const rejected = await verifier.verifyAuthAndAppCheck({
    idToken: "valid-id",
    appCheckToken: "invalid-app",
  });
  assert.equal(rejected, null);
});
