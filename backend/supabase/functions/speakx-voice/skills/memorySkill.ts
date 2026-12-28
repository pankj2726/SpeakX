import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

export interface CoachMemoryState {
  summary: string;
  turnCount: number;
  userTurnCount: number;
  recentTurns: Array<{ speaker: string; content: string }>;
}

export function getSupabaseAdmin() {
  const url = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (!url || !serviceKey) return null;
  return createClient(url, serviceKey, { auth: { persistSession: false } });
}

export async function getServerGeminiKey(): Promise<string> {
  const envKey = (Deno.env.get("GEMINI_API_KEY") ?? "").trim();
  if (envKey) return envKey;
  const sb = getSupabaseAdmin();
  if (!sb) return "";
  const { data } = await sb
    .from("app_secrets")
    .select("api_key")
    .eq("id", "gemini")
    .maybeSingle();
  return String(data?.api_key ?? "").trim();
}

export async function provisionUserVoiceAccount(
  clientUid: string,
  isGuest: boolean,
  preferredVoice: string
): Promise<{ connectionToken: string; preferredVoice: string } | null> {
  const sb = getSupabaseAdmin();
  const safeUid = clientUid.trim() || "guest";
  if (!sb) return null;
  const { data: existing } = await sb
    .from("user_voice_accounts")
    .select("connection_token, preferred_voice")
    .eq("client_uid", safeUid)
    .maybeSingle();
  if (existing?.connection_token) {
    await sb
      .from("user_voice_accounts")
      .update({ updated_at: new Date().toISOString(), is_guest: isGuest })
      .eq("client_uid", safeUid);
    return {
      connectionToken: String(existing.connection_token),
      preferredVoice: String(existing.preferred_voice || preferredVoice || "kore"),
    };
  }
  const token = `sx_${crypto.randomUUID().replaceAll("-", "")}`;
  await sb.from("user_voice_accounts").upsert(
    {
      client_uid: safeUid,
      connection_token: token,
      is_guest: isGuest,
      preferred_voice: preferredVoice || "kore",
      updated_at: new Date().toISOString(),
    },
    { onConflict: "client_uid" }
  );
  return { connectionToken: token, preferredVoice: preferredVoice || "kore" };
}

export async function loadCoachMemory(
  clientUid: string,
  coachId: string
): Promise<CoachMemoryState> {
  const sb = getSupabaseAdmin();
  if (!sb || !clientUid) return { summary: "", turnCount: 0, userTurnCount: 0, recentTurns: [] };
  const [{ data: mem }, { data: turns }, { count: userCount }] = await Promise.all([
    sb
      .from("coach_memories")
      .select("memory_summary, turn_count")
      .eq("client_uid", clientUid)
      .eq("coach_id", coachId)
      .maybeSingle(),
    sb
      .from("coach_turns")
      .select("speaker, content")
      .eq("client_uid", clientUid)
      .eq("coach_id", coachId)
      .order("created_at", { ascending: false })
      .limit(8),
    sb
      .from("coach_turns")
      .select("id", { count: "exact", head: true })
      .eq("client_uid", clientUid)
      .eq("coach_id", coachId)
      .eq("speaker", "USER"),
  ]);
  const userTurnCount = Number(userCount ?? 0);
  if (userTurnCount <= 0) {
    return { summary: "", turnCount: 0, userTurnCount: 0, recentTurns: [] };
  }
  return {
    summary: String(mem?.memory_summary ?? ""),
    turnCount: Number(mem?.turn_count ?? 0),
    userTurnCount,
    recentTurns: (turns ?? []).reverse().map((t) => ({
      speaker: String(t.speaker),
      content: String(t.content),
    })),
  };
}

export interface QuotaCheckResult {
  allowed: boolean;
  usedCount: number;
  dailyLimit: number;
}

export async function consumeDailyVoiceQuota(
  clientUid: string,
  kind: string,
  dailyLimit: number
): Promise<QuotaCheckResult | null> {
  const sb = getSupabaseAdmin();
  if (!sb || !clientUid) return null;
  const { data, error } = await sb.rpc("consume_voice_quota", {
    p_client_uid: clientUid,
    p_kind: kind,
    p_daily_limit: dailyLimit,
  });
  if (error || !Array.isArray(data) || data.length === 0) {
    console.warn("Quota check failed", kind, error?.code ?? "empty");
    return null;
  }
  const row = data[0];
  return {
    allowed: Boolean(row.allowed),
    usedCount: Number(row.used_count ?? 0),
    dailyLimit: Number(row.daily_limit ?? dailyLimit),
  };
}

export async function saveCoachMemory(
  clientUid: string,
  coachId: string,
  newTurns: Array<{ speaker: string; content: string; mood?: string }>,
  summary: string,
  prevCount: number
): Promise<void> {
  const sb = getSupabaseAdmin();
  if (!sb || !clientUid) return;
  if (newTurns.length > 0) {
    const { error: turnErr } = await sb.from("coach_turns").insert(
      newTurns.map((t) => ({
        client_uid: clientUid,
        coach_id: coachId,
        speaker: t.speaker,
        content: t.content,
        mood: t.mood ?? "smile",
      }))
    );
    if (turnErr) console.warn("coach_turns insert failed", turnErr.code ?? "unknown");
  }
  const { error: memErr } = await sb.from("coach_memories").upsert(
    {
      client_uid: clientUid,
      coach_id: coachId,
      memory_summary: summary,
      turn_count: prevCount + newTurns.length,
      updated_at: new Date().toISOString(),
    },
    { onConflict: "client_uid,coach_id" }
  );
  if (memErr) console.warn("coach_memories upsert failed", memErr.code ?? "unknown");
}
