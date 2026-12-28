import { readFileSync } from "node:fs";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { defineSecret } from "firebase-functions/params";
import { type CallableRequest, HttpsError, onCall } from "firebase-functions/v2/https";
import { createGeminiClient, parseModelList } from "./gemini.ts";
import {
  analyzePronunciation,
  type BackendDeps,
  type Catalog,
  createLiveToken,
  deleteMyAccount,
  explainHinglish,
  generateAdaptiveDrills,
  getContent,
  getDailyChallenge,
  InputError,
  liveVoiceTurn,
  roleplayFeedback,
  synthesizeSpeech,
  tutorTurn,
} from "./handlers.ts";

initializeApp();

// Set with: firebase functions:secrets:set GEMINI_API_KEY
const GEMINI_API_KEY = defineSecret("GEMINI_API_KEY");

const catalog = JSON.parse(
  readFileSync(new URL("../content/catalog-v1.json", import.meta.url), "utf8"),
) as Catalog;

// Active Firestore database ID from firebase.json / firebase_applet_config.xml.
// Optional comma-separated FIRESTORE_DATABASE_IDS env var overrides defaults during migrations.
const DEFAULT_FIRESTORE_DATABASE_IDS = [
  "ai-studio-android-speakx-30413c4f-44d3-42f7-8a4a-558f5b5abb25",
  "ai-studio-android-speakx-ac1e2f5f-a240-4fbb-92f2-80e1d057606c",
  "ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759",
  "ai-studio-android-speakx-d0194792-c1bc-4b9c-85d8-d4101925569b",
];
const FIRESTORE_DATABASE_IDS = (process.env.FIRESTORE_DATABASE_IDS ?? "")
  .split(",")
  .map((id) => id.trim())
  .filter(Boolean).length > 0
  ? (process.env.FIRESTORE_DATABASE_IDS ?? "")
      .split(",")
      .map((id) => id.trim())
      .filter(Boolean)
  : DEFAULT_FIRESTORE_DATABASE_IDS;

function createLiveDeps(useModel = false): BackendDeps {
  let apiKey = "";
  try {
    apiKey = useModel ? GEMINI_API_KEY.value() : "";
  } catch {
    apiKey = "";
  }
  return {
    catalog,
    llm: apiKey ? createGeminiClient(apiKey, parseModelList(process.env.GEMINI_MODELS)) : null,
    store: {
      async deleteDoc(path) {
        await Promise.allSettled(
          FIRESTORE_DATABASE_IDS.map((dbId) => {
            const db = getFirestore(dbId);
            return db.recursiveDelete(db.doc(path));
          }),
        );
      },
    },
    auth: {
      async deleteUser(uid) {
        await getAuth().deleteUser(uid);
      },
    },
    nowMs: () => Date.now(),
  };
}

function requireUid(req: CallableRequest): string {
  if (!req.auth?.uid) {
    throw new HttpsError("unauthenticated", "Sign in to use SpeakX.");
  }
  return req.auth.uid;
}

async function run<T>(work: () => Promise<T> | T): Promise<T> {
  try {
    return await work();
  } catch (err) {
    if (err instanceof HttpsError) throw err;
    if (err instanceof InputError) throw new HttpsError("invalid-argument", err.message);
    console.error("SpeakX backend error", err instanceof Error ? err.name : "UnknownError");
    throw new HttpsError("internal", "Something went wrong. Please try again.");
  }
}

// App Check is enforced so only the real app can spend Gemini quota.
const callable = { enforceAppCheck: true, region: "asia-south1", maxInstances: 5 };
const coaching = { ...callable, secrets: [GEMINI_API_KEY] };

export const getContentFn = onCall(callable, (req) =>
  run(() => {
    requireUid(req);
    return getContent(createLiveDeps());
  }),
);

export const getDailyChallengeFn = onCall(coaching, (req) =>
  run(() => getDailyChallenge(createLiveDeps(true), requireUid(req), req.data)),
);

export const analyzePronunciationFn = onCall(coaching, (req) =>
  run(() => analyzePronunciation(createLiveDeps(true), requireUid(req), req.data)),
);

export const roleplayFeedbackFn = onCall(coaching, (req) =>
  run(() => roleplayFeedback(createLiveDeps(true), requireUid(req), req.data)),
);

export const synthesizeSpeechFn = onCall(coaching, (req) =>
  run(() => synthesizeSpeech(createLiveDeps(true), requireUid(req), req.data)),
);

export const liveVoiceTurnFn = onCall(coaching, (req) =>
  run(() => liveVoiceTurn(createLiveDeps(true), requireUid(req), req.data)),
);

export const createLiveTokenFn = onCall(coaching, (req) =>
  run(() => createLiveToken(createLiveDeps(true), requireUid(req), req.data)),
);

export const tutorTurnFn = onCall(coaching, (req) =>
  run(() => tutorTurn(createLiveDeps(true), requireUid(req), req.data)),
);

export const explainHinglishFn = onCall(coaching, (req) =>
  run(() => explainHinglish(createLiveDeps(true), requireUid(req), req.data)),
);

export const generateAdaptiveDrillsFn = onCall(coaching, (req) =>
  run(() => generateAdaptiveDrills(createLiveDeps(true), requireUid(req), req.data)),
);

export const deleteMyAccountFn = onCall(callable, (req) =>
  run(() => {
    const uid = requireUid(req);
    const signedIn = Number(req.auth?.token.auth_time);
    if (!Number.isFinite(signedIn) || Date.now()/1000 - signedIn > 300) {
      throw new HttpsError("failed-precondition", "Please sign in again before deleting your account.");
    }
    return deleteMyAccount(createLiveDeps(), uid);
  }),
);
