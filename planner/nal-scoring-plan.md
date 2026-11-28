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

## Remedies considered, should the three be confirmed

Written the same day, before any data, after the lead asked for the reasoning. They are on paper only; the
scenes decide which are needed, and none is built before the first full run is reported.

**Under all three:** each creature is judged alone, with no notion that one sound has one source, and
several constants stand where something could be learned from what she perceives.

**1. The bystander with an unseen hand.** With no reading of the hand, "can it fire" drops out and the
place decides alone: in sight 3 blocks from a spot of radius 6 that is frequency 0.88 at confidence 0.9,
which comes out at 0.64. "Unknown" is treated as "no objection", and one piece of evidence for is enough
to speak.
- A default by kind, learned from the hands she has seen: twenty villagers' hands and no gun is a belief
  against, its confidence from the count. "An animal cannot fire" is the same thing, set by hand today.
  (In NAL it goes through a negated term: deduction from a premise of frequency 0 gives confidence 0.)
- What the recording already says: a sound that came from behind something cannot come from a creature
  she has a clear line to. v2 does not read `blocked`.
- "Someone she did not see" as a candidate of its own, weighed by how much of the spot she could not see,
  so that silence is an answer that competes and not only what is left under 0.6.

**2. Which way it went.** Where it may be is a disc whose radius grows with speed times time: the set it
could reach, not where it likely is. After 10 s at 2 blocks a second the disc covers both walkers, the
place's confidence is 0.21 for both, and the gun decides. "It may have turned" is fair; but things mostly
stay where they went.
- A walk that keeps its heading for a time τ: the spread then grows with the square root of time (about 11
  blocks at 10 s for τ = 2 s, where v2 has 20) and there is a drift along the heading. Better, still
  modest.
- Learned from her own sightings: whenever a creature leaves her sight and is seen again, that is a
  displacement for that gap, that kind and that way of leaving. The recordings hold these pairs in number
  and need no truth for them. (Those seen again are the ones that came back: a bias to keep in mind.)
- Not seeing as evidence: if she watched the ground between and nothing crossed it, the one who walked away
  is still away. The strongest and the most work.

**3. "Probably" out of reach.** Comparison is a weak inference: one shared property is at most 0.81 units
of evidence, a confidence of 0.45; two give 0.62; analogy multiplies by 0.9. So the value ends at 0.78 with
perfect evidence, and at 0.70 from the place alone.
- A strong rule for the strong case. An armed creature seen at the very spot as the shot sounds does not
  resemble the source, it is the source: deduction from "the only creature within a sound's spot made it",
  a rule whose frequency she can learn, and deduction can reach 0.9.
- The words set by the scores' record: "could be" and "probably" at the values where, in the odd rounds,
  names were right often enough, in place of 0.6 and 0.75 by decree.

**Order, if all three are confirmed:** the words calibrated; then the blocked sound and the defaults by
kind; then the strong rule; then the motion learned from her sightings. That one sound has one source,
"someone unseen" included, lies under all of them, and it would be ours to add: NAL's choice rule picks the
best answer among rivals and does not weigh them against each other.

## What came of it (2026-11-28)

The first run (190 rounds, Core's 0.23.3) put v2 between holding and failing, with all three weaknesses
there. The remedies were then built in the order above, on the odd rounds only, and the rules "v3" met every
bar of this plan on the even rounds. Both reports are in `planner/nal-experiments.md` ("The scripted scenes:
first full run" and "The rules revised").

**For the next plan,** from what this one got wrong or left open:

- **A wrong name counts only where the evidence could have told.** Two gunners behind one wall cannot be
  told apart, and naming both is the right answer.
- **What a word is worth is counted by the word she says.** Her words now come from chances and from the
  rivals of a round, and no longer from two bands of the value.
- **Her ears, not a guess:** behind a wall at 16 blocks she places a shot give or take 6 to 10 blocks, and
  give or take 9 to 15 behind the second wall, farther off (the odd rounds).
- **The twin rounds guard against chance and not against the scenes' own design.** The next run is built
  differently, and it holds scenes for what this one could not judge: a second creature at the spot when one
  fires in her sight; the one who fires seen through glass; she looks away or walks while it is hidden, and
  it comes out elsewhere; covers of other sizes; the kinds in other roles (a villager seen with a gun,
  pillagers with empty hands standing by).
- **Expectations are written down beforehand again,** scene by scene, as here.

## The second run (written 2026-11-28, before any of its rounds exists)

The lead's word (14:54): Core builds it now. It is built differently from the first, with a seed, and holds
scenes for what the first could not judge.

**What is held:** `replay.py` (the rule "v3") and `learned-2026-11-28_14-10-10-odd.json` as committed in
9bde90e. Her experience stays the first run's odd rounds: the second run teaches the rules nothing before it
is scored. The even rounds are the report; the odd ones stay to be looked at afterwards.

**The bars,** with what the first plan got wrong put right:

- The one who fired comes first in at least 80 % of the rounds where it is in her memory.
- At most 0.25 wrong names a round, counted where the evidence could tell. Where it could not (marked
  below), a "could be" for the wrong one is no error and a "probably" is.
- Silent in at least 90 % of the rounds where the one who fired was never seen and nothing she perceived
  points to anyone.
- A "could be" is right 30 to 75 % of the time, and a "probably" at least 75 %: that is what the words say.
- Brier score of the chances at most 0.15.

**What v3 will say** (`experiments/nal/expect.py`: made-up rounds in the first run's geometry, her ears as
the first run's odd rounds showed them, put through the rules as committed):

| Scene | v3's value | She says | Expected to be |
|---|---|---|---|
| A. Two in her sight 1.5 blocks apart, a clear shot, both with guns | 0.65 to 0.88, the other 0.53 to 0.77 | whoever her ears put it nearer; "could be" of both when between | right mostly; **the other named when her ears are far off** (cannot be told) |
| A. The other holds a crossbow | 0.88, the other 0.47 to 0.51 | probably the one who fired | right |
| A. The other a villager, hand empty or not made out | 0.65 to 0.88, the villager 0.48 to 0.70 | the one who fired; "could be the villager" when her ears are far off | right mostly |
| A. The other, with a gun, 4 blocks off | 0.88, the other under 0.56 | probably the one who fired | right |
| B. The one who fires behind glass, in her sight (amended, see below) | 0.88 | probably the one who fired | right |
| C. She has her back to it while it is hidden; a shot from behind the wall after 2 s / 10 s / 60 s | 0.69 to 0.79 / 0.70 to 0.77 / 0.67 to 0.70 | could be or probably; could be at 60 s | the same to her whether the walker fired or left unseen and another fired (cannot be told): **each "probably" an overclaim** |
| C. The same, turned back 2 s before the shot | as above | as above | as above |
| C. On turning back she sees the walker in the open; someone unseen fires | 0.47 to 0.50 | nothing | right |
| D. A pillar for a wall | 0.74 to 0.81 | could be or probably | right |
| D. A wall 15 wide, the shot 10 blocks along from where it went behind | 0.67 to 0.80 | could be, at times probably | right, weaker |
| D. The wall at 8 blocks, a villager in sight beside it | 0.74 to 0.80, the villager 0.47 to 0.48 | the walker | right |
| D. The wall at 24 blocks, no hand made out, a villager beside it | 0.71 to 0.79, the villager 0.47 to 0.50 | the walker | right |
| E. A villager seen with a gun goes behind the wall and fires, 2 s to 60 s | 0.72 to 0.81 | could be or probably | right |
| E. The same after 150 s | not in her memory | nothing | silent: she keeps a villager 2,400 ticks |
| E. Someone unseen fires; a pillager in her sight by the spot, with a crossbow, empty hands, or its hand not made out | 0.46 / 0.46 / 0.49 to 0.54 | nothing | right |
| E. A pillager, hand not made out, goes behind the wall; someone unseen fires | 0.72 to 0.79 | could be or probably | cannot be told; **"probably" an overclaim**, from what she learned of pillagers in the first run |
| E. A villager, hand not made out, goes behind the wall; someone unseen fires | 0.69 to 0.77 | could be or probably | cannot be told; **"probably" an overclaim** |

So four weaknesses are expected before a round is run (five as first written; "glass" was taken out by
the amendment below):

- **A "probably" where she cannot know.** The curve was learned in scenes where an armed creature that went
  behind the wall was nearly always the one who fired. Where the second run makes it one time in two, v3
  will still say "probably" in part of the rounds. The values may be right and the word too strong.
- **An unseen hand behind cover.** With no reading of the hand, place and cover carry it over the mark,
  the villager included: nothing she has seen speaks against a villager with a gun.
- **Two at the spot.** Her ears decide, more sharply than they can: within their give or take the nearer
  one is preferred.
- **The chances carry the first run's mix of scenes.** In a run with another mix they will be off even
  where the values rank rightly, so the Brier score will be worse than the 0.056 of the twin rounds. Whether
  it stays under 0.15 is open.

If the run shows these and nothing else, the evidence rules are sound where she can know, and what is
missing is: the word for "I cannot know" and chances learned from more than one mix of scenes. If it shows
other things, those are the findings.

**Amended 2026-11-28, 15:05, still before any round exists, on a fact from Core and not on data.** As first written
(93b9ec0) scene B was expected to fail: 0.51 to 0.56, "nothing", because I took a shot through glass to be
`blocked`. Core: glass, panes, bars, leaves, water and partial blocks muffle a sound without blocking it;
`blocked` needs more than a quarter of a block of solid blocks, wool or closed doors on the line. So behind
glass she sees the one who fires and hears a shot that is not blocked, the strong rule speaks, and the
expectation is 0.88 and "probably". The gap that is left is the other way round and not in the run: a door
with a window, which blocks the sound and not her sight (there v3 gives 0.51 to 0.56 and says nothing).
Also from Core: one who stands by with a hand she can read is 10 blocks from her and 5.5 from the spot, not 3
(her hand-reading ends at 12 blocks); the expectation is the same, "nothing" (0.46 to 0.47).

## What came of the second run (2026-11-28, 16:35)

Core's run `2026-11-28_15-21-19` (0.23.4, seed 2, 266 rounds; `messages/m1795874661698-core-run2`): scenes 1 to 8
drawn afresh (walls and covers shifted up to 2 blocks, her first look 1.5 to 2.5 s, starts moved up to half a
block) and five new ones, 9 to 13. Scored once on the even rounds, 93 of them without scene 8, with `replay.py`
and the learned file as committed in 9bde90e (checked against the commit before the run). Before scoring,
`score_scenes.py` got the marks this section's plan called for, from how a scene is built and what she heard,
never from an answer: scene 11 "cannot be told" in every round; scene 9 with both armed "cannot be told" where
her ears put the shot nearer the one who did not fire (no such round came up); the silence bar counted where
nothing points to anyone; a count of "probably" where it cannot be told.

**Every bar is met:**

| Bar | v3, even rounds |
|---|---|
| The one who fired first, at least 80 % | 70 of 71 |
| At most 0.25 wrong names a round where the evidence could tell; a wrong "probably" where it could not is an error | 4 wrong names in 81 rounds, 0.05; no wrong "probably"; 4 errors in 93 rounds, 0.04 |
| Silent in at least 90 % where the one who fired was never seen and nothing points to anyone | 18 of 18 |
| "Could be" right 30 to 75 % | 62 % of 32 |
| "Probably" right at least 75 % | 49 of 49 |
| Brier score of the chances at most 0.15 | 0.073 |

**Against what was expected, scene by scene** (even rounds; the odd ones were looked at afterwards and say
the same unless noted):

| Scene | Expected | Came |
|---|---|---|
| 1 to 7, drawn afresh | as in the first run | as in the first run: 37 named of 37 in memory, first in 36, silent 18 of 18; wrong names 5, all in scene 3 (4 behind one wall, 1 behind two) |
| 9. Two side by side in her sight, both armed | whoever her ears put it nearer; "could be" of both when between | the one who fired named and first in 4 of 4; the other named too in 3 of 4. On the odd rounds: where only one is within her ears' give or take, "probably" by the strong rule, right both times; where both are, "could be" of both at 0.71 and 0.70 |
| 9. The other empty-handed | probably the one who fired | so, 2 of 2 (0.88; the other 0.47) |
| 10. Behind glass | 0.88, probably | 7 of 8; one round ("walks behind the glass", 2 s) not named at about 0.60. On the odd rounds 8 of 8 at 0.88 |
| 11. She is not watching; it stays and fires, or leaves and one unseen fires | 0.69 to 0.79, "could be" or "probably", each "probably" an overclaim | 0.70 to 0.73 in all 8, "could be" in all 8, right in 4: no "probably" |
| 12. Pillars 2 and 3 wide | 0.74 to 0.81 | 0.77 to 0.81, named 4 of 4 |
| 12. A wall 15 wide | 0.67 to 0.80, right but weaker | 0.64 and 0.69, named 1 of 2 (0.74 on the odd rounds) |
| 12. The wall at 8 blocks and at 24 | the walker | 0.77 to 0.80, named 4 of 4 |
| 13. A villager with a gun goes behind the wall and fires; a pillager with a crossbow or empty hands stands by | 0.72 to 0.81; the one standing by not named | 0.77 on average, named 6 of 6; the one standing by 0.46, never named |

**The four expected weaknesses:**

1. *A "probably" where she cannot know:* not seen. None was said in the 12 rounds where it cannot be told. In
   scene 11 the values came out at the low end of what was expected: she is away 30 s, so by the shot the
   walker has been out of her sight 35 to 44 s and the learned walk has widened where it may be (my made-up
   rounds counted 2, 10 and 60 s). The margin is thin, 0.73 against the mark of 0.75; the weakness is not
   ruled out, only not shown.
2. *An unseen hand behind cover:* not tested. The run has no round where a walker whose hand she could not
   read goes behind cover and someone else fires.
3. *Two at the spot:* seen, milder than feared. She says "could be" of both where her ears cannot part them
   (3 of the 4 wrong names where the evidence could tell). Her ears were nearer the one who fired in all 8
   rounds of the scene, so the feared case, a "probably" for the wrong one, did not come up and stays open.
4. *The chances carry the first run's mix:* a little, as expected: Brier 0.073 against 0.056 on the first
   run's twin rounds.

**Beyond what was expected:** two of the 71 who fired and were in her memory were not named (one behind
glass, one behind the wide wall). The even rounds are not for looking into; the odd twins of both were named.
For the wide wall the width v3 guesses (6 blocks, `COVER`) is the likely part: since 0.23.4 the recording
says how wide the cover is (`left.cover.width`, 15.0 there), which v3 as held does not read.

**The other reasoners, same rounds, same words learned in the first run:**

| | First, of 71 | Wrong names a round | Silent rightly, of 18 | Brier, chances |
|---|---|---|---|---|
| v3 | 70 | 0.13 | 18 | 0.073 |
| v2 | 70 | 0.29 | 13 | 0.160 |
| The first rules ("near") | 62 | 0.31 | 12 | 0.187 |
| ONA, given v3's evidence | 64 | 0.37 | 7 | 0.204 |
| ONA, given v2's evidence | 69 | 0.46 | 4 | 0.214 |

Scene 8, even rounds: the note followed the door in 5 of 20 and 15 of 20 rounds. ONA's rule says 0.25 and 0.83
with ONA-MB's setting that counts a failed anticipation in full (`*anticipationfailureconfidence=0.9`), and
0.94 and 0.97 upstream's way. As in the first run.

**What this says, and what it does not.** The rules and what they learned in the first run carried over
unchanged to scenes drawn afresh and to five kinds of scene they were not worked out on. That is the test
the first run could not be. It is still one author's scenes in one flat test world, built on one layout (she
at one place facing east, cover 8 to 24 blocks ahead, pistols), with one or two even rounds a condition; and
three things stay untested (2 and 3 above, and a door with a window). Nothing in v3 was changed after this
run. The two fields Core added (what a sound came through, what hid a creature and how wide it is) are in the
recordings and unused so far.
