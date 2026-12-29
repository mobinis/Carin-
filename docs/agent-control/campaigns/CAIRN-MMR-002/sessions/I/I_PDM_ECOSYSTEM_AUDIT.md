# Session I — Personal Development Module Ecosystem Audit (2026-12-29)

Read-only audit at commit `47f38ed`. Base:
`native/app/src/main/java/com/selfcarehero/nativeapp/` (cited as `BASE/...`).
No implementation code edited.

## Headline disambiguation (resolves campaign OQ-A-003)

There is **no catalog literally named "Growth Lab domains"** in source. The only
**14-count** domain catalog is `RelationshipEngine.CANONICAL_DOMAIN_SEEDS`, materialized as
persisted `TransformationDomain`s (`AppState.connectedDomains`), rendered in
`GrowthHub.STUDIO` ("Transformation Studio"). The separate **16** `wl_*` Whole-Life catalog is
appended inside the same hub. The amendment's "existing 14 Growth Lab domains" therefore =
the 14 canonical seeds below. **Decision D-PDM-1 (this campaign): the 14 are preserved
verbatim; all new module work is additive in a separate `devmod_` namespace.**

## A. You workspace structure

- `SanctuaryRoute.YOU("you","You")` is a single flat route (`ui/SanctuaryViewModel.kt:197`),
  hosted at `MainActivity.kt:851–868` → `YouHubScreen`. Deep-linking into You sub-sections is
  **state-request based** (`requestYouSection(sectionId)`, `SanctuaryViewModel.kt:1034–1035`).
- `YouSection` enum (`domain/YouWorkspaceEngine.kt:17–28`, 10 values): primary PDF areas
  `OVERVIEW/overview`, `UNDERSTAND/understand`, `CARE/care`, `CONNECT/connect`,
  `DEVELOPMENT/development` (label **"Develop"**), `GROWTH_EVIDENCE/growth_evidence`;
  secondary `PROFILE/profile`, `MONEY/money`, `BODY/body`, `SETTINGS/settings`.
- `YouHubScreen.kt:219–346` dispatches: Overview (`YouSectionViews.kt:49`), Understand
  (`YouPdfSanctuaryViews.kt:63`), Care (:447), Connect (:731), Growth Evidence (:832),
  Profile (`YouSectionViews.kt:295`), **Develop (`YouSectionViews.kt:448–552` — a link/bridge
  surface, not an editor**: rows to Whole-Life, PD overview, Insights, Roadmap, Reviews;
  Money self-assessment badges; `YouDomainBridgeCard`), Money/Body/Settings sections.
- Snapshot: `YouWorkspaceEngine.buildSnapshot` (`YouWorkspaceEngine.kt:101–238`) composes
  Money, PD ecosystem, Whole-Life portfolio, Understand/Care/Connect/Growth Evidence/domain bridge.

## B. Exact domain catalogs (all of them)

### B1. THE 14 — `RelationshipEngine.CANONICAL_DOMAIN_SEEDS` (`domain/RelationshipEngine.kt:101–255`)

`DomainSeedConfig(key, name, icon, color, accentHex, vision, desiredOutcome, whyItMatters, defaultMetricLabel)`
(model :11–21). Exact `key` → `name`; persisted `TransformationDomain.id = "domain_<key>"`:

| # | key | name |
|---:|---|---|
| 1 | `appearance_grooming` | Appearance & Grooming |
| 2 | `fitness_movement` | Fitness & Movement |
| 3 | `posture_body_language` | Posture & Body Language |
| 4 | `nutrition_hydration` | Nutrition & Hydration |
| 5 | `sleep_recovery` | Sleep & Recovery |
| 6 | `communication` | Communication & Expression |
| 7 | `social_confidence` | Social Confidence & Relationships |
| 8 | `emotional_wellbeing` | Emotional Wellbeing & Mental Health |
| 9 | `knowledge_learning` | Knowledge & Deep Learning |
| 10 | `career_earning` | Career & Earning Capability |
| 11 | `financial_capability` | Financial Capability & Literacy |
| 12 | `lifestyle_environment` | Lifestyle & Physical Environment |
| 13 | `digital_presence` | Digital Presence & Wellbeing |
| 14 | `values_life_direction` | Values & Life Direction |

Materialization `createInitialTransformationDomains()` (:258–283): `isCustom=false`,
`isArchived=false`, `isActive=true`. Seeded at `SeedDataFactory.createInitialState`
(`PinSecurityAndBackupEngine.kt:1090`) and **re-seeded on migration if empty** (:499–500, :684–685).
Rendered in `GrowthScreen.kt` `TransformationStudioHubSection` (:1162+; "14-Axis Radar" :1355;
no code asserts `size == 14`). Sole other consumer: Becoming editor domain picker
(`BecomingStudioSection.kt:2274–2286`).

### B2. THE 16 — `WholeLifeDomainCatalog.DOMAINS` (`domain/WholeLifeDomainCatalog.kt:64–66`)

Count enforced `DOMAINS.size != 16` error (`WholeLifeDomainEngine.kt:142–144`):

| # | id | title | linkedGrowthHubId |
|---:|---|---|---|
| 1 | `wl_physical_vitality` | Physical Vitality & Fitness | `body` |
| 2 | `wl_sleep_recovery` | Sleep & Circadian Recovery | `domains` |
| 3 | `wl_nutrition_hydration` | Nutrition & Hydration | `life_atlas` |
| 4 | `wl_appearance_environment` | Appearance, Grooming & Environment | `life_atlas` |
| 5 | `wl_posture_ergonomics` | Posture & Ergonomics | `domains` |
| 6 | `wl_emotional_wellbeing` | Emotional Wellbeing & Regulation | `domains` (+`urge`) |
| 7 | `wl_communication` | Communication & Expression | `recall` (+`english_studio`) |
| 8 | `wl_relationships_family` | Relationships, Family & Trust | `lab` (+`personal_dev`) |
| 9 | `wl_career_craft` | Career, Deep Work & Craft | `roadmap` |
| 10 | `wl_money_ventures` | Money, Wealth Literacy & Ventures | `roadmap` (+`money`) |
| 11 | `wl_knowledge_stem` | Knowledge, Logic, Science & Critical Thinking | `recall` |
| 12 | `wl_digital_ai` | Digital Wellbeing & AI Literacy | `lab` (+`settings`) |
| 13 | `wl_habits_systems` | Habits & Life Systems | `systems` |
| 14 | `wl_creativity_content` | Creativity & Content Production | `exploration` (+`money`) |
| 15 | `wl_practical_admin` | Practical Life & Admin | `life_atlas` (+`toolkit`) |
| 16 | `wl_values_purpose` | Values, Purpose & Character | `virtues` |

Bridge: each spec's `linkedScorecardKeys` names 14-system keys (consumed at
`WholeLifeDomainEngine.kt:351`).

### B3. The PD 6 — `PersonalDevelopmentCurriculumCatalog.DOMAINS` (`domain/PersonalDevelopmentCurriculumCatalog.kt:37`)

`dom_psych` Self-Understanding & Human Psychology · `dom_social` Human Behaviour & Social
Dynamics · `dom_comm` Communication & Interpersonal Mastery · `dom_habits` Habits, Behaviour
Change & Self-Management · `dom_critical` Critical Thinking & Decision-Making · `dom_emotion`
Emotional Skills & Personal Wellbeing. **ID collision:** `dom_psych`/`dom_comm` are simultaneously
legacy confidence ids (B4).

### B4. The legacy 12 confidence domains

Constants `domain/Models.kt:2337–2348` (`dom_psych`, `dom_comm`, `dom_english`, `dom_fitness`,
`dom_appearance`, `dom_creativity`, `dom_safety`, `dom_identity`, `dom_money`, `dom_learning`,
`dom_career`, `dom_relationships`) + `AppState` Int fields `*DomainConfidence` (:1693–1704).
The 12 `Domain*` data classes (:2351–2492) are **dead** (no usages outside definitions).
Fields are **written** via `YouSanctuaryStudioEngine.updateLegacyDomConfidence` (:408–425),
chips in `YouDomainBridgeCard` (only `legacyDomIds.firstOrNull()` written while % averages mapped
ids — a known wart), read by Today chips (`TodayScreen.kt:393–409`).

### B5. Adjacent "domain" systems

NodeItem Pillars (`learn/build/body/mind/care`, user-creatable "New Pillar" — MindMap nodes, not
the 14/16/6), Life Atlas 12 realms (`LifeRealm`, `LifeAtlasModels.kt:16–27`, 120 blueprints).

## C. Per-domain anatomy today

- **The 14** (`TransformationDomain`, `Models.kt:1395–1418`): `id, key, name, icon, color, accentHex,
  vision, desiredOutcome, whyItMatters, baseline, goalIds, habitIds, skillIds, taskIds, timeBlockIds,
  tags, notes, isCustom, isArchived, isActive`, timestamps. `DomainBaseline` (:1378–1392):
  `status="not_measured"`, metric label, current/target values, **`currentScore=5`, `targetScore=8`
  even when unmeasured** (fake-default risk: flows into portfolio averages,
  `GrowthScienceEngine.kt:252–253`). No embedded lessons/exercises. Edit dialog
  `GrowthScreen.kt:1866–1971`; per-domain actions (schedule block, journal link, extract lesson,
  track target, Becoming conversion) :1739–1802. `TransformationCycle` (:1520–1534) bundles 1–4 domains
  (copy says 1–4; validation only rejects empty).
- **Whole-Life 16** (`WholeLifeDomainSpec`, `WholeLifeDomainCatalog.kt:38–57`): per domain
  **2 competencies, 2 lessons, 1 scenario-check exercise** (single MCQ). UI
  `WholeLifeDomainsSection.kt` (pillar filters, lessons Mark Done/Save to Recall, scenario check,
  Log Rep/Schedule).
- **PD 6** (`LearningDomainSpec`, `Models.kt:2092–2107`): 4 competencies/domain; 1 pathway/domain,
  3 stages, 3 modules/domain (18 total), 8 lessons/domain (48 total), ~2 exercises/lesson;
  12 scenarios (2/domain, `PersonalDevelopmentScenariosCatalog.kt`); deterministic assessment
  engine (`PersonalDevelopmentAssessmentEngine.kt`); curriculum integrity validator (catalog :3448+).
- **Legacy 12:** confidence Int only; no content.

## D. Progress / evidence model

- **Whole-Life:** `WholeLifeProgressState` (`Models.kt:1717–1724`) in `AppState.wholeLifeProgress`.
  `sanitizeState` **drops any id not in the compile-time catalog** (`WholeLifeDomainEngine.kt:84–86,
  109, 130–134`) — user-module progress would be silently deleted if reused naively. Logs capped 500,
  counts coerced 0–1000. Readiness index (`computeDomainReadiness` :345–694): baseline only from
  *measured* linked 14-scorecards (unmeasured → `null`, never placeholder 5.0 — the honest pattern).
- **PD ecosystem:** `LearningEcosystemState` (`Models.kt:2495–2514`) in `AppState.learningEcosystem`;
  sanitize replaces/drops unknown ids; competency evidence stages
  `Not enough evidence yet | Explored | Practised | Applied | Consistent`
  (`PersonalDevelopmentEcosystemEngine.kt:1022–1039`); private reflections never scored.
- **The 14:** progress lives in `baseline`; `measured|reassessed` increments `assessmentCount`
  (`SanctuaryViewModelGrowth.kt:431–469`). Inconsistency: GrowthScience counts only `"measured"`.
- **Growth Evidence** (`YouSanctuaryStudioEngine.buildGrowthEvidenceSummary` :827–993): 4 separated
  types (`SELF_REPORTED_GROWTH`, `OBSERVED_PATTERN`, `PRACTICED_ABILITY`,
  `DEMONSTRATED_CAPABILITY`, :168–189) from self-report bridge, Understand observations,
  workouts + WL practical logs, completed WL exercises + roadmap goals. Persisted dismissals/
  corrections/source-refs in `you_evidence_v1` blob. `registerEvidenceSourceRef` (:995–1001) has
  **no production caller**; Becoming logs are **not** fed into the summary.

## E. Becoming pathways (user-created precedent)

`BecomingPathway` (`Models.kt:1787–1838`): free-text `domainKey`/`domainName`, `meaningFocus`
enum-as-string, direction/values/boundary notes, `status=active|paused|archived`, ten `linked*Ids`
lists, `practices` (minimum/standard/stretch actions, WOOP, weekly target), revisions (cap 25),
turning points (cap 40). `BecomingEngine.createPathway` (:582–657): auto-links matching
`connectedDomains` entry by key/name equality; **no count cap, no duplicate check, no length cap on
`domainName`**; soft warning at ≥4 active. Lifecycle: edit (revision snapshot), pause/archive,
compassionate reset (history kept), delete **unlinks but never deletes linked goals/tasks/habits**
(`deletePathwayAndCleanLinks` :800–843) — the non-destructive precedent. **No duplicate/clone exists.**
UI: "New Pathway" in `GrowthHub.STUDIO` (`BecomingStudioSection.kt:193–203`); picker shows
`domainOptions.take(8)` of the 14 + "Other" (`domainKey="custom"`) + "Not sure" (`"exploring"`).
5 starter templates `DIRECTION_TEMPLATES` (`BecomingEngine.kt:379–451`).

## F. Integration seams & misroutes

- **GrowthHub taxonomy:** 14-hub enum (`SanctuaryViewModel.kt:209–224`); owner mapping
  `TodayNavigationEngine.resolveGrowthHubMeta` (:276–375) — `studio→YOU`, `domains→YOU`,
  `systems/roadmap→PLAN`, `recall/library/exploration/things_learned/mindmap→LEARN`, etc.
- **Misroute (existing defect):** You→Develop "Whole-Life Domains" row and GlobalSearch
  `OPEN_WHOLE_LIFE_DOMAIN` navigate `GrowthHub.DOMAINS`, but Whole-Life UI lives under
  `GrowthHub.STUDIO` (`GrowthScreen.kt:1808–1812`) — users land on the Pillars hub. Recorded for
  the integration matrix; fix belongs to a dedicated task (see board EXT-INT-02).
- **CrossSpace:** `LEARN_PATH_DOMAIN` resolves only PD/WL ids; **no resolver for the 14, Becoming,
  or user modules** (`CrossSpaceIntegrationEngine.kt:243–262`).
- **Cross-space Plan seams exist per system:** WL schedule block, Becoming schedule
  (`linkedEntityType="becoming"`), PD practice block, 14-domain schedule, Care→Plan task.
- **GlobalSearch indexes** PD domains/lessons/scenarios + WL domains only — not the 14, not
  Becoming, not WL lessons/exercises, not user modules.
- **AI gateway:** `contextPool` (`AiGatewayEngine.kt:613–710`) offers only learnedItems/planning/
  journal/recordings/finance/people — **no domain progress of any catalog is ever AI-visible today**.
  `learning_notes` has no per-record consent (journal does).

## G. Storage / schema / backup

- Room **v5 single-blob vault**: whole `AppState` = one encrypted JSON blob
  (`StateVaultEntity.fullStateJson`); other entities are derived projections.
- New-feature pattern: optional nullable `AppState` fields with defaults ("Room stays v5",
  `Models.kt:1661–1691`). `SanctuaryJson` `ignoreUnknownKeys=true` — old backups load with defaults;
  newer fields silently dropped by older builds.
- Any new `AppState` field is **automatically included in encrypted backup** (export = whole
  sanitized state; only PIN/lock stripped). Inventory counts exist for some subsystems
  (`becomingPathwaysCount`) but not WL/PD/14.
- Migration reseeding hazard: empty `connectedDomains` ⇒ the 14 are recreated
  (`PinSecurityAndBackupEngine.kt:684–685`); Studio UI also fabricates them in-memory when absent.

## H. "Add your own" capabilities today (precedents)

- NodeItem Pillars: user-creatable (`isCustom=true`) — MindMap nodes only.
- The 14: `isCustom/isArchived` fields exist but **no create/delete/archive UI or VM function**.
- Goals/habits beyond catalog: free-form `domainId` strings on goals/targets; NodeItem skills under
  any pillar.
- Becoming: fully user-created pathways (unlimited; soft ≥4 warning).
- Life Atlas trackers: unlimited custom items with create/edit modal — closest editor precedent.
- Care routines & Courses: custom (`isCustom=true` / user modules+lessons).

## I. Gaps / risks for a Development Module system

1. **Four competing ontologies** (14 scorecard / 16 WL / 6 PD / 12 legacy confidence) + Pillars +
   Life Atlas realms, with colliding ids (`dom_psych`, `dom_comm`). New namespace must be fresh
   (`devmod_`) with explicit mappings; do not reuse sanitizers that drop unknown ids.
2. **Compile-time catalogs** with exact-count validators; user modules cannot live in them.
3. **Reseeding hazard** for the 14 (migration + in-memory fabrication) — new modules must not use
   `connectedDomains`.
4. **Fake-default risk** (14's 5/8 defaults) — modules must follow WL's explicit-`null` honesty.
5. **Every seam enumerates hardcoded catalogs:** search, cross-space, AI pool, bridge maps, Today
   chips. Each needs an explicit enumeration/consent decision.
6. **Evidence mismatch:** module activity must be explicitly bridged into Growth Evidence types;
   `registerEvidenceSourceRef` exists but is unused in production.
7. **Lifecycle gaps:** no clone anywhere; Becoming delete-unlinks-never-deletes is the precedent;
   sanitize-drop is current "retirement" (silent loss) — must not repeat.
8. **IA/label drift** (`GrowthHub.DOMAINS` = Pillars; Studio card titled 16 over a 14 list;
   cycle copy 1–4 vs any-non-empty validation) — new You→Develop surface must not inherit it.
9. **Caps undefined for user content** (Becoming `domainName` uncapped) — adopt explicit caps
   from WL/PD precedents (500 logs / 300 records / 40 turning points).
10. **Privacy/export:** whole-state backup includes free-text reflections; AI `learning_notes`
    lacks per-record consent — module notes need explicit classification before any AI pool use.
