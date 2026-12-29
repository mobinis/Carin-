# Remediation Dependency Graph

1. **Gate 0 — Baseline Truth & PDF Integrity** -> Stage 3 replaces corrupted `docs/spec/` PDF with verified `d5bb0d33...` and reconciles `docs/agent-control/` counts.
2. **Gate 1 — Audits A–G** -> **COMPLETE** (all 7 session directories populated and validated).
3. **Gate 2 — Safe Non-Protected Stage 3 Fixes** -> `F-B-001` (audio release), `F-B-002` (widget scope), `F-D-003` (CI `git diff` warning). Zero protected invariants touched.
4. **Gate 3 — External Unblock (Git + GitHub Actions CI)** -> Push Git-tracked copy; run `repo-checks.yml`, `native.yml`, `cairn-qa-emulator.yml`; verify `@v6/@v7/@v8` pins (`F-D-006`) and check `"Today"` vs `"Home"` test selectors (`F-E-002`).
5. **Gate 4 — Correctness & Owner Decisions** -> `OQ-A-003` (12/14/16 domain roster), `OQ-A-004` (web preview policy), `OQ-A-005` (`LearningOs*` engines), `OQ-A-006` (widget `Lvl`/`coins`/`XP` copy), `Type.kt` font weights (`F-B-003`), Phase 1–8 `androidTest` coverage (`F-A-004`).
6. **Gate 5 — Performance Prerequisites & Baseline** -> `benchmark` build variant, `profileinstaller`, `:macrobenchmark`, LeakCanary, Compose compiler metrics, `EXPLAIN QUERY PLAN`, real-device baselines (`DEV-LOW/MID/HI`).
7. **Gate 6 — Measured Optimization** -> `getCurrentAppStateSync()` projection, WebP drawables, font subsetting, Canvas/graph WL-STRESS, CI Lane 7.
8. **Gate 7 — Experience Foundation & Workspace Polish** -> `SanctuaryStatePanel` adoption, central `CairnFeedbackEngine`, lifecycle-paused infinite transition, 3-tier `FULL/REDUCED/STATIC` atmospheric system.
9. **Gate 8–10 — Adversarial Retest & Release Readiness** -> Full matrix, API 34/35 a11y/ATF, signed R8 release verification.
