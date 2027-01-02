"""Sensitivity analysis of v1 rules, offline only. No identities or production writes."""
from math import isqrt

def simulate(days,tasks,focus,weekly,copies=1):
    xp=sp=active=0
    for day in range(days):
        if day%7>=weekly: continue
        t=min(6,len(set(list(range(tasks))*copies)))
        f=min(4,len(set(list(range(focus))*copies)))
        if not t+f:continue
        active+=1
        xp+=10*t+25*f
        if t+f>=3: xp+=50;sp+=10
        if active==7: xp+=100;sp+=50
        if active==30: xp+=500;sp+=250
    level=(1+isqrt(1+8*xp//100))//2
    assert 50*level*(level-1)<=xp<50*level*(level+1)
    rank=max(i for i,(x,d) in enumerate([(0,0),(400,5),(1600,15),(4500,40),(10500,90),(24000,200)]) if xp>=x and active>=d)
    return active,xp,sp,level,'Spark Ember Blaze Inferno Nova Eternal'.split()[rank]

assert simulate(365,99,99,7)==simulate(365,6,4,7)
assert simulate(365,2,1,5)==simulate(365,2,1,5,4)
assert simulate(1,2,0,1)[1:3]==(20,0)
print('# Model v1 — simulated eligible events only\n\nScenario | Days | Active | XP | SP | Level | Rank\n---|---:|---:|---:|---:|---:|---')
for label,args in [('New',(1,1,0,1)),('Casual',(365,1,0,3)),('Consistent',(365,2,1,5)),('Rest days',(365,3,0,4)),('High',(365,6,4,7)),('Long-term',(1095,2,1,5)),('Spam after validation',(365,1000,10,7)),('Four replicas',(365,2,1,5,4))]:
    print(label,args[0],*simulate(*args),sep=' | ')
