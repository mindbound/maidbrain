# The test world's truth, read

Core's test world (`tools/testworld/README.md`; `./gradlew runTestworld -Pscene=<name>`) leaves a `truth.jsonl`
for each run: what the world held, as the scene probed it. The scripts here are Planner's readings of those
files.

`field_truth.py RUN_FOLDER` reads a run of the scene `field-growth` (the lead's Field left alone for a game day at a
time, by solar term, with the sprinkler in or out and 0, 1 or 4 butterflies spawned) and takes the two kinds of growth
apart: the field's own (random ticks, a rate for each stage) and the butterflies' (bursts: where they begin and end,
how many for each butterfly), and gives the field's own part for each variant (random ticks that reached a crop in a
game day, how many grew one, the time a stage takes).

`harvest_truth.py RUN_FOLDER ...` reads runs of the scene `harvest` (her running the lead's Harvest Time on that
ground with butterflies about): her Work as lines against the truth, harvest by harvest (her counts as she begins and
as she leaves beside the field's own, the crops that ripened under her hands and whether she got to them, Wheat and
seeds, `gain_at` against her cuts), what went into the containers, and her gain by the truth against her line's. What
it says is in `planner/step-models.md` ("Her in the test world: the scene `harvest`").

Runs read so far, all on 2026-12-03 (what the field's say: `planner/step-models.md`, "The Field in the test
world"):

| Run | Whose | Settings |
|---|---|---|
| `claude-tmp\claude\testworld-runs\field-growth-2026-12-03_14-40-38` | Core's, on the PC | two terms, sprinkler in and out, 0, 1, 4 butterflies; 5 days each (60 rounds) |
| `claude-tmp\planner\testworld-runs\field-growth-2026-12-03_15-11-32` | Planner's workspace | all 24 terms, sprinkler in, no butterflies; 3 days each (72 rounds) |
| `claude-tmp\planner\testworld-runs\field-growth-2026-12-03_15-15-50` | Planner's workspace | five cold terms, sprinkler in, 4 butterflies; 3 days each (15 rounds) |
| `claude-tmp\claude\testworld-runs\harvest-2026-12-03_15-38-04` | Core's, on the PC | `harvest`, the defaults: 3 harvests 5,000 ticks apart, 2 butterflies |
| `claude-tmp\planner\testworld-runs\harvest-2026-12-03_15-49-38` | Planner's workspace | `harvest`, 12 harvests 3,000 ticks apart, 2 butterflies |
| `claude-tmp\planner\testworld-runs\harvest-2026-12-03_15-50-37` | Planner's workspace | the same with 4 butterflies (her bag fills with seeds by the eleventh) |
| `claude-tmp\planner\testworld-runs\harvest-2026-12-03_15-51-35` | Planner's workspace | the same with none |

The second, as run (the third alike with its own terms and `-Ptwbutterflies=4`):

    gradle --no-daemon runTestworld -Pscene=field-growth -Ptwticks=24000 -Ptwrounds=3 \
        -Ptwterms=BEGINNING_OF_SPRING,RAIN_WATER,...,GREATER_COLD -Ptwsprinkler=on -Ptwbutterflies=0

`routines/` holds the routines Planner wrote for the scene (`-Ptwroutine=/absolute/path.json`, since 0.26.0):
`guarded.json` (a Try round the Take and the Store, a look round when she knows no crops at the Field, Work as until
nothing is ripe, notes), `by-class.json` (0.26.2: seeds and crops by their classes) and `failures.json` (a failed Take inside a Try, before an If, and bare; a value that cannot
be worked out; each `else` stays a length that names the key it read). What they showed: `planner/step-models.md`,
"0.26.0 in the test world".

Runs of 0.26.0 (2026-12-03, evening; all in `claude-tmp\planner\testworld-runs\`, twelve harvests 3,000 ticks apart
unless said):

| Run | Routine | Settings |
|---|---|---|
| `harvest-2026-12-03_18-53-06`, `_19-00-14`, `_19-01-41`, `_19-03-09` | the lead's version 8 | 2 butterflies; seeds 1 to 4 |
| `harvest-2026-12-03_18-54-27`, `_19-00-59`, `_19-02-26`, `_19-03-55` | `guarded.json` | 2 butterflies; seeds 1 to 4 |
| `harvest-2026-12-03_18-59-23` | version 7 (keeps its seeds) | 6 butterflies, 14 harvests: her backpack fills, `hands` |
| `harvest-2026-12-03_18-58-26` | `failures.json` | no butterflies, 3 runs 1,500 apart |

Runs of 0.26.1 (2026-12-04, 00:13; the same place): `harvest-2026-12-04_00-13-12` (`failures.json`),
`_00-13-51` (`guarded.json`, seed 3, `-Ptwtopup=1500`), `_00-14-42` (version 8, seed 1, `-Ptwtopup=1500`) and
`_00-16-25` (the lead's version 9, six harvests).

Run of 0.26.2 (2026-12-04, 10:25): `harvest-2026-12-04_10-25-22` (`by-class.json`, `-Ptwtopup=1500`).

Runs of 0.26.3 (2026-12-04, 12:11; calls): `routines/calls/` holds `with-calls.json` (the harvest calling five
routines: a number argument, an argument read once, Put away with a Return, a failing Take inside a Try round its
call, a Stop in a called routine) with the routines it calls in `callees/`, `gone.json` (calls a routine that is not
there) and `calls-round.json` with `round/` (A calls B calls A). The scene saves only the routine it runs, so these
were run with a patch to Planner's scratch copy of `TestWorldHarvest` that also saves every JSON in a folder
(`-Ptwalso=/absolute/folder`; twelve lines after the scene's own `put`, and `'also'` in `build.gradle`'s list).
Asked of Core as a setting. Runs: `harvest-2026-12-04_12-11-44` (with calls, 12 harvests), `_12-15-05` (the same
without butterflies: both Put aways return), `_12-12-42` (`gone.json`), `_12-13-37` (`calls-round.json`),
`_12-17-54` (`too-large.json` with `long/`: three calls of 45 stays, 277 pieces filled in), `_12-18-49`
(`callees/put-away.json` run by itself).

Runs of 0.26.4 (2026-12-04, 15:45): `-Ptwalso` is the scene's own setting now (Core built it as asked; the patch to
the scratch copy is gone). `harvest-2026-12-04_15-45-43` (`with-calls.json` and `callees/`, 12 harvests) and
`_15-46-24` (the same with `callees-notes/`, where Put away has `notes` added and nothing else changed).
`StepsHashAgain.java` works a run's `steps_hash` out again from its `def` line with the mod's own classes, once as
the mod does and once with the called routines' own hashes left out (how to compile and run is at its top): the
check behind the find that a run's `steps_hash` moves with a called routine's notes.

Runs of 0.26.5 (2026-12-04, 16:52; the find mended), four harvests each with two butterflies:
`harvest-2026-12-04_16-52-09` (`callees/`), `_16-52-50` (`callees-notes/`) and `_16-53-30` (`callees-laid-out/`,
where Put away has a grid layout from the mod's own `Layout.fit` and nothing else changed). The run's `steps_hash`
is 1f4db38b in all three, as on 0.26.3; Put away's `call.hash` is different in each.

The harvest runs, as run:

    gradle --no-daemon runTestworld -Pscene=harvest -Ptwharvests=12 -Ptwgap=3000 -Ptwafter=500 -Ptwbutterflies=2

How Planner's workspace is set up to run the test world: `PLANNER.md`, "The test world".

Run folders are not put in git.
