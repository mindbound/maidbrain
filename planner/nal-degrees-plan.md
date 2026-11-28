# Degrees in place of steps: the plan for the second round of learning from cases

Planner's note, written 2026-11-28, 20:28, after the lead's word to go on ("I'm sure we can beat goddamn
*naive Bayes* on this") and **before the changed learner was run on any round**. It follows
`planner/nal-cases-plan.md`, whose bar was missed by one round for want of a degree.

## What changes

1. **A magnitude she perceives is a statement held to a degree** (NAL's frequency), not one of four steps.
   - *At the sound:* `exp(-d² / (2 (r + w)²))`, with d the distance from where she last saw the creature
     to where the sound was placed, r the sound's own give or take, and w how far the creature may have
     gone since she last saw it.
   - *Near her:* `1 - d / range`, with her sight's range from her senses' settings.
   - Each has its opposite ("not at the sound", "far from her") with one minus the degree.
2. **What is out of her sight may have moved, and she is less sure of it.** w is 0 for a creature in her
   sight and `sqrt(walk × seconds)` for one that left it, with the walk she learned from her own
   re-sightings (the first run's odd rounds: 2.0). The statement's confidence falls with it,
   `0.9 / (1 + w / r)`. This is a belief about where a thing is now, of use to any question, and not about
   shots.
3. **Learning with degrees** is NAL's induction as it is: a creature counts for a rule as far as it has the
   property, and as far as she is sure of that. A rule over two properties takes the product.
4. **Judging with degrees** is deduction from the rule or from its negation, whichever concludes with more
   confidence, and then the choice rule over all rules that apply, as before. Two creatures in the same
   step are no longer the same.
5. **One property of the sound itself:** muffled or clear, as her ears report it (`heard.blocked`). It is
   the same for every creature of a round, so alone it says nothing between two of them. In a rule over two
   properties it can say what v3 was told by hand: that a muffled sound fits one behind cover and speaks
   against one she is looking at.
6. **More cases:** the odd rounds of scene 14 (42) and of the second run's scenes 1 to 7 and 9 to 13 (93).
   The second run brings what scene 14 lacked: makers she cannot see, makers that walked, rounds where
   the one who fired was never in her mind (then nobody she has in mind is the maker).

Nothing else is new: the same four plain properties of a creature (kind, hand, in sight or how it left,
moving), no rule written for the question, the words made from the values as before.

## The judges

- **Two (NAL):** the choice rule over rules of one and of two properties, with degrees. This is the one
  meant to win.
- **One rule (NAL):** the same over rules of one property.
- **Naive Bayes, steps:** as it stood in the first round, on the same cases. The yardstick as run.
- **Naive Bayes, Gaussian:** the fair yardstick. It gets the two distances as numbers (the distance to the
  sound over r + w, the distance from her), each with a normal curve for makers and one for the others,
  and the plain properties as before, the sound's included.
- v3 as held and "the one nearest the sound", beside them.

The "likeness" judge is dropped: it was v3's shape and did worst with learned properties.

## The test

- **Tonight, once:** the first run's even rounds (55, scenes 1 to 7). No learned judge has been run on any
  round of the first run. They are the same kinds of scene as the second run's, drawn differently, so
  this tests the degrees and the wider cases, not transfer to a new sound. v3's numbers on them are known:
  first 36 of 37, wrong names 0.11 a round (0.04 where the evidence could tell), silent 18 of 18, Brier
  0.056.
- **Later:** Core's bell and horn rounds, and a full run with a seed not used before, none of them read.
  The even rounds of scene 14 and of the second run stay spent.
- The code is rehearsed on the cases alone first (each round judged from the others).

## What "beating naive Bayes" means

On the test rounds the judge "two" is set against the better of the two naive Bayes judges on four counts:
the one who fired first; errors a round as the scoring plan counts them (a wrong name where the evidence
could tell, a wrong "probably" where it could not); silent where nothing points to anyone; the Brier score
of the chances. **It beats it if it is at least as good on all four and better on one.** Anything else is
reported as it falls.

## Expected

- The three ties of the first round's transfer cannot be checked tonight (those rounds are spent); in
  rehearsal no two creatures of a round should share a value unless they share every property.
- "Two" on the first run's even rounds: first in at least 35 of 37, silent in at least 16 of 18, at most
  0.15 wrong names a round where the evidence could tell, Brier at most 0.10.
- Against naive Bayes with steps: "two" ahead on the Brier score and on silence. Against the Gaussian one:
  close on who comes first; "two" ahead on the Brier score in the rounds where the walker has been out of
  her sight for a minute or more, because only NAL carries how sure she is of a premise. I am less sure of
  this than of the rest.
- Against v3: behind on the Brier score, since v3 also knows that a muffled sound fits one behind cover.
  The cases now hold such rounds, so the rules that pair "how it left" with "muffled" may recover part of
  it.

## Amended after the rehearsal (2026-11-28, 20:33), before any test round was read

The rehearsal on the 135 cases (each judged from the others) showed that the judge meant to win cannot:

- **The choice rule ignores the degrees.** A plain rule ("holds the pistol and is hidden") concludes with
  more confidence than any rule with a degree in it, because a degree below one lowers the confidence of
  what is deduced. So two with pistols behind one wall are judged by the same plain rule and tie, however
  different their places: "two" came first in 96 of 113 with 14 ties, where naive Bayes with normal
  curves came first in 109. This is the research round's point about the choice rule, met again.
- **What works is adding the rules' conclusions up by revision:** every rule that applies concludes, and
  the conclusions are revised into one ("pool two": rules of one and two properties). In rehearsal: first
  in 112 of 113, silent in 18 of 18 where nothing points to anyone, Brier 0.079.
- **But those conclusions rest on the same cases,** and NAL allows revision only of what rests on
  different evidence. A NARS with bounded stamps would revise them all the same; it is still evidence
  counted more than once, the thing I found fault with in ONA. The strict form, where every creature of a
  case is evidence for one group of rules only ("pool once"), has too few cases for 28 groups of rules:
  first in 108 of 113, Brier 0.148.

So for the test: **"pool two" is the judge set against naive Bayes**, by the same four counts. "Two" and
"one rule" (the choice rule) and "pool once" (strict) are reported beside it. What is expected of "pool
two" on the first run's even rounds stays as written above for "two".

## What came of it (2026-11-28, 20:33)

`planner/experiments/nal/degrees.py`, the first run's even rounds (55; in 37 the one who fired was in her
mind, in 18 nothing pointed to anyone), judged once:

| | First, of 37 | Errors a round | Silent rightly, of 18 | Brier, chances |
|---|---|---|---|---|
| **Pool two** (NAL's revision over rules of one and two properties) | 36 | 0.07 | 18 | 0.066 |
| Naive Bayes, steps | 36 | 0.20 | 12 | 0.089 |
| Naive Bayes, Gaussian | 36 | 0.29 | 6 | 0.121 |
| v3 as held | 36 | 0.04 | 18 | 0.056 |
| Pool (rules of one property only) | 36 | 0.22 | 12 | 0.095 |
| Two (the choice rule) | 29, with 8 ties | 0.07 | 18 | 0.078 |
| One rule (the choice rule) | 29, with 8 ties | 0.22 | 12 | 0.114 |
| Pool once (strict: no evidence shared) | 36 | 0.35 | 11 | 0.155 |
| The one nearest the sound | 33 | | | |

**By the definition set beforehand, "pool two" beats naive Bayes,** both forms: equal on who comes first,
better on errors, on silence and on the Brier score. Everything expected of it held (first at least 35,
silent at least 16, at most 0.15 wrong names a round where the evidence could tell: 0.08; Brier at most
0.10). It stays a little behind v3, as expected, with no rule written for the question.

What has to be said with it:

1. **The winner is not the judge the plan first named.** I changed it after the rehearsal on the cases,
   before a test round was read. That is within the discipline, and it is a freedom used.
2. **It is not strict NAL.** The conclusions it adds up rest on the same cases. The strict form loses to
   both naive Bayes judges for want of cases.
3. **The gain is the rules over two properties.** With rules of one property the pooled judge is naive
   Bayes's equal and no more (0.22 errors and 12 of 18 against 0.20 and 12). Naive Bayes cannot hold "in
   her sight and the sound muffled: never the maker"; a statistician's model with pairs was not run.
4. **Not a transfer.** The test rounds are the first run's draw of scenes whose second-run draw is among
   the cases. The bell and the horn are the test of that.
5. **Small numbers:** 0.07 errors a round are 4 in 55 rounds; v3 has 2.

## The bell: written 2026-11-28, 20:35, before any of its rounds was read

Core's run `2026-11-28_20-28-03` holds scene 15 (a bell is rung: an anonymous sound placed at the bell, the
manifest names who rang it) and scene 16 (a goat horn: her ears give it to the one who blows, so there is
nothing to judge). Known from Core's description only (`messages/m1795890724873-core-run3`): 50 rounds of
the bell: in her sight with nobody, a Pillager with a gun, an empty-handed Villager or a Cow standing by
(24); the ringer hidden behind the wall (12); two Villagers at the bell of whom the nearer or the farther
rings (8); the ringer 2.7 to 3.8 blocks from her (6).

Two tests on the bell's even rounds, once each, with `degrees.py` unchanged but for reading a sound other
than a shot:

1. **What shots taught, carried over** (the 135 cases as they are). *Expected to fail, and how:* her cases
   say a maker holds a pistol (0.78) and that empty hands never made the sound (0 of 16). Whoever rings a
   bell has, I take it, empty hands. So the one who rang is named in under half of the rounds where it is
   in her mind, and where a Pillager with a gun stands by, that one comes first in most. Where both have
   empty hands, or one is a Cow, the place decides and the one who rang comes first. Naive Bayes fails the
   same way. v3 as held fails more plainly: it knows only that a gun can fire.
   What it would show: a rule about hands is a rule about a kind of sound, and her cases must say which
   kind they were.
2. **Learned from the bell's own odd rounds alone** (25 cases, labels from the manifest; the same code,
   nothing written for bells). *Expected:* the one who rang first in at least 85 % of the rounds where
   it can be told; fewer "probably" than with shots, there being a fifth of the cases. Where two stand
   at the bell and the farther one rings, the nearer comes first: the sound is the bell's, and her ears
   cannot tell who touched it. Those rounds are marked "cannot be told".

The horn's rounds are not judged tonight. They are cases she could label herself (her ears name the one
who blows), which is the lead's second source of labels; what to do with them is a proposal for later.

## What came of the bell (2026-11-28, 20:37)

The bell's even rounds (25; the one who rang is in her mind in all of them; in 23 it can be told), each
test run once.

| | What shots taught, carried over | | | Learned from the bell's 25 odd rounds | | |
|---|---|---|---|---|---|---|
| | First where it can be told, of 23 | Named, of 25 | Brier | First, of 23 | Named, of 25 | Brier |
| Pool two | 20 | 0 | 0.658 | 21 | 25 | 0.111 |
| Naive Bayes, steps | 21 | 0 | 0.603 | 22 | 25 | 0.102 |
| Naive Bayes, Gaussian | 23 | 2 | 0.560 | 23 | 25 | 0.112 |
| v3 as held | (18 of 25) | 4 | 0.530 | the same: it has no cases | | |

1. **Carried over: failed as expected, and more plainly.** The one who rang was never named by the learned
   judges (expected: in under half the rounds). Her cases of shots say empty hands never made the sound,
   and whoever rings a bell has empty hands. Naive Bayes fails the same way. A rule about hands is a rule
   about one kind of sound.
2. **From its own cases: as expected.** With 25 labelled rounds and not a line written for bells, the one
   who rang is named in 25 of 25 and comes first in 21 of the 23 where it can be told (expected: at least
   85 %). Every "probably" was right (14 of 14). v3, written for guns, names 4.
3. **Naive Bayes is not beaten here.** With these few cases it is one or two rounds ahead on who comes
   first and level on the rest. Over the two tests: "pool two" ahead on the shots, naive Bayes ahead on the
   bell.
