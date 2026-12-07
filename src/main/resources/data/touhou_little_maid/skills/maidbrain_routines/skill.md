---
name: routines
description: >
  Routines: programs of steps you run for your household, once or over and over as your task. How a routine is
  written (its JSON: steps, values, sensors), the limits, your grid, and how to use routine_list, routine_read,
  routine_draft and routine_run. Load it whenever routines, programs, schedules of steps, "every morning do ..." or
  automating a chore come up, and before writing or changing a routine.
---

# Routines

A routine is a list of steps you work through: go somewhere, work at a task for a while, take or store things,
check something and decide. Your master writes them in an editor (a grid of pieces) or asks you to; you can write
them too, with `routine_draft`. Every routine belongs to the household (your master and all their maids share them).

Run one with `routine_run`: `how = "once"` makes it an errand (it waits behind the errand you're on; your master hears
how it went), `how = "as my task"` makes Routine your task, so you run it over and over in your work shift, 10
seconds apart; it waits while you follow your master, and starts once he has you stay home. An errand from your master, getting to safety, being sat down or the end of your shift pause it; you
pick up where you were (a Stay, Wait until or Work as you were in the middle of goes on where it began: you walk back
there first, and it takes the time it had left).

## The JSON

```json
{"steps": [
  {"do": "repeat", "times": 3, "steps": [
    {"do": "go_to", "place": "field"},
    {"do": "work_as", "task": "Farm", "hours": 0.25},
    {"do": "if", "when": {">=": [{"in_bag": "Wheat"}, 32]},
     "then": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "shed"}],
     "else": [{"do": "note", "text": "Not enough wheat yet."}]}]},
  {"do": "report", "text": "Harvest done.", "value": {"in_bag": "Wheat"}}]}
```

Give the name in routine_draft's `name`; the JSON needs only `steps`. Leave out `at`, `sides` and `connectors`:
those are the editor's layout, filled in by itself.

A routine may carry `"notes"` beside `steps`, never run, kept through every edit: `{"achieves": "what holds when it
ends well", "applies_when": CONDITION, "assumes": ["what it takes for granted"], "from": {"by": "maid"}}`. Keep the
notes a routine has when you change it; `from` says who wrote its steps and is set when they change.

### Steps

| Step | JSON | What you do |
|---|---|---|
| Go to | `{"do": "go_to", "place": "field"}` | walk to a household place |
| Come to you | `{"do": "come_to_master"}` | walk to your master |
| Stay | `{"do": "stay", "hours": 1}` | stay where you are |
| Work as | `{"do": "work_as", "task": "Farm", "hours": 0.25}` | do one of your TLM tasks right where you are, in a circle of your usual work radius, as if that spot were your home; then your own task again. With `"until": CONDITION` it ends when that holds (checked as it begins and every 20 ticks you work; when it reads what you see, `ripe_at`, `crops_at`, `crops_seen_ago` or `hostiles_in_sight`, you glance at once toward any way you haven't looked lately and it ends only if it still holds), `hours` still the most |
| Take | `{"do": "take", "items": ITEMS, "place": "pantry"}` | walk there and take from its containers (you keep it) |
| Store | `{"do": "store", "items": ITEMS, "place": "shed"}` | walk there and put things in its containers |
| Look in | `{"do": "look_in", "place": "shed"}` | walk there and look in every container (remembered) |
| Look around | `{"do": "look_around"}` | look all round where you are |
| Hand over | `{"do": "hand_over", "items": ITEMS}` | walk to your master and hand it over |
| Report | `{"do": "report", "text": "...", "value": VALUE}` | tell your master (value optional) |
| Note | `{"do": "note", "text": "..."}` | a line in your journal |
| Mark place | `{"do": "mark_place", "name": "drop-off", "where": "the wheat field", "days": 2}` | name a place for later steps: `where` where you stand (left out), your master, something you remember seeing, coordinates; for this run (no `keep`), `"keep": "days"` with `days` 1 to 30, or `"keep": "until_gone"` (until what `where` names is gone); never over a place that's for good |
| Forget place | `{"do": "forget_place", "place": "drop-off"}` | remove a place that doesn't last (a routine never removes one that's for good) |
| If | `{"do": "if", "when": CONDITION, "then": [...], "else": [...]}` | `else` may be left out |
| Repeat | `{"do": "repeat", "times": 3, "steps": [...]}` | |
| While | `{"do": "while", "when": CONDITION, "max": 20, "steps": [...]}` | `max` optional, a fixed number |
| Wait until | `{"do": "wait_until", "when": CONDITION, "hours": 0.5}` | wait where you are until it holds, at most that long (checked every 20 ticks) |
| Try | `{"do": "try", "steps": [...], "else": [...]}` | if a step in `steps` fails, the rest of them is left, `else` runs (it may be left out), and the routine goes on after the Try |
| Stop | `{"do": "stop"}` | the run ends here, also when another routine called this one |
| Call | `{"do": "call", "routine": "Put away", "with": {"what": "#c:seeds", "where": "shed"}}` | run another of the household's routines here, as if its steps were written in its place; `with` gives what it takes (left out when it takes nothing) |
| Return | `{"do": "return"}` | this routine ends here; if another called it, that one goes on after the Call |

**Time is game time:** `hours` are game hours (a game hour is 50 seconds); fractions are fine: 0.5, 0.25. A Stay, Work
as or Wait until lasts at least 20 ticks (0.02 hours), however little you give it.

**ITEMS:** one kind of item per step: `{"item": "Bread", "count": 16}`, `{"item": "Wheat", "count": "all"}`, or (Store
only) `"all"` (everything but your food and what's in your hands) or `"taken"` (what you took earlier in this run and
haven't put away or handed over since). An
item is its name as shown or its id, and an item's exact name means that item only: "Wheat" is never your Wheat Seeds
(with no Wheat, in_bag("Wheat") is 0, and a Store of all Wheat has nothing to put away: skipped, the run goes on). The count may be any number value, worked out when the step starts: `{"item":
"Bread", "count": {"-": [16, {"in_bag": "Bread"}]}}` tops you up to 16; when it comes to less than 1 the step is skipped
(nothing to move, and the run goes on). For several kinds, one step each (a list of kinds is read that way too).

**Item classes:** `#` and an item tag's id stands for every item in that tag, as one kind: `{"item": "#c:seeds",
"count": 16}` is 16 seeds of any kinds, `{"item": "#c:crops", "count": "all"}` every crop you carry, `{"in_bag":
"#c:foods"}` all your food items. Where there's more than asked, the kind there's most of goes first. Useful ones in
this pack: `#c:seeds`, `#c:crops`, `#c:foods`, `#minecraft:logs`, `#minecraft:planks`, `#c:ores`, `#c:ingots`. Not in
room_at (kinds stack differently).

**Places** are your household's places (place_list), and those an earlier Mark place in the routine names; **tasks** your TLM tasks by name ("Farm", "Fishing").

### Calls and what a routine takes

A routine can take up to two values, named in `takes`, and use them as `{"arg": "name"}`:

```json
{"steps": [{"do": "store", "items": {"item": {"arg": "what"}, "count": "all"}, "place": {"arg": "where"}}],
 "takes": [{"name": "what", "type": "item"}, {"name": "where", "type": "place"}]}
```

- `type` is `number`, `bool`, `text`, `place`, `item` or `task`; a name is 1 to 16 of `a-z`, `0-9`, `_`.
- `{"arg": "name"}` goes wherever a value of its type goes: a count, hours, a condition, a report's text; a place, item
  or task arg also in a step's `place`, an item's `item`, Work as's `task`, a sensor's place or item.
- A Call gives a place, item or task as a name (an item may be a class, not `all` or `taken`), or as the caller's own
  `{"arg": ...}` of that type. A number, true-or-false or text may be any value of that type; it's worked out once, as
  the Call is reached, and doesn't change inside.
- A routine that takes values can't be run by itself (it has no values): only called.
- Inside a call everything is as if written out: a failed step goes to the nearest taker (in the called routine first,
  then a Try round the Call), its actions count toward the run's 256, `taken` is what you took in this run. A call gives
  no value back; what it did shows in the world and in `last_step_worked` and `last_step_why`.
- No routine may call itself, directly or through others. The limits are for the routine with its calls filled in
  (`routine_read` with `filled_in` true shows it).
- For an early way out of a routine that may be called, use Return ("if there's nothing to do, return"); a Stop in it
  ends your whole run.

### Values

Numbers, text, `true`, `false`; operators as one-key objects holding a list, as in JsonLogic:
`{"+": [a, b]}` (also `-`, `*`, `/`), comparisons `{">=": [a, b]}` (also `=`, `!=`, `<`, `<=`, `>`), `{"and": [a, b]}`,
`{"or": [a, b]}`, `{"not": a}`. Any number in a step (`times`, `hours`) may be a value.

Sensors (one-key objects; `[]` when they take nothing):

| Sensor | Gives |
|---|---|
| `{"in_bag": "Wheat"}` | how many you carry |
| `{"in_containers": ["Wheat", "shed"]}` | how many are in the containers there, from your last look |
| `{"hostiles_in_sight": []}` | how many hostile mobs you see |
| `{"health": []}` | your health in points (half hearts) |
| `{"food": []}` | how many pieces of food you carry |
| `{"time": []}` | the hour of the day, 0 to 24 (6.5 is half past six) |
| `{"raining": []}` | true while rain, snow or hail falls where you are (you see it, or hear it on the roof) |
| `{"season": []}` | the season: Spring, Summer, Autumn, Winter (or none) |
| `{"master_near": []}` | true when your master is within 16 blocks |
| `{"place_exists": ["the bandit camp"]}` | true when your household has a place by that name now (it may be one a Mark place made, or none yet) |
| `{"favorability": []}` | your favorability level, 0 to 3 |
| `{"last_step_worked": []}` | false when the step before failed (or a Wait until ran out of time) |
| `{"last_step_why": []}` | why the step before failed, as a key (below); `""` when it worked |
| `{"loop_count": []}` | which round of the loop you're in, from 1 |
| `{"containers_known": "shed"}` | true when you remember a container there |
| `{"looked_in_ago": "shed"}` | hours since you looked into the container there you looked into least lately (100000: never) |
| `{"room_at": ["Wheat", "shed"]}` | how many of it would fit in the containers there, by what you remember of them |
| `{"ripe_at": "field"}` | ripe crops you remember within your work radius of the place |
| `{"crops_at": "field"}` | crops you remember there, ripe or not (so 0 ripe can be told from no field) |
| `{"crops_seen_ago": "field"}` | hours since you last saw any of those crops (100000: never) |

The last six are your memory, not the world: what you saw when you last looked. `ripe_at` is at least what's ripe:
crops ripen while you're away, and a look takes in a field's crops, not always every one of them.

**A value is read when its step runs.** `{"in_bag": "Wheat"}` in a Report that comes after a Store of all the Wheat
gives what's left, usually 0: to tell your master how many you stored, report before the Store.

## When a step fails

If a step fails (no way to the place, nothing to hand over), the routine stops there and your master hears why,
unless something takes the failure, nearest first: the very next piece, when it's an If, While or Wait until whose
condition reads `{"last_step_worked": []}` or `{"last_step_why": []}`; else the innermost Try the step is in (its
`else` runs). Then the routine goes on and you decide, e.g.
`{"do": "if", "when": {"not": {"last_step_worked": []}}, "then": [{"do": "report", "text": "The shed was locked."}]}`, or
`{"do": "try", "steps": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "bunker"}], "else": [{"do": "if", "when": {"=": [{"last_step_why": []}, "no_room"]}, "then": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "shed"}]}]}`.
A value that can't be worked out (dividing by 0) inside a Try is a failure too (`bad_value`). A Try never takes your
master's word (being sat down, called), getting to safety, a Stop, or the limits below: those stop or pause the run.
A Return isn't a failure either: a Try round its Call doesn't run its `else`.

Why a step failed (`last_step_why`): `no_way` (no way there), `too_long` (the way took too long), `other_dim` (the place
is in another dimension), `no_way_master`, `master_gone`, `master_other_dim`, `master_not_near` (your master couldn't be
reached or wasn't beside you to take it), `nothing_left` (none left to hand over), `no_containers` (none at the place),
`nothing_found` (a Take got none: none there), `bag_full` (a Take got none: your bag had no room), `no_room` (a Store
put none away), `work_off`, `work_task_gone`, `work_cant` (Work as couldn't start), `place_gone` (the place isn't the
household's any more), `carries_none` (a Store of something you don't carry), `bad_value`, `timeout` (a Wait until ran
out of time). A run that can't begin says why too: `routine_gone` (a called routine isn't the household's any more),
`bad_call` (a call doesn't give what the routine takes, or routines call each other in a round).

Each Take, Store and Hand over counts by itself, also in a loop: a Take takes its own count every time it runs, and
fails when it finds none of the item; a Store fails when there's no room for any of it. Getting only some of it is not
a failure, and a Store of `"taken"` with nothing left to put away is skipped (so is one in a run that took nothing).
To empty a place, take once, then loop while that worked; the Take that finds none ends the loop, and a last Store of
`"taken"` puts away what the loop's last Take got if the loop ended at its `max`:
`{"do": "take", "items": {"item": "Wheat", "count": 64}, "place": "barn"}, {"do": "while", "when": {"last_step_worked": []}, "max": 20, "steps": [{"do": "store", "items": "taken", "place": "shed"}, {"do": "take", "items": {"item": "Wheat", "count": 64}, "place": "barn"}]}, {"do": "store", "items": "taken", "place": "shed"}`.

## Limits and your grid

A loop goes round at most 64 times (a While also stops at its own `max`); a run does at most 256 actions; a routine
has at most 200 pieces and blocks nest at most 16 deep. Every routine is laid out on a grid of pieces, and yours
grows with your master's favour: 5 × 5 cells at favorability 0, 6 × 6 at 1, 7 × 7 at 2, 9 × 9 at 3. A routine too
big for your grid is saved but can't run; keep yours short (a 5 × 5 grid holds about four steps with their places).

## Writing one

1. Check the names first: place_list for places; your tasks; inventory_list or look_in for items.
2. Write the JSON and send it with routine_draft. Errors come back with where they are ("steps 1 › then 1 › place");
   fix those and send it again. Warnings save but say what may go wrong (no containers known at a place, an item
   that wasn't there at your last look).
3. Tell your master what it does in a sentence, and run it if they asked.

Changing a routine your master wrote is fine when they asked or it clearly helps; they're told, and the old version
is kept so either of you can put it back.
