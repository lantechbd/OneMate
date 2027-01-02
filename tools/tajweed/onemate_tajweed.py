#!/usr/bin/env python3
"""
OneMate: Arabic in Bangla letters by the rules of tajweed and makhraj (one file, needs nothing else; Python 3.9 or newer).
Made on 2027-01-02 from tools/tajweed of OneMate v0.1.456.1. The rules, with the page numbers of the books: ONEMATE_TAJWEED_RULES.md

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
MARK=set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u06DC\u06DF\u06E0\u06E2\u06E3\u06E4\u06E5\u06E6\u06E7\u06E8\u06EA\u06EC\u06ED\u08F0\u08F1\u08F2')
STOP='\u06D8\u06D7\u06DA'; SKIP='\u06D6\u06DB\u06DE\u06E9'
A,I,U='\u064E','\u0650','\u064F'; SH,SK='\u0651','\u0652'; DA='\u0670'
TAN={'\u064B':'a','\u08F0':'a','\u064C':'u','\u08F1':'u','\u064D':'i','\u08F2':'i'}
CON={'ب':'b','ت':'t','ث':'th','ج':'j','ح':'H','خ':'kh','د':'d','ذ':'dh','ر':'r','ز':'z','س':'s','ش':'sh','ص':'S','ض':'D','ط':'T','ظ':'Z','ع':'E','غ':'gh','ف':'f','ق':'q','ك':'k','ل':'l','م':'m','ن':'n','ه':'h','ة':'t'}
HAM='ءأإؤئ'
MUQ={'ا':'আলিফ','ل':'লা-ম','م':'মী-ম','ص':'সা-দ','ر':'রা-','ك':'কা-ফ','ه':'হা-','ي':'ইয়া-','ى':'ইয়া-','ع':'‘আঈ-ন','ط':'ত্বা-','س':'সী-ন','ح':'হা-','ق':'ক্বা-ফ','ن':'নূ-ন'}
def units(w):
    out=[]
    for c in w:
        if c in STOP or c in SKIP: continue
        if c in MARK and out: out[-1][1]+=c
        else: out.append([c,''])
    return out
def is_muq(w):
    u=units(w); return all(not set(m)&{A,I,U,SK,SH}-set() and c in MUQ for c,m in u) and not any(set(m)&set(TAN) for c,m in u)
# phones: ('c',name) ('v','a|A|i|I|u|U|e') ('n','') tanween noon ; flags in third place
_AL=re.compile('(?:[وفأ]{0,2}[بت]?ٱلله|[وف]?لله|ءالله|[وف]?ٱللهم)$')
class _Allah:
    """The word Allah (with what is written together with it) and Allahumma. Only the letters decide: "lahum" and "adallahu" with a doubled lam are other words."""
    def search(self,w): return _AL.match(''.join(c for c in CLEAN(w) if c not in MARK and c!='ـ'))
ALLAH=_Allah()
def word_phones(w):
    """Phones of one word as written. Each: [kind,value,flags]"""
    if w.startswith('\u0641\u064E\u0671\u062F\u0651\u064E\u0670\u0631'): w='\u0641\u064E\u0671\u062F\u0651\u064E\u0670\u0631\u064E\u0623\u0652\u062A\u064F\u0645\u0652'      # 2:72: the hamza stands on the r, there is no letter of its own
    u=units(w); P=[]
    def lastv(): return P[-1][1] if P and P[-1][0]=='v' else None
    def lengthen(small=False):
        if P and P[-1][0]=='v': P[-1][1]=P[-1][1].upper(); P[-1][2]='small' if small else ''
    def vowel(m):
        for k,v in ((A,'a'),(I,'i'),(U,'u')):
            if k in m: P.append(['v',v,'']); break
        for k,v in TAN.items():
            if k in m: P.append(['v',v,'']); P.append(['n','','']); 
        if ('\u06E2' in m or '\u06ED' in m) and (set(m)&{A,I,U}): P.append(['c','m','iqlab'])
    for k,(c,m) in enumerate(u):
        s=set(m); voc=s&({A,I,U}|set(TAN))
        if c=='ٱ': P.append(['w','','']); continue
        if c in HAM or ('\u0654' in s or '\u0655' in s):
            base='ʔ'; P.append(['c',base,'']); 
            if SH in s: P.append(['c',base,''])
            vowel(m)
            if DA in s: lengthen()
        elif c=='ا':
            if '\u06EC' in s: P.append(['c','ʔ','']); P.append(['v','a',''])
            elif '\u06DF' in s: pass
            elif '\u06E0' in s: P.append(['z','A',''])
            elif P and P[-1][0]=='n': pass
            elif lastv() in('a','A'): lengthen()
            elif P and P[-1][0]=='c' and P[-1][2]=='iqlab': pass
            elif not P: P.append(['c','ʔ','']); vowel(m)
            else: P.append(['?',c+m,w])
        elif c in 'يىو' or c=='ـ':
            g='w' if c=='و' else 'y'
            if c=='ـ' and not ('\u06E7' in s or '\u06E8' in s):
                if DA in s: lengthen()
                elif voc: P.append(['?',c+m,w])
            elif '\u06E8' in s: P.append(['c','n','bare'])
            elif '\u06DF' in s: pass
            elif '\u06EA' in s: pass
            elif DA in s and not voc and SH not in s: lengthen()
            elif voc or SH in s:
                P.append(['c',g,'']); 
                if SH in s: P.append(['c',g,''])
                vowel(m)
                if DA in s: lengthen()
            elif SK in s: P.append(['c',g,'sk'])
            elif P and P[-1][0]=='n': pass
            elif P and P[-1][0]=='c' and P[-1][2]=='iqlab': pass
            elif c in 'يىـ' and lastv() in('i','I'): lengthen()
            elif c=='و' and lastv() in('u','U'): lengthen()
            elif c=='ى' and lastv() in('a','A'): lengthen()
            else: P.append(['c',g,'bare'])
        elif c in CON:
            n=CON[c]
            if c=='ة': fl='ta'
            else: fl=''
            if n=='S' and '\u06DC' in s and w[:-1].find('ٱلْمُصَ')<0: n='s'
            if n=='n' and '\u06E2' in s and not voc and SH not in s: P.append(['c','m','sk']); continue
            P.append(['c',n,fl])
            if SH in s: P.append(['c',n,fl])
            if '\u06EA' in s: P.append(['v','e','']); continue
            if '\u06EC' in s: P.append(['v','a','']); continue
            vowel(m)
            if DA in s: lengthen()
            if not voc and SH not in s: P[-1][2]=(P[-1][2]+' sk').strip() if SK in s else (P[-1][2]+' bare').strip()
        else: P.append(['?',c+m,w])
        if '\u06E5' in s: lengthen(True)
        if '\u06E6' in s: lengthen(True)
        if '\u0653' in s and P and P[-1][0]=='v' and P[-1][1] in 'AIUE': P[-1][2]=(P[-1][2]+' mad').strip()
    if ALLAH.search(w):
        for k in range(len(P)-3):
            if [x[1] for x in P[k:k+4]]==['l','l','a','h']: P[k+2][1]='A'; P[k+2][2]='allah'; break
    # ya / ha written together with the next word (ya ayyuha, ha antum, haula'i): the hamza belongs to the next word, so the pull is the one between two words
    if SEP.match(CLEAN(w)):
        for x in P:
            if x[0]=='v' and x[1]=='A': x[2]=(x[2]+' sep').strip(); break
    return P
SEP=re.compile('^(?:[وفأ]\u064E)?[يه]\u064E\u0640?\u0670\u0653?(?=[\u0640ءأإؤئ])')
IMP_I=('ٱمْشُ','ٱقْضُ','ٱبْنُ','ٱمْضُ','ٱئْتُ')
def wasl_vowel(w,p,k):
    """Vowel of a joining alef when the reading starts there."""
    if re.match(r'ٱل[لّ]?|ٱل',w) and w[1]=='ل' and not re.match('ٱلْتَق|ٱلْتَف',w): return 'a'
    if any(w.startswith(x) for x in IMP_I) or re.match('ٱسْم|ٱبْن|ٱمْرَ|ٱمْرُؤ|ٱثْن',w): return 'i'
    v=[x[1].lower() for x in p[k+1:] if x[0]=='v']
    return 'u' if v and v[0]=='u' else 'i'

# ---- from the signs to what is said: joining, merging and stopping --------------------------------------------------------
CLEAN=lambda w:re.sub('['+STOP+SKIP+']','',w)
# words whose own first letter is w (they are not "and ...")
ROOT_W=re.compile('^(وعد(نا|كم|ه|ك|ها|هم|ا|وه|ت|ته|تكم|تنا|ني|تهم)?|وعيد[ي]?|ويل(ك|كم|نا|ه)?|ولي(ا|ي|ه|هم|هما|كم|نا|ك|جه|دا)?|ولد(ا|ه|ت|هم|ها|ن|ك|نهم)?|وجد(نا|ناها|ناه|ها|ك|ه|وا|تم|تموهم|ت|تها|كم)?|وجه(ك|ه|ي|ها|ت|كم|هم|ا|ه)?|وجيه(ا)?|وسع(ت|نا|ها|كم|ه)?|وكيل(ا)?|ورا(ءه|ءي|يه|يهم|ءكم|ء|ءهم|يكم|ءها|ءي)?|وقع(ت|تها)?|وازره|وصيه|وصيت(ه|كم)?|وبال|وقر(ا)?|وحده|وحيد(ا)?|ولوا|ولت|وابل|ودوا|ودت|ود|ودا|ودود|وصي(كم|نا|ناكم|ت)?|واق(ع)?|ورق(كم|ه)?|وجلت|وجله|وجلون|وزنوا|وزنوهم|وزنا|وزير(ا)?|وطرا|واحد(ا|ه)?|واسع(ا|ه|عون)?|وسطا|وسطن|وضع(ت|تها|تهن|نا|ها|ه|ته)?|وقود(ها)?|وهنوا|وهن(ا)?|وديه|واثقكم|وصيله|والد(ه|ي|يه|يك|تك|تي|اك|ات|ان|ين|هم)?|وكلنا|وكل|وصفهم|ورثوا|ورث(ه|ك)?|ليتم|وليتم|وليتموهم|واد(ي|يا)?|وارد(هم|ها|ون)?|وال|وهب(نا|ت|ن)?|وهاج(ا)?|واصب(ا)?|وفدا|وحي(ه|نا|ا)?|وجبت|وعاء|ورود|ورده|وريد|وسوس|وقب|وقت(ها)?|وقيهم|وقينا|وقيه|وقار(ا)?|وقفوا|وطا(ء|)?|وطوا|وبيلا|وتينه?|وثاق(ه)?|وصيد|وفيت|واعد(نا|ناكم|وا)?|وري|وارث(ون|ين)?|واعيه|واهيه|وجوه(كم|هم|ها)?|وسيله|وقفت|وحوش|وجود)$')
def skel(w): return re.sub('[^ء-ي]','',w.replace('ٰ','ا' ) if False else ''.join(c for c in w.replace('وَٰ','وا',1) if c not in MARK).replace('ى','ي').replace('أ','ا').replace('إ','ا').replace('ة','ه').replace('ئ','ي').replace('ؤ','و').replace('ـ',''))
TIGHT=('لَا','مَا','لَمْ','لَن')
def apart(w):
    w=CLEAN(w); w=w.replace('وَّ','وَ',1) if w.startswith('وَّ') else ('و'+w[2:] if w[1:2]==SH else w)
    if not w.startswith('و'+A): return False
    r_=w[2:]
    if not r_ or r_[0]=='ٱ' or r_.replace('\u0653','') in TIGHT or r_[:1]=='ا': return False
    k_=skel(w)
    if k_=='وجله' and SH in w: return True                          # wa jillahu ("and the great of it"), not wajilah
    if k_=='وراي' or re.match('وَ(عَد[ّ]?ْن|جَدْن)',w) or w.startswith('وَيْكَأَن'): return False
    if w=='وَلِىَ': return True
    if k_ in ('وورد','وزر','وسق','ودعك','وراي','ورد','وفي') and re.match('وَ(رَد[َ]$|زَر|سَق|دّ|دَّع|رَآى|فّ)',w): return False
    if w.startswith(('وَأَ','وَأ','وَكُل','وَسَعَ','وَهَبْ','وَلِيُ','وَعِدْهُ','وَعِظْهُ')) or (k_=='وعدهم' and SH in w): return w!='وَهَبْنَا' and w!='وَهَبْتُ'
    if r_[:1]==DA or w.startswith('وَلَٰكِن') or len(r_)<3: return False
    return not ROOT_W.match(skel(w))
NOT_AND=set(); KEEP_W=set(); AND_W=set()
STOPRE=re.compile('['+STOP+']')
def tokens(l):
    """Words of an ayah as (word, stop after it)."""
    out=[]
    for w in l.split():
        if all(c in SKIP+STOP for c in w):
            continue
        out.append((w,bool(STOPRE.search(w))))
    return out
def bare_(w): return ''.join(c for c in w if c not in MARK and c!='ـ').split('ٱ',1)[-1]
def sounds(l):
    """Items: ['c',name] ['v',v] ['|'] word space  [','] stop  ['m',text] letter names"""
    tk=tokens(l); O=[]; start=True
    for k,(w,stop) in enumerate(tk):
        last=k==len(tk)-1; stop=stop or last
        if is_muq(w):
            if O and O[-1][0]!=',': O.append(['|'])
            O.append(['m',' '.join(MUQ[c] for c,_ in units(w))]); O.append([','] if stop and not last else ['|']); start=stop
            continue
        p=[list(x) for x in word_phones(w)]
        # doubled first letter: the first half belongs to the word before; after a stop it is said once
        if len(p)>1 and p[0][0]=='c' and p[1][0]=='c' and p[0][1]==p[1][1] and 'sk' not in p[0][2] and 'bare' not in p[0][2]:
            if start: p=p[1:]
            else: p[0][2]='half'
        # joining alef
        q=[]
        for j,x in enumerate(p):
            if x[0]!='w': q.append(x); continue
            nx=p[j+1:]
            art=nx and nx[0][1]=='l' and (('sk' in nx[0][2]) or ('bare' in nx[0][2]) or (len(nx)>1 and nx[1][0]=='c' and nx[1][1]=='l')) and not re.search('ٱلْتَق|ٱلْتَف',w)
            llsun=bool(art and not ALLAH.search(w) and not re.match('ل(ذ|ا?ت|ا?ئ|ى)',bare_(w)) and len([y for y in nx[:3] if y[1]=='l'])>=2)
            if start and not q and not (O and O[-1][0]=='|'):
                v=wasl_vowel(w,p,j); q.append(['c','ʔ','']); q.append(['v',v,''])
                if nx and nx[0][1]=='ʔ' and 'sk' in nx[0][2]: q[-1][1]=v.upper(); p[j+1]=['x','','']
                q.append(['art' if art else 'x','startsun' if llsun else 'start',''])
            else: q.append(['art' if art else 'j','sun' if llsun else '',''])
        p=[x for x in q if x[0]!='x']
        # li + al : "lil" stands before the word like an article
        m_=re.match('(w a |f a )?(l )?l i l ',' '.join(x[1] for x in p)+' ')
        if m_:
            for j,x in enumerate(p):
                if x[0]=='c' and x[1]=='l' and ('sk' in x[2]) : p.insert(j,['art','in','']); break
                if x[0]=='c' and x[1]=='l' and 'bare' in x[2]: p.insert(j,['art','in','']); break
        # wa + a letter without a vowel (walyattaqi) stays one word
        two=1 if len(p)>3 and p[0][2]=='half' else 0                    # a doubled waw ("... wa in"): the same
        if p[two][1]=='w' and len(p)>2+two and p[1+two][:2]==['v','a'] and apart(w) and not (len(p)>3+two and p[2+two][0]=='c' and p[3+two][0]=='c'): p.insert(2+two,['sp','',''])
        # a word that begins with a letter without a vowel (ashabu l-aykah) leans on the word before it, like an article
        for z in (0,3):
            if len(p)>z+2 and p[z][0]=='c' and p[z][1]=='l' and 'sk' in p[z][2] and p[z+1][1]=='ʔ' and w.replace('وَأَصْحَٰبُ','').startswith('لْ') and not start: p.insert(z,['art','','']); break
        if not start and len(p)>2 and p[0][:2]==['c','l'] and 'sk' in p[0][2] and p[1][0]=='c' and p[1][1]!='ʔ': p.insert(0,['art','',''])   # thumma l-yaqta'
        if stop:
            # the end of the reading: short vowel and tanween noon fall away
            while p and p[-1][0]=='z':
                p.pop()
                if p and p[-1][0]=='v': p[-1][1]='A'
            if p[-1][0]=='c' and p[-1][2]=='iqlab': p[-1]=['n','','']   # tanween before b: at a stop it is like any tanween
            if p[-1][0]=='n':
                p.pop()
                if p[-1][1]=='a' and not ('ta' in p[-2][2]): p[-1][1]='A'
                else: p.pop()
            elif p[-1][0]=='v' and (p[-1][1] in 'aiu' or 'small' in p[-1][2]): p.pop()
            if p and p[-1][0]=='v': p[-1][2]=p[-1][2].replace('mad','').strip()
            if p and p[-1][0]=='c' and 'ta' in p[-1][2]: p[-1][1]='h'
            if p and p[-1][0]=='c': p[-1][2]='end'
            if len(p)>1 and p[-1][0]=='c' and p[-2][0]=='c' and p[-1][1]==p[-2][1]:
                p.pop(-2)
                if p[-1][1] not in 'yw': p[-1][2]='end two'
            # iyy -> ī, uww -> ū, huw -> hū at a stop
            if len(p)>1 and p[-2][0]=='v' and p[-1][0]=='c' and ((p[-1][1]=='y' and p[-2][1] in 'iI') or (p[-1][1]=='w' and p[-2][1] in 'uU')): p.pop(); p[-1][1]=p[-1][1].upper(); p[-1][2]=''
        else:
            p=[x if x[0]!='z' else ['x','',''] for x in p]; p=[x for x in p if x[0]!='x']
        O+=p
        # sakta: the four places where the voice rests without a new breath (18:1, 36:52, 75:27, 83:14); in 69:28 the ayah ends anyway
        if CLEAN(w).endswith('\u06DC') and not CLEAN(w).endswith('ه\u0652\u06DC'): O.append(['note','সাকতা']); O.append(['|']); start=stop; continue
        if CLEAN(w).startswith('تَأْمَ') and SH in w: O.append(['note','ইশমাম'])       # 12:11: the lips are rounded in the nasal sound
        O.append([','] if stop and not last else ['|']); start=stop
    while O and O[-1][0] in '|,': O.pop()
    # shorten a long vowel before a joining alef; tanween before it is said with "ni"
    R=[]
    for x in O:
        if x[0] in('j','art') and x[1] not in('start','startsun','in'):
            i=len(R)-1
            while i>=0 and R[i][0]=='|': i-=1
            if i>=0 and R[i][0]=='v': R[i][1]=R[i][1].lower(); R[i][2]=''
            elif i>=0 and R[i][0]=='n': R[i]=['c','n','']; R.insert(i+1,['v','i',''])
            elif i>=0 and R[i][0]=='c' and R[i][2]=='iqlab': R[i]=['c','n','']; R.insert(i+1,['v','i',''])
        R.append(x)
    # the lam of Allah is thick after zabar or pesh (and at the start of the reading), thin after zer
    for i,x in enumerate(R):
        if x[0]=='v' and x[2]=='allah':
            j=i-3
            while j>=0 and R[j][0]!='v': j-=1
            x[2]='allah thin' if j>=0 and R[j][1] in 'iI' else 'allah thick'
    return R

# ==== 2. From the sounds to Bangla letters ====================================================================================
HS='্\u200c'; X='\uE000'; AR='\uE001'   # AR: after the article at the start of the reading
CB=dict(b='ব',t='ত',th='ছ',j='জ',H='হ়',kh='খ',d='দ',dh='য',r='র',z='জ়',s='স',sh='শ',S='স়',D='য্ব',T='ত্ব',Z='জ্ব',gh='গ',f='ফ',q='ক্ব',k='ক',l='ল',m='ম',n='ন',h='হ')
HEAVY=('kh','S','D','T','Z','gh','q','r'); QAL=('q','T','b','j','d')
IKHFA={'t','th','j','d','dh','z','s','sh','S','D','T','Z','f','q','k'}
SIGN=dict(a='া',A='া',i='ি',I='ী',u='ু',U='ূ',e='ে',E='ে'); FREE=dict(a='আ',A='আ',i='ই',I='ঈ',u='উ',U='ঊ',e='এ',E='এ')
WV=dict(a='ওয়া',A='ওয়া',i='ওয়ি',I='ওয়ী',u='ওয়ু',U='ওয়ূ'); YV=dict(a='য়া',A='য়া',i='য়ি',I='য়ী',u='য়ু',U='য়ূ'); YS=dict(a='ইয়া',A='ইয়া',i='ইয়ি',I='ইয়ী',u='ইউ',U='ইয়ূ'); YY=dict(a='য়্যা',A='য়্যা',i='য়্যি',I='য়্যী',u='য়্যু',U='য়্যূ')
TWICE=dict(b='ব্ব',t='ত্ত',j='জ্জ',d='দ্দ',k='ক্ক',l='ল্ল',m='ম্ম',n='ন্ন',s='স্‌স')
def half(c): return {'D':'য','T':'ত','Z':'জ','q':'ক'}.get(c,CB.get(c))
# the names of the letters that open some surahs: (name, alifs, its last letter); four alifs where the name has three letters, one where it has two
NAME={'ا':('আলিফ',0),'ل':('লা',4,'ম'),'م':('মী',4,'ম'),'ص':('স়',4,'দ্'),'ر':('র',1,''),'ك':('কা',4,'ফ'),'ه':('হা',1,''),'ي':('ইয়া',1,''),'ى':('ইয়া',1,''),'ع':('‘আঈ',4,'ন'),'ط':('ত্ব',1,''),'س':('সী',4,'ন'),'ح':('হ়া',1,''),'ق':('ক্ব',4,'ফ'),'ن':('নূ',4,'ন')}
FIRST={'س':'s','ص':'S','ق':'q','ك':'k','ط':'T'}
def letters(w,nextc=None):
    u=[c for c,_ in units(w)]; o=[]
    for i,c in enumerate(u):
        n=NAME[c]
        if len(n)==2: o.append(n[0]); continue
        last=n[2]; follow=FIRST.get(u[i+1]) if i+1<len(u) else nextc; nose=last=='ন' and follow in IKHFA and c!='ن'
        if last=='ন' and i+1<len(u) and u[i+1]=='م': last='ম'
        o.append(n[0]+('ঁ' if nose else '')+'-'*n[1]+last)
    return ' '.join(o)
HV='(?:ক্ব|ত্ব|য্ব|স়|জ্ব|খ|গ|র)'
CONS='(?:ক্ব|ত্ব|য্ব|স়|জ্ব|হ়|জ়|[কখগজতদনফবমযরলশসহছ])'
VS='[ািীুূে'+X+']'
# nouns that begin with a thick letter and ay / aw: after "li", "bi", "a" ... they are written as they stand alone (ক্বওম, গইর)
NOUN=re.compile('ক্বও[মল]|গই(?:র|জ্ব|ব|ছ)|খই[রল]|খওফ|স়ওত|রওহ়|রইব|ত্বইর')
PART=re.compile('(?:^|[ ,])(?:আ?ওয়া|আ?ফা|আ)?(?:লি|বি|কা|লা|সা)?$')
def settle(s):
    """
    The short fatha of the eight heavy letters. At the beginning of a word, after a letter without a vowel and after a dash: no sign of aa
    (রহ়মা-ন, আখ্রজাত, আখবা-রহা-). Inside a word it stays where the reader could lose the vowel: before a hamza or ain (ওয়াম্রাআতুহূ),
    before ay and aw (লিয়ুরাও, ক্বুরাইশ), before one more syllable and in the last one (বারাকা-ত, খলাক্বা, ওয়াক্বাব্), but not before a doubled letter
    or a letter without a vowel in the middle (মুস়ল্লীন). Tanween always has it (কাছীরাঁন; see write).
    """
    def one(m):
        a=m.start(); b=s[:a]; z=s[m.end():]
        word=(b=='' or b[-1] in ' ,('+AR)
        first=word or b[-1] in '‘’-\u200cংঁ'
        if z=='' or z[0] in ' ,': return m.group(1)+'া'
        if z[0] in 'ংঁ': return m.group(1)
        if z[0] in 'আঈউঊএ‘’': return m.group(1)+('' if word else 'া')
        if re.match('ওয়|ইউ|ইয়ূ|য়',z): shut=False
        elif z[0] in 'ইও': return m.group(1)+('' if first or (NOUN.match(s[a:].replace(X,'')) and PART.search(b)) else 'া')
        else:
            c=re.match(CONS,z); r=z[c.end():]
            if r=='' or r[0] in ' ,' or r in('্',) or r[:2] in('্ ','্,'): return m.group(1)+('া' if c.group()=='হ' or not first else '')
            if r[:1]=='্': return m.group(1)
            shut=False
        return m.group(1) if first else m.group(1)+'া'
    return re.sub('('+HV+')'+X,one,s)
def write(R,raw=False):
    N=len(R); out=''
    def nxt(i):
        j=i+1
        while j<N and R[j][0] in('|','art','j','sp'): j+=1
        return R[j] if j<N and R[j][0]!=',' else None
    def gap(i): return i+1>=N or R[i+1][0] in('|',',','sp','note')
    def tan(j): return j<N and (R[j][0]=='n' or (R[j][0]=='c' and R[j][2]=='iqlab'))      # a tanween stands at j
    def space():
        nonlocal out
        if out and not out.endswith(' '): out+=' '
    def tail(i):
        """How long the long vowel at i is: one dash for one alif. 1; 3 when the hamza is in the next word; 4 when it is in the same word, or a letter without a vowel follows."""
        v,fl=R[i][1],R[i][2]
        if v not in 'AIUE': return ''
        n=1 if 'mad' not in fl else 3
        if n==3 and i+1<N and R[i+1][0]=='c':
            k=R[i+2] if i+2<N else None
            if R[i+1][1]=='ʔ': n=3 if 'sep' in fl else 4
            elif 'sk' in R[i+1][2] or 'end' in R[i+1][2] or 'bare' in R[i+1][2] or (k and k[0]=='c' and k[1]==R[i+1][1]): n=4
        return '-'*n if v in 'AE' else ('' if n==1 else '-'*n)
    i=0; pv=None; was=''
    while i<N:
        k,*r=R[i]
        if k!='c' and k!='v': was=''
        if k=='m':
            x=nxt(i); out+=r[0] if isinstance(r[0],str) and not r[0].startswith('\x01') else letters(r[0][1:],x[1] if x and x[0]=='c' else None); pv=None
        elif k=='|':
            if i+1<N and R[i+1][0] in('j','art') and R[i+1][1] in('','sun'): pass
            elif i+1<N and R[i+1][0]=='c' and R[i+1][2]=='half': pass
            else: space(); pv=None
        elif k==',': out=out.rstrip()+', '; pv=None
        elif k=='note': out=out.rstrip()+' ('+r[0]+') '; pv=None
        elif k=='j': pass
        elif k=='sp': space(); pv=None
        elif k=='art':
            a=R[i+1]; b=R[i+2] if i+2<N else None
            if r[0] in('sun','startsun'):
                i+=3 if 'bare' in a[2] else 2
                out+='ল'; space(); pv=None; continue
            if a[1]=='l' and 'sk' in a[2]: out+='ল'; (None if r[0]=='start' else space()); out+=AR if r[0]=='start' else ''; i+=1; pv=None
            elif b and b[0]=='c' and b[1]=='l' and a[1]=='l':
                if 'bare' in a[2] and i+3<N and R[i+3][0]=='c' and R[i+3][1]=='l': i+=1
            else: i+=1; out+=half(b[1]); space(); i+=1; pv=None
        elif k=='n':
            x=nxt(i)
            if x and x[0]=='c':
                if x[1]=='y': out+='ইঁ' if not out.endswith('ি') else 'ঁ'
                elif x[1]=='w': out+='ওঁ'
                elif x[1] in 'lrmn' and x[2]=='half': pass
                elif x[1] in IKHFA: out+='ঁন'+('' if gap(i) else HS)      # hidden in the nose: never the sign of ng
                else: out+='ন'+('' if gap(i) else HS)
            else: out+='ন'
            pv=None
        elif k=='c':
            c,fl=r[0],r[1]; x=R[i+1] if i+1<N else None; v=x[1] if x and x[0]=='v' else None
            if fl=='half':
                out+=('ন' if c=='n' else 'ই' if c=='y' else 'ও' if c=='w' else '’' if c=='ʔ' else '‘' if c=='E' else half(c)); space(); pv=None; i+=1; continue
            nc=nxt(i)
            if c in 'yw' and not v and nc and nc[0]=='c' and nc[1]==c and (nc[2]=='half' or (i+2<N and R[i+1][0]=='c' and R[i+2][0]=='c' and R[i+2][1]==c)): i+=1; continue      # aw + wa: said as one doubled letter, without the nose
            if ('bare' in fl or (c=='n' and 'sk' in fl and nc and nc[0]=='c' and nc[1] in IKHFA)) and nc and nc[0]=='c' and not v and c not in 'yw':
                twin=i+2<N and R[i+1][0]=='c' and R[i+2][0]=='c' and R[i+1][1]==R[i+2][1]
                if c=='n':
                    if nc[2]=='half' or (not gap(i) and twin): i+=1; continue
                    if nc[1]=='y': out+='ইঁ' if pv!='i' else 'ঁ'; pv=None; i+=1; continue
                    if nc[1]=='w': out+='ওঁ'; pv=None; i+=1; continue
                    if nc[1] in IKHFA: out+='ঁন'+('' if gap(i) else HS); pv=None; i+=1; continue
                elif nc[2]=='half' or twin: i+=1; continue
            dbl=x and x[0]=='c' and x[1]==c and 'sk' not in fl and 'bare' not in fl and fl!='iqlab'
            if dbl:
                y=R[i+2] if i+2<N else None; v=y[1] if y and y[0]=='v' else None; t=tail(i+2) if v else ''
                if c=='y': s=YY[v]; out+=('ই'+s) if pv!='i' else s
                elif c=='w': out+='ও'+WV[v]
                elif c=='E': out+='‘‘'+FREE[v]
                elif c=='ʔ': out+='’’'+FREE[v]
                else: out+=(TWICE.get(c) or half(c)+HS+CB[c])+(((SIGN['a'] if tan(i+3) else X) if v=='a' and c in HEAVY else '' if v=='A' and (c in HEAVY or 'thick' in y[2]) else SIGN[v]) if v else '')
                out+=t; pv=v if v else None; i+=3 if v else 2; continue
            if v:
                t=tail(i+1)
                if c=='ʔ':
                    s=FREE[v]
                    if (v in 'iI' and pv in('a','u') and out and out[-1] not in ' ,') or out[-1:] in('ই','ও'): s='’'+s
                elif c=='E': s='‘'+FREE[v]
                elif c=='w': s=WV[v]
                elif c=='y': s=YS[v] if was=='ʔi' else YV[v] if out[-1:] in('‘','’') else YS[v] if pv is None or (pv in 'aA' and v in 'uU') else YV[v]
                elif v=='a' and c in HEAVY: s=CB[c]+(SIGN['a'] if tan(i+2) else X)
                elif v=='A' and c in HEAVY: s=CB[c]                # a thick letter with a long alif: no sign of aa, the dash alone
                else: s=CB[c]+SIGN[v]
                out+=s+t; pv=v; was=c+v; i+=2; continue
            if c=='y': out+='ই'
            elif c=='w': out+='ও'
            elif c=='ʔ': out+='’'
            elif c=='E': out+='‘'
            elif fl=='end two': out+=(TWICE.get(c) or half(c)+HS+CB[c])+'্'
            else: out+=CB[c]+(('্' if c in QAL else '') if gap(i) else HS)
            pv=None
        i+=1
    out=re.sub(' +',' ',out).strip()
    return out if raw else settle(out).replace(AR,'')
# the names of the opening letters are written here, not in the engine
def said(l):
    R=sounds(l); ws=[w for w,_ in tokens(l) if is_muq(w)]; k=0
    for x in R:
        if x[0]=='m': x[1]='\x01'+ws[k]; k+=1
    return R
def bangla(l): return write(said(l))

# ==== 3. Length of madd by rule, where the sign of madd is not written ========================================================
def madd(R):
    N=len(R)
    for i,x in enumerate(R):
        if x[0]!='v' or x[1] not in 'AIUE' or 'mad' in x[2]: continue
        j=i+1; cross=False; comma=False
        while j<N and R[j][0] in('|',',','art','j','sp'):
            if R[j][0]==',': comma=True
            if R[j][0]=='|': cross=True
            j+=1
        if j>=N or comma: continue
        y=R[j]
        if y[0]!='c': continue
        if y[1]=='ʔ': x[2]=(x[2]+' mad').strip(); continue
        if not cross and y[0]=='c':
            z=R[j+1] if j+1<N else None
            if 'end two' in y[2] or (z and z[0]=='c' and z[1]==y[1]) or ('sk' in y[2]): x[2]=(x[2]+' mad').strip()
    return R

# ==== 4. Duas and hadith in ordinary spelling =================================================================================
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
def say(t): return write(madd(merge(said(adapt(rest(t))))))
def quran(t):
    t=t.replace('\u0622','ا\u0653')       # alif with its madda typed as one sign
    return write(madd(said(re.sub(r'([\u06D6-\u06DB]*) *\u06DD *','\u06DA ',t))))

# ==== 5. Names ===============================================================================================================
def raw(ar): return write(madd(merge(said(adapt(rest(ar))))),raw=True)
def exact(ar):
    """How the name is said when it stands alone, with every sign; the article stands apart."""
    return settle(raw(ar).replace(AR,' '))
def title(ar):
    """The same name in the usual Bangla spelling of names: no signs for length, no dots; a heavy letter at the beginning has no aa."""
    x=re.sub('('+HV+')-',r'\1া',raw(ar).replace(AR,' '))        # the usual spelling keeps the aa of a long thick letter
    x=re.sub('(^| )('+HV+')'+X,r'\1\2',x).replace(X,'া')
    x=x.replace('ক্\u200cক্ব','ক্ক্ব').replace('্\u200c','').replace('-','').replace('হ়','হ').replace('স়','স').replace('জ়','য').replace('জ্ব','য').replace('য্ব','য').replace('ঁন','ন')
    x=re.sub('([ক-হ]্?ব?)্$',r'\1',x)
    return x

# ==== 6. Use from the command line ============================================================================================
NAMES={'الله':('আল্লাহ','আল্ল-হ'),'الظَّاهِرُ':('আয-যাহির',None),'الْحَيُّ':('আল-হাইয়ু','আল হ়াইয়্যু'),'الْعَفُوُّ':('আল-‘আফুউ','আল ‘আফুওওয়ু'),'الْبَرُّ':('আল-বার্\u200cর',None)}
SIGNS=set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0656\u0657\u0670\u06E1\u08F0\u08F1\u08F2')
QURAN=set('ٱ\u08F0\u08F1\u08F2\u06DC\u06DF\u06E0\u06E2\u06E3\u06E4\u06E5\u06E6\u06E7\u06E8\u06EA\u06EC\u06ED')     # signs that only the script of the Quran has
KNOWN=set(LET+'ٱآ\u0653\u0654\u0655\u06DD\u06DE\u06E9 ،,؛:.')|MARK|SIGNS|QURAN|set(STOP+SKIP)|set(OTHER)
def quranic(t):
    """Is it the script of the Quran? It has signs that ordinary spelling does not have, and a hamza that stands alone on the line of the letters."""
    return bool(set(t)&QURAN) or bool(re.search('ـ[%s]*\u0654'%M,t))
def check(t):
    """Words that have no sign at all, and letters or signs that are not known here."""
    o=[]
    for w in re.split('[\\s،,؛:.]+',t):
        k=re.sub('[^ء-ي]','',w)
        if len(k)>1 and not set(w)&SIGNS and k not in OPENING: o.append(w)
    x=sorted(c for c in set(re.sub('[\\s0-9٠-٩۰-۹\u200B-\u200F\u061C\uFEFF«»"“”()\\[\\]]','',t)) if c not in KNOWN)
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
def convert(t):
    """Any marked Arabic text: the script of the Quran (it has the joining alef) or ordinary spelling."""
    for a,b in (('\u06E1',SK),('ی','ي'),('ک','ك')): t=t.replace(a,b)
    t=re.sub('(?<=[\u064B-\u064D\u0652])\u06E2|\u06E2(?=[\u064B-\u064D\u0652])','',t)
    o=check(t)
    if o: raise ValueError('these words have no signs (zabar, zer, pesh ...), give them with their signs: '+' '.join(o))
    t=t.replace(',','،').strip()
    return quran(t.replace('،','\u06DA')) if quranic(t) else say(t)
def name(ar):
    o=NAMES.get(ar,(None,None)); return o[0] or title(ar).replace(' ','-',1), o[1] or exact(ar)
TEST=[
    ('بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ', 'বিস্মিল্লা-হির রহ়্মা-নির রহ়ীম'),
    ('الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ', 'আলহ়াম্দু লিল্লা-হি রব্বিল ‘আ-লামীন'),
    ('غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ', 'গইরিল মাগ্য্বূবি ‘আলাইহিম ওয়ালায য্ব----ল্লীন'),
    ('قُلْ هُوَ اللَّهُ أَحَدٌ', 'ক্বুল হুওয়াল্ল-হু আহ়াদ্'),
    ('لَمْ يَلِدْ وَلَمْ يُولَدْ', 'লাম ইয়ালিদ্ ওয়ালাম ইয়ূলাদ্'),
    ('مِنْ شَرِّ مَا خَلَقَ', 'মিঁন শার্রি মা- খলাক্ব্'),
    ('إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ', 'ইন্না--- আ‘ত্বইনা-কাল কাওছার'),
    ('إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ', 'ইযা- জা----আ নাস়্রুল্ল-হি ওয়াল ফাত্হ়'),
    ('فَمَنْ يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُ', 'ফামাইঁ ইয়া‘মাল মিছ্ক্ব-লা যার্রতিন খইরাইঁ ইয়ারাহ'),
    ('اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ', 'আল্ল-হুম্মা স়ল্লি ‘আলা- মুহ়াম্মাদ্'),
    ('سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ', 'সুব্হ়া-নাল্ল-হি ওয়া বিহ়াম্দিহ, সুব্হ়া-নাল্ল-হিল ‘আজ্বীম'),
    ('لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ', 'লা- হ়াওলা ওয়ালা- ক্বুওওয়াতা ইল্লা- বিল্লা-হ'),
    ('أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ', 'আশ্হাদু আল লা--- ইলা-হা ইল্লাল্ল-হ'),
    ('أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ', 'আ‘ঊযু বিকা মিন ‘আযা-বিঁন ফিন না-র'),
    ('أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ', 'আ‘ঊযু বিল্লা-হি মিনাশ শাইত্ব-নির রজীম'),
    ('أَنْتَ الَّذِي وَعَدْتَهُ', 'আঁন্তাল্লাযী ওয়া‘আত্তাহ'),
    ('ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُۚ لَا تَأْخُذُهُۥ سِنَةࣱ وَلَا نَوْمࣱ', 'আল্ল-হু লা--- ইলা-হা ইল্লা- হুওয়াল হ়াইয়্যুল ক্বইয়্যূম, লা- তা’খুযুহূ সিনাতুওঁ ওয়ালা- নাওম'),
    ('ٱلَّذِينَ يُنفِقُونَ أَمْوَٰلَهُم', 'আল্লাযীনা ইউঁন্ফিক্বূনা আম্ওয়া-লাহুম'),
    ('مِنۢ بَعْدِ مَا جَآءَتْهُمُ ٱلْبَيِّنَةُ', 'মিম বা‘দি মা- জা----আত্হুমুল বাইয়্যিনাহ'),
    ('وَقِيلَ مَنْۜ رَاقࣲ', 'ওয়া ক্বীলা মান (সাকতা) র-ক্ব্'),
    ('الٓمٓ', 'আলিফ লা----ম মী----ম'),
    ('كٓهيعٓصٓ', 'কা----ফ হা- ইয়া- ‘আঈঁ----ন স়----দ্'),
    ('فَوَيْلࣱ لِّلْمُصَلِّينَ', 'ফাওয়াইলুল লিল মুস়ল্লীন'),
    ('خَيْرٌ ٱطْمَأَنَّ بِهِۦ', 'খইরুনিত্ব্মাআন্না বিহ'),
    ('وَامْرَأَتُهُ حَمَّالَةَ الْحَطَبِ', 'ওয়াম্রাআতুহূ হ়াম্মা-লাতাল হ়াত্বাব্'),
    ('لِإِيلَافِ قُرَيْشٍ', 'লিঈলা-ফি ক্বুরাইশ'),
    ('وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ', 'ওয়া মিঁন শার্রি গ-সিক্বিন ইযা- ওয়াক্বাব্'),
    ('سَيَصْلَى نَارًا ذَاتَ لَهَبٍ', 'সায়াস়্লা- না-রাঁন যা-তা লাহাব্'),
    ('اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ', 'ইক্ব্রা’ বিস্মি রব্বিকাল্লাযী খলাক্ব্'),
    ('سَمِعْنَا وَأَطَعْنَا غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ', 'সামি‘না- ওয়া আত্বা‘না- গুফ্র-নাকা রব্বানা- ওয়া ইলাইকাল মাস়ীর'),
    ('السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ', 'আস সালা-মু ‘আলাইকুম ওয়া রহ়্মাতুল্ল-হি ওয়া বারাকা-তুহ'),
    ('إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ', 'ইন্না- লিল্লা-হি ওয়া ইন্না--- ইলাইহি র-জি‘ঊন'),
    ('مَا شَاءَ اللَّهُ', 'মা- শা----আল্ল-হ'),
    ('حَيَّ عَلَى الْفَلَاحِ', 'হ়াইয়্যা ‘আলাল ফালা-হ়'),
    ('صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ', 'স়ল্লাল্ল-হু ‘আলাইহি ওয়া সাল্লাম'),
    ('وَالَّذِي نَفْسِي بِيَدِهِ', 'ওয়াল্লাযী নাফ্সী বিয়াদিহ'),
    ('إِنَّمَا يَتَذَكَّرُ أُولُو الْأَلْبَابِ', 'ইন্নামা- ইয়াতাযাক্কারু উলুল আল্বা-ব্'),
    ('تَاللَّهِ لَقَدْ آثَرَكَ اللَّهُ عَلَيْنَا', 'তাল্ল-হি লাক্বাদ্ আ-ছারাকাল্ল-হু ‘আলাইনা-'),
    ('فَاتَّقُوا اللَّهَ', 'ফাত্তাক্বুল্ল-হ'),
    ('اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ', 'আল্ল-হুম্মাগ্ফির লী যাম্বী কুল্লাহ, দিক্ক্বহূ ওয়া জিল্লাহ'),
    ('لَا يَكْرَهُ الْمَوْتَ', 'লা- ইয়াক্রহুল মাওত'),
    ('أَفَبِالْبَاطِلِ يُؤْمِنُونَ', 'আফাবিল বা-ত্বিলি ইউ’মিনূন'),
    ('أُولَئِكَ عَلَى هُدًى مِنْ رَبِّهِمْ', 'উলা----ইকা ‘আলা- হুদাম মির রব্বিহিম'),
    ('فَوَٰكِهُ وَهُم مُّكْرَمُونَ', 'ফাওয়া-কিহু ওয়া হুম মুক্রমূন'),
    ('وَهُمْ يُسْـَٔلُونَ', 'ওয়া হুম ইউস্আলূন'),
    ('بِسْمِ اللهِ الرَّحْمٰنِ الرَّحِيْمِ', 'বিস্মিল্লা-হির রহ়্মা-নির রহ়ীম'),
    ('اَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ', 'আলহ়াম্দু লিল্লা-হি রব্বিল ‘আ-লামীন'),
    ('اَشْهَدُ اَنْ لَّآ اِلٰهَ اِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيْكَ لَهٗ', 'আশ্হাদু আল লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্দাহূ লা- শারীকা লাহ'),
    ('رَبَّنَآ اٰتِنَا فِي الدُّنْيَا حَسَنَةً وَّفِي الْاٰخِرَةِ حَسَنَةً وَّقِنَا عَذَابَ النَّارِ', 'রব্বানা--- আ-তিনা- ফিদ দুন্ইয়া- হ়াসানাতাওঁ ওয়া ফিল আ-খিরাতি হ়াসানাতাওঁ ওয়া ক্বিনা- ‘আযা-বান না-র'),
    ('وَالصَّلٰوةُ وَالسَّلَامُ عَلٰى رَسُوْلِ اللّٰهِ', 'ওয়াস় স়লা-তু ওয়াস সালা-মু ‘আলা- রসূলিল্লা-হ'),
    ('اِنَّ اللّٰهَ سَمِيْعٌۢ بَصِيْرٌ', 'ইন্নাল্ল-হা সামী‘উম বাস়ীর'),
    ('اُولٰٓئِكَ عَلٰى هُدًى مِّنْ رَّبِّهِمْ', 'উলা----ইকা ‘আলা- হুদাম মির রব্বিহিম'),
    ('جَآءَ الْحَقُّ وَزَهَقَ الْبَاطِلُ', 'জা----আল হ়াক্ক্বু ওয়া জ়াহাক্বাল বা-ত্বিল'),
    ('يٰٓاَيُّهَا الَّذِيْنَ اٰمَنُوْا', 'ইয়া---আইয়্যুহাল্লাযীনা আ-মানূ'),
    ('وَاِذَا سَاَلَكَ عِبَادِيْ عَنِّيْ فَاِنِّيْ قَرِيْبٌ', 'ওয়া ইযা- সাআলাকা ‘ইবা-দী ‘আন্নী ফা’ইন্নী ক্বরীব্'),
]
NAME_TEST=[
    ('الله', ['আল্লাহ', 'আল্ল-হ']),
    ('الرَّحْمَنُ', ['আর-রহমান', 'আর রহ়্মা-ন']),
    ('الْقَابِضُ', ['আল-ক্বাবিয', 'আল ক্ব-বিয্ব']),
    ('الْخَالِقُ', ['আল-খালিক্ব', 'আল খ-লিক্ব্']),
    ('الظَّاهِرُ', ['আয-যাহির', 'আজ জ্ব-হির']),
]
def test():
    bad=0
    for ar,bn in TEST:
        g=convert(ar).replace('\u200c','')
        if g!=bn: bad+=1; print('WRONG',ar,'\n  is   ',g,'\n  shall',bn)
    for ar,bn in NAME_TEST:
        g=[x.replace('\u200c','') for x in name(ar)]
        if list(g)!=list(bn): bad+=1; print('WRONG',ar,g,bn)
    for t in [convert(x) for x,_ in TEST]:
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
