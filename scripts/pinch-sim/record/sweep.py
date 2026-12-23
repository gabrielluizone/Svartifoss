from down import *
t,e,s,M=feats('field-2026-12-22/s1')
names=['down_double','double','chain','raise_double','single','raise','move']
for sw in (.8,.9,1.0,1.1,1.25,1.4,1.5,2,3):
    for on in (.12,.15,.2):
        o=detect(t,e,s,swaymax=sw,on=on); r=[]
        for n in names:
            a=[m[0] for m in M if m[1]==n][0]; b=[m[0] for m in M if m[1]==n+'_end'][0]+1.5; r.append(sum(a-.3<q<b for q in o))
        print(sw,on,dict(zip(names,r)),'total',len(o))
