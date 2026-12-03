# Test world, stage 1 (2026-12-03; 0.26.0: the bunker's desk drawer a barrel): the user's base in "New World" (x -48..60, z -25..32, from y 58 to 100) for the test
# world (TestWorld, ./gradlew runTestworld): home, the Field with its sprinkler and 24 wheat, the storage room, the
# bunker with its keycard door, the Lookout hillside. Reads /root/nw4/base.pkl (made from r.0.0, r.0.-1, r.-1.0 and
# r.-1.-1, copied out of the save on 2026-12-03 after the session that ended 09:52, with extract.py's loop over this box)
# and writes src/selftest/resources/maidbrainselftest/testworld/base-new-world.txt.gz in route-new-world's format, with
# one difference: a block of a mod the test world loads is kept as itself, written "real|stand-in", and the test world
# falls back to the stand-in when the mod isn't there. The rest as export_bunker.py: vanilla stand-ins.
import pickle, gzip, os

KEEP = ('minecraft:', 'biomesoplenty:', 'farm_and_charm:', 'create:', 'create_lac:', 'eclipticseasons:', 'touhou_little_maid:',
        'naturalist:')
STONE = ('beryllium', 'phosphorite', 'bauxite', 'galena', 'lignite', '_ore', 'salt_block', 'scoria', 'deepslate', 'crimsite')
AIR = ('bush', 'high_grass', 'dandelion', 'garden', 'petal', 'clover', 'wild_carrots', 'lamp', 'desk_drawer', 'mug', 'medkit',
       'shelf', 'scrimshaw', 'fallen_leaves', 'pipe', 'shaft', 'cogwheel', 'gearbox', 'keyboard', 'calendar', 'sensor',
       'connector', 'voltmeter', 'gauge', 'maid_bed', 'maid_beacon', 'bookshelf', 'trash_can', 'pot', 'chopping_board', 'racks',
       'stockpot', 'brushes', 'battery', 'sprinkler', 'oblong_cage_lamp', 'keycard_door')
IRON = ('turbine', 'fluid_tank', 'stator', 'alternator', 'burner', 'mechanical_pump', 'creative_motor', 'snack_cabinet', 'stove',
        'steam_export', 'steam_pipe', 'steam_gauge', 'turbine_casing', 'turbine_rotor', 'creative_fluid_tank')


def props(n, p):
    if n.endswith('keycard_door'): p = tuple((k, v) for k, v in p if k != 'confirm') + (('confirm', 'false'),)
    return n + ('[' + ','.join(f'{k}={v}' for k, v in p) + ']' if p else '')


# 0.26.0 (Planner's find 3: the test bunker had two containers, play's three): a block of a mod the test world doesn't load
# that holds items and that she opens in play stands in as a barrel (the bunker's metal desk drawer, Industrial
# Hellscape's storage_be at 15 66 -14; her outcome log in play: opened 3, at the two barrels and there)
CONTAINERS = ('metal_desk_drawer',)


def standin(n, p):
    if n.startswith('minecraft:'):
        if n == 'minecraft:lava': return 'minecraft:stone'
        if n == 'minecraft:bubble_column': return 'minecraft:water'
        return props(n, p)
    if any(k in n for k in CONTAINERS): return 'minecraft:barrel[facing=north,open=false]'
    if 'metal_desk' in n: return 'minecraft:smooth_stone'
    if 'folding_chair' in n: return 'minecraft:oak_fence'
    if 'picnic_mat' in n: return 'minecraft:white_carpet'
    if any(k in n for k in AIR): return 'minecraft:air'
    if 'leaves' in n: return 'minecraft:oak_leaves[persistent=true]'
    if 'branch' in n or n.endswith('_log'): return 'minecraft:oak_log'
    if 'rooty_grass' in n or 'burntgrass' in n: return 'minecraft:grass_block'
    if 'harddirt' in n: return 'minecraft:dirt'
    if 'slashed_steel' in n: return 'minecraft:iron_block'
    if 'bulletproof_window' in n: return 'minecraft:glass'
    if any(k in n for k in IRON): return 'minecraft:iron_block'
    if any(k in n for k in STONE): return 'minecraft:stone'
    raise Exception('unmapped ' + n)


def mapb(n, p):
    if n.startswith('minecraft:'): return standin(n, p)
    if n.startswith(KEEP): return props(n, p) + '|' + standin(n, p)
    return standin(n, p)


w = pickle.load(open('/root/nw4/base.pkl', 'rb'))
X0, X1, Z0, Z1, Y0, Y1 = -48, 60, -25, 32, 58, 100
pal = ['minecraft:air']; pi = {'minecraft:air': 0}
lines = []
for x in range(X0, X1 + 1):
    for z in range(Z0, Z1 + 1):
        col = []
        for y in range(Y0, Y1 + 1):
            b = w.get((x, y, z))
            s = 'minecraft:air' if b is None else mapb(b[0], b[1])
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
path = '/root/mb/maidbrain/src/selftest/resources/maidbrainselftest/testworld/base-new-world.txt.gz'
os.makedirs(os.path.dirname(path), exist_ok=True)
with gzip.open(path, 'wb', 9) as f: f.write(('\n'.join(out) + '\n').encode())
print(len(pal), len(lines), os.path.getsize(path))
