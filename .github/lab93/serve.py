"""Run on the QA computer with Python 3. Only the fixed APK and feed are served over adb reverse."""
from hashlib import sha256
from http.server import HTTPServer, BaseHTTPRequestHandler
import json
from pathlib import Path
apk = Path(__file__).with_name('Kadan-v3.2.4-snapshot.7.apk').read_bytes()
digest = sha256(apk).hexdigest()
print('Serving Snapshot 7',len(apk),digest,flush=True)
feed = json.dumps([dict(tag_name='v3.2.4-snapshot.7',draft=False,prerelease=True,
    body='Candidate QA • HyperOS\ncode=93\nsha256='+digest,
    assets=[dict(name='Kadan-v3.2.4-snapshot.7.apk',size=len(apk),digest='sha256:'+digest,
                 browser_download_url='http://127.0.0.1:19392/candidate.apk')])]).encode()
class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path not in ('/feed','/candidate.apk'):
            self.send_error(404)
            return
        binary=self.path=='/candidate.apk'
        data=apk if binary else feed
        self.send_response(200)
        self.send_header('Content-Type','application/vnd.android.package-archive' if binary else 'application/json')
        self.send_header('Content-Length',str(len(data)))
        self.end_headers()
        self.wfile.write(data)
if __name__=='__main__':
    HTTPServer(('127.0.0.1',19392),Handler).serve_forever()
