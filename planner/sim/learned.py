#!/usr/bin/env python3
"""M2's check on the test world: tries whose numbers are the record's, learned from the runs before in the same folder.

    python3 learned.py RUN_FOLDER [RUN_FOLDER ...] [--also FOLDER] [--tries N]

As conform.py, it gives a try the truth as her beliefs and lets what changed by itself happen at its tick. What is
new: the numbers. Each run is tried N times (default 20) with numbers drawn from the record of her own lines
written before that run began, so a run is never said from itself; a folder's first run has no record and runs on
the stand-ins. Then it sets against her real run: whether most tries take her steps, how long the tries take (their
middle, and the range that holds 8 in 10 of them), and how much Wheat they put away.

These folders were read before the simulator was written, so this says the learning works; it is no test of
foretelling (the design's section 10, the first of the three sets).
"""
import json
import os
import statistics
import subprocess
import sys
import tempfile

import conform

WHEAT = conform.WHEAT


def quantile(xs, p):
    xs = sorted(xs)
    at = p * (len(xs) - 1)
    lo, hi = int(at), min(len(xs) - 1, int(at) + 1)
    return xs[lo] + (xs[hi] - xs[lo]) * (at - lo)


def main(argv):
    also = argv[argv.index("--also") + 1] if "--also" in argv else None
    tries = int(argv[argv.index("--tries") + 1]) if "--tries" in argv else 20
    skip = {i + 1 for i, a in enumerate(argv) if a in ("--also", "--tries")}
    folders = [a for i, a in enumerate(argv) if not a.startswith("--") and i not in skip]
    classpath = open(os.path.join(conform.HERE, "out", "classpath.txt")).read().strip()
    rows = []
    for folder in folders:
        job, runs, steps = conform.job_for(folder, also)
        if job["also"] and not os.path.isdir(job["also"]):
            print("%s: the folder of called routines is not here (%s); pass --also" % (os.path.basename(folder), job["also"]))
            continue
        job["record"] = next(os.path.join(folder, f) for f in sorted(os.listdir(folder)) if f.startswith("outcomes-"))
        job["tries"] = tries
        for k, case in enumerate(job["cases"]):
            case["before"] = case["beliefs"]["t"]
            case["seed"] = (k + 1) * 1000
        with tempfile.TemporaryDirectory() as tmp:
            routine = os.path.join(tmp, "routine.json")
            open(routine, "w", encoding="utf-8").write(job.pop("routine_text"))
            job["routine"] = routine
            jobfile, out = os.path.join(tmp, "job.json"), os.path.join(tmp, "imagined.jsonl")
            json.dump(job, open(jobfile, "w", encoding="utf-8"))
            done = subprocess.run(["java", "-cp", classpath, "local.maidbrain.sim.Main", jobfile, out], capture_output=True, text=True)
            if done.returncode != 0:
                print("%s: the simulator failed:\n%s" % (os.path.basename(folder), done.stderr[-2000:]))
                continue
            imagined = conform.read(out)
        by = {}
        for o in imagined:
            by.setdefault((o.get("case"), o.get("try", 0)), []).append(o)
        for k, case in enumerate(job["cases"]):
            real_run, real_steps = runs[k], steps.get(runs[k]["id"], [])
            a = [conform.signature(o) for o in real_steps]
            ticks, wheat, same = [], [], 0
            for t in range(tries):
                mine = by.get((case["name"], t), [])
                run = next(o for o in mine if o.get("kind") == "run")
                same += a == [conform.signature(o) for o in mine if o.get("kind") == "step"]
                ticks.append(run["ticks"])
                wheat.append(((run.get("items") or {}).get("stored") or {}).get(WHEAT, 0))
            real_wheat = ((real_run.get("items") or {}).get("stored") or {}).get(WHEAT, 0)
            rows.append({"folder": os.path.basename(folder), "run": k + 1, "same": same, "ticks": real_run["ticks"], "said": statistics.median(ticks),
                         "lo": quantile(ticks, 0.1), "hi": quantile(ticks, 0.9), "wheat": real_wheat, "wheat_said": statistics.median(wheat),
                         "wheat_lo": quantile(wheat, 0.1), "wheat_hi": quantile(wheat, 0.9), "done": real_run.get("outcome") == "done"})
    if not rows:
        return
    print("%d runs of %d folders, %d tries each; numbers from the lines before each run" % (len(rows), len({r["folder"] for r in rows}), tries))
    print("%-22s %5s %12s %16s %14s %10s %14s %12s" % ("runs", "count", "most tries", "length within", "middle off by", "inside its", "Wheat inside", "Wheat middle"))
    print("%-22s %5s %12s %16s %14s %10s %14s %12s" % ("", "", "take her steps", "10% (middle)", "(middle, %)", "8 in 10", "its 8 in 10", "minus hers"))
    for name, pick in (("a folder's first", lambda r: r["run"] == 1), ("its second", lambda r: r["run"] == 2), ("its third and later", lambda r: r["run"] >= 3), ("all", lambda r: True)):
        rs = [r for r in rows if pick(r)]
        if not rs:
            continue
        off = [abs(r["said"] - r["ticks"]) / max(1, r["ticks"]) for r in rs]
        print("%-22s %5d %12d %16d %14.1f %10d %14d %12.1f" % (
            name, len(rs), sum(r["same"] * 2 > tries for r in rs), sum(x <= 0.10 for x in off), 100 * statistics.median(off),
            sum(r["lo"] - 0.5 <= r["ticks"] <= r["hi"] + 0.5 for r in rs), sum(r["wheat_lo"] <= r["wheat"] <= r["wheat_hi"] for r in rs),
            statistics.mean(r["wheat_said"] - r["wheat"] for r in rs)))
    if "--rows" in argv:
        for r in rows:
            print("  %s run %2d: steps %2d/%d  took %5d  said %7.1f (%.0f to %.0f)  wheat %2d said %4.1f (%.0f to %.0f)" % (
                r["folder"][-8:], r["run"], r["same"], tries, r["ticks"], r["said"], r["lo"], r["hi"], r["wheat"], r["wheat_said"], r["wheat_lo"], r["wheat_hi"]))


if __name__ == "__main__":
    main(sys.argv[1:])
