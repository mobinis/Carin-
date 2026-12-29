# 01_PROJECT_STATE — Verified Live Snapshot

**Last audited:** 2026-12-29 (`AGL-0012` pull + compile fixes + preview deletion, base `4a80e3a`)  
**Audit scope:** Phase 0–8 code `IMPLEMENTED_UNVERIFIED` under `native/` & `docs/`; Room schema v5, Keystore/Direct Boot/manifest invariants untouched; 5 CI compile root causes fixed locally (`FND-0020`), obsolete root web preview removed (`FND-0022`, `DEC-0026`); awaiting post-push GitHub Actions CI result. Re-verify `git rev-parse HEAD` + CI API every session (`FND-0021`).

---

## 1. Repository & Version Control State

| Attribute | Verified Value | Evidence |
|---|---|---|
| GitHub repo (clone of record) | `https://github.com/mobinis/Carin-.git` (historical alias `mobinis/Self-care-and-life-changing-v3` in `AGENTS.md`, PDF p. 25/63/279) | `git remote -v` (2026-12-28) |
| Local `.git/` directory | **PRESENT** | `git status` clean at session start |
| Active branch / HEAD commit SHA | `main` / base `4a80e3aa6ee3bcaf3c73a50a072e1cd7fc7c7955` (pulled `b469357` → `81f9bf8` → `4a80e3a`); `AGL-0012` commit pushed after this base | `git branch --show-current`, `git rev-parse HEAD`, `git log -2` |
| App identity (Android) | `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"` | `native/app/build.gradle.kts`, `AGENTS.md` |
| Android project root | `native/` (not legacy `SelfCareHeroNative`) | `native/settings.gradle.kts` (24L), `native/build.gradle.kts` (8L) |
| Build toolchain versions (from files) | AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, Compose BOM `2024.12.01`, Material 3 `1.3.1`, Navigation Compose `2.8.4`, Room `2.6.1`, Robolectric `4.14.1` | `AGENTS.md`, `native/gradle/libs.versions.toml` (67L), `native/app/build.gradle.kts` (416L) |
| Release build config | `isMinifyEnabled = true`, `isShrinkResources = true` (R8 enabled) | `AGENTS.md`, `native/app/build.gradle.kts` |
| Canonical spec PDF | `docs/spec/Cairn_Master_Manager_Specification.pdf` (`9,818,343` bytes, `412` pp., SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`) | SHA-256 verified |

---

## 2. Live Directory & File Inventory (Measured)

| Category | Verified Count | Source |
|---|---|---|
| Main Kotlin files (`native/app/src/main`) | `248` | `python3 native/scripts/check_static_quality.py` (includes 11 pure Phase 1–8 engines/VM extensions/state primitives) |
| — `ui/screens/` | `62` | Verified live count (incl. `studio/`, reconciled in CAIRN-MMR-002) |
| — `ui/components/` | `21` | Verified live count (reconciled in CAIRN-MMR-002) |
| — Other `main` Kotlin files (`ui`, `domain`, `plugins`, `alarms`, `data`, root, `importexport`, `widget`) | `165` | `157` baseline + `8` domain/ViewModel files added in Phases 2–7 |
| Unit test Kotlin files (`native/app/src/test`) | `130` (`1,250` `@Test` annotations) | `python3 scripts/quality/validate-test-inventory.py` |
| Instrumentation test Kotlin files (`native/app/src/androidTest`) | `16` (`84` `@Test` annotations / `84` discovered methods) | `python3 scripts/quality/validate-test-inventory.py` |
| Total Kotlin files checked for syntax | `394` (`248 + 130 + 16`) | `python3 native/scripts/check_kotlin_syntax.py native/app/src` |
| Root `src/` (Vite/React preview) | **REMOVED** (`2026-12-29`, `AGL-0012`, explicit owner instruction) | `git rm -r src public/images index.html metadata.json package.json tsconfig.json vite.config.ts`; verified `ls` |
| Root web config files | **REMOVED** (`package.json`, `tsconfig.json`, `vite.config.ts`, `index.html`, `metadata.json`) | Same deletion commit (`AGL-0012`) |
| CI workflows | `3` (`.github/workflows/native.yml` 497L, `.github/workflows/cairn-qa-emulator.yml` 801L, `.github/workflows/repo-checks.yml` 101L) | Read in prior audit turn |
| Room DB schema | Version `5`, hash `09205b0892ad3aba1e7b7ea51d981e92`, `13` tables, `0` declared FKs | `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json` |
| NavHost `composable(...)` routes | `15` (`TODAY`, `PLAN`, `LEARN`, `VAULT`, `YOU`, `REFLECT`, `URGE`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`, `REMINDERS`, `SETTINGS`, `PLUGINS`, `PLUGIN_DETAIL`, `PLUGIN_EDITOR`) | `native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt` (1,806L) |

**Doc drift warning:** `docs/quality/TEST_GAPS.md` reports conflicting test counts (`129/1,261`, `131/1,274`, `132/1,278`, `1,204` unit; `93` vs `81` androidTest). Root Vite/React `src/` and web configs are now **removed** (`AGL-0012`), matching `AGENTS.md` native-only policy. Always trust live tool output over historical prose.

---

## 3. Local Environment & Toolchain Availability

| Tool / Capability | Available? | Notes |
|---|---|---|
| `python3` | **YES** | Used for static quality, syntax, test inventory, skill verification, JSON validation |
| `node` | **YES** | Used for `node --test` on `scripts/quality/*.test.js` |
| `bash` | **YES** | Used for `bash -n` syntax checks |
| `git` repository (`.git/`) | **YES** | Clone present; pulled to `4a80e3a` (2026-12-29) |
| `java` / `javac` (JDK 17) | **NO** | Blocks all Gradle compilation/lint/unit tests |
| `gradle` / Android build runtime | **NO** | Blocks `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` |
| `adb` / `sdkmanager` / Android SDK 36 | **NO** | Blocks APK verification and device install |
| Emulator / `/dev/kvm` | **NO** | Blocks instrumentation & visual screenshot verification |
| `pdfinfo` / `pdftotext` | **NO** | PDF verified via file size, SHA-256, and embedded page images (pp. 1–412) |

**Consequence:** Zero Android runtime, compilation, unit test, lint, instrumentation, or visual device checks were executed locally.

---

## 4. Product & Architecture Implementation Reality (Summary)

- **Shell & Navigation:** Static 5-tab `SanctuaryBottomBar` (`Today · Plan · Learn · Vault · You`) + separate `SanctuaryQuickAddFab` in `AppShellChrome.kt` (1,252L). PDF requires a **floating expandable five-space dock** and `Home` naming.
- **Theme & Visuals:** `ThemePresets.kt` (866L) supports `spacious`/`compact`/`comfortable` density, 5 presets, `fontScaleFactor` `0.85f..2.0f`, `reducedMotion`. Default palette is earthy editorial (`InkEmber`); `NordicDarkBg = #0B0F17` is near pure black (conflicts with PDF charcoal dark foundation rule). `Theme.kt` contains unused `SageSanctuary*ColorScheme`. `Type.kt` (236L) uses a single bold fallback.
- **Domains (Three-Way Conflict):**
  - Canonical PDF: expects **"14 existing Growth Lab domains"** (placeholders on p. 272/344).
  - `WholeLifeDomainCatalog.kt` (1,096L): **16 `wl_*` domains**.
  - `domain/Models.kt`: **12 `dom_*` IDs + 12 `*DomainConfidence` fields** (read by `TodayScreen.kt` chips, never written anywhere).
- **Prompt 9 AI Gateway:** Legacy AI (`CairnAgentHarnessEngine`, `CloudAiHubEngine`, `ManualAiHandoffEngine`, `WholeAppControlRegistry`, `AiHubV3Screen`, `AiCommandCenterScreen`, 20+ retired files) replaced by bounded `AiGatewayEngine` + `AiGatewayTransport` + `SensitiveDataSanitizer.kt` + `SafeJsonSupport.kt`. Status is **uncompiled locally** (`PARTIALLY VERIFIED`).
- **Prompt 10 Engines:** `ProgressOsEngine.kt` (235L), `LearningOsEngine.kt` (221L), `LearningHierarchyEngine.kt` (181L) exist with **zero references anywhere in `native/app/src/`** (neither `main` nor `test`; `N-P10ORPHAN-01`). `ProgressOsEngine.kt` has no-op stubs (`recordActivity`, `recordCompletion`), `streakDays = longestStreak`, `learnedAt` overwritten on every review, and streak phrasing.
- **Widget & Notifications:** `SelfCareHeroWidgetProvider.kt` (107L) has action allowlist and `pinLockEnabled` redaction, but surfaces `Streak` and `coins` when unlocked (tension with PDF principle #5). `AlarmReceiver.kt:257-259` catches `Throwable` and calls `runCatching { pendingResult?.finish() }` without diagnostic logging. `DeviceProtectedAlarmStore.kt:453-459` **intentionally** reads the primary file before `AtomicFile.openRead()` to prevent AndroidX `core:1.15.0` from deleting corrupt primary evidence or overwriting a valid primary with a stale `.bak` (reclassified as NOT a defect).
- **Mind Map & Legacy `Things` Surfaces:** `MindMapEngine.kt` (1,214L) has 12 top-level declarations. `WorkoutTimerConfig` is at `domain/Models.kt:819`. Legacy `Things` surfaces in `GrowthHub` are confirmed as `GrowthHub.THINGS_LEARNED` (`"Things I Learned · Active Recall"`, shared canonically between Learn & Vault via `AppState.learnedItems`) and `"Things I Want To Do"` (`GrowthScreen.kt:4656`, wishlist with optional convert-to-goal).
- **Tier 1 QA Lab Status:** `bash scripts/quality/run-qa.sh --tier 1` (`TST-0101`) **PASSED `20/20`** (`exit=0`), including strict AI-agent guardrails (`blocking=0/review_required=0/warnings=0`) and `17/17` Node tests (`TST-0005`). Android/CI/emulator lanes remain `BLOCKED` locally (`JDK=False · SDK=False · ADB=False · KVM=False`).
- **CI at `4a80e3a` (VERIFIED 2026-12-29 via API):** Repository Checks run `52432120820` **PASS**; Native Android APK run `52432120786` **FAIL**; Visual QA run `52432120881` **FAIL** — same 5 compile root causes (`FND-0020`: `style.sunken`, `GlobalSearchOverlay` filter params, non-exhaustive `when`, `CascadeResult` mismatch, `completedAttempts`). `AGL-0012` fixed all 5 in 7 Kotlin files and removed the obsolete root web preview (`FND-0022`); local static checks + Tier 1 QA `20/20 PASS`; post-push CI result pending. Phases 1–8 stay `IMPLEMENTED_UNVERIFIED`; no phase may be marked `VERIFIED` until `TASK-0002` CI is green.

---

## 5. Phase Status

| Phase | Name | Status |
|---|---|---|
| Phase 0 | Read-only repository & preservation audit + control setup | **AUDIT COMPLETE** (docs in `docs/agent-control/`; local Tier 1 QA Lab `20/20 PASS`) |
| Phase 1 | Shared shell, Cozy Pastel tokens, `cozy_playful` typography & floating expandable dock | **`IMPLEMENTED_UNVERIFIED`** (`DEC-0018`, `DEC-0019` approved; compact-when-closed floating dock labeled `Home` / `Plan` / `Learn` / `Vault` / `You` per PDF p. 119; superseded static 5-tab bar removed; all 4 dock tests migrated cleanly to `floating_dock_toggle` + `space_dock_*`; `run-qa.sh --tier 1` `20/20 PASS`; awaiting GitHub Actions CI) |
| Phase 2 | Home (hybrid protected + adaptive) | **`IMPLEMENTED_UNVERIFIED`** (honest `HomeLayoutEngine` + `HomeLayoutCustomizeDialog` with `Comfortable` / `Compact` / `Spacious` density wired to `AppState.themePersonalization` per PDF p. 128 + reversible Restore preview; `HomeLayoutEngineTest.kt` `7` `@Test`s; awaiting GitHub Actions CI) |
| Phase 3 | Plan (Calendar, Timeline, Tasks, Projects, Roadmap, Insights, Execution, Alarms) | **`IMPLEMENTED_UNVERIFIED`** (exact 6 first-class PDF p. 129 views in primary row: `Calendar`, `Timeline`, `Tasks`, `Projects`, `Roadmap`, `Insights` + `More views:` preserving `Overview`/`Goals`/`Reviews`; selected-date handoff `col.dateIso` -> `TimeBlockingScreen(initialDate)`; `PlanExecutionSummaryEngineTest.kt` `5` `@Test`s; awaiting GitHub Actions CI) |
| Phase 4 | Learn (adaptive studio + `ProgressOsEngine` reconciliation) | **`IMPLEMENTED_UNVERIFIED`** (exact 7 PDF p. 141 studio areas in primary row: `Discover`, `My Paths`, `Lessons`, `Labs`, `Challenges`, `Projects`, `My Progress` + `Workspace views:` below; honest candidate evidence copy + live `getProgressSummary`; `ProgressOsEngineTest.kt` `4` `@Test`s; awaiting GitHub Actions CI) |
| Phase 5 | Vault (knowledge studio + focused Knowledge Map) | **`IMPLEMENTED_UNVERIFIED`** (`KnowledgeGraphIntegrityEngine`, idempotent Capture double-tap guard, exact 7 PDF p. 150 primary Vault areas `Explore`/`Capture`/`Notes`/`Collections`/`Connections`/`Knowledge Map`/`Recent` + `More:` row preserving `Journal`/`Playbooks`/`Records`/`Resources`, provenance badges & persisted rejection state, focused-by-default Knowledge Map with full-network toggle & list/search alternative, `KnowledgeGraphIntegrityEngineTest.kt` `8` `@Test`s; `run-qa.sh --tier 1` `20/20 PASS`; awaiting GitHub Actions CI) |
| Phase 6 | You (Understand, Care, Connect, Develop, Growth Evidence, 12/14/16 domain resolution) | **`IMPLEMENTED_UNVERIFIED`** (`YouSanctuaryStudioEngine`, `SanctuaryViewModelYou`, `YouPdfSanctuaryViews`, updated `YouWorkspaceEngine`, `YouHubScreen`, `YouSectionViews`, `GrowthHubBodyAndMindMap`, `SelfCareHeroWidgetProvider`, and `YouSanctuaryStudioEngineTest` (`6` `@Test`s); `run-qa.sh --tier 1` `20/20 PASS`; awaiting GitHub Actions CI) |
| Phase 7 | Cross-space integration & 7 canonical journeys | **`IMPLEMENTED_UNVERIFIED`** (`CrossSpaceIntegrationEngine`, `EntityRelationEngine.deleteRoadmapGoalAndCascade`, `TodayNavigationEngine.resolveSafeDeepLink`, `AdaptiveReminderEngine` dedup hook, expanded `GlobalSearchEngine.searchWithFilters` + workspace/status/date facets + Care indexing, idempotent `UniversalQuickAdd` + `"project"` routing, `VaultSectionViews` + `VaultHubScreen` `"Connected Across Cairn"` + `VaultReturnContext` restoration, `MainActivity` safe deep-link + search navigation, Direct-Boot notification privacy redaction in `NativeAlarmScheduler`/`AlarmReceiver`/`AlarmRingingService`, and `CrossSpaceIntegrationEngineTest`; `run-qa.sh --tier 1` `20/20 PASS`; awaiting GitHub Actions CI) |
| Phase 8 | Visual, accessibility, performance & reliability hardening | **`IMPLEMENTED_UNVERIFIED`** (Fixed `N-BUG-48` 48dp workout/Horizon touch targets & day-chevron contrast, `N-BUG-49` Home journal-lock privacy leakage in `TodayScreen` + `TodayNavigationEngine`, `N-BUG-50` 1,500ms double-tap challenge dedup in `PersonalDevelopmentEcosystemEngine` + `SanctuaryViewModelPersonalDev`, and `N-BUG-51`/`FND-0009` dead `SageSanctuary*ColorScheme` removal in `Theme.kt`; reconciled `VM-Prompt9-01` (`FND-0004`); expanded `Phase8IntegrationAndPolishTest` & `AccessibilityAndScaleComplianceTest`; `run-qa.sh --tier 1` `20/20 PASS` across `393` Kotlin files / `1,250` unit + `81` androidTest `@Test`; awaiting GitHub Actions CI for Gradle/lint/release/emulator verification) |
