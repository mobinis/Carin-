# Cairn release documentation

Cairn's primary user is its owner. Release preparation therefore prioritises a
reliable personal installation, safe upgrades, backup/restore, and rollback over
public-store polish.

Canonical version source: `native/app/build.gradle.kts` (`versionName` /
`versionCode`). Do not treat version strings copied into other documents as
authoritative.

## Documents

- [Personal-use release checklist](PERSONAL_USE_RELEASE_CHECKLIST.md) — the
  go/no-go gate for each signed personal release.
- [Device testing checklist](DEVICE_TESTING_CHECKLIST.md) — emulator,
  physical-device, and install/upgrade/rollback checks, kept separate so
  emulator evidence is never presented as physical-device evidence.
- [Install, upgrade, and rollback](INSTALL_UPGRADE_ROLLBACK.md) — owner-facing
  instructions for sideloading Cairn safely.
- [Release notes template](RELEASE_NOTES_TEMPLATE.md) — copy to
  `notes/vX.Y.Z.md` for each release and paste into the GitHub Release.

## Current release state

- Prepared version: **3.6.1** (`versionCode = 38`), pending owner approval to
  merge the release-preparation PR, provision signing secrets, and tag
  `v3.6.1`.
- No signed release APK has been published yet. Debug APKs are test builds with
  a different signer; they cannot upgrade over a signed release build (or vice
  versa) without uninstalling, which deletes local app data.
- Licence and branch protection are optional for personal use and remain owner
  decisions before any public distribution.
