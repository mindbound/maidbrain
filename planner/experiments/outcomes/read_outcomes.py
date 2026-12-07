#!/usr/bin/env python3
"""Reads her outcome log the way the planner's models will.

    python3 read_outcomes.py FILE_OR_FOLDER [...] [--check-only] [--show N]

The log is Core's (0.24.0): data/maidbrain/outcomes/<her uuid>.jsonl in a world, one JSON object a line. The fields
are in planner/outcome-log-fields.md and in the README ("The outcome log").

Two things are done here, and nothing is fitted:
  1. every line is checked against what the planner asked for (names, types, what belongs on which line);
  2. a first reading is printed: how steps ended, walks against what her pathfinder said, how well her memory of
     containers held, what Work as gave, how runs went. Counts, medians, and the cases themselves where they are few.

How it reads, where the lines leave a choice:
  - a walk's ticks against her pathfinder's are counted only for steps that were never set aside (paused 0): a step
    picked up later walks again from somewhere else, and its walk's ticks hold both walks;
  - a walk left out partway is not a walk that fell short;
  - walks to her master are read apart from walks to a place: the target moves. So is the walk back: a maid with a
    home area counts as arrived at its edge;
  - `expected` is her pathfinder's estimate, and the pathfinder changes: 0.24.5 changed where a walk to a block ends,
    0.24.7 what a jump up and a half step down cost, 0.24.9 how she comes down a slope at an angle. A walk's
    difference from `expected` is comparable only among lines written by the same version. Since 0.24.8 a `version`
    line says which version wrote the lines after it; for lines before a file's first one, --unmarked does. Her
    estimate also holds a penalty for a fall that hurts (40 ticks a point of damage): a walk with a drop of more
    than 3 blocks reads well under `expected`;
  - her memory of containers is judged container by container (boxes), where believed and found are of the same
    thing. A kind's believed is of every container she remembers at the place, its found only of those she opened;
  - a walk with no plan of hers is told apart: planned by TLM's pathfinder (path.tlm, 0.24.3), or not known why;
  - the simulator's imagined lines (`imagined: true`; never in her log, read from a file of their own) are checked
    as hers are, but for what only the executor can say: `path`, `walk.from_at`, `boxes`, `free`, `bag_left`;
  - 0.26.6: a `begin` line as a run or a plain errand begins (what she believes then of the places, items and tasks
    it names, for Planner's simulator); `cuts` and `cuts_by` on a Work as line (her own cuts, counted at TLM's
    harvest call) and `until_looks` (how often its until held and she looked around before deciding); `waited` in
    the `walk` of a step that leads her master. From that version on every run that begins has its begin line
    before its first step, and every Work as that was not passed over says its cuts;
  - 0.26.4: `call` also says `hash`, the called routine's own hash as saved, the same whoever calls it and with
    what; from that version on every `call` has it, and one routine has one all through a run;
  - 0.26.3 (calls): a step inside a called routine says `call` (the routine, the hash of its steps as called, the
    step's line in it), and the `def` of a routine that calls others carries `expanded`, the routine as it ran
    with every call filled in, each with its `called_hash`;
  - 0.26.2 (item classes): a `kinds` entry whose item is a class (`#c:seeds`) says in `got` which real items it
    came to, and those add up to what was moved; `got` on anything but a class is counted wrong;
  - 0.26.0 (routines phase 3): a failed step that a Try or the piece after it took says `caught`, and a failed step
    with no `caught` in a run that is done is counted wrong; a Work as with an `until` says how it `ended` and
    whether it was `passed`; a run says `steps_hash` and, when her hands held anything, `hands`;
  - a Work as with her master seen inside her work range (master.nearest, 0.24.3) is marked: he may have had a
    hand in its gain. The line says that he was there, not what he did. And only what she saw is in it: no master
    on a line does not mean he was not there;
  - her master's word on an outcome (a `feedback` line, 0.25.1) is printed and not yet used: an outcome he marked
    bad, or stopped, is still in every figure here;
  - a Take's believed is used only for steps never set aside: picked up again, the step's start is recorded a second
    time (0.24.0, 0.24.1), believed is then her memory after she had already taken, and the kinds are listed twice.
    The checker reports those lines.

A log of real play holds coordinates of the lead's base: such a file stays out of git, like the recordings.
"""
import argparse
import glob
import json
import re
import os
import statistics
import sys
from collections import Counter, defaultdict

CAUGHT = ("try", "if", "while", "wait_until")


def filled_calls(steps):
    """Every call in a routine's steps, at any depth (0.26.3: in a def line's `expanded` each carries its steps)."""
    for s in steps if isinstance(steps, list) else []:
        if not isinstance(s, dict):
            continue
        if s.get("do") == "call":
            yield s
        for part in ("steps", "then", "else"):
            yield from filled_calls(s.get(part))
OPS = {"go_to", "come_to_master", "stay", "work_as", "take", "store", "look_in", "look_around", "hand_over", "wait_until",
       "return", "accompany", "lead", "follow", "recover", "flee", "sit"}
OUTCOMES = {"done", "failed", "cancelled", "stopped"}
AGES = (1000, 2000, 4000, 8000, 16000, 32000, 64000)
RATIO_EDGES = (0.5, 0.67, 0.8, 0.9, 1.0, 1.1, 1.25, 1.5, 2.0, 3.0, 5.0)
AT_START = 5  # a plan searched within this many ticks of setting out counts as made as she set out
TO_MASTER = {"come_to_master", "hand_over", "follow", "accompany", "lead"}  # the target is a person
BACK = {"return"}  # back to her home area, or to her master: read apart from both
AT_MASTER = {"come_to_master", "hand_over", "accompany", "follow", "lead"}  # steps that are done at her master's side
WORK_RANGE = 12  # TLM's MaidWorkRange in the pack: her master seen this near during a Work as was at her side
DIST_BANDS = ((0, 16), (16, 48), (48, 10 ** 9))  # a walk ends a few blocks before its target: short walks read low


def load(paths, unmarked=()):
    """The lines of every file named (a folder: its .jsonl files), each with the file it came from, its number, and
    the version of the mod that wrote it: the `version` line before it (0.24.8), else what `unmarked` says of the
    line's number ((first line, version) pairs), else "unmarked"."""
    files = []
    for p in paths:
        files += sorted(glob.glob(os.path.join(p, "*.jsonl"))) if os.path.isdir(p) else [p]
    lines, broken = [], []
    for f in files:
        mod = None
        with open(f, encoding="utf-8") as fh:
            for n, text in enumerate(fh, 1):
                if not text.strip():
                    continue
                try:
                    o = json.loads(text)
                except ValueError as e:
                    broken.append("%s:%d not JSON (%s)" % (os.path.basename(f), n, e))
                    continue
                if o.get("kind") == "version" and isinstance(o.get("mod"), str):
                    mod = o["mod"]
                said = [v for first, v in unmarked if n >= first]
                o["_file"], o["_n"], o["_mod"] = os.path.basename(f), n, mod or (said[-1] if said else "unmarked")
                lines.append(o)
    return files, lines, broken


def is_int(x):
    return isinstance(x, int) and not isinstance(x, bool)


def is_pos(x):
    return isinstance(x, list) and len(x) == 3 and all(is_int(v) for v in x)


def is_counts(x):
    return isinstance(x, dict) and all(isinstance(k, str) and is_int(v) for k, v in x.items())


def check(o, ids, edge=None):
    """What is wrong with one line, as a list of words; empty if nothing."""
    bad = []

    def want(name, test, where=o, must=True):
        if name not in where:
            if must:
                bad.append("no " + name)
            return False
        if not test(where[name]):
            bad.append("%s is %r" % (name, where[name]))
            return False
        return True

    want("v", lambda v: v == 1)
    want("t", is_int)
    kind = o.get("kind")
    if kind == "def":
        for name in ("routine", "hash", "json"):
            want(name, lambda v: isinstance(v, str))
        # 0.26.3: of a routine that calls others, also the routine as it ran, every call filled in, and its hash
        want("steps_hash", lambda v: isinstance(v, str) and v, must=False)
        if "expanded" in o:
            try:
                e = json.loads(o["expanded"]) if isinstance(o["expanded"], str) else o["expanded"]
                calls = list(filled_calls(e.get("steps")))
                if not calls:
                    bad.append("expanded with no call in it")
                elif any(not isinstance(c.get("steps"), list) or not isinstance(c.get("called_hash"), str) for c in calls):
                    bad.append("a call in expanded without its steps or its called_hash")
            except (ValueError, AttributeError):
                bad.append("expanded is no routine")
            if "steps_hash" not in o:
                bad.append("expanded with no steps_hash")
        return bad
    if kind == "version":  # 0.24.8: which version of the mod wrote the lines after it
        want("mod", lambda v: isinstance(v, str) and v)
        want("day", is_int, must=False)
        return bad
    if kind == "feedback":  # 0.25.1: her master's word on an outcome, from the Mind tab
        want("id", lambda v: isinstance(v, str) and v)
        want("day", is_int)
        want("what", lambda v: isinstance(v, str))
        want("verdict", lambda v: v in ("good", "bad", "stop"))
        want("by", lambda v: v == "master")
        want("note", lambda v: isinstance(v, str), must=False)
        if want("on", lambda v: isinstance(v, str) and v) and o["on"] not in ids:
            # before 0.25.2 the outcome's line was dropped by its own, earlier age, so where a file reaches back as far
            # as lines are kept a mark could be left without it for a while; since 0.25.2 the mark goes with its line
            bad.append("on %s: no such line in the file (before 0.25.2: perhaps dropped by age before its mark)" % o["on"])
        return bad
    if kind == "begin":  # 0.26.6: what she believes as a run or a plain errand begins
        check_begin(o, bad, want)
        return bad
    if kind not in ("errand", "run", "step"):
        return bad + ["kind is %r" % kind]
    want("id", lambda v: isinstance(v, str) and v)
    want("day", is_int)
    want("tod", lambda v: is_int(v) and 0 <= v < 24000)
    want("what", lambda v: isinstance(v, str))
    want("outcome", lambda v: v in OUTCOMES)
    want("ticks", lambda v: is_int(v) and v >= 0)
    want("paused", lambda v: is_int(v) and v >= 0)
    if "why" in o:
        w = o["why"]
        if not (isinstance(w, dict) and isinstance(w.get("key"), str) and isinstance(w.get("args"), list)):
            bad.append("why is %r" % (w,))
        if o.get("outcome") == "done":
            bad.append("a why on one that is done")
    for name in ("by", "how", "place", "dim"):
        want(name, lambda v: isinstance(v, str), must=False)
    if "items" in o:
        it = o["items"]
        if not (isinstance(it, dict) and it and all(k in ("taken", "stored", "given") and is_counts(v) for k, v in it.items())):
            bad.append("items is %r" % (it,))
    want("bag", is_counts, must=False)
    want("hp", lambda v: isinstance(v, list) and len(v) == 2 and all(is_int(x) for x in v), must=False)
    want("mode", lambda v: v in MODES, must=False)  # 0.26.9: home or follow as her master set it, at the run's or errand's end
    if kind == "errand":
        want("errand", lambda v: isinstance(v, str) and v)
        want("at", is_pos)
    elif kind == "run":
        for name in ("routine", "hash"):
            want(name, lambda v: isinstance(v, str) and v)
        want("as", lambda v: v in ("once", "task"))
        want("actions", lambda v: is_int(v) and v >= 0)
        want("ended", is_int, must=False)
        want("steps_hash", lambda v: isinstance(v, str) and v, must=False)  # 0.26.0: of the steps alone, no layout or notes
        want("hands", is_counts, must=False)  # 0.26.0: what her hands held as it began, when anything
    else:
        check_step(o, ids, bad, want, edge)
    return bad


MODES = ("home", "follow")


def is_box(v):
    """0.26.7: the box of the crops counted, [x1, y1, z1, x2, y2, z2], its low corner first."""
    return isinstance(v, list) and len(v) == 6 and all(is_int(x) for x in v) and all(v[i] <= v[i + 3] for i in range(3))


def check_begin(o, bad, want):
    """0.26.6: the begin line. Its places are the ones the routine (calls filled in) or the errand names."""
    for name in ("id", "in", "what", "dim"):
        want(name, lambda v: isinstance(v, str) and v)
    want("mode", lambda v: v in MODES, must=False)  # 0.26.9: as the run or errand begins
    # 0.26.7: where she last saw or heard her master, how long ago, and by which sense; absent with no track of him
    want("master", lambda v: isinstance(v, dict) and is_pos(v.get("at")) and is_int(v.get("age")) and v["age"] >= 0 and v.get("by") in ("sight", "ear"), must=False)
    for name, pl in (o.get("places") or {}).items():
        if isinstance(pl, dict) and isinstance(pl.get("crops"), dict) and "bounds" in pl["crops"] and not is_box(pl["crops"]["bounds"]):
            bad.append("places.%s.crops.bounds: %r" % (name, pl["crops"]["bounds"]))
    want("day", is_int)
    want("tod", lambda v: is_int(v) and 0 <= v < 24000)
    want("at", is_pos)
    want("place", lambda v: isinstance(v, str) and v, must=False)
    want("bag", is_counts)
    want("hands", is_counts, must=False)
    want("free", lambda v: is_int(v) and v >= 0)
    want("hp", lambda v: isinstance(v, (int, float)) and not isinstance(v, bool) and v >= 0)
    for name in ("food", "favorability", "hostiles"):
        want(name, lambda v: is_int(v) and v >= 0)
    for name in ("master_near", "raining"):
        want(name, lambda v: isinstance(v, bool))
    for name in ("weather", "season", "term"):
        want(name, lambda v: isinstance(v, str) and v, must=False)
    if want("names", lambda v: isinstance(v, dict) and all(isinstance(a, list) and all(isinstance(x, str) for x in a) for a in v.values())):
        for name, more in (o.get("names_more") or {}).items():
            if name not in o["names"] or not (is_int(more) and more > 0):
                bad.append("names_more.%s is %r" % (name, more))
    want("tasks", lambda v: isinstance(v, dict) and all(isinstance(x, str) for x in v.values()), must=False)
    if not want("places", lambda v: isinstance(v, dict) and all(isinstance(x, dict) for x in v.values())):
        return
    for name, p in o["places"].items():
        def at(what, test, must=True, p=p, name=name):
            if what not in p:
                if must:
                    bad.append("places.%s: no %s" % (name, what))
                return False
            if not test(p[what]):
                bad.append("places.%s.%s is %r" % (name, what, p[what]))
                return False
            return True
        if not at("exists", lambda v: isinstance(v, bool)):
            continue
        if not p["exists"]:
            if len(p) > 1:
                bad.append("places.%s does not exist and says %s" % (name, sorted(k for k in p if k != "exists")))
            continue
        at("at", is_pos)
        at("dim", lambda v: isinstance(v, str) and v)
        if not at("known", lambda v: is_int(v) and v >= 0):
            continue
        at("looked_age", lambda v: is_int(v) and v >= 0, must=p["known"] > 0)
        if p["known"] == 0 and "looked_age" in p:
            bad.append("places.%s: looked_age with no container known" % name)
        at("in", is_counts, must=False)
        at("room", lambda v: isinstance(v, dict) and all(is_int(x) and x >= 0 for x in v.values()), must=False)
        at("crops", lambda v: isinstance(v, dict) and all(is_int(v.get(x)) for x in ("ripe", "total", "age")) and v["ripe"] <= v["total"]
           and isinstance(v.get("stages"), dict), must=False)
        boxes = p.get("boxes", [])
        more = p.get("boxes_more", 0)
        if not (isinstance(boxes, list) and is_int(more) and more >= 0):
            bad.append("places.%s: boxes is %r, boxes_more %r" % (name, boxes, more))
            continue
        if len(boxes) + more != p["known"]:
            bad.append("places.%s: known %d, and %d boxes with %d more" % (name, p["known"], len(boxes), more))
        total = defaultdict(int)
        for b in boxes:
            if not (isinstance(b, dict) and is_pos(b.get("at")) and is_int(b.get("age")) and b["age"] >= 0 and is_int(b.get("free")) and b["free"] >= 0
                    and ("items" not in b or is_counts(b["items"]) or b["items"] == {})):
                bad.append("places.%s: a box is %r" % (name, b))
                continue
            for item, n in (b.get("items") or {}).items():
                total[item] += n
        if boxes and "looked_age" in p and not more and max(b.get("age", 0) for b in boxes if isinstance(b, dict)) != p["looked_age"]:
            bad.append("places.%s: looked_age %d, and the oldest look into a box %d" % (name, p["looked_age"], max(b.get("age", 0) for b in boxes)))
        # what she believes is at the place is what she believes is in its containers
        if not more and isinstance(p.get("in"), dict) and any(isinstance(b, dict) and "items" in b for b in boxes) and dict(total) != p["in"]:
            bad.append("places.%s: in %r, and its boxes hold %r" % (name, p["in"], dict(total)))


def check_step(o, ids, bad, want, edge=None):
    # An imagined line (the simulator's, never in her log) cannot say what only the executor knows: how she planned
    # her way, where she set off from, which containers she opened, how much was free, whether her bag was touched.
    real = o.get("imagined") is not True
    want("op", lambda v: v in OPS)
    if want("in", lambda v: isinstance(v, str) and v) and o["in"] not in ids:
        # Work as steps are kept with no limit, their run's or errand's line only `outcomes.days` game days
        if o.get("op") == "work_as" and edge is not None and is_int(o.get("t")) and o["t"] < edge:
            o["_aged"] = True
        else:
            bad.append("in %s: no such errand or run in the file" % o["in"])
    want("at", is_pos)
    want("line", lambda v: is_int(v) and v > 0, must=False)
    if "call" in o:  # 0.26.3: a step inside a called routine says which, the hash of its steps as called, and its line there
        c = o["call"]
        if not (isinstance(c, dict) and isinstance(c.get("routine"), str) and c["routine"]
                and isinstance(c.get("steps_hash"), str) and c["steps_hash"] and is_int(c.get("line")) and c["line"] > 0):
            bad.append("call is %r" % (c,))
        elif "hash" in c and not (isinstance(c["hash"], str) and c["hash"]):  # 0.26.4: the called routine's own hash, as saved
            bad.append("call.hash is %r" % (c["hash"],))
    if "caught" in o:  # 0.26.0: a failed step of a routine that a Try or the piece after it took
        want("caught", lambda v: v in CAUGHT)
        if o.get("outcome") != "failed":
            bad.append("caught on a step that %s" % ("is " + o["outcome"] if o.get("outcome") else "has no outcome"))
    if want("path", lambda v: isinstance(v, dict), must=real):
        for name in ("plans", "longest", "walked", "circling"):
            want(name, lambda v: is_int(v) and v >= 0, where=o["path"])
        want("tlm", lambda v: is_int(v) and v > 0, where=o["path"], must=False)
        want("set_back", lambda v: is_int(v) and v > 0, where=o["path"], must=False)  # 0.26.8: the times she lost ground she had made
    if "master" in o and want("master", lambda v: isinstance(v, dict)):
        want("seen", lambda v: is_int(v) and v > 0, where=o["master"])
        want("nearest", lambda v: is_int(v) and v >= 0, where=o["master"], must=False)
        # `seen` counts the ticks she was looked at in the step, both ends included, and `ticks` is end minus start:
        # with her master in sight throughout it is a tick or two over (0.25.1's self-test: 18 of 16, 39 of 37)
        if is_int(o["master"].get("seen")) and is_int(o.get("ticks")) and o["master"]["seen"] > o["ticks"] + 2:
            bad.append("her master in sight for %d ticks of a step of %d" % (o["master"]["seen"], o["ticks"]))
    active = o.get("ticks", 0) - o.get("paused", 0) if is_int(o.get("ticks")) and is_int(o.get("paused")) else None
    if "walk" in o and want("walk", lambda v: isinstance(v, dict)):
        w = o["walk"]
        want("actual", lambda v: is_int(v) and v >= 0, where=w)
        want("from_at", is_pos, where=w, must=real)
        for name in ("dist", "expected", "short", "planned_at", "first"):
            want(name, lambda v: is_int(v) and v >= 0, where=w, must=False)
        want("to_at", is_pos, where=w, must=False)
        want("from", lambda v: isinstance(v, str), where=w, must=False)
        if ("expected" in w) != ("partial" in w):
            bad.append("walk has expected without partial, or the other way")
        want("partial", lambda v: isinstance(v, bool), where=w, must=False)
        want("left", lambda v: isinstance(v, bool), where=w, must=False)
        # 0.26.6: the ticks she stood waiting for her master on a step that leads him; they are in `actual` too
        if want("waited", lambda v: is_int(v) and v >= 0, where=w, must=False):
            if o.get("op") != "lead":
                bad.append("walk.waited on a step that is not a lead")
            elif is_int(w.get("actual")) and w["waited"] > w["actual"]:
                bad.append("walk waited %d of its %d ticks" % (w["waited"], w["actual"]))
        if active is not None and is_int(w.get("actual")) and w["actual"] > active + 1:
            bad.append("walk took %d of the step's %d active ticks" % (w["actual"], active))
    op = o.get("op")
    if "kinds" in o and not isinstance(o["kinds"], list):
        bad.append("kinds is %r" % (o["kinds"],))
    for k in o["kinds"] if isinstance(o.get("kinds"), list) else []:
        if not isinstance(k, dict):
            bad.append("a kind is %r" % (k,))
            continue
        want("item", lambda v: isinstance(v, str), where=k)
        want("asked", lambda v: is_int(v) and v >= 0, where=k)
        want("moved", lambda v: is_int(v) and v >= 0, where=k)
        for name in ("believed", "age", "found"):
            want(name, lambda v: is_int(v) and v >= 0, where=k, must=False)
        if ("believed" in k) != ("age" in k):
            bad.append("a kind with believed and no age, or the other way")
        if op == "take" and k.get("item") and "found" not in k:
            bad.append("a take's kind with no found")
        if is_int(k.get("found")) and is_int(k.get("moved")) and k["moved"] > k["found"]:
            bad.append("moved %d of %s where %d were found" % (k["moved"], k.get("item"), k["found"]))
        if is_int(k.get("asked")) and k["asked"] > 0 and is_int(k.get("moved")) and k["moved"] > k["asked"]:
            bad.append("moved %d of %s where %d were asked" % (k["moved"], k.get("item"), k["asked"]))
        # 0.26.2: a class of items (an item tag, written with a #) is one kind; `got` says the real items it came to
        is_class = isinstance(k.get("item"), str) and k["item"].startswith("#")
        if is_class or "got" in k:
            want("got", is_counts, where=k, must=is_int(k.get("moved")) and k["moved"] > 0)
            if not is_class:
                bad.append("got on %s, which is no class" % k.get("item"))
            elif isinstance(k.get("got"), dict) and is_int(k.get("moved")):
                if any(isinstance(g, str) and g.startswith("#") for g in k["got"]):
                    bad.append("a class inside got")
                elif sum(v for v in k["got"].values() if is_int(v)) != k["moved"]:
                    bad.append("got adds up to %d of %s where %d were moved" % (sum(k["got"].values()), k["item"], k["moved"]))
    if twice(o):
        bad.append("the same kind twice (the step's start was recorded twice: a kind's believed and the moved summed over kinds are not to be trusted)")
    if "boxes" in o or "opened" in o or "known" in o:
        want("opened", lambda v: is_int(v) and v >= 0)
        want("known", lambda v: is_int(v) and v >= 0)
        if want("boxes", lambda v: isinstance(v, list), must=real):
            if is_int(o.get("opened")) and len(o["boxes"]) != o["opened"]:
                bad.append("%d boxes for %d opened" % (len(o["boxes"]), o["opened"]))
            for b in o["boxes"]:
                if not isinstance(b, dict):
                    bad.append("a box is %r" % (b,))
                    continue
                want("at", is_pos, where=b)
                if "age" in b:
                    for name in ("age", "kinds", "same"):
                        want(name, lambda v: is_int(v) and v >= 0, where=b)
                    if is_int(b.get("same")) and is_int(b.get("kinds")) and b["same"] > b["kinds"]:
                        bad.append("a box with more the same than believed")
                    changed = len(b.get("diff", [])) + b.get("more", 0)
                    if is_int(b.get("same")) and is_int(b.get("kinds")) and changed < b["kinds"] - b["same"]:
                        bad.append("a box whose diff is shorter than what changed")
                elif "kinds" in b or "same" in b or "diff" in b:
                    bad.append("a first look with kinds, same or diff")
                for d in b.get("diff", []):
                    if not (isinstance(d, dict) and isinstance(d.get("item"), str) and is_int(d.get("believed")) and is_int(d.get("found"))):
                        bad.append("a diff entry is %r" % (d,))
                    elif d["believed"] == d["found"]:
                        bad.append("a diff entry that does not differ")
        if op == "store":
            want("free", lambda v: is_int(v) and v >= 0, must=real)
            want("fit", lambda v: isinstance(v, bool), must=False)
            want("free_believed", lambda v: is_int(v) and v >= 0, must=False)
    if op == "work_as":
        want("asked", lambda v: is_int(v) and v >= 0)
        want("worked", lambda v: is_int(v) and v >= 0)
        # 0.26.0: a Work as with an until says so, and how it ended; passed when the until held as it was to begin
        want("until", lambda v: v is True, must=False)
        want("passed", lambda v: v is True, must=False)
        if o.get("until"):
            if o.get("outcome") == "done":
                want("ended", lambda v: v in ("until", "hours"))
        elif "ended" in o or "passed" in o:
            bad.append("ended or passed on a Work as with no until")
        if o.get("passed") and (o.get("ticks") or o.get("worked") or o.get("gain")):
            bad.append("passed, with ticks %s, worked %s, gain %s" % (o.get("ticks"), o.get("worked"), o.get("gain")))
        if o.get("ended") == "hours" and is_int(o.get("worked")) and is_int(o.get("asked")) and o["worked"] < o["asked"] - 1:
            bad.append("ended by its hours after %d of %d ticks" % (o["worked"], o["asked"]))
        want("bag_left", lambda v: isinstance(v, bool), must=real)
        # 0.26.6: her own cuts, and how often its until held and she looked around before deciding
        if want("cuts", lambda v: is_int(v) and v >= 0, must=False):
            by = o.get("cuts_by", {})
            if not ((by == {} or is_counts(by)) and sum(by.values()) == o["cuts"]):
                bad.append("cuts %d, cuts_by %r" % (o["cuts"], by))
        elif "cuts_by" in o:
            bad.append("cuts_by with no cuts")
        if want("until_looks", lambda v: is_int(v) and v >= 1, must=False) and not o.get("until"):
            bad.append("until_looks on a Work as with no until")
        # 0.26.7: the glances her check of an until took; how often her farm task was set to search at once, and the ticks saved
        if want("until_glanced", lambda v: is_int(v) and v >= 0, must=False) and "until_looks" not in o:
            bad.append("until_glanced without until_looks")
        if want("nudged", lambda v: is_int(v) and v >= 1, must=False):
            want("nudge_saved", lambda v: is_int(v) and v >= 0)
        elif "nudge_saved" in o:
            bad.append("nudge_saved without nudged")
        for name in ("crops", "crops_end"):
            if isinstance(o.get(name), dict) and "bounds" in o[name] and not is_box(o[name]["bounds"]):
                bad.append("%s.bounds: %r" % (name, o[name]["bounds"]))
        want("task", lambda v: isinstance(v, str), must=False)
        want("gain", is_counts, must=False)
        for name in ("crops", "crops_end"):
            want(name, lambda v: isinstance(v, dict) and all(is_int(v.get(x)) for x in ("ripe", "total", "age")) and v["ripe"] <= v["total"], must=False)
            c = o.get(name)
            if isinstance(c, dict) and "stages" in c:  # 0.25.2: per crop, how many she remembers at each age
                st = c["stages"]
                if not is_stages(st):
                    bad.append("%s.stages is %r" % (name, st))
                elif is_int(c.get("total")) and is_int(c.get("ripe")):
                    # only a crop whose age is out of its range is left out of the arrays, so they can fall short
                    if sum(sum(a) for a in st.values()) > c["total"] or sum(a[-1] for a in st.values()) > c["ripe"]:
                        bad.append("%s.stages %s with %d ripe of %d" % (name, st, c["ripe"], c["total"]))
        for name in ("season", "term", "weather"):
            want(name, lambda v: isinstance(v, str), must=False)
        if active is not None and is_int(o.get("worked")) and o["worked"] > o.get("ticks", 0) + 1:
            bad.append("worked %d ticks in a step of %d" % (o["worked"], o["ticks"]))
        if "gain_at" in o and want("gain_at", lambda v: isinstance(v, dict)):  # 0.24.6: when her bag first and last grew
            g = o["gain_at"]
            want("first", lambda v: is_int(v) and v >= 0, where=g)
            want("last", lambda v: is_int(v) and v >= 0, where=g)
            if is_int(g.get("first")) and is_int(g.get("last")) and is_int(o.get("worked")) and not g["first"] <= g["last"] <= o["worked"]:
                bad.append("gain_at %s in a Work as of %s worked ticks" % (g, o["worked"]))
            if not any(v > 0 for v in (o.get("gain") or {}).values()):
                bad.append("gain_at with nothing gained")
    elif "asked" in o:
        want("asked", lambda v: is_int(v) and v >= 0)


def twice(o):
    """A take or a store whose kinds hold the same entry more than once. A routine's step names one kind, and a
    plain errand's Take or Store names each kind once, so this is the step's start recorded again (0.24.0 and 0.24.1,
    when she picks the step up after it was set aside). A hand-over may rightly name a kind twice: two asks joined."""
    if o.get("op") not in ("take", "store") or not isinstance(o.get("kinds"), list):
        return False
    seen = [json.dumps(k, sort_keys=True) for k in o["kinds"] if isinstance(k, dict)]
    return len(seen) != len(set(seen))


def quantiles(values):
    v = sorted(values)
    if not v:
        return "none"
    def q(p):
        return v[min(len(v) - 1, int(p * len(v)))]
    return "n %d  least %.2f  quarter %.2f  median %.2f  three quarters %.2f  most %.2f" % (len(v), v[0], q(0.25), statistics.median(v), q(0.75), v[-1])


def bins(values, edges):
    out = [0] * (len(edges) + 1)
    for x in values:
        out[sum(1 for e in edges if x >= e)] += 1
    return out


def reading(lines, show):
    steps = [o for o in lines if o.get("kind") == "step"]
    runs = [o for o in lines if o.get("kind") == "run"]
    errands = [o for o in lines if o.get("kind") == "errand"]
    days = [o["day"] for o in lines if is_int(o.get("day"))]
    print("Lines: %d steps, %d runs, %d errands, %d routine texts; days %s" % (
        len(steps), len(runs), len(errands), sum(1 for o in lines if o.get("kind") == "def"),
        "%d to %d" % (min(days), max(days)) if days else "none"))
    mods = []
    for o in lines:
        if o["_mod"] not in mods:
            mods.append(o["_mod"])
    print("Written by: " + ", ".join("%s (%d lines)" % (m, sum(1 for o in lines if o["_mod"] == m and o.get("kind") != "version")) for m in mods))

    print("\nHow steps ended (cancelled and stopped say nothing about the world):")
    by_op = defaultdict(Counter)
    whys = defaultdict(Counter)
    for o in steps:
        by_op[o.get("op")][o.get("outcome")] += 1
        if o.get("outcome") == "failed":
            whys[o.get("op")][(o.get("why") or {}).get("key", "?")] += 1
    for op in sorted(by_op, key=str):
        c = by_op[op]
        print("  %-15s done %3d  failed %3d  cancelled %3d  stopped %3d   %s" % (
            op, c["done"], c["failed"], c["cancelled"], c["stopped"],
            ", ".join("%s %d" % kv for kv in whys[op].most_common(4))))

    walks = [o for o in steps if isinstance(o.get("walk"), dict)]
    left = [o for o in walks if left_out(o)]
    paused = [o for o in walks if not left_out(o) and o.get("paused", 0) > 0]
    clean = [o for o in walks if not left_out(o) and o.get("paused", 0) == 0]
    print("\nWalks: %d; left out partway %d, of a step that was set aside in between %d (both kept out of what follows)" % (len(walks), len(left), len(paused)))
    print("  of the other %d: arrived %d, ended short %d, ended with how far short not known %d" % (
        len(clean), sum(1 for o in clean if arrived(o)), sum(1 for o in clean if o["walk"].get("short", 0) > 0), sum(1 for o in clean if "short" not in o["walk"])))
    for name, group in (("to a place", [o for o in clean if o.get("op") not in TO_MASTER and o.get("op") not in BACK]),
                        ("to her master, who moves", [o for o in clean if o.get("op") in TO_MASTER]),
                        ("back (home: she counts as arrived at the edge of her home area, well before the spot)", [o for o in clean if o.get("op") in BACK])):
        got = [o["walk"] for o in group if arrived(o)]
        whole = [w for w in got if w.get("expected") and not w.get("partial")]
        stamped = any("planned_at" in w for w in whole)
        bare = [o for o in group if arrived(o) and "expected" not in o["walk"]]
        print("  %s (%d arrived; %d of them with nothing to set the walk against: %d planned by TLM's pathfinder, %d with no plan counted and no reason given):" % (
            name, len(got), len(bare), sum(1 for o in bare if (o.get("path") or {}).get("tlm")), sum(1 for o in bare if not (o.get("path") or {}).get("tlm"))))
        print("    actual / expected, a plan that reached%s:" % ("" if stamped else " (when in the walk it was made is not in these lines)"))
        ratios = [w["actual"] / w["expected"] for w in whole]
        print("      " + quantiles(ratios))
        if ratios:
            print("      bins at %s: %s" % (", ".join("%g" % e for e in RATIO_EDGES), bins(ratios, RATIO_EDGES)))
        for lo, hi in DIST_BANDS:
            band = [w["actual"] / w["expected"] for w in whole if lo <= w.get("dist", -1) < hi]
            if band:
                print("      %s blocks: %s" % ("%d and more" % lo if hi > 10 ** 6 else "%d to %d" % (lo, hi), quantiles(band)))
        if stamped:
            print("      made within %d ticks of setting out only: %s" % (AT_START, quantiles([w["actual"] / w["expected"] for w in whole if w.get("planned_at", 0) <= AT_START])))
        if whole:
            print("    actual - expected in ticks, the same walks (she counts as arrived a few blocks before the target):")
            print("      " + quantiles([w["actual"] - w["expected"] for w in whole]))
        part = [w["actual"] / w["expected"] for w in got if w.get("expected") and w.get("partial")]
        print("    actual / expected, no plan reached (a lower bound was all she had): " + quantiles(part))
        speed = [w["dist"] / w["actual"] * 20 for w in got if w.get("dist", 0) >= 8]
        print("    straight-line blocks a second, walks of 8 blocks and more: " + quantiles(speed))

    print("  walks to a place by the version that wrote the line (`expected` is that version's estimate), actual - expected:")
    for m in mods:
        d = [o["walk"]["actual"] - o["walk"]["expected"] for o in clean
             if o["_mod"] == m and o.get("op") not in TO_MASTER and o.get("op") not in BACK and arrived(o)
             and o["walk"].get("expected") and not o["walk"].get("partial")]
        if d:
            print("    %-10s %s" % (m, quantiles(d)))

    print("\nHer memory of containers, by the ticks since she last looked (one count for each kind she believed there):")
    by_age = defaultdict(lambda: [0, 0, 0])
    first = 0
    for o in steps:
        for b in o.get("boxes", []) if isinstance(o.get("boxes"), list) else []:
            if not isinstance(b, dict) or "age" not in b:
                first += 1
                continue
            row = by_age[sum(1 for e in AGES if b["age"] >= e)]
            row[0] += 1
            row[1] += b.get("kinds", 0)
            row[2] += b.get("same", 0)
    names = ["under %d" % AGES[0]] + ["%d and over" % e for e in AGES]
    for i in sorted(by_age):
        n, kinds, same = by_age[i]
        print("  %-15s %3d containers, %4d kinds, %4d as believed%s" % (names[i], n, kinds, same, "  (%.0f%%)" % (100 * same / kinds) if kinds else ""))
    print("  first looks: %d" % first)
    takes = [(o, k) for o in steps if o.get("op") == "take" and not twice(o) and o.get("paused", 0) == 0
             for k in o.get("kinds", []) if isinstance(k, dict) and k.get("item")]
    counted = [(o, k) for o, k in takes if k.get("asked", 0) > 0]
    knew = [(o, k) for o, k in counted if k.get("believed", -1) >= k["asked"]]
    short = [(o, k) for o, k in counted if 0 <= k.get("believed", -1) < k["asked"]]
    print("  takes of a counted kind, steps never set aside: %d" % len(counted))
    print("    she believed enough was there in %d, and got all of it in %d" % (len(knew), sum(1 for _, k in knew if k.get("moved", 0) >= k["asked"])))
    print("    she believed less than asked was there in %d, and got all of it all the same in %d" % (len(short), sum(1 for _, k in short if k.get("moved", 0) >= k["asked"])))
    print("    she had no memory of the place in %d, and got all of it in %d" % (
        sum(1 for _, k in counted if "believed" not in k), sum(1 for _, k in counted if "believed" not in k and k.get("moved", 0) >= k["asked"])))
    stores = [o for o in steps if o.get("op") == "store" and o.get("outcome") in ("done", "failed")]
    print("  stores that ran to their end: %d; all of it went in %d, not all %d, not written %d" % (
        len(stores), sum(1 for o in stores if o.get("fit") is True), sum(1 for o in stores if o.get("fit") is False), sum(1 for o in stores if "fit" not in o)))

    seen = [o for o in steps if isinstance(o.get("master"), dict)]
    since = {}  # per file, the first tick at which a line says so: lines before it are of a version that could not
    for o in seen:
        since[o["_file"]] = min(since.get(o["_file"], o["t"]), o["t"])
    beside = [o for o in steps if o.get("op") in AT_MASTER and o.get("outcome") == "done" and o.get("ticks", 0) > 0
              and o["_file"] in since and o["t"] >= since[o["_file"]]]
    print("\nHer master in sight (lines of 0.24.3 and later say so): %d steps; by word: %s" % (
        len(seen), ", ".join("%s %d" % kv for kv in Counter(o.get("op") for o in seen).most_common()) or "none"))
    print("  steps that end at her master's side by what they are (%s), done, since a line first said so: %d; with him seen: %d" % (
        ", ".join(sorted(AT_MASTER)), len(beside), sum(1 for o in beside if "master" in o)))
    print("  (in play nearly all of these should have him seen: if they don't, the two values are not to be relied on)")

    work = [o for o in steps if o.get("op") == "work_as"]
    print("\nWork as: %d steps" % len(work))
    by_id = defaultdict(list)
    for o in steps:
        by_id[(o["_file"], o.get("in"))].append(o)
    ended = {}  # (file, place) -> the tick the Work as before this one ended there
    since = {}
    left = {}   # (file, place) -> the Work as before this one there
    growth = {}
    for o in sorted(work, key=lambda x: x.get("t", 0)):
        key = (o["_file"], where(o, by_id[(o["_file"], o.get("in"))]).replace(" (from the step before)", ""), o.get("task"))
        if key in ended:
            since[o.get("id")] = o["t"] - o.get("ticks", 0) - ended[key]
            a, b = (left[key].get("crops_end") or {}), (o.get("crops") or {})
            if is_stages(a.get("stages")) and is_stages(b.get("stages")):
                # from her last look at the field in the step before to her look as this one began
                ticks = (o["t"] - o.get("ticks", 0) - b.get("age", 0)) - (left[key]["t"] - a.get("age", 0))
                growth[o.get("id")] = (ticks, grown(a["stages"], b["stages"]))
        ended[key] = o["t"]
        left[key] = o
    for o in work[-show:]:
        m = o.get("master")
        g = o.get("gain_at")
        print("  day %s  %s at %s%s: worked %s of %s; gain %s%s%s; crops %s -> %s%s; %s%s" % (
            o.get("day"), o.get("task", "?"), where(o, by_id[(o["_file"], o.get("in"))]), ", " + o["season"] if o.get("season") else "",
            o.get("worked"), o.get("asked"), o.get("gain", {}),
            ", it came between worked ticks %s and %s" % (g.get("first"), g.get("last")) if isinstance(g, dict) else "",
            " (bag touched)" if o.get("bag_left") else "",
            crops(o.get("crops")), crops(o.get("crops_end")),
            " (%d ticks after the Work as before it there ended)" % since[o.get("id")] if o.get("id") in since else "", o.get("outcome"),
            "; her master in sight %s ticks, nearest %s blocks%s" % (m.get("seen"), m.get("nearest", "?"),
                " (at her side: he may have had a hand in it)" if is_int(m.get("nearest")) and m["nearest"] <= WORK_RANGE else "") if isinstance(m, dict) else ""))
        for name, label in (("crops", "as she began"), ("crops_end", "as she left it")):
            st = (o.get(name) or {}).get("stages")
            if is_stages(st):
                print("          stages %s: %s" % (label, "; ".join("%s %s" % (k.split(":")[-1], a) for k, a in sorted(st.items()))))
        if o.get("id") in growth:
            ticks, what = growth[o["id"]]
            print("          since she left it, %d ticks between her two looks: %s" % (ticks, "; ".join(what)))

    print("\nRuns:")
    by_run = defaultdict(list)
    for o in runs:
        by_run[(o.get("routine"), o.get("hash"), o.get("as"))].append(o)
    for key in sorted(by_run, key=str):
        rs = by_run[key]
        c = Counter(o.get("outcome") for o in rs)
        active = [o["ticks"] - o["paused"] for o in rs if o.get("outcome") == "done" and is_int(o.get("ticks")) and is_int(o.get("paused"))]
        print("  %s (%s), %s: %d; done %d, failed %d, called off %d; ticks at it when done: %s" % (
            key[0], key[1], key[2], len(rs), c["done"], c["failed"], c["cancelled"] + c["stopped"],
            "median %d" % statistics.median(active) if active else "none"))
    print("\nErrands: " + ", ".join("%s %d" % kv for kv in Counter(o.get("errand") for o in errands).most_common()))
    classes = [(o, k) for o in lines if o.get("kind") == "step" for k in (o.get("kinds") or [])
               if isinstance(k, dict) and isinstance(k.get("item"), str) and k["item"].startswith("#")]
    if classes:
        print("\nItem classes (0.26.2): %d steps moved by class" % len(classes))
        for c in sorted(set(k["item"] for _, k in classes)):
            mine = [(o, k) for o, k in classes if k["item"] == c]
            got = Counter()
            for _, k in mine:
                got.update(k.get("got") or {})
            print("  %-16s %s; came to %s" % (c, ", ".join("%s %d" % kv for kv in Counter(o["op"] for o, _ in mine).most_common()),
                                            ", ".join("%d %s" % (n, i) for i, n in got.most_common()) or "nothing"))
    called = [o for o in lines if o.get("kind") == "step" and isinstance(o.get("call"), dict)]
    if called:
        print("\nCalls (0.26.3): %d steps inside called routines" % len(called))
        for name in sorted(set(o["call"].get("routine") for o in called)):
            mine = [o for o in called if o["call"].get("routine") == name]
            saved = set(o["call"]["hash"] for o in mine if o["call"].get("hash"))
            print("  %-16s %3d steps (%s); called in %d ways (by the hash of its steps as called)%s%s" % (
                name, len(mine), ", ".join("%s %d" % kv for kv in Counter(o.get("op") for o in mine).most_common()),
                len(set(o["call"].get("steps_hash") for o in mine)),
                "; saved %s (by its own hash, 0.26.4)" % ("one way" if len(saved) == 1 else "%d ways" % len(saved)) if saved else "",
                "; failed %d" % sum(1 for o in mine if o.get("outcome") == "failed") if any(o.get("outcome") == "failed" for o in mine) else ""))
    taken = [o for o in lines if o.get("kind") == "step" and "caught" in o]
    untils = [o for o in lines if o.get("kind") == "step" and o.get("op") == "work_as" and o.get("until")]
    if taken or untils:
        print("\nRoutines phase 3 (0.26.0):")
        print("  failed steps that were taken: %d%s" % (len(taken), "".join(
            "; by %s %d (%s)" % (k, len(v), ", ".join("%s %d" % kv for kv in Counter((o.get("why") or {}).get("key") for o in v).most_common()))
            for k, v in sorted(((k, [o for o in taken if o["caught"] == k]) for k in set(o["caught"] for o in taken))))))
        if untils:
            by = Counter("passed" if o.get("passed") else o.get("ended") for o in untils)
            worked = sorted(o["worked"] for o in untils if o.get("ended") == "until" and not o.get("passed") and is_int(o.get("worked")))
            print("  Work as with an until: %d; ended by the until %d, by its hours %d, passed without working %d%s" % (
                len(untils), by["until"], by["hours"], by["passed"],
                "; worked before the until held: median %d, %d to %d (of %s asked)" % (
                    statistics.median(worked), worked[0], worked[-1], "/".join(str(x) for x in sorted(set(o.get("asked") for o in untils)))) if worked else ""))
            late = [o for o in untils if not o.get("passed")]
            more = sum(1 for o in late if (o.get("gain") or {}).get("minecraft:wheat", 0) > (o.get("crops") or {}).get("ripe", 0))
            print("  of the %d that worked, Wheat over the ripe crops she remembered as she began in %d" % (len(late), more))
    marks = {}
    for o in lines:  # the latest word on an outcome counts
        if o.get("kind") == "feedback" and isinstance(o.get("on"), str):
            marks[(o["_file"], o["on"])] = o
    print("\nHer master's word on what she did (0.25.1): %d outcomes marked; %s" % (
        len(marks), ", ".join("%s %d" % kv for kv in Counter(o.get("verdict") for o in marks.values()).most_common()) or "none"))
    for o in list(marks.values())[-show:]:
        print("  day %s  %s: %s%s" % (o.get("day"), o.get("verdict"), o.get("what"), "  (\"%s\")" % o["note"] if o.get("note") else ""))


def arrived(o):
    w = o["walk"]
    return w.get("short") == 0 and w.get("actual", 0) > 0


def left_out(o):
    """A walk she left out partway (she went straight on to the next errand): flagged, or, in lines of 0.24.0, a step
    that is done with its walk short. Not a walk that failed to arrive."""
    w = o["walk"]
    return bool(w.get("left")) or (o.get("outcome") == "done" and w.get("short", 0) > 0)


def where(o, siblings):
    """Where a step was done: its place; else the place of the step before it in the same run or errand, if that
    ended within 4 blocks of where this one began (a Work as names no place: she works where she stands); else the spot."""
    if o.get("place"):
        return o["place"]
    before = [x for x in siblings if x.get("t", 0) <= o.get("t", 0) - o.get("ticks", 0) + 1 and x is not o and x.get("place")]
    if before and is_pos(o.get("at")):
        last = max(before, key=lambda x: x.get("t", 0))
        end = (last.get("walk") or {}).get("to_at")
        if is_pos(end) and (last.get("walk") or {}).get("short") == 0 and max(abs(a - b) for a, b in zip(end, o["at"])) <= 4:
            return last["place"] + " (from the step before)"
    return "%s" % (o.get("at"),)


def crops(c):
    return "%d of %d ripe" % (c["ripe"], c["total"]) if isinstance(c, dict) and "total" in c else "not seen"


def is_stages(v):
    return isinstance(v, dict) and bool(v) and all(
        isinstance(k, str) and isinstance(a, list) and len(a) >= 2 and all(is_int(n) and n >= 0 for n in a) for k, a in v.items())


def grown(before, after):
    """What the stage counts of two looks at a field say: for each crop, how many, how far they moved up on average,
    and whether any went back. Crops only grow, so the count at or above any stage can only rise; where it fell,
    someone cut, trampled or replanted in between."""
    out = []
    for crop in sorted(set(before) | set(after)):
        a, b = before.get(crop), after.get(crop)
        if a is None or b is None or len(a) != len(b) or sum(a) != sum(b) or sum(a) == 0:
            out.append("%s: %s then %s, not the same crops" % (crop.split(":")[-1], a, b))
            continue
        n = sum(a)
        up = (sum(k * c for k, c in enumerate(b)) - sum(k * c for k, c in enumerate(a))) / n
        back = any(sum(b[k:]) < sum(a[k:]) for k in range(len(a)))
        out.append("%s: %d crops, %+.2f stages a crop, %d at the last stage%s" % (
            crop.split(":")[-1], n, up, b[-1], "; SOME WENT BACK (cut, trampled or replanted by someone else?)" if back else ""))
    return out


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("paths", nargs="+", help="outcome files, or folders of them")
    ap.add_argument("--check-only", action="store_true", help="check the lines and print nothing else")
    ap.add_argument("--show", type=int, default=12, help="how many Work as steps to print (the newest)")
    ap.add_argument("--unmarked", default="", metavar="N=VERSION,...",
                    help="for lines before a file's first version line: from line N on, the version that wrote them")
    args = ap.parse_args()
    try:
        unmarked = sorted((int(a), b) for a, b in (x.split("=") for x in args.unmarked.split(",") if x.strip()))
    except ValueError:
        ap.error("--unmarked takes pairs like 1=0.24.2,18=0.24.3")
    files, lines, broken = load(args.paths, unmarked)
    by_file, all_ids = defaultdict(set), defaultdict(set)
    for o in lines:
        if o.get("kind") in ("errand", "run") and isinstance(o.get("id"), str):
            by_file[o["_file"]].add(o["id"])
        if o.get("kind") in ("errand", "run", "step") and isinstance(o.get("id"), str):
            all_ids[o["_file"]].add(o["id"])
    # per file, the oldest line that age could have dropped: anything but a def, a version line, a Work as step, or a
    # mark (0.25.2: kept exactly as long as the line it names, so a mark on a Work as step can be older than the rest)
    edge = {}
    for o in lines:
        if o.get("kind") in ("errand", "run", "step") and o.get("op") != "work_as" and is_int(o.get("t")):
            edge[o["_file"]] = min(edge.get(o["_file"], o["t"]), o["t"])
    problems = list(broken)
    seen = defaultdict(set)
    done_runs = {(o["_file"], o["id"]) for o in lines if o.get("kind") == "run" and o.get("outcome") == "done" and isinstance(o.get("id"), str)}
    since_0260 = {o["_file"] for o in lines if o.get("kind") == "run" and "steps_hash" in o}
    mod = {}  # the mod's version that wrote the lines from here on, by file (its `version` lines)
    mod_t = {}  # ... and the game time of that `version` line
    begun = defaultdict(set)  # by file: the runs and errands whose begin line has been read
    stepped = defaultdict(set)  # by file: the runs and errands a step has been read of
    own = {}  # (file, run, called routine) -> its own hash: one routine is saved one way while a run goes
    for o in lines:
        if o.get("kind") == "version" and isinstance(o.get("mod"), str):
            mod[o["_file"]] = tuple(int(x) for x in re.findall(r"\d+", o["mod"])[:3])
            mod_t[o["_file"]] = o.get("t", 0)
        bad = check(o, all_ids[o["_file"]] if o.get("kind") == "feedback" else by_file[o["_file"]], edge.get(o["_file"]))
        # 0.26.0: a routine's run goes on past a failed step only when something took the failure, and the line says what
        # (a Wait until whose time was up is written failed with why timeout and is no failure of the run: nothing takes it)
        if (o.get("kind") == "step" and o.get("outcome") == "failed" and "caught" not in o and o["_file"] in since_0260
                and (o["_file"], o.get("in")) in done_runs
                and not (o.get("op") == "wait_until" and (o.get("why") or {}).get("key") == "timeout")):
            bad.append("failed with nothing to take it, in a run that is done")
        # 0.26.6: a begin line comes before every step of its run or errand, once; a run that began under 0.26.6 has one;
        # a Work as that was not passed over says her cuts
        # 0.26.9: a begin, run or errand line says her mode
        if not o.get("imagined") and mod.get(o["_file"], (0,)) >= (0, 26, 9) and o.get("kind") in ("begin", "run", "errand") and "mode" not in o:
            bad.append("no mode on a %s line of 0.26.9 or later" % o["kind"])
        if not o.get("imagined") and mod.get(o["_file"], (0,)) >= (0, 26, 6):
            if o.get("kind") == "begin" and isinstance(o.get("in"), str):
                if o["in"] in begun[o["_file"]]:
                    bad.append("a second begin line of %s" % o["in"])
                if o["in"] in stepped[o["_file"]]:
                    bad.append("the begin line comes after a step of %s" % o["in"])
                begun[o["_file"]].add(o["in"])
            if o.get("kind") == "step" and isinstance(o.get("in"), str):
                stepped[o["_file"]].add(o["in"])
            if (o.get("kind") == "run" and o.get("id") not in begun[o["_file"]] and is_int(o.get("t")) and is_int(o.get("ticks"))
                    and o["t"] - o["ticks"] - (o.get("paused") or 0) >= mod_t.get(o["_file"], 0)):
                bad.append("a run that began under 0.26.6 with no begin line")
            if o.get("kind") == "step" and o.get("op") == "work_as" and not o.get("passed") and "cuts" not in o:
                bad.append("a Work as with no cuts (left off only when the hook at TLM's harvest call is not in place)")
        # 0.26.4: a step inside a call says the called routine's own hash, the same all through a run
        if o.get("kind") == "step" and isinstance(o.get("call"), dict):
            h = o["call"].get("hash")
            if h is None and mod.get(o["_file"], (0,)) >= (0, 26, 4):
                bad.append("call with no hash of the called routine as saved")
            elif isinstance(h, str) and own.setdefault((o["_file"], o.get("in"), o["call"].get("routine")), h) != h:
                bad.append("call.hash %s, and %s earlier in this run for the same routine" % (h, own[(o["_file"], o.get("in"), o["call"].get("routine"))]))
        if o.get("kind") not in ("def", "version") and isinstance(o.get("id"), str):
            if o["id"] in seen[o["_file"]]:
                bad.append("the id is in the file twice")
            seen[o["_file"]].add(o["id"])
        problems += ["%s:%d %s %s: %s" % (o["_file"], o["_n"], o.get("kind"), o.get("op") or o.get("errand") or o.get("routine") or "", "; ".join(bad))] if bad else []
    orphans = sum(1 for p in problems if "no such errand or run" in p)
    print("%d files, %d lines; %d with something wrong%s" % (
        len(files), len(lines), len(problems),
        " (%d of them a step whose errand or run has no line: lost at a stop, or not ended yet)" % orphans if orphans else ""))
    aged = sum(1 for o in lines if o.get("_aged"))
    if aged:
        print("  (%d more are Work as steps older than every line age could have dropped: kept with no limit, their run's line is gone)" % aged)
    for p in problems[:40]:
        print("  " + p)
    if len(problems) > 40:
        print("  ... and %d more" % (len(problems) - 40))
    if not args.check_only and lines:
        print()
        reading(lines, args.show)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
