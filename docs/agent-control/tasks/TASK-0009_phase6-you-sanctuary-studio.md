# TASK-0009 — Phase 6: You Sanctuary, Care Garden & Growth Studio

- **Task ID:** `TASK-0009`
- **Phase:** Phase 6 — You
- **Status:** `BLOCKED`
- **Dependencies:** `TASK-0003` (`BLOCKED`, Growth Lab `16 wl_*` + `12 dom_*` roster reconciliation vs PDF `14`), `TASK-0004` (`BLOCKED`), `OQ-0006` (canonical placement/ownership of `WorkoutTimerConfig`), `OQ-0007` (canonical storage mapping for goals, reflections, care routines, observations, and companion stores), `OQ-0008` (canonical Growth Evidence ownership shared with Learn)
- **Source-of-truth references:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (§1.7, §4.5, §5, §6.1, §6.5, §6.6, §7, §11 Phase 6, §12; Atlas pp. 263–272 / 335–344), `docs/agent-control/02_SPEC_TRACEABILITY.md`, `docs/agent-control/05_FINDINGS_REGISTER.md` (`FND-0002`, `FND-0016`), `docs/agent-control/09_OPEN_QUESTIONS.md` (`OQ-0001`, `OQ-0006`, `OQ-0007`, `OQ-0008`)

> Note: Phase 0 is strictly read-only. This specification is an implementation blueprint for a future approved turn; no application source files have been modified. Exact numeric color, typography, spacing, and motion tokens remain open design-token work (`OQ-0003`) and are intentionally not invented here.

## What
Integrate Cairn's existing personal-growth, reflection, self-care, social-development, and life-skills capabilities into the approved **You hybrid personal sanctuary + practical growth studio** spanning **Overview**, **Understand** (Discover, Reflect, Observe), **Care** (garden + Body, Mind, Daily Routines, Environment), **Connect**, **Develop**, and **Growth Evidence**. Preserve **every verified Growth Lab domain** (`16 wl_*` + `12 dom_*` discovered in live source—never collapsed or invented to match the PDF's `"14"` figure), private-by-default reflections, goals, and the single canonical workout timer.

## Where
- **Confirmed navigation entry points (`native/` `MainActivity.kt`):**
  - `YOU` (`composable(...)` at line `825`)
  - `REFLECT` (line `843`)
  - `URGE` (line `862`)
  - `GROWTH` (line `893`)
- **Confirmed Growth Lab rosters (`FND-0002`, `OQ-0001`):**
  - `WholeLifeDomainCatalog.kt` (1,096 lines; javadoc line `60`) — **16 `wl_*` domains**: `wl_physical_vitality` (L68), `wl_sleep_recovery` (L130), `wl_nutrition_hydration` (L193), `wl_appearance_environment` (L256), `wl_posture_ergonomics` (L319), `wl_emotional_wellbeing` (L382), `wl_communication` (L447), `wl_relationships_family` (L512), `wl_career_craft` (L577), `wl_money_ventures` (L640), `wl_knowledge_stem` (L705), `wl_digital_ai` (L768), `wl_habits_systems` (L833), `wl_creativity_content` (L896), `wl_practical_admin` (L961), `wl_values_purpose` (L1026).
  - `domain/Models.kt` (lines `2337–2348`) — **12 `dom_*` domains**: `DOMAIN_PSYCHOLOGY` (`dom_psych`), `DOMAIN_COMMUNICATION` (`dom_comm`), `DOMAIN_ENGLISH` (`dom_english`), `DOMAIN_FITNESS` (`dom_fitness`), `DOMAIN_APPEARANCE` (`dom_appearance`), `DOMAIN_CREATIVITY` (`dom_creativity`), `DOMAIN_SAFETY` (`dom_safety`), `DOMAIN_IDENTITY` (`dom_identity`), `DOMAIN_MONEY` (`dom_money`), `DOMAIN_LEARNING` (`dom_learning`), `DOMAIN_CAREER` (`dom_career`), `DOMAIN_RELATIONSHIPS` (`dom_relationships`), plus `activeDomainId = DOMAIN_PSYCHOLOGY` (L2497), `selfBaselineConfidence: String = ""` (L2061), and 12 unread `*DomainConfidence` fields (L1693–1704).
- **Confirmed workout timer references (`OQ-0006`):** `WorkoutTimerConfig` (`domain/Models.kt:819`), referenced at `domain/Models.kt:1623`, `PinSecurityAndBackupEngine.kt:563`, and `ui/screens/GrowthHubBodyAndMindMap.kt:998–999`.
- **Confirmed Room v5 tables (`5.json`, 0 declared foreign keys):** `journal_entries`, `friction_logs`, plus `companion_stores` / `state_vault` (exact ownership resolved via `OQ-0007`).
- **Confirmed historical unit-test clue:** `ComposeHubsAndFormsRobolectricTest.kt:131` (`becomingStudioTogglesPromptsAndSwitchesSubTabs` — PDF pp. 25, 279 / 351 Run #22 clue; not re-run locally).

## Why
The specification (§1.7, §4.5) requires You to be emotionally safe, private by default, non-judgmental (no single overall personal-worth score, no punitive streaks or shame language), and equally accessible via practical list/form routes alongside illustrated environments. Phase 0 uncovered a major discrepancy between the PDF's `"14 existing Growth Lab domains"` and the live source's **16 `wl_*` + 12 `dom_*` rosters** (`FND-0002`, `OQ-0001`), plus 12 unread `*DomainConfidence` fields and open ownership decisions for `WorkoutTimerConfig` (`OQ-0006`), storage (`OQ-0007`), and Growth Evidence (`OQ-0008`).

## Current behavior
- `MainActivity.kt` registers `YOU` (`825`), `REFLECT` (`843`), `URGE` (`862`), and `GROWTH` (`893`).
- Two distinct domain rosters coexist in live code (`16 wl_*` in `WholeLifeDomainCatalog.kt` and `12 dom_*` in `domain/Models.kt`) with 12 unread `*DomainConfidence` fields (`Models.kt:1693–1704`).
- `WorkoutTimerConfig` is defined in `domain/Models.kt:819` and referenced in `PinSecurityAndBackupEngine.kt:563` and `ui/screens/GrowthHubBodyAndMindMap.kt:998–999`.
- `journal_entries` and `friction_logs` exist in Room v5 (`5.json`) with **0 declared foreign keys**.
- Note: PDF Atlas p. 263 / 335 contains truncated hero text `"A private place to understand an"` and p. 272 / 344 contains `"SOURCE NAME REQUIRED"` 14-domain placeholders (`FND-0016`) — neither is production copy.
- Runtime state and historical `becomingStudioTogglesPromptsAndSwitchesSubTabs` test status are **NOT VERIFIED** locally (`FND-0001`).

## Target behavior
1. **Overview:** Privacy-safe personal orientation (priorities, growth areas, goals, care intentions, evidence overview), customization (pin/hide/reorder where supported), and recommendation explanation—with **no single overall personal score**.
2. **Understand:**
   - **Discover:** Library, questionnaires/exercises, incomplete state, results presented as **revisable hypotheses** (never permanent identity labels), correction, and retake.
   - **Reflect:** Written (and voice where currently supported) reflection editor, prompts, history, and privacy controls. **Private by default** across Home, global search, notifications, deep links, AI, and related-item panels. AI interpretations remain separate, optional, and removable without altering the original reflection.
   - **Observe:** Patterns, routines, timelines, and user-reviewed observations showing date range, source records, and uncertainty. User can confirm, correct, or dismiss.
3. **Care:** Illustrated garden environment **plus** equivalent practical list/form navigation covering **Body**, **Mind**, **Daily Routines**, and **Environment**. Compassionate complete/skip/snooze/pause/resume with **zero missed-day punishment, failure labels, or forced streaks**. Integrates the **single canonical workout timer** (`OQ-0006`) with process-death/reboot recovery and no split timer logic.
4. **Connect:** Social development overview, communication studio, scenarios/roleplay, practice attempts, and coaching feedback (listening, empathy, boundaries, disagreement, conflict resolution, public speaking). Feedback is coaching, never an identity judgment.
5. **Develop:** Life skills library, domain details mapped faithfully from `TASK-0003` (`16 wl_*` + `12 dom_*`), exercises, simulations, outcomes, and optional links to Plan/Learn activities.
6. **Growth Evidence:** Multi-dimensional, contextual, user-revisable view distinguishing **self-reported growth**, **observed pattern**, **practiced ability**, and **demonstrated capability** with source, timestamp, confidence/recency, and non-destructive reference removal (`OQ-0008`).
7. **Urge / legacy preservation:** Preserve `URGE` (`MainActivity.kt:862`) and all existing self-care/growth workflows discovered in live source; never remove a route absent from the PDF summary.

## Visual spec
- Follow the approved Cairn visual direction: warm ivory/soft-stone light foundation, charcoal dark foundation (not pure black), coordinated lavender/mint/peach/sky-blue/soft-yellow accents, gentle atmospheric storybook garden/sanctuary art Direction that remains warm, human, and never childish.
- Exact numeric hex values, font family, type scale, spacing, radii, elevation, and motion timings are **NOT approved** and must come from `TASK-0004` / `OQ-0003`.
- **Explicitly excluded PDF defects & placeholders:** Do NOT copy `Ista`, `Lina`, `Ista Bart`, `"A private place to understand an"` (pp. 263/335 truncation), `"SOURCE NAME REQUIRED"` (pp. 272/344), `Skillss`, lotus/stone-stack logos, overall score percentages (`78%`, etc.), unapproved fonts (`Plus Jakarta Sans`, `Playfair Display`, `Inter`, `Poppins`), or unapproved hex swatches.
- Ensure every illustrated garden control has an equally prominent, conventional list/form counterpart.

## Interaction spec
- Users can toggle prompts/sub-tabs smoothly (preserving clear semantics for `becomingStudioTogglesPromptsAndSwitchesSubTabs`), pause/resume/retake questionnaires, change an answer while seeing prior interpretations marked stale/recomputed transparently, and keep user corrections intact.
- Users can skip, snooze, pause, or resume care routines without penalty; optionally schedule care activities into Plan without cloning state.
- Workout timer uses one canonical state owner (`OQ-0006`) with monotonic elapsed-time accounting for active intervals and persisted wall-clock timestamps for history/recovery; paused time is never counted.
- AI consent revocation stops subsequent processing and never leaks private reflections into future suggestions or notifications.
- Back navigation honors shared priority order (modals → expanded dock → focused panel → child screen preserving state → workspace history).

## State spec
Implement all applicable PDF §9 and §4.5 states:
- First-use, empty activity/no evidence, loading/skeleton, partial/stale data, offline/degraded mode.
- Incomplete questionnaire, changed answer / stale interpretation, contradictory/conflicting evidence.
- Interrupted care/practice/simulation flow with draft recovery.
- Workout timer running, paused, interrupted, process-death recovery, reboot recovery, and permission changes.
- Private reflection access attempt from global search, Home, notification, deep link, or related-item panel → enforces privacy boundary.
- AI unavailable, malformed output, consent revoked mid-request.
- Skipped/paused care routines with neutral, supportive messaging (zero shame copy).
- Deleted/archived linked source record while viewing Growth Evidence (preserve user review without crashing).

## Responsive spec
- Phone-first readable layouts for Discover, Reflect, Observe, Care, Connect, Develop, and Growth Evidence; horizontal chips/tabs scroll cleanly without overflow or truncation.
- Respect edge-to-edge system bar insets, IME padding inside reflection/questionnaire/exercise editors, and floating dock clearance without double padding.
- Keep garden illustration responsive across aspect ratios so interactive zones remain accurately clickable and never replace accessible list controls.
- Support Comfortable, Compact, and Spacious density modes where compatible with existing settings; keep 48dp minimum touch targets.

## Data spec
- **Primary owner:** You owns goals/growth intentions, private reflections/self-understanding records, care/social/life-skill activities (unless existing source differs — `OQ-0007`), and `WorkoutTimerConfig` placement (`OQ-0006`). Canonical Growth Evidence owner resolved via `OQ-0008`.
- Reuse existing Room v5 tables (`journal_entries`, `friction_logs`, `companion_stores`, `state_vault`) and preserve exact `wl_*` (`16`) and `dom_*` (`12`) identifiers per `TASK-0003`.
- Audit and reconcile the 12 unread `*DomainConfidence` fields (`domain/Models.kt:1693–1704`) and `selfBaselineConfidence` (`L2061`) without silently discarding user data.
- **No speculative Room schema changes:** Do not modify `5.json` / schema version `5` without an approved migration plan and build-tooling schema verification (`AGENTS.md §5`, PDF §7.2).

## Compatibility
- Preserve `applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `compileSdk`/`targetSdk = 36`, Kotlin `2.0.21`, Room `2.6.1`, Nav Compose `2.8.4`.
- Preserve `YOU` (`MainActivity.kt:825`), `REFLECT` (`843`), `URGE` (`862`), `GROWTH` (`893`), `PinSecurityAndBackupEngine.kt:563` backup/restore serialization for `WorkoutTimerConfig`, and Keystore/PIN/biometric lock guards (`MainActivity.kt:370, 386, 404`).
- Never modify `AndroidManifest.xml`, backup encryption, or Room v5 invariants unless explicitly approved with full `security-audit`.

## Accessibility
- Every garden/illustrated interaction has a full conventional list/form alternative with clear TalkBack labels and logical focus order.
- Distinguish evidence types, questionnaire states, and care routine states with text and icons—never color alone.
- Maintain contrast across warm light and charcoal dark themes, minimum 48dp touch targets, font scaling `0.85f..2.0f` without truncating titles/hero copy (unlike the PDF p. 263/335 defect), and `reducedMotion` mode disabling ambient garden motion.
- Keep reflection/exercise inputs usable with keyboard focus and speech/text alternatives where supported.

## Edge cases
- Attempt to open a private reflection through global search, Home, notification, deep link, or related-item panel → verify privacy enforced on **every** route and lock-screen notification content stays redacted.
- Skip a care routine repeatedly → verify zero punitive score, shame language, reset garden, or destructive streak mechanic.
- Change a questionnaire answer → verify prior interpretation is marked stale/recomputed transparently and user corrections remain preserved.
- Revoke AI consent mid-request → verify no later processing or surfaced AI suggestion occurs without renewed consent.
- Start/pause workout timer, kill process, reboot device → recover without counting paused time or double-counting duration.
- Contradictory/stale Growth Evidence or deleted source item → user can review, correct, or remove the evidence reference without deleting the original source record unless explicitly requested.
- Historical Run #22 clue: `becomingStudioTogglesPromptsAndSwitchesSubTabs` (`ComposeHubsAndFormsRobolectricTest.kt:131`) failed to display its component — fix root cause cleanly without weakening test assertions.

## Acceptance criteria
- `TASK-0003` (`OQ-0001`), `OQ-0006`, `OQ-0007`, and `OQ-0008` decisions are recorded in `04_DECISION_LOG.md` before coding starts.
- All **16 `wl_*`** and **12 `dom_*`** domains are faithfully preserved and mapped (zero invented, merged, or omitted domains).
- Private reflections remain private across all surfaces; no overall personal-worth score, shame copy, or punitive streaks exist.
- Single canonical workout timer preserves backup compatibility and accurate paused/recovery timing.
- Illustrated garden has an equal practical list/form alternative; `becomingStudioTogglesPromptsAndSwitchesSubTabs` and new regression tests pass in real JDK 17 Gradle CI.

## Verification plan
- **Unit/Robolectric (`native/`):** Run `:app:testDebugUnitTest` including `ComposeHubsAndFormsRobolectricTest` (especially `becomingStudioTogglesPromptsAndSwitchesSubTabs`), domain-roster parity tests covering all 16 `wl_*` + 12 `dom_*`, workout-timer monotonic/pause/backup tests, questionnaire-revision tests, compassionate-skip tests, and reflection-privacy boundary tests.
- **Static & Lint:** Run `:app:lintDebug -Pandroid.lint.checkTestSources=false`, `python3 native/scripts/check_kotlin_syntax.py native/app/src`, `python3 native/scripts/check_static_quality.py`, and `bash scripts/quality/run-qa.sh --tier 1`.
- **Device/Emulator (API 34+/35):** Verify privacy boundary on lock screen/search/deep link, workout timer kill/reboot recovery, light/charcoal dark themes, font scales `0.85f..2.0f` (checking hero truncation), `reducedMotion`, and TalkBack/ATF checks for the practical garden alternative. Record honestly as `PARTIALLY VERIFIED` whenever JDK/SDK/emulator are unavailable.
