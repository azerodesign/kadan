-- Apply in a single transaction. Explicit activation requires a reviewed capacity budget.
begin;
create schema if not exists kadan_cloud;
revoke all on schema kadan_cloud from public,anon,authenticated;
set local search_path=kadan_cloud,pg_catalog;
create table if not exists limits(
 singleton boolean primary key default true check(singleton),
 enabled boolean not null default false,
 project_bytes bigint not null default 0 check(project_bytes>=0),
 account_bytes bigint not null default 0 check(account_bytes>=0),
 keep_points int not null default 3 check(keep_points between 1 and 10)
);
insert into limits default values on conflict do nothing;
create table if not exists rollout(
 owner uuid primary key references auth.users(id) on delete cascade,
 expires timestamptz not null
);
create table if not exists accounts(
 owner uuid primary key references auth.users on delete cascade,
 cursor bigint not null default 0,
 window_start timestamptz not null default now(), hits int not null default 0,
 used bigint not null default 0 check(used>=0)
);
create table if not exists devices(
 owner uuid references accounts on delete cascade,
 id uuid default gen_random_uuid(), installation uuid not null,
 sid uuid not null unique references auth.sessions(id) on delete cascade,
 platform text not null check(platform in ('android','web')),
 label text not null check(length(btrim(label)) between 1 and 48),
 build text not null check(length(build) between 1 and 50),
 seen timestamptz default now(), synced timestamptz,
 primary key(owner,id)
);
create table if not exists entities(
 owner uuid references accounts on delete cascade, id uuid,
 kind text not null check(kind in ('task','note','category','streak','preference')),
 rev bigint not null, body jsonb, removed boolean not null,
 bytes int not null check(bytes>=0),
 primary key(owner,id), unique(owner,rev),
 check((body is null and removed) or (body is not null and not removed and jsonb_typeof(body)='object'))
);
create table if not exists receipts(
 owner uuid references accounts on delete cascade, op uuid, digest bytea not null,
 rev bigint not null, created timestamptz not null default now(),primary key(owner,op)
);
create index if not exists receipt_age on receipts(owner,created);
-- Use the same transaction, RLS and FK cascade as the parent documents.
-- Parts are immutable and never addressable by digest alone.
create table if not exists media(
 owner uuid references accounts on delete cascade,
 hash text check(hash ~ '^[a-f0-9]{64}$'), part int check(part between 0 and 9),
 data bytea not null check(octet_length(data) between 1 and 524288),
 touched timestamptz not null default now(), primary key(owner,hash,part)
);
create index if not exists media_gc on media(owner,touched);
create table if not exists points(
 owner uuid references accounts on delete cascade, id uuid, created timestamptz not null default now(),
 version int not null check(version=1), payload text not null, hash text not null, bytes int not null,
 primary key(owner,id)
);
create index if not exists point_order on points(owner,created desc);
create table if not exists audit(
 owner uuid references accounts on delete cascade, event text not null, at timestamptz not null default now()
);
create index if not exists audit_age on audit(owner,at);
do $$
declare t text;
begin
 foreach t in array array['limits','rollout','accounts','devices','entities','receipts','media','points','audit'] loop
  execute format('alter table kadan_cloud.%I enable row level security',t);
 end loop;
end $$;
revoke all on all tables in schema kadan_cloud from public,anon,authenticated;
-- Reserved for future offload. Object access is denied until an independently validated storage worker is provisioned.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('kadan-private-v1','kadan-private-v1',false,5242880,array['image/png','image/jpeg','image/webp'])
on conflict(id) do nothing;
do $$ begin
 if exists(select from storage.buckets where id='kadan-private-v1' and public) then raise exception 'unsafe_bucket'; end if;
end $$;

create or replace function kadan_cloud.check_media(u uuid, doc jsonb) returns void
language plpgsql set search_path=pg_catalog,kadan_cloud as $$
declare photo jsonb; bytes int; h text;
begin
 if not (doc?'photos') then return;end if;
 if jsonb_typeof(doc->'photos')<>'array' or jsonb_array_length(doc->'photos')>20 then raise exception 'invalid_media';end if;
 for photo in select value from jsonb_array_elements(doc->'photos') loop
   h:=photo->>'hash';
   select sum(octet_length(data)) into bytes from media where owner=u and hash=h;
   if bytes is null or bytes is distinct from (photo->>'bytes')::int or
      (select encode(sha256(string_agg(data,''::bytea order by part)),'hex') from media where owner=u and hash=h)<>h
    then raise exception 'incomplete_media'; end if;
   update media set touched=now() where owner=u and hash=h;
 end loop;
end $$;
revoke all on function kadan_cloud.check_media(uuid,jsonb) from public,anon,authenticated;

create or replace function public.kadan_cloud_v1(req jsonb) returns jsonb
language plpgsql security definer set search_path=pg_catalog,kadan_cloud as $$
declare
 u uuid:=auth.uid(); session_key uuid:=(auth.jwt()->>'session_id')::uuid;
 action text:=req->>'action'; device devices%rowtype; cap limits%rowtype;
 cur bigint; delta bigint:=0; prior entities%rowtype; receipt receipts%rowtype;
 bin bytea; idx int; h text; ch jsonb; digest bytea; obj uuid; opid uuid; target uuid; sz int;
 results jsonb:='[]'; response jsonb:='{}'; payload text; saved points%rowtype;
begin
 if (req->>'schema') is distinct from '1' or (req->>'account')::uuid is distinct from u or u is null
    or octet_length(req::text)>1048576 then raise exception 'invalid_request'; end if;
 select * into strict cap from limits where singleton;
 if cap.enabled is not true and not exists(select from rollout where owner=u and expires>now()) then raise exception 'disabled'; end if;
 perform pg_advisory_xact_lock(hashtextextended(u::text,92));
 perform public.kadan_identity_v1('read','{}');
 insert into accounts(owner) values(u) on conflict do nothing;
 update accounts set hits=case when window_start<now()-interval '1 minute' then 1 else hits+1 end,
  window_start=case when window_start<now()-interval '1 minute' then now() else window_start end
  where owner=u returning cursor into cur;
 if (select hits from accounts where owner=u)>60 then return '{"error":"limit"}'; end if;
 delete from receipts where owner=u and created<now()-interval '30 days';
 delete from audit where owner=u and at<now()-interval '30 days';
 -- Bound retained metadata as well as payload bytes.
 if (select count(*) from receipts where owner=u)>10000 and action='exchange'
   and jsonb_array_length(req->'changes')>0 then return '{"error":"limit"}';end if;
 if action='connect' then
   if (select count(*) from devices where owner=u)>=12 and not exists(select from devices where sid=session_key)
    then raise exception 'device_limit'; end if;
   insert into devices(owner,installation,sid,platform,label,build)
    values(u,(req->>'installation')::uuid,session_key,req->>'platform',btrim(req->>'label'),req->>'build')
    on conflict(sid) do update set seen=now(),build=excluded.build;
 end if;
 update devices set seen=now() where owner=u and sid=session_key returning * into device;
 if not found then raise exception 'not_connected'; end if;
 if action='connect' then
   with expired as (
    delete from media m where m.owner=u and m.touched<now()-interval '24 hours'
      and not exists(select from entities e where e.owner=u and e.kind='note' and
       e.body->'photos' @> jsonb_build_array(jsonb_build_object('hash',m.hash)))
      and not exists(select from points p where p.owner=u and position(m.hash in p.payload)>0)
     returning octet_length(data)+256 as n)
    select -coalesce(sum(n),0) into delta from expired;
 end if;
 if action in ('upload','download','parts') then
   h:=req->>'hash';
   if h is null or h!~'^[a-f0-9]{64}$' then raise exception 'invalid_media';end if;
   idx:=(req->>'part')::int;
   if action='upload' then
      bin:=decode(req->>'data','base64');
      insert into media(owner,hash,part,data) values(u,h,idx,bin) on conflict do nothing;
      if found then delta:=octet_length(bin)+256;
      elsif not exists(select from media where owner=u and hash=h and part=idx and data=bin)
       then raise exception 'invalid_media';end if;
   elsif action='download' then
      select data into bin from media where owner=u and hash=h and part=idx;
    if not found then raise exception using errcode='PT404',message='not_found';end if;
      response:=jsonb_build_object('data',replace(encode(bin,'base64'),chr(10),''));
   else
      select jsonb_build_object('parts',coalesce(jsonb_agg(part order by part),'[]')) into response
       from media where owner=u and hash=h;
   end if;
 elsif action in ('connect','devices','rename','disconnect') then
   if action='rename' then
    update devices set label=btrim(req->>'label') where owner=u and id=(req->>'id')::uuid;
    if not found then raise exception 'unknown_device'; end if;
   elsif action='disconnect' then
    select sid into target from devices where owner=u and id=(req->>'id')::uuid and sid<>session_key;
    if not found then raise exception using errcode='PT404',message='not_found';end if;
    delete from auth.sessions where id=target and user_id=u;
    if not found then raise exception 'unknown_device'; end if;
   end if;
   select jsonb_build_object('devices',coalesce(jsonb_agg((to_jsonb(d)-'sid'-'owner'-'installation')||
       jsonb_build_object('current',sid=session_key) order by seen desc),'[]')) into response from devices d where owner=u;
 elsif action='exchange' then
   if jsonb_typeof(req->'changes') is distinct from 'array' or jsonb_array_length(req->'changes')>50 or
     (req->>'cursor') is null or (req->>'cursor')::bigint not between 0 and cur then raise exception 'invalid_batch'; end if;
   for ch in select value from jsonb_array_elements(req->'changes') loop
     obj:=(ch->>'id')::uuid;opid:=(ch->>'op')::uuid;
     digest:=sha256(convert_to(ch::text,'UTF8'));
     select * into receipt from receipts where owner=u and op=opid;
     if found then
       if digest<>receipt.digest then raise exception 'replay'; end if;
       results:=results||jsonb_build_object('op',opid,'rev',receipt.rev);
       continue;
     end if;
     select * into prior from entities where owner=u and id=obj;
     if coalesce(prior.rev,0) is distinct from (ch->>'base')::bigint or
        (prior.rev is not null and prior.kind is distinct from ch->>'kind') then
       results:=results||jsonb_build_object('op',opid,'conflict',true,'remote',to_jsonb(prior)-'owner'-'bytes');
       continue;
     end if;
     if octet_length(ch::text)>131072 or jsonb_typeof(ch->'removed') is distinct from 'boolean'
        or (ch->>'removed')::boolean and prior.rev is null then raise exception 'invalid_change'; end if;
     if ch->>'kind'='note' then perform check_media(u,ch->'body');end if;
     cur:=cur+1;
     sz:=256+coalesce(octet_length(nullif(ch->'body','null')::text),0);
     delta:=delta+sz-coalesce(prior.bytes,0);
     insert into entities values(u,obj,ch->>'kind',cur,nullif(ch->'body','null'),(ch->>'removed')::boolean,sz)
      on conflict(owner,id) do update set rev=excluded.rev,body=excluded.body,removed=excluded.removed,bytes=excluded.bytes;
     insert into receipts(owner,op,digest,rev) values(u,opid,digest,cur);
     results:=results||jsonb_build_object('op',opid,'rev',cur);
   end loop;
   update accounts set cursor=cur where owner=u;
   if jsonb_array_length(results)>0 and not exists(select from jsonb_array_elements(results) x where x?'conflict') then
     update devices set synced=now() where owner=u and sid=session_key;
   end if;
   select jsonb_build_object('results',results,'head',cur,'rows',coalesce(jsonb_agg(to_jsonb(e)-'owner'-'bytes' order by rev),'[]'))
     into response from (select * from entities where owner=u and rev>(req->>'cursor')::bigint order by rev limit 12) e;
 elsif action in ('backup','history','restore') then
   if action='backup' then
     payload:=req->>'payload';obj:=(req->>'id')::uuid;
     if (req->>'version') is distinct from '1' or jsonb_typeof(payload::jsonb) is distinct from 'array' or
       encode(sha256(convert_to(payload,'UTF8')),'hex') is distinct from req->>'hash' then raise exception 'invalid_backup'; end if;
     for ch in select value from jsonb_array_elements(payload::jsonb) loop
       if ch->>'kind'='note' then perform check_media(u,ch->'body');end if;
     end loop;
     insert into points(owner,id,version,payload,hash,bytes) values(u,obj,1,payload,req->>'hash',octet_length(payload))
      on conflict do nothing returning bytes into sz;
     if found then delta:=sz;
     elsif not exists(select from points where owner=u and id=obj and hash=req->>'hash') then raise exception 'replay';end if;
     for saved in select * from points where owner=u order by created desc,id desc offset cap.keep_points loop
       delete from points where owner=u and id=saved.id;
       delta:=delta-saved.bytes;
     end loop;
   elsif action='restore' then
     select * into saved from points where owner=u and id=(req->>'id')::uuid;
    if not found then raise exception using errcode='PT404',message='not_found';end if;
     if encode(sha256(convert_to(saved.payload,'UTF8')),'hex')<>saved.hash then raise exception 'integrity';end if;
     return to_jsonb(saved)-'owner';
   end if;
   select jsonb_build_object('history',coalesce(jsonb_agg(to_jsonb(p)-'payload'-'owner' order by created desc),'[]'))
     into response from points p where owner=u;
 else raise exception 'unknown_action';
 end if;
 if delta<>0 then
   perform pg_advisory_xact_lock(3240092);
   update accounts set used=used+delta where owner=u;
   if delta>0 and (pg_database_size(current_database())>104857600 or (select used from accounts where owner=u)>cap.account_bytes or
      (select sum(used) from accounts)>cap.project_bytes) then raise exception 'quota';end if;
 end if;
 if action in ('rename','disconnect','backup','connect') then insert into audit values(u,action,now());end if;
 return response||jsonb_build_object('used',(select used from accounts where owner=u),'quota',cap.account_bytes);
end $$;
revoke all on function public.kadan_cloud_v1(jsonb) from public,anon,authenticated;
grant execute on function public.kadan_cloud_v1(jsonb) to authenticated;
commit;
