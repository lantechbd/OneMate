# A hard test for dua.py (duas in ordinary spelling): the whole Quran is turned into the two ways in which duas are written, the Arab one
# (الْعَالَمِينَ، إِنَّا، فِي) and the print of Bangladesh, India and Pakistan (الْعٰلَمِيْنَ، اِنَّا، فِيْ، لِلّٰهِ، بِهٖ), read by dua.py and compared with the text of the app.
import re,sys
sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, dua as d
A,I,U,SH,SK,DA='\u064E','\u0650','\u064F','\u0651','\u0652','\u0670'
T={'\u08F0':'\u064B','\u08F1':'\u064C','\u08F2':'\u064D'}; V=A+I+U+'\u064B\u064C\u064D'
LET='ءأإؤئبتثجحخدذرزسشصضطظعغفقكلمنهة'
def simple(l):
    t=re.sub('[\u06D8\u06D7\u06DA]','،',l); t=re.sub('[\u06D6\u06D9\u06DB\u06DE\u06E9\u06DC\u06DD\u0653]','',t); t=re.sub('[\u06E3\u06E4\u06EC]','',t); o=[]
    for w in t.split():
        end=w.endswith('،'); w=w.rstrip('،')
        if e.is_muq(w): o.append(w+('،' if end else '')); continue
        for a,b in T.items(): w=w.replace(a,b)
        w=re.sub('\u064E\u06E2','\u064B',w); w=re.sub('\u064F\u06E2','\u064C',w); w=re.sub('\u0650[\u06E2\u06ED]','\u064D',w); w=re.sub('ن[\u06E2\u06ED]','ن'+SK,w)
        w=re.sub('(?<!أُ)[اويى]۟(?!$)|(?<!و)ا۟$|[يى]۟','',w)          # letters that are written in the Quran only
        w=re.sub('([يى]\u0650)\u06E6$',r'\1ي',w); w=re.sub('\u06E5(?!$)','و',w); w=re.sub('\u06E6(?!$)','ي',w)
        w=w.replace('ـۧ','ي').replace('\u06E7','ي').replace('ـۨ','نْ')
        w=re.sub('ـ(['+V+SH+']*)\u0654(['+V+SH+DA+']*)',lambda m:'ئ'+m.group(1)+m.group(2),w)
        w=w.replace('\u06E5','').replace('\u06E6','').replace('\u06DF','').replace('\u06E0','').replace('ـ','')
        w=re.sub('(['+LET+'ي])('+SH+'?)'+A+'و'+DA,r'\1\2'+A+'ا',w)                # salat, zakat
        w=re.sub(A+'ى'+DA+'$',A+'ى',w); w=re.sub(A+'ى'+DA,A+'ا',w)
        keep=re.search('هَٰذ|ذَٰلِك|إِلَٰه|رَّحْمَٰن|لَٰكِن|أُولَٰئِك|هَٰؤُل',w)
        if w.startswith('يَٰ'): w='يَا '+w[3:]
        elif re.match('هَٰأَ',w): w='هَا '+w[3:]
        w=w.replace(DA,'') if keep else re.sub('(['+A+'])'+DA,r'\1'+'ا',w).replace(DA,'ا')
        w=re.sub('ٱلَّيْل','ٱللَّيْل',w).replace('ءَاا','آ').replace('ءَا','آ').replace('ٱ','ا')
        w=re.sub('ى(?=['+V+SH+SK+'])','ي',w); w=re.sub('(?<='+I+')ى','ي',w); w=re.sub('ى(?=.)','ي',w)
        w=re.sub('^(['+LET+'ويا])'+SH,r'\1',w)                                # the joining with the word before
        # a letter without any sign gets its sukun; the doubled one after it is single
        u=e.units(w); z=''
        for k,(c,m) in enumerate(u):
            n=u[k+1] if k+1<len(u) else None
            if not m and c in LET and not (c=='ل' and n and SH in n[1]): 
                m=SK
                if n and SH in n[1] and c!='ل': n[1]=n[1].replace(SH,'')
            z+=c+m
        o.append(z+('،' if end else ''))
    return ' '.join(o)
MD='\u0653'; HZ='ءأإؤئ'
srt=lambda w:re.sub('([%s]+)'%(V+SH+SK+DA),lambda m:''.join(sorted(m.group(1),key=lambda c:(c!=SH,c))),w)
def one(u,s,n,first):
    """u: the word in the script of the Quran, s: the same in ordinary spelling, n: the next word"""
    w=srt(s); raw=re.sub('[^ء-ي]','',w)
    if d.GODS.match(raw):
        w=re.sub('ل[%s]*(?=ه)'%(V+SH+SK+DA),'ل'+SH+DA,w)
        return ('اَ'+w[1:]) if first and w.startswith('ا') else w
    for a,b in (('هَذ','هٰذ'),('ذَلِك','ذٰلِك'),('إِلَه','إِلٰه'),('لَكِن','لٰكِن'),('رّ'+A+'حْمَن','رّ'+A+'حْمٰن'),('هَؤُل','هٰؤُل'),('أُولَئِ','أُولٰئِ'),('سَمَاوَات','سَمٰوٰت'),('سّ'+A+'مَاوَات','سّ'+A+'مٰوٰت')): w=w.replace(srt(a),b)
    if re.search('وٰة|وٰت',u) and 'وَٰ' not in u: w=re.sub('َا([ةت])',DA+r'و\1',w)
    if re.search('ه[%s]?\u064F\u06E5'%SH,u[-5:]): w=re.sub(U+'$','\u0657',w)
    if re.search('ه\u0650\u06E6',u[-4:]): w=re.sub(I+'$','\u0656',w)
    w=w.replace('آ','اٰ')
    w=re.sub(A+'ى$',DA+'ى',w)
    if len(w)%2: w=re.sub('(?<=[بتثجحخدذرزسشصضطظعغفقكلمنه])(%s?)%sا(?=[بتثجحخدذرزسشصضطظعغفقكلمنهوي][%s])'%(SH,A,V),r'\1'+DA,w)      # a small alif in place of the long one
    w=re.sub('(%s[يى])(?![%s])'%(I,V+SH+SK+DA),r'\1'+SK,w); w=re.sub('(%sو)(?![%s])'%(U,V+SH+SK+DA),r'\1'+SK,w)
    w=re.sub('(?<=%s)ا(?=[%s])'%(A,HZ),'ا'+MD,w); w=re.sub('(?<=%s)ا$'%A,'ا'+MD,w) if n[:1] in tuple(HZ+'آ') else w
    w=w.replace('ا'+MD,'آ')
    return w.replace('أ','ا').replace('إ','ا')
def printed(l):
    o=[]; first=True
    F=simple(l).split()
    G=[]
    for u in re.sub('[\u06DD\u06D6\u06DB\u06DE\u06E9]','',l).split():
        if u.startswith('يَٰ') or re.match('هَٰٓأَ',u): G+=['يَا',u]
        else: G.append(u)
    if len(F)!=len(G): return None
    for k,(u,s) in enumerate(zip(G,F)):
        c=s.endswith('،'); s=s.rstrip('،'); n=F[k+1] if k+1<len(F) and not c else ''
        x=s if e.is_muq(u) else one(re.sub('[\u06D8\u06D7\u06DA]','',u),s,n,first)
        # the shadda after noon and tanween, and the small meem before b, as that print has them
        if not first and o and x[1:2]!=SH and (u[1:2]==SH or u[1:3]==A+SH or (x[0] in 'وي' and re.search('ن%s$|[\u064C\u064D]$|\u064Bا?$'%SK,o[-1]))): x=x[0]+SH+x[1:]
        if x[0]=='ب' and o and re.search('ن%s$|[\u064C\u064D]$'%SK,o[-1]): o[-1]+='\u06E2'
        o.append(x+('،' if c else '')); first=c
    return ' '.join(o)
if __name__=='__main__':
    say=open(e.MAIN+'assets/quran_say_bn.txt',encoding='utf8').read().split('\n'); near=lambda s:re.sub('[ \u200c]','',s)
    place=lambda i:next(f'{s+1}:{i-e.ST[s]+1}' for s in range(113,-1,-1) if e.ST[s]<=i)
    for name,f in (('ordinary spelling',simple),('print of Bangladesh',printed)):
        bad=[]; n=0
        for i,l in enumerate(e.L):
            x=f(l)
            if x is None: continue          # words that this test itself cannot turn
            n+=1; y=d.say(x)
            if near(y)!=near(say[i]): bad.append(i); (print(place(i),'| app',say[i][:90],'| read',y[:90]) if '-v' in sys.argv else None)
        print(name,'ayahs',n,'differ',len(bad),' '.join(place(i) for i in bad))
