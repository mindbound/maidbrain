import pickle, gzip
w = pickle.load(open('/root/nw/box.pkl','rb'))
X0,X1,Z0,Z1,Y0,Y1 = -48,95,-160,5,58,95
STONE = ('phosphorite','bauxite','galena','lignite','_ore','salt_block','scoria','deepslate')
AIR = ('bush','high_grass','dandelion','garden','petal','clover','wild_carrots','keycard_door','lamp','desk','chair','mug','medkit','shelf','scrimshaw')
def mapb(n, p, y):
    if n.startswith('minecraft:'):
        if n == 'minecraft:lava': return 'minecraft:stone'
        if n == 'minecraft:bubble_column': return 'minecraft:water'
        s = n
        if p: s += '[' + ','.join(f'{k}={v}' for k,v in p) + ']'
        return s
    if 'leaves' in n: return 'minecraft:oak_leaves[persistent=true]'
    if 'branch' in n or n.endswith('_log'): return 'minecraft:oak_log'
    if 'rooty_grass' in n: return 'minecraft:grass_block'
    if 'slashed_steel' in n: return 'minecraft:iron_block'
    if 'bulletproof_window' in n: return 'minecraft:glass'
    if 'picnic_mat' in n: return 'minecraft:white_carpet'
    if 'reed' in n: return 'minecraft:water' if y <= 63 else 'minecraft:air'
    if any(k in n for k in AIR): return 'minecraft:air'
    if any(k in n for k in STONE): return 'minecraft:stone'
    raise Exception('unmapped ' + n)
pal = ['minecraft:air']; pi = {'minecraft:air': 0}
lines = []
nonair = 0
for x in range(X0, X1+1):
    for z in range(Z0, Z1+1):
        col = []
        for y in range(Y0, Y1+1):
            b = w.get((x,y,z))
            s = 'minecraft:air' if b is None else mapb(b[0], b[1], y)
            if s not in pi: pi[s] = len(pal); pal.append(s)
            col.append(pi[s])
        while col and col[-1] == 0: col.pop()
        nonair += sum(1 for c in col if c)
        runs = []
        i = 0
        while i < len(col):
            j = i
            while j < len(col) and col[j] == col[i]: j += 1
            runs.append(f'{col[i]}' if j - i == 1 else f'{col[i]}*{j-i}')
            i = j
        lines.append(','.join(runs))
out = [f'MBROUTE 1 {X0} {Z0} {Y0} {X1-X0+1} {Z1-Z0+1}', str(len(pal))] + pal + lines
data = ('\n'.join(out) + '\n').encode()
import os
os.makedirs('/root/mb/maidbrain/src/selftest/resources/maidbrainselftest', exist_ok=True)
with gzip.open('/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/route-new-world.txt.gz', 'wb', 9) as f: f.write(data)
print(len(pal), nonair, len(data), os.path.getsize('/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/route-new-world.txt.gz'))

# river currents (Create: Atmospherics' aeronauticswinds:river_flow, one int per column: level << 16 | bits)
from anvil import chunks
flows = []
for reg in ['/root/nw/r.0.-1.mca','/root/nw/r.-1.-1.mca']:
    for ch in chunks(reg):
        cx,cz=int(ch['xPos']),int(ch['zPos'])
        if cx*16 < X0 or cx*16+15 > X1 or cz*16 < Z0 or cz*16+15 > Z1: continue
        att = ch.get('neoforge:attachments')
        if att is None or 'aeronauticswinds:river_flow' not in att: continue
        ints = [int(v) for v in att['aeronauticswinds:river_flow']]
        if all(v == -2147483648 for v in ints): continue
        flows.append(f'{cx} {cz} ' + ','.join(str(v) for v in ints))
out2 = out + [f'FLOWS {len(flows)}'] + flows
data = ('\n'.join(out2) + '\n').encode()
with gzip.open('/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/route-new-world.txt.gz', 'wb', 9) as f: f.write(data)
print('flows', len(flows), os.path.getsize('/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/route-new-world.txt.gz'))
