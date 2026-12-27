# Signing SpeakX

The production workflow runs on verified main commits. The permanent PKCS12 signer is stored under the historical TEST_* secret names. Use the production workflow for distribution. It checks the v3.0.0 SHA-256 identity, the registered Firebase OAuth certificate and both signed outputs. Never replace those secrets with an ephemeral keystore. Keep the signing key backed up outside GitHub.

QA uses the same persistent identity in this repository. A local throwaway key is only for isolated tests. It cannot update distributed builds. The original QA instructions below describe local testing and must not be used for production releases.

# Building a signed test release

The `qaRelease` variant produces a **release** build (`BuildConfig.DEBUG == false`, so the
release App Check provider and release code paths are exercised) signed with a **throwaway key**,
so it sideloads without the Play upload keystore.

This is not a Play submission artifact. Never upload `test-release.jks` or anything it signs to a
store, and never let it sign a build real users depend on.

---

## Option A — GitHub Actions (no local SDK needed)

Push to any `arena/**` branch, or run **Actions → Signed test release → Run workflow**.

`app/google-services.json` is **not** in the repository, so the workflow cannot build a launchable
APK until you add it. The workflow refuses to publish rather than hand you a crash-on-launch app
(see below), and writes the reason into the run summary.

### One-time setup

1. Firebase console → Project settings → **Your apps** → the Android app with package
   `com.speakx.tutor` → **Download `google-services.json`**.
2. Repo → Settings → Secrets and variables → **Actions** → New repository secret:
   - Name: `GOOGLE_SERVICES_JSON`
   - Value: the **entire file contents** (one JSON object).
3. Re-run the workflow. The signed APK appears under the run's **Artifacts**.

The package id is unchanged (`com.speakx.tutor`), so the app registers against the same Firebase
Android app you already use. No extra App Check registration is required.

---

## Option B — locally

```bash
./gradlew :app:testReleaseKeystore    # creates test-release.jks if absent
./gradlew :app:assembleQaRelease
# -> app/build/outputs/apk/qaRelease/app-qaRelease.apk
```

Requires `app/google-services.json` (see above) and JDK 17+.

Verify the signature yourself:

```bash
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs \
  app/build/outputs/apk/qaRelease/app-qaRelease.apk
```

To use a key you control instead of the generated one:

```bash
export TEST_KEYSTORE_PATH=/path/to/key.jks
export TEST_STORE_PASSWORD=...
export TEST_KEY_ALIAS=...
export TEST_KEY_PASSWORD=...
```

---

## Why `google-services.json` is mandatory

`MainActivity` → `SpeakXAppRoot()` calls `Firebase.auth` unconditionally on first composition.
With no `google-services.json` the `google-services` Gradle plugin generates no values, so no
default `FirebaseApp` is registered, and `FirebaseAuth.getInstance()` throws:

```
java.lang.IllegalStateException: Default FirebaseApp is not initialized in this process
```

The build *succeeds* — `missingGoogleServicesStrategy = WARN` downgrades the plugin error to a
warning — which is exactly the trap this document exists to avoid. The APK installs and then dies
on launch.

If you need a build that runs *without* Firebase (e.g. a pure UI shell for design review), that is
a code change in `SpeakXAppRoot`, not a packaging flag. Ask for it explicitly.

---

## Installing over an existing build

`qaRelease` shares the package id with `debug`, but is signed with a different key. Android
refuses to replace a package whose signing certificate changed:

```
INSTALL_FAILED_UPDATE_INCOMPATIBLE
```

Uninstall first:

```bash
adb uninstall com.speakx.tutor
adb install app-qaRelease.apk
```

(If you need both side by side, add an `applicationIdSuffix` — but that requires registering a
second Android app in Firebase, which is why it is deliberately not enabled.)

---

## What this variant does *not* prove

* **R8/ProGuard.** `isMinifyEnabled = false` on purpose: shrinking Firebase + Compose without
  verified keep rules produces a build that passes CI and crashes at runtime. Minification is a
  separate, tested milestone.
* **Firebase App Check end-to-end.** A release build uses `RecaptchaAppCheckProviderFactory`, which
  needs reCAPTCHA for Android registered for the app and the `recaptcha_site_key` in
  `res/values/firebase_applet_config.xml` to be the current key. If Gemini calls fail with a
  `403` from App Check, that pairing is the first thing to check.
* **Play-time behaviour.** No bundletool/AAB path, no `versionCode` strategy, no Play signing.
