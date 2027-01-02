# Period ranking

Each credit updates weekly and monthly aggregates. Monday 00:00 UTC and the first of each month start new periods. Only active listed users with a score appear. Sort by descending period XP then immutable UUID ascending. Clients receive username, avatar, tier, period XP and a self marker. Position is calculated independently of the current 20-row page. Offset is bounded at 10000. The materialized totals are live. Pages may move during concurrent scoring. No season standings exist.
