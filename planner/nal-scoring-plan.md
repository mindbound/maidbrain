# How the scripted scenes will be scored

Written 2026-11-28, before any scene exists. Its purpose is to keep the rules from being fitted to the data
they are judged on, as happened with the first rules (8 of 8 on scenarios written beside them, 0 of 2 on the
first recording).

## What is held

`planner/experiments/nal/replay.py` as committed in eef49df: the rules "v2" (`evidence_v2`), their constants
(wander 0.5 blocks a second, velocity carried 2 s, least spot radius 0.5, hand horizon 1,200 ticks, memory
6,000 ticks), and the two thresholds (she says "could be" from 0.6, "probably" from 0.75 with no rival).
Nothing of it changes before the first full run on the scenes is reported.

ONA (experiment B) gets v2's evidence as lasting beliefs, as `replay.py` does it now, on the Maid Brain
profile of ONA-MB. For scene 8 it gets the sounds as events, once as upstream does it and once with
`*anticipationfailureconfidence=0.9`.

## The unit and the measures

One round is one recording with one episode and one question: who made that sound. The candidates are the
creatures in her memory then. The truth is the manifest's shooter (it must agree with `truth.src`).

Per reasoner, over the rounds of a scene and over all rounds:

1. **Named right:** the real source is said (0.6 or more).
2. **Named wrong:** how many others are said, per round.
3. **First:** the real source has the highest value, among the rounds where it is in her memory.
4. **Kept silent rightly:** nobody is said, among the rounds where the source was never seen (scene 4).
5. **What a "could be" is worth:** of all the creatures said with 0.6 to 0.75, the share that were the source;
   the same for 0.75 and more. And the Brier score over all pairs of creature and round, with the value
   taken as a probability (it is not one by definition; the score says how far it is from being usable as
   one).

## The bars, set now

Over scenes 1 to 7 with mobs:

- **Holds:** first in at least 80 % of the rounds, named wrong at most 0.25 a round, silent rightly in at
  least 90 % of scene 4's rounds, and a "could be" right between 30 % and 75 % of the time.
- **Fails:** first in fewer than 60 %, or named wrong more than 0.5 a round.
- In between: the rules are revised, under the discipline below.

The research report's bar for anything the planner is to trust stands beside these: a Brier score above 0.15
at 50 or more pairs means the values are not to be used as probabilities.

## Tuning, when it comes

Rounds are numbered. The odd ones may be looked at and tuned on; the even ones are run only to report.
A constant or a rule changes only on what the odd rounds show, and every report gives the even rounds.
The first recording of real play stays what it is: the case the rules were written from.

## What v2 will say (worked out now, from its formulas)

For a wall 10 to 15 blocks from her, a spot radius of 6 (as behind the bunker in the first recording), an
actor that left at 2 blocks a second and stands 3 blocks from where v2 guesses it:

| Scene | v2's value for the one who fired | She says |
|---|---|---|
| 1, gun seen, fires after 2 s / 10 s / 60 s / 300 s | 0.74 / 0.71 / 0.64 / 0.56 | could be, could be, could be, nothing |
| the same, its hand never made out | 0.63 / 0.57 / 0.52 / 0.50 | could be, then nothing |
| 2, the unarmed bystander: an animal | 0.47 | nothing |
| 2, the bystander a villager, hand not made out, 3 blocks from the spot | 0.62 to 0.64 | **could be (wrong)** |
| 3, two with guns, 2 s: the one at this wall / at the other wall, 16 blocks off | 0.74 / 0.58 | could be / nothing |
| 4, the one who fires never seen | not in her memory | nothing, unless a bystander is named as in 2 |
| 5, a mob seen with a crossbow walked behind the wall, another fires | 0.47 | nothing |
| 6, gun seen, 10 s: walked towards / walked away (20 blocks off) | 0.71 / 0.67 | **could be, both** |
| 7, fires in her sight, at the spot | 0.73 | **could be, not probably** |

So three weaknesses are expected before a single round is run:

- **A bystander near the spot whose hand she could not make out is named.** No evidence against is not
  evidence for, but with nothing else to go on the place alone carries it over 0.6.
- **Which way it went is forgotten within some ten seconds.** By then the spread covers both directions and
  the gun seen in its hand decides. Arguably right (it may have turned), but then both are named.
- **"Probably" is out of reach.** The calculus as used (comparison, then analogy) tops out near 0.78 with
  perfect evidence. Seeing an armed creature at the very spot when the shot sounds is not a matter of
  similarity; it wants a rule of its own, a strong one. v2 has none.

If the scenes show these three and nothing else, v2's "was it there" and "can it fire" are sound and what
is missing is the strong rule for what she sees and a way to count a bystander's unseen hand. If they show
other things, those are the findings.

## Scene 8, what follows what

B follows A in 3 of 4 rounds, and in 1 of 4, over 20 rounds or more. Expected: ONA-MB with the setting
gives the share within 0.05; upstream's way gives 0.94 or more for both; A's second pattern (counting) gives
the share. The setting is judged by this and by nothing else here.
