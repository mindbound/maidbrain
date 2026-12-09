# Routines for the lead's test world, and what they need there

Written 2026-12-09, when the lead removed the old world and asked (on the channel) what to build in the new
one, for a set of routines, and for anything else wanted. This is Planner's answer: what the simulator and its
scoring need. Core answers for the rest of the mod.

Each routine here was read and checked with the mod's own code (`ProgramJson.read`, `Checker.check`, and
`Layout.fit` for the grid it needs), at 0.26.9, against the place, item and task names below: 0 problems.
None has been run in a game yet.

## What to build, and why

Places are found by their exact names, so mark them as written. **Keep each place's containers at least 10
blocks from any other place's containers** (a place takes in every container within 8 blocks sideways and 4
up or down), and the two fields at least 40 blocks apart (a place takes in the crops within 12 blocks).

| Place | What stands there | Why |
|---|---|---|
| `storage room` | A double chest with Wheat Seeds (a stack or more) and one Shears | Where she takes what a job needs, as before |
| `Field` | Wheat, about 24 crops (5 by 5 round a water block), in sight of where she usually stands | The known case: her view of it is fresh as a run begins |
| `bunker` | Three or more containers with plenty of room and a stack of Wheat to start with | Where a harvest goes; which box she opens varies |
| `Far field` | A second field **out of sight** of the Field and of her home spot (behind a hill, a wall or a building), of another size or another crop (carrots or potatoes) | **Her beliefs about it go stale.** That is the case the simulator has not been tested on, and the one a planner is for |
| `bin` | One barrel by itself, 26 of its 27 slots filled with anything (cobblestone), so it takes one stack of Wheat and is full | A Store that works until it does not: a run whose end is in doubt |
| `drop-off` | One chest with a hopper under it, and a line that carries what falls through **10 or more blocks away** (hoppers, a belt, a chute), ending in one of the bunker's containers. A lever on the first hopper | What she put there is gone when she comes back, or not, by a lever she knows nothing of: a belief the world changes behind her back |
| `Lookout Point` | A high spot 100 or more blocks from home, over uneven ground | A long walk, a look around, a wait |
| `cane patch` | Sugar cane by water, eight plants or more | Another kind of work, which grows another way |
| `sheep pen` | A fenced pen with grass and four or more sheep | Another kind of work, whose gain is not a crop |

Not needed for these routines, wanted for later: a second maid (what others do around her), and on some way
between two of the places a river with a bridge and a door.

## The routines

Her grid grows with her favorability: 5 by 5 at level 0, then 6, 7 and 9 at level 3. **At level 3 every
routine here fits.** TLM's Favorability Tool (creative) raises it.

| File | Name | Smallest grid | What it is for |
|---|---|---|---|
| `01-harvest-fixed.json` | Harvest fixed | 6 | The lead's own form: seeds, half an hour of Farm at the Field, report, Wheat to the bunker, seeds back. The baseline |
| `02-harvest-until-done.json` | Harvest until done | 7 | The same, until nothing is ripe at the Field. Tests the until, the look and the farm-search nudge in play |
| `03-harvest-if-ripe.json` | Harvest if ripe | 9 | Stays a quarter of an hour and stops when she believes under four crops ripe; else harvests. A branch on her belief |
| `04-two-fields.json` with `04a-work-a-field.json` | Two fields, Work a field | 9, 5 | Looks at the Far field first when she has not seen it for six hours, then works the field she believes has more ripe. A choice between two places on beliefs of different age |
| `05-bin-run.json` | Bin run | 5 | Takes 8 Wheat at the bunker and stores it at the bin. **Fails with no room once the bin is full**: a run that fails some of the time |
| `06-bin-run-guarded.json` | Bin run, guarded | 7 | The same, but stores at the bin only when she believes there is room for 8, else back at the bunker. Her guard against the world |
| `07-drop-off-round.json` | Drop-off round | 6 | 4 Wheat from the bunker to the drop-off, a short stay, then takes them back. **Fails with nothing found when the hopper took them** |
| `08-rounds.json` | Rounds | 5 | Looks in the storage room and the bunker, goes to Lookout Point, looks around, notes it, waits a little for her master, comes to him. Step kinds no run has been scored on |
| `09-bring-wheat.json` | Bring wheat | 5 | Takes 2 Wheat at the bunker and hands them over. Its end hangs on where her master is |
| `10-cane.json` | Cane | 5 | A quarter of an hour as Sugarcane at the cane patch, the cane to the bunker |
| `11-shear.json` | Shear | 5 | Shears from the storage room, a quarter of an hour as Shears at the sheep pen, wool to the bunker, the shears back. Untried: whether Work as gets her to use the shears is not known |
| `12-harvest-with-calls.json` with `12a-top-up.json`, `12b-put-away.json` | Harvest with calls, Top up, Put away | 6, 5, 5 | The harvest written with two called routines that take values |
| `13-patrol.json` | Patrol | 6 | Twice to Lookout Point and back to the Field with a look around at each, then up to three short works while she believes a crop ripe. Loops |

Import the called routines (`04a`, `12a`, `12b`) before the ones that call them.

## How to run them, for the scoring

- **In home mode.** A run as her task waits while she follows (0.26.8), and a following maid near her master is
  jumped toward him by TLM Personality.
- `01`, `02` and `03` as her routine for a day shift each: many runs for little effort. The others run once, a
  few times each, at moments spread through play.
- `05` as her routine until the bin is full and a few runs after; then empty the bin's Wheat and let it fill
  again. `06` the same way.
- `07` some runs with the lever one way and some with it the other.
- For `04`, leave her away from the Far field for a game day or more now and then.
- Nothing needs noting down: her outcome log has it. The simulator's guesses are written before the lines are
  read.

## Checking a change to these files

The check is not kept as a script: it is a few lines of Java over the mod's `ProgramJson.read`, `Checker.check`
(with a `Lookup` that knows the names above) and `Layout.fit` for grids 5, 6, 7 and 9, on the classpath
`planner/sim/build.sh` writes.
