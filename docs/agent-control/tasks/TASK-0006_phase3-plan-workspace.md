# TASK-0006 — Phase 3: Plan Workspace (Calendar, Timeline, Tasks, Projects, Roadmap, Insights & Execution)

- **Task ID**: `TASK-0006`
- **Phase**: Phase 3 — Plan
- **Board Status**: `BLOCKED`
- **Dependencies**: `TASK-0004`, `OQ-0007`
- **Blocking Open Questions**: `OQ-0007` (unverified canonical persistence/ownership contract across `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`, `companion_stores`, and `ecosystem_feed`, plus Room v5 zero-FK integrity rules)
- **Related Requirements**: `CAIRN-REQ-0009`, `CAIRN-REQ-0010`, `CAIRN-REQ-0011`, `CAIRN-REQ-0012`
- **Related Findings**: `FND-0003`, `FND-0005`, `FND-0010`, `FND-0013`
- **Related Decisions**: `DEC-0014`, `DEC-0015`
- **Source Scope Boundary**: Plan routes (`PLAN` L770, `TIME_BLOCK` L876, `INSIGHTS` L916, `REMINDERS` L934) and shared execution/reminder reliability. **Do NOT alter Direct Boot alarm storage/scheduling, Room schema v5, or exported manifest components** without explicit approval and full security-audit review (`AGENTS.md §5`).

## What

Unify Cairn's planning and execution capabilities into the six approved first-class views sharing one underlying model: **Calendar** (month/week/day/agenda), **Timeline** (horizontal multi-day planner), **Tasks** (inbox/today/upcoming/scheduled/unscheduled/overdue/completed + subtasks), **Projects** (overview/board/timeline/calendar/task-list), **Roadmap** (phases/milestones/dependencies), and **Insights** (planned vs actual with explicit calculation rules)—while safeguarding time-block execution tracking, per-sub-block reminders, and optional hard alarms.

## Where

- Routes in `MainActivity.kt`: `PLAN` (L770), `TIME_BLOCK` (L876), `INSIGHTS` (L916), `REMINDERS` (L934)
- Room v5 tables (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`, 0 declared foreign keys):
  - `time_blocks`
  - `alarm_reminders`
  - `alarm_instances`
  - `alarm_events`
  - `future_plans`
  - `companion_stores` (verify exact Plan/Task/Project payloads under `OQ-0007`)
- Historical defects to verify before editing: `AlarmReceiver` NPE clue, widget-provider spoofed-action crash clue, direct-boot recovery returning Corrupt instead of backup recovery (`FND-0005`, `KNOWN_ISSUE_RECONCILIATION.json`), quick-add close timeout at `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:744` (`FND-0003`)

## Why

The PDF specification (pp. 4–5, 8–9, 11, 13, 19, 235–246/307–318) identifies time blocking, planned-vs-actual execution separation, per-sub-block reminders, and optional hard alarms as critical features that must never silently regress. Room v5 currently declares zero foreign keys (`FND-0010`), so cross-entity integrity between tasks, projects, time blocks, and reminders must be verified and enforced safely in application logic (`OQ-0007`).

## Current behavior

- `PLAN`, `TIME_BLOCK`, `INSIGHTS`, and `REMINDERS` exist as distinct routes in `MainActivity.kt`.
- Room v5 persists `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`, and `future_plans` with no declared SQL foreign keys.
- Direct Boot alarm storage/scheduling and hard-alarm protections are governed by `AGENTS.md §5` protected invariants.
- Historical QA clues reference `AlarmReceiver` NPE, widget-provider spoofed action crash, direct-boot recovery returning Corrupt, and quick-add sheet close timeout—all currently `NOT RE-TESTED` / `UNRESOLVED` pending `TASK-0002`.

## Target behavior

- **Six integrated views over one canonical model**: switching between Calendar, Timeline, Tasks, Projects, Roadmap, and Insights preserves selected date and canonical record IDs without duplicating tasks/events/blocks.
- **Calendar**: Month, week, day, and agenda views; all-day and recurring events; series vs single-occurrence edits explicit; selected-date handoff to Timeline.
- **Timeline**: Horizontal multi-day planner showing readable day columns with horizontal swiping on phones (never squeezing 7 days into unreadable columns); vertical time scrolling; current-time indicator; create/move/resize/duplicate with conflict resolution choices and manual date/time alternative.
- **Tasks**: Distinct from Events and Time Blocks; preserve distinction between **due date** and **scheduled time**; subtasks, priorities, recurrence, estimates, archive/restore, bulk actions, explicit "convert to scheduled block".
- **Projects & Roadmap**: Board/timeline/calendar/task-list views sharing canonical tasks; phases, milestones, dependencies (cycle-checked), linked goals/Vault resources.
- **Execution lifecycle**: `scheduled -> started -> running -> paused/interrupted -> completed -> reviewed`. Keep **planned duration strictly separate from actual timestamps and active minutes** (historical contract: `outcome=completed`, `actual minutes=45`, `notes=` empty valid). Monotonic clock for elapsed intervals paired with wall-clock timestamps for history/recovery; paused time never accrues; manual corrections visibly marked.
- **Per-sub-block reminders & optional hard alarms**: Each sub-block keeps its own reminder without parent/child duplicate alerts; optional hard alarms stay strictly distinct from ordinary notifications and honor exact-alarm permissions.
- **Insights**: Explicit date range, source records, and calculation definitions; zero double-counting between parent blocks and sub-blocks.

## Visual spec

- Structured, crisp, readable planning instrument on Phase 1 warm ivory / charcoal dark foundations.
- Pastel colors carry semantic event/category meaning, never pure decoration.
- **No full-screen landscape artwork behind Calendar or Timeline grids** (PDF pp. 38–39, 222/294).
- Clear visual separation between planned block range, actual active duration, and outcome state.

## Interaction spec

- Timeline: horizontal swipe moves across day columns; vertical scroll moves across hours; drag/resize has explicit preview, confirmation on risky conflict, undo last edit, and non-drag manual time-picker alternative.
- Deleting a project warns and keeps linked canonical tasks intact (no accidental cascade delete).
- Completing/editing recurring events asks explicitly whether to update single occurrence or series.
- Quick-add sheet opens/dismisses cleanly within timeout without hanging.

## State spec

- All six views handle empty, partial, overlap, cross-day, timezone/DST gap/overlap, permission-denied (`POST_NOTIFICATIONS` / exact alarms), offline edit/sync conflict, and process-death recovery states.
- Active timer state recovers accurately after process death and device reboot without counting paused intervals.
- Corrupted/missing linked project or goal IDs render gracefully as "linked item unavailable" rather than crashing.

## Responsive spec

- Phone compact widths: 2–3 readable day columns on Timeline with horizontal swipe; horizontal scroll on Project board columns.
- Tablet/landscape/large screens: widen visible multi-day column count and enable side-by-side detail inspector without clipping controls.
- Large text (`fontScaleFactor` up to `2.0f`) must preserve readable time labels and block titles without overlapping timestamps.

## Data spec

- **Zero unapproved Room schema changes**: confirm ownership and payload contracts under `OQ-0007` first. Any future migration requires full empty/populated/older/interrupted migration tests and regenerated schema JSON from build tooling.
- Preserve canonical IDs across `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`, and `future_plans`.
- Never infer actual active duration from planned duration; store them distinctly.
- Keep Direct Boot alarm storage untouched unless an explicitly approved fix with security audit addresses a verified defect.

## Compatibility

- Preserve existing `PLAN`, `TIME_BLOCK`, `INSIGHTS`, `REMINDERS` route names and deep-link arguments.
- Respect hard-alarm immutability (`AGENTS.md §4` & `§5`), `POST_NOTIFICATIONS`, and exact-alarm OS restrictions (`targetSdk = 36`).
- Maintain backward compatibility with existing backup/export records.

## Accessibility

- Drag-to-move/resize on Timeline and Kanban board dragging on Projects MUST have accessible button/form/picker alternatives.
- Time labels, conflict indicators, and hard-alarm badges have clear TalkBack semantics and non-color-only cues.
- Minimum 48dp touch targets for sub-block toggles, reminder switches, and timer start/pause/complete controls.

## Edge cases

- **Start -> pause -> kill process -> reboot -> recover**: paused time must NOT be counted in active minutes.
- **Move block across midnight, DST spring-forward/fall-back, or timezone change**: dates and durations stay accurate without silent corruption.
- **Parent + sub-block reminders active simultaneously**: no duplicate alerts and no double-counted duration in Insights.
- **Delete/archive a project while linked tasks and Vault resources exist**: tasks and resources survive.
- **Complete parent task with incomplete subtasks**: explicit prompt/rule without silently discarding subtask state.
- **Revoke notification or exact-alarm permission**: degrade gracefully with clear permission status; never silently upgrade ordinary notifications into hard alarms.
- **Duplicate submission / rapid double tap** on block creation or completion: no duplicate records created.

## Acceptance criteria

- `OQ-0007` canonical ownership map for Plan entities is resolved and approved.
- All six views share one underlying record model with zero duplicate tasks/events/blocks.
- Planned duration and actual active minutes stay strictly separated across creation, execution, correction, and Insights (verifying `outcome=completed`, `actual minutes=45`, `notes=` case).
- Per-sub-block reminders fire independently with zero duplicate parent/child alerts; optional hard alarms remain opt-in and distinct.
- Process-death, reboot, midnight, timezone/DST, and project-deletion edge cases pass real tests.
- All verified historical Plan/alarm defects in `KNOWN_ISSUE_RECONCILIATION.json` are closed only with passing regression tests.

## Verification plan

- Unit tests covering monotonic elapsed-time math (pauses excluded), planned-vs-actual separation, DST/timezone/midnight shifts, due-vs-scheduled task semantics, recurrence edits, roadmap cycle detection, and Insights zero double-counting.
- Instrumentation tests on API 35 emulator covering Timeline multi-day swipe, quick-add open/close timeout regression, reminder permission states, process-death timer recovery, and reboot restoration.
- Security review (`AGENTS.md §3.4`) if any `AlarmReceiver`, widget-provider, or Direct Boot code is touched.
- Run `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and CI `cairn-qa-emulator.yml`.
