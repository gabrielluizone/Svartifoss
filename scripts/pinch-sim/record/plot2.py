from follow import *
import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
d=sys.argv[1]; t,h,rot,nat,nd,M,a=prep(d)
fig,ax=plt.subplots(10,1,figsize=(17,20))
names=['all']+[n for n in dict.fromkeys(m[1] for m in M) if not n.endswith('_end')]
for x,n in zip(ax,names):
    if n=='all': k=t>0; s=t[0]
    else:
        s=[m[0] for m in M if m[1]==n][0]; e=[m[0] for m in M if m[1]==n+'_end'][0]; k=(t>s-2)&(t<e+3)
    x.semilogy(t[k]-s,np.maximum(h[k],.005),lw=.6,label='hp acc'); x.semilogy(t[k]-s,np.maximum(rot[k],.005),lw=.6,label='gyro'); x.set_title(n,fontsize=8,loc='left',pad=1); x.set_ylim(.01,80)
    for m in M:
        if t[k][0]<m[0]<t[k][-1]: x.axvline(m[0]-s,color='k' if m[1]==n else 'g',lw=.5)
    for q in nat:
        if t[k][0]<q<t[k][-1]: x.plot(q-s,40,'rv',ms=5)
    x.tick_params(labelsize=6); x.margins(x=0)
plt.tight_layout(pad=.3); plt.savefig(sys.argv[2],dpi=70)
