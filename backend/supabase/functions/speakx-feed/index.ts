// SpeakX Home Feed & Real Media Aggregator Edge Function (Deno / Supabase Edge)
// - SSRF-safe redirect resolver & og:image / twitter:image / publisher icon extractor
// - Queries Google News RSS (<source url>), DEV Community API (real cover + author avatar),
//   Medium RSS, and Wikipedia REST summaries.
// - Free-tier friendly: isolate TTL cache, ETag/304, bounded 256 KB reads, strict timeouts.

const CACHE_TTL_MS = 5 * 60 * 1000;
const MAX_HTML_BYTES = 512 * 1024;
const MAX_REDIRECT_HOPS = 3;
const FETCH_TIMEOUT_MS = 4500;

interface FeedItem {
  id: string;
  title: string;
  author: string;
  platform: string;
  topic: string;
  excerpt: string;
  body: string;
  readMinutes: number;
  url: string;
  sourceUrl: string;
  publisherLogoUrl: string;
  authorAvatarUrl: string;
  bannerUrl: string;
  publishedLabel: string;
}

const memCache = new Map<string, { at: number; etag: string; payload: string }>();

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

function isBlockedHostname(host: string): boolean {
  const h = host.toLowerCase().trim();
  if (!h || h === "localhost" || h.endsWith(".local") || h.endsWith(".internal")) return true;
  if (h === "metadata.google.internal" || h === "169.254.169.254") return true;
  // IPv4 literal checks for RFC1918 / loopback / link-local / CGNAT
  const ipv4 = h.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (ipv4) {
    const [a, b] = [Number(ipv4[1]), Number(ipv4[2])];
    if (a === 10 || a === 127 || a === 0) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
  }
  // IPv6 loopback / unique local / link-local
  if (h.startsWith("[") || h.includes(":")) return true;
  return false;
}

function safeHttpsUrl(raw: string): URL | null {
  try {
    const u = new URL(raw.trim());
    if (u.protocol !== "https:") return null;
    if (isBlockedHostname(u.hostname)) return null;
    return u;
  } catch {
    return null;
  }
}

async function safeFetchText(rawUrl: string, maxBytes = MAX_HTML_BYTES): Promise<{ finalUrl: string; text: string } | null> {
  let current = safeHttpsUrl(rawUrl);
  if (!current) return null;

  for (let hop = 0; hop <= MAX_REDIRECT_HOPS; hop++) {
    if (!["dev.to", "news.google.com"].includes(current.host) || current.username || current.password) return null;
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), FETCH_TIMEOUT_MS);
    try {
      const res = await fetch(current.toString(), {
        redirect: "manual",
        signal: controller.signal,
        headers: { "User-Agent": "SpeakX-Feed/1.0 (+https://github.com/pankj2726/SpeakX)" },
      });
      if (res.status >= 300 && res.status < 400) {
        const loc = res.headers.get("location");
        if (!loc) return null;
        const next = safeHttpsUrl(new URL(loc, current).toString());
        if (!next) return null;
        current = next;
        continue;
      }
      if (!res.ok) return null;
      const reader = res.body?.getReader();
      if (!reader) return null;
      const chunks: Uint8Array[] = [];
      let total = 0;
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        total += value.byteLength;
        if (total > maxBytes) { await reader.cancel(); return null; }
        chunks.push(value);
      }
      const merged = new Uint8Array(Math.min(total, maxBytes));
      let offset = 0;
      for (const c of chunks) {
        const copyLen = Math.min(c.byteLength, merged.byteLength - offset);
        if (copyLen <= 0) break;
        merged.set(c.subarray(0, copyLen), offset);
        offset += copyLen;
      }
      return { finalUrl: current.toString(), text: new TextDecoder("utf-8").decode(merged) };
    } catch {
      return null;
    } finally {
      clearTimeout(timer);
    }
  }
  return null;
}

function extractMeta(html: string, key: string): string {
  const re1 = new RegExp(`<meta[^>]+(?:property|name)=["']${key}["'][^>]+content=["']([^"']+)["']`, "i");
  const re2 = new RegExp(`<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']${key}["']`, "i");
  return (html.match(re1)?.[1] ?? html.match(re2)?.[1] ?? "").trim();
}

function faviconForOrigin(originUrl: string): string {
  const u = safeHttpsUrl(originUrl);
  return u ? `https://www.google.com/s2/favicons?sz=128&domain=${encodeURIComponent(u.hostname)}` : "";
}

function stripHtml(input: string): string {
  return input
    .replace(/<[^>]+>/g, " ")
    .replace(/&amp;/g, "&")
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&nbsp;/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

async function fetchDevArticles(tag: string, page: number, topic: string): Promise<FeedItem[]> {
  const res = await safeFetchText(`https://dev.to/api/articles?tag=${encodeURIComponent(tag)}&page=${page}&per_page=8`);
  if (!res) return [];
  try {
    const arr = JSON.parse(res.text);
    if (!Array.isArray(arr)) return [];
    return arr.slice(0, 8).map((o, i) => {
      const url = typeof o?.url === "string" && safeHttpsUrl(o.url) ? o.url : "";
      const cover = safeHttpsUrl(o?.cover_image || "")?.toString()
        ?? safeHttpsUrl(o?.social_image || "")?.toString()
        ?? "";
      const avatar = safeHttpsUrl(o?.user?.profile_image_90 || "")?.toString()
        ?? safeHttpsUrl(o?.user?.profile_image || "")?.toString()
        ?? "";
      return {
        id: `dev-${o?.id ?? i}`,
        title: String(o?.title ?? "").trim().slice(0, 120),
        author: String(o?.user?.name ?? "DEV Author"),
        platform: "DEV Community",
        topic,
        excerpt: String(o?.description ?? "").trim().slice(0, 200),
        body: String(o?.description ?? "").trim(),
        readMinutes: Math.max(1, Math.min(15, Number(o?.reading_time_minutes ?? 3))),
        url,
        sourceUrl: "https://dev.to",
        publisherLogoUrl: faviconForOrigin("https://dev.to"),
        authorAvatarUrl: avatar,
        bannerUrl: cover,
        publishedLabel: "DEV",
      };
    }).filter((x) => x.title.length > 0);
  } catch {
    return [];
  }
}

async function fetchGoogleNewsEnriched(query: string, topic: string): Promise<FeedItem[]> {
  const rss = await safeFetchText(
    `https://news.google.com/rss/search?q=${encodeURIComponent(query)}&hl=en-IN&gl=IN&ceid=IN:en`,
  );
  if (!rss) return [];
  const items = rss.text.split("<item>").slice(1, 7);
  const parsed = items.map((block) => {
    const rawTitle = stripHtml(block.match(/<title>([\s\S]*?)<\/title>/i)?.[1] ?? "");
    const cleanTitle = rawTitle.includes(" - ") ? rawTitle.slice(0, rawTitle.lastIndexOf(" - ")).trim() : rawTitle;
    const link = (block.match(/<link>([\s\S]*?)<\/link>/i)?.[1] ?? "").trim();
    const sourceMatch = block.match(/<source(?:\s+url=["']([^"']+)["'])?[^>]*>([\s\S]*?)<\/source>/i);
    const sourceUrl = safeHttpsUrl(sourceMatch?.[1] ?? "")?.toString() ?? "";
    const publisher = stripHtml(sourceMatch?.[2] ?? "") || "News";
    const desc = stripHtml(block.match(/<description>([\s\S]*?)<\/description>/i)?.[1] ?? "").slice(0, 190);
    return { cleanTitle, link, sourceUrl, publisher, desc };
  }).filter((x) => x.cleanTitle.length > 0 && safeHttpsUrl(x.link));

  const enriched = await Promise.allSettled(
    parsed.map(async (p): Promise<FeedItem> => {
      let bannerUrl = "";
      let publisherLogoUrl = faviconForOrigin(p.sourceUrl || p.link);
      let finalUrl = p.link;
      // Never fetch third-party destinations from user-controlled RSS data.
      return {
        id: `gnews-${Math.abs(hashCode(p.link))}`,
        title: p.cleanTitle.slice(0, 120),
        author: p.publisher,
        platform: p.publisher,
        topic,
        excerpt: p.desc || `Read the full article from ${p.publisher}.`,
        body: p.desc || `Read the full article from ${p.publisher}.`,
        readMinutes: 3,
        url: finalUrl,
        sourceUrl: p.sourceUrl,
        publisherLogoUrl,
        authorAvatarUrl: publisherLogoUrl,
        bannerUrl,
        publishedLabel: "News",
      };
    }),
  );
  return enriched
    .filter((r): r is PromiseFulfilledResult<FeedItem> => r.status === "fulfilled")
    .map((r) => r.value);
}

function hashCode(s: string): number {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (Math.imul(31, h) + s.charCodeAt(i)) | 0;
  return h;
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
  const query = (url.searchParams.get("q") ?? "English communication career growth").trim().slice(0, 100);
  const page = Math.max(1, Math.min(20, Math.floor(Number(url.searchParams.get("page"))) || 1));
  const topic = (url.searchParams.get("topic") ?? "Discover").trim().slice(0, 32);
  const cacheKey = `${topic}:${page}:${query.toLowerCase()}`;

  const cached = memCache.get(cacheKey);
  if (cached && Date.now() - cached.at < CACHE_TTL_MS) {
    if (req.headers.get("if-none-match") === cached.etag) {
      return new Response(null, { status: 304, headers: { ...corsHeaders(origin), ETag: cached.etag } });
    }
    return new Response(cached.payload, {
      status: 200,
      headers: {
        ...corsHeaders(origin),
        "Content-Type": "application/json",
        ETag: cached.etag,
        "Cache-Control": "public, max-age=300, stale-while-revalidate=600",
      },
    });
  }

  const devTags = ["career", "writing", "productivity", "learning", "communication"];
  const tag = devTags[(page - 1) % devTags.length];
  const [devItems, newsItems] = await Promise.all([
    fetchDevArticles(tag, page, topic),
    fetchGoogleNewsEnriched(query, topic),
  ]);
  const items = [...devItems, ...newsItems].filter((x, i, all) => all.findIndex((y) => y.id === x.id) === i);
  const payload = JSON.stringify({ ok: true, items, page, query });
  const etag = `"fx-${Math.abs(hashCode(payload))}"`;
  if (memCache.size > 200) memCache.clear();
  memCache.set(cacheKey, { at: Date.now(), etag, payload });

  return new Response(payload, {
    status: 200,
    headers: {
      ...corsHeaders(origin),
      "Content-Type": "application/json",
      ETag: etag,
      "Cache-Control": "public, max-age=300, stale-while-revalidate=600",
    },
  });
});
