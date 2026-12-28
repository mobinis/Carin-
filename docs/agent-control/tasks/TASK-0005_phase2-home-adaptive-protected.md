# TASK-0005 — Phase 2: Home Workspace (Protected + Adaptive Sections)

- **Task ID**: `TASK-0005`
- **Phase**: Phase 2 — Home
- **Board Status**: `BLOCKED`
- **Dependencies**: `TASK-0004`
- **Blocking Open Questions**: None directly blocking after `TASK-0004`; track related `OQ-0009` (reconcile exact Home widget inventory and layout preference keys from live `TODAY` screen source before editing)
- **Related Requirements**: `CAIRN-REQ-0006`, `CAIRN-REQ-0007`, `CAIRN-REQ-0008`
- **Related Findings**: `FND-0011`, `FND-0012`
- **Related Decisions**: `DEC-0012`, `DEC-0013`
- **Source Scope Boundary**: Home (`TODAY` route at `MainActivity.kt:752`) presentation, protected/adaptive layout controls, explainable recommendations, and canonical cross-space previews. **NO duplicate task/event/note/goal/lesson storage** and **NO destructive deletion when hiding sections**.

## What

Upgrade Cairn's Home (`TODAY`) workspace into a hybrid **protected + adaptive** daily orientation surface that preserves every existing Home widget, action, and destination while giving users direct control to pin, hide, reorder, resize where supported, restore a recommended layout, and pause automatic rearrangement.

## Where

- Route entry: `MainActivity.kt:752` (`TODAY` composable route)
- Shell chrome & feedback: `AppShellChrome.kt`
- Theme/density/motion: `ThemePresets.kt`
- Note: Before implementing, inspect the exact Kotlin files backing the `TODAY` route and enumerate every live Home widget in `CURRENT_FEATURE_INVENTORY.md` (`OQ-0009`); do NOT guess filenames or drop any legacy widget.

## Why

Per the approved PDF specification (pp. 4, 8, 18–19, 232–234/304–306), Home is the user's calm daily orientation hub—never a duplicate database or an erratic dashboard that reshuffles critical reminders. Critical commitments, reminders, and pinned items must remain protected while adaptive sections stay explainable, offline-capable, and privacy-safe.

## Current behavior

- `TODAY` is registered in `MainActivity.kt` at L752 as a primary destination.
- Existing Home widgets, actions, and layout state must be inventoried line-by-line during implementation prep (`OQ-0009`) prior to refactoring.
- All underlying tasks, time blocks, reminders, notes, goals, and learning progress live in canonical Room v5 / companion stores.

## Target behavior

- **Protected zone**: Critical reminders, commitments, pinned sections, and user preferences are never removed, hidden, or displaced by automatic adaptation.
- **Adaptive zone**: Responds stably to urgency, importance, activity, time, context, progress, and preferences—avoiding erratic layout jumps on minor updates.
- **Explainable adaptation**: Each promoted adaptive section includes a concise "Why am I seeing this?" reason without leaking private reflection content.
- **User layout controls**: Pin, hide (presentation only — never deletes underlying data), reorder, resize where supported, pause/resume automatic rearrangement, and restore recommended layout (reversible with clear preview of what changes).
- **Canonical cross-space previews**: Day orientation, priority focus, schedule preview / next event or time block, quick capture (via Universal Create -> canonical owner), continue/resume interrupted work or learning, goals/growth preview, personal care preview, and discovery/recommendations—all linking to owning records without copying them.

## Visual spec

- Calm, warm, welcoming daily overview built on Phase 1 tokens (`TASK-0004`).
- Framed landscape/atmosphere accents are welcome on the day-orientation header without burying primary priorities or pushing key actions far below the fold.
- No fake mockup names, greetings, or stats (`Ista`, `Lina`, `Veen`/`Vren Garden`, `"Complete the project milestone"`). Use real user records or calm empty states.
- Clear visual distinction between protected/pinned sections and explainable adaptive suggestions.

## Interaction spec

- Tapping any preview card opens the canonical item in its owning space (`Plan`, `Learn`, `Vault`, `You`).
- Quick capture invokes the canonical create flow (Universal Create) rather than a Home-only scratchpad.
- Tapping "Why am I seeing this?" toggles/opens a compact plain-language explanation with dismiss/hide/pause options.
- Hiding a section removes it from Home only; an explicit path restores hidden sections from Customize Home.
- Pause automatic rearrangement freezes adaptive ordering while still keeping critical reminder alerts active.

## State spec

- All required states: first-use (no schedule/priority/history), empty (with calm next action), loading/skeleton, offline/partial-data/stale, save-failure/retry for layout edits, high-density content, and reduced-motion.
- Hiding a widget persists presentation state independently of the underlying canonical record; searching for a referenced task/note/goal still returns it.
- Small background updates (e.g., clock tick or minor metadata edit) must not cause disruptive layout jumps while the user is reading or tapping.

## Responsive spec

- Phone compact widths: vertical scrollable flat `LazyColumn` (per `AGENTS.md §4` Compose performance guidelines) with clear spacing above the collapsed dock.
- Tablet/landscape/large screens: organize orientation, priority, schedule, and continue modules into intentional balanced columns without stretching single-line cards edge-to-edge.
- Verify no clipping or overlapping badges at `fontScaleFactor` `0.85f..2.0f`.

## Data spec

- **Zero duplicate record stores**: Home only reads/references canonical IDs from Plan, Learn, Vault, and You.
- Layout customization state (pinned IDs, hidden IDs, order, adaptation paused flag) persists via existing preferences/DataStore/vault conventions without modifying Room schema v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`).
- Private reflections and restricted records are excluded from Home previews and "Why shown" explanations unless explicitly authorized by the user.

## Compatibility

- Every pre-existing Home widget action, navigation target, and quick shortcut discovered under `OQ-0009` must remain reachable.
- Offline-first: adaptation uses available local data only when offline and labels stale/offline previews honestly.
- Respects `reducedMotion` and existing `ThemePresets.kt` preferences.

## Accessibility

- Logical TalkBack traversal order (orientation -> protected commitments -> adaptive sections -> controls).
- Pin, hide, reorder, and pause-adaptation actions have non-drag accessible controls (buttons/actions, not swipe-only gestures) and 48dp minimum touch targets.
- Status indicators for protected vs adaptive sections do not rely on color alone.

## Edge cases

- **Pinned vs adaptive collision**: a pinned item must never be bumped by an urgent adaptive suggestion.
- **Hidden section holding an active task**: hiding the section must NOT delete or archive the task, which remains discoverable in `Plan` and global search.
- **Private reflection leak**: a private reflection linked nowhere (or restricted) must NOT appear in Home suggestions or adaptation rationale.
- **No activity / new user**: show calm onboarding orientation and useful next actions without punitive empty-streak copy.
- **Process death during reorder/customization**: preserve last committed layout cleanly without duplicate or dropped section IDs.
- **Offline mode**: degrade recommendations gracefully to local data without error dialogs blocking core protected reminders.

## Acceptance criteria

- Every pre-existing Home widget is individually mapped in `OQ-0009` and preserved with working actions.
- Protected reminders, commitments, and pinned sections remain fixed regardless of adaptive ranking changes.
- Hide/pin/reorder/pause-adaptation/restore-recommended controls persist across restart and never delete source records.
- Every adaptive section displays an accurate, privacy-safe "Why am I seeing this?" explanation.
- All Home previews open canonical records in their owning workspaces without duplicating data.
- Small updates do not cause layout jumps; offline and empty states degrade cleanly.

## Verification plan

- Unit/Robolectric tests for adaptive ranking stability, protected-section immutability, hide-does-not-delete, pause-adaptation persistence, and privacy filtering (private reflection never surfaced).
- Adversarial QA test (PDF p. 21/68): hide a Home widget referencing a task, then verify the task remains intact and searchable in Plan/global search.
- Compose UI tests covering light/charcoal-dark themes, `fontScaleFactor = 2.0f`, empty/first-use/offline states, and non-drag reorder/hide accessibility controls.
- API 35 emulator check verifying scroll smoothness, dock clearance, and Back behavior.
