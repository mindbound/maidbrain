#!/usr/bin/env python3
"""The field-growth scene's results by variant: python3 summarize_field.py run-testworld/runs/field-growth-<stamp>.

Per variant (term, sprinkler, butterflies): rounds; stages gained per crop over a round, and per crop per 5,000 ticks
(about the time between two of her harvests in play); how many by random ticks and how many otherwise (a butterfly's
growCrops, which fires no CropGrowEvent); random ticks that reached a crop and the share that grew it; farmland moisture
at the end; butterflies near the field on average.
"""
import json, sys, statistics as st
from collections import defaultdict

path = sys.argv[1].rstrip('/') + '/truth.jsonl'
ends, samples = defaultdict(list), defaultdict(list)
crops = 24
for line in open(path):
    o = json.loads(line)
    if o['kind'] == 'round_end':
        ends[o['variant']].append(o)
        crops = len(o['ages'])
    elif o['kind'] == 'sample':
        samples[o['variant']].append(o)

def fmt(xs):
    return f"{st.mean(xs):.2f}" + (f" ± {st.stdev(xs):.2f}" if len(xs) > 1 else "")

print(f"{'variant':45} {'n':>2} {'stages/crop':>13} {'per 5000 t':>12} {'random':>7} {'other':>6} {'ticks@crop':>10} {'grew%':>6} {'moist':>5} {'flies':>5}")
for v, rs in ends.items():
    ticks = rs[0]['tick']
    per = [r['stages_gained'] / crops for r in rs]
    per5 = [p * 5000 / ticks for p in per]
    rnd = [r['random_tick_growths'] for r in rs]
    oth = [r['other_growths'] for r in rs]
    asked = [r.get('random_ticks_at_crops', 0) for r in rs]
    grew = 100 * sum(rnd) / max(1, sum(asked))
    moist = st.mean(st.mean(r['moisture']) for r in rs)
    flies = st.mean(s.get('butterflies_near', 0) for s in samples[v]) if samples[v] else 0
    print(f"{v:45} {len(rs):>2} {fmt(per):>13} {fmt(per5):>12} {st.mean(rnd):>7.1f} {st.mean(oth):>6.1f} {st.mean(asked):>10.1f} {grew:>5.0f}% {moist:>5.1f} {flies:>5.1f}")
