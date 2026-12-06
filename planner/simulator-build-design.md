# The simulator (Design A): build design, slice 1

Planner, 2026-12-04, 23:00. A draft for the lead's review. Nothing in it is built. The lead's go to start the
simulator now, without waiting for game data, was given on 2026-12-04 at 22:56; the order of the two slices and the
gate before the game are in `PLANNER.md` ("Where it sits in the roadmap").

Read against the code at 0.26.5 (48d4964): `routine/Interp`, `routine/Calls`, `routines/Runner`,
`routines/GameWorld`, `outcomes/Outcomes`, and the test world's files.

**The names "Design A" and "Design B"** are the research report's
(`planner/research-2026-11-26-local-planning-layer.md`, "Three designs at different ambition levels").

- **A is this simulator.** A routine that her LLM or the lead wrote is played out before it runs.
- **B is the planner, built on A.** A goal in a formal shape; a planner that works the steps out from what she
  believes; fixed rules that turn the plan into a routine; a plain answer when there is no plan. It is written
  down as a brief in `PLANNER.md` ("Design B in brief", brought up to date on 2026-12-05) and at length in the
  report. It has no build design. It gets one when its time comes: after Idle v1 and hunger, as the fifth phase
  of Core's initiative design.
- **C,** searching the routine language itself for a routine, is not planned.

## 1. What it is

The simulator plays a routine out in her head before she runs it. It starts from what she believes, runs the
routine's own interpreter, and says what is likely to happen: whether the run ends well, how long it takes, what
is moved, and where it would fail and why. Many tries with different luck give chances and ranges, not one story.

**Slice 1 is the simulator on a desk.** It runs outside the game, on files: a routine, what she believed as a run
began, and her outcome log. Its answers are scored against what then happened in the test world, and later in
play. Nothing a player sees changes.

**Slice 2 puts it into the game,** with Core, after the play data and only if slice 1 holds: her beliefs read from
her memory, the verdict in `routine_draft`'s answer and in the Mind tab. It is sketched in section 13 and not
designed here.

**What slice 1 has to show** is the subproject's kill criterion for a simulator: predicted length off by no more
than 50% in the middle, and a Brier score for "the run ends well" of no more than 0.15, once the numbers behind
them have 50 samples or more.

## 2. What it stands on

Everything the simulator needs from the mod is pure Java already, with no game classes:

| Piece of the mod | What it gives the simulator |
|---|---|
| `Calls.fill(root, routines)` | The routine with every call filled in, or `routine_gone`, `bad_call`, `limit` |
| `Interp.next(program, state, env)` | The next thing the run wants: an action, a report, a place step, a step passed over, done, or failed |
| `Interp.Env` | The sensors as one interface: 17 questions, the six belief sensors among them |
| `Interp.actionEnded(state, worked, why, key)` | How an action's result goes back in, with the failure key that Try and `last_step_why` read |
| `Runner.tick` and `Runner.build` | The model for the loop: which errand steps an action becomes, what fails before it starts, the 20-tick checks of Wait until and of Work as's until, `max(20, round(hours x 1000))` for a timed step |
| The outcome log | The numbers (how long, how often, how wrong her memory was) and the shape of a line |
| The test world | Her lines with the truth beside them, as many runs as wanted |

So the interpreter is not copied or restated. The simulator supplies two things: an `Env` that answers from a
belief state, and what happens when an action is carried out.

## 3. The pieces

| Piece | What it is | Written by hand? |
|---|---|---|
| `Beliefs` | What she believes as the run begins: where she is, her bag, and for each place the routine names her memory of its containers and crops | No: read from a line (slice 1) or from her memory (slice 2) |
| `SimEnv` | `Interp.Env` over the beliefs as they stand at the simulated tick | Yes; it restates our own sensors |
| `SimRun` | The loop of `Runner.tick`, pure: fill the calls, ask the interpreter, carry out, report back, until done or failed | Yes; it restates our own runner |
| A step model per action kind | What carrying out one action does: how long, what changes, how it can fail | The structure yes; every number no |
| `Record` | The learned numbers with the evidence behind them, built by reading her outcome log | No: learned |
| The world as it may be | One guess per try at what is really there, drawn from her beliefs and from how her beliefs have gone wrong before | No: drawn |
| Imagined lines | A try's steps and its end, in the outcome log's own shape, marked as imagined | The shape is the log's |
| `Verdict` | The tries summed up: chance of ending well, length, what is moved, where it fails, and which numbers stand on little | Yes; it is arithmetic |
| `Score` | Verdicts set against what happened | Yes; it is arithmetic |

One try is one seed. The same routine, beliefs, record and seed give the same try, so a result can be run again
and looked into.

## 4. One try, step by step

1. Fill the calls in. A failure here is the try's end, with its key, as in the game.
2. Draw the world as it may be: for each container and field she has a memory of, what is really there now
   (section 7).
3. Ask the interpreter for the next thing.
   - A report or a note takes no time. A place step changes the places she knows.
   - A step passed over is written down and the loop goes on.
   - An action goes to its step model. The model says how many ticks pass, what she now carries, where she
     now stands, what she now believes (a Take is also a look), and whether it worked. If not, with which key.
   - The result goes back with `actionEnded`, so a Try or a `last_step_why` after it behaves as in the game.
4. Time moves by the action's ticks plus what our runner spends between actions (learned from her log). The
   hour of the day moves with it; a Wait until is asked again every 20 ticks, as in the game.
5. Done or failed ends the try. The language is total, so every try ends within 256 actions.

## 5. The belief state

| Part | Holds | In slice 1 it comes from |
|---|---|---|
| Her | Where she stands and the place she is at, her bag by item with her hands, free slots, health, food, favorability | The begin line (section 11) |
| The moment | Tick, hour of the day, day, season, term, weather as she perceives it, her master near or not, hostiles in sight | The begin line |
| Each place the routine names | Whether the household has it, where it is, containers she remembers, how long since she looked, and for each item the routine names how many she believes are there and how many more would fit | The begin line |
| Each such place with crops | Her count by growth stage, ripe and total, and its age, as a Work as line writes `crops` | The begin line |
| Names | What each item name or class in the routine means in the game's ids, and her tasks by name | The begin line |
| The household's routines | For filling calls in | The `def` line's `expanded`, or the files |

Slice 1 holds some of this still while a try runs: weather, season, her master's whereabouts, hostiles. A
verdict says so when the routine reads one of them, and counts it as a reason for doubt.

## 6. The step models

Each model restates what our executor does for that step. What the world does (how a field grows, what a task
yields) is never a formula of ours: it is a number in the record, or drawn.

| Step | Ticks | What changes | Can fail with | The numbers come from |
|---|---|---|---|---|
| go_to | The walk | Where she stands | `no_way`, `too_long`, `other_dim`, `place_gone` | Walks on record by route; a route never walked from walks of like distance |
| take | The walk, then each container she opens | Her bag, the containers, her memory of them | `nothing_found`, `bag_full`, `no_containers`, the walk's keys | Ticks a container by place; how many she opens from her memory's order (those she believes hold it first, nearest first); what is found from the world as it may be |
| store | The walk, then each container | Her bag, the containers, her memory | `no_room`, `carries_none` (before it starts), the walk's keys | As take; room from the world as it may be |
| look_in | The walk, then every container there | Her memory of the place | `no_containers`, the walk's keys | As take |
| look_around | The look | Her memory of what is in sight | none | Its length on record; what it refreshes: the place she stands at (slice 1) |
| stay | `max(20, round(hours x 1000))` | Nothing | none | The runner's own rule |
| wait_until | Until the condition holds, asked every 20 ticks, at most the hours | Nothing | none | The condition on `SimEnv` as time moves |
| work_as | The hours, or less when until holds or was held at the start | Her bag, the field, her memory of it | `work_task_gone`, `work_cant`, `work_off` | Gain by item and length from Work as lines of that task and place, with what she believed as it began and the time worked |
| come_to_master, hand_over | The walk to where she believes he is | Where she stands, her bag | `master_gone`, `no_way_master`, `master_not_near`, `nothing_left` | Few lines so far: modelled coarsely and marked thin |
| mark and forget place | None | The places she knows | none | The runner's own rule |

**Where a model would slip out of what may be written by hand** (`PLANNER.md`, "What may be written by hand"),
and the rule that keeps it in:

- A formula for a crop growing. The field's change between her looks is counted from her own lines: her count by
  stage as one harvest ends, her count as the next begins, the ticks between, the term.
- A table from task to item. The gain is what Work as lines of that task at that place gained.
- A list of what is a seed or a food. Names come resolved in the begin line, as the game resolved them.
- A special case for one kind of container. One plain inventory; what the real ones do differently shows as the
  difference between what she believed and what she found, which the record counts.

## 7. What she believes and what is there

The sensors answer from what she believes. What an action finds is what is there. They differ, and that
difference is the main thing the simulator has to be honest about.

Each try draws what is there from her belief and from her record of being wrong:

- **A container's count.** She believes n, seen some time ago. The record says how often a belief of that age
  at that place was wrong when she next looked (`believed` against `found` on Take lines) and by how much. Each
  try draws: unchanged, or changed by a drawn amount.
- **A field.** She believes a count by stage, seen some time ago. The record says how fast each stage moved on
  at that place in that term, and how often a crop turned ripe outright. Each try draws the field forward to
  now, and goes on drawing while she works.
- **Room in a container.** As a count, from `free_believed` against `free` on Store lines.

A look sets her belief to what the try drew. So a routine that looks before it takes is worth more in the
verdict than one that does not, by exactly as much as her memory tends to be wrong.

**Her sight on the way (found in M1, 2026-12-05).** Her memory of a field is not only what she saw when the run
began: she sees a place's crops as she arrives there and while she waits or works there. A try that left that
out believed the field unripe on arriving and passed its work over, where she had watched two crops ripen. So a
try refreshes her belief of a place's crops on arriving, at each check of a wait and every 10 ticks of work. How
true that is of her sight (how far from the field, through what) is for M2 to check, against `crops.age` as
Work as begins.

Where her record of being wrong is short, the draw is wide and the verdict says so. In the test world nobody
else touches the chests, so that part will come out near "always right" there and has to be read with that in
mind; in play the lead's own use of a chest made her memory wrong twice.

## 8. The record

The record is rebuilt from her outcome log by reading it from the start. It keeps nothing the lines do not hold,
so two readings of one file give one record.

| Quantity | Read from | Kept by, narrowest first |
|---|---|---|
| A walk's ticks | `walk.actual` | The route (from place, to place); the distance; any walk |
| A walk failing | A walking step's outcome and key | The route; any walk |
| Ticks a container | A container step's ticks less its walk, with `opened` | The place and how many opened; any container |
| Between actions | The gap from one step's end to the next step's start | The kind of step; any |
| A belief gone wrong | `believed` against `found`, with its age | The place and item; the place; any |
| A field moving on | `crops_end` of one Work as, `crops` of the next, the ticks, the term | The place and term; the place; any |
| A Work as's gain and length | `gain`, `worked`, `crops` as it began, `until`, `ended` | The task, place and term; the task and place; the task |
| A look around's length | The step's ticks | Any |

**How levels are mixed.** Each level gives a prediction. A level's weight is how well it has predicted this
context's own past values, each before it was seen. A level with nothing of its own predicts what the level above
it predicts. This is the post-mortem's "counts at several levels mixed by their record" and takes the place of a
fixed "about 10 samples". Counts of yes and no start from the Krichevsky-Trofimov half each. The worked example
is `planner/experiments/nal/mixture_example.py`.

**Thin.** A number is marked thin when most of its weight sits on a level wider than its own: the verdict then
rests on the general case. The mark goes into the verdict with the number.

**Lines from different versions.** Some fields changed meaning with a release (`walk.expected` did, twice). The
record reads the `version` lines and takes a field only from the versions where it means the same.

**As built (M2, 2026-12-05).** Three learners in `planner/sim/`: `Mix` for values (a walk's ticks, the time at
containers, between steps, a look around, work's pacing, a walk failing), `Rate` for events over ticks watched (the
field, a container changed by someone else), `PerUnit` for a cut's gain. What changed against the table above:

- **A walk has five levels:** the route's ticks as last time, under this version of the mod and under any; her
  pace on the route; to the place from anywhere; over all her walks. Three more take the pathfinder's estimate
  when a question comes with one (in slice 2 it will), kept by version.
- **The mod's version is a level of its own** for walks and containers, the narrowest. A level by version starts
  empty at each release and leans on the one above until it has values.
- **A cut's gain needs her cuts, and a line does not say them.** The estimate from her counts by stage is right
  for works that end by `until` and short by a quarter for works of a fixed length. Asked of Core.
- **A line's first gain is a look at her bag every 20 worked ticks,** so the time to the first cut is drawn up to
  20 ticks earlier.
- **A walk's failing starts from half a failure,** so with four walks seen a walk fails one time in ten. In a
  short log that fails tries that her real runs do not; it fades with the log's length.

**As built (M3, 2026-12-05).** For 0.26.6 the record also learns: whether a place she remembers nothing of has
containers; whether a Take finds an item she did not believe was there (by the item's id), and under which id a
class was got; crops turning ripe outright, apart from a stage at a time, with the weight between the two ways
of growing set by which has said her counts better; and that rate while she works apart from while she is
away. Her cuts come from the line's `cuts`. Scores and what is left out: `planner/step-models.md`, "The
simulator, M3", and `planner/sim/README.md`.

## 9. What comes out

**Imagined lines.** Each try writes its steps and its end in the outcome log's shape (`kind` step and run, `op`,
`line`, `call`, `ticks`, `kinds`, `outcome`, `why`), with `imagined` and the try's seed. The reader checks their
shape as it checks hers. They go to a file of their own and never into her outcome log: only the executor
writes that.

**The verdict,** over 200 tries by default:

| Field | Says |
|---|---|
| `done` | In how many of the tries the run ended well |
| `ticks` | Its length: the middle, and the range that holds 8 tries in 10 |
| `moved` | By item and place: the middle and the range |
| `fails` | Where it fails: the routine's line (and the called routine's), the key, in how many tries |
| `thin` | The numbers that stand on little, each with what it stood on |
| `held` | What was held still that the routine reads (weather, her master, hostiles) |

In words, as her language model or the Mind tab would later get it:

> Harvest Time: ends well in 19 of 20. About 11 minutes (9 to 14). Leaves 18 to 26 Wheat in the bunker. When it
> fails, it is the Take at line 3, nothing found: she last looked into that chest three days ago. Thin: the walk
> from the Field to the bunker (2 on record).

## 10. How it is scored

**The rule against peeking.** A run's verdict is made from its begin line and from a record built only from
lines before that begin. The scoring walks forward through a file run by run.

| Measure | Of what | Kill line |
|---|---|---|
| Length | The verdict's middle against the run's `ticks`, as a share of the run's | Off by more than 50% in the middle |
| Ending well | Brier score of `done` against the run's outcome | Above 0.15 |
| Ranges | How many runs fall inside the 8-in-10 range | None agreed; it should be near 8 in 10 |
| Where it fails | The failing line and key against the verdict's `fails` | None agreed |
| What is moved | By item, inside the range or not, and by how much | None agreed |
| By step | Each step's ticks and outcome against its model | None agreed; this is the conformance check |

**Three sets of runs, kept apart in every report:**

1. The test-world folders read so far (about thirty). The models' shape is chosen knowing them, so their score
   says only that the code works.
2. New test-world runs: other seeds, other terms of the year, and routines of Planner's that use the step kinds
   the harvest does not (look_in, look_around, wait_until, stay, mark and forget place) and that fail some of the
   time, so that the Brier score has both outcomes to judge.
3. The stretch of play on 0.26.x. This is the score that counts, and the reason the begin line (section 11)
   should be in the game before that stretch.

Before each scoring the numbers expected are written down with a time, as for every reading so far.

Not covered until play: come_to_master and hand_over (the test world has no master beside her), and a chest
somebody else uses.

## 11. Where the code lives, and what is asked of Core

**The code,** for slice 1: `planner/sim/`, with its sources under `planner/sim/src/local/maidbrain/sim/`, pure
Java 21, using only the mod's `routine` package and Gson. A small script compiles it against the mod's built
classes, as `StepsHashAgain.java` is compiled. It is not in `src`, so it touches neither the mod's build nor the
jar. When slice 2 starts, the folder moves to `src/main/java/local/maidbrain/sim/` unchanged: the package name is
already right.

**One ask of Core: a begin line.** As a run begins, with its calls filled in and before its first step, one line
in the outcome log, `kind` `begin`, `in` the run's id. It is the belief state of section 5 as her memory has it
at that tick. Slice 2 needs the same reading in memory, so the work is not thrown away.

| Field | Holds | |
|---|---|---|
| `at`, `place` | Where she stands; the household place she is at, as a step's `walk.from` | needed |
| `bag`, `hands`, `free` | By item id, as the run line writes them; free slots | needed |
| `tod`, `day`, `season`, `term`, `weather` | As a Work as line writes them | needed |
| `hp`, `food`, `favorability`, `master_near`, `hostiles` | The other sensors' values | wanted |
| `places` | One entry for each place the filled-in routine names | needed |
| `places.<name>.exists`, `.at`, `.dim` | As `place_exists`; where it is | needed |
| `places.<name>.known`, `.looked_in_ago` | As the sensors of those names | needed. M1 showed why: a place has every container within its reach, so the Field had the storage room's east chest, and a Store there worked where a try with no container at the Field failed |
| `places.<name>.in`, `.room` | By item id, for the items the routine names: as `in_containers` and `room_at` | needed |
| `places.<name>.crops` | As a Work as line's `crops`, when she remembers crops there | needed |
| `places.<name>.boxes` | Each container she remembers there: `at`, `age`, and by named item id how many | wanted: it decides how many she opens |
| `names` | Each item name and class in the routine, to the ids it means now; her tasks by name | needed |

The fields are Core's to shape, as the outcome log's were. Only routines get the line; plain errands can wait.

**Why it has a date.** A run of play without it can be scored only by guessing what she believed. It should be in
the game before the stretch of play that is to test the simulator.

## 12. The order of work

| | Done when | Checked by |
|---|---|---|
| M0 | This design is agreed, and the begin line is in a release | The lead; a first begin line read by eye |
| M1 It runs. **Done 2026-12-05** (`planner/sim/`) | `SimRun`, `SimEnv`, `Beliefs` and every step model exist with stand-in numbers; Harvest Time and the routine with calls run to their end | Given the truth as her beliefs, a try takes the steps her real run took, in order; its lines pass the reader. **Was:** the steps the same in 260 of 272 runs of 32 folders, the 12 others for a container the truth file does not list; the lines pass |
| M2 It learns. **Done 2026-12-05** | The record is built from her lines, levels mixed by their record | The record's numbers against draft 1 of the step models on the lines of play; this is draft 2. **Was:** a step's ticks within 2.7 for half and 32 for nine in ten, where draft 1, told the pathfinder's estimate, had 1.0 and 19; in the test world, tries with learned numbers within 10% of a run's length in 181 of 208 runs |
| M3 It is scored. **The test-world part done 2026-12-05** (sets 1 and 2 of section 10, set 2 in part). **Set 3, play: a first day scored 2026-12-07** (seven runs on 0.26.7, `planner/sim/play.py`); more is to come | `Score` over the three sets of section 10 (`planner/sim/m3.py`) | The kill lines; the ranges; a table by step kind |
| M4 The verdict | The verdict in words and as JSON | Read by the lead; then the decision on slice 2 |

## 13. Slice 2, in brief

Not designed here. Its parts: her beliefs read from her memory as a snapshot that does not change under the
simulator; walks never walked asked of her own pathfinder; the tries run off the server thread; the verdict in
`routine_draft`'s and `routine_run`'s answers and in the Mind tab as imagined, never in the outcome log; a
setting to switch it off. With Core, after the play data, and only if slice 1 holds.

## 14. What it will not do

- Foresee what others do. A chest someone else uses is a wide draw until stages 2 and 3 of "What others do
  around her" give her a memory of it.
- Know a field's yield beyond her own lines. One field, one crop, a few terms so far.
- Judge a goal. It says what a routine does. Whether that is what was wanted is Design B's to say: it sets a
  goal's condition against what the routine leaves. (A routine's `achieves` note is words so far.)
- Weigh a routine against another. Also Design B, in its judging order: no permission broken, the goal's
  chance, the cost, the size.

## 15. For the lead

Two decisions, **both made by the lead on 2026-12-05 at 10:45:**

1. **The begin line before the stretch of play** (Core, as 0.26.6)? Recommended: yes. The lead: "Yes, I agree,
   let's do it as 0.26.6". Asked of Core at 10:47.
2. **The code outside `src` for slice 1?** Recommended: yes. The lead: "it can live outside `src`, it makes sense
   for game-independent code like this".

Chosen by Planner unless told otherwise: 200 tries a verdict; ranges that hold 8 in 10; chances said as counts
("19 of 20"); the levels of section 8.

## 16. Meshing with her own initiative (2026-12-05, 10:26)

Core's design pass, "Her own initiative: plan and technical overview" (2026-12-04, nothing built), read at the
lead's request against this design. The lead is going over both; nothing here is decided. Sections 1 to 15 are
left as they were, so that what he is reading does not move; where this section changes them, it says so.

**In short: the two fit.** Both keep the deciding in pure code that the game hands a snapshot, both act through
ordinary errands, and both use the outcome log as the record. They meet in three places: the outcome log's lines,
a few rules both sides should run as one piece of code, and the order of the phases.

### 16.1 What fits as it is

| In Core's design | Why it fits |
|---|---|
| `Initiative.choose(State)` is pure, ties broken by a seeded draw | The simulator can call it as it calls `Interp`; replaying a logged choice is a conformance check |
| Her choice becomes an ordinary errand with an `author` | Plain errands have run and step lines already, so her outings teach the record as routines do |
| The ladder is code, checked as an errand is submitted and as each step starts | Design B's "permissions as a hard limit" is that same check |
| A stop is recorded with its kind, place and time of day | The roadmap's sign that her own initiative works, "fewer stops and corrections" over days, can be counted from phase 1; a stop on a routine the planner made is feedback on it too |
| No language-model call to decide | A verdict can later be one more feature of an option, with `choose` unchanged |

(Corrected on 2026-12-05, 11:57. The stop's row said "Design B's kill criterion, stops per hour of her own
activity". No such criterion is written anywhere: Design B's four are in `PLANNER.md`, and none is about stops.
The words were Planner's slip, and went to Core at 10:34 the same way; put right there too.)

### 16.2 What it changes in this design

1. **Step models at the errand step, not at the routine's action** (changes section 6's keying, not its
   content). A routine's action becomes errand steps by a pure restating of `Runner.build`; the models are for
   GO_TO, TAKE, STORE, LOOK, LOOK_AROUND, WAIT, WORK, GIVE and GO_TO_MASTER. An outing of hers (GO_TO, LOOK, the
   walk back) is then played out by the same models as a routine.
2. **The begin line for every run and errand that is tracked, whoever its author** (changes section 11, which
   said routines only), with `author` and her rung in it.
3. **`observed` lines become the main source for "a belief gone wrong" and "a field moving on"** (section 8),
   ahead of Take lines: every look over a cube sets what she sees against what she remembered.
4. The reader learns the two new kinds of line.

### 16.3 Asked of Core's design

For the schema pass Core's own last open question proposes. Each is a need of the simulator's, not a judgment of
the initiative design.

| | Ask | Why |
|---|---|---|
| 1 | `observed`: also what she looked at and found as she remembered it, as counts by kind for each look. For a difference: what her memory held, how old that was, what she saw. One line a look, a field as counts by stage, not a line a block | With only the differences logged, how often a memory goes wrong cannot be counted: there is nothing to divide by |
| 2 | `initiative`: a line when a choice starts something or changes, not one for each asking (every 2 seconds). With the leading options' features (novelty, distance, expected hunger), the draw's seed, and the id of the errand it starts | Replay needs the features, and a line each asking would bury the log |
| 3 | How an outing ended, as a key on its line (`dusk`, `health`, `threat`, `budget`, `outside`, `master_asked`, `stopped`). A step the ladder refuses as a failure key a Try can take | The verdict's "where it ends, and why" |
| 4 | A pause's reason with its ticks (hunger, an errand in between, the shift, safety) | Hunger interrupting a run is a pause the simulator has to foresee; today a line says only how long |
| 5 | Three rules as pure code that both sides call: the ladder's check (places and home area passed in), hunger's rise and thresholds, and the building of the options from her own memory of the cubes | As `Interp` is shared. Restated on the simulator's side they can drift from the game's |
| 6 | Her rung and her hunger in the begin line; hunger as a sensor when the language gets one | They decide what a run of hers may do and when it is interrupted |

### 16.4 Where each helps the other, later

- **One curve, two uses.** Novelty's time constant (how long until a cube is worth another look) and this
  design's "a belief gone wrong, by its age" are one quantity. In Idle v1 it is a setting; from `observed` lines
  it can be learned for each place.
- **A verdict before she sets out.** Phase 2 checks an outing's bounds while she is out. "Back before dusk in
  19 of 20" is a verdict, and can be a feature of the option.
- **Phase 4, her own routines.** Which of several applies best, and whether to run it now, is a verdict's job.
  Slice 2 can screen them before Design B exists.
- **Idle v2.** Exploring where the verdicts are thin: where a look would change a verdict most.

### 16.5 The order

Core's phases 1 and 2 need nothing from the simulator, and slice 1 needs nothing from initiative. They share one
job now: the schema pass, with the begin line and Core's two new kinds of line taken together. After that:
phase 3 (hunger) beside slice 2; phase 4 uses slice 2's verdict; phase 5 is Design B.

### 16.6 One question outside the simulator

The ladder puts switching her TLM task on rung 4, with tools, machines and combat. A routine's Work as switches
her task for the length of the step and puts it back. If that counts as rung 4, no routine of her own can
harvest below the top rung, and harvesting is the first thing a planner would have her do for the household. A
rung of its own for peaceful work at a household place would keep the ladder's order. The lead's to judge, with
Core.

**The lead (2026-12-05, 10:45):** not sure; "Work As seems to span the ladder from 2 to 4, roughly, depending on
the task", and he asked for Planner's view. **Planner's view (10:47, given to him and to Core). Decided by the lead at
10:50: "Yes, I think your proposal makes perfect sense." Core told at 10:51; how the two grants look in the game
is Core's and his:**

- Not a rung for each task. The ladder is one scale of reach, and her tasks are a set that does not sort onto
  it. A table would have us class every mod's tasks by hand, and raising a rung would hand her tasks he did not
  think about. That replaces the "rung of its own" above.
- Two grants beside the ladder, both his to tick and both empty at first. On a routine: "she may start this on
  her own", for routines he wrote or approved, covering the Work as in them. On a task: the tasks she may use
  in routines of her own; a task not on the list, never.
- The standing switch of her task (his Gunner example) stays on rung 4. The ladder stays about where she goes
  and what she touches; a Work as step's place still has to be within her rung.
- Both grants are a look-up for the simulator and the planner, and a refused step is a failure key.
- With one knob instead: a default rung for each of TLM's own tasks, anything else on rung 4.

