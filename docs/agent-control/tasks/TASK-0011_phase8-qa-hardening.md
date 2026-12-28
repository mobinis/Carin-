# TASK-0011 — Phase 8: Visual, Accessibility, Performance & Reliability Hardening

- **Task ID:** `TASK-0011`
- **Phase:** Phase 8 — Visual, accessibility, performance and reliability hardening
- **Status:** `BLOCKED`
- **Dependencies:** `TASK-0010` (`BLOCKED`)
- **Source-of-truth references:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (§8.4, §9, §10, §11 Phase 8, §12.1–12.3, §13; Atlas pp. 276–281 / 348–353), `AGENTS.md §2–5`, `docs/agent-control/08_TEST_EVIDENCE.md`, `docs/agent-control/audit/CURRENT_QA_BASELINE.md`, `docs/agent-control/audit/KNOWN_ISSUE_RECONCILIATION.json`

> Note: Phase 0 is strictly read-only. This specification is an implementation and verification blueprint for the final hardening phase; no application source files have been modified, and no Android build/emulator/device verification has occurred in this environment (`FND-0001`).

## What
Run and close the complete visual, accessibility, performance, security, offline/conflict, lifecycle, and adversarial regression hardening pass across the finished five-space Cairn app—covering all **15 PDF §12.1 test dimensions**, all **13 PDF §12.2 cross-feature adversarial cases**, the light/charcoal-dark/density matrix, font scaling `0.85f..2.0f`, `reducedMotion`, TalkBack/ATF on API 34+, process death/reboot, low/mid-range profiling, R8 release verification, and honest issue reconciliation.

## Where
- **Android production root (`native/`):** `applicationId = "io.github.mobinis.cairn"`, namespace `com.selfcarehero.nativeapp`, AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk`/`targetSdk = 36`, `minSdk = 26`, Compose BOM `2024.12.01`, M3 `1.3.1`, Nav Compose `2.8.4`, Room `2.6.1`, Robolectric `4.14.1`, R8 enabled for release (`isMinifyEnabled = true`, `isShrinkResources = true`).
- **Repository test & QA surface (Phase 0 baseline counts):**
  - `237` main Kotlin files (`57` `ui/screens`, `19` `ui/components`, `157` other; 4 outside — `OQ-0012`)
  - `124` unit test files (`1,204` `@Test` annotations)
  - `15` `androidTest` files (`81` `@Test` annotations / `81` discovered methods)
  - QA & CI workflows: `.github/workflows/repo-checks.yml`, `.github/workflows/native.yml`, `.github/workflows/cairn-qa-emulator.yml`, `scripts/quality/run-qa.sh`, `scripts/quality/validate-test-inventory.py`, `native/scripts/check_kotlin_syntax.py`, `native/scripts/check_static_quality.py`
- **Historical baselines to reconcile honestly (never assume current):** PDF Run #109 (`561104d`), Run #21 (`e1e1ce2` release-signing), Run #22 (`a27df15` `testDebugUnitTest`), API 35 45-test clues (`AlarmReceiver` NPE, widget-provider spoofed-action crash, `ai_hub` absent graph, quick-add sheet close timeout, direct-boot recovery returning Corrupt, AI/SSRF/plugin assertions), and `TEST_GAPS.md` drift (`FND-0007`).

## Why
A passing build or single happy-path walkthrough cannot verify a dependable life OS (PDF §12, `AGENTS.md §0`). Phase 8 forces adversarial stress testing across lifecycle, timing, privacy, offline sync, permissions, accessibility, large datasets, and release shrinking so zero critical/high-severity defects remain undisclosed before any release may be labeled `VERIFIED` (PDF §13).

## Current behavior
- Current local environment lacks `.git/`, JDK `17`, Gradle, Android SDK `36`, `adb`, emulator, `/dev/kvm`, and release-signing credentials (`FND-0001`).
- Only static checks (`TST-0001`–`TST-0004`, `TST-0006`, `TST-0007`) passed and `TST-0005` (`node --test`) ran as `PARTIAL` (stdout truncated at 600 chars after first 3 `ok` subtests).
- `TST-0101` (`run-qa.sh --tier 1`) was `NOT_RUN` in read-only Phase 0; `TST-0102`–`TST-0109` (Gradle compile, unit tests, lint, instrumentation, R8 release, device smoke tests) are `BLOCKED`.
- `KNOWN_ISSUE_RECONCILIATION.json` currently records zero false `FIXED` claims.

## Target behavior
1. **Theme / Density / Responsive Matrix:** Validate all 5 spaces + shared shell across **warm ivory light** and **charcoal dark** (not pure black), supported accents, and **Comfortable / Compact / Spacious** density modes on phone and wider viewports.
2. **Accessibility & Motion:** Validate TalkBack traversal order, non-color-only state cues, contrast, 48dp minimum touch targets, `fontScaleFactor` `0.85f..2.0f` truncation/clipping, `reducedMotion`, keyboard/focus traversal, and practical alternatives to Vault Knowledge Map and You Care Garden. Run Accessibility Test Framework (ATF) checks on API 34+ real device/emulator (note: Robolectric ATF results are inconclusive per `AGENTS.md §4`).
3. **Lifecycle, Timing & Recovery:** Verify process death during editing, timer execution, media playback, graph exploration, and navigation; device reboot and reminder/alarm restoration; clock, timezone, and DST changes; monotonic timer elapsed intervals without counting paused time.
4. **Offline, Conflict & Permission Resilience:** Verify offline capture/edit + reconnect conflict surfacing (no silent overwrite), partial/stale data, failed save + retry, notification/exact-alarm permission granted → denied → revoked in system settings, and external URL/media unavailability.
5. **Performance & Scale:** Profile cold startup, workspace transitions, long task lists, multi-day Timeline scrolling, large notes, Global Search, and large Vault graphs on representative low/mid-range Android hardware (no continuous full-graph physics animation, unbounded images, or frame-blocking recomposition).
6. **Security & Release Integrity:** Execute full OWASP MASVS v2.0 review (`AGENTS.md §3.4` for accounts, personal/health/journal data, Room/DataStore/backup, Keystore/PIN/biometrics, networking, permissions, exported components, release R8), confirm zero WebView, confirm Room schema v5 integrity (`5.json`), and validate `:app:assembleRelease` (R8/shrinking) when signing config is available.
7. **All 15 PDF §12.1 Test Dimensions:** First/normal/power/accumulated data; empty/single/typical/large volume; rapid taps & double submit; Back at every modal/screen depth; rotation/config change & process death; reboot & reminder restoration; offline/reconnect/partial sync/conflict; permission grant/deny/revoke; clock/timezone/DST; corrupt/missing/deleted/archived linked items; low storage/failed save; screen reader/large font/reduced motion; dark/light theme & density; AI unavailable/malformed/wrong/rejected; external content unavailable/URL changed.
8. **All 13 PDF §12.2 Cross-Feature Adversarial Cases:**
   1. Delete project while linked tasks remain.
   2. Archive Vault resource used by several projects & lessons.
   3. Reject AI-suggested graph edge, reopen, verify remains rejected.
   4. Complete lesson without passing assessment → no mastery claim.
   5. Submit challenge twice rapidly → no duplicate attempt/project.
   6. Start timer, pause, kill process, reboot, recover → paused time not counted.
   7. Move block across midnight & timezone boundaries → dates/duration intact.
   8. Trigger sub-block reminder while parent block is active → no duplicate alert/double-count.
   9. Hide Home widget referencing task → task remains & searchable.
   10. Open private reflection via Global Search, Home, notification, related-item panel → privacy enforced everywhere.
   11. Navigate Knowledge Map node → Learn item → Back → map focus & selection restored.
   12. Capture offline, edit offline, reconnect with server-side update → conflict surfaced, no silent overwrite.
   13. Change questionnaire answer → prior interpretation marked stale/recomputed transparently; user corrections respected.
   *(Plus explicit PDF p. 21/281 bonus case: skip a care routine repeatedly → zero punitive score, shame language, or destructive streak behavior.)*

## Visual spec
- Verify zero unapproved placeholders, truncated hero strings (unlike PDF pp. 263/335), overlapping cards (unlike PDF pp. 215/287, 224/296), unreadable text over imagery (unlike PDF p. 221/293), or unapproved pure-black dark backgrounds.
- Confirm glass/gradient/shadow treatments remain readable over busy illustrations in both themes and do not degrade low-RAM rendering.
- No speculative visual redesign in Phase 8—only defect fixes backed by captured evidence and regression tests.

## Interaction spec
- Rapid repeated taps, fast tab/space switching, Back pressing at every modal/dock/child depth, and drag/resize gestures with touch/keyboard fallbacks behave deterministically without ANRs, crashes, or duplicate writes.
- Every visible control produces real feedback or is clearly disabled with explanation.

## State spec
- Confirm full coverage of every PDF §9 state (first-use, empty, loading/skeleton, partial/stale, offline/degraded, save-in-progress/success/failure+retry, unsaved draft, validation error, duplicate/conflict, deleted/archived link, permission denied/revoked, process recreation, session expiry where applicable, large dataset, accessibility/reduced motion).
- Secondary failures (AI, external media, network) never block access to saved notes, tasks, or lessons.

## Responsive spec
- Test narrow phone, standard phone, landscape, split-screen/multi-window, and tablet widths across `fontScaleFactor` `0.85f..2.0f` and Comfortable/Compact/Spacious density modes.
- Verify edge-to-edge system bars, IME padding, and floating dock clearance with zero clipped text or hidden primary CTAs.

## Data spec
- Verify Room DB v5 (`5.json`, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) integrity, empty/populated/upgrade/backup-restore paths, and zero destructive migrations or silent history loss.
- Confirm `KNOWN_ISSUE_RECONCILIATION.json` uses only exact statuses (`FIXED`, `REGRESSED`, `UNRESOLVED`, `NOT RE-TESTED`, `NOT APPLICABLE`) and promotes to `FIXED` **only** with live source + passing regression evidence on the identified commit.

## Compatibility
- Verify across API `35` primary emulator/device matrix plus API `34` and API `26` (`minSdk = 26`, `targetSdk = 36`) per `.github/workflows/cairn-qa-emulator.yml`.
- Preserve `io.github.mobinis.cairn`, Direct Boot alarm storage, Keystore/PIN/biometric lock, R8 release shrinking rules, and zero-WebView invariant (`AGENTS.md §5`).
- Run `verify_agent_skills.py` and keep `docs/engineering/ENGINEERING_LESSONS.md`, `docs/quality/BUG_REGISTER.md`, and `docs/quality/TEST_GAPS.md` honest and aligned (fix stale counts only with live proof in an authorized maintenance step).

## Accessibility
- Execute ATF checks on API 34+ real device or emulator (never rely on Robolectric alone for ATF pass claims).
- Verify TalkBack navigation across dock, Universal Create, Global Search, Timeline, Learn lessons/labs, Vault list alternative, and You care list alternative.
- Verify contrast ratios in warm light and charcoal dark themes, 48dp touch targets, `0.85f..2.0f` font scaling, non-color-only state badges, and `reducedMotion` mode.

## Edge cases
- All 15 PDF §12.1 dimensions and all 13 (+ care-skip) PDF §12.2 adversarial cases listed above.
- Historical CI failure modes re-checked explicitly: `AlarmReceiver` NPE, widget-provider spoofed-action crash, `ai_hub` absent graph, quick-add sheet close timeout, direct-boot recovery returning Corrupt, AI/SSRF/plugin assertions, `becomingStudioTogglesPromptsAndSwitchesSubTabs`, `growthLibrarySwitchesToCoursesFilterWithoutCrash`, and release-signing configuration (Run #21).
- Forbidden shortcuts strictly enforced (`AGENTS.md §0.3`): no deleting/disabling/skipping tests (`@Ignore`/`@Disabled`), no weakening assertions, no `Thread.sleep` masks, no swallowing exceptions, no `continue-on-error: true`.

## Acceptance criteria
- Zero open critical/high-severity defects; every lower-severity issue has a documented disposition in `05_FINDINGS_REGISTER.md` and `KNOWN_ISSUE_RECONCILIATION.json`.
- All 15 §12.1 dimensions and 13 (+ care-skip) §12.2 adversarial cases executed with recorded evidence (commit/branch, device/API, exact commands, pass/fail/skip/quarantine counts, logs, root causes, regression tests).
- Static QA, `:app:lintDebug`, `:app:testDebugUnitTest`, `:app:assembleDebug`, API 35/34/26 instrumentation, ATF checks, and `:app:assembleRelease` (when signing is configured) run genuinely on the identified commit.
- Remaining limitations and unexecuted environments are explicitly disclosed—never labeled `VERIFIED` or `all tests pass` if any suite did not execute.

## Verification plan
- **Repository & Static QA (from root):** `python3 .github/scripts/verify_agent_skills.py`, `python3 scripts/quality/validate-test-inventory.py`, `python3 native/scripts/check_kotlin_syntax.py native/app/src`, `python3 native/scripts/check_static_quality.py`, `bash scripts/quality/run-qa.sh --tier 1`.
- **Android Build, Unit, Lint & Release (from `native/` with JDK 17 + SDK 36):** `./gradlew :app:testDebugUnitTest --no-daemon`, `./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon`, `./gradlew :app:assembleDebug --no-daemon`, and `./gradlew :app:assembleRelease --no-daemon` (requires signing config; document blocker if absent).
- **Cloud Emulator / Device Lab:** Run `.github/workflows/cairn-qa-emulator.yml` covering API 35 (`--min-tests 80`), API 34/26 matrix, chaos/deep-link/rotation/font-scale/Monkey stress testing, logcat + screenshot diagnostics, ATF accessibility checks, and low/mid-range device profiling.
- **Required QA report format (PDF §12.3):** Include build/commit/branch ID, device/emulator model + Android API, exact commands, suite names + pass/fail/skip/quarantine counts, failure logs/reproduction steps, severity/impact, evidence-backed root cause, fix & regression test mapping, and remaining unknowns/limitations.
