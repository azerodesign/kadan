"""Verify original masters and export small WebP runtime variants for both clients."""
import hashlib,json,subprocess,sys
from pathlib import Path
from shutil import copyfile
root=Path(__file__).resolve().parents[2]
masters=Path(sys.argv[1])
web=Path(sys.argv[2])/'public/identity/league'
web.mkdir(parents=True,exist_ok=True)
manifest=json.loads((root/'docs/snapshot-324-4/manifest.json').read_text())
out={'version':1,'source':manifest['source'],'license':manifest['license'],'assets':[]}
for name,source in zip(['spark','ember','blaze','inferno','nova','eternal'],['rank.badge.bronze','rank.badge.silver','rank.badge.gold','rank.badge.crown','rank.badge.amethyst','rank.badge.aurora'],strict=True):
    asset=next(x for x in manifest['assets'] if x['id']==source)
    original=masters/(source+'.png')
    assert asset['status']=='reviewed' and hashlib.sha256(original.read_bytes()).hexdigest()==asset['sha256']
    target=root/'app/src/main/res/drawable-nodpi'/('league_'+name+'.webp')
    subprocess.run(['convert',str(original),'-resize','256x256','-quality','90',str(target)],check=True)
    copyfile(target,web/(name+'.webp'))
    out['assets'].append(dict(id=name,master=source,status='fallback',sha256=hashlib.sha256(target.read_bytes()).hexdigest(),bytes=target.stat().st_size))
out['xp']='needs_revision: retain XP label pending review'
out['sparks']='needs_revision: use SP label until a crystal with the white K is approved'
(root/'docs/snapshot-324-7/manifest.json').write_text(json.dumps(out,indent=2)+'\n')
