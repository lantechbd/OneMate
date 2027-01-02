# Counts the tajweed rules of every ayah in my own reading and compares them with the independent annotations (cpfair/quran-tajweed)
import sys,json,collections,re; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w
D=json.load(open(e.HERE+'/tajweed.hafs.uthmani-pause-sajdah.json'))
TH={(x['surah'],x['ayah']):collections.Counter(a['rule'] for a in x['annotations']) for x in D}
def count(l):
    l=''.join(c for c in l if c not in e.STOP); R=w.said(l); N=len(R); C=collections.Counter()
    def nx(i):
        j=i+1
        while j<N and R[j][0] in('|','art','j','sp'): j+=1
        return (R[j],any(R[q][0]=='|' for q in range(i+1,j))) if j<N else (None,True)
    for i,x in enumerate(R):
        if x[0]=='m':
            t=x[1][1:]; u=[c for c,_ in e.units(t)]
            for c in u:
                if c in w.NAME and len(w.NAME[c])==3 and w.NAME[c][1]==4: C['madd_6']+=1
            continue
        y,acr=nx(i)
        bare=x[0]=='c' and x[1]=='n' and 'bare' in x[2]; tan=x[0]=='n'
        if (tan or bare) and y and y[0]=='c':
            c=y[1]
            if c in w.IKHFA: C['ikhfa']+=1
            elif c in('y','w') or (c in('m','n') and y[2]=='half'): C['idghaam_ghunnah']+=1
            elif c in('l','r') and y[2]=='half': C['idghaam_no_ghunnah']+=1
        if x[0]=='c' and (x[2]=='iqlab' or (x[1]=='m' and x[2]=='sk' and False)): C['iqlab']+=1
        if x[0]=='v' and 'mad' in x[2]:
            z=R[i+1] if i+1<N else None
            if z and z[0]=='c' and z[1]=='ʔ': C['madd_munfasil' if 'sep' in x[2] else 'madd_muttasil']+=1
            elif z and z[0]=='c': C['madd_6']+=1
            else: C['madd_munfasil']+=1
    return C
if __name__=='__main__':
    tot=collections.Counter(); diff=collections.defaultdict(list)
    n=0
    for s in range(1,115):
        for a in range(1,e.SUR[s-1]+1):
            l=e.L[n]; n+=1; C=count(l); T=TH[(s,a)]
            C['iqlab']+=len(re.findall('ن\u06E2',l)) 
            for r in('ikhfa','iqlab','idghaam_ghunnah','idghaam_no_ghunnah','madd_muttasil','madd_munfasil','madd_6'):
                tot[r,'mine']+=C[r]; tot[r,'theirs']+=T[r]
                if C[r]!=T[r]: diff[r].append((s,a,C[r],T[r]))
    for r in('ikhfa','iqlab','idghaam_ghunnah','idghaam_no_ghunnah','madd_muttasil','madd_munfasil','madd_6'): print(r,tot[r,'mine'],tot[r,'theirs'],'ayahs that differ',len(diff[r]),diff[r][:14])
