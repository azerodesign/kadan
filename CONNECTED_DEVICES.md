# Connected sessions

An installation UUID comes from no-backup local storage or browser localStorage. It is separate from telemetry. Each connected Auth session holds a device row, label, platform, build, last seen and sync timestamp. The timestamp currently represents a conflict-free write batch. A read-only pull may display no timestamp. Repeated sign-ins on one installation can create distinct sessions.

Rename and disconnect are scoped to auth.uid(). Disconnect removes another session through the privileged RPC and cascades its device row. The current session uses logout. Never substitute removing a tile for revocation. Offline local data remains on the remote device. Use sign-out everywhere for a lost device.
