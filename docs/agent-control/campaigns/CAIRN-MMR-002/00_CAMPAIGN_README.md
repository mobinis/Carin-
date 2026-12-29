# Campaign CAIRN-MMR-002 — Performance-First Multi-Agent Engineering Campaign

**Governing Manual:** `public/assets/aistudio/Cairn_Performance_First_Multi_Agent_Campaign_v2_33dba8b3.pdf`  
- Pages: `53` (all 53 pages inspected visually in Session A)  
- Size: `1,099,178` bytes  
- SHA-256: `33dba8b33b7bf5690c25d33cb3a8d3d7338f0cff66902490eaa335fef8731ba5`  
- Note: Campaign prompt text mentioned `CAIRN-MMR-001`, while the attached Revision 2 governing PDF defines `CAIRN-MMR-002` as superseding the earlier 38-page pack where it differs (PDF p. 1).

## Canonical Product Specification PDF — INTEGRITY BLOCKER

| Attribute | Expected (Manual p. 6 / Prior Docs) | Actual On Disk (`docs/spec/...` & `public/assets/aistudio/...`) |
|---|---|---|
| Path | `docs/spec/Cairn_Master_Manager_Specification.pdf` | Both files are byte-identical to each other |
| Size | `9,818,343` bytes | **`16,924,681` bytes** (**MISMATCH**) |
| Page count | `412` | `412` (reported by Ghostscript after XREF recovery error) |
| SHA-256 | `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` | **`ac2376f254394f04c8ed40f1a6c4737c32b9352e170847a37d875e81dbf1035c`** (**MISMATCH**) |
| Integrity | Valid binary PDF | **CORRUPTED:** `3,618,667` UTF-8 `U+FFFD` (`0xEF 0xBF 0xBD`) replacement characters; `257/257` streams fail `zlib.decompress`; `101` ASCII `/Title(...)` bookmarks intact. |

Per CAIRN-MMR-002 §2.1 (p. 6), **exact original bytes were preserved and NOT overwritten.** Both checksums are recorded here and escalated as `F-A-002` (`P0 / CRITICAL` audit blocker).

## Operating Sequence & Session Status

| Session | Role | Status | Output Directory |
|---|---|---|---|
| **Stage 0** | Baseline integrity | **COMPLETE_WITH_BLOCKERS** (no `.git/`, corrupted canonical PDF recorded) | `01_BASELINE_AND_CLAIMED_PHASES.md` |
| **Session A** | Specification, phase claims & feature preservation (read-only) | **COMPLETE_WITH_BLOCKERS** (PDF stream corruption + no JDK/SDK/CI locally) | `sessions/A/` (all 7 files created) |
| **Session B** | Whole-app bug, correctness, architecture & root-cause audit | `NOT_STARTED` | `sessions/B/` |
| **Session G** | Performance prerequisites, profiling & exhaustive optimization audit | `NOT_STARTED` | `sessions/G/` |
| **Session C** | Premium UI, visual system, shaders, textures, motion, 3D, sound & haptics | `NOT_STARTED` | `sessions/C/` |
| **Session D** | CI/CD, workflow, build & release root-cause audit | `NOT_STARTED` | `sessions/D/` |
| **Session E** | Independent adversarial QA & regression audit | `NOT_STARTED` | `sessions/E/` |
| **Session F** | Integrator, dispute resolver & remediation manager | `NOT_STARTED` (blocked until A–E & G complete) | `sessions/F/` |

## Strict Read-Only Boundary Notice (Session A)

Zero modifications were made during Session A to:
- `native/` application source, Room schema v5 (`5.json`), tests, assets, or Gradle files
- `.github/workflows/*.yml` or `scripts/quality/*`
- `docs/spec/Cairn_Master_Manager_Specification.pdf`
- Root web preview files (`src/`, `package.json`, `vite.config.ts`)
- Existing `docs/agent-control/` core files (preserved intact for Session F reconciliation)

## Next Action

1. Supply an **uncorrupted binary copy** of `Cairn_Master_Manager_Specification.pdf` (9,818,343 bytes, SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`) so the 412-page visual/text review can complete without `U+FFFD` corruption.
2. Run **Sessions B, G, C, D, and E** in read-only mode on isolated branches (or serialized if working without `.git/`), then execute **Session F** reconciliation.
3. Run GitHub Actions CI (`repo-checks.yml`, `native.yml`, `cairn-qa-emulator.yml`) on a Git-tracked copy with JDK 17 + Android SDK 36 to obtain real compile/unit/lint/emulator verification.
