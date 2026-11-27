# world_peek

Read-only looks into a saved world, for diagnosis (Claude's, 2026-11-24). Python 3 with `nbtlib`
(`pip install nbtlib`). Copy the files out of the save first (the game may be writing them).

- `region_dump.py <r.X.Z.mca> x0 y0 z0 x1 y1 z1`: the blocks of a box, one letter per block state (a legend follows),
  layer by layer, and the block entities in it (with the Wheat Seeds in each container).
- `entities_near.py <entities/r.X.Z.mca> x y z radius`: the entities within `radius` blocks (sideways) of a point:
  id, position, and for dropped items what and how many.

Example (the storage room in "New World"): `region_dump.py r.0.0.mca 37 62 10 53 70 26`.
