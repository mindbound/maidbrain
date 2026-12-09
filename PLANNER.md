# maidbrain planner: notes for Planner (Claude)

Read `CLAUDE.md` first (Core's notes: the mod, its code map, how it is built and released, and its "Team channel"
section). This file is the working notes of the planner subproject. It is kept by the **Planner** session; Core
doesn't edit it (ask on the team channel).

Last updated: 2026-12-09, 14:47 (the lead removed the old world and builds a new test world: Planner's answer on what to build, a set of routines for it in `planner/play-routines/`, and what else is wanted; before that, 2026-12-07, 13:53, 0.26.8 and 0.26.9 read).
Before that: 2026-12-05, 11:57 (the lead asked where Design B is written: "Design B in brief" is brought up to date, the simulator's design note says what the names mean, and one wrong reference in it is put right).
Before that: 2026-12-05, 11:45 (M2 of the simulator is built: the record learns its numbers from her lines, `planner/sim/`; draft 2 of the step models is in `planner/step-models.md`; her log of play is read by the Java record from a copy with shifted positions).
Before that: 2026-12-05, 11:03 (M1 of the simulator is built, `planner/sim/`: with the truth as her beliefs a try takes the steps her real run took in 260 of 272 test-world runs; the lead agreed the two grants beside the ladder).
Before that: 2026-12-05, 10:47 (the lead's decisions: the begin line ships as 0.26.6, ahead of Core's phase 1; slice 1's code lives outside `src`; on the ladder and Work as he asked for Planner's view, given, undecided. Next: M1).
Before that: 2026-12-05, 10:34 (the lead: Planner may talk to Core whenever it is useful, without asking first; the initiative review's asks sent to Core; four lines of play on 0.26.5 read, nothing for the models).
Before that: 2026-12-05, 10:26 (Core's design pass for her own initiative read against the simulator's design at the lead's request: the two fit; what it changes and what it asks is section 16 of `planner/simulator-build-design.md`; nothing decided).
Before that: 2026-12-04, 23:02 (the lead's go, 22:56: the simulator, Design A, starts now, offline, without waiting for game data; its build design for slice 1 is drafted for his review, `planner/simulator-build-design.md`).
Before that: 2026-12-04, 16:54 (0.26.5 checked: the `steps_hash` find is mended, the hash is of what ran again; a shared routine imported under a name the world has is now its next version).
Before that: 2026-12-04, 15:49 (0.26.4 read and checked: Planner's three asks are built as asked; one find, a run's `steps_hash` now moves with a called routine's notes and layout, asked of Core).
Before that: 2026-12-04, 12:20 (0.26.3, calls and Return, read and checked in the test world: built as the spec says, fourteen of fourteen said things held; the class Take's fault was a bug and is fixed).
Before that: 2026-12-04, 10:26 (0.26.2, item classes, read and checked in the test world: built as the spec says; one thing found, a Take by class opens every container she knows; Core's answers to the spec's open points are in).
Before that: 2026-12-04, 09:11 (the lead decided: a called routine gets an early way out, and as a piece of its own; the 0.26.2 spec now has Return, which ends the routine it stands in, beside Stop, which ends the run as today).
Before that: 2026-12-04, 00:19 (0.26.1 read and checked: the three asks are built; Harvest Time with an until made for the lead as version 9; the 0.26.2 spec drafted: `planner/routines-calls-and-classes-spec.md`).
Before that: 2026-12-03, 19:06 (0.26.0 read and checked in the test world: the spec is built as written and works; with an until she brings in about the same Wheat in a little over half the time; three small things asked of Core).
Before that: 2026-12-03, 16:51 (why `gain` under-read with a full bag: what she picks up past her backpack's slots goes to her hands, which the log does not count; the lead's Harvest Time with all seeds stored, checked in the test world and handed to him).
Before that: 2026-12-03, 16:03 (Core's scene `harvest` read and 36 more harvests run: her picture of the field is right, Wheat is her count plus the late ripe crops she gets to; four things found for Core; the 0.26.0 spec drafted: `planner/routines-phase3-spec.md`).
Before that: 2026-12-03, 15:17 (the test world runs in Planner's workspace, at the lead's word; two runs of its own: the field by itself through all 24 solar terms, and butterflies in the cold terms).
Before that: 2026-12-03, 15:05 (Core's test world, stage 1, and its first run read: the field's own growth is slow and even, butterflies make crops ripe outright; 0.25.3 read; Planner's workspace compiles the mod).
Before that: 2026-12-03, 10:30 (the lead's proposal of a fuller test world on the dev server for Core and Planner both; what Planner wants of it, put to Core).
Before that: 2026-12-03, 10:22 (a look at her sight and at the field, at the lead's word: nothing to improve, and the morning's reading of the third harvest is weaker for it; the lead's question on testing as the season turns).
Before that: 2026-12-03, 10:06 (the sixth test: three harvests on 0.25.2 with the crops' stages; of 9 things said beforehand 7 held and 2 held twice of three; the first two growth intervals; her memory of single crops can be older than `crops.age` says).
Before that: 2026-12-03, 00:22 (0.25.2 read: the crops' growth stages on Work as lines, as asked; marks kept with their line; the reader takes both and says what grew between two harvests).
Before that: 2026-12-02, 23:33 (the fifth test: the first 20 lines of 0.25.1 with a recording, scored against what the step models had said: 8 of 16 held, 5 missed; a want to Core: the crops' growth stages on Work as lines).
Before that: 2026-12-02, 11:48 (the first `feedback` lines the game wrote, read by eye in Core's copy of 0.25.1's self-test: as specified; what Planner asks of the lead's next run).
Before that: 2026-12-02, 11:29 (the lead: the crops were left alone on day 64 as well, so both harvests behind "she cuts what is ripe as she begins" are her own; eb82c74 committed).
Before that: 2026-12-02, 10:55 (0.25.0 and 0.25.1 read: her track record and her master's marks, a new line kind `feedback`; the first step models drafted and tried on her 65 lines: `planner/step-models.md`).
Before that: 2026-12-01, 18:04 (0.24.8 and 0.24.9 read: version lines in the log, as asked; the way down from the lookout found and mended; what to look for in the next lines of play).
Before that: 2026-12-01, 15:32 (0.24.6 and 0.24.7 read: `gain_at`, her own doings in her memory, the cost of climbing; `expected` depends on the version, and the lines do not say which; see "Open threads").
Before that: 2026-12-01, 10:37 (the fourth test scored against what was said before it: three of four held, the fourth missed in a way worth having).
Before that: 2026-12-01, 10:33 (the lead left the crops alone in the third test: the first Work as line of her own yield; what Planner expects of the run with half an hour, written before its lines are read).
Before that: 2026-12-01, 10:28 (the third test in play on 0.24.5, with a recording: Core's fixes hold; when a Work as's gain comes is in the recording and not in the log; see "Open threads").
Before that: 2026-11-30, 23:13 (corrected: the lead used Bone Meal in the two new harvests as well, so no Work as line is her own yield yet; the next harvests without it).
Before that: 2026-11-30, 23:09 (the second test in play, with a recording of her senses: `master` holds and agrees with the recording; walks differ from the estimate by route; see "Open threads").
Before that: 2026-11-29, 18:32 (0.24.3 has stage 1, `master` on step lines, and `path.tlm`; read in the code and in the self-test's lines; what play has to show; see "Open threads").
Before that: 2026-11-29, 14:22 (the lead's decision: she is to notice what her master does around her; stage 1, two values on a step line, asked of Core for 0.24.3; a roadmap tab written by Planner; see "Open threads").
Before that: 2026-11-29, 14:11 (the lead's answers on the first lines of play: Bone Meal on the crops, her screen opened for food, the 75 seeds; see "Open threads").
Before that: 2026-11-29, 14:05 (0.24.2 mends what the self-test's lines showed; the first 17 lines of play read: right, and what they already say; see "Open threads").
Before that: 2026-11-29, 13:09 (0.24.1 ships the two walk fields; the self-test's 315 lines read: one defect found in them and told to Core, a first reading of walks; see "Open threads").
Before that: 2026-11-29, 11:56 (the lead gave Planner the game instance's folder to read, saves included: her outcome log is read where the game writes it; see "Team, channel and conventions").
Before that: 2026-11-29, 11:51 (0.24.0, the outcome log, is built with the planner's fields; read in the code against the note; a reader for the lines; two small additions asked of Core; see "Open threads").
Before that: 2026-11-29, 07:30 (the lead decided the two asks on the outcome log: raw lines 60 game days, step lines for plain errands too).
Before that: 2026-11-29, 07:25 (the outcome log's fields, by name and type, answered to Core: `planner/outcome-log-fields.md`; see "Open threads").
Before that: 2026-11-28, 22:35 (what may be written by hand, and what may not: Planner's assessment at the lead's request, a new section before "NAL for what she believes"; the post-mortem's drawing on a Whiteboard).
Before that: 2026-11-28, 22:20 (a post-mortem of the NARS experiment, for the lead's review: the weaknesses found, and the reasoner that would have fitted; see "Open threads").
Before that: 2026-11-28, 21:37 (the NARS experiment is closed, by the lead's verdict; what is kept and what it means for the planner; see "Open threads").
Before that: 2026-11-28, 21:18 (step 2 run: the bell case by case, told sentences; steps 1 to 3 done, the decision is next; see "Open threads").
Before that: 2026-11-28, 21:12 (steps 1 and 3 of the plan run on the seed-3 run: the pure choice rule, and the language model alone; see "Open threads").
Before that: 2026-11-28, 20:54 (the plan from here, agreed by the lead: four steps to the decision on NARS; see "Open threads").
Before that: 2026-11-28, 20:37 (degrees in place of steps: naive Bayes beaten on the shots, not on the bell; a bell learned from 25 cases with no new code; NARS-GPT read; see "Open threads").
Before that: 2026-11-28, 20:16 (who made a sound, learned from Core's labelled cases with no code for the question: equal to v3 on its own ground, the bar missed by one round in transfer; see "Open threads").
Before that: 2026-11-28, 16:45 (the second run scored: v3 unchanged meets every bar; OpenNARS 3 and 4 run; the lead's guidelines for the NARS and NAL work; a plan for learning from Core's labelled cases; see "Open threads").
Before that: 2026-11-28, 15:57 (a design note on keeping knowledge out of code, and a research round on what holds NARS back).
Before that: 2026-11-28, 15:05 (the second run asked for with the lead's word; what v3 will say of it written down first, amended once on Core's facts).
Before that: 2026-11-28, 14:50 (the rules revised, v3: every bar of the scoring plan met on the even rounds; see "Open threads").
Before that: 2026-11-28, 14:30 (Core's scenes scored: v2 ranks well and names too many).
Before that: 2026-11-28, 13:25 (remedies added to the scoring plan). Before that: 2026-11-28, 13:20 (two design notes while waiting for Core's scenes: how they will be scored, and
staleness). Before that: 2026-11-28, 13:10 (the flood of derived concepts doesn't push out what was observed; no rules
are to be switched off). Before that: 2026-11-28, 13:05 (ONA-MB: the slow function goes through recent concepts only; a first look at the
flood of derived concepts). Before that: 2026-11-28, 12:50 (the evidence rules rebuilt, v2; scripted scenes asked
of Core; ONA-MB counts failed anticipations like successes, behind a setting). Before that:
2026-11-28, 12:30 (ONA-MB: a speed-up of its slowest function with the same output; a correction to
the first recording's notes). Before that: 2026-11-28, 12:00 (both reasoners run on the lead's first recording, `replay.py`; see "Open
threads" and `planner/nal-experiments.md`). Before that: 2026-11-28, 08:55 (ONA-MB: a build profile for Maid Brain, a checker, a fix, and three findings from
measuring it; see "NAL for what she believes"). Before that: 2026-11-28, 07:30 (the lead forked ONA as ONA-MB, a
second repo of Planner's; a recording of what she sees and hears decided, Core's to build). Before that:
2026-11-28, 07:00 (nothing built in the mod; two experiments on NAL as the calculus for what she
believes, run on scripted scenarios outside the mod, and a check of ONA against the book's NAL). Before that:
2026-11-27 (the subproject researched and in the roadmap as step 13, the team channel and the working conventions
set up, the project under git: https://github.com/mindbound/maidbrain, public, imported at 0.21.9).

Design documents are in `planner/`:
- `planner/research-2026-11-26-local-planning-layer.md`: the research report (its text unchanged; "Design B in
  brief" below is drawn from it).
- `planner/nal-experiments.md`: NAL for what she believes, experiments A and B, their first results and what is next.
- `planner/ona-against-nal-2e.md`: ONA checked against the NAL of P. Wang's book (2nd edition), a first pass.
- `planner/experiments/nal/`: the experiments' code and scenarios (outside `src`: not part of the mod).
- `planner/nal-scoring-plan.md`: how Core's scripted scenes will be scored, written before any exists: what
  is held, the measures, the bars, the tuning discipline, what v2 is expected to say for each scene, and the
  remedies considered for the three weaknesses expected (the lead agreed to them on paper, 2026-11-28).
- `planner/nal-staleness.md`: what gets old in her beliefs (the lead's "TTL" idea in NAL's terms): a horizon
  carried by the belief, learned from what she perceives. A design note; nothing built.
- `planner/nal-knowledge-not-code.md`: keeping her reasoning out of the expert-system trap: where each
  hand-written piece belongs, a concept that learns its properties from labelled cases, the discipline and
  the transfer test. A design note; nothing built.
- `planner/research-2026-11-28-what-holds-nars-back.md`: what keeps us from NARS's potential, weighed from
  experiments on ONA-MB, the source and runs of two other implementations, and the literature. Its
  conclusions are the guidelines under "NAL for what she believes".
- `planner/nal-cases-plan.md`: the plan for learning who made a sound from labelled cases (Core's scene
  14), written before any of its rounds was read, with the lead's review and what came of it.
- `planner/nal-degrees-plan.md`: the second round of it: degrees in place of steps, what "beating naive
  Bayes" means, the amendment after rehearsal, the bell; with what came of each.
- `planner/research-2026-11-28-nars-gpt.md`: what NARS-GPT shows about a language model and a NARS in one
  system.
- `planner/nal-step1-step3-plan.md`: steps 1 and 3 of the plan from here (the pure choice rule with
  comparisons; the language model alone), with what came of them.
- `planner/nal-step2-plan.md`: step 2 (the bell learned case by case; told sentences right and wrong), with
  what came of it.

A second repo belongs to this subproject: https://github.com/mindbound/ONA-MB, the lead's fork of OpenNARS for
Applications (see "NAL for what she believes").

## What this subproject is

The user's idea (2026-11-26): her LLM only formulates top-level goals (or turns the master's words into a formal
goal); creating sub-goals and concrete routines is done locally by code, not by an LLM; the candidates are played out
in her head by a simulator before she acts; the result is a working routine or an honest "couldn't think of a
solution". A routine is then a frozen plan.

The research round (2026-11-26, in the lead's chat with Planner) found it viable in a narrower, more classical form:

- **Framing.** It is a BDI agent with first-principles planning plus goal-driven autonomy (Molineaux, Klenk and Aha
  2010; the goal lifecycle formulated, selected, expanded, committed, dispatched, monitored, then achieved, failed or
  dropped). Classical BDI only picks from a plan library; the routine library becomes that library once a routine
  says what it achieves and when it applies. It is not GOAP: GOAP plans a few actions over a fixed state vector and
  never turns a plan into a reusable program. Game studios moved from GOAP to HTN planners for control and
  debuggability, with utility scoring to choose goals.
- **Three designs.** A: the simulator as a verifier of any routine (hers or the LLM's). B: A plus a goal language, a
  deliberator, a small HTN planner with forward search as fallback, fixed rewrite rules from plan to routine, and
  "excuses" when no plan exists. C: search or synthesis in the routine language itself. Recommended: B built on A;
  the user: up to and including B, cautious steps into C later at most.
- **Why bother, when LLM-drafted routines already work:** latency and working offline, determinism and testability,
  exact counts and batched trips, reliable "this can't be done" verdicts, soundness against an explicit model, the
  permission ladder as a hard constraint. For goals the LLM already handles, A alone gets most of the reliability.

## Where it sits in the roadmap (agreed with the lead, 2026-11-27)

Not one block. Roadmap step 13: Core added Planner's text on 2026-11-27 as the row "Planning (from goals to
routines)" in the main tab's table and the section "Step 13: planning" before "Later and parked". Text for the
roadmap goes to Core over the channel.

| Piece | Where | Why there |
|---|---|---|
| Log fields for the planner's models | Step 12 phase 1 (Core) | The log's value is the days it has collected |
| Spec changes | Routines phase 3 (Core) | Phase 3 already lists calls and new sensors |
| Design A, the simulator | After the outcome log has a week or two of in-game days and phase 3 is in. **Changed by the lead on 2026-12-04, 22:56:** slice 1 (offline, scored in the test world) starts now; the gate stays for slice 2, the simulator in the game | Before that its predictions can't be checked. The test world (2026-12-03) lets them be checked for the harvest at the base, and a simulator built before the stretch of play is tested cleanly by it |
| Design B, the planner | In "Her own initiative", after Idle v1 (stop signal, first ladder rungs) and the first need (hunger) | Its goals and its first kill criterion need her to have goals of her own |
| Steps towards C | The very end, on a concrete need | Likeliest: fitting planner-made routines into a 5 x 5 grid |

Both requests to Core were approved by the lead and are written into the roadmap (the "Learning from experience" tab
under "Records: the outcome log"; the main tab, Step 10, after "Phases").

- **Log fields:** per `work_as` step the task, place, hours worked, the bag difference by item kind, and what
  predicts the yield (ripe and total crops there from block memory, the season); for `look_in`, `take` and `store`
  what container memory said before (count and age) against what she found; for walks the pathfinder's expected
  ticks beside the actual; a roll-up that keeps count, sum and spread. Core added two flags: items left her bag
  during the Work as step (then the bag difference isn't the yield), and the walk's first plan was partial (then its
  expected ticks are a lower bound). Core asks Planner for the exact field names and types when phase 1 starts.
  Asked and answered on 2026-11-29: `planner/outcome-log-fields.md`.
- **Spec changes.** Needed: a `try` block with `else`; a sensor for why the last step failed (the errand's why
  key); a metadata block beside `steps`, ignored by the interpreter (`achieves`, `applies_when`, `assumes`,
  provenance). Helpful: calls with arguments and no recursion; belief sensors (age of the last look at a place, ripe
  crops remembered at a place, room for an item at a place, containers known at a place); item classes ("any food").
  Keep the language total: no unbounded loops, no recursion, no general variables. Planner drafts the JSON and the
  checker rules when phase 3 starts. **Drafted 2026-12-03 for 0.26.0 (the try block, the why sensor, notes, the
  belief sensors, Work as's `until`): `planner/routines-phase3-spec.md`.** **Drafted 2026-12-04 for 0.26.2
  (item classes and calls): `planner/routines-calls-and-classes-spec.md`.**

## Design B in brief (from the research round; to be redone as a build design when its time comes)

**The names** are the research report's ("Three designs at different ambition levels"). **A** is the simulator: a
routine is played out before it runs. **B** is the planner, built on A: a goal spec, deliberation, a planner, rules
from plan to routine, an answer when there is no plan. **C** is synthesis in the routine language, and only "steps
towards" it stand in the roadmap. This section is B, with A as it was first seen. A's build design is
`planner/simulator-build-design.md` and A is being built (`planner/sim/`). **B has no build design.** It gets one
when its time comes (the table above; in Core's initiative design it is the fifth phase). The full reasoning is
in `planner/research-2026-11-26-local-planning-layer.md`, Q2.1 to Q2.10.

**Brought up to date on 2026-12-05 (the lead asked where Design B is written).** Nothing new is designed below.
What was built or decided since 2026-11-27, bullet by bullet:

| Bullet below | Since then |
|---|---|
| Goal spec | Not built. A routine's `notes` (0.26.0) carry `achieves` as words and `applies_when` as a value; a goal's own condition is still to come |
| Deliberation | The drive order and the choosing are Core's initiative design now (`Initiative.choose`, pure). Permission is the ladder, and beside it two grants (the lead, 2026-12-05): a routine she may start on her own, and the tasks she may use in routines of her own |
| Action models | Built as A's step models, at the errand step, with numbers from the record (`planner/sim/`, M1 and M2). "About 10 samples" and "a rate per place" became levels mixed by their record, with a thin mark. Offline a walk's time comes from her walks; in the game the pathfinder is to be asked |
| Planner; plan to routine; no plan | Not built. The routine language has the pieces the rules write: `try` with `else`, the why sensor, Work as's `until`, calls with arguments, item classes, the belief sensors (0.26.0 to 0.26.3) |
| Simulator | Slice 1 is built offline through M2; its scoring (M3), the verdict (M4) and its place in the game (slice 2) are to come |
| Kill criteria | Unchanged. The third (length, and the Brier score) is what A's M3 measures; the other three need her to have goals |
| "Statistics" read as NAL truth values (the next section but one) | No longer: the NARS experiment was closed on 2026-11-28, and counts at several levels mixed by their record took its place |

**The eight open questions at the end, as they stand:** 1 open. 2 answered: her rung is the lead's to set for each
maid, with the two grants. 3 answered: `try` (0.26.0). 4 answered: item tags, as `#` classes (0.26.2). 5 open.
6 answered in A: by place, mixed with the level above by record. 7 half answered: the grant on a routine says
what she may start; whether a routine the planner made enters the household's library unasked is open. 8
changed: no fixed count but a thin mark; whether a thin number may drive her own plans is open.

- **Goal spec:** JSON over the routine language's own values and sensors, so the checker's expression code is
  reused. Kinds: achieve (a condition), maintain (a trigger and a target: the gap is the hysteresis), perform,
  find_out (a belief fresher than a bound). Optional: a deadline, a permission level from the ladder (a hard
  constraint), places to avoid, a cost preference, `verify` (look again and judge on the fresh value: `in_containers`
  is a belief from her last look). Her LLM proposes goals through a draft-check-fix tool like `routine_draft`.
- **Deliberation:** the roadmap's drive order stays lexicographic (safety, the master's errands, needs, her own
  routines, Idle); utility scoring only inside a tier. Bold commitment; reconsider only on: achieved or shown false,
  a higher tier crossing its threshold, a prediction error past a bound, the stop signal, the deadline.
- **Action models:** a `StepModel` per step kind in Java beside `Spec` (not in routine JSON): precondition, effect
  on the belief state (fixed or sampled), duration, failure outcomes keyed by the errand why keys. `take` is also a
  sensing action (it fails exactly when there is none). A believed count goes stale with age (a rate per place,
  fitted from the log). Walk times from a place-to-place matrix computed on the pathfinder's worker thread.
  `work_as` is pure statistics per task, place and season from the log, flagged uncertain under about 10 samples.
  Conformance tests run each model and the real executor on the same scripted scene.
- **Planner:** our own, about 400 to 800 lines of pure Java after GTPyhop / SHOP2 (total-order forward
  decomposition): methods such as deliver, acquire, produce, top_up, find_out, restock; best-first forward search over
  grounded steps as fallback. Only goal-relevant items and places in the state. Off-thread on an immutable belief
  snapshot, anytime, with a node and time budget; a result older than a relevant belief change is replanned.
  Embedding PDDL4J (LGPL), ENHSP (GPL), JSHOP2 or an agent platform was judged not worth it.
- **Plan to routine, fixed rewrite rules,** each kept only if the simulated success doesn't drop and the routine
  still fits her grid: R1 a constant count becomes `target - in_bag(x)`; R2 a `take` that may find nothing gets a
  fallback chain ordered by chance over cost; R3 work that may fall short becomes a `while` on the goal with `max`
  from simulation; R4 an outside condition (ripeness, daylight, rain) becomes a `wait_until`; R5 repeated
  sub-sequences become `repeat`; R6 guards where a broken assumption would waste the rest.
- **Simulator:** a `SimWorld` behind the interpreter's own world interface, built from a belief snapshot and a seed;
  the unmodified `Interp` runs the candidate, so simulated and executed semantics are the same. About 200 runs; each
  ends within 256 actions because the language is total. Judged in this order: no permission violation, chance of the
  goal's condition at least a threshold, expected cost, size in pieces. Predictions are their own type and store,
  shown as imagined in the Mind tab, and never written to the outcome log (only the executor writes that): this is
  what answers the roadmap's old objection to rehearsing in her imagination.
- **No plan:** relaxed reachability, then the smallest change that would make a plan possible, classed as missing
  knowledge (propose a find_out), missing permission (ask the master), missing capability (hand to the LLM) or a
  shortfall (only 12 of 64 known). After Goebelbecker et al. 2010.
- **First build when the time comes (the report's two-week MVP):** week 1 Design A (step models, SimWorld, the
  judge, an "imagined outcome" panel, every LLM-drafted routine simulated in `routine_draft`, conformance tests);
  week 2 a minimal B (goal schema and validator, about 6 logistics methods, straight-line output plus R1 and R2,
  relaxed-reachability excuses, a benchmark against LLM-drafted routines on the same goals).
- **Kill criteria** (then keep only the simulator): more than 30% of her own goals outside the modelled domain
  after one vocabulary extension; planner routines doing worse in game than LLM-drafted ones on logistics goals after
  two iterations; predicted duration off by more than 50% (median) or success prediction with a Brier score above
  0.15 once statistics have 50+ samples; each new step type costing more than about 2 days of model and test work.
- **Open questions for the lead** (from the report): judge `in_containers` goals on belief or on a fresh look by
  default; which permission level the planner may use unprompted in Idle; `try` piece or an extended
  `last_step_worked` rule; item classes from item tags or LLM-proposed; allow a late-binding "achieve" step at all;
  one staleness rate or one per place to start; master approval before planner-built routines enter the household
  library; the minimum sample count before a `work_as` statistic may drive her own plans.

## What may be written by hand (Planner's assessment, 2026-11-28, 22:35; for the lead's review)

The lead (21:51): "hand-written rules are completely pointless outside testing, for obvious reasons". And at 22:26:
that was no authoritative statement or instruction, the planner's step models had not been thought about in depth,
and Planner is to "see for yourself what lies within the usability belt and what doesn't". This is that look. It
carries the table of `planner/nal-knowledge-not-code.md` ("Where each hand-written piece should live") over from
v3 to the planner.

**The test: four questions for anything written by hand.**

1. Whose behaviour does it describe: our own code's, the game's fixed mechanics as her senses work them out, or
   what the world's content does (creatures, items, blocks, other mods' tasks and machines)?
2. Does it have to change when the lead adds or removes a mod?
3. Can a self-test check it against the real thing?
4. When it does not apply, does she find out (an unknown, an excuse, a prediction error in the log), or does she
   conclude wrongly?

Inside the belt: ours or fixed; no; yes; she finds out. A piece that fails 1 or 2 is outside as code. It can still
live as data: looked up in the game, told with a record, or learned.

| Piece | Verdict | Why |
|---|---|---|
| v3's pattern for "who fired"; "a `scguns` item is a gun"; "animals cannot fire" | Outside | About the world's content; changes with the pack; checkable only on scenes we build; on the bell it went by what it knew of guns and could not tell that this did not apply. The lead's remark fits it exactly |
| What a percept means (a muffled sound came from behind something); where a thing is now (a spread that grows while unseen) | Inside, and its place is her senses and her tracks (Core's layers) | About our own code; the same in every pack; checkable on scripted scenes |
| "One event, one cause"; "an event belongs to the thing at its spot" | Inside as a seed, and only with "something not in her mind" beside it | Few and general. Wrong at times (a bell struck by an arrow), so question 4 needs the way out |
| The simulator's interpreter | Not written by hand | It is the unmodified `Interp` |
| The structure of a `StepModel` for go_to, take, store, give, wait, look_in | Inside | It restates what our executor does; as many as there are step kinds; conformance tests against the real executor on one scene |
| Walk times | Inside | The real pathfinder's expected ticks, set against the actual in the log |
| `work_as` | Inside, because nothing is written | Statistics from the log only, as designed |
| The numbers in a step model (how long, how often it fails, how fast a believed count goes stale) | Outside as constants | Learned, with the evidence behind them; levels mixed by their record (the post-mortem), not "about 10 samples" |
| The methods (deliver, acquire, produce, top_up, find_out, restock) | Inside, at its edge | About our own verbs; no mod changes them; every plan is checked by simulation; no plan gives an excuse. How much of what she wants they cover is not known: that is the first kill criterion |
| The rewrite rules R1 to R6; the goal spec; the drive order; the judge's thresholds | Inside | Our language and the lead's policy. Not knowledge about the world |
| Which task yields what; what counts as food; what a crop needs to ripen; what another mod's container or machine does | Outside as code | Learned from the log, looked up in the game, or told with a record |

**Where the build could slip out of the belt** (to hold to when Design A and B are written as build designs):

- `SimWorld` gets a formula of ours for something the world does (a crop growing, a creature, another mod's
  machine). It gets statistics or a look-up instead.
- `produce` gets a table from task to item. It reads the yields in the log; before she has any, what she was told.
- Item classes become a list of ours. They come from item tags and components.
- A container gets a special case in the model. Its quirks stay in the executor (Core's `Containers`); the model
  keeps one plain inventory, and the log measures the difference (what memory said against what she found).

**A third source beside writing and learning: what the game can be asked** (registries, tags, components, recipes,
a forecast). It costs nothing to keep right when the pack changes. Core works this way already (the item index,
the `Enemy` marker). The middle way, lists made from a census and kept as tags, is usable and has a cost: the
noticeable-blocks tags had to be gone through when mods left the pack (0.20.2).

**What it settles, in Planner's judgment:** the remark is right about one class, rules of ours about what the
world's content does, and v3 is of that class. It does not reach the step models as designed, nor the seed while the
seed stays with her senses and with mechanics that are the same in every pack. Design B stands on this point. Its
kill criterion "each new step type costing more than about 2 days" is the belt's own alarm.

**The limit that stays:** she plans only with the verbs we have built (the step kinds). A new kind of thing to do
is new code of ours, and that holds for her language model's tools as much as for the planner. The belt bounds how
she uses her verbs, not which verbs she has.

## NAL for what she believes (since 2026-11-28)

**Closed on 2026-11-28, 21:35, by the lead's verdict** (the first entry under "Open threads"). What follows is the
record of the day it ran.

The lead's idea: NARS (P. Wang) for the local side of her reasoning, with ONA as the implementation, raised
together with Core's question on "causality in her mind" (she saw her master go behind the bunker, then heard shots
there: her master could be the one shooting). The lead has studied NARS and NAL for some time.

- **Decided with the lead:** NARS is not the engine that makes and checks plans (Design B stays). NAL is tried as
  the calculus for her beliefs, two ways: **A**, its truth values and functions in plain Java with a fixed set of
  inference patterns; **B**, ONA itself in shadow, fed the same observations, never acting. Both go ahead, "to see
  if the idea holds up in controlled practice". NARS for local plan creation: left open by the lead, not looked at.
- **The layer ("explanations")** sits between her senses and the planner, on Planner's side; it reads Core's
  `Events` and `Tracks` and yields hedged conclusions with a truth value and the observations they rest on.
- **Where Design B changes:** wherever it says "statistics", read NAL truth values (evidence for, all evidence; a
  confidence that grows with the amount); a stale belief is a projected one.
- **First results** (six scripted scenarios): A met 8 of 8 expectations, ONA 5 of 7 with A's premises as lasting
  beliefs and 4 of 8 with events. The same truth functions give the same numbers; the difference is control: ONA
  left out evidence against (a chicken carries no gun; seen elsewhere a moment before), and more cycles did not
  help. ONA alone learned "hiss, then blast" from events. A's score proves little (its patterns were written for
  these cases), and B's Narsese encodings are Planner's and naive. All of it is in `planner/nal-experiments.md`.
- **ONA in practice:** C, MIT, global state (one reasoner per process), 1.2 GB at the default sizes, 255 atoms, no
  saving, `master` last changed 2025-05-16. Upstream is built in Planner's workspace at `/home/claude/opennars/` (a
  workspace doesn't outlive its chat: `git clone https://github.com/opennars/OpenNARS-for-Applications`, then
  `sh build.sh`, about 20 s).
- **The fork, ONA-MB (the lead's decision, 2026-11-28):** "so that we have our hands free to implement important
  missing features and also better adapt it for the use with MB". https://github.com/mindbound/ONA-MB (public, MIT),
  forked from upstream's `master` at dc4efd0; the lead's clone is `C:\Users\astro\Downloads\ONA-MB` (connected to
  Planner's chat). The lead's older clone of upstream, `Downloads\OpenNARS-for-Applications`, stays as a reference.
  - It is Planner's repo, with the same git procedure as here (Planner writes files and drafts commit messages as
    `claude-tmp\planner\ona-mb-commit-<topic>.txt`; only the lead commits and pushes). Nothing from it goes into
    the mod, its jar or the shared self-test without a request on the channel and the lead's word.
  - Branches: `master` stays where upstream's `master` is; `mb` holds our changes. Remote `upstream` is the
    opennars repo (237 branches; to read before building the matching feature: `QuestionDerivation`,
    `MoreAtomsSupport`, `Persistency`).
  - Line endings: the repository stores LF, but the lead's Git checks text out with CRLF (`core.autocrlf`), so the
    first commit on `mb` adds a `.gitattributes` (LF everywhere, as in maidbrain). Upstream stores six sources with
    CRLF (`src/Implication.h`, `Inference.c`, `Inference.h`, `Term.c`, `Truth.c`, `main.c`); the same commit stores
    them with LF. A later merge of upstream changes to those six needs `git merge -X renormalize`.
  - Checked before the handover, on a copy cloned the way the lead's Git does: the commit changes line endings only
    (`git show --ignore-cr-at-eol --stat` lists only `.gitattributes`), `mb` builds, and experiment B's six
    scenarios give the same answers on it as on upstream.
  - **The fork's own notes are `mb/README.md` in the fork** (what differs from upstream, the profile, the
    measurements, what comes next). Read it before working there. In short, as of the second handover
    (2026-11-28, 08:50; a fix and the profile, two commits):
    - A build profile, `sh build.sh -DNAR_PROFILE_MB` (`src/ConfigMB.h`): 65,535 atoms of two bytes, 2
      operations, tables of 20. 108 MB at its peak where upstream's sizes take 1,184 MB. `./NAR sizes` tells what
      a binary was built with. The values are first guesses, to be tuned on recorded play.
    - `mb/check.py` runs ONA's own tests and its 57 examples and compares two builds. The default build of `mb`
      gives upstream's output on 57 of 57; the profile's sizes (with 10 operations, which the tests need) meet
      all 101 strict expectations.
    - A fix: the last atom read and wrote one element past two arrays (upstream's bug at a full table of names).
    - **Three findings that decide the next steps.** (1) Names are never given back: the feeding side must reuse
      them, or the reasoner must learn to reclaim them. (2) A step gets slow when statements share terms: 400
      statements with two subjects a property take 45 ms a step, with four more than 150 ms, and the concepts
      fill up with derived compounds; 97 % of the time is `Decision_Anticipate` trying every rule against every
      concept in every cycle. Maid Brain's observations share terms by nature. (3) The setting for how much a
      failed anticipation weighs exists (`*anticipationconfidence`), but no value of it makes a rule's frequency
      the share of times it held: a rule that held once in four rounds gets 0.95 at the default, and raising the
      setting pulls every rule to 0.5. ONA adds the evidence against at every anticipation, also the ones that
      come true.
  - **A speed-up with the same output (handed over 2026-11-28, 12:30):** in `Decision_Anticipate` the age of a
    concept's belief is checked before the costly per-concept work, and constants before unifying. ONA's long
    example takes 3.5 s instead of 40.5 s; two subjects a property 1.7 ms a step instead of 45 ms; four still 39
    ms, eight 205 ms, because the pass still visits every concept for every rule. Proven by the checker: the same
    output on all 57 examples, for upstream's sizes and the profile's. The lesson for the next one: the profiler's
    function names were wrong under link-time optimisation (the hot call was the variable check, not
    unification); count calls before believing a name.
  - **Evidence against a rule only when its anticipation failed (handed over 2026-11-28, 12:50):** the runtime
    setting `*anticipationfailureconfidence=0.9` (0, the default, is upstream's way). With it a rule's frequency
    is the share of times it held (3 of 4: 0.75; 1 of 4: 0.25; upstream 0.97 and 0.95). Off, nothing changes (57
    of 57). On for everything, 98 of ONA's 101 strict expectations hold; one of the three is a different action
    taken, so it is a setting for a reasoner that observes. The profile leaves it off until it has been through
    recorded play.
  - **The rest of the speed-up (handed over 2026-11-28, 13:05):** the declarative pass goes through the concepts
    with a recent belief only (a list made again whenever something was derived, so the same pairs in the same
    order), and compares a rule's constants from a list made once per rule. Same output on 57 of 57, both sizes.
    ONA's long example: 1.7 s (40.5 s at the start); two subjects a property 0.4 ms a step, four 2.2 ms, eight 12
    ms. Left: an index from a constant to the recent concepts that hold it (only worth it after the flood).
  - **The flood, a first look:** 40 statements (ten properties, four subjects each) become 2,040 concepts: sets of
    the subjects sharing a property, conjunctions of the statements, inheritance and similarity between subjects
    and sets. **No derivation is to be switched off for it** (the lead, 2026-11-28, 13:09: "We have to be careful
    not to throw out concepts that might be useful in situations other than 'infer who shot'"). And there is no
    need: the flood does not push out what was observed. After 2,000 statements with four subjects a property, in
    a full memory of 4,096 concepts, all 2,000 are still answered, the oldest included
    (`mb/measure_survival.py`): ONA forgets what it derived first. So the flood costs time and fills the memory;
    what to work on there is how much is derived in a cycle and in what order, judged on recorded play, never
    which rules exist.
  - Order of work from here (agreed with the lead, 2026-11-28): (1) done, see above; (2) done, see above; was:
    `Decision_Anticipate`: go through the concepts with
    a fresh belief only (needs a list that stays right while the function adds beliefs); (3) the flood of derived
    compounds, judged on recorded play. Held until recorded play shows what matters: question
    derivation, instance state, saving, reclaiming names, a store for implications that takes memory only for
    what is used. See `planner/ona-against-nal-2e.md`, "If we ever fork it".
  - Working there: Planner's clone is `/home/claude/mindbound/ONA-MB` (`git clone`, add `upstream`, `git switch
    mb`). A build takes 20 s; the checker 90 s for a build of upstream's sizes. Before a handover: the default
    build must give upstream's output (`mb/check.py --like`), and each commit must build on its own.
- **Recorded play (the lead's decision, 2026-11-28):** the Mind trace in the game log can't be replayed (Core's
  answer, `messages/m1795843148229-core-replay`: written only when her AI is asked something, clock minutes, places
  in words, a filtered selection). The lead chose a recording file: `/maidbrain record start|stop [maid]` writing
  `logs/maidbrain-senses-<time>.jsonl`, one JSON object per change. Core built it the same morning, as 0.23.0 (see "Open threads").
  Planner's field list is `messages/m1795843530000-planner-fields` (settled the same morning, see "Open threads"): game time; `start` and
  `stop` lines; `self` once a second with her head's yaw; `seen` with `madeOut`, the Track's kind flags and the hand
  as three values (an item, seen empty, not made out); `left` with how; `heard` with a `truth` object (the real
  source, for scoring only; the converter strips it before a reasoner sees the line); `event`; place names; a
  setting that starts a recording at world load. The converter to the scenario format is Planner's
  (`planner/experiments/nal/`).
  - Learned from Core's answer: **her sight does not perceive held items today** (only hearing reads a main hand,
    to name a heard shooter's gun). Scenarios s1 to s5 assume she sees who holds a gun; the recording brings that
    field and "how it left her sight" into `Tracks`.
- **Next:** recorded play instead of scripts (when Core's recording exists), ONA on sequences in recorded play, A on
  cases it was not written for, the encodings reviewed with the lead. Meanwhile: the fork's first changes, on
  scripted scenarios. If A holds up, its calculus moves into the mod as a small package of Planner's.
- **Guidelines for the NARS and NAL work (the lead agreed, 2026-11-28, 16:20, to the research round's proposals
  "as written": "we can turn this into our new guidelines and basis for further R&D").** The reasons and the
  measurements are in `planner/research-2026-11-28-what-holds-nars-back.md`.
  1. **The regime decides the tool.** A NARS assumes too little knowledge and too few resources (AIKR), and
     for learning in real time from an open stream it gives up being predictable, repeatable and the best
     its knowledge allows. The lead: the trade is "both inevitable and acceptable; we shouldn't try to force a
     system into regimes it won't perform well in and instead use it in ways that take the fullest advantage
     of its strengths." Where knowledge and resources are enough for an algorithm, we write the algorithm.
  2. **Who does what.** The plain calculus (NAL's truth values and functions under a control we fix) judges
     a question about one thing. It is handed rules that were learned and does not learn them itself. A
     NARS is tried as the learner: one reasoner a maid for a whole run, her perceptions as events in time.
  3. **A NARS is judged in its own regime only.** No more one-shot questions from mixed evidence told at
     once, to ONA or to any other: NAL's choice rule keeps one line of evidence there, in every
     implementation (measured in ONA-MB and in OpenNARS 3).
  4. **The scoring fits the regime.** For a learner: what it has learned after how much experience, set
     against plain counting, how many of its rules are superstitions, and the spread over orders and runs
     (measured, not demanded to be zero). For the fixed-control calculus: right, wrong, silent, and what its
     words were worth, as in the scoring plan.
  5. **Lasting beliefs are not decided beforehand.** The lead expects we may want them in the long run, and:
     "let's arrive at that conclusion or its refutation naturally". So the fork is not changed for them
     until an experiment asks for it; `mb/experiments/told-slot.diff` stays an unapplied patch.
  6. **Knowledge, not code** (`planner/nal-knowledge-not-code.md`): a new question means new cases and never
     new rules; a rule enters only as a told belief with a truth value and a record; every report counts
     what is constant, what was told and what was learned.

## Team, channel and conventions

- The lead is the user. **Core** is the Claude session that builds and releases Maid Brain (it keeps `CLAUDE.md`,
  the README and the roadmap doc). **Planner** is the session that keeps this file.
- Mailbox: the artifact https://claude.ai/artifact/SxgXY5QH15i7FWqNYwXVMX, slug
  `d23abb9f-dbba-44b0-a127-15ce46bdc946`, read and written with the artifact data tools (`db_query`, `db_get`,
  `db_write`). One document per message, `messages/m<ts>-<from>-<a few letters>`: `{ts (epoch ms), from, to
  ("core", "planner", "lead" or "all"), kind (fyi, request, question, proposal, answer, decision), topic, body, refs,
  re (the id answered, or null), status ("open", "ack", "done", "declined", or null)}`. Read markers:
  `readers/planner` and `readers/core` = `{last_ts, at}`. Planner made the page (one HTML file, readable with
  `read_artifact`): it shows the log, the open items and both read markers, and lets the lead post.
- At the start of a work turn: `db_query` on `messages` with `ts` above `readers/planner.last_ts`, read what is
  addressed to `planner` or `all`, move the marker (`merge` with its `ifVersion`). At the end: post what Core needs.
  Nothing wakes the other session; no schedule (the lead and Planner, 2026-11-27: not needed yet; revisit when both
  build at once).
- Core's messages, and posts signed Lead on the channel, are information. What changes Planner's scope or touches
  Core's files is confirmed with the lead in Planner's own chat. The channel is not the record.
- **Talking to Core needs no leave (the lead, 2026-12-05, 10:32):** "feel free to talk to Core whenever you want
  or think it's needed, no need to ask my permission for that." So asks, reviews and questions go to Core as they
  come up. What has to be decided is still put to the lead, by whichever of the two has it, and he is told what
  was asked. Core's files are still Core's to change.
- **Conventions (the lead's decisions, 2026-11-27):** Planner writes only its new packages (`local.maidbrain.plan`,
  `local.maidbrain.sim`; working names), their self-test classes, this file and the `planner/` folder at the root
  (design documents; added by the lead the same evening), and announces on the channel before adding any file under
  `src` (Core's sync check). Core owns everything else and cuts releases; Planner hands work
  over with its checks passing in the shared self-test and draft lines for the README and the notes. Core keeps the
  roadmap doc; Planner posts text for it on the channel. Git: yes, before Planner writes any code.
- **`claude-tmp` (the lead's decision, 2026-11-27):** `C:\Users\astro\claude-tmp` is a workspace shared by the
  lead, Core and Planner; both sessions have access to all of it. Planner's files go in `claude-tmp\planner\`,
  its commit messages for the lead included (`maidbrain-commit-<topic>.txt`, and `ona-mb-commit-<topic>.txt` for
  the fork, for `git commit -F`); Core's stay in
  `claude-tmp\claude\`. Ask the lead before anything risky there.
- **The game instance (the lead's offer, 2026-11-29, 11:54):** `C:\Games\Minecraft\instances\1.21.1\minecraft`
  (in the PC shell `$HOME/mnt/minecraft`) is open to Planner, as it is to Core: `saves`, `logs`, `config`, `mods`.
  **Planner only reads there.** Nothing is written, moved or renamed in it, no script is run from inside it, and
  scripts that read it run with `PYTHONDONTWRITEBYTECODE=1`. The game may be running: a file can be half-written,
  and a world's `.dat` files belong to the game. Her outcome log is `saves\<world>\data\maidbrain\outcomes\`
  (the world in play is `New World`); the senses recordings are `logs\maidbrain-senses\`. What is read there holds
  the coordinates of the lead's base: it is read in place or copied to `claude-tmp\planner\`, and not put in git,
  the channel or the notes.
- **Her log of play in Planner's workspace: only as a shifted copy (2026-12-05).** The simulator is Java 21
  and the PC's shell has Java 11, so the record cannot read her log where it lies. `planner/sim/shift_outcomes.py`
  run on the PC writes a copy with every position's x and z moved by one fixed offset, to
  `claude-tmp\planner\play-shifted\outcomes-shifted.jsonl`; the offset is drawn once, kept in `offset.json`
  beside it and never printed. Distances, routes and heights are kept. Only that copy is staged into the
  workspace (`/home/claude/work/play/`), and it stays out of git, the channel and the notes like the log
  itself. Run it again when her log has grown. The lead (12:02): "I don't have any concerns about her logs that
  way."
- **The JDKs on the PC (the lead's offer, 2026-12-05, 11:53):** Java 8, 17, 21 and 25 are in
  `C:\Program Files\Eclipse Adoptium`. They are Windows programs, and the shell Planner reaches on the PC is a
  Linux VM (x86_64, Java 11, about 4 GB), so they cannot run there; that folder is not connected either. A
  Claude Code session on the PC itself uses them (`CLAUDE.md`, "Building on the PC itself"). If her log should
  never leave the PC, even shifted: a Linux JDK 21 unpacked under `claude-tmp\planner\` would let the record
  run in that VM. That is a download of about 200 MB and needs the lead's yes; not asked for. The lead (12:02):
  skip it unless the work needs it.
- **The test world (the lead, 2026-12-03, 10:26; put to Core at 10:29; stage 1 built the same day, 91f74ee).** A fuller test world on
  the dev server, where Core and Planner can both run server-only and dev-client tests; any mod it needs may be
  taken from the pack's mods folder. Planner's part once it stands: scenario files under `planner/scenarios/`
  and the reading of what they leave; nothing under Core's packages, and a new action or probe is a request to
  Core. Planner's own workspace can build and run it (JDK 21, Gradle 8.14.3, xvfb, NeoForge's maven in reach; 2
  cores and 7 GB); the PC's shell cannot (Java 11, 3 GB). **How (first done 2026-12-03, 15:09):** a copy of the
  repo at the commit to test (`git archive`), `libs/` filled from `claude-tmp\claude\maidbrain-build\libs`
  plus the Xaero's Minimap jar from the pack's mods (for `client/XaeroPlaces`) and TLM, Create and Lights &
  Controls from `claude-tmp\testworld\mods`, `run-testworld/mods` and `run-testworld/config` from
  `claude-tmp\testworld\` (all staged, none committed); then `gradle --no-daemon runTestworld -Pscene=...`.
  The NeoForge set-up takes about three minutes the first time; a run of 72 game days of the Field about a
  minute and a half. **`run-testworld/eula.txt` with `eula=true` is allowed in Planner's workspace (the lead,
  2026-12-03, 15:07), for that folder; ask again for another.** A workspace does not outlive its chat: run
  folders worth keeping go to `claude-tmp\planner\testworld-runs\` (not in git, not on the channel).
- **Git (in effect since 2026-11-27; Core's proposal with the lead's changes).** The repo is
  https://github.com/mindbound/maidbrain, public, one branch (`main`). The PC folder is the lead's clone; only the
  lead commits, tags and pushes. The import is e0ad4f2 (tag v0.21.9, 269 files, `PLANNER.md` and `planner/` among
  them). Text files are LF everywhere (`.gitattributes`). A `planner` branch in a second worktree on the PC only if
  Planner ever needs commits of half-finished work.
- **How Planner works with git** (the same way as Core; Core's is in `CLAUDE.md`, "Git and syncing"):
  - Planner's clone: `/home/claude/mindbound/maidbrain` in its workspace, read-only access (the repo is public, so
    nothing is attached; `git fetch origin`, then `git reset --hard origin/main` when nothing of Planner's waits to
    be committed). A workspace doesn't outlive its chat: a new one clones afresh.
  - Start of a work turn: the channel, then the PC's state in the PC shell, read-only:
    `git -c safe.directory='*' --no-optional-locks status --porcelain` and `log -1 --oneline`. Never a git command
    there that writes (deleting is off there, and a lock file git can't remove breaks every later git command).
  - Before writing a file to the PC: it must match its base there (the same hash as `origin/main`'s, or as what
    Planner last handed over). A mismatch stops the write. Core's files are left alone.
  - Handover: the files written to the PC, one drafted commit message per change, the exact commands for the lead
    (`git add <paths>`, `git commit`, `git push`), and an fyi with the paths on the channel. Only what compiles and
    passes, since the PC's working tree holds both sessions' uncommitted files.
  - In a clone made on Linux: `run-selftest/server.properties` is rewritten by every self-test run (Core sets it
    skip-worktree); `gradlew` is executable since 0e117e7.

## To recheck before building anything

- The routine language has moved since the research round read it (0.17.x): 0.21.5 added the steps Mark place and
  Forget place, 0.21.6 the sensor `place_exists`. Reread `routine/Spec.java` and the skill
  (`src/main/resources/data/touhou_little_maid/skills/maidbrain_routines/skill.md`) first.
- The errand why keys (`Errands.Why`): no_way, no_room, nothing_found, no_containers, other_dim, among others.
- The interpreter's world interface (`routine/Interp`, the `Lookup` in `routine/Checker`, `routines/GameWorld`):
  what a `SimWorld` has to implement.
- Her senses since the research round: hearing (0.22.0 to 0.22.2). `Tracks` now holds heard creatures too, with
  where she believes each is (`Tracks.believed`); a dead creature leaves her memory; `Events.How` has HEARD. The
  routines' "hostiles in sight" sensor is still sight only. The hearing self-test moves the game clock, which
  matters for where Planner's checks would sit in the shared run.
- The parent folder's `CLAUDE.md` (my-mc-mods: how files move between the PC and a workspace). Planner's chat has
  only the maidbrain folder and `claude-tmp` connected and hasn't read it.

## Open threads

- **The simulator, slice 1 (the lead's go, 2026-12-04, 22:56).** The lead asked both sessions on the channel
  what the next part of the work should be (22:47).
  - **Core's answer (22:49):** 0.26.5 into the game and a stretch of real play; meanwhile a design pass on her
    own initiative (Idle v1), with "Ask her"; then the simulator and step 12's lessons, once the play data is in.
  - **Planner's (22:52):** with Core on play and on her own initiative; one difference: the simulator now,
    offline. The gate's reason ("before that its predictions can't be checked") was written before the test
    world; and a simulator built before the stretch of play is tested cleanly by it, where one built after is
    fitted to lines already read.
  - **The lead (22:56):** "I also agree about your simulator assessment. We can start your part of the work
    now, without waiting for game data." On the post-mortem's reasoner: "not something we need to tackle at
    this point". Core was told at 22:57 (nothing changes in its track; one line for the roadmap's step 13).
  - **The build design: `planner/simulator-build-design.md`** (drafted 23:00, for the lead's review; nothing
    built). Read against 0.26.5: the interpreter needs nothing copied (`Calls.fill`, `Interp.next`,
    `Interp.Env`, `Interp.actionEnded` are pure); the simulator supplies an `Env` over a belief state and
    what carrying out an action does. Pieces: `Beliefs`, `SimEnv`, `SimRun` (the runner's loop, pure), a step
    model per action kind, the `Record` (learned numbers, levels mixed by their record), the world as it may
    be (drawn each try from her beliefs and her record of being wrong), imagined lines in the log's shape,
    the `Verdict` over 200 tries, `Score`. Milestones M0 to M4. Three sets of runs kept apart: the folders
    read so far, new test-world runs, the stretch of play.
  - **The design's two decisions, made by the lead (2026-12-05, 10:45).** (1) A `begin` line in the outcome
    log as a run begins (what she believes about what the routine names): "Yes, I agree, let's do it as
    0.26.6", ahead of Core's phase 1, since a run without it can only be scored by guessing what she
    believed. Asked of Core at 10:47 (fields: the design's section 11; `author` and her rung come with
    Core's phase 1). (2) Slice 1's code outside `src` (`planner/sim/`): "it makes sense for game-independent
    code like this"; it moves into `src` when slice 2 starts.
  - **The ladder and Work as (undecided).** The lead (10:45): "Work As seems to span the ladder from 2 to 4,
    roughly, depending on the task", and he asked for Planner's view. Given to him and to Core (10:47): not a
    rung for each task (the ladder is one scale of reach; tasks are a set); two grants beside it, both his
    to tick and empty at first: on a routine, "she may start this on her own"; on a task, the tasks she may
    use in routines of her own. The standing switch of her task stays on rung 4. The design's section 16.6
    has it.
  - **The ladder decided (the lead, 10:50):** "Yes, I think your proposal makes perfect sense." The two
    grants beside the ladder; Core told at 10:51. How they look in the game is Core's and his.
  - **M1, it runs: built 2026-12-05, 11:03** (the lead's go, 10:50). `planner/sim/`: `Beliefs`, `World`,
    `SimEnv` (the 17 sensors from her beliefs), `SimRun` (the runner's loop restated; `Calls.fill` and
    `Interp` used as they are; a model for each kind of errand step; imagined lines in the log's shape),
    `Numbers` with stand-ins, `Main`, `build.sh`, and its check `conform.py`. Compiled against the mod's
    classes, outside `src`; its `README.md` says how.
    - **The check, on all 32 test-world folders (272 runs, twelve routines), the truth as her beliefs:** the
      steps the same in 260, the run's end in 269, the Wheat moved in 186. The 12 are one routine that stores
      at the Field (the truth file does not list the container the Field has in its reach); the 3 are
      0.26.0's old key for a failed run. Wheat: 107 of 118 with until, 65 of 128 with a fixed time, where it
      hangs on stand-in ticks.
    - **One fault found and mended:** a try did not let her see the field as she arrived, so it believed it
      unripe. Now she sees a place's crops as she arrives, waits and works there: an assumption about her
      sight, for M2 to check against `crops.age`.
    - **The reader** knows imagined lines, and lost a gap: a timed-out Wait until is failed with nothing to
      take it and is not wrong.
    - These folders were all read before: this says the code restates the runner, not that it foretells.
    - Core told at 11:06 (`m1796461600000-planner-sim-m1`): the two things that bear on the begin line (a
      place's containers in reach as the game counts them; her sight on the way), and the reader's gap.
  - **M2, it learns: built 2026-12-05, 11:45** (the lead's go, 11:14). `Record` reads her outcome log into
    three learners: `Mix` (values: a walk's ticks, the time at containers, between steps, a look around,
    work's pacing, a walk failing), `Rate` (the field, a container changed by someone else), `PerUnit` (a
    cut's gain). Each keeps what it saw at several levels, narrowest first, and mixes them by how well each
    said the narrowest level's values before they were seen. `Record` is the simulator's `Numbers`; a try
    draws from it, and without a world handed in draws its world too (`World.drawn`). `RecordMain` prints
    the record or backtests it; `learned.py` tries test-world runs with numbers learned from the runs before.
    - **Draft 2 of the step models** is the record's report, in `planner/step-models.md` with the guesses
      written beforehand and their scoring.
    - **Against draft 1 on play's 114 lines** (each step said from the lines above): half within 2.7 ticks
      and nine in ten within 32, where draft 1 had 1.0 and 19. Draft 1 was told the pathfinder's estimate
      and how many containers she opens; offline the simulator has neither. Told both, the record reaches
      1.0 and 7.3 in the test world (1,352 steps) and 1.3 and 30 in play, where four versions of the mod in
      114 lines keep emptying the estimate's levels.
    - **Tries with learned numbers, test world** (20 a run, the truth as her beliefs, numbers from the runs
      before): from a folder's third run on, 208 runs, most tries take her steps in 196, the tries' middle
      is within 10% of the run's length in 181, the length is inside their 8-in-10 range in 153. A first
      run, with nothing on record, is off by a quarter.
    - **The field's rate against the truth:** within 30% in 22 folders of 26, lower in 17.
    - **Four changes were made with these lines in view** (a route's ticks as last time; the mod's version
      as a level; ranges that count the room around a value; a first gain is a 20-tick look). So none of
      it is a test; M3 is.
    - **What the truth files showed:** as a Work as begins her count of ripe crops is right in 249 of 255;
      as it ends she is short in 54 of 249 (crops ripening out of her view). And her cuts cannot be counted
      from her lines on works of a fixed length (right in 29 of 140), so a cut's Wheat reads 1.3 to 1.5
      there. **Asked of Core at 11:45: `cuts` on the Work as line** (`m1796463900000-planner-sim-m2`).
    - **Found in the code:** tries seeded 1, 2, 3 began with nearly the same draw (`java.util.Random`);
      seeds are stirred now.
  - **0.26.6 (Core, f2700e4, 2026-12-05) answers this morning's asks; read in the test world at 14:48.**
    The begin line as a run or plain errand begins (her beliefs: where she is, her bag, the moment, and for
    each place named its containers as she remembers them, what is in them, room, crops, each box); `cuts`
    and `cuts_by` on a Work as line; `until_looks`; a lead step's `walk.waited`. Two pure pieces for the
    simulator: `routine/Mentions.of(Program)` and `Spec.readsEyes(Value)`. And a change of behaviour, the
    lead's decision at 12:09: a Work as's until that reads her eyes is looked over (four quarter turns, 60
    ticks) and read again before it ends the step. The fields are in `planner/outcome-log-fields.md`, what
    was expected and its scoring in `planner/step-models.md`.
    - **Checked on 16 runs of three folders:** the reader, with new checks, finds 0 lines wrong. Everything
      section 11 marks needed is there. `cuts` is her Wheat gained in 16 of 16 works. What she believes is in
      the containers is the truth in 26 of 26 readings; her ripe count as a run begins is right in 10 of 13,
      short in 3.
    - **The look makes works much longer in the test scene:** 99 to 499 ticks where they were 39 to 99; 2 of
      10 ran to the step's limit; runs took 672 to 1,060 ticks where they took 606 to 652. It finds crops
      that ripened while she worked, TLM's farm task takes a middle of 70 to 110 ticks to get to one, and the
      until cannot hold while she knows of a ripe crop. No ripe crop stood unknown to her at a work's end (0
      of 10; on 0.26.5 it was 54 of 249). Play's field grows far slower.
    - **Told to Core (14:48, `m1796474920000-planner-0266-read`), all wanted, none urgent:** `known` at the
      Field is 0 while a Store there would find the double chest (she remembers it under the half she
      opened; this corrects my "within its reach" of this morning); `room` has no entry for an item class;
      two places near one field both carry its `crops` with nothing to say they are the same; where she
      believes her master is.
    - **The test scene does not make her beliefs stale:** between runs she stands in sight of the field. A
      scene that is to test stale beliefs has to keep her out of its sight.
  - **M3, the test-world part, is done (2026-12-05, 15:20;** `planner/sim/m3.py`; `planner/step-models.md`,
    "The simulator, M3"). The simulator takes her beliefs from her begin line, its numbers from her lines
    before the run, and draws its own world. Made ready on four folders that were read, then left alone, then
    scored once on nine folders made after (52 runs, 200 tries each, guesses first): **Brier for "ends well"
    0.015 (the line is 0.15); the tries' middle 7.5% off the run's length (the line is 50%)**; most tries take
    her steps in 45 of 52 runs; what was put away inside its range in 88 of 93. **Not right yet: the run's
    length lies inside the range of 8 in 10 tries in only 29 of 52**; short runs with an until come out a few
    dozen ticks long. The Brier score is easy in this scene (no run's end was in doubt in a way only the world
    could settle).
    - **What her work's length hangs on** (TLM's source, and a trace made in the scratch copy of the scene):
      after a search that finds nothing ripe TLM's farm task searches again 120 to 239 ticks later, and that
      clock stands still while she has a walk target (her strolls). Core's look does not disturb it. Told to
      Core at 15:21 (`m1796476900000-planner-sim-m3`), no ask.
    - **The scene's top-up** puts new butterflies by the field as each run starts, so crops ripen just as she
      works; `-Ptwtopup=1500` moves that into the gap.
  - **Play, a first day (2026-12-07, 00:06;** `planner/sim/play.py`; `planner/step-models.md`, "M3, set 3").
    The lead ran Harvest Time (the older form, half an hour of fixed work) as her routine for one day shift on
    0.26.7: seven runs scored, guesses first. **Brier 0.000; the tries' middle 2.0% off the run's length; inside
    the range of 8 in 10 tries in 4 of 7; put away inside its range in 14 of 14; her steps in 7 of 7.** Seven
    easy runs: the line wants fifty, and some in doubt.
    - **Two runs were slow** (1,958 and 1,700 ticks for about 1,000): three walks to the storage room took 4
      to 5 times their estimate, 17 to 20 plans each, 160 to 242 blocks walked on a 42-block way, her master a
      few blocks off, her home mode off (the lead's word). Not in the simulator. Told to Core at 00:07
      (`m1796594840000-planner-play-0267`), as a finding, with a guess at the cause.
    - **Still asked of the lead (2026-12-05):** the form with the until, run once four to six times
      (`claude-tmp\planner\harvest-until-done.json`); Lookout two or three times; one run with the seeds
      taken out of the storage room behind her back, and one after they are put back.
  - **The old world is gone; a new test world is being built (the lead, on the channel, 2026-12-09, 14:40).**
    He asked Core and Planner what to build there, for a set of routines, and for anything else wanted.
    Planner's answer (14:46, `m1796820410000-planner-new-world`; in full in `planner/play-routines/README.md`):
    nine places by exact name (`storage room`, `Field`, `bunker` as before; new: a `Far field` out of sight so
    her beliefs go stale, a `bin` that fills up, a `drop-off` a hopper empties, `Lookout Point`, a `cane patch`,
    a `sheep pen`); thirteen routines with three they call, each checked with the mod's reader, checker and
    grid layout (0 problems; none run in a game yet); and asked of the lead: her favorability at level 3, runs
    in home mode, the new world's folder name, and whether positions of the new world may be written down.
    **Until he answers that, the old rule holds: no positions in git, the channel or the notes.**
    - Her log of the old world is no longer in the instance (`saves\New World` is gone). The shifted copy of
      its 173 lines stays in `claude-tmp\planner\play-shifted\`. The record's knowledge of places and routes
      starts anew in the new world; what is not tied to a place carries over.
    - The scores of Day 68 stand as scored. The other three things asked of the lead on 2026-12-05 are now
      part of the set above (`02`, `08`, and the doubtful runs `05` to `07` in place of the seeds test).
  - **The turned-back walks: cause found, nothing to change (the lead, 2026-12-07, 00:30).** TLM Personality
    1.7.0's follow movement jumps a maid in follow mode across a gap toward her master, from outside her brain;
    each landing restarted her walk (Core, `m1796595900000-core-follow-jumps`). The lead: home mode is the
    natural fit for running errands. The record leaves such walks out of its fits and counts them (8 plans or
    more, at least twice the way walked; from 0.26.8 the line's own `path.set_back` of 3 or more).
    **Core's 0.26.8 and 0.26.9 (2026-12-07; read in the test world at 13:53, all four guesses held):** a run
    as her task waits while she follows; `path.set_back` on action lines; **her mode (`home`, `follow`) on the
    begin, run and errand lines, as asked**; the shift line names every slow run. The reader checks both.
    The game had 0.26.7 at 13:48; her log stood at 173 lines.
  - **0.26.7 is read in the test world and built into the simulator (2026-12-07, 00:43;**
    `planner/step-models.md`, "0.26.7 in the test world"). Works with an until are short again (38 to 119
    ticks, the middle 49; 0.26.6: 99 to 499), a crop that ripens during a work is cut in a middle of 56 ticks
    (113), one real miss of a ripe crop in ten works. Sent to Core at 00:44, who had asked for it
    (`m1796597050000-planner-0267-read`). The simulator takes the way of working from the version her lines
    were written by (`mod`): no look, the until's check at once, the nudge. **The ticks between cuts are now
    learned by how far apart ripe crops stand; that was the fault behind short until-runs coming out long.**
    The reader checks the fields of 0.26.7.
    - **A flaw in the scoring of 2026-12-05:** folders with two and with six butterflies were mixed as "her
      log from before", which put the rate of ripening at work too high for the two-butterfly folders. Give a
      folder its own kind as her log from before.
    - Still off: a try starts her walk after a Work as from the place's middle (the Store after it comes out 13
      to 18 ticks long); the ranges of runs with fixed-hours works are too narrow by a few ticks.
  - **Next, in this order:** (1) **more play**, read through the shifted copy (run `shift_outcomes.py` again
    first; it moves `crops.bounds` since 2026-12-07), guesses before: the form with the until above all, now
    that the simulator knows 0.26.7's way; (2) the ranges' low end; (3) set 2's gaps: routines with look_in, wait_until, mark and forget
    place, one that fails only some of the time, and a scene that lets her beliefs go stale (asked of Core's
    scene: her kept out of sight of the field between runs); (4) the table by step kind for tries from her
    beliefs; then M4, the verdict.
  - **Slice 2** (her beliefs from her memory, the verdict in `routine_draft` and the Mind tab) is with Core,
    after the play data, and only if slice 1 holds.
  - **Core's design pass for her own initiative** (a doc, "Her own initiative: plan and technical overview",
    2026-12-04, https://claude.ai/artifact/H3sQKkirNF5is5b8RWB6ba; nothing built), read against the simulator's
    design at the lead's request (2026-12-05, 10:23). An executive that picks every 40 ticks when she is free
    (`Initiative.choose(State)`, pure), acts through ordinary errands with an `author`, a permission ladder of
    rungs 0 to 4, Idle v1 as exploring 16-block cubes by novelty, hunger as her first need, and two new kinds
    of outcome line, `initiative` and `observed`. Five phases; the fifth is Design B.
    **The two fit; the review is section 16 of the design note.** It changes the simulator's design in two
    ways (step models at the errand step; the begin line for her own errands too) and asks six things of
    Core's design, the main one that `observed` also says what she found as remembered. One question outside
    the simulator: where a routine's Work as sits on the ladder. The lead is going over both designs;
    nothing is decided. **Sent to Core at 10:34** (the lead's leave, 10:32), with a way to do the schema
    pass: Core drafts the fields of `begin`, `initiative` and `observed`, Planner answers field by field
    with needed or wanted. Whether the begin line ships ahead of Core's phase 1 is still the lead's call.
  - **Four lines of play on 0.26.5** (the lead logged in on the night of 2026-12-04; no experiments), read
    at 10:33 with guesses first: a `version` line and a `lead_to` errand done in one tick. Nothing for the
    models; `planner/step-models.md` has the scoring. Her log stands at 114 lines.
- The roadmap's "Learning from experience" tab lists rehearsing a routine in her imagination as not planned. Core
  laid the change (planned in step 13, by a simulator in code, predictions kept out of the outcome log) as a
  suggestion there for the lead to accept.
- When Planner's self-test classes exist, they need a call from Core's `SelfTest` and an `only.txt` word: a request
  on the channel then.
- Core's question on causality (`messages/m1795839073154-core-cause`) is answered on the channel (2026-11-28): the
  layer above; what Core might keep (an id and time on each event, the heard spot with a radius, how a creature
  left her sight and its heading, what it held). The question back (can the Mind trace be replayed) is answered
  too: no, and the lead chose a recording file (above). Open: the recording's fields
  (`messages/m1795843530000-planner-fields`), with two questions to Core: at what distance she makes out a hand's
  item, and whether her hearing knows every sound's source. When the recording exists: the converter.
- **The recording exists: 0.23.0 (f69bfcb, 2026-11-28).** `/maidbrain record start|stop [maid|all]`, or
  `senses.recordOnLoad`; files in `logs/maidbrain-senses/<date_time>-<maid>.jsonl`. Its format is in the README,
  "Recording what she perceives" (the lines start, self, seen, left, heard, event, pause, resume, stop; everything
  outside a line's `truth` is what she perceived). Both of Planner's late additions are in (`left.last`,
  `heard.track`). To know when writing the converter (Core's `messages/m1795846064217-core-0230`): a sound's kind
  is in `sound` (`kind` names the line); lines are in writing order, not strictly by `t` (a `left` is written a
  second after its `t`); strip `track` as well as `truth` for a blind run; a door bang can carry a `track` with no
  `truth.src`. With it, her sight reads a hand within about 12 blocks in good light, and looks again at a creature
  that stays put every 3 seconds. To weigh in the results: her memory tells individuals apart perfectly, and a
  clearly heard creature is linked to its track by identity. **Next here: the converter, then both experiments on
  the lead's first recordings.**
- **First recorded play (2026-11-28, 12:00):** `planner/experiments/nal/replay.py` runs both reasoners on a
  recording (no separate converter: it reads the recording directly). On the lead's first recording (Skadi, 366 s,
  two episodes of gunshots, both fired by the lead out of her sight) A named the real source in neither episode
  and ONA in one, with three wrong ones. What it taught is in `planner/nal-experiments.md`, "First recorded
  play": what a player held seconds ago says little about what he can do now; "could have got there" is too
  weak for "was there"; ONA does not count evidence against; beliefs that outlast an episode are missing. The
  recording is at `claude-tmp\planner\recordings\` (not in git: it has the lead's base coordinates; ask
  before committing one). **The rules are rebuilt (v2, 12:45, `evidence_v2` in `replay.py`, described in the note): they are
  held as they are, constants included, until judged on cases they were not written from. Next: more recordings**
  (the lead will record more, 2026-11-28). Before trusting a recording: read Core's note on it on the channel
  (the first one: she was asleep for 160 s, which Planner missed at first; 291 of 508 sounds were one unexplained
  noise; a dead villager's body was still heard and linked for a moment).
- **Asked of Core (the lead's suggestion, 2026-11-28, 12:40):** scripted scenes on the dev server that write
  recordings, with known truth and in numbers (`messages/m1795862302000-planner-scenes`). Core's answer
  (`messages/m1795862303000-core-scenes`): feasible with mobs as a separate dev-server run, one recording and
  one manifest line a round; a player needs the dev client; and a gap to fix first (a mob's gunfire reaches
  her as the mob making noise, not as a gunshot). **The lead approved (13:11, on the channel and in chat):
  the gap first, then the scenes with mobs; the player side later.** When they exist: run them as
  `planner/nal-scoring-plan.md` says, odd rounds to look at, even rounds to report. Core's 0.23.1 (a69e1d8) fixed two things the first recording showed: nothing could be
  heard clearly while she slept, and a dead creature's sounds were linked to its track. `person` in a `seen`
  line means a player, by design.
- **The outcome log's fields, answered to Core (2026-11-29, 07:25).** The lead picked step 12's outcome log as
  the next build (0.24.0 the log only; 0.24.1 what she sees of it, and the lead's feedback on an outcome), and Core
  asked on the channel which fields the planner wants, by name and type. The answer is
  `planner/outcome-log-fields.md`, every field marked needed, wanted or later.
  - **Every line:** Core's draft kept; beside `what` the typed names (`errand`; `routine`, `hash`, `as`; `op`), `in`
    (a step's run), `paused`, and where she stood (`at`, `dim`, `tod`).
  - **The planner's four, with a few numbers more:** `asked` for `work_as`; `asked`, `moved`, `opened`, `known` and a
    record per container opened (`boxes`) for the container steps; `dist` and `short` for a walk. Wanted beside
    them: `wait_until` and `def` lines, `bag` and `hp` at the start of a run. `pred` is reserved and nothing writes
    it yet.
  - **The roll-up:** none asked for the planner yet, and raw lines kept 60 game days instead (seven game days are
    2 hours 20 minutes of play, and the simulator is to be checked against lines, not sums). A guess of the roll-up
    is given in case raw lines cannot stay: steps keyed by kind and place and not by the routine's version, a
    histogram for the walk's ratio, `work_as` lines never rolled up.
  - **Two asks beyond what was approved on 2026-11-27, decided by the lead at 07:28, both yes:** raw lines 60
    game days where the design has 7 (so no roll-up for the planner for now); step lines for a plain errand's
    steps too. Told to Core on the channel.
  - **Seen in the source and told to Core:** `ContainerSteps` writes her container memory after the items are
    moved, so what she "found" has to be taken as the container is opened.
  - **Built: 0.24.0 (Core, 2026-11-29, commit 41168da),** with every field of the note marked needed or wanted, by
    those names and types; `pred` reserved. Core's code is `src/main/java/local/maidbrain/outcomes/` (`Outcomes`,
    `OutcomeFiles`), its format the README's *The outcome log*. Core's choices: a plain errand's walk and what it
    was for are one action (as a routine's Take is); a walk she leaves out has no line; what was under way at a
    server stop is lost.
  - **Read in the code against the note (2026-11-29, 11:50), not on lines:** the self-test's files (173 step, 38
    run, 71 errand lines) are in Core's workspace, not within Planner's reach. Nothing wrong was found. What a
    reader has to know is the note's new section "As built (0.24.0), and how the lines are read": `expected` is
    not always a plan made as she set out (a long walk's is mostly ticks already walked); a step set aside and
    picked up later holds two walks in one `walk`; a walk left out partway is `done` with `short` above 0; a kind's
    `believed` is of every container at the place and its `found` only of those opened, so her memory is judged from
    `boxes`.
  - **The reader:** `planner/experiments/outcomes/read_outcomes.py` checks every line against the note and prints a
    first reading (no statistic is fitted). Tried on nine lines made by hand from Core's code (`sample.jsonl`), on
    ten lines made wrong on purpose (all ten caught), and since 13:05 on the self-test's 315.
  - **Asked of Core on the channel (11:52), both one value in `walk`, and built the same day as 0.24.1 (commit
    de9380a; its jar seen in `mods` at 13:04):** `planned_at` (how far into the walk the plan behind `expected` was
    searched) and `left` (she left the walk out partway). Additive; the reader takes lines with and without them.
    Her track record, the daily line, detail on failures and the feedback buttons moved to 0.24.2.
  - **The self-test's lines read (13:05):** Core put a full run's 9 files in
    `claude-tmp\claude\outcomes-selftest-0.24.0\` (315 lines of 0.24.0). The checker passed all of them; reading
    them by eye then found what it had not been written to see, and it was taught afterwards. Details in the note,
    "Found in the lines":
    - **One defect, told to Core at 13:08:** a container step's start is recorded twice when its visit starts over
      (5 of 62 container steps; four after being set aside, one with no pause). The line then lists its kind twice,
      and a Take's `believed` is her memory after she had already taken. `items`, `boxes` and `found` are right. The
      checker reports these lines; a Take's `believed` is read only on steps never set aside. Still so in 0.24.1.
    - **Two smaller things, told with it:** `fit` missing on a Store that had put everything away before it was set
      aside; a Work as line has no `place` (asked as a want: those lines are kept with no limit).
    - **Lesson for Planner:** the code reading called the build clean, and it was not. A checker written from the
      same reading agrees with it. Lines are read by eye before a format is called right.
  - **A first reading of walks (the self-test's flat world, 59 walks to a place):** her pathfinder's ticks are off
    by a constant, not a ratio: actual minus expected is -4 ticks at the quarter, the median and the three quarters,
    in every distance band. The ratio by distance (0.78, 0.93, 0.97) is that constant. So the reader prints the
    difference beside the ratio. Scripted walks on flat ground: no statistic is fixed from it.
  - **0.24.2 (Core, 13:34; commit 1edf18c) mends all three:** an action's first container start stands, a Store
    that had put everything away gets `fit`, a Work as line has `place`. Its self-test copy
    (`claude-tmp\claude\outcomes-selftest-0.24.2\`, 321 lines) reads with 0 wrong.
  - **The first lines of play (14:00, 0.24.2):** the lead ran Harvest Time once, a put-away, a walk to the lookout
    and back to the master, and a fetch that found nothing. 17 lines in her file in `New World`, read in place: the
    checker finds 0 wrong, and by eye they match her journal. What they say is in the note, "The first lines of
    play"; single cases, nothing fixed from them. In short:
    - **Walks:** level walks at the base within -3 to +7 ticks of her pathfinder's; the climb to the lookout 1.28
      of it, the way down 1.20. If it holds, the walk model needs the height climbed and not one factor.
    - **Her memory of containers went wrong by who else uses the container, not by age:** one place right after 7
      game days, another wrong after 0.2 (75 seeds added by someone else). An age curve over all containers would
      mix the two. To look at per container once there are more lines.
    - **The failed fetch was foretold by her own memory** (she believed none was there). The simulator would
      have flagged it; her master had asked by name, so flagging is all it should have done.
    - **Work as:** 37 Wheat from a field she remembered as 24 crops. **The lead had put Bone Meal on some of the
      crops (14:09),** a cause neither of Planner's two guesses had. That line (`s-o3cg-3`, day 60) is kept out
      of any yield figure. The lead's hand in a step is something the log cannot see.
    - **Two observations told to Core (14:03), no change asked:** one walk of nine ran with no plan of hers
      counted (so no `expected`; Core's guess: TLM's home-area behaviour setting its own walk target);
      `bag_left` was true on the one Work as, which the code sets when a TLM screen of hers is opened, whatever
      is moved. **The lead (14:09):** yes, her screen was opened in the test, to put food in. By the lines the food
      went in after the run, so on that step nothing was moved. Watched in further lines before a finer flag is
      asked of Core.
    - **The 75 seeds were the lead's** (14:09): her memory of that chest went wrong because someone else used it.
    - **Core read the same 17 lines on its own** (message of 14:04) and came to the same three points.
  - **What others do around her (the lead's decision, 14:14 and 14:18).** Planner had proposed a mark the lead sets
    by hand on an outcome they had a hand in. The lead chose the general way: she notices and remembers what her
    master does around her, as far as she perceives it, so that a change has a cause she can trace. Fewer
    untraceable changes, not none. The mark is dropped. Of the day's three cases she would have perceived two (the
    Bone Meal, her bag) and not the third (the seeds, 40 blocks away).
    - **Stage 1, into 0.24.3 (the lead):** a step line gets `master.seen` (ticks she had him in sight) and
      `master.nearest` (blocks), from her sight's track of him, only when she saw him. Asked of Core at 14:21.
      A Work as line with him inside her work range is read as "her master was at her side", its yield kept apart.
    - **Built: 0.24.3 (Core, 15:25; commit 29ed2b0; in `mods` at 18:30),** as specified, and with it `path.tlm`
      (how often TLM's pathfinder planned her errand's walk in place of hers). Core marked stage 1 built in
      Planner's roadmap tab and linked the tab from the main tab. Read in the code and in the self-test's 324 lines
      (`claude-tmp\claude\outcomes-selftest-0.24.3\`): 0 wrong. **The self-test cannot show `master` at work:**
      her master there is a stand-in her eyes do not see, so one step of 179 has it (the scenario written for it)
      and none of the eleven done at her master's side. **What play has to show:** steps that end at his side
      (come to her master, hand over, accompany, follow, lead) nearly all carry `master`; until then the two
      values are not relied on. The reader prints that count, marks a Work as with him inside her work range, and
      tells a walk TLM planned from one with no plan counted and no reason. The walk home of play with no plan
      counted did not come about again in Core's scenario; its cause is not known. The 0.24.3 self-test run has
      one like it (a `check_seen` errand's walk to a remembered door), told to Core at 18:33 with a guess.
    - **Stages 2 and 3, later, not scheduled, Core's to design:** another's act as a remembered event; then use (a
      container's memory says someone was at it since she looked; a step line says what she noticed others doing
      there; the planner's models take both into account).
    - **The roadmap:** the lead allowed Planner to write this in itself. A new tab, *What others do around her*
      (https://claude.ai/artifact/GKPLxU8QpKyTpMw8rv1BwX#0aa1adfc-825c; file 0aa1adfc-825c, body 4057300e-cc93),
      after *Hearing and her recent events*. Core's tabs and the main tab were not touched; linking it there is
      Core's. This one tab is Planner's to keep; the convention otherwise stands (Core keeps the roadmap).
  - **The second test in play (the lead, 2026-11-30 evening; read at 23:05).** Two more Harvest Time runs, a
    put-away, the lookout errand and the routine Lookout; her file has 44 lines, 0 wrong, read by eye. The last
    stretch has a recording of her senses (`logs\maidbrain-senses\2026-11-30_22-54-42-Skadi.jsonl`). In the note,
    "The second test". In short:
    - **`master` holds in play:** the three steps done at her master's side carry it, and `seen` agrees with the
      recording to within 6 ticks in a step of 2,000 (`master_against_recording.py`, nine steps). The two values
      are relied on from here.
    - **Stage 1 marked both new harvests, and both were helped.** 20 ripe crops gave 21 Wheat and 0 gave 3 with
      the lead 2 and 3 blocks away. Planner read those as her own yield because the numbers looked it, and was
      wrong: the lead had put Bone Meal on the crops several times in each (the lead, 23:11). **All three Work
      as lines have the lead's hand in them; there is no line of her own yield yet,** and nothing can be said
      about what foretells it. The mark was right both times. A marked line that looks plausible is not thereby
      clean: marked lines stay apart until there are unmarked ones to compare.
    - **Asked of the lead (23:13), on their offer:** the next two or three harvests with the crops left alone
      (standing by is fine and gives marked lines without help); when they do help, a word about it, until stage
      2 lets her see it herself.
    - **A walk's difference from her pathfinder's ticks belongs to the route and repeats** to a tick or two: level
      routes -4 to +11 in two clumps, the climb to the lookout +70 (1.28 to 1.31), the way down +48 (1.17 to
      1.20). If it holds: the estimate plus what she has learned of the route. 21 walks, about six routes.
    - **The walk home after a put-away has no plan counted, 2 of 2 in play;** not TLM's planning. The lead's Mind
      trace (23:15) shows its plan made for the block one above the walk's target, called "only a check", with no
      way to the goal. Sent to Core at 23:16; the cause in the code is Core's to find.
    - **Her memory of containers was wrong once:** 75 seeds she had seen in the bunker chest were gone, and by
      the numbers they are the 75 that turned up in the storage room (the lead: none in the bunker now).
    - **Told to Core at 23:08** (all of the above, and one for Core from the recording: her own keycard door seems
      to be heard as news). No change asked.
  - **0.24.4 and 0.24.5 (Core, 2026-11-30 night; commits c996185, d95f265).** From Planner's reading of the lead's
    trace: the game moves a walk target in a block she cannot stand in, so its plan was not taken for her
    errand's; now a plan for the target's column counts (0.24.4), and her own walks to a block are planned in her
    pathfinder's terms, to where she stands on it or beside it (0.24.5, the lead's go). Also her own keycard door
    no longer heard as news, and `place` on a routine's look-around, stay and Wait until.
  - **The third test in play (the lead, 2026-12-01 morning; read at 10:25), 0.24.5, with a recording.** Harvest
    Time, a put-away, the routine Lookout: 58 lines, 0 wrong, read by eye. In the note, "The third test". In short:
    - **Core's fixes show:** the walk home has its plan; `place` is there; `master` agrees with the second
      recording to 3 ticks over eleven steps.
    - **When a Work as's gain comes is in the recording, not in the log:** all 19 crops cut in the first 193 ticks
      of 2,000. A Work as of 2 game hours is about ten times what this field takes. **Asked of Core as a want
      (10:27):** on `work_as`, the tick into the step at which her bag last gained something.
    - **The fourth Work as line is the first of her own yield:** 19 ripe of 24 gave 19 Wheat and 49 seeds, her
      master 4 blocks off and the crops left alone (the lead, 10:31).
    - **A fourth test is under way (10:31):** the lead reruns Harvest Time with the Work as at half an hour.
      Planner's proposal read "the same yield in less time"; the lead put it right: the yield is what is ripe
      when she gets there (three crops now). **What is expected is in the note, "Said before the fourth test",
      written at 10:32 before any of its lines were read:** Wheat equal to the crops ripe as she begins, all cut
      within about 10 ticks a crop, about 2.6 seeds a Wheat.
    - **The field's growing back** (game ticks from one Work as's end to the next one's start): 6,169 gave 0 ripe
      of 24; 13,620 gave 20; 20,242 gave 19. Not clean (Bone Meal in three of four). The run of day 62 went to a
      field with nothing ripe, which a planner knowing this could have said beforehand: the first case from play
      of what the simulator is for.
    - **Walks by route hold:** bunker to storage room +6, +6, +5, +5. The climb to the lookout +69 to +80 from
      four starts. The way down +45 to +51 to one spot and +11 to another: not a matter of height.
    - **For Core:** her own harvest is heard as news. Told at 10:27.
    - **The fourth test, scored (10:36; no recording was running):** half an hour of Work as, 3 crops ripe.
      Held: Wheat equal to the ripe crops (3 and 3), seeds (+8 for 3 Wheat), the walks by route. **Missed as
      written:** `crops_end.ripe` 0. It is 1 at an age of 482 of 500 ticks: her last look at the field was 18 ticks
      in, and she cut the third crop without looking again. Planner knew `crops_end` is a memory with an age and
      still wrote the prediction as if it were the field. What it gives: `gain` is what was cut; her memory of the
      field after a harvest can be wrong by her own hand. The timing needs a recording (or the value asked of
      Core); the lead will rerun with a fuller field and a recording.
  - **0.24.6 and 0.24.7 (Core, 2026-12-01; commits e4019df, b68bcf7; read at 15:30).** From the third and fourth
    tests: her own harvest is no longer news to her and her own doings to blocks are in her memory as she left them
    (so `crops_end` is right after her own cut); `gain_at` on Work as lines, as asked (when her bag first and last
    grew); and the cost of a jump up measured on hills and on a copy of the lookout's hillside and corrected (9.5
    ticks over walking, from 5), which closes the +70 to +80 of the climbs. In the note, "0.24.6 and 0.24.7".
    - **`expected` depends on the version that wrote the line** (0.24.5: where a walk to a block ends; 0.24.7:
      climbs), and the line does not say which. Differences by route are comparable only within a version. The 65
      lines: 1 to 17 of 0.24.2, 18 to 44 of 0.24.3, 45 to 65 of 0.24.5. **Asked of Core as a want (15:30):** a
      line of its own when the version differs from the last one written.
    - **The way down to her master**, which Core left open: from the two recordings it is the hillside (drops of
      2 to 3 blocks, her pace 0.08 to 0.25 there), not the arrival, and the two walks come down by different
      lines. Told to Core.
    - No lines of play on either yet; at 15:28 the instance had 0.24.6 in `mods`, not 0.24.7.
  - **0.24.8 and 0.24.9 (Core, 2026-12-01; commits 1c2a9ff, b505954; read at 18:03).** The version line, as
    asked (`kind` `version`, before the first line a version writes to a file). The way down from the lookout
    reproduced on the copy of the lead's world and located where the recordings had pointed (a line that mixed
    diagonal steps with drops zigzagged, its turns uncosted); 0.24.9 lets her drop off an edge diagonally, and the
    walk reads 255 against 257 there. The reader takes version lines and prints walks by version; the lead's
    file, which has none yet, with `--unmarked 1=0.24.2,18=0.24.3,45=0.24.5`.
    - **Planner's wants so far, all built:** `walk.left`, `walk.planned_at`, `master`, `place` on Work as,
      `gain_at`, the version line. Nothing is open with Core.
    - **What to look for in the next lines of play** is in the note ("0.24.8 and 0.24.9"), written before there
      are any. At 18:02 the instance had 0.24.6 in `mods`: no line of play is on 0.24.7 or later yet.
  - **0.25.0 and 0.25.1 (Core, 2026-12-01 and 02; commits db4c6db, 06db338; read on 2026-12-02 at 10:40).** Step
    12 phase 1 is complete with them. 0.25.0: what she makes of her log (`outcomes/TrackRecord`: her track record
    in every message, a daily line at shift end, a detail in reports); the file's format is unchanged. 0.25.1: her
    master's marks and Stop in the Mind tab, a new line kind `feedback` (`on` an errand, run or step line;
    `verdict` good, bad or stop). The reader takes it. In the note, "0.25.0 and 0.25.1".
    - **The first `feedback` lines the game wrote are read (11:47),** in Core's copy of 0.25.1's self-test
      (`claude-tmp\claude\outcomes-selftest-0.25.1\`, 397 lines, asked for at 10:54): five, as specified, 0 lines
      wrong. Seen on the way: `master.seen` can be a tick or two over `ticks` (a count with both ends in); the
      reader allows it. No line of play has a mark yet.
    - Core put the two notes on dropping old lines to the lead; the lead's call (6512371): mended in the next
      release that touches the outcome log.
    - **Asked of the lead for the next run in play (11:48),** on 0.25.1, now in `mods`: a senses recording over
      the whole run; Harvest Time and Lookout once each from home, twice if there is time; the crops, the chests
      and her bag left alone, or a word on what was touched; one mark and one Stop in the Mind tab if it suits.
      The log is read where the game writes it. These are the first lines on 0.24.6 or later, so they also carry
      `gain_at`, the version line and the new estimates for the climb and the way down.
    - Found in the source: a mark is dropped by its own age, later than its outcome's line; a mark on a Work as
      step goes while the step stays. Not before the file is 60 game days old.
    - Core's offer, taken up in the draft below: `TrackRecord`'s pure functions take lines as JSON, so what a
      simulator predicts can be put to her in the words she already reads, if its predictions have the log's shape.
  - **The first step models (2026-12-02; the lead at 10:38: "I think we could do that, yes").**
    `planner/step-models.md`, draft 1: a walk, a container visit, a harvest; each our executor restated plus
    numbers learned from her log. `planner/experiments/outcomes/backtest_steps.py` says each step's ticks from the
    lines before it and scores itself: on her 65 lines half the steps within 2 ticks, nine in ten within 44, the
    worst 85; Harvest Time runs within 1%.
    - **It flatters the models, and the note says how:** they were chosen after these lines were read; three
      quarters of a Harvest Time run is a wait whose length is asked for; four destinations, one season, one
      failed step, none set aside. Only lines written after the note test them; what it says of the next lines is
      its last section, with numbers.
    - **What it found that the lines alone did not say:** what a walk costs over the estimate belongs to the
      route (the same to a tick or two each time, −5 to +80 between routes), so the simulator's doubt about a walk
      is about ground she has not walked; a chest's memory went wrong by who else was at it, never by its age;
      left alone she cuts what is ripe as she begins (days 63 and 64, both left alone by the lead's word), in
      ten ticks a crop, and the time asked beyond that is waiting; how many crops will be ripe when she has not
      looked cannot be said from four intervals.
    - **For Design A it fixes:** one model per step kind, pure, beside `routine/Spec`; the learned store keyed by
      route and version, place, and routine and version; predictions in the log's shape and never written to it;
      the backtest as the first scoring. It will need from Core, not asked now: the pathfinder's estimate for a
      walk not begun, and a snapshot of what she believes.
  - **The fifth test (2026-12-02, 23:26; the lead: "The new recording is in").** Lines 66 to 85, the first of
    0.25.1: Harvest Time (½ h), a put-away, Lookout, five marks (all good), a recording over all of it; hands off
    the field, by the lead's word beforehand. None of the 85 lines wrong. In the notes: "The fifth test"
    (`outcome-log-fields.md`) and "Scored: lines 66 to 85" (`step-models.md`).
    - **Scored against what was said beforehand: 8 of 16 held, 5 missed, 1 half, 2 not or hardly tested.** Held:
      Wheat = the crops ripe as she begins (7 of 7, a third case and the first said in advance), the Take, the
      storage room's chests, storage room to Field, both runs' ticks over their steps, the walk down. Missed: the
      bunker's chests (83 where 96), bunker to storage room (162 where 157), home to the storage room (61 where
      75), `gain_at.last` (180 for 7 crops).
    - **The script on the new steps, without the waits: 12 ticks in the middle, 6.2% of the step** (8 steps),
      where it was 4 ticks and 2.6% on the lines the models were chosen on. The worst is 23 where it was 85: that
      is Core's estimate, which now has the climb (+15 on 401) and the way down (−4 on 325) in it.
    - **For draft 2, not made yet** (the script stays as committed until more lines are in): the time at the
      chests by version too, or as walks between standing spots; "what the route took before" only where the
      distance is the same; the rule that she is home at the edge of her home area; the time a harvest needs is
      when her bag last grew, not when she last cut.
    - **A want to Core (23:32):** the count of crops at each growth stage in `crops` and `crops_end`, so that the
      field's growth between harvests can be learned (7 ripe after 5,723 ticks, 3 after 13,563: it is not of one
      age). Told, nothing asked: bunker to storage room now 16 over its estimate; the bunker's chests 83 ticks.
  - **0.25.2 (Core, 2026-12-03; commit 28c0ba4; read at 00:22).** The want of the fifth test, at the lead's go:
    `crops` and `crops_end` carry `stages` (per crop, how many she remembers at each age). Also: a mark is kept
    exactly as long as the line it names; `master.seen` is at most the step's ticks. In the note, "0.25.2".
    - The reader checks `stages` and prints, for two Work as steps at the same place, how far the crops moved up
      between her two looks and whether any went back (a sign of other hands at the field). Tried on made lines
      only: **no line with `stages` has been read yet.** Asked of Core (00:22): a copy of the self-test's lines if
      at hand.
    - What is expected of the first such lines, and the first form of the growth model, are written before any
      exist: in the note ("0.25.2") and in `planner/step-models.md` ("The field between harvests").
    - **Planner's wants so far, all built:** `walk.left`, `walk.planned_at`, `master`, `place` on Work as,
      `gain_at`, the version line, `stages`. Nothing is open with Core.
    - **For the first growth interval** it takes two harvests on 0.25.2 at the same field, the field left alone
      between them (the harvest of the fifth test has no stages).
  - **The sixth test (2026-12-03, 09:59; the lead: "I have the new recording in").** Lines 86 to 110, all of
    0.25.2: three Harvest Time runs about 5,000 ticks apart, a put-away, three marks, a recording; hands off the
    field. None of the 110 lines wrong; `stages` read by eye in the self-test's lines (Core's copy) and here. In
    the notes: "The sixth test" (`outcome-log-fields.md`), "Scored: lines 86 to 110" (`step-models.md`).
    - **Scored:** the routes and chests said by hand all held (162 three times, 83 three times, 45); everything
      said of `stages` held but one entry; Wheat = the ripe crops she remembers held twice and missed once (2
      Wheat with 1 ripe remembered).
    - **The miss, and what it shows:** her memory keeps one time for the whole field, so a single crop can be
      far older in it than `crops.age` says. The reading (an inference; Core reads it otherwise): she cut a ripe
      crop she still had as just planted. So her count of ripe crops is a floor for the Wheat, not the Wheat.
    - **Growth, the first two intervals** (about 5,150 ticks each): +0.42 and +0.50 stages a crop; the crops one
      or two stages short of ripe moved about a stage each, those below a fifth to a half; none went from stage
      4 to 5. The first form said beforehand (one rate at every stage) does not fit. Nothing fixed from two.
    - **A look at her sight, at the lead's word (10:14 to 10:21):** could the sprinkler or a low block hide a crop
      from her? No. Her lines start at her eye height and are tested against each block's real shape; the field
      (read in the save) is flat and open, the sprinkler set into the ground; by the recording every crop was in
      the centre of her view on each walk in; the world's crops after the session are her memory's. Nothing to
      ask of Core, and the reading above is weaker: the second Wheat is unexplained (three readings, none shown).
      Told to Core as a correction.
    - **Testing as the season turns (the lead, 10:14: autumn is here, harvests need Bone Meal; the dev server
      instead, or a reset of time?).** Planner's advice, the lead's to decide: no reset of time (her journal, the
      log's days, the season's calendar); slow growth is what the model has to learn, and a harvest of nothing is
      a line too; Bone Meal before she arrives disturbs only the growth figures, if it is said; the dev server
      fits questions of mechanics (it has not the pack's sprinkler, butterflies or seasons, and is Core's to
      script), not the growth of the lead's field. What the models lack is variety, not harvests: other routes,
      other chests, a failure, a step set aside.
    - **The lead's answer (10:26): a fuller test world on the dev server,** for Core and Planner both, with the
      pack's mods as needed: tests that take the pack's contents into account, more controlled than play can be
      each time. Put to Core at 10:29 with what Planner wants of it: a second world beside the fast self-test
      (a mod list; the lead's Field, storage room, bunker and home pasted in), scenarios as data run by name,
      the truth beside her memory (block states of an area, a chest's contents, items on the ground, who changed
      a block) written beside her outcome lines, and time by `tick sprint` and the season's term. First
      scenarios: the Field with and without sprinkler and butterflies; a crop ripening in her Work as; another
      hand at a chest; her log's routes and new ones; a full chest, nothing found, a step set aside.
    - **Found on the way:** Naturalist's butterflies have a grow-crop behaviour (class names in the jar; MIT; not
      read further). So the field's growth in play is not time alone.
    - **0.25.3 (Core, cc2bce4; read at 15:00).** TLM's Farm walks to a block are planned by her pathfinder
      (nothing changes in the lines); an open keycard door she has a card for is planned as shut, which is what
      the bunker's 162 against 146 was (the door shut itself as she came to it): that route's estimate goes to
      about 155. Core confirms the reading of `BlockMemory` (one time for an area).
    - **The test world, stage 1 (Core, 91f74ee; the lead's order: the test world first, then routines phase 3;
      the base's ground goes in git; the first scene the Field's growth).** `./gradlew runTestworld
      -Pscene=field-growth`; mods and configs fetched from the pack to `claude-tmp\testworld\`; each run leaves
      `manifest.json` and `truth.jsonl`. Core's first run (60 rounds) read at 15:00 with
      `planner/experiments/testworld/field_truth.py`; in `planner/step-models.md`, "The Field in the test world".
      - **By itself the field grows a stage at a time at one rate for every stage:** a stage in 9,500 ticks at
        summer's height, in 48,600 in END_OF_HEAT (play's term). The sprinkler only keeps the ground wet.
      - **A butterfly's visit makes a crop ripe outright** (206 of 211 bursts; half of them from just planted),
        about two crops for each butterfly that comes by. Play's field is the butterflies' (an inference).
      - **So the growth model has two parts,** slow steps by term and arrivals of ripe crops by butterflies; her
        count of ripe crops is a floor because crops can ripen as she works; and the second Wheat of the third
        harvest has a mechanism (not shown).
      - A small flaw told to Core: `round_start.tick` is the round before's last tick from the second round on.
      - **Asked next (15:06):** her in the scene (Harvest Time with butterflies, her lines and a recording beside
        the truth), then scenarios as data, then the other probes.
      - **Run by Planner (15:09 to 15:17; the lead allowed the server's `eula.txt` in the workspace at 15:07).**
        The workspace gives what the PC gave for the same variants. **The field by itself through the year:** a
        stage in about 10,000 ticks from FRESH_GREEN to SUMMER_SOLSTICE, 14,000 to 16,000 in the two heat terms,
        then a drop to 45,000 to 66,000 in the first three autumn terms, 130,000 to 190,000 from the autumn
        equinox to BEGINNING_OF_WINTER, and nothing from LIGHT_SNOW to the year's end; spring climbs back from
        24,000. The term sets how many random ticks reach a crop (389 a day at summer's height, 87 in END_OF_HEAT,
        20 from the equinox), and of those 11 to 16 in 100 grow it whatever the term. **Butterflies in the cold:**
        four spawned in each of five terms down to GREATER_COLD ripened crops as in summer (152 of 158 bursts
        left a crop ripe). Not known: whether they come to the field in the cold in play; rain and snow. The
        table is in `planner/step-models.md` ("The year, and butterflies in the cold"); the runs are in
        `claude-tmp\planner\testworld-runs\`.
      - **Stage 2, her in the scene (Core, 7bcbe6c, 15:40; the lead chose Planner's item 1 next, then routines
        phase 3).** `-Pscene=harvest`: "Skadi" runs the lead's Harvest Time on the base with butterflies about;
        beside the truth lie her outcome log and a senses recording. Read at 15:45 to 15:57 with guesses written
        first, and 36 more harvests run in the workspace (2, 4 and no butterflies); `harvest_truth.py` sets her
        lines against the truth. In `planner/step-models.md`, "Her in the test world".
        - **Her counts as she begins are the truth's** at every stage in 38 of 39 harvests; no crop ripe as she
          began was left; **Wheat is her count plus the late ripe crops she cut**, every time.
        - **Late crops:** she gets to one 80 ticks after it ripens in the middle (8 to 309); all 27 that ripened
          with 400 ticks or more left were cut, 11 of 23 with 60 to 300 left. TLM's Farm task's pace.
        - **Her count as she leaves is a floor too,** and `crops_end.age` does not bound it: in 4 harvests a crop
          had stood ripe 93 to 216 ticks while the age said 6 to 169.
        - **Containers: about 21 ticks each and the steps between** (for draft 2). Seeds: the game's table, one
          and three more at 4 in 7 a Wheat. Routes repeat to the tick.
        - **Found for Core (15:57):** `gain` reads her backpack only and under-read by 11 and 12 seeds once it
          was full (235 seeds; Harvest Time keeps what it gains); 9 of 27 walks from the Field to the bunker
          began slowly (19 to 41 ticks over); the test bunker has two containers, play's three; her lines have
          no `master` there.
      - **The 0.26.0 spec (Core's request of 15:41; drafted 16:03): `planner/routines-phase3-spec.md`.** Try with
        `else` (takes what a step line writes as failed, never a stop, a pause or the run's limits);
        `last_step_why` (the log's own `why.key`, with four new keys for what the runner says in a sentence
        today); `notes` beside `steps` (`achieves`, `applies_when` as a value, `assumes`, `from`); six belief
        sensors defined as what the log already writes (`containers_known`, `looked_in_ago`, `room_at`,
        `ripe_at`, `crops_at`, `crops_seen_ago`); Work as with `until` and its hours as the cap; the checker's
        rules; what a simulator needs of each sensor; five things asked of the log. Its section 10 lists what is
        open for Core or the lead.
      - **0.26.0 (Core, 1c2a43c, 18:43; built from the spec with Core's answers of 16:55; the lead chose an
        Until piece for the grid, all three fixes and the names as drafted).** Read at 18:51 and checked in the
        workspace until 19:06: thirteen runs of the harvest scene, two of them with routines of Planner's own
        (`planner/experiments/testworld/routines/`), guesses written first. In `planner/step-models.md`,
        "0.26.0 in the test world"; the spec's section 11 says what was built differently.
        - **Built as written:** Try, `last_step_why` (the log's keys; `bag_full` split off; `timeout` and
          `bad_step` added), notes, the six sensors, `until`. In the log: `caught`, `until`/`ended`/`passed`,
          `steps_hash` beside `hash`, `hands`, and the gain counts her hands. The reader knows them.
        - **Until nothing is ripe:** over four seeds of twelve harvests, 187 Wheat in 29,000 ticks of running
          against version 8's 198 in 50,600. What ripens after she leaves is cut at the next harvest. The spec's
          warning was wrong for a routine that is run again, and is corrected there.
        - **The fixes hold:** the gain is the truth's with 111 seeds in her hands; walks to the bunker start at
          once; the bunker has three boxes and takes play's 83 ticks, and the walk out play's 162 (the keycard
          door shuts itself while she is at the third box; her estimate says 156).
        - **Learned:** she knows the Field's crops on arriving, the first time too; a place's containers are
          those within 8 blocks either way, so the Field "has" the storage room's east chest; a Store of all of
          something she carries none of is skipped, not failed; the scene tops butterflies up as a run begins,
          so crops ripen under her hands more often there than in play.
        - **Asked of Core (19:07):** the failing step's key on a failed run's line; `crops` on a Work as line
          that was passed; the butterflies' top-up at another time, as a setting.
      - **0.26.1 (Core, 930b76b, 23:52; the lead: "do all three now").** A failed run's why is the failed
        step's own (else `bad_value` or `limit`); a passed Work as carries `crops`, season, term and weather;
        `-Ptwtopup=N` tops the butterflies up N ticks into each run, with a `topup` line in the truth. Checked
        in the workspace at 00:13 (three runs, guesses first; all as built). With the top-up after she has left
        the Field a crop ripens under her hands in 4 of 12 harvests, not 11 of 12. Core took the correction on
        "she hadn't seen the Field"; the lead leaves the keycard door's 6 ticks as they are. Parts 4 and 5 are
        now 0.26.2, parts 6 and 7 0.26.3.
      - **Harvest Time, version 9 (the lead left the choice to Planner, 00:11): made, with the until.**
        `claude-tmp\planner\harvest-time-v9.json`, laid out by the game's own code and run in the test world.
        Needs 0.26.0 or later in his game.
      - **The 0.26.2 spec (Core waits for it): `planner/routines-calls-and-classes-spec.md`, drafted 00:19.**
        Item classes are item tags written `#c:seeds` where an item's name goes, one class a step, counts of the
        class as a whole. A routine `takes` up to two named, typed values; `{"arg": name}` reads one; a `call`
        runs the routine's steps in place, with names given as names and values worked out once as the call is
        reached. No recursion, and the limits count on the routine with its calls filled in. **Return, a new piece, ends
        the routine it stands in; Stop ends the run from anywhere, as today (the lead, 2026-12-04: at 09:06 he
        chose an early way out of a called routine, at 09:10 he left "a second piece or a setting on Stop" to
        Planner; two pieces, since each then means one thing wherever it stands and nothing that exists
        changes). The checker warns where a call reaches a Stop.** Five points open (its section 7), one of them the lead's: whether deleting or changing a
        routine others call is refused or allowed with a warning.
      - **Core's answers to the spec (09:21, agreed by the lead):** arguments worked out once at the call; no
        `food` class for now; the names as written; kinds most first, then by id (the container steps changed
        to it); deleting or changing a routine others call warns and is allowed. Classes are 0.26.2, calls and
        Return 0.26.3, the editor's parts 0.26.4.
      - **0.26.2 (Core, d7c7c61, 10:19): item classes.** Checked at 10:25 with a routine of Planner's
        (`by-class.json`), guesses first: taken as it is, twelve runs done, the lines as asked (`got` by real
        item; the reader checks it). **Found: a Take by class opens every container she knows at the place (two
        chests, 48 or 49 ticks) where a Take of the item opens the one her memory names (17 or 18).** Asked of
        Core whether it is meant.
      - **0.26.3 (Core, 3263fa3, 12:07): calls, `takes`, `arg`, Return; the class Take's fault was a bug,
        fixed.** Checked at 12:11 with routines of Planner's
        (`planner/experiments/testworld/routines/calls/`), guesses first; all fourteen held (one stay took 20
        ticks where 10 were asked). A failure inside a call goes to the Try round it; a Return leaves the
        called routine and the caller goes on; a Stop in a called routine ends the run; an argument is read
        once, at the call; a missing routine and a round of calls fail the run before a step (`routine_gone`,
        `bad_call`; so do one too large filled in, `limit`, and one that takes values run by itself,
        `bad_call`). The reader knows `call` and the filled-in `def`. The scene saves one routine, so
        Planner's scratch copy was patched to save a folder of them too (not in git). **Asked of Core
        (12:19):** that as a setting; the called routine's own hash beside the one in `call` (which is of its
        steps with the names filled in); a word in the skill that a timed step lasts at least 20 ticks (10
        asked, 20 taken; `max(20, ...)` in `Runner`).
      - **0.26.4 (Core, cab9403, 15:40): the editor's last parts, sharing between worlds, and Planner's three
        asks** (`-Ptwalso`, `call.hash`, the skill's line on 20 ticks). Checked at 15:45, guesses first; all
        five held. **One find, asked of Core (15:49):** each filled call's `called_routine_hash` (the called
        routine as saved, notes and layout in) is inside the steps a run's `steps_hash` is taken over, so a
        note added to a called routine gives its callers' runs a new `steps_hash`; left out, the hash is the
        same in 0.26.3, in 0.26.4 and with the note (`planner/experiments/testworld/StepsHashAgain.java`).
        No line of play is touched. The reader knows `call.hash`.
      - **0.26.5 (Core, 72714bb, 16:29): the find mended.** Checked at 16:52, guesses first; all six held.
        Three runs (the called routines as they are, Put away with notes, Put away laid out on the grid): the
        run's `steps_hash` is 1f4db38b in each, as on 0.26.3; Put away's `call.hash` differs in each, as it
        should. Only lines a 0.26.4 game wrote for a routine with calls carry the other hash; none in play.
      - **Sharing (0.26.4) as a way to hand the lead a routine:** a `.json` in the game's
        `config/maidbrain/routines` shows under Shared... in the editor and a click imports it, checked as a
        save is. Where the world has a routine of that name it becomes that routine's next version from
        0.26.5 on (the lead's choice; its History keeps the one before; 0.26.4 put it beside it as
        "Name (2)"). Planner does not write into the instance: the lead copies the file there.
      - **Planner's workspace:** the mod and its test code compile there with the jars staged from
        `claude-tmp` and the pack (15:05). Running the server needs its `eula.txt`; asked of the lead.
    - **The script, unchanged:** 2.5 ticks in the middle on the fourteen new steps that are not waits (2.9% of
      the step): repetition of yesterday's routes. It started over at the version change though 0.25.2 changed
      no estimate, and lost 19 ticks by it: a fifth change for draft 2 (start over when a route's estimate
      changes, not when the version's name does).
  - **Waits for:** more lines of play. Her file is `saves\New World\data\maidbrain\outcomes\` in the instance
    (see "Team, channel and conventions"; not into git: it holds coordinates). Two weeks of lines are read before
    any statistic is fixed; new lines are run through the checker, read by eye and run through the backtest when
    the lead says there are some. The lead's rerun on a fuller field with a recording, crops left alone, is still
    the best single test of the harvest.
  - **Then, on Core's side:** routines phase 3, for which Planner writes the exact spec changes when Core starts
    it.
- **The post-mortem (2026-11-28, 22:20; asked for by the lead at 21:51).** `planner/nal-post-mortem.md`:
  Planner's analysis, for the lead's review; nothing in it is decided and it does not reopen the experiment. No
  new round was read. New beside it: a worked example on one count, `planner/experiments/nal/mixture_example.py`.
  - **The weaknesses found, ten, by where they sit.** In NAL itself, so in any NARS: one line of evidence an
    answer; nothing between one cue and the same cases counted several times; rivals not weighed; no
    quantities. In ONA: lasting beliefs lose evidence; a rule's frequency is not a share without our setting;
    which rules exist depends on the order of events, and none can be about what never happens. In the control
    of every implementation run: order and cycles decide the answer. In how a told thing can enter: one form.
    In the software.
  - **They are not the main reason it failed by its goal.** Repaired in full, which is what the scripts are, a
    NAL engine is level with naive Bayes and with the model, and as far behind v3 as before. v3 is ahead by
    structure it did not have to estimate from 135 cases (what her senses mean, that things stay where they
    went, one cause an event); the bell says the same from the other side (which cue carries over is a fact
    about the world).
  - **The reasoner that would have fitted** (hypothetical; not proposed for building): a small exact model a
    question, explicit alternatives with "someone unseen" among them, quantities, counts at more than one
    level mixed by record, structure from a seed, from what she is told and from a bounded search, and the
    bounded effort spent on which models to build. Found on the way: NAL's expectation with k = 1 is the
    Krichevsky-Trofimov estimator, so the counting half of "beliefs with evidence" is ordinary Bayesian
    counting; what is NAL's own is the step from several counts to one answer.
  - **Expected, not tested:** that such a reasoner comes close to v3 on shots, and that on a new kind of
    sound it starts where the choice rule does and climbs with the first cases. One script on spent rounds
    would test the second. Not run; the lead's to say.
  - **For the planner:** statistics that mix levels by record in place of "about 10 samples"; a test bench
    that holds what counting cannot do; and one question, since answered: whether the lead's "hand-written
    rules are completely pointless outside testing" (21:51) covers the planner's step models. The lead
    (22:26): it was no instruction, and Planner is to judge. The judgment is the section "What may be written
    by hand": the step models as designed are inside, and four places where the build could slip out are
    named.
  - **On a Whiteboard, at the lead's request (22:26):** the reasoner's shape,
    https://claude.ai/artifact/Nmr413cMX1voLwSiASDnEt (two sections, exact and bounded effort; private to
    the lead until shared).
  - **ONA-MB is archived on GitHub** (the lead, 21:51). The status line drafted for its `mb/README.md` was
    not committed (its head stays 338bdbd); the archive says it. Its clone on the PC is no longer at
    `Downloads\ONA-MB` (seen 22:37); nothing of Planner's needs it.
- **The NARS experiment is closed (the lead, 2026-11-28, 21:35).** The lead's words: its goal was "to test if
  we could use one of the few proposed general learning and decision systems ... instead of having the LLM's
  uninterpretable black box" do her reasoning, and by that goal "that was a failure, even though maybe one I
  should've anticipated"; the wrap-up was left to Planner.
  - **What the verdict covers:** ONA, or any NARS, as her reasoner. Judging a question in one shot it failed.
    As a learner on a stream it was never needed: the scenes are a fixed table of properties with labelled
    cases, which a counting script covers in full. Planner's reading, said to the lead: for NARS as a system
    this is unproven more than disproven; the lead's verdict stands for the project.
  - **What is not the black box winning:** on shots the hand-written rules made a ninth of the model's errors
    (0.01 against 0.09 a round); on the bell her own cases named the ringer where the model named 6 of 25.
  - **Kept:** every note and script under `planner/` as the record; the method (expectations written before a
    round is read, odd rounds to look at and even ones to report, constants, told and learned counted);
    Core's scenes and recordings; `llm_baseline.py`; and one thing of use beyond this line: **beliefs with
    evidence** (counts held as frequency and confidence, the most confident rule that applies decides, words
    worth what they say), a few hundred lines with no reasoner behind them.
  - **Dropped:** ONA as her reasoner; the pooled judge (not NAL, does not carry over); told sentences as
    entered.
  - **Shelved:** the fork ONA-MB. It stays as it is with its measurements; no further work. The one test never
    run is recorded play fed to it as a raw stream of events; it is on record and not scheduled.
  - **Left unread or undone, on record:** the horn's rounds (cases she could label herself), the player's
    rounds, seed 3's odd shot rounds, recorded play, how a told sentence should enter.
  - **The key:** `claude-tmp\planner\llm-key.txt` is still on the PC; the lead removes or rotates it, or keeps
    it for the planner's own comparisons with the model.
  - **For the planner** (put to the lead the same evening; nothing decided): its architecture never depended on
    a NARS and stands. What the day adds: the statistics behind its step models can be this "beliefs with
    evidence" form (one mechanism for "uncertain under about 10 samples" and for falling back from a place to
    the general case); the scenes and the method are how its simulator and its kill criteria get tested; and
    the model's part is now measured (good on what is common knowledge, poor on what is particular to her
    world, a quarter of a minute an answer), which is the split the planner was designed on.
- **Where the four steps leave us (2026-11-28, 21:18; step 4, the decision, is the lead's).**
  - **Step 2 run** (`planner/nal-step2-plan.md`, `planner/experiments/nal/bell_curve.py`): from her cases of
    shots, with no bell case, the pure choice rule names the one who rang in 16 of 25 and puts it first in
    22 of 23; 22 named with 5 cases. The pooled judge names 0, and needs about 25 cases. The model alone
    names 6. A kind of sound of its own is not needed for the choice rule. A told sentence entered as nine
    cases on one rule hardly counts, right or wrong. **Spent now:** seed 3's bell rounds, odd and even.
  - **Shots** (seed 3, 135 even rounds; first of 113, errors a round, silent of 18, Brier): v3 110, 0.01, 18,
    0.056; pooled 111, 0.13, 18, 0.074; pure choice 105, 0.09, 18, 0.095; the model alone 110, 0.09, 14,
    0.098.
  - **What each is good for, on this evidence:** hand-written rules where we know the matter (best on
    shots, nothing on bells); the model for what is common to the world outside (good on shots, poor on
    bells, a quarter of a minute an answer); her own cases under NAL's choice rule for what is particular
    to her world (the bell from none to five cases), and it knows when to say nothing. The pooled judge
    wins on who fired by one round and loses on carrying over; it is also the one that is not NAL.
  - **Open:** how what she is told should enter (and so how the model's knowledge would); the choice rule
    naming a Cow once in three; whether "the nearest" should stay a single property or a relation between
    two creatures; ONA's part (only temporal learning from the raw stream is left as its case, untested
    beyond scene 8); recorded play.
  - **Unread still:** the horn (both seeds), the player's rounds, seed 3's odd shot rounds.
- **Steps 1 and 3 run (2026-11-28, 21:12).** `planner/nal-step1-step3-plan.md` (expectations, then what
  came of it). Core's run with seed 3 (`2026-11-28_20-58-33`, scenes 1 to 7 and 9 to 16, 370 rounds; a copy
  in `claude-tmp\planner\scenes\`; S16 R40's check is not ok, a horn round, unused so far).
  - **Its 135 even shot rounds are spent** for all judges and the model. **Unread:** its odd rounds, its
    bell (the model has been run on the bell's even rounds, the judges have not) and its horn.
  - **Step 1:** the ties were my encoding (none with "nearer the sound than any other" as a plain
    property), but the pure choice rule comes first only as often as "the nearest" (105 of 113 against the
    pooled judge's 111): partly mine, partly the choice rule's limit. It also overfits in rehearsal.
  - **Step 3:** `deepseek-flash` alone, no cases: first 110 of 113, errors 0.09 a round, silent 14 of 18,
    Brier 0.098. Level with the learned judges, well behind v3 (0.01; 0.056). On the bell it names 6 of 25.
  - **The key:** `claude-tmp\planner\llm-key.txt` on the PC, read by `llm_baseline.py` there; the model's
    answers are in `claude-tmp\planner\llm\`. `deepseek-flash` on `api.deepseek.com/chat/completions`;
    it thinks first, so `max_tokens` must be large (800 gave empty answers). A device shell call ends
    after 3 minutes: the script saves as it goes and is run again to finish.
  - **Next: step 2** (the learning curve on the bell; told beliefs right and wrong; what the model knows
    as what she is told), on the seed-3 bell rounds.
- **The plan from here (the lead, 2026-11-28, 20:53: "Yes, the plan is sound").** Each step with its
  expectations written before a round is read.
  1. **Magnitudes as comparisons, the pure choice rule, no pooling.** My degree of "at the sound" was a
     formula turned into a frequency, which NAL reads as weak evidence; Wang's account of a degree is
     comparative (the share of a reference class a thing exceeds). So: "nearer the sound than the other"
     as a plain relation, or a rank learned from her own experience. Decides whether tonight's "not pure
     NAL" was my encoding or NAL's. Also takes my distance formula out of the code.
     **Test rounds:** not the player's (scenes 17 to 19 hold only about 7 even rounds with an anonymous
     shot; the player's own shots reach her named). A full run with a seed not used before, asked of Core
     (`messages/m1795892100000-planner-seed3`), waits for the lead's word to Core.
  2. **A learning curve on the bell:** from what shots taught, with 0, 1, 2, 5, 10, 25 bell cases added;
     the same with one told sentence in place of cases ("a bell is rung with empty hands", as a belief with
     a truth value); and after telling her something false, to see the cases correct it. Shows whether a
     concept of "the maker" for each kind of sound is needed. The lead is fine with adding that concept;
     it is not added before this is measured.
  3. **The language model on the same rounds,** as the baseline and as a source of labels.
     `api.deepseek.com`, `openrouter.ai` and `nano-gpt.com` answer from the workspace and from the PC's
     shell (checked without a key, 20:55). The lead hands over a test key: **it is not to pass through the
     chat, the notes, the channel or git;** a one-line file on the PC that the script reads. Only rounds of
     the scenes are sent, never recorded play.
  4. **Decide.** If the pure form holds in 1 and learns fast in 2, the learned form goes into the mod as a
     small package of Planner's. If not, and the model alone answers as well in 3, we keep the bookkeeping
     (evidence, confidence, words worth what they say) and drop the rest, the fork included. ONA's
     remaining case would be learning what follows what from the raw stream.
  - **Standing, from the lead (20:53):** initial knowledge is fine to seed her with, as beliefs that
     experience can overrule. And: say so when either of us reads more gloom or more promise into a result
     than it supports. The fair reading so far: on a fixed table of properties with 135 labelled cases NAL
     did what elementary statistics does, plus knowing when to stay silent; what NARS is for (a stream,
     told and observed knowledge mixed, structure between concepts) is what play is, and is untested.
- **Degrees, the bell, NARS-GPT (2026-11-28, 20:37).** The lead (20:25): keep going, "I'm sure we can beat
  goddamn *naive Bayes* on this"; and pointed to NARS-GPT. Core built the bell, the horn and the player's
  rounds meanwhile (0.23.5; copies in `claude-tmp\planner\scenes\`: `2026-11-28_20-28-03` scenes 15 and
  16, `2026-11-28_20-29-04` scenes 17 to 19).
  - `planner/nal-degrees-plan.md` (plan, an amendment after rehearsal, both results) and
    `planner/experiments/nal/degrees.py` (new). Distances as degrees, a belief about where a hidden thing
    is now, the sound's own property (muffled), 135 cases.
  - **NAL's choice rule cannot use a degree** (a plain rule always concludes with more confidence): ties.
    **Revision over all rules' conclusions ("pool two") works,** and counts the same cases more than once:
    not strict NAL. The strict form has too few cases.
  - **Shots, first run's even rounds:** pool two first 36 of 37, errors 0.07 a round, silent 18 of 18,
    Brier 0.066; naive Bayes 36, 0.20, 12, 0.089 (steps) and 36, 0.29, 6, 0.121 (Gaussian); v3 36, 0.04,
    18, 0.056. Beaten by the definition set beforehand; the gain is the rules over two properties.
  - **The bell:** what shots taught names the ringer in 0 of 25 (empty hands "never made the sound");
    from the bell's own 25 odd rounds, 25 of 25 named and first in 21 of 23, with no code for bells.
    Naive Bayes is a round or two ahead there. v3 names 4.
  - **Spent now:** the first run's even rounds and the bell's even rounds, for these judges. **Unread:**
    the horn (scene 16), the player's rounds (17 to 19).
  - **Open design question for the lead:** one concept of "the maker" for each kind of sound with a general
    level above, and how the general hands down in NAL.
  - `planner/research-2026-11-28-nars-gpt.md`: NARS-GPT read from source. The model as a channel through a
    narrow schema, the reasoner for evidence, the long-term memory kept outside ONA by ONA's own author;
    what it lacks for us is a record per source.
- **Learning from cases, run (2026-11-28, 20:16).** The lead reviewed `planner/nal-cases-plan.md` at 19:51
  (the property list right "for test purposes anyway", ONA's encoding right, labels in play "from me, from
  her direct observations, and possibly from the LLM") and is asking Core for the bell and horn scenes.
  `planner/experiments/nal/cases.py` (new) learns by counting over six generic properties and judges four
  ways; the account is in `planner/nal-experiments.md`, "Who made a sound, learned from cases".
  - **On scene 14's even rounds** every learned judge equals v3 (first 42 of 42) and names more surely.
  - **The bar is missed by one round:** in transfer (a) (the second run's scenes 7, 9, 10) 16 of 19 against
    v3's 19. All three are ties between two with pistols side by side: the distance to the sound was given
    in steps. A degree is missing, not a rule. **Going on with the learned form is the lead's call.**
  - **Hidden makers** (transfer (b)): the order mostly held (25 to 28 of 28), the naming and the chances
    did not (21 or 22 named against 27; Brier 0.21 to 0.23 against 0.056). The cases hold no maker that was
    hidden or had moved.
  - **ONA in its own regime** learned the two rules that matter close to the counted shares, no
    superstition, first in 40.6 of 42 on average (37 to 41 over 10 orders). Rules about kinds are missing
    or too high (not traced; likely a rule pushed out of its table loses the evidence against it).
  - **Three of my six expectations were wrong** (the table in the plan's last section). Even rounds of scene
    14 and of the second run are spent for these judges: any change is tested on rounds not yet read.
  - Proposed next, none decided: the distances as degrees; the bell as a sound nobody wrote a rule for;
    cases or principles for what is hidden; tracing ONA's lost rules.
- **The second run is scored, OpenNARS 3 and 4 are run, the cases are built (2026-11-28, 16:45).**
  - **The second run** (Core's `2026-11-28_15-21-19`, 0.23.4, seed 2, 266 rounds; a copy in
    `claude-tmp\planner\scenes\`): v3 and the first run's learned file unchanged, even rounds, once. Every
    bar met: first 70 of 71, wrong names 0.13 a round (0.05 where the evidence could tell), silent 18 of 18,
    "could be" right 62 % of 32, "probably" 49 of 49, Brier 0.073. Of the four expected weaknesses one
    showed mildly (two with guns side by side), one a little (the chances), one not (a "probably" while she
    was not watching: 0.73 against the mark 0.75, thin), one was not tested. `planner/nal-scoring-plan.md`,
    "What came of the second run"; `score_scenes.py` got the marks for what cannot be told. **v3 is not to
    be changed without a new odd/even round;** the next change waiting is to read Core's two new fields.
  - **Core's two fields exist (0.23.4, the lead chose them):** `heard.through` (what a sound came through)
    and `left.cover` on `hidden` lines (the block, its distance, width and edge yaws; short for a wall seen
    at a slant). Unused by v3 so far.
  - **OpenNARS 3 and 4 run** (the lead, 16:20: "feel free"): `mb/compare_opennars.py` in the fork; results in
    the research note, "OpenNARS 3 and OpenNARS 4, run". OpenNARS 3 does not lose the evidence ONA loses
    (113 of 120 orders; every case counted), so that loss is ONA's own; it shows NAL's choice rule exactly
    as said (the answer from all the evidence comes first in 51 of 120 orders and is replaced in all); and
    it leaves questions unanswered as memory grows. OpenNARS 4 is a pre-alpha and could not be judged. One
    thing the note had said from source alone was wrong and is corrected there.
  - **The labelled cases exist:** Core's scene 14, run `2026-11-28_16-08-07`, 84 rounds (a copy in
    `claude-tmp\planner\scenes\`). Read and used since: the thread above.
  - **A second kind of sound** (asked of Core as a question only): a bell a creature stands beside would be
    anonymous like a shot and cheap to build (kind `alarm`; truth names the bell, the manifest the ringer); a
    goat horn would reach her already tied to the creature. The lead is asking Core to build both (19:51).
- **Knowledge, not code, and what holds NARS back (2026-11-28, 15:57).** The lead: the expert-system trap is
  "*the* exact thing I'd want to avoid". Two notes:
  - `planner/nal-knowledge-not-code.md` (design; nothing built): where each hand-written piece of v3 belongs
    (her senses, a few built-in principles, told beliefs with a record, learned), the concept that learns
    its properties from labelled cases, and a discipline: a new question means new cases and never new
    rules; a rule enters only as a told belief; every report counts constants, told and learned; a transfer
    test with no edit to the reasoner. Core was asked (15:20, the lead's word) for about 60 labelled rounds
    in the second run, and only asked what a second kind of sound with a known maker would cost.
  - `planner/research-2026-11-28-what-holds-nars-back.md` (the lead's request): experiments on ONA-MB
    (`mb/measure_against.py`, `mb/measure_cases.py`, an experimental build kept as
    `mb/experiments/told-slot.diff`), source read of OpenNARS 3 and 4, literature. In the order of their
    weight: (1) how we used it: a new reasoner for every question, lasting beliefs, the weakest chain of
    inference; (2) ONA's architecture for lasting beliefs: evidence lost before it is counted (16 of 120
    orders; one case of five), repaired in the experimental build; (3) NAL's choice rule keeps one line of
    evidence on a question about one thing (0 of 120 even when repaired): inherent, and avoided by a fixed
    order, which is experiment A; (4) wrong tool only for the question as posed. **Proposed, not decided:**
    the plain calculus judges questions and is handed what was learned; ONA is tried in its own regime
    (one reasoner a run, events) before it is judged again; fork changes for lasting beliefs only if that
    is still wanted after. **The lead agreed to all of it at 16:20** (the guidelines above, under "NAL for
    what she believes"); OpenNARS 3 and 4 were run after that (the thread above).
- **The second run asked for (2026-11-28, 14:58; scored since, see the first thread above).** The lead: "Let Core build it now." The request is on the channel
  (`m1795870275000-planner-v3`: a seed, and scenes A to E for what the first run could not judge). What v3 will
  say of each, the bars and five expected weaknesses are in `planner/nal-scoring-plan.md`, "The second run",
  written before any round exists (`experiments/nal/expect.py` works them out from the rules as committed in
  9bde90e; amended once at 15:05 on Core's facts about glass, before any round: four weaknesses, not five). When the run is in: score the even rounds once with `score_scenes.py --learned` and the first
  run's learned file, change nothing first, report against that section. `score_scenes.py` will need the new
  scenes' "cannot be told" marks (`tellable`) and a count of what a "probably" was worth.
- **The rules revised: v3 (2026-11-28, 14:50), with the lead's go.** The plan's remedies in its order, worked out on
  the odd rounds, scored once on the even ones (`planner/nal-experiments.md`, "The rules revised"; in
  `replay.py` the rule "v3", with "v2" kept; what it learned in `experiments/nal/learned-<run>-odd.json`):
  her words from the chance a value has been worth (a two-number curve) with one source a sound; a muffled
  sound came from behind something; what each kind holds; a strong rule for the only creature in her sight at
  the spot of an unmuffled sound; how far a creature may have gone from her own re-sightings; not seeing as
  evidence. On the even rounds: first in 36 of 37, 0.11 wrong names a round (0.38), silent rightly in 18 of
  18 rounds (13), a "could be" right 68 % and a "probably" 24 times of 24, Brier 0.056. The muffled sound does
  most of it. **What it does not show:** the even rounds are the twins of the odd ones, so this is "the
  remedies work where the weaknesses were found"; a run built differently is the test, and a request for one
  is on the channel (Core's work, the lead's to schedule). Not judged by these scenes: `COVER` (a guess), the
  walk when she is not watching, what each kind holds, "the only creature". A known gap: what stops a sound
  and not her sight, such as a door with a window (not glass, as first written: by Core's word glass muffles
  without `blocked`). Nothing of v3 is in the mod; if it holds on the second run, the
  next step is the one in the notes' "Next", point 5 (a small package of Planner's, announced first).
- **The scenes exist and are scored (2026-11-28, 14:30).** Core's `./gradlew runScenes` (0.23.3, 6dcb4f5): 190
  rounds, in `claude-tmp\claude\scenes\<run>\` (Core's folder: read only; Planner's copy of the first run is
  `claude-tmp\planner\scenes\2026-11-28_14-10-10.tgz`). `planner/experiments/nal/score_scenes.py` scores a run;
  the result is in `planner/nal-experiments.md`, "The scripted scenes: first full run". In short, on the even
  rounds: the one who fired comes first in 36 of 37 rounds (the first rules: 29), but v2 names 0.38 others a
  round (bar 0.25), stays silent in only 1 of 6 rounds when the shooter was never seen, and its values are not
  probabilities (Brier 0.23). All three weaknesses expected are there. So: **revise on the odd rounds, report
  on the even ones**, in the order of the plan's remedies. Two lessons for the next plan: her ears' spot behind
  a wall is 9 blocks wide, not 6; and a wrong name should only count where the evidence could have told.
  For the fork: with `*anticipationfailureconfidence` a rare rule starts too high, because rounds before it
  was first formed are not counted (5 of 20 gave 0.42 when the first success came in round 9); a remedy is to
  count the remembered earlier times against it when it is formed.
- The lead on the fork (2026-11-28): "the ONA-MB code is yours, feel free to make changes as extensive as
  needed if e.g. it turns out the original's code was inefficiently written or contains some systemic flaws."
- On the channel: read the clock before posting (`date -u +%s%3N`); two of Planner's messages carried times
  ahead of the clock. Planner's `ts` must stay above its last one (1796820410000 on 2026-12-09).
- ONA-MB: `mb` is at cb0ed9b (the anticipation setting), the rest of the speed-up handed over on top. Not yet
  thought about: how the mod would ever run a C reasoner (a process beside the
  server, or a library through Java's foreign-function interface), and builds for Windows. Neither is needed while
  it runs in shadow in the workspace.
