const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-android-speakx-ac1e2f5f-a240-4fbb-92f2-80e1d057606c';
const ALICE = 'alice-uid';
const BOB = 'bob-uid';

function validProfile(overrides = {}) {
  return {
    name: 'Asha Learner',
    email: 'asha@example.com',
    photoUrl: 'https://lh3.googleusercontent.com/photo.jpg',
    createdAt: new Date(Date.now() - 1000),
    level: 'beginner',
    ...overrides,
  };
}

let testEnv;

test.before(async () => {
  const rules = fs.readFileSync('firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules,
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('unauthenticated users cannot read, write, list, or delete users/{uid}', async () => {
  const db = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(db.collection('users').doc(ALICE).get());
  await assertFails(db.collection('users').doc(ALICE).set(validProfile()));
  await assertFails(db.collection('users').get());
  await assertFails(db.collection('users').doc(ALICE).delete());
});

test('owner can create strict 5-field beginner profile and read/delete it', async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore(DATABASE_ID);
  const ref = db.collection('users').doc(ALICE);
  await assertSucceeds(ref.set(validProfile()));
  const snap = await assertSucceeds(ref.get());
  assert.equal(snap.data().level, 'beginner');
  await assertSucceeds(ref.delete());
});

test('owner cannot create profile with non-beginner level, extra fields, or future createdAt', async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore(DATABASE_ID);
  const ref = db.collection('users').doc(ALICE);
  await assertFails(ref.set(validProfile({ level: 'intermediate' })));
  await assertFails(ref.set(validProfile({ phoneNumber: '+911234567890' })));
  await assertFails(ref.set(validProfile({ age: 16 })));
  await assertFails(ref.set(validProfile({ createdAt: new Date(Date.now() + 60_000) })));
});

test('owner can update level while preserving createdAt, cannot mutate createdAt or add extra fields', async () => {
  const createdAt = new Date(Date.now() - 5000);
  const db = testEnv.authenticatedContext(ALICE).firestore(DATABASE_ID);
  const ref = db.collection('users').doc(ALICE);
  await assertSucceeds(ref.set(validProfile({ createdAt })));
  await assertSucceeds(ref.update({ level: 'intermediate' }));
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.update({ gender: 'FEMALE' }));
});

test('cross-user read, write, delete, and listing are denied', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext(BOB).firestore(DATABASE_ID);
  await assertSucceeds(aliceDb.collection('users').doc(ALICE).set(validProfile()));
  await assertFails(bobDb.collection('users').doc(ALICE).get());
  await assertFails(bobDb.collection('users').doc(ALICE).update({ level: 'advanced' }));
  await assertFails(bobDb.collection('users').doc(ALICE).delete());
  await assertFails(aliceDb.collection('users').get());
});

test('legacy subcollections are denied by default', async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore(DATABASE_ID);
  await assertFails(db.collection('users').doc(ALICE).collection('journals').doc('v1').set({ foo: 'bar' }));
  await assertFails(db.collection('users').doc(ALICE).collection('preferences').doc('v1').set({ foo: 'bar' }));
  await assertFails(db.collection('users').doc(ALICE).collection('library').doc('hello').set({ word: 'hello' }));
  await assertFails(db.collection('users').doc(ALICE).collection('meta').doc('sync').set({ revision: 1 }));
});
