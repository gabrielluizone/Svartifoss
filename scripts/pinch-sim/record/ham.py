from load import *
import itertools
R={s:load('field-2026-12-22/'+s) for s in('s1','s2')}
def det(t,f,mb,rel,mn,mx,q,merge):
    B=[];st=False
    for i in range(len(t)):
        if st:
            if f[i]<rel: st=False
        elif f[i]>=mb:
            st=True
            if not(B and t[i]-B[-1]<merge): B.append(t[i])
    o=[]
    for i in range(1,len(B)):
        if mn<=B[i]-B[i-1]<=mx and (i<2 or B[i-1]-B[i-2]>mx) and (i+1==len(B) or B[i+1]-B[i]>q): o.append(B[i]+q)
    return B,o
A,G,PW,PN,T,M=R['s2']; t=A[:,1]; f=np.linalg.norm(A[:,2:5],axis=1)
B,_=det(t,f,30,20,0,9,.5,0)
for n in('hammer2','daily'):
    a=[m[0] for m in M if m[1]==n][0]; print(n,[round(x-a,2) for x in B if a<x<a+46])
print('outside',[round(x-M[0][0],1) for x in B if x>M[-1][0]])
for mb,rel,mn,mg in itertools.product((30,35,40),(15,20,25),(.23,.3),(.0,.2,.25)):
    r=[]
    for s in R:
        A,G,PW,PN,T,M=R[s]; o=det(A[:,1],np.linalg.norm(A[:,2:5],axis=1),mb,rel,mn,.7,.5,mg)[1]
        a=[m[0] for m in M if m[1]=='hammer2']; h=sum(a[0]<x<a[-1]+5.5 for x in o) if a else 0; r+=[h,len(o)-h]
    print(mb,rel,mn,mg,'s1 false',r[1],'s2 hits',r[2],'false',r[3])
