# Kadan Identity · Snapshot 5 verification

**Release held.** Version 3.2.4-snapshot.5, code 91 reserved in source. No public artifact, tag or channel change. Stable remains v3.2.3, latest published preview v3.2.4-snapshot.4. No physical tests. The Android account UI and web API default to disabled. Product data stays local and guest mode remains available.

## Revision and gates

- Android 3c13e71 implemented the client and database migration. 44f85ea adds encrypted-jar expiry and emulator checks. [Test harness](https://github.com/azerodesign/kadan/actions/runs/53000240604) · [debug only](https://github.com/azerodesign/kadan/actions/runs/53000240534).
- Web 7b06d05 on local main. Production still serves af0fdc9. No Git deployment of Identity before provider verification.
- [Architecture and migration](../../IDENTITY_ARCHITECTURE.md) · [activation and Resend](../../AUTHENTICATION.md) · [permissions](../../SECURITY.md) · [rollback test](../../supabase/tests/identity.sql).
- No Google, Facebook or phone login. No active cloud productivity, device inventory, economy, season, public profiles or league services.

## Measured evidence

The production Supabase project had zero Auth users before testing. No third-party email was sent. A rollback transaction checked two isolated identities, default membership, anonymous denial, cross-account access denial, attempted role and badge writes, disposable domain rejection, a custom domain, rate windows, duplicate handles, reserved variants, stale sessions and administrative audit triggers. All eight private tables have RLS. Table grants are denied to app roles. The exposed profile RPC selects the caller from the live Auth session.

Dedicated short-lived QA users then exercised the actual Auth and RPC endpoints. Admin-generated challenges bypass the delivery step only. The first verification succeeded and both replay attempts returned 403. Concurrent mixed-case reservations returned one success and one rejection. Refresh, global logout, access rejection after revocation, OTP-protected deletion and rejection after deletion passed. Local Next.js requests with Android-style headers and browser Origin saw the same saved profile, including an edit and a rejected post-logout read. Chromium verified a dedicated code, saved a private profile, restored it across reload and logged out. Only the pending cookie was initialized by the test harness. This does not verify device Keystore persistence, actual inbox delivery, email changes, or independent Android and browser login.

One development gateway sample from this environment took 2,312 ms to verify and fetch the profile, 735 and 731 ms to read, and 1,531 and 1,517 ms to save, including network overhead. A session read uses one gateway request and two upstream calls when valid. Guest Android clients with an empty vault skip the network. No comparable database-only latency, startup or PSS measurements are claimed.

Local Android passed 118 unit and Robolectric cases. The dependency scan queried 134 Maven coordinates with no OSV matches. Web passed TypeScript, ESLint, 7 unit cases, production build, 218 pages and 31 additional paths, four viewport checks at 320, 390, 768 and 1440 px, cross-origin rejection and no-store checks. npm production audit found no known vulnerabilities. The public community RPC and both website hosts returned 200. Knote Sharing production verification passed and the test note was revoked.

Published Kotlin selectors tested against staged code 91 offered the update only on the Snapshot channel. Signed in-place upgrades, release certificate and public updater installation are pending. The release workflow reserves production signing for the verified Identity candidate. Ordinary debug CI no longer loads the release key.

## Screenshots

- Android Robolectric [sign-up](identity-signup.png), [login](identity-signin.png), [empty OTP](identity-otp-empty.png), [profile form](identity-edit-empty.png).
- Local web [sign-up](signup-390.png), [Monochrome](signin-320.png), [desktop](signin-1440.png), [tablet](signup-768.png), [verification](verify.png), [editor](edit.png), [profile](profile.png), [email change form](change.png). The QA profile is a deleted test identity. Email is masked.
- The mail template cannot yet be customized under Supabase Free with default SMTP. Authorize Resend sender records manually and provide the restricted sending key via secure configuration. Recheck template rendering and actual delivery, confirmation on both mailboxes, enumeration behavior and forwarded IP limits before promoting any client.

[Account entry](settings.png) · [Onboarding](welcome-6.png) · [initial screenshot differences](screens.csv). QA found insufficient contrast in the explanatory onboarding paragraph and corrected both the paragraph and the account panel's inherited foreground. The final local screenshot replaces that earlier render. The pre-contrast unsigned identity build was 3,963,020 bytes with package com.azerostudio.kadan, version code 91, 0 lint errors and 247 warnings. This is not the size of a signed release. No release download is available.
