from load import *; A,G,PW,PN,T,M=load(sys.argv[1])
import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
t=A[:,1]; g=np.stack([np.interp(t,G[:,1],G[:,i]) for i in (2,3,4)],1); a=A[:,2:5]
fs=1/np.median(np.diff(t))
def hp(x,fc):
    k=np.exp(-2*np.pi*fc/fs); y=x.copy()
    for _ in range(2):
        o=np.zeros_like(y); 
        for i in range(1,len(y)): o[i]=k*(o[i-1]+y[i]-y[i-1])
        y=o
    return y
ha=np.linalg.norm(hp(a,8),axis=1); hg=np.linalg.norm(hp(g,8),axis=1)
S={}
for n in ['rest','double','single','chain','raise','raise_double','down_double','move']:
    s=[m[0] for m in M if m[1]==n][0]; e=[m[0] for m in M if m[1]==n+'_end'][0]; S[n]=(s,e)
    k=(t>s)&(t<e+1); print(f'{n:13s} acc p50 {np.median(ha[k]):.3f} p95 {np.percentile(ha[k],95):.3f} max {ha[k].max():.2f} | gyr p50 {np.median(hg[k]):.3f} p95 {np.percentile(hg[k],95):.3f} max {hg[k].max():.2f}')
np.savez('/tmp/claude-1000/s/198291886746/scratchpad/sig.npz',t=t,ha=ha,hg=hg,a=a,g=g)
f,ax=plt.subplots(6,1,figsize=(15,15))
for x,n,d in zip(ax,['double','single','chain','raise_double','down_double','move'],[13,13,14,13,14,14]):
    s=S[n][0]; k=(t>s-.3)&(t<s+d); x.plot(t[k]-s,ha[k],lw=.8,label='acc'); x.plot(t[k]-s,hg[k]*8-0,lw=.8,label='gyr*8'); x.set_ylim(0,3 if n!='move' else 6); x.set_title(n,loc='left',fontsize=9)
    for q in PW[(PW[:,0]>s)&(PW[:,0]<s+d),0]: x.axvline(q-s,c='r',lw=1)
    for m in M:
        if m[1]==n and m[0]<s+d: x.axvline(m[0]-s,c='gray',ls=':',lw=1)
ax[0].legend(); plt.tight_layout(); plt.savefig('/tmp/claude-1000/s/198291886746/scratchpad/sig.png',dpi=60)
