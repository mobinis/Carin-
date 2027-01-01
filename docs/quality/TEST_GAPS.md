# Cairn Test Gaps & Environment Blockers
Honest record of execution checks **blocked in this container** and remaining test-coverage gaps across the native-only Android repository.

> **Phase 2 update (`2026-12-26`):** The React/Vite preview (`src/`), web tests, root JS manifests/lockfiles, `docs/site/`, and `pages.yml` were deleted under Blueprint Prompt 2. Historical Web Companion notes below are retained as historical evidence only and no longer describe tracked code.

---
## 1. Environment Blockers in This Sandbox (gVisor Container)
- **No JDK 17 / Android SDK 36 / Gradle Execution:** `java`, `javac`, `kotlinc`, `gradle`, `adb`, and `emulator` are not installed (`ANDROID_HOME` and `JAVA_HOME` unset). `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:compileDebugAndroidTestKotlin` **did not run locally** and require GitHub Actions CI (`.github/workflows/native.yml` & `.github/workflows/cairn-qa-emulator.yml`).
- **No `/dev/kvm`:** Hardware-accelerated Android emulators (`x86_64`) cannot boot inside the sandbox.
- **No `.git` / Remote Push Access:** Workspace has no git remote credentials; deliverables are inspected as local file diffs and archived in `public/downloads/CAIRN_MAIN_AGGRESSIVE_QA_SYSTEM.zip`.

---
## 2. Unverified or Partially Covered Test Surfaces

### Native Android
1. **Compose Interactive UI Coverage on Hubs (`QA-NATIVE-01` — ADDRESSED):**
- Added `native/app/src/test/java/com/selfcarehero/nativeapp/ComposeHubsAndFormsRobolectricTest.kt` exercising Compose interactive UI, button clicks, and empty form validation rules across Life Atlas, Becoming Studio, Fieldbook, and Library/Courses.
- Added Phase 3.1/3.2 foundation test suites (`ErrorHandlingHardeningTest.kt`, `ComposeNavigationAndDeepLinkRobolectricTest.kt`, `PersistenceAndProcessDeathRecoveryRobolectricTest.kt`, `DataIntegrityAndDriftDiagnosticsTest.kt`, `PerformanceScalingAndResourceBudgetTest.kt`, `AccessibilityAndScaleComplianceTest.kt`), Phase 4 Flagship English Speaking Studio suites (`EnglishPracticeStudioEngineTest.kt`, `EnglishPracticeStudioUiAndNavigationRobolectricTest.kt`), and Phase 5 Personal Development Ecosystem suites (`PersonalDevelopmentEcosystemEngineTest.kt`, `PersonalDevelopmentEcosystemUiRobolectricTest.kt`), plus 2 new instrumentation tests in `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt` while strengthening navigation/fuzz assertions in existing instrumentation suites without altering catalogue test names.
- Total native test suite now includes `129` unit test files (`1,261 @Test` methods, including `CuratedResourceEngineTest.kt`, `CuratedResourceImportEngineTest.kt`, `BugReportEngineTest.kt`, and widget update regression coverage in `Phase2AuditRegressionTest.kt`) and `15` instrumentation test files (`93 @Test` methods, including `CairnShareAndResourceImportInstrumentationTest.kt`). Execution of all Kotlin compile, JVM unit, Lint, and `androidTest` targets remains blocked locally (`CI_PENDING`) until run under JDK 17 + Android SDK 36. Physical microphone recording (`RECORD_AUDIO`) remains intentionally omitted from `AndroidManifest.xml` under `P3-VOICE-01` owner approval gating, so `VoiceCaptureCapabilityInspector` truthfully surfaces `MANIFEST_GATED` in the UI until hardware recording is authorized. Also, live external OS share-sheet chooser dispatch across third-party apps requires a physical/emulator OS target after APK build.
2. **Real Live LLM HTTP Endpoints:** Automated tests intentionally run against `LoopbackHttpTestServer` to stay offline, zero-cost, and deterministic; live Gemini / OpenRouter / Groq / Anthropic / Ollama network verification remains a manual opt-in check.
3. **Physical-Device Power Cycle & OEM Doze Immunity:** True reboot `LOCKED_BOOT_COMPLETED` Direct Boot delivery and One UI / Xiaomi / MIUI background battery killer behavior cannot be fully proven on a cloud emulator.
4. **Hardware `BiometricPrompt` UI:** Emulator cannot validate real fingerprint/face sensor failures and OS credential fallbacks.
5. **Real `DocumentsUI` SAF Picker Round-Trip:** Crash safety on missing picker (`ActivityNotFoundException`), bitmap `OutOfMemoryError`, and corrupt stream decoding are unit/instrumentation tested, while external Gallery/Files provider return intents depend on a real OS picker package.
6. **Compose Accessibility Test Framework (ATF API 34+):** Meaningful ATF checks require real API 34+ emulator/device runs (Robolectric ATF results are inconclusive per `enabling-accessibility-checks` skill); deterministic Robolectric `fontScale = 2.0f` and `reducedMotion = true` semantic/clip/touch-target checks are now covered in `AccessibilityAndScaleComplianceTest.kt`.
7. **`Square24HourDayGrid` Pixel-Diff Goldens:** Interactive open/occupied slot clicks and date switches are verified in UI instrumentation (`CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest`), while visual pixel-diff baselines remain a future add-on.
8. **Release APK R8 Runtime Verification:** `:app:assembleRelease` (`isMinifyEnabled = true`, `isShrinkResources = true`) runs only in `.github/workflows/native.yml` with keystore/JVM CI. (`proguard-rules.pro` audit confirmed all `@Serializable` classes under `domain/`, `plugins/`, and `alarms/` are covered.)
9. **CI Run #13 Re-Run & Phase 3 Navigation/Persistence/Perf/A11y Suites Pending Live JDK 17 + Emulator Run:** Decoupled `.github/workflows/{native.yml,cairn-qa-emulator.yml}`, `prune_legacy_files.sh`, new Robolectric navigation/persistence/error-handling/perf/accessibility unit suites, and upgraded instrumentation assertions have **not** executed against real JDK 17 Gradle or an API 35/34/26 emulator yet. See `docs/quality/EMULATOR_QA_PIPELINE_REPORT.md`.
10. **Quick Add FAB route-visibility regression (EL-057 follow-up):** local static/QA checks pass, but the fix (hide FAB on `SanctuaryRoute.GROWTH` / conflicting overlays; not on `selectedGrowthHub == null`) must be confirmed by the 6 previously failing instrumentation tests on CI (`CairnEndToEndJourneysInstrumentationTest.quickAddSpeedDialAndMoreOptionsSheetRouteToSettings`, `CairnAggressiveEmulatorChaosInstrumentationTest.heavyDatasetStressRendersHomePlanAndReflectWithoutOomOrAnr`, `CairnShareAndResourceImportInstrumentationTest.inAppCaptureFromQuickActionsAndIdempotentReimport`, `CairnWholeAppChaosReceiversAndAccessibilityInstrumentationTest.allTwelveRoutesSurviveDoubleTapAndBackNavigationStress`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.universalQuickAddSheetOpensAndClosesCleanly`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.quickActionsSpeedDialEveryTileRoutesWithoutCrash`).
10. **`plugin://` Deep-Link Runtime Verification (`N-BUG-22` & `QA-PHASE31-NAV` — FIXED LOCALLY, CI PENDING):** `MainActivity.sanitizeNavExtra` accepts strictly validated `plugin://<id>[/<screen>]` URIs and defers consumption until `!isStateLoading`; Robolectric Compose (`ComposeNavigationAndDeepLinkRobolectricTest.kt`) and `Phase2NavigationAndHomeTest.kt` regression checks were added, while real emulator navigation into an installed plugin remains pending CI execution.

### Web Companion & CI Quality Tooling
1. **Interactive Form Validation & Action Logic (`actionValidationEngine.ts` — COVERED):**
- Added `src/engines/actionValidationEngine.ts` covering CBT thought isolation, reminder time normalization, past-midnight split block clamping, completed workout set counts, exact-ID AI Undo targeting, unsupported agent tool refusal, and monotonic ID generation (`src/engines/__tests__/actionValidationEngine.test.ts`).
2. **Cross-Layer V4 Capabilities & Accessibility Audits (`2026-12-22` — ADDRESSED LOCALLY):**
- Added pure engines and `node:test` coverage for `G4` `.clx` Universal Learning Packs + `TD-07` visual pack builder, `G6` `.cxext` Declarative Extension Platform, `G7` Safe AI Gateway, `G3` 7-stage Competence Progression & Guilt-Free Weekly Rhythm, and `G8` local-first Web Voice Practice Studio (`src/engines/__tests__/v4Capabilities.test.ts`, `src/engines/__tests__/competenceAndVoice.test.ts`).
- Added JUnit 4 parity suites (`V4CapabilitiesEngineTest.kt`, `CompetenceRhythmEngineTest.kt`) — local syntax/static QA pass, JDK 17 execution remains `CI_PENDING`.
- Ran deterministic static WCAG 2.1 AA token audit across Web `src/index.css` (`140` pairs) and Native `Color.kt` (`53` pairs) — fixed all detected `< 4.5:1` failures (`0` remaining). See `docs/quality/WCAG_CONTRAST_AUDIT.md`.
- Live browser interactions, modal escape resets, zero-overflow mobile checks, and accessibility labels verified via headless Chromium (`playwright-cli`).
3. **Web Audio Oscillator & Browser Notifications:** Headless Chromium cannot inspect speaker audio frequency fidelity or OS notification tray UI directly; verified only up to browser API call boundaries without exceptions.
4. **Browser Quota Exhaustion (`QuotaExceededError`):** Simulated via storage guard tests, while physical browser disk-full behavior varies by engine.
5. **Chaos Harness Mock-`adb` Coverage (Added 2026-12-24):** `scripts/quality/run-aggressive-emulator-chaos.test.sh` (3/3 PASS) now verifies `14/14` routes & hubs happy path, `pm path` install-failure refusal, and preserved ADB return codes (`rc=7`, `rc=42`) offline. Real booted-emulator runs (API 31/34/35) remain blocked in this container.
6. **Prototype-Consolidation & Accessibility/Layout Changes (Added 2026-12-25):** Local static/lint/web/analyzer checks pass (EL-057), while native Kotlin compilation, `:app:lintDebug`, unit/instrumentation tests, and fresh emulator visual captures for the new inset/accessibility fixes remain **CI_PENDING** because this container still has no JDK 17 / Android SDK 36 / adb / KVM. Old XML corpus re-analysis verifies analyzer logic only; it cannot prove the Kotlin fixes render correctly until CI emulator runs.

---
## 3. Phase 2 / Vault 5-Tab / Global Capture Inbox Verification Status (2026-12-26)
- **Executed locally:** `check_kotlin_syntax.py` (394 files), `check_static_quality.py` (248 main / 131 unit / 15 androidTest), `validate-test-inventory.py` (131 unit / 1,274 `@Test`; 15 androidTest / 93 `@Test`), `change_impact_planner.py --self-test`, `agent_guardrails.py --strict` + `--self-test`, `verify_agent_skills.py`, QA self-tests, Node QA script tests, `run-qa.sh --tier 1` (prior baseline).
- **Not run locally (BLOCKED):** `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:compileDebugAndroidTestKotlin`, and all API 31/34/35 emulator suites (no JDK 17 / Android SDK 36 / adb / KVM).
- **CI on `65a208b` (after Phase 2 + `style.text1` fix):** `Repository Checks` PASS; APK + androidTest compile PASS; JVM 1,264/1,265 PASS (1 stale `Back to Home` assertion, fixed locally); API 31 instrumentation 92/93 PASS (1 stale Growth Library assertion, fixed locally); QA gate failed by design on those two upstream failures. Both root causes documented in `EL-060` / `BUG_REGISTER.md`.
- **New Phase 5 coverage added locally (CI pending):** `CaptureInboxEngineTest.kt` (7 pure-JVM tests: validation, ordering, optional labels, reclassify, archive/restore/trash/permanent delete, canonical task/goal/note conversions with idempotent lineage, Vault snapshot counts, Global Search capture indexing + Journal lock isolation, wiring contracts) and `SanctuaryViewModelCoreAndPersistenceTest.globalCaptureInboxPersistsAcrossRestartAndConversionWritesCanonicalTask` (Robolectric Room persistence across VM restart + trash/restore).
- **Remaining gaps:** API 34 font 1.6 timeouts (`insightsAllSixTabs...`, `inAppCaptureFromQuickActions...`), Prompt 9 duplicate AI/plugin/developer panels, `OPEN-001` owner browser localStorage recovery, owner-gated `OPEN-003`–`OPEN-007`.

---
## 4. Phase 3 Security Hardening — CI Closure (`2026-12-27`)
- **Executed on GitHub Actions (commit `a08dbf6` on `main`):**
- `Repository Checks` (`52047923225`): **PASS** — static QA + agent-skills verification.
- `Native Android APK` (`52047923245`): **PASS** — `:app:testDebugUnitTest` (`1,278/1,278`, `128` XML files, `0` failed/errors/skipped, `425/425` catalogue, `45.26%` line coverage), `:app:lintDebug` (`0` errors), `:app:assembleDebug` + APK verification, `:app:compileDebugAndroidTestKotlin`; signed release `publish-release` **SKIPPED**.
- `Cairn Visual QA Lab & Emulator CI` (`52047923252`): **PASS** — JVM/coverage/lint `1,278/1,278`; API 31 Visual QA & Chaos Exploration passed with no crashes/ANRs/fatal Cairn exceptions; API 31 instrumentation **`93/93`** (`0` failed/errors/skipped); Publish HTML QA Lab & quality gate passed. Nightly Compatibility Matrix **SKIPPED**.
- **Local environment status:** still `BLOCKED` for JDK 17/Gradle/Android Lint/APK/emulator (no JDK 17, Android SDK 36, adb, or `/dev/kvm`); local static checks passed (`395` `.kt`, `0` syntax/static violations; inventory `132` unit / `1,278 @Test`, `15` androidTest / `93 @Test`).
- **Remaining unverified surfaces (not proven by green CI):** physical-device biometrics, Direct Boot reboot, OEM Doze/battery killers, real Android Keystore invalidation, SAF picker round-trips, physical TalkBack ATF, live third-party AI HTTP endpoints, API 34/35 / 1.6×–2.0× font nightly matrix (skipped), and signed release APK/R8 runtime (keystore secrets not configured).
## Prompt 9 Test Gaps (2026-12-27)

**Android instrumentation gap**: 0/80 methods (met) - 81 android @Test methods discovered, exceeding the required 80 threshold. New gateway instrumentation tests: CairnAiGatewayPermissionAndTransportInstrumentationTest.kt (5 methods).

**Unit test gap**: 0/1000 methods (met) - 1204 unit @Test methods discovered, exceeding the required 1000 threshold.

**Catalogue gap**: 0 missing/skipped entries in docs/quality/cairn_qa_test_catalogue.json (398 entries reconciled, all still-existing test methods preserved).

**Remaining risks**:
- Some QA suite source-contract assertions still adapting to new gateway symbol names (migrated via catalogue ID mapping)
- Physical-device verification blocked (no JDK 17/Gradle/emulator in this environment)
- Live AI endpoint testing blocked (no API keys or network access for production endpoints)
- Signed release APK signing blocked (no signing config available)
- Emulator chaos/deep-link/rotation/font-scale/Monkey stress testing: CI will run API 31/35 matrix but local reproduction not possible

**New tests added**: CairnAiGatewayPermissionAndTransportInstrumentationTest.kt added with 5 gateway permission and transport verification methods.

---
## Prompt 10 Completion (2026-12-27)

Phases 1-5 (foundation, universal capture, progress OS, learning OS hierarchy, 12 life domains) are now implemented:

- Phase 1: 12 life domain IDs + data classes in Models.kt; 12 AppState domain confidence fields added (backward-compatible via default values).
- Phase 2: Universal capture Inbox restored to canonical design (CaptureInboxEngine with addCapture, reclassify, convertToTask/Goal/Note, archive, trash, restore, deletePermanently) matching SanctuaryViewModel API.
- Phase 3: Progress OS with 6 types (Activity, Completion, Knowledge, Skill, Outcomes, Consistency) in ProgressOsEngine.kt.
- Phase 4: Learning OS hierarchy (LearningConcept, LearningModule, LearningLesson, LearningPathway, LearningProgressByConcept, LearningPathwayProgress) + LearningFoundationEngine (foundational chain, prerequisite checks, effective difficulty) + MasteryState (7 states) + LearningOsEngine (advance/regress mastery, learning path, lesson structure generation, pathway progress) in LearningHierarchyEngine.kt and LearningOsEngine.kt.
- Phase 5: DomainChip.kt UI component + TodayScreen integration showing 12 domain chips with confidence coloring.

New bugs found and fixed during real-QA (see BUG_REGISTER.md):
- N-PROMPT10-KOTLIN-01: elvis precedence type mismatch in LearningHierarchyEngine.arePrerequisitesMet.
- N-PROMPT10-NULLASSERT-01: null assertion (!!) in LearningHierarchyEngine.getEffectiveDifficulty.
- N-PROMPT10-IMPORT-01: missing java.time.Instant import in LearningOsEngine.regressMastery.
- N-PROMPT10-STUB-01: LearningOsEngine.arePrerequisitesMet was a stub returning true; now properly checks prerequisite mastery states.
- N-PROMPT10-DOMAINFIELDS-01: missing 12 domain confidence fields in AppState (TodayScreen referenced them).
- N-PROMPT10-DOMAINCHIP-SYNTAX-01: DomainChip.kt had invalid imports and syntax errors; rewritten cleanly.
- N-PROMPT10-TYPEMISMATCH-01: `engagementRate = (...).toInt()` assigned Int to a Double property in ProgressOsEngine.updateConsistencyRecord.
- N-PROMPT10-DIFFICULTY-LOGIC-01: getEffectiveDifficulty treated unseen prerequisites as met and had inverted escalation; prerequisites now require level >= 3 and missing prereqs raise difficulty one step.
- N-PROMPT10-CHAIN-INFINITE-LOOP-01: getPrerequisiteChain and findFoundationalChain looped/duplicated on cyclic prerequisite graphs; both now use visited sets.
- N-PROMPT10-DOMAINCHIP-REWRITE-01: DomainChip rewritten with valid Surface/ BorderStroke + single ellipsized Text.
- N-PROMPT10-CAPTURERECORD-PAREN-01: CaptureRecord data class was missing its closing `)`, breaking parsing of the rest of Models.kt.
- N-PROMPT10-LEARNINGECOSYSTEM-DUP-01: dangling duplicate property block remained after the LearningEcosystemState data class.
- N-PROMPT10-ENUM-INIT-01: MasteryState enum used an `init` block with parameters (invalid Kotlin); rewrote with constructor property parameters.

Remaining verification gaps (require CI or external environment):
- New engine files have no dedicated unit tests yet (they will be compile-verified by CI).
- Physical-device verification blocked.
- LearnHubScreen concept exploration/search and YouHubScreen progress dashboard/insights/self-assessment remain to be implemented.

---
## 5. Phase 8 Hardening Status & Live Inventory (`2026-12-28`)
- **Executed locally (`PASS`):**
- `python3 .github/scripts/verify_agent_skills.py`: `16` skill files, `4` licenses, `3` workflow docs `OK`.
- `python3 native/scripts/check_kotlin_syntax.py native/app/src`: `0` syntax/duplicate traps across `393` Kotlin files.
- `python3 native/scripts/check_static_quality.py`: `0` static quality violations across `248` main, `130` unit test, and `15` androidTest files.
- `python3 scripts/quality/validate-test-inventory.py`: **`130` unit test files (`1,250` `@Test` annotations)** and **`15` instrumentation files (`81` `@Test` annotations / `81` discovered methods)**, `errors: []`.
- `bash scripts/quality/run-qa.sh --tier 1`: **`20/20 PASS`** (`OVERALL: OK`).
- **Added / Strengthened in Phase 8 (Local Static Verified Only — JDK 17 CI Pending):**
- `Phase8IntegrationAndPolishTest.kt`: 48dp workout stepper & Horizon touch targets, `#0B0F17` & `SageSanctuary*ColorScheme` removal checks, `FLAG_IMMUTABLE` across alarm/widget `PendingIntent`s, PDF §12.2 Case 2 (archived Vault resource preservation), Case 5 (rapid challenge double-submit dedup), Case 7 (midnight block split & rollover), Case 9 (hide Home widget preserves searchable task), Case 10 (Home journal-lock privacy mask), Case 13 (stale Understand hypotheses + user-correction preservation), and compassionate non-punitive Care skip.
- `AccessibilityAndScaleComplianceTest.kt`: `SanctuaryStatePanel` rendering across warm light + `compact` density + `0.85x` font scale and charcoal dark + `spacious` density + `reducedMotion = true` (`>= 48dp` CTA).
- **Still Blocked / Requires GitHub Actions CI & Physical Device:**
- `./gradlew :app:testDebugUnitTest --no-daemon`, `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease` (R8 + signing secrets).
- API `35`, `34`, `26` instrumentation suites + Accessibility Test Framework (ATF requires API 34+ device/emulator; Robolectric ATF is inconclusive).
- Hardware BiometricPrompt, Direct Boot physical reboot, OEM Doze battery killers, and low/mid-range Android frame profiling.

---
## 6. Post-`817150c` CI Runtime Failure Round (`2026-12-29`)
- CI run `52443974411` (commit `817150c`) compiled all unit tests but failed **11** at runtime across `CrossSpaceIntegrationEngineTest` (2), `V4CapabilitiesEngineTest` (3), `SecurityHardeningRound2Test` (1), `Phase9HardeningAndAuditTest` (2), `Phase2NavigationAndHomeTest` (1), `NativeIdentityContractTest` (1), `WholeAppPolishContractTest` (1), and `CairnAggressiveWholeAppFuzzAndStressTest` (2). Root-cause fixes landed locally (see `EL-077` / BUG_REGISTER `CI-817150C-*` rows).
- **Update (`47f38ed`, run `52455300154`):** Cairn Visual QA Lab & Emulator CI completed **success** — JVM unit tests, Android Lint, API 31 instrumentation (84/84), and chaos exploration all green for the round-1+2 fixes. The same-sha Native Android APK run was cancelled (superseded by later pushes; branch concurrency), so the signed R8 release path remains unverified. Local-only status before CI was `PARTIALLY VERIFIED`; these rows are now CI-verified via the Visual QA workflow (see EL-079).
- **Remaining risk:** source-text contract tests (brand scan, polish scan, Phase9 source assertions) remain brittle to copy/comment edits; any future quoted string containing banned literals in comments will re-trip them by design.

---
## 7. PDM (Development Modules) Verification Status (`2026-12-31`)
- **Verified via CI on landed commits:** PDM-T1 contract profile/tests (`b4292e5`), PDM-T2/T3 first slice card/create/pause/detail (`392d76d`), activity schema JVM unit+lint (`b9449bc`). Pause-label Robolectric race fixed in `b2bd803` (JVM lane green; EL-090).
- **Pushed through `126eac5` (CI pending at time of writing):** `00f5a0f` lifecycle actions (pin/hide/archive/restore/reorder/rename/duplicate/export/delete) + two-step create preview; `4edcc76` progress summary card; `7226eeb` cross-space `DEV_MODULE` resolver; `1acca30` Growth Evidence bridge + `development_module` source-type handling; `ecfc700` opt-in module search; `c8b72b8` Home pinned-module card + next-action helper; `67c0960` acceptance skeleton; `1c5cde6` scoped capability ids (`cairn.read.development_modules`, `cairn.read.vault_resources`); `e34321e` scoped AI context wired into `AiGatewaySection`; `126eac5` search catalog kind cross-check, empty-slug deep-link guard, skill-description keywords (`CI-C8B72B8-DEVMOD-SEARCH-01`, EL-091).
- **Implemented locally, CI pending (canonical-links + approvals slice):** `DevelopmentModuleCanonicalLinks` (package `ref_*` + runtime `link_*` read-only resolution across Plan task/time block, Learn resource, Vault note/tag/capture, Growth evidence, scorecard key; missing/archived honest badges) with detail-dialog "Linked records" section; `DevelopmentModuleApprovals` (module proposals for Plan time block, Learn "Save to Recall", Vault capture; no canonical write before explicit approval; duration coercion 5..480; deterministic action ids + done markers); host queue in `SanctuaryViewModelDevelopmentModules.kt` with capability check against granted module capabilities, approve/decline UI in card + dialog; `DEV_MODULE` wired into `validateCrossSpaceLinkCreation` (both directions, duplicate/self checks); factory modules now request scoped write capabilities. Tests: `DevelopmentModuleCanonicalLinksTest`, `DevelopmentModuleApprovalsTest`, extended `CrossSpaceDevelopmentModuleResolutionTest` + `DevelopmentModulesSectionRobolectricTest`.
- **Local static gates on pending tree:** `check_kotlin_syntax.py` 0 traps across 432 Kotlin files; `check_static_quality.py` 0 violations across 266 main / 150 unit / 16 androidTest files; `validate-test-inventory.py` OK (150 unit files, 1376 `@Test`; 16 androidTest files, 84 `@Test`).
- **Remaining test gaps for PDM tasks:**
- No dedicated instrumentation create-flow test for the two-step create dialog or the Manage actions; Robolectric covers controller persistence, card pause/resume, and pending-approval/linked-records UI.
- No dark-theme / font-scale / reduced-motion instrumentation pass for the module detail/activity players yet.
- `DevelopmentModuleActivityCards` interactions (choice answer check, reflection save, assessment save, routine logging) are covered by controller persistence tests, not by per-widget semantics tests.
- Evidence bridge has no production UI caller yet; cross-space edge persistence is still validation-only (no persistent edge store exists).
- Vault capture proposal has unit coverage but no dedicated button in the exercise player yet; Vault resource AI context items remain unimplemented (EXT-T9).
- Development-module AI context has unit/Robolectric coverage but no dedicated UI/instrumentation test for scope grant/revocation across the `AiGatewaySection` composable.
- Import of exported module JSON into the store (re-install round-trip) is validated through `parseAndValidateImportJson`, not yet through a UI import flow.

---
## 8. EXT-T8 Vertical Slice Coverage (`2026-12-31`)
- **Added (pure JVM, no Android/Robolectric dependency):** `StudioV3CompilerTest` (template project compiles to a valid `ExtensionPackageV3`; sanitize plugin id; unknown capability omitted with warning; invalid placement omitted with warning; draft store save/load/list/delete round-trip; compiled package stage+activate in `ExtensionPlatformV3Store`).
- **Local static gates on pending tree:** `check_kotlin_syntax.py` 0 traps across 439 Kotlin files; `check_static_quality.py` 0 violations across 271 main / 152 unit / 16 androidTest files; `validate-test-inventory.py` OK (152 unit files / 1384 `@Test`; 16 androidTest files / 84 `@Test`).
- **Remaining test gaps:** no Robolectric/Compose tests for the new V3 review dialog toggles, Studio canvas Save Draft / Drafts / Compile V3 actions, or the V3 runner screen (reuses the shared declarative runtime view, so runtime behavior is V2-runtime-backed); no end-to-end "compile → stage → open runner → run workflow" instrumentation test; EXT-T12 adversarial/migration/perf gate still open; PDM-T4 cross-space edge store and PDM-T2 8-step guided flow remain open.
- **CI status (2026-12-31):** EXT-T8 slice verified green on commit `62df90f` (Repository Checks, Native Android APK incl. instrumentation compile, Android JVM Unit Tests + Coverage & Lint, Build App Debug APK, Build Instrumentation Test APK, Visual QA Lab, Emulator Instrumentation). Remaining gaps: no Robolectric/Compose tests for the V3 review dialog toggles, Studio canvas Save Draft / Drafts / Compile V3 actions, or the V3 runner screen; no end-to-end compile → stage → open runner → run workflow instrumentation test; EXT-T12 adversarial/migration/perf gate still open; PDM-T4 cross-space edge store and PDM-T2 8-step guided flow remain open.

---
## 9. EXT-T12 Adversarial/Migration/Perf Slice (`2026-12-31`)
- **Added:** `ExtT12AdversarialMigrationPerfTest` (pure JVM, no Android dependency) — malformed JSON rejection for the v2/v3 import parsers, permission grant/deny/revoke matrix (default deny, hard-denied `host.password`, revoke), v3 store rejection of an invalid `pluginId` plus `VERSION_DOWNGRADE_BLOCKED`, v2→v3 migration round-trip via the connected-study template, hostile draft JSON rejection, and the 10-active-extension stage/load structural profile.
- **Remaining gaps (honestly unverified):** kill-loop crash isolation, device-profile timing budgets (startup/frame/render/memory/DB ops for 10 active extensions), and workflow-level adversarial corpus (ZIPs/manifests/module content) beyond the deterministic malformed-JSON/draft cases.
- **CI status (2026-12-31):** EXT-T12 slice verified green on commit `148f2d5` (Repository Checks `52933949568`; Native Android APK `52933949625`; Visual QA `52933949564` incl. 1390 JVM unit tests + Android Lint, debug APK, instrumentation test APK, Visual QA Lab, API 31 Emulator Instrumentation). Earlier `079cce3` failed one unrelated flaky Robolectric assertion (`MoneyPillarUiRobolectricTest.kt:197`, `N-BUG-53`), which passed on `5669bc7` and `148f2d5`.

---
## 10. EXT-T9 Extension Search Indexing Test Coverage (`2026-12-31`, updated `2027-01-01`)
- **Delivered & verified:** `DevelopmentModuleSearchIndex` (module-only opt-in projection, `searchIndexed` on `DevelopmentModuleSpec`) with `DevelopmentModuleSearchIndexTest`; `VaultResourceAiContext` + `DevelopmentModuleAiContext` wired into `AiGatewayEngine` with their tests.
- **Reverted (never compiled):** a speculative generic `ExtensionSearchIndex` + `ExtensionSearchIndexTest` (all-v3-kinds projection) and a non-module `extensionSources` block in `DevelopmentModuleAiContext` were added in `36fc07a`/`9a733cf`. CI `build-native-apk` / `Verify Instrumentation Test Compilation` failed: `ExtensionSearchIndex.kt` was missing its `package` + imports (dozens of unresolved references) and `DevelopmentModuleAiContext.kt:127` had `Expecting an element` (`++` used for list concat instead of `+`, `single { element }` misused inside `flatMap`, and a nullable `pkg.developmentModule` passed to a non-null `sourceFrom`). The local regex syntax checker reported 0 traps because it does not type-check. All six post-`f8cea0c` Kotlin files were restored to the last APK-green tree `f8cea0c`; the generic extension search/AI parity remains a future platform-level decision.
- **Lesson:** new Kotlin files must include `package` + imports and be type-checked; the regex checker is a trap/duplicate guard only, not a compiler. Prefer small slices that CI compiles before stacking more speculative code.
- **Restore verified (commit `f1a2186`, 2027-01-01):** the six post-`f8cea0c` Kotlin files were restored to the last APK-green tree and the two broken files deleted; `git diff f8cea0c -- '*.kt'` is empty. All three `f1a2186` workflows are green (Native APK run `53081694600`, Visual QA run `53081694655`, Repository run `53081694593`). The `AuditRootFixRegressionTest` dispatcher flake seen once at `f8cea0c` (N-BUG-54) did not recur.

---
## 11. Nightly Compatibility Matrix timeout pattern (pre-existing, observed 2026-12-30/31)
- **Observed:** The nightly-only API 34 (font 1.6) / API 35 (font 0.85) matrix jobs fail with a single 240s `TestTimedOutException` (e.g. `insightsAllSixTabsAndDeepAnalyticsSubTabsCycleCleanly`, `pluginsAndBuilderRapidTabSwitchingLoopNeverCrashes`, `pluginHubAllFourTabsAndStudioCanvasV3ControlsRender`, `pluginsAndBuilderStayOfflineWithoutLegacyAiOrMcpPanels`) which then cascades: every subsequent test in that class fails with `IllegalStateException: Already interrogating!` because the Compose test framework never recovers after a `test timed out` interruption.
- **Pre-existing evidence:** Identical signature on the Dec 30 nightly (run `52745503719`, commit `bc38c8a4`, before any CAIRN-MMR-002 session commits) and the Dec 31 nightly (run `52965054509`, commit `1db0b08`). The required push-run lanes are green on `1db0b08` (`52964496247`, `52964496339`, `52964496369` all success) — the nightly-only matrix jobs are not part of the push gate.
- **Root-cause hypothesis:** Slow first-time startup on cold nightly emulators (nightly jobs re-download/allocate fresh runners; the tests that time out are whole-app flows needing full app boot + `waitUntil` polling loops of up to 240s). The single timeout breaks the framework's interrogation lock for the remainder of the class (a known Compose test-main-thread interruption behavior), turning 1 slow test into 10+ failures. No code regression is implicated: same failures occur on `bc38c8a4`, which predates this session.
- **Permanent-fix plan (not blocking the push gate):** (a) raise per-test timeout for whole-app flows on nightly runners or add a warm-up/retry step; (b) isolate the timeout-prone test classes so a single timeout cannot cascade (e.g. separate fast-adb invocations per class); (c) re-run nightly on `main` and monitor. Do not skip or weaken these tests.
- **Status:** OPEN (monitoring; push-gate lanes green on every commit this session).

---
## 12. PDM-T2 8-step Builder Wizard Slice (`2026-12-31`)
- **Added:** 8-step guided creation wizard in `DevelopmentModulesSection` (Template, Identity, Purpose/Structure, Activities, Tracking, Privacy & AI, Review, Create) backed by `DevelopmentModuleFactory.BuilderConfig` / `createPackage(config)` and controller `createModule(config)`; pure JVM `DevelopmentModuleFactoryConfigTest` covers activity toggles and `aiAccess` capability requirement.
- **Remaining gaps:** no Robolectric/Compose test for the wizard UI flow itself; no structure/activity editing UI; no instrumentation create-flow test; CI green on `1db0b08`.
=======
## 13. PDM-T4 Cross-Space Edge Store Slice (`2026-12-31`)
- **Added (pure JVM):** `CrossSpaceEdgeStore` (bounded atomic JSON file store under `cairn_cross_space_edges/`, by-id source/target kind+id, duplicate/self-link/unknown-kind/limit rejection, optional validator hook, endpoint query, remove) + `CrossSpaceEdgeStoreTest`.
- **Wiring:** lazy `SanctuaryViewModel.crossSpaceEdgeStore` accessor; VM helpers `listCrossSpaceEdgesFor`/`addCrossSpaceEdge`/`removeCrossSpaceEdge`; module-detail dialog "Cross-space links" list/remove section wired through `YouHubScreen` → `YouSectionViews` → `DevelopmentModulesCard` → detail dialog. CI green on `d32ab96` (store) and `6856e01` (edge UI wiring + import fix).
- **Backup/restore inclusion (CI green on `9048ae3`):** `collectExtensionFilesForBackup` and `restoreExtensionBundleToStaging` allowed roots include `cairn_cross_space_edges/`; restore review counts `edges=`; `BackupExtensionBundleTest.crossSpaceEdgeStoreFileIsIncludedInBackupBundleAndRoundTrips` covers the bundle round-trip. Add-link creation UI is also included via the new `addCrossSpaceEdge` helper, capped at 12 per kind with optional ≤160-char notes, across Plan/Learn/Vault surfaces (local, CI pending for full add-link flow).
- **Remaining gaps:** no add-link UI flow on non-module surfaces (Plan/Vault/Learn beyond module detail); no instrumentation test; cleanup `064e6ee` (lifting the links section out of the subdomains-only wrapper) was CI-verified green; backup/restore inclusion slice itself was CI-verified green on `9048ae3`.
- **Update (2027-01-01, Plan surface + reusable panel; CI pending on push):** `CrossSpaceEdgeStoreTest` gained 5 persistence/note-cap/ordering/removal/corrupt-recovery cases (pushed `4c335f5`, all three workflows green). New source-aware domain projection `CrossSpaceLinkCandidates.forSource/connectedEndpointKeys/otherEndpoint/endpointTitles/fromDevelopmentModules` (+6 JVM tests) excludes self and already-connected endpoints in **both** directions (the store duplicate check is directional, so this blocks accidental reverse duplicates). New reusable `ui/screens/studio/CrossSpaceLinksPanel.kt` (incident-edge list with resolved titles, optional note, filtered picker, self-loading module catalog via `rememberCrossSpaceModuleCatalog`) is wired into the **Plan task card** through a `linksSection` slot + `Link2` toggle (`EditablePlanTaskCard` ← `planTasksAndRoutinesSection(appState)` ← `PlanHubScreen`). Covered by `CrossSpaceLinksPanelRobolectricTest` (add→resolved label→remove; existing-edge render). **Still open:** same entry point on Vault and Learn item surfaces; a device-emulator instrumentation test for the add-link flow (current coverage is JVM/Robolectric only); CI compile/unit result for this slice (local regex/static/inventory gates green at 1413 `@Test`, but those are not a Kotlin compiler).
- **Verification + surface expansion (2027-01-01):** The Plan slice is **VERIFIED green on `a91955e`** after two CI-only issues: (1) N-BUG-55/EL-095 — a bad `assertDoesNotExist` import broke `compileDebugUnitTestKotlin` on `0e41561` (member function needs no import); fixed in `a91955e`; (2) N-BUG-56 — one pre-existing `EnglishPracticeStudioUiAndNavigationRobolectricTest:185` tab-timing flake failed the APK lane attempt 1 while the identical suite passed in the VQA lane; APK rerun attempt 2 passed. `a91955e`: Repository Checks ✅, Visual QA unit+lint+emulator+VQA+quality-gate ✅, Native APK ✅ (rerun). The reusable panel was then added to **Vault** `CuratedResourceDetailDialog` (`curated_resource` + raw record id; avoids the grid's composite `vault_*` ids) and **Learn** `LearnDomainDetailCard` (`learn_domain` + domain id, in the existing expanded region), plus a curated-resource self-exclusion JVM test (1414 `@Test`). These two surfaces are **VERIFIED green on `e4394e7`** (Repository Checks `53119523576`, Visual QA `53119523569`, Native APK `53119523582`, fast instrumentation-compile job success). A device-instrumentation add-link test was then added in `CrossSpaceLinksInstrumentationTest` (`androidTest`, 85 `@Test` inventory): real Compose panel against the real file-backed `CrossSpaceEdgeStore` under `cacheDir`, asserting add → JSON persisted on disk with expected endpoints → resolved endpoint row → Remove → store deletion. Its androidTest compile and API-31 emulator execution are **CI pending** on the next push; prior coverage remained JVM/Robolectric only.

---
## 14. EXT-T10 Post-Restore Review card (`2026-12-31`)

- **Added:** `SanctuaryViewModel.extensionRestoreReview` set after a successful staged extension bundle restore; dismissed via `dismissExtensionRestoreReview()`; Plugin Hub Installed tab renders a dismissible "Restore review" card with staged v1/v2/v3/edges file counts and the "disabled until review/enable" note, never auto-activating.
- **CI:** green on `5d009c0` (Repository Checks, Native Android APK, Visual QA Lab incl. 1397 JVM unit tests + emulator instrumentation).
- **Remaining gaps:** no dedicated unit test for `summarizeRestoredExtensionBundle` counts; restore path covered only indirectly via `BackupExtensionBundleTest` and existing restore tests.

## 15. Known Flaky Robolectric Test (`N-BUG-53`, opened 2026-12-31)
- **Observed:** `MoneyPillarUiRobolectricTest.primaryAndSecondaryNavigationOpensAllSectionsAndTogglesPrivacyMask` failed once on CI commit `079cce3` (Visual QA run `52933387547`, job `163881456197`) at `MoneyPillarUiRobolectricTest.kt:197` — `onNodeWithText("Ventures & Models").assertIsDisplayed()` — with `AssertionError: Assert failed: The component is not displayed!`. Same test passed on `5669bc7` (run `52925800108`) and `148f2d5` (run `52933949564`); the only changes between were EXT-T12 test file edits and an `isAuthorized` call-style rewrite, so the failure is nondeterministic/unrelated.
- **Root-cause hypothesis:** `awaitMoneyState` already awaits the ViewModel predicate and then calls `composeTestRule.waitForIdle()`, so the failure is a transient Robolectric/Compose state-to-recomposition/layout race under CI load: the predicate becomes true and `waitForIdle()` returns while the secondary-label Column (`Ventures & Models`, rendered from `MoneyWorkspaceNavigation.secondaryLabelForSection`) has not yet been measured/placed (node found in semantics tree, reported `not displayed`), or the test window/scroll position transiently clips it. No `AnimatedContent`/`Pager` is used in the Money pillar overlay.
- **Permanent-fix plan:** reproduce locally with Robolectric under load; synchronize on the Compose node state (e.g., poll `onAllNodesWithText("Ventures & Models").fetchSemanticsNodes().any { it.layoutInfo.isPlaced && ... }` via `composeTestRule.waitUntil`) rather than a fixed sleep, or investigate whether the overlay header/clipping depends on window size; do not weaken or skip the assertion.
- **Status:** OPEN (monitoring); assertion unchanged.

