# 07 - Testing Report

CI workflow `.github/workflows/test-release.yml` runs: `validate-content.mjs`, `verify-motion.mjs`, Supabase tests (7), Firebase Functions tests (28), Firestore emulator tests (8), and Android unit/Robolectric tests (32 files incl. `SecurityHardeningTest.kt`). Local Windows host lacks Node/Java/Gradle; CI run provides authoritative results.
