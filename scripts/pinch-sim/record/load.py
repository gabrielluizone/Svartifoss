import numpy as np, sys
def load(d):
    L=[l.split() for l in open(d+'/pinch.txt')]; w0,e0=int(L[0][1])/1e3,int(L[0][2])/1e9
    def g(k,n): return np.array([[int(x[1])/1e9-e0+w0,int(x[2])/1e9]+[float(v) for v in x[3:3+n]] for x in L if x[0]==k and len(x)>=3+n])
    A,G,PW,PN,T=g('A',3),g('G',3),g('PW',1),g('PN',1),g('TILT',1)
    off=np.median(A[:,1]-A[:,0]); m=[l.split() for l in open(d+'/marks.txt')][1:]; M=[(float(a),b,int(c)) for a,b,c in m]
    # sensor clock -> wall, using the lowest delivery delay
    o=np.percentile(A[:,0]-A[:,1],1)
    for X in (A,G,PW,PN,T):
        if len(X): X[:,1]+=o
    return A,G,PW,PN,T,M
