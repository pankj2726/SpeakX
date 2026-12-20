# SpeakX

The Android app implements the thirteen supplied [journal designs](design-references/) as native Compose screens. The active Android module is `app`. Older design boards and project plans outside that module are kept for historical reference.

## Try it

Open Welcome, tap **Get Started**, and choose **Continue as guest** to try local practice. The guest journal is shared by users of this installation and survives sign-out. Use **Profile → Privacy & Security** to erase it. Anonymous Firebase sign-in and Google sign-in are separate cloud accounts. An anonymous account can become inaccessible after sign-out.

- **Home** shows daily progress, the next lesson, story and job interview.
- **Learn** has six levels with eight lessons each. Tap **Open module** for the full list. Pronunciation is also available through the Speaking row in Progress.
- **Speak** includes a live tutor for signed-in learners. In device-only mode, play the prompt or rehearse interview questions independently.
- **Practice** gives five daily questions, explanations and repeat practice. Hindi help follows the anchor-language preference.
- **Profile** includes the journal, language, study goals, audio, accessibility and account controls. Tap the avatar count to see the second group.

## Local build

Use JDK 21, Android SDK 36 and 36.1, Build Tools 36.0.0 and Node 22. Set `ANDROID_HOME` or use an untracked `local.properties`. For signed-in features, add the registered Android client configuration at `app/google-services.json`. Without it, the device journal is available. The Google Services plugin allows a missing configuration. Use `gradlew.bat` on Windows.

```sh
./gradlew :app:testDebugUnitTest :app:assembleQaRelease
npm --prefix backend/functions ci
npm --prefix backend/functions run build
npm --prefix backend/functions test
npm --prefix backend/rules-tests ci
npm --prefix backend/rules-tests test
```

The APK is written to `app/build/outputs/apk/qaRelease/app-qaRelease.apk`. This is a test build. Use the same private test keystore for upgrades via `TEST_KEYSTORE_PATH`, with the matching alias and passwords. A fresh checkout generates a new test key if none is provided. A different key cannot update an installed copy or use that copy’s Google sign-in registration. Keep all keys and client configuration out of Git.

The Android test uses a 360 × 800 dp Robolectric device. With `SPEAKX_PREVIEWS=1`, rerun the test task with `--rerun-tasks` to capture screenshots under `app/build/previews`. The Firestore test only accepts a local emulator and uses a demo project.

## Backend

The app and the TypeScript backend share [one catalog](backend/functions/content/catalog-v1.json). No model key is bundled in the Android app. See [backend setup](backend/functions/README.md) for deployment requirements, the journal schema and local fallbacks.

The versioned journal starts separately from pre-rebuild history. No legacy database records are migrated or erased by this release. The new client rules expose only the signed-in user's journal. Older clients that request other paths will lose access once those rules go live.

## Artwork

The supplied screens are visual references. Text, controls, charts and actions are rendered by Compose. To re-extract the original illustration regions, run `java tools/ExtractArt.java`. Six additional avatar choices come from the existing SpeakX artwork. The [asset register](docs/research/assets.md) records the sources.
