import collections
def load(path='pack.txt'):
    lines=open(path,encoding='utf-8').read().split('\n')
    sec=''; noticed=[]; worth=[]
    for l in lines:
        if l.startswith('## '): sec=l[3:]; continue
        if not l or l.startswith('kind\t') or l.startswith('why\t'): continue
        f=l.split('\t')
        if sec=='Noticed': noticed.append(f)
        elif sec.startswith('Worth'): worth.append(f)
    return noticed, worth
