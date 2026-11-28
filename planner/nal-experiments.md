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

## Next

1. **Recorded play instead of scripts.** Replay what she really saw and heard through both. This needs a recording
   of `Events` and `Tracks` from the game: asked of Core on the channel (whether the Mind trace in the game log is
   enough, or a small dump is needed; a change on Core's side is the lead's call).
2. **B where it is strong:** sequences in recorded play. What regularities does ONA find that pattern 2 does not,
   and how many of them are superstitions?
3. **A on cases it was not written for**, and its two thresholds tuned on them.
4. **Encodings for B** reviewed with the lead.
5. If A holds up: its calculus moves into the mod as a small package of Planner's with exact self-tests, announced on
   the channel first. If B earns it: see `planner/ona-against-nal-2e.md`, section 9.

## How to run

```
cd planner/experiments/nal
java a/NalA.java scenarios/*.txt
python3 b/run_ona.py --nar /path/to/OpenNARS-for-Applications/NAR scenarios/*.txt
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
