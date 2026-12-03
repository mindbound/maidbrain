# The test world's truth, read

Core's test world (`tools/testworld/README.md`; `./gradlew runTestworld -Pscene=<name>`) leaves a `truth.jsonl`
for each run: what the world held, as the scene probed it. The scripts here are Planner's readings of those
files.

`field_truth.py RUN_FOLDER` reads a run of the scene `field-growth` (the lead's Field left alone for a game day at a
time, by solar term, with the sprinkler in or out and 0, 1 or 4 butterflies spawned) and takes the two kinds of growth
apart: the field's own (random ticks, a rate for each stage) and the butterflies' (bursts: where they begin and end,
how many for each butterfly). Run on Core's first run on 2026-12-03 (`claude-tmp\claude\testworld-runs\
field-growth-2026-12-03_14-40-38\`, 60 rounds); what it says is in `planner/step-models.md` ("The Field in the test
world").

Run folders are not put in git.
