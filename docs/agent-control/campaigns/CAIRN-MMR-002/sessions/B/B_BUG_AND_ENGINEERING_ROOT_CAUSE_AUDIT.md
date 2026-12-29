# Session B — Whole-App Bug, Correctness, Architecture & Root-Cause Audit

**Campaign:** `CAIRN-MMR-002` | **Session:** B (Read-only audit snapshot prior to Stage 3 bounded fixes) | **Date:** 2026-12-28
**Canonical Spec:** `public/assets/aistudio/Cairn_Master_Manager_Specification_9.79MB_d5bb0d33.pdf` (`d5bb0d33...`, 412 pp.)
**Git State:** `.git/` absent locally (`UNKNOWN`); runtime build/emulator blocked (`F-A-001`).

## Executive Summary
Static/source inspection across all `248` main Kotlin files, `130` unit test files, `15` instrumentation test files, and Room v5 schema (`13` tables, `0` FKs) found **zero** `GlobalScope`, **zero** `runBlocking`, **zero** `Thread.sleep`, **zero** empty `catch {}` blocks, and **zero** `WebView` usage. However, Session B verified **9 concrete engineering defects/risks** led by a real audio cut-off defect (`playSafeCueTone()`), an unsupervised widget coroutine scope, fake font weights in `Type.kt`, orphaned Prompt 10 engines, and UUID-only stubs in `ProgressOsEngine`.

## Verified Findings (Pre-Fix Snapshot)
1. **`F-B-001` (P2, CONFIRMED):** `ui/screens/GrowthHubBodyAndMindMap.kt:123–129` — `playSafeCueTone()` calls `tone.release()` synchronously immediately after `tone.startTone(ToneGenerator.TONE_PROP_BEEP, 140)`, tearing down the native AudioTrack before the 140 ms beep can play. Sibling `TimeBlockingAlmanacViews.kt:114–128` (`playGentleCue`) properly delays `tone.release()` by `durationMs + 100L`. **Disposition: `FIX_NARROWLY` (fixed in Stage 3).**
2. **`F-B-002` (P2, CONFIRMED):** `widget/SelfCareHeroWidgetProvider.kt:38` — Only non-`SupervisorJob()` raw `CoroutineScope(Dispatchers.IO).launch` outside Compose `rememberCoroutineScope()`. All 5 alarm components (`AlarmRingingService.kt:574`, `BootReceiver.kt:122`, `NativeAlarmScheduler.kt:1237`, `AlarmReceiver.kt:528`, `HardAlarmActivity.kt:383`) correctly use `SupervisorJob() + Dispatchers.IO`. **Disposition: `FIX_NARROWLY` (fixed in Stage 3).**
3. **`F-B-003` (P2, CONFIRMED):** `ui/theme/Type.kt:25–44` — `CairnSerifFamily`, `CairnDisplaySerifFamily`, and `CairnHumanistSansFamily` map `FontWeight.Medium`, `FontWeight.SemiBold`, AND `FontWeight.Bold` to the exact same `*_bold` TTF resource (missing Medium/SemiBold font files or optical fallback). Makes Option A `cozy_playful` typography render heavy bold on titles/labels. **Disposition: `NEEDS_ASSET_OR_WEIGHT_DECISION` (hand off to Session C / G).**
4. **`F-B-004` (P1, CONFIRMED):** `domain/LearningOsEngine.kt` (221L) and `domain/LearningHierarchyEngine.kt` (181L) have **0 callers in `main`**, **0 unit tests**, and **0 androidTests**. **Disposition: `REMOVE_DEAD_CODE_AFTER_PROOF` or integrate per owner (`OQ-A-005`).**
5. **`F-B-005` (P2, CONFIRMED):** `domain/ProgressOsEngine.kt:128,145` — `recordActivity()` and `recordCompletion()` are UUID-only stubs; `appendActivityIdempotent()` / `appendCompletionIdempotent()` have 0 callers outside `ProgressOsEngine.kt` and its unit test. **Disposition: `REFACTOR`.**
6. **`F-B-006` (P2, CONFIRMED):** `ui/components/SanctuaryStatePrimitives.kt` — `SanctuaryStatePanel` defines 9 exceptional states with `LiveRegionMode.Polite` and zero raw colors, yet has **0 callers in `ui/screens/`**. **Disposition: `REFACTOR` (wire across 5 spaces).**
7. **`F-B-007` (P2, CONFIRMED):** `domain/HomeLayoutEngine.kt` — Only `8` of `24` Home sections set `hideWiredInUi = true` (`16` are `false`). **Disposition: `REFACTOR`.**
8. **`F-B-008` (P2, VERIFIED LIMITATION):** `native/app/schemas/.../5.json` — Room schema v5 has `13` tables and **`0` declared SQLite foreign keys** (`state_vault` and `companion_stores` have `0` indices). Referential integrity depends 100% on app-layer engines (`EntityRelationEngine`, `CrossSpaceIntegrationEngine`, `KnowledgeGraphIntegrityEngine`). **Disposition: `KEEP` (protected invariant `AGENTS.md` §5; verify via Room instrumentation).**
9. **`F-B-009` (P3, CONFIRMED):** `ui/SanctuaryViewModel.kt:192` — `SanctuaryRoute.TODAY.label` is `"Today"` while `AppShellChrome.kt:1094` dock displays `"Home"`. **Disposition: `FIX_NARROWLY` (verify test assertions before renaming).**

## Suspected Performance Leads Handed to Session G
- `SelfCareHeroWidgetProvider.kt:41` calls full `repo.getCurrentAppStateSync()` on every widget refresh (plus `SanctuaryRepository.kt` calls it at 11 write paths).
- `native/app/src/main/res/font/` totals **`5,249,940` B** (14 TTF/OTF files) and `res/drawable-nodpi/` totals **`3,738,597` B** (4 JPEGs ~853 KB–1.07 MB each).
- `SanctuaryDepthWidgets.kt:146–160` uses `rememberInfiniteTransition` inside a conditional `if (style.reducedMotion)` without lifecycle pause check on app stop.
- Zero `BaselineProfile`, `profileinstaller`, `Macrobenchmark`, or `LeakCanary` wiring (`StrictMode` IS enabled in `BuildConfig.DEBUG` at `SelfCareHeroApp.kt:39–57`).
