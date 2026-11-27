"""Turn a Maid Brain block census into the 0.17.10 tag additions (the census review's decisions, 2026-11-25).

Usage: python3 gen.py <census.txt> <outdir>. Writes one id list per tag (<tag>.txt) and prints counts.
Every id comes from the census (so it exists in the pack); the rules are by mod and name, checked by hand.
"""
import re, sys, os, collections
from load import load

census, out = sys.argv[1], sys.argv[2]
noticed, worth = load(census)
W = collections.defaultdict(list)
for f in worth: W[f[0]].append(f[1])
N = {f[2]: f[0] for f in noticed}          # id -> kind now
WHY = {f[2]: f[6] for f in noticed}        # id -> why now
ALL = list(N) + [f[1] for f in worth]
INV = W['has an inventory, not storage for her errands']
KIN = W['a Create kinetic block not listed as a machine']
def ns(i): return i.split(':')[0]
def p(i): return i.split(':')[1]
def pick(ids, rx, nsrx='.*', unless=None):
    r, n_ = re.compile(rx), re.compile(nsrx)
    u = re.compile(unless) if unless else None
    return [i for i in ids if n_.fullmatch(ns(i)) and r.search(p(i)) and not (u and u.search(p(i)))]

T = collections.defaultdict(list)

# --- containers her errands may use (A): general furniture storage with an inventory --------------------------
T['storage'] += pick(INV, r'(crate|drawer|storage_cabinet|fridge|cooler)$', 'refurbished_furniture')  # not the freezers: 2 slots, no cobblestone (0.17.12)
T['storage'] += pick(INV, r'(cabinet|drawer)$', 'candlelight')
T['storage'] += pick(INV, r'(cabinet|dresser|coffer)$', 'furniture')
T['storage'] += pick(INV, r'_cabinet$', 'farmersdelight')
T['storage'] += pick(INV, r'(cabinet|drawer|sideboard)$', 'brewery|bakery|vinery')
T['storage'] += pick(INV, r'^dark_cherry_barrel$', 'vinery')
T['storage'] += pick(INV, r'^crate$', 'quark')
T['storage'] += pick(INV, r'(desk_drawer(_2)?|locker(_box)?)$', 'industrialhellscape')
T['storage'] += pick(INV, r'^framed_secret_storage$', 'framedblocks')
T['storage'] += pick(INV, r'^chest_of_drawers$', 'betternether')
T['storage'] += pick(INV, r'^safe$', 'mcacrime')
T['storage'] += pick(INV, r'^freezer$', 'butchery')

# --- containers she only notices (B: ammo boxes; special-purpose boxes) ----------------------------------------
AMMOBOX = r'ammo_box|ammo_container|ammo_crate|ammo_drum|ammunition_rack|magazine$|ammo_can|^autocannon_drum$'
T['containers'] += [i for i in pick(ALL, AMMOBOX) if i not in N]
T['containers'] += pick(INV, r'(mail_box|storage_jar)$', 'refurbished_furniture')
T['containers'] += pick(INV, r'^tackle_box', 'starcatcher')
T['containers'] += pick(INV, r'bag$', 'camping')
T['containers'] += pick(INV, r'^silo_', 'farm_and_charm')
T['containers'] += pick(INV, r'^cooler$', 'legendarysurvivaloverhaul')
T['containers'] += pick(INV, r'^kitchen_shelf$', 'kaleidoscope_cookery')
T['containers'] += pick(INV, r'^smart_vault$', 'createthrusters')
T['containers'] += pick(ALL, r'^(cabinet|container)$', 'spore')
T['containers'] += [i for i in pick(ALL, r'urn|amphora', 'lilis_pottery') if i in INV]
T['containers'] += [i for i in pick(ALL, r'backpack', '.*', r'rack|maintenance') if i in INV]

# --- explosives (B: ammunition) ---------------------------------------------------------------------------------
AMMO = r'cartridge|caseless|_shot$|^shot$|_shell$|shell_block$|_round$|charge$|_mine$|^mine_unit$|torpedo$|missile$|rocket$|bomb$'
T['explosives'] += [i for i in pick(ALL, AMMO, '.*', r'turtle|snail|nautilus|shellstone|trunk|fungal|empty|placeable|casing|relay|^shell$|fuel_rocket')
                    if N.get(i) != 'explosive' and not re.search(AMMOBOX, p(i))]

# --- infection (Spore) --------------------------------------------------------------------------------------------
T['infection'] += [i for i in pick(ALL, r'bile|glowshroom', 'spore') if N.get(i) != 'infection']

# --- landmarks (C) --------------------------------------------------------------------------------------------------
T['landmarks'] += pick(ALL, r'^blockhut|^blockpostbox$|^blockstash$', 'minecolonies')
T['landmarks'] += pick(ALL, r'^blockhut', 'mctradepost')
T['landmarks'] += pick(ALL, r'(^track_station$|_postbox$)', 'create')
T['landmarks'] += pick(ALL, r'^selling_bin$', 'selling_bin')

# --- workstations ----------------------------------------------------------------------------------------------------
T['workstations'] += [i for i in ALL if ns(i) == 'visualworkbench']
T['workstations'] += pick(INV, r'butchers_table$|^taxidermy_table$|^skin_rack$', 'butchery')
T['workstations'] += pick(INV, r'(grill|stove|microwave|toaster|cutting_board|oven|range)$', 'refurbished_furniture')
T['workstations'] += pick(INV, r'^(roaster|mincer|crafting_bowl|cutting_board|stove|cooking_pot)$', 'farm_and_charm')
T['workstations'] += pick(INV, r'brewingstation$', 'brewery')
T['workstations'] += pick(INV, r'(oil_pot|teapot|stockpot|chopping_board|steamer)', 'kaleidoscope_cookery')
T['workstations'] += pick(INV, r'^(coffee_machine|oven)$', 'create_stats')
T['workstations'] += pick(INV, r'^(schematic_table|lilis_pottery_table|backpackmaintenancerack|test_tube_rack)$')

# --- machines (beyond the 0.17.9 list) -------------------------------------------------------------------------------
MACH = (r'press|mixer|_saw$|drill|deployer|_fan$|millstone|crushing|pump$|motor|dynamo|generator|turbine|alternator|engine'
        r'|furnace|smelter|heater|centrifuge|reactor|assembl|harvester|plough|roller|grinder|compressor|crafter|depot|_vat$|vat$'
        r'|boiler|distill|lathe|welder|cutter|refiner|condenser|extractor|separator|electrolyzer|charger|kiln|foundry|winch'
        r'|turret|loader|printer|propeller|rotor|burner|basin$|capacitor')
NOTMACH = r'thruster|nozzle|exhaust|booster|rocket|shaft|cogwheel|gearbox|casing$|_controller$|extension|mount_|breech|cannon_mount'
T['machines'] += [i for i in pick(KIN, MACH, '(?!minecolonies|computercraft|sable_schematic_api).*', NOTMACH + r'|clutch')]
T['machines'] += [i for i in pick(INV, MACH, '(?!minecolonies|computercraft|sable_schematic_api).*', NOTMACH + r'|^basin$|coffee_machine|clutch')]
T['machines'] += pick(ALL, r'ammo_feed$')
T['machines'] += [i for i in pick(ALL, r'^(arc_furnace|induction_smelter|induction_heater|biofuel_burner|.*capacitor.*)$', 'create_stats')
                  if N.get(i) != 'machine']
T['machines'] += [i for i in ['create:blaze_burner', 'createpropulsion:liquid_burner', 'destroy:dynamo'] if i in ALL]
T['machines'] += pick(ALL, r'_portable_engine$', 'simulated')

# --- lights the rule misses (lit by their machinery, or an unlit block of its own) -----------------------------------
T['lights'] += [i for i in pick(ALL, r'_off(_bottom|_mid|_top)?$', 'abyssal_decor') if N.get(i) != 'light']
T['lights'] += [i for i in pick(ALL, r'flood_?light|search_?light|edge_light|head_?light|spot_?light|stage_light|par_light|light_bar',
                                'lightworks|create_stats|.*') if N.get(i) not in ('light',)]

# --- D: warning signs, hazards, thrusters. These blocks are in neither census list (nothing hinted at them), so the
# ids come from the mods' jars (blockstate files, 2026-11-25); the tag entries are optional, so a missing one is harmless.
T['warnings'] += ['industrially_plated:' + x + '_sign' for x in ('biohazard', 'electricity_hazard', 'falling_hazard', 'fire_hazard',
                  'generic_hazard', 'heat_hazard', 'magenta_radiation_hazard', 'no_entry', 'radiation_hazard', 'toxicity_hazard')]
T['warnings'] += ['createdeco:decal_' + x for x in ('warning', 'radioactive', 'electrical', 'fire', 'fire_diamond', 'no_entry', 'skull')]
T['warnings'] += ['electroenergetics:high_voltage_sign', 'lightworks:warning_light']
T['signs'] += ['industrially_plated:exit_sign', 'industrially_plated:fire_emergency_exit_sign']
T['hazards'] += ['wariumce:radioactive_ash', 'wariumce:radioactive_ash_full_block', 'minecraft:powder_snow', 'minecraft:wither_rose']
T['thrusters'] += ['createthrusters:' + x for x in ('thruster', 'celebration_thruster', 'rcs_thruster', 'creative_rcs_thruster')]
T['thrusters'] += ['createpropulsion:' + x for x in ('thruster', 'ion_thruster', 'creative_thruster', 'vector_thruster',
                   'liquid_vector_thruster', 'creative_vector_thruster', 'solid_fuel_thruster')]
T['thrusters'] += ['rocketnautics:' + x for x in ('booster_thruster', 'rcs_thruster', 'brass_encased_rcs_thruster', 'copper_encased_rcs_thruster',
                   'railway_encased_rcs_thruster', 'creative_thruster', 'rocket_thruster', 'vector_thruster', 'ion_engine', 'engine_nozzle')]
T['thrusters'] += ['warium_sable:' + x for x in ('compact_rcs_thruster', 'jet_exhaust', 'vtol_exhaust', 'liquid_fuel_rocket', 'solid_fuel_rocket', 'test_thruster')]
T['thrusters'] += ['wariumce:jet_exhaust', 'wariumce:after_burner']

# --- 0.17.11: hazard stripes and caution blocks as low-weight warning areas (the user, 2026-11-25), from the jars too
RAIL = ['black', 'blue', 'brown', 'chartreuse', 'cyan', 'diorite', 'dripstone', 'granite', 'gray', 'green', 'light_blue', 'light_gray',
        'lime', 'limestone', 'magenta', 'maroon', 'ochrum', 'olive_green', 'orange', 'pine_green', 'pink', 'purple', 'red', 'royal_blue',
        'scorchia', 'sea_green', 'tuff', 'turquoise', 'vermilion', 'white', 'yellow']
SHAPES = ['chevron_on_black', 'chevron_on_white', 'diagonal_on_black', 'diagonal_on_white']
T['markings'] += ['railways:' + c + '_hazard_stripes_' + sh for c in RAIL for sh in SHAPES] + ['railways:hazard_stripes_' + sh for sh in SHAPES]
T['markings'] += ['tfmg:' + c + '_caution_block' for c in ('black', 'blue', 'brown', 'cyan', 'gray', 'green', 'light_blue', 'light_gray',
                  'lime', 'magenta', 'orange', 'pink', 'purple', 'red', 'white', 'yellow')]
T['markings'] += ['industrially_plated:hazard_stripe_block', 'industrially_plated:radiation_hazard_stripe_block', 'create_stats:hazard_trim']

# a block the 0.17.9 tags already place stays where it is (two tags for one block would leave the data map to pick)
for t in T:
    kept = [i for i in T[t] if WHY.get(i) == 'data map']
    if kept: print(f'  {t}: already placed by the data map, left out: {kept}')
    T[t] = [i for i in T[t] if WHY.get(i) != 'data map']

# --- 0.17.12, from the second census (2026-11-25 00:43, taken with 0.17.11): what the first round missed ------------
# lamps whose light the rule can't see (no light in the states looked at, or light that needs a world)
T['lights'] += ['abyssal_decor:' + x for x in ('bellmetal_lantern', 'bellmetal_lantern_bottom', 'bellmetal_lantern_mid', 'bellmetal_lantern_top',
                'blood_lantern', 'bulb_lamp_floor', 'bulkhead_lamp', 'ceiling_iron_lamp', 'ceiling_quartz_lamp', 'embedded_lamp', 'floor_quartz_lamp',
                'flower_lamp', 'frosted_ceiling_lamp', 'indicator_light', 'indicator_light_on', 'seaglass_lamp', 'tube_lamp', 'tube_lamp_90',
                'wall_bulb_lamp', 'wall_iron_lamp', 'wall_jade_lamp', 'wall_quartz_lamp')]
T['lights'] += ['create_furnitures:' + x for x in ('tall_andesite_pillar_1_lamp_global', 'tallandesitepillar_2lamp', 'tallandesitepillartop_2lamp',
                'tallandesitepillartoplamp', 'tallandesitepillartopmidlelamp', 'tallandesitepillartopsidelamp')]
T['lights'] += ['furniture:street_lantern_pot', 'tfmg:traffic_light']
# glowing devices the light rule had as lights (the review: devices that glow are machines, or what they are)
T['machines'] += ['aeronautics:adjustable_burner', 'aeronauticswinds:greenhouse_radiator', 'aeronauticswinds:creative_greenhouse_radiator',
                  'create_riftborne:shulker_burner', 'create_riftborne:stasis_core', 'create_stats:kinetic_flywheel', 'createpropulsion:solid_burner',
                  'destroy:cooler', 'legendarysurvivaloverhaul:heater', 'petrolsparts:friction_heater', 'powergrid:nether_transformer', 'tfmg:firebox',
                  'tfmg:flarestack', 'create_power_loader:empty_andesite_chunk_loader', 'create_power_loader:empty_brass_chunk_loader',
                  'touhou_little_maid_personality:chunk_stabilizer', 'scguns:lightning_battery', 'create_flight_control:navigation_terminal',
                  'minecraft:dispenser', 'minecraft:dropper']
T['workstations'] += ['create_stats:oven', 'create_stats:induction_range', 'herbalbrews:cauldron', 'refurbished_furniture:workbench',
                      'refurbished_furniture:dark_freezer', 'refurbished_furniture:light_freezer']
T['landmarks'] += ['create_afn:' + x for x in ('mailbox', 'directional_mailbox', 'logistics_mailbox', 'modulating_mailbox', 'stock_mailbox')]
T['landmarks'] += ['refurbished_furniture:post_box', 'minecraft:vault', 'netherman:altar']
T['warnings'] += ['create_stats:klaxon_alarm', 'create_stats:sentry_alarm', 'create_stats:stats_alarm', 'create_submarine:industrial_alarm']
T['containers'] += ['lilis_pottery:' + x for x in ('amphore', 'black_amphore', 'blue_amphore', 'red_amphore', 'white_amphore', 'yellow_amphore')]
T['containers'] += ['industrialhellscape:red_wall_medkit', 'industrialhellscape:white_wall_medkit']
# 0.18.2: Create: Railgun's rail glows (light, no block entity) and its core has an inventory: both the gun, a machine
T['machines'] += ['createrailgun:railgun_rail', 'createrailgun:railgun_core']
# (netherman's nether spawner and labyrinth teleport are direct entries in the data map: spawner, portal)

os.makedirs(out, exist_ok=True)
seen = {}
for t, ids in T.items():
    ids = sorted(set(ids))
    for i in ids:
        if i in seen and seen[i] != t: print(f'  overlap: {i} in {seen[i]} and {t}')
        seen.setdefault(i, t)
    T[t] = ids
    open(os.path.join(out, t + '.txt'), 'w').write('\n'.join(ids) + '\n')
print({t: len(v) for t, v in T.items()})
