# The simulator, slice 1

Planner's. The design is `planner/simulator-build-design.md`. This folder holds the code of slice 1: pure Java 21,
outside the mod's `src`, built against the mod's compiled `routine` package and Gson. It touches neither the mod's
build nor its jar. When slice 2 starts, `src/local/maidbrain/sim/` moves into the mod's `src` unchanged.

**Where it stands (2026-12-05): M1, it runs.** Every number is a stand-in. Nothing is learned or foretold yet.

## What is here

| File | What it is |
|---|---|
| `src/local/maidbrain/sim/Beliefs.java` | What she believes as a run begins, read from JSON (Planner's draft of the begin line) |
| `World.java` | What is there in one try: handed in for now (her beliefs taken as the truth, or the test world's truth) |
| `SimEnv.java` | The routine language's 17 sensors, answered from her beliefs at the simulated tick |
| `SimRun.java` | One try: the runner's loop restated, the mod's own `Calls.fill` and `Interp` used as they are, a step model for each kind of errand step, imagined lines in the outcome log's shape |
| `Numbers.java`, `StandIn.java` | The numbers a step model needs, as an interface; M1's stand-ins |
| `Main.java` | Runs a job file: a routine, the routines it calls, numbers, cases |
| `build.sh` | Compiles into `out/` (not in git) |
| `conform.py` | M1's check against a test-world folder |
| `smoke/` | A made-up routine that uses every kind of step once, and a job for it |

## Build and run

```
gradlew compileJava                      # the mod's classes, once
planner/sim/build.sh                     # or MOD_CLASSES=/path/to/build/classes/java/main planner/sim/build.sh
java -cp "$(cat planner/sim/out/classpath.txt)" local.maidbrain.sim.Main JOB.json OUT.jsonl
python3 planner/sim/conform.py RUN_FOLDER [...] [--also FOLDER_OF_CALLED_ROUTINES]
```

A job: `{"routine": path, "also": folder, "tries": 1, "numbers": {...}, "cases": [{"name", "seed", "beliefs": {...},
"world": {...}}]}`. Without `world` a case's world is her beliefs taken as the truth. `smoke/job.json` is an example.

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

## What it assumes, to be checked in M2

- Arriving at a place, and while she waits or works there, she has its crops in sight, so her memory of them is
  what is there. (Without it a try believed the field unripe on arriving, where she had seen it ripen.)
- One container's worth of things at a place: a Take or a Store opens one, a Look in all of them.
- A crop that is ripe while she works is cut as soon as the stand-in ticks allow.
