# Maid Brain

A local NeoForge 1.21.1 mod for the pack: extended capabilities for Touhou Little Maid's AI and for how maids deal with
the world, beyond what TLM itself offers. Private; not published.

**0.25.3** (2026-12-03) has three pieces in one screen: a **chat screen** for talking to your maids from anywhere within
range, one, several or all at once, with each maid's conversation shown in the screen (it replaces Tell Maids'
`/tellmaid`, which is awkward to type and fills the command history); a **maid console**: each maid's status, and
buttons for follow or stay home, sit or stand, item pickup, task and schedule that act at once, without the AI or tokens;
and **maid reports**: a maid tells you when she's badly hurt, hurt with nothing to eat, near a threat, done for the day
(her work shift ended), dead (and where her tombstone is) or fonder of you, in her conversation and as a toast when the
screen is closed; with TLM's AI set up, in her own words too, and she remembers it. Her idle lines from Maid Self-Talk
show in the conversation too. Behind the screen, her AI gets **more to go on**: with every message, the food she carries,
her favorability, the threats near her and her latest report, her Personality traits and feelings, and the season and
weather; and on request, Spore's infection around her and her master's survival state (see *What her AI knows*). She
can also load guides when they come up (see *Skills*): **Spore's infection**, **working with Create** (cranks, AFN
channels and deliveries, and what to keep away from: moving machines, bare and high-voltage wires, chemicals, cannons,
reactors) and **the pack's Create add-ons**. A **Notices** section below the
screen points out settings that work against Maid Brain. And maids can **turn Create's hand cranks** (the Hand Crank
task, taken over from Maid Use Hand Crank; see *Hand Crank*), the start of Maid Brain's own Create support. New in
0.8.0: each maid keeps **her journal** of what she was told, saw, what happened to her, what she felt and thought, and
an end-of-day diary; she sees it with every message and can search it, and you can read it in the screen (see *Her
journal*). New in 0.9.0: **errands and places**: your household's named places (mark, list, forget), errands she walks
on her own (to a place, to stay a while or come straight back), and her things (what she carries, and handing it to you,
walking over first if you're far); see *Errands and places*. New in 0.10.0: **containers at places** (she fetches
things from a place's chests and barrels for you, keeps them, or carries them to another place; puts her things away;
looks in and remembers what she saw) and **"come here"** for a maid who keeps a home area. New in 0.11.0: a
**look-around** with honest sight: she says only what she actually sees (see *Her sight*). New in 0.12.0: the
**waypoints on your Xaero's Minimap** count as household places (single player; see *Errands and places*). New in
0.12.1: plans of several errands lined up at once, and a tool call she writes out as text is never shown or kept
(see *A tool call written out as text*). New in 0.13.0: the **Mind** tab beside Chat and Journal, with instruments for
looking into her mind: her **Plan** (her errands as an outline) and her **Trace** (your messages, her tool calls and
what they returned, her words, reports and their wording; see *The Mind tab*). New in 0.13.1: "here" means you
("come back here and report": she comes to you wherever you are; "wait here": the spot where you stand), and her
context says where you are (see *Errands and places*). New in 0.14.0: **getting to safety**: badly hurt or outmatched, a
maid falls back on her own to a safe place you named (else home, or you, else away from the danger), whatever her task,
recovers there and tells you; and **reports she can act on**: when an errand is done, she can take the next step of
your plan herself ("if the beach is quiet, check the docks"; see *Errands and places*). New in 0.14.1: she gets to safety
while sitting, asleep or riding too (one you had sit goes back to her spot afterwards and sits down again). New in
0.15.0: **doors**: maids open the doors TLM's don't (copper doors, other mods' metal and sliding doors, keycard doors with
the right card, powered doors with your clearance; see *Doors*). New in 0.16.0: **her own pathfinder**: every maid walks
on Maid Brain's paths, planned in the background with costs in time, up to 40,000 steps (TLM's stops at 1,024); she swims
across currents (Create: Atmospherics' rivers too) holding her course, climbs out over banks, takes a ford or a bridge
when that's quicker, climbs ladders and gets under 1.5-block ceilings (see *Her own pathfinder*). New in 0.16.1: she keeps
to her path's line instead of overshooting its corners and drops (no more running round in circles on a slope of
drops), `/maidbrain path show` draws her path as lines (and, with `search`, the blocks her search looked at), and her
trace notes it if she ever goes round in circles. New in 0.17.0: **routines**, small programs of steps a maid runs for
the household, once or over and over as her task, built on a grid of pieces in the routine editor ("▶ Routines" in the
console) or written by her AI (see *Routines*). New in 0.17.1: her **sense of the weather**: TLM's Weather line tells what
she sees, hears and feels of the weather where she is (from Create: Atmospherics: light rain, fog, a thunderstorm, the
wind, the air temperature, what the sky shows for the next hour; under a roof only what she hears), not the world's one
rain flag (see *What her AI knows*). New in 0.17.2: fixes from the routines test (a renamed routine stays her
task, a Stay or Work as picked up later goes on where it began, a larger editor, your layout kept when she changes only
values, a run that ends on its own report isn't told twice) and a **language line** in every request to her AI: she
writes in your game's language (see *Routines* and *Settings*). New in 0.17.3: a routine's **history** in place of
Revert (every version kept, compared with the one in use, and put back with Apply), her routine **pauses** when she
stops it herself instead of skipping the step it was on (and stops for good only when you ask), and the editor's JSON
view in colour, with broken JSON marked. New in 0.17.4: the JSON view checks its keys (a part it doesn't know or one
given twice stops it going back to the grid or saving, with "did you mean" and the place marked), editing only values
there keeps your layout, and the console is as large as the routines editor. New in 0.17.5: Create's seats no longer
catch a maid who walks over one (only when you lead her there, or you're aboard a train with her), her reports are worded
again when her history begins with a tool's answer, and her diary doesn't repeat an entry the day already has. New in
0.17.6: the end of a routine run once says what the run took, stored or handed over and how many of those she has now, so
her worded report has the numbers as they stand; her pathfinder's first try stops after 5 ms (its worker thread goes on),
a search that only checks whether she could get somewhere no longer changes the walk she's on, and her trace names what
each search of her own walks was for and who asked. New in 0.17.7: item names are found in an index built once a
session (about 0.003 ms a name instead of 7 to 150, which made Run once hitch), and in the routines editor an item piece
shows one Item icon, its item chosen from a searchable list of every item with their icons. New in 0.25.3, from your run of 2026-12-03: her pathfinder plans TLM's tasks' walks to a block too, where she stands on it (TLM's Farm task walks to the Farmland under a crop; all 10 walks `path stats` left to TLM's pathfinder were these), and an open keycard door she has a card for is planned as shut, since it shuts itself (her walk out of the bunker, 162 ticks against 146 four times, was planned through the open door she had come in by, which shut as she got to it: reproduced on a copy of your bunker). New in 0.25.2, from your first run on 0.25.1 and Planner's reading of it: `/maidbrain path stats` says what the walks it left to TLM's pathfinder were (her own walks, following you or TLM's tasks; why; and the last case: who, where she stood, what the walk was for); a mark is kept in her outcome log exactly as long as the line it marks; her journal's line for a mark reads "Master marked it good: in the routine "Harvest Time", store all Wheat at bunker: done. Master said: "…"" (the outcome no longer in quotes around quotes); a Work as line counts the crops by growth stage at its start and end (`stages`, for Planner's growth model); and the ticks she had you in sight on a step are no longer a tick or two over the step's own. New in 0.25.1: **your word on what she did**, in the Mind tab: mark an errand, a run or a routine step good or bad, with a note if you like (it goes into her outcome log for her sleep pass later, and into her journal so she knows now), and **Stop** (her errand, those waiting and her routine for good; then she comes to you or goes back to her usual ways), which also counts as your word on what she was doing (see *Your word on it* under *The Mind tab*). New in 0.25.0: **what she makes of her outcome log**: her track record in every message (per routine, errand kind and place: how often done, failed or stopped over the last 7 days, the run of successes since the last failure and that failure with its step and why, a run's usual time, whether the routine changed since), a daily line in her journal and her shift-over report for each routine she ran as her task, and detail in a failed or stopped errand's report when her way was the trouble (time on the step, new plans, the longest), or when an errand or run took unusually long (see *What she makes of it*); your feedback buttons in the Mind tab come next, in 0.25.1. New in 0.24.9: her pathfinder lets her drop off an edge diagonally, so a line down a slope at an angle goes straight instead of zigzagging with a turn at every drop: the Lookout's way down to the old home spot now takes about what it plans (255 ticks against 257, was 302 against 264). Diagonal jumps up were tried and left out: the game's movement can't carry them out yet. New in 0.24.8: her outcome log says which version of Maid Brain wrote its lines (a line of its own whenever the version changes), and the self-test walks the Lookout's other way down, to the old home spot, which costs her about 38 ticks more than planned where her line down mixes diagonal steps with drops (not yet costed). New in 0.24.7: her walking times on hills: a jump up a block is counted at what it costs her (9.5 ticks over walking, from 5), measured on hills built on the dev server and on the Lookout hillside copied from your world, so her estimates for hilly walks no longer fall 70 to 80 ticks short. New in 0.24.6, from Planner's reading of your third and fourth tests: a crop she cuts in a Work as is no longer news to her ears, a block she changes herself is in her memory as she left it (a crop she cut no longer remembered ripe), and the outcome log's Work as line says when her bag grew. New in 0.24.5, from Planner's reading of your Mind trace: her own walks to a block plan to where her pathfinder can stand her: at each visit to the storage room's chest she had spent two searches, about 3,200 steps, on the block above it, where her pathfinder never stands (the game moves such a goal up a block), and the same on her walk home; now she plans to the chest's side, onto a slab or farmland, or onto a block a place is set in. New in 0.24.4, from your second test: a door she opens as you or with a keycard is no longer something she hears as news (she had "heard a door opening right by her" at the bunker); the outcome log counts her pathfinder's plan for a walk whose target the game moves up or down a block (her walk home showed none), and a routine's look-around or stay names the place she's at. New in 0.24.3: `journal_search` weighs words by how rare they are and keeps only the closest matches, and naming one of the household's places in it also gives what she knows of the place and what she wrote near it (asked about her "pillager rocks north-east", her AI had twelve entries, most only "north-east", and answered "north-west"); a chest she opens herself is no longer something she hears as news; the outcome log says when she saw you during a step (Planner's first piece of "What others do around her") and when TLM's pathfinder planned her walk instead of hers. New in 0.24.2: fixes in the outcome log from Planner's reading of the self-test's lines: a container step picked up after a pause no longer lists what was asked twice (nor takes her memory of the place from after she had already taken from it), a Store that had put everything away before a pause says it all fit, and Work as lines name the household place she worked at. New in 0.24.1: two fields in the outcome log's walks, from Planner's reading of 0.24.0: `left` (a walk she left out partway) and `planned_at` (when in the walk the plan behind `expected` was made). New in 0.24.0: **the outcome log** (roadmap step 12, phase 1): Maid Brain counts how her errands, routine runs and their steps turn out, one JSON line each in the world's `data/maidbrain/outcomes/`, for the planner's models later (see *The outcome log*); nothing she sees or says changes yet. New in 0.23.5: a horn she hears (a goat horn, a raid's) is "a horn sounding", not "a bell ringing". New in 0.23.4: her recording says what a sound came through (glass, stone, leaves, water) and what hid a creature that went out of sight (the block, how far, how wide), for Planner's experiments. New in 0.23.3: a creature walking out of her sight behind a wall is no longer now and then "seen" for a moment after, with her memory following it to where it really went (a shortcut of her glances; found in the scripted scenes for Planner). New in 0.23.2: a mob's or a maid's Scorched Guns shot is heard as a gunshot, with the gun named (it was "a Pillager making noise"). New in 0.23.1, from your first recording: a creature that died stays out of her memory even when its body still makes a sound, and asleep she knows what woke her (a shot 6 blocks off was only "a sharp crack"). New in 0.23.0: **a recording of what she perceives** (`/maidbrain record start|stop [maid|all]`, or `senses.recordOnLoad`): what she sees, hears and notices, one JSON line each, in `logs/maidbrain-senses/`, for study (see *Recording what she perceives*); she now makes out what someone holds within about 12 blocks in good light, and looks again at a creature that stays put every 3 seconds (one behind a door closed after she saw it had stayed "in sight"). New in 0.22.2: fixes from your test: a creature she saw killed or heard die leaves her memory (it had stayed among the threats near her for a minute), her diary doesn't mark a spot a place already marks under a name like it, and gunfire goes into her journal at most once per direction in 10 minutes (her recent events still count every shot); hearing costs less in rain (her weather read every 30 seconds) and `sight memory` says where its time goes. New in 0.22.1: what she's used to hearing doesn't dull her to danger: an attack, a mob banging on a door, a hostile close by with nothing between, or shots and explosions twice as loud as usual are news again. New in 0.22.0: **her hearing**: the sounds the server plays reach her, fainter with distance and through walls (wool most, then stone, doors, water, glass, leaves), harder to hear in rain and thunder and only loud ones while she sleeps; a creature she hears clearly is in her creature memory (a threat behind a wall is reported, counted for getting to safety, and in her context), explosions, shots, cannons, blocks broken and doors are in her recent events, and an explosion or gunfire at a household place while you're away is reported; sounds she keeps hearing at one place stop being news; `/maidbrain sight show` draws what she hears (see *Her hearing*). New in 0.21.9: asked to mark a place that's already marked, she says so and until when, and changes nothing. New in 0.21.8: her Mind trace in the game log (config `mind.logTrace`), and a place she marks "until it's gone" at an infection place works. New in 0.21.7: leading you somewhere reports once ("Led you to …"), also when she goes home right after. New in 0.21.6: your household's places on Xaero's Minimap (a "Maid Brain" waypoint set; turn on Xaero's "Render all waypoint sets" to see it beside yours), the routine check Place exists, and Mark place's Keep (this run, days, until gone). New in 0.21.5: places of her own (temporary, or until what they mark is gone), one way to say where (a place, something she remembers, coordinates), `lead_to` (she leads you there), the routine steps Mark place and Forget place, and places she marks by herself (Spore's infection at a household place, up to two a night from her diary). New in 0.21.4: her reports are marked ⚠ only when something's wrong (hurt, a threat or hazard, a failed errand), ✉ in blue for news (an errand done, a routine's report); what she went to check on is reported in your words, and her journal gets a short line. New in 0.21.3: an item's exact name means that item only ("Wheat" is never her Wheat Seeds), and a routine's Store of all of something she has none of is skipped. New in 0.21.1 and 0.21.2: a routine's Takes and Stores count by themselves (a second Take of the same item takes its own count; a Store of `"taken"` puts away what she took and still carries, and is skipped when nothing is left), and their counts survive a save and quit or a pause of her routine task. New in 0.21.0: **her recent events**: what happened around her and to her, as she saw and felt it, in her context (*What she noticed lately*) and, the notable ones, her journal; it takes over Self-Talk's environment events (switch those off: `event_context.enabled = false` in Self-Talk's config). New in 0.20.2: the blocks she notices and her Create pack skill follow the pack's mod changes (Design n' Decor, Visual Workbench and Buzzy Beez out, Create: Simulated Additions' engines in). New in 0.20.1: Self-Talk's welcome greetings stay in your language (a short reply-language reminder at the end of a request whose last message is in Chinese characters, as Self-Talk's prompts are), and the self-test's crank flake is found and gone (a test setup problem, not her crank work). New in 0.20.0: **seeing creatures**: her half-second glances take in creatures too, kept in a short-term memory (what each is, where she last saw it, which way it went, what it was doing), and blows she feels count; threat reports, her context's threats, getting to safety and the routines' "hostiles in sight" go by what she has seen instead of scanning through walls (`senses.threatsFromSight`, on; since 0.22.0 also what she has heard clearly); recall_seen covers creatures; the ray visualiser draws them (see *Seeing creatures*). New in 0.19.1: `check_seen`: she goes to look at something she remembers (or at a household place) and tells you at once how it is now against how she remembered it; recall_seen says when what it remembers is old enough to have changed. New in 0.19.0: **making sense of what she sees** (seeing blocks phase 2): a field, an ore vein or an infested patch is one thing in her memory; `recall_seen` answers from it ("is the wheat ripe?"); she knows what a place looks like (a small room with a window, a cave, outdoors by water); hazards she's seen are in her context, and she reports fire or infection at home and armed explosives at once; place_contents names the containers she's seen there but never opened (see *Making sense of it*). New in 0.18.3: her glances read only the weather's visibility (kept 5 seconds, without Create: Atmospherics' forecast) and reuse what they saw at the side of her view. New in 0.18.2: her glances do less work per block and skip empty parts of the world at once; Create: Railgun's rail and core are machines. New in 0.18.1: her passive glances skip blocks she saw lately just as she remembers them and blocks hidden from about the same spot (`senses.recheckTicks`), and `/maidbrain sight memory` says where a glance's time goes and lists one kind (`memory kind glow`). New in 0.18.0: **her eyes for blocks** (step 8, layer 2, phase 1): she sees the blocks that matter (chests, doors, crops, lights, fire, machines, the census's kinds) when they're in her view, with a clear line from her eyes and enough light, and remembers each as she saw it; look_around names them; `/maidbrain sight show` draws her glances in the world, `/maidbrain sight tune` sets her sight's numbers for the session, `/maidbrain sight memory` lists what she remembers (see *Her eyes for blocks*). New in 0.17.12: fixes from the second census (lamps the light check missed, glowing devices as machines, alarms as warnings, freezers out of errand storage). New in 0.17.11: hazard stripes and caution blocks seen as low-weight warning areas. New in 0.17.10: the census review applied: natural glow (as glow) beside lights someone made, thrusters, warning signs, hazards, furniture storage her errands may use, ammunition as explosive and ammo boxes as containers, colony huts as landmarks, and an errand storage check in the census file. New in 0.17.9: the block census (`/maidbrain census blocks`), the first piece of seeing blocks (step 8,
layer 2): every block in the pack sorted into what she'd see it as, written to `logs`. New in 0.17.8: how many
of an item a step moves is a number piece of its own on the item piece's count side (any number value, worked out when
the step starts; none: all of it; below 1 the step is skipped), one kind per item piece (a list of kinds is read as one
step per kind), and a name no item has turns the piece's border red like any other problem. New in 0.9.3: a **sound census**, a research tool for
her senses (the next big step): which sounds and events the server knows of at all, in your own play (see *Sound
census*).
The plan for what comes next is the [Maid Brain roadmap](https://claude.ai/artifact/GKPLxU8QpKyTpMw8rv1BwX). A design
write-up for study, not a plan (2026-11-26): [two technical sketches for her own initiative](docs/design/own-initiative-sketches.md),
a goal executive with authored methods and a forward planner behind the same goal records, with how each would fit in.

Install: `maidbrain-0.26.9-neoforge-1.21.1.jar` into `mods` (in place of an earlier one), and take out
`MaidUseHandCrank_1.6.2-neoforge_21.1.219-1.21.1.jar` (while it's there, Maid Brain's Hand Crank task stays off). Needs Touhou Little Maid 1.5.3 or later 1.5.x. Once you're
happy with it, take out `tlm_tell_maids-1.1.2.jar` (the two don't conflict, so there's no hurry).

## Using it

**Opening the screen**, three ways:

- **Inventory**: the speech-bubble button right of the recipe book button. In creative, it's on the survival inventory
  tab, right of the armour slots.
- **TLM's maid screen**: the small speech-bubble button in the row above the maid (with info, sound and skin). It opens
  the chat with that maid selected. The small sparkle button left of it opens TLM's own AI chat screen for her (persona,
  AI settings, history), as the console's **AI ✎** does.
- **A key**: *Controls → Maid Brain → Open the maid chat*, unbound until you pick one.

**The screen:** it grows with the game's window (0.17.4: up to 900 × 520 GUI units, as large as the routines editor;
460 × 290 before), with a wider list of maids when there's room.

- Left: your maids within 128 blocks (in your dimension, loaded), nearest first, with their task's icon, distance in
  blocks and a thin health bar. Click a
  maid to talk to her; **Ctrl+click** (or her little box) adds or removes more maids; **All** selects everyone (then
  **None**). A message goes to every ticked maid, each separately, as `/tellmaid @m` did.
- Right, at the top: the status of the maid you clicked last (her name and task; health, armour and the food she
  carries (in red when none); level and favorability, as TLM's maid screen shows them; following or staying home,
  sitting or standing, her schedule, item pickup) and the console buttons (below).
- Right, below: her conversation, as TLM keeps it (your messages, her replies, the tools she used), with her reports
  (alarms amber and marked ⚠: hurt, hungry, a threat or hazard, a death, a failed errand or stopped routine, her
  falling back; news blue and marked ✉: errands arrived, done or called off, a routine's report; 0.21.4) and, with
  Maid Self-Talk installed, her idle lines (italic, lavender, labelled with Self-Talk's own
  words: *Self-talk*, *Welcome*, *Chat with other maids*, and for maid-to-maid chat the maid speaking), each in its place
  in time. It updates while the screen is open; scroll with the wheel or Page Up/Down.
- Bottom: the message line. **Enter** sends; **↑/↓** bring back what you sent before (kept apart from vanilla's chat and
  command history). The screen stays open after sending and doesn't pause the game.
- While a maid waits for the AI, she shows dots in the list and "*… is thinking*" in the conversation. A reply, report
  or Self-Talk line from a maid you aren't looking at puts a dot after her name.
- The line above the message line shows TLM's notices (no LLM site set up, the token budget, a failed request, a
  character setting written); hover it to read a long one in full. Top right: the AI tokens you've used (and TLM's
  limit, if one is set). That's TLM's own count. TLM doesn't keep it through death (packfixes 1.32.0 and later keep
  it, fix `tlm_tokens_through_death`), and it skips replies that come while you're in another dimension than the
  maid; Agent Tweaks' Token Usage Details screen counts everything.
- Below the screen: **Notices**, settings in the pack that work against Maid Brain, shown only when there are any. Its
  tab opens and closes the list (a new notice opens it once); the screen moves up to make room. One so far: Touhou
  Little Maid Personality's `promptInject` being on (see *What her AI knows*).
- What you send is also echoed in chat in grey (`<you → Reimu, Marisa> …`), as `/tellmaid` did; that can be turned off.
  TLM itself puts each reply in your chat in grey too, as it always has.

**Reports.** Each kind can be switched off in the settings:

- **Hurt**: her health falls below half, and again below a quarter (once per crossing), with the cause: "*Hurt: health
  down to 8/20, by Zombie.*", or for damage without an attacker its kind: "*(fall)*", "*(on fire)*".
- **Nothing to eat**: she's hurt (2 or more health missing, where TLM's own heal-by-eating starts) and carries nothing
  TLM lets her eat to heal (in her hands or backpack). At most every 2 minutes.
- **Threat nearby**: a hostile mob from Spore, WariumCE or Cult of Azazel within 16 blocks of her (checked every 2 s;
  the mods and range are settings). "Hostile" is vanilla's marker for monsters, which all of those mods' hostile mobs
  carry; their friendly or helper entities (Cult of Azazel's believers, traders and prisoners, Spore's multipart pieces
  and scent markers, WariumCE's vehicle seats) don't count. At most every 2 minutes per maid.
- **Death**: TLM's death message and where she died, then where her tombstone is.
- **Favorability**: her favorability level went up.
- **Shift over**: her work shift ended (the day shift at 18:00, the night shift at 6:00; never on "All Day") while she
  had a task: "*Day Shift over; done with Farm for now.*" TLM's tasks don't finish on their own (they run until
  switched), so this is what "done" means for now. Changing her schedule doesn't count as a shift ending.

**In her own words.** With TLM's AI working for her (LLM on, a site with a key, a character setting), the LLM also words
each report in her voice, the way she'd tell you: her character setting and recent conversation go with it, as with
your chats. The fixed report line stays (it has the exact numbers) and her words follow right below it as her line;
the toast shows her words. A worded report's toast waits for her words (a few seconds); if they don't come within 30 s,
or the request fails, the report comes in fixed text. The event and her words also go into her AI history, so she
remembers it in later chats ("*Are you feeling better after that zombie?*"); Maid Brain doesn't show that pair twice.
Death and tombstone reports are never worded. It costs tokens like a short chat (counted to you, as TLM counts them);
it can be turned off, or limited to some kinds, in the settings. Wording a report offers her no tools: she can talk
about it, not act on it (an answer with a tool call written out as text is dropped, and the report keeps its own text;
see *A tool call written out as text*).

**Her welcome (0.26.9).** When you join the world, each of your maids that the chat reaches (loaded, within
`chat.range` in your dimension) greets you once, in her own words: one a second, from two seconds after you join until
30 seconds (`welcome.seconds`). It's a report of its own: a ✉ line in her conversation with her words, a toast while
the screen is closed, a bubble over her head when she's within 16 blocks of you, and the event and her words in her AI
history, so she remembers greeting you. What she's told: how long you were away by the clock (saved when you leave, and
once a minute while you play, so a crash still leaves a time), that in single player nothing moved in the world
meanwhile (the world stands still while you're away; on a server, how long it ran on and what she reported meanwhile,
the last three reports and her journal's line count), and where things stand: her errand, else her routine or task,
and whether she's at home, following you or sitting. Her instruction asks for one or two short sentences in character
and nothing the event doesn't say. Not while she's asleep (she greets you if she wakes within the 30 seconds), not
without TLM's AI working for her, not with the report wording off (it's a greeting in her words or none), and not after
an absence shorter than 10 minutes (`welcome.minMinutes`); the first time, with no time saved, she greets you. A line
goes into her journal: "*Bob came back after about 2 days away.*" It costs a short request per maid, like a worded
report. It takes over Maid Self-Talk's welcome (the roadmap's *Taking over from Self-Talk*, phase 2): set
`enabled = false` under `[welcome]` in `config/maid_self_talk-common.toml`, or both greet you; while both are on, the
Notices section says so.

**A tool call written out as text (0.12.1).** DeepSeek writes its tool calls in its own markup (DSML). When a call
doesn't come through as a real one, the markup arrives as her words: in play, asked to word a report (where she has no
tools), she tried to start the next errand of your plan and her "words" were `<｜｜DSML｜｜ calls> <｜｜DSML｜｜ invoke
name="go_to_place"> ...`. Such a reply is never shown or kept now: in a chat, her thinking bubble goes and you get a
report instead ("*Her reply was a tool call written out as text instead of made (go_to_place), so nothing was done (and
it isn't kept). Ask her again.*"); in a report's wording, the report keeps its fixed text. Replies like that already in
her TLM history are taken out when she loads (logged). Recognised: DSML in any spelling seen (one or two bars, full
width or plain), DeepSeek V3's older tokens, and the `<tool_call>` / `<function_calls>` / `<invoke name=...>` forms
other models use.

With the screen closed, a report shows as a toast (top right; can be switched off) and puts the dot after her name; with
the screen open, a report about a maid you aren't looking at shows in the notice line. Reports are kept per maid (the
last 50) in the world's save, so you can read them later in her conversation, including what happened while you were
away; they aren't part of TLM's history, so they cost no tokens and the AI doesn't see them. A dead maid isn't in the
list; when TLM's film brings her back (as a new entity), her reports come back with her. Self-Talk lines never make a
toast.

**The console buttons** act on every ticked maid at once (their tooltip says how many); each shows the action it takes
for the maid you're looking at:

- **Follow / Stay home**: TLM's home mode (following = home mode off). Staying home makes her current spot her home,
  unless she has a home set further than 32 blocks away or in another dimension; then TLM's own message says so.
- **Sit / Stand**, **Pickup on / off** (picking up items).
- **Task ▾**: the tasks TLM's maid screen offers her, with icons; her current one marked. A task she can't take now is
  greyed out; hover any task for TLM's own description and conditions.
- **Schedule ▾**: Day Shift, Night Shift or All Day.
- **AI ✎** (at the right end, for the maid you're looking at, not every ticked one): opens TLM's own AI chat screen for
  her: her persona and Owner Name (✎), her LLM and voice settings (⚙), her history (🕑). TLM itself opens that screen
  only with vanilla's Chat key while you look at her (unbound in this pack). It needs her nearby (loaded on your side)
  and TLM's AI on; otherwise the button is greyed out and says why.

They do exactly what TLM's maid screen does (the same checks; other mods can still refuse a task through TLM's event),
without tokens. The AI sees the new state in its context with your next message.

TLM's own chat screen is unchanged: look at one of your maids and press vanilla's **Chat** key (unbound in this pack
until you set one).

## What her AI knows

TLM gives the AI a `<context>` block before each of your messages (the time, weather, dimension, biome, her task and
so on), and a tool, `query_game_context`, to look up more (her equipment, effects, position, the entities around her).
Maid Brain adds to both through TLM's own extension API, in plain words:

- **In every message** (Maid Brain's line): *Food she carries* ("3 healing food items", "nothing to heal with"),
  *Favorability* ("level 1 of 3 (64 points)"), *Threats near her* (hostile mobs of the reports' threat mods within
  their range: "2 Infected Villager and 1 Infected Human, the nearest 9 blocks away"; for other mobs TLM's own
  `nearby_entities` is there), *Her latest report* with its age ("Hurt: health down to 8/20, by Zombie. (an hour
  ago)"; "none recently" once it's older than 12 game hours). Since 0.20.0 (`senses.threatsFromSight`) *Threats near
  her* is what she has seen in the last minute or felt hit her: "a Husk, last seen 5 blocks east of her 20 seconds ago,
  coming at her"; "none seen in the last minute". With her eyes for blocks on (0.19.0): *Where she is*
  ("indoors, a small room (about 5 by 5 blocks, ceiling 3 up), a window to the north"; "outdoors, water to the south")
  and *Hazards she's seen nearby* (in the last minute, within 24 blocks: "fire 6 blocks south-east (2 blocks burning);
  an armed TNT 6 blocks north-east", or "none"). Since 0.21.0 (`senses.recentEvents`): *What she noticed lately*, her
  recent events of the last 10 minutes, newest first ("just now she killed 3 Husks; 2 minutes ago she saw a Husk kill
  a Villager"; "nothing lately"). With Minecraft Comes Alive installed, *Her master*: your
  name, your pronouns and what she calls you: `Steve (he/him); she calls him "Bob"`. The name and pronouns come from
  your choices in MCA's editor at the start of the world (she/her, he/him, they/them for MCA's neutral; the pronouns
  left out while unset, the account name while MCA has no name). What she calls you is her TLM "Owner Name" (her AI
  chat settings), added when it's set and differs from the name; MCA's name comes first, as the lasting one. Without
  MCA her AI has no way to know your pronouns and says "they".
- **Personality** (with Touhou Little Maid Personality installed): *Her personality*: her rolled traits in
  Personality's own words, the main one with its speech style, a second one "where it doesn't clash"; *Her feelings
  toward her master*: the five values (closeness, mood, resentment, loyalty, obsession) with Personality's sentence for
  each band; and a note to let them colour her words without quoting them. This is what Personality's own prompt
  injection gave her, but in each message's context rather than written into her persona, so with Personality's
  `promptInject = false` (in `config/touhou_little_maid_personality-common.toml`) her persona stays clean and a persona
  file can apply again. The **Notices** section says so while `promptInject` is on.
- **Her self-talk** (0.26.8, with Maid Self-Talk installed): *what she says to herself (in `<maid-self-chat>`) is
  muttered half aloud; her master hears it when he's near*. Self-Talk's own prompt asks her, with you near, for what
  she'd think and now and then mutter under her breath, and alone for what she'd say out loud, and the game shows both
  as her bubbles; this tells her you may have heard it. Setting `context.selfTalkHeard`.
- **Season** (with Ecliptic Seasons): *Season* ("mid spring (solar term Spring equinox, day 1 of 7)").
- **Weather** (0.17.1, TLM's own *Weather* line, rewritten): her sense of the weather where she is, instead of TLM's
  world-wide sunny, raining or thundering. With Create: Atmospherics it reads Atmospherics' regional weather at her spot
  (what you see in the sky there): *"light rain; a gentle breeze from the west; 14 °C"*, *"heavy thunderstorm; a
  strong breeze from the south-west; 11 °C"*, *"fog; a breath of air from the north; 9 °C"*, *"rain; a light breeze from the south-east; 15 °C; the sky suggests it
  will clear within the hour"*.
  Under the open sky: what falls (rain, snow, hail, sand) and how heavy, fog, thunder, the wind (the Beaufort scale's
  words and where it comes from), the air temperature, and what the sky shows for the next game hour (only rain or a
  storm coming, or clearing). Under a roof she can see through (glass): the weather outside and what she hears. Under
  cover: *"under cover, she can't see the sky; she hears rain on the roof; 18 °C"*: rain, hail and gales on a roof up to
  16 blocks over her head, thunder up to 48; snow and fog she doesn't notice; deeper down, *"underground"*. Without
  Atmospherics: Ecliptic Seasons' rain or snow while the world rains (its precipitation type; its `isSnowAt` counts rain
  as snow, which made her speak of snow on dry summer days), or the game's own. Setting `context.weather` (off: TLM's
  line). Her sight and the routines' `raining()` use the same sense either way.
- **On request** (categories the AI can ask `query_game_context` for, so they cost nothing until used):
  - *Spore* (with Spore installed): whether the infection has begun in this world ("begun on day 412, 3 days ago",
    "not begun yet", from packfixes' infection gate; without packfixes, or with the gate off, Spore's own rule: from
    the first night); the infected within 64 blocks by kind, with the nearest's distance and direction ("2 Infected
    Human, 1 Infected Villager; the nearest 12 blocks north-east"); the Proto Hiveminds loaded in her dimension, with
    the nearest; Mycelium infection on her and on her master.
  - *Survival* (with Legendary Survival Overhaul installed): the air temperature where she is (freezing, cold,
    comfortable, hot, scorching), her master's body temperature, thirst ("hydration 5 of 20 (thirsty)") and hurt body
    parts ("chest 85%, left leg 40%").

Each value is computed when TLM builds the request; anything that can't be read shows as "unknown" rather than
breaking the chat. Only the newest message carries the block (TLM doesn't keep it in her history), so it adds roughly
100 to 300 tokens per request, most of it Personality's text, about what Personality's own injection added. Each part
can be switched off (*Settings*).

**Keeping each request lean (0.26.8).** A chat sent about 49,500 tokens in your save, seven tenths of it old
conversation (the analysis: [her LLM requests](https://claude.ai/artifact/WDP7CucBHff4DMPKYcqT11)). Two trims, in the
request only (TLM's history and Self-Talk's archive stay whole):
- Self-Talk's lines go in only from as far back as her TLM history reaches (TLM keeps her last 512 messages). Self-Talk
  merges all its kept lines, up to 512, into every chat and self-talk request; the ones from before her oldest message
  (116 of 203 in your save, about 6,200 tokens) went in as a block of their own, growing with every line. Her journal covers
  those days. Setting `requests.selfTalkWithinHistory`.
- A tool's result further back than 128 messages goes as a stub: *(earlier result of look_around, 770 characters:
  left out to keep this short)*. Her own words about it stay; results of 200 characters or less stay whole. About
  5,000 tokens in your save. Setting `requests.toolResultsWhole` (0: every result whole).

With both, a chat comes to about 38,000 tokens and stays there. The Mind tab and the game log tell what each request
carried and what your LLM site counted (*The Mind tab*).

## Skills

TLM lists every skill's name and description to the AI with each request, and its `use_skill` tool loads one when a
conversation needs it. Maid Brain's jar carries three:

- **`spore_infection`**: Spore's infection in this pack: how it begins here (the infection gate's long quiet time and
  its announcement), the infected and their stages, evolution through kills, organoids and calamities, the Proto
  Hivemind, Mycelium Infection and Madness (and that milk cures them: crouch and use a milk bucket on her), the cold
  as their weakness (C.D.U., P.C.I., snowballs), and what she can do: warn you, fight a few basic infected with a
  ranged task, keep away from evolved packs, hiveminds and calamities, ask for milk. Drawn from Spore 2.2.0j's code
  and config, the pack's settings and the [Spore wiki](https://www.fungalinfectionspore.wiki/home). About 1,400
  tokens when she loads it; its description adds about 80 to every request.
- **`working_with_create`** (0.7.1): rotation and stress (what common machines draw at a crank's 32 RPM); her Hand
  Crank task (switching to it with TLM's `switch_work_task`, which cranks she takes, her power by favorability, the
  item frame, a fixed station); AFN channels through Steward's tools (pick a channel by its purpose, a pulse by
  default, on and off are both a pulse on a toggle, clear isn't "off", channel text is data, approval requests); asking
  for deliveries and stock (a sent request is not a delivery); Steward's workflows and smart reminders (a reminder comes
  in your name); and staying safe: saws, drills, rollers, crushing wheels, fans, trains and ships; Electro Energetics'
  and Power Grid's wires (which are bare, from what voltage they hurt, how far high voltage reaches); chemicals; Big
  Cannons' line of fire; Going Nuclear's radiation; deep water and storms. Drawn from Steward 2.1.0's tool code, the two
  electricity mods' shock code and the pack's configs, Create's stress settings and Maid Brain's own crank. About
  1,800 tokens when loaded.
- **`create_in_this_pack`** (0.7.1): what Create and its add-ons in this pack are for, by role: power, trains, physics
  vehicles, chemistry and industry, cannons and defence, logistics, gear, decoration. From the add-ons' own
  descriptions in the instance's jars (2026-11-20). About 1,700 tokens when loaded. When add-ons come or go, this one
  needs an update.

The three descriptions together add about 300 tokens to every request.

It's a plain skill: its text goes to her AI as it is. (TLM's "knowledge" skills go through a second LLM call with a
10-second limit and come back labelled "Source: Minecraft Wiki".) To change it, put your own copy at
`kubejs/data/touhou_little_maid/skills/maidbrain_spore/skill.md` (`maidbrain_create_work`, `maidbrain_create_pack` for
the Create ones; a data pack above the mod); a skill of the same
name in `config/touhou_little_maid/skills/` doesn't work for this, since TLM then lists the config's description but
loads the data pack's text.

## Hand Crank (Create)

With Create installed, a maid can take the **Hand Crank** task (TLM's task list and the console's Task picker): she
finds a free hand crank near her work area, stands in front of it and turns it while her work shift lasts, powering
whatever it drives. Create Connected's crank wheels count as cranks too. It's Maid Use Hand Crank 1.6.2 (by sch246,
MIT) taken into Maid Brain, behaving the same, with one addition and one removal:

- **Her AI knows what it is.** The original gave the task no description, so TLM's AI saw only the name
  `hand_crank_task`. Now, when the AI picks a task, it reads: turn Create hand cranks to power machines, where she looks
  for them, that she works only in her shift, her power by favorability, that an item frame reverses her, and to use it
  when asked to power or crank a machine by hand.
- **Item frames:** the original let item frames be placed anywhere, past build height and building rights; only the
  part that lets a frame hang on a crank's spot is kept.

How it works for her:
- **Where:** cranks within the search radius of her work centre (her home in home mode, otherwise her master's
  position) or within reach of her (4 blocks); she claims one before walking to it, so maids don't race for it, and
  keeps turning every free crank within reach.
- **Power:** 256 SU at no favorability plus 10 per favorability point, so 4,096 SU at the highest (384). From half
  favorability (192) each turn lasts twice as long, so she keeps two cranks going; at the highest she uses both hands,
  twice again.
- **Direction:** an item frame on a crank (placed against the block behind it) makes her turn it the other way; a crank
  that's already turning keeps its direction.
- **A fixed station:** she may wander between turns (setting `crank.randomWalk`). To keep her at a crank, let her start
  turning, then sit her down; at a fixed station she says a worker's line now and then (the original's lines).
- **Off duty:** outside her work shift she stops.

**Coming from Maid Use Hand Crank:** remove its jar. Maids that had its task fall back to TLM's idle task; give them
**Hand Crank** again. Its settings (`config/muhc-common.toml`) become `crank.*` in `config/maidbrain-common.toml`, with
the same names and defaults (the pack's file had the defaults). Its index of where the cranks are goes with it, and the game
doesn't re-scan chunks it has already indexed: **in a world that had it, break each existing crank and place it again**
so Maid Brain's index has it (new cranks are indexed as they're placed). Those chunks may also log an error once about
the unknown point-of-interest type `muhc:hand_crank` (harmless; the game drops those entries).

**Credits:** the code is ported from [MaidUseHandCrank](https://github.com/sch246/MaidUseHandCrank) by sch246 (MIT); the
worker lines are its texts (CC BY-NC-SA 4.0). The licence and notice travel in the jar as
`META-INF/licenses/MaidUseHandCrank-MIT.txt`.

## Her journal

Each maid keeps a journal, apart from TLM's chat memory. TLM keeps up to 512 messages of her conversation; once a
request reaches `MaidHistoryCompressTokenLimit` it keeps the newest 32 and folds the rest into one short summary (at
most 12 lines, 1,600 characters), re-summarized every time, so details drop out first. Her journal only grows: dated,
with where each entry came from, searchable.

**What goes in**, from three writers:

- **What she reports** (Maid Brain's sensors): badly hurt, nothing to eat, threats, death and tombstone, favorability,
  in the reports' fixed text, with where she was. Only the kinds she's set to report; not "shift over" (the diary
  covers the day).
- **What she decides to keep** (her AI, the `journal_write` tool): what you tell her to remember or that will matter
  (places, where things are, plans, wishes, names, promises), what she saw or found, how she felt, what she concluded.
  Tell her "remember that…" and she should write it; she may also write on her own. At most 40 a day, and nothing she
  already has in the same words.
- **Her diary** at the end of her work shift (at dusk for a maid on the all-day schedule): one LLM request reads what's
  new since her last diary (her new entries and her conversation) and writes a few entries worth keeping (at most 6)
  and a short diary paragraph, in her voice. Only when there's something new, you're online (it counts against your
  tokens, like her chats) and her LLM site is usable; a failed one is skipped and the next covers both days. It goes to
  her LLM site the way worded reports do: nothing lands in her TLM history, no tools, no bubble. The request names you
  as her context line does: name, pronouns with MCA, what she calls you (see *What her AI knows*).

Each entry has a kind (told, saw, happened, felt, thought, or diary), an importance from 1 to 5, the day and the time
on the game clock, and for her own and her sensors' entries the place.

**How she uses it.** With every message, a "From her journal" line in TLM's context: her whole journal while it fits
(`journal.contextChars`, 8,000 characters, about 2,000 tokens); after that, the entries matching the words of the
message she's answering, her newest, her latest diary and her most important, oldest first. Two more tools find the
rest: `journal_search` (by words, optionally only the last few days; a rough stemming lets "chests" find "chest") and
`journal_read` (one day). Search is by words for now; vectors (embeddings) are the roadmap's step 7, phase 3. Since
0.24.3 each word weighs by how rare it is in her journal ("north" says little, "pillager" or "rocks" a lot), words found
together and in order count extra, and only the entries whose words weigh at least half of the best one's come back.
Naming one of the household's places in the search also gives what she knows of the place (as `place_list` says it)
and what she wrote while within 8 blocks of it, whatever the words (not an entry naming another place).

**Reading it.** In Maid Brain's screen, the **Journal** tab at the right of the "To:" line shows the shown maid's journal
in place of the conversation: days as headings, each entry with its time, kind and text (• from her sensors, ✎ her
own, ~ her diary), the diary in italics. Read only; it refreshes every few seconds while open. **Chat** goes back. The
files themselves are plain text: `<world>/data/maidbrain/journal/<her UUID>.jsonl`, one JSON object per line. When TLM's
film brings a dead maid back (with a new UUID), her journal moves with her.

## Errands and places

Roadmap step 4, phases 1 and 2: her AI can act in the world through sixteen tools of Maid Brain's (TLM itself has none
for places or items).

**Places.** Named places belong to your *household*: one list per master, shared by all your maids, each place
recording which maid marked it and on which day. `place_mark` marks a name where you stand (or, with "here", where she
stands); marking a name again moves it. `place_list` lists them nearest first, with distance and way from her;
`place_forget` removes one. Names match loosely: case, extra spaces and a leading "the", "our", "my" or "your" don't
count, and a unique beginning is enough ("store" finds "The Storeroom"); an unclear one ("wheat" with a wheat farm and a
wheat silo) is asked back. Her context names the 8 nearest in every message ("Places she knows"). Saved with the world
(`data/maidbrain_places.dat`); at most 200 per household.

**Her own places (0.21.5).** A place also keeps whose idea it was and how long it stays. Places you ask her to mark are
the household's, for good. On her own (`place_mark` with `mine`), she marks a spot worth coming back to ("the bandit
camp"): hers, for 3 days unless she says otherwise (`days`, up to 30), or until what it marks is gone (`keep` =
`until_gone`, at something she remembers seeing: it goes once she sees it gone). Her own places never take the name of
the household's others or a map waypoint; at most 24 of the maids' own (the oldest temporary one makes room). She marks
some by herself (config `errands.autoPlaces`): Spore's infection at a household place ("infested patch near Home",
until she sees it gone), and up to two a night from her diary (from the spots in her journal, for a few days).
`place_list` says whose each is and until when. 0.21.8: until_gone at a place that's itself kept until gone (an
infection place) waits on the same thing, and at that place's name or what she saw there ("the infested patch") works
if she remembers it there; her own place marked again without `keep` keeps how long it lasts. **Already marked
(0.21.9, the user's choice):** a name that's already marked, with no `at` (or `at` = that place, or what it marks, such
as "the infested patch" there) and no `keep` or `days`, gets "Already marked: … at …, Aya's own, until it's gone.
Nothing changed." whoever asks. An `at` given (here, master, coordinates, another spot) moves it; `keep` or `days`
changes how long it stays, where it is, keeping its note. **One way to say where:** `place_mark`'s `at`, `go_to_place`,
`check_seen`'s place and `lead_to` take a household place, "here" (where you stand), something she remembers seeing
("the infested patch", "the wheat field"), or coordinates ("12 64 -30", or "12, -30" on the ground).
- `lead_to` (where; then follow, stay or return): she leads you there: walks ahead, waits when you're more than 10
  blocks behind (and goes on when you're within 5), stops if you don't come on for a minute ("you stopped following
  her"), and tells you when you're both there ("Led you to the bandit camp."). You must be within 24 blocks to start.

**On your map (0.21.6).** With Xaero's Minimap installed, your household's marked places (not the map's own
waypoints) are ordinary waypoints in a set of their own, "Maid Brain": aqua for the household's, pink for a maid's own,
one or two initials. Kept in step with the places: when you join, within a second of a change, and in each dimension
when you're there. Maid Brain changes only that set (saved with Xaero's own writer) and doesn't read it back as map
places. Xaero draws a set that isn't the current one when its "Render all waypoint sets" is on (it has a key for that).
Config `errands.placesOnMap`.

**Your map's waypoints (0.12.0).** In single player, the waypoints on your Xaero's Minimap count as household places
too, in every dimension: she can go to them, list them, fetch from or put away at them, like any other. Read straight
from Xaero's own files (`xaero/minimap/<save folder>/dim%.../*.txt`), and live: a waypoint you add, move or remove on
the map counts as soon as she next looks (within 2 seconds). Only normal waypoints you can see: not hidden ones, not
death markers. `place_list` says which are from the map ("from your master's map", with their set if it isn't the
default one), and so does her context ("on the map"). `place_forget` leaves them: they go when you remove them on the
map. A household place with the same name counts instead of the waypoint, so you can override one. A waypoint
without a height (Xaero's "~") is placed on the ground there when she walks to it. Not on a server (the waypoints are
on your computer there, not the server's); `errands.mapWaypoints` turns it off.

**Errands.** `go_to_place` sends her to a place on foot, and her AI decides from what you asked: *stay* (for a number
of game hours, 24 if not said, then come back) or *return* (come straight back). Coming back means walking to you when
she follows you, into her home area in home mode. A new errand while she's on one never replaces it: it waits its turn
(at most 5 waiting), and a hand-over joins the hand-over trip she's on if she hasn't handed everything over yet. When
one waits, she goes straight on to it from where she is instead of coming back first (0.12.1: "Went to The Storeroom;
going straight on from there to the next errand (gate)."). Her tools tell her so: for a plan of several steps ("the
lookout, then the beach, then come back") she makes all the calls at once, in order (0.12.1, after she tried to start
the next one when a report came in, which she couldn't then). A step that depends on what she finds, she takes when
that errand's report comes in (0.14.0, below). The same errand twice is refused, so a planned step can't start twice
("that errand is already lined up"; a stay of another length counts as another errand).

**Reports she can act on (0.14.0).** When an errand is done, or she has arrived somewhere to stay, the request that
words her report offers her tools, so she can take the next step of your plan herself: "go to the beach, and if it's
quiet, check the docks" works as one request. Never when you stopped her (recalled, sat down, sent home) or it failed.
The report's event goes into her history before her tool call, so she remembers it in order (event, call, result, her
words); the report waits up to a minute more for her words while she uses tools. She starts at most 3 errands this
way before you speak to her again (`wording.errandToolsLimit`), so she can't wander off on a chain of her own; getting
to safety is never refused for it. Each such report costs a little more (the tool list goes with the request).

**Getting to safety (0.14.0).** A maid falls back on her own when she's *badly hurt* (35% of her health or less, with
a hostile near or whoever hurt her still about) or *outmatched* (60% or less, with 4 or more hostiles within 12
blocks), whatever her task: TLM's combat tasks and the gun tasks of Scorched Guns' maid compat don't keep her in the
fight. She drops her attack target, walks a little faster than on errands, and TLM's own panic (which would run her
from the nearest hostile, wherever that leads) waits. She goes to:
1. the nearest **safe place** in her dimension, within 256 blocks sideways, with no hostile near it. Any household place or
   map waypoint can be one: tell her ("the bunker is our safe place"; tool `place_safe`, which also unmarks one). Her
   place list and context say which are safe;
2. else her home, if she keeps a home area (and it's not where the danger is);
3. else you, if she follows you and you're within those 256 blocks (0.14.1; farther off, she'd walk a long way hurt);
4. else away from the danger (up to three hops of about 16 blocks).

You get a line at once ("Falling back to bunker (15 blocks south-west): badly hurt (6/20), by Husk."). There she stays
until her health is back to 70% with no hostile near, or 5 minutes have passed, eating and healing as usual; if the
danger follows her and hurts her, she runs on. Then she reports ("Got to safety (bunker): badly hurt (6/20), by Husk;
recovered, 18/20 health now.") and goes back to her usual ways, with her task as it was. What she was doing (her
errand and those waiting) is dropped, not picked up again, so she doesn't walk straight back into the fight; the
report says what was dropped, and since it's a done report she or you can start it again. Not again on her own for 30
seconds after a retreat. "Get to safety", "run", "fall back" sends her the same way at once (`get_to_safety`,
optionally to a named place): then she stays there at least an hour, hurt or not. Players never count as danger.
Settings under `safety`.

**Getting up for it (0.14.1).** Whatever she's doing, she gets up to fall back (your call: a maid with Fear of Death,
or just a healthy sense of self-preservation; she's no use to you dead):
- **Sitting** (you had her sit): she stands up, and the line says so ("… Got up for it (she was sitting); once it's
  over she goes back to where she sat and sits down again."). Once she has recovered she walks back to the spot and sits
  down there again, facing the way she did; it's an errand of its own ("go back to where she sat", in the Mind tab's
  Plan), with no report when it works. While there's a hostile near the spot she waits where she is (at the bunker,
  say); if the spot is in another dimension, there's no way there, or it takes longer than an errand's walk may
  (`errands.travelMinutes`, 10), she sits down where she is and tells you why. If something hurts her badly on the way
  back, the new retreat keeps the way back (it's not dropped). She doesn't go back when you gave her something else to
  do meanwhile (a waiting errand), when you stopped the retreat, or when you had her sit again yourself.
- **Asleep**: she wakes up ("Woke up for it."). At night TLM's schedule takes her back to bed afterwards.
- **On one of TLM's seats** (a chair, a reading seat, a picnic mat, a game table): she gets up ("Got up from her seat
  for it."); TLM seats her again as it does.
- **Riding** something: she gets off when she safely can (not while it moves, not with a drop of more than 3 blocks or
  lava below, as `get_off`), then falls back ("Got off the Oak Boat for it."); until then she stays on and checks again
  every half second. Riding **with you** (the same boat, cart or contraption, or on you) she stays aboard: you're her
  way out. Sent with `get_to_safety`, she gets off even then.
- Only a **lead** keeps her where she is (TLM's brain doesn't move a maid on a lead, and walking off would snap it), and
  a maid with no AI.

**"Here" (0.13.1).** In play, "come here and report" sent a maid who keeps a home area back home, not to you: her
"come back" means home. Now `go_to_place` has a third choice for afterwards, `to_master`: from the place she comes to
you, wherever you are by then (she follows you if you move), and tells you what she found when she reaches you
("Went to Beach and came to you. Looked around there: …"); a maid with a home area then stays near you an hour and
goes home (no second report). In a plan of several errands only the last comes to you; the others go straight on.
Her tools say that "here", "back here", "over here", "to me" mean you. As a place's name, "here" (or "over here",
"right here", "where I am") is the spot where you stand when you ask, fixed: "go and wait here", "what's in the chests
here"; as where to bring things (`fetch_items` to "here"), it's to you. And her context has a line on where you are
from her, with the nearest place: "Where her master is: 12 blocks north-east of you, near Home".
`cancel_errand` stops it ("never mind, come back"): with what's waiting (the default), or only this one, and then the
next starts. While she's on an errand:

- she doesn't follow you and isn't kept to her home area (TLM would otherwise walk or teleport her back), and TLM
  doesn't teleport her to you (also not when her chunk unloads); her home area itself stays as it was;
- her task's work stops (an activity of her own in her brain); swimming, doors, healing and picking up items on the way
  go on, and a fright (panic) comes first;
- while she walks, the 3×3 chunks around her stay loaded and move with her (`errands.loadArea`), so she keeps going
  when you're far away; while she *stays* somewhere, nothing is kept loaded: if you leave, she waits there (frozen with
  her chunk) until you come back, and comes back once her time is up. A Servant Bell or Trumpet (any teleport) still
  calls her back, and that ends the errand;
- she gives up when the way takes more than 10 minutes (`errands.travelMinutes`) or she gets no nearer for 40 seconds
  (walled in, a gap she can't cross), and says so;
- on TLM's own seats (a chair, a bookshelf's reading seat, a picnic mat, a game table) she gets up by herself when an
  errand starts, as her work schedule gets her up (0.10.1; before, she said she was "on a mount"); on any other vehicle
  (a boat, a minecart, a horse, a ship's seat) the errand is refused, naming it, and her AI is told to get off first
  (`get_off`, below) if you want her to go;
- making her sit, switching between following and home mode, or a teleport stops the errand and drops what's waiting;
  when one fails (no way, too long), the next waiting one still starts;
- **errands and routines around the home go best in home mode**; follow mode is for her following you. In follow mode,
  TLM Personality's follow movement (its `[maid] followOptimization`, on by default) makes her jump a gap toward you
  whenever you're more than 3 blocks away, on an errand too. With a ditch between her and you, she can go back and forth
  for minutes: at the Field's corner on 2026-12-06 her way to the storage room took four to five times as long, three
  times in two runs (your decision: home mode for such work; follow mode itself is left as it is). Since 0.26.8 (your
  decision, 2026-12-07):
  - **her routine as her task waits while she follows you** (`routines.taskWaitsWhileFollowing`, on): she tells you once
    ("Her routine "Harvest Time" waits while she follows you: set her to Stay home and she starts on it"), and starts, or
    picks up where a switch to follow mode paused it, as soon as she stays home. Besides the jumps, in follow mode
    TLM's following takes her back to you between runs (from about 12 blocks with Personality's return distance of 14;
    teleported from about 16). Making it her routine in the editor says so there instead;
  - **Run once** in the editor, while she follows you and Personality's follow movement is on, adds a line saying she
    may be set back toward you on her way;
  - **set back on her way**: on a walk of an errand, she's back within 1.5 blocks of where she was at least 30 ticks
    before, after having been 2 or more blocks nearer where she's going: progress lost. At the third time in one errand (a routine run is one), she tells
    you once: "On her way to storage room, she keeps being set back (3 times, near 45, 66, 8)", with the likely reason
    when she follows you. Her trace notes each, and the outcome log counts them (`path.set_back`).

You hear how it went as a report (in her conversation, as a toast, worded in her voice with `wording.errands`, and into
her journal): arrived (to stay, and until when), done ("Went to the storeroom and came back", "Brought you 2 Bread and 1
Apple", "...; 1 Apple was gone by then"), failed (with why) or stopped (with why, and how many waiting ones were
dropped); not when her AI itself cancelled it, since she's talking to you then. Her worded version is told to say nothing
the event doesn't (0.9.1: in the first in-game test she claimed a bowl she never brought). Her journal gets it in her own
voice: "Brought Bob 2 Bread", "Bob made me sit", with your TLM Owner Name if you set one, else "Master". Maid
Brain's screen shows the errand in place of her task in the status block. The errand is saved with her, so it goes on
after a reload.

**Her things.** `inventory_list` lists what she carries (her bag as far as her backpack opens it, what Maid
Sophisticated's backpacks add, her hands) with counts and item ids, and what she wears. `give_item` hands you items by
name or id ("bread", "iron ingots", "minecraft:torch"; a count, or all), several kinds in one call: what she has she
brings, and what she hasn't (or not enough of, or can't tell apart: "ingot" with iron and gold) she's told about, so
she can tell you. Straight into your inventory when you're within
a few steps (what doesn't fit drops at your feet, and maids leave it lying); farther away, she walks over first (an
errand), then back home if she keeps one. Bag and backpacks first, her hands last; what she wears she doesn't give
away. Only to you, her master, for now.

**Looking around (0.11.0).** `go_to_place` has `look_around`: when she gets there she turns a quarter at a time,
four times (about three seconds), glancing each way, and tells you what she saw: "Went to the gate and came back.
Looked around there: a Husk about 15 blocks west, coming at you; 2 Cow about 20 blocks north-east (good light)." When
she stays, it's in her arrival report ("At the gate, staying until 14:30. Looked around: ..."). `look_around` does the
same where she stands, at once. What she sees is her sight (below), not the game's list of what's nearby: nothing
behind walls, little in the dark.

## Routines

New in 0.17.0 (roadmap step 10, the user's idea): **routines** are small programs of steps a maid runs for the
household, once or over and over as her task: "three times: go to the field, work as Farm for a quarter of an hour, and
if she carries 32 wheat or more, store it all in the shed; then report". You build them on a grid of pieces, as in
Psi's spell programmer; her AI can write them too. The design is in the roadmap's "Step 10" section and its tab
"Routines build".

**The editor**: "▶ Routines" left of the console's Chat | Journal | Mind tabs, for the maid shown. Left: the
household's routines (▶ marks her routine while her task is Routine; 0.17.5: ▷ the one it would run, kept after Stop
or another task; ✗ one too big for her grid), with New, Copy, Delete, Import and Export (the
clipboard, as JSON) and History (0.17.3, in place of Revert; see below). Renaming a routine that is
a maid's task is fine: she follows it, loaded or not (0.17.2: the household's store remembers renames; a new routine
under the old name takes the name back). The editor grows with the screen (0.17.2): up to 900 × 520 GUI units (1920 ×
1080 at GUI scale 2), with a wider list and palette, roomier buttons and the grid drawn at double size when it fits. Middle: the routine on her
grid, or its JSON (the Grid and JSON buttons). Right: the palette (control, actions, values, sensors, operators,
connectors; search box) and the selected piece's settings: a constant's value (a place, an item, a task, a number,
text, true or false, with suggestions), While's max rounds, and each side's role. 0.17.7: an item piece shows one Item
icon (hover for the item; "taken" or "all" written on it), and selecting it opens a list of every item with its icon,
from the one it holds: type to narrow it (names starting with what you type first, then a word starting with it, then
the rest; ids match too), scroll it with the wheel, click one to set it. Where two items show the same name, the list
adds the mod and the piece gets the id. 0.17.8 (the user's design): **how many** is a piece of its own: a Number (or
any number value: `16 - in_bag(Bread)` tops her up to 16) on the item piece's **count** side, above it as it comes from
the palette, like an Hours piece on a Wait's side; nothing there is all of it (the title says "× 8", "× a value" or "all
of it"). The count is worked out when the step starts; below 1 the step is skipped (her trace says "its count works out
to 0: nothing to take") and the run goes on. For Store, "all" and "taken" are pinned above the item list. A name no item
has turns the piece's border red like any other problem (the selected piece's frame is drawn just outside the cell, so
the red shows inside it). Below: what the checks say (hover for all of it) and Check, Save, Run once, Her routine,
Stop.

- **Pieces** join by being next to each other, side to side: a piece's next or body side joins the flow-in side of the
  piece it faces, a part (place, items, hours…) the output of the value piece it faces, and a connector carries a wire
  through its cell. The flow starts at Start. Markers on the edges: amber for the flow out (next; body with a dot), grey
  for a value's output. A new piece takes the usual sides (flow in on the left, next on the right, its first part
  above, its second below; a block's body on the right and its next below) and turns to what's next to it (a value's
  output to a free part, a step's flow in to a next side). **Mouse and keys**: click a palette piece, then a cell
  (Shift keeps it for more); drag pieces about (off the grid removes); right-click removes; R turns the selected piece;
  Delete removes it; Ctrl+Z undoes (50 changes).
- **Her grid** grows with her favorability: 5 × 5 cells at level 0, 6 × 6, 7 × 7, 9 × 9 at level 3. A routine too big
  for her grid is kept but she can't run it (a maid fonder of you can).
- **Checks** run as you work, the same as the server's: a red frame on the cell and the reason below (places, items
  and tasks that don't exist, a part with the wrong kind of value, nothing wired in, two pieces in one cell…); amber for
  warnings that still save (nothing seen there yet, a loop without an action…). Saving goes through the server, which
  checks again. Names in a routine must be the household's names exactly (case and a leading "the" aside): an errand
  takes "shedd" for "shed", a stored routine doesn't, since a new place could change what it means.
- **The JSON view** shows the routine as her AI writes it (without cells); back on the grid, an unchanged program
  keeps its cells and a changed one is laid out again (0.17.4: when only values changed, a number, a place or an item,
  your layout stays, as it does for her changes). 0.17.3: in colour (keys, text, numbers, true/false/null, the
  brackets and commas dimmer); JSON that doesn't read stays in the view with the reason below, and the place where it
  goes wrong is marked in red (with a bar in the margin) until you change the text. The reason says plainly what's
  likely wrong ("at line 4, column 6: a comma or ] missing just before?", then the JSON reader's own words); a
  missing comma shows at the start of the next item, where the reader noticed it. Her AI gets the same wording. Its layout stays as it was:
  short parts on one line, a step a line, blocks indented. 0.17.4: JSON that reads but has parts the reader doesn't
  know ("palce"), or a key given twice in one place, doesn't go back to the grid or save either (before, a part it
  didn't know was dropped on the way, and a step it didn't know vanished): the status line says what's wrong, with
  what it's close to ("unknown part "palce" for go_to: did you mean place?"), all of it on hover, and each place is
  marked, the key itself where it's the key; the marks and the message stay until you change the text. Check in the
  JSON view checks the text this way; places, items and tasks are checked once it's back on the grid. Her drafts get
  the same checks (a key twice is new for them too).
- **History** (0.17.3): every saved version of a routine is kept, numbered (the first and the last 30; saving the same
  routine again adds none; a rename keeps them). History opens a screen with the versions, newest first: who saved it,
  the day, and what changed from the one before ("work as Farm for 2 h → work as Farm for 1 h", "1 step added",
  "only the layout", "put back version 3"). The one chosen is compared with the one in use as plain-language steps:
  red lines are only in the one in use (they'd go), green ones only in the chosen version (they'd come back). Apply
  saves the chosen version again as the newest, so the one in use stays in the history and nothing is lost; it's off
  when nothing would change, and while the editor has changes you haven't saved. 0.17.5: the list's lines are each
  against the version before (its caption says so); an earlier version the same as the one in use is marked "(same as in
  use)"; a version that only repeated the one before is dropped when the world loads.
- **The automatic layout** places a routine without cells (her AI's, an import, a changed JSON): the flow runs right
  from Start, a body runs on to the right and the next step goes below; parts above and below their step; within her
  grid, a row that runs out of room turns down round a corner and runs back (new 2026-11-23: without it, eight steps in
  a row never fitted even a 9 × 9 grid).
- **Live view**: while she runs the routine shown, the piece she's on is lit.
- **Running**: Run once (an errand, queued behind hers), Her routine (TLM's Routine task, set to this routine: she runs
  it in her work shift, again 10 seconds after each run; an errand from you comes first, and the routine picks up at the
  piece it was on: a Stay with the time it had left), Stop (0.17.3: also during a Work as step, where Routine came
  back before). 0.17.2: a Stay, Wait until or Work as that's picked up
  later (after an errand, the end of her shift, getting to safety) goes on where it began: she walks back there first
  (when she's more than 3 blocks off), and the time it had left counts from when she's there; with no way back, it goes on
  where she is. A step that fails stops a run once with a report; as her
  task, she stops it (back to Idle) and tells you why, unless the routine checks `last_step_worked`. A routine's steps
  are quiet: you hear from the Report piece, a failure, and the end of a run once (0.17.2: not when the run's last piece
  was a Report, which said it; the end is still in the report list, her journal and the Mind tab). 0.17.6: the end says
  what the run moved and what she has of it now ("Ran the routine "If and Report": took 8 Wheat Seeds, stored 8 Wheat
  Seeds; in my bag now: 21 Wheat Seeds."), counted as `in_bag` counts; her AI is told to give numbers only as the report
  gives them (in play she had repeated the count of an earlier report, from before she stored the seeds). A Wait until
  whose condition already holds doesn't wait at all; since 0.17.6 the Trace says so ("... : already true: no wait").
- **Work as**: she does one of her TLM tasks where she stands for a while, as if it were her task and that spot her home
  (a circle of TLM's work radius, 12): her task is switched and put back after.
- **Items** (0.17.8): one kind per item piece, `{"item": "Bread", "count": 16}`, the count any number value (`{"-": [16,
  {"in_bag": "Bread"}]}`), or `"all"` / left out for all of it; Store also takes `"all"` (everything but her food) and
  `"taken"` (what she took in this run and hasn't put away or handed over since). A list of kinds (her AI's way before, and older routines') is read as one step
  per kind, each with the rest of the step. An older routine's counts become number pieces in a free cell beside their
  item (its count side if it has one, else up, left, right, down); where there's no room, or a list was split, it's laid
  out afresh. A count paused mid-step (an errand came) picks up with the count it started with.
- **Her AI**: the tools `routine_list`, `routine_read`, `routine_draft` and `routine_run` (once, or as her task) and the
  `routines` skill (the JSON, the pieces, the limits, how to write one). A draft with problems comes back with each one
  and where it is ("steps 2 › place"), and she fixes it in the same round. She may change your routines; you hear of it,
  and the version before is kept (History in the editor). 0.17.2: when she changes only values (a number, a place, an
  item), your layout stays; a change of steps is laid out afresh. Her context names her routine ("Her routine: …").
  0.17.3: her routine task needs no stopping for an errand (any errand pauses it by itself, and `come_here`,
  `go_to_place` and `cancel_errand` say so); when she stops it herself with `cancel_errand` it only pauses, as for an
  errand (the time left kept, the walk back after), and waits half a minute for the errand she asks for next; with
  `cancel_errand` "routine" she stops it for good (her task becomes Idle), for when you tell her to. A paused step is
  named as not done yet in her context ("paused at line 3 of 7 (work as Farm for 2 h, 55 min left): not done yet"),
  and the report at the end of her shift says where her routine paused instead of "done with Routine for now".
- **Mind tab**: Plan shows "Routine: Morning harvest (her task)" with where she is ("repeat, round 2 of 3 › if › store
  all Wheat at shed"); Trace shows each piece as it runs.
- **Limits** (in the config): a loop goes round at most 64 times, a run does at most 256 actions, at most 200 values are
  worked out a tick; a routine holds at most 200 pieces.

### Phase 3, its first part (0.26.0)

Agreed with you on 2026-12-03 (the breakdown, and your choice A for how Until sits on the grid); the exact forms are
Planner's draft (`planner/routines-phase3-spec.md`).

- **Try** (a shield in the palette's control pieces): `{"do": "try", "steps": [...], "else": [...]}`. When a step in its
  steps fails, the rest of them is left, its Else runs (it may be left out), and the routine goes on after the Try. On
  the grid it's like an If without a condition (its steps on the right, next below), and the Else piece follows it as it
  follows an If. Nearest first: the piece right after a failed step still takes it when it's an If, While or Wait until
  reading `last_step_worked` (or the new `last_step_why`), as before; then the innermost Try; else the run fails, as
  before. A value that can't be worked out inside a Try (dividing by 0) is a failure too (`bad_value`). A Try never takes
  your word (sat down, called, a mode switch), getting to safety, a Stop, or the run's limits (64 rounds, 256 actions):
  those stop or pause the run as they did. A failure in an Else goes to the next Try out.
- **Why it failed**: the sensor `last_step_why` gives the reason's key, the same word her outcome log writes
  (`no_way`, `no_room`, `nothing_found`, `bag_full`, `place_gone`, `carries_none`, `timeout`, ...; the skill and Spec
  list them all), `""` when the step worked. New keys for what the routine engine only said in a sentence before
  (`place_gone`, `carries_none`, `work_task_gone`, `work_cant`, `bad_value`), and a Take that got none because her bag
  was full now says `bag_full` (it was `nothing_found`, "none there", like a Take that found none). A Take picked up
  after a pause with all its counts already met is done now, not failed ("nothing left to take: done").
- **Work as until** (your suggestion's Until piece, a flag after the Work as): `"until": CONDITION` on Work as ends the
  step when it holds, checked as it begins (already true: no work, "already true: no work" in the trace) and every 20
  ticks she works; its hours stay the most. On the grid the Until piece sits right after its Work as (on the Work as's
  next side), its condition above it, the next step after it. 0.26.6 (your decision): when an until that reads her eyes
  (`ripe_at`, `crops_at`, `crops_seen_ago`, `hostiles_in_sight`) holds while she works, she looks around once (four
  quarter turns, three seconds) and decides again: the step ends only if it still holds, so crops that ripened behind
  her while her head was down are seen first. An until on her bag or her container memory ends at once, as before.
  0.26.7 (your decision, with *Looking around in the background*): she no longer spends three seconds on it. In the tick
  the until holds she glances toward each way she hasn't looked within `coverTask` (60 ticks; at most three glances, at
  once), and it's read again: the step ends only if it still holds. Since she looks round in the background as she
  works, most of the time no glance is needed.
- **What she remembers of a place**, six sensors, each the number her outcome log writes for it: `containers_known`
  (place), `looked_in_ago` (place, hours since she looked into the one she looked into least lately; 100,000 for never),
  `room_at` (item, place: how many fit by her memory, in items), `ripe_at` and `crops_at` (place: ripe crops, and all
  crops, she remembers within Work as's reach of it), `crops_seen_ago` (place, hours). They are her memory, not the
  world: crops ripen while she's away, and one look at a field may not take in every crop, so `ripe_at` is at least
  what's ripe. In the test world "work as Farm until `ripe_at(Field) = 0`" ended her half hour after 59 to 159 ticks;
  at the first harvest none of the Field's 24 crops was ripe, so the until held at once and she didn't work at all
  (0.26.1, corrected: 0.26.0's notes said she hadn't seen the Field yet; she knows its crops as she arrives, Planner's
  find).
- **Notes** beside the steps, never run: `{"achieves": "...", "applies_when": CONDITION, "assumes": ["..."], "from":
  {"by": "master" | "maid" | "planner", "goal": "...", "model": "..."}}`. The grid has no piece for them; the editor keeps
  them through grid edits, the JSON view shows them, History says "only its notes" for a version that changed only
  those. `from` says who wrote the steps: a save whose steps differ from the version before writes yours (the editor) or
  hers (her draft); a new routine keeps the `from` it comes with (one the planner wrote). Her draft without notes keeps
  the ones the routine had. Checked: limits (achieves 400 characters, assumes 8 of 200), `applies_when` true or false; a
  place or item in `applies_when` that isn't there is a warning only, since notes never run.
- **New checks**: a Try with nothing in it that can fail, `last_step_why` compared with a word that's no reason ("did you
  mean no_room?"), a step that reads the step before as the routine's first piece, in `until` or in notes, an `until`
  that never changes.
- **The editor**: Try, Until and the six sensors and `last step why` in the palette, with icons of their own (nine new
  ones in the atlas, which is full now at 64).

### Item classes (0.26.2)

Phase 3's part 4, from Planner's spec (`planner/routines-calls-and-classes-spec.md`, section 1). An item class is `#`
and an item tag's id, written where an item's name goes: a Take's, Store's or Hand over's item, and the item of
`in_bag` and `in_containers` (not `room_at`: kinds stack differently, so room for a class has no one answer).

- It counts as one kind (one class a step), and counts are of the class as a whole: `{"item": "#c:seeds", "count":
  16}` is 16 seeds of any kinds, `"count": "all"` all of them. What the tag holds is read when the step runs.
- When there is more than was asked, she takes the kind there is most of first, then by item id: in each container as
  she visits them (a Take), or over her bag (a Store; a Hand over over what she carries). A Take of a class is done in
  one round (no second round to pick between loose matches, as a name like "iron" has), and (0.26.3) stops once it has
  its count, the containers she remembers holding the class first.
- `in_bag` of a class is all its kinds she carries (bag, backpacks and hands); `in_containers`, all its kinds in her
  memory of the containers there.
- Getting fewer than asked is done, as for one kind; none fails with the usual keys (`nothing_found`, `bag_full`,
  `no_room`, `carries_none`, `nothing_left`).
- The checker: no such item tag is an error with the nearest ones; a tag with nothing in it now, a warning; a class in
  `room_at`, an error.
- The editor: an item piece holding a class shows a small `#`; typing `#` in its settings lists the item classes that
  match above the items (0.26.4; the usual ones first, each with how many items it holds).
- Classes worth knowing in this pack (the skill names them): `#c:seeds`, `#c:crops`, `#c:foods`, `#minecraft:logs`,
  `#minecraft:planks`, `#c:ores`, `#c:ingots`.
- Outcome log: a step moved by class has one `kinds` entry with the class as its `item`, `asked`, and over its kinds
  `believed`, `found` (a Take) and `moved` as totals, and `got`, the real items moved and how many of each. A run's
  `items` stay by real item.

### Calls, what a routine takes, and Return (0.26.3)

Phase 3's part 5, from Planner's spec (`planner/routines-calls-and-classes-spec.md`, section 2).

- **A routine can take up to two values**, named in its `takes` (`[{"name": "what", "type": "item"}]`; a name is 1 to 16
  of `a-z`, `0-9`, `_`; a type is `number`, `bool`, `text`, `place`, `item` or `task`), and uses them as `{"arg":
  "what"}` wherever a value of that type goes: a count, hours, a condition, a report's text; a place, item or task also
  in a step's `place`, an item's `item` (`{"item": {"arg": "what"}, "count": "all"}`), Work as's `task`, a sensor's
  place or item. A routine that takes values can't be run by itself (Run once, her routine, `routine_run` refuse it,
  and so does a run that somehow starts with one): only called.
- **A Call** (`{"do": "call", "routine": "Put away", "with": {"what": "#c:seeds", "where": "storage room"}}`) runs the
  routine's steps in its place, as if written there. A place, item or task is given as a name (an item may be a class,
  not `all` or `taken`) or as the caller's own arg of that type; a number, true-or-false or text as any value of that
  type, worked out once as the Call is reached. A failure inside goes to the nearest taker (in the called routine
  first, then a Try round the Call); its actions count toward the run's 256; `taken` is the run's; `loop_count` is of
  the called routine's own loops. A call gives no value back.
- **Return** (`{"do": "return"}`) ends the routine it stands in: in a called routine, the caller goes on after the Call
  (not a failure: a Try round the Call doesn't run its `else`); in the routine that was run, the run ends, done.
  **Stop** still ends the run, from anywhere (the lead's choice, 2026-12-04).
- **No recursion:** a routine can't call itself, directly or through others; checked on every save and as a run
  begins. The limits (200 pieces, 16 deep) are for the routine with its calls filled in.
- **A run is of what it began with:** as it begins, every call is filled in with the called routine's steps (and the
  names it was given), and the run holds that (`expanded` in her run's saved state); a routine saved meanwhile is used
  from the next run on. A caller whose called routine is gone doesn't start (`routine_gone`); one whose call no longer
  fits (it gives what the routine doesn't take, or not what it does), or that reaches itself, doesn't start either
  (`bad_call`). A renamed routine is still found by its callers, and the editor and `routine_read` show its new name.
- **Changing or deleting a routine others call** is allowed, with a warning naming the callers whose calls no longer
  fit (your choice, warn and allow).
- **The checker:** a call names a routine of the household (the nearest when it doesn't); it gives every value the
  routine takes and nothing else, each of the right type (a place, item or task by a name that's there, or a passed-on
  arg); the called routine's own errors are named; a Stop anywhere in what it calls is a warning (it ends this run too);
  in a routine that takes values, a Stop and a value never read are warnings; a step after a Return is never reached.
- **`routine_read`** has `filled_in`: true shows the routine as a run of it runs it, its calls filled in (with
  `called_hash`).
- **The editor:** a **Call** piece (with the actions) has its routine in its settings (the household's routines
  offered as you type) and a side for each value it takes, above and below, by the called routine's order; a piece on
  such a side knows the type it gives (a place piece offers places). A **Return** piece is like Stop's. An **Arg**
  piece says its name (`{what}`); an item piece takes `{what}` for the item a routine takes. With no piece picked, the
  settings show **what the routine takes**, typed as `what: item, where: place`; a routine that takes values has no Run
  button. Three new icons (Return, Call, Arg); the icon sheet has a fifth row. The network version is 12 (each
  routine in the editor's list carries what it takes).
- **Outcome log** (Planner's asks): a step inside a call has `call`: the innermost called routine, its `steps_hash`,
  and the step's line there. That `steps_hash` (and `called_hash` in the filled-in JSON) is of the called routine's
  steps with the names it was given written in, so two calls of Put away with different places have two; 0.26.4
  adds `call.hash`, the called routine's own hash as saved (of its JSON, as a run line's `hash`), the same for every
  caller and argument. A run's `steps_hash` is of what ran (the filled-in routine), and its `def` line has `expanded`
  (the filled-in JSON) and its `steps_hash`; neither moves with a called routine's notes or cells (0.26.5: in 0.26.4
  they did, as the filled-in calls' `called_routine_hash` was inside what they were taken over; Planner's find).
- New reasons with words: `routine_gone`, `bad_call`.

### The editor's last parts, and sharing between worlds (0.26.4)

Phase 3's parts 6 and 7.

- **A crossing:** a connector piece (the palette's *Crossing*) that carries two wires straight across each other in
  one cell, up to down and left to right. In the JSON it's two connectors in one cell; the checker takes two that cross
  straight, and nothing else, in one cell. It counts as one piece.
- **Your layout kept when steps are added or removed in the JSON view.** Steps that stay keep their cells (matched by
  kind, in order, block by block). A removed step's cells become connectors that carry its wire on. A new step takes the
  first connector on the wire where it goes (so a step replaced by another takes its cell), or the free cell where its
  block's wire ends, its parts on the free cells beside it; a part whose value changed shape is placed again beside its
  step. When a new step has steps of its own, or has no room on its wire (between two pieces that touch), or the grid
  wouldn't read back as the routine, it's laid out again as before, and the status line says which it was.
- **Work as's tasks under one icon** (your suggestion): a task piece shows the Work as glyph; the task is named in its
  tooltip and settings, and picking the piece lists her tasks with each task's icon in the settings, as items are
  listed; typing narrows the list.
- **Item classes in the item list:** typing `#` in an item piece's settings lists the classes that match above the
  items.
- **Sharing between worlds:** a folder in the game's config, `config/maidbrain/routines`, one `.json` a routine.
  - **Share** (under the list) saves the routine shown, then writes it there, and every routine it calls (by the names
    they have now); a file of the same routine is replaced, and it says so.
  - **Shared…** shows the folder's routines in the list (one this world has a routine of the same name for is
    marked ≡); a click imports it: the routines it calls that this world doesn't have come in first under their own
    names, those it has are left as they are; the routine itself comes in under its name, and where this world has
    one of that name it becomes that one's next version (0.26.5, your choice; its History keeps the one before; the
    same again changes nothing). In 0.26.4 it came in beside it as "Name (2)".
  - Any routine's `.json` put in the folder by hand works too (named by its `routine`, else by its file's name).
  - An import is checked as a save is: a routine that names a place or item this world doesn't have isn't imported,
    and the status line says why. 0.26.6: it then opens in the editor unsaved, under its name, with its problems
    marked, so you can put it right there and save it (before, you added the place or went through the clipboard).
  - The folder is the server's: in single player, your game's `config`. Network version 13.
- **Planner's asks after 0.26.3:** the test world's `-Ptwalso=<folder>` saves the routines a routine calls; `call.hash`
  on a step line inside a call; the skill says a Stay, Work as or Wait until lasts at least 20 ticks.

## Doors

Roadmap step 11 (0.15.0). TLM's maids open vanilla-type doors only when they're in `#minecraft:wooden_doors` (and fence
gates), though their pathfinder plans through any closed door that opens by hand; other mods' own kinds of door are walls
to them. So a maid would walk into a closed copper door and stay there, and never plan a way through a sliding barn door.
Maid Brain opens the rest, on her way, and closes what she opened once she's through (unless another maid is coming
through, or she's more than 8 blocks off by then), as TLM does with wooden doors:
- **Vanilla-type doors that open by hand** but aren't in that tag: vanilla copper doors, Create Deco's andesite, brass,
  industrial iron and zinc doors, The Beyond's portelain and brittle metal doors, FramedBlocks' framed door, Infernal
  Expansion's luminous door. Doors that need redstone (iron doors, Create Deco's locked doors, Spore's reinforced doors,
  WariumCE's steel door, ...) stay locked to her, as they are to you.
- **Other mods' doors** that open by right-click: she opens them as your right-click would, as you (so a door that checks
  who may pass checks you). Let's Do Hearth & Timber's sliding barn, hayloft and stable doors are listed in
  `#maidbrain:maid_doors`; any other block whose id ends in "door" and that has an open state counts too (setting
  `doors.guessCustom`). `#maidbrain:not_maid_doors` keeps any out (it holds Alex's Mobs' End pirate door and Cult of
  Azazel's grand and maze doors). A door that doesn't open for her is a wall to her for 10 seconds; she looks for another
  way.
- **Keycard doors** (Create: Lights & Controls): with a card in her hands or bag whose code matches the door, she swipes
  it: the door checks the code, beeps, opens and closes itself after 5 seconds, as for you. Without such a card the door
  is a wall to her path, so she doesn't walk up to it at all. She never sets a door's code. 0.25.3: an open one she has a
  card for is planned as shut, with a door's cost, since it shuts itself 100 ticks after it opened: her walk out of the
  bunker was planned through the open door she had come in by, which shut as she got to it (162 ticks against 146,
  four times out of four in your run of 2026-12-03).
- **Powered doors** (Create: Stats & Power): opened with your clearance (the door's roster, lockdown and power rules
  apply as to you); one you may not pass is a wall to her path.

TLM's maid setting "open doors" covers all of these: off, she opens none of them. The log says at startup whether her
pathfinder takes other mods' doors ("Maid Brain: doors on (keycard doors on, powered doors on)"), and names a door that
refused her ("Maid Brain: Skadi can't open the ... (her card was refused)"). Settings under `doors`.

## Her own pathfinder

Roadmap step 11 (0.16.0); the design is the roadmap's second tab, *Pathfinder design*. Every maid gets Maid Brain's
navigation in place of TLM's (a subclass of it, so everything that asks a maid's navigation for something gets the game's
own answers), and her walks are planned by Maid Brain's search:

- **The search** plans over the blocks her feet can be in, with each move's cost in ticks: walking (slower on soul sand,
  honey, cobweb), stepping up half a block, jumping up to 1.25, dropping as far as her health allows (a point of damage a
  block past 3, keeping at least 8 health; since 0.24.9 diagonally too), climbing ladders, vines and scaffolding, doors and gates she may open (TLM's
  and 0.15.0's kinds), swimming at the surface and under water (within two thirds of her breath), getting into and out of
  water. A jump up a block costs her 9.5 ticks over walking and a step down half a block 1.6 (0.24.7, measured on hills
  of steps in a row). Blocks are judged with the game's own rules (so other mods' pathfinding fixes count), then TLM's maid rules,
  then the doors. She's 1.5 blocks tall, so she gets under a slab ceiling, where TLM's pathfinder rounds her up to 2.
- **Currents**: a step in water costs the time it takes with the current (Create: Atmospherics' river data, read
  directly; flowing water's own flow). She points upstream just enough to hold her course; where the current is too
  strong for any course, she makes for the side where she'll climb out and lets it carry her. So she crosses at the ford
  when the banks are high, walks upstream first when that lands her nearer her goal, and takes a bridge when it's quicker.
- **On land** (0.16.1) she steers along the path's line: on a straight run she aims a block ahead (up to a door or gate),
  against any drift across the line (she moves 0.38 blocks a tick on an errand and keeps over half of it each tick, so
  heading for each step's centre made her swing past every corner, up to half a block), and slows before a drop she'd
  fly past when the way on turns or goes up. Steps she's carried past count as made (she doesn't turn back for them),
  and when she lands on a later step's block after a drop, she goes on from there.
- **Her swimming** is her own while she's on Maid Brain's path: she gets the game's lift over a bank she swims into (TLM's
  swimming skips it), swims at 1.8 blocks a second at an errand's pace, faster on her own walks (setting `swimBoost`).
- **Speed**: an instant search on the live world answers at once (TLM's tasks ask "can I reach this?" a lot); when it
  runs out of steps (2,000) or time (5 ms since 0.17.6; 50 before), a full search on a worker thread, on a copy of the
  chunks around (up to 192 blocks from her), finishes the plan and its path replaces the first, once she's following it
  (a search that only asks whether she could get there leaves her walk as it is, 0.17.6). Copying costs about 1 ms for
  128 blocks around her; a search step about 2.5 µs on the dev server, about 22 µs in the pack (measured in play,
  2026-11-24: 2,000 steps in 45 ms, nearly a whole tick, hence the time limit).
- **On her way** she plans again when she falls behind or a block on her way ahead changes (a wall built in front of
  her), and gives up after three new plans that didn't get her on.
- **Where a walk to a block ends** (0.24.5): the game's ground navigation moves a goal in a solid block up to the first
  free block above it, and one in the air down to the block above the ground, which is where the game's pathfinder
  stands a mob on that block. Hers stands her feet in the block itself when its top is lower than a full block (a chest,
  a slab, farmland, a bed), so the block above such a block was a goal she never reached: at every visit to Skadi's
  storage-room chest, an instant search of about 1,900 steps and a full one of about 1,300 on the worker, both "no way
  to the goal", and the same on her walk home (the user's Mind trace, found by Planner). For her own walks (errands,
  getting to safety, sitting back down) she now plans to where she stands on the block in her pathfinder's terms, and to
  a block she uses from beside it (a container or anything else with a block entity, a door, a gate, a trapdoor) also
  from beside it, at its height, a block lower or a block higher: a chest under a shelf she reaches from its side. Going
  back to sit where she sat, only the spot itself. 0.25.3: TLM's tasks' walks too, where she stands on the block only
  (not from beside it, which would move where TLM's tasks stand her): TLM's Farm task walks to the Farmland under a crop,
  and all 10 walks `path stats` left to TLM's pathfinder in your run of 2026-12-03 were these. Following you keeps the
  game's way.
- **Left to TLM's pathfinder**: a scope switched off (settings `ownWalks` for errands, getting to safety and sitting back
  down; `following`; `tasks` for TLM's tasks, idle strolls and reachability checks), a walk while she stands on a Sable
  ship or to a spot inside one (Sable makes TLM's pathfinder plan in the ship's own coordinates), and a walk hers finds no
  way for while TLM's does.
- **Seeing it** (lines since 0.16.1): `/maidbrain path show [maid]` draws her path for you as lines, seen through the
  ground: white walking, yellow climbing, blue swimming, red jumps and drops, orange doors, grey a path of TLM's; the
  steps behind her dim, the step she's making for in a small cyan box, a cyan line from her to the point she's heading
  for that moment, and a box at the end (green: her goal; red: as far as a search got). `/maidbrain path show [maid]
  search` also marks every block her searches looked at (from her next search on), a cross on each, blue for soon
  reached through green and yellow to red for late, bright where the search went on from, dim where it only reached
  (these hide behind blocks). `hide` stops it, `path stats` says what her pathfinder did since the start; 0.25.2: then a
  line for each kind of walk it left to TLM's pathfinder, the most first: whose walk (her own walks, following her
  master, TLM's tasks), why (this kind of walk off in the settings, a ship, "nowhere to stand where she is", "TLM's found
  a way hers didn't"), how many, and the last case (the maid, where she stood: in and on what, riding what; what the walk
  was for, as her trace says it); the first of each kind also goes into the game's log. Her own
  walks' plans show in the Mind tab's Trace (0.17.6: with what for and who asked: "planned her way to a Chest at 46 66 17
  (her errand): ...", "... to a dropped Wheat Seeds at ... (TLM: ...)", "... (only a check)" when the search only asked
  whether she could get there); if she ever stays within 1.5 blocks of a spot for
  two seconds on her way while moving, her trace says so with what the path asked of her there ("went round in circles
  near ...", for every kind of walk), so does the game's log (`logs\latest.log`: "Maid Brain: Skadi went round in
  circles ..."), and `path stats` counts it.

Not covered by tests: following a real player (the dev server has none), walking on a ship, add-on tasks (Gunner,
Maidsoul Kitchen, Steward), several maids at once. Tested in play (0.16.0, 2026-11-22): across the river on your log
crossing to the bunker, through its keycard door; she ran in circles at the crossing for a while and briefly on a bumpy
patch. The bumpy patch is reproduced and fixed in 0.16.1; the crossing isn't reproduced yet (a copy of that stretch of
your world on the dev server, walked from five directions, never circles): the circling note in her trace says what
the path asked of her if it happens again.

## The Mind tab

Roadmap step 9 (0.13.0; the sketch: [Mind tab sketch](https://claude.ai/artifact/4qPjj8sZ8tQ1gPgmKRXEgt)). The third
tab, **Mind**, beside Chat and Journal, holds instruments for looking into the shown maid's mind: to watch it at work
and to find out why she did something. While it's shown, her status shrinks to one line (what she's doing, health,
food, following or home, schedule) and the console buttons step aside (they're on Chat and Journal), which leaves 20
lines; the message box stays, so you can ask her something and watch. At the top: **Plan · Trace**, and **Details**
(a switch for the raw data behind each line).

**Plan**: her errand and those waiting, as an outline: each errand (● the one she's on, ○ waiting, with its place in
line) and under it its steps: ✓ done, ▶ now (in yellow, with its progress: "37 blocks east to go", "3rd of 4 quarter
turns", "until 15:30"), ○ to come (with how far), ↷ skipped (coming back, when she goes straight on to the next one).
Below: the request it came from ("Asked at 14:02: “…”", when her AI started it). With Details: each errand's tool and
call id, each step's type, place and timers, and her brain (activity, walk target, path), her loaded area, home mode.
With no errand: "No errand now" and what she does instead. It's a tree from the start, so plans with if-then (later)
show their branches without a new format.

**Trace**: what went on in her AI, newest at the bottom like the chat, each conversation together under the line
that started it (your message, a report, an errand, her talking to herself), even when another went on meanwhile:
» your message, → her tool calls (the tool and its arguments in words: "go_to_place · Beach · return · look around"),
← what they returned, « her words, ⚠ and ✉ reports (alarms and news) and their wording, ● errands asked, ✕ what went wrong (a failed request,
a tool call written out as text). A click on a line's time (▸) opens that conversation: everything in full, the
requests to her LLM site (what for, whether tools were offered, how many messages; with Details, since 0.26.8, its
characters by part: "system 9,512, history 82,700, Self-Talk lines 24,314 (87; 116 older left out), newest 10,020" and
the tool list's size, "34 tools, 30,860 characters"), what your LLM site counted for each answer (0.26.8: "her site
counted 49,212 tokens in (31,488 from the cache, 17,724 not), 186 out, for the chat", from DeepSeek's cache figures, or
OpenAI's), the raw data (a call's JSON and id), and "show the whole request": exactly what was sent (her character setting, the summary, her history, your
message with its context), with "back to the trace". Kept in memory: her last 80 events and the whole of her last 8
requests, gone when the game closes. Ordinary chat requests show only when opened or with Details.

**Your word on it** (0.25.1, roadmap step 12 phase 1's last part; the design in the roadmap tab "Her own initiative"):
- **Marks**: in the Trace, an errand's or a run's end (its report, or the line where it ended without one) and a
  routine step's end can be marked. Open its line (a click on ▸), then "mark it: ✓ good · ✗ bad"; a box opens under
  it for a note if you like (Enter marks it, Esc drops it). The mark goes into her outcome log (a line of kind
  `feedback`, for the sleep pass that will read it later), into her journal as something you told her ("Master marked
  it bad: Errand failed (cage): …. Master said: "ask me first"", importance 3 for bad, 2 for good; a routine step's as
  "… marked it good: in the routine "Harvest Time", store all Wheat at bunker: done"), and into the Trace ("✗ You
  marked it bad: …"); the line you marked says "marked good" or "marked bad" on its right. You can mark it again;
  the latest counts.
- **■ Stop**, in the header while she's busy (an errand, one waiting, a routine, her routine task between runs): it asks
  at the top of her Plan what then: "she comes to you" (a `come_here` errand) or "back to her usual ways" (or "never
  mind"). It ends her errand and those waiting, reported ("Errand stopped (…): her master stopped her."), and her
  routine for good (her task becomes Idle, as the routine editor's Stop; the user's choice). In her outcome log the
  errand or run is `stopped` by her master (`how` `mind_stop`), and a `feedback` line with verdict `stop` says what she
  was doing and what then: every stop is your word on it too. The Trace says "■ You stopped her: …".

**In the game log (0.21.8).** Config `mind.logTrace` (default `OFF`) also writes the trace to `logs\latest.log`, one
line per event starting `[Mind]`, with the maid's name, her day and time, the kind and the whole text (a tool's result
uncut up to 4,000 characters; line breaks as `\n`), so it can be read after the game is closed: `AI` her master's
messages, a one-line note of each request, her tool calls with their arguments (the JSON and call id after `|`), what
they returned, her words, reports, errands and errors; `ALL` also her pathfinder and routine steps (many lines). For
example: `[Mind] Skadi, day 152 14:03, call: place_mark · infested patch near Field | {"name": …} · call_7`.

## Her sight

Roadmap step 8 (her senses), layer 1: what she actually sees (`senses/Sight`), so far used by the look-around only
(her context, her threat line and TLM's own nearby list still see through walls; replacing them is a later layer).
Starting values, to tune by play (`senses.sightRange` 48, `senses.centreAngle` 60, `senses.sideAngle` 100):

- **Field of view** from her eyes along where she looks: within 60° of it she sees what something is; out to 100° she
  only notices that something is there, at half the distance; behind her, nothing.
- **A clear line**: rays from her eyes to its head, middle and feet, through the game's *visual* block shapes: glass,
  panes and iron bars are see-through, solid blocks and leaves aren't, grass and flowers don't block.
- **Size and distance**: things smaller than about 0.9° (an item on the ground beyond about 17 blocks, a chicken
  beyond about 47) she doesn't see; 48 blocks at most.
- **Light** where the thing is: from light 8 up she sees fully; darker, less (at light 0 about 5 blocks); burning or
  glowing things she sees anyway; night vision helps, blindness and darkness don't.
- **Weather** shortens it out in the open: her sense of the weather (0.17.1), so with Create: Atmospherics drizzle a
  little, rain and snow more, a thunderstorm, blizzard, fog or sandstorm a lot (fog to about a third); under water, 10
  blocks at most.
- **Hiding**: the game's own visibility (sneaking, invisibility, mob heads).
- **Making it out**: what she sees clearly (in the centre, within three quarters of her range) she names ("a Husk",
  "Bob, your master", "Remilia, a maid", "Bread on the ground"; a name tag within 16 blocks); the rest is "someone",
  "an animal or creature" or "something on the ground", marked "too far or dark to make out". She notices what's
  coming at her or her master, what's asleep, what moves.

**Getting off (0.10.2).** `get_off` gets her off what she rides when you ask (or want her to go somewhere): not while
it moves (the vehicle or what carries it, about a block a second or more), not where she'd drop more than 3 blocks,
not above lava; she says which. Off a vehicle you drive, she keeps off it until you stop driving it (TLM would put a
following maid straight back on; at most ten minutes). Getting *on* is TLM's and Create's: with TLM's "Entity Riding"
switch on (her settings), a following maid boards a vehicle you drive (a boat, a horse) when you're within 3 blocks,
and gets off when you do; a Create seat seats a friendly mob that lands on it or that you lead there on a lead and
right-click the seat with (right-clicking an occupied one throws her off and seats you); Create's seats count as rails
for walking, so maids don't wander onto them.

**Create's seats (0.17.5).** Create seats any mob that steps onto a free seat, and her own pathfinder (0.16.0) walked
her over seats: it read Create's "rail" (Create's way of keeping mobs off) as a real one. Skadi sat down on her way to
the field and her routine waited there. Now a seat takes a maid only when it's chosen: you lead her onto it (the lead
and a right-click on the seat), she takes one herself (for later: a tool or routine step), or you're aboard a Create
contraption near her (16 blocks: she follows you onto a train). How she got on is kept with her. On a seat for no such
reason (from before 0.17.5, say) she gets up at once; on the train she followed you onto, she gets up once you've left it
and it stands still. Her pathfinder reads a block that says "rail" without being one (nor on one) as keep off, as the
game's does: she goes round it, over it only when there's no other way. Setting: `errands.createSeatsOnlyChosen`.

**Containers at places (0.10.0).** The containers at a place are the storage blocks within 8 blocks of its spot
sideways and 4 up or down (`errands.containerRadius`, `containerHeight`; at most 24, the nearest, `containerMax`): what
TLM counts as a chest (vanilla chests and barrels, TLM's snack cabinet), shulker boxes, and the block tag
`maidbrain:storage` (by default also Create's item vault; add your own in a data pack, e.g. KubeJS's
`kubejs/data/maidbrain/tags/block/storage.json`). A double chest counts once, and is at the place when either half
is in its reach; she remembers it by either half (0.26.7, Planner's find: one remembered by the half just outside a
place's reach was missing there). She walks from one to the next (the
nearest next), and opens each in plain view: she looks at it and reaches out, the lid or the barrel's front opens with
its sound, and it's a game event (a sculk sensor hears it). She reaches in only with nothing in between (not through a
wall), and waits up to ten seconds for a chest someone has open, then leaves it.

- `fetch_items` (from a place; items by name or id, a count or all there is): she takes them and then brings them to
  you (`to` = master, the default), keeps them (`keep`), or carries them to another place and puts them into its
  containers ("bring 10 iron from the storeroom to the forge"); then she comes back. A name that fits one item exactly
  ("iron ingots", "bread", an id) is taken where she finds it, and only that item (0.21.3: "wheat" is never Wheat
  Seeds, also when she saw only seeds there). A loose one ("iron") is matched against what she finds:
  if one kind fits, she goes back for it; if several do (iron ingots and nuggets), she takes none and says which ones,
  so you can tell her. As much as her bag holds; what wasn't there, or didn't fit, goes into her report.
- `put_away` (at a place; items, or everything): each kind into a container that already holds it, the rest wherever
  there's room; "everything" leaves her food (she eats to heal) and what's in her hands.
- `look_in` (a place): she goes, opens every container, comes back and tells you what's there.
- `place_contents` (a place): what she saw in its containers when she last looked, and when, answered at once. She
  remembers only what she saw herself when she opened them (up to 64 containers, saved with her), so it can be out of
  date; `fetch_items` tells her what she saw there before, and a loose name she saw two kinds for is asked back before
  she sets off. `place_list` says when she last looked into a place's containers. With her eyes for blocks (0.19.0),
  also the containers she has seen there but never opened ("You've also seen 2 containers there you haven't looked
  into: a Barrel, 2 Chest").
- `recall_seen` (what, optionally a place; 0.19.0, with her eyes for blocks): what she remembers seeing, answered at
  once (see *Making sense of it*).
- `check_seen` (what, optionally a place; 0.19.1, with her eyes for blocks): an errand to go and look at something she
  remembers and say how it is now (see *Making sense of it*).

Reports: "Brought you 5 Bread from the storeroom. Not as asked: "iron" could be Iron Ingot (20) or Iron Nugget (5), so
none of it (say which); no Gold Ingot there.", "Took 3 Iron Ingot from the storeroom to the forge.", "Put away 10 Wheat
and 3 Cobblestone at the storeroom.", "Looked in the containers at the storeroom: 3 containers: ...", or a failure
("there are no containers at the cage", "she found none of it").

**Come here (0.10.0).** `come_here` brings her to you on foot. A maid who follows you just comes back (if she's near
already, nothing happens). A maid who keeps a home area either stays near you for some game hours (2 if not said),
walking along, and then goes back home (she doesn't fight meanwhile: her task's work is paused on an errand), or, with
`then` = follow, follows you from now on, as the console's Follow button does (her home area is kept for later). It
waits its turn like any errand; her AI is told to stop the errand first when you want her now. Reports: "Here with
you; staying near you until 14:30.", "Back home after staying near you.", "Came to you; following you from now on."

Not yet (later phases of step 4): taking a seat herself ("sit next to me on the train"), getting to safety on her own, your map's waypoints as
places, places in other dimensions (she walks only; portals are out), other players; containers on Sable ships or
Create contraptions (not found: they're not in the world's own blocks).

### Her eyes for blocks (0.18.0)

Layer 2, phase 1: she sees the blocks that matter (the kinds of the block census: containers, workstations, beds,
seats, doors, crops, lights, glow, fire, machines, infection, explosives, portals, signs, spawners, landmarks, ores,
thrusters, hazards, warnings) and remembers each as she saw it. Settings in `[senses]`: `blockSight` (on),
`passiveGlances` (on) and `glanceTicks` (10), `raysPerBlock` (3), `raysPerGlance` (160), `blockMemory` (1000),
`fadeTicks` (24000, a game day), `recheckTicks` (60, 0.18.1), `creatureGlances` and `threatsFromSight` (both on, 0.20.0),
`recentEvents` (on, 0.21.0), `coverTask` (60), `coverIdle` (200), `aimEvery` (3) and `cropStageTicks` (5000) (0.26.7, see
*Looking around in the background*; also in `/maidbrain sight tune`).

- **When she looks:** a glance every half second wherever her head points, as she walks or works; look_around's four
  quarter turns; the glances when she arrives on an errand. A change in her view while she watches (a door closing,
  a chest taken) is seen at once.
- **What she sees:** what's in the centre of her view (60° each way), near enough for its size (a full block 48
  blocks, a torch about 42, a candle 25), with enough light at the face she'd see (in the dark a tenth of that, unless
  it gives off light: torches yes, chests no), through glass, panes and iron bars but not walls or leaves, and not
  under 10 blocks through water. At the side of her view she only notices that something is there.
- **What she remembers:** each block once (a door's lower half, a bed's foot), with the state that matters (open,
  lit, ripe, taken, firing) and when she first and last saw it. It's her belief: what changes behind her back stays as
  she saw it until she looks again, and what she sees gone leaves her memory. What she does to a block herself (cut a
  crop, open a door, break or place a block: a game event that names her) she knows without looking (0.24.6). At most
  1,000 blocks; a torch or an ore
  away from her household's places is forgotten a game day after she last saw it.
- **look_around** names them: "Around you: an open Oak Door 9 blocks east; a lit Furnace 4 blocks north-east; 6 Wheat
  Crops 6 to 7 blocks north-east, mostly ripe" (what could hurt first, then what matters most, nearest first).
- **Seeing what she sees:** `/maidbrain sight show [maid]` draws her glances in the world for you (lines from her eyes
  green where they got through, red where stopped; the blocks she saw in their kind's colour, dim when only noticed
  at the side; those she turned away: grey out of view, blue too far, purple too dark, red hidden, white left for her
  next glance; her field of view in cyan (centre) and teal (side)); `hide` stops it. `/maidbrain sight tune` lists her
  sight's numbers; `/maidbrain sight tune <name> <value>` sets one for this session (range, centre, side, angle,
  fullLight, raysPerBlock, raysPerGlance, glanceTicks; operators or the single-player world's owner), `tune reset`
  puts the config's back. `/maidbrain sight memory [maid]` says what she remembers, by kind and the nearest, and how
  long her glances take (and of that, how long the lines and newly looked-through cubes); `/maidbrain sight memory
  [maid] kind <kind>` lists the blocks of one kind she remembers, with their ids.
- **Passive glances save work (0.18.1):** a block she saw lately just as she remembers it, or one hidden from about
  where she stands, isn't looked at again for `recheckTicks` (3 seconds); look_around always looks afresh.

### Looking around in the background (0.26.7)

Your idea (2026-12-05): looking is part of how she goes about things, not only a step she takes. She keeps, for eight
directions, when each was last in the centre of her view, and one passive glance in `aimEvery` (3) goes where a fresh
look is worth most instead of where her head points: the ways she hasn't looked lately (every way within `coverTask`,
60 ticks, while she's busy: an errand, a routine, her TLM task at work; `coverIdle`, 200 ticks, otherwise), and during
a Work as, where her remembered crops are likely to have ripened since she last looked that way (growth as a random
process, a stage every `cropStageTicks`, 5,000, until she learns the real rates). A direction scores the sum, over what
it holds, of how much it matters to what she's doing times the chance it has changed, plus how long it's gone unseen
(active perception; the design is in *Her own initiative: plan and technical overview*, section Attention). A glance
costs about 0.1 ms, one in three aimed costs nothing more, and her head doesn't turn: it's her attention, not a show.
0.26.8, for trying in game (your idea, meant to go again later): `senses.aimTurnsHead` (off) turns her head the way an
aimed glance looks, over a few ticks; her task or you may turn it back.
`0` for `coverTask` or `coverIdle` turns aimed glances off then. The deliberate look_around (and a routine's Look
around) stays as it was; it's meant to become her "full look" later, with what she sees described by her AI.

- **Her farm search brought forward:** TLM's farm task looks for a crop to cut on its own clock, 120 to 239 ticks after
  a search that found nothing, and doesn't ask her memory. So she could know a crop had ripened and stand waiting for
  her own task. Now, when her memory holds a ripe crop within her work area and her farm task has nowhere to go, its
  next search is brought forward to now (at most every second; when that search finds nothing, not again for 10
  seconds). In a Work as and when Farm is her own task.

### Making sense of it (0.19.0)

Layer 2, phase 2: what she sees becomes things she can talk about.

- **Areas:** blocks of the kinds that come in patches gather into one thing in her memory when they're within 2
  blocks across and 1 up or down of each other: a field of wheat (each crop's stage kept, so "30 Wheat Crops, 15
  ripe"), a copper vein, a cluster of glow lichen; fire, infection, hazards and hazard markings by kind (a patch of
  mixed infested blocks is one patch). Two patches become one when she sees the blocks between them. An area counts
  once toward her 1,000. Memories saved by 0.18.x are gathered into areas when the world loads.
- **`recall_seen`** answers from her memory without looking again: "where did you see a furnace?" ("a lit Furnace,
  12 blocks north of you (…), at the forge, seen this morning (about 3 hours ago)"), "is the wheat ripe?" ("a field
  of 30 Wheat Crops, 15 ripe…"), "is the bunker door shut?" (what: door, place: bunker). A block's name or id finds
  it ("iron door", "ripe wheat"); so does a kind ("doors", "crops", "lights", "containers", "dangers"); with nothing
  asked, a summary by kind. It says that things may have changed since, and (0.19.1) marks what's old enough that it
  may well have: a door, a fire, a light, a seat or a machine seen over a game hour ago, crops or infection over a
  quarter of a day ago.
- **`check_seen`** (0.19.1): when it matters now and her memory is old or missing, she goes and looks: to the nearest
  thing she remembers by that name (stopping within 4 blocks of it), or, with a place, to that household place. She
  looks all round there and tells you at once, before walking back, how it is now against how she remembered it:
  "Checked on the Cherry Door at lookout: a shut Cherry Door (it was an open Cherry Door when you saw it this
  morning)", "a field of 29 Wheat Crops, 20 ripe (it was … 15 ripe …)", "… as you remembered it", "(new to you)", "…
  that you remembered: gone now", or that she couldn't see it from where she stood; who else was in sight is
  added. With nothing remembered by that name and no place, she says she doesn't know where to look. Like every
  errand, it lines up behind the others; recall_seen points her to it when its answer is old.
- **Her age words:** "just now", "a little while ago", "this morning (about 3 hours ago)", "tonight", "last night",
  "yesterday afternoon", "3 days ago" (days run from 06:00, as the game's do).
- **The look of a place:** about 40 coarse lines from her eyes (all round, up, and at the ground ahead) in words:
  indoors (a room's size and ceiling, windows, doorways, ways out), a cave (natural rock all round), under a roof,
  inside walls open to the sky, outdoors (open ground, among trees), water, lava or a drop nearby, dark or dim. In
  look_around ("Where you are: …"), in her errand look-arounds, and in her context.
- **Hazards:** in her context (*Hazards she's seen nearby*: fire, infection, armed or lit explosives, lava, firing
  thrusters, spawners, powder snow and the like), and reported to you as she sees them: fire or infection at or
  near one of your household's places (within 32 blocks of a named place, a map waypoint or her home area), and an
  explosive armed or lit anywhere ("Fire at the farm: 3 blocks burning, the nearest 12 blocks north of her"). A
  hearth fire (on netherrack, magma or anything else that burns forever) isn't a hazard, nor is a campfire (a light).
  The same hazard at the same place is reported again only after `reports.hazardCooldown` (300 s). Worded in her
  own voice with the threat reports (`wording.kinds` with `threat`, or `hazard` itself).
- **Errand look-arounds** add the place and up to six of the blocks that matter there to her report ("…; the place:
  outdoors, open ground; around: an open Oak Door 6 blocks east…").

Not yet: fetching and putting away that start from containers her eyes remember (they still find a place's containers by looking
round when they get there), her container memory filed with her block memory, an area split when the blocks between
its halves go (it stays one area), and phase 3 (the Mind tab's Senses view, the view through her eyes).

### Seeing creatures (0.20.0)

Layer 4's other half ("the tracks of moving things"), decided 2026-11-25 with option C: what used to scan the world
through walls goes by her senses.

- **Her half-second glance** takes in creatures too: living things and items on the ground, with her creature sight's
  rules (field of view, a clear line, light, size, weather, sneaking; made out in the centre, only noticed at the side).
  A creature she saw a moment ago, still where it was, isn't looked at again for a second; at most 48 lines a glance,
  nearest first.
- **A short-term creature memory** (not saved): per creature, what it is to her, whether she made it out, when she
  first and last saw it, where it was last, which way it was going, what it was doing ("coming at you"), and how often
  she has seen its kind lately (for the attention layer later). Items are forgotten half a minute after she last saw them,
  animals after two, hostiles, people and maids after five.
- **Felt:** whoever hits her is known to her, where it struck from, even unseen; up close she knows what it is.
- **What goes by it** (`senses.threatsFromSight`, on): threat reports ("Saw a Husk (5 blocks east)."; "Saw 3 threats;
  the nearest, an Ogre (9 blocks north, coming at her)."), her context's *Threats near her*, getting to safety (the
  threats she has seen in the last 10 seconds or felt; a place to fall back to counts as dangerous only if she has
  seen a hostile near it in the last two minutes), the routines' "hostiles in sight" (her latest glances). Off: the
  scan as before. **Until she can hear** (layer 3, next), a threat behind her goes unnoticed until she turns, it hits
  her, or you tell her.
- **recall_seen** answers for creatures too: "where did you see the Ogre?" → "an Ogre, last seen 15 blocks east of you
  20 seconds ago, coming at you". Its description now tells her AI that what she saw is kept there, not in her chat
  memory (in a test she answered "do you remember what the wheat field was like?" from the chat instead).
- **Where her master is** (her context) adds whether she has seen you lately: "(in sight)", "(you last saw your master
  2 minutes ago)", "(you haven't seen your master lately)".
- **The ray visualiser** draws the creatures in her glances (light cyan: made out; yellow: only noticed; fainter cyan:
  seen a moment ago, not looked at again; red: hidden; blue: too far or too dark; white: left for her next glance).
- **`/maidbrain sight memory`** adds the creatures in mind and the creature glances' cost.
- **Cost** (dev server): a glance with 50 cows in view 0.23 ms (the 2-core workspace).

### Her recent events (0.21.0)

What happened around her and to her, as she perceives it: the "recent events" of her picture of the world (layer 4),
from what she sees and feels; hearing (0.22.0) adds what she hears. It takes over Self-Talk's environment events,
which see through walls (32 blocks) and reach only its next idle line: switch those off with
`event_context.enabled = false` in Self-Talk's config (`config/maid_self_talk-common.toml`, or its page in TLM's AI
settings).

- **What goes in:** her hurts with their cause ("was hit by a Husk (2 times)", "was shot by a Skeleton", "fell"; the
  same cause within 5 seconds counted; a blow from further than 4 blocks is "something" unless she has made it out);
  catching fire and running out of air under water, while it lasts and how long it lasted; her kills, one event per
  fight ("killed 3 Husks and a Skeleton"; a fight ends half a minute after its last kill); deaths she saw (in her
  glances of the last second and a half): people (players, villagers and other NPCs), maids and owned animals always
  ("saw a Husk kill a Villager", "saw her master's Wolf die (lava)"), other creatures only when she, her master or
  another maid killed them ("saw her master kill 2 Zombies"); her master hurt where she sees him ("saw her master hit
  by a Skeleton", one per cause a minute); her own death, and being brought back at the shrine (her record follows her
  to her new self).
- **Kept** short-term: the latest 40 per maid, not saved.
- **Her context**, *What she noticed lately*: the newest 6 of the last 10 minutes, with their age; "nothing lately".
  Self-Talk's prompts pick the line up too, until Maid Brain's own musings take over.
- **Her journal** (with `journal.sensors`): the notable ones: deaths she saw that matter ("saw", importance 4 for
  people and maids, 3 for owned animals), catching fire and running out of air (as they start, "happened" 3), her
  fights once they're over ("happened" 2), being brought back ("happened" 4). Her hurts, her master's hurts and kills
  she only watched stay short-term.
- **Setting:** `senses.recentEvents` (on).

### Her hearing (0.22.0)

Step 8's layer 3, cut to what the sound census showed the server can hear. Her ears are the census's hooks: every
sound the server plays (creatures' voices and steps, doors and chests, a note block, a bell, TNT's fuse), blocks
broken (the server's level event, with the block), and a few game events: a shot fired (Scorched Guns' guns: which
gun, and whether it's silenced), a cannon's shell leaving the barrel (Create Big Cannons), lightning, an explosion.
Machines, campfires and furnaces play only on the client, so she doesn't hear them yet.

- **How loud at her ears:** as the game does it, full at the source and down to nothing at its range (16 blocks, or
  16 × volume when louder: a note block carries 48, a gunshot 64, a cannon 128); then **muffled** along a line from the
  sound to her head, each block between taking off a share: wool and carpet 85%, a solid block 55%, a closed door,
  trapdoor or gate 40%, water or lava 35%, part blocks (slabs, stairs, fences) 30%, glass, panes and bars 25%, leaves 10%.
  Starting values, to tune by ear (`/maidbrain sight tune muffleSolid 0.6` and so on, for the session).
- **Whether she notices it:** over her threshold (`hearThreshold`, 0.05 of a sound at full volume right by her);
  rain she sees or hears on the roof doubles it, a downpour and thunder raise it more; asleep, only loud sounds
  (0.4), and she stays asleep. Three times over the threshold she hears it **clearly** and can tell what it is ("a
  Zombie groaning", "stone breaking", "a door opening", "a gunshot (a Revolver, by the sound)"); fainter, she can't
  ("something groaning", "a creak", "a boom", "a faint note"). A maid is known by her voice, a person is "someone".
- **Where:** one of eight directions, close by (under 8 blocks), nearby (under 24) or far, above or below; off by an
  angle and a share of the distance that grow with distance and muffling; through much ("from somewhere to the north").
- **What comes of it:**
  - a creature heard goes into her **creature memory**: heard clearly, she knows what it is and whether it's hostile;
    it's one track with what she sees of it, and seeing it settles where it is. A hostile of the threat mods heard just
    now is **reported** like one seen ("Heard an Ogre (about 15 blocks north-east, behind a wall).", same setting and
    cooldown), counted by **getting to safety** at where she thinks it is, and in her context's *Threats near her*
    ("an Ogre, heard about 15 blocks north-east of her 20 seconds ago, behind a wall");
  - into her **recent events**: an explosion, a shot ("heard 3 gunshots nearby to the north"), a cannon, blocks
    broken, a door or chest, a note block, lightning close by, a bell or a fuse, and deaths she hears but doesn't see
    (people, maids, owned animals: "heard a Villager die nearby to the west"). Explosions, shots, cannons and deaths go
    into her journal, gunfire at most once per direction in 10 minutes (0.22.2; the events still count every shot);
  - a creature she **saw die**, killed, or **heard die** (its death cry, also through a wall) leaves her creature
    memory at once (0.22.2): it's no longer among the threats near her;
  - an **explosion, a cannon or gunfire at a household place** while you're more than 48 blocks from it is reported
    ("Heard an explosion at Storage room (about 20 blocks north of her).", with `reports.hazards`, once per place and
    kind per `hazardCooldown`).
- **Not news:** her own doings (a door she opened, a block she broke, since 0.24.3 a chest she opened, since 0.24.4
  whatever a door she opened as you or with a keycard does in the next 10 seconds, since 0.24.6 a crop she cut in a
  Work as), what she sees
  happen anyway (a chest someone opened in her sight is theirs), and a sound she
  keeps hearing at the same place (per kind and 16-block cube; 6 times, 20 for gunfire, explosions and the threat
  mods' hostiles, the count halving in 5 minutes): she's used to it, it still moves her creature memory (and getting
  to safety still counts a threat she's used to) but makes no events or reports.
- **What breaks through (0.22.1):** an escalation is news again and starts the count over: an attack, a mob
  banging on a door or breaking it down ("heard a Husk banging on a door close by to the west", into her journal; the
  server's level events 1019 to 1021), a hostile close by (within 8 blocks) with next to nothing between (it got in),
  and a hostile, shot, explosion or cannon twice as loud as she's used to from there (a door left open, the fight
  coming nearer).
- **What a sound is** comes from its name ("entity.zombie.ambient", "block.stone.break", "block.wooden_door.open") and,
  for the sounds the name doesn't tell, a data map: `data/<namespace>/data_maps/sound_event/audible.json`, keyed by
  sound id, with `kind` (creature, steps, break, place, door, container, explosion, gunshot, cannon, thunder, note,
  alarm, other, ignore), `alarm` (low, medium, high), `words` (her words when heard clearly) and `range` (blocks).
  Maid Brain's own entries name a creeper's and TNT's fuse, a raid horn, a bell, and keep fireworks from counting as
  explosions; the pack can add more through `kubejs/data` and `/reload`.
- **Seeing it:** `/maidbrain sight show` also draws each sound: a box at the source with a line to her head, green
  heard clearly, yellow faintly, blue one she's used to, grey and crossed out under her threshold, magenta skipped for
  the line limit; brighter when louder at her ears; a white cross where she thinks it was. `/maidbrain sight memory`
  adds what she heard lately and the cost, and (0.22.2) where the time went (her ears, who hears, muffling, her take,
  what came of it) and the longest tick (with how many went over 2 ms). Measure with `sight show` off: its drawing
  counts too.
- **Cost:** a sound no maid could hear is dropped at once; a muffling line only when the sound could reach her
  threshold unmuffled, kept a second per source block and head block, at most 40 new ones per maid per second
  (`hearRays`), loudest first; her weather (rain and thunder raise her threshold) read every 30 seconds (0.22.2;
  it asks Create: Atmospherics for a forecast too); a report's household check only when you're away. On the dev server, 50 cows mooing around her as in play, in the rain (about 8 sounds a
  second): 0.063 ms per maid per second; every cow every second (50 a second): 0.25.
- **Setting:** `senses.hearing` (on). Off: as in 0.21.

## Recording what she perceives (0.23.0)

For study (Planner's experiments replay what she really saw and heard through two reasoners): a file per maid of
everything she perceives, one JSON object a line. Off unless you start it; nothing of it runs while no maid is
recorded.

- `/maidbrain record start [maid|all]` starts it (the nearest of your maids, a named one, or all of yours that are
  loaded), `/maidbrain record stop [maid|all]` ends it, `/maidbrain record` says what's being recorded (lines, size,
  time on the server). `senses.recordOnLoad` (off) starts one for every maid with a master as she loads, a new file
  per maid per session. `senses.recordMaxMB` (64) caps a file.
- The file: `logs/maidbrain-senses/<date_time>-<maid>.jsonl`. Every line has `t` (the game time, never the day time)
  and `kind`:
  - `start`: the format version `v` 1, the mod's version, her name and UUID, the dimension, day and day time, how it
    started, every `sight tune` value in force and the senses switches; `stop`: why (command, world stopping, size
    cap, maid gone) and the count of lines per kind. No `stop` line: the game ended abruptly.
  - `self`, once a second: where she is, her head's yaw and pitch, the dimension when it changes, asleep, sitting,
    riding.
  - `seen`: a creature newly in sight, moved 2 blocks or more, or with a new hand, doing or made-out: its id (her
    track's, the creature's UUID), her words for it, `madeOut`, `view` (centre or side), where, how far, what it was
    doing, `hand` (an item's id, `""` for a hand she saw empty, left out when she couldn't make the hand out), and,
    once she has made it out, its type and whether it's hostile, a player (`person`; villagers aren't), a maid, her
    master, an item.
  - `left`: out of her sight for a second: `how` (hidden, far, dark, turned, died, gone, asleep, unseen), `last` (her
    last sighting), where it was and how fast it was going. For `hidden` (0.23.4), `cover`: what hid it as she sees
    it: the block her line stopped at, how far off, how wide (from where the last stopped line on one side met it to
    where the last on the other side did, a quarter block a step, `capped` past 24 blocks to a side) and the yaws of
    its edges. It counts only the cover between her and where it went: a wall seen at a slant whose far end lies
    beyond comes out shorter.
  - `heard`: a sound over her threshold (ones she's used to too): what kind (`sound`), her words, where she thinks it
    was (`est`, give or take `r`), which way, how far, how muffled, clear, used to it, how loud over her threshold, the
    gun where her ears name it, and `track` when her memory linked it to a creature. `through` (0.23.4): what it came
    through on its way (solid, wool, glass, leaves, liquid, door, partial), left out for nothing: glass, water, leaves
    and partial blocks muffle without `blocked`, which counts only solid blocks, wool and closed doors.
  - `event`: one of her recent events made or merged (id, key, how, count, words).
  - `pause` and `resume`: she's unloaded, and back.
  - The nearest named place within 16 blocks (`place`, and `pd` its distance) on `self`, `seen` and `heard`.
- **What she perceived, and what's true:** everything outside a line's `truth` is what she perceived; `truth` is the
  game's own word, for scoring a reasoner only: a creature's type she never made out; for a sound, its id, where it
  really was, and what made it where the game says (`how` "named" by its event, "spot" a creature exactly at the
  sound's spot; none for a mob at a door, which her ears only guess, nor for redstone, pistons or a cannon's firer;
  a block's id for a machine's sound).
- **Her hand-reading (0.23.0):** what someone holds she makes out like everything else she sees, as a small thing: within
  12 blocks in good light, less in the dark, rain or fog, in the centre of her view, the holder made out
  (`/maidbrain sight tune hand`). Her creature memory keeps it (`Tracks.Track.hand`).
- **Looking again (0.23.0):** a creature that stays put gets a full look (a line from her eyes) again every 3 seconds;
  before, it was never looked at again and stayed in sight behind a door closed after she saw it. On the dev server, 50
  still cows in view: 0.376 ms a glance (0.392 before). 0.23.3: "stays put" means within half a block of where she last
  gave it a full look, and a glance that skips the look leaves her memory where she saw it (before, within a block of
  where her memory had it, and the skip moved her memory to where it really was: one walking at 2 blocks a second, a
  block a glance, was now and then "seen" behind a wall for up to 3 seconds, its `left` line late and placed at its
  hidden spot).
- **Scripted scenes (0.23.3, a dev tool; 0.23.4: thirteen scenes and a seed):** `./gradlew runScenes` sets up
  Planner's scenes on a dev server and records every round (see *Building and testing*).
- **Cost:** with one maid recorded, a few comparisons per creature she sees and a small object per line for the
  writer, which has a thread of its own; the record command and `sight memory` say the time spent. A few hundred
  KB to a few MB an hour per maid (estimated).

## The outcome log (0.24.0)

Roadmap step 12, phase 1: Maid Brain counts how her errands, her routine runs and their steps turn out, so that what
she has done can be counted later rather than guessed: by the planner's models (step 13: how long a walk takes against
what her pathfinder said, how often a remembered count in a chest is still right, what Work as yields where and when),
and, since 0.25.0, by her own track record in her messages (see *What she makes of it*, below). The fields are the
design's (the roadmap tab "Learning from experience") with Planner's (`planner/outcome-log-fields.md`, confirmed with
Planner on 2026-11-29).

- The file: `data/maidbrain/outcomes/<her uuid>.jsonl` in the world (beside her journal's folder), one JSON object a
  line, written on a thread of its own. It follows her when TLM's film brings her back as a new maid, as her journal
  does. Lines older than `outcomes.days` (60) game days go when the file is first written to in a server's run (by
  game time, which `/time set` doesn't move); Work as steps, the routines' `def` lines and `version` lines stay with no
  limit, and so do the marks on them (0.25.2).
- `kind` `feedback` (0.25.1): your word on an outcome from the Mind tab: `on` (the id of the errand, run or step line
  it's about), `verdict` (`good`, `bad` or `stop`), `note` (yours; for a stop, what then), `what` (the line in her
  trace you marked, or what she was doing when you stopped her), `by` (`master`). Kept exactly as long as the line it
  marks (0.25.2; it went by its own age before: a late mark outlived its line, a mark on a Work as step went first).
- `kind` `version` (0.24.8): which version of Maid Brain wrote the lines after it (`mod`, `t`, `day`), written before
  the first line a version writes to a file whose last version line names another or that has none. Her pathfinder's
  `expected` changed in 0.24.5 and 0.24.7, so a route's time over `expected` compares only within one version.
- Every line: `v` 1, `id`, `t` (game time at its end), `day` (as her journal counts it), `tod` (ticks of the day),
  `kind`, `what` (in words), `outcome` (`done`, `failed`, `cancelled`, `stopped`), `why` (`key` and `args`, the
  errand's why key: `no_way`, `nothing_found`, `no_room`, ...; not when done), `by` and `how` for one called off (her,
  with `cancel_errand`; her master, with `sit`, `follow`, `stay_home`, `stop`; `safety`; the game), `ticks` from start
  to end and `paused` of them (her routine task set aside for an errand, the end of her shift, getting to safety).
- `kind` `errand`: a plain errand (`errand`: its kind, `fetch_items`), `mode` (0.26.9, Planner's ask: `home` or
  `follow`, TLM's home mode as you set it, at the errand's end), its `place`, `dim`, `at` (where she stood), `bag`
  (what she had, by item id) and `hp` (her health then and at the end), and `items` its steps moved (`taken`,
  `stored`, `given`, by item id).
- `kind` `run`: a routine run (`routine`, `hash` of its JSON, `as`: `once` or `task`, `mode` (0.26.9: `home` or
  `follow` at the run's end, read past a Work as's own home mode)), its `actions`, `ended` (the line
  it stopped at), `bag`, `hp`, `items`. The first time a routine's hash comes up in her file, a `def` line with its
  JSON goes in before it, so a run can be read again after the routine has changed.
- `kind` `begin` (0.26.6, for Planner's simulator, section 11 of its build design): what she believes as a run begins
  (its calls filled in, before its first step) or as a plain errand begins; `in` is the run's or errand's id, `what` the
  routine's name or the errand's kind. Herself and the moment: `mode` (0.26.9: `home` or `follow` as it begins), `at`,
  `dim`, `place` (the household place she's at),
  `bag` and `hands` (by item id), `free` (empty slots in her bag), `hp`, `food`, `favorability`, `master_near`,
  `hostiles`, `raining` (as the sensors give them), `weather`, `season`, `term`. `places`, one entry for each place the
  routine names: `exists`, `at`, `dim`, `known` (the containers she remembers within its reach), `looked_age` (ticks
  since she looked into the one she looked into least lately; none if never), `in` and `room` (by item id, for the
  items it names, as `in_containers` and `room_at`), `crops` (as a Work as line's, when she remembers crops there) and
  `boxes` (each container she remembers there, nearest the place's spot first, at most 16, then `boxes_more`: `at`,
  `age`, `free`, `items` of the named ones). 0.26.7: `master`, where she believes you are from her own senses: `at`,
  `age` (ticks since she last saw or heard you) and `by` (`sight` or `ear`); none if she hasn't seen or heard you since
  she last forgot. `names`: each item name and class it uses, to the ids it means now (at most
  32 a name, then `names_more`); `tasks`: each Work as's task, as written, to TLM's id.
- `kind` `step`: one action, in the routine language's word (`op`: `go_to`, `come_to_master`, `stay`, `work_as`,
  `take`, `store`, `look_in`, `look_around`, `hand_over`, `wait_until`, and for plain errands `return`, `accompany`,
  `lead`, `follow`, `recover`, `flee`, `sit`). A plain errand's walk is one action with what it was for: the walk to
  a place and the Take there are one `take`, as a routine's Take is. `in` is the id of its errand or run, `line` its
  line in the routine. Each has `place`, `dim`, `at` and `path` (`plans` her pathfinder made, the `longest` in blocks,
  blocks `walked`, not counting a jump such as a teleport, `circling`; 0.24.3: `tlm`, how often TLM's pathfinder planned
  her walk instead, a ship on the way or her own pathfinder off, only when it did; 0.26.8: `set_back`, the times she was
  set back on her way, only when she was), and as fits:
  - `master` (0.24.3, only when she saw her master during the step, from her sight alone): `seen` (ticks she had him in
    sight, as her recent events count "seen now"; 0.25.2: at most the step's `ticks`, where it could be a tick or two
    over) and `nearest` (the nearest she saw him, in blocks).
  - `walk` on one that begins with a walk: `dist` (straight line), `expected` (her pathfinder's ticks: the first plan
    that reached the target, counted from the walk's start; else the first plan's, with `partial` true), `planned_at`
    (0.24.1: when in the walk that plan was searched, in ticks from its start: on a long walk the first plan that reaches can
    come late, and `expected` is then mostly ticks already walked), `actual`, `short` (blocks short when it ended; 0
    arrived; missing, not known), `from` (a place she set out from), `from_at`, `to_at`, and `left` (0.24.1: true only for a
    walk she left out partway, below).
  - Take, Store, hand-over: `kinds`, one for each kind asked (`item`, `asked` with 0 for all, `moved`; a Take also
    `believed` and `age`, what her memory of the place's containers said before, and `found`, what the ones she opened
    held as she opened them); `opened` and `known` (containers she opened, containers at the place); a Store `free`
    (free slots she found), `free_believed` and `fit` (all of it went in).
  - `boxes` on a container step: each container she opened against her memory of it (`at`; `age` since she last
    looked, `kinds` she believed in it, `same` found as believed, `diff` and `more`; no `age` for a first look).
  - Work as: `place` (0.24.2: the household place she works at, within 6 blocks of where she stands), `task`, `asked`
    and `worked` (ticks with the task switched on), `gain` (her bag at the end minus at the start, signed: seeds sown
    are negative), `bag_left` (something else moved items in or out of her bag meanwhile: you in her inventory, TLM's
    Wireless IO, or a pause in between), `gain_at` (0.24.6: `first` and `last`, the worked ticks at which her bag had
    more of something than at the look before, looked at every 20 worked ticks and at the end; none when nothing came
    in), `crops` and `crops_end` (her block memory's crop areas within her work range: ripe, total, age, the ticks since
    she last looked at or changed them; 0.25.2: `stages`, per crop by block id, how many she remembers at each value of
    its `age` state from 0 to its last, e.g. `"minecraft:wheat": [0,2,0,5,0,0,0,7]`), `season`, `term` (Ecliptic
    Seasons), `weather` (her own reading). 0.26.6: `cuts`, the crops she cut in the step, counted at TLM's own harvest
    call (every farm task's, add-ons' too; yours and other maids' aren't counted), and `cuts_by` (by the crop's block id);
    `until_looks`, how many times her until held and she looked around before deciding (their ticks are in `worked`).
    0.26.7: `until_looks` counts the times she checked before deciding, now at once, and `until_glanced` the glances that
    took; `nudged` and `nudge_saved`, how often TLM's farm search was brought forward because she knew of a ripe crop,
    and the ticks of its wait that cut short; `crops.bounds` (and `crops_end.bounds`), the box of the crops counted,
    `[x1, y1, z1, x2, y2, z2]`, so two places whose reach takes the same crops can be told apart.
  - 0.26.6: a step leading her master (`lead`) has a `walk` to the place, with `waited`: the ticks she stood waiting for
    him to catch up (in `actual` too).
  - Stay and Wait until: `asked` (the ticks it was to last); a Wait until that ran out of time fails with why `timeout`.
    A routine's look-around, stay or Wait until names no place; since 0.24.4 its `place` is the household place within 6
    blocks of where she was.
  - A routine's action that couldn't start (its place gone, nothing left to take): failed with why `start`. 0.26.0: with
    its own key (`place_gone`, `carries_none`, `nothing_left`, `work_task_gone`, `work_cant`) and the sentence as its
    argument; a Take with nothing left to take after a pause is done instead.
  - 0.26.0 (Planner's spec, section 8): a routine's failed step that was taken says by what: `caught` "try", or the kind of
    the piece right after it that read `last_step_worked` or `last_step_why` ("if", "while", "wait_until"); its line is
    written once the run knows (the next piece, a pause or the run's end). A Work as with an until has `until` true and,
    done, `ended` "until" or "hours"; one whose until held as it began, `passed` true (worked 0). Its `gain` (and
    `gain_at`) count her hands too: with her bag full, TLM puts what she picks up in her hands (Planner's find; the lines
    said 5 and no seeds where she had 16 and 12). A run line has `steps_hash` beside `hash`: the hash of its steps alone,
    the same while only its notes or its layout change, and `hands` when she held something as it began. A Take that got
    none because her bag was full fails with `bag_full`.
  - 0.26.1 (Planner's asks): a run that failed says what failed in its `why`: the why of the step whose failure ended
    it, as that step's own line has it (`{"key": "other_dim", "args": [...]}`), or `bad_value` (a value that couldn't be
    worked out outside a Try) or `limit` (64 rounds, 256 actions), with the sentence; before, `routine` and a sentence.
    A Work as whose until held as it began has `crops`, `season`, `term` and `weather` as a begun one has them: what
    she remembered when it held.
- A walk she leaves out has no line: the walk back when she goes straight on to the next errand, or with nowhere to
  go back to. Left out partway, its step is done and its walk ends where she turned, with `left` true and `short` what
  was left (none when it had no fixed target: her master gone).
- What was under way when the server stopped is lost (her action in progress is kept in memory only).

### What she makes of it (0.25.0)

Roadmap step 12, phase 1's second half (the design in the roadmap tab "Learning from experience", sections E, B and C).
Code does the counting; she reads the result, in three places. Her lines are read from her file once per server run,
then kept in memory as they're written (those of the last `outcomes.trackDays` game days).

- **Her track record**, a block in every message (TLM context category `maidbrain_outcomes`, "Her track record"), from
  the last `outcomes.trackDays` (7) game days, within `outcomes.contextChars` (1200) characters:

  ```
  counted by Maid Brain, last 7 days; today is day 35:
    - routine "Harvest the Field": 25 runs (as her task): 24 done, 1 failed; 12 done in a row since day 33 15:00; last failure day 33 14:00 at "store all Wheat at shed": there was no room for it at shed; a run takes 2.0 min (2.0 to 3.3 min); changed on day 33, 15 runs since
    - storing at shed: 24 of 25 (full once, day 33)
    - reaching: Field 25 of 25, shed 25 of 25
  ```

  A line per routine: its runs as her task and run once; done, failed, stopped, cancelled; the done ones in a row since
  the last failure or stop, and that one with its step and why ("(before its last change)" when the routine was changed
  after it); a run's usual time and range, from the done runs of its current version; "unchanged since day N", or
  "changed on day N, k runs since", against the routine as it's saved now. A line per errand kind (her tool's name:
  `go_to_place`, `fetch_items`, ...; her walks back to her seat left out), with its last failure. A line per container
  place (`storing at`, `taking from`: done of those tried there, and "full", "none there", "no containers", "not all
  fit", with the day). One `reaching` line: her walks to each household place, reached of tried (a walk counts when she
  got there or failed short of it; one called off, stopped by you or left out doesn't), with the last miss and how short.
  Order: what she's on now (her routine, her errand's kind and places), then what the message she's answering names
  (her journal's word matching), then what failed lately (the latest first), then the most frequent. What doesn't fit
  is left out, and the heading says how many fit.
- **The daily line**: when her work shift ends (at the shift-over report; at dusk on the all-day schedule), a line in her
  journal for each routine she ran as her task since the last one, at most a game day back: a sensor entry, kind
  happened, importance 2, or 3 when a run failed or stopped. The same words go at the end of the shift-over report (on
  the all-day schedule, a "Dusk" report of its own), so she puts them in her own words and they reach her chat history;
  her diary, written right after, has them. Routines run once and plain errands aren't in it: each has its own report.
  0.26.8 (Planner's find: Day 68 had two slow runs, the line named one): with two or more unusually long runs, it names
  each, slowest first ("2 took longer: 1.6 min (her way 249 blocks longer) and 85 s").

  ```
  Day shift: the routine "Harvest the Field" as her task: 14 runs done (usually 2.0 min), 1 failed at 14:00 at "store all Wheat at shed": there was no room for it at shed, one took 3.3 min: her way was 100 blocks longer; stored 420 Wheat.
  ```

  "gathered" lists what her Work as steps gained, the most first ("harvested" in the design; gathered fits every
  task), "stored" what the runs put away; "one took ..." is the slowest run when it took more than `outcomes.unusual`
  times the usual.
- **Detail where it tells something**, at the end of the report (and her journal line) of an errand or routine that
  failed or was stopped, when her way was the trouble: it failed on the way (no way, too long), or she kept making new
  plans (3 or more), or she was seen circling. "(still 11 blocks short; 70 s on this step, 58 new plans, none longer
  than 6 blocks)": "stuck" for a no-way failure of another kind (her way to her master, home); "she found no way to X"
  already says how short. And a done errand or routine run once that took more than `outcomes.unusual` (1.5) times its
  usual time or way, against at least 5 earlier done ones of the same subject in the window (an errand: its kind and
  place; a run: its routine's version): "(took 3.1 min, usually 2.2 min: her way was 60 blocks longer)". Ordinary
  successes stay one short line, as before.

## Sound census

A research tool for step 8 of the roadmap (her senses): before she hears anything, it measures what a server-side
hearing *could* hear, in real play. It changes nothing in the game and records nothing until started.

- `/maidbrain census start`, play as usual (anything: Create machines, trains, guns and cannons, Spore, mobs, rain,
  building, a night at home), then `/maidbrain census stop`. `/maidbrain census status` says how long it has run.
  Anyone may use it, no cheats needed.
- The summary goes to `logs/maidbrain-census-<date>-<time>.txt` in the instance, tab-separated, most frequent first, in
  four parts:
  - **Server sounds**: every sound the server played (`PlayLevelSoundEvent`): count, per minute, how many within 32
    blocks of a maid, the closest to a maid, the volume (above 1 means heard farther: 16 blocks × volume), category,
    and up to four kinds of entity that made it.
  - **Level events**: what the server tells the client to turn into sounds or particles (`ServerLevel.levelEvent`),
    with no sound of its own on the server: block breaking (2001, with the block broken), dispensers, the old door
    and anvil sounds, and so on, with vanilla's name for each number.
  - **Game events**: vanilla's game events (`VanillaGameEvent`, what sculk sensors and the warden react to): steps,
    blocks placed or broken, containers, projectiles, explosions, with what caused them.
  - **Client sounds** (single player, where the client runs in the same game): every sound the client played, how near
    a maid, and whether the server played it too (with the server's count) or it's **client only**: a sound she could
    never hear without client help (machines' loops, ambience, many mods' own sounds). Since 0.11.1 a last column says
    what kind of sound it is: *loop* (plays until stopped, like a machine's hum; counted once per start), *follows
    something* (moves with what makes it), *playing at start* (already playing when the census started, so a hum
    started earlier isn't missed; counted once), *plain* (none of those). Since 0.12.0 with a count for each, as one
    sound can be played more than one way ("loop 1; plain 2").
- Up to 4000 kinds are kept per run (more are counted as dropped). The census stops with the game; stop it before
  leaving to keep the file.

## Differences from `/tellmaid`

- No typing names or `@m[...]`: you pick maids in the list. Each is picked by her unique ID, so two maids with the same
  name can't be mixed up (Tell Maids took the first match).
- TLM gets the right details about the maid: her name and her model's description, as TLM's own screen sends them. Tell
  Maids sent **your** name in place of hers and no description. TLM uses them when it writes a character setting for a
  maid who has none (on her first message), so with `/tellmaid` her persona was built around your name.
- The range is a sphere of 128 blocks around you (Tell Maids searched a 128-block cube, up to 221 blocks into the
  corners), and it's a setting.
- Replies show in the screen, together with the rest of the conversation.

## Settings

In game: *Mods → Maid Brain → Config*, or the files:

- `config/maidbrain-common.toml`: `chat.range` (blocks, default 128); `reports.hurt`, `noFood`, `threat`, `death`,
  `favorability`, `shiftOver` (all on); `wording.enabled` (on), `wording.kinds` (`hurt`, `no_food`, `threat`,
  `favorability`, `shift_over`; `hazard` goes with `threat` unless listed itself), `wording.remember` (on); `reports.threatMods` (`spore`, `wariumce`, `netherman`: mod IDs, the namespace of a mob's
  ID; `netherman` is Cult of Azazel's), `threatRange` (16 blocks), `threatCooldown` and `noFoodCooldown` (120 s); since 0.20.0 threat reports go by what she has seen
  (`senses.threatsFromSight`);
  `reports.hazards` (on, 0.19.0: fire or infection at a household place, explosives armed or lit, as her eyes see them)
  and `hazardCooldown` (300 s, per hazard and place);
  `context.enabled` (on: all of *What her AI knows*), `context.personality` (on), `context.pack` (on: Ecliptic Seasons,
  Spore, Legendary Survival Overhaul, Minecraft Comes Alive's pronouns), `context.weather` (on, 0.17.1: TLM's Weather line
  tells her sense of the weather; off: TLM's own; takes effect at once), `context.language` (0.17.2, `game`: every
  request to her AI, chats, worded reports, her diary and Self-Talk's lines, asks her to write in your game's language,
  remembered for when you're offline; or a Minecraft language code such as `en_us`, or `off`; Self-Talk's own
  `selfTalkLanguage` should match; since 0.20.1 a request whose last message is in Chinese characters (Self-Talk's
  prompts) also gets a short reply-language reminder at its end, unless the language is Chinese; takes effect at once), `context.reportHours` (12: how long her latest report counts as news, in game
  hours), `context.sight` (on, 0.19.0: *Where she is* and *Hazards she's seen nearby*, with `senses.blockSight` on), `context.selfTalkHeard` (on, 0.26.8: with Self-Talk, *Her self-talk*). The other `context` settings are read at startup (TLM registers context once), so they take a restart.
  `welcome.enabled` (on, 0.26.9: her greeting when you join; see *Her welcome*), `welcome.seconds` (30),
  `welcome.minMinutes` (10);
  `requests.selfTalkWithinHistory` (on, 0.26.8: Self-Talk's lines in a request only from as far back as her TLM history
  reaches), `requests.toolResultsWhole` (128: tool results further back in a request go as a stub; 0: all whole);
  both take effect at once.
  `crank.*` (with Create): `priority` (5), `centerSearchRadius` and `maidSearchRadius` (0: her home or follow radius,
  and the reach radius), `reachRadius` (4), `claimsBeforehand` (on), `randomWalk` (on), `itemFrameInteraction` (on),
  `bubbleInterval` (600 ticks), `operationInterval` (8 ticks), `operationDuration` (10 ticks), `baseStress` (256 SU),
  `stressPerFavorability` (10 SU), `enduranceOperation` (on), `twoHandedOperation` (on).
  `journal.enabled` (on; its tools and context are registered at startup), `journal.sensors` (on), `journal.diary`
  (on), `journal.diaryEntries` (6), `journal.contextChars` (8000; 0: none in her messages, read at startup),
  `journal.contextNewest` (12), `journal.contextMatches` (6), `journal.contextImportant` (6).
  `errands.enabled` (on; the sixteen world tools and their context are registered at startup), `errands.loadArea` (on),
  `errands.travelMinutes` (10: also the longest she spends going through a place's containers), `errands.stayHours`
  (24: the longest and default stay), `errands.contextPlaces` (8: the nearest places in her context; 0 none),
  `errands.containerRadius` (8), `errands.containerHeight` (4) and `errands.containerMax` (24): which containers are
  at a place; `errands.mapWaypoints` (on: your Xaero's Minimap waypoints as places, single player); `reports.errands` (on) and `wording.errands` (on);
  `wording.errandTools` (on: done and arrived reports offer her tools) and `wording.errandToolsLimit` (3).
  `safety.enabled` (on; `get_to_safety` is registered at startup), `safety.hurtHealth` (0.35), `safety.outmatchedCount`
  (4) with `safety.outmatchedHealth` (0.6), `safety.dangerRange` (12 blocks), `safety.recoverHealth` (0.7),
  `safety.recoverMinutes` (5), `safety.maxDistance` (256 blocks), `safety.cooldownSeconds` (30), `safety.notify` (on:
  the line when she falls back).
  `doors.enabled` (on), `doors.guessCustom` (on: another mod's block whose id ends in "door" and has an open state is a
  door), `doors.masterClearance` (on: doors that check who may pass check her master; off: a nameless stand-in).
  `pathfinder.enabled` (on; off: TLM's pathfinder everywhere, as before 0.16.0), `pathfinder.ownWalks`, `following`,
  `tasks` (all on: which walks hers plans), `pathfinder.searchSteps` (40000: the worker thread's searches),
  `instantSteps` (2000), `instantMillis` (5: the instant search's time, 0.17.6), `swimBoost` (1.3), `showPaths` (on:
  players may show a maid's path).
  `routines.enabled` (on: the editor, her tools and the Routine task's runs), `routines.maxRounds` (64),
  `routines.maxActions` (256), `routines.valuesPerTick` (200), `routines.restartSeconds` (10: as her task, between runs).
  `outcomes.enabled` (on, 0.24.0: the outcome log), `outcomes.days` (60: game days its lines are kept),
  `outcomes.trackDays` (7, 0.25.0: game days her track record looks back), `outcomes.contextChars` (1200: its room in
  every message; 0: none), `outcomes.unusual` (1.5: how many times the usual time or way is unusual), `outcomes.dailyLine`
  (on: the daily line), `outcomes.detail` (on: detail in reports).
- `config/maidbrain-client.toml`: `buttons.inventoryButton` (on), `inventoryButtonX`/`Y` (128, 61: from the inventory
  panel's top left, right of the recipe book button), `creativeButtonX`/`Y` (150, 20: the same for the creative screen's
  survival inventory tab), `buttons.maidScreenButton` (on), `maidScreenButtonX`/`Y` (42, 14:
  TLM's small-button row; moves to 32 when Yes Steve Model is installed, whose button takes 42),
  `buttons.maidScreenAiButton` (on; 10 left of the chat button), `chat.echoToChat` (on),
  `reports.toasts` (on).

## How it works

- The chat, console, reports, context and journal need no mixins (one optional one, below; errands and the crank have
  their own). The server side calls TLM's own chat entry point, `MaidAIChatManager.chat(message, clientInfo, player)`:
  the same call TLM's chat screen and Tell Maids make. TLM's checks (LLM on, the token budget, the LLM site, the
  character setting) and other add-ons' hooks on that path (Agent Tweaks, Self-Talk) all work as usual.
- The maid screen button goes in through TLM's `MaidContainerGuiEvent.Init`, the event TLM provides for add-ons'
  buttons (Personality, Sophisticated and Steward use it for their tabs).
- While the screen is open the client asks for the maid list every 2 s and says which maids it shows; the server sends
  a maid's history when the screen asks, and again whenever it changes (checked every 0.5 s). The history is TLM's own
  (up to 512 messages per maid, saved with her), shown the way TLM's history screen shows it; at most the last 200
  lines are sent.
- The console's commands go through the same link and do what TLM 1.5.3's maid screen does on the server (its
  `MaidConfigPackage` for home mode, pickup and schedule, its `MaidTaskPackage` for the task: TLM's task-enable event,
  the task's conditions, its advancement triggers); sitting as TLM's AI does it. After a command the server sends the
  maid list again at once. The task picker's list and tooltips are built on the server the way TLM's maid screen builds
  them.
- Reports come from NeoForge's damage and death events, TLM's tombstone and favorability events, and a scan of the
  mobs around each owned maid every 2 s. They're stored in the world's saved data (`data/maidbrain_reports.dat`), per
  owner and maid, and sent to the owner at once when online. TLM's film revives a maid with a new UUID; Maid Brain
  sees TLM's item-to-maid event and moves her reports over.
- Worded reports: Maid Brain builds the request as TLM builds a chat request (TLM's `getMessages`, reached by
  reflection since it's private: her setting, the summary, her history; then the event with TLM's game context) and
  sends it through her LLM site with its own callback, so the request itself writes nothing to TLM's history, offers no
  tools and shows no thinking bubble. Her answer is stored with the report; with `remember` on, the event (starting
  `[Maid Brain event, not said by your master]`) and her answer are added to her history.
- Self-Talk keeps its lines in its own archive beside TLM's history, numbered in the same running order as TLM's
  messages; Maid Brain reads that archive (Self-Talk's `AutonomousChatHistory`, 1.4.2) and merges it as Self-Talk's own
  history screen does. Reports are placed by game time. Without Self-Talk, or with a version lacking that API, there
  are simply no Self-Talk lines.
- Context: a class marked with TLM's `@LittleMaidExtension` registers Maid Brain's categories through
  `ILittleMaid.registerAIMaidContext` at startup: prompt categories go into every `<context>` block, tool categories
  into `query_game_context`. Personality is read through its capability and stats store, its texts through its own
  English prompt texts (by reflection: the class is package-private); Ecliptic Seasons through its public API; Legendary
  Survival Overhaul through its temperature API and its player attachments; Spore by registry IDs only (its mobs'
  namespace, `spore:proto`, `spore:mycelium_ef`). Each mod's part registers only when that mod is installed.
  MCA through `PlayerSaveData.getIfPresent(overworld, uuid)`, its `getGender()` and its entity data's `CustomName`, by
  reflection (never creating MCA's data); without an MCA name, the account name (online player or the server's name
  cache); her TLM Owner Name from her AI chat data.
- Notices: the server checks for them when it sends the maid list (every 2 s while the screen is open) and sends them
  with it. `promptInject` is read from Personality's loaded common config.
- Her journal (`local.maidbrain.journal`): `Journal` keeps the files (loaded on first use, new lines appended on a
  background thread, written out at server stop); `JournalSensors` is called from the reports; `JournalTools` registers
  the three tools through TLM's `registerAITool`; `JournalContext` a prompt context category (`maidbrain_journal`);
  `Diary` runs from the shift scan, reads her TLM history after the last diary's game time (TLM's messages carry it),
  and parses the JSON it asked for (an answer that isn't JSON is kept as the diary paragraph). To pick entries by the
  message, an optional mixin on TLM's `UserPromptContexts.addContext` hands the message to the context (`require = 0`:
  if TLM changes it, the journal context just doesn't match by words). The Journal tab asks the server for her journal
  (`JournalRequest`, then only what's new) for maids in reach.
- Hand Crank: Maid Brain's other mixins (`maidbrain.mixins.json`), all for it, as in the original: Create's
  `HandCrankBlockEntity` keeps the maid's turning (capacity and ticks, saved and synced), `KineticBlockEntity`'s
  `calculateAddedStressCapacity` returns her capacity while she turns, and `ItemFrame.survives` lets a frame hang on a
  crank's spot. A mixin plugin applies them only when Create is installed, Maid Use Hand Crank isn't (both would patch
  the same code, and the game refuses one block state in two point-of-interest types), and Create's crank classes still
  have the fields and methods used (read from Create's jar before it loads); otherwise the task isn't registered either,
  and the Notices section says why. Cranks are found through a point-of-interest type (`maidbrain:hand_crank`), Sable's
  ships included; claims lapse 5 s after their last renewal.
- Errands (`local.maidbrain.world`): an activity of Maid Brain's (`maidbrain:errand`) added to every maid brain TLM
  makes (a mixin at the end of TLM's `MaidBrain.registerBrainGoals`; TLM's add-on API has no hook for a new activity),
  active while a memory of Maid Brain's is set; a keeper in her core activity (TLM's `IExtraMaidBrain`) keeps it on and
  ends the errand when she's made to sit or her home mode changes; one behaviour in the activity works through the
  errand's steps (go to a spot, go to her master, hand over, wait, come back), walking by setting the walk target every
  2 s and checking progress every 5 s. Three more mixins hold TLM off while she's on an errand: `EntityMaid.isWithinRestriction`
  says yes (TLM's pathfinding refuses every node outside her home area, and its home check walks or teleports her
  back), `EntityMaid.teleportToOwner` says no, and both follow tasks don't start. All four are HEAD/TAIL injections
  with `require = 0`; `ErrandSupport` checks by reflection that each target method still exists with its signature and
  that Maid Brain's handler was merged into it, and keeps errands off otherwise (with a notice). The errand is saved
  with her (a NeoForge attachment, `maidbrain:errand`). Her moving loaded area is a NeoForge ticket controller
  (`maidbrain:errand`), recorded per maid in `data/maidbrain_errand_tickets.dat` so it can always be released: at load,
  tickets nobody knows of are dropped; every 30 s, an area whose maid isn't there (twice in a row) is released.
  Places are saved data in the overworld (`data/maidbrain_places.dat`). Hand-over goes through TLM's own view of her
  inventory (`getAvailableInv`, which Maid Sophisticated extends with her backpacks); a dropped hand-over is tagged so
  TLM's pickup event lets maids leave it.
- Containers (0.10.0, `Containers`, `ContainerSteps`, `ContainerMemory`): found through the block entities of the chunks
  around a place's spot (storage by TLM's own chest types, `ChestManager`, plus the `maidbrain:storage` tag and shulker
  boxes), each with NeoForge's item handler capability; a double chest's second half and parts sharing one handler are
  skipped. The steps take, put away or look, one container at a time: walk until near and nothing in between (a ray
  from her eyes), open (TLM's open count: a chest a player has open is waited for), half a second later the transfer,
  half a second later close. Taken things go into her bag and backpacks (`getAvailableBackpackInv`), never her hands.
  What she saw inside is saved with her (an attachment, `maidbrain:containers`). A fetch's delivery is decided once
  she has it: the walk to you and the hand-over steps, or the walk to the other place and its put-away step, are added
  then. `come_here` adds two steps: keep near her master until a time, and switch to following (the console's own
  Follow).
- Who can be reached goes through a small "link" interface. 0.1 has one link, *direct*: your own living, loaded maids
  in your dimension within range. Later links can gate chatting behind something in the world (a telephone, a radio)
  with their own reach and states, without changes to the screen.

## Building and testing

In Claude's cloud workspace (JDK 21), or on the PC itself in a Claude session that runs there (since 0.21.0, 2026-11-25:
JDK 21 and the Gradle caches are on the PC; the build runs in a scratch copy, `claude-tmp\claude\maidbrain-build`, with the
jars from the instance's `mods`, so this folder stays free of jars). The small Linux shell that cloud chats reach on the
PC can't build.

- `./gradlew build` → `build/libs/maidbrain-<version>.jar`. Needs `libs/touhoulittlemaid-1.5.3-neoforge+mc1.21.1.jar`
  and the other compile-only jars `libs/README.txt` names (never bundled).
- `./gradlew runScenes` (0.23.3; 0.23.4: scenes 9 to 13 and a seed): Planner's scripted scenes for the NAL
  experiments, on a dev server in `run-scenes/` (fresh flat world; TLM, Scorched Guns 1.1.6.1, Framework 0.13.11,
  GeckoLib 4.9.3 and Curios 9.5.1 in `run-scenes/mods`; no MCA, Create or packfixes). A maid (no AI, awake, noon,
  clear weather) at a fixed spot facing east, covers 3 high (stone walls and pillars, a glass wall), and mob actors:
  Pillagers with a Scorched Guns Defender Pistol, a crossbow or empty hands, a Husk with an iron sword, a Villager with
  the pistol, a Villager or a Cow standing still. The actors' goals are cleared (the Villager's AI off) and their idle
  voices off; they walk set legs at 2 blocks a second by the game's own movement, so their steps sound as in play. A
  shot is a real Scorched Guns shot through its maid layer (`SC2GunCompat.performGunAttack`) at an invisible stand
  beyond the cover, so the gun's sound plays where the shooter stands, as a mob's does in play (the pistol drops a
  brass casing there, which she sees as an item on the ground when it's in her view). Game time runs in sprint mode, so
  a 5-minute wait takes seconds. The scenes:
  - 1: a gunner she saw walks behind the wall and fires after 2, 10, 60 or 300 s (its hand made out, or out of her
    reach the whole time).
  - 2: the same, with a Villager or a Cow in sight 3 blocks from the spot, or a Villager behind the wall.
  - 3: two gunners behind two walls 16 blocks apart, or behind the same wall; one fires.
  - 4: a gunner behind the wall she never saw fires; a Villager is in sight near the spot.
  - 5: a Pillager with a crossbow or a Husk with a sword walks behind the wall; a gunner she never saw fires there.
  - 6: one walks behind the wall, another away from it and out of her view; the first fires after 2, 10 or 60 s.
  - 7: a gunner in her sight fires (a control).
  - 8: a door opens, and a note block sounds 2 s after in 3 of 4 rounds, then in 1 of 4 (40 rounds each).
  - 9 (0.23.4): two Pillagers side by side in her sight, 1.5 blocks apart, one fires (both armed, or the other
    empty-handed).
  - 10: the shooter in her sight behind a glass wall (standing there, or walking round it to there).
  - 11: while the walker is hidden she turns west, or walks 6 blocks west and back, for 30 s; it stays and fires, or
    leaves past the wall's north end and goes beyond her sight, and a gunner she never saw fires.
  - 12: the walker hides behind other covers: a pillar 2 or 3 wide, a wall 15 wide, the wall at 8 or at 24 blocks.
  - 13: a Villager with the pistol walks behind the wall and fires; a Pillager with a crossbow or empty hands stands by
    in her sight (10 blocks off, its hand within her reach), or no one.
  - 14 (labelled cases, after 0.23.4): one fires in her sight with nothing between, a Pillager, a Villager or a Husk with
    the pistol, 7 to 10 blocks off; standing by 1.5 to 6 blocks from it, within her reach for hands: nobody, a Pillager
    with a gun that doesn't fire, a Pillager with a crossbow, a Husk with a sword, an empty-handed Villager or a Cow (72
    rounds); and 12 far rounds, the one who fires 14 to 16 blocks off, nobody or the armed Pillager by it, no hand made
    out. Places drawn per round (with the seed, or a fixed one of its own).
  - 15 and 16 (0.23.5): a second kind of sound with a known maker. 15, a bell rung by the one standing beside it (the
    bell's own sound: no creature at its spot, so it reaches her anonymously, like a shot; with raiders within 48 blocks
    it resonates 4 ticks later, as in play, a second "bell ringing"). 16, a goat horn blown by the one holding it
    (the creature's own sound: her ears give it to the creature and link it to its track). Each: in her sight as in 14
    (a Pillager, a Villager or a Husk; standing by, 1.5 to 6 blocks off, nobody, a Pillager with a gun or a horn, an
    empty-handed Villager or a Cow; 24 rounds) and hidden as in 1 (a Pillager walks behind the wall, rings or blows
    after 2, 10 or 60 s; 12 rounds). Planner's wishes besides: two at the sound at different distances from it, one
    making it (two Villagers at the bell, 1 to 1.5 and 2.5 to 3.5 blocks from it, the nearer or the farther rings; two
    Pillagers with horns 1.5 to 3 blocks apart, the nearer to her or the farther blows; 8 rounds each), and the maker
    2.5 to 4 blocks from her, nobody by it (6 rounds each). 50 rounds a scene; the manifest names the maker (`maker`)
    and gives each actor's distance to the bell (`to_bell`).

  Rounds come in pairs with the same condition (Planner tunes on odd rounds and reports even ones), 450 rounds in all,
  about two minutes. The place and the first look vary: without a seed in a fixed cycle (shift 0, 1, -1 blocks in z; 1.5 to
  2.5 s); with `-PscenesSeed=n` drawn (shift -2 to 2, 1.5 to 2.5 s, the starts moved by up to half a block). Starts
  where she should make out a hand are kept within 11.3 blocks of her. Each round writes her recording
  (`run-scenes/logs/maidbrain-senses/<stamp>-S<scene>-R<round>.jsonl`) and a line in
  `run-scenes/logs/maidbrain-scenes-<stamp>.jsonl`:
  - scene, round, run, the mod's version, the parameters (with `seed`), the file;
  - her id and place, the covers, the spots;
  - every actor: id, type, what it held, its part, where it started, its path, where it ended, how far from her, how
    far from the one who fired as it fired (`to_shooter`), whether it fires; scene 14 also `params.case` (the one who
    fires: distance, bearing; the bystander's distance from it);
  - the shooter's id, each shot (time, id, gun, place) or sound;
  - the times (start, went, behind, away, back, fired, stop);
  - `check`: whether her recording shows what the round did. One gunshot heard with the shooter in `truth.src`; each
    actor seen or never seen as set up, a hand made out or not; the walkers leaving her sight with a cover and not seen
    again there; the ones meant to stay in sight never leaving it; behind glass, the shot heard through glass and not
    blocked; scene 8's sounds each heard.

  `-Pscenes=1,3` runs only those scenes, `-ProundsPerScene=2` only the first rounds of each.
- `xvfb-run -a -s "-screen 0 1280x800x24" ./gradlew runClientscenes` (0.23.5): the scenes' player side, scenes 17 to 19,
  on the dev client in `run-client-scenes/` (the same five mods in its `mods`; its world a fresh copy of
  `run-scenes/world`, so run `./gradlew runScenes` once first). The scenes run on the client's own server with its
  player ("Dev", a stranger to her, in creative so it fires with no ammunition and can't be hurt) as an actor, moved
  on the server along set legs at 2 blocks a second (its client follows); its shot goes to Scorched Guns' server
  handler as its client's would (`ServerPlayHandler.handleShoot`), so she hears the shot event, as from a player in
  play. Between rounds it waits 60 blocks west of her, empty-handed.
  - 17: the player walks behind the wall as in scene 1: seen with the pistol, and fires; seen with a sword, takes the
    pistol out of her sight (`changed_to` in the manifest) and fires; seen with the pistol, and a gunner she never saw
    fires. After 2, 10 or 60 s; 18 rounds.
  - 18: in her sight as in scene 14: the player fires, alone or with a Pillager with a gun standing by; or a Pillager
    fires with the player standing by, with the pistol or empty-handed. 16 rounds.
  - 19: the player behind the wall, never seen, fires; a Villager in sight 3 blocks from the spot, as in scene 4. 8
    rounds.

  42 rounds, about a minute and a half; it closes the client when done. `-PscenesSeed`, `-Pscenes` and
  `-ProundsPerScene` as for `runScenes`.
- `./gradlew runTestworld -Pscene=field-growth` (the test world, stage 1, 2026-12-03): a scene on a dev server in
  `run-testworld/` with the pack's own mods that matter at your base (`tools/testworld/mods.txt`: Touhou Little Maid,
  Create with Lights & Controls, Ecliptic Seasons with its MultiMod Patch, Farm & Charm, Naturalist, Biomes O' Plenty,
  Lithium; copied from your instance by `tools/testworld/fetch.sh`, never committed) on your base pasted at its own
  coordinates (x -48..60, z -25..32: home, the Field, the storage room, the bunker, the Lookout hillside; blocks of
  mods it doesn't load as vanilla stand-ins), in its own biome (Biomes O' Plenty's shrubland). Random ticks run at the
  game's rate (the box's chunks are forced as ticking); game time runs in sprint mode. Each run leaves
  `run-testworld/runs/<scene>-<stamp>/` with a manifest and the truth: what the world held, as the scene probes it.
  The first scene, `field-growth`: your Field from its ages as copied, left alone a day at a time in a summer and in
  your autumn term, with and without the sprinkler and butterflies; every crop's age and its farmland's moisture
  sampled, every change with its cause. In your autumn term the wheat gains about 0.1 stage a crop between two harvests
  by itself (random ticks reach it a fifth as often as in summer); Naturalist's butterflies grow crops 2 to 5 stages at
  once and most likely account for most of what you see; the sprinkler matters in summer, hardly in autumn. Details
  and the table in `tools/testworld/README.md`. The second scene, `harvest` (stage 2): a maid on that ground runs your
  "Harvest Time" three times 5,000 ticks apart with butterflies about, with her outcome log and a recording of her
  senses beside the truth (every crop she cuts or plants is logged as hers). Her count of ripe crops as she starts
  matches what's there, and her Wheat is that count plus what butterflies ripen while she works. The world is made
  anew for each run. 0.26.0: the scene runs your Harvest Time version 8 (all Wheat Seeds put back), or another routine
  from a file (`-Ptwroutine`, for a variant with an until, say); `-Ptwtrace=60` logs the first ticks of each walk to the
  bunker; the bunker's desk drawer is a barrel there (its third container, as in play).
- `./gradlew runSelftest`: a dedicated dev server (fresh flat world) with TLM in `run-selftest/mods`. It spawns six
  maids (in range, far, someone else's, dead, in the Nether) for a stand-in player and checks the link's reach, the maid
  list, the history lines, the history pushes, sending through TLM's real chat call (no LLM site is set up there, so
  TLM stops before any request), the console (status, every command, several maids at once, a refused unknown task or
  schedule, a task refused through TLM's event, staying home refused for a far or other-dimension home, the task
  picker's list), the reports (each kind, cooldowns, switches, the threat scan, death and TLM's tombstone, the move
  after a film revive, the saved store, the 50-report cap), the food count, Self-Talk's lines merged with real Self-Talk
  records, the shift-over report, worded reports with a stand-in for the LLM request (waiting, her words, the history
  pair, late words, the 30 s fallback, failures, the settings), the payload codecs, a few TLM facts the persona
  guide relies on (what TLM does to a persona's text), the notices (on, off, Personality absent, the real config read,
  the wording), and the context (Maid Brain's line in TLM's real `<context>` block; food, favorability, threats, the
  latest report and its age; Personality's traits and feelings with real Personality data; the season and weather
  from the real Ecliptic Seasons; Spore's infected (a real Infected Human placed 6 blocks east), hiveminds and
  Mycelium (the real effect); Legendary Survival Overhaul's air temperature; the tool categories registered and kept
  out of the prompt; whether the infection has begun, with packfixes' gate closed and then started, and without
  packfixes), that TLM loads the three skills from the jar as plain skills; her journal (storage, the file and reading
  it back, sensors on and off, the three tools and their schemas in TLM, the context whole and when it doesn't fit,
  TLM's `<context>` block with it, the diary's material, its trigger at the end of a shift and at dusk, its answer
  parsed and kept, nothing new or no owner or switched off means no diary, the Journal view for her owner only and its
  codecs, the journal moving to a new UUID); and the Hand Crank: its notices, the check
  of Create's classes (real, and a copy without the crank's `inUse`), the task and its AI summary, the point of interest,
  then over 600 ticks a real maid at a real crank (256 SU and turns of 10 ticks at no favorability, 4,096 SU and 20 at
  the highest, the crank stopping when she's taken off the task, an item frame hanging on the crank and her turning it
  the other way); then errands and places (`ErrandSelfTest`, about 2 minutes, after the crank): the hooks into TLM and
  their notice, the world tools in TLM, places (marking at the master's spot and at hers, loose names, a unique
  beginning, moving, an unclear name asked back, forgetting, another dimension refused, saving), the context lines, her
  things (the list, plural and singular names and ids, unclear and missing items, handing over next to her master, a
  full inventory with the drop maids leave lying, more than she has), the errand saved and read back; then two real
  maids walking at once between two forced chunks 48 blocks apart, the chunks between loaded only by the errand's own
  area: Remilia (following) there and back, a 1-hour stay (arrival report, staying put with nothing loaded, back after
  the time), cancelled by her AI, made to sit, teleported away, walled in (stuck), over the time limit, saved with her
  and read back, an area without its maid swept, killed on the way; Flandre (home mode) out of her home area to a gate
  and back with her home kept, bread brought to her master 26 blocks away and back home, home mode switched off on the
  way; 0.9.1 adds several kinds in one hand-over (and what's missing), the same item twice, the tool's schema and
  a call with a list, a waiting errand, cancelling one or all, at most 5 waiting, the queue saved with her and 0.9.0's
  saved errand still read, a hand-over joined on the way with an item gone by then, the waiting errand after it, the
  journal in her own voice, the wording instruction; 0.9.3 adds the sound census (a sound, a level event with the block
  broken, a game event, the file); 0.10.0 adds a third maid, Sakuya: the containers at a place (a double chest once),
  exact and loose names, reaching only with nothing in between, a fetch for her master (bread brought, "iron" asked
  back, no gold), what she remembers and `place_contents`, a fetch by memory from the storeroom to the forge's chest,
  putting everything but food away (like with like, the rest where there's room), looking in, a place without
  containers, `come_here` to stay an hour (arrival, walking along, back home) and to follow (home mode off), and a
  saved container step; 0.10.1: in a boat, refused; on TLM's seat, she gets up and goes; 0.10.2: `get_off` (not
  moving, off when still, not high up, nothing to get off); 0.11.0: a fourth maid, Meiling, as the watcher: in front
  and behind, one glance and a look all round, stone, glass and leaves, the side of her view, invisibility, bread near
  and far, a Husk under a roof by day and by night, and Sakuya's errand with a look-around (a Husk in sight reported, one
  shut in a stone box not); 0.13.0: the Mind tab's plan as a tree (the errand she's on, the one waiting, the skip),
  its trace (errands started and waiting), an errand asked through TLM's own tool call knowing the call and the request
  it answers, the tool's result in the trace (TLM's `addToolResult`, hooked), arguments in words, the payload over the
  network; 0.13.1: "here" (the spot where her master stands; not a place's name), her context's line on where her
  master is, go_to_place to "here", to_master for a following maid (two lined up: straight on from the first, to her
  master after the last, "Went to gate and came to you.") and for one with a home area (she tells on reaching her
  master, then stays near them); 0.12.0: map waypoints from a test folder (normal ones in two dimensions, not hidden ones
  or deaths, an escaped ':' in a name, one without a height, a set other than the default, a marked place of the same
  name winning, in `place_list` and her context, `place_forget` leaving them, a change on the map, Xaero's folder names
  for modded dimensions, another player's map not counting); 0.12.1: the tool-call markup found in every form (the
  leaked text from play included) and not in ordinary lines, replies like that taken out of her history when she
  loads, two errands in one go (straight on from the first to the second); 0.14.0: a fifth maid, Momiji: safe places
  (marking, unmarking, in her list and context, saved, gone with a forgotten place), danger (none at full health or with
  one Husk at 55%; badly hurt at 30%; outmatched by four), where to (the bunker; her master when a Husk is at the bunker
  or it's too far; home; away when there's danger at home), not on a lead; a real fight (TLM's melee task with a
  sword sets an invulnerable Husk as her target), broken off at 30%: to the bunker, her target dropped, the errand's
  activity on, the line to her master; 40 ticks on the way with the Husk near: no target, no work activity, no panic;
  at the bunker recovering, then the report, her task unchanged, the cooldown, and to her master when the bunker has a
  Husk near; `get_to_safety` dropping two errands, staying an hour, no line, TLM's panic held off only while she falls
  back; nowhere safe: she runs (14 blocks from the Husk) and recovers there; reports she can act on (which kinds get
  tools, not without 'remember', the same errand twice refused, three errands of her own from reports and the fourth
  refused until her master speaks, never for getting to safety, the request's tools flag, the longer wait, her
  history after a tool round); 0.14.1: her master too far off (away) or near enough (him); sitting: she gets up, the line
  says so, where she sat is kept (spot and facing), she recovers at the bunker, the report says she goes back, she waits
  at the bunker while a Husk is at her spot, then walks back and sits on it facing the same way (0.2 blocks off), no
  second report; hurt on her way back, the new retreat keeps the way back; a spot in another dimension: she sits where
  she is and says why; asleep: woken; on TLM's seat: up; a boat alone: off it; a moving boat: stays on; riding with her master (a
  stand-in, NeoForge's fake player refuses to ride): stays aboard; 0.15.0: doors (`DoorSelfTest`, script F, a sixth maid,
  Nitori, in a walled room whose doorway gets each door in turn): what's a door for her (copper: hers; oak doors and
  fence gates: TLM's; iron doors, trapdoors and a barrel: none; the powered and keycard doors), the pathfinder hook;
  a copper door with Maid Brain's doors off (TLM alone: 15 seconds at the door, never opened); through a copper door (opened on her way, closed behind her), a powered door with no roster and no power (opened by
  her master's hand, closed behind her), a keycard door (a wall without a card or with a wrong one, a door with the
  right one in her bag, a wall with TLM's "open doors" off; she swipes, it opens, it isn't hers to close, it closes
  itself); step 11, rivers (`RiverSelfTest`, script G, a seventh maid, Murasa, sent across a river 9 blocks wide with
  Create: Atmospherics' current copied in: still, 1.0 and 2.5 blocks a second, and a place 90 blocks away; these
  only measure, each logs a `RIVER` line). With `run-selftest/only.txt` saying `river`, only script G runs after the
  crank checks (delete the file afterwards); 0.16.0, her own pathfinder: what she makes of 26 test stations (slabs,
  carpets, soul sand, fences, ladders, doors, water, lava, cactus, scaffolding ...) and a copy of the world looking the same
  (`PathSelfTest`), the search planned on built lanes, a river and a field of pillars without moving her
  (`PlanSelfTest`, with the calibration of her walking, jumping and climbing), her movement along planned paths, swimming
  and crossing currents (a stand-in and, with Create: Atmospherics, its own river data) (`MoveSelfTest`), and the
  takeover (`TakeoverSelfTest`: every maid has it, an errand plans with it, `ownWalks` off goes back to TLM's, a wall built
  on her way, a walk the worker thread finishes, TLM's item pickup under it); `only.txt` saying `path` runs only these.
  The test world is flat with structures off and the seed `maidbrain` (`run-selftest/server.properties`), since a
  village once landed on the test stations. 0.16.1: `RouteSelfTest` (script R) pastes a stretch of your world ("New World",
  x -48..95, z -160..5, from y 58, with Create: Atmospherics' river currents; other mods' blocks as vanilla stand-ins;
  `src/selftest/resources/maidbrainselftest/route-new-world.txt.gz`, made by `tools/world_export/`) and sends a maid
  from five spots north of the river to the bunker (and once with a cow standing on your crossing), recording every tick
  in `run-selftest/route-*.csv`: she arrives, never stays within 1.5 blocks of a spot for more than 30 ticks, and the
  circling watch stays quiet; `only.txt` saying `route` runs only this. The client test draws her path with `search`
  and takes a screenshot from above (`31_path_lines`). 0.17.0: `RoutineSelfTest` (script U, a maid Aya at favorability
  level 3 on her own ground east of the river script's): saving and her tools (a draft with an unknown place refused
  with where and what there is, then saved; list, read, her change to your routine with the version before kept and
  you told), a run once (walking, a look-around, taking 3 sticks from a chest, an If with a Report and its value, a Note,
  a Stay, storing what she took, the last place), a failure that stops a run and one a `last_step_worked` check carries
  on from, as her task (starting again, an errand pausing it with the Stay picking up its time left, a failure back to
  Idle with a report), Work as (Farm: her task switched and put back, the work area seen only during her brain's tick,
  ripe crops inside harvested as TLM's own farmer does (a control maid with Farm as her task), one outside left);
  `only.txt` saying `routines` runs only this. The program, checks, layout and interpreter are also tested outside the
  game (`/root/rt` in Claude's workspace: `RoutineQuick`, `InterpQuick`, `LayoutQuick`). The client test opens the
  editor (`32_routine_editor`, the main tab's example on a 7 × 7 grid), its JSON view (`33_routine_json`), a missing
  place marked (`34_routine_problem`), undo, Run once with the piece she's on lit (`35_routine_live`), Stop, a draft
  through her AI (the stand-in answers "ROUTINE PLEASE" with a `routine_draft` call naming a place that isn't there,
  then the fixed one) and the console's "▶ Routines" link (`36_console_routines`). 0.17.3 adds the History screen (`37_routine_history`), the
  JSON view in colour (`38_routine_json_colours`) and broken JSON marked (`39_routine_json_error`); 0.17.4 a key it
  doesn't know marked (`40_routine_json_unknown_key`) and a value-only edit keeping a layout moved by hand
  (`41_routine_layout_kept`), and the console at its new size in every console shot (the task picker as a whole frame, with
  a task's tooltip). 0.17.7 adds the item list (`42_routine_item_list`, opened at the held item), narrowed by typing
  (`43_routine_item_search`) and an item set by a click (`44_routine_item_set`); 0.17.8 retook them with the count as a
  number piece above the item and the red border while "seed" names no item, and adds Store's pinned "all" and "taken"
  rows (`45_routine_item_store`). New in 0.17.8: `RoutineSelfTest.itemPieces` (9) and the run of
  a count worked out from values (3), 5 client checks. 0.17.7 (same mods): 694 of 694 server checks (385 of 385
  routines-only before) and 127 of 127 client checks; the new in 0.17.7:
  `ItemIndexSelfTest` (6: a reference of the old scoring checked against `MaidItems.score`, then 16,975 requests answered
  as before, resolved and loose; a name in well under a millisecond; the list; the editor's own lookup) and the three client
  checks of the item list. 0.17.6 (same mods): 683 of 683, then 379 of 379 with `only.txt` `routines`
  for the rain and lag checks added during the full run (the client checks not rerun: nothing on the client changed)**;
  the new in 0.17.6: the routine's end report with what it moved, the instant search's time limit, the trace naming her
  errand's walk and a check that leaves her walk alone, Wait until raining with rain from Atmospherics' own command
  (`/atmospherics weather light_rain`: the wait ends at its next check; already raining: "already true: no wait"), and
  the No lag routine with 20 mobs about measured against the server's own tick average (noise-level on the dev server).
  0.17.5 (with packfixes 1.34.0, Create: Atmospherics 2.1.0 and Personality 1.6.6): 675 of 675, then 373 of 373 with `only.txt` `routines` for the history fixes made during the full run
  (two more checks: 677 in all), and 124 of 124 client checks**; the new in 0.17.5: `SeatSelfTest` (10: Create's
  `canBePickedUp` as known, her pathfinder reading a seat as keep off and going round it, stepping onto one not seating
  her, her master's lead and her own choice seating her and being kept, an unchosen one getting her up), TLM's history
  check on a report's request, the diary's repeat, the routine store dropping a repeated version (two). 0.17.4: 663 of 663;
  the new there: `RoutineSelfTest.jsonChecks()` (7: a key twice, refused
  for her draft too, "did you mean" for a routine's, a step's and an item's parts, the marks, a value found by its path,
  a missing part marking its step), the shift-end report with a paused routine, "her target dropped" as its own step;
  ClientTest 3880–3920 (5). 0.17.3: 654 of 654 and 119 of 119 client checks; the new: `RoutineSelfTest.versions()` (the store's versions,
  History rows, Apply, the first and last 30 kept, a rename, saving and loading, a 0.17.2 save, `Diff` summaries and
  lines, `JsonTokens` colours and the error mark, Gson's message put plainly), her `cancel_errand` pausing her routine task
  (held, then the Stay picks up) and `cancel_errand` "routine" stopping it for good in a Work as step (Idle stays), the
  language line's label; ClientTest 3770–3900 (History, Apply, the coloured JSON view, broken JSON marked). 0.17.2
  (2026-11-24, with Create: Atmospherics 2.1.0 and Personality 1.6.6): 627 of 627; 2026-11-23 with Atmospherics 2.0.0 and Personality 1.6.5: 627 of 627, and 112 of 112 client checks**; the new: Script U's walk back to where a Stay began, renames (twice, saved and loaded, a new routine under the old name), her change of a value keeping the layout and a change of steps laid out afresh, and a run ending on its own report not told twice; `LanguageSelfTest` (6); ClientTest 3226 (the editor at 960 × 540, and its name kept on a resize, which found that bug), with packfixes 1.34.0 in `run-selftest/mods`. 0.17.1: 605 of 605; the 15 new are `WeatherSelfTest`'s, with Create: Atmospherics, Ecliptic Seasons, Personality 1.6.5 and packfixes 1.33.0 in `run-selftest/mods`; client checks not rerun for 0.17.1, which changes no client code but the raining() sensor's description. Earlier: 0.17.0: 590 of 590
  and 110 of 110 client checks; 0.16.1: 553 of 553 and 97 of 97 client checks; 0.16.0: 533 of 533 and 93 of 93 client checks,
  with Sable 2.0.6, Create: Atmospherics 2.0.0 and Lithium 0.15.4 added to `run-selftest/mods` (both load on a dedicated
  server); 0.15.0 with script G: 427 of 427 with Create 6.0.10, packfixes 1.30.0 and MCA 7.7.36-beta.3 in `run-selftest/mods`
  (MCA's two checks need it), and Create: Lights & Controls 2.2.1 and Create: Stats & Power 1.16.0 for the door checks;
  without Create (0.7.0) 142 (the crank stays off and silent); with Maid Use Hand Crank added 142 (Maid Brain's stays off with
  its notice, muhc's own task is there; no crash from the shared block states). Not covered: a task TLM marks as unavailable (none of TLM's own
  tasks ever is for a fresh maid); a Proto Hivemind present; a master online for the survival values (the self-test
  has no real player); the crank on a Sable ship, Create Connected's crank wheels, two maids sharing cranks. Needs Self-Talk,
  Personality, Ecliptic Seasons, Legendary Survival Overhaul and Spore in `run-selftest/mods` too, packfixes for the
  infection gate's check, and Create for the crank.
- `xvfb-run ./gradlew runClienttest`: a client with software OpenGL, joining `run-client/saves/maidbraintest` (copy the
  world `runSelftest` leaves in `run-selftest/world` there first) with TLM in `run-client/mods`. It needs the local LLM
  stand-in running: `python3 tools/llm_stub.py 18080 /tmp/stub-requests.jsonl 2.5` (it answers like an OpenAI-style
  chat endpoint after 2.5 s and logs each request; `run-client/config/touhou_little_maid/sites/llm.json` points TLM's
  DeepSeek entry at it, so nothing leaves the machine). The test spawns four maids, opens the screen, picks two, sends
  twice (the first message makes TLM write both maids' character settings, the second gets replies), has TLM refuse a
  third (a spent token budget), opens the inventory and TLM's maid screen and presses the button there, checks the
  button on the creative screen's tabs, types a message longer than the box, and uses the console with two maids
  ticked: "Stay home", the task picker (a click on Grass), the schedule picker (Night Shift), "Sit", each checked on the
  server; then a report with the screen closed (the toast), the report in her conversation, food in the status, Self-Talk
  lines, and another maid's report while the screen is open (the notice line); reports are worded through the stand-in
  (it answers a report request with a line of its own), so the toast, the line below the report and her TLM history
  are checked with real requests; both AI chat buttons open TLM's AI chat screen for the right maid; a notice (forced
  on) opens the Notices section below the screen, which fits the window, closes on a click and goes away with the
  notice, the screen centred again; then her journal: the Chat and Journal tabs, Reimu's entries shown with days, times,
  kinds and places, a new entry arriving while it's open, Marisa's diary through the real request path (the stand-in
  answers diary requests with JSON) with her conversation in the request and no tools, the journal line in her chats'
  context, switching maids, back to the chat; then an errand with a real master (TLM's own owner lookup), refused for a
  maid without AI, her walking, the errand in the screen's status block and gone again after `cancel_errand`; the sound
  census's client side (a client-only sound; the test client has no sound system, so the event is posted as the sound
  engine would); 0.12.1: a chat reply that is DSML markup (the stand-in answers "MARKUP PLEASE" so) isn't kept and
  her master gets the notice, and a report whose wording comes back as markup keeps its own text (with Maid Self-Talk
  in `run-client/mods`, whose hook at the start of the same TLM method runs first: checked in the woven class);
  0.13.0: the Mind tab (the third tab; one-line status, no console row; Plan with two errands lined up, Details with the
  raw state; Trace with a real tool call through TLM's own path: the stand-in answers "TOOL PLEASE" with an OpenAI
  `place_list` call and then answers the tool's result; that conversation together although a report came in between;
  a conversation opened; the whole request; back to Chat); 0.14.0: a report she acts on, through TLM's real tool path:
  an errand to a place named "STEP PLEASE", whose done report's wording the stand-in answers with a real `go_to_place`
  call to "dock" and then her words: the dock errand starts and counts as her own, her history reads event, call,
  result, words, the report gets her words, and the request offered tools; 0.26.9: her welcome: the real join noted,
  and at the end a greeting worded through TLM's site (the request without tools), with the bubble over her head, her
  journal line and the dot on your side.
  Screenshots go to `run-client/screenshots`. **Last run (0.26.9): 181 of 181**; before that 0.15.0: 93 of 93 (0.13.0: the Mind tab; its
  screenshots `26_mind_plan` to `30_mind_full`, copied to `docs/screenshots/`) (no Create
  in `run-client/mods`: the crank mixins stay off there). In the 0.2.0 run the requests the stand-in received showed
  TLM building the character settings for "Reimu" and "Marisa" with the model's description (the Tell Maids difference
  above). The 0.5.0 run's screenshots are in `docs/screenshots/`.

## Versions

- **0.26.9** (2026-12-07; your choices at 11:50 and after): **her welcome** (the roadmap's *Taking over from
  Self-Talk*, phase 2): when you join, each of your maids within chat range greets you once in her own words, with how
  long you were away by the clock and where things stand (on a server, also what she reported meanwhile), like a
  worded report with a bubble over her head when she's near; switch Self-Talk's own welcome off (see *Her welcome*).
  Planner's ask: **her mode** (`home` or `follow`) on the outcome log's begin, run and errand lines. Full self-test
  1355 of 1355 (17 checks for the welcome, 3 for the mode field); client test 181 of 181 (the welcome noted on a real
  join, then worded through TLM's site, with the bubble, the journal line and the dot on your side).
- **0.26.8** (2026-12-07; your choices at 00:33 and 10:18): from Day 68's finding (Personality's follow jumps set her
  back at the Field's corner while she followed you; see *Errands and places*): **her routine task waits while she
  follows you** (`routines.taskWaitsWhileFollowing`, on: she says so once and starts once you have her stay home),
  **Run once says** a run may go astray in follow mode while Personality's follow jumps are on, and a **set-back
  watch**: a walk on which she loses ground she had made three times in one errand is reported once, and
  `path.set_back` in the outcome log counts them. **The shift line names every slow run**, slowest first (Planner's
  find: Day 68 had two, the line named one). **Lean requests** (the token analysis of the day): Self-Talk's lines go in
  only from as far back as her history reaches, a tool's result further back than 128 messages as a short stub, and
  the Mind trace says what each request carried and what your LLM site counted, the cache's share included (see
  *Keeping each request lean*); **her self-talk heard**: a line in her context tells her you hear it when you're near.
  For trying in game, `senses.aimTurnsHead` (off) turns her head where her aimed glances look. Full self-test 1335 of
  1335; client test 176 of 176.
- **0.26.7** (2026-12-05, your plan of 16:34: "the plan looks good"): **looking around in the background** (see *Looking
  around in the background*): one passive glance in three is aimed where a look is worth most (the ways she hasn't
  looked lately, and during a Work as where her crops have likely ripened), so every way is seen within 60 ticks while
  she's busy and 200 while idle. With it, a Work as until her eyes feed **decides at once**, with a glance toward any way
  not seen lately (0.26.6 had her look round for three seconds). **Her farm search brought forward** when she knows of
  a ripe crop and TLM's farm task is waiting on its own clock (Planner's measurement of 0.26.6: its Work as steps took
  99 to 499 ticks, from 39 to 99, mostly waiting for TLM's next search after the look). Planner's four asks after 0.26.6: a **double chest** is one container by either half (the
  storage room's east chest was missing at the Field), `crops.bounds`, and where she believes you are (`master`) on
  the begin line; a class's `room` stays out, as intended. Self-test (routines part) 864 of 864: an until on `crops_at`
  ended after 160 worked ticks with one glance; a crop that ripened in her memory was cut 42 ticks later, TLM's wait cut
  short by 125. Full self-test 1307 of 1307; client test 175 of 175.
- **0.26.6** (2026-12-05, agreed with you at 12:09, from Planner's asks for its simulator): **the begin line** in the
  outcome log, what she believes as a run or errand begins (see *The outcome log*), for the simulator to be scored on
  your play; her **cuts** on a Work as line, counted at TLM's harvest; a lead step's **walk**, with the ticks she
  waited for you; and **Work as until looks around** before it ends her work when it reads her eyes (your decision: "how
  a person would act"). A shared routine whose import is refused now opens in the editor unsaved, to be put right
  there (agreed after 0.26.5). Network version 14. Full self-test 1289 of 1289; client test 175 of 175.
- **0.26.5** (2026-12-04, the user: "0.26.5 now" and "next version"; from Planner's run of 0.26.4): a run's `steps_hash`
  (and its `def`'s) no longer moves when a routine it calls changes only its notes or cells: the filled-in calls'
  `called_routine_hash` (the new `call.hash`) had got into what it's taken over; runs with calls hash as in 0.26.3
  again. Importing a shared routine whose name this world has makes it that routine's next version (your choice; its
  History keeps the one before), where 0.26.4 put it beside it as "Name (2)"; the editor shows it at once. Full
  self-test 1269 of 1269; client test 174 of 174.
- **0.26.4** (2026-12-04, the user: "Let's go for it"; sharing with the routines it calls, the user's choice): **the
  editor's last parts and sharing between worlds**, phase 3's parts 6 and 7 (see *The editor's last parts*): a
  Crossing connector; your layout kept when steps are added or removed in the JSON view; a task piece under the Work as
  icon with her tasks listed with their icons (your suggestion); item classes listed when `#` is typed in an item
  piece (in 0.26.2 they weren't offered after all); Share and Shared… for `config/maidbrain/routines`, with the
  routines a routine calls. Planner's asks after 0.26.3: `-Ptwalso`, `call.hash`, the skill's line on 20 ticks, and
  the README's words on the call hashes. Network version 13. Full self-test 1267 of 1268 (the one: 0.17.6's look-around
  timing check, 1.05 ms over its bound on a slow tick average; the routines part again: 829 of 829, that check 0.06 ms);
  client test 174 of 174 (six new: the Crossing, item classes in the list, her tasks listed and narrowed, Share and
  Shared…).
- **0.26.3** (2026-12-04, the user: "include the grid pieces in 0.26.3"): **calls, `takes`, `{"arg"}` and Return**,
  phase 3's part 5 (see *Calls, what a routine takes, and Return*), with their grid pieces (Call, Return, Arg; what a
  routine takes in its settings). Stop ends the run, Return the routine (the lead's choice); changing or deleting a
  routine with callers warns and allows (your choice). A run fills its calls in as it begins and holds that; its log
  says where each step came from (`call`), and its `def` line has what ran (`expanded`). `routine_read` can show a
  routine filled in. Fixed from Planner's run of 0.26.2: a Take of an item class went on to every container at the
  place after it had its count (the step's "done" counted only a want settled on one item); now it stops, as a Take
  of one item does. Found on the way: a copied grid piece lost Mark place's keep (fixed). Network version 12. Full
  self-test 1245 of 1246 (the one: a check still expecting the "unknown part" sentence without `takes`; fixed, and the
  routines part run again on the final code: 808 of 808, with a check of the class Take's fix); client test 168 of 168
  (nine new: the palette, a Call piece's sides from what the routine takes, a place piece on its side, what a routine
  takes typed in its settings).
- **0.26.2** (2026-12-04, the user at 09:21: "warn-and-allow", the rest of the spec's open points as Core answered,
  one release or two left to Core: two, so calls are 0.26.3): **item classes**, phase 3's part 4 (see *Item classes*):
  `#` and an item tag's id where an item's name goes (Take, Store, Hand over, `in_bag`, `in_containers`), one kind a
  step, counts over the class, the kind there is most of first; the checker knows tags (none: an error with the
  nearest; empty: a warning; in `room_at`: an error); the step line's `kinds` entry names the class with `got` by
  real item (Planner's ask). The skill names seven classes that are in this pack. Full self-test 1180 of 1180; client test
  159 of 159 (one new check: the editor's checks know item tags).
- **0.26.1** (2026-12-03, the user: "let's do those three now"; Planner's three asks after its run of 0.26.0): a run
  that failed says what failed in its line's `why`: the why of the step whose failure ended it, as that step's own line
  has it, or `bad_value` or `limit` with the sentence (it said `routine` and a sentence). A Work as whose until held as
  it began has the `crops` she remembered then, with `season`, `term` and `weather`, as a begun one has. The test
  world's `-Ptwtopup=N` brings the butterflies N ticks after each run's start, so they can come while she's away, as in
  play. Found on the way: 0.26.0's new reasons (`place_gone`, `carries_none`, `bad_step`, and now `bad_value`, `limit`)
  had no words, so her track record would have shown a bare text key for a run one of them ended; they have words now
  (`timeout` too). Corrected: 0.26.0's notes said she hadn't seen the Field at the until run's first harvest; nothing
  there was ripe (Planner's find). The bunker's walk out, 162 ticks against 156 planned with three boxes (Planner's
  run): the keycard swipe of 0.25.3, left as it is (your call). Full self-test 1164 of 1164; client
  test not rerun: nothing on the client side changed, and none of its checks reads a run line, a Work as line or her
  track record (looked for, after 0.25.2's miss).
- **0.26.0** (2026-12-03, the user: "let's go for A in (1), all three fixes, and the suggested names"; routines phase 3,
  parts 1 to 3, from Planner's spec `planner/routines-phase3-spec.md`): **Try**, **`last_step_why`**, **Work as until**
  on an Until piece (your choice A), **six sensors of what she remembers of a place**, and **notes** beside the steps
  (see *Phase 3, its first part*). Outcome log: a routine's failed step line waits for the piece after it and says what
  took the failure (`caught`: `try`, or the taking piece's kind); a Work as line with an until has `until`, `ended`
  (`until` or `hours`) and `passed` (true when the until held as it began); run lines have `steps_hash` (the steps
  alone: not the notes, the name or the layout) and `hands`; a Take that got none because her bag was full says
  `bag_full`; gain counts what she holds as well as her bag (Planner's find 1). Slow starts (Planner's find 2): as Work
  as gave her task back, TLM set her a walk back into her home area at 0.3 speed while her brain was rebuilt, and her
  errand's walk left it standing until its next refresh, up to 40 ticks later; a walk target that isn't her errand's is
  now replaced at once. In the test world, the walks from the Field to the bunker: before, 3 of 12 started 26 to 53
  ticks over; now all 12 are within 0 to 3. Test world: the bunker's metal desk drawer stands in as a barrel (Planner's
  find 3), so she knows and opens the bunker's three boxes as in play; Harvest Time v8; `-Ptwroutine` (another routine
  in Harvest Time's place, e.g. one with Work as until) and `-Ptwtrace` (the first ticks of each walk to the bunker,
  a line a tick). Full self-test 1151 of 1151; client test 158 of
  158. The client test's own fixes: the journal's words for a mark have changed since 0.25.2 (the client test wasn't
  rerun then); in the sight test, Marisa's home mode is off while she stands for it (Touhou Little Maid sends a maid in
  home mode back home every 40 ticks of her own clock, AI or not, once she's more than her home radius + 4 away; it
  undid the test's teleport whenever that tick came before the check); the lit piece in Run once is looked for the
  whole time she runs (it goes dark for a moment between two actions).
- **0.25.3** (2026-12-03, the user: "Yes, let's do both A and B"; from your run of 2026-12-03 on 0.25.2): (A) TLM's
  tasks' walks to a block are planned to where she stands on it (0.24.5's goals, without the "from beside" ones, which
  would move where TLM's tasks stand her): the 10 walks `path stats` left to TLM's pathfinder were all TLM's Farm task
  walking to Farmland, a goal the game moves up into the crop, where her search never stands her. (B) The bunker's walk
  out, 162 ticks against 146 four times: the bunker's glass keycard door shuts itself 100 ticks after it opened; since
  0.24.9 she was done at the chests in 83 ticks (was 96), so the walk out was planned through the door still open from
  her way in, without a door's cost, and it shut as she got to it. An open keycard door she has a card for is now
  planned as shut. Reproduced on a copy of your bunker and storage room on the dev server (`BunkerSelfTest`): the old
  way 161 against 145 (twice), as in play; now 161 to 165 against 155, and 153 to 165 against 155 when the door was
  already shut. A keycard door she meets shut still costs her 0 to 10 ticks over the plan's 10: she swipes when it's the
  next block of her way and it opens 10 ticks later, so she often bumps into it first (not changed). Full self-test 1102 of 1103 (the miss: a walk through the keycard door 10 over its plan against a
  10-tick bound; for walks through the door it is 14 now, with a check that the plan has the door's cost; the route
  script then 725 of 725), 445 of 445 with only.txt storage; client test not rerun (nothing on the client side
  changed). The safety checks' "badly hurt (6/20)" also takes 7/20: she can heal a point before she decides.
- **0.25.2** (2026-12-02, the user: "Yes, let's go for all 4 items in 0.25.2"; from your first run on 0.25.1 and
  Planner's reading of it): `/maidbrain path stats` breaks down the walks it left to TLM's pathfinder by whose walk
  and why, with the last case of each (in your run: 6 of 73, none of them her errand's, reasons not yet recorded); her
  own walks' trace line says why too. A mark is kept in the outcome log exactly as long as the line it marks (Planner's
  find). Her journal's line for a mark no longer puts the outcome in quotes around quotes. A Work as line's `crops` and
  `crops_end` carry `stages`, the crops at each growth stage (Planner's want, for a model of how her field grows between
  harvests; your go). `master.seen` on a step is at most the step's `ticks` (Planner's note). Self-test: marks pruned
  with their line, `seen` within the step, fallbacks by whose walk and why (her errand with ownWalks off; a check with
  tasks off), the journal's words for an errand's and a routine step's mark, the stages at the start and end of a Work
  as farm. Full self-test 1072 of 1072, 445 of 445 with only.txt storage; client test not rerun
  (nothing on the client side changed).
- **0.25.1** (2026-12-02, the user: "Sure, we can proceed with 0.25.1"; step 12 phase 1's last part, as planned):
  **your word on what she did** in the Mind tab (see *Your word on it*). The user's choices (2026-12-02): a mark goes
  into her outcome log and her journal (so she knows now; not into her track record), Stop offers "she comes to you" or
  "back to her usual ways" (no sitting down), stops her routine task for good, and the note is written in a small box
  under the line marked. Trace events now carry the outcome line they're about (an errand's or run's end, a routine
  step's end); a timed-out routine step's line is written before its trace event. Self-test: the cage's failed errand
  marked bad with a note (the line, the journal, the trace; unknown events, a mark's own line and other verdicts
  refused), a routine step's line in the trace, Stop on Aya's routine as her task (her task Idle, the run stopped by
  her master, the feedback line, the report, nothing to stop afterwards, she stays stopped); the client test marks a
  report bad with a typed note and stops Marisa both ways (screenshots 47 to 50). Full self-test 1067 of 1067, 444
  with only.txt storage; client test 153 of 153.
- **0.25.0** (2026-12-01, the user: "Yes, we can start step 12"; step 12 phase 1's second half, the server side; the
  feedback buttons are 0.25.1): **what she makes of her outcome log** (see *What she makes of it*): her track record in
  every message, the daily line at the end of her shift for each routine she ran as her task (routines only, as
  agreed), and detail in a failed or stopped errand's report when her way was the trouble, or in a done one's when it
  took unusually long. Choices made while building (the roadmap tab has them as a suggestion): the failure detail only
  when the way was the trouble (time alone on a "no room" tells nothing); "gathered" for Work as gains; a routine only
  called off is left out of the daily line; an unusually long run as her task shows in the daily line; errand kinds by
  her tools' names. Settings `outcomes.trackDays`, `contextChars`, `unusual`, `dailyLine`, `detail`. Self-test
  `TrackSelfTest` (made-up lines: the block, its order and room, the daily line, the details), the walled-in spot with
  her path taken away every 15 ticks (as Personality's Calm did on day 32: "12 s on this step, 12 new plans" in her
  report, "cage 0 of 2" in her track record), and a routine as her task at a forced shift end. Full self-test 1055 of
  1055, 444 with only.txt storage.
- **0.24.9** (2026-12-01, the user's choice of (a): diagonal drops and step-ups): her search drops off an edge
  diagonally (past both corners at her own height, then down the diagonal's column; no water or ladder at its foot),
  so a line down a slope at an angle no longer zigzags with a turn at every drop. The Lookout's way down to the old
  home spot on the self-test's copy: 255 ticks against 257 planned (302 against 264 in 0.24.8); down to home 298
  against 297; up 377 against 378. Diagonal jumps up were built too and taken out again: the game's movement control
  can't carry one out (her body meets the corner blocks before it jumps), so she stalled: up the test slope at an
  angle she never arrived, and the Lookout walk up took 901 ticks. They wait for her own walking control (the
  Pathfinder design tab's layer 2). New in the self-test: a slope at an angle (terraces every 3 blocks along both
  axes), up and down; the old-home walk is held to its plan now.
- **0.24.8** (2026-12-01, from Planner's reading of 0.24.6 and 0.24.7): (1) a `version` line in the outcome log
  whenever the version writing to a file changes (Planner's want: lines of 0.24.5 and 0.24.7 could be told apart only
  by date). (2) Planner's open one, the walks down from Lookout Point to the master at the old home spot (45 to 51 ticks
  over in play): reproduced on the copy of the user's world in the self-test, 302 ticks against 264 planned. A log of
  where along the plan she loses the time shows it on the hillside stretches where the line down mixes diagonal steps
  with drops (+11 to +16 ticks a stretch of six steps); straight drops and diagonals on the level match. Also measured:
  straight drops of two and three blocks, -0.7 to +3.0 ticks a drop against the plan, depending on their spacing.
  Logged in the self-test, not yet costed: a proposal for the next release.
- **0.24.7** (2026-12-01, her walking times on hills): in play the Lookout hillside took her 69 to 80 ticks more than
  her pathfinder planned (Planner; the user's recording: about 4 blocks a second up its one-block steps against 7.2 on
  the flat). Measured on the dev server: hills of one-block steps every 1, 2 and 4 blocks cost +4.3 to +4.7 ticks a step
  over the plan going up, and the Lookout stretch of the user's world, copied into the self-test, took 379 ticks against
  310 planned (391 against 311 in play). A jump up a block now costs 9.5 ticks over walking (5 before) and a step down
  half a block 1.6 (it cost 1.6 to 1.7 more than planned; a step up half a block matched). The way down to home matched
  the plan on the copy (303 against 301); in play the walks down to the master were 45 to 51 over, so that difference
  probably lies elsewhere (a guess: the end of a walk to her master, not the hill). New in the self-test: the hills (`MoveSelfTest`) and the
  Lookout walks (`LookoutSelfTest`, from `tools/world_export/export_lookout.py`), each held to its plan by a check (1005 checks).
- **0.24.6** (2026-12-01, from Planner's reading of the user's third and fourth tests in play): (1) in a Work as she
  heard her own harvest as news ("wheat crops breaking right by her (7 times)", the recording: 19 breakings for 19
  crops cut). TLM's Farm cuts a ripe crop by playing its breaking with no one named, setting it back to age 0 and then
  sending a "block changed" game event that names her; her hearing tied a breaking to its cause only through "broken",
  "placed", "opened" and "closed". Now "changed" too. (2) She cut a crop and still remembered it ripe (`crops_end` 1 of
  24 after a half hour that gained 3 Wheat): her memory changed only when her eyes caught the change. Now a block she
  changes, breaks, places, opens or closes herself is in her memory as she left it. (3) Work as lines get `gain_at`
  (Planner's want): when in the step her bag first and last grew. Next: 0.24.7, her walking costs on hills (the user's
  recording: a step up costs her about twice what her pathfinder counts).
- **0.24.5** (2026-12-01, from Planner's reading of the user's Mind trace from the senses recording): at each visit to
  Skadi's storage-room chest her pathfinder ran two searches to the block above it, an instant one of about 1,920 steps
  and one on the worker of about 1,340, both ending in "no way to the goal", and the same on her walk home to a home spot
  set in a block. The game's ground navigation moves a goal in a solid block up to the first free block above it (in the
  air, down to the block above the ground); her pathfinder stands her feet in a block whose top is lower than a full
  block, so it never stands in the block above one. Her own walks now plan to where she stands on the block in her
  pathfinder's terms, and to a container, a door, a gate or a trapdoor also from beside it (a block higher or lower
  too); sitting back down, only the spot. The Mind trace names the block a walk is for ("a Chest at ...") whatever she
  plans to for it. In the self-test, the routine's walk to its chest (8 searches that found no way in 0.24.4) is now 2 whole paths
  of 2 blocks; new: walks to a chest under a two-high shelf, to a slab and to the air just above a slab.
- **0.24.4** (2026-11-30, from the user's second in-game test and the senses recording): a door she opened as her
  master (a right-click as him) or with a keycard sends no game event of hers (a keycard door beeps, opens half a
  second later and shuts itself after five), so Skadi heard the bunker's keycard door she had just opened as "a door
  opening right by her (2 times)"; what a door she acted on does in the next 10 seconds is now her own doing to her
  ears. The outcome log's walk home after a put-away had no plan of hers in play (twice) and the self-test's walk to
  the Cherry Door none either: the game's ground navigation plans to the first free block above a target in a solid
  block, or to the ground below one in the air, and her plan for that block wasn't taken for her errand's walk. Now a
  plan for the target's column counts. A cached or reused plan for her walk counts once too, and a walk of more than
  4 blocks with no plan counted says why in the game log. A routine's look-around, stay or Wait until gets the
  household place within 6 blocks as `place`.
- **0.24.3** (2026-11-29, from the user's in-game test of 0.24.2 and the user's choices): `journal_search` weighs each
  word by how rare it is in her journal, counts words found together and in order extra, and keeps only the entries
  whose words weigh at least half of the best one's (asked about "pillager rocks north-east", Skadi's AI had twelve
  entries back, most of them only "north-east", and said "north-west" and "six", both from a golem's entry: now six
  entries, the two about the rocks first). A household place named in the search adds the place as `place_list` says
  it and what she wrote while within 8 blocks of it (not entries naming another place). Hearing: a container opened
  or closed is tied to whoever did it, like a door: her own isn't news to her ("the chests near you were just
  opening"), and someone's in her sight is theirs. The outcome log: `master` on a step (`seen` ticks and `nearest`
  blocks, from her sight; Planner's stage 1 of "What others do around her", the user's decision), and `path.tlm` when
  TLM's pathfinder planned her walk (the walk home in the user's test had no plan of hers and no expected ticks; the
  self-test's walk home has both, so the reason was in that world). Self-test checks for each.
- **0.24.2** (2026-11-29, the user's go-ahead for Planner's requests at once): fixes in the outcome log from Planner's
  reading of the self-test's 315 lines. A container step whose visit started over (picked up after a pause, or after a
  reload) recorded its start again: each asked kind twice in `kinds` (so their `moved` summed to double `items`), and
  `believed`, `age`, `free_believed` and `known` from her memory after she had already taken from the place; now the
  first start stands (a later one at most raises `known`). A Store that had put all of it away before a pause, picked
  up with nothing left, had no `fit`; it now says `fit` true. Work as lines carry `place`, the household place within
  6 blocks of where she works (they are kept with no limit, so the yield can be read by place). Self-test checks for
  each.
- **0.24.1** (2026-11-29, the user's choice of a small release now): two fields in the outcome log's `walk`, from
  Planner's reading of 0.24.0 against its note: `left` (true on a walk she left out partway, as a second errand came
  while she was on her way back; `short` left out when the walk had no fixed target) and `planned_at` (ticks into the
  walk when the plan behind `expected` was made: on a long walk the first plan that reaches can come late). `v` stays
  1. A self-test scenario for the walk back left partway. Her track record, the daily line, detail on failures and
  the feedback buttons come in a later release (after 0.24.2 and 0.24.3).
- **0.24.0** (2026-11-29, the user's decision to start step 12's phase 1, as two releases): **the outcome log** (see
  *The outcome log*): a line for each errand, routine run and step, with how it turned out, how long it took, her walk
  against her pathfinder's estimate, what she believed was in the containers against what she found, and what Work as
  yielded with the crops, season and weather. The fields re-confirmed with Planner first (`planner/outcome-log-fields.md`),
  with two of Planner's asks the user approved: raw lines kept 60 game days (not 7) and step lines for plain errands
  too. Nothing she sees changes: her track record, the daily line, detail on failures and the user's feedback
  buttons in the Mind tab come in a later release (after 0.24.1 to 0.24.3, from Planner's reading of the lines and the user's test). Settings `outcomes.enabled`, `outcomes.days`. OutcomesSelfTest: pruning, and
  the lines the errand and routine scripts leave, read back after them.
- **0.23.5** (2026-11-28, the user's go-ahead for the bell and horn scenes and the player side): a horn she hears is "a horn
  sounding" ("a far-off horn" unclear); the alarm kind's only words had been "a bell ringing" (found in the horn
  scene). The scripted scenes get 15 and 16 (a bell rung beside its maker, a goat horn blown by its holder) and the
  player side on the dev client (`runClientscenes`, scenes 17 to 19). HearingSelfTest: a goat horn and a bell, each
  heard as itself.
- **0.23.4** (2026-11-28, the user's go-ahead): her recording answers two questions of Planner's. A `heard` line says what
  the sound came through (`through`: solid, wool, glass, leaves, liquid, door, partial), so a shot behind glass she
  watches is muffled and through glass, not behind something that hides it. A `left` line for one hidden says what hid
  it as she sees it (`cover`: the block, how far, how wide, the yaws of its edges). The scripted scenes get Planner's
  second set (scenes 9 to 13: two at the spot, behind glass, while she looks away or walks off, other covers, a Villager
  with a gun and Pillagers standing by) and a seed (`-PscenesSeed`). RecordSelfTest: a note block behind glass (glass,
  not blocked) and the stone wall's cover (stone, about 8 blocks).
- **0.23.3** (2026-11-28): her glances' shortcut for a creature seen a moment ago (no line from her eyes again while it
  stays put) now goes by where she last gave it a full look, within half a block, and leaves her memory where she saw
  it. Before, it went by where her memory had it, within a block, and moved her memory to where the creature really
  was, so one walking at 2 blocks a second could be "seen" behind a wall for up to 3 seconds, her memory following it
  to its hidden spot. Found in the first scripted scenes for Planner (`./gradlew runScenes`, new: Planner's eight scenes
  with mob actors, a recording and a manifest line per round). RecordSelfTest: a Zombie creeping a third of a block a
  glance behind a wall is looked at again and kept where she saw it.
- **0.23.2** (2026-11-28, the user's go-ahead): Scorched Guns' fire sounds (`item.<gun>.fire`, `fire_2`, `enchanted_fire`,
  `silenced_fire`) are gunshots to her ears. A player's shot sends the game's shot event, which she heard as a gunshot,
  but a mob's or a maid's (Scorched Guns' gunner mobs, its maid layer) sends only the gun's sound, which she took for the
  shooter making a noise ("a Pillager making noise"). The shooter is whoever stands at the sound's spot (or the nearest
  with a gun within 2 blocks, her ears' guess), its gun named as for a player's shot; a silenced gun's is "a muffled
  shot"; a shot event and its sound together are one shot. Charge-ups (`pre_fire`) and a jetpack's thrust aren't
  shots. Found answering Planner's request for scripted scenes. The cost check of 0.23.0 now measures the re-look
  against not looking again, as the workspace's speed varies. Full run 931 of 931.
- **0.23.1** (2026-11-28, from the user's first recording): any sound of a creature that's dead or dying counts as its
  death for her creature memory, not as a creature heard there: MCA's villagers scream as they die (not a "dying" sound to
  her ears), and Úlfar's falling body's footsteps put him back in her memory a moment after he died. Asleep she hears
  clearly what reaches her (the user's option 1): clarity is judged against her waking threshold, sleep only decides
  what reaches her (before, asleep nothing could be clear: a shot 6 blocks off was "a sharp crack", no gun named).
  Full run 930 of 930.
- **0.23.0** (2026-11-28, the user's choice of option B, fields settled with Planner on the team channel): **a
  recording of what she perceives** (`/maidbrain record`, `senses.recordOnLoad`, `senses.recordMaxMB`; see
  *Recording what she perceives*): start, self, seen, left, heard, event, pause, resume and stop lines, what she
  perceived apart from the game's `truth`. Her sight makes out what someone holds (about 12 blocks in good light,
  `sight tune hand`) and looks again at a creature that stays put every 3 seconds (one behind a door closed after
  she saw it had stayed in sight). Storage-only 406 of 406; full run 929 of 929.
- **0.22.2** (2026-11-28, from the user's in-game test): a creature she saw die, killed or heard die (its death
  cry) leaves her creature memory, and so *Threats near her* (it had stayed for a minute, also "heard behind a wall"
  from its cry); a sound is no longer taken for a body that died a moment before at the same spot. Her own place at a
  spot (within 2 blocks) a place already marks by a name like it ("infested patch near storage" by "… storage room"),
  and any her diary names there, is only said to be marked ("Which place? Several match" came from this); a different
  name there is still hers to make. Gunfire into her journal at most once per direction in 10 minutes (the user's
  choice; recent events count every shot). Cheaper: her weather for masking read every 30 seconds (was 5), a report's
  household check only when the master is away. `sight memory` adds where hearing's time went and the longest tick.
  The log's "asked" keeps its start and its end (300 characters each). Storage-only 392 of 392; full run 915 of 915.
- **0.22.1** (2026-11-27, the user's choice of option 1): getting used to a sound no longer dulls her to danger: an
  attack, a mob banging on a door or breaking it down (now heard, from the server's level events, with whoever is at
  it: "heard a Husk banging on a door close by to the west", into her journal), a hostile within 8 blocks with
  nothing between, and an alarming sound twice as loud as the usual from there are news again, and the count starts
  over. Full run 911 of 911; storage-only 388 of 388 (4 new checks).
- **0.22.0** (2026-11-27): **her hearing** (step 8, layer 3; see *Her hearing*): the sounds the server plays, blocks
  broken, shots (Scorched Guns, with the gun and a silencer, no hook needed), cannons' shells (Big Cannons), lightning
  and explosions reach the maids in range; loudness falls off with distance and is muffled by the length of the line
  through each block between (wool, solid, doors, liquids, part blocks, glass, leaves); her threshold rises in rain
  and thunder and while she sleeps; clearly heard she can tell what it is, faintly she can't; where in eight
  directions, close, nearby or far, above or below, roughly. A creature heard goes into her creature memory, so a
  threat behind a wall is reported ("Heard a Husk (about 6 blocks west, behind a wall)."), counted by getting to
  safety and listed in *Threats near her*; explosions, shots, cannons, blocks broken, doors, a note block, a bell, a
  fuse and close lightning go into her recent events, deaths she hears but doesn't see too ("heard a Wandering
  Trader die close by to the west"), the loud ones into her journal; an explosion, a cannon or gunfire at a household
  place while you're away is reported. Her own doings, what she sees anyway and sounds she keeps hearing at one place
  aren't news. A data map (`maidbrain:audible` on sound events) names the sounds their names don't tell.
  `/maidbrain sight show` draws what she hears, `sight memory` lists it with the cost, `sight tune` has the
  hearing numbers. `mind.logTrace`: a request's line in the game log now ends with what it asked (unless it's your
  own message, which has its line) and what her senses told her (where she is, threats, hazards, what she noticed
  lately, her latest report), the user's choice over logging whole requests. Setting `senses.hearing` (on). Full
  run 907 of 907, client checks 138 of 138; cost on the dev server: 0.063 ms per maid per second with 50 cows mooing around her as in play in the
  rain (about 8 sounds a second; median), 0.25 with every cow every second.
- **0.21.9** (2026-11-27, the user's answer to 0.21.8's question, option 3): marking a place that's already marked,
  with nothing new asked (no `at`, or `at` naming that place or what it marks within 8 blocks; no `keep`, no `days`;
  not a routine), returns "Already marked: \"…\" at x, y, z, whose (marked by …, on day …), until when. Nothing changed.
  To move it, give at; to change how long it stays, give keep." Before, no `at` moved it to where her master stood
  and made it the household's for good. With `keep` or `days` but no `at`, it now stays where it is ("where it is";
  "Before, it was Aya's own, until it's gone.") and keeps its note when none is given. An `at` given on purpose (here,
  master, coordinates, another place) moves it as before. Routines' Mark place unchanged. 3 new checks, 2 adjusted
  (they re-marked at the same spot expecting "replaces the old spot"); full run 889 of 889.
- **0.21.8** (2026-11-27, after the user's test of 0.21.6: "Please mark it!" took her four `place_mark` calls; her
  Mind trace was gone with the game): config `mind.logTrace` (OFF / AI / ALL) writes the Mind trace to the game log.
  A probe of likely calls in the self-test found: `keep = until_gone` with `at` = an infection place, or "the infested
  patch" (the tool's own example, which resolves as that place by name), was refused with a message that suggested the
  same "the infested patch" again: a loop. Now until_gone at a household place waits on that place's own thing (an
  infection place's "infested") or on what `at` says, if she remembers it there, and otherwise says she doesn't
  remember it there and suggests keep = days. Her own place marked again without `keep` (or `days`) keeps lasting as it
  did, instead of turning into 3 days. `at`'s description: when her master asks her to mark something she saw or told
  them about, say what it is, not where they stand. Not changed (a question to the user): a mark her master asks for
  with the name of an existing place and no `at` moves it to where the master stands, for good. 7 new checks; full run
  886 of 886.
- **0.21.7** (2026-11-27, from the user's in-game test of 0.21.6: leading to two infested patches): a lead whose errand
  ended where they arrived (she was home already, or nothing came after) reported twice: the generic "Errand done: …"
  first, then "Led you to …", and she answered each. `Errands.lead` advanced before reporting; now it reports first.
  1 new check (an errand that ends on arrival reports once); full run 879 of 879.
- **0.21.6** (2026-11-27, the user's choices after 0.21.5): her places on Xaero's Minimap as regular waypoints in a set
  of their own ("Maid Brain"; the user chose a set of its own over the current set or temporary waypoints):
  `world/PlaceSync` (sends the household's marked places to the master on login and within a second of a change;
  `Places.CHANGED`), payload `MapPlaces`, `client/XaeroPlaces` (Xaero's `BuiltInHudModules.MINIMAP` session → current
  world → set "Maid Brain"; replaced and saved with Xaero's `saveWorld` only when it differs; colours aqua / pink;
  stops quietly if Xaero's API differs), `MapWaypoints` skips that set. The routine check `place_exists` (a place by
  that name now; its name needn't exist when the routine is checked) with an icon (a pin and a question mark). Mark
  place's `keep`: run, days, until_gone (a "Keep" button beside the grid cycles them; the Days box shows with days;
  0.21.5 routines with only `days` read as days). Checks in the self-test and, with Xaero's Minimap in the test client,
  the client test.
- **0.21.5** (2026-11-27, places of her own; the user's plan, roadmap tab "Her own places"): `Places.Place` gets
  `Terms` (own: her idea; maker: the maid; untilTime: the overworld day time it goes; untilGone: what it marks, as
  recall_seen reads it; run: a routine run's id); `PlaceSweep` once a minute removes the expired, the until-gone ones
  whose maid no longer remembers what they mark (within 8 blocks), and a run's places once that run isn't going.
  `Where` resolves a place, "here", coordinates or something remembered (a place's name wins; a name several places
  share is asked back). `place_mark` (mine, keep, days), `go_to_place` and `check_seen` use it; `lead_to` (Errand type
  LEAD: waits beyond 10 blocks, goes on within 5, stops after a minute, done when she's there and you're within 8,
  reported at once as news, then follow / stay / return). Routine steps `mark_place` (name, where, days as the piece's
  setting; none: for this run) and `forget_place` (only a place that doesn't last), with icons (a pin and a plus or
  minus); the checker knows a name marked earlier in the routine; a run's places go when it ends. `AutoPlaces`:
  Spore's infection at a household place; the diary may name up to two places (`places` in its JSON). Config
  `errands.autoPlaces`. Many new checks.
- **0.21.4** (2026-11-27, from the in-game test of 0.21.3): what she went to check on (`check_seen`) is reported in
  her master's words ("a Mycelium that she remembered: gone now; also in sight: you 2 blocks north-west"), not in the
  words her own tool's answer uses ("that you remembered", "your master (Bob)"); her journal gets a short line without
  the "also in sight" list ("Checked on the infested patch at Home: a Mycelium seen there before: gone."). What she saw
  on a look-around (`go_to_place` with look_around, arrivals) is told the same way: her master is "you", she is "her",
  "(good light)" and "(fair light)" left out (dim light and dark stay). `Recall.checked` takes a voice (her, her master,
  her journal); `Sight.forMaster`. Reports are now alarms or news (`ReportKinds`): ⚠ in amber for hurt, hungry, a
  threat or hazard, a death or tombstone, a failed errand, a stopped routine, her falling back to safety, a tool call
  written out as text; ✉ in blue for errands arrived, done or called off, a routine's report or change, favorability,
  shift over. In her conversation, the Mind tab and the notice line. 3 new checks (one in the client test).
- **0.21.3** (2026-11-26, an item's exact name is that item only): a name that is exactly some item's name or id (or
  the singular of either, or the name the game shows) means that item alone; loose matching (all the name's words in
  another item's name: "Wheat" in "Wheat Seeds") stays only for names that name no item ("seeds", "iron"). Before, with
  no Wheat in her bag, "Wheat" fitted her Wheat Seeds: `in_bag("Wheat")` counted the seeds and a Store of all Wheat put
  them away (in play: Harvest Time's "Wheat harvested (110)" and 75 Wheat Seeds in the bunker). Through
  `ItemIndex.exact` / `MaidItems.namesAnItem` in `MaidItems.find` (Store, hand-over, `in_bag`, her give and put-away
  tools), `in_containers`, her fetch tool's match against what she saw at a place, and a Take's last-round fallback (a
  routine's Take already looked for the item by id, so it never took the seeds). A routine's Store of "all" of an item
  she carries none of is skipped as done ("she carries no Wheat: nothing to put away"); a counted one still fails, and
  "which one?" stays a failure. Her routines skill says so. 7 new checks.
- **0.21.2** (2026-11-26, the user's fix, built and tested on the PC): a counted Store picked up after a pause or a
  reload goes on with the kind it was putting away and puts away only what's still missing (`Errand.actionStored`, kept
  with the run); "store 8" paused after 5 put away 13 before, and with none of it left it failed ("she carries no
  Stick", which stopped her task) or went on with another kind the name fitted (Wheat: her Wheat Seeds). A listed
  Store that has nothing more to put away after a pause is done; what she took and still carries stays hers to put away.
- **0.21.1** (2026-11-26, the user's fix, built and tested on the PC): a routine's run is one errand, so its Takes and
  Stores were judged by the whole run. Now each action counts by itself (`Errand.actionTaken` and marks into the
  errand's lists): a second Take of the same item takes its own count (it took only what the first left short), a Take
  that finds none fails (it "worked" once the run had taken anything), a full place is a failure the routine can see. A
  Store of `"taken"` puts away what she took and still carries (`Errand.carried`: less what she put away, handed over or
  no longer has), not all she ever took (which put away her own things), and is skipped without the walk when nothing is
  left. The errand is saved after each container (a save and quit in the middle of a Take lost its count, and she took
  it all again), and a Take paused as her task goes on with what it had taken ("take 8" paused after 3 ended at 5).
  Older saves and runs load as they were. The routines skill and the editor's "taken" wording follow. 830 of 830 full
  server checks (with 0.21.2, also run in the cloud workspace).
- **0.21.0** (2026-11-25, her recent events; step 8, phase 1 of the takeover from Self-Talk): a short-term record per
  maid of what happened around her and to her as she saw and felt it (her hurts and their causes, fire, air, her kills
  per fight, deaths she saw by the user's rule, her master hurt in view, her death and revival), shown in her context
  as *What she noticed lately* and, the notable ones, in her journal. New `senses/Events`, setting
  `senses.recentEvents`. Self-Talk's `event_context.enabled` can go off. New self-test checks (a scene with deaths in
  view and behind a wall, kills, hurts, fire and air, her master hurt, the context line, the journal, death and
  revival). 349 storage-only and 771 full server checks. Hearing (0.22.0) is next.
- **0.20.2** (2026-11-25, the pack's mod changes): Design n' Decor (61 machine entries) and Visual Workbench (18
  workstation entries) left the pack, so their entries are out of the noticeable-blocks tags (they were inert anyway:
  every entry is optional). Create: Simulated Additions' three engines (I2, V4, Mid-Drive) are machines. Her Create
  pack skill drops Design n' Decor and Create Buzzy Beez and names Simulated Additions. Found by comparing the tags
  with the pack's installed mods and the 2026-11-25 census; the Redstone Computator and Power Dock's rail jumpers stay
  unlisted. 339 storage-only server checks.
- **0.20.1** (2026-11-25, Self-Talk's language and the crank flake): Self-Talk 1.4.2's welcome greeting ends with a
  hard-coded Chinese block ("当前情境…", the situation it picked) *after* its own "Please always speak in English.", so
  the text nearest the answer was Chinese and some greetings came out in Chinese. `context.language` now also adds a
  short reminder ("(Reply language: English (United States, en_us). …)") to the end of a request's last message when
  that message has Chinese characters and her language isn't Chinese: only the request's copy (Self-Talk keeps only
  her reply). Report for Self-Talk's author in `reports/selftalk-welcome-language.md` (not filed). The crank flake
  (the item-frame check failing now and then since 0.17): with no player online only force-loaded chunks tick their
  entities, and the test forced only the crank's own chunk; while idle she sometimes wandered over its border (4 blocks
  east or 5 south of the crank) and froze there for good. The test now forces the 9 chunks around it, starts the
  item-frame part from a known spot 5 blocks off (so she walks to the crank), and its progress lines say when she's
  outside the ticking chunks. Her crank work itself is unchanged. 5 of 5 storage-only runs and the full run pass.
- **0.20.0** (2026-11-25, seeing creatures, the user's option C): passive creature glances and a short-term creature
  memory with felt blows; threat reports, *Threats near her*, getting to safety and the routines' "hostiles in sight"
  from it (`senses.threatsFromSight`, `senses.creatureGlances`); recall_seen for creatures, with a description that
  sends her AI there rather than to her chat memory; "Where her master is" says when she last saw you; creatures in
  the ray visualiser and the memory command. About 756 server checks (one known flake, the crank with an item frame),
  134 client checks.
- **0.19.1** (2026-11-25, your choice of option C for "what if she can't answer from memory"): `check_seen`, an errand
  to go and look at something she remembers (or at a household place) and report at once how it is now against how
  she remembered it; recall_seen marks what's old enough to have changed and points to it. The self-test's "door
  closing in her view" check holds her passive glances off for its few ticks (one run had a glance see the change
  before the change hook did). 747 server checks.
- **0.19.0** (2026-11-25, seeing blocks phase 2, "making sense of it"): blocks of the kinds that come in patches
  gather into areas in her memory (a field, a vein, an infested patch: one entry, each block's state kept; 0.18
  memories gathered on loading); `recall_seen` answers from her memory with where and when; her age words; the look
  of a place (in look_around, errand look-arounds and her context); her context gains *Where she is* and *Hazards
  she's seen nearby*; fire or infection at a household place and armed or lit explosives are reported as she sees
  them (`reports.hazards`, `hazardCooldown`); place_contents adds the containers she has seen there but not opened;
  `/maidbrain sight memory` shows areas. 741 server checks, 134 client checks.
- **0.18.3** (2026-11-25, from the user's run of 0.18.2 in the pack: between the 102nd and 246th glance, 0.34 ms a
  glance, of which 0.08 ms lines (25 a glance, 3 µs each) and ~0.25 ms neither lines nor new cubes): a glance read her
  weather through `Weather.here`, which with Create: Atmospherics also asks for a forecast and was kept only a second,
  so every other glance paid for it; now `Weather.visibility` reads the visibility alone (Atmospherics' sample, no
  forecast) and keeps it 100 ticks. A block seen at the side of her view is passed over like a hidden one for
  `recheckTicks` while she stays within 2 blocks (it got lines every glance). Measure with the visualiser off: drawing
  her glances adds work inside them.
- **0.18.2** (2026-11-25, from the user's tuning runs in the pack: 16 lines took 0.39 ms, so about 0.2 ms of a glance
  was walking the cubes and handling the blocks in view, and halving her range cut 0.11 ms): a cube's blocks keep their
  state, kind, outline, size, whether they give off light and their state as remembered from when the cube was looked
  through (it's looked through afresh on any change in it), so a glance reads no shapes and builds no strings; a cube
  with nothing in it is passed over before any maths; the light is read only when distance alone doesn't decide; a
  block seen lately as remembered is passed at once; her memory is filed by chunk, so a glance looks only at what she
  remembers in the chunks it passes (1,000 blocks remembered elsewhere cost nothing). Create: Railgun's rail (it glows,
  so it was counted as glow) and core are machines.
- **0.18.1** (2026-11-25, from the user's first look in the pack: 1.04 ms and 75 lines a passive glance, against a
  target of 0.1 ms): a passive glance doesn't look again at a block she saw within `senses.recheckTicks` (60) just as
  she remembers it, nor at one her lines failed to reach within that time from within 2 blocks of where she stands
  (look_around and errand arrivals still look afresh; a change in her view is still seen at once). Lines go to blocks
  of little weight (markings, ores, glow, torches) as if they were twice as far. `/maidbrain sight memory` gives the
  glance time split into lines and new cubes, the blocks in view and how many weren't looked at again;
  `/maidbrain sight memory [maid] kind <kind>` lists one kind with block ids, nearest first. `recheckTicks` is also a
  tuning number (0: every block every glance, for watching all her lines). In the visualiser, blocks not looked at
  again show in a fainter kind colour.
- **0.18.0** (2026-11-25, step 8 layer 2 phase 1, "her eyes", planned in the roadmap tab "Seeing blocks"): she sees blocks.
  A passive glance every 10 ticks wherever her head points (`senses.passiveGlances`, `senses.glanceTicks`), look_around's
  four quarter turns, and the glances on errand arrivals look at the blocks that matter: candidates from each 16-block
  cube's palette (only cubes that might hold one are looked through, and what's found is kept until a block in the cube
  changes), within her field of view (centre to 60°, side to 100°: at the side only nearer things, and not told apart),
  near enough for its size (a full block 48, a torch about 42, a candle 25), the light at the face she'd see (a tenth
  in the dark, unless the block gives off light), the weather and water; then lines from her eyes to the faces turned
  towards her through the game's visual shapes (glass, panes and bars see-through; walls and leaves not), at most
  `senses.raysPerBlock` per block and `senses.raysPerGlance` per glance, nearest and most central first. What she sees
  in the centre of her view goes into her block memory as she saw it (what, where, the state that matters, when first
  and last seen), saved with her; what she sees gone leaves it; a change in her view while she watches (a door closing)
  is seen at once; changes behind her back stay unknown until she looks. At most `senses.blockMemory` (1000) blocks, the
  least important and oldest going first; blocks of little weight (a torch, an ore) away from her household's places
  (named places, map waypoints, her home area) fade a game day after she last saw them (`senses.fadeTicks`). A door
  or tall plant counts once (its lower half), a bed once (its foot). look_around adds "Around you: an open Oak Door 9
  blocks east; a lit Furnace 4 blocks north-east; 6 Wheat Crops 6 to 7 blocks north-east, mostly ripe; ..." (what could
  hurt first). Commands: `/maidbrain sight show|hide [maid]` (the ray visualiser: lines green through, red stopped;
  blocks seen in their kind's colour; turned away: grey out of view, blue too far, purple too dark, red hidden, white
  left for later; her field of view in cyan and teal), `/maidbrain sight tune [name value | reset]` (range, centre,
  side, angle, fullLight, raysPerBlock, raysPerGlance, glanceTicks, for the session; operators or the single-player
  owner), `/maidbrain sight memory [maid]`. In the self-test, a glance at a scene costs 0.04–0.09 ms.
- **0.17.12** (2026-11-25, from the second census, taken with 0.17.11): 30 more lights (Abyssal Decor's lamps and
  Create Furnitures' pillar lamps, whose light the check couldn't see, a street lantern, a traffic light); glowing
  devices as machines (burners, heaters, radiators, the stasis core, empty chunk loaders, the chunk stabilizer, the
  dispenser and dropper...); ovens, the induction range, the herbal cauldron, the workbench and Refurbished
  Furniture's freezers as workstations; mailboxes, the post box, the trial vault and the Nether altar as landmarks;
  Create Stats' and Deep Seas' alarms as warnings; amphorae and wall medkits as containers; Netherman's spawner and
  labyrinth teleport as a spawner and a portal. The freezers leave errand storage (2 slots that take no cobblestone).
- **0.17.11** (2026-11-25, the user's choice after 0.17.10): hazard stripes and caution blocks (Steam 'n' Rails'
  128 stripes, TFMG's 16 caution blocks, Industrially Plated's stripe blocks, Create Stats' hazard trim) in the new tag
  `maidbrain:noticeable/markings`, seen as warnings of weight 1 and as an area (a striped edge is one thing).
- **0.17.10** (2026-11-25, the census review applied): new kinds glow (natural glow: light 6 or more, no block entity,
  as a patch), thruster, hazard (radioactive ash, powder snow, wither roses) and warning (hazard signs and decals, the
  high voltage sign, the warning light). Lights are lights someone made, by name, however dim (a redstone torch
  counts); a glowing device without such a name stays a light. Crops no longer catch potted plants or saplings.
  Furniture storage (177 kinds) joins `#maidbrain:storage`, so her errands fetch from and put away into it; ammo boxes,
  mail boxes, tackle boxes, silos, urns and the like are noticed as containers only. Ammunition is explosive; MineColonies'
  and Trade Post's huts, Create's train stations and postboxes are landmarks; Visual Workbench's tables, butcher's tables
  and kitchen stations are workstations; 272 more machines. The census file gains "Errand storage": each container
  kind her errands use, its slots, and whether a cobblestone would go in. The tag lists come from
  `tools/census/gen.py` run over a census file.
- **0.17.9** (2026-11-24, step 8 layer 2's first piece, planned in the roadmap tab "Seeing blocks"): `senses/Noticeable`
  (the `maidbrain:noticeable` data map: kind, weight 0-10, state property, area, name; kinds container, workstation,
  bed, seat, door, crop, light, fire, machine, infection, explosive, portal, sign, spawner, landmark, ore), the tags
  `maidbrain:noticeable/<kind>` it maps (optional entries for the pack's mods: Create's machines, Spore's infection,
  WariumCE's and Big Cannons' ordnance, Let's Do's and Farmer's Delight's stoves...) and `noticeable/ignored`;
  `senses/BlockKinds` (the data map, then rules by kind of block: fire, lava, magma (weight 3), campfire as light,
  doors, beds, signs, spawners, portals, TNT, crops, workstations, landmarks, `#c:ores`, storage by her errands' rule,
  light 8 or more), cached per block, cleared on reload; `research/BlockCensus` (`/maidbrain census blocks`, anyone:
  `logs/maidbrain-blocks-<time>.txt`, tab-separated: by kind, by mod, every block noticed with why, and the ones worth
  a look: an inventory that isn't storage, a Create kinetic block not listed, a Spore block not listed, a name that
  sounds like a stove, a bomb, a seat, a light, storage, a portal, a little light). Nothing she does changes yet.
- **0.17.8** (2026-11-24, the user's design after seeing 0.17.7's item list): `Program.ItemValue` (an item piece: the
  item's name, or "all" / "taken", and an optional count, any number value) in place of item constants with counts
  (`Program.Items`/`Stack` stay as what a step runs with). JSON: `{"item", "count"}` with the count a number, a value
  (laid out: `{"value": 8, "at": ...}`) or "all"; a list of kinds read as one step per kind (`ProgramJson.oneKindEach`,
  also a laid-out list `{"value": [...]}`); sensor items read as item pieces. `Layout.complete` (an older routine's
  counts placed beside their items, else the layout dropped); the layout gives an item piece's count the role "count".
  Grid: a value piece "item" (`Grid.ITEM`), its count read from a value piece giving into its count side (nothing there,
  or a piece giving nothing: no count, no error). Checker: a count is a whole number from 1 to 100,000, a number value;
  "all"/"taken" for Store only and without a count; no count where a sensor takes an item. Interp: the count worked out
  as the step starts (`Passed(step, why)` below 1: "its count works out to 0: nothing to take"); `Runner.Run.itemCount`
  (saved) for a step picked up again. Editor: the Item piece in the palette (its count side up), no count box or
  Some/All button, the count shown beside the title, "all"/"taken" rows pinned for Store, no red "?" (the border is red
  through the checks), the selection frame just outside the cell. Skill: one kind per step, counts as values, below 1
  skipped. Self-test harness: the far test maids are spawned once their forced chunks are loaded (at tick 20 they were
  lost on a 2-core machine).
- **0.17.7** (2026-11-24): `world/ItemIndex`: every item by name, built once per `Language` object (the game makes a
  new one when the language or resource packs change; the item registry is fixed from start-up, so a changed mod list
  means a new start and a new index; nothing saved), at server start and when the editor opens. Lookups by maps: id
  and path (100), description name (95), singular of either (90), then a name only the game's display uses; loose
  names (60) by word sets intersected. `MaidItems.resolveAny`/`exists` go through it (16,975 requests in the
  self-test answered exactly as the old scoring did); `MaidItems.norm` compiles its patterns once. The editor: one
  "Item" glyph (atlas regenerated, `RoutineIcons.NAMES` gains "Item"), the item list (`itemList`, 18-px rows with
  icons, as many as fit, wheel scrolling, a scroll bar; `ItemIndex.search`), `itemFor` through `ItemIndex.find`.
  Measured (spark, the user's pack, 0.17.6): Run once spent 152 ms checking one item name; on the dev server a name
  was 6.6 to 13 ms, now 0.0025 ms, the index built in 63 to 112 ms (3,215 items).
- **0.17.6** (2026-11-24): from the routines in-game test of 0.17.5 (If and Report). The end of a routine run once:
  `Errands.routineDone` adds what the run took, stored and handed over (`e.taken`, `e.stored`, `e.given`, merged) and her
  count of each now (`MaidItems.countByName`, as `in_bag` counts), report key `errand_done.routine_moved`; the report
  wording's prompt adds "Give numbers only as the event gives them (earlier ones may be out of date), and don't add
  places or plans it doesn't name." (her end report had repeated "twenty-nine" from her earlier report after she had put
  8 back). Her pathfinder: the instant search's time limit is the setting `pathfinder.instantMillis` (5; 50 before),
  checked every 64 steps (1,024 before); `createPath` no longer changes what her current path is for (`BrainPath` carries
  its goals, accuracy, scope and whether the worker should search on; `moveTo` takes them over and starts the worker
  search), so a reachability check doesn't redirect her walk, cancel its worker search or send a later re-plan to the
  check's goal; each trace line of her own walks says what for and who asked (`PathTrace.about`: the target's block or
  entity, her errand by the walk target `Errands.noteWalk` recorded, TLM with its running behaviours, or only a check).
  Routines: a Wait until whose condition already holds when it starts now says so in her trace ("already true: no
  wait"; `Interp.Passed`): before, it was skipped without a word, which in play looked like raining() never coming true.
  Diagnosis kept: `StorageSelfTest` (`only.txt` "storage"), the user's storage room rebuilt block for block.
- **0.17.5** (2026-11-24): fixes from the routines in-game test. Create's seats: `SeatBlockMixin` on
  `SeatBlock.canBePickedUp` (asked by stepping onto a seat, by the lead, and by a contraption's seat) answers for maids
  through `world/Seats` (her master's lead, her own choice by `Seats.choosing`, her master aboard a contraption within
  16 blocks); `Seats.onMount` (NeoForge's mount event) keeps how she got on in her persistent data (`maidbrain_seat`:
  own, master, follow, stepped; a reload keeps it); `Seats.keep` (each tick, first in the errand engine's keep: Create's
  seat puts her in the sitting pose, which would end an errand) gets her off one without a reason, and off the one she
  followed her master onto once he's left it and it stands still. `create/SeatSupport` checks Create's jar first, as for
  the crank; `errands.createSeatsOnlyChosen`. Her pathfinder: `Judge.KEEP_OFF` for a "rail" path type on a block that
  isn't a rail (nor on one), `Planner.KEEP_OFF_TICKS` = 60. Report wording: TLM's own `HistoryMessagesCheck` on the
  request (`ReportWording.checked`): a tool result first in her history (its call dropped out of TLM's 512) made her
  AI's server answer HTTP 400. Her diary: an entry the day already has (case, spacing and the closing punctuation
  aside) isn't written again (`Diary.same`). The editor: ▶ only while her task is Routine, ▷ for the kept one.
  History (from the test): an earlier version the same as the one in use says so ("the same as the one in use
  (version 5): nothing to put back", "(same as in use)" in the list) instead of "is the one in use"; the list's caption
  says its lines are each against the version before, and a line with nothing changed says "the same as version N";
  a version that only repeats the one before (0.17.2's "before" after a Save that changed nothing) is dropped on load.
- **0.17.4** (2026-11-24): the JSON view's checks, and smaller items. `ProgramJson.read` reads the JSON itself
  (`element`, on Gson's streaming reader) so a key given twice is an error at its path (Gson kept the last without a
  word); unknown parts say what they're close to (`closeTo`, `Names.close` with a swap of neighbours counting as one
  edit); `JsonTokens.locate` finds each key and value in the text by its path, `marks` turns errors into places to
  mark (the key for an unknown or doubled part, the name of an unknown sensor, else the value's first line; a missing
  part its parent); `JsonBox.setErrors` marks several. `RoutineScreen`: `jsonProblems` (the reader's errors, kept in
  the status line and on hover until the text changes) stop Grid and Save; Check in the JSON view checks the text
  (`checkJson`); back on the grid, `Program.sameShape`/`copyLayout` keep your layout when only values changed. The
  console (`MaidBrainScreen`) grows to the editor's 900 × 520, its list to 180 wide. Tests: the shift-end report
  with a paused routine; the "her target dropped" check given the few ticks TLM's melee sensor can take.
- **0.17.3** (2026-11-24): the routine history, and fixes from the in-game test. The store keeps every version
  (`RoutineStore.Version`: number, JSON, author, day, the version it put back; the first and the last `KEEP` = 30; the
  same JSON again adds none; "now" and "before" still written so 0.17.2 can read the save, and a 0.17.2 save reads as
  versions 1 and 2). The History screen (`HistoryScreen`, payloads `HistoryAsk`/`History`, network protocol 10) in
  place of Revert: rows with `Diff.summary` from the server, the comparison with the one in use from `Diff.lines` (a
  longest common subsequence over `Render.lines`) on the client; Apply (`Act.APPLY`) saves the chosen version as a new
  one. Her routine task: `cancel_errand` on it pauses it (`Runner.pausedByHer`: suspended as for an incoming errand,
  held `HOLD` = 600 ticks) instead of skipping the step (seen in game: asked to come over, she cancelled first, as
  `come_here`'s text told her, and lost the farming time); `cancel_errand` "routine" stops it for good
  (`Runner.stopForGood`, also the editor's Stop: Idle stays Idle in a Work as step, where `WorkAs.restore` put Routine
  back); `come_here`, `go_to_place` and `cancel_errand` say the routine task gives way by itself. Her context names a
  paused step as not done yet (`Runner.describe`), and the shift-over report says where her routine paused
  (`Runner.pausedNote`, `maidbrain.report.shift_over.routine`). The language line reads "English (United States,
  en_us)" (`Language.label`). The JSON view in colour (`JsonBox`, `JsonTokens`), with broken JSON's place marked,
  and Gson's message put plainly (`ProgramJson.jsonError`: a guess at what's wrong, then Gson's words and the path;
  for the editor and for her AI's drafts alike).
- **0.17.2** (2026-11-23): fixes from the routines in-game test, and the language line. The household's store remembers
  renames (old name → new name, chains followed, saved with the world; a new routine under an old name takes it back):
  `Runner.taskRoutineNow` follows them for her task, the editor's ▶ and routine_list. A timed piece (Stay, Wait until,
  Work as) picked up after an errand, a shift pause or getting to safety walks back to where it began (`Run.timedAt`,
  a GO_TO step labelled "where she left off" when she's more than 3 blocks off; the timed step's time now counts from
  when it starts: a negative `until` in `Errand.Step`), and with no way back goes on where she is. Her change of only
  values keeps the stored layout (`Program.sameShape`, `copyLayout`). A run once whose last action was a Report piece
  ends without a second worded report (`ReportTriggers.recordOnly`: report list, journal and Mind tab only). The
  routines skill says a value is read when its step runs (report before a Store to say how many). The editor grows to
  900 × 520 GUI units. `context.language`: `context/Language` adds "Language: write everything you say in …" to the
  first system message of every request to her site (from the request hook, once per request and its follow-ups), with
  her master's game language from `ServerPlayer.clientInformation()`, remembered per master in
  `data/maidbrain_languages.dat`. Found by the new client check: resizing the window (F11, the GUI scale) with the editor
  open emptied the routine's name box; the name, the JSON and the search now stay.
- **0.17.1** (2026-11-23): her sense of the weather (roadmap step 8, her senses): `senses/Weather` reads Create:
  Atmospherics' regional weather at her spot (else Ecliptic Seasons' precipitation type, else the game's), as she
  perceives it (open sky, a glass roof, under cover, underground), into TLM's own Weather line (mixin
  `WorldWeatherContextMixin`, setting `context.weather`), her sight's range in weather and `look_around`'s words, and the
  routines' `raining()` (now rain, snow or hail she sees or hears). Ecliptic Seasons' separate "Weather where she is"
  line is gone (its `isSnowAt` is true for rain too: she spoke of snow on a dry midsummer day, 2026-11-23). Tests with
  packfixes 1.33.0 and Personality 1.6.5: Personality's Calm trait leaves a maid on an errand alone (the cause of the
  stalls and caves in the routine test; packfixes' `personality_calm_seek`).
- **0.17.0** (2026-11-23): roadmap step 10, routines, phases 1 and 2 (see *Routines*): the program as JSON (steps,
  JsonLogic-style values, sensors), its checks (errors and warnings with where they are), the interpreter (limits:
  64 rounds, 256 actions, 200 values a tick), runs once (an errand) and as her task (TLM's Routine task: her work
  shift, 10 s between runs, picking up after an errand), Work as (her TLM task for a while where she stands, with a
  temporary work area), saving per household (her changes to yours keep the version before), her AI's tools
  `routine_list/read/draft/run` and the `routines` skill, and the editor (grid at her favorability's size, JSON view,
  palette, piece settings, checks as you work, undo, the piece she's on lit), "▶ Routines" in the console, Plan rows in the
  Mind tab and a "Her routine" line in her context. Found while testing: in a Work as step her walks were her errand's
  and stopped a block short of the farmland (she harvested nothing); they're TLM's task walks now.
- **0.16.1** (2026-11-22): after the first walk in play: she steers along her path's line on land (a point ahead on
  straight runs, against her drift, slower before drops she'd overshoot), steps she's carried past count as made, a
  watch for circling notes it in her trace and `path stats`; `/maidbrain path show` draws lines instead of particles,
  with `search` the blocks her searches looked at. A stretch of the user's world in the self-test (script R).
- **0.16.0** (2026-11-22): roadmap step 11 part 2, her own pathfinder (see *Her own pathfinder*): Maid Brain's
  navigation on every maid, its own search (costs in ticks, currents, a worker thread with an instant search ahead of
  it), her own swimming (holding her course, the lift over a bank, `swimBoost`), plans again on falling behind or a block
  changing ahead, TLM's pathfinder for switched-off scopes, ships and a way only it finds; `/maidbrain path show|hide|stats`
  and plan lines in the Mind tab's Trace. Includes 0.15.0 (doors), which wasn't installed.
- **0.15.0** (2026-11-22): roadmap step 11, doors: maids open vanilla-type doors that open by hand but aren't in
  `#minecraft:wooden_doors` (vanilla copper doors included), other mods' doors by right-click as their master, keycard
  doors (Create: Lights & Controls) by swiping a matching card from their inventory, and powered doors (Create: Stats &
  Power) with their master's clearance; closed behind them; a mixin on TLM's pathfinder makes doors she can open
  passable for her. The `safety` config comment brought up to date (0.14.1's getting up).
- **0.14.1** (2026-11-22): getting to safety while sitting, asleep, on a seat or riding (off when she safely can;
  riding with her master she stays aboard); one her master had sit goes back to where she sat afterwards and sits down
  again (waiting while there's danger there). Her master counts as a destination only within `safety.maxDistance`.
- **0.14.0** (2026-11-22): step 4 item 4, getting to safety: badly hurt or outmatched, she falls back on her own to
  the nearest safe place (new tool `place_safe`; else home, her master, or away), whatever her task (the errand's
  activity takes over from the work activity where combat tasks fight; her target dropped; TLM's panic held off), and
  recovers there; `get_to_safety` for "run!". With it, reports she can act on: done and arrived reports offer her tools
  (the event in her history first, a longer wait, at most 3 errands of her own before her master speaks again), and
  the same errand isn't lined up twice. Includes 0.13.1, which wasn't installed.
- **0.13.1** (2026-11-22): "here" means her master (after the Mind tab showed why "come here and report" sent Skadi
  home): `go_to_place` then = `to_master`, "here" as a place (the spot where her master stands), and a context line on
  where her master is.
- **0.13.0** (2026-11-22): the Mind tab (roadmap step 9, the user's idea): Plan (her errands as an outline, with
  Details) and Trace (her AI's conversations: messages, requests, tool calls and results, words, reports, errands,
  failures, the whole of a request); errands remember the request and tool call they came from. Built from the
  sketch the user approved, with their choice of layout (one-line status, no console row on Mind).
- **0.12.1** (2026-11-21): after the first in-game test of 0.12.0 (waypoints all right): a tool call written out as
  text (DeepSeek's DSML markup; it happened when she tried to start the next errand of a plan while wording a report,
  which offers no tools) is never shown or kept, in chats and in report wordings, and old ones leave her history when
  she loads; her errand tools tell her to line up a plan's errands at once, and she goes straight on from one errand to
  the next waiting one instead of coming back first.
- **0.12.0** (2026-11-21): your Xaero's Minimap waypoints count as household places (single player; read-only and
  live; a marked place of the same name wins). The census gives a count for each kind of a client sound (before, a
  sound played 263 times showed "playing at start" when only one of them was). Fixed in passing: `place_forget` with a
  name that loosely matched another place could forget that one ("map gate" forgot "gate"; found by the new tests).
- **0.11.1** (2026-11-21): the sound census lists the sounds already playing when it starts and marks loops (the
  second census run missed the charging setup's hum, Power Grid's transformer: a loop started before the census).
- **0.11.0** (2026-11-21): her sight (roadmap step 8, layer 1) and the look-around on arrival (step 4, phase 2):
  `go_to_place` with `look_around`, and `look_around` where she is; what she reports is only what she sees.
- **0.10.2** (2026-11-21): `get_off` (the user asked for it): off a boat, a minecart, a horse or a seat when her master
  says so, not while it moves, not from high up or over lava; off her master's own vehicle she stays off.
- **0.10.1** (2026-11-21): after the first in-game test of 0.10.0 (looking in, fetching for you, a misnamed item asked
  right, all fine): she gets up from TLM's own seats by herself for an errand (she was reading in a chair and said she
  couldn't get off "a mount"); other vehicles still refuse the errand, now naming the vehicle.
- **0.10.0** (2026-11-21): roadmap step 4, phase 2 (part): containers at places (`fetch_items` to you, to keep or to
  another place; `put_away`; `look_in`; `place_contents`, from what she saw herself) and `come_here` (stay near you a
  while, or follow from now on).
- **0.9.3** (2026-11-21): the sound census (`/maidbrain census start|stop|status`), research for step 8 (her senses):
  server sounds, level events, game events and (single player) client-only sounds, counted with how near a maid they
  were, into a file in `logs`. Nothing else changed.
- **0.9.2** (2026-11-21): her diary request says her journal's event entries are the facts: where her own words in a
  conversation disagree with them, the entries win (her Day 1 diary had repeated 0.9.0's claimed bowl from her chat;
  that line was left as it is).
- **0.9.1** (2026-11-21): from the first in-game test (asked for a bowl and a gunpowder from afar, she brought only
  the gunpowder: the second hand-over had replaced the first, and her words claimed both): `give_item` takes several
  kinds in one call and says what's missing; a new errand waits its turn or joins the hand-over she's on, never
  replaces; `cancel_errand` stops one or all; worded reports stick to the event; her journal has errands in her own
  voice with her name for you.
- **0.9.0** (2026-11-21): errands and places (roadmap step 4, phase 1): the household's named places
  (`place_mark`, `place_list`, `place_forget`), errands on foot (`go_to_place` to stay or come straight back,
  `cancel_errand`) with a moving loaded area and reports, and her things (`inventory_list`, `give_item`, walking over
  when you're far). The errand in the screen's status block, a notice if TLM's classes ever stop fitting.
- **0.8.2** (2026-11-21): her master's name from MCA first (the account name without it), and her TLM Owner Name
  as what she calls you when it differs. 0.8.1 was never installed.
- **0.8.1** (2026-11-21): her master's pronouns from Minecraft Comes Alive, in her context line and her diary request
  (instead of "they").
- **0.8.0** (2026-11-21): her journal (roadmap step 7, phase 1): sensor entries, `journal_write`, `journal_search` and
  `journal_read`, her journal in every message, the end-of-day diary, the Journal tab.
- **0.7.1** (2026-11-20): two Create skills: working with Create (cranks, AFN channels and deliveries, staying
  safe around machines and wires) and the pack's Create add-ons. 0.7.0 was never installed.
- **0.7.0** (2026-11-20): the Hand Crank task, taken over from Maid Use Hand Crank 1.6.2 (MIT), with a description for
  the AI; Maid Brain's first mixins, on Create's crank. The start of roadmap step 6, Create support.
- **0.6.0** (2026-11-20): roadmap step 3, the skills: a guide to Spore's infection in the jar (`spore_infection`).
  The Spore context says whether the infection has begun in this world (from packfixes 1.29.0's infection gate).
- **0.5.0** (2026-11-20): roadmap step 3, first part: more for her AI to go on (*What her AI knows*): Maid Brain's line
  in every message (food, favorability, threats, latest report), Personality's traits and feelings, Ecliptic Seasons'
  season and local weather, and on request Spore's infection and Legendary Survival Overhaul's survival state. The
  Notices section below the screen, with a notice for Personality's `promptInject`.
- **0.4.1** (2026-11-20): a way into TLM's own AI chat screen (persona, AI settings, history), which TLM opens only
  with the Chat key: the console's **AI ✎** button and a small button in TLM's maid screen.
- **0.4.0** (2026-11-20): the rest of roadmap step 2: the shift-over report ("done"), and reports worded by the LLM in
  her voice (below the fixed line, in the toast; remembered in her AI history), each switchable.
- **0.3.0** (2026-11-20): maid reports (roadmap step 2): hurt below half and a quarter, hurt with nothing to eat, threats
  nearby, death and tombstone, favorability up; in her conversation, as toasts, in the notice line; kept in the world's
  save. Self-Talk's lines in the conversation. Food in the status. The status block has a fourth line. Tested in game
  the same day: works (the food count follows her inventory, Self-Talk lines show alongside their bubbles, the toasts
  look fine).
- **0.2.1** (2026-11-20): with no maid ticked, the header reads "To: nobody ticked" (the old hint ran past the screen's
  edge).
- **0.2.0** (2026-11-20): the maid console (roadmap step 1): status of the shown maid, task icons and health bars in
  the list, buttons for follow or stay home, sit or stand, item pickup, and pickers for task and schedule, acting on all
  ticked maids. Tested in game the same day: works.
- **0.1.1** (2026-11-20): the inventory button also on the creative screen's survival inventory tab (it shows only on
  that tab); the message box keeps room for the `_` cursor at the end of the text (it overlapped the box's right edge
  when the text filled the box).
- **0.1.0** (2026-11-20): the chat screen. Tested in game the same day: works, the buttons don't clash with the pack's.

## Ideas for later

From the first planning chat (2026-11-20), all open:

- More of what the name says: extended AI capabilities for maids and new ways for them to act in the world, where TLM
  doesn't support them yet.
- Links that tie chatting to things in the pack that have no single-player use yet, such as Create Interoperable's
  telephones or CC: Computer Energistics' radios, with online/offline status and a maid picking up the call, building
  on the always-on direct link of 0.1.

From the token analysis (2026-12-07, [her LLM requests](https://claude.ai/artifact/WDP7CucBHff4DMPKYcqT11)), left open:

- Routine and shift-end reports kept out of her chat history (they're in her journal): she would remember about a
  quarter further back of your talk, but not telling you each routine's result. Your call.
- A history start that stays put and moves in steps, so DeepSeek's cache can serve most of each request: worth it only
  if the Mind trace's usage lines show few tokens from the cache, and the cents matter.

## License

MIT: see `LICENSE` (as `neoforge.mods.toml` declares). The Hand Crank task is ported from Maid Use Hand Crank 1.6.2
by sch246, also MIT; its notice is kept in `src/main/resources/META-INF/licenses/MaidUseHandCrank-MIT.txt` and ships
in the jar.
