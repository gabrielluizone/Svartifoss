"""Repeats after a native double pinch: bursts on a still arm. Replays a recording sample by sample."""
from load import *
def hpf(x,fc,dt):
    k=np.exp(-2*np.pi*fc*dt); y=x
    for _ in range(2):
        o=np.zeros_like(y)
        for i in range(1,len(y)): o[i]=k*(o[i-1]+y[i]-y[i-1])
        y=o
    return y
def prep(d):
    A,G,PW,PN,T,M=load(d); t=A[:,1]; dt=np.median(np.diff(t)); a=A[:,2:5]
    g=np.stack([np.interp(t,G[:,1],G[:,i]) for i in (2,3,4)],1)
    return t,np.linalg.norm(hpf(a,8,dt),axis=1),np.linalg.norm(g,axis=1),PW[:,1],PW[:,0],M,a
def bursts(t,h,rot,on=.15,rotmax=.6,settle=.25,gap=.65,ratio=5):
    """time each burst is accepted: starts above the line after quiet, and the arm keeps still until it settled"""
    out=[];i=0;n=len(t);last=-9;quiet=0
    noise=np.array([np.median(h[max(0,j-52):j+1]) for j in range(n)])
    lo=0
    while i<n:
        th=max(on,ratio*noise[i])
        if h[i]<th*.5: lo+=1
        elif h[i]>=th and lo>=4 and t[i]-last>=gap:
            j=np.searchsorted(t,t[i]+settle); k0=np.searchsorted(t,t[i]-.3)
            if j<n and rot[k0:j].max()<rotmax: out.append((t[j],h[i:j].max(),rot[k0:j].max()))
            last=t[i]; lo=0
        elif h[i]>=th: lo=0
        i+=1
    return np.array(out).reshape(-1,3)
def run(t,h,rot,nat,window=2.5,same=1.3,**kw):
    b=bursts(t,h,rot,**kw)[:,0]; ev=[]; until=-9; lastb=-9
    for x,k in sorted([(v,'n') for v in nat]+[(v,'b') for v in b]):
        if k=='n':
            if x-lastb<same and lastb>0 and ev and ev[-1][1]=='b': continue
            ev.append((x,'n')); until=x+window; armed=x
        elif x<until and x>armed+.3: ev.append((x,'b')); until=x+window; lastb=x
    return ev
if __name__=='__main__':
    t,h,rot,nat,nd,M,a=prep(sys.argv[1]); 
    for kw in [dict(),dict(on=.12),dict(on=.2),dict(rotmax=.4),dict(rotmax=.9),dict(settle=.35),dict(on=.12,rotmax=.4)]:
        b=bursts(t,h,rot,**kw)[:,0]; ev=run(t,h,rot,nat,**kw); r=[]
        for n in ['double','single','chain','raise','raise_double','down_double','move']:
            s=[m[0] for m in M if m[1]==n][0]; e=[m[0] for m in M if m[1]==n+'_end'][0]+1.5
            c=lambda z:sum(s-.3<q<e for q in z); r.append(f'{n} n{c(nat)} b{c(b)} ->{c([x[0] for x in ev])}')
        print(kw,'\n   ',' | '.join(r))
    for n in ['double','chain','raise_double']:
        s=[m[0] for m in M if m[1]==n][0]; print(n,[f'{x-s:.2f}{k}' for x,k in run(t,h,rot,nat) if s-.5<x<s+31])
        b=bursts(t,h,rot,rotmax=99); print('   all',[f'{x-s:.2f}/{p:.2f}/{r:.2f}' for x,p,r in b if s-.5<x<s+31])
    print('--- cold start: the sensors are switched on by the first pinch')
    for dead in (.4,.6,.8):
        for same in (.7,.9,1.3):
            b=bursts(t,h,rot)[:,0]; r=[]
            for n in ['double','chain','raise_double','raise','move']:
                s=[m[0] for m in M if m[1]==n][0]; e=[m[0] for m in M if m[1]==n+'_end'][0]+1.5
                ev=[];until=-9;arm=0;lb=-9
                for x,k in sorted([(v,'n') for v in nat]+[(v,'b') for v in b]):
                    if k=='n':
                        if x-lb<same: continue
                        if x>until: arm=x
                        ev.append(x); until=x+2.5
                    elif x<until and x>arm+dead: ev.append(x); until=x+2.5; lb=x
                r.append(f'{n} {sum(s-.3<q<e for q in ev)}')
            print(dead,same,r)
