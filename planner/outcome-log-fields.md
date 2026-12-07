# The outcome log: the fields the planner asks for

2026-11-29, 07:25. Planner's answer to Core's request on the channel (`m1795929291121-core-outcome-fields`,
"The outcome log is next: which fields do you want, by name and type?"). The log is Core's and so is its
format; what is here are requests, each with what it is for, so that Core can cut knowingly. The lead's
decisions as Core reports them (07:13): 0.24.0 is the log only, one line per outcome in
`data/maidbrain/outcomes/<her uuid>.jsonl`; 0.24.1 is what she sees of it and the lead's feedback on an outcome.

Names checked against the source at 6edba22 (0.23.5); what was looked at is listed at the end.

## In short

1. **Core's draft for every line: all of it kept.** Asked on top: typed names beside `what`, a pointer from a
   step to its run, the time it was paused, and where she was.
2. **The planner's four, as Core wrote them,** with a few numbers more: for `work_as` the ticks asked; for the
   container steps what was asked and moved, and a small record per container opened; for a walk its
   straight-line distance and how far short it ended.
3. **The roll-up: not yet, for the planner.** Asked instead: raw lines kept 60 game days. Seven game days are
   about two hours and twenty minutes of play, and a statistic chosen before the first line exists is a guess. A
   guess is given all the same, in case the raw lines cannot stay.
4. **Predictions: later.** One name is reserved. The two predictions her code already makes (how long a walk
   will take; how many she believes are in a chest) are in the fields above, and that is where "finding out"
   starts.
5. **Two asks go beyond what was approved on 2026-11-27:** the longer keeping of raw lines, and step lines for
   plain errands as well as for a routine's actions. **The lead decided both at 07:28: yes.**

**Need** in the tables: **M** a step model or a kill criterion cannot be had without it; **W** wanted: cheap
at the hook, and it lets past days be replayed through the simulator once that exists; **L** later.

## What each number is for

| The planner needs | To | From these fields |
|---|---|---|
| How long a walk takes against what the pathfinder said | Add the real spread to the travel times; kill criterion "duration off by more than 50% (median)" | `walk.expected`, `walk.actual`, `walk.partial`, `walk.dist`, `walk.short` |
| How often a believed count is still right, by its age | The staleness of a belief (one rate, or one a place); `take` as an action that may find nothing | `kinds[].believed`, `.age`, `.found`; `boxes` |
| How often a step ends how | Failure chances by why key, for each kind of step and place | `op`, `place`, `outcome`, `why`, `by` |
| What a task yields, where, when | `work_as` as statistics and nothing else | `task`, `asked`, `worked`, `gain`, `bag_left`, `crops`, `season` |
| How long handling takes | Step times beyond the walk | `ticks`, `paused`, `walk.actual`, `opened` |
| Whether a run did what it was for, and in what time | Kill criterion "Brier above 0.15"; choosing between versions | run lines: `routine`, `hash`, `as`, `outcome`, `ticks`, `paused` |
| The state a run started from | Replaying past runs in the simulator on the day it is written | `bag`, `at`, `def` lines |

## Every line

Core's names are kept. Types as asked; "absent" means the key is left out, not null.

| Name | Type | Meaning | Need |
|---|---|---|---|
| `v` | int | Format version, 1 | Core's |
| `id` | string | Core's | Core's |
| `in` | string | On a step: the `id` of the run or errand it is part of. Absent elsewhere | M |
| `t` | int | Game time when it ended | Core's |
| `day` | int | The day, as her journal counts it | Core's |
| `tod` | int | Ticks of the day when it ended, 0 to 23999 (`t` cannot give it once the day is set by command) | W |
| `kind` | string | `errand`, `run`, `step`; `def` if the lines below are taken | Core's |
| `what` | string | Core's, for reading: the errand kind, the routine's name, the step as rendered | Core's |
| `errand` | string | On an errand: `Errand.kind` ("fetch_items") | M |
| `routine`, `hash`, `as` | string | On a run: its name, the hash of its JSON, and `once` or `task` | M |
| `op` | string | On a step: its kind in the routine language's words (below) | M |
| `line` | int | On a routine's step: its line in the routine as rendered (the "line N of M" of her context) | W |
| `place` | string | The place it is about, as saved; absent if none | Core's |
| `dim` | string | The dimension | W |
| `at` | [int, int, int] | Where she stood when it began | W |
| `outcome` | string | `done`, `failed`, `cancelled`, `stopped` | Core's |
| `by` | string | Core's: who ended it and how. One string or two, as Core has it. The planner only tells "the world said no" (`failed`) from "someone called it off", and `outcome` does that | Core's |
| `why` | {`key`: string, `args`: array} | The why key and its arguments | Core's |
| `ticks` | int | Game ticks from its start to its end | Core's |
| `paused` | int | Of those, the ticks it was set aside (an errand in between, the end of a shift, getting to safety, her own cancel). 0 if never | M |
| `path` | {`plans`, `longest`, `walked`, `circling`: int} | Core's | Core's |
| `items` | {`taken`, `stored`, `given`: {item id: int}} | By item id with a count. (`Errand.stored` and `.given` hold words today, "12 Wheat"; `actionStored` and `taken` hold ids.) | Core's; ids M |

**`op`: one vocabulary for steps, the routine language's** (`Spec.STEPS`): `go_to`, `come_to_master`, `stay`,
`work_as`, `take`, `store`, `look_in`, `look_around`, `hand_over`, `wait_until`. If a plain errand's steps get
lines too (see "Two asks"), the same words by what the step does: GO_TO `go_to`, GO_TO_MASTER
`come_to_master`, WAIT `stay`, TAKE `take`, STORE `store`, LOOK `look_in`, LOOK_AROUND `look_around`, GIVE
`hand_over`, WORK `work_as`; the rest by their own names in lower case (`return`, `accompany`, `lead`, `follow`,
`recover`, `flee`, `sit`). The planner's models are one a kind of step, whoever asked for the step.

## 1. `work_as` steps

Flat on the step line, as Core drafted.

| Name | Type | Meaning | Need |
|---|---|---|---|
| `task` | string | TLM's task id | M |
| `asked` | int | Ticks the step was to last (its hours times 1,000) | M |
| `worked` | int | Ticks she was at it with the task switched on (paused time not counted) | M |
| `gain` | {item id: int} | Her bag at the end minus at the start. Signed: seeds sown and bread eaten are negative. Kinds with no change left out | M |
| `bag_left` | bool | Core's flag: items left her bag during the step for another reason, so `gain` is not the yield | M |
| `crops` | {`ripe`, `total`, `age`: int} | At the start: the crop areas of her block memory within the task's reach of the spot, and the ticks since she last saw them. Absent if she never saw any | M |
| `crops_end` | the same | At the end. With `crops` it says how much of the ripe she got, and from run to run how fast it grows back | W |
| `season` | string | The season as the routine's `season` sensor gives it. Absent without Ecliptic Seasons | M |
| `term` | string | The solar term. Absent without the mod | W |
| `weather` | string | Her own reading where she stood at the start, the kind word (clear, rain, snow, thunder, fog) | W |

`work_as` lines are few and each is one sample of a black box. Asked: **never rolled up**, kept as they are (see
"The roll-up").

## 2. `take`, `store`, `look_in`

Core's `kinds` is kept for what was asked for, and a record per container is added. The first is what a
`take`'s model reads (was what she believed there, there?); the second is the sample for how fast a belief
goes stale, and every opened container gives one, whatever the step.

| Name | Type | On | Meaning | Need |
|---|---|---|---|---|
| `kinds` | array | `take`, `store`, `hand_over` | One entry for each kind asked for | M |
| `kinds[].item` | string | | The item id; empty if the words asked matched nothing | M |
| `kinds[].query` | string | | The words asked, only when `item` is empty | W |
| `kinds[].asked` | int | | How many were asked; 0 for all there is | M |
| `kinds[].believed` | int | `take` | How many she believed were at the place when the step began (her container memory's total). Absent if she had never looked there | M |
| `kinds[].age` | int | `take` | Ticks since the oldest of the looks that count rests on | M |
| `kinds[].found` | int | `take` | How many were in the containers she opened, as she opened them, before she took any. The place's whole count only when `opened` equals `known` | M |
| `kinds[].moved` | int | | How many she took, put away or handed over | M |
| `opened` | int | all three | Containers she opened in this step | M |
| `known` | int | all three | Containers at the place for this step (`Containers.at`) | M |
| `free` | int | `store` | Free slots in the containers she opened, before she put anything in | M |
| `free_believed` | int | `store` | Free slots she believed the place had when the step began (her memory's total). Absent if she had never looked there | W |
| `fit` | bool | `store` | All of it went in | M |
| `boxes` | array | all three | One entry for each container opened, set against her memory of it | M on `look_in`, W on the others |
| `boxes[].at` | [int, int, int] | | The container | |
| `boxes[].age` | int | | Ticks since she last looked in it. Absent on a first look, and then `kinds` and `same` are absent too | |
| `boxes[].kinds` | int | | Kinds she believed were in it | |
| `boxes[].same` | int | | Of those, the kinds found with the count she believed | |
| `boxes[].diff` | array of {`item`, `believed`, `found`} | | The kinds that differ, and kinds new to her with `believed` 0. At most 8; absent if none | |
| `boxes[].more` | int | | How many differing kinds were left out. Absent if none | |

**One thing in the source to mind:** `ContainerSteps` writes her memory after it has moved the items (`take` or
`store`, then `ContainerMemory.record`, around line 180). `found` and `boxes` are what the container held
**when she opened it**, set against the memory as it was before this step touched it.

## 3. Walks

`walk`, on every step that begins with one (`go_to`, `come_to_master`, and the first walk of `take`, `store`,
`look_in`, `hand_over`). The hops from one container to the next count as handling.

| Name | Type | Meaning | Need |
|---|---|---|---|
| `dist` | int | Blocks in a straight line from where she set out to the target | M |
| `expected` | int | Ticks the pathfinder gave. Suggested: the cost of the first plan that reaches the target, counted from the walk's start (the ticks already walked when it came are added); if none reached, the first plan's cost. Absent if no plan of ours was made (a ship, TLM's navigation) | M |
| `partial` | bool | `expected` is from a plan that did not reach: a lower bound | M |
| `actual` | int | Ticks from the walk's start to arriving or giving up | M |
| `short` | int | Blocks short of the target when it ended (`bestDistance`); 0 if she arrived | M |
| `from` | string | The place she set out from, if she stood at one; absent otherwise | W |
| `from_at`, `to_at` | [int, int, int] | Where she set out and the target | W |

## 4. Runs, errands, and three lines more

| Name | Type | On | Meaning | Need |
|---|---|---|---|---|
| `actions` | int | run | Actions it ran | W |
| `ended` | int | run | The line it was on when it ended without finishing | W |
| `bag` | {item id: int} | run, errand | Her bag when it began | W |
| `hp` | [int, int] | run, errand | Her health when it began and when it ended | W |
| `pred` | string | run | Reserved: the id of a prediction it was started under. Nothing writes it until the simulator exists | L |
| a `wait_until` line | step | | `op` `wait_until`, `asked` (its hours times 1,000), `ticks`, and `outcome` `done` when the condition came true (0 ticks if it already was) or `failed` with why `timeout`. It is not an action, so `Runner.actionEnded` does not see it today | W |
| a `def` line | `kind` `def` | | `routine`, `hash`, `json`: written the first time a hash appears in her file, so that a run can be replayed after the routine store has let that version go (it keeps the first and the last 30) | W |

## The roll-up

**Asked: none yet for the planner, and raw lines kept 60 game days.** Decided by the lead (07:28): 60 days it
is. The guess further down is then not needed now; it stays as the starting point for when a roll-up is
specified from real lines.

- Seven game days are 2 hours 20 minutes of play. The roadmap has the simulator wait until the log holds "a
  week or two of in-game days"; with seven days of raw lines, what the simulator would be checked against is
  gone before it is written. Roll-ups cannot be replayed.
- Which statistic is right is not known before the first line. Yesterday's lesson was the same one: the first
  measure chosen is seldom the one needed.
- By Core's own estimate a busy day is about 150 lines and 30 KB; with the fields above perhaps twice that.
  Sixty days are then under 4 MB a maid, less if old days are compressed.
- Core's own roll-up for her track record (0.24.1) is another matter and not touched by this.

**If raw lines cannot stay, the guess is this,** per subject and day:

| What | Asked |
|---|---|
| Subjects for steps | `op` and `place`. **Not the routine's version:** a walk or a take is the same step whichever routine asks, and a key that resets at every edit starves the counts. For the walk's numbers `from` joins the key; for `work_as`, `task` and `season` |
| Subjects for runs | `routine`, `hash`, `as` |
| A level above each (a kind of step at any place) | Not stored. Counts, sums and bins add up, so the planner adds them itself, as long as the finest lines are kept with no time limit |
| Outcomes | Counts by `outcome` and by `why.key` |
| Times | `n`, `sum`, `sumsq` of `ticks - paused`, and of that minus `walk.actual` (handling) |
| The walk's ratio `actual / expected` | A histogram, since the spread is skewed and the kill criterion is a median: 12 bins with edges 0.5, 0.67, 0.8, 0.9, 1, 1.1, 1.25, 1.5, 2, 3, 5. Only walks that arrived on a plan that reached; beside it counts of `partial` and of `short` above 0 |
| Staleness | Per place and age (bins doubling from 1,000 ticks: under 1,000, to 2,000, to 4,000, and so on to 64,000 and over): containers looked in, kinds believed, kinds found the same. And for `take`: how often `believed` was at least `asked`, and of those how often `moved` was |
| `work_as` | Not rolled up. Raw lines kept with no time limit: they are few, and a yield is drawn from the cases themselves, not from a mean and a spread |

## Core's four questions

1. **Which fields, what to add, drop or rename.** The tables above. Nothing dropped. Renamed: none of Core's;
   typed names are added beside `what`.
2. **The roll-up's subjects, and a level above.** Step kind and place, not the routine's version, for steps;
   the version for runs. No level above: sums add.
3. **A histogram in place of sum and sum of squares.** For the walk's ratio, yes, and beside the sums, not in
   their place. For yields, neither: keep the lines.
4. **A field for a prediction error now.** No. `pred` is reserved on run lines. What her code predicts today
   is logged beside what happened: `walk.expected` beside `walk.actual`, `believed` beside `found`.

## Two asks beyond what was approved on 2026-11-27

Both are in Core's area and were the lead's to decide. **Decided 2026-11-29, 07:28, in Planner's chat: both
go in.** On the first: "60 days is perfectly reasonable (we don't have to worry at all for these
few-megs-a-piece storage requirements cases)". On the second: step lines for plain errands "can go in as well,
they shouldn't be difficult to add".

1. **Raw lines kept 60 game days** (`outcomes.days`), where the design of 2026-11-23 has 7.
2. **Step lines for a plain errand's steps too,** not only for a routine's actions. A `take` asked for by
   `fetch_items` runs the same code as a routine's, and is as good a sample. In the source every errand's step
   ends in one place (`Errand.next`), which is why it looks cheap; if it is not, a routine's actions alone will
   do.

## As built (0.24.0), and how the lines are read

Core built the log on 2026-11-29 (0.24.0, commit 41168da) with every field of this note marked needed or wanted,
by these names and types; `pred` is reserved and nothing writes it. Planner read `outcomes/Outcomes.java`,
`OutcomeFiles.java` and the hooks in `Errands`, `ContainerSteps`, `Runner`, `WorkAs` and `MaidBrainNavigation`
against this note the same day (11:50), and at 13:05 the lines themselves: the 315 a full self-test run of 0.24.0
wrote (9 maids; 173 steps, 38 runs, 71 errands; Core's copy in `claude-tmp\claude\outcomes-selftest-0.24.0\`).
Those are scripted lines from a flat test world. The first lines of play were read at 14:00 (further down).

In the code nothing was found that is wrong. In the lines one defect was, which the code reading had missed (the
first point under "Found in the lines" below). What the code does beyond what the names say, and so how a reader
has to take the lines (the reader, `planner/experiments/outcomes/read_outcomes.py`, does):

- **`walk.expected` is not always a plan made as she set out.** It is the ticks from the walk's start to the search
  of the first plan that reached, plus that plan's cost. Within her pathfinder's budget the two are the same to a
  few ticks. On a walk too long for it, every plan is partial until she is near, and `expected` is then mostly ticks
  she had already walked: such a walk reads close to 1 whatever happened. The lines of 0.24.0 don't say which case a
  walk is; since 0.24.1 `walk.planned_at` does (below).
- **A walk ends a few blocks before its target** (an errand counts her arrived within 2.5 blocks; the plan's cost is
  to the block). Short walks therefore read below 1. The ratio is read by distance, and the difference in ticks
  beside it.
- **A step that was set aside and picked up later (`paused` above 0) walks again** from wherever she then is, and
  the same `walk` holds both walks' ticks with the first walk's `dist`, `from_at` and `expected`. Its walk is left out
  of the walk figures.
- **A step whose word is not a walk's can carry a `walk`:** `work_as`, `stay` and `wait_until` picked up later begin
  with the walk back to where they began.
- **A walk left out partway** (the walk back, when another errand came in on the way) is written `done` with
  `short` what was left. In 0.24.0 nothing else writes `done` with `short` above 0, so it can be told from a walk
  that fell short (`failed`), but only by knowing that; since 0.24.1 it is flagged (`walk.left`, below). A walk left
  out before she took a step has no line, which is right: nothing happened, and the rule that leaves it out is our
  own code.
- **`short` missing** on a step that did not end `done`: how far short is not known. It is not 0.
- **A kind's `believed` and `found` are not of the same thing** when she opened fewer containers than she knows
  there (`opened` below `known`): `believed` is of every container she remembers at the place, `found` of the ones
  she opened. A kind's `age` is that of her oldest memory among the place's containers, the same for every kind.
  How well her memory holds is therefore read from `boxes`, container by container, where believed and found are
  of one container. The place-level pair still answers the planner's own question for a Take: she believed enough
  was there (`believed` at least `asked`); did she get it (`moved`)?
- **A Store's `free` is counted as each container is opened**, before she puts anything in.
- **`gain` is her whole bag's change:** what she ate while working and what she picked up from the ground are in it.
- **What was under way when the server stopped has no line**, and a step may so point (`in`) at a run whose line
  comes much later, or at none. Missing lines, not wrong ones; a long Work as cut by quitting is the likeliest loss.

Two additions asked of Core on the channel on 2026-11-29, **built the same day as 0.24.1** (commit de9380a; both
one value in `walk`, `v` stays 1; the reader takes lines with and without them):

| Field | Type | What |
|---|---|---|
| `walk.planned_at` | int, ticks | how far into the walk the plan behind `expected` was searched (0 or a few ticks: a plan made as she set out) |
| `walk.left` | bool, only when true | she left this walk out partway; with no fixed target (her master gone) `short` is then left out |

A third addition, asked on 2026-11-29 at 14:21 and **built the same day in 0.24.3** (commit 29ed2b0; the lead's
decision of that hour; the reason is under "The first lines of play", and the plan is the roadmap's tab *What others
do around her*):

| Field | Type | What |
|---|---|---|
| `master.seen` | int, ticks | on a step line, only when she saw her master during the step: for how many ticks she had him in sight |
| `master.nearest` | int, blocks | the closest she saw him during the step |

From her sight's track of him: what she saw, and nothing she did not. A Work as line with `master.nearest` inside
her work range is read as "her master was at her side", and its yield is kept apart from her own.

As built: `seen` counts each tick of the step in which her track of him was seen within the last 30 ticks (her
recent events' "seen now"), so the 30 ticks after a last sighting count too; `nearest` is from where she stood to
where her track had him, taken at each new sighting. **No `master` on a line does not say he was not there:** she
may not have looked his way. The self-test cannot show the field at work: her master there is a stand-in that is
not in the world for her eyes, so of 179 step lines one has `master` (the scenario written for it: `seen` 49,
`nearest` 3), and none of the eleven steps done at her master's side does. **The check for play:** steps that end
at his side by what they are (come to her master, hand over, accompany, follow, lead) should nearly all carry
it. The reader prints that count. **Play has shown it (2026-11-30):** all three such steps on 0.24.3 carry it, and
`seen` agrees with a recording of her senses to within 6 ticks in 2,000 (see "The second test"). The two values
are relied on from there.

Core added one more in 0.24.3, from the walk of play that had no plan counted:

| Field | Type | What |
|---|---|---|
| `path.tlm` | int, only above 0 | how often TLM's pathfinder planned her errand's walk in place of hers (a ship at the goal or on the way, her own pathfinder off, a way only TLM's found) |

A walk with `tlm` and no `expected` is not one her estimate missed: there was no estimate of hers. The walk of
play did not come about again in a self-test scenario of the same walk, so its cause is not known; the next such
line will say whether TLM planned it. The reader tells the two apart (planned by TLM, or no plan counted and no
reason given). The 0.24.3 self-test run has one of the second kind: the walk of a `check_seen` errand to a door
she remembered (9 blocks, arrived, `plans` 0, no `tlm`). Told to Core at 18:33 with a guess: both that walk and the
walk home of play end away from the walk target's own block (within 4 of a door; at the edge of her home area).
Not traced.

### Found in the lines (the self-test's, 0.24.0; told to Core at 13:08)

The first three were mended the same day in **0.24.2** (commit 1edf18c): an action's first start stands, a
Store that had put everything away gets `fit` true, a Work as line has the household place she works at.
Lines of 0.24.0 and 0.24.1 keep the flaws; the checker and the reader allow for them.

- **A container step's start is recorded twice when its visit starts over** (5 of the 62 container steps: four
  picked up after being set aside, one with no pause). `ContainerSteps` calls `Outcomes.containersStart` whenever the
  step has no visit, and the second call appends the kinds again and overwrites `believed`, `age`, `free_believed`
  and `known`. Such a line lists a kind twice (so `moved` summed over `kinds` is double `items`), and a Take's
  `believed` is then her memory after she had already taken. `items`, `boxes`, `opened` and `found` are right. Still
  so in 0.24.1. Until it is mended: the checker reports the line ("the same kind twice"), and a Take's `believed` is
  read only on steps never set aside.
- **`fit` is missing on a Store that had put everything away before it was set aside** (2 lines): the step picked
  up had nothing left to do. `moved` against `asked` tells.
- **A Work as line has no `place`:** the step names none (she works where she stands), so the line has `at` only.
  The reader takes the place of the step before it in the same run, if that ended there. Asked of Core as a want.
- **`crops_end` is her memory, with its `age`,** and that age can be most of the step: in the one full Work as of
  the self-test she last looked at the field 507 ticks before the end of 600.
- **`return` for a maid with a home area arrives at the edge of that area,** many blocks before `to_at` (46 blocks
  asked, 37 walked). It is read with the walks to her master, apart from walks to a place.
- **`term` is Ecliptic Seasons' own name in capitals** (`SPRING_EQUINOX`); `season` is lower case.

### The first lines of play (2026-11-29, 14:00; 0.24.2)

The lead ran a test: the routine Harvest Time once, a put-away, a walk to the lookout with a look around and back
to the master, and a fetch that found nothing. 17 lines (12 steps, 1 run, 3 errands, 1 routine text). The checker
finds nothing wrong, and read by eye they match her journal item for item. Read where the game writes them; the
file itself stays out of git (it holds the base's coordinates), and so do the numbers that would place it.

What one run and three errands show. These are single cases, written down so that the questions are on record
before the answers come; no statistic is taken from them.

- **Walks.** Six level walks of 11 to 43 blocks at the base: actual minus expected between -3 and +7 ticks (the
  flat test world: -4). The climb to the lookout, 65 blocks and 14 up: 322 ticks against 251 expected (1.28), with
  three plans. The way back down to the master: 308 against 257 (1.20). Every `planned_at` is 0 to 2. If that
  holds, her pathfinder's ticks are good on the level and short on slopes, and the walk model needs the height
  climbed, not one factor.
- **One walk of nine has no plan counted:** the walk back after the put-away has `path.plans` 0 and no `expected`,
  though she walked 41 blocks and arrived. The self-test has one such walk in 85. The reader counts these apart.
  Told to Core as an observation.
- **Her memory of containers did not go wrong by age.** The three chests of one place were exactly as she
  remembered them after 7 game days. The chest of another was wrong in all three kinds after 9.6 game days, right
  after 2,440 ticks and again after 984, and wrong after 4,797 ticks: she believed 198 seeds
  there, the sum of what she had left and put in, and found 273. Someone else had added 75. So what makes her memory
  stale is whether anyone else uses the container, which differs from container to container. A curve of
  rightness against age over all containers, which is what the fallback roll-up in this note guesses at, would
  average two kinds of container that have little in common. To look at once there are more lines: per container,
  how often it was found changed by someone else.
- **The fetch that failed was one she could have foretold:** she believed there were no Iron Ingots at the place
  (her memory 4,782 ticks old) and found none. That is the case a simulator run before the errand would have
  flagged. It is also a case where flagging is all it may do: her master had asked for it by name, and the same
  place had just shown that her memory of it goes wrong within hours.
- **Work as, one line:** Farm at the field for 2 game hours in autumn, 24 of 24 crops ripe in her memory as she
  began (seen 25 ticks before), none ripe at the end; 1,977 of 1,999 ticks with the task on; her bag gained 37
  Wheat and 94 Wheat Seeds. More Wheat than the crops she remembered. Planner listed two causes (a field larger
  than what she has seen, crops ripening again) and **neither was it: the lead had put Bone Meal on some of the
  crops while she worked** (the lead, 14:09). Two things follow. This line (`s-o3cg-3`, day 60) is not her yield
  and is kept out of any yield figure. And the lead at her side is a cause the log cannot see: a line says what
  her bag gained, not who helped. Lines from test runs are the likeliest to carry it.
- **`bag_left` was true on that line** with no pause. In the code it is set when a TLM screen of hers is opened by
  her master during the step, or by TLM's Wireless IO, whether or not anything was moved. The lead did open her
  screen during the test, to put food in her bag (14:09). By the lines the food went in later: her bag has 3
  Golden Bread at the start of the run and of the put-away after it, 11 the next morning, and `gain` holds no
  food. So on this step the flag came from a screen opened with nothing moved in it. One case: how often the flag
  is set in play is watched before a finer one is asked of Core.
- **The 75 seeds were the lead's** (14:09), which is the reading above: her memory of that chest went wrong
  because someone else used it.
- **The bag on run and errand lines is most of their size:** she carries 43 kinds of item, about 1.3 KB a line.
  17 lines are 14 KB. At the 60 game days kept this is still small.

### The second test (2026-11-30, 23:05; 0.24.3), with a recording of her senses

The lead ran Harvest Time twice more, a put-away, the lookout errand and the routine Lookout, the last stretch
with her senses recorded. Her file has 44 lines (33 steps, 4 runs, 5 errands, 2 routine texts), nothing wrong by
the checker or by eye. Single cases still; what they add:

- **`master` holds in play.** The three steps done at her master's side on 0.24.3 (two come to her master, one
  accompany) carry it. For the nine steps inside the recording, the stretches in which she had him in sight were
  put together from the recording's `seen` and `left` records, and the step's ticks inside one or within 30 after
  it counted (`planner/experiments/outcomes/master_against_recording.py`):

  | Step | Ticks | Log: `seen` | Recording |
  |---|---|---|---|
  | take | 190 | 157 | 159 |
  | go to Field | 35 | 36 | 36 |
  | Work as | 2,000 | 927 | 933 |
  | store at the bunker | 214 | 40 | 41 |
  | store at the storage room | 206 | 100 | 101 |
  | go to the lookout | 291 | 28 | 27 |
  | look around | 60 | none | 0 |
  | stay | 1,000 | none | 0 |
  | come to her master | 310 | 218 | 219 |

  `nearest` is in no step above the nearest sighting the recording wrote down (the recording does not write every
  sighting, so it cannot be checked more closely than that).
- **Stage 1 marked both new harvests, and both were helped.** Three Work as lines now, all Farm at the Field for
  2 game hours in autumn: 24 of 24 crops ripe as she began gave 37 Wheat; 20 of 24 gave 21; 0 of 24 gave 3. In the
  last two the lead stood 2 and 3 blocks from her (seen for 1,350 and 927 of 2,000 ticks; of the 927 the recording
  has 694 in sight, the rest are the 30 ticks after each stretch). **Planner first read those two as her own
  yield, because the Wheat was about what the ripe crops would give, and was wrong:** the lead had put Bone Meal
  on the crops several times in each (the lead, 23:11). So all three lines have the lead's hand in them, and there
  is no line of her own yield yet. Two things to keep from it. The mark did what it is for: two lines marked, two
  helped. And a marked line that looks plausible is not thereby clean: marked lines stay apart until there are
  unmarked ones to set them against. What the mark cannot do is unchanged: it says he was there, not what he did;
  that is stage 2's.
- **Nothing can be said yet about what foretells the yield:** Bone Meal is in all three lines. The lead offered
  to leave her work alone when asked (23:11); asked for the next two or three harvests (standing by is fine, and
  useful: it gives marked lines without help).
- **A walk's difference from her pathfinder's ticks belongs to the route, and repeats.** 15 level walks at the
  base: -4 to +11 ticks, in two clumps. Field to bunker -3, -3, -4. Storage room to Field -2, -2, -2. Bunker to
  storage room +6, +6, +5. Home to storage room +5 to +11 (six walks from slightly different spots). Up to the
  lookout (56 to 65 blocks, 13 or 14 up) +71, +71, +69, which is 1.28 to 1.31 of the estimate; down to her master
  (14 down) +51, +49, +45, which is 1.17 to 1.20. The same route gives the same difference to a tick or two. If it
  holds, the walk model is her pathfinder's estimate plus what she has learned of that route, and for a route she
  has not walked, something for the height. 21 walks on about six routes.
- **The walk home after a put-away has no plan counted, 2 of 2 in play:** `plans` 0, no `tlm`, no `expected`,
  though she walked 35 of the 37 blocks. Core's scenario of the walk has a plan. Planner's guess of the 29th (the
  walk ends away from the target's block) does not fit. In play her master is in the world and in her sight on
  that walk; that is all that is seen to differ. Told to Core. **The lead's Mind trace of that walk (a screenshot,
  23:15) shows more:** its plan was made for the block one above the walk's target, the trace calls it "only a
  check" and not her errand's, and it ends "no way to the goal" after 36 blocks. So it is not counted, and would
  have been partial if it were. Sent to Core at 23:16; the cause in the code is Core's to find.
- **Her memory of containers was right in every case but one:** the bunker chest, where she believed 75 Wheat
  Seeds and found none. By the lines they are the 75 that turned up in the storage room: she saw 75 in the bunker
  chest on day 60 and none on day 61, and the storage room's chest gained exactly 75 in the same stretch. (The
  lead, 23:11: there are none in the bunker now. And at 23:14: she had reported seeds in her backpack and was asked
  to put them in the storage room. That is her own put-away, 134 seeds on day 60 and 54 on day 62, both in the
  log and both counted in what she believed there: 198, then 327. The 75 are over and above it, and not her
  doing; who moved them was not said.) If they were moved by hand, one act left two containers changed for her,
  found a day apart. It fits what the first lines showed: who else
  uses a container, not its age.

### The third test (2026-12-01, 10:25; 0.24.5), with a recording

Core's 0.24.4 and 0.24.5 came between (a plan made for a moved target is counted; her walks to a block are planned
in her pathfinder's own terms; `place` on a routine's look-around, stay and Wait until). The lead ran Harvest Time,
a put-away and the routine Lookout. 58 lines now (44 steps, 6 runs, 6 errands), nothing wrong, the 14 new ones read
by eye; the recording covers all of it.

- **Core's fixes show in play.** The walk home after the put-away has its plan (`plans` 1, `expected` 71, not
  partial). She counted as arrived after 15 of the 24 blocks and 45 ticks: `expected` is to the spot, her arrival
  at the edge of her home area. The reader takes the walk back apart for that reason. `place` is on the routine's
  look-around and stay. No walk of the eight is without a plan.
- **`master` against the second recording:** eleven steps, the largest difference 3 ticks.
- **Work as, the fourth line, is the first of her own yield:** 19 of 24 crops ripe as she began, 19 Wheat and 49
  seeds gained, her master 4 blocks off. The lead left the crops alone this time (the lead, 10:31). One Wheat for
  each crop that was ripe as she began, 2.6 seeds a crop after replanting, none of the five unripe crops ripening
  within the 2 game hours.
- **The recording says when the Wheat came, and the line cannot.** All 19 crops were cut in the first 193 ticks of
  the step, one every ten ticks, and nothing in the 1,800 after. In the Work as of the 30th, which began with no
  crop ripe and had the lead's Bone Meal, the three came at ticks 1763 to 1792. `worked` is 1,999 in both. So a
  Work as of 2 game hours is, on a field of this size, about ten times what the harvest takes, and how long it
  takes is not in the log. Asked of Core as a want: on `work_as`, the tick into the step at which her bag last
  gained something.
- **How the field grows back, from the four lines:** counted in game ticks from the end of one Work as to the
  beginning of the next (the day clock jumps when the lead sleeps; `t` does not): after 6,169 ticks 0 of 24 ripe,
  after 13,620 ticks 20, after 20,242 ticks 19. Bone Meal is in three of the four, and a crop is replanted when it
  is cut, so these are not clean; they say that a field cut a quarter of a day ago has nothing and one cut more
  than half a day ago has most. The run of day 62 went to a field with nothing ripe: with this known, that could
  have been said before she set out.
- **Walks by route, with the new ones** (actual minus expected, ticks): bunker to storage room +6, +6, +5, +5.
  Field to bunker -3, -3, -4. Storage room to Field -2, -2, -2, and -5 on 0.24.5, where she starts a block further
  along. Up to the lookout +71, +69, +71, +80 from four different starts (1.26 to 1.31 of the estimate). Down from
  it to her master +51, +49, +45 when he stood by the old home, and +11 when he stood elsewhere and was walking.
  So the climb costs about 70 to 80 ticks more than planned whatever the approach, and the way down is not a
  matter of height: it depends on where it ends. The home spot moved between the tests, and the walks from it to
  the storage room went from +5 to +11 (six) to -5 and -3 (two): another route.
- **For Core, from the recording:** her own harvest is heard as news (19 `wheat crops breaking` right by her,
  counted up in her recent events), as her chest and her door were. Told at 10:27.

### Said before the fourth test (2026-12-01, 10:32)

The lead is running Harvest Time again with the Work as cut from 2 game hours to half an hour, crops left alone.
Planner had proposed it as "the same yield in less time", which was badly put, and the lead said why: the yield is
what is ripe when she gets there, and at 10:31 that was three crops, by the lead's count. What the lines of the
second half of November say should happen, written down before the new lines are read:

- her Wheat gained equals the crops ripe as she begins (`crops.ripe`; the lead expects 3), give or take one that
  ripens in the half hour;
- every one of them is cut within about 10 ticks a crop from the start, so half an hour (500 ticks) is ample and
  `crops_end.ripe` is 0;
- seeds gained are about 2.6 for each Wheat (for 3 Wheat: 5 to 11);
- the walks of the run are within a few ticks of the same routes before (bunker to storage room +5 or +6).

If she gains less Wheat than was ripe, the time was too short or she did not reach a crop. If more, crops ripened
on the way or someone helped. Either is worth more than a hit.

### The fourth test, scored (2026-12-01, 10:36; 0.24.5, no recording)

The run with half an hour of Work as (routine version feb34901) is seven lines; 65 in all, nothing wrong. Against
what was said before:

| Said | The lines | |
|---|---|---|
| Wheat gained equals the crops ripe as she begins (3 by the lead's count) | `crops.ripe` 3, Wheat +3 | held |
| All cut in good time; `crops_end.ripe` is 0 | Wheat +3, so all three were cut; but `crops_end.ripe` is 1, with `age` 482 of the step's 500 ticks | missed as written |
| Seeds about 2.6 a Wheat, 5 to 11 | +8 | held |
| Walks within a few ticks of the same routes before | bunker to storage room +5 (before: +6, +6, +5, +5); Field to bunker -3 (-3, -3, -4, -4); storage room to Field -5 (-5) | held |

- **The miss is Planner's and says something:** `crops_end` is her memory of the field, and here she last looked
  18 ticks into the step, with two crops cut and one to go. She cut the third without looking again. The note
  already said that `crops_end` is a memory with an age; the prediction was written as if it were the field at
  the end. For any model: a `crops_end` with an age near the step's length is where the harvest stood when she
  last looked, and `gain` is what was cut. It also means her memory of the field after a harvest can be wrong by
  her own hand: she cut a crop and still remembers it ripe.
- **How long the cutting took is not in these lines** (no recording was running). The run as a whole took 1,091
  ticks where the three before took about 2,650, for all that was ripe.
- **`gain` holds what she picked up beside the task:** a Rotten Flesh. As the note says of `gain`.
- **Her memory of containers:** right in all five chests (376 seeds believed and found at the storage room).
- A rerun with the field more fully grown and a recording is the lead's plan; that is the stronger test of the
  timing.

### 0.24.6 and 0.24.7 (Core, 2026-12-01; read at 15:30), and what they change in the lines

No lines of play on them yet (65 lines, the last on 0.24.5; at 15:28 the instance had 0.24.6 in `mods`).

| Version | Change | In the lines |
|---|---|---|
| 0.24.6 | Her own harvest is not news to her; a block she changes, breaks, places, opens or closes herself is in her block memory as she left it | `crops_end` counts what she cut as cut, and its `age` is at most the time since her last cut |
| 0.24.6 | Planner's want | `gain_at` on `work_as`: `first` and `last`, the worked ticks at which her bag had more of something than at the look before (looked at every 20 worked ticks and at the end); absent when nothing grew. What her master puts in counts too (`bag_left` says so) |
| 0.24.7 | A jump up a block costs 9.5 ticks over walking (was 5); a half step down 1.6 | `expected` rises by about 4.5 ticks for each block climbed: the walk up to the lookout about 378 where it was 311. Flat routes do not change |

- **The climb is closed.** Core copied the lookout's hillside into the self-test and got 379 ticks against a plan
  of 310 where play had 391 against 311; after the change 377 against 378. So the +70 to +80 of the four climbs was
  the cost of jumps in her pathfinder, as the routes had suggested, and is now in `expected`.
- **`expected` depends on the version that wrote the line, and the line does not say which.** 0.24.5 changed where
  a walk to a block ends, 0.24.7 what a climb costs. A route's difference from `expected` is comparable only
  among lines of one version. For the 65 lines so far: 1 to 17 are of 0.24.2, 18 to 44 of 0.24.3, 45 to 65 of
  0.24.5. Asked of Core at 15:30 as a want: a line of its own when the mod's version differs from the last one
  written to the file.
- **`expected` holds a penalty for a fall that hurts** (40 ticks a point of damage, for drops past 3 blocks;
  Core's caveat): such a walk reads well under `expected`.
- **The way down to her master, from the two recordings** (her position every 20 ticks). Both walks end at full
  pace, so it is not the arrival. On 30 November (+45) the 14 blocks down took 180 ticks over 32 blocks of ground,
  with samples of 0.08 to 0.19 blocks a tick where it drops 2 to 3 blocks, and the start on top was slow. On 1
  December (+11) they took 160 ticks over 35 blocks. The two come down by different lines, their ends about 27
  blocks apart; the three walks to the old home spot agree (+51, +49, +45). Two recordings: it looks like the line
  down and its drops of more than one block. Told to Core, who had left it open.

### 0.24.8 and 0.24.9 (Core, 2026-12-01; read at 18:03)

No lines of play on them yet (65 lines; at 18:02 the instance still had 0.24.6 in `mods`).

| Version | Change | In the lines |
|---|---|---|
| 0.24.8 | Planner's want | a line of `kind` `version` (`mod`, `t`, `day`) before the first line a version writes to a file whose last version line names another, or that has none. Kept with no limit, as `def` lines are |
| 0.24.9 | Her search drops off an edge diagonally, so a line down a slope at an angle no longer zigzags with a turn at every drop | walks down such slopes get other plans and should land near `expected` |

- **The way down is closed too.** Core reproduced it on the copy of the lead's world (302 ticks against 264 planned
  to the old home spot; play had 305 to 310 against 256 to 265) and found the time on three stretches where the
  line mixed diagonal steps with drops: her search took diagonals only on the level and drops only straight, so it
  zigzagged, and the turns were not costed. With diagonal drops: 255 against 257. Which is what the two recordings
  had shown from her side: the hillside, where it drops 2 to 3 blocks within a sample.
- **The lead's file has no version line yet.** Its 65 lines are of 0.24.2 (1 to 17), 0.24.3 (18 to 44) and 0.24.5
  (45 to 65); the reader takes that as `--unmarked 1=0.24.2,18=0.24.3,45=0.24.5`. The first line under 0.24.8 or
  later will bring the file's first version line.
- **What to look for in the next lines of play** (written before there are any): the walk down from the lookout to
  the old home spot within a few ticks of `expected` where it was +45 to +51; the climb with `expected` near 378
  where it was 311, and `actual` near it; the level routes where they were (bunker to storage room +5 or +6);
  `gain_at` on the Work as with `last` at about ten ticks a crop; `crops_end` with nothing ripe and a small `age`.

### 0.25.0 and 0.25.1 (Core, 2026-12-01 and 02; read on 2026-12-02 at 10:40)

No lines of play on them yet (65 lines; at 10:39 the instance had 0.25.0 in `mods`, not 0.25.1). With 0.25.1,
step 12 phase 1 is complete on Core's side.

| Version | Change | In the lines |
|---|---|---|
| 0.25.0 | What she makes of her log (`outcomes/TrackRecord`): her track record in every message, a daily line at the end of her shift, a detail in a report when her way was the trouble or a run took over 1.5 times its usual | nothing: the format is unchanged, and what the block needs is summed in memory |
| 0.25.1 | Her master's word from the Mind tab (`mind/MindFeedback`): an outcome marked good or bad with a note, and Stop | a new line kind, `feedback`; and a stop ends the errand or run `stopped`, `by` `master`, `how` `mind_stop` |

A `feedback` line: `{"v":1,"id":"f-...","t","day","tod","kind":"feedback","what","on","verdict","note","by":"master"}`.

- `on` is the id of the errand, run or step line the word is about; `verdict` is `good`, `bad` or `stop`;
  `note` is her master's text and may be absent (for a stop it says what came next); `what` is the trace line
  that was marked, in words, and is not for parsing.
- An outcome can be marked more than once: the latest counts (Core's rule; the reader follows it).
- A stop writes the errand's or run's line first, the same tick, and then the mark that names it.
- **How old lines are dropped matters here** (`OutcomeFiles.prune`, read in the source): a mark is dropped by
  its own age, so later than the outcome it names, and at the file's old end it can name a line that is gone.
  A mark on a Work as step is dropped while the step is kept. Neither comes up before the file is 60 game days
  old; the reader reports the first with that as the likely reason, and no change is asked.
- **Read by eye in the self-test's lines (2026-12-02, 11:47).** Core's copy of a 0.25.1 run, server and client
  test: 12 files, 397 lines, every file beginning with its version line. Five `feedback` lines, as specified:
  two `bad` with a note (an errand that failed with `no_way`; an errand that was done, marked 262 ticks later)
  and three `stop` (two errands, one run as her task). Each `on` names a line of the same file; each stop's
  line comes right after the errand's or run's, the same tick, and that line reads `stopped`, `by` `master`,
  `how` `mind_stop`, with `why.key` `mind_stop` too. No line of play has one yet.
- **`master.seen` can be a tick or two over `ticks`** (the same lines: 18 of 16, 39 of 37, with her master in
  sight throughout). It counts the ticks she was looked at, both ends included, and `ticks` is end minus start.
  The reader allows two; as a share it is `seen` over `ticks`, at most 1. Told to Core, nothing asked.
- **For the planner:** a mark says whether an outcome was wanted, not what happened. The step models learn from
  a marked line as from any other (`planner/step-models.md`, "What the models do not cover yet"); marks are for
  choosing among plans. What her track record calls usual (the median of the earlier done ones of the same
  routine and version, at least five) is the same subject the models keep a run's time by.

### The first step models (2026-12-02)

Drafted from the lines so far, at the lead's word: `planner/step-models.md` (a walk, a container visit, a
harvest), with `experiments/outcomes/backtest_steps.py`, which says each step's ticks from the lines before it
and scores itself. On the 65 lines: half the steps within 2 ticks, nine in ten within 44, the worst 85; what
that is and is not worth is in the note. It adds rows to "what to look for in the next lines" (its last
section), written before there are any.

### The fifth test (2026-12-02, evening): the first lines of 0.25.1

Lines 66 to 85, game day 64, with a recording over all of it (8,583 ticks). The lead beforehand: hands off her
work in the field. A Harvest Time run (½ h), a put-away of the seeds, a Lookout run, five marks. The reader
finds none of the 85 lines wrong; the new ones were read by eye first.

| New in these lines | As it reads |
|---|---|
| The version line (0.24.8) | line 66, `mod` `0.25.1`, before the first line the version wrote: as specified |
| `gain_at` (0.24.6) | on the Work as: `first` 20, `last` 180, for 7 Wheat and 20 seeds |
| `crops_end` after her own cuts (0.24.6) | nothing ripe of 24 (right); `age` 430 of the step's 500 ticks |
| `feedback` (0.25.1), the first of play | five lines: two on steps of the run, two on the run itself (the later counts), one on the Lookout run; all `good`, one with a note; each `on` names a line above it |
| The climb in the estimate (0.24.7) | 401 estimated, 416 taken, over 96 blocks: +15, where the hillside was +69 to +80 |
| The way down (0.24.9) | 325 estimated, 321 taken: −4, where it was +45 to +51 |

- **`master` against the recording:** eleven steps inside it, the largest difference 2 ticks; no step's
  `nearest` above the recording's.
- **What was said beforehand, scored:** in `planner/step-models.md` ("Scored: lines 66 to 85"). Of the four
  things this note had said to look for: the walk down held; the level routes did not all stay where they were
  (bunker to storage room +16 where +5 or +6); `gain_at.last` is not at ten ticks a crop; `crops_end` has
  nothing ripe but no small `age`.
- **How two fields are to be read, corrected:** `gain_at.last` is when her bag last grew, which was about a
  hundred ticks after her last cut here (she stood still from the 88th tick; her memory of the field dates
  from the 70th). `crops_end.age` is the time since she last looked at or cut the crops; after her own cuts the
  count is right whatever the age.
- **The recording cannot time her cuts any more:** since 0.24.6 her own harvest is no news to her ears, so no
  `heard` record carries it. What she heard in the Work as were a sprinkler and butterflies.
- **Asked of Core as a want (23:32):** the count of crops at each growth stage in `crops` and `crops_end`
  (her memory has each crop's stage; the line has only how many are ripe). 7 were ripe 5,723 ticks after the
  harvest before and 3 after 13,563: the field is not of one age, and without the stages its growth cannot be
  learned from the lines.
- **Told to Core, nothing asked:** bunker to storage room 146 estimated and 162 taken where it was 152 and 157;
  the bunker's chests in 83 ticks where 96.

### 0.25.2 (Core, 2026-12-03; commit 28c0ba4; read at 00:22)

Built from the fifth test and Planner's reading of it. No line of play is on it yet (85 lines; 0.25.2 is in
`mods`).

| Change | In the lines |
|---|---|
| `stages` in `crops` and `crops_end` (Planner's want, the lead's go) | per crop by its block id, how many she remembers at each value of its `age` state, from 0 to its last: `"stages": {"minecraft:wheat": [0,2,0,5,0,0,0,7]}` |
| A mark is kept exactly as long as the line it names | nothing in a line; `OutcomeFiles.prune` keeps a `feedback` line while the line of its `on` stays, so a mark on a Work as step stays with the step |
| `master.seen` is at most the step's `ticks` | lines of 0.25.1 and older can be up to 2 over |

Also in it, not in the lines: `path stats` says whose walks were left to TLM's pathfinder and why; her journal's
wording for a mark.

- **How `stages` is read.** It is counted over the same areas of her block memory as `ripe` and `total`. For a
  field of one crop the array adds up to `total` and its last entry is `ripe`. A crop whose `age` is outside
  its range is left out, so the arrays can fall short of `total`, never go over (the reader checks). It is her
  memory, as old as `age` says, not the field.
- **What the reader does with it.** It prints the stages of each Work as, and for two Work as steps at the same
  place what the counts say between her look as she left and her look as she came back: how far the crops
  moved up on average, and whether any went back. Crops only grow, so the count at or above any stage can only
  rise; where it fell, someone cut, trampled or replanted in between. That makes it a sign of other hands at
  the field as well as a measure of growth.
- **The reader and the marks:** a mark no longer counts towards the oldest line that age could have dropped
  (one on a Work as step can now be older than everything else).
- **Read by eye (2026-12-03, 10:00):** in Core's copy of the self-test's lines of 0.25.2 (a farm of nine:
  `[0,0,0,0,0,0,0,9]` as she begins, `[9,0,0,0,0,0,0,0]` as she leaves) and in the lead's three harvests of the
  same morning ("The sixth test").
- **Said before any line has it (00:22):** for the Field, an array of 8 for wheat that adds up to 24, its last
  entry `ripe`. In `crops_end` after her own harvest: the last entry 0; the first entry that of `crops` plus
  the Wheat she gained (each cut crop replanted, remembered as she left it); the entries between as in `crops`,
  give or take a crop she saw move up while she cut. Between two harvests with the field left alone: no crop
  goes back.

### The sixth test (2026-12-03, morning): three harvests on 0.25.2

Lines 86 to 110, game day 65, with a recording over all of it. Three Harvest Time runs about 5,000 ticks
apart, a put-away, three marks (all good). The lead beforehand: hands off the field during and between. None
of the 110 lines is wrong. `stages` was read by eye first in the self-test's lines of 0.25.2 (Core's copy, 364
lines, none wrong) and then here.

| Harvest | `crops.stages` as she began | `crops_end.stages` as she left | Wheat, seeds | `gain_at` |
|---|---|---|---|---|
| first | `[3,2,2,3,2,4,1,7]` | `[10,2,2,3,2,4,1,0]` | 7, 18 | 20 to 80 |
| second | `[9,2,2,3,3,1,1,3]` | `[12,2,2,3,3,1,1,0]` | 3, 10 | 20 to 60 |
| third | `[9,3,2,2,6,0,1,1]` | `[10,3,2,2,6,0,1,0]` | 2, 5 | 20 to 180 |

- **What was said of `stages` beforehand held,** but for one entry: the arrays (8 long, adding up to 24, the
  last entry `ripe`), the last entry 0 after her harvest, the entries between unchanged, no crop going back
  between harvests. At the third harvest the first entry is 10 where "that of `crops` plus the Wheat gained"
  gives 11. Scored in `planner/step-models.md` ("Scored: lines 86 to 110").
- **How `crops` is to be read, corrected again:** her memory keeps one time for the whole field, so `age` is
  the time since she looked at or cut any crop of it, and `ripe` and `stages` can be out of date for single
  crops however small `age` is. The third harvest brought 2 Wheat with 1 ripe remembered; the reading there is
  that she cut a crop she still had as just planted. (Checked at 10:21 against her sight code, the save and the
  recording: every crop was in the centre of her view on each walk in, so that reading is weak; the second
  Wheat is unexplained. In `planner/step-models.md`.)
- **`gain_at.last`:** with the last cut in two of the three (80 for 7 crops, 60 for 3); 180 where a second
  crop was found late.
- **`master` against the recording:** seventeen steps, the largest difference 2 ticks (lines of 0.25.2: `seen`
  is now at most `ticks`).
- **Growth between harvests,** the first two intervals of about 5,150 ticks: +0.42 and +0.50 stages a crop;
  the crops one or two stages short of ripe moved up about a stage each, those below much less; none went from
  stage 4 to 5.
- **Told to Core:** the reading of the third harvest and the question it raises (a count of the crops she
  looked at on this visit would show it; not asked yet, one case). Withdrawn at 10:21, with the check above.

### 0.26.0 (Core, 2026-12-03; commit 1c2a43c; read at 18:51 and in the test world until 19:06)

Routines phase 3's first release, built from `planner/routines-phase3-spec.md`. What it adds to a line, all asked
for in that spec's section 8 or found in the test world's harvests; `v` stays 1.

| Field | On | Says |
|---|---|---|
| `caught` | a failed step of a routine | what took the failure: `"try"`, or the kind of the piece after it (`"if"`, `"while"`, `"wait_until"`). The line is held back until that is known. A failed step without it ended its run |
| `until` | a Work as step | `true` when the step had an until |
| `ended` | a Work as step with an until | `"until"` or `"hours"` |
| `passed` | a Work as step with an until | `true` when the until held as it was to begin: no ticks, nothing worked, no `crops` |
| `steps_hash` | a run | a hash of the steps alone, without layout, name or notes. `hash` is as it was, over the whole JSON |
| `hands` | a run | what her hands held as it began, when anything |

And two changes to what was there:
- **`gain` counts her hands** (her backpack's slots and both hands; before, the slots alone: it under-read once
  the slots were full, found on 2026-12-03 in the test world).
- **A step's `why.key` has keys where the runner wrote `routine` and a sentence:** `place_gone`, `carries_none`,
  `nothing_left`, `work_task_gone`, `work_cant`, `bad_step`; `bag_full` is split from `nothing_found`. **A run's
  why still says `routine` and a sentence** when a step's failure ended it (asked on 2026-12-03, 19:07).

Read in 13 runs of the test world's harvest scene (the reader knows the fields since; none wrong): 6 steps with
`caught` (3 by a Try, 3 by an If, all `nothing_found`), 48 Work as steps with an until (45 ended by it after 19 to
199 worked ticks, 3 passed, none by its hours), `hands` on six run lines of the run where her backpack filled, and
there the gain equal to the truth in 14 of 14. A value that cannot be worked out inside a Try leaves no step line
(no action began); the `else` that follows reads `bad_value`. Not in a line yet: what she remembered when a Work
as was passed (asked).

### 0.26.1 (Core, 2026-12-03; commit 930b76b; read and checked on 2026-12-04 at 00:13)

Three asks of Planner's after 0.26.0, all in lines:
- **A failed run's `why` is the failed step's own,** key and args, when a step's failure ended it (seen: three
  runs, `nothing_found` with the step's args). Otherwise `bad_value` or `limit`, each with a sentence as its one
  arg; `routine` and a sentence only where none applies.
- **A Work as that was passed carries `crops`,** `season`, `term` and `weather`, as a begun one does (seen: 24
  crops, none ripe, her look 20 ticks old).
- In the test world's truth: a `topup` line for each top-up of butterflies (`run`, `butterflies_before`,
  `butterflies_added`), with `-Ptwtopup=N`.

### 0.26.2 (Core, 2026-12-04; commit d7c7c61; read and checked at 10:25)

Item classes (`planner/routines-calls-and-classes-spec.md`, section 1). One change to a line, as asked there:
- **A step moved by class has one `kinds` entry for the class:** `item` is the class (`"#c:seeds"`), `asked`,
  `believed` and `age`, `found` (a Take) and `moved` are totals over its kinds, and **`got`** holds the real
  items and how many of each (`{"minecraft:wheat_seeds": 16}`). A run's `items` stay by real item.
- Seen in 35 steps of one run in the test world; `got` adds up to `moved` in each (the reader checks it).

### 0.26.3 (Core, 2026-12-04; commit 3263fa3; read and checked at 12:10)

Calls (`planner/routines-calls-and-classes-spec.md`, section 2). What it adds to a line, as asked in that spec's
section 5:

| Field | On | Says |
|---|---|---|
| `call` | a step inside a called routine | `{routine, steps_hash, line}`: the innermost called routine's name, the hash of its steps as called (with the names it was given filled in, so two calls with other names differ), and the step's line in it |
| `line` | a step | as before, and counted in the routine with its calls filled in |
| `steps_hash` | a run | of the routine as it ran, every call filled in |
| `expanded` | a `def` | the routine's JSON with every call filled in; each filled call carries its `steps` and a `called_hash`. The `def` also says that `steps_hash`. A called routine's change writes a new `def` |
| `why.key` | a run that could not begin | `routine_gone` (a called routine is not there), `bad_call` (a call no longer fits, or a round, or a routine that takes values run by itself), `limit` (too large filled in) |

Seen in the test world: 84 steps inside five called routines, the keys `routine_gone` and `bad_call` on runs
with no step, a failed step inside a call taken by a Try round the call (`caught: "try"`). A Return and a Stop
leave no line. Not in a line: the called routine's own hash, the same whoever calls (asked, if cheap).

### 0.26.4 (Core, 2026-12-04; commit cab9403; read and checked at 15:45)

| Field | On | Says |
|---|---|---|
| `call.hash` | a step inside a called routine | the called routine's own hash as saved (of its JSON as stored, as a run's `hash` is): the same whoever calls it and with what, and it changes with its notes and layout as a run's `hash` does |
| `called_routine_hash` | a filled call in a `def`'s `expanded` | the same hash, beside `called_hash` |

To count a called routine's steps across its callers: by `call.hash` for the routine exactly as saved, by
`call.steps_hash` for the same steps with the same names given, by `call.routine` and `call.line` loosely.

**A fault in 0.26.4 only (found 15:48, mended in 0.26.5, 72714bb, checked 16:54):** in 0.26.4 a run's
`steps_hash` was taken over the filled-in steps with `called_routine_hash` in them, so for a routine that calls
others it changed when a called routine's notes or layout changed, and it differed from 0.26.3's for the same
routines. From 0.26.5 on the field is left out: the hash is of what ran, the same as on 0.26.3, whatever the
called routines' notes and cells. Lines a 0.26.4 game wrote for a routine with calls keep the other hash; such
a run is grouped by the hash worked out again from its `def` line
(`planner/experiments/testworld/StepsHashAgain.java`, built against 0.26.5 or later). There are none in play. A
routine that calls nothing was never touched.

### 0.26.6 (Core, 2026-12-05; commit f2700e4; read and checked in the test world at 14:48)

Planner's asks of the same morning: the begin line (the simulator's design, section 11), her cuts, a lead step's
walk. Built as Core drafted it at 12:10; the draft was not answered before it was built.

| Field | On | Says |
|---|---|---|
| `kind` `begin` | a line of its own, `in` the run's or plain errand's id | what she believes as it begins: for a run on its first tick, its calls filled in, before any step; for an errand as it first ticks |
| `what`, `at`, `dim`, `place` | begin | the routine's name or the errand's kind; where she stands; the household place within 6 blocks, if any |
| `bag`, `hands`, `free` | begin | by item id; her bag's empty slots |
| `hp`, `food`, `favorability`, `master_near`, `hostiles`, `raining` | begin | as the sensors give them then (`favorability` is the level, `food` the food she carries) |
| `weather`, `season`, `term` | begin | as a Work as line writes them |
| `places.<name>` | begin | one for each place the routine or errand names: `exists`; then `at`, `dim`, `known`, `looked_age`, `in`, `room`, `crops`, `boxes`, `boxes_more` |
| `places.<name>.known` | | the containers she remembers within the place's reach. What she remembers, not what is there: a double chest is remembered under the half she opened |
| `places.<name>.looked_age` | | ticks since her oldest look into one of them; absent when she remembers none |
| `places.<name>.in`, `.room` | | by item id, for the items named: as `in_containers` and `room_at`. `room` has no entry for an item class |
| `places.<name>.crops` | | as a Work as line's (`ripe`, `total`, `age`, `stages`), for the crops within Work as's reach of the place. Two places near one field both carry it |
| `places.<name>.boxes` | | each container she remembers there, nearest the place first, at most 16: `at`, `age`, `free`, `items` (the named ones) |
| `names`, `names_more` | begin | each item name or class as written, to the ids it means now (at most 32, then a count) |
| `tasks` | begin | each Work as task as written, to TLM's id |
| `cuts`, `cuts_by` | a Work as step | the crops she cut, counted at TLM's harvest call (her own only); by the crop's block id. On every Work as that was not passed over |
| `until_looks` | a Work as step with an until | how often the until held and she looked around before it was read again; the looks' ticks are in `worked` |
| `walk.waited` | a `lead` step | the ticks she stood waiting for her master; they are in `actual` too |

**A change of behaviour with it (the lead's decision, 12:09):** a Work as's until that reads her eyes (`ripe_at`,
`crops_at`, `crops_seen_ago`, `hostiles_in_sight`) is looked over before it ends the step: four quarter turns, 60
ticks, then it is read again. The reader checks: a begin line before every step of its run, once; every run that
began under 0.26.6 has one; `known` is the boxes listed and counted; `looked_age` is the oldest box's; `in` is
what the boxes hold; `cuts_by` adds up to `cuts`.

**Checked** on 16 runs of three folders: 0 lines wrong. `cuts` is her Wheat gained in 16 of 16 works. The
scoring of what was expected is in `planner/step-models.md`.

### A first reading, and what it is worth

On the 59 walks to a place that arrived on a plan that reached (never set aside), her pathfinder's ticks are off by
**a constant, not a ratio**: actual minus expected is -4 ticks at the quarter, the median and the three quarters,
and the median is -4 in each of the three distance bands (the least is -15, the most +37). The ratios by distance
(0.78 under 16 blocks, 0.93 from 16 to 48, 0.97 from 48) are that constant and little more. She counts as arrived
2.5 blocks before the target, which is where the ticks go.

This is a flat test world with scripted walks: it says how the two numbers relate when nothing is in the way, and
that the reader should look at the difference as well as the ratio. It is not a statistic of play, and none is
fixed from it.

## 0.26.7 (Core, 2026-12-05; commit 1918695; seen in play and read in the test world on 2026-12-07)

| Where | Field | What it is |
|---|---|---|
| begin line | `master` | `at`, `age` (ticks since she last saw or heard him), `by` (`sight` or `ear`); absent if she has no track of him. In play: sight in 9 of 9, 1 to 81 ticks old |
| begin line, Work as line | `crops.bounds`, `crops_end.bounds` | `[x1, y1, z1, x2, y2, z2]`, the box of the crops counted. Two places near one field carry the same box, which says they are one field |
| begin line | `known`, `in`, `room` at a place | A double chest counts when either half is in the place's reach (the Field's `known` is 1 in play) |
| Work as line | `nudged`, `nudge_saved` | How often her farm task was set to search at once because she knew of a ripe crop, and the ticks of TLM's wait that were left, summed. In play: 1 and 30 on one work |
| Work as line with an until | `until_looks`, `until_glanced` | The times the until held and she checked (at 0 ticks now; the 60-tick look of 0.26.6 is gone), and the glances that took. Not yet seen |

The reader checks them (the box's low corner first; `nudge_saved` with `nudged`; `until_glanced` only with
`until_looks`). In the test world: `until_looks` 1 or 2 and `until_glanced` 0 to 2 on works with an until, `nudged`
up to 3. Her mode, asked of Core on 2026-12-07, is in 0.26.9 (below).

## 0.26.8 and 0.26.9 (Core, 2026-12-07; commits 4f6bf5a and 061f6b4; read in the test world at 13:53)

| Where | Field | What it is |
|---|---|---|
| an action's line | `path.set_back` | 0.26.8. When above 0: the times she lost ground she had made on a walk to a fixed spot (within 1.5 blocks of a spot she passed 30 or more ticks before, while 2 or more blocks farther from the goal than the nearest she had been since). At the third in one errand she reports it (`walk_set_back`). Not seen in the test world |
| begin line | `mode` | 0.26.9, asked by Planner. `home` or `follow`, TLM's home mode as her master set it, as the run or errand begins. A Work as's own home mode does not count |
| run line, errand line | `mode` | 0.26.9. The same at the run's or errand's end; on a run line right after `as`. Differs from the begin line's when her master switched it during the run |

Beside the lines: since 0.26.8 a run as her task does not start while she follows, and one paused by the
switch picks up when she stays home; Run once still runs. So `follow` should turn up mostly on Run once runs
and plain errands.

## Examples

A routine's `take`:

```json
{"v":1,"id":"s-0412","in":"r-0409","t":1873412,"day":47,"tod":3120,"kind":"step","what":"Take 16 Wheat Seeds from storage room","op":"take","line":2,"place":"storage room","dim":"minecraft:overworld","at":[30,64,-12],"outcome":"done","ticks":112,"paused":0,"path":{"plans":3,"longest":22,"walked":24,"circling":0},"walk":{"dist":19,"expected":61,"partial":false,"actual":70,"short":0,"from":"Field","from_at":[30,64,-12],"to_at":[45,66,18]},"kinds":[{"item":"minecraft:wheat_seeds","asked":16,"believed":56,"age":5200,"found":56,"moved":16}],"opened":1,"known":4,"boxes":[{"at":[46,66,17],"age":5200,"kinds":3,"same":3}],"items":{"taken":{"minecraft:wheat_seeds":16}}}
```

A `work_as`:

```json
{"v":1,"id":"s-0413","in":"r-0409","t":1875640,"day":47,"tod":5348,"kind":"step","what":"Work as Farm for 2 hours","op":"work_as","line":4,"place":"Field","dim":"minecraft:overworld","at":[30,64,-12],"outcome":"done","ticks":2140,"paused":140,"task":"touhou_little_maid:farm","asked":2000,"worked":2000,"gain":{"minecraft:wheat":8,"minecraft:wheat_seeds":3},"bag_left":false,"crops":{"ripe":9,"total":30,"age":260},"crops_end":{"ripe":0,"total":30,"age":40},"season":"summer","term":"GRAIN_BUDS","weather":"clear"}
```

A `look_in` where one chest had changed:

```json
{"v":1,"id":"s-0431","in":"e-0430","t":1880020,"day":47,"tod":9728,"kind":"step","what":"Look in storage room","op":"look_in","place":"storage room","dim":"minecraft:overworld","at":[44,65,4],"outcome":"done","ticks":260,"paused":0,"walk":{"dist":14,"expected":44,"partial":false,"actual":47,"short":0,"to_at":[45,66,18]},"opened":4,"known":4,"boxes":[{"at":[44,66,17],"age":6608,"kinds":5,"same":5},{"at":[46,66,17],"age":6608,"kinds":3,"same":2,"diff":[{"item":"minecraft:wheat_seeds","believed":40,"found":64}]},{"at":[44,66,18],"age":41200,"kinds":2,"same":2},{"at":[46,66,18]}]}
```

A run:

```json
{"v":1,"id":"r-0409","t":1877900,"day":47,"tod":7608,"kind":"run","what":"Harvest (a3f9)","routine":"Harvest","hash":"a3f9","as":"task","place":"Field","outcome":"done","ticks":4720,"paused":140,"actions":5,"bag":{"minecraft:bread":4},"hp":[40,40],"items":{"taken":{"minecraft:wheat_seeds":16},"stored":{"minecraft:wheat":8,"minecraft:wheat_seeds":11}}}
```

The ids, hashes and numbers are made up; only the shapes are meant.

## What was looked at in the source

- `routine/Spec.java`: the step kinds (`STEPS`) and sensors, for `op` and `season`.
- `world/Errand.java`: the step types, `Errand.kind`, `started` and `stepStarted`, `taken` (by id), `stored` and
  `given` (words), `actionTaken` and `actionStored` (by id), `bestDistance`, and `next`, where every step ends.
- `world/Errands.java`: `Outcome`, `Why(key, args)`, `done`, `fail`, `stop`, `cancel`, `end`, `walkTo`.
- `world/ContainerSteps.java` and `ContainerMemory.java`: a container's memory is `Seen(dim, pos, time, slots,
  free, kinds)`, written after the items are moved; `freeAt`; `Containers.at` for the containers of a place.
- `routines/Runner.java` and `WorkAs.java`: `actionEnded`, `finished`, `stopTask`, `suspend`, the `Run`'s state;
  a Work as step ends at `until` and puts her task back.
- `path/Planner.java` and `BrainPath.java`: `Plan(steps, reached, expanded, nanos, cost, why)`, `partial()`, the
  expected ticks of each step of a path.
- `senses/BlockMemory.java`: an area's `count()` and `ripeness()`.
- The roadmap's "Learning from experience" tab as exported on 2026-11-26 (the fields, the hooks, the sizes).
