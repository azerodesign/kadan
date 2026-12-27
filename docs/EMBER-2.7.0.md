# Kadan 2.7.0 Ember Preview

- Package `com.azerostudio.kadan`, versionName `2.7.0`, versionCode `65`.
- The latest production release at preparation was v3.0.0, versionCode 64, with the same certificate as v2.2.3, versionCode 63. The candidate workflow makes an installable universal APK and verifies the official signer before uploading an Actions artifact.
- Older Kadan updaters read GitHub's latest release and compare version names. A latest release tagged `v2.7.0` is discoverable from 2.x versions. Installations already on v3.0.0 need the verified same-signer APK installed over the existing app. Android uses versionCode for that upgrade. The v3.0.0 updater compares version names and will skip v2.7.0.

## Device acceptance before publishing

1. On a test device running official Kadan, retain tasks, a repeating reminder, a Knote with an attachment, a custom category, and a non-default appearance setting. Keep a backup if using real data.
2. Install the signed candidate over the existing app without uninstalling or clearing storage. Confirm the fixtures remain and that an existing reminder can still fire.
3. Open **Buka Kadan Ember**. Check Home, Tasks, and Calendar in both themes, open the existing task editor, and return to Compose. Check Focus, notification or widget shortcuts, and Knote.
4. Record the Android version, device, prior Kadan version, candidate checksum, and results. Compare the workflow evidence for upgrades from v2.2.3 and v3.0.0.

The public release remains gated on critical upgrade and runtime checks. When publishing, attach the exact checked universal APK as the release's only APK and explicitly mark v2.7.0 as latest. Confirm the public updater endpoint reports the tag, APK name, and size and the existing 2.x updater offers it on-device.
