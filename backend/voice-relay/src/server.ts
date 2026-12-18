import http from "node:http";
import { randomUUID } from "node:crypto";
import {
  authorizeRelayHandshake,
  checkSessionLimits,
  handleBargeIn,
  recordStageLatency,
  type RelayGuardDeps,
  type RelaySessionState,
  touchActivity,
} from "./sessionGuard.ts";

export interface RelayControlMessage {
  type: "audio_frame" | "barge_in" | "tts_started" | "latency_sample" | "close";
  asrMs?: number;
  llmMs?: number;
  ttsMs?: number;
}

export interface RelayServerConfig {
  deps: RelayGuardDeps;
  onSessionClosed?: (session: RelaySessionState, durationSeconds: number) => Promise<void>;
}

export function createRelayServer(config: RelayServerConfig): http.Server {
  const activeSessions = new Map<string, RelaySessionState>();

  return http.createServer(async (req, res) => {
    const url = req.url ?? "/";

    if (req.method === "GET" && url === "/healthz") {
      res.writeHead(200, { "content-type": "application/json" });
      res.end(JSON.stringify({ ok: true, activeSessions: activeSessions.size }));
      return;
    }

    if (req.method === "POST" && url === "/session/start") {
      const dateKey = new Date(config.deps.nowMs()).toISOString().slice(0, 10);
      const auth = await authorizeRelayHandshake(config.deps, {
        authorization: req.headers.authorization,
        appCheck: typeof req.headers["x-firebase-appcheck"] === "string"
          ? req.headers["x-firebase-appcheck"]
          : undefined,
        dateKey,
        sessionId: randomUUID(),
      });

      if (!auth.ok) {
        res.writeHead(auth.status, { "content-type": "application/json" });
        res.end(JSON.stringify({ error: auth.reason }));
        return;
      }

      activeSessions.set(auth.session.sessionId, auth.session);
      res.writeHead(200, { "content-type": "application/json" });
      res.end(
        JSON.stringify({
          sessionId: auth.session.sessionId,
          dailyCapSeconds: auth.session.dailyCapSeconds,
          usedBeforeStartSeconds: auth.session.usedBeforeStartSeconds,
        }),
      );
      return;
    }

    if (req.method === "POST" && url.startsWith("/session/event/")) {
      const sessionId = url.slice("/session/event/".length);
      const session = activeSessions.get(sessionId);
      if (!session) {
        res.writeHead(404, { "content-type": "application/json" });
        res.end(JSON.stringify({ error: "session_not_found" }));
        return;
      }

      const chunks: Buffer[] = [];
      for await (const chunk of req) {
        chunks.push(Buffer.isBuffer(chunk) ? chunk : Buffer.from(chunk));
      }
      let msg: RelayControlMessage;
      try {
        msg = JSON.parse(Buffer.concat(chunks).toString("utf8")) as RelayControlMessage;
      } catch {
        res.writeHead(400, { "content-type": "application/json" });
        res.end(JSON.stringify({ error: "invalid_json" }));
        return;
      }

      if (msg.type === "barge_in") {
        const result = handleBargeIn(config.deps, session);
        res.writeHead(200, { "content-type": "application/json" });
        res.end(JSON.stringify(result));
        return;
      }

      if (msg.type === "tts_started") {
        session.ttsStreaming = true;
        touchActivity(config.deps, session);
      } else if (msg.type === "audio_frame") {
        touchActivity(config.deps, session);
      } else if (msg.type === "latency_sample") {
        recordStageLatency(config.deps, {
          asrMs: msg.asrMs ?? 0,
          llmMs: msg.llmMs ?? 0,
          ttsMs: msg.ttsMs ?? 0,
        });
      }

      const limitStatus = msg.type === "close"
        ? { active: false, closeReason: "client_closed" as const }
        : checkSessionLimits(config.deps, session);

      if (!limitStatus.active) {
        activeSessions.delete(sessionId);
        const durationSeconds = Math.max(
          0,
          Math.floor((config.deps.nowMs() - session.startedAtEpochMs) / 1000),
        );
        const dateKey = new Date(config.deps.nowMs()).toISOString().slice(0, 10);
        await config.deps.quota.addUsedSecondsToday(session.uid, dateKey, durationSeconds);
        await config.onSessionClosed?.(session, durationSeconds);
      }

      res.writeHead(200, { "content-type": "application/json" });
      res.end(JSON.stringify(limitStatus));
      return;
    }

    res.writeHead(404, { "content-type": "application/json" });
    res.end(JSON.stringify({ error: "not_found" }));
  });
}

export interface FirebaseVerifierHooks {
  verifyIdToken(idToken: string): Promise<{ uid: string }>;
  verifyAppCheckToken(appCheckToken: string): Promise<unknown>;
  loadUserEntitlement(uid: string): Promise<{ isMinor: boolean; tier: "free" | "plus" }>;
}

export function createFirebaseRelayAuthVerifier(hooks: FirebaseVerifierHooks) {
  return {
    async verifyAuthAndAppCheck({
      idToken,
      appCheckToken,
    }: {
      idToken: string;
      appCheckToken: string;
    }) {
      if (!idToken || !appCheckToken) return null;
      try {
        const [decoded] = await Promise.all([
          hooks.verifyIdToken(idToken),
          hooks.verifyAppCheckToken(appCheckToken),
        ]);
        if (!decoded?.uid) return null;
        const meta = await hooks.loadUserEntitlement(decoded.uid);
        return {
          uid: decoded.uid,
          isMinor: meta.isMinor,
          tier: meta.isMinor ? ("free" as const) : meta.tier,
        };
      } catch {
        return null;
      }
    },
  };
}

async function createProductionDeps(): Promise<RelayGuardDeps> {
  const { initializeApp, getApps } = await import("firebase-admin/app");
  const { getAuth } = await import("firebase-admin/auth");
  const { getAppCheck } = await import("firebase-admin/app-check");
  const { FieldValue, getFirestore } = await import("firebase-admin/firestore");

  if (getApps().length === 0) {
    initializeApp();
  }
  const auth = getAuth();
  const appCheck = getAppCheck();
  const db = getFirestore();
  const usageFallback = new Map<string, number>();

  return {
    auth: createFirebaseRelayAuthVerifier({
      verifyIdToken: (token) => auth.verifyIdToken(token, true),
      verifyAppCheckToken: (token) => appCheck.verifyToken(token),
      loadUserEntitlement: async (uid) => {
        const [userSnap, entSnap] = await Promise.all([
          db.doc(`users/${uid}`).get(),
          db.doc(`users/${uid}/entitlements/current`).get(),
        ]);
        const isMinor = Boolean(userSnap.data()?.isMinor);
        const tier = entSnap.data()?.tier === "plus" && !isMinor ? "plus" : "free";
        return { isMinor, tier };
      },
    }),
    quota: {
      async getUsedSecondsToday(uid, dateKey) {
        try {
          const snap = await db.doc(`users/${uid}/voiceQuota/${dateKey}`).get();
          const val = snap.data()?.usedSeconds;
          return typeof val === "number" ? val : 0;
        } catch {
          return usageFallback.get(`${uid}:${dateKey}`) ?? 0;
        }
      },
      async addUsedSecondsToday(uid, dateKey, deltaSeconds) {
        try {
          const ref = db.doc(`users/${uid}/voiceQuota/${dateKey}`);
          await ref.set(
            { usedSeconds: FieldValue.increment(deltaSeconds), updatedAtEpochMs: Date.now() },
            { merge: true },
          );
          const snap = await ref.get();
          return Number(snap.data()?.usedSeconds ?? deltaSeconds);
        } catch {
          const next = (usageFallback.get(`${uid}:${dateKey}`) ?? 0) + deltaSeconds;
          usageFallback.set(`${uid}:${dateKey}`, next);
          return next;
        }
      },
    },
    nowMs: () => Date.now(),
    emitMetric: (ev) => {
      // Structured PII-free telemetry only; never emit audio or transcript fields
      process.stdout.write(`${JSON.stringify(ev)}\n`);
    },
  };
}

if (import.meta.main) {
  const port = Number(process.env.PORT ?? 8080);
  const deps = await createProductionDeps();
  const server = createRelayServer({ deps });

  server.listen(port);
  const shutdown = () => server.close(() => process.exit(0));
  process.on("SIGTERM", shutdown);
  process.on("SIGINT", shutdown);
}
