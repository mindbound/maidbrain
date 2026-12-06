#!/usr/bin/env python3
"""M1's check: given the truth as her beliefs, does a try take the steps her real run took?

    python3 conform.py RUN_FOLDER [RUN_FOLDER ...] [--also FOLDER] [--keep]

For each run of a test-world folder (scene `harvest`) it builds what she believed as the run began from the truth
file (so belief and world agree), lets what changed by itself happen at its tick (the truth's changes that were not
hers), plays the routine out once with stand-in numbers, and sets the imagined steps against her real ones: the
kind of step, the place, how it ended and why, what took a failure, and the called routine and line.

It is scaffolding for the conformance check, not the simulator: it reads her lines for the places' spots and the
routine's text, which a real prediction may not. Numbers are stand-ins; only the order and the outcomes are judged.
"""
import json
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
WHEAT, SEEDS = "minecraft:wheat", "minecraft:wheat_seeds"
# The scene's names, as the game resolves them there (scaffolding: a begin line will carry these).
NAMES = {"#c:seeds": [SEEDS], "#c:crops": [WHEAT], "wheat seeds": [SEEDS], "wheat": [WHEAT], "diamond": ["minecraft:diamond"]}
TASKS = {"farm": "touhou_little_maid:farm"}
NUMBERS = {"ticks_a_block": 3.0, "ticks_a_box": 20, "look_around": 60, "between": 1, "work_first": 20, "work_next": 10,
           "gain": {WHEAT: 1.0, SEEDS: 2.7}}
FIELD = "Field"


def read(path):
    with open(path, encoding="utf-8") as f:
        return [json.loads(x) for x in f if x.strip()]


def stages(ages, ripe=7):
    s = [0] * (ripe + 1)
    for a in ages:
        s[max(0, min(ripe, a))] += 1
    return s


def signature(o):
    return (o.get("op"), o.get("place") or "", o.get("outcome"), (o.get("why") or {}).get("key") or "",
            o.get("caught") or "", (o.get("call") or {}).get("routine") or "", o.get("line") or 0,
            "passed" if o.get("passed") else "")


# What a cut gains is a stand-in average here, so an id whose average is not a whole number is left out of the comparison.
DRAWN = {i for i, v in NUMBERS["gain"].items() if v != int(v)}


def moved(o, drawn=True):
    items = o.get("items") or {}
    out = {}
    for k, v in sorted(items.items()):
        kept = {i: n for i, n in sorted(v.items()) if drawn or i not in DRAWN}
        if k in ("taken", "stored", "given") and kept:
            out[k] = kept
    return out


def job_for(folder, also):
    manifest = json.load(open(os.path.join(folder, "manifest.json"), encoding="utf-8"))
    truth = read(os.path.join(folder, "truth.jsonl"))
    hers = read(next(os.path.join(folder, f) for f in sorted(os.listdir(folder)) if f.startswith("outcomes-")))
    definition = next(o for o in hers if o.get("kind") == "def")
    # from 0.26.6 an until that reads her eyes is looked over before it ends a Work as
    mod = tuple(int(x) for x in (manifest.get("mods") or {}).get("maidbrain", "0").split(".")[:3])
    looks = mod >= (0, 26, 6)
    runs = [o for o in hers if o.get("kind") == "run"]
    steps = {}
    for o in hers:
        if o.get("kind") == "step":
            steps.setdefault(o.get("in"), []).append(o)
    spots = {}
    for o in hers:  # where each place is: where her walks to it went
        to = (o.get("walk") or {}).get("to_at")
        if o.get("kind") == "step" and o.get("place") and to and o["place"] not in spots and o.get("op") != "stay":
            spots[o["place"]] = to
    starts = [o for o in truth if o.get("kind") == "run_start"]
    changes = [o for o in truth if o.get("kind") == "change" and o.get("cause") != "her"]
    cases = []
    for k, start in enumerate(starts):
        if k >= len(runs):
            break
        places = {}
        world = {}
        for name, c in (start.get("containers") or {}).items():
            inside = {i: n for i, n in ((WHEAT, c.get("wheat", 0)), (SEEDS, c.get("wheat_seeds", 0))) if n}
            places[name] = {"at": spots.get(name, [0, 0, 0]), "known": c.get("containers", 0), "looked_at": start["t"], "in": inside}
            world[name] = {"containers": c.get("containers", 0), "items": dict(inside)}
        places.setdefault(FIELD, {"at": spots.get(FIELD, [0, 0, 0]), "known": 0})
        places[FIELD]["crops"] = {WHEAT: stages(start["ages"])}
        places[FIELD]["crops_at"] = start["t"]
        world.setdefault(FIELD, {"containers": 0})
        world[FIELD]["crops"] = list(start["ages"])
        for name, at in spots.items():
            places.setdefault(name, {"at": at, "known": 0})
        nxt = starts[k + 1]["tick"] if k + 1 < len(starts) else float("inf")
        own = [{"tick": c["tick"] - start["tick"], "place": FIELD, "crop": c["crop"], "to": c["to"]}
               for c in changes if start["tick"] < c["tick"] < nxt]
        her = start["her"]
        bag = {i: n for i, n in ((WHEAT, her["bag"].get("wheat", 0)), (SEEDS, her["bag"].get("wheat_seeds", 0))) if n}
        cases.append({"name": "run %d" % (k + 1), "seed": k + 1,
                      "beliefs": {"mod": ".".join(str(x) for x in mod), "t": start["t"], "day_time": start["day_time"], "day": 1, "term": start.get("term", ""),
                                  "at": [her["x"], her["y"], her["z"]], "bag": bag, "places": places, "names": NAMES, "tasks": TASKS},
                      "world": {"places": world, "changes": own}})
    settings = manifest.get("settings") or {}
    return {"routine_text": definition["json"], "also": also or settings.get("also") or "", "numbers": NUMBERS, "tries": 1,
            "cases": cases}, runs, steps


def main(argv):
    keep = "--keep" in argv
    also = argv[argv.index("--also") + 1] if "--also" in argv else None
    folders = [a for i, a in enumerate(argv) if not a.startswith("--") and (i == 0 or argv[i - 1] != "--also")]
    classpath = open(os.path.join(HERE, "out", "classpath.txt")).read().strip()
    total = same = same_items = same_end = 0
    for folder in folders:
        job, runs, steps = job_for(folder, also)
        if job["also"] and not os.path.isdir(job["also"]):
            print("%s: the folder of called routines is not here (%s); pass --also" % (os.path.basename(folder), job["also"]))
            continue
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
            imagined = read(out)
            if keep:
                kept = os.path.join(folder, "imagined-m1.jsonl")
                open(kept, "w", encoding="utf-8").write(open(out, encoding="utf-8").read())
        print("\n%s: %d runs" % (os.path.basename(folder), len(job["cases"])))
        for k, case in enumerate(job["cases"]):
            mine = [o for o in imagined if o.get("case") == case["name"]]
            my_steps = [o for o in mine if o.get("kind") == "step"]
            my_run = next(o for o in mine if o.get("kind") == "run")
            real_run, real_steps = runs[k], steps.get(runs[k]["id"], [])
            a, b = [signature(o) for o in real_steps], [signature(o) for o in my_steps]
            ends = (real_run.get("outcome"), (real_run.get("why") or {}).get("key") or "") == (my_run.get("outcome"), (my_run.get("why") or {}).get("key") or "")
            items = moved(real_run, False) == moved(my_run, False)
            total += 1
            same += a == b
            same_end += ends
            same_items += items
            if a == b and ends and items:
                continue
            print("  %s: steps %s, end %s, moved %s" % (case["name"], "same" if a == b else "DIFFER", "same" if ends else "DIFFERS", "same" if items else "differs"))
            if a != b:
                i = next((i for i in range(min(len(a), len(b))) if a[i] != b[i]), min(len(a), len(b)))
                print("    hers  (%d steps): %s" % (len(a), a[i] if i < len(a) else "no more"))
                print("    tried (%d steps): %s" % (len(b), b[i] if i < len(b) else "no more"))
            if not ends:
                print("    her run: %s %s; the try: %s %s" % (real_run.get("outcome"), real_run.get("why"), my_run.get("outcome"), my_run.get("why")))
            if not items and a == b:
                print("    hers moved %s\n    tried moved %s" % (moved(real_run, False), moved(my_run, False)))
    print("\n%d runs: the steps the same in %d, the run's end in %d, what was moved (but for what a cut's draw gives: %s) in %d"
          % (total, same, same_end, ", ".join(sorted(DRAWN)) or "nothing", same_items))


if __name__ == "__main__":
    main(sys.argv[1:])
