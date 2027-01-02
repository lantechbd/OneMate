"""Makes onemate_tajweed.py: this maker in one file, for a chat or a computer without the source (a copy is in the Project as claude/onemate_tajweed.py).
Run after every change of a rule:  python3 tools/tajweed/onefile.py   then put the new file into the Project.
Texts only: the one file does not write into the app, put.py does that."""
import os,re,sys,types,datetime
sys.dont_write_bytecode=True
T=os.path.dirname(os.path.abspath(__file__))+'/'
V=re.search('versionName = "([^"]+)"',open(T+'../../app/build.gradle.kts',encoding='utf8').read()).group(1)
# Samples that the one file checks itself with (--test): S = texts, N = names. Their Bangla is taken from the scripts when the file is made
# Samples that cover every rule; (Arabic)
S=["بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ","الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ","غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ","قُلْ هُوَ اللَّهُ أَحَدٌ","لَمْ يَلِدْ وَلَمْ يُولَدْ","مِنْ شَرِّ مَا خَلَقَ",
"إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ","إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ","فَمَنْ يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُ","اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ","سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ","لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
"أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ","أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ","أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ","أَنْتَ الَّذِي وَعَدْتَهُ",
"ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُۚ لَا تَأْخُذُهُۥ سِنَةࣱ وَلَا نَوْمࣱ","ٱلَّذِينَ يُنفِقُونَ أَمْوَٰلَهُم","مِنۢ بَعْدِ مَا جَآءَتْهُمُ ٱلْبَيِّنَةُ","وَقِيلَ مَنْۜ رَاقࣲ","الٓمٓ","كٓهيعٓصٓ","فَوَيْلࣱ لِّلْمُصَلِّينَ","خَيْرٌ ٱطْمَأَنَّ بِهِۦ",
"وَامْرَأَتُهُ حَمَّالَةَ الْحَطَبِ","لِإِيلَافِ قُرَيْشٍ","وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ","سَيَصْلَى نَارًا ذَاتَ لَهَبٍ","اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ","سَمِعْنَا وَأَطَعْنَا غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ",
"السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ","إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ","مَا شَاءَ اللَّهُ","حَيَّ عَلَى الْفَلَاحِ","صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
# faults that the test with the whole Quran in ordinary spelling brought to light
"وَالَّذِي نَفْسِي بِيَدِهِ","إِنَّمَا يَتَذَكَّرُ أُولُو الْأَلْبَابِ","تَاللَّهِ لَقَدْ آثَرَكَ اللَّهُ عَلَيْنَا","فَاتَّقُوا اللَّهَ","اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ","لَا يَكْرَهُ الْمَوْتَ","أَفَبِالْبَاطِلِ يُؤْمِنُونَ","أُولَئِكَ عَلَى هُدًى مِنْ رَبِّهِمْ","فَوَٰكِهُ وَهُم مُّكْرَمُونَ","وَهُمْ يُسْـَٔلُونَ",
# the print of Bangladesh, India and Pakistan
"بِسْمِ اللهِ الرَّحْمٰنِ الرَّحِيْمِ","اَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ","اَشْهَدُ اَنْ لَّآ اِلٰهَ اِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيْكَ لَهٗ","رَبَّنَآ اٰتِنَا فِي الدُّنْيَا حَسَنَةً وَّفِي الْاٰخِرَةِ حَسَنَةً وَّقِنَا عَذَابَ النَّارِ","وَالصَّلٰوةُ وَالسَّلَامُ عَلٰى رَسُوْلِ اللّٰهِ","اِنَّ اللّٰهَ سَمِيْعٌۢ بَصِيْرٌ","اُولٰٓئِكَ عَلٰى هُدًى مِّنْ رَّبِّهِمْ","جَآءَ الْحَقُّ وَزَهَقَ الْبَاطِلُ","يٰٓاَيُّهَا الَّذِيْنَ اٰمَنُوْا","وَاِذَا سَاَلَكَ عِبَادِيْ عَنِّيْ فَاِنِّيْ قَرِيْبٌ"]
N=["الله","الرَّحْمَنُ","الْقَابِضُ","الْخَالِقُ","الظَّاهِرُ"]

rd=lambda f: open(T+f+'.py',encoding='utf8').read()
def cut(s,a,b,keep_b=True):
    i=s.index(a); j=s.index(b,i); return s[:i]+s[j if keep_b else j+len(b):]
# 1 engine: without the file of the Quran
e=rd('engine')
e=cut(e,'# Bangla pronunciation of the Quran',"MARK=set(")
e=cut(e,'VOC=set()','# words whose own first letter is w')
e=e.replace('def said(l):','def sounds(l):'); assert e.count('def sounds(l):')==1
# 2 writer
w=rd('writer'); w=w[w.index("HS='"):w.index("if __name__=='__main__':")]
w=w.replace('e.said(l)','sounds(l)').replace('e.units(','units(').replace('e.tokens(','tokens(').replace('e.is_muq(','is_muq('); assert not re.search(r'\be\.',w),re.findall(r'.{20}\be\..{20}',w)
# 3 madd
m=rd('madd'); m=m[m.index('def madd(R):'):m.index("if __name__=='__main__':")]
# 4 dua
d=rd('dua'); d=d[d.index("A,I,U,SH,SK="):d.index("K=e.KT+")]
d=d.replace('w.write(','write(').replace('md.madd(','madd(').replace('w.said(','said('); assert not re.search(r'\b(md|e)\.',d)
# 5 names
n=rd('names'); n=n[n.index('def raw(ar):'):n.index('def rows():')]
n=n.replace('d.w.','').replace('d.md.','').replace('d.','')
head='''#!/usr/bin/env python3
"""
OneMate: Arabic in Bangla letters by the rules of tajweed and makhraj (one file, needs nothing else; Python 3.9 or newer).
Made on @@DATE@@ from tools/tajweed of OneMate v@@VERSION@@. The rules, with the page numbers of the books: ONEMATE_TAJWEED_RULES.md

Use
  python3 onemate_tajweed.py "ARABIC WITH ALL ITS SIGNS"        a dua, a hadith word or an ayah
  python3 onemate_tajweed.py --name "ARABIC NAME"               a name: title in the usual spelling, and how it is said
  python3 onemate_tajweed.py --file FILE                        one text on every line
  python3 onemate_tajweed.py --test                             checks the tool itself (say so if it does not end with "all right")

The Arabic must carry every sign (zabar, zer, pesh, sukun, tashdid, tanween); a word without signs cannot be read by rule.
"،" or "," marks a place to rest. An ayah may be given in the script of the Quran (with the joining alef) or in ordinary spelling; both the Arab
way (الْعَالَمِينَ، إِنَّا، فِي) and the print of Bangladesh, India and Pakistan (الْعٰلَمِيْنَ، اِنَّا، فِيْ، لِلّٰهِ، بِهٖ) are understood.
Tested with the whole Quran in all three ways of writing: the same Bangla as in the app, except some 20 words that the Quran alone writes in its own way.
In a program: from onemate_tajweed import bangla, quran, say, exact, title
"""
import re,sys

# ==== 1. From the signs to the sounds ==========================================================================================
'''
tail='''
# ==== 6. Use from the command line ============================================================================================
NAMES={'الله':('আল্লাহ','আল্ল-হ'),'الظَّاهِرُ':('আয-যাহির',None),'الْحَيُّ':('আল-হাইয়ু','আল হ়াইয়্যু'),'الْعَفُوُّ':('আল-‘আফুউ','আল ‘আফুওওয়ু'),'الْبَرُّ':('আল-বার্\\u200cর',None)}
def convert(t):
    """Any marked Arabic text: the script of the Quran (it has the joining alef) or ordinary spelling."""
    t=t.replace(',','،').strip()
    return quran(t.replace('،','\\u06DA')) if quranic(t) else say(t)
def name(ar):
    o=NAMES.get(ar,(None,None)); return o[0] or title(ar).replace(' ','-',1), o[1] or exact(ar)
TEST=@@TEST@@
NAME_TEST=@@NAMES@@
def test():
    bad=0
    for ar,bn in TEST:
        g=convert(ar)
        if g!=bn: bad+=1; print('WRONG',ar,'\\n  is   ',g,'\\n  shall',bn)
    for ar,bn in NAME_TEST:
        g=name(ar)
        if list(g)!=list(bn): bad+=1; print('WRONG',ar,g,bn)
    for t in [b for _,b in TEST]:
        if 'ং' in t or 'দ্ব' in t: bad+=1; print('a forbidden sign in',t)
    print('all right' if not bad else f'{bad} wrong',f'({len(TEST)+len(NAME_TEST)} samples)'); return bad
if __name__=='__main__':
    a=sys.argv[1:]
    if not a or a[0] in('-h','--help'): print(__doc__)
    elif a[0]=='--test': sys.exit(1 if test() else 0)
    elif a[0]=='--name':
        for x in a[1:]: t,s=name(x); print(t,'| উচ্চারণ:',s)
    elif a[0]=='--file':
        for l in open(a[1],encoding='utf8'):
            if l.strip(): print(convert(l))
    else:
        for x in a:
            print(convert(x))
            o=[] if quranic(x) else unsigned(x)
            if o: print('NOTE: a letter without a sign was read as sakin in:',' '.join(o),file=sys.stderr)
'''
body=head+e.strip()+'\n\n# ==== 2. From the sounds to Bangla letters ====================================================================================\n'+w.strip()+'\n\n# ==== 3. Length of madd by rule, where the sign of madd is not written ========================================================\n'+m.strip()+'\n\n# ==== 4. Duas and hadith in ordinary spelling =================================================================================\n'+d.strip()+'\n\n# ==== 5. Names ===============================================================================================================\n'+n.strip()+'\n'
body=body.replace('@@DATE@@',datetime.date.today().isoformat()).replace('@@VERSION@@',V)
# a word without signs cannot be read: say so, do not guess
guard='''
SIGNS=set('\\u064B\\u064C\\u064D\\u064E\\u064F\\u0650\\u0651\\u0652\\u0656\\u0657\\u0670\\u06E1\\u08F0\\u08F1\\u08F2')
QURAN=set('ٱ\\u08F0\\u08F1\\u08F2\\u06DC\\u06DF\\u06E0\\u06E2\\u06E3\\u06E4\\u06E5\\u06E6\\u06E7\\u06E8\\u06EA\\u06EC\\u06ED')     # signs that only the script of the Quran has
KNOWN=set(LET+'ٱآ\\u0653\\u0654\\u0655\\u06DD\\u06DE\\u06E9 ،,؛:.')|MARK|SIGNS|QURAN|set(STOP+SKIP)|set(OTHER)
def quranic(t):
    """Is it the script of the Quran? It has signs that ordinary spelling does not have, and a hamza that stands alone on the line of the letters."""
    return bool(set(t)&QURAN) or bool(re.search('ـ[%s]*\\u0654'%M,t))
def check(t):
    """Words that have no sign at all, and letters or signs that are not known here."""
    o=[]
    for w in re.split('[\\\\s،,؛:.]+',t):
        k=re.sub('[^ء-ي]','',w)
        if len(k)>1 and not set(w)&SIGNS and k not in OPENING: o.append(w)
    x=sorted(c for c in set(re.sub('[\\\\s0-9٠-٩۰-۹\\u200B-\\u200F\\u061C\\uFEFF«»"“”()\\\\[\\\\]]','',t)) if c not in KNOWN)
    if x: raise ValueError('not known here: '+' '.join(f'{c} (U+{ord(c):04X})' for c in x))
    return o
def unsigned(t):
    """Words of an ordinary text with a letter that has no sign; such a letter is read as if it had a sukun."""
    o=[]
    for w in adapt(t).split():
        if re.sub('[^ء-ي]','',w) in OPENING: continue
        u=[(c,m) for c,m in units(w)]
        for k,(c,m) in enumerate(u):
            n=u[k+1] if k+1<len(u) else None
            if m or c not in LET or c in 'اوىي' or n is None or SH in n[1] or (c=='ل' and k and u[k-1][0]=='ٱ') or c in 'نم': continue
            o.append(w); break
    return o
'''
a='def convert(t):'; assert tail.count(a)==1
tail=tail.replace(a,guard.strip('\n')+'\n'+a)
a="    t=t.replace(',','،').strip()\n"; assert tail.count(a)==1
tail=tail.replace(a,"    for a,b in (('\\u06E1',SK),('ی','ي'),('ک','ك')): t=t.replace(a,b)\n    t=re.sub('(?<=[\\u064B-\\u064D\\u0652])\\u06E2|\\u06E2(?=[\\u064B-\\u064D\\u0652])','',t)\n    o=check(t)\n    if o: raise ValueError('these words have no signs (zabar, zer, pesh ...), give them with their signs: '+' '.join(o))\n"+a)
tail=tail.replace("        g=convert(ar)\n        if g!=bn:","        g=convert(ar).replace('\\u200c','')\n        if g!=bn:").replace("        g=name(ar)\n","        g=[x.replace('\\u200c','') for x in name(ar)]\n").replace("    for t in [b for _,b in TEST]:","    for t in [convert(x) for x,_ in TEST]:")
m=types.ModuleType('t'); exec(compile(body+tail.replace('@@TEST@@','[]').replace('@@NAMES@@','[]'),'x','exec'),m.__dict__)
q=lambda s:s.replace('\u200c','')
X=[(x,q(m.convert(x))) for x in S]; M=[(x,[q(y) for y in m.name(x)]) for x in N]
f=lambda L:'[\n'+''.join(f'    ({x!r}, {y!r}),\n' for x,y in L)+']'
out=body+tail.replace('@@TEST@@',f(X)).replace('@@NAMES@@',f(M))
open(T+'onemate_tajweed.py','w',encoding='utf8').write(out); print('onemate_tajweed.py',len(out.encode()),'bytes',out.count('\n'),'lines')
if '-v' in sys.argv:
    for x,y in X+M: print(x,'|',y)
