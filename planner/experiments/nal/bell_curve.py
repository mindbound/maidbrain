#!/usr/bin/env python3
"""A new kind of sound, learned case by case, and what she is told (planner/nal-step2-plan.md).

    python3 bell_curve.py --shots RUN[:SCENES] [--shots ...] --bell RUN:15 [--bell ...] --test RUN:15 --learned V3_FILE

She starts from her cases of shots (the odd rounds of --shots). Bell cases (the odd rounds of --bell) are
added 0, 1, 2, 5, 10, 25, 50 at a time, drawn at random 20 times each, and the even rounds of --test are
judged every time by "pool two" and "plain two" of degrees.py. Once as it stands (A), once with what her
ears called the sound as one more plain property (B). In B also: one told sentence with no cases, right
("when the sound is an alarm, one with empty hands made it") and wrong ("... a Cow made it"), each as nine
cases' worth of evidence for that rule (a told truth value of 1.0; 0.9), the wrong one then met by cases.
"""

import argparse
import random

import cases
import degrees
import replay
import score_scenes

TOLD = {"right": (("hand", "empty"), ("what", "alarm")), "wrong": (("kind", "minecraft:cow"), ("what", "alarm"))}


def values(learner, one):
    held, _, steps = degrees.beliefs(one, learner.walk)
    return {"pool two": {i: replay.e(learner.graded.pool(held[i], True)) for i in held},
            "plain two": {i: replay.e(learner.plain.judge(steps[i])) for i in held}}


def judged(learner, learned, tested):
    """Per judge: rounds where the one who rang is named, rounds (that can be told) where it comes first,
    and rounds with a Cow by in which the Cow is named."""
    out = {name: [0, 0, 0] for name in ("pool two", "plain two")}
    for one in tested:
        mine = values(learner, one)
        for name, vals in mine.items():
            said = learned.said(name, vals)
            out[name][0] += 1 if one["source"] in said else 0
            others = [v for i, v in vals.items() if i != one["source"]]
            if cases.can_tell(one["folder"], one["line"]) and (not others or vals[one["source"]] > max(others)):
                out[name][1] += 1
            out[name][2] += len([i for i in said if one["props"][i]["kind"] == "minecraft:cow"])
    return out


def tell(learner, key, sign):
    for table in (learner.graded.pair, learner.plain.pair):
        table[key][0] += sign * 9.0
        table[key][1] += sign * 9.0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--shots", action="append", required=True)
    parser.add_argument("--bell", action="append", required=True)
    parser.add_argument("--test", required=True)
    parser.add_argument("--learned", required=True)
    parser.add_argument("--draws", type=int, default=20)
    args = parser.parse_args()
    walk = replay.read_learned(args.learned).walk
    shots = [one for spec in args.shots for one in degrees.rounds_of(spec, 1)]
    bells = [one for spec in args.bell for one in degrees.rounds_of(spec, 1)]
    tested = degrees.rounds_of(args.test, 0)
    told_rounds = len([1 for one in tested if cases.can_tell(one["folder"], one["line"])])
    cows = len([1 for one in tested if any(p["kind"] == "minecraft:cow" for p in one["props"].values())])
    print("%d cases of shots, %d bell cases to draw from, %d bell rounds judged (%d can be told, %d with a Cow by)" % (
        len(shots), len(bells), len(tested), told_rounds, cows))
    for what in (False, True):
        degrees.WHAT = what
        learner = degrees.Learner(walk)
        for one in shots:
            learner.add_round(one)
        pairs = {"pool two": [], "plain two": []}
        for one in shots:  # what the values are worth, from the shots, each judged from the others
            learner.add_round(one, -1)
            for name, vals in values(learner, one).items():
                pairs[name] += [(v, 1.0 if i == one["source"] else 0.0) for i, v in vals.items()]
            learner.add_round(one, 1)
        learned = replay.Learned({"words": {name: score_scenes.words_of(p) for name, p in pairs.items()}})
        print("%s" % ("B: a case says what kind of sound it was" if what else "A: as it stands, a case does not say what kind of sound it was"))
        print("  %-12s %5s   %-28s %-28s" % ("told", "cases", "pool two: named/25, first/%d" % told_rounds, "plain two: named/25, first/%d" % told_rounds) + ("   the Cow named, of %d rounds (pool two, plain two)" % cows))
        for told in ((None, "right", "wrong") if what else (None,)):
            if told:
                tell(learner, TOLD[told], 1)
            for count in (0, 1, 2, 5, 10, 25, 50):
                if count > len(bells):
                    continue
                total = {name: [0.0, 0.0, 0.0] for name in pairs}
                draws = 1 if count in (0, len(bells)) else args.draws
                for draw in range(draws):
                    chosen = random.Random(1000 * count + draw).sample(bells, count)
                    for one in chosen:
                        learner.add_round(one)
                    for name, got in judged(learner, learned, tested).items():
                        total[name] = [a + b / draws for a, b in zip(total[name], got)]
                    for one in chosen:
                        learner.add_round(one, -1)
                print("  %-12s %5d   %-28s %-28s   %.1f, %.1f" % (told or "nothing", count, "%.1f, %.1f" % tuple(total["pool two"][:2]),
                                                                 "%.1f, %.1f" % tuple(total["plain two"][:2]), total["pool two"][2], total["plain two"][2]))
            if told:
                tell(learner, TOLD[told], -1)


if __name__ == "__main__":
    main()
