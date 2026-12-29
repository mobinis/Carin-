# G — Performance Prerequisites Audit (CAIRN-MMR-002)

- **Campaign:** `CAIRN-MMR-002` | **Session:** `G` (Performance Engineering Principal)
- **Date:** `2026-12-28` | **Mode:** Read-only audit (zero production edits during audit)
- **Canonical PDF:** `9,818,343` B, `412` pp., SHA-256 `d5bb0d339ab7a03dd2c6e6e70cb64f7b58952a1ebcd0bd1ee4c360e14a0ec34a` (`EV-A-024`)
- **Governing Manual:** `CAIRN-MMR-002` pp. 13–16 (§6A), pp. 34–36 (§16A–C), pp. 42–47 (§21.1–§21.16)

## 1. Prerequisite Gate Verdict (P0–P6)

| Gate | Requirement | Status | Observed Evidence |
|---|---|---|---|
| **P0 / P1 — Source & Build Integrity** | Exact Git commit, clean tree, reproducible JDK 17/Gradle/SDK 36 build | **BLOCKED** | `.git/`, JDK 17, Gradle, Android SDK 36, `adb`, emulator, and `/dev/kvm` are absent locally (`F-A-001` / `F-G-001`). Toolchain declared in `native/gradle/libs.versions.toml` (67L) and `native/app/build.gradle.kts` (416L): AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, Compose BOM `2024.12.01`, M3 `1.3.1`, Nav Compose `2.8.4`, Room `2.6.1`, Robolectric `4.14.1`, `compileSdk`/`targetSdk = 36`, `minSdk = 26`. |
| **P1 / P2 — Correctness & Invariants** | Functional invariants mapped, regression suites exist, deterministic fixtures | **PARTIAL** | Static counts verified (`130` unit / `1,250` `@Test`; `15` androidTest / `81` `@Test`). Protected invariants intact (Room v5 `09205b0892ad3aba1e7b7ea51d981e92`, 13 tables, 0 FKs; Direct Boot safeguard). Gap: `0` `androidTest` references to all 6 Phase 1–8 engines (`F-A-004`). |
| **P2 / P3 — Target Hardware & Workload Model** | Representative device tiers (low/mid/high 60/90/120 Hz) + deterministic workloads | **DEFINED_NO_HW** | Matrix specified in `G_TARGET_DEVICE_AND_WORKLOAD_MATRIX.csv`. Physical hardware and local emulator unavailable; CI uses API 35 (and nightly API 34/26) emulators only — emulator numbers must NEVER be treated as physical-device GPU/battery baselines. |
| **P3 / P4 — Measurement & Instrumentation Tooling** | Macrobenchmark, Microbenchmark, Baseline/Startup Profiles, Perfetto, LeakCanary, Compose compiler metrics | **MISSING** | Present: `StrictMode` (DEBUG-only, `SelfCareHeroApp.kt:39–57`), R8 release minify+shrink (`isMinifyEnabled=true`, `isShrinkResources=true`), JaCoCo `0.8.12`. **Absent (`0` refs):** `androidx.benchmark`, `Macrobenchmark`, `profileinstaller`, `BaselineProfile`, `baseline-prof.txt`, `LeakCanary`, Compose compiler metrics report flag. |
| **P5 — Benchmark Build Correctness** | Profileable/release-like build variant without debug instrumentation overhead | **MISSING** | No `benchmark` or `profileable` build type declared in `native/app/build.gradle.kts` (416L). |
| **P6 — Statistical Validity** | Repeated runs, median/p90/p95/p99, raw CSV/JSON + trace retention, thermal/compilation state | **BLOCKED** | Cannot execute benchmarks until GitHub Actions + controlled hardware/runner are provisioned. Zero fabricated baselines recorded. |

## 2. Verified Static Asset & Architecture Inventory (Facts Only)

- **Module layout:** Single Gradle module `:app` (`native/settings.gradle.kts`, 24L).
- **Fonts (`native/app/src/main/res/font/`):** `14` files totaling **`5,249,940` B** (~5.01 MiB): `noto_serif_bold.ttf` (611,904 B), `noto_serif_regular.ttf` (588,876 B), `noto_serif_display_bold.ttf` (568,796 B), `noto_serif_display_regular.ttf` (559,120 B), `noto_sans_bold.ttf` (515,752 B), `noto_sans_regular.ttf` (512,672 B), `inter_bold.otf` (271,436 B), `inter_semibold.otf` (270,760 B), `inter_medium.otf` (269,692 B), `inter_regular.otf` (258,992 B), `jetbrains_mono_bold.ttf` (208,676 B), `jetbrains_mono_semibold.ttf` (208,076 B), `jetbrains_mono_medium.ttf` (202,692 B), `jetbrains_mono_regular.ttf` (202,496 B). *(Note: 3 font families map Medium/SemiBold/Bold to the identical bold TTF — see `F-B-003` / `F-C-001`.)*
- **Raster illustrations (`native/app/src/main/res/drawable-nodpi/`):** `4` JPEGs totaling **`3,738,597` B** (~3.57 MiB): `cairn_desk_journal.jpg` (1,067,057 B), `cairn_self_love_garden.jpg` (939,199 B), `cairn_morning_sanctuary.jpg` (879,423 B), `cairn_connections_hearth.jpg` (852,918 B). Combined fonts + raster drawables = **`8,988,537` B** (~8.57 MiB) uncompressed before APK/AAB packaging.
- **Vector drawables (`res/drawable/`):** `2,736` B (`4` XML icons). **Sample plugins (`assets/sample_plugins/`):** `21,970` B (`4` `.bloomplugin` zips). **ProGuard rules (`proguard-rules.pro`):** `3,549` B.
- **Heavy state path:** `getCurrentAppStateSync()` has `25` total occurrences across `6` `main` files (`SanctuaryRepository.kt`: 12, `SanctuaryViewModel.kt`: 8, `DeviceSelfTestRunner.kt`: 2, `SanctuaryViewModelTimeBlocking.kt`: 1, `SanctuaryViewModelToolkit.kt`: 1, `SelfCareHeroWidgetProvider.kt`: 1).
- **Rendering & animation footprint (`main`):** `0` `RuntimeShader`/AGSL, `0` `RenderEffect`/blur, `0` 3D/OpenGL/Filament/Sceneform, `0` `WebView`, `1` `rememberInfiniteTransition` (`SanctuaryDepthWidgets.kt:149`), `46` `Canvas(` calls, `4` `graphicsLayer` calls, `55` `reducedMotion` checks, `90` `HapticFeedback` refs, `84` audio refs.
- **Monolithic hot file:** `SanctuaryViewModel.kt` = `4,847` L (`221,556` B).
- **Static hygiene:** `0` `GlobalScope`, `0` `runBlocking`, `0` `Thread.sleep`, `0` empty `catch {}`.

## 3. Required Unblock Sequence (Before Any Optimization Code Claims)

1. Restore Git/JDK 17/Gradle/SDK 36 execution via GitHub Actions CI (`F-A-001`, `F-D-001`).
2. Add a `benchmark` (`profileable = true`, release-minified) build type and optional `:macrobenchmark` module verifying AGP `8.7.3` + Kotlin `2.0.21` compatibility.
3. Add Compose compiler metrics/reports Gradle flag (`-PenableComposeCompilerReports=true`) to inspect stability/skippability of `AppState` and top screens.
4. Capture cold/warm/hot startup, frame-time (p50/p90/p95/p99), DB query plans (`EXPLAIN QUERY PLAN`), APK/AAB breakdown, and memory-loop traces on real devices per `G_TARGET_DEVICE_AND_WORKLOAD_MATRIX.csv`.
