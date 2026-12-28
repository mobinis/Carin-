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
