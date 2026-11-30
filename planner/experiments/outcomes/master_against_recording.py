#!/usr/bin/env python3
"""Sets the `master` values of her outcome log against a recording of her senses.

    python3 master_against_recording.py RECORDING.jsonl OUTCOMES.jsonl

Since 0.24.3 a step line says for how many ticks she had her master in sight (`master.seen`) and how near she saw
him (`master.nearest`). A recording of her senses (the `/maidbrain senses record` file of the same stretch of play)
says the same thing from the other side: a `seen` record when her sight makes him out anew or something about the
sighting changes, a `left` record when she loses him, with the tick of the last sighting. From those the stretches
in which she had him in sight are put together, and each step that lies inside the recording is compared:

  - `master.seen` against the ticks of the step inside such a stretch or within 30 ticks after its end (the log
    counts her track as "seen now" for 30 ticks after the last sighting);
  - `master.nearest` against the nearest sighting the recording wrote down in the step. The recording does not
    write every sighting, so the log's value may be lower; it should not be higher.

Both files are of play and hold the base's coordinates: they are read where they lie and stay out of git.
"""
import json
import sys

SEEN_NOW = 30  # Events.SEEN_NOW: ticks after the last sighting in which her track still counts as seen


def load(path):
    with open(path, encoding="utf-8") as fh:
        return [json.loads(t) for t in fh if t.strip()]


def stretches(rec, who):
    """(first sighting, last sighting) of each stretch in which she had `who` in sight."""
    ev = sorted([(o["t"], 0) for o in rec if o.get("kind") == "seen" and o.get("id") == who]
                + [(o["last"], 1) for o in rec if o.get("kind") == "left" and o.get("id") == who])
    out, start = [], None
    for t, lost in ev:  # at one tick a sighting comes before the loss that names it as the last
        if not lost and start is None:
            start = t
        if lost and start is not None:
            out.append((start, t))
            start = None
    if start is not None:
        out.append((start, max(o["t"] for o in rec if "t" in o)))
    return out


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    rec, lines = load(sys.argv[1]), load(sys.argv[2])
    who = next((o["id"] for o in rec if o.get("kind") == "seen" and o.get("master")), None)
    if who is None:
        sys.exit("the recording has no sighting of her master")
    t0, t1 = min(o["t"] for o in rec if "t" in o), max(o["t"] for o in rec if "t" in o)
    iv = stretches(rec, who)
    steps = [o for o in lines if o.get("kind") == "step" and o["t"] - o.get("ticks", 0) >= t0 and o["t"] <= t1]
    print("recording: ticks %d to %d, %d stretches with her master in sight; %d steps of the log inside it" % (t0, t1, len(iv), len(steps)))
    print("%-15s %-30s %6s | %-13s | %-22s | %s" % ("word", "what", "ticks", "log: seen", "recording: seen (+%d)" % SEEN_NOW, "nearest: log, recording"))
    worst, higher = 0, 0
    for o in steps:
        a, b = o["t"] - o["ticks"], o["t"]
        m = o.get("master") or {}
        inside = sum(1 for t in range(a, b + 1) if any(x <= t <= y for x, y in iv))
        tail = sum(1 for t in range(a, b + 1) if any(x <= t <= y + SEEN_NOW for x, y in iv))
        near = [x["dist"] for x in rec if x.get("kind") == "seen" and x.get("id") == who and a <= x["t"] <= b]
        worst = max(worst, abs(m.get("seen", 0) - tail))
        if near and "nearest" in m and m["nearest"] > min(near) + 1:
            higher += 1
        print("%-15s %-30s %6d | %-13s | %6d (%d)%s | %s, %s" % (
            o.get("op"), o.get("what", "")[:30], o["ticks"], m.get("seen", "-"), inside, tail, " " * 9,
            m.get("nearest", "-"), "%.1f" % min(near) if near else "-"))
    print("largest difference in ticks seen: %d; steps whose nearest in the log is above the recording's: %d" % (worst, higher))
    return 0


if __name__ == "__main__":
    sys.exit(main())
