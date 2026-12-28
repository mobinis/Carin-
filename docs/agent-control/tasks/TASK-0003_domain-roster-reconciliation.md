# TASK-0003 — Reconcile 16 `wl_*` + 12 `dom_*` Growth Lab Domain Rosters vs PDF `14`

- **Task ID**: `TASK-0003`
- **Phase**: Phase 0/6 Reconciliation Gate — Growth Lab domain roster decision
- **Board Status**: `BLOCKED`
- **Dependencies**: `TASK-0001`
- **Blocking Open Questions**: `OQ-0001` (explicit user-approved mapping between PDF's `"14 existing Growth Lab domains"` and the live source's **16 `wl_*`** + **12 `dom_*`** domain systems)
- **Related Requirements**: `CAIRN-REQ-0018`, `CAIRN-REQ-0019`
- **Related Findings**: `FND-0002`, `FND-0009`
- **Related Decisions**: `DEC-0003`, `DEC-0008`, `DEC-0019`
- **Source Scope Boundary**: Decision and contract-mapping task. Do NOT rename, merge, delete, or migrate any existing `wl_*` or `dom_*` IDs or user records until explicit user approval is recorded in `04_DECISION_LOG.md`.

## What

Resolve the discrepancy between the canonical PDF specification—which states repeatedly (pp. 6, 11, 27, 272/344) that Growth Lab has `"14 existing domains"` and warns not to invent, merge, or omit names—and the live Android repository, which contains TWO distinct domain rosters totaling 28 identifiers: **16 `wl_*` whole-life domains** in `WholeLifeDomainCatalog.kt` and **12 `dom_*` Growth Lab domains** in `domain/Models.kt`. Produce a user-approved mapping assigning every single live domain to its destination inside You (`Overview`, `Understand`, `Care`, `Connect`, `Develop`, `Growth Evidence`) while preserving all historical data and IDs.

## Where

- `native/app/src/main/java/com/selfcarehero/nativeapp/...` — specifically:
  - `WholeLifeDomainCatalog.kt` (1,096 lines; javadoc L60; 16 `wl_*` definitions at L68, L130, L193, L256, L319, L382, L447, L512, L577, L640, L705, L768, L833, L896, L961, L1026)
  - `domain/Models.kt` (12 `dom_*` constants at L2337–2348; `activeDomainId = DOMAIN_PSYCHOLOGY` at L2497; `selfBaselineConfidence: String = ""` at L2061; 12 unread `*DomainConfidence` fields at L1693–1704)
- Companion audit documents: `docs/agent-control/audit/CURRENT_FEATURE_INVENTORY.md`, `docs/agent-control/audit/FEATURE_PRESERVATION_MATRIX.json`, `docs/agent-control/09_OPEN_QUESTIONS.md` (`OQ-0001`), `docs/agent-control/04_DECISION_LOG.md`
- Canonical PDF references: pp. 6, 11, 12, 27, 272/344 (`"SOURCE NAME REQUIRED"` placeholder grid)

## Why

Implementing Phase 6 (`TASK-0009`) against an assumed 14-domain list would silently drop, merge, or corrupt real user records across the 16 `wl_*` and 12 `dom_*` definitions. The PDF explicitly forbids guessing or merging domain names. Recording an explicit, user-approved crosswalk unblocks `TASK-0009` safely.

## Current behavior

Live repository contains two separate domain registries:

- **16 `wl_*` domains (`WholeLifeDomainCatalog.kt`)**:
  1. `wl_physical_vitality` (L68) — Physical Vitality & Fitness
  2. `wl_sleep_recovery` (L130) — Sleep & Circadian Recovery
  3. `wl_nutrition_hydration` (L193) — Nutrition & Hydration
  4. `wl_appearance_environment` (L256) — Appearance, Grooming & Environment
  5. `wl_posture_ergonomics` (L319) — Posture & Ergonomics
  6. `wl_emotional_wellbeing` (L382) — Emotional Wellbeing & Regulation
  7. `wl_communication` (L447) — Communication & Expression
  8. `wl_relationships_family` (L512) — Relationships, Family & Trust
  9. `wl_career_craft` (L577) — Career, Deep Work & Craft
  10. `wl_money_ventures` (L640) — Money, Wealth Literacy & Ventures
  11. `wl_knowledge_stem` (L705) — Knowledge, Logic, Science & Critical Thinking
  12. `wl_digital_ai` (L768) — Digital Wellbeing & AI Literacy
  13. `wl_habits_systems` (L833) — Habits & Life Systems
  14. `wl_creativity_content` (L896) — Creativity & Content Production
  15. `wl_practical_admin` (L961) — Practical Life & Admin
  16. `wl_values_purpose` (L1026) — Values, Purpose & Character

- **12 `dom_*` domains (`domain/Models.kt` L2337–2348)**:
  1. `DOMAIN_PSYCHOLOGY` (`dom_psych`)
  2. `DOMAIN_COMMUNICATION` (`dom_comm`)
  3. `DOMAIN_ENGLISH` (`dom_english`)
  4. `DOMAIN_FITNESS` (`dom_fitness`)
  5. `DOMAIN_APPEARANCE` (`dom_appearance`)
  6. `DOMAIN_CREATIVITY` (`dom_creativity`)
  7. `DOMAIN_SAFETY` (`dom_safety`)
  8. `DOMAIN_IDENTITY` (`dom_identity`)
  9. `DOMAIN_MONEY` (`dom_money`)
  10. `DOMAIN_LEARNING` (`dom_learning`)
  11. `DOMAIN_CAREER` (`dom_career`)
  12. `DOMAIN_RELATIONSHIPS` (`dom_relationships`)

- Additionally, 12 `*DomainConfidence` fields (`domain/Models.kt:1693–1704`) are currently unread (`FND-0009` / `N-P10ORPHAN-01`), and `selfBaselineConfidence: String = ""` sits at L2061.

## Target behavior

The product owner approves an explicit written decision recorded in `04_DECISION_LOG.md` (status `USER_APPROVED`) that resolves `OQ-0001`:
1. Confirms whether all 16 `wl_*` domains, all 12 `dom_*` domains, or a dual-layer mapping (e.g., 16 `wl_*` whole-life taxonomy + 12 `dom_*` Growth Lab records with cross-references) is canonical—without deleting or merging persisted user IDs.
2. Maps every single live ID individually to its target You area (`Understand`, `Care`, `Connect`, `Develop`, `Growth Evidence`) or cross-space link.
3. Specifies the disposition of the 12 unread `*DomainConfidence` fields and `selfBaselineConfidence`.
4. Updates `02_SPEC_TRACEABILITY.md`, `FEATURE_PRESERVATION_MATRIX.json`, and `TASK-0009` with the approved mapping.

## Visual spec

Not applicable to code edits in this task. Do NOT copy the PDF's `"SOURCE NAME REQUIRED"` 14-tile mockup grid (p. 272/344) or any unapproved AI-generated labels (`Mind`, `Skills`, `Habits`, `Goals`, `Skillss`, `Faith`, `Build`).

## Interaction spec

No runtime UI changes in this task. Once approved, downstream `TASK-0009` will ensure every mapped domain has both a direct list/detail route and preserved deep-link/selection behavior.

## State spec

- `TASK-0003` remains `BLOCKED` until the user explicitly answers `OQ-0001`.
- Never treat an agent-proposed crosswalk as `USER_APPROVED`; record drafts as `AGENT_PROPOSAL` only.
- Existing `activeDomainId = DOMAIN_PSYCHOLOGY` (`domain/Models.kt:2497`) default must remain preserved unless explicitly changed by an approved decision.

## Responsive spec

Not applicable (specification/decision reconciliation task).

## Data spec

- Zero Room schema changes (`version = 5`, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`).
- Zero destructive renames or merges of `wl_*` or `dom_*` string identifiers stored inside serialized payloads (`state_vault`, `companion_stores`, or backups).
- If any future alias map is approved for Phase 6, it must preserve original IDs bidirectionally for import/backup compatibility.

## Compatibility

- Must preserve full backward compatibility with existing backups, Room v5 records, and `LifeSkillsPlaybookParityTest` assertions.
- Does not break references to `DOMAIN_*` constants in existing code or tests.

## Accessibility

Every approved domain label must have plain, non-judgmental, human-readable text suitable for TalkBack/screen readers and large font scaling, with no single personal-worth score attached (`CAIRN-REQ-0019`).

## Edge cases

- **Overlapping domains** (e.g., `wl_communication` vs `dom_comm`, `wl_physical_vitality` vs `dom_fitness`, `wl_money_ventures` vs `dom_money`, `wl_career_craft` vs `dom_career`, `wl_relationships_family` vs `dom_relationships`, `wl_appearance_environment` vs `dom_appearance`, `wl_creativity_content` vs `dom_creativity`): must NOT collapse two IDs into one record without an explicit migration and rollback plan.
- **Unmatched domains** (e.g., `dom_english`, `dom_safety`, `dom_identity`, `wl_posture_ergonomics`, `wl_digital_ai`, `wl_practical_admin`, `wl_values_purpose`): each must retain an explicit destination so zero capabilities vanish.
- **Historical PDF `"14"` figure**: treat `"14"` as an outdated design-handoff count superseded by live source inspection once the user records the final decision.
- **Unread confidence fields**: confirm whether `12 *DomainConfidence` fields are preserved as historical self-report data, surfaced transparently as revisable hypotheses, or deprecated safely without data loss.

## Acceptance criteria

- Every one of the **16 `wl_*`** IDs and **12 `dom_*`** IDs appears individually in an approved crosswalk table with: source ID, exact source display name, source file/line, target You sub-area, preservation rule, and data-owner note.
- The decision is recorded in `04_DECISION_LOG.md` with status `USER_APPROVED` (citing the user's explicit choice).
- `OQ-0001` is marked resolved in `09_OPEN_QUESTIONS.md` and `OPEN_QUESTIONS_AND_BLOCKERS.md`.
- `TASK-0003` is promoted to `VERIFIED` only after the written crosswalk passes completeness check (all 28 IDs accounted for, zero silent drops/merges).
- `TASK-0009` dependency on `TASK-0003` / `OQ-0001` is cleared.

## Verification plan

- Cross-check every ID in the approved crosswalk against `WholeLifeDomainCatalog.kt` (L68–L1026) and `domain/Models.kt` (L2337–2348, L1693–1704, L2061, L2497).
- Confirm zero code changes occurred during this reconciliation task (diff restricted to `docs/agent-control/**`).
- Confirm all 28 IDs (`16 wl_* + 12 dom_*`) have explicit non-null target mappings and preservation rules.
