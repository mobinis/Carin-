# C — Central Audio & Haptic Feedback Specification

- **Defect fixed in Stage 3 (`F-B-001`):** `GrowthHubBodyAndMindMap.kt:123–129` `playSafeCueTone()` releases `ToneGenerator` at 0ms; update to match `TimeBlockingAlmanacViews.kt:114–128` (`durationMs + 100L` delayed release).
- **Long-term target (`TASK-C-005`):** Replace `84` scattered audio refs / `90` haptic refs with a single `CairnFeedbackEngine` honoring:
  - Independent `soundEnabled` and `hapticsEnabled` user settings + OS silent/vibrate/Do Not Disturb.
  - Rate limit / debounce (`>= 80 ms` per event class) to prevent overlap/spam.
  - **Intentionally silent events:** Typing, passive scrolling, list recomposition, focus churn, background saves, repeated no-op taps.
  - **Optional subtle sounds:** Task/timer completion, workout interval cue, dock expand (ultra-soft), Undo/error alert.
  - **Audio focus:** Never interrupt or duck user music/podcasts for micro-feedback; use short `AudioAttributes.USAGE_ASSISTANCE_SONIFICATION` cues or `SoundPool` preloaded `< 250 KB` total.
  - **Never rely on audio alone** to convey state.
