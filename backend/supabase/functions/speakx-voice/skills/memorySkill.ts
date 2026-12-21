import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

export interface CoachMemoryState {
  summary: string;
  turnCount: number;
  userTurnCount: number;
  recentTurns: Array<{ speaker: string; content: string }>;
}

function getSupabaseAdmin() {
  const url = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceKey =
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  if (!url || !serviceKey) return null;
  return createClient(url, serviceKey, { auth: { persistSession: false } });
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
    await sb.from("coach_turns").insert(
      newTurns.map((t) => ({
        client_uid: clientUid,
        coach_id: coachId,
        speaker: t.speaker,
        content: t.content,
        mood: t.mood ?? "smile",
      }))
    );
  }
  await sb.from("coach_memories").upsert(
    {
      client_uid: clientUid,
      coach_id: coachId,
      memory_summary: summary,
      turn_count: prevCount + newTurns.length,
      updated_at: new Date().toISOString(),
    },
    { onConflict: "client_uid,coach_id" }
  );
}
