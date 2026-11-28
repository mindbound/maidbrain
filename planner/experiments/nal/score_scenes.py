#!/usr/bin/env python3
"""Score the scripted scenes as planner/nal-scoring-plan.md says.

    python3 score_scenes.py SCENES_FOLDER [--nar path/to/NAR] [--rounds even|odd|all] [--detail]
                            [--learn FILE | --learned FILE] [--without watch,walk,defaults,blocked,strong]
                            [--creatures]

SCENES_FOLDER holds one run of Core's `./gradlew runScenes`: the manifest `maidbrain-scenes-<run>.jsonl`
(one line a round) and one recording a round. For every scene but 8 a round is one question, who fired,
answered by replay.py's rules from what she perceived; the manifest says who did. For scene 8 the rounds
of a rate are given to ONA in order as what she heard, and it is asked how often the second sound follows
the first.

The even rounds are the report; the odd rounds are the ones that may be looked at and tuned on.

The rules "v3" learn three things from her experience, and here the odd rounds are that experience:
    --rounds odd --learn FILE     counts what she saw in the hands of each kind of creature and how often
                                  the strong rule was right, sets the words ("could be", "probably") of
                                  every reasoner by how often its values were right, and writes FILE;
    --rounds even --learned FILE  scores the even rounds with what FILE holds.
Without either, "v3" runs on its constants alone and every reasoner speaks from the values 0.6 and
0.75, the marks set before any scene existed. With a record, a value is first turned into the chance
that such a value was the source, the chances of one round are held to one source, and she speaks from
a chance of 0.30 ("could be") and 0.75 ("probably").
"""

import argparse
import collections
import glob
import json
import math
import os
import subprocess

import replay

REASONERS = ("v3", "v2", "near", "ona3", "ona")
LABELS = {"v3": "A, the rules v3", "v2": "A, the rules v2", "near": "A, the first rules (\"near\")",
          "ona3": "ONA, given v3's evidence", "ona": "ONA, given v2's evidence"}


def parity(round_number):
    return "even" if round_number % 2 == 0 else "odd"


def condition(line):
    params = line["params"]
    variant = params.get("variant") or ""
    return "S%d %s%s" % (line["scene"], (variant + ", ") if variant else "", "%g s" % params["delay_s"])


def tellable(line, folder=None):
    """False where nothing she perceives can tell the one who fired from another. Marked before the rounds
    were scored, from how a scene is built and what she heard, never from what a rule answered:

    - two with guns behind one wall (scene 3, "same wall");
    - she was not watching while one with a gun was behind the wall (scene 11): to her it is the same
      whether that one stayed and fired or left unseen and another fired;
    - two with guns side by side in her sight (scene 9, "both armed"), in the rounds where her ears put
      the shot nearer the one who did not fire."""
    variant = line["params"].get("variant") or ""
    if variant.startswith("same wall") or line.get("kind") == "not_watching":
        return False
    if line.get("kind") == "two_at_spot" and variant.startswith("both armed") and folder:
        _, shot = the_shot(folder, line)
        if shot is None:
            return True
        flat = lambda a, b: math.hypot(a[0] - b[0], a[2] - b[2])
        ends = {a["id"]: a["end"] for a in line["actors"]}
        mine = flat(shot["spot"], ends[line["shooter"]])
        return all(mine <= flat(shot["spot"], end) for i, end in ends.items() if i != line["shooter"])
    return True


def the_shot(folder, line):
    rows = replay.read(os.path.join(folder, line["file"]))
    shots = replay.episodes(rows, {"bell": "alarm", "horn": "alarm"}.get(line.get("kind"), "gunshot"), 40)
    if not shots:
        return rows, None
    heard = shots[0]
    return rows, {"t": heard[0]["t"], "spot": [sum(h["est"][i] for h in heard) / len(heard) for i in range(3)],
                  "radius": sum(h.get("r", 0.0) for h in heard) / len(heard), "blocked": heard[0].get("blocked"),
                  "place": heard[0].get("place"), "truth": {h.get("truth", {}).get("src") for h in heard}}


def judge_round(folder, line, nar, cycles, learned, without):
    """One round of scenes 1 to 7. Returns {reasoner: {creature id: value}}, {reasoner: creatures known}, the
    source, a note, and v3's parts per creature."""
    rows, shot = the_shot(folder, line)
    if shot is None:
        return None, {}, line["shooter"], "no gunshot heard", {}
    now, spot, radius = shot["t"], shot["spot"], shot["radius"]
    known = replay.knowledge(rows, now)
    known3 = replay.knowledge(rows, now, by_kind=True)
    values, knowns = {}, {}
    judged = {name: {t["id"]: replay.judge_a(t, spot, radius, shot["place"], now, name) for t in known} for name in ("v2", "near")}
    for name in ("v2", "near"):
        values[name] = {i: replay.e(v[0]) for i, v in judged[name].items()}
        knowns[name] = known
    v3 = replay.judge_v3(known3, spot, radius, shot["blocked"], rows, now, learned, without)
    values["v3"] = {i: replay.e(v[0]) for i, v in v3.items()}
    knowns["v3"] = known3
    if nar:
        answers, _, _ = replay.ask_ona(nar, known, judged["v2"], "gunshot", cycles)
        values["ona"] = {i: replay.e(v) for i, v in (answers or {}).items()}
        knowns["ona"] = known
        answers, _, _ = replay.ask_ona3(nar, known3, v3, "gunshot", cycles)
        values["ona3"] = {i: replay.e(v) for i, v in (answers or {}).items()}
        knowns["ona3"] = known3
    note = "" if shot["truth"] == {line["shooter"]} else "manifest and truth.src differ"
    return values, knowns, line["shooter"], note, {i: v[1] for i, v in v3.items()}


class Tally:
    def __init__(self):
        self.rounds = 0
        self.named_right = 0
        self.named_wrong = 0
        self.wrong_tellable = 0
        self.rounds_tellable = 0
        self.in_memory = 0
        self.first = 0
        self.unseen = 0
        self.silent = 0
        self.unseen_nothing = 0  # never seen, and nothing she perceived points to anyone
        self.silent_nothing = 0
        self.rounds_untellable = 0
        self.probably_untellable = 0
        self.probably_untellable_source = 0
        self.overclaims = 0  # a "probably" for the wrong one where it cannot be told
        self.pairs = []  # (value, is the source)
        self.source_values = []
        self.other_best = []

    def add(self, values, known, source, said, chances, can_tell):
        self.rounds += 1
        self.named_right += 1 if source in said else 0
        wrong = len([i for i in said if i != source])
        self.named_wrong += wrong
        if can_tell:
            self.rounds_tellable += 1
            self.wrong_tellable += wrong
        else:
            self.rounds_untellable += 1
            sure = [i for i, word in said.items() if word == "probably"]
            self.probably_untellable += len(sure)
            self.probably_untellable_source += len([i for i in sure if i == source])
            self.overclaims += len([i for i in sure if i != source])
        ids = [t["id"] for t in known]
        if source in ids:
            self.in_memory += 1
            best = max(values.values()) if values else 0.0
            value = values.get(source, 0.5)
            others = [v for i, v in values.items() if i != source]
            self.first += 1 if value >= best and (not others or value > max(others)) else 0
            self.source_values.append(value)
        else:
            self.unseen += 1
            self.silent += 1 if not said else 0
            if can_tell:
                self.unseen_nothing += 1
                self.silent_nothing += 1 if not said else 0
        others = [v for i, v in values.items() if i != source]
        if others:
            self.other_best.append(max(others))
        for i in ids:
            self.pairs.append((values.get(i, 0.5), 1.0 if i == source else 0.0, None if chances is None else chances.get(i, 0.0), said.get(i)))

    def line(self):
        mean = lambda xs: "  -  " if not xs else "%.2f" % (sum(xs) / len(xs))
        return "%3d rounds  named right %3d  named wrong %3d  first %3d of %-3d  silent rightly %2d of %-2d  the one who fired %s  best other %s" % (
            self.rounds, self.named_right, self.named_wrong, self.first, self.in_memory, self.silent, self.unseen,
            mean(self.source_values), mean(self.other_best))


def words_of(pairs):
    """What a reasoner's values have been worth: a curve from a value to the chance that such a value was
    the source, chance = 1 / (1 + exp(-(a * value + b))), fitted to how its values turned out.

    This is Platt's scaling: two numbers, so that some sixty pairs are enough for it, and his softened
    targets, so that the curve cannot become a wall where the values happen to separate."""
    sources = sum(y for _, y in pairs)
    others = len(pairs) - sources
    high, low = (sources + 1.0) / (sources + 2.0), 1.0 / (others + 2.0)
    mean = sum(v for v, _ in pairs) / len(pairs)
    spread = math.sqrt(sum((v - mean) ** 2 for v, _ in pairs) / len(pairs)) or 1.0
    xs = [((v - mean) / spread, high if y else low) for v, y in pairs]
    a = b = 0.0
    def loss(a, b):
        total = 0.0
        for x, t in xs:
            z = a * x + b
            total += max(z, 0.0) - t * z + math.log1p(math.exp(-abs(z)))
        return total
    for _ in range(200):
        ga = gb = haa = hab = hbb = 0.0
        for x, t in xs:
            p = 1.0 / (1.0 + math.exp(-(a * x + b)))
            ga += (p - t) * x
            gb += p - t
            w = p * (1.0 - p)
            haa += w * x * x
            hab += w * x
            hbb += w
        haa += 1e-9
        hbb += 1e-9
        det = haa * hbb - hab * hab
        da, db = (hbb * ga - hab * gb) / det, (haa * gb - hab * ga) / det
        step, before = 1.0, loss(a, b)
        while step > 1e-6 and loss(a - step * da, b - step * db) > before:
            step /= 2
        a, b = a - step * da, b - step * db
        if abs(step * da) + abs(step * db) < 1e-10:
            break
    return {"a": round(a / spread, 4), "b": round(b - a * mean / spread, 4), "pairs": len(pairs), "sources": int(sources)}


def worth(pairs, with_record):
    """What her words were worth: per word, how many creatures and the share that were the source; and the
    Brier score, of the values as they are and of the chances made from them."""
    lines = []
    for label, word in (("not named", None), ("\"could be\"", "could be"), ("\"probably\"", "probably")):
        inside = [p[1] for p in pairs if p[3] == word]
        lines.append("    %-12s %4d creatures, %s the source" % (label, len(inside), "  -  " if not inside else "%3.0f %%" % (100.0 * sum(inside) / len(inside))))
    if pairs:
        text = "    Brier score over %d pairs: the values as they are %.3f" % (len(pairs), sum((p[0] - p[1]) ** 2 for p in pairs) / len(pairs))
        if with_record:
            text += "; as chances %.3f" % (sum((p[2] - p[1]) ** 2 for p in pairs) / len(pairs))
        lines.append(text)
    return lines


def learn(folder, chosen, nar, cycles, without):
    """From the rounds given (her experience): what each kind holds, the strong rule's record, the words."""
    learned = replay.Learned({"from": "%d rounds of %s" % (len([l for l in chosen if l["scene"] != 8]), os.path.basename(os.path.normpath(folder)))})
    kinds = collections.defaultdict(lambda: [0, 0])
    for line in chosen:
        if line["scene"] == 8:
            continue
        hands, types = {}, {}
        for row in replay.read(os.path.join(folder, line["file"])):
            if row["kind"] == "seen":
                if row.get("type"):
                    types[row["id"]] = row["type"]
                if "hand" in row:
                    hands[row["id"]] = hands.get(row["id"], False) or replay.is_gun(row["hand"])
        for creature, gun in hands.items():
            if creature in types:
                kinds[types[creature]][1] += 1
                kinds[types[creature]][0] += 1 if gun else 0
    learned.kinds = dict(kinds)
    right = cases = 0
    for line in chosen:
        if line["scene"] == 8:
            continue
        rows, shot = the_shot(folder, line)
        if shot is None or shot["blocked"] is not False:
            continue
        judged = replay.judge_v3(replay.knowledge(rows, shot["t"], by_kind=True), shot["spot"], shot["radius"], shot["blocked"], rows, shot["t"], learned, without)
        alone = [i for i, v in judged.items() if v[1]["at_spot"]]
        if len(alone) == 1:
            cases += 1
            right += 1 if alone[0] == line["shooter"] else 0
    learned.strong = [right, cases]
    pairs = collections.defaultdict(list)
    for line in chosen:
        if line["scene"] == 8:
            continue
        values, knowns, source, _, _ = judge_round(folder, line, nar, cycles, learned, without)
        if values is None:
            continue
        for name in values:
            for track in knowns[name]:
                pairs[name].append((values[name].get(track["id"], 0.5), 1.0 if track["id"] == source else 0.0))
    if "words" not in without:
        learned.words = {name: words_of(pairs[name]) for name in pairs}
    return learned


def follows(folder, lines, nar):
    """Scene 8: what she heard, round after round, given to ONA; returns text lines."""
    out = []
    groups = collections.defaultdict(list)
    for line in lines:
        groups[(line["params"]["rate"], parity(line["round"]))].append(line)
    for (rate, half), rounds in sorted(groups.items()):
        heard_rounds = []
        for line in sorted(rounds, key=lambda l: l["round"]):
            rows = replay.read(os.path.join(folder, line["file"]))
            kinds = [(r["t"], r.get("sound")) for r in rows if r["kind"] == "heard" and r.get("sound") in ("door", "note")]
            kinds.sort()
            heard_rounds.append(kinds)
        doors = sum(1 for k in heard_rounds if any(s == "door" for _, s in k))
        both = sum(1 for k in heard_rounds if any(s == "door" for _, s in k) and any(s == "note" for _, s in k))
        text = "  rate %.2f, %s rounds: she heard the door in %d of %d rounds, the note after it in %d (share %.2f)" % (
            rate, half, doors, len(heard_rounds), both, both / doors if doors else float("nan"))
        if nar:
            for label, setting in (("upstream's way", "*anticipationconfidence=0.01"), ("waiting, 0.9", "*anticipationfailureconfidence=0.9")):
                narsese = ["*volume=0", setting]
                for kinds in heard_rounds:
                    last = None
                    for t, sound in kinds:
                        if last is not None:
                            narsese.append(str(max(1, int(round((t - last) / 10.0)))))
                        narsese.append("<%s --> [heard]>. :|:" % sound)
                        last = t
                    narsese.append("100")
                narsese.append("<<door --> [heard]> =/> <note --> [heard]>>?")
                done = subprocess.run([nar, "shell"], input=("\n".join(narsese) + "\n").encode(), stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
                answers = [l for l in done.stdout.decode("utf-8", errors="replace").split("\n") if l.startswith("Answer:")]
                if answers and "frequency=" in answers[-1]:
                    text += "; ONA %s: %.2f" % (label, float(answers[-1].split("frequency=")[1].split(",")[0]))
                else:
                    text += "; ONA %s: no answer" % label
        out.append(text)
    return out


def creature_line(track, parts, value, source, chance, word):
    tv = lambda t: "  -      " if t is None else "%.2f;%.2f" % t
    return "      %-8s %-11s %-8s %-10s  there %s  armed %s  behind %s  %-7s%-5s v3 %.2f%s  %s" % (
        "FIRED" if track["id"] == source else "other", track["what"][:11], track["kind"],
        "in sight" if track["left"] is None else "%s %.0fs" % (track["left"], track["ago"] / 20.0),
        tv(parts["there"]), tv(parts["has"]), tv(parts["behind"]), "stayed" if parts["stayed"] else "",
        "rule" if parts.get("rule") else "", value, "" if chance is None else "  chance %.2f" % chance, word or "")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder")
    parser.add_argument("--nar", help="an ONA-MB binary, for experiment B and scene 8")
    parser.add_argument("--rounds", choices=("even", "odd", "all"), default="even", help="which rounds to score (default: even, the report)")
    parser.add_argument("--cycles", type=int, default=100)
    parser.add_argument("--detail", action="store_true", help="a line for every condition, not only every scene")
    parser.add_argument("--creatures", action="store_true", help="v3's evidence for every creature of every round (for the odd rounds)")
    parser.add_argument("--learn", metavar="FILE", help="learn from the rounds chosen (the odd ones) and write FILE")
    parser.add_argument("--learned", metavar="FILE", help="score with what FILE holds")
    parser.add_argument("--without", default="", help="v3 without some of: watch, walk, defaults, blocked, strong; and, with --learn, words (comma-separated)")
    parser.add_argument("--only", help="only these reasoners (comma-separated)")
    args = parser.parse_args()
    if args.learn and args.rounds != "odd":
        raise SystemExit("--learn is for the odd rounds: the even ones are only reported")
    if args.creatures and args.rounds != "odd":
        raise SystemExit("--creatures is for the odd rounds: the even ones are only reported")
    without = tuple(w for w in args.without.split(",") if w)
    manifests = glob.glob(os.path.join(args.folder, "maidbrain-scenes-*.jsonl"))
    if len(manifests) != 1:
        raise SystemExit("expected one manifest in " + args.folder)
    lines = [json.loads(l) for l in open(manifests[0], encoding="utf-8") if l.strip()]
    chosen = [l for l in lines if args.rounds == "all" or parity(l["round"]) == args.rounds]
    print("%s: %d rounds in the manifest (mod %s); scoring the %s rounds: %d" % (os.path.basename(manifests[0]), len(lines), lines[0].get("mod"), args.rounds, len(chosen)))
    if args.learn:
        learned = learn(args.folder, chosen, args.nar, args.cycles, without)
        with open(args.learn, "w", encoding="utf-8", newline="\n") as file:
            json.dump(learned.data(), file, indent=1)
            file.write("\n")
    else:
        learned = replay.read_learned(args.learned)
    print("v3 learned from: %s%s" % (learned.source, "; without " + ", ".join(without) if without else ""))
    if learned.kinds or learned.strong[1]:
        print("  in the hands of each kind (with a gun / hand made out): %s" % ", ".join("%s %d/%d" % (k.split(":")[-1], v[0], v[1]) for k, v in sorted(learned.kinds.items())))
        print("  the strong rule: right %d of %d times" % tuple(learned.strong))
    names = [n for n in REASONERS if (not n.startswith("ona") or args.nar) and (not args.only or n in args.only.split(","))]
    per_scene = {n: collections.defaultdict(Tally) for n in names}
    per_condition = {n: collections.defaultdict(Tally) for n in names}
    total = {n: Tally() for n in names}
    notes = []
    for line in chosen:
        if line["scene"] == 8:
            continue
        values, knowns, source, note, parts = judge_round(args.folder, line, args.nar, args.cycles, learned, without)
        if note:
            notes.append("S%d R%d: %s" % (line["scene"], line["round"], note))
        if values is None:
            continue
        can_tell = tellable(line, args.folder)
        if args.creatures:
            chances, said = learned.chances("v3", values["v3"]), learned.said("v3", values["v3"])
            print("    %s, round %d%s" % (condition(line), line["round"], "" if source in parts else "  (the one who fired is not in her memory)"))
            for track in knowns["v3"]:
                i = track["id"]
                print(creature_line(track, parts[i], values["v3"][i], source, None if chances is None else chances[i], said.get(i)))
        for n in names:
            mine = values.get(n, {})
            for tally in (per_scene[n][line["scene"]], per_condition[n][condition(line)], total[n]):
                tally.add(mine, knowns.get(n, []), source, learned.said(n, mine), learned.chances(n, mine), can_tell)
    for n in names:
        record = learned.words.get(n)
        print("\n%s (%s)" % (LABELS[n], "speaks from the chances learned for its values" if record else "speaks from the values 0.60 and 0.75"))
        for scene in sorted(per_scene[n]):
            print("  scene %d: %s" % (scene, per_scene[n][scene].line()))
        print("  all:     %s" % total[n].line())
        t = total[n]
        if t.rounds:
            print("    named wrong a round: %.2f; where the evidence could tell (%d rounds): %.2f" % (
                t.named_wrong / t.rounds, t.rounds_tellable, t.wrong_tellable / t.rounds_tellable if t.rounds_tellable else float("nan")))
            print("    where it cannot be told (%d rounds): \"probably\" said %d times, %d of them of the one who fired; errors as the second plan counts them (a wrong name where it could be told, a wrong \"probably\" where it could not): %d, %.2f a round" % (
                t.rounds_untellable, t.probably_untellable, t.probably_untellable_source, t.wrong_tellable + t.overclaims, (t.wrong_tellable + t.overclaims) / t.rounds))
            print("    silent where the one who fired was never seen and nothing points to anyone: %d of %d" % (t.silent_nothing, t.unseen_nothing))
        for text in worth(t.pairs, bool(record)):
            print(text)
        if record:
            at = lambda chance: (math.log(chance / (1 - chance)) - record["b"]) / record["a"] if record["a"] else float("nan")
            print("    what its values are worth (from %d pairs, %d the source): %s; alone, \"could be\" from %.2f and \"probably\" from %.2f" % (
                record["pairs"], record["sources"], ", ".join("%.2f a chance of %.2f" % (v, learned.chance(n, v)) for v in (0.5, 0.6, 0.7, 0.8)),
                at(replay.COULD), at(replay.LIKELY)))
        if args.detail:
            for name in sorted(per_condition[n], key=lambda c: (int(c.split()[0][1:]), c)):
                print("    %-44s %s" % (name, per_condition[n][name].line()))
    scene8 = [l for l in chosen if l["scene"] == 8]
    if scene8 and not args.only:
        print("\nScene 8, what follows what")
        for text in follows(args.folder, scene8, args.nar):
            print(text)
    for note in notes:
        print("note: " + note)


if __name__ == "__main__":
    main()
