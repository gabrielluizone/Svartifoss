"""RestingPinchDetector in Python, for sweeps."""
from load import *
import math, itertools
def feat(A,fc=14.):
    t=A[:,1]; a=A[:,2:5]; tau=1/(2*np.pi*fc); p=a[0].copy(); s1=np.zeros(3); s2=np.zeros(3); f=a[0].copy(); sl=a[0].copy(); sw=0; L=np.zeros(len(t)); S=np.zeros(len(t)); sq=[0,0,0]
    for i in range(1,len(t)):
        dt=t[i]-t[i-1]; k=tau/(tau+dt); b=s1; s1=k*(s1+a[i]-p); s2=k*(s2+s1-b); p=a[i]
        f=f+dt/(.08+dt)*(a[i]-f); sl=sl+dt/(.8+dt)*(a[i]-sl); sw+=dt/(.4+dt)*(np.linalg.norm(f-sl)-sw)
        sq=[sq[1],sq[2],float(s2@s2)]; L[i]=math.sqrt(sum(sq)/3); S[i]=sw
    noise=np.array([np.median(L[max(0,j-51):j+1]) for j in range(len(t))])
    return t,L,S,noise
def detect(F,minl=.15,sway=.4,ratio=5.,quiet=.4,qshare=.7,valley=.65,settle=.4,maxk=4,why=None):
    t,L,S,N=F; out=[]; i=30; n=len(t); last=-9
    while i<n:
        ln=max(minl,ratio*N[i])
        if L[i]<ln or t[i]-last<=1: i+=1; continue
        j=i; ok=True; ms=S[i]
        while j>0 and t[i]-t[j]<=quiet:
            if i-j>=2 and L[j]>=ln*qshare: ok=False;break
            ms=max(ms,S[j]); j-=1
        if not ok:
            i+=1; continue
        st=t[i]; last=st; kn=0; ka=kl=0; vy=L[i]; la=0; bp=0; pv=L[i]; pa=t[i]; res='timeout'
        while i+1<n:
            i+=1; ms=max(ms,S[i]); l=L[i]
            if pa-st<=.9 and pv>=bp and pv>l and pv>=ln*.8:
                if kn==0 or (pa-ka>=.12 and vy<=valley*min(kl,pv)): kn+=1; ka,kl,vy,la=pa,pv,pv,0
                elif pv>kl: ka,kl,vy,la=pa,pv,pv,0
            vy=min(vy,l)
            if kn and t[i]-ka>.2: la=max(la,l)
            bp,pv,pa=pv,l,t[i]
            if ms>=sway: res='sway';break
            if kn>maxk: res='many';break
            if kn>=2 and t[i]-ka>=settle and la<ln: res='OK';out.append(t[i]);break
            if t[i]-st>.9+settle: res='knocks%d'%kn;break
        if why is not None: why.append((st,res,ms,ln))
        i+=1
    return out
def score(o,M):
    r={}
    for n in dict.fromkeys(m[1] for m in M):
        if n.endswith('_end'): continue
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; r[n]=sum(a-.3<q<b for q in o)
    return r
if __name__=='__main__':
    D={s:(feat(load('field-2026-12-22/'+s)[0]),load('field-2026-12-22/'+s)[5]) for s in('s1','s2')}
    F,M=D['s2']; w=[]; print(score(detect(F,why=w),M)); 
    for n in ['double','down_double','desk_double']:
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1; print(n,[(round(x-a,1),r,round(s,2),round(l,2)) for x,r,s,l in w if a<x<b])
    for sw,r,q,ml in itertools.product((.4,.7,1.2),(3.,4.,5.),(.25,.4),(.12,.15)):
        k=dict(sway=sw,ratio=r,quiet=q,minl=ml); v=[score(detect(D[s][0],**k),D[s][1]) for s in D]
        print(k,*[' '.join(f'{n[:7]}{c}' for n,c in x.items()) for x in v],sep=' | ')
