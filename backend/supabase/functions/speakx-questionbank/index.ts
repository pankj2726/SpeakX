import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createFirebaseVerifier } from "./firebaseAuth.mjs";

const SUPABASE_URL = (Deno.env.get("SUPABASE_URL") ?? "").trim().replace(/\/+$/, "");
const SUPABASE_SERVICE_ROLE_KEY = (Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "").trim();
const FIREBASE_PROJECT_ID = (Deno.env.get("FIREBASE_PROJECT_ID") ?? "").trim();
const ALLOWED_ORIGIN = (Deno.env.get("ALLOWED_ORIGIN") ?? "").trim();
const MAX_BODY_BYTES = 64 * 1024;

const securityHeaders: Record<string, string> = {
  "X-Content-Type-Options": "nosniff",
  "Referrer-Policy": "no-referrer",
};

const corsHeaders: Record<string, string> = {
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-firebase-appcheck",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  ...(ALLOWED_ORIGIN ? { "Access-Control-Allow-Origin": ALLOWED_ORIGIN } : {}),
};

function logEvent(level: "info" | "warn" | "error", event: string, requestId: string, meta: Record<string, unknown> = {}) {
  const entry = JSON.stringify({
    ts: new Date().toISOString(),
    level,
    service: "speakx-questionbank",
    requestId,
    event,
    ...meta,
  });
  if (level === "error") console.error(entry);
  else if (level === "warn") console.warn(entry);
  else console.log(entry);
}

const verifyFirebaseToken = createFirebaseVerifier(FIREBASE_PROJECT_ID);

const SAFE_ID = /^[A-Za-z0-9_.:-]{1,128}$/;
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const VALID_TYPES = new Set([
  "multiple_choice",
  "fill_in_the_blank",
  "match_pairs",
  "reorder_words",
  "hindi_to_english",
  "english_to_hindi",
  "listening_tts",
  "idiom_in_context",
  "error_correction",
]);

function json(data: unknown, status = 200, extraHeaders: Record<string, string> = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...corsHeaders,
      ...securityHeaders,
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
      ...extraHeaders,
    },
  });
}

function dbHeaders(extra: Record<string, string> = {}): Record<string, string> {
  return {
    apikey: SUPABASE_SERVICE_ROLE_KEY,
    Authorization: `Bearer ${SUPABASE_SERVICE_ROLE_KEY}`,
    "Content-Type": "application/json",
    ...extra,
  };
}

function safeIdOrNull(val: unknown): string | null {
  if (typeof val !== "string") return null;
  const t = val.trim();
  return t && SAFE_ID.test(t) ? t : null;
}

async function resolveOptionalUser(req: Request): Promise<{ uid: string | null; error?: Response }> {
  const auth = req.headers.get("authorization") ?? "";
  if (!auth) return { uid: null };
  if (!auth.startsWith("Bearer ")) {
    return { uid: null, error: json({ error: "Invalid Authorization header" }, 401) };
  }
  const token = auth.slice(7).trim();
  if (!token) return { uid: null };
  if (!FIREBASE_PROJECT_ID) {
    return { uid: null, error: json({ error: "Auth verifier not configured" }, 503) };
  }
  try {
    const verified = await verifyFirebaseToken(token);
    return { uid: verified.uid };
  } catch {
    return { uid: null, error: json({ error: "Invalid or expired Firebase token" }, 401) };
  }
}

async function handleStudy(req: Request, url: URL, body?: Record<string, unknown>) {
  const chapterId = safeIdOrNull(url.searchParams.get("chapterId") ?? body?.chapterId);
  const lessonId = safeIdOrNull(url.searchParams.get("lessonId") ?? body?.lessonId);

  const chapterQuery = chapterId
    ? `id=eq.${encodeURIComponent(chapterId)}&order=sort_order.asc`
    : "order=sort_order.asc";
  const lessonParts = ["order=sort_order.asc"];
  if (chapterId) lessonParts.unshift(`chapter_id=eq.${encodeURIComponent(chapterId)}`);
  if (lessonId) lessonParts.unshift(`id=eq.${encodeURIComponent(lessonId)}`);

  const [chRes, lRes] = await Promise.all([
    fetch(`${SUPABASE_URL}/rest/v1/curriculum_chapters?${chapterQuery}`, {
      headers: dbHeaders(),
      signal: AbortSignal.timeout(8000),
    }),
    fetch(`${SUPABASE_URL}/rest/v1/curriculum_lessons?${lessonParts.join("&")}`, {
      headers: dbHeaders(),
      signal: AbortSignal.timeout(8000),
    }),
  ]);
  if (!chRes.ok || !lRes.ok) {
    return json({ error: "Failed to load study curriculum" }, 502);
  }
  const [chapters, lessons] = await Promise.all([chRes.json(), lRes.json()]);
  const payload = JSON.stringify({ chapters, lessons });
  const digestBuf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(payload));
  const etag = `"${Array.from(new Uint8Array(digestBuf)).slice(0, 12).map((b) => b.toString(16).padStart(2, "0")).join("")}"`;
  const ifNoneMatch = req.headers.get("if-none-match") ?? "";
  if (ifNoneMatch && ifNoneMatch === etag) {
    return new Response(null, {
      status: 304,
      headers: { ...corsHeaders, ...securityHeaders, ETag: etag, "Cache-Control": "public, max-age=300, stale-while-revalidate=600" },
    });
  }
  return new Response(payload, {
    status: 200,
    headers: {
      ...corsHeaders,
      ...securityHeaders,
      "Content-Type": "application/json",
      ETag: etag,
      "Cache-Control": "public, max-age=300, stale-while-revalidate=600",
    },
  });
}

async function handleQuizNext(req: Request, body: Record<string, unknown>) {
  const { uid, error } = await resolveOptionalUser(req);
  if (error) return error;

  const quizId = safeIdOrNull(body.quizId) ?? "quiz-lab-9type";
  const chapterId = safeIdOrNull(body.chapterId);
  const lessonId = safeIdOrNull(body.lessonId);
  const rawLimit = Number(body.limit ?? 9);
  const limit = Number.isFinite(rawLimit) ? Math.min(Math.max(Math.trunc(rawLimit), 1), 50) : 9;

  let types: string[] | null = null;
  if (Array.isArray(body.types) && body.types.length > 0) {
    const filtered = body.types
      .filter((t): t is string => typeof t === "string" && VALID_TYPES.has(t.trim()))
      .map((t) => t.trim());
    if (filtered.length > 0) types = filtered;
  }

  let excludeIds: string[] = [];
  if (Array.isArray(body.excludeIds)) {
    excludeIds = body.excludeIds
      .filter((id): id is string => typeof id === "string" && SAFE_ID.test(id.trim()))
      .map((id) => id.trim())
      .slice(0, 200);
  }

  // Only pass quiz_id filter to RPC when explicitly targeting a lesson/chapter quiz or exact quiz bucket.
  const rpcQuizFilter = safeIdOrNull(body.filterQuizId);

  const rpcRes = await fetch(`${SUPABASE_URL}/rest/v1/rpc/pick_fresh_questions`, {
    method: "POST",
    headers: dbHeaders(),
    body: JSON.stringify({
      p_client_uid: uid,
      p_chapter_id: chapterId,
      p_lesson_id: lessonId,
      p_quiz_id: rpcQuizFilter,
      p_types: types,
      p_exclude_ids: excludeIds,
      p_limit: limit,
    }),
    signal: AbortSignal.timeout(8000),
  });
  if (!rpcRes.ok) {
    console.warn("pick_fresh_questions error", rpcRes.status);
    return json({ error: "Failed to pick fresh questions" }, 502);
  }
  const rows = (await rpcRes.json()) as Array<Record<string, unknown>>;
  const questionIds = rows.map((r) => String(r.id ?? "")).filter(Boolean);
  const freshCount = rows.filter((r) => r.is_unseen === true).length;

  let quizSessionId: string | null = null;
  if (uid && questionIds.length > 0) {
    const sessRes = await fetch(`${SUPABASE_URL}/rest/v1/quiz_sessions`, {
      method: "POST",
      headers: dbHeaders({ Prefer: "return=representation" }),
      body: JSON.stringify({
        client_uid: uid,
        quiz_id: quizId,
        chapter_id: chapterId,
        lesson_id: lessonId,
        question_ids: questionIds,
        score: 0,
        total: questionIds.length,
      }),
      signal: AbortSignal.timeout(8000),
    });
    if (sessRes.ok) {
      const inserted = await sessRes.json();
      if (Array.isArray(inserted) && inserted[0]?.quiz_session_id) {
        quizSessionId = String(inserted[0].quiz_session_id);
      }
    }
  }

  return json({
    quizSessionId,
    quizId,
    freshCount,
    signedIn: Boolean(uid),
    questions: rows.map((r) => ({
      id: r.id,
      chapterId: r.chapter_id,
      lessonId: r.lesson_id,
      quizId: r.quiz_id,
      type: r.type,
      prompt: r.prompt,
      options: r.options ?? [],
      correctAnswer: r.correct_answer ?? "",
      tokens: r.tokens ?? [],
      pairs: r.pairs ?? [],
      spokenText: r.spoken_text ?? "",
      explanationEn: r.explanation_en ?? "",
      explanationHi: r.explanation_hi ?? "",
      difficulty: r.difficulty ?? "A1",
      batchId: r.batch_id ?? "",
      isUnseen: Boolean(r.is_unseen),
    })),
  });
}

async function handleQuizSubmit(req: Request, body: Record<string, unknown>) {
  const { uid, error } = await resolveOptionalUser(req);
  if (error) return error;
  if (!uid) return json({ error: "Sign in required to persist quiz history" }, 401);

  const rawResults = Array.isArray(body.results) ? body.results : [];
  const results: Array<{ questionId: string; correct: boolean }> = [];
  const seen = new Set<string>();
  for (const item of rawResults.slice(0, 50)) {
    if (!item || typeof item !== "object") continue;
    const obj = item as Record<string, unknown>;
    const qid = safeIdOrNull(obj.questionId);
    if (!qid || seen.has(qid)) continue;
    seen.add(qid);
    results.push({ questionId: qid, correct: Boolean(obj.correct) });
  }
  if (results.length === 0) {
    return json({ error: "No valid quiz results provided" }, 400);
  }

  const score = results.filter((r) => r.correct).length;
  const total = results.length;
  const qidList = results.map((r) => r.questionId);
  const nowIso = new Date().toISOString();

  // Prefer atomic RPC to eliminate read-modify-write races (migration 20261228000000_atomic_quiz_history.sql).
  let updatedCount = results.length;
  const rpcRes = await fetch(`${SUPABASE_URL}/rest/v1/rpc/increment_question_history`, {
    method: "POST",
    headers: dbHeaders(),
    body: JSON.stringify({ p_client_uid: uid, p_results: results }),
    signal: AbortSignal.timeout(8000),
  });
  if (rpcRes.ok) {
    const rpcCount = Number(await rpcRes.json());
    if (Number.isFinite(rpcCount) && rpcCount >= 0) updatedCount = rpcCount;
  } else if (rpcRes.status === 404) {
    // Fallback for older databases before the atomic RPC migration is applied.
    const inFilter = qidList.map((id) => `"${id}"`).join(",");
    const existingRes = await fetch(
      `${SUPABASE_URL}/rest/v1/user_question_history?client_uid=eq.${encodeURIComponent(uid)}&question_id=in.(${encodeURIComponent(inFilter)})&select=question_id,seen_count,correct_count,wrong_count`,
      { headers: dbHeaders(), signal: AbortSignal.timeout(8000) },
    );
    const existingMap = new Map<string, { seen: number; correct: number; wrong: number }>();
    if (existingRes.ok) {
      const existingRows = (await existingRes.json()) as Array<Record<string, unknown>>;
      for (const row of existingRows) {
        existingMap.set(String(row.question_id), {
          seen: Number(row.seen_count ?? 0),
          correct: Number(row.correct_count ?? 0),
          wrong: Number(row.wrong_count ?? 0),
        });
      }
    }
    const upsertPayload = results.map((r) => {
      const prev = existingMap.get(r.questionId) ?? { seen: 0, correct: 0, wrong: 0 };
      return {
        client_uid: uid,
        question_id: r.questionId,
        seen_count: prev.seen + 1,
        correct_count: prev.correct + (r.correct ? 1 : 0),
        wrong_count: prev.wrong + (r.correct ? 0 : 1),
        last_result: r.correct,
        last_seen_at: nowIso,
      };
    });
    const upRes = await fetch(
      `${SUPABASE_URL}/rest/v1/user_question_history?on_conflict=client_uid,question_id`,
      {
        method: "POST",
        headers: dbHeaders({ Prefer: "resolution=merge-duplicates,return=minimal" }),
        body: JSON.stringify(upsertPayload),
        signal: AbortSignal.timeout(8000),
      },
    );
    if (!upRes.ok) {
      console.warn("history upsert error", upRes.status);
      return json({ error: "Failed to persist question history" }, 502);
    }
    updatedCount = upsertPayload.length;
  } else {
    console.warn("increment_question_history error", rpcRes.status);
    return json({ error: "Failed to persist question history" }, 502);
  }

  const rawSessionId = typeof body.quizSessionId === "string" ? body.quizSessionId.trim() : "";
  let quizSessionId: string | null = UUID_RE.test(rawSessionId) ? rawSessionId : null;
  if (quizSessionId) {
    const patchRes = await fetch(
      `${SUPABASE_URL}/rest/v1/quiz_sessions?quiz_session_id=eq.${encodeURIComponent(quizSessionId)}&client_uid=eq.${encodeURIComponent(uid)}`,
      {
        method: "PATCH",
        headers: dbHeaders({ Prefer: "return=minimal" }),
        body: JSON.stringify({ score, total, completed_at: nowIso }),
        signal: AbortSignal.timeout(8000),
      },
    );
    if (!patchRes.ok) {
      logEvent("warn", "quiz_session_patch_failed", "", { status: patchRes.status });
    }
  } else {
    const quizId = safeIdOrNull(body.quizId) ?? "quiz-lab-9type";
    const chapterId = safeIdOrNull(body.chapterId);
    const lessonId = safeIdOrNull(body.lessonId);
    const sessRes = await fetch(`${SUPABASE_URL}/rest/v1/quiz_sessions`, {
      method: "POST",
      headers: dbHeaders({ Prefer: "return=representation" }),
      body: JSON.stringify({
        client_uid: uid,
        quiz_id: quizId,
        chapter_id: chapterId,
        lesson_id: lessonId,
        question_ids: qidList,
        score,
        total,
        completed_at: nowIso,
      }),
      signal: AbortSignal.timeout(8000),
    });
    if (sessRes.ok) {
      const created = await sessRes.json();
      if (Array.isArray(created) && created[0]?.quiz_session_id) {
        quizSessionId = String(created[0].quiz_session_id);
      }
    }
  }

  return json({ ok: true, quizSessionId, score, total, updatedCount });
}

Deno.serve(async (req: Request) => {
  const requestId = req.headers.get("x-request-id") ?? crypto.randomUUID();
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: { ...corsHeaders, ...securityHeaders, "x-request-id": requestId } });
  }
  if (!SUPABASE_URL || !SUPABASE_SERVICE_ROLE_KEY) {
    logEvent("error", "config_missing", requestId);
    return json({ error: "Server configuration missing" }, 503, { "x-request-id": requestId });
  }

  const url = new URL(req.url);
  const path = url.pathname.replace(/\/+$/, "");

  if (req.method === "GET") {
    if (path.endsWith("/health")) {
      return json({ ok: true, service: "speakx-questionbank", version: "3.9.6" }, 200, { "x-request-id": requestId });
    }
    if (path.endsWith("/study")) {
      return await handleStudy(req, url);
    }
    return json({ error: "Not found" }, 404, { "x-request-id": requestId });
  }

  if (req.method !== "POST") {
    return json({ error: "Method not allowed" }, 405, { "x-request-id": requestId });
  }

  let body: Record<string, unknown> = {};
  try {
    const rawText = await req.text();
    if (rawText.length > MAX_BODY_BYTES) {
      return json({ error: "Request payload too large" }, 413, { "x-request-id": requestId });
    }
    const parsed = JSON.parse(rawText);
    if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
      body = parsed as Record<string, unknown>;
    }
  } catch {
    return json({ error: "Invalid JSON body" }, 400, { "x-request-id": requestId });
  }

  const action = typeof body.action === "string" ? body.action.trim().toLowerCase() : "";

  if (path.endsWith("/study") || action === "study") {
    return await handleStudy(req, url, body);
  }
  if (path.endsWith("/quiz/next") || action === "quiz_next") {
    return await handleQuizNext(req, body);
  }
  if (path.endsWith("/quiz/submit") || action === "quiz_submit") {
    return await handleQuizSubmit(req, body);
  }
  if (path.endsWith("/health") || action === "health") {
    return json({ ok: true, service: "speakx-questionbank", version: "3.9.6" }, 200, { "x-request-id": requestId });
  }

  return json({ error: "Unknown QuestionBank route" }, 404, { "x-request-id": requestId });
});
