# The first step models: a walk, a container visit, a harvest

2026-12-02, 10:50. Draft 1, Planner's, at the lead's word of 10:38 ("I think we could do that, yes"). Groundwork
for the simulator (Design A in `PLANNER.md`); nothing here is built into the mod and nothing is asked of Core.
What it stands on: the 65 lines of her outcome log from play (game days 60 to 64, written by 0.24.2, 0.24.3 and
0.24.5), three senses recordings, and Core's source at 06db338 (0.25.1). The lines themselves are in
`planner/outcome-log-fields.md`, test by test; this note is what they add up to.

**Scored twice so far**, each time on lines that came after what was said: 2026-12-02 at 23:30 (20 lines: of 16
things said, 8 held and 5 missed) and 2026-12-03 at 10:06 (25 lines, three harvests with the crops' stages: of 9
things said, 7 held and 2 held twice of three). Two sections near the end; after them, what Core's test world
showed of the Field the same day (the growth model's form comes from there). The text below is as it was
written; where later lines contradict it, a note in square brackets says so.

## In short

1. **A step model answers three things for one step before she takes it:** how it ends (done, or failed and
   why), how long it takes, and what it changes (her bag, where she is, what she believes of a chest or a
   field). Each of the three models below is a small piece of our own executor restated, plus numbers that are
   learned from her log and never written down.
2. **Walk:** her pathfinder's estimate, plus what the same route has cost over the estimate before. The
   difference between estimate and walk belongs to the route: the same route repeats to a tick or two, and
   routes differ from each other by up to 85 ticks. So a walk she has made is known closely, and a walk she has
   not made is known only as well as the estimate is good on that ground.
3. **Container visit:** the time at the chests is the same every time for the same place and the same number of
   chests opened [under one version of the mod: 96 became 83 at the bunker with 0.25.1; see the scoring].
   Whether she finds what she believes is there has not depended on how old her memory was, in these lines: it
   depended on whether someone else had been at the chest.
4. **Harvest:** left alone, she brings as much Wheat as there were ripe crops when she began (19 of 19, 3 of 3:
   two cases), cuts one in about ten ticks, and the rest of the time asked is waiting. How many crops will be
   ripe at a time she has not looked cannot be said from four intervals.
5. **Tried on the 65 lines, each step said from the lines before it:** half the steps within 2 ticks, nine in
   ten within 44, the worst 85 (the hillside, each first time). Whole runs of Harvest Time within 1%. **This
   flatters the models** and the section on the backtest says by how much and why: they were chosen after
   reading these lines, three quarters of a Harvest Time run is a wait whose length is asked for, and the lines
   hold four destinations, one season, one failed step and no step set aside.
6. **What is said before the next lines** is at the end, with numbers.

## What a step model is

For a step kind (go_to, take, store, look_in, work_as, stay, ...), given what she believes when the step
would begin, a model gives outcomes with their chances:

| Asked of the model | Its answer | Where it comes from |
|---|---|---|
| How does it end? | `done`, or `failed` with the errand's why key (`no_way`, `nothing_found`, `no_room`, ...) | Our executor's own rules, set against what she believes; the chance that her belief is wrong, learned |
| How long? | Ticks, as a middle value and a spread | Our pathfinder's estimate and the asked times; what they miss, learned per route and per place |
| What changes? | Her bag, her position, her beliefs (a chest she has just opened she knows exactly) | Our executor's own rules |

"What she believes" is a snapshot: where she is, her bag, what she remembers of each container at a place and
how old that is, the crops she remembers at a place and how old that is, her places, her home area, the time
and season. The simulator's world (`SimWorld` in `PLANNER.md`) is that snapshot moved forward by these
models; the routine itself is run by the unmodified interpreter.

This keeps to "What may be written by hand" in `PLANNER.md`: the structure restates our own code and can be
checked against the real executor on one scripted scene; every number is learned with its record beside it;
nothing says what the game's content does. The harvest shows what the rule is for. From memory of the game's
loot (not checked in this pack's data), a ripe wheat crop gives one Wheat and one seed plus up to three more,
2.7 seeds on average, and replanting takes one back: a hand-written yield would have been 1.7 seeds a crop. Her
lines say 2.53 (210 seeds for 83 Wheat). Why is not known to Planner, and the model does not need to know.

## Walk

**Form.** A walk's ticks = the pathfinder's estimate for it + what this route costs over the estimate. The log
has both sides for every walk she made (`walk.expected`, `walk.actual`). For a walk she has not begun, the
simulator has to ask the pathfinder for the estimate (see "For the build").

**What the lines show** (`actual` minus `expected`, in ticks; a bar where the mod's version changed):

| Route | Blocks | 0.24.2 | 0.24.3 | 0.24.5 | Ticks taken |
|---|---|---|---|---|---|
| storage room to Field | 11 to 12 | −2 | −2, −2 | −5, −5 | 35, five times |
| bunker to storage room | 43 | +6 | +6, +5 | +5, +5 | 158, 158, 157, 157, 157 |
| Field (wherever she stopped) to bunker | 38 to 52 | −3 | −3, −4 | −4, −3 | 118 to 160 |
| to the storage room from elsewhere | 25 to 45 | +5, +7, +6 | +5, +6, +11 | −5, −3, +1 | 75 to 172 |
| up to Lookout Point | 56 to 83 | +71 | +71, +69 | +80 | 291 to 391 |
| down from it to her master | 69 to 91 | +51 | +49, +45 | +11 | 305 to 332 |
| home after a put-away | 24 to 37 | no estimate | no estimate | 71 said, 45 taken | 45 to 135 |

Three things follow.

- **The difference is the route's.** Within a version, the same route gives the same difference to a tick or
  two, and so does the same place approached from different spots (the storage room: +5, +6, +7). Between
  routes it runs from −5 to +80. A walk's uncertainty is therefore almost all "which ground is this", and
  hardly at all "how did it go this time".
- **The estimate changes with the mod.** 0.24.5 moved the storage room's and the Field's figures by 3 to 10
  ticks; 0.24.7 puts the climb into the estimate and 0.24.9 the way down. What is learned over the estimate
  holds only within a version (hence the `version` line of 0.24.8). The ticks a named route took do not
  change with the version: 35 and 157 are the same across all three.
- **Where a walk ends is our own rule,** and the model restates it: within 2.5 blocks of a place, within reach
  of the first container, at the edge of her home area on the way home (71 said, 45 taken: the estimate went
  to the middle).

**The model, as tried.** For a walk it takes the closest case it has, in this order: the same route under the
same version; walks to the same place under it; what the same route took under any version; all her walks
under this version; the estimate alone; her usual pace over the straight-line distance when there is no
estimate. "Her master" and "home" count as places of their own. The spread goes with the level: a tick or two
at the first, some ten ticks at the second and third, and at the fourth and fifth whatever the estimate misses
on that ground, which on the hillside was 45 to 85 ticks on walks of 290 to 390.

**Does she arrive?** In these lines always: 36 walks, none ended short. With no failure in 36 the chance of
one is put at about 1.4%, and below 5.2% with nineteen chances in twenty (a Beta(½, ½) prior). That figure is
not the model, though. A walk fails because of where it leads (water she will not cross, a wall), and the same
walk then fails every time: Core's self-test has such a walk (the walled-in cage: twelve plans in twelve
seconds, `no_way`). So the pathfinder is asked: a whole plan means she arrives, a partial one means the estimate is a
lower bound and the walk is in doubt, and the learned rate covers only what is left (set aside by something
more urgent, stuck on the way).

**Not in it yet:** a walk on ground she has never walked; a walk at night or with creatures about (getting to
safety sets a step aside: no line has `paused` above 0 so far); another dimension; a ship.

## Container visit

**Time at the chests** (the step's ticks after its walk):

| Step | Place | Chests opened | Ticks, each time |
|---|---|---|---|
| store | bunker | 3 of 3 | 96, 96, 96, 96, 96 |
| store | storage room | 2 of 2 | 49 seven times, 48 once |
| take | storage room | 1 of 2 | 18, 18, 18, 18, 18 |
| take (the one that failed) | storage room | 2 of 2 | 48 |

The model: as last time for the same step, place and number of chests; before there is a last time, 18 ticks
and 30 for each chest after the first. How many she opens is our own rule (`world/ContainerSteps`): a Take
goes to the chest she believes holds enough and stops there, else through all she knows at the place; a Store
goes through all. Said that way before each line, the count was right in 19 of 19.

**What she finds.** Her memory of each chest, each time she came back to it (a chest she knows exactly on
leaving it):

| Chest | Visits | Away, in ticks | Found changed |
|---|---|---|---|
| bunker, first | 5 | 8,148 to 170,376 | never |
| bunker, second | 5 | the same | never |
| bunker, third | 5 | the same | once, after 15,631 (four of five kinds as believed) |
| storage room, first | 9 | 843 to 232,861 | never |
| storage room, second | 14 | 843 to 230,421 | twice: after 230,421 (none of three kinds as believed) and after 4,797 |

Three changes in 38 returns. Age did not predict them: two chests were as she remembered after seven and
after nearly ten game days, and one was not after a fifth of a day. All three were someone else's doing: the
first by the lead's word (2026-11-29), the other two by inference (75 seeds that left the bunker and turned up
in the storage room between days 60 and 61).

- **The form the model takes:** changes by others come to a chest at some rate, so the chance that it is still
  as she left it falls with the time away. With a rate learned per place and a weak prior, three changes in
  1,277,453 chest-ticks give about one change per chest in 18 game days: still as she left it after a day with
  chance 0.94, after ten days 0.55.
- **What that figure is worth:** little yet. The changes are not spread evenly in time; they are what her
  master did on the days he tested things. A rate per place is the right first form, the number will move, and
  what would really tell her is the roadmap's "What others do around her": a chest someone was seen at since
  she last looked is in doubt, and the others are not.
- **A Take, then:** it is also a look. She gets what was asked if at least that much is there, and afterwards
  she knows the chest. Of five Takes of a counted kind she believed enough was there every time and got it
  every time; the one Take with nothing believed found nothing and failed. The rule has not yet had to say
  "no" where she believed "yes", so it is untested where it matters.
- **A Store:** in 13 Stores everything fit, and the room she believed free was the room she found in 12 (once
  63 believed, 65 found). No full chest has occurred.

## Harvest (Work as, the Farm task, at the Field)

| Day | Asked | Ripe of 24 as she began | Wheat | Seeds | Since her last harvest there | Her master |
|---|---|---|---|---|---|---|
| 60 | 2 h | 24 | 37 | 94 | | Bone Meal; her bag was touched |
| 61 | 2 h | 20 | 21 | 54 | 13,620 ticks | Bone Meal; seen 2 blocks off |
| 62 | 2 h | 0 | 3 | 5 | 6,169 | Bone Meal; seen 3 blocks off |
| 63 | 2 h | 19 | 19 | 49 | 20,242 | left the crops alone; seen 4 blocks off |
| 64 | ½ h | 3 | 3 | 8 | 13,563 | left the crops alone; seen 4 blocks off |

- **How much.** Wheat = the crops ripe as she begins, when nobody else has a hand in it: 19 and 3, two cases
  of two (both left alone by the lead's word, the second given on 2026-12-02 at 11:27). With Bone Meal she
  brought more each time (13, 1 and 3 more). Her count of ripe crops is fresh then
  (17 to 30 ticks old: she looks as she arrives), so this half of the model needs no guess about growth [it
  does: that age is of her newest look at any crop, and one crop can be far older in her memory; on day 65 she
  brought 2 Wheat with 1 ripe remembered. See the second scoring]. Seeds:
  2.53 a Wheat over all five (1.67 to 2.67 in single steps).
- **How long it needs.** One recording has every cut: 19 crops between the 5th and the 193rd tick of the step,
  one every ten ticks, and nothing in the 1,800 ticks after. The step takes the time asked whatever she finds
  (2,000 and 500 ticks). So the time asked is the routine's choice, and the time needed is about ten ticks a
  ripe crop: on day 63 a tenth of what was asked. `gain_at` (0.24.6) will say this in every line; no line of
  play has it yet. [It does not say this: `gain_at.last` is when the last drop reached her bag, about a hundred
  ticks after the last cut in the one line that has it. See the scoring.]
- **Before she is there.** How many crops are ripe at a time she has not looked is a different question, and
  the lines cannot answer it: the same 13,600 ticks gave 20 ripe once and 3 once. Bone Meal was on the field
  on three of the five days; the season's term changed; and the time that passed is not the time the field
  grew, which only happens while that ground is loaded, and she does not know when it was. What the model can
  honestly give here is wide, and the better plan is to look first: go, count, then decide how long to work.
- **What it asks of the routine language** is already on the list for phase 3 (`PLANNER.md`, spec changes): a
  sensor for the ripe crops she remembers at a place and how old that is. With it, "work until nothing is ripe"
  can be written, where "work 2 h" is written now.

## The backtest

`planner/experiments/outcomes/backtest_steps.py` goes through the log once. Before each step line it says the
step's ticks from the lines above only, then reads the line, scores itself and learns from it. Said minus
taken, in ticks, on the lead's 65 lines (48 steps done and never set aside):

| What was said | Cases | Middle | Half within | Nine in ten within | Worst |
|---|---|---|---|---|---|
| **A step's ticks** | 48 | 0 | 1.5 | 43.5 | 84.5 |
| **A walk's ticks** | 35 | −1 | 4 | 45.5 | 84.5 |
| ... by the same route, same version | 6 | +0.5 | 0.5 | 4 | 4 |
| ... by the same place, same version | 10 | −1 | 2 | 10 | 10 |
| ... by the same route, an older version | 3 | 0 | 0 | 11 | 11 |
| ... by the estimate alone (a version's first walk) | 3 | −5 | 5 | 5 | 5 |
| ... by all her walks under the version | 10 | −29 | 33 | 84.5 | 84.5 |
| ... by her pace (no estimate) | 3 | +19 | 19 | 33 | 33 |
| The time at the chests, as last time | 15 | 0 | 0 | 1 | 1 |
| The time at the chests, first time (18 and 30) | 3 | −1 | 1 | 18 | 18 |
| **A whole run or errand** | 12 | −6 | 15 | 100 | 112 |

Whole runs, said against taken: Harvest Time five times within 0.6% (within 2.4% of the part that is not a
wait); Lookout +0.4% where the climb had been walked under that version and −5.6% where it had not (−13.7% of
the part that is not a wait); the two go-and-look errands −6.6% and −4.5%; the three put-aways −1.2%, +5.6%
and +13.6% (the walk home, see above).

**How to read it.**

- **It is the right shape, not a proof.** The table's own split says what the models know: a walk seen before
  is said to a few ticks, and a walk not seen before is said as badly as the estimate is off on that ground.
  The ten cases "by all her walks" are nearly all the hillside, up or down, the first time under a version.
- **The models were chosen after these lines were read.** Each number is said from earlier lines, but the
  order of cases, the 18 and 30, and "her master and home are places" were all picked with the lines in view.
  Only lines written after this note count as a test, and the script as committed with it is what they are
  scored by.
- **Much of a run is not predicted at all.** 2,000 of Harvest Time's 2,650 ticks and 1,060 of Lookout's 1,700
  are waits whose length the routine asks for. The figures "of the part that is not a wait" are the ones to
  go by.
- **The lines are narrow:** one maid, one base, four destinations, five game days of one autumn, three
  versions of the mod, one failed step, none set aside, none at night.
- **Against the kill criterion** ("predicted duration off by more than 50% in the middle, once there are 50
  and more samples"): far inside, on lines that cannot yet fail it. It says the criterion can be met on
  repeated work. It says nothing about work she has not done before.

## What the models do not cover yet

- **Failure.** One failed step in 49. Which steps fail, and how often, cannot be learned from one. What can be
  said without a rate is what our own rules give for certain: no plan, nothing believed there, no room believed.
- **Being set aside** (danger, an errand in between, the end of her shift): no line has it.
- **Other people's doings** as more than a rate: stages 2 and 3 of "What others do around her".
- **The other step kinds:** hand over, come to her master, wait until, look in, look around, mark and forget a
  place, report. Most are short and fixed (look around: 60 ticks, four times of four); `wait_until` is as long
  as the thing it waits for, and needs that thing's model.
- **Other tasks than Farm,** other fields, other crops, other seasons.
- **Her master's word.** A mark (`feedback`, 0.25.1) says whether an outcome was wanted. It does not change
  what happened, so the step models learn from a line marked bad as from any other; a run her master stopped is
  not `done` and its time is left out as before. Marks belong to choosing among plans (Design B's judge), not
  to saying what a plan will do.

## For the build (Design A, when its time comes)

Not a build design; what this draft fixes for it and what it will need.

- **One model per step kind, in plain Java beside `routine/Spec`,** each a pure function from (snapshot, step)
  to outcomes with chances, and a small store of what was learned, read from the outcome log at start and fed
  by each new line. The learned store is keyed as above: route and version; place; step, place and chests
  opened; routine and version for what a run takes over its steps.
- **From Core's side it will need two things, neither asked now:** the pathfinder's estimate for a walk not
  begun, from a spot or place to a place, off the server thread (the log's `expected` is that number for walks
  she made); and the snapshot of what she believes (bag, container memory with ages, crops remembered with
  ages, places, home area).
- **What the simulator says is in the log's own shape and is never written to the log.** A predicted step is a
  step line with the same fields. Then `TrackRecord`'s pure functions (0.25.0: `block`, `daily`, `unusual`) can
  put an imagined run into the words she already reads, as Core offered, and the difference between a
  predicted line and the real one is one subtraction per field.
- **Conformance:** each model and the real executor on the same scripted scene, as `PLANNER.md` has it. The
  first scenes are already in the self-test (the storeroom, "rt track", the walled-in cage).
- **The backtest script is the first version of the scoring** and stays: every new file of lines is run
  through it before anything is changed.

## Said before the next lines (2026-12-02, 10:50; her log ends at line 65, written by 0.24.5)

For the next Harvest Time and Lookout runs, under 0.24.9 or later, with her home where it is now. A new
version starts the learning over the estimate afresh, so the first lines are said from what the routes took
before.

| What | Said |
|---|---|
| storage room to Field | 35 ticks |
| bunker to storage room | 157 ticks |
| home to the storage room | 75 ticks (one case behind it) |
| Take 16 seeds, at the chest | 18 ticks; one chest opened; she gets 16 |
| Store at the bunker, at the chests | 96 ticks, three opened |
| Store at the storage room, at the chests | 49 ticks, two opened |
| Wheat, if the crops are left alone | as many as are ripe when she begins |
| Seeds | 2.5 a Wheat; for 19 Wheat 48, and 41 to 55 with nineteen chances in twenty |
| Harvest Time, the run over its five steps | 6 ticks |
| Lookout, the run over its four steps | 4 ticks |
| home to Lookout Point | 391 ticks by the route's one case; the estimate itself now near 378 (0.24.7) |
| Each of these, from the second time under the new version | within 2 ticks of the first |

And from `planner/outcome-log-fields.md` ("What to look for in the next lines of play"), unchanged: the walk
down within a few ticks of its estimate; level routes where they were; `gain_at.last` at about ten ticks a
crop; `crops_end` with nothing ripe and a small `age`.

A miss on any row is to be written down as a miss, with the line.

## Scored: lines 66 to 85 (2026-12-02, 23:30)

What came: 20 lines written by 0.25.1 on game day 64. A Harvest Time run (½ h), a put-away of the seeds, a
Lookout run, five marks by her master (all good; four outcomes, one run marked twice), and a senses recording
over all of it. The lead's word beforehand: hands off her work in the field. The reader finds none of the 85
lines wrong. Scored by the script as committed with this note (eb82c74); nothing was changed first.

### What was said, and what came

| Said beforehand | Came | |
|---|---|---|
| storage room to Field: 35 ticks | 34 | held |
| bunker to storage room: 157 | 162, from a block off; the estimate fell from 152 to 146 | **missed** |
| home to the storage room: 75 (one case) | 61 from Home, 22 blocks where the one case had 25 | **missed** |
| Take 16 seeds: 18 ticks at the chest, one opened, 16 got | 17, one, 16 | held |
| Store at the bunker: 96 ticks at the chests, three opened | 83, three | **missed** |
| Store at the storage room: 49, two opened | 49 and 49 | held |
| Wheat = the crops ripe as she begins | 7 ripe, 7 Wheat | held |
| Seeds: 2.5 a Wheat | 20 for 7 (2.86); for 7 Wheat the same rule gives 14 to 22 | held |
| Harvest Time over its five steps: 6 ticks | 6 | held |
| Lookout over its four steps: 4 ticks | 4 | held |
| home to Lookout Point: 391; the estimate near 378 | she set out from elsewhere (96 blocks): 401 estimated, 416 taken | not tested |
| the second time under the new version within 2 ticks of the first | only the storage room's chests came twice (49, 49); no walk did | hardly tested |
| the walk down within a few ticks of its estimate | 325 estimated, 321 taken | held |
| level routes where they were (bunker to storage room +5 or +6) | +16 there; storage room to Field −1 | **missed** |
| `gain_at.last` at about ten ticks a crop | first 20, last 180, for 7 crops | **missed** as worded |
| `crops_end`: nothing ripe, a small `age` | nothing ripe; `age` 430 | half |

Eight held, five missed (two of the five are the same walk), one half, two not or hardly tested.

### The script on the new lines

Said minus taken for the eleven new steps: +4, +1, 0, +15, −19, +10, +23, −18, 0, 0, +1.

| Steps | Cases | Middle error | Nine in ten within | Worst | Middle, as a share of the step |
|---|---|---|---|---|---|
| Lines 1 to 65 (the lines the models were chosen on), all | 48 | 1.5 ticks | 43.5 | 84.5 | 0.7% |
| ... without the waits (Work as, stay, look around, accompany) | 35 | 4 | 45.5 | 84.5 | 2.6% |
| **Lines 66 to 85 (after the note), all** | 11 | 4 | 19 | 23 | 4.3% |
| **... without the waits** | 8 | 12 | 23 | 23 | 6.2% |

Runs: Harvest Time +0.1% (its steps' errors cancelled: +4, +1, 0, +15, −19), Lookout −0.9% (−2.3% of the part
that is not a wait), the put-away +20.7% (33 ticks of 157: the walk home again, and the walk to the storage room).

- **On steps that are really predicted, the error after the note is three times the error before it** (12
  ticks against 4, 6.2% of the step against 2.6%), on eight steps. That is the size of "chosen after reading the
  lines", as far as eight steps can say.
- **The worst is much smaller than before (23 against 85),** and that is Core's doing, not the models': the
  estimate now has the climb in it (+15 on 401, where the hillside was +69 to +80 on 222 to 311) and the way
  down (−4 on 325, where it was +45 to +51).
- **Against the kill criterion** (off by more than 50% in the middle): 6% in the middle; one step of the eight
  at 51%, the walk home.

### What the misses say

- **The time at the chests is not a constant of the place.** It holds short walks between the chests, and
  those are the pathfinder's: with 0.25.1 she served the bunker's third chest from another spot (her track in
  the two recordings) and was done in 83 ticks where it had been 96 five times. And where she stands at the end
  is where the next walk begins: the walk to the storage room started a block off and took 5 ticks longer. So
  the two numbers are tied to each other and to the version. For draft 2: keep the time at the chests by
  version as well; better, say it as walks between standing spots plus a fixed time per chest.
- **"What the same route took before" is only good between two points.** Home is an area: 22 blocks this time,
  25 the one time before, 61 ticks against 75. Between the storage room and the Field it held (34 against 35).
  For draft 2: use it only where the straight-line distance is the same; otherwise the estimate.
- **Bunker to storage room.** The estimate fell by 6 and the walk rose by 5, so this route now costs 16 over
  the estimate where it cost 5 or 6 on five walks. One case, from a different starting block. Told to Core.
- **The walk home** was 71 estimated and 45 taken for the second time, to the tick. The model has no rule for
  it. It is our own rule (she is home at the edge of her home area), so draft 2 restates it; it needs her home
  area in the snapshot.
- **`gain_at.last` is not the end of the cutting.** Her bag last grew at the 180th tick. But she stood still
  from the 88th on (the recording), and her memory of the field dates from the 70th (`crops_end.age` 430 of
  500). So the seven crops were cut in about 70 ticks, ten a crop as before, and the drops went on reaching
  her bag for about a hundred ticks more. The time a harvest needs is the later of the two. One line has it;
  the recording no longer times the cuts (since 0.24.6 her own harvest is no news to her ears).
- **`crops_end.age` is the time since she last looked at or cut the crops,** not a sign of how good the count
  is: after her own cuts the count is right whatever the age. Planner's reading of the field was wrong, not the
  line.

### What held, and counts

- **Wheat = the crops ripe as she begins: a third case of three,** and the first said before the line was
  written (7 of 7; days 63 and 64 before it: 19 of 19, 3 of 3). Seeds over all six harvests: 230 for 90 Wheat,
  2.56 a Wheat.
- **A Take got what she believed was there,** a sixth time of six; still never tested where it would say no.
- **The pathfinder's two corrections hold in play** (above).
- **`master` against the recording:** eleven steps, the largest difference 2 ticks.

### The field between harvests

Seven crops were ripe 5,723 ticks after the harvest before; three had been ripe after 13,563. The field is not
of one age: each crop is where its own last cut left it, and the line gives only how many are ripe. Her memory
has every crop's growth stage. **Asked of Core as a want (23:32):** the count of crops at each stage in `crops`
and `crops_end`. With it, each pair of harvests gives 24 crops' growth over a known time, and "how many will be
ripe" becomes something to learn where now it cannot be said.

**Built in 0.25.2** (2026-12-03): `stages`, per crop, how many she remembers at each age. No line has it yet.
What will be done with it, written before any does (00:22):

- **The measure.** Between her look as she left the field and her look as she came back, the counts give how
  far the 24 crops moved up on average. A crop at its last stage cannot show more, so the figure is a floor
  once some are ripe. Counts that go back mean someone else was at the field, and that interval is set aside.
- **The first form of the model.** A crop moves up one stage at a time, at one rate for the field and the
  season, the same at every stage. The steps up in a given time then scatter around rate times ticks, and the
  crops ripe at a later time are those whose stage plus steps reaches the last. From what she remembers of each
  crop and the time gone, that gives a count of ripe crops with a spread, before she has gone to look.
- **The doubt it carries.** The rate is learned for each interval; how much it differs between intervals is
  the spread the simulator uses. It will be wide as long as she cannot tell when the ground was loaded, and
  the lines so far already say so (7 ripe after 5,723 ticks, 3 after 13,563).
- **What would break this form,** and would show in the counts: a rate that differs by stage; a season's term
  that changes it; Bone Meal, which moves crops up at once.

### Next

Draft 2 of the models takes the four changes above. It is not made now: the script stays as committed until
more lines are in, so that those lines are scored by something written before them. What is said for the next
lines is what the script says, and by hand: the walk home from the storage room 45 ticks; bunker to storage
room 162 from the same spot; the bunker's three chests 83 ticks; Wheat = the crops ripe as she begins.

## Scored: lines 86 to 110 (2026-12-03, 10:06)

What came: 25 lines written by 0.25.2 on game day 65. Three Harvest Time runs (½ h) about 5,000 ticks apart, a
put-away, three marks (all good), and a recording over all of it (13,272 ticks). The lead beforehand: the field
in any state, hands off during and between. The reader finds none of the 110 lines wrong. Before these, the
self-test's 364 lines of 0.25.2 were read (Core's copy): its farm of nine has `[0,0,0,0,0,0,0,9]` as she begins
and `[9,0,0,0,0,0,0,0]` as she leaves. The script is still the one committed with draft 1.

### What was said, and what came

| Said beforehand | Came | |
|---|---|---|
| The walk home from the storage room: 45 ticks | 45 | held |
| Bunker to storage room: 162 from the same spot | 162, 162, 162 | held |
| The bunker's three chests: 83 ticks | 83, 83, 83 | held |
| Wheat = the crops ripe as she begins | 7 of 7, 3 of 3, then 2 Wheat with 1 ripe | held twice, **missed** once |
| `stages`: for wheat an array of 8 that adds up to 24, its last entry `ripe` | all six arrays | held |
| `crops_end` after her harvest: the last entry 0 | three of three | held |
| ... the entries between as in `crops` | three of three, exactly | held |
| ... the first entry that of `crops` plus the Wheat gained | 3+7=10, 9+3=12, then 9+2=11 said and 10 came | held twice, **missed** once |
| Between two harvests left alone, no crop goes back | both intervals | held |

The two misses are one event, the third harvest (below).

### The script on the new lines

Said minus taken for the seventeen new steps: +3, +1, 0, +7, −19, +12, 0, 0, +1, 0, +8, +25, +4, 0, 0, −2, 0.

| Steps without the waits | Cases | Middle error | Nine in ten within | Worst | Middle, as a share of the step |
|---|---|---|---|---|---|
| Lines 1 to 65 (the lines the models were chosen on) | 35 | 4 ticks | 45.5 | 84.5 | 2.6% |
| Lines 66 to 85 | 8 | 12 | 23 | 23 | 6.2% |
| **Lines 86 to 110** | 14 | 2.5 | 19 | 25 | 2.9% |

Runs: Harvest Time −0.8%, +1.1%, +0.2% (−1.4%, +2.1%, +0.4% of the part that is not a wait); the put-away +22%.

- **This is repetition, not a better model.** The three runs walked yesterday's routes from yesterday's spots,
  and the script had those. It says the models hold for work she repeats; it says nothing new about work she
  has not done.
- **The script threw away what it knew at the change of version.** 0.25.2 changed nothing in the pathfinder,
  but the script keeps what a route costs by the mod's version, so it started over: 192 said for bunker to
  storage room, 211 taken, while the forecast made by hand from the same lines said 162 for the walk and was
  right three times. For draft 2: start over for a route when its estimate changes, not when the version's
  name does.
- **The walk home** was 71 estimated and 45 taken a fourth time; the script said 70. The worst miss again, and
  the rule for it is still to be written in.

### The third harvest: two Wheat with one ripe crop remembered

- **The lines.** As she began she remembered 1 ripe crop of 24. She ended with 2 Wheat and 5 seeds, more than
  one crop gives. Her memory shows one change only: one crop from the last stage to the first; every other
  count is as it was, and the total is 24.
- **The recording.** She stood still for the first 135 ticks, walked four blocks between the 155th and the
  175th, and her bag last grew at the 180th. Nobody else cut wheat within her hearing (her own cuts are no news
  to her; another's would be, and the recording has none in 13,272 ticks). The only item she saw on the ground
  all morning was Bone Meal, 11 blocks off. Her master was at the field, killing a butterfly, 1 block from her
  at the nearest.
- **The reading, an inference:** the second Wheat is her own second cut, of a crop her memory had as just
  planted while it was ripe. Cut and replanted, it is "just planted" in her memory before and after, which is
  why no count moved. Core reads it as something picked up from outside the 24; the track and the missing
  sighting of any such item speak for the cut, and neither reading is shown.
- **Why her memory could be that wrong.** It keeps one time for the whole field, not one for each crop (read in
  `senses/BlockMemory`: an area has one `last`). `crops.age` is the time since she looked at or cut any of it.
  A crop she has not looked at since she planted it stays "just planted" for her, however small `age` is; a
  crop she cannot see from where she stands would stay so always, and would give one Wheat more than she
  expects each time it ripens.
- **For the model.** "She brings the crops that are ripe as she begins" stands as the executor's rule: the
  Farm task cuts what is ripe in the world. What she knows beforehand is her memory's count, and that is a
  floor. Six harvests with the crops left alone: five times exactly the count, once one more.
- **Checked the same morning (10:21), and the reading above is the weaker for it.** At the lead's word Planner
  looked at how she sees, and at the field itself (the save, read where it lies; her spots and gaze from the
  recording).
  - Her lines start at her own eye height and are tested against each block's real shape (the game's own test),
    so she sees over anything lower than the line.
  - The field is a flat five by five with the sprinkler set into the ground in its middle, and flowers, grass
    and bushes around, none of which stops a line. Nothing there can hide a crop.
  - Every one of the 24 crops was inside the centre of her view in four to eight samples on each walk in.
  - After the session the world's 24 crops are her memory's, stage for stage.

  So "a crop she cannot see" is out, and "a crop she had not looked at for long" is unlikely at this field. A
  third reading fits the counts as well as the other two: a just-planted crop brought to ripeness within the
  step by something other than time, outside the centre of her view, and then cut by her. Bone Meal lay on the
  ground 11 blocks off and butterflies were at the flowers; what either did is not known. None of the three
  readings is shown. One case: her count stays a floor in the model, with that case as its only support.

### The field between harvests: the first two intervals

| Between | Ticks between her two looks | All 24 crops | The crops at stages 5 and 6 | The crops below |
|---|---|---|---|---|
| harvests 1 and 2 | 5,139 | +0.42 stages a crop | 5 crops, +1.2 each | 19 crops, +0.21 each |
| harvests 2 and 3 | 5,189 | +0.50 | 2 crops, +1.0 each | 22 crops, +0.45 each |

- **The first form said beforehand, one rate at every stage, does not fit these two.** The crops in the two
  stages before the last moved up about a stage each; those below, a fifth to a half. And no crop went from
  stage 4 to stage 5 in either interval (two crops stood at 4 through the first, three through the second),
  while crops came up into 4: six stand there now.
- **It explains yesterday's puzzle** (7 ripe after 5,723 ticks, 3 after 13,563): the ripe crops at the next
  harvest are mostly those that stood one or two stages short at this one, not those she just planted.
- **What is not known:** whether the rate really differs by stage or by where a crop stands (water, the
  sprinkler that sounds every second by the field); whether the butterflies at the field move crops on (she
  hears them at the flowers; Planner does not know what they do to crops); whether her third look was wrong
  about more than one crop.
- **Two intervals.** Nothing is fixed from them. The measure works, and the lines now hold what a growth model
  needs.

### Smaller things

- **`gain_at.last`:** 80 with 7 crops, 60 with 3, 180 at the third harvest (the second crop, found late).
  Yesterday's reading, "about a hundred ticks after her last cut", was one line made into a rule: in two of
  four lines the last gain came with the last cut, at ten ticks a crop.
- **Seeds:** 263 for 102 Wheat over nine harvests, 2.58 a Wheat (2.50, 2.57 and 3.33 this morning).
- **Takes:** nine of nine got what she believed was there. **Chests opened:** said right in 33 of 33 steps.
- **`master` against the recording:** seventeen steps, the largest difference 2 ticks.

### Next

Still no draft 2: five changes are now listed (yesterday's four, and keeping what a route costs until its
estimate changes). Said for the next lines (10:06): the routes and chests as this morning (162, 83, 49, 45, 34);
Wheat at least the ripe crops she remembers, and exactly that unless she finds one she did not know of; if
her next harvest comes about 5,000 ticks after the third, 0 or 1 ripe remembered (one crop stands at stage 6,
none at 5), and the six crops at stage 4 show whether anything holds crops there.

## The Field in the test world (2026-12-03, 15:05)

The lead's proposal of the morning, built by Core the same day as stage 1 (91f74ee): a second dev server with
the pack's mods that matter at the base (Ecliptic Seasons, Farm & Charm, Naturalist and others) on the lead's
own ground, pasted at its own coordinates. Its first scene leaves the Field alone for a game day at a time and
writes down the truth: every crop's age every 200 ticks, and every change with its cause. The first run: 60
rounds, two solar terms (summer's height and END_OF_HEAT, the term of play's last harvests), the sprinkler in
or out, and 0, 1 or 4 butterflies spawned at the flowers. Read with
`planner/experiments/testworld/field_truth.py`; Core's table of stages gained was checked against the file and
is right.

### What the truth says

| | Summer's height | END_OF_HEAT |
|---|---|---|
| The field by itself, with the sprinkler: one stage in | 9,500 ticks | 48,600 ticks |
| ... without the sprinkler | 14,000 | 60,900 |
| Ripe crops 5,000 ticks on, no butterflies (five rounds) | 1, 1, 1, 0, 0 | 0, 0, 0, 0, 0 |
| ... one butterfly spawned | 2, 2, 2, 4, 2 | 5, 1, 1, 2, 1 |
| ... four spawned | 13, 4, 8, 10, 5 | 15, 12, 9, 4, 11 |

- **By itself the field grows one stage at a time, at the same rate at every stage.** 1,486 of 1,487 such
  growths were of one stage; the rate for each stage from 0 to 6 is the same within what the counts allow
  (summer, sprinkler: 0.089 to 0.139 for 1,000 ticks; END_OF_HEAT: 0.015 to 0.027). The form said beforehand
  holds for this part.
- **The term sets the rate.** In END_OF_HEAT the field's own growth is a fifth of summer's: a just-planted crop
  would take about fourteen game days to ripen. (Core: the term cuts how often a random tick reaches a crop,
  not what it does then.)
- **The sprinkler keeps the ground wet,** which is worth a third in summer and little in END_OF_HEAT.
- **A butterfly's visit makes a crop ripe.** Naturalist's butterflies grow a crop two to five stages at a time,
  several times in a row: 206 of 211 such bursts ended with the crop ripe, 103 of them from just planted, in a
  few ticks. They take crops about as they come (a burst began at each stage about as often as crops stood
  there). Two to two and a half bursts for each butterfly spawned, most within 2,250 ticks of its coming; about
  1.4 for every 1,000 ticks a butterfly was counted near the field.

### What it changes

- **The growth model has two parts,** not one rate: slow single steps at a rate set by the term and the
  ground's wetness, and ripe crops arriving one at a time when butterflies are about. The second is what fills
  the lead's field. Play's two intervals (3 ripe, then 1 or 2, about 5,150 ticks after a harvest in
  END_OF_HEAT) are what one butterfly's worth looks like here; the field by itself had none ripe in five rounds
  of five. An inference: play's butterflies were not counted.
- **This morning's reading of those intervals was wrong in kind.** "The crops near ripe move fastest" came from
  reading arrivals as growth. The by-stage figures of play stand as counts; nothing is to be built on them.
- **The third harvest's second Wheat has a mechanism now.** A crop going from just planted to ripe in a few
  ticks is what a butterfly does (103 times in this run), her memory would show it as just planted before and
  after she cut it, and she heard a butterfly 20 ticks before she walked over. The most likely of the three
  readings; still not shown.
- **Her count of ripe crops is a floor for the Wheat, and now it is known why:** crops can ripen while she
  works. At play's rough rate (a ripe crop arriving every 1,700 to 5,000 ticks) that is one harvest in three to
  ten of half an hour: one in six so far.
- **What she could go by:** the term is in her context, and butterflies are creatures she sees and hears at
  the field. Neither is in the outcome line. Not asked for: first see what a scene with her in it shows.
- **For play as the year turns:** without butterflies the field nearly stands still from here on (the table of
  the year below), and whether butterflies are about in the cold terms is not known. One that is there ripens
  crops in every term.

### What this run does not say

How many butterflies play has at the field and when (the test spawned them once a round, with natural spawning
off); rain and snow (the scene keeps the weather clear); what she remembers against what is there, since she
was not in the scene. The other terms: run by Planner the same afternoon, below.

### Asked of Core next (15:06; the order is the lead's)

1. Her in the scene: Harvest Time on this ground with butterflies about, her outcome lines and a senses
   recording beside the truth. It is the first scene where what she remembers can be set against what is
   there, and the test of the second Wheat.
2. Scenarios as data, so that Planner writes and runs them.
3. The other probes (a chest's contents, items on the ground, who changed a block).

### The year, and butterflies in the cold (run by Planner, 2026-12-03, 15:17)

The lead allowed the test server in Planner's workspace (15:07). A first run there gave what Core's did on the
PC for the same variants (END_OF_HEAT 0.110 stages a crop in 5,000 ticks against 0.11; summer's height 0.524
against 0.49 ± 0.08). Then two runs of Core's scene with other settings; `field_truth.py` gives the tables.

**The field by itself through the year** (every solar term, three game days each, the sprinkler in, no
butterflies, clear weather):

| Solar term | Random ticks that reached a crop, a day | Grew one | One stage takes | Planted to ripe |
|---|---|---|---|---|
| BEGINNING_OF_SPRING | 211 | 24.0 | 24,000 ticks | 7 game days |
| RAIN_WATER | 233 | 33.3 | 17,300 | 5 |
| INSECTS_AWAKENING | 279 | 37.3 | 15,400 | 4.5 |
| SPRING_EQUINOX | 346 | 49.3 | 11,700 | 3.4 |
| FRESH_GREEN | 372 | 60.0 | 9,600 | 2.8 |
| GRAIN_RAIN | 318 | 47.3 | 12,200 | 3.5 |
| BEGINNING_OF_SUMMER | 368 | 54.3 | 10,600 | 3.1 |
| LESSER_FULLNESS | 399 | 57.3 | 10,000 | 2.9 |
| GRAIN_IN_EAR | 390 | 58.0 | 9,900 | 2.9 |
| SUMMER_SOLSTICE | 389 | 60.3 | 9,500 | 2.8 |
| LESSER_HEAT | 298 | 42.0 | 13,700 | 4 |
| GREATER_HEAT | 266 | 36.3 | 15,900 | 4.6 |
| BEGINNING_OF_AUTUMN | 78 | 8.7 | 66,500 | 19 |
| END_OF_HEAT (play's on day 65) | 87 | 12.7 | 45,500 | 13 |
| WHITE_DEW | 41 | 9.0 | 64,000 | 19 |
| AUTUMNAL_EQUINOX | 21 | 4.3 | 133,000 | 39 |
| COLD_DEW | 19 | 4.3 | 133,000 | 39 |
| FIRST_FROST | 19 | 3.0 | 192,000 | 56 |
| BEGINNING_OF_WINTER | 20 | 3.3 | 173,000 | 50 |
| LIGHT_SNOW to GREATER_COLD (five terms) | 0 to 1 | 1 in 15 days | no growth to speak of | never |

- **The term sets how many random ticks reach a crop,** and little else: of those that do, 11 to 16 in 100 grew
  the crop from spring to END_OF_HEAT (the colder terms have too few to say: 16 to 23 in 100 on 9 to 27
  growths). The step from GREATER_HEAT to BEGINNING_OF_AUTUMN is the large one, a quarter of what it was the
  term before; from the autumn equinox a fourteenth of summer's; from LIGHT_SNOW nothing.
- **A term is seven game days here,** so from BEGINNING_OF_AUTUMN on a just-planted crop does not ripen by
  itself within its term; one planted as autumn begins ripens in its third term, and one planted from the
  autumn equinox on stands through the winter.
- The counts are small in the cold terms (9 to 13 growths over three days): the order of the terms is safe,
  the single figures are within a third or so.

**Four butterflies in five cold terms** (WHITE_DEW, AUTUMNAL_EQUINOX, FIRST_FROST, HEAVY_SNOW, GREATER_COLD;
three days each): 158 bursts, 152 of them left a crop ripe, 84 from just planted; 1.5 to 3.6 bursts for each
butterfly spawned; 3 to 18 ripe crops 5,000 ticks into a round, in HEAVY_SNOW (8 to 11) and GREATER_COLD (6
to 10) much as in WHITE_DEW (9 to 18).
**A butterfly does the same in every term:** the season does not touch what it does to a crop. Whether
butterflies come to the field in the cold terms in play is another matter (the scene spawns them itself) and is
not known.

**For the growth model:** its first part has a rate for each term now (this biome, this field, wet ground,
clear sky); the second part does not depend on the term once a butterfly is there. What is missing is how
often one is: natural spawning by term, which a scene could count over many days with spawning left on.

**Not covered:** rain and snow (Ecliptic Seasons may lay snow on a field in winter; not looked at), dry
ground in terms other than the two of Core's run, another biome.

The runs: `claude-tmp\planner\testworld-runs\` on the PC (not in git).

## Her in the test world: the scene `harvest` (2026-12-03)

Core's stage 2 (7bcbe6c), Planner's first want: "Skadi" runs the lead's own Harvest Time (version 7) on the
lead's ground with butterflies about, three times 5,000 ticks apart, and beside the truth lie her outcome log
and a recording of her senses.

### Said before her lines were read (15:45)

Core's message of 15:40 had already told: ripe crops as Work as began 1, 4, 3 by her count and by the truth;
1, 1, 3 crops ripened by a butterfly in her half hour, of which she cut 1, 1, 2; Wheat 2, 5, 5; `crops_end` 0
ripe each time against 0, 0, 1; the runs 1,077, 1,027 and 1,017 ticks; the bunker to the storage room in 166
and 155. So those are not said here. What is, from play's three harvests of the morning and the models as they
stand:

1. Her lines pass the reader with none wrong, and have the shape of play's.
2. Storage room to the Field: 34 ticks on an estimate of 35, each run (the same ground, the same route).
3. The Take at the storage room: 17 or 18 ticks at the chest with one opened, from the second run on. The first
   run more if she opens more than one (she knows no chest there yet): 30 for each further one.
4. The Store at the bunker: 83 ticks at the barrels with three opened, from the second run on; the first run at
   least that (the barrels are empty here, so nothing is "like with like" yet).
5. The Store at the storage room: 49 ticks at the chests with two opened.
6. Field to the bunker: 1 to 4 ticks under the estimate.
7. Work as: 500 ticks on 499 asked; `gain_at.first` 20; Wheat Seeds about 2.6 a Wheat (5, 13, 13, each within 3).
8. `gain_at.last`: by tick 40 to 80 where every crop she cut was ripe as she began; later, at the cut, in a run
   where she cut one that ripened as she worked.
9. Her counts at every stage as Work as begins are the truth's at that tick, not only the ripe ones; where not,
   by a crop that changed in the 60 ticks before.
10. `master.seen` 0 on every step (no one is there).
11. The script as committed, on this file alone: within 5 ticks in the middle on the second and third runs'
    steps that are not waits.

### Said before Planner's own runs of the scene (15:48)

After Core's three harvests were read (scored below), and before three runs in Planner's workspace: twelve
harvests 3,000 ticks apart with 2 butterflies, with 4, and with none.

1. Her counts at every stage as she begins are the truth's, in every harvest.
2. No crop that is ripe as she begins is left standing.
3. Wheat is her count as she began plus the crops that ripened as she worked and that she cut, and a crop that
   ripens with 320 ticks or more of the step left is cut; with fewer than 60 left it is not.
4. A crop that ripens as she works waits 60 to 320 ticks for her.
5. Her counts as she leaves are the truth's as of her last look (`crops_end.age` before the end), every time.
6. Seeds: 2.71 a Wheat in the long run (the game's own table: one and three more at 4 in 7 each), so within
   0.25 of that over 40 Wheat or more.
7. From the second run on: storage room to the Field 34; 17 ticks at the chest on the Take with one opened; 62
   at the bunker's barrels with two opened; 49 at the storage room on the Store; the bunker to the storage room
   155 on an estimate of 156 where it took two plans.
8. `gain_at.first` and `gain_at.last` are her first and last cut's worked ticks, up to 20 later.
9. With no butterflies: none ripe as she begins in any of the twelve harvests but for the one crop at stage 6
   if it ripens by itself (about an even chance over the 36,000 ticks), so 0 or 1 Wheat in all, and Wheat is her
   count every time.

### Scored (15:56)

`planner/experiments/testworld/harvest_truth.py` sets her Work as lines against the truth: the field's ages
rebuilt from the changes (they give every sample back), her counts beside them, who cut what and when.

**Core's run, three harvests (said at 15:45):**

| # | Said | Was | |
|---|---|---|---|
| 1 | The reader passes her lines | 20 lines, none wrong | held |
| 2 | Storage room to the Field 34 on 35 | 34 on 35, three times | held |
| 3 | Take: 17 or 18 at the chest, one opened; the first run 30 more for a second chest | 17, 17; the first run 38 with two opened | half: the second chest cost 21, not 30 |
| 4 | Bunker: 83 with three opened | 62 with two opened (74 the first time) | missed: the test bunker has two barrels, play's three containers |
| 5 | Store at the storage room: 49 with two opened | 49, 49 (48 the first time) | held |
| 6 | Field to the bunker 1 to 4 under the estimate | 1 and 2 under, then 8 over | held twice of three |
| 7 | Work as 500 on 499; `gain_at.first` 20; seeds 5, 13, 13 within 3 | 500 on 499; first at 40, 20, 20; seeds 5, 15, 16 | held but for the first's 40 |
| 8 | `gain_at.last` at her last cut | 440, 220, 380 against cuts at 432, 206, 372 | held |
| 9 | Her counts at every stage are the truth's as she begins | three of three | held |
| 10 | `master.seen` 0 | no `master` at all on a line where she has none | held in substance |
| 11 | The script within 5 ticks in the middle on runs two and three | 7.5 | missed: the first run's values (first visits, more plans) were carried as "last time" |

**Planner's runs, 36 harvests (said at 15:48):**

| # | Said | Was | |
|---|---|---|---|
| 1 | Her counts as she begins are the truth's | 35 of 36; in the one, a butterfly ripened a crop 4 ticks before the step began and her look was 29 ticks old | held, the one as said this morning |
| 2 | No crop ripe as she begins is left | none in 39 harvests | held |
| 3 | Wheat is her count plus the late ripe crops she cut | every time (the one of line 1 by the truth's count) | held |
| 3 | A late crop is cut with 320 ticks or more left, not with fewer than 60 | one left with 366 to go; 2 of 6 cut with fewer than 60 | missed, both ends |
| 4 | A late crop waits 60 to 320 ticks | 8 to 309, half within 80 | missed: 20 of 48 waited less than 60 |
| 5 | Her counts as she leaves are the truth's as of her last look | they differ in 14 of 39, and in 5 of those her last look had not taken the crop in | missed in 5 |
| 6 | 2.71 seeds a Wheat, within 0.25 | 2.61 by her lines, 2.77 by the truth | held (see the bag below) |
| 7 | 34; 17 at the chest; 62 at the barrels; 49; 155 on 156 | 34 in 32 of 33; 17 or 18 in 33 of 33; 62 in 20 of 23; 48 or 49 in 32 of 33; 155 in 21 of 23 | held |
| 8 | `gain_at` first and last are her first and last cut, up to 20 later | 1 to 18 and 0 to 19 later | held |
| 9 | No butterflies: 0 or 1 Wheat in all, Wheat her count every time | 1 Wheat in twelve harvests (the stage-6 crop, in the eleventh) | held |

### What the scene shows

- **Her picture of the field as she begins is right.** 38 of 39 harvests, at every stage. The walk in looks
  the whole field over.
- **Wheat is the ripe crops as she begins plus the late ones she gets to.** A crop that ripens under her hands
  is cut in most cases: all 27 that ripened with 400 ticks or more of the step left, 8 of 9 with 300 to 400,
  11 of 23 with 60 to 300, 2 of 6 with less. She gets to one after 80 ticks in the middle (a quarter within 34,
  a quarter after 146 or more): TLM's Farm task looks for work at its own pace, and that pace is the model's,
  not a rule of ours.
- **Her count as she leaves is a floor too,** and `crops_end.age` does not bound how stale it is: in 4 of 39
  harvests a crop had stood ripe for 93 to 216 ticks while her last look at the field was 6 to 169 ticks old
  (in a fifth a crop one stage on had not been taken in). This morning's reading of the third harvest ("her
  memory of single crops can be older than the area's age") is now shown.
- **The time at containers is about 21 ticks a container and the steps between them,** not 18 and 30: 17 or 18
  for one, 38 for two side by side, 49 and 62 for two further apart, 83 for play's three. For draft 2.
- **Walks repeat to the tick here as in play,** with one exception below.
- **Seeds: one and three more at 4 in 7 each for every Wheat** (the game's own table for ripe wheat; the replant
  costs her none): 2.77 a Wheat by the truth over 148, 2.58 in play over 102.

### Found for Core (told at 15:57)

1. **`gain` reads her backpack only, and under-reads once it is full.** In the run with four butterflies she
   carried 235 seeds by the eleventh harvest (Harvest Time puts back the 16 it took and keeps what it gains);
   with the card and the Wheat that fills the six slots she has without a backpack, and what she picked up
   went where the log does not count (her hands or further slots): the lines said 5 and 0 seeds where the truth
   says 16 and 12, with `bag_left` false. The other 37 runs agree with the truth to the seed.
   **The cause, checked at 16:50 at the lead's question:** it is her hands. TLM picks an item up into
   `getAvailableInv(false)`, which is her backpack's slots and then her two hands; `Outcomes.bag` reads
   `getAvailableBackpackInv`, the slots alone. Without a backpack item she has 6 slots (12, 24 and 36 with the
   three backpacks): the card, the Wheat and four stacks of seeds fill them, and the sums fit to the seed (251
   seeds after the Take: 5 more fit, 11 went to her hand; then 256: none fit, 12 went to her hand). Nothing was
   lost in the world; the log looked in one place too few.
2. **Field to the bunker: 9 of 27 walks ran 19 to 41 ticks over the estimate,** the other 18 within 3, from the
   same spots (the same block gave 1 under and 28 over). Plans and blocks walked are alike. In the one followed
   through the recording she spent the first 40 ticks within four blocks of where she stood, moving away from
   the bunker first. Not explained by a ripe crop left standing. Play's three were 1 to 4 under.
3. **The test bunker has two containers, play's three** (one of play's holds four kinds, one Wheat, one is
   empty): 62 ticks there against play's 83.
4. A line of hers has no `master` at all here; play's always has one. Read as "no one to see", which is right.

### For the lead's routine

Harvest Time stores what it took (16 seeds) and keeps what the harvest gave, so her bag fills with seeds:
about 2.7 for every Wheat. Without a backpack she has six slots; past four stacks of seeds there is no room
for more, and after that none for the Wheat. Play is far from that (she had 18 after the morning's harvests
and they were put away by hand); a last step that stores all Wheat Seeds would keep it so.

The lead knew of it and asked for the corrected JSON (16:47): his version 7 with the last step's item changed
from `taken` to all Wheat Seeds, layout untouched, in `claude-tmp\planner\harvest-time-v8.json`. Checked that
the save's newest version is the 7 the scene copies, and run in the test world before it went to him (six
harvests, three butterflies): every run done, nothing on her at a run's end, the storage room's seeds from 64
to 138, the Wheat in the bunker. The editor's Import would save it under a new name; pasted into the JSON view
of Harvest Time and saved, it is that routine's next version.

## 0.26.0 in the test world (2026-12-03, evening)

Core built routines phase 3's first release from `planner/routines-phase3-spec.md` (1c2a43c) with three of the
four finds above fixed (the gain counts her hands, the slow starts to the bunker, the bunker's third
container), and the scene takes any routine (`-Ptwroutine`). Four runs in Planner's workspace, twelve harvests
3,000 ticks apart each: the lead's version 8 as it is (2 butterflies); "Harvest Time, guarded" (the spec's
example with a Try round the Take and the Store, a look round when she knows no crops at the Field, and Work
as until nothing is ripe; 2 butterflies); version 7 with 4 butterflies (the run whose gain under-read); and
"Try the Field first" (a Store at the Field, where there are no containers, inside a Try, and a Take there
followed by an If on `last_step_worked`; 2 butterflies).

### Said before the lines were read (18:52)

Core's message of 18:43 told: its twelve walks to the bunker all within 0 to 3 of the estimate; three boxes
known and opened at the bunker; with an until, the first harvest's Work as passed at once and the others ended
after 59, 79 and 159 ticks. Not said here.

1. The reader as it stands finds nothing wrong in the new lines (it does not know the new fields yet).
2. Version 8: Field to the bunker within 3 ticks of the estimate, every walk.
3. The bunker from the second run on: three opened, 83 ticks at them (play's figure for its three).
4. Bunker to the storage room: within 3 of its estimate from the second run on. The estimate itself may have
   moved from 156 (she now ends at the third box).
5. The Store of all Wheat Seeds: two opened, 48 or 49 ticks, as the Store of what she took was.
6. Her counts as she begins are the truth's in at least 11 of 12; Wheat is her count plus the late ripe ones
   she cut, every time; the gain by the truth is her line's in every run.
7. Guarded: where she remembers a ripe crop as she begins, Work as ends by its until at the first check after
   her last cut of those: 20 to 180 worked ticks. Where she remembers none, it is passed.
8. Guarded: Wheat is exactly her count as she began in at least 10 of 12 (a crop ripening in so short a step
   is rare); what ripens later stands until the next harvest and is cut then, so over twelve harvests little is
   given up but time: each harvest 320 to 480 ticks shorter than version 8's.
9. Guarded: no step fails, so no line says `caught`. If a look round shows in a run, it is the first only
   (Core read `crops_at` 0 there; her lines in earlier runs had her counts right as the first Work as began,
   so this says which).
10. Version 7 with 4 butterflies: the gain by the truth is her line's in 12 of 12, and run lines carry `hands`
    from the run where her backpack is full on.
11. Try the Field first: the Store at the Field fails with `no_containers` and its line says `caught: "try"`;
    the Store at the bunker follows in the same run; the run is done. In a harvest without Wheat the failure
    is `carries_none` instead and a stay of 50 ticks follows. The Take at the Field fails with
    `no_containers`, `caught: "if"`, and a stay of 20 ticks follows, every run.

**Said at 18:58, before a fifth routine was run** ("Failures": item 11's routine failed nothing, see below). A
Take of a Diamond at the storage room inside a Try; the same Take followed by an If on `last_step_worked`; a
stay whose hours divide by her Diamonds, inside a Try; a Store of Diamonds inside a Try; the Take once more,
bare. Each `else` stays a length that names the key it matched (20, 30, 40, 60 ticks; 90 for any other).

12. The first Take's line: failed, `nothing_found`, `caught: "try"`; a stay of 20 follows.
13. The second: failed, `nothing_found`, `caught: "if"`; a stay of 30 follows.
14. The stay that cannot be worked out leaves no step line (no action began); a stay of 40 follows
    (`bad_value`).
15. The Store's line: failed, `carries_none`, `caught: "try"`, no ticks; a stay of 60 follows.
16. The last Take: failed, `nothing_found`, no `caught`; the run is failed with that why.

### Scored (19:06)

| # | Said | Was | |
|---|---|---|---|
| 1 | The reader finds nothing wrong | none wrong in any run | held |
| 2 | Field to the bunker within 3 of the estimate | 2 under to 2 over, 11 of 11 (4 under the first time) | held |
| 3 | Bunker: three opened, 83 ticks | three of three, 83, 11 of 11 | held: play's figure to the tick |
| 4 | Bunker to the storage room within 3 of its estimate | 162 on 156 in 7 of 11 (156 twice, 163, 165) | missed: 6 over, and 162 is play's figure too |
| 5 | Store of all Wheat Seeds: two opened, 48 or 49 | 49, 11 of 11 | held |
| 6 | Counts as she begins the truth's in 11 of 12; Wheat her count plus late cuts; gain the truth's | 11 of 12; every time; 12 of 12 | held |
| 7 | With an until, Work as ends 20 to 180 worked ticks in; passed when none remembered | 19 to 199 over 45 steps; 3 passed | held |
| 8 | Wheat exactly her count in 10 of 12; 320 to 480 ticks shorter | her count in 31 of 48; 300 to 480 shorter | half: late crops in a short step are commoner here than said |
| 9 | No `caught`; a look round in the first run at most | none; no look round in any of four runs | held |
| 10 | Version 7's gain the truth's; `hands` once her backpack is full | 12 of 12, but her bag never filled; with 6 butterflies and 14 harvests 14 of 14, `hands` from the ninth run | held on the second try |
| 11 | A Store at the Field fails, `no_containers` | it was done: the Field has containers | missed, the premise wrong |
| 12 | Take in a Try: failed, `nothing_found`, `caught: "try"`, then the stay of 20 | so, three of three | held |
| 13 | Take before an If: `caught: "if"`, then the stay of 30 | so | held |
| 14 | A value that cannot be worked out: no line, then the stay of 40 | so | held |
| 15 | A Store of Diamonds: failed, `carries_none` | no line and no stay: skipped | missed |
| 16 | A bare failed Take: no `caught`, the run failed with that why | no `caught`; the run's why is `routine` and a sentence | half |

### What 0.26.0 shows

- **The spec is built as written, and it works in the world.** The guarded routine ran 48 harvests without a
  flaw; a Try took a failed Take, an If took one, a value that could not be worked out went to `else` as
  `bad_value`, and each `else` read the right key.
- **Until nothing is ripe: about the same Wheat in a little over half the time.** Over four seeds of twelve
  harvests each: 187 Wheat in 29,000 ticks of running with the until, 198 in 50,600 without. Six in a hundred
  fewer, inside the spread between seeds (33 to 70 for version 8 alone); 43 in a hundred less of her time. What
  ripens after she leaves stands until the next harvest and is cut then. The spec's warning ("gives up the crops
  that ripen under her hands") was true of one run and wrong for a routine that is run again; corrected there.
- **She knows the Field's crops when she arrives,** the first time too: a look round set to run when
  `crops_at` is 0 never ran. A Work as is passed when she remembers nothing ripe: three times in 48, twice
  rightly, once with a crop a butterfly had ripened 7 ticks before.
- **The fixes hold.** The gain is the truth's with her hands full of seeds (111 of them by the fourteenth
  run); the walks to the bunker start at once; the bunker has its three boxes and takes play's 83 ticks.
- **The test world now gives play's own figures at the bunker:** 83 at the boxes and 162 on the walk out. The
  162 is the keycard door: with a third box she is inside some 20 ticks longer, and the door has shut itself by
  the time she is back at it. Her estimate says 156.
- **The Field has containers,** by the errand's measure: a place's are those within 8 blocks either way, and
  the storage room's east chest is 7 and 8 from the Field's waypoint. A Store "at the Field" goes into the
  storage room's chest. No fault; worth knowing when a routine or a planner reasons about a place.
- **A Store of all of something she carries none of is skipped,** not failed (`carries_none` is for a counted
  Store). Right as it is; the spec's table now says so.
- **A caveat on every count of late crops from this scene:** it tops the butterflies up as each run begins,
  and a butterfly acts soonest after it comes, so crops ripen under her hands more often here than in play
  (play: one harvest in six had one). Told to Core as something a setting could vary.

### Asked of Core with it (19:07)

1. A run that ends on a failed step says `routine` and a sentence as its why; the step's own key there too.
2. A Work as that was passed has no `crops`, so the line does not say what she remembered when the until held.
3. The butterflies' top-up at another time than the run's start, as a setting.

## 0.26.1 in the test world (2026-12-04, 00:13)

Core built the three asks the same night (930b76b): a failed run's why is the failed step's own; a Work as
that was passed carries `crops` (and season, term, weather); `-Ptwtopup=N` tops the butterflies up N ticks into
each run. Three runs in the workspace.

**Said before the lines were read (00:13):**

1. `failures.json`: the failed run's why is `nothing_found` with the args of its last step's line.
2. `guarded.json`, seed 3, the top-up 1,500 ticks in: a Work as that is passed says `crops` with 24 in all and
   none ripe, and season, term and weather.
3. Version 8, seed 1, the top-up 1,500 ticks in (she has left the Field by then): Wheat is over her count in
   at most 3 of 12 harvests, against 11 of 12 with the top-up as the run begins. The truth has a `topup` line
   for every run but the last (11).
4. The reader finds nothing wrong.

**Scored (00:19):**

| # | Said | Was | |
|---|---|---|---|
| 1 | The failed run's why is its last step's | `nothing_found` with the same args, three of three | held |
| 2 | A passed Work as says `crops`: 24, none ripe | 24 in all, none ripe, her look 20 ticks old, the stages; autumn, END_OF_HEAT, dry | held |
| 3 | With the top-up 1,500 ticks in, Wheat over her count in at most 3 of 12; 11 `topup` lines | 4 of 12 (with the until: 1 of 11); 11 lines | half: one more than said |
| 4 | The reader finds nothing wrong | none | held |

- **The scene can now be set nearer play:** with the butterflies coming after she has left, a crop ripens
  under her hands in a third of version 8's harvests (it was 11 of 12 with the top-up as the run begins; play:
  one in six). The counts of late crops above were taken with the top-up at the start and are high for play by
  about that much.
- **A passed Work as says what she remembered,** so a pass can be judged from her line alone: in the one seen,
  the field as it had started, nothing ripe, looked at 20 ticks before.

### Harvest Time with an until, for the lead (00:19)

The lead left it to Planner whether his routine should have the until (00:11: "if you think it's worth
having"). It is: about the same Wheat for a little over half the time, and lines of `until` from play, which
the models have none of. Version 9 is version 8 with the Work as ending when she remembers nothing ripe at the
Field: `claude-tmp\planner\harvest-time-v9.json`. It needs 0.26.0 or later (the lead's game had 0.25.3 at
00:11). Laid out by the game's own layout code (`Layout.fit` at her grid of 9: 9 wide, 6 high, read back
clean) and run in the test world first: six runs done, 606 to 652 ticks each, Work as 40 to 100 ticks, nothing
on her at the end. For the models it changes what the lead's harvests show: the Work as step's length becomes
something to predict (the first check after her last cut), and late crops are no longer seen in play.

## 0.26.2 in the test world (2026-12-04, 10:25)

Item classes, built by Core from section 1 of `planner/routines-calls-and-classes-spec.md` (d7c7c61). One run
in the workspace: "Harvest by class" (`planner/experiments/testworld/routines/by-class.json`: takes 16 of
`#c:seeds` when she carries fewer, works until nothing is ripe, stores all `#c:crops` at the bunker and all
`#c:seeds` at the storage room), twelve harvests, the top-up 1,500 ticks in. The scene has one kind of each
class (Wheat Seeds, Wheat), so this checks the class's path end to end, not the order of kinds; that Core
tested itself (14 of `#c:seeds` from 12, 5 and 3: 12 then 2).

**Said before the lines were read (10:25):**

1. The routine is taken as it is, and every run is done.
2. The Take's line has one `kinds` entry: `#c:seeds`, asked 16, moved 16, `got` 16 Wheat Seeds; 17 or 18 ticks
   at the chest with one opened, as for the item.
3. Each Store has one entry for its class with `got` by real item; the run's `items` are by real item.
4. She takes every run (she stores all her seeds, so she always carries fewer than 16).
5. Runs of 600 to 700 ticks, Work as ended by its until or passed, as version 9's.
6. The reader finds nothing wrong.

**Scored (10:26):**

| # | Said | Was | |
|---|---|---|---|
| 1 | Taken as it is, every run done | twelve of twelve | held |
| 2 | The Take: one entry, `#c:seeds`, 16 asked and moved, `got` 16 Wheat Seeds; one chest, 17 or 18 ticks | the entry as said; **two chests opened, 48 or 49 ticks, every run** | half: the line held, the time missed |
| 3 | Each Store one entry with `got`; the run's `items` by real item | so | held |
| 4 | She takes every run | twelve Takes | held |
| 5 | Runs of 600 to 700 ticks; Work as by its until, or passed | 592 to 810, and 238 where the Work as was passed; eleven by the until, one passed | half |
| 6 | The reader finds nothing wrong | none | held |

- **Classes work end to end:** taken, counted, stored and written as said; the 53 Wheat her lines gained are
  the 53 the truth found in the bunker, and she ended with nothing on her.
- **A Take by class opens every container she knows at the place** (two of two, 48 or 49 ticks, twelve of
  twelve) where the Take of the item opens the one her memory names (one, 17 or 18). Her memory was read: the
  line says she believed 64 there. Thirty ticks a run, and more at a place with more boxes. Asked of Core
  whether it is meant.
- The reader knows `got` and checks that it adds up to what was moved.

## 0.26.3 in the test world (2026-12-04, 12:10)

Calls, what a routine takes, arguments and Return, built by Core from section 2 of
`planner/routines-calls-and-classes-spec.md` (3263fa3), with the class Take's bug fixed. Three runs in the
workspace, with routines of Planner's (`planner/experiments/testworld/routines/calls/`). The scene saves one
routine; for the routines it calls, Planner's scratch copy of the scene was patched to save every routine in a
folder as well (twelve lines, not in git; asked of Core as a setting).

"Harvest with calls" calls, in this order: Seeds up (takes a number: 16 of `#c:seeds` when she carries fewer);
Late read (takes a number given as her seeds at the call, stores her seeds, then stays 50 ticks if the number
is still 16 and 70 if it is read anew); after the walk and the Work as, Put away twice (crops to the bunker,
seeds to the storage room; it returns at once when she carries none); Fetch diamond inside a Try (a Take that
fails; the `else` stays 30); a stay of 40; Give up (stays 10, then a Stop); and a stay of 90 that must not run.

**Said before the lines were read (12:10):**

1. Every routine loads, the run begins (the Stop a call reaches is a warning only), and every run is done.
2. A step inside a call says `call` with the called routine's name, a hash and a line; a step of the routine
   that was run does not.
3. The Take of 16 `#c:seeds` in Seeds up opens one chest and takes 17 or 18 ticks there, from the second run
   on (the fix).
4. Late read: the stay is 50 ticks every time (her seeds as the call was reached), never 70.
5. Put away, crops: a Store when she gained Wheat; when she gained none, no line and no failure, and the run
   goes on (the Return).
6. Put away, seeds: a Store with `got`.
7. Fetch diamond: the Take failed, `nothing_found`, `caught: "try"`, `call` Fetch diamond; then the stays of
   30 and 40.
8. Give up: the stay of 10 with `call` Give up, then the run ends, done; no stay of 90 in any run.
9. The run line has a `steps_hash`, and the `def` line an `expanded` JSON with the calls filled in.
10. The reader finds nothing wrong.
11. A routine that calls one that is not there: no step, the run failed with `routine_gone`.
12. A routine whose call goes round (A calls B calls A): the run failed with `bad_call`.

**Scored (12:15):**

| # | Said | Was | |
|---|---|---|---|
| 1 | All load, the run begins, every run done | twelve of twelve | held |
| 2 | Steps inside a call say `call`; the run routine's own do not | so: the name, a hash, the line in the called routine | held |
| 3 | The class Take opens one chest, 17 or 18 ticks, from the second run | one opened, 17 to 19, eleven of eleven | held: the fix works |
| 4 | Late read stays 50, never 70 | 50, twelve of twelve | held: worked out once, at the call |
| 5 | Put away with nothing to put away: no line, no failure, the run goes on | every harvest had Wheat here; in a fourth run without butterflies both Put aways returned at once and the run went on | held, on the extra run |
| 6 | Put away, seeds: a Store with `got` | so | held |
| 7 | Fetch diamond: failed, `nothing_found`, `caught: "try"`, `call`; then 30 and 40 | so, twelve of twelve | held |
| 8 | Give up: its stay with `call`, then the run done; never the stay of 90 | so; the stay of 0.01 hours took 20 ticks, not 10 (a floor, below) | held but for the stay's length |
| 9 | `steps_hash` on the run, `expanded` on the `def` | so; each filled call has its steps and a `called_hash` | held |
| 10 | The reader finds nothing wrong | none | held |
| 11 | A call to a routine that is not there: no step, `routine_gone` | so | held |
| 12 | A round of calls: `bad_call` | so, and its words name the round | held |

- **Calls, arguments and Return are built as the spec says and work in the world.** A failure inside a call
  went to the Try round the call; a Return left the called routine and the caller went on; a Stop in a called
  routine ended the run, done; a number was read once, as its call was reached.
- **The hash in `call` is of the called routine's steps with its names filled in,** so the two calls of Put
  away (crops to the bunker, seeds to the storage room) have two hashes. That names exactly what ran, which is
  the finer thing; the called routine's own hash, the same whoever calls and with what, is not in the line.
  Asked of Core as a small addition, for counting a called routine's steps across its callers.
- **A stay asked for 10 ticks took 20** (20, 30 and 40 took 20, 30 and 40). It is a floor in the code: a timed
  step (Stay, Wait until, Work as) lasts `max(20, round(hours x 1000))` ticks (`Runner`, where the step is
  built). The skill does not say so. For the simulator: the same formula.
- The reader knows `call` and the filled-in `def`.

### Asked of Core with it (12:19)

1. The scene saving the routines a routine calls, as a setting (Planner's scratch patch: every JSON in a
   folder, `-Ptwalso`).
2. The called routine's own steps hash beside the one in `call`, if cheap.
3. A word in the skill that a timed step lasts at least 20 ticks (found in the code after the run; small).

### Two more, said at 12:17 before their runs

13. `too-large.json` (three calls of a routine of 45 stays, each under the limit by itself): no step, the run
    failed, `limit`.
14. `callees/put-away.json` run by itself (it takes two values): no step, the run failed, `bad_call`.

Both held (12:19): `limit`, "with its calls filled in it has 277 pieces; a routine may have 200"; and `bad_call`,
"takes values: it can only be called from another routine". The reader finds nothing wrong in either.

## 0.26.4 in the test world (2026-12-04, 15:44)

Core's 0.26.4 (cab9403) has the editor's last parts, sharing between worlds, and Planner's three asks: the scene's
`-Ptwalso`, `call.hash` (the called routine's own hash as saved), and the skill's line on 20 ticks. The same
routines as at 12:11, now with the scene's own setting. Said before the runs, from the commit and the code:

1. `-Ptwalso` loads the five called routines with no patch of Planner's; the manifest says `also` and
   `also_saved` with five names; twelve runs done, and the lines as at 12:11 (stays of 50, 30, 40 and 20; the
   class Take one box, 17 to 19 ticks, from the second run; the failed Take taken by the Try).
2. Every step inside a call has `call.hash`: five values for the five routines; the two calls of Put away share
   one `hash` and keep two `steps_hash`.
3. The run's `steps_hash` is no longer 1f4db38b for the same routines: the filled-in steps now carry each
   call's `called_routine_hash`, and the run's hash is taken over them.
4. With one called routine saved again with only `notes` added (its steps the same): its `call.hash` changes,
   as it should; its `call.steps_hash` stays; **and the run's `steps_hash` changes too, which it should not**
   (it is the hash of what ran, made in 0.26.0 so that notes and layout do not split a routine's history).
5. The reader as committed finds nothing wrong (it lets a key it does not know in `call` pass).

**Scored (15:48):** all five held.

| # | Said | Was | |
|---|---|---|---|
| 1 | `-Ptwalso` loads the five; the manifest says so; the lines as at 12:11 | so (the manifest has them under `settings`) | held |
| 2 | `call.hash` on every step inside a call; Put away one `hash`, two `steps_hash` | 84 of 84; five hashes | held |
| 3 | The run's `steps_hash` is no longer 1f4db38b | 996c2fca | held |
| 4 | Notes added to Put away: its `hash` changes, its `steps_hash` stays, the run's `steps_hash` changes | 6acda227 to 70779f5b; the same two; 996c2fca to 9a3cc4ae | held |
| 5 | The reader as committed finds nothing wrong | none | held |

- **The three asks are built as asked.**
- **Found: a run's `steps_hash` now moves with a called routine's notes and layout.** 0.26.4 writes each
  filled call's `called_routine_hash` (the called routine as saved, layout and notes in) into the filled-in
  steps, and the run's `steps_hash` is taken over those. So a note added to Put away, or one of its pieces
  moved on the grid, gives every routine that calls it a new `steps_hash` and a new `def`, though what runs is
  the same. The hash was made in 0.26.0 to be "the same while only its notes or its layout change"
  (`Outcomes`, where the run's line is written). It also made the same routines' hash differ between 0.26.3
  and 0.26.4.
- **Checked with the mod's own classes** (`planner/experiments/testworld/StepsHashAgain.java`): worked out
  again from each `def`'s `expanded` with the called routines' own hashes left out, the three runs (0.26.3;
  0.26.4; 0.26.4 with the note) all give 1f4db38b. So leaving that one field out of what the hash is taken
  over mends it, and keeps `call.hash` on the lines.
- No line of play is touched: the game has 0.25.3, and no routine there calls another.
- The reader knows `call.hash`: from 0.26.4 on every `call` has it, and one routine has one all through a
  run. Both checks were tried on lines broken by hand and fire.

### Asked of Core with it (15:49)

Leave `called_routine_hash` out of what a run's `steps_hash` (and the `def`'s) is taken over.

## 0.26.5 in the test world (2026-12-04, 16:51)

Core's 0.26.5 (72714bb) leaves each filled call's `called_routine_hash` out of what a run's `steps_hash` is taken
over, and makes an imported shared routine the next version of the one of its name (the lead's choice). Three
runs of four harvests each, with butterflies so that Put away has steps on the lines: the called routines as
they are, with notes added to Put away, and with Put away laid out on the grid (`callees-laid-out/`, made with
the mod's own `Layout.fit`; its steps the same). Said before the runs:

1. The run's `steps_hash`, and its `def`'s, is 1f4db38b in all three, as on 0.26.3.
2. Put away's `call.hash` is 6acda227 as it is, 70779f5b with the notes (both as on 0.26.4), and a third value
   laid out; the other four routines keep theirs.
3. `call.steps_hash` is the same in all three (the two of Put away: 9b17a09b, 8eaf9dda).
4. `call.hash` is still on every step inside a call, and `called_routine_hash` still in `expanded`.
5. `StepsHashAgain`: the line's hash, the hash worked out again, and the one with the called routines' own
   hashes left out are one value in every run.
6. The reader finds nothing wrong; the lines otherwise as before (stays of 50, 30, 40, 20; the Take one box
   from the second run; the failed Take taken by the Try).

**Scored (16:54):** all six held.

| # | Said | Was | |
|---|---|---|---|
| 1 | The run's `steps_hash` and its `def`'s: 1f4db38b in all three | so | held |
| 2 | Put away's `call.hash`: 6acda227, 70779f5b with the notes, a third laid out; the others keep theirs | 6acda227, 70779f5b, 90e5f74f; so | held |
| 3 | `call.steps_hash` the same in all three | so | held |
| 4 | `call.hash` on every step inside a call; `called_routine_hash` in `expanded` | 28 of 28 in each; so | held |
| 5 | `StepsHashAgain`: one value in every run | 1f4db38b three times | held |
| 6 | The reader finds nothing wrong; the lines as before | so | held |

- **The find of 15:48 is mended.** A run's `steps_hash` is of what ran again: the same on 0.26.3 and 0.26.5,
  and the same whether a called routine has notes or cells or neither. `call.hash` moves with both, as a
  run's `hash` does.
- **Only lines written by 0.26.4 by a routine that calls others carry the other hash.** There are none in play
  (the game has 0.25.3). `StepsHashAgain` built against 0.26.5 gives such a run the mended hash from its
  `def` line (the 15:45 run: the line says 996c2fca, worked out again 1f4db38b).
- Nothing asked of Core this time.

## Four lines of play on 0.26.5 (2026-12-05, 10:33)

Her log went from 110 lines to 114 in the night (the file's time 03:26; the routines file's 03:22). The lead:
he logged in, "no actual experiments got done". Said before they are read:

1. Line 111 is a `version` line that says 0.26.5, the first thing the game wrote after the update.
2. One of the four is a `def` of Harvest Time with a new hash and a `steps_hash` and no `expanded`: the routines
   file changed four minutes before the log did, which reads like a save and then a start.
3. The other two are one step and one run: a run started and ended early by him (cancelled or stopped, the
   stop from the master), with one step done or cut off. Less likely: a plain errand in place of the run.
4. A run line, if there is one, has `steps_hash` and `hands`.
5. The reader finds nothing wrong in the 114.

**Scored (10:34):** two held, two missed, one not tested.

| # | Said | Was | |
|---|---|---|---|
| 1 | Line 111 is a `version` line, 0.26.5 | so | held |
| 2 | A `def` of Harvest Time, from a save | no `def`; no routine was touched | missed |
| 3 | One step and one run, ended early by him; less likely a plain errand | a plain errand, `lead_to`, with two steps (`lead`, `follow`), all done in one tick | missed, but for the "less likely" |
| 4 | A run line has `steps_hash` and `hands` | no run | not tested |
| 5 | The reader finds nothing wrong | none in 114 | held |

- **The routines file's newer time was the game's own save under 0.26.5, not a save of his.** A file's time is
  no sign of what he did; the guess built on it missed.
- **The `lead_to` errand done in one tick** fits the code: a lead step is done when she is at the place and her
  master within 8 blocks, so she stood there with him beside her as it was asked. Its two steps took 0 ticks.
  The lead (10:36): so it was; both stood at the marked spot, which he had not noticed.
- **A `lead` step's line has no `walk`:** `Errands.walkTarget` has no case for it. Wanted of Core (10:34): the
  place as its target and the ticks she waited for him, so that lead walks can be learned.
- Nothing here for the step models.

## The simulator, M1: does a try take her steps? (2026-12-05, 10:58)

The first milestone of `planner/simulator-build-design.md`: the simulator runs (`planner/sim/`), with stand-in
numbers. Its check, `planner/sim/conform.py`: for each run of a test-world folder, what she believed as it began is
built from the truth (so belief and world agree), what changed by itself happens at its tick, the routine is played
out once, and the imagined steps are set against her real ones (kind, place, how it ended and why, what took a
failure, the called routine and line). Numbers are not judged. These folders have all been read before, so this
says that the code restates the runner, not that it foretells.

Said before the first run of it:

1. Harvest Time with until (the 00-16-25 folder, 6 runs) and the routine with calls (16-52-09, 4 runs; 15-45-43,
   12 runs): the steps the same in at least 8 runs of 10.
2. Where they differ, it is one of two things. A first run, where she has not looked yet and so believes less
   than the truth. Or a crop that ripened between the run's start and her work by a path the truth's changes do
   not time exactly for a try whose walks take stand-in ticks.
3. `failures.json` (3 runs): the failed Takes with their keys and what took them come out the same; the stay
   whose hours cannot be worked out is the one I am least sure of (whether her log has a line for it).
4. What was moved agrees less often than the steps: a cut's seeds are a stand-in average.

**Scored (11:03), on all 32 folders (272 runs, twelve routines):**

| # | Said | Was | |
|---|---|---|---|
| 1 | Harvest Time with until and the routine with calls: the steps the same in at least 8 runs of 10 | 19 of 22 on the first run of the check; 22 of 22 after one fix (below) | held |
| 2 | Differences: a first run where she believes less than the truth, or a crop ripening before her work | every first difference was a first run, and the cause was neither: the try did not let her see the field as she arrived | half: the place right, the cause not |
| 3 | `failures.json`: the keys and what took them the same | so, in both folders; the stay whose hours cannot be worked out leaves no line in her log either | held |
| 4 | What was moved agrees less often than the steps | the Wheat in 186 of 272; the seeds are a draw and were left out | held |

- **The steps are the same in 260 of 272 runs, the run's end in 269.** The 12 are one routine that stores at
  the Field: in the game the Field has a container of the storage room's within its reach, which the truth
  file does not say, so the try had no container there. The 3 are 0.26.0's runs, whose failed run said the key
  `routine`. Neither is a fault in the restating.
- **The one fault found: her sight on arriving.** A try kept her memory of the field as it was when the run
  began, so in each folder's first run it found nothing ripe by her memory and passed the Work as over, where
  she had seen two crops ripen on her way. Now a try lets her see a place's crops as she arrives, waits and
  works there. That is an assumption about her sight, to be checked in M2 against `crops.age` as Work as begins.
- **The Wheat moved is the same in 107 of 118 runs where the routine works until nothing is ripe, and in 65 of
  128 where it works a fixed time.** With a fixed time, whether a crop that ripens late is cut hangs on ticks,
  and the ticks are stand-ins. That is M2's to mend, not M1's.
- **Every kind of step runs** (`planner/sim/smoke/`, a made-up routine): the six the harvests never use too
  (look_in, look_around, wait_until, hand_over, come_to_master, mark and forget place). They have no real run to
  be set against yet.
- **The imagined lines pass the reader.** It now knows an imagined line and asks of it all that it asks of
  hers but for what only the executor can say. On the way it showed a gap in the reader: a Wait until whose
  time was up is written failed with why `timeout`, is no failure of the run, and nothing takes it; the
  reader's check of 0.26.0 would have called that wrong in her log. Mended.

## The simulator, M2: the record, and draft 2 of the step models (2026-12-05)

M2 of `planner/simulator-build-design.md`: the numbers are learned from her lines (`planner/sim/`, `Record`),
every quantity kept at several levels and mixed by the levels' record (`Mix`, `Rate`, `PerUnit`). Its check is
this draft's numbers against draft 1's, on the lines of play.

### Found while building, from folders read before (11:20)

Two things the truth files say that her lines alone do not. Both are from the 32 test-world folders already read.

- **Her sight of the field.** As a Work as begins, her count of ripe crops is the truth in 249 of 255 (one short
  in 6). So M1's assumption holds where it matters most: she sees the field as she arrives. As a Work as ends she
  is short of the truth in 54 of 249, by one to three ripe crops: crops that ripened out of her view while she
  worked. The simulator does not have that yet; it lets her see every crop within ten ticks.
- **Her cuts cannot be counted from her lines.** The Wheat she gains is her cuts exactly (249 of 249). Her counts
  by stage as the work begins and ends give the cuts in 90 of 109 works that end by `until`, and in 29 of 140
  works of a fixed length (short by 1.4 of about 6), because crops that grow meanwhile hide cuts. The simulator
  may not know that Wheat is the crop's own item, so a cut's gain is learned over an estimate that runs low.
  Asked of Core: a count of her cuts on the Work as line.

### Said before the record was run on anything (11:30)

Nothing below had been run when this was written: not the report, not the backtest, not a try with learned
numbers.

1. **Test world, each step's ticks said from the lines above it:** half within 1 tick, nine in ten within 20. A
   walk said mostly by the same route: nine in ten within 3. At the containers, not told how many she opens:
   nine in ten within about 21 (a Take that opens two where it mostly opens one); told how many: within 2.
2. **The 8-in-10 ranges will come out too narrow:** about 6 in 10 inside for walks. A route's walks repeat to a
   tick, so the range of what was seen is a point, and a walk one or two ticks off falls outside it.
3. **Play, 114 lines, against draft 1's script on the same lines:** the record has no pathfinder's estimate, so
   a route's first walk is said from her pace alone. A step's ticks: half within 3, nine in ten within 60, the
   worst about 150 (the hillside). Draft 1 will be better at nine in ten; on routes walked before the two will
   be the same to a few ticks.
4. **Whole runs in play, their steps added up:** Harvest Time within 2% (most of it is a wait that is asked for).
5. **A cut's gain:** in the test world Wheat 1.1 to 1.3 a cut and seeds 2.6 to 3.2, both high by what the cut
   estimate misses; in play Wheat 1.0 to 1.1 and seeds 2.5 to 2.7.
6. **The field's rate against the truth,** folder by folder: within 30% in two folders of three. Which way it
   leans I cannot say.
7. **Tries with learned numbers** (the truth as her beliefs, numbers from the runs before in the same folder):
   most tries take her steps in 240 or more of 272 runs. A run's length, the middle of the tries against what
   it took: within 10% in 8 runs of 10 from a folder's third run on; a folder's first run, with nothing on
   record, off by 20% to 40%.

### Scored (11:43)

The first column of figures is the method as it was first written, which is what the guesses were about. The
second is after four changes made with these lines in view (listed below), so it is no test.

| # | Said | As first written | After the changes | |
|---|---|---|---|---|
| 1 | Test world, a step's ticks: half within 1, nine in ten within 20 | 2.5 and 25.6 (1,352 steps) | 1.1 and 24.4 | missed |
| 1 | ... a walk said mostly by the same route: nine in ten within 3 | 6.0 (449 walks) | 3.6 (447, by the route's ticks as last time) | missed, then near |
| 1 | ... at the containers, not told how many she opens: nine in ten within 21; told: within 2 | 26.0; 6.0 | 25.4; 5.4 | missed |
| 2 | The 8-in-10 ranges too narrow: about 6 in 10 inside for walks | 739 of 988, 7.5 in 10 | 829 of 988, 8.4 in 10 | the direction right, the size overstated |
| 3 | Play, a step's ticks: half within 3, nine in ten within 60, worst about 150 | 4.3, 45.4, 78.2 (66 steps) | 2.7, 32.1, 77.7 | the half missed; the rest better than said |
| 3 | ... draft 1 better at nine in ten | draft 1: 1.0, 19, 66 (78 steps) | | held |
| 3 | ... the same as draft 1 on routes walked before | half within 3.6, nine in ten 18 | 1.8 and 9.7; draft 1: 0.8 and 5.0 | missed |
| 4 | Whole runs in play, Harvest Time within 2% | | 5 of 8 within 2%, all 8 within 3.5%; Lookout within 3.8% | half held |
| 5 | A cut's gain: test world Wheat 1.1 to 1.3, seeds 2.6 to 3.2; play Wheat 1.0 to 1.1, seeds 2.5 to 2.7 | | test world, works ending by `until`: 1.00 to 1.07 and 2.8 to 3.2; works of a fixed length: 1.3 to 1.5 and 3.6 to 4.1; play: 1.09 and 2.91 (three lines) | play's Wheat held; the rest missed, both ways |
| 6 | The field's rate within 30% of the truth in two folders of three | | 22 of 26; lower than the truth in 17 | held, and better |
| 7 | Most tries take her steps in 240 or more of 272 runs | | 251 of 268 | held |
| 7 | A run's length within 10% in 8 of 10, from a folder's third run on | | 181 of 208 | held |
| 7 | A folder's first run off by 20% to 40% | | 24.9% in the middle | held |

**The four changes made after the first figures were read:**

1. A level that says a route's ticks as they were last time, below her pace on the route. A named route is
   walked from slightly different spots, and its ticks do not follow the straight-line distance that finely.
2. A level by the mod's version, narrowest of all, for walks and for the time at containers. A release has
   moved both (96 ticks at the bunker's chests became 83).
3. A range counts the room around each value on record, where it was the bare spread of the values.
4. A line's first gain is when her bag was next looked at, every 20 worked ticks: a try draws the cut up to 20
   ticks earlier. This restates our own rule; it was found from tries running 20 ticks long.

Tried and taken out again: the pathfinder's estimate pooled over all versions of the mod. It made play worse
(a walk off by 94 ticks), because what the estimate takes in changed with releases, as section 8 of the design
says.

### Draft 2: what the record says of her 114 lines of play

Read from a copy of her log with every position shifted (see `PLANNER.md`). The middle and the range that holds
8 in 10; "thin" where the figure rests mostly on a wider level than its own.

| Walk | Times | Ticks | Over |
|---|---|---|---|
| storage room to Field | 9 | 34.5 (32.4 to 36.6) | 11 blocks |
| bunker to storage room | 9 | 159.5 (152.4 to 166.9) | 43 |
| Field to bunker | 5 | 126.0 (118.9 to 134.1) | 41 |
| Lookout Point to her master | 5 | 312.1 (264.8 to 332.5) | 72 |
| storage room, home after a put-away | 5 | 46.8 (2.7 to 86.1), thin | 24 |
| Home to storage room | 2 | 76.4 (66.8 to 93.5), thin | 25 |
| Home to Lookout Point | 1 | 390.7 (306.6 to 430.7), thin | 83 |
| Any walk, for 20 blocks walked | 58 | 76.3 (60.0 to 91.0) | |
| ... to Lookout Point | 5 | 99.8 (77.6 to 109.2) | |
| ... to the bunker | 9 | 65.4 (61.7 to 72.2) | |

| Quantity | On record | The record says |
|---|---|---|
| A walk failing | 0 of 58 | 0.8% for the next |
| At the bunker's chests, a Store | 9 | 91.0 ticks (79.6 to 98.5); the 96 and the 83 of two versions |
| At the storage room's, a Store | 14 | 49.0 (47.0 to 51.1) |
| At the storage room's, a Take | 10 | 18.0 (15.8 to 47.1), thin: one chest opened nine times, both once |
| Between two steps | 57 | 1 tick; 2 after a Work as |
| A look around | 5 | 60.0 (57.7 to 62.3) |
| Work as Farm at the Field, to the first gain | 4 | 20.0 (18.1 to 21.9), the look's own 20 ticks |
| ... from one gain to the next | 2 | 14.1 (9.6 to 20.5), thin |
| ... a cut's Wheat | 11 cuts, three lines | 1.09, spread 0.65, thin |
| ... a cut's seeds | 11 cuts | 2.91, spread 1.34, thin (draft 1, over nine works: 2.58 a Wheat) |
| The Field, a crop's advances in 1,000 ticks | 22 in 230,250 crop-ticks | 0.10 (0.07 to 0.12), thin: two stretches between works |
| A container changed by someone else, a game day | 1 each at the bunker and the storage room | 0.04 (0.01 to 0.08), thin |

### Draft 2 against draft 1

Both say each step from the lines above it. Said minus taken, in ticks.

| | Steps | Half within | Nine in ten within | Worst |
|---|---|---|---|---|
| Draft 1 (`backtest_steps.py`, as committed), all 114 lines | 78 | 1.0 | 19 | 66 |
| Draft 2, from her lines alone | 66 | 2.7 | 32.1 | 77.7 |
| Draft 2, told the pathfinder's estimate and how many she opens | 66 | 1.3 | 30.1 | 72.9 |
| Draft 2 in the test world, from her lines alone | 1,352 | 1.1 | 24.4 | 53.4 |
| ... told the estimate and how many she opens | 1,352 | 1.0 | 7.3 | 53.4 |

- **Draft 2 is worse than draft 1 on these lines, and I know why.** Draft 1 was told two things a step line
  only says afterwards: the pathfinder's estimate for the walk, and how many containers she opens. The
  simulator offline has neither. A walk not walked before on that route is said from her pace alone, and her
  pace to one place differs by where she comes from (through the bunker's door or not): 23 such walks, half
  within 13 ticks, where draft 1's estimate with the place's own offset had its 20 within 3.8.
- **Told both, it catches up in the test world and not in play.** In the test world the estimate takes nine
  in ten from 24 ticks to 7. In play the record sees four versions of the mod in 114 lines (none said
  before 0.24.8, then 0.25.1, 0.25.2, 0.26.5), and each change starts the estimate's levels empty; draft 1
  fell back on the estimate as it is, the record falls back on her pace. For slice 2, where the pathfinder
  can be asked: the estimate as it is should be a level.
- **Where draft 2 is better:** it gives a range with every figure, it mixes its levels by their record where
  draft 1 had a fixed order chosen by hand, and it covers what draft 1 left to notes: the time between steps,
  a walk failing, the field's rate, a cut's gain, a container changed by someone else.
- **Neither is tested by these lines.** Draft 1's order was chosen with lines 1 to 65 in view, draft 2's four
  changes with all 114. The test is lines not read yet: new test-world runs, and play to come.

### What the record cannot say yet

- **A cut's gain on works of a fixed length.** The cut count is short there, so a cut's Wheat reads 1.3 to 1.5
  where the truth is 1. Asked of Core: `cuts` on the Work as line.
- **How many containers she opens.** It follows her memory of each container, which only the begin line's
  `boxes` would give. Until then a Take at the storage room is 18 or 48 ticks and the record cannot say which.
- **Crops that ripen out of her view while she works.** A try lets her see them within ten ticks.
- **Where she stands after a Work as.** A try puts her at the place's middle; her walk from the Field then
  starts up to ten blocks off.
- **Growth while nobody is near.** The field's rate is per tick of the world, and a field only grows while
  its ground is loaded. In play the rate is from two stretches.

## 0.26.6: the begin line, her cuts, and the look before an until ends (2026-12-05)

Core's answer to the asks of this morning (f2700e4): a `begin` line as a run or plain errand begins; `cuts`
and `cuts_by` on a Work as line, counted at TLM's own harvest call; `until_looks`; a lead step's `walk` with
`waited`. And one change of behaviour, the lead's decision at 12:09: when a Work as's `until` reads her eyes
and first holds, she looks around once (four quarter turns, 60 ticks) and the until is read again; the step
ends only if it still holds.

### Said before any 0.26.6 line was read (14:40)

Read so far: Core's two messages and the code of the begin line's writer and the runner's look. No run made.

1. **The begin line holds every field section 11 of the design marks needed,** under Core's names
   (`looked_age` in ticks where I wrote `looked_in_ago`). One thing the simulator uses is not in it: where her
   master is, for a Hand over or a Come to master. The harvest routines need neither.
2. **In the test world a run's begin line comes before its first step** and names the routine's three places.
   The Field has `known` 1 or more from a folder's second run on (the storage room's chest within its reach),
   and `crops` from the first run on.
3. **What she believes of the field as a run begins is short of the truth** in more than half the runs after
   a folder's first, by what grew in the gap since she last looked; never over it.
4. **What she believes is in the storage room is the truth** in every run after the first (nobody else
   touches it there).
5. **`cuts` is her Wheat gained on every Work as line** that gained Wheat with her bag untouched.
6. **A Work as that ends by `until ripe_at = 0` has `until_looks` 1 in most cases, 2 in a few,** and its
   `worked` is 60 to 80 ticks longer than such works were on 0.26.5 (their middle was near 60).
7. **Ripe crops left standing as such a work ends:** in fewer than 1 work in 20, where it was 54 of 249.
8. **The reader will call `begin` an unknown kind** and find nothing else wrong.

### Scored (14:48), on three test-world folders of 0.26.6

Sixteen runs: Harvest Time version 9 with its until (6), the routine with calls (4), and version 7 with works
of a fixed 500 ticks (6). The first begin line was read by eye, field by field.

| # | Said | Was | |
|---|---|---|---|
| 1 | Every needed field is in the begin line; her master's place is not | So | held |
| 2 | The begin line comes before the run's first step and names the routine's three places | So, in 16 of 16; a called routine's places are among them | held |
| 2 | The Field has `known` 1 or more from a folder's second run on | 0 in 16 of 16 | missed |
| 3 | Her count of ripe crops as a run begins is short of the truth in more than half the runs after the first; never over | Short in 3 of 13, the same in 10, never over | missed, but for "never over" |
| 4 | What she believes is in the storage room is the truth | In 26 of 26 readings (the storage room's seeds, the bunker's Wheat) | held |
| 5 | `cuts` is her Wheat gained | 16 of 16 works | held |
| 6 | An until-work has `until_looks` 1 mostly, 2 in a few, and is 60 to 80 ticks longer than before | Looks 1 in 5 and 2 in 5; worked 99 to 499 ticks, where it was 39 to 99; 2 of 10 ran to the step's own limit | missed, by far |
| 7 | Ripe crops she does not know of as such a work ends: fewer than 1 work in 20 | 0 of 10 | held, on few |
| 8 | The reader calls `begin` an unknown kind and finds nothing else | So | held |

- **Why the Field's `known` is 0 (guess 2).** This morning I wrote that the Field has the storage room's east
  chest within its reach. That is true of the world: the chest is a double one, and one half of it (46 66 17)
  lies within the Field's reach, so a Store at the Field finds it. It is not true of her memory: she remembers a
  double chest under the half she opened, and from the storage room that is the other half (46 66 18), a block
  outside the Field's reach. So `containers_known` of the Field says no where a Store there would work. For the
  simulator: `known` is what she remembers, and a place where she remembers nothing is not a place with nothing.
- **Why she is rarely short at the begin (guess 3).** Between runs she stands some 15 blocks from the field with
  it in view, and her passing glances keep it fresh: her look at it was 8 to 1,118 ticks old as runs began,
  under 500 in 10 of 13. The test scene does not make her beliefs go stale; a scene that is to test that has to
  keep her out of sight of the field.
- **Why the works got so much longer (guess 6).** The look does what it was meant to: in 0 of 10 works did a
  ripe crop stand unknown to her at the end. But it also finds crops that ripened while she worked, and TLM's
  farm task is slow to get to those: from ripening to her cut took a middle of 70 ticks on 0.26.0 (175 crops; 9
  in 10 within 262, the longest 435) and 113 on 0.26.6 (11 crops). While she knows of a ripe crop the until
  cannot hold, so she stands and waits for her own task. In this scene two butterflies and a sprinkler ripen a
  crop every hundred ticks or so; play's field is far slower, and there a look should mostly add its 60 ticks.
  Runs of Harvest Time took 672 to 1,060 ticks where they took 606 to 652.
- **A cut's gain is now exact.** On the works of a fixed length my count from her stages said 1, 6, 12, 7, 10
  and 10 where `cuts` says 4, 10, 13, 12, 18 and 11.
- **Three small things in the begin line, told to Core:** the storage room carries the Field's crops too (it
  lies within Work as's reach of them, as `ripe_at` counts), and nothing says they are the same crops; `room`
  is not written for an item class; her master's place is not in it.


## The simulator, M3: scored on runs not read before (2026-12-05)

M3 of `planner/simulator-build-design.md`: the simulator is given what her log gives it and nothing else (her
begin line as her beliefs, the record of her lines from before as its numbers, a world it draws for itself),
and its tries are set against runs it has not seen. `planner/sim/m3.py` does the scoring.

### Made ready on four folders that were read (15:08)

The three folders of the 0.26.6 check above and a fourth made to trace her works (v9, four harvests), each
scored with the other three as her log from before. What was changed on them, each from something seen:

- **Beliefs come from her begin line**, and the world is drawn from them: a place she remembers nothing of has
  containers with the chance her log gives, and holds what she asks for with the chance her log gives for a
  find she did not expect (asked by the item's id, as her lines name it).
- **Her work is paced as TLM paces it** (source read, and a trace of four works): a search that finds a ripe
  crop is followed 5 ticks after the cut by the next; one that finds nothing by the next 120 to 239 ticks
  later; during her look her walking is held and a found crop is found again as the look ends. She learns of a
  crop that ripened by a passing glance (a third of the glances, a guess) or by her look.
- **Crops that turn ripe while she works are counted apart** from those that ripen while she is away. In this
  scene the butterflies are topped up as each run starts, so they ripen crops just as she arrives: 12 of 27
  ripenings in the first folder fell inside her works, which were an eighth of its ticks.
- The trace showed one thing the simulator does **not** do: her task's wait for its next search stands still
  while she strolls (a walk of up to 45 ticks now and then), so a ripe crop can wait longer than 239 ticks
  (336 in the trace). Left out; it makes long works come out somewhat short.

On those four folders (20 runs, 200 tries each): Brier for "ends well" 0.001 to 0.039; the tries' middle off
the run's length by 1.1% (fixed hours), 9.6%, 13.2% and 21.8% (until, v9); the length inside the range of 8 in
10 tries in 17 of 20; what was put away inside its range in 37 of 40. The code was then left alone
(fingerprint of `src/*.java`, `m3.py`, `conform.py`: 52b876df5e452518).

### Said before any of M3's runs was made (15:09)

Nine folders, 52 runs, the four folders above as her log from before; 200 tries a run.

| # | routine | setting | harvests |
|---|---|---|---|
| 1 | v9 | seed 7 | 6 |
| 2 | v9 | seed 11, butterflies topped up 1,500 ticks after each run's start | 6 |
| 3 | v7 (fixed hours) | seed 13 | 6 |
| 4 | calls (with its callees) | seed 17 | 4 |
| 5 | failures | seed 1 | 6 |
| 6 | guarded | seed 5 | 6 |
| 7 | try-field-first | seed 3 | 6 |
| 8 | by-class | seed 9 | 6 |
| 9 | v9 | seed 19, term SUMMER_SOLSTICE | 6 |

1. **Ends well, as a Brier score over all 52 runs: 0.04 to 0.10** (the line that ends slice 1 is 0.15). Each
   folder's first run costs most: she knows nothing of the storage room, the tries say about 0.6. Without the
   first runs: under 0.03.
2. **The failures routine fails every run**, and the tries say so: under 0.35 to end well in its first run,
   under 0.05 after.
3. **Length, the tries' middle against the ticks the run took, middle over all runs: 8 to 20% off** (the line
   is 50%). Fixed hours (3, 7): under 5%. Until-works with the top-up at the run's start (1, 6, 8, 9): the
   tries too short in most runs from the third on, by 10 to 30%. With the top-up moved into the gap (2): within
   15%, either way.
4. **The run's length inside the range of 8 in 10 tries: 65 to 85% of runs** (80% would be right).
5. **What was put away inside its range: 75 to 90%** of run and item pairs.
6. **Most tries take her steps, with their outcomes: 80% of runs or more**; the misses are first runs.
7. **Where I expect it wrong:** first runs (short, from the tries that fail at the first Take); folder 9 until
   its own lines say how the field grows in that term (Wheat off in its first two or three runs); folder 7's
   Store at the Field (she remembers no container there; the tries draw one with the chance her log gives for
   a place, which is high, where the Field has none she knows).

### Scored (15:20), once, on the nine folders

The nine folders were made at 15:10 to 15:19 (`harvest-2026-12-05_15-10-47` to `_15-18-19`), checked by the
reader (0 wrong in each) and scored with the code as left at 15:08.

| runs | count | Brier, ends well | most tries take her steps | length: middle off | inside 8 in 10 | put away inside its range |
|---|---|---|---|---|---|---|
| a folder's first | 9 | 0.087 | 3 of 9 | 58.7% | 6 of 9 | 17 of 17 |
| its second | 9 | 0.000 | 9 of 9 | 5.5% | 7 of 9 | 15 of 16 |
| its third and later | 34 | 0.000 | 33 of 34 | 9.7% | 16 of 34 | 56 of 60 |
| all | 52 | 0.015 | 45 of 52 | 7.5% | 29 of 52 | 88 of 93 |

**Neither line that ends slice 1 is crossed:** Brier 0.015 against 0.15 with 52 runs, the length's middle 7.5%
off against 50%.

Against what I said:

1. Brier 0.04 to 0.10: **missed, it is better** (0.015). The first runs said 0.73 where I guessed 0.6. Without
   them 0.000, as said.
2. The failures routine: **held.** It failed all six times; the tries said 0.28 in the first run and 0.00 after.
3. Length 8 to 20% off: 7.5%, just under. Fixed hours under 5%: **held** (2.5% in the middle, 5% at worst).
   Until-works "too short in most runs": **missed, and the other way round.** From a folder's second run on
   the tries were too long in 20 of 28 runs with an until and too short in 8, 12.3% off in the middle. Her runs
   fall in two heaps (the work ends at her first look, some 640 to 760 ticks; or a crop ripens before that and
   the run takes 880 to 1,040), and the tries' middle sits between them, nearer the long one. With the top-up
   moved into the gap (folder 2) two of five runs were outside the 15% I said (16 and 21%).
4. Inside the range of 8 in 10 tries, 65 to 85%: **missed, it is worse: 29 of 52 (56%).** 17 runs were shorter
   than the tries' low end, by 3 to 66 ticks (half of them by under 25); 6 were longer than the high end, five
   by under 20 ticks and one by 134. The ranges of the fixed-hours runs are some 35 ticks wide and miss by a
   few ticks (7 of 10 inside); the short until-runs are what the low end misses.
5. Put away 75 to 90%: **missed, it is better** (88 of 93, 95%).
6. Most tries take her steps in 80% of runs or more: **held** (45 of 52). Six of the seven misses are first
   runs. The seventh is by-class's third run: she believed nothing was ripe, nothing had ripened, the until
   passed at once and the run took 219 ticks; 26% of the tries said so, the others had a crop ripen while she
   was away.
7. Where I expected it wrong: first runs, yes (and they are a state play does not have: a new world with
   nothing remembered). Folder 9 in another term: **no, it was right** (Wheat inside its range in all six
   runs). Folder 7's Store at the Field: wrong in 30% of the first run's tries, right from the second run on,
   when her log had said once that the Field has no container.

What this does and does not show:

- It shows the simulator can be fed from her log alone and say how a run of a known routine goes: which steps,
  whether it ends well, what is put away, and its length within a tenth or so.
- **The Brier score is easy here.** 46 runs ended well and 6 failed for a reason her beliefs already held (no
  Diamond in any box she knows). No run's end was in doubt in a way only the world could settle, such as room
  running out or a belief gone stale. The scene keeps her in sight of the field and the boxes never fill. The
  score says nothing is broken; it does not yet say the simulator can weigh a doubtful run.
- **The ranges are not to be trusted yet**: 56% inside where 80% would be right, and the fault has a direction
  (short until-runs come out a few dozen ticks long). That is the first thing to mend before ranges weigh one
  routine against another.
- Left out and known: her strolls stopping her task's clock; the top-up's pulse of ripening within a work
  (counted as one rate over the whole work).

### What M3 still lacks

Section 10 of the design asks for three sets of runs. Set 1 (folders read) is the four above. Set 2 (new
test-world runs) is these nine, in part: other seeds and another term are there, a routine that always fails
is there; **not** there are routines with look_in, wait_until, mark and forget place, a routine that fails only
some of the time, and a scene that lets her beliefs go stale. Set 3, **the score that counts, is play on
0.26.6**: runs of her routines in the lead's world with their begin lines. Her log had no such run when this
was written. The table by step kind is made for tries from the truth (`conform.py`, `learned.py`), not yet for
tries from her beliefs.

## M3, set 3: play on 0.26.7, a first day (2026-12-07)

The lead ran Harvest Time as her routine for one day shift (Day 68) and sent three screenshots with the
word that it was done. The form he ran is the older one: Take 16 Wheat Seeds at the storage room, go to the
Field, Farm for half an hour, report her Wheat, Store all Wheat at the bunker, Store what she took at the
storage room. No until, so the look of 0.26.6 and what replaced it in 0.26.7 are not tested by this day. The
game had 0.26.7 (Core's of 2026-12-05, 17:56: background looking, the farm-search nudge, `crops.bounds`,
`master` on the begin line), which I had not read in the test world; the simulator is the one scored at
15:20 on 2026-12-05, made for 0.26.6.

### Said before any new line was read (00:02)

**What I had already seen**, from the screenshots (her Journal and a Trace) and so cannot guess blind: seven
runs, all reported; her Wheat at each report 24, 3, 6, 3, 2, 0, 0; "usually 52 s" a run (about 1,040 ticks)
and one of 1.6 min; in that one she planned the same 10-block way to the storage room over and over for
some 600 ticks, in follow mode, at a corner of the field. Her log had 114 lines before and has 173 now.

What I say of the lines and of the score:

1. **The lines:** seven begin lines, each before its run's first step, and no line the reader calls wrong
   but for the fields new in 0.26.7, which it does not know yet. `cuts` on each Work as is her Wheat gained
   (24, 3, 6, 3, 2, 0, 0, a wheat a cut).
2. **Ends well:** all seven ended well and the tries say so: 0.85 to 0.97 for each (her log has one failed
   Take in ten runs), a Brier score under 0.02. Seven runs say little; the line wants fifty.
3. **Length:** the tries' middle within 10% of the six usual runs, their middle error under 6%. The slow run
   is missed: the tries some 45% short, the run outside their range. Nothing in the simulator can stand
   still at a corner.
4. **Inside the range of 8 in 10 tries: 3 or 4 of 7.** The fixed-hours ranges were narrow in the test world
   and play's walks vary more.
5. **Wheat put away inside its range in 4 or 5 of 7.** I expect the misses in the first run, if her belief
   of the field was old as it began, and in the runs after it: the record's rate for the Field comes from
   her counts on 0.25 and 0.26.5, and a field cut bare at 09:50 that gives 3 and 6 again by noon grows
   faster than a stage at a time would have it. Wheat Seeds put away is 16 in every run, said so in 7 of 7.
6. **Most tries take her steps in 7 of 7**: the routine is one line of steps without a branch.
7. **The slow run's Store line** shows the trouble in its walk: far more ticks than the pathfinder's
   estimate, and progress checks that failed without the step giving up.

### Scored (00:06), once

Her log was read through the shifted copy (`shift_outcomes.py`, which now also moves `crops.bounds`). 59 new
lines: a version line (0.26.7), nine begin lines, 39 steps, eight runs, an errand, a feedback line. The
reader finds 0 lines wrong of 173. Scored with `planner/sim/play.py`, new, and the simulator as left on
2026-12-05 at 15:08 but for one line: it could not read `master` on the begin line as 0.26.7 writes it
(`at`, `age`, `by` where 0.26.6 had nothing), and now can.

| run | took | the tries' middle (8 in 10) | Wheat put away, said | ends well, said | her steps |
|---|---|---|---|---|---|
| 1 | 1,958 | 1,139 (1,107 to 1,167) | 24, 25 (20 to 31) | 0.99 | 99% |
| 2 | 1,700 | 982 (934 to 1,028) | 3, 2 (1 to 4) | 0.99 | 97% |
| 3 | 1,017 | 997 (954 to 1,056) | 6, 5 (3 to 8) | 0.98 | 98% |
| 4 | 997 | 988 (898 to 1,052) | 3, 1 (1 to 3) | 0.99 | 92% |
| 5 | 1,005 | 985 (950 to 1,181) | 2, 2 (1 to 4) | 0.99 | 98% |
| 6 | 662 | 673 (645 to 1,028) | 0, 0 (0 to 2) | 0.99 | 61% |
| 7 | 615 | 654 (638 to 997) | 0, 0 (0 to 2) | 0.99 | 72% |

Seven runs: Brier 0.000; the tries' middle 2.0% off the run's length in the middle and 42% at worst; the
length inside the range of 8 in 10 tries in 4 of 7; what was put away inside its range in 14 of 14; most
tries take her steps in 7 of 7. An eighth run, the next morning, the lead stopped from the Mind tab; it is
left out.

Against what I said:

1. The lines: **held, but for the count.** Eight begin lines for the routine (the eighth run I did not know
   of) and one for an errand, each before its first step. `cuts` is her Wheat gained in 8 of 8 works.
2. Ends well: **held.** The tries said 0.98 to 0.99, a little above the 0.85 to 0.97 I gave.
3. Length: the usual runs **held** (0.9 to 6.3% off, 2.0% in the middle). **There were two slow runs, not
   one** (the Journal's line names only the slowest): 1,958 and 1,700 ticks, the tries 42% short of both, both
   outside their range, as said of the one.
4. Inside the range, 3 or 4 of 7: **held, 4.** The misses are the two slow runs and the seventh, 23 ticks
   under the low end: the same side as in the test world.
5. Wheat inside its range in 4 or 5 of 7: **missed, it is better: 7 of 7.** I expected her belief of the
   field to be old as the first run began; it was 11 ticks old, and 1 to 81 in the others, because she
   stands in sight of the field. And the field does not grow a stage at a time: after the first run cut all
   24, two stood ripe at the next begin with the other 22 at stage 0. The record already had that way of
   growing from her earlier counts. Wheat Seeds 16 in 7 of 7, as said.
6. Her steps in 7 of 7: **held.** In the two runs without Wheat she skips the bunker, and 61 and 72% of the
   tries do; the others have a crop ripen and go there.
7. The slow Store's line: **held in what matters, wrong in the detail.** The walk took 616 and 814 ticks
   where the pathfinder expected 156. The line has no count of failed progress checks; it has `path`, and
   that tells more (below).

**The slow walks.** Three steps, all of them her way from the bunker's side to the storage room, 42 or 43
blocks: the first run's Take (537 ticks walked, 147 expected) and Store (616, 156), the second run's Store
(814, 156). From the third run on the same way took 162. On the slow ones `path.plans` is 17, 17 and 20
(2 otherwise) and `path.walked` is 160, 181 and 242 blocks (55 otherwise); `circling` is 0. So she did not
stand: she walked four to six times the way's length, out and back, planning the same last 10 blocks each
time (the Trace). Her master was within 2 to 4 blocks of her at some point in each of those steps and in her
sight for most of it. In the third run he was still 5 to 9 blocks from her and the walk was as expected; from
the fourth on he was 13 or more away as the run began. The lead saw it at one corner of the field, and only
with her home mode off (his screenshot during the second run's slow Store shows Following, a later one
Staying home). The lines do not say her mode, and cannot say what turned her back. A guess, no more:
something that keeps a following maid near her master sets her walking back as she passes a set distance
from him, and the errand sends her on again. That is Core's to find; told at 00:07
(`m1796594840000-planner-play-0267`, and a correction after it).

What this day does and does not show:

- On a routine her log knows well, in her own world, the simulator says the run's steps, its end, what is
  put away and its length as well as it did in the test world.
- It is **seven runs of the easiest kind**: fixed hours, no branch, nothing doubtful, her beliefs fresh.
  The line for "ends well" wants fifty runs and some whose end is in doubt. The other three things asked of
  the lead on 2026-12-05 (the form with the until, Lookout, the seeds taken out behind her back) are still
  to come.
- A walk turned back by something outside the routine is not in the simulator. Her record now holds three
  such walks on that way, so its range for it is wider from here on.
- **The simulator is still 0.26.6's** in two things 0.26.7 changed: the 60-tick look before an until ends is
  gone, and her farm task is nudged to search at once when she knows of a ripe crop (`nudged` 1 and
  `nudge_saved` 30 on the second run's work). Neither mattered to a work of fixed hours. Both do to the
  form with the until, and are to be built before that form is scored.

## 0.26.7 in the test world: background looking, the until decides at once, the farm-search nudge (2026-12-07)

Core asked for this read (2026-12-05, 17:56): the same three folders as the 0.26.6 read (Harvest Time version
9 with six harvests, the routine with calls with four, version 7 with works of fixed hours and six
butterflies), the same measures. What changed is in Core's README and message: one passive glance in three is
aimed at the way she has looked at least lately, so every way is seen within some 60 ticks during a task;
when an until that reads her eyes holds she glances at once at the ways not seen within those 60 ticks and
the until is read again in the same tick (the 60-tick look is gone); every 20 ticks, if she remembers a ripe
crop in her work area and her farm task has no target, TLM's wait for its next search is cut short.

### Said before any run was made (00:32)

1. **The lines:** 0 wrong by the reader in what it knows. No `master` on the begin lines (the scene has
   none). `crops.bounds` on begin and Work as lines. `known` at the Field is 1 from each folder's second run
   on. `cuts` is her Wheat gained in every work.
2. **Works with an until (ten of them) get short again: 39 to 259 ticks, the middle 99 to 139**, where 0.26.6
   had 99 to 499 and 0.26.5 had 39 to 99. At most one of ten runs to the step's limit. `until_looks` is 1 to 3
   a work; `until_glanced` 0 to 3, and 0 in at least half of the works.
3. **A ripe crop unknown to her as an until-work ends: in 1 to 3 of ten works** (0.26.6: 0 of 10; 0.26.5: 54 of
   249). The glance at the end only goes where she has not looked for 60 ticks, so a crop that ripened since
   her last glance that way can be missed.
4. **From a crop's ripening during a work to her cut: a middle of 40 to 70 ticks, nine in ten within 150**
   (0.26.6: 113; 0.26.0: 70 and 262). `nudged` is 0 to 4 on a work with an until and 2 to 8 on a work of fixed
   hours.
5. **Runs of version 9 take 600 to 800 ticks, the middle near 680** (0.26.6: 672 to 1,060; 0.26.5: 606 to 652).
6. **The six works of fixed hours cut within a quarter of the 68 crops they cut on 0.26.6** (51 to 85): the
   nudge gets her to a ripe crop sooner, but how many ripen is the butterflies'.

### Scored (00:43): the three folders, read

`harvest-2026-12-07_00-33-17` (version 9), `_00-33-58` (the routine with calls), `_00-34-35` (version 7, six
butterflies); 16 runs, all ended well.

1. The lines: **held.** 0 lines wrong; no `master`; `crops.bounds` on every begin and Work as line; `known`
   at the Field 0 in a folder's first run and 1 after; `cuts` is her Wheat gained in 16 of 16 works.
2. Works with an until: **shorter than I said.** 38 to 119 ticks (39, 39, 99, 99, 39, 59, 39, 38, 119, 99),
   the middle 49 where I said 99 to 139. None ran to the step's limit. `until_looks` 1 or 2; `until_glanced`
   0, 1 or 2, and 0 in four of ten works (I said at least half).
3. A ripe crop unknown to her as an until-work ends: **held, 2 of 10.** One ripened 12 ticks before the end,
   in a way she had looked within the 60 ticks; the other in the very tick the work ended.
4. From ripening during a work to her cut: **held.** 33 crops ripened during a work and 27 were cut in it:
   a middle of 56 ticks, nine in ten within 101, the longest 131 (0.26.6: 113 in the middle). `nudged` 0 to 2
   on works with an until, as said; 1 to 3 on works of fixed hours, where I said 2 to 8.
5. Runs of version 9: **shorter than I said.** 580 to 658 ticks, the middle 605 (I said 600 to 800, near
   680). That is 0.26.5's 606 to 652 again, with the crops known that 0.26.5 left unseen.
6. The six works of fixed hours cut 64 crops (68 on 0.26.6): **held.**

**For Core's question, whether 60 and 200 are the right targets:** nothing here speaks against them. The
works are as short as before the look existed, a ripened crop is cut within a middle of 56 ticks, and the one
real miss in ten works is a crop 12 ticks old. A target under 60 would only buy that one.

### The simulator taught 0.26.7's way (00:43), on these three folders

- **Which way holds comes from the version her lines were written by** (`mod` in a case's beliefs; the
  drivers set it). 0.26.6: the 60-tick look. 0.26.7 on: no look; an until that reads her eyes ends at the
  check where it holds (`until_looks` counts it); a crop that changed is noticed by a passing glance as
  before and at the latest 60 ticks on; every 20 ticks, if she knows of a ripe crop and her task has no
  target, its wait is cut to nothing (`nudged`, `nudge_saved` on the imagined line).
- **The ticks from one cut to the next are learned by how far apart ripe crops stand** (the root of crops to
  a ripe one). Her lines say 11 to 13 ticks a cut with seven to ten ripe and 18 to 20 with two, and one
  number for both made every short work come out long. **This is the fault behind "short runs with an until
  come out a few dozen ticks long"** of 2026-12-05.
- **Walks she was turned back on are left out of the fits** and counted (8 plans or more and at least twice
  the way walked): the three of Day 68, none in any test-world folder. See below.
- **A flaw in how I set up the scoring on 2026-12-05, found here:** the folders I gave the simulator as "her
  log from before" mixed scenes with two and with six butterflies. Its rate for crops ripening while she
  works then came out too high for a two-butterfly folder, and the tries cut a crop more and ran a check
  longer. That added to "too long in 20 of 28 runs". In play there is one world, so it does not arise there.

Version 9's folder, the tries' middle against the run's length and how many runs lie inside the range: with
all folders as her log from before and one number for the ticks between cuts, 8.9% off and 1 of 6; with the
spread, 5.2% and 3 of 6; with only two-butterfly folders as her log from before, 3.8% and 4 of 6. The routine
with calls: 3.6% off, 2 of 4. Version 7, all folders: 1.9% off, 2 of 6. Older folders and the
smoke routine give what they gave; Day 68 gives the same table (the scores above stand as scored).

Still off, and known: a try starts her walk after a Work as from the place's middle, where she really stands
at the crop she cut last (the Store at the bunker comes out 13 to 18 ticks long); the ranges of runs with
works of fixed hours are some 35 ticks wide and miss by a few ticks; a first run in a world she knows nothing
of.

### The turned-back walks of Day 68: the cause, and the lead's decision (00:30)

Core found it (`m1796595900000-core-follow-jumps`): TLM Personality 1.7.0's follow movement. For a maid in
follow mode whose master is more than 3 blocks off it looks up to 5 blocks along the line to him and, where
there is a gap with a safe landing, jumps her across it toward him, at most every 20 ticks. It runs outside
her brain, so Maid Brain's hold on TLM's own following during an errand does not reach it; in home mode it
stops for a maid whose task is not idle. Each landing restarted her walk. **The lead: nothing to change; home
mode is the natural fit for running errands.** For the simulator: such walks are not what a routine's run is
about, so the record leaves them out and counts them. Her mode is not on her lines; asked of Core.

## 0.26.8 and 0.26.9 in the test world: `path.set_back`, her mode on the lines (2026-12-07)

Core's of today (4f6bf5a, 061f6b4). For the lines: `path.set_back` on an action's line when above 0 (the
times she lost ground she had made on a walk to a fixed spot); `mode`, `home` or `follow`, on the begin line
(as the run begins) and on the run and errand lines (at the end), which I had asked for. Beside the lines: a
run as her task waits while she follows; the shift line names every slow run. Two small folders of Harvest
Time version 9: four harvests as the scene is (home mode round the map's Home), three with `-Ptwhome=off`.

### Said before either run was made (13:49)

1. `mode` is on every begin and every run line: `home` in the first folder, `follow` in the second, the same
   on a run's begin line and its run line.
2. No `path.set_back` on any line: nothing in the scene sets her back.
3. Nothing else in the lines differs from 0.26.7: the reader finds 0 wrong in what it knows, and the works
   with an until take 38 to 119 ticks.
4. With home mode off the runs are no slower: there is no master in the scene to be jumped toward.

### Scored (13:53)

`harvest-2026-12-07_13-50-38` (home mode, four harvests) and `_13-51-29` (`-Ptwhome=off`, three); seven runs,
all ended well. All four held.

1. `mode` is on all seven begin lines and all seven run lines, right after `as` on a run line: `home` in the
   first folder, `follow` in the second, the same at a run's begin and end.
2. No `path.set_back` on any of 35 step lines.
3. The reader finds 0 lines wrong; the works with an until took 39 or 59 ticks.
4. With home mode off the runs took 568 to 642 ticks, with it on 560 to 628.

The reader now checks `mode` (`home` or `follow`; a begin, run or errand line of 0.26.9 or later must have
it) and `path.set_back` (above 0 where it stands), tried on lines spoiled on purpose. The record takes a walk
as turned back from the line's own count too (`set_back` of 3 or more, where she reports it), beside the rule
of 8 plans and twice the way for older lines. `play.py` shows a run's mode, and a switch during it.

**A look at yesterday's changes on these two folders, not a score** (no guesses were written for it): with
the two 0.26.7 two-butterfly folders as her log from before, from a folder's second run on the tries' middle
is 1 to 8% off the run's length and the length lies inside the range of 8 in 10 tries in 3 of 5 runs; the two
misses are runs 8 and 10 ticks under the low end (on 2026-12-05 such misses were 3 to 66 ticks). The two
first runs, in a world she knows nothing of, stay poor: 0.41 to end well, and far too short.
