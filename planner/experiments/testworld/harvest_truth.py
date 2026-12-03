#!/usr/bin/env python3
"""Her harvests in the test world set against the truth (scene `harvest`, Core's `TestWorldHarvest`).

    python3 harvest_truth.py RUN_FOLDER [RUN_FOLDER ...]

A run folder holds `truth.jsonl` (the field's ages, every change of a crop with its cause, where she is) and
`outcomes-<name>.jsonl` (her own outcome log). For every Work as step of hers this sets beside each other:

  as she began   the stages she remembered (`crops.stages`) and the truth's at that tick
  as she worked  the crops that ripened (by a butterfly or by themselves), the ones she cut and when, and how long a
                 crop that ripened under her hands waited for her
  as she left    the stages she remembered (`crops_end.stages`) and the truth's, and whether what differs changed
                 after her last look (`crops_end.age`)
  what she got   Wheat against her count as she began plus the late ripe ones she cut; seeds a Wheat; `gain_at`
                 against her first and last cut

and for every run what went into and out of the containers by the truth and by her lines, and what she gained by
the truth (what her bag and the containers hold more of at the run's end) against the `gain` of her Work as line. With several folders the
harvests are gathered at the end. A step line's `t` is the game time it was written at, its end.
"""
import glob
import json
import os
import sys
from collections import Counter

RIPE = 7


def read(path):
    with open(path, encoding="utf-8") as f:
        return [json.loads(x) for x in f if x.strip()]


def counts(ages):
    c = [0] * (RIPE + 1)
    for a in ages:
        c[a] += 1
    return c


class Field:
    """The field's ages at any game time, from the first line's ages and the changes."""

    def __init__(self, truth):
        self.start = list(next(o for o in truth if "ages" in o)["ages"])
        self.changes = sorted((o for o in truth if o["kind"] == "change"), key=lambda o: o["t"])
        self.bad = 0
        for o in truth:
            if o["kind"] == "sample" and self.at(o["t"]) != o["ages"]:
                self.bad += 1

    def at(self, t):
        ages = list(self.start)
        for c in self.changes:
            if c["t"] > t:
                break
            ages[c["crop"]] = c["to"]
        return ages

    def between(self, a, b):
        return [c for c in self.changes if a < c["t"] <= b]


gathered_runs = []


def one(folder, gathered):
    truth = read(os.path.join(folder, "truth.jsonl"))
    files = sorted(glob.glob(os.path.join(folder, "outcomes-*.jsonl")))
    if not files:
        print("%s: no outcome log" % folder)
        return
    lines = read(files[0])
    field = Field(truth)
    print("== %s: %d truth lines, %d of hers; the changes rebuild %s" % (
        os.path.basename(os.path.normpath(folder)), len(truth), len(lines),
        "every sample" if not field.bad else "all but %d samples" % field.bad))

    steps = [o for o in lines if o.get("kind") == "step"]
    n = 0
    for s in steps:
        if s.get("op") != "work_as":
            continue
        n += 1
        end, begin = s["t"], s["t"] - s["ticks"]
        hers = next(iter((s.get("crops") or {}).get("stages", {}).values()), None)
        hers_end = next(iter((s.get("crops_end") or {}).get("stages", {}).values()), None)
        t0, t1 = counts(field.at(begin)), counts(field.at(end))
        during = field.between(begin, end)
        ages = field.at(begin)
        ripe_since = {i: None for i, a in enumerate(ages) if a == RIPE}     # None: ripe as she began
        cuts, waits = [], []
        for c in during:
            if c["cause"] == "her" and c["from"] == RIPE:
                since = ripe_since.pop(c["crop"], None)
                cuts.append((c["t"] - begin, c["crop"], since))
                if since is not None:
                    waits.append(c["t"] - since)
            elif c["cause"] != "her" and c["to"] == RIPE:
                ripe_since[c["crop"]] = c["t"]
        left = sorted(end - t for t in ripe_since.values() if t is not None)
        left_old = sum(1 for t in ripe_since.values() if t is None)
        late = [(w, crop) for w, crop, since in cuts if since is not None]
        gain = s.get("gain") or {}
        wheat = gain.get("minecraft:wheat", 0)
        seeds = gain.get("minecraft:wheat_seeds", 0)
        ga = s.get("gain_at") or {}
        print("\n harvest %d: began at %d, %d ticks; her memory of the field %s ticks old" % (
            n, begin, s["ticks"], (s.get("crops") or {}).get("age")))
        print("   as she began   hers %s\n                  true %s   %s" % (hers, t0, "the same" if hers == t0 else "DIFFERENT"))
        print("   ripe as she began %d; ripened as she worked %d; she cut %d of the first and %d of the second" % (
            t0[RIPE], len([c for c in during if c["cause"] != "her" and c["to"] == RIPE]),
            len(cuts) - len(late), len(late)))
        if waits:
            print("   a crop that ripened under her hands waited %s ticks for her" % ", ".join(str(w) for w in waits))
        if left or left_old:
            print("   left ripe: %d that ripened %s ticks before the end%s" % (
                len(left), ", ".join(str(x) for x in left) or "-", "; %d ripe all along" % left_old if left_old else ""))
        print("   Wheat %d = %d (her count as she began) + %d; seeds %d; cuts at worked ticks %s; gain_at %s to %s" % (
            wheat, (hers or [0] * 8)[RIPE], wheat - (hers or [0] * 8)[RIPE], seeds,
            [w for w, _, _ in cuts], ga.get("first"), ga.get("last")))
        age_end = (s.get("crops_end") or {}).get("age")
        same = hers_end == t1
        why = ""
        if not same and hers_end and age_end is not None:
            back = counts(field.at(end - age_end))
            why = " (the truth %d ticks before, at her last look: %s)" % (age_end, "hers" if back == hers_end else "not hers either")
        print("   as she left    hers %s\n                  true %s   %s%s" % (hers_end, t1, "the same" if same else "DIFFERENT", why))
        gathered.append(dict(begin_same=hers == t0, end_same=same, ripe=t0[RIPE], hers=(hers or [0] * 8)[RIPE], wheat=wheat, seeds=seeds,
                             late_cut=len(late), waits=waits, left=left, left_old=left_old, cuts=len(cuts),
                             last_cut=max([w for w, _, _ in cuts], default=None), gain_last=ga.get("last"),
                             first_cut=min([w for w, _, _ in cuts], default=None), gain_first=ga.get("first")))

    # the containers, by the truth and by her
    starts = {o["run"]: o for o in truth if o["kind"] == "run_start"}
    ends = {o["run"]: o for o in truth if o["kind"] == "run_end"}
    runs = [o for o in lines if o.get("kind") == "run"]
    print()
    for k, (r, a) in enumerate(sorted(starts.items())):
        b = ends.get(r)
        if not b or k >= len(runs):
            continue
        d = {}
        for place in a.get("containers", {}):
            for item in ("wheat", "wheat_seeds"):
                d["%s %s" % (place, item)] = b["containers"][place][item] - a["containers"][place][item]
        it = runs[k].get("items", {})
        print(" run %d: %d ticks by the truth, %d by her; the containers changed by %s; she says taken %s, stored %s" % (
            r, b.get("ticks", 0), runs[k].get("ticks", 0), {x: v for x, v in d.items() if v}, it.get("taken"), it.get("stored")))
        # what she carried over the run by the truth, against the gain her Work as lines say
        carried = {x: b["her"]["bag"][x] - a["her"]["bag"][x] for x in ("wheat", "wheat_seeds")}
        moved = {"wheat": d.get("bunker wheat", 0) + d.get("storage room wheat", 0),
                 "wheat_seeds": d.get("bunker wheat_seeds", 0) + d.get("storage room wheat_seeds", 0)}
        true_gain = {x: carried[x] + moved[x] for x in carried}
        said = {"wheat": 0, "wheat_seeds": 0}
        for s in steps:
            if s.get("op") == "work_as" and a["t"] < s["t"] <= b["t"]:
                for x in said:
                    said[x] += (s.get("gain") or {}).get("minecraft:" + x, 0)
        if true_gain != said:
            print("        GAIN: by the truth (her bag and the containers over the run) %s; her Work as line says %s" % (true_gain, said))
        gathered_runs.append(true_gain == said)

    print("\n steps (walk: estimate -> taken; then the time at the containers and how many she opened):")
    for s in steps:
        w = s.get("walk") or {}
        rest = s["ticks"] - w.get("actual", 0) if w else None
        print("   %-8s %-13s %4d   walk %s -> %s (%s plans)%s" % (
            s.get("op"), s.get("place") or "", s["ticks"], w.get("expected", "-"), w.get("actual", "-"),
            (s.get("path") or {}).get("plans", "-"),
            "   then %d with %s opened" % (rest, s.get("opened")) if s.get("opened") is not None else ""))


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        return 2
    g = []
    for folder in sys.argv[1:]:
        one(folder, g)
    if g:
        waits = sorted(w for h in g for w in h["waits"])
        left = sorted(x for h in g for x in h["left"])
        print("\n== %d harvests" % len(g))
        print(" her stages as she began were the truth's in %d; as she left in %d" % (
            sum(h["begin_same"] for h in g), sum(h["end_same"] for h in g)))
        print(" her count of ripe crops as she began was the truth's in %d" % sum(h["hers"] == h["ripe"] for h in g))
        print(" Wheat = her count as she began + the late ripe ones she cut in %d; Wheat over her count: %s" % (
            sum(h["wheat"] == h["hers"] + h["late_cut"] for h in g), dict(sorted(Counter(h["wheat"] - h["hers"] for h in g).items()))))
        print(" crops ripe as she began that she left: %d" % sum(h["left_old"] for h in g))
        print(" a crop that ripened as she worked: cut after %s ticks; left when it ripened %s ticks before the end" % (waits or "-", left or "-"))
        w, sd = sum(h["wheat"] for h in g), sum(h["seeds"] for h in g)
        print(" Wheat %d, seeds %d: %.2f a Wheat" % (w, sd, sd / w if w else 0))
        print(" runs whose gain by the truth (her bag and the containers) is what her Work as line says: %d of %d" % (
            sum(gathered_runs), len(gathered_runs)))
        both = [h for h in g if h["last_cut"] is not None and h["gain_last"] is not None]
        print(" gain_at.last less her last cut's worked tick: %s; gain_at.first less her first cut's: %s" % (
            sorted(h["gain_last"] - h["last_cut"] for h in both), sorted(h["gain_first"] - h["first_cut"] for h in both)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
