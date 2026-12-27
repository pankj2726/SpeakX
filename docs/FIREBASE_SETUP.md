# Firebase Setup & Google Sign-In Runbook (`app-speakx-tutor`)

> **Project ID:** `app-speakx-tutor` (project number `517068700509`)
> **Android App ID:** `1:517068700509:android:94be86b930cc81e51546b4`
> **Package Name:** `com.speakx.tutor`
> **Zero Secrets Policy:** Never commit `google-services.json`, service-account JSON keys, `GEMINI_API_KEY`, or `FIREBASE_TOKEN` to this repository.

## 1. Current Codebase Status
- **Android Auth + Google Sign-In (`GoogleAuthHelper.kt`):** Already wired with Credential Manager (`GetGoogleIdOption` auto sign-in + `GetSignInWithGoogleOption` interactive sign-in), `firebase-auth`, and full error mapping (`ERROR_OPERATION_NOT_ALLOWED`, `ERROR_INVALID_CREDENTIAL`, code `10`, code `28444`).
- **Firestore + Offline Sync (`UserRepository.kt`):** Already wired with `firebase-firestore` and offline caching for:
  - `users/{uid}/journals/v1`
  - `users/{uid}/preferences/v1`
  - `users/{uid}/library/{wordId}`
  - `users/{uid}/meta/sync`
- **Firestore Security Rules (`firestore.rules`):** Owner-scoped, schema-validated, default-deny rules tested in the Firestore emulator on every CI run.
- **CI Client Config (`.github/workflows/test-release.yml`):** Reads `GOOGLE_SERVICES_JSON` from GitHub Actions Secrets, writes `app/google-services.json` only for the build, and deletes it afterwards.
- **Project Binding (`.firebaserc`):** Default project set to `app-speakx-tutor`.

## 2. Root Cause Blocking Google Sign-In
The initial `google-services.json` exported from `app-speakx-tutor` had:
- `"oauth_client": []`
- `"other_platform_oauth_client": []`

When those arrays are empty, the `google-services` Gradle plugin does **not** generate `default_web_client_id`, causing `GoogleAuthHelper.kt` to abort sign-in with:
`Google Sign-In configuration missing: default_web_client_id not found.`

## 3. Required Firebase Console Steps (One-Time)
1. **Register the locked release signing certificate fingerprints**
   Open **Firebase Console -> `app-speakx-tutor` -> Project Settings -> Your apps -> `com.speakx.tutor` (`1:517068700509:android:94be86b930cc81e51546b4`) -> Add fingerprint**:
   - **SHA-1:** `1E:AA:77:A7:1D:E0:51:C1:92:28:24:A5:C8:C7:5B:3F:A0:A1:5E:A0`
   - **SHA-256:** `2A:0F:E9:77:D0:06:4B:AB:BF:0D:4A:09:A1:38:10:1A:29:1C:39:DA:8F:78:AB:63:1B:46:3A:3D:C8:25:D5:A9`
2. **Enable Google Sign-In**
   Open **Authentication -> Sign-in method -> Google -> Enable**, set your public-facing app name and support email, and click **Save**.
3. **Re-download `google-services.json` and update GitHub secret `GOOGLE_SERVICES_JSON`**
   - Verify the refreshed JSON has a non-empty `oauth_client` array containing a `"client_type": 3` (Web) OAuth client entry.
   - Update **`GOOGLE_SERVICES_JSON`** under `pankj2726/SpeakX -> Settings -> Secrets and variables -> Actions`.
   - Keep `google-services.json` out of Git.

## 4. Firestore Database Preservation Note
`firebase.json` and `app/src/main/res/values/firebase_applet_config.xml` intentionally remain pointed at the two existing named databases tested by `V360DualFirestoreTest.kt`:
- Primary: `ai-studio-e0c1d91d-5533-47c8-9d6b-fca5fa19c759`
- Secondary mirror: `ai-studio-android-speakx-d0194792-c1bc-4b9c-85d8-d4101925569b`

Do **not** switch these to `(default)` until you verify which Firestore database instance(s) and edition (`Standard` vs `Enterprise`) are live in `app-speakx-tutor` and migrate any existing learner documents.

## 5. Deploying Rules & Auth Config via CLI
From an environment with Node.js and a **rotated** service account key stored only in `GOOGLE_APPLICATION_CREDENTIALS` (never committed or pasted in chat):

```bash
# Confirm active project
npx -y firebase-tools@latest use app-speakx-tutor

# Inspect Firestore databases & edition
npx -y firebase-tools@latest firestore:databases:list --project app-speakx-tutor

# Download refreshed Android config (do not commit!)
npx -y firebase-tools@latest apps:sdkconfig ANDROID 1:517068700509:android:94be86b930cc81e51546b4 --project app-speakx-tutor > app/google-services.json

# Deploy Firestore security rules
npx -y firebase-tools@latest deploy --only firestore:rules --project app-speakx-tutor
```

To manage Google Sign-In via CLI as well, add an `"auth"` block to `firebase.json` with your real `oAuthBrandDisplayName` and `supportEmail`, then run:

```bash
npx -y firebase-tools@latest deploy --only auth --project app-speakx-tutor
```

## 6. Service Account Key Rotation Reminder
If a service account key is ever pasted into chat or logs, revoke/delete that key immediately in **Google Cloud Console -> IAM & Admin -> Service Accounts -> Keys** and issue a replacement stored strictly in your environment secret manager (`GOOGLE_APPLICATION_CREDENTIALS` or `FIREBASE_TOKEN`).
