"""Arm gestures: peaks of the forearm turn rate (gyro x) and of the swing (gyro y,z / acceleration)."""
from load import *
def alt(t,g,thr,lo):
    """alternating swings: (time, signed peak) of each run beyond thr"""
    out=[];i=0
    while i<len(g):
        if abs(g[i])>=thr:
            s=np.sign(g[i]);j=i;
            while j<len(g) and g[j]*s>lo: j+=1
            k=i+int(np.argmax(np.abs(g[i:j]))); out.append((t[k],g[k],(j-i)/52)); i=j
        else:i+=1
    return out
for s in('s1','s2'):
    A,G,PW,PN,T,M=load('field-2026-12-22/'+s); t=G[:,1]
    for n in dict.fromkeys(m[1] for m in M):
        if n.endswith('_end'):continue
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; k=(t>a)&(t<b)
        for ax,nm in((2,'x'),(3,'y'),(4,'z')):
            o=alt(t[k],G[k,ax],6,2)
            if o: print(s,n,nm,[(round(p[0]-a,1),round(float(p[1]))) for p in o][:46])
    k=t>M[-1][0]+1.5; print(s,'tail absmax',np.abs(G[k,2:5]).max(0) if k.any() else None)
