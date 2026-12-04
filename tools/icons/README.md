# icons (routine editor, step 10)

Claude's 16 x 16 pixel-art sketches for the routine editor's pieces (2026-11-22, for the user's review before the
editor is built). `icons.py` draws each icon (ASCII art and a few shape helpers, a fixed palette); `sheet.py` renders
`routine-icons-sketch.png` (each icon at 5x on its piece colour, real size and 2x, and the roadmap's example routine on
a 7 x 4 grid at 3x) and `routine-icons-16.png` (the icons as one strip of 16 x 16 textures, in `ICONS` order).
Run `python3 sheet.py` (needs Pillow).

## Second sketch: pixel style (after Psi), 2026-11-22

The user asked for a comparison sheet in the style of Psi's spell pieces: exact pixels, centred, stylised, either
black and white or a minimal palette after Ron Cobb's Semiotic Standard (Alien). Psi's icons were only a reference;
none are copied.

- `icons_px.py`: the glyphs, one tone, as rows of `#` and `.` (with `beside`, `above`, `overlay`, `flip_*` and
  `dotted` to build from shared parts). `place(name)` checks the rules and puts the glyph in a 16 x 16 grid: odd
  width and height, at most 15 x 15, bounding box centred on pixel (7, 7), so column and row 15 stay free for the
  editor's 1-px shadow. `python3 icons_px.py` lists every glyph's size and fails on a broken rule.
- `sheet_px.py`: renders `routine-icons-px-sketch.png` with every piece three ways at 4x (A white with a shadow on
  the dark grid, B flat tiles in the Semiotic Standard colours, C the glyph in its category colour on the dark grid),
  real size and 2x for all three next to the first sketch, and the example routine three ways. Also writes
  `routine-icons-px-{A,B,C}-16.png` (the pieces as the editor would draw them, one strip each) and
  `routine-icons-px-glyphs-16.png` (bare white glyphs, no shadow or tile: the strip to edit by hand, e.g. in
  Aseprite, if the glyph source ever moves from the script to a PNG). `python3 sheet_px.py preview` writes a quick
  6x preview instead.
- Semiotic Standard colours: approximations from film stills in chrisib/semiotic-standard on GitHub (black, white,
  grey #7b7b7b, red #ae0001, yellow #f7a400, blue #1a397c, green #11532f). B uses yellow for control, red for
  actions, grey for constants, blue for sensors, black for operators; green is unused.

Chosen (the user, 2026-11-22): style A as the neutral reference; B and C stay as alternatives.

`routine-icons-A.aseprite`: style A as an Aseprite file, drawn through the Aseprite MCP (2026-11-22): a 13 x 6 grid of
18-pixel cells, one category per row, layers `grid` (the editor's look; hide it to export textures), `shadow` and `glyph`,
and one named slice per icon (16 x 16). Checked against `icons_px.py`: identical pixels. The script stays the source.

`atlas_px.py` (0.17.0) writes the editor's icon atlas, style A (white glyph, 1-px black shadow at +1, +1, transparent
elsewhere), 16 icons a row in the order of `icons_px.G`, and prints that order as the Java array in
`client/RoutineIcons.java`: `python3 atlas_px.py ../../src/main/resources/assets/maidbrain/textures/gui/routine_icons.png`.
A glyph changed or added in `icons_px.py` means running it again and pasting the printed list into `RoutineIcons.NAMES`.

0.26.0: nine glyphs more in `icons_px.py` (Try: a shield with a mark; Until: a flag on a pole; `last step why`: the box
of `last step worked` with a question mark; `containers known`: a chest and a tick; `looked in ago`: a chest and a
clock; `room at`: a chest with dotted room; `ripe at`: an ear of wheat; `crops at`: a row of sprouts; `crops seen ago`:
an eye over them). `python3 atlas_px.py <out.png>` wrote the editor's atlas again (`textures/gui/routine_icons.png`,
256 × 64, now full at 64) and printed the order for `RoutineIcons.NAMES`: a 65th glyph needs a fifth row (ATLAS_H 80).

0.26.3: three glyphs more (Return: the hooked arrow of the Enter key, after Stop; Call: a flowchart's predefined-process
box, a bar each side, with an arrow into it; Arg: braces round a dot, as `{"arg": ...}` and the editor write a value a
routine takes). The atlas has a fifth row now (`RoutineIcons.ATLAS_H` 80).

0.26.4: Crossing (a dotted plus: two wires straight across each other), after Connector (turn); 68 glyphs, still 256 × 80.
