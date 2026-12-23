from load import *; A,G,PW,PN,T,M=load(sys.argv[1])
segs=[(M[i][1],M[i][0]) for i in range(len(M)) if M[i][2]==0 and not M[i][1].endswith('_end')]; ends={m[1][:-4]:m[0] for m in M if m[1].endswith('_end')}
print('gaps A>50ms',(np.diff(A[:,1])>.05).sum(),'dt',np.median(np.diff(A[:,1])),'deliv delay p50/p99',np.percentile(A[:,0]-A[:,1],[50,99]))
for n,t0 in segs:
    c=[m[0] for m in M if m[1]==n]; e=ends[n]+1.5
    p=PW[(PW[:,0]>t0-.5)&(PW[:,0]<e)]
    print(f'{n:13s} cues {len(c)} native {len(p)}:',' '.join(f'{x[0]-t0:.2f}(+{x[0]-max([q for q in c if q<=x[0]]+[t0]) if x[0]>=t0 else 0:.2f})' for x in p))
    tt=T[(T[:,0]>t0-.5)&(T[:,0]<e)]; print('    tilt',' '.join(f'{x[0]-t0:.2f}:{x[2]:.0f}' for x in tt))
o=[x[0]-M[0][0] for x in PW if not any(t-.5<x[0]<ends[n]+1.5 for n,t in segs)]; print('outside',np.round(o,1))
print('PW-PN diff',np.round(PW[:,0]-PN[:,0],3)[:8],'pinch delivery',np.round(PW[:,0]-PW[:,1],3))
