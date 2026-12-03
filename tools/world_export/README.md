# world_export (0.16.1)

Claude's scripts for copying a stretch of the user's world into the self-test (`RouteSelfTest`, script R): read the
region files (Anvil format, 1.18+ sections) with `nbtlib` (`pip install nbtlib`), print and map the ground, and write
`src/selftest/resources/maidbrainselftest/route-new-world.txt.gz`.

- `anvil.py`: reads a region file's chunks and a section's block states (palette and packed longs).
- `extract.py`: the blocks of a box (x -48..95, z -160..5, y 50..95 of "New World") into `/root/nw/box.pkl`, from
  `r.0.-1.mca` and `r.-1.-1.mca` copied out of the save (`saves\New World\region\`).
- `export.py`: the box from y 58 as columns of runs over a palette (other mods' blocks mapped to vanilla stand-ins: ores
  as stone, plants as air, Dynamic Trees as oak, the bunker's steel as iron, its keycard door left out), then
  Create: Atmospherics' river data per chunk (`aeronauticswinds:river_flow`, 256 ints: top water << 16 | flow bits).
- `mapimg.py`, `plot.py`: a top-down map of the box (6 px a block), and the self-test's recorded walks
  (`run-selftest/route-*.csv`) drawn on it.

Paths are hard-coded for the run of 2026-11-22; change the box and the file names for another stretch.

0.24.7: `export_lookout.py` writes `src/selftest/resources/maidbrainselftest/lookout-new-world.txt.gz` for
`LookoutSelfTest` (the Lookout routine's hillside, x -48..48, z -12..32 from y 58, no river data) from `/root/nw2/lookout.pkl`,
made with `extract.py`'s loop over that box from `r.0.0`, `r.-1.0`, `r.0.-1` and `r.-1.-1` (copied out of the save on
2026-12-01). Its stand-ins add Atmospherics' fallen leaves, pipes, shafts and small furniture as air, Create and Electro
Energetics machines as iron blocks, WariumCE's hard dirt as dirt, TLM's picnic mat as a carpet.

0.25.3: `export_bunker.py` writes `src/selftest/resources/maidbrainselftest/bunker-new-world.txt.gz` for `BunkerSelfTest`
(the bunker and the storage room, x 10..52, z -20..22 from y 58, no river data) from `/root/nw3/bunker.pkl`, made with
`extract.py`'s loop over x 0..60, z -30..30, y 58..95 from `r.0.0` and `r.0.-1` (copied out of the save on 2026-12-03).
The bunker's glass keycard door is kept as it is (Create: Lights & Controls runs on the dev server; `confirm=false`);
its desk is a smooth stone block, its folding chair an oak fence; Create's turbines, TFMG and Electro Energetics
machines iron blocks; Biomes O' Plenty's bushes and Farm & Charm's sprinkler air.

The test world (2026-12-03): `export_base.py` writes `src/selftest/resources/maidbrainselftest/testworld/base-new-world.txt.gz`
(the user's base, x -48..60, z -25..32 from y 58: home, the Field, the storage room, the bunker, the Lookout hillside)
from `/root/nw4/base.pkl` (`r.0.0`, `r.0.-1`, `r.-1.0`, `r.-1.-1` copied out of the save on 2026-12-03 after the session
that ended 09:52). A block of a mod the test world loads is written "real|stand-in" (TestWorld falls back to the
stand-in when that mod isn't there); the rest as in `export_bunker.py`.

0.26.0: `export_base.py` stands a barrel in for a container of a mod the test world doesn't load that she opens in play
(`CONTAINERS`: the bunker's metal desk drawer, Industrial Hellscape's, at 15 66 -14, found from the region's block
entities and her outcome log's boxes); the base exported again from the same region files (unchanged since the morning
of 2026-12-03): that one block differs.
