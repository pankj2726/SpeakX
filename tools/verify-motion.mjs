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
