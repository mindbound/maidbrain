#!/usr/bin/env python3
"""The language model alone on "who made that sound" (planner/nal-step1-step3-plan.md, step 3).

    PYTHONDONTWRITEBYTECODE=1 python3 llm_baseline.py --run RUN[:SCENES] --key KEY_FILE --answers FILE
                                                      [--model deepseek-flash] [--limit N] [--show]

For each even round of the run the model gets, in plain words, what she perceived (the creatures in her
mind and the sound) and nothing else, no examples, temperature 0. It answers with a chance for each
creature and for someone she did not see. Scored as the judges are, its chances taken as they are:
"probably" from 0.75, "could be" from 0.30.

The key is read from KEY_FILE and sent in the request's header only; it is never printed or stored. The
model's answers are kept in FILE (so that a run can be taken up again) and hold no key. Only rounds of the
scenes are sent.
"""

import argparse
import concurrent.futures
import json
import math
import os
import urllib.request

import cases
import degrees
import replay
import score_scenes

URL = "https://api.deepseek.com/chat/completions"
SYSTEM = ("You judge who made a sound, from what one observer perceived in a Minecraft world with mods. "
          "Use only what is given and what you know of the world. Answer with a JSON object and nothing else.")
LEFT = {"hidden": "it went out of her sight behind something", "turned": "she turned away from it", "far": "it went too far to see",
        "dark": "it went into the dark", "asleep": "she fell asleep", "unseen": "she lost sight of it"}


def describe(one):
    """What she perceived in a round, in plain words; and the letters given to the creatures."""
    rows, shot = one["rows"], one["shot"]
    now = shot["t"]
    me = [row for row in rows if row["kind"] == "self" and row["t"] <= now][-1]["at"]
    heard = [row for row in rows if row["kind"] == "heard" and row["t"] == now][0]
    lines = ["She heard %s. Her ears place it %.1f blocks from her, give or take %.1f blocks. The sound was %s." % (
        heard.get("what", "a sound"), math.dist(me, shot["spot"]), max(shot["radius"], replay.SPOT),
        "muffled: something solid was between her and it" if shot["blocked"] else "clear: nothing solid was between her and it")]
    letters = {}
    if not one["known"]:
        lines.append("She has no creature in mind.")
    else:
        lines.append("The creatures she has in mind:")
    for k, track in enumerate(one["known"]):
        letter = chr(ord("A") + k)
        letters[letter] = track["id"]
        hand = "she could not make out what its hand held" if track["hand"] is None else (
            "its hand was empty" if not track["hand"][0] else "its hand held %s" % track["hand"][0])
        doing = one["props"][track["id"]]["moving"]
        if track["left"] is None:
            sight = "it is in her sight now, %s" % doing
        else:
            sight = "%s %.0f seconds ago, last seen %s" % (LEFT.get(track["left"], "it left her sight"), track["ago"] / 20.0, doing)
        lines.append("%s: %s%s; %s; %s; where she last saw it is %.1f blocks from her and %.1f blocks from where the sound was placed." % (
            letter, track["what"], " (%s)" % track["type"] if track.get("type") else "", hand, sight,
            math.dist(track["at"], me), math.dist(track["at"], shot["spot"])))
    keys = ", ".join('"%s"' % l for l in letters) + (", " if letters else "") + '"unseen"'
    lines.append("Who made the sound? Give the chance for each creature and for \"unseen\" (someone or something she does not have in mind), "
                 "as a JSON object with the keys %s and numbers from 0 to 1 that add up to 1." % keys)
    return "\n".join(lines), letters


def ask(key, model, text):
    body = json.dumps({"model": model, "temperature": 0, "max_tokens": 8000, "response_format": {"type": "json_object"},
                       "messages": [{"role": "system", "content": SYSTEM}, {"role": "user", "content": text}]}).encode()
    last = None
    for _ in range(3):
        try:
            request = urllib.request.Request(URL, data=body, headers={"Content-Type": "application/json", "Authorization": "Bearer " + key})
            with urllib.request.urlopen(request, timeout=150) as reply:
                content = json.loads(reply.read().decode())["choices"][0]["message"].get("content") or ""
            if content.strip():
                return content
            last = "an empty answer (the model's thinking may have used up the tokens)"
        except Exception as error:  # the error's text only; the request is not echoed
            last = "%s: %s" % (type(error).__name__, str(error)[:200])
    return {"error": last}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--run", required=True)
    parser.add_argument("--key", required=True)
    parser.add_argument("--answers", required=True)
    parser.add_argument("--model", default="deepseek-flash")
    parser.add_argument("--limit", type=int, default=0)
    parser.add_argument("--show", action="store_true", help="print the first round's words and the model's answer")
    args = parser.parse_args()
    key = open(args.key, encoding="utf-8").read().strip()
    rounds = degrees.rounds_of(args.run, 0)
    if args.limit:
        rounds = rounds[:args.limit]
    kept = json.load(open(args.answers, encoding="utf-8")) if os.path.exists(args.answers) else {}
    told = {one["line"]["file"]: describe(one) for one in rounds}
    done = lambda name: isinstance(kept.get(name), str) and kept[name].strip()
    todo = [one["line"]["file"] for one in rounds if not done(one["line"]["file"])]

    def save():
        with open(args.answers, "w", encoding="utf-8", newline="\n") as file:
            json.dump(kept, file, indent=0)

    with concurrent.futures.ThreadPoolExecutor(16) as pool:  # saved as they come, so a run cut short can be taken up again
        for name, answer in zip(todo, pool.map(lambda n: ask(key, args.model, told[n][0]), todo)):
            kept[name] = answer
            save()
    save()
    print("asked %d rounds now; %d of %d have an answer" % (len(todo), len([1 for one in rounds if done(one["line"]["file"])]), len(rounds)))
    if args.show and rounds:
        print(told[rounds[0]["line"]["file"]][0])
        print("->", kept[rounds[0]["line"]["file"]])
    tally, by, failed, tied, unseen_sum = score_scenes.Tally(), score_scenes.Tally(), 0, 0, []
    for one in rounds:
        answer = kept.get(one["line"]["file"])
        letters = told[one["line"]["file"]][1]
        try:
            given = json.loads(answer)
            values = {i: min(1.0, max(0.0, float(given.get(letter, 0.0)))) for letter, i in letters.items()}
            unseen_sum.append(float(given.get("unseen", 0.0)))
        except Exception:
            failed += 1
            continue
        total = sum(values.values())
        chances = {i: v / max(1.0, total) for i, v in values.items()}
        said = {i: "probably" if c >= replay.LIKELY else "could be" for i, c in chances.items() if c >= replay.COULD}
        tell = cases.can_tell(one["folder"], one["line"])
        tally.add(chances, one["known"], one["source"], said, chances, tell)
        if len(one["known"]) > 1:
            by.add(chances, one["known"], one["source"], said, chances, tell)
        others = [v for i, v in chances.items() if i != one["source"]]
        if one["source"] in chances and others and chances[one["source"]] == max(others):
            tied += 1
    could = [p[1] for p in tally.pairs if p[3] == "could be"]
    sure = [p[1] for p in tally.pairs if p[3] == "probably"]
    print("%s on the even rounds of %s: %d rounds, %d without a usable answer" % (args.model, os.path.basename(args.run), len(rounds), failed))
    print("  first %d of %d (with someone standing by: %d of %d; tied for first: %d)  named %d  wrong a round %.2f (told: %.2f; errors %.2f)  "
          "silent rightly %d of %d (nothing points to anyone: %d of %d)  \"could be\" %s  \"probably\" %s  Brier %.3f" % (
              tally.first, tally.in_memory, by.first, by.in_memory, tied, tally.named_right, tally.named_wrong / max(tally.rounds, 1),
              tally.wrong_tellable / max(tally.rounds_tellable, 1), (tally.wrong_tellable + tally.overclaims) / max(tally.rounds, 1),
              tally.silent, tally.unseen, tally.silent_nothing, tally.unseen_nothing,
              "none" if not could else "%d of %d" % (sum(could), len(could)), "none" if not sure else "%d of %d" % (sum(sure), len(sure)),
              sum((p[2] - p[1]) ** 2 for p in tally.pairs) / max(len(tally.pairs), 1)))


if __name__ == "__main__":
    main()
