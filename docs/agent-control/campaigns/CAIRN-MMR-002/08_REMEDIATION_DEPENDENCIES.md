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
11. **Gate 11 — Amendment Audits (Sessions H & I)** -> **COMPLETE 2026-12-29** (read-only): `sessions/H/H_EXTENSION_PLATFORM_AUDIT.md`, `sessions/I/I_PDM_ECOSYSTEM_AUDIT.md`. Resolves `OQ-A-003` (14 = `CANONICAL_DOMAIN_SEEDS` Transformation Domains; WL-16/PD-6/legacy-12 are distinct preserved systems).
12. **Gate 12 — Amendment Specifications** -> **COMPLETE 2026-12-29**: `sessions/H/H_UNIVERSAL_EXTENSION_PLATFORM_SPEC.md` (D-EXT-1…13), `sessions/I/I_PDM_ECOSYSTEM_SPEC.md` (D-PDM-1…8), `10_SHARED_EXTENSION_PDM_ARCHITECTURE.md`, `11_FEATURE_PRESERVATION_AND_MIGRATION_MATRIX.md`, `12_IMPLEMENTATION_TASK_BOARD.md` (EXT-T1…T13, PDM-T1…T4, EXT-INT-01).
13. **Gate 13 — Amendment Implementation (sequenced, CI-verified per task)** -> Wave 0: EXT-T1 (BuildConfig host profile), EXT-INT-01 (WL misroute fix). Wave 1: EXT-T2/T3/T4/T5. Wave 2: EXT-T6/T7/T10. Wave 3: EXT-T8, PDM-T1/T2/T3. Wave 4: PDM-T4, EXT-T9. Wave 5: EXT-T11/T12/T13. No legacy format retirement until EXT-T6 + EXT-T10 + EXT-T12 verify.
