# TASK-0001 — Phase 0 Read-Only Audit & Multi-Agent Control Checkpoint

- **Task ID**: `TASK-0001`
- **Phase**: Phase 0 — Read-only repository and preservation audit
- **Board Status**: `IMPLEMENTED_UNVERIFIED`
- **Dependencies**: None
- **Blocking Open Questions**: None for artifact creation; `OQ-0001`–`OQ-0012` logged for downstream phases
- **Related Requirements**: `CAIRN-REQ-0001`–`CAIRN-REQ-0026`
- **Related Findings**: `FND-0001`–`FND-0019`
- **Related Decisions**: `DEC-0001`–`DEC-0025`
- **Source Scope Boundary**: Read-only on `native/`, `src/`, `scripts/`, `.github/`, Room schema, tests, assets, and pre-existing `docs/`. Writes permitted ONLY under `docs/spec/Cairn_Master_Manager_Specification.pdf` and `docs/agent-control/**`.

## What

Establish the permanent, repository-resident multi-agent coordination system under `docs/agent-control/`, archive the byte-for-byte canonical specification PDF at `docs/spec/Cairn_Master_Manager_Specification.pdf`, execute safe non-mutating static inspection checks, produce all 8 mandatory Phase 0 source-audit outputs under `docs/agent-control/audit/`, and author all 11 Phase 0–8 task specifications under `docs/agent-control/tasks/`.

## Where

- Canonical PDF artifact: `docs/spec/Cairn_Master_Manager_Specification.pdf` (9,818,343 bytes; 412 pages; SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`)
- Core governance files (11):
  - `docs/agent-control/00_READ_FIRST.md`
  - `docs/agent-control/01_PROJECT_STATE.md`
  - `docs/agent-control/02_SPEC_TRACEABILITY.md`
  - `docs/agent-control/03_TASK_BOARD.md`
  - `docs/agent-control/04_DECISION_LOG.md`
  - `docs/agent-control/05_FINDINGS_REGISTER.md`
  - `docs/agent-control/06_AGENT_LEDGER.md`
  - `docs/agent-control/07_SESSION_LOG.md`
  - `docs/agent-control/08_TEST_EVIDENCE.md`
  - `docs/agent-control/09_OPEN_QUESTIONS.md`
  - `docs/agent-control/10_PROMPT_ARCHIVE/PROMPT-0001_multi-agent-master-operating-instructions.md`
- Audit outputs (8): `docs/agent-control/audit/` (`CURRENT_FEATURE_INVENTORY.md`, `FEATURE_PRESERVATION_MATRIX.json`, `CURRENT_DATA_MODEL.md`, `NAVIGATION_AND_DEEPLINK_MAP.md`, `CURRENT_QA_BASELINE.md`, `KNOWN_ISSUE_RECONCILIATION.json`, `IMPLEMENTATION_PLAN_SOURCE_MAPPED.md`, `OPEN_QUESTIONS_AND_BLOCKERS.md`)
- Task specifications (11): `docs/agent-control/tasks/TASK-0001_*.md` … `TASK-0011_*.md`
- Read-only inspection targets: `native/`, `src/`, `scripts/quality/`, `.github/`, `AGENTS.md`, `docs/` (pre-existing docs untouched)

## Why

The Cairn Master Manager Specification PDF (pp. 18, 23, 25–30, 279/351) and multi-agent operating instructions mandate an evidence-first, strictly read-only Phase 0 audit before any code modification. Without a durable repository memory system, future agents on different models or sessions risk losing context, misinterpreting intended PDF state as current code state, inventing unverified paths or domain names, or overwriting working features.

## Current behavior

Prior to this checkpoint, the specification existed only as a conversation attachment, historical QA/audit logs existed across multiple fragmented pre-existing `docs/` directories with internal contradictions (for example, `VM-Prompt9-01` header vs body, stale counts in `TEST_GAPS.md`, and claims that `src/` was deleted despite 16 root web-preview files remaining), and there was no unified `docs/agent-control/` ledger linking approved requirements, live source paths, open questions, and granular phase tasks.

## Target behavior

The repository holds 31 verified, mutually consistent coordination and audit files under `docs/spec/` and `docs/agent-control/`. Every finding uses exact required status enums, every unverified Android/CI item is honestly marked `NOT_RUN` or `BLOCKED`, historical QA clues are reconciled without false `FIXED` claims, and future agents can resume directly at `TASK-0002` by reading `docs/agent-control/00_READ_FIRST.md`.

## Visual spec

Not applicable to UI rendering (Phase 0 is strictly read-only on application code). Documentation preserves the PDF's visual north-star separation: approved direction vs provisional approximations vs non-binding generated mockup placeholders (`Ista`, `Lina`, `Ista Bart`, `Veen`/`Vren Garden`, `Eejild New Learning`, `Yoorledge`, `Skillss`, `Python Mastery`, static bottom nav bars, unapproved fonts/hex values).

## Interaction spec

Agents interact with this checkpoint via `00_READ_FIRST.md` -> `01_PROJECT_STATE.md` -> `03_TASK_BOARD.md` -> target task file -> `06_AGENT_LEDGER.md` -> `07_SESSION_LOG.md` -> `08_TEST_EVIDENCE.md`. Application interactions are untouched in Phase 0.

## State spec

- `TASK-0001` status remains `IMPLEMENTED_UNVERIFIED` until a human owner reviews the Phase 0 audit package and any missing git/CI/toolchain evidence is reconciled in `TASK-0002`.
- All downstream statuses follow the exact `03_TASK_BOARD.md` enum (`NOT_STARTED`, `READY`, `CLAIMED`, `IN_PROGRESS`, `BLOCKED`, `IMPLEMENTED_UNVERIFIED`, `VERIFIED`, `REJECTED`, `DEFERRED`).
- `KNOWN_ISSUE_RECONCILIATION.json` records zero false `FIXED` claims; items without current runtime regression evidence remain `UNRESOLVED` or `NOT RE-TESTED`.

## Responsive spec

Not applicable (documentation-only task; no layout or viewport code changed).

## Data spec

- Zero changes to Room schema v5 (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`, 13 tables, 0 declared foreign keys), DataStore keys, Keystore vaults, or backup formats.
- `CURRENT_DATA_MODEL.md` records the exact live schema baseline.
- `docs/spec/Cairn_Master_Manager_Specification.pdf` is stored byte-for-byte with SHA-256 verification.

## Compatibility

- Must not modify `native/`, `src/`, `scripts/`, `.github/`, or any pre-existing `docs/` files.
- Must not run `git init`, `git reset`, `git clean`, or mutating QA scripts such as `scripts/quality/run-qa.sh` (which writes to `native/app/build/reports/qa-lab` and touches `/tmp/cairn_qa_step.log`).
- Preserves compatibility with existing repository QA scripts (`verify_agent_skills.py`, `validate-test-inventory.py`, `check_kotlin_syntax.py`, `check_static_quality.py`).

## Accessibility

Documentation uses plain Markdown hierarchy, explicit table headers, exact identifiers, and zero reliance on color alone to convey status or risk severity. No application accessibility behavior is altered in Phase 0.

## Edge cases

- **Missing `.git/` directory** (`fatal: not a git repository`): cannot read branch name, HEAD commit SHA, or git diff; recorded as `FND-0001` / `BLOCKED`.
- **Missing Android toolchain**: no `java`, `javac`, `gradle`, `adb`, `sdkmanager`, Android SDK 36, emulator, `/dev/kvm`, or release signing; static Python/Node/bash checks are explicitly separated from Android runtime verification.
- **Truncated `PROMPT-0001` input**: earlier compaction truncated part of User Request #5 (`<truncated 26940 bytes>`); missing prompt text is explicitly disclosed and never fabricated.
- **Truncated `node --test` stdout** (`TST-0005`): stdout truncated after 600 chars showing first 3 `ok` subtests; recorded as `PARTIAL` with no invented total subtest count.
- **PDF duplication and internal defects**: pages `1–106 == 107–212`, `213–284 == 285–356`, `357–384 == 385–412`; visual defects logged as `FND-0016` (overlapping cards, text over hero, truncated copy, index swap, `"SOURCE NAME REQUIRED"`).
- **Missing `pdfinfo`/`pdftotext`**: PDF metadata recorded from attachment metadata (`412` pages) and filesystem/checksum (`9818343` bytes, SHA-256).

## Acceptance criteria

- Canonical PDF exists at `docs/spec/Cairn_Master_Manager_Specification.pdf` and passes `sha256sum` matching `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`.
- Exactly 31 files exist across `docs/spec/` (1) and `docs/agent-control/` (11 core + 8 audit + 11 task specs).
- Both JSON audit files (`FEATURE_PRESERVATION_MATRIX.json`, `KNOWN_ISSUE_RECONCILIATION.json`) pass `python3 -m json.tool` validation.
- All 16 `wl_*` and 12 `dom_*` Growth Lab domains are named accurately from live source (zero invented names, discrepancy vs PDF `14` documented in `FND-0002` and `OQ-0001`).
- Zero application code, schema, test, asset, workflow, or pre-existing `docs/` files are modified.
- All 15 mandatory task-spec sections appear in every file under `docs/agent-control/tasks/`.

## Verification plan

- Run `python3 -m json.tool` on `docs/agent-control/audit/FEATURE_PRESERVATION_MATRIX.json` and `docs/agent-control/audit/KNOWN_ISSUE_RECONCILIATION.json`.
- Run `sha256sum docs/spec/Cairn_Master_Manager_Specification.pdf`.
- Run `find docs/agent-control docs/spec -type f | sort` and `wc -l` confirming exact count `31`.
- Cross-check previously recorded static check results (`TST-0001`–`TST-0007`) and confirm `TST-0101`–`TST-0109` remain honestly recorded as `NOT_RUN` / `BLOCKED`.
- Human owner / CI-connected agent sign-off required to promote `TASK-0001` from `IMPLEMENTED_UNVERIFIED` to `VERIFIED`.
