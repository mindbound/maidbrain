# The test world's truth, read

Core's test world (`tools/testworld/README.md`; `./gradlew runTestworld -Pscene=<name>`) leaves a `truth.jsonl`
for each run: what the world held, as the scene probed it. The scripts here are Planner's readings of those
files.

`field_truth.py RUN_FOLDER` reads a run of the scene `field-growth` (the lead's Field left alone for a game day at a
time, by solar term, with the sprinkler in or out and 0, 1 or 4 butterflies spawned) and takes the two kinds of growth
apart: the field's own (random ticks, a rate for each stage) and the butterflies' (bursts: where they begin and end,
how many for each butterfly), and gives the field's own part for each variant (random ticks that reached a crop in a
game day, how many grew one, the time a stage takes).

Runs read so far, all on 2026-12-03; what they say is in `planner/step-models.md` ("The Field in the test world"):

| Run | Whose | Settings |
|---|---|---|
| `claude-tmp\claude\testworld-runs\field-growth-2026-12-03_14-40-38` | Core's, on the PC | two terms, sprinkler in and out, 0, 1, 4 butterflies; 5 days each (60 rounds) |
| `claude-tmp\planner\testworld-runs\field-growth-2026-12-03_15-11-32` | Planner's workspace | all 24 terms, sprinkler in, no butterflies; 3 days each (72 rounds) |
| `claude-tmp\planner\testworld-runs\field-growth-2026-12-03_15-15-50` | Planner's workspace | five cold terms, sprinkler in, 4 butterflies; 3 days each (15 rounds) |

The second, as run (the third alike with its own terms and `-Ptwbutterflies=4`):

    gradle --no-daemon runTestworld -Pscene=field-growth -Ptwticks=24000 -Ptwrounds=3 \
        -Ptwterms=BEGINNING_OF_SPRING,RAIN_WATER,...,GREATER_COLD -Ptwsprinkler=on -Ptwbutterflies=0

How Planner's workspace is set up to run the test world: `PLANNER.md`, "The test world".

Run folders are not put in git.
