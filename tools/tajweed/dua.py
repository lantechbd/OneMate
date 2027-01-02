# How to say duas and hadith words that are written in ordinary spelling: first turned into the signs of the Quran text, then the same rules
import re,sys
sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w, madd as md
A,I,U,SH,SK='\u064E','\u0650','\u064F','\u0651','\u0652'; V=A+I+U+'\u064B\u064C\u064D'; M=V+SH+SK+'\u0670'
LET='ءأإؤئابتثجحخدذرزسشصضطظعغفقكلمنهويىة'
IMPL=[('هَذ','هَٰذ'),('إِلَه','إِلَٰه'),('سَّمَوَات','سَّمَٰوَات'),('سَمَوَات','سَمَٰوَات'),('ذَلِك','ذَٰلِك'),('لَكِن','لَٰكِن'),('رَّحْمَن','رَّحْمَٰن'),('هَؤُل','هَٰؤُل'),('أُو۟لَئِ','أُو۟لَٰئِ')]
OPENING={'الم','المص','الر','المر','كهيعص','طه','طسم','طس','يس','ص','حم','عسق','ق','ن'}       # the letters at the head of some surahs are written without vowels
DA='\u0670'; MD='\u0653'
GODS=re.compile('^(?:[وفأ]{0,2}[بت]?الله|ءالله|[وف]?لله|[وف]?اللهم)$')          # the word Allah and what is written together with it
def usual(w):
    """
    One word, brought to one way of writing. The print of Bangladesh, India and Pakistan has the same sounds with other signs: اَلْحَمْدُ لِلّٰهِ,
    الْعٰلَمِيْنَ, اِنَّا, اٰمَنُوْا, بِهٖ, لَهٗ, جَآءَ, عَلٰى, الصَّلٰوةَ, يَاْكُلُ.
    """
    w=re.sub('^([^%s])%s'%(V,SH),r'\1',w)               # the shadda that shows the joining with the word before (مِنْ رَّبِّهِمْ); the rules find it
    w=re.sub('^(?:آ|ا%s|ا%s)'%(DA,MD),'ءَا',w)
    if GODS.match(re.sub('[^ء-ي]','',w)): w=re.sub('ل[%s]*(?=ه)'%M,'ل'+SH+A,w); w=re.sub('^ا[%s]+'%M,'ا',w)
    if re.match('(?:[وف]%s)?(?:رَآ(?![ءئؤ])|بُرَآ|تَبَ%s%sوَ?آ)'%(A,'و',SH),w): w=w.replace('آ','ءَا')                         # ra'a, bura'a: a real hamza
    w=re.sub('آ',lambda m:'ا' if w[:m.start()][-1:] in(A,DA) and re.match('$|[ءأإؤئ]|[%s](?:%s|%s)'%(LET,SH,SK),w[m.end():]) else 'ءَا',w)
    w=re.sub('(?<!%s)(?<!%s)ا%s(?!%s)'%(A,DA,MD,A),'ءَا',w).replace(MD,'')
    w=re.sub('(%s[يى])%s'%(I,SK),r'\1',w); w=re.sub('(%sو)%s'%(U,SK),r'\1',w); w=re.sub('وا'+SK+'$','وا',w)
    w=re.sub('اٰ','ءَا',w)
    # a small alif: after a zabar it may stand on a letter that is only its seat (عَلَىٰ, صَلَوٰة); everywhere else its own letter is said and has the zabar
    w=re.sub('(%s)[ىي]%s$'%(A,DA),r'\1ى',w); w=re.sub('(%s)(?:ى|و(?=%sة))%s'%(A,DA,DA),r'\1'+DA,w)
    w=re.sub('([^%s%s])(%s?)%s'%(V,SH,SH,DA),r'\1\2'+A+DA,w)
    w=re.sub(DA+'و(?=[ةت])',DA,w); w=re.sub(A+DA+'[ىي]$',A+'ى',w); w=re.sub(DA+'[ىي](?![%s])'%M,DA,w)
    w=re.sub('(%s)ي$'%A,r'\1ى',w)
    w=re.sub('^ا%s(?=ل[%s])'%(A,LET),'ا',w)                                    # the article with its zabar written
    w=re.sub('ا(?=[%s\u064C])'%(A+U+SK),'أ',w); w=re.sub('ا(?=[%s\u064D])'%I,'إ',w)          # alif with a sign of its own is a hamza
    w=re.sub('^((?:[وف]%s)?(?:[لب]%s)?)أُول(?=ُو|ِي|َات|َٰ?ئِ|َاءِ)'%(A,I),lambda m:(m.group(1) or '')+'أُو\u06DFل',w)      # ulu, uli, ulat, ula'ika: the waw is not said
    return w
OTHER={'ی':'ي','ې':'ي','ے':'ي','ک':'ك','ہ':'ه','ھ':'ه','ۃ':'ة','ۀ':'ه','\u06E1':SK,'\u0657':U+'\u06E5','\u0656':I+'\u06E6','ﷲ':'الله','ﷺ':'','\u0640':'','\u00A0':' ','؟':'،','!':'،','?':'،',';':'،','\n':'، ','﴿':'،','﴾':'،','۝':'،','\u0615':'،','\u0617':'','\u06D6':'','\u06D7':'،','\u06D8':'،','\u06D9':'','\u06DA':'،','\u06DB':''}
def adapt(t):
    for a,b in OTHER.items(): t=t.replace(a,b)
    for a,b in (('ا\u0654','أ'),('ا\u0655','إ'),('و\u0654','ؤ'),('ى\u0654','ئ'),('ي\u0654','ئ')): t=t.replace(a,b)
    t=re.sub('(?<=[\u064B-\u064D\u0652])\u06E2|\u06E2(?=[\u064B-\u064D\u0652])','',t)       # the small meem of that print: the rule finds it by itself
    t=re.sub('[\u200B-\u200F\u061C\uFEFF«»"“”()\\[\\]]','',t); t=re.sub('[0-9٠-٩۰-۹]+',' ، ',t)
    t=re.sub('([%s]+)'%M,lambda m:''.join(sorted(m.group(1),key=lambda c:(c!=SH,c))),t)
    t=re.sub('(?<![%s%s])((?:[وفبك][%s]){0,2}ال)ا(?=[%s])'%(LET,M,V,A+U+I),r'\1أ',t)      # الاَرْضِ: a hamza after the article
    t=re.sub('([%s])([اى])(%s?[%s])'%(LET,SH,A+'\u064B'),lambda m:m.group(1)+m.group(3)+m.group(2) if m.group(1) not in 'اى' and m.group(2)=='ا' else m.group(0),t)
    t=re.sub(r'([،؛:.,])',r' , ',t); t=re.sub('((?:^|,)\\s*)اَ(?=ل%s)'%SK,r'\1ا',t)          # the article with its zabar written, where the reading starts
    t=' '.join(usual(w) for w in t.split()); W=[]
    for w in t.split():
        if w==',':
            if W: W[-1][1]=True
            continue
        if re.sub('[^ء-ي]','',w) in OPENING and not set(w)&set(M): W.append([w,False]); continue
        for a,b in IMPL: w=w.replace(re.sub('([%s]+)'%M,lambda m:''.join(sorted(m.group(1),key=lambda c:(c!=SH,c))),a),re.sub('([%s]+)'%M,lambda m:''.join(sorted(m.group(1),key=lambda c:(c!=SH,c))),b))
        # joining alef
        w=re.sub('^ا(?!%s?[%s])'%(SH,A+'\u064B'),'ٱ',w)
        w=re.sub('^((?:[أوفل]%s){0,3}[بكلوف][%s])ا(?=ل[^%s]|ل%s|[%s]%s|[تثدذزسصطظ]%s)'%(A,V,V+SH+'ا',SH,LET,SK,SH),r'\1ٱ',w)
        w=re.sub('^((?:[وف]%s)?ت%s)ا(?=لل%s%sه)'%(A,A,SH,A),r'\1ٱ',w); w=re.sub('ٱل(?=ل%s%sا[تئ]ِ)'%(SH,A),'ٱ',w); w=re.sub('^ءَا(?=ل[%s]%s)'%(LET,SH),'ءَا'+MD,w)
        w=re.sub('ٱل(?![%s])(?=[%s](?!%s))'%(M,LET,SH),'ٱل'+SK,w)
        w=re.sub('ن'+SK+'(?=ب)','ن\u06E2',w)
        w=re.sub('وا$','وا\u06DF',w)
        w=re.sub('^(وَ|فَ)?أَنَا$',lambda m:(m.group(1) or '')+'أَنَا\u06E0',w)
        W.append([w,False])
    if W: W[-1][1]=True
    for k in range(len(W)-1):
        w,stop=W[k]; n=W[k+1][0]
        if stop: continue
        c=n[0]
        # hu, hi between two vowels are long
        m=re.search('[%s]ه([%s])$'%(A+I+U,I+U),w)
        own=re.sub('[^ء-ي]','',w.replace('ٱ','ا'))
        if m and c!='ٱ' and not ROOT_H.match(w) and not GODS.match(own): w=w+('\u06E5' if m.group(1)==U else '\u06E6')
        tan=w[-1] if w[-1] in '\u064C\u064D' else ('\u064B' if re.search('\u064B[اى]?$',w) else '')
        noon=bool(re.search('ن'+SK+'?$',w)); meem=bool(re.search('م'+SK+'?$',w))
        if noon and c in 'لرمنيو': w=re.sub(SK+'$','',w)
        if noon and c=='ب': w=re.sub(SK+'?$','\u06E2',w)
        if tan and c=='ب': w=w.replace(tan,{'\u064B':A,'\u064C':U,'\u064D':I}[tan]+'\u06E2')
        if meem and c=='م': w=re.sub(SK+'$','',w)
        if ((noon or tan) and c in 'لرمن') or (meem and c=='م'):
            if n[1:2]!=SH: W[k+1][0]=n[0]+SH+n[1:]
        W[k][0]=w
    return ' '.join(w+('\u06DA' if s and k<len(W)-1 else '') for k,(w,s) in enumerate(W))
# places to rest, for texts that are written without a comma (reading only, the Arabic text itself is not changed): (the words, the word after them)
REST=[('شَرِيكَ لَهُ','لَهُ'),('وَلَهُ الْحَمْدُ','وَهُوَ'),('الْمُلْكُ لِلَّهِ','وَالْحَمْدُ'),('وَالْحَمْدُ لِلَّهِ','لاَ'),('وَالْحَمْدُ لِلَّهِ','وَلاَ'),('قَدِيرٌ','رَبِّ'),('بَعْدَهَا','وَأَعُوذُ'),('بَعْدَهَا','رَبِّ'),('الْكِبَرِ','رَبِّ'),
('التَّامَّةِ','وَالصَّلاَةِ'),('وَالْفَضِيلَةَ','وَابْعَثْهُ'),('مُقْرِنِينَ','وَإِنَّا'),('يَنْفَعُ','وَمِنْ'),('يَخْشَعُ','وَمِنْ'),('تَشْبَعُ','وَمِنْ'),('جَهَنَّمَ','وَمِنْ'),('الْقَبْرِ','وَمِنْ'),('وَالْمَمَاتِ','وَمِنْ'),('أَقْدِرُ','وَتَعْلَمُ'),('أَعْلَمُ','وَأَنْتَ')]
ORD=lambda t:re.sub('([%s]+)'%M,lambda m:''.join(sorted(m.group(1),key=lambda c:(c!=SH,c))),t)
def rest(t):
    t=ORD(t)
    for x,n in REST: t=re.sub('(?<![%s%s])(%s)(?= %s(?![%s%s]))'%(LET,M,ORD(x),ORD(n),LET,M),r'\1،',t)
    return t

# words whose own last letter is h (yakrahu, yafqahu, fawakihu): it is not "his", so its vowel stays short
ROOT_H=re.compile('^(?:[وفل]%s)?(?:ٱل%s)?(?:'%(A,SK)+'|'.join(ORD(x) for x in ('[يتنأ]َ(?:كْرَ|فْقَ|سْفَ|عْمَ)ه','[يتنأ]ُ(?:كْرِ|شْبِ|نَبِّ|وَجِّ|نَزِّ)ه','أَشْبَه','[يتنأ]َ(?:شْتَبِ|نْتَبِ|نْتَ|نتَ|سْتَكْرِ|تَوَجَّ|تَفَقَّ|تَشَابَ|تَشَبَّ|تَنَزَّ|تَنَبَّ)ه','مُ(?:تَشَابِ|شْتَبِ|كْرِ|نَبِّ|تَوَجِّ)ه','فَوَا?\u0670?كِه','إِلَٰ?ه'))+')[%s]$'%(I+U))
MERGE={('d','t'),('t','d'),('t','T'),('th','dh'),('dh','Z'),('b','m'),('q','k'),('l','r')}
def merge(R):
    """A letter without a vowel goes into the next one that is made at the same place (wa'adtu is said wa'attu); the Quran text has this in its signs."""
    o=[]; N=len(R)
    for i,x in enumerate(R):
        j=i+1
        while j<N and R[j][0]=='|': j+=1
        y=R[j] if j<N else None
        if x[0]=='c' and y and y[0]=='c' and ('sk' in x[2] or ('bare' in x[2] and j>i+1)) and ((x[1],y[1]) in MERGE or (x[1]==y[1] and x[1] not in 'ʔy')) and y[2]!='half':
            if j==i+1: o.append(['c',y[1],'']); continue
            o.append(['c',x[1],'bare']); y[2]='half'; R.insert(j+1,['c',y[1],'']); N+=1; continue
        o.append(x)
    return o
def say(t): return w.write(md.madd(merge(w.said(adapt(rest(t))))))
def quran(t):
    t=t.replace('\u0622','ا\u0653')       # alif with its madda typed as one sign
    return w.write(md.madd(w.said(re.sub(r'([\u06D6-\u06DB]*) *\u06DD *','\u06DA ',t))))
K=e.KT+'engine/'
def calls(src,name):
    """Every call name(...) of a Kotlin file: (start, end, [(argument name, text or None, start, end)])"""
    out=[]; i=0
    while True:
        m=re.compile(r'(?<![\w])'+name+r'\(').search(src,i)
        if not m: return out
        p=m.end(); d=1; args=[]; cur=p
        while d:
            c=src[p]
            if c=='"':
                q=p+1
                while src[q]!='"': q+=2 if src[q]=='\\' else 1
                p=q+1; continue
            if c in '([{': d+=1
            elif c in ')]}':
                d-=1
                if d==0: args.append((cur,p)); break
            elif c==',' and d==1: args.append((cur,p)); cur=p+1
            p+=1
        res=[]
        for x,y in args:
            t=src[x:y]; k=re.match(r'\s*(?:(\w+)\s*=\s*)?"((?:[^"\\]|\\.)*)"\s*$',t)
            res.append((k.group(1) if k else None,k.group(2) if k else None,x,y))
        out.append((m.start(),p+1,res)); i=p
