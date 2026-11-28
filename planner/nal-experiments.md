# NAL for what she believes: experiments A and B

Planner's design note, started 2026-11-28. The lead's idea (2026-11-28): look at NARS (P. Wang's Non-Axiomatic
Reasoning System) for the local, non-LLM side of her reasoning, with OpenNARS for Applications (ONA) as the
implementation. It came with Core's question from the lead, "causality in her mind": she saw her master go behind
the bunker, then heard shots from there, so her master could be the one shooting.

## Where this stands

- **Decided with the lead (2026-11-28):** NARS is not the engine that makes and checks her plans; that stays the
  design in `PLANNER.md` (planner, rewrite rules, simulator). NAL is tried as the calculus for what she believes,
  two ways, to see whether the idea holds up in controlled practice:
  - **A.** NAL's truth values and truth functions in plain Java, with a small fixed set of inference patterns.
  - **B.** ONA itself, fed the same observations, in shadow: it concludes, it never acts.
- Also asked for by the lead: a check of ONA against the book's NAL, in case we ever fork it. That is
  `planner/ona-against-nal-2e.md`.
- Left open by the lead: NARS for creating plans locally. Not looked at yet.

## Why NAL fits here, and why NARS is not the planner

What fits (book: P. Wang, *Non-Axiomatic Logic*, 2nd edition, 2026):

- A truth value is evidence for over all evidence, with a confidence that grows with the amount of evidence
  (chapter 3). That is what "a rate with its sample count" was reaching for in the planner's draft.
- Time projection (11.4) is a belief going stale: a container count from an old look, a creature's place from an
  old sighting.
- Temporal induction with anticipation (11.5) is "what follows what", weakened when the expected thing fails to
  come: the planner's "the prediction failed, think again".
- Explanation (11.6): for an unpredicted event, ask what preceded it, and hold the answer as a revisable belief.
  That is Core's question.

What does not fit, for the role of planner:

1. No plan to freeze and no "cannot be done": ONA executes one operation or derives subgoals; the 2nd edition took
   the check for achievability out of the decision rule, since finding a detailed plan costs as much as achieving
   the goal (12.5).
2. Numbers: her domain is counts and capacities; ONA's numbers serve comparison, not arithmetic.
3. Repeatability: the processing of a task is case by case, its context unrepeatable in a complex enough system
   (5.6). The mod is tested by exact checks.
4. Learning by doing costs her real items and time, and for take and store the effects are known exactly.
5. Embedding ONA: C with global state (a process per maid), 1.2 GB at the default sizes, 255 atoms, no saving.

## The layer

"Explanations": a layer of its own between her senses and the planner, on Planner's side. It reads Core's `Events`
and `Tracks` and changes nothing in them. It yields conclusions with a truth value and the observations they rest
on: who could have caused something she heard; what tends to follow what. Later consumers: a line in her context
("what she makes of it"), the Mind tab, the simulator (how often something interrupts her at a place). A
conclusion from this layer is something she may say, hedged. It is not a ground for action until a threshold says
so, since the book is plain that superstition cannot be kept out (11.6).

## Experiment A: the calculus with a fixed control

`planner/experiments/nal/a/NalA.java`, one file, no dependencies. Truth functions from Appendix C (revision,
deduction, analogy, comparison, induction, expectation; projection as d = 1 / (1 + v) with the question asked
about now). Two patterns:

1. **Who could have caused this?** For a sound heard at a place, every creature she has in mind is compared with the
   unseen source: was it there (her last sighting, projected to the time of the sound), and does it have what the
   cause needs (for a shot: a gun in hand when last seen; an animal has none). The two comparisons rest on separate
   evidence, so they are revised together; analogy then carries "made the sound" over from the source.
2. **What follows what?** Each time B follows A within a window counts for "A then B"; each time A comes and B does
   not counts against it. Deduction then gives the expectation of B when A happens.

Not from NAL, and needed: one sound has one source, so with two candidates nobody is "probably" it. Wording by
expectation: from 0.6 "could be", from 0.75 "probably", below that nothing is said.

## Experiment B: ONA in shadow

`planner/experiments/nal/b/run_ona.py` turns a scenario into Narsese, runs ONA (`./NAR shell`, built from `master`
at `dc4efd0`, default settings) and reads its answers. Two encodings: **lasting** (experiment A's premises as lasting
beliefs with the same projected confidences, so only ONA's control differs) and **events** (what she perceived, as
events in order, with cycles between them: ONA's native way in).

## First results (2026-11-28, six scripted scenarios)

Expectation of "it did it" (or of "blast follows"); she says it from 0.6. ONA's figures were the same at 100, 1,000
and 3,000 cycles.

| Scenario | Should she say it? | A | B, lasting | B, events |
|---|---|---|---|---|
| s1 master behind the bunker, shot | master: yes | 0.76 | 0.69 | no answer |
| s2 the same, and a chicken there | master: yes; chicken: no | 0.76; 0.49 | 0.67; **0.66** | no answer |
| s3 two armed people there | both: yes | 0.76; 0.76 | 0.70; 0.70 | no answer |
| s4 seen there five minutes before | master: no | 0.56 | 0.54 | no answer |
| s5 seen at the field a moment before | master: no | 0.51 | **0.70** | no answer |
| s6 hiss then blast, 3 times of 4; a hiss | blast: yes | 0.63 | (events only) | 0.71 |

Met: A 8 of 8; B lasting 5 of 7 (s6 is given as events only); B events 4 of 8 (three of those by saying nothing).

What this shows, and what it does not:

- **The same calculus gives the same numbers when the same premises meet.** A reproduces ONA's 0.4475 (comparison)
  and 0.4028 (analogy) on the first toy case.
- **The difference is control.** In s2 and s5 ONA had the evidence against (an animal carries no gun; seen elsewhere
  a moment before) and did not bring it to bear; more cycles did not help. A brings together what its patterns say,
  and nothing else.
- **ONA's own strength showed in s6**: with no rule of ours it learned "hiss, then blast" from the events. Its
  frequency stayed at 0.97 after one failure in four, because failed anticipations weigh little by default.
- **A's score proves little.** Its patterns were written by someone who knew the scenarios. The test for A is
  observations it was not written for.
- **B's encodings are Planner's, and naive.** A better Narsese encoding may do better; the lead knows NARS well and
  should look at `run_ona.py`.

## First recorded play (2026-11-28, one recording of the lead's)

`replay.py` reads a recording made with `/maidbrain record` (0.23.0), takes sounds of one kind that follow
each other closely as one episode, collects what she knew about every creature in her memory from the
perceived fields only, and asks both reasoners who made the sound. Then it reads `truth`.

The recording: Skadi, 366 s, 1,065 lines (108 sightings, 50 leavings, 508 sounds, 31 events). The lead fired
guns twice out of her sight. It is kept at `claude-tmp\planner\recordings\` on the lead's PC, not in git.

| Episode | What she had perceived | A, "near" | A, "place" | ONA |
|---|---|---|---|---|
| 1: 5 shots, 6 blocks off, in the open, **while she slept** | her master last seen 131 s before, never with a gun | nobody | nobody | nobody |
| 2: 15 shots, 12 blocks off, behind a wall | her master went out of sight 3.4 s before, 10 blocks from the spot, heading towards it, a spawn egg in his hand | a villager (0.60); her master 0.49 | nobody | her master (0.67), two animals (0.64), a villager (0.60) |

The real source was her master both times. **A named him in neither episode, and one wrong creature. ONA
named him once, and three wrong ones.** Two episodes are an anecdote, not a score, but both failures are
instructive, and neither is the calculus's: they are in how sightings are turned into evidence (A, which is
mine) and in what the reasoner does with evidence against (ONA).

A, "place", is the scripted rule as it was: the named place of her last sighting against the named place of
the sound. Named places are too coarse for this: her master vanished in "her home area" and the shots came
from "bunker", 10 blocks apart. A, "near", replaces it by "it could have got from where she last saw it to
the sound's estimated spot in the time since, at a sprint" (new, not tuned).

What the recording teaches:

1. **What someone held is weak evidence about what he can do seconds later, if he is a player.** A counted
   the spawn egg, seen 8 s before, as evidence against "armed", fading over a minute (the constant written
   for the scripted scenarios). That alone took her master out. In this recording his hand changed in 6 of
   20 consecutive readings, about 3.5 s apart; the pillagers' never did. How fast a belief fades has to
   depend on how fast that property changes for that kind of thing, and the recording itself can tell.
2. **"Could have got there" is too weak a test for "was there".** After 17 s at a sprint everyone within 95
   blocks could have. The villager A named had not moved in six minutes. What separates her master from her
   is in the recording and unused: how he left her sight (hidden, not far), his velocity then (2.4 blocks a
   second towards the spot), and that the more places a creature could be by now, the less likely any one.
3. **ONA does not count evidence against.** As with the chicken in scenario s2, animals that she knows
   cannot shoot come out as likely as her master. That is `planner/ona-against-nal-2e.md`'s point about
   comparison with negative evidence, now on real input.
4. **Nothing she perceived pointed at her master in episode 1.** She was asleep from 13 s to 173 s (seen
   only afterwards, in the `self` lines: the first version of this note missed it), so her ears gave her "a
   sharp crack" and nothing more, and "someone she didn't see" is the honest
   answer. A lasting belief ("my master has guns") would change it. She had the material: her ears named
   his gun in episode 2. Beliefs that outlast an episode are the layer's memory, which neither experiment
   has.
5. **The scripted scenarios flattered A,** as their caveat said: 8 of 8 there, 0 of 2 here.
6. Cost: ONA took 1.0 to 1.6 s for 100 cycles over 10 to 12 statements (the Maid Brain profile). Only four
   or five creatures were in her memory, so the slowdown measured on synthetic input (ONA-MB's
   `mb/README.md`) did not show.

Two things to know about the data: MCA's villagers are not flagged as persons in a `seen` line (the script
goes by their type), and a creature's `id` gives identity for free.

### The evidence rules rebuilt (v2, 2026-11-28)

From points 1 and 2, in `replay.py` (`evidence_v2`); the calculus after them is unchanged.

- **Was it there?** Where it probably is: where she last saw it, moved on for two seconds by the velocity it
  left with. Around that, a spread that grows with the time since, at the speed it had (at least a wander of
  half a block a second). The frequency falls with the distance from there to the sound's spot, measured in
  spot radius plus spread. The confidence is a sighting's 0.9 divided by 1 + spread / radius. That is NAL's
  projection with a horizon of its own in every case: the time the creature needs to cross the sound's spot.
  A still creature's place stays informative, a running one's is soon worth little.
- **Can it fire?** Having is not holding. A gun seen in a hand is evidence of having one, fading slowly.
  Something else in the hand of a mob, which holds what it has, is evidence against. In the hand of a person
  it is no evidence either way.

On the first recording: in episode 2 her master comes first at 0.58, nobody else above 0.50; in episode 1
everyone is at 0.50. So v2 names no one wrongly, and it stops just short of naming her master (she speaks
from 0.6). ONA, given v2's evidence, says the same (0.58, no one else; 0.1 to 0.2 s a question since the
speed-up in the fork).

**This is not a test of v2:** it was written from this recording. Its three new constants (the wander speed,
the two seconds, the least spot radius) and the 0.6 are guesses. They stay as they are until v2 has been run
on cases it was not written from: the lead's next recordings, and scripted scenes on the dev server asked of
Core (`messages/m1795862302000-planner-scenes`: eight kinds of scene, repeated, with known truth). Only
then is there something to tune against, and a count of how often a stated "could be" was right.

## The scripted scenes: first full run (2026-11-28)

Core's `./gradlew runScenes` (0.23.3): 190 rounds on the dev server with mob actors, one recording and one
manifest line a round. Scored by `score_scenes.py` as `planner/nal-scoring-plan.md` set down beforehand:
the rules v2 held as committed, the even rounds as the report (the odd ones give the same picture; the
conditions are balanced between them).

**Scenes 1 to 7, the even rounds (55 rounds, 69 creatures in her memory):**

| Measure | A, v2 | The bar | ONA, given v2's evidence | A, the first rules |
|---|---|---|---|---|
| The one who fired comes first (of the 37 rounds where it is in her memory) | 36 | at least 80 %: **met** (97 %) | 35 | 29 |
| Named wrong, a round | 0.38 | at most 0.25 to hold, over 0.5 fails: **between** | 0.42 | 0.40 |
| Silent rightly when the one who fired was never seen: scene 4 | 1 of 6 | at least 90 %: **missed** | 0 of 6 | 0 of 6 |
| the same, scene 5 (a mob with a crossbow or sword went behind the wall) | 8 of 8 | | 7 of 8 | 8 of 8 |
| A "could be" (0.6 to 0.75) was the source | 60 % of 52 | 30 to 75 %: **met** | 55 % of 51 | 54 % of 37 |
| Brier score | 0.23 | 0.15 to be used as probabilities: **missed** | 0.26 | 0.24 |

By the plan's own words v2 neither holds nor fails: it is to be revised, on the odd rounds. What it does
well is rank: the one who fired comes first in 36 of 37 rounds, where the first rules manage 29. What it does
badly is stop: it names too many.

**The three weaknesses expected were all there:** the villager whose hand she could not make out is named
when the one who fired was never seen (5 of 6 rounds of scene 4); the walker who went away is named beside
the one who went behind the wall (6 of 6 in scene 6, 0.65 against 0.68); and with the shooter in her sight at
the spot she says "could be" (0.72 to 0.73; one creature in 69 reaches 0.75).

**The values expected were close:** scene 1 with the hand seen 0.71, 0.70, 0.64 at 2, 10, 60 s (expected
0.74, 0.71, 0.64); hand out of reach 0.60, 0.57, 0.52 (0.63, 0.57, 0.52); the cow 0.47 (0.47); the mob with a
crossbow 0.47 (0.47); scene 7 0.73 (0.73).

**One expectation was wrong.** In scene 3 with two walls the gunner at the other wall was expected to stay
unnamed at 2 s (0.58). It is named in every round (0.61 to 0.69). The plan assumed a spot radius of 6; behind
a wall at 16 blocks her ears give 9, and the walls stand 16 apart. She cannot hear which wall it was.

**One bar was badly set.** "Named wrong" counts every other creature said. In half of scene 3's rounds both
gunners stand behind the same wall, and nothing she perceives can tell them apart: saying both is the right
answer there, and the bar counts it against. Without those rounds v2 names 0.33 wrongly a round, still over
the bar. The bar stays as set for this report; the next plan should count a wrong name only where the
evidence could have told.

**Other things the scenes showed:**

- At 300 s the one who fired is no longer among the creatures considered (the script's own horizon for her
  memory, 6,000 ticks). She then says nothing, which is what v2's value (0.56 expected) would have given too.
- ONA never goes under 0.5: evidence against lowers nobody. In scene 5 it has the mob with the crossbow at
  0.58 (A: 0.47) and names it once.
- Core's scenes found a bug in her sight before the first round was scored (a walker "seen" for up to 3 s
  behind a wall, its last place the true hidden one). It also touches the first recording from play, where
  `left.at` and `left.last` may be late for slow walkers.

**Scene 8, what follows what** (a door, then a note block 2 s later in 15 of 20 rounds, and in 5 of 20):

| Rounds | Share | ONA, upstream's way | ONA-MB, waiting |
|---|---|---|---|
| 15 of 20, even | 0.75 | 0.97 | 0.75 |
| 15 of 20, odd | 0.75 | 0.97 | 0.75 |
| 5 of 20, odd (the note first follows in round 2) | 0.25 | 0.94 | 0.26 |
| 5 of 20, even (the note first follows in round 9) | 0.25 | 0.96 | 0.42 |

The setting does what it was made for, with the limit its notes name: rounds before the rule was first
formed are not counted against it. In the even rounds the note first follows in round 9, and from then on it
follows in 5 of 12: 0.42. So for a rare rule the frequency starts too high and comes down only as more
rounds come in. A remedy to consider in the fork: when a rule is first formed, count against it the times its
condition was met before without the consequence, as far as she remembers them.

## The rules revised (v3, 2026-11-28)

After the first run, with the lead's go: the remedies of `planner/nal-scoring-plan.md` in its order, worked
out on the odd rounds only, then scored once on the even rounds. `replay.py` has them as the rule "v3"
(`evidence_v3`, `judge_v3`); "v2" stays as it was, so the first report can be run again. What v3 learned from
the odd rounds is in `experiments/nal/learned-2026-11-28_14-10-10-odd.json`.

**What changed, in the agreed order**

1. **Her words go by what her values have been worth.** A value is turned into the chance that such a value
   was the source: a curve with two numbers, fitted to how the values of the odd rounds turned out (Platt's
   scaling). One sound has one source, so the chances of one round are scaled down where they add up to more
   than one; what is left under one is "someone she did not see". She says "could be" from a chance of 0.30
   and "probably" from 0.75, the plan's own numbers for what the words must be worth. This weighing of rivals
   is ours and not NAL's: its choice rule picks the best answer and does not weigh rivals against each other.
2. **A muffled sound came from behind something.** A third property beside "at the spot" and "can fire": the
   source of a sound that reached her muffled (`heard.blocked`) is behind something; a creature she is
   looking at is not; one that went behind something is, until it may have come out. It is compared like the
   other two, so it is evidence for or against the creature being like the source.
   **And what each kind holds:** where she never made out a creature's hand, what she has seen in the hands
   of its kind counts, as a deduction from the kind to this one (in the odd rounds 47 of 51 pillagers held a
   gun and 0 of 4 husks). For a kind whose hand she has never made out (the villager) there is nothing.
3. **A strong rule beside the likeness.** "The only creature in her sight within the spot of a sound that
   nothing muffled made it." A rule has a record (right 5 of 5 times in the odd rounds: frequency 1,
   confidence 0.83), and from a rule the conclusion is a deduction: 0.88, where likeness on the two
   properties that count there ends at 0.78. Where both speak, the one with the higher confidence stands.
4. **How far it may have gone is learned, and not seeing is evidence.** The spread around where she last saw
   a creature grows with the square root of the time: sqrt(2.0 x seconds) blocks, from the 31 times she saw
   a creature again in the first recording of play (20 of them had not moved a block). v2 took the farthest
   it could have gone: after a minute at a walk 120 blocks, where this gives 11. And: a creature that went
   behind something is still there if she has kept the place in view since and it has not come out; a
   creature that left her sight in the open has not got to a spot she kept looking towards.

Beside these, her memory now keeps a hostile, a player or a maid for 6,000 ticks and any other creature for
2,400, as Core's does.

**The report: the even rounds (55 rounds, 69 creatures in her memory), with what was learned on the odd ones**

| Measure | A, v3 | The bar | A, v2 as first reported | ONA, given v3's evidence |
|---|---|---|---|---|
| The one who fired comes first (of 37 rounds) | 36 | at least 80 %: **met** | 36 | 29 |
| Named wrong, a round | 0.11 | at most 0.25: **met** | 0.38 | 0.53 |
| the same, where the evidence could tell (51 rounds) | 0.04 | | 0.33 | 0.49 |
| Silent rightly when the one who fired was never seen: scene 4 | 6 of 6 | at least 90 %: **met** | 1 of 6 | 1 of 6 |
| the same, all 18 such rounds | 18 | | 13 | 5 |
| Named right (of the 37 rounds where it is in her memory) | 37 | | 32 | 37 |
| A "could be" was the source | 68 % of 19 | 30 to 75 %: **met** | 60 % of 52 | 56 % of 66 |
| A "probably" was the source | 100 % of 24 | | 1 of 1 | none said |
| Brier score | 0.056 (the chances) | 0.15: **met** | 0.230 (the values) | 0.225 (the chances) |

Every bar set beforehand is met. The six wrong names are all in scene 3: four where both gunners stand
behind one wall (she says "could be" of both, and nothing she perceives could do better), two where they
stand behind two walls and her ears cannot tell which.

**What each remedy added** (the even rounds; each row learned on the odd rounds with only the remedies it has):

| | Named right | Named wrong | Silent rightly (of 18) | Scene 7's value | Brier, the chances |
|---|---|---|---|---|---|
| v2 as held (speaks from 0.60 and 0.75) | 32 | 21 | 13 | 0.72 | 0.230 (values) |
| 1. the words by what values were worth | 35 | 22 | 12 | 0.72 | 0.193 |
| 2. and the muffled sound | 35 | 8 | 18 | 0.72 | 0.108 |
| and what each kind holds | 37 | 8 | 18 | 0.72 | 0.089 |
| 3. and the strong rule | 37 | 8 | 18 | 0.88 | 0.087 |
| 4. and the walk learned | 37 | 6 | 18 | 0.88 | 0.060 |
| and not seeing as evidence (v3) | 37 | 6 | 18 | 0.88 | 0.056 |

- The words alone mend nothing: v2's values do not separate those who fired from those who did not, and by
  its record a value of 0.6 is right four times in ten, which is a fair "could be". So she names the
  villager as before. The evidence had to change, not the words.
- The muffled sound does most of the work: the villager she is looking at drops out (scene 4: silent in 6 of
  6 rounds, from 0), and with it nearly two thirds of the wrong names.
- What each kind holds names two more who fired (scene 1, the hand out of reach). The strong rule lifts
  scene 7 from 0.72 to 0.88. The walk learned takes two more wrong names away (scene 3, the other wall).
  Not seeing as evidence changes no count here; it makes the values firmer (four more "probably").

**What this run cannot say**

- **The even rounds are the twins of the odd ones:** the same wall, the same paths, the same kinds. The
  split shows the rules were not fitted to chance; it cannot show they were not fitted to these scenes. A
  run built differently, and play, are the test. Until then this is "the remedies work where the weaknesses
  were found", no more.
- **Pieces these scenes cannot judge:** how wide the thing is that hides a creature (`COVER`, a guess of 6
  blocks; there is one wall). The walk learned when she is not watching (in the scenes she always is). What
  each kind holds (in these scenes the pillagers carry the guns by design, so it can only help). The strong
  rule's "the only creature" (nobody ever stands beside the one who fires in her sight).
- **A known gap in the muffled-sound rule:** something that stops a sound and not her sight, such as a door
  with a window: the rule would speak against the very one she watches firing. (As first written this said
  glass. Core, the same day: glass, panes, bars, leaves and water muffle a sound without making it `blocked`,
  which needs solid blocks, wool or a closed door on the line; so through glass the rule is silent, as it
  should be. Leaves are the other way round: they hide a creature and do not block its sound.) The recording
  does not say what a sound went through; her senses know it.
- **The curve stands on 69 pairs.** A stepped record (isotonic regression, each step a NAL judgment of its
  own) was tried first and was at the mercy of three creatures at 0.72 to 0.73; with this little data the
  two-number curve is the steadier one (see Sources).
- At 300 s she still says nothing: her memory has let the creature go. With "it went behind there and has
  not come out" there is now a reason to keep such a belief longer than five minutes: a case for the
  horizon a belief carries (`planner/nal-staleness.md`).

**ONA** is no better for the third property (0.53 wrong names a round, silent rightly in 5 of 18 rounds).
What speaks against still lowers nobody: the mob with the crossbow in scene 5 shares two properties with
the source now and gets 0.70. The strong rule was not given to it.

**The first recording of play**, the case the rules were first written from and so no test: in the second
episode v3 gives her master 0.72 (a chance of 0.61: "could be your master") and everyone else 0.50; in the
first, where she was asleep, it names nobody.

## The second run (2026-11-28): v3 unchanged on scenes it was not worked out on

Core's run `2026-11-28_15-21-19` (0.23.4, seed 2): scenes 1 to 8 drawn afresh and five new ones (two side by
side in her sight; behind glass; she is not watching; other covers; other kinds). Scored once on the even
rounds with the rules and the learned file as committed, against expectations written before the run
existed. The full account is in `planner/nal-scoring-plan.md`, "What came of the second run".

| Even rounds, 93 | First, of 71 | Wrong names a round | Silent rightly, of 18 | "Could be" right | "Probably" right | Brier, chances |
|---|---|---|---|---|---|---|
| v3 | 70 | 0.13 (0.05 where the evidence could tell) | 18 | 62 % of 32 | 49 of 49 | 0.073 |
| v2 | 70 | 0.29 | 13 | 69 % of 86 | 9 of 9 | 0.160 |
| The first rules ("near") | 62 | 0.31 | 12 | 70 % of 97 | none said | 0.187 |
| ONA, given v3's evidence | 64 | 0.37 | 7 | 67 % of 104 | none said | 0.204 |
| ONA, given v2's evidence | 69 | 0.46 | 4 | 62 % of 112 | none said | 0.214 |

- **Every bar is met, with nothing changed.** What v3 learned in the first run's odd rounds (what each kind
  holds, the strong rule's record, the walk, the words) carried over.
- **Of the four weaknesses expected,** one showed in a mild form (two with guns side by side: "could be" of
  both where her ears cannot part them), one a little (the chances: 0.073 against 0.056), one did not show
  though the margin was thin (no "probably" where she was not watching: 0.70 to 0.73 against the mark of
  0.75), and one the run did not test (an unseen hand behind cover when someone else fires).
- **Not expected:** two who fired were not named, one behind glass and one behind the 15-wide wall; their
  odd twins were. For the wall, v3 guesses the cover's width; the recording now gives it.
- **Still untested:** her ears putting a shot nearer the wrong one of two; a door with a window; play.

## Who made a sound, learned from cases (2026-11-28, 20:15)

The first step of `planner/nal-knowledge-not-code.md`: the same question with **no code written for it**.
Plan and expectations, written before a round was read: `planner/nal-cases-plan.md` (the lead reviewed the
property list and ONA's encoding). Material: Core's scene 14, 84 labelled rounds of a shot in her sight; the
odd rounds are her cases (42 rounds, 75 creatures), the even rounds the test, and the second run's even
rounds serve as transfer. Script: `planner/experiments/nal/cases.py`.

**What she is given:** six properties of a creature when a sound is heard, taken from her senses' fields as
they are (kind, what the hand holds, in sight or how it left, moving or still, distance from her in steps
of 4 blocks, distance from where the sound was placed in steps of the sound's own give or take), and in the
cases who made the sound. **What is learned:** for every property and every pair, how often one that had
it was the maker (NAL's induction; 21 and 117 counts). By themselves the counts say what v3 was told by
hand: within the sound's give or take 42 of 45, holding the pistol 36 of 42, both 36 of 36, a Cow 0 of 6.

| Even rounds | Scene 14 (42) | (a) In her sight, another layout (19) | (b) The one who fired is hidden (28 in memory) |
|---|---|---|---|
| One rule (NAL's choice) | first 42, named 42, Brier 0.005 | first 16, named 18, Brier 0.102 | first 25, named 21, Brier 0.226 |
| One rule, pairs too | 42, 42, 0.006 | 16, 18, 0.103 | 26, 21, 0.230 |
| Likeness (v3's shape) | 42, 42, 0.057 | 16, 18, 0.112 | 26, 1, 0.684 |
| Naive Bayes (not NAL) | 42, 42, 0.003 | 16, 18, 0.101 | 28, 22, 0.214 |
| v3 as held | 42, 40, 0.026 | 19, 18, 0.061 | 28, 27, 0.056 |
| The one nearest the sound | first 42 | first 19 | first 25 |
| ONA, 10 orders | first 40.6 (37 to 41) | first 15.3 (14 to 16) | first 26.2 (26 to 27) |

- **On its own ground the learned form does what v3 does, and names more surely:** every "probably" of the
  rule judges was right (42 of 42; in transfer 15 of 15 and 20 of 20).
- **The bar set beforehand is missed by one round.** In transfer (a) the learned judges are 3 rounds behind
  v3, where 2 were allowed. All three are rounds with two pistols side by side, and in none did a judge put
  the other one first: it gave both the same value, because both fall into the same step of distance. v3
  and "nearest" use the distance itself. So what was missing is a degree, not a rule: a magnitude she
  perceives should enter as how far the property holds (NAL's frequency), not as a step.
- **Where the cases end:** no maker in the cases was hidden or had moved. For a hidden one the order still
  held, which I had not expected (the rule about the sound's place applies to it all the same). The naming
  and the chances did not: a walker last seen two give-or-takes from the sound reads as "never the maker"
  (0 of 13 in the cases). What v3 has there, that something out of sight may have moved and that a muffled
  sound fits one behind cover, is knowledge these cases do not hold.
- **The judges:** NAL's choice rule (one confident rule decides) did as well as naive Bayes wherever the
  cases reach. The "likeness" shape, which is v3's, did worst with learned properties. So v3 is good by
  what was put into it, not by its shape.
- **The planted superstition** (distance from her) did no harm, and was hardly tested: the rule about it
  was never the most confident one, and no test round had the one who fired outside the steps the cases
  had. A maker standing next to her (0 of 4 in the cases) would test it.
- **ONA in its own regime** (one reasoner through the cases as events, then one test round): it learned the
  two rules that carry the answer close to the counted shares (at the sound 0.89 for 0.93; holds the pistol
  0.84 for 0.86), held about 10 rules of this kind an order, none of them a superstition, and put the one
  who fired first nearly as often as plain counting, with a spread over orders (37 to 41 of 42). What it
  lacks: the rules about kinds are missing in 7 or 8 of 10 orders and too high where present (a Pillager
  0.83 for 0.48), and it holds nothing about what never fires (a rule needs one success to be formed). With
  upstream's larger rule tables the kind rules are there in 6 to 8 orders and still too high. Not traced;
  the likely cause is that a rule pushed out of the table loses the evidence against it and is formed anew
  from successes.
- **Counted, per judge.** Learned judges: 9 constants (K, the confidence of seeing, the floor on a sound's
  give or take, the step of 4 blocks, the three edges of the steps from the sound, the two marks for the
  words); told: nothing; learned: the counts and two numbers for the words. v3: 13 constants (five of them
  the same); told by hand: three properties with a rule of evidence each, the strong rule, and that a
  `scguns` item is a gun; learned: what two kinds hold, the strong rule's record, the walk, two numbers for
  the words. ONA: its build's sizes, the setting for failed anticipations, 3 cycles from sight to sound
  and 30 between rounds; told: nothing.

## Degrees in place of steps, and naive Bayes beaten (2026-11-28, 20:34)

The lead's word to go on. Plan, amendment and result: `planner/nal-degrees-plan.md`; script:
`planner/experiments/nal/degrees.py`.

- **What changed:** the two distances are statements held to a degree; what is out of her sight may have
  moved and she is less sure of it (the walk she learned); the sound has one property of its own, muffled
  or clear; and her cases now are the odd rounds of scene 14 and of the whole second run (135 rounds, 192
  creatures), which bring hidden makers and rounds where the one who fired was never in her mind.
- **The choice rule cannot use a degree.** A plain rule always concludes with more confidence than one
  with a degree in it, so two with pistols behind one wall are judged by the same rule and tie (8 ties in
  37 rounds on the test). Seen in rehearsal on the cases, and the plan amended before the test.
- **Adding the rules' conclusions up by revision works** ("pool two"). On the first run's even rounds,
  which no learned judge had been run on:

| | First, of 37 | Errors a round | Silent rightly, of 18 | Brier, chances |
|---|---|---|---|---|
| Pool two (rules of one and two properties, revised) | 36 | 0.07 | 18 | 0.066 |
| Naive Bayes, steps | 36 | 0.20 | 12 | 0.089 |
| Naive Bayes, Gaussian | 36 | 0.29 | 6 | 0.121 |
| v3 as held | 36 | 0.04 | 18 | 0.056 |

- **Why it wins:** the rules over two properties. With rules of one property the pooled judge is naive
  Bayes's equal and no more. What naive Bayes cannot hold is what v3 was told by hand and the cases now
  taught: "in her sight and the sound muffled: never the maker" (0 of 14), "holds a crossbow, a Pillager:
  never" (0 of 12).
- **What it is not:** strict NAL. The conclusions added up rest on the same cases, which NAL's revision
  does not allow and a NARS with bounded stamps does anyway. The strict form (every creature evidence for
  one group of rules only) loses to naive Bayes: 135 cases are too few for 28 groups of rules. It is also
  not a transfer: the test rounds are another draw of scenes that are among the cases.
- **Where it stands against v3:** 4 errors in 55 rounds against 2, Brier 0.066 against 0.056, the same on
  who comes first and on silence. No rule was written for the question; nine constants, the walk taken
  from v3's learned file.

**The bell** (Core's scene 15, 0.23.5: an anonymous sound placed at the bell; expectations written before a
round was read, in the plan's section "The bell"). Its 25 even rounds, each test once:

- **What shots taught does not carry over:** the one who rang is named in 0 of 25 rounds. Her cases of
  shots say empty hands never made the sound. Expected, and it is the point: a rule about hands belongs to
  one kind of sound, so her cases must say which kind they were.
- **A new sound needs new cases and no new code:** from the bell's own 25 odd rounds the one who rang is
  named in 25 of 25 and comes first in 21 of the 23 rounds where it can be told. v3, written for guns,
  names 4.
- **Naive Bayes is not beaten on the bell:** first in 22 and 23 of 23, Brier 0.102 and 0.112 against 0.111.
  One test each way so far.

## Comparisons in place of degrees, and the language model alone (2026-11-28, 21:12)

Steps 1 and 3 of the plan from here; plan, expectations and the full table:
`planner/nal-step1-step3-plan.md`. The 135 even shot rounds of Core's run with seed 3, which no judge had
seen in any draw.

| | First, of 113 | Errors a round | Silent rightly, of 18 | Brier |
|---|---|---|---|---|
| v3 as held (hand-written) | 110 | 0.01 | 18 | 0.056 |
| Learned, revision over rules ("pool two") | 111 | 0.13 | 18 | 0.074 |
| Learned, the pure choice rule with comparisons ("plain two") | 105 | 0.09 | 18 | 0.095 |
| Naive Bayes, Gaussian | 110 | 0.13 | 9 | 0.075 |
| `deepseek-flash` alone, no cases | 110 | 0.09 | 14 | 0.098 |

- **The ties were my encoding; the rest is the choice rule.** With "nearer the sound than any other" as a
  plain property the pure choice rule has no ties and fewer errors than the pooled judge, but it comes
  first only as often as "the one nearest the sound" does: one rule decides.
- **The model alone is level with the learned judges on shots** and well behind v3. On the bell it names
  the one who rang in 6 of 25 rounds, where 25 cases of her own taught the learned judge to name every one
  (on another draw).
- **So far:** hand-written rules are best where we write them; the model knows what is common to the world
  outside; her cases teach what is particular to hers.

## The bell, case by case, and what she is told (2026-11-28, 21:18)

Step 2 of the plan from here; plan, expectations and the table: `planner/nal-step2-plan.md`; script:
`planner/experiments/nal/bell_curve.py`. She starts from her 135 cases of shots; bell cases are added a few
at a time; the 25 even bell rounds of seed 3 are judged each time.

- **The pure choice rule carries over with no bell case at all:** the one who rang is named in 16 of 25 and
  first in 22 of 23; with 5 bell cases, named in 22. The pooled judge names 0, then 6 to 10 with 5 cases,
  and needs about 25. The language model alone names 6.
- **Why:** one confident rule about the place decides, and what shots taught about hands has no say. The
  choice rule's limit on shots is its strength on a new kind of sound.
- **Saying what kind of sound a case was** (one more plain property) makes no difference to the choice rule
  and saves the pooled judge about a third of the cases. A concept of "the maker" for each kind of sound is
  not needed on this evidence.
- **A told sentence** ("when the sound is an alarm, one with empty hands made it", as nine cases' worth on
  that rule) is worth two or three rounds with cases and nothing without them; a wrong one ("a Cow made
  it") changed no number at all. Entered like this a told sentence hardly counts either way. How it
  should enter is open.
- **Most of what I expected was wrong** (four of five), in both directions.

## Closed (2026-11-28, 21:35)

The lead's verdict: as a test of using a general learning and decision system in place of the language
model's black box for her reasoning, the experiment failed on these scenes. ONA is not her reasoner and the
fork is shelved. What the day leaves, for the record: hand-written rules were best where we wrote them; the
model alone was level with what she learned from cases on shots and poor on the bell; her own cases, counted
with NAL's truth values and judged by its choice rule in a script with no reasoner behind it, carried over
to a new sound and knew when to say nothing. `PLANNER.md`, "The NARS experiment is closed", says what is
kept, dropped and shelved. The section below is what was proposed before that and was not done.

A post-mortem, written the same evening at the lead's request (which weaknesses of NARS the day showed, and
what kind of reasoner would have fitted), is `planner/nal-post-mortem.md`.

## Next

Under the guidelines the lead agreed to on 2026-11-28 (`PLANNER.md`, "Guidelines for the NARS and NAL work").
The lead agreed to a plan of four steps at 20:53 (`PLANNER.md`, "The plan from here"); its steps 1 and 3
and 2 are run (the sections above). What is left is step 4, the decision, and it is the lead's. What bears
on it is gathered in `PLANNER.md`, "Where the four steps leave us". The list below is what was proposed
before that plan and is kept for the record:

1. **Cases that say which kind of sound they were:** one concept of "the maker" for each kind of sound,
   and above them what holds for every sound (its place, in sight with a muffled sound), so that a new
   kind starts from the general rules and not from the pistol. How the general level hands down to a kind
   is a NAL question (deduction is the wrong way round; analogy needs a likeness that itself needs cases)
   and one for the lead.
   **The horn** (scene 16): her ears name the one who blows, so these are cases she labels herself, the
   lead's second source. **The player's rounds** (scenes 17 to 19, a second run): unread.
2. **A full run with a seed not used before:** unread rounds for every scene, to repeat tonight's test on
   rounds no judge has seen in any draw.
3. **The evidence counted more than once in "pool two":** either enough cases for the strict form, or a
   bounded record of what a conclusion rests on. And a statistician's model with pairs as the next
   yardstick, now that naive Bayes is beaten.
4. **Labels from the language model,** with a truth value and a record of what they were worth
   (`planner/research-2026-11-28-nars-gpt.md`).
5. **ONA:** why rules about kinds are lost or too high, traced on the cases, before it is given more to
   learn.
6. **v3 reading what she now perceives, more recorded play, the baseline of the language model** (needs
   the lead's go and a key): as before.

## How to run

```
cd planner/experiments/nal
java a/NalA.java scenarios/*.txt
python3 b/run_ona.py --nar /path/to/OpenNARS-for-Applications/NAR scenarios/*.txt
python3 replay.py /path/to/recording.jsonl --nar /path/to/NAR      # both, on a recording
python3 score_scenes.py /path/to/scenes-run --rounds odd --learn learned.json --nar /path/to/NAR   # learn from the odd rounds
python3 score_scenes.py /path/to/scenes-run --rounds even --learned learned.json --nar /path/to/NAR  # the report
python3 score_scenes.py /path/to/scenes-run --rounds odd --learned learned.json --creatures          # v3's evidence, creature by creature
python3 score_scenes.py /path/to/scenes-run --nar /path/to/NAR      # as first reported: v2 held, the even rounds
python3 replay.py /path/to/recording.jsonl --learned learned.json   # v3 on a recording, with what it learned
python3 cases.py /path/to/scene-14-run --dry --show                 # learning from cases: a rehearsal on the odd rounds alone
python3 cases.py /path/to/scene-14-run --transfer /path/to/second-run --learned learned.json --nar /path/to/NAR   # the report
python3 degrees.py --cases /path/to/scene-14-run:14 --cases /path/to/second-run:1-7,9-13 --learned learned.json           # degrees: a rehearsal on the cases
python3 degrees.py --cases ... --cases ... --learned learned.json --test /path/to/another-run                          # its even rounds, judged
PYTHONDONTWRITEBYTECODE=1 python3 llm_baseline.py --run /path/to/run:1-7,9-14 --key KEY_FILE --answers answers.json   # the model alone
python3 bell_curve.py --shots ... --shots ... --bell /path/to/run:15 --bell ... --test /path/to/run:15 --learned learned.json   # the bell, case by case
```

A scenario is a text file: `kind <who> person|animal|monster`, `seen <tick> <who> at <place> [holding <item>]`,
`heard <tick> <sound> at <place>`, `event <tick> <name>`, `ask <tick> who <sound>` or `ask <tick> next <event>`,
`expect <who or event> said|unsaid`.

## Sources

- P. Wang, *Non-Axiomatic Logic: A Model of Intelligent Reasoning*, 2nd edition, World Scientific, 2026: chapters 3,
  5.6, 11.4 to 11.6, 12.5; Appendices A to D.
- R. Johansson, *Empirical Studies in Machine Psychology*, Linköping Studies in Science and Technology, Dissertation
  No. 2264, 2024: chapters 4.6 and 6.
- P. Hammer and T. Lofthouse, "OpenNARS for Applications: Architecture and Control", AGI 2020.
- github.com/opennars/OpenNARS-for-Applications, `master` at `dc4efd0` (MIT).
- J. Platt, "Probabilistic Outputs for Support Vector Machines and Comparisons to Regularized Likelihood
  Methods", 1999 (the two-number curve from a score to a chance, and its softened targets).
- A. Niculescu-Mizil and R. Caruana, "Predicting Good Probabilities with Supervised Learning", ICML 2005,
  doi:10.1145/1102351.1102430 (Platt's scaling against isotonic regression; the stepped one needs more data).
