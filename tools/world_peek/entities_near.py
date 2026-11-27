# List entities in an Anvil entities region file near a point: id, position, item (for item entities), age.
import sys, zlib, struct, io, nbtlib, math
path, cx0, cy0, cz0, r = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), float(sys.argv[4]), float(sys.argv[5])
data = open(path, "rb").read()
for k in range(1024):
    off = int.from_bytes(data[k*4:k*4+3], "big")
    if off == 0: continue
    start = off * 4096
    length = struct.unpack(">I", data[start:start+4])[0]
    raw = data[start+5:start+4+length]
    blob = zlib.decompress(raw) if data[start+4] == 2 else raw
    f = nbtlib.File.parse(io.BytesIO(blob))
    for e in f.get("Entities", []):
        p = [float(v) for v in e["Pos"]]
        if math.dist((p[0], p[2]), (cx0, cz0)) > r: continue
        eid = str(e["id"])
        extra = ""
        if eid == "minecraft:item":
            it = e["Item"]; extra = f"{it['id']} x{int(it['count'])} age {int(e.get('Age', 0))}"
        name = e.get("CustomName")
        print(f"{eid:45s} ({p[0]:.2f}, {p[1]:.2f}, {p[2]:.2f}) {extra} {name if name else ''}")
