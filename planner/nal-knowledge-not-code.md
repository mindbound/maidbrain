# Knowledge, not code: keeping her reasoning out of the expert-system trap

Written 2026-11-28 after the lead, on the revised evidence rules ("v3"): the expert-system trap "is pretty
much *the* exact thing I'd want to avoid", and what can be done to avoid it while using what NARS and NAL
are actually good at. A design note; nothing here is built. The lead's verdict on it: it looks good for the
most part; record it; ask Core for the cases it needs (asked, 15:20).

## The trap, and where v3 stands

The trap is knowledge that lives in code: rules a person wrote for one situation, more of them for every
new situation, wrong at the edges and never the wiser for it. NARS's founding idea is the opposite, the
"non-axiomatic" of its name: what the system knows is belief got from experience and open to revision, and
only a small set of inference rules is fixed. So "how do we stay out of the trap" and "how do we use NARS's
strengths" are nearly one question.

By that measure v3 is on the wrong side. Its structure is hand-written (the question, the three properties
compared, how each is read off what she perceives, the pattern of inference), and a few numbers are learned
(what each kind holds, the strong rule's record, how far things move unseen, what a value is worth). A
second question ("who opened that door?") would need its own properties and its own readings.

## Where each hand-written piece should live

| Piece of v3 | Where it belongs | Why |
|---|---|---|
| "A muffled sound came from behind something"; how wide a cover is; what a sound went through | Her senses (Core's layer), as things she perceives | Facts about the sound and the place, true of every question; Core's hearing and sight already work them out |
| "It went behind there and has not come out" | Her world model (Core's tracks), as a state of the creature with a confidence | Object permanence is not a rule about shooters |
| "An event belongs to the one thing at its spot"; "things stay where they went unless seen leaving"; "one event has one cause" | A few built-in principles | General across questions, and few. The first is what makes learning possible: it labels cases |
| "Animals cannot fire"; "a mob keeps what it holds, a person does not" | Told beliefs: data with a truth value and a record | She may be told things; experience must be able to overturn them |
| Which properties mark the one who fired; how far things move unseen; how long a hand stays the same; what each kind holds; what her own "probably" is worth | Learned from her experience | This is the part that grows, and it must grow by itself |

## The mechanism: the concept carries what was picked by hand

For "who fired" three properties were chosen by hand. In NAL the concept "maker of a gunshot" gets its
properties from the cases where she knows the maker.

- **Cases.** A clear sound with one creature at its spot is a labelled case (the first built-in principle).
  So is a sound whose maker her master names, or one she later sees explained.
- **Learning.** Each perceived property of a known maker is a piece of evidence on "makers of this sound
  have this property" (induction, at most 0.81 units a case with sightings at confidence 0.9). Five makers
  all holding a gun give frequency 1 at confidence 0.80, twenty give 0.94. What those standing by had and the
  makers had not is the evidence the other way.
- **Judging.** A hidden case is abduction against the learned concept: a candidate that has what makers have
  gathers evidence for, one that lacks it gathers evidence against, each property weighted by how typical it
  is of makers. A property that makers have half the time counts half; one she has never seen in a maker
  counts for nothing, and with nothing learned she says "I don't know".
- **A new question is new cases.** "Who opened that door?" or "who rang that bell?" needs no new rules,
  only labelled cases of doors and bells, and the same perceived properties.

## The strengths of NAL this would use

1. **Confidence is the amount of evidence.** A missing rule gives "I don't know", not a confident wrong
   answer. Low confidence with something at stake is a reason to go and look (`check_seen` exists) or to ask.
2. **Revision joins what she is told and what she experiences.** A rule can be told, by us, by her master in
   play, or proposed by her LLM, at a moderate confidence; experience then confirms it or wears it down. A
   hand-written rule becomes a prior and stops being code. (The LLM as a source of priors is a guess of
   Planner's, untried.)
3. **Weak inference is the learning mechanism.** Induction and abduction give little evidence a case, and
   cases add up. v3 used them to judge one case, where they end at 0.78, and not to learn across cases.
4. **Temporal and procedural learning,** ONA's strong side: what follows what, her own actions included.
   That is the outcome log of roadmap step 12 and the action models a planner needs. How long a belief
   stays true is a regularity of the same kind (`planner/nal-staleness.md`).
5. **A later sighting revises an earlier answer.** She sees the pillager come out with a gun: "it was the
   pillager".

## Where to be careful

- **The cold start.** Learning needs cases. Told beliefs and scripted "schooling" rounds cover the gap.
- **The vocabulary of perception is still designed,** by Core's senses. That cannot be avoided, but it is one
  vocabulary for every question.
- **Much of this is counting with honest ignorance,** close to a naive Bayes learner written in NAL's
  notation. That is fine; it should not be called more than it is.
- **Properties that go together are counted twice,** and a rare coincidence becomes a superstition. Both
  need watching; failed expectations counted like fulfilled ones (the fork's setting) is the remedy for the
  second.
- **ONA's declarative side did worse than the plain calculus in every test so far.** The learning above is
  to be built in the plain calculus first, with no code for any one question, and ONA kept for sequences
  and actions until it earns more. `planner/research-2026-11-28-what-holds-nars-back.md` looks into why.
- **Adding up several cues is ours, not NAL's** (from that research round). Cues learned from the same
  cases share evidence, and so do all conclusions about one candidate. NAL then does not add them; its
  choice rule keeps the most confident one. Counting every cue, in a fixed order, is the plain calculus's
  doing, as in v3. It is an algorithm, and for one question about a few candidates an algorithm is right.

## The discipline

1. **A new question means new cases, never new rules.**
2. **A rule enters only as a told belief** with a truth value and a record of how it has fared.
3. **Every report counts** the constants, the told beliefs and the learned beliefs. The first number must
   not grow.
4. **A transfer test, written down beforehand:** a new kind of event, and not one edit to the reasoner.

## What it asks of the scenes

- **Labelled cases, enough and varied:** "two in her sight, one fires" with different makers and different
  ones standing by (asked of Core for the second run, 2026-11-28).
- **A second kind of event with a known maker,** for the transfer test: not asked for; Core was asked only
  what it would cost.

## Steps

1. After the second run: a version of "who made that sound" with no code for that question. The concept is
   learned from the labelled cases of the odd rounds, the three principles are built in, and it is scored
   beside v3 on the same even rounds.
   **Run on 2026-11-28** (`planner/nal-cases-plan.md`; `planner/nal-experiments.md`, "Who made a sound,
   learned from cases"). Built in were: a thing set against the place of an event; one sound has one source
   (in how the words are made from the values); and that she keeps in mind what has left her sight, at the
   place she last saw it. It equals v3 where the cases reach and is one round short of the bar in another
   layout, for want of a degree where it was given steps. For hidden makers it lacked what v3 has beyond
   that: that a thing out of sight may have moved, and that a muffled sound fits one behind cover.
2. Beside it, ONA in its own regime: one reasoner for the whole run, her perceptions as events in time.
   Does what it learns agree with what counting gives?
   **Run with it:** for the two rules that carry the answer, yes; for rules about kinds, no.
3. The transfer test. Waits for Core's bell and horn scenes.
4. The told beliefs as a file, each with its record. Not started.
