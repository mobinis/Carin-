# C — Lifecycle-Aware Shader & Atmospheric Background Spec

- **Current repo state:** `0` `RuntimeShader`/AGSL and `0` `RenderEffect` calls exist.
- **Target API compatibility:** AGSL `RuntimeShader` requires **API 33+**. Cairn has `minSdk = 26`, so a **3-tier fallback ladder is mandatory**:
  1. **`FULL` (API 33+, DEV-HI-01, battery >20%, !reducedMotion):** Low-frequency soft drifting light-wash shader (max 1 pass, <=30 fps throttle when ambient, pause completely when screen invisible or app backgrounded), `<= 2.0 ms/frame` GPU budget.
  2. **`REDUCED` (API 26–32 or DEV-MID-01, !reducedMotion):** Precomputed soft radial Compose `Brush` with gentle crossfade on route/time-of-day change — **zero per-frame continuous redraw**.
  3. **`STATIC` (DEV-LOW-01, power-saver mode, reducedMotion=true, screenshots/tests):** Deterministic static gradient/matte surface.
- **Hard restrictions:** Allowed ONLY as restrained ambiance behind **Home header**, **Learn hero**, **Vault map edge**, and **You sanctuary/breathing**. Strictly **STATIC** on **Plan Calendar, Timeline, Tasks, Settings, Reflect editor, and Insights**.
