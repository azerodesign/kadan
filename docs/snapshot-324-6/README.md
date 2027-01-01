# 3.2.4-snapshot.6 · Ecosystem & Design Evolution

Code 92, production package com.azerostudio.kadan. Stable stays v3.2.3. The dated lab notes below document earlier failures and are superseded by these results.

- [Build source 09605bc](https://github.com/azerodesign/kadan/commit/09605bc) and [test harness](https://github.com/azerodesign/kadan/actions/runs/53183233563). The first candidate lost the old header logo under R8. The corrected candidate retained all 55 required resources.
- [Independent Android API 34 installations](https://github.com/azerodesign/kadan/actions/runs/53183234461) passed task, image, note, offline concurrent editing, recovery after process stop, merge and repeated restore. Android JobScheduler recovered after the first offline response without a forced job. Two separate AVD writable overlays used a debug-only transport with local PostgreSQL, migrations 092/093 and stub identities. Production auth and authorization are separate tests.
- [Signed matrix](https://github.com/azerodesign/kadan/actions/runs/53186016131) passed 17 in-place upgrades and two onboarding paths. Only the test driver changed in 842cffe to admit build 91, extend its preservation assertions and wait longer for UI. The APK from the first matrix run was reused. 4,026,900 bytes. SHA-256 57261d92d996394af8af28acd78e4e15ecf37c013d780cd524fcb1b367c3c2dd.
- Signed build 91 to 92 on one API 34 runner, median of three measured process cold starts after warmup, 1,865 to 3,020 ms. Median PSS 34,426 to 36,508 KiB. A separate build 90 upgrade measured 1,768 ms for 92. Retest the slower 91 upgrade on physical hardware. Do not substitute optimized debug results for these observations.
- HyperOS, long-running battery use and high-volume datasets remain unverified. Before testing, export a local backup. Verify the update with no uninstall, airplane mode edits on two devices, reconnect and keep both revisions, check photos and restore, revoke a device, and check widget refresh after reboot.

## Production verification

Web b305187 deployed directly to the existing Vercel project after Git author matching blocked automatic deployment. Both domains served the account, privacy and home pages. Live create, update, read and revoke passed for sharing. Production API tests with isolated Supabase accounts passed before and after enabling capped opt-in access without the allowlist. Native-format HTTP and browser-origin requests shared one note revision, rejected a conflicting write, deduplicated a replay and restored a backup. Foreign restore returned 404. Cleanup confirmed zero QA accounts, grants or media. These tests used admin-generated QA sessions, not new email delivery or a physical Android client.

## Published evidence

- [Pre-release](https://github.com/azerodesign/kadan/releases/tag/v3.2.4-snapshot.6), [publication](https://github.com/azerodesign/kadan/actions/runs/53188412867), [public APK smoke tests](https://github.com/azerodesign/kadan/actions/runs/53188455632) and [Snapshot 5 updater through Android installer](https://github.com/azerodesign/kadan/actions/runs/53188533380) passed. A separate download matched the tested SHA-256, APK signing certificate, package and build 92. The Experience Kit validator checked 115 IDs and 11 WebP files.
- [Production browser captures](production) show signup at 390 and 1440 px after theme persistence checks in Chromium. Both hostnames served the account, home and privacy routes. [Vercel](https://kadan-6bprm0hcd-azeros-projects-40802f60.vercel.app) runs Web commit b305187.
- Web now supports the optional cloud API. Snapshot 6 does not enable League. No physical-device testing is claimed.

## Earlier diagnostic checkpoints

## Evidence

- [Settings](settings.png), [Appearance](appearance-92.png), [Widget gallery](widgets-92.png), [profile component with an empty QA fixture](profile-92.png). Robolectric, not physical devices.
- [Editing a QA note](editor.png) and [devices and backup](cloud.png) are Chromium 390 px captures from the first local gateway build during live database testing. Later copy and layout changes are not represented.
- Two separate in-memory Room databases using the Android engine, a local Next production build and Supabase QA sessions exchanged a completed task and two notes, including one bundled image. The second database verified the photo bytes. Browser edits reached the second database. Both database instances shared an Android application sandbox. The transport used test cookies and loopback instead of the production Keystore client. This does not qualify as two-device acceptance.
- 13 Android-side RPC requests, 22,583 JSON bytes sent and 21,726 received, 21,673 ms summed waiting time including identity verification. One image upload took 2,503 ms and one fetch took 1,832 ms. Browser requests and HTTP overhead excluded. Sample is too small for an SLA.
- QA account switching was denied, foreign restore returned 404 after a fix and owner restore returned 200. Session revocation rejected stale access (403) and refresh (400), leaving the other session valid. QA accounts, grants and chunks returned to zero. Disposable test sessions were created administratively, without exercising SMTP.
- [OSV batch results](dependency-osv.json) cover 95 resolved release artifacts. No match at query time. No new editor or cloud SDK added.
- The previous updater used a fixed partial file under evictable cache and ignored directory creation failure. The precise cause on HyperOS was not observed. New downloads are serialized and staged under files/updates. Old clients may still need manual installation of the official APK over the existing app after publication. Never uninstall to fix an update.

## Release holds

Run independent-device conflict, fault, missing photo, account-switch, backup and interrupted restore tests. Validate cloud recovery, capacity, Web production, OTP, revocation and retention. Compare cold start, PSS, frame timing, battery and signed size against Snapshot 5 under the same conditions. Verify signing and signed upgrade on stable and Snapshot 5, then stage the exact candidate for prerelease. No public release or automated stable promotion is authorized while those checks remain open.

## Recovery and regression follow-up

The feature-enabled Android suite passed 129 tests locally with no errors, failures or skips. It includes stale restore confirmation rejection, missing originals, rollback of an invalid final row, theme projection replay, two-sided edits, delete versus edit, and channel filtering. The updater version test accepts code 92 from 91 for Snapshot only. This is not an installer run. CI for the earlier revision is recorded in [Test Harness](https://github.com/azerodesign/kadan/actions/runs/53111956181).

Web revision 89f2e75 is a local main checkpoint. TypeScript, lint and seven tests passed. Production npm audit returned zero advisories. The isolated sharing suite passed import, access control, expiry, revocation and responsive themes. On the existing production deployment, create and update worked across apex and www, both /s and /note rendered the changes with no-store and noindex, and both hosts returned 404 after revoke. This does not verify a new production deployment.

## Final local verification · ca908ea

[Android build](https://github.com/azerodesign/kadan/actions/runs/53112388562) and [Robolectric, screenshot and API 34 emulator harness](https://github.com/azerodesign/kadan/actions/runs/53112388597) succeeded. Local lint produced 0 errors and 251 warnings. The previous reference is 247 warnings, with different variant settings. No production signing or speed comparison was attempted.

A second QA run used a persistent Room database on side B. It verified close and reopen with a pending local edit, detection of the competing Web edit, explicit retention of both bodies, and propagation of a newly created browser task to side A. A separate empty database previewed and restored three original rows. Repeating restore added zero rows. The shell ran 20 engine requests with 24,488 bytes of JSON sent and 10,738 received, median 727 ms. This included cache hits in a shared test sandbox. The one live transport test used ephemeral credentials outside the repository and is separate from the 129 repeatable local tests. The two temporary Auth accounts were removed again. The rollout and media tables returned to zero entries.

[Web editor](editor2.png) and [device and backup list](cloud2.png) show the second run at 390 px. Web checks covered 1,320 layout combinations, 220 pages and 33 additional paths, reserved paths and interactive flows. These ran locally. The preview deployment uses no copied production secrets.

### Before widening access

- Continue monitoring the verified organization transfer and storage budgets. Disk utilization was readable but the organization entitlements request returned HTTP 403. Do not interpret QA caps as a budget for the public release.
- Exercise independent Android installations including background recovery, device switching, token expiry, deletion and attachment recovery under interruption. The browser currently leaves the final restore step to Android.
- Check cold launch, PSS, jank and battery against build 91. Verify the official certificate and in-place upgrade, including a full-cache scenario on HyperOS. The prior client can still fail before installation.

## Follow-up verification · Android 97358e9 and Web b305187

[Same-emulator comparison](https://github.com/azerodesign/kadan/actions/runs/53160015872) measured optimized debug builds on API 34. From Snapshot 5 to 6 the median of three cold starts after warmup changed from 1,844 to 1,326 ms. PSS changed from 28,024 to 28,315 KiB. APK size changed from 3,987,947 to 3,878,983 bytes. These are lab measurements. Production signing and upgrade remain separate gates.

The web directory holds local browser captures for Dark, Light and Monochrome at 390 and 1440 px. Each selection persisted after reload. [Protected preview](https://kadan-aydl5ue27-azeros-projects-40802f60.vercel.app) is isolated from production.

The owner supplied project usage for 22 December 2026 through 22 January 2027. The 12 MAU may include QA. The subsequent All projects dashboard check passed for this cycle (see BACKUP_RESTORE.md). The 32 UTC date response budget limits ecosystem RPC output only. It does not measure all billed traffic. Cloud remains restricted to QA.

### Independent-installation lab

Two distinct API 34 AVDs ran separate debug installs from ca908ea with a lab-only activity, QA session injection, and adb reverse to an isolated local Web build. Only the lab allowed HTTP loopback. The allowlisted accounts used the live restricted Supabase RPC. No production APK was used.

- A created a completed task, two notes and a WebP attachment, synchronized and created a backup. Chromium read the dataset, edited the diary and added a task. After forcing Android JobScheduler job 3249201, inspection of A's Room database found the exact edited body once and the new task once. This proves the forced path only. Background scheduling after interruption remains unverified.
- B registered independently but system_server restarted repeatedly under software emulation. With an extended diagnostic watchdog timeout, the QA activity still returned DeadSystemRuntimeException during AppWidgetManager refresh via KadanExtraWidgets.kt:60 and KadanWidgetProvider.kt:321. No pass for Android-to-Android transfer, offline conflict or attachment recovery on two installations. Retest with standard watchdog settings and hardware acceleration.
- A renamed and disconnected B. Its devices request then returned 403 and refresh returned 400. A retained access. A different account could not restore A's backup (404). No real customer data was used. Account captures show synthetic QA fixtures.

A's account-switch test rejected enabling the second account over the first account's dataset. Cleanup verified zero QA accounts, allowlist entries and media for the test subjects. Restoring the older backup on A after the Web edit exposed a title conflict that aborted the transaction. The new restore logic preserves both versions and needs a repeat on two healthy independent installations before release.
