# Navigation & Deep-Link Map (Phase 0 Read-Only Audit)

- **Primary Source File:** `native/app/src/main/java/.../MainActivity.kt` (1,806L)
- **Navigation Framework:** `androidx.navigation.compose` `2.8.4` (**not** Navigation 3)
- **Chrome Source File:** `AppShellChrome.kt` (1,252L)
- **Verification Boundary:** Static source audit only. Runtime back-stack transitions, process-death restoration, and intent/deep-link instrumentation tests are **BLOCKED** (no JDK 17 / Gradle / Android SDK / emulator).

---

## 1. Registered NavHost Routes (15 Total)

| # | Route Constant | `MainActivity.kt` Line | Target Cairn Space | Notes |
|---|---|---|---|---|
| 1 | `TODAY` | L752 | `Home` | Uses `Today` label (`OQ-0009` tracks rename to `Home`). |
| 2 | `PLAN` | L770 | `Plan` | Primary Plan destination. |
| 3 | `LEARN` | L789 | `Learn` | Primary Learn destination. |
| 4 | `VAULT` | L807 | `Vault` | Primary Vault destination. |
| 5 | `YOU` | L825 | `You` | Primary You destination. |
| 6 | `REFLECT` | L843 | `You -> Understand -> Reflect` | Private reflection flow. |
| 7 | `URGE` | L862 | `You -> Understand / Care` | Urge / friction flow (`friction_logs`). |
| 8 | `TIME_BLOCK` | L876 | `Plan -> Timeline / Execution` | Time-blocking flow (`time_blocks`). |
| 9 | `GROWTH` | L893 | `You -> Growth Lab / Develop / Care` | Hosts `GrowthHub`, legacy `Things` (L1170), `WorkoutTimerConfig`. |
| 10 | `INSIGHTS` | L916 | `Plan -> Insights` | Analytics / execution review. |
| 11 | `REMINDERS` | L934 | `Plan -> Reminders` | Reminder & optional hard alarm config. |
| 12 | `SETTINGS` | L943 | `Shared Settings` | Themes, density, privacy, PIN/backup. |
| 13 | `PLUGINS` | L966 | `Shared / Plugins` | Plugin list. |
| 14 | `PLUGIN_DETAIL` | L976 | `Shared / Plugins` | Plugin detail view. |
| 15 | `PLUGIN_EDITOR` | L983 | `Shared / Plugins` | Plugin editor view. |

### Missing / Non-Registered Route Clues
- **`ai_hub`:** **NOT a registered NavHost route.** Appears only as a comment at `WholeLifeDomainCatalog.kt:46`. Historical API 35 instrumentation failure clue reported navigation attempts to `ai_hub` without a graph (`FND-0018`, `KNOWN_ISSUE_RECONCILIATION.json`).

---

## 2. Shell Chrome vs. PDF Target Dock

| Aspect | Current Source (`AppShellChrome.kt`, 1,252L) | PDF Target (Section 3.2) | Gap / Finding |
|---|---|---|---|
| Navigation Container | Static 5-tab `SanctuaryBottomBar` (`Today · Plan · Learn · Vault · You`) | Floating expandable 5-space dock (compact collapsed; expands upward to 5-space grid) | `FND-0015` — queued for `TASK-0004` (Phase 1). |
| Primary Create Control | Separate `SanctuaryQuickAddFab` | Context-aware Universal Create invoking canonical workflows | Keep single canonical creation path; never create duplicate DB tables. |
| Toast / Banner | `FloatingToastBanner` (L1154–1250) | Shared snackbar/overlay pattern | Verify insets & non-blocking placement in Phase 1. |

---

## 3. Deep-Link, Intent & Navigation Security Guards (`MainActivity.kt`)

| Guard / Mechanism | `MainActivity.kt` Line(s) | Observed Behavior |
|---|---|---|
| `plugin://` URI Regex | L153 | Validates incoming plugin deep-link URIs before routing. |
| `sanitizeNavExtra` | L184, L222 | Sanitizes navigation intent extras prior to routing. |
| `EXTRA_OPEN_ROUTE` | L234 (`"extra_open_route"`) | Intent extra key for targeted route entry. |
| `requiresAppLaunchPin` | L370, L386, L404 | Blocks navigation and deep-link fulfillment until PIN/biometric gate passes. |
| `isNavGraphReady` | L412 (`backStackEntry != null`) | Defers programmatic navigation until NavHost graph is initialized. |
| `BackHandler` | L616 | Handles back interception in `MainActivity.kt`. |
| `LaunchedEffect` Guard | L620–621, L651–653 | Waits for `!requiresAppLaunchPin && isNavGraphReady` before dispatching route intents. |

---

## 4. Target Android Back Priority Order (PDF §3.6)

Future shell/dock implementation (`TASK-0004`) must preserve or implement this priority order:
1. Dismiss topmost modal / dialog / bottom sheet.
2. Close expanded floating dock.
3. Close focused panel / detail overlay.
4. Return from child screen to parent while preserving state (e.g., Vault node/map focus).
5. Navigate within workspace history.
6. Navigate through app history / exit behavior.

---

## 5. Malformed / Edge-Case Handling Requirements & Risks

- **Unregistered routes (e.g., stale `ai_hub` shortcuts):** Must fail safely without crashing (`FND-0018`).
- **Cold-start deep links under PIN lock:** Must wait for `!requiresAppLaunchPin && isNavGraphReady`; must not bypass lock screen or leak private reflection content.
- **Widget spoofed intents:** `SelfCareHeroWidgetProvider.kt` (107L) implements an action allowlist and null-safe manager checks; runtime API 35 test remains unverified (`NOT RE-TESTED`).
- **`AlarmReceiver` null-intent hazard:** `onReceive(context: Context, intent: Intent)` at `AlarmReceiver.kt:27` is non-null (`FND-0006`); verify nullable defense and test coverage in `TASK-0002` / `TASK-0006`.
- **Cross-space Vault return context:** Navigating from a Vault node to Plan/Learn/You and pressing Back must restore focused node/filters (`TASK-0008`, `TASK-0010`).
