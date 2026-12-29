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
- Implementation: read-only demo IDs for notifications/alarm; production AlarmActivity, NotificationHelper, DynamicIslandService, FocusSessions, Kadan Lottie, and real RemoteViews widget preview. All temporary state has stop/cleanup handling.
- Emulator smoke verifies Settings access and all ten demo sections. A v3.0.0 baseline initially exposed an onboarding-dependent test assumption; the smoke check was corrected to allow both valid legacy onboarding paths and compare stored preferences when present.
- Source commit: `25be74d7b7401ea32143110065e7d0f5c39042bb`.
- Debug/Test Harness: `52457407970` and `52457408014` succeeded. Signed run `52457427974`: unit regression, production certificate check, and all six in-place upgrade/data preservation emulator jobs passed.
- Pre-release: https://github.com/azerodesign/kadan/releases/tag/v3.2.3-snapshot.5
- Direct APK: https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.5/Kadan-v3.2.3-snapshot.5.apk (4,747,210 bytes).
- APK SHA-256: `af0c026c9f582c22d60b560f6c7d8664bff05cbd0e0b7b9d75c4bcd6bc413b10`; production signer: `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`.
- Stable remains `v3.2.2`; no physical-device test has been performed.

## Snapshot 6 — Release & Update System

- Implementation and publication complete on `main`. Target identity: `3.2.3-snapshot.6` / versionCode `78`.
- Current scope: explicit Stable/RC/Snapshot preferences (Stable default), semantic stage ordering, periodic network-constrained update job with dedupe, update notification/deep link and best-effort Dynamic Island, dedicated update page, and APK package/version/code/checksum/signer verification.
- Implementation commit: `674875197627937a3987897d58f88bf7fe98b1cc`; release tag target is `a215469a0f97981936cd854ab514f44432a34fd9` (subsequent commits only corrected smoke assertions and added signed-artifact reuse to the release workflow).
- Debug/Test Harness: `52466784187` / `52466784153` succeeded; emulator log confirmed the app remained foreground after the missing `ACCESS_NETWORK_STATE` permission was fixed.
- Signed run `52472132663` reused the already signed candidate from `52467833240` (no APK rebuild), revalidated its identity and production certificate, passed unit regression and all six upgrade/data-preservation emulator jobs, then published the pre-release.
- APK: 4,766,838 bytes, SHA-256 `11431cdd0af38005f443b51c3401b3caaff5c8a2d5d177f9d6e8cc82f0d5a245`; package `com.azerostudio.kadan`, versionCode `78`, signer `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`.
- Pre-release: https://github.com/azerodesign/kadan/releases/tag/v3.2.3-snapshot.6
- Direct APK: https://github.com/azerodesign/kadan/releases/download/v3.2.3-snapshot.6/Kadan-v3.2.3-snapshot.6.apk
- Release has 54 distinctly prefixed screenshots across the six baseline upgrade runs; latest Stable remains `v3.2.2`. No physical-device test has been performed.

## Release Candidate 1

- Stabilization and publication complete on `main`. Identity: `3.2.3-rc.1` / versionCode `79`.
- Source/tag target: `140e7451662b248d2e115a7088fab814ecf49142` / `v3.2.3-rc.1`.
- Added a user-controlled background update check (enabled by default); opting out prevents scheduled network checks. Manual checks remain available.
- CI run: https://github.com/azerodesign/kadan/actions/runs/52474691134 — candidate signing, all six upgrade/navigation/data-preservation emulator jobs, and publication passed.
- APK: 4,767,526 bytes, SHA-256 `c945c8202b51b48a32f7c67751addf93d29b621645a35788747b27c079219127`; package `com.azerostudio.kadan`, versionCode `79`, production certificate SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`.
- Pre-release: https://github.com/azerodesign/kadan/releases/tag/v3.2.3-rc.1
- Direct APK: https://github.com/azerodesign/kadan/releases/download/v3.2.3-rc.1/Kadan-v3.2.3-rc.1.apk
- Stable remains `v3.2.2`. Physical-device/HyperOS validation is still outstanding.
