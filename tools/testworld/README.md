# The test world

A second dev server beside the fast self-test, for scenes that need the pack's own mods and the user's own ground
(stage 1, 2026-12-03; Planner's proposal, the user's go). `./gradlew runTestworld -Pscene=<name>` runs one scene in
`run-testworld/` and stops; each run leaves `run-testworld/runs/<scene>-<stamp>/` with `manifest.json` (the scene, its
settings, every mod and its version) and `truth.jsonl` (what the world held, as the scene probes it).

## Mods and configs

`mods.txt` (jar name prefixes) and `configs.txt` list what the test world takes from the pack. `fetch.sh <instance's
minecraft folder> <destination>` copies them, never deletes anything, and writes `fetched.txt` (name, size, md5):

- on the user's PC (the PC shell): `tools/testworld/fetch.sh ~/mnt/minecraft ~/mnt/claude-tmp/testworld`, then stage
  `C:\Users\astro\claude-tmp\testworld\{mods,config}\*` into a workspace's `run-testworld/mods` and `run-testworld/config`;
- jars and configs are never committed (`.gitignore`).

Stage 1's set: Touhou Little Maid, Create and Create: Lights & Controls (the bunker's keycard door), Ecliptic Seasons
0.15.6.0.1 with its MultiMod Patch, Farm & Charm (the sprinkler; its Foundation is nested) with Architectury,
Naturalist, Biomes O' Plenty with GlitchCore and TerraBlender (the base's biome), Lithium. Grown as scenes need it.

## Ground

`src/selftest/resources/maidbrainselftest/testworld/base-new-world.txt.gz`: the user's base in "New World", x -48..60,
z -25..32 from y 58 (home, the Field with its sprinkler and 24 wheat, the storage room, the bunker, the Lookout
hillside), from the region files as of 2026-12-03 09:52, made by `tools/world_export/export_base.py`. Pasted at its own
coordinates, so places and routes read as in her outcome log. A block of a mod the test world loads is kept as itself;
others are vanilla stand-ins (Dynamic Trees as oak logs and leaves, machines as iron blocks; see the script). The
pasted box's biome is set to the base's own, `biomesoplenty:shrubland` (Ecliptic Seasons reads the climate from it).
The box's chunks are forced as ticking (a NeoForge ticket), so random ticks run there with no player near, at the
game's own rate; `randomTickSpeed` is never changed. Mob spawning and the weather cycle are off; days run.

## Scenes

### field-growth (`TestWorldField`)

The Field reset to its ages as copied ([10,3,2,2,6,0,1,0] by stage), then left alone for rounds of `-Ptwticks`
(24000) game ticks, `-Ptwrounds` (2) of each variant: the solar term (`-Ptwterms`, default SUMMER_SOLSTICE,END_OF_HEAT),
the sprinkler in or out (`-Ptwsprinkler` on,off; out: coarse dirt in its place, the farmland starting at moisture 7),
butterflies spawned at flowers by the field (`-Ptwbutterflies`, default 0,4). Truth lines: `round_start`, a `sample`
every `-Ptwsample` (200) ticks (every crop's age, its farmland's moisture, the stage counts, butterflies near and with
nectar), every `change` of a crop as it happens (cause `random_tick` when NeoForge's CropGrowEvent.Post fired for it,
else `other`; the nearest butterfly's distance), `round_end` (stages gained, growths by cause, random ticks that
reached a crop). `summarize_field.py <run folder>` gives the table below.

First run, 2026-12-03 (`-Ptwticks=24000 -Ptwrounds=5 -Ptwbutterflies=0,1,4`; 60 game days in about two minutes;
`claude-tmp\claude\testworld-runs\field-growth-2026-12-03_14-40-38\`), stages gained per crop per 5,000 ticks:

| Term | Sprinkler | 0 butterflies | 1 | 4 |
|---|---|---|---|---|
| SUMMER_SOLSTICE | in | 0.49 ± 0.08 | 0.47 ± 0.10 | 0.71 ± 0.18 |
| SUMMER_SOLSTICE | out | 0.34 ± 0.05 | 0.48 ± 0.14 | 0.51 ± 0.07 |
| END_OF_HEAT (play's) | in | 0.11 ± 0.02 | 0.15 ± 0.10 | 0.61 ± 0.19 |
| END_OF_HEAT | out | 0.09 ± 0.01 | 0.16 ± 0.16 | 0.51 ± 0.13 |

- In END_OF_HEAT, random ticks reach the crops about a fifth as often as in SUMMER_SOLSTICE (82 against 387 a day with
  the sprinkler and no butterflies), and grow one about as often when they do (15 to 16 %): the term (Ecliptic Seasons,
  the only thing that differs) cuts the ticks, not the chance. So in play's term the field gains about 0.1 stage a crop
  between two harvests by itself.
- Butterflies grow crops by `CropBlock.growCrops`, 2 to 5 stages at once, several times in a row while they carry
  nectar (`Butterfly$ButterflyGrowCropGoal`): every `other` change had a butterfly within 2 blocks. Play's 0.42 to 0.50 a
  crop between harvests in END_OF_HEAT lies between 1 and 4 butterflies' worth here, so most of the field's growth in
  play is most likely theirs (an inference: play's butterflies weren't counted at the field). A just-planted crop can go to ripe in seconds this way (the third harvest's second Wheat, one reading).
- The sprinkler keeps the farmland at moisture 7; without it the field dries to 0 within the day. It matters in
  summer (0.49 against 0.34), hardly in END_OF_HEAT.
- Spawned butterflies wander: on average 0.1 to 0.3 of them were within 8 blocks of the field at a sample.
