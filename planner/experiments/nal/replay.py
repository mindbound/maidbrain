#!/usr/bin/env python3
"""Who made that sound? Experiments A and B on a recording of what she perceived.

    python3 replay.py RECORDING.jsonl [--nar path/to/NAR] [--sound gunshot] [--cycles 100]

RECORDING is a file of Maid Brain's `/maidbrain record` (0.23.0, `logs/maidbrain-senses/`; the format is
in the README, "Recording what she perceives"). Sounds of one kind that follow each other closely are one
episode. For each episode the script collects what she knew then about every creature in her memory, from
the perceived fields only (`truth` and `track` are not read for it), and asks both reasoners who made the
sound:

- A:  experiment A's calculus (a/NalA.java, whoCaused), with the evidence it works on told in three ways:
      "v2"    the rules rebuilt after the first recording (2026-11-28), see evidence_v2 below;
      "near"  the first rules: it could have got from where she last saw it to the sound's estimated
              spot in the time since, at a sprint; what it last held counts for or against "armed";
      "place" the scripted rule: the named place of her last sighting is the named place of the sound.
- B:  ONA, given the "v2" evidence as lasting beliefs, as in b/run_ona.py (needs --nar).

Then it reads `truth` and says whether the real source was named.
"""

import argparse
import json
import math
import os
import subprocess
import sys
import time

# Experiment A's constants (a/NalA.java).
K = 1.0
SEEN = 0.9
TAU_PLACE = 200.0
TAU_HOLDING = 1200.0
SAY = 0.6
PROBABLY = 0.75
# New for recordings, not tuned: how fast a creature may have gone since she last saw it
# (blocks a second; a player's sprint), and how long her memory of a creature counts (ticks).
SPEED = 5.6
MEMORY = 6000
# For "v2", guesses to be judged on recordings they were not written from: the least speed a creature
# out of sight is taken to have (it may have wandered), how long it is taken to have kept the velocity
# it left with (seconds), and the least radius of a sound's spot (blocks).
WANDER = 0.5
CARRY = 2.0
SPOT = 0.5


def e(t):
    return t[1] * (t[0] - 0.5) + 0.5


def of_evidence(w_plus, w):
    return None if w <= 0 else (w_plus / w, w / (w + K))


def revision(a, b):
    wa, wb = K * a[1] / (1 - a[1]), K * b[1] / (1 - b[1])
    return of_evidence(wa * a[0] + wb * b[0], wa + wb)


def comparison(a, b):
    either = 1 - (1 - a[0]) * (1 - b[0])
    return of_evidence(a[0] * b[0] * a[1] * b[1], either * a[1] * b[1]) or (0.0, 0.0)


def analogy(a, b):  # a an inheritance, b a similarity
    return (a[0] * b[0], b[0] * a[1] * b[1])


def projected(t, ticks, tau):
    return (t[0], t[1] / (1 + abs(ticks) / tau))


def is_gun(item):
    return item.startswith("scguns:")


def read(path):
    rows = []
    with open(path, encoding="utf-8") as lines:
        for line in lines:
            if line.strip():
                rows.append(json.loads(line))
    return rows


def kind_of(seen):
    """person, monster or animal, from what she could tell."""
    if seen.get("item") or seen.get("what", "").endswith("on the ground"):
        return "item"
    if seen.get("person") or seen.get("master") or seen.get("maid") or "villager" in seen.get("type", ""):
        return "person"
    if seen.get("hostile"):
        return "monster"
    if seen.get("what") == "someone":
        return "person"
    return "animal"


def knowledge(rows, now):
    """What she knew at `now` about each creature in her memory, from the perceived fields."""
    tracks = {}
    for row in rows:
        if row["kind"] == "seen" and row["t"] <= now:
            track = tracks.setdefault(row["id"], {"id": row["id"], "kind": "animal", "what": row.get("what", "?"), "hand": None, "left": None})
            track["last"], track["at"], track["place"], track["left"] = row["t"], row["at"], row.get("place"), None
            track["vel"] = None
            if row.get("madeOut") or track.get("made") is None:
                track["what"] = row.get("what", track["what"])
            if row.get("madeOut"):
                track["made"] = True
                track["kind"] = kind_of(row)
            elif not track.get("made"):
                track["kind"] = kind_of(row)
            if "hand" in row:
                track["hand"] = (row["hand"], row["t"])
        elif row["kind"] == "left" and row["t"] <= now and row["id"] in tracks:
            track = tracks[row["id"]]
            if row.get("last", row["t"]) >= track["last"]:
                track["left"], track["last"], track["at"] = row.get("how"), row.get("last", row["t"]), row.get("at", track["at"])
                track["vel"] = row.get("vel")
                track["place"] = row.get("place", track["place"])
    known = []
    for track in tracks.values():
        if track["kind"] == "item" or track["left"] in ("died", "gone"):
            continue
        in_sight = track["left"] is None
        track["ago"] = 0 if in_sight else now - track["last"]
        if track["ago"] <= MEMORY:
            known.append(track)
    return known


def episodes(rows, sound, gap):
    found = []
    for row in rows:
        if row["kind"] == "heard" and row.get("sound") == sound:
            if found and row["t"] - found[-1][-1]["t"] <= gap:
                found[-1].append(row)
            else:
                found.append([row])
    return found


def evidence_v2(track, spot, radius, now):
    """What her last sighting says about "it was at the spot" and "it can fire". Returns (there, has, distance).

    Was it there? Where it probably is now: where she last saw it, moved on for a moment by the velocity
    it left with. Around that, a spread that grows with the time since at the speed it had (at least a
    wander). The closer the sound's spot is to that, measured in spot radius plus spread, the higher the
    frequency. The confidence is that of a sighting, divided by 1 + spread / radius: this is NAL's
    projection with a horizon of its own for every case, the time the creature needs to cross the
    sound's spot. A still creature's place stays informative; a running one's is soon worth little.

    Can it fire? Having is not holding. A gun seen in its hand is evidence that it has one, fading slowly.
    Something else in the hand of a mob, which holds what it has, is evidence against. In the hand of a
    person it is no evidence either way: what a person holds changes in a moment."""
    ago = track["ago"] / 20.0
    velocity = track.get("vel") or [0.0, 0.0, 0.0]
    speed = min(SPEED, max(WANDER, math.sqrt(sum(v * v for v in velocity))))
    carried = min(ago, CARRY)
    guess = [track["at"][i] + velocity[i] * carried for i in range(3)]
    spread = speed * ago
    radius = max(radius, SPOT)
    distance = math.dist(guess, spot)
    there = (math.exp(-distance ** 2 / (2 * (radius + spread) ** 2)), SEEN / (1 + spread / radius))
    has = None
    if track["kind"] == "animal":
        has = (0.0, SEEN)
    elif track["hand"] is not None:
        item, when = track["hand"]
        if is_gun(item):
            has = projected((1.0, SEEN), now - when, TAU_HOLDING)
        elif track["kind"] != "person":
            has = projected((0.0, SEEN), now - when, TAU_HOLDING)
    return there, has, distance


def judge_a(track, spot, radius, place, now, rule):
    """Experiment A's whoCaused for one creature. Returns (did, there, has, distance)."""
    if rule == "v2":
        there, has, distance = evidence_v2(track, spot, radius, now)
        same = comparison(there, (1.0, SEEN))
        if has is not None:
            same = revision(same, comparison(has, (1.0, SEEN)))
        return analogy((1.0, SEEN), same), there, has, distance
    distance = math.dist(track["at"], spot)
    if rule == "near":
        is_there = distance <= radius + SPEED * track["ago"] / 20.0
    else:
        is_there = track.get("place") is not None and track.get("place") == place
    there = projected((1.0 if is_there else 0.0, SEEN), track["ago"], TAU_PLACE)
    same = comparison(there, (1.0, SEEN))
    has = None
    if track["kind"] == "animal":
        has = (0.0, SEEN)
    elif track["hand"] is not None:
        item, when = track["hand"]
        has = projected((1.0 if is_gun(item) else 0.0, SEEN), now - when, TAU_HOLDING)
    if has is not None:
        same = revision(same, comparison(has, (1.0, SEEN)))
    return analogy((1.0, SEEN), same), there, has, distance


def ask_ona(nar, known, judged, sound, cycles):
    """The "v2" evidence as lasting beliefs; returns ({name: (f, c)}, seconds, statements)."""
    def tv(t):
        return " %%%.2f;%.2f%%" % (t[0], max(0.01, min(0.99, t[1])))
    lines = ["*volume=0", "*motorbabbling=false"]
    for i, track in enumerate(known):
        _, there, has, _ = judged[track["id"]]
        lines.append("<({c%d} * spot) --> at>.%s" % (i, tv(there)))
        if has is not None:
            lines.append("<{c%d} --> [armed]>.%s" % (i, tv(has)))
    statements = len(lines) - 2 + 3
    lines += ["<({src} * spot) --> at>.", "<{src} --> [armed]>.", "<{src} --> [%s]>." % sound, str(cycles)]
    lines += ["<{c%d} --> [%s]>?" % (i, sound) for i in range(len(known))]
    start = time.time()
    try:
        done = subprocess.run([nar, "shell"], input=("\n".join(lines) + "\n").encode(), stdout=subprocess.PIPE,
                              stderr=subprocess.STDOUT, timeout=300)
    except subprocess.TimeoutExpired:
        return None, 300.0, statements
    seconds = time.time() - start
    answers = [line for line in done.stdout.decode("utf-8", errors="replace").split("\n") if line.startswith("Answer:")]
    result = {}
    for i, answer in enumerate(answers[:len(known)]):
        if "frequency=" in answer:
            result[known[i]["id"]] = (float(answer.split("frequency=")[1].split(",")[0]), float(answer.split("confidence=")[1].split()[0]))
    return result, seconds, statements


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("recording")
    parser.add_argument("--nar", help="an ONA binary, for experiment B")
    parser.add_argument("--sound", default="gunshot", help="the kind of sound to ask about (default gunshot)")
    parser.add_argument("--gap", type=int, default=40, help="ticks between sounds of one episode (default 40)")
    parser.add_argument("--cycles", type=int, default=100)
    args = parser.parse_args()
    rows = read(args.recording)
    start = rows[0]["t"]
    found = episodes(rows, args.sound, args.gap)
    print("%s: %d lines, %.0f s; %d episode(s) of %s" % (os.path.basename(args.recording), len(rows), (rows[-1]["t"] - start) / 20.0, len(found), args.sound))
    tally = {"v2": [0, 0], "near": [0, 0], "place": [0, 0], "ona": [0, 0]}  # true source said, others said
    for number, heard in enumerate(found, 1):
        now = heard[0]["t"]
        spot = [sum(h["est"][i] for h in heard) / len(heard) for i in range(3)]
        radius = sum(h.get("r", 0.0) for h in heard) / len(heard)
        place = heard[0].get("place")
        known = knowledge(rows, now)
        sources = [h.get("truth", {}).get("src") for h in heard]
        source = max(set(sources), key=sources.count)
        v2 = {t["id"]: judge_a(t, spot, radius, place, now, "v2") for t in known}
        near = {t["id"]: judge_a(t, spot, radius, place, now, "near") for t in known}
        named = {t["id"]: judge_a(t, spot, radius, place, now, "place") for t in known}
        ona, seconds, statements = (None, 0.0, 0)
        if args.nar:
            ona, seconds, statements = ask_ona(args.nar, known, v2, args.sound, args.cycles)
        print("\nEpisode %d: %d x %s from %.1f s; she places it %.0f blocks off, give or take %.1f%s; her words: %s" % (
            number, len(heard), args.sound, (now - start) / 20.0, heard[0].get("dist", 0), radius,
            ", behind something" if heard[0].get("blocked") else "", ", ".join(sorted({h.get("what", "?") for h in heard}))))
        print("  %-26s %-8s %-12s %-8s %-11s %-11s %-6s %-6s %-7s %-6s" % ("in her memory", "kind", "last seen", "to spot", "there (v2)", "armed (v2)", "A v2", "A near", "A place", "ONA"))
        for track in sorted(known, key=lambda t: -e(v2[t["id"]][0])):
            did, there, has, distance = v2[track["id"]]
            ona_e = "-" if not ona or track["id"] not in ona else "%.2f" % e(ona[track["id"]])
            mark = "  <- the real source" if track["id"] == source else ""
            print("  %-26s %-8s %-12s %-8s %-11s %-11s %-6.2f %-6.2f %-7.2f %-6s%s" % (
                track["what"][:26], track["kind"], "in sight" if track["ago"] == 0 else "%.0f s ago" % (track["ago"] / 20.0),
                "%.0f b" % distance, "%.2f;%.2f" % there, "-" if has is None else "%.0f;%.2f" % has,
                e(did), e(near[track["id"]][0]), e(named[track["id"]][0]), ona_e, mark))
        if source not in near:
            print("  the real source is not in her memory (%s)" % source)
        for name, values in (("v2", {i: e(v[0]) for i, v in v2.items()}), ("near", {i: e(v[0]) for i, v in near.items()}),
                             ("place", {i: e(v[0]) for i, v in named.items()}), ("ona", {i: e(v) for i, v in (ona or {}).items()})):
            if name == "ona" and not args.nar:
                continue
            said = [i for i, value in values.items() if value >= SAY]
            tally[name][0] += 1 if source in said else 0
            tally[name][1] += len([i for i in said if i != source])
            what = {t["id"]: t["what"] for t in known}
            print("  %-8s says: %s" % ("A " + name if name != "ona" else "ONA", ", ".join(
                ("probably " if values[i] >= PROBABLY and len(said) < 2 else "could be ") + what[i] for i in sorted(said, key=lambda i: -values[i])) or "someone she didn't see"))
        if args.nar:
            print("  ONA: %d statements, %.1f s%s" % (statements, seconds, "" if ona is not None else " (given up)"))
    print("\nOver %d episode(s): the real source named / others named:" % len(found))
    for name in ("v2", "near", "place") + (("ona",) if args.nar else ()):
        print("  %-8s %d / %d" % ("A " + name if name != "ona" else "ONA", tally[name][0], tally[name][1]))


if __name__ == "__main__":
    main()
