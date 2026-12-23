"""Sensitivity levels of the arm detectors: exact replay of TwistDetector and HammerDetector."""
from load import *
def twist(t,g,thr,n,pause=.45):
    d=0;c=0;at=0;last=-9;o=[]
    for i in range(len(t)):
        if t[i]-last>.25 or t[i]<=last:c=0
        last=t[i]
        if abs(g[i])<thr:continue
        run=c>0 and t[i]-at<=pause
        if run and np.sign(g[i])==d:continue
        c=c+1 if run else 1;d=np.sign(g[i]);at=t[i]
        if c==n:o.append(t[i])
    return o
def hammer(t,f,mb,rel):
    st=False;b=0;at=0;fit=False;o=[]
    for i in range(len(t)):
        s=t[i]-at
        if st:
            if f[i]<rel:st=False
        elif f[i]>=mb:
            st=True
            if b>0 and s<.25:continue
            fit=b==1 and .28<=s<=.7;b+=1;at=t[i];continue
        if b==0 or s<.5 or(b==1 and s<=.7):continue
        if b==2 and fit:o.append(t[i])
        b=0
    return o
def tally(o,M,name):
    a=[m[0] for m in M if m[1]==name];e=[m[0] for m in M if m[1]==name+'_end']
    hi=(e[0]+2) if e else (a[-1]+5.5 if a else 0)
    h=[x for x in o if a and a[0]<x<hi];return len(h),len(o)-len(h)
for s in('s1','s2'):
    A,G,PW,PN,T,M=load('field-2026-12-22/'+s)
    print(s,'minutes',round((A[-1,1]-A[0,1])/60,1),sorted({m[1] for m in M}))
    for thr in(5,6,6.5,7,9,11,12,13,14):
        r=[]
        for n,nm in((4,'twist2'),(5,'twist3')):
            o=twist(G[:,1],G[:,2],thr,n);r+=[nm,tally(o,M,nm)]
            if nm=='twist2':r+=['of which in twist3',tally(o,M,'twist3')[0]]
        print(' twist',thr,*r)
    f=np.linalg.norm(A[:,2:5],axis=1)
    for mb in(22,25,27,28,30,35,40,42,45,50):
        for rel in((15,18,20) if mb<30 else (20,)):print(' hammer',mb,rel,tally(hammer(A[:,1],f,mb,rel),M,'hammer2'))
print('--- where the hammer reports outside its step')
A,G,PW,PN,T,M=load('field-2026-12-22/s2');f=np.linalg.norm(A[:,2:5],axis=1)
for mb in(28,35,40):
    print(mb,[([m[1] for m in M if m[0]<=x] or ['before'])[-1]+f' +{x-max([m[0] for m in M if m[0]<=x] or [0]):.1f}' for x in hammer(A[:,1],f,mb,20)])
