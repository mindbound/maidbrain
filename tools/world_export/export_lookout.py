# 0.24.7: the Lookout stretch of the user's "New World" (x -48..48, z -12..32, from y 58) for LookoutSelfTest: the
# hillside the Lookout routine climbs (home at about 39 65 0, Lookout Point at -39 80 24). Reads /root/nw2/lookout.pkl
# (made from r.0.0, r.-1.0, r.0.-1 and r.-1.-1 with extract.py's loop over this box) and writes
# src/selftest/resources/maidbrainselftest/lookout-new-world.txt.gz in route-new-world's format (no river data).
import pickle, gzip, os
w = pickle.load(open('/root/nw2/lookout.pkl', 'rb'))
X0, X1, Z0, Z1, Y0, Y1 = -48, 48, -12, 32, 58, 95
STONE = ('phosphorite', 'bauxite', 'galena', 'lignite', '_ore', 'salt_block', 'scoria', 'deepslate')
AIR = ('bush', 'high_grass', 'dandelion', 'garden', 'petal', 'clover', 'wild_carrots', 'keycard_door', 'lamp', 'desk', 'chair', 'mug',
       'medkit', 'shelf', 'scrimshaw', 'fallen_leaves', 'pipe', 'shaft', 'cogwheel', 'gearbox', 'keyboard', 'calendar', 'sensor',
       'connector', 'voltmeter', 'gauge', 'maid_bed', 'maid_beacon', 'bookshelf', 'trash_can', 'pot', 'chopping_board', 'racks',
       'stockpot', 'brushes', 'battery')
IRON = ('turbine', 'fluid_tank', 'stator', 'alternator', 'burner', 'mechanical_pump', 'creative_motor', 'snack_cabinet', 'stove',
        'steam_export')
def mapb(n, p, y):
    if n.startswith('minecraft:'):
        if n == 'minecraft:lava': return 'minecraft:stone'
        if n == 'minecraft:bubble_column': return 'minecraft:water'
        s = n
        if p: s += '[' + ','.join(f'{k}={v}' for k, v in p) + ']'
        return s
    if any(k in n for k in AIR): return 'minecraft:air'
    if 'leaves' in n: return 'minecraft:oak_leaves[persistent=true]'
    if 'branch' in n or n.endswith('_log'): return 'minecraft:oak_log'
    if 'rooty_grass' in n: return 'minecraft:grass_block'
    if 'harddirt' in n: return 'minecraft:dirt'
    if 'slashed_steel' in n: return 'minecraft:iron_block'
    if 'bulletproof_window' in n: return 'minecraft:glass'
    if 'picnic_mat' in n: return 'minecraft:white_carpet'
    if any(k in n for k in IRON): return 'minecraft:iron_block'
    if any(k in n for k in STONE): return 'minecraft:stone'
    raise Exception('unmapped ' + n)
pal = ['minecraft:air']; pi = {'minecraft:air': 0}
lines = []
for x in range(X0, X1 + 1):
    for z in range(Z0, Z1 + 1):
        col = []
        for y in range(Y0, Y1 + 1):
            b = w.get((x, y, z))
            s = 'minecraft:air' if b is None else mapb(b[0], b[1], y)
            if s not in pi: pi[s] = len(pal); pal.append(s)
            col.append(pi[s])
        while col and col[-1] == 0: col.pop()
        runs = []
        i = 0
        while i < len(col):
            j = i
            while j < len(col) and col[j] == col[i]: j += 1
            runs.append(f'{col[i]}' if j - i == 1 else f'{col[i]}*{j-i}')
            i = j
        lines.append(','.join(runs))
out = [f'MBROUTE 1 {X0} {Z0} {Y0} {X1-X0+1} {Z1-Z0+1}', str(len(pal))] + pal + lines
path = '/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/lookout-new-world.txt.gz'
with gzip.open(path, 'wb', 9) as f: f.write(('\n'.join(out) + '\n').encode())
print(len(pal), len(lines), os.path.getsize(path))
