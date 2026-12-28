# Open Questions and Blockers

> **Purpose**: Consolidates all blocking environment/evidence gaps and unresolved product/architecture decisions that **cannot** safely be inferred from the canonical PDF or live source.  
> **Rule**: Do **not** guess answers to blocking items. Record user-approved resolutions in `04_DECISION_LOG.md` (`USER_APPROVED`) and update `09_OPEN_QUESTIONS.md` and `03_TASK_BOARD.md`.

---

## 1. Critical Hard Blockers

### 1.1 `BLK-0001` — Missing Git Metadata & Android Build/Runtime Toolchain (`FND-0001`, `OQ-0002`)
- **Severity**: **CRITICAL**
- **Affected Tasks**: `TASK-0002` (requires resolution to execute), `TASK-0004`–`TASK-0011`
- **Observed Evidence**:
  - `.git/` directory absent (`fatal: not a git repository`). Active branch, HEAD SHA, remote state, and GitHub Actions workflow runs cannot be inspected.
  - Missing: `java`/`javac` (JDK 17), Gradle, Android SDK 36 (`sdkmanager`), `adb`, emulator, `/dev/kvm`, and release signing configuration.
  - Missing: `pdfinfo`, `pdftotext` (mitigated for PDF inspection via direct 412-page visual inspection + `sha256sum`).
- **Impact**: **Zero** Android compile, unit test, lint, Robolectric, instrumentation, Accessibility Test Framework, Room migration, or device verification checks can run in this workspace (`TST-0102`–`TST-0109` all `BLOCKED`).
- **Required Action**: Continue execution in a workspace or CI runner containing the full Git clone of `mobinis/Self-care-and-life-changing-v3`, JDK 17, Android SDK 36, and emulator/CI access (starting at `TASK-0002`).

### 1.2 `BLK-0002` — Growth Lab Domain Roster Discrepancy: `12` vs `14` vs `16` (`FND-0002`, `OQ-0001`)
- **Severity**: **CRITICAL**
- **Affected Tasks**: `TASK-0003`, `TASK-0009` (and cross-space mapping in `TASK-0010`)
- **Observed Evidence**:
  - Canonical PDF repeatedly mandates preserving **"all 14 existing Growth Lab domains"** (pp. 6, 11, 12, 18, 20, 23, 27, 28, 33, 34, 272/344 `"SOURCE NAME REQUIRED"`).
  - Live source contains **two distinct rosters**, neither of which has 14 entries:
    - **16 `wl_*` domains** in `WholeLifeDomainCatalog.kt` (1,096L; javadoc L60): `wl_physical_vitality`, `wl_sleep_recovery`, `wl_nutrition_hydration`, `wl_appearance_environment`, `wl_posture_ergonomics`, `wl_emotional_wellbeing`, `wl_communication`, `wl_relationships_family`, `wl_career_craft`, `wl_money_ventures`, `wl_knowledge_stem`, `wl_digital_ai`, `wl_habits_systems`, `wl_creativity_content`, `wl_practical_admin`, `wl_values_purpose`.
    - **12 `dom_*` IDs** in `domain/Models.kt` (L2337–2348; 12 unread `*DomainConfidence` fields L1693–1704): `dom_psych`, `dom_comm`, `dom_english`, `dom_fitness`, `dom_appearance`, `dom_creativity`, `dom_safety`, `dom_identity`, `dom_money`, `dom_learning`, `dom_career`, `dom_relationships`.
- **Forbidden Shortcut**: Must **not** drop, merge, rename, or fabricate domains to force the number 14.
- **Required Action**: Explicit user decision confirming whether You/Growth Lab should preserve all 16 `wl_*` + 12 `dom_*` entries distinctly, define a non-lossy bridge mapping between them, or designate an authoritative subset with archival handling for the rest.

### 1.3 `BLK-0003` — Unverified Prompt 9/10 Backlog & `VM-Prompt9-01` Contradiction (`FND-0003`, `FND-0004`)
- **Severity**: **HIGH**
- **Affected Tasks**: `TASK-0002` (first remediation), gating `TASK-0004`–`TASK-0011`
- **Observed Evidence**: Prompt 9 replaced 20+ legacy AI files and Prompt 10 added 30+ compile/logic fixes currently marked `PARTIALLY VERIFIED` in `docs/quality/BUG_REGISTER.md` (with `VM-Prompt9-01` header `VERIFIED` contradicting its body `PARTIALLY VERIFIED`). No Gradle compile/test run has verified these edits.
- **Required Action**: Run full CI build/tests in `TASK-0002` and reconcile `BUG_REGISTER.md` honestly.

### 1.4 `BLK-0004` — Non-Approved Design Tokens & Typography (`FND-0009`, `OQ-0003`)
- **Severity**: **HIGH**
- **Affected Tasks**: `TASK-0004` (Phase 1 Shell & Tokens)
- **Observed Evidence**: PDF approves *direction* (warm ivory/soft stone light, charcoal dark — not pure black, lavender/mint/peach/sky blue/soft yellow accents, Option A typography personality: fun, easygoing, welcoming) while explicitly **excluding** placeholder hex codes (`#885CF6`, `#10B981`, `#3B82F6`, `#F59E0B`, `#F8FAFC`, `#374151`, `#8E73D6`, `#7FBFA3`, `#79AEE3`, `#F2A98B`, `#F4D58D`) and unapproved font names (`Plus Jakarta Sans`, `Playfair Display`, `Inter`, `Poppins`) from Visual Atlas boards. Meanwhile `NordicDarkBg = Color(0xFF0B0F17)` is defined at `ui/theme/Color.kt:295` and used by `ThemePresets.kt:310` and `ThemeAndSafeguardsPanels.kt:83,207` (`FND-0009`).
- **Required Action**: Dedicated contrast-tested token & licensed typeface approval before Phase 1 styling begins.

---

## 2. Canonical Open Questions Register (`OQ-0001`–`OQ-0012`)

Matches `/docs/agent-control/09_OPEN_QUESTIONS.md` verbatim in IDs, severities, and blocking relationships:

| ID | Severity | Topic / Question | Evidence & Context | Blocking Tasks |
| --- | --- | --- | --- | --- |
| `OQ-0001` | CRITICAL | Growth Lab domain reconciliation: `12` (`dom_*`) vs `14` (PDF) vs `16` (`wl_*`) | `WholeLifeDomainCatalog.kt` (16), `domain/Models.kt:2337-2348` (12), PDF pp. 6, 11, 272/344 (`FND-0002`). | `TASK-0003`, `TASK-0009` |
| `OQ-0002` | HIGH | Active Git branch, HEAD SHA, and latest GitHub Actions CI run status | `.git/` absent; no remote access (`FND-0001`). Last cited historical CI in `BUG_REGISTER.md` was `a08dbf6` (`52047923225`/`245`/`252`). | `TASK-0002` |
| `OQ-0003` | HIGH | Approved numeric color tokens (light/dark charcoal vs `#0B0F17`), Option A font family, spacing/radius/elevation/motion specs | PDF pp. 4, 15, 36, 39; `ThemePresets.kt` (`FND-0009`). | `TASK-0004` |
| `OQ-0004` | MEDIUM | Disposition of the 16 root Vite/React `src/` files (`package.json`, `vite.config.ts`, `src/App.tsx`) | `AGENTS.md §1, §7` and `TEST_GAPS.md:5` state they were removed, yet 16 files remain live (`FND-0008`). | None directly (policy cleanup) |
| `OQ-0005` | HIGH | Wire, defer, or remove orphaned Prompt 10 engines (`LearningOsEngine.kt`, `LearningHierarchyEngine.kt`, `ProgressOsEngine.kt`) and 12 unread `*DomainConfidence` fields | `N-P10ORPHAN-01` (`BUG_REGISTER.md`, `EL-Prompt10-07`), `domain/Models.kt:1693-1704` (`FND-0005`). | `TASK-0007` |
| `OQ-0006` | MEDIUM | Canonical destination and ownership of `WorkoutTimerConfig` | Defined at `domain/Models.kt:819`; referenced at `Models.kt:1623`, `PinSecurityAndBackupEngine.kt:563`, `GrowthHubBodyAndMindMap.kt:998-999` (no dedicated FND ID). PDF suggests `You / Care / Body` pending audit. | `TASK-0009` |
| `OQ-0007` | RESOLVED (Source) | Canonical destination and record meaning of legacy `Things` module | **Verified:** Two named `GrowthHub` surfaces — `GrowthHub.THINGS_LEARNED` (`"Things I Learned · Active Recall"`, `AppState.learnedItems`, shared canonically between **Learn → Recall** and **Vault → Knowledge**) and `"Things I Want To Do"` (`GrowthScreen.kt:4656`, independent wishlist with optional convert-to-goal). No standalone ambiguous `Things` module exists (`FND-0017`). | None (preserve both) |
| `OQ-0008` | MEDIUM | Alignment of existing streak, XP, and coin mechanics with Principle #5 (*meaningful progress, not gamified pressure*) | Existing `xp_events` table and gamification cues vs PDF pp. 6, 39 (`FND-0011`). | `TASK-0007`, `TASK-0009` |
| `OQ-0009` | MEDIUM | `TODAY` route alias & label migration to `Home` | `MainActivity.kt` registers `TODAY` (L752); external widgets/shortcuts/deep links may depend on `TODAY` (`FND-0015`). | `TASK-0005` (non-blocking if alias preserved) |
| `OQ-0010` | MEDIUM | Missing text from truncated `PROMPT-0001` (`<truncated 26940 bytes>`) | Prior compaction dropped tail of User Request #5 (no dedicated FND ID). Do not fabricate missing instructions. | None directly (governance completeness) |
| `OQ-0011` | LOW | Offline/cloud sync conflict strategy if remote sync is ever added | App is currently local-first Room v5 with no cloud sync backend (no dedicated FND ID). | Future sync work (informational for `TASK-0010`/`TASK-0011`) |
| `OQ-0012` | RESOLVED (Source) | Classification of 4 `main` Kotlin files outside primary audit buckets (`237` total vs `57+19+157=233`) | Live breakdown: `ui/screens` is **`61`** (not `57`), `ui/components` is `19`, and remaining packages sum to `157` (`domain` 93, `ui` 26, `plugins` 13, `alarms` 12, `data` 9, `MainActivity.kt` 1, `SelfCareHeroApp.kt` 1, `importexport` 1, `widget` 1) = `237`. | None |

---

## 3. Additional Documented Risks (Non-Blocking for Audit, Required for Future Phases)

- **Room v5 Zero Foreign Keys (`FND-0010`)**: `5.json` has 13 tables and `0` SQLite foreign keys; cross-space relationship integrity must be enforced and tested in domain/repository layers.
- **Canonical PDF Internal Defects (`FND-0016`)**: Duplicate page blocks (`1–106 == 107–212`, `213–284 == 285–356`, `357–384 == 385–412`), overlapping cards (`215/287`, `224/296`), text over hero (`221/293`), truncated hero copy (`263/335`), and swapped index entries (`283/355`: `Themes 65` vs `Shared states 64`). Do **not** edit the PDF; treat live written contracts as authoritative.
- **`TEST_GAPS.md` Historical Drift (`FND-0007`)**: Outdated test counts, false claim that `src/` was deleted, reference to missing `prune_legacy_files.sh`, duplicate item `10.`.
- **Tier 1 QA Lab & `TST-0005` Executed (`FND-0019` resolved)**: `node --test` passed `17/17` (`265.78 ms`, `exit=0`), and `bash scripts/quality/run-qa.sh --tier 1` (`TST-0101`) passed `20/20` (`exit=0`, `OVERALL: OK`). Android compile/unit/lint/emulator remain `BLOCKED` locally (`FND-0001`).
