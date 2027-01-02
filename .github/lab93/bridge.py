"""Generate an isolated, pinned QA maintenance build. Never packaged in the candidate."""
import os, hashlib
from pathlib import Path
assert os.environ['GITHUB_ACTIONS']=='true'
apk=Path('qa/Kadan-v3.2.4-snapshot.7.apk').read_bytes()
digest=hashlib.sha256(apk).hexdigest()
p=Path('app/build.gradle.kts')
s=p.read_text().replace('versionCode = 93','versionCode = 92').replace('3.2.4-snapshot.7','3.2.4-snapshot.6')
p.write_text(s)
d=Path('app/src/main')
p=d/'AndroidManifest.xml'
p.write_text(p.read_text().replace('<application','<application android:networkSecurityConfig="@xml/qa_loopback"',1))
(d/'res/xml/qa_loopback.xml').write_text('<network-security-config><base-config cleartextTrafficPermitted="false"/><domain-config cleartextTrafficPermitted="true"><domain includeSubdomains="false">127.0.0.1</domain></domain-config></network-security-config>')
p=d/'java/com/azerostudio/kadan/update/UpdateChecker.kt'
s=p.read_text().replace('URL(RELEASES)','URL(if(channel==ReleaseChannel.SNAPSHOT)"http://127.0.0.1:19392/feed" else RELEASES)')
s=s.replace('info.apkUrl.startsWith("https://github.com/azerodesign/kadan/releases/download/")',
 f'(info.apkUrl=="http://127.0.0.1:19392/candidate.apk" && info.sha256=="{digest}" && info.sizeBytes=={len(apk)}L && info.versionCode==93 && info.version=="3.2.4-snapshot.7")')
s=s.replace('instanceFollowRedirects = true','instanceFollowRedirects = false').replace('connectTimeout = 10_000','instanceFollowRedirects = false;connectTimeout = 10_000')
assert digest in s
p.write_text(s)
