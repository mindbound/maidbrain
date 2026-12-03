#!/usr/bin/env python3
"""What the test world's truth file says of the Field's growth (scene `field-growth`, Core's `TestWorldField`).

    python3 field_truth.py RUN_FOLDER_OR_truth.jsonl

Beside Core's `tools/testworld/summarize_field.py` (stages gained by variant), this takes the two kinds of growth apart:

  by itself      a `change` whose cause is `random_tick`: how many, by the stage the crop was at, against the time
                 crops spent at that stage (from the samples): a rate for each stage
  by butterflies a `change` with another cause: gathered into bursts (changes within 40 ticks of each other), with
                 where a burst began and ended, and how many bursts there were for each butterfly spawned and for
                 the time butterflies were counted near the field

It also gives the field's own part for each variant from the `round_end` counts: random ticks that reached a crop in
a game day, how many grew one, and the time a stage takes at that rate (the table for a run over many solar terms).

A round's length is taken from `t` (game time): `round_start.tick` is the round before's last tick from the second
round on (2026-12-03).
"""
import json
import os
import statistics
import sys
from collections import Counter, OrderedDict, defaultdict

BURST_GAP = 40


def load(path):
    if os.path.isdir(path):
        path = os.path.join(path, "truth.jsonl")
    rounds = OrderedDict()
    with open(path, encoding="utf-8") as fh:
        for text in fh:
            if not text.strip():
                continue
            o = json.loads(text)
            if o["kind"] == "round_start":
                rounds[o["round"]] = {"start": o, "samples": [], "changes": [], "end": None}
            elif o["kind"] == "round_end":
                rounds[o["round"]]["end"] = o
            elif o["kind"] == "sample":
                rounds[o["round"]]["samples"].append(o)
            elif o["kind"] == "change":
                rounds[o["round"]]["changes"].append(o)
    return [r for r in rounds.values() if r["end"] is not None]


def parts(variant):
    term, sprinkler, b = [x.strip() for x in variant.split(",")]
    return term, sprinkler == "sprinkler", int(b.split()[0])


def bursts(changes):
    out, cur = [], []
    for c in changes:
        if c.get("cause") == "random_tick":
            continue
        if cur and c["t"] - cur[-1]["t"] <= BURST_GAP:
            cur.append(c)
        else:
            if cur:
                out.append(cur)
            cur = [c]
    if cur:
        out.append(cur)
    return out


def main():
    if len(sys.argv) != 2:
        print(__doc__)
        return 2
    rounds = load(sys.argv[1])
    print("%d rounds" % len(rounds))

    by = OrderedDict()
    own = OrderedDict()
    for r in rounds:
        a, b = r["start"], r["end"]
        by.setdefault(a["variant"], []).append((sum(b["ages"]) - sum(a["ages"])) / len(a["ages"]) * 5000.0 / (b["t"] - a["t"]))
        o = own.setdefault(a["variant"], [0, 0, 0, 0])
        o[0] += b["t"] - a["t"]
        o[1] += len(a["ages"]) * (b["t"] - a["t"])
        o[2] += b.get("random_ticks_at_crops", 0)
        o[3] += b.get("random_tick_growths", 0)
    print("\nStages gained a crop in 5,000 ticks (mean, spread over the rounds):")
    for v, g in by.items():
        print("  %-46s %.2f ± %.2f" % (v, statistics.mean(g), statistics.stdev(g) if len(g) > 1 else 0.0))

    print("\nThe field's own part by variant: random ticks that reached a crop in a game day, how many grew one, and")
    print("the time one stage takes a crop at that rate (over all crops, ripe ones too: with butterflies about, go by")
    print("the rates by stage below):")
    for v, (ticks, crop_ticks, asked, grew) in own.items():
        days = ticks / 24000.0
        print("  %-46s %6.0f reached, %5.1f grew (%s); a stage in %s ticks" % (
            v, asked / days, grew / days, "%.0f%%" % (100.0 * grew / asked) if asked else "-",
            "%d" % round(crop_ticks / grew) if grew else "more than %d" % crop_ticks))

    print("\nBy itself (random ticks): growths for 1,000 ticks a crop spent at each stage, 0 to 6; the count behind each")
    for term in sorted({parts(r["start"]["variant"])[0] for r in rounds}):
        for spr in (True, False):
            grow, at, step = Counter(), Counter(), Counter()
            for r in rounds:
                t, s, _ = parts(r["start"]["variant"])
                if (t, s) != (term, spr):
                    continue
                every = r["samples"][1]["t"] - r["samples"][0]["t"] if len(r["samples"]) > 1 else 200
                for smp in r["samples"]:
                    for age in smp["ages"]:
                        at[age] += every
                for c in r["changes"]:
                    if c.get("cause") == "random_tick":
                        grow[c["from"]] += 1
                        step[c["to"] - c["from"]] += 1
            if not at:
                continue
            under = sum(at[s] for s in range(7))
            print("  %-16s %-13s %s   all: %.3f (a stage in %d ticks); steps of one stage: %d of %d" % (
                term, "sprinkler" if spr else "no sprinkler",
                " ".join("%.3f(%d)" % (1000.0 * grow[s] / at[s] if at[s] else 0.0, grow[s]) for s in range(7)),
                1000.0 * sum(grow.values()) / under, under / max(1, sum(grow.values())), step[1], sum(step.values())))

    allb = []
    per = defaultdict(lambda: [0, 0, 0])
    after = []
    for r in rounds:
        term, _, n = parts(r["start"]["variant"])
        if n == 0:
            continue
        bs = bursts(r["changes"])
        allb += bs
        every = r["samples"][1]["t"] - r["samples"][0]["t"] if len(r["samples"]) > 1 else 200
        k = per[(term, n)]
        k[0] += len(bs)
        k[1] += sum(s.get("butterflies_near", 0) for s in r["samples"]) * every
        k[2] += 1
        if bs:
            after.append((bs[0][0]["t"] - r["start"]["t"], bs[-1][-1]["t"] - r["start"]["t"]))
    if allb:
        changes = [c for b in allb for c in b]
        print("\nBy butterflies: %d changes in %d bursts; the nearest butterfly at most %.1f blocks off" % (
            len(changes), len(allb), max(c.get("butterfly_dist", 0) for c in changes)))
        print("  a change's size in stages:", dict(sorted(Counter(c["to"] - c["from"] for c in changes).items())))
        print("  a burst began at stage:  ", dict(sorted(Counter(b[0]["from"] for b in allb).items())))
        print("  a burst ended at stage:  ", dict(sorted(Counter(max(c["to"] for c in b) for b in allb).items())))
        print("  bursts on one crop: %d of %d; that left a crop ripe: %d; that took a crop from stage 0 to ripe: %d" % (
            sum(1 for b in allb if len({c["crop"] for c in b}) == 1), len(allb),
            sum(1 for b in allb if any(c["to"] == 7 for c in b)),
            sum(1 for b in allb if b[0]["from"] == 0 and any(c["to"] == 7 for c in b))))
        for (term, n), (nb, near, nr) in sorted(per.items()):
            print("  %-16s %d spawned a round: %.1f bursts a round, %.1f a butterfly; %.2f for 1,000 ticks a butterfly was counted near" % (
                term, n, nb / nr, nb / nr / n, 1000.0 * nb / max(1, near)))
        print("  after a round began: the first burst at %d ticks in the middle, the last at %d (at most %d)" % (
            statistics.median(a for a, _ in after), statistics.median(b for _, b in after), max(b for _, b in after)))

    print("\nRipe crops 5,000 ticks into a round, by variant (each round):")
    for v in by:
        ripe = []
        for r in rounds:
            if r["start"]["variant"] == v:
                s = next((x for x in r["samples"] if x["t"] - r["start"]["t"] >= 5000), None)
                if s:
                    ripe.append(s["stages"][-1])
        print("  %-46s %s" % (v, ripe))
    return 0


if __name__ == "__main__":
    sys.exit(main())
