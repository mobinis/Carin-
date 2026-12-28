# TASK-0007 — Phase 4: Learn Studio & Progress Engine Consolidation

- **Task ID:** `TASK-0007`
- **Phase:** Phase 4 — Learn
- **Status:** `BLOCKED`
- **Dependencies:** `TASK-0004` (`BLOCKED`), `OQ-0005` (canonical disposition of zero-caller `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, `ProgressOsEngine.kt`), `OQ-0008` (canonical owner and model for Growth Evidence / competence records shared between Learn and You)
- **Source-of-truth references:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (§1.5, §4.3, §5, §6.2, §7, §11 Phase 4, §12; Atlas pp. 247–255 / 319–327), `docs/agent-control/02_SPEC_TRACEABILITY.md`, `docs/agent-control/05_FINDINGS_REGISTER.md` (`FND-0009`), `docs/agent-control/09_OPEN_QUESTIONS.md` (`OQ-0005`, `OQ-0008`)

> Note: Phase 0 is strictly read-only. This specification is an implementation blueprint for a future approved turn; no application source files have been modified. Exact numeric color, typography, spacing, and motion tokens remain open design-token work (`OQ-0003`) and are intentionally not invented here.

## What
Consolidate Cairn's existing learning capabilities into the approved **hybrid learning and skill-development studio** spanning seven proposed areas: **Discover**, **My Paths**, **Lessons**, **Labs**, **Challenges**, **Projects**, and **My Progress**. Preserve existing Learning Roadmap records, learning paths, lessons, progress records, practice attempts, external resource links, and historical records while separating exposure, understanding, practice, and demonstrated competence.

## Where
- **Confirmed navigation entry point:** `native/` `MainActivity.kt` — `LEARN` route (`composable(...)` at line `789`), plus cross-space references from `TODAY` (line `752`), `VAULT` (line `807`), and `YOU` (line `825`).
- **Confirmed Room v5 tables (`5.json`, 0 declared foreign keys):** `future_plans`, `learned_items`, `skill_nodes`, `xp_events` (re-audit exact entity Kotlin paths and DAOs before coding; do not invent paths).
- **Confirmed orphaned/unwired engines (`FND-0009`, `N-P10ORPHAN-01`):** `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, `ProgressOsEngine.kt` (reported with zero callers in `main`; exact directory paths must be verified during implementation claiming after `OQ-0005` is resolved).
- **Confirmed historical unit-test clue:** `ComposeHubsAndFormsRobolectricTest.kt:205` (`growthLibrarySwitchesToCoursesFilterWithoutCrash` — reported in PDF pp. 25, 279 / 351 as a historical Run #22 clue; not re-run locally).

## Why
The approved Cairn specification (§1.5, §4.3) defines Learn as an adaptive, hybrid studio combining curated material, user-created paths/content, saved external resources, and optional AI-assisted organization—never merely a course catalogue or a completion-percentage tracker. In the live repository, `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, and `ProgressOsEngine.kt` have zero callers in `main` (`FND-0009`), creating a risk that Phase 4 either duplicates existing learning logic or silently ignores intended architecture unless `OQ-0005` and `OQ-0008` are resolved first.

## Current behavior
- `MainActivity.kt:789` exposes the `LEARN` route within the existing native Compose app.
- Persistent storage uses Room DB v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) containing `future_plans`, `learned_items`, `skill_nodes`, and `xp_events` with **0 declared foreign keys**.
- `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, and `ProgressOsEngine.kt` exist without confirmed callers in `main` (`N-P10ORPHAN-01`, `OPEN`, Medium).
- Exact current UI composition, sub-tab state, and whether `growthLibrarySwitchesToCoursesFilterWithoutCrash` still fails or passes are **NOT VERIFIED** at runtime because JDK 17 / Gradle / Android SDK / emulator are unavailable (`FND-0001`).

## Target behavior
1. **Discover:** Library, search, categories, filters, and resource preview distinguishing curated content, user-created content, saved external resources, and optional AI suggestions.
2. **My Paths & Path Roadmap:** Active, saved, paused, user-created, and completed paths. Preserve existing Learning Roadmap objectives, target date/time, optional prerequisites, nested subtopics, custom tags, notes, ordering, and resume state. Recommendations are optional; users may explore out of order.
3. **Lessons:** Reader, media player (where currently supported), worked examples, checkpoints, lesson notes, and saved resume position. Completing a lesson records exposure/understanding progress only—it **never** implies mastery.
4. **Labs:** Guided exercise library, draft/attempt workspace, feedback, retry, and immutable attempt history (no silent overwrite of prior attempts).
5. **Challenges:** Library, clear objectives/criteria before starting, active attempt flow (pause/resume where supported), results, retry, and submission as a candidate evidence item.
6. **Projects:** Learning projects with milestones, deliverables, links to canonical Plan tasks/time blocks and Vault notes/resources, and evaluation/review against explicit criteria.
7. **My Progress:** Four distinct lenses—**Exposure**, **Understanding**, **Practice**, and **Demonstrated competence**—backed by transparent source evidence, timestamps, confidence/recency, and user review/correction controls without duplicating records owned by You (`OQ-0008`).
8. **AI boundary:** Optional AI-generated explanations, tags, or organization suggestions stay clearly labeled with provenance and never silently become verified content, confirmed paths, or competence evidence.

## Visual spec
- Follow the approved Cairn visual direction (warm ivory/soft-stone light foundation, charcoal dark foundation—not pure black, coordinated lavender/mint/peach/sky-blue/soft-yellow accents, expressive intentional cards/glass/gradients/illustrations, Option A welcoming typography personality).
- Exact numeric hex values, font family, type scale, spacing, radii, elevation, and motion timings are **NOT approved** and must come from `TASK-0004` / `OQ-0003`.
- **Explicitly excluded PDF placeholders:** Do NOT copy `Python Mastery`, `Eejild New Learning`, `Plus Jakarta Sans`, `Playfair Display`, `Inter`, `Poppins`, or unapproved hex swatches (`#885CF6`, `#10B981`, `#3B82F6`, `#F59E0B`, `#F8FAFC`, `#374151`, `#8E73D6`, `#7FBFA3`, `#79AEE3`, `#F2A98B`, `#F4D58D`) from concept boards.
- Keep pathways, milestones, and next-action hierarchy immediately scannable; illustrations frame context rather than obscuring dense lesson text or controls.

## Interaction spec
- Users can filter/search Discover, activate/pause/edit user-created paths, jump to allowed modules even when prerequisites are optional, resume lessons at saved position, save notes against canonical lessons, start/save-draft/submit/retry Labs and Challenges, link practice to Plan time blocks, and link external resources to Vault without cloning records.
- Double-tapping submit on a Lab or Challenge must be debounced/idempotent so duplicate attempts or projects are never created.
- Back navigation follows the shared priority order (topmost modal/sheet → expanded dock → focused panel → child screen to parent preserving filter/scroll state → workspace history).
- Opening a linked Plan task or Vault resource preserves canonical identity and returns cleanly to Learn state.

## State spec
Implement and verify all applicable states from PDF §9 and §4.3:
- First-use orientation, empty library/no search results with useful next action, loading/skeleton, partial/stale data.
- Offline/degraded state (saved lessons, drafts, and progress remain accessible even if AI or external media fails).
- Incomplete path, archived path, missing module, unavailable external URL/media failure.
- Interrupted lesson/attempt with draft save recovery and process-death restoration.
- Invalid submission validation errors, duplicate-submit guard, save-in-progress/success/failure + retry.
- AI unavailable, malformed output, and rejected suggestion states.
- Reduced-motion fallback and accessibility states.

## Responsive spec
- Phone-first readable layout for narrow viewports (avoid horizontal overflow on filter strips, progression lists, and lesson readers; horizontal scrolling chips where needed with minimum touch target compliance).
- Respect edge-to-edge system bar insets, IME padding on note/exercise editors, and floating dock clearance without double padding (`AGENTS.md §4` edge-to-edge skill applies during implementation).
- Support Comfortable, Compact, and Spacious density modes where compatible with existing settings without clipping labels or shrinking touch targets.
- Use available tablet/landscape width intentionally (e.g., list + detail split only where compatible with `androidx.navigation.compose` `2.8.4`).

## Data spec
- **Primary owner:** Learn owns learning paths, lessons, progress, attempts, and learning-owned resources; Vault owns notes/collections/knowledge links (referenced by canonical ID); Plan owns scheduled practice tasks and time blocks (referenced by canonical ID); canonical evidence ownership is gated by `OQ-0008`.
- Reuse existing Room v5 tables (`future_plans`, `learned_items`, `skill_nodes`, `xp_events`) and resolve `LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, and `ProgressOsEngine.kt` (`OQ-0005`) before introducing any new model.
- **No speculative Room schema changes:** Do not bump Room schema version `5` (`5.json`) without an approved migration plan, rollback/recovery notes, and verified build-tooling schema regeneration (`AGENTS.md §5`, PDF §7.2).
- Never delete or collapse historical attempts, notes, tags, prerequisites, nested subtopics, or XP/progress records.

## Compatibility
- Preserve `applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `compileSdk`/`targetSdk = 36`, Kotlin `2.0.21`, Compose BOM `2024.12.01`, Navigation Compose `2.8.4`, Room `2.6.1`.
- Preserve existing deep links and route behavior targeting `LEARN` (`MainActivity.kt:789`).
- Maintain full offline resilience for local learning records, notes, and drafts; zero WebView dependencies (`AGENTS.md §5`).
- Keep `growthLibrarySwitchesToCoursesFilterWithoutCrash` and any existing learning-roadmap parity tests intact (never delete, skip, or weaken assertions).

## Accessibility
- Logical screen-reader traversal and explicit semantic labels for path nodes, prerequisite badges (optional vs satisfied), lesson checkpoints, attempt statuses, and the four progress lenses (never rely on color alone).
- Maintain contrast compliance across warm light and charcoal dark themes, minimum 48dp touch targets (`AGENTS.md §4`), and graceful layout at font scale `0.85f..2.0f`.
- Provide accessible text/transcript alternatives for media content where supported and avoid timed-challenge traps without accessible controls.
- Honor `reducedMotion` preferences; keep keyboard/focus navigation usable for forms and filter bars.

## Edge cases
- Complete a lesson without passing its assessment → verify progress shows exposure/understanding only and **no mastery claim**.
- Submit a Challenge or Lab twice rapidly → verify only one attempt/project record is created.
- Edit a user-created path or delete a prerequisite while a lesson is in progress → preserve draft/resume state without crashing or corrupting history.
- External resource URL fails, changes, or returns offline error → core path, saved notes, and historical attempts stay usable.
- AI suggestion rejected or malformed → never silently overwrites saved content, path order, or evidence.
- Linked Vault note or Plan task is archived/deleted → surface unavailable-linked-item state without crashing or losing the learning record.
- Process death during lesson reading or Lab draft entry → restore resume position and unsaved draft.
- Historical Run #22 clue: ambiguous Compose nodes when switching library filter to Courses (`ComposeHubsAndFormsRobolectricTest.kt:205`) — ensure unique semantic identifiers without weakening the test.

## Acceptance criteria
- `OQ-0005` and `OQ-0008` decisions are recorded in `04_DECISION_LOG.md` before coding begins.
- All existing Learning Roadmap, path, lesson, progress, attempt, and external-resource records are preserved without silent loss or Room v5 invariant violation.
- All seven Learn areas (Discover, My Paths, Lessons, Labs, Challenges, Projects, My Progress) map cleanly to canonical records with zero duplicate databases.
- Completing a lesson never auto-promotes to demonstrated competence; AI suggestions require provenance and user confirmation.
- Rapid double-submit creates no duplicate attempts; offline/media/AI failures leave core learning data readable.
- `growthLibrarySwitchesToCoursesFilterWithoutCrash` and new regression tests pass in real JDK 17 Gradle CI (no skipped/weakened tests).

## Verification plan
- **Unit/Robolectric (`native/`):** Run `:app:testDebugUnitTest` including `ComposeHubsAndFormsRobolectricTest` (especially `growthLibrarySwitchesToCoursesFilterWithoutCrash`) plus new tests covering mastery separation, double-submit idempotency, draft/resume persistence, orphaned-engine wiring, and unavailable-link handling.
- **Static & Lint:** Run `:app:lintDebug -Pandroid.lint.checkTestSources=false`, `python3 native/scripts/check_kotlin_syntax.py native/app/src`, `python3 native/scripts/check_static_quality.py`, and `bash scripts/quality/run-qa.sh --tier 1`.
- **Device/Emulator (API 34+/35):** Smoke-test Learn flows in light and charcoal dark themes, font scales `0.85f..2.0f`, `reducedMotion`, airplane mode, process death during lesson/Lab draft, and TalkBack/ATF accessibility checks. Record exact commit, device/API, command, and pass/fail/skip/blocked counts; never mark verified without runtime execution.
