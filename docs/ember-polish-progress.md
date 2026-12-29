# Kadan v3.2.3 Ember Polish checkpoints

This file records durable phase checkpoints on `main`. A phase is complete only after its CI build, test, signing, upgrade and release checks are verified.

## Snapshot 4 — Widget Experience

- Target identity: `3.2.3-snapshot.4` / versionCode `76`.
- Implementation: Ember Glow and Ember Pixel settings for Android widgets; localized charcoal/orange RemoteViews backgrounds; dedicated Focus Timer from persisted FocusSessions state; 4×2 Daily Tasks, 4×2 Upcoming Reminder, 4×1 Knote and 4×4 Productivity Overview dimensions; overview uses real Room and streak data.
- Source commit/tag: `762f83ae1f651c3abbaaa9d37c7b6384360f7980` / `v3.2.3-snapshot.4`.
- Verification: Android build and Test Harness passed (`52450925233`, `52450925227`); signed candidate certificate and application identity passed; all six in-place upgrade/data preservation emulator jobs passed in `52451869525`.
- Signed APK: 4,726,853 bytes, SHA-256 `6bd26dc5aef5813cd4374b67539b615c96aa5ea61e2c3fc22ed8c8fb582945e4`; certificate SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`.
- Pre-release: https://github.com/azerodesign/kadan/releases/tag/v3.2.3-snapshot.4
- Direct APK: https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.4/Kadan-v3.2.3-snapshot.4.apk
- Stable remains `v3.2.2`; no physical-device test has been performed.

## Snapshot 5 — Feature Demo & Testing Center

- Target identity: `3.2.3-snapshot.5` / versionCode `77`.
- Implementation in progress: read-only demo IDs for notifications/alarm; production AlarmActivity, NotificationHelper, DynamicIslandService, FocusSessions, Kadan Lottie, and real RemoteViews widget preview. All temporary state has stop/cleanup handling.
- CI/build/runtime verification and signed publication are pending.

## Snapshot 6 — Release & Update System

- Not started. Target identity: `3.2.3-snapshot.6` / versionCode `78`.

## Release Candidate 1

- Not started. Target identity: `3.2.3-rc.1` / versionCode `79`.
