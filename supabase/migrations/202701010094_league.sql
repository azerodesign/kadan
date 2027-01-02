-- League v1. Deployment leaves participation closed until acceptance.
begin;
create schema if not exists kadan_league;
revoke all on schema kadan_league from public,anon,authenticated;
set local search_path=kadan_league,pg_catalog;
create table if not exists rules(
 version int primary key, enabled boolean not null default false,
 task_limit int not null default 6 check(task_limit between 1 and 10),
 focus_limit int not null default 4 check(focus_limit between 1 and 6)
);
insert into rules(version) values(1) on conflict do nothing;
create table if not exists tiers(
 tier int primary key, name text unique not null, need_xp int not null, need_days int not null
);
insert into tiers values (1,'Spark',0,0),(2,'Ember',400,5),(3,'Blaze',1600,15),
 (4,'Inferno',4500,40),(5,'Nova',10500,90),(6,'Eternal',24000,200) on conflict do nothing;
create table if not exists pilot(owner uuid primary key references kadan_identity.profiles on delete cascade, expires timestamptz not null);
create table if not exists members(
 owner uuid primary key references kadan_identity.profiles on delete cascade,
 active boolean not null default true, listed boolean not null default false,
 joined timestamptz not null default now(), xp bigint not null default 0 check(xp>=0),
 sparks bigint not null default 0 check(sparks>=0), days int not null default 0,
 tier int not null default 1 references tiers, last_day date,
 ticket uuid, ticket_session uuid, started timestamptz, starts int default 0, start_day date,
 minute timestamptz, hits int default 0
);
create table if not exists ledger(
 owner uuid references members on delete cascade, event text, kind text not null,
 xp int not null check(xp>0), sparks int not null check(sparks>=0),
 day date not null, recorded timestamptz not null default clock_timestamp(),
 version int not null references rules, level_after int not null, tier_after int not null,
 primary key(owner,event)
);
create index if not exists journal on ledger(owner,recorded desc);
create index if not exists daily on ledger(owner,day,kind);
create table if not exists promotions(
 owner uuid references members on delete cascade,tier int references tiers,
 earned timestamptz not null default now(),primary key(owner,tier)
);
create table if not exists starts(
 owner uuid references members on delete cascade, id uuid, since timestamptz not null default now(),
 primary key(owner,id)
);
create index if not exists start_cap on starts(owner,since);
create table if not exists scores(
 period text, first_day date, owner uuid references members on delete cascade,
 score int not null,primary key(period,first_day,owner)
);
create index if not exists podium on scores(period,first_day,score desc,owner);
do $$declare t text;begin
 foreach t in array array['pilot','rules','members','ledger','promotions','scores','starts','tiers'] loop
  execute format('alter table kadan_league.%I enable row level security',t);
 end loop;
end$$;
revoke all on all tables in schema kadan_league from public,anon,authenticated;

create or replace function level_of(x bigint) returns int language sql immutable
 as $$select (1+floor((sqrt(1+8*x/100.0)-1)/2))::int$$;

-- Only the two trusted internal paths below may call this function.
create or replace function credit(u uuid,k text,e text) returns void language plpgsql
set search_path=pg_catalog,kadan_league as $$
declare m members%rowtype; r rules%rowtype; d date:=(now() at time zone 'UTC')::date;
 q int; s int:=0; n int; oldtier int; newtier int; period_name text;
begin
 select * into r from rules where version=1 and (enabled or exists(select from pilot where owner=u and expires>now()));
 if not found then return;end if;
 select * into m from members where owner=u and active for update;
 if not found or exists(select from ledger where owner=u and event=e) then return;end if;
 select count(*) into n from ledger where owner=u and day=d and kind=k;
 case k
 when 'task' then if n>=r.task_limit then return;end if; q:=10;
 when 'focus' then if n>=r.focus_limit then return;end if; q:=25;
 when 'goal' then q:=50;s:=10;
 when 'day7' then q:=100;s:=50;
 when 'day30' then q:=500;s:=250;
 else raise exception 'invalid_kind';end case;
 oldtier:=m.tier;
 m.xp:=m.xp+q;
 if m.last_day is distinct from d then m.days:=m.days+1;end if;
 select max(tier) into newtier from tiers where need_xp<=m.xp and need_days<=m.days;
 newtier:=greatest(oldtier,newtier);
 update members set xp=m.xp,sparks=m.sparks+s,days=m.days,last_day=d,tier=newtier where owner=u;
 insert into ledger(owner,event,kind,xp,sparks,day,version,level_after,tier_after)
 values(u,e,k,q,s,d,1,level_of(m.xp),newtier);
 insert into promotions(owner,tier) select u,i from generate_series(oldtier+1,newtier) i on conflict do nothing;
 foreach period_name in array array['week','month'] loop
  insert into scores values(period_name,date_trunc(period_name,d::timestamp)::date,u,q)
  on conflict(period,first_day,owner) do update set score=scores.score+excluded.score;
 end loop;
 if k in ('task','focus') then
  if (select count(*) from ledger where owner=u and day=d and kind in ('task','focus'))>=3 then
   perform credit(u,'goal','goal:'||d::text);
  end if;
  if m.days=7 then perform credit(u,'day7','day7');end if;
  if m.days=30 then perform credit(u,'day30','day30');end if;
 end if;
end$$;

-- The sync row UUID is shared by every replica. Never copy any content into the ledger.
create or replace function task_changed() returns trigger language plpgsql security definer
set search_path=pg_catalog,kadan_league as $$
declare opened timestamptz;
begin
 if new.kind<>'task' or (not exists(select from rules where version=1 and enabled) and not exists(select from pilot where owner=new.owner and expires>now()))
 or not exists(select from members where owner=new.owner and active) then return new;end if;
 if tg_op='INSERT' then
  delete from starts where owner=new.owner and since<now()-interval '90 days';
  if new.body->'isDone'='false'::jsonb and (select count(*) from starts where owner=new.owner and since>now()-interval '1 day')<100 then
   insert into starts(owner,id) values(new.owner,new.id) on conflict do nothing;
  end if;
 elsif new.removed or (old.body->'isDone'='false'::jsonb and new.body->'isDone'='true'::jsonb) then
  delete from starts where owner=new.owner and id=new.id returning since into opened;
  if not new.removed and opened<=now()-interval '2 minutes' and exists(
     select from members where owner=new.owner and joined<=opened and active) then
   perform credit(new.owner,'task','task:'||new.id::text);
  end if;
 end if;
 return new;
end$$;
do $$begin
 if not exists(select from pg_trigger where tgrelid='kadan_cloud.entities'::regclass and tgname='league_task_v1') then
 create trigger league_task_v1 after insert or update on kadan_cloud.entities
 for each row when(new.kind='task') execute function kadan_league.task_changed();
 end if;
end$$;

create or replace function public.kadan_league_v1(req jsonb) returns jsonb
language plpgsql security definer set search_path=pg_catalog,kadan_league as $$
declare u uuid:=auth.uid(); sid uuid:=(auth.jwt()->>'session_id')::uuid;
 a text:=req->>'action'; m members%rowtype; d date:=(now() at time zone 'UTC')::date;
 p text:=coalesce(req->>'period','week'); firstdate date; offset_n int:=coalesce((req->>'offset')::int,0);
 lv int; mine bigint; board jsonb; events jsonb; ranks jsonb; last_score int;
begin
 if u is null or sid is null or (req->>'account')::uuid is distinct from u or octet_length(req::text)>1024
 or (req->>'version') is distinct from '1' or p not in ('week','month') or offset_n not between 0 and 10000
 or req - array['version','account','action','offset','period','ticket','listed'] <> '{}' then raise exception 'invalid';end if;
 perform public.kadan_identity_v1('read','{}');
 if not exists(select from rules where version=1 and enabled) and not exists(select from pilot where owner=u and expires>now()) then return '{"error":"unavailable"}';end if;
 if a='join' then
  insert into members(owner) values(u) on conflict(owner) do nothing;
  insert into promotions(owner,tier) values(u,1) on conflict do nothing;
 end if;
 update members set hits=case when minute>now()-interval '1 minute' then hits+1 else 1 end,
 minute=case when minute>now()-interval '1 minute' then minute else now() end
 where owner=u returning * into m;
 if not found then return '{"active":false}';end if;
 if m.hits>40 and a<>'leave' and not (a='visibility' and req->'listed'='false'::jsonb) then return '{"error":"limit"}';end if;
 if a='leave' then
  update members set active=false,listed=false,ticket=null where owner=u;
  return '{"active":false}';
 end if;
 if a='join' and not m.active then update members set active=true,joined=now() where owner=u returning * into m;end if;
 if not m.active then return '{"active":false}';end if;
 case a
 when 'visibility' then
  update members set listed=(req->'listed'='true'::jsonb) where owner=u returning * into m;
 when 'begin' then
  if m.start_day=d and m.starts>=12 then return '{"error":"limit"}';end if;
  if m.ticket is not null and m.started>now()-interval '3 hours' and m.ticket_session<>sid then return '{"error":"busy"}';end if;
  update members set ticket=gen_random_uuid(),ticket_session=sid,started=clock_timestamp(),
    starts=case when start_day=d then starts+1 else 1 end,start_day=d where owner=u returning * into m;
  return jsonb_build_object('ticket',m.ticket);
 when 'cancel','finish' then
  if m.ticket is null or m.ticket_session<>sid or m.ticket is distinct from (req->>'ticket')::uuid then return '{"error":"expired"}';end if;
  if a='finish' and m.started>clock_timestamp()-interval '25 minutes' then return '{"error":"pending"}';end if;
  if a='finish' and m.started>=now()-interval '3 hours' then perform credit(u,'focus','focus:'||m.ticket::text);end if;
  update members set ticket=null where owner=u returning * into m;
  return jsonb_build_object('xp',m.xp);
 when 'read','join' then null;
 else raise exception 'invalid';end case;
 firstdate:=date_trunc(p,d::timestamp)::date;
 select score into last_score from scores where period=p and first_day=firstdate and owner=u;
 if m.listed and last_score is not null then
  select count(*)+1 into mine from scores s join members x using(owner)
   where s.period=p and s.first_day=firstdate and x.active and x.listed
   and (s.score>last_score or (s.score=last_score and s.owner<u));
 end if;
 select coalesce(jsonb_agg(row_data order by pos),'[]') into board from (
  select offset_n+row_number() over(order by z.score desc,z.owner) pos,
    jsonb_build_object('username',z.username,'avatar',z.avatar,'tier',z.tier,'xp',z.score,'me',z.owner=u) row_data
  from (select s.score,s.owner,x.tier,pr.username,pr.avatar from scores s join members x using(owner)
   join kadan_identity.profiles pr on pr.id=x.owner
   where s.period=p and s.first_day=firstdate and x.active and x.listed
   order by s.score desc,s.owner limit 20 offset offset_n) z
 ) v;
 select coalesce(jsonb_agg(to_jsonb(l) order by recorded desc),'[]') into events from
 (select kind,xp,sparks,recorded,level_after,tier_after from ledger where owner=u order by recorded desc limit 30) l;
 select jsonb_agg(to_jsonb(t) order by tier) into ranks from tiers t;
 lv:=level_of(m.xp);
 return jsonb_build_object('active',true,'listed',m.listed,'tier',m.tier,'days',m.days,'xp',m.xp,'sparks',m.sparks,
 'level',lv,'floor',50::bigint*lv*(lv-1),'next',50::bigint*lv*(lv+1),'tiers',ranks,'events',events,
 'period',p,'periodXP',coalesce(last_score,0),'position',mine,'board',board);
end$$;
revoke all on all functions in schema kadan_league from public,anon,authenticated;
revoke all on function public.kadan_league_v1(jsonb) from public,anon;
grant execute on function public.kadan_league_v1(jsonb) to authenticated;
commit;
