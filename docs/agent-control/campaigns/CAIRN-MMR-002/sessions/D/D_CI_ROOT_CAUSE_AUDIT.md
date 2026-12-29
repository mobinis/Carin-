# Session D — CI/CD, Workflow, Build & Release Root-Cause Audit

**Campaign:** `CAIRN-MMR-002` | **Session:** D (Read-only audit) | **Date:** 2026-12-28
**Local Static Execution:** `20/20` checks from `verify-static-qa` executed and **PASSED** (exit `0`). Remote GitHub Actions runs **NOT_ACCESSIBLE** (no `.git/` or GitHub auth).

## Key Verified Findings
1. **`F-D-001` (P0 / External Blocker):** No `.git/`, JDK 17, Gradle, Android SDK 36, `adb`, emulator, or GitHub Actions API access locally — remote run status and commit SHAs are `UNKNOWN`.
2. **`F-D-002` (P2, CONFIRMED — Correction to Session A `F-A-009`!):** `cairn-qa-emulator.yml:175, 241, 299` append `|| true` **only** to `report_gradle_errors.py` formatting, **NOT** to the Gradle step itself (`exit "$RC"` runs immediately after on L177, L243, L301!). Those three lines do **NOT** mask failing builds.
3. **`F-D-003` (P2, CONFIRMED):** `repo-checks.yml:43` and `cairn-qa-emulator.yml:85` run `git diff --name-only "$BASE_REF" HEAD > changed-files.txt || true`. If `BASE_REF` is missing or invalid on a shallow clone, the diff silently produces an empty file, bypassing change-impact targeting without warning.
4. **`F-D-004` (P2, CONFIRMED):** `native.yml:15–19, 103, 122, 149, 370` allow manual `workflow_dispatch.inputs.skip_tests = true` to skip unit tests, lint, QA report, and `verify-android-test-compile` while still producing a Debug APK artifact (`tests_verified` properly stays `false`, and `publish-release` blocks release publishing — good safeguard!).
5. **`F-D-005` (P2, CONFIRMED):** `cairn-qa-emulator.yml:509` runs the API 34 (`font_scale 1.6`) and API 35 (`font_scale 0.85`) matrix only on `schedule` or `workflow_dispatch`, so PR/push checks test API 31 only.
6. **`F-D-006` (P2, VERIFIED RISK — Action Major Versions):** Workflows pin `actions/checkout@v7`, `actions/upload-artifact@v6`, `actions/download-artifact@v6`, `actions/cache@v6`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, and `actions/github-script@v8`. Verify these major tags resolve on the target GitHub runner rather than failing at action-download time (no remote log available locally).
7. **`F-D-007` (P3, CONFIRMED):** `native.yml:489` sets `continue-on-error: true` on optional Gofile mirror upload (non-gating; low risk).
8. **`F-D-008` (P2, CONFIRMED):** Zero CI **Performance / Benchmark lane** exists (no Macrobenchmark, Baseline Profile generation, or APK-size regression budget gate in any workflow).
9. **Positive Verified Controls:** `verifyReleaseSigning` fails closed before `assembleRelease`/`bundleRelease` (`build.gradle.kts:389–414`); `native.yml:208–215` rejects WebView/Capacitor payloads and requires Room v5 `5.json`; `native.yml:314` blocks release APKs signed with `CN=Android Debug`; `cairn-qa-emulator.yml:767–799` enforces a truthful final quality gate across all 6 core lanes (+ nightly matrix on `schedule`).
