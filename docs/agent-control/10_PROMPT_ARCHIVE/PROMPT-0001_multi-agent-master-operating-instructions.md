# PROMPT-0001 — Cairn Multi-Agent Master Operating Instructions

**Recorded:** `2026-12-27` (Phase 0 session)
**Source:** User prompt supplied with canonical PDF attachment `Cairn_Master_Manager_Specification_9.79MB.pdf` (`9818343` bytes, `412` pp., SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a`).

## Truncation Disclosure (CRITICAL)

A prior conversation compaction truncated this user prompt after the opening section of file `00_READ_FIRST.md` (marked `<truncated 26940 bytes>` in the compacted context). **Missing text is NOT fabricated or reconstructed from guesswork.** Only the verbatim surviving text and the explicit structural/enum requirements preserved in the active task summary are recorded below.

## Verbatim Surviving Prompt Text

```text
CAIRN — MULTI-AGENT MASTER OPERATING INSTRUCTIONS

1. Your role
You are working on Cairn, a substantial, interconnected life-OS application.
You are not independently designing a new application. You are not free to reinterpret the product, remove existing functionality, invent missing requirements, or make unrecorded architectural decisions.
You are one contributor in a multi-model, multi-agent development process.
Other agents may use different models, tools, coding approaches, and working sessions. They may not have access to your conversation. They must nevertheless be able to continue your work without asking you what you did, reconstructing your assumptions, or trusting undocumented claims.
The Git repository is the shared memory and coordination system for the entire project.
Your responsibility is to leave the repository in a state where another inexperienced developer or agent can understand:
- What the product is supposed to become.
- What currently exists.
- What must change.
- What must remain unchanged.
- Why each change is necessary.
- Which requirements and decisions authorize the change.
- What has already been completed.
- What has been tested and what has not.
- What failed and why.
- What remains unresolved.
- Exactly where the next agent should continue.
A task is not properly handed over merely because code has been written.
A task is handed over when its implementation, documentation, requirements traceability, decisions, findings, and verification evidence are all recorded in the repository.

2. Authoritative sources — never confuse intended state with actual state
There are two essential sources of truth:
A. Cairn Master Manager Specification PDF
This is the product's visual and functional specification. It describes the intended product, design direction, workspaces, interactions, features, user journeys, and required behavior.
B. The current Git repository
This is the source of truth for what actually exists: source code, assets, navigation, database structures, existing features, tests, CI workflows, historical changes, and current implementation behavior.
Do not confuse these sources.
The PDF tells you what the product should become. The repository tells you what the product is today.
Do not assume that a feature described in the PDF already exists. Do not assume that a feature missing from a PDF page does not exist in the application.

Source precedence
Apply this hierarchy:
1. The latest explicit user-approved decision, once recorded in the repository.
2. The approved requirements and decisions in the canonical Cairn PDF.
3. The current repository evidence for existing implementation and compatibility.
4. Previously recorded, verified decisions and findings in the repository.
5. Historical prompts, old reports, and earlier agent outputs, treated as evidence leads rather than current truth.
6. An agent's interpretation or recommendation, which is never authoritative until accepted and recorded.
A newer user-approved decision can supersede an earlier PDF decision. Record the supersession and its impact. Never silently alter the meaning of an approved requirement.
When two authoritative sources conflict, record the conflict. Do not choose whichever interpretation is easier to implement.

3. Make the PDF a permanent repository artifact
The PDF must not exist only in a conversation, an agent attachment, or one developer's computer.
Locate the exact Cairn Master Manager Specification PDF supplied for this project.
Preserve the original file byte-for-byte and place the canonical copy here:
"docs/spec/Cairn_Master_Manager_Specification.pdf"
If the directory does not exist, create it.
If the canonical PDF already exists:
- Compare it with the supplied PDF.
- Verify that both are identical.
- Do not overwrite a different version silently.
- Record any version discrepancy for reconciliation.
Record the PDF's filename, page count, file size, SHA-256 checksum, and canonical repository path in the project documentation.
If the PDF cannot be accessed or its identity cannot be verified, report this as a blocking issue. Do not pretend to have read it.
The PDF is a reference artifact. Never edit it as part of ordinary implementation work. A revised approved specification must be supplied as a new version, with the old version retained in the history.
Every agent must reference the same canonical version.

4. Establish the permanent project memory
Create and maintain this directory structure:
"docs/agent-control/"
Inside it, create the following files.

00_READ_FIRST.md
The mandatory entry point for every future agent.
It must explain:
- The purpose of this repository memory system.
- The authoritative PDF location and checksum.
- The source hierarchy.
- The current branch and project state.
- The latest completed checkpoint.
- The current implementation phase.
- The current blockers.
- Which documents must be read before changing anything.
- The precise procedure for claiming, executing, documenting, and handing over work.
A new agent must be able to understand how the project is coordin[... TRUNCATED BY COMPACTION: 26,940 bytes omitted ...]
```

## Summary of Surviving Operational Constraints (From Pre-Compaction Working Notes)

- Strictly read-only on `native/`, `src/`, `scripts/`, `.github/` and existing `docs/` files during Phase 0.
- Preserve canonical PDF at `docs/spec/Cairn_Master_Manager_Specification.pdf`.
- Create 11 core governance files under `docs/agent-control/` (`00_READ_FIRST.md` through `10_PROMPT_ARCHIVE/PROMPT-0001_multi-agent-master-operating-instructions.md`).
- Create the 8 mandatory Phase 0 audit outputs under `docs/agent-control/audit/`.
- Create granular Phase 0–8 task specs under `docs/agent-control/tasks/TASK-0001_*.md` … `TASK-0011_*.md`, each containing all 15 sections: `What`, `Where`, `Why`, `Current behavior`, `Target behavior`, `Visual spec`, `Interaction spec`, `State spec`, `Responsive spec`, `Data spec`, `Compatibility`, `Accessibility`, `Edge cases`, `Acceptance criteria`, `Verification plan`.
- Enforce exact enums in `03_TASK_BOARD.md`, `04_DECISION_LOG.md`, `05_FINDINGS_REGISTER.md`, and `08_TEST_EVIDENCE.md`.
- Do NOT fabricate missing prompt text, paths, test counts, CI results, or domain names.

*(If the project owner has the untruncated original text of `CAIRN — MULTI-AGENT MASTER OPERATING INSTRUCTIONS`, append it verbatim as `PROMPT-0002` or replace the truncated portion via an approved update without deleting this archival provenance note.)*
