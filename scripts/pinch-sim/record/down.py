"""Double pinch from the accelerometer alone: two knocks close together on a quiet arm."""
from follow import *
def feats(d):
    t,h,rot,nat,nd,M,a=prep(d); dt=np.median(np.diff(t))
    f=np.zeros_like(a); s=np.zeros_like(a); f[0]=s[0]=a[0]
    for i in range(1,len(a)):
        f[i]=f[i-1]+dt/(.08+dt)*(a[i]-f[i-1]); s[i]=s[i-1]+dt/(.8+dt)*(a[i]-s[i-1])
    sway=np.linalg.norm(f-s,axis=1); env=np.sqrt(np.convolve(h**2,np.ones(3)/3)[:len(h)])
    return t,env,sway,M
def detect(t,e,sway,on=.15,swaymax=.8,win=.9,mingap=.12,ratio=5,quiet=.4,sim=5,after=.3,valley=.6):
    n=len(t); noise=np.array([np.median(e[max(0,j-52):j+1]) for j in range(n)]); out=[]; last=-9; i=52
    q=int(quiet*52); w=int(win*52); af=int(after*52)
    while i<n-w-af:
        th=max(on,ratio*noise[i])
        if e[i]>=th and e[i-q:i-1].max()<th*.7 and t[i]-last>1:
            seg=e[i:i+w]; pk=[j for j in range(1,w-1) if seg[j]>=seg[j-1] and seg[j]>seg[j+1] and seg[j]>=th*.8]
            P=[]
            for j in pk:
                if P and (seg[P[-1]:j+1].min()>valley*min(seg[P[-1]],seg[j]) ): 
                    if seg[j]>seg[P[-1]]: P[-1]=j
                elif P and (j-P[-1])/52<mingap: 
                    if seg[j]>seg[P[-1]]: P[-1]=j
                else: P.append(j)
            end=i+(P[-1] if P else 0)
            ok=2<=len(P)<=4 and sway[i-q:i+w].max()<swaymax and e[end+int(.2*52):end+af+int(.2*52)].max()<th
            if ok: out.append(t[end]+after+.2)
            last=t[i]; i+=int(.5*52)
        i+=1
    return np.array(out)
if __name__=='__main__':
    t,e,s,M=feats(sys.argv[1])
    for n in ['down_double','double','chain','single','raise','move']:
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]; k=(t>a)&(t<b); print(n,'sway p95 %.2f max %.2f'%(np.percentile(s[k],95),s[k].max()))
    for kw in [dict(),dict(valley=.75),dict(on=.12),dict(on=.12,valley=.75),dict(on=.1,valley=.85),dict(swaymax=.5),dict(swaymax=1.5)]:
        o=detect(t,e,s,**kw); r=[]
        for n in ['down_double','double','chain','raise_double','single','raise','move']:
            a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; r.append(f'{n} {sum(a-.3<q<b for q in o)}')
        print(kw,r,'total',len(o))
