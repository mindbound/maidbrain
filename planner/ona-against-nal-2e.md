# ONA against the NAL of the book: a first pass

Written by Planner, 2026-11-28, at the lead's request: where does OpenNARS for Applications (ONA) fall short of
Non-Axiomatic Logic as P. Wang's book specifies it, in case we ever fork it.

**Compared:** P. Wang, *Non-Axiomatic Logic: A Model of Intelligent Reasoning*, 2nd edition (World Scientific, 2026),
Appendices A to D and chapters 5 and 11 to 14, against ONA's `master` at commit `dc4efd0` (2025-05-16, MIT;
github.com/opennars/OpenNARS-for-Applications): `src/Narsese.h` and `Narsese.c` (the parser), `src/NAL.h` (the
declarative rule table), `src/Inference.h` (temporal and procedural inference), `src/Truth.c`, `src/Config.h`,
`src/Cycle.c`, `src/Shell.c`.

**How far this goes:** a reading of the source, with a handful of runs. "Not found" means not found in `master` by
reading and searching; it has not been confirmed row by row with probe inputs. Several of the gaps have branches
upstream (named below) that were not read. ONA is a deliberately narrower design than the book's NARS (Hammer and
Lofthouse 2020), so a gap here is not a defect by its own lights.

Legend: **yes** as in the book; **part** some of it, or in another form; **no** not found.

## 1. Narsese (Appendix A)

| The book | ONA | Notes |
|---|---|---|
| Judgments, goals, questions | yes | `.` `!` `?` |
| Questions on a desire value (quests) | no | the parser accepts only the three marks above |
| Truth and desire values | yes | `{f c}` or `%f;c%`; default 1.0, 0.9 |
| Tense on a sentence | part | `:|:` on input; `:\:` and `:/:` on questions |
| Inheritance, similarity, implication, equivalence | yes | |
| Instance, property, instance-property copulas | no | written out with sets instead (`{x} --> y`); only sugar |
| Predictive implication `=/>` | yes | the heart of ONA |
| Retrospective and concurrent implication, temporal equivalences | no | one temporal copula only |
| Sequential conjunction `&/` | yes | at most 3 long by default (`MAX_SEQUENCE_LEN`) |
| Parallel conjunction | no | |
| Conjunction, disjunction, negation | yes | |
| Extensional and intensional sets, intersections, differences | yes | |
| Product | yes | |
| Images | part | for two-place products only (`/1 /2 \1 \2`) |
| Independent, dependent and query variables | yes | |
| A sentence (with its truth value and time) as a term | no | statements as terms: yes |
| Operations | part | at most 10 (`OPERATIONS_MAX`), compound operations 1 long by default |

## 2. Inference rules (Appendix B)

| The book | ONA | Notes |
|---|---|---|
| Revision | yes | |
| Choice | part | the best answer by truth expectation; the book's ranking by expectation over complexity was not checked |
| Decision | part | a threshold on the expectation of desire, 0.501 by default; the book's default is 2/3 |
| First-order syllogisms (B.1): deduction, induction, abduction, exemplification, comparison, analogy, resemblance | yes | `NAL.h`, levels 1 and 2 |
| Higher-order syllogisms (B.2) | yes | level 5 |
| Conditional syllogisms (B.3) | part | detachment and abduction through implication, with variable elimination; four multi-condition rules; induction between arbitrary statements only as temporal induction and variable introduction, as the book itself restricts it |
| Composition (B.4) | part | intersections, unions and differences for inheritance; conjunction and disjunction for implications; conjunction of two statements; disjunction of two statements not found |
| Decomposition (B.5) | yes | |
| Negation (B.6) | yes | |
| Conversion (B.6) | part | used inside goal processing (`Cycle.c`), not as a general rule |
| Contraposition (B.6) | no | |
| Structural rules from the theorems (B.7 to B.10) | part | set and intersection decomposition, product decomposition, product and image transformation; most of the composing theorems (S --> P gives (S | M) --> (P | M), and so on) and De Morgan not found |
| Question derivation (4.1): a question producing further questions | no | a question is answered by matching what memory holds; `*questionpriming` raises the priority of related concepts. Branches `QuestionDerivation`, `ActiveQuestionExample` |
| Goal derivation (4.2) | part | through temporal and procedural implications and sequences (the sensorimotor core); not through the declarative rules in general |
| Variable substitution (4.3) | part | unification and elimination; introduction in the forms listed in `NAL.h` level 6, its second step commented out |
| Temporal inference (4.4) | part | projection, eternalization, temporal induction, sequence composition, prediction, goal deduction; no temporal variants of the syllogisms beyond these |

## 3. Truth-value functions (Appendix C)

| The book | ONA | Notes |
|---|---|---|
| Evidence, frequency, confidence; horizon k = 1 | yes | |
| Revision, expectation, negation, deduction, analogy, resemblance, abduction, induction, exemplification, comparison, intersection, union, difference | yes | `Truth.c`; checked on one case each for comparison and analogy (0.4475, 0.4028) |
| Conversion | yes | |
| Contraposition | no | |
| Eternalization, c / (c + k) | yes | |
| Projection, d = 2s / (2s + v) | part | ONA: confidence times 0.8 to the power of the distance in cycles (`TRUTH_PROJECTION_DECAY`), which does not depend on how far the interval lies from now |

## 4. Events, operations, goals (chapters 11 and 12)

| The book | ONA | Notes |
|---|---|---|
| Temporal induction with anticipation | yes | failed anticipations count as weak negative evidence: `ANTICIPATION_CONFIDENCE` 0.01 by default. In our sequence scenario one failure in four left the frequency at 0.97 |
| Explaining an unpredicted event by asking what preceded it (11.6) | no | needs question derivation and a measure of novelty |
| Goals with desire values, revised; subgoaling | yes | |
| Motor babbling | yes | an ONA device; the book leaves exploration to the control |

## 5. Self-monitoring and architecture (chapters 5, 13, 14; Appendix D)

| The book | ONA | Notes |
|---|---|---|
| Mental operations (Appendix D): feelings, tell, want, ask, think, observe, consider | no | branches `v0.9.0_NAL9` to `v0.9.2_NAL9` |
| Emotion and meta-goals | no | |
| Channels with their own buffers (chapter 13) | no | one input stream; perception is prepared outside, in Python scripts (`misc/Python`). Branch `OpenNARS-Channels` |
| Bag-based memory and control (chapter 5) | other | priority queues, an inverted atom index, event-driven selection; a deliberate change (Hammer and Lofthouse 2020) |

## 6. In ONA and not in the book

- Measured properties and comparative relations: `{x} |-> [p]` with a value, and derived relations `(+ p)`, `(= p)`
  between instances (release 0.9.3).
- Functional equivalence and the mechanisms behind Johansson's experiments (off by default; `RFT*` branches).
- A UDP interface (`NAR UDPNAR`), a shell with run-time parameters, metrics.

## 7. Limits that matter for embedding (not logic)

| | |
|---|---|
| State | global: one reasoner per process |
| Memory | 1.24 GB of static storage at the default sizes; 1,184 MB resident after start, measured |
| Atoms | 255 distinct atomic terms (`Atom` is an `unsigned char`; `ATOMS_MAX`), of which about 75 are in use before any input (80 after an input with 7 new ones). Branch `MoreAtomsSupport` |
| Concepts | 4,096 (`CONCEPTS_MAX`) |
| Saving | no save or load in the shell; a Python wrapper (`misc/Python/persistentNAR.py`) and a `Persistency` branch |
| Repeatability | its own fixed random generator; two identical runs gave identical output |
| Speed | about 2 to 3 ms a cycle with 9 beliefs at the default settings in our runs (one thread) |
| Upstream | `master` last changed 2025-05-16 |

## 8. What it means for us

For the use we have in mind (explaining what she perceives), three of the gaps bite, and our first scenarios showed
two of them:

1. **No question derivation.** Asking "who fired?" does not make ONA look for evidence; it reports what its cycles
   happened to derive. More cycles changed nothing in our runs.
2. **Evidence against is easily left out.** Given "an animal carries no gun" and "seen elsewhere a moment ago", ONA
   still named the chicken and the master. The calculus handles both (experiment A does, with the same truth
   functions); the control did not bring those premises together.
3. **No explanation of surprises** in the book's sense (11.6), which rests on novelty (chapter 14) and question
   derivation.

Where ONA is complete and strong is exactly its core: event sequences, temporal and procedural implications,
anticipation, goal-driven choice of operations.

## 9. If we ever fork it

Roughly in order of value for us; none of it is decided:

1. Instance state instead of globals, so several reasoners can live in one process (also the first step of any port
   to Java).
2. Question derivation, at least for the syllogistic rules.
3. Stronger, configurable negative evidence from failed anticipations, and the book's projection.
4. Saving and loading memory.
5. Wider atoms.
6. Novelty and the mental operations of Appendix D, if the explanation mechanism of 11.6 is wanted as the book has it.

Before any of that: read the upstream branches named above, and ask upstream what is planned.
