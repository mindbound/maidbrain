#!/usr/bin/env python3
"""What the rules "v3" will say of a scene, worked out before the scene is run.

    python3 expect.py [--learned FILE]

It makes up small rounds in the recording's own format (she stands at the origin and faces east, a wall
14 blocks ahead, the spot 16 blocks ahead, as in the first run of the scripted scenes) and puts them
through replay.py as committed. Her ears are made up from the first run's odd rounds: a muffled shot is
placed give or take 0.46 of its distance, a clear one give or take 0.17, one through glass (muffled a
little, and by Core's word not "blocked") give or take 0.30, and the estimate is tried at the true spot
and 0.45 and 0.9 of that radius off to either side.

The numbers are for planner/nal-scoring-plan.md ("The second run"). Nothing here is a result.
"""

import argparse

import replay

HER = [0.0, 0.0, 0.0]
SPOT = [16.0, 0.0, 0.0]
PISTOL = "scguns:defender_pistol"


def creature(name, kind, at, hand=None, leaves=None, back=None):
    """hand: None not made out, "" seen empty, or an item. leaves: (tick, how, at, velocity). back: (tick, at)."""
    types = {"pillager": ("minecraft:pillager", True), "husk": ("minecraft:husk", True),
             "villager": ("minecraft:villager", False), "cow": ("minecraft:cow", False)}
    return {"id": name, "type": types[kind][0], "hostile": types[kind][1], "at": at, "hand": hand, "leaves": leaves, "back": back}


def a_round(creatures, delay, muffled, source_at=None, looks=(), offset=0.0, share=None):
    """Rows of one round: sightings at tick 0, leavings, her looks (tick from, tick to, yaw), one shot."""
    source_at = source_at or SPOT
    shot = 100 + int(delay * 20)
    far = replay.math.dist(HER, source_at)
    radius = (share or (0.46 if muffled else 0.17)) * far
    rows = [{"t": 0, "kind": "start", "settings": dict(replay.VIEW)}]
    for c in creatures:
        seen = {"t": 0, "kind": "seen", "id": c["id"], "what": c["id"], "madeOut": True, "at": c["at"], "type": c["type"], "hostile": c["hostile"]}
        if c["hand"] is not None:
            seen["hand"] = c["hand"]
        rows.append(seen)
        if c["leaves"]:
            tick, how, at, velocity = c["leaves"]
            rows.append({"t": tick + 10, "kind": "left", "id": c["id"], "how": how, "last": tick, "at": at, "vel": velocity})
        if c["back"]:
            tick, at = c["back"]
            rows.append(dict(seen, t=tick, at=at))
    for tick in range(0, shot + 1, 20):
        yaw = -90.0
        for start, end, turned in looks:
            if start <= tick <= end:
                yaw = turned
        rows.append({"t": tick, "kind": "self", "at": HER, "yaw": yaw})
    rows.append({"t": shot, "kind": "heard", "sound": "gunshot", "est": [source_at[0], source_at[1], source_at[2] - offset * radius],
                 "r": radius, "blocked": muffled})
    rows.sort(key=lambda r: (r["t"], r["kind"] != "start"))
    return rows, shot, radius


def say(rows, shot, learned):
    heard = [r for r in rows if r["kind"] == "heard"][0]
    known = replay.knowledge(rows, shot, by_kind=True)
    judged = replay.judge_v3(known, heard["est"], heard["r"], heard["blocked"], rows, shot, learned)
    values = {i: replay.e(v[0]) for i, v in judged.items()}
    return values, learned.chances("v3", values) or {}, learned.said("v3", values)


def expect(title, learned, make, delays=(10,)):
    print(title)
    for delay in delays:
        names, lows, highs, low_chance, high_chance, words = [], {}, {}, {}, {}, {}
        for offset in (-0.9, -0.45, 0.0, 0.45, 0.9):
            rows, shot, _ = make(delay, offset)
            values, chances, said = say(rows, shot, learned)
            for i, value in values.items():
                if i not in names:
                    names.append(i)
                lows[i], highs[i] = min(lows.get(i, 9), value), max(highs.get(i, 0), value)
                low_chance[i], high_chance[i] = min(low_chance.get(i, 9), chances.get(i, 0)), max(high_chance.get(i, 0), chances.get(i, 0))
                words.setdefault(i, set()).add(said.get(i, "nothing"))
        if not names:
            print("    %4g s  nobody in her memory: nothing" % delay)
        for i in names:
            print("    %4g s  %-26s value %.2f to %.2f  chance %.2f to %.2f  %s" % (
                delay, i, lows[i], highs[i], low_chance[i], high_chance[i], " / ".join(sorted(words[i]))))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--learned", default="learned-2026-11-28_14-10-10-odd.json")
    args = parser.parse_args()
    learned = replay.read_learned(args.learned)
    print("v3 learned from: %s\n" % learned.source)
    walks_behind = (100, "hidden", [14.8, 0.0, 4.4], [1.9, 0.0, -0.7])  # as the walker of the first run left her sight

    def walker(kind="pillager", hand=PISTOL, name=None):
        return creature(name or ("a %s with a gun, went behind the wall" % kind if hand == PISTOL else "a %s, went behind the wall" % kind), kind, [8.0, 0.0, 7.0], hand, walks_behind)

    # A. Two in her sight at the spot of a clear shot, 10 blocks off; one fires.
    near = [10.0, 0.0, 0.0]
    for label, other in (("the other holds a gun too", creature("the other, with a gun", "pillager", [10.0, 0.0, 1.5], PISTOL)),
                         ("the other holds a crossbow", creature("the other, with a crossbow", "pillager", [10.0, 0.0, 1.5], "minecraft:crossbow")),
                         ("the other is a villager, hand seen empty", creature("the villager, empty hand", "villager", [10.0, 0.0, 1.5], "")),
                         ("the other is a villager, hand not made out", creature("the villager, hand unknown", "villager", [10.0, 0.0, 1.5])),
                         ("the other with a gun stands 4 blocks off", creature("the other, 4 blocks off", "pillager", [10.0, 0.0, 4.0], PISTOL))):
        expect("A. Two in her sight, a clear shot at 10 blocks: " + label, learned,
               lambda d, o, other=other: a_round([creature("the one who fires", "pillager", near, PISTOL), other], d, False, near, offset=o), (2,))
    # B. The one who fires stands behind glass in her sight. Core (2026-11-28): glass muffles a sound without
    # "blocking" it; `blocked` wants more than a quarter of a block of solid blocks, wool or closed doors.
    expect("B. Behind glass, in her sight, 12 blocks off: a shot muffled a little, not blocked", learned,
           lambda d, o: a_round([creature("the one who fires, seen", "pillager", [12.0, 0.0, 0.0], PISTOL)], d, False, [12.0, 0.0, 0.0], offset=o, share=0.30), (2,))
    expect("B'. Behind a door with a window, in her sight (blocked, yet seen): not in the run, the gap that is left", learned,
           lambda d, o: a_round([creature("the one who fires, seen", "pillager", [12.0, 0.0, 0.0], PISTOL)], d, True, [12.0, 0.0, 0.0], offset=o), (2,))
    # C. She is not watching while it is hidden.
    turned = lambda d: [(120, 100 + int(d * 20), 90.0)]
    expect("C1. She turns her back once it is hidden; a shot from behind the wall (the walker, or someone unseen: the same to her)", learned,
           lambda d, o: a_round([walker()], d, True, looks=turned(d), offset=o), (2, 10, 60))
    expect("C2. The same, and she has turned back 2 s before the shot; the wall as she left it", learned,
           lambda d, o: a_round([walker()], d, True, looks=[(120, 100 + int(d * 20) - 40, 90.0)], offset=o), (10, 60))
    def came_out(d, o):
        c = walker()
        c["back"] = (100 + int(d * 20) - 20, [22.0, 0.0, -12.0])
        c["id"] = "the walker, seen again 14 blocks from the spot"
        return a_round([c], d, True, looks=[(120, 100 + int(d * 20) - 40, 90.0)], offset=o)
    expect("C3. The same, and on turning back she sees the walker in the open, 14 blocks from the spot; someone unseen fires", learned, came_out, (10, 60))
    # D. Other covers.
    expect("D1. A pillar: as the first run's scene 1 to her (hand seen)", learned, lambda d, o: a_round([walker()], d, True, offset=o), (10,))
    expect("D2. A wall 15 wide: it fires 10 blocks along from where it went behind", learned,
           lambda d, o: a_round([walker()], d, True, [16.0, 0.0, -6.0], offset=o), (10,))
    def at_distance(wall):
        scale = wall / 14.0
        gone = (100, "hidden", [14.8 * scale, 0.0, 4.4], [1.9, 0.0, -0.7])
        return lambda d, o: a_round([creature("a pillager with a gun, went behind the wall", "pillager", [8.0 * scale, 0.0, 7.0], PISTOL if wall <= 12 else None, gone),
                                     creature("a villager in sight, 3 blocks from the spot", "villager", [wall - 1.0, 0.0, 1.0])], d, True, [wall + 2.0, 0.0, 0.0], offset=o)
    expect("D3. The wall at 8 blocks, a villager in sight beside it", learned, at_distance(8.0), (10,))
    expect("D4. The wall at 24 blocks (no hand made out at that distance), a villager in sight beside it", learned, at_distance(24.0), (10,))
    # E. The kinds in other roles.
    expect("E1. A villager seen with a gun walks behind the wall and fires", learned, lambda d, o: a_round([walker("villager")], d, True, offset=o), (2, 10, 60, 150))
    # Core: she reads a hand within 12 blocks, so the one standing by with a hand she can read is 10 blocks from her.
    for label, hand, at in (("a crossbow, 10 blocks from her", "minecraft:crossbow", [10.0, 0.0, 1.0]), ("empty hands, 10 blocks from her", "", [10.0, 0.0, 1.0]),
                            ("its hand not made out, 3 blocks from the spot", None, [13.0, 0.0, 1.0])):
        expect("E2. Someone unseen fires; a pillager stands in her sight, " + label, learned,
               lambda d, o, hand=hand, at=at: a_round([creature("the pillager standing by", "pillager", at, hand)], d, True, offset=o), (10,))
    expect("E3. A pillager, its hand not made out, walks behind the wall; someone unseen fires (to her: as if it fired)", learned,
           lambda d, o: a_round([walker("pillager", None, "a pillager, hand unknown, went behind")], d, True, offset=o), (10,))
    expect("E4. A villager, its hand not made out, walks behind the wall; someone unseen fires", learned,
           lambda d, o: a_round([walker("villager", None, "a villager, hand unknown, went behind")], d, True, offset=o), (10,))


if __name__ == "__main__":
    main()
