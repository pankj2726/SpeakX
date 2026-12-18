import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const contentDir = path.resolve(import.meta.dirname);

function readJson(relPath) {
  return JSON.parse(fs.readFileSync(path.join(contentDir, relPath), "utf8"));
}

test("voices-v1.json defines 6-8 AI voices with >=3 female, >=3 male, and AI disclosure", () => {
  const data = readJson("voices/voices-v1.json");
  assert.ok(Array.isArray(data.voices));
  assert.ok(data.voices.length >= 6 && data.voices.length <= 8);
  const females = data.voices.filter((v) => v.gender === "female").length;
  const males = data.voices.filter((v) => v.gender === "male").length;
  assert.ok(females >= 3, `Expected >=3 female voices, got ${females}`);
  assert.ok(males >= 3, `Expected >=3 male voices, got ${males}`);
  assert.ok(data.voices.some((v) => v.hinglishCodeMixCapable === true));
  for (const v of data.voices) {
    assert.equal(v.isAiGenerated, true);
    assert.ok(v.id && v.displayName && v.accentLabel && v.sampleClipRef);
  }
});

test("launch-catalog-v1.json has 120 lesson briefs (3 registers x 4 levels x 10 lessons) valid against lesson-brief.schema.json", () => {
  const schema = readJson("schemas/lesson-brief.schema.json");
  const catalog = readJson("curriculum/launch-catalog-v1.json");
  assert.equal(catalog.version, "1.0.0");
  assert.equal(catalog.lessons.length, 120);

  const registers = ["casual_and_friends", "business_and_office", "interview"];
  const levels = ["A1", "A2", "B1", "B2"];
  const required = new Set(schema.required);
  const allowedProps = new Set(Object.keys(schema.properties));

  const seenIds = new Set();
  for (const reg of registers) {
    for (const lvl of levels) {
      const subset = catalog.lessons.filter(
        (entry) => entry.brief.register === reg && entry.brief.level === lvl
      );
      assert.equal(subset.length, 10, `Expected 10 lessons for ${reg}/${lvl}, got ${subset.length}`);
    }
  }

  for (const entry of catalog.lessons) {
    assert.ok(["reviewed", "brief_ready"].includes(entry.status));
    const b = entry.brief;
    assert.ok(!seenIds.has(b.id), `Duplicate lesson id: ${b.id}`);
    seenIds.add(b.id);

    for (const reqKey of required) {
      assert.ok(reqKey in b, `Missing required key ${reqKey} in ${b.id}`);
    }
    for (const key of Object.keys(b)) {
      assert.ok(allowedProps.has(key), `Unexpected extra property ${key} in ${b.id}`);
    }
    assert.ok(schema.properties.register.enum.includes(b.register));
    assert.ok(schema.properties.level.enum.includes(b.level));
    assert.ok(Array.isArray(b.vocabulary_list) && b.vocabulary_list.length >= 3 && b.vocabulary_list.length <= 12);
    assert.ok(Number.isInteger(b.target_duration_minutes) && b.target_duration_minutes >= 6 && b.target_duration_minutes <= 8);
  }
});

test("Golden datasets meet Section 14.2 counts and Section 4.2 voice bake-off suite", () => {
  const hinglish = readJson("testdata/codemixed-hinglish-50.json");
  assert.ok(hinglish.items.length >= 50, `Expected >=50 Hinglish items, got ${hinglish.items.length}`);
  for (const item of hinglish.items) {
    assert.ok(item.id && item.utterance && item.intent && item.register && item.expected_handling && item.target_english);
  }

  const registerSet = readJson("testdata/register-200.json");
  assert.ok(registerSet.items.length >= 200, `Expected >=200 register items, got ${registerSet.items.length}`);
  const allowedReg = new Set(["casual", "family", "formal", "business", "interview", "mixed"]);
  for (const item of registerSet.items) {
    assert.ok(item.id && item.sentence && allowedReg.has(item.register) && item.reason);
  }

  const bakeoff = readJson("testdata/voice-bakeoff-20.json");
  assert.equal(bakeoff.items.length, 20);
});

test("Prompt library and schemas are present and valid JSON/text", () => {
  for (const s of ["lesson-brief.schema.json", "turn-analysis.schema.json", "lesson-grader.schema.json"]) {
    const parsed = readJson(`schemas/${s}`);
    assert.equal(parsed.type, "object");
  }
  for (const p of [
    "tutor-system-v1.txt",
    "minor-mode-addendum-v1.txt",
    "turn-analysis-v1.txt",
    "lesson-grader-v1.txt",
    "daily-plan-v1.txt",
    "lesson-content-v1.txt",
    "session-report-v1.txt",
  ]) {
    const text = fs.readFileSync(path.join(contentDir, "prompts", p), "utf8");
    assert.ok(text.trim().length > 60, `Prompt ${p} unexpectedly short`);
  }
});
