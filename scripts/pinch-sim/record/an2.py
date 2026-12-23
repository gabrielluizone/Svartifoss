from load import *
d=sys.argv[1]; A,G,PW,PN,T,M=load(d)
t=A[:,1]; print('span',t[0]-M[0][0],t[-1]-M[-1][0],'dt',np.median(np.diff(t)),'gaps',(np.diff(t)>.1).sum(),'n native',len(PW))
g=np.interp
def seg(n):
    a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]; return a,b
for n in ['double','down_double','desk_double','typing','walk','hammer2','twist3','twist2','daily']:
    a,b=seg(n); c=[m[0] for m in M if m[1]==n]; k=(t>a)&(t<b+1); kg=(G[:,1]>a)&(G[:,1]<b+1)
    acc=A[k,2:5]; gy=G[kg,2:5]
    nat=[round(float(x-max([q for q in c if q<=x+.05],default=a)),2) for x in PW[:,1] if a<x<b+2]
    print(f'{n:12s} mean acc {acc.mean(0).round(1)} |a| max {np.linalg.norm(acc,axis=1).max():.1f} gyro absmax {np.abs(gy).max(0).round(1)} rms {np.sqrt((gy**2).mean(0)).round(2)} native {len(nat)} {nat}')
