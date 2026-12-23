from load import *
d='field-2026-12-22/s1'
L=[l.split() for l in open(d+'/pinch.txt')]
A,G,PW,PN,T,M=load(d)
raw=np.array([int(x[2])/1e9 for x in L if x[0]=='A' and len(x)>=6]); off=A[0,1]-raw[0]
names=['down_double','double','chain','raise_double','single','raise','move']; print(names)
for l in open(sys.argv[1]):
    k,v=l.split('|'); o=[int(x)/1e9+off for x in v.split()]; r=[]
    for n in names:
        a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; r.append(sum(a-.3<q<b for q in o))
    print(k,r,len(o))
