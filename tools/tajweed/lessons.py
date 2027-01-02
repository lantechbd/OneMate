import sys; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import dua as d
F=('en','bn','textEn','textBn','src','arabic','sayEn','sayBn','meanEn','meanBn','link')
def steps():
    s=open(d.K+'IslamLessons.kt',encoding='utf8').read()
    for st,en,a in d.calls(s,'LessonStep'):
        g={}
        for i,x in enumerate(a):
            k=x[0] or (F[i] if i<len(F) else None)
            if k: g[k]=x
        if g.get('arabic') and g['arabic'][1]: yield g
if __name__=='__main__':
    n=0
    for g in steps():
        n+=1; ar=g['arabic'][1]; q='ٱ' in ar
        try: m=d.quran(ar) if q else d.say(ar)
        except Exception as x: print('!!',g['en'][1],repr(x),ar); continue
        print('Q' if q else ' ',g['src'][1],'|',ar[:190]); print('   ',m.replace('\u200c','')[:560])
    print(n)
