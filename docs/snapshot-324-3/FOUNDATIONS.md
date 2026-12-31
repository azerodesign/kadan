# Core Evolution · review boundaries

## Account and device contract v1

Kadan still starts as a guest. Room is the local source of truth for tasks and Knote. No account provider, profile route, purchase, leaderboard, season, background sync, or economy endpoint is registered. Feature flags are compile-time false. There is no runtime override. See `ecosystem/Contracts.kt` and `ecosystem/League.kt` under the Android package. These are contracts for later integration. Nothing here provisions an account or deploys an API.

Android and Web adapters must use the same versioned envelope, with UUIDs as canonical strings, UTC instants in ISO 8601, integer revisions and opaque pagination cursors. Bind the account to the authenticated subject server-side. Generate an independent random device ID per registration. Never reuse telemetry identifiers, Knote link secrets or Android hardware identifiers. Reject unknown wire versions and expired sessions. A guest, signed-out session or refresh failure cannot sync. Session revocation must clear local credentials without erasing offline work.

For future opt-in sync, send an idempotency UUID and a batch of changes with id, base revision, tombstone flag and encrypted payload (base64 on JSON transports). Return accepted IDs, conflicting IDs, remote changes and the next cursor. Persist pending edits locally before transmission. Advance the cursor only after a local transaction. Never overwrite conflicting revisions. Keep both copies available for review. Establish key management and recovery before enabling sync.

Export must stream a portable archive including attachments and metadata. Require fresh authentication for server deletion. Bind deletion retries to a unique request ID, revoke sessions, stop synchronization, remove server objects and verify completion independently of local erase. A public share remains a separate explicit action. Sharing an individual note does not opt the user into sync.

No new cloud grants are necessary in this build. Before enablement, require row-level security on every private table, default deny for anonymous roles, subject-bound reads and writes, scoped storage policies and tests with two different accounts. Keep privileged writes in a restricted server role. No privileged credentials belong in Android or browser bundles.

## Economy simulation v1

Only a trusted service can supply the clock and verified activity. The pure Kotlin model accepts an event ID and resolves subject, source, UTC day, activity class and elapsed time. No private title, body or image enters the model. The test authority only supplies fixtures. An actual authority and transactional persistence are not deployed. Never accept amounts, contributor status, passes, balances or dates asserted by clients.

The production adapter must atomically lock a participant ledger, check membership and season version, reserve unique subject/event and subject/source pairs, check daily caps, apply checked integer additions and record the receipt. Commit claim and inventory together under a unique subject/season/reward constraint. Retain replay protection through season rollover. Only completed activity counts. A consistency award needs a recorded activity day. Rest days bridge gaps without inventing activity. A server must additionally detect fraudulent completion and validate participation before returning a leaderboard. Only approved aliases may appear and leaving must remove the public entry.

Lifetime XP determines level. Seasonal XP determines rank. Sparks remain a separate earned balance. No real-money top-up path exists. The season config supplies duration, theme, rank and level curves, per-activity limits and reward catalog. Thresholds and rates in tests are test inputs only. Future balancing must exercise low and high activity, rest days, minimum effort, daily caps, duplicate and concurrent requests, season boundaries and inventory conservation. Season rollover archives progress and retains ownership, achievements, cards, lifetime XP and Sparks. Elite eligibility resets. Contributor verification is a separate expiring authority assertion.

Ignition, Frost, Bloom and Eclipse are creative directions only. Nothing is scheduled. Reward rates, thresholds, eligibility decisions and production art still require review.

## Experience kit

Supply stable IDs, increasing asset versions, variants, compatible themes, attribution and redistribution terms, plus an optional fallback ID. Provide dimensions, density, anchor coordinates and stacking order for layered artwork. Prefer vector or lossless alpha WebP with a still frame for reduced motion. Deliver badges, mascots, accessories, seasonal costumes, cards, frames, reward and achievement icons, loading and launcher variants, and licensed sound packs. Include separate silver-safe variants and keep user images unchanged. The registry resolves compatible variants or stops on missing and cyclic references. Existing Lottie flames remain bundled. No new final artwork ships here.

## Privacy review

Telemetry stays off by default. No jurisdiction-specific basis for default enrollment was established. The private no-backup file holds consent and independent random installation and deletion identifiers. The client reserves a UTC date before network I/O. A timeout may undercount one day. A version change during the same UTC day can appear the following day. On deletion, recording is disabled first and a failed erase can be retried. App operation never waits on the service.

The checked-in community migration counts distinct opted-in installations over inclusive UTC windows of 1, 7 and 30 days. It retains 30 days of activity and 90 days of installations under the cleanup policy. Installation counts do not identify individuals. A reinstall can produce a new ID. The client sends version, derived channel and pseudonymous credentials only. No new telemetry writes or privileged database access are required for this release. The SQL audit does not establish that a scheduled job ran at a particular time.
