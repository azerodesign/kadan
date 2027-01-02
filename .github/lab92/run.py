"""Two independent API 34 installations, real Room, networking, jobs and SQL. Identity is stubbed."""
import base64, glob, json, os, subprocess, threading, time
from http.server import BaseHTTPRequestHandler, HTTPServer

def sql(query):
    return subprocess.check_output(['sudo','-u','postgres','psql','-XqAt','-v','ON_ERROR_STOP=1','cloudqa'],input=query,text=True).strip()

sessions=sql('select id from auth.sessions order by id;').splitlines()
failed=threading.Event()
recovering=False
class Handler(BaseHTTPRequestHandler):
    def do_POST(self):
        body=json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        port=self.server.server_port
        if self.path=='/read':
            if recovering and port==9301 and not failed.is_set():
                failed.set()
                result='{"error":"offline"}'
            else:
                result='{"profile":{"id":"11111111-1111-4111-8111-111111111111"}}'
        else:
            data=base64.b64encode(json.dumps(body['request']).encode()).decode()
            sid=sessions[port-9301]
            rpc="kadan_league_v1" if self.path=="/league" else "kadan_cloud_v1"
            result=sql(f"set qa.sid='{sid}';set role authenticated;select public.{rpc}(convert_from(decode('{data}','base64'),'UTF8')::jsonb);")
        self.send_response(200)
        self.end_headers()
        self.wfile.write(result.encode())

a,b='emulator-5554','emulator-5556'
pkg='com.azerostudio.kadan'
def adb(d,*args):
    return subprocess.check_output(['adb','-s',d,*args],text=True,timeout=200).strip()

def run(d,op):
    adb(d,'shell','run-as',pkg,'rm','-f','files/result')
    adb(d,'shell','am','start','-n',pkg+'/.ecosystem.QaActivity','--es','op',op,'--es','port',str(ports[d]))
    for _ in range(90):
        time.sleep(1)
        out=adb(d,'shell',f'run-as {pkg} cat files/result 2>/dev/null || true')
        if out:
            print(d,op,out)
            assert out=='PASS '+op
            time.sleep(1)
            return
    raise TimeoutError(op)

ports={a:9301,b:9302}
sdk=os.environ['ANDROID_HOME']
name=adb(a,'emu','avd','name').splitlines()[0]
# Separate writable data overlays with independent installs and Keystores.
proc=subprocess.Popen([sdk+'/emulator/emulator','-avd',name,'-read-only','-port','5556','-no-window','-no-audio','-no-boot-anim','-no-snapshot','-gpu','lavapipe','-memory','2048','-cores','2'])
try:
    for d,p in ports.items():
        server=HTTPServer(('127.0.0.1',p),Handler)
        threading.Thread(target=server.serve_forever,daemon=True).start()
        adb(d,'wait-for-device')
        for _ in range(150):
            if adb(d,'shell','getprop','sys.boot_completed')=='1':break
            time.sleep(2)
        else:raise TimeoutError(d)
        assert 'Success' in adb(d,'install',glob.glob('app/build/outputs/apk/debug/*.apk')[0])
        adb(d,'reverse',f'tcp:{p}',f'tcp:{p}')
    run(a,'a')
    run(b,'b')
    run(a,'join')
    adb(b,'reverse','--remove','tcp:9302')
    run(b,'offline')
    adb(b,'shell','am','force-stop',pkg)
    run(a,'edit')
    adb(b,'reverse','tcp:9302','tcp:9302')
    run(b,'reconcile')
    recovering=True
    run(a,'schedule')
    adb(a,'shell','input','keyevent','HOME')
    assert failed.wait(200),'no automatic job attempt'
    print('Automatic JobScheduler attempt saw offline response')
    time.sleep(160)
    run(a,'verify')
    run(b,'complete')
    run(a,'receipt')
    run(b,'receipt')
    run(a,'history')
    adb(a,'shell','am','start','-n',pkg+'/.ecosystem.QaActivity','--es','op','screen')
    time.sleep(6)
    import re
    def screen():
        adb(a,'shell','uiautomator','dump','/sdcard/qa.xml')
        return adb(a,'shell','cat','/sdcard/qa.xml')
    match=re.search(r'text="Spark · Lv 1"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]',screen())
    assert match
    x,y,X,Y=map(int,match.groups())
    adb(a,'shell','input','tap',str((x+X)//2),str((y+Y)//2))
    time.sleep(4)
    for i in range(8):
        if '10 / 100 XP' in screen(): break
        time.sleep(2)
    else:
        print(re.findall('text="([^"]+)"',screen())[:18])
        raise AssertionError('Missing private XP receipt in League UI')
    with open('league-qa.png','wb') as out:
        subprocess.run(['adb','-s',a,'exec-out','screencap','-p'],stdout=out,check=True)
finally:
    proc.terminate()
