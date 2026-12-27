// Shared pure-JS guardrails for SpeakX cloud voice brokers (v3.4.0).
// Keeps guest blocking, quota parsing, and ephemeral TTL logic unit-testable under Node & Deno.

export const CLOUD_QUOTA_ACTIONS = new Set(["live_token", "tts", "start_session", "live_turn"]);

export const DEFAULT_QUOTA_LIMITS = {
  live_token: 2,
  tts: 30,
  start_session: 5,
  live_turn: 20,
};

function parseLimit(raw, fallback) {
  const n = Number.parseInt(String(raw ?? "").trim(), 10);
  if (!Number.isFinite(n) || n < 0) return fallback;
  return Math.min(n, 10_000);
}

export function parseQuotaLimits(env = {}) {
  return {
    live_token: parseLimit(env.DAILY_LIVE_TOKEN_LIMIT, DEFAULT_QUOTA_LIMITS.live_token),
    tts: parseLimit(env.DAILY_TTS_LIMIT, DEFAULT_QUOTA_LIMITS.tts),
    start_session: parseLimit(env.DAILY_START_SESSION_LIMIT, DEFAULT_QUOTA_LIMITS.start_session),
    live_turn: parseLimit(env.DAILY_LIVE_TURN_LIMIT, DEFAULT_QUOTA_LIMITS.live_turn),
  };
}

/**
 * Checks whether an authenticated Firebase identity may invoke a cloud Gemini action.
 * Anonymous/guest identities are blocked from cloud voice spending and keep free on-device voice.
 */
export function evaluateCloudAccess(action, identity, allowGuests = false) {
  if (!identity || typeof identity.uid !== "string" || !identity.uid.trim()) {
    return { allowed: false, status: 401, error: "Authentication required" };
  }
  if (CLOUD_QUOTA_ACTIONS.has(action) && identity.isGuest && !allowGuests) {
    return {
      allowed: false,
      status: 403,
      error: "Sign in with Google to use cloud Gemini voice. On-device voice remains free.",
      code: "SIGN_IN_REQUIRED",
    };
  }
  return { allowed: true };
}

/**
 * Computes tighter ephemeral Gemini Live API token lifetimes (10 min session max, 2 min connect window).
 */
export function buildEphemeralTtl(nowMs = Date.now()) {
  return {
    expireTime: new Date(nowMs + 10 * 60 * 1000).toISOString(),
    newSessionExpireTime: new Date(nowMs + 2 * 60 * 1000).toISOString(),
  };
}
