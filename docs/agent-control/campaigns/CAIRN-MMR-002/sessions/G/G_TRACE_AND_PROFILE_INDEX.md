# G — Trace & Profile Index

- **Status:** `0` runtime Perfetto / Macrobenchmark / Allocation / Heap-dump traces exist in the repository as of `2026-12-28`.
- **Reason:** Local container lacks JDK 17, Gradle, Android SDK 36, `adb`, emulator, and `/dev/kvm` (`F-A-001` / `F-G-001`). Remote GitHub Actions API is inaccessible.
- **Required artifact layout once unblocked:** `docs/agent-control/campaigns/CAIRN-MMR-002/evidence/<commit_sha>/<device_tier>/<scenario_id>/` containing raw `.perfetto-trace`, Macrobenchmark `benchmarkData.json`, `dumpsys meminfo`, `apkanalyzer` breakdown, and Compose compiler CSV/TXT reports.
