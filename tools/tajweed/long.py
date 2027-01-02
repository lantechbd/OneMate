# Long vowels counted a second time, straight from the letters of the line; compared with the engine ayah by ayah
import sys,re,collections; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e
FA,KA,DM,SU,SHA,DAG='\u064E','\u0650','\u064F','\u0652','\u0651','\u0670'
HARAKA=set(FA+KA+DM+'\u064B\u064C\u064D\u08F0\u08F1\u08F2')
def count(l):
    C=collections.Counter(); ws=[]
    for x in l.split():
        if all(c in e.SKIP+e.STOP for c in x): continue
        ws.append((x,any(c in e.STOP for c in x)))
    for k,(x,stop) in enumerate(ws):
        last=k==len(ws)-1; stop=stop or last
        if e.is_muq(x): continue
        u=[]
        for c in x:
            if c in e.SKIP+e.STOP: continue
            if c in e.MARK and u: u[-1][1]+=c
            else: u.append([c,''])
        nxt=None if stop else ws[k+1][0][0]
        L=[]                                       # (letter index, kind, small)
        for i,(c,m) in enumerate(u):
            p=u[i-1] if i else ['','']
            if c=='ا' and not set(m)&set('\u06DF\u06E0\u06EC') and not set(m)&HARAKA and FA in p[1] and '\u06E2' not in p[1]: L.append((i,'A',0))
            elif c=='ا' and '\u06E0' in m and stop and i==len(u)-1: L.append((i,'A',0))
            elif DAG in m: L.append((i,'A',0))
            elif c=='ى' and not set(m)&HARAKA and SU not in m and SHA not in m and FA in p[1] and '\u06EA' not in m and not set(m)&set('\u0654\u0655'): L.append((i,'A',0))
            elif c in 'يى' and not set(m)&HARAKA and SU not in m and SHA not in m and KA in p[1] and '\u06DF' not in m and not set(m)&set('\u0654\u0655'): L.append((i,'I',0))
            elif c=='و' and not set(m)&HARAKA and SU not in m and SHA not in m and DM in p[1] and '\u06DF' not in m and '\u0654' not in m: L.append((i,'U',0))
            if '\u06E5' in m: L.append((i,'U',1))
            if '\u06E6' in m or '\u06E7' in m and c=='ـ' and not set(m)&HARAKA: L.append((i,'I',1))
            if '\u06EA' in m: L.append((i,'E',0))
        if e.ALLAH.search(x): L.append((1,'A',0))
        # the end of the word: a small long vowel falls at a stop, any long vowel is short before a joining alef
        end=len(u)-1
        while end>0 and u[end][0]=='ا' and set(u[end][1])&set('\u06DF'): end-=1
        if L and L[-1][0]==end and (nxt=='ٱ' or (stop and L[-1][2])): L.pop()
        for _,q,_ in L: C[q]+=1
        if stop:
            t=u[-1]; z=u[-2] if len(u)>1 else ['','']
            if set(t[1])&set('\u064B\u08F0') and t[0]!='ة': C['A']+=1
            elif t[0]=='ا' and '\u06E2' in z[1] and FA in z[1]: C['A']+=1
            elif t[0] in 'اى' and set(z[1])&set('\u064B\u08F0') : C['A']+=1
            if SHA in t[1] and t[0] in 'يى' and KA in z[1] and not any(a[0]==end for a in L) and not set(t[1])&set('\u064B\u08F0'): C['I']+=1
            if SHA in t[1] and t[0]=='و' and DM in z[1]: C['U']+=1
            if t[0]=='و' and FA in t[1] and DM in z[1] and SHA not in t[1]: C['U']+=1
            if t[0]=='ى' and (FA in t[1]) and KA in z[1] and SHA not in t[1]: C['I']+=1
            if t[0]=='ي' and (FA in t[1]) and KA in z[1] and SHA not in t[1]: C['I']+=1
    return C
if __name__=='__main__':
    bad=[]; T=collections.Counter(); M=collections.Counter()
    for n,l in enumerate(e.L):
        a=count(l); b=collections.Counter(x[1] for x in e.said(l) if x[0]=='v' and x[1] in 'AIUE')
        T.update(a); M.update(b)
        if {k:v for k,v in a.items() if v}!={k:v for k,v in b.items() if v}: bad.append((n,dict(a),dict(b),l[:150]))
    print('counted',dict(T),'engine',dict(M),'ayahs that differ',len(bad))
    for x in bad[:25]: print(x)
