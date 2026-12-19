const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_speakx_123";
const BOB_UID = "bob_speakx_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Aarav Sharma",
    email: "aarav@example.com",
    cefrLevel: "B1",
    goal: "INTERVIEW",
    dailyMinutes: 15,
    totalXp: 0,
    streakDays: 1,
    lastActiveDate: "2026-12-02",
    weakAreas: ["Article Usage", "Formal Register"],
    voiceId: "in_priya",
    accentTarget: "INDIAN_ENGLISH",
    speakingSpeed: 1.0,
    voiceWarmth: 0.7,
    voiceFormality: 0.5,
    persona: "FRIENDLY_COACH",
    correctionIntensity: "NORMAL",
    humorLevel: "BALANCED",
    explanationLanguage: "HINGLISH",
    coreConsentAccepted: true,
    storeTranscripts: false,
    analyticsOptIn: false,
    ageConfirmed: true,
    isMinor: false,
    onboardingCompleted: true,
    placementCompleted: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any SpeakX collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("feedback").get()
  );
});

test("User profile: owner create, partial updates, and strict validation guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Owner get succeeds; listing /users is forbidden
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Action 1: Personalization, avatar, gender & consent partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      persona: "INTERVIEW_COACH",
      explanationLanguage: "HINDI",
      avatarId: "avatar_female_1",
      gender: "female",
      storeTranscripts: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid gender enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gender: "unknown_value",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Action 2: XP & streak partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 120,
      streakDays: 2,
      lastActiveDate: "2026-12-03",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid CEFR level value poisoning
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cefrLevel: "Z9",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Accept valid identity, Gemini model, theme preference, and reducedMotion updates
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Aarav Pro",
      avatarId: "lion",
      preferredAiModel: "gemini-3.8-flash",
      themeMode: "dark",
      reducedMotion: true,
      voiceId: "Zephyr",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      reducedMotion: false,
      updatedAt: new Date(Date.now() - 380),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      reducedMotion: "yes",
      updatedAt: new Date(Date.now() - 360),
    })
  );

  // Reject invalid avatarId, AI model, or themeMode values
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarId: "unknown_avatar",
      updatedAt: new Date(Date.now() - 350),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredAiModel: "legacy-bot-model",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "neon",
      updatedAt: new Date(Date.now() - 250),
    })
  );
});

test("Cross-user isolation: Bob cannot read, update, or delete Alice's profile or subcollections", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("progress").doc("BUSINESS_SPEAKING").set({
      userId: ALICE_UID,
      register: "BUSINESS",
      skill: "SPEAKING",
      masteryScore: 65,
      attempts: 3,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totalXp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("progress").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("progress").doc("BUSINESS_SPEAKING").get()
  );
});

test("SkillProgress & DailyTaskSet: create, list, partial update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Progress create + update + list
  const progRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("progress")
    .doc("INTERVIEW_SPEAKING");
  await assertSucceeds(
    progRef.set({
      userId: ALICE_UID,
      register: "INTERVIEW",
      skill: "SPEAKING",
      masteryScore: 72,
      attempts: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    progRef.update({
      masteryScore: 84,
      attempts: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    progRef.update({
      masteryScore: 150, // out of bounds
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").get()
  );

  // DailyTaskSet create + completion update
  const taskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("dailyTasks")
    .doc("2026-12-02");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      tasks: [
        {
          taskId: "t1",
          title: "2-Min Interview Warmup",
          subtitle: "Practice self-introduction without filler words",
          taskType: "VOICE",
          register: "INTERVIEW",
          xpReward: 40,
        },
      ],
      completedIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    taskRef.update({
      completedIds: ["t1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(taskRef.delete());
});

test("TutorSession, Turns subcollection (parent check), and FeedbackReport", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Orphan turn creation without parent session must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("missing_session")
      .collection("turns")
      .doc("turn_0")
      .set({
        userId: ALICE_UID,
        speaker: "USER",
        text: "Hello coach",
        explanation: "",
        turnIndex: 0,
        createdAt: created,
      })
  );

  // Create session then turns + feedback
  const sessRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sessions")
    .doc("sess_101");
  await assertSucceeds(
    sessRef.set({
      userId: ALICE_UID,
      sessionType: "CONVERSATION",
      title: "Mock Job Interview",
      register: "INTERVIEW",
      durationSeconds: 320,
      rollingSummary: "Discussed background in software support and key strengths.",
      turnCount: 6,
      xpEarned: 60,
      overallScore: 82,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    sessRef.collection("turns").doc("turn_0").set({
      userId: ALICE_UID,
      speaker: "USER",
      text: "Myself Aarav, I am working in Bengaluru.",
      explanation: "",
      turnIndex: 0,
      createdAt: created,
    })
  );

  await assertSucceeds(
    sessRef.collection("turns").doc("turn_1").set({
      userId: ALICE_UID,
      speaker: "TUTOR",
      text: "Great confidence! Try saying 'I am Aarav' instead of 'Myself Aarav'.",
      explanation: "Hinglish tip: 'Myself' ke jagah 'I am' ya 'My name is' use karein.",
      turnIndex: 1,
      createdAt: created,
    })
  );

  // Turns are immutable once written
  await assertFails(
    sessRef.collection("turns").doc("turn_0").update({ text: "Tampered" })
  );

  // Feedback report
  const fbRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("feedback")
    .doc("fb_101");
  await assertSucceeds(
    fbRef.set({
      userId: ALICE_UID,
      sessionId: "sess_101",
      sessionTitle: "Mock Job Interview",
      fluencyScore: 84,
      grammarScore: 76,
      intelligibilityScore: 90,
      registerScore: 80,
      summary: "Clear Indian English delivery with strong confidence. Focus on opening introductions.",
      priorityFixes: [
        "Use 'I am Aarav' instead of 'Myself Aarav'",
        "Use 'move earlier' instead of 'prepone' in global calls",
      ],
      strengths: ["Clear pace and natural intonation", "Polite closing phrasing"],
      createdAt: created,
    })
  );

  // List queries match Kotlin repository queries
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("feedback").get()
  );
});

test("ChapterProgress & SavedWords: owner CRUD, validation, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Chapter progress create + update + list
  const chapRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chapterProgress")
    .doc("ch1_foundations");
  await assertSucceeds(
    chapRef.set({
      userId: ALICE_UID,
      chapterId: "ch1_foundations",
      completedLessonIds: ["ch1_l1"],
      bestScore: 86,
      confidenceGain: 8,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    chapRef.update({
      completedLessonIds: ["ch1_l1", "ch1_l2"],
      bestScore: 92,
      confidenceGain: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    chapRef.update({
      bestScore: 150, // out of bounds
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapterProgress").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chapterProgress").get()
  );

  // SavedWords create + list + immutable update denial + delete + cross-user denial
  const wordRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("savedWords")
    .doc("word_articulate");
  await assertSucceeds(
    wordRef.set({
      userId: ALICE_UID,
      term: "Articulate",
      category: "WORD",
      phonetic: "/ɑːrˈtɪk.jə.lət/",
      meaning: "Able to express ideas clearly and effectively in speech.",
      example: "She gave an articulate summary of the product roadmap.",
      createdAt: created,
    })
  );
  await assertFails(
    wordRef.update({
      term: "Tampered",
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedWords").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedWords").get()
  );
  await assertSucceeds(wordRef.delete());

  // Confidence session type succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("conf_1")
      .set({
        userId: ALICE_UID,
        sessionType: "CONFIDENCE",
        title: "60s Confidence Builder",
        register: "CASUAL",
        durationSeconds: 60,
        rollingSummary: "Spoke steadily about weekend plans with minimal hesitation.",
        turnCount: 1,
        xpEarned: 45,
        overallScore: 88,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("SuperFluency extensions: 9 explanation languages, READING/REVIEW sessions, and srsCards CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create Alice profile then update to newly supported Indian languages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      explanationLanguage: "TAMIL",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      explanationLanguage: "MARATHI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      explanationLanguage: "KLINGON",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // READING and REVIEW sessions succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("read_1").set({
      userId: ALICE_UID,
      sessionType: "READING",
      title: "Morning Standup at Bengaluru Tech Park",
      register: "BUSINESS",
      durationSeconds: 180,
      rollingSummary: "Retold key action items clearly with strong past-tense control.",
      turnCount: 3,
      xpEarned: 45,
      overallScore: 87,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("rev_1").set({
      userId: ALICE_UID,
      sessionType: "REVIEW",
      title: "SM-2 Smart Review Session",
      register: "CASUAL",
      durationSeconds: 95,
      rollingSummary: "Reviewed 5 due cards with 100% recall.",
      turnCount: 5,
      xpEarned: 35,
      overallScore: 94,
      createdAt: created,
      updatedAt: created,
    })
  );

  // SRS card create, SM-2 update, list, invalid easeFactor rejection, cross-user denial, and delete
  const srsRef = aliceDb.collection("users").doc(ALICE_UID).collection("srsCards").doc("srs_card_1");
  await assertSucceeds(
    srsRef.set({
      userId: ALICE_UID,
      prompt: "Natural way to introduce yourself in an interview (instead of 'Myself Aarav')",
      answer: "Hi, I'm Aarav, a backend engineer based in Pune.",
      explanation: "Avoid starting with 'Myself'. Use 'I am' or 'I'm'.",
      sourceType: "LESSON",
      intervalDays: 1,
      easeFactor: 2.5,
      repetitions: 0,
      dueEpochMs: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    srsRef.update({
      intervalDays: 3,
      easeFactor: 2.6,
      repetitions: 1,
      dueEpochMs: Date.now() + 259200000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    srsRef.update({
      easeFactor: 0.5, // below minimum 1.3
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("srsCards").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("srsCards").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("srsCards").doc("srs_card_1").delete());
  await assertSucceeds(srsRef.delete());
});

test("Under-18 minor safety locks and immutable consent audit ledger", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Minor profile with analyticsOptIn or storeTranscripts enabled MUST fail
  const badMinorTranscripts = {
    ...validProfilePayload(ALICE_UID, created),
    isMinor: true,
    storeTranscripts: true,
    analyticsOptIn: false,
  };
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(badMinorTranscripts));

  const badMinorAnalytics = {
    ...validProfilePayload(ALICE_UID, created),
    isMinor: true,
    storeTranscripts: false,
    analyticsOptIn: true,
  };
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(badMinorAnalytics));

  // Valid minor profile succeeds
  const validMinor = {
    ...validProfilePayload(ALICE_UID, created),
    isMinor: true,
    storeTranscripts: false,
    analyticsOptIn: false,
    onboardingCompleted: true,
  };
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validMinor));

  // Minor cannot enable optional flags or flip isMinor after onboardingCompleted=true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      analyticsOptIn: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      storeTranscripts: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isMinor: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Consent audit ledger: owner create/list succeed; update fails; cross-user fails; delete succeeds
  const consentRef = aliceDb.collection("users").doc(ALICE_UID).collection("consents").doc("consent_1");
  await assertSucceeds(
    consentRef.set({
      userId: ALICE_UID,
      consentVersion: "v1.0",
      coreAccepted: true,
      isMinor: true,
      storeTranscripts: false,
      analyticsOptIn: false,
      ageConfirmed: true,
      uiLanguage: "en",
      action: "ONBOARDING",
      createdAt: created,
    })
  );

  // Minor consent record with analyticsOptIn=true must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("consents").doc("consent_bad").set({
      userId: ALICE_UID,
      consentVersion: "v1.0",
      coreAccepted: true,
      isMinor: true,
      storeTranscripts: false,
      analyticsOptIn: true,
      ageConfirmed: true,
      uiLanguage: "en",
      action: "PRIVACY_UPDATE",
      createdAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("consents").get());
  await assertFails(consentRef.update({ analyticsOptIn: true }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("consents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("consents").doc("consent_1").delete());
  await assertSucceeds(consentRef.delete());
});

test("Entitlements are read-only for owner and write-protected from clients; daily XP cap enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Valid habit update within 300/day XP cap succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 120,
      dailyXpDateKey: "2026-12-03",
      dailyXpEarned: 120,
      streakFreezeWeekKey: "2026-W49",
      sessionsAtCurrentLevel: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Exceeding 300 daily XP cap is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyXpEarned: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seed entitlement via admin bypass, then verify client read/write rules
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("users").doc(ALICE_UID)
      .collection("entitlements").doc("current")
      .set({
        tier: "plus",
        status: "ACTIVE",
        dailyVoiceMinutesCap: 90,
        updatedAtEpochMs: Date.now(),
      });
  });

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("current").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("current").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("current").set({
      tier: "plus",
      status: "ACTIVE",
      dailyVoiceMinutesCap: 999,
      updatedAtEpochMs: Date.now(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("current").delete()
  );
});

test("Optimized security rules: Action 3 atomic onboarding+XP, immutable email, orphan feedback denial, and indexed queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create initial un-onboarded profile
  const initialProfile = {
    ...validProfilePayload(ALICE_UID, created),
    onboardingCompleted: false,
    placementCompleted: false,
    coreConsentAccepted: false,
    totalXp: 0,
  };
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(initialProfile));

  // Action 3: atomic batch combining onboarding/placement + initial XP + consent log succeeds
  const batch = aliceDb.batch();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const consentRef = userRef.collection("consents").doc("consent_batch_1");
  batch.update(userRef, {
    displayName: "Aarav Batch",
    cefrLevel: "B2",
    coreConsentAccepted: true,
    onboardingCompleted: true,
    placementCompleted: true,
    totalXp: 100,
    dailyXpDateKey: "2026-12-18",
    dailyXpEarned: 100,
    lastActiveDate: "2026-12-18",
    updatedAt: new Date(Date.now() - 500),
  });
  batch.set(consentRef, {
    userId: ALICE_UID,
    consentVersion: "v1.0",
    coreAccepted: true,
    isMinor: false,
    storeTranscripts: false,
    analyticsOptIn: false,
    ageConfirmed: true,
    uiLanguage: "en",
    action: "ONBOARDING",
    createdAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch.commit());

  // Action 3 is locked once onboardingCompleted && placementCompleted are true: mixed Action1+Action2 fails
  await assertFails(
    userRef.update({
      displayName: "Should Not Mix Later",
      totalXp: 250,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Email cannot be modified after creation
  await assertFails(
    userRef.update({
      email: "spoofed@example.com",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Orphan feedback report referencing a non-existent session MUST fail
  await assertFails(
    userRef.collection("feedback").doc("fb_orphan").set({
      userId: ALICE_UID,
      sessionId: "nonexistent_session",
      sessionTitle: "Ghost Session",
      fluencyScore: 80,
      grammarScore: 80,
      intelligibilityScore: 80,
      registerScore: 80,
      summary: "Should fail without matching session.",
      priorityFixes: ["Fix"],
      strengths: ["Strength"],
      createdAt: new Date(Date.now() - 200),
    })
  );

  // Atomic batch creating session + feedback succeeds via existsAfter
  const sessBatch = aliceDb.batch();
  const sessRef = userRef.collection("sessions").doc("sess_batch_1");
  const fbRef = userRef.collection("feedback").doc("fb_batch_1");
  sessBatch.set(sessRef, {
    userId: ALICE_UID,
    sessionType: "CONVERSATION",
    title: "Standup Practice",
    register: "BUSINESS",
    durationSeconds: 180,
    rollingSummary: "Solid standup update.",
    turnCount: 4,
    xpEarned: 60,
    overallScore: 86,
    createdAt: new Date(Date.now() - 150),
    updatedAt: new Date(Date.now() - 150),
  });
  sessBatch.set(fbRef, {
    userId: ALICE_UID,
    sessionId: "sess_batch_1",
    sessionTitle: "Standup Practice",
    fluencyScore: 85,
    grammarScore: 86,
    intelligibilityScore: 88,
    registerScore: 85,
    summary: "Clear executive summary.",
    priorityFixes: ["Trim filler words"],
    strengths: ["Concise action items"],
    createdAt: new Date(Date.now() - 150),
  });
  await assertSucceeds(sessBatch.commit());

  // Indexed / paginated list queries succeed for owner
  await assertSucceeds(
    userRef.collection("sessions")
      .where("sessionType", "==", "CONVERSATION")
      .orderBy("createdAt", "desc")
      .limit(15)
      .get()
  );
  await assertSucceeds(
    userRef.collection("srsCards")
      .where("dueEpochMs", "<=", Date.now())
      .orderBy("dueEpochMs", "asc")
      .limit(30)
      .get()
  );
});

test("Email/Password unverified user can bootstrap exact ensureUserProfileExists payload and use subcollections", async () => {
  const pwUid = "QkU5pxZLn7eYaHOKfmt3oweXPZ42";
  const pwDb = testEnv.authenticatedContext(pwUid, {
    email: "newlearner@example.com",
    email_verified: false,
    firebase: { sign_in_provider: "password" },
  }).firestore();
  const created = new Date(Date.now() - 2000);

  const bootstrapPayload = {
    userId: pwUid,
    displayName: "Learner",
    avatarId: "avatar_neutral_1",
    gender: "prefer_not_to_say",
    email: "newlearner@example.com",
    cefrLevel: "B1",
    goal: "JOB",
    dailyMinutes: 15,
    totalXp: 0,
    streakDays: 1,
    lastActiveDate: "2026-12-19",
    dailyXpDateKey: "2026-12-19",
    dailyXpEarned: 0,
    streakFreezeWeekKey: "",
    sessionsAtCurrentLevel: 0,
    weakAreas: ["Formal Register", "Article Usage", "Indianisms to Global"],
    voiceId: "ananya",
    preferredAiModel: "gemini-4-hydrogen",
    themeMode: "light",
    accentTarget: "INDIAN_ENGLISH",
    speakingSpeed: 1.0,
    voiceWarmth: 0.7,
    voiceFormality: 0.5,
    persona: "FRIENDLY_COACH",
    correctionIntensity: "NORMAL",
    humorLevel: "BALANCED",
    explanationLanguage: "HINGLISH",
    coreConsentAccepted: false,
    storeTranscripts: false,
    analyticsOptIn: false,
    ageConfirmed: false,
    isMinor: false,
    onboardingCompleted: false,
    placementCompleted: false,
    reducedMotion: false,
    createdAt: created,
    updatedAt: created,
  };

  const userRef = pwDb.collection("users").doc(pwUid);
  await assertSucceeds(userRef.set(bootstrapPayload));
  await assertSucceeds(userRef.get());
  await assertSucceeds(userRef.collection("progress").get());
  await assertSucceeds(userRef.collection("chapterProgress").get());
  await assertSucceeds(userRef.collection("savedWords").get());
  await assertSucceeds(userRef.collection("sessions").get());
  await assertSucceeds(userRef.collection("srsCards").get());
});




