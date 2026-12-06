#!/usr/bin/env python3
"""M3: the simulator scored on test-world runs, from what she believed as each run began.

    python3 m3.py RUN_FOLDER [...] [--train FOLDER ...] [--also FOLDER] [--tries N] [--rows]

Needs folders of 0.26.6 or later (the begin line). For each run: her beliefs are her own begin line; the numbers are
the record of her lines written before that run began, with the logs of the --train folders read whole before them
(what she had logged before this world); no world is handed in, each try draws its own from her beliefs and the
record. The truth file is not read. Each run is tried N times (default 200) and set against what then happened.

Scored as the design's section 10 says:
  - whether the run ends well: the tries' share against what happened, as a Brier score;
  - its length: the tries' middle against the ticks it took, and whether those lie inside the range of 8 in 10 tries;
  - what was put away, by item: whether it lies inside the tries' range;
  - its steps: whether most tries take the steps she took, with the outcomes they had.
"""
import json
import os
import statistics
import subprocess
import sys
import tempfile

import conform


def quantile(xs, p):
    xs = sorted(xs)
    at = p * (len(xs) - 1)
    lo, hi = int(at), min(len(xs) - 1, int(at) + 1)
    return xs[lo] + (xs[hi] - xs[lo]) * (at - lo)


def log_of(folder):
    return next(os.path.join(folder, f) for f in sorted(os.listdir(folder)) if f.startswith("outcomes-"))


def score(folder, also, train, tries):
    job, runs, steps = conform.job_for(folder, also)
    hers = conform.read(log_of(folder))
    begins = {o["in"]: o for o in hers if o.get("kind") == "begin"}
    job["record"] = log_of(folder)
    job["records"] = [log_of(t) for t in train]
    job["tries"] = tries
    job["cases"] = []
    for k, run in enumerate(runs):
        b = begins.get(run["id"])
        if b is None:
            continue
        mod = (json.load(open(os.path.join(folder, "manifest.json"), encoding="utf-8")).get("mods") or {}).get("maidbrain", "0.26.6")
        job["cases"].append({"name": "run %d" % (k + 1), "seed": (k + 1) * 100000, "before": b["t"], "beliefs": dict(b, mod=mod)})
    with tempfile.TemporaryDirectory() as tmp:
        routine = os.path.join(tmp, "routine.json")
        open(routine, "w", encoding="utf-8").write(job.pop("routine_text"))
        job["routine"] = routine
        jobfile, out = os.path.join(tmp, "job.json"), os.path.join(tmp, "imagined.jsonl")
        json.dump(job, open(jobfile, "w", encoding="utf-8"))
        classpath = open(os.path.join(conform.HERE, "out", "classpath.txt")).read().strip()
        done = subprocess.run(["java", "-cp", classpath, "local.maidbrain.sim.Main", jobfile, out], capture_output=True, text=True)
        if done.returncode != 0:
            raise SystemExit("%s: the simulator failed:\n%s" % (os.path.basename(folder), done.stderr[-2000:]))
        imagined = conform.read(out)
    by = {}
    for o in imagined:
        by.setdefault((o.get("case"), o.get("try", 0)), []).append(o)
    rows = []
    for k, run in enumerate(runs):
        name = "run %d" % (k + 1)
        if (name, 0) not in by:
            continue
        real = [conform.signature(o) for o in steps.get(run["id"], [])]
        ticks, ends, same, moved = [], 0, 0, {}
        for t in range(tries):
            mine = by[(name, t)]
            r = next(o for o in mine if o.get("kind") == "run")
            ends += r["outcome"] == "done"
            same += real == [conform.signature(o) for o in mine if o.get("kind") == "step"]
            ticks.append(r["ticks"])
            for item, n in ((r.get("items") or {}).get("stored") or {}).items():
                moved.setdefault(item, [0] * tries)[t] = n
        stored = (run.get("items") or {}).get("stored") or {}
        items = {}
        for item in sorted(set(moved) | set(stored)):
            xs = moved.get(item, [0] * tries)
            items[item] = (stored.get(item, 0), statistics.median(xs), quantile(xs, 0.1), quantile(xs, 0.9))
        rows.append({"folder": os.path.basename(folder), "run": k + 1, "done": run["outcome"] == "done", "p": ends / tries, "same": same / tries,
                     "ticks": run["ticks"], "said": statistics.median(ticks), "lo": quantile(ticks, 0.1), "hi": quantile(ticks, 0.9), "items": items})
    return rows


def table(rows, tries, show):
    print("%d runs of %d folders, %d tries each; her beliefs from her begin line, no world handed in" % (len(rows), len({r["folder"] for r in rows}), tries))
    head = ("runs", "count", "Brier, ends well", "most tries her steps", "length: middle off", "inside 8 in 10", "put away inside its range")
    print("%-20s %5s %17s %21s %19s %15s %26s" % head)
    for name, pick in (("a folder's first", lambda r: r["run"] == 1), ("its second", lambda r: r["run"] == 2), ("its third and later", lambda r: r["run"] >= 3), ("all", lambda r: True)):
        rs = [r for r in rows if pick(r)]
        if not rs:
            continue
        off = [abs(r["said"] - r["ticks"]) / max(1, r["ticks"]) for r in rs]
        its = [(v[0], v[2], v[3]) for r in rs for v in r["items"].values()]
        print("%-20s %5d %17.3f %21s %18.1f%% %15s %26s" % (
            name, len(rs), statistics.mean((r["p"] - (1 if r["done"] else 0)) ** 2 for r in rs), "%d of %d" % (sum(r["same"] > 0.5 for r in rs), len(rs)),
            100 * statistics.median(off), "%d of %d" % (sum(r["lo"] - 0.5 <= r["ticks"] <= r["hi"] + 0.5 for r in rs), len(rs)),
            "%d of %d" % (sum(lo <= real <= hi for real, lo, hi in its), len(its))))
    if show:
        for r in rows:
            print("  %s run %2d: %s, said %.2f to end well; her steps in %3.0f%%; took %5d, said %6.0f (%.0f to %.0f); %s" % (
                r["folder"][-8:], r["run"], "done" if r["done"] else "not done", r["p"], 100 * r["same"], r["ticks"], r["said"], r["lo"], r["hi"],
                "; ".join("%s %d, said %.0f (%.0f to %.0f)" % (i.split(":")[-1], v[0], v[1], v[2], v[3]) for i, v in r["items"].items())))


def main(argv):
    flags = {"--also": None, "--tries": "200"}
    train, folders, i = [], [], 0
    while i < len(argv):
        a = argv[i]
        if a in flags:
            flags[a] = argv[i + 1]
            i += 2
        elif a == "--train":
            i += 1
            while i < len(argv) and not argv[i].startswith("--"):
                train.append(argv[i])
                i += 1
        elif a == "--rows":
            i += 1
        else:
            folders.append(a)
            i += 1
    tries = int(flags["--tries"])
    rows = []
    for folder in folders:
        rows += score(folder, flags["--also"], train, tries)
    if rows:
        table(rows, tries, "--rows" in argv)


if __name__ == "__main__":
    main(sys.argv[1:])
