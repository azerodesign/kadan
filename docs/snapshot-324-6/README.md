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
