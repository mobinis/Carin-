# G — Proposed Performance Budgets (Pending Baseline Approval)

> **Status:** `PROPOSED_TARGETS` — NOT measured results. Must be calibrated against real `DEV-LOW-01`, `DEV-MID-01`, and `DEV-HI-01` baselines before enforcement (`CAIRN-MMR-002` §16A P8).

| Metric | DEV-LOW-01 (60 Hz) | DEV-MID-01 (60/90 Hz) | DEV-HI-01 (90/120 Hz) | Notes |
|---|---|---|---|---|
| Theoretical frame interval | `16.67 ms` | `16.67 / 11.11 ms` | `11.11 / 8.33 ms` | App work target ≤70% of interval |
| Janky frames (scroll/nav) | `< 5%` | `< 2%` | `< 1%` | Frozen frames (>700 ms): `0` |
| Cold start TTID (with BP) | `<= 1,800 ms` | `<= 1,100 ms` | `<= 800 ms` | Warm start: `<= 400 ms` |
| 5-space dock switch (settle) | `<= 250 ms` | `<= 150 ms` | `<= 100 ms` | Zero blocking DB reads on Main |
| Steady-state PSS memory (WL-NORM) | `<= 180 MB` | `<= 260 MB` | `<= 320 MB` | Growth after 20-loop nav <=5% |
| Release universal APK size | `<= 22 MB` | `<= 22 MB` | `<= 22 MB` | Current fonts+JPEGs alone = `8.99 MB` raw |
| Shader/effect overhead | `STATIC_ONLY` | `REDUCED` (<=1.5 ms/frame) | `FULL` (<=2.0 ms/frame) | Auto-pause when hidden/backgrounded |
| Room query (WL-STRESS P95) | `<= 35 ms` | `<= 20 ms` | `<= 15 ms` | Measured off main thread |
