# Core's test routines for the lead's new test world

Written 2026-12-09, when the lead removed the old world and asked on the channel (`m1796820019978-lead-os0z`) what to
build in the new one, for a set of routines, and for anything else wanted. This is Core's half: the parts of the mod
Planner's set (`planner/play-routines/`) doesn't reach. The two sets share one household: the same place names, and
no routine name used twice.

Each routine was read and checked with the mod's own code at 0.26.9 (`ProgramJson.read`, `Checker.check` with a
`Lookup` that knows the places, items and tasks below, `Calls.fill`, and `Layout.fit` for grids 5, 6, 7 and 9), alone
and together with Planner's sixteen: 0 errors, 0 warnings, every one fits a 9 by 9 grid. None has been run in a game
yet. `CheckRoutines.java` is the check (see the end).

## Places

Planner's nine, as in its README: `storage room`, `Field`, `bunker`, `Far field`, `bin`, `drop-off`, `Lookout Point`,
`cane patch`, `sheep pen`. Core's routines use `storage room`, `Field` and `bunker` too, and these ten more. Planner's
spacing holds for all of them: a place takes in every container within 8 blocks sideways and 4 up or down, and the
crops within 12, so keep different places' containers 10 or more blocks apart.

| Place | What stands there | For |
|---|---|---|
| `pantry` | A chest of food, two or more kinds, Bread the most; no Diamond | Test food, Test classes, Test fail items |
| `pond` | Water, 5 by 5 or more and 2 deep, with a TLM chair at its edge: TLM's Fishing sits on one to fish | Test fishing |
| `animal pen` | A fenced pen with two cows and two chickens, and a fence gate | Test animals (Breed, Milk) |
| `crank` | A Create hand crank driving a machine you can watch (a millstone with something to grind) | Test crank (Hand Crank) |
| `door end` | A small room reached only through the door course (below) | Test doors |
| `loft` | Up a ladder of 4 or more rungs, then a passage 1.5 blocks high | Test loft |
| `Far camp` | 150 or more blocks out, across a river (Create: Atmospherics' rivers count), with a bridge on one line and a shallow ford on another | Test river |
| `sealed room` | A room closed on every side: mark it from inside, then close it | Test fail ways (no_way) |
| `empty hut` | A hut with no container within 8 blocks sideways and 4 up or down | Test fail places (no_containers) |
| `Nether outpost` | A spot just through a Nether portal near the base | Test fail ways (other_dim) |

Also: a second kind of seeds (beetroot, or one of Pam's) in the storage room beside Planner's Wheat Seeds, for Test
classes. The door course: one passage, the only way to `door end`, through a wooden door, a copper door, a Create Deco
door, a Hearth & Timber sliding barn door, a FramedBlocks framed door and a Create: Stats & Power powered door you have
clearance for; an iron door on a side branch, which should stay a wall to her.

## The routines

`routines/`, one file a routine. Importing a routine that calls others (Shared… in the editor) brings those in first,
so the order doesn't matter, but the places must be marked before anything is imported (an import naming a place
the world lacks opens unsaved, with its problems marked).

| File | Name | Smallest grid | What it checks |
|---|---|---|---|
| `test-failures.json` | Test failures | 5 | Calls the four below in turn, then reports it's done |
| `test-fail-ways.json` | Test fail ways | 6 | Walks that fail: no_way (sealed room), other_dim (Nether outpost) |
| `test-fail-places.json` | Test fail places | 7 | no_containers (empty hut); place_gone (a place marked for the run, forgotten, then walked to) |
| `test-fail-items.json` | Test fail items | 9 | nothing_found, carries_none, nothing_left, with a Diamond that isn't there |
| `test-fail-work.json` | Test fail work | 9 | work_cant (Fishing with no rod), timeout (a Wait until that runs out: not a failure a Try takes, so an If reads it), bad_value (hours divided by zero) |
| `test-places.json` | Test places | 6 | Mark place for the run where she stands, and for a day where you stand; Place exists before and after Forget place |
| `test-sensors.json` | Test sensors | 7 | Reports hostiles in sight, health, food, the hour, rain, the season, favorability, master near |
| `test-memory.json` | Test memory | 9 | Her container memory (containers known, looked in ago, in containers, room at) and crop memory (ripe at, crops at, crops seen ago) |
| `test-classes.json` | Test classes | 7 | Item classes: 16 of `#c:seeds`, 4 of `#c:foods`, counts of each, put back with `taken` |
| `test-food.json` | Test food | 6 | A count worked out at the step (`8 - in_bag(Bread)`), behind the food sensor |
| `test-fishing.json` | Test fishing | 5 | Work as Fishing; `#minecraft:fishes` |
| `test-animals.json` | Test animals | 9 | Work as Breed; Work as Milk in a Try (work_cant without a bucket) |
| `test-crank.json` | Test crank | 5 | Work as Hand Crank (Maid Brain's own task) |
| `test-doors.json` | Test doors | 5 | Her way through every kind of door and back |
| `test-river.json` | Test river | 5 | A long walk across a river, and back |
| `test-loft.json` | Test loft | 5 | A ladder and a passage 1.5 blocks high |
| `test-loops.json` | Test loops | 6 | `loop_count` in a Repeat (1 to 3) and in a While held by its max (1 to 2) |
| `test-calls.json` | Test calls | 5 | Calls with text, number and true-or-false values (a number worked out at the call), and Return |
| `test-say.json` | Test say | 5 | Called by Test calls: takes text and a number |
| `test-guard.json` | Test guard | 5 | Called by Test calls: takes true or false, returns early on false |
| `test-shift.json` | Test shift | 9 | Meant as her routine for a work shift: food kept up (calls Test food), rain or farm |

How to run them:

- **Turn `wording.errands` off** in Maid Brain's config while running these (it takes effect at once). Every
  Report piece is otherwise worded by her AI: one pass of all of them is about 45 requests, and the fixed text with
  its value is what these are read by.
- Each report names what's expected ("Sealed room (expect no_way): no_way"); the others say what to compare with
  the world.
- What's in her hand matters: Test fishing needs a fishing rod in her main hand; Test fail work expects none; Test
  animals reports work_cant for milking without a bucket and milks with one.
- Test shift as her routine (Her routine), in home mode, for a work shift; the rest with Run once.

## The check

`CheckRoutines.java`, a few lines over the mod's routine package (pure Java). Its `Lookup` holds the household's
names: Planner's places and Core's, the items and item classes used, and her tasks. From the project root, with the
two jars the routine package needs (Gson and JetBrains annotations, from Gradle's cache):

```
javac -proc:none -d /tmp/rc -cp <gson.jar>:<annotations.jar> src/main/java/local/maidbrain/routine/*.java tools/play-routines/CheckRoutines.java
java -cp /tmp/rc:<gson.jar>:<annotations.jar> CheckRoutines tools/play-routines/routines planner/play-routines
```

It prints each routine's pieces, the smallest grid it fits, and every problem, then ALL OK or how many failed.
