# 03 — Task Board

**Allowed Status Enum (exact):** `NOT_STARTED` | `READY` | `CLAIMED` | `IN_PROGRESS` | `BLOCKED` | `IMPLEMENTED_UNVERIFIED` | `VERIFIED` | `REJECTED` | `DEFERRED`

**Rules:**
- Never start an implementation task (`TASK-0004`–`TASK-0011`) until its dependencies are resolved (`TASK-0002` CI baseline green and `TASK-0003` domain conflict decision recorded where required).
- Only one agent may hold a `CLAIMED` / `IN_PROGRESS` lock on a given task file set at a time (record claims in `06_AGENT_LEDGER.md`).
- Documentation tasks verified solely by static checks remain `IMPLEMENTED_UNVERIFIED` if any runtime/CI/device proof is still absent.

| Task ID | Phase | Title | Status | Dependencies | Owner / Claim | Spec File | Gate / Notes |
|---|---|---|---|---|---|---|---|
| `TASK-0001` | Phase 0 | Read-Only Repository Audit & Multi-Agent Control Setup | `IMPLEMENTED_UNVERIFIED` | None | `AGL-0001` (current session) | `docs/agent-control/tasks/TASK-0001_phase0-audit-checkpoint.md` | Canonical PDF, control docs, 8 audit outputs, and 11 task specs written; 6 static checks `RC=0`. `.git/` & JDK/Gradle/SDK absent locally so git/CI/runtime checks remain `BLOCKED`. |
| `TASK-0002` | Phase 0→1 Gate | CI Compile & Toolchain Unblock (Prompt 9/10 Baseline) | `BLOCKED` | `TASK-0001` | `AGL-0002` (partial local Tier 1 completed) | `docs/agent-control/tasks/TASK-0002_ci-compile-baseline-unblock.md` | **Local Tier 1 QA Lab COMPLETE (`20/20 PASS`, `node --test 17/17 PASS`, `OQ-0007` & `OQ-0012` resolved, `FND-0006` false positive caught).** Remaining gate blocked solely on missing `.git/` + JDK 17 + Android SDK 36 (run GitHub Actions CI to execute `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and API 35 emulator). |
| `TASK-0003` | Decision Gate | Growth Lab Domain Roster Reconciliation (16 `wl_*` canonical) | `IMPLEMENTED_UNVERIFIED` | `TASK-0001` | `USER_APPROVED` (`DEC-0018`) | `docs/agent-control/tasks/TASK-0003_domain-roster-reconciliation.md` | **Decision approved 2026-12-28:** **16 `wl_*` domains** are canonical; preserve all 12 legacy `dom_*` IDs / `*DomainConfidence` fields without deletion. Apply mapping in Phase 6 (`TASK-0009`). |
| `TASK-0004` | Phase 1 | Shared Shell, Design Tokens, Theme & Floating Expandable Dock | `IMPLEMENTED_UNVERIFIED` | `TASK-0002` (user pushed; CI unverified locally), `DEC-0019` | `AGL-0003` | `docs/agent-control/tasks/TASK-0004_phase1-shell-tokens-dock.md` | **Phase 1 implemented 2026-12-28:** Cozy Pastel Sanctuary light/dark tokens (`34/34` WCAG AA pairs pass), `NordicDarkBg`/`SolarisDarkBg` lifted to cozy charcoal, `cozy_playful` font preset (bundled offline fonts), floating rounded capsule dock + upward-expanding 5-space dock (`SanctuaryExpandableSpaceDock`) + Back priority + monotonic rapid-tap guard, Settings preset card, and reusable `SanctuaryStatePrimitives.kt`. `run-qa.sh --tier 1` **`20/20 PASS`**. Android compile/unit/lint/emulator remain `BLOCKED` locally (`JDK/SDK/adb` absent). |
| `TASK-0005` | Phase 2 | Home Adaptive & Protected Sections | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0004` | `docs/agent-control/tasks/TASK-0005_phase2-home-adaptive-protected.md` | **Phase 2 implemented 2026-12-28:** Added `HomeLayoutEngine.kt` (all 24 live `TodayScreen.kt` keys, protected vs adaptive zones, privacy-safe explanations, persisted in `AppState.userSettings` with zero Room v5 change), `SanctuaryViewModelHomeLayout.kt`, `HomeLayoutCustomizeDialog.kt` (non-drag pin/hide/reorder/size/pause/restore), `TodayScreen.kt` wiring + `HomeLayoutEngineTest.kt` (`7` `@Test`s). Static/syntax/inventory checks PASS; Android CI/emulator pending push. |
| `TASK-0006` | Phase 3 | Plan Unified Workspace (Calendar, Timeline, Tasks, Projects, Roadmap, Execution, Alarms, Insights) | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0004` | `docs/agent-control/tasks/TASK-0006_phase3-plan-workspace.md` | **Phase 3 implemented 2026-12-28:** Added `PlanExecutionSummaryEngine.kt` (planned-vs-actual separation, parent/sub-block zero double-counting, canonical `outcome=completed, actual minutes=45, notes=` format, 7-day horizontal Timeline columns, cycle detection, safe missing-link fallback), logged warning at `AlarmReceiver.kt:257-262` without ANR/Direct Boot regression (`DeviceProtectedAlarmStore.kt:453-459` preserved), wired 6-view Plan quick-jump strip + horizontal Timeline strip + Planned vs Actual card + `PlanExecutionSummaryEngineTest.kt` (`4` `@Test`s). Android CI/emulator pending push. |
| `TASK-0007` | Phase 4 | Learn Hybrid Studio & `ProgressOsEngine` Reconciliation | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0004` | `docs/agent-control/tasks/TASK-0007_phase4-learn-studio-progress-engine.md` | **Phase 4 implemented 2026-12-28:** Fixed `ProgressOsEngine.kt` (`learnedAt` preserved on review, `streakDays` separated from `longestStreak`, passive mastery capped at `2` so lesson completion != mastery, idempotent append helpers, non-punitive Principle #5 copy) + added `FourLensProgressSummary`. Wired 4-lens progress card + 7-area studio quick-jump strip (`Discover`, `Paths`, `Lessons`, `Labs`, `Challenges`→`scenarios`, `Projects`) into `LearnHubScreen.kt` + `ProgressOsEngineTest.kt` (`4` `@Test`s). Android CI/emulator pending push. |
| `TASK-0008` | Phase 5 | Vault Knowledge Studio, Connections & `MindMapEngine` | `BLOCKED` | `TASK-0004` | Unclaimed | `docs/agent-control/tasks/TASK-0008_phase5-vault-knowledge-map.md` | Blocked on Phase 1 shell. Focused neighborhood graph default, list alternative, edge provenance states, non-cascading edge deletion. |
| `TASK-0009` | Phase 6 | You Sanctuary & Studio (Understand, Care, Connect, Develop, Evidence, WorkoutTimer, Things) | `BLOCKED` | `TASK-0003`, `TASK-0004` | Unclaimed | `docs/agent-control/tasks/TASK-0009_phase6-you-sanctuary-studio.md` | Blocked on `TASK-0003` (domain roster decision) and Phase 1 shell; also requires `Things` placement (`OQ-0007`) and streak/coins framing decision (`OQ-0008`). |
| `TASK-0010` | Phase 7 | Cross-Space Integration, 7 Journeys, Global Search & Deep Links | `BLOCKED` | `TASK-0005`, `TASK-0006`, `TASK-0007`, `TASK-0008`, `TASK-0009` | Unclaimed | `docs/agent-control/tasks/TASK-0010_phase7-cross-space-integration.md` | Connects all 5 spaces over canonical records, global search, Universal Create routing, deep-link validation, AI privacy boundary. |
| `TASK-0011` | Phase 8 | Visual, Accessibility, Performance & Reliability Hardening | `BLOCKED` | `TASK-0010` | Unclaimed | `docs/agent-control/tasks/TASK-0011_phase8-qa-hardening.md` | Full light/dark/density/font-scale/TalkBack/reduced-motion/process-death/reboot/DST/offline/adversarial regression pass on real device or emulator. |

## Dependency Graph

```
TASK-0001 (Phase 0 Audit, IMPLEMENTED_UNVERIFIED)
   ├──> TASK-0002 (CI Compile & Toolchain Unblock, READY)
   │        └──> TASK-0004 (Phase 1 Shell/Tokens/Dock)
   │                 ├──> TASK-0005 (Phase 2 Home) ───────────────┐
   │                 ├──> TASK-0006 (Phase 3 Plan) ───────────────┤
   │                 ├──> TASK-0007 (Phase 4 Learn) ──────────────┤
   │                 ├──> TASK-0008 (Phase 5 Vault) ──────────────┼──> TASK-0010 (Phase 7 Integration) ──> TASK-0011 (Phase 8 QA Hardening)
   │                 └──> TASK-0009 (Phase 6 You) <──┐            │
   └──> TASK-0003 (Domain 12/14/16 Decision, BLOCKED) ┘            ┘
```

## Notes on Unplanned / Deferred Items

- Root Vite/React preview (`src/`, 16 files, `package.json`, `vite.config.ts`): flagged as `FND-0008` and `OQ-0004`. Do NOT delete or modify during Phase 0; requires explicit owner decision on keeping vs removing to match `AGENTS.md`.
- `docs/quality/TEST_GAPS.md` drift (`FND-0007`): tracked for cleanup after `TASK-0002` establishes real CI counts.
