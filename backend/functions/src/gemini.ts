// Minimal Gemini REST client for the SpeakX backend.
//
// Uses the Gemini Developer API with a server-side key (the GEMINI_API_KEY secret). The key
// never ships in the Android app. Model names are tried in order so a retired model degrades
// to the next one instead of breaking the feature.

import type { LlmClient } from "./handlers.ts";

const ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models";
const DEFAULT_MODELS = ["gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-2.5-flash"];
const TTS_MODELS = ["gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-3.1-flash-tts-preview"];
const REQUEST_TIMEOUT_MS = 25_000;

export function parseModelList(raw: string | undefined): string[] {
  const models = (raw ?? "")
    .split(",")
    .map((m) => m.trim())
    .filter((m) => /^[a-zA-Z0-9.\-_]+$/.test(m));
  return models.length > 0 ? models : DEFAULT_MODELS;
}

/** Pulls the first JSON object out of a model reply, tolerating ```json fences. */
export function extractJson(text: string): unknown {
  const cleaned = text.replace(/```(?:json)?/gi, "").trim();
  const start = cleaned.indexOf("{");
  const end = cleaned.lastIndexOf("}");
  if (start < 0 || end <= start) {
    throw new Error("Model reply did not contain JSON.");
  }
  return JSON.parse(cleaned.slice(start, end + 1));
}

export function createGeminiClient(
  apiKey: string,
  models: string[] = DEFAULT_MODELS,
  fetchImpl: typeof fetch = fetch,
): LlmClient {
  return {
    async generateJson(prompt, audio) {
      const parts: unknown[] = [{ text: prompt }];
      if (audio) {
        parts.push({ inlineData: { mimeType: audio.mimeType, data: audio.base64 } });
      }
      const body = JSON.stringify({
        contents: [{ role: "user", parts }],
        generationConfig: { responseMimeType: "application/json", temperature: 0.4 },
      });

      let lastError: unknown = new Error("No Gemini model configured.");
      for (const model of models) {
        try {
          const res = await fetchImpl(`${ENDPOINT}/${model}:generateContent`, {
            method: "POST",
            headers: { "content-type": "application/json", "x-goog-api-key": apiKey },
            body,
            signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
          });
          if (!res.ok) {
            lastError = new Error(`Gemini ${model} returned HTTP ${res.status}.`);
            // Auth and quota problems will not improve on another model name.
            if (res.status === 401 || res.status === 403) break;
            continue;
          }
          const data = (await res.json()) as {
            candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
          };
          const text = (data.candidates?.[0]?.content?.parts ?? [])
            .map((p) => p.text ?? "")
            .join("");
          return extractJson(text);
        } catch (err) {
          lastError = err;
        }
      }
      throw lastError;
    },

    async synthesizeSpeech(text, voiceName, slow = false) {
      const pace = slow ? "slowly and clearly at a learner's pace" : "warmly, clearly, and naturally";
      const prompt = `Say the exact text inside quotes verbatim (${pace}). Support natural English and Hinglish pronunciation. Do not add extra words:\n"${text}"`;
      const body = JSON.stringify({
        contents: [{ role: "user", parts: [{ text: prompt }] }],
        generationConfig: {
          responseModalities: ["AUDIO"],
          speechConfig: {
            voiceConfig: {
              prebuiltVoiceConfig: { voiceName },
            },
          },
        },
      });
      let lastError: unknown = new Error("No Gemini TTS model available.");
      for (const model of TTS_MODELS) {
        try {
          const res = await fetchImpl(`${ENDPOINT}/${model}:generateContent`, {
            method: "POST",
            headers: { "content-type": "application/json", "x-goog-api-key": apiKey },
            body,
            signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
          });
          if (!res.ok) {
            lastError = new Error(`Gemini TTS ${model} returned HTTP ${res.status}.`);
            if (res.status === 401 || res.status === 403) break;
            continue;
          }
          const data = (await res.json()) as {
            candidates?: Array<{
              content?: { parts?: Array<{ inlineData?: { mimeType?: string; data?: string } }> };
            }>;
          };
          const part = (data.candidates?.[0]?.content?.parts ?? []).find(
            (p) => p.inlineData?.data && p.inlineData.mimeType?.startsWith("audio/"),
          )?.inlineData;
          if (!part?.data) {
            lastError = new Error(`Gemini TTS ${model} returned no audio.`);
            continue;
          }
          return {
            mimeType: part.mimeType ?? "audio/wav",
            audioBase64: part.data,
            model,
          };
        } catch (err) {
          lastError = err;
        }
      }
      throw lastError;
    },
  };
}
