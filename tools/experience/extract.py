"""Reproduce Kadan Kit v1. Requires OpenCV, NumPy, Pillow, and the reviewed sheets."""
from pathlib import Path
import argparse,hashlib,json
import numpy as np
import cv2
from PIL import Image, ImageDraw

parser=argparse.ArgumentParser()
parser.add_argument('sheets',type=Path)
parser.add_argument('output',type=Path)
parser.add_argument('--app',type=Path,help='Android drawable-nodpi directory')
args=parser.parse_args()
root=args.output
root.mkdir(exist_ok=True,parents=True)
if args.app:args.app.mkdir(exist_ok=True,parents=True)
digest=lambda path:hashlib.sha256(path.read_bytes()).hexdigest()
# Component center ordering for the inspected sheets. Counts are assertions, not cuts.
plans={
1:('mascot.expression',[5,5,6],'calm happy excited confident laugh love surprised crying sleepy curious determined annoyed nervous dizzy cool kiss'),
3:('mascot.pose',[4,4,4],'working studying focused planning drinking resting cheering running celebrating sitting thinking relaxing'),
4:('item',[6]*4,'currency.crystal currency.xp reward.prism reward.coin reward.gift reward.ticket productivity.calendar productivity.checklist productivity.books productivity.flame productivity.lightning productivity.target productivity.hourglass productivity.seedling productivity.dumbbell reward.trophy reward.shield reward.flag productivity.alarm productivity.bell productivity.backpack productivity.rocket productivity.memo productivity.idea'),
5:('mascot.accessory',[5,5,5,6],'headphones cap glasses goggles hood scarf hoodie crown wings cape backpack pouch visor halo ears spectacles bandage star paw bow tag'),
6:('rank.badge',[5,5],'graphite silver bronze gold crown emerald sapphire diamond amethyst aurora'),
7:('season',[6]*4,'snowflake blossom sunflower maple pearl moon snowman cherry umbrella pumpkin lantern globe cocoa ice dango melon scroll fan bell carp fireworks gift cone lanterns'),
8:('collection.card',[4,4],'001 002 003 004 005 006 007 008')}
sources=['expression','poses','mascot-stickers','item-icons','accessories','rank-badges','season-identity','collectible-cards']
runtime={'mascot.pose.'+s for s in ('working','studying','focused','celebrating','resting','sitting')}
runtime.update('mascot.expression.'+s for s in ('calm','happy','sleepy','excited'))
runtime.add('mascot.accessory.cap')
manifest=dict(version=1,source='https://drive.google.com/drive/folders/1WRaFpfVJ_QHn7F_GXQyAfKi_GI7KaaJQ',
              license='Owner-supplied Kadan artwork, Kadan use only',sheets=[],assets=[])
contact=Image.new('RGB',(960,15*140),'#303036')
pen=ImageDraw.Draw(contact)
for idx,label in enumerate(sources,1):
    path=args.sheets/f'{idx:02}-{label}.png'
    with Image.open(path) as check:
        assert check.format=='PNG' and check.mode=='RGBA'
        check.verify()
    im=np.array(Image.open(path))
    alpha=im[:,:,3]
    meta=dict(name=path.name,sha256=digest(path),bytes=path.stat().st_size,
              dimensions=list(im.shape[1::-1]),transparentPixels=int((alpha==0).sum()))
    manifest['sheets'].append(meta)
    if idx==2:
        assert alpha.min()>0
        meta.update(status='needs_revision',reason='12 labeled poses on merged backdrop. Use the clean sticker sheet instead.')
        continue
    prefix,counts,names=plans[idx]
    n,labels,stats,centers=cv2.connectedComponentsWithStats((alpha>130).astype('uint8'))
    # Track each disconnected symbol as a unit, including small sparks and speed lines.
    groups=[[k] for k in range(1,n) if stats[k,4]>3500]
    def at(x,y):
        return min(groups,key=lambda g:np.linalg.norm(centers[g[0]]-(x,y)))
    def join(a,b):
        one,two=at(*a),at(*b)
        assert one!=two
        one.extend(two);groups.remove(two)
    if idx==3:
        join((540,550),(670,400));join((900,860),(1060,720))
    if idx==5:join((1030,430),(1190,430))
    assert len(groups)==sum(counts)==len(names.split()),(path,len(groups))
    groups.sort(key=lambda g:centers[g[0],1])
    ordered=[]
    for count in counts:
        ordered+=sorted(groups[:count],key=lambda g:centers[g[0],0])
        groups=groups[count:]
    groupmap=np.zeros(n,dtype=np.int32)
    for i,g in enumerate(ordered,1):groupmap[g]=i
    for k in range(1,n):
        if groupmap[k] or stats[k,4]<32:continue
        x,y=centers[k]
        near=min(ordered,key=lambda g:np.linalg.norm(centers[g[0]]-(x,y)))
        if idx==3 and 1140<x<1280 and 430<y<650:near=ordered[7]
        if idx==3 and x>1400 and y>700:near=ordered[11]
        if idx==7 and 480<x<540 and y<250:near=ordered[1]
        groupmap[k]=groupmap[near[0]]
    core=groupmap[labels]
    dist,nearest=cv2.distanceTransformWithLabels(np.uint8(core==0),cv2.DIST_L2,5,labelType=cv2.DIST_LABEL_PIXEL)
    lut=np.zeros(nearest.max()+1,dtype=np.int32)
    lut[nearest[core>0]]=core[core>0]
    owners=lut[nearest]
    # Ignore quantization speckles away from silhouettes. Retain the native soft edge.
    threshold={5:42,7:38,8:40}.get(idx,14)
    owners[(dist>5)|(alpha<threshold)]=0
    for i,name in enumerate(names.split(),1):
        key=prefix+'.'+name
        yy,xx=np.where(owners==i)
        x,y,r,b=int(xx.min()),int(yy.min()),int(xx.max()+1),int(yy.max()+1)
        crop=im[y:b,x:r].copy()
        a=crop[:,:,3]
        a[owners[y:b,x:r]!=i]=0
        a[a>=245]=255
        crop[a==0,:3]=0
        tile=Image.fromarray(crop)
        w,h=tile.size
        aspect=tile.resize((round(w*480/max(w,h)),round(h*480/max(w,h))),Image.Resampling.LANCZOS)
        full=Image.new('RGBA',(512,512))
        full.alpha_composite(aspect,((512-aspect.width)//2,(512-aspect.height)//2))
        master=root/(key+'.png')
        full.save(master,optimize=True)
        entry=dict(id=key,version=1,source=path.name,box=[x,y,r,b],dimensions=[512,512],
                   anchor=[.5,.5],themes=['dark','light','silver'],variant='default',fallback=None,
                   status='reviewed',sha256=digest(master),bytes=master.stat().st_size)
        if idx==8:
            card=root/(key+'.portrait.png')
            tile.save(card)
            entry['portrait']=dict(dimensions=[w,h],sha256=digest(card),bytes=card.stat().st_size)
        if key=='item.currency.crystal':
            entry.update(status='needs_revision',reason='Cat glyph instead of official K mark. Not mapped to Sparks.')
        if key=='item.currency.xp':
            entry.update(status='needs_revision',reason='Blue gem with XP text, not approved as a glass token.')
        if key=='mascot.accessory.cap':entry.update(anchor=[.5,.74],compatible=['mascot.expression.calm','mascot.expression.happy'])
        if key in runtime:
            file='kit_'+key.replace('.','_')+'.webp'
            out=root/file
            full.resize((256,256),Image.Resampling.LANCZOS).save(out,quality=87,method=6)
            entry.update(runtime=dict(name=file,dimensions=[256,256],sha256=digest(out),bytes=out.stat().st_size),
                         fallback='mascot.expression.calm' if key.startswith('mascot.') and key not in ('mascot.accessory.cap','mascot.expression.calm') else None)
            if args.app:(args.app/file).write_bytes(out.read_bytes())
        pos=len(manifest['assets'])
        manifest['assets'].append(entry)
        u,v=pos%8*120,pos//8*140
        thumb=full.resize((118,118),Image.Resampling.LANCZOS)
        contact.paste(thumb,(u,v),thumb)
        pen.text((u+2,v+116),str(pos+1)+' '+name.split('.')[-1],fill='white')
contact.save(root/'contact.webp',quality=92)
(root/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
print(len(manifest['assets']),'masters',sum(x['bytes'] for x in manifest['sheets']),'source bytes',sum(x.get('runtime',{}).get('bytes',0) for x in manifest['assets']),'runtime bytes')
