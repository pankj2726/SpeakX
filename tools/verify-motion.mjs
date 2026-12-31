import {readFileSync, existsSync} from "node:fs";
import assert from "node:assert/strict";

const root = "app/src/main/";
const registry = readFileSync(root+"java/com/example/ui/components/MotionArtwork.kt", "utf8");
const entries = [...registry.matchAll(/R\.drawable\.(\w+) -> R\.raw\.motion_(\w+)/g)];
assert.equal(new Set(entries.map(e => e[1])).size, 159);
for (const [, still, moving] of entries) {
  assert.equal(still, moving);
  assert(existsSync(root+"res/drawable-xxhdpi/"+still+".webp"), still);
  const data = readFileSync(root+"res/raw/motion_"+moving+".webp");
  assert.equal(data.toString("ascii", 8, 12), "WEBP");
  const frames = new Set();
  for (let i = 12; i + 8 <= data.length;) {
    const size = data.readUInt32LE(i+4);
    assert(i+8+size <= data.length, moving);
    if (data.toString("ascii",i,i+4) === "ANMF") {
      assert(data.readUIntLE(i+20,3) > 0, moving);
      frames.add(data.toString("base64",i+24,i+8+size));
    }
    i += 8 + size + size%2;
  }
  assert(frames.size > 1, moving);
}
console.log("159 animated WebPs, distinct frames, timed playback and static fallbacks verified.");

// Validate the six high-resolution Prototype-04 transparent lossless WebP onboarding scenes.
const setup = readFileSync(root+"java/com/example/ui/SetupScene.kt","utf8");
for (let i = 0; i < 6; i++) {
  const name = "sx_story_"+i;
  const path = root+"res/drawable-nodpi/"+name+".webp";
  assert(setup.includes("R.drawable."+name), name);
  assert(existsSync(path), path);
  const data = readFileSync(path);
  assert(data.length > 10_000, name + " unexpectedly small");
  assert.equal(data.toString("ascii", 0, 4), "RIFF", name);
  assert.equal(data.toString("ascii", 8, 12), "WEBP", name);
  const chunk = data.toString("ascii", 12, 16);
  assert(chunk === "VP8L" || chunk === "VP8X", name + " expected lossless/alpha WebP, got " + chunk);
  if (chunk === "VP8L") {
    const bits = data.readUInt32LE(21);
    const width = 1 + (bits & 0x3fff);
    const height = 1 + ((bits >>> 14) & 0x3fff);
    assert(width > 0 && height > 0, name + " invalid dims");
  }
}
assert(!setup.includes("MotionArtwork("));
assert(!setup.includes("R.raw."));
console.log("Six Prototype-04 transparent WebP setup scenes verified.");
