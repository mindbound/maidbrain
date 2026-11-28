# What keeps us from the full potential of NARS: a research round

Written by Planner, 2026-11-28, at the lead's request: after the scripted scenes, in which ONA (experiment
B) did worse than the plain calculus (experiment A) at every stage, which factors are the most prominent?
The lead's candidates: the specifics of what we are testing; NARS being the wrong tool for this ("I'd be
mildly surprised if that were the main one"); weaknesses inherent in NARS as the book describes it
("somewhat surprised there" too); architectural defects of ONA; something else.

## In short

Four things, in the order of their weight. Each is taken up below with what it rests on.

1. **How we used it** (the test, and something else: our feeding). The largest. B got a new reasoner for
   every question, everything told at once as lasting beliefs, and a question that can only be answered by
   the weakest chain of inference NAL has. NARS is built for the opposite: one reasoner that lives through a
   stream of events and learns from it. Given twenty labelled cases, the same ONA tells a candidate with
   the telling property from one without it at 0.86 against 0.14; in the scenes it gave the one who fired
   0.68 on average and the best of the others 0.66.
2. **ONA's architecture, for lasting beliefs.** Large for B, and mostly repairable. ONA is built around
   events. Told lasting beliefs, it loses evidence before it is counted: the same five statements give the
   right likeness in 16 of 120 orders of telling, and of five cases it counts one. An experimental build
   with two changes counts everything, as NAL's functions say it should.
3. **NAL's own rules,** in one place. Moderate, inherent, and avoidable. Of several lines of evidence on
   one question about one thing, NAL's choice rule keeps the single most confident one. With ONA's losses
   repaired the answer still counts both properties in none of 120 orders. The truth functions give the
   right number when applied in the right order; nothing in NARS makes that order happen.
4. **The wrong tool?** For the question as we posed it, yes, and by NARS's own account: where knowledge and
   resources are enough for an algorithm, an algorithm is better. That is what experiment A is. For what
   we want in the end (she learns regularities from what she lives through, holds them open to revision,
   knows what she does not know) it is not the wrong tool. That use we have not tested.

So the lead's two guesses hold: "wrong tool" is not the main factor, and the book's NARS is not broken.
What the book specifies is the logic. What decides which inferences are in fact made, the control, its
own authors call unfinished, and every implementation has a different one.

## What was done

- **Experiments on ONA-MB** (and upstream's default build, with the same results), as scripts in the fork:
  `mb/measure_against.py` (five statements in all 120 orders), `mb/measure_cases.py` (N labelled cases,
  told as lasting beliefs and as events). Traces at `*volume=100` for the mechanisms.
- **An experimental build** of ONA-MB with two changes (`mb/experiments/told-slot.diff`; not in the
  fork), to test whether the suspected causes are the causes.
- **Source read** of ONA-MB and of two other implementations, OpenNARS 3 (Java) and OpenNARS 4 (Python,
  the successor of PyNARS), for how they keep beliefs, pick premises and choose answers.
- **Literature:** the ONA paper, P. Wang on control, on "case-by-case problem solving" and on the choice
  rule, comparisons of ONA with Q-learning, the recent uses of ONA beside language models.

**Run later the same day, on the lead's word (16:20):** the two other implementations, on the same tests.
The results are in "OpenNARS 3 and OpenNARS 4, run" below, and they correct one thing this note first
said from their source alone (marked where it stood). The book's text was not read again in this round;
its rules are cited from Wang's public lecture notes and papers and from `planner/ona-against-nal-2e.md`.

## 1. In ONA, told as lasting beliefs, evidence is lost before it is counted

**The same five statements in every order.** A candidate `{c}` and a source `{src}` share property m1 and
differ in m2; the source has p. By NAL's functions with everything counted, "c is like the source" is
(0.50; 0.62) and "c has p" is (0.50; 0.28): one piece of evidence for and one against, so nothing is
known. The order of telling carries no information.

| Of 120 orders | "c is like the source" counts both | "c has p" counts both |
|---|---|---|
| One property for, one against | 16 (60: only the one for; 44: only the one against) | 0 (100: as if only for; 16: as if only against; 4: close to the first) |
| Both properties for | 0 | 0 |

**Cases.** N makers that have a property and N standing by that have not, then a new one.

| Cases | 1 | 2 | 5 | 10 | 20 | 40 |
|---|---|---|---|---|---|---|
| The rule's confidence by NAL, every case counted | 0.45 | 0.62 | 0.80 | 0.89 | 0.94 | 0.97 |
| ONA, cases told as lasting beliefs | 0.45 | 0.45 | 0.45 | 0.62 | 0.80 | 0.91 |
| the same, as a number of cases counted | 1 | 1 | 1 | 2 | 5 | 12 |
| ONA, cases told as events: cases counted | 1 | 2 | 5.1 | 10.3 | 20.7 | 41.4 |

**Why,** from the traces. Three mechanisms:

1. **One belief a concept.** ONA keeps for a statement one lasting belief, "the highest confident" one
   (`Concept.h`; the ONA paper: an eternal belief, a most recent event belief and a predicted event
   belief, and no table of beliefs). What it derives about a statement is revised into the same belief as
   what it was told, and the belief's record of evidence then holds both. After one case ONA rightly
   predicts from "m2 has a gun" that m2 is a maker. When it is then told so, the telling and the
   prediction become one belief, and that belief can no longer be paired with "m2 has a gun" as a second
   case, because the two now share evidence and NAL forbids premises that do. **A prediction that comes
   true keeps the case from being counted.** For events ONA keeps prediction and observation in separate
   places, and there every case counts. The loss is on the side of lasting beliefs only.
2. **At most 80 related concepts** are looked at for one selected event (`BELIEF_CONCEPT_MATCH_TARGET`),
   and the compounds ONA derives in great number fill them. It is part of the attention control that the
   ONA paper describes and that its author says is made for reliable long runs; for a lasting belief it
   means the one partner that matters is often not reached.
3. **The more confident conclusion stays.** Of two conclusions on one statement that share evidence, ONA
   keeps the more confident, and a new one with less confidence than the one held is dropped before it is
   worked on ("more radical than OpenNARS", its source says). See section 2 for why this is NAL and not
   only ONA.

**The experiment.** A second belief a concept that holds what was told and nothing derived, taken as the
premise where the merged belief shares evidence with the event; and the limit of 80 lifted.

| | ONA-MB as it is | The experimental build | By NAL |
|---|---|---|---|
| Likeness counts both, one for and one against | 16 of 120 orders | 120 | all |
| Likeness counts both, both for | 0 of 120 | 120 | all |
| The rule after 2 / 5 / 10 / 20 cases | 0.45 / 0.45 / 0.62 / 0.80 | 0.62 / 0.80 / 0.89 / 0.94 | 0.62 / 0.80 / 0.89 / 0.94 |
| "c has p" counts both, one for and one against | 0 of 120 | 0 | (see section 2) |

So mechanisms 1 and 2 are causes, and what they cost is exactly the gap to NAL's numbers. The build is a
probe and not a design: with the limit lifted some questions had no answer within the cycles given, and
40 cases answered nothing.

**Also found:** the pass that applies lasting implications does not check for shared evidence (the check
is commented out in `Decision.c`). It derived "c is c" at frequency 0.07 from a record that holds the same
inputs twice. Small in effect here; a defect by NAL's own rule.

**Only ONA, as the run showed. Corrected 2026-11-28, 16:45.** From their source I first wrote here that
OpenNARS 3 and OpenNARS 4 would lose this evidence too: they keep a table of beliefs for a statement, but
take the most confident as premise and derive nothing by the weak rules where it shares evidence with the
task. The reading of the code stands; the conclusion was wrong. Run, OpenNARS 3 counts both properties
in 113 of 120 orders and every one of 40 cases (below): with a table, the two derived likenesses lie side
by side with distinct evidence and are added up, which ONA's single slot cannot do. So this loss is ONA's
own.

## 2. In NAL itself, the answer keeps one line of evidence

With mechanisms 1 and 2 repaired, "c is like the source" is right in every order and "c has p" is right in
none. The reason is in the logic:

- Every way from the evidence to "c has p" uses "the source has p". Two conclusions that share a premise
  may not be added up (NAL's rule against counting evidence twice: premises must have distinct bases).
- So the choice rule decides, and for one statement it takes the higher confidence (Wang's lecture notes;
  ONA, OpenNARS 3 and OpenNARS 4 all implement it so). Run, OpenNARS 3 shows it step by step: it first
  answers from all the evidence, (0.50; 0.28), in 51 of 120 orders, and by 3,000 cycles has replaced that
  answer with a more confident one from part of the evidence in every one of them.
- The conclusion from all the evidence is the less confident one. From the property for alone: (1.00;
  0.40). From both, through the likeness: (0.50; 0.28), because an analogy's confidence shrinks with the
  likeness, and mixed evidence makes for less likeness. And there are single-property ways that never pass
  the likeness at all ("m1 and p go together, c has m1"), each at 0.40.
- Nothing revisits a conclusion when what it was drawn from changes. NARS has no record of what a belief
  depends on; Wang: beliefs need not be consistent, and the same statement is commonly derived with
  different truth values. That is a decision made for a system with too little time to check everything.

So a NARS, however well built, answers "has c got p?" from one cue: the first it found among the most
confident. The plain calculus gets the right answer from the same truth functions because it does the
steps in a fixed order (compare on every property, add up, then conclude once) and does nothing else. That
order is an algorithm, and supplying it is what experiment A is.

Three things soften this:

- One-cue judgment is not foolish: "take the best" matched or beat multiple regression in Gigerenzer and
  Goldstein's simulations. It ranks well. It cannot weigh rivals or give a probability, which is where
  ONA fell short of our bars.
- Where the conclusion comes from a learned rule, the choice rule works for us: a rule with twenty cases
  behind it gives a strong conclusion that outranks any single-case analogy.
- By design NAL's values are not probabilities, rivals are not weighed, a weak inference adds at most one
  unit of evidence, and there are no quantities. None of that is a fault in its own terms. All of it had
  to be supplied from outside for "who fired" (the curve, one source a sound, the strong rule, the
  geometry).

## 3. In its own regime it learns

- **Cases as events:** every case is counted (table above), and what is expected of a new one grows with
  them: a confidence of 0.20, 0.33, 0.53, 0.66, 0.75, 0.80 after 1, 2, 5, 10, 20, 40 cases.
- **Cases as lasting beliefs,** even with the losses: after 20 cases the one with the property stands at
  0.86 and the one without at 0.14. ONA found a stronger way than the one expected for the latter (analogy
  through the likeness of the property and the class), and a valid one.
- **What follows what** (scene 8): with the fork's setting, 0.75 for 15 of 20.
- **The literature** agrees on where ONA is strong: procedure learning in some 30 steps where OpenNARS
  needed 100,000 or more; a match for Q-learning, most of all where the world is not deterministic;
  operant learning tasks; and lately as the memory that keeps track of evidence beside a language model
  (NARS-GPT;
  Gabriel and Wang 2026, who run their Narsese programs in ONA for a fixed 20 cycles and keep the examples
  whose answer matches).

## 4. What we did that kept it from its strengths

- **A new reasoner for every question** (`replay.py` starts ONA once a round). Nothing can accumulate.
- **Everything as lasting beliefs,** because an event's confidence is gone within 20 cycles. That is ONA's
  weak side, as section 1 shows, and it left its strong side (events, time, expectation) unused.
- **One source, known for a moment, compared by likeness.** Comparison followed by analogy is the weakest
  chain NAL has, ending at 0.78 with perfect evidence. Nothing was there to be learned from.
- **The evidence was worked out beforehand** by rules of mine (distance, time, what a hand holds), and NAL
  was left to combine three numbers.
- **We scored what NARS gives up.** The same answer for the same evidence, every piece counted, values
  usable as probabilities. Wang names predictability, repeatability and reliability as what case-by-case
  problem solving trades away, and says its answers are not optimal even relative to what the system
  knows.

## The five candidates, weighed

| Candidate | Weight | Rests on | Can we change it |
|---|---|---|---|
| The specifics of what we test | The largest, with the last row | Sections 3 and 4 | Yes: a reasoner that lives through a run, events, cases to learn from |
| NARS the wrong tool | For the question as posed: yes. For the purpose: no | Wang's own criterion; section 3 | By using each where it fits |
| Weaknesses of NARS as in the book | Moderate, in one place: the choice among dependent lines of evidence | Section 2; 0 of 120 with ONA repaired, and 0 of 120 as OpenNARS 3's last answer | Not in NARS. Avoided by a fixed order for the question (experiment A) |
| ONA's architecture | Large for lasting beliefs; two real defects | Section 1; the experimental build; OpenNARS 3 does not have the loss | Yes, in the fork, if we want lasting beliefs in ONA at all |
| Something else: our feeding, and control as the open part of NARS | With the first row | Section 4; Wang and others 2020: the logic and its semantics are fairly stable, the control mechanism is still under study | The first, yes. The second is research |

## What follows for us

**The lead agreed to these as written (2026-11-28, 16:20):** "we can turn this into our new guidelines and
basis for further R&D". They are the guidelines in `PLANNER.md` now. On point 3 the lead expects we may want
lasting beliefs in the long run and leaves it open on purpose: "let's arrive at that conclusion or its
refutation naturally". The first step under them is `planner/nal-cases-plan.md`.

1. **Each where it fits.** The plain calculus judges a question: fixed order, every piece of evidence,
   rivals weighed. That is no retreat from NARS: it is NAL's truth functions under a control we supply,
   for a case where an algorithm exists. What is learned (rules with their truth values) comes from
   experience and is handed to it. This is the design of `planner/nal-knowledge-not-code.md`.
2. **Give ONA its regime before judging it again.** One reasoner a maid for a whole run, her perceptions
   as events in time, and then: what has it learned, and does it agree with counting? The labelled rounds
   asked of Core for the second run are the material. Expectations are to be written down first.
3. **The fork, if lasting beliefs in ONA are wanted:** what was told kept apart from what was derived, as
   ONA does for events; the number of related concepts as a value of the profile; the missing check for
   shared evidence restored. With events and learned rules we may not need lasting observations in ONA at
   all. To be decided after point 2.
4. **Not to pursue:** making ONA answer one-shot questions about one thing from mixed evidence. Section 2
   says no NARS will, and experiment A does.
5. **Still missing everywhere:** explaining a surprise by asking what came before it (the book's 11.6). ONA
   has no part of it; experiment A does it for one kind of question.

## OpenNARS 3 and OpenNARS 4, run (added 2026-11-28, 16:45)

The same tests, with `mb/compare_opennars.py` in the fork. OpenNARS 3 is the Java system at 4d1bdb0
(compiled with javac: its parent POM no longer resolves), default settings. OpenNARS 4 is the Python system
at 7209145 ("v0.0.2 pre-alpha" by its own banner), with its default engine (Kanren) and with its older
`GeneralEngine`. Both derive while a question waits, so they answer more than once; the first and the last
answer are counted. OpenNARS 3 got 3,000 cycles after the questions, OpenNARS 4 1,000 (Kanren) and 400
(`GeneralEngine`, on 24 of the 120 orders: it is slow).

**Five statements, one property for and one against** (NAL from all the evidence: the likeness (0.50; 0.62),
"c has p" (0.50; 0.28)):

| | The likeness counts both properties | "c has p" from all the evidence, first answer | The same, last answer |
|---|---|---|---|
| ONA-MB | 16 of 120 | 0 of 120 (it answers once) | 0 of 120 |
| ONA-MB, the experimental build | 120 of 120 | 0 of 120 | 0 of 120 |
| OpenNARS 3 | 113 of 120 | 51 of 120 | 0 of 120 |
| OpenNARS 4, Kanren | no answer in 119 of 120 | 0; no answer in 92 | 0; no answer in 92 |
| OpenNARS 4, `GeneralEngine` | 12 of 24 | 0 of 24 | 0 of 24 |

**Both properties for** (NAL: the likeness (1.00; 0.62), "c has p" (1.00; 0.56)): ONA-MB 0 of 120 for the
likeness; OpenNARS 3 98 of 120, and its last answer on p is the one from all the evidence in 89 of 120 (here
that one is also the most confident, so the choice rule keeps it); OpenNARS 4 with Kanren no answer in 117,
with `GeneralEngine` 13 of 24 and 7 of 24.

**Labelled cases told as lasting beliefs** (the rule "what has it is a maker"; as many cases as its
confidence stands for):

| Cases told | 1 | 2 | 5 | 10 | 20 | 40 |
|---|---|---|---|---|---|---|
| ONA-MB counts | 1 | 1 | 1 | 2 | 5 | 12 |
| OpenNARS 3 counts, 100 cycles after each case | 1.0 | 2.0 | 4.9 | 10.0 | 19.3 | 39.9 |
| OpenNARS 3 counts, 5 cycles after each case | 1.0 | 2.0 | 6.0 | 12.5 | 19.3 | 39.9 |

OpenNARS 3 learns the rule as NAL says. Applying it is another matter: asked whether a new one with the
property is a maker, it answered within 3,000 cycles up to 5 or 10 cases and not at all at 20 and 40 (for
the one without the property, up to 2 or 5). The rule was there; attention did not bring the question and
the rule together in the time given. ONA answers at once, from the less it has kept.

What the runs say:

- **The loss of evidence is ONA's own** (factor 2 stands, and sharper): a system with a table of beliefs
  counts what ONA drops. It does not follow that OpenNARS 3 is the better engine for us: it pays with
  questions that go unanswered as memory grows, which is the problem ONA was built to remove.
- **The choice rule is NAL's** (factor 3 stands): the best-built of the three still ends on an answer from
  part of the evidence wherever that answer is the more confident one. OpenNARS 3 even holds the right answer
  for a while. How long a question is left open then decides what is answered, which is one more thing a
  fixed order takes out of the game.
- **OpenNARS 4 cannot be judged from this.** Its default engine raised an error in about 10 cycles of
  every 1,100 (an empty compound term; my driver counts and skips them) and left most questions
  unanswered; its `GeneralEngine` answered, counted both properties in half the orders, and gave some
  answers with a confidence of 0. Of the labelled cases, in the cycles given, its rule stood for 1, 2, 1, 4,
  5.9 and 3 cases (Kanren) and 1, 2, 1, 2, 1 and 1 (`GeneralEngine`), and the questions about the new ones
  went unanswered. It is a pre-alpha by its own word, and this says nothing about its design.
- Not traced: with 5 cycles between cases OpenNARS 3 counts 5 cases as 6 and 10 as 12.5, more than the
  cases alone give by the route I worked out. Whether that is another valid route or evidence counted twice
  I have not looked into; with 100 cycles between cases the counts are exact.
- Worth knowing for later: OpenNARS 4's `GeneralEngine` turned the told "c has not p2" (0.00; 0.90) into
  (0.07; 0.91). That is no fault: it revised what it was told with what it inferred by analogy from the
  other property (c is like the source, the source has p2), which rests on different evidence. A NARS
  lets an inference shift a told fact a little; where an observation should stand as observed, that has
  to be arranged.

## Limits of this round

- Small, made-up inputs: five statements, up to 40 cases. The mechanisms are traced and confirmed by the
  experimental build; how often they bite in play is not known.
- OpenNARS 3 and 4 were first read, not run; a run could show what the reading missed, and it did (the
  correction in section 1). OpenNARS 4 could not be compared fairly: see the next section.
- "By NAL" in the tables is worked out by hand from the truth functions for one sensible order of steps.
  NAL allows other valid routes (see the case without the property in section 3).
- The second and fourth conclusions lean on Wang's general statements about NARS; he has not written about
  this task.

## How to run

In ONA-MB (`mb/README.md`, finding 4):

```
python3 mb/measure_against.py [--both-for] [--show]     # five statements, 120 orders
python3 mb/measure_cases.py [--events]                  # N cases, lasting beliefs or events
patch -p1 < mb/experiments/told-slot.diff               # the experimental build (not to be committed)
python3 mb/compare_opennars.py against|bothfor|cases on3|on4|on4g   # the same tests on OpenNARS 3 and 4
```

## Sources

- P. Hammer and T. Lofthouse, "'OpenNARS for Applications': Architecture and Control", AGI 2020,
  https://cis.temple.edu/tagit/publications/ONA.pdf (three belief slots a concept; event-driven semantic
  inference; priorities; the comparisons with OpenNARS).
- P. Hammer in the open-nars group, 2020, https://groups.google.com/g/open-nars/c/sAoXJnSxZ58 (ONA's control
  is simpler and made for reliable long runs; limited NAL-5).
- P. Wang, *A General Theory of Intelligence*, sections 3.5 and 4.4,
  https://cis.temple.edu/~pwang/GTI-book/GTI-CH3/GTI-3-5.html and .../GTI-CH4/GTI-4-4.html (answers not
  optimal even relative to available knowledge; not all relevant beliefs used; beliefs need not be
  consistent).
- P. Wang, "Case-by-Case Problem Solving", AGI 2009, https://www.atlantis-press.com/article/1866.pdf (when
  an algorithm is the better choice; what case-by-case solving gives up).
- P. Wang, lecture notes on NAL's inference rules, https://cis.temple.edu/~pwang/AGI-course/06-Inference.html
  (revision; the choice rule; distinct bases).
- P. Wang, P. Hammer, P. Isaev, X. Li, "The Conceptual Design of OpenNARS 3.1.0", 2020,
  https://cis.temple.edu/tagit/publications/PAGI-TR-11.pdf (the control mechanism still under study).
- A. Beikmohammadi and S. Magnússon, "Comparing NARS and Reinforcement Learning: An Analysis of ONA and
  Q-Learning Algorithms", AGI 2023, https://link.springer.com/chapter/10.1007/978-3-031-33469-6_3.
- P. Hammer, "Reasoning-Learning Systems Based on Non-Axiomatic Reasoning System Theory", PMLR 192, 2022,
  https://proceedings.mlr.press/v192/hammer22a.html.
- M. Gabriel and P. Wang, "From Natural Language to Executable Narsese", 2026, https://arxiv.org/abs/2604.18873.
- NARS-GPT, https://github.com/opennars/NARS-GPT.
- G. Gigerenzer and D. Goldstein, "Reasoning the Fast and Frugal Way: Models of Bounded Rationality",
  Psychological Review 103(4), 1996, https://www.dangoldstein.com/papers/FastFrugalPsychReview.pdf.
- Source read: ONA-MB at 9d21f24 (`Concept.h`, `Memory.c`, `Inference.c`, `Cycle.c`, `Decision.c`);
  OpenNARS, github.com/opennars/opennars, `master` at 4d1bdb0 (2020-10-27) and tag v3.0.0 (`Concept.java`,
  `BudgetFunctions.java`, `LocalRules.java`, `RuleTables.java`); OpenNARS 4, github.com/opennars/OpenNARS-4
  at 7209145 (2024-06-02) (`Concept.py`, `GeneralEngine.py`, `Tools.py`, `LocalRules.py`). In OpenNARS 3
  also `DerivationContext.java`.
