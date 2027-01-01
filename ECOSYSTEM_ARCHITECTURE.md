# Kadan Ecosystem · protocol 1

Room remains authoritative offline. Android CloudClient and Web Ecosystem send authenticated cloud operations to /api/identity, which checks the account against the current Supabase identity and forwards the user's bearer to public.kadan_cloud_v1. Revoked sessions cannot use that RPC. Do not put administrative credentials in clients. Private Knote Sharing and pseudonymous analytics remain separate.

## Activation and rollback

The Android build requires both identityEnabled and ecosystemEnabled. The Web gateway requires IDENTITY_ENABLED and ECOSYSTEM_ENABLED. The SQL rollout defaults closed with zero write budget. Apply supabase/migrations/202701010092_ecosystem.sql in a transaction, run supabase/tests/ecosystem.sql under rollback, validate the caller permissions and only grant time-limited QA access. Never turn on global access before capacity and recovery review. Disable grants through limits.enabled and rollout expiry, disable clients, and retain records and local checkpoints for recovery. Do not drop the schema or restore an older Room database over new work.

## Future contracts

League.kt contains dormant effort, season, curve, challenge, ledger, collectible, pass track and archive types. A sync delivery or revision is not proof of productivity. OccurrenceV1 requires a stable authoritative occurrence for each repeat and source. No rewards are minted. RankIdentity fixes Spark, Ember, Blaze, Inferno, Nova and Eternal. The Snapshot 4 badge artwork uses material names. None is approved for those six identities. Obtain a reviewed mapping or revised art before display. Ignition, Frost, Bloom and Eclipse remain directions only. No runtime access to Drive.
