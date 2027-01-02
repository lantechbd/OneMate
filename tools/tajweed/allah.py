# The lam of Allah, decided a second time from the signs of the Arabic line alone, and compared with the engine
import sys,re,collections; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w
ZER='\u0650\u064D\u08F2'; TANW='\u064B\u064C\u08F0\u08F1'; OTHER='\u064E\u064F'
def expected(l):
    o=[]; ws=l.split(' ')
    for k,x in enumerate(ws):
        if not e.ALLAH.search(x): continue
        base=''.join(c for c in x if c not in e.SKIP+e.STOP)
        i=base.index('ٱ') if 'ٱ' in base else base.index('ل',1 if base[0] in 'وف' else 0)+1 if base.startswith(('ل','و','ف')) and 'ٱ' not in base else base.index('ا')
        before=base[:i]
        if 'ٱ' not in base and '\u0653' not in base: o.append('thin'); continue        # lillahi
        if not any(c in ZER+OTHER for c in before):
            j=k-1
            while j>=0 and all(c in e.SKIP+e.STOP for c in ws[j]): j-=1
            if j<0 or any(c in e.STOP for c in ''.join(ws[j:k])): o.append('thick'); continue
            before=ws[j]
        v=[c for c in before if c in ZER+OTHER+TANW][-1]
        o.append('thin' if v in ZER or v in TANW else 'thick')
    return o
if __name__=='__main__':
    c=collections.Counter(); bad=[]
    for n,l in enumerate(e.L):
        a=expected(l); b=[x[2].split()[1] for x in e.said(l) if x[0]=='v' and x[2].startswith('allah')]
        c.update(b)
        if a!=b: bad.append((n,a,b,l[:160]))
    print('Allah',sum(c.values()),dict(c),'ayahs that differ',len(bad))
    for x in bad[:12]: print(x)
