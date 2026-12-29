# 00_READ_FIRST — Cairn Multi-Agent Coordination Entry Point

> **Mandatory start point for every developer and coding agent.** Read this file before touching any code, schema, asset, workflow, or coordination document.

---

## 1. Purpose of This Repository Memory System

`docs/agent-control/` is the permanent, model-agnostic shared memory and coordination ledger for **Cairn** (`io.github.mobinis.cairn`). Future contributors may use different models, tools, or sessions without access to prior chat transcripts. Everything required to understand:

- What Cairn is supposed to become (**intended state**)
- What actually exists in the codebase (**actual state**)
- What must change, what must be preserved, and why
- Which decisions, requirements, and findings authorize each change
- What has been completed, verified, failed, or remains unverified
- Exactly where the next agent should continue

must live here, backed by verifiable repository evidence.

---

## 2. Authoritative Specification PDF (Permanent Artifact)

| Field | Verified Value |
|---|---|
| Canonical repository path | `docs/spec/Cairn_Master_Manager_Specification.pdf` |
| Original upload filename | `Cairn_Master_Manager_Specification_9.79MB.pdf` |
| Page count | `412` |
| File size | `9,818,343` bytes |
| SHA-256 checksum | `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` (verified & restored in `CAIRN-MMR-002` Stage 3; prior corrupted `ac2376f2...` copy record preserved in `campaigns/CAIRN-MMR-002/03_FINDINGS_MASTER.json`) |
| Mutability | **READ-ONLY reference artifact.** Never edit in ordinary work. New approved revisions must be supplied as new versions with prior history preserved. |

**Important PDF structure note (duplicate sections):**
- pp. `1–106` == pp. `107–212` (verbatim duplicate)
- pp. `213–284` (`REVISION 2 | 27 DEC 2026`, Phase 4 visual specification) == pp. `285–356` (verbatim duplicate)
- pp. `357–384` (`COMPLETE VISUAL ATLAS`, 13 full-canvas boards pp. `371–383`) == pp. `385–412` (verbatim duplicate)

See `02_SPEC_TRACEABILITY.md` for confirmed PDF layout defects (overlapping cards pp. 215/287 & 224/296, text over hero p. 221/293, truncated string `"understand an"` p. 263/335, index swap p. 283/355, `"SOURCE NAME REQUIRED"` 14-domain placeholders p. 272/344) and non-binding generated placeholders that must **never** be copied into production.

---

## 3. Source Precedence Hierarchy

When sources disagree, apply this exact order — **never** pick whichever interpretation is easiest to implement:

1. **Latest explicit user-approved decision**, once recorded in `04_DECISION_LOG.md`.
2. **Approved requirements and decisions in the canonical PDF** (`docs/spec/Cairn_Master_Manager_Specification.pdf`).
3. **Current repository evidence** for actual implementation, schemas, assets, tests, and compatibility.
4. **Previously recorded, verified decisions and findings** in this repository.
5. **Historical prompts, old reports, and earlier agent outputs** (including `docs/quality/*`, `docs/engineering/*`, `docs/context/*`, and BloomQuest sections pp. 69–106) — treated as **evidence leads**, not current truth.
6. **An agent's interpretation or recommendation** — never authoritative until accepted and recorded.

When two authoritative sources conflict, record the conflict in `04_DECISION_LOG.md` / `05_FINDINGS_REGISTER.md` / `09_OPEN_QUESTIONS.md`. Do not resolve conflicts silently.

---

## 4. Current Repository, Branch & Checkpoint State

| Field | Status |
|---|---|
| Repository identity | `https://github.com/mobinis/Carin-.git` (clone of record; historical alias `mobinis/Self-care-and-life-changing-v3` in `AGENTS.md`/PDF) |
| Git metadata (`.git/`) | **PRESENT** (verified 2026-12-29 by `AGL-0012`). Branch `main`, pulled `b469357` → `4a80e3a` (`81f9bf8`, `4a80e3a`); compile fixes + preview deletion committed/pushed by `AGL-0012`. Do **NOT** run `git init`, `reset`, or `clean` without authorization. |
| Primary production codebase | Native Android app under `native/` (`applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`) |
| Root web preview (`src/`) | **REMOVED** 2026-12-29 under explicit user instruction (`AGL-0012`, `DEC-0026`, `FND-0022`): `src/`, `index.html`, `metadata.json`, `package.json`, `tsconfig.json`, `vite.config.ts`, and duplicate `public/images/` deleted. `public/assets/` PDFs kept. |
| Latest completed checkpoint | **Phases 1–8 code `IMPLEMENTED_UNVERIFIED`; CI compile fixes applied + web preview removed (`AGL-0012`, 2026-12-29)** — local static checks + Tier 1 QA `20/20 PASS`; awaiting post-push GitHub Actions CI result |
| Current implementation phase | **`TASK-0002` CI-compile gate in progress** — 5 compile root causes fixed locally; CI re-run is the required proof before claiming any phase verified |
| App code modified in Phase 0? | **NO.** Phase 0 / `AGL-0011` were docs-only; `AGL-0012` changed 7 Kotlin files + deleted obsolete root web preview per user instruction. |

---

## 5. Current Top Blockers

1. **CI compile historically FAIL at `4a80e3a` (fixed locally, awaiting post-push CI) + no local JDK/Android SDK/Gradle/`adb`/emulator/KVM** — GitHub Actions Native APK (`52432120786`) and Visual QA (`52432120881`) failed at `4a80e3a` with 5 compile root causes (`FND-0020`); `AGL-0012` fixed all 5 minimally (see `07`/`08`). Local Android checks remain `BLOCKED`; CI must confirm after push (`TASK-0002`). Repository Checks (`52432120820`) PASS.
2. **Uncompiled Prompt 9 / Prompt 10 edits in live source** — ~25 follow-up entries in `docs/quality/BUG_REGISTER.md:185–225` are `PARTIALLY VERIFIED` with CI compile still pending; `VM-Prompt9-01` header contradicts its body (`VERIFIED` at L163 vs `PARTIALLY VERIFIED` at L179).
3. **Three-way domain roster discrepancy (12 vs 14 vs 16)** — PDF mandates preserving `"14 existing Growth Lab domains"`, `WholeLifeDomainCatalog.kt` defines **16 `wl_*` domains**, and `domain/Models.kt` defines **12 `dom_*` IDs + 12 `*DomainConfidence` fields** (currently never written anywhere; always render `0`).
4. **Orphaned Prompt 10 engines** — `ProgressOsEngine.kt` (contains no-op stubs and `streakDays = longestStreak` bug), `LearningOsEngine.kt`, and `LearningHierarchyEngine.kt` have zero callers in `main` (`N-P10ORPHAN-01`).
5. **Unresolved design/product decisions** — exact final color hex tokens, typography family (Option A personality approved; font family open), dark-theme foundation (`NordicDarkBg = #0B0F17` is near pure black vs PDF charcoal rule), bottom navigation shell (static 5-tab bar vs floating expandable dock), and domain roster consolidation.

See `09_OPEN_QUESTIONS.md` and `audit/OPEN_QUESTIONS_AND_BLOCKERS.md` for the full list.

---

## 6. Mandatory Reading Order Before Changing Anything

1. `docs/agent-control/00_READ_FIRST.md` (this file)
2. `docs/agent-control/01_PROJECT_STATE.md` (verified live state, inventory, toolchain)
3. `docs/agent-control/03_TASK_BOARD.md` (task status, dependencies, ready queue)
4. `docs/agent-control/04_DECISION_LOG.md` (approved decisions & repository constraints)
5. `docs/agent-control/05_FINDINGS_REGISTER.md` (defects, limitations, historical clues)
6. `docs/agent-control/08_TEST_EVIDENCE.md` (what actually passed/failed/was blocked)
7. `docs/agent-control/09_OPEN_QUESTIONS.md` (blocking decisions before implementation)
8. `AGENTS.md` (repository engineering rules, protected invariants, Android skill index)
9. Relevant `docs/agent-control/audit/*.md` / `*.json` and `docs/agent-control/tasks/TASK-*.md` for your assigned task
10. Relevant sections of `docs/spec/Cairn_Master_Manager_Specification.pdf`

---

## 7. Procedure for Claiming, Executing, Documenting & Handing Over Work

1. **Check task readiness:** Open `03_TASK_BOARD.md`. Pick only a task in status `READY` whose dependencies are all satisfied. Never start a `BLOCKED` or `NOT_STARTED` task whose prerequisites are open.
2. **Claim the task:** Record your agent identifier, model/environment, date, and target task ID in `06_AGENT_LEDGER.md` and update the task status to `CLAIMED` (then `IN_PROGRESS`) in `03_TASK_BOARD.md`.
3. **Read task spec & inspect live source:** Read the full 15-section file under `docs/agent-control/tasks/TASK-*.md` and verify every referenced file path against the live tree before editing.
4. **Respect protected invariants (`AGENTS.md` §5):** Do not modify Room schema version `5`, backup encryption, PIN/biometric lock, Keystore ciphers, Direct Boot alarm storage, `AndroidManifest.xml` exported components/permissions, app identity (`io.github.mobinis.cairn`), or signing config unless explicitly authorized.
5. **Implement minimally & honestly:** Prefer extending canonical models over creating duplicates. Never weaken/delete/skip failing tests, catch and ignore exceptions, or copy placeholder PDF text/tokens.
6. **Verify truthfully:** Record exact commands, exit codes, environment limitations, and counts in `08_TEST_EVIDENCE.md` using only `PASS`, `FAIL`, `NOT_RUN`, `BLOCKED`, `PARTIAL`, `NOT_APPLICABLE`. Do not promote a task to `VERIFIED` without executed verification evidence; use `IMPLEMENTED_UNVERIFIED` when code changed but runtime/CI verification could not run.
7. **Update control docs before stopping:**
   - Update `03_TASK_BOARD.md`
   - Record any new decisions in `04_DECISION_LOG.md`
   - Record any defects/findings in `05_FINDINGS_REGISTER.md` (and `docs/engineering/ENGINEERING_LESSONS.md` for meaningful bug fixes)
   - Update `01_PROJECT_STATE.md` if counts, phase, or blockers changed
   - Append a dated entry to `07_SESSION_LOG.md` (**append-only** — never rewrite prior history)
   - Release or hand over your row in `06_AGENT_LEDGER.md`

---

## 8. File Index (`docs/agent-control/`)

- `00_READ_FIRST.md` — Entry point and operating protocol (this file)
- `01_PROJECT_STATE.md` — Verified live snapshot of repo, stack, schemas, and blockers
- `02_SPEC_TRACEABILITY.md` — Requirement-by-requirement traceability (`CAIRN-REQ-0001`+)
- `03_TASK_BOARD.md` — Dependency-ordered board across Phases 0–8
- `04_DECISION_LOG.md` — Decisions classified by authority label
- `05_FINDINGS_REGISTER.md` — Defects, limitations, contradictions, and historical clues
- `06_AGENT_LEDGER.md` — Active/completed agent claims and handoffs
- `07_SESSION_LOG.md` — Append-only chronological session record
- `08_TEST_EVIDENCE.md` — Executed checks, truncated/partial outputs, and blocked suites
- `09_OPEN_QUESTIONS.md` — Unresolved questions and approval gates
- `10_PROMPT_ARCHIVE/PROMPT-0001_multi-agent-master-operating-instructions.md` — Verbatim surviving prompt excerpt
- `audit/` — 8 mandatory PDF Phase 0 audit deliverables
- `tasks/` — Granular 15-section task specifications (`TASK-0001` … `TASK-0011`)
