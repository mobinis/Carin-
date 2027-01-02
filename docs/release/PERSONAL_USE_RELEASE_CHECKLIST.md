# Personal-use release checklist

Copy this file's tables into `notes/vX.Y.Z.md` for each release (or link the
filled release notes) and record evidence links. A box may only be ticked with
evidence; write `BLOCKED` / `WAIVED (owner, date, reason)` instead of leaving
an ambiguous blank.

## Release identity

| Field | Value |
|---|---|
| Version / versionCode | |
| Tag | |
| Commit SHA | |
| Release APK file name | |
| Release APK SHA-256 | |
| Signer certificate SHA-256 fingerprint | |
| Previous installed version / signer | |
| Owner sign-off (date) | |

## 1. Freeze and known defects

- [ ] Release commit is on `main`; no unreviewed changes are included.
- [ ] Open defects in `docs/quality/BUG_REGISTER.md` reviewed; anything
      affecting data safety, alarms, PIN/vault, or backup/restore is fixed or
      explicitly waived by the owner with a reason.
- [ ] Latest nightly API 34/35 result reviewed. Nightly failures are either
      fixed or explicitly waived; a waiver never converts them into passes.
- [ ] Issue #1 (CI infrastructure umbrella) reviewed and closed or annotated
      with the current evidence.

## 2. Version

- [ ] `versionCode` in `native/app/build.gradle.kts` is higher than every
      build ever installed on the owner's phone (prepared: 38 > 37).
- [ ] `versionName` bumped (prepared: 3.6.1) and tag will be exactly
      `v<versionName>`; the Native workflow fails closed on a tag/version
      mismatch.
- [ ] Version copies updated: `README.md`,
      `domain/QaExplorationInvariants.kt`, and any docs claiming a current
      version. `build.gradle.kts` remains canonical.

## 3. Signing key custody (owner only)

Never generate, commit, paste, or store the release private key in chat, the
repo, or an issue/PR. The owner creates it locally, for example:

```bash
keytool -genkeypair -v \
  -keystore cairn-release.keystore \
  -alias cairn_release \
  -keyalg RSA -keysize 4096 -validity 10000
```

- [ ] Keystore file backed up in at least two owner-controlled places
      (e.g. encrypted drive + offline copy). Losing it means future builds
      cannot upgrade the installed app; recovery would require uninstalling
      and losing local data not covered by a backup.
- [ ] Keystore password and key password stored in the owner's password
      manager (not in the repo).
- [ ] GitHub repository secrets set by the owner:
      `RELEASE_KEYSTORE_BASE64` (base64 of the keystore file),
      `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` (e.g. `cairn_release`),
      `RELEASE_KEY_PASSWORD`.
- [ ] Signer certificate fingerprint recorded in the release notes from the
      workflow summary / `apksigner verify --print-certs`.

## 4. CI evidence on the release commit

- [ ] Repository Checks green.
- [ ] Native Android APK green, including unit tests, lint, instrumentation
      test compilation, and signed release APK verification (package, version,
      zipalign, non-debug signer, not debuggable).
- [ ] Cairn Visual QA Lab & Emulator CI green: JVM tests/lint, API 31 emulator
      instrumentation, Visual QA/chaos exploration, Bug Log `CLEAN`.
- [ ] Tests passed / failed / not executed / skipped recorded separately in
      the release notes. Green CI is evidence, not proof of correctness.

## 5. Device evidence

- [ ] [Device testing checklist](DEVICE_TESTING_CHECKLIST.md) §A (emulator)
      completed with run links.
- [ ] §B (physical device) completed on the owner's phone, or each untested
      item explicitly waived with the risk understood.
- [ ] §C (install/upgrade/rollback) completed, including a backup taken
      before upgrade and a restore rehearsal.

## 6. Publish

- [ ] Release notes filled from
      [RELEASE_NOTES_TEMPLATE.md](RELEASE_NOTES_TEMPLATE.md) and committed
      under `docs/release/notes/`.
- [ ] Tag `v<versionName>` pushed only after owner approval. Tagged builds
      fail closed if signing secrets are missing or incomplete; a manual
      `publish_release` dispatch likewise requires a signed release APK.
- [ ] GitHub Release assets verified after publishing: release APK,
      `.sha256`, checksums match, signer fingerprint matches §3.
- [ ] APK downloaded back from the GitHub Release (not from a local build
      directory) and smoke-installed.

## 7. Rollback readiness

- [ ] Previous signed APK + its `.sha256` retained.
- [ ] Pre-upgrade backup exported and stored outside the app.
- [ ] Owner knows Android blocks in-place downgrade: rollback means export
      backup → uninstall → install previous APK → restore → re-set PIN,
      biometrics, alarm and battery permissions. See
      [INSTALL_UPGRADE_ROLLBACK.md](INSTALL_UPGRADE_ROLLBACK.md).

## Optional before public distribution (not personal-use blockers)

- [ ] Licence chosen and committed.
- [ ] Branch protection / ruleset requiring PRs and status checks on `main`.
- [ ] Store listing, privacy policy, and public support channel.
