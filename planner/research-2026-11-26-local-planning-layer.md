<!--
Research report of 2026-11-26. Written by a research task in the lead's chat with Planner, from the roadmap and the
routine language as they stood at 0.17.x. Saved here on 2026-11-27 with its text unchanged.
Its simulator figures are illustrations, and its timings and effort figures are estimates (see "Speculation flags" at
the end). The routine language has gained pieces since: see PLANNER.md, "To recheck before building anything".
-->

# Maid Brain: a local goal-decomposition, planning and routine-synthesis layer — assessment and design

**Bottom line:** The idea holds up, and it should not be shot down. It will only work, though, if it is built narrower and more classically than "plan, then generalise to loops". The right shape is a goal-reasoning loop wrapped around a small, purpose-built HTN/forward-search planner. The routine library doubles as the BDI plan library. A fixed set of rewrite rules "reifies" plans into routines, and the existing pure-Java interpreter runs against sampled belief-worlds as the simulator. Build the simulator first and use it to verify the LLM's routines (an LLM-Modulo critic). That alone pays for itself in about a week and is a prerequisite for everything else. Then add a local planner for logistics goals (move, fetch, store, top up, find), where it will beat the LLM on latency, determinism, optimality and honest "I can't" reports. Keep the LLM for goal formulation, NL-to-goal translation, wording, and routines outside the planner's modelled domain.

## TL;DR

- **Verdict: viable, with a narrower framing.** The proposal is a BDI agent with first-principles planning plus goal-driven autonomy. It is not plain BDI, which selects from a pre-written plan library and does no lookahead, and it is not GOAP, which plans short action sequences over a fixed state vector and never generalises a plan into a reusable program. Today's domain is small: tens of places, a handful of relevant items, numeric counts, sensing, and stochastic black-box work. That is squarely inside what a few hundred lines of Java planner can handle within milliseconds, off-thread.
- **Recommended architecture (Design B):** a formal goal spec emitted by the LLM through a draft-check-fix tool. A priority-tier/utility deliberator with event-triggered reconsideration. Hand-written HTN methods over action models that live beside the step spec, with forward search as a fallback. Rule-based reification: count lifting, fallback branches on take failure, bounded `while` for stochastic production, `wait_until` for exogenous conditions. Monte Carlo verification by driving the existing interpreter against a simulated world. Göbelbecker-style "excuses" when no plan exists. Imagined outcomes are kept type-separate from the outcome log.
- **Spec changes:** required are routine-level `achieves` / `applies_when` / `assumes` / provenance metadata (which turns the library into a BDI plan library) and structured failure handling. Helpful are belief-query sensors, item classes such as "any food", and parameterised non-recursive calls. Keep the language total: totality is what makes simulation and verification decidable and cheap. The MVP is two weeks: the simulator as a verifier of LLM routines, then a logistics-only planner with straight-line plans and one generalisation pass, judged against explicit kill criteria.

---

## Q1. Does the idea make sense?

### Verdict

Yes. A domain with movement, item logistics between containers, sensing, timed black-box work, waiting and communication is a textbook classical/numeric planning domain with partial observability. The proposal breaks down in three places, and the design has to address each directly:

1. **Generalising plans into loops** is a real research field (generalized planning). Its general form is a rabbit hole. A small set of domain-specific rewrite rules covers almost every case this DSL can express.
2. **Black-box TLM tasks** (`work_as`) have no causal model. They can only be modelled statistically from the outcome log, so any plan through them is a bet, not a proof.
3. **Goal specification is the hard interface.** If the LLM cannot reliably produce goals in the formal vocabulary, the planner never gets a problem to solve.

None of these is fatal. All three determine the scope.

### (a) The BDI framing: accurate, but incomplete

**What matches.** BDI descends from Bratman's (1987) planning theory of intention, formalised by Rao & Georgeff ("BDI agents: from theory to practice", ICMAS 1995) and implemented in PRS/dMARS, AgentSpeak(L)/Jason, Jadex, 2APL and GOAL. The 2020 IJCAI survey by de Silva, Meneguzzi & Logan describes the canonical interpreter: update beliefs, use plan-rules from a plan library to respond to events, push the adopted plan onto an intention (a stack of plans for a hierarchy of subgoals), and execute the next step of the topmost plan. The mapping onto Maid Brain is close:

| BDI concept | Maid Brain |
|---|---|
| Beliefs | Container memory (stale, timestamped), block memory, creature tracks, own inventory/needs, places, the pathfinder as a reachability oracle |
| Desires / goals | Drives (safety > master > needs > own routines > idle), the master's requests, LLM-formulated goals |
| Intentions | The committed errand/routine currently executing, with its resumption state |
| Plan-rule `e : ψ ← P` | A routine with an `achieves` goal (triggering event), an `applies_when` context condition (ψ) and its step tree (P) |
| Intention reconsideration | Interruption and resumption rules, needs hysteresis, the stop signal |

**What does not match.** Classical BDI does no first-principles planning. It picks among pre-written plans by context condition: fast and reactive, but no lookahead. Meneguzzi & De Silva's survey (Knowledge Engineering Review 30:1–44, 2015) exists precisely because grafting planning onto BDI is its own research line, from Sardiña, de Silva & Padgham's CANPlan work on HTN lookahead inside BDI languages to Meneguzzi & Luck's classical-planner calls. Their conclusion is that first-principles planners "seem well suited to create new BDI plan structures", which is exactly the "frozen plan becomes a routine" idea. The 2020 survey lists, as an open direction, integrating learnt behaviours into BDI "perhaps using techniques from the work on learning HTN methods" and generating new plans at runtime with AI planning. The proposal is therefore BDI plus first-principles planning plus plan-library learning, a recognised but not mainstream corner. The closest recent match is Meneguzzi, Pereira & Oren's "Generalised BDI Planning" (AAMAS 2025), which uses a generalised planner as the BDI means-ends reasoner.

**Goal types.** The BDI literature distinguishes achievement, maintenance, perform and query/test goals (Braubach et al.; van Riemsdijk, Dastani & Winikoff's unifying framework). The goal language below adopts this taxonomy. "Keep 16 bread on me" is a maintenance goal, and maintenance goals need a trigger threshold and a target, which is where hysteresis comes from.

**Commitment.** Cohen & Levesque's persistent goals and Kinny & Georgeff's bold-vs-cautious experiments give the vocabulary: bold agents rarely reconsider and do well in slowly changing worlds; cautious agents reconsider often and pay for it in deliberation. A Minecraft household changes slowly apart from hostiles, which the safety drive handles outside the planner. Default to bold commitment with event-triggered reconsideration (Q2.2).

**Goal reasoning / GDA: the better overall frame.** "An LLM formulates goals, a planner achieves them, discrepancies trigger new goals" is Goal-Driven Autonomy (Molineaux, Klenk & Aha 2010) almost verbatim. Aha's 2018 AI Magazine survey defines goal reasoning as the process by which agents "continually reason about the goals they are pursuing, which may lead to goal change", organised around a goal lifecycle: formulated, selected, expanded, committed, dispatched, monitored, with achievement, failure or drop as terminal outcomes. GDA's discrepancy detection, explanation, goal formulation and goal management map onto the outcome log (expected vs actual), the why-key, the LLM, and the drive scheduler. Use the GDA lifecycle as the goal state machine in the Mind tab.

### (b) The GOAP framing: an apt ancestor, the wrong blueprint

What GOAP actually is, from Orkin's GDC 2006 paper "Three States and a Plan: The A.I. of F.E.A.R.":

- A STRIPS-derived planner with four changes: a cost per action; no add/delete lists, with preconditions and effects as a fixed-size array of world-state variables; procedural preconditions (e.g. "is there a path to safety", computed on demand because pathfinding is expensive); and procedural effects, where activating an action sets the FSM state.
- A* over world states. Goals in a Goal Set compete by priority; when the top goal cannot be planned for, the agent falls back: Orkin's rat has no attack actions, "fails to formulate any valid plan to satisfy the KillEnemy goal, and falls back to the lower priority Patrol goal".
- Replanning after failure, with failure knowledge recorded in working memory (blocked door, then a kick, then diving through the window).
- A limitation Orkin states himself: the fixed-size array means an agent "can only reason about one" weapon and one target; attention-selection systems outside the planner choose which.

How the proposal differs:

| Dimension | GOAP (F.E.A.R.) | Maid Brain proposal |
|---|---|---|
| State | Fixed small vector of bool/enum/handle | Numeric counts per (container, item), bag, time, needs; partially observed and stale |
| Horizon | A few actions, replanned constantly | 5–30 actions of logistics over game hours |
| Observability | Sensors keep working memory fresh | Container contents known "as of last look"; `look_in`/`take` are sensing actions |
| Effects | Deterministic | `work_as` stochastic, black-box |
| Output | A transient action sequence | A persistent, versioned, inspectable program with loops, branches and waits |

The last row is decisive: GOAP never generalises a plan into a reusable program. The lessons to keep are decoupling goals from actions, action costs, procedural preconditions backed by the pathfinder, falling back to lower goals on planning failure, recording failure knowledge, and above all attention selection: the planner should only ever see the items and places relevant to the goal (Q2.4).

**The game industry's verdict.** The documented trajectory is GOAP, then HTN, for control reasons:

- Guerrilla's Killzone 2 multiplayer bots used an ordered HTN planner whose syntax was based on SHOP (Verweij's 2007 VU Amsterdam thesis; Straatman, Verweij & Champandard, Paris Game AI Conference 2009).
- The Killzone 3 Game AI Pro chapter says HTN "was chosen because it provides good control over what plans can be generated and a clear definition of priorities between plans"; the domain is compiled to C++ and the planner reruns at a fixed rate, replacing the plan if a better one appears.
- High Moon's Transformers: Fall of Cybertron used a total-order forward-decomposition HTN planner (Humphreys, "Exploring HTN Planners through Example", Game AI Pro, 2013).
- Guerrilla's Horizon Zero Dawn talk describes "a combination of HTN planning and utility based decision making".

The usual critique of GOAP is lost designer control, hard debugging, unpredictable search cost, and plan thrashing. HTN methods encode designer intent ("this is how one restocks"), which fixes all four; hence Design B is HTN-first. Utility AI (Dave Mark) selects goals and planners achieve them: this hybrid is the industry consensus and matches the roadmap's drive ladder.

**Minecraft and colony-sim prior art** (general knowledge, not re-verified this round). MineColonies' request/resolver system and Baritone's "processes" over A*, like The Sims' smart objects and RimWorld/Dwarf Fortress jobs, are hand-authored decomposition plus utility selection. None synthesises programs; that combination is what ships.

### (c) Framings that fit better or complement

- **HTN planning (SHOP/SHOP2, Nau et al., JAIR 2003).** SHOP-style planners generate steps in execution order and so keep a full current state, allowing "mixed symbolic and numeric computation, or even calls to external programs". That is why HTN suits this domain: methods can call the pathfinder cache and read numeric beliefs directly.
- **Classical and numeric planning.** Propositional STRIPS plan existence is PSPACE-complete (Bylander 1994); planning with numeric state variables is undecidable in general (Helmert 2002). Not a practical obstacle here: plan length is bounded by the grid budget and counts by capacities, so the search is decidable and, with relevance restriction, small. ENHSP or Metric-FF buy numeric heuristics this domain is too small to need.
- **Partial observability.** Contingent planning, knowledge-level planning (PKS, Petrick & Bacchus) and continual planning (Brenner & Nebel) support the same stance: treat `look_in` and failure-revealing `take` as sensing actions, plan with explicit assumptions, interleave planning and execution.
- **FOND and strong-cyclic policies.** PRP (Muise, McIlraith & Beck, ICAPS 2012) computes strong-cyclic policies, which reach the goal under a fairness assumption. This is the principled origin of a `while not goal: try again` loop around stochastic `work_as`. The DSL requires `max`, so reified loops are truncated strong-cyclic policies whose truncation probability the simulator estimates.
- **Determinise and replan** (FF-Replan, Yoon, Fern & Givan 2007): the strong baseline that "straight-line routine plus replanning" amounts to.
- **Generalized planning.** Jiménez, Segovia-Aguas & Jonsson's review (KER 2019) defines it as computing solutions "valid for multiple planning instances"; programs with loops can be computed by classical planners (Segovia-Aguas, Jiménez & Jonsson, AIJ 272:52–85, 2019) or by heuristic search in program space (ICAPS 2021). Levesque's KPLANNER ("Planning with loops", IJCAI 2005) is the closest match: it decouples generating plans from verifying them, generalises over a single numeric parameter, and is practical only for small plans without a strong correctness guarantee. That is almost exactly the "count → value expression, verify in simulator" step below.
- **Plan reuse and compilation.** STRIPS MACROPs and triangle tables (Fikes, Hart & Nilsson 1972) are the original frozen plan with built-in execution monitoring; their columns become guards. HTN-Maker (Hogg, Muñoz-Avila & Kuter 2008) learns HTN methods from traces; Soar chunking and ACT-R production compilation turn deliberation into procedure. The closest precedent is Langley's ICARUS, where skills are "generalized traces of successful means-ends analysis", indexed by the goals they achieve. That supports indexing routines by `achieves`.
- **Program synthesis.** Sketch/CEGIS (Solar-Lezama) and DreamCoder (Ellis et al.) could search the DSL directly with the simulator as oracle; the grid makes the space finite but huge and the oracle is noisy. Stage 4 at most.

### (d) The LLM/planner split: what the evidence says

- **LLMs as autonomous planners are weak where names carry no meaning, and strong when names help and a verifier closes the loop.** In Valmeekam et al. (NeurIPS 2023), GPT-4 solved 210/600 (34.6%) Blocksworld instances zero-shot from natural language but only 1/600 in the obfuscated "Mystery Blocksworld"; with the VAL plan checker feeding errors back it reached 82% (41/50). The 2024 follow-up (Valmeekam, Stechly & Kambhampati, "LLMs Still Can't Plan; Can LRMs?", arXiv:2409.13373) found o1-preview at 97.8% on Blocksworld but 52.8% on Mystery. On 110 larger problems needing 20–40-step optimal plans, "o1-preview only manages 23.63%". Of 100 unsolvable instances, "only 27% … were correctly and explicitly identified by o1 as unsolvable"; in 54% it produced a full, necessarily invalid plan. Fast Downward solved 600/600 in every set at 0.265 s on average, against 40.43 s for o1-preview on Blocksworld (83.37 s on Mystery), and the o1 experiments alone cost $1,897.55.
- **Position.** Kambhampati et al. (ICML 2024) argue LLMs "cannot, by themselves, do planning or self-verification" but are useful "approximate knowledge sources and candidate plan generators" inside LLM-Modulo frameworks with sound verifiers.
- **Hybrid evidence.** In LLM+P (Liu et al. 2023, arXiv:2304.11477), GPT-4 translates to PDDL and Fast Downward plans: the paper's success-rate table gives 90% on Blocksworld against 15% (30% counting suboptimal plans) for GPT-4 planning directly. In Silver et al. (AAAI 2024), GPT-4 writes Python generalized plans with up to four rounds of automated debugging: 0.90–1.00 of tasks solved in Delivery, Forest, Gripper and Ferry, but 0.01 in Miconic and 0.10 in Spanner; without debugging Delivery fell from 0.90 to 0.10, and without meaningful names success fell to about zero.

What this means for Maid Brain: the maid's LLM already writes good routines because the DSL has meaningful names, the domain is small, and `routine_draft` is an LLM-Modulo checker loop. The case for a local planner is not that the LLM fails on logistics. It rests on (1) latency and offline operation, (2) determinism and testability, (3) optimal counts and batching, (4) reliable impossibility verdicts, precisely where o1 scored 27%, and (5) soundness with respect to an explicit model. Plancraft (Dagan, Keller & Lascarides, COLM 2025) is a Minecraft-crafting benchmark with an oracle planner and "an additional portion (17%) of the dataset that requires the agent to craft an item, which is impossible given the inventory". It was built to measure exactly these feasibility judgements.

Model learning in Minecraft-like worlds is real but young. N-SAM (Mordoch, Juba & Stern, AAAI 2023) learns safe numeric action models, where any plan under the learned model is valid in reality at the price of conservatism; Benyamin et al. (ICAPS 2024 PRL workshop) used it to solve Minecraft tasks. This licenses learning `work_as` statistics and durations from the outcome log, not full models of modded machinery.

### Failure modes and kill criteria

| Risk | Why it could sink the idea | Mitigation |
|---|---|---|
| Knowledge-engineering bottleneck | Every new step type (crafting, blocks, Create, combat) needs a model and methods | Model only crisp steps; treat the rest as opaque `work_as` with logged statistics; long tail to the LLM |
| Model/executor drift | Simulator says yes, reality says no | Conformance tests running model and real executor on the same scenarios; prediction-error monitoring |
| Open-world incompleteness | 180 mods; unknown containers, machines, hostiles | Planner refuses goals with unmodelled items/steps and hands them to the LLM |
| Loss of common sense | Planner empties the master's display chest | Permission ladder as hard constraints; place tags; LLM lessons as constraints, not prose |
| Goal-spec gap | LLM emits goals outside the vocabulary | Validated schema with draft-check-fix; measure the reject rate |
| Generalisation rabbit hole | Weeks on loop induction | Fixed rewrite rules only |

**Kill criteria**, measured after the MVP:

1. Over 30% of the LLM's autonomous goals fall outside the modelled domain after one vocabulary extension.
2. Planner routines underperform LLM-drafted routines in in-game success on logistics goals after two iterations.
3. Median absolute error of predicted duration exceeds 50%, or success-prediction Brier score exceeds 0.15, once statistics have 50+ samples each.
4. Each new step type costs more than about 2 days of model-and-test work.

If (1) or (4) triggers, keep only the simulator-as-verifier and drop the planner.

---

## Q2. Concrete architecture

### Three designs at different ambition levels

| | **A. Verifier-only (LLM-Modulo)** | **B. Local HTN planner + reifier (recommended)** | **C. Generalized planning / synthesis** |
|---|---|---|---|
| Who writes routines | LLM | Planner for modelled goals; LLM otherwise | Synthesiser searches DSL space |
| New code | Simulator, action models, critic | A + goal language, deliberator, planner, reifier, excuses | B + program-space search, CEGIS |
| Effort | ~1 week | ~3–5 weeks staged | Open-ended research |
| Risk | Low | Moderate | High |
| Value | Catches bad routines before running; Mind-tab predictions | Offline, deterministic, optimal logistics; honest impossibility; initiative without network calls | Shortest routines; scientifically interesting |

**Recommendation:** B, built on A. Every part of A (action models, SimWorld, Monte Carlo judge) is a required component of B, and A delivers value even if B is killed. The pipeline is: goal validator → deliberator → planner on an immutable belief snapshot → reifier → simulator (interpreter × SimWorld × N sampled worlds) → either the best routine into the library with provenance and on to the executor, or the excuse generator back to the LLM/master; the executor's outcome log feeds model statistics and discrepancy detection.

### Q2.1 Goal specification language

Goals are JSON objects over the existing value/sensor vocabulary, so the checker can reuse the routine expression parser:

```json
{"goal": "achieve",
 "id": "g-2026-11-26-07",
 "condition": {">=": [{"in_containers": ["Wheat", "shed"]}, 64]},
 "deadline_hours": 12,
 "permit": "move_household_items",
 "avoid_places": ["master_display"],
 "prefer": {"minimise": "time"},
 "source": {"by": "llm", "drive": "own_initiative", "why": "bread supply low"}}
```

Types:
- **achieve** (condition true once).
- **maintain** (`trigger` below which to act, `target` to restore), e.g. `{"goal":"maintain","trigger":{"<":[{"in_bag":"Bread"},8]},"target":{">=":[{"in_bag":"Bread"},16]}}`. The gap is the hysteresis.
- **perform** (run a named routine or step; no condition).
- **find_out** (knowledge goal), e.g. `{"goal":"find_out","about":{"in_containers":["Bread","pantry"]},"max_age_hours":2}`, satisfied when the belief is fresher than the bound.

Optional fields: `deadline_hours`, `permit` (a permission-ladder level, a hard constraint), `avoid_places`, and a cost preference.

**Validation and emission.** A `goal_propose` tool returns checker errors with JSON paths, exactly like `routine_draft`. Static checks: well-typedness; known items/places/tasks; permissions consistent with the drive; and a cheap relaxed-reachability check that flags "no modelled step changes `in_containers(Iron Ingot, *)`" at proposal time. Lifecycle states follow GDA: `formulated → validated → selected → expanded → committed → dispatched → monitored → {achieved | failed(why) | dropped(why)}`, all shown in the Mind tab.

A subtle point: `in_containers` is a belief about the last look, so an achievement goal over it is satisfied when her belief says so. That is fine for containers she just filled herself, but not for goals inherited from the master. Add `"verify": true`, which makes the planner append a `look_in` and judge on the fresh value.

### Q2.2 Deliberation and commitment

Keep the roadmap's lexicographic tiers (safety > master > needs > own routines > idle); they are a safety property, not a preference. Use utility scoring only within a tier (urgency × value / expected cost, with Dave Mark-style response curves, expected cost from the planner/simulator). This is the utility-for-selection, planner-for-achievement hybrid of Horizon Zero Dawn.

Commitment is bold. Reconsideration happens only on: (a) goal achieved or verified false; (b) a higher tier crossing its hysteresis threshold (the existing interruption, with resumption); (c) a discrepancy, i.e. step prediction error above a bound (Q2.7); (d) the stop signal; (e) the deadline passing. Event-only reconsideration plus a minimum-dwell rule prevents the thrashing GOAP is known for.

### Q2.3 Action models

Action models live in Java beside each step's spec entry (`StepModel` per step kind), not in routine JSON. Each defines a precondition, an effect on the belief state (deterministic or sampled), a duration, and failure outcomes keyed by the executor's why-keys.

| Step | Precondition (model) | Effect | Duration | Failure keys |
|---|---|---|---|---|
| `go_to(p)` | reachable(here, p) (pathfinder cache) | at := p | T(here,p) from A* ticks + empirical noise | `no_way` |
| `take(i,n,p)` | permit ≥ move-items; p has containers | bag[i] += min(n, C[p,i]); C[p,i] −= same; belief refreshed | T + handling | `nothing_found` (observes C[p,i]=0) |
| `store(i,n,p)` | bag[i] > 0 | moves min(n, bag[i], room(p)) | T + handling | `no_room` |
| `look_in(p)` | — | belief C[p,·] := true value; age := 0 | T + per-container | `no_way` |
| `hand_over(i,n)` | master reachable | bag[i] −= n | T(here, master) | `no_way`, `master_gone` |
| `work_as(t,h)` | at a work site for t | sampled yield from empirical D_t(place, season, h, ripe count) | h × 1000 ticks | from log, e.g. `hostile`, `no_tool` |
| `stay(h)`, `wait_until(c,h)` | — | time += h, or until c (exogenous model) | ≤ h | `timeout` |
| `report`, `note` | — | none | ~0 | — |

- **Knowledge preconditions.** `take` doubles as a sensing action: it fails exactly when the container holds none. Each believed count C[p,i] is a distribution conditioned on age: unchanged with probability e^{−age/τ_p}, otherwise resampled from the place's history, with τ_p fitted from how often re-looks find changes. Staleness becomes a number the planner can trade against travel time.
- **Durations** come from a lazily computed place×place travel matrix on the worker thread (30 places = 435 pairs), invalidated by block changes or failed paths: GOAP's procedural precondition, made cheap.
- **`work_as`** models are pure statistics: per (task, place, season), an empirical yield distribution per game-hour, failure probabilities by why-key, and a sample count. Under 10 samples the model is flagged "uncertain", widening simulator variance. Bootstrap from logged runs rather than fitting parametric distributions. For the deterministic parts, N-SAM-style safety is the conservative option: assert only effects seen in every logged execution.
- **Conformance tests.** For each step, a scripted scenario runs both the model and the real executor and compares end states, inside the existing self-test suite. This is the guard against the two implementations drifting apart.

### Q2.4 Planner choice

**State.** Restrict to goal-relevant items (the goal's items, plus food) and places (those with believed stock, the goal's places, safe places): typically ≤ 10 places and ≤ 3 items. A state holds location, bag counts, believed counts with ages, time of day, food. This is Orkin's attention selection, applied deliberately.

**Search.**
1. **HTN methods first** (SHOP/GTPyhop style, total-order forward decomposition). Methods: `deliver(i,n,p)`, `acquire(i,n)` (from containers ordered by expected yield/cost, else `produce`), `produce(i,n)` via `work_as`, `top_up(i,n)`, `find_out(i)`, `restock(p,i,n)`. Ten to fifteen methods cover the present domain.
2. **Forward best-first fallback** over grounded steps, with a domain heuristic: numeric deficit ÷ per-trip capacity × cheapest round-trip, plus pending sensing costs (an FF-style relaxation).
3. **No GOAP-style regression**: regression over numeric counts with stale beliefs is awkward, and forward search pairs better with the simulator.

**Sizes and timing (estimate, not measured).** Branching factor roughly 30–80; HTN-guided plans of 4–20 steps expand 10²–10⁴ nodes; at about 1–5 µs per node in Java, under 50 ms worst case on the worker thread, under 5 MB per plan.

**Anytime and off-thread.** Copy an immutable belief snapshot on the main thread (well under the 5 ms cap). The worker plans with a node/time budget (e.g. 20k nodes / 50 ms), returns the first solution at once, then improves it with weighted A* of decreasing weight. Results go to a main-thread queue stamped with the snapshot version; a result whose snapshot predates a relevant belief change is replanned, not executed.

**Embedding existing planners: verdict.**

| Option | Licence | Fit |
|---|---|---|
| PDDL4J | LGPL-3.0 | Mature Java toolkit; heavy, and PDDL fits pathfinder calls and sampled beliefs poorly |
| ENHSP | GPL-3.0 | Best numeric heuristics, pure Java; GPL forces the whole mod's licence; overkill |
| SHOP2 / JSHOP2 | MPL/GPL/LGPL triple; JSHOP2's Java code listed as unmaintained | Right algorithm, dated code |
| SHOP3 | MPL | Common Lisp; not embeddable |
| GTPyhop | BSD-3-Clause-Clear | Python, a few hundred lines: the best template to port |
| Fast Downward | GPL, C++ | Not embeddable |
| Jason / Jadex / GOAL | Jason LGPL-3.0 (jason-lang/jason repo); Jadex V GPL-3.0 per its Maven artifact (older Jadex releases LGPL); GOAL unverified | Full agent platforms duplicating the mod's own machinery |

**Plain answer:** write the planner yourself, about 400–800 lines of Java on the GTPyhop/SHOP2 template, with exhaustive self-tests. It matches the mod's style, avoids licence questions, and lets methods call the pathfinder cache and belief model directly.

### Q2.5 Sub-goal creation

Sub-goals arise from HTN decomposition (`deliver` → `acquire` → `take`…); from numeric means-ends analysis, where a deficit `64 − in_containers(shed)` becomes `acquire(Wheat, deficit)` (ICARUS-style); from landmarks found by relaxed reachability (e.g. "be at the field" for any wheat plan), which also feed the excuse generator; and from knowledge sub-goals, inserted when value of information exceeds cost: if success depends on a belief older than τ_p and `look_in` is cheaper than a wasted trip in expectation, look first. Each sub-goal is a node in the Mind-tab goal tree.

### Q2.6 From plan to routine (reification)

Use a fixed pipeline of semantics-preserving rewrite rules, each followed by simulator verification. A rewrite is kept only if estimated success does not drop and the routine still fits her grid.

| Rule | Trigger in plan | DSL construct | Literature analogue |
|---|---|---|---|
| R1 Count lifting | Constant n = target − current belief | `{"-":[target,{"in_bag":x}]}` | KPLANNER parameter generalisation |
| R2 Sensing fallback | `take(i,p)` with P(nothing_found) > ε | Fallback `take(i,p₂)…`, chain ordered by p/c | Contingent planning |
| R3 Stochastic production | `work_as` yield may fall short | `while (goal false) max k {go_to; work_as; store}`, k = 95th-percentile rounds | Truncated strong-cyclic policy (PRP) |
| R4 Exogenous precondition | Needs ripeness, daylight, no rain | `wait_until(cond, h)` then check | Continual planning |
| R5 Repetition | k identical sub-sequences | `repeat(times: k)` | MDL compression |
| R6 Monitoring guards | Causal link whose violation wastes the suffix | `if` guard → `report` + `stop` | Triangle tables |

**Alternatives.** Not generalising (straight-line plus replanning, cached per goal and context) is the FF-Replan baseline and is simplest, but a straight-line routine run repeatedly as the TLM task "Routine" uses wrong counts on the second run; R1 and R2 fix most of that. So build straight-line plus R1/R2 first, R3/R4 second, R5/R6 later. Direct bounded synthesis (enumerate trees within the grid under an MDL prior, CEGIS over sampled worlds) is decidable thanks to the grid bound but expensive per candidate with a stochastic oracle; use it later, seeded by reified plans, to compress routines for 5×5 grids.

### Q2.7 The simulator ("in her head")

- **SimWorld** implements the interpreter's abstract world/lookup interface, built from a belief snapshot plus a seed. Per rollout it samples container contents conditioned on age, `work_as` yields, travel-time noise and hostile interruptions (a Poisson rate per place from creature tracks). The unmodified interpreter runs the candidate, so the simulated semantics are the executed semantics: no second interpreter.
- **Monte Carlo judge.** N = 200 rollouts, each bounded by 256 actions because the language is total: about 51k step evaluations worst case, a few ms. Outputs: P̂(goal postcondition) with a Wilson interval; distributions of duration, distance, food used and damage risk; permission violations (any one is a hard reject). Compare lexicographically: permission-clean, then P̂ ≥ θ (e.g. 0.9), then expected cost, then size in pieces.
- **Exhaustive checking.** Routines are total and bounded and the abstract outcome model is finite (take ok/none, store ok/no_room, yield low/mid/high), so the outcome tree is finite and properties like "can this routine end with the goal false and no report?" are decidable by enumeration with memoisation. Turing-completeness would make the same question undecidable (Rice's theorem). This is the formal payoff of a total DSL.
- **Answering the roadmap objection.** "The AI would invent outcomes, and invented outcomes would enter her memory as experience." The first half is answered: outcomes are now computed from beliefs and logged statistics, reproducible from a seed, and auditable. The second half needs a rule: predictions are a distinct Java type (`PredictedOutcome`) in a separate per-routine record, never in the outcome log, which only the executor writes, and the Mind tab labels them "imagined". Residual risk: model error (black-box tasks, unmodelled mods) and confident predictions built on stale beliefs. Calibrate continuously.
- **Prediction error as GDA discrepancy.** After each step, compare actual against predicted (duration, items moved, failure key) and update statistics. If the residual exceeds k·σ, or a failure key arrives that the model gave under 5%, raise a discrepancy: minor ones trigger replanning from the current state; major ones (an assumption violated, e.g. the field is gone) trigger goal reconsideration, possibly via the LLM.

### Q2.8 "I couldn't think of a solution"

Göbelbecker, Keller, Eyerich, Brenner & Nebel ("Coming up with good excuses: what to do when no plan can be found", ICAPS 2010) formalise excuses as changes to the initial state that would make a plan possible, preferring minimal and plausible ones. Implement it in three steps:

1. **Relaxed reachability**: which goal facts are unreachable even ignoring deletes? This shows "no modelled step produces Iron Ingot" instantly.
2. **Excuse search**: a minimal set of changes from an allowed menu (a container holding x, a permission level, a known place, a tool in her bag, a fresher look) after which the planner succeeds.
3. **Classify**: missing knowledge (propose a `find_out`), missing permission (ask the master), missing capability (hand to the LLM), or resource shortfall (only 12 of 64 known).

The structured report goes to the LLM, which words it, and to the master.

### Q2.9 Execution monitoring and integration

Planner routines run as ordinary errands and routines, keeping all existing machinery (doors, unsticking, safety, interruption with remaining counts). The monitor watches the `assumes` conditions (Q4) and per-step predictions. On resumption after interruption, the routine continues if its assumptions still hold; otherwise it replans from the current state (repair, not restart). The permission ladder is a hard filter in the planner and a hard reject in the simulator. The stop signal drops the intention, logs `stopped_by_master` with goal and routine ids, and raises the bar for the next autonomous adoption of that goal type in that context.

### Q2.10 Where the LLM stays

- **Goal formulation and NL→goal translation** via `goal_propose`.
- **Wording** of reports and excuses.
- **Nightly sleep pass**: propose new HTN methods, place tags and lessons as constraints, each verified in simulation against the past week's logged goals before adoption (LLM-Modulo for knowledge, not plans).
- **Fallback** for goals outside the modelled domain or after a "missing capability" excuse.
- **Design A stays**: LLM-drafted routines are always simulated and critiqued before running ("predicted success 0.42: `take Bread from pantry` likely fails, last look 3 days old").

**Honest comparison.** For goals the LLM already handles, Design A captures most of B's reliability gain at a fraction of the cost. B's extra value is offline initiative, optimal counts, reliable impossibility detection, and determinism. If none of these matters in play-testing, stop at A.

### Worked examples

All JSON uses the 0.17 spec, with two-argument sensors written `{"in_containers":["Wheat","shed"]}` and zero-argument ones `{"last_step_worked":[]}`; adjust to the actual syntax. Simulator figures illustrate the output format and are not measurements.

**(i) Maintenance: "keep 16 bread on me"**

Goal: `{"goal":"maintain","trigger":{"<":[{"in_bag":"Bread"},8]},"target":{">=":[{"in_bag":"Bread"},16]},"permit":"move_household_items"}`. Beliefs: pantry 20 Bread (1 h old), kitchen 6 Bread (30 h old). Ground plan: `take(Bread, 9, pantry)` with bag = 7. R1 lifts 9 to `16 − in_bag(Bread)`; R2 adds a fallback because the routine will be reused.

```json
{"steps": [
  {"do": "take", "items": {"item": "Bread", "count": {"-": [16, {"in_bag": "Bread"}]}}, "place": "pantry"},
  {"do": "if", "when": {"<": [{"in_bag": "Bread"}, 16]},
   "then": [
     {"do": "take", "items": {"item": "Bread", "count": {"-": [16, {"in_bag": "Bread"}]}}, "place": "kitchen"},
     {"do": "if", "when": {"<": [{"in_bag": "Bread"}, 8]},
      "then": [{"do": "report", "text": "I'm running low on bread and couldn't find enough.", "value": {"in_bag": "Bread"}}]}]}]}
```

Testing the count rather than `last_step_worked` covers both "none" and a partial take, which is not a failure. But under the current rule a failed pantry take stops the run unless the next piece reads `last_step_worked`, so this routine needs the Q4 `try` construct: concrete evidence for that change. Simulator (illustrative): P̂(bag ≥ 16) = 0.97, P̂(≥ 8) = 0.995, E[duration] = 0.21 h, 6 pieces (fits 6×6). The trigger lives in metadata (`applies_when: in_bag(Bread) < 8`) so the drive system fires it.

**(ii) "Get 64 wheat into the shed" with uncertain yield**

Goal: `{"goal":"achieve","condition":{">=":[{"in_containers":["Wheat","shed"]},64]},"deadline_hours":12}`. Beliefs: shed 10 Wheat; field 30 ripe of 80 crops. Log: Farm at "field" yields 0–40 Wheat per 0.5 h (median 18, n = 23), strongly dependent on ripe count. The most-likely determinisation is three Farm rounds then a store. R3 wraps production in a `while` on the goal; because a store follows each round, the goal sensor is accurate each time. k = 6 from simulation.

```json
{"steps": [
  {"do": "while", "max": 6,
   "when": {"<": [{"+": [{"in_containers": ["Wheat", "shed"]}, {"in_bag": "Wheat"}]}, 64]},
   "steps": [
     {"do": "go_to", "place": "field"},
     {"do": "work_as", "task": "Farm", "hours": 0.5},
     {"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "shed"}]},
  {"do": "if", "when": {">=": [{"in_containers": ["Wheat", "shed"]}, 64]},
   "then": [{"do": "report", "text": "The shed has its wheat.", "value": {"in_containers": ["Wheat", "shed"]}}],
   "else": [{"do": "report", "text": "The field isn't ripe enough yet; I stored what I could.", "value": {"in_containers": ["Wheat", "shed"]}}]}]}
```

Simulator (illustrative): P̂(goal within 6 rounds) = 0.81 [0.75, 0.86], with failures dominated by low ripe counts. The planner then tries the R4 variant, which needs a Q4 sensor `ripe_crops("field")` and inserts `{"do":"wait_until","when":{">=":[{"ripe_crops":"field"},40]},"hours":6}` before the loop, raising P̂ to 0.95 at +3.1 h. With a 12 h deadline the judge picks the wait variant: an exogenous precondition becomes a `wait_until`.

**(iii) "Find food when hungry", with stale or unknown contents**

Goal: `{"goal":"achieve","condition":{">=":[{"in_bag":"Bread"},1]},"permit":"move_household_items"}` (a proper version needs the item class "any food", Q4). Beliefs: pantry Bread 4 (50 h old, τ ≈ 24 h, so low confidence), kitchen unknown, cellar Cooked Beef 12 (5 h old). Ordering by the sequential-search rule (inspect in decreasing p_i/c_i): cellar first (p ≈ 0.85, close), then pantry, then kitchen.

```json
{"steps": [
  {"do": "take", "items": {"item": "Cooked Beef", "count": 4}, "place": "cellar"},
  {"do": "if", "when": {"not": [{"last_step_worked": []}]},
   "then": [
     {"do": "take", "items": {"item": "Bread", "count": 4}, "place": "pantry"},
     {"do": "if", "when": {"not": [{"last_step_worked": []}]},
      "then": [
        {"do": "take", "items": {"item": "Bread", "count": 4}, "place": "kitchen"},
        {"do": "if", "when": {"not": [{"last_step_worked": []}]},
         "then": [{"do": "report", "text": "I've looked everywhere I know and found no food."}]}]}]}]}
```

`take` is the sensing action and its failure is the observation, so the contingent plan is just a failure-chained if-cascade with no separate `look_in`. Simulator (illustrative): P̂(food) = 0.93, E[time] = 0.15 h. The report leaf, reached in about 7% of worlds, triggers an exploration goal in the Idle drive.

**(iv) Unsolvable: "put 64 iron ingots in the shed"**

Relaxed reachability: no modelled step produces Iron Ingot. The only belief is "storeroom: 12 Iron Ingot, 3 days old". Minimal excuses: C[storeroom, Iron Ingot] ≥ 64 (implausible, 5× the last observation), or a "smelt" capability. Payload to the LLM:

```json
{"result": "no_plan", "goal": "g-…-11",
 "excuses": [
   {"kind": "capability", "detail": "No step I know of produces Iron Ingot (no smelting or mining)."},
   {"kind": "resource", "detail": "Known stock: 12 in storeroom (seen 3 days ago); 52 short."},
   {"kind": "knowledge", "detail": "I haven't looked in 'workshop' or 'basement' containers recently.", "suggest_goal": {"goal": "find_out", "about": {"in_containers": ["Iron Ingot", "workshop"]}}}],
 "partial_plan": "Moving the 12 known ingots would take about 0.3 h."}
```

The LLM words it ("I can bring the 12 ingots I know of, but I can't make more; shall I check the workshop?"), and the master decides.

---

## Q3. Practical benefits vs costs

**Benefits, roughly in order of certainty:**

1. **Determinism and testability.** Same snapshot and seed, same plan, routine and prediction; pure Java with no Minecraft classes, fitting the self-test culture.
2. **Latency and availability.** Millisecond plans off-thread, no network call; initiative works when the LLM endpoint is down. This enables frequent small autonomous acts, which create the companion feel.
3. **Soundness with respect to the model, verified before execution.** No hallucinated places or items; success probability known before she walks off.
4. **Honest impossibility.** Structured excuses, against LLMs' documented weakness at declaring infeasibility: on 100 unsolvable Blocksworld instances, o1-preview explicitly flagged only 27% and produced a full, necessarily invalid plan for 54% (Valmeekam, Stechly & Kambhampati 2024).
5. **Optimisation.** Exact top-up counts, batched trips, p/c place ordering, cheapest equivalent container.
6. **Explainability.** The Mind tab shows the goal tree, chosen plan, rejected alternatives with scores, imagined outcome distributions and excuses.
7. **Principled use of the outcome log.** Model statistics (yields, durations, staleness rates) that measurably change behaviour, instead of prose lessons.
8. **Safety.** The permission ladder becomes a hard constraint, not an instruction the LLM may ignore.

**Costs and risks:** action models and methods for every new step type (crafting is cheap because recipes are deterministic; block placement moderate; Create machinery and combat expensive, so keep them black-box or with the LLM); model/executor drift, mitigated by conformance tests; reduced flexibility outside the modelled domain; and the LLM route already works with cheap tokens, so B's marginal value must be shown, not assumed.

**Where the planner should win:** numeric logistics, maintenance goals, search under stale beliefs, feasibility verdicts, high-frequency autonomous micro-goals, batching. **Where the LLM should stay ahead:** goals needing world knowledge outside her models ("make the house cosy"), novel combinations of black-box tasks, social goals, ill-specified requests, unmodelled mods.

**Evaluation protocol:**
- **Goal set:** 30–50 goals across those classes (logistics, maintenance, search, `work_as` production, ~15% deliberately unsolvable, mirroring Plancraft), each with 3 saved world states.
- **Arms:** (1) LLM-drafted, (2) LLM-drafted + simulator critique (A), (3) planner-built (B).
- **Metrics:** simulated P̂ and in-game success; infeasibility precision/recall; game-time duration; size in pieces and grid fit; failures by why-key; master stops; latency to first executable routine; tokens; Brier calibration of P̂ against in-game outcomes.
- **Statistics:** paired per-goal comparisons (sign test or bootstrap CI), with the Q1 kill thresholds pre-registered.

---

## Q4. Changes to the routine specification

### (A) Required

1. **Routine-level metadata** (outside `steps`, ignored by the interpreter): `achieves` (goal condition or template); `applies_when` (context condition, which makes the library a BDI plan library); `assumes` (conditions the plan relies on, monitored during execution); `provenance` (master | llm | planner, goal id, planner/model version hash, snapshot time, reification rules applied); `predicted` (last simulation summary, labelled as prediction).
2. **Structured failure handling.** A `last_failure()` sensor returning the why-key (`"nothing_found"`, `"no_room"`, `"no_way"`, `"timeout"`), and a `try` piece, `{"do":"try","steps":[…],"else":[…]}`, so a failure inside `try` does not abort the run. This replaces the "very next piece must read `last_step_worked`" rule that makes reified fallback chains awkward. Both keep the language total.
3. **Checker coverage of metadata**, with a warning when `achieves` is not plausibly established by the body under the action models.

### (B) Helpful

- **Belief-query sensors:** `look_age(place)`, `ripe_crops(place)`, `known_containers(place)`, `room_in(place, item)`.
- **Item classes:** `{"item_class":"food"}` and `in_bag_class`; without them "find food" needs one branch per item, wasting grid cells.
- **Restricted place-valued expressions:** `best_place_for(item)` returning a place constant by a fixed rule (e.g. max count/travel). General without variables, and still a function of beliefs the simulator can evaluate.
- **Non-recursive parameterised calls:** `{"do":"call","routine":"restock","args":{"item":"Bread","n":16,"place":"pantry"}}`, i.e. HTN methods as routines. With a statically checked acyclic call graph, inlining is finite, the 200-piece/depth-16 bounds apply to the expansion, and totality survives. Recursion would break it.
- **Late-binding `achieve` step:** `{"do":"achieve","goal":{…}}` defers to the planner at run time, as in BDI sub-goal posting, but weakens pre-execution verification. Allow it only with a planning budget and never inside planner output.

### (C) Not needed, and argued against

General variables or let-bindings, user functions, unbounded loops, recursion. The DSL's value as a planning target comes from being total and bounded: every run halts within 256 actions, simulation cost is bounded, and safety questions over a finite outcome abstraction are decidable by enumeration. Turing-completeness would make "does this routine ever end without reporting?" undecidable (Rice), make the synthesis space unbounded, and break the grid-size MDL prior. Count expressions and belief sensors already provide KPLANNER-style parameter generalisation.

### Outside the routine JSON

Action models (Java, beside the step spec); goal specs (a goal store with the GDA lifecycle); simulation records (the imagined store); model statistics (derived from the outcome log).

### Limits and history

Grid fit is a hard constraint and piece count the cost term. At favourability 0 (5×5, about four steps) fallback chains may not fit, a real reason to add `try` and item classes. Planner routines take their `while` `max` from simulation quantiles, never beyond 64 rounds or 256 actions. Planner versions go into the same history as `planner@<version>`; an identical tree for the same goal and context is hash-deduped rather than versioned; checker warnings on planner output are planner bugs, enforced in tests.

---

## MVP, staging, success and kill criteria

**MVP (≈2 weeks):**
1. **Week 1, Design A.** `StepModel`s for go_to / take / store / look_in / hand_over / stay / wait_until, with `work_as` as an empirical stub; SimWorld on the interpreter's world interface; Monte Carlo judge (N = 200); Mind-tab "imagined outcome" panel; every LLM-drafted routine simulated and critiqued through `routine_draft`; conformance tests per step.
2. **Week 2, minimal Design B.** Goal schema plus `goal_propose` validator; forward best-first planner with about 6 logistics HTN methods (deliver, acquire, top_up, find_out); straight-line output plus R1 and R2; relaxed-reachability excuses; benchmark against the LLM.

**Stage 2:** R3/R4, `work_as` statistics from the outcome log, discrepancy-triggered replanning. **Stage 3:** Q4-A spec changes, plan-library retrieval by `achieves`/`applies_when` before planning (ICARUS-style reuse). **Stage 4:** LLM-proposed methods verified in the sleep pass; bounded DSL synthesis to compress routines for small grids.

**MVP success criteria:** ≥ 90% of benchmark logistics goals planned in simulation; p95 planning latency ≤ 50 ms off-thread with ≤ 2 ms main-thread snapshot cost; in-game success ≥ the LLM arm's; median routine size ≤ the LLM's; ≥ 80% correct infeasibility verdicts; duration prediction median absolute error ≤ 30%.

**Kill criteria:** as in Q1. Any of these reverts to Design A only.

## Open questions for the developer

1. Judge `in_containers` goals on belief or on verified fresh observation by default?
2. Which permission level may the planner use unprompted in the Idle drive?
3. `try` piece or an extended `last_step_worked` rule: which suits the grid editor?
4. Item classes: a fixed taxonomy from item tags, or LLM-proposed and verified?
5. Allow late-binding `achieve` at all?
6. Initial staleness τ: per-place priors or one global value?
7. Should planner-built routines need master approval before entering the household library?
8. Minimum sample count before a `work_as` statistic may drive autonomous plans?

**Speculation flags:** timing estimates, illustrative simulator numbers and the 2-days-per-step threshold are engineering judgements, not measurements; the MineColonies/Baritone descriptions and GOAL's licence were not re-verified.

---

## Sources the research task listed

- https://www.meneguzzi.eu/felipe/pubs/ijcai-bdi-survey-2020.pdf
- https://www.maxapress.com/data/article/ker/preview/pdf/S0269888913000337.pdf
- https://ijcai.org/proceedings/2020/684
- https://ifaamas.csc.liv.ac.uk/Proceedings/aamas2025/pdfs/p1483.pdf
- https://www.meneguzzi.eu/felipe/pubs/aamas-bdi-gen-planning-2025-slides.pdf
- https://go.gale.com/ps/i.do?id=GALE%7CA546288070&sid=googleScholar&v=2.1&it=r&linkaccess=abs&issn=07384602&p=AONE&sw=w
- https://pages.cs.wisc.edu/~dyer/cs540/handouts/gdc2006_orkin_jeff_fear.pdf
- https://www.guerrilla-games.com/media/News/Files/VUA07_Verweij_Hierarchically-Layered-MP-Bot_System.pdf
- https://aarmstrong.org/notes/paris-2009/the-ai-of-killzone-2s-multiplayer-bots
- https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter29_Hierarchical_AI_for_Multiplayer_Bots_in_Killzone_3.pdf
- https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter12_Exploring_HTN_Planners_through_Example.pdf
- https://www.guerrilla-games.com/read/the-ai-of-horizon-zero-dawn
- https://arxiv.org/pdf/1106.5998
- https://icaps15.icaps-conference.org/workshops/hsdip.pdf
- https://www.sciencedirect.com/science/article/abs/pii/0004370294900817
- https://www.cs.toronto.edu/~sheila/publications/cam-etal-hsdip15.pdf
- https://aaai.org/papers/00172-13520-improved-non-deterministic-planning-by-exploiting-state-relevance/
- https://www.cambridge.org/core/journals/knowledge-engineering-review/volume/A03071D1BFF7147D30DA4992954F0CC4
- https://dblp.uni-trier.de/pers/c/Celorrio:Sergio_Jim=eacute=nez.html
- https://www.ijcai.org/Proceedings/05/Papers/0305.pdf
- https://aair-lab.github.io/Publications/siz_abacusTR.pdf
- https://mlanthology.org/ijcai/2005/levesque2005ijcai-planning/
- https://cbmm.mit.edu/sites/default/files/documents/Langley_AAAI17_SoI.pdf
- http://www.isle.org/icarus/docs/icarus.tutorial.7.11.pdf
- https://proceedings.neurips.cc/paper_files/paper/2023/file/efb2072a358cefb75886a315a6fcf880-Paper-Conference.pdf
- https://arxiv.org/html/2305.15771
- https://arxiv.org/pdf/2402.01817v2
- https://icml.cc/virtual/2024/poster/33965
- https://arxiv.org/pdf/2305.11014v2
- https://icaps24.icaps-conference.org/program/workshops/prl-papers/6.pdf
- https://mlanthology.org/aaai/2023/mordoch2023aaai-learning/
- https://gitlab.com/enricos83/ENHSP-Public
- https://github.com/hstairs/enhsp
- https://github.com/cl-axon/shop2
- https://sourceforge.net/projects/shop/
- https://quickdocs.org/shop3
- https://www.cs.umd.edu/~nau/papers/nau2021gtpyhop.pdf
- https://github.com/dananau/GTPyhop
- https://ojs.aaai.org/index.php/ICAPS/article/view/13421
