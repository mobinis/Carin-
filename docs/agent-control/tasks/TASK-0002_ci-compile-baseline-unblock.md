# TASK-0002 — Unblock Git, Android Toolchain & CI Compile/Test Baseline

- **Task ID**: `TASK-0002`
- **Phase**: Phase 0/1 Gate — Verification baseline unblock (next dependency-ready task)
- **Board Status**: `READY`
- **Dependencies**: `TASK-0001`
- **Blocking Open Questions**: `OQ-0002` (missing `.git/` metadata, JDK 17/Gradle/Android SDK 36/emulator/KVM/release signing, and live CI workflow run artifacts)
- **Related Requirements**: `CAIRN-REQ-0024`, `CAIRN-REQ-0025`, `CAIRN-REQ-0026`
- **Related Findings**: `FND-0001`, `FND-0003`, `FND-0004`, `FND-0005`, `FND-0006`, `FND-0007`, `FND-0008`
- **Related Decisions**: `DEC-0002`, `DEC-0005`, `DEC-0010`
- **Source Scope Boundary**: Verification and environment-capture task first. Do NOT weaken, delete, disable, or quarantine failing tests. Do NOT alter Room schema v5 or release signing config without explicit approval.

## What

Restore live Git repository context (branch, HEAD commit SHA, remote status) and execute the actual Android build, lint, unit test, and API 35 instrumentation baseline in a JDK 17 + Android SDK 36 environment (or via GitHub Actions CI for `mobinis/Self-care-and-life-changing-v3`), reconciling every historical QA failure in `KNOWN_ISSUE_RECONCILIATION.json` with fresh command logs and artifacts.

## Where

- Android project root: `native/` (`applicationId = "io.github.mobinis.cairn"`, namespace `com.selfcarehero.nativeapp`)
- CI workflows: `.github/workflows/native.yml`, `.github/workflows/cairn-qa-emulator.yml`, `.github/workflows/repo-checks.yml`, `.github/actions/setup-cairn-android/action.yml`
- Static & inventory scripts: `scripts/quality/run-qa.sh`, `scripts/quality/validate-test-inventory.py`, `native/scripts/check_kotlin_syntax.py`, `native/scripts/check_static_quality.py`
- Known historical test hotspots to capture evidence for:
  - `ComposeHubsAndFormsRobolectricTest.kt` (L131 `becomingStudioTogglesPromptsAndSwitchesSubTabs`, L205 `growthLibrarySwitchesToCoursesFilterWithoutCrash`)
  - `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` (L744 quick-add sheet close timeout)
  - Historical `AlarmReceiver` NPE / widget-provider spoofed-action crash / `ai_hub` navigation / direct-boot recovery / AI-SSRF-plugin assertions
- Evidence & ledger updates: `docs/agent-control/08_TEST_EVIDENCE.md`, `docs/agent-control/audit/CURRENT_QA_BASELINE.md`, `docs/agent-control/audit/KNOWN_ISSUE_RECONCILIATION.json`, `docs/agent-control/01_PROJECT_STATE.md`
- Root web-preview discrepancy to confirm: `src/` (16 files including `package.json`, `vite.config.ts`, `src/App.tsx`) vs `AGENTS.md §1, §7` (`OQ-0004`)

## Why

Phase 0 ran in a restricted workspace lacking `.git/`, `java`/`javac`, `gradle`, `adb`, `sdkmanager`, Android SDK 36, emulator, `/dev/kvm`, and release signing (`FND-0001`). Consequently, `TST-0102`–`TST-0109` are `BLOCKED` and zero current runtime evidence exists for whether historical CI failures (Run #21 `e1e1ce2`, Run #22 `a27df15`, API 35 45-test clues, `a08dbf6` CI rows, `VM-Prompt9-01` contradiction) are fixed, regressed, or unresolved. Phase 1 implementation cannot safely begin without a truthful baseline.

## Current behavior

- Only non-mutating Python/Node/bash static checks have been executed (`TST-0001`–`TST-0007`), with `TST-0005` (`node --test`) truncated at 600 chars (`PARTIAL`).
- `validate-test-inventory.py` reports `124` unit test files (`1,204` `@Test` annotations) and `15` `androidTest` files (`81` `@Test` / `81` discovered methods).
- `bash scripts/quality/run-qa.sh --tier 1` (`TST-0101`) is `NOT_RUN` because it writes to `native/app/build/reports/qa-lab` and clears `/tmp/cairn_qa_step.log`.
- Gradle `:app:assembleDebug`, `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:assembleDebugAndroidTest`, `:app:connectedDebugAndroidTest`, and `:app:assembleRelease` (`TST-0102`–`TST-0109`) are all `BLOCKED`.
- Pre-existing `docs/quality/TEST_GAPS.md` contains stale counts (`129/1,261`, `131/1,274`, `132/1,278`), a claim that `src/` was deleted, a reference to missing `prune_legacy_files.sh`, and a duplicate item `10.` (`FND-0007`).

## Target behavior

A real Git-backed environment with JDK 17, Android SDK 36, Gradle, and CI/emulator access runs the full baseline suite without modifying assertions or weakening gates, records exact commit SHA, branch, commands, suite pass/fail/skip/quarantine counts, full untruncated `node --test` output, and emulator API 35 logs, and updates every entry in `KNOWN_ISSUE_RECONCILIATION.json` strictly from current evidence.

## Visual spec

Not applicable (build, CI, and QA baseline verification task). Captured emulator screenshots (if produced by `cairn-qa-emulator.yml`) should be linked as baseline visual references without editing UI yet.

## Interaction spec

No user-facing interaction changes. Verify existing automated UI interactions inside unit/Robolectric and API 35 instrumentation suites, especially Becoming Studio tabs, Growth Library Courses filter, and quick-add sheet dismissal.

## State spec

- `TASK-0002` moves `READY` -> `CLAIMED` -> `IN_PROGRESS` once an agent with Git + JDK 17/SDK 36 or CI access claims it.
- Each row in `KNOWN_ISSUE_RECONCILIATION.json` may only transition to `FIXED` with BOTH current source inspection AND a passing current regression test log. Otherwise keep `UNRESOLVED`, `REGRESSED`, `NOT RE-TESTED`, or `NOT APPLICABLE` (with explicit architectural evidence).
- `TASK-0004` stays `BLOCKED` until `TASK-0002` produces verified baseline evidence (and `OQ-0003` resolves token/typography scope).

## Responsive spec

Record baseline emulator viewport, density, API level, and any existing rotation/font-scale stress test outputs produced by `cairn-qa-emulator.yml` without altering layouts.

## Data spec

- Zero schema, migration, Room, DataStore, or Keystore changes allowed during baseline capture.
- Verify `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json` (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`, 13 tables, 0 FKs) passes Room schema checks in CI unchanged.
- Do not commit secrets, keystores, or signing passwords; document release-signing blockers safely without exposing credentials.

## Compatibility

- Toolchain baseline from repository config: AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, Compose BOM `2024.12.01`, Material 3 `1.3.1`, Navigation Compose `2.8.4`, Room `2.6.1`, Robolectric `4.14.1`, R8 enabled for release.
- Verify `verify_agent_skills.py` remains green after any workflow/docs update.
- Clarify `src/` (16 web-preview files) status under `OQ-0004` before any cleanup.

## Accessibility

Capture baseline output of any existing Compose accessibility checks or emulator Accessibility Test Framework runs. Record clearly if API 34+ ATF checks were not executed (Robolectric results are inconclusive per `AGENTS.md §4`).

## Edge cases

- **No local `.git/` or SDK**: if running in a sandbox without Git/JDK 17/SDK 36, STOP and leave `TASK-0002` `BLOCKED` on `OQ-0002` rather than attempting manual mocks or fake builds.
- **Release signing absence**: Run #21 (`e1e1ce2`) historically failed on release-signing config; distinguish unsigned debug baseline pass/fail from signed release artifact blockers.
- **Flaky/timeout instrumentation tests**: if `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:744` times out, capture logcat and view hierarchy; do NOT add `Thread.sleep` or weaken timeouts.
- **Partial `node --test` output**: re-run `node --test` capturing full untruncated stdout to replace `TST-0005` `PARTIAL` status.
- **Stale `TEST_GAPS.md` / `VM-Prompt9-01` claims**: compare against actual CI test discovery (`1,204` unit / `81` androidTest annotations) and never copy old `951/951` or `129/1,261` numbers as current.

## Acceptance criteria

- Active Git branch, HEAD commit SHA, remote URL, and working-tree status are recorded in `01_PROJECT_STATE.md`.
- Full untruncated results are logged in `08_TEST_EVIDENCE.md` for:
  - `node --test scripts/quality/sync-bugs-to-github-issues.test.js scripts/quality/upsert-pr-comment.test.js`
  - `bash scripts/quality/run-qa.sh --tier 1`
  - `cd native && ./gradlew :app:testDebugUnitTest --no-daemon`
  - `cd native && ./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon`
  - `cd native && ./gradlew :app:assembleDebug --no-daemon`
  - `cd native && ./gradlew :app:assembleDebugAndroidTest --no-daemon` (and API 35 emulator run via CI or local KVM)
- Every historical issue in `KNOWN_ISSUE_RECONCILIATION.json` is updated with current commit + command evidence (or explicitly retained as `UNRESOLVED` / `NOT RE-TESTED` with exact blocker).
- No test is deleted, skipped, disabled, or weakened.
- `OQ-0002` and `OQ-0004` are updated with verified facts or explicit remaining blockers.

## Verification plan

- Execute the exact Gradle commands listed in `AGENTS.md §2` on JDK 17 + Android SDK 36 (4–6 GB RAM) or inspect the corresponding GitHub Actions workflow runs (`.github/workflows/native.yml`, `.github/workflows/cairn-qa-emulator.yml`, `.github/workflows/repo-checks.yml`).
- Run `python3 .github/scripts/verify_agent_skills.py` and `python3 scripts/quality/validate-test-inventory.py` on the same commit.
- Record exact pass/fail/skip/quarantine counts, exit codes, log paths, and artifact checksums in `08_TEST_EVIDENCE.md` before promoting `TASK-0002` to `VERIFIED`.
