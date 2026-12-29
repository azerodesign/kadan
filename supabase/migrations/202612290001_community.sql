-- Kadan community v1. Run once in the Supabase SQL Editor as project owner.
begin;
create schema kadan_private;
revoke all on schema kadan_private from public, anon, authenticated;
create table kadan_private.installs (
    id uuid primary key,
    verifier bytea not null,
    last_day date not null,
    version text not null,
    channel text not null check (channel in ('stable','rc','snapshot'))
);
create index on kadan_private.installs(last_day);
create table kadan_private.activity (
    day date not null,
    installation uuid references kadan_private.installs on delete cascade,
    primary key(day, installation)
);
create index on kadan_private.activity(installation);
create table kadan_private.limits (
    hour_start timestamptz primary key,
    accepted integer not null
);
alter table kadan_private.installs enable row level security;
alter table kadan_private.activity enable row level security;
alter table kadan_private.limits enable row level security;
revoke all on all tables in schema kadan_private from public, anon, authenticated;

create function kadan_private.prune() returns void language plpgsql
set search_path = '' as $$
declare today date := (now() at time zone 'UTC')::date;
begin
    delete from kadan_private.activity where day < today - 29;
    delete from kadan_private.installs where last_day < today - 89;
    delete from kadan_private.limits where hour_start < now() - interval '2 hours';
end $$;
revoke all on function kadan_private.prune() from public, anon, authenticated;

create function public.kadan_heartbeat(p_id uuid, p_secret uuid, p_version text, p_channel text)
returns boolean language plpgsql security definer set search_path = '' as $$
declare
    today date := (now() at time zone 'UTC')::date;
    proof bytea := sha256(uuid_send(p_secret));
    n int;
begin
    if p_id is null or p_secret is null or p_secret = p_id
       or p_id::text !~ '^.{14}4...-[89ab]' or p_secret::text !~ '^.{14}4...-[89ab]'
       or p_version is null or length(p_version)>48
       or p_version !~ '^[0-9]{1,5}\.[0-9]{1,5}\.[0-9]{1,5}(-(snapshot|rc)\.[0-9]{1,6})?$'
       or p_channel is distinct from coalesce(substring(p_version from '-(snapshot|rc)\.'),'stable')
    then raise exception 'Invalid heartbeat'; end if;
    perform pg_advisory_xact_lock(hashtextextended(p_id::text, 0));
    if exists (select from kadan_private.installs where id=p_id and (verifier<>proof or last_day>=today))
    then return false; end if;
    -- Bound anonymous writes. No addresses, client clocks or user identifiers.
    insert into kadan_private.limits as l values(date_trunc('hour',now(),'UTC'),1)
    on conflict(hour_start) do update set accepted=l.accepted+1 where l.accepted<5000
    returning accepted into n;
    if n is null then raise exception 'Hourly quota reached'; end if;
    if n=1 then perform kadan_private.prune(); end if;
    insert into kadan_private.installs values(p_id,proof,today,p_version,p_channel)
    on conflict(id) do update set last_day=today, version=p_version, channel=p_channel;
    insert into kadan_private.activity values(today,p_id);
    return true;
end $$;

create function public.kadan_erase(p_id uuid,p_secret uuid) returns boolean
language plpgsql security definer set search_path = '' as $$
begin
    perform pg_advisory_xact_lock(hashtextextended(p_id::text, 0));
    delete from kadan_private.installs where id=p_id and verifier=sha256(uuid_send(p_secret));
    return not exists(select from kadan_private.installs where id=p_id);
end $$;

create function public.kadan_stats() returns jsonb language sql stable security definer
set search_path = '' as $$
    with t as (select (now() at time zone 'UTC')::date as today),
    active as (select last_day, version, channel from kadan_private.installs,t where last_day>=today-89),
    daily as (select day,count(*) as n from kadan_private.activity,t
              where day between today-29 and today group by day)
    select jsonb_build_object(
        'as_of',now(), 'dau',count(*) filter(where last_day=today),
        'wau',count(*) filter(where last_day>=today-6),
        'mau',count(*) filter(where last_day>=today-29),
        'unique90',count(*),
        'days',(select jsonb_agg(coalesce(n,0) order by i)
                from generate_series(0,29) i cross join t left join daily on day=t.today-29+i),
        'distribution',coalesce((select jsonb_agg(to_jsonb(b) order by b.total desc) from
             (select version,channel,count(*) as total from active group by version,channel) b),'[]'::jsonb)
    ) from active cross join t
$$;
revoke all on function public.kadan_stats(), public.kadan_heartbeat(uuid,uuid,text,text),
    public.kadan_erase(uuid,uuid) from public, anon, authenticated;
grant execute on function public.kadan_stats(), public.kadan_heartbeat(uuid,uuid,text,text),
    public.kadan_erase(uuid,uuid) to anon;

-- Supabase Cron on Free. Hourly first-write pruning also covers resumed projects.
create extension if not exists pg_cron;
select cron.schedule('kadan-community-retention','17 2 * * *','select kadan_private.prune()');
notify pgrst,'reload schema';
commit;
select public.kadan_stats();
