# 08 — Test Evidence Log

**Allowed Result Labels (exact):** `PASS` | `FAIL` | `NOT_RUN` | `BLOCKED` | `PARTIAL` | `NOT_APPLICABLE`

**Environment Snapshot (Phase 0 Audit Session):**
- Git repository metadata (`.git/`): **Absent** (`fatal: not a git repository`) — no commit SHA or branch verifiable locally.
- Local toolchain present: `python3`, `node`, `bash`, `sha256sum`.
- Local toolchain missing: `java`, `javac`, `gradle`, `adb`, `sdkmanager`, Android SDK 36, emulator, `/dev/kvm`, `pdfinfo`, `pdftotext`.
- Code/asset/schema/CI mutations performed during Phase 0: **None** (strictly read-only).

## Phase 0 Executed Static Checks (Live)

| Check ID | Command | Result | Exit Code | Key Output / Evidence | Caveats |
|---|---|---|---|---|---|
| `TST-0001` | `python3 .github/scripts/verify_agent_skills.py` | `PASS` | `0` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` | Static script only; not Android build/runtime proof. |
| `TST-0002` | `python3 scripts/quality/validate-test-inventory.py` | `PASS` | `0` | `kotlin_unit_files: 124`, `kotlin_unit_test_annotations: 1204`, `android_test_files: 15`, `android_test_annotations: 81`, `android_test_discovered_methods: 81`, `errors: []` | Inventory check only; does NOT execute any Kotlin tests. |
| `TST-0003` | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `PASS` | `0` | `OK: 0 syntax/duplicate traps across 376 Kotlin file(s).` | Heuristic syntax script only; NOT a substitute for `kotlinc`/Gradle compilation. |
| `TST-0004` | `python3 native/scripts/check_static_quality.py` | `PASS` | `0` | `OK: 0 static quality violations across 237 main, 124 unit test, and 15 androidTest file(s).` | Static rules only; does NOT catch type/import errors across Prompt 9/10. |
| `TST-0005` | `node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js` | `PASS` | `0` | `# tests 17`, `# pass 17`, `# fail 0`, `# skipped 0`, `duration_ms 265.78` | Re-run untruncated (replaces prior Phase 0 `PARTIAL` truncation). Node QA scripts only; not Android runtime. |
| `TST-0006` | `bash -n scripts/quality/*.sh native/scripts/*.sh` | `PASS` | `0` | Empty stdout (syntax check clean). | Syntax-only check; scripts were not executed. |
| `TST-0007` | `sha256sum docs/spec/Cairn_Master_Manager_Specification.pdf` | `PASS` | `0` | `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` (`9818343` bytes, `412` pp.) | Byte-for-byte canonical PDF verification. |
| `TST-0101` | `bash scripts/quality/run-qa.sh --tier 1` | `PASS` | `0` | `OVERALL: OK (all Tier 1 checks passed)` — `20/20` checks passed (skills/links, strict guardrails `blocking=0/review_required=0/warnings=0`, change-impact planner, Kotlin syntax 376 files, static quality, test inventory, `bash -n`, 11 Python self-tests, chaos mock-adb tests, Node `17/17`). Output: `native/app/build/reports/qa-lab/`. | Static/self-test QA Lab only; `guardrails.md` confirms `JDK=False · SDK=False · ADB=False · KVM=False`. |

## Intentionally Not Executed / Blocked Checks

| Check ID | Target / Command | Result | Blocker / Reason | Required Next Step |
|---|---|---|---|---|
| `TST-0101` | `bash scripts/quality/run-qa.sh --tier 1` | `PASS` | Promoted to executed checks table above (`20/20` Tier 1 checks passed, `exit=0`). | Run Tier 2/3 in GitHub Actions CI with JDK 17 + Android SDK 36 (`TASK-0002`). |
| `TST-0102` | `cd native && ./gradlew :app:assembleDebug --no-daemon` | `BLOCKED` | Missing JDK 17, Gradle, and Android SDK 36 locally. | Execute in GitHub Actions CI or JDK 17 + Android SDK 36 host (`TASK-0002`). |
| `TST-0103` | `cd native && ./gradlew :app:testDebugUnitTest --no-daemon` | `BLOCKED` | Missing JDK 17, Gradle, and Android SDK 36 locally (124 unit files / 1,204 `@Test` annotations unexecuted). | `TASK-0002`. |
| `TST-0104` | `cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon` | `BLOCKED` | Missing JDK 17, Gradle, and Android SDK 36 locally. | `TASK-0002`. |
| `TST-0105` | `cd native && ./gradlew :app:assembleRelease --no-daemon` | `BLOCKED` | Missing JDK 17, Gradle, Android SDK 36, and release signing configuration. | `TASK-0002` / release verification phase. |
| `TST-0106` | Android Emulator / Device Instrumentation (`15` androidTest files / `81` `@Test` annotations) | `BLOCKED` | Missing `adb`, Android SDK, emulator, and `/dev/kvm`. | GitHub Actions `cairn-qa-emulator.yml` or real device (`TASK-0002` / `TASK-0011`). |
| `TST-0107` | Accessibility Test Framework (ATF) / TalkBack / Font-Scale / Reduced-Motion Matrix | `BLOCKED` | Requires API 34+ emulator or real Android device. | `TASK-0011`. |
| `TST-0108` | Process-Death, Reboot, Direct-Boot, Timezone/DST, Offline Conflict & Low-RAM Profiling | `BLOCKED` | Requires Android runtime / emulator / representative hardware. | `TASK-0011`. |
| `TST-0109` | Git status / branch / commit / remote CI artifact inspection | `BLOCKED` | `.git/` directory absent in workspace; no network GitHub CLI authentication. | Provide repo with `.git/` or fetch CI logs externally. |

## Historical Evidence References (NOT Re-Executed in Phase 0)

| Reference | Reported Result (From Historical Docs / PDF) | Status Here |
|---|---|---|
| `a08dbf6` (`Repository Checks 52047923225`, `Native Android APK 52047923245`, `Cairn Visual QA Lab 52047923252`) | Historical docs claim `1,278/1,278` JVM + `93/93` API 31 green; predates Prompt 9/10. | `NOT_RUN` (historical only; cannot verify locally) |
| Run #109 (`561104d`, PDF pp. `25`, `279`) | `951/951` unit tests, lint `0` errors / `64` warnings, catalogue `425/425`. | `NOT_RUN` (historical milestone; predates later changes) |
| Run #21 (`e1e1ce2`, PDF pp. `25`, `279`) | Failed after release-signing configuration work. | `NOT_RUN` (historical clue) |
| Run #22 (`a27df15`, PDF pp. `25`, `279`) | `assembleDebug` & `assembleDebugAndroidTest` passed; `testDebugUnitTest` failed (`1,036` cases). | `NOT_RUN` (historical clue) |
| API 35 45-test instrumentation clues (PDF pp. `25`, `279`) | `AlarmReceiver.kt:37` NPE, widget spoofed-action crash, `ai_hub` graph unset, quick-add close timeout, direct-boot `Corrupt` return, AI/SSRF/plugin assertions. | `NOT_RUN` (historical clues; live code partially inspected statically) |

## Integrity & Anti-Fabrication Statement

No Android compilation, unit test, lint check, instrumentation test, screenshot diff, or device smoke test was executed locally. Do NOT interpret passing static/Tier 1 QA Lab scripts above as Android build or runtime verification.

## Follow-up 9 Re-verification — 2026-12-28 (`b469357`, OpenCode Mobile `AGL-0011`)

Environment: Ubuntu phone sandbox, Python `3.12.3`, Node `v24.23.0`; **JDK/Gradle/Android SDK/`adb`/emulator/KVM absent** (verified `command -v`).

| Check ID | Command / Source | Commit | Result | Evidence |
|---|---|---|---|---|
| `TST-0201` | `python3 .github/scripts/verify_agent_skills.py` | `b469357` | `PASS` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| `TST-0202` | `python3 scripts/quality/validate-test-inventory.py` | `b469357` | `PASS` | 130 unit files / 1,250 `@Test`; 15 androidTest / 81 `@Test` / 81 discovered; `errors: []` |
| `TST-0203` | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `b469357` | `PASS` | `0 syntax/duplicate traps across 393 Kotlin file(s)` (heuristic only) |
| `TST-0204` | `python3 native/scripts/check_static_quality.py` | `b469357` | `PASS` | `0 violations across 248 main, 130 unit, 15 androidTest` |
| `TST-0205` | `node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js` | `b469357` | `PASS` | 17 tests / 17 pass / 0 fail / 0 skipped (`626.469 ms`) |
| `TST-0206` | `sha256sum` + byte count + `/Type/Page` count on canonical PDF | `b469357` | `PASS` | 9,818,343 bytes, 412 pages, SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`; identical to `public/assets/aistudio/` copy |
| `TST-0207` | GitHub Actions **Repository Checks** run `52296049578` | `b469357` | `PASS` | Completed `success` 2026-12-28T12:34:46Z (API `workflow_runs`) |
| `TST-0208` | GitHub Actions **Native Android APK** run `52296049467` | `b469357` | `FAIL` | Jobs: instrumentation-compile `161731009635` FAIL, `build-native-apk` `161731009984` FAIL at unit-test step with compile annotations (`FND-0020`); APK/publish steps `skipped` |
| `TST-0209` | GitHub Actions **Cairn Visual QA Lab & Emulator CI** run `52296049414` | `b469357` | `FAIL` | Debug APK, androidTest APK, JVM tests/lint jobs FAIL; emulator/chaos jobs `skipped` downstream |
| `TST-0210` | Local `:app:assembleDebug` / `:app:testDebugUnitTest` / `:app:lintDebug` / emulator | `b469357` | `BLOCKED` | No JDK 17 / Gradle / SDK 36 / `adb` / emulator locally — CI (`TST-0208`/`0209`) is the evidence lane and it currently FAILs at compile |

**Honest summary:** Tests genuinely passed: local static/Node (`TST-0201`–`0206`) + Repository Checks CI (`TST-0207`). Tests genuinely failed: Android compile in CI (`TST-0208`/`0209`, `FND-0020`). Tests not executed: local Android Gradle/lint/unit/emulator (`TST-0210`, blocked). No suite is marked verified from static checks.

## Follow-up 10 — 2026-12-29 (`4a80e3a`, Pull + Compile Fixes + Preview Removal, `AGL-0012`)

Environment unchanged: Python/Node/bash/git present; **JDK 17, Gradle, Android SDK 36, `adb`, emulator, `/dev/kvm` absent**.

| Check ID | Command / Source | Commit / State | Result | Evidence |
|---|---|---|---|---|
| `TST-0211` | GitHub Actions API at `4a80e3a` (pre-fix) | `4a80e3a` | `PASS` | Repository Checks run `52432120820` `success` |
| `TST-0212` | GitHub Actions API at `4a80e3a` (pre-fix) | `4a80e3a` | `FAIL` | Native Android APK run `52432120786`; Visual QA run `52432120881`; same 5 compile root causes (`FND-0020`), verified via job annotations |
| `TST-0213` | `python3 .github/scripts/verify_agent_skills.py` | `4a80e3a` + `AGL-0012` edits | `PASS` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| `TST-0214` | `python3 scripts/quality/validate-test-inventory.py` | `4a80e3a` + edits | `PASS` | 130 unit files / 1,250 `@Test`; 16 androidTest / 84 `@Test` / 84 discovered; `errors: []` |
| `TST-0215` | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `4a80e3a` + edits | `PASS` | `0 syntax/duplicate traps across 394 Kotlin file(s)` (heuristic only) |
| `TST-0216` | `python3 native/scripts/check_static_quality.py` | `4a80e3a` + edits | `PASS` | `0 violations across 248 main, 130 unit, 16 androidTest` |
| `TST-0217` | `python3 scripts/quality/check_asset_budget.py` | `4a80e3a` + edits | `PASS` | All 3 budgets under ceilings: `res_font` 5,249,940/6,000,000; `res_drawable_nodpi` 3,738,597/4,200,000; `assets_sample_plugins` 21,970/100,000 |
| `TST-0218` | `bash scripts/quality/run-qa.sh --tier 1` | `4a80e3a` + edits | `PASS` | `20/20 PASS`, `OVERALL: OK`, `exit=0` (includes 17/17 Node tests) |
| `TST-0219` | `grep -rn "style\\.sunken\\|completedAttempts" native/app/src/main` + preview deletion (`git status`) | `4a80e3a` + edits | `PASS` | Zero stale `style.sunken`/`completedAttempts` matches; 25 preview files removed; `public/assets/` PDFs + native drawables retained |
| `TST-0220` | GitHub Actions CI after `AGL-0012` push | pending push | `NOT_RUN` | Must run `native.yml` (`:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, release) + `cairn-qa-emulator.yml` + `repo-checks.yml`; blocked locally (no JDK/SDK/adb/KVM) |

**Honest summary (Follow-up 10):** Local static/QA checks (`TST-0213`–`0219`) genuinely pass; CI at `4a80e3a` genuinely failed at compile (`TST-0212`). Compile root causes are fixed in source but remain **`IMPLEMENTED_UNVERIFIED`** until post-push GitHub Actions CI runs (`TST-0220`). No Android test/lint/APK/emulator run is claimed locally.
