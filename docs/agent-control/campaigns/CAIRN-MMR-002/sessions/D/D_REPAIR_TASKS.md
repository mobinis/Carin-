# Session D — CI Repair Task Candidates

- **`MMR-CI-001` (P2, Ready Now):** Replace silent `git diff ... || true` in `repo-checks.yml:43` and `cairn-qa-emulator.yml:85` with explicit `::warning::` diagnostic + preserve fallback only for missing shallow base ref.
- **`MMR-CI-002` (P1, Requires GitHub Repo):** Dispatch `repo-checks.yml`, `native.yml`, and `cairn-qa-emulator.yml` on Git-tracked commit; verify `@v6/@v7/@v8` action tags resolve cleanly and record run IDs.
- **`MMR-CI-003` (P2, After Session G):** Add Lane 7 APK-size & Macrobenchmark/Baseline-Profile tracking job.
- **`MMR-CI-004` (P3, Policy):** Document API 34/35 nightly matrix coverage gap and optional PR label trigger.
