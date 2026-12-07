#!/usr/bin/env python3
"""M3's third set: the simulator scored on a log of play, run by run.

    python3 play.py LOG.jsonl [--from LINE] [--tries N]

LOG is her outcome log, for the lead's world the copy with its positions shifted (shift_outcomes.py). Every run of a
routine that has a begin line (0.26.6 or later) and whose routine is defined in the log is tried N times (default
200): her beliefs are her begin line as it stands, the numbers are the record of her lines before that run, no world
is handed in. --from leaves out runs that began before that line of the file (they still feed the record).

A run her master stopped is listed and left out of the scores. Scored as m3.py scores a test-world folder.
"""
import json
import os
import statistics
import subprocess
import sys
import tempfile

import conform
from m3 import quantile


def score(log, first, tries):
    hers = []
    for n, line in enumerate(open(log, encoding="utf-8"), 1):
        if line.strip():
            o = json.loads(line)
            o["_line"] = n
            hers.append(o)
    defs = {o["hash"]: o for o in hers if o.get("kind") == "def"}
    begins = {o["in"]: o for o in hers if o.get("kind") == "begin"}
    steps, mod, version = {}, "", {}
    for o in hers:
        if o.get("kind") == "version":
            mod = o.get("mod", "")
        if o.get("kind") == "step":
            steps.setdefault(o.get("in"), []).append(o)
        if o.get("kind") == "begin":
            version[o["in"]] = mod
    runs = [o for o in hers if o.get("kind") == "run" and o["id"] in begins and o.get("hash") in defs and begins[o["id"]]["_line"] >= first]
    rows = []
    classpath = open(os.path.join(conform.HERE, "out", "classpath.txt")).read().strip()
    for h in sorted({r["hash"] for r in runs}):
        mine = [r for r in runs if r["hash"] == h]
        cases = []
        for k, run in enumerate(mine):
            b = {key: v for key, v in begins[run["id"]].items() if key != "_line"}
            b["mod"] = version[run["id"]]  # which way of looking and working holds (the 60-tick look was 0.26.6's alone)
            cases.append({"name": run["id"], "seed": (k + 1) * 100000, "before": b["t"], "beliefs": b})
        with tempfile.TemporaryDirectory() as tmp:
            routine, jobfile, out = (os.path.join(tmp, f) for f in ("routine.json", "job.json", "imagined.jsonl"))
            open(routine, "w", encoding="utf-8").write(defs[h]["json"])
            json.dump({"routine": routine, "also": "", "numbers": conform.NUMBERS, "record": log, "tries": tries, "cases": cases}, open(jobfile, "w", encoding="utf-8"))
            done = subprocess.run(["java", "-cp", classpath, "local.maidbrain.sim.Main", jobfile, out], capture_output=True, text=True)
            if done.returncode != 0:
                raise SystemExit("the simulator failed on %s:\n%s" % (defs[h]["routine"], done.stderr[-2000:]))
            imagined = conform.read(out)
        by = {}
        for o in imagined:
            by.setdefault((o.get("case"), o.get("try", 0)), []).append(o)
        for run in mine:
            real = [conform.signature(o) for o in steps.get(run["id"], [])]
            ticks, ends, same, moved, shapes = [], 0, 0, {}, {}
            for t in range(tries):
                tried = by[(run["id"], t)]
                r = next(o for o in tried if o.get("kind") == "run")
                ends += r["outcome"] == "done"
                sig = [conform.signature(o) for o in tried if o.get("kind") == "step"]
                same += real == sig
                shapes[tuple(sig)] = shapes.get(tuple(sig), 0) + 1
                ticks.append(r["ticks"])
                for item, n in ((r.get("items") or {}).get("stored") or {}).items():
                    moved.setdefault(item, [0] * tries)[t] = n
            stored = (run.get("items") or {}).get("stored") or {}
            items = {}
            for item in sorted(set(moved) | set(stored)):
                xs = moved.get(item, [0] * tries)
                items[item] = (stored.get(item, 0), statistics.median(xs), quantile(xs, 0.1), quantile(xs, 0.9))
            modes = [m for m in (begins[run["id"]].get("mode"), run.get("mode")) if m]  # 0.26.9: as it began, as it ended
            rows.append({"line": begins[run["id"]]["_line"], "routine": run["routine"], "as": run.get("as", ""), "mod": version[run["id"]], "outcome": run["outcome"],
                         "mode": "" if not modes else modes[0] if len(set(modes)) == 1 else " to ".join(modes),
                         "why": (run.get("why") or {}).get("key", ""), "p": ends / tries, "same": same / tries, "ticks": run["ticks"],
                         "said": statistics.median(ticks), "lo": quantile(ticks, 0.1), "hi": quantile(ticks, 0.9), "items": items,
                         "most": max(shapes, key=shapes.get), "real": real})
    return sorted(rows, key=lambda r: r["line"])


def table(rows, tries):
    for r in rows:
        print("line %4d %s (%s, %s%s): %s%s, said %.2f to end well; her steps in %3.0f%%; took %5d, said %6.0f (%.0f to %.0f); %s" % (
            r["line"], r["routine"], r["as"], r["mod"], ", " + r["mode"] if r["mode"] else "", r["outcome"], " (%s)" % r["why"] if r["why"] else "", r["p"], 100 * r["same"], r["ticks"], r["said"], r["lo"], r["hi"],
            "; ".join("%s %d, said %.0f (%.0f to %.0f)" % (i.split(":")[-1], v[0], v[1], v[2], v[3]) for i, v in r["items"].items())))
        if r["same"] <= 0.5:
            print("            hers:  %s" % " > ".join("%s %s %s" % (s[0], s[1], s[2]) for s in r["real"]))
            print("            tries: %s" % " > ".join("%s %s %s" % (s[0], s[1], s[2]) for s in r["most"]))
    rs = [r for r in rows if r["outcome"] != "stopped"]
    if not rs:
        return
    off = [abs(r["said"] - r["ticks"]) / max(1, r["ticks"]) for r in rs]
    its = [(v[0], v[2], v[3]) for r in rs for v in r["items"].values()]
    print("%d runs scored (%d her master stopped, left out), %d tries each" % (len(rs), len(rows) - len(rs), tries))
    print("  ends well, Brier: %.3f" % statistics.mean((r["p"] - (1 if r["outcome"] == "done" else 0)) ** 2 for r in rs))
    print("  most tries take her steps: %d of %d" % (sum(r["same"] > 0.5 for r in rs), len(rs)))
    print("  length: the tries' middle off by %.1f%% in the middle, %.0f%% at worst" % (100 * statistics.median(off), 100 * max(off)))
    print("  length inside the range of 8 in 10 tries: %d of %d" % (sum(r["lo"] - 0.5 <= r["ticks"] <= r["hi"] + 0.5 for r in rs), len(rs)))
    print("  put away inside its range: %d of %d" % (sum(lo <= real <= hi for real, lo, hi in its), len(its)))


def main(argv):
    flags = {"--from": "1", "--tries": "200"}
    logs, i = [], 0
    while i < len(argv):
        if argv[i] in flags:
            flags[argv[i]] = argv[i + 1]
            i += 2
        else:
            logs.append(argv[i])
            i += 1
    table(score(logs[0], int(flags["--from"]), int(flags["--tries"])), int(flags["--tries"]))


if __name__ == "__main__":
    main(sys.argv[1:])
