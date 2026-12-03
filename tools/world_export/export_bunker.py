# 0.25.3: the bunker-to-storage-room stretch of the user's "New World" (x 10..52, z -20..22, from y 58) for
# BunkerSelfTest: the walk out of the bunker through its glass keycard door to the storage room, 162 ticks against 146
# planned four times in play (2026-12-03). Reads /root/nw3/bunker.pkl (made from r.0.0 and r.0.-1, copied out of the save
# on 2026-12-03, with extract.py's loop over x 0..60, z -30..30, y 58..95) and writes
# src/selftest/resources/maidbrainselftest/bunker-new-world.txt.gz in route-new-world's format (no river data). The
# keycard door is kept (Create: Lights & Controls runs on the dev server); the bunker's desk is a full block, its chair
# a fence.
import pickle, gzip, os
w = pickle.load(open('/root/nw3/bunker.pkl', 'rb'))
X0, X1, Z0, Z1, Y0, Y1 = 10, 52, -20, 22, 58, 80
STONE = ('beryllium', 'phosphorite', 'bauxite', 'galena', 'lignite', '_ore', 'salt_block', 'scoria', 'deepslate')
AIR = ('bush', 'high_grass', 'dandelion', 'garden', 'petal', 'clover', 'wild_carrots', 'keycard_door', 'lamp', 'desk', 'chair', 'mug',
       'medkit', 'shelf', 'scrimshaw', 'fallen_leaves', 'pipe', 'shaft', 'cogwheel', 'gearbox', 'keyboard', 'calendar', 'sensor',
       'connector', 'voltmeter', 'gauge', 'maid_bed', 'maid_beacon', 'bookshelf', 'trash_can', 'pot', 'chopping_board', 'racks',
       'stockpot', 'brushes', 'battery', 'sprinkler', 'bush', 'oblong_cage_lamp')
IRON = ('turbine', 'fluid_tank', 'stator', 'alternator', 'burner', 'mechanical_pump', 'creative_motor', 'snack_cabinet', 'stove',
        'steam_export', 'steam_pipe', 'steam_gauge', 'turbine_casing', 'turbine_rotor', 'creative_fluid_tank')
def mapb(n, p, y):
    if n.startswith('minecraft:') or n == 'create_lac:glass_keycard_door':
        if n == 'minecraft:lava': return 'minecraft:stone'
        if n == 'minecraft:bubble_column': return 'minecraft:water'
        s = n
        if n.endswith('keycard_door'): p = tuple((k, v) for k, v in p if k != 'confirm') + (('confirm', 'false'),)
        if p: s += '[' + ','.join(f'{k}={v}' for k, v in p) + ']'
        return s
    if 'metal_desk' in n: return 'minecraft:smooth_stone'
    if 'folding_chair' in n: return 'minecraft:oak_fence'
    if any(k in n for k in AIR): return 'minecraft:air'
    if 'leaves' in n: return 'minecraft:oak_leaves[persistent=true]'
    if 'branch' in n or n.endswith('_log'): return 'minecraft:oak_log'
    if 'rooty_grass' in n or 'burntgrass' in n: return 'minecraft:grass_block'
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
path = '/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/bunker-new-world.txt.gz'
with gzip.open(path, 'wb', 9) as f: f.write(('\n'.join(out) + '\n').encode())
print(len(pal), len(lines), os.path.getsize(path))
