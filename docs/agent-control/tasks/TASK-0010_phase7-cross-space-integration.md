# TASK-0010 — Phase 7: Cross-Space Integration & Seven Core Journeys

- **Task ID:** `TASK-0010`
- **Phase:** Phase 7 — Cross-space integration
- **Status:** `BLOCKED`
- **Dependencies:** `TASK-0005` (`BLOCKED`), `TASK-0006` (`BLOCKED`), `TASK-0007` (`BLOCKED`), `TASK-0008` (`BLOCKED`), `TASK-0009` (`BLOCKED`)
- **Source-of-truth references:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (§3.3–3.6, §6.1–6.7, §7, §10.3, §11 Phase 7, §12.2; Atlas pp. 226–227, 273–275 / 298–299, 345–347), `docs/agent-control/02_SPEC_TRACEABILITY.md`, `docs/agent-control/05_FINDINGS_REGISTER.md` (`FND-0010`, `FND-0018`), `docs/agent-control/audit/NAVIGATION_AND_DEEPLINK_MAP.md`

> Note: Phase 0 is strictly read-only. This specification is an implementation blueprint for a future approved turn; no application source files have been modified. Exact numeric color, typography, spacing, and motion tokens remain open design-token work (`OQ-0003`) and are intentionally not invented here.

## What
Connect all five Cairn workspaces (**Home**, **Plan**, **Learn**, **Vault**, **You**) using canonical record IDs, typed non-destructive cross-space relationships, **Global Search**, **Universal Create** routing, **source-owned notification presentation**, validated **deep links**, and **Back/context preservation**—end-to-end across all **7 approved journeys** in PDF §6 (pp. 12–14, 273–274 / 345–346).

## Where
- **Confirmed navigation shell & deep-link guards (`native/` `MainActivity.kt`, 1,806 lines):**
  - All 15 registered `composable(...)` routes: `TODAY` (L752), `PLAN` (L770), `LEARN` (L789), `VAULT` (L807), `YOU` (L825), `REFLECT` (L843), `URGE` (L862), `TIME_BLOCK` (L876), `GROWTH` (L893), `INSIGHTS` (L916), `REMINDERS` (L934), `SETTINGS` (L943), `PLUGINS` (L966), `PLUGIN_DETAIL` (L976), `PLUGIN_EDITOR` (L983).
  - Security & lifecycle guards: `plugin://` regex (L153), `sanitizeNavExtra` (L184, L222), `EXTRA_OPEN_ROUTE` (L234), `requiresAppLaunchPin` (L370, L386, L404), `isNavGraphReady` (L412), `BackHandler` (L616), `LaunchedEffect` (L620–621, L651–653).
  - Confirmed absent route (`FND-0018`): `ai_hub` is **NOT** a registered `NavHost` route (comment reference only at `WholeLifeDomainCatalog.kt:46`); must not be navigated to without a graph destination.
- **Confirmed Room v5 tables (`5.json`, 0 declared foreign keys):** `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events`, `companion_stores`, `ecosystem_feed`.

## Why
Individual workspaces passing in isolation does not prove Cairn operates as one coherent life OS. PDF §6 and §7 establish non-negotiable cross-space invariants: one canonical record per entity (never cloned across spaces), privacy follows the record everywhere, deleting a link or parent never silently destroys linked children, AI provenance stays distinct, notifications remain configured by their owning space, and malformed deep links fail safely without bypassing PIN/biometric gates.

## Current behavior
- `MainActivity.kt` defines 15 `composable(...)` routes with `plugin://` regex validation (L153), `sanitizeNavExtra` (L184, L222), `EXTRA_OPEN_ROUTE` (L234), `requiresAppLaunchPin` (L370, L386, L404), and `isNavGraphReady` (L412).
- `ai_hub` is not registered in the `NavHost` (`FND-0018`; historical API 35 instrumentation clue noted navigation attempts to `ai_hub` without a graph).
- Room DB v5 has 13 tables with **0 declared foreign keys** (`FND-0010`), meaning cross-space referential integrity must be enforced explicitly in app/domain logic or a formally approved migration.
- Cross-space runtime journeys are **NOT VERIFIED** locally (`FND-0001`).

## Target behavior
1. **Global Search:** Searches across authorized canonical records in all 5 spaces with filters for workspace, type, status, and date. Results identify their source workspace and open the canonical item. Enforces privacy (private reflections excluded unless authorized), hidden/archived states, and empty/no-result/offline/partial-index/failure states.
2. **Universal Create:** Context-aware suggestions adapt to the active space while permitting creation across all spaces by invoking the owning workspace's **canonical creation workflow** and validation—never a second "quick task" or "quick note" store.
3. **Typed cross-space relationships:** Canonical IDs + typed target references validated for existence before linking, preventing duplicate edges, storing provenance (`user-confirmed`, `AI-suggested`, `system-derived`), and never cascade-deleting endpoints when an edge is removed.
4. **Shared notification presentation with source-owned configuration:** Plan owns time-block reminders and optional distinct hard alarms; Learn owns learning reminders where present; You owns optional care/reflection prompts. Prevent duplicate alerts; respect permissions, quiet settings, snooze, dismissal, timezone/DST, reboot recovery, and lock-screen redaction of sensitive content.
5. **Deep links & context preservation:** Validate all destination names and arguments (`EXTRA_OPEN_ROUTE`, `plugin://`, etc.), block unknown/malformed routes safely without crashing or bypassing `requiresAppLaunchPin`, guard navigation behind `isNavGraphReady`, and resolve the `ai_hub` absent-route hazard (`FND-0018`).
6. **Seven core journeys (PDF §6.1–6.7):**
   - **6.1 Goal → Plan → Action → Evidence** (You goal → Plan roadmap/project/task/time block → Home next action → actual execution separate from planned → Vault supporting resource → You reflection/evidence; completion ≠ demonstrated competence).
   - **6.2 Learning → Practice → Project → Competence** (Learn path/lesson → Vault notes → Lab/challenge/project → Plan practice blocks → candidate evidence → user review; shared evidence without duplication).
   - **6.3 Capture → Knowledge → Project** (Global capture → canonical Vault item → optional inbox → collection/tags/manual links → Plan project/Learn path/You goal reference; deleting one link leaves item & other links intact).
   - **6.4 Time Block → Execution → Review** (Plan block with timezone/reminder → start/pause/resume/interrupt/complete → recovery-safe active minutes with no parent/sub-block double-counting → manual correction marked → Insights uses explicit rules & range).
   - **6.5 Care Routine → Schedule → Compassionate Review** (You care activity → optional Plan schedule → Home surface → complete/skip/snooze/pause without shame/punitive streak → Observe pattern with caveats).
   - **6.6 Private Reflection → Optional Insight** (Private by default → explicit user link → explicit AI consent → labeled suggestion with provenance → correct/remove interpretation without losing original reflection; privacy enforced everywhere).
   - **6.7 Vault Exploration → Cross-Space Return** (Vault node → focused map → open linked Learn/Plan/You record → Back restores prior Vault node, map focus, and filters with permissions/identity intact).

## Visual spec
- Shared shell surfaces (Global Search sheet, Universal Create sheet, notification center rows, source badges, "Open in owning space" links, unavailable-link panels) reuse `TASK-0004` tokens and component family.
- Exact numeric hex values, font family, type scale, spacing, radii, elevation, and motion timings are **NOT approved** (`OQ-0003`).
- Source-space badge/indicator must be legible in both warm ivory light and charcoal dark themes without relying on color alone.

## Interaction spec
- Back priority order (PDF §3.6): (1) topmost modal/dialog/sheet, (2) expanded dock, (3) focused panel/detail overlay, (4) child screen returning to parent preserving state (including Vault map focus/node/filters), (5) workspace history, (6) app history/exit.
- Selecting a Global Search result or notification opens the canonical item in its owning workspace—never a cloned detail view.
- Universal Create respects context defaults without blocking cross-space selection and prevents double-tap duplicate creation.

## State spec
- Global Search: idle, empty, no-result, offline, partial-index, failure + retry, privacy-filtered.
- Universal Create: contextual suggestions, all-space picker, validation error, unsaved draft, save-in-progress/success/failure + retry.
- Cross-space links: valid, target archived, target deleted/missing, permission denied, stale AI suggestion, duplicate-edge prevented.
- Deep links: valid authenticated, valid locked (gated by `requiresAppLaunchPin`), malformed/unknown route (safe fallback, no crash, no privilege bypass), cold start before `isNavGraphReady`.
- Notifications: granted, denied, revoked mid-flow, snoozed, dismissed, timezone/DST shift, reboot recovery, sensitive content redacted on lock screen.

## Responsive spec
- Global Search and Universal Create sheets adapt cleanly to narrow phone viewports with IME padding and keyboard-dismiss handling.
- Edge-to-edge insets and floating expandable dock clearance remain consistent across all cross-space transitions and deep-link entries.
- Wider screens preserve Back/return context across split views where compatible with `androidx.navigation.compose` `2.8.4`.

## Data spec
- Enforce canonical ownership table (PDF §7) across all 13 Room v5 tables (`5.json`) without creating shadow/duplicate tables.
- Validate target type and existence before creating any cross-space reference because Room v5 has **0 declared foreign keys** (`FND-0010`).
- Preserve provenance (`user-confirmed`, `AI-suggested`, `system-derived`) and ensure AI outputs never overwrite user-authored records.
- No speculative Room schema bump; any schema addition requires explicit audit, migration, rollback notes, and build-tooling schema verification.

## Compatibility
- Preserve `applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `compileSdk`/`targetSdk = 36`, Kotlin `2.0.21`, Nav Compose `2.8.4`, Room `2.6.1`.
- Preserve `plugin://` URI regex (`MainActivity.kt:153`), `sanitizeNavExtra` (`L184, L222`), `EXTRA_OPEN_ROUTE` (`L234`), `requiresAppLaunchPin` (`L370, L386, L404`), and Direct Boot alarm invariants (`AGENTS.md §5`).
- Preserve existing notification/reminder ownership, widget entry points, and backup/restore compatibility.

## Accessibility
- Global Search results announce title, record type, owning workspace, and status/privacy state to screen readers.
- Universal Create options, relationship provenance badges, and notification actions have explicit semantic labels and 48dp minimum touch targets.
- Logical Back and focus return order after closing search, Universal Create, or cross-space child screens.
- Support font scales `0.85f..2.0f`, high contrast in light/charcoal dark themes, and `reducedMotion` transitions.

## Edge cases
- Delete a Plan project while linked tasks remain → tasks stay intact with safe unlinked/missing-project state.
- Archive a Vault resource referenced by multiple projects and lessons → stays safely readable/indicated without broken crashes.
- Open a private reflection via Global Search, Home, notification, deep link, and related-item panel → privacy enforced on every path; lock-screen notification content redacted.
- Trigger deep link `EXTRA_OPEN_ROUTE`, `plugin://`, or absent `ai_hub` route during cold start before `isNavGraphReady` or while PIN-locked → safe gating/fallback, zero crash, zero lock bypass.
- Hide a Home widget referencing a canonical task → task remains intact and searchable in Plan and Global Search.
- Navigate Vault focused map → linked Learn/Plan/You record → Back → restores exact Vault node, focus, and filters.
- Trigger parent and sub-block reminders together → zero duplicate notifications and zero double-counted active time.
- Rapid double-tap on Universal Create submit → single canonical record created.
- Capture offline, edit offline, reconnect with conflicting remote/companion update → explicit conflict surfaced; zero silent overwrite.

## Acceptance criteria
- All 7 PDF §6 journeys (`6.1`–`6.7`) complete end-to-end using canonical IDs with zero cloned records.
- Global Search and Universal Create respect ownership, validation, offline degradation, and privacy across all 5 spaces.
- Deep links (`EXTRA_OPEN_ROUTE`, `plugin://`, malformed routes, absent `ai_hub`) fail safely and respect `requiresAppLaunchPin` + `isNavGraphReady`.
- Deleting a relationship or hiding a Home widget never deletes underlying records; notification configuration stays source-owned with no duplicate alerts.
- Vault→linked-record→Back preserves map context and filters where practical.
- Real JDK 17 Gradle unit/instrumentation tests verify all 7 journeys and adversarial cross-space cases (no skipped/weakened tests).

## Verification plan
- **Unit/Robolectric (`native/`):** Run `:app:testDebugUnitTest` covering all 7 journey contracts, Global Search privacy filtering, Universal Create canonical routing + double-tap idempotency, deep-link validation (`plugin://`, `EXTRA_OPEN_ROUTE`, malformed args, `ai_hub` absent-route safety, `isNavGraphReady`, `requiresAppLaunchPin`), and non-destructive relationship deletion.
- **Static & Lint:** Run `:app:lintDebug -Pandroid.lint.checkTestSources=false`, `python3 native/scripts/check_kotlin_syntax.py native/app/src`, `python3 native/scripts/check_static_quality.py`, and `bash scripts/quality/run-qa.sh --tier 1`.
- **Device/Emulator (API 34+/35):** Execute full cross-space journey smoke tests (including cold-start deep links, widget-provider spoofed-action defense, lock-screen redaction, notification permission revocation, timezone/DST shift, and Vault Back-return context) plus TalkBack/ATF checks. Record exact environment and blockers; never claim verified without runtime execution.
