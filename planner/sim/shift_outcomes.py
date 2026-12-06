#!/usr/bin/env python3
"""Writes a copy of an outcome log with every position moved by one fixed offset in x and z.

    PYTHONDONTWRITEBYTECODE=1 python3 shift_outcomes.py IN.jsonl OUT.jsonl OFFSET.json

The log of play holds the coordinates of the lead's base. Distances, routes and heights are all the simulator's
record needs, and a shift keeps them. The offset is drawn once, kept in OFFSET.json beside this script on the PC,
and never printed. Only counts are printed.
"""
import json, os, random, re, sys

src, dst, off = sys.argv[1:4]
if os.path.exists(off):
    dx, dz = json.load(open(off))["dx"], json.load(open(off))["dz"]
else:
    rnd = random.SystemRandom()
    dx, dz = (rnd.randrange(20000, 400000) * rnd.choice((-1, 1)) for _ in range(2))
    json.dump({"dx": dx, "dz": dz}, open(off, "w"))

POS = re.compile(r"(^|_)(at|pos|from|to|home|where|spot|centre|center|target)$")
BOX = re.compile(r"(^|_)(bounds|box|area)$")  # 0.26.7: crops.bounds, [x1, y1, z1, x2, y2, z2]
TRIPLE = re.compile(r"(-?\d+(?:\.\d+)?)(\s*,\s*)(-?\d+(?:\.\d+)?)(\s*,\s*)(-?\d+(?:\.\d+)?)")
count = {"lines": 0, "positions moved": 0, "boxes moved": 0, "triples in text moved": 0, "three numbers left alone (key)": {},
         "six numbers left alone (key)": {}}


def is_triple(v):
    return isinstance(v, list) and len(v) == 3 and all(isinstance(x, (int, float)) and not isinstance(x, bool) for x in v)


def text(s):
    def sub(m):
        count["triples in text moved"] += 1
        x, z = float(m.group(1)), float(m.group(5))
        fx = str(int(x + dx)) if "." not in m.group(1) else str(x + dx)
        fz = str(int(z + dz)) if "." not in m.group(5) else str(z + dz)
        return fx + m.group(2) + m.group(3) + m.group(4) + fz
    return TRIPLE.sub(sub, s)


def walk(v, key=""):
    if is_triple(v):
        if POS.search(key):
            count["positions moved"] += 1
            return [v[0] + dx, v[1], v[2] + dz]
        count["three numbers left alone (key)"][key] = count["three numbers left alone (key)"].get(key, 0) + 1
        return v
    if isinstance(v, list) and len(v) == 6 and all(isinstance(x, (int, float)) and not isinstance(x, bool) for x in v):
        if BOX.search(key):
            count["boxes moved"] += 1
            return [v[0] + dx, v[1], v[2] + dz, v[3] + dx, v[4], v[5] + dz]
        count["six numbers left alone (key)"][key] = count["six numbers left alone (key)"].get(key, 0) + 1
        return v
    if isinstance(v, dict):
        if set(v) >= {"x", "y", "z"} and all(isinstance(v[k], (int, float)) for k in "xyz"):
            count["positions moved"] += 1
            v = dict(v, x=v["x"] + dx, z=v["z"] + dz)
        return {k: walk(x, k) for k, x in v.items()}
    if isinstance(v, list):
        return [walk(x, key) for x in v]
    if isinstance(v, str):
        return text(v)
    return v


out = []
for line in open(src, encoding="utf-8"):
    if not line.strip():
        continue
    count["lines"] += 1
    out.append(json.dumps(walk(json.loads(line)), ensure_ascii=False, separators=(",", ":")))
with open(dst, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(out) + "\n")
print(json.dumps(count))
