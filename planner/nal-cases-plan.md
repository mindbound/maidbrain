# Learning who made a sound from cases: the plan

Planner's note, written 2026-11-28, 16:35, **before any round of Core's scene 14 was read** (only Core's
description of how it is built, `messages/m1795876500000-core-cases-built`). It is the first step of
`planner/nal-knowledge-not-code.md` and follows the guidelines in `PLANNER.md` ("Guidelines for the NARS and
NAL work"). Nothing here is built. The lead reviews it first: the property list, where a label comes from,
the judges and ONA's encoding are choices the result depends on.

## The question

v3 names the one who fired from three properties I picked by hand (at the spot, can fire, behind something).
Can the same be done with **no code written for that question**: she perceives creatures and a sound, is
told in some cases who made it, and learns from those what marks a maker? And does a NARS, used the way it
is meant to be, learn the same from the same cases?

## Material

- Core's run `2026-11-28_16-08-07`, scene 14: 84 rounds of a clear shot in her sight. 72 near (a Pillager,
  Villager or Husk fires a pistol; standing by 1.5 to 6 blocks off: nobody, a Pillager with a pistol that
  does not fire, a Pillager with a crossbow, a Husk with a sword, an empty-handed Villager, a Cow) and 12 far
  (14 to 16 blocks, no hand made out).
- **The odd rounds are her cases, the even rounds the test.** Nothing is tuned on the even ones.
- **The label** (who fired) is the manifest's. In the game she has no such knowledge yet; it stands for
  being told by her master, or for seeing it for certain. Where labels come from in play is an open design
  question and not part of this experiment.

## What she perceives of a creature when a sound is heard

Her senses' fields as they are, nothing chosen for shots:

| Property | From |
|---|---|
| its kind (`type`) | `seen` |
| what its hand holds: the item's id, empty, or not made out | `seen.hand` |
| in her sight, or how it left | `seen`, `left` |
| moving or still | `seen.doing` |
| how far from her, in steps of 4 blocks | `seen.at`, `self.at` |
| how far from where the sound was placed, counted in the sound's own give or take (within 1, 2, 4, more) | `seen.at`, `heard.est`, `heard.r` |

The last is the one built-in principle used: a thing can be set against the place of an event. The distance
from her is in the list on purpose: by the scene's build the one who fires stands 7 to 10 blocks from her,
so it is a ready-made superstition.

## The learners and judges

**Plain counting with NAL's functions.** For every property: how often one that had it was the maker
(induction, a case one unit of evidence), with frequency and confidence. Then, for a new round, each
creature is judged four ways from the same counts, all reported:

1. *One rule:* the most confident rule that applies to it decides (NAL's choice rule).
2. *One rule over two properties:* the same, with pairs of properties learned as rules too.
3. *Likeness:* v3's shape (comparison with the maker, then analogy), over all properties with their learned
   truth instead of three picked ones.
4. *Naive Bayes* on the same counts: not NAL, the yardstick of plain statistics.

Beside them: v3 as held, and "the one nearest the sound".

**ONA in its own regime** (ONA-MB as committed, no change): one reasoner for the whole odd half, the rounds
in order, a round as events in time and nothing told as a lasting belief:

    <{c7} --> pillager>. :|:           each creature, as she first sees it
    <{c7} --> [pistol]>. :|:           what its hand holds, if made out
    <{c7} --> [atsound]>. :|:          when the shot is heard: those within its give or take
    <{c7} --> [fired]>. :|:            the label, for the one who fired; nothing for the others

Those that do not fire count against a rule through a failed anticipation
(`*anticipationfailureconfidence=0.9`, ONA-MB's setting). After the odd half its rules
`<<{$1} --> [P]> =/> <{$1} --> [fired]>>` are read out; on an even round the creatures are given the same
way without the label and it is asked of each whether it will fire. The odd half is run in 10 shuffled
orders.

## Measures

- On the even rounds with someone standing by: the one who fired first; named wrong a round; the words'
  worth; Brier score. As in the scoring plan.
- For ONA: each rule's frequency against the counted share; rules it holds with an expectation above 0.6
  whose counted share is under 0.5 (superstitions); the spread over the 10 orders.
- **Transfer, with nothing changed and no further cases:** (a) the second run's scenes 7, 9 and 10, even
  rounds: shots in her sight in another layout; (b) its scenes 1, 12 and 13: the one who fired is hidden.
- The report counts, for every judge: constants, what was told, what was learned.

## Expected, from how the scene is built

- Counted shares: holds the pistol about 0.86 (36 who fire and 6 who do not, in the 36 near odd rounds);
  within the sound's give or take 0.85 to 0.95; a Cow 0; the other kinds 0.5 to 0.67, so the kind tells
  little; 4 to 8 and 8 to 12 blocks from her about 0.7 to 0.8, the superstition.
- Scene 14, even rounds: every judge, v3 and "nearest" put the one who fired first in at least 85 %. The
  scene is easy; the rounds that part the judges are the 6 where a second pistol stands by, which only the
  place can tell.
- Transfer (a): judges 1 and 2 hold; 3 and 4 lose rounds in scene 10, where the one who fires stands 11
  blocks off and the superstition counts against it.
- Transfer (b): **fails for every learned judge.** Every maker in the cases was in her sight, so a hidden
  one is unlike a maker. What v3 knows here ("behind something" agrees with a blocked sound) is not in these
  cases. That is the finding to expect: what cases teach ends where the cases end, and the next cases needed
  are blocked sounds whose maker she learns afterwards.
- ONA: its single-property rules within 0.1 of the counted shares where a property came up 10 times or more;
  first on the even rounds within 2 rounds of judge 1; some superstitions; a visible spread over orders.

**The bar for going on with this line:** on scene 14's even rounds and in transfer (a), the best learned
judge is within 2 rounds of v3. If so, the hand-picking in v3 bought nothing there and the learned form
replaces it for sounds made in her sight. If not, the note says which piece of knowledge was missing and
where it should come from.

## For the lead to decide or correct

1. The property list, above all the two distances.
2. ONA's encoding: properties as events on a creature's own name, the label as `[fired]`, misses through
   failed anticipations. A different encoding, or temporal order between sight and sound, would be yours to
   say.
3. Whether the naive Bayes yardstick is wanted.
4. Where labels would come from in play (told by the master; seen for certain; a later sighting). Not
   needed to run this, needed before anything of it goes into the mod.
