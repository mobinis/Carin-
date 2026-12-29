# C — Motion & Interaction Specification

- **Motion tokens (`NEW_PROPOSAL`):**
  - `Micro`: `90–140 ms` (press scale, checkbox/toggle, focus tint)
  - `Standard`: `180–240 ms` (tab switch, card expand/collapse, state panel crossfade)
  - `Spatial`: `240–320 ms` (floating dock spring, bottom sheet, predictive Back)
  - `Ambient`: breathing stone cadence (must obey `Lifecycle` `ON_PAUSE`/`ON_STOP` — audit `SanctuaryDepthWidgets.kt:149`!)
- **Interruption & reversal:** Every spring/transition must be interruptible mid-flight (no locked taps during animations).
- **Reduced motion:** All `55` existing `reducedMotion` checks preserved and expanded to new primitives: swap translate/scale/spring animations to crisp `<= 100 ms` alpha crossfade or instant state change.
