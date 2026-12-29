# E — Test & Verification Coverage Gaps

1. **CRITICAL (`F-E-001`):** `0` `androidTest` references to all 6 Phase 1–8 engines (`HomeLayoutEngine`, `PlanExecutionSummaryEngine`, `ProgressOsEngine`, `KnowledgeGraphIntegrityEngine`, `YouSanctuaryStudioEngine`, `CrossSpaceIntegrationEngine`).
2. **HIGH (`F-E-002`):** Label drift between `AppShellChrome.kt` (`"Home"`) and `4` test files (`Phase2NavigationAndHomeTest.kt:33` + 3 `androidTest` files expecting `"Today"`). Re-verify immediately in first GitHub Actions CI run!
3. **HIGH (`F-D-005`):** API 34/35 font-scale/a11y matrix executes only on nightly/manual dispatch, not on PRs.
4. **MEDIUM (`F-E-003`):** `LearningOsEngine.kt` & `LearningHierarchyEngine.kt` = `0` callers, `0` tests.
5. **MEDIUM:** Zero automated screenshot regression / visual golden checks runnable in this local environment.
6. **MEDIUM:** Zero WL-STRESS (500 tasks / 1,000 blocks / 2,000 graph edges) persistence/performance tests.
