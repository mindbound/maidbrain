# The simulator, slice 1

Planner's. The design is `planner/simulator-build-design.md`. This folder holds the code of slice 1: pure Java 21,
outside the mod's `src`, built against the mod's compiled `routine` package and Gson. It touches neither the mod's
build nor its jar. When slice 2 starts, `src/local/maidbrain/sim/` moves into the mod's `src` unchanged.

**Where it stands (2026-12-05): M2, it learns.** The numbers are the record's, learned from her outcome log and
drawn afresh for each try. Nothing is scored as foretelling yet: that is M3, on runs not read before.

## What is here

| File | What it is |
|---|---|
| `src/local/maidbrain/sim/Beliefs.java` | What she believes as a run begins, read from JSON (Planner's draft of the begin line) |
| `World.java` | What is there in one try: handed in for now (her beliefs taken as the truth, or the test world's truth) |
| `SimEnv.java` | The routine language's 17 sensors, answered from her beliefs at the simulated tick |
| `SimRun.java` | One try: the runner's loop restated, the mod's own `Calls.fill` and `Interp` used as they are, a step model for each kind of errand step, imagined lines in the outcome log's shape |
| `Numbers.java`, `StandIn.java` | The numbers a step model needs, as an interface; M1's stand-ins, which the record falls back on where no line says anything |
| `Record.java` | The record (the design's section 8): what her lines say of walks, containers, the time between steps, work, the field and containers changed by others |
| `Mix.java`, `Rate.java`, `PerUnit.java` | The three learners behind it: values, rates of events, gains per unit of work; each kept at several levels and mixed by the levels' record |
| `RecordMain.java` | Prints what the record says of a log (the step models' numbers, draft 2), or with `--backtest` says each step from the lines above it |
| `Main.java` | Runs a job file: a routine, the routines it calls, numbers or a record, cases; without a world a try draws its own |
| `build.sh` | Compiles into `out/` (not in git) |
| `conform.py` | M1's check against a test-world folder: stand-in numbers, the steps and their order |
| `learned.py` | M2's check against a test-world folder: each run tried with numbers learned from the runs before it |
| `shift_outcomes.py` | Copies an outcome log with every position shifted by one fixed offset (for the log of play; see `PLANNER.md`) |
| `smoke/` | A made-up routine that uses every kind of step once, and a job for it |

## Build and run

```
gradlew compileJava                      # the mod's classes, once
sh planner/sim/build.sh                  # or MOD_CLASSES=/path/to/build/classes/java/main sh planner/sim/build.sh
CP="$(cat planner/sim/out/classpath.txt)"
java -cp "$CP" local.maidbrain.sim.Main JOB.json OUT.jsonl
java -cp "$CP" local.maidbrain.sim.RecordMain LOG.jsonl [LOG.jsonl ...] [--backtest] [--cases] [--from N]
python3 planner/sim/conform.py RUN_FOLDER [...] [--also FOLDER_OF_CALLED_ROUTINES]
python3 planner/sim/learned.py RUN_FOLDER [...] [--also FOLDER] [--tries N] [--rows]
```

A job: `{"routine": path, "also": folder, "tries": 1, "numbers": {...}, "record": path, "cases": [{"name", "seed",
"before": t, "beliefs": {...}, "world": {...}}]}`. With `record` the numbers are learned from that outcome log, and a
case's `before` keeps to the lines written before that game time. Without `world`, a case's world is her beliefs
taken as the truth (stand-in numbers) or drawn for each try from her beliefs and the record. `smoke/job.json` is an
example.

The imagined lines pass `planner/experiments/outcomes/read_outcomes.py`, which checks them as it checks hers but for
what only the executor can say.

## M1's check

`conform.py` builds, for each run of a test-world folder, what she believed as it began from the truth file, lets
what changed by itself happen at its tick, plays the routine out once, and sets the imagined steps against her real
ones: the kind of step, the place, how it ended and why, what took a failure, the called routine and line.

On the 32 folders read so far (272 runs, twelve routines), 2026-12-05:

| | The same | Where not |
|---|---|---|
| The steps | 260 of 272 | 12 runs of one routine that stores at the Field: in the game the Field has a container of the storage room's in its reach, and the truth file does not say so |
| The run's end | 269 of 272 | 3 runs of 0.26.0, whose failed run said the key `routine`; from 0.26.1 it says the step's own, as a try does |
| The Wheat moved | 186 of 272 | 107 of 118 where the routine works until nothing is ripe; 65 of 128 where it works a fixed time, and whether a crop that ripens late is cut hangs on ticks that are stand-ins |

These folders were all read before, so this says the code restates the runner. It does not say it foretells.

(The table is M1's run. Since M2 a stand-in's first cut is drawn up to 20 ticks earlier, which moves the Wheat
row by a run: 187 of 272. The steps and the ends are as they were.)

## M2's check

Three things, all in `planner/step-models.md` with what was said beforehand.

- **Each step said from the lines above it** (`RecordMain --backtest`). On her 114 lines of play a step's ticks
  come out within 2.7 for half the steps and within 32 for nine in ten (draft 1 of the step models, which was
  told the pathfinder's estimate: 1.0 and 19). In the test world, 1,352 steps: 1.1 and 24.
- **Tries with learned numbers** (`learned.py`, 20 tries a run, numbers from the runs before in the same folder,
  the truth as her beliefs). From a folder's third run on, 208 runs: most tries take her steps in 196, the tries'
  middle is within 10% of the run's length in 181, the run's length is inside the tries' 8-in-10 range in 153.
  A folder's first run has no record and is off by a quarter.
- **The field's rate against the truth:** within 30% in 22 folders of 26, lower than the truth in 17.

The method was changed four times with these lines in view, so none of this is a test.

## How the record learns

- A value is kept under a key at each level, narrowest first: for a walk, the route's ticks under this version of
  the mod, the route's ticks, her pace on the route, her pace to the place, her pace anywhere.
- A level says what its own values said, each with a little room around it, and gives one value's share to the
  level above. A level's weight is how likely it made the narrowest level's values, each before it was seen. For
  yes and no that is the Krichevsky-Trofimov estimate, mixed as context-tree weighting does.
- A figure is thin when most of it rests on levels wider than its own. Where no line says anything the stand-in is
  used and counted.
- A try draws its numbers; seeds are stirred, since `java.util.Random` begins alike from seeds next to each other.

## What it assumes, and cannot say yet

- Arriving at a place, and while she waits or works there, she has its crops in sight, so her memory of them is
  what is there. Checked against the truth: as a Work as begins her count of ripe crops is right in 249 of 255;
  as it ends she is short in 54 of 249, by crops that ripened out of her view. A try does not have that yet.
- How many containers she opens follows her memory of each one, which the begin line's `boxes` would give. Until
  then the time at a place's containers is learned without it.
- Her cuts are counted from her counts by stage, which runs short on works of a fixed length. A count on the line
  is asked of Core.
- After a Work as a try puts her at the place's middle.
