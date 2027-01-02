# Long madd found by rule (for texts that are written without the madda sign); tested on the Quran, where the sign is written
import sys; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import engine as e, writer as w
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
if __name__=='__main__':
    bad=0
    for n,l in enumerate(e.L):
        a=w.write(w.said(l)); b=w.write(madd(w.said(l.replace('\u0653',''))))
        if a!=b:
            bad+=1
            if bad<12:
                A,B=a.split(),b.split(); print(n,[(p,q) for p,q in zip(A,B) if p!=q][:3])
    print('different',bad)
