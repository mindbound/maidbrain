import zlib, gzip, io, struct, math, nbtlib, sys
from collections import Counter

def chunks(path):
    with open(path, 'rb') as f: data = f.read()
    for i in range(1024):
        off = int.from_bytes(data[i*4:i*4+3], 'big'); cnt = data[i*4+3]
        if off == 0: continue
        o = off*4096
        ln = int.from_bytes(data[o:o+4], 'big'); comp = data[o+4]
        raw = data[o+5:o+4+ln]
        if comp == 2: raw = zlib.decompress(raw)
        elif comp == 1: raw = gzip.decompress(raw)
        else: continue
        yield nbtlib.File.parse(io.BytesIO(raw))

def blocks(chunk):
    """yields (section_y, palette list of (name, props), indices list of 4096)"""
    for sec in chunk.get('sections', []):
        bs = sec.get('block_states')
        if bs is None: continue
        pal = [(str(p['Name']), {str(k): str(v) for k, v in p.get('Properties', {}).items()}) for p in bs['palette']]
        if len(pal) == 1:
            yield int(sec['Y']), pal, None
            continue
        bits = max(4, math.ceil(math.log2(len(pal))))
        per = 64 // bits
        mask = (1 << bits) - 1
        idx = []
        for l in bs['data']:
            v = int(l) & ((1 << 64) - 1)
            for k in range(per):
                if len(idx) >= 4096: break
                idx.append((v >> (k * bits)) & mask)
        yield int(sec['Y']), pal, idx
