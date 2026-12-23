"""Can the accelerometer alone tell a twist and a hammer from the rest?"""
from load import *
import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
R={}
for s in('s1','s2'): R[s]=load('field-2026-12-22/'+s)
A,G,PW,PN,T,M=R['s2']; fig,ax=plt.subplots(4,1,figsize=(15,11))
for x,(n,i) in zip(ax,[('hammer2',2),('hammer2',5),('twist3',2),('twist2',3)]):
    a=[m[0] for m in M if m[1]==n][i]; k=(A[:,1]>a)&(A[:,1]<a+3); g=(G[:,1]>a)&(G[:,1]<a+3)
    for c in range(3): x.plot(A[k,1]-a,A[k,2+c],label='a'+'xyz'[c]); x.plot(G[g,1]-a,G[g,2+c],'--',lw=.8,label='g'+'xyz'[c])
    x.plot(A[k,1]-a,np.linalg.norm(A[k,2:5],axis=1),'k',lw=1); x.set_title(n,fontsize=8); x.legend(fontsize=6,ncol=6)
plt.tight_layout(); plt.savefig('/tmp/claude-1000/s/198291886746/scratchpad/p3.png',dpi=60)
def peaks(t,v,thr,gap=.12):
    o=[]
    for i in range(1,len(v)-1):
        if v[i]>=thr and v[i]>=v[i-1] and v[i]>v[i+1]:
            if o and t[i]-o[-1][0]<gap:
                if v[i]>o[-1][1]: o[-1]=(t[i],v[i])
            else:o.append((t[i],v[i]))
    return o
for s in R:
    A,G,PW,PN,T,M=R[s]; t=A[:,1]; v=np.linalg.norm(A[:,2:5],axis=1)
    for n in dict.fromkeys(m[1] for m in M):
        if n.endswith('_end'):continue
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; k=(t>a)&(t<b)
        o=peaks(t[k],v[k],20)
        if o: print(s,n,[(round(float(p[0]-a),1),round(float(p[1]))) for p in o][:50])
    k=t>M[-1][0]+1.5
    if k.any(): print(s,'tail',[(round(float(p[0]-M[-1][0]),1),round(float(p[1]))) for p in peaks(t[k],v[k],20)])
