# Reading her outcome log

Planner's reader for the outcome log Core built in 0.24.0 (`data/maidbrain/outcomes/<her uuid>.jsonl` in a world;
the format: the main `README.md`, *The outcome log*; what the planner asked for and why:
`../../outcome-log-fields.md`).

    python3 read_outcomes.py FILE_OR_FOLDER [...] [--check-only] [--show N] [--unmarked N=VERSION,...]

- **It checks** every line against the names and types of the note, and what belongs together (a step's errand or
  run in the same file, `expected` with `partial`, a container step's `boxes` as many as `opened`, no more moved
  than found). It ends with exit code 1 when a line has something wrong.
- **It prints a first reading** and fits nothing: how steps ended by word, walks against her pathfinder's ticks (to
  a place and to her master apart, by distance), her memory of containers by the ticks since she last looked, the
  Work as steps one by one, runs by routine and version.

`sample.jsonl` is nine lines **made by hand** from Core's code (`outcomes/Outcomes.java` at 0.24.0), to try the
reader on; no game wrote them.

Run so far (2026-11-29): the 315 lines of a full self-test run of 0.24.0 (Core's copy,
`claude-tmp\claude\outcomes-selftest-0.24.0\` on the PC). 5 lines with something wrong, all the same thing: a
container step whose start was recorded twice lists its kind twice (told to Core). Reading those lines by eye is
what found it; the check for it was added afterwards. Then the 321 lines of 0.24.2's self-test run (0 wrong: the
flaw is mended), the first 17 lines of play (0 wrong; read by eye as well), and the 324 lines of 0.24.3's
self-test run (0 wrong; `master` on one step, `path.tlm` on two), on 2026-11-30 the 44 lines of play and on
2026-12-01 the 58 (0 wrong both times), on 2026-12-02 the 65 and in the evening the 85 (0 wrong both times;
the first marks, `gain_at` and version line of play among them).

Since 0.26.4 a step inside a called routine also says the routine's own hash as saved (`call.hash`). The reader
wants it on every such step from that version on, and one hash for one routine all through a run.

Since 0.26.3 a routine can call others. A step inside a called routine says `call`, and the `def` of a routine that
calls carries `expanded`, the routine as it ran. The reader checks both and counts the steps under each called
routine.

Since 0.26.2 a step can move a class of items (an item tag, `#c:seeds`): its `kinds` entry names the class and
says in `got` which real items it came to. The reader checks that `got` adds up to what was moved and prints what
each class came to.

Since 0.26.0 (routines phase 3) a failed step says what took its failure (`caught`), a Work as with an until says
how it `ended` and whether it was `passed`, and a run says `steps_hash` and, when her hands held anything, `hands`.
The reader checks these, counts a failed step with no `caught` in a run that is done as wrong, and prints a few
lines on them. Read on 2026-12-03 in 13 runs of the test world's harvest scene on 0.26.0 (Planner's workspace;
0 wrong).

Since 0.25.1 a line can be her master's word on an outcome (`kind` `feedback`: `on` names the errand, run or step
line, `verdict` is good, bad or stop). The reader checks these lines and prints the marks; no figure of the
reading uses them yet. Read on 2026-12-02 in the 397 lines of 0.25.1's self-test and client test (Core's copy,
`claude-tmp\claude\outcomes-selftest-0.25.1\`; 0 wrong): five such lines, two `bad` with a note and three
`stop`, each naming a line of its file, each stop's errand or run ended `stopped` by her master. No line of play
has one yet. Two things follow from how old lines are dropped (`outcomes.days`, 60 game days; Work
as steps are kept with no limit): a Work as step older than every line that could have been dropped is not
counted as wrong when its run's line is gone, and a mark whose outcome's line is gone is still reported, with
that as the likely reason.

Since 0.25.2 the `crops` and `crops_end` of a Work as line carry `stages` (per crop, how many she remembers at
each age). The reader checks them and prints, for two Work as steps at the same place, how far the crops moved up
between her two looks and whether any went back. Read on 2026-12-03 in the self-test's 364 lines of 0.25.2
(Core's copy) and in the lead's 110 lines (three harvests with stages): 0 wrong in both.

`backtest_steps.py OUTCOMES [--unmarked ...] [--all]` tries the first step models (`../../step-models.md`) on a
log: before each step line it says the step's ticks from the lines above only, then scores itself against the
line and learns from it. Run on the lead's 65 lines on 2026-12-02; the figures and what they are worth are in
the note ("The backtest"). The models were chosen after those lines were read, so only later lines test them.
The first that did, lines 66 to 85 (2026-12-02, evening): on the steps that are not waits, 12 ticks in the middle
where it had been 4; on lines 86 to 110 (2026-12-03), 2.5 ticks. The note's last two sections have the
scorings. The script is unchanged since, on purpose.

`master_against_recording.py RECORDING OUTCOMES` sets a step line's `master.seen` and `master.nearest` (0.24.3)
against a recording of her senses of the same stretch of play. Run on the recording of 2026-11-30: nine steps,
the largest difference 6 ticks in a step of 2,000. On that of 2026-12-01: eleven steps, the largest 3.

Lines of different versions of the mod are in one file, and `expected` on a walk means what the pathfinder of
that version estimated (see the note, "0.24.6 and 0.24.7"). Since 0.24.8 a `version` line says which version wrote
the lines after it, and the reader prints walks by version. For lines before a file's first version line it has
to be told; for the lead's file:

    read_outcomes.py OUTCOMES --unmarked 1=0.24.2,18=0.24.3,45=0.24.5

A log of real play holds coordinates of the lead's base. Such a file stays out of git, like the recordings. On
the PC it is read where the game writes it (the reader only reads):

    PYTHONDONTWRITEBYTECODE=1 python3 read_outcomes.py "$HOME/mnt/minecraft/saves/New World/data/maidbrain/outcomes"
