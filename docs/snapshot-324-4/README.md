# Kadan 3.2.4 Snapshot 4 · Visual Refinement & Asset Integration

Experimental channel only, code 90. [Implementation and limits](ARCHITECTURE.md) · [asset contact sheet](contact.webp) · [manifest](manifest.json) · [visual comparison](screens.csv).

## Artifact identity

- Source d201c72bf0cac0091cb83805ece8ead04dcf36b7 on main, following 3281bf3. Initial candidate stopped in Robolectric before signing. The follow-up fixes dialog constraints and checks that image bounds end above the size controls.
- [Signed build and emulator matrix](https://github.com/azerodesign/kadan/actions/runs/52904643828) · [Test Harness](https://github.com/azerodesign/kadan/actions/runs/52904641870) · [Debug](https://github.com/azerodesign/kadan/actions/runs/52904641835).
- Kadan-v3.2.4-snapshot.4.apk · 3,958,576 bytes vs 3,784,141 bytes in Snapshot 3 (+4.61%). Package com.azerostudio.kadan. No new editor SDK.
- SHA-256 `fe63fc424a5b3c3f558558162946d2e85ae25ad9e49ec4658813bde8c7aaa481`
- apksigner v2 verified. Signing certificate SHA-256 `13c191350bfaa8f3dda238a327952a2552ceeca2c175374a323218bee6184c20`.
- All 14 TTFs, five Lottie JSONs and 11 selected WebPs matched original bytes in the signed APK. Eight owner PNGs total 17,807,860 bytes. The 115 square masters total 23,284,830 bytes. Selected masters went from 2,199,795 bytes to 150,148 bytes as WebP. Two individual designs need revision. The labeled pose sheet was withheld and the clean alternatives extracted from stickers.
- CI and local unit/Robolectric tests each passed 114/114, no skips. Android lint reported 0 errors and 247 warnings vs 246 previously. Localization debt includes the timer label. [OSV Maven query](dependency-osv.json) found no matching advisory for 134 resolved coordinates. This cannot rule out unreported issues.
- 51 CI screenshots checked for nonblank output. Pixel differences are review aids, not assertions that every changed pixel is desirable. [Silver](home-silver.png) · [Ember](home-dark.png) · [Light](home-light.png) · [Editor](visual-note.png) · [Tables](table-editor.png) · [Photo](photo-controls.png) · [Companion](companion-cap.png) · [Widget](actions-MONOCHROME-glow.png) · [Sharing](knote-sharing.png).
- Production HTTPS checks on kadan.my.id exercised synthetic create/update, JPEG, Markdown text, legacy and new reader, denial of wrong-owner delete, expiry and revocation. Test shares revoked. No user notes transmitted. Android payload construction and reader HTTP checks were separate tests. No claim of pixel equivalence between clients.
- Local photo fixtures cover transparent portrait PNG, JPEG and lossless WebP landscapes up to 2200×1100, preservation of original bytes, downsampling, multi-image backup and payload. Larger camera files, rotated EXIF photos and low-memory keyboards still require hardware testing.

## Owner device checklist

Back up important notes before installing. Check Gboard selection, composing text, rapid format switches and recovery after switching apps. Compare camera attachments, captions and shared notes on the web. Try small display, large text, both navigation modes, widgets after reboot, TalkBack, reduced motion and the Island near a HyperOS cutout. Check reminder actions, interruption and app backgrounding. No physical-device results are claimed.

## Signed emulator evidence

Both fresh installation paths and all 15 signed upgrades passed. Snapshot 2 needed one retry using the same candidate. The first pass saw the Widget heading without recorded tutorial completion. Both Widget steps were captured on retry. This may be timing-sensitive. The upgrade fixture verifies seeded tasks, notes, custom categories and onboarding state, not every possible user database or attachment. [Snapshot 3 result](result.json) · [Keyboard](knote-editor-ime.png) · [Restored theme](silver-restart.png).

Paired force-stop launches on one emulator after one discarded warmup per version, three samples each. Median Android TotalTime was 1,375 ms on [89](benchmark-89.json) and 1,108 ms on [90](benchmark-90.json). Median PSS was 35,415 and 35,359 KiB respectively. The sample is small and variable.

[Dynamic Island](island-open.png) on software rendering still showed [15/16 janky frames](island-measurement.txt) at p50 129 ms vs 10/11 at 150 ms in the previous run. [Process CPU](island-usage.json) averaged 15.28% of one core over 3.08 seconds and post-interaction PSS was 52,259 KiB. Different runner conditions and few frames limit comparisons. This is an open performance issue.

## Public verification

[Publication](https://github.com/azerodesign/kadan/actions/runs/52978559378) reused the signed candidate. The [public pre-release](https://github.com/azerodesign/kadan/releases/tag/v3.2.4-snapshot.4) points to d201c72. A fresh public download matched the signed artifact byte for byte. Latest remained v3.2.3. The Snapshot 3 selector offered 90 only to Snapshot users.

[Updater acceptance](https://github.com/azerodesign/kadan/actions/runs/52978658396) passed from signed code 89 through [detection](snapshot-3-detected-4.png), download and [Android confirmation](android-confirmation.png). The assertion checked installed package code 90 via dumpsys. The [last screenshot](snapshot-3-installed-4.png) still shows the installer during its transition.
