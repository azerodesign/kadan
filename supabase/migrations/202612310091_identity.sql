-- Identity v1. No privileges or writes on telemetry, sharing or productivity data.
begin;
create schema if not exists kadan_identity;
revoke all on schema kadan_identity from public,anon,authenticated;
set local search_path=kadan_identity,pg_catalog;
create table if not exists policy(
 singleton boolean primary key default true check(singleton),
 min_length int not null default 3 check(min_length>=3),
 max_length int not null default 24 check(max_length between min_length and 40),
 gateway_hash bytea
);
insert into policy(singleton) values(true) on conflict do nothing;
create table if not exists disposable(domain text primary key);
insert into disposable values ('mailinator.com'),('yopmail.com'),('guerrillamail.com'),('10minutemail.com'),('tempmail.com') on conflict do nothing;
create table if not exists profiles(
 id uuid primary key references auth.users(id) on delete cascade,
 username text not null check(username=lower(username) and username ~ '^[a-z][a-z0-9_]{2,39}$'),
 display_name text not null check(length(display_name) between 1 and 50 and display_name !~ '[[:cntrl:]]'),
 bio text not null default '' check(length(bio)<=240),
 avatar text not null check(avatar in ('mascot.expression.calm','mascot.expression.happy','mascot.expression.excited','mascot.expression.sleepy')),
 show_badges boolean not null default true,
 renamed_at timestamptz, updated_at timestamptz not null default now()
);
create unique index if not exists identity_username on profiles(lower(username));
create table if not exists account_roles(
 id uuid primary key references profiles on delete cascade,
 role text not null default 'member' check(role in ('owner','admin','moderator','member'))
);
create table if not exists contributor_badges(code text primary key);
insert into contributor_badges values ('developer'),('designer'),('contributor'),('beta_tester') on conflict do nothing;
create table if not exists profile_badges(
 id uuid references profiles on delete cascade, badge text references contributor_badges,
 primary key(id,badge)
);
create table if not exists audit(
 seq bigint generated always as identity primary key, subject uuid references auth.users on delete set null,
 actor name not null, operation text not null, prior_value text, new_value text, occurred_at timestamptz not null default now()
);
create index if not exists audit_subject on audit(subject,occurred_at);
create table if not exists limits(
 bucket text primary key, attempts integer not null, until_at timestamptz not null
);
create index if not exists identity_limits_expiry on limits(until_at);
do $$ declare t text; begin
 foreach t in array array['profiles','account_roles','contributor_badges','profile_badges','policy','disposable','audit','limits'] loop
 execute format('alter table kadan_identity.%I enable row level security',t);
 end loop;
end $$;
revoke all on all tables in schema kadan_identity from public,anon,authenticated;
-- Private tables are deny-all. Clients receive only the calling user's RPC projection.
create or replace function log_assignment() returns trigger language plpgsql security definer set search_path='' as $$
begin
 insert into kadan_identity.audit(subject,actor,operation,prior_value,new_value)
 values((select id from auth.users where id=coalesce(new.id,old.id)),session_user,tg_table_name||'.'||tg_op,
 coalesce(to_jsonb(old)->>'role',to_jsonb(old)->>'badge'),coalesce(to_jsonb(new)->>'role',to_jsonb(new)->>'badge'));
 return null;
end $$;
create or replace trigger record_roles after insert or delete or update on account_roles for each row execute function log_assignment();
create or replace trigger record_badges after insert or delete or update on profile_badges for each row execute function log_assignment();
create or replace function allowed_email(email text) returns boolean language sql stable set search_path='' as $$
 select coalesce(length(email)<=254 and email ~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$'
 and not exists(select from kadan_identity.disposable where lower(split_part(email,'@',2))=domain
 or lower(split_part(email,'@',2)) like '%.'||domain),false)
$$;
create or replace function public.kadan_before_signup(event jsonb) returns jsonb
 language sql security definer set search_path='' as $$
 select case when kadan_identity.allowed_email(event->'user'->>'email') then '{}'::jsonb
 else '{"error":{"http_code":422,"message":"Email unavailable"}}'::jsonb end
$$;
revoke all on function public.kadan_before_signup(jsonb) from public,anon,authenticated;
grant execute on function public.kadan_before_signup(jsonb) to supabase_auth_admin;
create or replace function public.kadan_identity_v1(action text, fields jsonb default '{}') returns jsonb
language plpgsql security definer set search_path='' as $$
declare
 u uuid:=auth.uid(); sid uuid:=(auth.jwt()->>'session_id')::uuid;
 n text; created timestamptz; result jsonb;
begin
 if not exists(select from kadan_identity.policy where gateway_hash is not null) then raise exception 'identity_disabled'; end if;
 select a.created_at into created from auth.users a join auth.sessions s on a.id=s.user_id
 where a.id=u and s.id=sid and a.email_confirmed_at is not null and (s.not_after is null or s.not_after>now())
 and (a.banned_until is null or a.banned_until<=now()) and a.deleted_at is null;
 if not found then raise exception 'session_invalid' using errcode='28000'; end if;
 if action='delete' then
   if fields->>'confirm' is distinct from 'DELETE' or not exists(
      select from auth.mfa_amr_claims where session_id=sid and authentication_method='otp'
      and created_at>now()-interval '5 minutes') then raise exception 'reauth_required'; end if;
   delete from auth.users where id=u;
   return '{"deleted":true}'::jsonb;
 elsif action='save' then
   if not (select kadan_identity.allowed_email(email) from auth.users where id=u) then raise exception 'invalid_email'; end if;
   if jsonb_typeof(fields) is distinct from 'object' or fields-array['username','display_name','bio','avatar','show_badges'] <> '{}'::jsonb then raise exception 'invalid_fields'; end if;
   n:=lower(regexp_replace(trim(fields->>'username'),'^@',''));
   if n is null or n !~ '^[a-z][a-z0-9_]+$'
     or n ~ '(__|_$)' or not (select length(n) between min_length and max_length from kadan_identity.policy)
     or translate(replace(n,'_',''),'01345','oieas') ~ '^(admin|owner|moderator|support|kadan|official|system)([0-9]*|team|support|official|admin|owner|help|staff)$'
     or n ~ '^(admin|owner|moderator|support|kadan|official|system)(_|[0-9]|$)'
     then raise exception 'invalid_username'; end if;
   perform pg_advisory_xact_lock(hashtextextended(u::text,91));
   if exists(select from kadan_identity.profiles where id=u and username<>n and renamed_at>now()-interval '24 hours') then raise exception 'rename_limit'; end if;
   insert into kadan_identity.profiles as p(id,username,display_name,bio,avatar,show_badges)
   values(u,n,btrim(fields->>'display_name'),coalesce(fields->>'bio',''),fields->>'avatar',coalesce((fields->>'show_badges')::boolean,true))
   on conflict(id) do update set username=n,display_name=excluded.display_name,bio=excluded.bio,avatar=excluded.avatar,
     show_badges=excluded.show_badges,updated_at=now(),renamed_at=case when p.username<>n then now() else p.renamed_at end;
   insert into kadan_identity.account_roles(id) values(u) on conflict do nothing;
 elsif action is distinct from 'read' then raise exception 'invalid_action'; end if;
 select jsonb_build_object('id',p.id,'username',p.username,'display_name',p.display_name,'bio',p.bio,'avatar',p.avatar,
 'created',created,'role',r.role,'show_badges',p.show_badges,
 'badges',coalesce((select jsonb_agg(badge order by badge) from kadan_identity.profile_badges where id=u),'[]'::jsonb))
 into result from kadan_identity.profiles p join kadan_identity.account_roles r using(id) where p.id=u;
 return coalesce(result,'{}'::jsonb);
exception when unique_violation then raise exception 'username_taken';
end $$;
revoke all on function public.kadan_identity_v1(text,jsonb) from public,anon;
grant execute on function public.kadan_identity_v1(text,jsonb) to authenticated;
-- Shared fixed windows for the gateway, including nonexistent email addresses.
create or replace function public.kadan_limit_v1(proof text, kind text, subject text) returns boolean
language plpgsql security definer set search_path='' as $$
declare seconds int; maximum int; count_now int;
begin
 if not exists(select from kadan_identity.policy where gateway_hash=sha256(convert_to(proof,'UTF8'))) or subject is null or subject !~ '^[a-f0-9]{64}$' then return false; end if;
 select s,m into seconds,maximum from (values('send',60,1),('ip',600,20),('verify',600,5),('daily',86400,12)) as rules(k,s,m) where k=kind;
 if not found then return false;end if;
 delete from kadan_identity.limits where until_at<=now();
 insert into kadan_identity.limits as l values(kind||subject,1,now()+make_interval(secs=>seconds))
 on conflict(bucket) do update set attempts=l.attempts+1 returning attempts into count_now;
 return count_now<=maximum;
end $$;
revoke all on function public.kadan_limit_v1(text,text,text) from public;
grant execute on function public.kadan_limit_v1(text,text,text) to anon;
revoke all on all functions in schema kadan_identity from public,anon,authenticated;
commit;
