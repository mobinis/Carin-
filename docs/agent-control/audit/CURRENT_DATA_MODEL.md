# Current Data Model & Canonical Ownership (Phase 0 Read-Only Audit)

- **Authoritative Schema File:** `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`
- **Database Version:** `5` (**Protected Invariant** per `AGENTS.md §5` — do not modify without explicit approval, migration tests, and full security audit)
- **Schema Identity Hash:** `09205b0892ad3aba1e7b7ea51d981e92`
- **Tables:** `13`
- **Declared Foreign Keys:** `0`
- **Verification Boundary:** Schema metadata verified from `5.json` in Phase 0. Live Room migration execution tests, corrupted-DB recovery tests, and DAO query profiling are **BLOCKED** (no JDK 17 / Gradle / Android SDK / emulator).

---

## 1. Room v5 Table Inventory (13 Tables, 0 Foreign Keys)

| # | Table Name | Observed Role / Logical Domain | Declared FKs |
|---|---|---|---|
| 1 | `skill_nodes` | Learning skills, roadmap nodes, progression structure | `0` |
| 2 | `xp_events` | Activity/experience/completion event records | `0` |
| 3 | `time_blocks` | Scheduled time blocks & planned-vs-actual execution records | `0` |
| 4 | `alarm_reminders` | Configured reminders (per-block / sub-block / optional hard alarms) | `0` |
| 5 | `future_plans` | Forward-looking plans, milestones, learning/roadmap plans | `0` |
| 6 | `learned_items` | Saved learning items / knowledge resources | `0` |
| 7 | `journal_entries` | Private reflections / journaling records | `0` |
| 8 | `friction_logs` | Urge / friction tracking logs | `0` |
| 9 | `state_vault` | Serialized app state / vault key-value persistence | `0` |
| 10 | `alarm_instances` | Concrete scheduled alarm occurrences | `0` |
| 11 | `alarm_events` | Alarm lifecycle audit/transition events | `0` |
| 12 | `companion_stores` | Auxiliary/companion serialized stores | `0` |
| 13 | `ecosystem_feed` | Plugin/ecosystem feed records | `0` |

> **Audit Note (Honest Limit):** Column-level definitions, indices, and default values of all 13 tables in `5.json` were not transcribed exhaustively here and must be inspected directly inside `native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json` before any future schema migration task.

---

## 2. Non-Room Persistence Surfaces (Observed)

| Surface | Verified Evidence | Protected Invariant / Risk |
|---|---|---|
| Direct Boot Alarm Store | `DeviceProtectedAlarmStore.kt` (664L) — `DirectBootRecoverySource`, `DirectBootLoadResult.Corrupt`, `loadWithRecovery(...)` (L460) | **Protected (`AGENTS.md §5`)**. Reads primary before `AtomicFile.openRead()` (L454–458) (`FND-0006`). |
| Encrypted Backup & PIN / Biometric Lock | `PinSecurityAndBackupEngine.kt` (also serializes `WorkoutTimerConfig` at L563) | **Protected (`AGENTS.md §5`)**. Android Keystore encryption; never weaken or alter ciphers/vault version without security audit. |
| DataStore Preferences | Referenced in `AGENTS.md §1` & `ThemePresets.kt` (866L) | Holds theme, density (`spacious`/`compact`/`comfortable`), `fontScaleFactor` (`0.85f..2.0f`), `reducedMotion`. |
| In-Memory / Serialized Domain Models | `domain/Models.kt` (`WorkoutTimerConfig` L819/L1623; 12 `dom_*` constants L2337–2348; 12 unread `*DomainConfidence` fields L1693–1704; `selfBaselineConfidence` L2061; `activeDomainId = DOMAIN_PSYCHOLOGY` L2497) | Two competing domain models (`12 dom_*` vs `16 wl_*` in `WholeLifeDomainCatalog.kt`) — `FND-0002`, `OQ-0001`. |
| Knowledge Map Model | `MindMapEngine.kt` (1,214L) — 12 top-level declarations including `MindMapEdge`, `MindMapNodeRelationship`, `MindMapUndoSnapshot`, `MindMapMutationResult`, `MindMapViewportTransform` | Relationship deletion must never cascade-delete endpoint records. |
| Orphaned Prompt 10 Progress Model | `ProgressOsEngine.kt` (235L) — `ActivityEvent`, `CompletionRecord`, `KnowledgeRecord`, `SkillRecord`, `OutcomeRecord`, `ConsistencyRecord` | Zero callers in `main` (`N-P10ORPHAN-01`); contains verified defects (`FND-0005`). |

---

## 3. PDF Section 7 Canonical Ownership Mapping

| Logical Record (PDF §7) | Target Primary Owner | Current Repo Backing (Verified) | Cross-Space Rules & Conflicts |
|---|---|---|---|
| Task / subtask | `Plan` | Exact Room entity split NOT line-audited (likely `state_vault` / `time_blocks`) | Reference by canonical ID; do not clone. |
| Event / calendar commitment | `Plan` | `time_blocks`, `alarm_reminders` | Surface summary on Home; navigate to Plan source. |
| Time block / execution record | `Plan` | `time_blocks` | Keep planned duration separate from actual active minutes; no competing timers. |
| Project / milestone / roadmap item | `Plan` | `future_plans` / `state_vault` | Link from Learn, Vault, or You without duplicating. |
| Goal / growth intention | `You` | `future_plans` / `state_vault` (exact owner TBD in Phase 3/6 deep audit) | Link to Plan tasks/projects & evidence. |
| Learning path / lesson / progress / attempt | `Learn` | `skill_nodes`, `xp_events`, `learned_items` + orphaned `LearningOsEngine`/`LearningHierarchyEngine`/`ProgressOsEngine` | Reconcile orphaned engines (`OQ-0005`); lesson completion != mastery. |
| Learning resource content | `Learn` (or existing canonical owner) | `learned_items` | Reference from Vault without duplicate storage. |
| Note / resource / collection / knowledge relationship | `Vault` | `learned_items`, `state_vault`, `companion_stores`, `MindMapEngine` | Removing an edge must not delete either endpoint; distinguish user-confirmed vs AI-suggested vs system-derived. |
| Reflection / self-understanding record | `You` | `journal_entries`, `friction_logs` | Private by default; explicit consent required for search/Home/notifications/AI. |
| Care / social / life-skill activity | `You` | `WholeLifeDomainCatalog.kt` (`16 wl_*`), `domain/Models.kt` (`12 dom_*`), `WorkoutTimerConfig`, legacy `Things` | Resolve `12 vs 14 vs 16` (`OQ-0001`), `WorkoutTimerConfig` (`OQ-0006`), `Things` (`OQ-0007`). |
| Growth evidence | Canonical owner TBD | `xp_events` / `ProgressOsEngine` (orphaned) | Must distinguish self-reported, observed, practiced, demonstrated. |
| Notification configuration | Owning domain | `alarm_reminders`, `alarm_instances`, `alarm_events`, `DeviceProtectedAlarmStore` | Shared presentation only; zero duplicate configuration. |
| User preferences / theme / layout | Shared settings / profile | DataStore Preferences, `ThemePresets.kt` | Single source of truth across all 5 spaces. |

---

## 4. Relationship Integrity & Migration Rules

1. **Zero declared SQLite foreign keys (`0` FKs in `5.json`)**: Cross-entity integrity is enforced in Kotlin/app logic, not by SQLite constraints. Any future code deleting or archiving records must explicitly preserve linked endpoints and avoid silent orphans.
2. **No schema change before read-only deep audit + owner approval**: Schema v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) is frozen.
3. **Never edit schema hashes or version numbers speculatively**: Regenerate via Room/KSP tooling in an environment with JDK 17 + Android SDK 36.
4. **Required migration test matrix** (when a future migration is explicitly approved): empty DB, populated DB, older supported schema upgrade path, interrupted migration, backup/restore round-trip, and rollback/recovery plan.
