# Session D — Target 8-Lane CI Pipeline Mapping

1. **Lane 1 (Fast Static):** `repo-checks.yml / verify-agent-skills` + `verify-static-qa` — **20/20 PASS locally**.
2. **Lane 2 (Unit & Domain):** `cairn-qa-emulator.yml / android-static-and-jvm` & `native.yml / unit_tests` — `BLOCKED` locally.
3. **Lane 3 (UI/Component):** Robolectric Compose tests inside `testDebugUnitTest` — `BLOCKED` locally.
4. **Lane 4 (Android Instrumentation):** `instrumentation-smoke` (API 31) + `instrumentation-nightly-matrix` (API 34/35) — `BLOCKED` locally.
5. **Lane 5 (Lint/Static Security):** `:app:lintDebug` (`abortOnError = true`, `checkReleaseBuilds = false`) + `check_static_quality.py` (PASS) + no-WebView/Room-v5 APK assertions.
6. **Lane 6 (Integration/Packaging):** `:app:assembleDebug` + `aapt2` + `zipalign` + `apksigner` + APK identity SHA-256 manifest.
7. **Lane 7 (Performance Regression):** **MISSING** — add once Session G benchmark module is created.
8. **Lane 8 (Signing/Release):** `verifyReleaseSigning` + `assembleRelease` (R8) + debug-cert rejection + `publish-release` gate.
