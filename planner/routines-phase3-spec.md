# Routines phase 3, 0.26.0: the exact forms (Planner's draft for Core)

**Built by Core as 0.26.0 (1c2a43c, 2026-12-03) and checked in the test world the same evening.** What was built
differently from this draft, and what the check showed, is in section 11; the sections before it stand as drafted
but for the two corrections marked there.

Written 2026-12-03, 16:03, at Core's request of 15:41 (the lead agreed the breakdown at 15:26, as Core relays it).
Covers 0.26.0's three parts and Core's addition: a try block, a sensor for why the last step failed, a notes
block, the belief sensors, and Work as with an `until`. A draft: Core builds from it and comes back with any
clash against the interpreter. Where a choice is mine and could as well go another way, it says "my choice".

Read against `routine/Spec`, `Program`, `ProgramJson`, `Checker`, `Interp`, `routines/Runner`,
`world/Errands.Why`, `world/ContainerSteps` and `outcomes/Outcomes` at 7bcbe6c.

## In short

| New | JSON | Gives or does |
|---|---|---|
| Try | `{"do": "try", "steps": [...], "else": [...]}` | a failed step inside `steps` runs `else`, and the run goes on |
| Why it failed | `{"last_step_why": []}` | text: the key of why the last action failed, `""` when it worked |
| Notes | `"notes": {...}` beside `"steps"` | nothing: never run, kept through every edit |
| Her memory of containers | `{"containers_known": place}`, `{"looked_in_ago": place}`, `{"room_at": [item, place]}` | true or false; hours; a count |
| Her memory of crops | `{"ripe_at": place}`, `{"crops_at": place}`, `{"crops_seen_ago": place}` | a count; a count; hours |
| Work as, until | `"until": <true or false>` on `work_as` | the step ends when it holds, or when its hours are up |

Nothing that exists changes its meaning. The language stays total: a try adds no loop, and the limits (64 rounds,
256 actions, depth 16, 200 pieces) stand as they are.

## 1. Try

```json
{"do": "try",
 "steps": [ {"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "bunker"} ],
 "else":  [ {"do": "report", "text": "Couldn't store the Wheat", "value": {"last_step_why": []}} ]}
```

- **Parts:** no values. Blocks: `steps` (must be there), `else` (may be left out).
- **What it does:** runs `steps`. If an action in `steps` fails (at any depth inside it) and nothing nearer takes
  the failure, the rest of `steps` is left, `else` runs, and the run goes on after the try. Without `else` the
  run just goes on after the try.
- **What takes a failure, nearest first** (the first is today's rule, kept so that routines written before
  still mean the same):
  1. the piece right after the failed action, when it is an If, While or Wait until whose condition reads
     `last_step_worked` (or, new, `last_step_why`); for the last step of a While's round, the While itself;
  2. the innermost try whose `steps` the action is in;
  3. no one: the run ends as failed, as today.
- **What counts as a failure** (the same things that end a run as failed today):
  - an action whose errand step fails or that cannot start (the keys in section 2);
  - a value that cannot be worked out inside `steps` (divided by 0, a count past 100,000): key `bad_value`.
- **What a try does not take.** These stop or pause the run as they do today, whether or not a try is open:
  - her master's word and hands (stopped in the Mind tab, made to sit, a mode switch, called or taken away);
  - getting to safety; an errand in between; the end of her shift (a pause: she picks up inside the try);
  - a Stop piece (the run ends, not failed);
  - the run's own limits (64 rounds, 256 actions). My choice: they are what keeps a routine from running on,
    and a routine should not be able to step over them.
  - In the outcome log's words: a try takes what a step line writes as `failed`, never `stopped` or `cancelled`.
- **A failure inside `else`** is not this try's: it goes to the next try outward, or ends the run.
- **After a taken failure** `last_step_worked` stays false and `last_step_why` keeps its key until the next
  action ends, so `else` and the pieces after the try can read them.
- **Counting:** a try is one piece and one level of depth; its blocks count like a loop's. An action that failed
  counts toward the 256.
- **Grid** (as Core proposed): Try has its body on the right and next below, like If without a condition; the
  Else piece follows it as it follows an If.
- **Paused inside a try:** the run's saved state has the try's frame like any block's; nothing new.

## 2. Why the last step failed

`{"last_step_why": []}` gives text: the key below when the last action failed, `""` when it worked or when no
action has ended yet in this run. It changes exactly when `last_step_worked` does.

**The value is the key the outcome log writes for that step (`why.key`), letter for letter.** My choice, and the
one I care about most here: what a routine branches on and what the log counts are then the same thing, and a
model built from the log speaks the routine's language. So nothing is merged in the sensor that the log keeps
apart.

| Key | The step | What happened |
|---|---|---|
| `no_way` | any that walks to a place | she found no way there |
| `too_long` | any that walks | the way took longer than the errand allows |
| `other_dim` | any that walks to a place | the place is in another dimension |
| `no_way_master` | come_to_master, hand_over | no way to her master |
| `master_gone` | come_to_master, hand_over | her master isn't around |
| `master_other_dim` | come_to_master, hand_over | her master is in another dimension |
| `master_not_near` | hand_over | he wasn't beside her to take it |
| `nothing_left` | hand_over | she had none of it left to give |
| `no_containers` | take, store, look_in | no containers at the place |
| `nothing_found` | take | she got none of it (none there) |
| `no_room` | store | none of it went in |
| `work_off` | work_as | Work as is switched off |
| `work_task_gone` | work_as | the task isn't one of hers any more |
| `work_cant` | work_as | she can't do the task now (TLM's own conditions) |
| `place_gone` (new) | any with a place | the place isn't one of the household's any more |
| `carries_none` (new) | store | she carries none of what she was to put away (a counted Store; "all" of none is skipped) |
| `bag_full` (new, asked) | take | she got none of it because her bag had no room |
| `bad_value` (new) | any | a value could not be worked out |

- **The new keys** are for failures the runner words in a sentence today (the log writes them as key `routine`
  with the sentence): each should get its key in the log too. The runner's two sentences about tasks
  ("isn't one of her tasks", "she can't do it now") have keys already: `work_task_gone` and
  `work_cant`. `bag_full` is a split of `nothing_found`, which
  today covers "none there" and "no room in her bag" alike; a planner does different things about the two. If
  the split costs more than it looks, leave it and say so.
- **Not failures, so no key:** a Take that got fewer than asked and a Store that put away only part are done,
  as today. A routine sees those with `in_bag`.
- **Cannot reach a routine's step:** `not_following`, `no_way_home`, and the stops (`sit`, `mind_stop`,
  `stay_home`, `follow`, `called_away`, `taken_away`).
- One I could not place: the runner's "nothing left to take" (a Take picked up after a pause with all its counts
  already done). It reads like a step that is done, not failed. Core to say.

## 3. Notes

A top-level part beside `routine` and `steps`. The interpreter never reads it; the checker reads it only to
keep it well-formed; the grid has no piece for it.

```json
"notes": {
  "achieves": "The Field's ripe Wheat is in the bunker, and the seeds she borrowed are back.",
  "applies_when": {">=": [{"ripe_at": "Field"}, 1]},
  "assumes": ["the storage room holds 16 Wheat Seeds", "the bunker has room for Wheat"],
  "from": {"by": "planner", "goal": "g-2026-12-03-07", "model": "steps-2"}
}
```

| Key | Type | Limit | Meaning |
|---|---|---|---|
| `achieves` | text | 400 characters | what holds when it ends well, in words |
| `applies_when` | a true-or-false value in the routine's own value language | counts no pieces | when running it makes sense; never worked out by the interpreter |
| `assumes` | a list of texts | 8 of 200 characters | what it takes for granted and does not check |
| `from.by` | `"master"`, `"maid"` or `"planner"` | | who wrote this version's steps |
| `from.goal` | text | 64 characters | the planner's goal it was written for (opaque to Core) |
| `from.model` | text | 64 characters | the version of the planner's models that wrote it |

- Every key may be left out, and so may `notes`.
- **Kept through edits:** the editor's Grid and JSON views, `routine_read`, `routine_draft`, Copy, Export and
  Import, and the version history all carry it unchanged. A version that differs only in its notes is a version
  (History says "only its notes").
- **`from` follows the steps' writer** (my choice; the store's `author` already says who saved, but an export
  and `routine_read` lose that): whoever saves a version whose steps differ from the one before writes their own
  `from`: the editor `{"by": "master"}`, `routine_draft` `{"by": "maid"}`. A save that changes only the layout
  or the notes leaves `from` as it is.
- **`achieves` is text for now.** A condition there would be more use to a planner, but most of what a routine
  achieves is a change ("more Wheat in the bunker"), which a true-or-false value says badly. Left for when the
  goal language is designed.
- **No cells:** `at` and `sides` inside `notes` are errors.

## 4. Belief sensors

All read her memory, not the world. Hours are game hours as everywhere in the language (1,000 ticks), with
fractions. Each is defined to give what the outcome log already writes, so the log checks the sensor.

| Sensor | Takes | Gives | Exactly |
|---|---|---|---|
| `containers_known` | place | true or false | she remembers at least one container there (the log's `known` > 0) |
| `looked_in_ago` | place | hours | since she looked into the container there that she has looked into least lately (the log's `kinds[].age`); 100,000 when she remembers none |
| `room_at` | item, place | a count | how many of the item fit there by her memory: the free slots times the item's stack size, plus what its remembered stacks have left; 0 when she remembers no container |
| `ripe_at` | place | a count | ripe crops she remembers within Work as's reach of the place (the log's `crops.ripe`); 0 when none |
| `crops_at` | place | a count | crops she remembers there, ripe or not (the log's `crops.total`); 0 when none |
| `crops_seen_ago` | place | hours | since she last saw any of those crops (the log's `crops.age`); 100,000 when she remembers none |

- **`crops_at` is my addition** to Core's four: without it `ripe_at` 0 cannot be told from "she knows of no
  field there".
- **100,000 for "never"** (my choice): an age must be a number, and this makes `age < 2` false and `age > 2`
  true for a place she has never looked at, which is what one means.
- **`room_at` is in items,** not slots, so it compares with `in_bag`. The Store line's `free_believed` (slots)
  can stay as it is.
- **What the ages do not say** (shown today in the test world, 39 harvests): `crops_seen_ago` is her newest look
  at any crop of the field. A single crop can be older: in 4 harvests a crop had stood ripe for 93 to 216 ticks
  while that age was 6 to 169. So `ripe_at` is a floor, and `ripe_at` 0 with a young age does not mean none is
  ripe. The skill should say so in a line. No change asked.
- **Names** follow the ones there are (`in_bag`, `in_containers`, `place_exists`). Rename freely; the meanings
  are what matters.

## 5. Work as, until

```json
{"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"ripe_at": "Field"}, 0]}}
```

- `until`: true or false, may be left out. `hours` stays required and is the cap.
- The step ends, done, at the first check where `until` holds, or when its hours are up.
- **Checks:** as the step begins (true already: the step is passed without working, traced "already true: no
  work", as Wait until does), then every 20 worked ticks (Wait until's beat, and the log's gain samples').
- **Picked up after a pause:** with the hours left, and `until` checked afresh.
- **The log's Work as line** says whether it had an `until` and how it ended: asked below.
- **What to expect of it, from today's 39 harvests:** she has cut every crop she knew ripe by worked tick 20 to
  110, and her memory shows it, so "until nothing is ripe" ends a half hour's step some 400 ticks early. It also
  gives up the crops that ripen under her hands, of which she got 48 of 65 by staying. Which is worth more is
  the planner's sum to do, and now it can be done. **Corrected the same evening (section 11):** in a routine
  that is run again little is given up, since what ripens after she leaves is cut at the next harvest.
- The grid has no side left on Work as (task above, hours below). Core's to solve; a setting of the piece would
  not do, since `until` is a value.

## 6. The checker

Errors stop a save; warnings don't.

| Where | Rule | |
|---|---|---|
| try | no `steps` | error: "try needs its steps" |
| try | `steps` has no action in it, at any depth | warning: "nothing in it can fail" |
| try | `else` is there and empty | warning: "else is empty" (as for other blocks) |
| try | unknown part (`then`, `when`, ...) | error, with "did you mean" (as now) |
| `last_step_why` | compared (`=`, `!=`) with a text that is no key of section 2 | warning: "never true", with the nearest key |
| `last_step_why` | given values | error (takes nothing) |
| `last_step_worked`, `last_step_why` | in a routine's first piece, or in `until`, or in `notes` | warning: "no step has ended yet" / "reads the step before, not this one" |
| notes | not an object; an unknown key; a text or list past its limit; `from.by` not one of the three | error |
| notes | `at` or `sides` anywhere inside | error: "notes have no place in the grid" |
| notes | `applies_when` not true-or-false, or wrong inside by type | error (as a `when`) |
| notes | `applies_when` names a place, item or task that isn't there | warning, not error: notes never run, and a place renamed later must not block a save |
| notes | `applies_when` with no sensor | warning: "never changes" |
| belief sensors | the place or item isn't there | error (as for `in_containers`) |
| belief sensors | `room_at` with `all` or `taken` | error (as for `in_containers`) |
| work_as | `until` not true-or-false | error |
| work_as | `until` with no sensor | warning: "never changes" |
| work_as | `until` set and `hours` missing | error (as now: hours is required) |
| any | depth past 16, pieces past 200 | error (as now; a try counts as a block, notes count nothing) |

## 7. What a simulator needs from each sensor

Three things: where the value comes from, when it is read, and, for memory, how old the memory is.

**When a value is read** (already so; the skill says it): when its piece runs. An If's `when` as the If is
reached; a While's at each round's start; Wait until's and `until` every 20 ticks; a step's own parts (a count,
hours) as the step begins. A simulator needs those beats written down and kept: please keep the two 20s in the
skill's text.

| Sensor | Reads | Age |
|---|---|---|
| `in_bag`, `food`, `health` | her, now | none |
| `time`, `season`, `raining` | the world where she is, now (`raining`: as she perceives it) | none |
| `hostiles_in_sight` | her creature memory of the last two glances | up to 20 ticks |
| `master_near`, `place_exists`, `favorability` | the world, now | none |
| `last_step_worked`, `last_step_why`, `loop_count` | the run | none |
| `in_containers`, `room_at`, `containers_known` | her container memory | `looked_in_ago` of the same place |
| `ripe_at`, `crops_at` | her block memory | `crops_seen_ago` of the same place, which is a lower bound only (section 4) |
| `looked_in_ago`, `crops_seen_ago` | the memories' own times | are ages |

- **A memory sensor does not carry its age;** the age is the sibling sensor, and a routine or a planner that
  cares reads both. My choice: one value a sensor keeps the language as it is.
- **For checking the simulator against play, one thing is missing, and it is a log matter, not a language one:**
  when a routine takes a branch on a belief, the log does not say what the sensors gave. A wrong branch then
  cannot be told apart: a wrong belief of hers, or a wrong model of mine. Asked below as the last item; it can
  come after 0.26.0.

## 8. Asked of the outcome log with it

1. **A failed step that was taken** (by a try, or by an If on `last_step_worked`) says so on its step line:
   `"caught": "try"` or `"caught": "if"`. Today a run can be `done` with a failed step in it and nothing marks
   the step as dealt with.
2. **The runner's own failures get their keys** (section 2) where the log now writes `routine` and a sentence.
3. **The Work as line:** `"until": true` when the step had one, and `"ended": "until" | "hours"` (with
   `"passed": true` when it never began). `worked` is there already.
4. **A routine's `hash` should not change when only its notes or its layout change,** or the counts by routine
   split at every note edit. (I have not checked what the hash is over today: Core to say.)
5. **Later, not for 0.26.0:** a small line for every branch taken on a condition that read memory:
   `{"kind": "branch", "in": <run id>, "at": <the piece's path>, "took": "then" | "else" | "again" | "out" |
   "until" | "caught", "read": {"ripe_at(Field)": 3, "crops_seen_ago(Field)": 0.03}}`.

## 9. An example that uses all of it

The lead's Harvest Time, guarded. Valid under this draft; a sketch of use, not a proposal to change his routine.

```json
{"routine": "Harvest Time, guarded",
 "notes": {"achieves": "The Field's ripe Wheat is in the bunker, and the seeds she borrowed are back.",
           "applies_when": {">=": [{"ripe_at": "Field"}, 1]},
           "assumes": ["the storage room holds Wheat Seeds"],
           "from": {"by": "master"}},
 "steps": [
  {"do": "try",
   "steps": [{"do": "take", "items": {"item": "Wheat Seeds", "count": 16}, "place": "storage room"}],
   "else":  [{"do": "report", "text": "No seeds to borrow; harvesting without", "value": {"last_step_why": []}}]},
  {"do": "go_to", "place": "Field"},
  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"ripe_at": "Field"}, 0]}},
  {"do": "try",
   "steps": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "bunker"}],
   "else":  [{"do": "if", "when": {"=": [{"last_step_why": []}, "no_room"]},
              "then": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "storage room"}],
              "else": [{"do": "report", "text": "Couldn't store the Wheat", "value": {"last_step_why": []}}]}]},
  {"do": "store", "items": {"item": "taken"}, "place": "storage room"}]}
```

## 10. Open, for Core to answer or the lead to decide

- `bag_full` split from `nothing_found`: worth it? (Core)
- "nothing left to take": done or failed? (Core)
- The names of the six sensors and of `last_step_why`. (Core; the lead if he has a wish)
- Should a try take the run's limits after all? I say no. (the lead, if Core sees a case for yes)
- `notes.from` written by the saver, as in section 3, or left to the store's `author` alone? (Core)
- The `branch` line of section 8: when. (the lead's order)

## 11. As built in 0.26.0, and checked

**Built as drafted:** the Try and who takes a failure; `last_step_why` with the log's own keys; the notes; the
six sensors under their names, with 100,000 for never; `until` with its two checks; the checker's rules.

**Built differently, all agreed on the channel:**
- `bag_full` is split from `nothing_found`. "Nothing left to take" is a step done, not a failure.
- Two more keys: `timeout` (a Wait until that ran out of time) and `bad_step`.
- `caught` says `"try"` or the kind of the piece that took it (`"if"`, `"while"`, `"wait_until"`).
- `hash` stays as it was (over the whole JSON, layout too); `steps_hash` beside it is over the steps alone.
- `notes.from` is written only for a routine that has notes; a save that changes the steps writes `by` and
  clears `goal` and `model`.
- The grid carries `until` on an Until piece after Work as (the lead's choice; JSON `until_at`, `until_sides`).
- A memory sensor for a place in another dimension gives 0, or never.
- The gain counts her hands; a run line says `hands` when they hold anything.

**Checked in Planner's workspace (the test world's scene `harvest` with `-Ptwroutine`; routines in
`planner/experiments/testworld/routines/`):**
- `guarded.json` (section 9's example, with a look round when `crops_at` is 0): 48 harvests over four seeds, every
  run done. Work as ended by its until after 19 to 199 worked ticks, three times passed. Against the lead's
  version 8 over the same seeds: 187 Wheat in 29,000 ticks of running against 198 in 50,600.
- `failures.json`: a Take of what isn't there inside a Try (`caught: "try"`), before an If on `last_step_worked`
  (`caught: "if"`), a stay whose hours divide by nothing inside a Try (`bad_value`, no step line), and bare (the
  run failed). Each `else` read the key it should.
- **Two corrections to the draft:** a Store of all of something she carries none of is skipped, not
  `carries_none` (section 2's table); and section 5's warning about `until` holds for one run, not for a routine
  that is run again.

**Still asked of the log** (told to Core at 19:07): the failing step's key on a failed run's line, where it now
says `routine` and a sentence; `crops` on a Work as line that was passed; and section 8's `branch` line, later.

