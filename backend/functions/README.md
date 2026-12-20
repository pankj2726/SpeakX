# SpeakX backend

The Android client stores a private journal under `users/{uid}/journals/v1` on the named database configured in the root `firebase.json`. Google and anonymous Firebase accounts use their own UID. A local guest uses app-private storage. Progress, settings and lesson completion are client-reported learning metrics and confer no privileges.

The client reads only its own document. A transaction creates it when missing. Direct writes require a valid profile and server timestamps. The journal keeps the last 14 activity dates. Only the active day may gain seconds. The client can erase this journal without deleting the sign-in account or older app data.

## Callable functions

All endpoints require Firebase Authentication and App Check. The region is `asia-south1`. These routes are optional for core device practice.

| Function | Purpose |
| --- | --- |
| `getContentFn` | Versioned lessons, tutor, story, interview and word list |
| `getDailyChallengeFn` | Five questions, seeded by date and level, with optional generated practice |
| `analyzePronunciationFn` | Short WAV feedback with an explicit unscored fallback |
| `roleplayFeedbackFn` | Interview clarity and tone, with labeled estimates when the model is unavailable |
| `deleteMyAccountFn` | Full account removal after recent authentication, separate from journal erasure |

Audio and interview text are processed for the requested coaching session. The journal stores neither recordings nor transcripts. Live voice connects to Firebase AI Logic. Device speech synthesis, the bundled catalog and independent practice provide fallback paths. Cloud model access depends on provider availability, App Check, quota and account settings.

## Release

Test from the repository root with the commands in the [project guide](../../README.md). The Android application ID is `com.speakx.tutor`. Check the active Firebase project and the named database before deployment. Firestore rules can be released separately with `firebase deploy --only firestore:rules`. The project config omits indexes so existing indexes remain untouched.

Cloud Functions requires billing and a server-side Secret Manager entry named `GEMINI_API_KEY`. Configure it with the interactive Firebase CLI prompt. Never add a model key to this repository. Verify the build and deployment plan before releasing the callable endpoints. A remote deployment is separate from pushing code to GitHub.
