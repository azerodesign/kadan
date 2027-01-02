# Trust boundaries

Server time governs eligibility. Task starts are limited to 100 per rolling day with stale cleanup on insert. A completion consumes the start even when too early. Offline tasks completed before first sync are ineligible. The reward key combines account, kind and cloud UUID. Reopening cannot recreate the start. Account row locking serializes allocation.

Focus requires a server ticket on the same session, a 25 minute minimum and three hour expiry. Twelve starts per UTC day. No retroactive focus rewards for fully offline starts. The server cannot determine intent, sustained attention, or whether distinct task IDs describe identical work. Rate limits and caps bound this risk. Never use these scores as evidence of work or attach monetary value.

Use supabase/tests/league.sql only in an isolated transaction with assertions enabled. Roll back all fixtures. No production leaderboard seeding.
