# Kadan Identity · 3.2.4-snapshot.5

Private, optional identity for Android and Web. All productivity features remain local. Guest access requires no account. No sync, public discovery, League, or device inventory is enabled.

## Published pre-release

[GitHub Release](https://github.com/azerodesign/kadan/releases/tag/v3.2.4-snapshot.5) · [APK](https://github.com/azerodesign/kadan/releases/download/v3.2.4-snapshot.5/Kadan-v3.2.4-snapshot.5.apk) · [Publication](https://github.com/azerodesign/kadan/actions/runs/53079943452) · [Release smoke](https://github.com/azerodesign/kadan/actions/runs/53080014001) · [Updater](https://github.com/azerodesign/kadan/actions/runs/53080041022)

The public APK matched the signed candidate byte for byte. Latest stayed v3.2.3. The live selector returned code 91 only for Snapshot. Snapshot 4 [detected the update](snapshot-4-detected-5.png), downloaded and verified it, requested [Android confirmation](android-confirmation.png) and [installed code 91](snapshot-4-installed-5.png) on the API 34 emulator. Physical acceptance is pending.

## Signed artifact

- Source [91dc859](https://github.com/azerodesign/kadan/commit/91dc8593fea52d63a7930497ff7d24f4534b2431) on main. The only change after live client verification was fixing a CI assumption about adjacent Gradle fields. The first run stopped before signing.
- [Tests and emulator](https://github.com/azerodesign/kadan/actions/runs/53078050331) passed, with 118 unit and Robolectric tests across 23 reports, zero failures, errors or skips. [Debug CI](https://github.com/azerodesign/kadan/actions/runs/53078050258) passed.
- [Signing and upgrade matrix](https://github.com/azerodesign/kadan/actions/runs/53078050796) produced artifact 18376937821. Package com.azerostudio.kadan, code 91, 3,974,960 bytes (+16,384 bytes over Snapshot 4).
- APK SHA-256 `e1a69973de21c8f024cdca84f5c9b4c8d9beaecff7886a8a60e7a6574bde8301`.
- Production signer SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`. Verified with apksigner. Checked ZIP integrity, package metadata, 14 fonts, five animation files, 115 registry IDs and 11 WebP resources. No matches in a pattern and known-secret scan of changed source and 535 signed package entries.

## Upgrade and performance

All 16 signed upgrades and both fresh installation paths passed. [Snapshot 4 fixture results](result.json) include tasks, notes, attachments, categories and onboarding. In the same emulator, after a discarded warmup and three measured launches per build, median TotalTime changed from [2,914 ms](benchmark-90.json) to [2,183 ms](benchmark-91.json). Median PSS changed from 34,145 to 35,467 KiB. The small sample does not establish a general performance change. The software-rendered [Island sample](island-frames.txt) had 19 of 21 janky frames. Check animation timing on hardware.

## Authentication acceptance

Two dedicated QA accounts exercised three Gmail aliases in one mailbox. Seven real messages arrived with SPF and DKIM passing. Tests covered browser registration, profile persistence, secure two-code address change, Android login at the changed address and profile refresh in Chromium. In reverse, Android registered a user and restored the session after process restart. Production Web logged in independently, read and edited that profile. Android saw the change. Web deletion with a fresh OTP left the Android session expired. Both test identities were removed. The final query found no matching accounts.

The Android integration harness ran the Android client and Keystore on an API 34 software emulator. A test-only activity and local trusted TLS bridge forwarded requests to production. No harness or test certificate is shipped. The first browser used local Next.js with live Auth, and the reverse flow used the deployed site. CI screenshots cover account entry. This does not establish physical-device behavior or independent deliverability at other email providers.

Owner checks include offline guest access, on-device OTP autofill and keyboard behavior, app restart, profile refresh, revocation across devices and preservation of local data. The project allows twelve emails per hour. Monitor capacity and delivery before wider deployment. No DNS changes were made.

## Production activation

[Web sign-in](production-signin.png) on both public hosts came from Vercel deployment dpl_3RnVmEVozZRskJKsfDgJ5ubhqa4z. The Git deployment could not associate the author. The authenticated deployment API built the tracked files of web main 7b06d05. Anonymous reads returned 200 and foreign origins 403 on both hosts with private, no-store. The production sharing probe passed and revoked its test note.

Resend SMTP delivered a sign-up code and two secure address change codes with SPF and DKIM passing. A mobile Chromium session against local Next.js and production Auth created a private profile, reloaded and changed the address using both challenges. The addresses are separate aliases at the same inbox. No credentials, addresses or OTPs are included in evidence. DMARC remains a recommended owner DNS follow-up.

## Pre-activation evidence (historical)

- Android 3c13e71 implemented the client and database migration. 44f85ea adds encrypted-jar expiry and emulator checks. [Test harness](https://github.com/azerodesign/kadan/actions/runs/53000240604) · [debug only](https://github.com/azerodesign/kadan/actions/runs/53000240534).
- [Architecture and migration](../../IDENTITY_ARCHITECTURE.md) · [activation and Resend](../../AUTHENTICATION.md) · [permissions](../../SECURITY.md) · [rollback test](../../supabase/tests/identity.sql).
- No Google, Facebook or phone login. No active cloud productivity, device inventory, economy, season, public profiles or league services.

## Measured evidence

The production Supabase project had zero Auth users before testing. No third-party email was sent. A rollback transaction checked two isolated identities, default membership, anonymous denial, cross-account access denial, attempted role and badge writes, disposable domain rejection, a custom domain, rate windows, duplicate handles, reserved variants, stale sessions and administrative audit triggers. All eight private tables have RLS. Table grants are denied to app roles. The exposed profile RPC selects the caller from the live Auth session.

Dedicated short-lived QA users then exercised the actual Auth and RPC endpoints. Admin-generated challenges bypass the delivery step only. The first verification succeeded and both replay attempts returned 403. Concurrent mixed-case reservations returned one success and one rejection. Refresh, global logout, access rejection after revocation, OTP-protected deletion and rejection after deletion passed. Local Next.js requests with Android-style headers and browser Origin saw the same saved profile, including an edit and a rejected post-logout read. Chromium verified a dedicated code, saved a private profile, restored it across reload and logged out. Only the pending cookie was initialized by the test harness. This does not verify device Keystore persistence, actual inbox delivery, email changes, or independent Android and browser login.

One development gateway sample from this environment took 2,312 ms to verify and fetch the profile, 735 and 731 ms to read, and 1,531 and 1,517 ms to save, including network overhead. A session read uses one gateway request and two upstream calls when valid. Guest Android clients with an empty vault skip the network. No comparable database-only latency, startup or PSS measurements are claimed.

Local Android passed 118 unit and Robolectric cases. The dependency scan queried 134 Maven coordinates with no OSV matches. Web passed TypeScript, ESLint, 7 unit cases, production build, 218 pages and 31 additional paths, four viewport checks at 320, 390, 768 and 1440 px, cross-origin rejection and no-store checks. npm production audit found no known vulnerabilities. The public community RPC and both website hosts returned 200. Knote Sharing production verification passed and the test note was revoked.

Published Kotlin selectors tested against staged code 91 offered the update only on the Snapshot channel. See final signed results above. The release workflow reserves production signing for the verified Identity candidate. Ordinary debug CI no longer loads the release key.

## Screenshots

- Android Robolectric [sign-up](identity-signup.png), [login](identity-signin.png), [empty OTP](identity-otp-empty.png), [profile form](identity-edit-empty.png).
- Local web [sign-up](signup-390.png), [Monochrome](signin-320.png), [desktop](signin-1440.png), [tablet](signup-768.png), [verification](verify.png), [editor](edit.png), [profile](profile.png), [email change form](change.png). The QA profile is a deleted test identity. Email is masked.

[Account entry](settings.png) · [Onboarding](welcome-6.png) · [initial screenshot differences](screens.csv). QA found insufficient contrast in the explanatory onboarding paragraph and corrected both the paragraph and the account panel's inherited foreground. The final local screenshot replaces that earlier render. The pre-contrast unsigned identity build was 3,963,020 bytes with package com.azerostudio.kadan, version code 91, 0 lint errors and 247 warnings. This is not the size of a signed release.

## Final automated pass

Android source 75edfcf5b8a9277d9ffc5749d9e6e377412d66ac passed [Test Harness](https://github.com/azerodesign/kadan/actions/runs/53001214541) and [debug build](https://github.com/azerodesign/kadan/actions/runs/53001214502). API 34 emulator evidence includes [login](identity-login.png) and [registration](identity-register.png) reached from Settings without submitting credentials. CI reports 118 passed, zero skipped and 55 screenshot renders. The final local identity-enabled unsigned build measured 3,963,328 bytes. Lint stayed at 0 errors and 247 warnings. Pattern and known-environment secret checks flagged no matches in changed source, 54 browser scripts or 535 APK entries.

A dedicated incorrect code and the original eight-digit code after 607 seconds were both rejected with HTTP 403. Test accounts, sessions and private profiles were checked at zero after removal. Seven expired counters were purged. Audit history remains without account references.
