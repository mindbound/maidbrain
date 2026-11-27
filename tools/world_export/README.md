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
