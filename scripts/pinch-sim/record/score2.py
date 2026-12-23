from load import *
d,f=sys.argv[1:3]
L=[l.split() for l in open(d+'/pinch.txt')]; A,G,PW,PN,T,M=load(d)
raw=np.array([int(x[2])/1e9 for x in L if x[0]=='A' and len(x)>=6]); off=A[0,1]-raw[0]
names=[n for n in dict.fromkeys(m[1] for m in M) if not n.endswith('_end')]
for l in open(f):
    k,v=l.split('|'); o=[int(x)/1e9+off for x in v.split()]
    print(k,len(o),{n:[round(q-[m[0] for m in M if m[1]==n][0],1) for q in o if [m[0] for m in M if m[1]==n][0]-.3<q<[m[0] for m in M if m[1]==n+'_end'][0]+1.5] for n in names}, 'after',sum(q>M[-1][0]+1.5 for q in o))
