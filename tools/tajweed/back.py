# Reads the Bangla back into sounds and compares them with the sounds it was made from: no sign may be read in two ways
import sys,re,collections; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w
INV={v:k for k,v in w.CB.items()}
def truth(R):
    """The sounds as a list: consonants, vowels (capital = long), N hidden noon, Y W nasal glides; '_' a gap in the print does not count."""
    o=[]; N=len(R); i=0
    def nxt(i):
        j=i+1
        while j<N and R[j][0] in('|','art','j','sp'): j+=1
        return R[j] if j<N and R[j][0]!=',' else None
    while i<N:
        x=R[i]; k=x[0]
        if k=='m': o.append('#')
        elif k=='art':
            a=R[i+1]; b=R[i+2]
            if x[1] in('sun','startsun'):
                i+=3 if 'bare' in a[2] else 2; o.append('l'); continue
            if a[1]=='l' and 'sk' in a[2]: o.append('l'); i+=1
            elif b[0]=='c' and b[1]=='l' and a[1]=='l':
                if 'bare' in a[2] and R[i+3][0]=='c' and R[i+3][1]=='l': i+=1
            else: i+=1
        elif k=='n':
            y=nxt(i)
            if y and y[0]=='c' and y[1]=='y': o.append('Y')
            elif y and y[0]=='c' and y[1]=='w': o.append('W')
            elif y and y[0]=='c' and y[2]=='half' and y[1] in 'lrmn': pass
            elif y and y[0]=='c' and y[1] in w.IKHFA: o.append('N')
            else: o.append('n')
        elif k=='v': o.append(x[1])
        elif k=='c':
            y=nxt(i); v=i+1<N and R[i+1][0]=='v'
            if 'bare' in x[2] and y and y[0]=='c' and not v and x[1] not in 'yw':
                twin=i+2<N and R[i+1][0]=='c' and R[i+2][0]=='c' and R[i+1][1]==R[i+2][1]
                if y[2]=='half' or twin: i+=1; continue
                if x[1]=='n':
                    o.append('Y' if y[1]=='y' else 'W' if y[1]=='w' else 'N' if y[1] in w.IKHFA else 'n'); i+=1; continue
            if x[1] in 'yw' and not v and y and y[0]=='c' and y[1]==x[1] and (y[2]=='half' or (i+2<N and R[i+1][0]=='c' and R[i+2][0]=='c' and R[i+2][1]==x[1])): i+=1; continue
            o.append(x[1]); 
            if x[2]=='end two': o.append(x[1])
        i+=1
    return o
CC=sorted(INV,key=len,reverse=True)
VO={'া':'a','ি':'i','ী':'I','ু':'u','ূ':'U','ে':'e'}; FR={'আ':'a','ই':'i','ঈ':'I','উ':'u','ঊ':'U','এ':'e'}
def twins(o):
    P={'k':'q','t':'T','dh':'D','j':'Z'}; r=[]
    for i,x in enumerate(o): r.append(P[x] if x in P and i+1<len(o) and o[i+1]==P[x] else x)
    return r
def read(b):
    o=[]
    for wd in re.findall('[^ ,]+|,',re.sub(r' \([^)]*\)','',b)):
        if wd==',': o.append(','); continue
        i=0; n=len(wd); start=True; open_=False   # open_: the last sound was a vowel
        if re.fullmatch('((আলিফ|লা----ম|মী----ম|স়----দ্|র-|কা----ফ|হা-|ইয়া-|‘আঈঁ?----ন|ত্ব-|সীঁ?----[নম]|হ়া-|ক্ব----ফ|নূ----ন))',wd) and '----' in wd or wd in('আলিফ','র-','হা-','ইয়া-','ত্ব-','হ়া-'):
            o.append('#?'+wd); continue
        while i<n:
            c=wd[i]; r=wd[i:]
            if c=='-':
                while i<n and wd[i]=='-': i+=1
                if o[-1]=='a': o[-1]='A'
                elif o[-1]=='e': o[-1]='E'
                elif o[-1]=='l': o.append('A')        # the thick lam of Allah
                start='long'; open_=False; continue
            if r.startswith('ইঁ') and not r.startswith('ইঁন'):
                if start is True: o+=['ʔ','i']
                o.append('Y'); i+=2; open_=False; start=False; continue
            if r.startswith('ওঁ'): o.append('W'); i+=2; open_=False; continue
            if r.startswith('ঁন') and wd[i+2:i+4] in('','্\u200c'): o.append('N'); i+=2+len(wd[i+2:i+4]); open_=False; continue
            if c=='ঁ': o.append('Y'); i+=1; open_=False; continue
            if c=='ং': raise Exception('no ng '+b)
            if r.startswith('য়্য'): # second half of a doubled y; the first half is the sign before it or the i
                if o[-1]!='y': o.append('y')
                o.append('y'); o.append(VO[wd[i+4]]); i+=5; open_=True; start=False; continue
            if r.startswith('ওয়'): o+=['w',VO[wd[i+3]]]; i+=4; open_=True; start=False; continue
            if r.startswith('ইয়্য'): # i or y, then the doubled y
                if open_: o.append('y')
                else: o+=['ʔ','i']
                i+=1; open_=True; continue
            if r.startswith('ইইয়'): o+=['ʔ','i','y',VO[wd[i+4]]]; i+=5; open_=True; start=False; continue
            if r.startswith('ইয়'): o+=['y',VO[wd[i+3]]]; i+=4; open_=True; start=False; continue
            if r.startswith('ইউ'): o+=['y','u']; i+=2; open_=True; start=False; continue
            if r.startswith('য়'): o+=['y',VO[wd[i+2]]]; i+=3; open_=True; start=False; continue
            if c=='‘':
                if i+1<n and wd[i+1] in FR: o+=['E',FR[wd[i+1]]]; i+=2; open_=True; start=False; continue
                o.append('E'); i+=1; open_=False; start=False; continue
            if c=='’':
                if i+1<n and wd[i+1] in FR: o+=['ʔ',FR[wd[i+1]]]; i+=2; open_=True; start=False; continue
                o.append('ʔ'); i+=1; open_=False; start=False; continue
            if c=='ই' and open_ and o[-1]!='i': o.append('y'); i+=1; open_=False; continue
            if c=='ও': o.append('w'); i+=1; open_=False; continue
            if c in FR: o+=['ʔ',FR[c]]; i+=1; open_=True; start=False; continue
            for k in CC:
                if r.startswith(k): break
            else: raise Exception('?'+repr(r)+b)
            i+=len(k); q=INV[k]; z=wd[i:i+1]
            if z=='' : o.append(q); continue
            if z=='্':
                if wd[i+1:i+2]=='\u200c': o.append(q); i+=2; open_=False; continue
                if i+1==n: o.append(q); i+=1; continue
                o.append(q); i+=1; open_=False; continue
            if z in VO: o+=[q,VO[z]]; i+=1; open_=True; start=False; continue
            if q in w.HEAVY: o+=[q,'a']; open_=True; start=False; continue
            o.append(q); open_=False
    return [x for x in twins(o) if x!=',']
if __name__=='__main__':
    bad=0; sh=collections.Counter(); ex={}
    for n,l in enumerate(e.L):
        R=w.said(l); t=truth(R); b=w.write(R)
        try: d=read(b)
        except Exception as x: print('ERR',n,x); bad+=1; continue
        t2=[x for x in t if x!='#']; d2=[x for x in d if not x.startswith('#')]
        if t2!=d2:
            bad+=1; i=next((i for i,(p,q) in enumerate(zip(t2,d2)) if p!=q),min(len(t2),len(d2))); k=(' '.join(t2[max(0,i-2):i+3]),' '.join(d2[max(0,i-2):i+3])); sh[k]+=1; ex.setdefault(k,(n,b[:0]))
    print('ayahs that read back differently:',bad)
    for k,v in sh.most_common(40): print(v,k,ex[k][0])
