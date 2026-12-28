import { after, before, test } from "node:test";
import { readFileSync } from "node:fs";
import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { doc, getDoc, deleteDoc, getDocs, collection, updateDoc, setDoc, serverTimestamp, deleteField } from "firebase/firestore";

let env, user, journal, stranger;
const path = "users/alice/journals/v1";
before(async () => {
  if (!process.env.FIRESTORE_EMULATOR_HOST?.match(/^(localhost|127\.0\.0\.1):\d+$/)) throw Error("Local emulator required");
  env = await initializeTestEnvironment({
    projectId: "demo-speakx-legacy",
    firestore: { rules: readFileSync(new URL("./journal-v1.fixture.rules", import.meta.url), "utf8") }
  });
  user = env.authenticatedContext("alice").firestore();
  journal = doc(user, path);
  stranger = doc(env.authenticatedContext("bob").firestore(), path);
});
after(async () => { await env?.cleanup(); });
const profile = () => ({
  userId: "alice", displayName: "Learner", email: "", isGuest: true, avatarId: 4,
  anchorLanguage: "HINDI", goals: [], dailyMinutes: 15, cefrLevel: "A1", onboardingCompleted: false,
  streakDays: 0, lastActiveDate: "", totalSeconds: 0, totalSessions: 0, daily: {},
  skills: { speaking: 0, grammar: 0, vocabulary: 0 }, weekKey: "", weekStartScore: 0,
  completedLessons: [], slowSpeech: false, reducedMotion: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
});
test("owner can bootstrap a journal without an old parent profile", async () => {
  await assertSucceeds(getDoc(journal));
  await assertFails(setDoc(journal, {...profile(), admin: true}));
  await assertFails(setDoc(journal, {...profile(), userId: "bob"}));
  await assertSucceeds(setDoc(journal, profile()));
  await assertSucceeds(getDoc(journal));
});
test("owner can onboard and record lessons across 14 days", async () => {
  const daily = {};
  for (let i=10; i<24; i++) {
    const lastActiveDate = "2026-12-"+i;
    daily[lastActiveDate] = 250;
    await assertSucceeds(updateDoc(journal, {daily,lastActiveDate,updatedAt:serverTimestamp()}));
  }
  await assertFails(updateDoc(journal, {daily:{...daily,"2026-12-24":1},lastActiveDate:"2026-12-24",updatedAt:serverTimestamp()}));
  await assertSucceeds(updateDoc(journal, {goals:["JOB_CAREER"], onboardingCompleted:true, updatedAt:serverTimestamp()}));
  await assertSucceeds(updateDoc(journal, {daily, completedLessons:JSON.parse(readFileSync(new URL("../functions/content/catalog-v1.json", import.meta.url))).levels.flatMap(l=>l.lessons.map(k=>k.id)), "skills.speaking":80, updatedAt:serverTimestamp()}));
});
test("deny cross-account access, lists, extra paths, cross-account deletion and logged-out reads", async () => {
  await assertFails(getDoc(stranger));
  await assertFails(setDoc(stranger, profile()));
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), path)));
  await assertFails(getDocs(collection(user,"users/alice/journals")));
  await assertFails(setDoc(doc(user,"users/alice/journals/v2"),profile()));
  await assertFails(deleteDoc(stranger));
});
test("invalid updates cannot remove required fields, change identity or corrupt progress", async () => {
  for (const change of [
    {userId:"bob"}, {displayName:deleteField()}, {goals:[]}, {goals:["ROOT"]},
    {admin:true}, {dailyMinutes:-1}, {cefrLevel:"X1"}, {createdAt:new Date(0)}, {updatedAt:new Date(0)},
    {displayName:"A".repeat(101)}, {daily:{"2026-12-20":-10}}, {daily:{bad:10}}, {avatarId:17},
    {"skills.speaking":101}, {completedLessons:["a1-99"]}, {totalSessions:-1}
  ]) await assertFails(updateDoc(journal,{updatedAt:serverTimestamp(),...change}));
});
test("owners can change avatars and erase only their own journal", async () => {
  await assertSucceeds(updateDoc(journal, {avatarId:12, updatedAt:serverTimestamp()}));
  await assertSucceeds(updateDoc(journal, {completedLessons:["a1-01","c1-l1","c6-l5"], updatedAt:serverTimestamp()}));
  await assertFails(updateDoc(journal, {completedLessons:["c9-l9"], updatedAt:serverTimestamp()}));
  await assertSucceeds(setDoc(doc(user, "users/alice/preferences/v1"), {
    userId: "alice", gender: "FEMALE", nickname: "Asha", age: 24, phoneNumber: "", updatedAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(user, "users/alice/preferences/v1"), {
    userId: "alice", gender: "FEMALE", nickname: "X".repeat(61), updatedAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(user, "users/alice/library/hello"), {
    userId: "alice", word: "hello", definition: "D".repeat(601), updatedAt: serverTimestamp()
  }));
  await assertSucceeds(setDoc(doc(user, "users/alice/meta/sync"), {
    userId: "alice", driveFileId: "drive-file-01", schemaVersion: 2, revision: 1,
    sizeBytes: 2048, sha256: "a".repeat(64), updatedAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(user, "users/alice/meta/sync"), {
    userId: "alice", driveFileId: "drive-file-01", schemaVersion: 2, revision: 1,
    sizeBytes: 2048, sha256: "a".repeat(64), extraBlob: "nope", updatedAt: serverTimestamp()
  }));
  await assertFails(getDoc(doc(env.authenticatedContext("bob").firestore(), "users/alice/meta/sync")));
  await assertSucceeds(deleteDoc(journal));
});
