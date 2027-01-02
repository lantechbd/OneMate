import sys,re; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import dua as d
def raw(ar): return d.w.write(d.md.madd(d.merge(d.w.said(d.adapt(d.rest(ar))))),raw=True)
def exact(ar):
    """How the name is said when it stands alone, with every sign; the article stands apart."""
    return d.w.settle(raw(ar).replace(d.w.AR,' '))
def title(ar):
    """The same name in the usual Bangla spelling of names: no signs for length, no dots; a heavy letter at the beginning has no aa."""
    x=re.sub('('+d.w.HV+')-',r'\1া',raw(ar).replace(d.w.AR,' '))        # the usual spelling keeps the aa of a long thick letter
    x=re.sub('(^| )('+d.w.HV+')'+d.w.X,r'\1\2',x).replace(d.w.X,'া')
    x=x.replace('ক্\u200cক্ব','ক্ক্ব').replace('্\u200c','').replace('-','').replace('হ়','হ').replace('স়','স').replace('জ়','য').replace('জ্ব','য').replace('য্ব','য').replace('ঁন','ন')
    x=re.sub('([ক-হ]্?ব?)্$',r'\1',x)
    return x
def rows():
    s=open(d.K+'AllahNames.kt',encoding='utf8').read()
    return [a for _,_,a in d.calls(s,'AllahName') if len(a)>5 and a[0][1]]
if __name__=='__main__':
    for a in rows(): print(a[2][1],'|',title(a[0][1]).replace(' ','-',1),'|',exact(a[0][1]).replace('\u200c',''))
