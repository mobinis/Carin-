# G — Prioritized Optimization Task Candidates

| Task ID | Opportunity | Scope | Dependency | Status |
|---|---|---|---|---|
| `TASK-B-001` | `OPT-018` | Fix `playSafeCueTone()` 0ms `release()` in `GrowthHubBodyAndMindMap.kt:123-129` | None | **STAGE_3_READY** |
| `TASK-B-002` | `OPT-006` | Supervise `SelfCareHeroWidgetProvider.kt:38` scope with `SupervisorJob()` | None | **STAGE_3_READY** |
| `TASK-G-001` | `OPT-002`, `OPT-012` | Add `benchmark` (`profileable=true`) build type + debug-only LeakCanary | `F-A-001` CI green | `BLOCKED_BY_CI` |
| `TASK-G-002` | `OPT-001` | Add `profileinstaller` + `:macrobenchmark` Baseline Profile generator | `TASK-G-001` | `BLOCKED_BY_CI` |
| `TASK-G-003` | `OPT-007` | Enable optional Compose compiler metrics/reports flag | `F-A-001` CI green | `BLOCKED_BY_CI` |
| `TASK-G-004` | `OPT-004` | Replace widget full `getCurrentAppStateSync()` with lightweight Room projection | `TASK-G-001` baseline | `BLOCKED_BY_BASELINE` |
| `TASK-G-005` | `OPT-011`, `OPT-014` | Profile 46 `Canvas(` sites & 2,000-edge Knowledge Map on `WL-STRESS` | `TASK-G-001` | `BLOCKED_BY_BASELINE` |
| `TASK-G-006` | `OPT-013` | Run `EXPLAIN QUERY PLAN` on all 13 Room v5 tables (read-only first) | `TASK-G-001` | `BLOCKED_BY_BASELINE` |
| `TASK-G-007` | `OPT-015` | Convert 4 `drawable-nodpi` JPEGs (3.74 MB) to lossless/high-Q WebP | Visual parity baseline | `BLOCKED_BY_CI` |
