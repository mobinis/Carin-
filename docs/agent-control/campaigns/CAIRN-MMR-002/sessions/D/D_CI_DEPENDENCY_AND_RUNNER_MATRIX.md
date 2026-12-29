# Session D — CI Dependency, Toolchain & Runner Matrix

| Layer | Configured Version / Spec | Source |
|---|---|---|
| Runner | `ubuntu-latest` (runner-aware RAM cap: `>=12GB`→4G/6G, else 2G/4G) | `.github/actions/setup-cairn-android/action.yml:80–93` |
| JDK | Temurin `17` | `action.yml:25–28`, `build.gradle.kts:183–188` |
| AGP / Kotlin / KSP | `8.7.3` / `2.0.21` / `2.0.21-1.0.28` | `native/gradle/libs.versions.toml:2–4` |
| Android SDK | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, `build-tools = 36.0.0` | `build.gradle.kts:119–124`, `action.yml:11–15` |
| Compose / M3 / Nav / Room | BOM `2024.12.01` / `1.3.1` / `2.8.4` / `2.6.1` | `libs.versions.toml:8–11` |
| Robolectric Offline Cache | Dual separate configs: `sdk34` (runtime) + `sdk35` (compile sandbox) | `build.gradle.kts:97–115` |
| Node (QA scripts) | Node `22` | `repo-checks.yml:76`, `cairn-qa-emulator.yml:71` |
| Local Verification Status | **20/20 static/self-test/node checks PASSED (rc=0)** | Session D execution 2026-12-28 |
