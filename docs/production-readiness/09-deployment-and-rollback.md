# 09 - Deployment & Rollback

Every PR runs `test-release.yml`. Production releases run manually via `production.yml` on `main` (requires green exact-SHA CI, `gen-lang-client-0427104600`, locked signer SHA-256 `2a0fe977...`). Rollback via prior GitHub Release APK/AAB. SQL migration `20261228000000_atomic_quiz_history.sql` is additive only.
