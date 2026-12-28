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
| `TASK-0004` | Phase 1 | Shared Shell, Design Tokens, Theme & Floating Expandable Dock | `IMPLEMENTED_UNVERIFIED` | `TASK-0002` (user pushed; CI unverified locally), `DEC-0019` | `AGL-0006` | `docs/agent-control/tasks/TASK-0004_phase1-shell-tokens-dock.md` | **Strict PDF pass 2026-12-28:** Removed superseded full-width 5-tab static bar & dead `BottomNavTabItem`. `SanctuaryBottomBar` is now a compact floating capsule labeled `Home`/`Plan`/`Learn`/`Vault`/`You` (`PDF p. 119`); `space_dock_*` testTags added to upward-expanding 5-space grid. Migrated all 4 tests (`AccessibilityAndScaleComplianceTest`, `ComposeNavigationAndDeepLinkRobolectricTest`, `CairnEndToEndJourneysInstrumentationTest`, `CairnAggressiveEmulatorChaosInstrumentationTest`). `OQ-0009` resolved in code/tests. |
| `TASK-0005` | Phase 2 | Home Adaptive & Protected Sections | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0006` | `docs/agent-control/tasks/TASK-0005_phase2-home-adaptive-protected.md` | **Strict PDF pass 2026-12-28:** Added real `Layout density` (`Comfortable` / `Compact` / `Spacious`) selector inside `HomeLayoutCustomizeDialog.kt` wired to `AppState.themePersonalization` via `viewModel.updateThemePersonalization(...)` (`PDF p. 128`). Fixed `activePreset` lookup in `TodayScreen.kt` (not `JsonObject` `userSettings`). |
| `TASK-0006` | Phase 3 | Plan Unified Workspace (Calendar, Timeline, Tasks, Projects, Roadmap, Execution, Alarms, Insights) | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0006` | `docs/agent-control/tasks/TASK-0006_phase3-plan-workspace.md` | **Strict PDF pass 2026-12-28:** Promoted exact 6 first-class PDF p. 129 views (`Calendar`, `Timeline`, `Tasks`, `Projects`, `Roadmap`, `Insights`) to primary row (keeping `Overview`/`Goals`/`Reviews` under `More views:`), updated Plan subtitle & chaos test matcher, and wired selected-date handoff (`col.dateIso` -> `MainActivity.pendingTimeBlockDate` -> `TimeBlockingScreen(initialDate)`). |
| `TASK-0007` | Phase 4 | Learn Hybrid Studio & `ProgressOsEngine` Reconciliation | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0006` | `docs/agent-control/tasks/TASK-0007_phase4-learn-studio-progress-engine.md` | **Strict PDF pass 2026-12-28:** Promoted exact 7 PDF p. 141 areas (`Discover`, `My Paths`, `Lessons`, `Labs`, `Challenges`, `Projects`, `My Progress`) to primary row, keeping `Overview`/`Domains`/`Practice`/`Library` below as `Workspace views:`. Candidate evidence honesty & live `getProgressSummary` preserved. |
| `TASK-0008` | Phase 5 | Vault Knowledge Studio, Connections & `MindMapEngine` | `IMPLEMENTED_UNVERIFIED` | `TASK-0004` | `AGL-0007` | `docs/agent-control/tasks/TASK-0008_phase5-vault-knowledge-map.md` | **Phase 5 implemented 2026-12-28:** Added `KnowledgeGraphIntegrityEngine.kt` (provenance `USER_CONFIRMED`/`AI_SUGGESTED`/`SYSTEM_DERIVED`, persisted rejection/approval in `userSettings`, focused neighborhood depth-1 default + fallback on deleted node, broken-link `"Linked item unavailable"`, single-level Collections & Recent summaries), `SanctuaryViewModelVault.kt`, Capture 5s double-tap guard (`CaptureInboxEngine.kt`), exact 7 PDF p. 150 primary areas in `VaultHubScreen.kt` (preserving `Journal`/`Playbooks`/`Records`/`Resources` & test contract strings), new `vaultCollectionsSection`/`vaultConnectionsSection`/`vaultRecentSection` + focused `vaultStructureSection` in `VaultSectionViews.kt`, explicit provenance text in `MindMapSection.kt`, and `KnowledgeGraphIntegrityEngineTest.kt` (`8` `@Test`s). `run-qa.sh --tier 1` `20/20 PASS`; awaiting GitHub Actions CI. |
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
