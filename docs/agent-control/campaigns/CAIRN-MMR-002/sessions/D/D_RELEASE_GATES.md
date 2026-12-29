# Session D — Release Gate Truthfulness Audit

- **Pass Locally:** Static quality, Kotlin syntax heuristics (`393` files), test inventory (`130/1,250`, `15/81`), skills check, shell syntax, `11` Python QA self-tests, chaos shell test, `node --check`/`node --test`.
- **Blocked (Must NOT Count as Passing):** All Gradle compilation, unit tests, lint, R8 release assembly, instrumentation (`81` `@Test`), API 34/35 matrix, ATF accessibility, signing verification, and remote action-tag resolution.
- **Fail-Closed Release Checks Verified:** `verifyReleaseSigning`, Room v5 asset presence, no-WebView APK scan, debug-cert rejection on release APK, `publish-release` blocked when `skip_tests=true`.
