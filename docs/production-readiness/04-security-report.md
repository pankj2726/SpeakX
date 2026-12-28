# 04 - Security Summary (PR-14 to PR-19)

See [../security/15-final-security-report.md](../security/15-final-security-report.md). Highlights: fail-closed `FIREBASE_PROJECT_ID`, pinned APK signer verification + host allowlist in `AppUpdateChecker.kt`, zip-bomb guard in `DocumentTextExtractor.kt`, `network_security_config.xml` blocking cleartext, `<device-transfer>` exclusions, prompt XML fences, `Retry-After` on 429, expanded CI secret scan.
