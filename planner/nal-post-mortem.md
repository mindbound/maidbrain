# The NARS experiment: post-mortem

2026-11-28, 22:20. Asked for by the lead (21:51): "identify the specific weaknesses discovered about NARS in
this particular application, as well as what the hypothetical general reasoner that *would* have worked well
here might be, architecturally and functionally". Planner's analysis, for the lead's review. Nothing in it is
decided, and nothing in it reopens the experiment (closed 21:35, see `PLANNER.md`).

No new round was read for it. It rests on the record: `planner/nal-experiments.md`, the four plans with their
results (`nal-cases-plan.md`, `nal-degrees-plan.md`, `nal-step1-step3-plan.md`, `nal-step2-plan.md`),
`research-2026-11-28-what-holds-nars-back.md`, `research-2026-11-28-nars-gpt.md`, and the fork's
`mb/README.md`. One thing was looked at again: the language model's stored answers on the bell (spent rounds).
One thing is new: a worked example on a single count, which reads no scene
(`experiments/nal/mixture_example.py`).

## In short

1. **Ten weaknesses, each with a measurement behind it.** Four sit in NAL itself and so in any NARS: one line
   of evidence an answer; nothing between picking one cue and counting the same cases several times; no
   weighing of rivals; no quantities. Three are ONA's own. One is the control, in every implementation we ran.
   One is how a told thing can enter. One is the software.
2. **They are not the main reason the experiment failed by its goal.** My scripts are NAL without ONA's
   weaknesses and without the control's, the rest patched from outside (NAL's truth functions under a control
   I fixed). Naive Bayes has none of NAL's own. Both are level with the language model, and both as far
   behind the hand-written rules. On these scenes a faultless NAL engine is a few hundred lines of counting.
3. **What set the hand-written rules apart was not a calculus. It was having both structure and her own
   numbers.** What learned from her cases had her numbers and little structure. The language model had
   structure (it knows what a gun is and what a wall does to a sound) and none of her numbers. Both land in
   one band. v3 has the structure from my hand and the numbers from her cases and play. The bell says the
   same from the other side: which cue carries over to a new kind of sound is a fact about the world, and the
   one judge that carried over did so by leaving the other cues out.
4. **So the reasoner that would have fitted** builds a small model for each question and reasons inside it
   exactly: explicit alternatives with "someone she did not see" among them, places and times as quantities,
   counts held at more than one level of generality and mixed by how each level has predicted, structure
   taken from a seed, from what she is told and from a bounded search, each piece with a record. The limits
   of time and knowledge are spent on which models to build, not on each step of inference.
5. **None exists off the shelf, as far as I know.** Its parts do, and the nearest published design is the
   "model synthesis" line of Wong and others (2025). Its shape is drawn on a Whiteboard:
   https://claude.ai/artifact/Nmr413cMX1voLwSiASDnEt. What part of this is evidence and what is my expectation
   is listed at the end. My expectations were wrong often today; that list is to be read with it.

## What was asked, and what was tested

- **The goal, in the lead's words:** "to test if we could use one of the few proposed general learning and
  decision systems ... instead of having the LLM's uninterpretable black box" do her reasoning.
- **The question it was tried on:** she hears a sound; who made it, of the creatures she has in mind, or was
  it someone she did not see? Scored on who comes first, on wrong names, on silence where nothing points to
  anyone, and on what "could be" and "probably" were worth.
- **Material:** Core's scripted scenes, six runs, 1,052 rounds with the maker named in a manifest (shots in
  14 scenes, a bell, a horn, a player). Not used: the horn, the player's rounds, seed 3's odd shot rounds.
- **Contenders:** ONA, as upstream and as our fork, judging a question in one shot and learning from events;
  OpenNARS 3 and 4 on two small tests; NAL's truth functions in scripts of mine, with rules I wrote (v1 to
  v3) and with rules learned from her cases (the choice rule; conclusions pooled by revision); naive Bayes in
  three forms; `deepseek-flash` alone.
- **Never tested:** deciding and acting (where ONA's published results are); a NARS living through recorded
  play as a raw stream; any contender finding a property by itself. Every property that decided an answer was
  handed in by me.

## What held up

1. **ONA learning from events.** Every case counted (1, 2, 5.1, 10.3, 20.7 and 41.4 for 1, 2, 5, 10, 20 and
   40), the two rules that carry the answer within 0.04 of the counted share (0.89 for 0.93; 0.84 for 0.86),
   variables introduced by itself, no superstition, and "what follows what" at 0.75 for 15 of 20.
2. **The choice rule over learned rules.** Silent in 18 of 18 rounds where nothing points to anyone; the
   fewest errors of anything learned (0.09 a round); and on the bell, with no bell case, the ringer named in
   16 of 25 and first in 22 of 23, where on the same rounds the pooled judge named 0 and the model 6 (on the
   other bell run: naive Bayes 0 to 2, the hand-written rules 4).
3. **Evidence as two numbers.** How often and from how much. Everything that learned used it.

## The weaknesses, by where they sit

### In NAL itself, so in any NARS

1. **One line of evidence an answer.** Conclusions that share a premise may not be added up, so the choice
   rule keeps the most confident, and the conclusion from all the evidence is the less confident one.
   *Measured:* the answer from all the evidence is the last answer in 0 of 120 orders, in ONA with its losses
   repaired and in OpenNARS 3, which holds it first in 51 orders and then replaces it. On shots the pure
   choice rule comes first exactly as often as "the one nearest the sound" (105 of 113), and it says
   "probably" every time and never "could be".
2. **Nothing between one cue and the same cases counted several times.** The only lawful way to use two cues
   is a rule over both with its own cases, and that thins the cases (the strict form: 0.35 errors a round,
   Brier 0.155). Pooling every rule's conclusion by revision is what did well on shots (first in 111 of 113),
   and it is what a NARS with bounded records of evidence would in fact do; it is still the same cases
   counted more than once. *Measured where it fails:* 0 of 25 on the bell with no bell case, and a true told
   sentence drowned by eight rules that each say "empty hands: never" from the same 16 creatures.
   Underneath: revision is an average weighted by evidence. Two cues that each say 0.9 give 0.9 with more
   confidence, never more than 0.9, whatever the dependence between them; NAL has no place to say how two
   cues depend on each other. It is the trouble Pearl (1988) found in systems that put a number on each rule
   and combine locally. NAL's records of evidence remove the worst of it (the same evidence used twice in one
   chain) and not the rest.
3. **Rivals are not weighed, and the values are not chances.** "One sound has one source", "someone she did
   not see" and what a value has been worth were all added outside the logic (a fitted curve, a scaling).
   *Measured without them:* ONA given the same evidence as v3 names wrongly 0.37 to 0.53 times a round
   against 0.11 to 0.13, is silent in 5 to 7 of the 18 rounds where it should be, and has a Brier score of
   0.20 to 0.23 against 0.06 to 0.07.
4. **No quantities.** A distance cut into steps ties two creatures in one step (the three rounds lost in the
   cases experiment). A distance as a degree is read as weak evidence, so a plain rule always concludes with
   more confidence and the choice rule ignores the degree (8 to 14 ties in three tests). What worked was a
   comparison I chose by hand ("nearer the sound than any other").

### In ONA

5. **Lasting beliefs lose evidence.** One belief a statement, in which what was told and what was derived
   merge (a prediction that comes true keeps the case from being counted); at most 80 related concepts looked
   at; the more confident conclusion kept. *Measured:* 1, 1, 1, 2, 5 and 12 cases counted of 1, 2, 5, 10, 20
   and 40; the right likeness in 16 of 120 orders. OpenNARS 3 counts nearly all (39.9 of 40). ONA's author
   keeps the long-term memory of NARS-GPT outside ONA.
6. **A rule's frequency is not the share of times it held** without the fork's setting: 0.95 for a rule that
   held once in four.
7. **Which rules exist depends on the order of events, and none can be about what never happens.** The rules
   for the three kinds were missing in 7 or 8 of 10 orders and too high where present (0.83 for 0.48); a rule
   needs one success to be formed, so "a Cow never fires" is not learned at all. First in 37 to 41 of 42 over
   the orders, where counting gives 42.

### In the control, in every implementation we ran

8. **The answer depends on the order of telling and on how long a question is left open,** and what decides
   that is, by its authors' word, still under study. OpenNARS 3 counts every case and then leaves the
   question about a new one unanswered at 20 and 40 cases; OpenNARS 4 raised errors and answered little. For
   a mod whose every behaviour is pinned by a repeatable self-test and shown in the Mind tab, beliefs that
   differ from run to run on the same experience are a cost in themselves.

### In how a told thing can enter

9. **One form only: a statement with a truth value.** "A bell is rung with empty hands" is then nine cases on
   one rule among dozens. Right, it was worth 0 rounds with no case and two or three with cases; wrong, it
   changed no number. Advice about structure ("for this kind of sound, what a hand holds does not matter")
   has no form at all.

### In the software

10. **ONA:** one reasoner a process, nothing saved, names never given back, 45 ms a step on statements that
    share terms before our changes (0.4 to 12 ms after), 40 statements becoming 2,040 concepts, upstream
    unchanged since May 2025. **OpenNARS 3:** questions unanswered as memory grows. **OpenNARS 4:** a
    pre-alpha.

**Not shown either way:** forming concepts, which is what a NARS is for. The flood of derived compounds
produced nothing that entered an answer; but it was given my table of properties and never her raw percepts.

## What was ours

- The first half of the day asked a new reasoner one question about one thing from evidence told at once. That
  is the weakest use NAL has (comparison, then analogy, ending at 0.78 with perfect evidence).
- **The bench made it a counting problem.** A fixed table of properties with labelled cases is covered in full
  by counting. Nothing in it needed a stream, a new concept or a decision, so nothing in it could show what a
  NARS has over counting.
- **The baselines came last.** Counting was set beside ONA in the evening and the model alone at 21:12. Had
  both been run in the morning, "what does a NARS add to counting on this table?" would have been the
  morning's question.
- **We scored what a NARS gives up** (the same answer for the same evidence, every piece counted, values
  usable as chances). That was right for the mod and it was not NARS's ground.
- **Small numbers.** 0.09 against 0.13 errors a round is 12 against 18 rounds of 135.

What I would keep: expectations written before a round is read, odd rounds to learn from and even ones to
report once, and corrections kept in the notes with what they correct.

## The table read across

Seed 3's 135 even shot rounds (first, of 113; errors a round; silent rightly, of 18; Brier):

| | First | Errors | Silent | Brier |
|---|---|---|---|---|
| v3, written by hand | 110 | 0.01 | 18 | 0.056 |
| Learned, pooled by revision | 111 | 0.13 | 18 | 0.074 |
| Learned, the pure choice rule | 105 | 0.09 | 18 | 0.095 |
| Naive Bayes, three forms | 105 to 110 | 0.13 to 0.17 | 7 to 12 | 0.075 to 0.099 |
| `deepseek-flash` alone | 110 | 0.09 | 14 | 0.098 |

- **Everything that learned, and the model, lie in one band.** Which calculus was used moves a judge within
  the band; none leaves it. The best of them is about as far from v3 as it is from the worst.
- **Three profiles.** What learned from her cases: her numbers, little structure. The model: structure and
  common knowledge, none of her numbers (no case of hers; how far a give or take reaches here, how creatures
  move here). v3: both. The first two share the band; the third is alone below it.
- **v3 is ahead by what it did not have to estimate.** Thirteen constants, six numbers learned, and a
  structure that was given: a muffled sound came from behind something; a hidden thing is near where it went,
  by a spread that grows with the square root of the time; not seeing it come out is evidence; one sound, one
  source. The learned judges had most of this as properties I built for them, and then had the values of 28
  groups of rules to estimate from 135 cases.
- **Where that structure belongs** is the table in `nal-knowledge-not-code.md`: most of v3 is not about
  shots. It is about her senses (what "muffled" means is part of the percept), about things in general (they
  stay where they went) and about events in general (one cause). Rules about who fires guns are the small
  remainder, and those are the ones that are pointless to write by hand.
- **The bell is the same lesson from the other side.** Place carries over to a new kind of sound and hands
  do not. Nothing in 135 cases of shots says so. The choice rule carried over because one rule about place
  outranked everything else; the pooled judge and naive Bayes used every cue and failed; the model put at
  least 0.85 on "someone unseen" in 15 of its 25 answers (why, I did not ask it); v3 knew only guns.
- **So taking the weaknesses out buys the band, not v3.** My scripts are NAL without ONA's and the control's;
  naive Bayes is without NAL's own; both are in it.

## One cue, three ways (a worked example; no scene is read)

Her shots say of empty hands: 0 makers of 16. A sound of a new kind comes, and in each case of it the maker has
empty hands. What is expected of an empty-handed creature after n such cases
(`experiments/nal/mixture_example.py`):

| Cases of the new kind | 0 | 1 | 2 | 5 | 10 |
|---|---|---|---|---|---|
| The most confident rule (NAL's choice) | 0.03 | 0.08 | 0.13 | 0.92 | 0.95 |
| The counts added up (NAL's revision) | 0.03 | 0.08 | 0.13 | 0.25 | 0.39 |
| A mixture of "one rate for all kinds" and "a rate of its own" | 0.26 | 0.71 | 0.83 | 0.92 | 0.95 |

- The choice rule is a step: nothing, then everything, once the new rule outranks the old. Revision is a
  crawl. Both shapes are in the measured bell curve (the choice rule: 16, 16, 16, then 22 from five cases; the
  pooled judge: 25 cases to get there).
- The mixture is the plain Bayesian answer to "which class does this case belong to": both readings predict,
  each weighted by how well it has predicted the cases so far. With no case it already hedges; one case moves
  it. Its total surprise can never be more than one bit above the better of the two readings. Over a whole
  tree of contexts the same idea is context-tree weighting (Willems, Shtarkov and Tjalkens 1995).
- **NAL's counting is already this estimator.** Its expectation, c (f - 1/2) + 1/2 with c = w / (w + k), is
  (w+ + k/2) / (w + k), and with k = 1, ONA's value, that is the Krichevsky-Trofimov estimator: the posterior
  mean under a Beta(1/2, 1/2) prior, the one context-tree weighting uses at every node. So the counting half
  of "beliefs with evidence" is ordinary Bayesian counting, and what is NAL's own is the step from several
  counts to one answer. That step is where items 1 and 2 above sit.

This is arithmetic on one count. It is not a judge and was not run on a round.

## The reasoner that would have fitted

### What it must do

| It must | Because |
|---|---|
| Hold evidence as counts, and give the same beliefs for the same experience in any order | What held up, 3; weaknesses 5, 7, 8 |
| Answer over explicit alternatives, "someone she did not see" among them, in chances | Weakness 3 |
| Use every cue once, and say how cues depend | Weaknesses 1, 2 |
| Keep quantities: a place with its give or take, a time, a count | Weakness 4 |
| Start from structure it does not have to estimate, and be able to overrule it | The table read across |
| Hold a rule at more than one level (every sound; this kind of sound) and mix the levels | The bell; the worked example |
| Take advice about structure as well as about facts, from a source with a record | Weakness 9; the model on the bell |
| Answer within a tick, and show what an answer rests on | The model's quarter of a minute; the Mind tab |
| Do the same for the next question without new code | The goal |
| Decide with the same beliefs | The goal ("learning and decision") |

### How it is built

**What it holds**

1. **What she perceives, with its quantities,** as Core's senses give it. Nothing is cut into steps.
2. **Where each thing is now:** a place with a spread that grows while she does not see it and stops growing
   where she kept watch. Core's tracks with one more number.
3. **Schemas:** small statements with variables about what causes what, each with a record. "An event at a
   place has one cause: a thing at that place, or something she does not have in mind." "A thing can cause an
   event of kind K if it has what makes K." Few and general. Three sources: a **seed** (space, time, and what
   her own senses mean); what she is **told** (her master; the language model, asked outside the loop in a
   narrow form that code checks; the game's own data, such as which item makes which sound); and what a
   **sleep pass** finds.
4. **Counts:** for the open part of a schema ("what makes K"), evidence for and against, held for every kind
   of event together and for each kind apart. NAL's two numbers. A told thing is counts at the level it
   speaks of, with its source and how that source has fared.

**What it does**

5. **A question makes a small model.** The event; the things that could have caused it; "something not in her
   mind" as one more. For each: how well its believed place fits the event's (from 1 and 2), times how far
   its properties speak for causing this kind of event (from 4, the levels mixed by their records).
   Normalised over the alternatives, these are chances; her words are read off them; the factors are the
   reasons she can give.
6. **Every case updates counts,** with the same result in any order. A case is labelled when the model itself
   is nearly sure (one thing at the spot of a clear sound), when her master says so, or when the language
   model says so, as a source whose record decides what its word is worth.
7. **A sleep pass looks for structure:** schemas and properties to add or drop, put forward by the language
   model and by a bounded search over the fields of her percepts. One is kept only if it predicts cases it
   was not fitted on better than what she has, after paying for its own length. Bounded in time; what it did
   not get to waits.
8. **Deciding uses the same store.** A plan's preconditions, risks and expected times are questions to it
   (this is the planner's simulator and its step models). So is curiosity: where her counts are thin or
   moving.
9. **Attention:** which events get a model at all, how many alternatives, what is forgotten.

### Where the limits of time and knowledge go

A NARS applies its founding assumption, too little knowledge and too little time, to every step: each
inference is local, takes two premises, and happens if attention gets to it. Here each single question is
small (ten creatures, ten cues, some hundreds of cases), and for it knowledge and time are enough. They are
short one level up: over which questions to ask, which models to build and which structure to look for. The
reasoner above spends its bounded effort there (points 7 and 9) and is exact below (point 5). That is our
guideline 1 ("where knowledge and resources are enough for an algorithm, we write the algorithm") made the
architecture. Wong and others (2025) argue the same for people: small models built for the occasion, coherent
over what they hold. Lieder and Griffiths (2020) give the general frame, limits of computation as part of
what is optimised.

### What it keeps of a NARS, and what it replaces

- **Kept:** truth as evidence from experience; told and observed in one store, the told open to being
  overruled; statements with variables; nothing about the domain fixed for good; bounded effort.
- **Replaced:** the step from several beliefs to one answer (a small model with its alternatives, where a
  NARS has whichever chain attention found); choice between a general and a specific rule (a mixture); a
  degree as a frequency (a quantity with a likelihood); concepts as a by-product of inference (a search
  whose finds are tested and recorded); answers that depend on order and cycles.
- **Lost with it:** one mechanism for everything. What is uniform here is the meaning of the numbers
  (chances, counts), not the procedure. NAL's elegance is in the first of these two kinds; the application
  paid for the second.

### What exists

Looked up today, none of it run by us:

- **Small models made on demand, language model in front, exact inference inside:** Wong and others (2025),
  the "model synthesis architecture"; it matched people's judgments better than a language model alone.
  The nearest published design.
- **World models written as programs by a language model and checked against experience:** WorldCoder (Tang,
  Key and Ellis 2024; grid worlds and task planning) and PoE-World (Piriyakulkij and others 2025; hundreds of
  small programs with fitted weights, learned from a few observations, shown on two Atari games).
- **Abduction with exclusive alternatives and probabilities, in logic:** Poole's probabilistic Horn abduction
  (1993) and what followed it (the independent choice logic, PRISM, ProbLog). The form of point 5.
- **A whole architecture on one probabilistic footing:** Sigma (Rosenbloom, Demski and Ustun 2016), factor
  graphs under everything. A research system.
- **From NARS's own school:** AERA (Thórisson and others), which starts from a seed and grows small causal
  models that experience can disprove, under the same assumption of too little knowledge and time; a 2023
  paper adds probabilities to those models. And PLN in OpenCog Hyperon, a term logic with probabilities and a
  confidence. Both in research.
- **Learning what carries over:** Kemp, Perfors and Tenenbaum (2007); their point that some of it has to be
  given is ours about the seed.
- From memory, not looked up today: deciding from cases by likeness (Gilboa and Schmeidler 1995; Gonzalez,
  Lerch and Lebiere 2003), which would be the simplest reasoner of all for her cases; and active inference,
  which has this shape (a model that generates what is perceived, perceiving as inferring causes, learning as
  counts) and the same open part, where the model's structure comes from.

### Three other shapes it could take

- **A repaired NARS:** a table of beliefs with the told kept apart, a mixture where the choice rule is, sets
  of exclusive answers, quantities. The first of these is engineering (our experimental build did it). The
  rest change the logic, and what comes out is the reasoner above by another road.
- **Cases and likeness only:** keep every case, answer from the most alike. Simple, and she could point at
  the cases. No "someone unseen", no structure to tell, and likeness itself must be learned.
- **The language model with her cases in front of it.** General at once and nothing to build. It is the
  black box the goal ruled out, it takes a quarter of a minute, and on the bell what it knew pointed the
  wrong way. It is the baseline any of the others has to beat.

### What speaks against it

- **Naive Bayes is the simplest member of this family, and it did not win.** It was level with the pooled
  judge on shots, worse on silence, and failed on the bell in the same way. Chances alone buy nothing; the
  claim rests on the alternatives, the levels and the given structure, and none of those was run.
- **Structure is the open part everywhere.** Finding schemas by search is slow, and what a language model
  proposes has to be checked. The published systems of this kind work in small worlds.
- **Wang's objection to all of this** ("The limitation of Bayesianism", 2004): a probability is conditional
  on background that the system can then no longer question, and one number a belief does not say how much
  evidence stands behind it. The second is met by keeping counts. The first is met only in part: by "someone
  unseen", and by a sleep pass that can drop a schema. A NARS is open everywhere; this is open where we made
  an opening.
- **The seed is written by hand.** It is small and not about any one question. Whether that is within what
  is usable is judged in `PLANNER.md`, "What may be written by hand": yes, while it stays with her senses
  and with mechanics that are the same in every pack, and only with "something not in her mind" beside it.
- **My record today.** Three of six expectations right in the cases plan, most of step 2 wrong.

## What is evidence here, and what is my expectation

**Measured:** the ten weaknesses; the band; v3's lead and what v3 is made of; the bell, by five contenders;
the step and the crawl in the bell curve; the model's speed and its answers.

**Worked out, not run:** the identity with the Krichevsky-Trofimov estimator (algebra, checked); the worked
example.

**Expected, not tested:**
- that the reasoner above, given the seed, comes close to v3 on shots from the same cases. Likely, not sure:
  the learned judges had much of that structure as properties and stayed in the band.
- that it starts on a new kind of sound about where the choice rule does and then climbs with the first
  cases. Fairly confident; it is what the worked example shows for one cue.
- that the language model's proposals for structure are worth having once checked. Open: on the bell its
  common knowledge pointed away from her world.

One script on rounds already spent would test the second (a mixture in place of the choice rule in
`bell_curve.py`, expectations written first). It is not run and not proposed here: the experiment is closed,
and whether this line is worth an hour is the lead's to say.

## For the planner

The planner is already this shape for her own actions: a model (the simulator), numbers learned from her log,
goals from the language model, plans made by code. What the post-mortem adds to it:

- **Its statistics should mix levels,** the place and the general case, by record, in place of a threshold of
  "about 10 samples".
- **Its step models are the seed's kind of knowledge,** not v3's: they restate what the mod's own code does
  when she takes, stores, walks or works. Added 22:35: the lead's "pointless outside testing" was, by the
  lead's word at 22:26, no instruction, and the judging was left to Planner. It is in `PLANNER.md`, "What may
  be written by hand": the step models as designed are inside, and four places are named where the build
  could slip out.
- **Its test bench should hold what counting cannot do,** or it will again show only that counting counts.

## Sources

Looked up 2026-11-28 unless marked.

- L. Wong, K. Collins, L. Ying, C. Zhang, A. Weller, T. Gerstenberg, T. O'Donnell, A. Lew, J. Andreas,
  J. Tenenbaum, T. Brooke-Wilson, "Modeling Open-World Cognition as On-Demand Synthesis of Probabilistic
  Models", 2025, https://arxiv.org/abs/2507.12547.
- H. Tang, D. Key, K. Ellis, "WorldCoder, a Model-Based LLM Agent: Building World Models by Writing Code and
  Interacting with the Environment", 2024, https://arxiv.org/abs/2402.12275.
- W. Piriyakulkij and others, "PoE-World: Compositional World Modeling with Products of Programmatic
  Experts", 2025, https://arxiv.org/abs/2505.10819.
- D. Poole, "Probabilistic Horn abduction and Bayesian networks", Artificial Intelligence 64(1), 1993,
  https://www.cs.ubc.ca/~poole/abstracts/pha-bn.html.
- P. Rosenbloom, A. Demski, V. Ustun, "The Sigma Cognitive Architecture and System: Towards Functionally
  Elegant Grand Unification", Journal of Artificial General Intelligence 7(1), 2016,
  https://reference-global.com/article/10.1515/jagi-2016-0001.
- E. Nivel and others, "Bounded Recursive Self-Improvement", 2013, https://arxiv.org/abs/1312.6764 (AERA's
  seed); "Causal reasoning over probabilistic uncertainty", AGI 2023 (probabilities on AERA's causal models);
  A. Sheikhlar and K. Thórisson, AGI 2024 (causal-relational models, the assumption of insufficient
  knowledge and resources); https://openaera.org.
- B. Goertzel and others, "OpenCog Hyperon: A Framework for AGI at the Human Level and Beyond", 2023,
  https://arxiv.org/abs/2310.18318 (PLN in MeTTa).
- F. Willems, Y. Shtarkov, T. Tjalkens, "The context-tree weighting method: basic properties", IEEE
  Transactions on Information Theory 41(3), 1995; the estimator and the mixture as described in A. O'Neill,
  M. Hutter, W. Shao, P. Sunehag, "Adaptive Context Tree Weighting", 2012, https://arxiv.org/abs/1201.2056.
- C. Kemp, A. Perfors, J. Tenenbaum, "Learning overhypotheses with hierarchical Bayesian models",
  Developmental Science 10(3), 2007, doi:10.1111/j.1467-7687.2007.00585.x.
- F. Lieder and T. Griffiths, "Resource-rational analysis: Understanding human cognition as the optimal use of
  limited computational resources", Behavioral and Brain Sciences 43, 2020, doi:10.1017/S0140525X1900061X.
- P. Wang, "The limitation of Bayesianism", Artificial Intelligence 158(1), 2004,
  doi:10.1016/j.artint.2003.09.003.
- J. Pearl, *Probabilistic Reasoning in Intelligent Systems*, 1988, chapter 1.2 (systems that attach a
  certainty to each rule and combine locally, and where they go wrong: evidence that is not independent,
  rival causes). Contents looked up; the argument from memory.
- From memory: I. Gilboa and D. Schmeidler, "Case-Based Decision Theory", Quarterly Journal of Economics
  110(3), 1995; C. Gonzalez, J. Lerch, C. Lebiere, "Instance-based learning in dynamic decision making",
  Cognitive Science 27(4), 2003.
- NAL and ONA: the sources of `research-2026-11-28-what-holds-nars-back.md` and `nal-experiments.md`.
