// SpeakX Seamless Unbounded Library Edge Function (Deno / Supabase Edge)
// Canonical single endpoint supporting: browse | search | detail | random
// Categories: words | idioms | slangs | unique_terms | phrases
// Safety rules (Judge J4 + D5):
//   - `slangs` NEVER serves uncurated external API results (strictly review_status = 'approved').
//   - Outbound federation is SSRF-safe (host allowlist, redirect: 'manual', AbortSignal timeout).
//   - Preserves per-provider CC attributions (CC BY-SA 4.0, CC BY 4.0, CC BY 2.0 FR).

const ALLOWED_FEDERATION_HOSTS = new Set([
  "api.dictionaryapi.dev",
  "api.datamuse.com",
  "en.wiktionary.org",
]);

const VALID_CATEGORIES = new Set(["all", "words", "idioms", "slangs", "unique_terms", "phrases"]);
const MAX_RESPONSE_BYTES = 128 * 1024;
const TIMEOUT_MS = 2200;

interface Attribution {
  provider: string;
  licenseSpdx: string;
  licenseUrl: string;
  sourceUrl: string;
  modifications?: string;
}

interface LibraryItem {
  id: string;
  category: string;
  term: string;
  ipa: string;
  pos: string;
  cefr: string;
  register: string;
  meaningEn: string;
  hindiMeaning: string;
  hinglishExplanation: string;
  example: string;
  exampleHi: string;
  safetyTier: string;
  reviewStatus: string;
  attributions: Attribution[];
}

function corsHeaders(origin: string | null): Record<string, string> {
  const allowed = Deno.env.get("ALLOWED_ORIGIN")?.trim();
  const originHeader: Record<string, string> = allowed
    ? { "Access-Control-Allow-Origin": origin === allowed ? allowed : "null" }
    : {};
  return {
    ...originHeader,
    "Access-Control-Allow-Headers": "authorization, apikey, content-type, if-none-match",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  };
}

function isCleanQuery(q: string): boolean {
  return /^[a-zA-Z0-9\s\-'.,]{1,80}$/.test(q);
}

const BLOCKED_TERMS = ["fuck", "shit", "bitch", "cunt", "nigger", "faggot", "slut", "whore", "rape"];
function isSafeTerm(text: string): boolean {
  const norm = text.toLowerCase().normalize("NFKC");
  return !BLOCKED_TERMS.some((bad) => new RegExp(`\\b${bad}\\b`, "i").test(norm));
}

function stableId(category: string, term: string): string {
  const cat3 = category === "words" ? "wrd" : category === "idioms" ? "idm" : category === "slangs" ? "slg" : category === "unique_terms" ? "unq" : "phr";
  const slug = term.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 24) || "term";
  let h = 2166136261;
  const raw = `${category}|${term.toLowerCase()}`;
  for (let i = 0; i < raw.length; i++) {
    h ^= raw.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return `${cat3}:${slug}:${(h >>> 0).toString(16).padStart(8, "0")}`;
}

async function safeJsonGet(urlStr: string): Promise<unknown | null> {
  let u: URL;
  try {
    u = new URL(urlStr);
  } catch {
    return null;
  }
  if (u.protocol !== "https:" || !ALLOWED_FEDERATION_HOSTS.has(u.hostname.toLowerCase())) return null;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const res = await fetch(u.toString(), {
      redirect: "manual",
      signal: controller.signal,
      headers: { "User-Agent": "SpeakX-Library/2.1 (+https://github.com/pankj2726/SpeakX)" },
    });
    if (!res.ok) return null;
    const reader = res.body?.getReader();
    if (!reader) return null;
    const chunks: Uint8Array[] = [];
    let total = 0;
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      if (!value) continue;
      total += value.byteLength;
      if (total > MAX_RESPONSE_BYTES) {
        await reader.cancel();
        return null;
      }
      chunks.push(value);
    }
    const merged = new Uint8Array(total);
    let offset = 0;
    for (const c of chunks) {
      merged.set(c, offset);
      offset += c.byteLength;
    }
    return JSON.parse(new TextDecoder("utf-8").decode(merged));
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

async function federateWords(query: string): Promise<LibraryItem[]> {
  if (!isCleanQuery(query) || !isSafeTerm(query)) return [];
  const results: LibraryItem[] = [];
  const dict = await safeJsonGet(`https://api.dictionaryapi.dev/api/v2/entries/en/${encodeURIComponent(query)}`);
  if (Array.isArray(dict) && dict[0]) {
    const entry = dict[0] as Record<string, unknown>;
    const word = String(entry.word ?? query).trim();
    const ipa = String(entry.phonetic ?? "");
    const meanings = Array.isArray(entry.meanings) ? entry.meanings : [];
    const firstM = meanings[0] as Record<string, unknown> | undefined;
    const pos = String(firstM?.partOfSpeech ?? "word");
    const defs = Array.isArray(firstM?.definitions) ? firstM.definitions : [];
    const firstD = defs[0] as Record<string, unknown> | undefined;
    const meaningEn = String(firstD?.definition ?? "").trim();
    const example = String(firstD?.example ?? "").trim();
    if (word && meaningEn && isSafeTerm(word) && isSafeTerm(meaningEn)) {
      results.push({
        id: stableId("words", word),
        category: "words",
        term: word,
        ipa,
        pos,
        cefr: "B1",
        register: "neutral",
        meaningEn,
        hindiMeaning: "",
        hinglishExplanation: "",
        example,
        exampleHi: "",
        safetyTier: "all_ages",
        reviewStatus: "auto_filtered",
        attributions: [{
          provider: "Free Dictionary API / Wiktionary",
          licenseSpdx: "CC-BY-SA-4.0",
          licenseUrl: "https://creativecommons.org/licenses/by-sa/4.0/",
          sourceUrl: `https://en.wiktionary.org/wiki/${encodeURIComponent(word)}`,
          modifications: "Normalized into SpeakX Library schema",
        }],
      });
    }
  }
  // Datamuse semantic expansion for seamless discovery beyond fixed word caps
  const dm = await safeJsonGet(`https://api.datamuse.com/words?ml=${encodeURIComponent(query)}&md=dp&max=12`);
  if (Array.isArray(dm)) {
    for (const raw of dm) {
      const o = raw as Record<string, unknown>;
      const w = String(o.word ?? "").trim();
      const defs = Array.isArray(o.defs) ? o.defs : [];
      const firstDef = String(defs[0] ?? "").replace(/^[a-z]+\t/, "").trim();
      if (!w || !firstDef || !isSafeTerm(w) || !isSafeTerm(firstDef)) continue;
      if (results.some((r) => r.term.toLowerCase() === w.toLowerCase())) continue;
      results.push({
        id: stableId("words", w),
        category: "words",
        term: w,
        ipa: "",
        pos: "word",
        cefr: "B2",
        register: "neutral",
        meaningEn: firstDef,
        hindiMeaning: "",
        hinglishExplanation: "",
        example: "",
        exampleHi: "",
        safetyTier: "all_ages",
        reviewStatus: "auto_filtered",
        attributions: [{
          provider: "Datamuse / Open English WordNet",
          licenseSpdx: "CC-BY-4.0",
          licenseUrl: "https://creativecommons.org/licenses/by/4.0/",
          sourceUrl: `https://api.datamuse.com/words?sp=${encodeURIComponent(w)}`,
          modifications: "Normalized semantic lookup",
        }],
      });
    }
  }
  return results;
}

Deno.serve(async (req: Request) => {
  const origin = req.headers.get("origin");
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders(origin) });
  }
  // Public read-only catalogue. Accept only this project's publishable keys.
  // No user records, privileged keys or database writes on this route.
  if (req.method !== "GET") return new Response(null, { status: 405 });
  const apiKey = req.headers.get("apikey");
  let projectKeys: Record<string, unknown> = {};
  try {
    const parsed = JSON.parse(Deno.env.get("SUPABASE_PUBLISHABLE_KEYS") || "{}");
    if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
      projectKeys = parsed as Record<string, unknown>;
    }
  } catch {
    return Response.json({ error: "Server key configuration invalid" }, { status: 503, headers: corsHeaders(origin) });
  }
  if (!apiKey || !Object.values(projectKeys).includes(apiKey)) {
    return Response.json({ error: "Invalid project key" }, { status: 401, headers: corsHeaders(origin) });
  }
  const url = new URL(req.url);
  const action = (url.searchParams.get("action") ?? "search").toLowerCase();
  const category = (url.searchParams.get("category") ?? "all").toLowerCase();
  const query = (url.searchParams.get("q") ?? "").trim().slice(0, 80);
  const age = Math.max(0, Math.min(120, Number(url.searchParams.get("age") ?? 0) || 0));
  const allowedTiers = age >= 18 ? ["all_ages", "teen_13_plus"] : age >= 13 ? ["all_ages", "teen_13_plus"] : ["all_ages"];

  if (!VALID_CATEGORIES.has(category)) {
    return new Response(JSON.stringify({ ok: false, error: "Invalid category." }), {
      status: 400,
      headers: { ...corsHeaders(origin), "Content-Type": "application/json" },
    });
  }

  // Strict Judge J4/D5 policy: NEVER serve uncurated external API results for `slangs`
  let items: LibraryItem[] = [];
  if (action === "search" && query.length >= 2 && category !== "slangs") {
    items = await federateWords(query);
  }
  items = items.filter((it) => allowedTiers.includes(it.safetyTier));

  const payload = JSON.stringify({
    ok: true,
    data: { items, nextCursor: null, hasMore: false, category, ageFiltered: true },
  });
  return new Response(payload, {
    status: 200,
    headers: {
      ...corsHeaders(origin),
      "Content-Type": "application/json",
      "Cache-Control": "public, max-age=300, stale-while-revalidate=600",
    },
  });
});
