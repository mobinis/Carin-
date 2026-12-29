# Feature-Preservation & Migration Impact Matrix — Amendment (2026-12-29)

Every row is a feature that must survive the extension-platform/PDM work. "Preserve" =
behavior + data unchanged unless a task explicitly states a migration. Verification column =
where regression proof lives (existing tests cited; new tests referenced by task id).

| # | Feature (source of truth) | Preservation rule | Migration / risk | Verification |
|---:|---|---|---|---|
| 1 | **14 Transformation Domains** — `CANONICAL_DOMAIN_SEEDS` (`RelationshipEngine.kt:101–255`), `AppState.connectedDomains`, Studio scorecards/cycles | Names/keys/ids/defaults/reseeding **byte-identical**; new modules never write here | None planned. Reseeding-on-empty stays (audit §I.G) | Existing GrowthScreen/Studio tests + new assert in PDM-04 (14 names snapshot) |
| 2 | **16 Whole-Life domains** — `WholeLifeDomainCatalog.DOMAINS` (count-enforced 16) | Catalog, lessons, exercises, readiness math unchanged | Sanitizer drops unknown ids — modules must not reuse it (D-PDM-7) | Existing WL tests |
| 3 | **PD 6 curriculum** (48 lessons, 12 scenarios, assessments) | Unchanged, incl. `dom_psych/dom_comm` id collision left as-is | None | Existing PD tests + integrity validator |
| 4 | **Legacy 12 confidence fields** + bridge maps | Unchanged (incl. firstOrNull wart — fixing it is a behavior change needing its own task/decision) | None in this amendment | Existing You/Today tests |
| 5 | **Becoming pathways** | Unchanged; modules are a sibling concept, Becoming conversion dedupe untouched | None | `BecomingFeatureTest` etc. |
| 6 | **You sections** (10 `YouSection`s; Develop gains module entry/list) | Existing sections/rows preserved; Develop *adds* entry point + module list below existing links | IA: module list must not displace existing Develop rows | STATE-AWARE + matrix instrumentation |
| 7 | **Growth Evidence** (4 types, dismiss/correct non-destructive) | Existing derivations unchanged; module refs additive via bridge (cast: new code path, existing sources byte-identical outputs) | `registerEvidenceSourceRef` gains production caller — only additive | `YouSanctuaryStudioEngineTest` + PDM-T4 |
| 8 | **V1 `.bloomplugin` packages installed in `cairn_plugins_v1/`** | Keep running during dual-run; convert on user action w/ orphan preservation | Lossy mappings documented per field (EXT-IMP-01); ZIP integrity re-verified pre/post | `PluginPlatformContractTest` (87) stays green; conversion fixtures |
| 9 | **S2 graph packages** | Import-normalize path preserved | Normalizer output retargeted v3 (same validated model) | S2 fixtures in contract tests |
| 10 | **V2 Workspace packages in `cairn_plugins_v2/`** | Keep running; `formatVersion=2` validated going forward (additive strictness — invalid files were already unusable) | EXT-T3 monotonic versionCode: updates that would downgrade now require rollback flow (behavior change, announced in Hub copy) | `PluginPlatformV2AndWorkflowTest` + new tests |
| 11 | **`.cxext` in-vault extensions** (`AppState.cxextState`) | State stays in vault (backed up); ops honestly implemented-or-pruned | EXT-T12 enforces or removes decorative caps/ops; quarantine threshold unchanged | `V4CapabilitiesEngineTest` cxext cases |
| 12 | **Studio V3 + Visual Builder drafts** | Draft JSON round-trips preserved; compile targets v3 after EXT-T8 | `.bloomdraft` `contextVersion` becomes error only after v3 stabilizes (separate task) | Studio conversion tests |
| 13 | **Plugin Hub/Manager UX surfaces** | Installed plugins remain reachable at same routes (`plugins`, `plugin_detail`, `plugin_editor` route ids unchanged) | Hub v4 replaces internals; routes/labels for existing entries preserved | Matrix/chaos instrumentation; route registry tests |
| 14 | **AI Gateway** (providers/scopes/tasks, consent gates) | Scopes/tasks additive only; journal consent semantics unchanged; `security_secrets` always blocked | New scope `development_modules` (EXT-T9/PDM) must pass existing gateway tests | `V4CapabilitiesEngineTest`, security suites |
| 15 | **Capture → canonical conversion** | Closed `CaptureClass` unchanged in this amendment | Modules propose canonical records via approval queue only | CaptureInbox tests |
| 16 | **GlobalSearch** | Existing indexing/actions unchanged; module indexing opt-in flag defaults off | New action kind additive | Search tests + matrix |
| 17 | **HomeLayout sections incl. `hideWiredInUi` honesty** | Unchanged; extension Today cards remain slot-rendered (not HomeLayout sections) | None | HomeLayout tests |
| 18 | **Room v5 schema + vault blob** | **No schema change in this amendment** (AGENTS.md protected invariant) | New AppState fields only via separate approved migration tasks (none planned here) | Schema file diff in CI |
| 19 | **Encrypted backup** | Format unchanged; EXT-T10 *adds* extension payload inclusion (additive keys) | Old backups restore without extensions (warned); new backups restore extensions re-validated | Backup/restore tests (EXT-T12) |
| 20 | **Protected boundaries** (alarms, Direct Boot, PIN/Keystore, signing, identity) | Untouched surfaces; denylists carried into v3 validator verbatim | None accepted | Security suites + protected-boundary tests |

## Migration sequencing rules

1. Nothing migrates automatically on app upgrade except bundled samples (explicit, tested).
2. Every format retirement task must ship: importer for the old format **into the successor**,
   installed-data migration preserving orphans, rollback path, and a Hub-visible notice —
   verified by conversion tests over real fixtures before the old runtime is deleted.
3. `ignoreUnknownKeys=true` means older builds silently drop newer fields — backup/restore
   tests must cover new-field data round-trips (EXT-T12).
