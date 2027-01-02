# Device testing checklist

Tailored to the owner's personal use. Keep the three sections separate:
**§A** can be verified on a GitHub emulator, **§B** needs a physical phone,
**§C** covers the signed release install/upgrade/rollback path. Emulator
evidence must never be reported as physical-device evidence.

Record for every run: date, commit/tag, APK SHA-256, signer fingerprint,
device/emulator API level, tester, and links to CI runs/artifacts. Mark each
row `PASS`, `FAIL` (with bug ID), `BLOCKED` (with reason), or `WAIVED`
(owner + reason). Never leave a row blank and call the checklist done.

## §A — Emulator-verifiable (GitHub Actions)

Primary lane: API 31 instrumentation + Visual QA/chaos exploration in
`.github/workflows/cairn-qa-emulator.yml`. Nightly lane: API 34/35 matrix.

| # | Check | Expected evidence |
|---|---|---|
| A1 | Fresh install + cold launch | Instrumentation/chaos cold-launch step passes; build identity (package, version, commit, marker) verified from the installed APK |
| A2 | First-run / seeded state is honest (no fabricated completions) | JVM + instrumentation assertions; first-run screenshot reviewed |
| A3 | Five roots render and navigate: Today, Plan, Learn, Vault, You | Route sweep 15/15 + hub sweep 14/14 with screenshots; no wrong-package/wrong-destination failures |
| A4 | Capture flows (all spec types route canonically) | JVM capture-routing tests + instrumentation where present |
| A5 | PIN set/unlock/wrong-PIN/lockout logic | JVM tests; safeguards PIN-gate Compose test when present. Real biometric hardware is §B |
| A6 | Alarms/reminders scheduling logic, ringing match, cancel identity | JVM tests + instrumentation; reboot/Direct Boot delivery is §B |
| A7 | Notifications permission granted/denied states do not crash or silently drop reminders | Instrumentation/chaos with permission states toggled |
| A8 | Backup export → import → restore round-trip (app-level, not SAF picker) | JVM/instrumentation restore tests incl. staged extension restore and summary |
| A9 | Factory reset clears data, extensions, restore points, media, alarm history | JVM/instrumentation reset tests |
| A10 | Offline use: core flows with networking disabled | Emulator airplane-mode/offline step or JVM offline tests; BYOK errors surface honestly |
| A11 | BYOK AI error/cancel handling with fake endpoints | JVM transport tests (cancel disconnects, provider presets, error mapping). Live keys are §B |
| A12 | Accessibility semantics, 48dp targets, overlay pane titles | Visual QA a11y findings = 0; ATF checks where the lane supports them |
| A13 | Large font (0.85 / 1.3 / 1.5 / 2.0), dark/light theme, rotation/recreation, multi-viewport (360/390/840dp) | Chaos sweeps pass with screenshots eyeballed, not only machine verdicts |
| A14 | Process death / memory trim recovery; draft preservation | Chaos process-death step + JVM draft tests |
| A15 | Adversarial deep links / share-import payloads fall back safely | Chaos adversarial step passes |
| A16 | Strict Monkey run (seeded) with no crash/ANR/security exception | Monkey exit 0; harness restores foreground before viewport sweep |
| A17 | Performance/storage sanity: APK size, cold-launch timing, gfxinfo | CI artifacts recorded; no budget claim without a stated budget |
| A18 | Nightly API 34/35 matrix result | Recorded honestly, including genuine per-test timeouts; never hidden behind the API 31 pass |

## §B — Physical-device-only (owner's phone)

| # | Check | Notes |
|---|---|---|
| B1 | Biometric unlock success, failure, and PIN/credential fallback | Real sensor + enrolled biometrics |
| B2 | PIN lockout after repeated wrong entries; unlock after timeout | Do not test with the only copy of vault data un-backed-up |
| B3 | Alarm fires at set time with screen off | Note OEM battery settings used |
| B4 | Alarm after reboot, including before first unlock (Direct Boot) | Reboot the phone; do not unlock before the alarm time |
| B5 | Doze / OEM battery-killer behaviour overnight | Leave phone unplugged; record manufacturer/Android version |
| B6 | Exact-alarm and notification permission flows (grant, deny, revoke in Settings) | App must explain and degrade honestly |
| B7 | Full-screen ringing UI over lockscreen; dismiss/snooze | |
| B8 | SAF backup export to a real folder, then import/restore from it | Include a restore onto a fresh install if a spare device exists |
| B9 | Share-sheet import from another app (file/text) | |
| B10 | Widget content under PIN lock (no private data leak) | |
| B11 | TalkBack pass over Today, capture, Vault lock, and settings | Real TalkBack, not only semantics checks |
| B12 | Large system font + display size on the real screen | |
| B13 | Live BYOK provider with the owner's key: success, wrong key, offline, cancel mid-request | Never paste keys into issues/PRs/logs |
| B14 | Daily-use soak: normal routines for several days; battery/storage use | Record any jank, missed reminder, or data surprise as a bug |
| B15 | Headphones/Bluetooth/audio cue behaviour if used | Only if the owner uses audio cues |

## §C — Release install / upgrade / rollback

| # | Check | Notes |
|---|---|---|
| C1 | Download release APK + `.sha256` from the GitHub Release; checksum verifies | Not from a local build directory |
| C2 | Signer fingerprint matches release notes and previous release | Mismatch = stop; do not install over existing app |
| C3 | Fresh install of signed R8 APK; first run; core data creation | Spare device/emulator snapshot or after backup |
| C4 | Upgrade over previous signed build: data, PIN, alarms, extensions preserved | Export backup first; record before/after versions |
| C5 | Debug→release signer mismatch rehearsed and understood | Requires uninstall; backup first; data loss without backup |
| C6 | Backup-before-upgrade restored successfully after upgrade | Restore summary checked against expectations |
| C7 | Rollback rehearsal: uninstall → previous APK → restore pre-upgrade backup → re-set PIN/permissions/alarms | Spare device/emulator snapshot preferred |
| C8 | Downgrade attempt blocked by Android and handled per rollback guide | Expected behaviour, not a bug |
| C9 | Previous APK + checksum + pre-upgrade backup retained | Until new version survives normal use |

## Coverage summary (fill per release)

| Area | §A emulator | §B physical | §C release | Open gaps |
|---|---|---|---|---|
| Fresh install / first run | | | | |
| PIN / biometric | | | | |
| Today / Plan / Learn / Vault / You | | | | |
| Capture | | | | |
| Alarms / reboot / Direct Boot | | | | |
| Notifications / permissions | | | | |
| Backup / restore / factory reset | | | | |
| Offline / BYOK AI | | | | |
| Accessibility / large font / TalkBack | | | | |
| Performance / storage | | | | |
| Upgrade / data preservation | | | | |
