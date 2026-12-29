# Shared Architecture & Integration Map — Extension Platform × Development Modules (2026-12-29)

Canonical companion to `sessions/H/H_UNIVERSAL_EXTENSION_PLATFORM_SPEC.md` and
`sessions/I/I_PDM_ECOSYSTEM_SPEC.md`. Evidence: Session H/I audits in their session folders.

## 1. Ownership (single ownership per concern — no duplicate systems)

| Concern | Owner | Notes |
|---|---|---|
| Registration/discovery, install lifecycle, compatibility, diagnostics | **Extension platform** (`plugins/` + VM surfaces) | One registry for all kinds (V1/V2/Cxext/v3 during dual-run; v3 canonical after migration). |
| Capability vocabulary + permission broker + pending-action approvals | **Extension platform** | `cairn.*` unified vocabulary (D-EXT-4); enforcement at read-build and write-approval. |
| Namespaced storage tiers (isolated files / vault state) | **Extension platform** | `stateTier` per package; backup inclusion per D-EXT-10. |
| Navigation/placement registration (slots+placements) | **Extension platform** + shell (`MainActivity`, `TodayNavigationEngine`, `CairnDeepLinkSanitizer`) | New destinations registered in all three places (route enum, nav graph, supported ids). |
| Development Module domain contract (structure, progress, evidence mapping) | **PDM layer on the platform** (`kind="development_module"` validator + renderer composition) | Stricter validator profile + evidence bridge; no separate store/registry/manager. |
| Canonical records (tasks, goals, timeblocks, learned items, notes, reminders) | **Cairn core engines** (`AppState` + domain engines) | Extensions/modules reference by id; writes only via approval queue into `updateStateLocked`. |
| The 14 Transformation Domains, WL-16, PD-6, legacy-12 | **Existing engines, untouched** | Preservation matrix in `11_FEATURE_PRESERVATION_AND_MIGRATION_MATRIX.md`. |
| Design system, accessibility, semantics | **Core UI** (`ui/theme`, sanctuary primitives) | Extensions compose host blocks only; zero raw colors/weights outside theme. |
| AI gateway transport/scopes | **Core** (`AiGatewayEngine`) | New scoped capability added to the closed scope list by platform task; no extension can widen scopes. |

## 2. Layer diagram (text)

```
Core shell (5 spaces, dock, nav graph, deep-link sanitizer)
  ├─ Host surfaces: Today cards, Growth sections, Insights tools, Settings sections,
  │   TimeBlocking companions, Search providers, plugin detail slots, nav-pin/quick actions
  ├─ Canonical engines: Plan / Learn / Vault / You / HomeLayout / Capture / AI gateway
  └─ Extension platform (plugins/)
       ├─ Format v3 packages (canonical) ── validator ── staged install ── lifecycle mgr
       ├─ Importers: V1 ZIP, S2 graph, V2 JSON, .bloomdraft, Studio V3 (→ v3)
       ├─ Interpreters: screen/workflow/trigger engines (bounded, AST-only)
       ├─ Capability broker: scoped snapshots (reads) + pending-action queue (writes)
       ├─ Stores: isolated files (cairn_extensions_v3/) · vault tier (AppState.cxextState legacy)
       └─ Kinds: widget/tool · workflow · trigger · content_pack · appearance_pack ·
                 development_module (PDM profile adds domain contract + evidence bridge)
Native extensions (build-time only): compile-time registry → shipped in AAB; no runtime loading.
```

## 3. Integration map (extension point → host seam → file)

| Extension point | Host seam (today) | Unification |
|---|---|---|
| `home.card`, `quick.action` | `BoundIsolatedHostSlotSection` on Today (`TodayScreen.kt:3103,3109`); V2 `today_card` placement (`TodayScreen.kt:3123`) | v3 placements reference the same slot ids; V2 placements map 1:1. |
| `growth.hub`, specialist hubs | `GrowthScreen.kt:344,351`; V1 slots | Same; GrowthHub enum stays closed (modules surface *inside* hubs/You, not as hubs in v1). |
| `insights.tool` | `InsightsScreen.kt:1906` | Same. |
| `time_block.companion` | `TimeBlockingScreen.kt:791` | Same. |
| `settings.section` | `SettingsScreen.kt:998` | Same. |
| `search.provider` | federated search (`PluginHostContributionsEngine.kt:423`) | Indexed module/extension records join via platform search provider. |
| `approved.plugin.detail` | plugin detail screen | Hub detail. |
| `dedicated_screen` / `deep_link` | `plugin://` sanitizer + V2 handler | v3 `screens[]` + `plugin://<id>/<screen>`; sanitizer regex already fits. |
| `nav_pin` / `quick_action` | MainActivity sheet (:1256) | v3 placements. |
| Triggers (Cxext) | `CxextPlatformEngine.evaluateRule` in-vault | v3 `trigger` kind, `stateTier=vault`; ops implemented honestly (enforce or prune advertised ops). |
| Development Module home | **New**: You → Develop module list + module landing (composed screens) | PDM profile; links to Plan/Learn/Vault/Home/Evidence per I-spec §4. |
| AI context/tools | `AiGatewayEngine` TASKS/SCOPES + `buildScopedCairnSnapshot` broker | New scope `development_modules`; tasks unchanged in v1. |

## 4. Dual-run & migration summary

1. v3 format + validator + store ship **additively**; V1/V2/Cxext keep working (importers convert *into* v3 on demand).
2. Installed-package migration is user-driven via Hub ("convert" action) with orphaned-data preservation (V1 flows generalized); automatic conversion only for bundled samples.
3. A legacy runtime is deleted only in the task that removes its importer *and* ships installed-data migration + rollback, verified by conversion tests over the bundled samples and fixtures.
4. Backup inclusion (D-EXT-10) lands before any legacy store is retired.

## 5. Protected invariants (unchanged by this architecture)

Room schema v5; backup encryption; PIN/biometric + Keystore; Direct Boot alarm storage;
manifest exported components/permissions; app identity `io.github.mobinis.cairn`; release
signing. Extensions/modules never touch these surfaces (capability denylists + validators
already enforce; v3 keeps the denylists verbatim).

## 6. Cross-references

- H spec: decisions D-EXT-1…13, manifest/capability/lifecycle contracts, Studio/Manager UX, budgets.
- I spec: decisions D-PDM-1…8, module contract, creation/lifecycle UX, representative module.
- Preservation/migration: `11_FEATURE_PRESERVATION_AND_MIGRATION_MATRIX.md`.
- Sequenced work: `12_IMPLEMENTATION_TASK_BOARD.md`.
