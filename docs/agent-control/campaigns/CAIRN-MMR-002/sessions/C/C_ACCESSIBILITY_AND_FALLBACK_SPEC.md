# C — Accessibility, Contrast, Scaling & Fallback Specification

- **Touch targets:** Minimum `48 × 48 dp` across all interactive controls (Phase 8 already resolved `N-BUG-48` workout/Horizon targets; verify via API 34+ Accessibility Test Framework once CI runs).
- **Text scaling:** Support `0.85f..2.0f` (`ThemePresets.kt`) without clipped headers, overlapping badges, or truncated primary actions.
- **Contrast:** Minimum `4.5:1` for body/secondary text (incl. over animated shaders/hero images via mandatory scrims) and `3:1` for large text/icons.
- **Semantics:** Stable `contentDescription` on dock/tabs/icon buttons; `heading()` on section titles; `LiveRegion` on `SanctuaryStatePanel` error/loading announcements.
- **Multi-mode fallbacks:** Works identically with `soundEnabled = false`, `hapticsEnabled = false`, `reducedMotion = true`, low-power mode, dark/light themes, and screen-reader-only navigation (zero shader/3D-only interactions).
