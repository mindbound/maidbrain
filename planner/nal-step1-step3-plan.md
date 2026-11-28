# Steps 1 and 3 of the plan from here: what will be done and what is expected

Planner's note, written 2026-11-28, 21:05, **before any round of Core's run with seed 3 was read**
(`2026-11-28_20-58-33`: scenes 1 to 7 and 9 to 16, 370 rounds, no judge has seen it in any draw). The plan
itself is in `PLANNER.md`, "The plan from here".

## The test rounds, for both steps

The even rounds of the shot scenes of that run: scenes 1 to 7 and 9 to 14, 135 rounds. Her cases stay what
they were (the odd rounds of scene 14 and of the second run, 135). The run's odd rounds, its bell and its
horn are not read tonight.

## Step 1: magnitudes as comparisons, the pure choice rule

**What changes against `planner/nal-degrees-plan.md`:** no formula and no degree. Everything she holds of a
creature is a plain property, and the judge is NAL's choice rule alone (the most confident conclusion among
the rules of one and two properties that apply), with no adding up.

| Property | Values |
|---|---|
| kind, hand, in sight or how it left, moving, the sound muffled or clear | as before |
| how far from the sound, in the sound's own give or take | within 1, 2, 4, beyond (the first round's steps) |
| how far from her | steps of 4 blocks |
| **nearer the sound than any other she has in mind** | the nearest, not the nearest, the only one |
| **how long out of her sight** | in sight, under 5 s, under 30 s, longer |

The last two are new. The first is a comparison between the creatures of a round, which is how NAL treats
a magnitude; the second replaces my formula for how far a hidden thing may have gone: what a time out of
sight means is left to the cases.

**Judges:** "plain two" (the above), naive Bayes on the same plain properties, "pool two" with degrees as
it stood (the impure one), v3 as held, the one nearest the sound.

**The question it answers:** was tonight's "not pure NAL" my encoding, or NAL's choice rule? It was my
encoding if "plain two" comes within 2 rounds of "pool two" on who comes first, with no more errors a round
than "pool two" plus 0.03, and ties in at most 3 rounds. Otherwise the choice rule itself is the limit
(Wang's reference classes: the most confident rule is not the most fitting one), and that is the finding.

**Expected:** I think it is mostly my encoding. Ties in at most 3 of the rounds where the one who fired is
in her mind; "plain two" within 2 rounds of "pool two" on who comes first; errors about the same. Where it
may fall short: two with pistols behind one wall, if the shared rule ("holds the pistol and is hidden")
stays more confident than the rules with "the nearest" in them.

## Step 3: the language model on the same rounds

**What:** `deepseek-flash` through DeepSeek's own API, the lead's test key read from a file on the PC by the
script (`planner/experiments/nal/llm_baseline.py`, run in the PC's shell). No examples, temperature 0. For
each round the model gets, in plain words, what she perceived, and nothing else: the creatures in her mind
(what each is, what its hand held or that she could not make it out, in her sight or how and how long ago
it left, moving or still, how far from her, how far from where the sound was placed) and the sound (what it
was, how far, its give or take, muffled or clear). It answers with a chance for each creature and for
"someone she did not see".

**Scored as the judges are,** its chances taken as they are: "probably" from 0.75, "could be" from 0.30;
who comes first; errors a round; silent where nothing points to anyone; the Brier score. Only rounds of the
scenes are sent.

**Expected:** it knows what no case told her (a gun makes a gunshot, a cow does not shoot), so: the one who
fired first in at least 85 % of the rounds where it is in her mind; silent in most rounds where nothing
points to anyone, but fewer than v3's and the learned judge's; more wrong names than they have, 0.2 to 0.3
a round; chances less well matched to what happens (Brier 0.10 to 0.20). Weakest where the answer needs
geometry: a muffled sound and one she is looking at; a walker long out of sight.

**What it decides, with step 1:** if the model alone is level with v3 and the learned judge on errors and
on the Brier score, the reasoner has to earn its place some other way (cost, repeatability, learning from
her own cases). If it is clearly behind on those, the reasoner earns it on the question itself.

## What came of it (2026-11-28, 21:12)

The 135 even shot rounds of the run with seed 3 (the one who fired is in her mind in 113; in 18 nothing
points to anyone), each judge once. `degrees.py` for the judges, `llm_baseline.py` in the PC's shell for
the model (135 requests, about 3 minutes with 16 at a time; the model thinks before it answers).

| | First, of 113 | Errors a round | Silent rightly, of 18 | Brier, chances |
|---|---|---|---|---|
| v3 as held (hand-written) | 110 | 0.01 | 18 | 0.056 |
| Pool two (learned; degrees; revision over shared cases) | 111 | 0.13 | 18 | 0.074 |
| **Plain two** (learned; comparisons; the pure choice rule) | 105 | 0.09 | 18 | 0.095 |
| Two (the choice rule with degrees, as before) | 98, with 13 ties | 0.15 | 18 | 0.089 |
| Naive Bayes, Gaussian | 110 | 0.13 | 9 | 0.075 |
| Naive Bayes, steps | 108 | 0.15 | 12 | 0.082 |
| Naive Bayes on the plain properties | 105 | 0.17 | 7 | 0.099 |
| **`deepseek-flash` alone,** no cases | 110 | 0.09 | 14 | 0.098 |
| The one nearest the sound | 105 | | | |

**Step 1.** By the test set beforehand it was partly my encoding and partly the choice rule:

- The ties were mine: with comparisons there are none (13 with degrees), and the pure choice rule makes
  fewer errors than the pooled judge (0.09 against 0.13) and is silent wherever it should be.
- But it is 6 rounds behind the pooled judge on who comes first, where 2 were allowed. It comes first
  exactly as often as "the one nearest the sound": one rule decides, and where the nearest is not the one
  who fired, nothing else has a say. That is the choice rule's limit, as Wang's reference classes have
  it, and not my encoding.
- It says "probably" every time and never "could be" (105 right of 117): the choice rule's conclusions
  are sharp, and on rounds it has not seen that is too sure. In rehearsal on the cases it looked better
  than it is (0.04 errors a round, Brier 0.039).
- "Pool two" beats naive Bayes a second time by the definition set, narrowly (111 against 110, the same
  errors, silent 18 against 12, Brier 0.074 against 0.075).

**Step 3.** Against what I expected of the model alone: first in 110 of 113 (expected at least 85 %);
silent in 14 of 18 (expected most, fewer than v3's); wrong names 0.13 a round, errors 0.09 (expected 0.2 to
0.3: it did better); Brier 0.098 (expected 0.10 to 0.20). Its "probably" was right 87 times of 95, its
"could be" 18 of 27.

- **On shots the model alone is level with the learned judges** and well behind the hand-written rules
  (0.09 errors a round against 0.01; Brier 0.098 against 0.056). So on this question v3 earns its place,
  and the learned form, as it stands, does not earn it against the model.
- **On the bell it is the other way round.** The same model on the bell's 25 even rounds of this run names
  the one who rang in 6 (first in 18, Brier 0.518). From 25 cases of her own the learned judge named 25 of
  25 on the bell's rounds with seed 2 (not the same rounds; step 2 runs it on these).
- What it costs: a quarter of a minute an answer and a request to a provider, against no time at all;
  and its answers are its own each time.

**What it says for the decision,** as far as two runs carry: the three do different things well. Rules
written by hand are best where we know the matter and are willing to write them. The model knows what is
common to the world outside (a gun makes a gunshot) with no cases. Her own cases teach what is particular
to her world and nobody told the model (who rings a bell here). The plan's step 2 (told beliefs, right and
wrong, revised by her cases) is where those meet: what the model knows could be what she is told.
