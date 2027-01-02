# Every sample word of the page of signs has to stand in the texts of the app in exactly that form
import re,sys
sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e
R=e.MAIN; K=e.KT
t=open(R+'assets/quran_say_bn.txt',encoding='utf8').read()
for f in('IslamTexts','IslamLessons','AllahNames'): t+='\n'+open(K+f'engine/{f}.kt',encoding='utf8').read()
t=' '+re.sub(r'[\n",]',' ',t)+' '; t=re.sub(' +',' ',t)
s=open(K+'ui/IslamLearn.kt',encoding='utf8').read(); s=s[s.index('SAY_PLACES'):s.index('private fun SignLine')]
bad=0
for m in re.finditer(r'SaySign\("((?:[^"\\]|\\.)*)", "([^"]*)", "([^"]*)", "([^"]*)"\)',s):
    for w in m.group(4).split(', '):
        if ' '+w+' ' not in t: bad+=1; print(m.group(1),'|',w,'| near:',sorted(set(re.findall(' (\\S*'+re.escape(w[:5])+'\\S*) ',t)))[:6])
print('not found',bad)
