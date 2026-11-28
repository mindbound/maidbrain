#!/usr/bin/env python3
"""Experiment B: the same scenarios through OpenNARS for Applications (ONA).

Two encodings of each "who" scenario:
  lasting  the premises experiment A uses, as lasting beliefs with the same projected confidences.
           This asks only what ONA's own control derives from the same evidence.
  events   what she perceived, as events in order, with cycles passing between them.
           This is ONA's native way in; confidences and time are then ONA's own business.
Sequence scenarios ("ask ... next") are always given as events.

Usage: run_ona.py [--nar PATH] [--cycles 100,1000,3000] scenario.txt [more.txt ...]
"""
import argparse
import re
import resource
import subprocess
import sys
import time

SEEN = 0.9
TAU_PLACE = 200.0
TAU_HOLDING = 1200.0
SAY = 0.6
TICKS_PER_CYCLE = 10.0


def is_gun(item):
    return item is not None and any(w in item for w in ("revolver", "gun", "rifle"))


def parse(path):
    sc = {"kinds": {}, "seen": [], "heard": [], "events": [], "asks": [], "expect": {}}
    for raw in open(path, encoding="utf-8"):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        p = line.split()
        if p[0] == "kind":
            sc["kinds"][p[1]] = p[2]
        elif p[0] == "seen":
            sc["seen"].append((float(p[1]), p[2], p[4], p[6] if len(p) > 6 else None))
        elif p[0] == "heard":
            sc["heard"].append((float(p[1]), p[2], p[4]))
        elif p[0] == "event":
            sc["events"].append((float(p[1]), p[2]))
        elif p[0] == "ask":
            sc["asks"].append((float(p[1]), p[2], p[3]))
        elif p[0] == "expect":
            sc["expect"][p[1]] = p[2] == "said"
    return sc


def tv(f, c):
    return " %%%.2f;%.4f%%" % (f, min(c, 0.99))


def lasting(sc, cycles):
    """Experiment A's premises as lasting beliefs, then the questions."""
    t, sound, place = sc["heard"][-1]
    lines = ["*volume=0", "*motorbabbling=false"]
    for who, kind in sc["kinds"].items():
        last = last_holding = None
        for s in sc["seen"]:
            if s[1] != who or s[0] > t:
                continue
            last = s
            if s[3] is not None:
                last_holding = s
        if last is None:
            continue
        c = SEEN / (1 + (t - last[0]) / TAU_PLACE)
        lines.append("<({%s} * %s) --> at>.%s" % (who, place, tv(1 if last[2] == place else 0, c)))
        if kind == "animal":
            lines.append("<{%s} --> [armed]>.%s" % (who, tv(0, SEEN)))
        elif last_holding is not None:
            c = SEEN / (1 + (t - last_holding[0]) / TAU_HOLDING)
            lines.append("<{%s} --> [armed]>.%s" % (who, tv(1 if is_gun(last_holding[3]) else 0, c)))
    lines += ["<({src} * %s) --> at>." % place, "<{src} --> [armed]>.", "<{src} --> [%s]>." % sound, str(cycles)]
    for who in sc["kinds"]:
        lines.append("<{%s} --> [%s]>?" % (who, sound))
    return lines


def events(sc, cycles):
    """What she perceived, in order, as events."""
    items = []
    for t, who, place, holding in sc["seen"]:
        items.append((t, "<({%s} * %s) --> at>. :|:" % (who, place)))
        if holding is not None:
            items.append((t, "<{%s} --> [armed]>. :|:%s" % (who, "" if is_gun(holding) else tv(0, SEEN))))
    for who, kind in sc["kinds"].items():
        if kind == "animal":
            items.append((-1, "<{%s} --> [armed]>.%s" % (who, tv(0, SEEN))))
    for t, sound, place in sc["heard"]:
        items += [(t, "<({src} * %s) --> at>. :|:" % place), (t, "<{src} --> [armed]>. :|:"), (t, "<{src} --> [%s]>. :|:" % sound)]
    for t, name in sc["events"]:
        items.append((t, "%s. :|:" % name))
    items.sort(key=lambda x: x[0])
    lines, now = ["*volume=0", "*motorbabbling=false"], None
    for t, text in items:
        if now is not None and t > now:
            lines.append(str(max(1, int((t - now) / TICKS_PER_CYCLE))))
        lines.append(text)
        now = max(t, now or t)
    lines.append(str(cycles))
    for _, what, arg in sc["asks"]:
        if what == "who":
            lines += ["<{%s} --> [%s]>? :\\:" % (who, arg) for who in sc["kinds"]]
        else:
            followers = sorted({n for _, n in sc["events"] if n != arg})
            lines += ["<%s =/> %s>?" % (arg, n) for n in followers]
    return lines


def run(nar, lines):
    t0 = time.time()
    p = subprocess.run([nar, "shell"], input=("\n".join(lines) + "\n").encode(), capture_output=True, timeout=600)
    out = p.stdout.decode("utf-8", "replace")
    answers, question = {}, None
    for line in out.splitlines():
        if line.startswith("Input: ") and "?" in line:
            question = line[7:].split("?")[0].strip()
        elif line.startswith("Answer: ") and question is not None:
            m = re.search(r"frequency=([0-9.]+), confidence=([0-9.]+)", line)
            answers[question] = (float(m.group(1)), float(m.group(2))) if m else None
            question = None
    return answers, time.time() - t0


def subject(question):
    m = re.match(r"<\{(\w+)\} -->", question)
    if m:
        return m.group(1)
    m = re.match(r"<\w+ =/> (\w+)>", question)
    return m.group(1) if m else question


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--nar", default="/home/claude/opennars/OpenNARS-for-Applications/NAR")
    ap.add_argument("--cycles", default="100,1000,3000")
    ap.add_argument("files", nargs="+")
    a = ap.parse_args()
    budgets = [int(x) for x in a.cycles.split(",")]
    for path in a.files:
        sc = parse(path)
        print(path.split("/")[-1])
        who = any(k == "who" for _, k, _ in sc["asks"])
        modes = [("lasting", lasting), ("events", events)] if who else [("events", events)]
        for name, encode in modes:
            for cycles in budgets:
                answers, secs = run(a.nar, encode(sc, cycles))
                parts, ok = [], 0
                for q, truth in answers.items():
                    s = subject(q)
                    if truth is None:
                        parts.append("%s: none" % s)
                        e = 0.5
                    else:
                        e = truth[1] * (truth[0] - 0.5) + 0.5
                        parts.append("%s: f=%.2f c=%.2f e=%.2f" % (s, truth[0], truth[1], e))
                    if s in sc["expect"] and (e >= SAY) == sc["expect"][s]:
                        ok += 1
                print("  %-7s %5d cycles  %5.1f s  met %d of %d   %s" % (name, cycles, secs, ok, len(sc["expect"]), "; ".join(parts)))
    print("(peak memory of one ONA process: %.0f MB)" % (resource.getrusage(resource.RUSAGE_CHILDREN).ru_maxrss / 1024.0))


if __name__ == "__main__":
    sys.exit(main())
