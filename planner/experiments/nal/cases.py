#!/usr/bin/env python3
"""Who made a sound, learned from labelled cases and with no rule written for that question.

    python3 cases.py CASES_FOLDER [--transfer FOLDER] [--learned V3_FILE] [--nar NAR] [--orders 10] [--show]

The plan, written before any round was read: planner/nal-cases-plan.md. CASES_FOLDER is a run of Core's
scene 14 (a shot in her sight, the manifest says who fired). Its odd rounds are her cases; its even rounds,
and the even rounds of some scenes of --transfer (another run), are the test.

What she perceives of a creature when a sound is heard, as six properties taken from her senses' fields as
they are: its kind, what its hand holds, whether it is in her sight (or how it left), moving or still, how
far from her (steps of 4 blocks), how far from where the sound was placed (in the sound's own give or
take). Nothing in the list was chosen for shots, and no property is given a meaning in code.

Learned by counting, with NAL's functions: for every property, and every pair of properties, how often a
creature that had it was the maker (induction: a creature is one unit of evidence), and how often a maker
had it. Judged four ways from the same counts:

  one rule    the most confident conclusion among the rules that apply to it (NAL's choice rule; a rule
              concludes by deduction, from itself or from its negation, whichever is the more confident)
  two         the same, with the rules over two properties as well
  likeness    comparison with "the maker" over all properties, then analogy (the shape of the rules v3)
  bayes       naive Bayes on the same counts; not NAL, the yardstick of plain statistics

Beside them: the rules v3 as held (replay.py, with --learned), and "the one nearest the sound".

--nar: ONA in its own regime. One reasoner lives through the odd rounds, a round as events in time
(kind, hand, [atsound], and [fired] for the one who fired), with ONA-MB's
*anticipationfailureconfidence=0.9 so that those that do not fire count against a rule. Then it meets one
even round without the label and is asked of each creature whether it will fire. Run in --orders shuffled
orders of the odd rounds.
"""

import argparse
import collections
import glob
import json
import math
import os
import random
import re
import subprocess

import replay
import score_scenes

FAMILIES = ("kind", "hand", "sight", "moving", "from her", "from the sound")
JUDGES = ("one rule", "two", "likeness", "bayes")


def manifest(folder):
    found = glob.glob(os.path.join(folder, "maidbrain-scenes-*.jsonl"))
    if len(found) != 1:
        raise SystemExit("expected one manifest in " + folder)
    return [json.loads(l) for l in open(found[0], encoding="utf-8") if l.strip()]


def properties(track, rows, now, me, spot, radius):
    """The six properties of one creature she has in mind when the sound is heard."""
    doing = None
    for row in rows:
        if row["kind"] == "seen" and row["id"] == track["id"] and row["t"] <= now:
            doing = row.get("doing")
    from_her = math.dist(track["at"], me)
    step = 4 * int(from_her // 4)
    give = math.dist(track["at"], spot) / max(radius, replay.SPOT)
    return {
        "kind": track.get("type") or "not made out",
        "hand": "not made out" if track["hand"] is None else (track["hand"][0] or "empty"),
        "sight": "in sight" if track["left"] is None else track["left"],
        "moving": "moving" if doing == "moving" else "still",
        "from her": "%d to %d blocks" % (step, step + 4),
        "from the sound": "within 1" if give <= 1 else "within 2" if give <= 2 else "within 4" if give <= 4 else "beyond 4",
    }


def a_round(folder, line):
    """One round as she perceived it: the creatures in her mind at the shot with their properties."""
    rows, shot = score_scenes.the_shot(folder, line)
    if shot is None:
        return None
    now = shot["t"]
    me = [row for row in rows if row["kind"] == "self" and row["t"] <= now][-1]["at"]
    known = replay.knowledge(rows, now, by_kind=True)
    return {"line": line, "rows": rows, "shot": shot, "known": known, "source": line["shooter"],
            "props": {t["id"]: properties(t, rows, now, me, shot["spot"], shot["radius"]) for t in known},
            "from_sound": {t["id"]: math.dist(t["at"], shot["spot"]) for t in known}}


def can_tell(folder, line):
    """As score_scenes.tellable; and in scene 14 a round with a second gun standing by cannot be told where
    her ears put the shot nearer the one who did not fire."""
    if line.get("kind") == "cases" and "with a gun stands by" in (line["params"].get("variant") or ""):
        _, shot = score_scenes.the_shot(folder, line)
        flat = lambda a, b: math.hypot(a[0] - b[0], a[2] - b[2])
        ends = {a["id"]: a["end"] for a in line["actors"]}
        mine = flat(shot["spot"], ends[line["shooter"]])
        return all(mine <= flat(shot["spot"], end) for i, end in ends.items() if i != line["shooter"])
    if line.get("kind") == "bell" and "the farther from it rings" in (line["params"].get("variant") or ""):
        return False  # the sound is the bell's: her ears cannot tell which of two at the bell touched it
    return score_scenes.tellable(line, folder)


class Counts:
    """What her cases add up to. single and pair: {key: [times it was the maker, times seen]}."""

    def __init__(self):
        self.single = collections.defaultdict(lambda: [0, 0])
        self.pair = collections.defaultdict(lambda: [0, 0])
        self.makers = 0
        self.others = 0

    @staticmethod
    def keys(props):
        singles = [(family, props[family]) for family in FAMILIES]
        pairs = [(singles[i], singles[j]) for i in range(len(singles)) for j in range(i + 1, len(singles))]
        return singles, pairs

    def add(self, props, is_maker, sign=1):
        singles, pairs = self.keys(props)
        for table, keys in ((self.single, singles), (self.pair, pairs)):
            for key in keys:
                table[key][0] += sign if is_maker else 0
                table[key][1] += sign
        if is_maker:
            self.makers += sign
        else:
            self.others += sign

    def add_round(self, one, sign=1):
        for i, props in one["props"].items():
            self.add(props, i == one["source"], sign)

    def rule(self, table, key):
        """"What has this is the maker": frequency and confidence, or None without a case."""
        made, seen = table.get(key, (0, 0))
        return None if seen <= 0 else (made / seen, seen / (seen + replay.K))


def conclude(rule):
    """Deduction from a rule to one creature that she sees has the property, from the rule or from its
    negation, whichever concludes with the more confidence (as v3 does for what a kind holds)."""
    return (rule[0], max(rule[0], 1 - rule[0]) * replay.SEEN * rule[1])


def judge(counts, props, name):
    """The truth of "this one made it" for a creature with these properties, by one of the four judges."""
    singles, pairs = Counts.keys(props)
    if name in ("one rule", "two"):
        best, by = (0.5, 0.0), None
        for table, keys in ((counts.single, singles),) + (((counts.pair, pairs),) if name == "two" else ()):
            for key in keys:
                rule = counts.rule(table, key)
                if rule is not None and conclude(rule)[1] > best[1]:
                    best, by = conclude(rule), key
        return best, by
    if name == "likeness":
        sure = replay.SEEN * counts.makers / (counts.makers + replay.K)
        plus = total = 0.0
        for (family, value), (made, _) in counts.single.items():
            has, maker_has = 1.0 if props[family] == value else 0.0, made / counts.makers
            plus += has * maker_has * sure
            total += (1 - (1 - has) * (1 - maker_has)) * sure
        total += sure * len([key for key in singles if key not in counts.single])  # it has what no case had
        return replay.analogy((1.0, replay.SEEN), replay.of_evidence(plus, total) or (0.5, 0.0)), None
    if name == "bayes":
        maker = counts.makers / (counts.makers + counts.others)
        other = 1 - maker
        for family, value in singles:
            values = len({v for f, v in counts.single if f == family}) + 1
            made, seen = counts.single.get((family, value), (0, 0))
            maker *= (made + 1) / (counts.makers + values)
            other *= (seen - made + 1) / (counts.others + values)
        return (maker / (maker + other), None), None
    raise ValueError(name)


def value_of(truth):
    return truth[0] if truth[1] is None else replay.e(truth)


def values_of(counts, one, name):
    return {i: value_of(judge(counts, props, name)[0]) for i, props in one["props"].items()}


def learn(cases):
    """The counts of all cases, and for each judge what its values were worth: a round judged from the
    other rounds' counts (so that no case is judged by itself), the curve as in score_scenes.words_of."""
    counts = Counts()
    for one in cases:
        counts.add_round(one)
    words = {}
    for name in JUDGES:
        pairs = []
        for one in cases:
            counts.add_round(one, -1)
            pairs += [(v, 1.0 if i == one["source"] else 0.0) for i, v in values_of(counts, one, name).items()]
            counts.add_round(one, 1)
        words[name] = score_scenes.words_of(pairs)
    return counts, words


def report(title, tested, folder, values_by, learned, names, folders=None):
    """tested: rounds; values_by: {name: [values per round]}; folders: each round's run, where they differ."""
    print(title)
    for name in names:
        tally, by = score_scenes.Tally(), score_scenes.Tally()
        for k, (one, values) in enumerate(zip(tested, values_by[name])):
            has_words = bool(learned.words.get(name))
            said = learned.said(name, values) if has_words else {}
            chances = learned.chances(name, values) if has_words else None
            tell = can_tell(folders[k] if folders else folder, one["line"])
            tally.add(values, one["known"], one["source"], said, chances, tell)
            if len(one["known"]) > 1:
                by.add(values, one["known"], one["source"], said, chances, tell)
        tied = 0  # the one who fired shares the highest value with another: not counted as first
        for one, values in zip(tested, values_by[name]):
            others = [v for i, v in values.items() if i != one["source"]]
            if one["source"] in values and others and values[one["source"]] == max(others):
                tied += 1
        line = "  %-14s first %2d of %-2d (with someone standing by: %2d of %-2d; tied for first: %d)" % (name, tally.first, tally.in_memory, by.first, by.in_memory, tied)
        if learned.words.get(name):
            wrong = tally.wrong_tellable / tally.rounds_tellable if tally.rounds_tellable else float("nan")
            could = [p[1] for p in tally.pairs if p[3] == "could be"]
            sure = [p[1] for p in tally.pairs if p[3] == "probably"]
            brier = sum((p[2] - p[1]) ** 2 for p in tally.pairs) / len(tally.pairs) if tally.pairs else float("nan")
            line += "  named %2d  wrong a round %.2f (told: %.2f; errors %.2f)  silent rightly %d of %d (nothing points to anyone: %d of %d)  \"could be\" %s  \"probably\" %s  Brier %.3f" % (
                tally.named_right, tally.named_wrong / tally.rounds, wrong, (tally.wrong_tellable + tally.overclaims) / tally.rounds, tally.silent, tally.unseen, tally.silent_nothing, tally.unseen_nothing,
                "none" if not could else "%d of %d" % (sum(could), len(could)), "none" if not sure else "%d of %d" % (sum(sure), len(sure)), brier)
        print(line)


# ---- ONA in its own regime ----

def atom(text):
    return re.sub(r"[^a-z0-9]", "", text.split(":")[-1].lower()) or "nothing"


def events_of(one, names, label):
    """A round as events in time: each creature's kind and hand as she first sees it, then, as the shot is
    heard, [atsound] for those within its give or take, and [fired] for the one who fired."""
    lines, at_sound = [], []
    for i, props in one["props"].items():
        name = names.setdefault(i, "c%d" % (len(names) + 1))
        if props["kind"] != "not made out":
            lines.append("<{%s} --> %s>. :|:" % (name, atom(props["kind"])))
        if props["hand"] != "not made out":
            lines.append("<{%s} --> [%s]>. :|:" % (name, "emptyhand" if props["hand"] == "empty" else atom(props["hand"])))
        if props["from the sound"] == "within 1":
            at_sound.append("<{%s} --> [atsound]>. :|:" % name)
    lines += ["3"] + at_sound
    if label and one["source"] in names:
        lines += ["<{%s} --> [fired]>. :|:" % names[one["source"]]]
    return lines


def ona_given(props):
    """The terms ONA is given for a creature (as in events_of)."""
    terms = []
    if props["kind"] != "not made out":
        terms.append(atom(props["kind"]))
    if props["hand"] != "not made out":
        terms.append("[%s]" % ("emptyhand" if props["hand"] == "empty" else atom(props["hand"])))
    if props["from the sound"] == "within 1":
        terms.append("[atsound]")
    return terms


def ona_terms(cases):
    """The single properties ONA is given, with the counted share of creatures having each that fired."""
    seen = collections.defaultdict(lambda: [0, 0])
    for one in cases:
        for i, props in one["props"].items():
            for term in ona_given(props):
                seen[term][0] += 1 if i == one["source"] else 0
                seen[term][1] += 1
    return dict(seen)


def counted(cases, terms):
    """[fired, seen] over the creatures of the cases that were given all of these terms."""
    made = seen = 0
    for one in cases:
        for i, props in one["props"].items():
            if set(terms) <= set(ona_given(props)):
                seen += 1
                made += 1 if i == one["source"] else 0
    return made, seen


RULE = re.compile(r"^dt=\S+ <(.+) =/> <\{\$1\} --> \[fired\]>>\. \{(\S+) (\S+)\}")


def ona_rules(nar, life):
    """Every rule ONA holds of the form "one that ... fires" (one variable, any condition), from its dump."""
    done = subprocess.run([nar, "shell"], input=("\n".join(life + ["*concepts"]) + "\n").encode(), stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=600)
    rules = {}
    for line in done.stdout.decode("utf-8", errors="replace").split("\n"):
        m = RULE.match(line)
        if m and "{$1}" in m.group(1) and not re.search(r"\{c\d+\}|\$2|#", m.group(1)):
            terms = tuple(re.findall(r"<\{\$1\} --> ([^>]+)>", m.group(1)))
            rules[terms] = (float(m.group(2)), float(m.group(3)))
    return rules


def ona(nar, lines, timeout=600):
    done = subprocess.run([nar, "shell"], input=("\n".join(lines) + "\n").encode(), stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=timeout)
    found = []
    for line in done.stdout.decode("utf-8", errors="replace").split("\n"):
        if line.startswith("Answer:"):
            found.append((float(line.split("frequency=")[1].split(",")[0]), float(line.split("confidence=")[1].split()[0])) if "frequency=" in line else None)
    return found


def ona_life(cases, names):
    lines = ["*volume=0", "*anticipationfailureconfidence=0.9"]
    for one in cases:
        lines += events_of(one, names, True) + ["30"]
    return lines


def ona_run(nar, cases, tests, orders, show):
    """Returns per order: {term: rule truth}, and per test set the values per round."""
    terms = ona_terms(cases)
    rules_by, held_by, values_by = [], [], [[] for _ in tests]
    for order in range(1, orders + 1):
        shuffled = list(cases)
        random.Random(order).shuffle(shuffled)
        names = {}
        life = ona_life(shuffled, names)
        questions = ["<<{$1} --> %s> =/> <{$1} --> [fired]>>?" % term for term in sorted(terms)]
        answers = ona(nar, life + questions)
        rules_by.append(dict(zip(sorted(terms), answers + [None] * len(terms))))
        held_by.append(ona_rules(nar, life))
        for k, test in enumerate(tests):
            per_round = []
            for one in test:
                mine = dict(names)
                asked = events_of(one, mine, False)
                ids = [i for i in one["props"]]
                asked += ["<{%s} --> [fired]>? :/:" % mine[i] for i in ids]
                got = ona(nar, life + asked)
                got = got + [None] * (len(ids) - len(got))
                per_round.append({i: 0.5 if t is None else replay.e(t) for i, t in zip(ids, got)})
            values_by[k].append(per_round)
        if show:
            print("  order %d done" % order, flush=True)
    return terms, rules_by, held_by, values_by


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder", help="a run of scene 14")
    parser.add_argument("--transfer", help="another run; its scenes 7, 9, 10 and 1, 12, 13 are judged with what scene 14 taught")
    parser.add_argument("--learned", help="what the rules v3 learned (score_scenes.py --learn), for v3 beside the judges")
    parser.add_argument("--nar", help="an ONA-MB binary")
    parser.add_argument("--orders", type=int, default=10)
    parser.add_argument("--show", action="store_true", help="the counts, and the rules each judge went by")
    parser.add_argument("--dry", action="store_true", help="a rehearsal on the odd rounds alone: every third of them is the test, the even rounds and --transfer are not read")
    args = parser.parse_args()

    lines = manifest(args.folder)
    odd = [r for r in (a_round(args.folder, l) for l in lines if l["round"] % 2 == 1) if r]
    if args.dry:
        odd, even = [r for k, r in enumerate(odd) if k % 3 != 2], [r for k, r in enumerate(odd) if k % 3 == 2]
        args.transfer = None
    else:
        even = [r for r in (a_round(args.folder, l) for l in lines if l["round"] % 2 == 0) if r]
    counts, words = learn(odd)
    v3 = replay.read_learned(args.learned)
    learned = replay.Learned({"words": dict(words, v3=v3.words.get("v3"))})
    print("%d cases (the odd rounds of %s): %d makers, %d others" % (len(odd), os.path.basename(args.folder.rstrip("/")), counts.makers, counts.others))
    print("what was learned by counting: \"one that has this is the maker\" (times the maker / times seen):")
    for family in FAMILIES:
        print("  %-15s %s" % (family + ":", ";  ".join("%s %d/%d" % (v.split(":")[-1] if family in ("kind", "hand") else v, made, seen)
                                                      for (f, v), (made, seen) in sorted(counts.single.items(), key=lambda kv: -kv[1][1]) if f == family)))
    if args.show:
        strong = sorted(((conclude(counts.rule(counts.pair, k))[1], k, v) for k, v in counts.pair.items()), key=lambda x: -x[0])[:12]
        print("the most confident rules over two properties:")
        for sure, key, (made, seen) in strong:
            print("  %.2f  %d/%d  %s" % (sure, made, seen, " and ".join("%s %s" % (f, v.split(":")[-1]) for f, v in key)))
    print("what each judge's values were worth on the cases (each judged from the others): " + "; ".join(
        "%s a %.2f b %.2f" % (n, words[n]["a"], words[n]["b"]) for n in JUDGES))

    def judged(rounds, folder):
        values = {name: [values_of(counts, one, name) for one in rounds] for name in JUDGES}
        values["nearest"] = [{i: 1.0 / (1.0 + d) for i, d in one["from_sound"].items()} for one in rounds]
        values["v3 as held"] = []
        for one in rounds:
            shot = one["shot"]
            found = replay.judge_v3(one["known"], shot["spot"], shot["radius"], shot["blocked"], one["rows"], shot["t"], v3)
            values["v3 as held"].append({i: replay.e(v[0]) for i, v in found.items()})
        return values

    learned.words["v3 as held"] = v3.words.get("v3")
    names = list(JUDGES) + ["v3 as held", "nearest"]
    tests = [("a rehearsal: every third odd round of scene 14" if args.dry else "scene 14, even rounds", even, args.folder)]
    if args.transfer:
        other = manifest(args.transfer)
        for title, scenes in (("transfer (a): in her sight, another layout (the second run's scenes 7, 9, 10, even rounds)", (7, 9, 10)),
                              ("transfer (b): the one who fired is hidden (its scenes 1, 12, 13, even rounds)", (1, 12, 13))):
            rounds = [r for r in (a_round(args.transfer, l) for l in other if l["round"] % 2 == 0 and l["scene"] in scenes) if r]
            tests.append((title, rounds, args.transfer))
    all_values = []
    for title, rounds, folder in tests:
        values = judged(rounds, folder)
        all_values.append(values)
        report("%s: %d rounds" % (title, len(rounds)), rounds, folder, values, learned, names)

    if args.show:
        print("the rule each creature of the even rounds was judged by (one rule; two):")
        seen = collections.Counter()
        for one in even:
            for i, props in one["props"].items():
                for name in ("one rule", "two"):
                    seen[(name, judge(counts, props, name)[1])] += 1
        for (name, key), n in sorted(seen.items(), key=lambda kv: (kv[0][0], -kv[1])):
            print("  %-9s %3d  %s" % (name, n, key))

    if args.nar:
        nar = os.path.abspath(args.nar)
        terms, rules_by, held_by, values_by = ona_run(nar, odd, [t[1] for t in tests], args.orders, args.show)
        print("ONA, one reasoner through the %d cases as events, %d shuffled orders" % (len(odd), args.orders))
        print("  its rule \"one that has this fires\" against the counted share:")
        superstitions = 0
        for term in sorted(terms, key=lambda t: -terms[t][1]):
            made, seen = terms[term]
            truths = [rules[term] for rules in rules_by]
            got = [t for t in truths if t is not None]
            fs = [t[0] for t in got]
            superstitions += len([t for t in got if replay.e(t) > 0.6 and made / seen < 0.5])
            print("    %-18s counted %2d/%-2d = %.2f   ONA frequency %s, confidence %s, no rule in %d orders" % (
                term, made, seen, made / seen,
                "  -  " if not fs else "%.2f (%.2f to %.2f)" % (sum(fs) / len(fs), min(fs), max(fs)),
                "  -  " if not got else "%.2f" % (sum(t[1] for t in got) / len(got)), len(truths) - len(got)))
        print("  of these, held with an expectation above 0.6 though the counted share is under 0.5, over all orders: %d" % superstitions)
        held, wrong, off = [], collections.Counter(), []
        for rules in held_by:
            held.append(len(rules))
            for condition, truth in rules.items():
                made, seen = counted(odd, condition)
                if seen:
                    off.append(abs(truth[0] - made / seen))
                if replay.e(truth) > 0.6 and (seen == 0 or made / seen < 0.5):
                    wrong[condition] += 1
        print("  all its rules \"one that ... fires\" (conditions of one to three properties): %.1f an order (%d to %d); their frequency is off the counted share by %.2f on average" % (
            sum(held) / len(held), min(held), max(held), sum(off) / len(off) if off else float("nan")))
        print("  superstitions among them (expectation above 0.6, counted share under 0.5): %d in %d orders%s" % (
            sum(wrong.values()), len(held_by), "" if not wrong else ": " + "; ".join("%s in %d" % (" then ".join(c), n) for c, n in wrong.most_common(6))))
        for (title, rounds, folder), per_order in zip(tests, values_by):
            firsts, standing = [], []
            for per_round in per_order:
                tally, by = score_scenes.Tally(), score_scenes.Tally()
                for one, values in zip(rounds, per_round):
                    tally.add(values, one["known"], one["source"], {}, None, True)
                    if len(one["known"]) > 1:
                        by.add(values, one["known"], one["source"], {}, None, True)
                firsts.append(tally.first)
                standing.append(by.first)
            print("  %s: first %.1f of %d on average (%d to %d); with someone standing by %.1f of %d (%d to %d)" % (
                title.split(":")[0], sum(firsts) / len(firsts), tally.in_memory, min(firsts), max(firsts),
                sum(standing) / len(standing), by.in_memory, min(standing), max(standing)))


if __name__ == "__main__":
    main()
