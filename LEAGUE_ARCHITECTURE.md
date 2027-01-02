# Kadan League v1

Migration 202701010094 adds a closed pilot to existing Supabase. Keep rules.enabled false until acceptance. Expiring pilot records require trusted SQL and verified account UUIDs. Inspect pilot expiry before QA. Web needs LEAGUE_ENABLED=true on a verified build. Never enable from client configuration alone.

Android and Web request the same kadan_league_v1 JSON contract. Supply version 1, account UUID matching auth.uid(), action, and optionally period and offset. Identity checks require a current server session. Joining is voluntary. Leaderboard visibility requires another action. Leaving hides scores and preserves lifetime records. Local tools stay usable signed out.

Synced task transitions run inside the cloud transaction. Only opaque IDs and reward metadata enter the ledger. Focus uses begin, finish and cancel with a single session ticket. Android stores pending receipts separately from local productivity data. Retry on League refresh. A receipt lost before storage or after sign-out may not reconcile. The server remains authoritative after reinstall.

Rollback by closing access, expiring pilots and disabling clients. If the trigger affects sync, disable league_task_v1 on kadan_cloud.entities under an approved maintenance window. Preserve the ledger. No table deletion is needed.
