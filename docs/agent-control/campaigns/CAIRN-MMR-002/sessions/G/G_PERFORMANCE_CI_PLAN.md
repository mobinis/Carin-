# G — Performance CI Regression Plan (Lane 7)

- **Separate deterministic checks from noisy hardware metrics (`CAIRN-MMR-002` §24):**
  1. **PR-safe deterministic checks (ubuntu-latest):** APK/AAB total size, DEX count, raw `res/font` + `res/drawable-nodpi` byte ceilings, Compose compiler unstable-class report diff, and `validate-test-inventory.py`.
  2. **Non-blocking CI advisory (API 35 emulator):** Macrobenchmark smoke verifying zero crash and valid JSON output — **never** fail PRs on emulator frame-time jitter.
  3. **Controlled physical/self-hosted device lane (release/weekly):** True cold/warm startup, scroll frame pacing (p50/p90/p95/p99), WL-STRESS heap growth, and `EXPLAIN QUERY PLAN` regression comparison with tolerance bands based on observed variance.
  4. **Honesty rule:** When the controlled hardware lane is absent, mark Lane 7 **`BLOCKED`**, never `PASS`.
