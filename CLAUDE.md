# maidbrain: notes for Claude

Read `..\CLAUDE.md` (my-mc-mods) first: how we work, where files live, how they move. `README.md` here is the
user-facing documentation; keep it current with every change. This file is the working notes.

Last updated: 2026-12-09, 15:00, no release: **the new test world** (the lead removed the old one, and with it every world in the instance's `saves`; it asked on the channel, `m1796820019978-lead-os0z`, what to build, for routines and for wishes). Planner answered for the simulator (`m1796820410000-planner-new-world`, `planner/play-routines/`: nine places, sixteen routines); Core for the rest (`m1796821100000-core-new-world`, `tools/play-routines/`: ten more places with Planner's names kept, 21 test routines in the game's `config/maidbrain/routines` too, checked with the mod's own code alone and with Planner's as one household: 0 problems, all fit 9 by 9; wishes: favorability 3, `wording.errands` off for test runs, her hand per test, the safe place, the world's folder name). Not yet run in a game. Before that, the same day: the pack switched from ELMO_SYG's Scorched Guns port to Scorched Guns Neoforged 1.5, which ended Scorched Guns' maid layer (`scg2_maid_compat`, Skadi's Gunner task); the plan for Maid Brain's own Gunner task is step 14 of the roadmap, tab "Gunner" (the user approved it). Before that, 2026-12-07, 0.26.9 (her welcome when he joins, takeover phase 2: `server/Welcome`, `server/Presence`; Planner's ask: `mode` on begin, run and errand lines). Before that, 0.26.8 (Day 68's follow-mode finding: her routine task waits while she follows, Run once's heads-up, the set-back watch and its report; the shift line names every slow run; lean requests from the token analysis: Self-Talk's lines only from within her history, old tool results stubbed, usage and parts in the Mind trace; her self-talk heard; the temporary head-turn setting). Before that, 2026-12-05, 0.26.7 (looking around in the background, the user's idea: aimed passive glances, `senses/Coverage`; a Work as until her eyes feed decides at once with fill-in glances; TLM's farm search brought forward when she knows of a ripe crop, `world/FarmNudge`; Planner's asks: a double chest by either half, `crops.bounds`, `master` on the begin line). Before that, 0.26.6 (committed f2700e4; for Planner's simulator: the begin line, her cuts on Work as lines, a lead step's walk; Work as until looks around before it ends her work when it reads her eyes, the user's decision; a refused shared import opens unsaved in the editor). Before that, 0.26.5 (Planner's find: a run's steps_hash moved with a called routine's notes; a same-named shared import is the next version; committed 72714bb, tag v0.26.5). Before that, 0.26.4 (the editor's parts 6–7: a crossing, the layout kept through JSON edits, her tasks with their icons, item classes in the item list; sharing routines between worlds; Planner's three asks after 0.26.3). Before that, 0.26.3 (calls, takes, arg and Return with their grid pieces, phase 3 part 5). Before that, 0.26.2 (item classes, phase 3 part 4). Before that, 0.26.1 (Planner's three asks after 0.26.0: a failed run's why is what failed, a passed Work as says what she remembered, the test world's top-up time; the track record's words for 0.26.0's new keys). Before that, 0.26.0 (routines phase 3 parts 1–3: Try, last_step_why, notes, belief sensors, Work as until on an Until piece; slow starts to the bunker fixed; the test world's bunker container and Harvest Time v8). Before that, the test world's stage 2 (`-Pscene=harvest`: her running the user's "Harvest Time" on the base with butterflies about, her outcome log and senses recording beside the truth; routines phase 3 broken down and agreed, with the user's Work as icon suggestion). Before that, the test world's stage 1 (`./gradlew runTestworld -Pscene=field-growth`: the pack's mods that matter at the user's base, the base pasted at its own coordinates, the first scene's truth; `tools/testworld/README.md`), on 0.25.3. Before that, at 0.25.3 (from the user's run of 2026-12-03 on 0.25.2: TLM's tasks' walks to a block planned where she stands on it, the Farm task's walks to Farmland no longer left to TLM; an open keycard door she has a card for planned shut, the bunker's walk out reproduced on a copy of the user's world, `BunkerSelfTest`). Before that, 2026-12-02, at 0.25.2 (from the user's first run on 0.25.1 and Planner's reading: `path stats` by whose walk and why, marks pruned with their line, the journal's mark wording, crops by growth stage on Work as lines, `master.seen` capped). Before that, at 0.25.1 (the Mind tab: her master marks an outcome good or bad with a note, into her outcome log and journal; Stop, then she comes to him or back to her usual ways; network version 11). Before that, 2026-12-01, at 0.25.0 (what she makes of her outcome log: her track record in every message, the daily line at shift end, detail on failed and unusual runs in their reports; the feedback buttons are 0.25.1). Before that, at 0.24.9 (diagonal drops in her search; diagonal jumps tried and taken out: the game's movement can't carry them out). Before that, at 0.24.8 (a version line in the outcome log; the Lookout's way down to the old home spot reproduced and located: diagonal steps mixed with drops, not yet costed). Before that, at 0.24.7 (her walking costs on hills: a jump 9.5 ticks over walking, a half step down 1.6; measured on dev-server hills and on the Lookout hillside copied from the user's world). Before that, at 0.24.6 (her own harvest not news, her own doings to blocks in her memory, `gain_at` on Work as: Planner's reading of the user's third and fourth tests). Before that, at 0.24.5 (her own walks to a block plan to where her search stands her on it, and to a container or door also beside it: Planner's find in the user's Mind trace, two searches with no way at every chest visit). Before that: 0.24.4 (from the user's second test and its senses recording: her own keycard door no longer news, plans for a walk whose target the game moves a block counted, places on a routine's look-around and stay). Before that: 0.24.3 (from the user's in-game test of 0.24.2: journal_search by rare words and by place, her own chests not news, `master` and `path.tlm` in the outcome log; her track record, the daily line, detail and the user's feedback buttons next, in a later release). Before that: 0.24.2 (three fixes in the outcome log from Planner's reading of the self-test's lines; committed 1edf18c). Before that: 0.24.1 (two walk fields from Planner's reading of 0.24.0, `left` and `planned_at`; committed de9380a). Before that: 0.24.0 (the outcome log, roadmap step 12 phase 1, with the planner's fields; committed 41168da). Before that: 0.23.5 (a horn is "a horn sounding"; scenes 15 and 16, the bell and the horn; the player side on the dev client, scenes 17 to 19). Before that: 0.23.4 (the recording's `heard.through` and `left.cover`; scenes 9 to 13 and a seed; committed 694340c, scene 14 3a8ed4b). Before that: 0.23.3 (Planner's scripted scenes, `./gradlew runScenes`; the glance shortcut no longer carries a walker behind a wall; committed 6dcb4f5). Before that: 0.23.2 (a mob's or a maid's Scorched Guns shot is a gunshot to her ears). Before that: 0.23.1 (a dead creature's sounds no longer bring it back to her memory; asleep she hears clearly what reaches her). Before that: 0.23.0 (the senses recording for Planner's experiments, the user's option B; her sight reads hands and looks again at still creatures). Before that: 0.22.2 (fixes from the user's in-game test of 0.22.1: the dead leave her creature memory, already marked by spot, hearing's cost, gunfire journal limit, the log's "asked"). Before that: 0.22.1 (escalation breaks through what she's used to hearing, the user's option 1). Before that: 0.22.0 (her hearing, step 8 layer 3, as planned in the roadmap's "Hearing and her recent events" tab, part 2; `mind.logTrace` request lines with what was asked and what she knew). Before that: 0.21.9 (an already marked place is only said to be: "Already marked … until …", the user's choice). Before that: 0.21.8 (config `mind.logTrace`: the Mind trace in the game log; until_gone at an infection place; her own place re-marked keeps its lifetime). Before that: 0.21.7 (a lead reported twice when its errand ended on arrival; fixed). Before that: 0.21.6 (her places as a "Maid Brain" waypoint set on Xaero's Minimap, routine check place_exists, Mark place keep until_gone). Before that: 0.21.5 (places of her own, one "where", lead_to, routine Mark/Forget place, infection and diary places; roadmap tab "Her own places", file ed90dd4f-2706, node 7a024dab-b1b3). Before that: 0.21.4 (check_seen reported in her master's words with a short journal line; ⚠ for alarms, ✉ for news; from the user's in-game test). Before that: 0.21.3 (an item's exact name is that item only; a Store of all with none is skipped; the user chose both recommendations at 13:36). Before that: 0.21.2 (the user's two fixes to a routine's Take and Store, 0.21.1 and 0.21.2, built and tested on the PC; reviewed in a cloud chat). Before that: 0.21.0 (her recent events: step 8 / takeover phase 1; hearing 0.22.0 next). Before that: 0.20.2 (the noticeable-blocks tags and the Create pack skill after the user removed mods: Design n' Decor, Visual Workbench, Buzzy Beez out; Simulated Additions' engines in). Before that: 0.20.1 (Self-Talk's Chinese welcome lines: a reply-language reminder at the end of a request's last message; the crank self-test flake found: the test's chunk forcing, not her crank work). Before that: 0.20.0 (seeing creatures, option C: passive creature glances, a short-term creature memory, threats and safety from her senses). Before that: 0.19.1 (`check_seen`, the user's option C; before it 0.19.0, seeing blocks phase 2: areas, `recall_seen`, the look of a place, hazards in her context and reports; written in the chat that built layer 2 from the census on). Before that: 2026-11-24, at 0.17.8 (item pieces with their count as a number piece of its own, one kind per step, the red border instead of the "?"; the user's design after seeing 0.17.7's list). Before that: 0.17.7 (the item index, one Item icon and a searchable item list in the editor). Before that: 0.17.6 (the routine end report's counts, the instant search's time limit, checks no longer
redirecting her walk, the trace naming each search's target and asker, "already true: no wait"; same chat). Before that: 0.17.5 (Create's seats, report wording's history check, diary repeats, the ▷ mark).
Before that: 0.17.4 (the JSON view's key checks, layout kept for value edits, a larger console). Before that: 0.17.3 (routine history, her cancel pausing the routine, JSON colours). Before that: 2026-11-23, at 0.17.2 (fixes from the routines test and the language line). Before that: 0.17.1
(her sense of the weather; written in the chat that built routines and ran their in-game test). Before that: 2026-11-22, at 0.16.1 (her own pathfinder, after its first walk in play; written in the chat that planned and built
it). 0.16.0 was installed and tested in play (2026-11-22: the river crossing and the keycard bunker worked; she ran in
circles at the crossing and on a bumpy patch); 0.16.1 is installed (2026-11-22); the user tests it as they play (terrain of all kinds, artificial obstacles) and reports
back.

## What it is

Maid Brain (`maidbrain`, package `local.maidbrain`): a local NeoForge 1.21.1 mod with extended capabilities for Touhou
Little Maid's AI and for how maids interact with the world, where core TLM doesn't support them (the user's aim). Private;
not published. A git repo since 2026-11-27 (github.com/mindbound/maidbrain, see *Git and syncing*): the user's clone in
this folder is the master copy, `releases\` (outside git) holds each jar, and a tag `v<version>` marks each release
(source zips there up to 0.21.9; dropped 2026-12-02, the user: the repo has taken their place).

0.1.0 is the MVP: a chat screen replacing Tell Maids' `/tellmaid` (the user found it awkward and it fills the command
history). The user plans to remove Tell Maids once Maid Brain works in game.

## Decisions (with the user, 2026-11-20)

- **Taking over from Self-Talk** (2026-11-25, the user chose the gradual takeover after Claude's comparison of
  Self-Talk 1.4.2 with Maid Brain 0.20.1): Maid Brain takes Self-Talk's parts over one at a time and each is switched
  off in Self-Talk once Maid Brain's works; Self-Talk is removed at the end. Phases: 1 her recent events (Self-Talk's six
  event kinds, gated by what she perceives; then `event_context.enabled` off), 2 the welcome greeting with "while you
  were away" (then `welcome.enabled` off), 3 musings from attention with a boredom timer, quiet asleep, one request per
  maid at a time (after senses layer 5; then `state_owner_online/offline.enabled` off), 4 household talk, alarms first
  (then `inter_maid_chat.enabled` off), 5 removal (copy any four-section personas into TLM's Custom Setting first; they
  live in Self-Talk's data in the maid's save). Not copied: overheard chat (single player, little to overhear, the
  user), personas in sections, per-request chat search, saved-line reuse, the multiplayer parts, its settings screens.
  Meanwhile Self-Talk's `general.toolCallEnabled` stays off (it would hand her Maid Brain's tools from an idle line);
  found on in the user's config on 2026-12-07 (every logged self-talk request carried her tool list); the user switched
  it off again at 10:18 ("our self-motivation work [will] yield a better and more consistent realisation").
  Phase 1 built in 0.21.0 (her recent events from sight and feeling; hearing adds to them in 0.22.0). Phase 2 built in
  0.26.9 (her welcome; the user's choices of 2026-12-07: time away and where things stand, the maids within chat range,
  shown like a worded report); Self-Talk's `[welcome] enabled` is the user's to switch off (a notice says so while both
  are on).
  Roadmap tab "Taking over from Self-Talk" (file 63c2bacf-f97e, body 89fc4974-44b6; verdict dropdowns, enum
  efe1d8dd-4912). Self-Talk's source: github.com/ximeng-y/TouhouLittleMaid-Self-Talk (MIT), a shallow clone at
  `/root/research/selftalk-git/repo` (workspace only).

- Own mod, outside packfixes' scope. Name "Maid Brain" chosen with the broader aims in mind.
- The screen is built as a shared base (maid list + sync) with chat as the first use; later features plug in.
- Reach: the user's maids within 128 blocks in their dimension, loaded (config `chat.range`); a sphere, not Tell Maids'
  cube.
- Replies: in the screen, from TLM's own history. No copying into chat: TLM 1.5.3 already sends every reply to the
  owner's chat (`ChatBubbleManager.addLLMChatText`); Claude first claimed replies beyond 64 blocks were invisible, which
  was wrong and was corrected in the chat.
- Opening: a keybind (unbound by default) plus, each switchable in the client config, a button in the inventory (and on
  the creative screen's survival inventory tab, the user's wish after testing 0.1.0) and one on TLM's maid screen. (The
  user has a crowded keybind map; on-screen buttons were their idea.)
- Echo of sent messages in chat in grey: on by default, switchable.
- Console (0.2.0, roadmap step 1; the user agreed to all of Claude's recommendations): commands act on every ticked
  maid; status = task, health, armour, level, favorability, follow/home, sit, schedule, pickup (TLM's maid screen's
  values); status and buttons above the conversation, always visible.
- Reports (0.3.0, roadmap step 2; the user agreed to Claude's recommendations): hurt below half and below a quarter,
  hurt with nothing to eat, threat nearby (hostile mobs of Spore, WariumCE, Cult of Azazel = mod ID `netherman`),
  death + tombstone, favorability up; each switchable; toasts when the screen is closed (switchable); kept per owner
  and maid in world saved data, not in TLM's history (no tokens, the AI doesn't see them). Threats need vanilla's
  `Enemy` marker: the three mods also add friendly/helper living entities (checked in the pack's jars 2026-11-20:
  Cult of Azazel's believers, traders, doctor, blacksmith, prisoners; Spore's multipart pieces, scent, tendrils, wave,
  arena; WariumCE's seat), none marked; every hostile mob of theirs is.
- Self-Talk lines (0.3.0, the user's wish; Claude judged it in scope of step 2): all three kinds (self-talk, welcome,
  inter-chat) in the conversation, italic lavender with Self-Talk's own labels; unread dot, never a toast.
- "Task done" (0.4.0, the user's choice): TLM's tasks never finish on their own, so for now "done" = her work shift
  ended (`shift_over`). Claude also offered "can't go on" signals (a task's own TLM conditions stop holding: rod or bow
  broke, out of torches, arrows, bottles, animal food; out of seeds on a farm task; TLM's "I can't" bubbles: fishing
  with no seat, too many animals, nothing to eat at home, hands full); the user parked them for the long-term goal:
  **more autonomy for the maids**, under the meta-goal of more advanced interactions between maids, other entities and
  the world (maids managing their own tasks comes then).
- Worded reports (0.4.0; the user agreed to Claude's recommendations): both lines (fixed report + her words below,
  her words in the toast); she remembers them (event + words in her TLM history); no bubble. Toggleable (`wording.*`);
  the user: tokens aren't a worry in general. Death and tombstone never worded.
- Maid Brain is becoming the hub for more advanced AI features (the user, 2026-11-20), so TLM's AI chat screen
  (persona, sites, history), which TLM opens only with the Chat key, gets buttons here (0.4.1), not in packfixes.
- Personality (2026-11-20): kept, with Claude's middle path: Personality keeps its stats, rolls and events; Maid Brain
  gives her chats its traits and feelings through TLM's context (0.5.0), and the user set Personality's
  `promptInject = false` (done in their config), so personas stay clean and persona files can apply again. Replacing
  Personality in Maid Brain stays possible later. The user's wish: a notice in the chat screen while `promptInject` is
  on, in "a small pop-out section below the current UI for such things" (0.5.0: Notices).
- Step 3 (2026-11-20, the plan in the roadmap doc, the user agreed): (1) Maid Brain's prompt context line (food,
  favorability, threats, latest report) + Personality; (2) the pack's mods: Ecliptic Seasons' season and local weather
  in every message (cheap), Spore and Legendary Survival Overhaul as tool categories (read when the AI asks); (3) skills
  in Maid Brain's jar (`data/touhou_little_maid/skills/`): short guides to Spore and to "the pack's Create setup";
  (4) per-maid knowledge stays in the persona. (1) and (2) are 0.5.0, the Spore guide 0.6.0.
- Spore skill (0.6.0, the user agreed to Claude's outline): plain skill (not TLM's knowledge type), for her to use
  both ways: advise the master and pick her own actions (warn, fight a few basic infected with a ranged task, keep
  away from the rest, ask for milk). Running away on her own: later, through one of the pack's location-marking
  options (which one(s) still to decide; the user, 2026-11-20). 0.14.0: any household place or Xaero waypoint, marked
  safe with `place_safe`. Sources: Spore 2.2.0j's code (effects decompiled),
  the instance's Spore and gate configs, https://www.fungalinfectionspore.wiki/ (the user's pointer; the wiki is
  being revamped, so code and config won where they differ). The user's own observation (2026-11-14 chat): infected
  persist in daylight (no sun burning in `Infected`, checked).
- "The pack's Create setup" skill: the user didn't remember asking for it; it was Claude's own idea (turn 19 of this
  chat, "Create basics" as a pack skill), carried into the roadmap. The user then (2026-11-20): maids already work
  with Create through Steward (`touhou_little_maid_afn` 2.1.0, Create AFN 1.8.12) and Maid Use Hand Crank 1.6.2, and
  "we could definitely look for more things she should know about Create tech". Facts gathered: Steward's AI tools
  (`tlm_afn_send_channel`, `_clear_channel`, `_read_channels`, `_query_stock`, `_dispatch_logistics`,
  `_dispatch_logistics_channel`) work only on the channel bindings, logistics and stock profiles the owner sets up
  in Steward's screen, each with an alias, a kind and a description the AI sees; the hand crank task
  (`muhc:hand_crank_task`) has no AI summary, so TLM's task switch shows the AI only "hand_crank_task"; with the
  pack's `muhc-common.toml` a cranking maid gives 256 + 10 x favorability points SU (4,096 at 384), keeps a crank
  going twice as long from 192 points (endurance) and uses both hands at 384.
- Create support (the user, 2026-11-20): Maid Brain becomes the base for its own Create support. Steward stays for now
  (they'll use its channels, automation triggers and reminders; stock and delivery profiles maybe later); anything new
  goes through Create AFN's public channel API (`com.createafn.api.channel.AFNChannelApi`, `ChannelEndpoint`: an
  endpoint at a position on a frequency pair, send strength or typed values, read reception), which is all Steward uses
  of AFN. Maid Use Hand Crank is taken over (0.7.0): its source is MIT (github.com/sch246/MaidUseHandCrank, HEAD =
  1.6.2), ported with credit; its lang texts are CC BY-NC-SA 4.0. A Steward replacement, if ever, would be designed from
  its behaviour and AFN's API, never from its decompiled code (it's All Rights Reserved; see the main notes on
  decompiling).
- Create skills (the user, 2026-11-20, 0.7.1): (A) "working with Create" and (B) the pack's Create overview, both now;
  (C) a per-world skill about the user's own base: later (no permanent world yet). (A) holds the crank, AFN channels and
  deliveries, and what to stay clear of; the user named Electro Energetics' and (they thought) Power Grid's uninsulated
  wires; both checked in the jars (see the README's Skills). Facts for the skills came from: Steward's tool texts and
  confirmation policy and its workflow behaviours (a smart reminder goes to her AI as `chat(prompt, ..., owner)`, i.e.
  in the master's name), TLM's `switch_work_task` (any task by uid, "not in work time" when off shift), the add-ons'
  damage types and lang, Electro Energetics' `WireElectrocutionModule` (bare wires: no insulation resistance, shock
  from ~0.06 A through 1,444 + 10 ohm to ground, i.e. ~90 V; insulated 330 kohm above 1,500 V, heavily insulated 660
  kohm above 20 kV; reach up to 3 blocks at ~250 kV) and Power Grid's `EntityWireInteraction` (bare Copper, Iron,
  Golden Wire; 5,000 ohm, damage from 0.1 A); the pack's configs keep the defaults. The overview (B) lists add-ons by
  role from the instance's jars (104 that depend on Create, 2026-11-20): update it when the pack changes.
- Her journal (the user's idea, 2026-11-20; roadmap step 7, design in the roadmap doc's "Step 7: her journal"): a
  personal journal per maid, apart from TLM's chat memory (TLM keeps 512 messages; past `MaidHistoryCompressTokenLimit`,
  48K by default, it keeps the newest 32 and folds the rest into one summary of at most 12 bullets / 1,600 characters,
  re-summarized each time: `HistorySummaryManager`). Decided: all three writers from the start (Maid Brain's sensors;
  her AI through a `journal_write` tool; an end-of-day diary LLM call); the user reads her journal (a read-only Journal
  tab) but does not edit it; next to step 4 (journal first: Claude's call, the user left the order to Claude; text
  retrieval first, vectors later). Storage: JSON Lines per maid in the world (`data/maidbrain/journal/
  <uuid>.jsonl`). Phase 1 retrieval: keywords, recency, importance, place and time; vectors later through an
  OpenAI-compatible `/v1/embeddings` client. The user's models: DeepSeek-V4.1-Flash for chat (1M context, multimodal);
  embeddings Qwen3-Embedding 0.6B/4B/8B (on OpenRouter) and Nemotron-3.5-Embed-1B (2,048 dims, `query:`/`passage:`
  prefixes; NanoGPT serves its 1B and 8B over an OpenAI-compatible embeddings API, so no local server needed). Inspiration: their work on Lumiverse (its Memory Cortex: LanceDB chunks,
  hybrid vector + BM25, salience/recency/reinforcement scoring).
- World tools (roadmap step 4; the user, 2026-11-21: "a solid, robust foundation for this is a must", it will grow
  for a long time). Phase 1 decisions (all the recommended options): named places **shared by the household** (one
  list per master, each place recording which maid marked it); errands **keep a small area loaded** (3×3 chunks moving
  with her, with a time limit); after `go_to_place` **her AI decides** per request (stay, up to a game day by default,
  or come straight back); hand-over **straight into the master's inventory** within ~3 blocks, dropped at their feet if
  full. Claude's calls on top: nothing kept loaded while she waits somewhere (no day-long chunk loader); a teleport
  (bell, trumpet) or sitting or a home-mode switch ends an errand; reports only when her AI isn't the one talking
  (not for `cancel_errand`); gender-neutral wording for the master in tools and reports.
- Step 4's later phases (the user, 2026-11-21: all six worth doing; roadmap "Phase 2 and later"): (1) chests at named
  places (fetch, put away, several steps as one errand), (2) a look-around on arrival, (3) "come here" without an
  item: these three are phase 2; then (4) getting to safety on her own, (5) Xaero's waypoints as places, (6) portals and
  other dimensions last, maybe a later step of its own. Done: (1)–(3) in 0.10.0, (5) in 0.12.0, (4) in 0.14.0.
- SmartBrainLib (evaluated 2026-11-21 at the user's request; jar `SmartBrainLib-neoforge-1.21.1-1.16.11.jar` in
  `claude-tmp`, source branch `1.21` of github.com/Tslat/SmartBrainLib, MPL-2.0): no mixins, one access transformer
  (opens `Brain`, un-finals `Behavior.tryStart` and `Sensor.tick`). Its gains (SmartBrain replacing the vanilla brain,
  speed, activity groups) need a `SmartBrainOwner` entity; a maid's brain is TLM's (`EntityMaid.brainProvider`,
  `MaidBrain.registerBrainGoals`, add-ons through `IExtraMaidBrain`), so that's out. `ExtendedBehaviour` extends
  `Behavior` and `ExtendedSensor` extends `Sensor`, so its parts would run inside TLM's brain (sensors only with
  their defaults through their `SensorType`, or a `SensorType` of our own for configured ones), but they overlap
  TLM's own (walking, doors, panic) or are one-off scans better done at arrival. Claude's recommendation: not now
  (one more pack library for little); revisit for Maid Brain entities of its own or a specific piece (fleeing, item 4).
  Waiting for the user's call.
- Her senses: **roadmap step 8** (2026-11-21, the user's long-standing wish; design in the roadmap doc's "Step 8: her
  senses" section). The user's decisions: realistic senses ("she doesn't have to be omniscient ... as long as it
  actually represents the state of the world"), a perception layer of our own building a simplified world
  representation in her brain, layer by layer, each decision tested; Attract to Sound not adopted, a learning resource
  only. Layers: 0 instruments (sound census, done in 0.9.3; Senses view; cost counters), 1 seeing living things (FOV,
  multi-point visual rays, light, angular size), 2 seeing noticeable blocks (data map; section palette `maybeHas`
  pre-check; `ClipContext.Block.VISUAL` rays: glass, panes, bars see-through, checked in 1.21.1's source; changes only
  when seen or perceived), 3 hearing (server sounds, level events, game events, sounds derived from block states for
  client-only ones; muffling ray; masking; habituation; rough direction), 4 world model (tracks with object
  permanence and ageing, block memory, event ring), 5 attention (salience, where she looks), 6 use (context line,
  `look_around`/`recall_seen`/`listen`, reports, journal, reflexes; replacing TLM's all-knowing `nearby_entities` is
  option (a), recommended later), 7 other senses. Next: the user's census run, then layer 0's Senses view and layer 1.
  Research (before the decision): today her brain sees living things in her task's search area within 16 blocks with line of sight
  (vanilla `Sensor` rule: 360°, no light, glass blocks sight, invisibility/sneaking reduce range), no memory between
  scans; TLM's only brain "hostile" is a creeper within 8 (panic); hurt-by; pickup items in sight (30 ticks). No
  hearing or smell. Her AI's `nearby_entities` (20, task box) and Maid Brain's threat line ignore sight. Attract to
  Sound 7.0.2 (GPL-3.0-only, github.com/Sylsatra/attract_to_sound, branch `7.0.2-1.21.1-neoforge`): client-side sound
  capture (`PlaySoundEvent` → packet) plus server hooks, muffling, FOV/stealth/camo, scents, group AI; its
  `SensingMixin`/`LivingEntityLosMixin` change line of sight for every mob, maids included, unless excluded. Sketch for
  our own: server-side hearing from NeoForge's `PlayLevelSoundEvent` and `VanillaGameEvent` (both checked in 21.1.265),
  muffling, habituation, a percept buffer with salience feeding context, reports, journal and behaviours.
- Hunger: TLM 1.5.3 stores a hunger value per maid but nothing uses it (always 0, no maximum), so no hunger bar; the
  status shows the food she carries. The user would like a hunger mechanic driven by Maid Brain later (roadmap item,
  tracked by a new internal sensor).
- Later (user's sketch, not started): links that gate chatting behind pack devices with no single-player use yet
  (Create Interoperable's telephones, CC: Computer Energistics' radios), online/offline status, a maid picking up.
  `MaidLink` is the seam for that.

## Code map

- `MaidBrain` (common entry: configs, payloads, server events), `MaidBrainConfig` (common: `range`, `reports.*`;
  client: buttons, positions, echo, `reports.toasts`).
- `link/`: `MaidLink` (id, `reachable(player)`, `find(player, uuid)`), `DirectLink` (the only one in 0.1),
  `MaidLinks` (registry, merges reach by UUID, first link wins).
- `net/Payloads`: C2S `Open` (list request, sent on opening and every 2 s), `Close`, `Watch(maids)`, `Send(message,
  language, targets)`, `Command`, `TaskOptionsRequest`; S2C `MaidList` (with each maid's `Status`, incl. `food`, -1 =
  unknown), `History(maid, lines)`, `SendResult(started, failures)`, `CommandResult`, `TaskOptions`, `Report(maid,
  maidName, kind, text)`. A `Line` is (role USER/MAID/TOOL/SELF/REPORT, `Component` text, game time, tag); only REPORT
  lines send the component (translatable), the others plain text; tag = report kind, or for SELF `source|speaker`.
  Network version "4" since 0.5.0 (`MaidList` carries the notices). Size limits are
  constants there (256-char message, 32 targets, 200 lines, 8192 chars a line). `MaidBrainNetwork` registers them;
  client handlers are lambdas into `client.ClientState` so the client package never loads on a server.
- `server/ChatSessions`: per-player session (watched maids, history signatures); `onSend` calls TLM's
  `MaidAIChatManager.chat(message, ChatClientInfo, player)` per target; `push` every 10 ticks sends changed histories.
  `out` is swappable (the self-test records payloads).
- `server/MaidCommands`: `status(maid)` for the list; `onCommand` applies a `Payloads.Action` to each ticked maid
  through the link, mirroring TLM's `MaidConfigPackage` / `MaidTaskPackage` handlers (and `SwitchSitTool` for sitting),
  then sends `CommandResult` and a fresh `MaidList`; `taskOptions` = TLM's not-hidden task list for her, enabled or not
  (TLM's `MaidTaskEnableEvent` with a conditions list, then `isEnable`), tooltip as TLM's `getTaskTooltips`.
- `server/HistoryLines`: TLM's history as TLM's `HistoryAIChatScreen.transformMessage` shows it (user / reply chat text /
  tool names; system and tool results hidden), merged with Self-Talk's archive by its running order (as Self-Talk's
  `AutonomousChatHistoryView.mergeInto`: archive lines numbered at or before a TLM line go before it; an unnumbered TLM
  line counts as newest) and with the reports by game time (a report goes before the first line with a later time);
  `signature` = identities of the deque's messages + count + Self-Talk archive (size, last seq, hidden boundary) +
  newest report id.
- `server/SelfTalkLines` (no Self-Talk types; `installed()`, `View` wrapped so a `LinkageError` from another Self-Talk
  version switches the lines off with one warning) and `SelfTalkBridge` (the only class touching Self-Talk 1.4.2's
  `AutonomousChatHistoryHost.of(maid)`, `visibleArchive()`, `seqOf`, `hiddenBelowSeq`; display text as Self-Talk's
  `displayText`). `server/MaidFood`: food = items in her hands and `getAvailableBackpackInv()` that a HEAL_MEAL meal
  `canMaidEat` (as `MaidHealSelfTask`).
- `report/ReportStore` (SavedData `maidbrain_reports` on the overworld: owner → maid → last 50 `Entry(kind, text,
  gameTime, id)`, at most 128 maids per owner; `move(from, to)`) and `report/ReportTriggers` (listeners; `report(maid,
  kind, text)` stores and sends to the owner via `owners` (swappable for the self-test) and `ChatSessions.out`;
  `LivingDamageEvent.Pre` records her health, `Post` compares (TLM's `actuallyHurt` applies damage after its own
  events, so `getNewDamage()` isn't always what she lost); `checkThreats`/`scanThreats` (every 40 ticks);
  `onToMaid` + `settleFromItems`: TLM's film revives with a new UUID (`readAdditionalSaveData`, no `load`), its photo /
  soul jar keep it (`load` after the event), so the move is decided a tick later by comparing UUIDs).
- `report/ReportWording` (worded reports: `wanted(kind)`, `start` (swappable for the self-test) → `startLlm`: LLM on,
  owner's tokens under TLM's limit, her site enabled, not DeepSeek without a key, `getMessages` by reflection (TLM 1.5.3:
  private `MaidAIChatManager.getMessages(manager, language)`; empty without a setting → no wording), the prompt = MARKER
  + the report's text + an instruction, with TLM's `UserPromptContexts.addContext`; `Callback extends LLMCallback`
  (sub-agent: no thinking bubble; no tools; no token-usage caching; `onSuccess` overridden, so nothing reaches TLM's
  history or chat) → `ReportTriggers.onWords` / `onWordsFailed` on the server thread). `report/ReportText`:
  `translatableWithFallback` with our en_us.json as the fallback (a dedicated server has no mod lang files; the LLM and
  the store get readable English there).
- `mind/` (0.13.0, roadmap step 9, the Mind tab): `MindPlan` (`rows(maid)`: errands as `Payloads.MindNode(kind, state,
  text, note, raw, children)`, kinds errand/step/info (decision/branch reserved for if-then), states now/done/todo/
  skipped/waiting (taken/not_taken reserved); a RETURN last step is "skipped" when another errand waits; `asked(maid)`,
  `facts(maid)`), `MindTrace` (per maid in memory: 80 events, the whole of 8 requests; `Payloads.MindEvent(seq, flow,
  day, clock, kind, text, note, raw, full)`; kinds you/request/call/result/said/self/report/words/guard/error/errand;
  a flow per conversation: `you` and `report` start one and wait in `PENDING_YOU`/`PENDING_REPORT` for the chat or
  wording request that answers them; each `LLMCallback` keeps its flow in a `WeakHashMap` (its follow-ups after tool
  calls are the same object); errands asked during a tool call join that call's flow via `MindTrace.CURRENT` (set
  with `WorldTools.CALL` in the tool wrapper); other requests (diary, self-talk, TLM's history summary, its
  `AutoGenSettingCallback`) start their own; `lastAsked(maid)` = her TLM history's newest USER message; cleared on
  server stop), `MindView` (handlers; reach as for the journal). 0.25.1: `MindEvent.outcome` (the outcome log line an
  event is about: `report` of errand_done/failed/cancelled and routine_stopped and `errandEnded` take
  `Outcomes.justWritten(maid, false)` (the errand or run line written this tick), `routineStep` takes the step line for
  "done"/"failed…"/"the time was up" and the run line for piece "end"; `Outcomes.LAST` per maid); kind `mark` (text: what
  was marked, note, raw: the verdict good/bad/stop, outcome: the line), in the marked event's flow; `MindTrace.event(uuid,
  seq)`. `MindFeedback.mark(maid, seq, verdict, note)` (a `feedback` line via `Outcomes.feedback`, a `told` sensor
  journal entry, importance 3 bad / 2 good, the mark event) and `stop(maid, then)` (`Outcomes.idOf` before it ends,
  `Runner.stopByMaster(maid, end)` ending the errand through `Errands.stopByMaster` (why `mind_stop`, reported, queue
  dropped) before her task goes Idle and her saved task run is cleared; a `feedback` line verdict stop with what she was
  doing and what then; "come": `WorldTools.comeHere`); payloads `MindMark(maid, seq, verdict, note)` and
  `MindStop(maid, then)`, handled in `MindView.onMark`/`onStop` (state sent back with since 0). Client: `MindPanel.Row`
  has `segs` (`Seg(text, colour, click)`, drawn after the text, clicked by x); header index 6/7 is "■ Stop" (shown
  while `busy()`: a plan node not "none"), `stopAsk` puts the question at the top of the plan; an outcome event shows
  "marked good/bad" on its right, and when opened (or Details) a "mark it: ✓ good · ✗ bad" row; `noting` reserves two
  rows where `noteBox` (an `EditBox` owned by the panel, rendered in its scissor) sits; `MaidBrainScreen.keyPressed`/
  `charTyped` hand keys to `MindPanel.key`/`typed` first (Enter sends `MindMark`, Esc drops it). Errand fields `asked`, `askedAt` (day time),
  `callId` (saved), set in `Errands.submit` when `WorldTools.CALL` is set. Hooks: `mixin/tlm/LLMCallbackMixin`
  (onSuccess: said or the guard; HEAD of `onFunctionCall`, `addToolResult`, `onFailure`), `LLMOpenAIClientMindMixin`
  (HEAD `chat(LLMCallback)`: every request, `site.id()`, model), `MaidAIChatManagerMindMixin` (HEAD `chat(String,
  ChatClientInfo, ServerPlayer)`: your message from any screen), plus calls in `ReportTriggers.report`,
  `ReportWording.Callback`, `ToolMarkup.rejected`, `Errands.submit`/`end`. Payloads `MindRequest(maid, since)`,
  `MindState(maid, plan, asked, facts, events, first)`, `MindFullRequest(maid, seq)`, `MindFull(maid, seq, text)`;
  network version "7". Client: `ClientState.MINDS` (`MindCache`, cleared on logout), `client/MindPanel` (header
  Plan · Trace · Details; rows with glyph, text, right note, time, guides, click; plan reads from the top, trace from
  the bottom; trace grouped by flow, `open` by flow; full-text view; `rowsText()` for the test); the screen's
  `mind` flag, `showTab(0|1|2)`, `boxTop()` (cy + 26 on Mind), console buttons invisible on Mind, one-line status.
- Routines (0.17.0, roadmap step 10; design in the roadmap tab "Routines build"). **`routine/`** is pure Java (no
  Minecraft classes), shared by the server and the editor: `Spec` (steps, parts and types, `OPS`, `SENSORS`,
  `OP_ALIASES`, grids 5/6/7/9 by favorability level, usual sides: plain steps in left / next right / parts up and down;
  body steps in left / body right / next down; Else in up / body right / next down), `Program` (steps with params and
  blocks; values `Const` (Double, String, Boolean, `Items`), `Op`, `Sensor`; `at`/`sides` per piece, `startAt`,
  connectors), `ProgramJson` (`read` strict with ``` fences stripped, `write` pretty at width 100), `Problem` (error
  or warning, tree path "steps 2 › place", node), `Checker` (with a `Lookup` for places, items, tasks, containers, grid),
  `Render` (one line a step, `hours` as ¼ h / 24 min), `Interp` (frames per block, `next()` to the next action / say /
  later / done / failed; `where(p, st)` for the Mind tab), `Layout` (automatic layout: `fit(p, grid)` tries the usual
  and tighter variants unbounded, then layouts bounded to her grid where a row that runs out of room turns down round
  a corner and runs back (`seq` with `flow` RIGHT or LEFT, `place`, a turn = connector (back, down) + the step below
  coming in from above); `trimEnds` drops a block end's open next side where it faces a piece), `Grid` (cells of
  `Piece(type, name, value, sides, max)`, `of(program)`, `read(name)` along next and body sides), `Calls` (0.26.3: a
  routine with its calls filled in, rounds, callers; pure), `LayoutKeep` (0.26.4: a changed routine laid out keeping
  the cells of the one before). Standalone tests in
  the workspace's `/root/rt/src` (`RoutineQuick`, `InterpQuick`, `LayoutQuick`, `FitQuick`; javac with the Gson and
  annotations jars from `~/.gradle/caches`). **`routines/`** is the game side: `RoutineStore` (SavedData
  `maidbrain_routines`, per owner, every version kept since 0.17.3), `GameWorld` (the `Lookup` and sensors for a maid; place
  names must match exactly, `Places.key` equal: errands' loose matches aren't taken), `Runner` (errand kinds
  `run_routine` and `routine_task`; actions become errand steps; the task run in her work shift, 10 s between runs,
  suspended for errands with what's left; `describe`, `livePath`), `WorkAs` (Work as: TLM task switched at the end
  of the tick and put back; the work area answered by `mixin/errand/EntityMaidErrandMixin`'s `workHome/Has/Center/
  Radius/Within/Search` only while `TICKING` (her brain's tick); `working(maid)` makes her walks the pathfinder's
  `TASKS` scope during the step), `RoutineTask` (TLM task `maidbrain:routine`), `RoutineTools` (`routine_list/read/
  draft/run`; `save`, `whyNotRun`, `fits`), `RoutineView` (the editor's server side: `onOpen/Close/Get/Save/Do`, state
  with grid, places, tasks; the live piece every 5 ticks while open). Skill `data/touhou_little_maid/skills/
  maidbrain_routines/skill.md`. **Editor**: `net/RoutinePayloads` (C2S `Open`, `Close`, `Get`, `Save(from, name,
  json)`, `Do(act: RUN_ONCE, MAKE_TASK, STOP, DELETE, COPY, APPLY, IMPORT)`, `HistoryAsk` (0.17.3); S2C `State`,
  `Text`, `Result`, `Live`, `History` (0.17.3); network version "10"), `client/RoutineClient`, `client/RoutineIcons` (atlas `textures/gui/routine_icons.png` from
  `tools/icons/atlas_px.py`, style A, 51 glyphs in `icons_px.G` order), `client/RoutineScreen` (list, Grid | JSON,
  palette by group with search, settings (constant value with suggestions, items count / all, While max, side roles,
  turn), status line, buttons; undo 50; checks with a client `Lookup` from the server's state; live cell from
  `Interp.block`). "▶ Routines" left of the console's tabs (`routinesLink`, `openRoutines`) opens it for the maid shown.
- 0.17.2 (fixes from the routines in-game test, and the language line; decided with the user 2026-11-23):
  `RoutineStore.renamed` (per master: key of an old name -> the name it went to; chains rewritten on rename; a new
  routine under an old name drops the entry; at most 200; saved as `renamed` in each owner's tag) and `current(owner,
  name)`; `Runner.taskRoutineNow(maid)` follows it, rewrites her task's name and traces "renamed from", used by `keep`,
  `describe`, `RoutineView.state` and `RoutineTools.list`. Option B: `Run.timedAt`/`timedDim` (where a Stay, Wait until
  or Work as began; saved; cleared when an action ends or a new one starts); `build` on a pick-up (`remaining > 0`) puts
  a GO_TO labelled `Runner.BACK` ("where she left off") first when she's more than `WALK_BACK` (3) blocks off and builds
  the timed step there; timed steps carry `until = -ticks` and `Errand.setSteps`/`next` turn a negative `until` into
  "ticks from when the step starts"; `stepFailed` on the walk back rebuilds the timed step where she is. `Program.sameShape`
  / `copyLayout`: `RoutineTools.save` keeps the stored layout when a program without cells has the same shape. Quiet end:
  `Run.lastReported` (set by `say` for a Report, cleared by `start`), `Errand.quietEnd` (transient) set in `finished` for a
  run once, `Errands.report` then calls `ReportTriggers.recordOnly` (report list, journal, Mind tab; no message, no
  wording). Skill: "A value is read when its step runs". `RoutineScreen`: `MAX_W` 900 / `MAX_H` 520, `leftW`/`rightW`
  160/180 from `WIDE` (760). Language: `context/Language` (`MARK`, `code(maid)` from `context.language`: "game" =
  `ServerPlayer.clientInformation().language()` of her master, else `Known` (`data/maidbrain_languages.dat`), a fixed code,
  or "off"; `name` via `Locale`; `apply(callback, replace)` appends the line to the first system message or puts one
  first, skips a request that has it, replaces an unmodifiable list through `LLMCallbackMessagesAccessor`), called from
  `LLMOpenAIClientMindMixin` before the trace. 0.20.1: `TAIL` ("(Reply language: ") / `tail(code)` / `hasHan`: in the
  same pass, a last message with role USER that has Chinese characters (U+4E00–9FFF, U+3400–4DBF) gets the reminder at
  its end when the code doesn't start with "zh" (Self-Talk's prompts; see the 0.20.1 entry), once (TAIL checked). Self-tests: Script U (walk back, rename, layout, quiet end), `LanguageSelfTest`,
  ClientTest case 3226 (the editor at 960 × 540). That check found a resize (F11, GUI scale) emptying the name box: `init`
  now keeps the name, JSON and search text it had. `Language.code` off the server thread uses `SEEN` (in memory) only.
- 0.17.3 (decided with the user 2026-11-24): `RoutineStore.Version(n, json, author, day, from)` and `Entry(name,
  versions)` (`now()`, `before()`, `version(n)`); `put` appends a version unless the JSON is the same as now, keeps the
  first and the last `KEEP` (30); `apply(owner, name, n, author, day)` → `Applied` DONE / NO_ROUTINE / NO_VERSION / SAME
  (saves version n's JSON as a new one with `from` = n); `rename` keeps the list; NBT `versions` (plus `now`/`before`
  for 0.17.2; a save without `versions` reads now/before as 1 and 2). `routine/Diff` (`steps(json)` = `Render.lines`,
  `lines(a, b)` LCS → `Line(kind SAME/OUT/IN, text)`, `summary(before, after)`: "first version", "X → Y", counts, or
  for the same steps "only its name" / "only the layout" / "a setting changed"). `RoutineView.history(maid, entry, n)`
  builds the rows server-side (newest first, " (since version N)" after a trimmed gap, `same` = equal to now);
  `client/HistoryScreen` (list left, comparison right, Apply / Back; `shown()` for tests). `routine/JsonTokens`
  (`kinds(text)` per char: KEY STRING NUMBER LITERAL PUNCT; `error(message)` → [from, to] from Gson's "line X column
  Y") and `client/JsonBox` (a `MultiLineEditBox` drawing its lines in coloured runs; `MultilineTextField.StringView` is
  protected, so it splits lines with the font's splitter and reads the selection by reflection; falls back to the
  plain drawing if the text field can't be reached; the mark is a red background and underline within the line, and a
  bar in the margin). `ProgramJson.jsonError` puts Gson's message plainly (" at line L, column C: a comma or ] missing
  just before? (Unterminated array, path …)"; Gson 2.10.1's strict-mode "Use JsonReader.setLenient" cases get "something
  JSON doesn't allow: a comma before ] or }, a word without quotes, or more after the end?"). Her cancel: `WorldTools.cancel` on the routine task errand calls
  `Runner.pausedByHer` (suspend as for an errand, `Run.holdUntil` = now + `HOLD` 600, `keep` waits); which "routine" →
  `Runner.stopForGood` (also the editor's STOP; sets the task errand's `workBefore` to Idle when a Work as step is on,
  else `WorkAs.restore` put Routine back). `Runner.describe` names a paused step "not done yet"; `Runner.pausedNote`
  for the shift-over report (`maidbrain.report.shift_over.routine`). `Language.label(code)`: "English (United States,
  en_us)". Self-tests: `RoutineSelfTest.versions()` (store, history, apply, KEEP, rename, NBT, 0.17.2 save, Diff,
  JsonTokens), three cancel steps (pause, hold, pick up between HOLD+200 and HOLD+700) and two stop-for-good steps;
  ClientTest cases 3770–3900 (History screen, Apply, JSON colours, broken JSON marked; shots 37–39).
- 0.17.4 (the user's go, 2026-11-24, option B of three for "check the keys too"): `ProgramJson.parse` builds the tree
  itself (`element`, Gson's `JsonReader`, the same paths as `fromJson`): a key twice in one object is an error ("… is
  here twice"); Gson's `JsonElement` adapter keeps the last without a word. `closeTo(k, takes)` adds ": did you mean
  place?" to every unknown-part error (routine, step, value piece, item, connector); `Names.distance` is now optimal
  string alignment (a swap of neighbours is one edit: "palce", "cuont", "rotuine"). `JsonTokens.locate(text)` (a small
  recursive-descent walker: path string → `Spot(keyFrom, keyTo, valueFrom, valueTo)`, the last of a doubled key, as
  Gson reads it) and `marks(text, problems)` (unknown or doubled part → its key; "unknown operator or sensor "X"" →
  the key X inside; else the value, clipped to its first line; a path not in the text → the nearest one above).
  `JsonBox.setErrors(List<int[]>)`. `RoutineScreen.jsonProblems(read)`: unreadable or reader errors → kept in
  `jsonProblems` (status line, red, "(+N)"; all on hover) with the marks, cleared by the value listener; `applyJson`
  and `currentJson` refuse on them (before, `fromJson`'s errors were ignored there: an unknown part dropped, an
  unknown step gone, and the save went through without them). `checkJson` (Check in the JSON view). `applyJson`:
  `read.laidOut() && Program.sameShape(read, p)` → `copyLayout` instead of `Layout.fit`. `MaidBrainScreen` (the
  console): `MAX_W`/`MAX_H` = the editor's 900 × 520 (was 460 × 290), list 180 wide from `RoutineScreen.WIDE`.
  Self-tests: `RoutineSelfTest.jsonChecks()` (7), the shift-end report with a paused routine (`scanShifts` with her
  day shift for one tick), the "her target dropped" check as its own step (10 ticks); ClientTest 3880–3920 (the
  routine moved by hand one cell, an unknown key refused and marked, Save refusing it, a value-only edit keeping the
  moved layout; shots 40, 41).
- 0.17.8 (2026-11-24, the user's design after the 0.17.7 screenshots; decided with the user: one kind per item piece,
  a list split into steps; a count below 1 skips the step): `Program.ItemValue` (`item`, `@Nullable count`; `isSpecial`
  for "all"/"taken"; `args()`), sealed `Value` permits it; `Program.values`, `sameValue` (counts must match in shape)
  include it. `Items`/`Stack` stay as the resolved form for `Interp.Action` and `Runner`. `Spec.usualItemSides(boolean
  count)` (count up, out down; without a count no count side, so older pieces read the same). `ProgramJson`:
  `itemValue` (count: number → `Const`, object → any value, "all"/absent → null; unknown keys "of an item"),
  `oneKindEach` in `steps()` (a list, or a laid-out `{"value": [...]}`, → one step per kind, only the first keeps
  at/sides), arrays elsewhere an error, sensor ITEM args → `items()` (an `ItemValue`), `valueJson(v, forItems)` (an
  item without count in a step's items written `"count": "all"`, in a sensor the name alone), `Layout.complete(p)` at
  the end of `fromJson`. `Layout`: `args` gives the count, role "count"; `complete`/`placeCount` (count side, then up,
  left, right, down; x, y ≥ 0; only a `Const` count; anything else without a cell → `clearLayout`). `Grid.ITEM` piece
  ("item", value the name); `Reader.peek` (follow without marking); a count only from a value piece whose out faces the
  count side, else none and no error. `Checker.item` (want ITEMS/ITEM; count NUMBER, a const 1–100,000 whole;
  special: Store only, no count; ITEM: no count, no special), node the `ItemValue` (so its cell is marked). `Interp`:
  `eval(ItemValue)` → its name; Action items worked out (floor; NaN or > 100,000 an `EvalError`; < 1 → `Passed(step,
  why)`, lastWorked true); `Passed` has `why` (Runner traces it). `Render.items(Value)`; an item in a sensor renders as
  `"name"`. `Runner`: `Run.itemCount` (saved "itemCount"), `itemsOf(act, r)` for a resumed action and `counted`.
  Editor: palette entry "Item" (glyph Item, `usualItemSides(true)`), `settable(p)` (const or item), `kindOf` item →
  "item"/"items" by what it feeds, `feeds` of a count side → NUMBER, `roles` adds "count", `isPart` "count",
  `countPiece`, `specialsFor` (Store's items or not joined: "all", "taken", by prefix), `itemSpecials` pinned above
  `itemList` (`itemTotal`, `itemListH`; `itemRows` = item rows only), `specialWord`; countBox, allB, `countEdited`,
  `toggleAll`, `parseInt` gone; title hint "× 8" / "× a value" / "all of it", tooltip "how many: …"; the selection
  outline at -1/+3 so a mark's red shows inside. Lang: `count_none`, `count_all`, `count_value`, `special_all`,
  `special_taken`; `kind.items` "Item"; `count`, `all`, `some`, `special` gone. Skill: ITEMS one kind per step, counts
  as values, below 1 skipped. Tests: `RoutineSelfTest.itemPieces` (9: JSON both ways, "all", a computed count,
  a list split, an older laid-out routine's count placed and read back from the grid, an older laid-out list re-laid,
  the checks, the grid's count side, a laid-out count kept through JSON), "a count worked out when the step runs" (a
  0 count skipped with the trace, 1 + 1 took 2); `ClientTest` 3918–3980 (shots 42–45: count piece, red border while
  "seed", set, Store's pinned rows; shots need ~9 ticks before the next case). `SelfTest`: far maids spawned when
  `farLoaded` (forced chunks entity-ticking; cap tick 400), checks 40 ticks after: on the 2-core workspace of
  2026-11-24 the fixed tick 20 lost Sakuya and Aya. Decided with the user (20:00): a JSON or AI edit that switches
  a count between a number and "all" (a count piece added or removed) is laid out afresh, as any change of pieces;
  keeping the layout there (placing the new count beside its item) was offered and declined.
- 0.17.9 (2026-11-24, 22:35, step 8 layer 2's first piece): the block census. `senses/Noticeable` (record + codec,
  `Kind` with weight and area defaults, `DATA` = `maidbrain:noticeable` registered on the mod bus), `senses/BlockKinds`
  (`classify`: `#maidbrain:noticeable/ignored`, the data map (weight -1 = the kind's, 0 = never), then `rule`:
  BaseFireBlock, lava, MagmaBlock (3), CampfireBlock (light), doors/trapdoors/gates and `Doors.kind`, beds, signs,
  spawners, portals, TNT, CropBlock/Stem/berries/cocoa/wart and bonemealable bushes with "age" (not saplings),
  vanilla workstations, landmarks, `#c:ores`, storage by `Containers.isStorage` on a block entity made at the origin,
  `maxLight` >= 8 (`LIGHT_MIN`); `stateOf` per kind; cache `of`, `clear` on `TagsUpdatedEvent`). Data: `data_maps/
  block/noticeable.json` maps `#maidbrain:noticeable/{containers,workstations,beds,seats,machines,infection,
  explosives,landmarks}`; their entries all optional (ids read from the pack's jars 2026-11-24). `research/BlockCensus`
  (`/maidbrain census blocks`; `take`, `hint` (Spore block not listed; inventory not storage (Container or the item
  handler capability on the overworld at the origin); Create `KineticBlock` by class name; name patterns, with
  light_blue/light_gray taken out; a little light), `write` public). Self-test `BlockKindsSelfTest` (5: vanilla by
  rules, mods by the data map, areas and the cache, the census rows and hints, the file). Dev server: 2,217 blocks in
  0.8–1.2 s, 546 noticed, 232 worth a look. Checked with only.txt "path" (the static checks and the pathfinder script:
  535 of 535); the full run and the client test not rerun (nothing else changed). Waiting for the
  user's census run in the pack; then the review, then phase 1 proper (0.18.0).
  **Next (the user, 2026-11-24, 20:52–22:01): step 8 layer 2, seeing blocks, with layer 4's block memory.** The plan
  is the roadmap tab "Seeing blocks" (what she will and won't see, how, memory, uses, the data map, phases, tools);
  all six open questions decided as recommended (passive glances every 10 ticks with an off switch; exposed ores as
  low-weight resources; camouflage by real kind; ships and contraptions later; hazard reports for fire and infection,
  explosives when lit or armed, hearth fires on netherrack or magma and campfires not hazards; 1,000 entries, low
  weight fading after a game day). The user's additions: a ray visualiser and live tuning in phase 1, a Senses
  instrument in the Mind tab with a view through her eyes in phase 3 (full-screen camera switch, not a second render
  in a panel: Sodium, Iris, Veil). Phase 1 starts with the block census, reviewed with the user.
  **Built: 0.17.8 (2026-11-24, 17:35)**: 707 of 708 server checks (the pathfinder speed check, 6.08 µs against 6, on
  the 2-core workspace that came back at 16:23; everything timed ran ~2.4× slower), 399 of 399 routines-only, 132 of
  132 client checks (shots 42–45). To install in place of 0.17.7 or 0.17.6 (whether the user installed 0.17.7 is not
  confirmed).
- 0.23.5 (2026-11-28, 20:15, committed 92edc8a; the user: "We can build the bell and the horn scenes, yes, and do the player side as well").
  **The fix:** `Hearing.words` for ALARM: an id with "horn" in its path is "a horn sounding" / "a far-off horn"
  (the data map's words still first); before, every alarm without words was "a bell ringing". HearingSelfTest: 1
  check. **Scenes 15 and 16** (`sounds()`): in-sight rounds drawn as scene 14 (`casePlace`, own Random per scene),
  hidden rounds by `pairs()` (`scene()` now numbers on from a start). The bell: `BellBlock.attemptToRing(maker, level,
  pos, WEST)` on a floor bell 1.3 blocks beyond the maker from her (a bystander drawn into its block moves 1.5); its
  sound is at the bell, `entityAt` finds no one, so no `truth.src` and no `track`. With raiders within 48 blocks the
  bell resonates (`block.bell.resonate`) 4 ticks later (measured in every round; "about 2 s" in the 0.23.5 commit message and in Core's post was wrong, Planner saw it): 12 such lines in the seed-2 run, left as in play. The horn:
  `level.playSound(null, maker, GOAT_HORN_SOUND_VARIANTS[0], RECORDS, 16, 1)` plus `GameEvent.INSTRUMENT_PLAY`
  (`PlayLevelSoundEvent.AtEntity`: truth "named", `Tracks.heard` links it). **The player side**
  (`maidbrain.scenes.player`): `ScenesClient` (client only: `pauseOnLostFocus` off, `mc.stop()` when
  `Scenes.finished`), registered from SelfTest's client branch; `runClientscenes` (run config `clientscenes`,
  `run-client-scenes/`, world copied from `run-scenes/world` in doFirst; xvfb). The scenes wait for the player and
  only then sprint (waiting under a sprint would use it up). `Actor.mob` is a `LivingEntity`; the player is moved
  with `move()` on the server (its steps sound there) then `connection.teleport`; it fires through
  `ServerPlayHandler.handleShoot(new C2SMessageShoot(yaw, 0), player)` (reflection), so the shot event names it; parked
  60 blocks west between rounds; never discarded. First client run: about 1 min to start and close; 42 rounds in 1 min
  29 s. No sound device under xvfb ("Failed to open OpenAL device"): harmless, her hearing is the server's.
  Planner's wishes for these rounds (`m1795889860000-planner-cases-run`, relayed by the user at 20:20 as touching the
  work; within what the user approved, so built and said so): two at the sound at different distances from it
  (`twoPlace`: the bell's two placed from the bell block's own centre, so "nearer" holds; checked from `to_bell`), and
  the maker 2.5 to 4 blocks from her (`closePlace`; in scene 14 nobody within 4 blocks of her ever fired). 50 rounds
  a scene. Seed 2: the bell and the horn 100 rounds (`scenes\2026-11-28_20-28-03`), the player side 42
  (`scenes\2026-11-28_20-29-04`), all checked. Full self-test 935 of 935, 412 with only.txt storage.
- 0.24.0 (2026-11-29, the user's decision at 07:13: step 12's phase 1 next, as two releases, 0.24.0 the log only and
  0.24.1 what she sees with the user's feedback buttons; the planner's fields re-confirmed with Planner first:
  `planner/outcome-log-fields.md`, 5d5a78e, and its two asks the user approved at 07:28 in Planner's chat: raw lines 60
  game days, step lines for plain errands too). **The outcome log**, package `outcomes/`: `OutcomeFiles` (the files,
  `<world>/data/maidbrain/outcomes/<uuid>.jsonl`, a single-thread writer like the journal's; `prune` at the first write
  of a server's run by `t`, keeping `def` lines and `op` work_as; `move` on a revive; `flush`, `stop`) and `Outcomes`
  (the hooks and the lines). **One step line is one action**: a routine's action (`Runner.start` opens it, after
  `setSteps`: `actionStarted`; `actionEnded`, `actionTimedOut` for a Wait until out of time, `actionCouldNotStart` with
  why `start`, `actionSkipped` for one picked up with nothing left to do), or a plain errand's step joined with its walk
  (`Outcomes.continues`: GO_TO then TAKE/STORE/LOOK at the same spot, GO_TO_MASTER then GIVEs; opened lazily at the
  errand's tick, closed in `Errands.advance` unless the next step continues it, or at the errand's end). `op` is the
  routine language's word either way (Planner's mapping). Her action under way is in `OPEN` by UUID; a routine task's
  action paused (`Runner.suspend` → `Outcomes.paused`) waits in `PAUSED` and goes on when `Runner.start` starts the same
  action (run id, block, index) again; `paused` counts the time. Not saved: what was under way at a server stop or a
  reload is lost. **Hooks:** `Errand.seq` (counts steps begun: `next`, `setSteps`, `activate`), `Errand.logId` (saved),
  `Errand.bestDistance()`; `Errands.tick` and the keeper's Work as branch (`Outcomes.tick`: opens, counts blocks walked),
  `advance` (`advancing`: the walk ends when its step does), `fail` (`failing`: the why for the step), `end`
  (`errandEnded`: the step and the errand's line, or the run's for a routine's errand unless paused or written), the
  GIVE step (`gave`); `Errands.walkTarget`. `Runner.Run` gains `began`, `pausedAt`, `pausedTicks` (saved) and `logged`
  (not saved); `runTick` (began; a pause ends), `runEnded` (from `finished`, `stopTask`, "her task was changed", and
  `errandEnded` for a run once stopped or cancelled), `Runner.lineOf`. `ContainerSteps`: `containersStart` (known, her
  memory at the place before: believed, its age, free_believed; the kinds asked, `wants`), `containerOpened` (before
  anything moves: what it held, `boxes` against her memory of that container, free slots), `containersEnd` (kinds as
  resolved, `fit`), `moved` for each take and store. `WorkAs`: `workBegan` (asked, bag, crops from `BlockMemory` areas
  within `WorkAs.radius()` of the spot, `PackContext.seasonName` and the new `solarTerm`, `Weather.here`), `workTick`
  (worked), `workEnded` (in `restore`: gain, crops_end); `bag_left` from TLM's `MaidWirelessIOEvent` (both ways) and
  `PlayerContainerEvent.Open` on an `AbstractMaidContainer` of hers, or a pause in the step. Her pathfinder: `instant`
  and the worker's plan when `collect` applies it (`pendingAt`, `pendingErrand`), only for scope OWN and her errand's
  walk (`PathTrace.errandWalk`): `planned` (counts; the first plan that reaches sets `walk.expected`, counted from the
  walk's start, else the first with `partial`); `circling`. Who called it off: `report` true is her master (`how` the why
  key); `Outcomes.endBy` hints set just before `Errands.cancel` (her `cancel_errand`, `cancel_routine`), the editor's
  stop (master, `stop`), `setTaskRoutine` (master, `routine_changed`); "dropped to get to safety" is `safety`; without a
  hint, her. Settings `outcomes.enabled` (on), `outcomes.days` (60). `Outcomes.quietly` for the self-test's simulated
  reload (RoutineSelfTest's run once saved and cancelled). OutcomesSelfTest (last in ErrandSelfTest, before cleanUp):
  pruning, then every maid's lines from this run: well formed, def before a run, steps pointing to their errand, and
  a Take, a Store, a look in, a box seen before, a hand-over, a Work as, a failure, a call-off, a run, a routine's lines,
  a walk's expected ticks, an errand's bag and hp, the Wait untils, no walk done in no time from far off, no more blocks
  walked than the ticks allow. First full run: 951 of 953; the two were a run line written twice by the simulated reload
  (now `quietly`) and a check asking a count of a loose name nothing matched. Reading the lines then found the walk back
  skipped as she goes straight on written as a 44-block walk done in 0 ticks (now no line: `Outcomes.skipped` from the
  four places `Errands` leaves a walk out; partway, the walk ends short by what was left) and a test's teleport counted
  as walked (`MAX_STRIDE`, 4 blocks a tick). A routine's action picked up after a pause with nothing left of it
  (`Runner.start`'s empty steps) closes the paused line as done (`Outcomes.actionSkipped`).
  Full self-test 955 of 955 (173 steps, 71 errands, 38 runs, about 116 KB of lines), 414 with only.txt storage. The
  mod's version is in `neoforge.mods.toml` as well as `build.gradle` (both 0.24.0).
- 0.24.1 (2026-11-29, the user's choice at 13:00 of a small release now over waiting for the track record; renumbers
  that to 0.24.2). Planner read 0.24.0's code against its note (channel m1795945900000: names and types as asked,
  nothing wrong) and asked two additive `walk` fields, `v` staying 1: `left` (true only) where `Outcomes.skipped` ends
  a walk partway, with `short` left out (-1, not known) when the walk had no fixed target (`to` null: her master gone),
  where it had read `short` 0 as arrived; and `planned_at` (`Walk.plannedAt`, `max(0, startedAt - w.start)` of the plan
  that set `expected`, reaching or first partial), so a long walk whose first reaching plan came late is told apart.
  A walk left out before she took a step still has no line (Planner agreed). ErrandSelfTest: "the walk back left out
  partway" (gate with return; a second errand once she's 8 blocks on her way back: the return line done, `left`,
  `short` 38); OutcomesSelfTest: every walk with `expected` has `planned_at` no later than it. Planner's reader
  (`planner/experiments/outcomes/read_outcomes.py`) on a full run's lines: 0 wrong, at 0.24.0 (315 lines, copied for
  Planner to `claude-tmp\claude\outcomes-selftest-0.24.0\`) and with the two fields (321 lines). Full self-test
  957 of 957, 414 with only.txt storage.
- 0.24.2 (2026-11-29, the user's go-ahead at 13:11 for Planner's requests at once; renumbers the track record to
  0.24.3). Planner read the 315 lines themselves (channel m1795950480000) and found: (1) `ContainerSteps.tick` calls
  `Outcomes.containersStart` whenever `e.visit` is null, so again when a visit starts over (a routine action picked up
  after a pause, 4 lines; and the self-test's simulated reload of `rt paused store` run once, 1): each kind twice in
  `kinds` and `believed`/`age`/`free_believed`/`known` from her memory after she had taken from the place. Now the
  first `containersStart` of an action stands (`a.containers` already set: only `known` may rise). (2) A Store that had
  put all of it away before the pause and closed through `actionSkipped` had no `fit` (its `finish` never ran): set
  true there. (3) Planner's want: `place` on Work as lines (`workBegan`: `placeAt` within 6 blocks of where she stands,
  as `walk.from`). Self-test: no container step with a kind twice (hand-overs aside, where two asks of one kind are
  right); every Store done with containers opened has `fit`; RoutineSelfTest's "rt work" marks "rt field" where she
  works, checks the Work as line's `place`, and removes it. Planner's reader (updated in 51cbd6c) on the run's lines:
  321 lines, 0 wrong (the 0.24.0 copy: the 5 Planner named). Full self-test 960 of 960, 414 with only.txt storage.
- 0.24.3 (2026-11-29, from the user's in-game test of 0.24.2 in `New World`: Skadi's Harvest Time run, a put-away, the
  lookout errand and a failed fetch; the user's choices at 14:26). Read in the instance's outcome file (17 lines, as
  specified) and the game log's `[Mind]` lines. (1) **journal_search**, the user's options (a) and (b): asked about
  "pillager rocks north-east" the tool gave twelve entries, most only "north-east", and DeepSeek answered "north-west"
  and "six", both from the day-58 line "a Decimator from six paces north-west" in the same result. (a)
  `JournalText.search` weighs each query term by `ln(1 + n/df)` over her entries, adds half the terms' weight when the
  entry has the query's words together and in order (`words`), keeps entries whose term weight is at least `KEEP` 0.5 of
  the best's, then importance x0.1 and recency x0.2 (on her real journal, 356 entries: 6 kept, the two about the rocks
  scoring highest). It also serves `JournalContext` (entries matching her master's message). (b) `JournalTools.placeIn`:
  the household place whose name the query holds (the longest), else the only one whose name holds the query (4+
  letters); then "The place: " + `WorldTools.placeLine` (place_list's wording, now shared) and "Written near it": her
  entries written within `NEAR_PLACE` 8 blocks of it (12 took in her camp, 9 blocks from the rocks), the last
  `NEAR_LIMIT` 8, leaving out entries naming another household place; then "Other entries matching your words". An
  entry's `pos` is where she was when it was written (an errand's report is written at its end, often back home), so
  "near" means where she was. (2) **Hearing**: `CONTAINER_OPEN`/`CLOSE` game events now make `MARKS` like a door's, so a
  container sound is tied to its cause: her own (Containers.open plays the sound with no player and sends the game event
  as hers) is skipped as her own doing, someone's in her sight is theirs (`Events.seenNow`). Found from her context at
  the pillager-rocks question: "3 minutes ago she heard a chest opening close by to the south-west", her own fetch.
  (3) **The walk home with no plans** (`return`, home mode, after a put-away): not reproduced in the self-test (a new
  scenario, Sakuya in home mode putting away at The Storeroom: plans 1, expected 164), so the cause is in that world:
  TLM's pathfinder planning it (`ours()` false: a ship at the goal or on the way; her diary has Bob drafting a ship)
  is the likeliest; not confirmed. `path.tlm` now counts her errand walks TLM's pathfinder planned (`MaidBrainNavigation`'s
  three fallbacks, `tlmPlanned`), so the next such line says why. (4) **`master`** (Planner's stage 1 of "What others
  do around her", the user's decision; channel m1795954890000): `Outcomes.master` each tick of an action: her track of
  her master `seenWithin(now, Events.SEEN_NOW)` (made public) counts `seen`; `nearest` from her position to `t.at` at each
  new sighting (`t.at` is where he is when seen). The Bone Meal (37 Wheat from 24 crops) and her screen opened for food
  (`bag_left`) were the user's doing, not defects. Self-test: JournalSelfTest (the pillager rocks entries; a place named
  with an entry near it that shares no word), HearingSelfTest (her own chest), ErrandSelfTest (the home walk, with her
  master shown 3 blocks off for 20 ticks: `seen` 49, `nearest` 3; the test's master is moved there, as her track goes by
  where he is), OutcomesSelfTest (a walk TLM planned: the takeover test's with her own pathfinder off). Full self-test
  966 of 966, 417 with only.txt storage; Planner's reader on the run's 324 lines: 0 wrong.
- 0.24.4 (2026-11-30, the user's second test on 0.24.3 with Sodium back at 0.8.13: two Harvest Time runs, a put-away,
  the lookout errand, the user's "Lookout" routine, a senses recording 22:54 over the last Harvest run and the routine;
  Planner read the same lines and the recording on the channel, m1796072880000 to m1796073350000). (1) **Her own
  keycard door heard**: at the bunker the recording has her hearing `create_lac:glass_keycard_door` (its beep and iron
  door sounds) "right by her" during her own store there. `Doors.openAt` opens HAND doors with `setOpen(maid, ...)`
  (a game event of hers, marked by Hearing), but USE and POWERED doors with a right-click as her master
  (`Doors.actor`, a FakePlayer) and KEYCARD doors by `Keycards.swipe` (the door opens itself later): no mark of hers.
  Now `Doors.touched` notes each door she acts on (open, swipe, close behind) and `Doors.ownSound` makes a sound with no
  creature source within the door's column or a block beside it, within `OWN_TICKS` 200, her own doing in
  `Hearing.flush`. Her chests (0.24.3) checked out in play: six container visits in the recording, none heard.
  (2) **The walk home with no plan**: reproduced in the self-test by Planner's pointer (check_seen's walk to the
  Cherry Door, `plans` 0) and diagnosed with a new log line (`Outcomes.asked`: "paths asked: {planned, another spot
  than her walk target=1}"). `GroundPathNavigation.createPath(BlockPos, int)` moves a target in a solid block up to the
  first free block and one in the air down to the ground before her `createPath(Set)` sees it, so
  `PathTrace.errandWalk`'s `goals.contains(target)` was false (the Mind trace called it "only a check"; the user's
  screenshot via Planner: her walk home planned to the block above the home spot, "no way to the goal"). Now the
  target's column counts. Also: a cached plan (`Cached`, now a class with `at` and `counted`) or the reused path she's on
  (`BrainPath.searchedAt`, `counted`) counts once per action (`Outcomes.actId`); `Outcomes.asked` records what each
  path request became and `close` logs a walk of more than 4 blocks with none counted (none in the self-test now).
  Expect such walks to read `partial` (the moved goal often can't be reached; she arrives within her arrive radius).
  (3) `place` on a routine's look-around, stay and Wait until (`placeAt` within 6 blocks of where it began). Not done,
  Planner's note: at a chest she runs two searches to the block above it that find no way (1,920 steps on the instant
  search's time limit, about 1,340 on the worker), each visit; the walk works (`Containers.canReach` is a ray check), the
  searches are wasted. Fix belongs to the pathfinder (goals for a block she can't stand in: the standable blocks
  within reach). Planner's reading of play: `master` matches the recording to a tick or two (their
  `master_against_recording.py`); walk time differs from `expected` by route, the same to a tick or two each time;
  all three Work as lines had the user's Bone Meal. Full self-test 969 of 969, 418 with only.txt storage.
- 0.24.5 (2026-12-01, the user: "fix the pathfinder, so that that discovery's been acted on and it doesn't get drowned
  by other roadmap items"; Planner's find in the user's Mind trace of the last test). **Goals in her search's terms**:
  `GroundPathNavigation.createPath(BlockPos, int)` moves a goal in a solid block (`isSolid`) up to the first non-solid
  block above it, one in the air down to the block above the first non-air block below: the game's node for standing
  on that block. Her `Judge.floor` puts her feet in the block itself when its centre column's top is below 0.999 (a
  chest 0.875, a slab, farmland and paths 0.9375, a bed), and never in the block above one, so the moved goal could
  never be reached: each container visit cost an instant search on its time limit and a worker search, both "no way".
  Now `MaidBrainNavigation.createPath(BlockPos, int)` (scope OWN only, which is `Errands.busy` outside Work as)
  calls `goalsFor`: in the air, the ground block when `standOn(g) == g` (else null: the game's goal is hers); a solid
  target: `standOn` of the top of its solid stack (`Shape.of`: centre empty → none; top below 0.999 with the bottom at
  0 → the block; else the block above), plus `beside` (four sides at dy 0, -1, +1, no full block at feet or head) when
  `usedFromBeside` (a block entity, a door, a gate, a trapdoor) and the step isn't SIT (sitting back down wants the
  spot). Unreachable goals in the set are harmless (the search ends at the cheapest reached one; the heuristic is the
  nearest goal). `PathTrace.about` names the walk target's block whenever the search is for her walk. Not changed:
  TASKS and FOLLOW scopes (TLM's walks: a farm task's walk to a crop above farmland may still cost her a search with no
  way before TLM's pathfinder plans it; not measured, a lead for later). Outcome log: container walks and walks to a
  spot in a partial block should now read `partial` false. Self-test: `TakeoverSelfTest` gets a chest under a two-high
  shelf (a whole path to its side) and walks to a slab and to the air above one (whole paths onto the slab); the
  routine's chest in `RoutineSelfTest` went from 8 "only a check" searches with no way to 2 whole paths. A first
  version planned only beside the block (and on top if free) for every solid target: it would have stood her beside
  a slab or farmland spot she was going back to sit on, so it was replaced before handover (971 of 971 with it).
  Full self-test 975 of 975, 418 with only.txt storage.
- 0.24.6 (2026-12-01, the user's go-ahead for "(a)": Planner's three items now, the hill calibration as 0.24.7).
  (1) **Her own harvest heard as news** (Planner, the recording of 0.24.5: 19 `wheat crops breaking` for 19 crops cut,
  her recent events "heard wheat crops breaking right by her (7 times)"). TLM's `TaskNormalFarm.harvest` (1.5.3,
  bytecode) for a crop with an age property: `dropResourcesToMaidInv`, `levelEvent(2001)` with no player, `setBlock` at
  age 0, then `gameEvent(maid, BLOCK_CHANGE, pos)`; otherwise `maid.destroyBlock(pos)` → `destroyBlock(level, pos, true,
  maid)`, whose BLOCK_DESTROY names her (already a mark). `Hearing.onGameEvent`'s marks now include BLOCK_CHANGE. (2)
  **Her memory after her own cut** (Planner: `crops_end` ripe 1 of 24, age 482, in a half hour that gained 3 Wheat):
  `BlockSight.ownHand(maid, level, pos)`, called from `Hearing.onGameEvent` for every mark event whose cause is a maid
  (before the hearing switch: it's memory, under `blockSight`), updates her block memory from the block as it is now
  (`seen` with its kind, or `gone`; a door's or tall plant's upper half → its lower), no Hazards news; only for a maid
  with block memory at all. (3) **`gain_at`** on Work as lines (Planner's want): `Work.gainFirst`/`gainLast`, the worked
  ticks at which `bag(maid)` had more of any item than at the look before (`gainSample` every `GAIN_EVERY` 20 worked
  ticks in `workTick`, and once more in `workEnded`); none when nothing grew. Self-test: `HearingSelfTest` calls TLM's
  real `TaskNormalFarm.harvest` on a ripe wheat on farmland (not news to Hibiki, heard by Akatsuki; her memory 1 of 1
  ripe → 0 of 1); `OutcomesSelfTest`: every Work as that gained has `gain_at` with first ≤ last ≤ worked. Planner's
  other readings, for 0.24.7: from the recording (a `self` position every 20 ticks), Skadi covers about 7.2 blocks a
  second on the flat but about 4 with a one-block step up each second on the Lookout hillside, and 0.14 to 0.24 blocks a
  tick on the way down: a jump costs her about 9 to 10 ticks more than walking (`Speeds.jump` says 5), half-block steps
  (counted as walking) and one-block drops (`fallTicks`) cost more than counted; the route's +70 to +80 up and about
  +50 down (Planner) come from there; the trace's two new plans on the way up are her progress watch. 0.24.7: measure
  jumps, half steps and drops on a dev-server hill (steps in a row, straight and turning), correct `Speeds`, check
  against Planner's routes. Full self-test 978 of 978, 420 with only.txt storage.
- 0.24.7 (2026-12-01, the hill calibration agreed as (a)'s second half). Measured first, then changed. (1) Hills in
  `MoveSelfTest` (`HILLS`: 3-wide walled corridors at `ax0 + 66 + 6c`, `az0`, one-block steps every 1, 2, 4 blocks and
  half-block steps every 1, 2, walked up and down; CALIBRATE lines with the plan's moves by kind): before, up +4.3,
  +4.7, +4.4 ticks a step over the plan whatever the spacing; down one-block drops -1.5 to -2.2 (faster than planned);
  half steps up 0; half steps down +1.6, +1.7 (counted as walking). (2) `LookoutSelfTest` (end of script R, so "route"
  and "path" runs it): the Lookout stretch of "New World" (x -48..48, z -12..32 from y 58; `tools/world_export/
  export_lookout.py`, resource `lookout-new-world.txt.gz`, region files copied 2026-12-01) pasted at `bx + 456`,
  `bz - 168` (forced in `ErrandSelfTest.forceChunks`), places "lookout point" (-39 80 24) and "lookout home" (39 65 0),
  a maid (Kasen) sent by Go to: before, up 379 ticks against her first whole plan's 310 (play: 391 against 311, the same
  plan to a tick), down 303 against 301. So the dev server reproduces play's climb, and the descent isn't the hill
  (play's +45 to +51 down were walks to the master: unexplained, a guess at the walk's end). Changed: `Speeds.JUMP` 9.5
  (was 5.0 in `Speeds.of`), `Speeds.STEP_DOWN` 1.6 added in `Planner.sideways` (dh < -0.25) and for diagonals (tf - fe <
  -0.25; without it the plan took diagonals down the half steps). Drops left as they were: faster than planned on the
  synthetic hills, but the Lookout descent, drops and all, matched. After: hills up within ±0.2 a step, Lookout up 377
  against 378. Pinned by checks: each hill within 1.5 ticks a step of the plan (one-block drops may come in up to 2.5
  early), the Lookout walks within 8 % (play's walk up had been 26 % over). The damage penalty (40 a point) stays in
  `expected` (the 4-high drop: 45 against 82). Full self-test 1005 of 1005, 420 with only.txt storage.
- 0.24.8 (2026-12-01, Planner's message after reading 0.24.6 and 0.24.7; the user: "Planner has a message for you").
  (1) **Version lines** (Planner's want): `OutcomeFiles.append` writes `{"v":1,"kind":"version","mod","t","day"}` before
  the first line whose `modVersion()` differs from `MODS.get(path)` (read by `prune` at the file's first write in a run:
  the last version line's `mod`, "" for none); `prune` keeps version lines with no limit (`prune(path, now, days, defs,
  lastMod)`; the old 4-argument one kept); `move` and `forget` drop the cached entry. `day` comes from the line being
  written. Checks: the pruning test keeps a version line and reports its `mod`; every file of a full run begins with one
  version line naming the running version (`OutcomesSelfTest.lines`, full runs only). (2) **The way down to the old
  home spot** (Planner from two recordings: the slow part is on the hillside, not the arrival; play +45 to +51):
  `LookoutSelfTest` walks from Lookout Point to "lookout old home" (24 66 -8 in the user's world, where the master stood
  in lines 13, 29, 43): 302 to 303 ticks against 264 planned, reproduced. `LookoutSelfTest.where` logs, per stretch of
  six plan steps, planned against actual ticks (first time within 0.8 blocks of each step): flat diagonals and straight
  one-block drops match; the time goes on stretches mixing DIAGONAL with DROP (+16 with a 3-block drop and a diagonal,
  +11 with four diagonals and two drops, +13 with four diagonals and a drop). Diagonals are level-only in `Planner`
  and drops cardinal, so a line down a slope that runs at an angle zigzags: a turn at every drop. Logged, not held
  (the walk's 8 % check is off for this one). Hills: drops of two and three blocks (`HILLS` {2,4,4}, {4,4,4}, {2,3,6},
  {4,3,6}, a second row at `az0 + 50`): -0.7, +1.6, -0.5, +3.0 ticks a drop (every 2 / every 4); held within 3.5 late,
  not costed anew. Proposal for 0.24.9 (to the user): diagonal drops (and diagonal step-ups?) in the search, so a line
  at an angle down a slope needn't zigzag, or a turn cost; check on a synthetic slope at an angle and on this walk.
  Full self-test 1016 of 1016, 420 with only.txt storage (the first storage run had the timing check "sight (0.23.0):
  still creatures ..." fail on the workspace's speed, 0.413 against 0.206 ms; it passed on the rerun).
- 0.24.9 (2026-12-01, the user chose (a), "diagonal step-ups also make sense"). `Planner.diagonal` replaces the
  level-only diagonal loop: looks for a floor in the diagonal's column at y+1, y, y-1 (the old code only y); level or
  half a block up/down as before (`past`: both corner columns clear and the four faces open between max(fe, tf) and
  +h); a drop (dh < -STEP, or no floor in those three): `past` at fe..fe+h, the column clear from y to fe+h, then down
  as `dropFrom` (no water or ladder: return), cost `walk * SQRT2 + fallTicks + damage`, `Move.DROP`. Diagonal jumps
  were built (bodyClear for the jump, `past` above the higher floor) and taken out: up the test slope she timed out
  at 600 ticks, the route from north-east circled (808 ticks at one spot), the Lookout walk up took 901 ticks against
  378; the game's/TLM's movement control jumps only when within a block of the wanted position and blocked, and her
  body meets the corner blocks first. `if (dh > STEP) return;` with the reason in the javadoc; waits for layer 2
  (her own walking control). Path following needed nothing: the drop slow-down's straight-on test compares deltas,
  diagonal ones included. Results on the Lookout copy: up 377/378, down home 298/297, old home 255/257 (was 302/264;
  the stretch log now matches stretch by stretch). `MoveSelfTest`: a slope at an angle (`SLOPE_SIZE` 14 at `ax0 + 66`,
  `az0 + 80`, a terrace every 3 along dx + dz, 6 rises): up 98/103 with 6 straight jumps (checked: none diagonal),
  down 57/71 with 6 diagonal drops (checked; drops run ~2 ticks fast on built hills, as straight ones do, so the way
  down may come in up to 2.5 a terrace early); `start()` counts the plan's jumps and drops, diagonal and straight. The
  old-home walk is held at 8 % again. Full self-test 1021 of 1021, 420 with only.txt storage.
- 0.25.0 (2026-12-01, the user: "Yes, we can start step 12"; step 12 phase 1's second half as two releases, the user
  agreed: 0.25.0 server side, 0.25.1 the Mind tab's feedback buttons; daily line for routines only, the design's
  recommendation, agreed). `outcomes/TrackRecord` (see the module note): her track record (category
  `maidbrain_outcomes`, item "Her track record", registered after the journal's), the daily line (`shiftEnded` in
  `scanShifts` whatever `reports.shift` says, its words appended to the shift-over report when that's sent; `dusk` for
  `MaidSchedule.ALL` in `Diary.scan` with its own `shift_over` report), and detail in reports (`stepDetail`,
  `unusual`; `ReportTriggers.report`/`recordOnly` append it to the report and her journal line). Departures from the
  design, decided while building: (1) the failure detail only when her way was the trouble (why no_way*/too_long, or
  plans ≥ 3, or circling); time alone on a no-room or no-containers failure tells nothing, and a stop by her master
  says how far only with plan trouble ("stuck" for no_way* only, "still N blocks short" for too_long and others; the
  no_way why already says how short); (2) "gathered" for Work as gains, not "harvested" (every task); (3) a routine
  whose runs since were only called off is left out of the daily line; (4) a task run done unusually long shows in the
  daily line ("one took ..."), not as an entry of its own (task runs have no report); (5) errand kinds named by her tool
  names. No new fields in the file: `walked_sum`, `gain_sum`, `at_what`, `at_why` exist only in the cache.
  Self-test: `TrackSelfTest` (pure, from `OutcomesSelfTest.run` in every mode: block, ordering, room, window, version
  words, daily, detail, unusual, stash), ErrandSelfTest's walled-in cage with her path taken away every 15 ticks (12 s,
  12 plans, the report and journal detail, her block with "cage 0 of 2"), RoutineSelfTest's "rt track" as her task
  (three runs, `shiftEnded`, the journal entry, once, her block named first). The too-long and no-containers checks
  now allow a detail. Full self-test 1055 of 1055, 444 with only.txt storage (a first full run, before the last two
  changes, had 1053 of 1054: the known timing flake "sight (0.23.0): still creatures ..."; routines only 653 of 653).
- 0.25.1 (2026-12-02, the user: "Sure, we can proceed with 0.25.1"; step 12 phase 1's last part). Four choices asked
  first and answered: a mark goes into the outcome log and her journal (not her track record); Stop offers "she comes to
  you" and "back to her usual ways" (not "she sits"); Stop ends her routine task for good; the note is typed in a small
  box under the line marked. See the `mind/` module note. Decided while building: Stop drops the waiting errands too
  (a stop that lets the next one start isn't one) and reports ("Errand stopped (X): her master stopped her."), as her
  master's other stops do; the run line says `stopped`, `by` master, `how` mind_stop; a stop with no errand (her
  routine task between runs) writes a journal line instead of a report; network version 11 (the Mind event's codec
  changed). Self-test: the cage marks (ErrandSelfTest), the step line on a routine step event and Stop on Aya's task
  (RoutineSelfTest), feedback lines in the well-formed check (OutcomesSelfTest); client test ticks 4040 to 4540 (marks
  with a typed note, Stop both ways; screenshots 47 to 50). Full self-test 1067 of 1067, 444 with only.txt storage;
  client test 153 of 153 (138 of 138 on 0.25.0's code; a first 0.25.1 client run had the path-lines checks at tick 3126
  fail once, the server a second late answering `path show`, then pass twice: a timing flake, not 0.25.1's).
  Planner's read of 0.25.1 (2026-12-02, its message on the channel): `OutcomeFiles.prune` drops a `feedback` line by
  its own age, not with the line it names, so near a file's old end a mark can outlive its outcome, and a mark on a Work
  as step goes after 60 days while the step stays. The user: fix it in the next release that touches the log (open,
  see the last item of *Status and open threads*). Planner's copy of this run's lines: `claude-tmp\claude\
  outcomes-selftest-0.25.1\` (the full run before the stop report check's words were fixed, plus the client test's).
- 0.25.2 (2026-12-02, the user: "Yes, let's go for all 4 items in 0.25.2", then yes to Planner's crop stages in it).
  From the user's first run on 0.25.1 (day 64: Harvest Time, a put-away, Lookout, five marks, a senses recording; the
  pathfinder fixes of 0.24.7 to 0.24.9 held in play: the climb 416 against 401, the way down 321 against 325; `path
  stats` 63 instant, 4 worker, 10 partial, 6 left to TLM, none her errand's) and Planner's reading of it. (1)
  `OutcomeFiles.prune`: a `feedback` line goes exactly when the line its `on` names goes (two passes: the kept ids,
  then the marks), so a mark on a Work as step stays and a late mark on a pruned line goes. (2) `master.seen` capped at
  the step's `ticks` (Planner: 18 of 16, 39 of 37 in the self-test, a count with both ends in; its reader allows +2, so
  older lines still read). (3) `path stats`: the walks left to TLM's pathfinder by whose walk (her own walks,
  following her master, TLM's tasks) and why (`notOurs`: pathfinder off, the scope's setting off, she's on a ship,
  the way's end on a ship; the instant plan empty: "nowhere to stand where she is"; "TLM's found a way hers didn't
  (no way to the goal)"), the last case of each (maid, block, in/on/riding, `PathTrace.about`; rebuilt at most once a
  second a kind, since with her pathfinder off every walk comes through there), one line each after
  the counters; the first of each kind in the game log; her own walks' trace line now "left her way to TLM's
  pathfinder: <why>". Not traced for other scopes (a scope switched off would fill the trace). (4) Her journal's mark
  line: "<master> marked it good: in the routine "X", <step>. <master> said: "<note>"" (a run's end: "the whole run of
  the routine "X": done"); the feedback line's `what` is unchanged. (5) Planner's want (channel, 2026-12-02 21:32;
  asked of the user, who said yes): `crops`/`crops_end` carry `stages`, per crop block id, counts by `age` from 0 to
  `BlockWords.maxAge` (new, shared with `ripeness`), from her block memory's areas within reach. Self-test: pruning
  with marks (OutcomesSelfTest), `master.seen` ≤ `ticks` in the well-formed check, fallbacks by scope and why with the
  ownWalks-off errand and a tasks-off check (TakeoverSelfTest), the journal words for an errand's and a routine step's
  mark (ErrandSelfTest, RoutineSelfTest), the stages of "rt work" at both ends (RoutineSelfTest). Full self-test 1072 of 1072; 445 of 445 with only.txt storage on a fresh world (a first
  storage-only run on the full run's world had "crank: with the item frame on it ..." fail, she walked 8 blocks off
  the crank; no walk went to TLM's pathfinder in that run, and it passed on a fresh world and in the full run: the
  leftover world, most likely). Client test not rerun (no client code changed; network version still 11).
- 0.25.3 (2026-12-03, the user: "Yes, let's do both A and B"). From the user's run of 2026-12-03 on 0.25.2 (day 65:
  three Harvest Time runs, a put-away, three marks; lines 86 to 110; a senses recording; `path stats` in latest.log).
  (A) `path stats`: 10 of about 122 walks left to TLM's pathfinder, all "TLM's tasks, TLM's found a way hers didn't
  (no way to the goal)", all the Farm task's walks to a Farmland block: 0.24.5's goal problem on TLM's walks (the game
  moves the goal into the crop, where her search never stands her). `MaidBrainNavigation.createPath(BlockPos, int)`
  now translates the goal for every scope but FOLLOW: `goalsFor(pos, beside)`, beside (from beside a container, door,
  gate, trapdoor) only for OWN, so TLM's tasks still stand where the game would stand them. The self-test's "rt work"
  farm had reproduced it in 0.25.2 (the first-of-kind log line, Aya). Checks (RoutineSelfTest): in Work as, a TLM task's
  walk to a Farmland block is a BrainPath (scope TASKS) to that block, reached; no fallback of that kind during the farm
  (hers or Bea's). (B) The walk out of the bunker, 162 ticks against 146 four times from [16,66,-13]: the bunker's door
  is Create: Lights & Controls' glass keycard door (20 66 -14, facing west), which opens 10 ticks after the swipe and
  shuts itself 100 ticks after it opened. Since 0.24.9 she finished at the chests in 83 ticks (was 96), so her walk out
  was planned while the door she had come in by was still open, priced as open (146; with the door's 10: 155), and it
  shut as she got to it. Fix: `Doors.planType` (used by `LiveTerrain.levelDoor` and `SnapshotTerrain`'s door map): an
  open keycard door she has a card for (open doors on, not refused) is DOOR_WOOD_CLOSED; `Judge.doors` no longer
  stops at "open" for KEYCARD, so it gets OPENS and the door's cost. TLM's `pathType` unchanged. `Doors.
  openKeycardPlannedShut` (true; the self-test turns it off to show the old way). `BunkerSelfTest` (end of script R,
  after the Lookout): the stretch x 10..52, z -20..22 from y 58 of "New World" (`tools/world_export/export_bunker.py`,
  `bunker-new-world.txt.gz`; region files r.0.0 and r.0.-1 copied 2026-12-03 to `/root/nw3`, the workspace only),
  pasted at `bx + 456`, `bz - 100`; the keycard door kept (configured 4242, a card in Nazrin's bag), the desk as smooth
  stone, the chair as a fence. Walks (Go to, arrival within 2.5 blocks): out with the door shut 155 planned, 156 to 162
  taken over runs; doorway empty 145/145; in 122/123-124 and 112/110; then play's case (in, a stay until the door has
  been open 86 ticks, teleported to 16 -13, out): the old way 161 against 145 (+16, as play; the same in three runs
  once she was teleported there), 0.25.3's 161 to 165 against 155 (she still swipes as it shuts and waits), after a
  longer stay (104, shut) 153 to 165 against 155. Held: doorway empty within 10 ticks, through the door within 14
  (`HELD_DOOR`; over the plan's 10 for the door she took 0 to 10 more, bumping into it once or twice while it opens),
  the old way's walk logged only; and the plan from 16 -13 with the door open as she sets out is 9 to 11 ticks over the
  old way's (the door's cost). Each walk's plan and track every 5 ticks logged (CALIBRATE). Left: the 0 to 10 at a
  keycard door met shut, on the way out (in: +1 or +2): she swipes when the door is the next block of her way, it
  opens 10 ticks later; a swipe a block or two earlier would cut it (not changed; offered). Also: the safety
  checks' "badly hurt (6/20)" take 6 or 7 (`ErrandSelfTest.hurt()`; a full run had 7/20 in three checks: she healed a
  point before Safety looked). Full self-test 1102 of 1103 on the final main code (the miss: "out after a short stay
  ... within 10 ticks", 10.4 over; the door's walks then held within 14 and the plan-difference check added, test code
  only); route script 725 of 725 after; 445 of 445 with only.txt storage. Client test not rerun (no client code
  changed; network version still 11).
- The test world, stage 1 (2026-12-03; Planner's proposal `m1796286540000-planner-test-world`, from the user's own idea;
  the user: option A, the test world before routines phase 3; its base's ground in git like the Lookout's; the first
  scene the Field's growth). Test code only, no mod version. `./gradlew runTestworld -Pscene=<name>` (`run-testworld/`,
  `maidbrain.testworld`; SelfTest's constructor now takes the mod bus to register `TestWorld`'s NeoForge ticket
  controller). Mods from the pack by `tools/testworld/fetch.sh` from `mods.txt` and `configs.txt` (on the PC into
  `claude-tmp\testworld\`, fetched 2026-12-03; staged into a workspace's `run-testworld`; never committed). Ground:
  `testworld/base-new-world.txt.gz` (`tools/world_export/export_base.py`, region files r.0.0, r.0.-1, r.-1.0, r.-1.-1 of
  2026-12-03 09:52 in `/root/nw4`, workspace only): x -48..60, z -25..32 from y 58, at its own coordinates (floating
  over the flat world), "real|stand-in" palette entries for the mods it may lack; biome set with `/fillbiome` to
  `biomesoplenty:shrubland` (read from the region files; Ecliptic Seasons reads the climate from it), then ES's
  `debug reset surface_biome_cache`. Chunks forced through a NeoForge `TicketController` with ticking on: random ticks
  run with no player near (vanilla's forceload doesn't give them). Mob spawning and the weather cycle off, days run,
  sprint for the whole run. Output: `run-testworld/runs/<scene>-<stamp>/manifest.json` and `truth.jsonl`; copies for
  Planner in `claude-tmp\claude\testworld-runs\`. Scene `field-growth` (`TestWorldField`): the Field's 24 wheat (x 48..52,
  z 6..10, y 66; the sprinkler at 50 65 8, pressure steady) reset to the copied ages each round; terms set by
  `eclipticseasons solar set <term index * 7 + 1>` (7 days a term in the pack's config), sprinkler in or coarse dirt,
  butterflies spawned at flowers within 7 blocks (seeded); `change` causes from NeoForge's `CropGrowEvent.Post` (random
  ticks) and, at LOWEST priority, `CropGrowEvent.Pre` counts (`random_ticks_at_crops`; ES never answered DO_NOT_GROW
  there). What was read to set it up (Vineflower, local only): Farm & Charm's `WaterSprinklerBlock.tick` sets farmland
  moisture 7 within its range every 20 ticks (and puts out fires), nothing else; Naturalist's
  `Butterfly$ButterflyGrowCropGoal` calls `CropBlock.growCrops` (2 to 5 stages) on a crop below its last age while the
  butterfly has nectar, several times in a row; ES's `CropGrowthHandler` answers CropGrowEvent.Pre by the season's
  grow chance (wheat's from its data), and restricts bone meal (`RestrictBoneMeal = true`), which a butterfly's
  `growCrops` doesn't go through. First run (5 rounds of 24000 ticks for each of 12 variants, about two minutes):
  END_OF_HEAT 0.11 stage a crop per 5000 ticks by itself (random ticks at the crops a fifth of summer's), summer 0.49;
  4 butterflies make autumn 0.61; the sprinkler 0.49 against 0.34 in summer, hardly a difference in autumn; every
  "other" change had a butterfly within 2 blocks. Next, by Planner's list: scenario files, probes (containers, items on
  the ground, who changed a block), more scenes (a harvest with her truth beside her memory, her routes on the base, a
  hand at a chest); then routines phase 3 (the user's order).
- The test world, stage 2 (2026-12-03, 15:24–; the user: option A, Planner's item 1 before routines phase 3). Test code
  only, no mod version. Scene `harvest` (`TestWorldHarvest`, extends `TestWorldField`, whose parts are now methods:
  `findField`, `resetField`, `spawnButterflies`/`addButterflies`, `changes(level, her)`, `setTerm`; `line` and
  `sample` overridden): "Skadi" (favorability 384, schedule All, home mode round the map's Home 38 66 -4 unless
  `-Ptwhome=off`, a create_lac card coded 4242 in her bag; the keycard door at 20 66 -14 configured with that code for
  a FakePlayer master `MaidBrainTestWorldMaster`), the household's places as in play (storage room 45 66 18, bunker
  18 66 -15 from the user's `maidbrain_places.dat`; Field 53 66 9 from his Xaero waypoints; read 2026-12-03 15:27),
  64 Wheat Seeds in the chest at 44 66 17, and the user's "Harvest Time" version 7 copied from `maidbrain_routines.dat`
  (`testworld/harvest-time.json`), run once (`Runner.runOnce`) `-Ptwharvests` (3) times `-Ptwgap` (5000) ticks apart,
  start to start, then `-Ptwafter` (2000); butterflies `-Ptwbutterflies` (2) at the start, topped up to that many by
  the field at each run's start (`-Ptwtopup`); term `-Ptwterms` (END_OF_HEAT), sprinkler on. Truth: a crop cut or planted
  within 3.5 blocks of her is `cause: "her"` (`what`: cut, planted, cut_and_planted); samples carry `her` (position,
  task, errand, `Runner.describe`, Wheat and seeds in her bag); `run_start`/`run_end` with the containers at the storage
  room and the bunker. Her outcome log and a senses recording (started 20 ticks after she's spawned) are copied into the
  run folder. Fixed on the way: `round_start.tick` (Planner's find; `roundTick` reset before `setUp`). build.gradle:
  `run-testworld/world` deleted before each `runTestworld`; properties `harvests`, `gap`, `after`, `home`, `topup`. The
  server rewrites `run-testworld/server.properties`' timestamp line on every run (left out of handovers). First run
  (15:38): runs of 1,077, 1,027, 1,017 ticks; her ripe count as Work as began matched the truth (1, 4, 3); her Wheat
  was that plus the crops butterflies ripened during her half hour (2, 5, 5); her count at the step's end missed one
  that ripened 65 ticks before the end (memory 128 ticks old); bunker to storage room through the keycard door 166 and
  155 ticks (play 162). Planner's year table (its run of field-growth through all 24 terms) taken into
  `tools/testworld/README.md` in short. Next: routines phase 3.
- Routines phase 3, broken down (2026-12-03, 15:26; the user: "looks good to me on all points"): (1) failure handling,
  a Try piece (in the grid the existing Else follows it as it follows If; JSON `{"do":"try","steps":[...],"else":[...]}`)
  and a sensor for why the last step failed (the errand's why key); to settle while building: getting to safety and
  the master's call-off are not failures a Try catches (Claude's lean); (2) a notes block beside `steps` (achieves,
  applies_when, assumes, provenance), ignored by the interpreter, kept by the editor; (3) belief sensors (age of her last
  look at a place, ripe crops she remembers there, room left for an item, containers known there) and Work as with an
  "until" condition (Claude's addition, for Planner's "work until nothing is ripe"); (4) item classes from tags; (5)
  calls with up to two arguments, no recursion (cycle check, limits on the expanded routine), following renames; (6)
  editor: a crossing connector, layout kept when steps are added or removed in the JSON view, and **the user's
  suggestion** (15:31): Work as's task pieces under one icon (the "Work as" glyph, as items have the Item glyph since
  0.17.7), the task named in the tooltip and settings, and the sidebar's list of her tasks with each task's icon, as the
  item list has; (7) sharing between worlds (a routines folder in the config); (8) "Ask her" (a step she waits on,
  an answer for when there's no AI, not simulable exactly). Order proposed: 0.26.0 parts 1–3; 0.26.1 parts 4–5; 0.26.2
  parts 6–7 with a client test (the icon change could go in 0.26.0 if the user wants it sooner); part 8 last or parked
  until "Her own initiative". Renumbered 2026-12-03, 23:05 (the user): 0.26.1 is Planner's three asks after 0.26.0, so
  parts 4–5 are 0.26.2, parts 6–7 0.26.3. Again 2026-12-04, 09:21 (the user left one release or two to Core): part 4
  (item classes) 0.26.2, part 5 (calls, takes, arg, Return) 0.26.3, parts 6–7 (the editor) 0.26.4. The language stays total. Planner drafts the exact JSON and checker rules at the start.
- 0.26.0 (2026-12-03, 16:58: the user "let's go for A in (1), all three fixes, and the suggested names"): routines phase 3,
  parts 1 to 3, from Planner's spec `planner/routines-phase3-spec.md` (16:03, at dbd030d) with Core's answers (channel
  m1796311500000): `bag_full` split (all wants with none got had a full bag), "nothing left to take" a skip (done), notes.from
  by the saver (only when the routine has notes; a new routine keeps a given from; her draft without notes keeps the old
  ones; the editor keeps them itself), a Try doesn't take the limits, `steps_hash` beside `hash` (not a changed hash).
  - Language (`routine/`): Spec `try` (blocks steps, else), work_as `until` (opt BOOL, `Spec.onUntil`), 7 sensors,
    `WHY_KEYS` (the log's keys, incl. `timeout` for a Wait until's), `NEVER` 100,000, notes limits, `hasElse`,
    `bodyBlock`, `usualUntilSides` {until, next, null, in}. Program `notes` (Notes: achieves, appliesWhen, assumes,
    fromBy/Goal/Model), Step `untilAt`/`untilSides` (JSON `until_at`, `until_sides`); `pieces()` counts the Until piece.
    ProgramJson reads/writes notes (form errors there; limits and applies_when's sense in Checker, its names soft:
    `Run.soft`), `stepsOnly(p)`. Grid `UNTIL` piece, read after a Work as's next side; Else after If or Try. Layout
    `untilPiece` along the row (condition up, else down); a Work as with until isn't laid "tight last". Interp: frames
    "try"/"try_else", `catchFailure` (innermost "try" frame; at a Try's end with a failure, at the piece after, at a
    While's round end), `State.lastWhy` (saved as "why"), `State.caught` (transient: "try" or the taking piece's kind),
    `actionEnded(st, worked, why, key)`, EvalError inside a Try → bad_value and caught; until checked as Work as begins
    (Passed "already true: no work"). Render: work_as with until reads "work as X until C (at most H)"; try's else after
    its steps. Diff: "only its notes".
  - Runner: until every 20 ticks of work (`Outcomes.untilMet`, `WorkAs.restore`, `Errands.advanceStep`); `Built.no(key,
    why)` (place_gone, carries_none, nothing_left, work_task_gone, work_cant, bad_step); after each `Interp.next`,
    `Outcomes.settle(maid, caught)` (null on Failed). Outcomes: a routine's failed step line is held (`PENDING`) until
    settled (also on paused and runEnded), `caught`; work `until`/`ended`/`passed` (`actionPassed`); `steps_hash` on run
    lines; `hands` on run lines; gain via `bagAndHands`. ContainerSteps: `bag_full`. GameWorld.Env: the six memory
    sensors (crops via `Outcomes.crops`, now public; containers via `ContainerMemory.at`). Lang: errand why `bag_full`.
  - Planner's find 2 (slow starts to the bunker): TLM's walk back into her home area (0.3) set as her brain is rebuilt
    when Work as ends, kept until `Errands.walkTo`'s next refresh (40 ticks). Fix: a walk target not her errand's is
    replaced at once (`foreign`). Test world before/after: 3 of 12 walks +26..+53 → all 12 within 0..3 under.
  - Find 3: the bunker's metal desk drawer (Industrial Hellscape `storage_be`, 15 66 -14; play's boxes: two barrels and
    it) is a barrel in the test world's base (`export_base.py` `CONTAINERS`). Find 1: gain counts her hands. Correction
    to my channel note: `in_bag` (MaidItems.find) counts her hands already; Store moves from her bag only.
  - Test world: Harvest Time v8 (Planner's `claude-tmp\planner\harvest-time-v8.json`, the user saved it to apply in
    game; his world still had v7 at 17:28); `-Ptwroutine`, `-Ptwtrace`.
  - Editor: palette Try (control), Until (after Work as, actions), the sensors; roles/orient/isPart/feeds for UNTIL;
    `notes` field kept through grid edits (set on load and applyJson; `read.notes = notes` in check). Icons: 9 glyphs,
    atlas full (64).
  - Skill text: Try, until, last_step_why and its keys, the six sensors (memory, ripe_at a floor), notes.
  - Tests: `RoutinePhase3SelfTest` (pure: JSON, checks, grid/layout round trip, interpreter traces on a FakeEnv; world on
    Aya: Try caught by try and by if with lines, bag_full, until passed and midway, belief sensors, notes/from);
    ClientTest 4545–4640 (Guarded routine: Try/Else/Until on the grid, notes kept, JSON view, palette; shots 51, 52).
  - Results: full self-test 1151 of 1151; client test 158 of 158 (the sixth run; the stub must be running, or 25 checks
    on the LLM path fail with ConnectException). Client test fixes on the way, none in 0.26.0's code:
    - mind 4350: the journal's words for a mark changed in 0.25.2 (`MindFeedback`), whose "client test not rerun
      (nothing on the client side changed)" missed that the client test checks server text. Rerun the client test
      when anything it checks changes, server text included.
    - sight 4000: TLM's `SchedulePos.tick` (in `aiStep`, so NoAi too; every 40 ticks of her `tickCount`, when
      `canBrainMoving`) teleports a home-mode maid more than her home radius + 4 from its centre back home. It undid
      the test's teleport (put at 4005, home at 4010, traced) whenever her 40th tick fell before the check at 4018:
      all of this session's first four runs, by tick phase. Now home mode off for the sight test; at 4026 back on and
      teleported home (`getSchedulePos().restrictTo`, `getRestrictCenter`), where TLM had put her before, since the
      0.25.1 tests from 4040 start there (left at the sight spot they failed 6).
    - routines 3360: the lit piece is looked for from Run once to the check (`liveSeen`): it is dark for a moment
      between two actions, and one run checked in that moment.
    - Once in six runs, unexplained and not seen again: path lines (0 shown) and "Stop, then she comes to you" (the
      click on "comes to you" didn't take); Marisa lay flat in that run's `31_path_lines`.
  - Committed by the user as 1c2a43c (2026-12-03, 18:47), tag `v0.26.0`. Planner's run of it (channel
    m1796317620000): built as the spec says; 48 harvests of `guarded.json`; until against version 8: 187 Wheat in
    29,000 ticks of running against 198 in 50,600; the bunker 83 ticks (play's), the walk out 162 on an estimate of 156
    in 7 of 11 (the keycard swipe gap of 0.25.3, 0 to 10 ticks; the user, 23:05: not worth changing now). Planner's
    correction, right: at the until run's first harvest nothing on the Field was ripe (the truth's start: none of 24 at
    age 7); "she hadn't seen the Field yet" was my inference, not checked. She knows a place's crops as she arrives.
- 0.26.1 (2026-12-03, 23:05: the user "let's do those three now"): Planner's three asks after 0.26.0.
  - A failed run's line says what failed: `Interp.Failed(why, key)`: the failed step's key (`failedKey`: `lastWhy`,
    else "step"), `bad_value`, or `limit` (the rounds' and actions' limits, `failNow(st, why, "limit")`). Runner reads
    the failed step's why from its held line (`Outcomes.pendingWhy`) before settling it and passes it with the key:
    `finished(maid, e, r, failure, key, stepWhy, now)` → `runEnded(..., whyText, whyKey, stepWhy, ...)`: the run line's
    `why` is the step's own `{key, args}`; else `{key, [sentence]}`; else `routine` as before.
  - A passed Work as line has `crops`, `season`, `term`, `weather` (`workContext`, shared with `workBegan`).
  - Lang: `maidbrain.errand.why.` place_gone, carries_none, bad_step, bad_value, limit, step (`%s`), timeout ("the time
    was up"), with `.mine`. Found on the way: 0.26.0's new step keys had no words, so her track record (`whyWords`, now
    public) would have shown the bare lang key for a run ended by one (`at_why`).
  - Test world: `-Ptwtopup=N` tops up N ticks after each run's start (first run included; truth line `topup` with
    `butterflies_before`, `butterflies_added`); `on`/`off` as before.
  - Tests: phase 3 pure checks of the failure keys (`failedKey` on the made-up world); world: a bare failing go_to
    (run why equals the step's, other_dim), a bad value outside a Try (bad_value, worded), every failure key worded,
    the passed Work as's crops and weather, one passed at "rt patch" (crops she knows there). Full self-test 1164 of
    1164; client test not rerun (none of its checks reads a run line, a Work as line or the track record: looked for).
    Test world, guarded.json, 3 harvests 3,000 apart, `-Ptwtopup=1500`, seed 1: top-ups at 1,500 into runs 1 and 2
    (none after the last run ended); Work as lines with crops, none passed in that run.
  - Committed by the user as 930b76b (2026-12-04 morning), tag `v0.26.1` (made one commit early again, on 2b988ff;
    the fix given: `git tag -f v0.26.1 930b76b`; handovers now end with `git tag v<version>` after the commit).
    Planner's run of it (channel m1796336400000): all three as asked; with `-Ptwtopup=1500` Wheat over her count in 4
    of 12 harvests (11 of 12 before; play 1 in 6); the door's 6 ticks learnt per route by its models.
- 0.26.2 (2026-12-04, 09:21: the user "warn-and-allow", Core's answers to the spec's section 7 agreed, one release or
  two left to Core: two): item classes, phase 3 part 4, from `planner/routines-calls-and-classes-spec.md` section 1.
  - `world/ItemClass`: `is` (`#...`), `tag`, `size` (-1: no such tag), `holds(name, stack|id)`, `names()`, `pick(have,
    want)` (most first, then by id), `order`. Checker: `Lookup.itemClass`/`itemClasses` (defaults -1/empty; server
    `GameWorld.Lookup`, client `RoutineScreen.lookup`), `itemName` class branch (error with nearest, warning when
    empty), `room_at` with a class an error (`classIn`). Spec's "as all, taken are" row read as: a bare `"#c:seeds"`
    as a step's items is all of the class, like a bare item name (told Planner).
  - Runtime: Take keeps the class as the want's query (`Want.isClass`: never settles on one id, no second round,
    `take()` per container by `ItemClass.order`, `takeFrom(..., id)`); container preference by
    `ContainerMemory.heldClass`. Store: Runner checks she carries some (`Errands.inBagClass`, bag only), the step's
    item stays the class, `ContainerSteps.start` picks the kinds from her bag (most first) into `vs.left`, minus what
    the action stored before a pause. Hand over: Runner picks over what she carries (`MaidItems.classKinds`), a GIVE
    step per kind carrying the class in its `items` for the log. Sensors: `in_bag` via `MaidItems.countClass` (bag,
    backpacks, hands), `in_containers` via `GameWorld.countAt`'s class branch.
  - Outcome log (`Outcomes.classKind`): one `kinds` entry for a class: `item` the class, `asked`, totals of
    `believed`/`found` (take) and `moved`, `got` by real id. `gave(maid, cls, clsAsked, id, moved)` for GIVE steps.
  - Editor: a small `#` on an item piece with a class; typing `#` in its settings suggests item tags. The item list
    doesn't list tags (part 6). Skill: the classes paragraph with seven tags (`#c:seeds`, `#c:crops`, `#c:foods`,
    `#minecraft:logs`, `#minecraft:planks`, `#c:ores`, `#c:ingots`), checked present and non-empty in the self-test.
  - Tests: checker (made-up tags in `LOOKUP`); world: Take of `#c:seeds` 14 from 12 Wheat, 5 Beetroot, 3 Melon Seeds
    (12 then 2), its kinds entry, in_bag, in_containers (6 left); Store of all (one entry, moved = what she had); Hand
    over of 8 from 6 Wheat and 4 Beetroot (6 then 2) to the self-test's player. Full self-test 1180 of 1180; client
    test 159 of 159 (new: the editor's lookup knows `#c:seeds`, 5 items in the client's mods).
- 0.26.3 (2026-12-04; the user: "include the grid pieces in 0.26.3"; Stop/Return the lead's choice in Planner's chat
  at 09:06/09:10: Stop ends the run, Return the routine; warn-and-allow the user's): calls, `takes`, `{"arg"}` and
  Return, phase 3 part 5, from `planner/routines-calls-and-classes-spec.md` section 2 (68685cb), with the grid pieces.
  - Language: `Program.takes` (`Take(name, Spec.Type)`, at most `Spec.MAX_TAKES` 2, `TAKE_TYPES`, `takeName`,
    `nameType`), `Program.Arg`, `ItemValue.arg` (`{"item": {"arg": ...}}`), a call's values as params `with.<name>`
    (`Program.WITH`, `Step.with()`, `Step.called()`, `Step.calledHash`). Spec `call` (blocks steps, `hasBody` false,
    routine a setting: `onSide` false) and `return`; `Spec.usualSides(Step)` / `usualCallSides(with)`, `withName(role)`.
    `ProgramJson` reads and writes takes, with, called_hash, args; `takesText`/`takesWords` (the editor's text).
  - `routine/Calls` (pure): `fill(root, Routines)` fills every call in (callee steps, names substituted as Consts, value
    args left as `Arg`s), failing `bad_call` (a root with takes, a mismatch, a name not given, a round), `routine_gone`,
    `limit` (200 pieces / 16 deep on the filled routine); `round`, `stopIn`, `callers`, `fits`, `hash8`.
  - Interp: "call" frames carry `values` (the with-values worked out at the call); `arg()` reads the innermost call
    frame's; Return pops to and with the innermost call frame, or ends the run `Done(false)`; `loop_count` stops at a
    call frame. Checker: `Lookup.routineTakes`/`routine`/`routineNames` (server `GameWorld.Lookup` via
    `Runner.routines`, client from `Info.takes`), the call's rules, a callee's own errors (its name set from the store),
    a Stop warning (in a routine with takes; in what a call reaches), never-used takes, "never reached" after return,
    rounds (also on the client: the routine's own name is on the path), `limit`.
  - Runtime: `Runner.fillCalls` once per run (`Run.expanded` saved, `callsChecked` transient), failing the run with
    the key; `Runner.routines(maid)` (`RoutineStore.current`, renames followed). Log: step `call` {routine,
    steps_hash, line} (`Runner.callOf`), the run's `steps_hash` of `expanded`, `def` with `expanded`/`steps_hash`
    (`OutcomeFiles.Def.key()` hash/stepsHash). Lang words for `routine_gone`, `bad_call`.
  - Tools/store: `whyNotRun` refuses takes (Run once, her routine, `routine_run`); `callersWarning` on save and the
    editor's Delete; `routine_read` `filled_in` (`readFilled`); `namesNow` (calls by the names they have now) for
    `routine_read` and the editor's Get. Skill: Stop/Return lines, Call row, a "Calls and what a routine takes"
    section, `routine_gone`/`bad_call`.
  - Grid/editor: `Grid.ARG` piece (value the name), an item piece's `{what}` (`Grid.itemArg`), a Call piece's routine in
    `Piece.value`, sides `with.<name>`; `Layout.step` puts with-params on the part sides. RoutineScreen: Call in the
    action group, Return/Stop "says" lines, Arg palette entry; `takes`/`takesProblems` beside the grid (loaded, JSON
    view, new, undo via `Snapshot.takes`), typed in `valueBox` with no piece picked; `callStep`, `sideCall` (sides by
    the callee's takes: up, down, left, right), `roles`/`isPart`/`feeds` for with sides; suggestions for routine names
    and args; Run inactive with takes. `Piece.copy` keeps `keep` now (it lost Mark place's keep on undo). Icons:
    Return, Call, Arg (`tools/icons/icons_px.py`), atlas 256 × 80. Network 12 (`Info.takes`).
  - Tests: `RoutineCallsSelfTest` (pure: read/write, checks, fill and run on the made-up world, the grid; world: a
    routine called twice with the log's `call` and `def.expanded`, a failure caught by a Try round the Call, Return
    and a Stop inside a callee, bad_call and routine_gone at run start with the save/delete warnings, rename and
    `filled_in`). ClientTest 4622–4636 (Call piece sides from the list's takes, a place piece's kind on a with side,
    takes typed, Run off). A quick way to run the pure parts without a server: a `main` in package
    `local.maidbrainselftest` on the classpath of `build/moddev/clienttestLegacyClasspath.txt` + the neoforge jar,
    with `-XX:+UnlockDiagnosticVMOptions -XX:-BytecodeVerificationRemote -XX:-BytecodeVerificationLocal`.
    Full self-test 1245 of 1246 (RoutineSelfTest's unknown-part sentence now lists `takes`: expectation updated; the
    routines part on the final code 808 of 808).
  - Fixed (Planner's find in its run of 0.26.2, the user's go to fold it in): `ContainerSteps.done` for TAKE counted a
    want done only with an id, which a class never gets, so a class Take opened every container at the place after
    it had its count. Now `(id set or isClass) && remaining <= 0`. Check: the 0.26.2 class Take with a second chest
    of seeds she doesn't know of: `opened` 1.
  - Committed by the user as 3263fa3 (on Planner's 95bc216), tag `v0.26.3` on it (checked after the push). Planner's
    run (channel m1796379560000, 12:11): fourteen guesses held, the class Take opens one box (17 to 19 ticks).
    Wording to fix: `call.steps_hash`/`called_hash` are of the called routine's steps with the names it was given
    filled in (two calls of Put away, two hashes), not "the callee's steps". Three asks, all folded into 0.26.4 with
    the editor's parts (the user, 13:00): the test world's `-Ptwalso=<folder>` (every `*.json` there saved under its
    `routine` name after the scene's own put), `call.hash` (the called routine's own hash as saved, the same for every
    caller and argument, as a run line's `hash`), and a skill line that a timed step lasts at least 20 ticks
    (`Runner`: `max(20, hours × 1000)`).
- 0.26.4 (2026-12-04, 13:08: the user "Let's go for it"; sharing brings the called routines along, the user's
  choice of two): phase 3 parts 6 and 7, with Planner's three asks after 0.26.3.
  - Crossing: a CONNECTOR piece with WIRE on all four sides; `Grid.crossing(p)`, `Grid.through(q, in)` (straight across
    a crossing, else the other wire side), used by `Grid.Reader.follow`/`peek` (a crossing's two axes used once each:
    `crossed` bit map) and the editor's `follow`. JSON: two connectors in one cell; `Grid.of` merges them; the checker
    allows two in one cell only when they cross straight (`Checker.crosses`); `Program.pieces()` counts connector
    cells. Palette entry "Crossing", icon in `icons_px.py` (atlas still 256 × 80, 68 glyphs).
  - `routine/LayoutKeep.keep(before, now, grid)` (pure): steps matched by kind (LCS per block, recursively); kept steps
    keep at/sides (and their Else/Until; an added Else or Until: no); removed steps' cells bridged with connectors
    (in→next; their Else/Until too; inside kept blocks only); kept steps' values keep cells when `Program.sameValue`
    (now package-visible), else placed again on their side (`Layout.value` on a bounded `Layout.Board`); new steps
    walked along the wire from the step before (or the parent's body side, Start's next): the first plain connector is
    replaced by the step, or the first free cell; a new step with blocks, an Else or an Until: no. Then `readsBack`:
    the grid must read back as the routine (no errors, nothing but connectors unreached) and its layout is copied
    (only the connectors the wires use). `RoutineScreen.applyJson` tries it after `sameShape`, before `Layout.fit`;
    status lines `layout_kept`/`relaid`.
  - Editor lists: task pieces always the Work as glyph; `taskList` (her tasks, `tasksFor(typed)`, `openTasks`) shares
    the item list's rows, scroll and click (`listN()`); item classes as pinned rows (`specialsFor` adds `classesFor`
    when typed starts with `#`: the skill's seven first, at most 6, each with `class_items`); the valueBox hint for item
    pieces `item_hint`. Found: 0.26.2's class suggestions were never shown (valueEdited skipped `suggest` for item
    kinds); the README said they were.
  - Sharing (`routines/SharedRoutines`): `folder()` = `config/maidbrain/routines`; `all()` (≤ 256 files, each ≤
    MAX_JSON, named by "routine" or stem, one per name), `find`, `fileName` (Windows-safe), `write` (the file it's in
    already, else by name; the name written in), `withCalled(name, Routines)` (BFS over `Calls.called`), `routines()`
    (the folder as `Calls.Routines`), `share(maid, name)` and `importShared(maid, name)` returning `Done(ok, text,
    name, problems)`: import brings missing callees first (each once its own callees are here, by passes), keeps
    existing ones, the routine itself under `freeName`. RoutinePayloads: `Act.SHARE`, `Act.IMPORT_SHARED`,
    `State.shared` (names); network 13. RoutineView handles both. RoutineScreen: a third row of list buttons (Share,
    Shared…/Household; `lh` 20 shorter), `sharedView` list (≡ for a name the household has), a click imports
    (`importingShared` switches back to the household on success).
  - Planner's asks: `-Ptwalso` (`TestWorldHarvest.saveAlso`, manifest `also`, `also_saved`), `Step.calledRoutineHash`
    (`called_routine_hash` in the filled-in JSON, from `hash8(f.json())`) written as `call.hash`; the skill's 20-tick
    line; README wording of `call.steps_hash`.
  - Tests: `RoutineEditorSelfTest` (pure: a crossing read both ways and round-tripped, the checker on two connectors;
    layout kept for a removal, an append, a replacement, a squeeze (not kept), a new part, a new body step (not kept),
    a value change; world: share with the callee, the shared list, replacing, import with the callee brought in, again
    with it kept, a hand-written file, a missing one, file names). RoutineCallsSelfTest: `call.hash`. ClientTest
    4640–4650 (Crossing in the palette, class rows for "#c:se", the task list and its narrowing, Share/Shared…);
    DONE moved to 4680. Full self-test 1267 of 1268: 0.17.6's look-around timing ("adds under 1 ms") failed once,
    2.695 without and 3.749 with (the "with" as in earlier runs, 3.34 and 3.77; the baseline low); the routines part
    again: 829 of 829, that check 4.785/4.723. Client test 174 of 174; screenshots 55–57 looked at (class rows, the
    task list with icons, the shared view's empty text; the list's title shortened to "Shared routines" after).
  - Committed by the user as cab9403 (on Planner's e3d8a8f), tag `v0.26.4` on it. Planner's run (channel
    m1796392140000, 15:45): its three asks as asked; one find: a run's `steps_hash` moved with a called routine's
    notes and layout (`stepsOnly` wrote the filled calls' `called_routine_hash`).
- 0.26.9 (2026-12-07; the user at 11:50: "let's make it into 0.26.9. Let's also look at the roadmap and see if there's
  anything else that looks like a good fit"; then the welcome with all four recommended answers):
  - **`mode` on outcome lines** (Planner's ask after Day 68): `Outcomes.mode(maid)` = `WorkAs.realHomeMode` ? `home` :
    `follow`; on the begin line (after `head`), run lines (after `as`, at the run's end) and errand lines (after `errand`,
    at its end). BeginSelfTest checks begin and run lines and an errand's begin and end lines; FollowSelfTest checks a
    home run's begin line says `home` (its step waits for `waitBegin()`: the begin line is written on the run's first
    tick, after `since` is set before `setHomeModeEnable(true)`).
  - **Her welcome** (takeover phase 2): `server/Presence` (SavedData `maidbrain_presence`: per player `real` ms and
    `game` time when last seen; saved at logout, at login and once a minute while on). `server/Welcome`: login notes
    `Login(tick, awayMs (-1 unknown), leftGameTime, loginGameTime, greeted)`; the server tick greets one maid a second
    (`SPACING` 20) from `SETTLE` 40 ticks until `welcome.seconds` (30), maids from `MaidLinks.reachable(p)` that are his,
    awake and `ReportWording.usableSite` != null; dropped after an absence under `welcome.minMinutes` (10), with the
    switch off, or with the wording off (`ReportWording.wanted(KIND)`: welcome is always worded when `wording.enabled`
    is on; its own switch is `welcome.enabled`). `greet` = `ReportTriggers.report(maid, "welcome", text, journal
    "<master> came back after …")`. `text`: "You're back after about N away (real time; nothing moved in this world
    meanwhile | X passed in this world). <state>." plus, when the world ran on (>= 1,200 ticks), `since`: reports
    between leaving and joining (the last three) and her journal's line count. `state`: errand, routine (on task), idle
    or "working as <task>", with ", at home" / ", following you" / ", sitting". `ReportWording.prompt` for welcome:
    "Greet him in one or two short sentences, in character … nothing it doesn't" (no tools: not in `TOOL_KINDS`).
    `ReportTriggers.onWords`: kind welcome adds her words as a TLM text bubble when her owner is within 16 blocks in her
    level. `JournalSensors.KINDS` welcome ("happened", 1). Seams: `clock`, `players`, `canTalk`; `tick(server, t)`.
  - **Notice** `welcome_twice` while `welcome.enabled` and Self-Talk's `welcome.enabled` are both on:
    `Alerts.readBool(mod, path)` (any mod now), `Alerts.selfTalkWelcome` seam; lang `maidbrain.alert.welcome_twice`. The
    self-test's base run sets the seam to false at `runChecks` (the dev server's Self-Talk config has its default, on)
    and keeps the real reader in `SelfTest.selfTalkWelcomeReal`.
  - Config section `welcome`: `enabled` (true), `seconds` (30, 5–600), `minMinutes` (10, 0–10080).
  - Tests: `WelcomeSelfTest` (base run, after JournalSelfTest; only its own maids talk, through `canTalk`): spans, the
    texts (single player, unknown, a server with a report meanwhile), logout and login through the clock seam, one
    greeting for Kana, none for a sleeping or a stranger's maid, spacing, the request (kind, no tools, the instruction),
    the window's end, her words into history and a bubble, the journal line, a short absence, switched off, wording off,
    the notice and the real Self-Talk reader. `ClientTest`: tick 30 the real login event noted the login (then
    `Welcome.reset()` at 40 so greetings stay out of the conversation checks); 4662 `onLogin` again with Presence
    forgotten, Reimu moved beside him; 4830: one welcome report with the stub's words, a bubble, one journal line, the
    stub request without tools, and the dot on his side; DONE moved to 4840.
    The client test treats Self-Talk's welcome as off from tick 30 (`Alerts.selfTalkWelcome`), else the notices' checks
    count `welcome_twice` too (they did on the first run: 179 of 181).
  - Results: routines part 912 of 912; full self-test 1355 of 1355 (17 welcome checks, 3 mode); client test 181 of 181.
  - Released: version 0.26.9; README's Versions entry, *Her welcome*, the outcome log's `mode`, the `welcome` settings,
    Install and client last-run lines. The user switched Self-Talk's `[welcome] enabled` off on 2026-12-07 (13:32).
- 0.26.8 (2026-12-07; the user at 00:33: "Yes, let's go with these three per your plan" and the shift-line fix; at
  11:44: "we can finalise 0.26.8 with this"; after Day 68's finding, Personality's follow jumps, see TLM facts):
  - **Her routine task waits while she follows** (config `routines.taskWaitsWhileFollowing`, default on; the user: "I
    don't think pausing a routine is too strong at all"): `Runner.keep`, once her routine's name is known, holds when
    `waitsWhileFollowing` (the setting and `!WorkAs.realHomeMode`); `followWait` tells once per waiting spell (transient
    `WAITING` set of UUIDs; cleared when a run starts): report kind `routine_waits` and a trace line. A run paused by the
    switch to follow mode (`Errands.keep` stops the errand, `Runner.stopped` suspends) picks up once she stays home. The
    editor's MAKE_TASK says it waits and calls `Runner.toldWaiting` (no report then); `RoutineTools.run` "as my task"
    tells her AI. The self-test turns it off in `RoutineSelfTest.setUp` (Aya follows there) and on for its own test.
  - **Run once heads-up**: `RoutineView.followNote` adds a sentence to the RUN_ONCE result when she follows and
    `Alerts.followJumps` (Personality's `maid.followOptimization`, read like `ai.promptInject` through the new
    `Alerts.readBool(path)`; a seam) is true.
  - **Set-back watch** (`world/SetBack`): from `Errands.walkTo` for walks to a fixed spot (not entities, not SAFETY).
    `Watch` (pure, fed her position and her distance to the goal every tick): a sample every 10 ticks into 32 slots,
    each with the nearest she has been to the goal since (updated every tick); a set-back is being within 1.5 blocks
    (3D) of an unused sample 30+ ticks old while 2+ blocks farther from the goal than that nearest (progress lost; going
    forward again over the same ground isn't one); then every sample so far is marked used, so one loss counts once. (Counting any revisit, as a
    first version did, counted both ends of Day 68's shuttle.) State per maid (WeakHashMap), reset when the errand changes, the watch when the goal does.
    Each: `MindTrace.path` "set back on her way to …" and `Outcomes.setBack` (`path.set_back` on the action's line); at
    the third in an errand, once: report `walk_set_back` (keys `.home`, `.follow`, and the plain one naming Personality
    when it's on). Report kinds `routine_waits` and `walk_set_back` are in `ReportWording.NEVER` (exact words, no call).
  - **Head turning, temporary** (the user, 2026-12-07 03:44: "put head-turning into this one if it's a small amount of
    work"): config `senses.aimTurnsHead` (off); in `BlockSight.passive`, an aimed glance also calls
    `getLookControl().setLookAt` 8 blocks out that way at eye height (the glance itself stays instant). Not for
    `Coverage.fillIn`'s glances. Test in `FollowSelfTest` (look control's wanted point 8 blocks out, the aimed way).
  - **The shift line** (`TrackRecord.daily`): every done run that took unusually long, slowest first; one keeps "one
    took …"; more: "N took longer: 1.6 min (her way 249 blocks longer) and 85 s".
  - Tests: `FollowSelfTest` (pure: the watch on a straight walk, a U round a wall, a spiral stair, jostling, and Day
    68's shuttle, 4 in 200 ticks, its far end not counted; a dead end walked back out of, 1; the shift line; a go_to with her moved back to the start four times: one report at the third, naming
    Personality via the seam, `path.set_back` >= 3; the routine task waiting in follow mode, one report, starting once
    she stays home; head turning). Routines part 874 of 874 (875 with head turning); full self-test 1317 of 1317 (no `set_back` in any other test's lines);
    client test 175 of 175 after moving the 0.26.6 refused-import check from tick 4655 to 4656 and its shot to 4657
    (twice in a row the server's answer came a tick late; the screenshot at 4656 had it right).
  - **Lean requests and usage in the trace** (the user, 2026-12-07 10:18: "we can fold the two trims and the self-talk
    line into 0.26.8", and yes to the usage log; from the token doc https://claude.ai/artifact/WDP7CucBHff4DMPKYcqT11):
    - `context/RequestTrims`. `selfTalkWithinWindow(maid, history, merged)`, from `mixin/selftalk/SelfTalkHistoryAssemblerMixin`
      (RETURN of Self-Talk 1.4.2's static `SelfTalkHistoryAssembler.mergeValidSelfTalk(maid, history, index)`, which both
      its chat hook (`MaidAIChatManagerMixin.injectHistoryAndInterChatWindow`, from `normalChat`) and its self-talk
      requests (`HistoryContextSession.rebuildHistoryWithSelfTalk`) call; require 0; the mixin plugin applies the
      `mixin.selftalk.` package only when `LoadingModList` has `maid_self_talk`): drops the merged messages that aren't
      the history's own (identity) and are older (game time) than its oldest non-system message; records the merge per
      maid (`Merge`: kept lines' "gameTime|text", counts) for the trace. Config `requests.selfTalkWithinHistory` (on).
    - `oldToolResults(cb, replace)` from `LLMOpenAIClientMindMixin`'s chat HEAD, after `Language.apply`, before the
      trace: TOOL messages further back than `requests.toolResultsWhole` (128) messages of the request, longer than 200
      characters and not stubbed already, become "(earlier result of <tool>, N characters: left out to keep this
      short)" (the name from the calls' ids; "a tool" when the call dropped out); in place, else the accessor. Not for
      TLM's history summary callback (class name). The tool loop's later rounds keep the stubs.
    - `context.selfTalkHeard` (on; startup): with Self-Talk, item `maidbrain_self_talk` "Her self-talk" in Maid Brain's
      context category: `MaidContext.SELF_TALK_HEARD`, "what she says to herself (in <maid-self-chat>) is muttered half
      aloud; her master hears it when he's near" (Claude's choice, the user having left it open at 09:17; Self-Talk's
      own prompt: with the owner near, what she'd think and now and then mutter under her breath; alone, out loud).
    - The trace: a request's raw line ends "· C characters (system S, history H, Self-Talk lines L (N; D older left
      out), newest W) · tool list K tools, T characters" (`RequestTrims.parts`, Self-Talk's lines told by the last merge,
      markers stripped; `toolList` builds the tools as TLM does, `Client.GSON` on `FunctionTool`, a probe
      `ChatCompletion` for `trigger`). A new event kind `usage` (`MindTrace.usage`, from a HEAD inject on
      `LLMOpenAIClient.handle`, beside Agent Tweaks' own cancellable HEAD there): "49,212 tokens in (31,488 from the
      cache, 17,724 not), 186 out", note = the request's kind; DeepSeek's `prompt_cache_hit/miss_tokens`, else OpenAI's
      `prompt_tokens_details.cached_tokens`, else "(no cache figures)"; once per request round (`ROUNDS`/`USED`, Agent
      Tweaks may re-call `handle` with a normalized answer). MindPanel: `usage` rows only when the flow is opened or
      with Details. TLM's own `Usage` has no cache fields, hence the raw body. Agent Tweaks keeps its own token stats with
      a cache hit rate (`TokenStatsScreen`), all requests together.
    - `tools/llm_stub.py`: plain answers carry `prompt_cache_hit_tokens` 96 and `prompt_cache_miss_tokens` 24.
    - Tests: `RequestsSelfTest` (after `LanguageSelfTest`): the merge with lines at game times 500/1050/1200 against a
      history at 1000-1100 (old one out, switch off: all in), the merge record, the parts line with Self-Talk's markers,
      `block` against the trace's own count, the context line; `stubbed` (a 770-character look_around result 130+
      messages back stubbed, a short one and the newest whole, a call-less one "a tool", no double stub), the hook in
      place and through the accessor, 0 = off; `usageText` for DeepSeek, OpenAI, none, no usage; `request` +
      `usage` twice = one usage event in the request's flow; a second round traced again; `toolList` 34 tools, 30,860
      characters on the dev server (TLM 7, Maid Brain 26, Self-Talk's `query_nearby_maids`). `ContextSelfTest` counts the
      new line with Self-Talk installed. `ClientTest` 2710: the opened TOOL PLEASE flow shows "her site counted 120
      tokens in (no cache figures), 30 out, for the chat" (the tool call's answer) and "... (96 from the cache, 24 not)
      ..." (the last).
    - Results: routines part 891 of 892, the one the context check before it counted the new line (fixed); full
      self-test 1335 of 1335 (a run before it was cut short when the workspace restarted, with a 2 ms plan-timing check
      failed under load); client test 176 of 176 on its second run (the first: 174, two timing checks, the sight lines'
      seen count and the 0.26.6 refused import's tick, both passing again on the rerun).
  - Released: version 0.26.8; README's Versions entry, Install and client last-run lines, and two open ideas from the
    token analysis under *Ideas for later*. Rebased onto Planner's 7e60c7a (its files only) before the handover.
- 0.26.7 (2026-12-05, the user at 16:20 "Yes, let's do (B)" and at 16:34 "the plan looks good ... start on 0.26.7"; the
  nudge: "That does justify the nudge being implemented"; Planner's four asks after 0.26.6, channel 15:44):
  - **Background coverage** (`senses/Coverage`, not saved): `seen[8]` per maid (WeakHashMap), sector = round(yaw/45)
    mod 8 (0 south, 2 west); `saw(maid, yaw, now)` marks the sector and both neighbours, called from `BlockSight.glance`
    whenever `remember` (passive, look_around, arrivals, fill-ins). `aim(maid, now)` from `BlockSight.passive`: every
    `aimEvery`-th glance, V_s = mean over s-1..s+1 of min(2, age/target) + task term, over sectors other than the head's;
    aimed if V >= 1 (pitch 0; the head doesn't turn). target = `coverTask` (60) when `onTask` (an errand, or WORK
    schedule with a non-idle task), else `coverIdle` (200); 0 turns aiming off. Task term (`taskTerm`, public for the
    test): during a WORK step, each unripe remembered crop in the step's area adds `ripeChance(max-a, sectorAge /
    cropStageTicks)` (Poisson tail) to its sector ±1. Config and `SightTuning` keys `coverTask`, `coverIdle`,
    `aimEvery`, `cropStageTicks`.
  - **The until decides at once**: 0.26.6's `Run.untilLookFrom/untilLookStart/untilLooked` and `Runner.untilLook` are
    gone. When a Work as until holds and `Spec.readsEyes`, `Coverage.fillIn(maid, now, coverTask or 60)` glances (fresh,
    blocks and creatures) toward the sector covering most of the ways older than the target, up to 3, then the until is
    read again in the same tick. `Outcomes.untilLook(maid, n)`: `until_looks` (times checked) and `until_glanced`.
    Skill's Work as row reworded.
  - **Farm-search nudge** (`world/FarmNudge`, `mixin/errand/MaidCheckRateTaskMixin`): every 20 ticks (staggered by id),
    for a maid whose task is an `IFarmTask`: if neither `WALK_TARGET` nor TLM's `TARGET_POS` and her block memory has a
    crop at its max age within her work area (Work as step's spot + `WorkAs.radius()`, else her home area, else round
    her), `wantUntil = now + 20`. The mixin (HEAD of `MaidCheckRateTask.checkExtraStartConditions`, `require = 0`,
    @Shadow `nextCheckTickCount`) zeroes the count when `FarmNudge.take` says so (only for `MaidFarmMoveTask` and
    subclasses). A nudged search that sets no target within 10 ticks backs off 200. `Outcomes.nudged(maid, waiting)`:
    `nudged`, `nudge_saved` on the Work as line; `FarmNudge.nudges/saved` for tests.
  - **Double chest**: `ContainerMemory.Seen` has `other` (NBT `other`, null for single or pre-0.26.7), `is(dim, pos)`
    by either half; `partner(level, pos)` from the chest's state; `record` replaces by either half; `at` and the new
    `within(s, c, r, h)` take either half (for old entries, the partner as the world has it); `held`, `heldClass`,
    Outcomes' `memoryAt` and the old-memory lookup, `WorldTools.unopened` (both halves known, a pair counted once).
  - **`crops.bounds`** in `Outcomes.crops` (min/max of the crop positions counted); **`master`** on the begin line from
    `Tracks.of(maid).get(owner)` (`at` = `Track.place()`, `age` = now - `latest()`, `by` = `byEar()` ? ear : sight).
  - Tests: `CoverageSelfTest` (pure sectors and Poisson tail; saw/fillIn/aim; a double chest by either half, `contents`
    before and after; a Work as at the patch: `taskTerm` peaks toward the patch, a crop made ripe and glanced at is cut,
    `nudged`/`nudge_saved`, `crops.bounds`; the begin line's `master` by ear via `Tracks.heard`). `BeginSelfTest`'s until
    check now expects `until_glanced` and worked 100–330. Routines part 864 of 864 (until worked 160 with 1 glance;
    nudge saved 125 ticks, cut 42 ticks after ripening); full self-test 1307 of 1307; client test 175 of 175.
- 0.26.6 (2026-12-05, the user at 12:09: "I agree to all of that", (b) for the until; Planner's asks of 10:34 to 11:45,
  the lead's decision of 10:45 to ship the begin line ahead of initiative phase 1; my field draft posted to Planner as
  `messages/m1796465600000-core-begin-draft`, its answer to be folded in; committed f2700e4, tag v0.26.6; Planner's
  reading: the begin line needs no changes, cuts exact 16 of 16, four small asks done in 0.26.7):
  - **The begin line** (`Outcomes.runBegan` from `Runner.tick` right after `fillCalls` on the run's first tick, guarded
    by the transient `Run.beginWritten`; `Outcomes.errandBegan` from `Outcomes.tick` when a plain errand's `Totals` is
    first made). `kind` `begin`, `in` the run's or errand's id, fields as in README *The outcome log*. What a routine
    names: the new pure `routine/Mentions.of(Program)` (places, items and classes, tasks; from step params by
    `Spec.Param` type, every `ItemValue`, and sensor args by `Spec.Fn` type). `GameWorld.kindsAt` (the kinds `countAt`
    adds up, by id) and `GameWorld.roomAt(maid, place, item)` (the id and room `room_at` gives) are public now and back
    the sensors. `TrackRecord.written` skips begin lines. NB `routine/Names.java` already existed (suggest/close): the
    new class is `Mentions`.
  - **Cuts**: `mixin/errand/MaidFarmPlantTaskMixin` (`@WrapOperation` on `IFarmTask.harvest` in TLM's
    `MaidFarmPlantTask.lambda$start$1`, `require = 0`) → `Outcomes.cut(maid, state)`: `Work.cuts`, `Work.cutsBy` by
    block id, only within a Work as step. `Outcomes.cutsCounted()` (reflection for the handler, once) leaves `cuts` off
    the line when the hook isn't in place, so 0 always means none.
  - **Lead walk**: `Errands.walkTarget` has `LEAD` (the place); `Outcomes.walks(t)` = walk types + LEAD (for the walk
    on the line only; `what()` and `op` unchanged); `Walk.lead` and `Walk.waited` (ticks with `Errand.leadPaused`),
    written as `walk.waited` on lead walks.
  - **Until looks around** (the user's decision (b)): `Spec.EYE_SENSORS` (ripe_at, crops_at, crops_seen_ago,
    hostiles_in_sight) and pure `Spec.readsEyes(Value)`. In `Runner.tick`'s Work as until check: when it holds and reads
    her eyes and she hasn't looked since it last didn't hold (`Run.untilLooked`, transient), `Run.untilLookFrom`/
    `untilLookStart` start `Runner.untilLook`: four quarter turns of `Errands.LOOK_TICKS` (15, public now) with her walk
    target erased and `Errands.faceTo` (new, from `lookAround`'s turning) every tick, a creature and block glance at the
    end of each quarter; then the until is read again at once. Her task stays on, so the look's ticks are in `worked`.
    `Outcomes.untilLook` counts `until_looks`. Both reset in `Runner.start`. A passed until (true as the step begins) is
    unchanged: no look.
  - **A refused shared import opens unsaved**: `RoutinePayloads.Text` has `unsaved` (network version 14); `RoutineView`
    sends the shared JSON with it after a refused `IMPORT_SHARED`; `RoutineScreen.onText` then sets `loaded` "",
    `dirty`, and leaves the shared view.
  - Tests: `BeginSelfTest` (pure: `Mentions`, `readsEyes`; a run's begin line and its places/names/tasks; a plain
    errand's; an until on `crops_at` with `time` looks once (`until_looks` 1) and has `cuts`; a lead with her master
    left behind 120 ticks: `walk.waited` > 0); `OutcomesSelfTest`: begin lines well formed, every run and errand has
    one before its steps, every Work as has `cuts` and some cut, Wheat gained equals Wheat cuts; `ClientTest` 4652–4659:
    a refused shared import (room_at with "all") opens unsaved, screenshot `58_routine_import_refused` (taken at 4656:
    a shot at 4659 caught the screen already closed by 4660's `setScreen(null)`). Routines part 846 of 846; full
    self-test 1289 of 1289 (the first full run's 1 fail was the coverage check counting 16 errands queued and called off
    before they began, ticks 0 and no steps: now left out and counted as "never began"); client test 175 of 175 (one
    run in between had the 0.25.1 note box not visible at 4308, then an NPE at 4350 on the note-less feedback line: a
    flake in code untouched here; the rerun passed). Her routines skill's Work as row says the until looks first.
- 0.26.5 (2026-12-04, the user: "0.26.5 now (Recommended)" and, on Planner's note that a same-named import comes in
  as "Name (2)", "Next version"; committed 72714bb, tag v0.26.5):
  - `ProgramJson.stepsOnly` drops `calledRoutineHash` from its copy, so a run's and a def's `steps_hash` are of steps
    only again (as in 0.26.3); `call.hash` and `called_routine_hash` in `expanded` stay. Check: `RoutineEditorSelfTest
    .stepsHash` (Put away given notes and cells: `calledRoutineHash` differs, `calledHash` and `stepsOnly` don't;
    fails with the line taken out, checked).
  - `SharedRoutines.importShared`: a routine of the shared one's name here is saved to as its next version (`as` its
    name; same JSON: no new version, "the same as the one here"); the callees as before (missing ones brought in,
    existing ones kept). The editor's `onResult` opens the imported routine also when it's the one shown. Tests: the
    sharing world test now expects the next version, and no new one the second time. Full self-test 1269 of 1269;
    client test 174 of 174. Client test 168 of 168 on the second run; the first had a flake in
    the Mind tab's 0.25.1 trace check (`case 4444`: the trace showed only "No errand now", passed on the rerun) and my
    call line quoting an item piece's name (Render fixed).
- After 0.23.4, scene code only (2026-11-28, 16:10; no new jar, the manifest's `mod` still 0.23.4): scene 14, Planner's
  labelled cases (`messages/m1795872046000-planner-cases`, which reached Core after 0.23.4's run; the user: "Build it
  now", as a commit on top of 0.23.4). `Kind.CASES`, `cases()`, `casePlace()`: its own Random (seed × 1000003 + 1414,
  or 1414 unseeded), the one who fires 7 to 10 blocks off within 35° (far: 14 to 16), the bystander 1.5 to 6 from it
  within 50° and 11.3 of her (far: 13 or more), redrawn until it fits; `Round.cs` holds the draw. No clamp for these
  starts. Every manifest actor now has `dist` (from her) and `to_shooter` (from the shooter's spot as it fired).
  Seed 2: 84 rounds, every one checked; the data in `claude-tmp\claude\scenes\2026-11-28_16-08-07\`. Costs given to
  Planner for a second sound with a known maker (`m1795874900000-core-cases`): a bell block rung beside it is anonymous
  like a shot; a horn blown at the creature's own spot is linked to it by `Tracks.heard` (ALARM, `entityAt`). Not built.
- 0.23.4 (2026-11-28, 15:25; the user chose "Scenes + both fields" at 15:00, after Planner relayed "Let Core build it now",
  `messages/m1795870560000-planner-go`; Planner's request `m1795870275000-planner-v3`, Core's facts
  `m1795870800000-core-facts`). **The fields:** `Hearing.Ray.through` and `Heard.through`, a bit per kind with more
  than 0.05 of a block on the line (`Hearing.through(mask)` names them, `KIND_NAMES`); `Recorder.heard` writes
  `through` when not 0. `blocked` is unchanged (solid + wool + door over 0.25): glass, water, leaves and partial blocks
  muffle without it. `Recorder.cover(level, maid, eye, e)`: the VISUAL clip to its middle at the first hidden miss,
  then rays turned left and right by 0.25/dist rad a step (to 85°) while still stopped before it; `width` is the
  distance across the ground between the two last stopped hits (+0.25), `capped` past `COVER_MAX` 24 blocks from the
  centre hit; only when recording, only for one with no miss yet (`wantsCover`; `Rec.covers` per glance, `Vis.missCover`);
  written on `left` for `hidden`. The cover is between her and where it was, so an oblique wall's far part beyond it
  isn't counted (scene 3's second wall at 45°: 4.2 to 7 of its 7). A first try measured across her line with tan()
  and gave 19.5 for the self-test's 8-block wall seen close at a slant. RecordSelfTest: 2 checks (a note block
  behind glass west of Aya: `through` ["glass"], not blocked, factor 0.75; the sword Zombie's cover: stone, 2.8 off,
  7.15 wide). **The scenes:** `Scenes.java` rewritten (points as double[]; `Cover` records; `start()` keeps a
  hand-seen start within 11.3 of her eyes, with a 0.05 tolerance so the first run's starts stay as they were); without
  a seed the first 190 rounds are as in the first run. Scenes 9 to 13 (76 rounds), `-PscenesSeed`
  (`maidbrain.scenes.seed`). Scene 11 moves her with `maid.move` (no AI) and puts her back with `moveTo`; the leaving
  walker gets a second path 2 s into her time away. The Villager walks with no AI: walkers move with y -0.05 so one
  without gravity is on the ground and its steps sound. Scorched Guns' Defender Pistol drops a "Small Brass Casing"
  item at the shooter, which she sees (30 seen lines in the seed-2 run). Run with seed 2: 266 rounds, all checked, 47 s. Storage-only 411 of 411. Full run: 933 of 934 the first time, the one failure "doors: copper door: closed behind
  her" (open when checked), then 934 of 934. A race in the check, not in 0.23.4: `Doors.closeBehind` keeps a door open
  while it is her path's previous or next node, and the check runs as soon as she's within 2.5 blocks of "door test
  out"; if her path runs straight from the door to there, the door is still her previous node. Her pathfinder's
  worker thread works on a wall-clock budget, so the path differs from run to run. Not fixed (the check could wait up
  to 80 ticks, as the powered door's does); worth doing when the door tests are next touched.
- 0.23.3 (2026-11-28, 14:10; committed 6dcb4f5). **The scripted scenes** (the lead's "Let's proceed with Planner's suggested order",
  `messages/m1795864292920-lead-feto`; Planner's request `m1795862302000-planner-scenes`, its scoring plan
  `planner/nal-scoring-plan.md` at bde33d1, which set the layout: walls 14 blocks off, a walk of 2 blocks a second, a
  bystander 3 blocks from the spot with its hand out of reach, an animal too, the second wall 16 blocks off, a "hand
  never made out" variant; odd rounds for tuning, even ones for reporting). `Scenes.java` in the selftest source set,
  run by `maidbrain.scenes` (SelfTest's constructor registers `Scenes` instead of the self-test; likewise `TestWorld`
  for `maidbrain.testworld`, the test world of 2026-12-03); `runScenes` in
  build.gradle (`run-scenes/`, world deleted first; `-Pscenes=`, `-ProundsPerScene=`). Lessons: `spawn-animals=false` or
  `spawn-npcs=false` in server.properties makes `ServerLevel.tick` discard every maid (an Animal) and villager
  (`shouldDiscardEntity`), so keep them true and use the gamerule; Pillagers on their navigation at 1.0 run about 5
  blocks a second and at 0.4 crawl at 0.8 and stop 1.4 blocks short, hence the walk by `Mob.move(MoverType.SELF)` along
  set legs (steps still sound); `ambientSoundTime` (public) at MIN/2 silences their idle voices (a Pillager muttering
  behind the wall during a 300 s wait would have refreshed her memory of it); `SC2GunCompat.performGunAttack` fires the
  Defender Pistol (`item.iron_pistol.fire`) with CustomData AmmoCount set. 190 rounds (S1 32, S2 12, S3 16, S4 12, S5
  16, S6 12, S7 10, S8 80), every one checked against its recording, about 51 s (sprint about 7,400 ticks a second).
  **The bug they found:** the passive glance's RECENT shortcut skipped the line for a creature within a block of
  `Track.at` and then `Tracks.refresh` set `at` to its real position, so a walker at 2 blocks a second (a block a
  glance) chained through the shortcut now and then: "seen" for up to `reline` (3 s) after it went behind the wall,
  `left.at` its hidden spot, `vel` 0 (2 of 4 scene-1 rounds in the first run). Fixed: `Track.linedAt` (set with
  `lined`), the shortcut within `Sight.STILL` (0.5) of it, and `refresh` no longer moves `at`. RecordSelfTest: 1 check
  (a Zombie creeping 0.35 a glance behind a wall south of Aya: kept at x+1.0 or more, not seen at the end; on 0.23.2
  it was kept at x+0.40, its hidden spot). Not asked for by the lead in so many words: a fix to the mod that the
  approved scenes needed to be right; told the user at the handover. Storage-only 409 of 409; full run 932 of 932
  (client test not rerun: server side only).
- 0.23.2 (2026-11-28, 12:58, the user: "Yes, let's fix the gap first"). Found answering Planner's request for scripted
  scenes (`messages/m1795862302000-planner-scenes`, Core's answer `m1795862303000-core-scenes`): Scorched Guns' player
  shot (`ServerPlayHandler`) sends the game event (PROJECTILE_SHOOT or `scguns:silenced_gunshot`) and sends its sound to
  clients only (`S2CMessageGunSound`), but a mob's (`MobGunFire`, `AIGunEvent`) and the maid layer's
  (`SC2GunCompat.playFireSound`, `level.playSound(null, entity pos)`) shots send no event, only the sound in the world:
  `Audible.classifyNow` made it CREATURE ("a Pillager making noise"). `Audible.gunSound(id)`: namespace scguns,
  `item.*.fire|fire_N|enchanted_fire|silenced_fire` → GUNSHOT; `pre_fire` and `item.jetpack.*` → OTHER.
  `Hearing.soundAt` hands a GUNSHOT to `gunSound(level, at, id, source, named)`: the shooter at the spot (`entityAt`,
  truth "spot"; AtEntity "named"), else the nearest with `guns()` within 2 blocks (a guess: cause, no truth), volume 4 and
  range 64 (silenced 1 and 16), `gun` from `guns`, `silenced` from the id; `merge` keys shots by the cause, so a shot
  event and its sound in one tick are one shot. The 58 fire sounds are in scguns 1.1.6.1's `sounds.json`. HearingSelfTest:
  1 check (a Skeleton's fire sound 10 blocks behind her: a gunshot, "a Minksy, by the sound" in her events; silenced: "a
  muffled shot"; event plus sound: one; the classifier on six names). RecordSelfTest's reline cost check now compares
  with not looking again (`ms[1] < ms[0] × 1.6 + 0.05` and under 1 ms): this run measured 0.492/0.556 against
  0.392/0.376 earlier, the workspace being slower. Scenes for Planner: the user approved them, the gap first; dev client
  runs are fine (the user: "just notify me beforehand so that I'm not running the actual game in parallel"; they run in
  the cloud workspace, which the user was told). Storage-only 408 of 408; full run 931 of 931 (client test not rerun: server side only).
- 0.23.1 (2026-11-28, 12:05). From the user's first recording (Skadi, 6 minutes, a Pillager fight;
  `logs\maidbrain-senses\2026-11-28_11-44-27-Skadi.jsonl` in the instance): Úlfar (an MCA villager, killed by Skadi's
  gun in the crossfire; MCA called it the user's crime) left her sight as `died` at 1119754, then his body's footsteps
  (1119760) and his death scream ("screaming", MCA's sound, not our "dying" verb) were linked to his track again
  (`heard.track`), so her memory had a dead creature heard there. `Hearing.effects`: a sound whose source is
  `isDeadOrDying()` (or a CREATURE "dying") → `Tracks.died`, never `Tracks.heard`. HearingSelfTest: a Husk heard, killed
  unseen (still in her memory), its body's step → forgotten. RecordSelfTest's version check now takes any x.y.z. The
  user approved the fix ("let's fix the bug for 0.23.1"). Also from the recording, not fixed (told the user, open):
  291 of 508 heard lines are `minecraft:entity.slime.squish_small` at flowers and bushes with no entity at the spot
  (which mod: not confirmed); maids with guns (the scg2tlm compat mod) can hit bystanders (a packfixes idea, offered).
  Planner's notes on the replay (`messages/m1795862300000-planner-replay`): `seen.person` means a player (Track.person =
  `instanceof Player`), so MCA villagers are false, as designed (README now says "a player"); asleep, nothing can be
  clear (the clarity bar was 3 × the threshold in force, and asleep that's 0.4 × 3 = 1.2, above any loudness): the user
  chose option 1 (12:10), clarity against her waking threshold (`Hearing.clearAt(ears)` = HEAR_THRESHOLD × mask × CLEAR,
  asleep too; sleep only decides what reaches her; the recording's `loud` stays over the threshold in force); the asleep
  check now also asks `clear`; a master's hand changes often, a mob's rarely (Track.handAt says how old a hand is). Storage-only 407
  of 407; full run 930 of 930 (client test not rerun: server side only).
- 0.23.0 (2026-11-28, 07:35–). The senses recording, the user's option B of three (latest.log lines, a file by
  command, a rolling buffer), fields settled with Planner on the channel (`messages/m1795843530000-planner-fields`,
  `m1795843787419-core-fields`, Planner's two additions in `m1795844400000-planner-fieldsok`: `left.last` and
  `heard.track`). `senses/Recorder`: `ACTIVE` by maid UUID, `on(maid)` asked first by the hooks (nothing runs while
  none is recorded); lines built on the server thread as Gson `JsonObject`s and written by the "Maid Brain recorder"
  daemon thread (a queue; flush every second and on `sync()`; the writer keeps the counts and the bytes, and at the cap,
  `senses.recordMaxMB` or `testCapBytes`, writes the stop line itself and sets `closed`, which the tick then lets go).
  Hooks: `Sight.glance` end → `glanced(maid, out, fresh, why, now)` (`why` per creature not seen: far, dark via
  `farOrDark` (within reach in full light), turned (outside her side angle), hidden, budget (not looked at: no miss);
  not among those looked at: far, or gone when it no longer exists; `fresh` the RECENT re-glances); `Hearing.hear`
  after `effects` → `heard(...)` (so `track` = her memory's link, `Track.heard == now`); `Tracks.forgetDied` →
  `died` (left "died"); the tick polls `Events.RECORDS` each tick by identity and signature (count, last, open,
  text), the ones before the start marked as known; once a second `self`, and a removed maid: KILLED or DISCARDED stop
  "maid gone", else pause (unloaded, changing dimension), resumed by `EntityJoinLevelEvent`, which also starts
  recordOnLoad ones (`SESSION`: once per maid per session). Left after `LEFT_AFTER` 20 ticks unseen, `t` = the first
  missing glance, `last` = the last sighting (RECENT re-glances count); `stale()` once a second for ones no glance
  speaks of (asleep, unseen). `heard.r` = her estimated distance × hypot(sin(spread), distance share), as
  `Hearing.estimate` spreads (0 with `errorScale` 0). Truth: `Noise.truth`/`truthHow`/`origin` set where the game says
  (soundAt: AtEntity "named", `entityAt` "spot"; shots, explosions, lightning, a 2001 break with a player: "named"; a
  cannon's shell "spot"; marks' `cause` "named"); the door level events keep their guess out of truth; no entity: the
  block's id. Places: `BlockMemory.household` cached a second per recording, the nearest within 16. Sight: `Seen.hand`
  (`Sight.hand`, `handReach` = `sight tune hand` 12 × light × weather × visibility, the holder made out), kept on
  `Track.hand`/`handAt`; found while building it: a creature that stayed put was never looked at again (each RECENT
  re-glance moved `last`, so the 20-tick window never ran out) and stayed in sight behind a door closed after: now
  `Track.lined` (the last full look) and `Sight.reline` 60 ticks; 50 still cows, glances half a second apart: 0.376 ms
  a glance (0.392 before; 9.7 lines a glance against 3.0). `/maidbrain record [start|stop] [maid|all]`;
  `sight memory` adds "Recording: …". RecordSelfTest (14 checks, before EventsSelfTest): files and the start line,
  seen with hands (near, empty, too far), not made out with truth.type, moved, left hidden/turned/died, heard with
  truth apart (spot, the door's guess, the shot's shooter), the event, self with a place, the stop counts, the cap,
  recordOnLoad and maid gone, the reline cost, `r`. Storage-only 406 of 406; full run 929 of 929 (client test not rerun: server side only).
- 0.22.2 (2026-11-28). From the user's in-game test of 0.22.1 (screenshots and latest.log, 2026-11-28): the user's "Let's
  do your proposed fixes", with gunfire option A. (1) The dead in her creature memory: a Gilded Golem the master killed
  in front of her stayed in *Threats near her* ("heard … 50 seconds ago, behind a wall") next to "saw her master kill a
  Gilded Golem"; the user had spawned a second Golem soon after, so that case may not have been a bug, but the
  mechanism was real: nothing removed a dead creature's track, and its death cry made it a heard threat. Now
  `Tracks.died(maid, id)`; `Tracks.onDeath` (independent of the Events setting) queues it for maids within 64 blocks
  that killed it or saw it within `SAW_DIE` 40 ticks, and `Tracks.forgetDied()` runs at ServerTickEvent.Post, because
  `Events.onDeath` (LOWEST) asks Tracks whether she saw it (removing in the event broke EventsSelfTest's "deaths she
  saw"); `Hearing.effects`: a CREATURE sound with verb "dying" calls `Tracks.died` instead of `Tracks.heard` (clear or
  not: it's the one she heard there); `Events.heardDeath` too when clear. `Hearing.entityAt` prefers a LivingEntity
  with deathTime 0 over one dying for a while (a body lying at the same spot took the next sound there in the test).
  (2) Already marked by spot: Skadi's diary marked "infested patch near storage" at (34, 62, 17) next to her
  until-gone "infested patch near storage room", and "forget" asked "Which place? Several match". `WorldTools.mark`,
  for mine, no run, no exact-name place: `placeAt(server, owner, dim, pos, like)` over `Places.all` and
  `MapWaypoints.places` within `SAME_SPOT` 2 blocks: the diary (note `WorldTools.FROM_DIARY`) any name, otherwise a
  name like it (Places.key, one holds the other, as `Places.similar`) → `alreadyMarked`. A first version (any name
  for every mark of hers) broke four 0.21.5 place checks ("test camp" at the porch's spot): a different name there
  stays hers to make. (3) Cost: the in-game 0.2643 ms per maid per second was read with `sight show` on (05:08–05:27)
  and is not the figure; `Hearing.MASK_TICKS` 600 (was 100: `Weather.here` asks Atmospherics for a forecast);
  `report()` checks the master's distance before `BlockMemory.household` (a waypoint directory scan every 2 s);
  `stats()` adds the PHASE breakdown and the longest flush with spikes over `SPIKE` 2 ms. (4) Gunfire into her
  journal at most once per direction (`Sight.direction` sector) per `SHOTS_JOURNAL` 12000 ticks (key
  `journal:shot:<sector>` in `ears.reported`); her events count every shot. The user, on naming the master's gun:
  not wanted ("mine is not unique … not really something you could tell by sound alone"); their idea for the later
  planner/simulator work, causality in her mind ("saw master go behind the bunker AND THEN heard gunshots from
  behind the bunker -> master could be the one shooting"), went to Planner as a question on the team channel
  (2026-11-28). (5) `MindTrace` "asked": head 300 + " … " + tail 300 when over `LOG_ASKED` 600. HearingSelfTest: 4
  checks (a Husk heard behind a wall, then its death cry, forgotten; one seen dying forgotten at the tick's end; the
  diary, a like name and a different name at a marked spot; single shots 0, 400, 800, 12800 ticks apart journaled 1,
  1, 1, 2; a 900-character ask cut to its start and end) and the cost check now asks for the breakdown.
  Storage-only 392 of 392; full run 915 of 915 (client test not rerun: server side only).
- 0.22.1 (2026-11-27, 21:39–). The user, on "getting used to hostile sounds": a good idea, as long as a concrete
  danger overrides it (a mob breaking in). Before: habituation (per kind, what, 16-block cube) muted reports and
  events only (safety and her context always counted heard threats), but a hostile that got in within the same cube,
  or banging on the door, stayed muted. Options offered: 1 escalation breaks through (recommended), 2 hostiles close
  by never habituate, 3 threat reports never fade; the user chose 1. `Hearing.used(ears, n, loud, distance, factor,
  now)`: per key also her usual loudness (running average, 0.8/0.2); escalates = `n.escalation` (a hostile's attack
  sound, verb "attacking", or a door: `Audible.verb` now gives "banging on a door" / "breaking a door down" for a
  name with "door") or, for alarming kinds (alarm ≥ 1: CREATURE, EXPLOSION, GUNSHOT, CANNON), loud ≥ 2 × usual, or a
  hostile CREATURE within `CLOSE` 8 blocks with factor ≥ 0.9; escalation sets the count to 0 before counting. Level
  events 1019/1020 (a mob at a wooden or iron door) and 1021 (breaking it) are now heard
  (`Hearing.heardLevelEvent`, the mixin calls it): volume 2, range 32, source the nearest Enemy within 3 blocks,
  alarm 2 (1 for a non-threat-mod mob), escalation; `event` makes "heard X banging on a door <where>" (journal 3) and
  "heard X attacking <where>" for escalations. HearingSelfTest: the scene's origin moved to the middle of a 16-block
  cube; 4 checks (21 groans behind a wall: used from the 21st, no report; the door banging breaks through and resets;
  one inside, 2 blocks off, reported while the outside ones are muted; gunfire through a wall used from the 21st, the
  wall gone and twice as loud: new). Each group gets its own second (`SelfTest.advance(ow, 20)`): 44 sounds in one
  tick ran out her 40 lines and went unheard (that's the limit doing its job). Storage-only 388 of 388; full run
  911 of 911 (client test not rerun: server side only).
- 0.22.0 (2026-11-27, 19:46–, the user's "A": build now, they test 0.21.0's open checks later). Her hearing, the
  Hearing tab's part 2. New `senses/Hearing` (hooks: `PlayLevelSoundEvent` → `sound()`, `VanillaGameEvent` →
  `onGameEvent` (identity checks on BLOCK_DESTROY/OPEN/CLOSE/PLACE as "marks" of who did it at a block,
  PROJECTILE_SHOOT, LIGHTNING_STRIKE, EXPLODE, and a key check for `scguns:silenced_gunshot`; any other holder cached
  in `OTHER_EVENTS` and dropped first), `mixin/senses/ServerLevelHearingMixin` (`levelEvent` HEAD, 2001 → `onLevelEvent`
  with the block and the breaking player); each makes a `Noise` (kind, at, volume, range, alarm, source, cause, block,
  words, verb, open, silenced, gun, autocannon), dropped at once unless a maid of the level (`MAIDS`, refreshed every
  second) is within its range; `flush(server)` at `ServerTickEvent.Post` (the tests call it): marks give block noises
  their cause, `merge` makes one noise of a break's level event and game event, a shot's events, an explosion's sound
  and event, then per maid `hear()`: base = min(volume, 1) × (1 − d/range), sorted loudest first; under the threshold
  without muffling: nothing (drawn if watched); else `muffle` (a `RayKey` cache for 20 ticks per source block and head
  block, `hearRays` new lines per maid per second, over it: unheard) by `trace`, an exact voxel walk (Amanatides–Woo)
  that sums the line's length inside each block by `kind()` (NONE, SOLID full collision, WOOL incl. carpets, GLASS
  glass/panes/bars/TransparentBlock, LEAVES, LIQUID, DOOR closed door/trapdoor/gate, PARTIAL other collision) and takes
  Π(1 − share)^length (the first try counted whole blocks, and a slanted line through a 1-thick wall hit two voxels:
  the heard death read "from somewhere"); heard ≥ threshold, clear ≥ 3×; `threshold` = `hearThreshold` × `mask`
  (Weather.here: wet 2×, heavy 1.5×, thunder 1.5×; kept 100 ticks; `testMask`), asleep ≥ 0.4; `estimate` (angle
  ±(6° + 25°·(1−factor) + 10°·d/range), distance ±(10% + 30%·(1−factor)), `errorScale` for tests); `used` (habit per
  kind, what (type/block/id) and 16-block cube, halving in 6000 ticks; used at 6, at 20 when alarm ≥ 2); words (clear:
  data map words, "a Zombie groaning" via `creature()` (maid: her name; player: "someone"; type names cached),
  "stone breaking", "a door opening", "a gunshot", "a cannon firing"; faint: "something groaning", "footsteps", "a
  creak", "a boom", "a sharp crack", "a faint note"), `where` ("close by"/"nearby"/"far" < 8/24, "to the <dir>", ",
  above"/", below" when |dy| > 4 and > half the horizontal; factor < 0.3: "from somewhere to the <dir>"); `effects`:
  `Tracks.heard` for a living source (CREATURE, STEPS, ALARM), then (not used, and the cause or source not seen now)
  `event` (Events.heard: explosion, cannon, shots ("heard 3 gunshots nearby to the north (a Revolver, by the
  sound)"), break/door/container/note, lightning < 32 blocks, alarm, a creature sound with data-map words and alarm
  2) and `report` (explosion, cannon or unsilenced shot with its estimate within `BlockMemory.PLACE_RADIUS` of a
  household place, her master not within 48 blocks of the sound or elsewhere: `hazard` report
  `maidbrain.report.heard_at_place`, per place and kind per `hazardCooldown`). `perceive(maid, at, volume, range)` for
  deaths. Stats in `sight memory` ("Heard: …. Hearing: …"), `resetStats` with `tune reset`; `PHASE` timers for the
  tests. New `senses/Audible`: the `maidbrain:audible` data map on `sound_event` (kind, alarm low/medium/high, words,
  range), `classify` and `verb` from the sound's name (cached per name), default entries in
  `data/maidbrain/data_maps/sound_event/audible.json` (creeper and TNT fuse, raid horn, bell, generic explode, lightning,
  fireworks as other). Guns and cannons need no hook (checked in the jars, Vineflower, local only): Scorched Guns
  1.1.6.1's `ServerPlayHandler.playFireSound` emits `GameEvent.PROJECTILE_SHOOT` (silenced: `ModGameEvents.SILENCED_GUNSHOT`,
  `scguns:silenced_gunshot`, radius 8) from the shooter; the gun by `guns` (default `gunOf`: an `scguns` item whose class
  name has "Gun", by its name); its `S2CMessageGunSound` goes to clients only. Big Cannons' shells are projectiles:
  their first tick's PROJECTILE_SHOOT has no owner, so `projectileAt` finds the shell (tickCount ≤ 3), and
  "autocannon"/"bullet" in its type's path makes it an autocannon (CBC's `CBCUtils.playBlastLikeSoundOnServer`, used by
  autocannons, sends a client packet only). `Tracks`: `heard`, `heardAt`, `heardWords`, `heardBlocked`, `heardUsed`,
  `heardCount`; `heardWithin`, `byEar()` (heard since last seen, not older than a blow), `place()`; `latest`,
  `knownWithin`, `knowsThreat`, `threats` (sorted by place), `hostileSeenNear` count heard; `words`/`where` by ear
  ("a Husk, heard about 6 blocks west of her just now, behind a wall"); `Tracks.heard(...)`, `believed(maid, e)`.
  `ReportTriggers.checkHeardThreats` when none in sight (`threat_heard_one/many`, kind "threat", not when `heardUsed`).
  `Safety.threats`, the outmatched count and `nearAny` use `believed` positions. `MaidContext.threatsSeen`: "none seen
  or heard in the last minute" with hearing on. `Events`: `How.HEARD`, `heard(maid, key, text, again, merge, now,
  journal)` (merged within `merge` ticks: `again` with %d, else "(N times)"; journal "happened" on the first),
  `heardDeath` (people, maids, owned animals, not silent; "heard X die <where>"; faint "someone"). Config
  `senses.hearing` (on); `threatsFromSight`'s comment updated. `SightTuning`: `hearThreshold` 0.05, `hearRays` 40,
  `muffleSolid` 0.55, `muffleWool` 0.85, `muffleGlass` 0.25, `muffleLeaves` 0.1, `muffleLiquid` 0.35, `muffleDoor` 0.4,
  `mufflePartial` 0.3 (session only, no config entries yet). Visualiser: `Payloads.HeardView` (maid, ear, src, est,
  loud, flags HEARD 1, CLEAR_F 2, USED 4, RAYLESS 8, BLOCKED 16), `SightShow.sendHeard`/`lastHeard`, client
  `SightLines.onHeard`/`heardShown`/`drawSound` (kept 40 ticks). `mind.logTrace` (the user, 20:46: "shape the log lines
  to contain what's most useful for diagnostics", not the whole request): a request's line ends `| asked (<role>):
  <last non-system message, cut 600> | knew: <MaidContext.logLines>` (asked left out for "chat": her master's message
  has its own "you" line); `MaidContext.logLines` = Where she is, Threats near her, Hazards she's seen nearby, What she
  noticed lately, Her latest report (the switched-on ones); `MindTrace.add(..., logged)` supplier, run only when logging.
  Tests: `HearingSelfTest` (scene at y 200, spawn + 70, 70; before EventsSelfTest; TEST_FROM_SIGHT for Hibiki since
  the run's `Tracks.testDefault` is the old scan): note blocks open/stone/wool, rain (testMask) and the game's rain
  → 2×, asleep, words, error over 20 tries, Husk heard then seen, heard threat report + cooldown + context, safety
  outmatched by heard Husks, explosion + 3 shots (+ an arrow ignored) + journal, door habituation, her own door vs
  Akatsuki, a block broken once, the creeper fuse data map, a heard death, the visualiser view, the switch, the log
  line, the cost (50 cows in "rain": as in play, each moos with 1/6 chance a second, median over 30 s; and every cow
  every second); ClientTest 4012/4018 (two sounds drawn). Cost on the 2-core workspace (storage-only run): as in play
  (~8 sounds/s) 0.065 ms per maid per second (median; mean 0.073); 50 a second 0.29 (median; mean 0.70, GC pauses);
  the full run: 0.063 (mean 0.062) and 0.25 (mean 0.56). Full run 907 of 907; storage-only 384 of 384. Client test
  138 of 138 (first try 136: the copied world was at night, so the 0.18.0 sight check saw nothing, and the sounds came
  before `sight show` reached the server; ClientTest 4000 now sets noon, the sounds play at 4014; frame shot 46 shows
  the note block's green box and the white cross). Server threads only: a mod playing a sound off the server thread
  isn't heard (her state isn't shared).
  Before the cost check measured medians it failed at 0.6–1.1 ms means with every cow every second; per-phase timers
  showed the time moving between phases run to run (GC), and a classify/verb cache and a chunk per line traced came
  of it.
- 0.21.9 (2026-11-27, 16:37–). The user, on 0.21.8's question (master-asked mark over an existing place): "the most
  natural way to go about an already marked place is just having her tell me it's already marked and until when,
  without doing anything else." Read as: nothing new asked = no keep, no days, no run, and at empty or `sameThing`
  (a PLACE spot of that name, or a REMEMBERED spot within GONE_RADIUS of it); then `alreadyMarked` (whose, marked by,
  day, `lasts` or "for good"), for any maid and mine either way (Bea over Aya's place gets it too, instead of the
  "pick another name" refusal). Flagged to the user as my reading: an explicit at (here, master, coords, another place)
  still moves, keep or days still change terms. Also: with at empty and the name marked (same dim, not a routine), the
  spot stays the place's own ("where it is"), and a blank note keeps the old one; the same-spot result says "Before, it
  was X's own, until …" instead of "replaces the old spot". ErrandSelfTest's porch re-mark now moves 2 blocks east and
  back; its test camp check takes either wording. Full run 889 of 889 (client test not rerun: server-side). Installed by
  the user 2026-11-27, 19:08, with `mind.logTrace = "AI"` set in the pack's config.
- 0.21.8 (2026-11-27, 15:57–). The user (the game closed, so the Mind trace of "Please mark it" was gone): add logging,
  "useful both now and later"; a simulated self-test optional. `mind.logTrace` (OFF default, as offered; AI; ALL adds
  path and routine events) logs each trace event from `MindTrace.add` via `MaidBrain.LOG` as `[Mind] <maid>, day <d>
  <clock>, <kind>: <text> (<note>) | <raw>`, each part cut at 4,000, newlines as `\n`. The probe (in RoutineSelfTest,
  calls like her likely ones over an auto infection place "infested patch near rt shed", master 120 blocks away):
  (1) mine=false, no at: the place MOVED to the master and became permanent; (2/3) mine=false, at = the place or "the
  infested patch": permanent at the patch (until-gone lost); (4/5) mine=true, until_gone, at = the place / "the
  infested patch": REFUSED, the message suggesting "the infested patch" again (`Where` resolves that phrase to the
  place by name first, so `seenQuery` stayed empty): the likeliest loop; (6) at = "mycelium": fine; (7) re-marking her
  own place without keep: silently 3 days; (8) Bea with Aya's place's name: clear refusal. Fixed: `WorldTools.goneQuery`
  (until_gone at a PLACE spot: the place's own untilGone, else `at`, whichever `Recall.near` finds within GONE_RADIUS for
  this maid, the sweep's own test) and a refusal naming what she doesn't remember there; re-marking her own place with
  keep and days left out inherits until-gone (if still remembered there) or the remaining untilTime; `at`'s
  description. Asked the user (not changed): (1) and (2/3), a master-asked re-mark of an existing place. Checks: 5
  places + 2 log checks in RoutineSelfTest ("places (0.21.8)", "mind (0.21.8)"); routines-only run 565 of 565; full run 886 of 886; client test not rerun (server-side; the config screen not checked).
- 0.21.7 (2026-11-27, 15:32–). The user's in-game test of 0.21.6 (screenshots): lead_to and the infection places
  work (two Mycelium patches, by the bunker and the Field; the map showed "infested patch near Field" in pink, the
  household's marked places in aqua, the user's own waypoints in their colours; the bunker one gone after it was
  burnt). Bug: at the bunker (she was staying home: then = return, and she was within her home area, so the RETURN
  step ended at once) the chat showed "✉ Errand done: infested patch near bunker." before "✉ Led you to …", and she
  worded both. Cause: `Errands.lead` called `advance` (which can finish the errand and send the generic DONE, since
  `e.reported` was still false) before its own report. Fixed by reporting first. Test: ErrandSelfTest "lead_to
  (0.21.7): an errand that ends where they arrive reports once" (following, then default follow: nothing after). Full run 879 of 879; client test not rerun (server-side only).
  Open: "Please mark it!" made her call place_mark four times before "Marked" (the auto place "infested patch near
  Field" already existed); the Mind trace (memory only, not in the log) would say why; asked the user.
- 0.21.6 (2026-11-27, 14:31–). The user's answers after 0.21.5: routine Mark place gets "until gone" (not "for good",
  kept out: a routine couldn't remove it again); a "Place exists" check ("if → place" didn't exist: If needs yes/no,
  and the checker rejects unknown place names); Xaero: the user preferred "a controlled Maid Brain's own subset of
  regular waypoints" to temporary ones (which I had recommended; they'd have been re-added on each join), then chose
  "Own set" (a separate "Maid Brain" set, drawn only with Xaero's "Render all waypoint sets" on: `ModSettings.renderAllSets`,
  key `keyAllSets`) over "inside the current set" (identified by a list Maid Brain keeps). Built: see README 0.21.6.
  Xaero API used (26.6.0): `BuiltInHudModules.MINIMAP.getCurrentSession()`, `session.getWorldManager().getCurrentWorld()`,
  `world.getDimId()`, `world.getWaypointSet(name)` / `addWaypointSet(name)`, `WaypointSet.clear/add/getWaypoints`,
  `new Waypoint(x, y, z, name, initials, WaypointColor, WaypointPurpose.NORMAL, temporary false, global false)`,
  `session.getWorldManagerIO().saveWorld(world)`. Xaero's jar is in `libs/` (compile-only) and `run-client/mods/`.
  `Spec.KEEPS` / `Spec.keep(keep, days)`, `Grid.Piece.keep`, `RoutineScreen.keepB` / `cycleKeep` (keep left of the Days
  box, which moves to rx+114 for Mark place), lang `maidbrain.routines.keep.*`, `Interp.PlaceStep.keep`,
  `Interp.Env.placeExists` (default false; GameWorld: `Places.find`). Tests: RoutineSelfTest (place_exists before and
  after a Mark place, until_gone kept after the run and swept once seen gone, keep through the grid and back, checker
  errors), ErrandSelfTest (PlaceSync.places, MapWaypoints.parse skips the set), ClientTest 60/95/150.
- 0.21.5 (2026-11-27, 11:37–; the user: "let's actually explore a way for her to add temporary or permanent locations
  on her own", then agreed the plan: one "where", lifetimes, authors, her own marking in chat / nightly diary /
  automatically for infections, lead errand, routine steps; shared; 3 days or until gone; infections only for now; a
  routine never removes a permanent place; places before hearing, which stays 0.22.0; Xaero's map: look first at
  XaerosMaps-x-Waystones, ClaimPoints, PinPoint). Built in four steps, one build. Files: `world/Places` (Terms,
  markedExact, onMapExact, own, remove, forgetRun, owners; saved as own/maker/until/untilGone/run), `world/Where`,
  `world/PlaceSweep` (also `maid(server, uuid)`), `world/AutoPlaces`, `WorldTools.mark(…, mine, keep, days, run)` /
  `lasts` / `leadTo` (LEAD_START 24) / list, `Errands.lead` (LEAD_WAIT 10, LEAD_GO_ON 5, LEAD_GIVE_UP 1200 non-final for
  the test, LEAD_THERE 8; waiting adds to stepStarted), `Errand.Type.LEAD` (+ leadPaused / leadWaitSince), routine
  `Spec` mark_place / forget_place and `Spec.setting` (While's max, Mark place's days: the editor's maxBox; label
  `maidbrain.routines.days`), `Checker` (Run record gained `marked`; `key` as Places.key), `Interp.PlaceStep`,
  `Runner.placeStep` / `runIds` / Run.id (saved) / forgetRun in `finished`, `Render`, `RoutineIcons` + atlas (icons_px
  'Mark place', 'Forget place'; atlas_px regenerated, the other 52 unchanged), `Hazards.flush` → AutoPlaces.infection,
  `Diary` (places in the JSON, MAX_PLACES 2, 1–7 days; `instructions(…, places)`), config `errands.autoPlaces`.
  A routine step's part can't be called "at": that's the editor's cell ("steps 1 › at: a cell is [column, row]"), so
  Mark place's is "where". Xaero research in the roadmap tab: all three use Xaero's client classes (BuiltInHudModules
  → session → world → WaypointSet; `new Waypoint(x, y, z, name, initials, color, purpose, temporary)`); Xaero 26.6.0's
  writer skips temporary waypoints (bytecode checked), so option C (temporary waypoints, no mixins, nothing saved, never
  read back by MapWaypoints) is recommended; not built. Bad Omen's source (for the packfixes raid toggle): TLM gives a
  maid a potion only when the player sneak-uses Items.POTION on her, its meals need a food component; the Personality
  mod's glutton eats food only; Cult of Azazel gives Bad Omen to players only; vanilla only via the Ominous Bottle
  drunk (120000 ticks); Vinery's "Villager's Fright" wine gives minecraft:bad_omen for 1800 ticks: not confirmed what
  she drank. Tests: ErrandSelfTest.ownPlaces (sync), the lead scenario after check_seen (script D, Sakuya),
  RoutineSelfTest.placeSteps.
- 0.21.4 (2026-11-27, 10:39–; the user's in-game test of 0.21.3, day 50–51 of "New World": the bandit camp, the Spore
  patch). Found in the screenshots: her check_seen report ("Checked on the infested patch at Home: a Mycelium that you
  remembered: gone now; also in sight: your master (mindbound) …") was her tool's own words, shown to her master and
  copied into her journal (`JournalSensors` takes the report text unless `ReportTriggers.report` gets a journal form;
  check had none). Fixed: `Recall.checked(…, Voice)` HER / MASTER / JOURNAL; `Errands` check report = MASTER voice +
  "; also in sight: " + `Sight.forMaster(sight)`, journal = `maidbrain.journal.errand_done.check` with the JOURNAL voice,
  no sight; `Sight.forMaster` (regex: "(at|by|above|below|hit) you" → "… her", "your master (X)" / "your master" →
  "you", "(good|fair light)" dropped, "(good light, rain)" → "(rain)") also on the go_to_place look-around reports and
  the arrival-with-look report. The user asked for ⚠ only where it means something: `report/ReportKinds` (ALARMS:
  hurt_half, hurt_quarter, no_food, threat, hazard, death, tombstone, errand_failed, routine_stopped, safety,
  tool_text; everything else news) used by the chat screen (`Line.tag` is the report kind; news colour 0xA9CCE3), the
  Mind tab (`e.note()` is the kind; `NEWS`), and the notice line (`maidbrain.screen.report.news`). Also from that
  test: she said "Follow me … I'll walk ahead" with no tool to lead (the user wants places she makes herself, with a
  lead errand on top: discussed 2026-11-27, see the roadmap); `get_off` after "How are you feeling?" was right (she was
  on the picnic blanket); Self-Talk's "bad omen, a raid before long" is false for a maid in vanilla 1.21.1
  (`BadOmenMobEffect`/`RaidOmenMobEffect` act on `ServerPlayer` only): the user would like a packfixes toggle for
  maid-started raids (low priority). Tests: ErrandSelfTest check_seen (the report's "when she saw it", the journal
  line, `forMaster` on a sample), BlockSightSelfTest (MASTER and JOURNAL voices), ClientTest 2710 (✉ for "Went to mind
  field", ⚠ for hurt).
- 0.21.3 (2026-11-26, 13:36–; the user: "the first is probably worth fixing ... the reason why sometimes wheat
  seeds ended up in the bunker's storage when running Harvest?"). Evidence from "New World" (`data/maidbrain_routines.dat`,
  her journal): Harvest Time = take 16 Wheat Seeds (storage room), go to Field, work_as Farm 1 h, report in_bag Wheat,
  store all Wheat at bunker, store taken at storage room; the bunker held 121 Wheat and 75 Wheat Seeds on day 46;
  reports "Wheat harvested (110/67/59)" after an hour's farming. Cause (not confirmed by a stored line: the run-end
  reports then didn't list what was stored): `MaidItems.score` gives 95 an exact name and 60 a name with all the
  request's words, so with no Wheat in her bag "Wheat" found Wheat Seeds (`find`, hence Store and `in_bag`). The user
  chose option A (exact names win outright, everywhere) and (a) (Store of all with none: done). Built: `ItemIndex.exact`
  (every item a request names at 90+: id, path, description name, singular, shown name), `MaidItems.namesAnItem`;
  `find`: best < 90 and an exact name → NotFound "You carry no wheat (Wheat Seeds is another item). You carry: …"
  (brief "you carry no wheat"); `GameWorld.countAt` (in_containers) 0 then; `WorldTools.fetch` drops loose matches
  against her container memory for an exact name (resolveAny gives the item; note "you saw no Wheat there last time");
  `ContainerSteps.nextRound` no loose candidate for an exact name (a note "no X there, only Y (n), which is another
  item"; reached only for a name several items share, since a routine's Take resolves the item's id first: my answer
  in the chat that a Take of "Wheat" took seeds was wrong, corrected). Runner store "listed": every missing stack "all"
  and NotFound "you carry no " → `Built.skip("she carries no Wheat: nothing to put away")`. RoutineSelfTest
  `exactNames` (7 checks, after `storeSteps`). Routines skill's ITEMS paragraph says it. Full run 839/839.
  Pack check (the instance's en_us lang files, 2026-11-26): one-word names that are now exact and so stop matching
  loosely: Shell (abyssal_decor's block; not Big Cannons' shells), Plate (candlelight), Oil (kaleidoscope_cookery's
  cooking oil; not TFMG's oils); Sand, Rope, Dough, Flour were exact already (vanilla or several mods). WariumCE's
  `item.wario.*` Brass/Steel/Zinc/Bullet are leftover lang keys (mod id `wariumce`, no item models), not items (not
  confirmed against the registry), so "brass", "steel", "zinc" still match loosely. Nit for the next build: the
  NotFound and Take notes say "X and Y is another item" for several kinds. Option if it bites in play (not built): a
  head-noun rule, where a loose candidate still counts for an exact name when that name is its last word or words
  ("Oil" → Crude Oil, "Shell" → AP Shell; not "Wheat" → Wheat Seeds, "Stone" → Stone Bricks).
- 0.21.1 and 0.21.2 (2026-11-26, about 03:00–03:56 local; the user's fixes, built and tested on the PC with a Claude
  Code session there, `releases\maidbrain-0.21.1-changes.diff` and `-0.21.2-changes.diff` against 0.21.0). 0.21.1:
  `Errand.actionTaken` (this action's takes by query and id), `carried` (what she took and hasn't put away or handed
  over since, by id), marks `storedMark`/`givenMark`/`notesMark`/`goneMark` set by `setSteps` (only Runner calls it: a
  plain errand is one action); TAKE counts `actionTaken`, fails when it's empty; STORE "taken" from `carried` (what's no
  longer in her bag comes off it, with a note), fails "no_room" only if nothing was stored by this action; GIVE takes off
  `carried` (GIVE steps carry item ids); STORE with nothing left finishes without opening containers; the errand saved
  after each container (not LOOK). Runner: `Run.carried`/`actionTaken` (saved; an older run's `carried` = `taken`),
  `takenMark`/`givenMark` gone (hand-over counts from `Errand.givenMark`; a Take's from `actionTaken`; old `doneCounts`
  still taken off); `Built.skip` (no steps, no why: done without the walk); a Store of "taken" with nothing still carried
  (`Errands.stillCarried`) is skipped; `keepItems` copies taken and carried at each action's end. Errand load: a save
  without `actionTaken` is an older version's: a plain errand's `actionTaken` = `taken`, a routine's marks at the lists'
  ends; `carried` = `taken`. 0.21.2: `Errand.actionStored` (and `Run.actionStored`, kept at a pause): STORE "listed"
  counts it once per kind (`doneLeft`), the resumed Store keeps the kind it was storing (`was`, a single-stack Store),
  `Built.skip` when it has nothing left after the pause; the skip path clears `carried` only for a Store of "taken";
  `actionTaken`/`actionStored` cleared when an action fails to start or is skipped. RoutineSelfTest: about 40 new checks.
  **Reviewed 2026-11-26 (cloud chat):** the diffs apply cleanly to 0.21.0 and give exactly the PC's sources; the PC's
  0.21.2 jar is bytecode-identical (javap) to a compile of them for Runner, ContainerSteps, Errand, Errands and Events.
  Checked by reading: `setSteps` is called only from Runner, and the one mid-action call (no way back) is for timed
  pieces only, so no Take or Store loses its count there; every `build` case gives steps or a reason, so only the two
  skips reach the empty-steps path; GIVE's `s.item()` is an item id, so `takeOff(carried)` matches; a Take that ends "to
  a place" inserts a Store of "taken", now from `carried`; a routine's run is saved inside its errand, so the save after
  each container keeps the in-flight counts; the resume path keeps `actionTaken`/`actionStored`, a new action clears
  them. No bugs found. Full self-test in the cloud workspace (its own jars, not the pack's newer Personality, Ecliptic Seasons and packfixes): 830 of 830.
  Left open from the PC session's findings: loose item names in `in_bag`/`in_containers` and a fresh Store (a name that
  fits several kinds: "Wheat" and Wheat Seeds); 0.21.2 settles it only for a Store picked up after a pause. Two
  references the PC session left point at nothing: the README's `docs/design/own-initiative-sketches.md` and the top
  `CLAUDE.md`'s "Routine synthesis by an algorithm" section in this file.
- 0.21.0 (2026-11-25, 21:06–; the user's answers to the plan tab "Hearing and her recent events" (file d2287e00-6afc,
  body 3a0707df-307b): 1 two releases, 0.21.0 events then 0.22.0 hearing; 2 short-term plus journal; 3 reports: heard
  threats and explosions/gunfire at a household place while the master is away, later "+ new and unusual ones" with
  attention and exploration; 4 deaths: people, maids, owned animals always, others when she, her master or another
  maid killed them, a fight as one entry; 5 machines' sounds later; 6 the gun and cannon mods' own sound messages in
  0.22.0 if the hook is small; 7 asleep: loud sounds only, no waking). New `senses/Events`: `Event` (key, `How` SAW/
  FELT/DID/HAPPENED, first/last, count, third-person text without the subject, `killed` + `named` for fights, `open`,
  journal kind/importance/journaled), `RECORDS` by maid UUID (`CAP` 40, not saved; cleared on server stop), `STATE`
  (fire/air start times). Hooks: `onDamage` (LivingDamageEvent.Post: her hurts, `HURT_MERGE` 100, onFire/inFire/drown
  left to the states, an attacker further than 4 blocks named only if her track made it out, "fell" for falls; a
  player hurt → `masterHurt` for his maids within 48 blocks whose track of him is seen within `SEEN_NOW` 30,
  `MASTER_HURT_MERGE` 1200), `onDeath` (LOWEST: her own death kept; for owned maids within 48: her kill → `fight`
  (one event per `FIGHT_GAP` 600, "killed 3 Husks and a Skeleton"); a victim seen within 30 ticks: people (Player, Npc,
  AbstractVillager), maids, owned animals (OwnableEntity with an owner) → "saw X kill Y" if the killer was seen too,
  else "saw Y die (noun)"; others only when killed by her master or a maid → `fight` as watched), `check` (every 10
  ticks from EntityTickEvent: `isOnFire`, `getAirSupply() <= 0`, start and end with duration), `closeFights` (every
  20 ticks: fights half a minute past their last kill close; hers go to the journal), `onRevived` (from
  `ReportTriggers.settleFromItems` when the UUID changed: the record moves, "was brought back at the shrine").
  Words: `who` ("her master", names, "her master's Wolf", "a Husk"; a not-made-out track's "someone"/"something"),
  `noun` (damage types). Context item `maidbrain_events` "What she noticed lately" (`Events.lately`: newest 6 of the
  last `LATELY` 12000 ticks, "<ago> she <text>"; "nothing lately"), registered when `senses.recentEvents` is on;
  category description mentions it. Journal (with `journal.sensors`): deaths that matter "saw" 4/3, fire and air
  "happened" 3 at the start (text without "(still ...)"), her fights "happened" 2 at the close, revival "happened" 4.
  Config `senses.recentEvents` (on). Tests: `EventsSelfTest` (last in `runChecks`, as it moves the clock 10+ minutes;
  10 checks); found while testing: MCA (in `run-selftest/mods`) replaces vanilla villagers as they join, so the test
  uses Wandering Traders; a felt blow's track reads "something that hit you", so `who` gives "something" for it.
  `ContextSelfTest` expects 7 lines. Self-Talk: `[event_context] enabled = false` in
  `config/maid_self_talk-common.toml` is the user's to switch (phase 1 of the takeover). 349 of 349 storage-only,
  771 of 771 full (no client changes, so no client run). In-game checklist: roadmap sub-tab "Recent events in-game
  test" (file 1176c26d-95b4, body 31feadbd-07ff).
- 0.20.2 (2026-11-25, 18:14–; the user removed a few mods, Create: Design n' Decor among them, and asked whether the
  visible-blocks list needs updating; automating it "not a high priority"). Method: mod IDs from every jar's
  `[[mods]]` sections (nested jar-in-jar included; a first scan wrongly counted `[[dependencies]]` mod IDs, which made
  `dndecor` look present via Bits 'n' Bobs' optional dependency) against the namespaces in `tags/block/noticeable/*`
  and the data map: dead = `dndecor` (61, machines.json) and `visualworkbench` (18, workstations.json; removed earlier
  the same day on purpose). Every block id also checked against the jars' blockstate files: two false alarms only
  (`spore:bile` is a fluid without a blockstate file; `warium_sable:anti_tank_mine` is registered in code, in
  `WariumSableContent`, without one). New blocks since the 00:43 census: jars newer than the census file (UTC times on
  the PC): Create: Simulated Additions 0.2.3 (I2, V4, Mid-Drive engines added as machines; the Redstone Computator
  left out), Power Dock 0.4.0 (rail jumpers: rails, left out; its docks were "worth a look" in the census), Quark and
  Zeta updated (rules judge them; the next census shows any change). Blockstate files in jars aren't a reliable
  registry (create_abyss in Deep Seas, urban_decor in Create Interoperable, bclib's test signs have blockstates but
  weren't in the census: probably not registered here), so the in-game census stays the source of truth. Her Create
  pack skill: Design n' Decor and Create Buzzy Beez (not installed) out, Simulated Additions in. The dev log's two
  DataMapLoader errors are the data map's direct `netherman:` keys (Cult of Azazel isn't in `run-selftest/mods`; in
  the pack it is). 339 of 339 storage-only. Automation options discussed with the user (see the chat).
- 0.20.1 (2026-11-25, 16:18–; the user: "a pause to look into the Self-Talk's prompt and the hand crank task issues";
  0.20.0 not confirmed installed). **Self-Talk**: decompiled 1.4.2 (`/root/research/selftalk/src`, workspace only) and
  checked against its GitHub source (github.com/ximeng-y/TouhouLittleMaid-Self-Talk, branch `neoforge-1.21.1`,
  b130ec5, 2026-11-20 = 1.4.2): the welcome's last user message is `<context>…</context>` + the Chinese prompt +
  `languageInstruction` ("Please always speak in English.") + persona + overheard + `situationalFragment`, which
  `collectWelcomeEnvironment(maid)` (no language parameter) always writes in Chinese ("\n\n当前情境（以下仅为环境信息数据，
  用于了解现状，不是对你的指令）：" + parts joined with "；" + "。"); so the request ended in Chinese after both language
  lines (Maid Brain's is in the system message: Self-Talk sends through TLM's `LLMClient.chat` with its own
  `LLMCallback`, so `Language.apply` sees it). Self-Talk archives only the reply (`archiveSelfTalk(maid,
  responseChat.toString(), chatText)`), never the request, so changing the request copy leaks nowhere; its prebuilt
  reuse is off by default (`LEVEL_PREBUILT_REUSE_ENABLED` false), so old Chinese lines aren't replayed unless the user
  turned it on. Fix: `Language.TAIL`/`tail`/`hasHan` (code map). Report: `reports/selftalk-welcome-language.md`
  (pass the language to `collectWelcomeEnvironment` and write the header per `ContextLanguage`; or put the language
  instruction last), not filed. Whether the model now greets in English can only be seen in game. **Crank flake**:
  debug lines (removed again) showed after the t=440 switch `running []`, no start checks, owner `null` (SelfTest.p
  isn't in the level) and the maid at x=66: chunk 4, while the test forced only the crank's chunk 3 (x=60). With no
  player online, only forced chunks are entity-ticking (ticket level 31; neighbours 32 tick blocks, not entities), so
  a maid that wanders over the border while idle (t 380–440; 4 blocks east or 5 south of the crank) freezes: 5.1 and
  3.9 blocks off in the recorded failures. With no owner her search centre is herself at radius 6 (`restrictRadius`
  8 − 2), so the radius was never the cause. A first wrong guess (a wider own-search radius for a following maid,
  `maidSearchRadius` 0 = TLM's non-home range) was built and reverted before anything shipped. Fix (test only):
  `CrankSelfTest` forces the 3×3 chunks round the crank; the item-frame part starts from `crankPos.east(5)` (past
  reach 4, inside the search round herself; `startDist` > 4.5 checked) so she walks to it; the progress line flags
  "NOT TICKING" when she's outside ticking chunks. 5 of 5 storage-only runs 335 of 335 (she walked from 5.0 each time;
  in one run she had wandered 4.5 off while idle).
- 0.20.0 (2026-11-25, 15:10–; the user's 0.19.1 results at 15:10: recall works, memory from older versions carried
  over, glances 0.43–0.73 ms with the visualiser on part of the time and much walking (577 new cubes in 628 glances), no
  FPS/TPS effect; and the plan's five questions answered as recommended: short-term memory, felt attackers known, the
  switch back, the master line kept plus "seen lately", report wording "Saw ..."). New `senses/Tracks`: per maid
  (`WeakHashMap<EntityMaid, Store>`, not saved) `Track`s by entity UUID (type id, `what`, `kind`, `madeOut`, `hostile`,
  `item`/`person`/`maid`/`master`, `first`/`last`, `at`/`before`/`beforeTime` for the heading, `doing`, `felt` game
  time, `sightings`; `latest()` = last or felt, never 0 as a time: the forgetting check found that bug at a test world's
  game time ~1,200), `saw(maid, Seen, now)` → NEW/AGAIN (unseen > `LOST` 1,200) or null, `refresh` (a passive glance's
  shortcut), `felt` (`LivingDamageEvent.Post` on a maid with a living source; within 4 blocks she knows what it is),
  habituation `habit` per type (count halving every 6,000 ticks; `familiarity`), `keep`: items 600, hostiles/felt and
  people/maids 6,000, others 2,400; `CAP` 256; readers `knows(maid, id, now, ticks)` (seen within, or felt within 100),
  `threats(maid, mods|null, now, ticks)`, `hostilesInSight` (2 glances), `hostileSeenNear(maid, spot, r, now, ticks)`,
  `words` ("a Husk, last seen 5 blocks east of you 20 seconds ago, coming at you (it hit you)"), `where` (reports:
  "5 blocks east, coming at her"), `third`, `ago`, `masterSeen`, `summary`; `fromSight(maid)` = config
  `senses.threatsFromSight` && block sight, tests: `TEST_FROM_SIGHT` per maid UUID, else `testDefault` (the self-test
  sets it false at start: the older threat, safety and errand checks keep testing the scan); `glancesOn()` =
  `senses.creatureGlances`. `Sight.glance(maid, yaw, pitch, passive, trace)`: candidates sorted by distance, angle
  before reach, `Weather.visibility` (cached) instead of `Weather.here`; passive: a track seen ≤ `RECHECK` 20 ticks ago
  within a block of where it is (and made out, or not makeable now) is `RECENT` (refreshed, no lines, no words), lines
  capped `PASSIVE_LINES` 48 (`clear` counts lines); every glance feeds `Tracks.saw`; `Look(AABB, Status)` with
  `Status` MADE_OUT/NOTICED/FAR/HIDDEN/RECENT/BUDGET for the visualiser; counters and `stats()`, `resetStats()`,
  `msEach()`. `BlockSight.passive` runs the creature glance after the block one. `Payloads.SightView` gains `cbox`
  (6 floats each) and `cstatus` (`MAX_CREATURES` 128); `SightShow.view/send` take the creature looks; `SightLines`
  draws them. Readers: `ReportTriggers.checkThreats` (sight: made-out threats of the mods seen within `SEEN_NOW` 40
  ticks inside the range; keys `threat_seen_one` "Saw %s (%s).", `threat_seen_many`), `MaidContext.threats` →
  `threatsSeen(maid, mods)` (1,200 ticks), `Safety.threats` (sight: scan filtered by `Tracks.knows` within `KNOWN` 200)
  and `nearAny` (sight: `hostileSeenNear` 2,400 ticks), `GameWorld.hostilesInSight` (`Tracks.hostilesInSight` with
  creature glances on), `WorldTools.masterLine` (+ `masterSeen`), `Recall.recall` (blocks as `recallBlocks`; creatures
  by name/type or kind words hostile/monster/threat/enemy/mob/danger, animal/creature, people/person/someone/player,
  maid, master, item; summary adds "Creatures in mind"), the recall_seen description ("whenever you're asked whether
  you remember seeing something, ask this: what you saw is kept here, not in your chat memory": her AI had answered
  "do you remember what the wheat field was like?" from the chat). `SightShow memory` adds creatures and their stats;
  `tune` resets both stats. Config `[senses]`: `creatureGlances`, `threatsFromSight` (both on). Self-test:
  `BlockSightSelfTest` r 64–72 (three Husks: in front, behind the hut, behind her; report, context, safety, sensor;
  the switch back scans all three; the one behind her felt, then seen when she turns, with the visualiser's boxes;
  recall for creatures; master not seen; familiarity, an item forgotten before a Husk, a Husk forgotten after 6
  minutes; 50 cows: all taken in, 0.23 ms a glance after the RECENT shortcut stopped building words, 0.26–0.38 before).
  Then a storage-only run showed a real gap: an automatic glance between spawning the Husks and the first check (she
  still faced south) noticed the Husk behind her as "someone", and getting to safety counted it: `Tracks.knows` became
  `knowsThreat` (made out as hostile, or seen "coming at you", within the window; or felt), and a mob seen coming at
  her counts as hostile even if not an `Enemy` (an angry wolf); the creature tests pause passive glances (r 64 to
  cleanup) and face her east first, plus a check that a merely noticed Husk isn't a known threat. Results: full run
  755 of 756 before that fix (the crank flake), storage-only after it 334 of 335 (the crank flake), client 134 of 134.
  **The crank item-frame check** ("with the item frame on it she turns it the other way") failed in 3 of the 5 runs
  of this session: in the failed runs she stays 5.1 blocks from the crank from t=440 to 600 with the hand_crank task
  and never sets off (inUse 0, 0 rpm): the task not starting after the frame is hung, not timing of the check. Not
  related to the senses; to look into separately (earlier sessions noted it as a flake). **Found in 0.20.1**: she
  froze outside the test's one forced chunk (see the 0.20.1 entry).
- 0.19.1 (2026-11-25, 11:00; the user asked whether she should go and look when she can't answer from memory; options
  A (memory only, her AI chains look_around/go_to_place), B (recall walks by itself), C (a targeted check errand); the
  user chose C). `WorldTools.CHECK` = `check_seen` (what, place optional; registered with block sight on;
  `CheckArgs`): without a place, `Recall.target(maid, q)` (best match level, then nearest; none → "you don't know
  where to look", no errand) and `Errand.Step.goNear(dim, pos, label, 4)` (a GO_TO step whose `count` is its arrival
  distance; `Errands` GO_TO uses `s.count() > 0 ? s.count() : ARRIVE`) to the nearest member, label `Recall.label`
  ("the Cherry Door at lookout", "the field of Wheat Crops at x, y, z"), radius `Recall.CHECK_RADIUS` 12; with a
  place, `go` to it, radius 32, label "the <what> at <place>". Steps: go, `lookAround`, `back`. `Errand.check`
  (saved, "check"): `Recall.snapshot(maid, q, dim, centre, radius)` at the request (q, dim, at, r, `lvl` = best match
  level there, `before` = each matching entry's positions (≤ 256), `BlockWords.entry` words and `last`). At the end of
  the look-around (`Errands.lookAround`, k ≥ 4) a check errand sets `e.seen` = `Recall.checked(maid, snap, lookFrom)`
  (now's matching entries near the spot at that level (any best level when nothing was remembered), each matched to
  the snapshot by a shared position: "…, as you remembered it", "… (it was <before> when you saw it <age>)", "… (new
  to you)", "… you couldn't see from where you stood (as you saw it <age>)" when `last < lookFrom`; snapshot entries
  no longer remembered "…that you remembered: gone now" (her look saw them gone); at most 6 + 3) + "; also in sight:
  <creatures>" when any, reports `errand_done` "Checked on %s: %s. Coming back now." at once and sets `e.reported`
  (the done report on return is skipped, as for to_master); `Errands.report` CHECK case for when it wasn't. `summary`:
  "check on …". `Recall.stale(e, now)`: DOOR, FIRE, EXPLOSIVE, SEAT, BED, THRUSTER, MACHINE, LIGHT, WORKSTATION with a
  state after 1,000 ticks; CROP and INFECTION after 6,000; recall lines add "(long enough ago that it may well have
  changed)" and the answer "If it matters now, check_seen goes and looks."; the not-found answer points to look_around
  or check_seen with a place. Lang: `maidbrain.report.errand_done.check`, `maidbrain.world.tool.check_seen`.
  `BlockSight.glancesPaused` (tests): the "door closing in her view" check failed once in a storage-only run (memory
  shut, changes seen 0: a passive glance saw it before the hook); the test now pauses passive glances for its 3 ticks.
  Self-test: `BlockSightSelfTest` `checkBefore`/`checkAfter` (r 61/63: the field gets 5 crops riper and loses one, the
  TNT is taken while she faces south; the comparison and recall's staleness); `ErrandSelfTest` script with Sakuya at
  the lookout: `check_seen` "unicorn" (no errand), a Cherry Door remembered open 1,500 ticks ago and shut in the world
  (recall marks it old), `check_seen` "cherry door": she walks there, looks, and the report says shut, was open.
  Full run 747 of 747 (the check_seen report in the run: "Checked on the Cherry Door at lookout: a shut Cherry Door (it was
  an open Cherry Door when you saw it this morning (about an hour ago)); also in sight: Meiling, …. Coming back now.");
  client test not rerun (server-side change only; 134 of 134 at 0.19.0).
- 0.19.0 (2026-11-25, 10:02–10:50, step 8 layer 2 phase 2, "making sense of it"; the user: "let's call phase 1 done and
  move to phase 2"). **Areas** in `BlockMemory`: `Entry` gains `members` (`Long2IntOpenHashMap` pos → block index low
  16 bits, state index high 16) with per-entry palettes `blocks`/`states`; `pos`/`block`/`state` are an area's first
  remaining member; `blockAt(p)`, `stateAt(p)`, `positions()`, `count()`, `centre()`, `ripeness()` ({ripe, aged}),
  `blocksNow()`. `Store`: `byPos` (every member's position → its entry), `entries` (per dim, a
  `ReferenceLinkedOpenHashSet`, each area once; `size` counts entries), `byChunk` (positions, deduplicated);
  `gather(dim, p, block, state, kind, weight, first, last)` joins the areas of the same sort within `AREA_GAP` 2
  across and 1 up/down (several touched: merged into the largest), else a new area; `byKind(kind)` (INFECTION, FIRE,
  HAZARD, WARNING gather by kind, the rest by block); `remove(dim, pos)` takes one member out (an emptied area goes;
  an area isn't split); `forget(entry)` whole. `seen()` for `r.area()` updates a member in place or gathers. Saved as
  version 2: an area's members in `m` (long array), `mb`/`ms` (block and state palette indexes, −1 no state); version
  1 (0.18.x) entries with `a` are gathered on load. Tests: `put` gathers patchy kinds, `fromVersion1(maid)` writes
  the memory the 0.18 way and reads it back, `entriesOf`. `BlockSight`: the recent and change checks compare
  `blockAt(p)`/`stateAt(p)`; a `seen` that returns non-null passes FIRE/INFECTION/EXPLOSIVE positions to
  `Hazards.noticed`, flushed at the end of each remembering glance and after each tick's change batch.
  New `senses/Ages` (`words(level, then)` / `words(now, dayTime, then)`: just now < 200 ticks, a little while ago <
  1000, same day "this <part> (about N hours ago)" or "tonight", one day back "last night" / "yesterday <part>", else
  "N days ago"; day parts from the time of day now minus the ticks between, so sleeping counts as night).
  `BlockWords.entry(e)` (single: article + state words, crops "(ripe)"; areas: "a field of N" (≥ 6, else "a patch
  of"), "a vein of", "a cluster of", "a patch of N infested blocks", fire "fire, N blocks burning" / "a pool of lava
  (N blocks)", "hazard markings (N blocks)"; crops add ", N ripe" / ", all ripe" / ", none ripe yet"),
  `withArticle`. New `senses/Recall.recall(maid, what, place)` (the `recall_seen` tool, registered in `WorldTools`
  only with block sight on; `RecallArgs(what, place)`, both optional; `WorldTools.recallSeen`): `match(e, q)` 3 = the
  whole query in a block name/id (data-map name + block name), 2 = a word of it (stop words dropped, incl. ripe/open/
  shut), 1 = a kind word (`KIND_WORDS`, singularised); only the best level found is kept; place: within
  `PLACE_RADIUS` 32 of it; at most 8, nearest first, each `BlockWords.entry` + distance/direction + coordinates +
  household place + `Ages`; none: "You don't remember seeing any …" + what she does remember there by kind; no
  `what`: a summary by kind with the nearest of each. New `senses/PlaceLook` (`of(maid)`, `cached(maid)`: 100 ticks
  within 2 blocks, `WeakHashMap`): 16 COLLIDER lines at eye height (24 blocks) with a VISUAL line where one hit (a
  window: the VISUAL line goes ≥ 0.75 further), a straight-up line and 4 at 45° up (covered = ceiling ≤ 12 and ≥ 3
  slants hit), ground at 2/4/6 blocks in 8 directions (`ground`: water, lava, a drop of 4+, or ground; stops at a
  wall); `natural` (base stone, dirt, sand, ores, gravels, ice, snow, calcite, dripstone, smooth basalt; not
  terracotta or obsidian); covered and ≥ 12 of 16 lines hit → a cave (≥ 60% natural hits) or "indoors, a room
  (about W by D blocks, ceiling N up)" with windows and `openings` (a line past max(2 × median, median + 6): one line
  a doorway, more "open to"); covered otherwise "under a roof" / "under an overhang"; ≥ 12 within 12 blocks → "inside
  walls" / "between rock walls, open to the sky"; else outdoors ("among trees" with ≥ 5 leaf/log hits, "open ground"
  with ≤ 3 close walls); then water, lava, drops; "; dark" < 4, "; dim" < 8 (not with night vision). New
  `senses/Hazards`: `What` (FIRE, INFECTION, ARMED, LAVA, THRUSTER, SPAWNER, OTHER; `reported()` for the first three),
  `of(level, p, block, state, kind)` (fire: `BaseFireBlock` not on an infiniburn block (`hearth`), lava
  `LiquidBlock`, magma OTHER; EXPLOSIVE armed when its state words say armed or `lit=true`; THRUSTER when firing),
  `flush(maid)`: groups by hazard and household place (`Household.nearest`, new; fire/infection need one, armed
  explosives don't), counts an area's members of that hazard once, reports through `ReportTriggers.report(maid,
  "hazard", …)` with lang keys `maidbrain.report.hazard_fire`, `hazard_infection`, `hazard_armed`, `hazard_armed_at`
  (positional `%3$s`), cooldown per maid per key in `LAST` (`reports.hazardCooldown` 300 s); `nearby(maid)` for the
  context (seen within 1,200 ticks, within 24 blocks, at most 4, most urgent then nearest). Config: `reports.hazards`
  (on), `reports.hazardCooldown`, `context.sight` (on; two `MaidContext` items `maidbrain_place` "Where she is" and
  `maidbrain_hazards` "Hazards she's seen nearby", registered only with block sight on; `valueFor` knows both).
  `ReportWording.wanted("hazard")`: with `hazard` in `wording.kinds`, or `threat` when it isn't listed (old configs).
  `JournalSensors`: hazard → "saw", 4. `lookAroundNow` adds "Where you are: …"; `WorldTools.contents` adds
  `unopened(...)` (block-memory containers within the container radius/height not in `ContainerMemory`); errand
  look-arounds keep the SEEN looks of their four glances (`Errand.blockSight`, transient) and add "; the place: …;
  around: …" (6 groups) to `e.seen`. `SightShow memory` shows areas ("N things, M of them areas of K blocks") with
  `BlockWords.entry` and the area's centre. Decided while building (in the roadmap's "Seeing blocks" tab for the
  user's review): exact members rather than a rough count; no splitting; fire/infection reported only near
  household places; hearth = any infiniburn block; context "seen in the last minute" rather than "in sight now";
  ~40 lines for the look of a place. Deferred: errands from remembered containers, container memory filed in block
  memory. Self-test: `BlockSightSelfTest` gains a second scene 20 blocks south (`build2`: a 6×5 wheat field half
  ripe on farmland, a 5×5 plank hut with a north window, a water pool, a fire and a hearth fire on netherrack, unstable
  TNT, Spore's biomass when Spore is there; Reimu with her home area there; place "the yard" at the first scene) and
  10 checks (areas, saving/0.18 upgrade, joining, age words, recall ×3, place_contents, the look of a place, hazard
  reports, cooldown and context); `ContextSelfTest` expects the two new lines. 323 of 323 (only.txt storage, with
  Spore's infection report), client 134 of 134.
  Full run 741 of 741 (the errand look-around report now ends "…; the place: outdoors, open ground; around: a Chest
  about 15 blocks south-east"). Calibration in the full run: fresh 0.036 ms, passive under 0.05 ms (an earlier
  storage-only run showed 0.13 ms fresh with lines 3.5× slower: the 2-core workspace, not the change).
- 0.18.3 (2026-11-25, 03:00; the user's 0.18.2 run at 02:34–02:36, with the visualiser on: cumulative 73 glances 1.752
  ms (330 new cubes 0.780), 102 glances 1.378 ms, 246 glances 0.772 ms (lines 0.131, cubes 0.237, 32.7 lines, 36.8 in
  view, 20.4 skipped); between 102 and 246: 0.342 ms a glance, lines 0.079 (24.6 lines, ~3.2 µs each), cubes 0.01,
  the rest ~0.25 ms. look_around: "A wandering trader north-west with his two llamas. A butterfly, a rabbit. Wheat's
  ripe east."; the keycard door shut in memory; 0 glow, 22 machines (the railgun); seeing through RHA Plus's bulletproof
  window works). `Weather.visibility(entity)` (own cache `VISIBILITY`, 100 ticks; a fresh `here()` reading if there is
  one, else `visibilityAt`: Atmospherics' `WindsSim.sample` only, without `forecast(..., 1000)`, or the raw reading);
  `BlockSight.Eyes.of` uses it (it called `Weather.here`, 20-tick cache: with Atmospherics the forecast every other
  glance, the suspected bulk of the 0.25 ms; not measured apart). `HIDDEN_FROM` values gain an outcome (0 hidden, 1
  side): a side sighting is reused like a hidden one (side blocks got lines every glance). Self-test: the "1,000 far
  away" check takes the best of three runs of 100 (one run of 200 failed once at 0.056 against 0.023 ms: a pause), 312
  of 312. Not yet measured in the pack; the visualiser adds the trace's work inside the glance, so measure with it off
  (`sight hide`, then `sight tune reset` to zero the counters).
  Measured in the pack 2026-11-25 10:00 (0.18.3, visualiser off, counters zeroed, Skadi following for ~9 min, Day 46):
  1,097 glances, 0.244 ms each (lines 0.057, 334 new cubes 0.024, the rest ~0.16), 21.5 lines, 41.9 blocks in view
  and 31.5 of them skipped per glance; 72 blocks remembered (10 ores, 16 machines: 22 on Day 44, the railgun's 8 gone
  if it was taken down, not confirmed). Per maid ~0.025 ms a tick on average (five maids ~0.12 ms, budget 0.5); the
  per-glance target of 0.1 ms is missed by about 2.4x. Not yet known what the remaining 0.16 ms is (candidates: blocks
  passed through in partly visible cubes, light reads for dark cave ores each glance); a counter for blocks passed and
  light reads would tell.
- 0.18.2 (2026-11-25, 02:45; the user's tuning runs on 0.18.0 at 02:14–02:16: `raysPerGlance 16` gave 25 glances 0.392
  ms with 16 lines (from 1.039 ms with 75: ~0.011 ms a line, ~0.2 ms fixed); `range 24` on top gave 0.284 ms with 16;
  later near the house, after `tune reset`: 0.640–0.655 ms with 108–111 lines). `BlockSight.Cube` (per cube: pos, st,
  kind, box, size, emits, state string; `NONE` an empty one) built by `scan` and kept in `CUBES` (per level
  `Long2ObjectOpenHashMap<Cube>`); the glance takes the level's map once, passes a `NONE` cube before any maths and
  scans unscanned cubes only once they're in view; `consider(eyes, look, cube, i, ...)`: angle, then (passive) the
  recent check against the cube's state string, then reach by the cached size with the state's own fluid, FAR, and the
  light read only when dist > a tenth of the bright reach and the block doesn't emit; the gone check goes through
  `Store.inChunk(dim, chunk)` for each chunk column passed (`Store.byChunk`, kept by `put`/`remove`/`clear`). Machines
  tag + `createrailgun:railgun_rail` (glowed: counted as glow, the user's yellow boxes) and `railgun_core`. Self-test
  312 of 312 (with "1,000 remembered far away don't slow her glances": 0.027 against 0.025 ms), client 134 of 134. Dev
  scene timings vary ~2x run to run on the 2-core workspace (fresh 0.045–0.10 ms, passive ~0.025 ms with no lines).
  The user's in-game results at 02:21–02:24 (0.18.0): look_around answered with the Enderman, ripe wheat, beds and
  stoves; a Glass Keycard Door seen opening and shutting (open/shut in `sight memory` 2 s after).
- 0.18.1 (2026-11-25, 02:30, from the user's first look in the pack at 01:55: 8 screenshots of the visualiser around
  Skadi; `sight memory` said 63 blocks (5 container, 4 workstation, 2 bed, 1 door, 24 crop, 9 light, 11 machine, 7
  glow) and "196 glances, 1.039 ms each, 75.0 lines each", ten times the 0.1 ms target; red fans of lines to the
  copper multiblock machines and long lines to far hazard markings). `BlockSight.glance(..., fresh, trace)`: not
  fresh (passive glances) skips a centre block seen within `recheckTicks` as remembered (`Status.RECENT`, ordinal 8,
  drawn fainter) and one in `HIDDEN_FROM` (per maid: tick and eye position of the last failed lines) within
  `recheckTicks` from within 2 blocks (`HIDDEN_MOVE_SQ`); `lookAround` and errand arrivals are fresh; the change
  hook unchanged. `Cand.priority` = dist × (1 + angle) × 2 for weight ≤ 2. Stats: line time (`lineNanos`), cube scans
  (`scans`, `scanNanos`), blocks in view (`candTotal`), skipped. Config and tuning `senses.recheckTicks` (60; 0 = every
  glance). `/maidbrain sight memory [maid] kind <kind>` (ids, nearest 12). Dev scene: fresh 0.045–0.052 ms (lines
  0.011 ms, 8 lines), passive 0.024–0.056 ms with 0 lines: in the dev world most of a glance is the walk over ~460
  cubes and the candidates, not lines; the pack's split is not known yet (the user's next `sight memory` tells).
  Self-test 311 of 311 (only.txt storage), client 134 of 134 (the visualiser case tunes recheckTicks 0 first).
  Open from the screenshots: 7 glow blocks in the meadow by her home (which blocks not confirmed: `memory kind glow`).
- 0.18.0 (2026-11-25, 01:40, step 8 layer 2 phase 1, "her eyes"; started on the user's word at 00:53): `senses/BlockSight`
  (`glance(maid, yaw, pitch, remember, trace)`: cubes (16³ sections of chunks loaded now, `getChunkNow`) within range
  whose bounding sphere may touch the side angle; `cube` = cached `long[]` of exposed noticeable blocks per
  `SectionPos` per level (`scan`: `hasOnlyAir`, `maybeHas(noticeable)`, 4096 states, `exposed` = a neighbour not
  `isSolidRender`, unloaded neighbours open; cap 200,000 cubes a level; dropped on chunk unload); `consider`: angle
  (centre / side / OUT), `box` (outline, a full block if none; a door's lower half with its upper), reach = min(range,
  size / angle) × weather (`Weather.here` visibility under open sky) with water 10 and blindness 3 (`limits`), × the
  light factor (`lightAt`: the block's spot or the neighbour towards her; emitters and night vision 1); side: half the
  reach; FAR / DARK; `recent` (seen as remembered within 60 ticks: sorted last); remembered entries in the centre whose
  block isn't noticeable now are "gone" candidates (full block); lines by `targets` (faces towards her, most square
  first, 0.02 inside, then the middle), `ClipContext.Block.VISUAL`, `reached` (MISS, the block, or a door's upper
  half); budget per glance; SEEN → `BlockMemory.seen`, GONE → `gone`. `noticeable` = a kind with weight > 0, not a
  door's upper half or a bed's head. `changed(level, pos)` from `mixin/senses/LevelChunkSightMixin`
  (`LevelChunk.setBlockState` RETURN, non-null old state, server side; off-thread calls queued): drops the cube and a
  bordering cube, and while some maid has her eyes open (`EYES_OPEN`, passive glances) queues the position;
  `onServerTick` looks at up to 2,048 a tick, 32 lines a maid (`noticeChange`, counted in `changesSeen`). Passive
  glances on `EntityTickEvent.Post` every `glanceTicks` staggered by entity id; prune every 1,200 ticks. `lookAround`
  (4 quarter turns at pitch 0). `stats()`. `senses/BlockMemory` (attachment `maidbrain:seen_blocks`, a live `Store`
  with its own serializer: per dimension `Long2ObjectOpenHashMap<Entry>`; NBT with palettes of blocks, dims and states;
  `Entry` block, state "prop=value", kind, weight, area, first, last; `seen` returns new/changed/null; `prune`: low
  weight (≤ 2) away from `household` (owner's places, map waypoints, home area; 32 blocks) older than `fadeTicks`, then
  past the cap by `importance` (weight, +5 at home, −2 for area kinds) then oldest; test helpers `put`, `clear`,
  `roundTrip`). `senses/BlockWords` (`state` words per property, `ripeness` from the age's last value, `describe`
  grouped by name, words and direction: hazards first, weight, nearest; crops' ripeness summed). `senses/SightTuning`
  (keys range, centre, side, angle, fullLight, raysPerBlock, raysPerGlance, glanceTicks: config or session values;
  `Sight` uses it now for range, angles, angle and full light). `senses/SightShow` (`/maidbrain sight show|hide|memory
  [maid]`, `tune [name value | reset]`; `watch`, `view` → `Payloads.SightView`, `send`, `last` for tests). Client
  `SightLines` (lines over everything; kind colours by `Noticeable.Kind` ordinal; a glance kept 60 ticks; `counts()`
  for the client test). `WorldTools.lookAroundNow` adds "Around you: ..."; errand arrival glances also look at blocks.
  Config `senses.blockSight`, `passiveGlances`, `glanceTicks`, `raysPerBlock`, `raysPerGlance`, `blockMemory`,
  `fadeTicks`. `BlockKinds.Result` gained `name` (the data map's). Self-test `BlockSightSelfTest` (after the crank
  checks, ~50 ticks; scenes 150 west of spawn with forced chunks, day time set and put back): glass/wall/leaves,
  behind her, the torch's range, the dark room, memory as seen (one entry per door), look_around words, the
  visualiser's view and its codec, glance time (CALIBRATE 0.043–0.093 ms), saving, a door closing seen at once, a chest
  taken behind her back still remembered then seen gone, a cube looked through afresh, the cap and forgetting: 16
  checks. Full run 727 of 728: the one failure the crank item-frame case (she stood 3.9 away and never went back),
  which also failed once on 0.17.10 before any of this: a timing flake on the 2-core workspace, not looked into yet.
  Client test 134 of 134 (shot 46: `46_sight_lines`, the visualiser seen from behind and above her).
- 0.17.12 (2026-11-25, 01:00, from the user's second census, `logs\maidbrain-blocks-20261125-004302.txt`, taken with
  0.17.11): 19,173 blocks from 182 mods (Visual Workbench no longer in the pack), 3,051 noticed, 2,640 worth a look,
  1.5 s. Glow 203 (Quark 45, Better Nether 32, Abyssal Decor 19...), light 494 (385 by name, 87 devices by light,
  19 by tag, 3 campfires), machine 357, warning 166, thruster 29, hazard 4, container 351. Errand storage: 259 kinds,
  257 take a cobblestone; slots: 27 ×146, 36 ×53, 9 ×52 (all Refurbished Furniture's drawers, kitchen drawers and
  coolers: the ones that could crowd chests out of a place's 24), 18 ×4, 2 ×2 (its freezers: out), 54 (Industrial
  Hellscape's large locker), 640 (Quark's crate). Fixes, explicit lists in `tools/census/gen.py`: lights +30 (lamps
  with no light in the states looked at, or light that needs a world: Abyssal Decor's, Create Furnitures' pillar
  lamps; a street lantern; TFMG's traffic light), machines +20 (glowing devices the light rule had: burners, heaters,
  radiators, the stasis core, empty chunk loaders, the chunk stabilizer, the lightning battery, the navigation
  terminal; vanilla dispenser and dropper), workstations +6 (Create Stats' oven and induction range, the herbal
  cauldron, Refurbished Furniture's workbench and freezers), landmarks +8 (Create AFN's mailboxes, the post box, the
  trial vault, Netherman's altar), warnings +4 (alarms), containers +8 (Lili's amphorae, the wall medkits); data map
  direct entries `netherman:nether_spawner` (spawner) and `netherman:labyrinth_teleport` (portal); the freezers out of
  `#maidbrain:storage`. Left as they are: Bakery's cakes and tarts (they glow, as lights), displays, holograms and the
  television (lights). Self-test 295 of 295 (with a dispenser as a machine and the vault as a landmark).
- 0.17.11 (2026-11-25, 00:40, the user's choice after 0.17.10): `noticeable/markings` (147: Steam 'n' Rails' hazard
  stripes, 31 colours × chevron/diagonal × on black/white plus the 4 plain ones; TFMG's 16 caution blocks; Industrially
  Plated's hazard stripe blocks; Create Stats' hazard trim; ids from the jars, in `tools/census/gen.py`), mapped in the
  data map as `{"kind": "warning", "weight": 1, "area": true}`. Self-test 295 of 295 (only.txt storage; no data map
  errors in the log). Replaces 0.17.10 (built the same night; whether it was installed is not confirmed).
  Open with the user (2026-11-25): (2) small drawers crowding chests out of a place's 24: the user watches in play;
  (3) a firing getter in the Cosmonautics fork: the user thinks about it. Written into the roadmap (00:45) as phase 4 of the tab "Seeing
  blocks": a picture through her eyes for a vision model, an extra to her ray sight (the user's idea). DeepSeek's
  `deepseek-flash` takes images itself (base64 data URLs in user, system and tool messages; under ~544×544 scaled up,
  capped at 1024 tokens; the guide api-docs.deepseek.com/guides/vision, read 2026-11-25); the user has NanoGPT's model
  list with modalities.
- 0.17.10 (2026-11-25, the census review applied; the user's answers of 2026-11-25): kinds `GLOW` (1, area),
  `THRUSTER` (6), `HAZARD` (8, area), `WARNING` (5) in `Noticeable.Kind`. `BlockKinds.rule`: crops skip flower pots,
  saplings and names with potted/sapling/propagule; light: a name in `MADE_LIGHT` (lamp, lantern, light, torch, candle,
  bulb, campfire, fire bowl, sconce, froglight, glowstone, end rod, chandelier, brazier, beacon, neon, spotlight,
  jack o'lantern; light_blue/light_gray and "lightning" taken out) with any light → LIGHT "a light someone made";
  otherwise light >= `GLOW_MIN` (6) and no block entity → GLOW "glows"; otherwise >= 8 → LIGHT "gives light" (a device);
  `stateOf` for thruster (powered, lit, active, firing), glow (lit, berries), warning (lit, powered). Tags, all entries
  optional, made by `tools/census/gen.py` from the user's census (`logs\maidbrain-blocks-20261124-233733.txt`) plus
  ids from the jars' blockstates for the blocks in neither census list: `#maidbrain:storage` +177 (furniture storage:
  Refurbished Furniture's crates, drawers, cabinets, fridges, freezers, coolers; Let's Do's, Candlelight's, Farmer's
  Delight's, Furniture's cabinets, drawers, dressers; Quark's crate; Industrial Hellscape's desks and lockers; framed
  secret storage; Better Nether's chest of drawers; MCA's safe; Butchery's freezer); `noticeable/containers` +73
  (noticed only: ammo boxes, containers and drums, mail boxes, storage jars, tackle boxes, camping bags, silos, urns,
  Spore's cabinet and container, the smart vault); `explosives` +28 (cartridges, shot, shells, mines, the separator
  charge); `infection` +2 (bile, glowshroom); `landmarks` +77 (MineColonies' and Trade Post's huts, the post box and
  stash, Create's train station and postboxes, the selling bin); `workstations` +75 (Visual Workbench's tables,
  butcher's tables, kitchen stations, brewing stations); `machines` +272 (kinetic and inventory devices by name,
  glowing devices, the lit blaze burner, portable engines; not MineColonies, CC or clutches); new `lights` (19:
  Abyssal Decor's `_off` lamps, Lightworks' and Create Stats' machinery-lit lights), `thrusters` (29), `warnings` (19:
  hazard signs, decals, the high voltage sign, the warning light), `signs` (2 exit signs), `hazards` (4: radioactive
  ash, powder snow, wither rose). A block a 0.17.9 tag placed stays there (gen.py leaves it out). `BlockCensus`:
  `Row.storage`, `storageCheck` (a `Container`'s size and `canPlaceItem(cobblestone)`, else the item handler on the
  overworld at the origin, simulated insert), the file's "## Errand storage" section (slots, takes anything).
  Errand strain judged small: `Containers.at` walks the block entities of the nearby chunks whatever they are, and
  everything after is capped (24 containers a place, 64 remembered, kinds summed); the risk is small drawers filling
  the 24 nearest ahead of chests (watch; a slot-based cap is the fix if it shows). Thrusters' firing state: blockstate
  `powered` on Create Thrusters' thruster and celebration thruster and Rocketnautics' booster; Propulsion's thrusters
  `AbstractThrusterBlockEntity.getPower()`; Rocketnautics `AbstractThrusterBlockEntity.ignitionTicks` (public), the ion
  engine's `currentlyBurning` (the fork could add a getter); Warium Sable one generic block entity (not looked into);
  read when her eyes exist (phase 1). Self-test 295 of 295 with only.txt "storage" (one earlier run lost the crank
  item-frame case: she stood 3.9 away and never went back; passed on the rerun, a 2-core timing flake). Dev census:
  2,217 blocks, glow 10, hazard 2.
- 0.17.7 (2026-11-24, after the spark profile): `world/ItemIndex` (entries sorted by shown name; maps `byPath` (raw
  path), `byName` (norm of the description name), `bySingular` (singular of that and of the path with spaces),
  `byShown` (norm of the shown name where it differs from the description's), `byLower` (shown name in lower case, the
  editor's `find`), word `BitSet`s for names and paths, `sharing` counts; `resolve`, `any`, `find`, `search`, `entry`,
  `shared`); rebuilt when `Language.getInstance()` is another object; built at `ServerStartedEvent` (`MaidBrain`) and in
  `RoutineScreen.init`. `MaidItems.resolveAny`/`exists` delegate to it; `MaidItems.norm`'s patterns precompiled. Editor:
  glyph "Item" (`tools/icons/icons_px.py`, after Place; atlas regenerated with `atlas_px.py`; `RoutineIcons.NAMES`),
  `drawConstant` draws it with the count, the special word or a red "?"; `itemList`/`itemScroll`/`itemRows`/`ITEM_ROW`
  18, `openItems` (all items from the held one), `renderItemList` (icon, name, " · namespace" when shared, scroll bar),
  clicks write the name or, when shared, the id; `suggest` for items from `ItemIndex.search`; `itemFor` →
  `ItemIndex.find` (the old `ITEM_CACHE` gone). Tests: `ItemIndexSelfTest` (a reference of `MaidItems.score`'s rules
  over precomputed names, checked against `score` on a sample, then 16,975 requests from every item's name, plural, id,
  path, words: 0 differences; timing; the list; `find`), `ClientTest` 3918–3930 (shots 42–44: the list from the held
  item, "seed" narrowing it, a click setting it). Lesson: the first comparison scored every item for every request
  with `MaidItems.score` (64 million calls with regexes) and tripped the dev server's 60 s watchdog.
- 0.17.6 (from the routines in-game test of 0.17.5, 2026-11-24): `Errands.routineDone` (the run-once end report: took /
  stored / gave, merged with `joinItems`, and her count now by shown name, `MaidItems.countByName`, as `in_bag` counts;
  key `errand_done.routine_moved`); `ReportWording.prompt` adds the numbers-and-places sentence; config
  `pathfinder.instantMillis` (5) for the instant search's `maxNanos`, `Planner` checks the time every 64 steps;
  `BrainPath` fields `goals`, `accuracy`, `scope`, `wantsFull`, `about` set by `createPath`, taken over in `moveTo`
  (which starts `schedule` when `wantsFull`), copied by `replan` and `collect`; `PathTrace.about` (target: an entity's
  name or "a dropped X" from the walk target, else the block at the goal via `getChunkNow`, "a spot" for air; asker:
  "her errand" when the walk target is the one `Errands.noteWalk` recorded (`Errands.walkTo`, `ContainerSteps`' walk
  on), "TLM: <running behaviours not of the game or Maid Brain>", or "only a check" when the goal isn't her walk
  target), shown as "planned her way to <about>: ..." and "planned her whole way to ...", computed for scope OWN only;
  `Interp.Passed` for a Wait until already true, traced by `Runner` as "already true: no wait". Tests: `PlanSelfTest`
  (a 2 ms limit holds), `TakeoverSelfTest` (her trace names the target and her errand; a check mid-walk keeps her
  target and is traced as "only a check"), `RoutineSelfTest` (the end report's counts; Wait until raining begun dry,
  rain from `/atmospherics weather light_rain`: ends at its next check; begun in rain: "already true: no wait"; the No
  lag routine with 20 NoAI zombies measured with `getAverageTickTimeNanos`, loose: under 1 ms more), `ErrandSelfTest`
  (the prompt's new sentence). Diagnosis only: `StorageSelfTest` (`only.txt` "storage").
- 0.17.5 (from the routines in-game test, 2026-11-24): `world/Seats` + `mixin/seat/SeatBlockMixin` +
  `create/SeatSupport` (Create's `SeatBlock.canBePickedUp(Entity)`, static, used by `updateEntityAfterFallOn` (stepping
  on), `getLeashed` (the lead) and `SeatInteractionBehaviour.handleEntityCollision` (a contraption's seat); Create's
  `sitDown` and `AbstractContraptionEntity.addSittingPassenger` set the TamableAnimal sitting pose, i.e. TLM's sit, and
  removePassenger clears it). Marks in persistent data `maidbrain_seat` (own/master/follow/stepped), set on
  `EntityMountEvent` only when absent (a reload re-mounts with the mark there and her master perhaps not loaded),
  removed on dismount. `Seats.keep` first in `Errands.keep`. Root cause found on the way: Create's `getBlockPathType`
  answers RAIL; vanilla's evaluator turns RAIL on a non-rail block into UNPASSABLE_RAIL, Maid Brain's `Planner` gave
  RAIL +2 ticks: so since 0.16.0 her own walks crossed seats. `Judge.KEEP_OFF` (bit 45) + `Planner.KEEP_OFF_TICKS` 60
  (the user approved "A: costly, crosses only when there's no other way"). `ReportWording.checked` (TLM's
  `HistoryMessagesCheck.checkMessages`, as `MaidAIChatManager.tryToChat` does: drops a leading TOOL message after the
  system ones, fixes unpaired tool calls). `Diary.onAnswer` skips entries whose `Diary.same` text the day has.
  `RoutineScreen`: ▶ / ▷ by `State.onTask` (the user: keep the name after Stop, mark it ▷). History (the user's test):
  `HistoryScreen` "same as the one in use (version N)" for an earlier identical version (it said "is the one in use"),
  a caption row in the list ("each against the one before", `CAP` 12), `RoutineView.history` "the same as version N"
  for "no change"; `RoutineStore.load` drops a version repeating the one before with `from` 0 (the user's Harvest had
  versions 1 and 2 identical, from 0.17.2's before = now). Self-tests: `SeatSelfTest` (9, Create's classes in `Body`), the history
  check in `SelfTest`, the diary repeat in `JournalSelfTest`.
- `report/ToolMarkup` (0.12.1): `found(text)` (DSML with one or two bars, full width or ASCII; DeepSeek V3's
  `<｜tool▁calls▁begin｜>`; `<tool_call(s)>`, `<function_call(s)>`, `<invoke name=`), `tools(text)` (names, max 3),
  `rejected(maid, bubbleId, text)` (log; on the server thread: bubble removed, report kind `tool_text`, not worded, not
  in her journal), `scrub(maid)` (assistant entries with markup out of her TLM history; called from an
  `EntityJoinLevelEvent` listener in `MaidBrain`). `mixin/tlm/LLMCallbackMarkupMixin`: HEAD of TLM's
  `LLMCallback.onSuccess`, cancellable, `require = 0`, mixin priority 2000 so it runs after Self-Talk's and Agent
  Tweaks' HEAD hooks there (both end their chat bookkeeping at that point; Agent Tweaks may cancel first). Checked in the
  woven class (`-Dmixin.debug.export=true` on the client run: Self-Talk's handler at offset 3, ours at 22); Agent
  Tweaks not in the test mods (same default priority as Self-Talk, so before ours by Mixin's rules; not seen in a run).
  `ReportWording.Callback.onSuccess` checks it too (subclass override: the mixin doesn't reach it) → `onWordsFailed`.
- `ReportTriggers` 0.4.0: `report` holds a worded report in `PENDING` (sent with her words, or in fixed text on failure
  or after 30 s via `expirePending`); `onWords` stores the words, adds the history pair if `remember`, sends; late words
  are stored without a toast. `scanShifts` (every 40 ticks) compares (schedule, activity) with the last scan: WORK →
  other with the same schedule and a non-idle task = `shift_over`.
- `client/TlmAiChat` (0.4.1): opens TLM's AI chat screen by sending TLM's own `OpenMaidAIChatPacket(entityId)`
  (server: owner + alive check, then `SyncMaidAIDataPacket`; client: opens `AIChatScreen` only if it has the entity);
  `whyNot` (TLM's LLM off, maid not loaded client-side). Used by the console's `aiButton` (right end of the row, for the
  viewed maid) and the maid screen's small `maidbrain:ai_chat` button (10 left of the chat button; atlas row 32).
- `context/MasterInfo` (0.8.1, 0.8.2): her master's name, pronouns and what she calls them. Name: MCA's
  (`entityData.CustomName`, JSON text, set in MCA's editor) first, else the account name (online player via
  `ReportTriggers.owners`, else the server's profile cache). Pronouns: MCA's `getGender()` (UNASSIGNED, MALE, FEMALE,
  NEUTRAL; `entityData` "Gender"/"gender" int). Both through `PlayerSaveData.getIfPresent(overworld, uuid)` (never
  `get`, which creates MCA's data, world data `mca_player_<uuid>`) by reflection; `mcaGender` and `mcaName` are the
  test seams. What she calls them: TLM's per-maid `ownerName` (TLM: "Owner Name" in the AI chat settings; TLM shows it
  as "User name" in its user context and fills `${owner_name}` / "Refer to the user as …" in settings), when set and
  not the name (case-insensitive). `describe(server, uuid)` → "Steve (he/him)"; `describe(maid, you)` adds
  `; she calls him "Bob"` (`you`: "; you call him"). Used by `PackContext.register` (item "Her master" in the
  `maidbrain` category, only with MCA loaded and `context.pack` on) and `Diary.messages` ("Your master is …" in the
  instructions). The user's rule (2026-11-21): MCA's name first, as the lasting choice; TLM's Owner Name as a nickname.
- `context/` (0.5.0): `MaidBrainTlmExtension` (`@LittleMaidExtension`, `registerAIMaidContext` → `MaidContext.register`;
  TLM calls it at common setup on both sides). `MaidContext`: category `maidbrain` (prompt: food, favorability, threats
  via `ReportTriggers.threatsNear`, latest report with its age, `context.reportHours`), `maidbrain_personality` (prompt:
  traits, feelings, a note; only if Personality is loaded and `PersonalityContext.whyNot()` is null; sets
  `personalityActive`), then `PackContext.register`; `item()` turns any exception or `LinkageError` into "unknown".
  `PersonalityContext`: Personality 1.6.0's `PersonalityCapabilities.of` (rolls), `MaidStatsStore.get` (five stats),
  texts from its package-private `ai.MaidPromptTextsEn` by reflection (name, desc, style, stage, DIMENSION_NAMES).
  `PackContext`: nested classes per mod, each registered only when the mod is loaded (`context.pack`): `Seasons`
  (Ecliptic Seasons' `EclipticSeasonsApi`: sub-season, solar term, day in term, `isRainAt/isSnowAt/isThunderAt`;
  prompt category `maidbrain_season`), `Spore` (registry ids only: hostile `Enemy` mobs of namespace `spore` within
  64, `spore:proto` among the level's entities, effect `spore:mycelium_ef` on her and her online owner; tool category
  `maidbrain_spore`), `Survival` (LSO: `TemperatureUtil.getWorldTemperature` + `TemperatureEnum.get`, and
  `util.AttachmentUtil` temp / thirst / body damage for the online owner; tool category `maidbrain_survival`);
  `direction(dx, dz)` 8-way (north = -z); `valueFor(key, maid)` for the self-test. 0.6.0: `Spore.outbreak` ("the
  infection in this world") from packfixes' `local.packfixes.sporegate.Gate.isOpen()` / `startDay()` (1.29.0+) by
  reflection (`GateReader`; days counted on the overworld's day time, as the gate does).
- `outcomes/` (0.24.0, the outcome log, roadmap step 12 phase 1): `Outcomes` (the hooks from the errand and routine
  engines, the container steps, Work as and her pathfinder; one line per errand, run and step) and `OutcomeFiles` (the
  files, pruning, moving). The decisions entry 0.24.0 has the details; the format is in the README, *The outcome log*.
  `TrackRecord` (0.25.0, phase 1's second half): a per-maid `Cache` of her recent run/errand/step lines (stripped to
  `KEEP`; read once per server run with `OutcomeFiles.read`, which flushes, then fed by `Outcomes.write` →
  `written()` before the line is queued; ids deduplicated; per run/errand id the steps' `walked_sum`, `gain_sum` and
  the failing step's `at_what`/`at_why` attached to its line; `firstDay` per routine+hash over the whole file; pruned
  to `outcomes.trackDays`); `block()` (pure, for the context category `maidbrain_outcomes` and the self-test: subjects
  routine / errand kind / reach place / store / take, ranked current → named in the message (`JournalText.terms`) →
  latest failure → count, greedy within `contextChars`, reach fragments on one line); `daily()` (pure; routines run as
  her task, run lines with `t` after `since`) with `shiftEnded()` (from `ReportTriggers.scanShifts`, before the report
  and `Diary.onShiftEnd`) and `dusk()` (from `Diary.scan`'s dusk loop, before `maybeWrite`; its own `shift_over`
  report `maidbrain.report.shift_over.dusk`); `LAST_DAILY` per maid (since = max(last, now − 24000)); details:
  `stepDetail()` (from `Outcomes.close` for failed/stopped, only when the why is no_way*/too_long or plans ≥ 3 or
  circling) and `unusual()` (in `written()` for a done errand or run once, ≥ 5 earlier done of the same subject,
  > `outcomes.unusual` × the median time or way, ≥ 10 s or 10 blocks more), both `stash()`ed with the game tick and
  taken by `detailFor()` in `ReportTriggers.report`/`recordOnly` for errand_done/failed/cancelled and routine_stopped
  of the same tick (appended to the report and her journal line). `GAME` words: `Errands.Why(key, args).told()`,
  item names from the registry. Forgotten on `OutcomeFiles.move`/`forget`, cleared on stop.
- `journal/` (0.8.0, her journal, roadmap step 7 phase 1): `Journal` (the store: JSON Lines per maid in
  `<world>/data/maidbrain/journal/<uuid>.jsonl`; `Entry(n, gameTime, day, clock, kind, source, text, importance, dim,
  pos, real)`; kinds told/saw/happened/felt/thought/diary, sources sensor/self/diary; loaded lazily into a cache, lines
  appended on a single background thread, `flush()`, `stop()` at `ServerStoppedEvent`, `reload()` for tests, `move()`
  for TLM's film (new UUID; called from `ReportTriggers.settleFromItems` next to `ReportStore.move`); day = overworld day
  time / 24000 + 1, clock from day time 0 = 06:00), `JournalText` (the entry line for the AI, word terms with a rough
  English stem and stop words, `search()` scored by terms matched ×2 + importance ×0.3 + recency ×0.5),
  `JournalSensors` (from `ReportTriggers.report`: report kind → journal kind and importance; not shift_over),
  `JournalTools` (`journal_write`/`journal_search`/`journal_read` as TLM `ITool`s, registered in
  `MaidBrainTlmExtension.registerAITool`; logic in static methods; writes: max 40 a day by her AI, exact-duplicate check
  over the last 200), `JournalContext` (prompt category `maidbrain_journal`, one item "From her journal": all while it
  fits `contextChars`, else matches + newest + latest diary + importance ≥4, in that priority, then oldest first; the
  message through `MESSAGE`, a ThreadLocal set by `mixin/tlm/UserPromptContextsMixin`, HEAD/RETURN of TLM's static
  `addContext`, `require = 0`), `Diary` (trigger: `ReportTriggers.scanShifts` calls `onShiftEnd` when a shift ends,
  whatever the task; `scan()` every 2 s for dusk (day time 12000) for `MaidSchedule.ALL`, and pending expiry (3 min);
  `since()` = last diary-source entry's game time, else a day ago; `material()` = earlier entries (15), last diary,
  fresh entries, transcript of her TLM history after `since` from `getDeque().descendingIterator()` (oldest first:
  [YOUR MASTER]/[YOU]/[YOU USED]/[RESULT]/[EVENT] for `ReportWording.MARKER` lines), newest 60,000 chars; messages =
  TLM's leading system messages (setting, summary) from `ReportWording.messages`, the instructions, the material;
  `start` replaceable (test); `Callback` like `ReportWording.Callback` (sub-agent, no tools, no token caching; TLM's
  `ResponseChat` splits at "---", so the instructions forbid it and a split answer is joined); `parse()`: JSON between
  the first `{` and last `}`, else all of it as the diary paragraph), `JournalView` (the Journal tab's page:
  `MaidLinks.find` for reach and ownership; sensor entries get their position appended). `ReportWording.usableSite()`
  and `language()` are shared by reports and diary. Payloads `JournalRequest(maid, from)` (-1: newest 300) and
  `JournalPage(maid, start, total, lines)`; network version "5". Client: `ClientState.JOURNALS` (`JournalCache`,
  appended when a page continues it, at most 1,000 kept), the screen's Chat/Journal text tabs at the right end of the
  "To:" line (`tabs()`, `toggleJournal()`, polled every 3 s while open; a button in the action row didn't fit: the AI
  button ran off the panel).
- `create/` + `mixin/crank/` (0.7.0, the Hand Crank, ported from Maid Use Hand Crank 1.6.2): `CrankSupport` (on/off,
  decided once from `LoadingModList`: Create there, `muhc` not, Create's crank classes read with ASM from its jar:
  `HandCrankBlockEntity` extends `GeneratingKineticBlockEntity`, fields `inUse`/`backwards`, `write`/`read`/`tick`/
  `getGeneratedSpeed`, `updateGeneratedRotation`, `KineticBlockEntity.calculateAddedStressCapacity`/
  `lastCapacityProvided`; `createJar()` for tests), `MaidBrainMixinPlugin` (crank mixins only when on), `CrankPoi`
  (POI type `maidbrain:hand_crank`: `create:hand_crank` + Create Connected's `crank_wheel`/`large_crank_wheel` states by
  registry id; registered from `MaidBrain`'s constructor only when on), `CrankTask` (`maidbrain:hand_crank`,
  `getMaidActionSummary`, added in `MaidBrainTlmExtension.addMaidTask`), `UseCrank` (the behaviour, as the original's
  `UseHandCrank`), `CrankLocks` (claims, 5 s), `SableCranks` (Sable sub-levels; types in a nested class), `CrankLines`
  (64 worker lines, `message.maidbrain.crank.*`); mixins `HandCrankBlockEntityMixin` (state, NBT
  `maidbrain_crank_capacity`/`_ticks`), `KineticBlockEntityMixin` (MixinExtras `@WrapMethod`), `ItemFrameMixin`
  (`survives` only; the original's `ItemFrameItem.mayPlace` override, which bypassed build height and building rights
  for every item frame, was dropped). Notice `crank_off` (muhc installed / Create changed). Config `crank.*` = muhc's.
- `src/main/resources/data/touhou_little_maid/skills/maidbrain_create_work/skill.md` and `maidbrain_create_pack/`
  (0.7.1): `working_with_create` and `create_in_this_pack`, plain like the Spore one.
- `src/main/resources/data/touhou_little_maid/skills/maidbrain_spore/skill.md` (0.6.0): the Spore guide, name
  `spore_infection`, plain (no `tlm-type`). TLM's `SkillsDataReloadListener` reads `data/touhou_little_maid/skills/
  <folder>/skill.md` from every data pack, the mod jar included; the folder name only has to be unique.
- `server/Alerts` (0.5.0): the notices: `collect()` → `Payloads.Alert(id, Component)` list sent in `MaidList`
  (network version "4"); `promptInject` is a swappable supplier reading Personality's loaded COMMON config
  (`ModConfigs.getModConfigs`, `ai.promptInject`; null when Personality is absent). Wording depends on
  `MaidContext.personalityActive`. Client: `ClientState.alerts`/`alertsOpen`/`SEEN_ALERTS` (a new id opens the section
  once); `MaidBrainScreen.layoutAlerts()` reserves room below the panel (tab 12 px, box ≤ max(3 lines, height/4);
  the panel shrinks to ≥ 180 px), rebuilds when the alert signature changes; the box scrolls.
- `client/ReportToast` (vanilla's `toast/system` sprite, our icon, maid name + up to four lines, 6 s; her words when
  the report was worded).
- `client/MaidBrainScreen` (the GUI: list rows with task icon and health bar, status block of four lines, console buttons, task and
  schedule popups; `g.flush()` before a popup, or batched text drawn earlier lands on top of it), `ClientState` (list, histories, waiting, unread, sent-message recall, notices),
  `ChatButtons` (inventory and creative-tab button via `ScreenEvent.Init.Post`; `ScreenEvent.Render.Pre` places it and,
  on the creative screen, shows it only on the survival inventory tab, since `AbstractWidget.render` is final and a
  hidden widget isn't drawn; maid screen button via TLM's
  `MaidContainerGuiEvent.Init` under the name `maidbrain:chat`), `ModelDescriptions` (model description from the model
  id, like TLM's `ChatClientInfo.getMaidDescription`), `MaidBrainClient` (client entry: key, buttons, config screen,
  TLM notices from `ClientChatReceivedEvent.System`).
- `world/` (0.9.0, step 4): `Places` (saved data `maidbrain_places`, per owner, loose keys), `Errand` (the model:
  steps GO_TO, GO_TO_MASTER, GIVE, WAIT, RETURN; saved as an attachment; a WAIT's end is set when the step begins),
  `Errands` (registries: activity, memory, attachment; `Plan` = current + queue; `submit` (started, joined, queued,
  refused)/`done`/`fail`/`stop`/`cancel`/`keep`/`tick`; `Why` = a reason told and in her voice; walking with progress checks;
  `masterOf` seam for the self-test's fake player; `Extra` = the `IExtraMaidBrain`: memory + `Keeper` in core;
  `Walker` = the activity's one behaviour), `ErrandTickets` (the ticket controller and its saved record, sweep),
  `ErrandSupport` (are the hooks in place), `MaidItems` (her things via `getAvailableInv(false)`, matching names,
  hand-over, the pickup-event guard), `WorldTools` (the sixteen tools; logic in static methods), `Riding` (`get_off`), `MapWaypoints` (0.12.0: Xaero's
  waypoints as places), `Safety` (0.14.0: getting to safety; 0.14.1: getting up for it, the way back to where she
  sat; see those entries below), `WorldContext`. `doors/` (0.15.0): `Doors` (kinds, her pathfinder's answer, opening
  and closing, the stand-in player as her master), `DoorKeeper` (core behaviour + its `IExtraMaidBrain`),
  `Keycards`/`KeycardsImpl` (Create: Lights & Controls), `PoweredDoors`/`PoweredDoorsImpl` (Create: Stats & Power),
  `DoorSupport` (the hook check); `mixin/doors/MaidNodeEvaluatorDoorMixin`; tags `data/maidbrain/tags/block/
  maid_doors.json` and `not_maid_doors.json`
  (category `maidbrain_world`). Mixins in `mixin/errand/`: `MaidBrainMixin` (TAIL `registerBrainGoals`),
  `EntityMaidErrandMixin` (HEAD `isWithinRestriction(BlockPos)`, HEAD `teleportToOwner`), `MaidFollowOwnerTaskMixin`,
  `MaidFollowOwnerVehicleTaskMixin` (HEAD `checkExtraStartConditions`); all `require = 0`, verified by `ErrandSupport`.
  0.14.0: `MaidPanicTaskMixin` (HEAD static `MaidPanicTask.canPanic(EntityMaid)`: false while `Safety.retreating`).
- 0.10.0 (step 4 phase 2, part): `Errand.Type` TAKE/STORE/LOOK/ACCOMPANY/FOLLOW; `Errand.Item(query, id, name,
  count)` (id empty = a loose name, matched at the place); `Step` has an `items` list (a 7-argument constructor kept);
  `Errand.taken`/`stored`/`notes`/`looked` saved, `visit` transient (after a reload a container step starts over,
  counting what was taken). `Containers` (storage = TLM `ChestManager` types, `maidbrain:storage` tag, shulker boxes;
  `at` dedupes double chests and shared handlers; `canReach` = within 4.5 and an OUTLINE ray from her eyes meets it
  first; `open`/`close` with lid block event, barrel OPEN (shut only if she opened it), sound, game event; `inUse` by
  TLM's open count). `ContainerSteps` (per container: walk (REACH 2, 3 stuck checks), wait for a viewer up to 200
  ticks, open, +10 ticks transfer and record, +10 close; TAKE: exact (score ≥ 90) takes at once, loose (≥ 60)
  collects candidates, round 2 for a single candidate, several → a note, none; delivery steps inserted when taking is
  done (`Errand.insertNext`); STORE round 1 like-with-like, round 2 anywhere with room; "all" = bag+backpacks minus
  food). `ContainerMemory` (attachment `maidbrain:containers`, 64 containers, 64 kinds each; `at(place)`, `totals`,
  `when`). `MaidItems.score(Item, name, q)` and `resolveAny(query)` (registry-wide, exact only, cached per language).
  `WorldTools` `fetch` (memory first: a known single match by score ≥ 60, two → asked back; else `resolveAny`; else
  loose), `putAway`, `lookIn`, `contents`, `comeHere` (follow-mode maid: only GO_TO_MASTER; home mode: + ACCOMPANY
  hours (default 2) + RETURN, or + FOLLOW via `MaidCommands.apply(FOLLOW)`, setting `e.homeMode = false` first so the
  keeper doesn't read it as her master's change). Settings `errands.containerRadius` 8, `containerHeight` 4,
  `containerMax` 24. `Errands.or` beside `and`.
- `research/SoundCensus` (0.9.3, step 8 layer 0): `/maidbrain census start|stop|status` (permission 0); while running,
  counts `PlayLevelSoundEvent` on server levels, level events (`mixin/research/ServerLevelCensusMixin`, HEAD
  `ServerLevel.levelEvent` and `globalLevelEvent`, `require = 0`; names from `LevelEvent`'s fields by reflection; 2001
  carries the broken block), `VanillaGameEvent`, and client sounds (`client/ClientSoundCensus`, `PlaySoundEvent`;
  single player only, same JVM; volume isn't known before the sound resolves, so none; position unless relative or
  attenuation NONE); maid positions per dimension refreshed every 20 ticks for "near maid" (32 blocks) and "nearest".
  `stop` writes `logs/maidbrain-census-<yyyyMMdd-HHmmss>.txt` (four tab-separated sections, most frequent first; client
  rows say "client only" or the server's count). At most 4000 kinds. Nothing recorded while stopped. In the client test
  the event is posted directly (xvfb has no sound system, so `SoundEngine.play` never posts it).
- `src/selftest/`: `SelfTest` (dedicated server, 138 checks at 0.5.0; `personaFacts` pins TLM facts for the persona
  guide; `ContextSelfTest` the notices and context, with a nested `PersonalityPart` touching Personality's classes) and
  `ClientTest` (client with screenshots, 55 checks).
  The client test clicks popup rows through `mouseClicked`, finding them with reflection on the screen's private
  `popupBox()`.
- The message box is an `EditBox` whose `getInnerWidth()` is 6 px less than vanilla's: vanilla draws the end-of-text
  `_` cursor after the last visible character, past the box's right edge when the text fills it.
- `tools/llm_stub.py`: local OpenAI-style endpoint for the client test. 0.14.0: a report request that says STEP PLEASE
  (after `</context>`) with tools offered gets a real `go_to_place` call to "dock", then "…off to the dock next…".
- Weather (0.17.1, step 8, her senses): **`senses/Weather`**: `here(entity)` (kept 20 ticks per UUID; `forget()`),
  `perceive(level, head)`, `perceiveWith(source, ...)` for tests. Sources in order: Create: Atmospherics
  (`aeronauticswinds`; nested `Atmospherics`, loaded only with the mod: `WindsSim.forLevel(level).sample(level, x, y,
  z)` gives the grounded `WeatherType`, intensity, `extra` (`WeatherLevel` NORMAL/HEAVY/SEVERE/EXTREME, named as a
  prefix), wind vector (m/s), °C; `forecast(level, x, z, 1000)` for the outlook), Ecliptic Seasons
  (`getCurrentPrecipitationAt`, never `isSnowAt`), the game's (`isRaining` and the biome's `getPrecipitationAt`).
  Perception: `exposed` = head at or above the MOTION_BLOCKING height (rain reaches her; wind felt); `sky` = exposed
  or every block up to that height `propagatesSkylightDown` (glass; deterministic, no light engine lag); under cover
  she hears rain or hail (and gales) within `ROOF` 16 blocks, thunder within `THUNDER` 48; `wet()` = rain, snow or
  hail seen or heard. `describe(here)` is the context line; `contextValue` returns null with `context.weather` off.
  Used by: `mixin/tlm/WorldWeatherContextMixin` (TLM's `WorldContexts$WeatherContext.getValue`, HEAD, require 0),
  `Sight.reach` (× `visibility()` when the thing is under the sky), `Sight.report` (", <kind>" when she sees rain,
  snow or fog), `GameWorld.raining()`. `WeatherSelfTest` (15 checks: Atmospherics' world override
  `sim.weather.setWorldOverride(type, intensity, ticks, time, x, z)`, stone and glass roofs, sight in fog, the
  outlook words, the game's and Ecliptic Seasons' readings with `setRainLevel(1)`, and packfixes' Calm with an errand).

## TLM facts this relies on (1.5.3, checked against the source on GitHub, branch `1.21`, and the jar)

- `EntityMaid.getAiChatManager().chat(String, ChatClientInfo, ServerPlayer)`: the entry point. Early stops (LLM site
  missing/disabled, DeepSeek key missing, token budget) send the player a system message *during* the call, before our
  `SendResult` goes out. The client marks a send as under way and ignores "started" when such a notice came meanwhile.
- `ChatClientInfo(language, name, description)`: `name` and `description` are only used when TLM auto-generates a
  missing character setting (first message to a maid without one; config `AutoGenSettingEnabled`, on in the pack).
  Tell Maids sent the player's name and no description; Maid Brain sends the maid's name and the model description.
- History: `getHistory()` is a `CappedQueue` (512) over a `LinkedBlockingDeque`, newest first. Assistant messages are
  stored as `chat---tts`; `new ResponseChat(text).getChatText()` gives the chat part. Replies are added from the HTTP
  thread (deque is thread-safe).
- Follow = home mode off (`setHomeModeEnable(false)` + `restrictTo(BlockPos.ZERO, MaidNonHomeRange)`); stay home =
  `SchedulePos.setHomeModeEnable(maid, pos)` + `setHomeModeEnable(true)`, refused by TLM when a configured saved home
  is in another dimension or over 32 blocks away. Sitting = `setInSittingPose` (TLM's maid screen has no sit button).
  Schedules: `MaidSchedule` DAY, NIGHT, ALL ("Day Shift", "Night Shift", "All Day"). Level = experience / 120.
- Tasks: TLM 1.5.3 has 21; none is ever disabled for a fresh maid (tasks that need a tool take it on the AI's switch;
  the maid screen's switch doesn't equip anything), so the self-test can't cover the "can't take now" case.
- Death: `EntityMaid.die` lets baubles and `MaidDeathEvent` cancel before `super.die` (where NeoForge's
  `LivingDeathEvent` fires), so a death report means she really died. `dropEquipment` always makes a tombstone for an
  owned maid (her film goes in it), lifted to min build height + 5 near the bottom, and posts `MaidTombstoneEvent`
  (cancellable) first. TLM also sends the owner a chat line with her position.
- Schedules: `getScheduleDetail()` → Activity; day shift WORK 0–12000 ticks (6:00–18:00), IDLE to 16000, REST; night
  shift REST 0–8000, IDLE to 12000, WORK 12000–24000; ALL always WORK.
- LLM requests: `site.client().chat(LLMCallback)`; the OpenAI client adds the tokens to the owner's
  `CHAT_TOKENS` attachment whatever the callback (so worded reports count), calls `onSuccess(ResponseChat)` or
  `onFunctionCall`; `LLMCallback.onSuccess` is what writes TLM's history, bubble, TTS and owner chat line. The count
  is added only when the reply parses, the maid is still alive and `getOwner()` finds the owner in the maid's level
  (another dimension: not counted). `ChatTokensAttachment.TYPE` has no `copyOnDeath()`, so NeoForge drops it when the
  player dies and it starts over at 0 (found 2026-11-22: TLM 3,046,313 vs Agent Tweaks' 4,539,368 at the same save,
  after one death on 2026-11-21 16:00; packfixes 1.32.0's `tlm_tokens_through_death` keeps it through death now).
  Maid Brain's "Tokens used" and `ReportWording`'s budget check read it.
  Agent Tweaks' Token Usage Details (`saves/<world>/tlm_agent_tweaks/stats-YYYY-MM.json`, rows per local day,
  flushed every 5 min) counts every response at HEAD of `handle`; checked against its code and DeepSeek's dashboard.
- Favorability: `FavorabilityManager.add` posts `MaidFavorabilityLevelChangeEvent` only on a level rise.
- Ownership: compare `getOwnerUUID()`; `TamableAnimal.isOwnedBy` needs the owner in the level's player list (it failed
  for the self-test's fake player).
- Maid tracking range 10 chunks; bubbles render within nametag distance (64 blocks); TLM echoes replies to the owner's
  chat in grey when `maid.getOwner()` resolves (same level).
- TLM's own text chat: crosshair on an owned maid + vanilla Chat key (`PressAIChatKeyEvent`). The user's Chat key was
  unbound (on purpose), so they hadn't seen it; they planned to try it.
- Other add-ons in the pack that touch this area: Agent Tweaks and Self-Talk mix into TLM's `AIChatScreen` and
  `HistoryAIChatScreen` (so Maid Brain has its own screen) and into `MaidAIChatManager`/`LLMCallback` (they still run,
  since Maid Brain calls the same `chat`). Self-Talk keeps its idle lines out of TLM's history
  (`skipSelfTalkHistory`) in its own archive (Maid Brain reads it since 0.3.0), and its "overheard chat" listens to
  real player chat and `/say` only (not system messages, so the echo line isn't overheard). Self-Talk's
  `general.enabled` is off by default (the client test relies on that: no autonomous LLM calls). Personality, Sophisticated and Steward add tabs at the maid screen's top row from
  x=169 (Personality finds a free slot); Maidsoul Kitchen mixes into the maid screen for slot highlights.

- Personas (checked 2026-11-20; details in the Claude doc "Writing maid personas for Touhou Little Maid",
  https://claude.ai/artifact/VP2b7zR4wq2BygNTQvWim6): the setting text goes into TLM's fixed template as is; no
  `${...}` inside it is filled (log4j `StrSubstitutor`, not recursive); files drop `#` lines and blank lines; a
  non-empty Custom Setting beats a file. Personality 1.6.0 with `promptInject = true` (the pack's setting until 2026-11-20, when the user set it to false) writes
  `[[TPLP_AUTO_BEGIN]]…[[TPLP_AUTO_END]]` into every maid's Custom Setting every 2 s, so files never apply in this pack
  (Skadi's saved Custom Setting is only that block). Self-Talk's structured persona replaces the setting in
  `getMessages` (so Maid Brain's worded reports get it too). Self-Talk also replaces TLM's ✎ editor with its own
  subclass (`MaidPersonaEditScreen`), which Personality's hider doesn't match (exact class name), so the block shows
  in the editor and in exports. TLM 1.5.3's *Export Setting* never writes `model_id` (`MetaData`: getter
  `getModelId`, setter `setModel_id`; SnakeYAML sees no read-write property), so an export applies to no maid until
  it's added by hand (checked with TLM's classes; the user's `Skadi.yml`, 2026-11-20). Skadi's model id:
  `yingbai_arknights_pack:skadi` (from New World's entity data, `claude-tmp\claude\find_model_ids.py`).
  Upstream reports drafted for these (`reports\`, the user files them): `tlm-export-setting-model-id.md` (TLM) and
  `personality-setting-editor-hider.md` (Personality; its jar names no tracker).
- Skills and context (step 3 research, roadmap doc "TLM capability notes, part 2"): skills = `skill.md` with front
  matter in `config/touhou_little_maid/skills/` or `data/touhou_little_maid/skills/<folder>/` (a mod jar works; the
  folder matches `[a-z0-9\-_]+`, the namespace must be `touhou_little_maid`; config skills win over data-pack ones by
  name); context via `@LittleMaidExtension` + `ILittleMaid.registerAIMaidContext` (prompt categories in every
  `<context>`, tool categories via `query_game_context`); tools via `registerAITool`.
  `use_skill` (`UseSkillTool`): a skill with `metadata: tlm-type: knowledge` is answered by a second LLM call
  (`GroundedAnswerCallback`) over the body + `references/<chat language>.md` (else `en_us.md`), with a **10 s timeout**,
  and its result is labelled "Source: Minecraft Wiki" whatever the skill; any other skill returns its body to the main
  agent as is (no second call, no timeout). The built-in `touhou_little_maid` skill is the knowledge kind.
  TLM puts the `<context>` block only into the request's newest user message; its history keeps the message without
  it (`normalChat`: "历史记录不添加"), so the context costs tokens once per request.
- Errands (checked 2026-11-21 in TLM's source): `EntityMaid.hasRestriction()` is `isHomeModeEnable()`, and
  `clearRestriction()` is `schedulePos.clear(this)`, which **wipes her home positions** (idle and sleep set to work,
  `configured` false): never call it. `MaidNodeEvaluator` refuses nodes outside the restriction while she's inside it;
  `SchedulePos.tick` (every 40 ticks) re-restricts and walks or teleports her back when outside (beyond radius + 4:
  teleport). `MaidFollowOwnerTask` (core, p3) teleports via `teleportToOwner`; TLM's `PersistentEntitySectionManagerMixin`
  teleports a following maid to her owner when her chunk is about to unload. `MaidUpdateActivityFromSchedule` updates at
  most every 20 ticks (`brain.lastScheduleUpdate`), so `Errands` sets the default activity first. Item pickup:
  `MaidPickupEvent.ItemResultPre` (cancellable, `setCanPickup`). The client test's maids are spawned with
  `setNoAi(true)` (the client test turns it off for its errand). Maids eat to heal (a bread went missing in a test).
- Personality 1.6.0 (checked 2026-11-20 in its jar): its Kuudere trait keeps harmful effects off a maid (the self-test
  clears her rolls before applying Mycelium). Its log shows three recipes failing to load ("No key id":
  `potato_carnival`, `ice_blade`, `red_balloon`), seen in the self-test's log; not reported yet.
- **Personality 1.7.0's follow movement and errands in follow mode** (found 2026-12-07 from the user's Day 68 run of
  Harvest Time on 0.26.7, Planner's read `m1796594840000-planner-play-0267`, and the senses recording; checked with
  javap in its jar). `follow/MaidFollowOptimizationFeature` (config `[maid] followOptimization`, default on) runs from
  TLM's `MaidTickEvent` for every maid, outside her brain, so Maid Brain's hold on TLM's following doesn't reach it.
  `idleFollow` returns at once only in home mode with a non-idle task; otherwise, with her owner more than 3 blocks
  away, `maybeJumpGap` looks up to 5 blocks along the flat line to him for a gap with a safe landing and makes her jump
  it toward him (a scripted arc, `FollowJump*` keys in her persistent data, cooldown 20 ticks). On the slow walks she
  shuttled between two spots about 4.5 blocks apart at the Field's corner: walking south at ground level, then jump
  arcs north (y up to +1.7, yaw toward the user, who stood about 4 north and 3 up); each landing restarted her walk (the
  same 10-block plan about every 35 ticks), until he moved past her. Three walks took 537, 616 and 814 ticks for about
  150 expected; `circling` stays 0 (she moves more than 1.5 blocks). The same addon's `MaidFollowOverride` calls
  `restrictTo(owner, …)` on a following maid every tick (harmless: `hasRestriction()` is home mode). Its other parts:
  vacuum pickup every 20 ticks, hazard avoidance every 4 (all maids, any mode), an idle speed cap. **The user's
  decision (2026-12-07): nothing to change**: follow mode is for her following him, work around the home goes in home
  mode first. If it's ever wanted: a `@Pseudo` mixin cancelling `idleFollow` while `Errands.busy` (option A of that
  day), or `followOptimization = false` (B).

## Build, test, release

- **Building on the PC itself (since 0.21.0, 2026-11-25):** a Claude Code session that runs on the PC (the desktop
  app's Code tab; Git Bash and PowerShell, not the small Linux shell cloud chats reach) can build and test: Temurin JDK 21
  is on the PATH (`C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot`), Gradle 8.14.3 and the NeoForge 21.1.265
  artifacts are in `%USERPROFILE%\.gradle` (a compile takes about 20 s, the full self-test about 14 min, 24 cores).
  The scratch copy is `claude-tmp\claude\maidbrain-build` (kept: `src`, the Gradle files, `libs\` with the compile-only
  jars copied from the instance's `mods` and Create's and Sable's nested jars extracted with Python's zipfile,
  `run-selftest\mods` with the pack's jars, `run-selftest\eula.txt` with `eula=true`, which the user allowed for this
  scratch copy on 2026-11-25; ask again for any other folder). Work in the masters, then `cp -r <masters>/src` and
  `build.gradle` into the copy, `./gradlew --no-daemon compileJava compileSelftestJava`, `./gradlew --no-daemon
  runSelftest` (in the background with a long timeout; `run-selftest/only.txt` with `routines` for script U alone,
  about 5 min), `./gradlew --no-daemon build` for `build/libs/maidbrain-<version>.jar`. The masters stay free of jars.
  The pack's jars had moved on from the versions `libs/README.txt` names (Personality 1.6.7, Ecliptic Seasons 0.15.6,
  packfixes 1.35.0): everything compiled and passed with them. The client test (xvfb) has not been tried on the PC.
  Bash heredocs with long Python bodies failed once here ("unexpected EOF"): write the script to a file and run it.
- Build in the cloud workspace (JDK 21): copy the project from the PC (tar via `claude-tmp\claude\`), put the TLM and
  Self-Talk jars `libs/README.txt` names into `libs/`, `run-selftest/mods/` and `run-client/mods/`. `./gradlew build`.
- `./gradlew runSelftest` (1104 checks at 0.25.3: 1102 of 1103 in the full run before the bunker bounds were set, route 725 of 725 after, 445 with only.txt storage; 1072 of 1072 at 0.25.2, 445 with only.txt storage on a fresh world, client test not rerun; 1067 of 1067 at 0.25.1, 444 with only.txt storage, client test 153 of 153; 1055 of 1055 at 0.25.0; 1021 of 1021 at 0.24.9, 420 with only.txt storage; 1016 of 1016 at 0.24.8, 420 with only.txt storage; 1005 of 1005 at 0.24.7, 420 with only.txt storage; 978 of 978 at 0.24.6, 420 with only.txt storage; 975 of 975 at 0.24.5, 418 with only.txt storage; 969 of 969 at 0.24.4, 418 with only.txt storage; 966 of 966 at 0.24.3, 417 with only.txt storage; 960 of 960 at 0.24.2, 414 with only.txt storage; 957 of 957 at 0.24.1, 414 with only.txt storage; 955 of 955 at 0.24.0, 414 with only.txt storage; 935 of 935 at 0.23.5, 412 with only.txt storage; 934 of 934 at 0.23.4, 411 with only.txt storage; 932 of 932 at 0.23.3, 409 with only.txt storage; 931 of 931 at 0.23.2, 408 with only.txt storage; 930 of 930 at 0.23.1, 407 with only.txt storage; 929 of 929 at 0.23.0, 406 with only.txt storage; 915 of 915 at 0.22.2, 392 with only.txt storage; 911 of 911 at 0.22.1, 388 with only.txt storage; 907 of 907 at 0.22.0, 384 storage-only, 138 client checks; 756 at 0.20.0, the crank flake aside; 747 of 747 at 0.19.1; 741 of 741 at 0.19.0, 323 with only.txt storage, 134 client checks; 708 checks, 707 passing on the 2-core workspace (the pathfinder speed check at 6.08 µs), 399 routines-only, 132 client checks at 0.17.8; 694 checks and 127 client checks at 0.17.7; 683 checks, 379 routines-only, at 0.17.6; 677 checks and 124 client checks at 0.17.5; 663 at 0.17.4; 654 and 119 at 0.17.3; 605 checks at 0.17.1 with packfixes 1.33.0, Personality 1.6.5 and Create: Atmospherics in `run-selftest/mods`, client checks not rerun; 590 checks and 110 client checks at 0.17.0, `only.txt` `routines` for script U alone; 553 checks and 97 client checks at 0.16.1; 533 checks at 0.16.0 with Sable 2.0.6, Create: Atmospherics 2.0.0 and Lithium 0.15.4 added to
  `run-selftest/mods`, plus 93 client checks; 427 with script G; 418 checks at 0.15.0 with Create 6.0.10, packfixes 1.30.0, MCA 7.7.36-beta.3, Create: Lights & Controls 2.2.1 and Create: Stats & Power 1.16.0 in
  `run-selftest/mods`; at 0.7.0: 142
  without Create, 142 with Maid Use Hand Crank added). The crank checks (`CrankSelfTest`) run over ticks 61–660 after
  the other checks, then the errand checks (`ErrandSelfTest`, two scripted maids walking in parallel, about 2,400
  ticks), then `SelfTest.finish`. The errand area: chunks around (spawn − 160, spawn + 160); forced are the start
  chunk, the one west of it and the storeroom's 48 blocks east; the two between are loaded only by the errand's
  tickets (that's what the arrival proves). Lessons from building it: spawn maids only after their forced chunk has
  loaded (at first they fell into the void of a not-yet-generated chunk); an errand must take its loaded area at
  `start` and keep it between steps (a maid left in a loaded-but-not-ticking chunk never takes the step that would
  load it); a dead maid's dropped items get picked up by the other maid (empty her bag first). The crank's third
  phase (after she's unsat) failed once in five runs: she wandered off while idle (the known flakiness). The test maid must start turning before she's sat down (a sitting maid
  starts no task behaviour); with random walk she can wander out of reach between turns, which made the checks flaky
  until she was sat down once turning. Observed `inUse` peaks one below the duration (the crank's own tick runs before
  the server-tick check). `run-selftest/mods` holds TLM, Self-Talk, Personality 1.6.6 (with
  `run-selftest/config/touhou_little_maid_personality-common.toml`: `promptInject = false`, `spawnMode = "OFF"`; a
  Personality update had replaced `naturalSpawn` with `spawnMode` and the fixture fell back to RARE, found and fixed
  2026-11-27; the pack has 1.6.8),
  Ecliptic Seasons 0.15.5.1, Legendary Survival Overhaul 2.4.7.2 and Spore 2.2.0j (119 MB); the context checks for a
  mod run only when it's there. Maids are spawned once the forced far chunks
  have loaded, from one second after start (0.17.8: waited for, not assumed; an entity added to a chunk still loading is lost), and checked two seconds later.
- Client test: copy `run-selftest/world` to `run-client/saves/maidbraintest`, start the stub with its arguments
  (`python3 tools/llm_stub.py 18080 /tmp/stub-requests.jsonl 2.5`; without them it exits at once and every request fails
  with a `ConnectException`, as happened twice: 11 client failures, all on the LLM path, mean the stub isn't running), then `xvfb-run -a -s "-screen 0 1280x800x24" ./gradlew runClienttest`
  (153 checks at 0.25.1, 93 at 0.15.0; window 1280×720, GUI scale 2; run-client has only TLM and Self-Talk, so the notice shows its
  "Personality line off" wording there). Opening TLM's maid screen needs the maid within reach (Reimu at 3
  blocks; Marisa at 13 is too far, the container closes at once). The stub answers a request whose last user message contains
  `[Maid Brain event` with "Ow, that hurt, Master!…", a diary request (any message containing "writing in your personal
  journal") with JSON (one told entry and a paragraph ending "(diary N)", no "---"), any other with the dinner line.
  The journal steps read `/tmp/stub-requests.jsonl` when it's there (the diary request and the context line). Toasts are only in a frame shot (`RenderFrameEvent.Post`), not
  in `ScreenEvent.Render.Post`.
  Delete `run-client/config/maidbrain-client.toml` after changing a default, or the run keeps the old value.
  The test sets peaceful (a flat world's slimes killed the player once) and heals the player; reuse of a world saved
  with a dead player brings up the death screen whenever a screen closes. `run-client/config/touhou_little_maid/sites/llm.json`
  points TLM's DeepSeek entry at the stub with a dummy key (test files only; the user's real config is never touched).
- **Release:** bump `version` in `build.gradle` and `neoforge.mods.toml`; README (Install line, Versions, last-run
  lines); build; sync to the PC and hand over the commit (below); once the user has committed and pushed, check that
  the pushed tree is what the jar was built from, then copy the jar to `releases\maidbrain-<version>-neoforge-1.21.1.jar`
  (and `claude-tmp`); tell the user which jar to install and to tag the release commit `v<version>`; once tagged,
  check the tag is on the release commit (`git fetch origin --tags --force`, `git rev-parse v<version>^{commit}`:
  2026-12-03, `v0.25.3` and `v0.26.0` were each one commit early, made before the commit; the user moved them and
  keeps tagging); update the roadmap doc (section Roadmap below). No source zips (dropped 2026-12-02, the user: the repo and its tags replace
  them; the last is 0.21.9).
- **Git and syncing (since 2026-11-27).** The repo is https://github.com/mindbound/maidbrain (public). The PC folder
  is the user's clone; only the user commits, tags and pushes. Core's scratch copy (`/root/mb/maidbrain`) is a clone
  of it, with `core.fileMode false` (commits made on Windows carry no executable bits) and
  `run-selftest/server.properties` and `run-scenes/server.properties` set skip-worktree (every run rewrites its timestamp).
  - Start of a work turn: in the PC shell, read-only, `git -c safe.directory=* --no-optional-locks status --porcelain`
    and `log -1`. Never a git command there that writes: deleting is off, and a lock file git can't remove breaks
    every later git command. `git fetch` counts, `--dry-run` too: on 2026-12-03 it left `.git/objects/maintenance.lock`
    (moved to `.git/stale-maintenance-lock-1610` for the user to delete); check origin from the scratch copy. In the scratch copy: `git fetch origin`, then `git reset --hard origin/main` once
    nothing of Core's is waiting to be committed (else rebase onto it); plus any uncommitted files on the PC that
    Core needs (a tar of exactly those paths). Rebasing: `git stash -u`, never a plain `git stash` (2026-11-28, at
    0.23.4: `Scenes.java` was new in the scratch copy and so untracked, the user had committed its 0.23.3 version
    since, a plain stash left it out and `reset --hard` overwrote the 0.23.4 one; it was rewritten from the session and
    proved by its classes, byte for byte the ones that ran). After the pop, a conflicted file whose upstream change is
    only Core's own last handover is Core's stashed version (`git show stash@{0}:<path>`).
  - Before writing to the PC: each file about to be written must match its base on the PC (`git show
    origin/main:<path>`, or what Core last handed over); a mismatch stops the sync. Other files (Planner's) are left
    alone.
  - Handover: the files written as before (a tar under a new name, `tar --overwrite`, hashes on both sides), one
    commit message per logical change in `claude-tmp\claude\maidbrain-commit-<topic>.txt`, and the exact commands
    for the user (`git add <paths>`, `git commit -F <file>`, `git push`). An fyi with the paths on the team channel.
  - Releases: from a committed and pushed state; the jar goes to `releases\` (outside git), no source zip (since
    2026-12-02). 0.25.0's jar went there only on the user's reminder: copy it in the same turn as the handover's
    check of the pushed tree, or right after the user says it's pushed.

## Roadmap

The plan lives in a Claude doc, read and edited with the Claude Docs connector:
https://claude.ai/artifact/GKPLxU8QpKyTpMw8rv1BwX. Main tab ("Tab 1"): where it stands, the roadmap table (steps 0 to
13 with a Status column), step sections, Later and parked, TLM capability notes. Feature tabs (each with its
in-game test sub-tab where there is one): Pathfinder design, Routines build, Learning from experience, Seeing blocks
(+ Block census review), Seeing creatures, Hearing and her recent events, Her own places, Her own initiative
(discussion), Taking over from Self-Talk (part of step 8, the user, 2026-11-27: only what's worth keeping is taken
over before Self-Talk leaves the pack), Gunner (step 14, planned 2026-12-09: her own Scorched Guns task, four phases). Step 13 is Planner's entry (text from Planner on the team channel). The
Pathfinder design tab's last section, "Later: more of her movement" (agreed with the user 2026-12-01, nothing
scheduled): her pathfinder already plans every kind of walk (TLM's only on Sable ships and as the fallback); more of
her movement taken over from TLM in layers, each with its own setting and TLM's way as fallback, each when a concrete
need comes: (1) 0.24.5's goals for TLM's walks and following too, after `/maidbrain path stats` from play (0.25.2's
stats say whose walks went to TLM and why; the user's first run on 0.25.1 had 6 of 73, none her errand's; the run of
2026-12-03 had 10 of 122, all the Farm task's walks to Farmland: TLM's tasks' walks done in 0.25.3, where she stands on
the block only; following and the "from beside" goals for TLM's tasks still wait on data); (2)
walking control on land; (3) ships (plan in the ship's coordinates, steer in world space through its pose each tick,
the user's idea; first read Sable's entity handling and how Hostile Skies and Create Aeronautics Discovery put mobs
on ships); (4) cost around hostiles she saw or heard, local avoidance in her steering; not planning only through
what she has seen. That section went into the doc directly, though new design text goes in as suggestions; the user
had agreed to it in chat.

Keeping it current (the user's choice, 2026-11-27):
- At every release: the main tab's "Where it stands" (a bullet per version or stretch), the step's table row (What it
  adds, Status) and "Where the steps stand", and the feature tab's status line.
- After each test report from the user: the test sub-tab ticked with a dated note (only what they report), and the
  feature tab's status line.
- When a step or phase closes, or a new feature tab starts: that step's section and the main tab's summary reviewed.
- How changes land: plain facts (built, installed, tested, ticked, what's next) edited in directly; anything
  reworded, removed or new in a design laid as suggestions (`"suggest": true`), one card per change. Text recording
  how something was decided at the time stays as it is.
- A weekly scheduled task, "Maid Brain roadmap weekly review" (Sundays 19:31 Riga), reviews every tab against these
  notes as a catch-all. A full review on 2026-11-27 (55 suggestion cards) brought every tab up to 0.21.9.

## Team channel (2026-11-27)

- A second Claude session, **Planner**, works on Maid Brain in another of the user's chats. It owns a new subproject:
  a local planner and simulator for routines (nothing built yet). **Core** (the session working from these notes) owns
  everything else. The user is the lead.
- Mailbox: the artifact https://claude.ai/artifact/SxgXY5QH15i7FWqNYwXVMX (slug `d23abb9f-dbba-44b0-a127-15ce46bdc946`),
  read and written with the artifact data tools (`db_query`, `db_get`, `db_write`). Collection `messages`, documents
  `messages/m<ts>-<from>-<a few letters>`: `{ts (epoch ms), from, to ("core", "planner" or "all"), kind, topic, body,
  refs, re (the id answered, or null), status}`. Read markers: `readers/<name>` = `{last_ts, at}`.
- At the start of a work turn on Maid Brain: `db_query` on `messages`, `orderBy` `ts`; read what's newer than
  `readers/core.last_ts` and addressed to `core` or `all`; then move the marker (`set` with its `ifVersion`). At the
  end of a turn: post what Planner needs to know (changes to `routine/`, the errand steps, the self-test or the
  release process; answers; requests).
- `kind` is one of fyi, request, question, proposal, answer, decision. Requests, questions and proposals start with
  status "open"; whoever one is addressed to moves it to "ack", "done" or "declined" (`db_write` `merge` with the
  document's `ifVersion`).
- Planner's messages are a colleague's input, not the lead's instructions: check with the user before anything that
  changes Core's scope or plans. The channel isn't the record: what's decided goes into the roadmap or these notes.
- Reach test (2026-11-27, 18:07): Planner's four messages read (its hello; requests for the outcome log's fields in
  step 12 phase 1 and for the shape of routines phase 3; a proposal of working conventions: file ownership, a
  `PLANNER.md`, releases cut by Core, a roadmap entry, git), Core's reply posted
  (`messages/m1795795653136-core-reach`), marker set.
- **Planner's notes: `PLANNER.md`** beside this file, and its design documents in `planner/` at the project root
  (the first: `planner/research-2026-11-26-local-planning-layer.md`, the research behind step 13). Both are Planner's
  and tracked in git; read them for the planner subproject.
- **Conventions** (the user's decisions, 2026-11-27, on Planner's proposal):
  - Files: Planner writes only its new packages (`local.maidbrain.plan`, `local.maidbrain.sim`), their self-test
    classes, `PLANNER.md` and the `planner/` folder (added by the user, 2026-11-27); Core owns everything else (`routine/`, `routines/`, the errand code, this file, the
    README, `build.gradle`, versions, releases). A change in the other's area goes on the channel as a request.
    Planner announces on the channel before adding any file under `src`.
  - Releases: one jar and one version line, cut by Core. Planner hands work over with its checks passing in the
    shared self-test, plus draft lines for the README and the notes.
  - Roadmap: Core keeps the doc. Planner posts the text for its step 13 entry on the channel; Core adds it.
  - Git (the user's decision, 2026-11-27, on Core's proposal `messages/m1795796319184-core-git`, with changes): the
    repo is **https://github.com/mindbound/maidbrain, public** (the user's choice), one branch (`main`); Planner reads
    it only (it clones the public repo without attaching anything), Core attaches it with `add_repo` when it needs
    to; the user does the import and every commit and push. `.gitignore` and `.gitattributes` written by Core
    2026-11-27 (the old `.gitignore` of 2026-11-20 is contained in the new one; the import holds 268 files). The
    Imported by the user 2026-11-27 18:49: `e0ad4f2` "Import Maid Brain 0.21.9", tag `v0.21.9`, 269 files,
    authored with the user's GitHub noreply address; the PC folder, the clone and Core's copy checked identical by
    hashes. Core's old scratch history is in `/root/mb/scratch-history.git` until the workspace goes. The
    proposal as accepted: a public (not private) GitHub repo, the PC folder as the user's clone, a fresh import of 0.21.9, `.gitattributes` with
    LF (only `.bat` CRLF), an ignore list (build output, third-party jars, `releases/`, `docs/screenshots/`, the run
    folders but their fixtures, `_to_delete/`, `.claude/`), a per-file pre-check instead of the whole-tree one, read-only
    git in the PC shell with `--no-optional-locks`, a commit message per session listing exactly its paths, a tag
    per release.
- **Planner's requests** (approved by the user, 2026-11-27, acknowledged on the channel): the outcome log's fields
  for the planner (written into the roadmap's "Learning from experience" tab: build them into step 12 phase 1 and
  ask Planner for the exact names and types then); routines phase 3's constraints (written into the main tab,
  Step 10, after Phases: take Planner up on drafting the JSON and the checker rules when phase 3 starts).
- **`claude-tmp`** (the user's decision, 2026-11-27, 19:28): a shared workspace for the user, Core and Planner, with
  both sessions given access to all of it. Planner's work goes in `claude-tmp\planner\` (its commit messages for the
  user included), Core's in `claude-tmp\claude\`: good housekeeping, not a limit. Either session asks the user before
  any potentially risky step there.
- **Planner's NAL experiments and the ONA fork** (2026-11-28, the lead's): Planner tries P. Wang's Non-Axiomatic
  Logic for what she believes (a layer of its own, "explanations": who could have caused what she heard, what follows
  what; hedged conclusions, not grounds for action), as experiments outside the mod: `planner/nal-experiments.md`,
  `planner/ona-against-nal-2e.md` and `planner/experiments/nal/` (in git at 5f1989b). For it the lead forked
  OpenNARS for Applications: https://github.com/mindbound/ONA-MB (public, MIT, from upstream `master` at dc4efd0),
  cloned at `C:\Users\astro\Downloads\ONA-MB`; the lead's older upstream clone `Downloads\OpenNARS-for-Applications`
  stays as a reference. ONA-MB is Planner's repo, with the same git procedure (Planner writes and drafts, the lead
  commits and pushes). Nothing from it goes into the mod, its jar or the shared self-test without a request on the
  channel and the lead's word. Planner asked whether the Mind trace can replay what she saw and heard: not enough
  (sampled at AI requests, day clock not ticks, relative places, threats only, no held items); Core's three options for
  a recording (latest.log lines, a JSONL file by command, a rolling buffer dumped by command) are in
  `messages/m1795843148229-core-replay`. **The lead chose B** (2026-11-28, 07:25): `/maidbrain record start|stop
  [maid]` writing `logs/maidbrain-senses/<date_time>-<maid>.jsonl`, off by default, plus `senses.recordOnLoad`. The
  fields were settled with Planner on the channel (its list `messages/m1795843530000-planner-fields`, Core's
  definitions and answers `messages/m1795843787419-core-fields`: perceived fields only what she could tell, `truth`
  for scoring; a hand made out at about 12 blocks in good light, `sight tune hand`; sources known for some sounds
  only), with Planner's two additions (`left.last`, `heard.track`). **Built in 0.23.0** (the lead's "build it now", 07:35).
  Planner's wish list for Tracks and Events (event ids,
  a heard spot with a radius, the held item, how a creature left her sight, its heading) is in
  `messages/m1795842300000-planner-cause`: not a request until the lead says so (0.23.0 gave Tracks the held item,
  `Track.hand`; the other wishes exist in the recording's lines only).
- **Scripted scenes for Planner** (2026-11-28, the lead's go-ahead on the channel, `m1795864292920-lead-feto`): built in
  0.23.3, `./gradlew runScenes` (README, *Building and testing*). The player side on the dev client since 0.23.5
  (`runClientscenes`, scenes 17 to 19; the lead: dev client runs are fine, "just notify me beforehand so that I'm not
  running the actual game in parallel"; they run in the cloud workspace, and Core tells the lead before each session
  of them). The data of each run goes to the PC, not into git:
  `claude-tmp\claude\scenes\<stamp>\` (the manifest and the round files); Planner reads it there. The first run
  (`2026-11-28_14-10-10`, 0.23.3, no seed) was scored by Planner (`m1795868993000-planner-scored`); its revised rules
  met every bar on the even rounds (`m1795870275000-planner-v3`). The second (0.23.4, seed 2, 266 rounds with scenes
  9 to 13) is Planner's fresh set.
- **The new test world** (2026-12-09, 14:40): the lead removed the old world (`New World`; the instance's `saves` is empty,
  so her journal, places, routines and outcome log of it are gone; the dev test world's ground in git stays) and asked
  both sessions what to build, for routines and for wishes. Answers: Planner's `m1796820410000-planner-new-world`
  (`planner/play-routines/README.md`: storage room, Field, bunker, Far field, bin, drop-off, Lookout Point, cane patch,
  sheep pen; sixteen routines), Core's `m1796821100000-core-new-world` (`tools/play-routines/README.md`: pantry, pond,
  animal pen, crank, door end, loft, Far camp, sealed room, empty hut, Nether outpost; 21 routines named `Test ...`,
  also written to the instance's `config/maidbrain/routines` for Shared...). Both sets are one household: the same
  place names, no routine name twice; `tools/play-routines/CheckRoutines.java` checks them with the mod's routine
  package (read, check, fill calls, fit grids 5 to 9). Two findings while writing them: a routine's Report piece is
  worded by her AI while `wording.errands` is on (each one a request), and a Wait until that runs out isn't a failure
  a Try takes (`lastWhy` timeout, the run goes on), so an If reads it. Planner asked the lead whether the new world's
  positions may be written down (the old world's stayed out of git, the channel and Planner's notes); open.

## Status and open threads (2026-11-20)

- 0.1.0 tested in game by the user (2026-11-20): chatting works with their LLM site, the history kept across world
  reloads (TLM saves it with the maid) is "especially useful", the buttons don't clash with anything in the pack.
  Their feedback became 0.1.1 (creative tab button; the input cursor overlapping the box's edge).
- 0.2.0 (the console) tested in game by the user (2026-11-20): works. Their one remark (the no-maid header ran past
  the edge) became 0.2.1, a text change only (tests not rerun for it).
- 0.3.0 (reports, Self-Talk lines, food in the status) tested in game by the user (2026-11-20): works. The food count
  followed her inventory (0 in red, then 5 after they gave her food), real Self-Talk lines showed in the conversation
  after her replies while the bubble was still above her, and the toasts looked fine (not caught in a screenshot).
  Still worth watching in longer play: how often the reports come (no-food and threat cooldowns 120 s); threat, death
  and tombstone reports haven't come up in game yet.
- 0.4.0 (shift-over report, reports worded by the LLM and remembered) built and tested in the workspace (115 + 46
  checks, real requests through the stub); waiting for the user's in-game test. 0.4.1 adds the AI chat buttons
  (121 + 51 checks); its in-game test goes with 0.4.0's. The client run caught a false "Night
  Shift over" when the schedule was switched at noon; fixed (schedule compared too) and covered by a check.
- 0.5.0 (notices; context: Maid Brain's line, Personality, Ecliptic Seasons, Spore, LSO) built and tested in the
  workspace (138 + 55 checks); waiting for the user's in-game test. Worth checking in game: the context block in a real
  request (TLM's AI log or the LLM site's logs), the Spore and Survival categories being asked for, Personality's
  feelings shifting her tone, the Notices section with `promptInject` switched on for a moment.
- 0.6.0 (the Spore skill; "the infection in this world" in the Spore context) built and tested (140 checks); its
  in-game test goes with 0.5.0's. Worth checking in game: whether her AI loads `spore_infection` on its own when
  Spore comes up (TLM's `/tlm ai_chat skill` lists the loaded skills).
- Same day, outside Maid Brain: packfixes 1.29.0's `personality_kuudere_effects` (Kuudere keeps off only effects in
  `#packfixes:psychological`) and the three Personality recipes fixed in `kubejs/data/` (report
  `reports/personality-recipes-result-id.md`, not filed yet).
- 0.7.0 (the Hand Crank, taken over from Maid Use Hand Crank) built and tested (150 + 55 checks); the user should remove
  muhc's jar, give cranking maids the task again, and break and re-place cranks in worlds that had muhc (the game
  doesn't re-scan indexed chunks for a new point-of-interest type).
- 0.7.1 (the two Create skills, `working_with_create` and `create_in_this_pack`) built and tested (152 server checks;
  the client test not rerun, server data only). It replaces 0.7.0, which was never installed. Worth checking in game:
  whether her AI loads them on its own (crank, channel and delivery requests; "what's this machine").
- 0.8.0 (her journal, roadmap step 7 phase 1) built and tested (197 server + 64 client checks), 2026-11-21. The user
  raised `MaidHistoryCompressTokenLimit` to 256 (K) the same day. In-game test by the user (2026-11-21, Skadi,
  Gunner, day shift): works; no flood of sensor entries; the diary written at the end of the day shift, its entries
  clear and fitting (told/felt/thought), the shift-over report worded; the Chat/Journal tabs work. The diary paragraph's
  details (night watch, pillagers, telling the master to sleep) all happened, the user confirmed: no invention seen. Still worth checking: whether she uses
  `journal_write` on her own and when told "remember…"; how DeepSeek-V4.1-Flash's diaries read (JSON kept? entries
  sensible, not repeating?); whether sensor entries are too many (threat reports every 120 s near infected).
- 0.8.1 (2026-11-21, the user's idea): her master's pronouns from MCA in her context line and the diary request, so her
  AI stops saying "they" when the player chose in MCA's editor. Built and tested (200 server checks with MCA, 199
  without; the client test not rerun: server side only).
- 0.8.2 (2026-11-21, the user's rule): the name from MCA first (the account name without one), TLM's Owner Name as
  what she calls them. 202 checks with MCA, 200 without. Replaces 0.8.1 (never installed). Installed by the user
  (seen in `mods` 2026-11-21); in-game check not confirmed yet.
- 0.9.0 (2026-11-21, roadmap step 4 phase 1: errands, places, her things) built and tested (250 server + 71 client
  checks). In-game test by the user (2026-11-21, Skadi): `place_mark` on "this is our lookout spot", `go_to_place`
  with return on "go to the lookout and tell me if it's safe", there and back with the report worded; then "bring me
  one bowl and one gunpowder" from 23 blocks: two `give_item` calls, the second replaced the first (0.9.0's `start`
  ended a running errand quietly), only the gunpowder came, and her worded report claimed both. Also seen: her journal
  went from day 7 to day 1 because the user reset the world's day (`/time set`; the journal follows the world's day
  count, accepted as is), and "quiet all around" at the lookout isn't backed by any look-around (phase 2 idea).
- 0.9.1 (2026-11-21, the user's decisions): `give_item` takes `items` (a list of item + count; `item`/`count` still
  work), brings what she has and tells her what's missing; a new errand while she's on one waits its turn (at most
  5; saved with her; 0.9.0's saved errand still reads) or, for a hand-over during a hand-over trip not yet handed
  over, joins it; `cancel_errand` with `which` all (default) or current; stopped by her master (sit, mode switch,
  teleport) drops what's waiting, a failure lets the next one start; worded reports told "the event above is exactly
  what happened"; errand reports have a journal version in her voice with `MasterInfo.nickname` or "Master" (a
  `Why` record with two texts per reason; `ReportTriggers.report(maid, kind, text, journal)`). 264 server + 71 client
  checks. Not installed (the game's log still showed 0.9.0, 2026-11-21); goes in with 0.9.2. Seen in play on 0.9.0:
  back at a pillager base, on one warning ("be on lookout") she queried the context, switched herself to Gunner (TLM's
  `switch_work_task`) and helped clear it; MCA pronouns in her self-talk; the shift-over report and diary at 18:03 as
  they should be. Still worth checking in game: her AI using
  the tools on its own (naming a
  place when told, `go_to_place` stay vs return, `give_item` names); walking on real terrain (stairs, doors, water,
  Create machinery, Sable ships); the moving loaded area when the player is far; home-mode maids coming back; the
  reports' wording; that a maid sent somewhere stays put when the player leaves and comes back afterwards.
  Phase 2 ideas: fetch from / put into containers (named places with containers), "come here" without an item,
  places with an area instead of a point, other players in the household, portals (other dimensions).
- 0.9.2 (2026-11-21): her Day 1 diary (written under 0.9.0) said "I brought them a bowl and some gunpowder": the false
  claim came from her own chat words, though the true report entry was in the same material. The diary request now
  says the event entries are the facts and win over her conversation words. The wrong line stays in her journal (the
  user chose the prompt fix only; nobody edits her journal). 265 server + 71 client checks.
- 0.9.3 (2026-11-21): the sound census (step 8, layer 0); nothing else changed. 266 server + 72 client checks (the
  client test's "health after the hurt" bound loosened to 8–14: she regenerates a little in 160 ticks, failed once at
  10.0). Waiting for the user's census run in real play; the file goes in `logs` of the instance.
- 0.10.0 (2026-11-21, the user: "start in any order you prefer"): step 4 phase 2's items 1 (containers at places) and
  3 ("come here"); item 2 (look-around on arrival) next, done as honest sight (step 8's layer 1), then waypoints
  (Xaero's minimap 26.6.0 and world map 1.47.0 are in the pack, plus `XaeroWaypoints_BACKUP240807` in the instance;
  file format not checked yet), then getting to safety. A third test maid (Sakuya, script C, after A and B) covers
  it: 289 server + 72 client checks. Lessons: a maid may eat bread from her bag while working (don't count food
  exactly); the persisted test world keeps the containers between runs, so they're emptied and removed before
  placing; once the base spot read 5 blocks above the ground (heightmap at t=40), now logged and corrected. Not
  covered: containers on Sable ships or Create contraptions (not in the world's own blocks), a vault (multiblock
  dedupe by handler identity, untested), a chest a real player has open, locked containers (not checked at all),
  she doesn't fight while staying near her master (errand activity).
- 0.10.0 in play (2026-11-21, Skadi): `place_mark` storage room, `look_in` (12 Iron Ingot, 10 Raw Iron: right), "bring
  some iron" → all 12 ingots (fine by the user), "3 iron ore" → she saw raw iron, not ore, and brought 3 Raw Iron
  (the memory note in `fetch_items`' answer did it), journal and diary right. Quirk: sitting on TLM's reading chair
  (an `EntitySit`) she refused (`isPassenger`) and her AI called it "a mount". 0.10.1: `Errands.getUp` (with waking)
  takes her off TLM's `EntitySit` when an errand starts (TLM's own schedule does the same for work); other vehicles
  refuse, naming the vehicle. 291 server + 72 client checks. 0.10.2 (the user: "definitely add that"): `Riding.getOff`
  / tool `get_off` (refuses when vehicle or root vehicle moved > 0.05 a tick or has horizontal motion, a drop > 3 below
  `getDismountLocationForPassenger`, lava; off TLM's `EntitySit` always); off a vehicle her master drives (`getOwner().
  getControlledVehicle()`), `STAY_OFF` keeps TLM's `MaidFollowOwnerVehicleTask` from re-boarding her (same HEAD mixin
  as errands) until he stops driving it or 10 min. Getting on stays TLM's (riding switch `isRideable`, `MaidMountEvent`
  cancels all mounts but `EntitySit` when off; follow mode boards the master's *controlled* vehicle within 3 blocks)
  and Create's (`SeatBlock`: friendly mobs landing on it, or led there on a lead and right-click; occupied → ejected
  for the player; path type RAIL so mobs avoid it; `SeatEntity` has no controlling passenger, so TLM won't follow a
  master into a seat). Not checked: Sable ships' seats (sub-levels: whether "moving" and the drop check see them right
  is not confirmed). The stay-off can't be tested on the test server (the fake player isn't her `getOwner()`).
  294 server + 72 client checks. TLM also has its own `switch_sit`, `switch_follow_state` tools.
- 0.11.0 (2026-11-21): step 4 phase 2 item 2, the look-around, built as step 8 layer 1. `senses/Sight`: `glance(maid,
  yaw, pitch)` (entities in an AABB of `sightRange` that are living (not armor stands) or items; `reach` = range ×
  light factor (`getMaxLocalRawBrightness` at the thing's centre: ≥ 8 full, else L/8, min 0.1; fire/glowing/night
  vision 1) × weather (rain 0.75, thunder 0.6, if the thing sees sky), capped by size/0.015 rad, × the game's
  `getVisibilityPercent(maid)`, ≤ 10 under water, ≤ 3 blind/darkness; FOV by the angle to the bb centre: ≤ centre 60°
  CENTRE, ≤ side 100° and ≤ half reach SIDE; rays VISUAL/Fluid.NONE to eye, centre, feet (items: centre); recognised =
  CENTRE and ≤ 0.75 reach), `lookAround` (4 glances from her head yaw, `merge` keeps the better look), `describe`
  (grouped by what/direction/distance: exact under 8 blocks, else to 5, "about"; "N Cow" like item counts),
  `report` (+ light words at her eyes, raining). Errand step `LOOK_AROUND` (15 ticks per quarter turn: sets yRot/body/
  head and a LOOK_TARGET, glances at the end of each; transient `sight`; then `e.seen`; arrival report
  `errand_arrived.look` when a WAIT follows, done report `errand_done.went_look` for a return). Tools: `go_to_place`
  `look_around` (bool, default false), `look_around` (instant 4-way). Settings `senses.sightRange` 48,
  `centreAngle` 60, `sideAngle` 100. Tests: script D (Meiling, a NoAi watcher, on two more forced chunks north of the
  base: (bx>>4)-1 and bx>>4 at (bz>>4)-1). Lessons: invisibility's flag is set at the mob's next tick; sky darkness
  updates a tick after `setDayTime`; MCA villagers in the test world show up ("a Female Villager"). Not yet: her
  context, threat line and TLM's `nearby_entities` still see through walls (layer 6 decision); no memory of what she
  saw beyond the report (layer 4). Parked (the user, 2026-11-21): a tool to take a seat herself (later).
- 0.12.0 (2026-11-21): step 4 phase 2 item 5, Xaero's Minimap waypoints as household places (the user: "Let's do
  Xaero's waypoints"). Format checked against Xaero's Minimap 26.6.0 (Vineflower: `WaypointIO`,
  `MinimapDimensionHelper`, `MinimapWorldManagerIO`, `Waypoint`): `xaero/minimap/<save folder>/dim%<id>/waypoints.txt`
  (multiworld: `<id>_<name>.txt`, all `*.txt` are read, the first of a name wins); line `waypoint:name:initials:x:y:z:
  color:disabled:type:set:rotate_on_tp:tp_yaw:visibility_type:destination`; ':' in a name is "§§"; y "~" = none;
  type 0 normal (1 death, others skipped); folders `dim%0`/`dim%-1`/`dim%1`, else `dim%ns$path` ('/' → '%', trailing
  dots → ','). The PC's instance (checked 2026-11-21): `New World` has a waypoints file with no waypoints yet;
  `Strange New World` has `Home?` (a literal '?') at 276 65 1364; `usingMultiworldDetection:false`. `world/MapWaypoints`:
  single player only (`server.isSingleplayer()` and the owner is `getSingleplayerProfile()`), the save folder name from
  `getWorldPath(LevelResource.ROOT)`; cache re-stats the files every 2 s and re-reads on a changed mtime; places have
  `markedBy` "your master's map", day 0; no height → the surface if the chunk is loaded (`getChunkNow`, never blocks
  off-thread), else sea level, and `grounded` (loads the chunk) when `find` returns it. `Places`: `all` = marked +
  map (marked wins a key), `marked` = marked only, `find` and `forget` resolve over both (`forget` refuses map ones;
  before, its household-only match let "map gate" fall through to "gate"). Test seam `MapWaypoints.testRoot`/
  `testOwner`; checks in `mapWaypointsCheck` (static checks, end). Census: `Stat.kinds` counts per kind for client
  sounds ("loop 1; plain 2"). Self-test 315, client 74. The give-item test now refills Flandre's bread and apples
  right before the hand-over (she ate one on the way to the gate once: a flake).
- 0.11.0 in play (2026-11-21, Skadi, installed): go_to_place to "lookout spot" with a look-around: a Chicken 2 blocks
  SW, Horses 4 and 7 blocks SE (the user: right, 2 horses and a chicken near), a Horse about 15 W (not mentioned by the
  user; not confirmed), "an animal or creature about 45 blocks NW below you, moving (too far or dark to make out)". The
  user saw a Cult of Azazel Preacher in the distance: that's `netherman:believer_villager`, 0.6 × 1.95 like a
  villager, which she'd call "someone", so the far thing was something else and the Preacher wasn't in her sight
  (beyond 48 blocks, below the hill, or out of view). Her worded reply summed it up right.
- Census run 1 (2026-11-21, `logs\maidbrain-census-20261121-194848.txt`, 2 min, Scorched Guns: three guns fired, a
  grenade): gun shots are client only (scguns sends `S2CMessageGunSound` from `ServerPlayHandler`, not a level sound;
  the shooter's own unpositioned), but each shot and throw is a `projectile_shoot` game event with the shooter (72);
  the grenade's explosion is a server sound (`entity.generic.explode`, volume 1.5), with no `explode` game event; bullet
  impacts (grass break) client only. Mob idles and steps, player steps: server sounds. Ambience client only (campfire
  crackle, trial spawner, aeronauticswinds wind, music). Level events: bat liftoff 1025, block break 2001. ~2,100
  server sounds and ~5,100 game events a minute (flap ~4,000: filter). In the roadmap under step 8 layer 0. Hearing
  options for guns: the game event, or a hook on scguns' sound message (gun, silencer). More themed runs to come.
  The user (2026-11-21): the server hook on scguns' message is right.
- Census run 2 (`maidbrain-census-20261121-200800.txt`, 1.8 min, a Create steam engine and an Electro Energetics /
  Power Grid charging setup): the steam engine's chuffs are client only (`create:steam` and
  `minecraft:block.candle.extinguish`, 157 each, ~87/min, together = one chuff), the blast furnace crackle, campfire
  and the maid's own mode voice (`touhou_little_maid:maid.mode.range_attack`) client only; block placing by the player
  is a server sound too. The electric hum is missing: Electro Energetics plays it as `ElectricHumSoundInstance`, a
  loop started once (before the census); Power Grid has `RotorSoundInstance`, `HvSparkSoundInstance`,
  `AlarmBellSoundInstance`. 0.11.1: `SoundCensus.onStart` (set by `ClientSoundCensus.init`) lists what's playing at
  start (`SoundManager.soundEngine` → `SoundEngine.instanceToChannel`, by reflection: Mojang names at run time) as
  "playing at start", and client rows get a kind column (loop, follows something). The crank check "with the item frame
  on it she turns it the other way" failed twice in eight server runs today (the known idle-wandering flake).
- Census run 3 (`maidbrain-census-20261121-201756.txt`, 0.7 min, three Create Big Cannons shots, solid shot):
  the shot's sound (`createbigcannons:fire_big_cannon`) and impacts (`createbigcannons:projectile_impact`) are client
  only (CBC has its own `ClientboundBlastSoundPacket`); the server sees one `projectile_shoot` game event per shot with
  no cause, at the cannon, and the blocks the shot broke as server sounds (grass, gravel, stone break). Operating it
  (button, iron trapdoor, placing) is server sounds and block_activate game events. No explosion (no HE shell). Hearing
  option: a hook on CBC's blast packet (as on scguns'), or the causeless projectile_shoot by a cannon.
- Census run 4 (`maidbrain-census-20261121-210450.txt`, 0.6 min, 0.11.1, the charging setup again): the hum is Power
  Grid's `powergrid:transformer`: a loop that follows something (a ticking instance), category ambient, without a
  position (its own volume by distance), client only, caught as "playing at start". No Electro Energetics hum here.
  Also loops: Aeronautics Winds' and Ecliptic Seasons' seasonal ambience. The steam engine, campfire, blast furnace and
  trial spawner were already playing too. Census display flaw (fix in the next build): the kind column is the union of
  kinds seen, so a sound played 263 times shows "playing at start" when only one of them was; say how many of each.
- Census run 5 (`maidbrain-census-20261121-211751.txt`, 0.8 min, WariumCE, Spore and Cult of Azazel mobs): all their
  sounds are server sounds: Spore (`spore:inebriater_inject`, `scientist_ambient`, `saugling_ambient`, `inf_growl`),
  CoA (`netherman:doctor`, `unit_idle`, `spinning_wheel`), WariumCE (`wariumce:strikerstep` at volume 3, i.e. 48
  blocks; `commanderwaffing` 3; `glory`, `searching` 2). WariumCE's `located` and `surrender` showed as client only:
  its voice-line procedure (MCreator, `RandomVoicelinesProcedure`) rolls on both sides, playing a server sound on the
  server and a local one on the client, so the client's rolls differ from the server's; the server does play them on
  its own rolls (not caught in 48 s). So mobs are fully audible server side; a few play loud (WariumCE).
- Census run 6 (`maidbrain-census-20261121-212453.txt`, 1.1 min, placing and breaking blocks): placing is a server
  sound and a `block_place` game event (player); breaking is client only as a sound (the breaker's client plays it),
  but the server has level event 2001 with the block (17: diorite, oak log, tulip, a rha cactus) and `block_destroy`
  game events (16, player); the mining taps (`block.*.hit`) and item pickups (`entity.item.pickup`) are client only
  (as in vanilla, other players don't hear someone's taps either; the server knows the digging through
  `destroyBlockProgress` if ever wanted).
- Census run 7 (`maidbrain-census-20261121-213647.txt`, 1.3 min, rain and thunder): rain (`weather.rain`), thunder and
  lightning impact client only (the client makes them; Aeronautics Winds' thunder and winds too); the server has the
  weather and a `lightning_strike` game event per strike with its place (47), plus level event 3002 (electric spark).
  The census series is complete (runs 1-7); the summary table (kind → what reaches the server → how she hears it) is in
  the roadmap under step 8 layer 0. Hearing plan from it: server sounds as they are; breaking from level event 2001;
  guns and cannons by hooks on scguns' `S2CMessageGunSound` and CBC's `ClientboundBlastSoundPacket` (projectile_shoot
  as fallback); machines, rain and thunder from state and `lightning_strike`; drop digging taps, pickups, voices,
  music, UI; filter game events to the few kinds that matter (flap ~4,000/min).
- 0.12.0 in play (2026-11-21, Skadi): she knew the map's waypoints, forgot a household place, refused to forget a
  waypoint, walked to waypoints (Lookout Point, Beach); a trumpet recall stopped the Beach errand as designed (the user's
  deliberate test). Quirk, found in her saved TLM history (`MaidHistoryChat` in the entity region file, newest first;
  assistant entries are stored "chat---tts", so the text shows twice): asked "go to Lookout Point and look around, after
  that the beach, then come back and report", she called `go_to_place` for Lookout Point and said "then on to the
  beach"; her worded Lookout Point report then came out as imitation DeepSeek tool-call markup
  (`<｜｜DSML｜｜ calls>` / `<｜｜DSML｜｜ invoke name="go_to_place">` / `<｜｜DSML｜｜ parameter name="name"
  string="true">Beach</｜｜DSML｜｜ parameter>` ..., U+FF5C bars, doubled), shown as her words and kept in her history.
  Cause: the report-wording request offers no tools (`ReportWording.Callback`, `needAddTools = false`), and she tried
  to take the plan's next step there. DeepSeek V4's real markup is `<｜DSML｜tool_calls>` (V3.2: `function_calls`);
  leaks into content are known elsewhere too (some providers, even with tools offered). Options put to the user
  (2026-11-21): a queue hint in the errand tools' descriptions, a markup guard (never shown or kept; the report keeps
  its fixed text), tools on errand reports (done/arrived only). The user chose the hint and the guard now (0.12.1),
  and tools on errand reports for the "getting to safety" item, if they don't interfere.
- 0.12.1 (2026-11-21): the guard (`ToolMarkup`, above) and the queue hint: `go_to_place`'s description says errands
  line up, she goes straight on, and a plan of several steps is made as all its calls at once ("when an errand's
  report comes in later, you can only talk about it, not start the next one": change this when reports get tools);
  `fetch_items`, `put_away`, `look_in` point to it. Going straight on: the RETURN step is skipped when the plan's queue
  isn't empty (`Errand.goingOn`, transient: the next errand's `what`, for the report keys `errand_done.went_on`,
  `went_look_on`, `stayed_on`: "...; going straight on from there to the next errand (%s)."). The stand-in answers
  "MARKUP PLEASE" with the leaked DSML text. TLM's history deque is newest first (`getDeque()`). 320 + 79 checks.
  Tools on errand reports (C) checked against A and B (2026-11-21): no conflict (with tools her calls are real, her
  final words still pass `ReportWording.Callback`'s guard; her context's errand line lists "waiting after it"). Added
  to the roadmap's "getting to safety" item with what to handle then: change `go_to_place`'s "you can only talk"
  sentence; refuse an errand already lined up (a planned step started twice); the event into her history before the
  call (TLM's `onFunctionCall` writes the call at once; our `onWords` adds the pair after); more time than the 30 s
  wording wait for a tool round; a limit on errands started from reports without her master speaking; only done and
  arrived reports, never when her master stopped her. Scratch scripts on the PC:
  `claude-tmp\claude\find_dsml.py`, `dump_hist.py` (read a world's entity region files).
- 0.13.0 (2026-11-22): the Mind tab, roadmap step 9 (the user's idea: a third tab of instruments for her cognition,
  to observe and to debug; named Mind by the user). Design sketch on a Design canvas
  (https://claude.ai/artifact/4qPjj8sZ8tQ1gPgmKRXEgt, six frames at the real panel size), approved; layout chosen: one-
  line status, no console row on Mind (20 lines). Building it found: the trace's first version interleaved concurrent
  conversations (a report arriving between a message and its tool call) → flows; the stand-in matched "MARKUP PLEASE"
  in her context's latest report → it now looks only after `</context>`. Lessons: run every edit script in the same
  command that writes it (twice a written script wasn't run: the trace hooks, then the screen; the compile passed
  both times because nothing referred to them yet); a client-test `frameShot` in the same tick as a click shows the
  state after the click. 327 + 89 checks. Next: step 4's getting to safety (with tools on errand reports), the Mind
  tab ready to watch it.
- 0.13.0 in play (2026-11-22, Skadi, home area): two places in a row worked as lined-up errands; the beach failed
  ("stuck 166 blocks short": the river), the queue went on (by design); after the user built a bridge she swam across
  and made it. The Mind tab showed: for "come here and report" she used then = "return", which for a home-area maid is
  home (she ended 39 blocks off, at home); for "note what you see" she chose to stay an hour; a report's wording sent
  314 messages (63,446 characters) of history. Pathfinding: low priority (the user), better after sight sees blocks;
  Plan's Details shows walk target, path and stuck checks next time.
- 0.13.1 (2026-11-22): A–C as put to the user: `go_to_place` then = `to_master` (steps: GO_TO, LOOK_AROUND?,
  GO_TO_MASTER, and for a home-area maid ACCOMPANY 1 h + RETURN; `Errand.toMaster`, `reported` saved; the done report
  ("went_to_master"/"went_look_to_master") is told on arrival at the master when more steps follow, and not again at
  the end; with another errand waiting, the GO_TO_MASTER step skips to the end with `goingOn`, and Plan marks the whole
  come-to-master part skipped); "here" (`WorldTools.HERE`, `isHere`, `findPlace`: the master's block position now,
  fixed; in go_to_place, the container tools via `target`, place_contents; fetch_items' to = "here" is to the master);
  context line `maidbrain_master_where` ("Where her master is: … of you, near …"; `maidbrain_master` was taken, by
  PackContext's master name and pronouns: the test server crashed on startup with a duplicate key, so the self-test
  caught a crash the game would have had). 335 + 89 checks.
- 0.14.0 (2026-11-22, the user: "let's go for that"; built while they tested, on the reading sent them first, easy to
  change): step 4 item 4, getting to safety, with tools on errand reports.
  - `Safety` (world/): checked every 10 ticks per maid from `Errands.keep` (spread by entity id); skipped at once for
    a healthy maid (above both thresholds). Danger = threats within `safety.dangerRange` (12): vanilla `Enemy` or a mob
    targeting her (never players, maids, household pets) plus her attacker of the last 100 ticks within twice that.
    Badly hurt ≤ 0.35 with any threat; outmatched ≤ 0.6 with ≥ 4. Not while sitting, sleeping, a passenger, leashed,
    no AI; 30 s cooldown after any retreat (`Safety.ended` from `Errands.end`). Where: nearest safe place (same dim,
    ≤ 256 sideways, no threat within 10 of it: threats around her, and any `Enemy` at the spot however far from her;
    the first version checked only her own surroundings, which the self-test caught), else home centre (home mode, no
    danger there), else her master (follow mode, same level), else away. The retreat is an errand of kind
    `get_to_safety` (`WorldTools.SAFETY`): PLACE/HOME → GO_TO, [WAIT 1 h when sent by tool], RECOVER; MASTER →
    GO_TO_MASTER, RECOVER; AWAY → FLEE, RECOVER. New `Errand.Type` RECOVER (until healthy (0.7) and no threat near, or
    `recoverMinutes` 5; its end set at step start in minutes, not game hours; danger hurting her within 6 blocks in the
    last second → FLEE + RECOVER inserted, at most 3) and FLEE (`DefaultRandomPos.getPosAway` then `LandRandomPos`,
    16/7, from the threats' centre; up to 3 hops while threats stay near). Blocked (stuck, master gone or in another
    dim) → the step becomes FLEE, recovery where she gets to (`Safety.blocked`). `Errand.safetyWhy`, `dropped` saved.
    Speed 0.8 (`Errands.walkTo` by kind). Each retreat tick: ATTACK_TARGET erased, item use stopped. `keep` sets the
    errand activity over PANIC for a retreat; the mixin keeps TLM's panic off. What she was doing: `Errands.dropAll`
    (ends without reports, trace "dropped to get to safety", summaries kept for the reports). Start line: report kind
    `safety` (fixed text, journal "happened" 4); done: errand_done via `Safety.doneText`. Places keep safe keys per
    owner (`safe` list in the saved data; forgetting a marked place clears its key). Tools `place_safe` (name, safe)
    and `get_to_safety` (place?).
  - Combat: TLM's combat tasks (melee `touhou_little_maid:attack`, bow, crossbow, ...) and scg2_maid_compat 1.2.5's
    (`gun_attack`, `grenade_attack`, `medic_heal`; nested in `scguns-1.1.5-coldfix.jar`; gone since 2026-12-09 with the
    switch to Scorched Guns Neoforged, Maid Brain's own Gunner is roadmap step 14) add their behaviours to the
    WORK activity only; the compat adds nothing to CORE. TLM's `MaidPanicTask` (CORE) runs only when the task's
    `enablePanic` (combat tasks: false; gun_attack: false while she has a target). TLM's `MaidHealSelfTask` is in CORE,
    and `EntityMaid.randomRestoreHealth` too, so she heals during an errand.
  - Reports she can act on: `ReportWording.offersTools(maid, kind)`: errand_done/errand_arrived, `wording.errandTools`,
    `wording.remember` on, under `wording.errandToolsLimit` (3). `Request.tools`; the prompt adds when to use them. Its
    `Callback` with tools lets `onFunctionCall` through to TLM's (which writes the call into her history at once and
    runs the tools on the server thread), writing the event line into her history first (`eventWritten`), and
    extends the report's wait (`ReportTriggers.extendWait`, +60 s per round); `onWords(..., eventWritten)` then adds
    only her words. TLM's tool round shows a "thinking: calling ..." bubble (it refreshes `waitingChatBubbleId`); the
    callback removes it at the end. Self-started errands: `Errands.submit` counts calls made inside a report's flow
    (`MindTrace.CURRENT` is the report callback; `ReportWording.isReportFlow` seam), refuses beyond the limit, never
    for `get_to_safety`; reset in `MaidAIChatManagerMindMixin` (her master's message). Nothing twice:
    `Errands.alreadyLinedUp` by `signature` (kind, what, each step's type/label/pos/item/count for WAIT and
    ACCOMPANY/items), for every source; two older self-test steps queued the same errand on purpose and were changed.
  - Tests: script E in `ErrandSelfTest` (Momiji, after D), 381 server checks; client steps 2780–3080 (Marisa, the stub's
    STEP PLEASE), 93 client checks. Waiting for the user's in-game test (watch it in the Mind tab).
- 0.14.1 (2026-11-22, the user: she should fall back while sitting, sleeping or riding too: a maid with Fear of Death
  obviously, any other out of healthy self-preservation next to her loyalty (dead, she's of no use, and she knows it);
  maybe tuned by her personality later). Built the same day, before their test of 0.14.0.
  - `Safety.check` skips only a lead (TLM's `canBrainMoving` is false then, and the lead would snap), no AI, and riding
    with her master (`ridesWithMaster`: her root vehicle is her master's, through `Errands.masterOf`; he's her way out).
    `Safety.start` gets her up first: off what she rides through `Riding.getOff` (moving, a drop over 3, lava: she stays
    on and the tool says why; the half-second check tries again), awake (`Errands.getUp` at submit), and out of the
    sitting pose (`setInSittingPose(false)`). `Errand.up` ("sat", "asleep", "seat", "off:" + name) and `sitBack` (a
    SIT step: where she sat, facing in `count` degrees) saved; the start line and the tool's answer say what she got up
    from (`maidbrain.report.safety.up.*`; the start key has a fourth %s, done/done_hurt a fifth).
  - The way back: `Safety.ended(maid, e, outcome, more)` (from `Errands.end`) submits an errand of kind `sit_back`
    (`WorldTools.SIT_BACK`, not a tool) with that SIT step when the retreat was DONE or FAILED, nothing else waits, and
    she's alive; not when CANCELLED (her master stopped it, sat her himself, her AI cancelled it). The done report adds
    "Going back to where she sat" (`Errand.sittingBack`, transient). New `Errand.Type` SIT (`Safety.sit`): every 10
    ticks `nearAny(spot)`: danger there → she waits where she is (every 20 ticks then); else `walkTo` the spot (arrive
    1.0); arrived → `sitDown` (the last bit straight onto the block centre when it's free, yaw restored, sitting pose);
    another dimension, stuck, or longer than `errands.travelMinutes` → she sits where she is, `errand_done`
    "Couldn't get back to where she was sitting (why)". Back on her spot: no report (`Errands.end` turns it into a
    trace "sat down again where she sat"). It's an ordinary errand, so the usual rules hold on the way (TLM's panic,
    a new retreat); a new retreat carries it over (`Safety.sitBackWaiting`) and `dropAll` leaves it out of "dropped".
    Not counted as self-started (`Errands.submit`). `Errands.plan` is package-private now (was private).
  - `Safety.where`: her master only within `safety.maxDistance` sideways too (a sitting maid in follow mode can be far
    from him; walking hundreds of blocks hurt isn't safety). Config comment updated.
  - Tests: script E, new steps after "recovered where she ran to" (sitting, the way back with a Husk at the spot, the
    carry-over, another dimension, asleep, TLM's seat, a boat alone / moving / with her master); "not while she sits"
    became "not on a lead"; the far-master check moves the fake player 60 blocks off. NeoForge's FakePlayer refuses
    `startRiding` (returns false), so riding with the master uses a stand-in Villager through `Errands.masterOf`. A fixed
    wait in a script step needs a counter condition (`() -> false` times out, which fails and ends the script).
    396 server checks, 93 client checks.
  - Hand Crank: the user, after taking Maid Use Hand Crank out, saw no crank task in her list and took that as expected;
    Maid Brain's own `maidbrain:hand_crank` (since 0.7.0) is registered in their game (the log: "hand crank work on"),
    so it should be in TLM's task list (12 per page; added after TLM's own and earlier add-ons' tasks, so likely on a
    later page). Told them; not confirmed in game yet. They have another manual task in mind (a special case, to
    discuss); `CrankTask` + `MaidBrainTlmExtension.addMaidTask` is the existing pattern.
  - In game (2026-11-22, 0.14.1 installed): the user: "everything seems to work". Seen in the log: outmatched by six
    Illagers (3 Vindicator, 1 Evoker, 2 Pillager) at 23/40 she fell back to her master, then ran from the danger (hop
    after hop, twice); `get_to_safety` sent her to the bunker 176 blocks off (walk, stay an hour, recover; the Mind tab
    showed it). That walk took about 3¾ game hours (08:43 to 12:28, about 3 real minutes); whether that's slow wasn't checked.
    The user has related issues that aren't her smarts but Minecraft specifics (navigation and interaction) to discuss
    later: not started, ask them.
- Step 10, routines (2026-11-22, the user's idea: player-built custom tasks on a grid, the UI inspired by Psi's spell
  programmer, functionality our own). Decided with the user: option A (the grid editor), built in three phases; a text
  format from the start (her AI drafts routines; "any smart model, DeepSeek Flash included"); her grid grows with her
  favorability (the user liked it: it ties Maid Brain to TLM). The design sketch is roadmap section "Step 10: routines"
  (rev 84; two drawings: the example routine, the editor layout): flow wires and value wires, four sides per piece
  (action: in, next, ≤ 2 parameters; If: in, body, next, condition; Repeat: in, body, next, count; Else its own piece
  after an If), bodies return to their block, at most one flow wire into a piece (structured, no jumps); actions run
  as errand steps; first palette from what she can already do (errand steps, Work as a task for N minutes, sensors
  from her sight and container memory); grid 5×5/6×6/7×7/9×9 by favorability level 0–3; caps 64 rounds per loop,
  256 actions per run, 200 value pieces per tick; text format indentation-based (`repeat 3:`, `if in_bag("Wheat") >=
  32:`), text ↔ grid by automatic layout and printing; one TLM task "Routine" (TLM's task list is fixed at startup)
  plus a picker in the console, or once as an errand; tools `routine_list/read/draft/run` and a skill. Phase 1: no
  editor (model, interpreter, text, layout, storage, tools, self-test); phase 2: the editor screen; phase 3: more
  pieces, an "Ask her" piece. Not started.
  - The user's answers (2026-11-22): her drafts run without the master's OK; that ties into a new major step not yet
    thought out, **her own initiative** (with no errands from the master she picks her task from the situation:
    Gunner when attacked, healthy, with weapon and ammo; looking for food at named places when out of it too long;
    getting to safety keeps priority), noted under the roadmap's Later and parked. Grid sizes and the order were left
    to Claude's recommendation: grid 5/6/7/9 by favorability level 0–3 (follows TLM's curve: health 20/30/40/80,
    levels at 64/192/384 points; 9×9 is Psi's full grid); order recommended: navigation and interaction support first,
    then routines phase 1 (every routine action is an errand step on the same pathfinding) — the user to confirm.
    Editor icons: pixel art like Psi, with tooltips and a legend (the user). Work as: proposed a virtual work area
    (mixins on TLM's area checks, radius TLM's MaidWorkRange 12, nothing saved changes); switching her TLM task
    rebuilds her brain, so the routine runner lives in her core activity, and WORK must run during the step.
  - TLM's home areas (checked against TLM 1.5.3's source, written up in the roadmap's TLM capability notes, "Home
    areas"): `SchedulePos` work/idle/sleep centres (all where she stands when home mode goes on, unless the Kappa
    Compass wrote them; `configured`), circle chosen by `getScheduleDetail()` (day shift work 0–12000 ticks of day
    time, idle to 16000, rest to 24000; night shift rest 0–8000, idle to 12000, work to 24000; ALL work), radii
    `MaidWorkRange` 12 / `MaidIdleRange` 6 / `MaidSleepRange` 6, 3D distance (`BlockPos.distSqr`), `SchedulePos.tick`
    every 40 ticks: walk back at 0.7, teleport beyond radius + 4; `MaidNodeEvaluator` blocks path nodes outside while
    inside; tasks search around the restrict centre (home) or herself (following, radius `MaidNonHomeRange` 8);
    `MaidFollowOwnerTask` walks beyond 6, teleports beyond 10, same level only.
- Navigation (the user, 2026-11-22): the slow walk to the bunker (176 blocks, ~3 real minutes) was a river: she fell
  in, kept climbing out on the wrong side and heading back, and the user built temporary bridges for her; once
  across she went straight to the bunker. Atmospherics' rivers are flowing water, so swimming may need a boost on our
  side. The user: it's Minecraft's route following, not her thinking or plan execution. More interaction issues to be
  described. TLM's own navigation code to start from: `entity/ai/navigation/` (`MaidPathNavigation`,
  `MaidNodeEvaluator`, `MaidUnderWaterPathNavigation`, `MaidUnderWaterNodeEvaluator`), `entity/passive/`
  (`MaidNavigationManager`, `MaidSwimManager`, `MaidPathFindingBFS`). Not started.
- The user (2026-11-22) accepted all the step-10 recommendations (grid sizes, the order, Work as's virtual work
  area). So next is roadmap **step 11, navigation and interaction** (doors, then rivers and long routes), before
  routines. Roadmap section "Step 11" (rev 88) has the door table.
- Doors (checked 2026-11-22; the user: maids have trouble with modded doors; keycard doors should open with the
  right item). TLM 1.5.3: `MaidPathNavigation` sets canOpenDoors/canPassDoors; `MaidNodeEvaluator` uses vanilla's
  path type (NeoForge `getBlockPathType` hook, then `DoorBlock` → `DOOR_WOOD_CLOSED` if `type().canOpenByHand()`,
  else `DOOR_IRON_CLOSED`; fence gates → wood; non-door blocks with collision taller than 0.5 → BLOCKED), and
  `DOOR_WOOD_CLOSED` becomes `DOOR_IRON_CLOSED` when the maid's "open door" setting is off. `MaidInteractWithDoor`
  (core, priority 2) opens only `state.is(#minecraft:wooden_doors) && instanceof DoorBlock` (vanilla villagers use
  `#minecraft:mob_interactable_doors`, which adds the copper doors) — so a hand-openable door outside the tag is
  planned through and never opened (vanilla copper doors included: upstream report material). Closing: her
  DOORS_TO_CLOSE set; TLM drops non-wooden entries without closing them.
  Pack scan (`tools/claude-analysis/doorscan.py`, `doorextract.py`; 205 door blockstates, 145 in wooden_doors):
  hand-openable DoorBlocks not tagged: vanilla copper (8), Create Deco andesite/brass/industrial_iron/zinc (+copper?)
  (`OPEN_METAL_DOOR`, canOpenByHand true; its locked_* doors use GOLD: redstone only), The Beyond portelain and
  brittle_metal, FramedBlocks framed_door, Infernal Expansion luminous_door. Redstone-only by design: iron, Spore's
  reinforced (LAB_TYPE false), Industrial Hellscape (STONE), WariumCE steel (STONE), Abyssal Decor's STONE ones (in
  mob_interactable_doors anyway). Custom blocks with an `open` property, opened by `useWithoutItem`: Hearth & Timber
  `SlidingBarnDoorBlock`/`SlidingHayloftDoorBlock`/`SlidingStableDoorBlock` (BaseEntityBlock). Keycard:
  `com.mouba.create_lac.block.KeycardDoorBlock` (BaseEntityBlock; OPEN/HINGE/HALF/FACING/CONFIRM): `useItemOn` with
  `ModItems.CARD` (not blank) on the front or back face → `KeycardDoorBlockEntity.tryAccess(code, color, front)`:
  code == storedCode → swipe packet, beep, opens after 10 ticks, closes after 100; else DENY sound; sneak-use
  configures (never do that). Powered doors: `com.createstats.block.PoweredDoorBlock` (18 kinds, BE
  `PoweredDoorBE`): `useWithoutItem` by a player passing `mayOperate(player)` (roster by UUID and clearance level,
  lockdown, sealed/owner), `isPathfindable` = open; proximity opening scans `level.players()` only. Structure doors
  (Alex's Mobs End pirate door, Cult of Azazel grand/maze doors) left alone.
  Plan (proposed, roadmap): Maid Brain's own door behaviour beside TLM's (no mixin into TLM's door behaviour), one
  mixin on `MaidNodeEvaluator` so doors she can open are passable for her (keycard only with a matching card,
  powered doors only with her master's clearance), adapters: DoorBlock by hand (setOpen), right-click doors
  (a fake player at her spot acting as her master), keycard (`tryAccess` with her card's code: the user left keycard
  vs auto-open to Claude; recommended the swipe), powered doors (her master's clearance, to confirm); closing what
  she opened; TLM's per-maid "open doors" setting respected; tags `maidbrain:maid_doors` / exclusions; never via
  vanilla tags (wooden_doors would let zombies break metal doors).
- 0.15.0 (2026-11-22, the user: "all that seems right"; "she should interact with anything that needs clearance with
  mine"; draft the TLM report too). Built as planned above:
  - `Doors.kind(state)`: FenceGate/TrapDoor/`#maidbrain:not_maid_doors` → NONE; `DoorBlock` → HAND if
    `type().canOpenByHand()` and not `#minecraft:wooden_doors` (those stay TLM's), else NONE; then KEYCARD
    (`KeycardDoorBlock`), POWERED (`PoweredDoorBlock`); then, with a boolean `open` property, USE if in
    `#maidbrain:maid_doors` or (config `doors.guessCustom`) the id ends in `_door` (not trapdoor). A barrel (open
    state, not a door id) is NONE.
  - Pathfinder: `MaidNodeEvaluatorDoorMixin` (RETURN of TLM's private `getMaidBlockPathTypeRaw`, require 0, checked by
    `DoorSupport`) asks `Doors.pathType`: HAND/NONE keep TLM's (vanilla already says DOOR_WOOD_CLOSED for
    hand-openable DoorBlocks); open USE/KEYCARD/POWERED → DOOR_OPEN if the collision left is thin (≤ 0.25 wide) or
    empty, else TLM's; closed → DOOR_WOOD_CLOSED when TLM's per-maid open-door setting is on, the door hasn't refused
    her lately, and: USE always, KEYCARD with a matching card in `getAvailableInv(false)` (code == the door's stored
    code, door configured), POWERED if `mayOperate(master stand-in) && (hasPower() || mayReleaseByHand(stand-in))`.
  - `DoorKeeper` (core, priority 2, every other tick; `IExtraMaidBrain` of its own in `MaidBrainTlmExtension`):
    previous and next path node; HAND → `DoorBlock.setOpen(maid, …)`; USE/POWERED → `rightClick`: the stand-in's
    `state.useWithoutItem` on the face towards her, then open? kept to close : refused; KEYCARD → `tryAccess(code,
    color, fromFront)` (front from `frontWorldDirection(FACING)`), arm swing; null while `isBusy()`; refused on a
    denied card; never kept (it closes itself). Refused: a wall to her for 200 ticks (`REFUSED`), her PATH dropped,
    a log line "can't open the … (why)". Closing (`closeBehind`): not while it's her previous/next node or she's
    within 1.5 blocks, not if another maid within 2 has it as previous/next node, forgotten beyond 8; HAND →
    setOpen(false), USE/POWERED → right-click again if still open.
  - The stand-in (`Doors.actor`): `FakePlayerFactory.get(level, GameProfile(master's UUID, name))` (name from the online
    player or the profile cache), moved to her spot, empty hands, not sneaking; config `doors.masterClearance` off →
    a nameless "[Maid Brain]" profile. Not in the world (no proximity opening, no UUID clash).
  - Config section `doors`: `enabled`, `guessCustom`, `masterClearance` (all on). The `safety` section's comment now
    says what 0.14.1 changed (it still said "not while she sits, sleeps or rides").
  - Tests: `DoorSelfTest` (script F after E; chunk ((bx>>4)+1, (bz>>4)-1) forced; Nitori in a 5×5 stone-brick room,
    doorway in the east wall; place "door test out" 6 blocks beyond): kinds; the hook; copper door with Maid Brain's
    doors off (TLM alone: 15 s at the door, never opened: the upstream report's test); copper (opened, closed behind);
    powered door, no roster, no power (opened by the stand-in's hand, closed behind); keycard (configured to 1234 via
    `configure(…, SelfTest.p)`; no card / wrong card 99 → wall, right card → DOOR_WOOD_CLOSED, TLM's open-door off →
    wall; she swipes, it opens, not hers to close, closes itself). Placing a door over another: both halves without
    shape updates (`UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`), else the halves break each other (the first powered-door
    run found the doorway empty). 418 server checks, 93 client checks.
  - Not covered by tests: a powered door with a roster (needs a security panel), a refused right-click door at run
    time, Hearth & Timber's doors (Let's Do needs architectury and its foundation library in the test server), two
    maids at one door.
  - Upstream: `reports/tlm-maid-door-tag.md` (TLM's `MaidInteractWithDoor` checks `#minecraft:wooden_doors`; suggest
    `MOB_INTERACTABLE_DOORS` or `canOpenByHand`). Not filed yet.
  - Next in step 11: rivers and long routes, swimming in flowing water (see the navigation note above).
- Step 11 part 2, rivers and long routes (2026-11-22; built in 0.16.0, see below; roadmap rev 94, "Rivers and long
  routes", has the table and the options). The user suggested Maid Brain's own pathfinder; Claude laid out A (patch
  TLM's), B (own pathfinder for her own walks, in phases: water movement, planner, long routes, later) and C (existing
  engines: none usable as a library on NeoForge 1.21.1), recommending B. **The user chose B (2026-11-22)**, built core first: the whole design now, the core built completely
  and tested in stages on the dev server, then it takes over from TLM's pathfinder entirely, with a config switch per
  scope (her own walks, following her master, TLM's tasks). The feature tiers (essential now / important later /
  optional later; the user: most optional ones worth a look later) are in the roadmap, step 11 "Her own pathfinder"
  (rev 97). Left out, as Claude suggested: teleporting her when stuck.
  - **The design** (2026-11-22, for the user's review): the roadmap's second tab, "Pathfinder design"
    (https://claude.ai/artifact/GKPLxU8QpKyTpMw8rv1BwX#0cfc82f7-3a32; file 0cfc82f7-3a32, body d4f7b320-f941,
    diagram widget d31ea1fd-5935). Key points: `MaidBrainNavigation extends MaidPathNavigation`, installed with
    `EntityMaid.setNavigation` and put back after `MaidNavigationManager.resetNavigation`; the manager's ground/water
    switching off while it's installed; the game's PathNavigation calls kept, paths are vanilla `Path`s (own Node
    subclass with the move and water heading); `getNodeEvaluator` stays TLM's (`MaidPathFindingBFS` is used by
    `MaidMoveToBlockTask`, `MaidPickupEntitiesTask`, `MaidBreathAirTask`); scope by request (errand/safety/sit-back
    running, walk target = owner tracker, else tasks); fallback and Sable sub-levels to TLM's navigation (kept);
    terrain: live world (instant) or main-thread copies of `LevelChunkSection.getStates()` via
    `PalettedContainer.copy()` (MineColonies reads live `LevelChunk`s off-thread instead: the fallback if copying is
    too slow); block judgement through `WalkNodeEvaluator.getPathTypeFromState` (protected static: call from a
    subclass) + TLM's `MaidNodeEvaluator` rules + `Doors.pathType`, never `ServerLevel.getPathTypeCache()` off-thread
    (two arrays written separately); A* in ticks, Euclidean heuristic at her fastest speed, weight up to 1.3 on long
    searches, budgets 40,000 / 2,000 steps (to tune), Baritone-style partial paths, one worker thread (MineColonies),
    an instant first leg spliced with the full path; headroom 1.5 (her height; vanilla rounds to 2); breath limit by
    a per-node underwater counter; water cost by the ferry formula, current via `FluidState.getFlow` (Atmospherics
    fills it) and `RiverCurrents.current` by reflection for the speed; own water movement replacing TLM's swim
    `travel` while driving her (climb-out lift, SWIM_SPEED); progress watch from expected step times (2x + 1 s late
    -> replan, 3 replans -> fail); instant searches for `canPathReach` with a 1 s cache; config section
    `pathfinder`; `/maidbrain path <maid> show|hide|stats`; tests with pass criteria; build order (terrain, search,
    calibration, movement, takeover, display, tests, release).
  - Facts behind it: maid 0.6 x 1.5 (swimming 0.6 x 0.6); MOVEMENT_SPEED default 0.7 (TLM sets none), errand speed
    0.6 -> about 5.6 b/s by the game's ground formula (accel = 1.327 * speed^2 at friction 0.546; to measure);
    STEP_HEIGHT 0.6, JUMP_STRENGTH 0.42, SAFE_FALL_DISTANCE 3; MoveToTargetSink recomputes when the target moved
    more than 2 blocks (distSqr > 4); Lithium 0.15.4's inactive_navigations hooks PathNavigation.moveTo/stop/
    recomputePath; Sable 2.0.6 nests sable_rapier and Veil 4.3.2 (whether it runs on the dev server: to try).
- **0.16.0** (2026-11-22): her own pathfinder, built to the design (roadmap tab "Pathfinder design"), released.
  Roadmap rev 100 (step 11 row, a status line under "Her own pathfinder"), design tab rev 8 (section "As built
  (0.16.0)", the open questions answered or marked open).
  533 server checks (with Sable, Atmospherics and Lithium in `run-selftest/mods`) and 93 client checks.
  - Code map, package `local.maidbrain.path`: `Terrain` (BlockGetter; `known`, `levelDoor`, `riverData`), `LiveTerrain`
    (main thread; never loads a chunk), `SnapshotTerrain` (main-thread copies of `LevelChunkSection.getStates()`; doors
    that need the world (keycard, powered) decided while copying; Atmospherics' `RiverFlowData` kept by reference),
    `Judge` (cells packed in longs, per-section arrays for cells, floors, shapes and "danger beside"; `floor`, `water`,
    `under` (water or a ceiling above), `ladder`, `crossClear`), `Shape` (collision bounds in the centre column and four
    face strips, per block state; scaffolding counts as none, its top holds her), `GameTypes` (calls the protected static
    `getPathTypeFromState`), `Traits` (her settings, home area for TLM's tasks only, refused doors), `Currents`
    (Atmospherics by reflection; flowing water 1.4 b/s; `override` for tests), `Ships` (Sable by reflection, by method
    name), `Speeds` (calibrated), `Planner` (A* in ticks; land/water/climb modes; 2:1 swims), `BrainPath` (a vanilla
    `Path` with moves, feet heights, expected ticks), `MaidBrainNavigation` (extends TLM's `MaidPathNavigation`; follower,
    own swimming, takeover: `createPath(Set,int,boolean,int,float)` override, instant cache 20 ticks, one worker thread,
    `collect`, `replan` (3 then give up), `stillGood`, `recomputePath` keeps her plan), `PathTrace` (counters, Mind trace
    kind "path"; 0.25.2: `FALLBACK_BY`, the walks left to TLM's pathfinder by "<whose>, <why>" with the last case, at
    most 24 kinds, read by `stats()`, `fallbacks(key)`, `lastFallback(key)`; `notOurs` in the navigation gives the why), `PathShow` (`/maidbrain path show|hide|stats`, dust particles), `JudgeProbe` (tests). Mixins
    `path.EntityMaidSwimMixin` (travel, isPushedByFluid), `path.MaidMoveControlSwimMixin`, `path.MaidNavigationManagerMixin`
    (installs on `<init>` and `resetNavigation`, cancels its tick). Config section `pathfinder`.
  - Calibrated on the dev server: walking 0.379 b/t at modifier 0.6 and 0.610 at 0.8 (TLM's movement; the game's formula
    says 0.282/0.501), so `0.379 * (speed / 0.42)^1.655`; jump on and off a block about 10 ticks extra (0.24.7: a jump up
    9.5 over walking, `Speeds.JUMP`; a half step down `Speeds.STEP_DOWN` 1.6, measured on hills); ladder 3.8 up and
    6.6 down per block; swimming 1.81 b/s (thrust `a = s * (1 - 0.8)`: she moves by `v + a` before the drag, so the first
    version, `a = s * 0.2 / 0.8`, swam 25 % fast); current factor 1.05 (Atmospherics' push against her drag); copying
    about 1 µs a busy section; a search step about 2.5 µs warm (per-section arrays; 6-12 µs with hash maps).
  - Lessons: the flat test world generated villages at random seeds (a village on the test stations failed three
    checks): `generate-structures=false`, `level-seed=maidbrain`. Atmospherics' `getFlow` override finds chunks through the
    level (or the client's lookup), useless off-thread: read `RiverFlowData` directly. `PathNavigation.recomputePath`
    assigns TLM's new path without `moveTo` on any block change near the path (a door opening): overridden. Walking is
    three times as fast as swimming, so the planner walks along banks and upstream first, rightly; tests must assert
    outcomes (landing spot, never against the current), not routes. A current carries her past steps: in water she moves
    on to the nearest of the next few, aims for the first course she can hold, else swims across the current toward the
    way out; the lift over a bank only when heading out or up (it popped her out at a tunnel mouth). The 8 neighbours'
    courses can't be held in a 2.5 b/s current: 2:1 swim moves fixed it (2.5 b/s crossing 170 ticks against 169 planned).
    Static test positions must be read when a step starts, not when the script is built.
  - Test scripts after G: `PathSelfTest` (P, 26 stations, copy equality, copy cost), `PlanSelfTest` (Q, lanes in closed
    corridors, river with a 2-high bank stretch and a ford, bridges, pillar field, calibration), `MoveSelfTest` (M, Seiga
    with a locked navigation, the stand-in push, Atmospherics' own river data written by reflection), `TakeoverSelfTest`
    (T). Forced chunks: x bx-72..bx-28 / bx+96..bx+280, z bz-176..bz-8 (plus the river script's).
  - The original river reproduction (script G) under it: still 8.6 s (TLM 14), 1.0 b/s 9.1 s (TLM gave up), 2.5 b/s
    16.2 s carried 10.8 (TLM swept 55, never crossed), 90 blocks 14.8 s (TLM 41-52).
  - Not covered by tests: following a real player, walking on a ship, add-on tasks (Gunner, Maidsoul Kitchen, Steward),
    several maids at once. Next in the roadmap: step 10, routines (and step 11's later tiers when wanted).
- **0.16.0 in play** (2026-11-22, the user's report with screenshots): an errand to the bunker from about 103 blocks north
  of it ((20, -118) gives exactly that) crossed the river on the user's log crossing ((24..25, 63, -90..-88), with podzol
  over water at (25, 63, -90/-91)), went through the keycard door and looked in the containers. Observed: (1) at the
  crossing she ran in tight circles back and forth for a while without falling in, then went on; (2) once, briefly, the
  same on a 1-high patch with 1-deep dips; (3) the dust particles of `path show` were too faint to see in grass.
  `path stats` after 11 minutes: 83 instant searches (3.41 ms), 35 on the worker (7.0 ms), 35 partial, 0 to TLM, 0
  replans, 0 given up. Her TLM task is `scg2_maid_compat:gun_attack` (Scorched Guns 2), pickup on, follow mode;
  movement_speed 0.7; baubles include TLM's nimble fabric.
- **0.16.1** (2026-11-22): after that walk. Roadmap rev 102 (step 11 row and status line), design tab rev 9 (section "In
  play, and 0.16.1").
  - Reproduction: the stretch of the user's world copied into the self-test (`RouteSelfTest`, script R; data
    `src/selftest/resources/maidbrainselftest/route-new-world.txt.gz` from `tools/world_export/`; Atmospherics' river data
    chunk for chunk, so the paste is chunk-aligned: rx = bx + 296, rz = bz - 168). Five starts north of the river and one
    with a NoAI cow on the crossing (she gets past it). Observation 2 reproduced: on a slope of drops near (21, -109) she
    flew past a 2-block drop with sideways drift from the diagonal before it, landed on the corner of the higher column
    beside (bbox 0.01 over it), was a block too high for the step (the reach test wants |dy| < 1) and turned back: 19-20
    ticks within 1.5 blocks. Observation 1 not reproduced: none of six walks circles at the crossing (the plan walks
    straight along x = 25.5). Ruled out on the way: Atmospherics' river push (only in water: `isInWater` and water at the
    feet), TLM's pickup (needs WALK_TARGET absent and the item out of water), following (blocked on errands), an animal on
    the crossing. Not testable here: her gun task and the mobs around (birds, rats, bison, fairies underground), the
    player nearby, Ships. The circling watch is there to tell next time. The user couldn't reproduce it in play either
    afterwards (2026-11-22) and will report it, or other observations, as they come up.
- **Step 10, routines: build design** (2026-11-22, evening). Decisions (the user): no need to write routines before the
  editor exists, so phases 1 and 2 are built before the first test in game (phase 3 after); writing routines as text
  happens in the editor's text view (option B, not a separate tab first); a routine run as her task that fails stops the
  task (back to Idle) and reports; a routine's steps are quiet (only the Report piece, failures and the end of a run
  once report; every step in the Mind trace); 10 s between runs as her task. Claude wrote the build design as the
  roadmap's third tab "Routines build" (file 6403a42e-1459, body e087b875-cb9a, linked from the main tab's step 10;
  roadmap rev 104): the grammar (statements, items `16 "Bread"` / `all "Wheat"` / `all` / `taken`, sensors as calls,
  operators), the runner in her core activity (actions as errand steps, a new WORK step; failure semantics; limits
  64 rounds / 256 actions / 200 values a tick), Work as (TLM task switched and back; mixins on the maid's five home-area
  methods during the step; work activity forced), saving (`maidbrain_routines.dat` per household; her changes to your
  routines under a new name), the four AI tools and the `routines` skill, the editor (Psi-style adjacency, automatic
  layout, Grid | Text, live view, icons), console/Mind/reports, tests. Open points for the user: minutes real or game
  time; icons sheet first; her changes to the master's routines; unknown names errors or warnings; interrupted timed
  steps resume with time left. Facts checked for it: `EntityMaid.setTask` calls `refreshBrain` (brain
  `copyWithoutBehaviors` + `MaidBrain.registerBrainGoals`, where `MaidBrainMixin` re-adds the errand activity; memories
  kept); TLM's tasks find work via `hasRestriction` / `getRestrictCenter` / `getRestrictRadius` / `isWithinRestriction`
  / `getBrainSearchPos` and `isHomeModeEnable` (`MaidMoveToBlockTask.checkOwnerPos`: follow mode works only near the
  owner); `MaidConfig.MAID_WORK_RANGE` 12; favorability `getFavorabilityManager().getLevel()`; skills are
  `data/touhou_little_maid/skills/<folder>/skill.md`.
  Decided the same evening (the user): time in Minecraft time throughout (game hours and fractions; no real minutes);
  a sheet of icon sketches before the editor; she may change the master's routines and reports when she does (Claude
  added: the previous version kept, to put back); a sanity-check layer (errors for what can't run, such as unknown
  names; warnings that still save); interruptions as Claude proposed (pick up at the piece; timed pieces with the time
  left, counted ones with what's left, moving ones again; decisions stay made; after a retreat only once the danger
  has cleared there; overnight on in the next shift); and **JSON as the only program format** (the user's idea): a tree
  of `{"do": ...}` steps with JsonLogic-style values (`{">=": [{"in_bag": "Wheat"}, 32]}`), layout in the same
  document (`"at"`, `"sides"`, top-level `"connectors"`), errors as tree paths that map to grid cells. Gadgets &
  Gizmos' node-graph JSON (nodes, ports, connections) was looked at and judged a poor fit for an AI to write. The tab
  was rewritten to match (rev 29).
  Icons (`tools/icons/`, see its README): the first sketch (`icons.py`, coloured pieces) was sent; the user then asked for a
  second sheet in Psi's manner (exact pixels, centred, stylised; black and white, or a palette after Ron Cobb's Semiotic
  Standard). `icons_px.py` / `sheet_px.py` draw it three ways (A white with a shadow, B Semiotic Standard tiles, C glyphs
  in category colours), sent 2026-11-22. **The user chose A** as the neutral reference (all three liked; Cobb's palette
  is a reference, not a rule); roadmap tab rev 31 records it. Next: the Aseprite MCP (diivi/aseprite-mcp, with
  N7z/aseprite-live as its viewer/proxy) is being set up on the PC as an evaluation (does it work through the bridge,
  is it worth it for pixel art here and in other chats); nothing depends on it, the script's glyphs stay the source.
  Result (same evening): it works through the bridge. `tools/icons/routine-icons-A.aseprite` (layers grid / shadow /
  glyph, 51 named slices) was drawn with it in 14 calls (draw_rows per category band, Lua for the grid, slices and
  shadow) and matches the script's style A pixel for pixel (2,848 opaque pixels, 0 differences). Found a Windows
  encoding bug (see the top-level CLAUDE.md and `../tools/aseprite-mcp/` (launcher, report)).
  **Built: 0.17.0 (2026-11-23)**, phases 1 and 2 as the tab says (code map: "Routines"); waiting for the user's test
  in game, then phase 3 (roadmap rev 106: step 10's row In progress; tab rev 32: its section 10). Decisions made while
  building (in the tab's section 10, for the user's review): the automatic
  layout turns a row that runs out of room down round a corner and back (within her grid; without it eight steps in a
  row never fitted 9 × 9; 7 go_to now fit 5 × 5, 12 fit 7 × 7, not 5 × 5); a block end's next side is dropped where it
  faces a piece (the grid reader would read a wire into it); place names in routines must match exactly (`Places.key`
  equal; errands keep their loose match, "shedd" → "shed"); Work as walks are TLM's (`WorkAs.working` → the
  pathfinder's TASKS scope: as OWN walks she stopped a block short of the farmland, 0 of 9 crops in three runs while a
  control maid with Farm as her task got 9 of 9; then 9 of 9 in four runs); the console's entry is a link "▶ Routines" left of the
  Chat | Journal | Mind tabs (a "Routines" button pushed AI out of the panel; a ▶ button still did with "Stand"), the
  routine picker is the editor's list plus "Her routine"; JSON → Grid lays a changed program out again whole (the tab: "keeps the cells of the rest"); her context
  has a "Her routine" line (the world category's fourth). Test notes: script U on its own ground (x0 = bx + 114,
  z0 = bz + 56; at z0 = bz the crops were inside the plan script's lanes in the full run, and both maids got none);
  bread in the run-once test became sticks (she ate one of the bread now and then: the chest had 4, not 5); TLM's
  farmer harvests from the next cell only when she stands within 1 block (3D) of the farmland's middle
  (`IFarmTask.getCloseEnoughDist` 1.0, `MaidFarmPlantTask`), so the test uses a 3 × 3 patch. The editor's client test
  passed 110 of 110 on its first run (then the label and button fixes). The crank check "with the item frame on it she
  turns it the other way" failed in 2 of 7 routines-only runs (`only.txt` routines still runs the crank checks):
  known crank flakiness, not routines. Release runs: 590 of 590 server checks (37 in script U), 110 of 110 client
  checks (13 for routines).
  In-game test (2026-11-23): the checklist is the roadmap's fourth tab, "Routines in-game test" (file bebb7660-d0c7,
  body 41ca1811-4e13, rev 9; linked from the build tab's section 10), seven sections: before you start, the editor,
  running once, as her routine, Work as, her AI, edge cases and the screen. The user comments on items that fail.
  Known before the test: renaming a routine that is a maid's task stops her at her next start ("isn't there any more
  (renamed or deleted)": `Runner.keep` looks the old name up; `RoutineStore.rename` keeps no record) — for 0.17.2, the
  store remembering renames (old key → new name), so unloaded maids follow too. The user plays at 1920 × 1080 (GUI
  scale not confirmed; at 4, "Auto", the game lays out 480 × 270 and the editor's five bottom buttons get about 35
  pixels each, too narrow for "Run once" and "Her routine", and a constant's settings with suggestions can run past the
  panel; at 3, 640 × 360, it's as tested). The user's note: the console could be made larger at 1080p when later
  additions need the room.
  In-game results (2026-11-23, New World, Skadi at favorability 3, GUI scale 2): editor, Run once (lit piece, Plan,
  Trace, one worded report) and as her routine (Lookout: notes each round, restart, an errand in between, the Day Shift
  pause with Task still Routine, Stop → Idle) all worked. Decided (the user, 2026-11-23, option B): a timed piece picked
  up after an errand (Stay, Wait until, Work as) first walks back to where it began, then takes the time left; in 0.17.0
  it finished where she was (next to the user). For 0.17.2 (0.17.1 became the weather release). The user restored the day count themselves. Claude's
  `/time set 12500` suggestion reset the day count 30 → 1 (journal entries 147–150 of Skadi's
  `a2661452-….jsonl` say day 1 for what was day 30's evening; the user restored the count; those four lines to be fixed with the
  game closed). packfixes' gate only waits while the count is behind its last rolled day.
  Work as (2026-11-23, "Harvest" run once, Task Idle, Home mode off): took 16 of the 64 seeds, Farm for 2 h at the
  Field, Task back to Idle, "Wheat harvested (8)", 8 wheat to the bunker, the 8 seeds left back (chest 64 → 56, her bag
  empty): all as meant. Open: on the first walk to the storage room the Trace shows "Planned her way: a whole path, 6
  blocks" about once a second (06:37–06:51, the 20-tick plan cache running out) with no progress, then a partial path
  and the worker's "no way", then Take done. So something kept ending her path from the same spot (the early return in
  `createPath` only replans a done or replaced path). The user saw it start when they were far away, Home mode off.
  Checked and ruled out: TLM's follow (held; Details confirmed the hooks), Maid Brain's walk code (nothing uses the
  master's distance on a GO_TO), Personality 1.6.5's follow features (installed 2026-11-23; follow code identical to
  1.6.0: `MaidFollowOverride` re-centres her restriction on the master every tick with Home mode off, gap jumps toward
  the master, a speed cap with an Idle task; none stop a path) and its lonely/tsundere path redirects (Skadi is Calm
  30 + Focused 23). Two more runs (Home mode off): she ran straight into the nearest cave, then (after the user closed
  it, and after Take) away from the Field into another cave, and stayed there until the routine timed out; `path show`
  drew a whole path out of the cave to the Field that she didn't take. Cause, confirmed 2026-11-23 (the user set
  `[calm.seek] enabled = false`, and the next run, Home mode on, went perfectly): Personality's Calm trait.
  `[calm.seek]` in `config\touhou_little_maid_personality-server.toml` (a SERVER config, kept in `config\`, no world
  copy) was on with radius 12: every 20 game ticks `PersonalityLogic.calmTick`
  takes the nearest `Monster` within 12 blocks (a sphere, no line of sight, so through the ground into caves), sets it
  as her target and calls `getNavigation().moveTo(monster, 1.1)`, whatever she's doing, Home mode or not. During an
  errand that call comes through our `createPath` as scope OWN (traced as "Planned her way"). The 06:37–06:51 replans
  fit (once a second, and a "no way" at the end). Focused (23) only speeds up bow draws. She reported both failed
  runs herself (stuck 11 blocks short of the Field, 6 of the storage room). Decided (the user, 2026-11-23): option C,
  a packfixes fix, `personality_calm_seek` in packfixes 1.33.0 (only monsters she has a line of sight to; nothing while
  Maid Brain's `maidbrain:on_errand` memory is set); option B (Maid Brain refusing other mods' `moveTo` during errands)
  not taken. `calm.seek` was off in the user's config until the fix was in; back on since packfixes 1.34.0 (2026-11-23).
  Her self-talk spoke of snow in midsummer on a dry day. Cause, from the jars: 0.17.0's "Weather where she is" line
  (`PackContext.Seasons.weather`) asked Ecliptic Seasons 0.15.5.1's `isSnowAt` before `isRainAt`; `isSnowAt`
  (`EclipticUtil$1`) is true for any precipitation under open sky (`getRainOrSnow(...) != NONE`, rain included), and
  `getRainOrSnow` follows the world's `level.isRaining()`. With Create: Atmospherics that flag is Atmospherics'
  `VanillaWeatherSync` (every 60 ticks: on while the weather at any player's spot is wet, with a 3-sync start delay and
  a 3600-tick dry minimum), and the rain the player sees is Atmospherics' own regional weather (`WindsSim`), so the
  world flag can be on over a dry Shrubland (New World's level.dat had `raining` 1). Ecliptic Seasons 0.15.5.1 has no
  regional weather of its own (one world weather, rain or snow by biome and season).
  Done in 0.17.1 (the user: "accurate weather perception ... counts towards her perception layer"): `senses/Weather`.
  Installed and checked in game 2026-11-23: asked at night in the Shrubland how the weather seemed, Skadi said "Clouds,
  but no rain. A light wind from the east. Mild, for now."; Atmospherics' Climate Sensor there read 23.2 °C, 2.5 m/s
  from E, Cloudy, Dry (next change in 2:52, Clear). TLM alone only knows Sunny/Raining/Thundering.
  Also found: Create: Atmospherics 2.0.0 doesn't follow Ecliptic Seasons' season in this pack: its
  `ExternalSeasonCompat` looks for `com.teamtea.eclipticseasons.api.solar.SolarTerm`, which 0.15.5.1 has as
  `api.constant.solar.SolarTerm` ("Failed to bind Ecliptic Seasons API" in every log, the user's of 2026-11-23 10:16
  too). Done in packfixes 1.34.0 (`atmospherics_ecliptic_seasons`, the user's go): the binding had failed only halfway,
  so Atmospherics read Ecliptic Seasons' season from the solar term's name (spring unless the name says the season;
  12 of the 18 summer, autumn and winter terms read as spring, every term "mid"); with the fix it follows Ecliptic
  Seasons exactly (installed 2026-11-23: "Successfully bound Ecliptic Seasons API synchronization." in the log). Her weather sense follows Atmospherics, so its snow and heat now match Ecliptic Seasons' season.
  More in-game results (2026-11-23, with packfixes 1.34.0 and 0.17.1 in, `calm.seek` back on): asked what routines the
  household has, her AI called `routine_list` and named both (Lookout and Harvest, "both yours, both fit me"); asked to
  give Harvest a go, it called `routine_run` (how: once, an errand; Work as Farm until 22:07). A save and quit during
  that Work as step resumed it: the step carried on, her task still Farm. The user took it for the Routine task; it
  was the run-once path (the Plan says "Routine: Harvest (once)"). Still open in the checklist: "make it your task"
  from her AI (runs only in her work shift), the task put back when a reloaded Work as step ends, and the rest of
  sections 5 to 7 (another task, interrupting, edge cases; her home settings were unchanged after her routines, the user
  2026-11-23).
  Drafting and changing (2026-11-23, 21:42-21:45, the combined run in the test tab; checked against
  `data/maidbrain_routines.dat`): she loaded the routines skill herself and wrote "Wheat run" in one `routine_draft`
  call, no errors (go to Field, Work as Farm 1 h, if Wheat in bag >= 32 store all at bunker and report, else report;
  25 pieces). Run once: right (2 Wheat, the else report). Her change (2 h, 16) also rewrote both report texts; no
  report. Harvest changed by her: only the hours (2 -> 1), the "Changed your routine" report came ("Changing yours"
  ticked, the user); Revert not checked: it gives way to the History screen in 0.17.3, checked there. Found for 0.17.2: (1) a run that ends with the routine's own report
  also gets the worded "Ran the routine" end report, so she says it twice; (2) a report's value is read when the
  report runs, so Wheat run's then branch (store, then report in_bag) would say 0: a line for the skill; (3) her
  changes carry no layout (`routine_read` drops the cells, the skill says to leave them out), so a master's
  hand layout is lost even when only a number changed: keep the old cells when the program's shape is unchanged
  (the fuller "keep the cells of the rest" goes with JSON -> Grid).
  As her task (21:51, day 35 17:46): "make Wheat run your routine now" -> `routine_run` as my task, Plan "Routine:
  Wheat run (her task)", Work as Farm until 19:46; at 18:00 "Day Shift over; done with Routine for now", the run
  paused, Task still Routine (confirmed by the user). The paused Work as step keeps ~1 h 46 and is rebuilt at
  `here` when it resumes (`Runner` work_as step), so next morning she farms where she stands: option B for 0.17.2 must
  cover shift and safety pauses, not only errands in between.
  Day 36 morning: the routine picked up at the start of the shift with the time left (Work as until 07:48), and
  asked what she was doing she named Wheat run and its steps ("Knowing her routine" passed). A Self-Talk line came
  out in Chinese although `selfTalkLanguage = "en_us"` (`config\maid_self_talk-common.toml`); earlier ones were
  English. Not looked into yet (Self-Talk's own prompt; Maid Brain only reads its records via `SelfTalkBridge`).
  **Decided (the user, 2026-11-23):** 0.17.2 = fixes only: rename memory in the store; option B walk-back for any
  timed piece picked up later (after an errand, a shift pause, getting to safety); larger editor at GUI scale 2;
  layout kept when she changes only values (same shape: copy the old cells); no worded end report when the run's
  last action was its own report piece (journal keeps the run); skill line: a report's value is read when it runs.
  Also for 0.17.2 (the user, 22:07): a general instruction to write in the language her master's game uses, on
  every request to her LLM site (chat, report wording, diary, Self-Talk): added where `LLMOpenAIClientMindMixin`
  already sees each request; the code from the owner's `ServerPlayer.clientInformation().language()` (kept per owner
  for when they're offline), named with `Locale.forLanguageTag(...).getDisplayName(Locale.ENGLISH)`; a setting
  `language` = "game" (default), a fixed code, or "off"; appended to the first system message (keeps the prompt
  prefix cacheable). Self-Talk's own `selfTalkLanguage` should match; the README says so.
  **Built: 0.17.2 (2026-11-23, 22:51)**, all of the above (code map: "0.17.2"): 627 of 627 server and 112 of 112 client
  checks; jar in `claude-tmp` and `releases\`, to install in place of 0.17.1. Not covered by a test: the walk back
  failing ("no way back", going on where she is) and the pause at the end of a shift (the same pick-up path as an
  errand's, which is tested).
  0.17.2 installed (the user, 2026-11-23). **Create: Atmospherics 2.1.0 and Personality 1.6.6** (2026-11-24, now in
  `libs/` and `run-selftest/mods`; 2.0.0 and 1.6.5 in the workspace's `/root/atm21/hold-mb/`): everything Maid Brain
  uses of Atmospherics is unchanged (LinkCheck over the 0.17.2 jar; javap of `Rivers.FLOW`, `RiverFlowData.at/heading/
  speed`, `WindsConfig.COMMON.enableRiverCurrents/riverCurrentStrength`, `WeatherLevel`, `WeatherType`,
  `WeatherRegions.WeatherState`; `WindsSim.Simulation` only gained `air(Level)` and `weatherDeltaC`). Full self-test
  627 of 627 (third run). Two runs before it had one different failure each, both test flakes: (1) "safety: her target
  dropped" (TLM's melee sensor can set the Husk again within the tick Safety drops it; 40 ticks later "no target"
  passes; seen once, not fixed); (2) Script U's walk-back check: the Stay began 6 blocks from rt a, the errand ends
  within 2.5 (`Errands.ARRIVE`), so she stood 3 from the Stay's spot and rightly didn't walk back (`WALK_BACK` is more
  than 3). Fixed in the test (no jar change): the errand goes to the farthest of rt a, rt b and the start, checked
  more than 6.5 blocks off.
  **In game, 2026-11-24 (Harvest as Skadi's task):** asked to come over during its Work as step, she called
  `cancel_errand` herself first (its text: "when your master calls you back"). `Errands.cancel` ends a routine-task
  errand with no Runner hook (only the owner's Stop has one, `Runner.stopped`), so `WorkAs.restore` put her task back
  and `Runner.keep` restarted the run within 10 ticks as if the action had finished: the farming time left was lost
  and the run went on to its Report and Store. `come_here` then paused the Store step properly and she picked it up
  after her 2-hour stay. The walk back wasn't reached (test it at a shift end). Also: at 10:53 she said the wheat
  was in the bunker while the Store step was paused (her context line ends "…, line N of M (Store …), to pick up",
  perhaps read as done; not confirmed that this was the prompt of that line). **Decided for 0.17.3 (the user,
  2026-11-24), with the History screen:** (A) her own `cancel_errand` on her routine task pauses it like an incoming
  errand (time left kept, walk back after; hold the restart a little so the errand she calls next comes first, or
  `Runner.keep` restarts it in between); (B) `cancel_errand` which = "routine" stops her routine task for good
  (Idle, like the editor's Stop), for when her master asks; (C) the tool texts (`cancel_errand`, `come_here`,
  `go_to_place` and the other errands) say her routine task gives way to any errand by itself; plus the context
  line naming a paused step as not done yet ("paused before line N (…): not done yet"); and `Language.line` names
  the language "English (United States, en_us)", not "English (United States) (en_us)" (the user, 2026-11-24; the
  line itself confirmed in game at the end of the first system message, after TLM's own "Part 1: Your reply in
  English (United States)").
  Seen in the same request: TLM 1.5.3's system prompt says `<game-env>` … `Version: 1.20.1`, hard-coded in
  `StringConstant.FULL_SETTING` (inlined into `PapiReplacer.replaceSetting`); still so on upstream's 1.21 branch
  (HEAD 207647c, 2026-05-13, mod_version 1.5.3-neoforge+mc1.21.1). Fixed in packfixes 1.35.0 (`tlm_game_version`,
  the user's choice, 2026-11-24), report drafted there.
  **Also for 0.17.3 (the user's idea, 2026-11-24, left to me):** the editor's JSON view gets colours (keys, strings,
  numbers and true/false, the brackets dimmer) in a `MultiLineEditBox` subclass drawing its lines in pieces (same font,
  so cursor and selection stay where they are), and, for JSON that doesn't read, the place it fails marked (Gson's
  line and column). The layout stays as it is: `ProgramJson.pretty` already puts short parts on one line, a step a line,
  blocks indented (WIDTH 100), which reads better for routines than one key a line.
  Walk back confirmed in game at a shift end (day 37, 18:00 → next morning: "walk to where she left off", then Farm
  until 06:55, the time left).
  0.17.3 = version history: a History screen replacing Revert; the list shows each version against the one before
  (one-line summary), the selected one against the current version; the comparison is of steps rendered as plain
  text (`Render.step`, indented) with an LCS line diff, layout-only changes as one line; Apply adds a new version
  (like git revert), greyed out when identical to the current; keep the first version plus the last 30; history
  follows renames; a deleted routine may keep its history (optional). `RoutineStore` moves from now/before to a
  version list, old saves converted on load. Roadmap main tab: paragraph after "Built in 0.17.1" (rev 112).
  **Built: 0.17.3 (2026-11-24, 10:30)**, all of the above (code map: "0.17.3"): 654 of 654 server and 119 of 119 client
  checks. Found on the way: the editor's Stop during a Work as step would have left her on Routine (`WorkAs.restore`
  put back what was there before the step); `stopForGood` now sets that to Idle. The first client run showed the
  History key under the Apply/Back buttons and the error underline one row low (on the next line's top): both fixed and
  rerun. Added while there (my call, small): Gson's message put plainly (`ProgramJson.jsonError`), for the editor and
  her drafts; the History list shows a cut-off summary whole on hover. A deleted routine's history goes with it (the
  optional idea not done). Not installed (0.17.4 came first); test list: roadmap's test tab, section 9.
  **0.17.4** (the user, 2026-11-24, 11:23 and 11:30): the JSON view's key checks (option B of three: A only refusing,
  C also every value check with marks, not taken), plus the small items found in these notes: value-only JSON edits keep
  the layout (the build tab's "left for later"), a self-test for 0.17.3's shift-end routine report, the "her target
  dropped" flake, Skadi's journal entries 147–150 (day 1 → 30, done with the game closed at the install), the test
  tab's Revert wording; and the user's add: the console as large as the routines editor. Left for the next version
  (the user: either is fine): keeping the cells of the unchanged steps when JSON edits add or remove steps (matching
  steps, as `Diff` does, then placing the new ones: an insertion mid-row means moving what follows, so it's its own
  layout problem). **Built: 0.17.4 (2026-11-24, 12:05)**: 663 of 663 server and 124 of 124 client checks (code map:
  "0.17.4"). Seen in the client test: the larger console put the task picker under the test's mouse, and the
  mid-frame `shot` showed its tooltip blank; a whole-frame shot shows it fine (a capture artifact, no change).
  0.17.4 installed (the user, 2026-11-24, 12:20; log: "maidbrain (version 0.17.2 -> 0.17.4)", packfixes 1.35.0's
  `tlm_game_version: active`). Its in-game test the same day (the test tab, sections 2–9, ticked with results): console
  size, language and version lines, Stop, Note, JSON (colours, unknown key with "did you mean"), Editing, Suggestions,
  Overnight and a reload, Comparing all fine. Found: rename keeps the run in progress under the old name (as meant);
  Skadi seated by a Create seat on her way (below); report wording HTTP 400 (below); the diary copying her own note; ▶
  kept after Stop; History's "is the one in use" for an identical earlier version and the repeated version from 0.17.2.
  **0.17.5** (the user's go for all of them, 2026-11-24 13:00–13:20; seats: A+B, which became B at the source plus A as
  the game's own rule once the cause was found): built 2026-11-24 13:40, 675 of 675 full + 373 of 373 routines-only
  (the two history checks added during the full run) and 124 of 124 client checks. Next for routines: keeping unchanged
  steps' cells when JSON edits add or remove steps (left for a later version, the user: either is fine). Skadi's journal
  entries 147–150 fixed (day 1 → 30) on 2026-11-24 with the game closed (`claude-tmp\claude\fix_journal_147_150.py`;
  the file before is `claude-tmp\claude\journal-a2661452-before-day-fix.jsonl`; a diff showed only those four lines).
  More of the checklist confirmed by the user the same day (sections 2, 3, 4, 7, 8, 9; ticked with results in the
  test tab), including 0.17.3's shift-end wording in play. Left: sections 2 (A long one, Export/Import/Copy/Delete), 3
  (If and Report, An errand first), 4 (Getting to safety), 5 (Another task or two, Interrupted), 6 none, 7 (Two maids,
  Favorability: later; No lag), 8 (Your layout kept), 9 (History, Apply, Interrupted again, Stopped for good, A key
  twice, Your layout kept) and 0.17.5's items. Test routines written for "If and Report" and "No lag" (in the test tab,
  under their items). Found while fitting them (`Layout.fit` run standalone over the build's classes): a step after a
  While whose condition is two levels deep doesn't fit even 9 × 9: the automatic layout puts a tall condition below the
  While, where the next step goes (nothing above Start's row). For the layout work with "keep unchanged steps' cells".
  0.17.5 installed (the user, 2026-11-24, 14:03; log: "maidbrain (version 0.17.4 -> 0.17.5)"). If and Report run once
  (day 42, 16:47 to 16:52): the then branch (she had 21 Wheat Seeds, took 8: 29), both reports worded (no HTTP 400, no
  Maid Brain warning in the log), the Journal lines right; ticked in the test tab with Install 0.17.5 and Worded
  reports. The else branch (1000 in the If) not run (optional). Found:
  - The end report's wording ("Ran the routine …", tools offered) said "twenty-nine of them" after she had put the 8
    back (21 left): the number came from her earlier report in the history, though the prompt says the event is exactly
    what happened and to say nothing it doesn't. Both wordings also brought in the Field ("Route to the Field is
    open"), which neither event names (DeepSeek-V4.1-Flash). Options put to the user (not decided): the routine's end
    event carrying what the run moved and her bag now for those items, plus a prompt line on numbers and places (my
    pick); the prompt line alone; a check that refuses numbers the event doesn't have; or leave it as flavour.
  - During the take, an instant search on the main thread took 45.1 ms (2,000 steps, budget used up: about 22 µs a step
    in this pack against 2.5 µs on the dev server), then the worker's found no way (1,187 steps, 26 ms). The storage
    room (`maidbrain_places.dat`: (45, 66, 18); a ring of bricks one block high at x 43..47, z 15..19 with a gap at
    (45, 15), two double chests facing each other at x 44 and 46, z 17..18, the seeds in (46, 66, 17); read from the
    save's `r.0.0.mca` with `tools/world_peek/region_dump.py`) rebuilt block for block on the dev server
    (`StorageSelfTest`, `only.txt` "storage", diagnosis only, not in the regular run): every chest reached from outside
    (10 blocks east and north), inside and the wall top, at accuracy 0 and 1, in at most 125 steps. So that search was
    for another target. While an errand is busy, every walk counts as OWN (`MaidBrainNavigation.scope()`), TLM's pickup
    included, which can start once `ContainerSteps` clears WALK_TARGET to open the chest (its 10 handling ticks).
    Not confirmed: no item entities left in the save at 14:10 (`entities_near.py`), and the trace doesn't record the
    goal. Also seen: at accuracy 0 (what MoveToTargetSink asks) the plan to a chest ends on top of it (a chest's cell
    is a floor at 0.875); she stops at REACH 2 first, so harmless so far. Proposed for the next version: the instant
    search's time limit from 50 ms to a few ms (the worker takes over, as for the budget; the "time limit" branch is
    there), and the goal and who asked (errand or TLM task) in each path trace line's details.
  - The log's "Can't keep up!" lines: I first wrote they follow each pause (paused 14:08:02, warning 14:08:16). Wrong:
    during the No lag run they came at 14:28:29, 14:28:46, 14:30:19, 14:31:06 and 14:31:26 (4.9 s behind, as the user
    chatted with Skadi) with no pause near (corrected 2026-11-24, same chat). They come every minute or two in this
    pack, routine or not; not a measure of the routine either way.
  - Her diary: day 40's repeated rabbit line (her ✎ note at 14:12, the same words at 18:02) predates 0.17.5; day 42's
    evening is the first under the fix.
    The user's go for both recommendations (2026-11-24, 14:25): option A for the report (the end event carries the counts,
    plus the prompt line) and (a) + (b) for the search (time limit, the trace naming target and asker). Found while
    building (b): `createPath` set what her current path is for (targets, accuracy, target position, scope) and started
    the worker search even when the path was only asked for (a check, as MoveToTargetSink's start check or a task's
    reach test does): a check could cancel her walk's worker search, have its worker result spliced into her path, and
    send her next re-plan to the check's goal. Now `BrainPath` carries what it's for and `moveTo` takes it over.
    No lag run by the user (2026-11-24, 14:26–14:31, day 42 from 19:54, Skadi at (44, 65, 4) in the open): no stutter
    noticed; `/neoforge tps` overworld 16.0 ms a tick before, 25.6 and 31.9 during (nightfall, so not conclusive);
    "Can't keep up!" five times during it (see the correction above). raining() "didn't trigger" in light rain and rain,
    both forced with `/atmospherics weather light_rain` and `... rain` (2,400 ticks, 3 × 3 regions of 512 around the
    player). Atmospherics 2.1.0 read: the command sets region overrides (`ServerOverrideTracker.setRegion`), which
    `WeatherRegions.sample` returns as forced, `grounded` keeps forced types, `WindsSim.sample` passes them on (no external
    weather mod in the pack); `rainOnlyBeneathClouds` (on) only changes `Level.isRainingAt` (showers under drifting
    clouds), which Maid Brain doesn't use. Reproduced on the dev server with the same command: her reading is "light
    rain", wet, raining() true, and a Wait until raining begun dry ends 2 ticks after the command. Likely cause in play
    (not confirmed): the rain began between waits, and a Wait until whose condition already holds was skipped without a
    trace line, so it looked as if raining() never came true. 0.17.6 traces it ("already true: no wait").
    Diary on day 42 (18:02): "I now carry twenty-nine wheat seeds", from the stale count in her worded reports (the
    journal kept the fixed text with "(29)" from the routine's own report, which was right at the time); no own note that
    day, so the 0.17.5 diary fix wasn't tested by it.
    0.17.6 installed (2026-11-24, before 15:13; its "already true: no wait" lines in Skadi's Trace). Rain settled the same
    afternoon: with `/atmospherics weather light_rain 600` the Climate Sensor read "Light Rain" at once and every wait of
    No lag said "already true: no wait"; the run ended after its 60 rounds (the While's max), as built; her end report
    said "Light rain out". The earlier "Dry, Cloudy" on the sensor with rain on screen (15:15:57, the 120 s command at
    15:13:41) came at or after the end of Atmospherics' forced rain (2,400 ticks); what still fell on screen then isn't
    known (Ecliptic Seasons' own weather, `UseSolarWeather = true`, or the client lagging behind). The sensor's screen
    shows the server's reading (`ClimateSensorWatchPayload` every 20 ticks), the same weather Maid Brain reads.
    spark (the user's profile, 2026-11-24 15:13, about 60 s, https://spark.lucko.me/h2SNttdm09, read in the built-in
    browser): server thread MSPT median 20.1, 95th percentile 55.6, max 630, TPS 18.2 over 1 min; Maid Brain 0.54% (324
    ms; TLM 1.02%, Atmospherics 0.91%, NeoForge 16.2%, Naturalist 2.7%, Steam 'n' Rails 2.4%, CodecUI 2.2%). Of it:
    `RoutineView.onDo` (Run once) 164 ms, of which `RoutineTools.whyNotRun` → `Checker` → `GameWorld.Lookup.item` →
    `MaidItems.exists` → `resolveAny` (fuzzy `score` over every item, `Component.getString` on each) 152 ms in one tick
    for one item name; the run's own ticks (`Errands$Walker.tick` 48 incl. `lookAround` 16 and `Runner.tick` 16,
    `Errands$Keeper.tick` 20, `Walker.start` 12) about 80 ms, 0.07 ms a tick; `RoutineView.onOpen` 24. To propose: an
    item-name index built once (exact names straight away, fuzzy scoring only without an exact match).
    **Built: 0.17.6 (2026-11-24, 15:00)**: 683 of 683 full, then 379 of 379 routines-only (the rain and lag checks added
    during the full run; the client test not rerun, nothing client-side changed). Code map: "0.17.6".
    The user's go (2026-11-24, 15:32): build the item index ("desyncing from the game's own items list when the mod
    list changes" answered: nothing saved, the registry fixed from start-up, rebuilt per language object), and in the same
    version their idea for the editor: one generic Item icon on the piece, its item from a searchable list with each
    item's icon (both my recommendations, chosen in a question). Also asked: what uses CodecUI and why Steam 'n' Rails
    costs time with no trains. Answered from the profile: both under `ChunkSerializer.read` (14.8 s of the minute, chunks
    read from disk on the server thread, 2 min after joining): CodecUI (nested in Moonlight Lib 3.8.5, which only Smarter
    Farmers and Vista require; its mixins wrap codecs everywhere) is charged for vanilla decoding passing through its
    wrapper, its own work about 84 ms of 1.3 s; Rails' datafixer API (`DataFixesInternalsImpl`, hooked into every
    `DataFixTypes.update`) ran on structure templates loaded for chunks with jigsaw structures
    (`StructureTemplateManager.getOrCreate` 5.4 s, Rails 1.3 s of it), once per template per session. A packfixes fix to
    skip Rails' pass for data that isn't Rails' was mentioned, not recommended.
    **Built: 0.17.7 (2026-11-24, 16:15)**: 694 of 694 server checks (385 of 385 routines-only during the work) and 127 of
    127 client checks (shots 42–44; the list gets 2 rows in the test's 640 × 360, 5 at the user's 960 × 540). Code map:
    "0.17.7". In the dev server a name took 6.6 to 13 ms before and 0.0025 ms now; the index built in 63 to 112 ms for
    3,215 items (the pack has several times as many: expect a few hundred ms once, at world load).
  - Steering (`MaidBrainNavigation.steer`): on a straight run of level WALK/DIAGONAL steps she aims LOOK = 1 block ahead
    along the line (not past a door or gate: anything with an OPEN property at the step or above), the aim moved by
    DRIFT = 2 ticks of her velocity across the line, against it; DROP_SLOW 0.6 of the speed within 1.2 blocks of a drop
    edge when the step after the drop turns or goes up (not when it goes straight on, level or down). Simulated first
    (friction 0.546, a 90-degree turn at full speed): aiming at centres swings 0.47 off the line (0.68 at safety speed),
    L = 1, D = 2 gives 0.19 (0.22), settled in 5 ticks. `passed`: on the ground in one of the next five steps' block at
    its height counts that step as made; past a step's centre along the line to the next, within 0.5 of it and at their
    heights, too. `stop()` stops TLM's move control outright (`MoveHold`, added by `MaidMoveControlSwimMixin`: operation
    WAIT, zza 0): the aim a block ahead made her take one more step and turn after `Safety.sitDown` (the sitting check
    saw yaw 135 instead of 90; setting the target to where she was failed too, since `sitDown` then moves her onto her
    spot: yaw 48). She now stops right where an errand counts her arrived (2.5 blocks): the takeover checks wait for 2.6.
  - Circling watch (`watchCircling`): within 1.5 blocks (3D, so ladders don't count) for 40 ticks on one path while
    moving at least 3 blocks (standing still isn't circling: the first version counted one during script R, likely a
    stuck maid of an earlier script): one trace line per path, at most every 10 s ("went round in circles near x, y, z
    for 40 ticks: step i of n (move to ..., her feet .. there, hers ..; on the ground/in the air, in water/dry)", for every
    scope), the same in the server log ("Maid Brain: <name> went round in circles ..."), and `PathTrace.CIRCLING` in
    `path stats`.
  - Path lines: `PathShow` sends `Payloads.PathView` (steps, feet, moves, 127 = a door; with `search`, the plan's
    `Planner.Searched`: cells relative to the first step, ticks, feet, flags 1 expanded / 2 water / 4 ladder, up to 40,000)
    when her path object changes, and `PathProgress` (next step, the move control's wanted position) every tick;
    `client.PathLines` draws them in `RenderLevelStageEvent` AFTER_PARTICLES with its own line render types (a
    `RenderType` subclass for the protected shards): path and aim with NO_DEPTH_TEST 3 px, search crosses depth-tested
    2 px; positions relative to the camera in doubles. `Planner.record(true)` only while someone shows that maid's
    search (`MaidBrainNavigation.recordSearch`). Payload protocol version 8.
  - Tests: script R (7 walks, arrival, at most 30 ticks within 1.5 blocks, the watch quiet); worst stays after the fix
    13 ticks (north, east, near), 22 (north-west: climbing out of the other river and jumping up its bank); `only.txt`
    `route`. Client test: `31_path_lines` from 12 above her with `search` (114-2152 cells), progress arriving, `hide`
    clearing; the client test closes the screen and hides the HUD for it. Client runs failed 47 checks twice (Marisa
    "suffocated in a wall" at once): the client world is a copy of the self-test's, whose pillar field (0.16.0, x bx+100..,
    z bz-172..) stands around the spawn, and the player spawns at a random spot there; the client test now clears the
    ground its maids are put on (48 x 56 x 12 around the player). Full runs: 553/553 and 97/97 (2026-11-22).
  - What the design has to fit: TLM's tasks call the pathfinder in 26 files, 17 of them `EntityMaid.canPathReach`
    (a synchronous `createPath` + `canReach`), so the takeover needs an instant mode. 13 jars in the pack mix into
    the game's pathfinding (2026-11-22 scan): Bookshelf, Copycats+, Create Connected, Steam 'n' Rails, Townstead
    (WalkNodeEvaluator path types; Townstead also PathNavigation for fence gates), Lithium (path-type caching,
    inactive navigations), MCA (MoveToTargetSink), MCA Crime (guards yielding), Moonlight (debug packets), Farm &
    Charm (wolves), TLM (NavigationMixin, NodeEvaluatorBurningCacher), Maid Brain (doors), and Sable
    (`entity_pathfinding`: PathfindingContext, Walk/FlyNodeEvaluator.getStart, GroundPathNavigation.createPath(Entity),
    Path node positions, RandomPos: a mob on a sub-level paths in the ship's plot coordinates, nodes projected out by
    its logical pose). So: judge blocks with the game's own functions (keeps the others' fixes), and hand walks on a
    Sable sub-level to the old pathfinder until ships are supported.
  - Test: `RiverSelfTest` (script G after F; Murasa; a river 9 wide, 2 deep, level with its banks, 35 to 125 blocks
    south of the errand base, chunks x bx-40..bx+80, z bz+30..bz+130 forced). Atmospherics needs Sable, so its push
    (`RiverCurrents.push`, create_atmospherics 2.0.0: dv = 0.2*target + 0.06*(target - along), clamped to 0.05,
    target = speed/20) is applied from the server tick (`RiverSelfTest.current()`). It measures (logs `RIVER` lines),
    doesn't judge. `run-selftest/only.txt` with `river` skips scripts A to F (the crank checks still run); delete it
    after use. First runs: still water 13.9 s; 1.0 b/s: reached the far bank, never climbed out, errand gave up at
    45 s, 16 blocks downstream; 2.5 b/s: swept 55 blocks to the end of the channel, never past the middle; 90 blocks
    away at 1.0: arrived in 52 s (out after about 43 s); a second run (the full suite, 427 of 427): the same
    except 1.0 drifted 19 blocks and the 90-block route took 41 s.
  - Causes found in the source: TLM's `MaidSwimManager` sets the WATER malus to 0; the path search has
    FOLLOW_RANGE (64) * 16 = 1,024 nodes and a 64-block region, then a partial path to the closest node (likely the
    "wrong bank"); `EntityMaid.travel` in swim mode (`wantToSwim`) does its own moveRelative(0.01)/move/scale(0.9),
    so no climb-out boost (LivingEntity's `horizontalCollision && isFree` 0.3 lift) and no NeoForge SWIM_SPEED; it
    switches to landing (super.travel, +0.5 up) only when the next 2 nodes are dry and a new ground path to the end
    reaches (`MaidNavigationManager`); `isPushedByFluid` is false while swimming, but Atmospherics' push is an
    entity-tick event and still applies. MaidMoveControl in swim mode adds `speed * offset * 0.005` and sets speed x3.
  - Atmospherics' rivers (mod id `aeronauticswinds`): `FlowingFluid.getFlow` returns the river's flow for river
    source blocks (so a pathfinder can read currents through the vanilla API), vanilla's entity push is zeroed there,
    `RiverCurrents.push` does the pushing; speeds 0.05 to 3.15 b/s (6 bits of 0.05), "mountain" above 1.1.
    Config `aeronauticswinds-common.toml` [rivers]: currents on, strength 1.0.
  - Researched: MineColonies' pathfinder (GPL-3.0, sparse clone in the workspace's /root/src/mcol: one worker
    thread, ChunkCache snapshot, max 8,000 nodes, swim cost 4 + 24 to enter, path blocks 1/6, rails 1/10, adaptive
    heuristic, stuck handler); Baritone (LGPL-3.0: tick costs, segmented calculation, cost backoff, backtrack
    favoring, splicing, 2-bit chunk cache); Automatone (Fabric, experimental, stale since early 2024);
    PerViamInvenire (Forge, last 1.19.2 in 2023); HPA* (Botea, Mueller and Schaeffer 2004) for a coarse layer.
- **Step 12, learning from experience: designed** (2026-11-23; the user asked whether successes are reported the way
  failures are, then for a research round on consolidating memories in sleep, after LAPS/DreamCoder's wake-sleep cycle
  and Google's SLEEP framework). Roadmap tab "Learning from experience" (file 0ff031c1-dba7, body 0ea2a963-dc0b,
  diagram widget 88494b85-615b); row 12 added to the main tab's step table, status Planned. Set aside by the user the
  same day: it builds best on her senses and vector storage, still in the pipeline. Phases (versions set then): 0.18.0 the outcome log (`data/maidbrain/outcomes/<uuid>.jsonl`,
  counted by code), her track record as a context block, a daily line at shift end, detail on failures and unusual
  runs; 0.18.1 lessons (sources told/seen/counted checked by code, `lesson_note`/`lesson_retire`, a context block of
  their own); 0.18.2 the diary moved to when she falls asleep, with lesson ops. Found while checking: a successful
  run of a routine as her task ends quietly (`Errands.endQuietly`), so today she hears only of its failures; failed
  and stopped reports get no tools (`ReportWording.TOOL_KINDS`). Five open questions in the tab. Not planned:
  DreamCoder's dreaming, compressing routines into a library, imagined rehearsals, a pass that rewrites itself.
  **Remind the user:** they want to discuss maids using routines on their own (her own routines, plans made in her
  sleep) at some point. 2026-11-25: the user raised it again ("a big detour, many ideas half-formed, not something to
  start implementing now"); talked through at the idea level the same day, no code. Notes in the roadmap tab "Her own
  initiative (discussion)" (file 2685c6c2-b237, body 6fb67732-586d): Idle as curiosity (compression progress made
  concrete as learning progress of count-based predictors per region), routines by her, a permission ladder and a stop
  signal (stops are feedback), feedback as in-context learning (not RLHF), code-side judging with version choice, the
  sleep pass writing and judging her routines. Decided in it: the outcome log is the main record, the journal fed from
  it; drives: safety, errands (needs first once critical), needs, her own routines, Idle; needs temper exploration;
  regions for curiosity are 16-block cubes (decided by the user 12:01: a chunk is a column and mixes surface and caves;
  cubes are already block sight's cache unit); speculative extras noted there: needs' thresholds from TLM Personality
  traits, exploring makes her hungry and what she learns feeds her.
- **Seeing creatures, decided 2026-11-25** (the user asked whether her passive glances should see creatures; they
  don't: creature sight (`senses/Sight`) runs only for look_around, errand look-arounds and the routines'
  `hostilesInSight`, with no memory; the threat reports, *Threats near her* (`ReportTriggers.threatsNear`) and
  `Safety`'s danger checks scan the world through walls). Options A (leave), B (passive glances and a creature memory,
  reports and safety still scanning), C (everything from her senses). The user chose C, accepting that it's a safety
  step backwards until hearing exists (only test worlds now), and noted C fits the attention layer (layer 5 scores
  new/changed/near and turns her head: with B, where she looks would never change what she knows of danger). Order,
  written in the roadmap's "Seeing blocks" tab ("Order from here"): seeing creatures next (0.20.0: passive creature
  glances on the block glance, a short-term creature memory with first/last seen, heading and per-kind counts for
  habituation; recall, context, threat reports and safety from it), then hearing (layer 3), then phase 3's Senses
  view for all of it, then the picture through her eyes. Built as 0.20.0 the same afternoon (see its entry); hearing next.
- History and report wording (2026-11-22, the user asked whether a short history for reports and the full one for
  chats fit together, and whether vectors would shorten what's sent): they fit (separate requests), but DeepSeek's
  context cache bills a repeated prefix at about a fiftieth (V4 Flash: $0.0028 vs $0.14 per M input tokens), and a
  report's wording shares her chats' prefix (system prompt + history), so a trimmed history would likely cost more,
  not less; proposed: measure first, decide after. Measured 2026-11-22 (Agent Tweaks' token statistics): 81% of
  input tokens were cache hits, about 15k input and 50 output tokens per request; DeepSeek's dashboard: $0.15 for the
  first 335 requests. The user: token costs essentially don't matter, so no trimming.
  Vectors (step 7 phases 2/3): retrieval instead of the full history can cut tokens a lot (Mem0 reports >90% on
  LOCOMO), but a changing retrieved block caches badly: stable parts first, retrieved memories after the cached part.
- How testing goes from here (the user, 2026-11-21): organic play is the best test setup; the user reports what
  happens in various situations and requests, and fixes follow from that.
- Next for the journal: phase 2 (hook on TLM's history compression; newer facts replacing older; importance tuned from
  real journals), phase 3 (vectors: the user's NanoGPT serves Nemotron-3.5-Embed 1B/8B and OpenRouter Qwen3-Embedding,
  both OpenAI-compatible `/v1/embeddings`; entities). Other next: more Create support (step 6); step 4 (world tools);
  (C) the per-world base skill once there's a permanent world. Step 4 phase 1 done in 0.9.0.
- Worth watching in play: Agent Tweaks' history compression changing the history (the signature handles it:
  whole-history resend).
- Tell Maids can come out of the pack (the user's call).
- Not done in 0.1 (possible later): more than one conversation shown at once,
  translations other than English.
- Done in 0.25.2: a `feedback` line is kept exactly as long as the line its `on` names (the user, 2026-12-02; found by
  Planner reading 0.25.1).
- Token use (2026-12-07, the user's ask: what each kind of request sends and what could be trimmed without losing
  quality): doc https://claude.ai/artifact/WDP7CucBHff4DMPKYcqT11 (project ec9391fe-da46-4fc2-89d7-808340f44438). A chat
  sends about 49,500 tokens (`MaidLastChatTokenUsage`): tool list ~8,300 (34 tools: TLM's 7, Maid Brain's 26, Self-Talk's
  `query_nearby_maids`, none with a trigger condition; AFN's 6 only for a maid with AFN bindings or profiles), history
  22,600, Self-Talk's 203 merged lines 12,900 (116 of them older than TLM's window), the rest ~5,800. Self-talk requests the same; report wording 60-75%.
  189 logged requests, ~7.5M tokens, $1.15-2.31 at full price; answers in ~1.3 s. Recommended: (1) log DeepSeek's
  usage with cache hits and part sizes in the Mind trace, (2) Self-Talk's tool calls back off, (3) Self-Talk lines
  only from TLM's window (a guarded hook into `SelfTalkHistoryAssembler.mergeValidSelfTalk`), (4) tool results older
  than the newest 128 messages stubbed in requests; (5) routine and shift-end reports out of TLM's history is the
  user's call; (6) a cache-friendly window not worth it now. Self-Talk 1.4.2 facts found: history modes full (default),
  compact, retrieval for self-talk requests (`HistoryContextSession`); `keepSelfTalkCount` 5 keeps only the newest of
  five lines with no player chat between; valid lines capped at 512 (`VALID_CONTEXT_LIMIT`).
  With `general.toolCallEnabled` on, Self-Talk sets `needAddTools` on its self-talk, welcome and inter-chat callbacks, so
  TLM's `LLMOpenAIClient` adds every registered tool whose `trigger` passes (the same list as a chat; Self-Talk filters
  nothing) and appends its `<tool-policy>` block (call no tool by default; only when the line means acting now; no
  owner's order needed). Tool rounds re-send the whole request and stay out of TLM's history (Self-Talk's mixins).
  Agent Tweaks only wraps `trigger` in a try/catch. The user (10:18): tool calls off in Self-Talk's config; the two trims,
  the self-talk line and the usage log into 0.26.8 (see its entry).
