# Current Feature Inventory (Phase 0 Read-Only Audit)

- **Audit Status:** Source-audited (static inspection only; no Gradle build, runtime, emulator, or device verification executed in this environment).
- **Canonical Spec Reference:** `docs/spec/Cairn_Master_Manager_Specification.pdf` (`9818343` bytes, `412` pages, SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`).
- **Source Authority Boundary:** Every symbol, path, line number, and count below reflects direct inspection of the live repository snapshot. Items not directly opened or runtime-tested are explicitly flagged.

---

## 1. Repository & Project Roots

| Surface | Path | Observed Evidence | Status / Conflict |
|---|---|---|---|
| Primary Native Android App | `native/` | `applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, Compose BOM `2024.12.01`, Material 3 `1.3.1`, Navigation Compose `2.8.4`, Room `2.6.1`, Robolectric `4.14.1`, R8 enabled (`isMinifyEnabled = true`, `isShrinkResources = true`). | Active production codebase. |
| Kotlin Source Counts (`native/app/src`) | `native/app/src/{main,test,androidTest}` | `main`: `237` files (`57` in `ui/screens`, `19` in `ui/components`, `157` other, leaving `4` files outside those three buckets — see `OQ-0012`). `test`: `124` files (`1,204` `@Test` annotations). `androidTest`: `15` files (`81` `@Test` annotations / `81` discovered methods). Total across `native/app/src`: `376` Kotlin files (`check_kotlin_syntax.py`). | Reconciled by `TST-0002` & `TST-0003`. |
| Residual Root Web/Vite App | `src/`, `package.json`, `vite.config.ts` | `16` files under `src/` (`src/App.tsx` 208L), `package.json` (24L), `vite.config.ts` (13L). | **Conflict (`FND-0008`, `OQ-0004`):** `AGENTS.md §1, §7` and `docs/quality/TEST_GAPS.md:5` claim the React/Vite preview was deleted. Do not remove without owner approval. |
| Git Metadata | `.git/` | Absent (`fatal: not a git repository`). | **Blocker (`FND-0001`, `OQ-0002`):** Active branch, HEAD SHA, and uncommitted diff cannot be verified locally. |

---

## 2. Shell, Navigation & Top-Level Workspaces

| Capability / Area | Verified Source File(s) | Key Details & Observed Behavior | Target Cairn Space |
|---|---|---|---|
| Entry Activity & NavHost | `native/app/src/main/java/.../MainActivity.kt` (1,806L) | Defines `15` `composable(...)` routes: `TODAY` (L752), `PLAN` (L770), `LEARN` (L789), `VAULT` (L807), `YOU` (L825), `REFLECT` (L843), `URGE` (L862), `TIME_BLOCK` (L876), `GROWTH` (L893), `INSIGHTS` (L916), `REMINDERS` (L934), `SETTINGS` (L943), `PLUGINS` (L966), `PLUGIN_DETAIL` (L976), `PLUGIN_EDITOR` (L983). `ai_hub` is **not** a NavHost route (comment only at `WholeLifeDomainCatalog.kt:46`). | Shared Shell + 5 Workspaces |
| Persistent Chrome & Quick Add | `AppShellChrome.kt` (1,252L) | Static 5-tab `SanctuaryBottomBar` (`Today · Plan · Learn · Vault · You`) + separate `SanctuaryQuickAddFab`; `FloatingToastBanner` (L1154–1250). Differs from PDF floating expandable 5-space dock (`FND-0015`). | Shared Shell (Expandable Dock) |
| Themes, Density & Accessibility | `ThemePresets.kt` (866L), `Theme.kt`, `Type.kt` (236L) | Supports `spacious`, `compact`, `comfortable` densities; `5` presets; `fontScaleFactor` `0.85f..2.0f`; `reducedMotion`. `NordicDarkBg = #0B0F17` (near pure black, conflicts with PDF charcoal requirement — `FND-0009`). `SageSanctuary*ColorScheme` in `Theme.kt` is unused. `Type.kt` uses a single bold fallback. | Shared Settings / Design Tokens |
| Home Screen (`TODAY`) | `TodayScreen.kt` (and `MainActivity.kt:752`) | Uses legacy `dom_*` `DomainChip` (L121), `domainStatuses` (L355), loop (L369–370), and `WholeLifeDomainEngine` next focus (`Models.kt:2880`). `Today` label vs PDF `Home` (`OQ-0009`). | `Home` |
| Plan / Time Blocking / Insights | `MainActivity.kt` (`PLAN` L770, `TIME_BLOCK` L876, `INSIGHTS` L916, `REMINDERS` L934) | Backed by Room tables `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`. Specific screen-level composables outside `MainActivity.kt` not individually opened in this audit (`NOT VERIFIED` beyond route/table presence). | `Plan` |
| Learn & Learning Engines | `MainActivity.kt` (`LEARN` L789); `ProgressOsEngine.kt` (235L); `LearningOsEngine.kt` (221L); `LearningHierarchyEngine.kt` (181L) | Room tables `skill_nodes`, `xp_events`, `future_plans`, `learned_items`. Prompt 10 engines `ProgressOsEngine.kt`, `LearningOsEngine.kt`, and `LearningHierarchyEngine.kt` are **orphaned** (zero callers in `main`; `N-P10ORPHAN-01`). `ProgressOsEngine.kt` contains verified defects (`FND-0005`). | `Learn` |
| Vault & Knowledge Map | `MainActivity.kt` (`VAULT` L807); `MindMapEngine.kt` (1,214L) | `MindMapEngine.kt` has `12` top-level declarations: `MindMapViewMode`, `MindMapValidation`, `MindMapTreeBranch`, `MindMapLayoutPoint`, `MindMapEdge`, `MindMapLayoutResult`, `MindMapViewportTransform`, `MindMapNodeRelationship`, `MindMapUndoSnapshot`, `MindMapMutationResult`, `MindMapStats`, `object MindMapEngine`. | `Vault` |
| You / Growth / Reflect / Urge | `MainActivity.kt` (`YOU` L825, `REFLECT` L843, `URGE` L862, `GROWTH` L893); `GrowthHubBodyAndMindMap.kt` | Hosts `GrowthHub` (including legacy `Things` at `MainActivity.kt:1170` & `plugins/PluginExportContext.kt:272` — `FND-0017`, `OQ-0007`) and `WorkoutTimerConfig` (`domain/Models.kt:819`, refs `Models.kt:1623`, `PinSecurityAndBackupEngine.kt:563`, `ui/screens/GrowthHubBodyAndMindMap.kt:998–999` — `OQ-0006`). | `You` |
| Plugins Ecosystem | `MainActivity.kt` (`PLUGINS` L966, `PLUGIN_DETAIL` L976, `PLUGIN_EDITOR` L983); `plugins/PluginExportContext.kt` | Deep link guard via `plugin://` regex (`MainActivity.kt:153`). Room table `ecosystem_feed`. | Shared / Extensibility |
| Settings, Security & Backup | `MainActivity.kt` (`SETTINGS` L943); `PinSecurityAndBackupEngine.kt` | PIN/biometric lock (`requiresAppLaunchPin` in `MainActivity.kt:370, 386, 404`), Room `state_vault`, Android Keystore encryption. Protected invariant — do not alter cipher/lock logic without full security audit. | Shared Settings / Privacy |

---

## 3. Background, Widget, Alarm & AI Subsystems

| Subsystem | Verified Source File(s) | Key Verified Facts & Risks |
|---|---|---|
| Alarm Receiver | `AlarmReceiver.kt` (484L) | Non-null signature `onReceive(context: Context, intent: Intent)` at L27 (matches historical API 35 NPE clue at `AlarmReceiver.kt:37` — `FND-0006`). Empty `catch (_: Throwable)` at L257. |
| Direct Boot Alarm Store | `DeviceProtectedAlarmStore.kt` (664L) | Defines `DirectBootRecoverySource`, `DirectBootLoadResult.Corrupt`, `loadWithRecovery(...)` (L460). Reads primary file before `AtomicFile.openRead()` (L454–458) (`FND-0006`). |
| Home Screen Widget | `SelfCareHeroWidgetProvider.kt` (107L) | Action allowlist, null-safe `AppWidgetManager`, `pinLockEnabled` redaction. Displays `Streak` and `coins` when unlocked (`FND-0011`, `OQ-0008` — tension with PDF Principle #5). |
| Prompt 9 AI Gateway | `AiGatewayEngine`, `AiGatewayTransport`, `SensitiveDataSanitizer.kt`, `SafeJsonSupport.kt` (per `BUG_REGISTER.md:163–225`) | Replaced 20+ retired legacy AI files (`CairnAgentHarnessEngine`, `CloudAiHubEngine`, `ManualAiHandoffEngine`, `WholeAppControlRegistry`, `AiHubV3Screen`, `AiCommandCenterScreen`, etc.). Opt-in, 10 task families, proposal labeling, text-only `HttpURLConnection`, safe URL validation, 256KB cap, SSRF defenses. **Status caveat:** `VM-Prompt9-01` and ~25 Prompt 9/10 follow-up entries remain `PARTIALLY VERIFIED` (`FND-0003`, `FND-0004`). |

---

## 4. Three-Way Growth Lab Domain Roster Conflict (`FND-0002`, `OQ-0001`)

The canonical Cairn PDF mandates enumerating **"14 existing Growth Lab domains"** from live source without inventing, merging, or omitting names (`PDF pp. 6, 11, 12, 18, 24, 27, 29, 33, 272/344, 284/356`). Live source inspection reveals **two distinct hardcoded rosters** — neither has count `14`.

### 4.1 Whole-Life Catalog: **16 `wl_*` Domains** (`WholeLifeDomainCatalog.kt`, 1,096L; javadoc L60)

| # | Exact ID | Line | Exact Display Name |
|---|---|---|---|
| 1 | `wl_physical_vitality` | L68 | `Physical Vitality & Fitness` |
| 2 | `wl_sleep_recovery` | L130 | `Sleep & Circadian Recovery` |
| 3 | `wl_nutrition_hydration` | L193 | `Nutrition & Hydration` |
| 4 | `wl_appearance_environment` | L256 | `Appearance, Grooming & Environment` |
| 5 | `wl_posture_ergonomics` | L319 | `Posture & Ergonomics` |
| 6 | `wl_emotional_wellbeing` | L382 | `Emotional Wellbeing & Regulation` |
| 7 | `wl_communication` | L447 | `Communication & Expression` |
| 8 | `wl_relationships_family` | L512 | `Relationships, Family & Trust` |
| 9 | `wl_career_craft` | L577 | `Career, Deep Work & Craft` |
| 10 | `wl_money_ventures` | L640 | `Money, Wealth Literacy & Ventures` |
| 11 | `wl_knowledge_stem` | L705 | `Knowledge, Logic, Science & Critical Thinking` |
| 12 | `wl_digital_ai` | L768 | `Digital Wellbeing & AI Literacy` |
| 13 | `wl_habits_systems` | L833 | `Habits & Life Systems` |
| 14 | `wl_creativity_content` | L896 | `Creativity & Content Production` |
| 15 | `wl_practical_admin` | L961 | `Practical Life & Admin` |
| 16 | `wl_values_purpose` | L1026 | `Values, Purpose & Character` |

### 4.2 Legacy Domain Constants: **12 `dom_*` IDs** (`domain/Models.kt`, L2337–2348)

Plus `activeDomainId = DOMAIN_PSYCHOLOGY` (L2497), schema defaults (L2352..L2484 step 12), `selfBaselineConfidence: String = ""` (L2061), and 12 unread `*DomainConfidence` fields (L1693–1704; always `0`). Wired into `TodayScreen.kt` (`DomainChip` L121, `domainStatuses` L355, loop L369–370) and `WholeLifeDomainEngine` next focus (L2880).

| # | Constant Name | Exact ID | Paired Unread Field (`Models.kt:1693–1704`) |
|---|---|---|---|
| 1 | `DOMAIN_PSYCHOLOGY` | `dom_psych` | `psychDomainConfidence` |
| 2 | `DOMAIN_COMMUNICATION` | `dom_comm` | `commDomainConfidence` |
| 3 | `DOMAIN_ENGLISH` | `dom_english` | `englishDomainConfidence` |
| 4 | `DOMAIN_FITNESS` | `dom_fitness` | `fitnessDomainConfidence` |
| 5 | `DOMAIN_APPEARANCE` | `dom_appearance` | `appearanceDomainConfidence` |
| 6 | `DOMAIN_CREATIVITY` | `dom_creativity` | `creativityDomainConfidence` |
| 7 | `DOMAIN_SAFETY` | `dom_safety` | `safetyDomainConfidence` |
| 8 | `DOMAIN_IDENTITY` | `dom_identity` | `identityDomainConfidence` |
| 9 | `DOMAIN_MONEY` | `dom_money` | `moneyDomainConfidence` |
| 10 | `DOMAIN_LEARNING` | `dom_learning` | `learningDomainConfidence` |
| 11 | `DOMAIN_CAREER` | `dom_career` | `careerDomainConfidence` |
| 12 | `DOMAIN_RELATIONSHIPS` | `dom_relationships` | `relationshipsDomainConfidence` |

---

## 5. Orphaned / Defect-Bearing Engines Verified in Phase 0

1. **`ProgressOsEngine.kt` (235L, orphaned — `N-P10ORPHAN-01`):**
   - Types: `ActivityEvent` (L10), `CompletionRecord` (L28), `KnowledgeRecord` (L43), `SkillRecord` (L57), `OutcomeRecord` (L72), `ConsistencyRecord` (L91).
   - Verified defects (`FND-0005`):
     - `recordActivity()` (L109) and `recordCompletion()` (L114) are no-op stubs.
     - `updateKnowledgeProgress()` (L119–140) resets `learnedAt = nowMs` on every review.
     - `updateConsistencyRecord()` (L191–214) sets `streakDays = longestStreak` (L207) and lacks a negative-bound guard on `totalDaysTracked`.
     - `getProgressSummary()` (L217–233) formats `"Consistency streak: $consistencyDays days"` (tension with PDF Principle #5).
2. **`LearningOsEngine.kt` (221L, orphaned)** — zero callers in `main`.
3. **`LearningHierarchyEngine.kt` (181L, orphaned)** — zero callers in `main`.

---

## 6. Inventory Gaps Marked `NOT VERIFIED`

- Exact class names and line-level compositions of all `57` files under `ui/screens/` and `19` files under `ui/components/` (only key hub/shell/domain files listed above were inspected line-by-line in Phase 0).
- The `4` Kotlin files under `native/app/src/main` outside `ui/screens`, `ui/components`, and the `157`-file bucket (`OQ-0012`).
- Complete runtime behavior of all `15` NavHost routes, widget actions, alarms, and backup/restore flows on device/emulator (blocked by missing JDK 17, Gradle, Android SDK 36, `adb`, emulator, `/dev/kvm`).
- Exact offline/cloud synchronization strategy (no remote sync service inspected; `OQ-0011`).
