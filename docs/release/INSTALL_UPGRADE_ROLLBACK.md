# Install, upgrade, and rollback (personal use)

Cairn is sideloaded as a signed release APK. The debug APK is a test build
signed with a different key: Android will not install a release build over a
debug build (or the reverse). Switching signers requires uninstalling first,
which deletes local app data — always export a backup before switching.

## Before you start

1. Download the release APK and its `.sha256` file from the GitHub Release.
2. Verify the checksum, e.g. `sha256sum -c Cairn-vX.Y.Z-38-release.apk.sha256`
   (or compare the hash shown by your file manager / `certutil -hashfile`).
3. Confirm the signer fingerprint in the release notes matches the fingerprint
   recorded for the previous release. A changed signer means the build cannot
   upgrade your installed app and must not be installed over it.

## Fresh install

1. Allow "install unknown apps" for your browser/file manager when Android
   asks; you can revoke it afterwards.
2. Install the APK and open Cairn.
3. Complete first run, set a PIN if you use the vault lock, and grant only the
   permissions you intend to use (notifications, exact alarms).
4. Create one item in each of Today, Plan, Learn, Vault, and You, force-stop
   the app, reopen it, and confirm everything is still there.

## Upgrade in place (normal path)

1. In Cairn, export a backup and store it outside the app (e.g. Files/Drive).
   Note the currently installed version.
2. Download the new release APK + `.sha256`, verify the checksum and signer
   fingerprint as above. The new `versionCode` must be higher than the
   installed one.
3. Install over the existing app (do not uninstall). Android keeps app data
   when package, signer, and version ordering are correct.
4. Open Cairn and verify: data present, PIN/biometric unlock works, alarms
   still scheduled, extensions present, backup export still works.
5. Keep the previous APK, its checksum, and the pre-upgrade backup until the
   new version has survived a few normal days.

## Rollback

Android blocks installing an older `versionCode` over a newer one, so rollback
is a reinstall:

1. If Cairn still opens, export a fresh backup first.
2. Uninstall Cairn (this deletes local data, Keystore-bound material, OS
   permissions, and scheduled alarms).
3. Install the previous signed APK after verifying its checksum.
4. Restore the backup taken before the upgrade (or the freshest compatible
   one). Check what the restore summary says it brought back.
5. Re-set PIN/biometrics, re-grant notification/exact-alarm/battery
   permissions, and re-check alarm times.

Restore does not bring back Android Keystore keys, OS permissions, or system
alarm registrations; those must be recreated as above. If a backup was made by
a newer app version than the one you rolled back to, restore may be refused —
that is why the pre-upgrade backup matters.

## If install fails

- **"App not installed" / signature mismatch:** the APK signer differs from the
  installed app (usually debug vs release). Back up, uninstall, then install.
  Do not keep retrying different APKs over your only copy of the data.
- **Downgrade blocked:** you are installing an older `versionCode`; follow the
  rollback steps instead.
- **Checksum mismatch:** delete the download and fetch it again from the
  GitHub Release; never install an APK whose checksum does not match.
