# Bangla letters for what is said (engine.said), by the rules of tajweed. One sign for one Arabic letter.
import re,sys
sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e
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
    u=[c for c,_ in e.units(w)]; o=[]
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
    R=e.said(l); ws=[w for w,_ in e.tokens(l) if e.is_muq(w)]; k=0
    for x in R:
        if x[0]=='m': x[1]='\x01'+ws[k]; k+=1
    return R
def bangla(l): return write(said(l))
if __name__=='__main__':
    for a in sys.argv[1:]:
        s,f,t=map(int,(a+':').replace('-',':').split(':')[:3]) if a.count(':')==1 and '-' in a else (*map(int,a.split(':')),)*1 if False else (int(a.split(':')[0]),int(re.split('[:-]',a)[1]),int(re.split('[:-]',a)[-1]))
        for n in range(f,t+1): print(f'{s}:{n}',bangla(e.ay(s,n)).replace('\u200c',''))
