# Dump block states of a box from an Anvil region file (1.21 format) and list block entities in it.
import sys, zlib, struct, io, nbtlib
path = sys.argv[1]
x0, y0, z0, x1, y1, z1 = map(int, sys.argv[2:8])
data = open(path, "rb").read()
rx = int(path.split("r.")[-1].split(".")[0]); rz = int(path.split("r.")[-1].split(".")[1])
def chunk(cx, cz):
    lx, lz = cx - rx * 32, cz - rz * 32
    k = lx + lz * 32
    off = int.from_bytes(data[k*4:k*4+3], "big")
    if off == 0: return None
    start = off * 4096
    length = struct.unpack(">I", data[start:start+4])[0]
    comp = data[start+4]
    raw = data[start+5:start+4+length]
    blob = zlib.decompress(raw) if comp == 2 else raw
    return nbtlib.File.parse(io.BytesIO(blob))
cache = {}
def section(cx, cz, sy):
    key = (cx, cz)
    if key not in cache:
        cache[key] = chunk(cx, cz)
    c = cache[key]
    for s in c["sections"]:
        if int(s["Y"]) == sy: return s
    return None
def state(x, y, z):
    cx, cz, sy = x >> 4, z >> 4, y >> 4
    s = section(cx, cz, sy)
    if s is None or "block_states" not in s: return "air"
    bs = s["block_states"]; pal = bs["palette"]
    if len(pal) == 1: idx = 0
    else:
        bits = max(4, (len(pal) - 1).bit_length())
        per = 64 // bits
        i = ((y & 15) * 16 + (z & 15)) * 16 + (x & 15)
        word = int(bs["data"][i // per]) & 0xFFFFFFFFFFFFFFFF
        idx = (word >> ((i % per) * bits)) & ((1 << bits) - 1)
    p = pal[idx]
    name = str(p["Name"]).replace("minecraft:", "")
    if "Properties" in p:
        props = ",".join(f"{k}={v}" for k, v in p["Properties"].items() if k in ("facing", "type", "half", "open", "waterlogged", "part", "axis"))
        if props: name += "[" + props + "]"
    return name
legend = {}
for y in range(y0, y1 + 1):
    print(f"--- y={y}  (rows z {z0}..{z1}, columns x {x0}..{x1})")
    for z in range(z0, z1 + 1):
        row = []
        for x in range(x0, x1 + 1):
            n = state(x, y, z)
            if n not in legend: legend[n] = chr(ord('A') + len(legend)) if len(legend) < 26 else chr(ord('a') + len(legend) - 26)
            row.append("." if n in ("air", "cave_air") else legend[n])
        print(f"z{z:4d} " + "".join(row))
print("legend:")
for n, ch in legend.items(): print(" ", ch, n)
print("block entities:")
for (cx, cz), c in cache.items():
    for be in c.get("block_entities", []):
        bx, by, bz = int(be["x"]), int(be["y"]), int(be["z"])
        if x0 <= bx <= x1 and y0 <= by <= y1 and z0 <= bz <= z1:
            items = be.get("Items")
            seeds = sum(int(i["count"]) for i in items if str(i["id"]) == "minecraft:wheat_seeds") if items is not None else None
            print(" ", bx, by, bz, str(be["id"]), "items:", len(items) if items is not None else "-", "seeds:", seeds)
