// Firebase ID tokens are verified before any voice or memory operation.
const JWKS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

function decode(part) {
  if (!/^[A-Za-z0-9_-]+$/.test(part)) throw new Error("Invalid token");
  return Uint8Array.from(atob(part.replace(/-/g, "+").replace(/_/g, "/")), c => c.charCodeAt(0));
}

export function createFirebaseVerifier(projectId, fetchKeys = fetch, now = () => Date.now()) {
  let keys = [];
  let expires = 0;
  let lastRefresh = -Infinity;
  let pending;
  async function refresh() {
    if (!pending) {
      pending = (async () => {
        const response = await fetchKeys(JWKS_URL, { signal: AbortSignal.timeout(5000) });
        if (!response.ok) throw new Error("Key service unavailable");
        const body = await response.json();
        if (!Array.isArray(body.keys)) throw new Error("Invalid key set");
        keys = body.keys;
        lastRefresh = now();
        const age = Number(/max-age=(\d+)/i.exec(response.headers.get("cache-control") || "")?.[1] || 300);
        expires = now() + Math.min(age, 3600) * 1000;
      })().finally(() => { pending = undefined; });
    }
    await pending;
  }
  return async function verify(token) {
    if (!projectId || typeof token !== "string" || token.length > 16384) throw new Error("Invalid token");
    const parts = token.split(".");
    if (parts.length !== 3) throw new Error("Invalid token");
    const parse = part => JSON.parse(new TextDecoder().decode(decode(part)));
    const header = parse(parts[0]);
    const claims = parse(parts[1]);
    const seconds = Math.floor(now() / 1000);
    if (header.alg !== "RS256" || typeof header.kid !== "string" ||
        claims.iss !== `https://securetoken.google.com/${projectId}` ||
        claims.aud !== projectId || typeof claims.sub !== "string" ||
        !claims.sub.length || claims.sub.length > 128 ||
        !Number.isFinite(claims.exp) || claims.exp <= seconds ||
        !Number.isFinite(claims.iat) || claims.iat > seconds ||
        !Number.isFinite(claims.auth_time) || claims.auth_time > seconds) throw new Error("Invalid claims");
    if (now() >= expires) await refresh();
    let key = keys.find(k => k.kid === header.kid && k.kty === "RSA");
    if (!key && now() - lastRefresh > 30000) {
      await refresh();
      key = keys.find(k => k.kid === header.kid && k.kty === "RSA");
    }
    if (!key) throw new Error("Unknown key");
    const publicKey = await crypto.subtle.importKey("jwk", key, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", publicKey, decode(parts[2]), new TextEncoder().encode(parts[0] + "." + parts[1]));
    if (!valid) throw new Error("Invalid signature");
    return { uid: claims.sub, isGuest: claims.firebase?.sign_in_provider === "anonymous" };
  };
}
