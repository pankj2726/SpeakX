import { before, after, test } from "node:test";
import { readFileSync } from "node:fs";
import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { doc, getDoc, deleteDoc, getDocs, collection, updateDoc, setDoc, serverTimestamp, deleteField } from "firebase/firestore";

const DATABASE_ID = "ai-studio-android-speakx-30413c4f-44d3-42f7-8a4a-558f5b5abb25";
let env, owner;
const profile = () => ({
  name: "Learner", email: "alice@example.org", photoUrl: "", level: "beginner", createdAt: serverTimestamp()
});
before(async () => {
  if (!/^(localhost|127\.0\.0\.1):\d+$/.test(process.env.FIRESTORE_EMULATOR_HOST ?? "")) throw Error("Local emulator required");
  env = await initializeTestEnvironment({
    projectId: "demo-speakx",
    firestore: {
      databaseId: DATABASE_ID,
      rules: readFileSync(new URL("../../firestore.rules", import.meta.url), "utf8"),
    }
  });
  owner = env.authenticatedContext("alice").firestore(DATABASE_ID);
});
after(async () => { await env?.cleanup(); });

test("profile creation, edits and erasure are restricted to the owner and the current schema", async () => {
  const ref = doc(owner, "users/alice");
  await assertSucceeds(getDoc(ref));
  for (const invalid of [{level:"advanced"}, {name:123}, {createdAt:"today"}, {admin:true}])
    await assertFails(setDoc(ref, {...profile(), ...invalid}));
  await assertSucceeds(setDoc(ref, profile()));
  await assertSucceeds(getDoc(ref));
  await assertSucceeds(updateDoc(ref, {name:"Asha", level:"intermediate"}));
  for (const invalid of [
    {name:deleteField()}, {name:"a".repeat(121)}, {email:"x".repeat(201)}, {photoUrl:"x".repeat(2049)},
    {createdAt:new Date(0)}, {level:"admin"}, {admin:true}, {userId:"bob"}, {goals:[]}
  ]) await assertFails(updateDoc(ref, invalid));
  for (const db of [env.authenticatedContext("bob").firestore(DATABASE_ID), env.unauthenticatedContext().firestore(DATABASE_ID)]) {
    const other = doc(db, "users/alice");
    await assertFails(getDoc(other));
    await assertFails(updateDoc(other, {name:"Changed"}));
    await assertFails(deleteDoc(other));
    await assertFails(setDoc(doc(db, "users/eve"), profile()));
  }
  await assertFails(getDocs(collection(owner, "users")));
  await assertSucceeds(deleteDoc(ref));
});

test("current rules deny all retired journal and sync paths, even to the owner", async () => {
  for (const part of ["journals/v1","journals/v2","preferences/v1","library/hello","meta/sync"]) {
    const ref = doc(owner, "users/alice/" + part);
    await assertFails(getDoc(ref));
    await assertFails(setDoc(ref, {userId:"alice"}));
    await assertFails(deleteDoc(ref));
  }
});

test("voice_sessions allows owner-only validated writes and denies cross-user access", async () => {
  const validSession = () => ({
    userId: "alice",
    tutorVoice: "Aoede",
    accentLabel: "EN & Hindi",
    topic: "Daily Fluency",
    languageMode: "HINGLISH",
    durationSeconds: 45,
    fluencyScore: 78,
    grammarScore: 82,
    pronunciationScore: 75,
    summaryFeedback: "Great clarity and pacing.",
    transcriptLines: ["User: Hello", "Tutor: Hi! How are you today?"],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
  const ref = doc(owner, "users/alice/voice_sessions/s1");
  await assertSucceeds(setDoc(ref, validSession()));
  await assertSucceeds(getDoc(ref));
  await assertSucceeds(getDocs(collection(owner, "users/alice/voice_sessions")));
  await assertFails(setDoc(doc(owner, "users/alice/voice_sessions/bad1"), { ...validSession(), userId: "bob" }));
  await assertFails(setDoc(doc(owner, "users/alice/voice_sessions/bad2"), { ...validSession(), fluencyScore: 101 }));
  await assertFails(setDoc(doc(owner, "users/alice/voice_sessions/bad3"), { ...validSession(), transcriptLines: Array(101).fill("x") }));
  await assertFails(setDoc(doc(owner, "users/alice/voice_sessions/bad4"), { ...validSession(), extra: true }));
  const bobDb = env.authenticatedContext("bob").firestore(DATABASE_ID);
  await assertFails(getDoc(doc(bobDb, "users/alice/voice_sessions/s1")));
  await assertFails(setDoc(doc(bobDb, "users/alice/voice_sessions/s2"), validSession()));
  await assertSucceeds(deleteDoc(ref));
});
