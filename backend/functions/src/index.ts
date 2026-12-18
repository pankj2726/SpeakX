import { randomUUID } from "node:crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { getStorage } from "firebase-admin/storage";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import {
  createPlayBillingVerifier,
  createVertexGeminiJsonClient,
} from "./adapters.ts";
import {
  analyzeTurn,
  type BackendDeps,
  buildSessionReport,
  deleteMyAccount,
  exportMyData,
  generateDailyPlan,
  getCurriculum,
  gradeLesson,
  purgeExpiredMedia,
  recordConsent,
  saveSession,
  scrubDevAnalytics,
  verifyPurchase,
} from "./handlers.ts";

initializeApp();

function createLiveDeps(): BackendDeps {
  const db = getFirestore();
  const bucket = getStorage().bucket();
  const auth = getAuth();
  const playVerifier = createPlayBillingVerifier();
  const vertexClient = createVertexGeminiJsonClient();

  return {
    store: {
      async getDoc(path) {
        const snap = await db.doc(path).get();
        return snap.exists ? (snap.data() as Record<string, unknown>) : null;
      },
      async setDoc(path, data) {
        await db.doc(path).set(data, { merge: false });
      },
      async deleteDoc(path) {
        await db.doc(path).delete();
      },
      async listCollection(path) {
        const snap = await db.collection(path).get();
        return snap.docs.map((d) => ({
          id: d.id,
          data: d.data() as Record<string, unknown>,
        }));
      },
    },
    storage: {
      async putObject(path, content, contentType) {
        await bucket.file(path).save(content, { contentType });
      },
      async listObjects(prefix) {
        const [files] = await bucket.getFiles({ prefix });
        return files.map((file) => ({
          path: file.name,
          createdAtEpochMs: file.metadata.timeCreated
            ? Date.parse(file.metadata.timeCreated)
            : Date.now(),
          kind: file.name.startsWith("dev-transcripts/")
            ? "dev_media"
            : file.name.includes("/exports/")
              ? "export"
              : "learner_audio",
        }));
      },
      async deleteObject(path) {
        await bucket.file(path).delete({ ignoreNotFound: true });
      },
      async deletePrefix(prefix) {
        const [files] = await bucket.getFiles({ prefix });
        await Promise.all(files.map((f) => f.delete({ ignoreNotFound: true })));
        return files.length;
      },
    },
    auth: {
      async deleteUser(uid) {
        await auth.deleteUser(uid);
      },
    },
    playBilling: {
      async verifySubscription(input) {
        try {
          return await playVerifier.verifySubscription(input);
        } catch (err) {
          throw new HttpsError(
            "failed-precondition",
            err instanceof Error ? err.message : "Play subscription verification failed.",
          );
        }
      },
    },
    llm: {
      async generateJson(promptName, payload) {
        try {
          return await vertexClient.generateJson(promptName, payload);
        } catch (err) {
          throw new HttpsError(
            "failed-precondition",
            err instanceof Error ? err.message : "Vertex AI Gemini request failed.",
          );
        }
      },
    },
    signedUrls: {
      async createSignedUrl(storagePath, expiresInSeconds) {
        const [url] = await bucket.file(storagePath).getSignedUrl({
          action: "read",
          expires: Date.now() + expiresInSeconds * 1000,
        });
        return url;
      },
    },
    nowMs: () => Date.now(),
    newId: () => randomUUID(),
    telemetrySalt: process.env.TELEMETRY_HASH_SALT ?? "speakx-dev-salt",
  };
}

function requireUid(auth: { uid?: string } | undefined): string {
  if (!auth?.uid) {
    throw new HttpsError("unauthenticated", "Firebase Authentication is required.");
  }
  return auth.uid;
}

export const generateDailyPlanFn = onCall({ enforceAppCheck: true }, async (req) => {
  return generateDailyPlan(createLiveDeps(), requireUid(req.auth), req.data);
});

export const gradeLessonFn = onCall({ enforceAppCheck: true }, async (req) => {
  return gradeLesson(createLiveDeps(), requireUid(req.auth), req.data);
});

export const analyzeTurnFn = onCall({ enforceAppCheck: true }, async (req) => {
  return analyzeTurn(createLiveDeps(), requireUid(req.auth), req.data);
});

export const saveSessionFn = onCall({ enforceAppCheck: true }, async (req) => {
  return saveSession(createLiveDeps(), requireUid(req.auth), req.data);
});

export const buildSessionReportFn = onCall({ enforceAppCheck: true }, async (req) => {
  return buildSessionReport(createLiveDeps(), requireUid(req.auth), req.data);
});

export const getCurriculumFn = onCall({ enforceAppCheck: true }, async (req) => {
  return getCurriculum(createLiveDeps(), req.data);
});

export const recordConsentFn = onCall({ enforceAppCheck: true }, async (req) => {
  return recordConsent(createLiveDeps(), requireUid(req.auth), req.data);
});

export const verifyPurchaseFn = onCall({ enforceAppCheck: true }, async (req) => {
  return verifyPurchase(createLiveDeps(), requireUid(req.auth), req.data);
});

export const exportMyDataFn = onCall({ enforceAppCheck: true }, async (req) => {
  return exportMyData(createLiveDeps(), requireUid(req.auth));
});

export const deleteMyAccountFn = onCall({ enforceAppCheck: true }, async (req) => {
  return deleteMyAccount(createLiveDeps(), requireUid(req.auth));
});

export const scrubDevAnalyticsJob = onSchedule("every 24 hours", async () => {
  await scrubDevAnalytics(createLiveDeps());
});

export const purgeExpiredMediaJob = onSchedule("every 24 hours", async () => {
  await purgeExpiredMedia(createLiveDeps());
});
