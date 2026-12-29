# Personal Development Module Ecosystem — Specification (Session I, 2026-12-29)

Status: **specified, not yet implemented** (tasks in `11_IMPLEMENTATION_TASK_BOARD.md`).
Evidence base: `I_PDM_ECOSYSTEM_AUDIT.md`. The Master Manager Specification remains the
product source of truth for the You workspace; this spec adds the amendment's module ecosystem.

## 1. Decisions

| ID | Decision | Rationale |
|---|---|---|
| D-PDM-1 | The preserved 14 Growth Lab domains are exactly `RelationshipEngine.CANONICAL_DOMAIN_SEEDS` (audit §B1). They are **untouched** by this work: no renames, merges, reseeding-behavior changes, or scorecard-model changes. | Amendment §2.2; audit proves this is the only 14-count catalog. Resolves campaign `OQ-A-003` (12/14/16) as: 14 scorecard + 16 Whole-Life + 6 PD curriculum + 12 legacy confidence are four distinct systems; all preserved. |
| D-PDM-2 | A **Development Module is a specialized extension kind** (`kind="development_module"`) on the universal platform (Session H spec): same registry, capabilities, lifecycle, storage tiers, diagnostics. No second plugin architecture inside You. | Amendment Part 3 (shared infrastructure, no duplicate systems). |
| D-PDM-3 | Module identity namespace is **`devmod_<slug>`** (fresh prefix). Module ids never enter `connectedDomains`, `WholeLifeDomainCatalog`, PD catalog, or legacy confidence maps. | Audit §I.1–I.3 (collisions + reseeding hazard). |
| D-PDM-4 | Module-owned progress/practice/evidence state lives in the module's **namespaced extension state** (`stateTier` per platform spec; default `isolated`, exportable). Cross-space records (goals/tasks/timeblocks/learned items/notes) are **canonical Cairn records** created/linked by id — never copies. | Amendment §2.6 (one canonical record); audit §D (home-grown progress stores). |
| D-PDM-5 | Evidence honesty follows the Whole-Life pattern: unassessed = explicit `null`/absent, **never** placeholder scores. Module activity contributes to You Growth Evidence only through typed source refs (`registerEvidenceSourceRef` bridge) classified into the existing 4 `GrowthEvidenceType`s. | Audit §I.4/§I.6; WL `computeDomainReadiness` honesty. |
| D-PDM-6 | Module lifecycle mirrors the Becoming non-destructive precedent: archive/pause preserves everything; delete unlinks shared records but **never deletes canonical goals/tasks/lessons**; explicit data-consequences confirmation + export-before-delete offer. Duplicate/clone is added (gap in Becoming today). | Audit §E/§I.7. |
| D-PDM-7 | Sanitizers for modules **never drop unknown ids silently**: unknown module references surface as visible "missing module" states with recovery (restore/relink), following the orphaned-data flows of V1 plugins. | Audit §I.2 (catalog sanitizers delete unknown ids). |
| D-PDM-8 | AI visibility is opt-in per module with its own scope grant; module free-text notes are classified `private` by default and excluded from AI context pools until explicitly reclassified by the user. | Audit §I.10 (no per-record consent in `learning_notes` today). |

## 2. Development Module definition (contract)

A v3 package with `kind="development_module"` additionally declares a `developmentModule`
block. All sub-structures are declarative data validated by the platform validator
(Session H §3 quotas + module caps below):

- **Identity/experience:** `name`, `description`, `iconName` (host icon set), `accentCategory`
  (host palette key), `landingScreenId` (references a declared screen), optional `subtitle`.
- **Structure:** `subdomains[]` (`{id, name, skillIds[]}`), `skills[]` (`{id, name, description}`),
  `milestones[]` (`{id, name, requiredSkillIds[], requiredEvidenceCount}`),
  `prerequisites: [{skillId|milestoneId}]` (DAG-validated, acyclic like V1 graph rules).
- **Activities (any subset; at least one required):**
  - `lessons[]` — title, body blocks (host block types only), optional duration, completion rule.
  - `exercises[]` — kind ∈ {`choice`, `open_reflection`, `numeric_entry`, `checklist`};
    graded kinds carry options/answer key (host-side only); reflections are **never scored**
    (PD precedent).
  - `scenarios[]` — turns/options with quality labels (shape follows
    `PersonalDevelopmentScenariosCatalog` spec, audit §C).
  - `assessments[]` — baseline + periodic self-assessment on declared scales; results recorded
    as dated evidence, never overwritten (history preserved).
  - `projects[]` / `realWorldTasks[]` — templates that propose canonical Plan records
    (timeblocks/tasks) through the pending-action approval queue.
  - `routines[]` — practice cadence templates (weekly target, cue text), proposed to Plan/You Care.
- **Personal systems:** `tracking` — which collections the module uses (check-ins, practice logs,
  notes, custom fields) declared as v3 collections with typed fields (10 host field types);
  `goals` — link-or-propose canonical goals; `reminders` — in-app daily-schedule trigger only
  (platform D-EXT-12; never alarm-adjacent).
- **Progress & evidence:** per-skill/practice evidence stages reuse the PD vocabulary
  (`unassessed | explored | practised | applied | consistent`) computed from module records;
  every evidence-producing action emits a typed source ref mapped to one GrowthEvidenceType:
  self-assessment → `SELF_REPORTED_GROWTH`; observed aggregates →
  `OBSERVED_PATTERN`; logged reps/practice → `PRACTICED_ABILITY`; passed exercises/assessments
  and completed module projects → `DEMONSTRATED_CAPABILITY`. Module progress overview renders
  from module state; trends are counts/rates over dated records (no invented metrics).
- **Settings:** module-declared settings schema (host field types), stored in module state;
  module-level `visibility` (hidden/pinned/active/paused/archived), `aiAccess` (off by default;
  grant via `cairn.read.development_modules` scoped to this module id), `searchIndexed` flag.

### Caps (initial, aligned to precedents)

Screens ≤12 (v3), subdomains ≤12, skills ≤48, lessons ≤64, exercises ≤64, scenarios ≤24,
assessments ≤12, milestones ≤24; practice log retention 500/module (WL precedent); module state
quota = tier ceiling (audit §B.4); text fields follow existing char caps (notes ≤4000 AI-safe
truncation when exported). Caps are validator-enforced, reported in preview.

## 3. Creation experience (You → Develop)

Entry: You → **Develop** → "Add Development Module" (the Develop surface is today a pure link
list, `YouSectionViews.kt:448–552` — it gains this entry plus the module list; existing rows
are preserved).

Guided flow (Plugin Studio specialized view; same engine, stricter contract):
1. Start: template gallery (blank, skill-builder, practice-tracker, course-style from PD shape,
   reflection-journal) or duplicate an existing module.
2. Describe: name/purpose/outcomes (free text) → identity fields.
3. Structure: subdomains/skills/milestones editor (add/remove/reorder; validation inline).
4. Activities: pick components (lessons/exercises/scenarios/assessments/projects/routines);
   author content with host block/field editors; AI-assisted drafting optional — output lands
   as an **editable draft**, previewed and approved before activation (platform D-EXT-13).
5. Tracking & evidence: choose collections, evidence mapping per activity kind, progress view.
6. Privacy/AI: data classification per collection; AI scope toggle (default off).
7. Preview: render the full module (landing, sections, progress) in a sandbox instance.
8. Validate → save draft → **Create** (staged install with smoke test, platform lifecycle).

Management (You → Develop → module): edit, duplicate, reorder, pin, hide, pause, archive,
restore, export (package + data), delete with explicit consequences naming any linked canonical
records (which are unlinked, never deleted). Inactivity is never framed as failure (no streak
punishment, no competitive score — amendment §2.7; PD/WL supportive copy precedent).

## 4. Integration contract

| Surface | Integration |
|---|---|
| Plan | Module proposes/creates canonical `TimeBlockTask`/`ConnectedTask` via pending-action approval (duration 5..480 coercion precedent); schedule buttons on practice/exercise screens. |
| Learn | Lessons may link existing `LearnedItem`s/lessons by id (read via `cairn.read.learning`); "Save to Recall" creates canonical learned item (WL precedent). |
| Vault | Module resources reference curated/captured items by id (`cairn.read.vault_resources` — new scoped capability, capped projection like reminders); module notes saved to Vault only as canonical captures via approval. |
| Home | Pinned module contributes a `home.card` placement summary (counts/next action only, projections-pattern); Today chips for legacy domains unchanged. |
| You (Growth Evidence) | Typed source-ref bridge (D-PDM-5); module section appears under Develop; progress also readable in Overview via bridge card (existing `YouDomainBridgeCard` pattern, new data source). |
| Search | Module indexed only if `searchIndexed=true`; results use `OPEN_DEV_MODULE` action kind resolving through sanitized deep link `plugin://devmod_<slug>/` (platform sanitizer already allows this shape). |
| AI gateway | New scoped capability `cairn.read.development_modules`; context items built only from user-classified non-private module records, capped like `learning_notes`; no new task types in v1 (existing tasks may consume the context when granted). |

Cross-space resolution: add `DEV_MODULE` target kind to `CrossSpaceIntegrationEngine`
(resolves module + internal screen/skill ids; privacy-restricted when module hidden/archived
per platform lifecycle). The existing 14/Becoming resolution gaps recorded in audit §F are
**not** silently fixed here — separate task if wanted (board EXT-INT-02 covers the misroute).

## 5. Rendering: genuinely different modules, one design system

Module screens are composed from host block types (cards, charts-from-records, checklists,
timers, scenario players) inside the module's declared sections — the same primitives redact
and extend (Soul/liberty: reuse composition rules for new layouts, no new raw colors/weights
outside theme). Domain-specific experiences come from composition + content + accent category,
not bespoke Activities per module. Module landing supports an optional illustrated header
using host illustration/vector assets only (no external media, no WebView).

## 6. The representative module (acceptance vehicle)

Task PDM-04 builds one user-created module end-to-end through the builder (scripted in tests,
human-usable in UI): e.g. **"Public Speaking Studio"** from the practice-tracker template —
3 subdomains, 6 skills, 8 lessons, 4 choice exercises, 2 scenarios, baseline+weekly
self-assessment, practice log with reps, linked Plan blocks, Learn resource links, Growth
Evidence contributions in all applicable tiers, search + Home pin. It must pass the Session I
acceptance list (create/persist/edit/duplicate/reorder/hide/archive/restore/export/link/privacy)
in instrumentation, and the 14-domain regression assertions must pass unchanged.

## 7. What this spec deliberately does not do

- No changes to the 14 scorecard domains, WL-16, PD-6, legacy-12, or their sanitizers.
- No Room schema change (module packages/state live in extension stores; canonical links are ids).
- No alarms/WorkManager for modules; reminders remain host-owned canonical records when approved.
- No marketplace/discovery feed (platform D-EXT-8/§7 honesty).
- No per-module native code: domain-specific native behavior requires a native extension
  (platform §8) reviewed at build time.
