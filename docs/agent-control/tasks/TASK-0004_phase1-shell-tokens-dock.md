# TASK-0004 — Phase 1: Shared Application Shell, Design Tokens & Floating Expandable Dock

- **Task ID**: `TASK-0004`
- **Phase**: Phase 1 — Shared shell and design-system foundation
- **Board Status**: `BLOCKED`
- **Dependencies**: `TASK-0002`, `OQ-0003`
- **Blocking Open Questions**: `OQ-0003` (finalized numeric color hex tokens, Option A font family + license audit, spacing/elevation/motion token approval, and density-mode compatibility check)
- **Related Requirements**: `CAIRN-REQ-0001`, `CAIRN-REQ-0002`, `CAIRN-REQ-0003`, `CAIRN-REQ-0004`, `CAIRN-REQ-0005`, `CAIRN-REQ-0023`
- **Related Findings**: `FND-0011`, `FND-0012`, `FND-0014`, `FND-0018`
- **Related Decisions**: `DEC-0004`, `DEC-0006`, `DEC-0007`, `DEC-0011`
- **Source Scope Boundary**: Shared Compose theme/tokens, shell chrome, floating expandable five-space dock, Universal Create entry surface (routing only to existing canonical create workflows), global search entry point, Back-stack/overlay priority, and shared empty/loading/offline/error patterns. **NO Room schema changes** and **NO replacement of existing workspace feature logic**.

## What

Establish Cairn's shared visual and navigation foundation for the five first-class spaces (`Home`, `Plan`, `Learn`, `Vault`, `You`) without breaking any of the 15 existing `MainActivity.kt` NavHost routes or duplicating canonical record creation workflows.

## Where

- Navigation & entry shell: `native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt` (1,806 lines; 15 `composable(...)` routes: `TODAY` L752, `PLAN` L770, `LEARN` L789, `VAULT` L807, `YOU` L825, `REFLECT` L843, `URGE` L862, `TIME_BLOCK` L876, `GROWTH` L893, `INSIGHTS` L916, `REMINDERS` L934, `SETTINGS` L943, `PLUGINS` L966, `PLUGIN_DETAIL` L976, `PLUGIN_EDITOR` L983; guards: `plugin://` regex L153, `sanitizeNavExtra` L184/L222, `EXTRA_OPEN_ROUTE` L234, `requiresAppLaunchPin` L370/L386/L404, `isNavGraphReady` L412, `BackHandler` L616, `LaunchedEffect` L620–621/L651–653)
- Shell chrome & feedback: `AppShellChrome.kt` (`FloatingToastBanner` L1154–1250)
- Theme presets & accessibility settings: `ThemePresets.kt` (`NordicDarkBg = #0B0F17`, `fontScaleFactor` `0.85f..2.0f`, `reducedMotion`)
- Note: Confirm exact relative package paths under `native/app/src/main/java/com/selfcarehero/nativeapp/` before editing. Do not introduce `ai_hub` as a dead route (`FND-0018`, comment only at `WholeLifeDomainCatalog.kt:46`).

## Why

The approved Phase 4.8 blueprint (PDF pp. 4, 6–8, 15–16, 18, 225–227/297–299, 276–277/348–349) requires one cohesive, warm, expressive shell before upgrading individual workspaces. Currently `ThemePresets.kt` uses `NordicDarkBg = #0B0F17` (near-black rather than charcoal dark foundation, `FND-0011`), and the floating expandable five-space dock, Universal Create routing surface, and unified Back-stack priority order need source-backed consolidation without resetting existing user theme preferences.

## Current behavior

- `MainActivity.kt` defines 15 `composable(...)` routes with PIN lock, `plugin://` URI regex validation, `sanitizeNavExtra`, `EXTRA_OPEN_ROUTE`, `isNavGraphReady` guard, and `BackHandler`.
- `ThemePresets.kt` provides theme presets including `NordicDarkBg = #0B0F17`, configurable `fontScaleFactor` (`0.85f..2.0f`), and `reducedMotion`.
- `AppShellChrome.kt` contains shared shell chrome including `FloatingToastBanner` (L1154–1250).
- `ai_hub` is referenced only in a comment at `WholeLifeDomainCatalog.kt:46`, not in the live NavHost.

## Target behavior

- **Design tokens & themes**: Warm ivory / soft-stone light foundation and charcoal dark foundation (NOT pure black `#000000` or near-black `#0B0F17` as default dark surface), coordinated pastel family (lavender, mint, peach, sky blue, soft yellow) with accessible on-color pairs and restrained semantic colors. Preserve existing user theme selections without resetting preferences.
- **Typography**: Option A personality (fun, easygoing, welcoming; readable first). Exact font family selected and license-audited under `OQ-0003` before code merge.
- **Density modes**: Support `Comfortable`, `Compact`, and `Spacious` if compatible with existing settings architecture without breaking 48dp touch targets or text legibility.
- **Floating expandable dock**: Compact when collapsed; expands upward into the five-space grid (`Home`, `Plan`, `Learn`, `Vault`, `You`). Selecting a destination navigates and collapses the dock. Outside tap dismisses without navigation. Android Back closes the expanded dock before navigating away.
- **Universal Create surface**: Globally reachable, context-aware suggestions per active space, yet allows cross-space creation. **Must route directly into existing canonical workflows**—never create a parallel "quick task" or "quick note" store.
- **Global search entry & notification entry**: Accessible from the shared shell, preserving source-owned rules and privacy boundaries.
- **Android Back priority order**: (1) topmost modal/dialog/sheet -> (2) expanded dock -> (3) focused panel/detail overlay -> (4) child screen to parent -> (5) workspace history -> (6) app history/exit.
- **Shared exceptional-state primitives**: Consistent loading/skeleton, empty (with useful next action), offline/read-only, partial/stale, save-in-progress/failure/retry, unsaved-draft, invalid-input, permission-denied, and recovery patterns.

## Visual spec

- Direction: *"A living world on the surface. A powerful life OS underneath."* Expressive visual richness (cards, purposeful translucent/glass overlays, gentle gradients, soft shadows, cohesive illustrations) is welcome where it supports hierarchy and readability.
- Anti-directions: no pure-black default dark mode, no neon cyberpunk, no indiscriminate blur/glass reducing contrast, no childish toy UI.
- **Strict placeholder exclusion**: DO NOT copy generated PDF mockup fonts (`Plus Jakarta Sans`, `Playfair Display`, `Inter`, `Poppins`), unapproved hex swatches (`#885CF6`, `#10B981`, `#3B82F6`, `#F59E0B`, `#F8FAFC`, `#374151`, `#8E73D6`, `#7FBFA3`, `#79AEE3`, `#F2A98B`, `#F4D58D`), static bottom nav bars, or lotus/stone-stack logos. All exact numeric tokens must be finalized and contrast-checked under `OQ-0003`.

## Interaction spec

- Dock tap toggles expanded five-space grid upward; destination tap navigates once (debounce rapid double taps) and collapses dock; scrim/outside tap dismisses without route change.
- Active destination is indicated via icon/label/shape/weight in addition to color (non-color-only).
- Dock respects edge-to-edge system bars and `imePadding()`, never obscuring FABs, text inputs, timeline controls, or primary actions.
- Universal Create presents active-space contextual actions first with cross-space types reachable in the same sheet; closing preserves unsaved context cleanly.
- Deep links validate route and arguments via `plugin://` regex and `sanitizeNavExtra` before navigating; unknown/malformed inputs fail safely without bypassing `requiresAppLaunchPin`.

## State spec

- Dock state (`collapsed` / `expanded`) survives simple recomposition and resets safely when navigating or dismissing; overlay/modal depth strictly controls Back handling.
- Existing `ThemePresets.kt` persisted preferences remain intact on upgrade (additive tokens only).
- `isNavGraphReady` continues guarding early intents and deep links before NavHost attachment.
- Reduced-motion setting disables decorative motion/transitions while keeping clear instant state feedback.

## Responsive spec

- Edge-to-edge Compose layout (`targetSdk = 36`, insets applied once without double padding).
- Phone compact widths: collapsed dock stays compact above system gesture bar; expanded 5-space grid fits comfortably without horizontal clipping at `fontScaleFactor` up to `2.0f`.
- Tablets/foldables/landscape: adapt navigation and max sheet width intentionally instead of stretching full-width phone bars awkwardly.

## Data spec

- **Zero Room schema changes** (preserve `version = 5`, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`).
- Zero new "quick capture" or duplicate entity tables; Universal Create writes through existing canonical owners.
- Theme/density preference additions must be backward-compatible DataStore/vault keys with safe defaults.

## Compatibility

- All 15 existing `MainActivity.kt` routes (`TODAY`, `PLAN`, `LEARN`, `VAULT`, `YOU`, `REFLECT`, `URGE`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`, `REMINDERS`, `SETTINGS`, `PLUGINS`, `PLUGIN_DETAIL`, `PLUGIN_EDITOR`) remain reachable and preserve arguments.
- Respect `AGENTS.md §4` Compose-only rules: zero raw colors or `FontWeight.Black` outside `ui/theme/`, 48dp minimum touch targets, `imePadding()` inside inner container.
- Preserve `requiresAppLaunchPin`, `plugin://` regex, and `sanitizeNavExtra` security boundaries.

## Accessibility

- WCAG AA contrast verified in BOTH warm light and charcoal dark themes, especially text on pastel accents and translucent/glass surfaces.
- Minimum 48dp touch targets for dock toggle, 5 destinations, Universal Create trigger, search, and dismiss controls.
- TalkBack semantics announce dock state (`expanded`/`collapsed`), active destination, and logical focus order.
- Keyboard/D-pad focus traversal works across collapsed/expanded dock and modal sheets.
- Verify with `fontScaleFactor = 0.85f` to `2.0f` and `reducedMotion = true`.

## Edge cases

- Android Back pressed when BOTH a modal sheet AND the expanded dock are open (must dismiss modal first, then dock).
- Rapid double-tap on a dock destination (must navigate once without duplicate back-stack entries).
- Deep link arriving while `isNavGraphReady == false` or while `requiresAppLaunchPin == true`.
- Malformed `EXTRA_OPEN_ROUTE` or unknown route (including legacy `ai_hub` attempt) — must fail safely without crash.
- Soft keyboard open while dock is present (dock must not overlap active text input).
- Existing user with saved theme preset upgrading to new tokens (must not reset user preference).

## Acceptance criteria

- `OQ-0003` is resolved with contrast-tested light/dark tokens and license-audited typography approved.
- All 15 existing routes continue resolving with preserved state and deep-link validation.
- Expanded dock opens upward, navigates and collapses on selection, dismisses on outside tap, and closes on Back prior to leaving the workspace.
- Universal Create routes strictly to canonical workflows with zero duplicate stores.
- Shared empty/loading/offline/error/recovery primitives are reusable across all 5 spaces.
- Zero Room schema changes and zero static quality violations (`check_static_quality.py`).

## Verification plan

- Unit/Robolectric tests covering Back priority order (modal -> dock -> overlay -> child -> workspace), rapid double-tap navigation, deep-link sanitization, `requiresAppLaunchPin` gate, and `isNavGraphReady` queuing.
- Compose UI & accessibility tests on both light/charcoal-dark themes, `fontScaleFactor` up to `2.0f`, `reducedMotion = true`, and edge-to-edge IME behavior.
- API 35 emulator verification (via CI `cairn-qa-emulator.yml` or local KVM) checking visual contrast on glass/pastel surfaces, dock overlap across scroll views, and rotation/process-death restoration.
- Run `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `python3 native/scripts/check_static_quality.py`.
