# C — Experience, Visual System, Shaders, Motion, 3D, Sound & Haptics Audit

- **Campaign:** `CAIRN-MMR-002` | **Session:** `C` (Experience Design & Interactive Systems)
- **Date:** `2026-12-28` | **Mode:** Read-only audit + concrete design/system specs
- **Canonical PDF References:** Visual system & agent atlas pp. `213–284` (`285–356` dup), full-canvas Visual Atlas boards `01–13` pp. `371–383`, **anti-copy rule pp. 358, 369, 384** (never copy placeholder text, fake user names, accidental hexes, or mock metrics from generated PDF imagery as approved requirements!).

## 1. Current Visual & Interaction Reality (Verified From Live Source)

- **UI stack:** 100% Jetpack Compose (`composeBom = 2024.12.01`, Material 3 `1.3.1`), `4` files in `ui/theme/`, `21` in `ui/components/`, `62` in `ui/screens/` (incl. `studio/`).
- **Theme strengths:** Charcoal dark background (`NordicDarkBg = #171D26` — pure black `#0B0F17` already retired), 5 theme presets, `fontScaleFactor` `0.85f..2.0f`, `Comfortable`/`Compact`/`Spacious` density modes, `55` `reducedMotion` references, dead `SageSanctuary*ColorScheme` removed.
- **Confirmed experience defects:**
  1. **`F-C-001` (`F-B-003`) — Fake font-weight hierarchy:** `ui/theme/Type.kt:25–44` maps `FontWeight.Medium`, `SemiBold`, and `Bold` ALL to the identical `*_bold` TTF in `CairnSerifFamily`, `CairnDisplaySerifFamily`, and `CairnHumanistSansFamily` (directly degrading `cozy_playful`, `editorial_serif`, `display_serif`, and `clean_sans` hierarchy).
  2. **`F-C-002` (`F-B-001`) — Broken audio cue:** `GrowthHubBodyAndMindMap.kt:123–129` `playSafeCueTone()` calls `tone.release()` synchronously 0ms after `startTone(TONE_PROP_BEEP, 140)`.
  3. **`F-C-003` (`F-A-005`/`F-B-006`) — Unused shared state panel:** `SanctuaryStatePanel` has `0` callers inside `ui/screens/`.
  4. **`F-C-004` (`F-A-013`/`F-B-009`) — Dock vs route label mismatch:** Floating dock shows `"Home"` (`AppShellChrome.kt:975, 1094`) while `SanctuaryRoute.TODAY.label` is `"Today"` (`SanctuaryViewModel.kt:192`) — and `4` test files still assert `"Today"`, so label migration must be coordinated with tests.
  5. **`F-C-005` — Zero shader/material/3D layer & scattered feedback:** `0` `RuntimeShader`/AGSL, `0` `RenderEffect`/blur, `0` 3D/2.5D interactive specs; `84` audio and `90` haptic references are distributed across screens instead of one central dispatcher; `1` `rememberInfiniteTransition` (`SanctuaryDepthWidgets.kt:149`).
  6. **`F-C-006` — Visual-capture verification gap:** Zero live device screenshots can be captured locally (`F-A-001`).

## 2. Five-Space Atmosphere Differentiation (Preserving One Design Grammar)

- **Home (PDF pp. 232–234 / 304–306):** Warm, alive, orienting; calm sunrise/hearth wash; protected commitments remain razor-legible.
- **Plan (pp. 235–246 / 307–318):** Precision instrument; **zero busy full-bleed shaders behind Calendar/Timeline grids** — crisp neutral surface, subtle hairline rules, exact tabular numerals.
- **Learn (pp. 247–255 / 319–327):** Curiosity & studio craft; editorial serif headings, gentle moss/sky accent cues, tactile progress tracks.
- **Vault (pp. 256–262 / 328–334):** Quiet depth & archival clarity; crisp paper-like note cards, focused-by-default Knowledge Map with list fallback.
- **You (pp. 263–272 / 335–344):** Private sanctuary; warm rose/lavender/amber accents, zero shame/punitive streak copy, calm breathing & Care rituals.
