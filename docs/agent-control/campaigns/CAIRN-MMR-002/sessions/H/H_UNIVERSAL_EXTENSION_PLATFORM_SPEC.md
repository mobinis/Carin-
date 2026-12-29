# Universal Extension Platform — Specification (Session H, 2026-12-29)

Status: **specified, not yet implemented** (implementation tasks in
`11_IMPLEMENTATION_TASK_BOARD.md`). Evidence base: `H_EXTENSION_PLATFORM_AUDIT.md`.
The Cairn Master Manager Specification remains the product source of truth; this document
specifies the amendment's extension platform against the *actual* codebase.

## 1. Vision restated as architecture

A stable core + registrable capabilities. Extensions are **data** (validated JSON packages)
interpreted by host engines — never downloaded code (Google Play dynamic-code policy +
the repo's existing deny-by-default posture). Richer native capabilities ship **inside the
release/AAB as compile-time native extensions** (§8), never runtime-loaded.

## 2. Decisions (integration owner, 2026-12-29)

| ID | Decision | Rationale (evidence) |
|---|---|---|
| D-EXT-1 | **Canonical format = Extension Format v3**, a single-file JSON package evolved from the V2 Workspace model (placements, collections, workflows, scoped-snapshot broker, pending-action approvals), hardened with V1-grade validation (checksums, quotas, graph checks, transactional lifecycle, quarantine, smoke test). | V2 is the de-facto future in the Hub UI (`PluginHubV3Screen`); V1/S2 has the mature validator/lifecycle. Neither alone suffices (audit §G). |
| D-EXT-2 | **Dual-run migration:** v3 ships alongside V1/V2/Cxext runtimes; V1 ZIP and S2 imports convert to v3 via documented, lossy-if-necessary mappers (existing S2→V1 normalizer pattern). A format is retired only after its importer + installed-data migration ship and verify. | Installed user data exists in `cairn_plugins_v1`, `cairn_plugins_v2`, and the vault blob (Cxext). No silent data loss. |
| D-EXT-3 | **`.cxext` merges as the `trigger` extension kind** of v3 with `stateTier="vault"` (state stays in `AppState.cxextState`, hence backed up); file-tier extensions use `stateTier="isolated"` (namespaced files). | Preserves Cxext's backup property while unifying registry/capabilities. |
| D-EXT-4 | **One capability vocabulary** (`cairn.*` read/write + risk levels, from V2) with mechanical mappings from V1 (15) and Cxext (8). Broker = V2 scoped-snapshot pattern generalized; every grant enforced at read-build time *and* at write-approval time. | Three vocabularies today (`plugin.storage` ×3 with different semantics). |
| D-EXT-5 | **HostCompatibilityProfile generated from `BuildConfig`** (`VERSION_NAME`/`VERSION_CODE`); declared semver ranges honored as ranges (fixing the stale `3.5.0/36` hardcode and exact-equality API check). | Audit §B.1/§G.2 — gating currently compares against a frozen 36 forever. |
| D-EXT-6 | **Versioning enforced:** `formatVersion` validated (v2 packages accepted until retired); `versionCode` monotonic on update (downgrade only via explicit rollback); multi-generation rollback retention (last 3 snapshots); real migration transforms declared per package (`migrations[]` with typed steps, replacing tag-only bumps). | Audit §G.3/§G.5. |
| D-EXT-7 | **Dependency/conflict model:** manifest may declare `requires: [{id, versionRange}]` and `conflictsWith: [id]`; slot contention resolved by declared `priority` then budget clipping (current V1 behavior preserved as fallback). `pluginId` collision across sources = explicit conflict error at staging, never silent replace. | Audit §G.4. |
| D-EXT-8 | **Signing stays honest-unsigned for local packages** (`provenance`/`signatureStatus` preserved, dev-warning banner retained); no fake verification. Publisher keys/trust store are out of scope until a distribution channel exists. SHA-256 pinning + load-time re-verification + quarantine remain the integrity mechanism. | Audit §D (codebase already states signature verification is not enabled). |
| D-EXT-9 | **Aggregate budgets:** per-extension quotas (existing) **plus** host-wide ceilings: max active extensions rendering per surface (slot budgets extended to all placements, incl. V2 `today_card`), max total extension state bytes, max plugins installed. Inactive extensions execute nothing (lazy activation on placement/deep-link/schedule trigger only). | Audit §G.8. |
| D-EXT-10 | **Backup inclusion:** extension packages + state (both tiers) join encrypted backup export; restore re-stages and re-validates (never blindly activates). Until this ships, Hub must warn that extensions are excluded from backup. | Audit §C.5/§G.11. |
| D-EXT-11 | **Diagnostics contract:** every installed extension exposes last-N structured errors, quarantine reason, budget usage, and lifecycle history in Hub; `PluginTestRunner` conformance fixtures become a required install gate (beyond today's smoke *render*). | Audit §G.9. |
| D-EXT-12 | **Background triggers stay in-app/UI-triggered** (no WorkManager/alarm scheduling for extensions) — the protected-boundary rule (no alarm/Direct-Boot adjacency) is not re-opened by this platform. `optional_daily_schedule` evaluates on app foreground when the date changes. | AGENTS.md protected invariants; audit §D. |
| D-EXT-13 | **AI authoring** continues via `.bloomdraft.json` + Export Context pack, force-stamped unsigned, human-approved before activation; `contextVersion` mismatch becomes an *error* once v3 stabilizes. AI-generated packages are previewable/editable drafts, never auto-installed. | Existing `PluginDraftImporter` posture (§B.3). |

## 3. Extension Form
...[truncated 16697 chars]