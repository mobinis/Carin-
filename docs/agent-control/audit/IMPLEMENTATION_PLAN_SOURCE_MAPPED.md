# Source-Mapped Implementation Plan (Phases 0–8)

> **Authorization Boundary**: Phase 0 is strictly **read-only** on application code. No Phase 1–8 code change may begin until its explicit dependencies and open questions are resolved and approved.  
> **Source Fidelity**: Every file path listed below was confirmed in the live repository during Phase 0. No invented paths or unverified refactors are included.  
> **Protected Invariants (`AGENTS.md §5`)**: Do **not** alter Room schema v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`), backup encryption, PIN/biometric lock, Android Keystore ciphers, Direct Boot alarm storage, `AndroidManifest.xml` exported components/permissions, `io.github.mobinis.cairn`, or release signing unless explicitly requested with full security audit + migration tests.

---

## Phase Overview & Task Mapping

| Phase | Task ID | Current Status | Dependencies / Blockers |
| --- | --- | --- | --- |
| 0 — Read-only audit & governance | `TASK-0001` | `IMPLEMENTED_UNVERIFIED` | None |
| 0.5 — CI/compile baseline unblock | `TASK-0002` | `READY` (next task) | `TASK-0001` |
| 0.6 — Growth Lab domain roster reconciliation | `TASK-0003` | `BLOCKED` | `TASK-0001`, `OQ-0001` |
| 1 — Shared shell, tokens & expandable dock | `TASK-0004` | `BLOCKED` | `TASK-0002`, `OQ-0003` |
| 2 — Home (protected + adaptive) | `TASK-0005` | `BLOCKED` | `TASK-0004` (see also `OQ-0009`) |
| 3 — Plan (6 unified views + execution/alarms) | `TASK-0006` | `BLOCKED` | `TASK-0004`, `OQ-0007` (see `09_OPEN_QUESTIONS.md`) |
| 4 — Learn (studio + progress engine) | `TASK-0007` | `BLOCKED` | `TASK-0004`, `OQ-0005`, `OQ-0008` |
| 5 — Vault (knowledge studio + focused map) | `TASK-0008` | `BLOCKED` | `TASK-0004`, `OQ-0007` (see `09_OPEN_QUESTIONS.md`) |
| 6 — You (sanctuary + growth studio) | `TASK-0009` | `BLOCKED` | `TASK-0003`, `TASK-0004`, `OQ-0006`, `OQ-0007`, `OQ-0008` |
| 7 — Cross-space integration & 7 journeys | `TASK-0010` | `BLOCKED` | `TASK-0005`–`TASK-0009` |
| 8 — Visual, a11y, perf & reliability hardening | `TASK-0011` | `BLOCKED` | `TASK-0010` |

---

## Phase 0 — Read-Only Audit & Baseline Unblock (`TASK-0001`, `TASK-0002`, `TASK-0003`)

- **Objective & User Problem**: Establish verified truth about the live repository, CI health, and Growth Lab domain counts before any production code changes.
- **Confirmed Paths**: `docs/spec/Cairn_Master_Manager_Specification.pdf`, `docs/agent-control/**`, `docs/quality/BUG_REGISTER.md`, `docs/quality/TEST_GAPS.md`, `native/app/src/main/**`, `native/app/schemas/.../5.json`, `WholeLifeDomainCatalog.kt`, `domain/Models.kt` (L1693–1704, L2061, L2337–2348, L2497).
- **What Must Be Preserved**: All working source files, Room schema v5, existing tests, and byte-for-byte PDF checksum.
- **Migration / Rollback**: Zero schema/code changes in `TASK-0001`; `TASK-0002` runs non-destructive baseline CI checks and fixes only verified compile/test regressions on a dedicated branch; `TASK-0003` produces an approved domain mapping document before UI/data changes.
- **Tests (Normal / Edge / Adversarial)**: Normal: `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, API 35 instrumentation. Edge: `ComposeHubsAndFormsRobolectricTest.kt:131,205`, `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:744`. Adversarial: Direct Boot recovery, widget spoofed broadcast, `ai_hub` absence check, SSRF/plugin guards.
- **Scope Boundary**: No redesign, no feature removal, no test weakening, no schema bumps.

---

## Phase 1 — Shared Shell, Design Tokens & Floating Expandable Dock (`TASK-0004`)

- **Objective & User Problem**: Implement the warm ivory/soft-stone light foundation, charcoal dark foundation, Option A typography direction, approved pastel accent tokens (lavender, mint, peach, sky blue, soft yellow), floating expandable 5-space dock, Universal Create entry, Global Search entry, shared overlay/empty/error/offline patterns, and strict Android Back priority order without changing underlying feature behavior.
- **Confirmed Paths**: `MainActivity.kt` (1,806L; 15 `composable(...)` routes, `BackHandler` L616, `sanitizeNavExtra` L184/222, `plugin://` regex L153, `requiresAppLaunchPin` L370/386/404), `AppShellChrome.kt` (`FloatingToastBanner` L1154–1250), `ThemePresets.kt` (`NordicDarkBg = #0B0F17`, `fontScaleFactor` `0.85f..2.0f`, `reducedMotion`), plus verified `ui/components/` (`19` files).
- **What Must Be Preserved**: All 15 existing routes (`TODAY`, `PLAN`, `LEARN`, `VAULT`, `YOU`, `REFLECT`, `URGE`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`, `REMINDERS`, `SETTINGS`, `PLUGINS`, `PLUGIN_DETAIL`, `PLUGIN_EDITOR`), PIN launch gate, `plugin://` validation, user theme/font/reduced-motion preferences, and existing create workflows.
- **Canonical Models**: Existing preferences/settings store (do **not** create a second "quick task" database for Universal Create).
- **Migration / Rollback**: Zero Room schema change; add new token values behind existing theme preset contracts without resetting persisted preferences. Revert shell branch cleanly if navigation/a11y regressions appear.
- **Tests**: Normal: expand/collapse dock, navigate across 5 spaces, outside tap dismiss, Universal Create routes to canonical editor. Edge: `fontScaleFactor` `0.85f..2.0f`, `reducedMotion`, Comfortable/Compact/Spacious densities, landscape/insets. Adversarial: Back priority (`modal > expanded dock > focused panel > child screen > workspace history > exit`), malformed `plugin://` / `EXTRA_OPEN_ROUTE` extras, PIN gate bypass attempt.
- **Scope Boundary**: No numeric hex/font values invented before `OQ-0003`; no data model migrations; no domain-screen redesign.

---

## Phase 2 — Home: Protected + Adaptive Daily Overview (`TASK-0005`)

- **Objective & User Problem**: Transform `TODAY` into Cairn's calm, welcoming Home orientation surface with explicit separation between **protected** content (critical reminders, commitments, pinned sections) and **adaptive** content (explainable, user-pausable, reversible).
- **Confirmed Paths**: `MainActivity.kt` (`TODAY` route L752), Home/Today screen & widget files within `native/app/src/main/**/ui/screens/` (exact screen file mapping tracked in `CURRENT_FEATURE_INVENTORY.md`), `AppShellChrome.kt`.
- **What Must Be Preserved**: Every existing Home widget/section, underlying data ownership, quick capture actions, and `TODAY` route compatibility (`OQ-0009`).
- **Canonical Models**: Home orchestrates canonical records owned by Plan, Learn, Vault, and You — **never** clones tasks/events/notes.
- **Migration / Rollback**: Keep `TODAY` route alias; store pin/hide/order/pause-adaptation flags additively without deleting hidden item records.
- **Tests**: Normal: render priority, schedule preview, continue, care/goals preview; pin/hide/reorder/restore layout. Edge: empty/first-use, offline partial data, high-density & large font. Adversarial: hide a section referencing a task and verify the task remains searchable and intact; pause adaptation and confirm critical reminders stay visible; private reflections never leak on Home unless authorized.
- **Scope Boundary**: Do not duplicate records; do not remove existing Home widgets; do not delete data when hiding sections.

---

## Phase 3 — Plan: 6 Unified Views, Timeline Execution & Reminders (`TASK-0006`)

- **Objective & User Problem**: Align Calendar, horizontal multi-day Timeline, Tasks, Projects, Roadmap, and Insights on one canonical planning/execution model with separate planned vs actual minutes, per-sub-block reminders, and optional hard alarms.
- **Confirmed Paths**: `MainActivity.kt` (`PLAN` L770, `TIME_BLOCK` L876, `INSIGHTS` L916, `REMINDERS` L934), Room tables `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`, `future_plans` (`5.json`), Direct Boot alarm storage (protected invariant).
- **What Must Be Preserved**: Task due date vs scheduled time distinction, subtasks, recurrence, chronological ordering, `outcome=completed` / `actual minutes=45` / `notes=` record semantics, per-sub-block reminder isolation, optional hard alarm opt-in/permissions, and Direct Boot recovery.
- **Canonical Models**: Reuse `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events` without creating competing timers.
- **Migration / Rollback**: No speculative Room v5 edits; any future column/table addition requires read-only schema audit, forward migration, rollback plan, and regenerated schema JSON via Gradle/KSP.
- **Tests**: Normal: Calendar month/week/day/agenda, 3-day swipeable Timeline, task-to-block link, Insights date range & formulas. Edge: empty/overlap/cross-midnight blocks, DST & timezone shifts, denied notification/exact-alarm permission. Adversarial: start → pause → process death → reboot → recover (paused time not counted); parent + sub-block reminders never double-alert or double-count; delete project leaving linked tasks intact.
- **Scope Boundary**: Do not modify Direct Boot cipher/storage or silently convert ordinary notifications into hard alarms. Resolve `Things` placement (`OQ-0007`) if it overlaps Plan.

---

## Phase 4 — Learn: Hybrid Learning Studio & Progress Engine (`TASK-0007`)

- **Objective & User Problem**: Unify Discover, My Paths, Lessons, Labs, Challenges, Learning Projects, and My Progress while keeping exposure, understanding, practice, and demonstrated competence strictly distinct.
- **Confirmed Paths**: `MainActivity.kt` (`LEARN` L789), `learned_items` / `skill_nodes` / `xp_events` (`5.json`), orphaned Prompt 10 engines (`LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, `ProgressOsEngine.kt` — `FND-0005` / `OQ-0005`), `ComposeHubsAndFormsRobolectricTest.kt:205`.
- **What Must Be Preserved**: Existing Learning Roadmap, user-created paths, external URLs, lesson resume state, attempts, history, and bookmarks.
- **Canonical Models**: Reuse `learned_items` and `skill_nodes`; reconcile orphaned engines before writing new progress logic.
- **Migration / Rollback**: Feature-flag or isolate newly wired engine paths so existing progress records cannot be overwritten or reset.
- **Tests**: Normal: discover/filter courses, enroll/edit user path, resume lesson, submit lab/challenge attempt. Edge: offline lesson, unavailable external URL, incomplete prerequisites. Adversarial: complete a lesson without passing assessment (must **not** claim mastery); double-tap challenge submit (no duplicate attempt); AI recommendation cannot silently alter saved paths.
- **Scope Boundary**: Blocked on `OQ-0005` (wire/defer/remove orphaned engines) and `OQ-0008` (XP/streak/coin framing vs Principle #5).

---

## Phase 5 — Vault: Hybrid Knowledge Studio & Focused Map (`TASK-0008`)

- **Objective & User Problem**: Combine practical Capture, Notes, Collections, Search, and Connections with a focused-by-default Knowledge Map (plus full-network overview and accessible list alternative) and explicit provenance (`user-confirmed`, `AI-suggested`, `system-derived`).
- **Confirmed Paths**: `MainActivity.kt` (`VAULT` L807), `MindMapEngine.kt` (1,214L, 12 top-level declarations), `journal_entries`, `friction_logs`, `companion_stores`, `ecosystem_feed` (`5.json`), `AiGatewayEngine` / `AiGatewayTransport` / `SensitiveDataSanitizer.kt`.
- **What Must Be Preserved**: Note IDs, attachments, tags, collections, search/filters, URLs, existing graph data, and relationship non-cascading semantics.
- **Canonical Models**: Vault owns notes/collections/relationships; external learning resources remain referenced without duplication.
- **Migration / Rollback**: Since Room v5 declares 0 foreign keys (`FND-0010`), enforce relationship-integrity checks (validate endpoints, deduplicate edges, never cascade-delete endpoints on edge removal) in repository/domain code with tests.
- **Tests**: Normal: quick capture to inbox, edit note, add to collection, create manual edge, open focused map and switch to list alternative. Edge: empty/large graph, broken link, missing attachment, offline draft recovery. Adversarial: reject AI-suggested edge and reopen (must remain rejected); archive Vault resource referenced by project & lesson (links survive); remove edge leaving both endpoints intact; private reflection never surfaces in unauthorized search/AI context.
- **Scope Boundary**: No continuous full-graph physics animation when idle; no silent AI edge confirmation. Reconcile `Things` legacy ownership (`OQ-0007`).

---

## Phase 6 — You: Sanctuary, Care Garden & Growth Studio (`TASK-0009`)

- **Objective & User Problem**: Deliver Overview, Understand (Discover/Reflect/Observe), Care (Garden + Body/Mind/Daily Routines/Environment with practical list alternative), Connect, Develop, and multi-dimensional Growth Evidence — with **no single overall personal score** and **no punitive streak shaming**.
- **Confirmed Paths**: `MainActivity.kt` (`YOU` L825, `REFLECT` L843, `URGE` L862, `GROWTH` L893), `WholeLifeDomainCatalog.kt` (16 `wl_*` domains), `domain/Models.kt` (12 `dom_*` IDs L2337–2348; 12 `*DomainConfidence` fields L1693–1704; `WorkoutTimerConfig` L819), `ui/screens/GrowthHubBodyAndMindMap.kt:998–999`, `PinSecurityAndBackupEngine.kt:563`, `ComposeHubsAndFormsRobolectricTest.kt:131`.
- **What Must Be Preserved**: Every approved Growth Lab domain from the reconciled `OQ-0001` roster, private-by-default reflections, revisable questionnaire hypotheses, existing Care/garden progress, `WorkoutTimerConfig` single timer owner (`OQ-0006`), Connect scenarios, Develop simulations, and historical growth records.
- **Canonical Models**: You owns goals/reflections/care intentions/self-understanding; Plan schedules them by reference without duplicating records.
- **Migration / Rollback**: Do not merge/rename/drop any `wl_*` or `dom_*` domain ID without explicit user-approved mapping (`TASK-0003`) and migration tests preserving existing rows.
- **Tests**: Normal: complete/pause/skip care routine, write private reflection, navigate garden & list alternative, inspect Growth Evidence filters. Edge: interrupted workout timer across process death, conflicting/stale evidence, large text & reduced motion. Adversarial: skip care routine repeatedly (no shame copy or punitive reset); change questionnaire answer (old interpretation marked stale, user correction preserved); attempt to access private reflection via global search/Home/notification/AI without consent.
- **Scope Boundary**: Blocked on `TASK-0003` (`OQ-0001`), `OQ-0006` (`WorkoutTimerConfig`), `OQ-0007` (`Things`), and `OQ-0008` (streaks/coins/XP).

---

## Phase 7 — Cross-Space Integration & Seven Journeys (`TASK-0010`)

- **Objective & User Problem**: Wire Global Search, Universal Create routing, typed cross-space relationships, shared notification presentation (source-owned config), deep links with context restoration, and all 7 canonical PDF Section 6 journeys (pp. 12–14).
- **Confirmed Paths**: `MainActivity.kt` (`plugin://` regex L153, `sanitizeNavExtra` L184/222, `EXTRA_OPEN_ROUTE` L234), Room v5 tables (`5.json`), `AiGatewayEngine`, notification/alarm receivers & workers.
- **What Must Be Preserved**: Single canonical record per entity across all 5 spaces, source-owned notification settings, privacy boundaries, and Back restoration of prior Vault map context (Journey 6.7).
- **Migration / Rollback**: Keep cross-space reference resolvers backward-compatible with deleted/archived targets (render recoverable unavailable state instead of crashing).
- **Tests**: End-to-end tests for all 7 journeys (`6.1` Goal→Plan→Action→Evidence, `6.2` Learn→Practice→Project→Competence, `6.3` Capture→Knowledge→Project, `6.4` Time block→Execution→Review, `6.5` Care→Schedule→Compassionate review, `6.6` Private reflection→Optional insight, `6.7` Vault map→Cross-space→Back restore).
- **Scope Boundary**: Do not introduce cloud sync without resolving `OQ-0011`.

---

## Phase 8 — Visual, Accessibility, Performance & Reliability Hardening (`TASK-0011`)

- **Objective & User Problem**: Validate the integrated app across the full adversarial QA matrix (PDF Section 12, pp. 21–22), theme/density matrix, accessibility checks, process death/reboot, low/mid-range performance, and release security.
- **Confirmed Paths**: Full `native/` suite (`124` unit / `15` androidTest files minimum), `.github/workflows/native.yml`, `.github/workflows/cairn-qa-emulator.yml`, `scripts/quality/run-qa.sh`.
- **What Must Be Preserved**: All passing tests (zero skipped/quarantined/weakened assertions), R8 release shrinking, Room v5/future validated schema, security invariants (`AGENTS.md §5`).
- **Tests**: Light/dark + Comfortable/Compact/Spacious + `fontScaleFactor` `0.85f..2.0f` + `reducedMotion`; API 34+ Accessibility Test Framework on real device/emulator; API 35/34/26 instrumentation matrix; low-RAM profiling on Home/Timeline/Vault graph; offline/save-failure recovery; signed release APK verification (when signing config is supplied).
- **Scope Boundary**: No unverified `PASS` or `VERIFIED` claims; document every remaining low-severity defect and unsupported environment explicitly.
