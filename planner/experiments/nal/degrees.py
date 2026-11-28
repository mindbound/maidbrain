#!/usr/bin/env python3
"""Who made a sound, learned from cases: degrees in place of steps (planner/nal-degrees-plan.md).

    python3 degrees.py --cases RUN[:SCENES] [--cases ...] --learned V3_FILE [--test RUN[:SCENES]] [--show]

--cases: a run whose odd rounds are her cases (":14" or ":1-7,9-13" picks scenes; scene 8 is never one).
--test:  a run whose even rounds are judged, once. Without it: a rehearsal on the cases alone, each round
         judged from the others.

As cases.py, with three changes. A magnitude she perceives is a statement held to a degree: "at the
sound" is exp(-d^2 / (2 (r + w)^2)) for a creature d from where the sound was placed, r the sound's own
give or take and w how far the creature may have gone since she last saw it (0 in her sight, else
sqrt(walk * seconds) with the walk she learned); "near her" is 1 - d / the range of her sight. Each has
its opposite. For what is out of her sight she is less sure: 0.9 / (1 + w / r). And the sound has one
property of its own, muffled or clear.

Learning is NAL's induction with those truth values: a creature counts for a rule as far as it has the
property and as far as she is sure of it; a rule over two properties takes the product. Judging is
deduction from the rule or from its negation, whichever concludes with more confidence, then the choice
rule over all rules that apply.

Judges: "two" (rules of one and two properties) and "one rule", both NAL; "bayes steps" (naive Bayes on
the stepped properties of cases.py and the sound's) and "bayes gauss" (naive Bayes with a normal curve for
each of the two distances), the yardsticks; v3 as held and the one nearest the sound beside them.
"""

import argparse
import collections
import math
import os
import zlib

import cases
import replay
import score_scenes

PLAIN = ("kind", "hand", "sight", "moving")
FAMILIES = ("her", "hand", "kind", "moving", "place", "sight", "sound")  # in the order sorted keys come in
GROUPS = [(f,) for f in FAMILIES] + [(a, b) for i, a in enumerate(FAMILIES) for b in FAMILIES[i + 1:]]
JUDGES = ("plain two", "bayes plain", "pool two", "pool once", "pool", "two", "one rule", "bayes steps", "bayes gauss")
# Step 1 of the plan from here (planner/nal-step1-step3-plan.md): no formula and no degree, plain properties only.
PLAIN9 = ("kind", "hand", "sight", "moving", "sound", "from the sound", "from her", "nearest", "out of sight")
# Step 2 (planner/nal-step2-plan.md): with WHAT on, a case also says what her ears called the sound.
WHAT = False


def pick(spec):
    """"RUN:1-7,9" -> (RUN, {1..7, 9}); "RUN" -> (RUN, None)."""
    if ":" not in os.path.basename(spec):
        return spec, None
    folder, text = spec.rsplit(":", 1)
    scenes = set()
    for part in text.split(","):
        low, _, high = part.partition("-")
        scenes |= set(range(int(low), int(high or low) + 1))
    return folder, scenes


def rounds_of(spec, parity):
    folder, scenes = pick(spec)
    found = []
    for line in cases.manifest(folder):
        if line["scene"] == 8 or line["round"] % 2 != parity or (scenes and line["scene"] not in scenes):
            continue
        one = cases.a_round(folder, line)
        if one:
            one["folder"] = folder
            found.append(one)
    return found


def beliefs(one, walk):
    """Per creature: what she holds of it when the sound is heard, as statements with a truth value
    {(family, value): (degree, confidence)}; and the two distances as numbers, for the Gaussian yardstick."""
    rows, shot = one["rows"], one["shot"]
    now = shot["t"]
    me = [row for row in rows if row["kind"] == "self" and row["t"] <= now][-1]["at"]
    reach = replay.view_of(rows)["range"]
    give = max(shot["radius"], replay.SPOT)
    sound = "muffled" if shot["blocked"] else "clear"
    what = {"bell": "alarm", "horn": "alarm"}.get(one["line"].get("kind"), "gunshot")  # her ears' kind of sound
    held, numbers, steps = {}, {}, {}
    for track in one["known"]:
        props = one["props"][track["id"]]
        gone = 0.0 if track["left"] is None else math.sqrt(walk * track["ago"] / 20.0)
        sure = replay.SEEN / (1 + gone / give)
        from_sound, from_her = math.dist(track["at"], shot["spot"]), math.dist(track["at"], me)
        at = math.exp(-from_sound ** 2 / (2 * (give + gone) ** 2))
        near = max(0.0, 1 - from_her / reach)
        mine = {(family, props[family]): (1.0, replay.SEEN) for family in PLAIN}
        mine[("sound", sound)] = (1.0, replay.SEEN)
        if WHAT:
            mine[("what", what)] = (1.0, replay.SEEN)
        mine[("place", "at the sound")] = (at, sure)
        mine[("place", "not at the sound")] = (1 - at, sure)
        mine[("her", "near her")] = (near, replay.SEEN)
        mine[("her", "far from her")] = (1 - near, replay.SEEN)
        held[track["id"]] = mine
        numbers[track["id"]] = (from_sound / (give + gone), from_her)
        away = None if track["left"] is None else track["ago"] / 20.0
        steps[track["id"]] = dict(props, sound=sound, what=what, **{
            "out of sight": "in sight" if away is None else "under 5 s" if away < 5 else "under 30 s" if away < 30 else "longer"})
    order = sorted(one["known"], key=lambda t: math.dist(t["at"], shot["spot"]))
    for k, track in enumerate(order):
        steps[track["id"]]["nearest"] = "the only one" if len(order) == 1 else "the nearest" if k == 0 else "not the nearest"
    return held, numbers, steps


def weight(truth):
    """How much a creature counts for a rule: as far as it has the property, and as far as she is sure."""
    return truth[0] * truth[1] / replay.SEEN


class Graded:
    """What her cases add up to, with degrees. single and pair: {key: [evidence for, evidence]}."""

    def __init__(self):
        self.single = collections.defaultdict(lambda: [0.0, 0.0])
        self.pair = collections.defaultdict(lambda: [0.0, 0.0])

    @staticmethod
    def pairs(mine):
        keys = sorted(mine)
        return [(a, b) for i, a in enumerate(keys) for b in keys[i + 1:] if a[0] != b[0]]

    def add(self, mine, is_maker, sign=1, slot=None):
        """slot: with a number, this creature is evidence for the rules of one group of families only (the
        groups in turn), so that no two rules rest on the same creature."""
        group = None if slot is None else GROUPS[slot % len(GROUPS)]
        for key, truth in mine.items():
            if group is None or group == (key[0],):
                self.single[key][0] += sign * weight(truth) * (1 if is_maker else 0)
                self.single[key][1] += sign * weight(truth)
        for a, b in self.pairs(mine):
            if group is None or group == (a[0], b[0]):
                both = weight(mine[a]) * weight(mine[b])
                self.pair[(a, b)][0] += sign * both * (1 if is_maker else 0)
                self.pair[(a, b)][1] += sign * both

    @staticmethod
    def rule(table, key):
        made, seen = table.get(key, (0.0, 0.0))
        return None if seen <= 1e-9 else (max(0.0, min(1.0, made / seen)), seen / (seen + replay.K))

    def conclusions(self, mine, with_pairs):
        """What each rule that applies concludes on "this one made it": deduction from the rule or from its
        negation, whichever concludes with more confidence. [(key, truth)]"""
        found = [(key, self.rule(self.single, key), mine[key]) for key in mine]
        if with_pairs:
            for a, b in self.pairs(mine):
                has = (mine[a][0] * mine[b][0], mine[a][1] * mine[b][1] / replay.SEEN)
                found.append(((a, b), self.rule(self.pair, (a, b)), has))
        out = []
        for key, rule, has in found:
            if rule is None:
                continue
            yes = (has[0] * rule[0], has[0] * rule[0] * has[1] * rule[1])
            no = has[0] * (1 - rule[0])
            out.append((key, max(yes, (1 - no, no * has[1] * rule[1]), key=lambda t: t[1])))
        return out

    def judge(self, mine, with_pairs):
        """The most confident conclusion among the rules that apply (NAL's choice rule); and its rule."""
        best, by = (0.5, 0.0), None
        for key, truth in self.conclusions(mine, with_pairs):
            if truth[1] > best[1]:
                best, by = truth, key
        return best, by

    def pool(self, mine, with_pairs):
        """The conclusions of all rules that apply, added up by NAL's revision."""
        plus = total = 0.0
        for _, truth in self.conclusions(mine, with_pairs):
            if 0 < truth[1] < 1:
                w = replay.K * truth[1] / (1 - truth[1])
                plus += w * truth[0]
                total += w
        return replay.of_evidence(plus, total) or (0.5, 0.0)


class Gauss:
    """Naive Bayes with a normal curve for each of the two distances and counts for the plain properties."""

    def __init__(self):
        self.n = [0, 0]  # others, makers
        self.sums = [[[0.0, 0.0], [0.0, 0.0]], [[0.0, 0.0], [0.0, 0.0]]]  # [class][number] -> [sum, sum of squares]
        self.plain = collections.defaultdict(lambda: [0, 0])  # (family, value) -> [others, makers]

    def add(self, step, number, is_maker, sign=1):
        k = 1 if is_maker else 0
        self.n[k] += sign
        for j, x in enumerate(number):
            x = min(x, 20.0) if j == 0 else x
            self.sums[k][j][0] += sign * x
            self.sums[k][j][1] += sign * x * x
        for family in PLAIN + ("sound",):
            self.plain[(family, step[family])][k] += sign

    def chance(self, step, number):
        logs = []
        for k in (0, 1):
            n = max(self.n[k], 1)
            total = math.log((self.n[k] + 1) / (sum(self.n) + 2))
            for j, x in enumerate(number):
                x = min(x, 20.0) if j == 0 else x
                mean = self.sums[k][j][0] / n
                spread = max(self.sums[k][j][1] / n - mean * mean, 0.01)
                total += -0.5 * math.log(2 * math.pi * spread) - (x - mean) ** 2 / (2 * spread)
            for family in PLAIN + ("sound",):
                values = len({v for f, v in self.plain if f == family}) + 1
                total += math.log((self.plain.get((family, step[family]), (0, 0))[k] + 1) / (self.n[k] + values))
            logs.append(total)
        top = max(logs)
        return math.exp(logs[1] - top) / (math.exp(logs[0] - top) + math.exp(logs[1] - top))


class Stepped(cases.Counts):
    """cases.py's counts, with the sound's property as a seventh family (for "bayes steps")."""
    FAMILIES = cases.FAMILIES + ("sound",)

    def chance(self, step):
        maker = self.makers / max(self.makers + self.others, 1)
        other = 1 - maker
        for family in self.FAMILIES:
            values = len({v for f, v in self.single if f == family}) + 1
            made, seen = self.single.get((family, step[family]), (0, 0))
            maker *= (made + 1) / (self.makers + values)
            other *= (seen - made + 1) / (self.others + values)
        return maker / (maker + other)

    def add_step(self, step, is_maker, sign=1):
        for family in self.FAMILIES:
            self.single[(family, step[family])][0] += sign if is_maker else 0
            self.single[(family, step[family])][1] += sign
        if is_maker:
            self.makers += sign
        else:
            self.others += sign


class Plain(cases.Counts):
    """Counts over the nine plain properties and their pairs; judged by NAL's choice rule alone."""

    @staticmethod
    def keys(props):
        singles = [(family, props[family]) for family in PLAIN9 + (("what",) if WHAT else ())]
        return singles, [(singles[i], singles[j]) for i in range(len(singles)) for j in range(i + 1, len(singles))]

    def judge(self, props):
        best = (0.5, 0.0)
        singles, pairs = self.keys(props)
        for table, keys in ((self.single, singles), (self.pair, pairs)):
            for key in keys:
                rule = self.rule(table, key)
                if rule is not None and cases.conclude(rule)[1] > best[1]:
                    best = cases.conclude(rule)
        return best


class PlainBayes(Stepped):
    FAMILIES = PLAIN9


class Learner:
    def __init__(self, walk):
        self.walk = walk
        self.graded, self.gauss, self.stepped = Graded(), Gauss(), Stepped()
        self.plain, self.plain_bayes = Plain(), PlainBayes()
        self.once = Graded()  # every creature evidence for one group of rules only

    def add_round(self, one, sign=1):
        held, numbers, steps = beliefs(one, self.walk)
        for i in held:
            is_maker = i == one["source"]
            self.graded.add(held[i], is_maker, sign)
            self.once.add(held[i], is_maker, sign, zlib.crc32((one["line"]["file"] + i).encode()))
            self.gauss.add(steps[i], numbers[i], is_maker, sign)
            self.stepped.add_step(steps[i], is_maker, sign)
            self.plain.add(steps[i], is_maker, sign)
            self.plain_bayes.add_step(steps[i], is_maker, sign)

    def values(self, one):
        held, numbers, steps = beliefs(one, self.walk)
        return {
            "plain two": {i: replay.e(self.plain.judge(steps[i])) for i in held},
            "bayes plain": {i: self.plain_bayes.chance(steps[i]) for i in held},
            "pool two": {i: replay.e(self.graded.pool(held[i], True)) for i in held},
            "pool once": {i: replay.e(self.once.pool(held[i], True)) for i in held},
            "pool": {i: replay.e(self.graded.pool(held[i], False)) for i in held},
            "two": {i: replay.e(self.graded.judge(held[i], True)[0]) for i in held},
            "one rule": {i: replay.e(self.graded.judge(held[i], False)[0]) for i in held},
            "bayes steps": {i: self.stepped.chance(steps[i]) for i in held},
            "bayes gauss": {i: self.gauss.chance(steps[i], numbers[i]) for i in held},
        }


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--cases", action="append", required=True)
    parser.add_argument("--test")
    parser.add_argument("--learned", required=True, help="what the rules v3 learned: its walk is used here, and v3 is run beside the judges")
    parser.add_argument("--show", action="store_true", help="the most confident rules, and which rules decided")
    args = parser.parse_args()

    v3 = replay.read_learned(args.learned)
    her_cases = [one for spec in args.cases for one in rounds_of(spec, 1)]
    learner = Learner(v3.walk)
    for one in her_cases:
        learner.add_round(one)
    looked = {name: [] for name in JUDGES}  # each case judged from the others
    for one in her_cases:
        learner.add_round(one, -1)
        for name, values in learner.values(one).items():
            looked[name].append(values)
        learner.add_round(one, 1)
    words = {name: score_scenes.words_of([(v, 1.0 if i == one["source"] else 0.0) for one, values in zip(her_cases, looked[name]) for i, v in values.items()]) for name in JUDGES}
    learned = replay.Learned({"words": dict(words, **{"v3 as held": v3.words.get("v3")})})
    creatures = sum(len(one["known"]) for one in her_cases)
    print("%d cases, %d creatures in them, %d of them the maker; the walk %.1f (from %s)" % (
        len(her_cases), creatures, len([1 for one in her_cases if one["source"] in one["props"]]), v3.walk, os.path.basename(args.learned)))
    graded = learner.graded
    print("rules of one property, \"one that has this is the maker\" (frequency; evidence):")
    for key, (made, seen) in sorted(graded.single.items(), key=lambda kv: (kv[0][0], -kv[1][1])):
        if seen >= 2:
            print("  %-8s %-28s %.2f; %5.1f" % (key[0], key[1].split(":")[-1], made / seen, seen))
    if args.show:
        top = sorted(((max(r[0], 1 - r[0]) * r[1], k, r) for k in graded.pair for r in [graded.rule(graded.pair, k)] if r), key=lambda x: -x[0])[:16]
        print("the sharpest rules of two properties (frequency; confidence):")
        for _, (a, b), rule in top:
            print("  %.2f; %.2f  %s %s and %s %s" % (rule[0], rule[1], a[0], a[1].split(":")[-1], b[0], b[1].split(":")[-1]))
    print("what each judge's values were worth on the cases: " + "; ".join("%s a %.2f b %.2f" % (n, words[n]["a"], words[n]["b"]) for n in JUDGES))

    def beside(rounds, values):
        values["nearest"] = [{i: 1.0 / (1.0 + d) for i, d in one["from_sound"].items()} for one in rounds]
        values["v3 as held"] = []
        for one in rounds:
            shot = one["shot"]
            found = replay.judge_v3(one["known"], shot["spot"], shot["radius"], shot["blocked"], one["rows"], shot["t"], v3)
            values["v3 as held"].append({i: replay.e(v[0]) for i, v in found.items()})
        return values

    names = list(JUDGES) + ["v3 as held", "nearest"]
    if not args.test:
        cases.report("a rehearsal: the %d cases, each judged from the others (v3 and nearest as they are)" % len(her_cases), her_cases, None, beside(her_cases, looked), learned, names, folders=[one["folder"] for one in her_cases])
        tested, values = her_cases, looked
    else:
        tested = rounds_of(args.test, 0)
        values = {name: [] for name in JUDGES}
        for one in tested:
            for name, mine in learner.values(one).items():
                values[name].append(mine)
        cases.report("the even rounds of %s: %d rounds" % (os.path.basename(args.test.rstrip("/")), len(tested)), tested, None, beside(tested, values), learned, names, folders=[one["folder"] for one in tested])
    shared = 0
    for one, mine in zip(tested, values["two"]):
        held, _, _ = beliefs(one, v3.walk)
        ids = list(mine)
        shared += len([1 for i, a in enumerate(ids) for b in ids[i + 1:] if mine[a] == mine[b] and held[a] != held[b]])
    print("pairs of creatures in a round that \"two\" gave the same value though they differ in a property: %d" % shared)
    if args.show:
        seen = collections.Counter()
        for one in tested:
            held, _, _ = beliefs(one, v3.walk)
            for i in held:
                seen[graded.judge(held[i], True)[1]] += 1
        print("the rule each creature was judged by (\"two\"):")
        for key, n in seen.most_common(14):
            print("  %3d  %s" % (n, key))


if __name__ == "__main__":
    main()
