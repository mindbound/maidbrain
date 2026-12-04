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

The year (run by Planner in its own workspace, 2026-12-03, 15:17; its full table and reading are in
`planner/step-models.md`, "The year, and butterflies in the cold"): the field by itself, the sprinkler in, three game
days a term. The term sets how many random ticks reach a crop; of those, 11 to 16 in 100 grow it, spring to END_OF_HEAT.

| Solar terms | One stage takes (ticks) | Planted to ripe (game days) |
|---|---|---|
| BEGINNING_OF_SPRING to INSECTS_AWAKENING | 24,000 to 15,400 | 7 to 4.5 |
| SPRING_EQUINOX to GREATER_HEAT | 9,500 to 15,900 | 2.8 to 4.6 |
| BEGINNING_OF_AUTUMN, END_OF_HEAT, WHITE_DEW | 66,500, 45,500, 64,000 | 19, 13, 19 |
| AUTUMNAL_EQUINOX to BEGINNING_OF_WINTER | 133,000 to 192,000 | 39 to 56 |
| LIGHT_SNOW to GREATER_COLD | one growth in 15 days | never |

Four butterflies in five cold terms (WHITE_DEW to GREATER_COLD) did what they do in summer: 152 of 158 bursts left a
crop ripe. Whether butterflies come to the field in the cold terms in play is not known (the scene spawns them).

### harvest (`TestWorldHarvest`), stage 2

Her on the ground (stage 2, 2026-12-03; Planner's want, the user's go): "Skadi", favorability level 3, schedule All,
home mode round the map's Home (38 66 -4; `-Ptwhome=off`: none), runs your own routine "Harvest Time" (a copy of its
version 7, `src/selftest/resources/maidbrainselftest/testworld/harvest-time.json`) `-Ptwharvests` times (3),
`-Ptwgap` ticks apart from start to start (5000), and the scene ends `-Ptwafter` ticks (2000) after the last run. The
household's places as in play: the storage room (45 66 18) and the bunker (18 66 -15), the Field (53 66 9, your map's
waypoint); 64 Wheat Seeds in the storage room's chest, the bunker's barrels empty; the keycard door coded 4242 and her
card in her bag (the door's code isn't in the region files). The Field as in field-growth, in one term (`-Ptwterms`,
END_OF_HEAT) with the sprinkler (`-Ptwsprinkler`, on) and `-Ptwbutterflies` (2) spawned at flowers by the field, topped
up to that many by the field at each run's start (`-Ptwtopup=off`: not; `-Ptwtopup=N`, 0.26.1: N ticks after it; they wander off). The world is made anew for
each run of `runTestworld` (any scene).

Truth: field-growth's samples and changes, and a change she made is `cause: "her"` with `what` (cut, planted,
cut_and_planted: a crop cut or planted within 3.5 blocks of her; TLM's Farm task fires no event a scene can tell
apart); every line has `run` and `tick` (since the scene began); every sample has `her` (where she is, her task, her
errand and what the console says she's doing, Wheat and Wheat Seeds in her bag); `run_start` and `run_end` lines have
what's in the containers at the storage room and the bunker. Beside the truth: her outcome log
(`outcomes-Skadi.jsonl`) and a recording of her senses from 20 ticks after she's spawned to the end
(`senses-Skadi.jsonl`).

First run, 2026-12-03 15:38 (the defaults; 13,161 ticks in about 12 seconds; `claude-tmp\claude\testworld-runs\harvest-2026-12-03_15-38-04\`):

| Run | Ticks | Ripe as Work as began: hers / truth | Ripened in her half hour | Wheat gained | Ripe at its end: hers / truth |
|---|---|---|---|---|---|
| 1 | 1,077 | 1 / 1 | 1 (cut) | 2 | 0 / 0 |
| 2 | 1,027 | 4 / 4 | 1 (cut) | 5 | 0 / 0 |
| 3 | 1,017 | 3 / 3 | 3 (2 cut; the last 65 ticks before the end) | 5 | 0 / 1 |

- Her count of ripe crops as she began was right each time, and her Wheat was that count plus the crops a butterfly
  ripened while she worked: the count is a floor, as Planner read from play.
- Her count at the step's end missed the crop that ripened 65 ticks before it ended (her memory of the field was 128
  ticks old then).
- The walk from the bunker to the storage room through the keycard door took 166 and 155 ticks (play: 162).

0.26.0 (with routines phase 3's first part):

- The scene runs your Harvest Time **version 8** (Planner's change for you: the last step stores all Wheat Seeds, where
  version 7 stored only what she took, so her bag filled with seeds and, full, her hands took the rest).
- `-Ptwroutine=/absolute/path.json` runs another routine in its place (its JSON as the editor writes it; the manifest
  keeps it). `-Ptwalso=/absolute/folder` (0.26.4, Planner's ask) saves every `*.json` in that folder as well, under its
  own `routine` name (the file's name without one), right after the scene's routine: the routines it calls. The
  manifest has `also` and `also_saved`. With version 8's Work as given `"until": {"=": [{"ripe_at": "Field"}, 0]}` (4 harvests 3,000 ticks
  apart, 2 butterflies): the first harvest's Work as passed at once (none of the Field's 24 crops was ripe at the
  start, by the truth; corrected in 0.26.1: this said she hadn't seen the Field yet, but she knows its crops as she
  arrives, Planner's find), the others ended by their until after 59, 79 and 159 of the 500 ticks.
- `-Ptwtrace=N` logs the first N ticks of each walk to the bunker, a line a tick (where she is, her speed, her task,
  her activities, her walk target, her navigation's path). With it Planner's slow starts were found (12 harvests 3,000
  apart, 2 butterflies): 3 of 12 walks 26 to 53 ticks over the estimate, each with TLM's walk back into her home area
  (speed 0.3, to a spot near her home) as her walk target for about 37 ticks: set as her brain is rebuilt when Work as
  gives her task back, and kept until her errand's next refresh of its walk target, up to 40 ticks on. Her errand now
  replaces a walk target that isn't its own at once: all 12 walks of the same run 0 to 3 ticks under the estimate.
- The base's export stands a barrel in for the bunker's metal desk drawer (Industrial Hellscape's, a container she
  opens in play), so the bunker has its three containers (her lines: `known` 3, `opened` 3).

0.26.1:

- `-Ptwtopup=N` tops the butterflies up N ticks after each run's start instead of as it starts (the first run's too, not after the last run has ended):
  `-Ptwtopup=2500` is halfway through the default gap, so they come while she's away, as in play (Planner's ask: with
  them coming as each run began and acting soonest after coming, crops ripened under her hands in 11 of 12 harvests of
  version 8, play 1 in 6). Each top-up writes a truth line `topup` (`run`, `butterflies_before`, `butterflies_added`).
  `on` (the default) is as before, `off` none.
