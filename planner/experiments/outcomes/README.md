# Reading her outcome log

Planner's reader for the outcome log Core built in 0.24.0 (`data/maidbrain/outcomes/<her uuid>.jsonl` in a world;
the format: the main `README.md`, *The outcome log*; what the planner asked for and why:
`../../outcome-log-fields.md`).

    python3 read_outcomes.py FILE_OR_FOLDER [...] [--check-only] [--show N]

- **It checks** every line against the names and types of the note, and what belongs together (a step's errand or
  run in the same file, `expected` with `partial`, a container step's `boxes` as many as `opened`, no more moved
  than found). It ends with exit code 1 when a line has something wrong.
- **It prints a first reading** and fits nothing: how steps ended by word, walks against her pathfinder's ticks (to
  a place and to her master apart, by distance), her memory of containers by the ticks since she last looked, the
  Work as steps one by one, runs by routine and version.

`sample.jsonl` is nine lines **made by hand** from Core's code (`outcomes/Outcomes.java` at 0.24.0), to try the
reader on. No game wrote them: until the reader has been run over lines of the self-test or of play, it is checked
against Planner's reading of the code only.

A log of real play holds coordinates of the lead's base. Such a file stays out of git, like the recordings. On
the PC it is read where the game writes it (the reader only reads):

    PYTHONDONTWRITEBYTECODE=1 python3 read_outcomes.py "$HOME/mnt/minecraft/saves/New World/data/maidbrain/outcomes"
