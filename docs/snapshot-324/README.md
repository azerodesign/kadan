# Kadan 3.2.4 Snapshot 1 · Knote Sharing

The production-signed candidate is pinned to 5af697f5b76f30cc5f20adda0841f4b340220154. Version code 87 supersedes both unpublished stabilization builds. The later dialog test and publication workflow do not change application code.

- [Signed candidate and upgrade matrix](https://github.com/azerodesign/kadan/actions/runs/52722423998) passed 12 upgrades plus fresh onboarding skip and complete. The signed APK has 3,718,255 bytes and SHA-256 65fc9581617db570c82cb34fbbfac04fefe992d287a92af17b548d8b42d350fc.
- [Test harness](https://github.com/azerodesign/kadan/actions/runs/52722421367) passed 91 tests plus emulator launch. Local lint had 0 errors and 284 warnings. OSV returned no matches across 134 coordinates.
- The new 360dp Robolectric test checks the switch starts off. [Dialog screenshot](knote-sharing.png) shows synthetic data.
- The old Markdown body, attachment paths, preference keys and Room schema stay unchanged. Images are off by default. Sharing includes the whole set of at most four compressed previews if selected. A text-only update also removes prior public photos. Recipients can retain copies.
- No physical device testing has been recorded.

## Publication hold

The website requires a verified legacy data import, production database configuration and redirect-free sharing paths. Follow [the migration guide](https://github.com/azerodesign/kadan-web/blob/main/DEPLOYMENT.md). Confirm an authorized existing link renders, run the production create, update, owner, attachment, expiration and revoke test with node scripts/verify-knote.mjs in kadan-web, then use the publication-only workflow from main. Never dispatch while any production prerequisite is unresolved. After publication check the Snapshot channel with the installed Snapshot 10. Stable must remain v3.2.3.
