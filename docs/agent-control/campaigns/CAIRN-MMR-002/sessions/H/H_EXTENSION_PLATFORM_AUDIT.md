# Session H — Universal Extension Platform Audit (2026-12-29)

Read-only audit of the live repository at commit `47f38ed` (plus CI fixes in flight).
Base: `native/app/src/main/java/com/selfcarehero/nativeapp/`. No implementation code edited.

## Headline finding

There is **no single plugin system**. Four parallel, mutually incompatible declarative
systems exist, plus two editor/draft formats that compile into two of them:

1. **V1 `.bloomplugin` ZIP packages** — `manifest.json` + `document.json` + `SHA256SUMS.json`,
   with an S2 variant (`graph/*.json` + `checksums.sha256`) normalized into V1 at import.
2. **V2 Workspace JSON packages** — single-file `PluginWorkspaceV2Package` (`formatVersion=2`),
   installed via JSON import or templates.
3. **`.cxext` trigger extensions** — tiny rule/state manifests stored *inside* `AppState.cxextState`.
4. **Studio V3 blueprints** — editor model that compiles down into V2; the older Visual Builder
   compiles drafts into V1 `.bloomplugin` ZIPs.

All are strictly declarative/offline/deny-by-default: no DEX/JAR/JS/WebView/reflection/
ClassLoader/shell/network execution anywhere (enforced by validators). This is also the
Google Play-compliant shape (host interpreters evaluate data; no downloadable code).

## A. Inventory (file → role)

### A.1 Plugin platform core (`plugins/`)

| File | Role |
|---|---|
| `plugins/PluginSchemaAndProfile.kt` (4301 lines) | **V1 core.** `PluginQuotas` (:62), `HostCompatibilityProfile` (:90), `ProtectedBoundaryRegistry` (:156), `PluginLifecycleState` (:217), `PluginSlotId` (:229), `PluginCapability` (:304), `CapabilityRegistry`/`PluginCapabilityBroker` (:406/:457), `PluginNodeType` (:514), `PluginManifest` (:574), `PluginDocument` (:719), `InstalledPluginRecord` (:740), `PluginPackageValidator` (:1207), `PluginImporter` (:1841), `IsolatedPluginStore` (:1939), `PluginInterpreter` (:2717), `PluginVisualEditorEngine` (:3222), `PluginContextPackGenerator` (:3988) |
| `plugins/PluginArchiveAndS2Validator.kt` (1429) | **Transport safety + S2 format.** `PluginArchiveValidator` (:24) bounded reads, ZIP central-directory preflight, path/symlink/special-file checks; `S2PluginManifest` (:458), `S2PluginPackageNormalizer` (:692) converts S2 → V1 |
| `plugins/PluginLifecycleAndRuntime.kt` (1498) | **V1 lifecycle/runtime.** `PluginRollbackSnapshot` (:179), `PluginSlotRenderer` (:250), `PluginDataTransferManager` (:404), `PluginLifecycleManager` (:722, transactional activation, smoke test, quarantine), `PluginTestRunner` (:1017) |
| `plugins/PluginWorkspaceV2Models.kt` (431) | **V2 models.** `PluginWorkspaceCapability` (:17), `PluginPlacementOption` (:114), `WorkspaceBlockType` (:130), `WorkspaceFieldType` (:151), workflow AST (:209/:245), `PluginWorkspaceV2Package` (:294), `PluginWorkspaceRuntimeState` (:321), `InstalledPluginWorkspaceV2` (:341), `PendingPluginCairnAction` (:396), `ScopedCairnSnapshotForPlugin` (:424) |
| `plugins/PluginWorkspaceV2Engine.kt` (2085) | **V2 engine + store.** `PluginWorkspacePermissionBroker` (:39), `PluginWorkspaceV2Validator` (:244), `PluginWorkspaceV2Runtime` (:643), templates (:1189), `PluginWorkspaceV2Store` (:1701, file persistence, install/update/rollback/uninstall) |
| `plugins/PluginHostContributionsEngine.kt` (595) | **V1 Tier-3 host slots** (10 slots), counts-only projections (:69/:80), `{{host.today.*}}` token substitution (:261), `getSlotContributions` (:320), federated search (:423), `HostCommandBroker` (:463) |
| `plugins/PluginAppearanceAndMediaEngine.kt` (864) | Tier-4 appearance/media packs (theme/font/motion/audio/watch-dial), WCAG audit (:500) |
| `plugins/PluginTier2DomainEngine.kt` (1527) | Tier-2 local search, `[[WikiLink]]` engine, rule distiller, 3 reference-plugin factories |
| `plugins/PluginVisualBuilderContracts.kt` (2129) | V1 Visual Builder contracts + engine (:233), 10-gate pre-export, `.bloomdraft.json` |
| `plugins/PluginDraftImporter.kt` (461) | AI-draft import `AiDraftEnvelope` (:21); strips AI checksums, re-stamps unsigned provenance, re-verifies (:53–72) |
| `plugins/PluginExportContext.kt` (811) | `PluginAvailabilityRegistry` (:50), `PluginValidationErrorCatalog` (:198), Markdown context pack for external AI authoring (:267) |
| `plugins/studio/StudioBlueprintModels.kt` (255) | **Studio V3 editor model.** `StudioNodeKind` 18 kinds (:23–162), `StudioProject{studioVersion=3}` (:226) |
| `plugins/studio/StudioBlueprintEngine.kt` (951) | 5 templates (:38), undo/redo, `MAX_NODES_PER_SCREEN=64`, `MAX_DEPTH=4`; bidirectional V2 conversion (:604/:706) |

### A.2 ViewModel wiring (`ui/`)

- `ui/SanctuaryViewModel.kt` — `SanctuaryRoute.PLUGINS/PLUGIN_EDITOR/PLUGIN_DETAIL` (:204–206);
  `pluginIoDispatcher = Dispatchers.IO.limitedParallelism(1)` (:602); `pluginStore`/`pluginV2Store`/
  `hostCompatibilityProfile`/`hostCommandBroker` (:603–610); plugin StateFlows (:612–784).
- `ui/SanctuaryViewModelPlugins.kt` (1854) — V1 surface: refresh/open/import ZIP+folder (:210–333),
  `approveAndActivateStagedPlugin` (:373), enable toggle (:452), quarantine recovery (:464),
  rollback (:481), uninstall (:493), editor ops (:835–1628), appearance selection (:1696–1848).
- `ui/SanctuaryViewModelPlatformV2.kt` (494) — V2 surface: open workspace (:48), `plugin://` deep link
  (:75), staging (:86–125), `confirmInstallPluginV2` (:143), capability/placement updates, rollback
  (:203), uninstall (:214), **`approvePluginV2CairnAction` (:387)** — the only V2→host write path.
- `ui/SanctuaryViewModelCxext.kt` — Cxext surface, all guarded by `isCxextVaultLocked()`.
- `ui/SanctuaryViewModelStudio.kt` — Studio editor state holder.

### A.3 UI screens/components

- `ui/screens/studio/PluginHubV3Screen.kt` (539) — **current Plugins manager** (V2-first). Tabs
  `Installed/Templates/Triggers/Permissions` (:79–83); Triggers tab embeds Cxext studio (:382).
- `ui/screens/PluginsScreens.kt` (1958) — `PluginsManagerScreen` (:95) delegates to `PluginHubV3Screen`;
  legacy V1 manager is `LegacyPluginsManagerScreenRemovedPlaceholder` (:111); `PluginDetailScreen`
  (:920) dispatches V2 → `PluginWorkspaceV2RunnerScreen`, else V1 declarative renderer (:1102).
- `ui/screens/PluginWorkspaceV2Screens.kt` (469) — V2 runner + pending-action approval UI.
- `ui/screens/PluginVisualEditorScreen.kt` (3248) — V1 visual builder UI.
- `ui/screens/PluginEditorDialogs.kt` (710), `ui/screens/studio/CxextStudioSection.kt`,
  `ui/screens/studio/StudioCanvasV3Screen.kt`, `ui/components/PluginHostAndAppearanceComponents.kt` (987).
- Nav graph `MainActivity.kt`: PLUGINS (:994), PLUGIN_DETAIL (:1004), PLUGIN_EDITOR (:1011);
  `plugin://` pending-route handling (:634–641); `CairnDeepLinkSanitizer` (:150); V2 quick-action/nav-pin sheet (:1256).

Host screens embedding V1 Tier-3 slots: Today (`home.card`+`quick.action`, `TodayScreen.kt:3103,3109`),
Growth (`growth.hub`/`systems.specialist_hub`, `GrowthScreen.kt:344,351`), Insights (`insights.tool`,
`InsightsScreen.kt:1906`), TimeBlocking (`time_block.companion`, `TimeBlockingScreen.kt:791`),
Settings (`settings.section`, `SettingsScreen.kt:998`).

Bundled samples: `native/app/src/main/assets/sample_plugins/` — `daily-calm-checkin.bloomplugin`,
`psycho-cybernetics.bloomplugin`, `second-brain.bloomplugin`, `journal-hub.bloomplugin`.

Tests: `PluginPlatformContractTest.kt` (4091 lines, 87 `@Test`), `PluginPlatformV2AndWorkflowTest.kt`
(4 `@Test`), `PluginHostRobolectricTest.kt` (4 `@Test`); Cxext/Studio also in
`AuditRootFixRegressionTest.kt`, `SecurityHardeningRound3Test.kt`, `V4CapabilitiesEngineTest.kt`.

## B. Manifest / validation facts

### B.1 V1 manifest (strict JSON, `ignoreUnknownKeys=false`)

`PluginManifest` (`PluginSchemaAndProfile.kt:574–608`): `schemaVersion=1`, `pluginApiVersion=1`,
`pluginId`, `version="1.0.0"`, `versionCode=1`, `tier=1`, `displayName`, `description`, `author`,
`license="MIT"`, `provenance="local_unsigned_dev"`,
`signatureStatus="UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED"`, `iconName="extension"`,
`minHostVersionCode=36`, `maxHostVersionCode=999`, `targetSlots`, `requestedCapabilities`,
`networkAllowed/alarmsAllowed/notificationsAllowed/backgroundWorkAllowed=false`,
`storage: PluginStorageSpec{namespace, schemaVersion=1, quotaBytes=65536, retention}`,
`entryDocument="document.json"`, `integrityFile="SHA256SUMS.json"`, `assets[]`, `dataSchemaVersion=1`,
`migrations: List<String>`.

`HostCompatibilityProfile` (:90–138): `productId="io.github.mobinis.cairn"`,
`hostVersionName="3.5.0"`, `hostVersionCode=36` (**stale** — app is `3.6.0`/`37`,
`native/app/build.gradle.kts:125–126`; VM always uses defaults, never `BuildConfig`),
`pluginApiVersion=1`, `pluginApiSemverRange=">=1.0.0 <2.0.0"`, `packageFormatVersion=1`,
`supportedPackageSchemaVersions=[1]`, `supportedTiers=[1,2,3,4]`, `hostNativeOnlyTiers=[5]`,
`offlineBehavior="OFFLINE_ONLY_NO_NETWORK"`.

Validation highlights: `pluginId` regex `^[a-z][a-z0-9]*(\.[a-z0-9]+(-[a-z0-9]+)*)+$` ≤128 NFC;
semver `version`; **`pluginApiVersion` must equal host exactly** (:1366 — declared semver range unused);
host versionCode inside `[min..max]` (`HOST_INCOMPATIBLE` :1378); all four subsystem flags must be
`false` (`DENIED_SUBSYSTEM_REQUEST` :1383); `storage.namespace == pluginId` (:1386); Tier-1 ≤1 route;
Tier-3 slots require `plugin.slot.contribute` (:1466); document graph DAG/port/depth checks,
`minTouchTargetDp ≥ 48`, timer 1..30 min, theme tokens ∈ 5-value set; host commands only
`queue_suggestion`/`open_host_route` to routes `{today,timeblocking,growth,insights,settings}`
(:1700), forbidden keywords `alarm|directboot|room|keystore|pin_lock|backup|sql` (:1689);
`SHA256SUMS.json` must hash every file (`UNHASHED_FILE`/`SHA256_MISMATCH` :1489–1539);
duplicate JSON keys rejected by hand scanner (:936); strict UTF-8; safe-SVG-only assets (:1159).

S2 detection: `formatVersion` key in manifest **or** `graph/screens.json` **or** `checksums.sha256`
(`PluginArchiveAndS2Validator.kt:712`); requires `graph/screens|workflows|selectors|commands.json`;
`hostDataRead/hostDataWrite` must be empty, `readsHostTables=false`, workflow `hostWrites=0`,
`allowRecursion=false`; verifies `sha256sum`-format checksums; normalizes to V1. S2 screen nodes
`{ui.card, form.enum, form.text, ui.button, ui.list}`; workflow nodes
`{logic.condition, write.record, ui.card, delete.record, variable.set, confirm.step}`;
`logicalRoute` must start `plugin://<pluginId>/`.

### B.2 V2 manifest (single JSON)

`PluginWorkspaceV2Package{formatVersion=2, pluginId, name, description, author="Local User",
version="1.0.0", versionCode=1, placements, requestedCapabilities, screens[], collections[],
variables[], workflows[], packageSha256}` (`PluginWorkspaceV2Models.kt:294–309`).
`packageSha256` = SHA-256 of canonical encoding with field blanked, verified on import
(`PluginWorkspaceV2Engine.kt:1850`). **No `formatVersion` value check exists** (field only set to `2`,
never compared). V2 `pluginId` regex `^[a-z0-9][a-z0-9._-]{2,63}$` (:254) — differs from V1.

### B.3 Draft formats

- `.bloomdraft.json` (`AiDraftEnvelope{draftFormat=1, contextVersion, files[]}`) — AI-draft transport;
  only `json/md/txt/svg` entries; digest auto-regenerated host-side (`PluginDraftImporter.kt:53–72`).
  `contextVersion` mismatch is a *warning*, not an error.
- Visual Builder v1 exports `.bloomdraft.json` and compiles drafts to `.bloomplugin` ZIP
  (`PluginSchemaAndProfile.kt:3809`).
- Studio V3 JSON compiles to V2 (`StudioBlueprintEngine.kt:706`).

### B.4 Quotas (exact)

V1 `PluginQuotas` (:62–87): Tier-1 / Tier≥2 — package 262,144 / 1,048,576 B; files 32/64;
nodes 100/250; edges 128/320; variables 24/64; graph depth 10; loop iterations 64/256;
execution 2000 ms; instance state 65,536 / 2,097,152 B; records/collection 500/5,000;
payload string 2,000/12,000 chars; asset 65,536 B; ZIP ratio 25.
V2: package 512 KB, screens 12, blocks/screen 32, collections 12, workflows 24, steps 64,
branch depth 8, records/collection 2000; runtime `MAX_EXEC_STEPS=64`, `MAX_EXEC_MS=200`.
Cxext: `MAX_NODES_PER_SCREEN=256`, `MAX_OPS_PER_EVAL=2000`, `MAX_STATE_BYTES=2MiB`,
`MAX_REMINDERS_PER_DAY=3`, `QUARANTINE_ERROR_THRESHOLD=2` — **only quarantine enforced**;
others decorative.
V1 slot budgets (`PluginHostContributionsEngine.kt:52–62`): detail 16×250; `home.card` 3×8;
`quick.action` 3×4; `growth.hub` 3×25; `systems.specialist_hub` 3×25; `insights.tool` 3×12;
`time_block.companion` 2×8; `settings.section` 2×12; `search.provider` 5×8. Excess clipped.
Imports capped pre-parse at 2 MiB (`SanctuaryViewModelPlugins.kt:237,252`).

### B.5 Capability vocabularies (three incompatible sets)

- **V1 — 15 allowlisted** (`PluginSchemaAndProfile.kt:310–399`): `plugin.metadata`, `plugin.storage`,
  `plugin.themeTokens`, `plugin.localComputation` (tier 0); `plugin.slot.contribute`,
  `plugin.projection.todaySummary`, `plugin.projection.timeBlockSummary`,
  `plugin.command.queueSuggestion`, `plugin.command.openHostRoute` (tier 3);
  `plugin.appearance.themePack`, `plugin.appearance.fontPack`, `plugin.appearance.motionPack`,
  `plugin.media.audioPack`, `plugin.media.ringtoneCatalog`, `plugin.appearance.watchCatalog` (tier 4).
  Explicitly denied prefixes (`:410–445`): `host.read.*`, `host.write.*`, `host.navigate.*`,
  `host.alarm.*`, `host.reminder.*`, `host.notification.*`, `host.background.*`, `host.network.*`,
  `host.filesystem.*`, `host.contacts.*`, `host.location.*`, `host.microphone.*`, `host.camera.*`,
  `host.media.*`, `host.direct_boot.*`, `host.intent.*`, `host.room.*`, `host.datastore.*`,
  `host.security.*`, `host.identity.*`, `host.manifest.*`, `host.webview.*`, `host.reflection.*`.
  Broker deny-by-default: allowlisted ∧ declared ∧ user-granted (`:458`).
- **V2 — 12 capabilities** (`PluginWorkspaceV2Models.kt:17–107`, each `isWrite` + risk
  low/moderate/consequential): `plugin.storage`, `cairn.read.goals`, `cairn.write.goals` (consequential),
  `cairn.read.tasks_timeblocks`, `cairn.write.tasks_timeblocks` (consequential),
  `cairn.read.habits_routines`, `cairn.write.habits_routines` (moderate), `cairn.read.learning`,
  `cairn.write.learning` (moderate), `cairn.read.reminders_summary`,
  `cairn.write.reminders_non_alarm` (consequential), `cairn.read.insights_summary`.
  Hard-denied: `journal_private`, `cairn.read/write.journal`, `pin_security`, `cairn.security`,
  `credentials`, `alarm_internals`, `cairn.alarm`, `direct_boot`, `room_raw`, `network`, `shell`,
  `code_exec`, `webview`, `dex`, `jar`, `native_lib`, `host.` — plus anything not in the enum.
- **Cxext — 7 grantable + 1 pattern** (`domain/CxextPlatformEngine.kt:84–94`):
  `storage.extension_kv`, `today.card_slot`, `plan.create_task`, `vault.append_note`,
  `learn.emit_practice_evidence`, `reminder.request_schedule`, `ai.scoped_prompt`,
  `vault.read_tagged:[a-z0-9_-]{1,40}`. Never-grant: `room.raw_sql`, `journal.read/write`,
  `voice.raw_bytes`, `secrets.keystore`, `network.raw_http`, `code.dex_load`, `ui.webview`,
  `alarm.exact_hijack`.
- **No dependency/conflict fields in any manifest** (no `dependencies|dependsOn|conflict…` hits in
  `plugins/`). Identity uniqueness is by `pluginId` registry key only.

## C. Lifecycle / storage facts

### C.1 V1 lifecycle

States (`PluginLifecycleState` :217–227): `discovered → validated → staged → enabled/disabled`,
plus `installed`, `quarantined`, `removed`, `uninstalled`. Flow: import → `stageAndValidatePackage`
(no activation) → permission review → `approveAndActivateStagedPlugin` →
`PluginLifecycleManager.activateTransactionally`: re-validate; **downgrade guard** (incoming lower
`dataSchemaVersion` blocked, newer data retained separately :799–808); forward migration requires
declared tag `"${old}->${new}"` (schema-bump only, no transform :841–863); **install smoke test**
renders before enabling (:741); rollback snapshot saved (:179); registry committed ENABLED/DISABLED.
Update = re-stage + activate, previous slot kept for rollback (`rollbackPlugin` :2253 lands DISABLED).
Failures: `recordExecutionFailure(threshold=3)` → QUARANTINED (:938); recovery re-validates + smoke
tests (:963). Uninstall takes `UninstallDataPolicy {PRESERVE_DATA, DELETE_DATA}` (:553): package dir
always deleted; state/snapshot deleted only on `DELETE_DATA`, else preserved as orphaned data with
scan/delete/relink flows (:2322–2384). Every `loadActivePackage` re-reads + re-validates + compares
manifest SHA-256; mismatch ⇒ quarantine (:2187–2224).

### C.2 V1 storage (`filesDir/cairn_plugins_v1/`, files only — no Room/DataStore)

`packages/<pluginId>/<version>_<versionCode>/…`, `state/<pluginId>__<installationId>.json`,
`snapshots/`, `retained/`, `drafts/`, `registry.json`, `appearance_selection.json`
(`IsolatedPluginStore` :1939–1947). Atomic tmp+rename writes with fsync; single store lock;
VM serializes plugin IO on `limitedParallelism(1)`.

### C.3 V2 lifecycle/storage (`filesDir/cairn_plugins_v2/`)

`packages/<safeId>.json`, `states/`, `rollbacks/`, `drafts/`, `registry_v2.json`
(`PluginWorkspaceV2Engine.kt:1701–1707`). Install/update validates, captures a **single** rollback
snapshot (overwritten each update, deleted after rollback :1970), merges state (existing records
preserved :1902–1903), writes registry `enabled=true`. **No versionCode monotonicity** — downgrades
silently overwrite. Uninstall removes registry+package+rollback; state kept iff `keepData=true`;
leftovers surface as orphaned data (`listOrphanedData` :2059). Workflow triggers actually wired:
`screen_open`, form/button submissions; `cairn_action` steps enqueue `PendingPluginCairnAction`
executed **only on explicit user approval** (create_timeblock/goal, add_learning, log_habit,
create_reminder via `updateStateLocked`).

### C.4 Cxext storage

`AppState.cxextState` inside the encrypted host vault JSON (backed up with the vault), unlike
file-based plugins. `sanitizeState` drops extensions requesting denied capabilities (`:289`).
`evaluateRule` implements only 4 of 9 advertised ops (`increment/set_state/append_log/emit_evidence`).

### C.5 What does **not** store plugin data

Room v5 (13 entities, no plugin table — `data/AppDatabase.kt:27`), DataStore `selfcare_hero_settings`
(closed `Keys`, no plugin keys). **Backup excludes plugin files**: no references to
`cairn_plugins_v1|v2` under `data/` or `importexport/`; `android:allowBackup="false"`. Reinstall
loses plugin packages+data unless manually exported.

## D. Security facts

- **Execution model:** plugins are data (JSON) interpreted by host Kotlin interpreters. Forbidden
  extensions include `apk aab dex jar so elf dll exe sh … js … html … class wasm py … kt java zip …`
  (`PluginSchemaAndProfile.kt:170–177`); binary magic headers rejected (MZ/gzip/ELF/DEX/ZIP/WASM/class/
  Mach-O :1127–1148). Forbidden-content regexes block URLs, `<script`, `javascript:`, `Runtime`,
  `ProcessBuilder`, `ClassLoader`, `System.loadLibrary`, `AlarmManager`, `DirectBoot`, `WebView`
  (V1 :183–196; V2 adds `DexClassLoader|PathClassLoader|eval(|Function(|import kotlin|java|…`).
- **Archive safety** (`PluginArchiveValidator`): central-directory preflight before inflating;
  symlinks/special files/duplicates rejected; ratio ≤25×; streaming inflate with totals; spoofed
  zero `compressedSize` rejected; folder import canonical-containment; normalized NFC/dot-segment
  checks; SAF tree-URI path re-implements the same checks in the VM (`SanctuaryViewModelPlugins.kt:263–333`).
- **Protected boundaries** (`ProtectedBoundaryRegistry` :157–168): alarms, Direct Boot store/codec,
  boot/time receivers, hard-alarm activity/service, PIN/Keystore, app identity/signing/manifest,
  Room/DataStore/vault, migrations/backup engines. Enforced by deny-lists + content regexes +
  keyword scans + interpreters holding no host-object references.
- **Host-data exposure is mediated:** V1 projections expose **counts only**
  (`TodaySummaryProjection`, `TimeBlockSummaryProjection`, `PluginHostContributionsEngine.kt:69–87`);
  unauthorized `{{host.*}}` tokens replaced with `[Projection redacted: permission not granted]`.
  V1 writes: none direct — `HostCommandBroker` stages proposals (3/60 s/plugin rate limit :20–21).
  V2 reads: `buildScopedCairnSnapshot` capped title-level lists (goals ≤50, timeblocks ≤60,
  habits ≤50, learning ≤30+30+20, reminders ≤30 title+time, insights 5 aggregates
  `PluginWorkspaceV2Engine.kt:136–241`); journal/PIN/credentials/alarm internals structurally absent.
  V2 writes only via user-approved pending actions.
- **Signing/provenance: none.** `provenance`/`signatureStatus` are free strings; SHA-256 sums are
  self-asserted (protect post-install tampering via registry-pinned hash + load-time re-verification).
  Codebase states: "Third-party package cryptographic signature verification is not yet enabled"
  (`PluginSchemaAndProfile.kt:4168`). AI drafts force-stamped `ai_draft_local_unsigned`.
- **Failure isolation:** install smoke-test gate; structured errors instead of host crashes;
  slot clipping to budgets; V1 auto-quarantine at 3 failures; Cxext at 2; corrupt package ⇒
  quarantine on next load. **No V2 automatic quarantine exists.**
- **Deep links:** no external `plugin://` VIEW intent (manifest registers only `cairn://auth/callback`);
  internal routes sanitized by `CairnDeepLinkSanitizer` (`MainActivity.kt:150–169`), length ≤124,
  regex `^plugin://[a-z0-9][a-z0-9._-]{1,63}(/[a-z0-9][a-z0-9._-]{0,47})?$`; V2 handler additionally
  requires installed+enabled+`deep_link` placement.

## E. Reusable extension-point seams elsewhere

| Seam | Evidence | Registrable today? |
|---|---|---|
| V1 host slots (10 `PluginSlotId`s) | `PluginSchemaAndProfile.kt:229–299`; budgets `PluginHostContributionsEngine.kt:51–66` | **Yes** (closed enum) — the real contribution registry |
| V2 placements (`dedicated_screen`, `today_card`, `nav_pin`, `quick_action`, `deep_link`) | `PluginWorkspaceV2Models.kt:114–128` | Yes for V2 |
| V2 scoped-snapshot broker pattern | `PluginWorkspaceV2Engine.kt:136–241` | Best template for a unified capability broker |
| Pending-action approval queue (×2 implementations) | `PluginWorkspaceV2Models.kt:396`; `PluginHostContributionsEngine.kt:463` | Yes |
| AI gateway registries (PROVIDERS/SCOPES×7/TASKS×10) | `domain/AiGatewayEngine.kt:181–354` | Shape reusable; closed lists |
| Capture inbox classification (closed enum, pure transitions) | `domain/CaptureInboxEngine.kt` | Function-shaped seam; not open |
| HomeLayoutEngine sections (24, `hideable`/`hideWiredInUi` honesty flags) | `domain/HomeLayoutEngine.kt` | Not registrable (static list); honesty pattern worth copying |
| GrowthHub registry (14 hubs, closed enum) | `ui/SanctuaryViewModel.kt:209–224`; `domain/TodayNavigationEngine.kt` | Closed |
| Deep-link sanitizer / route allowlists (3 places to add a route: `SanctuaryRoute`, nav graph, `supportedRouteIds`) | `MainActivity.kt:150`; `TodayNavigationEngine.kt:104–112` | Closed sets |
| `AppState.userSettings` JSON blob as namespaced-settings seam | `domain/Models.kt:1635` | De-facto seam (e.g. HomeLayout prefs) |
| Custom taxonomies precedent (`SharedTag`, `CategoryTag.isCustom`, `customCategories`) | `domain/Models.kt:580,1053,1595,1628` | Host entities only; plugins have own field schemas |
| Package precedents: `.clx` learning packs, curated-resource staged import | `domain/ClxLearningEngine.kt`; `domain/CuratedResourceImportEngine.kt` | House pattern: strict-JSON package + validator + staged preview/commit |
| VM-as-extension-host (per-domain `SanctuaryViewModel*.kt` extension files) | `ui/SanctuaryViewModelPlugins.kt` etc. | De-facto module system |

## F. Build/release constraints

- Single module `:app` (`native/settings.gradle.kts:23`); no library/dynamic-feature modules.
- `namespace="com.selfcarehero.nativeapp"`, `applicationId="io.github.mobinis.cairn"`, `minSdk=26`,
  `targetSdk=36`, `compileSdk=36`, `versionCode=37`, `versionName="3.6.0"` (`build.gradle.kts:118–126`);
  AGP 8.7.3, Kotlin 2.0.21, KSP, Compose BOM 2024.12.01, Navigation Compose 2.8.4 (not Nav3),
  Room 2.6.1 schema v5, WorkManager 2.10.0. No script engine / DexClassLoader / dynamic-code deps.
- Release R8 + shrink resources; ProGuard keeps serializers for `domain.**`, `plugins.**`,
  `alarms.**` — new serialized types **must** live in kept packages or keeps must be added.
- **Play-policy implication:** downloading/loading executable code would violate Google Play
  dynamic-code policy. Extensions must remain *data* evaluated by host interpreters — native
  extensions are therefore build-time (compiled into the release/AAB), never runtime-loaded code.

## G. Gaps vs a universal platform (design inputs)

1. **Fragmentation:** 4 formats + 2 editors + `.clx`; 3 capability vocabularies; 2 registries + vault map.
2. **Stale host profile** `3.5.0/36` vs app `3.6.0/37`; semver range declared but equality-enforced.
3. **Nominal versioning:** V2 `formatVersion` never validated; V2 downgrades silent; V1 migrations are tag-only (schema bump, no transforms).
4. **No dependency/conflict model**; slot contention = budget clipping in registry order.
5. **Single-deep lossy rollback** (V1 + V2 snapshots overwritten); V2 merge keeps orphaned collection data invisibly.
6. **No signing/publisher identity** (self-asserted SHA-256 only).
7. **Uneven capability enforcement:** Cxext grants several caps with no runtime effect; V2 has no auto-quarantine.
8. **No aggregate budgets:** per-plugin caps exist; cross-plugin totals unbounded; `pluginIoDispatcher` single-threaded.
9. **Thin diagnostics:** no per-plugin log sink/screen (V1 record fields only; V2 none).
10. **No discovery/distribution** beyond bundled assets/templates/SAF import.
11. **Backup/restore hole:** plugin stores excluded from encrypted backup.
12. **Drift:** legacy `today_quick_action` slot id; Cxext advertises 9 ops implements 4; decorative Cxext `MAX_*` constants.

## H. Open questions (resolved in the integration spec)

Convergence format, Cxext merger, unified capability vocabulary, dependency/conflict policy,
signing model, versioning policy, host-profile single-source, aggregate budgets, background
triggers vs protected boundaries, backup inclusion, diagnostics contract, AI-draft interchange.
Decisions: see `H_UNIVERSAL_EXTENSION_PLATFORM_SPEC.md` §2 and the campaign task board.
