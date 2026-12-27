# Kadan 3.0.1 Ember Preview

- Package `com.azerostudio.kadan`, versionName `3.0.1`, versionCode `66`.
- The latest public production APK was v3.0.0, versionCode 64. The earlier signed 2.7.0 candidate used 65. This candidate keeps the production signing certificate and universal APK.
- Both v2.2.3 and v3.0.0 check GitHub's latest release. They compare the tag numerically and use the first APK asset. Publish v3.0.1 as latest, with the checked universal APK as its only APK.

## Device acceptance before publishing

1. On a test device running official Kadan, retain tasks, a repeating reminder, a Knote with an attachment, a custom category, and a non-default appearance setting. Keep a backup if using real data.
2. Install the signed candidate over the existing app without uninstalling or clearing storage. Confirm the fixtures remain and that an existing reminder can still fire.
3. Open **Buka Kadan Ember**. Check Home, Tasks, and Calendar in both themes, open the existing task editor, and return to Compose. Check Focus, notification or widget shortcuts, and Knote.
4. Record the Android version, device, prior Kadan version, candidate checksum, and results. Compare the workflow evidence for upgrades from v2.2.3 and v3.0.0.

The public release remains gated on critical upgrade and runtime checks. When publishing, attach the exact checked universal APK as the release's only APK and explicitly mark v3.0.1 as latest. Confirm the public updater endpoint reports the tag, APK name, and size and the existing v2.2.3 and v3.0.0 updaters offers it on-device.
