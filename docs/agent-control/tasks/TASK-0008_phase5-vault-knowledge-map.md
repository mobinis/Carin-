# TASK-0008 — Phase 5: Vault Knowledge Studio & Focused Knowledge Map

- **Task ID:** `TASK-0008`
- **Phase:** Phase 5 — Vault
- **Status:** `BLOCKED`
- **Dependencies:** `TASK-0004` (`BLOCKED`), `OQ-0007` (canonical data/storage mapping for Vault notes, resources, collections, typed relationships, AI provenance, and companion stores / state vault)
- **Source-of-truth references:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (§1.6, §4.4, §5, §6.3, §6.7, §7, §10.2, §11 Phase 5, §12; Atlas pp. 256–262 / 328–334), `docs/agent-control/02_SPEC_TRACEABILITY.md`, `docs/agent-control/05_FINDINGS_REGISTER.md` (`FND-0010`), `docs/agent-control/09_OPEN_QUESTIONS.md` (`OQ-0007`)

> Note: Phase 0 is strictly read-only. This specification is an implementation blueprint for a future approved turn; no application source files have been modified. Exact numeric color, typography, spacing, and motion tokens remain open design-token work (`OQ-0003`) and are intentionally not invented here.

## What
Deliver Vault as Cairn's approved **hybrid knowledge studio + expressive knowledge world** spanning **Explore**, **Capture**, **Notes**, **Collections**, **Connections**, **Knowledge Map**, and **Recent**. Preserve all existing Vault records, attachments, search, filters, relationships, map behavior, and plugin routes while enforcing canonical item identity, non-destructive edge deletion, clear distinction between user-confirmed/AI-suggested/system-derived relationships, and an accessible list alternative to the Knowledge Map.

## Where
- **Confirmed navigation entry points (`native/` `MainActivity.kt`):**
  - `VAULT` route (`composable(...)` at line `807`)
  - `PLUGINS` route (line `966`), `PLUGIN_DETAIL` route (line `976`), `PLUGIN_EDITOR` route (line `983`)
  - Deep-link & navigation guards in `MainActivity.kt`: `plugin://` regex (line `153`), `sanitizeNavExtra` (lines `184`, `222`), `EXTRA_OPEN_ROUTE` (line `234`), `isNavGraphReady` (line `412`), `BackHandler` (line `616`)
- **Confirmed engine:** `MindMapEngine.kt` (1,214 lines, 12 top-level declarations; exact package subdirectory must be confirmed when claiming).
- **Confirmed Room v5 tables (`5.json`, 0 declared foreign keys):** `companion_stores`, `state_vault`, `ecosystem_feed` (verify exact ownership of Vault records vs `OQ-0007` before coding; do not invent table columns or extra files).
- **Confirmed historical API 35 clue:** PDF pp. 25, 279 / 351 notes historical AI/SSRF/plugin assertion failures in API 35 instrumentation (45-test clue; must be re-verified against live CI/device).

## Why
The approved specification (§1.6, §4.4, §6.3, §6.7, §7.1) requires Vault to remain a dependable, practical knowledge workspace—not merely a decorative graph—where capture creates one canonical item, collections organize without duplicating, relationships remain visibly typed by provenance (**user-confirmed**, **AI-suggested**, **system-derived**), removing an edge never deletes connected records, and large graphs never degrade device responsiveness. Because `5.json` has 0 declared foreign keys (`FND-0010`) and storage mapping is open (`OQ-0007`), Vault changes are blocked until `OQ-0007` and `TASK-0004` are resolved.

## Current behavior
- `MainActivity.kt:807` hosts the `VAULT` route; `PLUGINS` (`966`), `PLUGIN_DETAIL` (`976`), and `PLUGIN_EDITOR` (`983`) are registered with `plugin://` URI validation (line `153`).
- `MindMapEngine.kt` (1,214L, 12 top-level declarations) exists in the native codebase.
- Persistence relies on Room DB v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) including `companion_stores`, `state_vault`, and `ecosystem_feed` with **0 declared foreign keys**.
- Current runtime behavior, graph performance on large datasets, offline/sync conflict behavior, and status of historical AI/SSRF/plugin assertion failures are **NOT VERIFIED** locally (`FND-0001`).

## Target behavior
1. **Explore & Recent:** Practical home with search, pinned items, recent items, quick entry points, and suggested connections (clearly labeled if AI-generated).
2. **Capture:** Quick capture, full capture, share-in/import (preserving original URL/metadata), drafts, and unorganized inbox state—never forcing classification before save. Universal Create routes here for canonical Vault items.
3. **Notes:** Calm, text-first editor, detail view, attachments, backlinks, revision history (where currently supported), and templates. Backlink removal never deletes target records.
4. **Collections:** Library, detail, create/edit, archive/restore, and nested grouping **only where existing source supports it**. Collections hold references, never copies.
5. **Connections:** Manual relationship editor plus optional AI suggestions and system-derived links. Three visually and semantically distinct states: **user-confirmed**, **AI-suggested** (approve/edit/reject/undo required), and **system-derived**. Deleting an edge never cascade-deletes either endpoint.
6. **Knowledge Map:** **Focused neighborhood exploration by default**, with deliberate neighbor expansion, optional full-network overview, filters (type, space, connection state, date, pinned where supported), node inspector opening canonical records, and an **always-available accessible list/search alternative**. Avoid continuous physics animation for full graphs when not actively exploring.
7. **AI assistance:** Optional summaries, tagging suggestions, duplicate-comparison candidates, and connection suggestions with explicit accept/edit/reject/undo and visible provenance/consent boundary.
8. **Plugins preservation:** Keep `PLUGINS`, `PLUGIN_DETAIL`, and `PLUGIN_EDITOR` routes and strict `plugin://` URI/SSRF validation intact; never weaken security guards.

## Visual spec
- Follow the approved Cairn visual direction: warm ivory/soft-stone light foundation, charcoal dark foundation (not pure black), coordinated lavender/mint/peach/sky-blue/soft-yellow accents, intentional cards/glass/gradients, constellation/network motifs reserved selectively for relationships and Knowledge Map.
- Exact numeric hex values, font family, type scale, spacing, radii, elevation, and motion timings are **NOT approved** and must come from `TASK-0004` / `OQ-0003`.
- **Explicitly excluded PDF placeholders:** Do NOT copy `Veen`/`Vren Garden`, `Yoorledge`, `Plus Jakarta Sans`, `Playfair Display`, `Inter`, `Poppins`, static bottom nav bars, or unapproved hex swatches from concept boards.
- Notes and resource lists remain clean, readable, and text-first; graph visuals must never obscure titles or block list access.

## Interaction spec
- Users can capture quickly into an unorganized inbox, later move to a collection/add tags/add manual links, and reference the same canonical Vault item from Plan projects, Learn paths, or You goals without cloning.
- Rejecting an AI-suggested edge persists rejection state so reopening Vault does not silently re-confirm or promote the suggestion.
- Navigating from a focused Knowledge Map node to a linked Learn/Plan/You record and pressing **Back** restores prior map focus, selected node, and active filters where practical (PDF §6.7).
- Share-in/import and external URL checks enforce strict URI parsing and SSRF protections.
- Double-tapping save on quick capture must not create duplicate records.

## State spec
Cover all required PDF §9 and §4.4 states:
- Empty Vault, empty graph, empty collection, no search results.
- Unsaved draft & offline capture recovery; save-in-progress/success/failure + retry.
- Offline edit + reconnect with concurrent update → **surface conflict explicitly; never silently overwrite**.
- Broken external link, missing attachment, attachment permission failure, unsupported file.
- Duplicate resource suggestion with side-by-side comparison before any user-initiated merge.
- Deleted/archived linked endpoint node (including while focused in map).
- Large graph / slow rendering / low-RAM degraded mode favoring focused neighborhood + list alternative.
- AI unavailable, malformed output, stale suggestion after source edit, consent revoked.
- Privacy-restricted content excluded unless user privacy settings permit.

## Responsive spec
- Phone-first single-column notes/capture/collections with comfortable scrolling and IME-safe rich-text/note editor (`imePadding()` inside inner container).
- Respect edge-to-edge insets and floating expandable dock clearance without double padding.
- Graph controls (Focus / Expand / Full network / List, filters, node inspector sheet) remain reachable on compact widths without covering the active node or colliding with system gestures.
- Support Comfortable, Compact, and Spacious density modes where compatible with settings without clipping rows or reducing touch targets below 48dp.
- On wider screens/tablets, support split list/map + node inspector only where compatible with `androidx.navigation.compose` `2.8.4`.

## Data spec
- **Primary owner:** Vault owns notes, collections, knowledge relationships, and Vault-captured resources (external learning resource owner reconciled via `OQ-0007` so zero duplicates exist with Learn).
- **Relationship integrity (PDF §7.1):** Canonical IDs + typed references; validate target type and existence before creating an edge; prevent duplicate edges where not meaningful; store provenance (`user-confirmed`, `AI-suggested`, `system-derived`) and acceptance/rejection state; removing an edge **never** cascade-deletes endpoint records.
- **No speculative Room schema changes:** Do not alter `5.json` / schema version `5` without resolving `OQ-0007`, writing a forward migration + rollback/recovery plan, and verifying regenerated schema output via build tooling (`AGENTS.md §5`, PDF §7.2).

## Compatibility
- Preserve `applicationId = "io.github.mobinis.cairn"`, `minSdk = 26`, `compileSdk`/`targetSdk = 36`, Kotlin `2.0.21`, Room `2.6.1`, Nav Compose `2.8.4`.
- Preserve `VAULT` (`MainActivity.kt:807`), `PLUGINS` (`966`), `PLUGIN_DETAIL` (`976`), `PLUGIN_EDITOR` (`983`), `plugin://` regex validation (line `153`), and `sanitizeNavExtra` (lines `184`, `222`).
- Preserve existing `MindMapEngine.kt` saved node/edge data formats and backwards compatibility with historical notes/attachments/companion stores.
- Zero WebView introduction; maintain offline-first local storage and strict SSRF/URI validation.

## Accessibility
- Provide an **always-accessible list and search alternative** to the Knowledge Map so every node, connection, provenance label, and action works cleanly with TalkBack and keyboard/focus navigation.
- Differentiate confirmed, AI-suggested, and system-derived edges using text/icons/line styles—never color alone.
- Maintain contrast in warm light and charcoal dark themes, minimum 48dp touch targets, font scaling `0.85f..2.0f` without clipping note metadata or filter chips, and `reducedMotion` mode disabling non-essential graph motion.

## Edge cases
- Reject an AI-suggested graph edge, close and reopen Vault → verify it remains rejected / not confirmed.
- Archive a Vault resource referenced by multiple Plan projects and Learn lessons → endpoints survive and display an archived/unavailable-reference indicator.
- Delete one relationship edge → both endpoint records and all other relationships remain intact.
- Navigate from Knowledge Map node to Learn/Plan/You record and press Back → restore focused node, neighborhood, and filters.
- Capture/edit offline, reconnect with a conflicting update → surface conflict clearly; zero silent overwrite.
- Malformed `plugin://` or SSRF-risk URL passed via deep link, share-in, or plugin editor → safely rejected without crashing or fetching unsafe hosts.
- Very large graph (hundreds/thousands of nodes/edges) or sparse/zero/malformed edges → no continuous physics freeze; focused view + list alternative remain responsive.
- Private reflection linked or queried via Vault search/connections → privacy boundary enforced consistently.
- Process death during note editing or capture → recover unsaved draft safely.

## Acceptance criteria
- `OQ-0007` storage/ownership mapping is recorded in `04_DECISION_LOG.md` before coding starts.
- All existing Vault records, attachments, `MindMapEngine.kt` data, and plugin routes are preserved without loss or Room v5 invariant violation.
- Confirmed, AI-suggested, and system-derived connections are visually and semantically distinct; rejected AI edges stay rejected across restarts.
- Deleting a relationship never deletes endpoint records; archiving a resource never breaks referencing projects/lessons.
- Focused graph + full-network overview + accessible list alternative all function cleanly, and Back navigation from a linked record restores map focus.
- Historical AI/SSRF/plugin security checks are re-verified with passing regression tests on real CI/device.

## Verification plan
- **Unit/Robolectric (`native/`):** Run `:app:testDebugUnitTest` covering `MindMapEngine` edge provenance/rejection persistence, non-destructive edge deletion, duplicate-edge prevention, draft/offline conflict handling, `plugin://` URI/SSRF validation, and Vault→cross-space→Back state restoration.
- **Static & Lint:** Run `:app:lintDebug -Pandroid.lint.checkTestSources=false`, `python3 native/scripts/check_kotlin_syntax.py native/app/src`, `python3 native/scripts/check_static_quality.py`, and `bash scripts/quality/run-qa.sh --tier 1`.
- **Device/Emulator (API 34+/35):** Verify API 35 instrumentation tests including AI/SSRF/plugin assertions (historical PDF clue), large-graph performance profiling, offline capture + conflict recovery, process death during note editing, light/charcoal dark themes, font scales `0.85f..2.0f`, `reducedMotion`, and TalkBack/ATF checks on the list alternative. Report honestly as `PARTIALLY VERIFIED` whenever JDK/SDK/emulator are unavailable.
