-- Run only as a trusted SQL test transaction. No Auth requests, mailbox or permanent users.
begin;
set local search_path=kadan_identity,pg_catalog;
do $$
declare a uuid:=gen_random_uuid(); b uuid:=gen_random_uuid(); sa uuid:=gen_random_uuid(); sb uuid:=gen_random_uuid();
 f jsonb:=jsonb_build_object('username','@CaseCheck','display_name','Test','avatar','mascot.expression.calm');
 r jsonb; bad text; proof text:=gen_random_uuid()::text; bucket text:=repeat('a',64);
begin
 insert into auth.users(id,email,email_confirmed_at,created_at) values(a,a||'@example.test',now(),now()),(b,b||'@example.test',now(),now());
 insert into auth.sessions(id,user_id,created_at) values(sa,a,now()),(sb,b,now());
 assert allowed_email('mail@custom.example') and not allowed_email('x@yopmail.com');
 update policy set gateway_hash=sha256(convert_to(proof,'UTF8'));
 assert public.kadan_limit_v1(proof,'send',bucket);
 assert not public.kadan_limit_v1(proof,'send',bucket);
 for i in 1..6 loop assert public.kadan_limit_v1(proof,'verify',bucket)=(i<=5); end loop;
 set local role anon;
 begin perform public.kadan_identity_v1('read');raise exception 'anon access';exception when insufficient_privilege then null; end;
 reset role;
 perform set_config('request.jwt.claims',jsonb_build_object('sub',a,'session_id',sa)::text,true);
 set local role authenticated;
 foreach bad in array array['Admin','@owner','kadan','official','moderator','support','system','a_dmin','x','a b'] loop
 begin perform public.kadan_identity_v1('save',f||jsonb_build_object('username',bad));raise exception 'reserved accepted';exception when others then if sqlerrm<>'invalid_username' then raise;end if;end;
 end loop;
 r:=public.kadan_identity_v1('save',f);
 assert r->>'username'='casecheck' and r->>'role'='member' and r->>'id'=a::text;
 assert public.kadan_identity_v1('save',f)=r;
 begin perform public.kadan_identity_v1('save',f||'{"role":"owner"}');raise exception 'escalation';exception when others then if sqlerrm<>'invalid_fields' then raise;end if;end;
 begin perform public.kadan_identity_v1('delete','{"confirm":"DELETE"}');raise exception 'deleted';exception when others then if sqlerrm<>'reauth_required' then raise;end if;end;
 reset role;
 insert into profile_badges values(a,'designer');
 update account_roles set role='moderator' where id=a;
 assert (select count(*) from audit where subject=a)=3;
 perform set_config('request.jwt.claims',jsonb_build_object('sub',b,'session_id',sb)::text,true);
 set local role authenticated;
 assert public.kadan_identity_v1('read')='{}'::jsonb;
 begin perform public.kadan_identity_v1('save',f||'{"username":"casecheck"}');raise exception 'duplicate';exception when others then if sqlerrm<>'username_taken' then raise;end if;end;
 begin update kadan_identity.profiles set username='stolen' where id=a;raise exception 'cross-account';exception when insufficient_privilege then null;end;
 begin insert into kadan_identity.profile_badges values(b,'developer');raise exception 'badge';exception when insufficient_privilege then null;end;
 begin update kadan_identity.account_roles set role='owner' where id=b;raise exception 'role';exception when insufficient_privilege then null;end;
 reset role;
 delete from auth.sessions where id=sb;
 set local role authenticated;
 begin perform public.kadan_identity_v1('read');raise exception 'revoked';exception when invalid_authorization_specification then null;end;
 reset role;
 assert (select bool_and(relrowsecurity) from pg_class where relnamespace='kadan_identity'::regnamespace and relkind='r');
end $$;
rollback;
