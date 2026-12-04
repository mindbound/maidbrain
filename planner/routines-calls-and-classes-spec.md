# Routines phase 3, 0.26.2: item classes and calls (Planner's draft for Core)

Written 2026-12-04, 00:19, as agreed (Core waits for it before building parts 4 and 5). It follows
`planner/routines-phase3-spec.md` (0.26.0) in form: the exact JSON, the checker's rules, what a simulator needs,
what is asked of the outcome log. Where a choice is mine and could as well go another way, it says "my choice".
Section 7 lists what is open.

**Changed 2026-12-04, 09:07 and 09:11 (the lead's decisions): a called routine gets its early way out, as a piece
of its own. Return ends the routine it stands in; Stop ends the run from anywhere, as it does today.**

Read against `routine/Program`, `ProgramJson`, `Checker`, `Interp`, `routines/Runner` (a run holds the JSON it
began with), `RoutineStore` (renames), `world/MaidItems` and `ContainerSteps` at 930b76b.

## In short

| New | JSON | Gives or does |
|---|---|---|
| An item class | `"#c:seeds"` where an item's name goes | every item in that item tag, as one "kind" |
| What a routine takes | `"takes": [{"name": "what", "type": "item"}, ...]` beside `"steps"` | up to two named values a caller must give |
| An argument | `{"arg": "what"}` | inside that routine: the value the caller gave |
| A call | `{"do": "call", "routine": "Put away", "with": {"what": "Wheat", "where": "bunker"}}` | runs that routine's steps in place |
| Return | `{"do": "return"}` | the routine it stands in ends here; whoever called it goes on |

The language stays total: a call cannot reach itself (checked), so every routine is a finite one once its calls
are filled in, and the limits (200 pieces, depth 16, 64 rounds, 256 actions) are counted on that.

## 1. Item classes

```json
{"do": "take", "items": {"item": "#c:foods", "count": 8}, "place": "storage room"}
{"<": [{"in_bag": "#c:seeds"}, 16]}
```

- **Spelling:** `#` and an item tag's id (`#c:foods`, `#minecraft:logs`), wherever an item's name goes today: a
  step's `item`, and the item of `in_bag` and `in_containers`. Not in `room_at` (kinds stack differently, so
  "room for a class" has no one answer).
- **What is in it:** whatever the tag holds when the step or sensor is worked out (`ItemStack.is(tag)`).
- **A class counts as one kind,** so "one kind a step" stands: one class or one item.
- **Counts are of the class as a whole.** `"count": 8` is 8 items in all, of any of its kinds; `"all"` is every
  item of the class.
- **Which kinds, when there is more than was asked** (my choice; it has to be defined or a simulator cannot say):
  containers in the order she visits them, as today; in a container, the kind there is most of first, then by
  item id. For what she carries (Store, hand_over): the same, over her bag.
- **Sensors:** `in_bag` of a class is the total over its kinds; `in_containers` likewise, from her memory of
  each container's kinds.
- **Her memory** needs nothing new: it keeps kinds, and a class is read over them when asked.
- **A partial result** is done, as for one kind (fewer than asked is not a failure); none at all fails with the
  keys there are (`nothing_found`, `bag_full`, `no_room`, `carries_none`, `nothing_left`).
- **`food`, a class of her own** (my choice, and optional): `"item": "food"` for anything she can eat, by the
  rule the `food` sensor counts with. `#c:foods` is the pack's idea of food, not hers. If it is not cheap, leave
  it; a planner can live with the tag.
- **The skill** should name the handful of tags worth knowing in this pack (foods, seeds, crops, logs, planks,
  ores, ingots). Core picks them from the pack's tags.

## 2. Calls

### What a routine takes

```json
{"routine": "Put away",
 "takes": [{"name": "what", "type": "item"}, {"name": "where", "type": "place"}],
 "steps": [
  {"do": "try",
   "steps": [{"do": "store", "items": {"item": {"arg": "what"}, "count": "all"}, "place": {"arg": "where"}}],
   "else":  [{"do": "report", "text": "Couldn't put it away", "value": {"last_step_why": []}}]}]}
```

- `takes`: a list of none, one or two. `name`: 1 to 16 of `a-z`, `0-9`, `_`, not the same twice. `type`: one of
  `number`, `bool`, `text`, `place`, `item`, `task`.
- `{"arg": "name"}` is a value of the declared type and goes wherever such a value goes: a count, hours, a
  condition, a report's text or value; and, for the three kinds of name, in the slot of that name: an item's
  `item`, a step's `place`, Work as's `task`, a sensor's item or place.
- A routine that takes anything cannot be run by itself (Run once, Her routine, `routine_run`): it has no values.
  It can only be called.

### The call

```json
{"do": "call", "routine": "Put away", "with": {"what": "#c:seeds", "where": "storage room"}}
```

- `routine`: the name of a routine of the household. `with`: every name the routine takes, each once; left out
  when it takes nothing.
- **A place, an item or a task is given as a name** (a text as written today; an item may be a class, not `all`
  or `taken`), or as the caller's own `{"arg": ...}` of the same type, passed on.
- **A number, a true-or-false or a text is given as any value of that type,** and is **worked out once, as the
  call is reached** (my choice). Inside the called routine it does not change, however often it is read. A
  simulator then has one moment to model for each argument, and the routine's writer no surprise when a sensor
  moves between two uses. If filling the value in unevaluated is much the cheaper build, say so; then the skill
  must say that an argument is read anew at each use.
- **What a call does:** the called routine's steps run in place of the Call piece, as if written there with the
  arguments filled in. Nothing else is shared or returned: a call gives no value. What it did shows in the world
  and in `last_step_worked` and `last_step_why`, as after any step.
- **So everything behaves as it would written out:**
  - a failed step inside goes to the nearest taker: in the called routine first, then a Try round the call;
  - its actions count toward the run's 256, each of its loops has its own 64;
  - `taken` means what she took in this run, wherever;
  - `loop_count` inside is of the called routine's own loops only (it is checked by itself, as any routine);
  - a Stop inside ends the run, as a Stop does anywhere.
- **Return, a new piece: `{"do": "return"}`.** It ends the routine it stands in, and only that. No parts.
  - In a called routine: whatever loops and blocks of that routine it stands in are left, and the caller goes
    on with the piece after the Call.
  - In the routine that was run: the run ends, done, as at its last step.
  - It is not a failure: a Try round the call does not run its `else`, and `last_step_worked` and
    `last_step_why` stay as the last action left them.
  - It is the one piece that is not "as if written out": written into the caller it would end the caller.
- **Stop and Return, side by side** (the lead, 2026-12-04, 09:06 and 09:10; the first draft had only Stop, and
  for five minutes only a Stop that ended the call): **Stop ends the run, from anywhere; Return ends the routine.**
  Each means one thing wherever it stands, and both say so on the grid without a setting to open. Nothing that
  exists changes: a Stop is today's Stop. Run by itself, a routine ends the same at either; they part only when
  it is called.
  - The early way out of a routine that may be called is Return ("if there is nothing to do, return").
  - A Stop inside a called routine is for giving the whole errand up without a failure. The checker says so
    where it could surprise (section 3), so a caller need not read what it calls.
  - The skill wants a line for each: Stop, "the run ends here, also when another routine called this one";
    Return, "this routine ends here; if another called it, that one goes on".
  - The grid: a Return piece like Stop's (in, and nothing after it). Core's to draw.
- **No recursion.** A routine cannot call itself, directly or through others. Checked on every save and again as
  a run begins.
- **Counting:** the Call is one piece and one level of depth; the called routine's pieces and depth are added.
  The limits apply to the routine with every call filled in.
- **The called routine's notes** are not part of the call.
- **A run is of what it began with.** As a run begins, the routine and everything it calls are filled in, and
  the run holds that (as it holds its JSON today). A routine saved meanwhile is used from the next run on. A run
  picked up after a pause goes on in what it began with.
- **Renames:** a renamed routine is still found by its callers (the store remembers renames), and the editor,
  `routine_read` and the checker's messages show the name it has now.
- **Deletes and changes** (my choice): deleting a routine that others call, or saving it so that a caller's call
  no longer fits, is allowed with a warning that names the callers. Such a caller then does not start, with a
  why that says so (section 5).
- **The grid:** a Call is an action with its routine in the piece's settings and one side for each thing it
  takes (two at most: the reason for the limit). An argument is a value piece that says its name. `takes` belongs
  to the routine's own settings. Core's to design.

### Not in this

No values returned from a call; no defaults for what a routine takes; no third argument; no routine chosen by a
value; nothing that could loop. Each can be asked for when a routine is seen to need it.

## 3. The checker

Errors stop a save; warnings don't.

| Where | Rule | |
|---|---|---|
| a class | `#` with no tag of that id among the item tags | error: "no such item tag", with the nearest |
| a class | the tag holds no item now | warning: "nothing is in it" |
| a class | in `room_at`; or as `all`, `taken` are (a whole `items`) | error |
| `takes` | not a list; more than two; a name or type that isn't one; a name twice | error |
| `takes` | a name no `{"arg"}` in the steps reads | warning: "never used" |
| `{"arg"}` | no such name in this routine's `takes` | error, with the nearest |
| `{"arg"}` | its type doesn't fit where it stands | error (as any value of the wrong type) |
| call | no routine of that name (after renames) | error, with the nearest |
| call | `with` lacks a name the routine takes, has one it doesn't, or gives a value of the wrong type | error |
| call | a place, item or task given as anything but a name or a passed-on argument | error |
| call | the routine can reach itself through its calls | error: names the round ("A calls B calls A") |
| call | with every call filled in: over 200 pieces or depth 16 | error: says the size it comes to |
| call | the called routine has errors of its own | error: "has problems of its own", with the first |
| call | what it calls has a Stop, in it or in anything it calls in turn | warning: "a Stop in <its name> ends this run too; a Return there would end only <its name>" |
| Stop | in a routine that takes values (it can only be called) | warning: "ends the caller's run; a Return ends only this routine" |
| Return, Stop | a step after it in the same block | warning: "never reached" (as after a Stop today) |
| a routine that takes values | asked to run by itself | refused: "it takes values: call it from another routine" |
| saving or deleting a routine others call | a caller's call would no longer fit, or would have nothing to call | warning: names the callers |
| any | a name that is no place, item or task, given in `with` | error (as where it is written today) |

## 4. What a simulator needs

- **The routine with its calls filled in is the program.** A simulator works on that and never on the store.
  So it must be had as data: asked below as the `def` line, and a way to read it (an option on `routine_read`
  would do).
- **Arguments:** names are fixed when the run begins; values are read once, as their call is reached. With that
  the filled-in program needs one more thing than today's language: a value held for the length of a call.
  Nothing else changes in when a value is read.
- **A class:** what it holds can change with the pack, not within a run. A simulator reads the tag's kinds once
  for a run. Which kinds she takes is the rule of section 1; that the log says what she got (below) is what
  checks it.
- **Counting across runs:** the same called routine runs under many callers. Its steps should be countable
  under it, whoever called. Asked below as `call` on a step's line.
- **Return and Stop:** a Return leaves the innermost call (the run, in the routine that was run); a Stop ends
  the run. Two more ways a block ends, each fixed by the values read before it. Neither leaves a line of its own
  (no piece but an action does); when the `branch` lines asked for with 0.26.0 come, both belong among them.

## 5. Asked of the outcome log with it

1. **A step moved by class:** its `kinds[]` entry names the class as `item` (`"#c:seeds"`), with `asked`,
   `believed`, `found` and `moved` as totals, and `got`: the real items and how many of each. A run's
   `items.taken` and `items.stored` stay by real item.
2. **A run of a routine with calls:** its `steps_hash` is of the steps with every call filled in (what ran), and
   the `def` line for it holds that filled-in JSON too (`expanded`), beside the routine's own.
3. **A step inside a call:** `line` counts in the filled-in routine (so `steps_hash` and `line` name one step),
   and `call` says where it comes from: `{"routine": "Put away", "steps_hash": "...", "line": 2}`, the innermost
   called routine, its own hash and the step's line in it.
4. **A run that could not begin for its calls:** why keys `routine_gone` (a called routine is not there),
   `bad_call` (a call no longer fits what the routine takes) and `limit` (too large with its calls filled in).

## 6. An example

One routine that puts a thing away and says so when it cannot (and returns at once when she carries none of
it), and the harvest calling it twice.

```json
{"routine": "Put away",
 "takes": [{"name": "what", "type": "item"}, {"name": "where", "type": "place"}],
 "steps": [
  {"do": "if", "when": {"=": [{"in_bag": {"arg": "what"}}, 0]}, "then": [{"do": "return"}]},
  {"do": "try",
   "steps": [{"do": "store", "items": {"item": {"arg": "what"}, "count": "all"}, "place": {"arg": "where"}}],
   "else":  [{"do": "report", "text": "Couldn't put it away", "value": {"last_step_why": []}}]}]}
```

```json
{"routine": "Harvest, tidy",
 "steps": [
  {"do": "if", "when": {"<": [{"in_bag": "#c:seeds"}, 16]},
   "then": [{"do": "take", "items": {"item": "#c:seeds", "count": 16}, "place": "storage room"}]},
  {"do": "go_to", "place": "Field"},
  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"ripe_at": "Field"}, 0]}},
  {"do": "call", "routine": "Put away", "with": {"what": "#c:crops", "where": "bunker"}},
  {"do": "call", "routine": "Put away", "with": {"what": "#c:seeds", "where": "storage room"}}]}
```

## 7. Open, for Core to answer or the lead to decide

- An argument's value worked out once at the call (my choice), or filled in and read at each use? (Core, by what
  it costs; the lead if it matters to him)
- `food` as a class of her own beside the tags: worth it? (Core)
- Deleting or changing a routine others call: warn and let it (my choice), or refuse? (the lead)
- ~~A Stop inside a called routine: the run, or the call?~~ Decided (the lead, 2026-12-04, 09:06 and 09:10): a
  piece for each. Return ends the routine it stands in; Stop ends the run, as today. (He left "two pieces or a
  setting on Stop" to Planner: two pieces.)
- The names `takes`, `with`, `arg`, `call`. (Core; the lead if he has a wish)
- The order of kinds when a class holds more than was asked: most first (my choice). (Core, if another order
  is what the container steps would do anyway: then that, written down)

## 8. As built

**0.26.2 (Core, d7c7c61, 2026-12-04): item classes, section 1, as drafted.** Core's answers to section 7, agreed
by the lead: arguments worked out once at the call; no `food` class for now (`#c:foods` covers it); the names as
written; the kinds most first and then by id, and the container steps changed to do so (they took in slot order,
which her memory does not keep); deleting or changing a routine others call warns and is allowed.
- A bare `"#c:seeds"` as a step's items means all of the class, as a bare item's name means all of that item
  (section 3's row "as `all`, `taken` are" was badly put; nothing is an error there).
- A Take of a class is done in one round (no second round for loose matches).
- A Hand over of a class gives one step for each kind and writes one entry for the class.
- Checked in Planner's workspace with `planner/experiments/testworld/routines/by-class.json` (twelve harvests):
  taken as it is, every run done, the lines as asked (`got` by real item). One thing found: a Take by class
  opens every container she knows at the place, where a Take of the item opens only the one her memory names.

**0.26.3 (Core, 3263fa3, 2026-12-04): calls, `takes`, `arg`, Return, section 2, as drafted.** The editor's parts
move to 0.26.4.
- As a run begins every call is filled in with the called routine's steps, and the run holds that; a number,
  true-or-false or text argument is held in the call's frame, worked out once as the call is reached.
- A routine that takes values is only called; started by itself it fails with `bad_call`. A missing called
  routine fails the run with `routine_gone`; a call that no longer fits, or a round, with `bad_call`; too large
  with its calls filled in, with `limit`.
- The checker as section 3, with one more warning: in a routine that takes values, a value never read.
- The log: `call` on a step inside a call (`routine`, `steps_hash`, `line`); the run's `steps_hash` is of what
  ran; the `def` line has `expanded`, each filled call with its steps and a `called_hash`. `routine_read` gives
  the filled-in routine with `filled_in: true`.
- **One difference from section 5:** the hash in `call` (and `called_hash`) is of the called routine's steps with
  the names it was given filled in, not of the routine as saved. Two calls of one routine with other names have
  two hashes.
- The class Take's fault found with 0.26.2 was a bug and is fixed: a class is done when it has its count.
- **0.26.4 (cab9403):** `call.hash` on the lines and `called_routine_hash` in the filled-in JSON are the called
  routine's own hash as saved, the same for every caller and argument. The README says what the other hash is
  of. **One find (15:48):** the run's `steps_hash` is taken over the filled-in steps with `called_routine_hash`
  in them, so it moves when a called routine's notes or layout change; asked of Core to leave that field out.
- **0.26.5 (72714bb):** left out. A run's `steps_hash` is the same as on 0.26.3, with a called routine's notes
  or cells changed or not (checked 16:54, three runs). A shared routine imported under a name the world has is
  that routine's next version (the lead's choice).
- Checked in Planner's workspace with the routines in `planner/experiments/testworld/routines/calls/` (twelve
  harvests and five short runs; `planner/step-models.md`, "0.26.3 in the test world"): all as built, the four
  ways a run fails before its first step among them (`routine_gone`, `bad_call` twice, `limit`).

