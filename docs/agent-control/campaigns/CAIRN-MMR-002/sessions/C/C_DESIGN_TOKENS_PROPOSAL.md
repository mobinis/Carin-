# C — Design Tokens Proposal (Tagged by Approval Status)

> Every token carries an explicit status per `CAIRN-MMR-002` §C4: `CURRENT_VERIFIED`, `APPROVED_FROM_PDF`, `NEW_PROPOSAL`, `NEEDS_APPROVAL`, or `NOT_SUPPORTED`.

- **Color Foundations:**
  - `NordicDarkBg = #171D26` (`CURRENT_VERIFIED` — charcoal dark foundation, non-pure-black per PDF rule)
  - Warm light paper foundation & earthy/pastel semantic accents (`CURRENT_VERIFIED` in `ThemePresets.kt`; final hex adjustments over PDF imagery `NEEDS_APPROVAL` — anti-copy rule pp. 358/369/384).
- **Typography (`ui/theme/Type.kt`):**
  - `inter_{regular,medium,semibold,bold}.otf` (`CURRENT_VERIFIED` — true 4-weight scale)
  - `jetbrains_mono_{regular,medium,semibold,bold}.ttf` (`CURRENT_VERIFIED` — tabular numerals for clocks, timers, Timeline hours, stats)
  - `noto_serif_*`, `noto_serif_display_*`, `noto_sans_*` (`CURRENT_VERIFIED` defect `F-B-003`: only Regular + Bold TTFs bundled; `Medium` and `SemiBold` currently alias to Bold — `NEW_PROPOSAL`: either bundle authentic Medium/SemiBold or map `Medium` → Regular and `SemiBold`/`Bold` → Bold with slight tracking adjustment until variable fonts are approved).
- **Layout & Density:** `Comfortable` / `Compact` / `Spacious` (`CURRENT_VERIFIED`), 16dp base screen gutter, 48dp minimum interactive touch targets, edge-to-edge system bar insets (`CURRENT_VERIFIED` static).
- **Radii & Elevation:** Soft rounded cards (16–24dp), dock capsule (28dp), chip pill (100dp), hairline 1dp border over flat shadow on low-tier devices (`NEW_PROPOSAL`).
