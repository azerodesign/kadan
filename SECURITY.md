# Identity security

| Principal | Private profile | Authorization | Contributor badges |
|---|---|---|---|
| Anonymous | None | None | None |
| Member | Read and edit own approved fields through RPC | None | Read own |
| Moderator, Admin, Owner | Same client rights as Member | No direct grants | Read own |
| Trusted database operator | Controlled maintenance | Verified UUID only | Verified contributions only |

Member is the default. Moderator, Admin and Owner are labels for future authorization checks, not privileged client sessions. Owner assignment requires explicit owner verification of an immutable account ID. No username grants a role. Developer, Designer, Contributor and Beta Tester can coexist. A trusted operator must validate evidence and record the change under an individually accountable database login. Triggers record database actor, old and new assignment, operation and time. They never record OTPs or session credentials. Audit rows retain history after account deletion with the subject removed. No role or badge affects the economy.

The gateway limits requests by pseudonymous source and address counters. It enforces one send per minute, 12 per day, five verification attempts per ten minutes and a shared 20-attempt IP window per ten minutes. Expired counters are purged on subsequent requests. Supabase also applies its own rate limits and one-time verification. Direct provider traffic is outside the gateway counters. Monitor that surface before rollout and verify forwarded address behavior on Vercel. Error messages must not distinguish unregistered email from registered email. Never log request bodies, cookies or raw authentication errors.

Account information is private and optional. No profile discovery, third-party login, or linkage to anonymous statistics. Signing out invalidates the Auth session, including the database check on previously issued JWTs. General JWT expiry still matters to unrelated services. Separate deletion controls govern public note links and opt-in installation activity. Report vulnerabilities privately without credentials or private user data.

## Snapshot 6 cloud controls

RLS and revoked grants deny raw cloud table access. Only authenticated callers may execute the versioned RPC. Ownership comes from Auth, and a live session, connected device and rollout gate are checked before data operations. Missing and foreign objects both return 404. Access is scoped per account, including image chunks. The gateway checks Origin or native client transport, bounds input and never needs a service key. This is not end-to-end encryption. Keep the rollout closed until usage limits and recovery tests pass. Failed transactions can roll back rate counters, so database counters alone cannot provide perimeter abuse protection.

## Snapshot 7

League uses an opt-in server ledger. See [trust boundaries](ANTI_FARMING.md) and [deployment controls](LEAGUE_ARCHITECTURE.md). The QA bridge accepts only its pinned package on device loopback. Never distribute it as a regular update.
