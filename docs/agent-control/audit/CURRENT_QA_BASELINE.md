# Current QA Baseline

> **Status**: Phase 0 Read-Only Audit Baseline — **NOT** Android runtime verification.  
> **Scope**: Reconciles the live local environment, executed static checks, skipped/blocked suites, and historical CI records cited in `docs/quality/BUG_REGISTER.md`, `docs/quality/TEST_GAPS.md`, and the canonical PDF (`docs/spec/Cairn_Master_Manager_Specification.pdf`, pp. 25, 279/351).  
> **Important**: No JDK 17, Gradle, Android SDK 36, `adb`, emulator, `/dev/kvm`, or `.git/` metadata is present in this workspace. Static checks are **not** runtime or device verification.

---

## 1. Environment & Toolchain Availability

| Capability / Tool | Status | Evidence / Impact |
| --- | --- | --- |
| Git repository metadata (`.git/`) | **ABSENT** | `fatal: not a git repository`; active branch, HEAD SHA, remote state, and uncommitted diff cannot be verified (`FND-0001`, `OQ-0002`). |
| JDK 17 (`java`, `javac`) | **ABSENT** | Cannot compile Kotlin/Android or run Gradle (`TST-0102`–`TST-0105`). |
| Gradle / Android SDK 36 (`sdkmanager`) | **ABSENT** | Cannot run `:app:assembleDebug`, `:app:assembleRelease`, `:app:testDebugUnitTest`, `:app:lintDebug`, or Room schema verification. |
| `adb` / Android emulator / `/dev/kvm` | **ABSENT** | Cannot install/launch `io.github.mobinis.cairn`, run instrumentation tests, check accessibility (API 34+), or inspect rendered Android screenshots. |
| Release signing keystore/config | **ABSENT** | Cannot verify signed release build (`TST-0106`). |
| `pdfinfo` / `pdftotext` | **ABSENT** | PDF inspected directly as attached page images (412 pages) and checksummed via `sha256sum`. |
| `python3` | **PRESENT** | Used to run repository static/inventory QA validators (`TST-0001`–`TST-0004`). |
| `node` | **PRESENT** | Used to run JS quality script tests (`TST-0005`; stdout truncated). |
| `bash` | **PRESENT** | Used for shell syntax checks (`TST-0006`). |
| `sha256sum` | **PRESENT** | Used to verify canonical PDF byte-for-byte integrity (`TST-0007`). |

---

## 2. Executed Checks (This Session — `08_TEST_EVIDENCE.md`)

| Evidence ID | Command | Status | Exit Code | Output / Caveat |
| --- | --- | --- | --- | --- |
| `TST-0001` | `python3 .github/scripts/verify_agent_skills.py` | `PASS` | `0` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| `TST-0002` | `python3 scripts/quality/validate-test-inventory.py` | `PASS` | `0` | `kotlin_unit_files: 124`, `kotlin_unit_test_annotations: 1204`, `android_test_files: 15`, `android_test_annotations: 81`, `android_test_discovered_methods: 81`, `errors: []`. |
| `TST-0003` | `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `PASS` | `0` | `OK: 0 syntax/duplicate traps across 376 Kotlin file(s).` |
| `TST-0004` | `python3 native/scripts/check_static_quality.py` | `PASS` | `0` | `OK: 0 static quality violations across 237 main, 124 unit test, and 15 androidTest file(s).` |
| `TST-0005` | `node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js` | `PARTIAL` | `0` | **Caveat**: stdout was truncated at 600 characters after the first 3 `ok` subtests. Exit code `0` occurred, but the full subtest count and individual trailing test names were not captured and **must not** be fabricated. |
| `TST-0006` | `bash -n scripts/quality/*.sh native/scripts/*.sh` | `PASS` | `0` | Empty stdout (syntax valid). |
| `TST-0007` | `sha256sum docs/spec/Cairn_Master_Manager_Specification.pdf` | `PASS` | `0` | `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` (`9818343` bytes, `412` pages). |

---

## 3. Not Run / Blocked Suites (`08_TEST_EVIDENCE.md`)

| Evidence ID | Suite / Check | Status | Blocker / Reason |
| --- | --- | --- | --- |
| `TST-0101` | `bash scripts/quality/run-qa.sh --tier 1` | `NOT_RUN` | Mutating side effects violate read-only Phase 0 policy: writes to `native/app/build/reports/qa-lab` and runs `rm -f /tmp/cairn_qa_step.log`. |
| `TST-0102` | `./gradlew :app:testDebugUnitTest --no-daemon` | `BLOCKED` | Missing JDK 17, Gradle daemon environment, and Android SDK 36. |
| `TST-0103` | `./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon` | `BLOCKED` | Missing JDK 17 and Android SDK 36. |
| `TST-0104` | `./gradlew :app:assembleDebug --no-daemon` | `BLOCKED` | Missing JDK 17 and Android SDK 36. |
| `TST-0105` | Android API 35/34/26 instrumentation tests (`81` discovered `@Test` methods) | `BLOCKED` | Missing `adb`, emulator, `/dev/kvm`, and remote GitHub Actions CI access. |
| `TST-0106` | `./gradlew :app:assembleRelease --no-daemon` (R8/shrinking) | `BLOCKED` | Missing JDK 17, Android SDK 36, and release signing configuration. |
| `TST-0107` | Accessibility Test Framework (API 34+ real device/emulator) | `BLOCKED` | No API 34+ device/emulator available; Robolectric results are inconclusive per `AGENTS.md §4`. |
| `TST-0108` | Room v5 schema regeneration & migration verification | `BLOCKED` | Missing Gradle/KSP build tooling and Android runtime. |
| `TST-0109` | Remote GitHub Actions workflow & commit verification | `BLOCKED` | `.git/` absent and no remote GitHub API/CLI access in this environment. |

---

## 4. Historical CI Evidence (Leads Only — Not Re-Verified Here)

### 4.1 Canonical PDF Historical Timeline (pp. 25, 279/351)

| Historical Milestone | Commit | Recorded Outcome | Status Here |
| --- | --- | --- | --- |
| Run #109 | `561104d` | Green milestone: `951/951` unit tests, lint `0` fatal/errors (`64` warnings), catalogue `425/425`, debug APK. Predates later regressions. | Historical clue only — **not** current status. |
| Run #21 | `e1e1ce2` | Failed after release-signing configuration work. | `NOT RE-TESTED` |
| Run #22 | `a27df15` | `assembleDebug` and `assembleDebugAndroidTest` passed; `testDebugUnitTest` failed (`1,036` cases noted). Reported Compose failures: `becomingStudioTogglesPromptsAndSwitchesSubTabs` and `growthLibrarySwitchesToCoursesFilterWithoutCrash`. | `NOT RE-TESTED` |
| API 35 instrumentation (45 tests) | Unspecified in PDF | `AlarmReceiver.onReceive` NPE (`AlarmReceiver.kt:37`), widget-provider spoofed-action crash, `ai_hub` navigation graph unset, quick-add sheet close timeout, direct-boot recovery returning Corrupt instead of backup recovery, AI/SSRF/plugin assertions. | `NOT RE-TESTED` (except `ai_hub` absent route noted in source as `NOT APPLICABLE`) |

### 4.2 Repository `docs/quality/BUG_REGISTER.md` Historical CI Runs

- Historical CI run IDs recorded for commit `a08dbf6`: `52047923225`, `52047923245`, `52047923252`. These record `VERIFIED` status for security/test fixes such as `N-VAULT-FAILCLOSED-01`, `N-KEYSTORE-PLAINTEXT-FALLBACK-01`, `N-GEMINI-MODEL-IDS-01` (`CloudAiHubEngine.kt` later retired in Prompt 9), `N-BACKUP-PIN-LEAK-01`, `N-PIN-RATELIMIT-RACE-01`, `N-TEST-COMPILE-01`, `N-SELFTEST-PREFS-MUTATION-01`, `N-THEME-SYNC-01`, `N-CI-UNIT-ALIGN-02`, `N-CI-UNIT-ALIGN-03`, `N-SEED-HONESTY-01`, `N-CAPTURE-SHADOW-01`, `QA-VISUAL-GEOMETRY-MISMATCH-01`, and `QA-VISUAL-WINDOW-ROOTS-01`, plus `N-PLAYBOOK-COMPILE-01` (`65a208b`) and `N-GITIGNORE-NATIVE-01` (local proof).
- Because this workspace has no `.git/` or Gradle/CI access, **none** of those historical `VERIFIED` claims were re-executed on the current working tree.
- Earlier historical CI entries noted in `BUG_REGISTER.md` (`CI-75-C39A37A`, `QA-PROTOTYPE-CLEANUP-01`, `N-A11Y-TOGGLE-01`, `N-INSET-LANDSCAPE-01`, `QA-VISUAL-ANALYZER-01`, `CI-51552590572` referencing open Issues `#74`, `#292`, `#298`, `CI-LAST20-AUDIT`, `CI-51567745436`, `ISSUE-74-HARDENING`, `CI-51575672915`, `CI-51583099523`, `CI-51590901293`, `CI-217-ROBOLECTRIC-SDK35`, `N-VAULT-BACKLABEL-01`, `N-VAULT-RESOURCES-TEST-01`, `PHASE2-PREVIEW-REMOVAL`) remain `PARTIALLY VERIFIED` in `BUG_REGISTER.md`.

---

## 5. Prompt 9 & Prompt 10 Unverified Backlog + Contradictions

1. **`VM-Prompt9-01` Internal Contradiction (`FND-0004`)**: The row header in `docs/quality/BUG_REGISTER.md` states `VERIFIED`, while the row body explicitly states `PARTIALLY VERIFIED` (retired 20+ legacy AI files, replaced with `AiGatewayEngine`, `AiGatewayTransport`, `SensitiveDataSanitizer.kt`, `SafeJsonSupport.kt`; `EL-Prompt9`).
2. **Prompt 10 `PARTIALLY VERIFIED` Backlog (pending real CI compile/tests)**:
   - `EL-Prompt10-01`: `N-PROMPT10-KOTLIN-01`, `N-PROMPT10-NULLASSERT-01`, `N-PROMPT10-IMPORT-01`, `N-PROMPT10-STUB-01`, `N-PROMPT10-DOMAINFIELDS-01`, `N-PROMPT10-DOMAINCHIP-SYNTAX-01`, `N-PROMPT10-CLAMP-UNDEFINED-01`, `N-PROMPT10-FINDCHAIN-NULL-01`
   - `EL-Prompt10-03`: `N-PROMPT10-TYPEMISMATCH-01`, `N-PROMPT10-DIFFICULTY-LOGIC-01`, `N-PROMPT10-CHAIN-INFINITE-LOOP-01`, `N-PROMPT10-DOMAINCHIP-REWRITE-01`
   - `EL-Prompt10-04`: `N-PROMPT10-CAPTURERECORD-PAREN-01`, `N-PROMPT10-LEARNINGECOSYSTEM-DUP-01`, `N-PROMPT10-ENUM-INIT-01`, `N-PROMPT10-CONSISTENCY-RATIO-01`
   - `EL-Prompt10-05`: `N-PROMPT10-ENUM-SEMICOLON-01`, `N-PROMPT10-JAVATERNARY-01`, `N-PROMPT10-INTVALUE-01`
   - `EL-Prompt10-06`: `N-P9VM-IMPORTS-01`, `N-P9VM-EXPORTSTATE-01`, `N-P9VM-RESTOREJOURNAL-01`, `N-P9VM-CANCELFLAG-01`, `N-P9REFLECT-OPTIN-01`, `N-P10TODAY-SCROLL-01`, `N-P10CHAIN-NULLABLE-01`, `N-P10ENUM-VALUES-01`, `N-P10REGRESS-UNITS-01`, `N-P9SECTION-MEMBERIMPORT-01`, `N-P9TESTCOMPILE-01`
   - `EL-Prompt10-07`: `N-P9TEST-LOOPBACK-01`
3. **`N-P10ORPHAN-01` (`OPEN`, Medium, `EL-Prompt10-07`, `FND-0005`)**: `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, and `ProgressOsEngine.kt` have zero callers in `main`; the 12 `*DomainConfidence` fields in `domain/Models.kt` (L1693–1704) are never written (always `0`).

---

## 6. `docs/quality/TEST_GAPS.md` Drift (`FND-0007`)

| Location | Stale / Contradictory Claim | Verified Live Evidence |
| --- | --- | --- |
| `TEST_GAPS.md:5` | Claims React/Vite preview under `src/` was deleted. | Root `src/` still contains 16 files (`package.json`, `vite.config.ts`, `src/App.tsx`, etc.) (`FND-0008`, `OQ-0004`). |
| `TEST_GAPS.md:23` | Reports `129` unit files / `1,261` tests and `15` androidTest files / `93` tests. | Live `TST-0002` reports `124` unit files / `1,204` tests and `15` androidTest files / `81` tests (`81` discovered). |
| `TEST_GAPS.md:54` | Reports `131` unit files / `1,274` tests and `15` / `93`. | Superseded by Prompt 9 removal/refactor. |
| `TEST_GAPS.md:68` | Reports `132` unit files / `1,278` tests and `15` / `93` (`a08dbf6`). | Superseded by Prompt 9 removal/refactor. |
| `TEST_GAPS.md:72–74` | Prompt 9 reports `1,204` unit / `81` androidTest. | Matches live `TST-0002`. |
| `TEST_GAPS.md:31` | References `prune_legacy_files.sh`. | Script does not exist in the inspected workspace. |
| `TEST_GAPS.md:32–33` | Duplicate numbering item `10.`. | Editorial defect in historical gap log. |

---

## 7. Required Baseline Unblock Before Any Phase 1 Code Change

Next dependency-ready task: **`TASK-0002` (`ci-compile-baseline-unblock`)**. Obtain a clean Git workspace connected to `mobinis/Self-care-and-life-changing-v3` with JDK 17, Android SDK 36, and emulator/CI access; run `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and API 35 instrumentation tests; resolve all Prompt 9/10 compile/test regressions honestly without weakening assertions or deleting tests; and update `KNOWN_ISSUE_RECONCILIATION.json` and `08_TEST_EVIDENCE.md`.
