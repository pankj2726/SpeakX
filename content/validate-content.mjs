// Automated validator for SpeakX content/v1/ GitHub datastore packs.
// Runs in CI (`node content/validate-content.mjs`) and locally before every import.
// Enforces Master Build Plan Section 8 quality checks.

import { readFileSync } from "node:fs";
import { resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const packDir = resolve(here, "v1");

function loadJson(name) {
  return JSON.parse(readFileSync(resolve(packDir, name), "utf8"));
}

const errors = [];
const warnings = [];
const check = (cond, msg) => {
  if (!cond) errors.push(msg);
};

const manifest = loadJson("manifest.json");
const chaptersData = loadJson("chapters.json");
const grammarData = loadJson("grammar.json");
const dictData = loadJson("dictionary.json");
const idiomsData = loadJson("idioms.json");
const pronData = loadJson("pronunciation.json");
const questionsData = loadJson("questions.json");

check(manifest.schemaVersion === 1, "manifest.schemaVersion must be 1");
check(typeof manifest.packVersion === "string" && manifest.packVersion.length > 0, "manifest.packVersion required");

const validStatuses = new Set(["draft", "reviewed", "approved"]);
const validQuestionTypes = new Set([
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

function checkNoDuplicateIds(items, label) {
  const seen = new Set();
  for (const item of items) {
    check(typeof item.id === "string" && item.id.trim().length > 0, `${label}: missing id`);
    if (seen.has(item.id)) errors.push(`${label}: duplicate id '${item.id}'`);
    seen.add(item.id);
  }
  return seen;
}

const checkReviewMeta = (item, label) => {
  check(validStatuses.has(item.reviewStatus), `${label}:${item.id}: invalid reviewStatus '${item.reviewStatus}'`);
  if (item.reviewStatus === "approved") {
    check(item.reviewerNote?.trim() || item.batchId?.trim(), `${label}:${item.id}: approved item needs reviewerNote or batchId`);
  }
};

// 1. Dictionary
const dictItems = dictData.items ?? [];
const dictIds = checkNoDuplicateIds(dictItems, "dictionary");
for (const w of dictItems) {
  check(w.english?.trim(), `dictionary:${w.id}: missing english`);
  check(w.hindiMeaning?.trim(), `dictionary:${w.id}: missing hindiMeaning`);
  check(w.hinglishExplanation?.trim(), `dictionary:${w.id}: missing hinglishExplanation`);
  check(w.source?.trim(), `dictionary:${w.id}: missing source`);
  check(w.licence?.trim(), `dictionary:${w.id}: missing licence`);
  checkReviewMeta(w, "dictionary");
}

// 2. Idioms
const idiomItems = idiomsData.items ?? [];
const idiomIds = checkNoDuplicateIds(idiomItems, "idioms");
for (const idm of idiomItems) {
  check(idm.english?.trim(), `idioms:${idm.id}: missing english`);
  check(idm.hindiMeaning?.trim(), `idioms:${idm.id}: missing hindiMeaning`);
  check(idm.hinglishExplanation?.trim(), `idioms:${idm.id}: missing hinglishExplanation`);
  check(idm.source?.trim(), `idioms:${idm.id}: missing source`);
  check(idm.licence?.trim(), `idioms:${idm.id}: missing licence`);
  check(["casual", "formal", "workplace"].includes(idm.register), `idioms:${idm.id}: invalid register '${idm.register}'`);
  checkReviewMeta(idm, "idioms");
}

// 3. Pronunciation
const pronItems = pronData.items ?? [];
checkNoDuplicateIds(pronItems, "pronunciation");
for (const p of pronItems) {
  check(p.word?.trim(), `pronunciation:${p.id}: missing word`);
  check(p.ipa?.trim(), `pronunciation:${p.id}: missing ipa`);
  check(p.artKey?.trim(), `pronunciation:${p.id}: missing artKey for word-matching illustration`);
  check(p.noteEn?.trim() && p.noteHi?.trim(), `pronunciation:${p.id}: missing coaching notes`);
  check(p.source?.trim() && p.licence?.trim(), `pronunciation:${p.id}: missing source/licence`);
  checkReviewMeta(p, "pronunciation");
}

// 4. Grammar
const grammarItems = grammarData.topics ?? [];
checkNoDuplicateIds(grammarItems, "grammar");
for (const g of grammarItems) {
  check(g.title?.trim(), `grammar:${g.id}: missing title`);
  check(Array.isArray(g.rules) && g.rules.length >= 3, `grammar:${g.id}: need at least 3 rules`);
  check(Array.isArray(g.mistakes) && g.mistakes.length >= 2, `grammar:${g.id}: need at least 2 common mistakes`);
  check(Array.isArray(g.practice) && g.practice.length >= 3, `grammar:${g.id}: need at least 3 practice questions`);
  check(g.source?.trim() && g.licence?.trim(), `grammar:${g.id}: missing source/licence`);
  checkReviewMeta(g, "grammar");
  for (const q of g.practice ?? []) {
    check(Array.isArray(q.options) && q.options.length >= 3, `grammar:${g.id}: practice question needs >=3 options`);
    check(Number.isInteger(q.answerIndex) && q.answerIndex >= 0 && q.answerIndex < q.options.length, `grammar:${g.id}: invalid answerIndex`);
    check(q.explanationEn?.trim() && q.explanationHi?.trim(), `grammar:${g.id}: practice question missing explanations`);
  }
}

// 5. Chapters & Lessons
const chapters = chaptersData.chapters ?? [];
checkNoDuplicateIds(chapters, "chapters");
const allLessons = chapters.flatMap((c) => c.lessons ?? []);
checkNoDuplicateIds(allLessons, "lessons");
const allItemIds = new Set([...dictIds, ...idiomIds]);
for (const ch of chapters) {
  check(ch.title?.trim() && ch.level?.trim(), `chapters:${ch.id}: missing title or level`);
  check(Array.isArray(ch.lessons) && ch.lessons.length > 0, `chapters:${ch.id}: must have lessons`);
  for (const l of ch.lessons ?? []) {
    check(l.title?.trim() && l.summary?.trim(), `lesson:${l.id}: missing title or summary`);
    check(Array.isArray(l.objectives) && l.objectives.length >= 2, `lesson:${l.id}: need >=2 objectives`);
    check(Array.isArray(l.keyPoints) && l.keyPoints.length >= 2, `lesson:${l.id}: need >=2 keyPoints`);
    check(l.hindiTip?.trim(), `lesson:${l.id}: missing hindiTip`);
    check(l.source?.trim() && l.licence?.trim(), `lesson:${l.id}: missing source/licence`);
    for (const refId of l.itemIds ?? []) {
      if (!allItemIds.has(refId)) warnings.push(`lesson:${l.id}: itemId '${refId}' not found in dictionary/idioms`);
    }
  }
}

// 6. Questions
const questions = questionsData.items ?? [];
const questionIds = checkNoDuplicateIds(questions, "questions");
const seenPrompts = new Set();
check(questions.length >= 5000, `questions: expected >= 5000 unique questions, got ${questions.length}`);
for (const ch of chapters) {
  for (const l of ch.lessons ?? []) {
    for (const qid of l.questionIds ?? []) {
      check(questionIds.has(qid), `lesson:${l.id}: questionId '${qid}' not found in questions.json`);
    }
  }
}
for (const q of questions) {
  check(validQuestionTypes.has(q.type), `questions:${q.id}: invalid type '${q.type}'`);
  check(q.prompt?.trim(), `questions:${q.id}: missing prompt`);
  const normPrompt = (q.prompt ?? "").trim().toLowerCase();
  if (seenPrompts.has(normPrompt)) {
    errors.push(`questions:${q.id}: duplicate normalized prompt '${q.prompt}'`);
  }
  seenPrompts.add(normPrompt);
  check(q.explanationEn?.trim(), `questions:${q.id}: empty explanationEn`);
  check(q.explanationHi?.trim(), `questions:${q.id}: empty explanationHi`);
  check(q.source?.trim() && q.licence?.trim(), `questions:${q.id}: missing source/licence`);
  checkReviewMeta(q, "questions");
  if (["multiple_choice", "fill_in_the_blank", "idiom_in_context", "error_correction", "listening_tts"].includes(q.type)) {
    check(Array.isArray(q.options) && q.options.length >= 3, `questions:${q.id}: needs >=3 options (1 correct + >=2 distractors)`);
    check(new Set(q.options).size === q.options.length, `questions:${q.id}: duplicate options`);
    check(typeof q.correctAnswer === "string" && q.options.includes(q.correctAnswer), `questions:${q.id}: correctAnswer must match one option`);
  }
  if (q.type === "reorder_words") {
    check(Array.isArray(q.tokens) && q.tokens.length >= 3, `questions:${q.id}: reorder_words needs >=3 tokens`);
    check(typeof q.correctAnswer === "string" && q.correctAnswer.trim().length > 0, `questions:${q.id}: reorder_words needs correctAnswer`);
  }
  if (q.type === "match_pairs") {
    check(Array.isArray(q.pairs) && q.pairs.length >= 3, `questions:${q.id}: match_pairs needs >=3 pairs`);
  }
}

console.log(`SpeakX content/v1 validation: ${chapters.length} chapters, ${allLessons.length} lessons, ${grammarItems.length} grammar topics, ${dictItems.length} dictionary words, ${idiomItems.length} idioms, ${pronItems.length} pronunciation words, ${questions.length} questions.`);
if (warnings.length > 0) {
  console.warn(`Warnings (${warnings.length}):`);
  for (const w of warnings) console.warn("  WARN:", w);
}
if (errors.length > 0) {
  console.error(`ERRORS (${errors.length}):`);
  for (const e of errors) console.error("  FAIL:", e);
  process.exit(1);
}
console.log("CONTENT VALIDATION PASSED.");
