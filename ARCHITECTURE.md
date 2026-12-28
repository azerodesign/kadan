# Kadan architecture proposal

Status: proposal, not current implementation. **As of v3.2.3-snapshot.3 the
React Native host was removed from the app** (`ember/`, `index.js`,
`package*.json`, and the RN Gradle plugin are gone). The shipped app is
100% Kotlin + Jetpack Compose; every table row below that names React
Native describes a proposed future architecture, not today's code.
Baseline: Android v2.2.3 at `5d0d8f2`. See [MIGRATION.md](MIGRATION.md) for sequencing and approval gates. [DESIGN.md](DESIGN.md) is the platform-independent authority for tokens, interaction, accessibility, and visual behavior.

See [Android integration spike](docs/EMBER-SPIKE.md) for the historical
spike record. That spike was built, verified on CI, then removed in
snapshot.3 because the Compose dashboard covered the same ground with a
smaller APK and no extra runtime at startup.

## Target and feasibility

| Platform | Foreground UI | Native responsibilities |
| --- | --- | --- |
| Android | React Native | Kotlin retains local persistence, reminder delivery, background execution, Focus enforcement, widgets, and system integrations |
| iOS | React Native | Swift owns persistence, notification scheduling, extensions, and supported Focus capabilities |
| Desktop | React in Tauri | Rust host owns local persistence and OS integration through scoped commands |
| Shared | TypeScript packages | Domain contracts and pure rules, semantic design tokens, and a synchronization engine with injected storage and transport |

Incremental Android integration is feasible in principle. The existing app can host an RN surface while Compose still owns other routes. React Native's [existing-app integration guide](https://reactnative.dev/docs/integration-with-existing-apps) describes the hosting pattern. Compatibility with this repository's toolchain, release signing, and target devices remains untested. Keeping platform work outside JS lets alarms, widgets, and blocking continue when the UI is absent or the RN runtime has failed.

## Android boundaries and reuse

| Existing code | Proposed boundary and work to validate |
| --- | --- |
| `KadanApplication`, `MainActivity` | Keep native startup, notification-channel creation, and PR nudge seeding. Add an RN host after approval. Native routing handles cold and warm notification/widget intents, queues delivery until the target surface is ready, deduplicates delivery, and retains Compose fallback. Preserve system back, process restoration, and activity result behavior. |
| `KadanDatabase`, `TaskRepository`, `NoteRepository`, custom categories | Keep the Room singleton and expose typed queries and commands through a Kotlin application facade. These repositories are useful building blocks but do not encapsulate all reminder side effects. |
| `KadanViewModel`, reminder actions, widget actions | Audit each mutation path. Move orchestration out of UI-scoped callbacks into native use cases where needed. Compose, RN, and applicable headless entry points should share behavior for completion, recurrence, schedule/cancel, widget refresh, and streak updates. Use desired-state commands such as completing a task, with idempotency for retried mutations. |
| `ReminderScheduler`, `BootReceiver`, notification receivers, `AlarmActivity`, reminder overlays | Keep AlarmManager, pending-intent identities, boot and permission recovery, exact/inexact fallback, and lock-screen flows native. Expose capability and effective schedule snapshots. Distinguish saved data, scheduled delivery, blocked notification display, and elapsed deadlines. Inspect scheduler results and permission state before reporting success. |
| `FocusSessions`, `FocusBlockService`, `FocusGuardService`, `FocusOverlay` | Kotlin owns session state, expiry, DND restoration, blocked-app enforcement, and overlay. Expose commands and session snapshots. JS renders a countdown from the native deadline and refreshes on resume. Completion is confirmed by the native core. |
| `widget/`, settings, sharing and `update/` | Keep AppWidget providers, settings persistence, file/URI grants, and signed APK updates native. Expose only app-level operations that migrated screens need. Preserve existing component names and intent contracts where installed widgets or pending intents rely on them. |

### Native module contract

Prefer versioned TypeScript specs with Codegen/TurboModules for the selected RN release. A Kotlin facade should be independently testable, with the RN module acting as its transport adapter. The iOS adapter can implement the same application contract where capabilities match, using the interop required by the chosen RN version.

- **Tasks and notes** return paged snapshots and accept typed commands for edits, completion, snooze, recurrence, and note or attachment operations as routes adopt them. Compose and background mutations must show up through scoped invalidation and a refreshed snapshot. Use opaque string IDs at the JS boundary to preserve Kotlin `Long` precision.
- **Reminders and Focus** expose explicit permission and availability states, structured scheduling outcomes, app-scoped settings actions, and native session commands. Events are coarse and disposable. Re-read state after resume or subscription gaps, and keep enforcement and timers independent of JS.
- **Platform shell** owns route handoffs, permissions, appearance/reduced motion, file picking and sharing, and any lifecycle actions needed by the active route. Bridge attachment references with controlled URI lifetimes. Keep raw paths, arbitrary SQL, and broad service controls outside the JS API.
- Define cancellation, failure codes, lifecycle teardown, event order, and retry semantics. Run disk and scheduler work off the UI thread. Serialize conflicting mutations and make DB-to-scheduler operations reconcilable since Room and AlarmManager cannot share a transaction.

## Data and synchronization

Room schema v7 uses `kadan.db` with tasks, notes, and custom categories. Registered migrations cover versions 1 through 7. Schema export is currently disabled. Preserve the application ID `com.azerostudio.kadan`, signing lineage, database filename, migrations, and internal storage locations so a signed in-place upgrade can reuse user data. Keep the initial RN slice schema-neutral with a single Room writer boundary. Android also stores theme and reduced motion in DataStore, Focus state in preferences, and Knote images under `filesDir/knote_images`. Audit other persisted settings, app-private files, and data referenced by system components during fixture preparation.

Preserve Indonesian parser behavior, Asia/Jakarta calendar semantics, epoch-day and minutes-of-day types, the implicit reminder time, offsets, and recurrence rules. Carry date-only values separately from absolute instants. Port pure rules to TypeScript with Kotlin parity fixtures before moving production ownership. Background behavior that must work without JS still needs an authoritative native execution path. Assign a single authority per rule and mutation path during transition.

Future iOS and desktop storage can use platform-specific schemas with the same domain contract. Sync is a separate product and migration milestone. Propose stable cross-device IDs separate from local Room keys, versioned payloads, tombstones, idempotent operations, conflict rules by entity, and a transactional outbox with cursor-based replay. Store platform credentials through OS-secured adapters. Resolve account, retention, opt-in, and reminder delivery policy before enabling sync. Platform permissions and active Focus sessions are device-local. When syncing a task, each device reconciles its own alarm under the chosen delivery policy. The existing `share-backend/` is a separate sharing service and needs its own scope review before any reuse for sync.

## Proposed monorepo

```text
/
  DESIGN.md
  ARCHITECTURE.md
  MIGRATION.md
  apps/
    mobile/                    React Native shell, routes, platform adapters
      android/                 Existing Gradle project moves here later
      ios/                     Xcode host and Swift core
    desktop/                   React shell and desktop routes
      src-tauri/               Rust host and scoped OS commands
  packages/
    contracts/                 DTOs, capability model, public ports
    domain/                    Pure rules and parity fixtures
    design-tokens/             Semantic tokens derived from DESIGN.md
    sync/                      Transport-independent replication logic
  share-backend/               Existing service, separate from sync
```

Keep the Android app at its existing root during the first RN slice. Move it only after Metro, autolinking, Gradle, CI, and release artifact paths are proven in a dedicated change. Shared packages should compile without React Native or browser APIs. Share tokens and mobile components where useful, with separate desktop navigation, keyboard interaction, and rendering. Select a pinned package manager, workspace layout, and CI tooling in the approved spike.

## Portability and performance risks

- Check the chosen RN release against Gradle, AGP, Kotlin/KSP, SDK/NDK, Java, Node, Hermes, codegen, R8, ABI packaging, and current publication requirements. Android currently uses AGP 8.5.2, Kotlin 2.0.21, Java 17, minSdk 26, compile/target SDK 34, and a CI build that uses a minified, non-debuggable debug variant. Separate iteration tooling from release-equivalent validation.
- A hybrid APK carries Compose plus RN/Hermes. Expect additional bundle and native-library size, potential startup and memory overhead, and additional work to maintain two navigation stacks. Bundle JS in release, defer RN initialization until a migrated route needs it, page data, batch mutations where appropriate, and avoid per-tick bridge events or full-list events on every update.
- Android permissions and distribution policy need validation for exact alarms, full-screen intents, accessibility, foreground services, overlays, and APK installation. On iOS, verify notification limits and timing, execution policy, and entitlement eligibility for Screen Time APIs before promising app blocking. Desktop notifications, launch-at-login, and background behavior vary by OS. Reflect differences via explicit capabilities and feature availability.
