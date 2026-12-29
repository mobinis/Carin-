# G — Baseline Profile & Startup Plan

1. **Current state:** `0` `BaselineProfile`, `profileinstaller`, `StartupProfile`, or `baseline-prof.txt` files exist in `native/`.
2. **Preconditions:** Green CI (`F-A-001`) + AGP `8.7.3` compatibility check for `androidx.baselineprofile` + `androidx.profileinstaller`.
3. **Recommended module setup:** Add `:macrobenchmark` (non-shipped test module) targeting `io.github.mobinis.cairn` with a `benchmark` build type (`isProfileable = true`, `initWith(getByName("release"))`, debug-signed only for local/CI profiling — never shipped!).
4. **Critical journeys to capture in `baseline-prof.txt`:**
   - Cold launch → Home settle
   - Floating dock expand → Plan (Calendar & Timeline scroll)
   - Learn → Lesson resume
   - Vault → Capture + Knowledge Map focused open
   - You → Care / Growth Lab open
5. **Verification:** Compare `CompilationMode.None()` vs `CompilationMode.Partial(BaselineProfileMode.Require)` across `10+` runs each, retaining raw JSON + `.perfetto-trace` artifacts.
