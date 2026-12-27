# Kadan migration roadmap

Status: the owner approved the bounded Android hosting spike. Subsequent implementation and framework migration require owner approval. The current assessment is source-based. Compatibility and performance gates below require evidence from a later spike. See [ARCHITECTURE.md](ARCHITECTURE.md) for ownership and native contracts and [DESIGN.md](DESIGN.md) for visual decisions.

## 0. Baseline and approve a spike

- Inventory user flows and Android entry points, including notification and widget actions, the weekday PR nudge, boot recovery, lock-screen alarms, Knote, Focus blocking, and the signed updater. Record known behavior and device limitations.
- Capture v2.2.3 release-equivalent baselines on Redmi/HyperOS and a reference Android device. Record device, OS, permissions, data size, build flags, and sample counts. Measure cold and warm launch, time to interactive, resident memory, scroll frame timing, installer size per ABI, and reminder timing under comparable conditions. Include a large existing task and Knote dataset. Agree on acceptable regressions and stop criteria before selecting the RN spike.
- Pick a candidate RN version and verify its official host requirements against the actual Gradle workflow and supported devices. Identify any toolchain and SDK changes separately. A minimum SDK increase or distribution change requires an explicit product decision.

**Exit gate:** Owner approves spike scope, dependency/toolchain changes, and acceptance budgets.

## 1. Prove release-host coexistence

- Host one opt-in RN route from the existing activity shell. Start with a read-only task list that can fall back to Compose. Keep native startup and feature entry points intact. Keep schema, application ID, signing, and installed data paths stable.
- Prove release bundle loading offline without Metro, R8 and codegen behavior, ABI packaging, native back, recreation after rotation and process death, and relaunch from cold/warm external intents. Check that a failed JS load returns to the native shell without affecting reminder delivery.
- Compare Compose-only baseline, hybrid with RN unused, first RN route load, and repeated navigation. Measure with release-equivalent builds and representative data. Investigate rendering, serialization, thread load, and repeated host creation before attempting broader rollout.

**Exit gate:** Signed in-place upgrade works, RN hosting fits agreed budgets, and reminders, Focus, and widgets still work with the RN surface unmounted. If the spike misses a gate, keep Compose as the default and resolve the specific blocker before expanding.

## 2. Establish native contracts and migration fixtures

- Add the smallest Kotlin facade needed for task reads, then unify audited write use cases before enabling RN mutations. Route Compose and each relevant native entry point through tested behavior as changes land. Test rollback on failed DB writes, observable partial scheduling failures, process interruption, repeated input, and concurrent completion from the app and a widget or notification.
- Capture representative historical Room fixtures for supported schema versions and test upgrade through v7 and from the signed v2.2.3 baseline. Verify task IDs, references, completion and recurring rows, reminder offsets, notes, attachments, and custom categories. Confirm Focus and settings persistence. Plan schema export and future migration fixtures as a separate approved change.
- Verify recovery with notification or exact-alarm permission denied/revoked, locked screen, reboot, offline use, background/process death, and stale or duplicate intents. Check Focus pause/resume/end, blocked app attempts, and DND restoration. Record OEM restrictions separately from regressions.

**Exit gate:** The new UI and native entry points agree on persisted state and side effects. Upgrades preserve data and repeat operations do not duplicate reminders or recurrence rows.

## 3. Migrate foreground routes in slices

| Order | Scope | Gate |
| --- | --- | --- |
| 1 | Read-only Tasks, then task details and Calendar | Matches filters, ordering, date semantics, and visible state across Compose and RN |
| 2 | Task capture, edit, completion, and Chat | Verified save outcomes, time and recurrence parity, and correct native schedule/cancel behavior |
| 3 | Home, onboarding and settings | Clear capabilities and permissions, external intent routes, launcher and restored state parity |
| 4 | Knote | Autosave, Markdown, links, notes search, images, archive/trash and reminder parity on realistic data |
| 5 | Focus foreground screen | Session controls, countdown and completion match Kotlin state through background and resume |

Use route-level opt-in and keep the Compose equivalent available through each slice's rollout. Favor schema-neutral changes during coexistence. A fallback route can change presentation immediately while the same installed build still owns the same data. For production rollback, plan a forward-signed recovery build with a higher version code. If schema changes become necessary, prove that recovery build reads the upgraded schema before rollout.

For each slice verify parity, platform back and gestures, keyboard/IME, TalkBack, text scaling, reduced motion, and both themes. Compare against DESIGN.md and repeat relevant performance measurements. Existing Robolectric and emulator screenshots are useful baseline evidence, with physical devices required for alarm and performance validation. Only retire replaced Compose surfaces after rollout confirms parity and signed recovery is ready. System-facing UI can remain native.

## 4. Extend the workspace and platform support

- Once Android hybrid builds and releases are reproducible, migrate repository paths separately and confirm GitHub Actions artifacts, release naming, updater behavior, and local build commands.
- Build iOS and desktop vertical slices against shared contracts. Validate Swift notification and entitlement feasibility and Tauri per-OS behavior before committing to feature parity. Derive semantic tokens from DESIGN.md and test platform-appropriate layouts and accessibility.
- Start cross-device sync only after offline local workflows are stable and the owner approves data and conflict policies. Exercise interrupted replay, concurrent edits, deletions, clock skew, and duplicate reminder prevention before enrollment.

**Next owner decision:** Review the [Android integration spike](docs/EMBER-SPIKE.md) against its acceptance evidence before approving any additional routes, write commands, or architectural migration. iOS, desktop, and sync remain separate milestones.
