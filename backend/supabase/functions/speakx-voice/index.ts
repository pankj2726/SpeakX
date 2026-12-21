import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { GLOBAL_GUARDRAILS, cleanSpokenText, getPersona } from "./skills/guardrailSkill.ts";
import { buildBilingualSkillPrompt } from "./skills/bilingualSkill.ts";
import { buildPronunciationSkillPrompt } from "./skills/pronunciationSkill.ts";
import { buildRoleplaySkillPrompt } from "./skills/roleplaySkill.ts";
import { loadCoachMemory, saveCoachMemory } from "./skills/memorySkill.ts";

const GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models";
const CHAT_MODELS = ["gemini-2.5-flash", "gemini-3.5-flash-lite", "gemini-3.8-flash"];
const TTS_MODELS = ["gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-2.5-flash-preview-tts"];

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-gemini-key",
};

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

async function synthesizeTts(apiKey: string, text: string, voiceName: string) {
  const spoken = cleanSpokenText(text);
  if (!spoken) return null;
  const payload = {
    contents: [{ parts: [{ text: spoken }] }],
    generationConfig: {
      responseModalities: ["AUDIO"],
      speechConfig: {
        voiceConfig: { prebuiltVoiceConfig: { voiceName } },
      },
    },
  };

  for (const model of TTS_MODELS) {
    try {
      const res = await fetch(`${GEMINI_BASE}/${model}:generateContent`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify(payload),
      });
      if (!res.ok) continue;
      const body = await res.json();
      const parts = body?.candidates?.[0]?.content?.parts ?? [];
      for (const p of parts) {
        const inline = p?.inlineData;
        if (inline?.mimeType?.startsWith("audio/") && inline?.data) {
          return { audioBase64: inline.data, mimeType: inline.mimeType, model };
        }
      }
    } catch (_) {
      // try next model
    }
  }
  return null;
}

async function callGeminiJson(apiKey: string, parts: unknown[]) {
  const payload = {
    contents: [{ role: "user", parts }],
    generationConfig: { responseMimeType: "application/json", temperature: 0.65 },
  };
  for (const model of CHAT_MODELS) {
    try {
      const res = await fetch(`${GEMINI_BASE}/${model}:generateContent`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify(payload),
      });
      if (!res.ok) continue;
      const body = await res.json();
      const raw = body?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
      const start = raw.indexOf("{");
      const end = raw.lastIndexOf("}");
      if (start < 0 || end <= start) continue;
      return JSON.parse(raw.slice(start, end + 1));
    } catch (_) {
      // try next model
    }
  }
  return null;
}

function composeCoachPrompt(coachId: string, nickname: string, customPrompt: string): string {
  const persona = getPersona(coachId);
  return [
    persona.roleInstruction,
    persona.forbiddenBehavior,
    customPrompt,
    buildBilingualSkillPrompt(nickname, persona.accentLock),
    buildPronunciationSkillPrompt(coachId),
    buildRoleplaySkillPrompt(coachId),
    GLOBAL_GUARDRAILS,
  ]
    .filter(Boolean)
    .join("\n");
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  try {
    const body = await req.json();
    const apiKey = (Deno.env.get("GEMINI_API_KEY") || req.headers.get("x-gemini-key") || "").trim();
    if (!apiKey) return json({ error: "Missing GEMINI_API_KEY" }, 500);

    const action = String(body.action || "tts");
    const coachId = String(body.coachId || "arpana").toLowerCase();
    const persona = getPersona(coachId);
    // Hardcode voice strictly to the coach persona's assigned gender/voice.
    const voiceName = persona.voiceName;
    const nickname = String(body.nickname || "friend").trim() || "friend";
    const clientUid = String(body.clientUid || "").trim();

    if (action === "tts") {
      const text = String(body.text || "").trim();
      if (!text) return json({ error: "Empty text" }, 400);
      const tts = await synthesizeTts(apiKey, text, voiceName);
      if (!tts) return json({ error: "TTS unavailable" }, 502);
      return json({ ...tts, voiceName });
    }

    const systemBlock = composeCoachPrompt(coachId, nickname, String(body.systemPrompt || "").trim());

    if (action === "start_session") {
      const mem = await loadCoachMemory(clientUid, coachId);
      const hasMemory = mem.summary.length > 0 || mem.recentTurns.length > 0;
      const historyBlock = mem.recentTurns.map((t) => `${t.speaker}: ${t.content}`).join("\n");
      const prompt = hasMemory
        ? `${systemBlock}\nSaved memory: ${mem.summary}\nRecent turns:\n${historyBlock}\n` +
          `Task: Welcome ${nickname} back warmly in character, briefly reference where you left off last time, and ask one fresh follow-up question to continue. ` +
          `Return strict JSON: {"replyText":"...","mood":"smile|laugh|encourage|celebrate|curious","gesture":"wave|smile|nod|sparkle|thumbs_up"}`
        : `${systemBlock}\n` +
          `Task: This is your first conversation with ${nickname}. Introduce yourself as ${persona.name}, clearly explain your coaching role (${persona.styleLabel}) in 1 short warm sentence, and ask one inviting opening question in character. ` +
          `Return strict JSON: {"replyText":"...","mood":"smile|laugh|encourage|curious","gesture":"wave|sparkle|nod"}`;

      const parsed = await callGeminiJson(apiKey, [{ text: prompt }]);
      const replyText =
        cleanSpokenText(String(parsed?.replyText ?? "")) ||
        `Hey ${nickname}! I'm ${persona.name}. Ready to practice ${persona.styleLabel} together today?`;
      const mood = String(parsed?.mood ?? "smile");
      const gesture = String(parsed?.gesture ?? "wave");

      await saveCoachMemory(
        clientUid,
        coachId,
        [{ speaker: "TUTOR", content: replyText, mood }],
        mem.summary || `Started ${persona.name} (${persona.styleLabel}) session with ${nickname}.`,
        mem.turnCount
      );

      const tts = await synthesizeTts(apiKey, replyText, voiceName);
      return json({
        replyText,
        mood,
        gesture,
        hasMemory,
        audioBase64: tts?.audioBase64 ?? "",
        mimeType: tts?.mimeType ?? "",
        voiceName,
      });
    }

    if (action === "live_turn") {
      const audioBase64 = String(body.audioBase64 || "");
      const mimeType = String(body.mimeType || "audio/wav");
      if (!audioBase64) return json({ error: "Missing audioBase64" }, 400);

      const mem = await loadCoachMemory(clientUid, coachId);
      const historyBlock = mem.recentTurns.map((t) => `${t.speaker}: ${t.content}`).join("\n");
      const instruction =
        `${systemBlock}\n` +
        (mem.summary ? `Memory summary so far: ${mem.summary}\n` : "") +
        (historyBlock ? `Recent conversation:\n${historyBlock}\n` : "") +
        `Listen to the learner's audio (English, Hindi, or Hinglish) and respond strictly in character. ` +
        `Return strict JSON: {"userTranscript":"short transcript","replyText":"1-2 natural sentences + 1 follow-up","mood":"smile|laugh|encourage|think|celebrate|curious","gesture":"nod|thumbs_up|sparkle|clap|lean_in|wave","memorySummary":"1-sentence updated memory of what ${nickname} talked about and is practicing"}`;

      const parsed = await callGeminiJson(apiKey, [
        { text: instruction },
        { inlineData: { mimeType, data: audioBase64 } },
      ]);
      if (!parsed) return json({ error: "Chat generation failed" }, 502);

      const userTranscript = String(parsed.userTranscript ?? "").trim();
      const replyText =
        cleanSpokenText(String(parsed.replyText ?? "")) || `Nice try, ${nickname}! Tell me a bit more.`;
      const mood = String(parsed.mood ?? "smile");
      const gesture = String(parsed.gesture ?? "nod");
      const nextSummary = String(parsed.memorySummary ?? mem.summary).trim();

      await saveCoachMemory(
        clientUid,
        coachId,
        [
          ...(userTranscript ? [{ speaker: "USER", content: userTranscript, mood: "listen" }] : []),
          { speaker: "TUTOR", content: replyText, mood },
        ],
        nextSummary,
        mem.turnCount
      );

      const tts = await synthesizeTts(apiKey, replyText, voiceName);
      return json({
        userTranscript,
        replyText,
        mood,
        gesture,
        audioBase64: tts?.audioBase64 ?? "",
        mimeType: tts?.mimeType ?? "",
        voiceName,
      });
    }

    return json({ error: "Unknown action" }, 400);
  } catch (err) {
    return json({ error: String(err) }, 500);
  }
});
