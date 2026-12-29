# 01 — Baseline Integrity & Prior Claimed Phases (`CAIRN-MMR-002` Stage 0)

**Recorded:** 2026-12-28  
**Session:** Session A (first campaign session, read-only on app code/schema/assets/tests/workflows)

---

## 1. Repository & Version Control Baseline

| Field | Verified State | Evidence ID |
|---|---|---|
| Git repository (`.git/`) | **ABSENT** (`fatal: not a git repository (or any of the parent directories): .git`) | `EV-A-001` |
| Active branch / HEAD SHA / remote | **NOT_VERIFIED** (no `.git/` metadata in container snapshot) | `EV-A-001` |
| Android application ID | `io.github.mobinis.cairn` (`namespace = "com.selfcarehero.nativeapp"`) | `native/app/build.gradle.kts` |
| Version | `versionCode = 37`, `versionName = "3.6.0"`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` | `native/app/build.gradle.kts` |
| Room DB schema | Version `5`, `identityHash = 09205b0892ad3aba1e7b7ea51d981e92`, `13` tables, `0` declared foreign keys | `EV-A-022` |
| Main Kotlin files (measured) | `248` (`ui`: 112 incl. `ui/screens`: **62**, `ui/components`: **21**, `ui/theme`: **4**; `domain`: 98; `plugins`: 13; `alarms`: 12; `data`: 9; `importexport`: 1; `widget`: 1; `MainActivity.kt`: 1; `SelfCareHeroApp.kt`: 1) | `EV-A-003` |
| Unit test Kotlin files (measured) | `130` (`1,250` `@Test` annotations) | `EV-A-003` |
| Instrumentation test files (measured) | `15` (`81` `@Test` annotations / `81` discovered methods) | `EV-A-003` |
| Total Kotlin files syntax-checked | `393` (`0` heuristic traps) | `EV-A-003` |
| Root Vite/React preview (`src/`) | Present (`src/App.tsx`, `package.json`, `vite.config.ts`) — **repaired at user request** (`src/components/{AppShell,CairnBrand,Modals}.tsx`, `src/state/useCairnStore.ts`); `tsc --noEmit` + Vite build pass. Still conflicts with `AGENTS.md` §1/§7 ("native-only repository"). | `EV-A-021` |
| CI workflows | `.github/workflows/repo-checks.yml`, `native.yml`, `cairn-qa-emulator.yml` | `EV-A-020` |

**Doc count drift & PDF copy discrepancy detected vs live filesystem:**
- `docs/agent-control/01_PROJECT_STATE.md:28–29` reports `ui/screens = 61`, `ui/components = 22`. Actual live counts are **`ui/screens = 62`**, **`ui/components = 21`**, **`ui/theme = 4`**.
- `docs/agent-control/00_READ_FIRST.md:28–30`, `01_PROJECT_STATE.md:19`, `02_SPEC_TRACEABILITY.md:4–6`, and `08_TEST_EVIDENCE.md:21` all stamp the canonical PDF at `docs/spec/Cairn_Master_Manager_Specification.pdf` as `SHA-256 verified: d5bb0d33...` (`9,818,343` bytes). **Actual `docs/spec/` copy on disk is still corrupted** (`16,924,681` bytes, `SHA-256: ac2376f2...`, preserved untouched per §2.1). The **newly uploaded clean copy** at `public/assets/aistudio/Cairn_Master_Manager_Specification_9.79MB_d5bb0d33.pdf` **matches `9,818,343` bytes and SHA-256 `d5bb0d33...` exactly** (`EV-A-024`).

---

## 2. Local Toolchain Availability

| Tool | Present? | Impact |
|---|---|---|
| `python3`, `node`, `npm`, `bash`, `gs`, `sha256sum` | YES | Static scripts, inventory, syntax heuristics, PDF stream forensics |
| `git` (`.git/` metadata) | NO | Cannot verify branch, commits, diffs, or remote CI runs |
| `java` / `javac` (JDK 17) | NO | Blocks all Gradle compilation, unit tests, lint, R8 release builds |
| `gradle` runtime / Android SDK 36 / `adb` | NO | Blocks APK assembly, apksigner, installation, logcat |
| Android Emulator / `/dev/kvm` | NO | Blocks instrumentation (`81` `@Test`), ATF accessibility, screenshots, Perfetto traces |
| `pdfinfo` / `pdftotext` / `pdftoppm` | NO | Ghostscript (`gs`) used instead; confirmed PDF stream corruption |

---

## 3. Executed Pure Read-Only Checks in This Session

| Command | Exit Code | Actual Result |
|---|---|---|
| `sha256sum public/assets/aistudio/Cairn_Master_Manager_Specification_9.79MB_d5bb0d33.pdf docs/spec/Cairn_Master_Manager_Specification.pdf` | `0` | Uploaded clean copy: **`d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` (`9,818,343` B — EXACT MATCH)**. `docs/spec/` copy (preserved untouched): `ac2376f254394f04c8ed40f1a6c4737c32b9352e170847a37d875e81dbf1035c` (`16,924,681` B — corrupted MISMATCH). Campaign v2 PDF: `33dba8b33b7bf5690c25d33cb3a8d3d7338f0cff66902490eaa335fef8731ba5` (`1,099,178` B). |
| `python3 .github/scripts/verify_agent_skills.py` | `0` | `OK: verified 16 skill files, 4 license files, and 3 workflow docs.` |
| `python3 scripts/quality/validate-test-inventory.py` | `0` | `130` unit files (`1250` `@Test`), `15` androidTest files (`81` `@Test`, `81` discovered), `errors: []`. |
| `python3 native/scripts/check_kotlin_syntax.py native/app/src` | `0` | `OK: 0 syntax/duplicate traps across 393 Kotlin file(s).` |
| `python3 native/scripts/check_static_quality.py` | `0` | `OK: 0 static quality violations across 248 main, 130 unit test, and 15 androidTest file(s).` |
| Python PDF binary/stream & duplicate-ref audit (`d5bb0d33` clean copy) | `0` | `412` ordered `/Type /Page`, `101` `/Title(...)` bookmarks, **`0` `U+FFFD` bytes**, **`206/206` ASCII85+FlateDecode**, **`10/10` FlateDecode**, **`40/40` valid JPEG** (`\xff\xd8...\xff\xd9`). Exact `/Contents` ref deduplication proven: `1–106 == 107–212` (`106/106`), `213–284 == 285–356` (`72/72`), `357–384 == 385–412` (`28/28`). |

**Not executed (blocked):** `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleRelease`, API 31/34/35 instrumentation tests, ATF accessibility checks, Macrobenchmark/Perfetto profiling, remote GitHub Actions CI run inspection.

---

## 4. Prior Claimed Phases Snapshot (From `03_TASK_BOARD.md` & `06_AGENT_LEDGER.md`)

- **Phase 0 (`TASK-0001` / `AGL-0001`):** Claimed audit complete + PDF SHA-256 verified → **Session A verdict: `PARTIALLY_IMPLEMENTED`** (clean PDF `d5bb0d33...` is now verified via uploaded copy `EV-A-024`, **but** `docs/spec/Cairn_Master_Manager_Specification.pdf` on disk is still the corrupted `ac2376f2...` copy awaiting authorized replacement).
- **Phase 0→1 Gate (`TASK-0002` / `AGL-0002`):** Local Tier 1 claimed `20/20 PASS`; CI blocked → **Session A verdict: `UNKNOWN_BLOCKED`**.
- **Domain Gate (`TASK-0003` / `DEC-0018`):** User approved 16 `wl_*` canonical + 12 legacy `dom_*` bridge → **Session A verdict: `PARTIALLY_IMPLEMENTED`** (`GrowthHub` enum has exactly **14** entries; PDF p. 272/344 marks all 14 slots `SOURCE NAME REQUIRED` — needs explicit owner confirmation).
- **Phases 1–8 (`TASK-0004`–`TASK-0011` / `AGL-0003`–`AGL-0010`):** All claimed `IMPLEMENTED_UNVERIFIED` awaiting GitHub Actions CI → **Session A independent code audit finds NONE are `VERIFIED_COMPLETE`**: 4 are `PARTIALLY_IMPLEMENTED` (Phases 2, 4, 6 + Phase 0/Decision Gate) and 5 are `IMPLEMENTED_NOT_VERIFIED` (Phases 1, 3, 5, 7, 8). See `sessions/A/A_PHASE_CLAIM_RECONCILIATION.csv` for line-by-line evidence.
