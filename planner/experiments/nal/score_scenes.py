#!/usr/bin/env python3
"""Score the scripted scenes as planner/nal-scoring-plan.md says.

    python3 score_scenes.py SCENES_FOLDER [--nar path/to/NAR] [--rounds even|odd|all] [--detail]

SCENES_FOLDER holds one run of Core's `./gradlew runScenes`: the manifest `maidbrain-scenes-<run>.jsonl`
(one line a round) and one recording a round. For scenes 1 to 7 every round is one question, who fired,
answered by replay.py's rules from what she perceived; the manifest says who did. For scene 8 the rounds
of a rate are given to ONA in order as what she heard, and it is asked how often the second sound follows
the first.

The even rounds are the report; the odd rounds are the ones that may be looked at and tuned on.
"""

import argparse
import collections
import glob
import json
import os
import subprocess

import replay

REASONERS = ("v2", "near", "ona")


def parity(round_number):
    return "even" if round_number % 2 == 0 else "odd"


def condition(line):
    params = line["params"]
    variant = params.get("variant") or ""
    return "S%d %s%s" % (line["scene"], (variant + ", ") if variant else "", "%g s" % params["delay_s"])


def judge_round(folder, line, nar, cycles):
    """One round of scenes 1 to 7. Returns {reasoner: {creature id: value}}, the creatures known, the source."""
    rows = replay.read(os.path.join(folder, line["file"]))
    shots = replay.episodes(rows, "gunshot", 40)
    if not shots:
        return None, [], line["shooter"], "no gunshot heard"
    heard = shots[0]
    now = heard[0]["t"]
    spot = [sum(h["est"][i] for h in heard) / len(heard) for i in range(3)]
    radius = sum(h.get("r", 0.0) for h in heard) / len(heard)
    known = replay.knowledge(rows, now)
    values = {}
    judged = {name: {t["id"]: replay.judge_a(t, spot, radius, heard[0].get("place"), now, name) for t in known} for name in ("v2", "near")}
    for name in ("v2", "near"):
        values[name] = {i: replay.e(v[0]) for i, v in judged[name].items()}
    if nar:
        answers, _, _ = replay.ask_ona(nar, known, judged["v2"], "gunshot", cycles)
        values["ona"] = {i: replay.e(v) for i, v in (answers or {}).items()}
    truth = {h.get("truth", {}).get("src") for h in heard}
    note = "" if truth == {line["shooter"]} else "manifest and truth.src differ"
    return values, known, line["shooter"], note


class Tally:
    def __init__(self):
        self.rounds = 0
        self.named_right = 0
        self.named_wrong = 0
        self.in_memory = 0
        self.first = 0
        self.unseen = 0
        self.silent = 0
        self.pairs = []  # (value, is the source)
        self.source_values = []
        self.other_best = []

    def add(self, values, known, source):
        self.rounds += 1
        said = [i for i, v in values.items() if v >= replay.SAY]
        self.named_right += 1 if source in said else 0
        self.named_wrong += len([i for i in said if i != source])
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
        others = [v for i, v in values.items() if i != source]
        if others:
            self.other_best.append(max(others))
        for i in ids:
            self.pairs.append((values.get(i, 0.5), 1.0 if i == source else 0.0))

    def line(self):
        mean = lambda xs: "  -  " if not xs else "%.2f" % (sum(xs) / len(xs))
        return "%3d rounds  named right %3d  named wrong %3d  first %3d of %-3d  silent rightly %2d of %-2d  the one who fired %s  best other %s" % (
            self.rounds, self.named_right, self.named_wrong, self.first, self.in_memory, self.silent, self.unseen,
            mean(self.source_values), mean(self.other_best))


def worth(pairs):
    """What a value was worth: per band, how many creatures and the share that were the source; and the Brier score."""
    bands = (("under 0.5", 0.0, 0.5), ("0.5 to 0.6", 0.5, 0.6), ("0.6 to 0.75 (could be)", 0.6, 0.75), ("0.75 and more (probably)", 0.75, 1.01))
    lines = []
    for label, low, high in bands:
        inside = [y for v, y in pairs if low <= v < high]
        lines.append("    %-26s %4d creatures, %s the source" % (label, len(inside), "-" if not inside else "%3.0f %%" % (100.0 * sum(inside) / len(inside))))
    brier = sum((v - y) ** 2 for v, y in pairs) / len(pairs) if pairs else float("nan")
    lines.append("    Brier score over %d pairs: %.3f" % (len(pairs), brier))
    return lines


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


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder")
    parser.add_argument("--nar", help="an ONA-MB binary, for experiment B and scene 8")
    parser.add_argument("--rounds", choices=("even", "odd", "all"), default="even", help="which rounds to score (default: even, the report)")
    parser.add_argument("--cycles", type=int, default=100)
    parser.add_argument("--detail", action="store_true", help="a line for every condition, not only every scene")
    args = parser.parse_args()
    manifests = glob.glob(os.path.join(args.folder, "maidbrain-scenes-*.jsonl"))
    if len(manifests) != 1:
        raise SystemExit("expected one manifest in " + args.folder)
    lines = [json.loads(l) for l in open(manifests[0], encoding="utf-8") if l.strip()]
    chosen = [l for l in lines if args.rounds == "all" or parity(l["round"]) == args.rounds]
    print("%s: %d rounds in the manifest (mod %s); scoring the %s rounds: %d" % (os.path.basename(manifests[0]), len(lines), lines[0].get("mod"), args.rounds, len(chosen)))
    names = [n for n in REASONERS if n != "ona" or args.nar]
    per_scene = {n: collections.defaultdict(Tally) for n in names}
    per_condition = {n: collections.defaultdict(Tally) for n in names}
    total = {n: Tally() for n in names}
    notes = []
    for line in chosen:
        if line["scene"] == 8:
            continue
        values, known, source, note = judge_round(args.folder, line, args.nar, args.cycles)
        if note:
            notes.append("S%d R%d: %s" % (line["scene"], line["round"], note))
        if values is None:
            continue
        for n in names:
            for tally in (per_scene[n][line["scene"]], per_condition[n][condition(line)], total[n]):
                tally.add(values.get(n, {}), known, source)
    labels = {"v2": "A, the rules v2", "near": "A, the first rules (\"near\")", "ona": "ONA, given v2's evidence"}
    for n in names:
        print("\n" + labels[n])
        for scene in sorted(per_scene[n]):
            print("  scene %d: %s" % (scene, per_scene[n][scene].line()))
        print("  all:     %s" % total[n].line())
        for text in worth(total[n].pairs):
            print(text)
        if args.detail:
            for name in sorted(per_condition[n], key=lambda c: (int(c.split()[0][1:]), c)):
                print("    %-44s %s" % (name, per_condition[n][name].line()))
    scene8 = [l for l in chosen if l["scene"] == 8]
    if scene8:
        print("\nScene 8, what follows what")
        for text in follows(args.folder, scene8, args.nar):
            print(text)
    for note in notes:
        print("note: " + note)


if __name__ == "__main__":
    main()
