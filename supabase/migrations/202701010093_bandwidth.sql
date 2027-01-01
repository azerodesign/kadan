begin;
set local search_path=pg_catalog,kadan_cloud;
alter table kadan_cloud.limits add column if not exists rolling_bytes bigint not null default 67108864 check(rolling_bytes>=0);
create table if not exists kadan_cloud.traffic(
 day date primary key, bytes bigint not null check(bytes>=0)
);
alter table kadan_cloud.traffic enable row level security;
revoke all on kadan_cloud.traffic from public,anon,authenticated;
-- Keep the original transaction private. A refused reply must also roll back writes.
do $$
begin
 if to_regprocedure('kadan_cloud.exchange_core(jsonb)') is null then
  alter function public.kadan_cloud_v1(jsonb) set schema kadan_cloud;
  alter function kadan_cloud.kadan_cloud_v1(jsonb) rename to exchange_core;
 end if;
end $$;
revoke all on function kadan_cloud.exchange_core(jsonb) from public,anon,authenticated;
create or replace function public.kadan_cloud_v1(req jsonb) returns jsonb
language plpgsql security definer set search_path=pg_catalog,kadan_cloud as $$
declare
 reply jsonb; today date:=(now() at time zone 'UTC')::date;
 charge bigint; budget bigint;
begin
 reply:=kadan_cloud.exchange_core(req);
 charge:=octet_length(reply::text)+4096;
 perform pg_advisory_xact_lock(3240093);
 select rolling_bytes into strict budget from limits where singleton;
 delete from traffic where day < today-31;
 if (select coalesce(sum(bytes),0) from traffic)+charge>budget then
    raise exception 'quota';
 end if;
 insert into traffic values(today,charge) on conflict(day) do update set bytes=traffic.bytes+excluded.bytes;
 return reply;
end $$;
revoke all on function public.kadan_cloud_v1(jsonb) from public,anon,authenticated;
grant execute on function public.kadan_cloud_v1(jsonb) to authenticated;
commit;
