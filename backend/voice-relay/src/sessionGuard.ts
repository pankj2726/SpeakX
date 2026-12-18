/**
 * Voice relay session guard (Section 5.3, 10.4, 11.3):
 * - Validates Firebase Auth ID token + App Check token on handshake
 * - Enforces free (15 min/day) vs Plus (90 min/day) daily voice limits
 * - Enforces 60-second silence timeout & handles barge-in cleanly
 * - Emits categorical voice_latency_sampled buckets only (never logs speech/text)
 */

export const FREE_DAILY_VOICE_SECONDS = 15 * 60;
export const PLUS_DAILY_VOICE_SECONDS = 90 * 60;
export const SILENCE_TIMEOUT_MS = 60_000;

export interface HandshakeAuthVerifier {
  verifyAuthAndAppCheck(input: {
    idToken: string;
    appCheckToken: string;
  }): Promise<{ uid: string; isMinor: boolean; tier: "free" | "plus" } | null>;
}

export interface UsageQuotaStore {
  getUsedSecondsToday(uid: string, dateKey: string): Promise<number>;
  addUsedSecondsToday(uid: string, dateKey: string, deltaSeconds: number): Promise<number>;
}

export interface LatencyMetricEvent {
  name: "voice_latency_sampled";
  params: {
    stage: "asr" | "llm" | "tts" | "total";
    p50_ms_bucket: "<1000" | "1000_2000" | "2000_2500" | "gt_2500";
  };
}

export interface RelayGuardDeps {
  auth: HandshakeAuthVerifier;
  quota: UsageQuotaStore;
  nowMs: () => number;
  emitMetric: (event: LatencyMetricEvent) => void;
}

export interface RelaySessionState {
  sessionId: string;
  uid: string;
  tier: "free" | "plus";
  isMinor: boolean;
  dailyCapSeconds: number;
  usedBeforeStartSeconds: number;
  startedAtEpochMs: number;
  lastActivityEpochMs: number;
  ttsStreaming: boolean;
  bargeInCount: number;
  closedReason: string | null;
}

export async function authorizeRelayHandshake(
  deps: RelayGuardDeps,
  headers: { authorization?: string; appCheck?: string; dateKey: string; sessionId: string },
): Promise<
  | { ok: true; session: RelaySessionState }
  | { ok: false; status: 401 | 403 | 429; reason: string }
> {
  const authHeader = headers.authorization ?? "";
  const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
  const appCheckToken = (headers.appCheck ?? "").trim();

  if (!idToken || !appCheckToken) {
    return { ok: false, status: 401, reason: "missing_auth_or_app_check" };
  }

  const verified = await deps.auth.verifyAuthAndAppCheck({ idToken, appCheckToken });
  if (!verified) {
    return { ok: false, status: 403, reason: "invalid_token_or_app_check" };
  }

  const dailyCapSeconds =
    verified.tier === "plus" ? PLUS_DAILY_VOICE_SECONDS : FREE_DAILY_VOICE_SECONDS;
  const usedBeforeStartSeconds = await deps.quota.getUsedSecondsToday(verified.uid, headers.dateKey);

  if (usedBeforeStartSeconds >= dailyCapSeconds) {
    return { ok: false, status: 429, reason: "daily_voice_limit_reached" };
  }

  const now = deps.nowMs();
  return {
    ok: true,
    session: {
      sessionId: headers.sessionId,
      uid: verified.uid,
      tier: verified.tier,
      isMinor: verified.isMinor,
      dailyCapSeconds,
      usedBeforeStartSeconds,
      startedAtEpochMs: now,
      lastActivityEpochMs: now,
      ttsStreaming: false,
      bargeInCount: 0,
      closedReason: null,
    },
  };
}

export function touchActivity(deps: RelayGuardDeps, session: RelaySessionState): void {
  session.lastActivityEpochMs = deps.nowMs();
}

export function handleBargeIn(deps: RelayGuardDeps, session: RelaySessionState): {
  interrupted: boolean;
  bargeInCount: number;
} {
  const wasStreaming = session.ttsStreaming;
  session.ttsStreaming = false;
  session.bargeInCount += 1;
  touchActivity(deps, session);
  return { interrupted: wasStreaming, bargeInCount: session.bargeInCount };
}

export function checkSessionLimits(
  deps: RelayGuardDeps,
  session: RelaySessionState,
): { active: boolean; closeReason?: "silence_timeout" | "daily_quota_exceeded" } {
  const now = deps.nowMs();
  if (now - session.lastActivityEpochMs >= SILENCE_TIMEOUT_MS) {
    session.closedReason = "silence_timeout";
    return { active: false, closeReason: "silence_timeout" };
  }
  const elapsedSeconds = Math.floor((now - session.startedAtEpochMs) / 1000);
  if (session.usedBeforeStartSeconds + elapsedSeconds >= session.dailyCapSeconds) {
    session.closedReason = "daily_quota_exceeded";
    return { active: false, closeReason: "daily_quota_exceeded" };
  }
  return { active: true };
}

export function bucketLatencyMs(ms: number): "<1000" | "1000_2000" | "2000_2500" | "gt_2500" {
  if (ms < 1000) return "<1000";
  if (ms < 2000) return "1000_2000";
  if (ms <= 2500) return "2000_2500";
  return "gt_2500";
}

export function recordStageLatency(
  deps: RelayGuardDeps,
  timings: { asrMs: number; llmMs: number; ttsMs: number },
): void {
  const totalMs = Math.max(0, timings.asrMs) + Math.max(0, timings.llmMs) + Math.max(0, timings.ttsMs);
  const stages: Array<["asr" | "llm" | "tts" | "total", number]> = [
    ["asr", timings.asrMs],
    ["llm", timings.llmMs],
    ["tts", timings.ttsMs],
    ["total", totalMs],
  ];
  for (const [stage, ms] of stages) {
    deps.emitMetric({
      name: "voice_latency_sampled",
      params: { stage, p50_ms_bucket: bucketLatencyMs(ms) },
    });
  }
}
