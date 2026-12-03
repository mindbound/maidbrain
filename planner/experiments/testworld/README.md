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

The harvest runs, as run:

    gradle --no-daemon runTestworld -Pscene=harvest -Ptwharvests=12 -Ptwgap=3000 -Ptwafter=500 -Ptwbutterflies=2

How Planner's workspace is set up to run the test world: `PLANNER.md`, "The test world".

Run folders are not put in git.
