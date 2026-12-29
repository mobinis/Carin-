# PROMPT-0002 — 2026-12-29 — Pull latest `main`, fix CI/bugs, delete web preview

**Session:** `AGL-0012` (OpenCode Mobile agent)

## User instruction (archived verbatim / near-verbatim)

> Pull latest `main` from `https://github.com/mobinis/Carin-.git`, read/understand the new commits, fix all CI compile errors, remove the obsolete React/Vite preview, and fix any remaining bugs/errors — "fix the ci and work bugs delete the preview and make sure fix every error and bugs".

## Context at request time

- Local repository `/root/projects/Carin`, branch `main`, local HEAD `b469357`.
- Earlier `AGL-0011` reconciliation docs were stashed before pull.
- Remote advanced to `4a80e3a` (`81f9bf8`, `4a80e3a`), which reintroduced the root React/Vite preview and added campaign docs + asset budget script.
- CI at `4a80e3a`: Repository Checks passed; Native Android APK and Visual QA failed with 5 compile root causes (`FND-0020`).
- User explicitly authorized deleting the root preview, superseding earlier `OQ-0004` open question (`DEC-0026`).

## Outcome summary

- Pulled fast-forward to `4a80e3a`; merged prior doc reconciliation and pulled campaign updates.
- Fixed 5 compile root causes in 7 Kotlin files (`style.surfaceSunken`, `GlobalSearchOverlay` arg names, exhaustive `AppShellChrome` `when`, `null` cascade branch, `completed == true`).
- Deleted `src/`, `index.html`, `metadata.json`, `package.json`, `tsconfig.json`, `vite.config.ts`, duplicate `public/images/`; kept `public/assets/` PDFs and native drawables.
- Updated `docs/agent-control/` registers + `docs/rebuild/DELETION_LOG.md`; local Tier 1 QA `20/20 PASS`; CI re-verification pending post-push.
