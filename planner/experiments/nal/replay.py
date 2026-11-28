#!/usr/bin/env python3
"""Who made that sound? Experiments A and B on a recording of what she perceived.

    python3 replay.py RECORDING.jsonl [--nar path/to/NAR] [--sound gunshot] [--cycles 100] [--learned FILE]

RECORDING is a file of Maid Brain's `/maidbrain record` (0.23.0, `logs/maidbrain-senses/`; the format is
in the README, "Recording what she perceives"). Sounds of one kind that follow each other closely are one
episode. For each episode the script collects what she knew then about every creature in her memory, from
the perceived fields only (`truth` and `track` are not read for it), and asks both reasoners who made the
sound:

- A:  experiment A's calculus (a/NalA.java, whoCaused), with the evidence it works on told in four ways:
      "v3"    the rules revised after the first run of the scripted scenes (2026-11-28), see judge_v3
              below; what they learn from her experience is read from --learned (score_scenes.py
              writes it);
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
# For "v3". WALK: how far a creature is from where she last saw it grows with the square root of the time
# since, sqrt(WALK * seconds); 2.0 blocks squared a second is the mean of distance squared over time in the
# 31 times she saw a creature again in the first recording of play (those seen again are the ones that
# stayed or came back, so it is on the low side). COVER: a guess, not tuned and not judged by the scenes
# (they have one wall): how far a creature may be from where it went behind something while she has kept
# watching the place and it has not come out. KEEP: how long her memory keeps a creature (Core's Tracks).
WALK = 2.0
COVER = 6.0
# With a record of how often a reasoner's values were right (Learned.words): she says "could be" from this
# chance and "probably" from that one. They are the scoring plan's own numbers for what the words must be worth.
COULD = 0.30
LIKELY = 0.75
KEEP = {"long": 6000, "short": 2400}
VIEW = {"range": 48.0, "centre": 60.0, "side": 100.0}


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


def knowledge(rows, now, by_kind=False):
    """What she knew at `now` about each creature in her memory, from the perceived fields.

    by_kind: her memory keeps a hostile, a player or a maid for 6,000 ticks and any other creature for
    2,400, as Core's Tracks does (the rules up to "v2" took 6,000 for all)."""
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
            if row.get("type"):
                track["type"] = row["type"]
            if row.get("hostile") or row.get("person") or row.get("maid") or row.get("master"):
                track["keep"] = "long"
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
        if track["ago"] <= (KEEP[track.get("keep", "short")] if by_kind else MEMORY):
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


class Learned:
    """What the rules "v3" take from her experience and not from a constant. score_scenes.py --learn writes it.

    kinds:  per creature type, [those seen with a gun in hand, those whose hand she made out].
    strong: [times it was the source, times] a single creature stood in her sight within the spot of a
            sound that nothing muffled.
    walk:   blocks squared a second, see WALK.
    words:  per reasoner, what its values have been worth: the two numbers of a curve from a value to
            the chance that such a value was the source."""

    def __init__(self, data=None):
        data = data or {}
        self.kinds = data.get("kinds", {})
        self.strong = data.get("strong", [0, 0])
        self.walk = data.get("walk", WALK)
        self.words = data.get("words", {})
        self.source = data.get("from", "nothing learned: constants only")

    def chance(self, name, value):
        """The chance that a value like this one was the source, by the curve learned; None without one."""
        words = self.words.get(name)
        if not words:
            return None
        return 1.0 / (1.0 + math.exp(-(words["a"] * value + words["b"])))

    def chances(self, name, values):
        """{creature: chance that it was the source}, or None without a record for this reasoner.

        One sound has one source. So the chances of the creatures she has in mind cannot add up to more
        than one; where they do, they are scaled down to one. What is left under one is "someone she did
        not see". This is ours and not NAL's: its choice rule picks the best answer and does not weigh
        rivals against each other."""
        if not self.words.get(name):
            return None
        chances = {i: self.chance(name, v) for i, v in values.items()}
        total = sum(chances.values())
        return {i: c / max(1.0, total) for i, c in chances.items()}

    def said(self, name, values):
        """{creature: "probably" or "could be"} for those she would name.

        With a record: from the chances, "could be" from COULD and "probably" from LIKELY. Without one:
        from the values, at SAY and PROBABLY, the marks set before any scene existed ("probably" only
        with no rival)."""
        chances = self.chances(name, values)
        if chances is None:
            named = [i for i, v in values.items() if v >= SAY]
            return {i: "probably" if values[i] >= PROBABLY and len(named) < 2 else "could be" for i in named}
        return {i: "probably" if c >= LIKELY else "could be" for i, c in chances.items() if c >= COULD}

    def data(self):
        return {"from": self.source, "kinds": self.kinds, "strong": self.strong, "walk": self.walk, "words": self.words}


def read_learned(path):
    if not path:
        return Learned()
    with open(path, encoding="utf-8") as file:
        return Learned(json.load(file))


def view_of(rows):
    settings = rows[0].get("settings", {}) if rows and rows[0].get("kind") == "start" else {}
    return {name: float(settings.get(name, VIEW[name])) for name in VIEW}


def in_view(me, point, view):
    """Is `point` inside what she sees from where she stands and faces (walls not counted)?"""
    dx, dz = point[0] - me["at"][0], point[2] - me["at"][2]
    far = math.hypot(dx, dz)
    if far < 1.0:
        return True
    yaw = math.radians(me.get("yaw", 0.0))
    angle = math.degrees(math.acos(max(-1.0, min(1.0, (-math.sin(yaw) * dx + math.cos(yaw) * dz) / far))))
    return (angle <= view["centre"] and far <= view["range"]) or (angle <= view["side"] and far <= view["range"] / 2)


def watched(rows, point, since, now, view):
    """She had `point` in her view at every look at herself from `since` to `now`, awake and loaded throughout."""
    looks = 0
    for row in rows:
        if row["t"] < since or row["t"] > now:
            continue
        if row["kind"] in ("pause", "resume"):
            return False
        if row["kind"] == "self":
            if row.get("asleep") or not in_view(row, point, view):
                return False
            looks += 1
    return looks > 0


def evidence_v3(track, spot, radius, blocked, rows, now, view, learned, without=()):
    """What she knows that bears on "it made that sound", as judgments on three properties the source has.

    At the spot. As "v2", with two changes. The spread around where it probably is grows with the square
    root of the time since she saw it, at the rate her own re-sightings give (learned.walk); "v2" took
    the farthest it could have gone. And not seeing is evidence: a creature that went behind something
    is still there if she has kept the place in view since and it has not come out (the spread is then
    COVER and the belief as firm as a sighting); a creature that left her sight in the open has not
    gone to a spot she kept looking towards (evidence against, fading with the time a sprint around
    her view would take).

    Can fire. As "v2"; and where she never made out its hand, what she has seen in the hands of its
    kind (learned.kinds), as a deduction from the kind to this one.

    Behind something. New: a muffled sound came from behind something, and a creature she is looking
    at is not behind something; one that went behind something is, until it may have come out.

    Returns a dict: there, has, behind, source_behind, distance, stayed, at_spot."""
    ago = track["ago"] / 20.0
    in_sight = track["left"] is None
    hid = track["left"] == "hidden"
    velocity = track.get("vel") or [0.0, 0.0, 0.0]
    carried = min(ago, CARRY)
    guess = [track["at"][i] + velocity[i] * carried for i in range(3)]
    radius = max(radius, SPOT)
    distance = math.dist(guess, spot)
    watching = "watch" not in without
    stayed = (not in_sight) and hid and watching and watched(rows, track["at"], track["last"], now, view)
    if in_sight:
        width, sure = 0.0, SEEN
    elif stayed:
        width, sure = COVER, SEEN
    else:
        if "walk" in without:
            width = min(SPEED, max(WANDER, math.sqrt(sum(v * v for v in velocity)))) * ago
        else:
            width = math.sqrt(learned.walk * ago)
        sure = SEEN / (1 + width / radius)
    there = (math.exp(-distance ** 2 / (2 * (radius + width) ** 2)), sure)
    if (not in_sight) and (not hid) and watching and watched(rows, spot, track["last"], now, view):
        detour = math.pi * view["range"] / SPEED
        there = revision(there, (0.0, SEEN / (1 + ago / detour)))
    has = None
    if track["kind"] == "animal":
        has = (0.0, SEEN)
    elif track["hand"] is not None:
        item, when = track["hand"]
        if is_gun(item):
            has = projected((1.0, SEEN), now - when, TAU_HOLDING)
        elif track["kind"] != "person":
            has = projected((0.0, SEEN), now - when, TAU_HOLDING)
    if has is None and "defaults" not in without:
        seen = learned.kinds.get(track.get("type") or "")
        if seen and seen[1] > 0:
            share, sure_of_kind = seen[0] / seen[1], seen[1] / (seen[1] + K)
            has = (share, max(share, 1 - share) * SEEN * sure_of_kind)
    behind = source_behind = None
    if blocked is not None and "blocked" not in without:
        source_behind = (1.0 if blocked else 0.0, SEEN)
        if in_sight:
            behind = (0.0, SEEN)
        elif hid:
            behind = (1.0, SEEN) if stayed else projected((1.0, SEEN), track["ago"], TAU_PLACE)
        else:
            behind = projected((0.0, SEEN), track["ago"], TAU_PLACE)
    at_spot = in_sight and math.dist(track["at"], spot) <= radius and (has is None or has[0] >= 0.5)
    return {"there": there, "has": has, "behind": behind, "source_behind": source_behind, "distance": distance,
            "stayed": stayed, "at_spot": at_spot}


def judge_v3(known, spot, radius, blocked, rows, now, learned, without=()):
    """Experiment A's whoCaused with the evidence of "v3", and one strong rule beside it.

    Every property the creature shares with the source, or does not, is evidence on "it is like the
    source" (comparison); the pieces are added (revision), and "the source made the sound" is carried
    over (analogy). That is "v2" with a third property.

    The strong rule: the only creature in her sight within the spot of a sound that nothing muffled made
    it. That is no likeness, it is a rule she can count the truth of (learned.strong), and from a rule
    the conclusion is a deduction. Where both speak, the one with the higher confidence stands (the
    choice rule; they share evidence, so they are not added).

    Returns {creature id: (did, parts)}; parts as evidence_v3, plus "rule" where the strong rule spoke."""
    view = view_of(rows)
    parts = {t["id"]: evidence_v3(t, spot, radius, blocked, rows, now, view, learned, without) for t in known}
    judged = {}
    alone = [i for i, p in parts.items() if p["at_spot"]]
    for track in known:
        p = parts[track["id"]]
        plus = total = 0.0
        for mine, its in ((p["there"], (1.0, SEEN)), (p["has"], (1.0, SEEN)), (p["behind"], p["source_behind"])):
            if mine is None or its is None:
                continue
            both = mine[1] * its[1]
            plus += mine[0] * its[0] * both
            total += (1 - (1 - mine[0]) * (1 - its[0])) * both
        did = analogy((1.0, SEEN), of_evidence(plus, total) or (0.5, 0.0))
        if blocked is False and alone == [track["id"]] and learned.strong[1] > 0 and "strong" not in without:
            rule = (learned.strong[0] / learned.strong[1], learned.strong[1] / (learned.strong[1] + K))
            deduced = (rule[0], rule[0] * SEEN * rule[1])
            if deduced[1] > did[1]:
                did = deduced
                p["rule"] = True
        judged[track["id"]] = (did, p)
    return judged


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


def tv(t):
    return " %%%.2f;%.2f%%" % (t[0], max(0.01, min(0.99, t[1])))


def ask_ona(nar, known, judged, sound, cycles):
    """The "v2" evidence as lasting beliefs; returns ({name: (f, c)}, seconds, statements)."""
    lines = ["*volume=0", "*motorbabbling=false"]
    for i, track in enumerate(known):
        _, there, has, _ = judged[track["id"]]
        lines.append("<({c%d} * spot) --> at>.%s" % (i, tv(there)))
        if has is not None:
            lines.append("<{c%d} --> [armed]>.%s" % (i, tv(has)))
    return run_ona(nar, lines, [], known, sound, cycles)


def ask_ona3(nar, known, judged, sound, cycles):
    """The "v3" evidence as lasting beliefs (at the spot, armed, behind something); returns as ask_ona.
    The strong rule is not given to it."""
    lines = ["*volume=0", "*motorbabbling=false"]
    source = []
    for i, track in enumerate(known):
        parts = judged[track["id"]][1]
        lines.append("<({c%d} * spot) --> at>.%s" % (i, tv(parts["there"])))
        if parts["has"] is not None:
            lines.append("<{c%d} --> [armed]>.%s" % (i, tv(parts["has"])))
        if parts["behind"] is not None:
            lines.append("<{c%d} --> [behind]>.%s" % (i, tv(parts["behind"])))
            source = ["<{src} --> [behind]>.%s" % tv(parts["source_behind"])]
    return run_ona(nar, lines, source, known, sound, cycles)


def run_ona(nar, lines, source, known, sound, cycles):
    statements = len(lines) - 2 + 3 + len(source)
    lines = lines + ["<({src} * spot) --> at>.", "<{src} --> [armed]>.", "<{src} --> [%s]>." % sound] + source + [str(cycles)]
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
    parser.add_argument("--learned", help="what the rules v3 learned (a file of score_scenes.py --learn); without it, constants only")
    args = parser.parse_args()
    learned = read_learned(args.learned)
    rows = read(args.recording)
    start = rows[0]["t"]
    found = episodes(rows, args.sound, args.gap)
    print("%s: %d lines, %.0f s; %d episode(s) of %s" % (os.path.basename(args.recording), len(rows), (rows[-1]["t"] - start) / 20.0, len(found), args.sound))
    print("v3 learned from: %s" % learned.source)
    tally = {"v3": [0, 0], "v2": [0, 0], "near": [0, 0], "place": [0, 0], "ona": [0, 0]}  # true source said, others said
    for number, heard in enumerate(found, 1):
        now = heard[0]["t"]
        spot = [sum(h["est"][i] for h in heard) / len(heard) for i in range(3)]
        radius = sum(h.get("r", 0.0) for h in heard) / len(heard)
        place = heard[0].get("place")
        known = knowledge(rows, now)
        sources = [h.get("truth", {}).get("src") for h in heard]
        source = max(set(sources), key=sources.count)
        blocked = heard[0].get("blocked")
        v3 = judge_v3(knowledge(rows, now, by_kind=True), spot, radius, blocked, rows, now, learned)
        v2 = {t["id"]: judge_a(t, spot, radius, place, now, "v2") for t in known}
        near = {t["id"]: judge_a(t, spot, radius, place, now, "near") for t in known}
        named = {t["id"]: judge_a(t, spot, radius, place, now, "place") for t in known}
        ona, seconds, statements = (None, 0.0, 0)
        if args.nar:
            ona, seconds, statements = ask_ona(args.nar, known, v2, args.sound, args.cycles)
        print("\nEpisode %d: %d x %s from %.1f s; she places it %.0f blocks off, give or take %.1f%s; her words: %s" % (
            number, len(heard), args.sound, (now - start) / 20.0, heard[0].get("dist", 0), radius,
            ", behind something" if heard[0].get("blocked") else "", ", ".join(sorted({h.get("what", "?") for h in heard}))))
        print("  %-26s %-8s %-12s %-8s %-11s %-11s %-6s %-6s %-6s %-7s %-6s" % ("in her memory", "kind", "last seen", "to spot", "there (v2)", "armed (v2)", "A v3", "A v2", "A near", "A place", "ONA"))
        for track in sorted(known, key=lambda t: -e(v3[t["id"]][0]) if t["id"] in v3 else 0.0):
            did, there, has, distance = v2[track["id"]]
            ona_e = "-" if not ona or track["id"] not in ona else "%.2f" % e(ona[track["id"]])
            v3_e = "gone" if track["id"] not in v3 else "%.2f%s" % (e(v3[track["id"]][0]), "!" if v3[track["id"]][1].get("rule") else "")
            mark = "  <- the real source" if track["id"] == source else ""
            print("  %-26s %-8s %-12s %-8s %-11s %-11s %-6s %-6.2f %-6.2f %-7.2f %-6s%s" % (
                track["what"][:26], track["kind"], "in sight" if track["ago"] == 0 else "%.0f s ago" % (track["ago"] / 20.0),
                "%.0f b" % distance, "%.2f;%.2f" % there, "-" if has is None else "%.0f;%.2f" % has,
                v3_e, e(did), e(near[track["id"]][0]), e(named[track["id"]][0]), ona_e, mark))
        if source not in near:
            print("  the real source is not in her memory (%s)" % source)
        for name, values in (("v3", {i: e(v[0]) for i, v in v3.items()}), ("v2", {i: e(v[0]) for i, v in v2.items()}), ("near", {i: e(v[0]) for i, v in near.items()}),
                             ("place", {i: e(v[0]) for i, v in named.items()}), ("ona", {i: e(v) for i, v in (ona or {}).items()})):
            if name == "ona" and not args.nar:
                continue
            said = learned.said(name, values)
            tally[name][0] += 1 if source in said else 0
            tally[name][1] += len([i for i in said if i != source])
            what = {t["id"]: t["what"] for t in known}
            print("  %-8s says: %s" % ("A " + name if name != "ona" else "ONA", ", ".join(
                said[i] + " " + what[i] for i in sorted(said, key=lambda i: -values[i])) or "someone she didn't see"))
        if args.nar:
            print("  ONA: %d statements, %.1f s%s" % (statements, seconds, "" if ona is not None else " (given up)"))
    print("\nOver %d episode(s): the real source named / others named:" % len(found))
    for name in ("v3", "v2", "near", "place") + (("ona",) if args.nar else ()):
        print("  %-8s %d / %d" % ("A " + name if name != "ona" else "ONA", tally[name][0], tally[name][1]))


if __name__ == "__main__":
    main()
