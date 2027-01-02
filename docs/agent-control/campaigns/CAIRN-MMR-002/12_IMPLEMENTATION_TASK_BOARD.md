# Implementation Task Board — Extension Platform × PDM Amendment (2026-12-29)

Dependency-ordered, small complete tasks. No task starts until its dependencies are
`VERIFIED` in CI. Field order per amendment §5: **What / Why / Exists / Files / Preserve /
Behavior / Data / Security / Performance / Tests / Rollback / Deps**.
Specs: `sessions/H/H_UNIVERSAL_EXTENSION_PLATFORM_SPEC.md` (H), `sessions/I/I_PDM_ECOSYSTEM_SPEC.md` (I).

---

## Wave 0 — Quick correctness (independent, land first)

### EXT-T1 — HostCompatibilityProfile from BuildConfig + range semantics
- **What:** Generate the V1 host profile from `BuildConfig.VERSION_NAME/VERSION_CODE`; honor `pluginApiSemverRange` as a range instead of exact equality.
- **Why:** Gating compares against frozen `3.5.0/36` while app is `3.6.0/37` (H audit §B.1).
- **Exists:** `HostCompatibilityProfile` defaults `PluginSchemaAndProfile.kt:90–138`; validator equality check :1366; VM uses defaults `SanctuaryViewModel.kt:609`.
- **Files:** `plugins/PluginSchemaAndProfile.kt`, `ui/SanctuaryViewModel.kt` (profile construction), tests.
- **Preserve:** All currently-valid manifests remain valid; invalid remain invalid (range `>=1.0.0 <2.0.0` with host api 1 unchanged in effect).
- **Behavior:** `min/maxHostVersionCode` evaluated against real build; draft `contextVersion` stamps real version.
- **Data:** None. **Security:** Compatibility gate becomes truthful (no widening: range stays `<2.0.0`).
- **Performance:** None (startup constant).
- **Tests:** Unit: profile equals BuildConfig; boundary cases 35/36/37/38; semver range cases. Existing `PluginPlatformContractTest` green.
- **Rollback:** Revert commit (pure code).
- **Deps:** None.

### EXT-INT-01 — Fix Whole-Life deep-link misroute (independent bugfix)
- **What:** `OPEN_WHOLE_LIFE_DOMAIN` + You→Develop "Whole-Life Domains" navigate `GrowthHub.STUDIO` (where WL UI lives) instead of `GrowthHub.DOMAINS` (Pillars).
- **Why:** Recorded defect in I audit §F; users land on wrong hub.
- **Exists:** `MainActivity.kt:1212–1215`; `YouSectionViews.kt:473–480`; WL UI at `GrowthScreen.kt:1808–1812` under STUDIO.
- **Files:** `MainActivity.kt`, `ui/screens/YouSectionViews.kt`, search/navigation tests.
- **Preserve:** Pillars hub (`DOMAINS`) reachable as before via its own row; only the WL-targeted links change.
- **Behavior:** Deep link/search/You row land on Whole-Life section with domain preselected.
- **Data:** None. **Security:** Route still through sanitizer/allowlist.
- **Performance:** None.
- **Tests:** Unit (action→hub mapping) + instrumentation matrix case.
- **Rollback:** Revert.
- **Deps:** None.

## Wave 1 — Platform contract core

### EXT-T2 — V2 validator hardening (formatVersion + monotonic versionCode)
- **What:** Validate `formatVersion == 2`; reject `installOrUpdate` downgrades (lower `versionCode`) with guidance to use rollback.
- **Why:** Silent downgrades + unvalidated format field (H §B.2/§G.3).
- **Exists:** `PluginWorkspaceV2Engine.kt:244` validator (no format check), `installOrUpdate` :1858, rollback :1970.
- **Files:** `plugins/PluginWorkspaceV2Engine.kt`, `PluginPlatformV2AndWorkflowTest.kt`.
- **Preserve:** All valid v2 packages; rollback snapshot semantics.
- **Behavior:** Downgrade attempt → staging error `VERSION_DOWNGRADE_BLOCKED` with rollback instruction.
- **Data:** Rollback snapshot retention becomes load-bearing — stop deleting after successful rollback? **No:** keep current delete-after-use in this task; multi-gen is EXT-T5.
- **Security:** Prevents rollback attacks via re-imported older packages.
- **Performance:** None.
- **Tests:** Downgrade rejected; equal-version reinstall allowed; formatVersion 1/3/missing rejected; existing suite green.
- **Rollback:** Revert.
- **Deps:** None (parallel with EXT-T1).

### EXT-T3 — Unified capability vocabulary + mapping broker
- **What:** Canonical `cairn.*` capability ids (from V2 set + needed V1 additions), mapping tables V1(15)/Cxext(8)→canonical, broker checks canonical grants internally.
- **Why:** Three vocabularies, `plugin.storage` ×3 semantics (H §B.5).
- **Exists:** V1 `PluginCapability`+broker (`PluginSchemaAndProfile.kt:304–457`); V2 broker (`PluginWorkspaceV2Engine.kt:39–107`); Cxext grants (`CxextPlatformEngine.kt:84–94`).
- **Files:** new `plugins/ExtensionCapabilityRegistry.kt` (kept package for R8), adapters in the three brokers, tests.
- **Preserve:** Every currently-grantable capability remains grantable under its legacy id at the legacy surface; denylists verbatim.
- **Behavior:** Internally one grant set per extension; legacy surfaces translate at the boundary.
- **Data:** Registry records gain canonical grant list additively (old fields kept).
- **Security:** Deny-by-default; unknown id ⇒ deny (both brokers already do this — tests lock it).
- **Performance:** Map lookups only.
- **Tests:** Mapping completeness (every legacy id maps or is explicitly unmapped-denied); revocation matrix per legacy surface.
- **Rollback:** Revert (additive registry data ignored by old code? No — registry schema additive with defaults; revert safe while dual-run).
- **Deps:** None (parallel Wave 1).

### EXT-T4 — Extension Format v3 models + validator
- **What:** `formatVersion=3` package model (V2 shape + V1 rigor: per-file checksums for multi-file packages retained as optional `files{}` mode? — **single-file JSON canonical**, hash field verified), quotas, graph/workflow validation, placement ids, dependency/conflict fields, `stateTier`.
- **Why:** Convergence target D-EXT-1; nothing else can build until the format exists.
- **Exists:** V2 models/validator to evolve; V1 validator rules to port (`PluginSchemaAndProfile.kt:1207–1700`).
- **Files:** new `plugins/ExtensionPlatformV3Models.kt`, `plugins/ExtensionPlatformV3Validator.kt` (kept packages), unit tests.
- **Preserve:** V1/V2/Cxext formats untouched.
- **Behavior:** Pure validation only (no install path yet): `validate(package): Report` with stable error codes (reuse `PluginValidationErrorCatalog`).
- **Data:** None persisted. **Security:** Full denylist/content/archive rules ported; URL-in-text rule scoped to *code-like* fields (fixing V2's benign-text false positives) — documented decision.
- **Performance:** Validation of max-size package < 50 ms on JVM tests (budget asserted loosely, measured in EXT-T12 on device).
- **Tests:** Valid minimal package; each denial class (traversal-ish ids, forbidden caps, over-quota, cyclic workflow, hash mismatch, dependency cycle); golden fixtures.
- **Rollback:** Delete new files (unused).
- **Deps:** EXT-T3 (capability ids).

### EXT-T5 — v3 store + lifecycle (transactional, multi-gen rollback, quarantine parity)
- **What:** `cairn_extensions_v3/` store: staged install (validate→preview→approve→smoke-test→activate), update with monotonic guard, **3-generation rollback retention**, auto-quarantine at 3 runtime failures, orphaned-data preserve/export/relink, per-extension diagnostics record.
- **Why:** D-EXT-6/9/11; V2 lifecycle is single-deep + silent downgrade + no quarantine.
- **Exists:** V1 `PluginLifecycleManager` + `IsolatedPluginStore` patterns; V2 store to supersede.
- **Files:** new `plugins/ExtensionPlatformV3Store.kt`, VM surface `ui/SanctuaryViewModelExtensionsV3.kt`.
- **Preserve:** V1/V2 stores untouched; canonical records only via approval queue (reuse `PendingPluginCairnAction` execution).
- **Behavior:** Full lifecycle state machine mirrors V1 states + failure counting.
- **Data:** New directory only; no Room change. **Security:** Registry-pinned hashes; load-time re-validation; sanitize grants on activate.
- **Performance:** Single-thread IO dispatcher pattern retained; aggregate install cap (D-EXT-9) enforced at staging.
- **Tests:** Lifecycle transition matrix; rollback across 3 generations; quarantine/recovery; orphan preserve→relink; downgrade blocked.
- **Rollback:** Feature-flag unused (Hub still V2-first); delete store dir in dev only.
- **Deps:** EXT-T4.

## Wave 2 — Migration & discovery surface

### EXT-T6 — Importers: V1 ZIP / S2 → v3 (+ bundled samples)
- **What:** Converters V1 `.bloomplugin` + S2 → v3 with documented field mapping table (lossy cases enumerated); bundled sample plugins converted and shipped as v3 fixtures.
- **Why:** D-EXT-2 dual-run needs a bridge; samples are the regression corpus.
- **Exists:** `S2PluginPackageNormalizer`; V1 importer/validator; `assets/sample_plugins/` (4 packages).
- **Files:** `plugins/ExtensionPlatformV3Importers.kt`, asset fixtures, tests.
- **Preserve:** Original packages byte-untouched; conversion produces new staged package for user approval.
- **Behavior:** Import → staged v3 preview with mapping notes/warnings; user approves activation.
- **Data:** Converted state preserved via orphan-relink flow where schemas align; unalignable collections exported as JSON alongside.
- **Security:** Full v3 validation of converted output (conversion never bypasses validator).
- **Performance:** Conversion of max package < 1 s (test-bounded).
- **Tests:** Each bundled sample converts + validates + smoke-renders (Robolectric); lossy-mapping fixtures assert warnings.
- **Rollback:** Remove importer; originals unaffected.
- **Deps:** EXT-T4, EXT-T5.

### EXT-T7 — Unified placements/slots registry + Plugin Hub v4 (Manager)
- **What:** One placement registry merging V1 slot ids + V2 placements (v3 uses slot ids with V2 placement kinds as aliases); aggregate per-surface budgets incl. V2 `today_card`; Hub v4: Installed / Built-in / Templates / Triggers / Permissions tabs (existing IA preserved) + per-extension detail (capabilities w/ revoke, budgets, diagnostics, export, retention-aware remove).
- **Why:** D-EXT-9; Manager UX per amendment §1.7; V1 manager is currently a removed-placeholder.
- **Exists:** `PluginHubV3Screen`, slot budgets `PluginHostContributionsEngine.kt:51–66`, `BoundIsolatedHostSlotSection`.
- **Files:** `plugins/ExtensionPlacementRegistry.kt`, `ui/screens/studio/PluginHubV4Screen.kt` (or evolve V3 screen), `MainActivity.kt` wiring (routes unchanged), `TodayScreen.kt` slot bindings.
- **Preserve:** Route ids; existing V1/V2 entries shown in Hub during dual-run.
- **Data:** None new. **Security:** Revoke = broker re-check on next render/action (immediate effect).
- **Performance:** Render budgets asserted in EXT-T12; lazy activation (inactive ⇒ no render work).
- **Tests:** Budget clipping parity (V1 numbers); revoke takes effect without restart; Hub navigation instrumentation.
- **Rollback:** Hub v3 screen retained behind existing route until v4 verified.
- **Deps:** EXT-T3, EXT-T5.

### EXT-T10 — Backup/restore inclusion for extension stores *(sequenced early: safety)*
- **What:** Encrypted backup export includes extension packages+state (v1/v2/v3 dirs + cxext vault state already included); restore re-stages + re-validates, never auto-activates; Hub warns until shipped.
- **Why:** D-EXT-10; today reinstall loses everything (H §C.5).
- **Exists:** `BackupEngine.createExportPayload/sanitizePortableState` (`PinSecurityAndBackupEngine.kt:290–324`); export cap 25 MB — extensions must fit or be selectively excluded with a loud warning (design point in task).
- **Files:** `domain/PinSecurityAndBackupEngine.kt` (export/import), Hub warning copy, tests.
- **Preserve:** Existing backup format readable by older builds (additive keys; `ignoreUnknownKeys`).
- **Data:** Additive payload section. **Security:** Restored packages validated before activation; hashes re-verified.
- **Performance:** Export size dominated by state; quota caps bound it (≤ aggregate ceilings).
- **Tests:** Round-trip: install→backup→wipe→restore→re-validate→activate; hostile restored package rejected; oversize handling.
- **Rollback:** Additive section ignored by old builds (but forward-compat warning needed in release notes).
- **Deps:** EXT-T5 (v3), can include v1/v2 dirs independently earlier.

## Wave 3 — Creation experiences

### EXT-T8 — Plugin Studio v4 builder vertical slice
- **What:** Guided creation on v3: category/template or blank → describe → capabilities/placements → screens/collections/workflows (host blocks) → permissions review → in-app preview (sandbox instance) → validate (full report) → draft → staged install. Studio V3 canvas compiles to v3; Visual Builder flow remains for V1 legacy.
- **Why:** Amendment §1.4; existing editors target divergent formats.
- **Exists:** `StudioBlueprintEngine` (templates, undo, V2 conversion), `PluginVisualBuilderEngine` (10-gate pre-export), `PluginDraftImporter` (AI drafts, force-stamped).
- **Files:** `plugins/studio/StudioBlueprintEngine.kt` (v3 target), new builder screens under `ui/screens/studio/`, VM surface.
- **Preserve:** Existing drafts/projects load (converters); AI drafts never auto-install (D-EXT-13).
- **Data:** Drafts in extension drafts area. **Security:** Same validator gates preview/install; AI-draft provenance stamped.
- **Performance:** Preview renders sandbox instance only; editor ops bounded (existing caps).
- **Tests:** Template→build→preview→install→run a workflow end-to-end (instrumentation); draft round-trip.
- **Rollback:** Builder hidden behind existing Studio entry until verified.
- **Deps:** EXT-T4, EXT-T7.

### PDM-T1 — Development Module contract (validator profile on v3)
- **What:** `development_module` kind profile: `devmod_` namespace, structure/activity/evidence schema + caps (I-spec §2), DAG validation for prerequisites, evidence-tier mapping table, sanitizer that surfaces (never silently drops) unknown refs.
- **Why:** Amendment Part 2 definition; audit §I gaps 1/2/4/9.
- **Exists:** PD/WL spec shapes to mirror (`WholeLifeDomainSpec`, `LearningDomainSpec`); V1 graph validation patterns.
- **Files:** `plugins/DevelopmentModuleContract.kt` (+ validator/tests). Kept package.
- **Preserve:** The 14/WL/PD/legacy catalogs byte-untouched; no engine changes.
- **Behavior:** Validation-only (profile over v3 validator).
- **Data:** None persisted. **Security:** Module caps + private-by-default classification enforced in validator.
- **Performance:** None.
- **Tests:** Valid minimal module; cap violations; cyclic prerequisites; `devmod_` namespace enforcement; fake-default regression (unassessed ⇒ absent).
- **Rollback:** Delete new files.
- **Deps:** EXT-T4.

### PDM-T2 — You → Develop module home + creation flow
- **Progress (2026-12-30, commit `392d76d`):** First vertical slice LANDED and emulator-instrumentation GREEN: Develop section gains an additive `you_dev_modules` card (`DevelopmentModulesSection.kt`) listing v3 `development_module` packages from `ExtensionPlatformV3Store` with status + pause/resume, a template picker (5 I-spec §3 templates via `DevelopmentModuleFactory`) that validates through `DevelopmentModuleContract` before staged install, and a manifest-driven detail dialog. NOT yet done: full 8-step guided flow, edit/duplicate/reorder/pin/hide/archive/restore/export/delete-with-consequences, privacy/classification steps, instrumentation create-flow test (Robolectric card/controller coverage added in follow-up).
- **Progress (2026-12-31, local uncommitted on top of `b2bd803`):** Lifecycle actions added to the controller + detail Manage section: pin/unpin, hide/unhide, archive/restore (archives pauses; restore stays paused), move up/down, rename-in-place (versionCode bump, rollback snapshot, progress preserved), duplicate (fresh id/state, privacy flags reset), strict JSON export (verified through `parseAndValidateImportJson`), delete-with-consequences (module + private state only; canonical records stay untouched and are unlinked only). Layout flags live in module-owned runtime variables (`module_pinned/hidden/archived/order`). Robolectric tests cover persistence across controller recreate and scoped delete. Creation dialog is now a two-step configure → manifest preview (structure/activity counts, requested capabilities, private/off-by-default note) before staged install. Local syntax/static/inventory pass; CI pending. Still missing from this task: full 8-step guided flow (structure/activity/tracking authoring), structure/activity editing UI, privacy-classification step, instrumentation create-flow.
- **Progress (2027-01-01, VERIFIED green on `5943ac0`):** Structure/activity authoring UI landed in the 8-step wizard (`a0474c1`): `DevelopmentModuleFactory.defaultContent` seeds editable structure/activity lists from the selected template; `BuilderConfig.customSkills/customMilestones/customLessons/customExercises/customScenarios/customAssessments/customRoutines` flow into the validated package; removing a skill filters stale skill references out of template subdomains and milestone requirements so the package still passes `DevelopmentModuleContract`. Step 2 edits/removes/adds skills + milestones; Step 3 edits/removes/adds lessons, exercises, scenarios, self-assessments and practice routines; review/create preview reflects the edited lists. Device instrumentation create-flow test landed (`DevelopmentModuleUiInstrumentationTest#wizardCreatesModuleAndPersistsValidPackage`), driving the real wizard against the real v3 store and validating the persisted package; API-31 emulator passed **87/87** on `5943ac0` with Bug Log **`CLEAN` / `Total Unique Findings: 0`**. Added `DevelopmentModuleBuilderAuthoringRobolectricTest` + factory `defaultContent`/override/toggle tests. CI on `5943ac0`: Repository Checks `53150418720` ✅, Native APK `53150418998` ✅, Visual QA `53150418665` ✅ (JVM unit+lint `164588118428`, VQA+chaos `164589933513`, emulator `164589933532`, quality gate `164594166826`). Local gates: 450 Kotlin files / 0 syntax traps, 0 static violations (274 main/158 unit/18 androidTest), 1419 unit `@Test` + 87 androidTest `@Test`.
- **What:** Develop section gains module list (reorder/pin/hide/pause) + "Add Development Module" guided flow (template/blank/duplicate → configure identity/structure/activities/tracking/privacy → preview → create). Edit/duplicate/archive/restore/export/delete-with-consequences.
- **Why:** Amendment §2.4/§2.7; Develop is currently links-only.
- **Exists:** `YouSectionViews.kt:448–552` Develop surface; Studio builder (EXT-T8) as authoring engine; Becoming lifecycle copy precedents.
- **Files:** `ui/screens/YouSectionViews.kt` (Develop additions), new module screens in `ui/screens/studio/`, `SanctuaryViewModelExtensionsV3` surfaces.
- **Preserve:** Existing Develop rows byte-identical above the new section; Becoming untouched.
- **Behavior:** Creation via staged install (platform lifecycle); lifecycle actions per I-spec §3.
- **Data:** Module package+state in extension store; canonical links by id only.
- **Security:** Privacy classification defaults private; AI off until granted (PDM-T4 scope).
- **Performance:** Module list lazy; inactive modules render nothing.
- **Tests:** Create-from-template and from-blank instrumentation; reorder/pin/hide/archive/restore persist across recreate; delete unlinks-not-deletes canonical records.
- **Rollback:** Develop additions revert cleanly (links-only surface restored).
- **Deps:** PDM-T1, EXT-T7, EXT-T8.

### PDM-T3 — Module rendering (landing/dashboard/progress from manifest)
- **Progress (2026-12-30, commit `392d76d`):** First slice LANDED: the module detail dialog renders identity, visibility/state/count badges, subdomains→skills, skills (with descriptions), milestones (resolved required-skill names + evidence counts), and prerequisites directly from the `developmentModule` manifest block. NOT yet done: host-block screen runner, lesson/exercise/scenario/assessment players, practice logging, progress/evidence charts, dark/font-scale dedicated verification.
- **Progress (2026-12-31, commits `b9449bc`, `11d7133`, test-race fix `b2bd803`):** Activity schema + contract caps/rules + Public Speaking Studio showcase (8 lessons, 4 exercises, 2 scenarios, self-assessment, practice routine) and manifest-driven players: lesson done toggles, choice/numeric/checklist/reflection exercises, scenario quality feedback, 1–5 assessment scales, practice reps logging — all persisted in namespaced module runtime state. Robolectric covers showcase creation + progress round-trip; pause-label race fixed in `b2bd803` (await controller UI state, EL-090). Progress summary added locally: `DevelopmentModuleProgress.summarize` counts only declared activities (lessons done, saved reflections, completed assessments, practice reps) and renders a Progress card in the detail dialog; covered by `DevelopmentModuleProgressSummaryTest`. NOT yet done: dedicated landing/section screens (still one dialog surface), evidence-by-tier views, dark/font-scale instrumentation pass.
- **Progress (2027-01-01, evidence tiers + dark/font-scale device pass — VERIFIED green on `5943ac0`):** Added honest evidence-by-tier view (`DevelopmentModuleProgress.evidenceTiers` → `DevelopmentModuleEvidenceTiers`): completed lessons count only as **Exposure**, saved reflections + logged practice/practice reps as **Practice**, completed self-assessments as **Proficiency**, and **Mastery** stays `0` (never inferred from passive activity). The module Progress card renders `Evidence by tier` badges + explanatory copy; stale/unknown variables and practice logs without declared routines never inflate any tier. Covered by `DevelopmentModuleProgressSummaryTest#evidenceTiersSeparateExposurePracticeProficiencyAndNeverInferMastery` and Robolectric detail-dialog assertions. Added device pass `DevelopmentModuleUiInstrumentationTest#moduleCardAndDetailRenderInDarkModeAtLargeFontScale` (dark theme + 150% font scale renders card, detail and evidence tiers on API-31; 87/87 total, Bug Log `CLEAN`). Also fixed N-BUG-59/EL-097: `rememberDevelopmentModulesController` resolved `context.filesDir` on the main thread during composition, which surfaced as a HIGH StrictMode `DiskReadViolation` in the new instrumentation test; now derives the CE files path from `applicationInfo.dataDir` without a main-thread disk stat. At this point the remaining PDM-T3 gap was a dedicated landing/section surface and reduced-motion instrumentation.
- **Progress (2027-01-01, dedicated landing/section screens — VERIFIED green on `e028282`):** Added `DevelopmentModuleScreens.kt` with a dedicated full-screen `DevelopmentModuleScreen`: the landing overview renders badges, pending approvals, next step, progress counts and manifest-derived section destinations; section screens cover Structure, Lessons, Exercises, Scenarios, Self-Assessment, Practice, Progress & evidence, Links and Manage with `Back to overview`, a persistent Done header and Pause/Resume footer. Existing player cards are reused; state remains in module runtime variables and canonical writes stay approval-proposed. `DevelopmentModulesCard` now opens the dedicated screen instead of the monolithic detail dialog (old `DevelopmentModuleDetailDialog` removed). Controller `updateVariables` is serialized with a `Mutex` so rapid lesson/reflection/practice saves cannot drop each other's read-modify-write. Robolectric pending/linked test now navigates Links → Back to overview → Progress & evidence and still asserts the evidence sync callback. Instrumentation: dark/150%-font-scale test now routes from the landing into Progress & evidence; new `dedicatedScreensCompleteLessonExerciseAndPracticeUnderReducedMotion` completes a lesson, saves a reflection, logs practice and verifies Exposure 1 / Practice 2 / Mastery 0 under reduced motion. On `e028282`: Repository Checks `53157125034` ✅, Native APK `53157124960` ✅, Visual QA `53157124942` ✅ (JVM unit+lint `164609157798`, VQA+chaos `164610862961`, API-31 emulator `164610864183` **88/88 PASS**, Bug Log **`CLEAN` / `Total Unique Findings: 0`**, quality gate `164614387749`). Local gates: 451 Kotlin files / 0 syntax traps, 0 static violations (275 main / 158 unit / 18 androidTest), 1419 unit `@Test` + 88 androidTest `@Test`.
- **What:** Composed module screens: landing (overview), section screens, lesson/exercise/scenario/assessment players, practice logging, progress/evidence views — all from host block types per manifest.
- **Why:** Amendment §2.5 (genuinely independent experience, shared design system); I-spec §5.
- **CI status (2027-01-01):** **VERIFIED green on `e028282`** (Repository Checks, Native APK, Visual QA all success; API-31 emulator **88/88 PASS**, Bug Log **`CLEAN` / `Total Unique Findings: 0`**). PDM-T3 is complete: dedicated landing + section screens, manifest-driven lesson/exercise/scenario/assessment players, practice logging, progress summary, evidence-by-tier view, dark/150%-font-scale pass and reduced-motion completion flow are all covered.
- **Exists:** WL section UI, PD lesson/scenario players, V2 runner screen patterns.
- **Files:** `ui/screens/studio/DevelopmentModuleScreens.kt`, runner reuse from V2/V3 screens.
- **Preserve:** Catalog UIs (WL/PD/Studio) untouched.
- **Behavior:** Manifest-driven composition; state read/write via module collections + evidence refs.
- **Data:** Module state only (+ approval-proposed canonical records).
- **Security:** Evidence refs typed; no direct host writes.
- **Performance:** Lazy sections; renders within platform budgets (EXT-T12 measures).
- **Tests:** Representative module screens render + complete a lesson/exercise/practice log (instrumentation); dark/font-scale/reduced-motion passes.
- **Rollback:** Screens unreachable without PDM-T2 entries.
- **Deps:** PDM-T1, EXT-T7.

## Wave 4 — Integration & representative module

### PDM-T4 — Representative user-created module + cross-space integration
- **Progress (2026-12-31, local on top of `00f5a0f`):** Cross-space `DEV_MODULE` resolver slice added: `CrossSpaceTargetKind.DEV_MODULE` + `CrossSpaceDevelopmentModule` catalog projection in `CrossSpaceIntegrationEngine.resolveReference` (active/paused/hidden readable with honest badges, archived → `ARCHIVED_READABLE`, missing → `MISSING_UNAVAILABLE`, by-id only) with `CrossSpaceDevelopmentModuleResolutionTest`. Acceptance module builder content already exists as the Public Speaking Studio template (ordinary creation path, not a hidden fixture). Growth Evidence bridge added locally: `DevelopmentModuleEvidenceBridge` maps completed lessons and logged practice reps to typed `GrowthEvidenceSourceRef`s and applies them through `registerEvidenceSourceRef`; `buildGrowthEvidenceSummary` now resolves `development_module` source refs by installed-module ids (missing module stays readable as source-unavailable, never deletes evidence). Covered by `DevelopmentModuleEvidenceBridgeTest`. Opt-in Search added locally: `DevelopmentModuleSearchIndex` projects installed modules (manifest `searchIndexed=true` only, hidden excluded, archived only when archived results are requested, badges Active/Paused/Archived, progress notes never indexed), `GlobalSearchActionKind.OPEN_DEV_MODULE` routes to You → Develop, and `deepLinkFor` emits sanitized `plugin://devmod_<slug>/` links; `GlobalSearchOverlay` loads the catalog on IO. Covered by `DevelopmentModuleSearchIndexTest`. Home projection added locally: `DevelopmentModuleHomePinCard` (Today → HUBS) renders nothing when no module is pinned, otherwise shows pinned modules with lesson counts + a single concrete next action (`DevelopmentModuleProgress.nextActionLabel`, no streaks/scores), and routes to You → Develop; covered by `nextActionLabelPointsAtNextIncompleteStepWithoutScores`. Still missing: UI caller for the evidence bridge and Vault capture button in the exercise player. Acceptance unit/Robolectric skeleton added locally (`DevelopmentModuleAcceptanceTest`): ordinary template creation, progress + append-only assessment/practice history, evidence bridge, export → delete → canonical evidence still readable as source-missing → strict re-import under a fresh state. Canonical-links + approvals slice added locally: `DevelopmentModuleCanonicalLinks` resolves package `ref_*` and runtime `link_*` refs read-only across Plan task/time block, Learn resource, Vault note/tag/capture, Growth evidence, and scorecard key in a detail-dialog "Linked records" section; `DevelopmentModuleApprovals` builds proposals for routine → Plan time block, lesson → Learn "Save to Recall", and note → Vault capture, and commits canonical state only on explicit approval (duration coerced 5..480, deterministic action ids, done markers); host queue in `SanctuaryViewModelDevelopmentModules` verifies installed/enabled/granted capabilities and exposes approve/decline in the card and dialog; `validateCrossSpaceLinkCreation` now accepts the module catalog so `DEV_MODULE` links validate in both directions. Covered by `DevelopmentModuleCanonicalLinksTest`, `DevelopmentModuleApprovalsTest`, extended `CrossSpaceDevelopmentModuleResolutionTest`, and `DevelopmentModulesSectionRobolectricTest`.
- **Progress correction (2027-01-01, verified in tree `f1a2186`):** The prior note's "Still missing: UI caller for the evidence bridge and Vault capture button in the exercise player" is **stale** — both landed in `57283a3` and are wired in the current tree: the exercise player renders a "Propose Vault capture" / "Saved to Vault" control (`DevelopmentModuleActivityCards.kt:198-211`, routed through the approval queue), and the module detail dialog has a "Sync to Growth Evidence" button (`DevelopmentModulesSection.kt:1344`) calling `onRegisterEvidence` → `YouHubScreen.kt:342` → `SanctuaryViewModel.registerDevelopmentModuleEvidence`. The genuinely remaining PDM-T4 gaps are: (a) add-link entry points on the **non-module** Plan/Vault/Learn surfaces (the module-detail picker + `CrossSpaceEdgeStore` + VM helpers already exist), and (b) an instrumentation test for the cross-space add-link flow. Backup/restore inclusion of `cairn_cross_space_edges/` is shipped and green (`9048ae3`).
- **Progress (2027-01-01, first non-module surface = Plan; CI pending):** Shipped the reusable `CrossSpaceLinksPanel` (`ui/screens/studio/`) with incident-edge list + resolved endpoint titles, optional ≤160-char note, and a picker fed by new source-aware `CrossSpaceLinkCandidates.forSource(...)` (excludes self and endpoints already linked in **either** direction; module candidates via `fromDevelopmentModules`; catalog self-loads through `rememberCrossSpaceModuleCatalog()`). Wired a `Link2` toggle + `linksSection` slot into the Plan task card (`EditablePlanTaskCard` ← `planTasksAndRoutinesSection(appState)` ← `PlanHubScreen`), reusing the existing VM helpers — no new storage/navigation. Tests: +6 candidate JVM tests and +2 `CrossSpaceLinksPanelRobolectricTest` interaction tests; +5 edge-store tests already green in `4c335f5`; inventory 1413 `@Test`. **Plan slice VERIFIED green on `a91955e`:** `0e41561` first went red only at `:app:compileDebugUnitTestKotlin` from one test-only bad import (`assertDoesNotExist` is a member, N-BUG-55 / EL-095); the import fix is `a91955e`. On `a91955e` Repository Checks ✅, Visual QA ✅ (Android JVM unit + coverage + lint, API-31 emulator instrumentation, Visual QA exploration, quality gate), and Native APK ✅ on rerun attempt 2 after one unrelated English Studio tab-timing flake (N-BUG-56; the same 1413-test suite passed in the VQA lane and the rerun passed).
- **Progress (2027-01-01, Vault + Learn surfaces — VERIFIED green on `e4394e7`):** Reused the same panel in two more canonical detail surfaces — (1) **Vault** `CuratedResourceDetailDialog` (`ResearchDetailDialogs.kt`) with `sourceKind=curated_resource` + the raw `CuratedResourceRecord.id` (the Vault grid card's composite `vault_*` id was deliberately avoided so edges resolve to canonical ids); (2) **Learn** `LearnDomainDetailCard` expanded region (`LearnSectionViews.learnDomainsSection(appState, viewModel)` ← `LearnHubScreen`) with `sourceKind=learn_domain` + `domain.id`. Both reuse the existing VM edge helpers and the self-loading module catalog; no new storage/navigation. Added one JVM test pinning curated-resource self-exclusion/id alignment; inventory 1414 `@Test`. On `e4394e7`: Repository Checks ✅ (`53119523576`), Visual QA ✅ (`53119523569`), Native APK ✅ (`53119523582`), plus fast instrumentation-compile ✅.
- **Progress (2027-01-01, device add-link instrumentation test; CI pending):** Added `CrossSpaceLinksInstrumentationTest` (`androidTest`, 85 `@Test` total) driving the real Compose panel on an Android runtime against the real file-backed `CrossSpaceEdgeStore` (`cairn_cross_space_edges/edges.json`): open picker → pick injected module candidate → verify persisted endpoints on disk → resolved endpoint row → Remove → verify store deletion. Uses `createComposeRule()` + `SelfCareHeroNativeTheme` like `CairnPinAndHomeInstrumentationTest`. On `186900a`: Repository Checks ✅ (`53121902936`), Native APK ✅ (`53121902993`), fast instrumentation compile ✅, API-31 emulator instrumentation **85/85 PASS** including `CrossSpaceLinksInstrumentationTest#addLinkToModulePersistsToRealStoreAndRemoveDeletesIt`; Visual QA attempt 1 failed on three SystemUI-shade `WRONG_PACKAGE` viewport steps (N-BUG-58 / known EL-078 flake) and the API-triggered rerun attempt 2 passed. That Bug Log flagged 3 HIGH `STRICT_MODE` `app_defect` findings from the panel's non-suspend `onListEdges` and the test's inline `onRemoveEdge` (N-BUG-57 / EL-096). The fix (`5b42ea6`: suspend `onListEdges`/`onListCrossSpaceEdges`, `listCrossSpaceEdgesFor` on `pluginIoDispatcher`, IO-dispatched test callbacks) is **VERIFIED green**: Repository Checks `53124995078` ✅, Native APK `53124995115` ✅, Visual QA `53124995112` ✅; API-31 emulator job `164510477581` passed **85/85** with Bug Log **Status `CLEAN`, `Total Unique Findings: 0`** (the 3 StrictMode violations are gone), VQA Lab+chaos job `164510477532` ✅. **PDM-T4 cross-space + non-module link surfaces are complete and VERIFIED**; remaining board item in this area is PDM-T3 dedicated module landing/section screens (separate task).
- **What:** Build the acceptance module (I-spec §6, "Public Speaking Studio" from template) through the real builder; wire Plan (approval-proposed blocks/tasks), Learn (resource links + save-to-recall), Vault by-id refs, Home pin card, Search (opt-in), Growth Evidence bridge (`registerEvidenceSourceRef` production caller), CrossSpace `DEV_MODULE` resolver.
- **Why:** Amendment §2.6/§5.1 — functional, not a mockup.
- **Exists:** Approval queue executor (`SanctuaryViewModelPlatformV2.kt:387` patterns), evidence builder (`YouSanctuaryStudioEngine.kt:827–993`), search/cross-space engines.
- **Files:** module fixture + builder script (test), integration seams in `CrossSpaceIntegrationEngine.kt`, `GlobalSearchEngine.kt`, `YouSanctuaryStudioEngine.kt` (bridge only).
- **Preserve:** All existing derivations; 14-domain snapshot assertion in tests.
- **Data:** Canonical records created only via approvals; module data in extension state.
- **Security:** AI scope for modules only as classified (PDM-T5) — this task ships with AI **off**.
- **Performance:** Measured in EXT-T12.
- **Tests:** Full Session I acceptance list (create/persist/edit/duplicate/reorder/hide/archive/restore/export/links/privacy/14-preserved/history-accessible/no-silent-destruction) as instrumentation + unit.
- **Rollback:** Remove fixture module; bridge code inert without modules.
- **Deps:** PDM-T2, PDM-T3.

### EXT-T9 — Search/AI/Home integration for extensions & modules
- **What:** `cairn.read.development_modules` + `cairn.read.vault_resources` scoped capabilities; AI context items from classified module records only; opt-in search indexing for modules/extensions; Home `home.card` projection summaries for pinned modules.
- **Why:** Amendment §2.6 AI/search/Home integration with consent.
- **Exists:** `AiGatewayEngine` scopes/tasks/contextPool (:221–345, :613–710); projections pattern (H §D).
- **Files:** `domain/AiGatewayEngine.kt` (scope addition — protected-surface-adjacent, needs security-audit skill), `GlobalSearchEngine.kt`, Home slot binding.
- **Preserve:** All existing scope semantics; journal consent untouched; no task-type changes in v1.
- **Data:** None new stored. **Security:** Full security-audit skill pass; per-module grant; private classification excluded by construction (pool builder filter + test).
- **Performance:** Context caps unchanged (≤30 items style).
- **Tests:** Gateway suites extended: module records absent without grant, present-and-capped with grant, private notes never pooled; search opt-in behavior.
- **Rollback:** Remove scope (grants become unknown ⇒ denied by broker).
- **Deps:** EXT-T3, PDM-T4 (module records exist).

## Wave 5 — Hardening & native

### EXT-T11 — Honest-surface cleanup + diagnostics parity
- **What:** Enforce or prune Cxext decorative caps/ops (advertised 9 ops → implement or trim); V2 placement budgets parity with V1 slots; per-extension diagnostics (errors/budgets/lifecycle) in Hub for all kinds; V2 auto-quarantine parity.
- **Why:** Audit §G.7–9/12 — grantable-but-unimplemented surface is a security-UX defect.
- **Exists:** Cxext engine constants vs `evaluateRule`; Hub screens; V1 diagnostics fields.
- **Files:** `domain/CxextPlatformEngine.kt`, `plugins/PluginWorkspaceV2Engine.kt`, Hub screens.
- **Preserve:** Cxext state compatibility (sanitize continues); quarantined extensions recoverable.
- **Behavior:** Advertised == implemented; failures quarantine instead of toasts-only.
- **Data:** Diagnostics record additive. **Security:** Enforcement closes grant-without-effect ambiguity.
- **Performance:** Budget checks are O(1) counters.
- **Tests:** Cap enforcement tests (ops/state/reminders); quarantine-on-repeat-failure for V2/v3; diagnostics presence.
- **Rollback:** Per-subsystem reverts.
- **Deps:** EXT-T7.

### EXT-T12 — Adversarial, migration & performance regression gate
- **What:** Hostile/malformed corpus (manifests, ZIPs, drafts, module content), permission grant/deny/revoke matrix, crash-isolation (kill-loop plugin), upgrade/backup-restore matrix, multi-extension performance profiles (10 active extensions: startup, frame/render, memory, DB ops) with budgets from H-spec §6 enforced as tests/report gates.
- **Why:** Amendment §5.1/§5.2 mandatory acceptance; H §G gaps.
- **Exists:** SecurityHardening suites, chaos harness, performance suites (`PerformanceScalingAndResourceBudgetTest`).
- **Files:** test suites + chaos/CI wiring in `.github/workflows/native.yml`/`cairn-qa-emulator.yml`.
- **Preserve:** No production behavior change (tests/gates only).
- **Tests:** This task *is* the test task; budgets fail CI when exceeded (with device-profile caveats recorded honestly).
- **Rollback:** Gate wiring revert (tests remain).
- **Deps:** EXT-T8, PDM-T4, EXT-T10, EXT-T11.

### EXT-T13 — Native extension registry (build-time)
- **What:** Compile-time native feature descriptors: host-internal modules register capabilities the same broker way (e.g. one built-in converted as proof), shipped in AAB; documented Play-compliant delivery (no runtime code). Dynamic-feature modules only if a capability justifies split delivery.
- **Why:** Amendment §1.3B — richer native path without violating distribution policy.
- **Exists:** Single-module build; VM-extension-file pattern is today's de-facto modularity.
- **Files:** `plugins/NativeExtensionRegistry.kt`, one converted built-in capability, `build.gradle.kts` only if split justified (default: no).
- **Preserve:** Converted capability behavior identical; R8 keeps updated for new packages.
- **Behavior:** Native extensions appear in Hub as "Built-in" with same permission surface.
- **Data:** None. **Security:** No code loading; registry is compile-timedata.
- **Performance:** Lazy init of native modules on first capability call.
- **Tests:** Registry conformance (same broker tests as declarative kinds).
- **Rollback:** Descriptor removed; capability falls back to direct call.
- **Deps:** EXT-T3.

## Sequencing notes

- Wave 0 items are independent bugfixes and may land any time (EXT-T1 recommended first: it de-risks every manifest-gating discussion).
- EXT-T10 (backup) is deliberately sequenced before format retirements despite wave number.
- No legacy runtime deletion task exists until EXT-T6 + EXT-T10 + EXT-T12 are verified; a retirement task will be authored then with its own migration evidence.
- Suggested order differs from amendment §5 sketch in one respect: backup inclusion (EXT-T10) is pulled forward because dual-run multiplies the un-backed-up surface.

---

## Status Update (2026-12-29/30) — amendment task board reconciliation

This section records implementation status honestly. "VERIFIED" requires a green CI verdict for the commit that introduced the task's code (or a manual `workflow_dispatch` re-run of the same tree); a red Gradle unit-test/quality gate is not waived because other lanes passed.

| Task | Status | Evidence |
|---|---|---|
| EXT-T1 | **Implemented / VERIFIED** | Commit `760ece8`; CI: Repository Checks run `52456602591` success, Native Android APK run `52456602546` success, Cairn Visual QA Lab & Emulator CI run `52456602529` success. |
| EXT-INT-01 | **Implemented / VERIFIED** | Commit `f63f875`; misroute correction covered by the `9dc2233` manual dispatch re-run (run `52474510500`, all lanes success). |
| EXT-T2 | **Implemented / VERIFIED** | Commit `f63f875` (formatVersion/downgrade gate) + EL-080 corrections; covered by the `9dc2233` manual dispatch re-run (run `52474510500`, all lanes success). |
| EXT-T3 | **Implemented / VERIFIED** | Commit `a2a791e` (registry + deny-first fix) + corrections in the `9dc2233` tree; covered by the `9dc2233` manual dispatch re-run (run `52474510500`, all lanes success). |
| EXT-T4 | **Implemented / VERIFIED** | Commit `7a25351` (+ `kotlinx.serialization.encodeToString` import fix in the `9dc2233` tree); covered by the `9dc2233` manual dispatch re-run (run `52474510500`, all lanes success). |
| EXT-T5 | **Implemented / VERIFIED** | Commit `9dc2233`; push-run Native/Repository success (runs `52467841239`, `52467841260`); push-run Visual QA failed transiently (systemui shade state in 3 chaos profile-sweep steps), but the manual `workflow_dispatch` re-run of the same tree (run `52474510500`, all lanes success). |
| EXT-T6 | **Implemented / VERIFIED (by green HEAD ancestry)** | Commit `f59d5f6` has green CI (Repository run `52478939563`, Native run `52478939448`, Visual QA run `52478939345`) for converters and bundled sample validation. Additive coverage for V3 relink of schema-aligned records, preserved orphan export, and stage-to-activate flow now lives in `ExtensionPlatformV3StoreTest` / `ExtensionPlatformV3ImportersTest`; all are in the `f1a2186` tree, whose three workflows are green (Native APK run `53081694600`, Visual QA run `53081694655`, Repository run `53081694593`). Caveat: no dedicated Robolectric smoke-render of the importer UI; conversion logic is JVM-tested. |
| EXT-T7 | **Implemented / VERIFIED (by green HEAD ancestry)** | Commits `e6fa7d6` + `9c3222e` add unified V1/V2 placement aliases, budget aggregation, Hub v4 detail and revocation (`ExtensionPlacementRegistryTest`). The earlier Native unit failure (run `52510896568`) was the same V3 relink-guard defect fixed by `e44613b` (EL-083) plus lifecycle hardening in `346af0c` (EL-084/EXT-T11); both fixes are ancestors of green `f1a2186`, which compiles and passes the unit suite. |
| EXT-T8 | **Implemented locally / PARTIALLY VERIFIED** | Studio V3 vertical slice landed: pure `StudioV3Compiler` (`StudioProject` -> `ExtensionPackageV3`, canonical capability mapping, placement sanitization, input-derived variables, full `ExtensionPlatformV3Validator` report), `StudioDraftStore` (bounded atomic drafts), VM wiring (`stageStudioV3ForReview`, `confirmInstallPluginV3`, `openPluginWorkspaceV3`, draft save/load/delete, v3 registry/active state, generalized host Cairn-action approval, `recordExecutionSuccess`), V3 runner (`PluginWorkspaceV3RunnerScreen`), Hub V3 section + review dialog, Studio canvas V3 actions (Save Draft / Drafts / Compile V3), and `StudioV3CompilerTest` (compile/validate/sanitize/draft round-trip/store stage-activate). Local syntax/static/inventory pass; CI green on commit `62df90f` (Native run `52923708664` — build-native-apk + Verify Instrumentation Test Compilation success; Visual QA run `52923708694` — Android JVM Unit Tests, Coverage & Lint, Build App Debug APK, Build Instrumentation Test APK, Change-Impact Plan & AI Guardrails, Visual QA Lab, Emulator Instrumentation all success; nightly matrix and publish-release skipped by design). |
| EXT-T9 | **Implemented / VERIFIED (module + vault scope); generic-extension parity deferred** | Vault resource projection items and development-module AI context are wired into `AiGatewayEngine` with tests (`VaultResourceAiContextTest`, `DevelopmentModuleAiContextTest`); `DevelopmentModuleSearchIndex` provides opt-in module search (`searchIndexed` on `DevelopmentModuleSpec`, `OPEN_DEV_MODULE` deep link); scope allowlisting adds `cairn.read.development_modules` + `cairn.read.vault_resources`. **Reverted in the 2027-01-01 green-restore commit:** a speculative generic `ExtensionSearchIndex` (+test), `ExtensionPackageV3.aiAccess/searchIndexed` fields, and a non-module `extensionSources` AI block were added in `36fc07a`/`9a733cf` but never compiled (missing package/imports + `DevelopmentModuleAiContext.kt:127` syntax/type errors; the local regex checker cannot catch semantic errors). They were restored to the last APK-green tree `f8cea0c`. Generic non-module v3 extension search/AI parity remains a future platform-level decision; the module-level opt-in mechanism is the delivered scope. |
| EXT-T10 | **Implemented / VERIFIED** | Commit `74761bf` plus `dac3eb3` compile fix adds extension bundle export/restore staging (staged/disabled, never auto-activated, path-traversal rejected, oversize loud warning). This session adds a post-restore review state/card in Plugin Hub (staged counts incl. `edges=` + “disabled until review/enable”, dismissible) and VM `extensionRestoreReview`; CI green on `5d009c0`. |
| EXT-T11 | **Implemented / VERIFIED** | Commit `346af0c` restricts accepted Cxext ops to implemented ops and adds explicit rejection tests; adds V2 failure counts/quarantine/recovery and Hub diagnostics. Local syntax/static/Tier-1 checks pass. `346af0c` is an ancestor of `main` at `064e6ee`/`9048ae3`, whose full CI lanes are green (Repository Checks, Native Android APK, Visual QA Lab incl. 1397 JVM unit tests + lint + API 31 emulator instrumentation). |
| EXT-T12 | **VERIFIED (expanded 18-test suite green on `e54f07d`; N-BUG-53 flake fix green on `d3d479d`)** | **Expanded slice (`e54f07d`, 6→18 tests / +882 lines):** hostile ZIP corpus (traversal, absolute/hidden, `.dex`/binary magic, duplicate central-directory entries, symlink/FIFO modes via raw STORED-ZIP writer, >25× compression bomb); hostile normalized entry maps; hostile v3 manifests/structural corpus (bad kind, non-`devmod_` id, vault tier, missing evidence capability, unknown block/step, duplicate keys, >512 KB package); permission grant/deny/revoke matrix across V2 broker + V3 sanitization; V2+V3 kill-loop quarantine/isolation/recovery/rollback; per-extension 2 MB + aggregate 32 MB state quotas; 16 hostile development-module variants; V1/V2→V3 migration + downgrade block + rollback state preservation; backup/restore bundle round-trip with exact boundary + hostile-entry dropping; hostile draft corpus; generous 10-active-extension JVM timing regression guards. CI on `e54f07d`: Repository Checks `53168666603` ✅, Native APK `53168666436` ✅, Visual QA `53168666422` ✅ (JVM `1431/1431 passed`, `lint_errors=0`, API-31 emulator 88/88, Bug Log `CLEAN`/0 findings). N-BUG-53 fixed on `d3d479d` (runs `53170942251`/`53170942202`/`53170942135`). Device-profile startup/frame/render/memory/DB budgets under 10 extensions remain honestly unverified (TEST_GAPS §9/§16). **Initial slice (`148f2d5`):** `ExtT12AdversarialMigrationPerfTest` (pure JVM) pinning: malformed JSON rejection for v2/v3 import parsers; permission grant/deny/revoke matrix (default deny, hard-denied `host.password`, revoke removes package-requested authorization); v3 store rejection of invalid pluginId + VERSION_DOWNGRADE_BLOCKED on downgrade; v2->v3 migration round-trip via `PluginWorkspaceV2Templates.connectedStudyWorkspace()`; hostile draft JSON rejection; 10-active-extension stage/load structural profile. Device-profile timing budgets (startup/frame/render/memory/DB ops) and kill-loop crash isolation remain unasserted (recorded honestly in TEST_GAPS.md). CI green on `148f2d5` (Repository Checks `52933949568`; Native Android APK `52933949625` — build-native-apk + Verify Instrumentation Test Compilation success; Visual QA `52933949564` — Android JVM Unit Tests, Coverage & Lint, Build App Debug APK, Build Instrumentation Test APK, Change-Impact, Visual QA Lab, Emulator Instrumentation success; nightly matrix and publish-release skipped by design). An earlier commit `079cce3` failed one unrelated flaky Robolectric assertion (`MoneyPillarUiRobolectricTest` line 197, see BUG_REGISTER `N-BUG-53`); it passed on `5669bc7` and `148f2d5`. |
| EXT-T13 | **Implemented / VERIFIED** | New `NativeExtensionRegistry` + `registerBuiltinNativeExtensions()` + builtin learning tracker descriptor; `SelfCareHeroApp` registers at process start. Conformance test to broker. Commit `348a61c` is an ancestor of `main`; its code has been compiled and tested in every green CI run since (latest green tree `064e6ee`). |
| PDM-T1 | **Implemented / VERIFIED** | Commit `b4292e5`: `DevelopmentModuleContract` validator profile on v3 (`devmod_` namespace, caps, DAG checks, evidence tiers, canonical ref surfacing) + `DevelopmentModuleContractTest`. All CI lanes green for that commit. Later activity-cap additions in `b9449bc` also passed JVM unit+lint (job `163403807009`). |
| PDM-T2 | **Implemented / VERIFIED** | Card + template creation + pause/resume, lifecycle actions (pin/hide/archive/restore/reorder/rename/duplicate/export/delete), the 8-step guided builder wizard (Template → Identity → Purpose/Structure → Activities → Tracking → Privacy & AI → Review → Create), structure/activity authoring (`a0474c1`) and device create-flow instrumentation (`DevelopmentModuleUiInstrumentationTest`, 88 androidTest `@Test`) verified green on `e028282` (API-31 emulator 88/88 PASS, Bug Log `CLEAN` / 0 findings; Repository Checks `53157125034`, Native APK `53157124960`, Visual QA `53157124942`). |
| PDM-T3 | **Implemented / VERIFIED** | Manifest-driven players + dedicated `DevelopmentModuleScreens.kt` landing/section screens (structure, lessons, exercises, scenarios, self-assessment, practice, progress/evidence, links, manage), honest evidence-by-tier view, dark/150%-font-scale and reduced-motion instrumentation passes verified green on `e028282` (API-31 emulator 88/88 PASS, Bug Log `CLEAN` / 0 findings; all three workflows success). |
| PDM-T4 | **Implemented / VERIFIED** | `DEV_MODULE` resolver, evidence bridge, opt-in module search, Home pin card, canonical links + approvals queue green on prior CI; non-module add-link surfaces (Plan/Vault/Learn) via reusable `CrossSpaceLinksPanel` green on `a91955e` / `e4394e7`; device instrumentation `CrossSpaceLinksInstrumentationTest` (85 androidTest `@Test`) + main-thread StrictMode fix verified green on `5b42ea6` (Repository Checks `53124995078`, Native APK `53124995115`, Visual QA `53124995112`; API-31 emulator 85/85, Bug Log `CLEAN` / 0 findings, VQA Lab+chaos `164510477532` success). |
|

### Doc-drift notes (from the 2026-12-29/30 reconciliation)

- The task board's "Exists" line-number anchors are stale (e.g., EXT-T1 profile defaults now at `PluginSchemaAndProfile.kt:135+`, range check at `:1423/:1434`, not `:90–138`/`:1366`).
- `ExtensionPlatformV3Importers` self-references the EXT-T7 unified placement registry ("Slot 'x' has no v3 placement yet (unified registry in EXT-T7)") even though EXT-T7 has not been authored; this is the documented interim lossy behavior.
- CI evidence for `9dc2233` relies on the manual `workflow_dispatch` re-run (`52474510500`) because the push-run Visual QA job failed transiently (see EL-081).

### Status Update (2026-12-30) — relink guard fix + instrumentation poll widen

- The `346af0c` unit-gate red was a single failing test: `ExtensionPlatformV3StoreTest.relinkCopiesOnlyAlignedCollectionsAndExportsOrphanJson`. Root cause: V3 activation seeds runtime state with schema collection keys mapped to empty record lists, and `relinkOrphanedData` treated the target's non-empty `recordsByCollection` map as populated user state, rejecting the first relink. Fix (commit `e44613b`, EL-083): the guard now checks for actual non-empty record lists or variables.
- With that fix, the Native Android APK and Repository Checks runs for `e44613b` are green (unit tests, lint, APK build). The Visual QA run for `e44613b` was red on emulator-infra instability (adb daemon connect errors, GLES buffer errors) plus the known flaky `CairnShareAndResourceImportInstrumentationTest#inAppCaptureFromQuickActionsAndIdempotentReimport`; nightly API 34/35 matrix red on emulator-under-load timeouts.
- `CairnShareAndResourceImportInstrumentationTest` waits for the text "Review Staged Import" with a 6 s window in two places; under load the review dialog transition can lag, causing `still not satisfied after 6000 ms`. Widened those two waits to 20 s (commit `c6fe3a3`, EL-084), matching the existing 20 s window used for the subsequent "Skip duplicate" assertion.
- VERIFIED still requires a green Visual QA run on the final tree; do not mark EXT-T6/EXT-T11 VERIFIED until then.

### Status Update (2027-01-02) — finishing polish chunks (N-POLISH-01, N-POLISH-02)

| Item | Status | Evidence |
|---|---|---|
| EXT-T12 expanded adversarial/migration/perf suite | **VERIFIED** | Commit `e54f07d` (18 tests, +882 lines). CI: Repository `53168666603`, Native APK `53168666436`, Visual QA `53168666422` — JVM 1431/1431, lint 0, API-31 emulator 88/88, Bug Log CLEAN/0. |
| N-BUG-53 flake root-cause fix | **VERIFIED** | Commit `d3d479d`: Compose node-placement `waitUntil` helper instead of relying on ViewModel state; original `assertIsDisplayed` preserved. CI: `53170942251` / `53170942202` / `53170942135`. `EL-099`. |
| N-POLISH-01 Home header / chip / dock polish | **VERIFIED** | Commit `53a38cd`: honest `Domains n/12` confidence projection + positive-value chips only, full-width greeting, weighted Plan title, font-scale-aware hero banner, 1.3× visual cap on dock/segment labels with full semantics. CI: Repository `53230344747`, Native APK `53230344631`, Visual QA `53230344629` — JVM 1435/1435, lint 0, emulator 88/88, Bug Log CLEAN/0; post-fix screenshots inspected. `EL-100`. |
| N-POLISH-02 shared sub-screen header truncation | **VERIFIED** | Commit `bc6e803`: `resolveSanctuaryHeaderLayoutPolicy` hides decorative category tile below 430 dp and allows 2-line titles; `SanctuaryHeaderLayoutPolicyTest` added. CI: Repository `53239068875`, Native APK `53239068845`, Visual QA `53239068997` — JVM 1438/1438, lint 0, emulator 88/88, Bug Log CLEAN/0; post-fix `route_plugins.png` / `route_timeblocking.png` / `route_reminders.png` inspected. `EL-101`. |

Docs-only commit `4057ab7` passed Repository Checks (`53236785617`); its Native/VQA runs were superseded the same day by the header test commit. EXT-T9 generic non-module parity remains intentionally deferred per owner scope; EXT-T8 dedicated test expansion remains deferred (production slice CI-green per `62df90f`).
