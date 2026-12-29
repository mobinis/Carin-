# C — Ordered UI Implementation Tasks

| Task ID | Scope | Prerequisite | Priority | Status |
|---|---|---|---|---|
| `TASK-B-001` | Fix `playSafeCueTone()` 0ms `release()` bug (`GrowthHubBodyAndMindMap.kt`) | None | P2 | **STAGE_3_READY** |
| `TASK-C-001` | Resolve `Type.kt` fake `Medium`/`SemiBold` bold-TTF mapping (`F-B-003`) | Owner font choice | P2 | `NEEDS_OWNER_DECISION` |
| `TASK-C-002` | Adopt `SanctuaryStatePanel` across all 5 workspaces (`F-A-005`) | CI green | P2 | `BLOCKED_BY_CI` |
| `TASK-C-003` | Align `SanctuaryRoute.TODAY.label` `"Today"` → `"Home"` + update 4 tests (`F-B-009`) | Coordinated test edit | P3 | `BLOCKED_BY_CI` |
| `TASK-C-004` | Add lifecycle pause/resume guard to `SanctuaryDepthWidgets.kt:149` infinite transition | CI green | P2 | `BLOCKED_BY_CI` |
| `TASK-C-005` | Build central `CairnFeedbackEngine` (audio + haptics + debounce + focus) | `TASK-B-001` | P2 | `BLOCKED_BY_CI` |
| `TASK-C-006` | Add 3-tier `FULL/REDUCED/STATIC` atmospheric shader/brush system | `TASK-G-001` budget | P3 | `BLOCKED_BY_PERF_GATE` |
| `TASK-C-007` | Wire remaining Home adaptive sections or document permanently protected (`F-A-006`) | PDF pp. 232-234 review | P2 | `BLOCKED_BY_CI` |
