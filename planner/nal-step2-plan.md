# Step 2 of the plan from here: the bell, learned case by case, and what she is told

Planner's note, written 2026-11-28, 21:20, **before any learned judge was run on the bell rounds of the run
with seed 3** (`2026-11-28_20-58-33`, scene 15; the language model has been run on its even rounds, the
judges on none). The plan is in `PLANNER.md`, "The plan from here".

## What is measured

She starts from what her 135 cases of shots taught. Bell cases are added a few at a time, and each time
the 25 even bell rounds of seed 3 are judged. Script: `planner/experiments/nal/bell_curve.py`.

- **Cases to add:** the odd bell rounds of the runs with seed 2 and seed 3, 50 in all. 0, 1, 2, 5, 10, 25
  and 50 of them, drawn at random 20 times for each number (seeded) and averaged.
- **Two ways of holding a case:**
  - *A, as it stands:* nothing in a case says what kind of sound it was.
  - *B:* one more plain property of the sound, what her ears called it (a gunshot, an alarm), beside
    muffled or clear. Nothing is written for bells; rules over two properties can then be about one kind
    of sound.
- **Judges:** "pool two" (conclusions added up) and "plain two" (the pure choice rule), unchanged. The words
  stay as the shots taught them.
- **Counted:** in how many of the 25 rounds the one who rang is named; in how many of the 23 where it can
  be told it comes first.

**Told, with no cases at all (in B):** one sentence in the form her rules have, with the truth value a told
sentence gets (1.0; 0.9), which is nine cases' worth of evidence:

- *right:* "when the sound is an alarm, one with empty hands is the one who made it";
- *wrong:* "when the sound is an alarm, a Cow is the one who made it", and then bell cases added as above,
  to see them correct it.

## Expected

- **A:** she cannot tell a bell from a shot, so the 16 shot cases with empty hands speak against every
  ringer until bell cases outweigh them: named in under 5 of 25 up to 5 cases, and still under 20 at 50.
- **B, pool two:** named in at least 15 of 25 with 5 cases and at least 22 with 25.
- **B, plain two:** slower, since one rule decides and "empty hands: never" stays the most confident for a
  while: at least 20 of 25 only from 10 cases on.
- **Told right:** with the one sentence and no case, "pool two" names the one who rang in at least 15 of 25.
- **Told wrong:** with no case the Cow is named in the rounds where one stands by; with 25 cases it no
  longer is, and the one who rang is named as often as without the wrong sentence, give or take 2 rounds.
- **What it would show:** whether her cases have to say what kind of sound they were (B against A), how
  many cases a new kind takes, and that a told sentence is a start her cases can overrule.

## What came of it (2026-11-28, 21:18)

`bell_curve.py`, once. The 25 even bell rounds of seed 3 (23 can be told; a Cow stands by in 3). Named, of
25, with so many bell cases added to the 135 of shots (averages over 20 draws):

| Bell cases | 0 | 1 | 2 | 5 | 10 | 25 | 50 |
|---|---|---|---|---|---|---|---|
| A, pool two | 0 | 0.3 | 2.1 | 6.1 | 11.8 | 20.2 | 25 |
| B, pool two | 0 | 0.9 | 4.0 | 9.7 | 15.9 | 24.0 | 25 |
| B, pool two, told right | 0 | 3.6 | 6.0 | 12.0 | 18.4 | 24.6 | 25 |
| A and B, plain two (the pure choice rule) | 16 | 16 | 16 | 22 | 22 | 22 | 22 |
| B, plain two, told right | 16 | 19.3 | 18.4 | 22 | 22 | 22 | 22 |

First, of the 23 that can be told: pool two 20 up to 5 cases, 22 to 23 from 25 on; plain two 22 from the
start, 23 with 50 cases. The language model alone on the same rounds: named 6, first in 18 of 25.

Against what was expected, most of it wrong:

- **A:** expected under 5 named up to 5 cases and still under 20 at 50. It was 6 at 5 and all 25 at 50:
  bell cases outweigh the shots sooner than I thought, with nothing saying which kind a case was.
- **B, pool two:** expected at least 15 with 5 cases and 22 with 25. It was 10 and 24. Saying what kind
  of sound a case was helps the pooled judge, by about a third fewer cases, and no more.
- **B, plain two:** expected slower than the pooled judge. It is far faster, and what kind of sound a case
  was makes no difference to it. **With no bell case at all the pure choice rule names the one who rang
  in 16 of 25 rounds and puts it first in 22 of 23;** with 5 cases it names 22. One confident rule about
  the place decides, and what her shots taught about hands gets no say. What limits it on shots (one
  rule decides) is what lets it carry over.
- **Told right:** expected at least 15 named with the one sentence and no case. It was 0 for the pooled
  judge: the sentence stands on one rule, against some eight rules that each say "empty hands: never"
  from the same 16 creatures. This is the pooled judge's evidence counted several times, at work. With
  cases the sentence is worth two or three rounds.
- **Told wrong:** expected the Cow to be named until cases correct it. It was never named because of the
  sentence; every number is the same as without it. So it did no harm, and it also shows a told sentence,
  entered like this, hardly counts either way.
- **A blemish of the choice rule:** with fewer than 25 bell cases it names the Cow as the ringer in 1 of
  the 3 rounds where one stands by, told or not.

**What it shows:** a kind of sound of its own is not needed for the choice rule, and buys the pooled judge
only a little. A new kind of sound takes the choice rule no cases to rank and 5 to name; the pooled judge
about 25. How a told sentence should enter is open: as nine cases on one rule it is too weak to matter.
