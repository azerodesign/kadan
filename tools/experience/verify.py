"""Verify shipped art and optionally verify masters and the signed APK."""
import argparse,hashlib,json,zipfile
from pathlib import Path
root=Path(__file__).resolve().parents[2]
p=argparse.ArgumentParser()
p.add_argument('--masters',type=Path)
p.add_argument('--apk',type=Path)
options=p.parse_args()
assets=json.loads((root/'docs/snapshot-324-4/manifest.json').read_text())['assets']
assert len(assets)==len(set(a['id'] for a in assets))==115
def digest(data):
    return hashlib.sha256(data).hexdigest()
if options.apk:
    with zipfile.ZipFile(options.apk) as apk:
        resources={digest(apk.read(f)) for f in apk.namelist() if f.startswith('res/')}
total=count=0
for item in assets:
    if options.masters:
        from PIL import Image
        master=options.masters/(item['id']+'.png')
        assert digest(master.read_bytes())==item['sha256']
        image=Image.open(master)
        assert image.size==(512,512) and image.mode=='RGBA'
        x,y,r,b=image.getchannel('A').getbbox()
        assert min(x,y,512-r,512-b)>8
        if 'portrait'in item:
            assert digest((options.masters/(item['id']+'.portrait.png')).read_bytes())==item['portrait']['sha256']
    if 'runtime' not in item:continue
    runtime=item['runtime']
    assert item['status']=='reviewed'
    data=(root/'app/src/main/res/drawable-nodpi'/runtime['name']).read_bytes()
    assert data[8:12]==b'WEBP' and digest(data)==runtime['sha256']
    if options.apk:assert runtime['sha256'] in resources
    count+=1
    total+=len(data)
assert count==11
print('Validated',len(assets),'IDs and',count,'WebP files,',total,'bytes')
