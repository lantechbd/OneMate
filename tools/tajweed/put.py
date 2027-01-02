# Writes every pronunciation into the app: Quran asset, duas and zikr, lessons, names of Allah, surah names, para names
import sys,re; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w, dua as d, names as nm, lessons as ls
R=e.MAIN
def sub(src,edits):
    for a,b,t in sorted(edits,reverse=True): src=src[:a]+t+src[b:]
    return src
def strpos(src,x):
    """start and end of the text inside the quotes of an argument"""
    a=src.index('"',x[2]); 
    b=a+1
    while src[b]!='"': b+=2 if src[b]=='\\' else 1
    return a+1,b
# 1 Quran
B=[w.bangla(l) for l in e.L]; assert len(B)==6236 and not any('\uE000' in b or '\uE001' in b for b in B)
open(R+'assets/quran_say_bn.txt','w',encoding='utf8').write('\n'.join(B)+'\n')
# 2 duas and zikr
p=d.K+'IslamTexts.kt'; s=open(p,encoding='utf8').read(); ed=[]; n=0
for _,_,a in d.calls(s,'IslamText'):
    if len(a)<=8 or not a[4][1]: continue
    ar,src=a[4][1],a[9][1]; t=d.quran(ar) if src.startswith('Q') else d.say(ar); x,y=strpos(s,a[6]); ed.append((x,y,t)); n+=s[x:y]!=t
open(p,'w',encoding='utf8').write(sub(s,ed)); print('duas',len(ed),'changed',n)
# 3 lessons
p=d.K+'IslamLessons.kt'; s=open(p,encoding='utf8').read(); ed=[]; n=0
for g in ls.steps():
    ar=g['arabic'][1]; t=d.quran(ar) if 'ٱ' in ar else d.say(ar); x,y=strpos(s,g['sayBn']); ed.append((x,y,t)); n+=s[x:y]!=t
open(p,'w',encoding='utf8').write(sub(s,ed)); print('lessons',len(ed),'changed',n)
# 4 names of Allah
OV={'الله':('আল্লাহ','আল্ল-হ'),'الظَّاهِرُ':('আয-যাহির',None),'الْحَيُّ':('আল-হাইয়ু','আল হ়াইয়্যু'),'الْعَفُوُّ':('আল-‘আফুউ','আল ‘আফুওওয়ু'),'الْبَرُّ':('আল-বার্\u200cর',None)}
p=d.K+'AllahNames.kt'; s=open(p,encoding='utf8').read(); ed=[]; n=0; k=0
for st,en,a in d.calls(s,'AllahName'):
    if len(a)<6 or not a[0][1]: continue
    ar=a[0][1]; o=OV.get(ar,(None,None)); t=o[0] or nm.title(ar).replace(' ','-',1); x=o[1] or nm.exact(ar)
    i,j=strpos(s,a[2]); n+=s[i:j]!=t; ed.append((i,j,t)); k+=1
    f=('arabic','en','bn','meanEn','meanBn','src','hadith','sayBn','textEn','textBn'); g={(z[0] or f[q]):z for q,z in enumerate(a)}
    if g.get('hadith') and g['hadith'][1]:
        i,j=strpos(s,g['sayBn']); ed.append((i,j,d.say(g['hadith'][1])))
    if 'exact' not in [z[0] for z in a]: ed.append((en-1,en-1,f', exact = "{x}"'))
    else:
        z=[z for z in a if z[0]=='exact'][0]; i,j=strpos(s,z); ed.append((i,j,x))
s=sub(s,ed)
if 'val exact' not in s: s=s.replace('val textBn: String = "",\n)','val textBn: String = "",\n    /** v0.1.455: how the name is said when it stands alone, in Bangla letters with every sign of [IslamLessons]. */\n    val exact: String = "",\n)'); 
assert 'val exact' in s
open(p,'w',encoding='utf8').write(s); print('names',k,'changed',n)
