#!/usr/bin/env python3
"""The first step models, tried on her outcome log line by line.

    python3 backtest_steps.py OUTCOMES.jsonl [--unmarked N=VERSION,...] [--all]

For every step line it says, from the lines BEFORE it only, how long the step would take, and for a Take whether she
would get what was asked; then it reads the line and scores what it said. The models are the ones of
planner/step-models.md, in their simplest form:

  walk        her pathfinder's estimate for this walk (the line's `walk.expected`: a simulator gets it by asking the
              pathfinder) plus what her walks have cost over the estimate before, taken from the closest case there
              is: the same route under the same version of the mod, else walks to the same place under it, else what
              the same route took under any version, else all her walks under this version, else the estimate alone,
              else her usual pace over the straight-line distance. "Her master" and "home" count as places of their
              own. The version matters because the estimate changed with 0.24.5, 0.24.7 and 0.24.9.
  containers  after the walk: what the same kind of step took the last time at the same place with as many containers
              opened; before there is one, 18 ticks and 30 for each container after the first. A Take opens one
              container when she believes it holds what was asked, else all she knows there; a Store all of them.
  Work as     the time asked and a tick; Wheat for a Farm task = the crops ripe as she begins (the line's `crops.ripe`)
  stay        the time asked;  look around  60 ticks;  accompany  1,000 ticks
  Take        she gets what was asked if she believes at least that much is there
  a run       its steps and what the same routine (or kind of errand) took over its steps the last time, else a tick
              a step

What this is worth: each number is said from earlier lines only, but the models themselves were chosen after reading
these very lines. A hit here says the models are not contradicted; only lines written after them can say more.

The file is of play and holds the base's coordinates: it is read where it lies and stays out of git.
"""
import argparse
import json
import statistics
import sys
from collections import defaultdict

TO_MASTER = {"come_to_master", "hand_over", "follow", "accompany", "lead"}
FIXED = {"look_around": 60, "accompany": 1000}


def load(path, unmarked):
    lines, mod = [], None
    with open(path, encoding="utf-8") as fh:
        for n, text in enumerate(fh, 1):
            if not text.strip():
                continue
            o = json.loads(text)
            if o.get("kind") == "version":
                mod = o.get("mod")
            said = [v for first, v in unmarked if n >= first]
            o["_n"], o["_mod"] = n, mod or (said[-1] if said else "unmarked")
            lines.append(o)
    return lines


def med(values):
    return statistics.median(values)


def to_of(o):
    """Where the walk goes: a place, or her master, or home."""
    if o.get("place"):
        return o["place"]
    if o.get("op") in TO_MASTER:
        return "@master"
    return "@home" if o.get("op") == "return" else None


def opened_said(o):
    """How many containers she will open, by our own rules (world/ContainerSteps)."""
    known = max(1, o.get("known", 1))
    if o.get("op") == "take":
        kinds = o.get("kinds", [])
        if kinds and all(k.get("asked", 0) > 0 and k.get("believed", 0) >= k["asked"] for k in kinds):
            return 1
    return known


class Models:
    """What she has learned so far; fed one line at a time, after it was predicted."""

    def __init__(self):
        self.route = defaultdict(list)     # (version, from, to) -> actual - expected
        self.dest = defaultdict(list)      # (version, to) -> actual - expected
        self.took = defaultdict(list)      # (from, to), both places -> actual, any version
        self.any_walk = defaultdict(list)  # version -> actual - expected
        self.pace = []                     # ticks a block, straight line, walks of 8 blocks and more
        self.after = {}                    # (word, place, opened) -> ticks after the walk, the last time
        self.over = {}                     # routine hash or errand kind -> run ticks over its steps', the last time

    def walk(self, o):
        w = o.get("walk")
        if not w:
            return 0, "no walk"
        ver, frm, to = o["_mod"], w.get("from"), to_of(o)
        e = w.get("expected") if not w.get("partial") else None
        if e is not None and frm and to and self.route[(ver, frm, to)]:
            return e + med(self.route[(ver, frm, to)]), "same route"
        if e is not None and to and self.dest[(ver, to)]:
            return e + med(self.dest[(ver, to)]), "same place"
        if frm and o.get("place") and self.took[(frm, o["place"])]:
            return med(self.took[(frm, o["place"])]), "route, older version"
        if e is not None and self.any_walk[ver]:
            return e + med(self.any_walk[ver]), "all her walks"
        if e is not None:
            return e, "estimate alone"
        if w.get("dist", 0) > 0 and self.pace:
            return w["dist"] * med(self.pace), "pace"
        return None, "nothing to go by"

    def after_walk(self, o):
        op = o.get("op")
        if "opened" in o:
            n = opened_said(o)
            last = self.after.get((op, o.get("place"), n))
            return (last, "as last time") if last is not None else (18 + 30 * (n - 1), "18 and 30")
        if op == "work_as":
            return o.get("asked", 0) + 1, "as asked"
        if op == "stay":
            return o.get("asked", 0), "as asked"
        if op in FIXED:
            return FIXED[op], "fixed"
        return 0, ""

    def learn(self, o):
        w = o.get("walk")
        if w and w.get("short") == 0 and w.get("actual", 0) > 0 and o.get("paused", 0) == 0:
            ver, frm, to = o["_mod"], w.get("from"), to_of(o)
            if w.get("expected") is not None and not w.get("partial"):
                d = w["actual"] - w["expected"]
                self.any_walk[ver].append(d)
                if to:
                    self.dest[(ver, to)].append(d)
                    if frm:
                        self.route[(ver, frm, to)].append(d)
            if frm and o.get("place"):
                self.took[(frm, o["place"])].append(w["actual"])
            if w.get("dist", 0) >= 8:
                self.pace.append(w["actual"] / w["dist"])
        if "opened" in o and o.get("outcome") == "done" and o.get("paused", 0) == 0:
            self.after[(o.get("op"), o.get("place"), o["opened"])] = o["ticks"] - (w["actual"] if w else 0)


def spread(e):
    a = sorted(abs(x) for x in e)
    return "n %3d  median %+6.1f  half within %5.1f  nine in ten within %5.1f  worst %5.1f" % (
        len(e), statistics.median(e), statistics.median(a), a[min(len(a) - 1, int(0.9 * len(a)))], a[-1])


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("path")
    ap.add_argument("--unmarked", default="", metavar="N=VERSION,...")
    ap.add_argument("--all", action="store_true", help="print every step, not only the summary")
    args = ap.parse_args()
    unmarked = sorted((int(a), b) for a, b in (x.split("=") for x in args.unmarked.split(",") if x.strip()))
    lines = load(args.path, unmarked)
    m = Models()
    errs = defaultdict(list)
    by_parent = defaultdict(list)
    n_steps = defaultdict(int)
    takes, farms, opened = [], [], []
    for o in lines:
        if o.get("kind") in ("run", "errand"):
            st = by_parent.get(o.get("id"), [])
            key = o.get("hash") or o.get("errand")
            if o.get("outcome") == "done" and st and len(st) == n_steps[o.get("id")]:
                steps_said, steps_was = sum(t for _, t in st), sum(s["ticks"] for s, _ in st)
                over = m.over.get(key, len(st))
                fixed = sum(s["ticks"] for s, _ in st if s.get("op") in ("work_as", "stay", "accompany", "look_around"))
                o["_said"] = (steps_said + over, fixed, "as last time" if key in m.over else "a tick a step")
                errs["run or errand"].append(steps_said + over - o["ticks"])
                m.over[key] = o["ticks"] - steps_was
            continue
        if o.get("kind") != "step":
            continue
        n_steps[o.get("in")] += 1
        clean = o.get("paused", 0) == 0 and o.get("outcome") == "done"
        wt, how = m.walk(o)
        at, how2 = m.after_walk(o)
        total = None if wt is None else wt + at
        w = o.get("walk")
        if "opened" in o and o.get("paused", 0) == 0:
            opened.append(opened_said(o) == o["opened"])
        if clean and total is not None:
            if w and w.get("short") == 0:
                errs["walk, by " + how].append(wt - w["actual"])
                errs["walk"].append(wt - w["actual"])
            if "opened" in o:
                errs["containers, " + how2].append(at - (o["ticks"] - (w["actual"] if w else 0)))
            errs["step"].append(total - o["ticks"])
            by_parent[o.get("in")].append((o, total))
        if o.get("op") == "take" and o.get("paused", 0) == 0:
            for k in o.get("kinds", []):
                if k.get("asked", 0) > 0:
                    takes.append((k.get("believed", 0) >= k["asked"], k.get("moved", 0) >= k["asked"]))
        if o.get("op") == "work_as" and o.get("task", "").endswith(":farm") and isinstance(o.get("crops"), dict):
            farms.append((o["_n"], o["crops"]["ripe"], (o.get("gain") or {}).get("minecraft:wheat", 0),
                          (o.get("gain") or {}).get("minecraft:wheat_seeds", 0), (o.get("master") or {}).get("nearest"), o.get("bag_left")))
        if args.all:
            print("%3d %-8s %-14s %-36s said %s  was %4d   %s%s%s" % (
                o["_n"], o["_mod"], o.get("op"), o.get("what", "")[:36], "%5.0f" % total if total is not None else "    ?", o["ticks"],
                how, "; " + how2 if how2 else "", "" if clean else "  [not scored: %s]" % ("set aside" if o.get("paused", 0) else o.get("outcome"))))
        m.learn(o)

    print("Steps scored (done, never set aside): %d.  Said minus was, in ticks:" % len(errs["step"]))
    for name in sorted(errs):
        print("  %-32s %s" % (name, spread(errs[name])))
    print("\nRuns and errands (done, every step scored): said against the ticks they took; and without their fixed waits")
    for o in lines:
        if "_said" in o:
            said, fixed, how = o["_said"]
            rest = max(1, o["ticks"] - fixed)
            print("  %3d %-7s %-24s said %5.0f  was %5d  (%+5.1f%%)   without the waits: %+5.1f%% of %4d   %s" % (
                o["_n"], o["kind"], (o.get("routine") or o.get("errand"))[:24], said, o["ticks"], 100.0 * (said - o["ticks"]) / max(1, o["ticks"]),
                100.0 * (said - o["ticks"]) / rest, rest, how))
    print("\nContainers opened, said by our own rules: right in %d of %d steps" % (sum(opened), len(opened)))
    print("Takes of a counted kind: %d; \"she gets it if she believes it is there\" was right in %d (said yes %d times)" % (
        len(takes), sum(1 for b, g in takes if b == g), sum(1 for b, _ in takes if b)))
    print("Farm: Wheat said (the crops ripe as she begins) against Wheat gained; seeds gained for each Wheat")
    for n, ripe, wheat, seeds, near, touched in farms:
        print("  line %3d  said %2d  was %2d   seeds %3d (%.2f a Wheat)%s%s" % (
            n, ripe, wheat, seeds, seeds / wheat if wheat else 0.0,
            "" if near is None else "   her master seen %d blocks off" % near, "   her bag was touched" if touched else ""))
    w, s = sum(f[2] for f in farms), sum(f[3] for f in farms)
    if w:
        print("  all together: %d seeds for %d Wheat, %.2f a Wheat" % (s, w, s / w))
    return 0


if __name__ == "__main__":
    sys.exit(main())
