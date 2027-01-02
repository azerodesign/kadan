set -eu
test "$GITHUB_ACTIONS" = true
sudo systemctl start postgresql
sudo -u postgres createdb cloudqa
{
cat <<'SQL'
create role anon;
create role authenticated;
create schema auth;
create schema storage;
create table storage.buckets(id text primary key,name text,public boolean,file_size_limit bigint,allowed_mime_types text[]);
create table auth.users(id uuid primary key);
create table auth.sessions(id uuid primary key,user_id uuid references auth.users);
create function auth.uid() returns uuid language sql as $$select '11111111-1111-4111-8111-111111111111'::uuid$$;
create function auth.jwt() returns jsonb language sql as $$select jsonb_build_object('session_id',current_setting('qa.sid'))$$;
create function public.kadan_identity_v1(text,jsonb) returns jsonb language sql as $$select '{}'::jsonb$$;
create schema kadan_identity;
create table kadan_identity.profiles(id uuid primary key, username text, avatar text);
insert into kadan_identity.profiles values(auth.uid(),'lab','mascot.expression.calm');
insert into auth.users values(auth.uid());
insert into auth.sessions select gen_random_uuid(),auth.uid() from generate_series(1,2);
SQL
cat supabase/migrations/*092_ecosystem.sql supabase/migrations/*093_bandwidth.sql supabase/migrations/*094_league.sql
echo 'update kadan_league.rules set enabled=true;'
echo 'update kadan_cloud.limits set enabled=true,project_bytes=16777216,account_bytes=8388608;'
} | sudo -u postgres psql -Xq -v ON_ERROR_STOP=1 cloudqa
# Disposable debug checkout only. No external identity or cloud requests.
d=app/src/main/java/com/azerostudio/kadan/ecosystem
cp .github/lab92/QaActivity.kt "$d/"
sed -i '/<application$/a\        android:usesCleartextTraffic="true"' app/src/main/AndroidManifest.xml
sed -i '/<\/application>/i\        <activity android:name=".ecosystem.QaActivity" android:exported="true"/>' app/src/main/AndroidManifest.xml
sed -i '/suspend fun request(op:String,body:JSONObject=/r .github/lab92/transport.txt' "$d/IdentityClient.kt"
# run-as must be available to read test results. Never change release settings.
sed -i '/^        debug {/,/^        }/ {s/isDebuggable = false/isDebuggable = true/;s/isMinifyEnabled = true/isMinifyEnabled = false/;s/isShrinkResources = true/isShrinkResources = false/;}' app/build.gradle.kts

sed -i '/suspend fun league(req:JSONObject)/a\        return@withContext request("league",JSONObject().put("request",req))' "$d/IdentityClient.kt"
