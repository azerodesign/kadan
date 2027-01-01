# 3.2.4-snapshot.6 · restricted verification

Code 92. No public rollout, signed artifact or updater publication. Latest v3.2.3 stays unchanged. The Android test harness explicitly exercises both feature flags. Public access remains closed in Supabase.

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

- Confirm available organization transfer and storage budgets. Disk utilization was readable but the organization entitlements request returned HTTP 403. Do not interpret QA caps as a budget for the public release.
- Exercise independent Android installations including background recovery, device switching, token expiry, deletion and attachment recovery under interruption. The browser currently leaves the final restore step to Android.
- Check cold launch, PSS, jank and battery against build 91. Verify the official certificate and in-place upgrade, including a full-cache scenario on HyperOS. The prior client can still fail before installation.
