# Staleness: what gets old in her beliefs, and what to do about it

Written 2026-11-28 after the lead's remark that concepts might want "a TTL or some other staleness measure".
A design note; nothing here is built.

## Three things get old

1. **What a belief says.** She saw her master at the bunker; is he still there?
2. **A concept's place in memory.** Is this still worth the room?
3. **A name.** The atom for a creature that despawned an hour ago.

## What ONA has (read from ONA-MB's source)

- **A belief's truth.** Two kinds only. An event's confidence is multiplied by 0.8 for every cycle between its
  time and now (`Truth_Projection`, `TRUTH_PROJECTION_DECAY`): after 20 cycles a 0.9 is 0.01. A lasting
  ("eternal") belief never changes by itself.
- **A concept's place.** `usefulness = uses / (cycles since the last use + 1)`, squashed to 0..1. When memory
  is full, the least useful concept goes. Nothing is removed before that. A statement told as a lasting
  belief gets a million uses at once (`ETERNAL_INPUT_USAGE_BOOST`). That is why what she was told survived
  the flood of derived concepts (`mb/measure_survival.py`): the derived ones are a million times less useful.
- **A name.** Never given back.

So ONA has a measure of staleness for concepts, and it works. For beliefs it has two extremes and nothing
between them.

## What Maid Brain's observations are

Neither. "He is at the bunker", "it holds a crossbow", "the door is open", "the chest has wheat in it",
"it is alive" are states: true for a while, each kind for its own while. As events they are forgotten in
seconds; as lasting beliefs they are held with full confidence for ever, and with the usage boost a stale
one outlives everything.

## A TTL, in NAL's terms

NAL's answer to "is it still so" is projection: the confidence of an observation falls with the time since.
A time to live is the blunt form of that: full confidence until the time is up, then nothing. The soft form
is better for her (she can say "he was at the bunker a while ago" with a hedge) and gives the hard form for
free: forget a belief when its confidence has fallen below what can matter.

What is missing in ONA is that the horizon is one number for everything. What the first recording showed is
that it has to depend on the kind of thing and the kind of fact: her master's hand changed in 6 of 20
readings 3.5 s apart, a pillager's never; a creature standing still stays where it is, a running one does
not. `evidence_v2` in `replay.py` already does this outside the reasoner: for a place, confidence is
divided by 1 + spread / radius, a horizon of "the time it needs to cross the spot"; for a hand, a fixed
horizon.

**Proposal: a horizon carried by the belief.** A third kind beside event and lasting: a state, with the time
it was observed and a horizon τ. Its confidence at time t is `c / (1 + (t - observed) / τ)`. τ = 0 is
an event, τ = ∞ a lasting belief, so the two existing kinds are its ends. The feeder gives τ, or it is
learned.

## Where the horizon comes from

It can be learned, with what the fork got today. "What I saw g ago still holds" is a rule like any other:
each time she sees the same thing again after a gap g, the rule held or did not. With failed anticipations
counted like successes (`*anticipationfailureconfidence`), its frequency is the share of times it held. One
such rule per kind of fact, kind of creature and length of gap is the horizon, as evidence: for her master's
hand at 3.5 s it would stand near 0.7 after the first recording, for a pillager's at 1.0.

This is the same idea as the staleness measure the lead asked for, with the measure itself learned from
what she perceives instead of set by us.

## Concepts and names

- **Concepts:** ONA's usefulness can stay. One change is worth considering once states exist: a belief whose
  confidence has fallen to nothing should not hold its concept in memory by its uses alone (usefulness times
  what its belief is still worth). And an observation should not get the million uses of a told truth.
- **Names:** counted per atom; an atom is given back when the last concept that uses it is forgotten. Needed
  for a reasoner that runs for days, and before anything is saved to disk.

## Order

Nothing here is built before recordings show the need. If it comes to building: the state kind first (it
is small: one field and one line in projection), then learned horizons (an experiment on recordings before
anything in the reasoner), then names.
