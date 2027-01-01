# Opt-in synchronization

Connect a device and review the local record count and cloud revision. Consent triggers a recovery point and an initial pull. The revision is a sequence position, not an item count. Login alone does not sync. Local edits remain in Room until the next comparison. Sync computes canonical hashes, persists the outbound batch and acknowledges receipts with the new cursor in a Room transaction. The exchange uses at most 32 client mutations and 12 returned records per page. Network transfer is incremental. Local comparison still scans all supported rows. No Realtime channel or background polling loop.

Tasks include recurrence and completion. Knote includes formatting, tags and attachment metadata. Category creation, earned streak days and explicit theme are included. A durable projection reapplies earned days by union and a theme by compare-and-set after Room commits. Grants, channels, widget instances, overlay settings and freeze inventory stay local. A different owner cannot silently take over a bound dataset.

Periodic work uses JobScheduler with network and battery constraints and exponential backoff. A foreground exchange stops after 32 rounds. Retry pending work manually after failure. Pending uploads still need the local source image. Large datasets, mixed-account local edits and exhausted retry budgets need further acceptance before rollout.
