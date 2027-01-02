# Bangla pronunciation of the Quran, made by rule from the fully marked Arabic text
import os,re
HERE=os.path.dirname(os.path.abspath(__file__)); ROOT=os.path.dirname(os.path.dirname(HERE))       # the source tree of OneMate
MAIN=ROOT+'/app/src/main/'; KT=MAIN+'kotlin/com/lantechbd/onemate/'
ASSET=MAIN+'assets/quran_ar.txt'
L=[l.rstrip('\n') for l in open(ASSET,encoding='utf8') if l.strip()]
SUR=[7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]
ST=[sum(SUR[:i]) for i in range(114)]
def ay(s,a): return L[ST[s-1]+a-1]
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
VOC=set()
for _l in L:
    for _w in _l.split(): VOC.add(CLEAN(_w))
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
def said(l):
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
