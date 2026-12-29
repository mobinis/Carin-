# Session B — Repair Task Candidates

- **`MMR-ENG-001` (P2, Ready Now):** Fix `playSafeCueTone()` premature `ToneGenerator.release()` in `GrowthHubBodyAndMindMap.kt:123–129` (match `TimeBlockingAlmanacViews.kt` delayed release + respect `soundEnabled` & `Looper`).
- **`MMR-ENG-002` (P2, Ready Now):** Replace raw `CoroutineScope(Dispatchers.IO)` with `SupervisorJob() + Dispatchers.IO` companion scope in `SelfCareHeroWidgetProvider.kt`.
- **`MMR-ENG-003` (P2, Blocked on Session G/C):** Resolve fake Medium/SemiBold font mapping in `Type.kt:25–44` alongside font-bundle size budget (`5.25 MB`).
- **`MMR-ENG-004` (P1, Blocked on OQ-A-005):** Integrate or remove orphaned `LearningOsEngine.kt` & `LearningHierarchyEngine.kt` after owner decision.
- **`MMR-ENG-005` (P2, After CI baseline):** Wire `ProgressOsEngine.append*Idempotent` into canonical persistence or remove UUID-only stubs.
- **`MMR-ENG-006` (P2, With Session C):** Adopt `SanctuaryStatePanel` across all 5 workspace screens.
- **`MMR-ENG-007` (P2, After CI baseline):** Wire remaining non-protected Home sections (`16` `hideWiredInUi=false`) or explicitly classify permanently protected sections.
- **`MMR-ENG-008` (P2, Deferred until CI green):** Progressive modular split of `SanctuaryViewModel.kt` (`4,847L`) by workspace.
