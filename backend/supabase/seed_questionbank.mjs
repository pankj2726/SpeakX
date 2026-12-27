// Idempotent bulk seeder for SpeakX QuestionBank & Curriculum in Supabase.
// Usage: SUPABASE_URL="https://<ref>.supabase.co" SUPABASE_SERVICE_ROLE_KEY="<key>" node backend/supabase/seed_questionbank.mjs
// Reads strictly from content/v1/chapters.json and content/v1/questions.json (zero hardcoded secrets).

import { readFileSync } from "node:fs";
import { resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const packDir = resolve(here, "../../content/v1");

const SUPABASE_URL = (process.env.SUPABASE_URL ?? "").trim().replace(/\/+$/, "");
const SERVICE_KEY = (process.env.SUPABASE_SERVICE_ROLE_KEY ?? "").trim();

if (!SUPABASE_URL || !SERVICE_KEY) {
  console.error("Set SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY in your environment before running.");
  process.exit(1);
}

async function upsert(table, rows, conflictCol = "id") {
  const res = await fetch(`${SUPABASE_URL}/rest/v1/${table}?on_conflict=${conflictCol}`, {
    method: "POST",
    headers: {
      apikey: SERVICE_KEY,
      Authorization: `Bearer ${SERVICE_KEY}`,
      "Content-Type": "application/json",
      Prefer: "resolution=merge-duplicates,return=minimal",
    },
    body: JSON.stringify(rows),
  });
  if (!res.ok) {
    const body = await res.text();
    throw new Error(`Upsert ${table} failed (${res.status}): ${body.slice(0, 400)}`);
  }
}

const chaptersRaw = JSON.parse(readFileSync(resolve(packDir, "chapters.json"), "utf8"));
const questionsRaw = JSON.parse(readFileSync(resolve(packDir, "questions.json"), "utf8"));

const chapterRows = (chaptersRaw.chapters ?? []).map((ch, idx) => ({
  id: ch.id,
  sort_order: Number(ch.order ?? idx + 1),
  cefr_level: ch.level ?? "A1",
  title: ch.title ?? "",
  description: ch.description ?? "",
  goal_tags: Array.isArray(ch.goalTags) ? ch.goalTags : [],
  color_token: ch.colorToken ?? "butter",
}));

const lessonRows = [];
for (const ch of chaptersRaw.chapters ?? []) {
  (ch.lessons ?? []).forEach((l, lIdx) => {
    lessonRows.push({
      id: l.id,
      chapter_id: ch.id,
      sort_order: lIdx + 1,
      title: l.title ?? "",
      minutes: Number(l.minutes ?? 5),
      summary: l.summary ?? "",
      topic: l.topic ?? "",
      objectives: Array.isArray(l.objectives) ? l.objectives : [],
      key_points: Array.isArray(l.keyPoints) ? l.keyPoints : [],
      examples: Array.isArray(l.examples) ? l.examples : [],
      hindi_tip: l.hindiTip ?? "",
      speak_prompt: l.speakPrompt ?? "",
      study_notes: l.studyNotes ?? {},
    });
  });
}

console.log(`Seeding ${chapterRows.length} chapters & ${lessonRows.length} lessons...`);
await upsert("curriculum_chapters", chapterRows);
await upsert("curriculum_lessons", lessonRows);

const questionRows = (questionsRaw.items ?? []).map((q) => ({
  id: q.id,
  chapter_id: q.chapterId ?? "ch-general",
  lesson_id: q.lessonId ?? "",
  quiz_id: q.quizId ?? (q.lessonId ? `quiz-${q.lessonId}` : "quiz-lab-9type"),
  type: q.type,
  prompt: q.prompt ?? "",
  options: Array.isArray(q.options) ? q.options : [],
  correct_answer: q.correctAnswer ?? "",
  tokens: Array.isArray(q.tokens) ? q.tokens : [],
  pairs: Array.isArray(q.pairs) ? q.pairs : [],
  spoken_text: q.spokenText ?? "",
  explanation_en: q.explanationEn ?? "",
  explanation_hi: q.explanationHi ?? "",
  difficulty: q.difficulty ?? "A1",
  tags: Array.isArray(q.tags) ? q.tags : [],
  source: q.source ?? "SpeakX Original",
  licence: q.licence ?? "CC BY-SA 4.0",
  review_status: q.reviewStatus ?? "approved",
  batch_id: q.batchId ?? "batch-v370",
}));

const BATCH = 250;
let done = 0;
for (let i = 0; i < questionRows.length; i += BATCH) {
  const slice = questionRows.slice(i, i + BATCH);
  await upsert("question_bank", slice);
  done += slice.length;
  console.log(`Seeded question_bank: ${done} / ${questionRows.length}`);
}

console.log("QuestionBank seed complete.");
